import type { IdentityMarkRecord } from '../api/client';
import {
  isIdentityHue,
  isIdentityTone,
  type EpicMarkData,
  type IdentityHue,
  type IdentityTone,
  type Mark,
} from '../components/ProjectMark.svelte';
import { isIdentityGlyphId } from '../icons/identity/identityIcons';

/**
 * The one place that turns the identity mark of the wire (`IdentityMarkRecord`: letters, a colour
 * name and, for a project, a glyph name) into what the mark components draw, and back.
 *
 * No view derives a mark: the proposal and the uniqueness are the runtime's, relative to the other
 * active projects of the machine. A record without a mark, and a mark whose letters, colour or
 * glyph this client does not know, answer `null` here, and the place then draws the kind icon as
 * it did before marks existed.
 */

/** The grammar of the two letters on the wire: an upper-case letter, then a letter or a digit. */
const LETTERS = /^[A-Z][A-Z0-9]$/;

/** The wire form of an epic's tone of its project's hue. */
const TONE = /^tone:([1-6])$/;

/** An epic's mark together with the project's mark that is the tile behind it. */
export interface EpicIdentity {
  /** The epic's own mark: its letters and its tone or chosen hue. */
  mark: EpicMarkData;
  /** The project's mark, whose colour the back tile takes. */
  project: Mark;
}

/**
 * @param letters a candidate pair of letters
 * @returns whether it follows the wire grammar of a mark's letters
 */
export function isMarkLetters(letters: unknown): letters is string {
  return typeof letters === 'string' && LETTERS.test(letters);
}

/**
 * Reads a project's mark from the wire.
 *
 * @param record the `mark` (or `project_mark`) member of a record, or nothing
 * @returns the mark the components draw, or `null` when the record carries none this client knows
 */
export function projectMarkOf(record: IdentityMarkRecord | null | undefined): Mark | null {
  if (!record || typeof record !== 'object') return null;
  if (!isMarkLetters(record.letters) || !isIdentityHue(record.colour)) return null;
  const glyph = record.glyph;
  if (glyph === undefined || glyph === null) {
    return { hue: record.colour, letters: record.letters };
  }
  return isIdentityGlyphId(glyph) ? { hue: record.colour, letters: record.letters, glyph } : null;
}

/**
 * Reads an epic's mark from the wire. The tile behind an epic's tile is always its project's, so an
 * epic whose project carries no mark has none to draw either.
 *
 * @param record the epic's `mark` (or `epic_mark`) member, or nothing
 * @param project the mark of the epic's project, from the same or the enclosing record
 * @returns the two marks the stack is drawn from, or `null` when either is missing or unknown
 */
export function epicMarkOf(
  record: IdentityMarkRecord | null | undefined,
  project: IdentityMarkRecord | null | undefined,
): EpicIdentity | null {
  const back = projectMarkOf(project);
  if (!back || !record || typeof record !== 'object') return null;
  // An epic's mark holds letters and a colour; a glyph on it is no value of the contract.
  if (!isMarkLetters(record.letters) || (record.glyph !== undefined && record.glyph !== null)) {
    return null;
  }
  const tone = toneOf(record.colour);
  if (tone !== null) {
    return { mark: { hue: back.hue, letters: record.letters, tone }, project: back };
  }
  return isIdentityHue(record.colour)
    ? { mark: { hue: record.colour, letters: record.letters }, project: back }
    : null;
}

/**
 * @param colour a colour name of the wire
 * @returns the tone it names, or `null` when it is no `tone:<n>` of the six
 */
export function toneOf(colour: unknown): IdentityTone | null {
  const match = typeof colour === 'string' ? TONE.exec(colour) : null;
  const tone = match ? Number(match[1]) : null;
  return isIdentityTone(tone) ? tone : null;
}

/**
 * @param tone a tone of the project's hue
 * @returns its colour name on the wire
 */
export function toneColour(tone: IdentityTone): string {
  return `tone:${tone}`;
}

/**
 * Writes a project's chosen mark as the wire carries it.
 *
 * @param mark the mark the operator chose
 * @returns the record a request sends
 */
export function projectMarkRecord(mark: Mark): IdentityMarkRecord {
  return mark.glyph
    ? { letters: mark.letters, colour: mark.hue, glyph: mark.glyph }
    : { letters: mark.letters, colour: mark.hue };
}

/**
 * Writes an epic's chosen mark as the wire carries it: a tone of the project's hue, or a hue of its
 * own.
 *
 * @param letters the epic's two letters
 * @param colour the tone or the hue the operator chose
 * @returns the record a request sends
 */
export function epicMarkRecord(
  letters: string,
  colour: IdentityTone | IdentityHue,
): IdentityMarkRecord {
  return { letters, colour: typeof colour === 'number' ? toneColour(colour) : colour };
}

/**
 * The marks a project's mark stands beside: those of the other active projects of the machine.
 *
 * @param projects the enrolled projects, as the explorer lists them
 * @param ownId the project the mark is chosen for
 * @returns the marks of the others that are not released and hold one, in the list's order
 */
export function otherProjectMarks(
  projects: readonly {
    project_id: string;
    is_released?: boolean;
    mark?: IdentityMarkRecord | null;
  }[],
  ownId: string,
): IdentityMarkRecord[] {
  return projects
    .filter((other) => other.project_id !== ownId && !other.is_released)
    .flatMap((other) => (other.mark ? [other.mark] : []));
}

/**
 * @param one a mark of the wire, or none
 * @param other another one
 * @returns whether both name the same letters, colour and glyph, or both are none
 */
export function sameMark(
  one: IdentityMarkRecord | null | undefined,
  other: IdentityMarkRecord | null | undefined,
): boolean {
  if (!one || !other) return !one && !other;
  return (
    one.letters === other.letters &&
    one.colour === other.colour &&
    (one.glyph ?? null) === (other.glyph ?? null)
  );
}
