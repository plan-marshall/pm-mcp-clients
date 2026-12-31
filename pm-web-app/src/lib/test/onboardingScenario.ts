import { vi } from 'vitest';
import { apiClient, type OnboardingState } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import type { RuntimeState } from '../stores/runtime';
import { runtimeStore } from '../stores/runtime';
import { loadMessages } from '../../test/catalogue-fixture';
import { makeRuntimeState } from './runtimeState';
import { scenario } from './scenarioMockFetch';

/**
 * What the tests of the machine's setup share: a state of the scenario `onboarding` of
 * `pm-mock-runtime` as the view receives it, the runtime standing in it, and the language of the
 * page.
 */

/**
 * The states read from a key of a later run (`<state id>@later…`): the mock reports the machine as
 * set up while it stands in one, so {@link arrange} does too.
 */
const LATER_RUN_STATES = new WeakSet<OnboardingState>();

/**
 * @param key a state as the scenario keys it
 * @returns the id the mock serves it under: the key without the mark of a later run (`@…`)
 */
export function servedStateId(key: string): string {
  return key.split('@')[0];
}

/**
 * @param stateId the state as the scenario keys it; a later run's is `<state id>@later…`
 * @param over members the case replaces
 * @returns the state as the view receives it, flat, with the operator envelope beside it, under
 *   the id the mock serves
 */
export function scenarioState(
  stateId: string,
  over: Record<string, unknown> = {},
): OnboardingState {
  const state = scenario('onboarding').states[stateId];
  if (!state) throw new Error(`The onboarding scenario has no state ${stateId}`);
  const representation = state.representation as { facts?: Record<string, unknown> };
  const links: Record<string, { href: string; next: string }> = {};
  for (const [id, link] of Object.entries(state.links ?? {})) {
    links[id] = { href: link.href ?? '', next: servedStateId(link.next) };
  }
  const served = {
    scope: 'machine',
    state: servedStateId(stateId),
    summary: '',
    ...(representation.facts ?? {}),
    links,
    operator: state.representation,
    completed_steps: 0,
    ...over,
  } as OnboardingState;
  if (stateId.includes('@later')) LATER_RUN_STATES.add(served);
  return served;
}

/**
 * Lets the runtime stand in a state: the store holds it and the next read answers with it. The
 * machine is set up where the state was read from a later run's key of the scenario.
 *
 * @param state the state the runtime stands in
 * @param over what the case sets of the runtime's own state, as whether the machine is set up
 */
export function arrange(state: OnboardingState, over: Partial<RuntimeState> = {}): void {
  runtimeStore.set(
    makeRuntimeState({
      isOnboarded: LATER_RUN_STATES.has(state),
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
      ...over,
    }),
  );
  vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
}

/** @param language the language of the page */
export function speak(language: 'en' | 'de'): void {
  currentLocale.set(language);
  messagesStore.set(loadMessages(language));
}
