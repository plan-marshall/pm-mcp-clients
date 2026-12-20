/**
 * The ten setup steps of a project, shared by the project explorer's being-added row and the
 * project onboarding view.
 */

/** One step of the setup, as the design's step line names it. */
export interface ProjectStepDefinition {
  step: number;
  key: string;
  state: string;
}

/** The ten setup steps in the order the runtime counts them. */
export const PROJECT_STEPS: readonly ProjectStepDefinition[] = [
  { step: 1, key: 'checkout', state: 'project.checkout' },
  { step: 2, key: 'identity', state: 'project.identity' },
  { step: 3, key: 'enrolment', state: 'project.enrolment' },
  { step: 4, key: 'own', state: 'project.operator' },
  { step: 5, key: 'team', state: 'setup.project-settings' },
  { step: 6, key: 'architecture', state: 'setup.detect-domains' },
  { step: 7, key: 'landing', state: 'setup.select-providers' },
  { step: 8, key: 'roles', state: 'setup.qualify-consent' },
  { step: 9, key: 'descriptions', state: 'setup.enrich-consent' },
  { step: 10, key: 'commit', state: 'setup.commit-changes' },
];

/** The catalogue key tail of each setup step. */
export const PROJECT_STEP_KEYS: readonly string[] = PROJECT_STEPS.map((step) => step.key);

/**
 * @param step the step's number, 1-based
 * @returns the catalogue key of the step's name
 */
export function projectStepKeyOfNumber(step: number): string {
  return `project.step.${PROJECT_STEPS[step - 1]?.key ?? PROJECT_STEPS[0].key}`;
}

/**
 * @param name the wire step name the runtime reports
 * @returns the catalogue key of that step name, or `null` for a name the catalogue lacks
 */
export function projectStepKeyOfName(name: string | null | undefined): string | null {
  const folded = (name ?? '').trim().toLowerCase();
  return PROJECT_STEP_KEYS.includes(folded) ? `project.step.${folded}` : null;
}

/**
 * @param name the wire step name the runtime reports
 * @param translate the catalogue translator
 * @param has whether the catalogue carries a key
 * @returns the translated step name, or the raw wire name when the catalogue lacks it
 */
export function projectStepLabelOfName(
  name: string,
  translate: (key: string) => string,
  has: (key: string) => boolean,
): string {
  const key = projectStepKeyOfName(name);
  return key !== null && has(key) ? translate(key) : name;
}

/**
 * @param step the step's number, 1-based
 * @param translate the catalogue translator
 * @returns the translated step name
 */
export function projectStepLabelOfNumber(step: number, translate: (key: string) => string): string {
  return translate(projectStepKeyOfNumber(step));
}
