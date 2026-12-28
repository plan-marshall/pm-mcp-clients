// Shared helpers of the web captures: the session, the mock, the browser, pairing, waiting, measuring, the steps
// of a row. Everything comes from the sourced session file (prepare.sh); nothing is guessed.
import fs from 'node:fs';
import path from 'node:path';

/**
 * Reads a value of the sourced session and stops when it is missing.
 * @param {string} name the variable prepare.sh wrote
 * @returns {string} its value
 */
export function session(name) {
  const value = process.env[name];
  if (!value) throw new Error(`${name} is not set: source the session.env that prepare.sh wrote`);
  return value;
}

export const OUT = session('OUT');
export const WT = session('WT');
export const COMMIT = session('COMMIT');
export const APP = `http://localhost:${session('PM_WEB_PORT')}`;
export const MOCK = `http://127.0.0.1:${session('PM_MOCK_WEB_PORT')}`;
export { HEIGHT, heightOf } from './sizes.mjs';
import { heightOf } from './sizes.mjs';
export const AXE_RULES = ['color-contrast', 'link-in-text-block', 'nested-interactive', 'button-name', 'label'];

const NODE_MODULES = session('UI_AUDIT_NODE_MODULES');
const { chromium } = await import(`${NODE_MODULES}/playwright/index.mjs`);
const { default: AxeBuilder } = await import(`${NODE_MODULES}/@axe-core/playwright/dist/index.mjs`);

/**
 * Calls the mock: a GET without a body, a POST with one.
 * @param {string} route the path, with its leading slash
 * @param {object} [body] the JSON body of a POST
 * @returns {Promise<any>} the parsed answer, or its text
 */
export async function mock(route, body) {
  const response = await fetch(
    `${MOCK}${route}`,
    body === undefined
      ? { method: 'GET' }
      : { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(body) },
  );
  const text = await response.text();
  if (!response.ok) throw new Error(`mock ${route} answered ${response.status}: ${text.slice(0, 200)}`);
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

/**
 * The scenario file to enter. A row marked `held` is served from a copy of its scenario without the `auto` steps,
 * so that a picture shows the state that is named and not the one after it. The copy lies in the run's folder.
 * @param {string} scenario the scenario name
 * @param {boolean} held whether the states must not advance by themselves
 * @returns {string} the name, or the path of the held copy
 */
export function scenarioSource(scenario, held) {
  if (!held) return scenario;
  const source = path.join(WT, 'pm-mock-runtime/src/main/resources/scenarios', `${scenario}.json`);
  const copy = JSON.parse(fs.readFileSync(source, 'utf8'));
  for (const state of Object.values(copy.states)) delete state.auto;
  const file = path.join(OUT, 'held', `${scenario}.json`);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(copy));
  return file;
}

/**
 * Puts the mock into the scenario and state of a row.
 * @param {{scenario: string, state?: string, held?: boolean}} row the row
 */
export async function enter(row) {
  await mock('/mock/scenario', { scenario: scenarioSource(row.scenario, row.held === true) });
  if (row.state) await mock(`/mock/goto/${row.state}`, {});
}

/**
 * Starts the browser: the installed Chrome when UI_AUDIT_CHANNEL names it, else Playwright's own Chromium.
 * @returns {Promise<import('playwright').Browser>} the browser
 */
export function launch() {
  const channel = process.env.UI_AUDIT_CHANNEL;
  return chromium.launch(channel ? { channel } : {});
}

/**
 * Pairs once and returns the storage every later page starts from. It waits for the stored device secret, which
 * is what pairing produces, and not for a text of one language.
 * @param {import('playwright').Browser} browser the browser
 * @returns {Promise<object>} the storage state of a paired browser
 */
export async function pairStorage(browser) {
  let { pairing_code: code } = await mock('/mock/state');
  if (!code) code = (await mock('/mock/pairing', {})).code;
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 } });
  const page = await context.newPage();
  await page.goto(`${APP}/pair#code=${code}`);
  await page
    .waitForFunction(() => Boolean(localStorage.getItem('pm_device_secret')), null, { timeout: 60000 })
    .catch(() => {
      throw new Error(`the browser was not paired within a minute at ${APP}/pair: is the app up? Its first page after a start is slow; open ${APP} once and run again.`);
    });
  const storage = await context.storageState();
  await context.close();
  return storage;
}

/**
 * Opens a page that records console errors, page errors and failed requests in `page.log`.
 * @param {import('playwright').Browser} browser the browser
 * @param {{storage?: object, reducedMotion?: 'reduce', forcedColors?: 'active'}} options the context's start
 * @returns {Promise<import('playwright').Page>} the page
 */
