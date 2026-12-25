import { createResampler, SPEECH_RATE, type Resampler } from './resample';
import { encodeWav } from './wav';

/**
 * The recorder of the app's microphone (PM-WF-24), without any user interface: it opens a source of
 * samples, reports the level and the time, and answers a WAV of 16 kHz with one channel.
 *
 * A recording lives in memory only. Every way out closes the source, so the browser's sign of an
 * open microphone goes. Whether the microphone delivers anything is told by the samples that
 * arrive, never by their level: a quiet room delivers samples, a dead device none.
 */

/** The longest recording a transcription takes. */
export const LONGEST_RECORDING_MS = 120_000;

/** How long no sample may arrive before the recording counts as silent. */
export const NO_SAMPLES_MS = 2_000;

/** How long a silent recording goes on before it ends by itself. */
export const SILENT_END_MS = 10_000;

/** How often the time and the arrival of samples are looked at. */
const TICK_MS = 250;

/** A finished recording as it is sent. */
export type Recording = Uint8Array<ArrayBuffer>;

/** An open source of samples. */
export interface SampleSource {
  /** The rate of its samples in Hz. */
  readonly sampleRate: number;
  /** Closes the device. */
  close: () => void;
}

/**
 * Opens a source of samples.
 *
 * @param onsamples receives each block, one array per channel; called only after the source opened
 * @param signal closes the source at once, also while it is still opening
 * @returns the open source; rejects where the device cannot be opened
 */
export type OpenSource = (
  onsamples: (channels: readonly Float32Array[]) => void,
  signal: AbortSignal,
) => Promise<SampleSource>;

/** What a running recording reports. */
export interface RecordingProgress {
  /** The loudest sample of the last block, 0 to 1. */
  level: number;
  /** The time since the microphone opened. */
  elapsedMs: number;
  /** Whether the microphone has delivered nothing for {@link NO_SAMPLES_MS}. */
  silent: boolean;
}

/** What the recorder tells its caller. */
export interface RecorderHandlers {
  onprogress: (progress: RecordingProgress) => void;
  /**
   * Told when the recording ended by itself: at its longest, or because no samples came any more.
   * The recording is `null` where it holds none.
   */
  onended: (recording: Recording | null) => void;
}

/** One recording: started once, ended once. */
export interface Recorder {
  /**
   * Opens the microphone.
   *
   * @returns whether the recording runs; `false` where it was cancelled while the device opened.
   *     Rejects where the device cannot be opened.
   */
  start: () => Promise<boolean>;
  /** Ends the recording. @returns the recording, or `null` where it holds no sample */
  stop: () => Recording | null;
  /** Ends the recording and drops it. */
  cancel: () => void;
}

/** @param channels the channels of one block @returns their average */
function mixToOneChannel(channels: readonly Float32Array[]): Float32Array {
  const [first, ...others] = channels;
  if (!first || others.length === 0) {
    return first ?? new Float32Array(0);
  }
  return first.map(
    (sample, index) =>
      others.reduce((sum, channel) => sum + channel[index], sample) / channels.length,
  );
}

/** @param samples a block of samples @returns the loudest of them, 0 to 1 */
function loudestOf(samples: Float32Array): number {
  return Math.min(
    1,
    samples.reduce((loudest, sample) => Math.max(loudest, Math.abs(sample)), 0),
  );
}

/** @param blocks blocks of samples @param limit the most samples to take @returns them joined */
function joined(blocks: readonly Float32Array[], limit: number): Float32Array {
  const length = blocks.reduce((sum, block) => sum + block.length, 0);
  const all = new Float32Array(length);
  let offset = 0;
  for (const block of blocks) {
    all.set(block, offset);
    offset += block.length;
  }
  return all.subarray(0, limit);
}

/**
 * @param open opens the microphone
 * @param handlers what the caller is told
 * @returns the recorder of one recording
 */
export function createRecorder(open: OpenSource, handlers: RecorderHandlers): Recorder {
  const life = new AbortController();
  let source: SampleSource | null = null;
  let resampler: Resampler | null = null;
  let timer: ReturnType<typeof setInterval> | undefined;
  let ended = false;
  const blocks: Float32Array[] = [];
  let level = 0;
  let openedAt = 0;
  let lastSampleAt = 0;

  /** Closes the device; a block that arrives later changes nothing. */
  function close(): void {
    ended = true;
    clearInterval(timer);
    life.abort();
    source?.close();
    source = null;
  }

  function finish(): Recording | null {
    if (ended) {
      return null;
    }
    close();
    if (!resampler || blocks.length === 0) {
      return null;
    }
    blocks.push(resampler.end());
    const longest = (LONGEST_RECORDING_MS / 1000) * SPEECH_RATE;
    const recording = encodeWav(joined(blocks, longest), SPEECH_RATE);
    blocks.length = 0;
    return recording;
  }

  function report(): void {
    const now = performance.now();
    handlers.onprogress({
      level,
      elapsedMs: now - openedAt,
      silent: now - lastSampleAt >= NO_SAMPLES_MS,
    });
  }

  function onsamples(channels: readonly Float32Array[]): void {
    if (ended || !resampler || !channels[0]?.length) {
      return;
    }
    const block = mixToOneChannel(channels);
    lastSampleAt = performance.now();
    level = loudestOf(block);
    blocks.push(resampler.push(block));
    report();
  }

  function tick(): void {
    const now = performance.now();
    const tooLong = now - openedAt >= LONGEST_RECORDING_MS;
    const dead = now - lastSampleAt >= NO_SAMPLES_MS + SILENT_END_MS;
    if (tooLong || dead) {
      handlers.onended(finish());
    } else {
      report();
    }
  }

  return {
    async start(): Promise<boolean> {
      let opened: SampleSource;
      try {
        opened = await open(onsamples, life.signal);
      } catch (error) {
        // An opening that was cancelled is no failure.
        if (ended) return false;
        throw error;
      }
      if (ended) {
        opened.close();
        return false;
      }
      source = opened;
      resampler = createResampler(opened.sampleRate);
      openedAt = performance.now();
      lastSampleAt = openedAt;
      timer = setInterval(tick, TICK_MS);
      report();
      return true;
    },
    stop: finish,
    cancel(): void {
      close();
      blocks.length = 0;
    },
  };
}
