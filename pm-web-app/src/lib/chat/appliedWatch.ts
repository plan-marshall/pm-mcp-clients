import type { ChatStore } from './store';

/**
 * Watches the chat store a page holds and tells the page once when a proposal of that chat is
 * applied to its subject (`chat.adoc#placement`): the page then reads what the chat changed.
 *
 * The page holds the store, not the `Chat` component, so the watch outlives a hidden chat: an
 * accept answered after the chat was hidden, and one another device made, are both told. The
 * first snapshot of a chat seeds the guard, so a proposal applied before the page looked is not
 * told. A follow-up is not told here: it changes no subject, it opens the start of a new plan.
 *
 * @param store the store the page holds for the chat's subject
 * @param onApplied told with the kind of the applied proposal
 * @returns the call that ends the watch
 */
export function watchApplied(store: ChatStore, onApplied: (kind: string) => void): () => void {
  let seeded = false;
  let told = '';
  return store.subscribe((state) => {
    const chat = state.chat;
    if (!chat) {
      return;
    }
    const proposal = chat.proposal;
    const applied = proposal?.state === 'applied' && proposal.kind !== 'follow_up';
    const identity = applied ? `${chat.id}:${proposal.turn_id}` : '';
    if (!seeded) {
      seeded = true;
      told = identity;
      return;
    }
    if (!applied || told === identity) {
      return;
    }
    told = identity;
    onApplied(proposal.kind);
  });
}
