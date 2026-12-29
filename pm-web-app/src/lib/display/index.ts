import { get } from 'svelte/store';
import { hasMessage, t } from '../i18n';

/**
 * The display layer of CC-P-01: the one place a view turns a value the API enumerates into the
 * words the operator reads.
 *
 * The words come from the shared vocabulary of the catalogue (`state.<kind>.<value>`,
 * `unit.<id>`), so no view prints a wire value: a value the layer does not name reads as the
 * unknown word instead of the raw enum, and an error code reads as its title, cause and fix.
 */

/** The enumerated kinds the shared vocabulary carries a word for each value of. */
export type StateKind =
  | 'plan'
  | 'epic'
  | 'project'
  | 'task'
  | 'worker'
  | 'model'
  | 'landing'
  | 'cleanup'
  | 'decision'
  | 'gate'
  | 'signal'
  | 'action'
  | 'change_map'
  | 'node_kind';

/** The word every value the layer does not name reads as. */
const STATE_UNKNOWN_KEY = 'state.unknown';

/** The word every unit the layer does not name reads as. */
const UNIT_UNKNOWN_KEY = 'unit.unknown';

/** A catalogue look-up, as `$t` hands one to a template. */
export type Translate = (key: string, params?: Record<string, string | number>) => string;

/**
 * @param translate the look-up a template passed, or `null` outside a template
 * @returns the look-up to read, the store's own when none was passed
 */
function translator(translate?: Translate): Translate {
  return translate ?? get(t);
}

/**
 * @param key the key of a word
 * @param fallbackKey the key its absence reads as
 * @param translate the catalogue look-up
 * @returns the word, or the fallback word when the catalogue does not carry the key
 */
function word(key: string, fallbackKey: string, translate: Translate): string {
  return translate(hasMessage(key) ? key : fallbackKey);
}

/**
 * Names one value of an enumerated field.
 *
 * a value the catalogue does not name reads as the unknown word: a raw wire value never reaches
 * the operator, whether it is new to the client or misspelled by the runtime.
 *
 * @param kind the enumerated kind of the value
 * @param value the wire value the resource carries
 * @param translate the catalogue look-up a template passes (`$t`), so the label follows a locale
 *   switch: a template expression re-runs only on the dependencies it reads itself, and `get(t)`
 *   inside this module is not one of them
 * @returns the word the operator reads
 */
export function displayState(
  kind: StateKind,
  value: string | null | undefined,
  translate?: Translate,
): string {
  const lookup = translator(translate);
  const normalized = (value ?? '').trim().toLowerCase();
  if (!normalized) {
    return lookup(STATE_UNKNOWN_KEY);
  }
  return word(`state.${kind}.${normalized}`, STATE_UNKNOWN_KEY, lookup);
}

/**
 * Names why the process left a part out of the plan, through `plan.prune.<reason>`.
 *
 * The catalogue is the one list of the reasons it names (`PruneReason` carries the wire values): a
 * reason the catalogue has no word for, or none, reads as the unknown word, so a raw reason never
 * reaches the operator and no second list has to follow the runtime's.
 *
 * @param reason the prune reason the node carries
 * @param translate the catalogue look-up a template passes (`$t`)
 * @returns the reason's word
 */
export function displayPruneReason(
  reason: string | null | undefined,
  translate?: Translate,
): string {
  const lookup = translator(translate);
  const normalized = (reason ?? '').trim().toLowerCase();
  if (!normalized) {
    return lookup(STATE_UNKNOWN_KEY);
  }
  return word(`plan.prune.${normalized}`, STATE_UNKNOWN_KEY, lookup);
}

/** The three texts of an error, as the operator reads them. */
export interface DisplayErrorText {
  /** What happened. */
  title: string;
  /** Why it happened. */
  cause: string;
  /** What the operator can do about it. */
  fix: string;
}

