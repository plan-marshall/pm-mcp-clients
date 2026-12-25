import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { FakeMicrophone } from '../test/voice';
import { createRecorder, type Recording, type RecordingProgress } from './recorder';

/** The seconds one block of the worklet covers at the lowest rate the tests use. */
const ONE_BLOCK_S = FakeMicrophone.BLOCK_FRAMES / 44_100;

/** What the header of a WAV file says, read back byte by byte. */
function headerOf(wav: Recording) {
  const view = new DataView(wav.buffer);
  const name = (offset: number) => String.fromCharCode(...wav.subarray(offset, offset + 4));
  return {
    riff: name(0),
    riffBytes: view.getUint32(4, true),
    wave: name(8),
    format: name(12),
    formatBytes: view.getUint32(16, true),
    tag: view.getUint16(20, true),
    channels: view.getUint16(22, true),
    rate: view.getUint32(24, true),
    bytesPerSecond: view.getUint32(28, true),
    bytesPerFrame: view.getUint16(32, true),
    bits: view.getUint16(34, true),
    data: name(36),
    dataBytes: view.getUint32(40, true),
  };
}

function samplesOf(wav: Recording): number[] {
  const view = new DataView(wav.buffer);
  return Array.from(
    { length: (wav.length - 44) / 2 },
    (_, index) => view.getInt16(44 + index * 2, true) / 0x7fff,
  );
}

/** The amplitude of one frequency in the middle of a recording, away from its edges. */
function amplitudeAt(wav: Recording, frequency: number): number {
  const samples = samplesOf(wav).slice(1600, 1600 + 8000);
  let real = 0;
  let imaginary = 0;
  samples.forEach((sample, index) => {
    const angle = (2 * Math.PI * frequency * index) / 16_000;
    real += sample * Math.cos(angle);
    imaginary += sample * Math.sin(angle);
  });
  return (2 * Math.hypot(real, imaginary)) / samples.length;
}

function recorderOn(microphone: FakeMicrophone) {
  const progress: RecordingProgress[] = [];
  const onended = vi.fn<(recording: Recording | null) => void>();
  const recorder = createRecorder(microphone.open, {
    onprogress: (next) => progress.push(next),
    onended,
  });
  return { recorder, progress, onended };
}

async function record(microphone: FakeMicrophone, feed: () => void): Promise<Recording> {
  const { recorder } = recorderOn(microphone);
  await recorder.start();
  feed();
  const recording = recorder.stop();
  if (recording === null) throw new Error('The recording holds no sample');
  return recording;
}

