// Saves real screens of the running app for the boards: the page as the app drew it, and the app's own styles.
// Nothing of the app is copied into the repository: the styles are read from the running app each time and written
// into the round's folder, which lies under .plan/temp.
//
// usage: node kit/capture.mjs <round folder> --ids plan,overview [--widths 1440,390] [--langs en,de]
//   needs the session of `ui-audit/scripts/prepare.sh --design <subject>` and the mock and app started from $WT.
//   The rows are those of ui-audit/rows/web.json: a row is a view in a scenario state, with its steps.
// writes  <round>/frames/<row>__<width>__<lang>.js and <round>/app.css
import fs from 'node:fs';
import path from 'node:path';
import { enter, launch, newPage, open, pairStorage, play, settle } from '../../ui-audit/scripts/web/lib.mjs';

const args = process.argv.slice(2);
const round = args[0] && !args[0].startsWith('--') ? path.resolve(args[0]) : undefined;
const listOf = (name, fallback) =>
  (args.includes(`--${name}`) ? args[args.indexOf(`--${name}`) + 1] : fallback).split(',').filter(Boolean);
const ids = listOf('ids', '');
if (!round || ids.length === 0) {
  console.error('usage: node kit/capture.mjs <round folder> --ids <row>[,<row>] [--widths 1440,390] [--langs en,de]');
  process.exit(2);
}
const widths = listOf('widths', '1440,390').map(Number);
const langs = listOf('langs', 'en');
const here = import.meta.dirname;
const rows = JSON.parse(fs.readFileSync(path.join(here, '../../ui-audit/rows/web.json'), 'utf8')).rows;

/**
 * Reads the page in the browser: its body without scripts and event attributes, and every style rule with the
 * files it refers to (icons, fonts) made part of the text, because a page opened from disk can load none of them.
 * @returns {Promise<object>} the frame and the style parts
 */
