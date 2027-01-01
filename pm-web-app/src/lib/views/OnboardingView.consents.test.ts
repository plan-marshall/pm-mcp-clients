import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { tick } from 'svelte';
import OnboardingView from './OnboardingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The consents of the machine's setup (`shared/consents.adoc`, The Consent State): each case
 * arranges one consent state, renders the one route, and asserts what a person sees and what the
 * runtime is asked to do.
 */

/**
 * @param stateId the state as the scenario keys it; a later run's is `<state id>@later…`
 * @param over members the case replaces
 * @param name the scenario to read
 * @returns the state as the view receives it, flat, with the operator envelope beside it, under
 *   the id the mock serves: the key without the mark of a later run
 */
function scenarioState(
  stateId: string,
  over: Record<string, unknown> = {},
  name: 'onboarding' | 'fully-onboarded' = 'onboarding',
): OnboardingState {
  const state = scenario(name).states[stateId];
  if (!state) throw new Error(`The ${name} scenario has no state ${stateId}`);
  const representation = state.representation as { facts?: Record<string, unknown> };
  const links: Record<string, { href: string; next: string }> = {};
  for (const [id, link] of Object.entries(state.links ?? {})) {
    links[id] = { href: link.href ?? '', next: link.next.split('@')[0] };
  }
  return {
    scope: 'machine',
    state: stateId.split('@')[0],
    summary: '',
    ...(representation.facts ?? {}),
    links,
    operator: state.representation,
    completed_steps: 0,
    ...over,
  } as OnboardingState;
}

/** @param state the state the runtime stands in @param isOnboarded whether the machine is set up */
function arrange(state: OnboardingState, isOnboarded = false): void {
  runtimeStore.set(
    makeRuntimeState({
      isOnboarded,
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
    }),
  );
  vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
}

/** @param next the state the runtime answers a step with @returns the spy on the one step call */
function stepSpy(next: OnboardingState) {
  return vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(next);
}

/** @returns the buttons drawn as the filled act */
function filledActs(): string[] {
  return screen
    .getAllByRole('button')
    .filter((button) => button.classList.contains('btn--primary'))
    .map((button) => button.textContent?.trim() ?? '');
}

/** @param label the label of a consent's line @returns the value beside it, or `null` */
function fieldValue(label: string): string | null {
  const box = screen.getByTestId('consent-box');
  const term = [...box.querySelectorAll('dt')].find((dt) => dt.textContent?.trim() === label);
  return term?.nextElementSibling?.textContent?.trim() ?? null;
}

/** @param language the language of the page */
function speak(language: 'en' | 'de'): void {
  currentLocale.set(language);
  messagesStore.set(loadMessages(language));
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('Not now on a consent (WR2-279)', () => {
  it('says nothing of a decline before one was pressed', () => {
    arrange(scenarioState('harness.consent'));
    render(OnboardingView);

    expect(screen.queryByText('Nothing was done.')).toBeNull();
  });

  it('keeps the screen of a needed consent and says under the title that nothing was done', async () => {
    const state = scenarioState('harness.consent');
    arrange(state);
    const step = stepSpy(state);
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));

    await waitFor(() => expect(screen.getByText('Nothing was done.')).toBeInTheDocument());
    expect(step).toHaveBeenCalledWith('no', { remember: false });
    const box = screen.getByTestId('consent-box');
    const line = within(box).getByText('Nothing was done.');
    expect(line.closest('[role="status"]')).not.toBeNull();
    // Under the title, above the fields, with the same answers.
    const heading = within(box).getByRole('heading');
    expect(heading.compareDocumentPosition(line) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(
      line.compareDocumentPosition(box.querySelector('dl') as Element) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(screen.getByRole('button', { name: 'Look for harnesses' })).toBeInTheDocument();
  });

  it('says it for the models too, in German', async () => {
    speak('de');
    const state = scenarioState('catalogue.consent');
    arrange(state);
    stepSpy(state);
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Nicht jetzt' }));

    await waitFor(() => expect(screen.getByText('Es wurde nichts getan.')).toBeInTheDocument());
  });

  it('says at the start that nothing was done after the automatic run was declined', async () => {
    arrange(scenarioState('auto.consent'));
    stepSpy(scenarioState('onboard.mode'));
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));

    await waitFor(() => expect(screen.getByTestId('steps-overview')).toBeInTheDocument());
    expect(screen.getByText('Nothing was done.').closest('[role="status"]')).not.toBeNull();
  });

  it('forgets the line with the next act', async () => {
    const state = scenarioState('harness.consent');
    arrange(state);
    const step = stepSpy(state);
    render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));
    await waitFor(() => expect(screen.getByText('Nothing was done.')).toBeInTheDocument());

    step.mockResolvedValue(scenarioState('harness.choose'));
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));

    await waitFor(() => expect(screen.queryByTestId('consent-box')).toBeNull());
    expect(screen.queryByText('Nothing was done.')).toBeNull();
  });

  it('does not say it where the setup goes on without an optional consent', async () => {
    arrange(scenarioState('roles.consent'));
    stepSpy(scenarioState('roles.review'));
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));

    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());
    expect(screen.queryByText('Nothing was done.')).toBeNull();
  });
});

