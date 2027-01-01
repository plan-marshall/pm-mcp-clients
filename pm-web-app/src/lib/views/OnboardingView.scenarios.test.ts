import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import { blockOf, ruleOf, withoutComments } from '../test/stylesheet';
import OnboardingView from './OnboardingView.svelte';
import { loadOnboardingState, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { resetRoleEditSession } from './onboarding/RolesReview.svelte';
import { headingTextsOf } from './onboarding/screens';

/**
 * The onboarding as a view test against the states `pm-mock-runtime` reports.
 *
 * Each case arranges the state the mock scenario is in, renders the one route, and asserts what
 * the operator sees and what the runtime is asked to do.
 */

function onboardingState(partial: Partial<OnboardingState>): OnboardingState {
  return {
    scope: 'machine',
    state: 'onboard.mode',
    summary: 'Set up this machine for plan-marshall',
    completed_steps: 0,
    links: {},
    ...partial,
  };
}

/**
 * The states of a machine that is set up: those read from a later run's key of the scenario
 * (`<state id>@later…`), where the mock reports the machine as set up, and those a case marks with
 * {@link onSetUpMachine}.
 */
const SET_UP_STATES = new WeakSet<OnboardingState>();

/**
 * @param state a state a case writes itself
 * @returns the same state, which {@link arrange} lets a machine that is set up stand in: a state
 *   of one of the steps is then a later run of its aspect
 */
function onSetUpMachine(state: OnboardingState): OnboardingState {
  SET_UP_STATES.add(state);
  return state;
}

/**
 * @param key a state as the scenario keys it
 * @returns the id the mock serves it under: the key without the mark of a later run (`@…`)
 */
function servedStateId(key: string): string {
  return key.split('@')[0];
}

function arrange(state: OnboardingState, completedSteps = 0): void {
  runtimeStore.set(
    makeRuntimeState({
      isInitialized: true,
      isPaired: true,
      isOnboarded: state.state === 'onboard.completed' || SET_UP_STATES.has(state),
      deviceLabel: 'Firefox on mbp-oliver',
      machineName: 'mbp-oliver',
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
      isRevoked: false,
      revokedReason: '',
      isOffline: false,
      isListenerClosed: false,
      completedSteps,
      activeStep: 1,
      unreadReportsCount: 0,
      openDecisionsCount: 0,
    }),
  );
  // The view pulls the state on mount; the mock reports the state this case arranges.
  vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
}

/**
 * The state the mock scenario reports, in the flat shape the API answers with.
 *
 * The round-trip cases read the scenario's own states and links, so the `next` a case expects is the
 * one `onboarding.json` declares. A change to that `next` is a change to the expectation, exactly
 * as the engine would follow it.
 *
 * @param stateId the state as the scenario keys it; a later run's is `<state id>@later…`
 * @returns the state as the view receives it, under the id the mock serves
 */
function scenarioState(stateId: string): OnboardingState {
  const state = scenario('onboarding').states[stateId];
  if (!state) throw new Error(`The onboarding scenario has no state ${stateId}`);
  const representation = state.representation as {
    scope?: { kind?: string };
    state?: { state_id?: string };
    facts?: Record<string, unknown>;
  };
  const links: Record<string, { href: string; next: string }> = {};
  for (const [id, link] of Object.entries(state.links ?? {})) {
    links[id] = { href: link.href ?? '', next: servedStateId(link.next) };
  }
  const served = onboardingState({
    scope: representation.scope?.kind ?? 'machine',
    state: representation.state?.state_id ?? servedStateId(stateId),
    ...(representation.facts ?? {}),
    links,
    // The runtime serves the whole operator envelope beside the flat members: its links carry the
    // mark of the preselected one.
    operator: state.representation,
    completed_steps: 0,
  } as Partial<OnboardingState>);
  return stateId.includes('@later') ? onSetUpMachine(served) : served;
}

/**
 * @param stateId the state the step leaves, as the scenario keys it
 * @param link the link the step takes
 * @returns the key of the state the scenario declares as the link's `next`: {@link scenarioState}
 *   reads it by that key and serves it under the id the mock serves
 */
function scenarioNext(stateId: string, link: string): string {
  const next = scenario('onboarding').states[stateId]?.links?.[link]?.next;
  if (!next) throw new Error(`The onboarding scenario's ${stateId} has no link ${link}`);
  return next;
}

describe('roles review minors (D3)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
    resetRoleEditSession();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    resetRoleEditSession();
  });

  function roleRow(partial: Record<string, unknown> = {}): Record<string, unknown> {
    return {
      role: 'plan',
      class: 'read_only',
      phase: 'planning',
      harness_id: 'claude',
      model_id: 'opus-5.5',
      effort: 'high',
      origin: 'default',
      ...partial,
    };
  }

  it('shows an effort the catalogue does not name as the value itself', async () => {
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');
    arrange(
      onboardingState({
        state: 'roles.review',
        roles: [roleRow({ effort: 'max' })],
        links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
      }),
    );

    try {
      render(OnboardingView);

      const row = screen.getByTestId('role-row-plan');
      // The engine defines the effort as what the harness accepts for the model, so an unknown
      // value is shown as the value — never a humanised word nor a raw key.
      expect(row).toHaveTextContent('max');
      expect(row).not.toHaveTextContent('Max');
      expect(row).not.toHaveTextContent('onboard.roles.effort');
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('drops the decision of a role a refresh no longer lists', async () => {
    const first = onboardingState({
      state: 'roles.review',
      roles: [
        roleRow({
          role: 'plan',
          departure: { harness_id: 'claude', model_id: 'sonnet-5', effort: 'medium' },
        }),
        roleRow({ role: 'implement' }),
      ],
      links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
    });
    arrange(first);

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-departure-accept-plan'));

    // A refresh that no longer lists the role: its decision must not travel.
    const refreshed = onboardingState({
      state: 'roles.review',
      roles: [roleRow({ role: 'implement' })],
      links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
    });
    runtimeStore.update((s) => ({ ...s, onboarding: refreshed, currentState: refreshed }));
    await tick();

    const stepSpy = vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(refreshed);
    await fireEvent.click(screen.getByTestId('roles-record'));

    expect(stepSpy).toHaveBeenCalledTimes(1);
    const body = stepSpy.mock.calls[0][1] as Record<string, unknown>;
    expect(body.departures ?? []).toEqual([]);
    expect(body.roles ?? []).toEqual([]);
  });

  it('offers the advisory only for a row the runtime gives one', () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        roles: [
          roleRow({ role: 'plan', advisory: { does: 'Plans', needs: 'Reasoning', why: 'Tier' } }),
          roleRow({ role: 'implement' }),
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('role-advisory-plan')).toBeInTheDocument();
    expect(screen.queryByTestId('role-advisory-implement')).toBeNull();
  });

  it('names one role in the save button', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        roles: [
          roleRow({ role: 'plan', departure: { harness_id: 'claude', model_id: 'sonnet-5' } }),
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
      }),
    );

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-departure-accept-plan'));

    expect(screen.getByTestId('roles-record')).toHaveTextContent('Save 1 role');
  });

  it('gives each row its own accessible names and marks the decision pressed', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        roles: [
          roleRow({
            role: 'plan',
            departure: { harness_id: 'claude', model_id: 'sonnet-5' },
            advisory: { does: 'Plans' },
          }),
          roleRow({ role: 'implement', departure: { harness_id: 'claude', model_id: 'sonnet-5' } }),
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
      }),
    );

    render(OnboardingView);

    expect(
      screen.getByRole('button', { name: 'Change the harness, model and effort of plan' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Change the harness, model and effort of implement' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Advisory for plan' })).toBeInTheDocument();

    const accept = screen.getByTestId('role-departure-accept-plan');
    expect(accept).toHaveAttribute('aria-pressed', 'false');
    await fireEvent.click(accept);
    expect(accept).toHaveAttribute('aria-pressed', 'true');

    await fireEvent.click(screen.getByTestId('role-change-plan'));
    expect(document.activeElement).toBe(screen.getByTestId('role-harness-plan'));
  });

  it('keeps the operator’s hand edits when the record act is refused', async () => {
    const state = onboardingState({
      state: 'roles.review',
      roles: [roleRow({ role: 'plan' })],
      links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
    });
    arrange(state);
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('roles_invalid'));

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-change-plan'));
    await fireEvent.input(screen.getByTestId('role-model-plan'), {
      target: { value: 'hand-typed-model' },
    });
    await fireEvent.click(screen.getByTestId('roles-record'));

    await waitFor(() =>
      expect(screen.getByTestId('role-model-plan')).toHaveValue('hand-typed-model'),
    );
  });

  it('keeps the operator’s hand edits across a remount after a refused validate', async () => {
    const state = onboardingState({
      state: 'roles.review',
      roles: [roleRow({ role: 'plan' })],
      links: { accept: { href: '/api/v1/onboarding/roles/record', next: 'onboard.summary' } },
    });
    arrange(state);

    const first = render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-change-plan'));
    await fireEvent.input(screen.getByTestId('role-model-plan'), {
      target: { value: 'hand-typed-model' },
    });
    first.unmount();

    // The refused validate brings the screen back: a remount must not lose the edit.
    render(OnboardingView);

    expect(screen.getByTestId('role-model-plan')).toHaveValue('hand-typed-model');
  });
});

