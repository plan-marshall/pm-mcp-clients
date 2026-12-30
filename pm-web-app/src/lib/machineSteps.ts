/**
 * The steps of the machine's first run, in the design's order (`onboarding.adoc`, Step bar): the
 * one list the step bar, the start screen's overview and the store's step numbers read.
 */

/** The catalogue key suffix of each step's name (`onboard.step.<key>`), by position. */
export const MACHINE_STEP_KEYS = [
  'language',
  'ecosystems',
  'harnesses',
  'models',
  'roles',
  'credentials',
  'providers',
  'plans',
] as const;

/** The number of steps of the first run. */
export const MACHINE_STEP_COUNT = MACHINE_STEP_KEYS.length;

/** The position after the last step: the bar's *Done*. */
export const DONE_STEP = MACHINE_STEP_COUNT + 1;

/**
 * The steps no state is served for in this repository. The ecosystems are a step of the design
 * whose states (`ecosystems.consent`, `ecosystems.choose`) belong to another plan: the bar shows
 * the step, and nothing opens it.
 */
export const UNSERVED_STEPS: ReadonlySet<number> = new Set([2]);

/**
 * The aspects of the machine's setup that can run again, each named once: the family of its
 * states, which is also the name the settings record gives it (`aspects[].aspect`), the name its
 * link carries (`reconfigure:<link>`), and its step. Every other list of aspects in this module
 * and in the store is read from this one. (`aspectKey` of `SettingsView.svelte` keeps its own
 * mapping from the record's name to the step's catalogue key.)
 */
const ASPECTS: ReadonlyArray<{ family: string; link: string; step: number }> = [
  { family: 'language', link: 'language', step: 1 },
  { family: 'harness', link: 'harnesses', step: 3 },
  { family: 'catalogue', link: 'models', step: 4 },
  { family: 'roles', link: 'roles', step: 5 },
  { family: 'store', link: 'credentials', step: 6 },
  { family: 'providers', link: 'providers', step: 7 },
  { family: 'defaults', link: 'plan-defaults', step: 8 },
];

/**
 * The step each family of states belongs to, by the start of the state's id. A later run's state
 * (`<aspect>.reconfigure`) is of its aspect's family, the provider checks (`github.*`, `sonar.*`)
 * are of the providers, and the summary, the completed setup and the settings frame stand after
 * the last step.
 */
const STEP_OF_FAMILY: ReadonlyArray<readonly [prefix: string, step: number]> = [
  ...ASPECTS.map(({ family, step }) => [`${family}.`, step] as const),
  ['ecosystems.', 2],
  ['models.', 4],
  ['github.', 7],
  ['sonar.', 7],
  ['plans.', 8],
  ['onboard.summary', DONE_STEP],
  ['onboard.completed', DONE_STEP],
  ['settings.', DONE_STEP],
];

/**
 * The step of the bar a state belongs to, from the state's id alone.
 *
 * @param stateId the state the runtime reports
 * @returns the step, 1-based; `DONE_STEP` once every step is taken; `0` for a state of no step —
 *   the mode screen, the automatic run, which goes through all of them, and a state of another
 *   frame — so the bar marks none (`onboarding.adoc`, Frame)
 */
export function stepOfState(stateId?: string | null): number {
  if (!stateId) return 0;
  return STEP_OF_FAMILY.find(([prefix]) => stateId.startsWith(prefix))?.[1] ?? 0;
}

/**
 * Whether the onboarding's page shows a later run from the machine settings: the machine is set
 * up, and the state is not one of the first run's own frame (`machine-settings.adoc`, The Aspects).
 *
 * @param isOnboarded whether the machine is set up
 * @param stateId the state the runtime reports
 * @returns whether one aspect runs again
 */
export function isLaterRun(
  isOnboarded: boolean | null | undefined,
  stateId?: string | null,
): boolean {
  return isOnboarded === true && !(stateId ?? 'onboard.').startsWith('onboard.');
}

/**
 * Whether a state is one of a later run's own: the machine is set up and the state belongs to one
 * of the steps. A state of another frame (`entry.*`, `wait.*`) or of the automatic run is not,
 * although the page may show it to a machine that is set up.
 *
 * @param isOnboarded whether the machine is set up
 * @param stateId the state the runtime reports
 * @returns whether the state is a step running again
 */
export function isLaterRunState(
  isOnboarded: boolean | null | undefined,
  stateId?: string | null,
): boolean {
  const step = stepOfState(stateId);
  return isOnboarded === true && step >= 1 && step <= MACHINE_STEP_COUNT;
}

/**
 * @param stateId the state the runtime reports
 * @returns the catalogue key of the name of the step the state belongs to, or `null` for a state
 *   of no step
 */
export function stepNameKeyOf(stateId?: string | null): string | null {
  const step = stepOfState(stateId);
  return step >= 1 && step <= MACHINE_STEP_COUNT
    ? `onboard.step.${MACHINE_STEP_KEYS[step - 1]}`
    : null;
}

/**
 * @param aspect an aspect of the machine's setup, as the settings record or its link names it
 * @returns the aspect's row, or `undefined` for a name this module does not know
 */
function aspectNamed(aspect: string): (typeof ASPECTS)[number] | undefined {
  return ASPECTS.find((known) => known.family === aspect || known.link === aspect);
}

/**
 * The names the link that runs an aspect again may carry: the name asked for, and the name the
 * link gives the aspect where the two differ. An aspect this module does not know is asked for
 * by the name it came with.
 *
 * @param aspect an aspect of the machine's setup, as the settings record or its link names it
 * @returns the names, the one asked for first
 */
export function reconfigureNamesOf(aspect: string): string[] {
  const known = aspectNamed(aspect);
  return known && known.link !== aspect ? [aspect, known.link] : [aspect];
}

/**
 * Whether a state is the later run of one aspect itself: `<family>.reconfigure`, or a state of
 * that run whose id goes on from there (`harness.reconfigure-consent`). Another state of the
 * aspect's family — a status after the run, a state of the first run — is not.
 *
 * @param stateId the state the runtime reports
 * @param aspect the aspect, as the settings record or its link names it
 * @returns whether the runtime stands in that aspect's later run
 */
export function isReconfigureOf(stateId: string | null | undefined, aspect: string): boolean {
  const family = aspectNamed(aspect)?.family ?? aspect;
  return (stateId ?? '').startsWith(`${family}.reconfigure`);
}

/**
 * Whether the state the aspect's own link answered is that aspect's later run: `<family>.reconfigure…`
 * for an aspect this module knows, and any later run's state for one it does not know, whose
 * family only the answer names.
 *
 * @param onboarded whether the machine is set up
 * @param stateId the state the runtime stands in after the link
 * @param aspect the aspect, as the settings record or its link names it
 * @returns whether that state is the later run the link asked for
 */
export function isLaterRunAnsweredFor(
  onboarded: boolean,
  stateId: string | null | undefined,
  aspect: string,
): boolean {
  if (aspectNamed(aspect)) return onboarded && isReconfigureOf(stateId, aspect);
  return isLaterRunState(onboarded, stateId);
}

/**
 * @param aspect an aspect of the machine's setup, as the settings record or its link names it
 * @returns the catalogue key of the name of the aspect's step, or `null` for a name that is no
 *   step's
 */
export function stepNameKeyOfAspect(aspect: string): string | null {
  const step = aspectNamed(aspect)?.step;
  return step === undefined ? null : `onboard.step.${MACHINE_STEP_KEYS[step - 1]}`;
}
