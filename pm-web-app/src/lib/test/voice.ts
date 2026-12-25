import { vi } from 'vitest';
import { apiClient } from '../api/client';
import { runtimeStore } from '../stores/runtime';
import { chooseVoiceMethod } from '../voice/preferences';
import type { OpenSource, SampleSource } from '../voice/recorder';

/**
 * A source of samples a test feeds, in place of the microphone. The samples are generated tones,
 * never a person's voice.
 */
export class FakeMicrophone {
  /** The frames of one block, as the worklet sends them. */
  static readonly BLOCK_FRAMES = 2048;

  /** Whether the device is open now. */
  isOpen = false;
  /** How often it was opened. */
  opened = 0;
  /** The failure the next opening answers with. */
  failure: unknown = null;
  private deliver: (channels: readonly Float32Array[]) => void = () => {};

  constructor(readonly sampleRate = 48_000) {}

  /** Opens the source, as `openMicrophone` does. */
  readonly open: OpenSource = async (onsamples): Promise<SampleSource> => {
    if (this.failure !== null) {
      throw this.failure;
    }
    this.opened += 1;
    this.isOpen = true;
    this.deliver = onsamples;
    return {
      sampleRate: this.sampleRate,
      close: () => {
        this.isOpen = false;
      },
    };
  };

  /** Delivers one block of samples of one level, also after the source was closed. */
  block(level = 0.5, channels = 1): void {
    this.deliver(
      Array.from({ length: channels }, () =>
        new Float32Array(FakeMicrophone.BLOCK_FRAMES).fill(level),
      ),
    );
  }

  /** Delivers a tone in blocks, the same on every channel. */
  tone(frequency: number, seconds: number, channels = 1): void {
    const frames = Math.round(this.sampleRate * seconds);
    for (let from = 0; from < frames; from += FakeMicrophone.BLOCK_FRAMES) {
      const length = Math.min(FakeMicrophone.BLOCK_FRAMES, frames - from);
      const samples = Float32Array.from(
        { length },
        (_, index) => 0.5 * Math.sin((2 * Math.PI * frequency * (from + index)) / this.sampleRate),
      );
      this.deliver(Array.from({ length: channels }, () => samples.slice()));
    }
  }
}

/** @param field a text area @returns its microphone button, or `null` where the field has none. */
export function microphoneOf(field: HTMLElement): HTMLElement | null {
  const frame = field.closest('.compose, .field') ?? field.parentElement;
  return frame?.querySelector<HTMLElement>('[data-testid="voice-start"]') ?? null;
}

/** What the machine hears in every dictation of {@link allowDictation}. */
const HEARD = 'Add a retry.';

/**
 * Lets this machine and this browser dictate with the local model, over a device that delivers what
 * the test says into it. The test takes the globals back with `vi.unstubAllGlobals()`.
 *
 * @returns `sentFrom` dictates into a field and answers what was sent once the text stands in the
 *     field; `stopIn` dictates into it and leaves the text to `answer`
 */
export function allowDictation(): {
  sentFrom: (field: HTMLElement) => Promise<{ project?: string; language?: string }>;
  stopIn: (field: HTMLElement) => Promise<{ answer: () => void }>;
} {
  const port: { onmessage: ((event: unknown) => void) | null } = { onmessage: null };
  const track = { readyState: 'live', muted: false, stop: () => {} };
  vi.stubGlobal(
    'AudioContext',
    class {
      state = 'running';
      sampleRate = 48_000;
      destination = {};
      audioWorklet = { addModule: async () => {} };
      close = async () => {};
      createMediaStreamSource = () => ({ connect: (next: unknown) => next });
    },
  );
  vi.stubGlobal(
    'AudioWorkletNode',
    class {
      port = port;
      connect(next: unknown): unknown {
        return next;
      }
    },
  );
  Object.defineProperty(navigator, 'mediaDevices', {
    configurable: true,
    value: {
      getUserMedia: async () => ({ getTracks: () => [track], getAudioTracks: () => [track] }),
    },
  });
  const transcribe = vi.spyOn(apiClient, 'transcribe').mockResolvedValue(HEARD);
  runtimeStore.update((state) => ({
    ...state,
    machineSpeech: { methods: [{ method: 'local', allowed: true, available: true }] },
  }));
  chooseVoiceMethod('local');
  const dictateInto = async (
    field: HTMLElement,
  ): Promise<{ project?: string; language?: string }> => {
    const before = transcribe.mock.calls.length;
    const microphone = await vi.waitFor(() => {
      const found = microphoneOf(field);
      if (!found) throw new Error('The field has no microphone');
      return found;
    });
    const frame = microphone.closest('.compose, .field') as HTMLElement;
    const press = (testid: string) =>
      frame.querySelector<HTMLElement>(`[data-testid="${testid}"]`)?.click();
    microphone.click();
    await vi.waitFor(() => {
      if (!frame.querySelector('[data-testid="voice-time"]')) throw new Error('Not recording');
    });
    port.onmessage?.({ data: [new Float32Array(FakeMicrophone.BLOCK_FRAMES)] });
    press('voice-stop');
    await vi.waitFor(() => {
      if (transcribe.mock.calls.length === before) throw new Error('Nothing was sent');
    });
    return transcribe.mock.calls[before][2];
  };
  return {
    async sentFrom(field) {
      const sent = await dictateInto(field);
      await vi.waitFor(() => {
        if (!(field as HTMLTextAreaElement).value.includes(HEARD)) throw new Error('No text yet');
      });
      return sent;
    },
    async stopIn(field) {
      let answer = (): void => {};
      transcribe.mockReturnValueOnce(new Promise((resolve) => (answer = () => resolve(HEARD))));
      await dictateInto(field);
      return { answer };
    },
  };
}
