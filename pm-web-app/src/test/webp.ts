/**
 * Reads what a test needs of a lossy WebP file: its size and its transparency.
 *
 * The colours (`VP8`) are not read. The transparency (`ALPH`) lies beside them, stored as the green
 * part of a picture without loss. The format is RFC 9649; the names below follow it.
 */

/** The size of a picture, in px. */
export interface Size {
  readonly width: number;
  readonly height: number;
}

/** The transparency of a picture: one value a pixel, row by row, `0` is clear and `255` is solid. */
export interface Alpha extends Size {
  readonly alpha: Uint8Array;
}

/** Reads bits, the lowest of each byte first. */
class Bits {
  private readonly bytes: Uint8Array;
  private place = 0;

  constructor(bytes: Uint8Array) {
    this.bytes = bytes;
  }

  read(count: number): number {
    if (this.place + count > 8 * this.bytes.length) {
      throw new Error('not a WebP file: it ends too early');
    }
    let value = 0;
    for (let bit = 0; bit < count; bit++) {
      value |= ((this.bytes[this.place >> 3] >> (this.place & 7)) & 1) << bit;
      this.place++;
    }
    return value;
  }
}

/** A canonical prefix code, read a bit at a time. */
class PrefixCode {
  private readonly perLength = new Uint16Array(16);
  private readonly symbols: number[] = [];

  constructor(lengths: ArrayLike<number>) {
    for (let length = 1; length < 16; length++) {
      for (let symbol = 0; symbol < lengths.length; symbol++) {
        if (lengths[symbol] === length) {
          this.perLength[length]++;
          this.symbols.push(symbol);
        }
      }
    }
    if (this.symbols.length === 0)
      throw new Error('not a WebP file: a prefix code without a symbol');
  }

  read(bits: Bits): number {
    if (this.symbols.length === 1) return this.symbols[0]; // a single symbol takes no bits
    let code = 0;
    let first = 0;
    let index = 0;
    for (let length = 1; length < 16; length++) {
      code |= bits.read(1);
      const count = this.perLength[length];
      if (code - first < count) return this.symbols[index + code - first];
      index += count;
      first = (first + count) << 1;
      code <<= 1;
    }
    throw new Error('not a WebP file: a prefix code without an end');
  }
}

const LENGTH_ORDER = [17, 18, 0, 1, 2, 3, 4, 5, 16, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15];

/** Reads the lengths of a code of one or two symbols, which are named one by one. */
function readFewLengths(bits: Bits, alphabet: number): Uint8Array {
  const lengths = new Uint8Array(alphabet);
  const two = bits.read(1) === 1;
  lengths[bits.read(bits.read(1) === 1 ? 8 : 1)] = 1;
  if (two) lengths[bits.read(8)] = 1;
  return lengths;
}

/** How often the length of a symbol above 15 is repeated. */
function readTimes(bits: Bits, symbol: number): number {
  if (symbol === 16) return 3 + bits.read(2);
  return symbol === 17 ? 3 + bits.read(3) : 11 + bits.read(7);
}

function readLengths(bits: Bits, alphabet: number): Uint8Array {
  if (bits.read(1) === 1) return readFewLengths(bits, alphabet);
  const lengths = new Uint8Array(alphabet);
  const ofLengths = new Uint8Array(19);
  const count = 4 + bits.read(4);
  for (let index = 0; index < count; index++) ofLengths[LENGTH_ORDER[index]] = bits.read(3);
  const code = new PrefixCode(ofLengths);
  let left = bits.read(1) === 1 ? 2 + bits.read(2 + 2 * bits.read(3)) : alphabet;
  let previous = 8;
  let symbol = 0;
  while (symbol < alphabet && left-- > 0) {
    const read = code.read(bits);
    if (read < 16) {
      lengths[symbol++] = read;
      if (read > 0) previous = read;
    } else {
      const times = readTimes(bits, read);
      lengths.fill(read === 16 ? previous : 0, symbol, symbol + times);
      symbol += times;
    }
  }
  return lengths;
}

/** The 120 near places a short distance names, the nearest first: to the left, and up. */
const NEAR = Array.from({ length: 8 }, (_, up) =>
  Array.from({ length: 16 }, (_, column) => ({ left: 8 - column, up })),
)
  .flat()
  .filter(({ left, up }) => up > 0 || left > 0)
  .sort(
    (a, b) =>
      a.left * a.left + a.up * a.up - (b.left * b.left + b.up * b.up) ||
      b.up - a.up ||
      b.left - a.left,
  );

function readCount(bits: Bits, prefix: number): number {
  if (prefix < 4) return prefix + 1;
  const extra = (prefix - 2) >> 1;
  return ((2 + (prefix & 1)) << extra) + bits.read(extra) + 1;
}

function blocks(size: number, bits: number): number {
  return (size + (1 << bits) - 1) >> bits;
}

