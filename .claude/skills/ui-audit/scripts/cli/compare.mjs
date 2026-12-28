// Holds every picture of a set against the raw output it came from: the second terminal (cli/emulate.mjs) replays
// <name>.raw.txt, the grid draws what it arrives at, and the picture must equal that drawing cell by cell. A picture
// that differs names its first cells, with what the second terminal has there.
// usage: node cli/compare.mjs <set>      needs the sourced session and the pictures of cli/render.mjs; exit 1 on a
//   difference. The screen before the keys and every step of a walk have their own raw output and are compared too.
//   The comparison proves that text and attributes of a picture are those of the output; it does not prove the
//   painter, which both sides share: look at pictures as well.
import fs from 'node:fs';
import path from 'node:path';
import { PALETTE_NAMES } from './palettes.mjs';
import { replay } from './emulate.mjs';

const OUT = process.env.OUT;
const modules = process.env.UI_AUDIT_NODE_MODULES;
if (!OUT || !modules) throw new Error('source the session.env that prepare.sh wrote');
const { chromium } = await import(`${modules}/playwright/index.mjs`);
const set = process.argv[2];
if (!set) {
  console.error('usage: node cli/compare.mjs <set>');
  process.exit(2);
}
const folder = path.join(OUT, 'screens', set);
const here = import.meta.dirname;
const names = fs
  .readdirSync(folder)
  .filter((file) => file.endsWith('.raw.txt'))
  .map((file) => file.replace('.raw.txt', ''));

const browser = await chromium.launch();
const page = await browser.newPage();
await page.addScriptTag({ path: path.join(here, 'grid.js') });
// A picture without the raw output it was drawn from cannot be held against anything: it is named, not passed over.
const PICTURE = new RegExp(`\\.(${PALETTE_NAMES.join('|')})\\.png$`);
const orphans = fs.readdirSync(folder).filter((file) => PICTURE.test(file) && !names.includes(file.replace(PICTURE, '')));
for (const file of orphans) console.log(`NO RAW OUTPUT for ${file}`);
let cells = 0;
let pictures = 0;
let differing = orphans.length;
for (const name of names) {
  const [, columns, rows] = /__(\d+)x(\d+)-/.exec(name) ?? [];
  if (!columns) throw new Error(`${name}: the name does not end in __<columns>x<rows>-<language>`);
  const screen = replay(fs.readFileSync(path.join(folder, `${name}.raw.txt`), 'utf8'), Number(columns), Number(rows));
  for (const palette of PALETTE_NAMES) {
    const file = path.join(folder, `${name}.${palette}.png`);
    if (!fs.existsSync(file)) {
      console.log(`MISSING ${name}.${palette}.png`);
      differing += 1;
      continue;
    }
    const result = await page.evaluate(
      async ({ source, grid, theme }) => {
        const { Grid } = window;
        const image = new Image();
        const loaded = await new Promise((resolve) => {
          image.onload = () => resolve(true);
          image.onerror = () => resolve(false);
          image.src = source;
        });
        if (!loaded) return { size: 'no readable picture', different: [], count: 0 };
        const picture = document.createElement('canvas');
        picture.width = image.width;
        picture.height = image.height;
        const shown = picture.getContext('2d', { willReadFrequently: true });
        shown.drawImage(image, 0, 0);
        const expected = Grid.draw(grid.map((row) => row.map(([character, run]) => ({ character, run }))), theme);
        if (picture.width !== expected.width || picture.height !== expected.height) {
          return { size: `${picture.width}x${picture.height} against ${expected.width}x${expected.height}`, different: [], count: 0 };
        }
        const a = shown.getImageData(0, 0, picture.width, picture.height).data;
        const b = expected.getContext('2d').getImageData(0, 0, picture.width, picture.height).data;
        const different = [];
        for (let y = 0; y < grid.length; y += 1) {
          for (let x = 0; x < grid[0].length; x += 1) {
            let same = true;
            for (let v = 0; v < Grid.CELL_HEIGHT && same; v += 1) {
              const start = ((y * Grid.CELL_HEIGHT + v) * picture.width + x * Grid.CELL_WIDTH) * 4;
              for (let u = 0; u < Grid.CELL_WIDTH * 4; u += 1) {
                if (a[start + u] !== b[start + u]) {
                  same = false;
                  break;
                }
              }
            }
            if (!same) different.push(`row ${y + 1} column ${x + 1}: "${grid[y][x][0]}" ${grid[y][x][1]}`);
          }
        }
        return { different, count: grid.length * grid[0].length };
      },
      { source: `data:image/png;base64,${fs.readFileSync(file).toString('base64')}`, grid: screen, theme: palette },
    );
    pictures += 1;
    cells += result.count;
    if (result.size || result.different.length > 0) {
      differing += 1;
      console.log(`DIFFERS ${name}.${palette}.png ${result.size ?? `${result.different.length} cells`}: ${result.different.slice(0, 3).join('; ')}`);
    }
  }
}
await browser.close();
console.log(`${pictures} pictures, ${cells} cells compared, ${differing} pictures differ`);
process.exit(differing > 0 ? 1 : 0);
