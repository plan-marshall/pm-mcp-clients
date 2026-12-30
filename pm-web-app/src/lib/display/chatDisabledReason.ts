/**
 * The words for the reason a chat is not offered (`chat_disabled_reason` of a start's entry and of
 * a project's setup).
 *
 * The runtime names the reason as one of the contract's closed codes (`role_undefined`,
 * `role_unqualified`, `no_planning_role`, `tool_set_advisory`), bare or as a key of the start's
 * pack, or as the key of the start's own guard (`start.chat.waits`). Each has a sentence in the
 * catalogue, under `start.chat.disabled.<code>`, and the catalogue is the one list of the codes
 * this client knows: a code is known where that key exists, so a sentence added to the packs needs
 * no change here. The served value is never printed and never read as a key of its own: a reason
 * without a sentence gets the one for an unknown reason. `pm-operator` reads the member the same
 * way (`StartDialogue.chatReason`).
 */
import { hasMessage } from '../i18n';

/** The key of the start's own guard, which the runtime serves as it is. */
const OWN_GUARD = 'start.chat.waits';

/** The prefix of the sentences of the closed codes. */
const DISABLED = 'start.chat.disabled.';

/** The prefix a runtime may put before a code when it names it as a key of the start's pack. */
const PACK = 'start.chat.';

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
 * @returns the catalogue key of its sentence; the key for an unknown reason for everything the
 *   catalogue holds no sentence for and that is not the start's own guard, also for no reason at
 *   all
 */
export function chatDisabledReasonKey(reason: string | null | undefined): string {
  const served = reason?.trim() ?? '';
  if (served === OWN_GUARD) return OWN_GUARD;
  const code = codeOf(served);
  if (code === '') return UNKNOWN;
  const key = `${DISABLED}${code}`;
  return hasMessage(key) ? key : UNKNOWN;
}
