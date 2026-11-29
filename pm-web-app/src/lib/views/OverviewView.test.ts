import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import OverviewView from './OverviewView.svelte';
import { workflowIconUrl } from '../icons/workflowIcons';
import { runtimeStore } from '../stores/runtime';
import { ClientError } from '../api/errors';
import { makeRuntimeState } from '../test/runtimeState';
import { get } from 'svelte/store';
import {
  apiClient,
  type ProjectOverviewResponse,
  type ProjectDetailResponse,
  type EndedWorkPage,
} from '../api/client';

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
    expect(screen.getByText('! 2')).toBeInTheDocument();
    expect(screen.getByText('setup needs you')).toBeInTheDocument();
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

    // Off-track badge
    const offTrack = screen.getByTestId('off-track-badge');
    expect(offTrack).toHaveTextContent('off track: repeating');

    // PR link
    const prLink = screen.getByRole('link', { name: '#214' });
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
      expect(screen.getByText(/2 running/)).toBeInTheDocument();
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
      container.querySelectorAll('[data-testid="plan-card"] .work-card__open'),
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
      container.querySelectorAll('[data-testid="plan-card"] .work-card__open'),
    ).map((el) => el.textContent?.trim() ?? '');
    expect(new Set(byEpicTitles)).toEqual(new Set(byPlanTitles));
    expect(byEpicTitles).toHaveLength(byPlanTitles.length);

    const epicCard = screen.getByTestId('epic-card');
    const epicRows = epicCard.querySelectorAll('[data-testid="plan-card"]');
    expect(epicRows).toHaveLength(2);
    expect(epicCard.querySelector('.badge--counts')?.textContent?.trim()).toBe(
      `${epicRows.length} running · 3 staged`,
    );
  });

  it('puts a phase icon in every phase badge', async () => {
    const { container } = render(OverviewView);

    await waitFor(() => expect(screen.getAllByTestId('plan-card').length).toBeGreaterThan(0));

    const badgeIcons = ['init', 'refine', 'outline', 'plan', 'execute', 'finalize'].map((phase) =>
      workflowIconUrl(`phase.${phase}`),
    );
    const badges = container.querySelectorAll('.badge--phase');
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

    const coreProjectBtn = screen.getByRole('tab', { name: /pm-mcp-core/ });
    await fireEvent.click(coreProjectBtn);

    await waitFor(() => {
      expect(screen.getByText('Session log and generations')).toBeInTheDocument();
      expect(screen.queryByText('Console history of answers')).not.toBeInTheDocument();
    });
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

  it.each<[string, string[], string | null]>([
    ['moves to the first project left when the open one is gone', ['pm-mcp-core'], 'pm-mcp-core'],
    ['empties the running work when no project is left', [], null],
  ])('on a live change it %s', async (_case, left, opened) => {
    let onEvent: ((event: string) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback as (event: string) => void;
      return () => {};
    });
    const detail = vi.spyOn(apiClient, 'getProjectDetail');
    render(OverviewView);
    await screen.findByText('Console history of answers');

    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      ...mockProjects,
      projects: mockProjects.projects.filter((project) => left.includes(project.project_id)),
    });
    onEvent?.('project.changed');

    await waitFor(() =>
      expect(screen.queryByText('Console history of answers')).not.toBeInTheDocument(),
    );
    if (opened) {
      expect(detail).toHaveBeenLastCalledWith(opened);
    }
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
    expect(screen.getByRole('link', { name: '#211' })).toBeInTheDocument();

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

    await fireEvent.click(screen.getByRole('button', { name: 'Message catalogue' }));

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
      expect(screen.getByRole('tab', { name: /pm-mcp-clients/ })).toHaveAttribute(
        'aria-selected',
        'true',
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
    expect(screen.getByRole('tab', { name: /pm-mcp-core/ })).toHaveAttribute(
      'aria-selected',
      'true',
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
    expect(screen.getByRole('tab', { name: /pm-mcp-core/ })).toBeInTheDocument();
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
});
