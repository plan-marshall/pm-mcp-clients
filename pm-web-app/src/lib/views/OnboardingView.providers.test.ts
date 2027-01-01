import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { tick } from 'svelte';
import OnboardingView from './OnboardingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { actSettled } from '../test/settled';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { ruleOf, withoutComments } from '../test/stylesheet';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { INPUT_STATES, screenNameFor } from './onboarding/screens';

/**
 * Steps ⑥ and ⑦ of the machine's setup, the credential store and the providers with their tokens,
 * and their later runs from the settings: each case arranges one state, renders the one route, and
 * asserts what a person sees and what the runtime is asked to do.
 */

/** Whether the browser of the case reached the machine by its loopback listener. */
const session = vi.hoisted(() => ({ loopback: true }));

vi.mock('../utils/loopback', async (original) => ({
  ...(await original<typeof import('../utils/loopback')>()),
  isLoopbackSession: () => session.loopback,
}));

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

/**
 * A state the case writes itself, with the link the runtime preselects.
 *
 * @param stateId the state's id
 * @param facts the members the state serves
 * @param links the ids of the links it offers
 * @param preselected the id of the preselected link, or none
 * @returns the state as the view receives it
 */
function ownState(
  stateId: string,
  facts: Record<string, unknown>,
  links: string[],
  preselected?: string,
): OnboardingState {
  return {
    scope: 'machine',
    state: stateId,
    summary: '',
    ...facts,
    // The way back of a later run leads to the settings, as the scenario's states name it.
    links: Object.fromEntries(
      links.map((id) => [
        id,
        {
          href: `/x/${id}`,
          next: id === 'back' || id === 'step_out' ? 'settings.choose' : stateId,
        },
      ]),
    ),
    operator: { links: links.map((id) => ({ id, preselected: id === preselected })) },
    completed_steps: 0,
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

/** @returns the spy on the one step call, answering with a state that draws */
function stepSpy() {
  return vi
    .spyOn(apiClient, 'stepOnboarding')
    .mockResolvedValue(scenarioState('providers.verify-consent'));
}

/** @returns the buttons drawn as the filled act */
function filledActs(): HTMLElement[] {
  return screen
    .getAllByRole('button')
    .filter((button) => button.classList.contains('btn--primary'));
}

/** @param language the language of the page */
function speak(language: 'en' | 'de'): void {
  currentLocale.set(language);
  messagesStore.set(loadMessages(language));
}

/** @returns the card's lists and footers whose own line shows, in the order of the page */
function footers(): HTMLElement[] {
  return screen.getAllByTestId('wizard-page-footer').filter((footer) => !footer.hidden);
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  session.loopback = true;
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('a token a provider needs (providers.credentials)', () => {
  it('draws providers.credentials as an input state, never as a read-only status (WR2-018)', () => {
    expect(INPUT_STATES['providers.credentials']).toBe('provider-token');
    expect(screenNameFor('providers.credentials')).toBe('provider-token');
  });

  it('shows the masked field with the one act Store and check it (WR2-018)', () => {
    arrange(scenarioState('providers.credentials'));

    render(OnboardingView);

    const field = screen.getByLabelText('Token');
    expect(field).toHaveAttribute('type', 'password');
    expect(field).toHaveAttribute('autocomplete', 'off');
    expect(field).toHaveValue('');
    // One act, the filled one; no way past the token.
    expect(filledActs().map((act) => act.textContent?.trim())).toEqual(['Store and check it']);
    expect(screen.queryByRole('button', { name: 'Continue' })).toBeNull();
    expect(screen.queryByRole('button', { name: 'Store the SonarCloud token' })).toBeNull();
    expect(screen.getByTestId('provider-token')).toHaveTextContent(
      'Will be stored in the credential store of this machine (macOS Keychain); it is never shown again and never reaches a model or a log.',
    );
  });

  it('sends the token as the body of the link the runtime preselects, and forgets it (WR2-018)', async () => {
    arrange(scenarioState('providers.credentials'));
    // The runtime answers with the same state: the field is still on the page, and must be empty.
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('providers.credentials'));

    render(OnboardingView);
    const field = screen.getByLabelText('Token');
    await fireEvent.input(field, { target: { value: 'squ_1234' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_1234' }));
    expect(step).toHaveBeenCalledTimes(1);
    // The token is never echoed: no element of the page holds it once it is sent.
    expect(document.body.textContent).not.toContain('squ_1234');
    expect(document.querySelector('input[value="squ_1234"]')).toBeNull();
    expect(screen.getByLabelText('Token')).toHaveValue('');
  });

  it('sends the token under the name token where the link names no field (WR2-018)', async () => {
    arrange(
      ownState('providers.credentials', { provider: 'SonarCloud' }, ['set:sonar'], 'set:sonar'),
    );
    const step = stepSpy();

    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_9' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_9' }));
  });

  it('names the field the link asks for, where it is not token (WR2-018)', async () => {
    const state = ownState('providers.credentials', { provider: 'SonarCloud' }, ['set:sonar']);
    (state as unknown as { operator: unknown }).operator = {
      links: [{ id: 'set:sonar', preselected: true, params: { secret: 'text[1..2000]' } }],
    };
    arrange(state);
    const step = stepSpy();

    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_7' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { secret: 'squ_7' }));
  });

  it('does not go on without a token, and says why (WR2-018)', async () => {
    arrange(scenarioState('providers.credentials'));
    const step = stepSpy();

    render(OnboardingView);
    const act = screen.getByRole('button', { name: 'Store and check it' });
    await fireEvent.click(act);

    expect(act).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByTestId('provider-token')).toHaveTextContent('Enter the token first.');
    expect(step).not.toHaveBeenCalled();
  });

  it('shows the command for a terminal in place of the field on a device of the network (WR2-018)', async () => {
    session.loopback = false;
    arrange(scenarioState('providers.credentials'));
    const read = vi.spyOn(apiClient, 'getOnboardingState');

    render(OnboardingView);

    const card = screen.getByTestId('provider-token');
    expect(screen.queryByLabelText('Token')).toBeNull();
    expect(card).toHaveTextContent('Tokens are entered on this machine only.');
    expect(card).toHaveTextContent('pm-operator credentials set sonar');
    expect(screen.queryByRole('button', { name: 'Store and check it' })).toBeNull();
    const reads = read.mock.calls.length;
    await fireEvent.click(screen.getByRole('button', { name: 'Check again' }));
    await waitFor(() => expect(read.mock.calls.length).toBeGreaterThan(reads));
  });

  it('speaks German in the du form (WR2-018)', () => {
    speak('de');
    arrange(scenarioState('providers.credentials'));

    render(OnboardingView);

    expect(screen.getByRole('button', { name: 'Speichere und prüfe es' })).toBeInTheDocument();
  });
});

describe('the move of the tokens to another store (store.confirm-move)', () => {
  it('names both stores and the number of tokens, and the act sends the move', async () => {
    arrange(scenarioState('store.confirm-move@later'), true);
    const step = stepSpy();

    render(OnboardingView);

    const card = screen.getByTestId('store-move');
    expect(card).toHaveTextContent('Move the tokens to files on this machine?');
    expect(card).toHaveTextContent(
      "3 tokens from the operating system's store to files on this machine",
    );
    await fireEvent.click(screen.getByRole('button', { name: 'Move 3 tokens' }));
    await waitFor(() => expect(step).toHaveBeenCalledWith('move', {}));
  });

  it('offers the step back to the choice and the way out to the settings as two acts', async () => {
    arrange(scenarioState('store.confirm-move@later'), true);
    const step = stepSpy();

    render(OnboardingView);

    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'Back to the settings' }));
    await waitFor(() => expect(step).toHaveBeenCalledWith('step_out', { reason: 'Went back to the settings' }));
  });

  it('says it in German', () => {
    speak('de');
    arrange(scenarioState('store.confirm-move@later'), true);

    render(OnboardingView);

    expect(screen.getByTestId('store-move')).toHaveTextContent(
      '3 Tokens vom Betriebssystem-Speicher in Dateien auf dieser Maschine',
    );
    expect(filledActs().map((act) => act.textContent?.trim())).toEqual(['Verschiebe 3 Tokens']);
  });
});