describe('OnboardingView against the mock runtime states', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders the steps of the start screen in the message catalogue', () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        links: {
          auto: { href: '/api/v1/onboarding/auto', next: 'auto.consent' },
          begin: { href: '/api/v1/onboarding/language', next: 'language.choose' },
        },
      }),
    );

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Set up this machine for plan-marshall',
    );
    const steps = screen.getByTestId('steps-overview');
    expect(steps).toHaveTextContent('Language');
    expect(steps).toHaveTextContent('Harnesses');
    expect(steps).toHaveTextContent('Models');
    expect(steps).toHaveTextContent('Roles');
    expect(steps).toHaveTextContent('Credentials');
    expect(steps).toHaveTextContent('Providers');
    expect(steps).toHaveTextContent('Plans');
    expect(screen.getByRole('button', { name: /decide everything for me/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /begin with step 1/i })).toBeInTheDocument();
  });

  it('asks a consent with the fields the runtime states, and remembers only on request', async () => {
    arrange(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        kind: 'scan_harnesses',
        looks_for: 'claude, opencode, codex, agy',
        in: 'your PATH, ~/.local/bin',
        runs: '<program> --version on each one found',
        never: 'reads other files, starts a session, uses the network',
        tokens: 'none',
        links: {
          no: { href: '/api/v1/onboarding/harness/decline', next: 'harness.consent' },
          remember: { href: '/api/v1/onboarding/harness/consent', next: 'harness.choose' },
          yes: { href: '/api/v1/onboarding/harness/scan', next: 'harness.choose' },
        },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'harness.choose' }));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent(
      'Look for harnesses on this machine?',
    );
    expect(screen.getByText('claude, opencode, codex, agy')).toBeInTheDocument();
    expect(screen.getByText('<program> --version on each one found')).toBeInTheDocument();
    expect(screen.getByText('none')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('consent-remember'));
    await fireEvent.click(screen.getByRole('button', { name: /^look for harnesses$/i }));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('remember', { remember: true }));
  });

  it('says a consent is for this run only when it is never remembered', () => {
    arrange(
      onboardingState({
        state: 'auto.consent',
        summary: 'Decide everything for me?',
        kind: 'auto_run',
        links: {
          no: { href: '/api/v1/onboarding/auto-decline', next: 'onboard.mode' },
          yes: { href: '/api/v1/onboarding/auto/run', next: 'auto.run' },
        },
      }),
    );

    render(OnboardingView);

    expect(screen.getByText('This consent is for this run only.')).toBeInTheDocument();
    expect(screen.queryByTestId('consent-remember')).not.toBeInTheDocument();
  });

  it('asks a remembered-only speech consent with the remembered label and sends remember true', async () => {
    arrange({ ...scenarioState('roles.speech-consent'), revision: 3 });
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'roles.review' }));

    render(OnboardingView);

    // The remembered answer is the only one: the act names it, and no lone choice is drawn.
    expect(screen.queryAllByRole('radio')).toHaveLength(0);
    const primary = screen.getByRole('button', { name: "Yes, and don't ask again" });
    await fireEvent.click(primary);
    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('yes_remember', {
        remember: true,
        kind: 'transcribe_browser',
        revision: 3,
      }),
    );
  });

  it('shows the model at work with the role, harness, model and the tokens expected', () => {
    arrange(
      onboardingState({
        state: 'catalogue.advise',
        summary: 'The steward is advising',
        role: 'steward',
        harness: 'Claude Code',
        model: 'sonnet-5.5',
        tokens: 'about 50 k tokens',
        links: {},
      }),
    );

    render(OnboardingView);

    expect(screen.getByText(/steward is working on Claude Code/)).toBeInTheDocument();
    expect(screen.getByText('about 50 k tokens')).toBeInTheDocument();
    expect(screen.getByText(/you can leave this page/i)).toBeInTheDocument();
  });

  it('renders the choice of the models’ language and records it with the terminal’s', async () => {
    arrange(
      onboardingState({
        state: 'language.choose',
        summary: 'Choose your languages',
        interface: 'en',
        model: 'same',
        links: { set: { href: '/api/v1/onboarding/language/set', next: 'harness.consent' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'harness.consent' }));

    render(OnboardingView);

    expect(screen.getByTestId('language-screen')).toBeInTheDocument();
    expect(screen.getAllByLabelText('English').length).toBeGreaterThanOrEqual(1);
    expect(screen.getAllByLabelText('Deutsch').length).toBeGreaterThanOrEqual(1);
    expect(screen.getByTestId('language-record')).toHaveTextContent('Use English');

    await fireEvent.click(screen.getByTestId('language-record'));
    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('set', {
        language_interface: 'en',
        language_model: 'same',
      }),
    );
  });

  it('lists every found harness with its tokens and cannot choose one that cannot run workers', () => {
    arrange(
      onboardingState({
        state: 'harness.choose',
        summary: 'Choose the harnesses to enrol',
        harnesses: [
          {
            harness_id: 'claude',
            name: 'Claude Code',
            path: '~/.local/bin/claude',
            version: '2.4.1',
            found: true,
            supported: true,
            worker_eligible: true,
            token_usage: 'complete',
            default: true,
          },
          {
            harness_id: 'codex',
            name: 'Codex',
            path: '/opt/homebrew/bin/codex',
            version: '0.31.2',
            found: true,
            supported: true,
            worker_eligible: false,
            token_usage: 'not_reported',
          },
          {
            harness_id: 'agy',
            name: 'Antigravity',
            found: false,
            supported: false,
            worker_eligible: false,
            token_usage: 'not_reported',
          },
        ],
        links: { choose: { href: '/api/v1/onboarding/harness/choose', next: 'harness.probe' } },
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('harness-toggle-claude')).toBeChecked();
    expect(screen.getByTestId('harness-toggle-codex')).toBeDisabled();
    expect(screen.getByText('cannot run workers')).toBeInTheDocument();
    expect(screen.getByText('not found')).toBeInTheDocument();
    expect(screen.getByTestId('harness-check')).toHaveTextContent(
      'Check 1 harness, Claude Code the default',
    );
  });

  it('shows the failing harness with its cause and fix', () => {
    arrange(
      onboardingState({
        state: 'harness.blocked',
        summary: 'OpenCode is not ready',
        harness: 'opencode',
        cause: 'not logged in',
        fix: 'opencode auth login',
        links: {
          choose_again: { href: '/api/v1/onboarding/harness/choose', next: 'harness.choose' },
          leave_out: { href: '/api/v1/onboarding/harness/leave-out', next: 'harness.confirm' },
          recheck: { href: '/api/v1/onboarding/harness/recheck', next: 'harness.probe' },
        },
      }),
    );

    render(OnboardingView);

    // The state carries no `name` for the title's placeholder, only `harness` (the id), so the id
    // stands in the heading; the rows below name the harness.
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('opencode is not ready');
    expect(screen.getByText('not logged in')).toBeInTheDocument();
    expect(screen.getByText('opencode auth login')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /leave it out/i })).toBeInTheDocument();
  });

  it('allows the models a plan may use and names the count in tokens, never money', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [
          { harness_id: 'claude', model_id: 'opus-5.5', source: 'probe', recommended: true },
          { harness_id: 'claude', model_id: 'sonnet-5.5', source: 'probe' },
          { harness_id: 'opencode', model_id: 'qwen-coder-32b', source: 'operator' },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/set', next: 'catalogue.record' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'catalogue.record' }));

    render(OnboardingView);

    expect(screen.getByTestId('model-toggle-claude-opus-5.5')).toBeChecked();
    expect(screen.getByTestId('model-toggle-claude-sonnet-5.5')).not.toBeChecked();
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 2 models');

    await fireEvent.click(screen.getByTestId('models-record'));
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('set', {}));

    // Tokens, never money: no currency sign and no price appears anywhere on the screen.
    expect(screen.queryByText(/[$€£]/)).not.toBeInTheDocument();
  });

  it.each([
    [
      'the roles by their accept link',
      {
        state: 'roles.review',
        roles: [{ role: 'implement', harness_id: 'claude', model_id: 'sonnet-5.5' }],
        links: {
          back: { href: '/api/v1/onboarding/roles/back', next: 'catalogue.select' },
          accept: { href: '/api/v1/onboarding/roles/accept', next: 'store.choose' },
        },
      },
      'roles-record',
      'accept',
    ],
    [
      'the chosen store by its own link',
      {
        state: 'store.choose',
        stores: [
          { kind: 'os', name: 'Keychain', available: true },
          { kind: 'file', name: 'File', available: true, recommended: true },
        ],
        links: {
          os: { href: '/api/v1/onboarding/store/os', next: 'providers.select' },
          file: { href: '/api/v1/onboarding/store/file', next: 'providers.select' },
        },
      },
      'store-record',
      'file',
    ],
    [
      'the plan defaults by their accept link',
      {
        state: 'defaults.review',
        landing: 'landing.pull-request',
        method: 'method.test-first',
        asking: 'ask.key-points',
        links: {
          back: { href: '/api/v1/onboarding/defaults/back', next: 'providers.select' },
          accept: { href: '/api/v1/onboarding/defaults/accept', next: 'onboard.completed' },
        },
      },
      'defaults-record',
      'accept',
    ],
  ])('records %s', async (_case, partial, button, link) => {
    arrange(onboardingState(partial as Partial<OnboardingState>));
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'onboard.completed' }));
    render(OnboardingView);

    await fireEvent.click(await screen.findByTestId(button));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith(link, {}));
  });

  it('shows each plan-default axis with plain names, a sentence of meaning and no raw unit id', () => {
    arrange(
      onboardingState({
        state: 'defaults.review',
        summary: 'How should plans run on this machine?',
        landing: 'landing.pull-request',
        method: 'method.test-first',
        asking: 'ask.key-points',
        links: {
          accept: { href: '/api/v1/onboarding/defaults/accept', next: 'onboard.completed' },
        },
      }),
    );

    render(OnboardingView);

    const card = screen.getByTestId('defaults-screen');
    // Per axis: the name, one sentence of meaning, and the variants with their plain names.
    expect(card).toHaveTextContent('Landing');
    expect(card).toHaveTextContent("How a plan's work reaches the base branch.");
    expect(card).toHaveTextContent('Branch and Pull Request');
    expect(card).toHaveTextContent('review and merge on the provider');
    expect(card).toHaveTextContent('Commit on the base branch');
    expect(card).toHaveTextContent('Files only');
    expect(card).toHaveTextContent('Method');
    expect(card).toHaveTextContent('Test first');
    expect(card).toHaveTextContent('Tests after');
    expect(card).toHaveTextContent('Asking');
    expect(card).toHaveTextContent('At the key points');

    // The variant the runtime reports is the one chosen.
    expect(screen.getByRole('radio', { name: /Branch and Pull Request/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /Test first/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /At the key points/ })).toBeChecked();

    // Posture is a later run's line: the first run never offers it.
    expect(card).not.toHaveTextContent('Posture');

    // No raw unit id of the runtime reaches the page.
    for (const raw of ['landing.pull-request', 'method.test-first', 'ask.key-points']) {
      expect(document.body.textContent).not.toContain(raw);
    }
  });

  it('greys a variant the machine cannot run with its reason and records a changed axis', async () => {
    arrange(
      onboardingState({
        state: 'defaults.review',
        summary: 'How should plans run on this machine?',
        landing: 'landing.pull-request',
        method: 'method.test-first',
        asking: 'ask.key-points',
        unavailable: [
          {
            axis: 'landing',
            value: 'landing.main',
            reason: 'needs a protected base branch: none is known at machine level',
          },
        ],
        links: {
          accept: { href: '/api/v1/onboarding/defaults/accept', next: 'onboard.completed' },
        },
      } as Partial<OnboardingState>),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'onboard.completed' }));

    render(OnboardingView);

    // A variant that cannot run on this machine is disabled, and its reason stands beside it.
    expect(screen.getByRole('radio', { name: /Commit on the base branch/ })).toBeDisabled();
    expect(
      screen.getByText('needs a protected base branch: none is known at machine level'),
    ).toBeInTheDocument();
    // Nothing changed yet, so the button offers the shipped defaults.
    expect(screen.getByTestId('defaults-record')).toHaveTextContent('Use these defaults');

    // A changed line makes the button save the choices, and only the changed axis travels.
    await fireEvent.click(screen.getByRole('radio', { name: /Files only/ }));
    expect(screen.getByTestId('defaults-record')).toHaveTextContent('Save these choices');
    await fireEvent.click(screen.getByTestId('defaults-record'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('accept', { landing: 'landing.files' }),
    );
  });

  it('offers the posture on a later run only, preselected at Not set while it is unset', async () => {
    arrange(
      onSetUpMachine(
        onboardingState({
          state: 'defaults.review',
          summary: 'How should plans run on this machine?',
          landing: 'landing.pull-request',
          method: 'method.test-first',
          asking: 'ask.key-points',
          links: {
            accept: { href: '/api/v1/onboarding/defaults/accept', next: 'settings.record' },
          },
        }),
      ),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'settings.record' }));

    render(OnboardingView);

    const card = screen.getByTestId('defaults-screen');
    expect(card).toHaveTextContent('Posture');
    expect(card).toHaveTextContent('How full the plan');
    expect(screen.getByRole('radio', { name: /Not set: each plan asks/ })).toBeChecked();
    expect(card).not.toHaveTextContent('posture.unset');

    // The posture travels as its own bare value, and only because this line changed.
    await fireEvent.click(screen.getByRole('radio', { name: /^Full/ }));
    await fireEvent.click(screen.getByTestId('defaults-record'));
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('accept', { posture: 'full' }));
  });

  it('waits for an available variant when a refresh greys the chosen one', () => {
    arrange(
      onboardingState({
        state: 'defaults.review',
        summary: 'How should plans run on this machine?',
        landing: 'landing.main',
        method: 'method.test-first',
        asking: 'ask.key-points',
        unavailable: [
          { axis: 'landing', value: 'landing.main', reason: 'needs a protected base branch' },
        ],
        links: {
          accept: { href: '/api/v1/onboarding/defaults/accept', next: 'onboard.completed' },
        },
      } as Partial<OnboardingState>),
    );

    render(OnboardingView);

    // The chosen line is greyed now: the screen says why it cannot record it.
    expect(screen.getByTestId('defaults-record')).toBeDisabled();
    expect(screen.getByTestId('defaults-blocked')).toHaveTextContent(
      'Choose an available variant for Landing first.',
    );
  });

  it('preselects the posture the state records on a later run', () => {
    arrange(
      onSetUpMachine(
        onboardingState({
          state: 'defaults.review',
          summary: 'How should plans run on this machine?',
          landing: 'landing.pull-request',
          method: 'method.test-first',
          asking: 'ask.key-points',
          posture: 'standard',
          links: {
            accept: { href: '/api/v1/onboarding/defaults/accept', next: 'settings.record' },
          },
        }),
      ),
    );

    render(OnboardingView);

    expect(screen.getByRole('radio', { name: /^Standard/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /Not set: each plan asks/ })).not.toBeChecked();
  });

  it('groups the roles by phase, marks a departure and shows the advisory of a role', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        summary: 'Give every role a harness and a model',
        harnesses: [
          { harness_id: 'claude', name: 'Claude Code' },
          { harness_id: 'opencode', name: 'OpenCode' },
        ],
        roles: [
          {
            role: 'outline',
            class: 'read_only',
            phase: 'planning',
            harness_id: 'claude',
            model_id: 'opus-5.5',
            effort: 'high',
            origin: 'default',
            advisory: {
              does: 'Turns the refined request into deliverables and the plan lane.',
              needs: 'Deep reasoning over a large context; few tool calls.',
              why: 'A weak outline makes more work later than a frontier model takes here.',
              lower_tier: 'More loop-backs from the Q-Gate.',
              steward: 'no departure',
            },
          },
          {
            role: 'qgate',
            class: 'read_only',
            phase: 'review',
            harness_id: 'opencode',
            model_id: 'qwen-coder-32b',
            effort: '',
            origin: 'steward',
            default: { harness_id: 'claude', model_id: 'sonnet-5.5', effort: 'medium' },
            departure: {
              harness_id: 'opencode',
              model_id: 'qwen-coder-32b',
              effort: '',
              reason: 'reads only; a fast model suffices',
            },
            advisory: {
              does: 'Checks the artifacts against the plan.',
              needs: 'A steady reader of long documents.',
              why: 'The default sits above what the checks need.',
              lower_tier: 'Not qualified for the frontier tier.',
              steward: 'reads only; a fast model suffices',
            },
          },
          {
            role: 'screener',
            class: 'zero_tool',
            phase: 'review',
            harness_id: '',
            model_id: '',
            effort: '',
            origin: 'unmet',
            advisory: {
              does: 'Sorts the entry the operator hands over.',
              needs: 'A fast model of the zero-tool class.',
              why: 'The tier is not met by any chosen model.',
              lower_tier: 'none',
              steward: 'no departure',
            },
          },
        ],
        links: {
          ask_steward: { href: '/api/v1/onboarding/roles/consent', next: 'roles.consent' },
          accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' },
        },
      }),
    );

    render(OnboardingView);

    const card = screen.getByTestId('roles-screen');
    // The roles are grouped by the phase they serve.
    expect(card).toHaveTextContent('Planning');
    expect(card).toHaveTextContent('Review');
    expect(screen.getByTestId('roles-phase-planning')).toContainElement(
      screen.getByTestId('role-row-outline'),
    );
    expect(screen.getByTestId('roles-phase-review')).toContainElement(
      screen.getByTestId('role-row-qgate'),
    );

    // Each row names its harness (by the name the state reports), model and effort.
    const outline = screen.getByTestId('role-row-outline');
    expect(outline).toHaveTextContent('outline');
    expect(outline).toHaveTextContent('Claude Code');
    expect(outline).toHaveTextContent('opus-5.5');
    expect(outline).toHaveTextContent('high');
    expect(outline).toHaveTextContent('Default');

    // A departure is marked, names what the steward proposes, and carries its own accept and reject.
    const qgate = screen.getByTestId('role-row-qgate');
    expect(qgate).toHaveTextContent('Departure from the steward');
    expect(screen.getByTestId('role-departure-proposed-qgate')).toHaveTextContent(
      'Proposed: OpenCode · qwen-coder-32b',
    );
    expect(screen.getByTestId('role-departure-proposed-qgate')).toHaveTextContent(
      'reads only; a fast model suffices',
    );
    expect(screen.getByTestId('role-departure-accept-qgate')).toBeInTheDocument();
    expect(screen.getByTestId('role-departure-reject-qgate')).toBeInTheDocument();
    // The overview counts the roles the default assignment covers, and never says all while one
    // role departs and one stands open.
    expect(card).toHaveTextContent('The default assignment is applied to 1 of 3 roles.');
    // The class of each role is a word, never the state's own enum.
    expect(screen.getByTestId('role-row-qgate')).toHaveTextContent('reads only');
    expect(card).not.toHaveTextContent('read_only');

    // The advisory of a role opens in place, with what it does and what it needs.
    await fireEvent.click(screen.getByTestId('role-advisory-outline'));
    const advisory = screen.getByTestId('role-advisory-body-outline');
    expect(advisory).toHaveTextContent('Deep reasoning over a large context; few tool calls.');
    expect(advisory).toHaveTextContent('More loop-backs from the Q-Gate.');

    // An unmet role stands empty and assignable, and the record button waits for it.
    const screener = screen.getByTestId('role-row-screener');
    expect(screener).toHaveTextContent('Open');
    expect(screener).toHaveTextContent('no harness');
    expect(screen.getByTestId('role-change-screener')).toBeInTheDocument();
    expect(screen.getByTestId('roles-record')).toBeDisabled();
    expect(screen.getByTestId('roles-record')).toHaveTextContent('Assign the 1 open role first');
  });

  it('decides a departure per role and records a role changed by hand', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        summary: 'Give every role a harness and a model',
        roles: [
          {
            role: 'qgate',
            class: 'read_only',
            phase: 'review',
            harness_id: 'opencode',
            model_id: 'qwen-coder-32b',
            effort: '',
            origin: 'steward',
            departure: {
              harness_id: 'opencode',
              model_id: 'qwen-coder-32b',
              effort: '',
              reason: 'reads only; a fast model suffices',
            },
          },
          {
            role: 'implement',
            class: 'write',
            phase: 'execution',
            harness_id: 'claude',
            model_id: 'sonnet-5.5',
            effort: 'medium',
            origin: 'default',
          },
        ],
        links: {
          ask_steward: { href: '/api/v1/onboarding/roles/consent', next: 'roles.consent' },
          accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' },
        },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'store.choose' }));

    render(OnboardingView);

    // The steward is one act; a departure is taken or left per role.
    expect(screen.getByTestId('roles-ask-steward')).toHaveTextContent('Ask the steward');
    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));
    expect(screen.getByTestId('role-row-qgate')).toHaveTextContent('Departure accepted');

    // The operator changes a role's harness, model and effort in place.
    await fireEvent.click(screen.getByTestId('role-change-implement'));
    await fireEvent.change(screen.getByTestId('role-harness-implement'), {
      target: { value: 'opencode' },
    });
    await fireEvent.input(screen.getByTestId('role-model-implement'), {
      target: { value: 'qwen-coder-32b' },
    });
    await fireEvent.change(screen.getByTestId('role-effort-implement'), {
      target: { value: 'low' },
    });
    expect(screen.getByTestId('role-row-implement')).toHaveTextContent('Changed');

    await fireEvent.click(screen.getByTestId('roles-record'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('accept', {
        departures: [{ role: 'qgate', decision: 'accept' }],
        roles: [
          {
            role: 'implement',
            harness_id: 'opencode',
            model_id: 'qwen-coder-32b',
            effort: 'low',
          },
        ],
      }),
    );
  });

  it('shows the failed provider under Provider, with its token entry and the three acts', async () => {
    arrange(
      onboardingState({
        state: 'providers.failed',
        summary: 'The provider could not be verified',
        provider: 'SonarCloud',
        provider_id: 'sonar',
        cause: '401 "Invalid token"',
        fix: 'enter the token again',
        links: {
          check_again: {
            href: '/api/v1/onboarding/providers/check-again',
            next: 'providers.verify',
          },
          continue_without: {
            href: '/api/v1/onboarding/providers/continue-without',
            next: 'providers.record',
          },
        },
      } as Partial<OnboardingState>),
    );

    render(OnboardingView);

    const card = screen.getByTestId('providers-failed');
    // What the state is about: one provider, under the label Provider.
    expect(card).toHaveTextContent('Provider');
    expect(card).toHaveTextContent('SonarCloud');
    expect(card).toHaveTextContent('401 "Invalid token"');

    // "Enter the token again" opens the token entry for that provider.
    expect(screen.queryByTestId('credential-entry')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));
    expect(screen.getByTestId('credential-entry')).toBeInTheDocument();
    expect(screen.getByTestId('credential-secret-input')).toBeInTheDocument();

    // The other two acts are the state's own links, in its words.
    expect(screen.getByRole('button', { name: 'Check again' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Continue without' })).toBeInTheDocument();
  });

  it('offers no token entry for a provider whose state names no id', () => {
    arrange(
      onboardingState({
        state: 'providers.failed',
        summary: 'The provider could not be verified',
        provider: 'SonarCloud',
        cause: '401 "Invalid token"',
        links: {
          check_again: {
            href: '/api/v1/onboarding/providers/check-again',
            next: 'providers.verify',
          },
        },
      } as Partial<OnboardingState>),
    );

    render(OnboardingView);

    // Storing a token under a guessed key would put it where the check never looks.
    expect(screen.getByTestId('providers-failed')).toHaveTextContent('SonarCloud');
    expect(screen.queryByTestId('providers-failed-enter-token')).not.toBeInTheDocument();
  });

  it('rejects a departure and returns the row to the default of the role', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        summary: 'Give every role a harness and a model',
        roles: [
          {
            role: 'qgate',
            class: 'read_only',
            phase: 'review',
            harness_id: 'opencode',
            model_id: 'qwen-coder-32b',
            effort: '',
            origin: 'steward',
            default: { harness_id: 'claude', model_id: 'sonnet-5.5', effort: 'medium' },
            departure: {
              harness_id: 'opencode',
              model_id: 'qwen-coder-32b',
              effort: '',
              reason: 'reads only; a fast model suffices',
            },
          },
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'store.choose' }));

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-departure-reject-qgate'));

    const row = screen.getByTestId('role-row-qgate');
    expect(row).toHaveTextContent('Default');
    expect(row).toHaveTextContent('claude · sonnet-5.5');

    await fireEvent.click(screen.getByTestId('roles-record'));

    // The decision is the record; the row is no hand change of its own.
    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('accept', {
        departures: [{ role: 'qgate', decision: 'reject' }],
      }),
    );
  });

  it('marks a role changed by hand after rejecting its departure', async () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        summary: 'Give every role a harness and a model',
        roles: [
          {
            role: 'qgate',
            class: 'read_only',
            phase: 'review',
            harness_id: 'opencode',
            model_id: 'qwen-coder-32b',
            effort: '',
            origin: 'steward',
            default: { harness_id: 'claude', model_id: 'sonnet-5.5', effort: 'medium' },
            departure: {
              harness_id: 'opencode',
              model_id: 'qwen-coder-32b',
              effort: '',
              reason: 'reads only; a fast model suffices',
            },
          },
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' } },
      }),
    );

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-departure-reject-qgate'));
    const row = screen.getByTestId('role-row-qgate');
    expect(row).toHaveTextContent('Default');

    await fireEvent.click(screen.getByTestId('role-change-qgate'));
    await fireEvent.input(screen.getByTestId('role-model-qgate'), {
      target: { value: 'custom-model' },
    });

    expect(row).toHaveTextContent('Changed');
    expect(row).toHaveTextContent('claude · custom-model');
  });

  it('marks a role the validation refused with its reason', () => {
    arrange(
      onboardingState({
        state: 'roles.review',
        summary: 'Give every role a harness and a model',
        roles: [
          {
            role: 'outline',
            class: 'read_only',
            phase: 'planning',
            harness_id: 'claude',
            model_id: 'opus-5.5',
            effort: 'high',
            validation: 'no model of that tier on this harness',
          },
        ],
        links: { accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' } },
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('role-validation-outline')).toHaveTextContent(
      'Not accepted: no model of that tier on this harness',
    );
  });

  it('drops a decision whose proposal the state reports differently', async () => {
    const rolesWith = (reason: string) => [
      {
        role: 'qgate',
        class: 'read_only',
        phase: 'review',
        harness_id: 'opencode',
        model_id: 'qwen-coder-32b',
        effort: '',
        origin: 'steward',
        default: { harness_id: 'claude', model_id: 'sonnet-5.5', effort: 'medium' },
        departure: {
          harness_id: 'opencode',
          model_id: 'qwen-coder-32b',
          effort: '',
          reason,
        },
      },
    ];
    const first = onboardingState({
      state: 'roles.review',
      summary: 'Give every role a harness and a model',
      roles: rolesWith('reads only; a fast model suffices'),
      links: { accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' } },
    });
    arrange(first);
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(first);

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));
    expect(screen.getByTestId('role-row-qgate')).toHaveTextContent('Departure accepted');

    // A refresh reports another proposal for the same role: the old decision no longer holds.
    const refreshed = onboardingState({
      state: 'roles.review',
      summary: 'Give every role a harness and a model',
      roles: rolesWith('the checks grew; a stronger model is needed'),
      links: { accept: { href: '/api/v1/onboarding/roles/validate', next: 'store.choose' } },
    });
    runtimeStore.update((store) => ({
      ...store,
      onboarding: refreshed,
      currentState: refreshed as never,
    }));

    await waitFor(() =>
      expect(screen.getByTestId('role-row-qgate')).not.toHaveTextContent('Departure accepted'),
    );
    expect(screen.getByTestId('role-row-qgate')).toHaveTextContent('Departure from the steward');
  });

  it('shows the provider that failed with its cause and fix, and tries again by its link', async () => {
    arrange(
      onboardingState({
        state: 'providers.failed',
        summary: 'The provider could not be reached',
        provider: 'github',
        cause: 'the token was refused',
        fix: 'gh auth login',
        links: { retry: { href: '/api/v1/onboarding/providers/retry', next: 'providers.select' } },
      } as Partial<OnboardingState>),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'providers.select' }));
    render(OnboardingView);

    expect(await screen.findByText('github')).toBeInTheDocument();
    expect(screen.getByText('the token was refused')).toBeInTheDocument();
    expect(screen.getByText('gh auth login')).toBeInTheDocument();
    const [retry] = screen
      .getAllByRole('button')
      .filter((candidate) => candidate.closest('.state-card__actions'));
    await fireEvent.click(retry);
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('retry', {}));
  });

  it('names how to install each known harness at harness.none, with recheck and add only', () => {
    arrange(
      onboardingState({
        state: 'harness.none',
        summary: 'Looked for claude, opencode in your PATH. Nothing was found.',
        known: [
          {
            harness_id: 'claude',
            install_hint: 'docs.anthropic.com/en/docs/claude-code/setup',
          },
          { harness_id: 'opencode', install_hint: 'opencode.ai/docs/' },
        ],
        links: {
          recheck: { href: '/api/v1/onboarding/harness/recheck', next: 'harness.scan' },
          add: { href: '/api/v1/onboarding/harness/add', next: 'harness.add' },
        },
      }),
    );

    render(OnboardingView);

    // The heading is the catalogue's; the runtime's English sentence is not printed under it.
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('No harness found');
    expect(
      screen.queryByText('Looked for claude, opencode in your PATH. Nothing was found.'),
    ).toBeNull();

    // Each known profile's install hint, and only the two links the catalogue names.
    const install = screen.getByTestId('harness-none-install');
    expect(install).toHaveTextContent('docs.anthropic.com/en/docs/claude-code/setup');
    expect(install).toHaveTextContent('opencode.ai/docs/');
    expect(screen.getByRole('button', { name: 'Check again' })).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Add a harness that is not listed' }),
    ).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /later/i })).toBeNull();
    expect(screen.queryByTestId('harness-none-failures')).not.toBeInTheDocument();
  });

  it('renders the install hints and both links in German, the heading from the catalogue', async () => {
    const { setLocale, messagesStore } = await import('../i18n');
    const { loadMessages } = await import('../../test/catalogue-fixture');
    messagesStore.set(loadMessages('de'));
    await setLocale('de');
    arrange(
      onboardingState({
        state: 'harness.none',
        summary: 'Nichts gefunden.',
        known: [
          { harness_id: 'claude', install_hint: 'docs.anthropic.com/en/docs/claude-code/setup' },
        ],
        links: {
          recheck: { href: '/api/v1/onboarding/harness/recheck', next: 'harness.scan' },
          add: { href: '/api/v1/onboarding/harness/add', next: 'harness.add' },
        },
      }),
    );

    try {
      render(OnboardingView);

      expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Kein Harness gefunden');
      expect(screen.getByTestId('harness-none-install')).toHaveTextContent(
        'docs.anthropic.com/en/docs/claude-code/setup',
      );
      expect(screen.getByRole('button', { name: 'Erneut prüfen' })).toBeInTheDocument();
      expect(
        screen.getByRole('button', { name: 'Ein Harness hinzufügen, das nicht gelistet ist' }),
      ).toBeInTheDocument();
    } finally {
      messagesStore.set(loadMessages('en'));
      await setLocale('en');
    }
  });

  it('prints the summary only when it differs from the catalogue heading', () => {
    arrange(
      onboardingState({
        state: 'harness.none',
        summary: 'No harness found',
        known: [
          { harness_id: 'claude', install_hint: 'docs.anthropic.com/en/docs/claude-code/setup' },
        ],
      }),
    );

    render(OnboardingView);

    // The runtime's summary repeats the heading: it is not printed twice, and the install hint is
    // still the explanation under it.
    expect(screen.getAllByText('No harness found')).toHaveLength(1);
    expect(screen.getByTestId('harness-none-install')).toHaveTextContent(
      'docs.anthropic.com/en/docs/claude-code/setup',
    );
  });

  it('names the aspect of a change link whose line the result does not report', () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [{ aspect: 'language', value: 'Deutsch, models too', reason: 'detected' }],
        links: {
          'change:language': {
            href: '/api/v1/onboarding/settings/reconfigure/language',
            next: 'language.choose',
          },
          'change:roles': {
            href: '/api/v1/onboarding/settings/reconfigure/roles',
            next: 'roles.review',
          },
          done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' },
        },
      }),
    );

    render(OnboardingView);

    // The row's act and the orphan link's act are told apart by the aspect each opens.
    const table = within(screen.getByTestId('auto-result'));
    expect(table.getByRole('button', { name: 'Change Language' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Change Roles' })).toBeInTheDocument();
    expect(table.getAllByRole('button', { name: /^change /i })).toHaveLength(1);
  });

  it('keeps a state the runtime reported while a step was still in flight', async () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        summary: 'Set up this machine for plan-marshall',
        links: { begin: { href: '/api/v1/onboarding/language', next: 'language.choose' } },
      }),
    );
    let answer: ((state: OnboardingState) => void) | undefined;
    vi.spyOn(apiClient, 'stepOnboarding').mockReturnValue(
      new Promise<OnboardingState>((resolve) => {
        answer = resolve;
      }) as never,
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: /begin with step 1/i }));

    // A step-completed event refreshes the state while the step's own answer is still on its way.
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      onboardingState({ state: 'harness.probe', summary: 'Checking 2 harnesses' }),
    );
    await loadOnboardingState();

    // The older answer must not overwrite the newer state.
    answer?.(onboardingState({ state: 'language.choose', summary: 'Choose your languages' }));
    await waitFor(() => expect(get(runtimeStore).onboarding?.summary).toBe('Checking 2 harnesses'));
  });

  it('shows the automatic run result per aspect and continues', async () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [
          { aspect: 'language', value: 'Deutsch, models too', reason: 'detected' },
          { aspect: 'harness', value: 'Claude Code 2.4.1 (default)', reason: 'all_supported' },
        ],
        links: { done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' } },
      }),
    );

    render(OnboardingView);

    const result = screen.getByTestId('auto-result');
    expect(result).toHaveTextContent('Deutsch, models too');
    expect(result).toHaveTextContent('every supported one, the first the default');
    expect(screen.getByRole('button', { name: 'Finish' })).toBeInTheDocument();
  });

  it('offers a Change per row of auto.result that opens that aspect again', async () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [
          { aspect: 'language', value: 'Deutsch, models too', reason: 'detected' },
          { aspect: 'harness', value: 'Claude Code 2.4.1 (default)', reason: 'all_supported' },
          { aspect: 'store', value: 'macOS Keychain', reason: 'detected' },
        ],
        links: {
          'change:language': {
            href: '/api/v1/onboarding/settings/reconfigure/language',
            next: 'language.choose',
          },
          'change:harness': {
            href: '/api/v1/onboarding/settings/reconfigure/harnesses',
            next: 'harness.consent',
          },
          done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' },
        },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'auto.result' }));

    render(OnboardingView);

    // One Change per line the state can run again, named after that line; the credentials line
    // offers none because the state carries no link for it. The phone list repeats the same acts.
    const changes = within(screen.getByTestId('auto-result')).getAllByRole('button', {
      name: /^change /i,
    });
    expect(changes).toHaveLength(2);
    expect(changes[0]).toHaveAccessibleName('Change Language');
    expect(changes[1]).toHaveAccessibleName('Change Harnesses');
    expect(screen.getByTestId('auto-result')).toHaveTextContent('Credentials');

    await fireEvent.click(changes[1]);
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('change:harness', {}));
  });

  it('runs a Change from auto.result through the aspect and back to auto.result', async () => {
    const result = onboardingState({
      state: 'auto.result',
      summary: 'Everything is decided.',
      results: [{ aspect: 'language', value: 'Deutsch, models too', reason: 'detected' }],
      links: {
        'change:language': {
          href: '/api/v1/onboarding/settings/reconfigure/language',
          next: 'language.choose',
        },
        done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' },
      },
    });
    arrange(result);
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValueOnce(
        onboardingState({
          state: 'language.choose',
          summary: 'The interface and model languages run again',
          aspect: 'language',
          interface: 'en',
          model: 'same',
          links: {
            step_out: { href: '/api/v1/onboarding/step', next: 'settings.choose' },
            set: { href: '/api/v1/onboarding/language/set', next: 'auto.result' },
          },
        }),
      )
      .mockResolvedValueOnce(result);

    render(OnboardingView);
    // Let the mount's first read land before the step captures its revision.
    await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

    await fireEvent.click(
      within(screen.getByTestId('auto-result')).getByRole('button', { name: 'Change Language' }),
    );

    // The aspect's own later run is what the Change opens; no state stands between it and the result.
    await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(1, 'change:language', {}));
    await waitFor(() => expect(screen.getByTestId('language-screen')).toBeInTheDocument());

    await fireEvent.click(screen.getByTestId('language-record'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenNthCalledWith(2, 'set', { interface: 'en', model: 'same' }),
    );
    // Its answer is the automatic run's result again.
    await waitFor(() => expect(screen.getByTestId('auto-result')).toBeInTheDocument());
  });

  /**
   * The Change round trips of the harness and the store (D2). Each case reads the scenario's own
   * states and `next` links, so the expectation moves with `onboarding.json`; the set's return to
   * `auto.result` is the engine's rule (`MockRuntimeEngine.onboardingTarget`), not the scenario's
   * settings return, and the Back returns the settings state the scenario names.
   */
  describe('the harness and store Change round trips (D2)', () => {
    afterEach(() => {
      vi.restoreAllMocks();
    });

    it('runs a harness Change from the result through its consent and set', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:harness')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('harness.consent@later', 'yes')))
        .mockResolvedValueOnce(result);

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-harness'),
      );
      await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(1, 'change:harness', {}));

      await fireEvent.click(await screen.findByRole('button', { name: 'Look for harnesses' }));
      await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(2, 'yes', { remember: false }));

      await fireEvent.click(await screen.findByTestId('harness-check'));
      // The set carries the choice: the scenario's later run of the harnesses lists claude (its default)
      // and opencode as the two a worker may run on.
      await waitFor(() =>
        expect(stepSpy).toHaveBeenNthCalledWith(3, 'set', {
          harnesses: ['claude', 'opencode'],
          default: 'claude',
        }),
      );

      // The engine returns a Change opened from the result to that result once its aspect is done.
      await waitFor(() => expect(screen.getByTestId('auto-result')).toBeInTheDocument());
    });

    it('stays at the declined consent of a harness Change, as the catalogue keeps the scope in the state', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:harness')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('harness.consent@later', 'no')));

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-harness'),
      );
      await fireEvent.click(await screen.findByRole('button', { name: 'Not now' }));

      await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(2, 'no', { remember: false }));
      await waitFor(() =>
        expect(screen.getByRole('heading', { name: 'Look for harnesses on this machine again?' })).toBeInTheDocument(),
      );
      expect(screen.queryByTestId('harness-choose-screen')).toBeNull();
    });

    it('leaves a harness Change by Back to the settings state the scenario names', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      // A known starting address, so the entry count below measures this landing alone.
      window.history.replaceState({}, '', '/onboarding');
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:harness')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('harness.consent@later', 'yes')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('harness.choose@later', 'step_out')));

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-harness'),
      );
      await fireEvent.click(await screen.findByRole('button', { name: 'Look for harnesses' }));
      // The settings frame's own state returns the app to the settings: the design's rule
      // (`machine-settings.adoc:65`), never the "not available" card. The landing replaces the history
      // entry — a push would let Back replay the navigation — so no push may be issued.
      const pushed = vi.spyOn(window.history, 'pushState');
      const replaced = vi.spyOn(window.history, 'replaceState');
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenNthCalledWith(
          3,
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(pushed).not.toHaveBeenCalled();
      expect(replaced).toHaveBeenCalled();
      expect(get(runtimeStore).isOnboarded).toBe(true);
      expect(screen.queryByTestId('missing-screen')).toBeNull();
      expect(document.querySelector('[role="alert"]')).toBeNull();
    });

    it('shows the roles after Reassign them, and never the settings it passes on the way (PLAN-UI3-40)', async () => {
      const state = scenarioState('harness.choose@later');
      const rows = (state.harnesses as Array<Record<string, unknown>>).map((row) =>
        row.harness_id === 'opencode' ? { ...row, used_by_roles: 6 } : row,
      );
      arrange(onSetUpMachine({ ...state, harnesses: rows }));
      window.history.replaceState({}, '', '/onboarding');
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('settings.choose'))
        .mockResolvedValueOnce(scenarioState('roles.review@later'));
      const routes: string[] = [];
      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());
      await tick();
      const stop = runtimeStore.subscribe((s) => routes.push(s.currentRoute));

      await fireEvent.click(screen.getByTestId('harness-reassign-opencode'));

      await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());
      stop();
      expect(stepSpy.mock.calls).toEqual([
        ['step_out', { reason: 'Went back to the settings' }],
        ['reconfigure:roles', {}],
      ]);
      expect(new Set(routes)).toEqual(new Set(['onboarding']));
      expect(window.location.pathname).toBe('/onboarding');
    });

    it('leaves an unreadable harness choice by its step_out, with nothing recorded', async () => {
      const state = scenarioState('harness.choose@later');
      const rows = state.harnesses as Array<Record<string, unknown>>;
      const unread = rows.map(({ enrolled: _enrolled, ...row }) => row);
      arrange(onSetUpMachine({ ...state, harnesses: unread }));
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('settings.choose'));

      render(OnboardingView);

      expect(screen.getByTestId('later-run-unread')).toHaveTextContent(
        'The recorded values could not be read.',
      );
      await fireEvent.click(screen.getByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
    });

    it('runs a store Change from the result through its set', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:store')))
        .mockResolvedValueOnce(result);

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-store'),
      );
      await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(1, 'change:store', {}));

      await fireEvent.click(await screen.findByTestId('store-record'));
      // The later run shows the stores, the present one chosen: the act records that store.
      await waitFor(() => expect(stepSpy).toHaveBeenNthCalledWith(2, 'set', { current: 'os' }));

      await waitFor(() => expect(screen.getByTestId('auto-result')).toBeInTheDocument());
    });

    it('leaves a store Change by Back to the settings state the scenario names', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:store')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('store.choose@later', 'step_out')));

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-store'),
      );
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenNthCalledWith(
          2,
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
      expect(document.querySelector('[role="alert"]')).toBeNull();
    });

    it('leaves a language Change by Back to the settings state the scenario names', async () => {
      const result = scenarioState('auto.result');
      arrange(result);
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState(scenarioNext('auto.result', 'change:language')))
        .mockResolvedValueOnce(scenarioState(scenarioNext('language.choose@later', 'step_out')));

      render(OnboardingView);
      await waitFor(() => expect(apiClient.getOnboardingState).toHaveBeenCalled());

      await fireEvent.click(
        within(screen.getByTestId('auto-result')).getByTestId('auto-result-change-language'),
      );
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenNthCalledWith(
          2,
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
      expect(document.querySelector('[role="alert"]')).toBeNull();
    });

    it('opens the later run the runtime stands in even with a stale settings state', async () => {
      arrange(
        onSetUpMachine(
          onboardingState({ state: 'settings.choose', summary: 'Machine settings', links: {} }),
        ),
      );
      // The store still holds the settings frame's state while the later run is read.
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        scenarioState('harness.choose@later'),
      );

      render(OnboardingView);

      await screen.findByTestId('harness-choose-screen');
      expect(get(runtimeStore).currentRoute).toBe('onboarding');
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });

    it('records no unusable OS store on a later run', async () => {
      arrange(
        onSetUpMachine(
          onboardingState({
            state: 'store.choose',
            summary: 'The credential store runs again',
            stores: [{ kind: 'os', name: 'macOS Keychain', available: false }],
            links: {
              step_out: { href: '/api/v1/onboarding/step', next: 'settings.choose' },
              set: { href: '/api/v1/onboarding/store/set', next: 'store.confirm-move' },
            },
          }),
        ),
      );
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(onboardingState({ state: 'store.choose' }));

      render(OnboardingView);
      await fireEvent.click(await screen.findByTestId('store-os'));
      await fireEvent.click(await screen.findByTestId('store-record'));
      await tick();

      // A later run offers no `os_unavailable` route: the unusable store is never written.
      expect(stepSpy).not.toHaveBeenCalled();
    });

    it.each([
      'language.choose@later',
      'harness.choose@later',
      'catalogue.select@later',
      'roles.review@later',
      'store.choose@later',
      'providers.select@later',
      'defaults.review@later',
    ])('sets the way back and the act of %s on one row (WR2-350), and leaves by step_out', async (stateId) => {
      arrange(scenarioState(stateId));
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('settings.choose'));

      render(OnboardingView);

      const back = await screen.findByRole('button', { name: 'Back to the settings' });
      const row = back.closest('[data-testid="wizard-page-footer"]');
      // Way back at the start of the row, the act at its end: one row holds both.
      expect(back.closest('.wizard-page__back')).not.toBeNull();
      expect(row?.querySelector('.wizard-page__acts .btn--primary')).not.toBeNull();
      // No act stands on a row of its own beside it.
      const card = screen.getByTestId('wizard-page-card');
      expect(card.querySelectorAll('.btn--primary')).toHaveLength(1);
      expect(
        card.querySelectorAll('[data-testid="wizard-page-footer"]:not([hidden])'),
      ).toHaveLength(1);

      await fireEvent.click(back);
      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
    });

    it('draws the Back of a catalogue Change, and it returns to the settings', async () => {
      arrange(scenarioState('catalogue.select@later'));
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('settings.choose'));

      render(OnboardingView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });

    it('returns a store Change to the tab of the settings it started on', async () => {
      arrange(scenarioState('store.choose@later'));
      runtimeStore.update((s) => ({ ...s, onboardingReturnTab: 'credentials' }));
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValueOnce(scenarioState('settings.choose'));

      render(OnboardingView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(get(runtimeStore).objectTab).toBe('credentials');
      expect(get(runtimeStore).onboardingReturnTab ?? null).toBeNull();
    });

    it('draws the Back of a providers Change, and it returns to the settings', async () => {
      arrange(scenarioState('providers.select@later'));
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('settings.choose'));

      render(OnboardingView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });

    it('sets the way back of a store Change into the row of its act (WR2-350)', async () => {
      arrange(
        onSetUpMachine(
          onboardingState({
            state: 'store.choose',
            stores: [{ kind: 'file', name: 'File store', available: true, recommended: true }],
            links: {
              set: { href: '/api/v1/onboarding/store/set', next: 'settings.choose' },
              step_out: { href: '/api/v1/onboarding/step', next: 'settings.choose' },
            },
          } as Partial<OnboardingState>),
        ),
      );

      render(OnboardingView);

      const back = await screen.findByRole('button', { name: 'Back to the settings' });
      const row = back.closest('[data-testid="wizard-page-footer"]');
      expect(row).toContainElement(screen.getByTestId('store-record'));
      expect(screen.getAllByTestId('wizard-page-footer')).toHaveLength(1);
    });

    it('records the store a Change picks through its set, and draws its Back', async () => {
      arrange(
        onSetUpMachine(
          onboardingState({
            state: 'store.choose',
            summary: 'The credential store runs again with the recorded values',
            aspect: 'store',
            current: 'os',
            stores: [
              { kind: 'os', name: 'macOS Keychain', available: true, recommended: true },
              { kind: 'file', name: 'Files in ~/.plan-marshall-mcp/credentials/', available: true },
            ],
            links: {
              step_out: { href: '/api/v1/onboarding/step', next: 'settings.choose' },
              set: { href: '/api/v1/onboarding/store/set', next: 'store.confirm-move' },
            },
          }),
        ),
      );
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(scenarioState('store.confirm-move@later'))
        .mockResolvedValueOnce(onboardingState({ state: 'settings.choose' }));

      render(OnboardingView);
      await fireEvent.click(await screen.findByTestId('store-file'));
      await fireEvent.click(await screen.findByTestId('store-record'));

      // A later run offers `set`, not the first run's per-kind links: the choice is its body.
      await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('set', { current: 'file' }));
      // Nothing moves before the move is confirmed: the confirmation stands on the same page.
      const confirmation = await screen.findByTestId('store-move');
      expect(get(runtimeStore).currentRoute).toBe('onboarding');
      await fireEvent.click(within(confirmation).getByRole('button', { name: /^Move \d+ tokens?$/ }));
      await waitFor(() => expect(stepSpy).toHaveBeenLastCalledWith('move', {}));
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });

    it('draws the Back of a store Change that still carries the store rows', async () => {
      arrange(
        onSetUpMachine(
          onboardingState({
            state: 'store.choose',
            summary: 'The credential store runs again with the recorded values',
            aspect: 'store',
            current: 'os',
            stores: [
              { kind: 'os', name: 'macOS Keychain', available: true, recommended: true },
              { kind: 'file', name: 'Files in ~/.plan-marshall-mcp/credentials/', available: true },
            ],
            links: {
              step_out: { href: '/api/v1/onboarding/step', next: 'settings.choose' },
              set: { href: '/api/v1/onboarding/store/set', next: 'store.confirm-move' },
            },
          }),
        ),
      );
      const stepSpy = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(onboardingState({ state: 'settings.choose' }));

      render(OnboardingView);
      // The stores[] branch draws the Back its state offers, beside the choice.
      await fireEvent.click(await screen.findByRole('button', { name: 'Back to the settings' }));

      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith(
          'step_out',
          { reason: 'Went back to the settings' },
        ),
      );
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('settings'));
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });
  });

  it('shows the refusal of a refused Change instead of swallowing it', async () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [{ aspect: 'language', value: 'Deutsch, models too', reason: 'detected' }],
        links: {
          change: { href: '/api/v1/onboarding/auto/result/change', next: 'auto.result' },
          'change:language': {
            href: '/api/v1/onboarding/settings/reconfigure/language',
            next: 'language.choose',
          },
          done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' },
        },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('act_not_available'));

    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Change' }));

    const refusal = await screen.findByTestId('onboarding-refusal');
    expect(refusal).toHaveAttribute('role', 'alert');
    expect(refusal.textContent?.trim().length).toBeGreaterThan(0);
  });

  it('names an unknown aspect of a change link instead of its raw id', async () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [{ aspect: 'language', value: 'Deutsch, models too', reason: 'detected' }],
        links: {
          'change:language': {
            href: '/api/v1/onboarding/settings/reconfigure/language',
            next: 'language.choose',
          },
          'change:foo': { href: '/api/v1/onboarding/auto/result/change', next: 'auto.result' },
          done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' },
        },
      }),
    );

    render(OnboardingView);

    // An aspect the catalogue does not know is named as the runtime reports it (WC-190).
    expect(screen.getByRole('button', { name: 'Change foo' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /change:/i })).toBeNull();
  });

  it('prints only the catalogue’s words for a reason, and nothing for a missing reason', () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [
          { aspect: 'language', value: 'Deutsch', reason: 'detected' },
          { aspect: 'harness', value: 'Claude Code', reason: 'some_new_reason' },
          { aspect: 'store', value: 'keychain' },
        ],
        links: { done: { href: '/api/v1/onboarding/auto/result/done', next: 'onboard.completed' } },
      }),
    );

    render(OnboardingView);

    const table = screen.getByTestId('auto-result');
    // A known reason reads its catalogue words; a missing one prints nothing rather than "the
    // default", and an unknown one prints nothing rather than an English word on a German screen.
    expect(table).toHaveTextContent('from your system');
    expect(table).not.toHaveTextContent('the default');
    expect(table).not.toHaveTextContent('Some new reason');
    expect(table).not.toHaveTextContent('some_new_reason');
  });

  it('closes the token entry after a saved token and checks the provider again', async () => {
    arrange(
      onboardingState({
        state: 'providers.failed',
        summary: 'The provider could not be verified',
        provider: 'SonarCloud',
        provider_id: 'sonar',
        cause: '401 "Invalid token"',
        fix: 'enter the token again',
        links: {
          check_again: {
            href: '/api/v1/onboarding/providers/check-again',
            next: 'providers.verify',
          },
          continue_without: {
            href: '/api/v1/onboarding/providers/continue-without',
            next: 'providers.record',
          },
        },
      }),
    );
    const setSpy = vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'providers.verify' }));

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('providers-failed-enter-token'));
    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'sonar-token' },
    });
    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    await waitFor(() => expect(setSpy).toHaveBeenCalledWith('sonar', 'sonar-token'));
    // The saved token is checked, not left behind a closed form with a failed row.
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('check_again', {}));
    expect(screen.queryByTestId('credential-entry')).toBeNull();
  });

  it('renders the completed onboarding read-only, with the recorded summary of each done step', () => {
    arrange(
      onboardingState({
        state: 'onboard.completed',
        summary: 'This machine is ready',
        completed_steps: 8,
        step_summaries: {
          '1': 'Deutsch, models English',
          '3': 'Claude Code 2.4.1 (default), OpenCode 1.9.0',
          '4': '3 models on 2 harnesses',
        },
        links: { settings: { href: '/api/v1/onboarding/settings', next: 'settings.choose' } },
      }),
      8,
    );

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('This machine is ready');
    const completed = screen.getByTestId('completed-steps');
    expect(completed).toHaveTextContent('Deutsch, models English');
    expect(completed).toHaveTextContent('Claude Code 2.4.1 (default), OpenCode 1.9.0');
    // The ecosystems were passed, never recorded: the list of what is recorded leaves them out.
    expect(completed).not.toHaveTextContent('Ecosystems');

    // A runtime that sends the card's own title as the summary does not print it twice.
    expect(screen.getByTestId('completed-summary')).toHaveTextContent('Machine setup is complete.');
    expect(screen.getByTestId('completed-summary')).not.toHaveTextContent('This machine is ready');

    // A done step opened from the bar is read-only: it shows its summary, never a link to re-run.
    expect(screen.queryByRole('button', { name: /record this choice/i })).not.toBeInTheDocument();
  });

  it('writes the sentence under the completed title from the catalogue, never the runtime’s', () => {
    arrange(
      onboardingState({
        state: 'onboard.completed',
        summary: 'Eight steps taken on this machine',
        completed_steps: 8,
        step_summaries: { '1': 'Deutsch, models English' },
      }),
      8,
    );

    render(OnboardingView);

    expect(screen.getByTestId('completed-summary')).toHaveTextContent('Machine setup is complete.');
    expect(screen.queryByText('Eight steps taken on this machine')).toBeNull();
  });

  it('compares the completed summary with the title of the active language', () => {
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');
    arrange(
      onboardingState({
        state: 'onboard.completed',
        summary: 'Diese Maschine ist bereit',
        completed_steps: 8,
        step_summaries: { '1': 'Deutsch, Modelle Deutsch' },
      }),
      8,
    );

    try {
      render(OnboardingView);

      // The German title sent back as the summary is not printed twice either.
      expect(screen.getByTestId('completed-summary')).toHaveTextContent(
        'Die Einrichtung der Maschine ist abgeschlossen.',
      );
      expect(screen.getByTestId('completed-summary')).not.toHaveTextContent(
        'Diese Maschine ist bereit',
      );
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('focuses the heading of the screen, not of an open summary, after the state is read again', async () => {
    arrange(
      onboardingState({
        state: 'zzz.unknown',
        summary: 'A state this app draws no screen for',
        step_summaries: { '1': 'Deutsch, models English' },
        links: {},
      }),
      1,
    );
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('step-button-1'));
    await waitFor(() => expect(screen.getByTestId('step-summary')).toBeInTheDocument());
    // The read fails once, so the card is drawn anew by the read that succeeds: no screen was
    // there before it whose own rule could set the focus.
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValue(
        onboardingState({
          state: 'harness.consent',
          summary: 'Look for harnesses on this machine?',
          kind: 'scan_harnesses',
          step_summaries: { '1': 'Deutsch, models English' },
          links: { yes: { href: '/yes' } },
        }),
      );

    await fireEvent.click(
      within(screen.getByTestId('missing-screen')).getByRole('button', { name: 'Back' }),
    );
    await fireEvent.click(await screen.findByRole('button', { name: 'Load it again' }));

    // The summary of the done step stays open, and its heading stands before the card's.
    await waitFor(() => {
      const heading = within(screen.getByTestId('wizard-page-card')).getByRole('heading');
      expect(heading).toHaveTextContent('Look for harnesses on this machine?');
      expect(document.activeElement).toBe(heading);
    });
    expect(screen.getByTestId('step-summary')).toBeInTheDocument();
  });

  it('opens a done step from the step bar as a read-only summary', async () => {
    arrange(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        step_summaries: { '1': 'Deutsch, models English' },
        links: { no: { href: '/x', next: 'harness.consent' } },
      }),
      1,
    );

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('step-button-1'));
    await waitFor(() => expect(screen.getByTestId('step-summary')).toBeInTheDocument());
    expect(screen.getByTestId('step-summary')).toHaveTextContent('Deutsch, models English');
    expect(screen.getByTestId('step-summary')).toHaveTextContent('Recorded.');

    // The bar never navigates ahead: the step the run stands on is not yet done and offers no
    // button. (Step 2 never has one: nothing serves the ecosystems.)
    expect(screen.queryByTestId('step-button-3')).not.toBeInTheDocument();
  });

  // Review F9: a screen's own act the state neither names nor preselects is not an enabled button
  // without effect: it is disabled, and it says why.
  it.each([
    ['language.choose', 'language-record'],
    ['harness.choose', 'harness-check'],
    ['catalogue.select', 'models-record'],
    ['providers.select', 'providers-record'],
    ['defaults.review', 'defaults-record'],
    ['roles.review', 'roles-record'],
    ['harness.consent', 'consent-accept'],
  ])(
    'disables the own act of %s with its reason where the state offers no link for it',
    async (state, act) => {
      const step = vi.spyOn(apiClient, 'stepOnboarding');
      arrange(onboardingState({ state, links: { later: { href: '/x' } } }));

      render(OnboardingView);

      const button = await screen.findByTestId(act);
      expect(button).toHaveAttribute('aria-disabled', 'true');
      expect(button).toHaveAccessibleDescription(
        'The runtime does not offer this in the state it is in.',
      );
      await fireEvent.click(button);
      expect(step).not.toHaveBeenCalled();
    },
  );

  it('leaves the own act of a screen enabled where the state preselects a link for it (review F9)', async () => {
    arrange(
      onboardingState({
        state: 'language.choose',
        links: { later: { href: '/x' } },
        operator: { links: [{ id: 'later', preselected: true }] },
      }),
    );

    render(OnboardingView);

    const button = await screen.findByTestId('language-record');
    expect(button).not.toHaveAttribute('aria-disabled');
    expect(button).not.toHaveAccessibleDescription();
  });

  it('renders every string through the message catalogue, in English and in German', async () => {
    const { setLocale, messagesStore } = await import('../i18n');
    const { loadMessages } = await import('../../test/catalogue-fixture');
    arrange(onboardingState({ state: 'onboard.mode' }));

    render(OnboardingView);
    expect(screen.getByRole('button', { name: /begin with step 1/i })).toBeInTheDocument();

    // The German pack is the one the catalogue ships; no string is written in the component.
    messagesStore.set(loadMessages('de'));
    await setLocale('de');

    await waitFor(() => {
      expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
        'Maschine für plan-marshall einrichten',
      );
    });
    expect(screen.getByRole('button', { name: /mit schritt 1 beginnen/i })).toBeInTheDocument();
  });

  it('draws the missing-screen pattern for a state no screen claims, never its id', () => {
    arrange(
      onboardingState({
        state: 'unknown.mystery',
        summary: 'Something the app does not know',
        links: {},
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('missing-screen')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'This screen is not available in the web app',
    );
    // The terminal command that shows the state is named, and a way back is offered.
    expect(screen.getByTestId('missing-screen')).toHaveTextContent('pm-operator');
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
    // The state's id is never printed as content.
    expect(document.body.textContent).not.toContain('unknown.mystery');
  });

  it('sends every entry state to the fallback with the terminal command', () => {
    arrange(
      onboardingState({
        state: 'entry.lan-open',
        summary: 'Network listener open with its fingerprint',
        links: {},
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('missing-screen')).toBeInTheDocument();
    expect(screen.getByTestId('missing-screen')).toHaveTextContent('pm-operator');
    expect(document.body.textContent).not.toContain('entry.lan-open');
  });

  it('takes the probe-only answer of a consent that offers one', async () => {
    const state = onboardingState({
      state: 'catalogue.consent',
      summary: 'Ask the harnesses for their models, and a model for advice?',
      kind: 'probe_harness_models',
      links: {
        no: { href: '/api/v1/onboarding/catalogue/decline', next: 'catalogue.consent' },
        no_advice: { href: '/api/v1/onboarding/catalogue/no-advice', next: 'catalogue.select' },
        yes: { href: '/api/v1/onboarding/catalogue/advice', next: 'catalogue.models' },
      },
    });
    arrange(state);
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'catalogue.select' }));

    render(OnboardingView);

    await fireEvent.click(await screen.findByTestId('consent-no-advice'));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('no_advice', {}));
  });

  it('offers no third answer on a consent that states only yes and no', async () => {
    arrange(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        links: {
          no: { href: '/api/v1/onboarding/harness/decline', next: 'harness.consent' },
          yes: { href: '/api/v1/onboarding/harness/scan', next: 'harness.choose' },
        },
      }),
    );

    render(OnboardingView);

    expect(await screen.findByTestId('consent-box')).toBeInTheDocument();
    expect(screen.queryByTestId('consent-no-advice')).not.toBeInTheDocument();
  });

  it('reviews the recorded setup of every step on the summary screen', () => {
    arrange(
      onboardingState({
        state: 'onboard.summary',
        summary: 'Review the setup of this machine',
        aspects: [
          { aspect: 'language', step: 1, summary: 'Deutsch, models English' },
          { aspect: 'roles', step: 4, summary: '31 roles assigned' },
        ],
        links: { done: { href: '/api/v1/onboarding/summary/done', next: 'onboard.completed' } },
      }),
    );

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Review the setup of this machine',
    );
    const summary = screen.getByTestId('setup-summary');
    expect(summary).toHaveTextContent('Deutsch, models English');
    expect(summary).toHaveTextContent('31 roles assigned');
    expect(screen.getByRole('button', { name: /continue/i })).toBeInTheDocument();
  });
});

