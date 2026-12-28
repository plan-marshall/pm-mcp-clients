// Takes the pictures of a row list: every chosen row at every chosen variant, with its measurements and, on
// request, its axe result and the states of its controls. One mock serves one user, so the rows run one after the
// other; a picture is written only when the page shows the language, theme and width that were asked for.
//
// usage: node web/capture.mjs --variants 1440:en:light,390:en:dark [choice] [options]
//   choice   --rest | --ids a,b,c | --routes /plans/[id],/overview | --areas A,B | --all     (default --rest)
//   options  --limit N        the first N rows of the choice
//            --axe            run the axe rules on every picture
//            --controls       also hover and focus every control of the page, one picture each
//            --window         the window only; without it a picture shows the whole document, except for a row
//                             marked `window` (a menu or dialogue, which belongs to the window it opened in)
//            --scrolled       also one picture of every own scroll area of the page, scrolled to its end
//            --media print | --forced-colors | --reduced-motion      one preference for the whole run
//            --tag NAME       a suffix for the file names, so that a second pass does not overwrite the first
// writes   $OUT/shots/<row>__<width>-<lang>-<theme>[-tag].png, $OUT/web-results.jsonl (one line per picture)
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { APP, OUT, axe, enter, launch, measure, mock, newPage, open, pairStorage, play, settle } from './lib.mjs';

const args = process.argv.slice(2);
// A word the tool does not know is an error: a pass that ran without its tag has overwritten the main pictures.
const KNOWN = { flags: ['all', 'rest', 'axe', 'controls', 'scrolled', 'window', 'forced-colors', 'reduced-motion'], values: ['ids', 'routes', 'areas', 'variants', 'limit', 'tag', 'media'] };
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
const flag = (name) => args.includes(`--${name}`);
const value = (name) => (args.includes(`--${name}`) ? args[args.indexOf(`--${name}`) + 1] : undefined);
const listOf = (name) => (value(name) ?? '').split(',').filter(Boolean);

const here = import.meta.dirname;
const data = JSON.parse(fs.readFileSync(path.join(here, '../../rows/web.json'), 'utf8'));
const variants = listOf('variants').map((entry) => {
  const [width, lang, theme] = entry.split(':');
  return { width: Number(width), lang, theme };
});
if (variants.length === 0 || variants.some((v) => !v.width || !/^(en|de)$/.test(v.lang) || !/^(light|dark)$/.test(v.theme))) {
  console.error('name the variants as --variants <width>:<en|de>:<light|dark>[,…]');
  process.exit(2);
}

/**
 * The rows the call chose, in list order.
 * @returns {object[]} the rows
 */
function chosen() {
  let rows = data.rows;
  if (flag('ids')) {
    const ids = listOf('ids');
    const unknown = ids.filter((id) => !rows.some((row) => row.id === id));
    if (unknown.length > 0) throw new Error(`no such row: ${unknown.join(', ')}`);
    rows = ids.map((id) => rows.find((row) => row.id === id));
  } else if (flag('routes')) rows = rows.filter((row) => listOf('routes').includes(row.route));
  else if (flag('areas')) rows = rows.filter((row) => listOf('areas').includes(row.area));
  else if (!flag('all')) rows = rows.filter((row) => row.rest === true);
  if (rows.length === 0) throw new Error('the choice names no row of the list: check the ids, routes or areas');
  return rows.slice(0, Number(value('limit') ?? rows.length));
}

// A preference pass names its pictures after the preference, so that it never overwrites the plain ones.
const label =
  value('tag') ??
  [flag('forced-colors') && 'forced', flag('reduced-motion') && 'still', value('media')].filter(Boolean).join('-');
const tag = label ? `-${label}` : '';
const shots = path.join(OUT, 'shots');
fs.mkdirSync(shots, { recursive: true });
const results = path.join(OUT, 'web-results.jsonl');
const record = (entry) => fs.appendFileSync(results, `${JSON.stringify(entry)}\n`);
const hashes = new Map();

/**
 * Writes a picture and says whether the same pixels were written before in this run.
 * @param {import('playwright').Page} page the page
 * @param {string} name the file name without its ending
 * @param {object} [options] the screenshot options
 * @returns {Promise<{file: string, sameAs?: string}>} the file and the earlier picture with the same pixels
 */
