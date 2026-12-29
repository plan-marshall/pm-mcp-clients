/**
 * Output safety utility for stripping ANSI escape sequences and the control or format characters a
 * wire answer can carry without showing them: whole OSC and DCS sequences, the ESC-introduced
 * two-byte and CSI sequences, the C0 and C1 controls except the horizontal tab, line feed and
 * carriage return that lay a line out, the Unicode line and paragraph separators, the bidirectional
 * controls that reorder what a reader sees, and a byte-order mark.
 *
 * A terminated OSC (`ESC ] … BEL` or `ESC \`) and DCS (`ESC P … ESC \`) are removed as one unit,
 * payload and all, and so are their 8-bit forms (`0x9D` and `0x90`, terminated by `0x9C` or BEL):
 * the text they carry is a command to the terminal, never a word of the answer. A sequence with no
 * terminator has no end to trust, so only its introducer is taken and the rest stays as text. A
 * zero-width space (U+200B), a soft hyphen (U+00AD), the word joiners U+2060–U+2064 and the tag
 * block are kept, and so are the joiners U+200C and U+200D: some scripts need them to shape a
 * word, and they reorder nothing.
 *
 * A path or a diff line comes from the project, so what is stripped here is removed before the text
 * reaches a text sink (`plan-view.adoc`, The Changes: "shown as plain text after removing every
 * control sequence"). The engine has already stripped the hidden characters of every served string,
 * so this strip is defence in depth.
 */

/**
 * @param input the text
 * @param index a position
 * @returns how many bytes the introducer at that position occupies, or `0` when none starts there
 */
function introducerLengthAt(input: string, index: number): number {
  if (input.startsWith('\x1B]', index) || input.startsWith('\x1BP', index)) {
    return 2;
  }
  const char = input[index];
  return char === '\x9D' || char === '\x90' ? 1 : 0;
}

/**
 * The length of the control string that starts at `index`, or `0` when the sequence has no
 * terminator before the next introducer.
 *
 * An OSC ends at BEL, ST (`ESC \`) or the 8-bit ST (`0x9C`); a DCS ends at ST alone, so a BEL inside
 * it is payload. A payload stops at the next introducer, so an unterminated sequence never scans the
 * rest of the answer, and one removal never creates a match for the next pass.
 *
 * @param input the text
 * @param index the position of an introducer
 * @returns the number of characters the whole sequence occupies, or `0`
 */
function controlStringLength(input: string, index: number): number {
  const isOsc = input.startsWith('\x1B]', index) || input[index] === '\x9D';
  const cursorStart = index + introducerLengthAt(input, index);
  for (let cursor = cursorStart; cursor < input.length; cursor += 1) {
    const at = input[cursor];
    if (at === '\x1B') {
      // ST ends either string; any other ESC starts a sequence of its own.
      return input[cursor + 1] === '\\' ? cursor + 2 - index : 0;
    }
    if (at === '\x9C') {
      return cursor + 1 - index;
    }
    if (at === '\x9D' || at === '\x90') {
      return 0;
    }
    if (at === '\x07' && isOsc) {
      return cursor + 1 - index;
    }
  }
  return 0;
}

/**
 * @param input the text
 * @param index a position
 * @returns the length of the CSI that starts there in this text, or `0`
 */
function csiLengthAt(input: string, index: number): number {
  if (input[index] !== '\x1B' || input[index + 1] !== '[') {
    return 0;
  }
  let cursor = index + 2;
  while (cursor < input.length && isInRange(codeAt(input, cursor), 0x30, 0x3f)) {
    cursor += 1;
  }
  while (cursor < input.length && isInRange(codeAt(input, cursor), 0x20, 0x2f)) {
    cursor += 1;
  }
  return isInRange(codeAt(input, cursor), 0x40, 0x7e) ? cursor + 1 - index : 0;
}

/**
 * @param input the text
 * @param index a position
 * @returns the length of the two-byte escape that starts there in this text, or `0`
 */
function escapesTwoByteAt(input: string, index: number): number {
  if (input[index] !== '\x1B') {
    return 0;
  }
  const next = codeAt(input, index + 1);
  // The ESC-introduced two-byte sequences of the classic set: ESC with a byte in @-Z or \-_.
  return isInRange(next, 0x40, 0x5a) || isInRange(next, 0x5c, 0x5f) ? 2 : 0;
}

/**
 * The length of the sequence that starts at `index`: a control string, a two-byte escape, a CSI, or
 * the lone ESC of a sequence that never completes.
 *
 * @param input the text
 * @param index a position
 * @returns the number of characters to take, or `0` when no sequence starts there
 */
function sequenceLengthAt(input: string, index: number): number {
  const introducer = introducerLengthAt(input, index);
  if (introducer > 0) {
    // A terminated string is taken whole; one with no terminator loses only its introducer, so its
    // payload stays as text.
    return controlStringLength(input, index) || introducer;
  }
  if (input[index] !== '\x1B') {
    return 0;
  }
  const csi = csiLengthAt(input, index);
  if (csi > 0) {
    return csi;
  }
  const twoByte = escapesTwoByteAt(input, index);
  return twoByte > 0 ? twoByte : 1;
}

/**
 * @param input the text
 * @param index a position
 * @returns the code point there, or -1 at the end of the text
 */
function codeAt(input: string, index: number): number {
  return input.codePointAt(index) ?? -1;
}

/**
 * @param value a code point
 * @param low the lowest accepted value
 * @param high the highest accepted value
 * @returns whether the value lies in the range, its end included
 */
function isInRange(value: number, low: number, high: number): boolean {
  return value >= low && value <= high;
}

/* eslint-disable no-control-regex */
/**
 * Removes what a terminal or a renderer would act on instead of showing: escape sequences, control
 * characters, line and paragraph separators, the marks that turn the direction of text, and a
 * byte-order mark. Tab, line feed and carriage return stay.
 *
 * @param input a text the runtime or a model wrote
 * @returns the text as plain characters, or `''` for none
 */
export function stripControlSequences(input?: string | null): string {
  if (!input) return '';
  // Every sequence is weighed against the ORIGINAL text in one pass, so a removal never joins two
  // halves into a sequence that was never there.
  let text = '';
  let index = 0;
  while (index < input.length) {
    const length = sequenceLengthAt(input, index);
    if (length > 0) {
      index += length;
      continue;
    }
    text += input.charAt(index);
    index += 1;
  }
  return text.replace(
    // C0 and DEL, C1, U+2028 and U+2029, the bidi marks, embeddings, overrides and isolates
    // (U+061C, U+200E, U+200F, U+202A..U+202E, U+2066..U+2069), and a byte-order mark.
    /[\x00-\x08\x0B\x0C\x0E-\x1F\x7F-\x9F\u061C\u2028\u2029\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]/g,
    '',
  );
}