describe('catalogue.select recommendation and manual model entry (D8)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('preselects the recommendation with a recommended mark, and drops the mark when unchecked', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        recommendation: 'Opus 4.6 for planning and review; Sonnet 4.6 for implementation.',
        models: [
          {
            harness_id: 'claude',
            model_id: 'opus-4.6',
            source: 'probe',
            recommended: true,
          },
          { harness_id: 'claude', model_id: 'sonnet-4.6', source: 'probe', recommended: true },
          { harness_id: 'claude', model_id: 'haiku-4.5', source: 'probe', recommended: false },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );

    const { container } = render(OnboardingView);

    const opusToggle = screen.getByTestId('model-toggle-claude-opus-4.6');
    const sonnetToggle = screen.getByTestId('model-toggle-claude-sonnet-4.6');
    const haikuToggle = screen.getByTestId('model-toggle-claude-haiku-4.5');
    expect(opusToggle).toBeChecked();
    expect(sonnetToggle).toBeChecked();
    expect(haikuToggle).not.toBeChecked();

    expect(screen.getByTestId('model-recommendation')).toHaveTextContent(
      'Opus 4.6 for planning and review; Sonnet 4.6 for implementation.',
    );
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 2 models');

    const opusRow = opusToggle.closest('li') as HTMLElement;
    const sonnetRow = sonnetToggle.closest('li') as HTMLElement;
    expect(opusRow).not.toBeNull();
    expect(sonnetRow).not.toBeNull();
    expect(within(opusRow).getByText('recommended')).toBeVisible();
    expect(within(sonnetRow).getByText('recommended')).toBeVisible();

    await fireEvent.click(opusToggle);

    expect(opusToggle).not.toBeChecked();
    expect(within(opusRow).queryByText('recommended')).toBeNull();
    expect(within(sonnetRow).getByText('recommended')).toBeVisible();
    expect(container.querySelectorAll('[data-marker="recommended"]')).toHaveLength(1);
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 1 model');
  });

  it('offers a text field to enter model ids for a harness that cannot list its models', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [
          { harness_id: 'claude', model_id: 'opus-5.5', source: 'probe' },
          { harness_id: 'claude', model_id: 'sonnet-5.5', source: 'probe' },
          { harness_id: 'opencode', model_id: 'qwen-coder-32b', source: 'operator' },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'catalogue.record' }));

    const { container } = render(OnboardingView);

    const claudeGroup = container.querySelector('[data-harness="claude"]');
    const opencodeGroup = container.querySelector('[data-harness="opencode"]');
    expect(claudeGroup).not.toBeNull();
    expect(opencodeGroup).not.toBeNull();

    expect(within(claudeGroup as HTMLElement).queryByTestId('models-input-claude')).toBeNull();
    expect(opencodeGroup).toHaveTextContent('cannot list its models');

    const input = within(opencodeGroup as HTMLElement).getByTestId('models-input-opencode');
    await fireEvent.input(input, { target: { value: 'anthropic/claude-opus-4-6' } });
    await fireEvent.click(within(opencodeGroup as HTMLElement).getByTestId('models-add-opencode'));

    const addedToggle = screen.getByTestId('model-toggle-opencode-anthropic/claude-opus-4-6');
    expect(addedToggle).toBeChecked();
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 4 models');

    await fireEvent.click(screen.getByTestId('models-record'));
    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('set', {
        models: expect.arrayContaining([
          expect.objectContaining({
            harness_id: 'opencode',
            model_id: 'anthropic/claude-opus-4-6',
            source: 'operator',
          }),
        ]),
      }),
    );
  });

  it('keeps the manual TextField when removing the sole operator model and avoids duplicates on re-add', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [{ harness_id: 'opencode', model_id: 'qwen-coder-32b', source: 'operator' }],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );

    const { container } = render(OnboardingView);

    const opencodeGroup = container.querySelector('[data-harness="opencode"]') as HTMLElement;
    expect(opencodeGroup).not.toBeNull();
    expect(within(opencodeGroup).getByTestId('model-toggle-opencode-qwen-coder-32b')).toBeChecked();

    await fireEvent.click(within(opencodeGroup).getByRole('button', { name: /Remove/i }));

    expect(container.querySelector('[data-harness="opencode"]')).not.toBeNull();
    expect(opencodeGroup).toHaveTextContent('no model allowed');
    expect(within(opencodeGroup).getByTestId('models-input-opencode')).toBeVisible();

    await fireEvent.input(within(opencodeGroup).getByTestId('models-input-opencode'), {
      target: { value: 'qwen-coder-32b' },
    });
    await fireEvent.click(within(opencodeGroup).getByTestId('models-add-opencode'));

    expect(
      within(opencodeGroup).getAllByTestId('model-toggle-opencode-qwen-coder-32b'),
    ).toHaveLength(1);
    expect(within(opencodeGroup).getByTestId('model-toggle-opencode-qwen-coder-32b')).toBeChecked();
  });

  it('offers a text field for a harness the scan listed when the select state omits harnesses[]', async () => {
    arrange(
      onboardingState({
        state: 'harness.choose',
        summary: 'Choose the harnesses to enrol',
        harnesses: [
          { harness_id: 'claude', name: 'Claude Code', found: true, supported: true },
          { harness_id: 'opencode', name: 'OpenCode', found: true, supported: true },
        ],
        links: {
          choose: { href: '/api/v1/onboarding/harness/confirm', next: 'harness.confirm' },
        },
      }),
    );

    render(OnboardingView);
    expect(await screen.findByTestId('harness-choose-screen')).toBeInTheDocument();
    expect(screen.getByText('OpenCode')).toBeInTheDocument();

    // The step lands on `catalogue.select`: the state names no `harnesses[]` and carries no row at
    // all for OpenCode, so only the scan the machine just listed can name that harness's group.
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [{ harness_id: 'claude', model_id: 'opus-5.5', source: 'probe' }],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );
    await tick();

    const group = screen.getByRole('group', { name: 'OpenCode' });
    const input = within(group).getByTestId('models-input-opencode') as HTMLInputElement;
    expect(input).toBeVisible();
  });

  it('sends exactly the recorded rows for a changed selection', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [
          {
            harness_id: 'claude',
            model_id: 'opus-5.5',
            source: 'probe',
            recommended: true,
            tokens: 1200,
          },
          { harness_id: 'claude', model_id: 'sonnet-5.5', recommended: true },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'catalogue.record' }));

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('model-toggle-claude-opus-5.5'));
    await fireEvent.click(screen.getByTestId('models-record'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('set', {
        models: [{ harness_id: 'claude', model_id: 'sonnet-5.5', source: 'probe' }],
      }),
    );
  });

  it('sends an empty body when the selection is unchanged', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        models: [
          { harness_id: 'claude', model_id: 'opus-5.5', source: 'probe' },
          { harness_id: 'claude', model_id: 'sonnet-5.5', source: 'probe' },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'catalogue.record' }));

    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('models-record'));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('set', {}));
  });

  it('renders no advice reason and reads no cannot-list flag: only the published shape speaks', () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        no_advice_reason: 'steward timed out',
        harnesses: [
          { harness_id: 'opencode', name: 'OpenCode', cannot_list: false, models_listed: true },
        ],
        models: [{ harness_id: 'opencode', model_id: 'qwen-coder-32b', source: 'operator' }],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );

    const { container } = render(OnboardingView);

    expect(container.textContent).not.toContain('steward timed out');
    const opencodeGroup = container.querySelector('[data-harness="opencode"]') as HTMLElement;
    expect(within(opencodeGroup).getByTestId('models-input-opencode')).toBeVisible();
    expect(within(opencodeGroup).getByTestId('model-toggle-opencode-qwen-coder-32b')).toBeChecked();
  });

  it('keeps probe models preselected when prose recommendation carries no per-row recommended flags', () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        recommendation: 'All listed models fit standard coding tasks.',
        models: [
          {
            harness_id: 'claude',
            model_id: 'opus-5.5',
            source: 'probe',
            reason: 'strongest planner',
          },
          { harness_id: 'claude', model_id: 'sonnet-5.5', source: 'probe' },
        ],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('model-recommendation')).toHaveTextContent(
      'All listed models fit standard coding tasks.',
    );
    expect(screen.getByTestId('model-toggle-claude-opus-5.5')).toBeChecked();
    expect(screen.getByTestId('model-toggle-claude-sonnet-5.5')).toBeChecked();
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 2 models');
    expect(screen.getByTestId('models-record')).toBeEnabled();
  });

  it('keeps added operator models when models is absent during store updates and a failed submit', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.select',
        summary: 'Choose the models plans may use',
        harnesses: [{ harness_id: 'opencode', name: 'OpenCode', cannot_list: true }],
        links: { set: { href: '/api/v1/onboarding/catalogue/record', next: 'catalogue.record' } },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockRejectedValueOnce(new Error('temporary failure'));

    render(OnboardingView);

    await fireEvent.input(screen.getByTestId('models-input-opencode'), {
      target: { value: 'anthropic/claude-opus-4-6' },
    });
    await fireEvent.click(screen.getByTestId('models-add-opencode'));
    expect(screen.getByTestId('model-toggle-opencode-anthropic/claude-opus-4-6')).toBeChecked();

    runtimeStore.update((store) => ({
      ...store,
      unreadReportsCount: store.unreadReportsCount + 1,
    }));
    await waitFor(() =>
      expect(screen.getByTestId('model-toggle-opencode-anthropic/claude-opus-4-6')).toBeChecked(),
    );

    await fireEvent.click(screen.getByTestId('models-record'));
    await waitFor(() => expect(stepSpy).toHaveBeenCalledTimes(1));
    await waitFor(() => expect(screen.getByTestId('models-record')).toBeEnabled());

    expect(screen.getByTestId('model-toggle-opencode-anthropic/claude-opus-4-6')).toBeChecked();
    expect(screen.getByTestId('models-record')).toHaveTextContent('Allow 1 model');
  });
});