describe('a consent with one answer (WR2-180)', () => {
  it.each(['auto.consent', 'harness.add-consent'])(
    'draws no lone choice in %s, and says that the consent is for this run only',
    (stateId) => {
      arrange(scenarioState(stateId));
      render(OnboardingView);

      expect(screen.queryAllByRole('radio')).toHaveLength(0);
      expect(screen.getByText('This consent is for this run only.')).toBeInTheDocument();
    },
  );

  it('draws no lone choice for a dictation method, and names the remembered answer on the act', async () => {
    const state = scenarioState('roles.speech-consent', { revision: 3 });
    arrange(state);
    const step = stepSpy(scenarioState('roles.speech-write'));
    render(OnboardingView);

    expect(screen.queryAllByRole('radio')).toHaveLength(0);
    expect(filledActs()).toEqual(["Yes, and don't ask again"]);
    expect(screen.getByText('You can withdraw it in the machine settings.')).toBeInTheDocument();
    expect(screen.queryByText('This consent is for this run only.')).toBeNull();

    await fireEvent.click(screen.getByRole('button', { name: "Yes, and don't ask again" }));

    expect(step).toHaveBeenCalledWith('yes_remember', {
      remember: true,
      kind: 'transcribe_browser',
      revision: 3,
    });
  });

  it('keeps both answers where the state offers both, yes chosen', () => {
    arrange(scenarioState('harness.consent'));
    render(OnboardingView);

    const choices = screen.getAllByRole('radio');
    expect(choices).toHaveLength(2);
    expect(choices[0]).toBeChecked();
    expect(screen.queryByText('This consent is for this run only.')).toBeNull();
  });

  it('offers no remembered answer where the state has no link for one', () => {
    const state = scenarioState('harness.consent');
    const links = { ...(state.links as Record<string, unknown>) };
    delete links.yes_remember;
    arrange({ ...state, links } as OnboardingState);
    render(OnboardingView);

    expect(screen.queryAllByRole('radio')).toHaveLength(0);
    expect(screen.getByText('This consent is for this run only.')).toBeInTheDocument();
  });

  it('lists what the automatic run installs and fetches', () => {
    arrange(scenarioState('auto.consent'));
    render(OnboardingView);

    expect(fieldValue('Installs')).toContain('the bundle of each harness it enrols');
    expect(fieldValue('Fetches')).toContain('the icons of the supported harnesses found');
  });

  it('labels both lines in German', () => {
    speak('de');
    arrange(scenarioState('auto.consent'));
    render(OnboardingView);

    expect(fieldValue('Installiert')).not.toBeNull();
    expect(fieldValue('Lädt')).not.toBeNull();
  });
});

describe('the consent for the models and the advice (WR2-194)', () => {
  it('shows both consents, each with what it runs and its tokens', () => {
    arrange(scenarioState('catalogue.consent'));
    render(OnboardingView);

    const items = screen.getAllByTestId('consent-item');
    expect(items).toHaveLength(2);
    expect(items[0]).toHaveTextContent('List the models of the enrolled harnesses');
    expect(items[0]).toHaveTextContent('claude models list, opencode models');
    expect(items[0]).toHaveTextContent('none');
    expect(items[1]).toHaveTextContent('Ask the steward which models suit which work');
    expect(items[1]).toHaveTextContent('steward on Claude Code · sonnet-5.5');
    expect(items[1]).toHaveTextContent('not known yet: first run');
  });

  it('names both in the filled act, and asks for both', async () => {
    arrange(scenarioState('catalogue.consent'));
    const step = stepSpy(scenarioState('catalogue.models'));
    render(OnboardingView);

    expect(filledActs()).toEqual(['List the models and ask the steward']);
    await fireEvent.click(screen.getByRole('button', { name: filledActs()[0] }));

    expect(step).toHaveBeenCalledWith('yes', { remember: false });
  });

  it('makes no advice a choice of the second consent, and the act follows it', async () => {
    arrange(scenarioState('catalogue.consent'));
    const step = stepSpy(scenarioState('catalogue.select'));
    render(OnboardingView);

    expect(screen.queryByTestId('consent-no-advice')).toBeNull();
    const group = screen.getByRole('radiogroup', {
      name: 'Ask the steward which models suit which work',
    });
    expect(within(group).getByRole('radio', { name: 'Yes' })).toBeChecked();
    await fireEvent.click(within(group).getByRole('radio', { name: 'No, without advice' }));

    expect(filledActs()).toEqual(['List the models']);
    await fireEvent.click(screen.getByRole('button', { name: 'List the models' }));

    expect(step).toHaveBeenCalledWith('no_advice', {});
  });

  it('speaks German in the du form', () => {
    speak('de');
    arrange(scenarioState('catalogue.consent'));
    render(OnboardingView);

    expect(filledActs()).toEqual(['Liste die Modelle auf und frag den Steward']);
    expect(screen.getAllByTestId('consent-item')[1]).toHaveTextContent(
      'steward auf Claude Code · sonnet-5.5',
    );
  });

  it('keeps the one block for a state that serves one consent', () => {
    const state = scenarioState('catalogue.consent');
    arrange({ ...state, consents: undefined } as OnboardingState);
    render(OnboardingView);

    expect(screen.queryAllByTestId('consent-item')).toHaveLength(0);
    expect(fieldValue('Runs')).toBe('claude models list, opencode models');
  });
});