describe('the choice of the providers (providers.select)', () => {
  it('records the providers the operator chose, each with its variant (WR2-204, WR2-221)', async () => {
    arrange(scenarioState('providers.select'));
    const step = stepSpy();

    render(OnboardingView);
    await fireEvent.click(screen.getByRole('radio', { name: 'GitHub: native' }));
    await fireEvent.click(screen.getByTestId('provider-toggle-sonar'));
    await fireEvent.click(screen.getByTestId('providers-record'));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('set', {
        providers: [{ provider: 'github', variant: 'native' }],
      }),
    );
  });

  it('says of SonarCloud that its token is missing, as the runtime serves it (WR2-204)', () => {
    arrange(scenarioState('providers.select'));

    render(OnboardingView);

    const sonar = screen.getByTestId('provider-toggle-sonar').closest('li') as HTMLElement;
    expect(sonar).toHaveTextContent('token missing');
    expect(sonar).toHaveTextContent('native only');
    const github = screen.getByTestId('provider-toggle-github').closest('li') as HTMLElement;
    expect(github).toHaveTextContent('token stored');
    expect(github).not.toHaveTextContent('token missing');
  });
});

describe('the act of a consent', () => {
  it('keeps the kind’s act for a consent whose state has none of its own (WR2-205)', () => {
    arrange(scenarioState('providers.verify-consent'));

    render(OnboardingView);

    expect(filledActs().map((act) => act.textContent?.trim())).toEqual(['Check the providers']);
  });
});

