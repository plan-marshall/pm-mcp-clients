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

/**
 * What a page does with a cut an answer brought: show it in place of the one it shows, drop it, or
 * keep the one it shows and read the cut again.
 */
export type CutVerdict = 'replace' | 'drop' | 'read-again';

/** The order of the answers, of reads and acts alike, that bring cuts to one page. */
export interface CutOrder {
  /**
   * Marks a request, a read or an act, when it is sent.
   *
   * @returns the mark to hand to {@link CutOrder.judge} with the cut the request's answer brings
   */
  sent(): number;
  /**
   * Judges the cut an answer brought. A verdict `replace` records the cut as the shown one, so the
   * caller must show it.
   *
   * @param shown the cut the page shows, or `null` when it shows none
   * @param arrived the cut the answer brought
   * @param sentMark the mark the request took when it was sent
   * @returns `replace`, `drop`, or `read-again` where the two answers are not ordered
   */
  judge(shown: EpicDecomposition | null, arrived: EpicDecomposition, sentMark: number): CutVerdict;
}

/**
 * The order of the answers that bring cuts to one page. A revision orders two cuts of one epic
 * ({@link replacesCut}); two cuts of one revision, which an instruction and a check both leave as
 * it is, are ordered only where one request was sent after the other's answer had arrived: that
 * answer is the later one. Two requests that were under way together are not ordered by anything
 * the page knows, neither by which was sent last nor by which answered last, so the page keeps
 * what it shows and reads the cut again; that read is sent after both and is the later one.
 *
 * One order serves one page: every read and every act of the page that brings a cut takes its
 * mark from it, and a cut that is shown without a verdict of it is unknown to it.
 *
 * @returns a new order, which has seen no answer
 */
export function createCutOrder(): CutOrder {
  let clock = 0;
  /** The time the shown cut arrived at: a request sent before it was under way with its request. */
  let shownSince = 0;
  return {
    sent(): number {
      clock += 1;
      return clock;
    },
    judge(shown, arrived, sentMark): CutVerdict {
      if (!replacesCut(shown, arrived)) {
        return 'drop';
      }
      const sameRevision =
        shown?.epic_id === arrived.epic_id && shown.revision === arrived.revision;
      if (sameRevision && sentMark < shownSince) {
        return 'read-again';
      }
      clock += 1;
      shownSince = clock;
      return 'replace';
    },
  };
}
