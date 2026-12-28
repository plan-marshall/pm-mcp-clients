import { fireEvent, render, screen, within } from '@testing-library/svelte';
import path from 'node:path';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import ProposalCard from './ProposalCard.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { ruleOf, styleOf } from '../../test/templateStyle';
import type { ChatProposal } from '../chat/types';

function makeProposal(overrides: Partial<ChatProposal> = {}): ChatProposal {
  return {
    turn_id: 't-prop',
    reply_turn_id: 't-1',
    kind: 'revision',
    summary: 'A test per transport, websocket and SSE',
    applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-4' } },
    before: 'TASK-4 cursor write order: a test for the websocket transport',
    after: 'TASK-4 cursor write order: a test per transport, websocket and SSE',
    state: 'open',
    finding: null,
    ...overrides,
  };
}

const CARD_STYLE = styleOf(path.resolve(__dirname, 'ProposalCard.svelte'));

describe('ProposalCard', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  it('shows the kind title, summary, applies line and diff, and names the turn on accept and reject', async () => {
    const onaccept = vi.fn();
    const onreject = vi.fn();
    render(ProposalCard, {
      props: { proposal: makeProposal(), onaccept, onreject },
    });

    expect(screen.getByTestId('proposal-card')).toBeInTheDocument();
    expect(screen.getByText('Change to the plan')).toBeInTheDocument();
    expect(screen.getByText('A test per transport, websocket and SSE')).toBeInTheDocument();
    expect(screen.getByText('applies after the current task')).toBeInTheDocument();

    const diff = screen.getByTestId('proposal-diff');
    expect(diff.textContent).toContain('−');
    expect(diff.textContent).toContain('+');
    expect(diff.textContent).toContain('a test for the websocket transport');
    expect(diff.textContent).toContain('a test per transport, websocket and SSE');

    const accept = screen.getByRole('button', { name: 'Accept' });
    expect(accept).toHaveClass('btn--primary');
    expect(screen.getByRole('button', { name: 'Reject' })).toHaveClass('btn--secondary');

    await fireEvent.click(accept);
    expect(onaccept).toHaveBeenCalledWith('t-prop');
    await fireEvent.click(screen.getByRole('button', { name: 'Reject' }));
    expect(onreject).toHaveBeenCalledWith('t-prop');
  });

  it('marks the changed words within a changed line and uses the diff tokens', () => {
    const { container } = render(ProposalCard, { props: { proposal: makeProposal() } });

    const marks = container.querySelectorAll('mark.proposal-diff__word');
    expect(marks.length).toBeGreaterThan(0);

    expect(ruleOf(CARD_STYLE, '.proposal-diff__line--removed')).toMatch(
      /var\(--color-diff-removed\)/,
    );
    expect(ruleOf(CARD_STYLE, '.proposal-diff__line--added')).toMatch(/var\(--color-diff-added\)/);
  });

  it('collapses a diff beyond 12 lines behind Show all', async () => {
    const before = Array.from({ length: 15 }, (_, i) => `line ${i}`).join('\n');
    const after = Array.from({ length: 15 }, (_, i) => `line ${i} changed`).join('\n');
    render(ProposalCard, {
      props: { proposal: makeProposal({ before, after }) },
    });

    expect(screen.getByTestId('proposal-diff').querySelectorAll('li')).toHaveLength(12);
    const showAll = screen.getByRole('button', { name: 'Show all 30 lines' });
    await fireEvent.click(showAll);
    expect(screen.getByTestId('proposal-diff').querySelectorAll('li')).toHaveLength(30);
  });

  it('keeps the card open with the already-queued line, Accept disabled with that reason and Reject enabled', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          finding: { key: 'chat.finding.already_queued', args: { plan: 'fix-relay' } },
        }),
      },
    });

    expect(screen.getByTestId('proposal-card')).toBeInTheDocument();
    const line = screen.getByTestId('proposal-finding');
    expect(line).toHaveTextContent('a revision of fix-relay is already queued');

    const accept = screen.getByRole('button', { name: 'Accept' });
    expect(accept).toHaveAttribute('aria-disabled', 'true');
    expect(accept).toHaveAttribute('aria-describedby');
    expect(screen.getByRole('button', { name: 'Reject' })).not.toHaveAttribute('aria-disabled');
  });

  it('goes back to an enabled Accept when the already-queued finding is cleared unapplied', async () => {
    const { rerender } = render(ProposalCard, {
      props: {
        proposal: makeProposal({
          finding: { key: 'chat.finding.already_queued', args: { plan: 'fix-relay' } },
        }),
      },
    });
    expect(screen.getByTestId('proposal-finding')).toBeInTheDocument();

    await rerender({ proposal: makeProposal({ finding: null }) });

    expect(screen.queryByTestId('proposal-finding')).toBeNull();
    expect(screen.getByRole('button', { name: 'Accept' })).not.toHaveAttribute('aria-disabled');
  });

  it('shows changed_since when the other queued revision was applied', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          finding: { key: 'chat.finding.changed_since', args: { plan: 'fix-relay', version: 8 } },
        }),
      },
    });

    expect(screen.getByTestId('proposal-card')).toBeInTheDocument();
    expect(screen.getByTestId('proposal-finding')).toHaveTextContent(
      'not applied: fix-relay changed since (version 8)',
    );
    expect(screen.getByRole('button', { name: 'Accept' })).toHaveAttribute(
      'aria-disabled',
      'true',
    );
    expect(screen.getByRole('button', { name: 'Reject' })).not.toHaveAttribute('aria-disabled');
  });

  it('keeps a refused proposal open and rejectable, with Accept disabled for its reason', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          state: 'refused',
          finding: { key: 'chat.finding.check_failed', args: { reason: 'stale boundary' } },
        }),
      },
    });

    expect(screen.getByTestId('proposal-card')).toBeInTheDocument();
    expect(screen.getByTestId('proposal-finding')).toHaveTextContent('not applied: stale boundary');
    expect(screen.getByRole('button', { name: 'Accept' })).toHaveAttribute(
      'aria-disabled',
      'true',
    );
    expect(screen.getByRole('button', { name: 'Reject' })).not.toHaveAttribute('aria-disabled');
  });

  it('says beside Accept why it is refused where no finding line says it', () => {
    render(ProposalCard, {
      props: { proposal: makeProposal({ state: 'refused', finding: null }) },
    });

    const accept = screen.getByRole('button', { name: 'Accept' });
    const reason = (accept.getAttribute('aria-describedby') ?? '')
      .split(' ')
      .map((id) => document.getElementById(id))
      .find((element) => element?.classList.contains('btn-reason'));

    expect(screen.queryByTestId('proposal-finding')).toBeNull();
    expect(reason).toBeVisible();
    expect(reason?.textContent?.trim()).not.toBe('');
  });

  it('folds a lapsed proposal into its line, which wins over a finding', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          state: 'lapsed',
          finding: { key: 'chat.finding.changed_since', args: { plan: 'fix-relay', version: 8 } },
        }),
        subjectLabel: 'fix-relay',
      },
    });

    expect(screen.queryByTestId('proposal-card')).toBeNull();
    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'fix-relay left the time for a revision; the proposal no longer applies.',
    );
  });

  it('folds a replaced proposal into The earlier proposal was replaced.', () => {
    render(ProposalCard, { props: { proposal: makeProposal({ state: 'replaced' }) } });

    expect(screen.queryByTestId('proposal-card')).toBeNull();
    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'The earlier proposal was replaced.',
    );
  });

  it('stays a folded card accepted at the boundary, with the queued revision card', () => {
    render(ProposalCard, { props: { proposal: makeProposal({ state: 'accepted' }) } });

    expect(screen.queryByTestId('proposal-card')).toBeNull();
    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'applies after the current task',
    );
    expect(screen.getByTestId('proposal-queued-card')).toHaveTextContent(
      'Revision from the chat queued · applies after TASK-4',
    );
  });

  it('reads applies when the plan starts again through control.chat.at_start', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          applies: { key: 'chat.applies.on_start', args: {} },
        }),
        subject: { kind: 'plan', id: 'fix-relay' },
      },
    });

    expect(screen.getByText('applies when fix-relay starts again')).toBeInTheDocument();
  });

  it('aims a decision chat’s queued revision at its plan, never at the decision', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({ state: 'accepted' }),
        subjectLabel: 'Q-007',
        plan: 'fix-relay',
      },
    });

    const queued = screen.getByTestId('proposal-queued-card');
    expect(within(queued).getByRole('link', { name: 'Open it' })).toHaveAttribute(
      'href',
      '/plans/fix-relay',
    );
    expect(queued).toHaveTextContent('applies after TASK-4');
  });

  it('puts Answer in these words in Accept place for a decision and Start a plan with it for ended work', async () => {
    const { rerender } = render(ProposalCard, {
      props: { proposal: makeProposal({ kind: 'answer' }) },
    });
    expect(screen.getByRole('button', { name: 'Answer in these words' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Accept' })).toBeNull();

    await rerender({ proposal: makeProposal({ kind: 'follow_up' }) });
    expect(screen.getByRole('button', { name: 'Start a plan with it' })).toBeInTheDocument();
  });

  it('marks its request as loading while busy', () => {
    render(ProposalCard, { props: { proposal: makeProposal(), busy: true } });
    const accept = screen.getByRole('button', { name: 'Accept' });
    expect(accept).toHaveAttribute('aria-busy', 'true');
  });

  it('folds a revision that was applied into the new version it made', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({ state: 'applied' }),
        subjectLabel: 'fix-relay',
        appliedVersion: 8,
      },
    });

    expect(screen.queryByTestId('proposal-card')).toBeNull();
    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      "fix-relay changed; the plan's version becomes 8",
    );
  });

  it('renders the follow-up opened line once a follow-up is applied and does not fold as a carried proposal', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({ kind: 'follow_up', state: 'applied' }),
        subjectLabel: 'fix-relay',
      },
    });

    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'A new plan is being started in',
    );
    expect(screen.getByTestId('proposal-folded')).toHaveTextContent('go on with its sources');
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute('href', '/start');
  });

  it('names the entry an applied follow-up opened and leads to it', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({
          kind: 'follow_up',
          state: 'applied',
          entry_id: 'relay metrics/2',
        }),
        followUpProject: 'pm-mcp-clients',
      },
    });

    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'A new plan is being started in pm-mcp-clients with this description, as entry relay metrics/2; go on with its sources.',
    );
    // The id is one path segment of the entry's address, whatever it holds.
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute(
      'href',
      '/entries/relay%20metrics%2F2',
    );
  });

  it('reads a blank entry id as none', () => {
    render(ProposalCard, {
      props: {
        proposal: makeProposal({ kind: 'follow_up', state: 'applied', entry_id: ' ' }),
        followUpProject: 'pm-mcp-clients',
      },
    });

    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
      'A new plan is being started in pm-mcp-clients with this description; go on with its sources.',
    );
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute('href', '/start');
  });
});
