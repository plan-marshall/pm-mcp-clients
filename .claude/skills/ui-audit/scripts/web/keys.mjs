// Walks a row by keyboard alone: Tab from the top until the focus comes round, and records where it stands at each
// stop. It finds what a picture cannot: a control the keyboard never reaches, a stop without a visible mark, focus
// outside the window, a trap. With steps it plays a task by keys and records the stop after each key.
//
// usage: node web/keys.mjs --ids a,b [--variant 1440:en:light] [--max 120] [--keys Tab,Tab,Enter,…]
// writes $OUT/keys/<row>__<variant>.json and a picture of every stop that has a fault
import fs from 'node:fs';
import path from 'node:path';
import { OUT, enter, launch, newPage, open, pairStorage, play, settle } from './lib.mjs';

const args = process.argv.slice(2);
// A word the tool does not know is an error, not a walk with other settings than the ones asked for.
const KNOWN = { flags: [], values: ['ids', 'variant', 'max', 'keys'] };
for (let i = 0; i < args.length; i += 1) {
  const name = args[i].replace(/^--/, '');
  if (!args[i].startsWith('--') || !(KNOWN.flags.includes(name) || KNOWN.values.includes(name))) {
    throw new Error(`unknown argument "${args[i]}"; known: ${[...KNOWN.flags, ...KNOWN.values].map((n) => `--${n}`).join(' ')}`);
  }
  if (KNOWN.values.includes(name)) {
    i += 1;
    if (args[i] === undefined || args[i].startsWith('--')) throw new Error(`--${name} needs a value`);
  }
}
const value = (name, fallback) => (args.includes(`--${name}`) ? args[args.indexOf(`--${name}`) + 1] : fallback);
const [width, lang, theme] = value('variant', '1440:en:light').split(':');
const variant = { width: Number(width), lang, theme };
const max = Number(value('max', '120'));
const keys = value('keys', '').split(',').filter(Boolean);
const here = import.meta.dirname;
const data = JSON.parse(fs.readFileSync(path.join(here, '../../rows/web.json'), 'utf8'));
const ids = value('ids', '').split(',').filter(Boolean);
if (ids.length === 0) {
  console.error('name the rows: --ids a,b');
  process.exit(2);
}
const out = path.join(OUT, 'keys');
fs.mkdirSync(out, { recursive: true });

/** What has the focus, read in the page. */
const stop = () => {
  const element = document.activeElement;
  if (!element || element === document.body) return { name: 'body' };
  const box = element.getBoundingClientRect();
  const style = getComputedStyle(element);
  return {
    name: element.dataset.testid ?? `${element.tagName.toLowerCase()} "${(element.getAttribute('aria-label') ?? element.textContent ?? '').trim().slice(0, 40)}"`,
    marked: style.outlineStyle !== 'none' || style.boxShadow !== 'none',
    inWindow: box.bottom > 0 && box.right > 0 && box.top < innerHeight && box.left < innerWidth,
    hidden: box.width === 0 || box.height === 0,
  };
};

const browser = await launch();
await enter({ scenario: 'fully-onboarded' });
const pairedPage = await newPage(browser, { storage: await pairStorage(browser) });
let unpairedPage;
let faults = 0;
for (const id of ids) {
  const row = data.rows.find((entry) => entry.id === id);
  if (!row) throw new Error(`no such row: ${id}`);
  await enter(row);
  // A row of the pairing screen is walked on a page that holds no pairing, as the capture takes it.
  const page = row.unpaired ? (unpairedPage ??= await newPage(browser)) : pairedPage;
  const status = await open(page, { ...variant, height: row.height }, row.path);
  if (row.status === undefined ? status >= 400 : status !== row.status) {
    console.error(`${id}: the app answered ${status}, no walk`);
    faults += 1;
    continue;
  }
  await settle(page);
  if (row.steps) await play(page, lang, row.steps);
  const name = `${id}__${width}-${lang}-${theme}`;
  const stops = [];
  const sequence = keys.length > 0 ? keys : Array.from({ length: max }, () => 'Tab');
  for (const [index, key] of sequence.entries()) {
    await page.keyboard.press(key);
    await settle(page, { quiet: 80, cap: 1200 });
    const at = { key, ...(await page.evaluate(stop)) };
    const fault = at.name !== 'body' && (!at.marked || !at.inWindow || at.hidden);
    if (fault) {
      at.picture = `${name}__stop-${index + 1}.png`;
      await page.screenshot({ path: path.join(out, at.picture) });
      faults += 1;
    }
    stops.push(at);
    // A plain Tab walk ends when the focus is back at its first stop.
    if (keys.length === 0 && index > 0 && at.name === stops[0].name) break;
  }
  const reachable = await page.evaluate(
    () => [...document.querySelectorAll('button, a[href], input, select, textarea, [tabindex]:not([tabindex="-1"])')]
      .filter((element) => element.getClientRects().length > 0 && !element.matches(':disabled'))
      .map((element) => element.dataset.testid ?? '')
      .filter(Boolean),
  );
  const visited = new Set(stops.map((entry) => entry.name));
  const never = keys.length === 0 ? [...new Set(reachable)].filter((testid) => !visited.has(testid)) : [];
  const cameRound = keys.length > 0 || stops.length < max;
  fs.writeFileSync(path.join(out, `${name}.json`), JSON.stringify({ row: id, ...variant, stops, never, cameRound }, null, 1));
  console.log(`${id}: ${stops.length} stops, ${never.length} controls never reached${cameRound ? '' : ', the focus did not come round'}`);
}
await browser.close();
console.log(`${faults} stops with a fault; details in ${out}`);