describe('a provider whose check failed (providers.failed)', () => {
  it('fills Enter the token again and leaves going on without as the quiet act (WR2-206)', () => {
    arrange(scenarioState('providers.failed'));

    render(OnboardingView);

    expect(filledActs().map((act) => act.textContent?.trim())).toEqual(['Enter the token again']);
    const without = screen.getByRole('button', { name: 'Continue without' });
    expect(without).not.toHaveClass('btn--primary');
    // The fix stands with the other acts, on their row.
    const row = footers()[0];
    expect(row).toContainElement(screen.getByTestId('providers-failed-enter-token'));
    expect(row).toContainElement(without);
    expect(footers()).toHaveLength(1);
  });

  it('opens the token entry in place and takes no step for it (WR2-206)', async () => {
    arrange(scenarioState('providers.failed'));
    const step = stepSpy();

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));

    expect(screen.getByTestId('credential-entry')).toBeInTheDocument();
    expect(step).not.toHaveBeenCalled();
  });

  it('fills no act the runtime does not preselect (WR2-206, WC-181)', () => {
    arrange(
      ownState('providers.failed', { provider: 'SonarCloud', provider_id: 'sonar', cause: '401' }, [
        'fix_credential',
        'check_again',
        'continue_without',
      ]),
    );

    render(OnboardingView);

    expect(filledActs()).toEqual([]);
  });

  it('takes the runtime’s own way to the token where the state names no key (WR2-206)', async () => {
    arrange(
      ownState(
        'providers.failed',
        { provider: 'SonarCloud', cause: '401' },
        ['fix_credential', 'check_again', 'continue_without'],
        'fix_credential',
      ),
    );
    const step = stepSpy();

    render(OnboardingView);
    expect(screen.queryByTestId('providers-failed-enter-token')).toBeNull();
    await fireEvent.click(screen.getByRole('button', { name: 'Enter the token again' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('fix_credential', {}));
  });

  it('draws one line between the list and the acts where no token can be entered (WR2-347)', () => {
    arrange(
      ownState('providers.failed', { provider: 'SonarCloud', cause: '401' }, [
        'check_again',
        'continue_without',
      ]),
    );

    render(OnboardingView);

    // The list stands right before the row of the acts: the rule that takes the list's last line
    // away applies, and no empty part stands between the two.
    const list = screen.getByTestId('providers-failed').querySelector('dl') as HTMLElement;
    expect(list.nextElementSibling).toBe(footers()[0]);
    const css = withoutComments(
      fs.readFileSync(path.resolve(__dirname, 'onboarding/screens.css'), 'utf-8'),
    );
    expect(ruleOf(css, '.list-rows:has(+ .wizard-page__footer) > .list-row:last-child')).toMatch(
      /border-block-end:\s*0/,
    );
  });
});

describe('the end of the provider check (providers.verified)', () => {
  it('shows the result per provider and the plan that goes on (WR2-208)', () => {
    arrange(scenarioState('providers.verified'), true);

    render(OnboardingView);

    const card = screen.getByTestId('providers-verified');
    const github = within(card).getByText('GitHub').closest('.detail-row') as HTMLElement;
    expect(github).toHaveTextContent('ready');
    expect(github).not.toHaveTextContent('not ready');
    expect(card).toHaveTextContent('1 plan that waited for it goes on: fix-relay');
    expect(filledActs().map((act) => act.textContent?.trim())).toEqual(['Continue']);
  });

  it('offers Continue alone: the settings are where it leads, so no second act opens them', async () => {
    arrange(scenarioState('providers.verified'), true);
    const step = stepSpy();

    render(OnboardingView);

    const acts = within(screen.getByTestId('providers-verified')).getAllByRole('button');
    expect(acts.map((act) => act.textContent?.trim())).toEqual(['Continue']);
    await fireEvent.click(acts[0]);
    await waitFor(() => expect(step).toHaveBeenCalledWith('done', {}));
  });

  it('keeps the way to the settings where the state offers no Continue', () => {
    arrange(ownState('providers.verified', {}, ['settings']), true);

    render(OnboardingView);

    const acts = within(screen.getByTestId('providers-verified')).getAllByRole('button');
    expect(acts.map((act) => act.textContent?.trim())).toEqual(['Open the machine settings']);
  });

  it('says which provider is not ready, with its cause, and counts the plans (WR2-208)', () => {
    arrange(
      ownState(
        'providers.verified',
        {
          providers: [
            { provider: 'github', name: 'GitHub', ready: true },
            { provider: 'sonar', name: 'SonarCloud', ready: false, cause: '401 "Invalid token"' },
          ],
          plans: 'fix-relay,add-cache',
        },
        ['done'],
        'done',
      ),
      true,
    );

    render(OnboardingView);

    const card = screen.getByTestId('providers-verified');
    const sonar = within(card).getByText('SonarCloud').closest('.detail-row') as HTMLElement;
    expect(sonar).toHaveTextContent('not ready');
    expect(sonar).toHaveTextContent('401 "Invalid token"');
    expect(card).toHaveTextContent('2 plans that waited for it go on: fix-relay,add-cache');
  });

  it('says nothing of a plan where none waited (WR2-208)', () => {
    arrange(ownState('providers.verified', {}, ['done'], 'done'), true);

    render(OnboardingView);

    expect(screen.getByTestId('providers-verified')).not.toHaveTextContent('waited');
    expect(screen.queryByTestId('providers-verified-plans')).toBeNull();
  });
});

