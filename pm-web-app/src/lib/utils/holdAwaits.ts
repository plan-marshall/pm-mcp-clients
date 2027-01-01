import type { HoldRecord } from '../api/client';
import { formatDuration, formatTime } from '../display/format';
import { stripControlSequences } from './outputSafety';
import { hasMessage, type Locale } from '../i18n';

/** The translate function of the catalogue, with its ICU parameters. */
export type Translate = (key: string, params?: Record<string, string | number>) => string;

/**
 * The sentence of a hold's cause, from the catalogue by kind and cause: a cause of the closed list
 * gets its sentence, an unknown one the sentence of its kind, and an unknown kind the cause as the
 * runtime served it (cleaned of control sequences).
 *
 * @param hold the hold whose cause is shown
 * @param translate the catalogue's translate function
 * @returns the sentence
 */
export function holdCauseText(
  hold: Pick<HoldRecord, 'kind' | 'cause'>,
  translate: Translate,
): string {
  const kind = hold.kind ?? '';
  const cause = hold.cause ?? '';
  if (kind && cause) {
    const key = `control.hold.cause.${kind}.${cause}`;
    if (hasMessage(key)) return translate(key);
  }
  if (kind) {
    const key = `control.hold.cause.${kind}`;
    if (hasMessage(key)) return translate(key);
  }
  return stripControlSequences(cause);
}

/**
 * @param hold the hold whose awaited object is shown
 * @returns the pull request number of the hold, from its address only, or `null`
 */
function awaitedNumber(hold: HoldRecord): number | null {
  const match = /\/(?:pulls?|merge_requests)\/(\d+)(?:$|[/?#])/.exec(hold.pull_request_url ?? '');
  return match ? Number.parseInt(match[1], 10) : null;
}

/**
 * The line under `Awaits` of a hold (`work-actions.adoc#holds`, `work-actions-review-texts.adoc`):
 * the design's `awaits.ci` for an awaited wait with a number, whose spans are derived from the
 * hold's `since` and `last_change` up to now, and the served figures otherwise. The record carries
 * no separate `as_of`, so the time waited counts to now.
 *
 * @param hold the hold whose awaited object is shown
 * @param translate the catalogue's translate function
 * @param locale the interface language
 * @param now the instant the line is drawn for, defaulting to the current time
 * @returns the formatted line, or `''` when the hold carries no awaited object
 */
export function awaitedText(
  hold: HoldRecord,
  translate: Translate,
  locale: Locale,
  now: number = Date.now(),
): string {
  const awaited = hold.awaited;
  if (!awaited) return '';
  const number = awaitedNumber(hold);
  const sinceMs = awaited.since ? Date.parse(awaited.since) : Number.NaN;
  const lastChangeMs = awaited.last_change ? Date.parse(awaited.last_change) : Number.NaN;
  // The cause decides which sentence the awaited line takes: a wait that runs longer than its
  // bound is the hold's cause `long_running`, not the absence of a last change.
  const cause = hold.cause === 'long_running' ? 'long_running' : 'other';
  if (
    awaited.kind === 'wait' &&
    number !== null &&
    !Number.isNaN(sinceMs) &&
    (cause === 'long_running' || !Number.isNaN(lastChangeMs))
  ) {
    const elapsed = formatDuration(Math.max(0, now - sinceMs), locale);
    const quiet = !Number.isNaN(lastChangeMs)
      ? formatDuration(Math.max(0, now - lastChangeMs), locale)
      : '';
    const expected =
      typeof awaited.duration === 'number'
        ? formatDuration(awaited.duration * 1000, locale)
        : 'none';
    return translate('control.hold.awaits.ci', { cause, number, elapsed, quiet, expected });
  }
  return translate('control.hold.awaits.value', {
    kind: stripControlSequences(awaited.kind),
    id: stripControlSequences(awaited.id),
    since: formatTime(awaited.since, 'short', locale),
    duration:
      typeof awaited.duration === 'number'
        ? formatDuration(awaited.duration * 1000, locale)
        : 'none',
    lastChange: awaited.last_change ? formatTime(awaited.last_change, 'short', locale) : 'none',
  });
}
