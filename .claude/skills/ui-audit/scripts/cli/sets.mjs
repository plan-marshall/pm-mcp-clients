// Turns rows of rows/cli.json into a capture set for ScreenCaptureIT: one line per row, size and language.
//
// usage: node cli/sets.mjs --set NAME [choice] [--sizes 80x24,120x40] [--locales en_US.UTF-8] [--limit N]
//                           [--env NO_COLOR=1,TERM=dumb] [--pipe]
//   --env    extra environment of the client for every line (no colour, a dumb terminal)
//   --pipe   every line runs without a terminal: what a script or a pipe gets
//   choice   --views | --verbs help,good | --ids a,b | --areas plan,epic | --all     (default --views)
// writes   $OUT/sets/NAME.txt; cli/capture.sh NAME runs it
// A row of the part `never` is left out: its call would change the machine the audit runs on.
import fs from 'node:fs';
import path from 'node:path';

const OUT = process.env.OUT;
if (!OUT) throw new Error('OUT is not set: source the session.env that prepare.sh wrote');
const args = process.argv.slice(2);
const flag = (name) => args.includes(`--${name}`);
const value = (name, fallback) => (flag(name) ? args[args.indexOf(`--${name}`) + 1] : fallback);
const listOf = (name, fallback = '') => (value(name, fallback) ?? '').split(',').filter(Boolean);
const set = value('set');
if (!set || !/^[\w.-]+$/.test(set)) {
  console.error('name the set: --set NAME (letters, digits, dot, hyphen, underscore)');
  process.exit(2);
}
const here = import.meta.dirname;
const data = JSON.parse(fs.readFileSync(path.join(here, '../../rows/cli.json'), 'utf8'));

let rows = data.rows.filter((row) => row.part !== 'never');
if (flag('ids')) {
  const unknown = listOf('ids').filter((id) => !rows.some((row) => row.id === id));
  if (unknown.length > 0) throw new Error(`no such row: ${unknown.join(', ')}`);
  rows = listOf('ids').map((id) => rows.find((row) => row.id === id));
} else if (flag('verbs')) rows = rows.filter((row) => row.verb !== undefined && listOf('verbs').includes(row.part));
else if (flag('areas')) rows = rows.filter((row) => listOf('areas').includes(row.area));
else if (!flag('all')) rows = rows.filter((row) => row.view);
rows = rows.slice(0, Number(value('limit', String(rows.length))));

const sizes = flag('pipe') ? ['pipe'] : listOf('sizes', '80x24,120x40');
const environment = value('env', '-');
const locales = listOf('locales', 'en_US.UTF-8');
const field = (text) => {
  if (String(text).includes('|')) throw new Error(`a capture field cannot hold "|": ${text}`);
  return text === '' || text === undefined ? '-' : text;
};
const expected = [];
const taken = new Set();
const lines = [`# ${set}: ${rows.length} rows of rows/cli.json at ${sizes.join(', ')} in ${locales.join(', ')}`];
for (const row of rows) {
  for (const size of sizes) {
    for (const locale of locales) {
      const lang = locale.slice(0, 2).toLowerCase();
      // A step is a string, or one text per language where the key to press is a letter of the language.
      // The client speaks German for a German locale and English for every other one (C, POSIX, another language).
      const spoken = lang === 'de' ? 'de' : 'en';
      const before = (row.before ?? []).map((step) => (typeof step === 'string' ? step : step[spoken])).join(';;');
      const name = `${row.id}__${size}-${lang}`;
      if (taken.has(name)) throw new Error(`${name} is written twice: two of the locales (${locales.join(', ')}) have the language "${lang}"`);
      taken.add(name);
      // The keys that leave may be a letter of the language, as a step is; a row may set a variable of its own.
      const leave = typeof row.leave === 'object' ? row.leave[spoken] : row.leave;
      // The harness refuses a variable that places the client (its base, state, home, path, user, host, language).
      const settings = [environment, row.env].filter((entry) => entry && entry !== '-').join(',') || '-';
      // A held row shows a state that moves on by itself: the harness enters each of its states without the move.
      const states = row.state && row.held === true ? row.state.split(',').map((state) => `${state}@held`).join(',') : row.state;
      const base = [name, row.scenario, states ?? '-', row.command, leave ?? '-', size, locale, settings];
      const tail = row.broadcast ? [before || '-', row.broadcast] : before ? [before] : [];
      // The command may be empty (the console), every other field shows "-" for nothing.
      lines.push([...base.map((part, index) => (index === 3 ? part : field(part))), ...tail.map(field)].join(' | '));
      // What the list knows of a row that does not end with 0: the exit code its call is meant to give, or that it is open.
      // A wrong call is meant to be refused, with whatever code its refusal has. A piped call has no screen and the
      // harness keeps its exit code in <name>.exit.txt: nothing is expected of it here.
      if (size === 'pipe') continue;
      if (row.exit !== undefined) expected.push(`${name}\texit\t${row.exit}`);
      else if (row.open) expected.push(`${name}\topen\t${row.open}`);
      else if (row.part === 'wrong') expected.push(`${name}\trefusal\tany code but 0`);
    }
  }
}
fs.mkdirSync(path.join(OUT, 'sets'), { recursive: true });
fs.writeFileSync(path.join(OUT, 'sets', `${set}.txt`), `${lines.join('\n')}\n`);
fs.writeFileSync(path.join(OUT, 'sets', `${set}.expect.tsv`), expected.map((line) => `${line}\n`).join(''));
console.log(`${lines.length - 1} captures in ${path.join(OUT, 'sets', `${set}.txt`)}`);
