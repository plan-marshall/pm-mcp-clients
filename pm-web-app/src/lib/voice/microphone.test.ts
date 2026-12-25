import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { canRecord, openMicrophone } from './microphone';

/** A track the browser would show as an open microphone. */
class FakeTrack {
  readyState = 'live';
  muted = false;
  stop = vi.fn(() => {
    this.readyState = 'ended';
  });
}

class FakeNode {
  static last: FakeNode;
  port: { onmessage: ((event: { data: Float32Array[] }) => void) | null } = { onmessage: null };
  connect = vi.fn((next: unknown) => next);
  constructor(
    readonly context: unknown,
    readonly processor: string,
  ) {
    FakeNode.last = this;
  }
}

class FakeContext {
  static last: FakeContext;
  sampleRate = 44_100;
  state = 'suspended';
  destination = {};
  audioWorklet = { addModule: vi.fn(async (_url: string) => {}) };
  resume = vi.fn(async () => {
    this.state = 'running';
  });
  close = vi.fn(async () => {
    this.state = 'closed';
  });
  createMediaStreamSource = vi.fn(() => ({ connect: (next: unknown) => next }));
  constructor() {
    FakeContext.last = this;
  }
}

describe('the microphone of this browser (PM-WF-24)', () => {
  let track: FakeTrack;
  let getUserMedia: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    track = new FakeTrack();
    getUserMedia = vi.fn(async () => ({ getTracks: () => [track], getAudioTracks: () => [track] }));
    vi.stubGlobal('AudioContext', FakeContext);
    vi.stubGlobal('AudioWorkletNode', FakeNode);
    vi.stubGlobal('navigator', { mediaDevices: { getUserMedia } });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('can record where the page has a microphone to ask for', () => {
    expect(canRecord()).toBe(true);
    vi.stubGlobal('navigator', {});
    expect(canRecord()).toBe(false);
  });

  it('passes the samples on with the rate of the device until it is closed', async () => {
    const onsamples = vi.fn();
    const block = [new Float32Array([0.5])];

    const source = await openMicrophone(onsamples, new AbortController().signal);
    FakeNode.last.port.onmessage?.({ data: block });

    expect(getUserMedia).toHaveBeenCalledExactlyOnceWith({ audio: true });
    expect(source.sampleRate).toBe(44_100);
    expect(FakeNode.last.processor).toBe('pm-recorder');
    expect(onsamples).toHaveBeenCalledExactlyOnceWith(block);
    expect(track.stop).not.toHaveBeenCalled();

    source.close();

    expect(track.stop).toHaveBeenCalledOnce();
    expect(FakeContext.last.close).toHaveBeenCalledOnce();
    expect(FakeNode.last.port.onmessage).toBeNull();
  });

  it.each([
    ['unplugged', () => (track.readyState = 'ended')],
    ['muted by the system', () => (track.muted = true)],
  ])(
    'counts no sample of a device that is %s, whose graph runs on with zeros',
    async (_, change) => {
      const onsamples = vi.fn();
      await openMicrophone(onsamples, new AbortController().signal);

      change();
      FakeNode.last.port.onmessage?.({ data: [new Float32Array(8)] });

      expect(onsamples).not.toHaveBeenCalled();
    },
  );

  it('closes the track and answers the error where the worklet does not load', async () => {
    const refused = new Error('refused');
    vi.stubGlobal(
      'AudioContext',
      class extends FakeContext {
        audioWorklet = { addModule: vi.fn().mockRejectedValue(refused) };
      },
    );

    await expect(openMicrophone(vi.fn(), new AbortController().signal)).rejects.toBe(refused);

    expect(track.stop).toHaveBeenCalledOnce();
    expect(FakeContext.last.close).toHaveBeenCalledOnce();
  });

  it.each([
    ['asks for the permission', { getUserMedia: true }],
    ['loads the worklet', { addModule: true }],
    ['starts the graph', { resume: true }],
  ])('closes everything at once when it is cancelled while the browser %s', async (_, held) => {
    const never = () => new Promise<never>(() => {});
    let allow = (): void => {};
    if ('getUserMedia' in held) {
      const stream = { getTracks: () => [track], getAudioTracks: () => [track] };
      getUserMedia.mockReturnValue(new Promise((resolve) => (allow = () => resolve(stream))));
    }
    vi.stubGlobal(
      'AudioContext',
      class extends FakeContext {
        audioWorklet = { addModule: vi.fn('addModule' in held ? never : async () => {}) };
        resume = vi.fn('resume' in held ? never : async () => {});
      },
    );
    const cancelled = new AbortController();
    const opening = openMicrophone(vi.fn(), cancelled.signal).catch((error: unknown) => error);
    const reached = 'resume' in held ? 'resume' : 'addModule';
    await vi.waitFor(() =>
      expect(
        'getUserMedia' in held
          ? getUserMedia
          : reached === 'resume'
            ? FakeContext.last.resume
            : FakeContext.last.audioWorklet.addModule,
      ).toHaveBeenCalled(),
    );

    cancelled.abort();

    expect(FakeContext.last.close).toHaveBeenCalledOnce();
    if ('getUserMedia' in held) {
      allow();
      await expect(opening).resolves.toMatchObject({ name: 'AbortError' });
    }
    expect(track.stop).toHaveBeenCalled();
  });

  it('answers the refusal of the permission and leaves nothing open', async () => {
    const refusal = new DOMException('no', 'NotAllowedError');
    getUserMedia.mockRejectedValue(refusal);

    await expect(openMicrophone(vi.fn(), new AbortController().signal)).rejects.toBe(refusal);

    expect(FakeContext.last.close).toHaveBeenCalledOnce();
  });
});

