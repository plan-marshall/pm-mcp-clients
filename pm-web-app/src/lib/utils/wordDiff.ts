/**
 * The changed words within a pair of replaced lines, as the proposal diff marks them.
 *
 * The lines are split into words and the whitespace between them, so a mark never swallows the
 * spaces that keep the line readable. Unchanged words stay plain; a word on either side of an edit is
 * marked on its own side only.
 */

/** One piece of a line: its text and whether this line changed it. */
export interface WordSegment {
  text: string;
  changed: boolean;
}

/** The safety bound above which two lines are shown unmarked rather than diffed word by word. */
const WORD_DIFF_BOUND = 40_000;

/**
 * Splits a line into words and the whitespace runs between them.
 *
 * @param line the line to split
 * @returns the tokens in order
 */
function tokensOf(line: string): string[] {
  return line.split(/(\s+|[.,;:!?()[\]{}"“”„'’—–-]+)/).filter((token) => token.length > 0);
}

/**
 * The longest common subsequence of two token arrays, as a table of matches.
 *
 * @param left the tokens before
 * @param right the tokens after
 * @returns a `(left.length + 1) x (right.length + 1)` match-count table
 */
function lcsTable(left: string[], right: string[]): Uint32Array {
  const rows = left.length;
  const columns = right.length;
  const table = new Uint32Array((rows + 1) * (columns + 1));
  const at = (row: number, column: number): number => row * (columns + 1) + column;
  for (let row = rows - 1; row >= 0; row--) {
    for (let column = columns - 1; column >= 0; column--) {
      table[at(row, column)] =
        left[row] === right[column]
          ? table[at(row + 1, column + 1)] + 1
          : Math.max(table[at(row + 1, column)], table[at(row, column + 1)]);
    }
  }
  return table;
}

/**
 * Marks the words that differ between a removed line and its replacement.
 *
 * A pair too large to compare word by word is shown unmarked: the line-level `−` and `+` still carry
 * the change, and an unbounded table on a pasted file is the allocation the line diff already avoids.
 *
 * @param before the removed line
 * @param after the added line
 * @returns the segments of both lines, each word marked where it differs
 */
export function diffWords(
  before: string,
  after: string,
): { before: WordSegment[]; after: WordSegment[] } {
  const left = tokensOf(before);
  const right = tokensOf(after);
  if (left.length * right.length > WORD_DIFF_BOUND) {
    return {
      before: [{ text: before, changed: false }],
      after: [{ text: after, changed: false }],
    };
  }

  const table = lcsTable(left, right);
  const at = (row: number, column: number): number => row * (right.length + 1) + column;
  const leftChanged = new Array<boolean>(left.length).fill(false);
  const rightChanged = new Array<boolean>(right.length).fill(false);

  let row = 0;
  let column = 0;
  while (row < left.length && column < right.length) {
    if (left[row] === right[column]) {
      row++;
      column++;
    } else if (table[at(row + 1, column)] >= table[at(row, column + 1)]) {
      leftChanged[row] = true;
      row++;
    } else {
      rightChanged[column] = true;
      column++;
    }
  }
  while (row < left.length) {
    leftChanged[row] = true;
    row++;
  }
  while (column < right.length) {
    rightChanged[column] = true;
    column++;
  }

  return {
    before: mergeRuns(left, leftChanged),
    after: mergeRuns(right, rightChanged),
  };
}

/**
 * Joins adjacent tokens of the same state into one segment.
 *
 * @param tokens the tokens of a line
 * @param changed which tokens changed
 * @returns the merged segments in order
 */
function mergeRuns(tokens: string[], changed: boolean[]): WordSegment[] {
  const segments: WordSegment[] = [];
  for (let index = 0; index < tokens.length; index++) {
    const last = segments[segments.length - 1];
    if (last && last.changed === changed[index]) {
      last.text += tokens[index];
    } else {
      segments.push({ text: tokens[index], changed: changed[index] });
    }
  }
  return segments;
}
