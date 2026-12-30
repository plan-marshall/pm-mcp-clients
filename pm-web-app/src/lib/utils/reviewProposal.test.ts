import { describe, expect, it } from 'vitest';
import type { ReviewItem, ReviewResource } from '../api/client';
import {
  hasKnownProposal,
  hasProposalToAnswer,
  instructionOpener,
  isDecidedByItsProposal,
  proposalsAsSeen,
} from './reviewProposal';

function item(kind: string | null): ReviewItem {
  return {
    item_id: 'F-0001',
    register: 'findings',
    statement: '',
    rules: [],
    origin: '',
    trust: 'trusted',
    disposition: 'open',
    version: 'sha256:1',
    proposal: kind === null ? null : { kind, rationale: 'covered by F-0002' },
  };
}

describe('the proposal of a review item', () => {
  it.each([
    ['keep', true, true],
    ['drop', true, true],
    ['move_to_watches', true, false],
    ['promote', true, false],
    ['merge', false, false],
    [null, false, false],
  ] as const)('%s is answered: %s, and decides the item: %s', (kind, answered, decided) => {
    expect(hasProposalToAnswer(item(kind))).toBe(answered);
    expect(isDecidedByItsProposal(item(kind))).toBe(decided);
  });

  it.each([undefined, null, '', '  '])(
    'is not answered without the version it was seen at (%o)',
    (version) => {
      expect(hasProposalToAnswer({ ...item('keep'), version })).toBe(false);
      expect(isDecidedByItsProposal({ ...item('keep'), version })).toBe(false);
    },
  );

  it('is sent as it was seen, for every undecided item that has one', () => {
    const decided = { ...item('keep'), item_id: 'F-0002', disposition: 'kept' };
    const review = { items: [item('promote'), decided, item('merge')] } as ReviewResource;

    expect(proposalsAsSeen(review)).toEqual([
      {
        item_id: 'F-0001',
        proposal: { kind: 'promote', rationale: 'covered by F-0002' },
        version: 'sha256:1',
      },
    ]);
  });

  it('is read by the disposition of its item, never by a member state', () => {
    const open = { ...item('keep'), item_id: 'F-0003', state: 'kept' } as ReviewItem;
    const decided = { ...item('keep'), item_id: 'F-0004', disposition: 'kept', state: 'open' } as ReviewItem;
    const review = { items: [open, decided] } as ReviewResource;

    expect(proposalsAsSeen(review).map((seen) => seen.item_id)).toEqual(['F-0003']);
  });

  it('is known only for the kinds of the contract', () => {
    expect(
      ['keep', 'drop', 'promote', 'move_to_watches'].map((kind) => hasKnownProposal(item(kind))),
    ).toEqual([true, true, true, true]);
    expect(hasKnownProposal(item('merge'))).toBe(false);
    expect(hasKnownProposal(item(null))).toBe(false);
  });

  it.each([undefined, '', '  '])('counts as none without its reason (%o)', (rationale) => {
    const unreasoned: ReviewItem[] = ['drop', 'promote'].map((kind) => ({
      ...item(kind),
      proposal: { kind, rationale: rationale as string },
    }));
    expect(unreasoned.map(hasKnownProposal)).toEqual([false, false]);
    expect(unreasoned.map(hasProposalToAnswer)).toEqual([false, false]);
  });
});

describe('the act that opens an instruction', () => {
  it.each([
    ['item', false, 'edit'],
    ['confirm-plan', false, 'edit'],
    ['read-back', true, 'instruct_again'],
    ['read-back-plan', true, 'instruct_again'],
    ['instruct', false, null],
    ['instruct-plan', false, null],
  ] as const)('in the state %s, read back: %s, is %s', (state, readBack, opener) => {
    const review = { state, read_back: readBack ? { kind: 'rules' } : null } as ReviewResource;

    expect(instructionOpener(review)).toBe(opener);
  });
});
