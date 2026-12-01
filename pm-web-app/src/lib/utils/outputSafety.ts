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

/* eslint-disable no-control-regex */
export function stripControlSequences(input?: string | null): string {
  if (!input) return '';
  return input
    // OSC and DCS as one unit, in their ESC-introduced and 8-bit forms, each rule simple enough to
    // read on its own, and all of them before the single-byte rule takes an introducer and leaves
    // its payload as text. A payload stops at the next introducer and at either string terminator,
    // so an unterminated sequence keeps its text without a scan to the end of the answer.
    .replace(/\x1B\][^\x07\x1B\x9C\x90\x9D]*(?:\x07|\x1B\\|\x9C)/g, '')
    .replace(/\x9D[^\x07\x1B\x9C\x90\x9D]*(?:\x07|\x1B\\|\x9C)/g, '')
    .replace(/\x1BP[^\x07\x1B\x9C\x90\x9D]*(?:\x1B\\|\x9C)/g, '')
    .replace(/\x90[^\x07\x1B\x9C\x90\x9D]*(?:\x1B\\|\x9C|\x07)/g, '')
    .replace(/\x1B(?:[@-Z\\-_]|\[[0-?]*[ -/]*[@-~])/g, '')
    .replace(
      // C0 and DEL, C1, U+2028 and U+2029, the bidi marks, embeddings, overrides and isolates
      // (U+061C, U+200E, U+200F, U+202A..U+202E, U+2066..U+2069), and a byte-order mark.
      /[\x00-\x08\x0B\x0C\x0E-\x1F\x7F-\x9F\u061C\u2028\u2029\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]/g,
      '',
    );
}