describe('the consent to ask the steward (WR2-198)', () => {
  it('names the role, the harness and the model in the line of what runs', () => {
    arrange(scenarioState('roles.consent'));
    render(OnboardingView);

    expect(fieldValue('Runs')).toBe('steward on Claude Code · sonnet-5.5');
    expect(fieldValue('Model tokens')).toBe('not known yet: first run');
  });

  it('asks the question once', () => {
    arrange(scenarioState('roles.consent'));
    render(OnboardingView);

    expect(screen.getAllByText(/refine the defaults\?/)).toHaveLength(1);
  });

  it('keeps the line the runtime writes where it writes one', () => {
    arrange(scenarioState('roles.consent', { runs: 'a task of the steward' }));
    render(OnboardingView);

    expect(fieldValue('Runs')).toBe('a task of the steward');
  });
});

describe('the consent for a dictation method (WR2-202)', () => {
  it('labels where the audio goes Sends, never Runs', () => {
    arrange(scenarioState('roles.speech-consent'));
    render(OnboardingView);

    expect(fieldValue('Sends')).toContain('To the speech service of the browser you use');
    expect(fieldValue('Runs')).toBeNull();
  });

  it('asks for the one method the frame shows', () => {
    arrange(scenarioState('roles.speech-consent'));
    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent(
      'Allow this method for dictation?',
    );
  });

  it('uses the one German wording of the remembered answer', () => {
    speak('de');
    arrange(scenarioState('roles.speech-consent'));
    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent(
      'Diese Methode zum Diktieren erlauben?',
    );
    expect(filledActs()).toEqual(['Ja, und nicht wieder fragen']);
    expect(fieldValue('Sendet')).not.toBeNull();
  });
});

describe('the consent of a later run of the harnesses (WR2-209)', () => {
  it.each(['onboarding', 'fully-onboarded'] as const)(
    'shows what is looked for, where, what runs, what never happens and the tokens (%s)',
    (name) => {
      arrange(scenarioState('harness.consent@later', {}, name), true);
      render(OnboardingView);

      const first = scenarioState('harness.consent') as Record<string, unknown>;
      expect(fieldValue('Looks for')).toBe(first.looks_for);
      expect(fieldValue('In')).toBe(first.in);
      expect(fieldValue('Runs')).toBe(first.runs);
      expect(fieldValue('Never')).toBe(first.never);
      expect(fieldValue('Model tokens')).toBe(first.tokens);
    },
  );
});

describe('the consent of a later run on a page loaded again (PLAN-UI3-27)', () => {
  it.each([
    ['harness.consent@later', 'Look for harnesses on this machine again?', 1],
    ['roles.consent@later', 'Ask the steward about the role assignments?', 1],
  ] as const)('%s keeps its title and the way back it offers', (key, title, waysBack) => {
    // Opened by a Change of the automatic run's result: the machine is not set up yet, and what this
    // browser remembered of the Change is gone, so only the served aspect says it is a later run.
    arrange(scenarioState(key), false);

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent(title);
    expect(screen.queryAllByRole('button', { name: 'Back to the settings' })).toHaveLength(
      waysBack,
    );
  });
});

