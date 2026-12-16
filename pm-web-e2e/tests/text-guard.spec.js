import { test, expect } from '@playwright/test';
import { collectTextGuardViolations, TEXT_GUARD_RULES } from './helpers/textGuard.js';

/**
 * One violation per rule of CC-P-09 on a synthetic page: a raw enum, a state id, a
 * placeholder, an ISO time, an emoji, an English word inside the German interface and the three
 * shapes of CC-F-05 a single text can show — a repeated word and a repeated sentence — plus one
 * dangling terminal key hint.
 */
const ONE_VIOLATION_PER_RULE = `<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <p>waiting_for_you</p>
    <p>landing.pull-request</p>
    <p>Einen Plan in {project} starten</p>
    <p>2026-10-16T11:25:00Z</p>
    <p>🧹</p>
    <p>running</p>
    <p>ended ended 12 Sep</p>
    <p>Du kannst jederzeit aufhören. Du kannst jederzeit aufhören.</p>
    <p>r) entfernen</p>
  </body>
</html>`;

/**
 * Strings that look close to a repeat but are not one: a list marker, a heading followed by a
 * different body, a count of one, and two words that begin the same way (`the plan` and `the
 * planner`) — none of them is a defect.
 */
const LEGITIMATE_NON_REPEATS = `<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <p>a) first</p>
    <h2>Laufende Arbeit</h2>
    <p>Ein anderer Text darunter</p>
    <p>1 of 1</p>
    <p>Review the plan the planner created.</p>
  </body>
</html>`;

/**
 * The same violations, in the places the guard must skip and in one container it must still
 * read: model-written content, a chip, a code block and unrendered text stay silent, while a
 * `.stage` wrapper is no chip and is read.
 */
const SKIPPED_AND_READ = `<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <p>running</p>
    <p data-model-text>paused</p>
    <span class="badge">for_you</span>
    <code>plan_not_found</code>
    <div class="stage">waiting_for_you</div>
    <p hidden>failed</p>
  </body>
</html>`;

