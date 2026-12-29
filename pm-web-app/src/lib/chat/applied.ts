/**
 * The applied proposals a view was told about, kept for all mounts of the chat: a chat that is
 * hidden and shown again, or that turns to another subject, tells of an applied proposal once
 * (`chat.adoc#placement`).
 */
const told = new Set<string>();

function identityOf(chatId: string, turnId: string): string {
  return `${chatId}:${turnId}`;
}

/**
 * Records that the applied proposal is told now.
 *
 * @param chatId the chat the proposal belongs to
 * @param turnId the proposal's turn
 * @returns whether this is the first telling; `false` when a view was told already
 */
export function firstTelling(chatId: string, turnId: string): boolean {
  const identity = identityOf(chatId, turnId);
  if (told.has(identity)) {
    return false;
  }
  told.add(identity);
  return true;
}

/**
 * Forgets a proposal that is seen not applied: nobody was told of it, so its application is news.
 *
 * @param chatId the chat the proposal belongs to
 * @param turnId the proposal's turn
 */
export function forgetTelling(chatId: string, turnId: string): void {
  told.delete(identityOf(chatId, turnId));
}