describe('a later run from the settings (the store, the providers, the models)', () => {
  it.each(['onboarding', 'fully-onboarded'] as const)(
    'shows both stores of a later run as in the first run, the present one chosen (WR2-019, %s)',
    (name) => {
      arrange(scenarioState('store.choose@later', {}, name), true);

      render(OnboardingView);

      expect(screen.getAllByRole('radio')).toHaveLength(2);
      expect(screen.getByRole('radio', { name: 'macOS Keychain' })).toBeChecked();
      expect(
        screen.getByRole('radio', { name: 'Files in ~/.plan-marshall-mcp/credentials/' }),
      ).not.toBeChecked();
      expect(filledActs().map((act) => act.textContent?.trim())).toEqual([
        'Keep the tokens in macOS Keychain',
      ]);
    },
  );

  it('chooses the present store, not the recommended one, and records what is chosen then (WR2-019)', async () => {
    const state = scenarioState('store.choose@later', { current: 'file' });
    arrange(state, true);
    const step = stepSpy();

    render(OnboardingView);

    expect(
      screen.getByRole('radio', { name: 'Files in ~/.plan-marshall-mcp/credentials/' }),
    ).toBeChecked();
    await fireEvent.click(screen.getByRole('radio', { name: 'macOS Keychain' }));
    await fireEvent.click(screen.getByTestId('store-record'));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set', { current: 'os' }));
  });

  it.each([
    // Neither the list nor the recorded value arrived: only then is nothing known.
    ['store.choose', {}],
    ['providers.select', { without: '', providers: [] }],
    ['catalogue.select', { models: [] }],
    ['roles.review', { set: '', roles: [] }],
    ['harness.choose', { add: '', remove: '', default: 'claude' }],
  ] as [string, Record<string, unknown>][])(
    'says that the recorded values of %s could not be read, and offers only the way back (WR2-019, WR2-221)',
    async (stateId, facts) => {
      arrange(ownState(stateId, facts, ['step_out', 'set'], 'set'), true);
      const step = stepSpy();

      render(OnboardingView);

      expect(screen.getByTestId('later-run-unread')).toHaveTextContent(
        'The recorded values could not be read. Nothing was changed.',
      );
      // No promise of values that are not there, and no act on nothing.
      expect(screen.getByTestId('wizard-page-card')).not.toHaveTextContent(
        'Your present values are filled in',
      );
      expect(filledActs()).toEqual([]);
      const acts = within(screen.getByTestId('wizard-page-card')).getAllByRole('button');
      expect(acts.map((act) => act.textContent?.trim())).toEqual(['Back to the settings']);
      await fireEvent.click(acts[0]);
      await waitFor(() =>
        expect(step).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
    },
  );

  it('shows a recorded value that names one entry twice as two rows', () => {
    arrange(
      ownState('catalogue.select', { allow: 'opus-5.5,opus-5.5' }, ['step_out', 'set'], 'set'),
      true,
    );

    render(OnboardingView);

    const card = screen.getByTestId('later-run-recorded');
    expect(
      within(card)
        .getAllByRole('listitem')
        .map((row) => row.textContent?.trim()),
    ).toEqual(['opus-5.5', 'opus-5.5']);
  });

  it('says it in German (WR2-221)', () => {
    speak('de');
    arrange(ownState('providers.select', { providers: [] }, ['step_out', 'set'], 'set'), true);

    render(OnboardingView);

    expect(screen.getByTestId('later-run-unread')).toHaveTextContent(
      'Die gespeicherten Werte konnten nicht gelesen werden. Es wurde nichts geändert.',
    );
  });

  it.each(['onboarding', 'fully-onboarded'] as const)(
    'proposes the recorded providers of a later run, and records what stays ticked (WR2-221, %s)',
    async (name) => {
      arrange(scenarioState('providers.select@later', {}, name), true);
      const step = stepSpy();

      render(OnboardingView);

      // GitHub is the recorded one; SonarCloud is available and was not chosen.
      expect(screen.getByRole('checkbox', { name: 'GitHub' })).toBeChecked();
      expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();
      expect(screen.getByRole('button', { name: 'Use 1 provider' })).toBeInTheDocument();
      await fireEvent.click(screen.getByRole('checkbox', { name: 'SonarCloud' }));
      await fireEvent.click(screen.getByRole('button', { name: 'Use 2 providers' }));

      await waitFor(() =>
        expect(step).toHaveBeenCalledWith('set', {
          providers: [
            { provider: 'github', variant: 'gh' },
            { provider: 'sonar', variant: 'native' },
          ],
        }),
      );
    },
  );

  it.each(['onboarding', 'fully-onboarded'] as const)(
    'proposes the recorded models of a later run (WR2-221, %s)',
    (name) => {
      arrange(scenarioState('catalogue.select@later', {}, name), true);

      render(OnboardingView);

      expect(
        screen.getAllByRole('checkbox').every((box) => (box as HTMLInputElement).checked),
      ).toBe(true);
      expect(screen.getByRole('button', { name: 'Allow 3 models' })).toBeEnabled();
      expect(screen.queryByTestId('later-run-unread')).toBeNull();
    },
  );

  it('keeps the first run’s choice of a store free of the later run’s words (WR2-019)', () => {
    arrange(scenarioState('store.choose'));

    render(OnboardingView);

    expect(screen.queryByTestId('later-run-unread')).toBeNull();
    expect(screen.getByRole('radio', { name: 'macOS Keychain' })).toBeChecked();
  });
});

describe('the review of the providers screens (PLAN-UI3-10, onboarding lane)', () => {
  /** @returns the token state as the scenario serves it, answering a step with itself */
  function refusedStep() {
    return vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('refused'));
  }

  it('offers the way back to the choice of the providers beside the one act (P2)', async () => {
    arrange(scenarioState('providers.credentials'));
    const step = stepSpy();

    render(OnboardingView);
    const back = screen.getByRole('button', { name: 'Back' });
    expect(back).not.toHaveClass('btn--primary');
    await fireEvent.click(back);

    await waitFor(() => expect(step).toHaveBeenCalledWith('back', {}));
  });

  it('draws the way back and every other act of the state on a device of the network too (P2)', async () => {
    session.loopback = false;
    const state = ownState(
      'providers.credentials',
      { provider: 'SonarCloud', provider_id: 'sonar' },
      ['back', 'continue_without', 'set:sonar'],
      'set:sonar',
    );
    arrange(state);
    const step = stepSpy();

    render(OnboardingView);

    // The act that stores the token needs the field, which is not here: it is not drawn.
    expect(screen.queryByRole('button', { name: 'Store and check it' })).toBeNull();
    expect(screen.getByRole('button', { name: 'Check again' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
    expect(filledActs()).toEqual([]);
    await fireEvent.click(screen.getByRole('button', { name: 'Continue without' }));
    await waitFor(() => expect(step).toHaveBeenCalledWith('continue_without', {}));
  });

  it('sends the token under the name of the secret the link asks for (P7)', async () => {
    const state = ownState('providers.credentials', { provider: 'SonarCloud' }, ['set:sonar']);
    (state as unknown as { operator: unknown }).operator = {
      links: [
        {
          id: 'set:sonar',
          preselected: true,
          params: { note: 'text[0..80]', pat: 'secret[1..200]' },
        },
      ],
    };
    arrange(state);
    const step = stepSpy();

    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_5' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { pat: 'squ_5' }));
  });

  it('masks the field again and keeps it empty after a refused send, and says the refusal at the field (P5)', async () => {
    arrange(scenarioState('providers.credentials'));
    const step = refusedStep();

    render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: 'Reveal secret' }));
    expect(screen.getByLabelText('Token')).toHaveAttribute('type', 'text');
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_bad' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));
    await waitFor(() => expect(step).toHaveBeenCalled());

    await waitFor(() =>
      expect(screen.getByLabelText('Token')).toHaveAttribute('aria-invalid', 'true'),
    );
    const field = screen.getByLabelText('Token');
    expect(field).toHaveAttribute('type', 'password');
    expect(field).toHaveValue('');
    expect(field).toHaveAccessibleDescription(/The step was refused; nothing changed/);
    expect(document.body.textContent).not.toContain('squ_bad');
  });

  it('takes the refusal from the field once a token is typed again (P5)', async () => {
    arrange(scenarioState('providers.credentials'));
    refusedStep();

    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_bad' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));
    await waitFor(() =>
      expect(screen.getByLabelText('Token')).toHaveAttribute('aria-invalid', 'true'),
    );
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 's' } });

    expect(screen.getByLabelText('Token')).not.toHaveAttribute('aria-invalid');
  });

  it('does not send on the Enter that ends a composition (P14)', async () => {
    arrange(scenarioState('providers.credentials'));
    const step = stepSpy();

    render(OnboardingView);
    const field = screen.getByLabelText('Token');
    await fireEvent.input(field, { target: { value: 'squ_1' } });
    // Safari: the confirming Enter comes after the composition ended, marked by the key code.
    await fireEvent.keyDown(field, { key: 'Enter', keyCode: 229 });
    expect(step).not.toHaveBeenCalled();

    await fireEvent.keyDown(field, { key: 'Enter' });
    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_1' }));
  });

  it('ticks no provider in a later run that records none in use (P4)', () => {
    arrange(scenarioState('providers.select@later', { use: '' }), true);

    render(OnboardingView);

    expect(screen.getByRole('checkbox', { name: 'GitHub' })).not.toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'SonarCloud' })).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Use 0 providers' })).toBeInTheDocument();
  });

  it.each([
    // A kind of store is written in words; the act still sends the kind the state named.
    [
      'store.choose',
      { current: 'os' },
      ["The operating system's store"],
      "Keep the tokens in the operating system's store",
      { current: 'os' },
    ],
    [
      'store.choose',
      { current: 'file' },
      ['Files on this machine'],
      'Keep the tokens in files on this machine',
      { current: 'file' },
    ],
    // A store this app has no words for stands as the state names it.
    [
      'store.choose',
      { current: 'Vault of the team' },
      ['Vault of the team'],
      'Keep the tokens in Vault of the team',
      { current: 'Vault of the team' },
    ],
    [
      'providers.select',
      { use: 'github, sonar', without: '' },
      ['github', 'sonar'],
      'Use 2 providers',
      {},
    ],
    [
      'catalogue.select',
      { allow: 'claude/opus-5.5,opencode/qwen-coder-32b' },
      ['claude/opus-5.5', 'opencode/qwen-coder-32b'],
      'Allow 2 models',
      {},
    ],
  ] as [string, Record<string, unknown>, string[], string, Record<string, unknown>][])(
    'shows what %s records where the runtime serves the value and no list, and claims nothing (P9)',
    async (stateId, facts, rows, act, body) => {
      arrange(ownState(stateId, facts, ['step_out', 'set'], 'set'), true);
      const step = stepSpy();

      render(OnboardingView);

      const card = screen.getByTestId('later-run-recorded');
      expect(screen.queryByTestId('later-run-unread')).toBeNull();
      expect(card).not.toHaveTextContent('could not be read');
      expect(card).not.toHaveTextContent('Change what you want');
      expect(
        within(card)
          .getAllByRole('listitem')
          .map((row) => row.textContent?.trim()),
      ).toEqual(rows);
      expect(card).toHaveTextContent(
        'This is what is recorded now. There is nothing else to choose from here.',
      );
      expect(within(card).getByRole('button', { name: 'Back to the settings' })).toBeVisible();
      await fireEvent.click(within(card).getByRole('button', { name: act }));
      await waitFor(() => expect(step).toHaveBeenCalledWith('set', body));
    },
  );

  it.each([
    ['providers.select', { use: '' }],
    ['catalogue.select', { allow: '' }],
  ] as [string, Record<string, unknown>][])(
    'says of %s that nothing is recorded where the value is empty, and offers only the way back (P9)',
    (stateId, facts) => {
      arrange(ownState(stateId, facts, ['step_out', 'set'], 'set'), true);

      render(OnboardingView);

      const card = screen.getByTestId('later-run-recorded');
      expect(card).toHaveTextContent('Nothing is recorded here yet.');
      expect(card).not.toHaveTextContent('could not be read');
      expect(within(card).queryAllByRole('listitem')).toEqual([]);
      expect(
        within(card)
          .getAllByRole('button')
          .map((button) => button.textContent?.trim()),
      ).toEqual(['Back to the settings']);
    },
  );

  it('says what is recorded in German (P9)', () => {
    speak('de');
    arrange(ownState('store.choose', { current: 'file' }, ['step_out', 'set'], 'set'), true);

    render(OnboardingView);

    expect(screen.getByTestId('later-run-recorded')).toHaveTextContent(
      'Das ist jetzt gespeichert. Hier gibt es nichts anderes zur Auswahl.',
    );
  });

  it.each([
    [
      'os',
      'Der Speicher des Betriebssystems',
      'Die Tokens im Speicher des Betriebssystems behalten',
    ],
    ['file', 'Dateien auf dieser Maschine', 'Die Tokens in Dateien auf dieser Maschine behalten'],
  ])('writes the recorded kind of store %s in German words', (kind, row, act) => {
    speak('de');
    arrange(ownState('store.choose', { current: kind }, ['step_out', 'set'], 'set'), true);

    render(OnboardingView);

    const card = screen.getByTestId('later-run-recorded');
    expect(
      within(card)
        .getAllByRole('listitem')
        .map((item) => item.textContent?.trim()),
    ).toEqual([row]);
    expect(within(card).getByRole('button', { name: act })).toBeVisible();
  });

  it.each(['onboarding', 'fully-onboarded'] as const)(
    'shows the recorded roles of a later run (P8, %s)',
    (name) => {
      arrange(scenarioState('roles.review@later', {}, name), true);

      render(OnboardingView);

      expect(screen.queryByTestId('later-run-unread')).toBeNull();
      expect(screen.getByTestId('role-change-outline')).toBeInTheDocument();
    },
  );

  it('says nothing of readiness for a checked provider whose row carries none (P14)', () => {
    arrange(
      ownState(
        'providers.verified',
        {
          providers: [
            { provider: 'github', name: 'GitHub' },
            { provider: 'sonar', name: 'SonarCloud', ready: false, cause: '401' },
          ],
        },
        ['done'],
        'done',
      ),
      true,
    );

    render(OnboardingView);

    const rows = within(screen.getByTestId('providers-verified')).getAllByRole('term');
    const github = rows[0].parentElement as HTMLElement;
    expect(github).toHaveTextContent('GitHub');
    expect(github).not.toHaveTextContent('ready');
    expect(github).not.toHaveTextContent('✗');
    expect(rows[1].parentElement).toHaveTextContent('not ready: 401');
  });

  it('names the store in a sentence that reads with every store name (P14)', () => {
    arrange(
      scenarioState('providers.credentials', {
        store: 'Files in ~/.plan-marshall-mcp/credentials/',
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('provider-token')).toHaveTextContent(
      'Will be stored in the credential store of this machine (Files in ~/.plan-marshall-mcp/credentials/); it is never shown again and never reaches a model or a log.',
    );
  });
});

