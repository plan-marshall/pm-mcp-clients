/**
 * What the planning role proposes for an item of a review, and what _Accept the remaining_ does with
 * it (work-actions.adoc § #review).
 */

import type { ReviewItem } from '../api/client';

/** The closed set of the kinds; one of another name counts as no proposal. */
const KINDS = ['keep', 'drop', 'promote', 'move_to_watches'];

/** An item's proposal where it is of a known kind and says why; one without its reason is none. */
function knownProposal(item: ReviewItem): ReviewItem['proposal'] {
  const proposal = item.proposal;
  return proposal && KINDS.includes(proposal.kind) && proposal.rationale?.trim() ? proposal : null;
}

/** An act that decides an item: kept in or moved to a register, or dropped with a reason. */
export type AcceptedAct =
  { act: 'keep'; as: 'finding' | 'watch' } | { act: 'drop'; reason: string };

/** @param item an item @returns whether it has a proposal this app knows */
export function hasKnownProposal(item: ReviewItem): boolean {
  return knownProposal(item) !== null;
}

/** @param item an item @returns whether a plan is proposed for it, whose draft is read first */
export function isProposedForAPlan(item: ReviewItem): boolean {
  return knownProposal(item)?.kind === 'promote';
}

/**
 * @param item an item not decided yet
 * @param register the register under review
 * @returns the act its proposal stands for, or `null` where the item stays open: a plan is proposed
 *     for it, it has no proposal this app knows, or it is a watch proposed for the watches
 */
export function acceptedAct(
  item: ReviewItem,
  register: 'findings' | 'watches',
): AcceptedAct | null {
  const proposal = knownProposal(item);
  switch (proposal?.kind) {
    case 'keep':
      return { act: 'keep', as: register === 'findings' ? 'finding' : 'watch' };
    case 'move_to_watches':
      return register === 'findings' ? { act: 'keep', as: 'watch' } : null;
    case 'drop':
      return { act: 'drop', reason: proposal.rationale };
    default:
      return null;
  }
}