/** Reads the five codes of each block of a picture, and answers which of them a pixel uses. */
function readCodes(
  bits: Bits,
  { width, height }: Size,
  main: boolean,
  cached: number,
): (at: number) => PrefixCode[] {
  const size = main && bits.read(1) === 1 ? bits.read(3) + 2 : 0;
  const across = blocks(width, size);
  const groupOf =
    size > 0
      ? readImage(bits, across, blocks(height, size), false).map((pixel) => (pixel >> 8) & 0xffff)
      : new Uint32Array(1);
  const last = groupOf.reduce((a, b) => Math.max(a, b), 0);
  const groups = Array.from({ length: 1 + last }, () =>
    [280 + cached, 256, 256, 256, 40].map(
      (alphabet) => new PrefixCode(readLengths(bits, alphabet)),
    ),
  );
  if (size === 0) return () => groups[0];
  return (at) => groups[groupOf[((at / width) >> size) * across + ((at % width) >> size)]];
}

/** How far back a copy begins. */
function distanceBack(code: number, width: number): number {
  if (code > NEAR.length) return code - NEAR.length;
  const { left, up } = NEAR[code - 1];
  return Math.max(1, left + up * width);
}

function readImage(bits: Bits, width: number, height: number, main: boolean): Uint32Array {
  const cacheBits = bits.read(1) === 1 ? bits.read(4) : 0;
  const cache = new Uint32Array(cacheBits > 0 ? 1 << cacheBits : 0);
  const codesOf = readCodes(bits, { width, height }, main, cache.length);
  const image = new Uint32Array(width * height);
  const keep = (at: number, pixel: number): void => {
    image[at] = pixel;
    if (cacheBits > 0) cache[Math.imul(0x1e35a7bd, pixel) >>> (32 - cacheBits)] = pixel;
  };
  let at = 0;
  while (at < image.length) {
    const [green, red, blue, alpha, distance] = codesOf(at);
    const symbol = green.read(bits);
    if (symbol < 256) {
      const [r, b, a] = [red.read(bits), blue.read(bits), alpha.read(bits)];
      keep(at++, ((a << 24) | (r << 16) | (symbol << 8) | b) >>> 0);
    } else if (symbol < 280) {
      const length = readCount(bits, symbol - 256);
      const back = distanceBack(readCount(bits, distance.read(bits)), width);
      for (let index = 0; index < length && at < image.length; index++)
        keep(at, image[at++ - back]);
    } else {
      keep(at++, cache[symbol - 280]);
    }
  }
  return image;
}

/** Adds two pixels, each of the four parts for itself. */
function add(a: number, b: number): number {
  const evens = (a & 0x00ff00ff) + (b & 0x00ff00ff);
  const odds = ((a >>> 8) & 0x00ff00ff) + ((b >>> 8) & 0x00ff00ff);
  return ((evens & 0x00ff00ff) | ((odds & 0x00ff00ff) << 8)) >>> 0;
}

/** Works out a pixel part by part. */
function each(work: (shift: number) => number): number {
  return ((work(24) << 24) | (work(16) << 16) | (work(8) << 8) | work(0)) >>> 0;
}

const part = (pixel: number, shift: number): number => (pixel >>> shift) & 0xff;
const clamp = (value: number): number => Math.min(255, Math.max(0, value));

function mean(a: number, b: number): number {
  return each((shift) => (part(a, shift) + part(b, shift)) >> 1);
}

function select(left: number, top: number, corner: number): number {
  let toLeft = 0;
  let toTop = 0;
  for (const shift of [24, 16, 8, 0]) {
    toLeft += Math.abs(part(top, shift) - part(corner, shift));
    toTop += Math.abs(part(left, shift) - part(corner, shift));
  }
  return toLeft < toTop ? left : top;
}

function predicted(mode: number, l: number, t: number, tl: number, tr: number): number {
  switch (mode) {
    case 1:
      return l;
    case 2:
      return t;
    case 3:
      return tr;
    case 4:
      return tl;
    case 5:
      return mean(mean(l, tr), t);
    case 6:
      return mean(l, tl);
    case 7:
      return mean(l, t);
    case 8:
      return mean(tl, t);
    case 9:
      return mean(t, tr);
    case 10:
      return mean(mean(l, tl), mean(t, tr));
    case 11:
      return select(l, t, tl);
    case 12:
      return each((shift) => clamp(part(l, shift) + part(t, shift) - part(tl, shift)));
    case 13: {
      const middle = mean(l, t);
      return each((shift) => {
        const value = part(middle, shift);
        return clamp(value + Math.trunc((value - part(tl, shift)) / 2));
      });
    }
    default:
      return 0xff000000;
  }
}

type Undo = (image: Uint32Array) => Uint32Array;

