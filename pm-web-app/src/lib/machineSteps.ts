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
 * The step each family of states belongs to, by the start of the state's id. A later run's state
 * (`<aspect>.reconfigure`) is of its aspect's family, the provider checks (`github.*`, `sonar.*`)
 * are of the providers, and the summary, the completed setup and the settings frame stand after
 * the last step.
 */
const STEP_OF_FAMILY: ReadonlyArray<readonly [prefix: string, step: number]> = [
  ['language.', 1],
  ['ecosystems.', 2],
  ['harness.', 3],
  ['models.', 4],
  ['catalogue.', 4],
  ['roles.', 5],
  ['store.', 6],
  ['providers.', 7],
  ['github.', 7],
  ['sonar.', 7],
  ['defaults.', 8],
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
