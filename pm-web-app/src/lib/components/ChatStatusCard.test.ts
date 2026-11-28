import { render, screen } from '@testing-library/svelte';
import path from 'node:path';
import { describe, it, expect, beforeEach } from 'vitest';
import ChatStatusCard from './ChatStatusCard.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { ruleOf, styleOf } from '../../test/templateStyle';

const CARD_STYLE = styleOf(path.resolve(__dirname, 'ChatStatusCard.svelte'));

describe('ChatStatusCard', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  it('shows a decision with its mark, id, state and Open it at its real address', () => {
    render(ChatStatusCard, {
      props: {
        kind: 'decision',
        id: 'Q-007',
        state: 'open · blocks the plan',
        href: '/plans/fix-relay?open=decision:Q-007&chat=open',
      },
    });

    const card = screen.getByTestId('chat-status-card');
    expect(card).toHaveTextContent('Q-007');
    expect(card).toHaveTextContent('open · blocks the plan');
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute(
      'href',
      '/plans/fix-relay?open=decision:Q-007&chat=open',
    );
  });

  it('shows a hold with its state and the way to it', () => {
    render(ChatStatusCard, {
      kind: 'hold',
      id: 'fix-relay',
      state: 'hold: awaiting the operator',
      href: '/plans/fix-relay?chat=open',
    });

    expect(screen.getByTestId('chat-status-card')).toHaveTextContent('hold: awaiting the operator');
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute(
      'href',
      '/plans/fix-relay?chat=open',
    );
  });

  it('reads an act the role names as Pause fix-relay — in the acts of fix-relay', () => {
    render(ChatStatusCard, {
      kind: 'act',
      state: 'Pause fix-relay — in the acts of fix-relay',
      href: '/plans/fix-relay?chat=open',
    });

    expect(screen.getByTestId('chat-status-card')).toHaveTextContent(
      'Pause fix-relay — in the acts of fix-relay',
    );
  });

  it('shows the queued revision with the point it waits for', () => {
    render(ChatStatusCard, {
      kind: 'queued_revision',
      state: 'Revision from the chat queued · applies after TASK-4',
      href: '/plans/fix-relay?chat=open',
    });

    expect(screen.getByTestId('chat-status-card')).toHaveTextContent(
      'Revision from the chat queued · applies after TASK-4',
    );
  });

  it('keeps a target that ended, muted, with its last state and the way to it', () => {
    render(ChatStatusCard, {
      kind: 'decision',
      id: 'Q-007',
      state: 'answered',
      href: '/plans/fix-relay?open=decision:Q-007&chat=open',
      ended: true,
    });

    expect(screen.getByTestId('chat-status-card')).toHaveClass('chat-card--ended');
    expect(screen.getByTestId('chat-status-card')).toHaveTextContent('answered');
    expect(screen.getByRole('link', { name: 'Open it' })).toBeInTheDocument();
    expect(ruleOf(CARD_STYLE, '.chat-card--ended')).toMatch(/var\(--color-text-muted\)/);
  });

  it('never offers the target’s own acts, only Open it', () => {
    render(ChatStatusCard, {
      kind: 'decision',
      id: 'Q-007',
      state: 'open',
      href: '/decisions/Q-007',
    });

    const links = screen.getAllByRole('link');
    expect(links).toHaveLength(1);
    expect(links[0]).toHaveAccessibleName('Open it');
    expect(screen.queryByRole('button', { name: /answer/i })).toBeNull();
    expect(screen.queryByRole('button', { name: /pause/i })).toBeNull();
  });
});
