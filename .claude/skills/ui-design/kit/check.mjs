// Checks a round before it is shown: the register is sound, every screen it names has its frame, and every board
// opens from disk in both themes without an error and with a page in it. With --axe it also runs the contrast rule
// on every screen, proposed ones included, which is where a new colour pair is caught.
//
// usage: node kit/check.mjs <round folder> [--axe]     needs the session (for Playwright of pm-web-e2e); exit 1 on a fault
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { pathToFileURL } from 'node:url';

const round = process.argv[2] ? path.resolve(process.argv[2]) : undefined;
const modules = process.env.UI_AUDIT_NODE_MODULES;
if (!round || !modules) {
  console.error('usage: node kit/check.mjs <round folder> [--axe]   (with the sourced session)');
  process.exit(2);
}
const faults = [];
const sandbox = { window: {} };
vm.runInNewContext(fs.readFileSync(path.join(round, 'boards.js'), 'utf8'), sandbox);
const { BOARDS: register, CHANGES: changes = {} } = sandbox.window;
const boards = (register?.groups ?? []).flatMap((group) => group.boards);
const languages = register?.languages ?? ['en'];
if (languages.length === 0) faults.push('the register names no language');
const ids = new Set();
const asked = new Set();
for (const board of boards) {
  if (ids.has(board.id)) faults.push(`board ${board.id}: its id is taken twice`);
  ids.add(board.id);
  for (const ask of board.asks ?? []) asked.add(ask);
  if (!board.cases && !board.text && !board.table && !board.pictures) faults.push(`board ${board.id}: neither a screen nor a text`);
  // A board of screens with an empty list shows nothing, and nothing of it would be opened below.
  // Two states of one id have one address: the second would never be opened.
  const states = (board.cases ?? []).map((entry) => entry.id);
  for (const state of new Set(states.filter((id, index) => states.indexOf(id) !== index))) faults.push(`board ${board.id}: the state ${state} is there twice`);
  for (const list of board.cases ? ['cases', 'sizes', 'versions'] : []) {
    if (!Array.isArray(board[list]) || board[list].length === 0) faults.push(`board ${board.id}: its ${list} are empty`);
  }
  for (const picture of board.pictures ?? []) {
    if (!fs.existsSync(path.join(round, picture.file))) faults.push(`board ${board.id}: no picture ${picture.file}`);
  }
  for (const entry of board.cases ?? []) {
    for (const size of board.sizes ?? []) {
      for (const lang of register.languages ?? ['en']) {
        const file = `frames/${entry.frame}__${size.w}__${lang}.js`;
        if (!fs.existsSync(path.join(round, file))) faults.push(`board ${board.id}, ${entry.id}: no ${file}`);
      }
    }
    const change = entry.change ?? board.change;
    if (change && typeof changes[change] !== 'function') faults.push(`board ${board.id}: no change "${change}" in CHANGES`);
    if (!change && (board.versions ?? []).some(([version]) => version !== 'before')) {
      faults.push(`board ${board.id}, ${entry.id}: a proposed version without a change shows today's screen twice`);
    }
  }
}
if (asked.size > 10) faults.push(`${asked.size} choices for the operator: at most ten in a round`);

const { chromium } = await import(`${modules}/playwright/index.mjs`);
const { default: AxeBuilder } = await import(`${modules}/@axe-core/playwright/dist/index.mjs`);
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1600, height: 1000 } });
const errors = [];
page.on('pageerror', (error) => errors.push(String(error)));
page.on('request', (request) => {
  const address = request.url();
  const inside = address.startsWith('data:') || address.startsWith(`${pathToFileURL(round).href}/`);
  if (!inside) errors.push(`loads from outside the folder: ${address}`);
});
let screens = 0;
for (const board of boards) {
  for (const theme of ['light', 'dark']) {
    for (const [entry, lang] of (board.cases ?? [undefined]).flatMap((one) => (one ? languages : languages.slice(0, 1)).map((l) => [one, l]))) {
      errors.length = 0;
      const choice = new URLSearchParams({ board: board.id, theme, lang, ...(entry ? { case: entry.id } : {}) });
      await page.goto(`file://${path.join(round, 'index.html')}#${choice}`);
      await page.reload();
      await page.waitForSelector('html[data-ready="1"]');
      for (const frame of page.frames().slice(1)) {
        await frame.waitForSelector('html[data-ready="1"]', { timeout: 10000 }).catch(() => errors.push(`a screen did not load: ${frame.url().split('#')[1]}`));
        screens += 1;
        const empty = await frame.evaluate(() => document.body.children.length === 0 || document.body.innerText.trim().length < 20).catch(() => true);
        if (empty) errors.push(`an empty screen: ${frame.url().split('#')[1]}`);
        // The theme is read from what is drawn, not from the attribute the replay set: the page's background is
        // dark in the dark theme and light in the light one.
        const light = await frame
          .evaluate(() => {
            const paint = (node) => getComputedStyle(node).backgroundColor.match(/[\d.]+/g)?.map(Number) ?? [];
            const [r, g, b, a = 1] = [document.body, document.documentElement].map(paint).find((c) => (c[3] ?? 1) > 0) ?? [255, 255, 255];
            return a > 0 && (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255 > 0.5;
          })
          .catch(() => undefined);
        if (light !== (theme === 'light')) errors.push(`a screen drawn ${light ? 'light' : 'dark'}, asked for ${theme}`);
      }
      if (process.argv.includes('--axe') && entry) {
        for (const frame of page.frames().slice(1)) {
          // Its own context, which axe needs, at the width the screen is shown in.
          const width = await frame.evaluate(() => window.innerWidth).catch(() => 1440);
          const context = await browser.newContext({ viewport: { width, height: 900 } });
          const single = await context.newPage();
          await single.goto(frame.url());
          await single.waitForSelector('html[data-ready="1"]');
          const result = await new AxeBuilder({ page: single }).withRules(['color-contrast']).analyze();
          for (const violation of result.violations) errors.push(`contrast: ${violation.nodes.length} places in ${frame.url().split('#')[1]}`);
          await context.close();
        }
      }
      for (const error of new Set(errors)) faults.push(`board ${board.id} (${theme}, ${lang}): ${error}`);
    }
  }
}
await browser.close();
for (const fault of faults) console.log(fault);
console.log(`${boards.length} boards, ${screens} screens opened from disk in two themes and every language, ${faults.length} faults`);
process.exit(faults.length > 0 ? 1 : 0);
