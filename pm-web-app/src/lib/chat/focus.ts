import { tick } from 'svelte';

/**
 * Gives the focus back once a page hid its chat (`chat.adoc#composer`, Accessibility): to the act
 * that opened the chat, or, where the address opened it and no act did, to the page's own chat act.
 *
 * The focus moves only where hiding the chat lost it: a template that already returned it to the
 * control the chat took it from, and a person who moved on, keep theirs.
 *
 * @param page the element of the page that hosts the chat
 * @param opener the control that opened the chat, or `null` when the address did
 */
export async function returnFocusAfterChat(
  page: HTMLElement | null,
  opener: HTMLElement | null,
): Promise<void> {
  await tick();
  const active = document.activeElement;
  if (active !== null && active !== document.body) {
    return;
  }
  const target = opener?.isConnected
    ? opener
    : (page?.querySelector<HTMLElement>('[data-testid="action-chat"]') ?? null);
  target?.focus();
}

/**
 * @returns the control that holds the focus, which is the act that opens the chat when it is read
 *   in that act's handler
 */
export function focusedControl(): HTMLElement | null {
  const active = document.activeElement;
  return active instanceof HTMLElement && active !== document.body ? active : null;
}
