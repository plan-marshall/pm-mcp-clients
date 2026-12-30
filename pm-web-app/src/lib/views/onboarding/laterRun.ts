import type { OnboardingState } from '../../api/client';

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