describe('the recorder (PM-WF-24)', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe('the WAV', () => {
    it.each([
      { rate: 44_100, channels: 1 },
      { rate: 44_100, channels: 2 },
      { rate: 48_000, channels: 1 },
      { rate: 48_000, channels: 2 },
      { rate: 16_000, channels: 1 },
      { rate: 8_000, channels: 1 },
    ])('holds the tone fed at $rate Hz on $channels channel(s)', async ({ rate, channels }) => {
      const microphone = new FakeMicrophone(rate);

      const wav = await record(microphone, () => microphone.tone(1000, 1, channels));

      expect(amplitudeAt(wav, 1000)).toBeCloseTo(0.5, 2);
      expect(amplitudeAt(wav, 2000)).toBeLessThan(0.001);
      expect(Math.abs(samplesOf(wav).length / 16_000 - 1)).toBeLessThan(ONE_BLOCK_S);
    });

    it('says 16 kHz, one channel and 16 bit in its header, with its own lengths', async () => {
      const microphone = new FakeMicrophone(44_100);

      const wav = await record(microphone, () => microphone.tone(1000, 0.5, 2));

      expect(headerOf(wav)).toEqual({
        riff: 'RIFF',
        riffBytes: wav.length - 8,
        wave: 'WAVE',
        format: 'fmt ',
        formatBytes: 16,
        tag: 1,
        channels: 1,
        rate: 16_000,
        bytesPerSecond: 32_000,
        bytesPerFrame: 2,
        bits: 16,
        data: 'data',
        dataBytes: wav.length - 44,
      });
    });

    it.each([44_100, 48_000])(
      'filters a tone of 10 kHz at %i Hz instead of bringing it back as one of 6 kHz',
      async (rate) => {
        const microphone = new FakeMicrophone(rate);

        const wav = await record(microphone, () => microphone.tone(10_000, 1));

        expect(amplitudeAt(wav, 6_000)).toBeLessThan(0.001);
        expect(Math.max(...samplesOf(wav).slice(1600, 9600).map(Math.abs))).toBeLessThan(0.001);
      },
    );

    it('cuts what is louder than a sample can hold', async () => {
      const microphone = new FakeMicrophone(16_000);

      const wav = await record(microphone, () => {
        for (let count = 0; count < 4; count++) microphone.block(3);
      });

      expect(Math.max(...samplesOf(wav))).toBe(1);
    });
  });

  describe('every way out closes the microphone', () => {
    it('stop', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, onended } = recorderOn(microphone);
      await recorder.start();
      expect(microphone.isOpen).toBe(true);
      microphone.block();

      expect(recorder.stop()).not.toBeNull();

      expect(microphone.isOpen).toBe(false);
      expect(onended).not.toHaveBeenCalled();
    });

    it('cancel, which answers nothing', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, onended } = recorderOn(microphone);
      await recorder.start();
      microphone.block();

      recorder.cancel();

      expect(microphone.isOpen).toBe(false);
      expect(recorder.stop()).toBeNull();
      await vi.advanceTimersByTimeAsync(130_000);
      expect(onended).not.toHaveBeenCalled();
    });

    it('cancel while the browser still asks for the permission', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, progress } = recorderOn(microphone);

      const started = recorder.start();
      recorder.cancel();

      await expect(started).resolves.toBe(false);
      expect(microphone.opened).toBe(1);
      expect(microphone.isOpen).toBe(false);
      expect(progress).toEqual([]);
    });

    it('cancel while the opened device is still set up', async () => {
      let signal: AbortSignal | undefined;
      const recorder = createRecorder(
        (_, given) => {
          signal = given;
          return new Promise((_resolve, reject) =>
            given.addEventListener('abort', () => reject(given.reason as Error)),
          );
        },
        { onprogress: vi.fn(), onended: vi.fn() },
      );
      const started = recorder.start();

      recorder.cancel();

      expect(signal?.aborted).toBe(true);
      await expect(started).resolves.toBe(false);
    });

    it('its own end at 120 seconds, with 120 seconds of samples at most', async () => {
      const microphone = new FakeMicrophone(16_000);
      const { recorder, onended } = recorderOn(microphone);
      await recorder.start();
      for (let second = 0; second < 119; second++) {
        await vi.advanceTimersByTimeAsync(1000);
        // A device whose clock runs fast delivers more than a second of samples per second.
        microphone.tone(1000, 1.05);
      }
      await vi.advanceTimersByTimeAsync(999);
      expect(onended).not.toHaveBeenCalled();
      expect(microphone.isOpen).toBe(true);

      await vi.advanceTimersByTimeAsync(1);

      expect(onended).toHaveBeenCalledOnce();
      expect(microphone.isOpen).toBe(false);
      expect(samplesOf(onended.mock.calls[0][0] as Recording)).toHaveLength(120 * 16_000);
    });
  });

  it('reports the loudest sample and the time of each block', async () => {
    const microphone = new FakeMicrophone();
    const { recorder, progress } = recorderOn(microphone);
    await recorder.start();
    await vi.advanceTimersByTimeAsync(1000);

    microphone.block(-0.25);

    expect(progress.at(-1)).toEqual({ level: 0.25, elapsedMs: 1000, silent: false });
    recorder.cancel();
  });

  // The device is unplugged or muted by the system and raises no error: three packets and then
  // none, or none at all (`walidboulanouar/freefall` issue #1156). A dictation into nothing must
  // say so, a pause in a quiet room must not, and a late sample belongs to no later recording.
  describe('a microphone that delivers nothing', () => {
    it('shows after 2 s without any sample and ends 10 s later with nothing', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, progress, onended } = recorderOn(microphone);
      await recorder.start();

      await vi.advanceTimersByTimeAsync(1999);
      expect(progress.at(-1)?.silent).toBe(false);
      await vi.advanceTimersByTimeAsync(1);
      expect(progress.at(-1)?.silent).toBe(true);

      await vi.advanceTimersByTimeAsync(9999);
      expect(onended).not.toHaveBeenCalled();
      await vi.advanceTimersByTimeAsync(1);

      expect(onended).toHaveBeenCalledExactlyOnceWith(null);
      expect(microphone.isOpen).toBe(false);
    });

    it('shows when the samples stop and hands on once what was recorded', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, progress, onended } = recorderOn(microphone);
      await recorder.start();
      for (let packet = 0; packet < 3; packet++) microphone.block();

      await vi.advanceTimersByTimeAsync(2000);
      expect(progress.at(-1)?.silent).toBe(true);
      await vi.advanceTimersByTimeAsync(60_000);

      expect(onended).toHaveBeenCalledOnce();
      const recorded = samplesOf(onended.mock.calls[0][0] as Recording);
      expect(recorded).toHaveLength((3 * FakeMicrophone.BLOCK_FRAMES) / 3);
    });

    it('is forgotten when samples come again, and the recording goes on', async () => {
      const microphone = new FakeMicrophone();
      const { recorder, progress, onended } = recorderOn(microphone);
      await recorder.start();
      await vi.advanceTimersByTimeAsync(8000);
      expect(progress.at(-1)?.silent).toBe(true);

      microphone.block();

      expect(progress.at(-1)?.silent).toBe(false);
      await vi.advanceTimersByTimeAsync(11_000);
      expect(onended).not.toHaveBeenCalled();
      recorder.cancel();
    });

    it('changes nothing when a sample of an ended recording arrives late', async () => {
      const microphone = new FakeMicrophone();
      const first = recorderOn(microphone);
      await first.recorder.start();
      const lateBlock = microphone.block.bind(microphone);
      first.recorder.cancel();
      const reports = first.progress.length;

      lateBlock();

      expect(first.progress).toHaveLength(reports);
      expect(first.recorder.stop()).toBeNull();
    });

    it('is no quiet room: two minutes of level zero show nothing and end at the limit', async () => {
      const microphone = new FakeMicrophone(16_000);
      const { recorder, progress, onended } = recorderOn(microphone);
      await recorder.start();

      for (let second = 0; second < 120; second++) {
        expect(onended).not.toHaveBeenCalled();
        microphone.block(0);
        await vi.advanceTimersByTimeAsync(1000);
      }

      expect(progress.some((report) => report.silent)).toBe(false);
      expect(progress.every((report) => report.level === 0)).toBe(true);
      expect(onended).toHaveBeenCalledOnce();
      expect(onended.mock.calls[0][0]).not.toBeNull();
    });
  });
});
