/**
 * The ten setup steps of a project, shared by the project explorer's being-added row and the
 * project onboarding view.
 */

/** The catalogue key tail of each setup step, in the order the runtime counts them. */
export const PROJECT_STEP_KEYS = [
  'checkout',
  'identity',
  'enrolment',
  'own',
  'team',
  'architecture',
  'landing',
  'roles',
  'descriptions',
  'commit',
] as const;

/**
 * @param step the step's number, 1-based
 * @returns the catalogue key of the step's name
 */
export function projectStepKeyOfNumber(step: number): string {
  return `project.step.${PROJECT_STEP_KEYS[step - 1] ?? 'checkout'}`;
}

/**
 * @param name the wire step name the runtime reports
 * @returns the catalogue key of that step name, or `null` for a name the catalogue lacks
 */
export function projectStepKeyOfName(name: string | null | undefined): string | null {
  const folded = (name ?? '').trim().toLowerCase();
  return (PROJECT_STEP_KEYS as readonly string[]).includes(folded)
    ? `project.step.${folded}`
    : null;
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
