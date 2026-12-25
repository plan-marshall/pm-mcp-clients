/**
 * From the samples of a device to the file a transcription takes (PM-WF-24): 16 kHz, whatever rate
 * the device delivers, as a WAV of 16-bit samples with one channel.
 *
 * Every output sample is a windowed-sinc average of the input around it, so what lies above half
 * the output rate is filtered out before samples are dropped: a 10 kHz tone is gone instead of
 * coming back as a 6 kHz one. The conversion runs block by block as the samples arrive, so the end
 * of a long recording costs no more than the end of a short one.
 */

/** The rate a transcription takes, in Hz. */
export const SPEECH_RATE = 16_000;

/** The zero crossings of the filter on each side; more make its edge steeper. */
const CROSSINGS = 32;

/** The filter's edge as a share of the lower of the two rates: 7.2 kHz at 16 kHz. */
const CUTOFF = 0.45;

/** Converts one recording; a new recording takes a new one. */
export interface Resampler {
  /**
   * @param block the next input samples
   * @returns the output samples they complete
   */
  push: (block: Float32Array) => Float32Array;
  /** @returns the output samples that waited for input after the last block */
  end: () => Float32Array;
}

/** @param a a whole number @param b a whole number @returns their greatest common divisor */
function greatestCommonDivisor(a: number, b: number): number {
  let [high, low] = [a, b];
  while (low !== 0) {
    [high, low] = [low, high % low];
  }
  return high;
}

/**
 * @param distance the distance of an input sample from the output sample, in input samples
 * @param reach the distance the filter ends at
 * @param cutoff the filter's edge as a share of the input rate
 * @returns the weight of the input sample
 */
function weightAt(distance: number, reach: number, cutoff: number): number {
  const position = distance / reach;
  if (Math.abs(position) >= 1) {
    return 0;
  }
  const window =
    0.42 + 0.5 * Math.cos(Math.PI * position) + 0.08 * Math.cos(2 * Math.PI * position);
  const angle = 2 * Math.PI * cutoff * distance;
  return window * (angle === 0 ? 1 : Math.sin(angle) / angle);
}

/**
 * @param fraction where the output sample lies between two input samples, 0 to 1
 * @param reach the samples the filter takes on each side
 * @param cutoff the filter's edge as a share of the input rate
 * @returns the weights of the input samples around it; they add up to 1
 */
function weightsFor(fraction: number, reach: number, cutoff: number): Float32Array {
  const weights = Float32Array.from({ length: 2 * reach }, (_, index) =>
    weightAt(fraction + reach - 1 - index, reach, cutoff),
  );
  const sum = weights.reduce((total, weight) => total + weight, 0);
  return weights.map((weight) => weight / sum);
}

/**
 * @param inputRate the rate the device delivers, in Hz
 * @param outputRate the rate to convert to, in Hz
 * @returns the converter of one recording
 */
export function createResampler(inputRate: number, outputRate = SPEECH_RATE): Resampler {
  const rate = Math.round(inputRate);
  const divisor = greatestCommonDivisor(rate, outputRate);
  /** The output sample `n` lies at the input position `n * step / phases`. */
  const step = rate / divisor;
  const phases = outputRate / divisor;
  const reach = Math.ceil(CROSSINGS * Math.max(1, rate / outputRate));
  const cutoff = (CUTOFF * Math.min(rate, outputRate)) / rate;
  const weightsOfPhase = new Map<number, Float32Array>();

  /** The input still needed, beginning `reach - 1` samples of silence before the recording. */
  let pending = new Float32Array(reach - 1);
  /** The input position of `pending[0]`. */
  let pendingStart = 1 - reach;
  let received = 0;
  let produced = 0;

  function weights(phase: number): Float32Array {
    let found = weightsOfPhase.get(phase);
    if (!found) {
      found = weightsFor(phase / phases, reach, cutoff);
      weightsOfPhase.set(phase, found);
    }
    return found;
  }

  /** Produces every output sample before `limit` whose input is complete. */
  function produce(limit: number): Float32Array {
    const output: number[] = [];
    for (;;) {
      const scaled = produced * step;
      const base = Math.floor(scaled / phases);
      const from = base - reach + 1 - pendingStart;
      if (base >= limit || from + 2 * reach > pending.length) {
        break;
      }
      const taps = weights(scaled % phases);
      let sum = 0;
      for (let index = 0; index < taps.length; index++) {
        sum += taps[index] * pending[from + index];
      }
      output.push(sum);
      produced += 1;
    }
    const base = Math.floor((produced * step) / phases);
    const spent = Math.min(pending.length, Math.max(0, base - reach + 1 - pendingStart));
    pending = pending.slice(spent);
    pendingStart += spent;
    return Float32Array.from(output);
  }

  function append(block: Float32Array): void {
    const joined = new Float32Array(pending.length + block.length);
    joined.set(pending);
    joined.set(block, pending.length);
    pending = joined;
  }

  return {
    push(block: Float32Array): Float32Array {
      append(block);
      received += block.length;
      return produce(received);
    },
    end(): Float32Array {
      append(new Float32Array(reach));
      return produce(received);
    },
  };
}

const HEADER_BYTES = 44;
const BYTES_PER_SAMPLE = 2;
/** The format tag of uncompressed samples. */
const PCM = 1;

/** Writes the four letters of a chunk's name. */
function writeName(view: DataView, offset: number, name: string): void {
  for (let index = 0; index < name.length; index++) {
    view.setUint8(offset + index, name.codePointAt(index) ?? 0);
  }
}

/**
 * @param samples the samples of one channel, between -1 and 1; louder ones are cut there
 * @param sampleRate their rate in Hz
 * @returns the WAV file
 */
export function encodeWav(samples: Float32Array, sampleRate: number): Uint8Array<ArrayBuffer> {
  const dataBytes = samples.length * BYTES_PER_SAMPLE;
  const buffer = new ArrayBuffer(HEADER_BYTES + dataBytes);
  const view = new DataView(buffer);
  writeName(view, 0, 'RIFF');
  view.setUint32(4, HEADER_BYTES - 8 + dataBytes, true);
  writeName(view, 8, 'WAVE');
  writeName(view, 12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, PCM, true);
  view.setUint16(22, 1, true);
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * BYTES_PER_SAMPLE, true);
  view.setUint16(32, BYTES_PER_SAMPLE, true);
  view.setUint16(34, 8 * BYTES_PER_SAMPLE, true);
  writeName(view, 36, 'data');
  view.setUint32(40, dataBytes, true);
  for (let index = 0; index < samples.length; index++) {
    const sample = Math.max(-1, Math.min(1, samples[index]));
    view.setInt16(HEADER_BYTES + index * BYTES_PER_SAMPLE, Math.round(sample * 0x7fff), true);
  }
  return new Uint8Array(buffer);
}
