import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { SCREEN_RULES } from './onboarding/screens';

/**
 * The end of the machine's setup and what was left over in its screens: the completed card against
 * the design's `Done`, the states of the mock that list an act, and the screen no state uses.
 */

/** @returns the completed state as the view receives it */
function completedState(): OnboardingState {
  return {
    scope: 'machine',
    state: 'onboard.completed',
    summary: 'This machine is ready',
    completed_steps: 8,
    step_summaries: { '1': 'Deutsch, models too' },
    links: {},
  } as OnboardingState;
}

/** @param language the language of the page */
function speak(language: 'en' | 'de'): void {
  currentLocale.set(language);
  messagesStore.set(loadMessages(language));
}

/** Renders the completed card. */
function renderCompleted(): void {
  const state = completedState();
  runtimeStore.set(
    makeRuntimeState({
      isOnboarded: true,
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
      completedSteps: 8,
    }),
  );
  vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
  render(OnboardingView);
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('the completed card against the design (Done)', () => {
  it('says that each answer can be changed later, with the settings as a link in the sentence', () => {
    renderCompleted();

    const later = screen.getByTestId('completed-later');
    expect(later).toHaveTextContent('Each of these can be changed later in Settings.');
    expect(within(later).getByRole('link', { name: 'Settings' })).toHaveAttribute(
      'href',
      '/settings',
    );
  });

  it('says what comes next in the words of the page, not with a command of the terminal', () => {
    renderCompleted();

    expect(screen.getByTestId('completed-next')).toHaveTextContent(
      'Next: add a project and set it up.',
    );
    expect(screen.getByTestId('onboarding-view')).not.toHaveTextContent('pm-operator');
  });

  it('has one act, Add a project', () => {
    renderCompleted();

    const acts = screen
      .getAllByRole('button')
      .filter((button) => button.closest('.state-card__actions') !== null);
    expect(acts.map((button) => button.textContent?.trim())).toEqual(['Add a project']);
  });

  it('speaks German', () => {
    speak('de');
    renderCompleted();

    expect(screen.getByTestId('completed-later')).toHaveTextContent(
      'Alles davon änderst du später in den Einstellungen.',
    );
    expect(screen.getByTestId('completed-next')).toHaveTextContent(
      'Als Nächstes: Füge ein Projekt hinzu und richte es ein.',
    );
  });
});

describe('a state the mock lets the operator act in is no working state', () => {
  it.each([
    ['harness.probe-failed', 'continue'],
    ['harness.verify-profile', 'edit'],
  ])('%s offers %s and waits for the operator', (stateId, link) => {
    const state = scenario('onboarding').states[stateId];
    const representation = state.representation as {
      state: { kind: string };
      links: Array<{ id: string }>;
    };

    expect(representation.links.map((offered) => offered.id)).toContain(link);
    expect(representation.state.kind).toBe('operator_wait');
  });
});

describe('a state that waits for the operator draws its act (review, P13)', () => {
  /**
   * @param stateId a state of the onboarding scenario
   * @returns the state as the view receives it, flat, with the operator envelope beside it
   */
  function scenarioState(stateId: string): OnboardingState {
    const state = scenario('onboarding').states[stateId];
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
      completed_steps: 1,
    } as OnboardingState;
  }

  it.each([
    ['harness.probe-failed', 'continue', 'Continue'],
    ['harness.verify-profile', 'edit', 'Edit these settings'],
  ])('%s draws %s as the filled act, and takes it', async (stateId, link, label) => {
    const state = scenarioState(stateId);
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'onboarding', currentState: state, onboarding: state }),
    );
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
    const step = vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(state);

    render(OnboardingView);

    // No waiting mark of a working state: the page waits for the person.
    expect(screen.queryByTestId('working-leave-note')).toBeNull();
    const card = screen.getByTestId('wizard-page-card');
    const filled = within(card)
      .getAllByRole('button')
      .filter((button) => button.classList.contains('btn--primary'));
    expect(filled.map((button) => button.textContent?.trim())).toEqual([label]);
    await fireEvent.click(filled[0]);
    await waitFor(() => expect(step).toHaveBeenCalledWith(link, {}));
  });
});

describe('the screen no state uses', () => {
  it('has no rule and no file', () => {
    expect(SCREEN_RULES.map((rule) => rule.id)).not.toContain('status');
    expect(fs.existsSync(path.resolve(__dirname, 'onboarding/StatusScreen.svelte'))).toBe(false);
  });
});
