import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen, waitFor, fireEvent, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { apiClient, type OnboardingState } from '../api/client';
import { runtimeStore } from '../stores/runtime';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import fs from 'node:fs';
import path from 'node:path';
import { makeRuntimeState } from '../test/runtimeState';
import { blockOf, stylesheetOf } from '../test/stylesheet';

describe('OnboardingView component', () => {
  beforeEach(() => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: false,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'onboard.mode',
          summary: 'Choose onboarding mode',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );
  });

  it('renders onboarding mode with the overview of the eight steps', () => {
    render(OnboardingView);

    const overview = screen.getByTestId('steps-overview');
    expect(within(overview).getAllByRole('listitem')).toHaveLength(8);
    expect(within(overview).getByText(/Ecosystems/)).toBeInTheDocument();
    expect(screen.getByText(/^8 steps\./)).toBeInTheDocument();

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Set up this machine for plan-marshall',
    );
    expect(screen.getAllByText(/Language/i).length).toBeGreaterThanOrEqual(1);
    expect(screen.getAllByText(/Harnesses/i).length).toBeGreaterThanOrEqual(1);
    expect(screen.getByRole('button', { name: /decide everything for me/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /begin with step 1/i })).toBeInTheDocument();
  });

  it('says how many steps there are and where the next visit continues (WR2-177)', () => {
    render(OnboardingView);

    const intro = screen.getByTestId('wizard-page-card').querySelector('.state-card__summary');
    expect(intro).toHaveTextContent(
      '8 steps. Nothing on this machine is looked at, run, or changed until you say so in that step. ' +
        'You can stop at any point; the next visit, here or in pm-operator, continues where you stopped.',
    );
    // The terminal's way on is not offered to a browser.
    expect(intro).not.toHaveTextContent('Enter at the prompt');
  });

  it('says that a state was answered elsewhere, and invents no answer (WR2-273)', async () => {
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    const read = vi
      .spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValue({ state: 'onboard.mode', summary: 'Choose onboarding mode' } as never);
    render(OnboardingView);
    await waitFor(() => expect(read).toHaveBeenCalled());
    await waitFor(() => expect(get(runtimeStore).onboarding?.state).toBe('onboard.mode'));
    // The place of the line is on the page before the line is, so its arrival is announced.
    const region = screen.getByTestId('onboarding-moved');
    expect(region).toHaveAttribute('role', 'status');
    expect(region.querySelector('p')).toBeNull();

    runtimeStore.update((s) => ({ ...s, onboardingMoved: true }));

    await waitFor(() => expect(region).toHaveTextContent(/^Answered elsewhere\.$/));
    expect(screen.getByTestId('onboarding-moved')).toBe(region);

    runtimeStore.update((s) => ({ ...s, onboardingMoved: false }));
    await waitFor(() => expect(region.querySelector('p')).toBeNull());
  });

  it('opens the setup with a read that reports no answer given elsewhere (WR2-273)', async () => {
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    const read = vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
      state: 'harness.consent',
      operator: { state: { state_id: 'harness.consent', kind: 'operator_wait' } },
    } as never);
    runtimeStore.update((s) => ({
      ...s,
      onboarding: {
        state: 'language.choose',
        operator: { state: { state_id: 'language.choose', kind: 'operator_wait' } },
      } as never,
    }));

    render(OnboardingView);

    await waitFor(() => expect(read).toHaveBeenCalled());
    await waitFor(() => expect(get(runtimeStore).onboarding?.state).toBe('harness.consent'));
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('opens without the line of an earlier visit, before the opening read answers (review F6)', () => {
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    // The read does not answer: what the page shows at once is what mounting it made of the flag.
    vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(new Promise(() => {}));
    runtimeStore.update((s) => ({ ...s, onboardingMoved: true }));

    render(OnboardingView);

    expect(get(runtimeStore).onboardingMoved).toBe(false);
    expect(screen.getByTestId('onboarding-moved').querySelector('p')).toBeNull();
  });

  it('takes the line with it when the page is left (review F6)', () => {
    const view = render(OnboardingView);
    runtimeStore.update((s) => ({ ...s, onboardingMoved: true }));

    view.unmount();

    expect(get(runtimeStore).onboardingMoved).toBe(false);
  });

  it('sets the mascot beside the list of steps, and hides it on a phone (WR2-176)', () => {
    render(OnboardingView);

    // The whole figure in the pose of the start, about 240 px, beside the list in one row.
    const figure = screen.getByTestId('mascot-figure');
    expect(figure).toHaveAttribute('data-pose', 'welcome');
    expect(figure).toHaveAttribute('data-crop', 'full');
    expect(figure).toHaveAttribute('height', '240');
    const row = figure.closest('.steps-start');
    expect(row).toContainElement(screen.getByTestId('steps-overview'));

    // jsdom applies no media query: the stylesheet is read. Below 768 px the figure has no box.
    const css = fs.readFileSync(path.resolve(__dirname, 'onboarding/screens.css'), 'utf-8');
    const phone = blockOf(css, '@media (max-width: 767px)');
    expect(blockOf(phone, '.steps-start__figure')).toMatch(/display:\s*none/);
    expect(blockOf(css, '.steps-start')).toMatch(/display:\s*flex/);
  });

  it('marks no step on the mode screen (WR2-181)', () => {
    const { container } = render(OnboardingView);

    expect(container.querySelector('[aria-current="step"]')).toBeNull();
  });

  it.each([
    ['providers.verify', 'Providers'],
    ['auto.result', null],
    ['onboard.summary', 'Done'],
  ] as [string, string | null][])(
    'marks the step the state %s belongs to, and one only (WR2-181)',
    (state, label) => {
      runtimeStore.update((s) => ({ ...s, currentState: { state, summary: 'A state' } }));
      const { container } = render(OnboardingView);

      const marked = Array.from(container.querySelectorAll('[aria-current="step"]'));
      expect(marked.map((item) => item.querySelector('.step-bar__label')?.textContent)).toEqual(
        label ? [label] : [],
      );
    },
  );

  it('moves the bar with the automatic run: it marks the step of the line the run works on', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentState: {
        state: 'auto.run',
        summary: 'Deciding everything',
        results: [
          { aspect: 'language', value: 'Deutsch, models too', reason: 'detected' },
          { aspect: 'providers', value: 'GitHub via gh 2.71' },
        ],
      },
    }));
    const { container } = render(OnboardingView);

    const marked = Array.from(container.querySelectorAll('[aria-current="step"]'));
    expect(marked.map((item) => item.querySelector('.step-bar__label')?.textContent)).toEqual([
      'Providers',
    ]);
  });

  it('ticks what the lines of the run recorded, and no aspect they left open (PLAN-UI3-40)', () => {
    runtimeStore.update((s) => ({
      ...s,
      completedSteps: 4,
      onboarding: null,
      currentState: {
        state: 'auto.run',
        summary: 'Deciding everything',
        results: [
          { aspect: 'language', value: 'Deutsch, models too', reason: 'detected' },
          { aspect: 'harness' },
          { aspect: 'catalogue', value: '8 models', reason: 'default' },
          { aspect: 'roles', value: 'deciding' },
        ],
      },
    }));
    const { container } = render(OnboardingView);

    const ticked = Array.from(container.querySelectorAll('.step-bar__item--done'));
    expect(ticked.map((item) => item.querySelector('.step-bar__label')?.textContent)).toEqual([
      'Language',
      'Ecosystems',
      'Models',
    ]);
  });

  it('renders consent box when in consent state', () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: false,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'harness.consent',
          summary: 'Look for coding agents',
          looks_for: 'Claude Code, OpenCode, Aider',
          runs: 'which claude, which opencode',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 2,
      }),
    );

    render(OnboardingView);

    // The heading is the catalogue's; the runtime's own sentence is not printed under it.
    expect(
      screen.getByRole('heading', { name: 'Look for harnesses on this machine?' }),
    ).toBeVisible();
    expect(screen.queryByText('Look for coding agents')).toBeNull();
    expect(screen.getByText('Claude Code, OpenCode, Aider')).toBeInTheDocument();
    expect(screen.getByText('which claude, which opencode')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^yes$/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /not now/i })).toBeInTheDocument();
  });

  it('renders the progress of a probe without naming a model it never stated', () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: false,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'harness.probe',
          summary: 'Checking harnesses',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 2,
      }),
    );

    render(OnboardingView);

    // The state carries no `count` for the title's placeholder, so the title without the figure is
    // the heading, and the runtime's summary stands nowhere.
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Checking the harnesses');
    expect(screen.queryByText('Checking harnesses')).toBeNull();
    // A probe states no role, harness or model, so the screen names none (the model sentence
    // belongs to the states that do state them, as `catalogue.advise` does).
    expect(screen.queryByText(/steward is working/i)).not.toBeInTheDocument();
  });

  it('says beside the waiting mark of the WorkingScreen what runs, in the catalogue’s words', () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: false,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'harness.probe',
          summary: 'Checking harnesses',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 2,
      }),
    );

    const { container } = render(OnboardingView);
    const working = container.querySelector('.model-working') as HTMLElement;
    expect(within(working).getByRole('status')).toHaveTextContent('Working …');
  });

  it('renders completed card when onboard.completed is reached', () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'onboard.completed',
          summary: 'Machine setup is complete',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 8,
      }),
    );

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('This machine is ready');
    expect(screen.getByRole('button', { name: /add a project/i })).toBeInTheDocument();
  });

  it('does not repeat the completion title as the body', () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Test Browser',
        machineName: 'mbp-oliver',
        currentRoute: 'onboarding',
        currentState: {
          state: 'onboard.completed',
          summary: 'This machine is ready',
        },
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 8,
      }),
    );

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('This machine is ready');
    expect(screen.getByText('Machine setup is complete.')).toBeInTheDocument();
    expect(screen.queryAllByText('This machine is ready')).toHaveLength(1);
  });

  it('takes its height from the frame and finds the heading without a test id (WC-277)', () => {
    const file = path.resolve(__dirname, 'OnboardingView.svelte');
    // The page stands below the top bar, inside the frame's band: no viewport height of its own.
    const page = blockOf(stylesheetOf(file), '.onboarding');
    expect(page).toMatch(/min-block-size:\s*100%/);
    expect(page).not.toMatch(/\d(d|s|l)?vh\b/);
    // The production path is not keyed on an attribute that exists for the tests.
    const script = /<script[^>]*>([\s\S]*?)<\/script>/.exec(fs.readFileSync(file, 'utf-8'))?.[1];
    expect(script).not.toMatch(/data-testid/);
  });

  describe('the primary act is the link the runtime preselects (WC-181)', () => {
    /**
     * @param state the state's id and facts
     * @param ids the ids of its links, in the order the runtime reports them
     * @param preselected the id the runtime marks, or `null` for none
     * @returns the spy of the step the view takes
     */
    function arrangeLinks(
      state: Record<string, unknown>,
      ids: string[],
      preselected: string | null,
    ) {
      const reported = {
        ...state,
        links: Object.fromEntries(ids.map((id) => [id, { href: `/api/v1/onboarding/${id}` }])),
        operator: {
          links: ids.map((id) => ({ id, ...(id === preselected ? { preselected: true } : {}) })),
        },
      } as unknown as OnboardingState;
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(reported);
      runtimeStore.update((s) => ({ ...s, currentState: reported, onboarding: reported }));
      return vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(reported);
    }

    it('draws the preselected link as the primary button, wherever it stands', () => {
      arrangeLinks({ state: 'harness.confirm' }, ['keep', 'again', 'skip'], 'keep');

      render(OnboardingView);

      const primary = document.querySelectorAll('[data-testid="wizard-page-footer"] .btn--primary');
      expect(primary).toHaveLength(1);
      expect(primary[0]).toHaveTextContent('Keep');
    });

    it('draws no primary button where the runtime preselects none: the last link is not it', () => {
      arrangeLinks({ state: 'harness.confirm' }, ['keep', 'again', 'skip'], null);

      render(OnboardingView);

      expect(screen.getAllByRole('button').length).toBeGreaterThanOrEqual(3);
      expect(document.querySelectorAll('.btn--primary')).toHaveLength(0);
    });

    it.each([
      ['language.choose', { interface: 'en', model: 'same' }, 'language-record'],
      [
        'harness.choose',
        {
          harnesses: [
            {
              harness_id: 'claude',
              name: 'Claude Code',
              found: true,
              supported: true,
              worker_eligible: true,
              default: true,
            },
          ],
        },
        'harness-check',
      ],
      ['providers.select', { providers: [] }, 'providers-record'],
    ] as [string, Record<string, unknown>, string][])(
      'sends the preselected link from the act of %s, and nothing where none is marked',
      async (state, facts, act) => {
        // The screen's own link names are absent: only the runtime's mark says which link the act is.
        const step = arrangeLinks({ state, ...facts }, ['proceed', 'other'], 'proceed');
        const { unmount } = render(OnboardingView);
        await fireEvent.click(await screen.findByTestId(act));
        await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
        expect(step.mock.calls[0][0]).toBe('proceed');
        unmount();

        const unmarked = arrangeLinks({ state, ...facts }, ['proceed', 'other'], null);
        unmarked.mockClear();
        render(OnboardingView);
        await fireEvent.click(await screen.findByTestId(act));
        await tick();
        expect(unmarked).not.toHaveBeenCalled();
      },
    );

    it('accepts a consent through the preselected link, never through the last one', async () => {
      /** @returns the consent's own act */
      function acceptButton(): HTMLElement {
        const button = document.querySelector<HTMLElement>('.consent-box__actions .btn--primary');
        if (!button) throw new Error('the consent draws no act');
        return button;
      }
      const step = arrangeLinks(
        { state: 'harness.consent', kind: 'scan_harnesses' },
        ['agree', 'later'],
        'agree',
      );
      const { unmount } = render(OnboardingView);
      await fireEvent.click(acceptButton());
      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
      expect(step.mock.calls[0][0]).toBe('agree');
      unmount();

      const unmarked = arrangeLinks(
        { state: 'harness.consent', kind: 'scan_harnesses' },
        ['agree', 'later'],
        null,
      );
      unmarked.mockClear();
      render(OnboardingView);
      await fireEvent.click(acceptButton());
      await tick();
      expect(unmarked).not.toHaveBeenCalled();
    });
  });

  describe('a later run from the settings', () => {
    /**
     * @param state the state the runtime reports
     * @param more what else the store holds
     */
    function arrangeLaterRun(state: OnboardingState, more: Record<string, unknown> = {}): void {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
      runtimeStore.set(
        makeRuntimeState({
          isInitialized: true,
          isPaired: true,
          isOnboarded: true,
          currentRoute: 'onboarding',
          currentState: state,
          onboarding: state,
          completedSteps: 8,
          ...more,
        }),
      );
    }

    it('shows that aspect alone in the step bar (WR2-207)', async () => {
      arrangeLaterRun({
        state: 'language.choose',
        interface: 'en',
        model: 'same',
        links: { back: { href: '/back' }, set: { href: '/set' } },
      } as unknown as OnboardingState);

      render(OnboardingView);

      const items = within(screen.getByRole('navigation')).getAllByRole('listitem');
      expect(items).toHaveLength(1);
      expect(items[0]).toHaveTextContent('Language');
      expect(items[0]).toHaveAttribute('aria-current', 'step');
      // Nothing of the first run stands beside it: no other step, no Done, no step to open.
      expect(screen.queryByText('Done')).toBeNull();
      expect(within(screen.getByRole('navigation')).queryByRole('button')).toBeNull();
    });

    it('says that the step could not be opened, and tries again (WR2-220)', async () => {
      arrangeLaterRun({ state: 'settings.choose', links: {} } as unknown as OnboardingState, {
        onboardingUnopened: 'language',
      });
      const read = vi.mocked(apiClient.getOnboardingState);
      const step = vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue({
        state: 'language.choose',
        interface: 'en',
        model: 'same',
        links: { back: { href: '/back' }, set: { href: '/set' } },
      } as unknown as OnboardingState);

      render(OnboardingView);

      const card = await screen.findByTestId('missing-screen');
      expect(within(card).getByRole('heading', { level: 1 })).toHaveTextContent(
        'This step cannot be opened right now',
      );
      // Not the terminal's sentence: the step is one of the web app's own.
      expect(card).not.toHaveTextContent('pm-operator');
      // The settings' own state does not send the page back while it says so.
      expect(get(runtimeStore).currentRoute).toBe('onboarding');

      read.mockResolvedValue({
        state: 'settings.choose',
        links: { 'reconfigure:language': { href: '/reconfigure/language' } },
      } as unknown as OnboardingState);
      await fireEvent.click(within(card).getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(step).toHaveBeenCalledWith('reconfigure:language', {}));
      await waitFor(() => expect(screen.getByTestId('language-screen')).toBeInTheDocument());
      expect(screen.queryByTestId('missing-screen')).toBeNull();
    });

    it('says that the runtime is at work where the Change found it working (second reading G2)', async () => {
      arrangeLaterRun(
        {
          state: 'roles.speech-write',
          links: {},
          operator: { state: { kind: 'job' } },
        } as unknown as OnboardingState,
        { onboardingUnopened: 'language', onboardingUnopenedWorking: true },
      );

      render(OnboardingView);

      const card = await screen.findByTestId('missing-screen');
      expect(within(card).getByRole('heading', { level: 1 })).toHaveTextContent(
        'This step cannot be opened right now',
      );
      expect(card).toHaveTextContent(
        'The runtime is still working on an earlier change. Try again when it is done.',
      );
      expect(card).not.toHaveTextContent('It did not open.');
      expect(within(card).getByRole('button', { name: 'Try again' })).toBeInTheDocument();
    });

    it('keeps the plain sentence where the Change found nothing at work (G2)', async () => {
      arrangeLaterRun({ state: 'settings.choose', links: {} } as unknown as OnboardingState, {
        onboardingUnopened: 'language',
      });

      render(OnboardingView);

      const card = await screen.findByTestId('missing-screen');
      expect(card).toHaveTextContent(
        'It did not open. What is recorded for this machine is unchanged.',
      );
      expect(card).not.toHaveTextContent('still working');
    });

    it('draws the link settings of a status state as a plain act beside the preselected one (G2)', async () => {
      arrangeLaterRun({
        state: 'providers.verified',
        summary: 'The provider check is done',
        // No Continue: beside it the way to the settings is not drawn, both lead to the same place.
        links: { check_again: { href: '/again' }, settings: { href: '/settings' } },
        operator: {
          state: { kind: 'operator_wait' },
          links: [
            { id: 'check_again', rel: 'next', preselected: true },
            { id: 'settings', rel: 'consult' },
          ],
        },
      } as unknown as OnboardingState);

      render(OnboardingView);

      const way = await screen.findByRole('button', { name: 'Open the machine settings' });
      expect(way).toHaveClass('btn--secondary');
      expect(screen.getByRole('button', { name: 'Check again' })).toHaveClass('btn--primary');
      expect(document.querySelectorAll('.btn--primary')).toHaveLength(1);
    });

    it('says the same for a state the runtime stands in and no screen draws (WR2-220)', async () => {
      arrangeLaterRun({ state: 'running_work.active', links: {} } as unknown as OnboardingState);
      const read = vi.mocked(apiClient.getOnboardingState);

      render(OnboardingView);

      const card = await screen.findByTestId('missing-screen');
      expect(card).toHaveTextContent('This step cannot be opened right now');
      expect(card).not.toHaveTextContent('pm-operator');
      expect(document.body.textContent).not.toContain('running_work.active');
      const before = read.mock.calls.length;
      await fireEvent.click(within(card).getByRole('button', { name: 'Try again' }));
      await waitFor(() => expect(read.mock.calls.length).toBeGreaterThan(before));

      // The way back leads to the settings the Change came from.
      await fireEvent.click(within(card).getByRole('button', { name: 'Back to the settings' }));
      expect(get(runtimeStore).currentRoute).toBe('settings');
    });

    it('keeps the terminal’s sentence for a state the terminal answers (WR2-220)', async () => {
      arrangeLaterRun({ state: 'entry.lan-open', links: {} } as unknown as OnboardingState);

      render(OnboardingView);

      const card = await screen.findByTestId('missing-screen');
      expect(card).toHaveTextContent('This screen is not available in the web app');
      expect(card).toHaveTextContent('pm-operator');
    });
  });

  describe('against the runtime', () => {
    /**
     * @param state the onboarding state the runtime reports
     * @returns the spy of the step the view takes
     */
    function arrange(state: OnboardingState) {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
      return vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(state);
    }

    const CONSENT: OnboardingState = {
      state: 'harness.consent',
      kind: 'scan_harnesses',
      summary: 'Look for coding agents',
      links: {
        no: { href: '/api/v1/onboarding/harness/consent/no' },
        yes: { href: '/api/v1/onboarding/harness/consent/yes' },
        remember: { href: '/api/v1/onboarding/harness/consent/remember' },
      },
    };

    it('names the consent by its kind and takes the yes link', async () => {
      const step = arrange(CONSENT);
      render(OnboardingView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Look for harnesses' }));

      expect(step).toHaveBeenCalledWith('yes', { remember: false });
    });

    it('takes the remember link when the operator chose not to be asked again', async () => {
      const step = arrange(CONSENT);
      render(OnboardingView);

      await fireEvent.click(await screen.findByTestId('consent-remember'));
      await fireEvent.click(screen.getByRole('button', { name: 'Look for harnesses' }));

      expect(step).toHaveBeenCalledWith('remember', { remember: true });
    });

    it('takes the no link when the operator declines', async () => {
      const step = arrange(CONSENT);
      render(OnboardingView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Not now' }));

      expect(step).toHaveBeenCalledWith('no', { remember: false });
    });

    it('accepts through the preselected link, and offers no decline where the state has neither no nor decline (WC-181)', async () => {
      // The preselected link stands first: its place in the list says nothing about it.
      const step = arrange({
        state: 'store.check-consent',
        summary: 'Check the store?',
        links: { default: { href: '/default' }, later: { href: '/later' } },
        operator: { links: [{ id: 'default', preselected: true }, { id: 'later' }] },
      } as unknown as OnboardingState);
      render(OnboardingView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Continue' }));
      expect(step).toHaveBeenLastCalledWith('default', { remember: false });

      // No other link of the state stands in for a decline: the act is disabled with its reason.
      const decline = screen.getByTestId('consent-decline');
      expect(decline).toHaveAttribute('aria-disabled', 'true');
      expect(decline).toHaveAttribute(
        'title',
        'The runtime does not offer this in the state it is in.',
      );
      await fireEvent.click(decline);
      expect(step).toHaveBeenLastCalledWith('default', { remember: false });
    });

    it('offers to go on without the advice while the steward works', async () => {
      const step = arrange({
        state: 'catalogue.advise',
        summary: 'The steward advises',
        tokens: 'about 4,000 tokens',
        links: { no_advice: { href: '/no-advice' } },
      });
      render(OnboardingView);

      expect(await screen.findByText('about 4,000 tokens')).toBeInTheDocument();
      // The act carries the words of its own link id, never one sentence for every link.
      await fireEvent.click(screen.getByRole('button', { name: 'No, without advice' }));

      expect(step).toHaveBeenCalledWith('no_advice', {});
    });

    it('lists every done step with the summary the runtime reported, or says it reported none', async () => {
      arrange({
        state: 'onboard.completed',
        completed_steps: 4,
        aspects: [
          { step: 1, summary: 'English' },
          { number: 3, value: 'Claude Code 2.4.1' },
          { step: 4 },
        ],
      });
      runtimeStore.update((s) => ({ ...s, completedSteps: 4 }));
      render(OnboardingView);

      const done = await screen.findByTestId('completed-steps');
      const rows = within(done).getAllByRole('listitem');
      expect(rows.map((row) => row.textContent?.replace(/\s+/g, ' ').trim())).toEqual([
        'Language English',
        'Harnesses Claude Code 2.4.1',
        'Models This step is recorded; no summary was reported for it.',
      ]);
    });

    it('says the state could not be loaded and loads it again on request', async () => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      const read = vi
        .spyOn(apiClient, 'getOnboardingState')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({ state: 'onboard.mode' });
      runtimeStore.update((s) => ({ ...s, isPaired: true }));
      render(OnboardingView);

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'The onboarding state could not be loaded.',
      );
      await fireEvent.click(screen.getByRole('button', { name: 'Load it again' }));

      await waitFor(() => expect(screen.queryByRole('alert')).toBeNull());
      expect(read).toHaveBeenCalledTimes(2);
      // The recovered step's heading takes the focus, so Retry is never a silent screen swap.
      await waitFor(() =>
        expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 })),
      );
    });

    it('moves the focus to the heading of a recovered step that is headed below the page (WC-277)', async () => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      vi.spyOn(apiClient, 'getOnboardingState')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({
          state: 'harness.consent',
          summary: 'Look for harnesses on this machine?',
          kind: 'scan_harnesses',
          links: { yes: { href: '/yes' } },
        } as never);
      runtimeStore.update((s) => ({ ...s, isPaired: true }));
      render(OnboardingView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Load it again' }));

      // The heading is found as a heading, by no attribute that exists for a test.
      await waitFor(() => {
        const heading = screen.getByRole('heading', { level: 2 });
        expect(heading).toHaveTextContent('Look for harnesses on this machine?');
        expect(document.activeElement).toBe(heading);
      });
    });
  });

  it('carries neither theme nor language nor a brand of its own', () => {
    render(OnboardingView);

    expect(screen.queryByRole('group', { name: 'Theme' })).toBeNull();
    expect(screen.queryByTestId('brand-mark')).toBeNull();
  });
});
