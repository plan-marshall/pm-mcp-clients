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
