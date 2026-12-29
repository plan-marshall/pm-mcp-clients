import { writable } from 'svelte/store';
import { describe, expect, it, vi } from 'vitest';
import { watchApplied } from './appliedWatch';
import type { ChatStore, ChatStoreState } from './store';

type Proposal = { turn_id: string; kind: string; state: string };

/** A store that holds only what the watch reads: the chat's id and its proposal. */
function storeOf(chatId: string | null, proposal: Proposal | null = null) {
  const state = (id: string | null, held: Proposal | null) =>
    ({ chat: id === null ? null : { id, proposal: held } }) as unknown as ChatStoreState;
  const inner = writable(state(chatId, proposal));
  return {
    store: inner as unknown as ChatStore,
    show: (id: string | null, held: Proposal | null = null) => inner.set(state(id, held)),
  };
}

const open: Proposal = { turn_id: 'T-0002', kind: 'item', state: 'open' };
const applied: Proposal = { ...open, state: 'applied' };

describe('the watch of applied proposals', () => {
  it('tells once when the proposal is applied, with its kind', () => {
    const { store, show } = storeOf('C-1', open);
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', applied);
    show('C-1', applied);

    expect(onApplied).toHaveBeenCalledTimes(1);
    expect(onApplied).toHaveBeenCalledWith('item');
  });

  it('tells nothing of a proposal that was applied before the page looked', () => {
    const { store, show } = storeOf('C-1', applied);
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', applied);

    expect(onApplied).not.toHaveBeenCalled();
  });

  it('waits for the chat before it seeds, so a chat read late and applied later is told', () => {
    const { store, show } = storeOf(null);
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', open);
    show('C-1', applied);

    expect(onApplied).toHaveBeenCalledTimes(1);
  });

  it('tells of the next applied proposal of the same chat', () => {
    const { store, show } = storeOf('C-1', open);
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', applied);
    show('C-1', { turn_id: 'T-0004', kind: 'draft', state: 'open' });
    show('C-1', { turn_id: 'T-0004', kind: 'draft', state: 'applied' });

    expect(onApplied.mock.calls).toEqual([['item'], ['draft']]);
  });

  it('tells of a proposal applied in the chat that replaced the first one', () => {
    const { store, show } = storeOf('C-1', open);
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', applied);
    show('C-2', open);
    show('C-2', applied);

    expect(onApplied).toHaveBeenCalledTimes(2);
  });

  it('leaves a follow-up to the chat, which opens the start of a new plan', () => {
    const { store, show } = storeOf('C-1', { ...open, kind: 'follow_up' });
    const onApplied = vi.fn();
    watchApplied(store, onApplied);

    show('C-1', { ...applied, kind: 'follow_up' });

    expect(onApplied).not.toHaveBeenCalled();
  });

  it('tells nothing after the watch ended', () => {
    const { store, show } = storeOf('C-1', open);
    const onApplied = vi.fn();
    const end = watchApplied(store, onApplied);

    end();
    show('C-1', applied);

    expect(onApplied).not.toHaveBeenCalled();
  });
});
