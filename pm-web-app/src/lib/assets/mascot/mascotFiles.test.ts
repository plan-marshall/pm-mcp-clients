import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { readAlpha, type Alpha } from '../../../test/webp';

/**
 * The committed pictures of the marshal (brand-mark-mascot.adoc, Asset Rules): for each pose the four
 * files of the app. They are drawn by `files.py` of the model, which also refuses a figure whose outline
 * has a gap; this check reads the files as they are and needs no Blender.
 */

const APP = __dirname;

/** The poses that have files: the default marshal, and the eight poses. */
const POSES = [
  'source',
  'welcome',
  'done',
  'all-clear',
  'start-here',
  'searching',
  'access-ended',
  'confused',
  'questioning',
];

/** The height of a crop at `1x`, in px. */
const HEIGHT = { full: 360, bust: 200 } as const;

const MAX_FILE_BYTES = 60 * 1024;

/** How solid a pixel may be and still count as empty. */
const CLEAR = 8;

function read(name: string): Uint8Array {
  return fs.readFileSync(path.join(APP, name));
}

/**
 * The most solid pixel of each edge.
 *
 * @param picture the transparency of the picture
 * @returns the highest value of each edge
 */
function edges({
  width,
  height,
  alpha,
}: Alpha): Record<'top' | 'bottom' | 'left' | 'right', number> {
  const most = (count: number, at: (index: number) => number): number =>
    Math.max(...Array.from({ length: count }, (_, index) => alpha[at(index)]));
  return {
    top: most(width, (x) => x),
    bottom: most(width, (x) => (height - 1) * width + x),
    left: most(height, (y) => y * width),
    right: most(height, (y) => y * width + width - 1),
  };
}

describe('the files of the marshal', () => {
  it('holds a full figure and a bust of every pose, at 1x and 2x, and no other pose', () => {
    const expected = POSES.flatMap((pose) =>
      ['full-1x', 'full-2x', 'bust-1x', 'bust-2x'].map((file) => `mascot-${pose}-${file}.webp`),
    );
    const found = fs.readdirSync(APP).filter((file) => /^mascot-.+-(full|bust)-/.test(file));

    expect(found.sort()).toEqual(expected.sort());
  });

  it.each([
    ['is cut off', [1], 'ends too early'],
    ['is empty', [1, ...new Array<number>(12).fill(0)], 'without a symbol'],
  ])('are not taken for whole when their transparency %s', (_, payload, message) => {
    const file = Uint8Array.from(read('mascot-source-bust-1x.webp'));
    const at = Buffer.from(file.buffer).indexOf('ALPH');
    const size = new DataView(file.buffer).getUint32(at + 4, true);
    const end = at + 8 + size + (size & 1);
    const broken = new Uint8Array([
      ...file.subarray(0, at + 8),
      ...payload,
      0,
      ...file.subarray(end),
    ]);
    new DataView(broken.buffer).setUint32(at + 4, payload.length, true);

    expect(() => readAlpha(broken)).toThrow(message);
  });

  describe.each(POSES)('%s', (pose) => {
    it.each(['full', 'bust'] as const)('has the right size as %s', (crop) => {
      const [one, two] = ['1x', '2x'].map((scale) =>
        readAlpha(read(`mascot-${pose}-${crop}-${scale}.webp`)),
      );

      expect([one.height, two.height]).toEqual([HEIGHT[crop], 2 * HEIGHT[crop]]);
      expect(Math.abs(two.width - 2 * one.width)).toBeLessThanOrEqual(1);
    });

    it.each(['full-1x', 'full-2x', 'bust-1x', 'bust-2x'])('keeps %s within 60 KB', (file) => {
      expect(read(`mascot-${pose}-${file}.webp`).length).toBeLessThanOrEqual(MAX_FILE_BYTES);
    });

    it.each(['full-1x', 'full-2x'])('stands free on all sides in %s', (file) => {
      const free = edges(readAlpha(read(`mascot-${pose}-${file}.webp`)));

      expect(Math.max(free.top, free.bottom, free.left, free.right)).toBeLessThanOrEqual(CLEAR);
    });

    it.each(['bust-1x', 'bust-2x'])('is cut in %s at the bottom only', (file) => {
      const free = edges(readAlpha(read(`mascot-${pose}-${file}.webp`)));

      expect(Math.max(free.top, free.left, free.right)).toBeLessThanOrEqual(CLEAR);
      expect(free.bottom).toBe(255);
    });
  });
});
