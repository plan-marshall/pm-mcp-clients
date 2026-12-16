/**
 * Text guard of CC-P-09.
 *
 * It collects the visible text of a page and reports the seven classes of defect the interface
 * review found so the suite fails on any regression: raw enums, state ids and placeholders that reach the operator
 * as catalogue keys instead of words, ISO timestamps beside the localised times, emoji as
 * interface iconography, interface words of the other language inside a localised page, and a word,
 * phrase or key hint that a broken string repeats or leaves dangling.
 *
 * The guard only reads the DOM. Content the model writes carries `data-model-text` and is
 * skipped. Raw enums and state ids are also skipped in code, in DSL token elements carrying
 * `data-dsl-token` (where the workflow editor names exact unit/block/icon identifiers), and in chips
 * whose class token starts with `badge`, `chip` or `tag` (`badge--danger`, `badge-subject`); a
 * prefixed tag such as `entry-kind-tag` or `status-tag` is read, because there the raw identifier
 * is the defect. Each of these skips silences the whole subtree below the element, not only the
 * element's own text. The other five rules (`placeholder`, `iso-time`, `emoji`, `foreign-word`,
 * `repeated-text`) report everywhere outside model-written content, including inside chips/badges and
 * `aria-label`/`title` attributes.
 *
 * `repeated-text` covers CC-F-05 ("Broken and repeated strings") in the shape one text can show it:
 * a word repeated immediately (`ended ended`), a phrase or sentence of two to eight words repeated
 * immediately inside one text, and a terminal key hint that a web page shows instead of the action's
 * words (`r) entfernen`). A lone single-letter list enumerator (`a)`, `b)`, `c)`) stays silent only
 * at the start of a text (allowing leading whitespace) when it is not followed immediately by
 * another key hint (`a) b) c)`), and plural suffixes such as `plan(s)` stay silent because `(` is
 * not a hint separator. The rule
 * also does not see CC-F-05's other shape: a title repeated as the body beneath it is two elements,
 * and each of them reads clean on its own, which a per-text rule cannot report.
 *
 * Host-shaped / coordinate dotted tokens inside a structural URL or coordinate context (`://`,
 * `@`, `/path`, `groupId:artifactId`, or `host:port`) are excluded from `state-id` structurally with
 * no allowlist, while 2-segment and 3+-segment dotted catalogue keys (`common.action.save`,
 * `state.plan.running`) continue to fail. Editable workflow source buffers marked with
 * `data-code-editor` (`ProcessDesigner`'s DSL `<textarea>`) are skipped as code, while ordinary form
 * textareas are scanned. Contiguous inline phrasing runs are joined across sibling tags and between
 * a text node and an inline element without crossing skipped subtrees (`[data-model-text]`, `code`,
 * chips/badges, unrendered nodes) or block boundaries so tokens split across inline elements
 * (`<span>waiting</span><span>_for_you</span>`, `Pick <span>a) first</span>`) are caught without
 * gluing unrelated spans.
 *
 * Audited gaps from PLAN-01 review:
 * - `ThemeChoice.svelte` / CC-F-05: verified resolved; `ThemeChoice` uses `RadioGroup` with
 *   catalogue labels (`web.frame.theme.*`) and emits no untranslated theme-toggle glyphs.
 *
 * Evidence for the review `doc/claude_review/cross-cutting/proposals.adoc#CC-P-09`.
 */

/**
 * The pattern rules, with the source and the flags as text: the page function is serialized into
 * the browser, where a `RegExp` value from this module would not arrive, so the table travels as
 * plain data and the page builds each expression from it. This is the one registration of these
 * rules; the exported vocabulary below is derived from it, so a rule added here cannot be missing
 * from a report.
 */
