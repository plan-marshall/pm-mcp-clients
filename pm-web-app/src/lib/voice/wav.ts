/**
 * The form a recording is sent in (PM-WF-24): a WAV file of 16-bit samples with one channel.
 */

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
