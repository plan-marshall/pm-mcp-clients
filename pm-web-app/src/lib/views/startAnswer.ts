import type { StartCommitRefusal, StartState } from '../api/client';
import { hasMessage } from '../i18n';

const KEY_PREFIX = 'start.commit_refused.';

/** A placeholder the text still holds, because the answer carried no value for it. */
const OPEN_PLACEHOLDER = /\{\w+\}/;

type Translator = (key: string, params?: Record<string, string | number>) => string;

/**
 * @param resource the start the runtime answered
 * @returns the id and title of the work it created, or `null` when the state is not the committed
 *   one of the entry's kind or names no work: only a committed state is a start
 */
export function committedWork(
  resource: StartState | null | undefined,
): { id: string; title: string } | null {
  const entry = resource?.entry;
  if (!entry) return null;
  const committed = entry.kind === 'epic' ? 'start-epic.committed' : 'start.committed';
  const id = entry.plan_id?.trim() ?? '';
  if (entry.state !== committed || id === '') return null;
  return { id, title: entry.title ?? id };
}

/**
 * @param state the state id of an entry
 * @returns whether the entry stands at the ready step of a plan or of an epic
 */
export function isReady(state: string): boolean {
  return state === 'start.ready' || state === 'start-epic.ready';
}

/**
 * @param failure why an act brought no answer
 * @returns whether the runtime refused the act, so it did nothing; a request that was lost, ran out
 *   of its time or failed inside the runtime can have done what it asked for
 */
export function isRefusal(failure: unknown): boolean {
  if (!(failure instanceof Error) || !('status' in failure)) return false;
  const { status } = failure;
  return typeof status === 'number' && status >= 400 && status < 500;
}

/** The reasons that refuse the id itself, so the same id is refused again. */
const REFUSES_ID: ReadonlySet<string> = new Set(['plan_id_taken', 'epic_pointer_mismatch']);

/**
 * @param refusal why the runtime created nothing
 * @returns whether the id is what was refused
 */
export function refusesId(refusal: StartCommitRefusal): boolean {
  return REFUSES_ID.has(refusal.reason);
}

/**
 * @param translate the catalogue lookup
 * @param refusal why the runtime created nothing
 * @returns the cause: the runtime's detail, or the reason's own sentence where the detail names no
 *   text this client can complete, never a key or a gap
 */
export function commitRefusalCause(translate: Translator, refusal: StartCommitRefusal): string {
  const args = refusal.detail.args ?? {};
  for (const key of [refusal.detail.key, `${KEY_PREFIX}${refusal.reason}`]) {
    if (!hasMessage(key)) continue;
    const text = translate(key, args);
    if (!OPEN_PLACEHOLDER.test(text)) return text;
  }
  return translate(`${KEY_PREFIX}other`);
}