/**
 * The catalogue area of the client's own error codes (`timeout`, `network_offline`,
 * `unauthorized`), kept apart from the daemon's `error.*` catalogue so neither set can silently
 * grow the other.
 */
const CLIENT_ERROR_AREA = 'common.error';

/**
 * The runtime's codes of a server that failed instead of refusing. They read as the client's one
 * text of such a failure (`server_failed`), which never says that the runtime refused the request.
 */
export const SERVER_FAILURE_CODES: ReadonlySet<string> = new Set([
  'internal_error',
  'internal_fault',
]);

/**
 * Names the error a code stands for, through the shared error texts of `PLAN-86` and the client
 * area of this client's own codes.
 *
 * A client code (`timeout`, `network_offline`, `unauthorized`) resolves from `common.error.*`; a
 * daemon code resolves from `error.*`. A code the client does not know reads as the shared unknown
 * fallback (`error.unknown.*`), so a raw code (`UNENROLLED_PROJECT`) never reaches the operator.
 *
 * @param code the error code a refusal carries
 * @param translate the catalogue look-up a template passes (`$t`)
 * @param params the values the texts name, such as the project id of `enrolment_tampered`; a
 *   surface that does not know it shows an ellipsis in its place, never a raw placeholder
 * @returns its title, cause and fix
 */
export function displayError(
  code: string | null | undefined,
  translate?: Translate,
  params?: Record<string, string>,
): DisplayErrorText {
  const lookup = translator(translate);
  const wire = (code ?? '').trim().toLowerCase();
  const normalized = SERVER_FAILURE_CODES.has(wire) ? 'server_failed' : wire;
  const clientBase = `${CLIENT_ERROR_AREA}.${normalized}`;
  let base = 'error.unknown';
  if (normalized.length > 0 && hasMessage(`${clientBase}.title`)) {
    base = clientBase;
  } else if (normalized.length > 0 && hasMessage(`error.${normalized}.title`)) {
    base = `error.${normalized}`;
  }
  const values = { project_id: '…', ...params };
  return {
    title: lookup(`${base}.title`, values),
    cause: lookup(`${base}.cause`, values),
    fix: lookup(`${base}.fix`, values),
  };
}

/**
 * Tells whether the catalogue names a workflow unit.
 *
 * A view needs the answer, not only the word: where the catalogue names no unit, the row shows the
 * id as a chip beside the unknown word, so two landings of unnamed units stay distinguishable.
 *
 * @param id the unit id the runtime carries
 * @returns `true` when a catalogue this session reads carries `unit.<id>`
 */
export function hasUnitName(id: string | null | undefined): boolean {
  const normalized = (id ?? '').trim();
  return normalized.length > 0 && hasMessage(`unit.${normalized}`);
}

/**
 * Names a workflow unit by its id.
 *
 * The plain name comes from the catalogue of workflow units (`unit.<id>`), so
 * `landing.pull-request` reads as "Pull request". A view shows the id as a chip beside the name
 * where the operator needs it; the id never stands alone as the label.
 *
 * @param id the unit id the runtime carries
 * @param translate the catalogue look-up a template passes (`$t`), so the name follows a locale
 *   switch
 * @returns the unit's plain name, or the unknown word when the catalogue does not name it
 */
export function displayUnit(id: string | null | undefined, translate?: Translate): string {
  const lookup = translator(translate);
  const normalized = (id ?? '').trim();
  if (!normalized) {
    return lookup(UNIT_UNKNOWN_KEY);
  }
  return word(`unit.${normalized}`, UNIT_UNKNOWN_KEY, lookup);
}

/**
 * The aspects whose label carries the aspect's own name beside a prefix: `role.implement` reads as
 * "Role implement", `integration.git` as "Integration git".
 */
const PREFIXED_ASPECTS: ReadonlyArray<{ prefix: string; key: string }> = Object.freeze([
  { prefix: 'role.', key: 'control.aspect.role' },
  { prefix: 'integration.', key: 'control.aspect.integration' },
  { prefix: 'provider.', key: 'control.aspect.provider' },
]);

