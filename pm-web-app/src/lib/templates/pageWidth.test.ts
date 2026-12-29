import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { pageWidthOffenders } from '../../test/templateStyle';

/**
 * A view that sits on a page template sets no page width of its own (UX-P-03): the template owns
 * the width and the split, so a second cap on the view would narrow the page twice.
 *
 * The list grows as the plans that move a view add it — PLAN-51, PLAN-53, PLAN-55 and PLAN-58 move
 * the decision, start, plan and epic views onto their templates, PLAN-54 moves the reports view onto
 * `TriagePage`, and each one appends its view and the selector of its page root here. The control
 * fixture proves the guard still reports a view that carries a width, and a renamed selector is
 * reported instead of passing vacuously.
 */

const VIEWS_DIR = path.resolve(__dirname, '../views');
const CONTROL_DIR = path.resolve(__dirname, '../../test/fixtures/templateViews');

/** The views that sit on a page template, with the selector of their page root. */
const VIEWS_ON_TEMPLATES: ReadonlyArray<{ file: string; root: string }> = [
  { file: 'SystemView.svelte', root: '.system-container' },
  { file: 'ReportsView.svelte', root: '.reports-view' },
  { file: 'StartView.svelte', root: '.start-view' },
  { file: 'OnboardingView.svelte', root: '.onboarding' },
  // PLAN-58 moves the epic onto the object page (`epic-view.adoc#tabs`).
  { file: 'EpicView.svelte', root: '.epic-view' },
  // PLAN-3 moves the page of Decompose again onto the wizard page, whose side column holds the
  // chat about the draft (`chat.adoc#placement`).
  { file: 'EpicDecompositionView.svelte', root: '.decomposition' },
  // The start page is the lens's list column on the column engine (needs-and-find.adoc#route).
  { file: 'InboxView.svelte', root: '.inbox-view' },
  // PLAN-51 moves the decisions lens onto the triage page (`decisions.adoc#order`).
  { file: 'DecisionView.svelte', root: '.decisions-view' },
  // PLAN-55 moves the plan onto the object page (`plan-view-interaction.adoc#layout`).
  { file: 'PlanView.svelte', root: '.plan-view' },
  // PLAN-249 moves the settings and the cleanup pages onto the dashboard template and the projects
  // lens onto the column engine (`view-density-and-filtering.adoc#templates`).
  { file: 'SettingsView.svelte', root: '.settings-view' },
  { file: 'CleanupView.svelte', root: '.cleanup-container' },
  { file: 'ProjectExplorerView.svelte', root: '.project-explorer' },
  // PLAN-UI3-6 moves Running work onto the column engine (`navigation.adoc#window`, WR2-001).
  { file: 'OverviewView.svelte', root: '.overview-container' },
];

/** The templates a view can sit on: every `*Page.svelte` component in this directory. */
const TEMPLATES = fs
  .readdirSync(__dirname)
  .filter((name) => name.endsWith('Page.svelte'))
  .map((name) => name.slice(0, -'.svelte'.length));

/**
 * @param file a view file's path
 * @returns the view's source text
 */
function sourceOf(file: string): string {
  return fs.readFileSync(file, 'utf-8');
}

/**
 * @param source a view's source text
 * @returns whether it imports a page template, directly or through a barrel under `templates/`
 */
function importsTemplate(source: string): boolean {
  return (
    TEMPLATES.some((template) => source.includes(`templates/${template}.svelte`)) ||
    /from\s+'[^']*\/templates'/.test(source)
  );
}

