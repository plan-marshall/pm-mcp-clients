import type { HoldRecord } from '../api/client';
import { formatDuration, formatTime } from '../display/format';
import { stripControlSequences } from './outputSafety';
import type { Locale } from '../i18n';

/** The translate function of the catalogue, with its ICU parameters. */
export type Translate = (key: string, params?: Record<string, string | number>) => string;

/**
 * @param hold the hold whose awaited object is shown
 * @returns the pull request number of the hold, from its link or from the awaited id, or `null`
 */
function awaitedNumber(hold: HoldRecord): number | null {
  const fromUrl = /\/(?:pull|merge_requests)\/(\d+)(?:$|[/?#])/.exec(hold.pull_request_url ?? '');
  if (fromUrl) return Number.parseInt(fromUrl[1], 10);
  const fromId = /(\d+)/.exec(hold.awaited?.id ?? '');
  return fromId ? Number.parseInt(fromId[1], 10) : null;
}

/**
 * The line under `Awaits` of a hold (`work-actions.adoc#holds`, `work-actions-review-texts.adoc`):
 * the design's `awaits.ci` for an awaited wait with a number, whose spans are derived from the
 * hold's `since`, and the served figures otherwise. The record carries no separate `as_of`, so the
 * hold's `since` is the reference instant.
 *
 * @param hold the hold whose awaited object is shown
 * @param translate the catalogue's translate function
 * @param locale the interface language
 * @returns the formatted line, or `''` when the hold carries no awaited object
 */
export function awaitedText(hold: HoldRecord, translate: Translate, locale: Locale): string {
  const awaited = hold.awaited;
  if (!awaited) return '';
  const number = awaitedNumber(hold);
  const reference = hold.since ? Date.parse(hold.since) : Number.NaN;
  if (
    awaited.kind === 'wait' &&
    number !== null &&
    !Number.isNaN(reference) &&
    !Number.isNaN(Date.parse(awaited.since))
  ) {
    const cause = awaited.last_change ? 'other' : 'long_running';
    const elapsed = formatDuration(Math.max(0, reference - Date.parse(awaited.since)), locale);
    const quiet =
      awaited.last_change && !Number.isNaN(Date.parse(awaited.last_change))
        ? formatDuration(Math.max(0, reference - Date.parse(awaited.last_change)), locale)
        : '';
    const expected =
      typeof awaited.duration === 'number' ? formatDuration(awaited.duration * 1000, locale) : '';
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
