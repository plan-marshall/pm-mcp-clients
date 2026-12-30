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
      // The first run: a machine that is set up shows one aspect alone, or no bar at all.
      isOnboarded: false,
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
    }),
  );
  render(OnboardingView);
}

/** The outcomes of a job, which a working state lists and no screen draws as an act. */
const JOB_OUTCOMES = new Set(['submitted', 'infeasible', 'lost']);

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
    // The outcome of a job is a step the engine reports, no act of the operator.
    const { links } = scenario('onboarding').states[stateId];
    const offered = Object.keys(links ?? {}).filter((id) => !JOB_OUTCOMES.has(id));
    // Every act of a state stands in the card's one footer, a choice's own act among them.
    expect(acts.length > 0).toBe(offered.length > 0);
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