export async function newPage(browser, { storage, reducedMotion, forcedColors } = {}) {
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    storageState: storage,
    timezoneId: 'Europe/Berlin',
    reducedMotion,
    forcedColors,
  });
  const page = await context.newPage();
  page.log = [];
  page.on('console', (message) => {
    if (message.type() === 'error' || message.type() === 'warning') {
      page.log.push(`${message.type()}: ${message.text().slice(0, 220)}`);
    }
  });
  page.on('pageerror', (error) => page.log.push(`pageerror: ${String(error).slice(0, 220)}`));
  page.on('response', (response) => {
    if (response.status() >= 400) {
      page.log.push(`http ${response.status()} ${response.request().method()} ${response.url().replace(APP, '')}`);
    }
  });
  // A request that got no answer at all (refused, reset) is a failed request too; one the page gave up itself on
  // leaving is not.
  page.on('requestfailed', (request) => {
    const why = request.failure()?.errorText ?? 'failed';
    if (!why.includes('ERR_ABORTED')) page.log.push(`failed ${request.method()} ${request.url().replace(APP, '')}: ${why}`);
  });
  page.setDefaultTimeout(5000);
  return page;
}

/**
 * Sets width, language and theme, then opens the path. Language and theme are the app's own stored choices, written
 * before the page loads; everything else the last picture stored is removed.
 * @param {import('playwright').Page} page the page
 * @param {{width: number, lang: string, theme: string, height?: number}} variant what to show
 * @param {string} route the path to open
 */
export async function open(page, variant, route) {
  await page.setViewportSize({ width: variant.width, height: variant.height ?? heightOf(variant.width) });
  await page.emulateMedia({ colorScheme: variant.theme, media: variant.media ?? 'screen' });
  if (page.url() === 'about:blank') await page.goto(`${APP}/favicon.ico`).catch(() => {});
  await page.evaluate(
    ([lang, theme]) => {
      sessionStorage.clear();
      for (const key of Object.keys(localStorage)) {
        if (!/device|pair|secret/i.test(key)) localStorage.removeItem(key);
      }
      localStorage.setItem('pm_locale', lang);
      localStorage.setItem('pm_theme', theme);
    },
    [variant.lang, variant.theme],
  );
  const response = await page.goto(APP + route, { waitUntil: 'domcontentloaded' });
  return response?.status() ?? 0;
}

/**
 * Waits for what the page produces: fonts ready, no loading placeholder, and a quiet document. Never a fixed time:
 * the cap only ends a page that never comes to rest, and the answer says whether it was still loading.
 * @param {import('playwright').Page} page the page
 * @param {{quiet?: number, cap?: number}} [limits] the quiet window and the cap in milliseconds
 * @returns {Promise<{ms: number, loading: boolean}>} how long it took and whether a placeholder was left
 */
export function settle(page, { quiet = 300, cap = 6000 } = {}) {
  return page.evaluate(
    async ([quietMs, capMs]) => {
      const start = performance.now();
      await document.fonts.ready;
      let last = performance.now();
      const observer = new MutationObserver(() => {
        last = performance.now();
      });
      observer.observe(document, { subtree: true, childList: true, characterData: true, attributes: true });
      const loading = () =>
        [...document.querySelectorAll('.skeleton,[data-testid$="-loading"],[data-testid="skeleton"]')].some(
          (element) => element.getClientRects().length > 0,
        );
      const ready = () =>
        document.querySelector('main,[data-testid],h1') !== null && document.body.innerText.trim().length > 20;
      while (performance.now() - start < capMs) {
        const waited = performance.now() - start;
        if (ready() && performance.now() - last > quietMs && (!loading() || waited > capMs * 0.6)) break;
        await new Promise((resolve) => requestAnimationFrame(resolve));
      }
      observer.disconnect();
      return { ms: Math.round(performance.now() - start), loading: loading() };
    },
    [quiet, cap],
  );
}

/**
 * Measures what a still picture hides: sideways overflow, text past the edge, clipped text, own sideways scrollers.
 * @param {import('playwright').Page} page the page
 * @returns {Promise<object>} the measurements, with the page's visible text
 */
export function measure(page) {
  return page.evaluate(() => {
    const viewport = document.documentElement.clientWidth;
    const pastEdge = [];
    const clipped = [];
    const name = (element) =>
      `${element.tagName.toLowerCase()}.${[...element.classList].filter((c) => !c.startsWith('svelte-')).join('.')}`;
    const scrolls = (element) => {
      for (let parent = element.parentElement; parent; parent = parent.parentElement) {
        if (/auto|scroll|hidden/.test(getComputedStyle(parent).overflowX) && parent.scrollWidth > parent.clientWidth) {
          return true;
        }
      }
      return false;
    };
    for (const element of document.querySelectorAll('body *')) {
      const text = element.textContent.trim();
      if (element.children.length > 0 || !text) continue;
      const box = element.getBoundingClientRect();
      const style = getComputedStyle(element);
      if (!box.width || !box.height || style.visibility === 'hidden' || element.closest('.sr-only')) continue;
      if (box.right > viewport + 2 && !scrolls(element)) {
        pastEdge.push(`${name(element)} "${text.slice(0, 40)}" right=${Math.round(box.right)}`);
      }
      if (style.overflowX !== 'visible' && element.scrollWidth > element.clientWidth + 1) {
        clipped.push(`${name(element)} "${text.slice(0, 60)}"${element.closest('[title]') ? '' : ' (no title)'}`);
      }
    }
    const sideways = [...document.querySelectorAll('body, body *')]
      .filter(
        (element) =>
          element.scrollWidth > element.clientWidth + 2 &&
          element.clientWidth > 40 &&
          /auto|scroll/.test(getComputedStyle(element).overflowX),
      )
      .map((element) => `${name(element)} ${element.scrollWidth}>${element.clientWidth}`);
    return {
      url: location.pathname + location.search,
      title: document.title,
      overflow: document.documentElement.scrollWidth > viewport + 1,
      documentWidth: document.documentElement.scrollWidth,
      pastEdge: pastEdge.slice(0, 10),
      pastEdgeCount: pastEdge.length,
      clipped: clipped.slice(0, 12),
      clippedCount: clipped.length,
      sideways: sideways.slice(0, 6),
      headings: [...document.querySelectorAll('h1')].map((heading) => heading.innerText.trim()),
      text: document.body.innerText.replace(/\n+/g, '\n'),
      shown: [document.documentElement.lang, document.documentElement.dataset.theme ?? '', innerWidth],
    };
  });
}

