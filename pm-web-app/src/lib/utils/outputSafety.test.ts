import { describe, it, expect } from 'vitest';
import { stripControlSequences } from './outputSafety';

describe('outputSafety', () => {
  it('strips ANSI color and control codes', () => {
    const raw = '\u001B[31mError:\u001B[0m Failed with code \u0007BELL';
    expect(stripControlSequences(raw)).toBe('Error: Failed with code BELL');
  });

  it('handles null or empty string gracefully', () => {
    expect(stripControlSequences(null)).toBe('');
    expect(stripControlSequences('')).toBe('');
    expect(stripControlSequences(undefined)).toBe('');
  });

  it('preserves clean text, tabs, and newlines', () => {
    const clean = 'Line 1\n\tTabbed line 2';
    expect(stripControlSequences(clean)).toBe(clean);
  });

  it('strips C1, the line and paragraph separators, and the bidi controls a path can carry', () => {
    // The characters the wire can carry without showing them (U+0085, U+2028, the bidi
    // embeddings/overrides and isolates); the joiners stay, because some scripts shape with them.
    const raw =
      'src/\u0085File\u2028na\u2029me\u061C\u200E\u202B\u202E\u2066\u2069.ts\uFEFF and\u200C a\u200D word';
    expect(stripControlSequences(raw)).toBe('src/Filename.ts and\u200C a\u200D word');
  });

  it('removes a whole OSC 8 hyperlink, never its payload', () => {
    expect(stripControlSequences('a\u001B]8;;https://x\u0007link\u001B]8;;\u0007b')).toBe('alinkb');
  });

  it('removes a DCS sequence with its ESC \\ terminator as one unit', () => {
    expect(stripControlSequences('a\u001BP1;2|xyz\u001B\\b')).toBe('ab');
  });

  it('removes the 8-bit forms of OSC and DCS whole', () => {
    expect(stripControlSequences('a\u009D0;window title\u009Cb')).toBe('ab');
    expect(stripControlSequences('a\u0090q\u009Cb')).toBe('ab');
  });

  it('ends an ESC-introduced OSC at the 8-bit string terminator', () => {
    // The 8-bit ST (U+009C) ends an OSC as the BEL does, so the payload stays text.
    expect(stripControlSequences('a\u001B]0;title\u009Cvisible\u0007b')).toBe('avisibleb');
  });

  it('stops an unterminated payload at the next introducer, never rescanning to the end', () => {
    // Each introducer starts its own scan, so an unterminated one keeps its payload and the next,
    // terminated one is removed whole.
    expect(stripControlSequences('a\u009Dx\u009Dy\u0007b')).toBe('axb');
  });

  it('keeps a BEL inside a DCS payload, which only its string terminator ends', () => {
    expect(stripControlSequences('a\u001BPq\u0007zz\u001B\\b')).toBe('ab');
    expect(stripControlSequences('a\u0090q\u0007zz\u009Cb')).toBe('ab');
  });

  it('never lets one removal create a match for the next', () => {
    // The DCS was unterminated when the OSC began, so its introducer is taken and its text stays,
    // even though removing the OSC would otherwise leave a joinable `ESC P … ESC \`.
    expect(stripControlSequences('a\u001BPx\u001B]y\u0007z\u001B\\b')).toBe('axzb');
    // The CSI is judged on the original text: removing the OSC between `ESC [3` and `1m` must not
    // assemble a sequence that was never there.
    expect(stripControlSequences('a\u001B[3\u001B]x\u00071mb')).toBe('a[31mb');
  });
});