describe('the page width belongs to the template', () => {
  it('names at least one view that sits on a template', () => {
    expect(VIEWS_ON_TEMPLATES.length).toBeGreaterThan(0);
  });

  it('renders every listed view inside a page template', () => {
    const offenders = VIEWS_ON_TEMPLATES.filter((view) => {
      const markup = sourceOf(path.join(VIEWS_DIR, view.file)).replace(/<!--[\s\S]*?-->/g, '');
      return !TEMPLATES.some((template) => markup.includes(`<${template}`));
    }).map((view) => view.file);

    expect(offenders).toEqual([]);
  });

  it('lists every view that imports a page template', () => {
    const listed = new Set(VIEWS_ON_TEMPLATES.map((view) => view.file));
    const unlisted = fs
      .readdirSync(VIEWS_DIR)
      .filter((file) => file.endsWith('.svelte'))
      .filter((file) => importsTemplate(sourceOf(path.join(VIEWS_DIR, file))))
      .filter((file) => !listed.has(file));

    expect(unlisted).toEqual([]);
  });

  it('sets no max-width on the page root of a view that sits on a template', () => {
    expect(pageWidthOffenders(VIEWS_DIR, VIEWS_ON_TEMPLATES)).toEqual([]);
  });

  it('reports a view that carries its own page width (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'WidthView.svelte', root: '.control-page' },
    ]);

    expect(offenders).toHaveLength(1);
    expect(offenders[0]).toContain('max-width: 1200px');
  });

  it('reports a view that caps its root with max-inline-size (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'InlineWidthView.svelte', root: '.control-inline-page' },
    ]);

    expect(offenders).toHaveLength(1);
    expect(offenders[0]).toContain('max-inline-size: 1200px');
  });

  it('reports a view that caps its root with an inline style (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'InlineStyleView.svelte', root: '.control-inline-style' },
    ]);

    expect(offenders).toHaveLength(1);
    expect(offenders[0]).toContain('max-width: 1200px');
  });

  it('ignores an inline cap on a child element (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'InlineChildView.svelte', root: '.control-child-root' },
    ]);

    expect(offenders).toEqual([]);
  });

  it('ignores a comment and a custom property that name a width (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'CommentOnlyView.svelte', root: '.control-comment-root' },
    ]);

    expect(offenders).toEqual([]);
  });

  it('reports a page root whose class no element carries (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'GhostRootView.svelte', root: '.control-ghost-root' },
    ]);

    expect(offenders).toEqual([
      'GhostRootView.svelte (.control-ghost-root): no element carries the page-root class',
    ]);
  });

  it('reports a cap that only a media query adds (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'MediaCappedView.svelte', root: '.control-media-root' },
    ]);

    expect(offenders).toHaveLength(1);
    expect(offenders[0]).toContain('max-width: 900px');
  });

  it('reports a cap written as a style directive (control)', () => {
    const offenders = pageWidthOffenders(CONTROL_DIR, [
      { file: 'DirectiveView.svelte', root: '.control-directive-root' },
    ]);

    expect(offenders).toHaveLength(1);
    expect(offenders[0]).toContain('max-width: directive');
  });

  it('reports a page root whose selector matches no rule instead of passing vacuously', () => {
    const offenders = pageWidthOffenders(VIEWS_DIR, [
      { file: 'SystemView.svelte', root: '.a-selector-no-view-carries' },
    ]);

    expect(offenders).toEqual([
      'SystemView.svelte (.a-selector-no-view-carries): no rule found for the page root',
    ]);
  });
});

describe('the settings reading measure stays off the table', () => {
  const SETTINGS = path.resolve(__dirname, '../views/SettingsView.svelte');

  /**
   * @returns the settings view's style block
   */
  function settingsCss(): string {
    const source = fs.readFileSync(SETTINGS, 'utf-8');
    return /<style>([\s\S]*?)<\/style>/.exec(source)?.[1] ?? '';
  }

  it('sets no max-width on a .settings-section root and none on a rule that holds a table', () => {
    const css = settingsCss().replace(/\/\*[\s\S]*?\*\//g, '');
    const sectionRule = /\.settings-section\s*\{([^}]*)\}/.exec(css)?.[1] ?? '';
    expect(sectionRule).not.toMatch(/max-width\s*:/);
    // A rule that selects a table is no reading column: the paired-devices table keeps the width.
    const rules = [...css.matchAll(/(?:^|\})\s*([^{}]+)\{([^{}]*)\}/g)];
    const tableRulesWithCap = rules
      .filter((match) => /\btable\b/.test(match[1]))
      .filter((match) => /max-width\s*:/.test(match[2]))
      .map((match) => match[1].trim());
    expect(tableRulesWithCap).toEqual([]);
  });

  it('keeps the reading measure on the form fields', () => {
    const css = settingsCss();
    expect(css).toMatch(/\.settings-section\s+:global\(\.field\)[^{]*\{[^}]*max-width:\s*480px/);
  });
});

describe('the Changes list’s width in the wide plan column', () => {
  const CHANGES = path.resolve(__dirname, '../components/PlanChanges.svelte');

  /**
   * @returns the declarations of the wide two-column rule
   */
  function wideRule(): string {
    const source = fs.readFileSync(CHANGES, 'utf-8');
    return /\.plan-changes__body--wide\s*\{([^}]*)\}/.exec(source)?.[1] ?? '';
  }

  it('bounds the list at 280–360 px and gives the hunks the rest', () => {
    const rule = wideRule();
    expect(rule).not.toBe('');
    const columns = /grid-template-columns:\s*([^;]+);/.exec(rule)?.[1]?.trim() ?? '';
    // The list's own track is the design's 280–360 px band, its preferred width the designed 30 %;
    // the hunks take every remaining pixel.
    expect(columns).toMatch(
      /clamp\(\s*280px\s*,\s*30%\s*,\s*360px\s*\)\s+minmax\(\s*0\s*,\s*1fr\s*\)/,
    );
  });
});
