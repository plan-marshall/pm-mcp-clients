import { describe, it, expect } from 'vitest';
import { diffWords } from './wordDiff';

/**
 * @param segments the segments of a line
 * @returns the marked text of each changed segment, in order
 */
function changed(segments: Array<{ text: string; changed: boolean }>): string[] {
  return segments.filter((segment) => segment.changed).map((segment) => segment.text.trim());
}

describe('diffWords', () => {
  it('marks only the word that changed and leaves the rest plain', () => {
    const { before, after } = diffWords('a test for the websocket transport', 'a test per transport');

    expect(changed(before).join(' ')).toContain('websocket');
    expect(changed(after).join(' ')).toContain('per');
    expect(before.find((s) => s.text === 'a test ')?.changed).toBe(false);
  });

  it('marks a punctuation-only change on the punctuation', () => {
    const { before, after } = diffWords('the plan, now', 'the plan; now');

    expect(changed(before)).toEqual([',']);
    expect(changed(after)).toEqual([';']);
  });

  it('leaves a pair too large to compare word by word unmarked', () => {
    const left = Array.from({ length: 300 }, (_, i) => `w${i}`).join(' ');
    const right = Array.from({ length: 300 }, (_, i) => `x${i}`).join(' ');

    const { before, after } = diffWords(left, right);

    expect(before).toHaveLength(1);
    expect(after).toHaveLength(1);
    expect(changed(before)).toEqual([]);
    expect(changed(after)).toEqual([]);
  });
});
