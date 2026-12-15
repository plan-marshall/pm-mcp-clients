import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { ruleOf, withoutComments } from '../lib/test/stylesheet';

/**
 * The shared plain-list style of `components.adoc` § Lists and rows: a rule under every element
 * including the last, carried by `--color-border`, and no gap-only separation.
 */

describe('shared list separation', () => {
  it('draws a 1px rule under every plain list row, including the last', () => {
    const css = withoutComments(fs.readFileSync(path.resolve(__dirname, 'lists.css'), 'utf-8'));

    expect(ruleOf(css, '.list-row')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
    expect(ruleOf(css, '.list-row:last-child')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
    expect(ruleOf(css, '.list-rows')).toContain('gap: 0');
  });
});
