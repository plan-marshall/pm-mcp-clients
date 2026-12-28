// Takes pictures of the boards of a round as the viewer shows them from disk, so that every board is looked at
// before the operator sees it: one picture per board, state, theme and language, into <run>/looks/round-N/.
// usage: node kit/look.mjs <round folder> [--board <id>] [--theme light|dark] [--lang en] [--zoom 100]
//        [--notes]   the board's text above the screens, left out by default so that the screens are large
//        (with the sourced session, for the browser)
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const args = process.argv.slice(2);
const round = args[0] && !args[0].startsWith('--') ? path.resolve(args[0]) : undefined;
const modules = process.env.UI_AUDIT_NODE_MODULES;
if (!round || !modules) {
  console.error('usage: node kit/look.mjs <round folder> [--board <id>] [--theme light|dark] [--lang en] [--zoom 100]   (with the sourced session)');
  process.exit(2);
}
const value = (name) => (args.includes(`--${name}`) ? args[args.indexOf(`--${name}`) + 1] : undefined);
const sandbox = { window: {} };
vm.runInNewContext(fs.readFileSync(path.join(round, 'boards.js'), 'utf8'), sandbox);
const register = sandbox.window.BOARDS;
const boards = (register?.groups ?? []).flatMap((group) => group.boards).filter((board) => !value('board') || board.id === value('board'));
if (boards.length === 0) {
  console.error(`no board ${value('board') ?? ''} in ${round}`);
  process.exit(1);
}
const themes = value('theme') ? [value('theme')] : ['light', 'dark'];
const languages = value('lang') ? [value('lang')] : (register.languages ?? ['en']);
const out = path.join(path.dirname(round), 'looks', path.basename(round));
fs.mkdirSync(out, { recursive: true });

const { chromium } = await import(`${modules}/playwright/index.mjs`);
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1800, height: 1100 } });
let count = 0;
let blank = 0;
for (const board of boards) {
  for (const entry of board.cases ?? [undefined]) {
    for (const theme of themes) {
      for (const lang of languages) {
        const choice = new URLSearchParams({ board: board.id, theme, lang, zoom: value('zoom') ?? '50', notes: args.includes('--notes') ? '1' : '0', ...(entry ? { case: entry.id } : {}) });
        await page.goto(`file://${path.join(round, 'index.html')}#${choice}`);
        await page.reload();
        await page.waitForSelector('html[data-ready="1"]');
        // A screen below the window is not drawn: the window grows to the whole board before the picture.
        await page.setViewportSize({ width: 1800, height: Math.min(16000, await page.evaluate(() => document.documentElement.scrollHeight)) });
        for (const frame of page.frames().slice(1)) {
          await frame.waitForSelector('html[data-ready="1"]', { timeout: 10000 }).catch(() => {
            blank += 1;
            console.error(`a screen did not load on ${board.id} (${theme}, ${lang})`);
          });
        }
        const name = [board.id, entry?.id, theme, lang].filter(Boolean).join('__');
        await page.screenshot({ path: path.join(out, `${name}.png`), fullPage: true });
        await page.setViewportSize({ width: 1800, height: 1100 });
        count += 1;
      }
    }
  }
}
await browser.close();
console.log(`${count} pictures of ${boards.length} boards in ${out}, ${blank} screens that did not load`);
process.exit(blank > 0 ? 1 : 0);
