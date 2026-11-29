import type { MessageText } from './types';

export type ChatTranslator = (key: string, args?: Record<string, string | number>) => string;

function toTranslatorArgs(
  args: Record<string, string | number | boolean> | undefined,
): Record<string, string | number> | undefined {
  if (!args) return undefined;
  return Object.fromEntries(
    Object.entries(args).map(([k, v]) => [k, typeof v === 'boolean' ? String(v) : v]),
  );
}

const LINE_PREFIX = 'chat.line.';
const KNOWS_PREFIX = 'chat.knows.';
const APPLIES_PREFIX = 'chat.applies.';
const STEP_PREFIX = 'chat.step.';

/**
 * Resolves a proposal's `applies` line to the word its card uses.
 *
 * `chat.applies.after_task` reads as `control.chat.at_boundary`, `chat.applies.on_start` as
 * `control.chat.at_start` with the plan it names (or the chat's own plan where the wire sends none);
 * the queued-revision line `control.chat.revision_queued` is the plan head's, not the card's.
 *
 * @param translate catalogue lookup callback
 * @param message the proposal's `applies` message
 * @param plan the plan the proposal belongs to
 * @returns translated applies sentence
 */
export function translateProposalApplies(
  translate: ChatTranslator,
  message: MessageText,
  plan: string,
): string {
  if (message.key === 'chat.applies.on_start') {
    const named = message.args?.plan;
    return translate('control.chat.at_start', {
      plan: typeof named === 'string' && named ? named : plan,
    });
  }
  return translate('control.chat.at_boundary');
}

const REASON_KEYS: Record<string, string> = {
  'chat.reason.lost': 'control.chat.lost',
  'chat.reason.too_long': 'control.chat.too_long_reply',
  'chat.reason.infeasible': 'control.chat.infeasible',
};

const FINDING_KEYS: Record<string, string> = {
  'chat.finding.check_failed': 'control.chat.check_failed',
  'chat.finding.changed_since': 'control.chat.changed_since',
  'chat.finding.lapsed': 'control.chat.lapsed',
  'chat.finding.already_queued': 'control.chat.already_queued',
};

/**
 * Resolves a wire `MessageText` (from `ChatMessageKeys`) to a display string through `t`.
 *
 * @param translate catalogue lookup callback
 * @param message wire key and optional named arguments
 * @returns translated sentence
 */
export function translateChatMessage(translate: ChatTranslator, message: MessageText): string {
  const { key } = message;
  const args = toTranslatorArgs(message.args);
  if (key in REASON_KEYS) {
    return translate(REASON_KEYS[key], args);
  }
  if (key in FINDING_KEYS) {
    return translate(FINDING_KEYS[key], args);
  }
  if (key === 'chat.line.decision_answered' && !args?.device) {
    return translate('control.chat.line.decision_answered_no_device', args);
  }
  if (key.startsWith(LINE_PREFIX)) {
    return translate(`control.${key}`, args);
  }
  if (key.startsWith(KNOWS_PREFIX)) {
    const item = args?.item ?? key.slice(KNOWS_PREFIX.length);
    return translate('control.chat.knows.item', { ...args, item: String(item) });
  }
  if (key.startsWith(APPLIES_PREFIX)) {
    const applies = args?.applies ?? key.slice(APPLIES_PREFIX.length);
    return translate('control.chat.revision_queued', { ...args, applies: String(applies) });
  }
  if (key.startsWith(STEP_PREFIX)) {
    return translate(`control.${key}`, args);
  }
  return translate(key, args);
}
