import path from 'node:path';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { cleanup, render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import OverviewView from './OverviewView.svelte';
import { tick } from 'svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { workflowIconUrl } from '../icons/workflowIcons';
import { runtimeStore } from '../stores/runtime';
import { ClientError } from '../api/errors';
import { makeRuntimeState } from '../test/runtimeState';
import { get } from 'svelte/store';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  apiClient,
  type ProjectOverviewResponse,
  type ProjectDetailResponse,
  type EndedWorkPage,
} from '../api/client';
import { IDENTITY_MARK_EVENTS } from '../stores/refreshEvents';
import { reportBox } from '../test/resizeObserver';

describe('OverviewView component', () => {
  const mockProjects: ProjectOverviewResponse = {
    projects: [
      {
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        active_plans_count: 3,
        active_epics_count: 1,
        needs_operator_count: 2,
        needs_operator_summary: 'decision',
        setup_needs_operator: false,
        last_activity_at: '2026-10-16T15:36:00Z',
      },
      {
        project_id: 'pm-mcp-core',
        display_name: 'pm-mcp-core',
        active_plans_count: 2,
        active_epics_count: 0,
        needs_operator_count: 0,
        needs_operator_summary: null,
        setup_needs_operator: false,
        last_activity_at: '2026-10-16T15:29:00Z',
      },
      {
        project_id: 'plan-marshall',
        display_name: 'plan-marshall',
        active_plans_count: 0,
        active_epics_count: 1,
        needs_operator_count: 1,
        needs_operator_summary: 'setup',
        setup_needs_operator: true,
        last_activity_at: '2026-10-16T14:38:00Z',
      },
    ],
  };

  const mockDetailClients: ProjectDetailResponse = {
    project_id: 'pm-mcp-clients',
    display_name: 'pm-mcp-clients',
    plans: [
      {
        plan_id: 'pln-console-history',
        title: 'Console history of answers',
        current_phase: 'refine',
        phase_state: 'waiting',
        needs_operator_kind: 'decision',
        needs_operator_count: 1,
        phase_entered_at: '2026-10-16T15:26:00Z',
        tasks_done: 0,
        tasks_total: 0,
      },
      {
        plan_id: 'pln-overview-resource',
        title: 'Overview resource of the runtime',
        current_phase: 'execute',
        phase_state: 'running',
        tasks_done: 7,
        tasks_total: 12,
        epic_id: 'epc-client-work',
        epic_title: 'client work',
        pull_request_number: 214,
        pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
      },
      {
        plan_id: 'pln-message-catalogue',
        title: 'Message catalogue',
        current_phase: 'outline',
        phase_state: 'pausing',
        epic_id: 'epc-client-work',
        epic_title: 'client work',
        off_track_signal: 'repeating',
      },
    ],
    epics: [
      {
        epic_id: 'epc-client-work',
        title: 'client work',
        running_plans_count: 2,
        staged_plans_count: 3,
        plans_done: 0,
        plans_total: 5,
        plans: [
          {
            plan_id: 'pln-overview-resource',
            title: 'Overview resource of the runtime',
            current_phase: 'execute',
            phase_state: 'running',
          },
          {
            plan_id: 'pln-message-catalogue',
            title: 'Message catalogue',
            current_phase: 'outline',
            phase_state: 'pausing',
          },
        ],
      },
    ],
    alongside_landings: [
      {
        unit: 'remediation.ci-failure',
        state: 'failed',
        kind: 'unit',
        hold_kind: 'landing_failed',
      },
      {
        count: 2,
        state: 'running',
        kind: 'removal',
      },
    ],
  };

  const mockDetailCore: ProjectDetailResponse = {
    project_id: 'pm-mcp-core',
    display_name: 'pm-mcp-core',
    plans: [
      {
        plan_id: 'pln-session-log',
        title: 'Session log and generations',
        current_phase: 'execute',
        phase_state: 'running',
        pull_request_number: 198,
        pull_request_url: 'https://github.com/plan-marshall/pm-mcp-core/pull/198',
      },
    ],
    epics: [],
    alongside_landings: [],
  };

  const mockEndedPage: EndedWorkPage = {
    project_id: 'pm-mcp-clients',
    page: 1,
    total_pages: 2,
    has_newer: false,
    has_older: true,
    items: [
      {
        id: 'pln-relay-drops',
        kind: 'plan',
        title: 'Relay drops events on reconnect',
        outcome: 'merged',
        ended_at: '2026-10-14T10:00:00Z',
        pull_request_number: 211,
        pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/211',
      },
      {
        id: 'pln-fix-loss',
        kind: 'plan',
        title: "Fix the relay's event loss",
        outcome: 'cancelled',
        reason: 'the approach is replaced by plan relay-v2',
        ended_at: '2026-10-14T09:00:00Z',
      },
      {
        id: 'epc-bootstrap',
        kind: 'epic',
        title: 'client bootstrap',
        terminal_reason: 'completed',
        ended_at: '2026-10-02T10:00:00Z',
      },
    ],
  };

  beforeEach(() => {
    localStorage.clear();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'local-machine',
        currentRoute: 'overview',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue(mockProjects);
    vi.spyOn(apiClient, 'getProjectDetail').mockImplementation(async (id: string) => {
      if (id === 'pm-mcp-core') return mockDetailCore;
      return mockDetailClients;
    });
    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue(mockEndedPage);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  it('renders sidebar with enrolled projects, attention counters, and active work counts', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getAllByText('pm-mcp-clients').length).toBeGreaterThanOrEqual(1);
      expect(screen.getByText('pm-mcp-core')).toBeInTheDocument();
      expect(screen.getByText('plan-marshall')).toBeInTheDocument();
    });

    // Check attention markers
    expect(screen.getByText('! 2 · decision')).toBeInTheDocument();
    expect(screen.getByText('setup needs you')).toBeInTheDocument();
  });

  it('gives every running row one link to its object and a subject-named row menu, with no acts panel', async () => {
    render(OverviewView);

    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const firstRow = screen.getAllByTestId('plan-card')[0];
    expect(
      within(firstRow).getByRole('link', { name: /Console history of answers/ }),
    ).toHaveAttribute('href', '/plans/pln-console-history');
    expect(
      within(firstRow).getByRole('button', { name: /Console history of answers/ }),
    ).toBeInTheDocument();
    expect(screen.queryByTestId('overview-control')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Actions' })).toBeNull();

    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
    const epicCard = await screen.findByTestId('epic-card');
    expect(within(epicCard).getByRole('link', { name: /client work/ })).toHaveAttribute(
      'href',
      '/epics/epc-client-work',
    );
    expect(within(epicCard).getByRole('button', { name: /client work/ })).toBeInTheDocument();

    const nested = within(epicCard).getAllByTestId('plan-card');
    expect(
      within(nested[0]).getByRole('link', { name: /Overview resource of the runtime/ }),
    ).toHaveAttribute('href', '/plans/pln-overview-resource');
  });

  it('runs the act a row menu entry names', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'pln-console-history',
      subject_kind: 'plan',
      state: 'running',
      pausing_point: 'task',
      actions: [
        { action: 'pause', available: true },
        { action: 'chat', available: true },
        { action: 'settings', available: true },
        { action: 'cancel', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);

    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const row = screen.getAllByTestId('plan-card')[0];
    await fireEvent.click(
      within(row).getByRole('button', { name: /Console history of answers/ }),
    );
    await fireEvent.click(await screen.findByRole('menuitem', { name: 'Pause' }));

    expect(await screen.findByTestId('control-dialog-pause')).toBeInTheDocument();
  });

  it('opens the page of the plan with its chat from the row menu', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'pln-console-history',
      subject_kind: 'plan',
      state: 'running',
      pausing_point: 'task',
      actions: [
        { action: 'pause', available: true },
        { action: 'chat', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);
    const request = vi.spyOn(apiClient, 'request');

    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));
    const row = screen.getAllByTestId('plan-card')[0];
    await fireEvent.click(
      within(row).getByRole('button', { name: /Console history of answers/ }),
    );
    await fireEvent.click(await screen.findByRole('menuitem', { name: 'Chat' }));

    // The list has no side column for a chat: the act opens the plan's page, which has one.
    await waitFor(() => expect(window.location.pathname).toBe('/plans/pln-console-history'));
    expect(window.location.search).toContain('chat=open');
    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(get(runtimeStore).selectedPlanId).toBe('pln-console-history');
    expect(get(runtimeStore).chatOpen).toBe(true);

    // No chat is read or drawn in the list.
    expect(screen.queryByTestId('chat')).toBeNull();
    expect(request.mock.calls.filter(([, path]) => String(path).endsWith('/chat'))).toEqual([]);
  });

  it('opens the page of the epic with its chat from the row menu, in the lens of the list', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'epc-client-work',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: true,
      actions: [{ action: 'chat', available: true }],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);
    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    await fireEvent.click(await screen.findByTestId('action-chat'));

    await waitFor(() => expect(window.location.pathname).toBe('/epics/epc-client-work'));
    expect(window.location.search).toContain('chat=open');
    expect(get(runtimeStore).chatOpen).toBe(true);
    // The page is opened as the row opens it: the lens stays the list's, grouped by epic.
    expect(get(runtimeStore).lensGroup).toBe('epic');
    expect(window.location.search).toContain('group=epic');
  });

  it('keeps the dialog of a row act while the window narrows to the list alone', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'pln-console-history',
      subject_kind: 'plan',
      state: 'running',
      pausing_point: 'task',
      actions: [
        { action: 'pause', available: true },
        { action: 'chat', available: true },
        { action: 'settings', available: true },
        { action: 'cancel', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);

    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const row = screen.getAllByTestId('plan-card')[0];
    await fireEvent.click(
      within(row).getByRole('button', { name: /Console history of answers/ }),
    );
    await fireEvent.click(await screen.findByRole('menuitem', { name: 'Pause' }));

    expect(await screen.findByTestId('control-dialog-pause')).toBeInTheDocument();

    // The project was filled by the app: in one column the list stands alone and the project's
    // column leaves the page. The dialog the operator is in must not leave with it.
    reportBox(screen.getByTestId('triage-page'), 600, 800);
    await waitFor(() => expect(screen.queryByTestId('triage-detail')).toBeNull());

    expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument();
  });

  it('never renders the project list as tabs, and names the selected link current', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    expect(screen.queryByRole('tab')).toBeNull();
    expect(screen.queryByRole('tablist')).toBeNull();
    expect(screen.getByRole('link', { name: /pm-mcp-clients/ })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('opens an epic row menu with resolved labels, not message templates', async () => {
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    const menu = await screen.findByRole('menu');
    const labels = within(menu)
      .getAllByRole('menuitem')
      .map((item) => item.textContent ?? '');
    expect(labels.length).toBeGreaterThan(0);
    for (const label of labels) expect(label).not.toContain('{');
  });

  it('offers an epic row the acts it used to drop, with the catalogue’s neutral words', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'epc-client-work',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: true,
      actions: [
        { action: 'next', available: true },
        { action: 'auto', available: true },
        { action: 'common_files', available: true },
      ],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    const menu = await screen.findByRole('menu');
    expect(within(menu).getByTestId('action-next')).toHaveTextContent('Next plan');
    // A row carries no mode of its own: the label names the act, and the mode follows the action
    // read the menu made when it opened (automatic is on, so the act would turn it off).
    await waitFor(() =>
      expect(within(menu).getByTestId('action-auto')).toHaveTextContent('Turn automatic off'),
    );
    expect(within(menu).getByTestId('action-common_files')).toHaveTextContent(
      'Change the common files allowed',
    );
  });

  it('names the dropped epic acts in German too', async () => {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'epc-client-work',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: false,
      actions: [
        { action: 'next', available: true },
        { action: 'auto', available: true },
        { action: 'common_files', available: true },
      ],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    const menu = await screen.findByRole('menu');
    expect(within(menu).getByTestId('action-next')).toHaveTextContent('Nächster Plan');
    await waitFor(() =>
      expect(within(menu).getByTestId('action-auto')).toHaveTextContent('Schalte Automatik ein'),
    );
    expect(within(menu).getByTestId('action-common_files')).toHaveTextContent(
      'Ändere die erlaubten gemeinsamen Dateien',
    );
  });

  it('shows a row menu act the server refuses as disabled, with the reason it states', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'epc-client-work',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: true,
      actions: [
        { action: 'next', available: false, reason: 'the epic lists no row' },
        { action: 'auto', available: true },
        { action: 'common_files', available: true },
      ],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    const next = await screen.findByTestId('action-next');
    await waitFor(() => expect(next).toHaveAttribute('aria-disabled', 'true'));
    expect(next).toHaveTextContent('the epic lists no row');
    expect(within(await screen.findByRole('menu')).getByTestId('action-auto')).not.toHaveAttribute(
      'aria-disabled',
    );
  });

  it('keeps a row menu when the server’s offer lists nothing the runner can run', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'epc-client-work',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: true,
      actions: [],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));

    // The table's entries stand in: a row whose offer yields no runnable act keeps its menu, which
    // is the only place the offer is read again.
    expect(await screen.findByTestId('action-chat')).toBeInTheDocument();
  });

  it('carries the plan’s queued chat revision on its overview row', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [
        {
          ...mockDetailClients.plans[0],
          queued_revision: {
            chat_id: 'chat-1',
            turn_id: 'turn-1',
            subject: { kind: 'plan', id: 'pln-console-history' },
            chat_open: true,
            applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-4' } },
          },
        },
      ],
    });

    render(OverviewView);

    const row = await screen.findByTestId('plan-row-revision');
    expect(row).toHaveTextContent('Revision from the chat queued · applies after TASK-4');
  });

  it('carries a revision that waits for the plan to start again', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [
        {
          ...mockDetailClients.plans[0],
          queued_revision: {
            chat_id: 'chat-1',
            turn_id: 'turn-1',
            subject: { kind: 'plan', id: 'pln-console-history' },
            chat_open: false,
            applies: { key: 'chat.applies.on_start' },
          },
        },
      ],
    });

    render(OverviewView);

    const row = await screen.findByTestId('plan-row-revision');
    expect(row).toHaveTextContent(
      'Revision from the chat queued · applies when pln-console-history starts again',
    );
  });

  it('removes the row line when the queued revision leaves the queue', async () => {
    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    detail.mockResolvedValueOnce({
      ...mockDetailClients,
      plans: [
        {
          ...mockDetailClients.plans[0],
          queued_revision: {
            chat_id: 'chat-1',
            turn_id: 'turn-1',
            subject: { kind: 'plan', id: 'pln-console-history' },
            chat_open: false,
            applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-4' } },
          },
        },
      ],
    });
    detail.mockResolvedValue(mockDetailClients);
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(OverviewView);
    await screen.findByTestId('plan-row-revision');

    onEvent?.('needs_operator.changed', {});

    await waitFor(() => expect(screen.queryByTestId('plan-row-revision')).toBeNull());
  });

  it('draws the error pattern in the sidebar when the projects cannot be read', async () => {
    const projects = vi
      .spyOn(apiClient, 'getProjects')
      .mockRejectedValue(new ClientError('network_offline'));

    render(OverviewView);

    const error = await screen.findByTestId('overview-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await waitFor(() => expect(projects).toHaveBeenCalledTimes(2));
  });

  it('draws the error pattern when the project detail cannot be read', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new ClientError('timeout'));

    render(OverviewView);

    const error = await screen.findByTestId('overview-detail-error');
    expect(error).toHaveTextContent('The request took too long');
  });

  it('puts the id of the project into the command a failed detail read offers to copy (WR2-031)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new Error('enrolment_tampered'));

    render(OverviewView);

    const error = await screen.findByTestId('overview-detail-error');
    expect(error).toHaveTextContent('pm-operator accept-edit enrolment pm-mcp-clients.');
  });

  it('puts the id of the project into the command a failed ended-work read offers to copy (WR2-031)', async () => {
    vi.spyOn(apiClient, 'getEndedWork').mockRejectedValue(new Error('enrolment_tampered'));
    render(OverviewView);
    await fireEvent.click(await screen.findByText('Ended work'));

    const error = await screen.findByTestId('overview-ended-error');
    expect(error).toHaveTextContent('pm-operator accept-edit enrolment pm-mcp-clients.');
  });

  it('renders plans by default with progress, attention badges, and off-track warning', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Console history of answers')).toBeInTheDocument();
      expect(screen.getByText('Overview resource of the runtime')).toBeInTheDocument();
      expect(screen.getByText('Message catalogue')).toBeInTheDocument();
    });

    // Attention kind
    expect(screen.getByText('! decision')).toBeInTheDocument();

    // Progress
    expect(screen.getByText('7 of 12 tasks')).toBeInTheDocument();

    // Off-track mark: apart from what needs the operator, with its signal visible.
    const offTrack = screen.getByTestId('off-track-badge');
    expect(offTrack).toHaveTextContent('off track: repeating');

    // PR link
    const prLink = screen.getByRole('link', { name: /PR #214/ });
    expect(prLink).toHaveAttribute(
      'href',
      'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
    );

    // Alongside section
    expect(screen.getByTestId('alongside-section')).toBeInTheDocument();
    expect(screen.getByText('! landing failed')).toBeInTheDocument();
  });

  it.each([
    [
      'a counted reason',
      { needs_operator_kind: 'decision', needs_operator_count: 2 },
      '! 2 · decision',
    ],
    [
      'a reason by its word',
      { needs_operator_kind: 'waits_for_you', needs_operator_count: 1 },
      '! waits for you',
    ],
    ['no reason', { needs_operator_kind: null, needs_operator_count: 1 }, '! another reason'],
  ])('names %s of a plan and of an epic from the catalogue', async (_case, needs, expected) => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [{ ...mockDetailClients.plans[0], ...needs }],
      epics: [{ ...mockDetailClients.epics[0], ...needs }],
    });
    render(OverviewView);

    const planBadge = await screen.findByTestId('needs-badge-pln-console-history');
    expect(planBadge.textContent?.trim()).toBe(expected);
    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
    const epicBadge = await screen.findByTestId('needs-badge-epic-epc-client-work');
    expect(epicBadge.textContent?.trim()).toBe(expected);
  });

  it('toggles view between by-plan and by-epic', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Overview resource of the runtime')).toBeInTheDocument();
    });

    const byEpicBtn = screen.getByRole('radio', { name: 'by epic' });
    await fireEvent.click(byEpicBtn);

    await waitFor(() => {
      expect(screen.getByTestId('epic-card')).toBeInTheDocument();
      expect(screen.getByText(/1 running/)).toBeInTheDocument();
      expect(screen.getByText('without epic')).toBeInTheDocument();
    });

    // Toggling back
    const byPlanBtn = screen.getByRole('radio', { name: 'by plan' });
    await fireEvent.click(byPlanBtn);

    await waitFor(() => {
      expect(screen.getAllByTestId('plan-card')).toHaveLength(3);
    });
  });

  it('renders by-plan and by-epic from one plan list and derives the epic head count from its rows', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      epics: [
        {
          epic_id: 'epc-client-work',
          title: 'client work',
          running_plans_count: 5,
          staged_plans_count: 3,
          plans_done: 0,
          plans_total: 5,
          plans: [
            {
              plan_id: 'pln-overview-resource',
              title: 'Overview resource of the runtime',
              current_phase: 'execute',
              phase_state: 'running',
            },
          ],
        },
      ],
    });

    const { container } = render(OverviewView);

    await waitFor(() => {
      expect(screen.getAllByTestId('plan-card')).toHaveLength(3);
    });

    const byPlanTitles = Array.from(
      container.querySelectorAll('[data-testid="plan-card"] .row-link__title'),
    ).map((el) => el.textContent?.trim() ?? '');
    expect(byPlanTitles).toEqual([
      'Console history of answers',
      'Overview resource of the runtime',
      'Message catalogue',
    ]);

    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));

    await waitFor(() => {
      expect(screen.getByTestId('epic-card')).toBeInTheDocument();
    });

    const byEpicTitles = Array.from(
      container.querySelectorAll('[data-testid="plan-card"] .row-link__title'),
    ).map((el) => el.textContent?.trim() ?? '');
    expect(new Set(byEpicTitles)).toEqual(new Set(byPlanTitles));
    expect(byEpicTitles).toHaveLength(byPlanTitles.length);

    const epicCard = screen.getByTestId('epic-card');
    const epicRows = epicCard.querySelectorAll('[data-testid="plan-card"]');
    expect(epicRows).toHaveLength(2);
    expect(epicCard.querySelector('[data-testid^="epic-counts-"]')?.textContent?.trim()).toBe(
      '1 running · 3 staged',
    );
  });

  it('counts a paused plan as paused, not running, in the epic head (Open Defect 32)', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [
        {
          plan_id: 'pln-running',
          title: 'Running plan',
          current_phase: 'execute',
          phase_state: 'running',
          epic_id: 'epc-client-work',
          epic_title: 'client work',
        },
        {
          plan_id: 'pln-paused',
          title: 'Paused plan',
          current_phase: 'execute',
          phase_state: 'paused',
          epic_id: 'epc-client-work',
          epic_title: 'client work',
        },
      ],
      epics: [
        {
          epic_id: 'epc-client-work',
          title: 'client work',
          running_plans_count: 1,
          staged_plans_count: 3,
          plans_done: 0,
          plans_total: 5,
          plans: [],
        },
      ],
    });

    render(OverviewView);

    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(2));
    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));

    const epicCard = await screen.findByTestId('epic-card');
    const counts = () =>
      epicCard.querySelector('[data-testid^="epic-counts-"]')?.textContent?.trim() ?? '';
    // The epic draws both rows, but only the running one is running: the head is derived from the
    // drawn rows with the paused ones left out (`runningPlanCount`, the one rule all three epic
    // rows share), so the paused row does not count.
    expect(epicCard.querySelectorAll('[data-testid="plan-card"]')).toHaveLength(2);
    expect(counts()).toBe('1 running · 3 staged');

    // The count is still derived from the filtered rows: hiding the running plan leaves none.
    await typeFilter('Paused plan');
    await waitFor(() => expect(counts()).toBe('0 running · 3 staged'));
  });

  it('puts a phase icon in every phase badge', async () => {
    const { container } = render(OverviewView);

    await waitFor(() => expect(screen.getAllByTestId('plan-card').length).toBeGreaterThan(0));

    const badgeIcons = ['init', 'refine', 'outline', 'plan', 'execute', 'finalize'].map((phase) =>
      workflowIconUrl(`phase.${phase}`),
    );
    const badges = container.querySelectorAll('.phase-label');
    expect(badges.length).toBeGreaterThan(0);
    for (const badge of badges) {
      const style = badge.querySelector('.workflow-icon')?.getAttribute('style') ?? '';
      expect(
        badgeIcons.some((url) => style.includes(url)),
        badge.textContent ?? '',
      ).toBe(true);
    }
  });

  it('switches selected project when clicking on sidebar project item', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Console history of answers')).toBeInTheDocument();
    });

    const coreProjectBtn = screen.getByRole('link', { name: /pm-mcp-core/ });
    await fireEvent.click(coreProjectBtn);

    await waitFor(() => {
      expect(screen.getByText('Session log and generations')).toBeInTheDocument();
      expect(screen.queryByText('Console history of answers')).not.toBeInTheDocument();
    });
  });

  describe('the identity marks of the projects and the epics', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const CR = { letters: 'CR', colour: 'ocean', glyph: 'anchor' };
    const CW = { letters: 'CW', colour: 'tone:1' };
    const markedProjects: ProjectOverviewResponse = {
      projects: mockProjects.projects.map((project) =>
        project.project_id === 'pm-mcp-clients'
          ? { ...project, mark: CL }
          : project.project_id === 'pm-mcp-core'
            ? { ...project, mark: CR }
            : project,
      ),
    };
    const markedDetail: ProjectDetailResponse = {
      ...mockDetailClients,
      mark: CL,
      epics: mockDetailClients.epics.map((epic) => ({ ...epic, mark: CW })),
    };

    /** @param id a project @returns its row in the list of projects */
    function projectRow(id: string): HTMLElement {
      return screen.getByTestId(`project-row-${id}`);
    }

    it('draws the mark of now on a pinned project, which the list no longer serves', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(markedDetail);
      render(OverviewView);
      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );

      // The project leaves the list, and its mark was changed in another browser meanwhile.
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
        projects: markedProjects.projects.filter((p) => p.project_id !== 'pm-mcp-clients'),
      });
      detail.mockResolvedValue({ ...markedDetail, mark: { letters: 'C2', colour: 'rust' } });
      onEvent?.('project.mark_changed');

      const pinned = await screen.findByTestId('pinned-project');
      await waitFor(() =>
        expect(pinned.querySelector('.identity-mark')).toHaveAttribute('title', 'C2'),
      );
    });

    it('keeps the list of the refresh asked for last when an older one answers after it', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      const withMark = (letters: string): ProjectOverviewResponse => ({
        projects: markedProjects.projects.map((project) =>
          project.project_id === 'pm-mcp-clients'
            ? { ...project, mark: { letters, colour: 'indigo' } }
            : project,
        ),
      });
      const list = vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(mockDetailClients);
      render(OverviewView);
      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );
      const answers: Array<(response: ProjectOverviewResponse) => void> = [];
      list.mockImplementation(
        () =>
          new Promise((resolve) => {
            answers.push(resolve);
          }),
      );

      onEvent?.('project.mark_changed');
      onEvent?.('project.mark_changed');
      await waitFor(() => expect(answers).toHaveLength(2));
      // The second refresh answers first, with the mark of now; the first one after it.
      answers[1]?.(withMark('C2'));
      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'C2',
        ),
      );
      answers[0]?.(withMark('C1'));
      await tick();
      await tick();

      expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
        'title',
        'C2',
      );
    });

    it('reads the list again after the first read when a mark changed while it ran, and opens on a project', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      let first: (response: ProjectOverviewResponse) => void = () => {};
      const list = vi
        .spyOn(apiClient, 'getProjects')
        .mockImplementationOnce(
          () =>
            new Promise((resolve) => {
              first = resolve;
            }),
        )
        .mockResolvedValue(markedProjects);
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(markedDetail);
      render(OverviewView);
      await waitFor(() => expect(list).toHaveBeenCalledTimes(1));

      // The first read was sent before the mark changed, and answers with the list as it was.
      onEvent?.('project.mark_changed');
      expect(list).toHaveBeenCalledTimes(1);
      first({ projects: mockProjects.projects });

      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );
      expect(list).toHaveBeenCalledTimes(2);
      // The first read chose the project the view opens on.
      expect(detail).toHaveBeenCalledWith('pm-mcp-clients');
    });

    it('reads the list as a first read again when a mark changed while the first read failed', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      let fail: (reason: Error) => void = () => {};
      const list = vi
        .spyOn(apiClient, 'getProjects')
        .mockImplementationOnce(
          () =>
            new Promise((_resolve, reject) => {
              fail = reject;
            }),
        )
        .mockResolvedValue(markedProjects);
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(markedDetail);
      render(OverviewView);
      await waitFor(() => expect(list).toHaveBeenCalledTimes(1));

      onEvent?.('project.mark_changed');
      fail(new Error('offline'));

      // The read that is owed is the first read: it takes its error away and opens on a project.
      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );
      expect(screen.queryByRole('button', { name: 'Try again' })).toBeNull();
      expect(detail).toHaveBeenCalledWith('pm-mcp-clients');
    });

    it('leaves the mark of a pinned project as the list had it when the read of its detail fails', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      // The detail on screen is older than the list: it still carries the mark of before.
      const detail = vi
        .spyOn(apiClient, 'getProjectDetail')
        .mockResolvedValue({ ...markedDetail, mark: { letters: 'C0', colour: 'rust' } });
      render(OverviewView);
      await waitFor(() =>
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
          'title',
          'CL',
        ),
      );
      await waitFor(() => expect(detail).toHaveBeenCalled());

      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
        projects: markedProjects.projects.filter((p) => p.project_id !== 'pm-mcp-clients'),
      });
      const reads = detail.mock.calls.length;
      detail.mockRejectedValue(new Error('offline'));
      onEvent?.('project.mark_changed');

      const pinned = await screen.findByTestId('pinned-project');
      await waitFor(() => expect(detail.mock.calls.length).toBeGreaterThan(reads));
      await detail.mock.results.at(-1)?.value.catch(() => undefined);
      await tick();
      expect(pinned.querySelector('.identity-mark')).toHaveAttribute('title', 'CL');
    });

    it('draws each project’s mark in place of the kind icon in its row, and the icon without a mark', async () => {
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      render(OverviewView);
      await screen.findByText('Overview resource of the runtime');

      const clients = projectRow('pm-mcp-clients').querySelector('.identity-mark') as HTMLElement;
      expect(clients).toHaveAttribute('title', 'CL');
      // The row's link names the project, so the letters are not read before the name.
      expect(clients).toHaveAttribute('aria-hidden', 'true');
      expect(projectRow('pm-mcp-clients').querySelector('.kind-mark')).toBeNull();
      // A chosen glyph replaces the letters in the tile; the letters stay the mark's name.
      const core = projectRow('pm-mcp-core').querySelector('.identity-mark') as HTMLElement;
      expect(core).toHaveAttribute('title', 'CR');
      expect(core.querySelector('.identity-mark__glyph')).not.toBeNull();
      expect(core.querySelector('.identity-mark__letters')).toBeNull();
      // The third project carries no mark: the kind icon as before, and no tile.
      const unmarked = projectRow('plan-marshall');
      expect(unmarked.querySelector('.identity-mark')).toBeNull();
      expect(unmarked.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'project');
    });

    it('puts the selected project’s mark first in the head, hidden beside the name', async () => {
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      render(OverviewView);

      const heading = await screen.findByRole('heading', { level: 1, name: 'pm-mcp-clients' });
      const mark = heading.querySelector('.identity-mark') as HTMLElement;
      expect(mark).toHaveAttribute('title', 'CL');
      expect(mark).toHaveAttribute('aria-hidden', 'true');
      expect(heading.firstElementChild?.contains(mark)).toBe(true);
    });

    it('draws no mark and no icon in the head of a project whose record carries none', async () => {
      render(OverviewView);

      const heading = await screen.findByRole('heading', { level: 1, name: 'pm-mcp-clients' });
      expect(heading.querySelector('.identity-mark, .kind-mark')).toBeNull();
    });

    it('draws an epic’s mark on its project’s tile in its row, beside the word, and the icon without a mark', async () => {
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      const detail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue(markedDetail);
      render(OverviewView);
      await screen.findByText('Overview resource of the runtime');
      await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));

      // The epic's own row: the card also holds the rows of its plans, which keep their icons.
      const card = (await screen.findByTestId('epic-card')).querySelector(
        '.epic-card__row',
      ) as HTMLElement;
      const mark = card.querySelector('.epic-mark') as HTMLElement;
      expect(mark).toHaveAttribute('title', 'CW');
      expect(mark).toHaveAttribute('aria-hidden', 'true');
      expect(card.querySelector('.kind-mark')).toBeNull();
      expect(card.querySelector('.subject-mark__word')).toHaveTextContent('epic');
      expect(card.querySelector('.subject-mark__word')).not.toHaveClass('sr-only');

      // Without a mark on the epic's record the row keeps the kind icon.
      detail.mockResolvedValue(mockDetailClients);
      cleanup();
      render(OverviewView);
      await screen.findByText('Overview resource of the runtime');
      await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
      const plain = (await screen.findByTestId('epic-card')).querySelector(
        '.epic-card__row',
      ) as HTMLElement;
      expect(plain.querySelector('.epic-mark')).toBeNull();
      expect(plain.querySelector('.kind-mark')).toHaveAttribute('data-kind', 'epic');
    });

    it('draws an ended epic’s mark on the tile of the page’s project', async () => {
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue({
        ...mockEndedPage,
        mark: CL,
        items: mockEndedPage.items.map((item) =>
          item.kind === 'epic' ? { ...item, mark: { letters: 'CB', colour: 'tone:2' } } : item,
        ),
      });
      render(OverviewView);
      await fireEvent.click(await screen.findByText('Ended work'));
      await screen.findByText('Relay drops events on reconnect');

      const rows = screen.getAllByTestId('ended-item');
      expect(rows[2].querySelector('.epic-mark')).toHaveAttribute('title', 'CB');
      expect(rows[2].querySelector('.kind-mark')).toBeNull();
      expect(rows[0].querySelector('.kind-mark')).toHaveAttribute('data-kind', 'plan');
    });

    it('tells the trail and the tab whose mark the lens shows', async () => {
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue(markedProjects);
      render(OverviewView);
      await screen.findByText('Overview resource of the runtime');

      expect(get(runtimeStore).currentProjectMark).toEqual({ projectId: 'pm-mcp-clients', mark: CL });

      await fireEvent.click(within(projectRow('pm-mcp-core')).getByRole('link'));

      await waitFor(() =>
        expect(get(runtimeStore).currentProjectMark).toEqual({ projectId: 'pm-mcp-core', mark: CR }),
      );
    });

    it.each([...IDENTITY_MARK_EVENTS])(
      'reads the projects again when %s announces a changed mark',
      async (event) => {
        let deliver: ((event: string, data: unknown) => void) | null = null;
        vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
          deliver = callback;
          return () => {};
        });
        const projects = vi.spyOn(apiClient, 'getProjects').mockResolvedValue(mockProjects);
        render(OverviewView);
        await screen.findByText('Overview resource of the runtime');
        expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toBeNull();
        projects.mockResolvedValue(markedProjects);

        deliver!(event, { project_id: 'pm-mcp-clients' });

        await waitFor(() =>
          expect(projectRow('pm-mcp-clients').querySelector('.identity-mark')).toHaveAttribute(
            'title',
            'CL',
          ),
        );
      },
    );
  });

  it('says an ended-work page that could not be read failed, never that nothing ended', async () => {
    vi.spyOn(apiClient, 'getEndedWork').mockRejectedValue(new ClientError('timeout'));
    render(OverviewView);
    await fireEvent.click(await screen.findByText('Ended work'));

    const error = await screen.findByTestId('overview-ended-error');
    expect(error).toHaveTextContent('The request took too long');
    expect(screen.queryByText(/No ended work/)).not.toBeInTheDocument();

    vi.spyOn(apiClient, 'getEndedWork').mockResolvedValue(mockEndedPage);
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(await screen.findByText('Relay drops events on reconnect')).toBeInTheDocument();
  });

  it('retries the ended-work page that failed, not the one that was open before it', async () => {
    let secondPageFails = true;
    const ended = vi.spyOn(apiClient, 'getEndedWork').mockImplementation(async (_project, page) => {
      if (page === 2 && secondPageFails) throw new ClientError('timeout');
      return mockEndedPage;
    });
    render(OverviewView);
    await fireEvent.click(await screen.findByText('Ended work'));
    await fireEvent.click(await screen.findByRole('button', { name: 'Older' }));
    await screen.findByTestId('overview-ended-error');

    secondPageFails = false;
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    await waitFor(() => expect(ended).toHaveBeenLastCalledWith('pm-mcp-clients', 2));
    expect(screen.queryByTestId('overview-ended-error')).toBeNull();
  });

  it('keeps a selected project the refreshed list lacks as one pinned row labelled ended, and reads no other project', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    render(OverviewView);
    await screen.findByText('Console history of answers');
    detail.mockClear();

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      ...mockProjects,
      projects: mockProjects.projects.filter((p) => p.project_id !== 'pm-mcp-clients'),
    });
    onEvent?.('project.changed');

    const pinned = await screen.findByTestId('pinned-project');
    expect(pinned).toHaveTextContent('ended');
    // The selection stays on the pinned project: no other project is read, and its detail stays readable.
    expect(detail).not.toHaveBeenCalledWith('pm-mcp-core');
    expect(screen.getByText('Console history of answers')).toBeInTheDocument();
  });

  it('keeps the rows and the focused row while a background detail read is pending', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const rowLink = within(screen.getAllByTestId('plan-card')[0]).getByRole('link', {
      name: /Console history of answers/,
    });
    rowLink.focus();
    expect(rowLink).toHaveFocus();

    let answerDetail: (value: ProjectDetailResponse) => void = () => {};
    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    detail.mockClear();
    detail.mockReturnValue(
      new Promise<ProjectDetailResponse>((resolve) => {
        answerDetail = resolve;
      }),
    );

    onEvent?.('project.changed');
    await waitFor(() => expect(detail).toHaveBeenCalledTimes(1));

    // The old answer stays: no skeleton, the same row node, still focused.
    expect(screen.queryByTestId('skeleton')).toBeNull();
    expect(rowLink.isConnected).toBe(true);
    expect(rowLink).toHaveFocus();

    answerDetail(mockDetailClients);
  });

  it('keeps the rows it shows and says the read failed when a background detail read is refused', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    vi.spyOn(apiClient, 'getProjectDetail').mockRejectedValue(new ClientError('timeout'));
    onEvent?.('project.changed');

    const notice = await screen.findByTestId('overview-refresh-error');
    expect(notice).toHaveTextContent('The rows could not be refreshed');
    expect(screen.getAllByTestId('plan-card')).toHaveLength(3);
    expect(screen.getByText('Console history of answers')).toBeInTheDocument();
  });

  it('keeps the rows it shows and says the read failed when the project list refresh is refused', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    vi.spyOn(apiClient, 'getProjects').mockRejectedValue(new ClientError('timeout'));
    onEvent?.('project.changed');

    const notice = await screen.findByTestId('overview-refresh-error');
    expect(notice).toHaveTextContent('The rows could not be refreshed');
    expect(screen.getAllByTestId('plan-card')).toHaveLength(3);
  });

  it('keeps the list-refresh notice when only a project detail answers again', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    const getProjects = vi.spyOn(apiClient, 'getProjects');
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    // The list read is refused behind the rows; its notice says so.
    getProjects.mockRejectedValue(new ClientError('timeout'));
    onEvent?.('project.changed');
    expect(await screen.findByTestId('overview-refresh-error')).toBeInTheDocument();

    // The other project's detail reads cleanly: that answers the detail, never the list.
    await fireEvent.click(screen.getByRole('link', { name: /pm-mcp-core/ }));
    await screen.findByText('Session log and generations');

    expect(screen.getByTestId('overview-refresh-error')).toBeInTheDocument();
  });

  it('drops the previous project’s detail-refresh notice when another project’s read is pending', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    // A background read of the shown project is refused: its notice says so.
    const detail = vi
      .spyOn(apiClient, 'getProjectDetail')
      .mockRejectedValue(new ClientError('timeout'));
    onEvent?.('project.changed');
    expect(await screen.findByTestId('overview-refresh-error')).toBeInTheDocument();

    // The next project’s first read stays pending: the old project’s notice must be gone.
    detail.mockReturnValue(new Promise<ProjectDetailResponse>(() => {}));
    await fireEvent.click(screen.getByRole('link', { name: /pm-mcp-core/ }));

    await waitFor(() => expect(screen.queryByTestId('overview-refresh-error')).toBeNull());
  });

  it('shows only the newly chosen project’s error when its first read is refused', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    detail.mockRejectedValueOnce(new ClientError('timeout'));
    onEvent?.('project.changed');
    expect(await screen.findByTestId('overview-refresh-error')).toBeInTheDocument();

    detail.mockImplementation(async (id: string) => {
      if (id === 'pm-mcp-core') throw new ClientError('timeout');
      return mockDetailClients;
    });
    await fireEvent.click(screen.getByRole('link', { name: /pm-mcp-core/ }));

    expect(await screen.findByTestId('overview-detail-error')).toBeInTheDocument();
    expect(screen.queryByTestId('overview-refresh-error')).toBeNull();
  });

  it('keeps the refresh running until the last of two overlapping refreshes ends', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const projects = vi.spyOn(apiClient, 'getProjects');
    projects.mockClear();
    let rejectSecond: () => void = () => {};
    let call = 0;
    projects.mockImplementation(() => {
      call += 1;
      if (call === 1) {
        return Promise.reject(new ClientError('timeout'));
      }
      return new Promise<ProjectOverviewResponse>((_resolve, reject) => {
        rejectSecond = () => reject(new ClientError('timeout'));
      });
    });

    // Two events in one tick start two refreshes that overlap.
    onEvent?.('project.changed');
    onEvent?.('project.changed');

    await waitFor(() => expect(projects).toHaveBeenCalledTimes(2));
    const retry = await screen.findByTestId('overview-refresh-retry');
    // The first, refused read has answered; the second still runs, so the retry stays busy.
    await waitFor(() => expect(retry).toHaveAttribute('aria-busy', 'true'));

    rejectSecond();
    await waitFor(() => expect(retry).not.toHaveAttribute('aria-busy'));
  });

  it('re-reads the pinned project’s detail when the project list refreshes', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    render(OverviewView);
    await screen.findByText('Console history of answers');
    detail.mockClear();

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      ...mockProjects,
      projects: mockProjects.projects.filter((p) => p.project_id !== 'pm-mcp-clients'),
    });
    onEvent?.('project.changed');

    await screen.findByTestId('pinned-project');
    await waitFor(() => expect(detail).toHaveBeenCalledWith('pm-mcp-clients'));
  });

  it('opens ended work view with outcomes, reasons, and pagination controls', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Ended work')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByText('Ended work'));

    await waitFor(() => {
      expect(screen.getByText('Relay drops events on reconnect')).toBeInTheDocument();
      expect(screen.getByText("Fix the relay's event loss")).toBeInTheDocument();
      expect(screen.getByText('client bootstrap')).toBeInTheDocument();
    });

    // Outcomes
    expect(screen.getByText('merged')).toBeInTheDocument();
    expect(screen.getByText('cancelled')).toBeInTheDocument();
    expect(screen.getByText('completed')).toBeInTheDocument();

    // Reason
    expect(
      screen.getByText('Reason: the approach is replaced by plan relay-v2'),
    ).toBeInTheDocument();

    // PR link
    expect(screen.getByRole('link', { name: /PR #211/ })).toBeInTheDocument();

    // Pagination buttons
    const olderBtn = screen.getByRole('button', { name: 'Older' });
    expect(olderBtn).not.toBeDisabled();
    const newerBtn = screen.getByRole('button', { name: 'Newer' });
    expect(newerBtn).toBeDisabled();

    // No in-page Back button (D3)
    expect(screen.queryByText('Back')).not.toBeInTheDocument();
    runtimeStore.update((s) => ({ ...s, lensMode: null }));
    await waitFor(() => {
      expect(screen.getByText('Console history of answers')).toBeInTheDocument();
    });
  });

  it('gives an outcome that ended without success the neutral dot, never the red one of a failure (WR2-064)', async () => {
    render(OverviewView);

    await fireEvent.click(await screen.findByText('Ended work'));

    const cancelled = (await screen.findByText('cancelled')).closest('.status-label');
    expect(cancelled).toHaveClass('status-label--neutral');
    expect(screen.getByText('merged').closest('.status-label')).toHaveClass('status-label--success');
  });

  it('renders KindMark in ended-work and alongside rows, ReasonBadge for landing_failed, and fixed table layout for ended-work columns', async () => {
    const { container } = render(OverviewView);

    await waitFor(() => {
      expect(screen.getByTestId('alongside-section')).toBeInTheDocument();
    });

    const alongsideRows = container.querySelectorAll('.alongside-row');
    expect(alongsideRows.length).toBeGreaterThanOrEqual(2);
    for (const row of alongsideRows) {
      expect(row.querySelector('.kind-mark')).not.toBeNull();
    }
    const landingBadge = alongsideRows[0].querySelector('.reason-badge.reason-badge--danger');
    expect(landingBadge).not.toBeNull();
    expect(landingBadge?.textContent?.trim()).toBe('! landing failed');

    await fireEvent.click(screen.getByText('Ended work'));

    await waitFor(() => {
      expect(screen.getAllByTestId('ended-item')).toHaveLength(3);
    });

    const endedRows = screen.getAllByTestId('ended-item');
    for (const row of endedRows) {
      expect(row.querySelector('.kind-mark')).not.toBeNull();
    }

    const table = container.querySelector('.ended-table-wrap table.data-table');
    expect(table).not.toBeNull();
    expect(table).toHaveAttribute('data-layout', 'fixed');
    const columns = Array.from(table!.querySelectorAll('col'));
    expect(columns.map((c) => c.getAttribute('data-column'))).toEqual([
      'kind',
      'title',
      'outcome',
      'pull_request',
      'ended',
      'actions',
    ]);
  });

  it('opens an ended plan as it ended and its completion report in one step', async () => {
    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Ended work')).toBeInTheDocument();
    });
    await fireEvent.click(screen.getByText('Ended work'));
    await waitFor(() => {
      expect(screen.getAllByTestId('ended-item')).toHaveLength(3);
    });

    await fireEvent.click(screen.getByTestId('ended-open-pln-relay-drops'));

    let state = get(runtimeStore);
    expect(state.currentRoute).toBe('plan');
    expect(state.selectedPlanId).toBe('pln-relay-drops');
    expect(state.selectedPlanEnded).toEqual({
      plan_id: 'pln-relay-drops',
      outcome: 'merged',
      reason: null,
      ended_at: '2026-10-14T10:00:00Z',
    });

    await fireEvent.click(screen.getByTestId('ended-report-pln-relay-drops'));

    state = get(runtimeStore);
    expect(state.currentRoute).toBe('reports');
    expect(state.selectedReportDetailPlanId).toBe('pln-relay-drops');
  });

  it('never reads or writes pm_overview_show_ended or pm_overview_ended_page in localStorage', async () => {
    localStorage.setItem('pm_overview_show_ended', '1');
    localStorage.setItem('pm_overview_ended_page', '2');
    const getItemSpy = vi.spyOn(Storage.prototype, 'getItem');
    const setItemSpy = vi.spyOn(Storage.prototype, 'setItem');
    runtimeStore.update((s) => ({ ...s, lensMode: 'ended' }));

    render(OverviewView);

    await waitFor(() => {
      expect(apiClient.getEndedWork).toHaveBeenCalledWith('pm-mcp-clients', 1);
      expect(screen.getAllByTestId('ended-item')).toHaveLength(3);
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Older' }));
    await fireEvent.click(screen.getByTestId('ended-open-pln-relay-drops'));

    const readKeys = getItemSpy.mock.calls.map(([key]) => key);
    const writtenKeys = setItemSpy.mock.calls.map(([key]) => key);
    expect(readKeys).not.toContain('pm_overview_show_ended');
    expect(readKeys).not.toContain('pm_overview_ended_page');
    expect(writtenKeys).not.toContain('pm_overview_show_ended');
    expect(writtenKeys).not.toContain('pm_overview_ended_page');
  });

  it('applies a project the address names while the project list is still loading', async () => {
    // Arrange: the projects read does not answer before the address has changed.
    let answerProjects: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => {
        answerProjects = resolve;
      }),
    );

    render(OverviewView);

    await waitFor(() => expect(apiClient.getProjects).toHaveBeenCalled());

    // Act: the address names another project while the list is still empty, then the list arrives.
    runtimeStore.update((s) => ({ ...s, lensProject: 'pm-mcp-core' }));
    answerProjects(mockProjects);

    // Assert: the view follows the address to the project the list turned out to hold.
    await waitFor(() => {
      expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('pm-mcp-core');
    });
    expect(apiClient.getProjectDetail).toHaveBeenCalledWith('pm-mcp-core');
  });

  it('writes the displayed project into the address when the grouping changes', async () => {
    render(OverviewView);

    await waitFor(() => expect(screen.getByText('Message catalogue')).toBeInTheDocument());

    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));

    await waitFor(() => {
      expect(window.location.search).toContain('project=pm-mcp-clients');
    });
    expect(window.location.search).toContain('group=epic');
  });

  it('takes the line about an object that is gone away with another project', async () => {
    runtimeStore.update((s) => ({ ...s, goneNotice: 'Fix Relay no longer exists.' }));
    render(OverviewView);

    await fireEvent.click(await screen.findByTestId('project-row-pm-mcp-core'));

    expect(get(runtimeStore).goneNotice).toBeNull();
  });

  it.each([
    ['another grouping', 'radio', 'by epic'],
    ['the ended work', 'button', 'Ended work'],
  ])('takes the line about an object that is gone away with %s', async (_what, role, name) => {
    runtimeStore.update((s) => ({ ...s, goneNotice: 'Fix Relay no longer exists.' }));
    render(OverviewView);

    await fireEvent.click(await screen.findByRole(role, { name }));

    expect(get(runtimeStore).goneNotice).toBeNull();
  });

  it('reads the new project’s ended page when the address changes project while ended work is open', async () => {
    render(OverviewView);

    await waitFor(() => expect(screen.getByText('Message catalogue')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: 'Ended work' }));

    await waitFor(() => {
      expect(apiClient.getEndedWork).toHaveBeenCalledWith('pm-mcp-clients', 1);
    });

    // The address moves to the other project while the ended section is open.
    runtimeStore.update((s) => ({ ...s, lensProject: 'pm-mcp-core' }));

    await waitFor(() => {
      expect(apiClient.getEndedWork).toHaveBeenCalledWith('pm-mcp-core', 1);
    });
  });

  it('opens the plan a nested plan title names, not its epic', async () => {
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));

    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByTestId('epic-card')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByRole('link', { name: 'Message catalogue' }));

    const state = get(runtimeStore);
    expect(state.currentRoute).toBe('plan');
    expect(state.selectedPlanId).toBe('pln-message-catalogue');
  });

  it('leaves a plan that names only a duplicated epic title unassigned', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [
        {
          plan_id: 'pln-only-title',
          title: 'Only a title',
          current_phase: 'execute',
          phase_state: 'running',
          epic_title: 'client work',
        },
      ],
      epics: [
        {
          epic_id: 'epc-first',
          title: 'client work',
          running_plans_count: 0,
          staged_plans_count: 0,
          plans_done: 0,
          plans_total: 0,
          plans: [],
        },
        {
          epic_id: 'epc-second',
          title: 'client work',
          running_plans_count: 0,
          staged_plans_count: 0,
          plans_done: 0,
          plans_total: 0,
          plans: [],
        },
      ],
      alongside_landings: [],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));

    render(OverviewView);

    await waitFor(() => {
      expect(screen.getAllByText('Only a title').length).toBeGreaterThanOrEqual(1);
    });

    // Two epics of one title identify none of them: the plan shows once, under the unassigned group.
    expect(screen.getAllByText('Only a title')).toHaveLength(1);
    expect(screen.getByText('without epic')).toBeInTheDocument();
  });

  it('opens running work when the address names no ended mode, even after ended work was seen', async () => {
    // A running-work address wins over the section the operator looked at last.
    localStorage.setItem('pm_overview_show_ended', '1');

    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByRole('link', { name: /pm-mcp-clients/ })).toHaveAttribute(
        'aria-current',
        'page',
      );
    });
    expect(apiClient.getEndedWork).not.toHaveBeenCalled();
  });

  it('opens the project another view named in one step', async () => {
    runtimeStore.update((s) => ({ ...s, selectedProjectId: 'pm-mcp-core' }));

    render(OverviewView);

    await waitFor(() => {
      expect(screen.getByText('Session log and generations')).toBeInTheDocument();
    });
    expect(screen.getByRole('link', { name: /pm-mcp-core/ })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('subscribes to live SSE events and reloads on update', async () => {
    let capturedHandler: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      capturedHandler = handler;
      return () => {};
    });

    render(OverviewView);

    await waitFor(() => {
      expect(screen.getAllByText('pm-mcp-clients').length).toBeGreaterThanOrEqual(1);
    });

    expect(capturedHandler).toBeDefined();

    // Trigger an SSE event
    capturedHandler!('needs_operator.changed', {});

    await waitFor(() => {
      expect(apiClient.getProjects).toHaveBeenCalledTimes(2);
    });
  });

  /** @param value the filter text */
  async function typeFilter(value: string): Promise<void> {
    const input = await screen.findByTestId('filter-input');
    await fireEvent.input(input, { target: { value } });
  }

  it('filters the running plans while keeping the project tiles unfiltered', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    await typeFilter('Message catalogue');

    expect(screen.getAllByTestId('plan-card')).toHaveLength(1);
    expect(screen.getByText('Message catalogue')).toBeInTheDocument();
    expect(screen.queryByText('Console history of answers')).toBeNull();
    // The sidebar's project tiles are navigation, not list items.
    expect(screen.getByRole('link', { name: /pm-mcp-core/ })).toBeInTheDocument();
  });

  it('filters the running plans by their epic and state', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    await typeFilter('client work');
    expect(screen.getAllByTestId('plan-card')).toHaveLength(2);
    expect(screen.queryByText('Console history of answers')).toBeNull();

    await typeFilter('pausing');
    expect(screen.getAllByTestId('plan-card')).toHaveLength(1);
    expect(screen.getByText('Message catalogue')).toBeInTheDocument();
  });

  it('shows a no-match state for the running plans', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    await typeFilter('nothing-matches-this');

    expect(await screen.findByTestId('running-filter-empty')).toHaveTextContent(
      'Nothing matches the filter.',
    );
    expect(screen.queryAllByTestId('plan-card')).toHaveLength(0);
  });

  it('filters the running epics by their identifier', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));
    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
    await waitFor(() => expect(screen.getByTestId('epic-card')).toBeInTheDocument());

    await typeFilter('epc-client-work');
    expect(screen.getAllByTestId('epic-card')).toHaveLength(1);

    await typeFilter('nothing-matches-this');
    expect(await screen.findByTestId('running-filter-empty')).toBeInTheDocument();
  });

  it('filters the ended-work page by title, outcome, and reason', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getByText('Ended work')).toBeInTheDocument());
    await fireEvent.click(screen.getByText('Ended work'));
    await waitFor(() => expect(screen.getAllByTestId('ended-item')).toHaveLength(3));

    await typeFilter('Relay drops');
    expect(screen.getAllByTestId('ended-item')).toHaveLength(1);
    expect(screen.getByText('Relay drops events on reconnect')).toBeInTheDocument();

    await typeFilter('cancelled');
    expect(screen.getAllByTestId('ended-item')).toHaveLength(1);
    expect(screen.getByText("Fix the relay's event loss")).toBeInTheDocument();

    await typeFilter('replaced by plan relay-v2');
    expect(screen.getAllByTestId('ended-item')).toHaveLength(1);

    await typeFilter('nothing-matches-this');
    expect(await screen.findByTestId('ended-filter-empty')).toHaveTextContent(
      'Nothing matches the filter.',
    );
    expect(screen.queryAllByTestId('ended-item')).toHaveLength(0);
  });

  it('draws no bare text button, no badge class and no href="#" in the plan, epic, ended and alongside rows', async () => {
    const { container } = render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const audit = () => {
      const rows = container.querySelectorAll(
        '[data-testid="plan-card"], [data-testid="epic-card"], [data-testid="ended-item"], [data-testid="alongside-section"]',
      );
      for (const row of rows) {
        for (const el of row.querySelectorAll('button')) {
          const classes = Array.from(el.classList);
          expect(
            classes.some((token) => token === 'btn' || token === 'icon-btn') ||
              el.getAttribute('role') === 'menuitem',
            `bare button: ${el.outerHTML}`,
          ).toBe(true);
        }
      }
      const badgeTokens = Array.from(container.querySelectorAll('[class]')).flatMap((el) =>
        Array.from(el.classList).filter((token) => token.startsWith('badge')),
      );
      expect(badgeTokens).toEqual([]);
      for (const anchor of container.querySelectorAll('a')) {
        expect(anchor.getAttribute('href')).not.toBe('#');
      }
    };

    audit();
    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
    await screen.findByTestId('epic-card');
    audit();
    await fireEvent.click(screen.getByText('Ended work'));
    await waitFor(() => expect(screen.getAllByTestId('ended-item')).toHaveLength(3));
    audit();
  });

  it('keeps a plan under its epic when the query matches the plan’s phase', async () => {
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
    render(OverviewView);
    await waitFor(() => expect(screen.getByTestId('epic-card')).toBeInTheDocument());

    await typeFilter('execute');

    const epicCard = screen.getByTestId('epic-card');
    expect(within(epicCard).getByText('Overview resource of the runtime')).toBeInTheDocument();
    expect(screen.queryByText('without epic')).toBeNull();
  });

  it('reads no active work for an empty project, once with no project, and only the error after a failed read', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    const empty = render(OverviewView);
    expect(await screen.findByTestId('running-none-active')).toHaveTextContent(
      'No active work in this project.',
    );
    expect(screen.queryByText('Nothing matches the filter.')).toBeNull();
    empty.unmount();

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    const noProject = render(OverviewView);
    await waitFor(() =>
      expect(screen.getAllByText('Nothing runs. Start a plan in a project, or enrol one.')).toHaveLength(
        1,
      ),
    );
    noProject.unmount();

    vi.spyOn(apiClient, 'getProjects').mockRejectedValue(new ClientError('network_offline'));
    render(OverviewView);
    expect(await screen.findByTestId('overview-error')).toBeInTheDocument();
    expect(
      screen.queryByText('Nothing runs. Start a plan in a project, or enrol one.'),
    ).toBeNull();
  });

  it('shows the project’s own empty sentence and a disabled start while setup is open', async () => {
    runtimeStore.update((s) => ({ ...s, lensProject: 'plan-marshall' }));
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      projects: [
        {
          project_id: 'plan-marshall',
          display_name: 'plan-marshall',
          active_plans_count: 0,
          active_epics_count: 1,
          needs_operator_count: 1,
          needs_operator_summary: 'setup',
          setup_needs_operator: true,
          last_activity_at: '2026-10-16T14:38:00Z',
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'plan-marshall',
      display_name: 'plan-marshall',
      plans: [],
      epics: [
        {
          epic_id: 'platform-setup',
          title: 'platform setup',
          running_plans_count: 0,
          staged_plans_count: 1,
          plans: [],
        },
      ],
      alongside_landings: [],
    });

    render(OverviewView);

    expect(await screen.findByTestId('running-none-active')).toHaveTextContent(
      'No active work in this project.',
    );
    expect(screen.queryByText('Nothing matches the filter.')).toBeNull();
    const start = screen.getByRole('button', { name: 'Start the plan' });
    expect(start).toHaveAttribute('aria-disabled', 'true');
    expect(start).toHaveClass('btn--disabled');
  });

  it('leads to the waiting setup with the one filled act of the head and says once why the starts are grey (WR2-004)', async () => {
    runtimeStore.update((s) => ({ ...s, lensProject: 'plan-marshall' }));
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      projects: [
        {
          project_id: 'plan-marshall',
          display_name: 'plan-marshall',
          active_plans_count: 0,
          active_epics_count: 0,
          needs_operator_count: 0,
          needs_operator_summary: '',
          setup_needs_operator: true,
          last_activity_at: '2026-10-16T14:38:00Z',
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'plan-marshall',
      display_name: 'plan-marshall',
      plans: [],
      epics: [],
      alongside_landings: [],
    });

    render(OverviewView);
    const setup = await screen.findByRole('button', { name: 'Continue the setup' });
    const head = setup.closest('.project-header') as HTMLElement;

    // The one filled act of the head is the way to the setup; the grey starts are outlined.
    expect(setup).toHaveClass('btn--primary');
    expect(head.querySelectorAll('.btn--primary')).toHaveLength(1);
    const reason = within(head).getByTestId('project-setup-first');
    expect(reason).toHaveTextContent('Finish the setup first.');
    expect(within(head).getAllByText('Finish the setup first.').filter((el) => !el.classList.contains('sr-only'))).toHaveLength(1);
    for (const name of ['Start the plan', 'Start the epic']) {
      const start = within(head).getByRole('button', { name });
      expect(start).toHaveAttribute('aria-disabled', 'true');
      expect(start.getAttribute('title')).toBe('Finish the setup first.');
    }

    await fireEvent.click(setup);

    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(get(runtimeStore).selectedProjectId).toBe('plan-marshall');
  });

  it('keeps "Start the plan" the filled act and prints no setup line for a project that is set up', async () => {
    render(OverviewView);

    const start = await screen.findByRole('button', { name: 'Start the plan' });
    expect(start).toHaveClass('btn--primary');
    expect(screen.queryByRole('button', { name: 'Continue the setup' })).toBeNull();
    expect(screen.queryByTestId('project-setup-first')).toBeNull();
  });

  it('shows the since column as the duration alone, without the phase token', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    const row = screen.getAllByTestId('plan-card')[0];
    const since = within(row).getByTestId('col-since');
    expect(since.textContent?.trim()).not.toBe('');
    expect(since.textContent).not.toContain('execute');
    expect(since.textContent).not.toContain('in ');
  });

  it('keeps the plan row menu as the last slot of the row markup', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    for (const row of screen.getAllByTestId('plan-card')) {
      const grid = row.querySelector('.row-link__grid');
      const slot = row.querySelector('.row-link__acts');
      const menu = row.querySelector('[aria-haspopup="menu"]');
      expect(grid).not.toBeNull();
      expect(slot).not.toBeNull();
      expect(menu).not.toBeNull();
      expect(grid?.lastElementChild).toBe(slot);
      expect(slot?.contains(menu)).toBe(true);
    }
  });

  it('writes the ended page into the history entry and restores it on a fresh mount of that entry', async () => {
    const ended = vi
      .spyOn(apiClient, 'getEndedWork')
      .mockImplementation(async (_project, page) => ({ ...mockEndedPage, page: page ?? 1 }));
    const first = render(OverviewView);
    await fireEvent.click(await screen.findByText('Ended work'));
    await fireEvent.click(await screen.findByRole('button', { name: 'Older' }));
    await waitFor(() => expect(ended).toHaveBeenLastCalledWith('pm-mcp-clients', 2));
    expect(window.history.state?.endedPage).toBe(2);
    first.unmount();

    runtimeStore.update((s) => ({ ...s, lensMode: 'ended', lensProject: 'pm-mcp-clients' }));
    ended.mockClear();
    render(OverviewView);
    await waitFor(() => expect(ended).toHaveBeenCalledWith('pm-mcp-clients', 2));
  });

  it('clears the pinned row when a listed project is chosen again', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await screen.findByText('Console history of answers');

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      ...mockProjects,
      projects: mockProjects.projects.filter((p) => p.project_id !== 'pm-mcp-clients'),
    });
    onEvent?.('project.changed');
    await screen.findByTestId('pinned-project');

    await fireEvent.click(screen.getByRole('link', { name: /pm-mcp-core/ }));

    await waitFor(() => expect(screen.queryByTestId('pinned-project')).toBeNull());
  });

  it('keeps the filter available when a live refresh removes the last work item', async () => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));
    await typeFilter('nothing-matches-this');

    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    onEvent?.('project.changed');

    await waitFor(() => expect(screen.queryByTestId('running-none-active')).toBeNull());
    expect(screen.getByTestId('filter-input')).toBeInTheDocument();
    expect(screen.getByTestId('running-filter-empty')).toBeInTheDocument();
  });

  it('keeps alongside work visible in a project with no plans or epics', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: mockDetailClients.alongside_landings,
    });
    render(OverviewView);

    await waitFor(() => expect(screen.getByTestId('alongside-section')).toBeInTheDocument());
    expect(screen.queryByTestId('running-none-active')).toBeNull();
  });

  it('refuses an act the server marks unavailable up front, with the reason it states', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'pln-console-history',
      subject_kind: 'plan',
      state: 'running',
      actions: [
        { action: 'pause', available: false, reason: 'not now' },
        { action: 'chat', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);

    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));
    const row = screen.getAllByTestId('plan-card')[0];
    await fireEvent.click(within(row).getByRole('button', { name: /Console history of answers/ }));

    // The row carries the server's offer, so a refused act is disabled with its reason instead of
    // showing a control-failure only after the click.
    const pause = await screen.findByTestId('action-pause');
    await waitFor(() => expect(pause).toHaveAttribute('aria-disabled', 'true'));
    expect(pause).toHaveTextContent('not now');
    await fireEvent.click(pause);
    expect(screen.queryByTestId('control-dialog-pause')).toBeNull();
    expect(screen.queryByTestId('control-failure')).toBeNull();
  });

  it('shows a second overview address changing the view', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    // Initially in plan view mode and running work (mode not ended)
    expect(screen.getByRole('radio', { name: 'by plan' })).toBeChecked();
    expect(screen.queryByTestId('ended-item')).toBeNull();

    // Now a second overview address arrives: mode=ended, project=pm-mcp-clients
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'overview',
      lensMode: 'ended',
      lensProject: 'pm-mcp-clients',
    }));

    // Reactively updates view to ended work
    await waitFor(() => expect(screen.getAllByTestId('ended-item')).toHaveLength(3));

    // And another address switch: back to running work, grouped by epic
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'overview',
      lensGroup: 'epic',
      lensMode: null,
      lensProject: 'pm-mcp-clients',
    }));

    await waitFor(() => expect(screen.getByRole('radio', { name: 'by epic' })).toBeChecked());
    await waitFor(() => expect(screen.queryByTestId('ended-item')).toBeNull());
    await waitFor(() => expect(screen.getByTestId('epic-card')).toBeInTheDocument());

    // And switch group to plan
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'overview',
      lensGroup: null,
      lensMode: null,
      lensProject: 'pm-mcp-clients',
    }));

    await waitFor(() => expect(screen.getByRole('radio', { name: 'by plan' })).toBeChecked());
    await waitFor(() => expect(screen.queryByTestId('ended-item')).toBeNull());
  });

  it('wraps project header actions at desktop/tablet widths including 768px', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'OverviewView.svelte'));
    expect(ruleOf(stylesheet, '.project-header__actions')).toMatch(/flex-wrap:\s*wrap\s*;/);
  });

  it('lets a side job line wrap at the phone width', async () => {
    render(OverviewView);
    await screen.findByTestId('alongside-section');
    expect(document.querySelector('.alongside-row .alongside-desc')).not.toBeNull();

    const sheet = stylesheetOf(path.resolve(__dirname, 'OverviewView.svelte'));
    expect(ruleOf(sheet, '.alongside-row')).toMatch(/flex-wrap:\s*wrap;/);
    expect(ruleOf(sheet, '.alongside-desc')).toMatch(/overflow-wrap:\s*anywhere;/);
  });

  it('leaves the width and the scroll of the running-work list to the column engine (WR2-001, WR2-087)', async () => {
    render(OverviewView);
    const row = await screen.findByTestId('project-row-pm-mcp-clients');
    expect(row).toHaveClass('project-row');
    expect(row.parentElement).toHaveClass('project-list');
    // The list is a list column of the column window: the engine renders it and scrolls it.
    expect(screen.getByTestId('triage-list')).toContainElement(row);

    const sheet = stylesheetOf(path.resolve(__dirname, 'OverviewView.svelte'));
    // No width of its own, no bound against the viewport and no second layout for a phone.
    const list = ruleOf(sheet, '.project-list');
    expect(list).not.toMatch(/max-block-size|overflow-y|view-band/);
    expect(sheet).not.toContain('--view-band-block-size');
    expect(sheet).not.toMatch(/\.overview-sidebar\s*\{[^}]*\bwidth:\s*280px/);
    expect(sheet.match(/\.project-list\s*\{/g)).toHaveLength(1);
    // A row keeps its height, so the column scrolls instead of squeezing its rows.
    expect(ruleOf(sheet, '.project-row')).toMatch(/flex:\s*0\s+0\s+auto;/);
  });

  describe('the column window of Running work (WR2-001, WR2-077)', () => {
    it('shows the list and the project side by side where the window has room', async () => {
      render(OverviewView);
      await screen.findByTestId('project-row-pm-mcp-clients');
      await screen.findByRole('heading', { level: 1 });

      const list = screen.getByTestId('triage-list');
      const object = screen.getByTestId('triage-detail');
      expect(list).toContainElement(screen.getByTestId('project-row-pm-mcp-clients'));
      expect(object).toContainElement(screen.getByRole('heading', { level: 1 }));
    });

    it('shows the list alone in one column while the address names no project', async () => {
      render(OverviewView);
      await screen.findByTestId('project-row-pm-mcp-clients');
      reportBox(screen.getByTestId('triage-page'), 600, 800);

      // The app filled the first project on its own: in one column that would hide the list the
      // person came for, so the list stands alone until a project is chosen.
      await waitFor(() => expect(screen.queryByTestId('triage-detail')).toBeNull());
      expect(screen.getByTestId('triage-list')).toContainElement(
        screen.getByTestId('project-row-pm-mcp-clients'),
      );
      expect(screen.queryByTestId('up-link')).toBeNull();
    });

    it('keeps the notice of a refused list refresh with the list that stands alone', async () => {
      let onEvent: ((event: string) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback as (event: string) => void;
        return () => {};
      });
      render(OverviewView);
      await screen.findByTestId('project-row-pm-mcp-clients');
      reportBox(screen.getByTestId('triage-page'), 600, 800);
      await waitFor(() => expect(screen.queryByTestId('triage-detail')).toBeNull());

      vi.spyOn(apiClient, 'getProjects').mockRejectedValue(new ClientError('timeout'));
      onEvent?.('project.changed');

      const notice = await screen.findByTestId('overview-refresh-error');
      expect(screen.getByTestId('triage-list')).toContainElement(notice);
      expect(within(notice).getByTestId('overview-refresh-retry')).toBeInTheDocument();
    });

    it('puts the focus on the heading of a project chosen in one column, where its row left the page', async () => {
      render(OverviewView);
      const row = await screen.findByTestId('project-row-pm-mcp-clients');
      reportBox(screen.getByTestId('triage-page'), 600, 800);
      await waitFor(() => expect(screen.queryByTestId('triage-detail')).toBeNull());
      const link = within(screen.getByTestId('project-row-pm-mcp-clients')).getByRole('link');
      link.focus();

      await fireEvent.click(link);

      const heading = await screen.findByRole('heading', { level: 1 });
      await waitFor(() => expect(document.activeElement).toBe(heading));
      expect(row.isConnected).toBe(false);
    });

    it('shows the chosen project alone in one column, with Up to the list', async () => {
      runtimeStore.update((state) => ({ ...state, lensProject: 'pm-mcp-clients' }));
      render(OverviewView);
      await screen.findByRole('heading', { level: 1 });
      reportBox(screen.getByTestId('triage-page'), 600, 800);

      await waitFor(() => expect(screen.queryByTestId('triage-list')).toBeNull());
      const object = screen.getByTestId('triage-detail');
      expect(object).toContainElement(screen.getByRole('heading', { level: 1 }));
      expect(within(object).getByTestId('up-link')).toHaveAttribute('href', '/overview');
      expect(screen.queryByTestId('project-row-pm-mcp-clients')).toBeNull();
    });

    it('returns to the list alone when Up clears the project the address named', async () => {
      runtimeStore.update((state) => ({ ...state, lensProject: 'pm-mcp-clients' }));
      render(OverviewView);
      await screen.findByRole('heading', { level: 1 });
      reportBox(screen.getByTestId('triage-page'), 600, 800);
      await waitFor(() => expect(screen.queryByTestId('triage-list')).toBeNull());

      runtimeStore.update((state) => ({ ...state, lensProject: null }));

      await waitFor(() => expect(screen.queryByTestId('triage-detail')).toBeNull());
      expect(screen.getByTestId('project-row-pm-mcp-clients')).toBeInTheDocument();
    });
  });

  it('counts and displays nested epic.plans rows even when detail.plans omits them', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [],
      epics: [
        {
          epic_id: 'epc-client-work',
          title: 'client work',
          running_plans_count: 9,
          staged_plans_count: 2,
          plans: [
            {
              plan_id: 'pln-nested-only',
              title: 'Nested only running',
              current_phase: 'execute',
              phase_state: 'running',
            },
            {
              plan_id: 'pln-nested-pausing',
              title: 'Nested only pausing',
              current_phase: 'execute',
              phase_state: 'pausing',
            },
          ],
        },
      ],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));

    render(OverviewView);

    const epicCard = await screen.findByTestId('epic-card');
    expect(epicCard.querySelector('[data-testid^="epic-counts-"]')?.textContent?.trim()).toBe(
      '1 running · 2 staged',
    );
    expect(within(epicCard).getByText('Nested only running')).toBeInTheDocument();
    expect(within(epicCard).getByText('Nested only pausing')).toBeInTheDocument();
  });

  it('does not offer Epic settings… in the epic row menu without an epic resource', async () => {
    render(OverviewView);
    await waitFor(() => expect(screen.getAllByTestId('plan-card')).toHaveLength(3));

    await fireEvent.click(screen.getByRole('radio', { name: 'by epic' }));
    const epicCard = await screen.findByTestId('epic-card');
    const menuTrigger = within(epicCard).getByTestId('overview-actions-epic-epc-client-work');
    await fireEvent.click(menuTrigger);

    const menu = await screen.findByRole('menu');
    expect(within(menu).queryByTestId('action-settings')).toBeNull();
    expect(within(menu).queryByText(/Epic settings/i)).toBeNull();
  });

  it('does not resurrect a stale nested duplicate when searching flat-overridden plans', async () => {
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      ...mockDetailClients,
      plans: [
        {
          plan_id: 'pln-shared',
          title: 'Task',
          current_phase: 'execute',
          phase_state: 'paused',
          epic_id: 'epc-main',
        },
      ],
      epics: [
        {
          epic_id: 'epc-main',
          title: 'Running work',
          running_plans_count: 1,
          staged_plans_count: 0,
          plans: [
            {
              plan_id: 'pln-shared',
              title: 'Task',
              current_phase: 'execute',
              phase_state: 'running',
            },
          ],
        },
      ],
    });
    runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));

    render(OverviewView);
    const epicCard = await screen.findByTestId('epic-card');
    expect(epicCard.querySelector('[data-testid^="epic-counts-"]')?.textContent?.trim()).toBe(
      '0 running · 0 staged',
    );

    const searchInput = screen.getByTestId('filter-input');
    await fireEvent.input(searchInput, { target: { value: 'running' } });

    await waitFor(() => {
      const updatedCard = screen.getByTestId('epic-card');
      expect(updatedCard.querySelector('[data-testid^="epic-counts-"]')?.textContent?.trim()).toBe(
        '0 running · 0 staged',
      );
      expect(within(updatedCard).queryByText('Task')).toBeNull();
    });
  });

  describe('Decompose again of an epic row asks for the instruction first (WR2-139)', () => {
    /** Opens the epic row's menu with the act offered and chooses it. */
    async function chooseDecomposeAgain(): Promise<HTMLElement> {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'epc-client-work',
        subject_kind: 'epic',
        state: 'running',
        actions: [
          { action: 'next', available: true },
          { action: 'decompose', available: true },
        ],
      });
      runtimeStore.update((s) => ({ ...s, lensGroup: 'epic' }));
      render(OverviewView);
      const epicCard = await screen.findByTestId('epic-card');
      await fireEvent.click(within(epicCard).getByRole('button', { name: /client work/ }));
      await fireEvent.click(
        within(await screen.findByRole('menu')).getByTestId('action-decompose'),
      );
      return screen.findByTestId('decompose-again-dialog');
    }

    it('asks first, stays on the overview, and sends for the row’s epic and its project', async () => {
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue({
        epic_id: 'epc-client-work',
        status: 'read_back',
        revision: 4,
        workstreams: [],
        findings: [],
      });

      const dialog = await chooseDecomposeAgain();

      expect(get(runtimeStore).currentRoute).toBe('overview');
      expect(instruct).not.toHaveBeenCalled();
      const field = within(dialog).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the auth workstream' } });
      await fireEvent.keyDown(field, { key: 'Enter' });
      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('decomposition'));
      expect(instruct).toHaveBeenCalledWith(
        'pm-mcp-clients',
        'epc-client-work',
        expect.objectContaining({ instruction: 'split the auth workstream' }),
      );
      expect(get(runtimeStore).selectedEpicId).toBe('epc-client-work');
    });

    it('takes the question away when the project changes, so no other project gets this epic’s instruction', async () => {
      const instruct = vi.spyOn(apiClient, 'instructDecomposition');
      const dialog = await chooseDecomposeAgain();
      await fireEvent.input(within(dialog).getByRole('textbox'), {
        target: { value: 'split the auth workstream' },
      });

      // The address names another project in place, as Back or a link of another view does.
      runtimeStore.update((s) => ({ ...s, lensProject: 'pm-mcp-core' }));

      await waitFor(() => expect(screen.queryByTestId('decompose-again-dialog')).toBeNull());
      expect(instruct).not.toHaveBeenCalled();
    });

    it('opens nothing when the answer arrives after the project changed', async () => {
      let answer: (() => void) | undefined;
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () =>
          new Promise((resolve) => {
            answer = () =>
              resolve({
                epic_id: 'epc-client-work',
                status: 'read_back',
                revision: 4,
                workstreams: [],
                findings: [],
              });
          }),
      );
      const dialog = await chooseDecomposeAgain();
      const field = within(dialog).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'split the auth workstream' } });
      await fireEvent.keyDown(field, { key: 'Enter' });
      await waitFor(() => expect(answer).toBeDefined());

      // The address names another project in place, as Back or a link of another view does.
      runtimeStore.update((s) => ({ ...s, lensProject: 'pm-mcp-core' }));

      await waitFor(() => expect(screen.queryByTestId('decompose-again-dialog')).toBeNull());
      answer?.();
      await Promise.resolve();
      await Promise.resolve();
      expect(instruct).toHaveBeenCalledWith('pm-mcp-clients', 'epc-client-work', expect.anything());
      expect(get(runtimeStore).currentRoute).toBe('overview');
    });
  });
});
