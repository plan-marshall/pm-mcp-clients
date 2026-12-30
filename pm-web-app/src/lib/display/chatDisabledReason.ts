/**
 * The words for the reason a chat is not offered (`chat_disabled_reason` of a start's entry and of
 * a project's setup).
 *
 * The runtime names the reason as one of the contract's closed codes (`role_undefined`,
 * `role_unqualified`, `no_planning_role`), bare or as a key of the start's pack, or as the key of
 * the start's own guard (`start.chat.waits`). Each has a sentence in the catalogue. The served
 * value itself is never handed to the catalogue and never printed: a reason this client does not
 * know gets the sentence for an unknown reason. `pm-operator` reads the member the same way
 * (`StartDialogue.chatReason`).
 */

/** The key of the start's own guard, which the runtime serves as it is. */
const OWN_GUARD = 'start.chat.waits';

/** The prefix of the sentences of the closed codes. */
const DISABLED = 'start.chat.disabled.';

/** The prefix a runtime may put before a code when it names it as a key of the start's pack. */
const PACK = 'start.chat.';

/** The closed codes the contract knows. */
const CODES: ReadonlySet<string> = new Set([
  'role_undefined',
  'role_unqualified',
  'no_planning_role',
]);

/** The key of the sentence for a reason this client does not know. */
const UNKNOWN = `${DISABLED}unknown`;

/**
 * @param reason the served reason, with or without the prefix of the start's pack
 * @returns the bare code
 */
function codeOf(reason: string): string {
  for (const prefix of [DISABLED, PACK]) {
    if (reason.startsWith(prefix)) return reason.slice(prefix.length);
  }
  return reason;
}

/**
 * @param reason the reason the runtime serves, or nothing where it serves none
 * @returns the catalogue key of its sentence; the key for an unknown reason for everything that is
 *   no closed code and not the start's own guard, also for no reason at all
 */
export function chatDisabledReasonKey(reason: string | null | undefined): string {
  const served = reason?.trim() ?? '';
  if (served === OWN_GUARD) return OWN_GUARD;
  const code = codeOf(served);
  return CODES.has(code) ? `${DISABLED}${code}` : UNKNOWN;
}