/**
 * Runs the axe rules a picture cannot be trusted for.
 * @param {import('playwright').Page} page the page
 * @returns {Promise<Array<{id: string, count: number, sample: string[]}>>} the violated rules
 */
export async function axe(page) {
  const result = await new AxeBuilder({ page }).withRules(AXE_RULES).analyze();
  return result.violations.map((violation) => ({
    id: violation.id,
    count: violation.nodes.length,
    sample: violation.nodes
      .slice(0, 4)
      .map((node) => `${node.target.join(' ')} :: ${(node.any[0]?.message ?? '').slice(0, 160)}`),
  }));
}

let texts;

/**
 * The app's own texts in both languages, read once from the mock.
 * @returns {Promise<{en: Record<string, string>, de: Record<string, string>}>} key to text
 */
async function catalogue() {
  if (texts) return texts;
  texts = { en: {}, de: {} };
  const { areas } = await mock('/api/v1/messages');
  for (const lang of ['en', 'de']) {
    for (const area of areas) {
      try {
        Object.assign(texts[lang], await mock(`/api/v1/messages/${lang}/${area}`));
      } catch {
        // an area without texts in this language
      }
    }
  }
  return texts;
}

const literal = (text) => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/**
 * The pattern of a text a step names in English, in the language of the picture. The German text comes from the
 * app's catalogue, so a row is written once; a composed text the catalogue does not hold stops the row.
 * @param {string} english the English text of the step
 * @param {string} lang the language of the picture
 * @returns {Promise<RegExp>} the anchored pattern
 */
async function say(english, lang) {
  if (lang === 'en') return new RegExp(`^\\s*${literal(english)}\\s*$`, 'i');
  const all = await catalogue();
  const translated = Object.keys(all.en)
    .filter((key) => all.en[key].trim().toLowerCase() === english.toLowerCase())
    .map((key) => all[lang][key])
    .filter(Boolean);
  if (translated.length === 0) throw new Error(`the catalogue has no ${lang} text for "${english}"`);
  return new RegExp(`^\\s*(${[...new Set(translated)].map(literal).join('|')})\\s*$`, 'i');
}

/**
 * Plays the steps of a row. A step is a string whose first character says what it does:
 * `id` clicks a test id (through the overflow menu when a narrow head moved the act there), `=id::text` fills,
 * `!Key` presses, `#Text` clicks a button by name, `@Text` a tab, radio or label, `%Text` a menu item, `+id` hovers,
 * `*css` clicks the first visible match, `?css` waits for a selector.
 * @param {import('playwright').Page} page the page
 * @param {string} lang the language of the picture
 * @param {string[]} steps the steps
 */
export async function play(page, lang, steps) {
  const visible = (locator) => locator.locator('visible=true').first();
  for (const step of steps) {
    const rest = step.slice(1);
    if (step[0] === '!') await page.keyboard.press(rest);
    else if (step[0] === '=') await visible(page.getByTestId(rest.split('::')[0])).fill(rest.split('::')[1] ?? '');
    else if (step[0] === '#') await visible(page.getByRole('button', { name: await say(rest, lang) })).click();
    else if (step[0] === '%') await visible(page.getByRole('menuitem', { name: await say(rest, lang) })).click();
    else if (step[0] === '+') await visible(page.getByTestId(rest)).hover();
    else if (step[0] === '*') await visible(page.locator(rest)).click();
    else if (step[0] === '?') await visible(page.locator(rest)).waitFor();
    else if (step[0] === '@') {
      const name = await say(rest, lang);
      const target = page.getByRole('tab', { name }).or(page.getByRole('radio', { name })).or(page.getByLabel(name));
      await visible(target).click({ force: true });
    } else {
      const target = visible(page.getByTestId(step));
      await target.waitFor({ timeout: 1500 }).catch(() => {});
      const overflow = visible(page.getByTestId('action-bar-overflow'));
      if ((await target.count()) === 0 && (await overflow.count()) > 0) {
        await overflow.click();
        await settle(page, { quiet: 120, cap: 1500 });
      }
      await target.click({ timeout: 4000 });
    }
    await settle(page, { quiet: 150, cap: 2500 });
  }
}