async function grab() {
  const inline = async (text, base) => {
    const found = [...text.matchAll(/url\((['"]?)(?!data:)([^'")]+)\1\)/g)];
    let out = text;
    for (const [whole, , address] of found) {
      try {
        const blob = await (await fetch(new URL(address, base))).blob();
        const data = await new Promise((resolve) => {
          const reader = new FileReader();
          reader.onload = () => resolve(reader.result);
          reader.readAsDataURL(blob);
        });
        out = out.replace(whole, `url("${data}")`);
      } catch {
        // a file that cannot be fetched stays a broken reference, as it would be for a person
      }
    }
    return out;
  };
  const styles = [];
  for (const sheet of document.styleSheets) {
    const owner = sheet.ownerNode;
    const id = owner.dataset?.viteDevId ?? sheet.href ?? `inline-${styles.length}`;
    let text;
    try {
      text = [...sheet.cssRules].map((rule) => rule.cssText).join('\n');
    } catch {
      continue; // a sheet of another origin cannot be read
    }
    styles.push([id, await inline(text, sheet.href ?? location.href)]);
  }
  const body = document.body.cloneNode(true);
  for (const node of body.querySelectorAll('script, noscript, iframe, object, embed')) node.remove();
  for (const node of body.querySelectorAll('[href^="javascript:" i], [action^="javascript:" i]')) {
    node.removeAttribute('href');
    node.removeAttribute('action');
  }
  const live = [...document.body.querySelectorAll('input, textarea, select')];
  [...body.querySelectorAll('input, textarea, select')].forEach((copy, index) => {
    const original = live[index];
    if (copy.tagName === 'TEXTAREA') copy.textContent = original.value;
    else if (copy.tagName === 'SELECT') [...copy.options].forEach((option, n) => option.toggleAttribute('selected', original.options[n].selected));
    else if (copy.type === 'checkbox' || copy.type === 'radio') copy.toggleAttribute('checked', original.checked);
    else copy.setAttribute('value', original.value);
  });
  for (const node of body.querySelectorAll('*')) {
    for (const attribute of [...node.attributes]) if (attribute.name.startsWith('on')) node.removeAttribute(attribute.name);
  }
  // An icon drawn through a custom property of its own style attribute is part of the screen too.
  for (const node of body.querySelectorAll('[style*="url("]')) {
    node.setAttribute('style', await inline(node.getAttribute('style'), location.href));
  }
  // The picture the browser chose among the sources of an image is the one a person saw: it becomes the only one.
  const shown = [...document.body.querySelectorAll('img')].map((image) => image.currentSrc);
  [...body.querySelectorAll('img')].forEach((image, index) => {
    if (shown[index]) image.setAttribute('src', shown[index]);
    image.removeAttribute('srcset');
    image.removeAttribute('sizes');
  });
  for (const source of body.querySelectorAll('picture > source')) source.remove();
  for (const image of body.querySelectorAll('img[src]')) {
    const source = image.getAttribute('src');
    if (source.startsWith('data:')) continue;
    const data = /^url\("(data:[^"]+)"\)$/.exec(await inline(`url(${source})`, location.href))?.[1];
    if (data) image.setAttribute('src', data);
  }
  return {
    frame: { html: body.innerHTML, bodyClass: document.body.className, title: document.title, url: location.pathname + location.search, height: document.documentElement.scrollHeight },
    styles,
  };
}

fs.mkdirSync(path.join(round, 'frames'), { recursive: true });
const browser = await launch();
await enter({ scenario: 'fully-onboarded' });
const pairedPage = await newPage(browser, { storage: await pairStorage(browser) });
let unpairedPage;
// More screens for a round that has some keep the style parts those were taken with: a part is only ever added.
const sheet = path.join(round, 'app.css');
const parts = new Map();
for (const part of fs.existsSync(sheet) ? fs.readFileSync(sheet, 'utf8').split(/^(?=\/\* part: )/m) : []) {
  const id = /^\/\* part: (.*?) \*\/\n/.exec(part);
  if (id) parts.set(id[1], part.slice(id[0].length).replace(/\n$/, ''));
}
let written = 0;
// The styles are written whatever happens: a row that fails must not leave the frames written before it without them.
try {
  for (const id of ids) {
    const row = rows.find((entry) => entry.id === id);
    if (!row) throw new Error(`no such row in ui-audit/rows/web.json: ${id}`);
    for (const width of widths) {
      for (const lang of langs) {
        await enter(row);
        // A row of the pairing screen is taken on a page that holds no pairing, as the audit takes it.
        const page = row.unpaired ? (unpairedPage ??= await newPage(browser)) : pairedPage;
        // Always the light theme: the app's dark theme is a set of rules under its theme attribute, so the replay
        // shows either theme from one capture.
        const status = await open(page, { width, lang, theme: 'light', height: row.height }, row.path);
        // An error page is no screen of the row, as in the audit's capture; the dev server draws its own with 200.
        if (row.status === undefined ? status >= 400 : status !== row.status) throw new Error(`${id}: the app answered ${status} for ${row.path}: no frame written`);
        let settled = await settle(page);
        if (row.steps) {
          await play(page, lang, row.steps);
          // What counts is the page after its steps: data may have arrived while they waited.
          settled = await settle(page);
        }
        const said = (await page.evaluate(() => document.body.innerText)).trim();
        if (row.status === undefined && /^[45]\d\d\b/.test(said) && said.length < 200) {
          throw new Error(`${id}: the app drew an error page (${said.replace(/\s+/g, ' ')}): no frame written`);
        }
        if (settled.loading) throw new Error(`${id} at ${width} ${lang} was still loading: no frame written`);
        const { frame, styles } = await page.evaluate(grab);
        for (const [key, text] of styles) if (!parts.has(key.replace(/\*\//g, ''))) parts.set(key.replace(/\*\//g, ''), text);
        const key = `${id}__${width}__${lang}`;
        fs.writeFileSync(
          path.join(round, 'frames', `${key}.js`),
          `(window.FRAMES ??= {})[${JSON.stringify(key)}] = ${JSON.stringify(frame).replace(/</g, '\\u003c')};\n`,
        );
        written += 1;
      }
    }
  }
} finally {
  await browser.close();
  fs.writeFileSync(sheet, [...parts].map(([id, text]) => `/* part: ${id} */\n${text}`).join('\n'));
}
console.log(`${written} frames and app.css (${parts.size} style parts of the running app) in ${round}`);
