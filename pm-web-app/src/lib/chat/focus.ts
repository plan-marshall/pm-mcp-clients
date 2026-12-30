import { tick } from 'svelte';

/**
 * Gives the focus back once a page hid its chat (`chat.adoc#composer`, Accessibility): to the act
 * that opened the chat, or, where the address opened it and no act did, to the page's own chat act.
 *
 * The focus moves only where hiding the chat lost it: a template that already returned it to the
 * control the chat took it from, and a person who moved on, keep theirs.
 *
 * @param opener the control that opened the chat, or `null` when the address did
 * @param chatAct finds the page's own chat act, for a chat no act opened
 */
export async function returnFocusAfterChat(
  opener: HTMLElement | null,
  chatAct: () => HTMLElement | null,
): Promise<void> {
  await tick();
  const active = document.activeElement;
  if (active !== null && active !== document.body) {
    return;
  }
  const target = opener?.isConnected ? opener : chatAct();
  target?.focus();
}

/**
 * @param acts the element that holds the acts of the page's own subject
 * @returns the chat act among them; where the bar keeps it in its closed menu, the control that
 *   opens that menu; `null` where the bar offers no chat
 */
export function chatActIn(acts: HTMLElement | null): HTMLElement | null {
  return (
    acts?.querySelector<HTMLElement>('[data-act="chat"]') ??
    acts?.querySelector<HTMLElement>('[data-menu-acts~="chat"]') ??
    null
  );
}

/**
 * @returns the control that holds the focus, which is the act that opens the chat when it is read
 *   in that act's handler
 */
export function focusedControl(): HTMLElement | null {
  const active = document.activeElement;
  return active instanceof HTMLElement && active !== document.body ? active : null;
}
