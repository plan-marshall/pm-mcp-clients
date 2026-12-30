/**
 * What the planning role proposes for an item of a review, and what _Accept the remaining_ does with
 * it (work-actions.adoc § #review).
 */

import {
  REVIEW_PROPOSAL_KINDS,
  type ReviewItem,
  type ReviewItemAction,
  type ReviewResource,
  type SeenProposal,
} from '../api/client';

/** The closed set of the kinds; one of another name counts as no proposal. */
const KINDS: ReadonlySet<string> = new Set(REVIEW_PROPOSAL_KINDS);

/** An item's proposal where it is of a known kind and says why; one without its reason is none. */
function knownProposal(item: ReviewItem): ReviewItem['proposal'] {
  const proposal = item.proposal;
  return proposal && KINDS.has(proposal.kind) && proposal.rationale?.trim() ? proposal : null;
}

/** @param item an item @returns whether it has a proposal this app knows */
export function hasKnownProposal(item: ReviewItem): boolean {
  return knownProposal(item) !== null;
}

/**
 * @param item an item
 * @returns whether _Accept the remaining_ answers its proposal: this app knows it, and the item names
 *     the version it was seen at
 */
export function hasProposalToAnswer(item: ReviewItem): boolean {
  return hasKnownProposal(item) && Boolean(item.version?.trim());
}

/**
 * @param item an item
 * @returns whether accepting its proposal decides it. One proposed for a plan or for the watches
 *     stays open, since it needs a drafted plan or a trigger first.
 */
export function isDecidedByItsProposal(item: ReviewItem): boolean {
  return hasProposalToAnswer(item) && ['keep', 'drop'].includes(item.proposal?.kind ?? '');
}

/** @param review a review @returns every undecided item with a proposal, as the operator sees it */
export function proposalsAsSeen(review: ReviewResource): SeenProposal[] {
  return review.items.flatMap((item) =>
    item.disposition === 'open' && hasProposalToAnswer(item) && item.proposal && item.version
      ? [{ item_id: item.item_id, proposal: item.proposal, version: item.version }]
      : [],
  );
}

/**
 * The act that opens an instruction in the state the review stands in: what a read-back proposed is
 * instructed again, anything else is edited, and an instruction already open needs none.
 *
 * @param review the review
 * @returns the act to send before `instruct`, or `null` for none
 */
export function instructionOpener(review: ReviewResource): ReviewItemAction | null {
  if (review.state === 'instruct' || review.state === 'instruct-plan') return null;
  return review.read_back ? 'instruct_again' : 'edit';
}
