import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { readAlpha, readLossless, type Alpha } from '../../../test/webp';

/**
 * The committed pictures of the marshal (brand-mark-mascot.adoc, Asset Rules): for each pose the four
 * files of the app and the lossless picture they come from. They are drawn by
 * `doc/resources/mascot/scripts/files.py`; this check reads them as they are and needs no Blender.
 */

const APP = __dirname;
const IMAGES = path.resolve(__dirname, '../../../../../doc/resources/mascot/images');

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

/** An edge pixel lighter than this, on a scale to 255, shows as a bright rim on a dark page. */
const DARK = 80;

/** How solid a pixel may be and still count as empty. */
const CLEAR = 8;

function read(folder: string, name: string): Uint8Array {
  return fs.readFileSync(path.join(folder, name));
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

  describe.each(POSES)('%s', (pose) => {
    it.each(['full', 'bust'] as const)('has the right size as %s', (crop) => {
      const [one, two] = ['1x', '2x'].map((scale) =>
        readAlpha(read(APP, `mascot-${pose}-${crop}-${scale}.webp`)),
      );

      expect([one.height, two.height]).toEqual([HEIGHT[crop], 2 * HEIGHT[crop]]);
      expect(Math.abs(two.width - 2 * one.width)).toBeLessThanOrEqual(1);
    });

    it.each(['full-1x', 'full-2x', 'bust-1x', 'bust-2x'])('keeps %s within 60 KB', (file) => {
      expect(read(APP, `mascot-${pose}-${file}.webp`).length).toBeLessThanOrEqual(MAX_FILE_BYTES);
    });

    it.each(['full-1x', 'full-2x'])('stands free on all sides in %s', (file) => {
      const free = edges(readAlpha(read(APP, `mascot-${pose}-${file}.webp`)));

      expect(Math.max(free.top, free.bottom, free.left, free.right)).toBeLessThanOrEqual(CLEAR);
    });

    it.each(['bust-1x', 'bust-2x'])('is cut in %s at the bottom only', (file) => {
      const free = edges(readAlpha(read(APP, `mascot-${pose}-${file}.webp`)));

      expect(Math.max(free.top, free.left, free.right)).toBeLessThanOrEqual(CLEAR);
      expect(free.bottom).toBe(255);
    });

    it('has a lossless picture four times as high, with a dark edge all round', () => {
      const { width, height, argb } = readLossless(read(IMAGES, `mascot-${pose}.webp`));
      let bright = 0;
      let soft = 0;
      for (const pixel of argb) {
        const alpha = pixel >>> 24;
        if (alpha <= CLEAR || alpha >= 255 - CLEAR) continue;
        soft++;
        const parts = [(pixel >>> 16) & 0xff, (pixel >>> 8) & 0xff, pixel & 0xff];
        if (Math.max(...parts) > DARK) bright++;
      }

      expect(height).toBe(4 * HEIGHT.full);
      expect(argb.length).toBe(width * height);
      expect(soft).toBeGreaterThan(0);
      expect(bright).toBe(0);
    });
  });
});
