// Makes the page of a round: the viewer, the replay and a board register, in <run folder>/round-N. One command gives
// a page that opens from disk; with --ids it also captures those rows from the running app and lists each as a
// board of today's screen, which is where every way of the skill starts.
//
// usage: node kit/new-board.mjs <run folder> [--round N] [--ids plan,overview] [--widths 1440,390] [--langs en,de]
//   <run folder> is $OUT of `ui-audit/scripts/prepare.sh --design <subject>`: .plan/temp/ui-design/<date>-<subject>
//   --round N   default: the next one. A round after the first starts as a copy of the one before it, so the
//               earlier round stays as the operator saw it.
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { heightOf } from '../../ui-audit/scripts/web/sizes.mjs';

const args = process.argv.slice(2);
const run = args[0] && !args[0].startsWith('--') ? path.resolve(args[0]) : undefined;
const value = (name) => (args.includes(`--${name}`) ? args[args.indexOf(`--${name}`) + 1] : undefined);
if (!run) {
  console.error('usage: node kit/new-board.mjs <run folder> [--round N] [--ids <row>,…] [--widths …] [--langs …]');
  process.exit(2);
}
if (!run.includes(`${path.sep}.plan${path.sep}temp${path.sep}`)) {
  console.error(`BLOCKED: boards stay under .plan/temp and are never committed: ${run}`);
  process.exit(1);
}
const here = import.meta.dirname;
fs.mkdirSync(run, { recursive: true });
const existing = fs.readdirSync(run).map((name) => Number(/^round-(\d+)$/.exec(name)?.[1])).filter(Boolean);
const number = Number(value('round') ?? Math.max(0, ...existing) + 1);
const round = path.join(run, `round-${number}`);
if (fs.existsSync(round)) {
  console.error(`BLOCKED: ${round} exists; a round that was shown is kept as it is.`);
  process.exit(1);
}
const before = path.join(run, `round-${number - 1}`);
if (fs.existsSync(before)) fs.cpSync(before, round, { recursive: true });
else fs.mkdirSync(round, { recursive: true });
fs.copyFileSync(path.join(here, 'viewer.html'), path.join(round, 'index.html'));
for (const file of ['viewer.js', 'viewer.css', 'screen.html', 'screen.js']) {
  fs.copyFileSync(path.join(here, file), path.join(round, file));
}

const ids = (value('ids') ?? '').split(',').filter(Boolean);
const widths = (value('widths') ?? '1440,390').split(',').map(Number);
const langs = (value('langs') ?? 'en').split(',');
if (ids.length > 0) {
  const done = spawnSync(
    process.execPath,
    [path.join(here, 'capture.mjs'), round, '--ids', ids.join(','), '--widths', widths.join(','), '--langs', langs.join(',')],
    { stdio: 'inherit' },
  );
  if (done.status !== 0) {
    // A round whose capture failed was never shown: take it away, so that the next call does not copy it.
    fs.rmSync(round, { recursive: true, force: true });
    console.error(`the capture failed, ${round} was not made: are the mock and the app of the session running?`);
    process.exit(done.status ?? 1);
  }
}

const register = path.join(round, 'boards.js');
const subject = path.basename(run);
if (fs.existsSync(register)) {
  // The copied register keeps its boards; only its round number moves on.
  fs.writeFileSync(register, fs.readFileSync(register, 'utf8').replace(/round: \d+,/, `round: ${number},`));
} else {
  // The window of the capture: the height of the width, or the one a row of the list asks for (a short screen).
  const listed = JSON.parse(fs.readFileSync(path.join(here, '../../ui-audit/rows/web.json'), 'utf8')).rows;
  const sizesOf = (id) => widths.map((w) => ({ id: String(w), w, h: listed.find((row) => row.id === id)?.height ?? heightOf(w) }));
  const today = ids.map((id) => ({
    id: `today-${id}`,
    title: id,
    lead: 'The screen as the app draws it today, from a capture.',
    versions: [['before', 'Today']],
    cases: [{ id, title: id, frame: id }],
    sizes: sizesOf(id),
  }));
  const text = `// The boards of this round. A board:
//   id, title          its name in the viewer
//   asks: [1, 2]       the numbers of the operator's choices it belongs to
//   lead, look: []     its notes: what it is for, and what to look at (plain text)
//   versions           [['before', 'Today'], ['after', 'Proposed'], ['b', 'Alternative B']]
//   cases              the states, one at a time: { id, title, frame: '<captured row>', change?: '<name in CHANGES>' }
//   sizes              [{ id, w, h }]
//   change             the name of the function in CHANGES that draws every version but 'before'
//   text: [], table: { head: [], rows: [[]] }     a board that is read instead of a screen
//   pictures: [{ title, file }]                    pictures lying in this folder, side by side (terminal screens)
window.BOARDS = {
  subject: ${JSON.stringify(subject)},
  round: ${number},
  languages: ${JSON.stringify(langs)},
  groups: [
    { title: 'Today', boards: ${JSON.stringify(today, null, 2).replace(/\n/g, '\n    ')} },
  ],
};

// What a proposed version changes on the replayed page: (document, { version, lang, theme, width }) => void.
// Build new parts from nodes and text, and give them the classes of a part the app already draws that way, so that
// a proposal is in the app's own styles and tokens and not in a look of the board's own.
window.CHANGES = {};
`;
  fs.writeFileSync(register, text);
}
console.log(`round ${number}: file://${path.join(round, 'index.html')}`);
