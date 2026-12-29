import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { screenNameFor } from './onboarding/screens';

/**
 * The machine onboarding on the wizard template (UX-P-03): the step bar, the one card and the footer
 * are the template's, and each state the mock scenario reaches fills them with its screen.
 */

/** Every state of the scenario the onboarding draws with a screen of its own. */
const STATES = Object.keys(scenario('onboarding').states).filter(
  (id) => screenNameFor(id) !== 'missing',
);

/** The states whose acts wait for facts or a read this test does not give; their screens' own tests do. */
const ACTS_FOLLOW_A_READ = [
  'language.choose',
  'harness.choose',
  'harness.not-logged-in',
  'harness.all-failed',
  'catalogue.select',
  'store.choose',
  'providers.select',
];

/**
 * @param stateId a state of the scenario
 * @returns the state as the view receives it
 */
function reported(stateId: string): OnboardingState {
  const { representation, links } = scenario('onboarding').states[stateId];
  const { facts, state } = representation as {
    facts?: Record<string, unknown>;
    state?: { state_id?: string };
  };
  return {
    scope: 'machine',
    summary: '',
    completed_steps: 0,
    ...facts,
    state: state?.state_id ?? stateId,
    links: links ?? {},
  } as unknown as OnboardingState;
}

/**
 * Renders the onboarding of a paired browser.
 *
 * @param state the state the runtime reports, `null` where it cannot be read
 */
function renderAt(state: OnboardingState | null): void {
  vi.spyOn(apiClient, 'getOnboardingState').mockImplementation(() =>
    state === null ? Promise.reject(new Error('unreachable')) : Promise.resolve(state),
  );
  runtimeStore.set(
    makeRuntimeState({
      isInitialized: true,
      isPaired: true,
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
    }),
  );
  render(OnboardingView);
}

describe('the machine onboarding on the wizard template', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
  });

  afterEach(() => vi.restoreAllMocks());

  it.each(STATES)('draws %s in the template’s bar, card and footer', async (stateId) => {
    renderAt(reported(stateId));

    const page = await screen.findByTestId('wizard-page');
    const card = within(page).getByTestId('wizard-page-card');
    expect(
      within(within(page).getByTestId('wizard-page-steps')).getByRole('navigation'),
    ).toBeInTheDocument();
    // The heading is the screen's: it stands in the card, and nothing of a screen stands beside it.
    const headings = screen.getAllByRole('heading');
    expect(headings.filter((heading) => !card.contains(heading))).toEqual([]);
    const footers = within(card).queryAllByTestId('wizard-page-footer');
    const acts = footers.flatMap((footer) => within(footer).queryAllByRole('button'));
    expect(footers.length).toBeLessThanOrEqual(1);
    const { links } = scenario('onboarding').states[stateId];
    expect(acts.length > 0).toBe(
      Object.keys(links ?? {}).length > 0 && !ACTS_FOLLOW_A_READ.includes(stateId),
    );
    // No screen draws a second surface or an act row of its own.
    const rows = document.querySelectorAll('.state-card__actions, .consent-box__actions');
    for (const row of rows) expect(row).toHaveAttribute('data-testid', 'wizard-page-footer');
  });

  it('draws the state it could not read in the card, with its act in the footer', async () => {
    renderAt(null);

    const alert = await screen.findByRole('alert');
    expect(screen.getByTestId('wizard-page-card')).toContainElement(alert);
    expect(
      within(screen.getByTestId('wizard-page-footer')).getByRole('button'),
    ).toBeInTheDocument();
  });
});
