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
