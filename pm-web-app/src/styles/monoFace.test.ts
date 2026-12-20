import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { styleRulesOf } from '../test/templateStyle';
import { ruleOf, stylesheetOf } from '../lib/test/stylesheet';

/**
 * The app's mono face (`README.adoc:340`, `components.adoc`): every path, id and identifier takes
 * `--font-mono`, never the generic `monospace` whose fallback is Courier.
 */
describe('the mono face', () => {
  const component = (relative: string): string =>
    stylesheetOf(path.resolve(__dirname, '..', relative));

  it('names --font-mono in the five places that set a path or id in a mono face', () => {
    expect(ruleOf(component('lib/views/EpicDecompositionView.svelte'), '.mono')).toContain(
      'var(--font-mono)',
    );
    // PlanView's paths and ids take the shared `.mono` helper of base.css (asserted below).
    const planSource = fs.readFileSync(
      path.resolve(__dirname, '../lib/views/PlanView.svelte'),
      'utf-8',
    );
    expect(planSource).toContain('class="task-meta mono"');
    const nodeGlyph = styleRulesOf(component('lib/components/NodeNarrative.svelte')).find((rule) =>
      rule.selector.split(',').some((part) => part.trim() === '.child-task__glyph'),
    );
    expect(nodeGlyph?.body).toContain('font-family: var(--font-mono)');
    expect(
      ruleOf(component('lib/components/LocalChangesDiffPreview.svelte'), '.local-changes__file'),
    ).toContain('font-family: var(--font-mono)');
    const base = fs.readFileSync(path.resolve(__dirname, 'base.css'), 'utf-8');
    expect(ruleOf(base, '.mono')).toContain('font-family: var(--font-mono)');
  });

  it('never sets the generic monospace family in a component stylesheet', () => {
    const offenders: string[] = [];
    const walk = (dir: string): void => {
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) {
          walk(full);
        } else if (entry.name.endsWith('.svelte') || entry.name.endsWith('.css')) {
          const source = fs.readFileSync(full, 'utf-8');
          if (/font-family:\s*monospace/.test(source)) {
            offenders.push(path.relative(path.resolve(__dirname, '..'), full));
          }
        }
      }
    };
    walk(path.resolve(__dirname, '..'));
    expect(offenders).toEqual([]);
  });
});