describe('a token belongs to the provider it was typed for (PLAN-UI3-27)', () => {
  /**
   * @param id the provider's id, the key its token is stored under
   * @param name the provider's name
   * @returns the state that asks for the provider's token, as the scenario's does for SonarCloud
   */
  function tokenState(id: string, name: string): OnboardingState {
    return ownState(
      'providers.credentials',
      { provider: name, provider_id: id, store: 'macOS Keychain' },
      ['back', `set:${id}`],
      `set:${id}`,
    );
  }

  /**
   * @param id the provider's id
   * @param name the provider's name
   * @returns the state of the provider's failed check
   */
  function failedState(id: string, name: string): OnboardingState {
    return ownState(
      'providers.failed',
      { provider: name, provider_id: id, cause: '401' },
      ['fix_credential', 'check_again', 'continue_without'],
      'fix_credential',
    );
  }

  /** @param state the state a read finds: the same id, answered elsewhere meanwhile */
  function readFinds(state: OnboardingState): void {
    runtimeStore.update((store) => ({
      ...store,
      onboarding: state,
      currentState: state as never,
    }));
  }

  it('stands with the focus in the field of the second missing token (PLAN-UI3-31)', async () => {
    arrange(tokenState('github', 'GitHub'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(tokenState('sonar', 'SonarCloud'));
    render(OnboardingView);
    const field = screen.getByLabelText('Token');
    field.focus();
    await fireEvent.input(field, { target: { value: 'ghp_first' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:github', { token: 'ghp_first' }));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'SonarCloud needs a token' })).toBeInTheDocument(),
    );
    await waitFor(() => expect(screen.getByLabelText('Token')).toHaveFocus());
  });

  it('leaves the focus where the person moved it while a token is checked (PLAN-UI3-40)', async () => {
    arrange(tokenState('github', 'GitHub'));
    let answer: (state: OnboardingState) => void = () => {};
    vi.spyOn(apiClient, 'stepOnboarding').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    const elsewhere = document.createElement('button');
    document.body.append(elsewhere);
    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'ghp_first' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    elsewhere.focus();
    answer(tokenState('sonar', 'SonarCloud'));
    await screen.findByRole('heading', { name: 'SonarCloud needs a token' });
    await actSettled(vi.mocked(apiClient.stepOnboarding).mock.results[0]?.value);

    expect(elsewhere).toHaveFocus();
    elsewhere.remove();
  });

  it('empties the field and sends nothing when the state names another provider under a typed token', async () => {
    arrange(tokenState('github', 'GitHub'));
    const step = stepSpy();
    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'ghp_typed' } });

    // The terminal stored GitHub's token: the same state now asks for SonarCloud's.
    readFinds(tokenState('sonar', 'SonarCloud'));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'SonarCloud needs a token' })).toBeInTheDocument(),
    );

    const field = screen.getByLabelText('Token');
    expect(field).toHaveValue('');
    expect(field).toHaveAttribute('type', 'password');
    const act = screen.getByRole('button', { name: 'Store and check it' });
    expect(act).toHaveAttribute('aria-disabled', 'true');
    await fireEvent.click(act);
    await fireEvent.keyDown(field, { key: 'Enter' });
    // What is sent next is what is typed now: the one call, which carries nothing of GitHub's.
    await fireEvent.focus(field);
    await fireEvent.input(field, { target: { value: 'squ_now' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));
    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_now' }));
    expect(step).toHaveBeenCalledTimes(1);
    expect(JSON.stringify(step.mock.calls)).not.toContain('ghp_typed');
  });

  it('takes nothing into the next provider’s field until it is focused anew: the rest of a token typed for the one before lands nowhere', async () => {
    arrange(tokenState('github', 'GitHub'));
    const step = stepSpy();
    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'ghp_ty' } });
    readFinds(tokenState('sonar', 'SonarCloud'));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'SonarCloud needs a token' })).toBeInTheDocument(),
    );
    const field = screen.getByLabelText('Token');

    // The keys that were on their way for GitHub, and the Enter that ends them.
    await fireEvent.input(field, { target: { value: 'ped' } });
    await fireEvent.keyDown(field, { key: 'Enter' });

    await waitFor(() => expect(field).toHaveValue(''));
    expect(screen.getByRole('button', { name: 'Store and check it' })).toHaveAttribute(
      'aria-disabled',
      'true',
    );
    expect(step).not.toHaveBeenCalled();
    // A focus the operator gives the field is the new start: what is typed then is this provider's.
    await fireEvent.focus(field);
    await fireEvent.input(field, { target: { value: 'squ_now' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_now' }));
    expect(step).toHaveBeenCalledTimes(1);
  });

  it('takes what is typed into the next provider’s field at once where nothing was typed for the one before', async () => {
    arrange(tokenState('github', 'GitHub'));
    const step = stepSpy();
    render(OnboardingView);
    await tick();
    readFinds(tokenState('sonar', 'SonarCloud'));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'SonarCloud needs a token' })).toBeInTheDocument(),
    );

    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'squ_now' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store and check it' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('set:sonar', { token: 'squ_now' }));
  });

  it('masks the field of the next provider again, whatever the reveal stood at', async () => {
    arrange(tokenState('github', 'GitHub'));
    render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: 'Reveal secret' }));
    await fireEvent.input(screen.getByLabelText('Token'), { target: { value: 'ghp_typed' } });

    readFinds(tokenState('sonar', 'SonarCloud'));

    await waitFor(() => expect(screen.getByLabelText('Token')).toHaveAttribute('type', 'password'));
    expect(screen.getByLabelText('Token')).toHaveValue('');
  });

  it('keeps what is typed while the same provider is read again', async () => {
    arrange(tokenState('sonar', 'SonarCloud'));
    render(OnboardingView);
    const field = screen.getByLabelText('Token');
    await fireEvent.input(field, { target: { value: 'squ_typed' } });

    readFinds(tokenState('sonar', 'SonarCloud'));
    await tick();

    expect(screen.getByLabelText('Token')).toBe(field);
    expect(field).toHaveValue('squ_typed');
  });

  it('closes the token entry of a failed provider when the state names another, and stores nothing of it', async () => {
    arrange(failedState('github', 'GitHub'));
    const store = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    stepSpy();
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));
    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'ghp_typed' },
    });

    readFinds(failedState('sonar', 'SonarCloud'));
    await waitFor(() =>
      expect(screen.getByTestId('providers-failed')).toHaveTextContent('SonarCloud'),
    );

    // The entry of GitHub is gone with what was typed in it; SonarCloud's opens empty.
    expect(screen.queryByTestId('credential-entry')).toBeNull();
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));
    const field = screen.getByTestId('credential-secret-input');
    expect(field).toHaveValue('');
    await fireEvent.input(field, { target: { value: 'squ_now' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Store the secret' }));
    await waitFor(() => expect(store).toHaveBeenCalledWith('sonar', 'squ_now'));
    expect(store).toHaveBeenCalledTimes(1);
    expect(JSON.stringify(store.mock.calls)).not.toContain('ghp_typed');
  });

  it('says that the token is stored although its entry closes at once', async () => {
    arrange(failedState('sonar', 'SonarCloud'));
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    // The check that follows is still under way: the state stays for the moment.
    vi.spyOn(apiClient, 'stepOnboarding').mockReturnValue(new Promise(() => {}));
    render(OnboardingView);
    const status = within(screen.getByTestId('providers-failed-stored')).getByRole('status');
    expect(status).toHaveTextContent('');
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));
    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'squ_now' },
    });
    await fireEvent.click(screen.getByRole('button', { name: 'Store the secret' }));

    await waitFor(() => expect(screen.queryByTestId('credential-entry')).toBeNull());
    expect(status).toHaveTextContent('Stored on this machine.');
  });
});
