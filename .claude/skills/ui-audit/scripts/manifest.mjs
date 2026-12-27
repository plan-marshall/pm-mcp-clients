// Lists what a run wrote and holds it against what the run recorded: a picture nobody recorded, a recorded picture
// that is missing or empty, a line that failed or was refused. A report counts its pictures from here, never by hand.
// usage: node manifest.mjs [--sample N]      needs the sourced session; writes $OUT/manifest.json, exit 1 on a gap
//   --sample N   also prints N pictures chosen by chance: look at them before you trust the rest
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

const OUT = process.env.OUT;
if (!OUT) throw new Error('OUT is not set: source the session.env that prepare.sh wrote');
const sample = process.argv.includes('--sample') ? Number(process.argv[process.argv.indexOf('--sample') + 1]) : 0;

const lines = (file) =>
  fs.existsSync(file)
    ? fs.readFileSync(file, 'utf8').split('\n').filter(Boolean)
    : [];
const pictures = [];
const gaps = [];

// The web run: one JSON line per try of a picture. The last try counts: a row that failed and was taken again is
// no gap, and a picture taken twice is listed once.
const tries = new Map();
for (const line of lines(path.join(OUT, 'web-results.jsonl'))) {
  const entry = JSON.parse(line);
  tries.set(`${entry.row} ${entry.width}-${entry.lang}-${entry.theme}-${entry.tag ?? ''}`, entry);
}
for (const entry of tries.values()) {
  const name = `${entry.row} ${entry.width}-${entry.lang}-${entry.theme}${entry.tag ? `-${entry.tag}` : ''}`;
  if (entry.failed) gaps.push(`failed: ${name}: ${entry.failed}`);
  else if (entry.refused) gaps.push(`refused: ${name}: ${entry.refused}`);
  else {
    pictures.push({ client: 'web', file: `shots/${entry.file}`, row: entry.row, variant: `${entry.width}-${entry.lang}-${entry.theme}`, tag: entry.tag ?? '' });
    for (const [index, part] of (entry.scrolled ?? []).entries()) {
      pictures.push({ client: 'web', file: `shots/${part.file}`, row: entry.row, variant: `${entry.width}-${entry.lang}-${entry.theme}`, tag: `scrolled ${index + 1}` });
    }
    for (const control of entry.controls ?? []) {
      pictures.push({ client: 'web', file: `shots/${control.file}`, row: entry.row, variant: `${entry.width}-${entry.lang}-${entry.theme}`, tag: `${control.control} ${control.state}` });
    }
  }
}
// The terminal run: one results.tsv per capture set, and one picture per screen and palette.
const screens = path.join(OUT, 'screens');
for (const set of fs.existsSync(screens) ? fs.readdirSync(screens) : []) {
  for (const line of lines(path.join(screens, set, 'results.tsv'))) {
    const [name, state, , message] = line.split('\t');
    if (state !== 'OK') gaps.push(`failed: ${set}/${name}: ${message ?? ''}`);
  }
  for (const file of fs.readdirSync(path.join(screens, set)).filter((entry) => entry.endsWith('.png'))) {
    const [, name, palette] = /^(.*)\.(dark|light)\.png$/.exec(file) ?? [];
    pictures.push({ client: 'cli', file: `screens/${set}/${file}`, row: name ?? file, variant: set, tag: palette ?? '' });
  }
}

const hashes = new Map();
for (const picture of pictures) {
  const file = path.join(OUT, picture.file);
  if (!fs.existsSync(file)) {
    gaps.push(`missing: ${picture.file}`);
    continue;
  }
  const bytes = fs.readFileSync(file);
  if (bytes.length === 0) gaps.push(`empty: ${picture.file}`);
  picture.bytes = bytes.length;
  picture.hash = crypto.createHash('sha1').update(bytes).digest('hex').slice(0, 12);
  if (hashes.has(picture.hash)) picture.sameAs = hashes.get(picture.hash);
  else hashes.set(picture.hash, picture.file);
}
const recorded = new Set(pictures.map((picture) => picture.file));
const shots = path.join(OUT, 'shots');
for (const file of fs.existsSync(shots) ? fs.readdirSync(shots).filter((entry) => entry.endsWith('.png')) : []) {
  if (!recorded.has(`shots/${file}`)) gaps.push(`not recorded: shots/${file}`);
}

const written = pictures.filter((picture) => picture.hash);
fs.writeFileSync(
  path.join(OUT, 'manifest.json'),
  JSON.stringify({ commit: process.env.COMMIT ?? '', pictures: written, gaps }, null, 1),
);
for (const gap of gaps) console.log(gap);
const same = written.filter((picture) => picture.sameAs).length;
console.log(`${written.length} pictures (${same} with the pixels of an earlier one), ${gaps.length} gaps; manifest.json written`);
for (let left = Math.min(sample, written.length), pool = [...written]; left > 0; left -= 1) {
  console.log(`look at: ${path.join(OUT, pool.splice(crypto.randomInt(pool.length), 1)[0].file)}`);
}
process.exit(gaps.length > 0 ? 1 : 0);
