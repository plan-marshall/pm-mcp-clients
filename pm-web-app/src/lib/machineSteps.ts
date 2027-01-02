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
 * link carries (`reconfigure:<link>`), and its step. `STEP_OF_FAMILY` and the functions of this
 * module read it, and the store reads the aspects through those functions alone. One other list
 * stands beside it: `STEP_OF_ASPECT` of `views/settingsAspects.ts`, which the settings read for
 * the step's catalogue key of an aspect the record names, the ecosystems among them.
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
 * The step each family of states belongs to, by the start of the state's id. A later run stands in
 * the states of its aspect's family, and the summary, the completed setup and the settings frame
 * stand after the last step.
 */
const STEP_OF_FAMILY: ReadonlyArray<readonly [prefix: string, step: number]> = [
  ...ASPECTS.map(({ family, step }) => [`${family}.`, step] as const),
  ['ecosystems.', 2],
  ['models.', 4],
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

/** The family of the states of the automatic run, which goes through every step. */
const AUTO_FAMILY = 'auto.';

/**
 * @param value a member of a line
 * @returns whether the member carries words
 */
function isSaid(value: unknown): boolean {
  return typeof value === 'string' && value.trim() !== '';
}

/**
 * @param aspect an aspect, as a line of the automatic run names it: by its family or by the name
 *   its link carries
 * @returns the aspect's step, or `0` for a name that is no step's
 */
function stepOfAspect(aspect: unknown): number {
  if (typeof aspect !== 'string' || aspect === '') return 0;
  return aspectNamed(aspect)?.step ?? stepOfState(`${aspect}.`);
}

/**
 * The step the bar marks for the state on screen. A state of a step marks that step, by its id
 * alone. The automatic run goes through every step under one family of states (`auto.*`), so its
 * state says where it is by the lines it serves (`results`, one per aspect, the items of
 * `auto.result`): the bar marks the step of the first line that is neither done nor open
 * (`onboarding-steps-4-7.adoc`, The Run). A line is done once it carries the reason the run decided
 * it for, and open while it carries no value either; the line between the two is the one the run
 * works on. A state of the run that serves no such line marks no step.
 *
 * @param state the state the runtime reports, or `null`
 * @returns the step, as `stepOfState` numbers it
 */
export function stepOfRunState(
  state: { state?: string | null; results?: unknown } | null | undefined,
): number {
  const id = state?.state;
  if (!id?.startsWith(AUTO_FAMILY)) return stepOfState(id);
  const lines: unknown[] = Array.isArray(state?.results) ? state.results : [];
  for (const line of lines) {
    if (typeof line !== 'object' || line === null) continue;
    const { aspect, value, reason } = line as Record<string, unknown>;
    if (!isSaid(reason) && isSaid(value)) return stepOfAspect(aspect);
  }
  return 0;
}

/**
 * What the lines of the automatic run say of its steps (`onboarding-steps-4-7.adoc`, The Run): a
 * line is done once it carries the reason the run decided it for.
 *
 * @param state the state the runtime reports, or `null`
 * @returns whether each step a line names is done; empty for a state of no run and one without lines
 */
export function stepsOfRunLines(
  state: { state?: string | null; results?: unknown } | null | undefined,
): ReadonlyMap<number, boolean> {
  const steps = new Map<number, boolean>();
  if (!state?.state?.startsWith(AUTO_FAMILY) || !Array.isArray(state.results)) return steps;
  for (const line of state.results as unknown[]) {
    if (typeof line !== 'object' || line === null) continue;
    const { aspect, reason } = line as Record<string, unknown>;
    steps.set(stepOfAspect(aspect), isSaid(reason));
  }
  return steps;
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
 * @param aspect the aspect as the settings record or its link names it
 * @returns the family of the aspect's states, e.g. {@code harness} for {@code harnesses}
 */
export function familyOfAspect(aspect: string): string {
  return aspectNamed(aspect)?.family ?? aspect;
}

/**
 * Whether a state is of the later run of one aspect. The engine has no state of a later run's own:
 * `reconfigure:<aspect>` calls the aspect's sub-workflow again (`onboard_run: reconfigure`), so the
 * run stands in the states of the aspect's family (`language.choose`, `harness.consent`,
 * `catalogue.select`), and the representation does not say which run it is. Until it does, a state
 * of the aspect's family on a machine that is set up is that aspect's later run: the first run is
 * over there, and nothing else enters the family.
 *
 * @param onboarded whether the machine is set up
 * @param stateId the state the runtime reports
 * @param aspect the aspect, as the settings record or its link names it
 * @returns whether the runtime stands in that aspect's later run
 */
export function isLaterRunOf(
  onboarded: boolean | null | undefined,
  stateId: string | null | undefined,
  aspect: string,
): boolean {
  const family = aspectNamed(aspect)?.family ?? aspect;
  return isLaterRunState(onboarded, stateId) && (stateId ?? '').startsWith(`${family}.`);
}

/**
 * Whether the state the aspect's own link answered is that aspect's later run: a state of its
 * family for an aspect this module knows, and any later run's state for one it does not know,
 * whose family only the answer names.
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
  if (aspectNamed(aspect)) return isLaterRunOf(onboarded, stateId, aspect);
  return isLaterRunState(onboarded, stateId);
}

/**
 * Whether a state of a step says itself that it is a later run's own: it serves the aspect it runs
 * again (`aspect`), which the first run's state of the same id does not. A page that was loaded
 * again inside a step opened from the automatic run's result has nothing else to know it by: the
 * machine is not set up there, and the mark of the Change lived in memory. The states of the later
 * run serve that member on the way to the run's own as well, a consent included.
 *
 * @param state the state the runtime reports
 * @returns whether the state serves the aspect of a later run
 */
export function servesLaterRun(
  state: { state?: string | null; aspect?: unknown } | null | undefined,
): boolean {
  const step = stepOfState(state?.state);
  const served = typeof state?.aspect === 'string' && state.aspect.trim() !== '';
  return served && step >= 1 && step <= MACHINE_STEP_COUNT;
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