/**
 * Names a plan-settings aspect by its display name (`control.aspect.<aspect>`).
 *
 * A prefixed aspect names its own suffix (`role.implement` → "Role implement"); an aspect the
 * catalogue does not name reads as the unknown word, never as the raw id.
 *
 * @param aspect the aspect id the runtime carries
 * @param translate the catalogue look-up a template passes (`$t`)
 * @returns the aspect's display name
 */
export function displaySettingAspect(aspect: string, translate?: Translate): string {
  const lookup = translator(translate);
  const normalized = (aspect ?? '').trim();
  if (!normalized) {
    return lookup(STATE_UNKNOWN_KEY);
  }
  const prefixed = PREFIXED_ASPECTS.find((entry) => normalized.startsWith(entry.prefix));
  if (prefixed) {
    return lookup(prefixed.key, { name: normalized.slice(prefixed.prefix.length) });
  }
  return word(`control.aspect.${normalized}`, STATE_UNKNOWN_KEY, lookup);
}

/**
 * Names one choice of a plan-settings aspect: the shared unit vocabulary's word where it names one,
 * and the raw choice otherwise, so a choice without a display name still reaches the operator.
 *
 * @param choice the choice key the runtime carries (`landing.pull-request`)
 * @param translate the catalogue look-up a template passes (`$t`)
 * @returns the choice's display name, or the raw value when it has none
 */
export function displaySettingChoice(choice: string, translate?: Translate): string {
  const lookup = translator(translate);
  const normalized = (choice ?? '').trim();
  if (!normalized) {
    return normalized;
  }
  return hasUnitName(normalized) ? displayUnit(normalized, lookup) : normalized;
}

/**
 * Renders the size of a plan's change as the one line the plan view and its report show
 * (`plan.change.size`): `12 files · +340 −27 · 2 unplanned`, and without the last part when nothing
 * lies beyond the plan's footprint.
 *
 * One formatter, because the head's line and the report's line are one measurement and must not
 * drift apart.
 *
 * @param size the size the runtime served
 * @param translate the catalogue look-up a template passes (`$t`)
 * @returns the catalogue's one-line form of the size
 */
export function formatChangeSize(
  size: { files: number; insertions: number; deletions: number; unplanned?: number | null },
  translate?: Translate,
): string {
  return translator(translate)('plan.change.size', {
    files: size.files,
    insertions: size.insertions,
    deletions: size.deletions,
    unplanned: size.unplanned ?? 0,
  });
}

/** The five tones a `StatusLabel` draws its dot in (`components-tags.adoc#status-label`). */
export type StateTone = 'neutral' | 'running' | 'attention' | 'danger' | 'success';

/**
 * The one table of the tones of a state: every view that draws a state's dot reads it here, so the
 * same state has the same dot in a list, in a column and in a head.
 *
 * A state the table does not name is neutral. That is the rule of the design, not a gap: work that
 * ended without success (cancelled, abandoned, aborted, released, handed back) and work that rests
 * (staged, paused) carry the neutral dot, and red stays with what failed.
 */
const STATE_TONES: Readonly<Record<string, StateTone>> = {
  running: 'running',
  pausing: 'running',
  landing: 'running',
  waiting: 'attention',
  waiting_for_you: 'attention',
  held: 'attention',
  stalled: 'attention',
  overdue: 'attention',
  failed: 'danger',
  landing_failed: 'danger',
  done: 'success',
  merged: 'success',
  ready: 'success',
  completed: 'success',
  shipped: 'success',
};

/**
 * @param state a state, an outcome or a terminal reason as the runtime names it, in any case
 * @returns the tone of its dot; neutral for a state the table does not name and for none
 */
export function stateTone(state: string | null | undefined): StateTone {
  const key = state?.toLowerCase() ?? '';
  return Object.hasOwn(STATE_TONES, key) ? STATE_TONES[key] : 'neutral';
}
