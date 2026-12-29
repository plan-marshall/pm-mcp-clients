/**
 * The applied proposals a view was told about, kept for all mounts of the chat: a chat that is
 * hidden and shown again, or that turns to another subject, tells of an applied proposal once
 * (`chat.adoc#placement`).
 */
const told = new Set<string>();

/** The proposals whose accept is on its way, counted per proposal: its answer tells the view. */
const accepting = new Map<string, number>();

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
 * Records that an accept of the proposal was sent, until its answer arrived. While it is on its
 * way, a chat that opens and finds the proposal applied leaves the telling to that answer.
 *
 * @param chatId the chat the proposal belongs to
 * @param turnId the proposal's turn
 * @returns the call that records the answer
 */
export function acceptOnItsWay(chatId: string, turnId: string): () => void {
  const identity = identityOf(chatId, turnId);
  accepting.set(identity, (accepting.get(identity) ?? 0) + 1);
  let settled = false;
  return () => {
    if (settled) return;
    settled = true;
    const left = (accepting.get(identity) ?? 1) - 1;
    if (left > 0) {
      accepting.set(identity, left);
    } else {
      accepting.delete(identity);
    }
  };
}

/**
 * A chat opened and found the proposal applied: it was applied before, so no view is told of it,
 * unless an accept of it is on its way, whose answer tells.
 *
 * @param chatId the chat the proposal belongs to
 * @param turnId the proposal's turn
 */
export function foundApplied(chatId: string, turnId: string): void {
  const identity = identityOf(chatId, turnId);
  if (!accepting.has(identity)) {
    told.add(identity);
  }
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
