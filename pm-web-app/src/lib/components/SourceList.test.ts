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

  it('draws an untrusted pull request’s paths in the text colour, never the attention colour', async () => {
    render(SourceList, {
      props: {
        sources: [
          source({
            source_id: 'src-pr-1',
            kind: 'pull_request',
            trust: 'untrusted',
            changed_files: [
              {
                path: 'pm-api/src/main/java/A.java',
                additions: 4,
                deletions: 1,
                untrusted: true,
                operator_authored: false,
              },
            ],
          }),
        ],
        offers: [],
      },
    });

    const row = await screen.findByTestId('pr-files-src-pr-1');
    const file = row.querySelector('li.untrusted');
    expect(file).toHaveTextContent('pm-api/src/main/java/A.java');
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'SourceList.svelte'));
    const rule = ruleOf(stylesheet, '.source-line__files li.untrusted');
    expect(rule).toMatch(/color:\s*var\(--color-text-/);
    expect(rule).not.toContain('--color-attention');
  });
});