test.describe('Text guard rules', () => {
  test('reports a violation of every rule, named by rule', async ({ page }) => {
    await page.setContent(ONE_VIOLATION_PER_RULE);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect([...new Set(violations.map((violation) => violation.rule))].sort()).toEqual(
      [...TEXT_GUARD_RULES].sort(),
    );
    expect(violations.map((violation) => violation.word)).toEqual(
      expect.arrayContaining([
        'waiting_for_you',
        'landing.pull-request',
        '{project}',
        '<iso-time>',
        '🧹',
        'running',
        'ended ended',
        'r)',
      ]),
    );
  });

  test('reports each of the three shapes of a repeated or dangling text', async ({ page }) => {
    await page.setContent(ONE_VIOLATION_PER_RULE);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });
    const words = violations
      .filter((violation) => violation.rule === 'repeated-text')
      .map((violation) => violation.word);

    // Soft assertions: one run names every shape the rule misses, not only the first.
    expect.soft(words).toContain('ended ended');
    expect.soft(words).toContain('r)');
    expect.soft(words).toContain('Du kannst jederzeit aufhören. Du kannst jederzeit aufhören');
  });

  test('reads a repeat that differs only in case, and one the markup wrapped over two lines', async ({
    page,
  }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <p>The the plan</p>
    <p>Please try again. Please
  try again.</p>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'en' });
    const words = violations
      .filter((violation) => violation.rule === 'repeated-text')
      .map((violation) => violation.word);

    expect(words).toContain('The the');
    expect(words).toContain('Please try again. Please try again');
  });

  test('reads a list marker, a heading with its body and a count of one as no repeat', async ({
    page,
  }) => {
    await page.setContent(LEGITIMATE_NON_REPEATS);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations).toEqual([]);
  });

  test('skips model-written content, chips, code and unrendered text', async ({ page }) => {
    await page.setContent(SKIPPED_AND_READ);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations).toEqual([
      expect.objectContaining({ rule: 'foreign-word', word: 'running' }),
      expect.objectContaining({ rule: 'raw-enum', word: 'waiting_for_you' }),
    ]);
  });

  test('reports the German interface words in the English locale', async ({ page }) => {
    await page.setContent(
      '<!doctype html><html lang="en"><head><title>Start</title></head><body><p>läuft</p><p>fertig</p><p>running</p></body></html>',
    );

    const violations = await collectTextGuardViolations(page, { locale: 'en' });

    expect(violations.filter((violation) => violation.rule === 'foreign-word')).toHaveLength(2);
    expect(violations.map((violation) => violation.word).sort()).toEqual(['fertig', 'läuft']);
  });

  test('reads a control placeholder and the value a control displays', async ({ page }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <input placeholder="done" value="busy" />
    <input type="radio" name="option" value="waiting_for_you" />
    <span>Übernehmen</span>
    <select>
      <option value="landing.pull-request" selected>Einen Pull Request übernehmen</option>
    </select>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations.map((violation) => violation.word).sort()).toEqual(['busy', 'done']);
  });

  test('excludes structural URL and coordinate tokens from state-id while flagging 2- and 3-segment keys', async ({
    page,
  }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <a href="https://github.com/org/repo">https://github.com/org/repo</a>
    <span>de.cuioss:cui-http</span>
    <span>git@git.internal:org/repo</span>
    <span>dev.components</span>
    <span>common.action.save</span>
    <span>reports.title.summary/help</span>
    <span>plan.held</span>
    <span>landing.open</span>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations).toEqual([
      expect.objectContaining({ rule: 'state-id', word: 'common.action' }),
      expect.objectContaining({ rule: 'state-id', word: 'dev.components' }),
      expect.objectContaining({ rule: 'state-id', word: 'landing.open' }),
      expect.objectContaining({ rule: 'state-id', word: 'plan.held' }),
      expect.objectContaining({ rule: 'state-id', word: 'reports.title' }),
    ]);
  });

  test('scans aria-label, title, contiguous inline runs, and respects chip, block, and model-text boundaries', async ({
    page,
  }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <button aria-label="button_label_enum">Aktion</button>
    <span title="title_attr_enum">Info</span>
    <button aria-label="Insert git.commit_and_push" data-dsl-token="true">Einfügen</button>
    <span data-dsl-token="true">landing.open</span>
    <input value="axis.landing.pr" data-dsl-token="true" />
    <div><p>Hinweis</p><span>split</span><span>_enum</span></div>
    <div><span class="badge">chip_enum</span><span>extra</span></div>
    <div><span>half</span><span data-model-text>model</span><span>_other</span></div>
    <div><span style="display:block">do</span><span style="display:block">ne</span></div>
    <textarea
      data-code-editor="true"
      placeholder="editor_placeholder_enum"
      aria-label="editor_aria_enum"
    >done -&gt; merged
state landing.open</textarea>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations.map((v) => `${v.rule}:${v.word}`).sort()).toEqual([
      'raw-enum:button_label_enum',
      'raw-enum:editor_aria_enum',
      'raw-enum:editor_placeholder_enum',
      'raw-enum:split_enum',
      'raw-enum:title_attr_enum',
    ]);
  });

  test('skips a chip subtree', async ({ page }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <span class="chip"><span>chip_enum</span></span>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations).toEqual([]);
  });

  test('skips a tag subtree', async ({ page }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <span class="tag"><span>tag_enum</span></span>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    expect(violations).toEqual([]);
  });

  test('passes plural suffixes like plan(s) done and indented list markers while failing a) b) c)', async ({
    page,
  }) => {
    await page.setContent(`<!doctype html>
<html lang="en">
  <head><title>Start</title></head>
  <body>
    <p>plan(s) done</p>
    <p>  a) first</p>
    <p><span>a) first</span></p>
  </body>
</html>`);

    const suffixViolations = await collectTextGuardViolations(page, { locale: 'en' });
    expect(suffixViolations).toEqual([]);

    await page.setContent(`<!doctype html>
<html lang="en">
  <head><title>Start</title></head>
  <body>
    <p>a) b) c)</p>
  </body>
</html>`);

    const hintViolations = await collectTextGuardViolations(page, { locale: 'en' });
    expect(hintViolations.some((v) => v.rule === 'repeated-text')).toBe(true);
  });

  test('reads a dangling key hint split across a text node and an inline element', async ({
    page,
  }) => {
    await page.setContent(`<!doctype html>
<html lang="en">
  <head><title>Start</title></head>
  <body>
    <p>Pick <span>a) first</span></p>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'en' });

    expect(violations.some((v) => v.rule === 'repeated-text')).toBe(true);
  });

  test('reads a class that merely contains the word tag', async ({ page }) => {
    await page.setContent(`<!doctype html>
<html lang="de">
  <head><title>Start</title></head>
  <body>
    <span class="entry-kind-tag"><span>entry_kind_tag_enum</span></span>
  </body>
</html>`);

    const violations = await collectTextGuardViolations(page, { locale: 'de' });

    // A class that merely contains the word (`entry-kind-tag`) is read, because there the raw
    // identifier is the defect; only a `badge`, `chip` or `tag` prefixed class silences its subtree.
    expect(violations.map((violation) => `${violation.rule}:${violation.word}`)).toEqual([
      'raw-enum:entry_kind_tag_enum',
    ]);
  });
});
