import { describe, it, expect } from 'vitest';
import path from 'node:path';
import { render, screen } from '@testing-library/svelte';
import SourceList from './SourceList.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { source } from '../views/startFixtures';

/**
 * `SourceList` (components.adoc § Lists and rows): every source is a flat row with a 1px rule
 * under it, so one source reads apart from the next.
 */

describe('SourceList', () => {
  it('separates every source line with a 1px rule in --color-border', () => {
    render(SourceList, { props: { sources: [source()], offers: [] } });
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'SourceList.svelte'));

    expect(document.querySelector('.source-line')).not.toBeNull();
    expect(screen.getByTestId('source-list')).toBeInTheDocument();
    expect(ruleOf(stylesheet, '.source-line')).toContain(
      'border-block-end: 1px solid var(--color-border)',
    );
  });
});