async function shoot(page, name, options = {}) {
  const take = () => page.screenshot({ animations: 'disabled', fullPage: !flag('window'), ...options });
  // One more try: a picture that timed out once is as a rule there the second time.
  const buffer = await take().catch(take);
  const hash = crypto.createHash('sha1').update(buffer).digest('hex');
  const file = `${name}.png`;
  fs.writeFileSync(path.join(shots, file), buffer);
  const sameAs = hashes.get(hash);
  if (!sameAs) hashes.set(hash, file);
  return sameAs ? { file, sameAs } : { file };
}

/**
 * Hovers and focuses every control of the page and takes one picture of each, cut to the control and its
 * surroundings. A control is named by its test id or its role and name, so that the same control at another
 * width gets the same file name.
 * @param {import('playwright').Page} page the page
 * @param {string} base the file name of the row's picture
 * @returns {Promise<object[]>} one entry per control state
 */
async function controls(page, base) {
  const found = await page.evaluate(() => {
    const seen = new Set();
    const out = [];
    const all = document.querySelectorAll('button, a[href], input, select, textarea, [role=tab], [role=menuitem]');
    for (const element of all) {
      const box = element.getBoundingClientRect();
      if (box.width === 0 || box.height === 0 || box.bottom < 0 || box.top > innerHeight) continue;
      const name =
        element.dataset.testid ??
        `${element.getAttribute('role') ?? element.tagName.toLowerCase()}-${(element.getAttribute('aria-label') ?? element.textContent ?? '').trim().slice(0, 24)}`;
      const key = name.toLowerCase().replace(/[^a-z0-9]+/g, '-');
      if (seen.has(key)) continue;
      seen.add(key);
      element.dataset.auditControl = key;
      out.push({ key, disabled: element.matches(':disabled,[aria-disabled=true]') });
    }
    return out;
  });
  const states = [];
  for (const control of found) {
    const target = page.locator(`[data-audit-control="${control.key}"]`).first();
    const box = await target.boundingBox();
    if (!box) continue;
    const clip = {
      x: Math.max(0, box.x - 24),
      y: Math.max(0, box.y - 24),
      width: Math.min(box.width + 48, page.viewportSize().width - Math.max(0, box.x - 24)),
      height: box.height + 48,
    };
    for (const state of control.disabled ? ['disabled'] : ['hover', 'focus']) {
      if (state === 'hover') await target.hover({ force: true }).catch(() => {});
      if (state === 'focus') await target.focus().catch(() => {});
      const shot = await shoot(page, `${base}__ctl-${control.key}-${state}`, { clip, fullPage: false });
      const ring =
        state === 'focus'
          ? await target.evaluate((element) => {
              const style = getComputedStyle(element);
              return style.outlineStyle !== 'none' || style.boxShadow !== 'none';
            })
          : undefined;
      states.push({ control: control.key, state, ...shot, ...(ring === false ? { noFocusMark: true } : {}) });
    }
    await page.mouse.move(0, 0);
  }
  return states;
}

/**
 * Scrolls every own scroll area of the page to its end and takes a picture of the window each time: what lies
 * below the fold of a list is seen by nobody who looks at the resting picture alone.
 * @param {import('playwright').Page} page the page
 * @param {string} base the file name of the row's picture
 * @returns {Promise<object[]>} one entry per scroll area
 */
async function scrolled(page, base) {
  const count = await page.evaluate(() => {
    let index = 0;
    for (const element of document.querySelectorAll('body *')) {
      const style = getComputedStyle(element);
      const down = /auto|scroll/.test(style.overflowY) && element.scrollHeight > element.clientHeight + 40;
      const across = /auto|scroll/.test(style.overflowX) && element.scrollWidth > element.clientWidth + 40;
      if ((down || across) && element.clientHeight > 40) element.dataset.auditScroll = String((index += 1));
    }
    return index;
  });
  const out = [];
  for (let index = 1; index <= count; index += 1) {
    await page.evaluate((n) => {
      const element = document.querySelector(`[data-audit-scroll="${n}"]`);
      element.scrollTo(element.scrollWidth, element.scrollHeight);
    }, index);
    await settle(page, { quiet: 120, cap: 1500 });
    out.push(await shoot(page, `${base}__scrolled-${index}`, { fullPage: false }));
  }
  return out;
}

