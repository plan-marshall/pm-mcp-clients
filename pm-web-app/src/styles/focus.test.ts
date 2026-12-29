import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { styleRulesOf } from '../test/templateStyle';

/**
 * Where the focus shows (`README.adoc`, Layout): every control carries the focus ring, and a
 * heading the app moves the focus to itself carries none. Such a heading is the place the reading
 * goes on from after something was opened (`navigation.adoc#keys`), never something to act on.
 */
describe('the focus ring of the base sheet', () => {
  const rules = styleRulesOf(
    fs.readFileSync(path.resolve(__dirname, 'base.css'), 'utf-8'),
  );

  /**
   * @param part one selector of a rule's list
   * @returns the declarations of the rule that names it
   */
  function bodyOf(part: string): string {
    const rule = rules.find(
      (candidate) =>
        candidate.selector.trim() === part ||
        candidate.selector.split(',').some((selector) => selector.trim() === part),
    );
    return rule?.body ?? '';
  }

  it('draws no ring on a heading the app focuses itself', () => {
    const heading = bodyOf(":is(h1, h2, h3, h4, h5, h6)[tabindex='-1']:focus-visible");

    // Transparent, never removed: it replaces the browser's own ring, and a system that forces its
    // colours still draws it.
    expect(heading).toContain('outline: 2px solid transparent');
    expect(heading).not.toContain('outline: none');
    expect(heading).toContain('box-shadow: none');
  });

  it.each(['button', 'input', 'select', 'textarea', 'a'])(
    'keeps the visible ring on a focused %s',
    (control) => {
      const body = bodyOf(`${control}:focus-visible`);

      expect(body).toContain('box-shadow: var(--focus-ring)');
      // The transparent outline is what a system that forces its colours draws.
      expect(body).toContain('outline: 2px solid transparent');
    },
  );
});

/**
 * The same rule for every component: a heading is focused by the app, never by the reader, so no
 * component draws a ring of its own on one. Such a rule is scoped and so outweighs the base sheet's.
 */
describe('the focus ring of a heading in a component', () => {
  const SRC = path.resolve(__dirname, '..');

  /**
   * @param dir a directory below `src`
   * @returns every component file in it and below
   */
  function componentsIn(dir: string): string[] {
    return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
      const file = path.join(dir, entry.name);
      if (entry.isDirectory()) return componentsIn(file);
      return entry.name.endsWith('.svelte') ? [file] : [];
    });
  }

  /**
   * @param markup a component's source
   * @returns the classes its headings carry: an `h1`–`h6`, or an element drawn as one
   */
  function headingClassesOf(markup: string): string[] {
    const classes: string[] = [];
    for (const tag of markup.matchAll(/<(?:h[1-6]\b|svelte:element\s+this=\{`h\$)/g)) {
      // The class stands among the tag's first attributes; an attribute's own `>` ends no tag here.
      const head = markup.slice(tag.index, tag.index + 400);
      const named = /\bclass="([^"]*)"/.exec(head.split(/>\s*\n|>(?=[^=]*<)/)[0] ?? head);
      classes.push(...(named?.[1] ?? '').split(/\s+/).filter((name) => /^[\w-]+$/.test(name)));
    }
    return classes;
  }

  /**
   * @param selector one selector of a rule
   * @param classes the classes of the component's headings
   * @returns whether the selector names a focused heading
   */
  function namesFocusedHeading(selector: string, classes: string[]): boolean {
    const subject =
      selector
        .trim()
        .split(/[\s>+~]+/)
        .at(-1) ?? '';
    if (!subject.includes(':focus')) return false;
    const compound = subject.slice(0, subject.indexOf(':focus'));
    return (
      /^h[1-6](?![\w-])/.test(compound) ||
      classes.some((name) => compound.split('.').slice(1).includes(name))
    );
  }

  /**
   * @param body the declarations of a rule
   * @returns whether they draw a ring: a shadow, or an outline with a colour
   */
  function drawsRing(body: string): boolean {
    const shadow = /(?:^|;)\s*box-shadow\s*:([^;]*)/.exec(body)?.[1]?.trim() ?? '';
    const outline = /(?:^|;)\s*outline\s*:([^;]*)/.exec(body)?.[1]?.trim() ?? '';
    const draws = (value: string, quiet: RegExp): boolean => value !== '' && !quiet.test(value);
    return draws(shadow, /^none$/) || draws(outline, /transparent|^none$|^0$/);
  }

  /**
   * @param source a component's source
   * @param file the name the offender is reported with
   * @returns the rules of the component that ring a focused heading
   */
  function headingRingsOf(source: string, file: string): string[] {
    const style = /<style[^>]*>([\s\S]*?)<\/style>/.exec(source)?.[1] ?? '';
    const classes = headingClassesOf(source.replace(style, ''));
    return styleRulesOf(style)
      .filter(
        (rule) =>
          rule.selector.split(',').some((part) => namesFocusedHeading(part, classes)) &&
          drawsRing(rule.body),
      )
      .map((rule) => `${file}: ${rule.selector.trim()}`);
  }

  it('finds a ring a component draws on its heading, by class and by element', () => {
    const component = [
      '<h1',
      '  class="page-title"',
      '  tabindex="-1">Title</h1>',
      '<h2>Part</h2>',
      '<button class="act">Act</button>',
      '<style>',
      '  .page-title:focus-visible { outline: 2px solid transparent; box-shadow: var(--focus-ring); }',
      '  section h2:focus { outline: 2px solid var(--color-accent); }',
      '  .page-title:focus { outline: 2px solid transparent; }',
      '  .act:focus-visible { box-shadow: var(--focus-ring); }',
      '</style>',
    ].join('\n');

    expect(headingRingsOf(component, 'Probe.svelte')).toEqual([
      'Probe.svelte: .page-title:focus-visible',
      'Probe.svelte: section h2:focus',
    ]);
  });

  it('is drawn by no component', () => {
    const rings = componentsIn(SRC).flatMap((file) =>
      headingRingsOf(fs.readFileSync(file, 'utf-8'), path.relative(SRC, file)),
    );

    expect(rings).toEqual([]);
  });
});
