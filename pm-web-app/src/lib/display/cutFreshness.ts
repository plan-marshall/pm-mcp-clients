import type { EpicDecomposition } from '../api/client';

/**
 * Whether a cut that arrives may replace the one a page shows. Answers arrive in any order, so
 * the order of arrival says nothing; the cut's revision does: a cut of the same epic with a lower
 * revision is the older one and is dropped. Cuts of the same revision replace each other, as
 * their checks may differ.
 *
 * @param shown the cut the page shows, or `null` when it shows none
 * @param arrived the cut an answer brought
 * @returns `false` only when `arrived` is an older cut of the epic `shown` is of
 */
export function replacesCut(shown: EpicDecomposition | null, arrived: EpicDecomposition): boolean {
  if (shown === null) {
    return true;
  }
  return shown.epic_id !== arrived.epic_id || arrived.revision >= shown.revision;
}
