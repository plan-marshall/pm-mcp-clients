import { describe, it, expect, vi, beforeEach } from 'vitest';
import { tick } from 'svelte';
import { actSettled } from '../test/settled';
import { get } from 'svelte/store';
import path from 'node:path';
import { readFileSync } from 'node:fs';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import ProjectOnboardingView from './ProjectOnboardingView.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { reportBox } from '../test/resizeObserver';
import { actsFor } from '../actions/byState';
import { apiClient, type ProjectExplorer, type ProjectOnboardingState } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { navigateTo, runtimeStore } from '../stores/runtime';
import { ClientError } from '../api/errors';
import { loadMessages, loadPropertiesFile } from '../../test/catalogue-fixture';

const RUN: ProjectOnboardingState = {
  project_id: 'pm-mcp-clients',
  onboarding_id: 'onb-pm-mcp-clients',
  checkout_path: '/Users/oliver/git/pm-mcp-clients',
  step: 3,
  total_steps: 10,
  state: 'project.enrolment',
  summary: 'Enrol pm-mcp-clients with these settings?',
  chat_available: true,
  build_environment: {
    captured_at: '2026-10-18T08:00:00Z',
    source: 'terminal',
    variables: { PATH: '/usr/bin', JAVA_HOME: '/opt/java' },
  },
  links: { enrol: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
};

const EMPTY_EXPLORER: ProjectExplorer = {
  favourites: [],
  recent: [],
  all_projects: [],
  being_added: [],
};

const BEING_ADDED: ProjectExplorer = {
  ...EMPTY_EXPLORER,
  being_added: [
    {
      checkout_path: '~/git/cui-parent',
      current_step: 'Identity',
      step_number: 2,
      total_steps: 10,
      continue_link: '/api/v1/entries/ent-cui/continue',
      abandon_link: '/api/v1/entries/ent-cui/abandon',
    },
  ],
};

describe('ProjectOnboardingView component', () => {
  beforeEach(() => {
    vi.spyOn(apiClient, 'startProjectOnboarding').mockResolvedValue({ ok: true });
    vi.spyOn(apiClient, 'abandonOnboarding').mockResolvedValue();
    // No runtime answers the reads of the mark here: step 2 then stands without its mark fields and
    // sends none. The tests of the mark give the reads their answers.
    vi.spyOn(apiClient, 'getIdentityMarkProposal').mockRejectedValue(new Error('unavailable'));
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new Error('unavailable'));
    vi.spyOn(apiClient, 'subscribeEntryEvents').mockReturnValue(() => {});
    // The entry of a being-added run, exactly as the mock serves it: its state, its facts and the
    // one `set` link, with no `links` or `build_environment` on the explorer's row.
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.identity',
      step: 2,
      total_steps: 10,
      id: 'cui-parent',
      name: 'cui-parent',
      pilot: false,
      links: { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } },
    } as never);
  });

  it('renders the ten steps and the captured build environment of the current run', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());

    for (let step = 1; step <= 10; step++) {
      expect(screen.getByTestId(`project-step-${step}`)).toBeInTheDocument();
    }
    expect(screen.getByTestId('project-step-1')).toHaveTextContent('done');
    expect(screen.getByTestId('project-step-3')).toHaveAttribute('aria-current', 'step');
    expect(screen.getByTestId('project-step-4')).toHaveTextContent('waiting');

    expect(screen.getByTestId('project-build-environment')).toHaveTextContent(
      'captured by the terminal client',
    );
    expect(screen.getByTestId('project-build-environment')).toHaveTextContent('JAVA_HOME');
    expect(screen.getByTestId('project-chat-open')).not.toBeDisabled();
  });

  it('states each step’s state once, as a visually hidden word beside its mark', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());

    for (let step = 1; step <= 10; step++) {
      const item = screen.getByTestId(`project-step-${step}`);
      const statements = item.querySelectorAll('.step-line__status');
      expect(statements, `step ${step}`).toHaveLength(1);
      expect(statements[0]).toHaveClass('sr-only');
      expect(item.querySelectorAll('.step-line__indicator[aria-hidden="true"]')).toHaveLength(1);
    }
    expect(
      screen.getByTestId('project-step-1').querySelector('.step-line__status'),
    ).toHaveTextContent('done');
    expect(
      screen.getByTestId('project-step-3').querySelector('.step-line__status'),
    ).toHaveTextContent('current step');
    expect(
      screen.getByTestId('project-step-4').querySelector('.step-line__status'),
    ).toHaveTextContent('waiting');
  });

  it('wraps the step line from 1024 px and wider and scrolls it with a visible cue at the phone width only', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectOnboardingView.svelte'));

    expect(ruleOf(sheet, '.step-line__list')).toContain('flex-wrap: wrap');
    expect(ruleOf(sheet, '.step-line')).not.toContain('overflow-x: auto');

    const phone = blockOf(sheet, '@media (max-width: 767px)');
    expect(ruleOf(phone, '.step-line')).toContain('overflow-x: auto');
    expect(ruleOf(phone, '.step-line__list')).toContain('flex-wrap: nowrap');
    expect(ruleOf(phone, '.step-line__cue')).toContain('display: block');
  });

  it('draws the nested identity and build environment as dividers instead of surfaces', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectOnboardingView.svelte'));

    for (const selector of ['.identity', '.build-env']) {
      const rule = ruleOf(sheet, selector);
      expect(rule, selector).toContain('border-block-start: 1px solid var(--color-border)');
      expect(rule, selector).not.toContain('background-color');
      expect(rule, selector).not.toContain('border-radius');
    }
  });

  it('keeps every act of the step in the one act row at the card’s foot', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 2,
      state: 'project.identity',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());

    const card = screen.getByTestId('project-onboarding-step');
    expect(card.querySelector('.step-chat')).toBeNull();
    expect(card.querySelector('.identity__actions')).toBeNull();
    const rows = card.querySelectorAll('.state-card__actions');
    expect(rows).toHaveLength(1);
    expect(within(card).getByTestId('project-chat-open')).toBeInTheDocument();
    expect(within(card).getByTestId('project-identity-save')).toBeInTheDocument();
    // The project's record cannot be read here, so the step offers that read again where the mark's
    // fields would stand. A read offered again is no act of the step: it changes nothing of the run.
    const readAgain = within(card).getByTestId('project-identity-mark-read-again');
    const acts = within(card)
      .getAllByRole('button')
      .filter((button) => button !== readAgain);
    expect(acts.length).toBeGreaterThan(1);
    for (const button of acts) {
      expect(rows[0].contains(button), button.textContent?.trim() ?? '').toBe(true);
    }
  });

  it('re-measures the step line when the language switches', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
    messagesStore.set(loadMessages('de'));
    currentLocale.set('de');
    // jsdom measures nothing, so the line's width is derived from the labels actually rendered: a
    // measurement that ran before the translated labels reached the DOM reads the wrong width.
    let box = 0;
    vi.spyOn(Element.prototype, 'scrollWidth', 'get').mockImplementation(function (this: Element) {
      if (!(this as HTMLElement).classList?.contains('step-line')) return 0;
      const labels = Array.from(this.querySelectorAll('.step-line__label'));
      return labels.reduce((sum, label) => sum + (label.textContent?.length ?? 0), 0) * 10;
    });
    vi.spyOn(Element.prototype, 'clientWidth', 'get').mockImplementation(() => box);

    const { container } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());
    const line = container.querySelector('.step-line') as HTMLElement;
    // The German words are on screen before the first measurement, and they fit.
    expect(line.textContent).toContain('Identität');
    box = line.scrollWidth + 10;

    // A second measurement reads the width the test just set: the line fits again, and the Tab stop
    // goes away. A mock that froze the width at mount would keep the line overflowing here.
    messagesStore.set(loadMessages('de'));
    await waitFor(() => expect(line).toHaveAttribute('tabindex', '-1'));

    try {
      // A language whose step names are longer than the ones on screen: the line must be measured
      // again, not only when the window is resized.
      const longerEnglish = Object.fromEntries(
        Object.entries(loadMessages('en')).map(([key, text]) => [
          key,
          key.startsWith('project.step.') ? `${text} and more of it than the German words` : text,
        ]),
      );
      currentLocale.set('en');
      messagesStore.set(longerEnglish);

      await waitFor(() => expect(line).toHaveAttribute('tabindex', '0'));
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  });

  it('shows what is missing, the command and what happens next when a step needs the terminal', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      build_environment: null,
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const pattern = await screen.findByTestId('project-needs-terminal');
    expect(pattern).toHaveTextContent('This step needs a terminal');
    expect(pattern).toHaveTextContent('Still missing: the build environment of this machine');
    expect(pattern).toHaveTextContent('Run this in a terminal of this machine');
    expect(screen.getByTestId('project-needs-terminal-command')).toHaveTextContent(
      'pm-operator project add',
    );
    expect(pattern).toHaveTextContent('The run goes on as soon as the machine has it');
    // The step's own act stays secondary beside the pattern's own check.
    expect(screen.getByTestId('project-needs-terminal-check')).toHaveTextContent('Check again');
    expect(screen.queryByTestId('project-build-environment')).not.toBeInTheDocument();
  });

  it('re-reads the state when Check again is clicked', async () => {
    const loadSpy = vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      build_environment: null,
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await screen.findByTestId('project-needs-terminal');
    expect(loadSpy).toHaveBeenCalledTimes(1);

    // The terminal captured the environment meanwhile: the check reads the state again and the
    // pattern gives way to the captured environment.
    loadSpy.mockResolvedValue(RUN);
    await fireEvent.click(screen.getByTestId('project-needs-terminal-check'));

    await waitFor(() => expect(loadSpy).toHaveBeenCalledTimes(2));
    await waitFor(() =>
      expect(screen.queryByTestId('project-needs-terminal')).not.toBeInTheDocument(),
    );
    expect(screen.getByTestId('project-build-environment')).toHaveTextContent(
      'captured by the terminal client',
    );
  });

  it('proposes the identity of the step from the checkout and records it', async () => {
    const stepSpy = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 3,
      state: 'project.enrolment',
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      onboarding_id: null,
      project_id: null,
      step: 2,
      state: 'project.identity',
      summary: 'Identity',
      pilot: false,
      checkout_path: '~/git/cui-parent',
      links: { set: { href: '/api/v1/entries/ent-cui/step' }, abandon: { href: '#' } },
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const idField = (await screen.findByTestId('project-identity-id')) as HTMLInputElement;
    const nameField = screen.getByTestId('project-identity-name') as HTMLInputElement;
    const pilot = screen.getByTestId('project-identity-pilot');
    expect(idField.value).toBe('cui-parent');
    expect(nameField.value).toBe('cui-parent');
    expect(pilot).not.toBeChecked();

    await fireEvent.input(idField, { target: { value: 'cui-parent-checkout' } });
    await fireEvent.input(nameField, { target: { value: 'CUI Parent' } });
    await fireEvent.click(pilot);

    await fireEvent.click(screen.getByTestId('project-identity-save'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('pm-mcp-clients', 'set', {
        id: 'cui-parent-checkout',
        name: 'CUI Parent',
        pilot: true,
      }),
    );
  });

  it('opens the conflict card instead of overwriting a value changed in another client', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 4,
      state: 'project.operator',
      links: { apply: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
    });
    const stepSpy = vi
      .spyOn(apiClient, 'stepProjectOnboarding')
      .mockResolvedValueOnce({
        ...RUN,
        conflict: true,
        current_value: 'landing.main',
        wanted_value: 'landing.files',
      })
      .mockResolvedValueOnce({ ...RUN, step: 5, state: 'setup.project-settings' });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-step-link-apply')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-step-link-apply'));

    await waitFor(() => expect(screen.getByTestId('project-conflict')).toBeInTheDocument());
    expect(screen.getByTestId('project-conflict')).toHaveTextContent('landing.main');
    expect(screen.getByTestId('project-conflict')).toHaveTextContent('landing.files');

    await fireEvent.click(screen.getByTestId('project-conflict-apply'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenLastCalledWith('pm-mcp-clients', 'apply', {
        value: 'landing.files',
      }),
    );
    await waitFor(() => expect(screen.queryByTestId('project-conflict')).not.toBeInTheDocument());
  });

  it('holds the identity fields still while its conflict card stands, so no act on the card replaces typed text', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 2,
      state: 'project.identity',
      links: {},
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      epics: [],
      mark: { letters: 'CL', colour: 'indigo' },
    } as never);
    const step = vi
      .spyOn(apiClient, 'stepProjectOnboarding')
      .mockResolvedValueOnce({
        conflict: true,
        current_value: 'Clients of PM-MCP',
        wanted_value: 'CUI Parent',
      })
      .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    const name = await screen.findByTestId('project-identity-name');
    await fireEvent.input(name, { target: { value: 'CUI Parent' } });
    await fireEvent.click(screen.getByTestId('project-identity-save'));
    await screen.findByTestId('project-conflict');

    expect(name).toHaveAttribute('readonly');
    expect(screen.getByTestId('project-identity-id')).toHaveAttribute('readonly');
    await fireEvent.input(name, { target: { value: 'Other Name' } });

    await fireEvent.click(screen.getByTestId('project-conflict-apply'));
    await waitFor(() =>
      expect(step).toHaveBeenLastCalledWith('pm-mcp-clients', 'set', {
        id: 'pm-mcp-clients',
        name: 'CUI Parent',
        pilot: false,
      }),
    );
  });

  it('says before enrolment that the run goes on in the terminal and follows its entry events', async () => {
    let onEvent: ((event: string) => void) | undefined;
    let onEnd: (() => void) | undefined;
    vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback, options) => {
      onEvent = callback as (event: string) => void;
      onEnd = options?.onEnd;
      return () => {};
    });
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        { ...BEING_ADDED.being_added[0]!, current_step: 'Own settings', step_number: 4 },
      ],
    });
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.operator',
      step: 4,
      total_steps: 10,
      links: {},
    } as never);
    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
    const card = await screen.findByTestId('project-onboarding-step');
    expect(within(card).getByTestId('project-step-in-terminal')).toHaveTextContent(
      'This run goes on in the terminal client; this page follows it.',
    );
    expect(apiClient.subscribeEntryEvents).toHaveBeenCalledWith('ent-cui', expect.any(Function), {
      onEnd: expect.any(Function),
    });

    vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        { ...BEING_ADDED.being_added[0]!, current_step: 'Team settings', step_number: 5 },
      ],
    });
    vi.mocked(apiClient.getEntry).mockResolvedValue({
      state: 'setup.project-settings',
      step: 5,
      total_steps: 10,
      links: {},
    } as never);
    onEvent?.('state.entered');

    await waitFor(() =>
      expect(screen.getByTestId('project-step-5')).toHaveAttribute('aria-current', 'step'),
    );

    // A stream that ends permanently rereads the run once and is not restarted for its new answer.
    vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [{ ...BEING_ADDED.being_added[0]!, current_step: 'Workflow', step_number: 6 }],
    });
    vi.mocked(apiClient.getEntry).mockResolvedValue({
      state: 'setup.workflow',
      step: 6,
      total_steps: 10,
      links: {},
    } as never);
    onEnd?.();
    await waitFor(() =>
      expect(screen.getByTestId('project-step-6')).toHaveAttribute('aria-current', 'step'),
    );
    expect(apiClient.subscribeEntryEvents).toHaveBeenCalledTimes(1);
  });

  it('reads a pre-enrolment run again when the window gets the focus and it has no event stream', async () => {
    const row = { ...BEING_ADDED.being_added[0]!, continue_link: undefined };
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [row],
    });
    render(ProjectOnboardingView, { onboardingId: '~/git/cui-parent' });
    await screen.findByTestId('project-onboarding-step');
    expect(apiClient.subscribeEntryEvents).not.toHaveBeenCalled();

    vi.mocked(apiClient.getProjectExplorer).mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [{ ...row, current_step: 'Enrolment', step_number: 3 }],
    });
    await fireEvent(window, new Event('focus'));

    await waitFor(() =>
      expect(screen.getByTestId('project-step-3')).toHaveAttribute('aria-current', 'step'),
    );
  });

  it('keeps the current value and closes the conflict card without writing', async () => {
    const loadSpy = vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 4,
      state: 'project.operator',
      links: { apply: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
    });
    const stepSpy = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
      ...RUN,
      conflict: true,
      current_value: 'landing.main',
      wanted_value: 'landing.files',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-step-link-apply')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-step-link-apply'));
    await waitFor(() => expect(screen.getByTestId('project-conflict')).toBeInTheDocument());

    await fireEvent.click(screen.getByTestId('project-conflict-keep'));

    await waitFor(() => expect(screen.queryByTestId('project-conflict')).not.toBeInTheDocument());
    expect(stepSpy).toHaveBeenCalledTimes(1);
    expect(loadSpy).toHaveBeenCalledTimes(2);
  });

  it('says in the setup’s own words that its question has no planning role', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      chat_available: false,
      chat_disabled_reason: 'no_planning_role',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-chat-open')).toBeDisabled());
    expect(screen.getByTestId('project-chat-disabled')).toHaveTextContent(
      'No planning role is configured for these questions.',
    );
  });

  it.each([
    [
      'role_undefined',
      'the role the chat goes to does not exist or is invalid; check the roles in the setup',
    ],
    [
      'role_unqualified',
      'no configuration of the role the chat goes to qualifies yet; qualify one in the setup',
    ],
  ])('gives the closed reason %s of a chat that is not offered its words', async (code, words) => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      chat_available: false,
      chat_disabled_reason: code,
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const reason = await screen.findByTestId('project-chat-disabled');
    expect(reason).toHaveTextContent(words);
    expect(reason).not.toHaveTextContent(code);
  });

  it('never prints a reason it does not know, and never reads it as a message key', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      chat_available: false,
      // A key of the catalogue, served where a reason code belongs: it is no reason.
      chat_disabled_reason: 'project.identity.save',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const reason = await screen.findByTestId('project-chat-disabled');
    expect(reason).not.toHaveTextContent('Record the identity');
    expect(reason).not.toHaveTextContent('project.identity.save');
    expect(reason).toHaveTextContent('the runtime names a reason');
  });

  it('shows the setup chat turns and marks an untrusted one', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      chat: [
        {
          role: 'steward',
          text: 'The build wrapper reads its version from the pinned properties.',
          at: '2026-10-18T08:01:00Z',
          untrusted: true,
        },
      ],
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-chat-open')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-chat-open'));

    expect(screen.getByTestId('project-chat-drawer')).toBeInTheDocument();
    expect(screen.getByTestId('project-chat-drawer')).toHaveTextContent(
      'The build wrapper reads its version from the pinned properties.',
    );
    expect(screen.getByTestId('project-chat-drawer')).toHaveTextContent('untrusted');
  });

  it('opens the chat in the Dialog, taking the focus in and naming itself from its title', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const opener = await screen.findByTestId('project-chat-open');
    opener.focus();
    await fireEvent.click(opener);

    const dialog = await screen.findByRole('dialog', { name: 'Questions about this step' });
    expect(dialog).toHaveAttribute('data-testid', 'project-chat-drawer');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog.contains(document.activeElement)).toBe(true);
  });

  it('keeps Tab inside the chat, wrapping from its last control to its first', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const opener = await screen.findByTestId('project-chat-open');
    opener.focus();
    await fireEvent.click(opener);
    const dialog = await screen.findByTestId('project-chat-drawer');
    const input = within(dialog).getByTestId('project-chat-input');
    const close = within(dialog).getByTestId('project-chat-close');

    // An empty draft leaves the input and Close as the two focusables; Send is disabled.
    close.focus();
    await fireEvent.keyDown(window, { key: 'Tab' });
    expect(document.activeElement).toBe(input);
    expect(document.activeElement).not.toBe(opener);

    input.focus();
    await fireEvent.keyDown(window, { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(close);
    expect(document.activeElement).not.toBe(opener);
  });

  it('closes the chat on Escape and returns the focus to the opener', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const opener = await screen.findByTestId('project-chat-open');
    opener.focus();
    await fireEvent.click(opener);
    await screen.findByTestId('project-chat-drawer');

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(screen.queryByTestId('project-chat-drawer')).not.toBeInTheDocument();
    expect(document.activeElement).toBe(opener);
  });

  it('closes the chat from Close and returns the focus to the opener', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    // A mouse click does not focus the button in every browser (Safari leaves the focus on the
    // body), so this is the path that passes the opener as `returnFocusElement`.
    const opener = await screen.findByTestId('project-chat-open');
    await fireEvent.click(opener);
    const dialog = await screen.findByTestId('project-chat-drawer');

    await fireEvent.click(within(dialog).getByTestId('project-chat-close'));

    expect(screen.queryByTestId('project-chat-drawer')).not.toBeInTheDocument();
    expect(document.activeElement).toBe(opener);
  });

  it('keeps the chat open on a click on the backdrop', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const opener = await screen.findByTestId('project-chat-open');
    await fireEvent.click(opener);
    const dialog = await screen.findByTestId('project-chat-drawer');
    const backdrop = dialog.parentElement;
    expect(backdrop).not.toBeNull();

    await fireEvent.click(backdrop as HTMLElement);

    expect(screen.getByTestId('project-chat-drawer')).toBeInTheDocument();
  });

  it('labels the chat field and sends the typed question', async () => {
    const stepSpy = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue(RUN);
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const opener = await screen.findByTestId('project-chat-open');
    await fireEvent.click(opener);

    const field = screen.getByRole('textbox', { name: 'Your question' });
    expect(field).not.toHaveAttribute('placeholder');

    await fireEvent.input(field, { target: { value: 'What is this step?' } });
    await fireEvent.click(screen.getByTestId('project-chat-send'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('pm-mcp-clients', 'chat', {
        text: 'What is this step?',
      }),
    );
  });

  describe('a question that could not be sent (WC-034)', () => {
    /**
     * Opens the chat of the run and types a question.
     *
     * @returns the chat's dialog and its field
     */
    async function typeQuestion(): Promise<{ dialog: HTMLElement; field: HTMLElement }> {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      const dialog = screen.getByTestId('project-chat-drawer');
      const field = within(dialog).getByRole('textbox', { name: 'Your question' });
      await fireEvent.input(field, { target: { value: 'What is this step?' } });
      return { dialog, field };
    }

    it('keeps the typed question and says the failure inside the chat', async () => {
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockRejectedValue(new Error('boom'));
      const { dialog, field } = await typeQuestion();

      await fireEvent.click(screen.getByTestId('project-chat-send'));

      const said = await within(dialog).findByRole('alert');
      expect(said).toHaveTextContent('The question could not be sent');
      expect(field).toHaveValue('What is this step?');
    });

    it('says a refused question inside the chat too, and does not take the refusal for the run', async () => {
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        conflict: true,
        current_value: 'landing.main',
      });
      const { dialog, field } = await typeQuestion();

      await fireEvent.click(screen.getByTestId('project-chat-send'));

      expect(await within(dialog).findByRole('alert')).toHaveTextContent(
        'The question could not be sent',
      );
      expect(field).toHaveValue('What is this step?');
      expect(screen.queryByTestId('project-conflict')).not.toBeInTheDocument();
    });

    it('empties the field once the question is sent, and says no failure', async () => {
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        ...RUN,
        chat: [{ role: 'operator', text: 'What is this step?' }],
      } as never);
      const { dialog, field } = await typeQuestion();

      await fireEvent.click(screen.getByTestId('project-chat-send'));

      await waitFor(() => expect(field).toHaveValue(''));
      expect(within(dialog).queryByRole('alert')).not.toBeInTheDocument();
      expect(dialog).toHaveTextContent('What is this step?');
    });

    it('says it in German', async () => {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      try {
        vi.spyOn(apiClient, 'stepProjectOnboarding').mockRejectedValue(new Error('boom'));
        vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
        render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
        await fireEvent.click(await screen.findByTestId('project-chat-open'));
        const dialog = screen.getByTestId('project-chat-drawer');
        await fireEvent.input(within(dialog).getByRole('textbox'), { target: { value: 'Was?' } });

        await fireEvent.click(screen.getByTestId('project-chat-send'));

        expect(await within(dialog).findByRole('alert')).toHaveTextContent(
          'Die Frage konnte nicht gesendet werden',
        );
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });
  });

  it('names what was skipped, with its reason, on the ready card (WC-035)', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 10,
      state: 'project.completed',
      steps: [
        { step: 7, status: 'done' },
        { step: 8, status: 'skipped', reason: 'no model is configured' },
      ],
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const skipped = await screen.findByTestId('project-ready-skipped');
    expect(within(skipped).getAllByRole('term')).toHaveLength(1);
    expect(skipped).toHaveTextContent('Roles');
    expect(skipped).toHaveTextContent(
      'skipped: no model is configured; a later run of the setup offers it again',
    );
  });

  it('names nothing as skipped on the ready card of a run that skipped nothing (WC-035)', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 10,
      state: 'project.completed',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await screen.findByTestId('project-onboarding-complete');
    expect(screen.queryByTestId('project-ready-skipped')).not.toBeInTheDocument();
  });

  it('reads the run a changed project names, and shows nothing of the one before (WC-176)', async () => {
    const read = vi.spyOn(apiClient, 'getProjectOnboarding').mockImplementation(async (id) => ({
      ...RUN,
      project_id: id,
      checkout_path: `/Users/oliver/git/${id}`,
      step: id === 'pm-mcp-clients' ? 3 : 5,
    }));

    const { rerender } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await waitFor(() =>
      expect(screen.getByTestId('project-step-3')).toHaveAttribute('aria-current', 'step'),
    );

    await rerender({ projectId: 'cui-parent' });

    await waitFor(() => expect(read).toHaveBeenLastCalledWith('cui-parent'));
    await waitFor(() =>
      expect(screen.getByTestId('project-step-5')).toHaveAttribute('aria-current', 'step'),
    );
    expect(screen.getByTestId('project-onboarding-step')).toHaveTextContent(
      '/Users/oliver/git/cui-parent',
    );
  });

  it('drops the answer of the run it was asked for before, once another one is named (WC-176)', async () => {
    let answerFirst: ((run: ProjectOnboardingState) => void) | undefined;
    vi.spyOn(apiClient, 'getProjectOnboarding').mockImplementation((id) =>
      id === 'pm-mcp-clients'
        ? new Promise<ProjectOnboardingState>((resolve) => {
            answerFirst = resolve;
          })
        : Promise.resolve({ ...RUN, project_id: id, checkout_path: `/git/${id}`, step: 5 }),
    );

    const { rerender } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await waitFor(() => expect(answerFirst).toBeDefined());
    await rerender({ projectId: 'cui-parent' });
    await waitFor(() =>
      expect(screen.getByTestId('project-step-5')).toHaveAttribute('aria-current', 'step'),
    );

    // The read of the first project answers last: it is not the run on screen.
    answerFirst?.(RUN);
    await Promise.resolve();
    await Promise.resolve();

    expect(screen.getByTestId('project-step-5')).toHaveAttribute('aria-current', 'step');
    expect(screen.getByTestId('project-onboarding-step')).toHaveTextContent('/git/cui-parent');
  });

  describe('the forms of the setup (WC-177)', () => {
    it('records the identity with Enter: its fields are a form and Record the identity its submit', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      const act = vi.spyOn(apiClient, 'actByHref').mockResolvedValue(null);

      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

      const form = (await screen.findByTestId('project-identity-id')).closest('form');
      expect(form).not.toBeNull();
      const save = screen.getByTestId('project-identity-save');
      expect(save).toHaveAttribute('type', 'submit');
      expect(save).toHaveAttribute('form', form!.id);
      expect(form!.id).not.toBe('');

      await fireEvent.submit(form!);

      await waitFor(() => expect(act).toHaveBeenCalledTimes(1));
    });

    it('sends the question with Enter: the chat’s field is a form and Send its submit', async () => {
      const stepSpy = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue(RUN);
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      const field = screen.getByRole('textbox', { name: 'Your question' });

      const form = field.closest('form');
      expect(form).not.toBeNull();
      expect(screen.getByTestId('project-chat-send')).toHaveAttribute('type', 'submit');
      expect(form).toContainElement(screen.getByTestId('project-chat-send'));

      // Without a question Enter sends nothing.
      await fireEvent.submit(form!);
      expect(stepSpy).not.toHaveBeenCalled();

      await fireEvent.input(field, { target: { value: 'Why?' } });
      await fireEvent.submit(form!);

      await waitFor(() =>
        expect(stepSpy).toHaveBeenCalledWith('pm-mcp-clients', 'chat', { text: 'Why?' }),
      );
    });

    /** @returns whether leaving the page now is asked for first */
    function leavingAsks(): boolean {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    }

    it('asks before a typed checkout path is lost, and not for an empty form', async () => {
      render(ProjectOnboardingView, {});
      const field = await screen.findByTestId('project-checkout-path');
      expect(leavingAsks()).toBe(false);

      await fireEvent.input(field, { target: { value: '~/git/new-service' } });

      await waitFor(() => expect(leavingAsks()).toBe(true));
    });

    it('asks before a changed identity is lost, and not for the proposal as it was read', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      const name = await screen.findByTestId('project-identity-name');
      expect(leavingAsks()).toBe(false);

      await fireEvent.input(name, { target: { value: 'CUI Parent' } });

      await waitFor(() => expect(leavingAsks()).toBe(true));
    });

    describe('the identity while another client moves the run (PLAN-UI3-40)', () => {
      /**
       * Serves the run being added at a step.
       *
       * @param step the step the run waits at
       * @param facts what its entry publishes
       */
      function serveRunAt(step: number, facts: Record<string, unknown> = {}): void {
        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
          ...EMPTY_EXPLORER,
          being_added: [{ ...BEING_ADDED.being_added[0]!, step_number: step }],
        });
        const states = ['project.checkout', 'project.identity', 'project.enrolment'];
        vi.mocked(apiClient.getEntry).mockResolvedValue({
          state: states[step - 1],
          step,
          total_steps: 10,
          links: {},
          ...facts,
        } as never);
      }

      /** @returns an act that announces that the run moved, as the runtime does */
      function followedRun(): () => void {
        let onEvent: ((event: string) => void) | undefined;
        vi.mocked(apiClient.subscribeEntryEvents).mockImplementation((_id, callback) => {
          onEvent = callback as (event: string) => void;
          return () => {};
        });
        return () => onEvent?.('state.entered');
      }

      const SET_LINK = { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } };
      const BACK_LINK = { back: { href: '/api/v1/entries/ent-cui/links/back', method: 'POST' } };

      /** Waits until the page shows the run at a step. */
      async function atStep(step: number): Promise<void> {
        await waitFor(() =>
          expect(screen.getByTestId(`project-step-${step}`)).toHaveAttribute(
            'aria-current',
            'step',
          ),
        );
      }

      beforeEach(() => {
        vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
          letters: 'CP',
          colour: 'lagoon',
        });
      });

      it('shows the run’s own name and the mark’s fields once the run reaches ② under the open page', async () => {
        const moved = followedRun();
        serveRunAt(1);
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await atStep(1);

        serveRunAt(2, { id: 'parent-pom', name: 'The parent POM', links: SET_LINK });
        moved();

        expect(await screen.findByTestId('project-identity-name')).toHaveValue('The parent POM');
        expect(screen.getByTestId('project-identity-id')).toHaveValue('parent-pom');
        expect(await screen.findByTestId('project-identity-mark')).toBeInTheDocument();
        expect(leavingAsks()).toBe(false);
      });

      it('keeps one typed field and takes the run’s new value for the other', async () => {
        const moved = followedRun();
        serveRunAt(2, { id: 'cui-parent', name: 'cui-parent', links: SET_LINK });
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await fireEvent.input(await screen.findByTestId('project-identity-name'), {
          target: { value: 'CUI Parent' },
        });

        serveRunAt(2, { id: 'parent-pom', name: 'The parent POM', links: SET_LINK });
        moved();

        await waitFor(() =>
          expect(screen.getByTestId('project-identity-id')).toHaveValue('parent-pom'),
        );
        expect(screen.getByTestId('project-identity-name')).toHaveValue('CUI Parent');
      });

      it('asks nothing where another client recorded another name and nothing was typed', async () => {
        const moved = followedRun();
        serveRunAt(2, { id: 'cui-parent', name: 'cui-parent', links: SET_LINK });
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await screen.findByTestId('project-identity-name');

        serveRunAt(3, { id: 'cui-parent', name: 'The parent POM', links: BACK_LINK });
        moved();
        await atStep(3);

        expect(leavingAsks()).toBe(false);
        expect(screen.queryByTestId('project-identity-unsent')).toBeNull();
      });

      it('shows a typed identity beside the recorded one at the later step, and drops it', async () => {
        const moved = followedRun();
        serveRunAt(2, { id: 'cui-parent', name: 'cui-parent', links: SET_LINK });
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await fireEvent.input(await screen.findByTestId('project-identity-name'), {
          target: { value: 'CUI Parent' },
        });
        await waitFor(() => expect(leavingAsks()).toBe(true));

        serveRunAt(3, { id: 'cui-parent', name: 'The parent POM', links: BACK_LINK });
        moved();
        await atStep(3);

        const unsent = screen.getByTestId('project-identity-unsent');
        expect(unsent).toHaveTextContent('Recorded: The parent POM');
        expect(unsent).toHaveTextContent('Yours: CUI Parent');
        expect(within(unsent).getAllByTestId('project-identity-unsent-row')).toHaveLength(1);
        expect(leavingAsks()).toBe(true);

        await fireEvent.click(screen.getByTestId('project-identity-unsent-drop'));

        await waitFor(() => expect(leavingAsks()).toBe(false));
        expect(screen.queryByTestId('project-identity-unsent')).toBeNull();
      });

      /** Types another name at ② of the followed run. */
      async function typeName(): Promise<void> {
        serveRunAt(2, { id: 'cui-parent', name: 'cui-parent', links: SET_LINK });
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await fireEvent.input(await screen.findByTestId('project-identity-name'), {
          target: { value: 'CUI Parent' },
        });
        await waitFor(() => expect(leavingAsks()).toBe(true));
      }

      it('keeps a typed identity when the run ended under the page: it is shown there, and dropped', async () => {
        const moved = followedRun();
        await typeName();

        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EMPTY_EXPLORER);
        moved();

        const gone = await screen.findByTestId('project-onboarding-gone');
        const unsent = within(gone).getByTestId('project-identity-unsent');
        expect(unsent).toHaveTextContent('Yours: CUI Parent');
        expect(unsent).not.toHaveTextContent('Recorded');
        expect(unsent).not.toHaveTextContent('Another client');
        expect(within(unsent).queryByTestId('project-identity-unsent-take')).toBeNull();
        expect(leavingAsks()).toBe(true);

        await fireEvent.click(within(unsent).getByTestId('project-identity-unsent-drop'));

        await waitFor(() => expect(leavingAsks()).toBe(false));
        expect(screen.queryByTestId('project-identity-unsent')).toBeNull();
      });

      it('keeps a typed identity when the run was enrolled under the page, beside the recorded one', async () => {
        const moved = followedRun();
        await typeName();

        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
          ...EMPTY_EXPLORER,
          all_projects: [{ project_id: 'ent-cui' }],
        } as never);
        vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
          ...RUN,
          project_id: 'ent-cui',
          // The enrolled run carries an id of its own; the checkout says that it is the same one.
          onboarding_id: 'onb-ent-cui',
          checkout_path: BEING_ADDED.being_added[0]!.checkout_path,
          name: 'The parent POM',
          step: 4,
          state: 'project.team',
          links: {},
        });
        moved();
        await atStep(4);

        const unsent = screen.getByTestId('project-identity-unsent');
        expect(unsent).toHaveTextContent('Recorded: The parent POM');
        expect(unsent).toHaveTextContent('Yours: CUI Parent');
        expect(within(unsent).queryByTestId('project-identity-unsent-take')).toBeNull();
        expect(leavingAsks()).toBe(true);
      });

      it('does not call an identity overtaken while this page itself records it', async () => {
        const moved = followedRun();
        await typeName();
        const answer = Promise.withResolvers<unknown>();
        vi.spyOn(apiClient, 'actByHref').mockReturnValue(answer.promise as never);
        await fireEvent.click(screen.getByTestId('project-identity-save'));
        await waitFor(() => expect(apiClient.actByHref).toHaveBeenCalled());

        serveRunAt(3, { id: 'cui-parent', name: 'The parent POM', links: BACK_LINK });
        moved();
        await atStep(3);
        expect(screen.queryByTestId('project-identity-unsent')).toBeNull();

        answer.reject(new ClientError('timeout'));

        expect(await screen.findByTestId('project-identity-unsent')).toHaveTextContent(
          'Yours: CUI Parent',
        );
      });

      it('shows the ready card although the explorer lost the run before the act answered', async () => {
        const moved = followedRun();
        await typeName();
        const answer = Promise.withResolvers<unknown>();
        vi.spyOn(apiClient, 'actByHref').mockReturnValue(answer.promise as never);
        await fireEvent.click(screen.getByTestId('project-identity-save'));
        await waitFor(() => expect(apiClient.actByHref).toHaveBeenCalled());
        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EMPTY_EXPLORER);
        moved();
        await screen.findByTestId('project-onboarding-gone');

        answer.resolve({
          state: 'project.completed',
          step: 10,
          project_id: 'cui-parent',
          links: {},
        });

        expect(await screen.findByTestId('project-onboarding-complete')).toBeInTheDocument();
        expect(screen.queryByTestId('project-onboarding-gone')).toBeNull();
        expect(leavingAsks()).toBe(false);
      });

      it('goes back to ② with the typed name and mark, which are sent from there', async () => {
        const moved = followedRun();
        serveRunAt(2, { id: 'cui-parent', name: 'cui-parent', links: SET_LINK });
        const act = vi.spyOn(apiClient, 'actByHref').mockImplementation(async () => {
          serveRunAt(2, { id: 'cui-parent', name: 'The parent POM', links: SET_LINK });
          return {} as never;
        });
        render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
        await fireEvent.input(await screen.findByTestId('project-identity-name'), {
          target: { value: 'CUI Parent' },
        });
        await fireEvent.click(await screen.findByRole('radio', { name: 'Plum' }));
        serveRunAt(3, { id: 'cui-parent', name: 'The parent POM', links: BACK_LINK });
        moved();
        await atStep(3);
        expect(screen.getByTestId('project-identity-unsent')).toHaveTextContent('Yours: CP · Plum');

        await fireEvent.click(screen.getByTestId('project-identity-unsent-take'));

        expect(await screen.findByTestId('project-identity-name')).toHaveValue('CUI Parent');
        expect(act).toHaveBeenCalledWith('/api/v1/entries/ent-cui/links/back');
        expect(await screen.findByRole('radio', { name: 'Plum' })).toBeChecked();
        await fireEvent.click(screen.getByTestId('project-identity-save'));
        await waitFor(() =>
          expect(act).toHaveBeenLastCalledWith('/api/v1/entries/ent-cui/links/set', {
            id: 'cui-parent',
            name: 'CUI Parent',
            pilot: false,
            mark: { letters: 'CP', colour: 'plum' },
          }),
        );
      });
    });

    describe('a read of an enrolled run that failed', () => {
      const AT_IDENTITY = {
        ...RUN,
        step: 2,
        state: 'project.identity',
        name: 'first',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      } as ProjectOnboardingState;

      it('keeps the typed identity: leaving asks over the error, and the next read shows it', async () => {
        const waiting = { ...RUN, build_environment: null, name: 'recorded' };
        vi.spyOn(apiClient, 'getProjectOnboarding')
          .mockResolvedValueOnce(AT_IDENTITY)
          .mockRejectedValueOnce(new ClientError('timeout'))
          .mockResolvedValue(waiting);
        vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue(waiting);
        render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
        await fireEvent.input(await screen.findByTestId('project-identity-name'), {
          target: { value: 'Mine' },
        });
        // The answer to a question brings the run where another client has moved it.
        await fireEvent.click(screen.getByTestId('project-chat-open'));
        const question = screen.getByRole('textbox', { name: 'Your question' });
        await fireEvent.input(question, { target: { value: 'Why?' } });
        await fireEvent.submit(question.closest('form')!);
        await screen.findByTestId('project-identity-unsent');

        await fireEvent.click(screen.getByTestId('project-needs-terminal-check'));
        const failed = await screen.findByTestId('project-onboarding-error');
        expect(leavingAsks()).toBe(true);
        await fireEvent.click(within(failed).getByRole('button'));

        expect(await screen.findByTestId('project-identity-unsent')).toHaveTextContent(
          'Yours: Mine',
        );
      });

      it('reads the mark again with the run, where its answer came while there was none', async () => {
        const held = { mark: { letters: 'CL', colour: 'indigo' } } as never;
        const late = Promise.withResolvers<never>();
        vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
          letters: 'CL',
          colour: 'lagoon',
        });
        vi.spyOn(apiClient, 'getProjectDetail')
          .mockResolvedValueOnce(held)
          .mockReturnValueOnce(late.promise)
          .mockResolvedValue(held);
        vi.spyOn(apiClient, 'getProjectOnboarding')
          .mockResolvedValueOnce(AT_IDENTITY)
          .mockRejectedValueOnce(new ClientError('timeout'))
          .mockResolvedValue(AT_IDENTITY);
        vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
          conflict: true,
          current_value: 'theirs',
          wanted_value: 'mine',
        });
        render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
        await screen.findByTestId('project-identity-mark');
        await fireEvent.click(screen.getByTestId('project-identity-save'));
        await fireEvent.click(await screen.findByTestId('project-conflict-keep'));
        const failed = await screen.findByTestId('project-onboarding-error');
        late.resolve(held);
        await tick();

        await fireEvent.click(within(failed).getByRole('button'));

        expect(await screen.findByTestId('project-identity-mark')).toBeInTheDocument();
      });
    });

    it('asks before a typed question is lost', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      expect(leavingAsks()).toBe(false);

      await fireEvent.input(screen.getByRole('textbox', { name: 'Your question' }), {
        target: { value: 'Why?' },
      });

      await waitFor(() => expect(leavingAsks()).toBe(true));
    });

    it('asks before the app itself leaves a typed checkout path: Stay keeps page and path, Leave goes', async () => {
      runtimeStore.update((s) => ({ ...s, currentRoute: 'project-onboarding' }));
      render(ProjectOnboardingView, {});
      const field = await screen.findByTestId('project-checkout-path');
      await fireEvent.input(field, { target: { value: '~/git/new-service' } });
      await waitFor(() => expect(leavingAsks()).toBe(true));

      // A click in the rail, a breadcrumb or an act: the app's own route change.
      navigateTo('projects');

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
      expect(field).toHaveValue('~/git/new-service');

      navigateTo('projects');
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
    });

    it('does not ask about a run it showed and that is gone, and starts no setup in its place', async () => {
      vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
        state: 'project.enrolment',
        step: 3,
        total_steps: 10,
        links: {},
      } as never);
      // The terminal enrolled the run meanwhile: the explorer lists it no longer.
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(BEING_ADDED)
        .mockResolvedValue(EMPTY_EXPLORER);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

      await fireEvent.click(await screen.findByTestId('project-needs-terminal-check'));

      // The page says that the run is gone; it does not offer its path to start another setup.
      expect(await screen.findByTestId('project-onboarding-gone')).toBeInTheDocument();
      expect(screen.queryByTestId('project-checkout-path')).toBeNull();
      expect(leavingAsks()).toBe(false);
    });

    it('does not ask about the identity of a run the operator abandoned', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.input(await screen.findByTestId('project-identity-name'), {
        target: { value: 'CUI Parent' },
      });
      await waitFor(() => expect(leavingAsks()).toBe(true));

      await fireEvent.click(screen.getByTestId('project-step-menu'));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(leavingAsks()).toBe(false);
    });
  });

  describe('a page that is given another run while an act is under way (review of WC-176)', () => {
    /** Two runs being added, each with its entry. */
    const TWO_RUNS: ProjectExplorer = {
      ...EMPTY_EXPLORER,
      being_added: [
        BEING_ADDED.being_added[0]!,
        {
          checkout_path: '~/git/second',
          current_step: 'Identity',
          step_number: 2,
          total_steps: 10,
          continue_link: '/api/v1/entries/ent-two/continue',
          abandon_link: '/api/v1/entries/ent-two/abandon',
        },
      ],
    };

    /** Serves both runs, each with its own `set` link. */
    function serveTwoRuns(): void {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(TWO_RUNS);
      vi.spyOn(apiClient, 'getEntry').mockImplementation(
        async (id) =>
          ({
            state: 'project.identity',
            step: 2,
            total_steps: 10,
            pilot: false,
            links: { set: { href: `/api/v1/entries/${id}/links/set`, method: 'POST' } },
          }) as never,
      );
    }

    /** @returns the step card once it shows the second run */
    async function secondRunOnScreen(): Promise<HTMLElement> {
      await waitFor(() =>
        expect(screen.getByTestId('project-onboarding-step')).toHaveTextContent('~/git/second'),
      );
      return screen.getByTestId('project-onboarding-step');
    }

    it('does not show the ready card of the run before, whose identity is answered late', async () => {
      serveTwoRuns();
      let answerFirst: ((answer: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'actByHref').mockReturnValue(
        new Promise((resolve) => {
          answerFirst = resolve;
        }) as never,
      );
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-identity-save'));
      await waitFor(() => expect(answerFirst).toBeDefined());

      await rerender({ onboardingId: 'ent-two' });
      await secondRunOnScreen();

      answerFirst?.({ state: 'project.completed', step: 10, total_steps: 10, links: {} });
      await Promise.resolve();
      await tick();

      expect(screen.queryByTestId('project-onboarding-complete')).not.toBeInTheDocument();
      expect(await secondRunOnScreen()).toBeInTheDocument();
      // The act of the run before does not hold the acts of this one.
      expect(screen.getByTestId('project-identity-save')).not.toHaveAttribute('aria-busy');
    });

    it('records the identity of this run while the one before is still being recorded', async () => {
      serveTwoRuns();
      const act = vi
        .spyOn(apiClient, 'actByHref')
        .mockReturnValue(Promise.withResolvers<never>().promise);
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-identity-save'));
      await waitFor(() => expect(act).toHaveBeenCalledOnce());
      await rerender({ onboardingId: 'ent-two' });
      await secondRunOnScreen();

      await fireEvent.click(screen.getByTestId('project-identity-save'));

      await waitFor(() =>
        expect(act).toHaveBeenLastCalledWith(
          '/api/v1/entries/ent-two/links/set',
          expect.objectContaining({ pilot: false }),
        ),
      );
    });

    it('does not say the failure of the run before on the run it shows now', async () => {
      serveTwoRuns();
      let failFirst: ((failure: Error) => void) | undefined;
      vi.spyOn(apiClient, 'actByHref').mockReturnValue(
        new Promise((_resolve, reject) => {
          failFirst = reject;
        }) as never,
      );
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-identity-save'));
      await waitFor(() => expect(failFirst).toBeDefined());

      await rerender({ onboardingId: 'ent-two' });
      const card = await secondRunOnScreen();

      failFirst?.(new Error('boom'));
      await Promise.resolve();
      await tick();

      expect(within(card).queryByRole('alert')).not.toBeInTheDocument();
    });

    it('posts nothing for the run it shows now when the mark of the run before arrives late', async () => {
      serveTwoRuns();
      let answerFirst: ((proposal: { letters: string; colour: string }) => void) | undefined;
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            // Only the proposal of the first run is slow.
            if (answerFirst) resolve({ letters: 'SE', colour: 'ocean' });
            else answerFirst = resolve;
          }),
      );
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      const save = await screen.findByTestId('project-identity-save');
      await waitFor(() => expect(answerFirst).toBeDefined());
      // The press waits for the proposal of the mark.
      await fireEvent.click(save);
      expect(byHref).not.toHaveBeenCalled();

      await rerender({ onboardingId: 'ent-two' });
      await secondRunOnScreen();
      answerFirst?.({ letters: 'CP', colour: 'lagoon' });
      // The wait of the press before is over once the act is no longer busy.
      await waitFor(() =>
        expect(screen.getByTestId('project-identity-save')).not.toHaveAttribute('aria-busy'),
      );
      await tick();

      // Nobody pressed an act of the second run.
      expect(byHref).not.toHaveBeenCalled();
    });

    it('does not say on the run it shows now that the setup started before could not be started', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      let failStart: ((failure: Error) => void) | undefined;
      vi.spyOn(apiClient, 'startProjectOnboarding').mockReturnValue(
        new Promise((_resolve, reject) => {
          failStart = reject;
        }),
      );
      const { rerender } = render(ProjectOnboardingView, {});
      const field = await screen.findByTestId('project-checkout-path');
      await fireEvent.input(field, { target: { value: '~/git/new-service' } });
      await fireEvent.submit(field.closest('form')!);
      await waitFor(() => expect(failStart).toBeDefined());

      await rerender({ onboardingId: 'ent-cui' });
      const card = await screen.findByTestId('project-onboarding-step');
      failStart?.(new Error('boom'));
      await Promise.resolve();
      await tick();

      expect(within(card).queryByRole('alert')).not.toBeInTheDocument();
      expect(card).not.toHaveTextContent('The setup could not be started');
    });

    it('does not leave Check again busy on the other run, and the late read of the run before does not end its own', async () => {
      const testid = 'project-needs-terminal-check';
      vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
        state: 'project.enrolment',
        step: 3,
        total_steps: 10,
        links: {},
      } as never);
      let answerFirst: ((explorer: ProjectExplorer) => void) | undefined;
      // The reads in their order: the first run, its slow second read, the second run, and the
      // second run's own read, which stays under way.
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(TWO_RUNS)
        .mockReturnValueOnce(
          new Promise((resolve) => {
            answerFirst = resolve;
          }),
        )
        .mockResolvedValueOnce(TWO_RUNS)
        .mockReturnValue(new Promise(() => {}));
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId(testid));
      await waitFor(() => expect(screen.getByTestId(testid)).toHaveAttribute('aria-busy', 'true'));

      await rerender({ onboardingId: 'ent-two' });
      await secondRunOnScreen();
      expect(screen.getByTestId(testid)).not.toHaveAttribute('aria-busy');

      // The act of the second run is pressed, then the read of the first one ends.
      await fireEvent.click(screen.getByTestId(testid));
      await waitFor(() => expect(screen.getByTestId(testid)).toHaveAttribute('aria-busy', 'true'));
      answerFirst?.(TWO_RUNS);
      await actSettled(vi.mocked(apiClient.getProjectExplorer).mock.results[1]?.value);

      expect(screen.getByTestId(testid)).toHaveAttribute('aria-busy', 'true');
    });

    it('does not carry the question of abandoning over to the other run', async () => {
      serveTwoRuns();
      const abandon = vi.spyOn(apiClient, 'abandonOnboarding');
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-step-menu'));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      await screen.findByTestId('confirm-dialog-confirm');

      await rerender({ onboardingId: 'ent-two' });
      await secondRunOnScreen();

      expect(screen.queryByTestId('confirm-dialog-confirm')).not.toBeInTheDocument();
      expect(abandon).not.toHaveBeenCalled();
    });

    it('does not hold the acts of the other project while a step of the one before is under way', async () => {
      const href = '/api/v1/projects/x/onboarding/step';
      vi.spyOn(apiClient, 'getProjectOnboarding').mockImplementation(async (id) => ({
        ...RUN,
        project_id: id,
        checkout_path: `/git/${id}`,
        step: 4,
        state: 'project.operator',
        links: { back: { href } },
      }));
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(new Promise(() => {}));
      const { rerender } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-step-link-back'));
      await waitFor(() =>
        expect(screen.getByTestId('project-step-link-back')).toHaveAttribute('aria-busy', 'true'),
      );

      await rerender({ projectId: 'cui-parent' });
      await waitFor(() =>
        expect(screen.getByTestId('project-onboarding-step')).toHaveTextContent('/git/cui-parent'),
      );

      const act = screen.getByTestId('project-step-link-back');
      expect(act).not.toHaveAttribute('aria-busy');
      expect(act).not.toBeDisabled();
    });
  });

  it('sends no question while a step act is under way, so the older answer never replaces the newer run', async () => {
    const href = '/api/v1/projects/pm-mcp-clients/onboarding/step';
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 4,
      state: 'project.operator',
      links: { back: { href } },
    });
    let answerStep: ((run: ProjectOnboardingState) => void) | undefined;
    const stepSpy = vi.spyOn(apiClient, 'stepProjectOnboarding').mockImplementation((_id, step) =>
      step === 'back'
        ? new Promise<ProjectOnboardingState>((resolve) => {
            answerStep = resolve;
          })
        : // The question is answered at once, with the run as it was before the step.
          Promise.resolve({
            ...RUN,
            step: 4,
            state: 'project.operator',
            links: { back: { href } },
          }),
    );
    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await fireEvent.click(await screen.findByTestId('project-step-link-back'));
    await waitFor(() => expect(answerStep).toBeDefined());

    await fireEvent.click(screen.getByTestId('project-chat-open'));
    const field = screen.getByRole('textbox', { name: 'Your question' });
    await fireEvent.input(field, { target: { value: 'Why?' } });
    await fireEvent.submit(field.closest('form')!);
    await tick();
    // The step answers after the question would have been answered.
    answerStep?.({ ...RUN, step: 3, state: 'project.enrolment', links: { back: { href } } });

    await waitFor(() =>
      expect(screen.getByTestId('project-step-3')).toHaveAttribute('aria-current', 'step'),
    );
    expect(stepSpy).toHaveBeenCalledTimes(1);
    expect(field).toHaveValue('Why?');
    // Once the step has answered, the question can be sent.
    await fireEvent.submit(field.closest('form')!);
    await waitFor(() =>
      expect(stepSpy).toHaveBeenCalledWith('pm-mcp-clients', 'chat', { text: 'Why?' }),
    );
  });

  describe('a leave the setup makes itself asks nothing (components-fields.adoc, Submitting)', () => {
    /** The route the setup stands on. */
    const SETUP = 'project-onboarding';

    /** Reaches the ready card of an enrolled project with a question typed and never sent. */
    async function readyWithAnUnsentQuestion(): Promise<HTMLElement> {
      runtimeStore.update((state) => ({ ...state, currentRoute: SETUP }));
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 10,
        state: 'project.completed',
        links: {},
      });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      await fireEvent.input(screen.getByRole('textbox', { name: 'Your question' }), {
        target: { value: 'Why?' },
      });
      await fireEvent.click(screen.getByTestId('project-chat-close'));
      await fireEvent.click(await screen.findByTestId('project-step-link-enrol'));
      return screen.findByTestId('project-onboarding-complete');
    }

    it.each([
      ['open_running_work', 'project'],
      ['add_plan', 'start'],
      ['add_epic', 'start'],
    ])(
      'leaves the ready card by %s without a question about unsaved changes',
      async (act, route) => {
        const card = await readyWithAnUnsentQuestion();

        await fireEvent.click(within(card).getByTestId(`action-${act}`));

        await waitFor(() => expect(get(runtimeStore).currentRoute).toBe(route));
        expect(screen.queryByTestId('unsaved-changes-dialog')).not.toBeInTheDocument();
      },
    );

    it('holds nothing unsent on the ready card, so the project’s name leads away without that question', async () => {
      const card = await readyWithAnUnsentQuestion();

      // The name is a plain link, which the app's router follows; jsdom has none. The guard the
      // router asks is the one a reload asks, and it holds nothing.
      expect(within(card).getByRole('link', { name: 'pm-mcp-clients is ready' })).toHaveAttribute(
        'href',
        '/projects/pm-mcp-clients',
      );
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      expect(leaving.defaultPrevented).toBe(false);
      expect(screen.queryByTestId('unsaved-changes-dialog')).not.toBeInTheDocument();
    });

    it('leaves the ready card of a run that names no project by Open the projects, after a changed identity was recorded', async () => {
      runtimeStore.update((state) => ({ ...state, currentRoute: SETUP }));
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(BEING_ADDED)
        .mockResolvedValue(EMPTY_EXPLORER);
      vi.spyOn(apiClient, 'actByHref').mockResolvedValue({
        state: 'project.completed',
        step: 10,
        total_steps: 10,
        links: {},
      } as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.input(await screen.findByTestId('project-identity-name'), {
        target: { value: 'CUI Parent' },
      });
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      await fireEvent.click(await screen.findByTestId('project-ready-to-projects'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(screen.queryByTestId('unsaved-changes-dialog')).not.toBeInTheDocument();
    });

    it('leaves by Abandon without that question, with a changed identity on screen', async () => {
      runtimeStore.update((state) => ({ ...state, currentRoute: SETUP }));
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.input(await screen.findByTestId('project-identity-name'), {
        target: { value: 'CUI Parent' },
      });

      await fireEvent.click(screen.getByTestId('project-step-menu'));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(screen.queryByTestId('unsaved-changes-dialog')).not.toBeInTheDocument();
    });

    it('still asks where the person leaves a step with a question typed and not sent', async () => {
      runtimeStore.update((state) => ({ ...state, currentRoute: SETUP }));
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      await fireEvent.input(screen.getByRole('textbox', { name: 'Your question' }), {
        target: { value: 'Why?' },
      });
      await tick();

      navigateTo('projects');

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(get(runtimeStore).currentRoute).toBe(SETUP);
    });
  });

  it('holds the identity’s act back during a question without painting it as the act that runs', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 2,
      state: 'project.identity',
      links: {},
    });
    vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(new Promise(() => {}));
    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await fireEvent.click(await screen.findByTestId('project-chat-open'));
    const field = screen.getByRole('textbox', { name: 'Your question' });
    await fireEvent.input(field, { target: { value: 'Why?' } });

    await fireEvent.submit(field.closest('form')!);

    await waitFor(() =>
      expect(screen.getByTestId('project-chat-send')).toHaveAttribute('aria-busy', 'true'),
    );
    const save = screen.getByTestId('project-identity-save');
    expect(save).not.toHaveAttribute('aria-busy');
    expect(save).toBeDisabled();
  });

  describe('the links of a step (WC-178)', () => {
    /** @param links the link ids the run offers */
    function runWithLinks(...links: string[]): ProjectOnboardingState {
      const href = '/api/v1/projects/pm-mcp-clients/onboarding/step';
      return {
        ...RUN,
        step: 4,
        state: 'project.operator',
        links: Object.fromEntries(links.map((id) => [id, { href }])),
      };
    }

    it('draws no button for set and chat, which are the view’s own acts', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(
        runWithLinks('set', 'chat', 'back'),
      );

      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      expect(await screen.findByTestId('project-step-link-back')).toHaveTextContent('Back');
      expect(screen.queryByTestId('project-step-link-set')).not.toBeInTheDocument();
      expect(screen.queryByTestId('project-step-link-chat')).not.toBeInTheDocument();
    });

    it('names the enrolment from the catalogue, with the project', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      expect(await screen.findByTestId('project-step-link-enrol')).toHaveTextContent(
        'Enrol pm-mcp-clients',
      );
    });

    it('marks the act that runs as busy, and not the act beside it', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(
        runWithLinks('back', 'continue'),
      );
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(new Promise(() => {}));
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      await fireEvent.click(await screen.findByTestId('project-step-link-back'));

      await waitFor(() =>
        expect(screen.getByTestId('project-step-link-back')).toHaveAttribute('aria-busy', 'true'),
      );
      const other = screen.getByTestId('project-step-link-continue');
      expect(other).not.toHaveAttribute('aria-busy');
      expect(other).toBeDisabled();
    });
  });

  it('measures the step line when its own box changes, without a resize of the window (WC-179)', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
    let content = 100;
    vi.spyOn(Element.prototype, 'scrollWidth', 'get').mockImplementation(() => content);
    vi.spyOn(Element.prototype, 'clientWidth', 'get').mockImplementation(() => 200);
    const { container } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await screen.findByTestId('project-onboarding-step');
    const line = container.querySelector('.step-line') as HTMLElement;
    expect(line).toHaveAttribute('tabindex', '-1');

    // The rail folds in, or a font arrives: the line's box changes and the window's does not.
    content = 400;
    expect(reportBox(line, 200, 40)).toBe(1);

    await waitFor(() => expect(line).toHaveAttribute('tabindex', '0'));
  });

  it('keys the lists of the view by what each item is (WC-269)', () => {
    const view = readFileSync(path.resolve(__dirname, 'ProjectOnboardingView.svelte'), 'utf8');
    const unkeyed = [...view.matchAll(/\{#each [^}]*\}/g)]
      .map(([block]) => block)
      // A turn of the chat carries no id: its list only grows at its end and stays unkeyed.
      .filter((block) => !block.includes('run?.chat'))
      .filter((block) => !/\([^()]+\)\}$/.test(block));

    expect(unkeyed).toEqual([]);
  });

  describe('what an act and a read leave on screen (PLAN-UI3-26)', () => {
    /** @returns whether leaving the page now is asked for first */
    function leavingAsks(): boolean {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    }

    /** The identity step of an enrolled project, as the runtime serves it. */
    const IDENTITY_RUN: ProjectOnboardingState = {
      ...RUN,
      step: 2,
      state: 'project.identity',
      id: 'pm-mcp-clients',
      name: 'pm-mcp-clients',
      links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
    };

    it('holds the question still while it is sent, so the answer empties nothing typed meanwhile', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
      let answer: (run: ProjectOnboardingState) => void = () => {};
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(
        new Promise((resolve) => {
          answer = resolve;
        }),
      );
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-chat-open'));
      const field = screen.getByRole('textbox', { name: 'Your question' });
      await fireEvent.input(field, { target: { value: 'Why?' } });

      await fireEvent.click(screen.getByTestId('project-chat-send'));

      await waitFor(() => expect(field).toHaveAttribute('readonly'));
      answer(RUN);
      await waitFor(() => expect(field).not.toHaveAttribute('readonly'));
      expect(field).toHaveValue('');
    });

    it('holds the checkout path still while the setup is started', async () => {
      vi.spyOn(apiClient, 'startProjectOnboarding').mockReturnValue(new Promise(() => {}));
      render(ProjectOnboardingView, {});
      const field = await screen.findByTestId('project-checkout-path');
      await fireEvent.input(field, { target: { value: '~/git/new-service' } });

      await fireEvent.click(screen.getByTestId('project-checkout-start'));

      await waitFor(() => expect(field).toHaveAttribute('readonly'));
    });

    it('takes the other client’s identity on Keep: the person’s own text leaves the field and is not sent with the next act', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding')
        .mockResolvedValueOnce(IDENTITY_RUN)
        .mockResolvedValue({ ...IDENTITY_RUN, name: 'Clients of PM-MCP' });
      const stepSpy = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValueOnce({
          conflict: true,
          current_value: 'Clients of PM-MCP',
          wanted_value: 'My clients',
        })
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      const name = await screen.findByTestId('project-identity-name');
      await fireEvent.input(name, { target: { value: 'My clients' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await screen.findByTestId('project-conflict');

      await fireEvent.click(screen.getByTestId('project-conflict-keep'));

      await waitFor(() =>
        expect(screen.getByTestId('project-identity-name')).toHaveValue('Clients of PM-MCP'),
      );
      expect(leavingAsks()).toBe(false);
      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(stepSpy).toHaveBeenCalledTimes(2));
      expect(stepSpy).toHaveBeenLastCalledWith('pm-mcp-clients', 'set', {
        id: 'pm-mcp-clients',
        name: 'Clients of PM-MCP',
        pilot: false,
      });
    });

    it('says that the project is ready where the completed run names neither project nor checkout', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
        ...EMPTY_EXPLORER,
        all_projects: [{ project_id: 'p1' }],
      } as never);
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        state: 'project.completed',
        step: 10,
        total_steps: 10,
      });

      render(ProjectOnboardingView, { onboardingId: 'p1' });

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(within(card).getByRole('heading', { level: 2 }).textContent?.trim()).toBe(
        'The project is ready',
      );
    });

    it('calls the project by its id on the ready card where its completed run carries no name', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        state: 'project.completed',
        step: 10,
        total_steps: 10,
      });

      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(
        within(card).getByRole('link', { name: 'pm-mcp-clients is ready' }),
      ).toBeInTheDocument();
    });

    /** Opens the question of abandoning the run being added. */
    async function askToAbandon(): Promise<void> {
      await fireEvent.click(await screen.findByTestId('project-step-menu'));
      await fireEvent.click(await screen.findByTestId('action-abandon'));
      await screen.findByTestId('project-abandon-modal');
    }

    it('marks Abandon as running and sends it once, however often it is confirmed', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      const abandon = vi
        .spyOn(apiClient, 'abandonOnboarding')
        .mockReturnValue(new Promise(() => {}));
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await askToAbandon();

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      // The question stays while the act runs, with its act busy and Cancel held.
      const question = screen.getByTestId('project-abandon-modal');
      await waitFor(() =>
        expect(within(question).getByTestId('confirm-dialog-confirm')).toHaveAttribute(
          'aria-busy',
          'true',
        ),
      );
      expect(within(question).getByTestId('confirm-dialog-cancel')).toBeDisabled();
      await fireEvent.click(within(question).getByTestId('confirm-dialog-confirm'));
      expect(abandon).toHaveBeenCalledTimes(1);
    });

    it('moves nobody who left the page while the run was abandoned', async () => {
      runtimeStore.update((state) => ({ ...state, currentRoute: 'project-onboarding' }));
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
      let abandoned: () => void = () => {};
      const abandon = vi.spyOn(apiClient, 'abandonOnboarding').mockReturnValue(
        new Promise<void>((resolve) => {
          abandoned = resolve;
        }),
      );
      const { unmount } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await askToAbandon();
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(abandon).toHaveBeenCalledTimes(1));

      // The person opens another view meanwhile, and only then the runtime answers.
      unmount();
      runtimeStore.update((state) => ({ ...state, currentRoute: 'decisions' }));
      abandoned();
      await actSettled(abandon.mock.results[0]?.value);

      expect(get(runtimeStore).currentRoute).toBe('decisions');
    });

    it('keeps the step an act answered with when a read that started before it answers later', async () => {
      let answerRead: (run: ProjectOnboardingState) => void = () => {};
      const waiting = { ...RUN, build_environment: null };
      vi.spyOn(apiClient, 'getProjectOnboarding')
        .mockResolvedValueOnce(waiting)
        .mockReturnValueOnce(
          new Promise((resolve) => {
            answerRead = resolve;
          }),
        );
      vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 4,
        state: 'project.operator',
        links: {},
      });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-needs-terminal-check'));
      await waitFor(() => expect(apiClient.getProjectOnboarding).toHaveBeenCalledTimes(2));

      await fireEvent.click(screen.getByTestId('project-step-link-enrol'));
      await waitFor(() =>
        expect(screen.getByTestId('project-step-4')).toHaveAttribute('aria-current', 'step'),
      );
      // The slow read answers with the step the run stood at before the act.
      answerRead(waiting);
      await actSettled(vi.mocked(apiClient.getProjectOnboarding).mock.results[1]?.value);

      expect(screen.getByTestId('project-step-4')).toHaveAttribute('aria-current', 'step');
      expect(screen.queryByTestId('project-needs-terminal')).toBeNull();
    });

    it('shows the step an act answered with, not the skeleton of a read again that it retired', async () => {
      let failRead: (error: Error) => void = () => {};
      let answerStep: (run: ProjectOnboardingState) => void = () => {};
      const waiting = { ...RUN, build_environment: null };
      const read = vi
        .spyOn(apiClient, 'getProjectOnboarding')
        .mockResolvedValueOnce(waiting)
        .mockReturnValueOnce(
          new Promise((_resolve, reject) => {
            failRead = reject;
          }),
        )
        // The read of Retry stays under way.
        .mockReturnValue(new Promise(() => {}));
      const step = vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(
        new Promise((resolve) => {
          answerStep = resolve;
        }),
      );
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      // A check reads again and the act of the step is pressed: both are under way.
      await fireEvent.click(await screen.findByTestId('project-needs-terminal-check'));
      await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
      await fireEvent.click(screen.getByTestId('project-step-link-enrol'));
      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
      // The read fails, and its Retry starts a first read again, with the skeleton.
      failRead(new ClientError('network_offline'));
      const failure = await screen.findByTestId('project-onboarding-error');
      await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));
      await waitFor(() => expect(read).toHaveBeenCalledTimes(3));
      expect(screen.getByTestId('skeleton')).toBeInTheDocument();

      answerStep({ ...RUN, step: 4, state: 'project.operator', links: {} });

      // The answer is the run now: nothing is being read for the page any more, and nothing failed.
      await waitFor(() =>
        expect(screen.getByTestId('project-step-4')).toHaveAttribute('aria-current', 'step'),
      );
      await actSettled(step.mock.results[0]?.value);
      expect(screen.queryByTestId('skeleton')).toBeNull();
      expect(screen.queryByTestId('project-onboarding-error')).toBeNull();
    });

    it('shows the step an act answered with in place of the failure of a read that ended before it', async () => {
      let failRead: (error: Error) => void = () => {};
      let answerStep: (run: ProjectOnboardingState) => void = () => {};
      const read = vi
        .spyOn(apiClient, 'getProjectOnboarding')
        .mockResolvedValueOnce({ ...RUN, build_environment: null })
        .mockReturnValueOnce(
          new Promise((_resolve, reject) => {
            failRead = reject;
          }),
        );
      const step = vi.spyOn(apiClient, 'stepProjectOnboarding').mockReturnValue(
        new Promise((resolve) => {
          answerStep = resolve;
        }),
      );
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await fireEvent.click(await screen.findByTestId('project-needs-terminal-check'));
      await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
      await fireEvent.click(screen.getByTestId('project-step-link-enrol'));
      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
      failRead(new ClientError('network_offline'));
      await screen.findByTestId('project-onboarding-error');

      answerStep({ ...RUN, step: 4, state: 'project.operator', links: {} });

      // The run the act answered with is newer than the read that failed.
      await waitFor(() => expect(screen.queryByTestId('project-onboarding-error')).toBeNull());
      expect(screen.getByTestId('project-step-4')).toHaveAttribute('aria-current', 'step');
    });

    it('stops showing a run that is gone when the read before that one failed', async () => {
      vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
        state: 'project.enrolment',
        step: 3,
        total_steps: 10,
        links: {},
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(BEING_ADDED)
        .mockRejectedValueOnce(new Error('offline'))
        // The terminal abandoned the run meanwhile.
        .mockResolvedValue(EMPTY_EXPLORER);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-needs-terminal-check'));
      const failed = await screen.findByTestId('project-onboarding-error');

      await fireEvent.click(within(failed).getByRole('button', { name: 'Try again' }));

      const gone = await screen.findByTestId('project-onboarding-gone');
      expect(gone).toHaveTextContent('~/git/cui-parent no longer exists.');
      expect(screen.queryByTestId('project-onboarding-step')).toBeNull();
    });

    it('says at the address of a run that is gone that it is, and leads to the projects', async () => {
      runtimeStore.update((state) => ({ ...state, currentRoute: 'project-onboarding' }));
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EMPTY_EXPLORER);

      render(ProjectOnboardingView, { onboardingId: 'ent-gone' });

      const gone = await screen.findByTestId('project-onboarding-gone');
      expect(within(gone).getByRole('heading', { level: 2 })).toHaveTextContent(
        'ent-gone no longer exists.',
      );
      // No form offers to start another setup at an address that named a run.
      expect(screen.queryByTestId('project-checkout-step')).toBeNull();
      const open = within(gone).getByTestId('project-gone-to-projects');
      expect(open).toHaveTextContent('Open the projects');
      await fireEvent.click(open);
      expect(get(runtimeStore).currentRoute).toBe('projects');
    });

    it('says it in German', async () => {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      try {
        vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EMPTY_EXPLORER);
        render(ProjectOnboardingView, { onboardingId: 'ent-gone' });

        const gone = await screen.findByTestId('project-onboarding-gone');
        expect(gone).toHaveTextContent('ent-gone existiert nicht mehr.');
        expect(within(gone).getByTestId('project-gone-to-projects')).toHaveTextContent(
          'Öffne die Projekte',
        );
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });

    it('still asks for a checkout where the page names no run', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EMPTY_EXPLORER);

      render(ProjectOnboardingView, {});

      expect(await screen.findByTestId('project-checkout-step')).toBeInTheDocument();
      expect(screen.queryByTestId('project-onboarding-gone')).toBeNull();
    });

    it('lists a step that was skipped without a reason on the ready card, by its name and the word skipped', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 10,
        state: 'project.completed',
        steps: [
          { step: 8, status: 'skipped' },
          { step: 9, status: 'skipped', reason: 'not now' },
        ],
      });

      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      const skipped = await screen.findByTestId('project-ready-skipped');
      const names = within(skipped).getAllByRole('term');
      const reasons = within(skipped).getAllByRole('definition');
      expect(names.map((name) => name.textContent?.trim())).toEqual(['Roles', 'Descriptions']);
      expect(reasons[0]?.textContent?.trim()).toBe('skipped');
      expect(reasons[1]).toHaveTextContent(
        'skipped: not now; a later run of the setup offers it again',
      );
    });
  });

  it('shows the step a pre-enrolment run waits at, from the explorer report', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: '~/git/cui-parent' });

    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());
    expect(screen.getByTestId('project-step-2')).toHaveAttribute('aria-current', 'step');
    expect(screen.getByText('~/git/cui-parent')).toBeInTheDocument();
  });

  it('offers one main act at the identity step, first in its row, and no Continue beside it (WR2-154)', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

    const save = await screen.findByTestId('project-identity-save');
    expect(screen.queryByTestId('project-continue')).toBeNull();
    const acts = screen.getByTestId('project-onboarding-step').querySelector('.state-card__acts');
    expect(acts?.firstElementChild?.contains(save)).toBe(true);
    expect(acts?.querySelectorAll('.btn--primary')).toHaveLength(1);
  });

  it('offers no Continue at a step of a run being added: it would only read the run again', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        { ...BEING_ADDED.being_added[0], current_step: 'Own settings', step_number: 4 },
      ],
    });
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.operator',
      step: 4,
      total_steps: 10,
      links: {},
    } as never);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

    const card = await screen.findByTestId('project-onboarding-step');
    expect(screen.queryByTestId('project-continue')).toBeNull();
    expect(within(card).queryByRole('button', { name: 'Continue' })).toBeNull();
    // The run is still left by its menu.
    expect(within(card).getByTestId('project-step-menu')).toBeInTheDocument();
  });

  it('stacks the acts on a phone with the main act first, never the act that discards the run (WR2-154)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProjectOnboardingView.svelte'));
    const phone = blockOf(sheet, '@media (max-width: 640px)');

    // The row is not turned round: turned round, the menu with _Abandon…_ would stand first.
    expect(phone).not.toMatch(/\.state-card__acts\s*[,{][^}]*column-reverse/);
    expect(ruleOf(phone, '.state-card__acts')).toContain('flex-direction: column;');
  });

  it('offers Abandon… in the menu of the step, not as a visible button (WR2-150)', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: '~/git/cui-parent' });

    const menu = await screen.findByTestId('project-step-menu');
    expect(screen.queryByTestId('project-abandon')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Abandon' })).toBeNull();
    await fireEvent.click(menu);
    expect(await screen.findByTestId('action-abandon')).toHaveTextContent('Abandon…');
  });

  it('abandons a pre-enrolment run only after the operator confirms', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
    const abandonSpy = vi.spyOn(apiClient, 'abandonOnboarding').mockResolvedValue();

    render(ProjectOnboardingView, { onboardingId: '~/git/cui-parent' });

    await fireEvent.click(await screen.findByTestId('project-step-menu'));
    await fireEvent.click(await screen.findByTestId('action-abandon'));

    const question = screen.getByTestId('project-abandon-modal');
    expect(question).toBeInTheDocument();
    // The question is left with the one shared word, and its act is the only filled one.
    expect(within(question).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Cancel');
    expect(within(question).getByTestId('confirm-dialog-confirm')).toHaveTextContent('Abandon');
    expect(abandonSpy).not.toHaveBeenCalled();

    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(abandonSpy).toHaveBeenCalledWith('/api/v1/entries/ent-cui/abandon');
  });

  describe('the end of a setup (WR2-030)', () => {
    /** The answer of the act that completes the run, as the mock serves it. */
    const COMPLETED = {
      state: 'project.completed',
      step: 10,
      total_steps: 10,
      summary: 'ent-cui is ready',
      links: {},
    };

    /** Records the identity of the run being added; the explorer lists it no longer afterwards. */
    async function recordTheIdentity(answer: Record<string, unknown>): Promise<void> {
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(BEING_ADDED)
        .mockResolvedValue(EMPTY_EXPLORER);
      vi.spyOn(apiClient, 'actByHref').mockResolvedValue(answer as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await fireEvent.click(await screen.findByTestId('project-identity-save'));
    }

    it('says the identity that was sent is ready, not what was typed while the act was under way', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer')
        .mockResolvedValueOnce(BEING_ADDED)
        .mockResolvedValue(EMPTY_EXPLORER);
      let answerAct: ((answer: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'actByHref').mockReturnValue(
        new Promise((resolve) => {
          answerAct = resolve;
        }) as never,
      );
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      const name = await screen.findByTestId('project-identity-name');
      await fireEvent.input(name, { target: { value: 'CUI Parent' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(answerAct).toBeDefined());

      // The fields are held still while the act runs; an input that reaches them all the same
      // does not rename what was sent.
      expect(name).toHaveAttribute('readonly');
      expect(screen.getByTestId('project-identity-id')).toHaveAttribute('readonly');
      await fireEvent.input(name, { target: { value: 'Something else' } });
      answerAct?.(COMPLETED);

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(card).toHaveTextContent('CUI Parent is ready');
      expect(card).not.toHaveTextContent('Something else');
    });

    it('ends with the card that says the project is ready, not with the form that starts a setup', async () => {
      await recordTheIdentity(COMPLETED);

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(card).toHaveTextContent('cui-parent is ready');
      expect(screen.queryByTestId('project-checkout-step')).toBeNull();
      expect(screen.queryByTestId('project-checkout-start')).toBeNull();
      // The entry's id is the runtime's: the card does not print the sentence that carries it.
      expect(card).not.toHaveTextContent('ent-cui');
    });

    it('says so in German', async () => {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      try {
        await recordTheIdentity(COMPLETED);

        const card = await screen.findByTestId('project-onboarding-complete');
        expect(card).toHaveTextContent('cui-parent ist bereit');
        expect(within(card).getByTestId('project-ready-to-projects')).toHaveTextContent(
          'Öffne die Projekte',
        );
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });

    it('draws the same card for a completed run it reads: the German title and no served sentence', async () => {
      messagesStore.set(loadMessages('de'));
      currentLocale.set('de');
      try {
        vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
          ...RUN,
          step: 10,
          state: 'project.completed',
          summary: 'pm-mcp-clients is ready',
        });

        render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

        const card = await screen.findByTestId('project-onboarding-complete');
        expect(card).toHaveTextContent('pm-mcp-clients ist bereit');
        // The runtime's own sentence is not printed: the client writes the words.
        expect(card).not.toHaveTextContent('is ready');
        expect(card.querySelector('.state-card__summary')).toBeNull();
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });

    it('marks every step done and names no step the run would wait at', async () => {
      await recordTheIdentity(COMPLETED);

      await screen.findByTestId('project-onboarding-complete');
      for (const step of [1, 2, 10]) {
        const item = screen.getByTestId(`project-step-${step}`);
        expect(item).toHaveClass('step-line__item--done');
        expect(item).not.toHaveAttribute('aria-current');
      }
      expect(screen.queryByText(/step 10 of 10/)).toBeNull();
    });

    it('draws every act a ready project shows in its bar, so none of the table is left without its handler', async () => {
      await recordTheIdentity({ ...COMPLETED, project_id: 'cui-parent' });
      const card = await screen.findByTestId('project-onboarding-complete');

      const visible = actsFor('project', 'ready').filter(
        (act) => act.role === 'primary' || act.role === 'secondary',
      );

      expect(visible.length).toBeGreaterThan(0);
      for (const act of visible) {
        // An act the table gains is drawn only once the card can run it: this names it.
        expect(within(card).queryByTestId(`action-${act.id}`), act.id).not.toBeNull();
      }
    });

    it('offers the three actions of the project, as its row does, with one main act', async () => {
      await recordTheIdentity({ ...COMPLETED, project_id: 'cui-parent' });

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(within(card).queryByTestId('project-ready-open')).toBeNull();
      const running = within(card).getByTestId('action-open_running_work');
      expect(running).toHaveTextContent('Open running work');
      expect(running).toHaveClass('btn--primary');
      expect(within(card).getByTestId('action-add_plan')).toHaveTextContent('Add a plan');
      expect(within(card).getByTestId('action-add_epic')).toHaveTextContent('Add an epic');
      expect(within(card).getAllByRole('button')).toHaveLength(3);
      expect(card.querySelectorAll('.btn--primary')).toHaveLength(1);
    });

    it.each([
      ['action-add_plan', 'plan'],
      ['action-add_epic', 'epic'],
    ])('starts work in the project from %s', async (testid, kind) => {
      await recordTheIdentity({ ...COMPLETED, project_id: 'cui-parent' });

      await fireEvent.click(await screen.findByTestId(testid));

      expect(get(runtimeStore).currentRoute).toBe('start');
      expect(get(runtimeStore).startKind).toBe(kind);
      expect(get(runtimeStore).startProjectId).toBe('cui-parent');
    });

    it('opens the running work of the project, and its name leads to the project', async () => {
      await recordTheIdentity({ ...COMPLETED, project_id: 'cui-parent' });

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(within(card).getByRole('link', { name: 'cui-parent is ready' })).toHaveAttribute(
        'href',
        '/projects/cui-parent',
      );

      await fireEvent.click(within(card).getByTestId('action-open_running_work'));

      expect(get(runtimeStore).currentRoute).toBe('project');
      expect(get(runtimeStore).selectedProjectId).toBe('cui-parent');
    });

    it('leads to the projects where the answer names no project', async () => {
      await recordTheIdentity(COMPLETED);

      const card = await screen.findByTestId('project-onboarding-complete');
      const open = within(card).getByTestId('project-ready-to-projects');
      expect(open).toHaveTextContent('Open the projects');
      expect(within(card).queryByTestId('action-add_plan')).toBeNull();
      expect(within(card).queryByRole('link')).toBeNull();

      await fireEvent.click(open);

      expect(get(runtimeStore).currentRoute).toBe('projects');
    });

    it('offers the three actions on the ready card of an enrolled project', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 10,
        state: 'project.completed',
        links: {},
      });

      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      const card = await screen.findByTestId('project-onboarding-complete');
      expect(within(card).getByTestId('action-add_epic')).toBeInTheDocument();
      await fireEvent.click(within(card).getByTestId('action-add_plan'));

      expect(get(runtimeStore).currentRoute).toBe('start');
      expect(get(runtimeStore).startProjectId).toBe('pm-mcp-clients');
    });
  });

  it('shows the build environment at the enrolment, not at the end of the identity step (WR2-155)', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

    await screen.findByTestId('project-identity-step');
    expect(screen.queryByTestId('project-build-environment')).toBeNull();
    expect(screen.getByTestId('project-onboarding-step')).not.toHaveTextContent(
      'No build environment captured yet',
    );
  });

  it('gives the command of a step that needs the terminal a Copy (WR2-155)', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      build_environment: null,
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    const pattern = await screen.findByTestId('project-needs-terminal');
    expect(
      within(pattern).getByRole('button', { name: 'Copy pm-operator project add' }),
    ).toBeInTheDocument();
  });

  it('calls the setup by one word in English (WR2-344)', () => {
    const english = loadMessages('en');

    for (const key of ['project.adding.path_hint', 'project.adding.start_failed']) {
      expect(english[key], key).not.toMatch(/onboarding/i);
    }
    expect(english['project.adding.abandon_failed']).toBe('The setup could not be abandoned');
    expect(english['project.adding.path_hint']).toBe(
      'Enter the checkout path on this machine to begin the setup.',
    );
  });

  it('calls the enrolment of a project "eintragen" in German, never "registrieren"', () => {
    // The pack of the projects and their setup; the terminal's own packs are not read here.
    const german = loadPropertiesFile(
      path.resolve(
        __dirname,
        '../../../../pm-api/src/main/resources/messages/projects.de.properties',
      ),
    );

    for (const [key, text] of Object.entries(german)) {
      expect(text, key).not.toMatch(/registrier/i);
    }
    expect(german['project.step.enrolment']).toBe('Eintragung');
    expect(german['project.enrolment.action']).toBe('Trage {project} ein');
  });

  it('has the sentence for a package manager that is not supported, in both languages', () => {
    const key = 'project.architecture.other_package_manager';

    expect(loadMessages('en')[key]).toBe(
      '{package} uses {manager}, which is not supported: no commands are proposed for it.',
    );
    expect(loadMessages('de')[key]).toBe(
      '{package} verwendet {manager}, das nicht unterstützt wird: dafür werden keine Befehle vorgeschlagen.',
    );
  });

  it('replays the identity body when the save hits a conflict', async () => {
    const stepSpy = vi
      .spyOn(apiClient, 'stepProjectOnboarding')
      .mockResolvedValueOnce({
        ...RUN,
        step: 2,
        state: 'project.identity',
        conflict: true,
        current_value: 'cui-parent',
        wanted_value: 'cui-parent-checkout',
      })
      .mockResolvedValueOnce({ ...RUN, step: 3, state: 'project.enrolment' });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      project_id: null,
      step: 2,
      state: 'project.identity',
      summary: 'Identity',
      checkout_path: '~/git/cui-parent',
      links: { set: { href: '/api/v1/entries/ent-cui/step' } },
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await fireEvent.input(await screen.findByTestId('project-identity-id'), {
      target: { value: 'cui-parent-checkout' },
    });
    await fireEvent.click(screen.getByTestId('project-identity-save'));
    const conflict = await screen.findByTestId('project-conflict');
    await fireEvent.click(within(conflict).getByTestId('project-conflict-apply'));

    await waitFor(() =>
      expect(stepSpy).toHaveBeenLastCalledWith('pm-mcp-clients', 'set', {
        id: 'cui-parent-checkout',
        name: 'cui-parent',
        pilot: false,
      }),
    );
  });

  it('starts a new run at the checkout path and shows the step it reaches', async () => {
    const explorerSpy = vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        {
          ...BEING_ADDED.being_added[0]!,
          checkout_path: '~/git/new-service',
        },
      ],
    });
    const startSpy = vi.spyOn(apiClient, 'startProjectOnboarding').mockResolvedValue({ ok: true });

    render(ProjectOnboardingView, {});

    await waitFor(() => expect(screen.getByTestId('project-checkout-step')).toBeInTheDocument());
    await fireEvent.input(screen.getByTestId('project-checkout-path'), {
      target: { value: '~/git/new-service' },
    });
    await fireEvent.click(screen.getByTestId('project-checkout-start'));

    expect(startSpy).toHaveBeenCalledWith('~/git/new-service');
    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());
    expect(explorerSpy).toHaveBeenCalledTimes(1);
    expect(screen.getByText('~/git/new-service')).toBeInTheDocument();
  });

  it('presses the act of the path step with Enter: the step is a form (WR2-380)', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [{ ...BEING_ADDED.being_added[0]!, checkout_path: '~/git/new-service' }],
    });
    const startSpy = vi.spyOn(apiClient, 'startProjectOnboarding').mockResolvedValue({ ok: true });

    render(ProjectOnboardingView, {});

    const field = await screen.findByTestId('project-checkout-path');
    const form = field.closest('form');
    // Enter in the one field of a form presses its submit act, as the pairing code's field does.
    expect(form).not.toBeNull();
    expect(screen.getByTestId('project-checkout-start')).toHaveAttribute('type', 'submit');

    // Without a path the act is not ready, and Enter starts nothing.
    await fireEvent.submit(form!);
    expect(startSpy).not.toHaveBeenCalled();

    await fireEvent.input(field, { target: { value: '~/git/new-service' } });
    await fireEvent.submit(form!);

    expect(startSpy).toHaveBeenCalledTimes(1);
    expect(startSpy).toHaveBeenCalledWith('~/git/new-service');
  });

  it('announces a reload that fails after the run was shown (review)', async () => {
    const load = vi.spyOn(apiClient, 'getProjectOnboarding');
    load.mockResolvedValueOnce({
      ...RUN,
      step: 4,
      state: 'project.operator',
      links: { apply: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
    });
    load.mockRejectedValueOnce(new ClientError('network_offline'));
    vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
      ...RUN,
      conflict: true,
      current_value: 'landing.main',
      wanted_value: 'landing.files',
    });

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-step-link-apply')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-step-link-apply'));
    await waitFor(() => expect(screen.getByTestId('project-conflict')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-conflict-keep'));

    // The page had shown a run, so the failure of the reload is an arrival and is announced.
    const error = await screen.findByTestId('project-onboarding-error');
    expect(error.querySelector('[data-testid="error-state"]')).toHaveAttribute('role', 'alert');
  });

  it("shows the sentence of the act failure's code instead of the code", async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 4,
      state: 'project.operator',
      links: { apply: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
    });
    vi.spyOn(apiClient, 'stepProjectOnboarding').mockRejectedValue(new ClientError('timeout'));

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-step-link-apply')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('project-step-link-apply'));

    expect(
      await screen.findByText(
        'Try again; if it keeps taking this long, check that the runtime is running.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('timeout')).not.toBeInTheDocument();
  });

  it('reports a run it could not read and offers to load it again', async () => {
    const read = vi
      .spyOn(apiClient, 'getProjectOnboarding')
      .mockRejectedValue(new Error('HTTP 404'));

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-onboarding-error')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(read.mock.calls.length).toBeGreaterThanOrEqual(2));
  });

  it('does not render an in-page back button (D3)', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);

    render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
    await waitFor(() => expect(screen.getByTestId('project-onboarding-view')).toBeInTheDocument());
    expect(screen.queryByTestId('project-back')).not.toBeInTheDocument();
  });

  it('proposes the identity the entry publishes over the checkout name', async () => {
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.identity',
      step: 2,
      total_steps: 10,
      id: 'remote-project',
      name: 'Owner / Remote',
      pilot: false,
      links: { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } },
    } as never);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

    expect(await screen.findByTestId('project-identity-id')).toHaveValue('remote-project');
    expect(screen.getByTestId('project-identity-name')).toHaveValue('Owner / Remote');
  });

  it('does not look up the entry with the checkout when the row names no entry id', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        {
          checkout_path: '~/git/no-entry',
          current_step: 'Identity',
          step_number: 2,
          total_steps: 10,
        },
      ],
    });
    const getEntrySpy = vi.spyOn(apiClient, 'getEntry');

    render(ProjectOnboardingView, { onboardingId: '~/git/no-entry' });

    await waitFor(() => expect(screen.getByTestId('project-identity-step')).toBeInTheDocument());
    expect(getEntrySpy).not.toHaveBeenCalled();
  });

  it('records identity of a being-added run through the entry’s own set href with the exact body', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);
    const byHrefSpy = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
    const actEntrySpy = vi.spyOn(apiClient, 'actEntry');

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

    const saveBtn = await screen.findByTestId('project-identity-save');
    expect(saveBtn).not.toBeDisabled();

    await fireEvent.click(saveBtn);

    // The link the entry published is followed; no path is rebuilt in the client.
    expect(byHrefSpy).toHaveBeenCalledWith('/api/v1/entries/ent-cui/links/set', {
      id: 'cui-parent',
      name: 'cui-parent',
      pilot: false,
    });
    expect(actEntrySpy).not.toHaveBeenCalled();
  });

  it('shows the needs-terminal card at step 3 only, and clears after read carrying environment', async () => {
    // At step 2, without build_environment, card should NOT show
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        {
          checkout_path: '~/git/cui-parent',
          current_step: 'Identity',
          step_number: 2,
          total_steps: 10,
          continue_link: '/api/v1/entries/ent-cui/continue',
          abandon_link: '/api/v1/entries/ent-cui/abandon',
        },
      ],
    });

    const { unmount } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
    await waitFor(() => expect(screen.getByTestId('project-onboarding-step')).toBeInTheDocument());
    expect(screen.queryByTestId('project-needs-terminal')).not.toBeInTheDocument();
    unmount();

    // At step 3, the entry says so, and without build_environment the card DOES show
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      being_added: [
        {
          checkout_path: '~/git/cui-parent',
          current_step: 'Enrolment',
          step_number: 3,
          total_steps: 10,
          continue_link: '/api/v1/entries/ent-cui/continue',
          abandon_link: '/api/v1/entries/ent-cui/abandon',
        },
      ],
    });
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.enrolment',
      step: 3,
      total_steps: 10,
      pilot: false,
      links: { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } },
    } as never);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
    expect(await screen.findByTestId('project-needs-terminal')).toBeInTheDocument();

    // Mock the entry carrying the captured environment on the next read
    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.enrolment',
      step: 3,
      total_steps: 10,
      pilot: false,
      build_environment: {
        captured_at: '2026-10-18T08:00:00Z',
        source: 'terminal',
        variables: {},
      },
      links: { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } },
    } as never);

    await fireEvent.click(screen.getByRole('button', { name: 'Check again' }));

    await waitFor(() => {
      expect(screen.queryByTestId('project-needs-terminal')).not.toBeInTheDocument();
    });
  });

  it('shows the pilot checkbox when the runtime publishes the pilot fact, and hides it otherwise', async () => {
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
      ...RUN,
      step: 2,
      state: 'project.identity',
      summary: 'Identity',
      checkout_path: '~/git/cui-parent',
    });

    const { unmount } = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

    await waitFor(() => {
      expect(screen.getByTestId('project-identity-id')).toBeInTheDocument();
    });
    // A run whose representation carries no `pilot` fact offers no checkbox.
    expect(screen.queryByTestId('project-identity-pilot')).not.toBeInTheDocument();
    unmount();

    vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
      state: 'project.identity',
      step: 2,
      total_steps: 10,
      id: 'cui-parent',
      name: 'cui-parent',
      pilot: true,
      links: { set: { href: '/api/v1/entries/ent-cui/links/set', method: 'POST' } },
    } as never);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(BEING_ADDED);

    render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
    await waitFor(() => {
      expect(screen.getByTestId('project-identity-pilot')).toBeInTheDocument();
    });
  });

  it('keeps a run started from the checkout form selected through save identity and Check again', async () => {
    const step2Entry = {
      checkout_path: '~/git/new-service',
      current_step: 'Identity',
      step_number: 2,
      total_steps: 10,
      continue_link: '/api/v1/entries/ent-new/continue',
      abandon_link: '/api/v1/entries/ent-new/abandon',
    };
    const step3Entry = {
      checkout_path: '~/git/new-service',
      current_step: 'Enrolment',
      step_number: 3,
      total_steps: 10,
      continue_link: '/api/v1/entries/ent-new/continue',
      abandon_link: '/api/v1/entries/ent-new/abandon',
    };
    const explorerSpy = vi
      .spyOn(apiClient, 'getProjectExplorer')
      .mockResolvedValueOnce({ ...EMPTY_EXPLORER, being_added: [step2Entry] })
      .mockResolvedValue({ ...EMPTY_EXPLORER, being_added: [step3Entry] });
    vi.spyOn(apiClient, 'getEntry')
      .mockResolvedValueOnce({
        state: 'project.identity',
        step: 2,
        total_steps: 10,
        pilot: false,
        links: { set: { href: '/api/v1/entries/ent-new/links/set', method: 'POST' } },
      } as never)
      .mockResolvedValue({
        state: 'project.enrolment',
        step: 3,
        total_steps: 10,
        pilot: false,
        links: { set: { href: '/api/v1/entries/ent-new/links/set', method: 'POST' } },
      } as never);
    const actSpy = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);

    render(ProjectOnboardingView, {});

    await fireEvent.input(await screen.findByTestId('project-checkout-path'), {
      target: { value: '~/git/new-service' },
    });
    await fireEvent.click(screen.getByTestId('project-checkout-start'));
    await fireEvent.click(await screen.findByTestId('project-identity-save'));

    await waitFor(() => expect(actSpy).toHaveBeenCalledTimes(1));
    await waitFor(() => expect(explorerSpy).toHaveBeenCalledTimes(2));
    // Now at step 3 with the needs-terminal card; Check again retains the run.
    await screen.findByTestId('project-needs-terminal');

    await fireEvent.click(screen.getByTestId('project-needs-terminal-check'));
    await waitFor(() => expect(explorerSpy).toHaveBeenCalledTimes(3));
    expect(screen.queryByTestId('project-checkout-step')).not.toBeInTheDocument();
    expect(screen.getByTestId('project-needs-terminal')).toBeInTheDocument();

    // Check again is the read of this step: no second act beside it does the same.
    expect(screen.queryByTestId('project-continue')).toBeNull();
  });

  it('offers the step acts of an enrolled project opened at the address of its run', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      all_projects: [{ project_id: 'pm-mcp-clients' } as never],
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue(RUN);
    const stepSpy = vi
      .spyOn(apiClient, 'stepProjectOnboarding')
      .mockResolvedValue({ ...RUN, step: 4, state: 'project.operator' });

    // The run's address names the run, not the project: no `projectId` reaches the view.
    render(ProjectOnboardingView, { onboardingId: 'pm-mcp-clients' });

    await fireEvent.click(await screen.findByTestId('project-step-link-enrol'));

    await waitFor(() => expect(stepSpy).toHaveBeenCalledWith('pm-mcp-clients', 'enrol', {}));
    expect(screen.getByTestId('project-chat-open')).not.toBeDisabled();
  });

  it('shows the error with its retry when the read of an enrolled run fails', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      ...EMPTY_EXPLORER,
      all_projects: [{ project_id: 'pm-mcp-clients' } as never],
    });
    vi.spyOn(apiClient, 'getProjectOnboarding').mockRejectedValue(new Error('HTTP 500'));

    render(ProjectOnboardingView, { onboardingId: 'pm-mcp-clients' });

    await waitFor(() => expect(screen.getByTestId('project-onboarding-error')).toBeInTheDocument());
    expect(screen.queryByTestId('project-checkout-step')).not.toBeInTheDocument();
  });

  describe('the identity mark of step 2', () => {
    const EXPLORER_WITH_MARKS: ProjectExplorer = {
      ...BEING_ADDED,
      all_projects: [
        {
          project_id: 'pm-mcp-core',
          is_released: false,
          mark: { letters: 'CR', colour: 'ocean' },
        },
      ],
    } as never;

    /** @returns the Letters field of the step */
    function lettersField(): HTMLInputElement {
      return within(screen.getByTestId('project-identity-mark')).getByRole('textbox', {
        name: 'Letters',
      }) as HTMLInputElement;
    }

    it('shows the proposal for the id of a project being added and sends it with the identity', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'CP', colour: 'lagoon' });
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });

      await waitFor(() => expect(lettersField()).toHaveValue('CP'));
      expect(proposal).toHaveBeenCalledWith('cui-parent', undefined);
      expect(screen.getByRole('radio', { name: 'Lagoon (proposed)' })).toBeChecked();
      // The marks it stands beside come from the explorer the run was found in.
      const others = screen.getByTestId('project-identity-mark-others');
      expect(within(others).getByRole('img', { name: 'CR' })).toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('project-identity-save'));

      expect(byHref).toHaveBeenCalledWith('/api/v1/entries/ent-cui/links/set', {
        id: 'cui-parent',
        name: 'cui-parent',
        pilot: false,
        mark: { letters: 'CP', colour: 'lagoon' },
      });
    });

    /** @returns whether leaving the page now is asked for first */
    function leavingAsks(): boolean {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    }

    it('asks before a changed mark is lost, not for the proposal alone, and no longer once it is recorded', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      // The proposal the page wrote into the fields is no change of the person.
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));
      expect(leavingAsks()).toBe(false);

      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await waitFor(() => expect(leavingAsks()).toBe(true));

      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(byHref).toHaveBeenCalledTimes(1));
      await waitFor(() => expect(leavingAsks()).toBe(false));
    });

    /** Shows the identity step of a run being added with its mark proposed. */
    async function markProposed(): Promise<void> {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));
    }

    it('counts a glyph picked for the mark as a change, as a colour', async () => {
      await markProposed();

      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));
      await fireEvent.click(screen.getByRole('radio', { name: 'Kite' }));

      await waitFor(() => expect(leavingAsks()).toBe(true));
    });

    it('still asks about a changed mark after its save failed', async () => {
      const byHref = vi.spyOn(apiClient, 'actByHref').mockRejectedValue(new Error('boom'));
      await markProposed();
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));

      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(byHref).toHaveBeenCalledTimes(1));
      await waitFor(() =>
        expect(screen.getByTestId('project-identity-save')).not.toHaveAttribute('aria-busy'),
      );

      expect(leavingAsks()).toBe(true);
    });

    /** Shows the identity step of an enrolled project that holds a mark. */
    async function enrolledAtIdentity(): Promise<void> {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        links: {},
      });
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        epics: [],
        mark: { letters: 'CL', colour: 'indigo' },
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await waitFor(() => expect(lettersField()).toHaveValue('CL'));
    }

    it('still asks about a changed mark after the step refused its pair', async () => {
      const step = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        error: 'identity_mark_in_use',
        holder: 'pm-mcp-core',
        pair: 'CR',
        free_pairs: ['CI'],
      } as never);
      await enrolledAtIdentity();
      await fireEvent.input(lettersField(), { target: { value: 'cr' } });

      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
      await screen.findByRole('alert');

      expect(leavingAsks()).toBe(true);
    });

    it('no longer asks about the mark once the step of an enrolled project recorded it, also where the run stays at the step', async () => {
      const step = vi.spyOn(apiClient, 'stepProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        links: {},
      });
      await enrolledAtIdentity();
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await waitFor(() => expect(leavingAsks()).toBe(true));

      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));

      await waitFor(() => expect(leavingAsks()).toBe(false));
    });

    it('gives up the person’s own mark on Keep of a conflict: it is neither shown nor sent with the next act', async () => {
      const step = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValueOnce({
          conflict: true,
          current_value: 'Clients of PM-MCP',
          wanted_value: 'pm-mcp-clients',
        })
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      await enrolledAtIdentity();
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await screen.findByTestId('project-conflict');
      // The refused act carried the person's own mark: only then is there one to give up.
      expect(step).toHaveBeenLastCalledWith(
        'pm-mcp-clients',
        'set',
        expect.objectContaining({ mark: { letters: 'CL', colour: 'plum' } }),
      );

      await fireEvent.click(screen.getByTestId('project-conflict-keep'));

      await waitFor(() => expect(screen.getByRole('radio', { name: 'Indigo' })).toBeChecked());
      expect(screen.getByRole('radio', { name: 'Plum' })).not.toBeChecked();
      expect(leavingAsks()).toBe(false);
      await fireEvent.click(screen.getByTestId('project-identity-save'));
      await waitFor(() => expect(step).toHaveBeenCalledTimes(2));
      expect(step.mock.calls[1]?.[2]).not.toHaveProperty('mark');
    });

    it('does not carry a changed mark over to another run the page is given', async () => {
      vi.spyOn(apiClient, 'getEntry').mockResolvedValue({
        state: 'project.identity',
        step: 2,
        total_steps: 10,
        pilot: false,
        links: {},
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
        ...EXPLORER_WITH_MARKS,
        being_added: [
          BEING_ADDED.being_added[0]!,
          {
            checkout_path: '~/git/second',
            current_step: 'Identity',
            step_number: 2,
            total_steps: 10,
            continue_link: '/api/v1/entries/ent-two/continue',
            abandon_link: '/api/v1/entries/ent-two/abandon',
          },
        ],
      } as never);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      const { rerender } = render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await waitFor(() => expect(leavingAsks()).toBe(true));

      await rerender({ onboardingId: 'ent-two' });
      await waitFor(() =>
        expect(screen.getByTestId('project-onboarding-step')).toHaveTextContent('~/git/second'),
      );

      expect(leavingAsks()).toBe(false);
    });

    it('asks before changed letters of the mark are lost', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));

      await fireEvent.input(lettersField(), { target: { value: 'c2' } });

      await waitFor(() => expect(leavingAsks()).toBe(true));
    });

    it('sends the letters, the glyph and the colour the operator chose', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));

      await fireEvent.input(lettersField(), { target: { value: 'c2' } });
      await fireEvent.click(screen.getByRole('radio', { name: 'Glyph' }));
      await fireEvent.click(screen.getByRole('radio', { name: 'Kite' }));
      await fireEvent.click(screen.getByRole('radio', { name: 'Plum' }));
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      expect(byHref).toHaveBeenCalledWith('/api/v1/entries/ent-cui/links/set', {
        id: 'cui-parent',
        name: 'cui-parent',
        pilot: false,
        mark: { letters: 'C2', colour: 'plum', glyph: 'kite' },
      });
    });

    it('keeps the step and names the holder and the free pairs when the pair is in use', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      const byHref = vi
        .spyOn(apiClient, 'actByHref')
        .mockRejectedValueOnce(
          Object.assign(new Error('identity_mark_in_use'), {
            status: 409,
            body: {
              error: 'identity_mark_in_use',
              holder: 'pm-mcp-core',
              pair: 'CR',
              free_pairs: ['CA', 'CN'],
            },
          }),
        )
        .mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));

      await fireEvent.input(lettersField(), { target: { value: 'cr' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'pm-mcp-core uses CR. Free pairs: CA, CN.',
      );
      // The refusal is the field's: the screen draws no error of its own and stays on the step.
      expect(screen.queryByTestId('project-onboarding-error')).toBeNull();
      expect(screen.getByTestId('project-identity-step')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('button', { name: 'Take CA' }));
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      await waitFor(() => expect(byHref).toHaveBeenCalledTimes(2));
      expect(byHref).toHaveBeenLastCalledWith('/api/v1/entries/ent-cui/links/set', {
        id: 'cui-parent',
        name: 'cui-parent',
        pilot: false,
        mark: { letters: 'CA', colour: 'lagoon' },
      });
    });

    it('sends nothing while the letters are no pair, and names them in the field', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CP',
        colour: 'lagoon',
      });
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      await waitFor(() => expect(lettersField()).toHaveValue('CP'));

      await fireEvent.input(lettersField(), { target: { value: 'c' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Enter a letter, then a letter or a digit.',
      );
      expect(byHref).not.toHaveBeenCalled();
    });

    it('leaves the mark a project holds out of the step while its fields were not changed', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        epics: [],
        mark: { letters: 'CL', colour: 'indigo', glyph: 'anchor' },
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const step = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await waitFor(() => expect(lettersField()).toHaveValue('CL'));

      await fireEvent.click(screen.getByTestId('project-identity-save'));

      // The mark may have been changed elsewhere since the step opened: it is not written back.
      await waitFor(() =>
        expect(step).toHaveBeenCalledWith('pm-mcp-clients', 'set', {
          id: 'pm-mcp-clients',
          name: 'pm-mcp-clients',
          pilot: false,
        }),
      );
    });

    it('lets a late answer of an earlier read replace neither the newer mark nor what was typed over it', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      const detailWith = (letters: string) =>
        ({
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          epics: [],
          mark: { letters, colour: 'indigo' },
        }) as never;
      const answers: ((detail: never) => void)[] = [];
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockImplementation(
        () =>
          new Promise((resolve) => {
            answers.push(resolve as (detail: never) => void);
          }),
      );
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      // The page leaves the project and comes back, so the mark is read again.
      const view = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await waitFor(() => expect(detail).toHaveBeenCalledWith('pm-mcp-clients'));
      const early = [...answers];
      await view.rerender({ projectId: 'pm-mcp-core' });
      await waitFor(() => expect(detail).toHaveBeenCalledWith('pm-mcp-core'));
      detail.mockClear();
      await view.rerender({ projectId: 'pm-mcp-clients' });
      await waitFor(() => expect(detail).toHaveBeenCalledWith('pm-mcp-clients'));
      answers.at(-1)?.(detailWith('NE'));
      await waitFor(() => expect(lettersField()).toHaveValue('NE'));
      await fireEvent.input(lettersField(), { target: { value: 'my' } });

      for (const answer of early) answer(detailWith('OL'));
      await new Promise<void>((resolve) => queueMicrotask(resolve));
      await tick();

      expect(lettersField()).toHaveValue('MY');
    });

    it('sends no identity to another project the view was given while its save waited for the proposal', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        epics: [],
        mark: { letters: 'CL', colour: 'indigo' },
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      let answer: (proposal: { letters: string; colour: string }) => void = () => {};
      const proposal = vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = resolve;
          }),
      );
      const step = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      const view = render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      await waitFor(() => expect(lettersField()).toHaveValue('CL'));
      await waitFor(() => expect(proposal).toHaveBeenCalled());
      await fireEvent.input(lettersField(), { target: { value: 'c2' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      await view.rerender({ projectId: 'pm-mcp-core' });
      answer({ letters: 'CL', colour: 'lagoon' });
      await waitFor(() => expect(screen.getByTestId('project-identity-save')).toBeEnabled());

      // The identity on screen was read for pm-mcp-clients: pm-mcp-core is sent none of it.
      expect(step).not.toHaveBeenCalled();
    });

    it('opens an enrolled project on the mark it holds and shows a refused pair of its step, not as the run', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        epics: [],
        mark: { letters: 'CL', colour: 'indigo', glyph: 'anchor' },
      } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      const step = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValueOnce({
          error: 'identity_mark_in_use',
          holder: 'pm-mcp-core',
          pair: 'CR',
          free_pairs: ['CI'],
        } as never)
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      await waitFor(() => expect(lettersField()).toHaveValue('CL'));
      expect(screen.getByRole('radio', { name: 'Indigo' })).toBeChecked();
      expect(screen.getByRole('radio', { name: 'Anchor' })).toBeChecked();

      await fireEvent.input(lettersField(), { target: { value: 'cr' } });
      await fireEvent.click(screen.getByTestId('project-identity-save'));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'pm-mcp-core uses CR. Free pairs: CI.',
      );
      expect(step).toHaveBeenCalledWith('pm-mcp-clients', 'set', {
        id: 'pm-mcp-clients',
        name: 'pm-mcp-clients',
        pilot: false,
        mark: { letters: 'CR', colour: 'indigo', glyph: 'anchor' },
      });
      // The refusal is no state of the run: the step is still the one on screen.
      expect(screen.getByTestId('project-identity-step')).toBeInTheDocument();
    });

    it('waits for a proposal on its way before it sends the identity, and sends the mark it brings', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      let answer: (proposal: { letters: string; colour: string }) => void = () => {};
      const proposal = vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = resolve;
          }),
      );
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      const save = await screen.findByTestId('project-identity-save');
      await waitFor(() => expect(proposal).toHaveBeenCalledTimes(1));

      await fireEvent.click(save);
      // The press came before the proposal: nothing is sent without the mark the step will show.
      expect(byHref).not.toHaveBeenCalled();

      answer({ letters: 'CP', colour: 'lagoon' });

      await waitFor(() =>
        expect(byHref).toHaveBeenCalledWith('/api/v1/entries/ent-cui/links/set', {
          id: 'cui-parent',
          name: 'cui-parent',
          pilot: false,
          mark: { letters: 'CP', colour: 'lagoon' },
        }),
      );
    });

    it('sends the identity once when its save is pressed twice before the proposal answers', async () => {
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      let answer: (proposal: { letters: string; colour: string }) => void = () => {};
      const proposal = vi.spyOn(apiClient, 'getIdentityMarkProposal').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = resolve;
          }),
      );
      const byHref = vi.spyOn(apiClient, 'actByHref').mockResolvedValue({} as never);
      render(ProjectOnboardingView, { onboardingId: 'ent-cui' });
      const save = await screen.findByTestId('project-identity-save');
      await waitFor(() => expect(proposal).toHaveBeenCalledTimes(1));

      await fireEvent.click(save);
      // The press is taken: the control says so while it waits for the proposal.
      await waitFor(() => expect(save).toHaveAttribute('aria-busy', 'true'));
      await fireEvent.click(save);
      answer({ letters: 'CP', colour: 'lagoon' });

      await waitFor(() => expect(byHref).toHaveBeenCalled());
      await waitFor(() => expect(save).not.toHaveAttribute('aria-busy'));
      expect(byHref).toHaveBeenCalledTimes(1);
    });

    it('draws no mark field and sends no mark for an enrolled project whose record cannot be read', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      const detail = vi
        .spyOn(apiClient, 'getProjectDetail')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          epics: [],
          mark: { letters: 'CL', colour: 'indigo' },
        } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      const proposal = vi
        .spyOn(apiClient, 'getIdentityMarkProposal')
        .mockResolvedValue({ letters: 'CL', colour: 'lagoon' });
      const step = vi
        .spyOn(apiClient, 'stepProjectOnboarding')
        .mockResolvedValue({ ...RUN, step: 3, state: 'project.enrolment' });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });
      const save = await screen.findByTestId('project-identity-save');
      await waitFor(() => expect(detail).toHaveBeenCalled());

      await fireEvent.click(save);

      await waitFor(() => expect(step).toHaveBeenCalledTimes(1));
      // The mark the project may hold is not known: the proposal must not replace it.
      expect(step).toHaveBeenCalledWith('pm-mcp-clients', 'set', {
        id: 'pm-mcp-clients',
        name: 'pm-mcp-clients',
        pilot: false,
      });
      expect(proposal).not.toHaveBeenCalled();
      expect(screen.queryByTestId('project-identity-mark')).toBeNull();
    });

    it('says that the mark of an enrolled project could not be read, and draws it once it is read again', async () => {
      vi.spyOn(apiClient, 'getProjectOnboarding').mockResolvedValue({
        ...RUN,
        step: 2,
        state: 'project.identity',
        summary: 'Identity',
        links: { set: { href: '/api/v1/projects/pm-mcp-clients/onboarding/step' } },
      });
      const detail = vi
        .spyOn(apiClient, 'getProjectDetail')
        .mockRejectedValueOnce(new Error('offline'))
        .mockResolvedValue({
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          epics: [],
          mark: { letters: 'CL', colour: 'indigo' },
        } as never);
      vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(EXPLORER_WITH_MARKS);
      vi.spyOn(apiClient, 'getIdentityMarkProposal').mockResolvedValue({
        letters: 'CL',
        colour: 'lagoon',
      });
      render(ProjectOnboardingView, { projectId: 'pm-mcp-clients' });

      const unread = await screen.findByTestId('project-identity-mark-unread');
      expect(within(unread).getByRole('status')).toHaveTextContent(
        'The mark of the project could not be read.',
      );
      expect(screen.queryByTestId('project-identity-mark')).toBeNull();

      await fireEvent.click(within(unread).getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(lettersField()).toHaveValue('CL'));
      expect(detail).toHaveBeenCalledTimes(2);
      expect(screen.getByRole('radio', { name: 'Indigo' })).toBeChecked();
      expect(screen.queryByTestId('project-identity-mark-unread')).toBeNull();
    });
  });
});