const FIXED_RULES = Object.freeze([
  { rule: 'raw-enum', source: '\\b[a-z]+_[a-z_]+\\b', flags: 'g', skipInChip: true },
  { rule: 'state-id', source: '\\b[a-z]+\\.[a-z][a-z-]+\\b', flags: 'g', skipInChip: true },
  { rule: 'placeholder', source: '\\{[a-z_]+\\}', flags: 'g', skipInChip: false },
  { rule: 'iso-time', source: '\\d{4}-\\d{2}-\\d{2}T\\d{2}:', flags: 'g', skipInChip: false },
  { rule: 'emoji', source: '\\p{Extended_Pictographic}', flags: 'gu', skipInChip: false },
  {
    // A repeated word, a repeated phrase (two to eight words, with the punctuation a sentence
    // carries), or a terminal key hint: a single letter before `)` (exempting only a lone `a)`/`b)`/`c)`
    // list enumerator at start of text after optional whitespace when not followed by another key
    // hint, and excluding `(` so plural forms like `plan(s)` never trigger).
    // Every shape needs a letter/number boundary on both ends, so `the plan` inside `the planner`
    // is no repeat; the comparison ignores case, so `The the plan` is one.
    rule: 'repeated-text',
    source:
      "(?<![\\p{L}\\p{N}])(?<word>[\\p{L}]{2,})\\s+\\k<word>(?![\\p{L}\\p{N}])|(?<![\\p{L}\\p{N}])(?<phrase>[\\p{L}\\p{N}][\\p{L}\\p{N}]*(?:[ .,;:'’!?-]+[\\p{L}\\p{N}][\\p{L}\\p{N}]*){1,7})[.!?]?\\s+\\k<phrase>(?![\\p{L}\\p{N}])|(?<hint>(?<=^\\s*)(?:[d-zD-Z]|[a-cA-C](?=\\)\\s+[a-zA-Z]\\)(?:\\s|$)))|(?<=\\S\\s+|[·|])[a-cA-C]|(?<=[\\s·|])[d-zD-Z])\\)(?=\\s|$)",
    flags: 'giu',
    skipInChip: false,
  },
]);

/**
 * Rule names, the vocabulary a report uses: the pattern rules in their registration order and,
 * last, `foreign-word`, which has no entry in the table because its pattern is built per locale
 * from the words themselves.
 */
export const TEXT_GUARD_RULES = Object.freeze([
  ...FIXED_RULES.map((rule) => rule.rule),
  'foreign-word',
]);

/**
 * The interface words of the other language, per locale.
 *
 * `de` lists what must not appear in a German interface, `en` the German counterparts. They are
 * state labels and relative time words: the terms the review saw untranslated on one screen.
 */
const FOREIGN_INTERFACE_WORDS = Object.freeze({
  de: Object.freeze(['running', 'done', 'failed', 'paused', 'busy', 'idle', 'ago']),
  en: Object.freeze([
    'läuft',
    'fertig',
    'fehlgeschlagen',
    'pausiert',
    'beschäftigt',
    'untätig',
    'vor',
  ]),
});

/**
 * The word the guard records for an ISO timestamp.
 *
 * The timestamps a runtime reports are generated per run, so a report compares the rule
 * that fired, not the instant that happened to be rendered.
 */
const ISO_TIME_PLACEHOLDER = '<iso-time>';

/** How often the guard re-reads a page that is still filling, and how long it waits between reads. */
const SETTLE_ATTEMPTS = 20;
const SETTLE_INTERVAL_MS = 150;

/** How many quiet windows in a row a page has to show before its text is taken. */
const SETTLE_QUIET_WINDOWS = 3;

/**
 * Reads every accepted text node of the page in the browser and collects the violations.
 *
 * Runs inside the page, so it selects nothing from this module: the rule table and the interface
 * words arrive as options, and every expression is built here from its source and flags.
 *
 * @param {{ foreignWords: Array<string>, isoPlaceholder: string,
 *   rules: Array<{ rule: string, source: string, flags: string, skipInChip: boolean }> }} options
 * @returns {Array<{ rule: string, word: string, context: string }>} the violations, sorted by
 *   rule and then word, so a report entry has one stable position
 */