describe('the worklet of the recorder', () => {
  interface Processor {
    port: { postMessage: ReturnType<typeof vi.fn> };
    process: (inputs: Float32Array[][]) => boolean;
  }

  /** Loads the file with the two globals the browser gives a worklet. */
  async function load(): Promise<{ name: string; processor: Processor }> {
    const registerProcessor = vi.fn();
    vi.stubGlobal('registerProcessor', registerProcessor);
    vi.stubGlobal(
      'AudioWorkletProcessor',
      class {
        port = { postMessage: vi.fn() };
      },
    );
    vi.resetModules();
    await import('./recorder-worklet.js');
    const [name, Type] = registerProcessor.mock.calls[0] as [string, new () => Processor];
    return { name, processor: new Type() };
  }

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  const quantum = (level: number) => new Float32Array(128).fill(level);

  it('sends blocks of 2048 frames with every channel', async () => {
    const { name, processor } = await load();
    expect(name).toBe('pm-recorder');

    for (let count = 0; count < 15; count++) processor.process([[quantum(0.25), quantum(0.5)]]);
    expect(processor.port.postMessage).not.toHaveBeenCalled();
    expect(processor.process([[quantum(0.25), quantum(0.5)]])).toBe(true);

    const [block] = processor.port.postMessage.mock.calls[0] as [Float32Array[]];
    expect(block.map((channel) => channel.length)).toEqual([2048, 2048]);
    expect(block.map((channel) => channel[2047])).toEqual([0.25, 0.5]);
  });

  it('sends nothing while no source delivers', async () => {
    const { processor } = await load();

    for (let count = 0; count < 100; count++) processor.process([[]]);

    expect(processor.port.postMessage).not.toHaveBeenCalled();
  });

  it('sends what it has when the number of channels changes', async () => {
    const { processor } = await load();
    processor.process([[quantum(0.5)]]);

    processor.process([[quantum(0.25), quantum(0.25)]]);

    const [block] = processor.port.postMessage.mock.calls[0] as [Float32Array[]];
    expect(block.map((channel) => channel.length)).toEqual([128]);
  });
});
