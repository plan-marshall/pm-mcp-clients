import type { OnboardingState } from '../../api/client';

/**
 * Whether a state is the later run of an aspect from the machine settings (`<aspect>.reconfigure`,
 * `machine-settings.adoc`, A Later Run of One Aspect): the screens of the first run, with the
 * recorded values as the proposal.
 *
 * @param state the state the runtime reports, or `null`
 * @returns whether the state is a later run
 */
export function isLaterRunState(state: OnboardingState | null): boolean {
  return (state?.state ?? '').endsWith('.reconfigure');
}

/**
 * The recorded value a later run carries as a list: the names divided by commas. A member that is
 * there and empty is a list with nothing in it, which is not the same as a member that is absent:
 * the first says that nothing is recorded, the second that the value did not arrive.
 *
 * @param state the state the runtime reports, or `null`
 * @param name the member that holds the recorded value
 * @returns the names, or `undefined` where the state carries no such member
 */
export function recordedList(state: OnboardingState | null, name: string): string[] | undefined {
  const value = (state as Record<string, unknown> | null)?.[name];
  if (typeof value !== 'string') return undefined;
  return value
    .split(',')
    .map((entry) => entry.trim())
    .filter((entry) => entry !== '');
}
