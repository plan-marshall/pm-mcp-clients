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
