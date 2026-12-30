/**
 * The field of the form for a harness that is not listed (`harness.add`) a finding of its
 * verification leads back to (`harness.verify-profile`; onboarding.adoc, Add a Harness That Is Not
 * Listed: "its fix is a link to that field").
 *
 * The verification's screen names the field before it takes the link that returns to the form, and
 * the form takes it once when it is drawn. The two screens never stand at the same time, and the
 * runtime carries no such member, so the word is kept here for that one step.
 */

/** The fields of the form, by the member the link `submit` carries them as. */
export const HARNESS_ADD_FIELDS = [
  'executable',
  'name',
  'client_id',
  'start_from',
  'arguments',
  'mcp_config',
  'output',
  'usage',
  'version_probe',
] as const;

/** One field of the form. */
export type HarnessAddField = (typeof HARNESS_ADD_FIELDS)[number];

let asked: HarnessAddField | null = null;

/**
 * @param field a member a finding names
 * @returns whether the form has a field of that name
 */
export function isHarnessAddField(field: unknown): field is HarnessAddField {
  return typeof field === 'string' && (HARNESS_ADD_FIELDS as readonly string[]).includes(field);
}

/**
 * Names the field the form shall open at.
 *
 * @param field the field a finding concerns
 */
export function askForHarnessAddField(field: HarnessAddField): void {
  asked = field;
}

/**
 * @returns the field that was asked for, once; `null` where none was
 */
export function takeAskedHarnessAddField(): HarnessAddField | null {
  const field = asked;
  asked = null;
  return field;
}

/**
 * Forgets the field that was asked for: the step back to the form was refused, so the form that
 * opens later, by another way, starts at its head.
 */
export function dropAskedHarnessAddField(): void {
  asked = null;
}

/** What was typed into the form, by field. */
export type HarnessAddDraft = Partial<Record<HarnessAddField, string>>;

let kept: HarnessAddDraft | null = null;

/**
 * Keeps what was typed into the form while its harness is verified: the way back from the
 * verification (`edit`) opens the form with it, where the runtime serves the form's own proposal.
 *
 * @param draft what was typed
 */
export function keepHarnessAddDraft(draft: HarnessAddDraft): void {
  kept = { ...draft };
}

/**
 * @returns what was typed into the form before its verification; empty where nothing is kept
 */
export function keptHarnessAddDraft(): HarnessAddDraft {
  return kept ? { ...kept } : {};
}

/**
 * Forgets what was typed: the harness was added, or the form was left for the choice of the
 * harnesses.
 */
export function dropHarnessAddDraft(): void {
  kept = null;
}