describe('store.choose protection lines per option (D9)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows the generic protection line and no platform claim on the published store rows', () => {
    arrange(
      onboardingState({
        state: 'store.choose',
        summary: 'Where should this machine keep its tokens?',
        stores: [
          {
            kind: 'os',
            name: 'macOS Keychain',
            available: true,
            recommended: true,
          },
          {
            kind: 'file',
            name: 'Files in ~/.plan-marshall-mcp/credentials/',
            available: true,
            recommended: false,
          },
        ],
        links: {
          os: { href: '/api/v1/onboarding/store/os', next: 'store.consent' },
          file: { href: '/api/v1/onboarding/store/file', next: 'store.check' },
        },
      }),
    );

    const { container } = render(OnboardingView);

    expect(screen.getAllByText(/^Protects a secret against:/)).toHaveLength(2);
    expect(screen.getAllByText(/^Does not protect against:/)).toHaveLength(2);

    const osOption = screen.getByTestId('store-os').closest('li') as HTMLElement;
    expect(osOption).toHaveTextContent('Protects a secret against: not reported for this store');
    expect(osOption).toHaveTextContent('Does not protect against: not reported for this store');
    expect(osOption).not.toHaveTextContent('macOS asking first');
    expect(within(osOption).getByText('recommended')).toBeVisible();

    const fileOption = screen.getByTestId('store-file').closest('li') as HTMLElement;
    expect(fileOption).not.toHaveTextContent('mode 0600');
    expect(container.querySelectorAll('[data-marker="recommended"]')).toHaveLength(1);
  });

  it('reads no platform fact: a Linux Secret Service option carries no macOS or Secret Service copy', () => {
    arrange(
      onboardingState({
        state: 'store.choose',
        summary: 'Where should this machine keep its tokens?',
        platform: 'linux',
        stores: [
          {
            kind: 'os',
            name: 'GNOME Keyring',
            backend: 'secret_service',
            available: true,
            recommended: true,
          },
        ],
        links: { os: { href: '/api/v1/onboarding/store/os', next: 'store.consent' } },
      }),
    );

    const { container } = render(OnboardingView);

    expect(container).not.toHaveTextContent('without macOS asking first');
    expect(container).not.toHaveTextContent('Secret Service');
    expect(container).toHaveTextContent('not reported for this store');
  });

  it('records os_unavailable for an unavailable OS store', async () => {
    arrange(
      onboardingState({
        state: 'store.choose',
        summary: 'Where should this machine keep its tokens?',
        stores: [
          { kind: 'file', name: 'the file store', available: true },
          { kind: 'os', name: 'GNOME Keyring', available: false },
        ],
        links: {
          file: { href: '/api/v1/onboarding/store/file', next: 'store.check' },
          os_unavailable: {
            href: '/api/v1/onboarding/store/unavailable',
            next: 'store.unavailable',
          },
        },
      }),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'store.unavailable' }));

    render(OnboardingView);

    await fireEvent.change(screen.getByTestId('store-os'));
    await fireEvent.click(screen.getByTestId('store-record'));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('os_unavailable', {}));
  });

  it('records no link for a store of a kind the state offers no link for', async () => {
    arrange(
      onboardingState({
        state: 'store.choose',
        summary: 'Where should this machine keep its tokens?',
        stores: [
          { kind: 'file', name: 'the file store', available: true },
          { kind: 'vault', name: 'Vault', available: true },
        ],
        links: { file: { href: '/api/v1/onboarding/store/file', next: 'store.check' } },
      }),
    );
    const stepSpy = vi.spyOn(apiClient, 'stepOnboarding');

    render(OnboardingView);

    await fireEvent.change(screen.getByTestId('store-vault'));
    await fireEvent.click(screen.getByTestId('store-record'));

    expect(stepSpy).not.toHaveBeenCalled();
  });

  it('shows the recorded store, and no act on a choice that is not there, when a later run of the store carries no stores array (WR2-019)', async () => {
    arrange(
      onSetUpMachine(
        onboardingState({
          state: 'store.choose',
          summary: 'Where should this machine keep its tokens?',
          current: 'keychain',
          links: { os: { href: '/api/v1/onboarding/store/record', next: 'auto.result' } },
          operator: { links: [{ id: 'os', preselected: true }] },
        } as Partial<OnboardingState>),
      ),
    );
    const stepSpy = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'auto.result' }));

    render(OnboardingView);

    // The recorded store arrived, the stores to choose from did not: the page shows what is
    // recorded and claims neither that it could not be read nor that it can be changed here.
    const card = screen.getByTestId('later-run-recorded');
    expect(card).toHaveTextContent('keychain');
    expect(screen.queryByTestId('later-run-unread')).toBeNull();
    expect(screen.queryByTestId('store-record')).toBeNull();
    await tick();
    expect(stepSpy).not.toHaveBeenCalled();
    // The one act keeps what is recorded, by the link the runtime preselects.
    await fireEvent.click(screen.getByRole('button', { name: 'Keep the tokens in keychain' }));
    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('os', { current: 'keychain' }));
  });
});