describe('two consents of one kind in a row (review, P14)', () => {
  it('starts the second consent with its own answer, not with the remembered one of the first', async () => {
    arrange(scenarioState('harness.consent'));
    // The content of the first consent under the id of another state: one kind, asked twice.
    stepSpy(scenarioState('harness.consent', { state: 'harness.add-consent' }));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('consent-remember'));
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));

    await waitFor(() =>
      expect(apiClient.stepOnboarding).toHaveBeenCalledWith('yes_remember', { remember: true }),
    );
    await waitFor(() => expect(screen.getByTestId('consent-remember')).not.toBeChecked());
  });

  it('never sends a remembered answer where the second state offers none', async () => {
    arrange(scenarioState('harness.consent'));
    const step = stepSpy(scenarioState('harness.add-consent', { kind: 'scan_harnesses' }));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('consent-remember'));
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));
    await waitFor(() =>
      expect(screen.getByText('This consent is for this run only.')).toBeInTheDocument(),
    );
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));

    await waitFor(() => expect(step).toHaveBeenLastCalledWith('yes', { remember: false }));
  });
});

describe('a consent asked again under the same id (PLAN-UI3-27)', () => {
  it('starts the later run’s consent with its own answer, although the state’s id and kind are those of the one before', async () => {
    arrange(scenarioState('harness.consent'));
    // A later run stands in the states of the first: the same id, the same kind, asked anew.
    const step = stepSpy(scenarioState('harness.consent@later'));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('consent-remember'));
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));
    await waitFor(() => expect(step).toHaveBeenCalledWith('yes_remember', { remember: true }));

    await waitFor(() => expect(screen.getByTestId('consent-remember')).not.toBeChecked());
    await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));
    await waitFor(() => expect(step).toHaveBeenLastCalledWith('yes', { remember: false }));
  });

  it('keeps the answer that is ticked while the same consent is read again', async () => {
    arrange(scenarioState('harness.consent'));
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('consent-remember'));

    const again = scenarioState('harness.consent');
    runtimeStore.update((store) => ({ ...store, onboarding: again, currentState: again as never }));
    await tick();

    expect(screen.getByTestId('consent-remember')).toBeChecked();
  });
});

describe('the harnesses the models’ consent names (PLAN-UI3-27)', () => {
  /**
   * Shows the scan of the harnesses and takes its act, which the runtime answers with the consent.
   *
   * @param consent the consent state the runtime answers with
   */
  async function fromTheScanTo(consent: OnboardingState): Promise<void> {
    // The scan lists every harness the profiles know: Codex is found, Antigravity is not.
    arrange(scenarioState('harness.choose'));
    stepSpy(consent);
    render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: /^Check 2 harnesses/ }));
    await waitFor(() => expect(screen.getAllByTestId('consent-item')).toHaveLength(2));
  }

  it('names no harness the scan found and nobody enrolled', async () => {
    await fromTheScanTo(scenarioState('catalogue.consent'));

    const item = screen.getAllByTestId('consent-item')[0];
    expect(item).toHaveTextContent('List the models of the enrolled harnesses');
    expect(item).not.toHaveTextContent('Codex');
    expect(item).not.toHaveTextContent('Antigravity');
  });

  it('names the harnesses the consent’s own state lists', async () => {
    await fromTheScanTo(
      scenarioState('catalogue.consent', {
        harnesses: [
          { harness_id: 'claude', name: 'Claude Code' },
          { harness_id: 'opencode', name: 'OpenCode' },
        ],
      }),
    );

    expect(screen.getAllByTestId('consent-item')[0]).toHaveTextContent(
      'List the models of Claude Code and OpenCode',
    );
  });
});

describe('the way back from a later run’s consent (PLAN-UI3-27)', () => {
  it('draws Back to the settings as a quiet act and takes the state’s own link for it', async () => {
    arrange(scenarioState('harness.consent@later'), true);
    const step = stepSpy(scenarioState('harness.consent@later'));
    render(OnboardingView);

    const back = screen.getByRole('button', { name: 'Back to the settings' });
    expect(back).not.toHaveClass('btn--primary');
    // It stands at the start of the one row of acts, before the answers.
    const row = screen.getByTestId('consent-box').querySelector('.wizard-page__footer');
    expect(row).toContainElement(back);
    expect(row?.querySelector('button')).toBe(back);
    await fireEvent.click(back);

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith(
        'step_out',
        expect.objectContaining({ reason: expect.any(String) }),
      ),
    );
    expect(step).toHaveBeenCalledTimes(1);
  });

  it('draws no way back on the consent of the first run, nor where a later run’s state offers none', () => {
    arrange(scenarioState('harness.consent'));
    const first = render(OnboardingView);
    expect(screen.queryByRole('button', { name: 'Back to the settings' })).toBeNull();
    first.unmount();

    const withoutWay = { ...scenarioState('roles.consent@later'), links: {} };
    arrange(withoutWay, true);
    render(OnboardingView);
    expect(screen.getByTestId('consent-box')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Back to the settings' })).toBeNull();
  });
});
