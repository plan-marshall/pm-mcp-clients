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
 * @param stateId the state id of the scenario
 * @param over members the case replaces
 * @returns the state as the view receives it, flat, with the operator envelope beside it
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
    links[id] = { href: link.href ?? '', next: link.next };
  }
  return {
    scope: 'machine',
    state: stateId,
    summary: '',
    ...(representation.facts ?? {}),
    links,
    operator: state.representation,
    completed_steps: 0,
    ...over,
  } as OnboardingState;
}

/**
 * Lets the runtime stand in a state: the store holds it and the next read answers with it.
 *
 * @param state the state the runtime stands in
 * @param over what the case sets of the runtime's own state, as whether the machine is set up
 */
export function arrange(state: OnboardingState, over: Partial<RuntimeState> = {}): void {
  runtimeStore.set(
    makeRuntimeState({
      isOnboarded: false,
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