function collectInPage({ foreignWords, isoPlaceholder, rules }) {
  const SKIPPED_SUBTREES = '[data-model-text], script, style, noscript, template, svg, head';
  const CODE_TAGS = new Set(['code', 'pre', 'kbd', 'samp']);
  const CHIP_CLASS = /^(badge|chip|tag)(-|--|$)/;
  const INLINE_DISPLAY_VALUES = new Set([
    'inline',
    'inline-block',
    'inline-flex',
    'inline-grid',
    'inline-table',
    'contents',
  ]);
  const INLINE_JOIN_TAGS = new Set([
    'a',
    'abbr',
    'b',
    'bdi',
    'bdo',
    'cite',
    'data',
    'del',
    'dfn',
    'em',
    'i',
    'ins',
    'mark',
    'q',
    's',
    'small',
    'span',
    'strong',
    'sub',
    'sup',
    'time',
    'u',
    'var',
  ]);
  function isHostOrCoordinateToken(text, match) {
    const start = match.index ?? 0;
    const end = start + match[0].length;
    let tokenStart = start;
    while (tokenStart > 0 && !/\s/.test(text[tokenStart - 1])) {
      tokenStart -= 1;
    }
    let tokenEnd = end;
    while (tokenEnd < text.length && !/\s/.test(text[tokenEnd])) {
      tokenEnd += 1;
    }
    const beforeMatch = text.slice(tokenStart, start);
    const afterMatch = text.slice(end, tokenEnd);
    return (
      beforeMatch.includes('://') ||
      beforeMatch.includes('@') ||
      afterMatch.startsWith('/') ||
      /^:[a-z0-9_-]/i.test(afterMatch)
    );
  }
  const violations = [];
  const seen = new Set();

  function report(rule, word, context) {
    const key = `${rule}\u0000${word}`;
    if (seen.has(key)) {
      return;
    }
    seen.add(key);
    violations.push({ rule, word, context });
  }

  function describe(element) {
    const tag = element.tagName.toLowerCase();
    const firstClass = (element.getAttribute('class') ?? '').split(/\s+/).find(Boolean);
    return firstClass ? `${tag}.${firstClass}` : tag;
  }

  function isRendered(element) {
    if (typeof element.checkVisibility === 'function') {
      return element.checkVisibility({
        visibilityProperty: true,
        contentVisibilityAuto: true,
        opacityProperty: true,
      });
    }
    return element.offsetParent !== null;
  }

  /** @param {Element} element @returns {boolean} whether a chip, code block, or DSL token wraps it */
  function isChipOrCode(element) {
    for (let node = element; node !== null; node = node.parentElement) {
      if (node === document.body) {
        return false;
      }
      if (node.hasAttribute('data-dsl-token') || CODE_TAGS.has(node.tagName.toLowerCase())) {
        return true;
      }
      for (const name of node.classList ?? []) {
        if (CHIP_CLASS.test(name)) {
          return true;
        }
      }
    }
    return false;
  }

  function scan(text, { context, inChip }) {
    for (const rule of rules) {
      if (inChip && rule.skipInChip) {
        continue;
      }
      // A phrase the browser wrapped over two lines is still one phrase: the repeat rule reads the
      // text with its whitespace runs collapsed, so markup's line breaks are no silence.
      const probe = rule.rule === 'repeated-text' ? text.replace(/\s+/g, ' ') : text;
      for (const match of probe.matchAll(new RegExp(rule.source, rule.flags))) {
        if (rule.rule === 'state-id' && isHostOrCoordinateToken(probe, match)) {
          continue;
        }
        const word = rule.rule === 'iso-time' ? isoPlaceholder : match[0];
        report(rule.rule, word, context);
      }
    }
    for (const word of foreignWords) {
      const pattern = new RegExp(
        `(?<!\\p{L})${word.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}(?!\\p{L})`,
        'giu',
      );
      if (pattern.test(text)) {
        report('foreign-word', word, context);
      }
    }
  }

  scan(document.title ?? '', { context: 'title', inChip: false });

  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let node = walker.nextNode(); node !== null; node = walker.nextNode()) {
    const text = node.nodeValue ?? '';
    if (!text.trim()) {
      continue;
    }
    const element = node.parentElement;
    if (
      !element ||
      element.closest(SKIPPED_SUBTREES) ||
      element.closest('[data-code-editor]') ||
      !isRendered(element)
    ) {
      continue;
    }
    scan(text, { context: describe(element), inChip: isChipOrCode(element) });
  }

  // Catch tokens split across contiguous sibling inline elements (e.g.
  // `<span>waiting</span><span>_for_you</span>`) or between text and an inline element (e.g.
  // `Pick <span>a) first</span>`) while breaking cleanly on blocks, `[data-model-text]`, code,
  // chips/badges, DSL tokens, and unrendered nodes.
  function scanContainerInlineRuns(container) {
    let buf = '';
    let inlineParts = 0;
    const flush = () => {
      if (inlineParts >= 1 && buf.trim()) {
        scan(buf, { context: describe(container), inChip: false });
      }
      buf = '';
      inlineParts = 0;
    };
    const visit = (nodes) => {
      for (const node of nodes) {
        if (node.nodeType === Node.TEXT_NODE) {
          buf += node.nodeValue ?? '';
          continue;
        }
        if (node.nodeType !== Node.ELEMENT_NODE) {
          continue;
        }
        const el = /** @type {Element} */ (node);
        const tag = el.tagName.toLowerCase();
        if (
          !isRendered(el) ||
          el.matches(SKIPPED_SUBTREES) ||
          el.hasAttribute('data-code-editor') ||
          isChipOrCode(el) ||
          tag === 'br' ||
          !INLINE_JOIN_TAGS.has(tag) ||
          !INLINE_DISPLAY_VALUES.has(getComputedStyle(el).display)
        ) {
          flush();
          continue;
        }
        inlineParts += 1;
        visit(el.childNodes);
      }
    };
    visit(container.childNodes);
    flush();
  }

  for (const container of document.body.querySelectorAll('*')) {
    if (
      !isRendered(container) ||
      container.closest(SKIPPED_SUBTREES) ||
      container.closest('[data-code-editor]') ||
      isChipOrCode(container)
    ) {
      continue;
    }
    scanContainerInlineRuns(container);
  }

  for (const element of document.querySelectorAll('[aria-label], [title]')) {
    if (!isRendered(element) || element.closest(SKIPPED_SUBTREES)) {
      continue;
    }
    const context = describe(element);
    const inChip = isChipOrCode(element);
    for (const attr of ['aria-label', 'title']) {
      const value = element.getAttribute(attr);
      if (value) {
        scan(value, { context: `${context}[${attr}]`, inChip });
      }
    }
  }

  // A rendered control shows its placeholder and, for the controls that display it, its value as
  // text. A radio's value is an internal key the operator never sees, so a select contributes the
  // selected option's label, never the option value.
  const VALUE_DISPLAYING_TYPES = new Set([
    'date',
    'datetime-local',
    'email',
    'month',
    'number',
    'password',
    'search',
    'tel',
    'text',
    'time',
    'url',
    'week',
  ]);
  function displayedValue(control) {
    const tag = control.tagName.toLowerCase();
    if (tag === 'select') {
      return control.selectedOptions?.[0]?.textContent ?? null;
    }
    if (tag === 'textarea') {
      return control.value;
    }
    const type = (control.getAttribute('type') ?? 'text').toLowerCase();
    return VALUE_DISPLAYING_TYPES.has(type) ? control.value : null;
  }
  for (const control of document.querySelectorAll('input, textarea, select')) {
    if (!isRendered(control) || control.closest(SKIPPED_SUBTREES)) {
      continue;
    }
    const context = describe(control);
    const inChip = isChipOrCode(control);
    const texts = [control.getAttribute('placeholder')];
    if (!control.hasAttribute('data-code-editor')) {
      texts.push(displayedValue(control));
    }
    for (const text of texts) {
      if (text) {
        scan(String(text), { context, inChip });
      }
    }
  }

  return violations.sort((left, right) => {
    if (left.rule !== right.rule) {
      return left.rule < right.rule ? -1 : 1;
    }
    if (left.word === right.word) {
      return 0;
    }
    return left.word < right.word ? -1 : 1;
  });
}

