import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import EpicAdoptView from './EpicAdoptView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

describe('EpicAdoptView', () => {
  it('offers adopting and starting anew as two equal ways, neither of them the primary act (WR2-341)', async () => {
    const onAdopt = vi.fn();
    const onNew = vi.fn();

    render(EpicAdoptView, {
      props: {
        epics: [
          {
            epic_id: 'relay-hardening',
            title: 'relay-hardening',
          },
        ],
        projectId: 'pm-mcp-clients',
        onAdopt,
        onNew,
      },
    });

    const adoptBtn = screen.getByRole('button', { name: 'Adopt relay-hardening' });
    expect(adoptBtn).toHaveClass('btn--secondary');
    expect(screen.getByTestId('epic-adopt').querySelector('.btn--primary')).toBeNull();
    await fireEvent.click(adoptBtn);
    expect(onAdopt).toHaveBeenCalledWith('relay-hardening');

    const newBtn = screen.getByRole('button', { name: 'Start a new epic' });
    expect(newBtn).toHaveClass('btn--secondary');
    await fireEvent.click(newBtn);
    expect(onNew).toHaveBeenCalled();
  });

  it('prefers none of two adoptable epics: every Adopt is a secondary act (WR2-341)', async () => {
    const onAdopt = vi.fn();

    render(EpicAdoptView, {
      props: {
        epics: [
          { epic_id: 'relay-hardening', title: 'relay-hardening' },
          { epic_id: 'storage-migration', title: 'storage-migration' },
        ],
        projectId: 'pm-mcp-clients',
        onAdopt,
      },
    });

    expect(screen.getByTestId('epic-adopt').querySelectorAll('.btn--primary')).toHaveLength(0);
    const first = screen.getByRole('button', { name: 'Adopt relay-hardening' });
    expect(first).toHaveClass('btn--secondary');
    const second = screen.getByRole('button', { name: 'Adopt storage-migration' });
    expect(second).toHaveClass('btn--secondary');

    await fireEvent.click(second);
    expect(onAdopt).toHaveBeenCalledWith('storage-migration');
  });

  it('draws each epic as a row with a divider, never as a box inside the card (WR2-341)', () => {
    render(EpicAdoptView, {
      props: {
        epics: [
          { epic_id: 'relay-hardening', title: 'relay-hardening' },
          { epic_id: 'storage-migration', title: 'storage-migration' },
        ],
        projectId: 'pm-mcp-clients',
      },
    });
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'EpicAdoptView.svelte'));

    // The epics are the rows of one list, in the order served.
    const list = screen.getByRole('list');
    const rows = within(list).getAllByRole('listitem');
    expect(rows.map((row) => row.dataset.testid)).toEqual([
      'adoptable-relay-hardening',
      'adoptable-storage-migration',
    ]);
    expect(list).toHaveClass('list-rows');
    expect(list).not.toHaveClass('card-list');
    for (const row of rows) {
      // A row, never a surface of its own: no card, and no class that draws a box.
      expect(row).toHaveClass('list-row');
      expect(row.className).not.toMatch(/card/);
      expect(row.querySelector('[data-card], .card')).toBeNull();
      // What it says and its one act, which is preferred over no other row's.
      expect(row).toHaveTextContent('is in the ledger of pm-mcp-clients');
      const acts = within(row).getAllByRole('button');
      expect(acts).toHaveLength(1);
      expect(acts[0]).toHaveClass('btn--secondary');
    }
    const rule = ruleOf(stylesheet, '.epic-adopt__item');
    expect(rule).not.toMatch(/(^|[\s;])(border|border-radius|background(-color)?|box-shadow)\s*:/);
    expect(rule).toContain('border-block-end: 1px solid var(--color-border)');
  });

  it('renders a failed adoption under ErrorState with cause and ghost Try again / Abandon buttons (D3)', async () => {
    const onRetry = vi.fn();
    const onAbandon = vi.fn();

    render(EpicAdoptView, {
      props: {
        failure: {
          epic_id: 'relay-hardening',
          reason: 'ledger_invalid',
          detail: 'overlaps with existing epic',
        },
        projectId: 'pm-mcp-clients',
        onRetry,
        onAbandon,
      },
    });

    expect(screen.getByTestId('error-state')).toBeInTheDocument();
    // The cause is the sentence, not the reason code: it names the epic and what is wrong with it.
    expect(screen.getByTestId('epic-adopt-failed')).toHaveTextContent(
      'relay-hardening cannot be adopted: its ledger is not valid',
    );

    const retryBtn = screen.getByRole('button', { name: 'Try again' });
    expect(retryBtn).toHaveClass('btn--ghost');
    await fireEvent.click(retryBtn);
    expect(onRetry).toHaveBeenCalled();

    expect(screen.queryByRole('button', { name: 'Back' })).not.toBeInTheDocument();

    const abandonBtn = screen.getByRole('button', { name: 'Abandon' });
    expect(abandonBtn).toHaveClass('btn--ghost');
    await fireEvent.click(abandonBtn);
    expect(onAbandon).toHaveBeenCalled();
  });
});
