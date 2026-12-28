// The names of the drawing palettes, read from where they are defined (cli/grid.js, a script of the page), so that
// drawing, comparing and counting ask for the same pictures when a palette is added or renamed.
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const page = { window: {} };
vm.runInNewContext(fs.readFileSync(path.join(import.meta.dirname, 'grid.js'), 'utf8'), page);

/** @type {string[]} the palette names, as in the file names `<capture>.<palette>.png` */
export const PALETTE_NAMES = Object.keys(page.window.Grid.PALETTES);
