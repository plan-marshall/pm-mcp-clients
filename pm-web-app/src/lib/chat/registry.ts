import { createChatStore, type ChatStore } from './store';
import { subjectKeyFor } from './routes';
import type { ChatTarget } from './types';

/**
 * The chat stores the pages hold, one per subject (`chat.adoc#placement`).
 *
 * The page owns its subject's store, not the `Chat` component: hiding the chat unmounts the
 * component but keeps the store — and with it the stream, the draft and the count of replies that
 * arrive meanwhile. A second open returns the same store, so a reload, a hide and a second device
 * all reach the same chat.
 */
const stores = new Map<string, ChatStore>();

/**
 * @param target the chat's subject
 * @returns the store the page holds for that subject, created on first use
 */
export function chatStoreFor(target: ChatTarget): ChatStore {
  const key = subjectKeyFor(target);
  const held = stores.get(key);
  if (held !== undefined) {
    return held;
  }
  const created = createChatStore(target);
  stores.set(key, created);
  return created;
}

/**
 * @param target the chat's subject
 * @returns whether a store for the subject is held already
 */
export function hasChatStore(target: ChatTarget): boolean {
  return stores.has(subjectKeyFor(target));
}

/** Disconnects and forgets every held store. Used by tests between renderings. */
export function resetChatStores(): void {
  for (const store of stores.values()) {
    store.disconnect();
  }
  stores.clear();
}
