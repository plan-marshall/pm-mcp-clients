// Puts the pictures of the manifest on contact sheets, sixteen a sheet, each with its row and variant below it, so
// that a whole view is compared at a glance and a single picture is opened only where the sheet shows something.
// The cuts of single controls are left out unless --controls is given: among them a row's variants are not found.
// usage: node sheets.mjs [--by row|variant] [--controls]   needs the sourced session and manifest.json; writes $OUT/sheets/
import fs from 'node:fs';
import path from 'node:path';

const OUT = process.env.OUT;
const modules = process.env.UI_AUDIT_NODE_MODULES;
if (!OUT || !modules) throw new Error('source the session.env that prepare.sh wrote');
const { chromium } = await import(`${modules}/playwright/index.mjs`);
// Default: a web row's variants on one sheet; terminal captures by size and language, as a terminal row is one capture.
const by = process.argv.includes('--by') ? process.argv[process.argv.indexOf('--by') + 1] : undefined;
const withControls = process.argv.includes('--controls');
const pictures = JSON.parse(fs.readFileSync(path.join(OUT, 'manifest.json'), 'utf8')).pictures.filter(
  (picture) => withControls || !picture.file.includes('__ctl-'),
);

const groups = new Map();
for (const picture of pictures) {
  const grouping = by ?? (picture.client === 'cli' ? 'variant' : 'row');
  const key = grouping === 'variant' ? `${picture.client}-${picture.variant}` : `${picture.client}-${picture.row}`;
  groups.set(key, [...(groups.get(key) ?? []), picture]);
}
const sheets = path.join(OUT, 'sheets');
// Sheets of an earlier manifest would be taken for this one's.
fs.rmSync(sheets, { recursive: true, force: true });
fs.mkdirSync(sheets, { recursive: true });
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1600, height: 1000 } });
let count = 0;
for (const [key, members] of groups) {
  for (let start = 0; start < members.length; start += 16) {
    const part = members.slice(start, start + 16);
    await page.goto(`file://${OUT}/manifest.json`);
    // The sheet is built from nodes and text; a name of a row never becomes markup.
    await page.evaluate((entries) => {
      document.body.replaceChildren();
      document.body.style.cssText = 'margin:0;padding:12px;background:#777;display:grid;grid-template-columns:repeat(4,1fr);gap:12px;font:12px Menlo,monospace';
      for (const entry of entries) {
        const figure = document.createElement('figure');
        figure.style.cssText = 'margin:0;background:#fff;padding:6px';
        const image = document.createElement('img');
        image.src = entry.file;
        image.style.cssText = 'width:100%;max-height:420px;object-fit:contain;object-position:top;display:block';
        const caption = document.createElement('figcaption');
        caption.textContent = `${entry.row} · ${entry.variant}${entry.tag ? ` · ${entry.tag}` : ''}`;
        figure.append(image, caption);
        document.body.append(figure);
      }
      return Promise.all([...document.images].map((image) => image.decode().catch(() => {})));
    }, part);
    const name = `${key.replace(/[^\w.-]+/g, '_')}${start > 0 ? `-${start / 16 + 1}` : ''}.png`;
    await page.screenshot({ path: path.join(sheets, name), fullPage: true });
    count += 1;
  }
}
await browser.close();
console.log(`${count} sheets of ${pictures.length} pictures in ${sheets}`);