/**
 * Collects the text-guard violations of the page that is open.
 *
 * A view fills asynchronously, so the page is read until the document has stopped changing: a
 * mutation observer counts DOM changes, and the violations are taken once three consecutive
 * windows are quiet and the lists agree. A page that never quiets down is an error, not a
 * silent partial read.
 *
 * @param {import('@playwright/test').Page} page the page to read
 * @param {{ locale: 'de' | 'en' }} options the interface locale the page is shown in; words of
 *   the other language are reported in it
 * @returns {Promise<Array<{ rule: string, word: string, context: string }>>} the violations
 * @throws {TypeError} when the locale is neither `de` nor `en`
 * @throws {Error} when the page did not settle within the read budget
 */
export async function collectTextGuardViolations(page, options) {
  const { locale } = options;
  const foreignWords = FOREIGN_INTERFACE_WORDS[locale];
  if (!foreignWords) {
    throw new TypeError(`The text guard covers the locales de and en, not ${String(locale)}.`);
  }
  const read = () =>
    page.evaluate(collectInPage, {
      foreignWords,
      isoPlaceholder: ISO_TIME_PLACEHOLDER,
      rules: FIXED_RULES,
    });
  const countChanges = () =>
    page.evaluate(() => {
      const observer = window.__textGuardObserver;
      const seen = window.__textGuardChanges;
      window.__textGuardChanges = 0;
      return { seen, observing: Boolean(observer) };
    });
  const startObserving = () =>
    page.evaluate(() => {
      window.__textGuardObserver?.disconnect();
      window.__textGuardChanges = 0;
      window.__textGuardLastChange = performance.now();
      window.__textGuardObserver = new MutationObserver((records) => {
        window.__textGuardChanges += records.length;
        window.__textGuardLastChange = performance.now();
      });
      window.__textGuardObserver.observe(document.body, {
        subtree: true,
        childList: true,
        characterData: true,
      });
    });

  /**
   * Waits until the document has been mutation-free for one settle interval.
   *
   * A quiet window is the condition the read samples; waiting for it rather than for a fixed
   * duration keeps the loop from reading a page that is mid-update. A page that keeps changing
   * never reaches the window: the wait is bounded, so the loop still ends in its own error
   * instead of hanging on the frame clock.
   *
   * @returns {Promise<boolean>} whether the document reached a quiet window
   */
  const awaitQuietWindow = () =>
    page
      .waitForFunction(
        ({ interval }) => {
          if (!window.__textGuardObserver) {
            // A navigation replaced the document and with it the observer; the caller re-attaches it.
            return true;
          }
          // performance.now() is monotonic: a system clock step cannot shorten or lengthen the window.
          return (
            performance.now() - (window.__textGuardLastChange ?? performance.now()) >= interval
          );
        },
        { interval: SETTLE_INTERVAL_MS },
        // A timer, not animation frames: a hidden window stops producing frames.
        { polling: SETTLE_INTERVAL_MS / 10, timeout: SETTLE_INTERVAL_MS * 5 },
      )
      .then(() => true)
      .catch(() => false);

  await startObserving();
  let previous = await read();
  let quietWindows = 0;
  for (let attempt = 0; attempt < SETTLE_ATTEMPTS; attempt += 1) {
    const reachedQuietWindow = await awaitQuietWindow();
    const { seen, observing } = await countChanges();
    const current = await read();
    const unchanged = JSON.stringify(current) === JSON.stringify(previous);
    previous = current;
    if (!observing) {
      // A navigation replaced the document and with it the observer; watch the new one.
      await startObserving();
      quietWindows = 0;
      continue;
    }
    if (seen > 0 || !unchanged || !reachedQuietWindow) {
      quietWindows = 0;
      continue;
    }
    quietWindows += 1;
    if (quietWindows >= SETTLE_QUIET_WINDOWS) {
      await page.evaluate(() => window.__textGuardObserver?.disconnect());
      return current;
    }
  }
  await page.evaluate(() => window.__textGuardObserver?.disconnect());
  throw new Error(
    `The page did not settle in ${SETTLE_ATTEMPTS} reads of ${SETTLE_INTERVAL_MS} ms; its text is still changing.`,
  );
}

/**
 * Renders a violation for a report line.
 *
 * @param {{ rule: string, word?: string, context?: string }} violation the violation to render
 * @returns {string} `rule: word` with the location when the violation carries one
 */
export function formatViolation(violation) {
  const location = violation.context ? ` (${violation.context})` : '';
  return `${violation.rule}: ${violation.word}${location}`;
}
