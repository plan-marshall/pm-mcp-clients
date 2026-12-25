import { describe, expect, it } from 'vitest';
import type { ReviewItem } from '../api/client';
import { acceptedAct, hasKnownProposal, isProposedForAPlan } from './reviewProposal';

function item(kind: string | null): ReviewItem {
  return {
    item_id: 'F-0001',
    register: 'findings',
    statement: '',
    rules: [],
    origin: '',
    trust: 'trusted',
    state: 'open',
    proposal: kind === null ? null : { kind, rationale: 'covered by F-0002' },
  };
}

describe('the proposal of a review item', () => {
  it.each([
    ['keep', 'findings', { act: 'keep', as: 'finding' }],
    ['keep', 'watches', { act: 'keep', as: 'watch' }],
    ['move_to_watches', 'findings', { act: 'keep', as: 'watch' }],
    ['move_to_watches', 'watches', null],
    ['drop', 'watches', { act: 'drop', reason: 'covered by F-0002' }],
    ['promote', 'findings', null],
    ['merge', 'findings', null],
    [null, 'findings', null],
  ] as const)('%s in the %s stands for %o', (kind, register, act) => {
    expect(acceptedAct(item(kind), register)).toEqual(act);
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
    expect(unreasoned.map(isProposedForAPlan)).toEqual([false, false]);
    expect(acceptedAct(unreasoned[0], 'findings')).toBeNull();
  });

  it('is for a plan only where a plan is proposed', () => {
    expect(isProposedForAPlan(item('promote'))).toBe(true);
    expect(isProposedForAPlan(item('keep'))).toBe(false);
  });
});
