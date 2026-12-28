// Draws every captured screen of a set as two pictures on the character grid, one on a dark and one on a light
// terminal theme. A screen is a <name>.txt with its <name>.attrs.txt; the steps of a walk (<name>.NN.txt) and the
// screen before the keys (<name>.before.txt) are screens too.
// usage: node cli/render.mjs <set>      needs the sourced session; writes <name>.dark.png and <name>.light.png
//   beside the captures in $OUT/screens/<set>/
import fs from 'node:fs';
import path from 'node:path';
import { PALETTE_NAMES } from './palettes.mjs';

const OUT = process.env.OUT;
const modules = process.env.UI_AUDIT_NODE_MODULES;
if (!OUT || !modules) throw new Error('source the session.env that prepare.sh wrote');
const { chromium } = await import(`${modules}/playwright/index.mjs`);
const set = process.argv[2];
if (!set) {
  console.error('usage: node cli/render.mjs <set>');
  process.exit(2);
}
const folder = path.join(OUT, 'screens', set);
const here = import.meta.dirname;

/**
 * The size a capture ran at, read from its name (`…__80x24-en`), which cli/sets.mjs writes.
 * @param {string} name the name of the screen
 * @returns {{columns: number, rows: number}} the size
 */
function sizeOf(name) {
  const match = /__(\d+)x(\d+)-/.exec(name);
  if (!match) throw new Error(`${name}: the name does not end in __<columns>x<rows>-<language>`);
  return { columns: Number(match[1]), rows: Number(match[2]) };
}

const screens = fs
  .readdirSync(folder)
  .filter((file) => file.endsWith('.attrs.txt'))
  .map((file) => file.replace('.attrs.txt', ''));
const browser = await chromium.launch();
const page = await browser.newPage();
await page.addScriptTag({ path: path.join(here, 'grid.js') });
for (const name of screens) {
  const capture = {
    ...sizeOf(name),
    text: fs.readFileSync(path.join(folder, `${name}.txt`), 'utf8'),
    attributes: fs.readFileSync(path.join(folder, `${name}.attrs.txt`), 'utf8'),
  };
  for (const palette of PALETTE_NAMES) {
    const url = await page.evaluate(([entry, theme]) => window.Grid.png(entry, theme), [capture, palette]);
    fs.writeFileSync(path.join(folder, `${name}.${palette}.png`), Buffer.from(url.split(',')[1], 'base64'));
  }
}
await browser.close();
console.log(`${screens.length} screens drawn twice in ${folder}`);
