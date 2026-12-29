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

  /** A focused element: `:focus` or `:focus-visible`, never `:focus-within`. */
  const FOCUSED = /:focus(?:-visible)?(?![\w-])/;

  /**
   * @param selector one selector of a rule
   * @param classes the classes of the component's headings
   * @returns whether the selector names a focused heading
   */
  function namesFocusedHeading(selector: string, classes: string[]): boolean {
    // What `:global(…)` wraps is a selector like any other, and an attribute qualifier is no part
    // of a class name (its value may hold a space, which would split the selector).
    const plain = selector
      .replace(/:global\(([^()]*)\)/g, '$1')
      .replace(/\[[^\]]*\]/g, '')
      .trim();
    const subject = plain.split(/[\s>+~]+/).at(-1) ?? '';
    const focus = FOCUSED.exec(subject);
    if (!focus) return false;
    const compound = subject.slice(0, focus.index);
    const named = Array.from(compound.matchAll(/\.([\w-]+)/g), (match) => match[1]);
    return /^h[1-6](?![\w-])/.test(compound) || named.some((name) => classes.includes(name));
  }

  /**
   * @param body the declarations of a rule
   * @param property a property
   * @returns its value in the declarations, or an empty string
   */
  function valueOf(body: string, property: 'box-shadow' | `outline${string}`): string {
    const declared = body
      .split(';')
      .map((declaration) => declaration.split(':'))
      .find(([name]) => name?.trim() === property);
    return declared?.slice(1).join(':').trim() ?? '';
  }

  /**
   * @param body the declarations of a rule
   * @returns whether they draw a ring: a shadow, an outline with a colour, or a longhand of the
   *   outline that is not the quiet one
   */
  function drawsRing(body: string): boolean {
    const quiet: Array<[Parameters<typeof valueOf>[1], RegExp]> = [
      ['box-shadow', /^none$/],
      ['outline', /transparent|^none$|^0$/],
      ['outline-color', /^transparent$/],
      ['outline-style', /^none$/],
      ['outline-width', /^0(?:px)?$/],
    ];
    return quiet.some(([property, value]) => {
      const declared = valueOf(body, property);
      return declared !== '' && !value.test(declared);
    });
  }

  /** A rule with the selector it has once its nesting is written out. */
  interface FlatRule {
    selector: string;
    body: string;
  }

  /**
   * @param parent the selector of the rule a nested rule stands in, or an empty string
   * @param nested the nested rule's own selector
   * @returns the selector the nested rule has: `&` is the parent, and without one it is a descendant
   */
  function nestedSelector(parent: string, nested: string): string {
    if (parent === '' || nested.startsWith('@')) return nested.startsWith('@') ? parent : nested;
    return nested
      .split(',')
      .map((part) =>
        part.includes('&') ? part.trim().replaceAll('&', parent) : `${parent} ${part.trim()}`,
      )
      .join(', ');
  }

  /**
   * Reads the rules of a stylesheet with their nesting written out. A rule inside an at-rule keeps
   * the selector it has outside of it.
   *
   * @param style the stylesheet text
   * @returns every rule, with its own declarations and none of the rules nested in it
   */
  function flatRulesOf(style: string): FlatRule[] {
    const rules: FlatRule[] = [];
    const open: FlatRule[] = [];
    let text = '';
    for (const char of style.replace(/\/\*[\s\S]*?\*\//g, '')) {
      const current = open.at(-1);
      if (char === '{') {
        const rule = { selector: nestedSelector(current?.selector ?? '', text.trim()), body: '' };
        open.push(rule);
        if (!text.trim().startsWith('@')) rules.push(rule);
        text = '';
      } else if (char === '}' || char === ';') {
        if (current) current.body += `${text};`;
        if (char === '}') open.pop();
        text = '';
      } else {
        text += char;
      }
    }
    return rules;
  }

  /**
   * @param source a component's source
   * @param file the name the offender is reported with
   * @returns the rules of the component that ring a focused heading
   */
  function headingRingsOf(source: string, file: string): string[] {
    const style = /<style[^>]*>([\s\S]*?)<\/style>/.exec(source)?.[1] ?? '';
    const classes = headingClassesOf(source.replace(style, ''));
    return flatRulesOf(style)
      .filter(
        (rule) =>
          splitSelectors(rule.selector).some((part) => namesFocusedHeading(part, classes)) &&
          drawsRing(rule.body),
      )
      .map((rule) => `${file}: ${rule.selector.trim()}`);
  }

  /**
   * @param list a selector list
   * @returns its selectors; a comma inside brackets or parentheses divides nothing
   */
  function splitSelectors(list: string): string[] {
    return list.split(/,(?![^([]*[)\]])/);
  }

  it('finds a ring a component draws on its heading, by class and by element', () => {
    const component = [
      '<h1',
      '  class="page-title"',
      '  tabindex="-1">Title</h1>',
      '<h2>Part</h2>',
      '<h3 class="part-title">Part</h3>',
      '<button class="act">Act</button>',
      '<style>',
      '  .page-title:focus-visible { outline: 2px solid transparent; box-shadow: var(--focus-ring); }',
      '  section h2:focus { outline: 2px solid var(--color-accent); }',
      '  .page-title:focus { outline: 2px solid transparent; }',
      '  .act:focus-visible { box-shadow: var(--focus-ring); }',
      // The class with an attribute qualifier, and an attribute value that holds a space.
      '  .page-title[tabindex="-1"]:focus { box-shadow: var(--focus-ring); }',
      '  .page-title[data-state="a b"]:focus-visible { box-shadow: var(--focus-ring); }',
      // A selector the component hands out of its scope.
      '  .page :global(.page-title:focus-visible) { box-shadow: var(--focus-ring); }',
      '  :global(.part-title):focus { box-shadow: var(--focus-ring); }',
      // A nested rule, whose `&` is the heading.
      '  .part-title { color: red; &:focus-visible { box-shadow: var(--focus-ring); } }',
      '  .act { &:focus-visible { box-shadow: var(--focus-ring); } }',
      // The longhands of an outline.
      '  h2:focus-visible { outline-color: var(--color-accent); }',
      '  h3:focus-visible { outline-style: solid; }',
      '  h3:focus { outline-width: 2px; }',
      '  h3:focus-within { outline-color: transparent; outline-style: none; outline-width: 0; }',
      '</style>',
    ].join('\n');

    expect(headingRingsOf(component, 'Probe.svelte')).toEqual([
      'Probe.svelte: .page-title:focus-visible',
      'Probe.svelte: section h2:focus',
      'Probe.svelte: .page-title[tabindex="-1"]:focus',
      'Probe.svelte: .page-title[data-state="a b"]:focus-visible',
      'Probe.svelte: .page :global(.page-title:focus-visible)',
      'Probe.svelte: :global(.part-title):focus',
      'Probe.svelte: .part-title:focus-visible',
      'Probe.svelte: h2:focus-visible',
      'Probe.svelte: h3:focus-visible',
      'Probe.svelte: h3:focus',
    ]);
  });

  // What this scan does not see: a heading whose class is set by `class={…}` or a `class:`
  // directive, a ring that a rule of another component or of a global sheet draws on it, and a
  // heading class inside `:is()` or `:where()`.
  it('is drawn by no component', () => {
    const rings = componentsIn(SRC).flatMap((file) =>
      headingRingsOf(fs.readFileSync(file, 'utf-8'), path.relative(SRC, file)),
    );

    expect(rings).toEqual([]);
  });
});
