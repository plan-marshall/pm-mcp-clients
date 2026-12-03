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
 * Disconnects and forgets the store a page held, so a closed page leaves no chart behind.
 *
 * @param target the chat's subject
 * @param store the store the page held, which is forgotten only while it is still the held one
 */
export function releaseChatStore(target: ChatTarget, store: ChatStore): void {
  releaseChatStoreByKey(subjectKeyFor(target), store);
}

/**
 * @param key the subject key the store was held under
 * @param store the store the page held, which is forgotten only while it is still the held one
 */
export function releaseChatStoreByKey(key: string, store: ChatStore): void {
  if (stores.get(key) !== store) {
    return;
  }
  store.disconnect();
  stores.delete(key);
}

/** Disconnects and forgets every held store. Used by tests between renderings. */
export function resetChatStores(): void {
  for (const store of stores.values()) {
    store.disconnect();
  }
  stores.clear();
}