describe('harness.choose monogram and token usage wording (D10)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('draws a monogram when no icon is fetched and says usage complete, usage partly reported or usage not reported', () => {
    arrange(
      onboardingState({
        state: 'harness.choose',
        summary: 'Choose the harnesses to enrol',
        harnesses: [
          {
            harness_id: 'claude',
            name: 'Claude Code',
            path: '~/.local/bin/claude',
            version: '2.4.1',
            found: true,
            supported: true,
            worker_eligible: true,
            token_usage: 'complete',
            default: true,
          },
          {
            harness_id: 'opencode',
            name: 'OpenCode',
            path: '/opt/homebrew/bin/opencode',
            version: '1.9.0',
            found: true,
            supported: true,
            worker_eligible: true,
            token_usage: 'partial',
            missing_figures: ['cache_read', 'cache_write'],
          },
          {
            harness_id: 'aider',
            name: 'Aider',
            path: '/opt/homebrew/bin/aider',
            version: '0.72.0',
            found: true,
            supported: true,
            worker_eligible: false,
            token_usage: 'partial',
          },
          {
            harness_id: 'codex',
            name: 'Codex',
            path: '/opt/homebrew/bin/codex',
            version: '0.31.2',
            found: true,
            supported: true,
            worker_eligible: false,
            token_usage: 'not_reported',
          },
        ],
        links: {
          choose: { href: '/api/v1/onboarding/harness/choose', next: 'harness.probe-consent' },
        },
      }),
    );

    const { container } = render(OnboardingView);

    expect(screen.getByTestId('harness-monogram-claude')).toHaveTextContent('CC');
    expect(screen.getByTestId('harness-monogram-opencode')).toHaveTextContent('O');
    expect(screen.getByTestId('harness-monogram-codex')).toHaveTextContent('C');

    expect(container.querySelector('[data-harness="claude"]')).toHaveTextContent('usage complete');
    expect(container.querySelector('[data-harness="claude"]')?.textContent).not.toContain(
      'complete:',
    );
    expect(container.querySelector('[data-harness="opencode"]')).toHaveTextContent(
      'usage partly reported (not reported: cache read, cache write)',
    );
    expect(container.querySelector('[data-harness="aider"]')).toHaveTextContent(
      'usage partly reported',
    );
    expect(container.querySelector('[data-harness="codex"]')).toHaveTextContent(
      'usage not reported',
    );
  });

  it('localises partial missing figures in German on harness.choose', () => {
    try {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      arrange(
        onboardingState({
          state: 'harness.choose',
          summary: 'Wähle die Harnesses zum Eintragen',
          harnesses: [
            {
              harness_id: 'claude',
              name: 'Claude Code',
              found: true,
              supported: true,
              worker_eligible: true,
              token_usage: 'complete',
              default: true,
            },
            {
              harness_id: 'opencode',
              name: 'OpenCode',
              found: true,
              supported: true,
              worker_eligible: true,
              token_usage: 'partial',
              missing_figures: ['cache_read', 'cache_write'],
            },
          ],
          links: {
            choose: { href: '/api/v1/onboarding/harness/choose', next: 'harness.probe-consent' },
          },
        }),
      );

      const { container } = render(OnboardingView);

      expect(container.querySelector('[data-harness="claude"]')).toHaveTextContent(
        'Tokenverbrauch vollständig',
      );
      expect(container.querySelector('[data-harness="opencode"]')).toHaveTextContent(
        'Tokenverbrauch teilweise gemeldet (nicht gemeldet: aus dem Cache gelesen, in den Cache geschrieben)',
      );
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('renders TokensScreen for harness.tokens-* with the one usage wording of harness.choose', () => {
    arrange(
      onboardingState({
        state: 'harness.tokens-partial',
        summary: 'How each harness reports tokens',
        harnesses: [
          {
            harness_id: 'claude',
            name: 'Claude Code',
            token_usage: 'complete',
            token_detail: 'input, cache read, output',
          },
          {
            harness_id: 'opencode',
            name: 'OpenCode',
            token_usage: 'partial',
            missing_figures: ['cache_read', 'cache_write'],
          },
          {
            harness_id: 'codex',
            name: 'Codex',
            token_usage: 'not_reported',
          },
        ],
        links: { ok: { href: '/api/v1/onboarding/harness/tokens', next: 'catalogue.consent' } },
      }),
    );

    render(OnboardingView);

    const list = screen.getByTestId('token-reporting');
    expect(list).toHaveTextContent('Claude Code');
    expect(list).toHaveTextContent('usage complete');
    expect(list).not.toHaveTextContent('complete:');
    expect(list).not.toHaveTextContent('input, cache read');
    expect(list).toHaveTextContent('OpenCode');
    expect(list).toHaveTextContent('usage partly reported (not reported: cache read, cache write)');
    expect(list).toHaveTextContent('Codex');
    expect(list).toHaveTextContent('usage not reported');
  });

  it('draws a fetched icon without any stray markup fragment', () => {
    arrange(
      onboardingState({
        state: 'harness.choose',
        summary: 'Choose the harnesses to enrol',
        harnesses: [
          {
            harness_id: 'claude',
            name: 'Claude Code',
            path: '~/.local/bin/claude',
            version: '2.4.1',
            found: true,
            supported: true,
            worker_eligible: true,
            token_usage: 'complete',
            icon_url: '/api/v1/harness-icons/claude.svg',
            default: true,
          },
        ],
        links: {
          choose: { href: '/api/v1/onboarding/harness/choose', next: 'harness.probe-consent' },
        },
      }),
    );

    render(OnboardingView);

    expect(screen.getByTestId('harness-icon-claude')).toBeInTheDocument();
    expect(screen.getByTestId('harness-choose-screen').textContent).not.toContain('/>');
  });
});

/**
 * The focus of a new step (D1). The host moves the focus to the new screen's heading when the
 * state's id changes, and leaves it alone on the first render and on a refresh of the same state.
 */
describe('the focus of a new step (D1)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('moves the focus to the heading of a guided step', async () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        summary: 'Set up this machine for plan-marshall',
        links: { begin: { href: '/api/v1/onboarding/language', next: 'language.choose' } },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      onboardingState({ state: 'language.choose', summary: 'Choose your languages' }),
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: /begin with step 1/i }));

    await waitFor(() => {
      const heading = screen.getByRole('heading', { level: 1 });
      expect(heading).toHaveTextContent('Choose the language of the models');
      expect(document.activeElement).toBe(heading);
    });
  });

  it('moves the focus to the consent box h2 when a step leads to a consent', async () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        summary: 'Set up this machine for plan-marshall',
        links: { begin: { href: '/api/v1/onboarding/language', next: 'language.choose' } },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        kind: 'scan_harnesses',
        links: { yes: { href: '/api/v1/onboarding/harness/scan', next: 'harness.choose' } },
      }),
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: /begin with step 1/i }));

    await waitFor(() => {
      const heading = screen.getByRole('heading', { level: 2 });
      expect(heading).toHaveTextContent('Look for harnesses on this machine?');
      expect(document.activeElement).toBe(heading);
    });
  });

  it('moves the focus to the heading of a working step', async () => {
    arrange(
      onboardingState({
        state: 'catalogue.advise',
        summary: 'The steward advises',
        links: { no_advice: { href: '/no-advice', next: 'catalogue.select' } },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      onboardingState({ state: 'catalogue.select', summary: 'Choose the models plans may use' }),
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: 'No, without advice' }));

    await waitFor(() => {
      const heading = screen.getByRole('heading', { level: 1 });
      expect(heading).toHaveTextContent('Choose the models plans may use');
      expect(document.activeElement).toBe(heading);
    });
  });

  it('leaves the focus alone on the first render after a page load', async () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        summary: 'Choose onboarding mode',
        links: { begin: { href: '/api/v1/onboarding/language', next: 'language.choose' } },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      onboardingState({ state: 'language.choose', summary: 'Choose your languages' }),
    );

    render(OnboardingView);
    const heading = await screen.findByRole('heading', { level: 1 });
    await tick();

    expect(heading).not.toBe(document.activeElement);

    // The guard alone is not the rule: a step that changes the id does move the focus, so removing
    // the effect fails here instead of leaving a vacuous "did not move" assertion.
    await fireEvent.click(screen.getByRole('button', { name: /begin with step 1/i }));
    await waitFor(() => {
      const next = screen.getByRole('heading', { level: 1 });
      expect(next).toHaveTextContent('Choose the language of the models');
      expect(document.activeElement).toBe(next);
    });
  });

  it('leaves the focus alone on a refresh of the same state', async () => {
    arrange(
      onboardingState({
        state: 'onboard.mode',
        summary: 'Set up this machine for plan-marshall',
        links: { begin: { href: '/api/v1/onboarding/language', next: 'language.choose' } },
      }),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      onboardingState({ state: 'language.choose', summary: 'Choose your languages' }),
    );

    render(OnboardingView);
    const button = await screen.findByRole('button', { name: /begin with step 1/i });
    button.focus();
    expect(document.activeElement).toBe(button);

    // A stream update re-reports the same state: the id does not change, so the focus stays.
    runtimeStore.update((s) => ({
      ...s,
      onboarding: { ...s.onboarding, summary: 'Refreshed sentence' },
    }));
    await tick();

    expect(document.activeElement).toBe(button);

    // The same test proves the effect is what keeps it: a later step does move the focus.
    await fireEvent.click(button);
    await waitFor(() => {
      const heading = screen.getByRole('heading', { level: 1 });
      expect(heading).toHaveTextContent('Choose the language of the models');
      expect(document.activeElement).toBe(heading);
    });
  });
});

