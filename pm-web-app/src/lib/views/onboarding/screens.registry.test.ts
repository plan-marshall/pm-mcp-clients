import { describe, expect, it, vi } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen } from '@testing-library/svelte';
import onboardingScenario from '../../../../../pm-mock-runtime/src/main/resources/scenarios/onboarding.json';
import { currentLocale, messagesStore } from '../../i18n';
import { loadMessages } from '../../../test/catalogue-fixture';
import ScreenHost from './ScreenHost.svelte';
import {
  INPUT_STATES,
  OTHER_FRAME_STATES,
  SCREEN_RULES,
  screenFor,
  screenNameFor,
  type OnboardingScreenContext,
} from './screens';

/**
 * The build check of the screen registry (UC-P-01).
 *
 * It reads every state of the mock runtime's `onboarding` scenario — the same import
 * `scenarioMockFetch.ts` uses — and fails for a state no screen claims. A state the mock can reach
 * without a screen of its own is therefore a red build, never a generic card in the running app.
 *
 * The fallback is not a catch-all: `entry.*` states land there by the operator's decision of
 * 2026-11-10, and the states of the frames beside the onboarding are named one id at a time. A new
 * state in any of those families is red until someone decides what it is.
 */

/** The scenario's states, by the key the file gives each. */
const SCENARIO_STATES = (onboardingScenario as unknown as { states: Record<string, unknown> })
  .states;

/**
 * A later run's version of a state is keyed `<state id>@later…` and served under the state's id
 * alone, as the mock does: the id a screen is asked for is the served one, and each is asked once.
 *
 * @returns every id the scenario's states are served under, in the order the file lists them
 */
function scenarioStateIds(): string[] {
  return [...new Set(Object.keys(SCENARIO_STATES).map((key) => key.split('@')[0]))];
}

describe('the onboarding screen registry', () => {
  it('claims a screen for every state the mock scenario can reach', () => {
    const uncovered = scenarioStateIds().filter((id) => screenFor(id) === null);

    // The message names the states, so a new state of the scenario says which screen it needs.
    expect(uncovered).toEqual([]);
  });

  it('draws every onboarding state with a designed screen, never the fallback', () => {
    const fallbackOnly = scenarioStateIds().filter(
      (id) =>
        !id.startsWith('entry.') && !OTHER_FRAME_STATES.has(id) && screenNameFor(id) === 'missing',
    );

    // `entry.*` is the operator's decision and the other frames own their states; every other
    // onboarding state has a screen of its own.
    expect(fallbackOnly).toEqual([]);
  });

  it('leaves an id no screen claims to the view’s fallback', () => {
    expect(screenFor('unknown.state')).toBeNull();
    expect(screenNameFor('unknown.state')).toBe('missing');
  });

  it('sends every entry state to the fallback, by the operator’s decision of 2026-11-10', () => {
    const entryStates = scenarioStateIds().filter((id) => id.startsWith('entry.'));

    expect(entryStates.length).toBeGreaterThan(0);
    for (const id of entryStates) {
      expect(screenNameFor(id)).toBe('missing');
    }
  });

  it('names the states of the frames beside the onboarding one id at a time', () => {
    // A state invented in one of those families is not claimed: the fallback list is explicit, so
    // the test above goes red and someone decides what the new state is.
    for (const id of ['settings.brand-new', 'wait.brand-new', 'web.brand-new']) {
      expect(screenFor(id)).toBeNull();
    }
  });

  it('claims each state with one screen only, so the order of the rules is no accident', () => {
    for (const id of scenarioStateIds()) {
      const claims = SCREEN_RULES.filter((rule) => rule.claims(id));

      expect(claims).toHaveLength(1);
    }
  });

  it('names roles.speech as an input state with a screen of its own, never a read-only one', () => {
    expect(INPUT_STATES['roles.speech']).toBe('speech');
    for (const [stateId, screenName] of Object.entries(INPUT_STATES)) {
      expect(SCENARIO_STATES[stateId]).toBeDefined();
      expect(screenNameFor(stateId)).toBe(screenName);
    }
    expect(screenNameFor('roles.speech-consent')).toBe('consent');
    expect(screenNameFor('roles.speech-check')).toBe('working');
    expect(screenNameFor('roles.speech-write')).toBe('working');
  });

  it('names every rule once', () => {
    const ids = SCREEN_RULES.map((rule) => rule.id);

    expect(new Set(ids).size).toBe(ids.length);
  });

  it('draws a working state the mock does not list, by its id', () => {
    // The rule the chain before the registry applied: the automatic run's own state, and any state
    // whose id names the work it does (PLAN-64's residue, carried by D6).
    expect(screenNameFor('auto.run')).toBe('working');
    expect(screenNameFor('catalogue.advise.probe')).toBe('working');
    expect(screenNameFor('harness.install.working')).toBe('working');
    expect(screenNameFor('onboard.mode')).toBe('mode');
  });

  it('names no file under pm-web-app/src after the retired roles-proposal screen', () => {
    const retired = ['Roles', 'Propose'].join('') + 'Screen';
    const src = path.resolve(__dirname, '../../..');
    const naming: string[] = [];
    const walk = (directory: string): void => {
      for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
        const full = path.join(directory, entry.name);
        if (entry.isDirectory()) {
          walk(full);
        } else {
          const relative = path.relative(src, full).replace(/\\/g, '/');
          if (relative.includes(retired) || fs.readFileSync(full, 'utf-8').includes(retired)) {
            naming.push(relative);
          }
        }
      }
    };
    walk(src);

    expect(naming).toEqual([]);
    expect(screenNameFor('roles.propose')).toBe('working');
  });

  it('moves the focus to the heading when one state asks its next consent', async () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    const viewOf = (kind: string) =>
      ({
        state: { state: 'roles.speech-consent', kind },
        onBack: vi.fn(),
      }) as unknown as OnboardingScreenContext;
    const { rerender, container } = render(ScreenHost, {
      props: { screen: screenFor('unknown.state'), view: viewOf('transcribe_browser') },
    });
    const focused = (): Element | null => container.ownerDocument.activeElement;
    const before = focused();

    await rerender({ screen: screenFor('unknown.state'), view: viewOf('scan_speech_model') });

    await vi.waitFor(() => expect(focused()).not.toBe(before));
    expect(container.contains(focused())).toBe(true);
  });

  it('renders the generic screen, never an error, for a state with no rule', () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    const view = {
      state: { state: 'unknown.state' },
      onBack: vi.fn(),
    } as unknown as OnboardingScreenContext;
    const { container } = render(ScreenHost, {
      props: { screen: screenFor('unknown.state'), view },
    });

    expect(screen.getByTestId('missing-screen')).toBeInTheDocument();
    expect(container.querySelector('.error-state')).toBeNull();
  });
});
