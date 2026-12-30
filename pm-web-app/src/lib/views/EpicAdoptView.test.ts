import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent } from '@testing-library/svelte';
import EpicAdoptView from './EpicAdoptView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

describe('EpicAdoptView', () => {
  it('renders adoptable epics with primary Adopt button and secondary Start a new epic button (acts by role)', async () => {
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
    expect(adoptBtn).toHaveClass('btn--primary');
    await fireEvent.click(adoptBtn);
    expect(onAdopt).toHaveBeenCalledWith('relay-hardening');

    const newBtn = screen.getByRole('button', { name: 'Start a new epic' });
    expect(newBtn).toHaveClass('btn--secondary');
    await fireEvent.click(newBtn);
    expect(onNew).toHaveBeenCalled();
  });

  it('shows one primary for the step with two adoptable epics', async () => {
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

    expect(screen.getByTestId('epic-adopt').querySelectorAll('.btn--primary')).toHaveLength(1);
    const first = screen.getByRole('button', { name: 'Adopt relay-hardening' });
    expect(first).toHaveClass('btn--primary');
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

    const row = screen.getByTestId('adoptable-relay-hardening');
    expect(row).toHaveClass('list-row');
    expect(row.closest('ul')).toHaveClass('list-rows');
    expect(row.closest('ul')).not.toHaveClass('card-list');
    const rule = ruleOf(stylesheet, '.epic-adopt__item');
    expect(rule).not.toMatch(/border(-radius)?:/);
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