/**
 * One heading order for both clients (D2). The heading is the catalogue's title of the state; where
 * that title is unusable the runtime's summary is the heading; the untitled line stands last. The
 * summary is never the sentence beneath a heading: the runtime writes it in English.
 */
describe('one heading order for both clients (D2)', () => {
  /** One screen's representative state and the German title it must show. */
  const CASES: ReadonlyArray<{
    state: string;
    summary: string;
    title: string;
    level?: 1 | 2;
    facts?: Record<string, unknown>;
  }> = [
    {
      state: 'language.choose',
      summary: 'English summary',
      title: 'Wähle die Sprache der Modelle',
    },
    {
      state: 'harness.consent',
      summary: 'English summary',
      title: 'Auf dieser Maschine nach Harnesses suchen?',
      level: 2,
    },
    {
      state: 'harness.choose',
      summary: 'English summary',
      title: 'Wähle die Harnesses zum Eintragen',
    },
    // `harness.blocked` needs `name` and `harness.confirm` needs `count`; where the state reports
    // neither, the title without the figure is the heading, in the page's language, never the
    // runtime's summary (review H4).
    {
      state: 'harness.blocked',
      summary: 'English summary',
      title: 'Ein Harness ist nicht bereit',
    },
    { state: 'harness.confirm', summary: 'English summary', title: 'Die Harnesses eintragen' },
    { state: 'harness.add', summary: 'English summary', title: 'Ein Harness hinzufügen' },
    {
      state: 'harness.probe-failed',
      summary: 'English summary',
      title: 'Kein Harness hat seine Prüfung bestanden',
    },
    {
      state: 'harness.tokens-complete',
      summary: 'English summary',
      title: 'Wie Claude Code den Tokenverbrauch meldet',
    },
    {
      state: 'catalogue.select',
      summary: 'English summary',
      title: 'Wähle die Modelle, die Pläne nutzen dürfen',
    },
    {
      state: 'roles.review',
      summary: 'English summary',
      title: 'Gib jeder Rolle ein Harness und ein Modell',
    },
    {
      state: 'store.choose',
      summary: 'English summary',
      title: 'Wo diese Maschine ihre Tokens aufbewahrt',
    },
    {
      state: 'providers.select',
      summary: 'English summary',
      title: 'Wähle, womit diese Maschine arbeitet',
    },
    {
      state: 'providers.failed',
      summary: 'English summary',
      title: 'Der Provider konnte nicht geprüft werden',
    },
    {
      state: 'defaults.review',
      summary: 'English summary',
      title: 'Wie Pläne auf dieser Maschine laufen',
    },
    { state: 'auto.result', summary: 'English summary', title: 'Alles ist entschieden.' },
    {
      state: 'onboard.summary',
      summary: 'English summary',
      title: 'Prüfe die Einrichtung dieser Maschine',
    },
    {
      state: 'providers.verified',
      summary: 'English summary',
      title: 'Die Prüfung der Provider ist fertig',
    },
    { state: 'catalogue.advise', summary: 'English summary', title: 'Der Steward berät' },
  ];

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it.each(CASES)(
    'shows the heading of $state in the one order, and no summary of the runtime under it',
    ({ state, summary, title, level, facts }) => {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      arrange(onboardingState({ state, summary, ...facts }));

      try {
        render(OnboardingView);

        const heading = screen.getByRole('heading', { level: level ?? 1 });
        expect(heading).toHaveTextContent(title);
        expect(screen.queryAllByText(summary)).toHaveLength(0);
      } finally {
        messagesStore.set(loadMessages('en'));
        currentLocale.set('en');
      }
    },
  );

  it('prints a summary equal to the title once, and falls back when a placeholder is unfilled', () => {
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');
    arrange(
      onboardingState({ state: 'language.choose', summary: 'Wähle die Sprache der Modelle' }),
    );

    try {
      render(OnboardingView);
      expect(screen.getAllByText('Wähle die Sprache der Modelle')).toHaveLength(1);
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('uses the title without its figure when the title placeholder stays unfilled', () => {
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');
    arrange(onboardingState({ state: 'harness.probe', summary: 'Checking 2 harnesses' }));

    try {
      render(OnboardingView);
      // `onboard.harness.probe.title` names `{count}`, and the state reports none, so the title
      // without the figure is the heading, and the runtime's sentence stands nowhere.
      const heading = screen.getByRole('heading', { level: 1 });
      expect(heading).toHaveTextContent('Prüfe die Harnesses');
      expect(screen.queryByText('Checking 2 harnesses')).toBeNull();
    } finally {
      messagesStore.set(loadMessages('en'));
      currentLocale.set('en');
    }
  });

  it('prints the untitled line when neither the title nor the summary is usable', () => {
    const german = loadMessages('de');
    // The title needs `count`, the catalogue has no form without it, and the summary is blank:
    // none of the three can stand as the heading.
    const state = onboardingState({ state: 'harness.fetch-icons', summary: '   ' });

    const texts = headingTextsOf(
      state,
      '   ',
      (key) => german[key] ?? key,
      (key) => key in german,
    );

    expect(german['onboard.harness.fetch-icons.title']).toContain('{count}');
    expect(texts.title).toBe('Dieser Schritt');
  });
});

/**
 * Rows and the result table fit their width (D3). The summary and token rows take the two-column
 * modifier, the completed rows keep their three, and the result table becomes labelled rows on the
 * phone.
 */
describe('rows and the result table (D3)', () => {
  const screensCss = withoutComments(
    fs.readFileSync(path.resolve(__dirname, 'onboarding/screens.css'), 'utf-8'),
  );

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('gives the summary and token rows a two-column modifier, and the completed card not', () => {
    arrange(
      onboardingState({
        state: 'onboard.summary',
        summary: 'Review the setup',
        aspects: [{ aspect: 'language', step: 1, summary: 'Deutsch' }],
      }),
    );
    const { unmount } = render(OnboardingView);
    for (const row of within(screen.getByTestId('setup-summary')).getAllByRole('listitem')) {
      expect(row).toHaveClass('completed-row--pair');
    }
    unmount();

    arrange(
      onboardingState({
        state: 'harness.tokens-complete',
        summary: 'How tokens are reported',
        harnesses: [{ harness_id: 'claude', name: 'Claude Code', token_usage: 'complete' }],
      }),
    );
    const tokens = render(OnboardingView);
    for (const row of within(screen.getByTestId('token-reporting')).getAllByRole('listitem')) {
      expect(row).toHaveClass('completed-row--pair');
    }
    tokens.unmount();

    arrange(
      onboardingState({
        state: 'onboard.completed',
        summary: 'This machine is ready',
        completed_steps: 2,
        step_summaries: { '1': 'Deutsch' },
      }),
      2,
    );
    render(OnboardingView);
    for (const row of within(screen.getByTestId('completed-steps')).getAllByRole('listitem')) {
      expect(row).not.toHaveClass('completed-row--pair');
    }
  });

  it('leaves the line above the acts to the footer: the list right above it ends without a rule (WR2-347)', () => {
    // The footer owns the one line above the acts; a list that ends right above it would draw a
    // second line with nothing between the two.
    expect(
      ruleOf(screensCss, '.list-rows:has(+ .wizard-page__footer) > .list-row:last-child'),
    ).toMatch(/border-block-end:\s*0;/);
    // The roles end above the dictation's own line, or above the footer where it is absent.
    expect(
      ruleOf(
        screensCss,
        '.roles-groups:has(+ :is(.speech-line, footer)) > :last-child .list-row:last-child',
      ),
    ).toMatch(/border-block-end:\s*0;/);

    // The rule reads the structure: the summary's list stands directly before the footer.
    arrange(
      onboardingState({
        state: 'onboard.summary',
        summary: 'Review the setup',
        aspects: [{ aspect: 'language', step: 1, summary: 'Deutsch' }],
        links: { next: { href: '/api/v1/onboarding/next' } },
      }),
    );
    render(OnboardingView);
    const list = screen.getByTestId('setup-summary');
    expect(list).toHaveClass('list-rows');
    expect(list.nextElementSibling).toBe(screen.getByTestId('wizard-page-footer'));
    expect(list.lastElementChild).toHaveClass('list-row');
  });

  it('gives the pair modifier two columns in screens.css', () => {
    expect(ruleOf(screensCss, '.completed-row--pair')).toMatch(
      /grid-template-columns:\s*1fr\s+2fr\s*;/,
    );
  });

  it('lays the result table out as labelled rows on the phone', () => {
    arrange(
      onboardingState({
        state: 'auto.result',
        summary: 'Everything is decided.',
        results: [
          { aspect: 'language', value: 'Deutsch', reason: 'default' },
          { aspect: 'roles', value: '31 roles', reason: 'detected' },
        ],
        links: { 'change:language': { href: '/api/v1/onboarding/change/language' } },
      }),
    );

    render(OnboardingView);

    const list = screen.getByTestId('auto-result-list');
    const items = list.querySelectorAll('li');
    const labels = [...items[0].querySelectorAll('.result-list__label')].map((label) =>
      label.textContent?.trim(),
    );
    expect(labels).toEqual(['Aspect', 'Value', 'Why', 'Change this aspect']);
    // The action pair stands only where the row carries an act: no empty labelled pair.
    expect(items[1].querySelectorAll('.result-list__label')).toHaveLength(3);

    const phone = blockOf(screensCss, '@media (max-width: 767px)');
    expect(ruleOf(phone, '.result-table')).toMatch(/display:\s*none\s*;/);
    expect(ruleOf(phone, 'ul.result-list')).toMatch(/display:\s*flex\s*;/);
  });
});

/**
 * The residue the amendment carries over (D0c): a consent whose only link is the accepting one, the
 * fallback's Back that re-reads the state, and the error pattern's command outside the catalogue.
 */
describe('the PLAN-64 residue still on main (D0c)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(onboardingState({}));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('declines with no link when the only link a consent offers is its accepting one', async () => {
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'harness.consent' }));
    arrange(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        kind: 'scan_harnesses',
        links: { yes: { href: '/api/v1/onboarding/harness/scan', next: 'harness.choose' } },
      }),
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Not now' }));
    await tick();

    // The refusal must never accept what it declines: with nothing but the accepting link, it
    // answers nothing rather than posting that link.
    expect(step).not.toHaveBeenCalled();
  });

  it('declines with no link when the only other link a consent offers remembers an acceptance', async () => {
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(onboardingState({ state: 'harness.consent' }));
    arrange(
      onboardingState({
        state: 'harness.consent',
        summary: 'Look for harnesses on this machine?',
        kind: 'scan_harnesses',
        links: {
          remember: { href: '/api/v1/onboarding/harness/consent', next: 'harness.consent' },
          yes: { href: '/api/v1/onboarding/harness/scan', next: 'harness.choose' },
        },
      }),
    );

    render(OnboardingView);
    await fireEvent.click(await screen.findByRole('button', { name: 'Not now' }));
    await tick();

    // `remember` is an acceptance too, not a way to decline: the refusal posts nothing.
    expect(step).not.toHaveBeenCalled();
  });

  it('re-reads the state on the fallback’s Back instead of walking the browser history', async () => {
    const back = vi.spyOn(window.history, 'back').mockImplementation(() => {});
    const read = vi.spyOn(apiClient, 'getOnboardingState');
    arrange(
      onboardingState({ state: 'unknown.mystery', summary: 'No screen claims it', links: {} }),
    );

    render(OnboardingView);
    await screen.findByTestId('missing-screen');
    const before = read.mock.calls.length;
    window.history.pushState({}, '', '/settings');

    await fireEvent.click(screen.getByRole('button', { name: 'Back' }));
    await waitFor(() => expect(read.mock.calls).toHaveLength(before + 1));

    expect(back).not.toHaveBeenCalled();
  });

  it('prints the error pattern’s command without the literal shell prompt', async () => {
    arrange(
      onboardingState({ state: 'unknown.mystery', summary: 'No screen claims it', links: {} }),
    );

    render(OnboardingView);

    const missing = screen.getByTestId('missing-screen');
    expect(missing.querySelector('code')).toHaveTextContent('pm-operator');
    expect(missing).not.toHaveTextContent('$ pm-operator');
  });
});