const rows = chosen();
const browser = await launch();
await enter({ scenario: 'fully-onboarded' });
const paired = await pairStorage(browser);
const context = {
  reducedMotion: flag('reduced-motion') ? 'reduce' : undefined,
  forcedColors: flag('forced-colors') ? 'active' : undefined,
};
let page = await newPage(browser, { storage: paired, ...context });
let unpairedPage;
let written = 0;
let failed = 0;
let refused = 0;
let last;
// A row of certain widths only is taken at those of the chosen variants; when none of them is chosen, at its own
// widths in the first variant's language and theme, so that no chosen row is left without a line in the results.
const variantsOf = (row) => {
  if (!row.widths) return variants;
  const fit = variants.filter((v) => row.widths.includes(v.width));
  return fit.length > 0 ? fit : row.widths.map((width) => ({ ...variants[0], width }));
};
const own = rows.filter((row) => row.widths && !variants.some((v) => row.widths.includes(v.width)));
for (const row of own) console.log(`${row.id}: taken at its own ${row.widths.join(', ')} px, no chosen variant has that width`);

for (const row of rows) {
  for (const variant of variantsOf(row)) {
    const name = `${row.id}__${variant.width}-${variant.lang}-${variant.theme}${tag}`;
    const entry = { row: row.id, route: row.route, ...variant, tag: label };
    const started = Date.now();
    try {
      // The mock is entered again when the scenario or state changes, and before every row that acts on it.
      const place = `${row.scenario}#${row.state ?? ''}#${row.held === true}`;
      if (place !== last || row.serial || row.steps) {
        await enter(row);
        last = row.serial || row.steps ? undefined : place;
      }
      if (row.fresh) {
        await page.context().close();
        page = await newPage(browser, { storage: paired, ...context });
      }
      let target = page;
      if (row.unpaired) {
        unpairedPage ??= await newPage(browser, context);
        target = unpairedPage;
      }
      target.log.length = 0;
      const status = await open(target, { ...variant, height: row.height, media: value('media') }, row.path);
      // An error page of the server is no picture of the row, however well it is drawn.
      // A row that is there to show such a page says so ("status" in the list) and is taken.
      const errorPageWanted = row.status !== undefined;
      if (row.status === undefined ? status >= 400 : status !== row.status) {
        refused += 1;
        record({ ...entry, refused: `the app answered ${status} for ${row.path}` });
        console.error(`refused ${name}: ${status}`);
        continue;
      }
      const settled = await settle(target);
      if (row.steps) await play(target, variant.lang, row.steps);
      const measured = await measure(target);
      // The dev server draws its own error page with status 200: a page that says only a status is no picture either.
      if (!errorPageWanted && /^[45]\d\d\b/.test(measured.text.trim()) && measured.text.trim().length < 200) {
        refused += 1;
        record({ ...entry, refused: `the app shows an error page for ${row.path}: ${measured.text.trim().slice(0, 60)}` });
        console.error(`refused ${name}: ${measured.text.trim().slice(0, 60)}`);
        continue;
      }
      const [lang, theme, width] = measured.shown;
      if (lang !== variant.lang || (theme && theme !== variant.theme) || width !== variant.width) {
        refused += 1;
        record({ ...entry, refused: `the page shows ${lang}/${theme}/${width}` });
        continue;
      }
      const shot = await shoot(target, name, row.window ? { fullPage: false } : {});
      const { text, shown, ...numbers } = measured;
      fs.mkdirSync(path.join(OUT, 'text'), { recursive: true });
      fs.writeFileSync(path.join(OUT, 'text', `${name}.txt`), text);
      const acts = row.steps ? await mock('/mock/acts').catch(() => undefined) : undefined;
      record({
        ...entry,
        ...shot,
        ms: Date.now() - started,
        loading: settled.loading,
        ...numbers,
        log: [...new Set(target.log)].slice(0, 12),
        ...(acts ? { acts } : {}),
        ...(flag('axe') ? { axe: await axe(target) } : {}),
        ...(flag('controls') ? { controls: await controls(target, name) } : {}),
        ...(flag('scrolled') ? { scrolled: await scrolled(target, name) } : {}),
      });
      written += 1;
      if (written % 10 === 0) console.error(`${written} pictures so far`);
    } catch (error) {
      failed += 1;
      record({ ...entry, failed: String(error.message ?? error).split('\n')[0].slice(0, 300), ms: Date.now() - started });
    }
  }
}
await browser.close();
console.log(
  `${rows.length} rows at ${variants.length} variants against ${APP} (${own.length} at their own width): ${written} pictures, ` +
    `${refused} refused, ${failed} failed; results in ${results}`,
);
process.exit(failed + refused > 0 ? 1 : 0);