function undoPrediction(modes: Uint32Array, bits: number, width: number): Undo {
  const across = blocks(width, bits);
  return (image) => {
    for (let at = 0; at < image.length; at++) {
      const x = at % width;
      const y = (at - x) / width;
      let guess: number;
      if (at === 0) guess = 0xff000000;
      else if (y === 0) guess = image[at - 1];
      else if (x === 0) guess = image[at - width];
      else {
        const mode = (modes[(y >> bits) * across + (x >> bits)] >> 8) & 0xf;
        const [top, corner] = [image[at - width], image[at - width - 1]];
        guess = predicted(mode, image[at - 1], top, corner, image[at - width + 1]);
      }
      image[at] = add(image[at], guess);
    }
    return image;
  };
}

function undoColour(factors: Uint32Array, bits: number, width: number): Undo {
  const across = blocks(width, bits);
  const signed = (value: number): number => (value << 24) >> 24;
  const share = (factor: number, value: number): number => (signed(factor) * signed(value)) >> 5;
  return (image) =>
    image.map((pixel, at) => {
      const factor = factors[(Math.floor(at / width) >> bits) * across + ((at % width) >> bits)];
      const green = part(pixel, 8);
      const red = (part(pixel, 16) + share(part(factor, 0), green)) & 0xff;
      const blue =
        (part(pixel, 0) + share(part(factor, 8), green) + share(part(factor, 16), red)) & 0xff;
      return ((pixel & 0xff00ff00) | (red << 16) | blue) >>> 0;
    });
}

function undoPalette(colours: Uint32Array, bits: number, width: number, height: number): Undo {
  const packed = blocks(width, bits);
  const depth = 8 >> bits;
  return (image) =>
    new Uint32Array(width * height).map((_, at) => {
      const x = at % width;
      const holder = image[Math.floor(at / width) * packed + (x >> bits)] >> 8;
      const index = (holder >> ((x & ((1 << bits) - 1)) * depth)) & ((1 << depth) - 1);
      return colours[index] ?? 0;
    });
}

function readStream(bits: Bits, width: number, height: number): Uint32Array {
  const undo: Undo[] = [];
  let stored = width;
  while (bits.read(1) === 1) {
    const kind = bits.read(2);
    if (kind === 2) {
      undo.push((image) =>
        image.map((pixel) => add(pixel, (part(pixel, 8) << 16) | part(pixel, 8))),
      );
    } else if (kind === 3) {
      const count = bits.read(8) + 1;
      const colours = readImage(bits, count, 1, false);
      for (let index = 1; index < count; index++) {
        colours[index] = add(colours[index], colours[index - 1]);
      }
      const packing = [2, 4, 16].filter((most) => count <= most).length;
      undo.push(undoPalette(colours, packing, stored, height));
      stored = blocks(stored, packing);
    } else {
      const size = bits.read(3) + 2;
      const values = readImage(bits, blocks(stored, size), blocks(height, size), false);
      undo.push((kind === 0 ? undoPrediction : undoColour)(values, size, stored));
    }
  }
  return undo.reduceRight((image, step) => step(image), readImage(bits, stored, height, true));
}

function chunks(file: Uint8Array): Map<string, Uint8Array> {
  const text = (at: number): string => String.fromCharCode(...file.subarray(at, at + 4));
  if (text(0) !== 'RIFF' || text(8) !== 'WEBP') throw new Error('not a WebP file');
  const view = new DataView(file.buffer, file.byteOffset, file.byteLength);
  const found = new Map<string, Uint8Array>();
  for (let at = 12; at + 8 <= file.length;) {
    const size = view.getUint32(at + 4, true);
    found.set(text(at), file.subarray(at + 8, at + 8 + size));
    at += 8 + size + (size & 1);
  }
  return found;
}

/** Each value was stored as its difference to the ones beside it: to the left, above, or both. */
function undoFilter(alpha: Uint8Array, width: number, filter: number): void {
  if (filter === 0) return;
  for (let at = 1; at < alpha.length; at++) {
    const [left, top] = [alpha[at - 1], alpha[at - width]];
    let guess: number;
    if (at < width) guess = left;
    else if (at % width === 0) guess = top;
    else guess = [0, left, top, clamp(left + top - alpha[at - width - 1])][filter];
    alpha[at] += guess;
  }
}

/**
 * Reads the transparency of a lossy WebP file.
 *
 * @param file the bytes of the file
 * @returns its transparency; solid throughout when the file has none
 */
export function readAlpha(file: Uint8Array): Alpha {
  const parts = chunks(file);
  const colours = parts.get('VP8 ');
  if (colours === undefined) throw new Error('not a lossy WebP file');
  const width = (colours[6] | (colours[7] << 8)) & 0x3fff;
  const height = (colours[8] | (colours[9] << 8)) & 0x3fff;
  const data = parts.get('ALPH');
  if (data === undefined) return { width, height, alpha: new Uint8Array(width * height).fill(255) };
  const packed = (data[0] & 3) === 1;
  const alpha = packed
    ? Uint8Array.from(readStream(new Bits(data.subarray(1)), width, height), (pixel) =>
        part(pixel, 8),
      )
    : Uint8Array.from(data.subarray(1, 1 + width * height));
  undoFilter(alpha, width, (data[0] >> 2) & 3);
  return { width, height, alpha };
}
