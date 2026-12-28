// Lists what a run wrote and holds it against what the run recorded: a picture nobody recorded, a recorded picture
// that is missing or empty, a line that failed or was refused. A report counts its pictures from here, never by hand.
// usage: node manifest.mjs [--sample N]      needs the sourced session; writes $OUT/manifest.json, exit 1 on a gap
//   --sample N   also prints N pictures chosen by chance: look at them before you trust the rest
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { PALETTE_NAMES } from './cli/palettes.mjs';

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
  const key = `${entry.row} ${entry.width}-${entry.lang}-${entry.theme}-${entry.tag ?? ''}`;
  // A later try without --scrolled or --controls keeps the extra pictures the earlier one took: they are still there.
  const earlier = tries.get(key);
  tries.set(key, { ...entry, scrolled: entry.scrolled ?? earlier?.scrolled, controls: entry.controls ?? earlier?.controls });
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
  // What the set expects of a row that does not end with 0 (sets.mjs wrote it): such a line is no gap.
  const expected = new Map(lines(path.join(OUT, 'sets', `${set}.expect.tsv`)).map((line) => line.split('\t')).map(([name, kind, what]) => [name, { kind, what }]));
  const results = new Set();
  for (const line of lines(path.join(screens, set, 'results.tsv'))) {
    const [name, state, , message = ''] = line.split('\t');
    const { kind, what } = expected.get(name) ?? {};
    const refused = (kind === 'exit' && message.includes(`exited with ${what} `)) || (kind === 'refusal' && /exited with [1-9]/.test(message));
    // A call that was to be refused and ended with 0 did not show what its row is there for.
    if (state === 'OK' && (kind === 'exit' || kind === 'refusal')) gaps.push(`failed: ${set}/${name}: ended with 0, its row expects ${kind === 'exit' ? what : 'a refusal'}`);
    results.add(name);
    if (state !== 'OK' && !refused) gaps.push(`${kind === 'open' ? 'open in the row list' : 'failed'}: ${set}/${name}: ${message}`);
    // A screen taken before the client drew is no picture of the row, whatever the result line says.
    const screen = path.join(screens, set, `${name}.txt`);
    if (state === 'OK' && fs.existsSync(screen) && fs.readFileSync(screen, 'utf8').trim().length === 0) gaps.push(`empty screen: ${set}/${name}`);
    // A written screen has its two pictures (cli/render.mjs); a piped call has no screen file and none is asked for.
    for (const palette of fs.existsSync(screen) ? PALETTE_NAMES : []) {
      if (!fs.existsSync(path.join(screens, set, `${name}.${palette}.png`))) gaps.push(`not drawn: ${set}/${name}.${palette}.png`);
    }
  }
  for (const file of fs.readdirSync(path.join(screens, set)).filter((entry) => entry.endsWith('.png'))) {
    const [, name, palette] = new RegExp(`^(.*)\\.(${PALETTE_NAMES.join('|')})\\.png$`).exec(file) ?? [];
    // A picture whose capture this set's results do not name is an earlier run's: it is no evidence of this one.
    if (![...results].some((result) => name === result || name?.startsWith(`${result}.`))) {
      gaps.push(`not of this run: screens/${set}/${file}`);
      continue;
    }
    // <row>__<size>-<lang>[.before|.NN]: the sheets put the rows of one size and language side by side.
    const [, row, variant = set, step = ''] = /^(.*?)__([^.]+)(?:\.(.+))?$/.exec(name ?? '') ?? [undefined, name ?? file];
    pictures.push({ client: 'cli', file: `screens/${set}/${file}`, row: step ? `${row} ${step}` : row, variant: `${set}-${variant}`, tag: palette ?? '' });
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
