/**
 * The derived files of the mascot figure and the one place that maps a pose to them
 * (brand-mark-mascot.adoc, Asset Rules and Poses).
 *
 * A surface names a pose and a crop, never a file: `mascotFiles` resolves them here. Every pose but
 * `questioning` still maps to the default marshal, `source`, so giving a state its own pose changes
 * its row below and no surface. The files are imported through Vite as files of the app's own origin; the
 * build's `assetsInlineLimit: 0` keeps any of them from becoming a `data:` URL.
 */

import questioningBust1xUrl from './mascot-questioning-bust-1x.webp?url';
import questioningBust2xUrl from './mascot-questioning-bust-2x.webp?url';
import questioningFull1xUrl from './mascot-questioning-full-1x.webp?url';
import questioningFull2xUrl from './mascot-questioning-full-2x.webp?url';
import bust1xUrl from './mascot-source-bust-1x.webp?url';
import bust2xUrl from './mascot-source-bust-2x.webp?url';
import full1xUrl from './mascot-source-full-1x.webp?url';
import full2xUrl from './mascot-source-full-2x.webp?url';

/** The poses the surfaces name, in the order of the design: the one source of the union below. */
export const MASCOT_POSES = [
  'welcome',
  'done',
  'all-clear',
  'start-here',
  'searching',
  'access-ended',
  'questioning',
] as const;

/** A pose of the mascot. */
export type MascotPose = (typeof MASCOT_POSES)[number];

/** The two crops: the whole figure, or head and shoulders with the top of the clipboard. */
export const MASCOT_CROPS = ['full', 'bust'] as const;

/** A crop of the mascot figure. */
export type MascotCrop = (typeof MASCOT_CROPS)[number];

/** The files of one pose in one crop, with the intrinsic size of the `1×` file. */
export interface MascotFiles {
  /** The `1×` file. */
  readonly src1x: string;
  /** The `2×` file, twice the size of the `1×` file, to within a pixel. */
  readonly src2x: string;
  /** The intrinsic width of the `1×` file, in px. */
  readonly width: number;
  /** The intrinsic height of the `1×` file, in px. */
  readonly height: number;
}

/** The files of the default marshal, who shows the plan under way. */
const SOURCE_FILES: Readonly<Record<MascotCrop, MascotFiles>> = {
  full: { src1x: full1xUrl, src2x: full2xUrl, width: 245, height: 360 },
  bust: { src1x: bust1xUrl, src2x: bust2xUrl, width: 250, height: 200 },
};

/** The files of the marshal with a paw at his chin, between two question marks. */
const QUESTIONING_FILES: Readonly<Record<MascotCrop, MascotFiles>> = {
  full: { src1x: questioningFull1xUrl, src2x: questioningFull2xUrl, width: 275, height: 360 },
  bust: { src1x: questioningBust1xUrl, src2x: questioningBust2xUrl, width: 232, height: 200 },
};

/** The files each pose draws: the default marshal for all but one of them. */
const POSE_FILES: Readonly<Record<MascotPose, Readonly<Record<MascotCrop, MascotFiles>>>> = {
  welcome: SOURCE_FILES,
  done: SOURCE_FILES,
  'all-clear': SOURCE_FILES,
  'start-here': SOURCE_FILES,
  searching: SOURCE_FILES,
  'access-ended': SOURCE_FILES,
  questioning: QUESTIONING_FILES,
};

/**
 * The files a surface draws for a pose in a crop.
 *
 * @param pose the pose the surface names
 * @param crop the crop the surface draws
 * @returns the files the pose draws
 */
export function mascotFiles(pose: MascotPose, crop: MascotCrop): MascotFiles {
  return POSE_FILES[pose][crop];
}
