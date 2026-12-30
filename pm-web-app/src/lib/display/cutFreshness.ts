import type { EpicDecomposition } from '../api/client';
import { isDroppedPlan, isLockedPlan } from './decompositionPlans';

/**
 * Whether two cuts hold the same plans: the same workstreams in the same order, each with the same
 * plans, and each plan with what a person reads of it: title, objective, surface, dependencies,
 * and whether it is dropped or locked, which its card says. The state of the cut, the findings and
 * the revision are left out, because a check rebuilds them without changing what was cut; a
 * plan's other change marks (`unchanged`, `changed`, `new`) are left out as well, because they
 * say how the plan came to be as it reads, not what it is. A page that commits on a person's word
 * compares the cut it showed at that word with the cut the check brought.
 *
 * @param shown the cut the person saw
 * @param checked the cut an answer brought
 * @returns `true` when nothing a person reads of the plans differs
 */
export function sameCutPlans(shown: EpicDecomposition, checked: EpicDecomposition): boolean {
  return shown.epic_id === checked.epic_id && plansOf(shown) === plansOf(checked);
}

/**
 * Whether an agreement stands: the draft the person agreed to is the draft that was checked, and
 * the draft the page shows now is that one too. A page commits on a person's word only then
 * (`starting-work.adoc#decomposition`). The page may show another answer than the check's own, a
 * read that answered while the check was under way: nothing orders the two, so only their plans
 * say whether the agreement is still about what is on screen. A draft of a later revision than the
 * checked one was not checked, whatever its plans read.
 *
 * @param agreedTo the draft the page showed at the click
 * @param checked the draft the check of the agreement brought
 * @param shown the draft the page shows once the check was answered, or `null` where it shows none
 * @returns `true` where the three hold the same plans and the shown draft is not a later revision
 */
export function agreedCutStands(
  agreedTo: EpicDecomposition,
  checked: EpicDecomposition,
  shown: EpicDecomposition | null,
): boolean {
  return (
    shown !== null &&
    shown.revision <= checked.revision &&
    sameCutPlans(agreedTo, checked) &&
    sameCutPlans(shown, checked)
  );
}

/** @returns what a person reads of the cut's plans, in one comparable text */
function plansOf(cut: EpicDecomposition): string {
  return JSON.stringify(
    cut.workstreams.map((workstream) => [
      workstream.id,
      workstream.name,
      workstream.description ?? '',
      workstream.staged_plans.map((plan) => [
        plan.plan_id,
        plan.title,
        plan.objective ?? '',
        plan.expected_surface,
        plan.dependencies,
        isDroppedPlan(plan),
        isLockedPlan(plan),
      ]),
    ]),
  );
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
 * The order of the answers that bring cuts to one page. Answers arrive in any order, so the order
 * of arrival says nothing; the cut's revision does: a cut of the same epic with a lower revision
 * is the older one and is dropped, and a cut of another epic or where the page shows none comes
 * in. Two cuts of one revision, which an instruction and a check both leave as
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
      const sameEpic = shown?.epic_id === arrived.epic_id;
      if (sameEpic && arrived.revision < shown.revision) {
        return 'drop';
      }
      if (sameEpic && arrived.revision === shown.revision && sentMark < shownSince) {
        return 'read-again';
      }
      clock += 1;
      shownSince = clock;
      return 'replace';
    },
  };
}
