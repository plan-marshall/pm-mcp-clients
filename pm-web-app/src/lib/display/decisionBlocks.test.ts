import { describe, it, expect } from 'vitest';
import { blockWordText } from './decisionBlocks';
import type { Translate } from './index';

/**
 * The one mapping from a wire `blocks` value to the decision's words (`needs-and-find.adoc`, What It
 * Blocks): every value of the vocabulary has its word, and an absent, blank or unknown value shows
 * the client's unknown word instead of failing the list.
 */

/** @returns the catalogue key the mapping chose, so a test reads the word it asked for */
const translate: Translate = (key) => key;

/** The values of the vocabulary and the key each one words itself through. */
const VOCABULARY: ReadonlyArray<readonly [string, string]> = [
  ['plan', 'decision.blocks.plan'],
  ['epic', 'decision.blocks.epic'],
  ['setup', 'decision.blocks.setup'],
  ['entry', 'decision.blocks.entry'],
  ['task', 'decision.blocks.task'],
  ['nothing', 'decision.blocks.none'],
];

/** The values that name no work: a value outside the vocabulary and an absent or blank one. */
const UNWORDED: ReadonlyArray<string | null | undefined> = [
  'landing-train',
  'constructor',
  '',
  '   ',
  undefined,
  null,
];

describe('blockWordText', () => {
  it.each(VOCABULARY)('words %s with its own key', (wire, key) => {
    expect(blockWordText(wire, translate)).toBe(key);
  });

  it.each(UNWORDED)('gives the unknown word for %s', (wire) => {
    expect(blockWordText(wire, translate)).toBe('common.unknown');
  });

  it('does not throw for no value at all', () => {
    expect(() => blockWordText(undefined, translate)).not.toThrow();
  });
});
