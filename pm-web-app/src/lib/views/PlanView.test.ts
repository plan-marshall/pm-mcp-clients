import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, cleanup, within } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import fs from 'node:fs';
import path from 'node:path';
import PlanView from './PlanView.svelte';
import {
  apiClient,
  type ActivityEntry,
  type DecisionEnvelope,
  type OpenWait,
  type OutlineRecord,
  type PlanChangesAnswer,
  type PlanChangeFile,
  type PlanCompletionReport,
  type PlanIntentRecord,
  type ProcessTree,
  type TaskActivity,
} from '../api/client';
import { ClientError } from '../api/errors';
import { reportBox } from '../test/resizeObserver';
import { workflowIconUrl } from '../icons/workflowIcons';
import { formatTime } from '../display/format';
import { runtimeStore, navigateTo, openPlanView, adoptRouteFromLocation } from '../stores/runtime';
import { resetChatStores } from '../chat/registry';
import { IDENTITY_MARK_EVENTS, PLAN_PROCESS_REFRESH_EVENTS } from '../stores/refreshEvents';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import { makeRuntimeState } from '../test/runtimeState';
import { loadMessages } from '../../test/catalogue-fixture';
import { get } from 'svelte/store';
import { tick } from 'svelte';
import { allowDictation } from '../test/voice';
import { endedChat, followUpProposal } from '../test/endedChat';

/**
 * @param hour the hour of 15 October 2026, in the zone the test runs in
 * @param minute the minute
 * @param second the second
 * @returns that moment as the instant the journal writes, so a row's clock reads the same anywhere
 */
function at(hour: number, minute: number, second = 0): string {
  return new Date(2026, 9, 15, hour, minute, second).toISOString();
}

/**
 * @param seq the entry's position in the journal
 * @param time the instant the entry was recorded at
 * @param kind the entry's kind
 * @param members the member of its kind
 * @param source who recorded the entry
 * @returns one entry of attempt 1 in the form of the journal's schema
 */
function journal(
  seq: number,
  time: string,
  kind: string,
  members: Record<string, unknown> = {},
  source = 'harness',
): ActivityEntry {
  // The wire form: the members of the kind alone, as the runtime writes an entry.
  return {
    format_version: 1,
    seq,
    attempt: 1,
    source,
    kind,
    at: time,
    ...members,
  } as unknown as ActivityEntry;
}

/**
 * @returns each drawn activity row as its clock, the word of its kind as the screen shows it and its
 *   body
 */
function activityRowTexts(): string[][] {
  return screen
    .getAllByTestId('activity-entry')
    .map((row) => [
      row.querySelector('.entry-time')?.textContent ?? '',
      (row.querySelector('[data-testid="activity-kind"]')?.textContent ?? '')
        .replace(/\s+/g, ' ')
        .trim(),
      (row.querySelector('.entry-body')?.textContent ?? '').replace(/\s+/g, ' ').trim(),
    ]);
}

/** Opens the Process tab on the outline view: the stored choice the Flow / Outline switch remembers. */
function useOutlineView(): void {
  window.localStorage.setItem('pm_flow_view', 'outline');
}

describe('PlanView component', () => {
  const mockPlan: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'fix-relay',
    project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
    epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
    current_phase: 'execute',
    phase_state: 'running',
    instance_version: 1,
    needs_operator: false,
    pull_request_number: 214,
    pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
    duration_seconds: 7800,
    tokens_so_far: {
      total: 412000,
      input: 380000,
      output: 32000,
      floor: false,
      tasks_total: 10,
      tasks_measured: 10,
      none_yet: false,
      not_measured: false,
    },
    current_position_path: ['execute', 'execute.envelope', 'TASK-003'],
    nodes: [
      {
        node_id: 'init',
        title: 'init',
        kind: 'phase',
        state: 'done',
        run_count: 1,
        current_run: 1,
        duration_seconds: 120,
        sub_nodes: [],
        leaf_tasks: [],
      },
      {
        node_id: 'execute',
        title: 'execute',
        kind: 'phase',
        state: 'running',
        run_count: 1,
        current_run: 1,
        duration_seconds: 1500,
        sub_nodes: [],
        leaf_tasks: [
          {
            task_id: 'TASK-003',
            role: 'implement',
            harness: 'claude',
            model: 'sonnet',
            attempt: 1,
            status: 'running',
            duration_seconds: 360,
            tokens_so_far: 48000,
            off_track: {
              signal: 'repeating',
              action: 'shown',
              value: 5,
              threshold: 5,
            },
          },
        ],
      },
      {
        node_id: 'finalize',
        title: 'finalize',
        kind: 'phase',
        state: 'planned',
        run_count: 0,
        current_run: 0,
        duration_seconds: 0,
        sub_nodes: [],
        leaf_tasks: [],
      },
    ],
  };

  const mockActivity: TaskActivity = {
    task_id: 'TASK-003',
    role: 'implement',
    harness: 'claude',
    model: 'sonnet',
    attempt: 1,
    duration_seconds: 360,
    tokens_so_far: 48000,
    off_track: {
      signal: 'repeating',
      action: 'shown',
      value: 5,
      threshold: 5,
    },
    entries: [
      journal(1, at(14, 2, 11), 'text', {
        text: 'Reading the relay transport before changing it.',
      }),
      journal(2, at(14, 2, 14), 'tool_call', {
        tool: { name: 'read', target: 'pm-relay/src/main/java/Transport.java' },
      }),
      journal(3, at(14, 2, 15), 'tool_result', { result: { bytes: 2048, failed: false } }),
      journal(4, at(14, 2, 20), 'tool_call', { tool: { name: 'bash', target: './mvnw test' } }),
      journal(5, at(14, 2, 58), 'tool_result', { result: { bytes: 4096, failed: true } }),
      journal(
        6,
        at(14, 3, 2),
        'file_changed',
        { path: 'pm-relay/src/main/java/Transport.java' },
        'runtime',
      ),
    ],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    resetChatStores();
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'plan',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
        openDecisionsCount: 0,
        selectedPlanId: 'fix-relay',
        selectedEpicId: 'relay-hardening',
        selectedTaskId: null,
      }),
    );

    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [
        {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          current_phase: 'execute',
          phase_state: 'running',
          tasks_done: 2,
          tasks_total: 3,
        },
      ],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue(mockActivity);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  /**
   * Puts the store on the plan's task level, whose own column holds the task's activity
   * (`plan-view-interaction.adoc#layout`).
   *
   * @param taskId the task the address opens
   */
  function openTaskLevelInStore(taskId = 'TASK-003'): void {
    window.history.replaceState({}, '', `/plans/fix-relay/tasks/${taskId}`);
    runtimeStore.update((state) => ({ ...state, currentRoute: 'task', selectedTaskId: taskId }));
  }

  /**
   * @returns the mock plan with a nested sub-workflow under the execute phase
   */
  function nestedPlan(): ProcessTree {
    return {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.envelope',
              title: 'execute.envelope',
              kind: 'tasks',
              state: 'running',
              run_count: 1,
              current_run: 1,
              duration_seconds: 360,
              sub_nodes: [
                {
                  node_id: 'execute.envelope.remediation',
                  title: 'remediation.ci-failure',
                  kind: 'sub_workflow',
                  state: 'planned',
                  run_count: 0,
                  current_run: 0,
                  duration_seconds: 0,
                  sub_nodes: [],
                  leaf_tasks: [],
                },
              ],
              leaf_tasks: [],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
  }

  it('renders the plan head on the object page with tokens', async () => {
    render(PlanView);

    // Wait for plan process to load
    expect(await screen.findByTestId('plan-title')).toHaveTextContent('fix-relay');
    expect(screen.getByTestId('plan-kind').querySelector('[data-kind="plan"]')).toBeInTheDocument();
    expect(screen.getByTestId('plan-id-chip')).toHaveTextContent('fix-relay');

    expect(screen.getByTestId('plan-phase')).toHaveTextContent('execute');
    expect(screen.getByTestId('plan-state')).toHaveTextContent('running');
    expect(screen.getByTestId('plan-pr-chip')).toHaveTextContent('PR #214');

    expect(screen.getByTestId('plan-tokens')).toHaveTextContent(/412 k/);
    // The tokens line is not mono as a whole: only its figure is, and the switch keeps the baseline.
    expect(screen.getByTestId('plan-tokens')).not.toHaveClass('mono');
    expect(screen.getByTestId('plan-tokens').querySelector('.tokens-value')).toHaveClass('mono');
    expect(
      ruleOf(stylesheetOf(path.resolve(__dirname, 'PlanView.svelte')), '.plan-tokens'),
    ).toMatch(/align-items:\s*baseline;/);
    expect(screen.getByTestId('tokens-toggle').className).toContain('btn--secondary');
  });

  it('draws tool names in the text colour with their weight kept (WR2-304)', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');

    const sheet = stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'));
    expect(ruleOf(sheet, '.tool-name')).toMatch(/color:\s*var\(--color-text-primary\);/);
    expect(ruleOf(sheet, '.tool-name')).toMatch(/font-weight:\s*600;/);
  });

  it('says pausing in the head when the runtime reports a pausing plan (WR2-008)', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      phase_state: 'pausing',
    });

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-state')).toHaveTextContent('pausing');
    expect(screen.getByTestId('plan-state')).not.toHaveTextContent('running');
  });

  it('folds the tokens and the change line behind one disclosure in the phone head', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      change: { files: 12, insertions: 340, deletions: 27, unplanned: 2 },
    });
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(PlanView);
      await screen.findByTestId('plan-title');

      const disclosure = screen.getByTestId('plan-head-disclosure');
      expect(disclosure).toHaveAttribute('aria-expanded', 'false');
      const controlled = document.getElementById(disclosure.getAttribute('aria-controls') ?? '');
      expect(controlled).not.toBeNull();
      expect(controlled?.id).toBe('plan-head-details');
      expect(controlled).toContainElement(screen.getByTestId('plan-tokens'));
      expect(controlled).toContainElement(screen.getByTestId('plan-change-size-row'));

      await fireEvent.click(disclosure);
      expect(disclosure).toHaveAttribute('aria-expanded', 'true');
      expect(controlled).toHaveClass('plan-head-details--open');

      const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'));
      const phone = blockOf(stylesheet, '@media (max-width: 767px)');
      expect(ruleOf(phone, '.plan-head-details:not(.plan-head-details--open)')).toMatch(
        /display:\s*none;/,
      );
      expect(ruleOf(phone, '.plan-tabstrip :global(.plan-head-disclosure)')).toMatch(
        /display:\s*inline-flex;/,
      );
      expect(ruleOf(stylesheet, '.plan-tabstrip :global(.plan-head-disclosure)')).toMatch(
        /display:\s*none;/,
      );
    } finally {
      window.matchMedia = original;
    }
  });

  it('keeps the plan chips on one line and the action bar to its primary and overflow at the phone width', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({ state: 'running' } as never);
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByTestId('plan-id-chip')).toBeInTheDocument();
      expect(screen.getByTestId('plan-pr-chip')).toBeInTheDocument();
      const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'));
      expect(ruleOf(stylesheet, '.plan-id-chip')).toMatch(/white-space:\s*nowrap;/);
      expect(ruleOf(stylesheet, '.plan-pr-chip')).toMatch(/white-space:\s*nowrap;/);

      const bar = await screen.findByTestId('action-bar');
      expect(await within(bar).findByTestId('action-pause')).toBeInTheDocument();
      expect(within(bar).queryByTestId('action-chat')).toBeNull();
      expect(within(bar).getByTestId('action-bar-overflow')).toBeInTheDocument();
      await fireEvent.click(within(bar).getByTestId('action-bar-overflow'));
      const menu = await screen.findByRole('menu');
      expect(menu).toHaveTextContent('Chat');
    } finally {
      window.matchMedia = original;
    }
  });

  it('pins the German label of the phone head disclosure', () => {
    expect(loadMessages('de')['plan.view.head_fold']).toBe('Tokens und Änderung');
  });

  it('gives the task page’s tree column the width a node needs on one line', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'));
    const rule = ruleOf(stylesheet, ".plan-panel-host[data-layout='side'] .plan-tree-panel");
    expect(rule).toMatch(/flex:\s*0\s+1\s+420px;/);
    expect(rule).toMatch(/min-width:\s*320px;/);
  });

  it('shows the phase icon on the phase label and the process-tree phase header', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      current_phase: 'refine',
    });

    render(PlanView);

    const label = await screen.findByTestId('plan-phase');
    expect(label).toHaveTextContent('refine');
    expect(label.querySelector('.workflow-icon')?.getAttribute('style')).toContain(
      workflowIconUrl('phase.refine'),
    );
    expect(
      screen.getByTestId('node-execute').querySelector('.workflow-icon')?.getAttribute('style'),
    ).toContain(workflowIconUrl('phase.execute'));
  });

  it('renders process nodes on the flow rail with the count of their tasks, and the tasks on the outline', async () => {
    render(PlanView);

    expect(await screen.findByTestId('node-init')).toBeInTheDocument();
    expect(screen.getByTestId('node-execute')).toBeInTheDocument();
    expect(screen.getByTestId('node-finalize')).toBeInTheDocument();
    expect(screen.getByTestId('node-tasks-execute')).toHaveTextContent('1');
    expect(screen.queryByTestId('task-TASK-003')).toBeNull();

    await fireEvent.click(
      within(screen.getByTestId('plan-process-switch')).getByRole('radio', { name: 'Outline' }),
    );
    const taskRow = await screen.findByTestId('task-TASK-003');
    expect(taskRow).toBeInTheDocument();
    expect(taskRow).toHaveTextContent('TASK-003');
    expect(taskRow).toHaveTextContent('implement');
    expect(taskRow).toHaveTextContent('claude sonnet');
  });

  it('renders worker task activity inspector and off-track alert banner', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 15, 15));
    openTaskLevelInStore();
    render(PlanView);

    expect(await screen.findByTestId('task-column')).toBeInTheDocument();
    expect(screen.getByTestId('off-track-alert')).toHaveTextContent(/off track: repeating/);

    // Six entries, four rows: a result stands on the row of its call.
    const entries = screen.getAllByTestId('activity-entry');
    expect(entries).toHaveLength(4);
    const days = screen.getAllByTestId('activity-day');
    expect(days).toHaveLength(1);
    expect(days[0]).toHaveTextContent('today');
    expect(entries[0]).toHaveTextContent('14:02:11');
    expect(entries[0]).toHaveTextContent('Reading the relay transport');
    expect(entries[1]).toHaveTextContent('read');
    expect(entries[1]).toHaveTextContent('2 KB');
    expect(entries[2]).toHaveTextContent('failed · 4 KB');
    expect(entries[3]).toHaveTextContent('Transport.java');
  });

  it('opens a day above the first activity row of each day the wire dates', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 15, 12));
    const today = new Date();
    const dayAt = (daysAgo: number, hour: number): string =>
      new Date(
        today.getFullYear(),
        today.getMonth(),
        today.getDate() - daysAgo,
        hour,
      ).toISOString();
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      entries: [
        journal(1, '2025-09-01T09:00:00Z', 'text', { text: 'last year' }),
        // The same day and month in two years: each opens its own header.
        journal(2, '2026-09-01T09:00:00Z', 'text', { text: 'this year' }),
        journal(3, dayAt(1, 9), 'text', { text: 'yesterday' }),
        journal(4, dayAt(0, 10), 'text', { text: 'first today' }),
        journal(5, dayAt(0, 11), 'text', { text: 'later today' }),
      ],
    });

    openTaskLevelInStore();
    render(PlanView);

    await screen.findByTestId('task-column');
    const days = await screen.findAllByTestId('activity-day');
    expect(days.map((node) => node.textContent)).toEqual([
      days[0]?.textContent,
      days[0]?.textContent,
      'yesterday',
      'today',
    ]);
    expect(days[0]?.textContent).toMatch(/Sep/);
  });

  it('keeps one day header across a row whose time is no instant', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 15, 15));
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      entries: [
        journal(1, at(14, 5), 'text', { text: 'dated' }),
        journal(2, '', 'text', { text: 'the runtime dates this row not at all' }),
        journal(3, at(14, 6), 'text', { text: 'dated again' }),
      ],
    });

    openTaskLevelInStore();
    render(PlanView);

    await screen.findByTestId('task-column');
    expect(await screen.findAllByTestId('activity-day')).toHaveLength(1);
    expect(activityRowTexts().map((row) => row[0])).toEqual(['14:05:00', '', '14:06:00']);
  });

  it('opens a new day above a streamed entry that was recorded after midnight', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 15, 21, 0, 0));
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      entries: [journal(1, at(20, 0), 'text', { text: 'the snapshot, read before midnight' })],
    });
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockImplementation(
      (_planId: string, _taskId: string, callback) => {
        onEvent = callback;
        return () => {};
      },
    );

    openTaskLevelInStore();
    render(PlanView);

    await screen.findByTestId('task-column');
    await waitFor(() => expect(onEvent).toBeDefined());
    vi.setSystemTime(new Date(2026, 9, 16, 0, 30, 0));
    onEvent?.(
      'activity',
      journal(2, new Date(2026, 9, 16, 0, 29, 0).toISOString(), 'text', {
        text: 'arrived after midnight',
      }),
    );

    await waitFor(() => expect(screen.getAllByTestId('activity-entry')).toHaveLength(2));

    // Two days: the clock the headers are measured at moved with the arrival.
    const days = screen.getAllByTestId('activity-day');
    expect(days.map((node) => node.textContent)).toEqual(['yesterday', 'today']);
  });

  it('prints a time that is no instant as it came, without control sequences', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 15, 12));
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      entries: [journal(1, '\u001b[31msoon', 'text', { text: 'a time that is no instant' })],
    });

    openTaskLevelInStore();
    render(PlanView);

    await screen.findByTestId('task-column');
    const rows = await screen.findAllByTestId('activity-entry');
    expect(rows[0]).toHaveTextContent('a time that is no instant');
    expect(rows[0]?.querySelector('.entry-time')?.textContent).toBe('soon');
    expect(screen.queryAllByTestId('activity-day')).toHaveLength(0);
  });

  it('appends the entries of the activity stream and ignores what is no entry', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockImplementation(
      (_planId, _taskId, callback) => {
        onEvent = callback;
        return () => {};
      },
    );

    openTaskLevelInStore();
    render(PlanView);
    await screen.findByTestId('task-column');
    await waitFor(() => expect(onEvent).toBeDefined());

    // The event carries the entry as its payload, beside the envelope's own members.
    onEvent?.('activity', {
      event: 'activity',
      scope: { plan_id: 'fix-relay', project_id: 'pm-mcp-clients' },
      ...journal(7, at(14, 4, 0), 'text', { text: 'Live output' }),
    });
    // An entry the first read already delivered is not drawn twice.
    onEvent?.('activity', journal(7, at(14, 4, 0), 'text', { text: 'Live output' }));
    onEvent?.('activity', 'no entry');
    onEvent?.('activity', null);
    // The event name the stream no longer uses carries no entry.
    onEvent?.('task.activity', journal(8, at(14, 4, 1), 'text', { text: 'old event name' }));
    onEvent?.('other.event', journal(10, at(14, 4, 3), 'text', { text: 'not activity' }));
    // The wrapped form is not unwrapped: it reads as an entry of no kind the client knows.
    onEvent?.('activity', {
      plan_id: 'fix-relay',
      task_id: 'TASK-003',
      entry: journal(9, at(14, 4, 2), 'text', { text: 'wrapped entry' }),
    });

    await waitFor(() => expect(screen.getAllByTestId('activity-entry')).toHaveLength(6));
    expect(screen.getAllByTestId('activity-entry')[4]).toHaveTextContent('Live output');
    expect(activityRowTexts()[5]).toEqual(['', 'other', '']);
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent('old event name');
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent('wrapped entry');
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent('not activity');
  });

  it('renders pruned nodes in not-in-plan section for land lane plans', async () => {
    const prunedPlan: ProcessTree = {
      ...mockPlan,
      plan_id: 'docs-typo',
      title: 'docs-typo',
      nodes: [
        {
          node_id: 'init',
          title: 'init',
          kind: 'phase',
          state: 'done',
          run_count: 1,
          current_run: 1,
          duration_seconds: 60,
          sub_nodes: [],
          leaf_tasks: [],
        },
        {
          node_id: 'refine',
          title: 'refine',
          kind: 'phase',
          state: 'not_in_plan',
          prune_reason: 'other_lane',
          run_count: 0,
          current_run: 0,
          duration_seconds: 0,
          sub_nodes: [],
          leaf_tasks: [],
        },
        {
          node_id: 'outline',
          title: 'outline',
          kind: 'phase',
          state: 'not_in_plan',
          prune_reason: 'other_lane',
          run_count: 0,
          current_run: 0,
          duration_seconds: 0,
          sub_nodes: [],
          leaf_tasks: [],
        },
      ],
    };

    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(prunedPlan);
    render(PlanView);

    const prunedBox = await screen.findByTestId('not-in-plan-box');
    // The reason reaches the screen as its catalogue word, never as the raw wire value.
    expect(prunedBox).toHaveTextContent(
      'not in this plan: refine, outline (the planning lane this plan did not take)',
    );
    expect(prunedBox).not.toHaveTextContent('other_lane');

    // A part left out of the plan can be selected and shows its reason (Settle first).
    await fireEvent.click(screen.getByTestId('pruned-node-outline'));
    const narrative = await screen.findByTestId('node-narrative');
    expect(narrative).toHaveTextContent('outline');
    expect(narrative).toHaveTextContent('not in this plan');
    expect(narrative).toHaveTextContent('Left out because');
    expect(narrative).toHaveTextContent('the planning lane this plan did not take');
    expect(screen.getByTestId('pruned-node-outline')).toHaveAttribute('aria-pressed', 'true');
  });

  it('does not render an in-page back button (D3)', async () => {
    openPlanView('fix-relay');

    render(PlanView);

    await screen.findByTestId('plan-title');
    expect(screen.queryByTestId('back-btn')).not.toBeInTheDocument();
  });

  it('renders WorkListColumn beside the plan on wide viewports (D4)', async () => {
    render(PlanView);

    await screen.findByTestId('plan-title');
    expect(screen.getByTestId('work-list-column')).toBeInTheDocument();
  });

  it('carries Up in the plan’s column where the window shows it alone, once (D3, WR2-054)', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');
    // The column engine measures its own container: at this width the window has room for the
    // object column only, so the work list and its Up are not rendered.
    reportBox(screen.getByTestId('triage-page'), 700, 800);

    const holder = await screen.findByTestId('plan-view-up');

    expect(holder.querySelector('[data-testid="up-link"]')).toHaveAttribute(
      'href',
      '/epics/relay-hardening',
    );
    expect(holder).toHaveTextContent('relay-hardening');
    expect(screen.getAllByTestId('up-link')).toHaveLength(1);
    expect(screen.queryByTestId('work-list-column')).toBeNull();
    expect(screen.getByTestId('triage-detail')).toContainElement(holder);
  });

  it('carries Up once above 1023 px, in the work list column (D3)', async () => {
    render(PlanView);

    await screen.findByTestId('plan-title');
    await waitFor(() => expect(screen.getAllByTestId('up-link')).toHaveLength(1));

    expect(screen.queryByTestId('plan-view-up')).toBeNull();
    expect(screen.getByTestId('up-link')).toHaveAttribute('href', '/epics/relay-hardening');
  });

  it('carries Up in the error state at 1023 px and below (D3)', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 1023px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(
        Object.assign(new Error('scope_not_found'), { status: 404 }),
      );
      // L3-3: the stale selection is never the Up's project; the unscoped ended work is.
      runtimeStore.update((s) => ({ ...s, selectedProjectId: 'pm-mcp-clients' }));

      render(PlanView);

      await screen.findByTestId('plan-error');
      const holder = screen.getByTestId('plan-view-up');
      expect(holder.querySelector('[data-testid="up-link"]')).toHaveAttribute('href', '/overview');
    } finally {
      window.matchMedia = original;
    }
  });

  it('links to the process designer of the plan’s project', async () => {
    render(PlanView);

    await screen.findByTestId('plan-title');
    expect(screen.getByTestId('design-process-link')).toHaveAttribute(
      'href',
      '/designer?project=pm-mcp-clients',
    );
  });

  it('puts the designer link last in the row of the plan’s acts, not among the head links', async () => {
    render(PlanView);

    await screen.findByTestId('plan-title');
    const acts = document.querySelector('.plan-acts');
    expect(acts?.lastElementChild).toBe(screen.getByTestId('design-process-link'));
    expect(document.querySelector('.plan-head-links')).not.toContainElement(
      screen.getByTestId('design-process-link'),
    );
  });

  it('discloses the token breakdown by phase and role with raw components', async () => {
    const planWithBreakdown: ProcessTree = {
      ...mockPlan,
      tokens_so_far: {
        ...mockPlan.tokens_so_far,
        floor: true,
        tasks_total: 17,
        tasks_measured: 15,
        by_phase: [
          {
            name: 'execute',
            total: 380000,
            input: 350000,
            output: 30000,
            unmeasured: 2,
            floor: true,
            components: {
              input: 350000,
              cache_read: 20000,
              cache_write: 5000,
              output: 30000,
              reasoning: 2000,
            },
          },
        ],
        by_role: [
          {
            name: 'implement',
            total: 380000,
            input: 350000,
            output: 30000,
            unmeasured: 2,
            floor: true,
          },
        ],
      },
    };
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithBreakdown);

    render(PlanView);
    await screen.findByTestId('plan-title');

    // The line carries the floor and the catalogue-formatted coverage.
    expect(screen.getByTestId('plan-tokens')).toHaveTextContent(/≥ 380 k/);
    expect(screen.getByTestId('plan-tokens')).toHaveTextContent('2 of 17 tasks not measured');

    const toggle = screen.getByTestId('tokens-toggle');
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    await fireEvent.click(toggle);

    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    const breakdown = screen.getByTestId('token-breakdown');
    expect(breakdown).toHaveTextContent('By phase');
    expect(breakdown).toHaveTextContent('By role');

    const phaseRow = screen.getByTestId('token-phase-execute');
    expect(phaseRow).toHaveTextContent('350 k');
    expect(phaseRow).toHaveTextContent('25 k');
    expect(phaseRow).toHaveTextContent('30 k');
    expect(phaseRow).toHaveTextContent('380 k');

    const roleRow = screen.getByTestId('token-role-implement');
    expect(roleRow).toHaveTextContent('350 k');
    expect(roleRow).toHaveTextContent('380 k');
    // The row reports no components, so the cached cell says so rather than showing zero.
    expect(roleRow).toHaveTextContent('—');
  });

  it('reads the token breakdown of an ended plan from its completion report', async () => {
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue({
      plan_id: 'fix-relay',
      token_usage: {
        by_phase: [
          {
            name: 'execute',
            total: 380000,
            input: 350000,
            output: 30000,
            unmeasured: 0,
            floor: false,
            components: {
              input: 350000,
              cache_read: 20000,
              cache_write: 5000,
              output: 30000,
              reasoning: 2000,
            },
          },
        ],
        by_role: [
          {
            name: 'implement',
            total: 380000,
            input: 350000,
            output: 30000,
            unmeasured: 0,
            floor: false,
          },
        ],
      },
    } as unknown as PlanCompletionReport);
    runtimeStore.update((s) => ({
      ...s,
      selectedPlanEnded: { plan_id: 'fix-relay', outcome: 'merged' },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    await fireEvent.click(screen.getByTestId('tokens-toggle'));

    const phaseRow = await screen.findByTestId('token-phase-execute');
    expect(phaseRow).toHaveTextContent('25 k');
    expect(screen.getByTestId('token-role-implement')).toHaveTextContent('380 k');
    expect(apiClient.getPlanCompletion).toHaveBeenCalledWith('fix-relay');
  });

  it('shows an ended plan as it ended and links to its completion report', async () => {
    runtimeStore.update((s) => ({
      ...s,
      selectedPlanEnded: {
        plan_id: 'fix-relay',
        outcome: 'merged',
        reason: 'the fallback held',
        ended_at: '2026-10-16T11:20:00Z',
      },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    const banner = screen.getByTestId('plan-ended');
    const endedAt = formatTime('2026-10-16T11:20:00Z', 'short', 'en');
    expect(banner).toHaveTextContent('The plan has ended: merged');
    expect(banner).toHaveTextContent(`ended ${endedAt}`);
    expect(banner).toHaveTextContent('Reason: the fallback held');
    expect(screen.getByTestId('plan-tokens')).not.toHaveTextContent('tokens so far');

    expect(screen.getByTestId('completion-report-link')).toHaveTextContent('Completion report');
    expect(screen.getByTestId('completion-report-link')).toHaveAttribute(
      'href',
      '/plans/fix-relay?mode=ended&open=completion-report:fix-relay',
    );
  });

  it('selects the node that holds the running task on initial load', async () => {
    // The running task sits in a *planned* node, beside a node that runs without a running task:
    // the first rule of the fallback names the task's node, not the running one.
    const planWithMultipleTasks: ProcessTree = {
      ...mockPlan,
      nodes: [
        {
          node_id: 'phase-1',
          title: 'phase-1',
          kind: 'phase',
          state: 'planned',
          run_count: 1,
          current_run: 1,
          duration_seconds: 60,
          sub_nodes: [],
          leaf_tasks: [
            {
              task_id: 'TASK-001',
              role: 'setup',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'running',
              duration_seconds: 60,
              tokens_so_far: 1000,
            },
          ],
        },
        {
          node_id: 'phase-2',
          title: 'phase-2',
          kind: 'phase',
          state: 'running',
          run_count: 1,
          current_run: 1,
          duration_seconds: 120,
          sub_nodes: [],
          leaf_tasks: [
            {
              task_id: 'TASK-002',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'done',
              duration_seconds: 120,
              tokens_so_far: 5000,
            },
          ],
        },
      ],
    };

    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithMultipleTasks);
    render(PlanView);

    await screen.findByTestId('plan-title');
    // The plan's own page selects the part the process is at; a task is a level of its own, so no
    // worker activity is read here (`plan-view-interaction.adoc#layout`).
    expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('phase-1');
    expect(screen.getByTestId('select-node-phase-1')).toHaveAttribute('aria-current', 'true');
    expect(apiClient.getTaskActivity).not.toHaveBeenCalled();
  });

  it('marks the ancestor of the nested running task node in the rail on default load and after a refresh', async () => {
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    const nestedRunning: ProcessTree = {
      ...mockPlan,
      current_position_path: [],
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          state: 'planned',
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.land',
              title: 'execute.land',
              kind: 'tasks',
              state: 'running',
              run_count: 1,
              current_run: 1,
              duration_seconds: 120,
              sub_nodes: [],
              leaf_tasks: [
                {
                  task_id: 'TASK-009',
                  role: 'implement',
                  harness: 'claude',
                  model: 'sonnet',
                  attempt: 1,
                  status: 'running',
                  duration_seconds: 60,
                  tokens_so_far: 100,
                },
              ],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    const refreshedNested: ProcessTree = {
      ...nestedRunning,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          state: 'planned',
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.land',
              title: 'execute.land.refreshed',
              kind: 'tasks',
              state: 'running',
              run_count: 1,
              current_run: 1,
              duration_seconds: 120,
              sub_nodes: [],
              leaf_tasks: [
                {
                  task_id: 'TASK-009',
                  role: 'implement',
                  harness: 'claude',
                  model: 'sonnet',
                  attempt: 1,
                  status: 'running',
                  duration_seconds: 60,
                  tokens_so_far: 100,
                },
              ],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess')
      .mockResolvedValueOnce(nestedRunning)
      .mockResolvedValueOnce(refreshedNested);

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('execute.land');
    expect(screen.queryByTestId('flow-rail-path')).toBeNull();
    expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    expect(screen.queryByTestId('select-node-execute.land')).toBeNull();

    onEvent?.('phase.changed');
    await waitFor(() =>
      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent(
        'execute.land.refreshed',
      ),
    );
    expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    expect(screen.queryByTestId('flow-rail-path')).toBeNull();
  });

  it('keeps the ancestor of a changed fallback in the rail on a refresh', async () => {
    // The default load keeps the ancestor mark on the node the rail draws; a refresh that moves the
    // running task into a nested node keeps that same ancestor mark and names the nested node.
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    const nestedRunning: ProcessTree = {
      ...mockPlan,
      current_position_path: [],
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          state: 'planned',
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.land',
              title: 'execute.land',
              kind: 'tasks',
              state: 'running',
              run_count: 1,
              current_run: 1,
              duration_seconds: 120,
              sub_nodes: [],
              leaf_tasks: [
                {
                  task_id: 'TASK-009',
                  role: 'implement',
                  harness: 'claude',
                  model: 'sonnet',
                  attempt: 1,
                  status: 'running',
                  duration_seconds: 60,
                  tokens_so_far: 100,
                },
              ],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess')
      .mockResolvedValueOnce(mockPlan)
      .mockResolvedValue(nestedRunning);

    render(PlanView);
    await screen.findByTestId('plan-title');
    expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');

    onEvent?.('phase.changed');
    await waitFor(() =>
      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute.land'),
    );
    expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    expect(screen.queryByTestId('flow-rail-path')).toBeNull();
  });

  it('narrates a done phase without fetching task activity', async () => {
    render(PlanView);

    await screen.findByTestId('plan-title');
    expect(apiClient.getTaskActivity).not.toHaveBeenCalled();

    await fireEvent.click(screen.getByTestId('select-node-init'));

    const narrative = await screen.findByTestId('node-narrative');
    expect(narrative).toHaveTextContent('init');
    expect(screen.getByTestId('node-narrative-state')).toHaveTextContent('done');
    expect(screen.getByTestId('node-narrative-duration')).toHaveTextContent('2 min');
    expect(apiClient.getTaskActivity).not.toHaveBeenCalled();
  });

  it('renders the activity entries of a done leaf task', async () => {
    useOutlineView();
    const planWithDoneTask: ProcessTree = {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [
            {
              task_id: 'TASK-001',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'done',
              duration_seconds: 240,
              tokens_so_far: 22000,
              activity_link: '/api/v1/plans/fix-relay/tasks/TASK-001/activity',
            },
            mockPlan.nodes[1].leaf_tasks[0],
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithDoneTask);
    vi.spyOn(apiClient, 'getTaskActivity').mockImplementation(async (_planId, taskId) => ({
      ...mockActivity,
      task_id: taskId,
      entries:
        taskId === 'TASK-001'
          ? [
              journal(1, at(13, 40, 2), 'text', {
                text: 'The transport now reconnects with backoff.',
              }),
            ]
          : mockActivity.entries,
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');
    await fireEvent.click(screen.getByTestId('task-TASK-001'));

    await waitFor(() =>
      expect(screen.getByTestId('activity-feed')).toHaveTextContent(
        'The transport now reconnects with backoff.',
      ),
    );
    expect(screen.getByTestId('task-title')).toHaveTextContent('TASK-001');
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent(
      'Reading the relay transport',
    );
  });

  it('shows the empty feed for a done task whose explicit activity route is empty', async () => {
    useOutlineView();
    const planWithQuietTask: ProcessTree = {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [
            {
              task_id: 'TASK-002',
              role: 'module-tester',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'done',
              duration_seconds: 180,
              tokens_so_far: 15000,
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithQuietTask);
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      task_id: 'TASK-002',
      role: 'module-tester',
      entries: [],
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await fireEvent.click(screen.getByTestId('task-TASK-002'));

    const feed = await screen.findByTestId('activity-feed');
    expect(screen.getByTestId('task-title')).toHaveTextContent('TASK-002');
    expect(feed).toHaveTextContent('No activity recorded.');
    expect(feed).not.toHaveTextContent('No activity entries yet.');
    expect(screen.queryAllByTestId('activity-entry')).toHaveLength(0);
    expect(screen.queryByTestId('task-no-activity')).not.toBeInTheDocument();
  });

  it('shows the fallback empty state when a task activity request fails', async () => {
    useOutlineView();
    const planWithQuietTask: ProcessTree = {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [
            {
              task_id: 'TASK-002',
              role: 'module-tester',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'done',
              duration_seconds: 180,
              tokens_so_far: 15000,
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithQuietTask);
    vi.spyOn(apiClient, 'getTaskActivity').mockImplementation(async (_planId, taskId) => {
      if (taskId === 'TASK-002') {
        throw new Error('no activity route');
      }
      return mockActivity;
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await fireEvent.click(screen.getByTestId('task-TASK-002'));

    const empty = await screen.findByTestId('task-no-activity');
    expect(empty).toHaveTextContent('No activity recorded.');
    expect(screen.queryByTestId('plan-error')).not.toBeInTheDocument();
  });

  it('says that there is no such plan and leads to Running work instead of offering a retry', async () => {
    const process = vi
      .spyOn(apiClient, 'getPlanProcess')
      .mockRejectedValue(new Error('scope_not_found'));

    render(PlanView);

    const error = await screen.findByTestId('plan-error');
    expect(within(error).getByRole('heading')).toHaveTextContent('There is no such plan');
    expect(error).toHaveTextContent('Open the running work and choose a plan.');
    expect(error.querySelector('details')?.querySelector('code')).toHaveTextContent(
      'plan_not_found',
    );
    expect(screen.queryByRole('button', { name: 'Try again' })).toBeNull();
    await fireEvent.click(screen.getByRole('button', { name: 'Running work' }));
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(process).toHaveBeenCalledTimes(1);
  });

  it('leaves a plan that is gone while its page shows it, for its project, and says so', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return () => {};
    });
    window.history.replaceState({}, '', `/plans/${mockPlan.plan_id}`);
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: mockPlan.plan_id,
    }));
    const read = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
    render(PlanView);
    await screen.findByTestId('plan-title');

    read.mockRejectedValue(Object.assign(new Error('scope_not_found'), { status: 404 }));
    onEvent?.('project.work_ended', { project_id: 'pm-mcp-clients' });

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(get(runtimeStore).goneNotice).toBe(`${mockPlan.title} no longer exists.`);
    expect(window.location.search).toBe(`?project=${mockPlan.project.project_id}`);
  });

  it('leaves the page a person went to alone when the plan turns out to be gone afterwards', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return () => {};
    });
    window.history.replaceState({}, '', `/plans/${mockPlan.plan_id}`);
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: mockPlan.plan_id,
      goneNotice: null,
    }));
    const read = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
    const { unmount } = render(PlanView);
    await screen.findByTestId('plan-title');

    let refuse: (err: Error) => void = () => {};
    const late = new Promise<never>((_resolve, reject) => (refuse = reject));
    read.mockReturnValue(late);
    read.mockClear();
    onEvent?.('project.work_ended', { project_id: 'pm-mcp-clients' });
    await waitFor(() => expect(read).toHaveBeenCalled());
    navigateTo('decisions');
    unmount();
    refuse(Object.assign(new Error('scope_not_found'), { status: 404 }));
    await expect(late).rejects.toThrow('scope_not_found');
    await tick();

    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'decisions', goneNotice: null });
    expect(window.location.pathname).toBe('/decisions');
  });

  it('reads nothing for a view that is gone, so a late act never leaves the page a person went to', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return () => {};
    });
    window.history.replaceState({}, '', `/plans/${mockPlan.plan_id}`);
    runtimeStore.update((s) => ({
      ...s,
      currentRoute: 'plan',
      selectedPlanId: mockPlan.plan_id,
      goneNotice: null,
    }));
    const read = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
    const { unmount } = render(PlanView);
    await screen.findByTestId('plan-title');

    // The address still names the plan, as while an act of the view is on its way.
    unmount();
    read.mockClear();
    read.mockRejectedValue(Object.assign(new Error('scope_not_found'), { status: 404 }));
    onEvent?.('project.work_ended', { project_id: 'pm-mcp-clients' });
    await tick();
    await tick();

    expect(read).not.toHaveBeenCalled();
    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'plan', goneNotice: null });
  });

  it('keeps a nested not_in_plan node out of the tree and the narrative', async () => {
    const prunedTask = {
      task_id: 'TASK-900',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      status: 'done',
      duration_seconds: 60,
      tokens_so_far: 1000,
    };
    const planWithNestedPruned: ProcessTree = {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.pruned',
              title: 'removed step',
              kind: 'sub_workflow',
              state: 'not_in_plan',
              run_count: 0,
              current_run: 0,
              duration_seconds: 0,
              prune_reason: 'plan_default',
              sub_nodes: [],
              leaf_tasks: [prunedTask],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithNestedPruned);

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.queryByTestId('select-node-execute.pruned')).not.toBeInTheDocument();
    expect(screen.getByTestId('not-in-plan-box')).toHaveTextContent('removed step');
    expect(screen.getByTestId('not-in-plan-box')).toHaveTextContent(
      'a way of working this plan did not choose',
    );
    expect(screen.getByTestId('not-in-plan-box')).not.toHaveTextContent('plan_default');

    const narrative = await screen.findByTestId('node-narrative');
    expect(narrative).not.toHaveTextContent('removed step');
    expect(screen.queryByTestId('node-child-task-TASK-900')).not.toBeInTheDocument();
    expect(screen.queryByTestId('node-child-node-execute.pruned')).not.toBeInTheDocument();
  });

  it('shows every open wait of the current part on its own line (DR-05)', async () => {
    vi.spyOn(apiClient, 'getPlanResource').mockResolvedValue({
      plan_id: 'fix-relay',
      time: {
        as_of: '2026-10-16T14:49:00Z',
        now: {
          node_id: 'execute',
          entered_at: '2026-10-16T14:40:00Z',
          unmeasured: false,
          waits: [
            {
              group: 'external',
              reason: 'ci',
              since: '2026-10-16T14:02:00Z',
              expected_seconds: 900,
              last_change: '2026-10-16T14:02:00Z',
              subject: { kind: 'pr', label: 'CI of #214' },
            },
            {
              group: 'external',
              reason: 'review_bot_window',
              since: '2026-10-16T14:10:00Z',
              expected_seconds: 600,
              subject: { kind: 'reviewer', label: 'CodeRabbit' },
            },
          ],
        },
      },
    });
    render(PlanView);
    await screen.findByTestId('plan-title');

    const waits = await screen.findByTestId('node-waits');
    expect(waits.querySelectorAll('.node-wait')).toHaveLength(2);
    expect(screen.getByTestId('node-wait-0')).toHaveTextContent('CI of #214');
    expect(screen.getByTestId('node-wait-1')).toHaveTextContent('reviewer CodeRabbit');
  });

  it('refreshes its waits on plan.wait_changed and advances an open wait with the clock', async () => {
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] });
    vi.setSystemTime(new Date('2026-10-16T14:49:00Z'));
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    const resource = (asOf: string, waits: OpenWait[]) => ({
      plan_id: 'fix-relay',
      time: {
        as_of: asOf,
        now: { node_id: 'execute', entered_at: asOf, unmeasured: false, waits },
      },
    });
    const wait: OpenWait = {
      group: 'external',
      reason: 'ci',
      since: '2026-10-16T14:02:00Z',
      expected_seconds: 900,
      last_change: '2026-10-16T14:02:00Z',
      subject: { kind: 'pr', label: 'CI of #214' },
    };
    const refreshedWait: OpenWait = {
      ...wait,
      subject: { kind: 'pr', label: 'CI of #215' },
    };
    const readResource = vi
      .spyOn(apiClient, 'getPlanResource')
      .mockResolvedValueOnce(resource('2026-10-16T14:49:00Z', [wait]))
      .mockResolvedValueOnce(resource('2026-10-16T14:49:00Z', [refreshedWait]))
      .mockResolvedValueOnce(resource('2026-10-16T15:04:00Z', []));
    render(PlanView);
    await screen.findByTestId('plan-title');

    await waitFor(() =>
      expect(screen.getByTestId('node-wait-open-0')).toHaveTextContent('Open for: 47 min'),
    );
    vi.setSystemTime(new Date('2026-10-16T15:19:00Z'));
    await vi.advanceTimersByTimeAsync(30_000);
    await waitFor(() =>
      expect(screen.getByTestId('node-wait-open-0')).toHaveTextContent('Open for: 1 h 17 min'),
    );

    onEvent?.('plan.wait_changed', { plan_id: 'fix-relay' });
    await waitFor(() => expect(readResource).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(screen.getByTestId('node-wait-0')).toHaveTextContent('CI of #215'));
    expect(screen.getByTestId('node-wait-open-0')).toHaveTextContent('Open for: 1 h 17 min');

    onEvent?.('plan.wait_changed', { plan_id: 'fix-relay' });
    await waitFor(() => expect(readResource).toHaveBeenCalledTimes(3));
    await waitFor(() => expect(screen.queryByTestId('node-waits')).not.toBeInTheDocument());
  });

  it('labels the role of an open task as the one who asked it (WR2-320)', async () => {
    openTaskLevelInStore('TASK-003');
    render(PlanView);
    await screen.findByTestId('task-column');

    expect(screen.getByTestId('task-role')).toHaveTextContent('asked by implement');
  });

  it('shows a refused act below the head, not inside the row of acts (WR2-277)', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      state: 'running',
      actions: [{ action: 'pause', available: true }],
    } as never);
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);
    vi.spyOn(apiClient, 'applyPlanAction').mockRejectedValue(new ClientError('timeout'));
    render(PlanView);
    await screen.findByTestId('plan-title');

    await fireEvent.click(await screen.findByTestId('action-pause'));
    await fireEvent.click(screen.getByTestId('pause-confirm'));

    const failure = await screen.findByTestId('plan-control-failure');
    expect(failure).toHaveTextContent('The action did not go through');
    expect(document.querySelector('.plan-acts')).not.toContainElement(failure);
    expect(screen.queryByTestId('control-failure')).not.toBeInTheDocument();
  });

  it('keeps the selection when a row of the outline collapses', async () => {
    useOutlineView();
    render(PlanView);
    await screen.findByTestId('plan-title');

    const row = screen.getByTestId('select-node-execute');
    expect(row).toHaveAttribute('aria-expanded', 'true');
    expect(row).toHaveAttribute('aria-current', 'true');
    const narrativeBefore = screen.getByTestId('node-narrative').textContent;

    await fireEvent.keyDown(row, { key: 'ArrowLeft' });

    expect(row).toHaveAttribute('aria-expanded', 'false');
    expect(row).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('node-narrative').textContent).toBe(narrativeBefore);
  });

  it('keeps a node selection across a refresh and falls back when it disappears', async () => {
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await fireEvent.click(screen.getByTestId('select-node-init'));
    expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('init');

    onEvent?.('phase.changed');
    await waitFor(() =>
      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('init'),
    );

    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      nodes: mockPlan.nodes.filter((node) => node.node_id !== 'init'),
    });
    onEvent?.('phase.changed');

    // The fallback is the part that holds the running task, and the address names it too.
    await waitFor(() =>
      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute'),
    );
    expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
  });

  describe('the node the address names when the selection falls back', () => {
    /** @returns the `node=` the address bar names, or `null` */
    function nodeInAddress(): string | null {
      return new URLSearchParams(window.location.search).get('node');
    }

    it('moves the node of the store and the address to the part the fallback selects', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      openPlanView('fix-relay');

      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-init'));
      expect(get(runtimeStore).phaseNode).toBe('init');
      expect(nodeInAddress()).toBe('init');

      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: mockPlan.nodes.filter((node) => node.node_id !== 'init'),
      });
      onEvent?.('phase.changed');

      // The part that disappeared gave way to the one that holds the running task, in the store,
      // in the memory and in the address (`plan-view-interaction.adoc#defaults`).
      await waitFor(() => expect(get(runtimeStore).phaseNode).toBe('execute'));
      expect(get(runtimeStore).rememberedNode).toEqual({ planId: 'fix-relay', nodeId: 'execute' });
      expect(nodeInAddress()).toBe('execute');
    });

    it('names the node the fallback selects in the store and the address', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      const idle: ProcessTree = {
        ...mockPlan,
        nodes: [
          mockPlan.nodes[0],
          { ...mockPlan.nodes[1], state: 'planned', leaf_tasks: [] },
          mockPlan.nodes[2],
        ],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(idle);
      openPlanView('fix-relay');

      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-finalize'));
      expect(nodeInAddress()).toBe('finalize');

      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...idle,
        nodes: idle.nodes.filter((node) => node.node_id !== 'finalize'),
      });
      onEvent?.('phase.changed');

      await waitFor(() => expect(get(runtimeStore).phaseNode).toBe('init'));
      expect(get(runtimeStore).rememberedNode).toEqual({ planId: 'fix-relay', nodeId: 'init' });
      expect(nodeInAddress()).toBe('init');
    });

    it('moves an addressed node the tree does not show to the part the fallback selects', async () => {
      openPlanView('fix-relay');
      window.history.replaceState({}, '', '/plans/fix-relay?node=gone');
      runtimeStore.update((s) => ({ ...s, phaseNode: 'gone' }));

      render(PlanView);
      await screen.findByTestId('plan-title');

      await waitFor(() => expect(get(runtimeStore).phaseNode).toBe('execute'));
      expect(nodeInAddress()).toBe('execute');
    });
  });

  it('selects the first visible node when no task is running', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          state: 'planned',
          leaf_tasks: [],
        },
        mockPlan.nodes[2],
      ],
    });

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('init');
    expect(apiClient.getTaskActivity).not.toHaveBeenCalled();
  });

  it('keeps the newest activity when an older task load resolves late', async () => {
    useOutlineView();
    const planWithTwoTasks: ProcessTree = {
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [
            {
              task_id: 'TASK-001',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'done',
              duration_seconds: 240,
              tokens_so_far: 22000,
            },
            mockPlan.nodes[1].leaf_tasks[0],
          ],
        },
        mockPlan.nodes[2],
      ],
    };
    const pending = new Map<string, (activity: TaskActivity) => void>();
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithTwoTasks);
    vi.spyOn(apiClient, 'getTaskActivity').mockImplementation(
      (_planId, taskId) =>
        new Promise<TaskActivity>((resolve) => {
          pending.set(taskId, resolve);
        }),
    );

    openTaskLevelInStore('TASK-003');
    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(pending.has('TASK-003')).toBe(true));

    await fireEvent.click(screen.getByTestId('task-TASK-001'));
    await waitFor(() => expect(pending.has('TASK-001')).toBe(true));

    pending.get('TASK-001')?.({
      ...mockActivity,
      task_id: 'TASK-001',
      entries: [journal(1, at(13, 40, 2), 'text', { text: 'Newer selection' })],
    });
    await waitFor(() =>
      expect(screen.getByTestId('activity-feed')).toHaveTextContent('Newer selection'),
    );

    pending.get('TASK-003')?.({
      ...mockActivity,
      task_id: 'TASK-003',
      entries: [journal(1, at(14, 0, 0), 'text', { text: 'Stale selection' })],
    });
    await Promise.resolve();

    expect(screen.getByTestId('activity-feed')).toHaveTextContent('Newer selection');
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent('Stale selection');
  });

  it('opens nested sub-workflows one step down and selects a nested node', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      nodes: [
        mockPlan.nodes[0],
        {
          ...mockPlan.nodes[1],
          leaf_tasks: [],
          sub_nodes: [
            {
              node_id: 'execute.envelope',
              title: 'execute.envelope',
              kind: 'tasks',
              state: 'running',
              run_count: 1,
              current_run: 1,
              duration_seconds: 360,
              sub_nodes: [
                {
                  node_id: 'execute.envelope.remediation',
                  title: 'remediation.ci-failure',
                  kind: 'sub_workflow',
                  state: 'planned',
                  run_count: 0,
                  current_run: 0,
                  duration_seconds: 0,
                  sub_nodes: [],
                  leaf_tasks: [],
                },
              ],
              leaf_tasks: [],
            },
          ],
        },
        mockPlan.nodes[2],
      ],
    });

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.queryByTestId('node-execute.envelope')).toBeNull();
    await fireEvent.click(await screen.findByTestId('open-node-execute'));
    expect(await screen.findByTestId('node-execute.envelope')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('open-node-execute.envelope'));
    const nested = await screen.findByTestId('node-execute.envelope.remediation');
    expect(nested).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('select-node-execute.envelope.remediation'));

    expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('remediation.ci-failure');
    expect(screen.getByTestId('node-narrative-state')).toHaveTextContent('not reached');
  });

  it('makes the rail node a separately announced selection control', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');

    const select = screen.getByTestId('select-node-execute');

    expect(select.tagName).toBe('BUTTON');
    expect(select).toHaveAccessibleName(/execute/);
    expect(select.querySelector('button')).toBeNull();

    await fireEvent.click(select);

    expect(select).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('node-execute')).toHaveClass('flow-rail__node--selected');
  });

  describe('the rows of the tree', () => {
    /**
     * @param overrides the fields of the node that differ from a planned phase
     * @returns a process node of the tree
     */
    function nodeOf(
      overrides: Partial<ProcessTree['nodes'][number]>,
    ): ProcessTree['nodes'][number] {
      return {
        node_id: 'plan',
        title: 'plan',
        kind: 'phase',
        state: 'planned',
        run_count: 0,
        current_run: 0,
        duration_seconds: 0,
        sub_nodes: [],
        leaf_tasks: [],
        ...overrides,
      };
    }

    it('gives a leaf no way down, keeps its state glyph and gives a parent its Open', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.queryByTestId('open-node-init')).not.toBeInTheDocument();
      expect(screen.queryByTestId('open-node-finalize')).not.toBeInTheDocument();
      expect(
        screen.getByTestId('node-state-icon-init').querySelector('[data-icon="state.check"]'),
      ).toBeInTheDocument();
      expect(screen.getByTestId('open-node-execute')).toBeInTheDocument();
      expect(screen.getByTestId('node-state-icon-execute')).toBeInTheDocument();
    });

    it('draws the kind as an icon named by the kind word and shows no kind word', async () => {
      render(PlanView);
      await screen.findByTestId('plan-title');

      const row = screen.getByTestId('select-node-init');
      const kind = within(row).getByRole('img', { name: 'Phase' });
      expect(kind).toHaveAttribute('data-workflow-icon', 'phase.init');
      expect(row.textContent).not.toMatch(/phase/i);
      expect(screen.getByTestId('process-tree').textContent).not.toContain('↳');
    });

    it('shows a phase titled "phase execute" as "execute"', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: [{ ...mockPlan.nodes[1], title: 'phase execute' }],
      });

      render(PlanView);
      await screen.findByTestId('plan-title');

      const title = screen.getByTestId('select-node-execute').querySelector('.node-title');
      expect(title?.textContent).toBe('execute');
    });

    it('mutes a not-taken child and keeps its state word', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: [
          mockPlan.nodes[0],
          {
            ...mockPlan.nodes[1],
            sub_nodes: [
              nodeOf({
                node_id: 'execute.skipped',
                title: 'execute.skipped',
                kind: 'sub_workflow',
                state: 'not_taken',
              }),
            ],
          },
          mockPlan.nodes[2],
        ],
      });

      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(await screen.findByTestId('open-node-execute'));

      const child = await screen.findByTestId('node-execute.skipped');
      expect(child).toHaveClass('flow-rail__node--not_taken');
      expect(child).toHaveTextContent('not needed');
    });

    it('renders a sanity-check root with its title, state word and the neutral icon', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: [
          ...mockPlan.nodes.slice(0, 2),
          nodeOf({ node_id: 'sanity-check', title: 'sanity-check', kind: 'state' }),
          mockPlan.nodes[2],
        ],
      });

      render(PlanView);
      await screen.findByTestId('plan-title');

      const row = screen.getByTestId('select-node-sanity-check');
      expect(row.querySelector('.node-title')?.textContent).toBe('sanity-check');
      expect(row).toHaveTextContent('not reached');
      expect(row.querySelector('[data-workflow-icon]')).toHaveAttribute(
        'data-workflow-icon',
        'workflow.default',
      );
    });
  });

  describe('the process tab’s rail and outline', () => {
    const flowRailStyles = stylesheetOf(path.resolve(__dirname, '../components/FlowRail.svelte'));
    const outlineStyles = stylesheetOf(path.resolve(__dirname, '../components/OutlineTree.svelte'));

    it('draws the rail with each phase’s icon, glyph, word and duration and the list rule’s separator', async () => {
      render(PlanView);
      await screen.findByTestId('plan-title');

      const init = screen.getByTestId('node-init');
      expect(init).toHaveClass('list-row');
      expect(init).toHaveTextContent('init');
      expect(init).toHaveTextContent('done');
      expect(init.querySelector('.workflow-icon')).not.toBeNull();

      const execute = screen.getByTestId('node-execute');
      expect(execute).toHaveClass('flow-rail__node--running');
      expect(execute).toHaveTextContent('running');
      expect(execute).toHaveTextContent('25 min');
      expect(
        screen.getByTestId('node-state-icon-execute').querySelector('[data-icon="act.start"]'),
      ).not.toBeNull();
      expect(
        screen.getByTestId('node-state-icon-init').querySelector('[data-icon="state.check"]'),
      ).not.toBeNull();
      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    });

    it('paints the running bar with the running token and the done bar with success, never the brand colour', () => {
      expect(ruleOf(flowRailStyles, '.flow-rail__node--running')).toContain('var(--color-running)');
      expect(ruleOf(flowRailStyles, '.flow-rail__node--running')).not.toContain('--color-brand');
      expect(ruleOf(flowRailStyles, '.flow-rail__node--success')).toContain('var(--color-success)');
    });

    it('opens a sub-workflow one step down with the path and Back to, returns the focus to the opener and goes back one step on Escape', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(await screen.findByTestId('open-node-execute'));
      expect(await screen.findByTestId('node-execute.envelope')).toBeInTheDocument();
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');
      expect(screen.getByTestId('flow-rail-back')).toHaveTextContent('Back to fix-relay');
      expect(screen.getByTestId('select-node-execute.envelope')).toHaveFocus();

      await fireEvent.click(screen.getByTestId('open-node-execute.envelope'));
      expect(await screen.findByTestId('node-execute.envelope.remediation')).toBeInTheDocument();
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent(
        'fix-relay › execute › execute.envelope',
      );
      expect(screen.getByTestId('flow-rail-back')).toHaveTextContent('Back to execute');

      const remediation = screen.getByTestId('select-node-execute.envelope.remediation');
      remediation.focus();
      await fireEvent.keyDown(remediation, { key: 'Escape' });
      expect(await screen.findByTestId('node-execute.envelope')).toBeInTheDocument();
      expect(screen.queryByTestId('node-execute.envelope.remediation')).toBeNull();
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');
      expect(screen.getByTestId('select-node-execute.envelope')).toHaveFocus();

      await fireEvent.keyDown(screen.getByTestId('select-node-execute.envelope'), {
        key: 'ArrowLeft',
        altKey: true,
      });
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');

      await fireEvent.click(screen.getByTestId('flow-rail-back'));
      expect(await screen.findByTestId('node-execute')).toBeInTheDocument();
      expect(screen.queryByTestId('flow-rail-path')).toBeNull();
      expect(screen.getByTestId('select-node-execute')).toHaveFocus();
    });

    it('draws the outline as a tree with the state glyph and word on each row and the leaf tasks as treeitems with StatusLabel', async () => {
      useOutlineView();
      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
      const execute = screen.getByTestId('select-node-execute');
      expect(execute).toHaveAttribute('role', 'treeitem');
      expect(execute).toHaveAttribute('aria-level', '1');
      expect(execute).toHaveAttribute('aria-expanded', 'true');
      expect(execute).toHaveTextContent('execute');
      expect(execute).toHaveTextContent('running');
      expect(execute.querySelector('.list-row')).not.toBeNull();
      expect(
        screen.getByTestId('node-state-icon-execute').querySelector('[data-icon="act.start"]'),
      ).not.toBeNull();

      const task = screen.getByTestId('task-TASK-003');
      expect(task).toHaveAttribute('role', 'treeitem');
      expect(task).toHaveAttribute('aria-level', '2');
      expect(task.querySelector('.status-label')).not.toBeNull();
      expect(task.querySelector('.list-row')).not.toBeNull();
      expect(task).toHaveTextContent('TASK-003');
      expect(task).toHaveTextContent('running');
      expect(task).toHaveTextContent('off track: repeating');

      const tree = screen.getByTestId('process-tree');
      for (const element of Array.from(tree.querySelectorAll('[class]'))) {
        const classes = (element.getAttribute('class') ?? '').split(/\s+/);
        expect(classes.filter((name) => name === 'badge' || name.startsWith('badge--'))).toEqual(
          [],
        );
      }
    });

    it('opens a task level from the outline and marks its row as current', async () => {
      useOutlineView();
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(await screen.findByTestId('task-TASK-003'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('task'));
      expect(window.location.pathname).toBe('/plans/fix-relay/tasks/TASK-003');
      expect(await screen.findByTestId('task-column')).toBeInTheDocument();
      const row = await screen.findByTestId('task-TASK-003');
      expect(row).toHaveAttribute('aria-current', 'true');
    });

    it('switches the Process tab between Flow and Outline with the switch and with Alt+O, and remembers the choice', async () => {
      const user = userEvent.setup();
      render(PlanView);
      await screen.findByTestId('plan-title');

      const switchControl = screen.getByTestId('plan-process-switch');
      expect(within(switchControl).getByRole('radio', { name: 'Flow' })).toHaveAttribute(
        'aria-checked',
        'true',
      );
      expect(screen.getByTestId('flow-rail')).toBeInTheDocument();

      const railSelect = screen.getByTestId('select-node-execute');
      railSelect.focus();
      await user.keyboard('{Alt>}o{/Alt}');
      expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
      expect(window.localStorage.getItem('pm_flow_view')).toBe('outline');

      const outlineRow = screen.getByTestId('select-node-execute');
      outlineRow.focus();
      await user.keyboard('{Alt>}o{/Alt}');
      expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
      expect(window.localStorage.getItem('pm_flow_view')).toBe('flow');
    });

    it('opens the Process tab on Outline at the phone width with nothing stored', async () => {
      const original = window.matchMedia;
      window.matchMedia = vi.fn().mockImplementation((query: string) => ({
        matches: query === '(max-width: 767px)',
        media: query,
        addEventListener: () => {},
        removeEventListener: () => {},
      })) as unknown as typeof window.matchMedia;
      try {
        render(PlanView);
        await screen.findByTestId('plan-title');
        expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
        expect(screen.queryByTestId('flow-rail')).toBeNull();
      } finally {
        window.matchMedia = original;
      }
    });

    it('follows a width change to the phone default while no choice is stored', async () => {
      const listeners: Array<(event: { matches: boolean }) => void> = [];
      const original = window.matchMedia;
      window.matchMedia = vi.fn().mockImplementation((query: string) => ({
        matches: false,
        media: query,
        addEventListener: (_: string, listener: (event: { matches: boolean }) => void) =>
          listeners.push(listener),
        removeEventListener: () => {},
      })) as unknown as typeof window.matchMedia;
      try {
        render(PlanView);
        await screen.findByTestId('plan-title');
        expect(screen.getByTestId('flow-rail')).toBeInTheDocument();

        for (const listener of listeners) {
          listener({ matches: true });
        }

        await waitFor(() =>
          expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument(),
        );
        expect(screen.queryByTestId('flow-rail')).toBeNull();
      } finally {
        window.matchMedia = original;
      }
    });

    it('keeps the focus inside the process panel across repeated Alt+O presses', async () => {
      const user = userEvent.setup();
      render(PlanView);
      await screen.findByTestId('plan-title');

      const railSelect = screen.getByTestId('select-node-execute');
      railSelect.focus();
      await user.keyboard('{Alt>}o{/Alt}');
      expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
      expect(screen.getByTestId('process-tree')).toContainElement(
        document.activeElement as HTMLElement,
      );

      await user.keyboard('{Alt>}o{/Alt}');
      expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
    });

    it('resets the drill path when another plan opens in place', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      vi.spyOn(apiClient, 'getPlanProcess')
        .mockResolvedValueOnce(nestedPlan())
        .mockResolvedValue({ ...mockPlan, plan_id: 'other-plan', title: 'other-plan' });
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(await screen.findByTestId('open-node-execute'));
      expect(await screen.findByTestId('node-execute.envelope')).toBeInTheDocument();
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');

      runtimeStore.update((state) => ({ ...state, selectedPlanId: 'other-plan' }));
      await waitFor(() => expect(screen.getByTestId('plan-title')).toHaveTextContent('other-plan'));
      expect(screen.queryByTestId('flow-rail-path')).toBeNull();
      expect(screen.getByTestId('node-execute')).toBeInTheDocument();
      expect(onEvent).toBeDefined();
    });

    it('goes back one visible step when a refresh drops an intermediate drilled node', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(await screen.findByTestId('open-node-execute'));
      await screen.findByTestId('node-execute.envelope');
      await fireEvent.click(screen.getByTestId('open-node-execute.envelope'));
      await screen.findByTestId('node-execute.envelope.remediation');
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent(
        'fix-relay › execute › execute.envelope',
      );

      const withSibling = {
        ...mockPlan,
        nodes: [
          mockPlan.nodes[0],
          {
            ...mockPlan.nodes[1],
            leaf_tasks: [],
            sub_nodes: [
              {
                node_id: 'execute.other',
                title: 'execute.other',
                kind: 'tasks',
                state: 'planned',
                run_count: 0,
                current_run: 0,
                duration_seconds: 0,
                sub_nodes: [],
                leaf_tasks: [],
              },
            ],
          },
          mockPlan.nodes[2],
        ],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(withSibling);
      onEvent?.('activity.changed');
      await waitFor(() =>
        expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute'),
      );
      expect(screen.queryByTestId('node-execute.envelope.remediation')).toBeNull();
      expect(screen.getByTestId('node-execute.other')).toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('flow-rail-back'));
      expect(await screen.findByTestId('node-execute')).toBeInTheDocument();
      expect(screen.queryByTestId('flow-rail-path')).toBeNull();
      expect(screen.getByTestId('select-node-execute')).toHaveFocus();

      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
      onEvent?.('activity.changed');
      await waitFor(() => expect(screen.queryByTestId('node-execute.other')).toBeNull());
      expect(screen.queryByTestId('flow-rail-path')).toBeNull();
      expect(screen.getByTestId('node-execute')).toBeInTheDocument();
    });

    it('trims the drill path to the root when a level loses its last visible child', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(await screen.findByTestId('open-node-execute'));
      await screen.findByTestId('node-execute.envelope');
      expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');

      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlan);
      onEvent?.('activity.changed');
      await waitFor(() => expect(screen.queryByTestId('flow-rail-path')).toBeNull());
      expect(screen.getByTestId('node-execute')).toBeInTheDocument();
    });

    it('opens the Flow rail on the path of a nested addressed node', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      runtimeStore.update((state) => ({ ...state, phaseNode: 'execute/execute.envelope' }));
      window.history.replaceState({}, '', '/plans/fix-relay?node=execute/execute.envelope');
      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(await screen.findByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');
      expect(screen.getByTestId('select-node-execute.envelope')).toHaveAttribute(
        'aria-current',
        'true',
      );
    });

    it('keeps an explicit choice when the browser refuses storage', async () => {
      const listeners: Array<(event: { matches: boolean }) => void> = [];
      const original = window.matchMedia;
      window.matchMedia = vi.fn().mockImplementation((query: string) => ({
        matches: false,
        media: query,
        addEventListener: (_: string, listener: (event: { matches: boolean }) => void) =>
          listeners.push(listener),
        removeEventListener: () => {},
      })) as unknown as typeof window.matchMedia;
      const setItem = vi.spyOn(window.localStorage, 'setItem').mockImplementation(() => {
        throw new Error('storage blocked');
      });
      window.localStorage.clear();
      try {
        render(PlanView);
        await screen.findByTestId('plan-title');
        const switchControl = screen.getByTestId('plan-process-switch');
        await fireEvent.click(within(switchControl).getByRole('radio', { name: 'Outline' }));
        expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();

        for (const listener of listeners) listener({ matches: true });
        for (const listener of listeners) listener({ matches: false });
        await tick();

        expect(setItem).toHaveBeenCalled();
        expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
        expect(screen.queryByTestId('flow-rail')).toBeNull();
      } finally {
        setItem.mockRestore();
        window.matchMedia = original;
        window.localStorage.clear();
      }
    });

    it('switches the view on Alt+O over a rail node that opens one step down, without drilling into it', async () => {
      const user = userEvent.setup();
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(nestedPlan());
      render(PlanView);
      await screen.findByTestId('plan-title');

      const railSelect = screen.getByTestId('select-node-execute');
      railSelect.focus();
      await user.keyboard('{Alt>}o{/Alt}');

      expect(screen.getByRole('tree', { name: 'Process Tree' })).toBeInTheDocument();
      expect(screen.queryByTestId('node-execute.envelope')).toBeNull();

      const outlineRow = screen.getByTestId('select-node-execute');
      outlineRow.focus();
      await user.keyboard('{Alt>}o{/Alt}');
      expect(screen.getByTestId('node-execute')).toBeInTheDocument();
      expect(screen.queryByTestId('node-execute.envelope')).toBeNull();
    });

    it('hovers an outline row with the subtle ground, never the raised one', () => {
      expect(ruleOf(outlineStyles, '.outline-tree__row:hover')).toMatch(
        /background-color:\s*var\(--color-bg-subtle\);/,
      );
      expect(ruleOf(outlineStyles, '.outline-tree__row:hover')).not.toContain(
        '--color-bg-subtle-hover',
      );
    });

    it('clips no row content and no focus ring on the rail', () => {
      expect(ruleOf(flowRailStyles, '.flow-rail__node')).not.toMatch(/overflow:\s*hidden/);
    });

    it('walks every ancestor of a rail node up to the page and clips no focus ring on any that scrolls or clips', async () => {
      const ringWidth = 4;
      const tokensCss = fs.readFileSync(
        path.resolve(__dirname, '../../styles/tokens.css'),
        'utf-8',
      );
      const spacing: Record<string, number> = {};
      for (const match of tokensCss.matchAll(/(--space-\d+)\s*:\s*([\d.]+)rem/g)) {
        spacing[match[1]] = Number.parseFloat(match[2]) * 16;
      }
      const rules = [
        ...styleRulesOf(stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'))),
        ...styleRulesOf(stylesheetOf(path.resolve(__dirname, '../components/FlowRail.svelte'))),
      ];
      const matchesCompound = (compound: string, element: Element): boolean => {
        const names = Array.from(compound.matchAll(/\.([A-Za-z0-9_-]+)/g)).map((match) => match[1]);
        return names.length > 0 && names.every((name) => element.classList.contains(name));
      };
      const declarationsFor = (element: Element): Record<string, string> => {
        const found: Record<string, string> = {};
        for (const rule of rules) {
          for (const part of rule.selector.split(',')) {
            const compounds = part.trim().split(/\s+/).filter(Boolean);
            if (compounds.length === 0 || !matchesCompound(compounds.at(-1) ?? '', element))
              continue;
            let cursor: Element | null = element.parentElement;
            let matched = true;
            for (let index = compounds.length - 2; index >= 0; index -= 1) {
              let ancestorMatched = false;
              while (cursor) {
                if (matchesCompound(compounds[index], cursor)) {
                  ancestorMatched = true;
                  cursor = cursor.parentElement;
                  break;
                }
                cursor = cursor.parentElement;
              }
              if (!ancestorMatched) {
                matched = false;
                break;
              }
            }
            if (!matched) continue;
            for (const declaration of rule.body.split(';')) {
              const colon = declaration.indexOf(':');
              if (colon < 0) continue;
              found[declaration.slice(0, colon).trim()] = declaration.slice(colon + 1).trim();
            }
          }
        }
        return found;
      };
      const px = (value: string | undefined): number => {
        if (!value) return 0;
        const variable = /^var\((--[^)]+)\)$/.exec(value.trim());
        if (variable) return spacing[variable[1]] ?? 0;
        const rem = /^([\d.]+)rem$/.exec(value.trim());
        if (rem) return Number.parseFloat(rem[1]) * 16;
        const pixels = /^([\d.]+)px$/.exec(value.trim());
        return pixels ? Number.parseFloat(pixels[1]) : 0;
      };
      const paddingSides = (declarations: Record<string, string>): number[] => {
        const sides = [0, 0, 0, 0];
        const shorthand = declarations['padding'];
        if (shorthand) {
          const values = shorthand.split(/\s+/).map(px);
          if (values.length === 1) sides.fill(values[0]);
          if (values.length === 2)
            [sides[0], sides[1], sides[2], sides[3]] = [values[0], values[1], values[0], values[1]];
          if (values.length === 3)
            [sides[0], sides[1], sides[2], sides[3]] = [values[0], values[1], values[2], values[1]];
          if (values.length >= 4) [sides[0], sides[1], sides[2], sides[3]] = values.slice(0, 4);
        }
        const inline = declarations['padding-inline'];
        if (inline) {
          const values = inline.split(/\s+/).map(px);
          sides[1] = sides[3] = values.length === 1 ? values[0] : values[1];
        }
        for (const [name, index] of [
          ['padding-top', 0],
          ['padding-right', 1],
          ['padding-bottom', 2],
          ['padding-left', 3],
        ] as const) {
          if (declarations[name]) sides[index] = px(declarations[name]);
        }
        return sides;
      };

      render(PlanView);
      await screen.findByTestId('plan-title');
      const node = screen.getByTestId('select-node-execute');
      const failures: string[] = [];
      const ancestors: Element[] = [];
      for (let element = node.parentElement; element; element = element.parentElement) {
        ancestors.push(element);
      }
      expect(ancestors.at(-1)).toBe(document.documentElement);
      for (const element of ancestors) {
        const declarations = declarationsFor(element);
        const overflow = [
          declarations['overflow'],
          declarations['overflow-x'],
          declarations['overflow-y'],
        ]
          .filter(Boolean)
          .join(' ');
        if (!/(auto|scroll|hidden|clip)/.test(overflow)) continue;
        const sides = paddingSides(declarations);
        if (Math.min(...sides) < ringWidth) {
          failures.push(`${element.className}: padding ${sides.join('/')} < ${ringWidth}`);
        }
      }
      expect(failures).toEqual([]);
    });
  });

  describe('the jump to the current position', () => {
    let scrolled: ReturnType<typeof vi.fn>;
    const originalMatchMedia = window.matchMedia;

    beforeEach(() => {
      scrolled = vi.fn();
      Element.prototype.scrollIntoView = scrolled as unknown as Element['scrollIntoView'];
    });

    afterEach(() => {
      window.matchMedia = originalMatchMedia;
    });

    it('is an icon button named by the catalogue, with no visible label', async () => {
      render(PlanView);
      await screen.findByTestId('plan-title');

      const jump = screen.getByRole('button', { name: 'Jump to now' });
      expect(jump).toHaveAttribute('data-testid', 'jump-btn');
      expect(jump).toHaveClass('icon-btn');
      expect(jump.querySelector('[data-icon="nav.running"]')).toBeInTheDocument();
      expect(jump.textContent?.trim()).toBe('');
    });

    it('scrolls a node that waits for the operator into view', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: mockPlan.nodes.map((node) =>
          node.node_id === 'execute'
            ? {
                ...node,
                state: 'waiting_for_operator',
                leaf_tasks: node.leaf_tasks.map((task) => ({ ...task, status: 'done' })),
              }
            : node,
        ),
      });
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(screen.getByTestId('jump-btn'));

      await waitFor(() => expect(scrolled).toHaveBeenCalledTimes(1));
      expect(scrolled.mock.contexts[0]).toBe(screen.getByTestId('node-execute'));
    });

    it('jumps to the child that waits for the operator, not to its running parent', async () => {
      const waitingChild = {
        node_id: 'execute.envelope',
        title: 'execute.envelope',
        kind: 'tasks',
        state: 'waiting_for_operator',
        run_count: 1,
        current_run: 1,
        duration_seconds: 60,
        sub_nodes: [],
        leaf_tasks: [],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        current_position_path: ['execute', 'execute.envelope'],
        nodes: [
          mockPlan.nodes[0],
          { ...mockPlan.nodes[1], leaf_tasks: [], sub_nodes: [waitingChild] },
          mockPlan.nodes[2],
        ],
      });
      runtimeStore.update((s) => ({ ...s, selectedTaskId: null }));
      render(PlanView);
      await screen.findByTestId('plan-title');
      // The default selection is the first running node: the parent.
      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');

      await fireEvent.click(screen.getByTestId('jump-btn'));

      expect(screen.getByTestId('select-node-execute.envelope')).toHaveAttribute(
        'aria-current',
        'true',
      );
      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute.envelope');
      expect(get(runtimeStore).phaseNode).toBe('execute/execute.envelope');
      // The row that was selected is the row that scrolls into view.
      await waitFor(() => expect(scrolled).toHaveBeenCalledTimes(1));
      expect(scrolled.mock.contexts[0]).toBe(screen.getByTestId('node-execute.envelope'));
    });

    it('opens the path one step down and scrolls to a waiting child below the top level', async () => {
      const waitingChild = {
        node_id: 'execute.envelope',
        title: 'execute.envelope',
        kind: 'tasks',
        state: 'waiting_for_operator',
        run_count: 1,
        current_run: 1,
        duration_seconds: 60,
        sub_nodes: [],
        leaf_tasks: [],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        current_position_path: ['execute', 'execute.envelope'],
        nodes: [
          mockPlan.nodes[0],
          { ...mockPlan.nodes[1], leaf_tasks: [], sub_nodes: [waitingChild] },
          mockPlan.nodes[2],
        ],
      });
      runtimeStore.update((s) => ({ ...s, selectedTaskId: null }));
      render(PlanView);
      await screen.findByTestId('plan-title');
      // The rail shows the top level: the child's row is not drawn before the jump opens its path.
      expect(screen.queryByTestId('node-execute.envelope')).not.toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('jump-btn'));

      await waitFor(() => expect(scrolled).toHaveBeenCalledTimes(1));
      expect(scrolled.mock.contexts[0]).toBe(screen.getByTestId('node-execute.envelope'));
    });

    it('selects a running node without a running task the way a click does', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: mockPlan.nodes.map((node) =>
          node.node_id === 'execute'
            ? {
                ...node,
                state: 'running',
                leaf_tasks: node.leaf_tasks.map((task) => ({ ...task, status: 'done' })),
              }
            : node,
        ),
      });
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(screen.getByTestId('jump-btn'));

      // The store names the node, so the address the layout writes from it carries `node=`.
      expect(get(runtimeStore).phaseNode).toBe('execute');
    });

    it('opens the path, selects the running task and scrolls to it', async () => {
      useOutlineView();
      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-init'));
      // Collapsed: the task's row is not drawn before the jump opens its path again.
      await fireEvent.keyDown(screen.getByTestId('select-node-execute'), { key: 'ArrowLeft' });
      expect(screen.queryByTestId('task-TASK-003')).not.toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('jump-btn'));

      expect(await screen.findByTestId('task-TASK-003')).toHaveAttribute('aria-current', 'true');
      await waitFor(() =>
        expect(scrolled).toHaveBeenCalledWith({ behavior: 'smooth', block: 'center' }),
      );
      // The task's own row is the element scrolled to, not a header or a column.
      expect(scrolled.mock.contexts[0]).toBe(screen.getByTestId('task-TASK-003'));
    });

    it('scrolls without motion when the person asked for reduced motion', async () => {
      window.matchMedia = vi.fn().mockImplementation((query: string) => ({
        matches: query === '(prefers-reduced-motion: reduce)',
        media: query,
        onchange: null,
        addEventListener: () => {},
        removeEventListener: () => {},
        addListener: () => {},
        removeListener: () => {},
        dispatchEvent: () => false,
      })) as unknown as typeof window.matchMedia;
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(screen.getByTestId('jump-btn'));

      await waitFor(() =>
        expect(scrolled).toHaveBeenCalledWith({ behavior: 'auto', block: 'center' }),
      );
    });

    it('scrolls to the running node where the position names none', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        current_position_path: [],
        nodes: mockPlan.nodes.map((node) => ({
          ...node,
          leaf_tasks: node.leaf_tasks.map((task) => ({ ...task, status: 'done' })),
        })),
      });
      render(PlanView);
      await screen.findByTestId('plan-title');

      await fireEvent.click(screen.getByTestId('jump-btn'));

      await waitFor(() => expect(scrolled).toHaveBeenCalledTimes(1));
      expect(scrolled.mock.contexts[0]).toBe(screen.getByTestId('node-execute'));
    });

    it('selects the running node where no task runs', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: mockPlan.nodes.map((node) => ({
          ...node,
          leaf_tasks: node.leaf_tasks.map((task) => ({ ...task, status: 'done' })),
        })),
      });
      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-init'));

      await fireEvent.click(screen.getByTestId('jump-btn'));

      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    });

    it('keeps the selection where nothing runs', async () => {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...mockPlan,
        nodes: mockPlan.nodes.map((node) => ({
          ...node,
          state: 'done',
          leaf_tasks: node.leaf_tasks.map((task) => ({ ...task, status: 'done' })),
        })),
      });
      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-finalize'));

      await fireEvent.click(screen.getByTestId('jump-btn'));
      // The jump looks its row up once the opened path is drawn: let that render pass run first,
      // so the absence of a scroll is observed after the jump finished rather than before it.
      await tick();
      await tick();

      expect(screen.getByTestId('select-node-finalize')).toHaveAttribute('aria-current', 'true');
      expect(scrolled).not.toHaveBeenCalled();
    });
  });

  it.each(PLAN_PROCESS_REFRESH_EVENTS)(
    'reads the process again on the runtime event %s',
    async (name) => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      const load = vi.spyOn(apiClient, 'getPlanProcess');
      render(PlanView);
      await screen.findByTestId('plan-title');

      onEvent?.('hold.opened');
      expect(load).toHaveBeenCalledTimes(1);
      onEvent?.(name);

      await waitFor(() => expect(load).toHaveBeenCalledTimes(2));
    },
  );

  it('says the attempt in the interface language, in the task row and the activity head', async () => {
    useOutlineView();
    const { setLocale, messagesStore, currentLocale } = await import('../i18n');
    const { loadMessages } = await import('../../test/catalogue-fixture');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale) => loadMessages(locale));
    openTaskLevelInStore();
    render(PlanView);
    await screen.findByTestId('activity-feed');

    try {
      await setLocale('de');
      // the switch itself succeeded: the language changed, and the texts below are its catalogue's
      expect(get(currentLocale)).toBe('de');

      await waitFor(() =>
        expect(screen.getByTestId('task-attempt')).toHaveTextContent('Versuch 1'),
      );
      expect(screen.getByTestId('task-TASK-003')).toHaveTextContent('Versuch 1');
      expect(screen.getByTestId('task-TASK-003')).not.toHaveTextContent('attempt');
    } finally {
      messagesStore.set(loadMessages('en'));
      await setLocale('en');
    }
  });

  it.each([
    [
      'unmeasured tokens',
      { not_measured: true, floor: false, tasks_measured: 4 },
      'not measured · 6 of 10 tasks not measured',
    ],
    [
      'a floor with unmeasured tasks',
      { not_measured: false, floor: true, tasks_measured: 7 },
      '3 of 10 tasks not measured',
    ],
    ['a floor over every task', { not_measured: false, floor: true, tasks_measured: 10 }, null],
  ])('says how far the tokens are measured for %s', async (_case, tokens, coverage) => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      ...mockPlan,
      tokens_so_far: { ...mockPlan.tokens_so_far, tasks_total: 10, ...tokens },
    });
    render(PlanView);

    const line = await screen.findByTestId('plan-tokens');
    if (coverage) {
      expect(line).toHaveTextContent(coverage);
    } else {
      expect(line).not.toHaveTextContent('not measured');
    }
  });

  it('names a failed tool call by its status and the size of its result', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...mockActivity,
      entries: [
        journal(1, at(14, 2, 20), 'tool_call', { tool: { name: 'bash', target: './mvnw test' } }),
        journal(2, at(14, 2, 58), 'tool_result', { result: { bytes: 4096, failed: true } }),
      ],
    });
    openTaskLevelInStore();
    render(PlanView);

    const badge = await screen.findByTestId('tool-failed');
    expect(badge.textContent?.trim()).toBe('failed · 4 KB');
    const undefinedBadge = /^(badge|badge--state|badge--state-.*|badge--warning|badge--danger)$/;
    const classes = [
      ...Array.from(badge.classList),
      ...Array.from(badge.querySelectorAll('*')).flatMap((element) =>
        Array.from(element.classList),
      ),
    ];
    expect(classes.filter((name) => undefinedBadge.test(name))).toEqual([]);
    expect(badge.querySelector('.status-label')).not.toBeNull();
    expect(screen.getAllByTestId('activity-entry')).toHaveLength(1);
  });
});

describe('PlanView’s Changes tab', () => {
  const capturedPlan: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'fix-relay',
    project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
    epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
    current_phase: 'execute',
    phase_state: 'running',
    instance_version: 1,
    needs_operator: false,
    duration_seconds: 7800,
    tokens_so_far: {
      total: 412000,
      input: 380000,
      output: 32000,
      floor: false,
      tasks_total: 10,
      tasks_measured: 10,
      none_yet: false,
      not_measured: false,
    },
    current_position_path: ['execute'],
    nodes: [
      {
        node_id: 'execute',
        title: 'execute',
        kind: 'phase',
        state: 'running',
        run_count: 1,
        current_run: 1,
        duration_seconds: 1500,
        sub_nodes: [],
        leaf_tasks: [
          {
            task_id: 'TASK-003',
            role: 'implement',
            harness: 'claude',
            model: 'sonnet',
            attempt: 1,
            status: 'running',
            duration_seconds: 360,
            tokens_so_far: 48000,
          },
        ],
      },
    ],
    change: { files: 12, insertions: 340, deletions: 27, unplanned: 2 },
  };

  const capture: PlanChangesAnswer = {
    plan_id: 'fix-relay',
    state: 'captured',
    head: '9f3c2ab41d7e',
    base_ref: 'main',
    files: [
      {
        path: 'pm-relay/src/main/java/Transport.java',
        status: 'modified',
        added: 48,
        removed: 12,
        binary: false,
        unplanned: false,
      },
    ],
  };

  const transportFile: PlanChangeFile = {
    path: 'pm-relay/src/main/java/Transport.java',
    hunks: [
      {
        old_start: 4,
        old_len: 1,
        new_start: 4,
        new_len: 1,
        lines: [
          { kind: 'removed', text: 'return transport.send(oldRequest);' },
          { kind: 'added', text: 'return transport.send(newRequest);' },
        ],
      },
    ],
    binary: false,
    truncated: false,
  };

  /**
   * @returns the plan's process as a plan before its first capture: it carries no size of change
   */
  function planWithoutCapture(): ProcessTree {
    const tree: ProcessTree = { ...capturedPlan };
    delete tree.change;
    return tree;
  }

  beforeEach(() => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'plan',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
        openDecisionsCount: 0,
        selectedPlanId: 'fix-relay',
        selectedEpicId: 'relay-hardening',
        selectedTaskId: null,
      }),
    );
    // The plan view stands at the plan's own address: the tab and the file are written beside it.
    window.history.replaceState({}, '', '/plans/fix-relay');
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(capturedPlan);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getPlanChanges').mockResolvedValue(capture);
    vi.spyOn(apiClient, 'getPlanChangeFile').mockResolvedValue(transportFile);
  });

  describe('the node in the address', () => {
    /** @returns the `node=` the address bar names, or `null` */
    function nodeInAddress(): string | null {
      return new URLSearchParams(window.location.search).get('node');
    }

    it('opens on the node a load names with node=', async () => {
      runtimeStore.update((state) => ({ ...state, phaseNode: 'execute' }));
      window.history.replaceState({}, '', '/plans/fix-relay?node=execute');

      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute');
      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    });

    it('opens on the sub-node a path names', async () => {
      const pathPlan: ProcessTree = {
        ...capturedPlan,
        nodes: [
          {
            ...capturedPlan.nodes[0]!,
            sub_nodes: [
              {
                node_id: 'land',
                title: 'land',
                kind: 'sub_workflow',
                state: 'done',
                run_count: 1,
                current_run: 1,
                duration_seconds: 30,
                sub_nodes: [],
                leaf_tasks: [],
              },
            ],
          },
        ],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(pathPlan);
      window.history.replaceState({}, '', '/plans/fix-relay?node=execute/land');
      adoptRouteFromLocation();

      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('land');
    });

    it('opens on an engine node whose id carries the path slashes', async () => {
      const enginePlan: ProcessTree = {
        ...capturedPlan,
        nodes: [
          {
            ...capturedPlan.nodes[0]!,
            node_id: 'phases.init',
            sub_nodes: [],
          },
          {
            ...capturedPlan.nodes[1]!,
            node_id: 'phases.execute',
            sub_nodes: [
              {
                node_id: 'phases.execute/execute.envelope',
                title: 'execute.envelope',
                kind: 'tasks',
                state: 'running',
                run_count: 1,
                current_run: 1,
                duration_seconds: 30,
                sub_nodes: [],
                leaf_tasks: [],
              },
            ],
          },
        ],
      };
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(enginePlan);
      runtimeStore.update((state) => ({ ...state, phaseNode: 'phases.execute/execute.envelope' }));
      window.history.replaceState({}, '', '/plans/fix-relay?node=phases.execute/execute.envelope');
      adoptRouteFromLocation();

      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute.envelope');
    });

    it('keeps the Intent tab a load names and selects its node on the return to Process', async () => {
      window.history.replaceState({}, '', '/plans/fix-relay?tab=intent&node=execute');
      adoptRouteFromLocation();

      render(PlanView);
      await screen.findByTestId('plan-title');
      expect(get(runtimeStore).objectTab).toBe('intent');

      await fireEvent.click(screen.getAllByRole('tab')[0]);

      expect(get(runtimeStore).objectTab).toBe('process');
      expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('execute');
      expect(new URLSearchParams(window.location.search).get('node')).toBe('execute');
    });

    it('falls back to the part the process is at when node= names no node the tree shows', async () => {
      runtimeStore.update((state) => ({ ...state, phaseNode: 'no-such-node' }));
      window.history.replaceState({}, '', '/plans/fix-relay?node=no-such-node');

      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(screen.getByTestId('node-narrative-title')).toHaveTextContent('execute');
      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
      expect(nodeInAddress()).toBe('execute');
    });

    it('writes a selected node as node= by a replace, and a task as its own path', async () => {
      useOutlineView();
      render(PlanView);
      await screen.findByTestId('plan-title');
      const push = vi.spyOn(window.history, 'pushState');

      await fireEvent.click(screen.getByTestId('select-node-execute'));
      expect(nodeInAddress()).toBe('execute');
      expect(window.location.pathname).toBe('/plans/fix-relay');
      expect(push).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('task-TASK-003'));
      expect(window.location.pathname).toBe('/plans/fix-relay/tasks/TASK-003');
      expect(nodeInAddress()).toBeNull();
      // A task is a level: it pushes, so the history's back returns to the plan.
      expect(push).toHaveBeenCalledTimes(1);
      push.mockRestore();
    });

    it('marks the part of the plan column the open task belongs to', async () => {
      window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'task',
        selectedTaskId: 'TASK-003',
      }));
      render(PlanView);
      await screen.findByTestId('task-column');

      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    });

    it('drops the node from the address and the memory when a task is selected after it', async () => {
      useOutlineView();
      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-execute'));
      expect(nodeInAddress()).toBe('execute');

      await fireEvent.click(screen.getByTestId('task-TASK-003'));

      expect(nodeInAddress()).toBeNull();
      expect(get(runtimeStore).phaseNode).toBeNull();
      expect(get(runtimeStore).rememberedNode).toBeNull();
    });

    it('keeps the Intent tab when a load names it beside node=', async () => {
      runtimeStore.update((state) => ({ ...state, phaseNode: 'execute', objectTab: 'intent' }));
      window.history.replaceState({}, '', '/plans/fix-relay?tab=intent&node=execute');

      render(PlanView);
      await screen.findByTestId('plan-title');

      expect(new URLSearchParams(window.location.search).get('tab')).toBe('intent');
      expect(get(runtimeStore).objectTab).toBe('intent');
      // The node is recorded, so a return to Process writes it back.
      expect(get(runtimeStore).rememberedNode).toEqual({ planId: 'fix-relay', nodeId: 'execute' });
    });

    it('applies the node of the address when a process event supersedes the initial read', async () => {
      runtimeStore.update((state) => ({ ...state, phaseNode: 'execute' }));
      window.history.replaceState({}, '', '/plans/fix-relay?node=execute');
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      let releaseInitial: (tree: ProcessTree) => void = () => {};
      const getPlanProcess = vi
        .spyOn(apiClient, 'getPlanProcess')
        .mockImplementationOnce(
          () =>
            new Promise<ProcessTree>((resolve) => {
              releaseInitial = resolve;
            }),
        )
        .mockResolvedValue(capturedPlan);

      render(PlanView);
      await waitFor(() => expect(onEvent).toBeDefined());
      // The event starts a newer read while the initial one is in flight; the newer one wins.
      onEvent?.('activity.changed');
      await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(2));
      await screen.findByTestId('plan-title');
      releaseInitial(capturedPlan);

      expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('execute');
      expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true');
    });

    it('applies the node of the address when an event supersedes the initial read of another plan', async () => {
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });
      const nextPlan: ProcessTree = { ...capturedPlan, plan_id: 'next-plan' };
      let releaseSecond: (tree: ProcessTree) => void = () => {};
      const getPlanProcess = vi
        .spyOn(apiClient, 'getPlanProcess')
        .mockResolvedValueOnce(capturedPlan)
        .mockImplementationOnce(
          () =>
            new Promise<ProcessTree>((resolve) => {
              releaseSecond = resolve;
            }),
        )
        .mockResolvedValue(nextPlan);

      render(PlanView);
      await screen.findByTestId('plan-title');
      // The view stays mounted and opens another plan in place, whose address names a node.
      window.history.replaceState({}, '', '/plans/next-plan?node=execute');
      runtimeStore.update((state) => ({
        ...state,
        selectedPlanId: 'next-plan',
        phaseNode: 'execute',
      }));
      await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(2));
      // An event starts a newer read while the other plan's initial read is in flight.
      onEvent?.('activity.changed');
      await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(3));
      releaseSecond(nextPlan);

      await waitFor(() =>
        expect(screen.getByTestId('select-node-execute')).toHaveAttribute('aria-current', 'true'),
      );
    });

    it('drops node= on Intent and Changes and writes it back on Process', async () => {
      render(PlanView);
      await screen.findByTestId('plan-title');
      await fireEvent.click(screen.getByTestId('select-node-execute'));
      expect(nodeInAddress()).toBe('execute');

      await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));
      expect(nodeInAddress()).toBeNull();

      await fireEvent.click(screen.getByRole('tab', { name: 'Changes' }));
      expect(nodeInAddress()).toBeNull();

      await fireEvent.click(screen.getByRole('tab', { name: 'Process' }));
      expect(nodeInAddress()).toBe('execute');
      expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('execute');
    });
  });

  it('shows no Changes tab and no size line before the first capture', async () => {
    // Arrange
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithoutCapture());

    // Act
    render(PlanView);
    await screen.findByTestId('plan-title');

    // Assert
    expect(screen.queryByTestId('plan-change-size')).toBeNull();
    expect(screen.queryByRole('tab', { name: 'Changes' })).toBeNull();
  });

  it('opens the Changes tab from the size line and writes the tab into the address', async () => {
    // Arrange
    render(PlanView);
    await screen.findByTestId('plan-title');
    expect(screen.getByTestId('plan-change-size')).toHaveTextContent(
      '12 files · +340 −27 · 2 unplanned',
    );

    // Act
    screen.getByTestId('plan-change-size').click();

    // Assert
    expect(await screen.findByTestId('plan-changes')).toBeInTheDocument();
    expect(get(runtimeStore).objectTab).toBe('changes');
    expect(window.location.search).toContain('tab=changes');
    expect(screen.getByRole('tab', { name: 'Changes' })).toHaveAttribute('aria-selected', 'true');
  });

  it('opens the tab and the file an address names, as a reload shows them', async () => {
    // Arrange: the runtime the router fills from `?tab=changes&file=…`.
    runtimeStore.update((state) => ({
      ...state,
      objectTab: 'changes',
      changeFile: 'pm-relay/src/main/java/Transport.java',
    }));
    window.history.replaceState(
      {},
      '',
      '/plans/fix-relay?tab=changes&file=pm-relay%2Fsrc%2Fmain%2Fjava%2FTransport.java',
    );

    // Act
    render(PlanView);

    // Assert
    expect(await screen.findByTestId('plan-changes')).toBeInTheDocument();
    expect(await screen.findByTestId('change-hunks')).toHaveTextContent(
      'return transport.send(newRequest);',
    );
    expect(screen.getByTestId('change-row')).toHaveAttribute('aria-current', 'true');
  });

  it('opens Process and replaces the address when it names the tab before the first capture', async () => {
    // Arrange
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(planWithoutCapture());
    runtimeStore.update((state) => ({ ...state, objectTab: 'changes', changeFile: null }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=changes');

    // Act
    render(PlanView);
    await screen.findByTestId('plan-title');

    // Assert
    await waitFor(() => expect(get(runtimeStore).objectTab).toBe('process'));
    expect(window.location.search).not.toContain('tab=changes');
    expect(screen.queryByTestId('plan-changes')).toBeNull();
  });

  it('shows the reason of a capture that is gone inside the tab', async () => {
    // Arrange
    const reason = 'the captured commit 4c1d7e0 is no longer in the repository';
    vi.spyOn(apiClient, 'getPlanChanges').mockResolvedValue({
      plan_id: 'fix-relay',
      state: 'unavailable',
      reason,
    });

    // Act
    render(PlanView);
    await screen.findByTestId('plan-title');
    screen.getByTestId('plan-change-size').click();

    // Assert
    expect(await screen.findByTestId('changes-unavailable')).toHaveTextContent(reason);
  });

  it('shows both models of a model_differs entry and keeps the launch model in the head', async () => {
    // Arrange: the PLAN-162 fixture's entry, pinned to the two models it names.
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [
        journal(
          9,
          at(14, 3, 30),
          'model_differs',
          { launch_model: 'sonnet', served_model: 'sonnet-5.5' },
          'server',
        ),
      ],
    });

    // Act
    render(PlanView);

    // Assert
    expect(await screen.findByTestId('model-differs')).toHaveTextContent(
      'answered by sonnet-5.5 instead of sonnet',
    );
    // The head keeps the launch model, and only it: the served model stands in the entry alone.
    expect(screen.getByTestId('task-model')).toHaveTextContent(/^claude sonnet$/);
  });

  it('shows both models of a model_differs entry the live stream reports', async () => {
    // Arrange: the activity's live stream carries the entry's own fields, not the fetched list's.
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));
    let emit: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockImplementation((_planId, _taskId, handler) => {
      emit = handler;
      return () => {};
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [],
    });
    render(PlanView);
    await screen.findByTestId('activity-feed');

    // Act
    emit!(
      'activity',
      journal(
        9,
        at(14, 3, 30),
        'model_differs',
        { launch_model: 'sonnet', served_model: 'sonnet-5.5' },
        'server',
      ),
    );
    await tick();

    // Assert
    expect(await screen.findByTestId('model-differs')).toHaveTextContent(
      'answered by sonnet-5.5 instead of sonnet',
    );
  });

  it('keeps the open file when the size line is clicked on the tab it already shows', async () => {
    // Arrange: the Changes tab is open on a file, as a reload of its address shows it.
    runtimeStore.update((state) => ({
      ...state,
      objectTab: 'changes',
      changeFile: 'pm-relay/src/main/java/Transport.java',
    }));
    window.history.replaceState(
      {},
      '',
      '/plans/fix-relay?tab=changes&file=pm-relay/src/main/java/Transport.java',
    );
    render(PlanView);
    await screen.findByTestId('change-hunks');

    // Act
    screen.getByTestId('plan-change-size').click();
    await tick();

    // Assert
    expect(window.location.search).toContain('file=pm-relay/src/main/java/Transport.java');
  });

  it('takes the size a capture announces and reads the list again', async () => {
    // Arrange
    let emit: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      emit = handler;
      return () => {};
    });
    const readList = vi.spyOn(apiClient, 'getPlanChanges').mockResolvedValue(capture);
    render(PlanView);
    await screen.findByTestId('plan-title');
    // The tab mounts the list, so its reads are counted from here.
    screen.getByTestId('plan-change-size').click();
    await screen.findByTestId('plan-changes');
    const readsBefore = readList.mock.calls.length;
    expect(readsBefore).toBeGreaterThan(0);

    // Act: the stream announces a capture of this plan.
    emit!('plan.change_captured', {
      plan_id: 'fix-relay',
      head: 'a1b2c3d4e5f6a',
      files_total: 13,
      insertions_total: 350,
      deletions_total: 27,
      unplanned_total: 2,
    });
    await tick();

    // Assert
    expect(screen.getByTestId('plan-change-size')).toHaveTextContent(
      '13 files · +350 −27 · 2 unplanned',
    );
    await waitFor(() => expect(readList.mock.calls.length).toBeGreaterThan(readsBefore));
  });

  it('ignores a capture another plan announces', async () => {
    // Arrange
    let emit: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      emit = handler;
      return () => {};
    });
    const readList = vi.spyOn(apiClient, 'getPlanChanges').mockResolvedValue(capture);
    render(PlanView);
    await screen.findByTestId('plan-title');
    screen.getByTestId('plan-change-size').click();
    await screen.findByTestId('plan-changes');
    const readsBefore = readList.mock.calls.length;
    const sizeBefore = screen.getByTestId('plan-change-size').textContent;

    // Act
    emit!('plan.change_captured', {
      plan_id: 'relay-metrics',
      head: 'b2c3d4e5f6a1',
      files_total: 1,
      insertions_total: 1,
      deletions_total: 0,
      unplanned_total: 0,
    });
    await tick();

    // Assert: neither the size nor the open list moved for another plan's capture.
    expect(screen.getByTestId('plan-change-size').textContent).toBe(sizeBefore);
    expect(readList).toHaveBeenCalledTimes(readsBefore);
  });
});

describe('PlanView head on the object page (PLAN-55 D1)', () => {
  function headPlan(overrides: Partial<ProcessTree> = {}): ProcessTree {
    return {
      plan_id: 'fix-relay',
      title: 'Fix Relay Transport',
      project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      epic: { epic_id: 'relay-hardening', title: 'Relay hardening' },
      current_phase: 'execute',
      phase_state: 'running',
      instance_version: 1,
      needs_operator: false,
      pull_request_number: 214,
      pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
      duration_seconds: 7800,
      tokens_so_far: {
        total: 412000,
        input: 380000,
        output: 32000,
        floor: false,
        tasks_total: 5,
        tasks_measured: 5,
        none_yet: false,
        not_measured: false,
      },
      current_position_path: ['execute', 'TASK-003'],
      nodes: [
        {
          node_id: 'execute',
          title: 'execute',
          kind: 'phase',
          state: 'running',
          run_count: 1,
          current_run: 1,
          duration_seconds: 1500,
          sub_nodes: [],
          leaf_tasks: [
            {
              task_id: 'TASK-003',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'running',
              duration_seconds: 360,
              tokens_so_far: 48000,
            },
          ],
        },
      ],
      ...overrides,
    };
  }

  const decision: DecisionEnvelope = {
    id: 'Q-007',
    revision: 1,
    title: 'Resolve rebase conflict',
    subject: 'plan fix-relay',
    scope: 'plan',
    plan: 'fix-relay',
    blocks: 'plan',
    reversibility: 'reversible',
    parts: [],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'plan',
        selectedPlanId: 'fix-relay',
        selectedEpicId: 'relay-hardening',
      }),
    );
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [],
    });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
  });

  it('draws the head slots of the object page', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('object-page')).toBeInTheDocument();
    expect(screen.getByTestId('plan-kind').querySelector('[data-kind="plan"]')).toBeInTheDocument();
    expect(screen.getByTestId('object-page-title')).toHaveTextContent('Fix Relay Transport');
    expect(screen.getByTestId('plan-id-chip')).toHaveTextContent('fix-relay');
    expect(screen.getByTestId('plan-pr-chip')).toHaveTextContent('PR #214');
    expect(screen.getByTestId('plan-phase')).toHaveTextContent('execute');
    expect(screen.getByTestId('plan-state')).toHaveTextContent('running');
    expect(screen.getByTestId('plan-state-sentence')).toHaveTextContent('for 2 h 10 min');
  });

  it('draws no in-page path', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.queryByTestId('plan-breadcrumb')).toBeNull();
    expect(screen.queryByTestId('breadcrumb-project')).toBeNull();
    expect(screen.queryByTestId('breadcrumb-epic')).toBeNull();
  });

  it('shows the completion report only on an ended plan', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());

    render(PlanView);
    await screen.findByTestId('plan-title');
    expect(screen.queryByTestId('completion-report-link')).toBeNull();

    cleanup();
    runtimeStore.update((state) => ({
      ...state,
      selectedPlanEnded: {
        plan_id: 'fix-relay',
        outcome: 'merged',
        ended_at: '2026-10-16T11:20:00Z',
      },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');
    expect(screen.getByTestId('completion-report-link')).toBeInTheDocument();
  });

  it('shows the attention strip and the decision link on a waiting plan', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    await waitFor(() =>
      expect(screen.getByTestId('plan-attention-strip')).toHaveTextContent(
        'Waits for your decision',
      ),
    );
    const link = await screen.findByTestId('plan-decision-link');
    expect(link).toHaveAttribute('href', '/plans/fix-relay?open=decision:Q-007');
    expect(link).toHaveTextContent('Open the decision');
  });

  it('does not take a decision that blocks another object for the plan wait', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([{ ...decision, blocks: 'epic' }]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    await waitFor(() => expect(screen.queryByTestId('plan-decision-link')).toBeNull());
    expect(screen.queryByTestId('plan-attention-strip')).toBeNull();
  });

  it('explains the head actions on hover', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    const designer = screen.getByTestId('design-process-link');
    expect(designer).toHaveAttribute('title');
    expect(designer.getAttribute('title')).not.toBe('');
    const link = await screen.findByTestId('plan-decision-link');
    expect(link).toHaveAttribute('title');
    expect(link.getAttribute('title')).not.toBe('');
  });

  it('keeps a plan’s decision off the next plan’s head', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockImplementation(async (id: string) =>
      headPlan({
        plan_id: id,
        phase_state: 'waiting_for_you',
        needs_operator: true,
      }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');
    await screen.findByTestId('plan-decision-link');

    // The router reuses the view, and the next plan's decision read is still open: the previous
    // plan's link must not stand in for it.
    vi.spyOn(apiClient, 'getDecisions').mockReturnValue(new Promise(() => {}));
    runtimeStore.update((state) => ({
      ...state,
      selectedPlanId: 'next-plan',
      selectedPlanEnded: null,
    }));

    await waitFor(() => expect(apiClient.getPlanProcess).toHaveBeenCalledWith('next-plan'));
    expect(screen.queryByTestId('plan-decision-link')).toBeNull();
  });

  it('shows neither the attention strip nor the decision link on a running plan', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.queryByTestId('plan-attention-strip')).toBeNull();
    expect(screen.queryByTestId('plan-decision-link')).toBeNull();
  });

  it('shows the off-track banner on an off-track plan', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        nodes: [
          {
            node_id: 'execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 1500,
            sub_nodes: [],
            leaf_tasks: [
              {
                task_id: 'TASK-003',
                role: 'implement',
                harness: 'claude',
                model: 'sonnet',
                attempt: 1,
                status: 'running',
                duration_seconds: 360,
                tokens_so_far: 48000,
                off_track: { signal: 'repeating', action: 'shown', value: 5, threshold: 5 },
              },
            ],
          },
        ],
      }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    const banner = screen.getByTestId('plan-off-track');
    expect(banner).toHaveTextContent('off track: repeating');
    expect(banner).toHaveTextContent('TASK-003');
    expect(screen.getByTestId('plan-off-track-task')).toHaveAttribute(
      'href',
      '/plans/fix-relay/tasks/TASK-003',
    );
  });

  it('shows the queued revision line when the plan reports one', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', {
      plan_id: 'fix-relay',
      queued_revision: {
        chat_id: 'chat-1',
        turn_id: 'turn-1',
        subject: { kind: 'plan', id: 'fix-relay' },
        chat_open: true,
        applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-003' } },
      },
    });

    await waitFor(() =>
      expect(screen.getByTestId('plan-revision-queued')).toHaveTextContent(
        'Revision from the chat queued',
      ),
    );
    expect(screen.getByTestId('plan-revision-queued')).toHaveTextContent('after TASK-003');
  });

  it('shows the queued revision the plan resource carries after a reload', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        queued_revision: {
          chat_id: 'chat-1',
          turn_id: 'turn-1',
          subject: { kind: 'plan', id: 'fix-relay' },
          chat_open: true,
          applies: { key: 'chat.applies.on_start' },
        },
      }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-revision-queued')).toHaveTextContent(
      'applies when fix-relay starts again',
    );
  });

  it('links the plan head to the proposed chat at its turn while that chat is open', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', {
      plan_id: 'fix-relay',
      queued_revision: {
        chat_id: 'chat-1',
        turn_id: 'turn-1',
        subject: { kind: 'plan', id: 'fix-relay' },
        chat_open: true,
        applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-003' } },
      },
    });

    await waitFor(() =>
      expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute(
        'href',
        '/plans/fix-relay?chat=open&turn=turn-1',
      ),
    );
  });

  it('names where a queued revision came from and offers no way once its chat ended', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', {
      plan_id: 'fix-relay',
      queued_revision: {
        chat_id: 'chat-1',
        turn_id: 'turn-1',
        subject: { kind: 'decision', id: 'Q-007' },
        chat_open: false,
        applies: { key: 'chat.applies.on_start' },
      },
    });

    const line = await screen.findByTestId('plan-revision-queued');
    expect(line).toHaveTextContent('Revision from the chat queued');
    expect(line).toHaveTextContent('from the chat of Q-007');
    expect(screen.queryByRole('link', { name: 'Open it' })).toBeNull();
  });

  it('names an earlier chat as the origin where the queued revision’s chat has ended', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', {
      plan_id: 'fix-relay',
      queued_revision: {
        chat_id: 'chat-1',
        turn_id: 'turn-1',
        subject: { kind: 'plan', id: 'fix-relay' },
        chat_open: false,
        applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-003' } },
      },
    });

    const line = await screen.findByTestId('plan-revision-queued');
    expect(line).toHaveTextContent('from an earlier chat');
    expect(screen.queryByRole('link', { name: 'Open it' })).toBeNull();
  });

  it('removes the queued revision line once the revision left the queue', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        queued_revision: {
          chat_id: 'chat-1',
          turn_id: 'turn-1',
          subject: { kind: 'plan', id: 'fix-relay' },
          chat_open: true,
          applies: { key: 'chat.applies.on_start' },
        },
      }),
    );
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-revision-queued');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', { plan_id: 'fix-relay', queued_revision: null });

    await waitFor(() => expect(screen.queryByTestId('plan-revision-queued')).toBeNull());
  });

  it('reads the version line as from the chat where the plan reports the origin', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ instance_version: 8, origin: { chat_id: 'chat-1', turn_id: 'turn-1' } }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-version-from-chat')).toHaveTextContent(
      'version 8 · from the chat',
    );
  });

  it('opens the waiting decision in place on the plan address', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    const link = await screen.findByTestId('plan-decision-link');
    expect(link).toHaveAttribute('href', '/plans/fix-relay?open=decision:Q-007');
    expect(link.getAttribute('href')).not.toContain('/decisions/');
  });

  it('opens the completion report in place on the plan address', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    runtimeStore.update((state) => ({
      ...state,
      selectedPlanEnded: {
        plan_id: 'fix-relay',
        outcome: 'merged',
        ended_at: '2026-10-16T11:20:00Z',
      },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    const link = screen.getByTestId('completion-report-link');
    expect(link).toHaveAttribute(
      'href',
      '/plans/fix-relay?mode=ended&open=completion-report:fix-relay',
    );
  });

  it('renders the attention strip in the object page’s attention slot', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);

    render(PlanView);
    await screen.findByTestId('plan-title');

    const strip = await screen.findByTestId('plan-attention-strip');
    expect(screen.getByTestId('object-page-attention')).toContainElement(strip);
  });

  it('renders the ended banner in the object page’s attention slot', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    runtimeStore.update((state) => ({
      ...state,
      selectedPlanEnded: {
        plan_id: 'fix-relay',
        outcome: 'merged',
        ended_at: '2026-10-16T11:20:00Z',
      },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('object-page-attention')).toContainElement(
      screen.getByTestId('plan-ended'),
    );
  });

  it('renders the off-track banner in the object page’s attention slot', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        nodes: [
          {
            node_id: 'execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 1500,
            sub_nodes: [],
            leaf_tasks: [
              {
                task_id: 'TASK-003',
                role: 'implement',
                harness: 'claude',
                model: 'sonnet',
                attempt: 1,
                status: 'running',
                duration_seconds: 360,
                tokens_so_far: 48000,
                off_track: { signal: 'repeating', action: 'shown', value: 5, threshold: 5 },
              },
            ],
          },
        ],
      }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('object-page-attention')).toContainElement(
      screen.getByTestId('plan-off-track'),
    );
  });

  it('renders the queued-revision line in the object page’s attention slot', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        queued_revision: {
          chat_id: 'chat-1',
          turn_id: 'turn-1',
          subject: { kind: 'plan', id: 'fix-relay' },
          chat_open: true,
          applies: { key: 'chat.applies.on_start' },
        },
      }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('object-page-attention')).toContainElement(
      screen.getByTestId('plan-revision-queued'),
    );
  });

  it('renders the state line as phrasing content inside the template’s span', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());

    render(PlanView);
    await screen.findByTestId('plan-title');

    const state = screen.getByTestId('object-page-state');
    expect(state.querySelector('div')).toBeNull();
  });

  it('says the running leaf task’s place in the head’s sentence', async () => {
    const tasks = [1, 2, 3, 4, 5].map((n) => ({
      task_id: `TASK-00${n}`,
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      status: n === 3 ? 'running' : 'done',
      duration_seconds: 60,
      tokens_so_far: 1000,
    }));
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({
        nodes: [
          {
            node_id: 'execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 1500,
            sub_nodes: [],
            leaf_tasks: tasks,
          },
        ],
      }),
    );

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-state-sentence')).toHaveTextContent('task 3 of 5');
  });

  it('shows no task for a queued revision whose applies key is unknown', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await waitFor(() => expect(onEvent).toBeDefined());

    onEvent?.('plan.revision_queued', {
      plan_id: 'fix-relay',
      queued_revision: {
        chat_id: 'chat-1',
        turn_id: 'turn-1',
        subject: { kind: 'plan', id: 'fix-relay' },
        chat_open: true,
        applies: { key: 'chat.applies.whenever', args: { task_id: 'TASK-003' } },
      },
    });

    const line = await screen.findByTestId('plan-revision-queued');
    expect(line).not.toHaveTextContent('after');
    expect(line).not.toHaveTextContent('TASK-003');
  });

  it('reads its decisions for a decision of the plan, and not for one of another scope', async () => {
    const getDecisions = vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan({}));
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    render(PlanView);
    await screen.findByTestId('plan-title');
    getDecisions.mockClear();

    for (const scope of [
      { kind: 'plan', id: 'another-plan' },
      { kind: 'epic', id: 'fix-relay' },
    ]) {
      onEvent?.('decision.opened', { address: `${scope.id}/Q-1`, scope });
    }
    expect(getDecisions).not.toHaveBeenCalled();

    onEvent?.('decision.opened', {
      address: 'fix-relay/Q-1',
      scope: { kind: 'plan', id: 'fix-relay' },
    });
    expect(getDecisions).toHaveBeenCalledExactlyOnceWith({ plan: 'fix-relay' });
  });

  it('reads the waiting plan’s decision once across two process refreshes', async () => {
    const getDecisions = vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);
    const getPlanProcess = vi
      .spyOn(apiClient, 'getPlanProcess')
      .mockResolvedValue(headPlan({ phase_state: 'waiting_for_you', needs_operator: true }));
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });

    render(PlanView);
    await screen.findByTestId('plan-title');
    await screen.findByTestId('plan-decision-link');
    expect(getDecisions).toHaveBeenCalledTimes(1);

    onEvent?.('activity.changed');
    await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(2));
    onEvent?.('activity.changed');
    await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(3));

    expect(getDecisions).toHaveBeenCalledTimes(1);
  });

  it.each([...IDENTITY_MARK_EVENTS])(
    'reads the process again when %s announces a changed mark, which the trail draws',
    async (event) => {
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      const getPlanProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan({}));
      let onEvent: ((event: string, data?: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        onEvent = callback;
        return () => {};
      });

      render(PlanView);
      await screen.findByTestId('plan-title');
      const reads = getPlanProcess.mock.calls.length;

      onEvent?.(event, { project_id: 'pm-mcp-clients', epic_id: 'relay-hardening' });

      await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(reads + 1));
    },
  );

  it('renders the decision opened in place beside the plan, and closes back to it', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(
      headPlan({ phase_state: 'waiting_for_you', needs_operator: true }),
    );
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([decision]);
    runtimeStore.update((s) => ({ ...s, openObject: { kind: 'decision', id: 'Q-007' } }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-in-place')).toContainElement(
      await screen.findByTestId('decision-detail'),
    );

    await fireEvent.click(screen.getByTestId('plan-in-place-close'));
    await waitFor(() => expect(get(runtimeStore).openObject).toBeNull());
    expect(screen.queryByTestId('decision-detail')).toBeNull();
    expect(screen.queryByTestId('plan-in-place')).toBeNull();
  });

  it('renders the completion report opened in place beside the plan', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue({
      plan_id: 'fix-relay',
    } as unknown as PlanCompletionReport);
    runtimeStore.update((s) => ({
      ...s,
      openObject: { kind: 'completion-report', id: 'fix-relay' },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.getByTestId('plan-in-place')).toBeInTheDocument();
    await waitFor(() => expect(document.querySelector('.completion-report')).not.toBeNull());
  });

  it('opens the completion report in place when its head link is activated', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(headPlan());
    vi.spyOn(apiClient, 'getPlanCompletion').mockResolvedValue({
      plan_id: 'fix-relay',
    } as unknown as PlanCompletionReport);
    runtimeStore.update((s) => ({
      ...s,
      selectedPlanEnded: {
        plan_id: 'fix-relay',
        outcome: 'merged',
        ended_at: '2026-10-16T11:20:00Z',
      },
    }));

    render(PlanView);
    await screen.findByTestId('plan-title');

    await fireEvent.click(screen.getByTestId('completion-report-link'));

    await waitFor(() =>
      expect(get(runtimeStore).openObject).toEqual({
        kind: 'completion-report',
        id: 'fix-relay',
      }),
    );
    expect(screen.getByTestId('plan-in-place')).toBeInTheDocument();
  });
});

describe('PlanView activity rows (PLAN-55 D3)', () => {
  const activityPlan: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'Fix Relay Transport',
    project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
    current_phase: 'execute',
    phase_state: 'running',
    instance_version: 1,
    needs_operator: false,
    duration_seconds: 7800,
    tokens_so_far: {
      total: 0,
      input: 0,
      output: 0,
      floor: false,
      tasks_total: 1,
      tasks_measured: 1,
      none_yet: false,
      not_measured: false,
    },
    current_position_path: ['execute'],
    nodes: [
      {
        node_id: 'execute',
        title: 'execute',
        kind: 'phase',
        state: 'running',
        run_count: 1,
        current_run: 1,
        duration_seconds: 1500,
        sub_nodes: [],
        leaf_tasks: [
          {
            task_id: 'TASK-003',
            role: 'implement',
            harness: 'claude',
            model: 'sonnet',
            attempt: 1,
            status: 'running',
            duration_seconds: 360,
            tokens_so_far: 48000,
          },
        ],
      },
    ],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    // The activity rows of a worker stand in the task's own level, not on the plan's page
    // (`plan-view-interaction.adoc#layout`).
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'task',
        selectedPlanId: 'fix-relay',
        selectedTaskId: 'TASK-003',
      }),
    );
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(activityPlan);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
  });

  it('draws a link by what it does and the id of its target, and a link without a target by what it does', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [
        journal(1, at(14, 3, 40), 'link', { link: { rel: 'yield', target: null } }, 'server'),
        journal(
          2,
          at(14, 3, 41),
          'link',
          { link: { rel: 'submit', target: 'TASK-003' } },
          'server',
        ),
        journal(3, at(14, 3, 42), 'link', { link: { rel: 'next', target: 'TASK-004' } }, 'server'),
      ],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    expect(activityRowTexts()).toEqual([
      ['14:03:40', 'link', 'yields'],
      ['14:03:41', 'link', 'submits TASK-003'],
      // A relation outside the six the journal knows prints as it came.
      ['14:03:42', 'link', 'next TASK-004'],
    ]);
  });

  it('shows the catalogue word of the kind beside its decorative icon', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [
        journal(1, at(14, 2, 14), 'tool_call', {
          tool: { name: 'read', target: 'pm-relay/src/main/java/Transport.java' },
        }),
      ],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    const kind = screen.getByTestId('activity-kind');
    expect(kind).toHaveTextContent(/^tool$/);
    expect(kind).not.toHaveAttribute('role');
    expect(kind).not.toHaveAttribute('aria-label');
    expect(kind.querySelector('[data-icon]')).toHaveAttribute('aria-hidden', 'true');
  });
});

describe('PlanView tab set and column layout (PLAN-55 D2)', () => {
  const capturedPlan: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'Fix Relay Transport',
    project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
    current_phase: 'execute',
    phase_state: 'running',
    instance_version: 1,
    needs_operator: false,
    duration_seconds: 7800,
    tokens_so_far: {
      total: 412000,
      input: 380000,
      output: 32000,
      floor: false,
      tasks_total: 5,
      tasks_measured: 5,
      none_yet: false,
      not_measured: false,
    },
    current_position_path: ['execute'],
    nodes: [
      {
        node_id: 'execute',
        title: 'execute',
        kind: 'phase',
        state: 'running',
        run_count: 1,
        current_run: 1,
        duration_seconds: 1500,
        sub_nodes: [],
        leaf_tasks: [
          {
            task_id: 'TASK-003',
            role: 'implement',
            harness: 'claude',
            model: 'sonnet',
            attempt: 1,
            status: 'running',
            duration_seconds: 360,
            tokens_so_far: 48000,
          },
        ],
      },
    ],
    change: { files: 12, insertions: 340, deletions: 27, unplanned: 2 },
  };

  const intentRecord: PlanIntentRecord = {
    plan_id: 'fix-relay',
    revision: 3,
    goal: 'Make the relay reconnect without losing queued events.',
    criteria: [],
    non_goals: [],
    decisions: [],
    open_questions: [],
    deferred: [],
    builder_check: { resolution: 'pending', questions: [] },
  };

  const outlineRecord: OutlineRecord = {
    plan_id: 'fix-relay',
    revision: 2,
    summary: 'The relay reconnects.',
    deliverables: [],
  };

  /**
   * @param overrides the members this case changes
   * @returns the plan intent record the runtime serves, with those members
   */
  function intent(overrides: Partial<PlanIntentRecord> = {}): PlanIntentRecord {
    return { ...intentRecord, ...overrides };
  }

  /**
   * @param overrides the members this case changes
   * @returns the outline record the runtime serves, with those members
   */
  function outline(overrides: Partial<OutlineRecord> = {}): OutlineRecord {
    return { ...outlineRecord, ...overrides };
  }

  beforeEach(() => {
    vi.restoreAllMocks();
    runtimeStore.set(makeRuntimeState({ currentRoute: 'plan', selectedPlanId: 'fix-relay' }));
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(capturedPlan);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      task_id: 'TASK-003',
      role: 'implement',
      harness: 'claude',
      model: 'sonnet',
      attempt: 1,
      duration_seconds: 360,
      tokens_so_far: 48000,
      entries: [],
    });
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue(outlineRecord);
    vi.spyOn(apiClient, 'getPlanChanges').mockResolvedValue({
      plan_id: 'fix-relay',
      state: 'captured',
      head: '9f3c2ab41d7e',
      base_ref: 'main',
      files: [
        {
          path: 'pm-relay/src/main/java/Transport.java',
          status: 'modified',
          added: 48,
          removed: 12,
          binary: false,
          unplanned: false,
        },
      ],
    });
    vi.spyOn(apiClient, 'getPlanChangeFile').mockResolvedValue({
      path: 'pm-relay/src/main/java/Transport.java',
      hunks: [],
      binary: false,
      truncated: false,
    });
  });

  it('draws exactly the three tabs', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');

    const tabs = screen.getAllByRole('tab');
    expect(tabs.map((tab) => tab.textContent?.trim())).toEqual(['Process', 'Intent', 'Changes']);
  });

  it('opens the Intent tab from its address with the three panels in order', async () => {
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    const intent = await screen.findByTestId('plan-intent-panel');
    const builder = screen.getByTestId('builder-check');
    const outline = await screen.findByTestId('outline-panel');

    expect(intent.compareDocumentPosition(builder) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(
      builder.compareDocumentPosition(outline) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('says the intent is not written and shows no panel when refine wrote no record', async () => {
    vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(null);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(await screen.findByTestId('plan-intent-none')).toHaveTextContent(
      'Refine has not written the intent yet.',
    );
    expect(screen.queryByTestId('plan-intent-panel')).toBeNull();
    expect(screen.queryByTestId('outline-panel')).toBeNull();
  });

  it('says the intent read failed instead of claiming refine wrote nothing', async () => {
    vi.spyOn(apiClient, 'getPlanIntent').mockRejectedValue(new Error('503'));
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(await screen.findByTestId('error-state')).toBeInTheDocument();
    expect(screen.queryByTestId('plan-intent-none')).toBeNull();
  });

  it('keeps the held tab and offers a retry when a live re-read fails', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    const read = vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('builder-check')).toBeInTheDocument();

    // From here every read fails: the tab's own re-read and the panels' alike.
    read.mockRejectedValue(new ClientError('network_offline'));
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }

    expect(await screen.findByTestId('plan-intent-refresh-failed')).toHaveTextContent(
      'The machine is not reachable',
    );
    // The tab keeps its panels: a failed re-read is said beside the read, never as a blank page.
    const tab = screen.getByTestId('plan-intent-panel-tab');
    expect(within(tab).getByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(within(tab).queryByTestId('error-state')).toBeNull();

    const before = read.mock.calls.length;
    await fireEvent.click(screen.getByTestId('plan-intent-refresh-retry'));
    await waitFor(() => expect(read.mock.calls.length).toBeGreaterThan(before));
  });

  it('draws one failed-read notice and one retry when both reads fail on a live event', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    const intentRead = vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    const outlineRead = vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();

    intentRead.mockReset();
    outlineRead.mockReset();
    intentRead.mockRejectedValue(new ClientError('network_offline'));
    outlineRead.mockRejectedValue(new ClientError('network_offline'));
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    await Promise.resolve();
    await Promise.resolve();
    await tick();

    // One outage, one notice: the tab says it once, whichever record failed.
    const notices = screen.getAllByTestId(/refresh-failed/);
    expect(notices).toHaveLength(1);
    expect(notices[0]).toHaveTextContent('The record could not be read');
    expect(screen.getAllByTestId(/refresh-retry/)).toHaveLength(1);
    // Both records stay on screen: a failed refresh is said beside them, never as a blank tab.
    expect(screen.getByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(screen.getByTestId('outline-panel')).toBeInTheDocument();

    intentRead.mockClear();
    outlineRead.mockClear();
    intentRead.mockResolvedValue(intentRecord);
    outlineRead.mockResolvedValue(outlineRecord);
    await fireEvent.click(screen.getByTestId('plan-intent-refresh-retry'));
    await waitFor(() => expect(screen.queryByTestId('plan-intent-refresh-failed')).toBeNull());
    expect(intentRead).toHaveBeenCalledTimes(1);
    expect(outlineRead).toHaveBeenCalledTimes(1);
  });

  it('reads each record once for one phase change of the plan', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    const intentRead = vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    const outlineRead = vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();
    intentRead.mockClear();
    outlineRead.mockClear();

    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }

    await waitFor(() => expect(intentRead).toHaveBeenCalledTimes(1));
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(1));
    await tick();
    expect(intentRead).toHaveBeenCalledTimes(1);
    expect(outlineRead).toHaveBeenCalledTimes(1);
  });

  it('draws no builder-check section for a record that carries none', async () => {
    vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue({
      ...intentRecord,
      builder_check: undefined,
    });
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();
    expect(screen.queryByTestId('builder-check')).toBeNull();
  });

  it('draws the one notice when only the outline fails on a refresh', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    const intentRead = vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    const outlineRead = vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();
    intentRead.mockClear();
    outlineRead.mockClear();

    outlineRead.mockRejectedValue(new ClientError('network_offline'));
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(1));

    // The intent refresh succeeded, so the notice is the outline's; the outline's read ran.
    const notices = await screen.findAllByTestId(/refresh-failed/);
    expect(notices).toHaveLength(1);
    expect(notices[0]).toHaveTextContent('The machine is not reachable');
    expect(screen.getByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(screen.getByTestId('outline-panel')).toBeInTheDocument();

    outlineRead.mockResolvedValue(outlineRecord);
    intentRead.mockClear();
    outlineRead.mockClear();
    await fireEvent.click(screen.getByTestId('plan-intent-refresh-retry'));
    await waitFor(() => expect(screen.queryByTestId('plan-intent-refresh-failed')).toBeNull());
    expect(intentRead).toHaveBeenCalledTimes(1);
    expect(outlineRead).toHaveBeenCalledTimes(1);
  });

  it('announces the outline’s failed first read and offers a retry that reads it again', async () => {
    const outlineRead = vi
      .spyOn(apiClient, 'getPlanOutline')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    // The error stands in the outline's place, inside the Intent tab and not in the intent panel,
    // and it is announced: it arrived after the page was shown.
    const tab = screen.getByTestId('plan-intent-panel-tab');
    const error = await within(tab).findByTestId('error-state');
    expect(error).toHaveAttribute('role', 'alert');
    expect(screen.getByTestId('plan-intent-panel').contains(error)).toBe(false);
    expect(screen.queryByText('The outline has not been written yet.')).toBeNull();

    // The retry the error offers reads the outline again, and the panel takes the error's place.
    await fireEvent.click(within(error).getByRole('button', { name: 'Try again' }));

    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();
    expect(within(tab).queryByTestId('error-state')).toBeNull();
    expect(outlineRead).toHaveBeenCalledTimes(2);
  });

  it('says the record changed only for a runtime event, not for a reopened tab', async () => {
    const intentRead = vi
      .spyOn(apiClient, 'getPlanIntent')
      .mockResolvedValueOnce(intentRecord)
      .mockResolvedValue({ ...intentRecord, revision: 4 });
    const outlineRead = vi
      .spyOn(apiClient, 'getPlanOutline')
      .mockResolvedValueOnce(outlineRecord)
      .mockResolvedValue({ ...outlineRecord, revision: 3 });
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();

    // Leave the tab and come back: the newer records arrive without the runtime reporting a change.
    await fireEvent.click(screen.getByRole('tab', { name: 'Process' }));
    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    await waitFor(() => expect(intentRead).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(2));
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(screen.queryByTestId('plan-intent-changed')).toBeNull();
  });

  it('does not carry a change announcement out of a read that ended with no intent record (D3, L2-4)', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    const intentRead = vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue(intentRecord);
    const outlineRead = vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();

    // A runtime event asks for a change to be said; the read of plan A ends with no intent record.
    intentRead.mockResolvedValue(null);
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    expect(await screen.findByTestId('plan-intent-none')).toBeInTheDocument();

    // A revisit of the tab reads again without claiming a runtime change. The announcement the
    // earlier read never said belongs to that read and must not be made here. (A switch to another
    // plan reads afresh — its `intentSettled` is false — so the carried flag could not be observed
    // there.)
    intentRead.mockResolvedValue(intent({ revision: 4 }));
    outlineRead.mockResolvedValue(outline({ revision: 5 }));
    await fireEvent.click(screen.getByRole('tab', { name: 'Process' }));
    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(2));
    await tick();
    await tick();
    expect(screen.queryByTestId('plan-intent-changed')).toBeNull();
  });

  it('names the intent tab’s wait by its full phrase, not the bare noun', async () => {
    let answer: ((value: PlanIntentRecord | null) => void) | undefined;
    vi.spyOn(apiClient, 'getPlanIntent').mockReturnValue(
      new Promise<PlanIntentRecord | null>((resolve) => {
        answer = resolve;
      }),
    );
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    const waiting = await screen.findByTestId('plan-intent-loading');
    const status = within(waiting).getByRole('status');
    expect(status).toHaveAccessibleName('Loading the intent and its outline…');
    expect(status).not.toHaveAccessibleName('Intent');

    answer?.(intentRecord);
  });

  it('says the record changed once at the tab when a refresh answers new revisions', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    vi.spyOn(apiClient, 'getPlanIntent')
      .mockResolvedValueOnce(intentRecord)
      .mockResolvedValue({ ...intentRecord, revision: 4 });
    vi.spyOn(apiClient, 'getPlanOutline')
      .mockResolvedValueOnce(outlineRecord)
      .mockResolvedValue({ ...outlineRecord, revision: 3 });
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();

    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }

    const changed = await screen.findByTestId('plan-intent-changed');
    expect(changed).toHaveTextContent('the record changed');
    expect(screen.getAllByText('the record changed')).toHaveLength(1);
  });

  it('says the record changed although a tab read overtook the event’s read', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    let releaseEventRead: ((value: PlanIntentRecord | null) => void) | undefined;
    vi.spyOn(apiClient, 'getPlanIntent')
      .mockResolvedValueOnce(intentRecord)
      // The event's own read waits …
      .mockReturnValueOnce(
        new Promise<PlanIntentRecord | null>((resolve) => {
          releaseEventRead = resolve;
        }),
      )
      // … while the tab read that overtakes it answers the newer revision.
      .mockResolvedValue({ ...intentRecord, revision: 4 });
    vi.spyOn(apiClient, 'getPlanOutline')
      .mockResolvedValueOnce(outlineRecord)
      .mockResolvedValue({ ...outlineRecord, revision: 3 });
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();

    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    await tick();

    // Leave the tab and come back: a newer read overtakes the event's own.
    await fireEvent.click(screen.getByRole('tab', { name: 'Process' }));
    await fireEvent.click(screen.getByRole('tab', { name: 'Intent' }));

    // The newest read answers the newer revision and says the change, although only the overtaken
    // read was the runtime's event.
    expect(await screen.findByTestId('plan-intent-changed')).toHaveTextContent(
      'the record changed',
    );

    // The overtaken answer lands last and changes nothing.
    releaseEventRead?.(intentRecord);
    await tick();
    expect(screen.getByTestId('plan-intent-changed')).toHaveTextContent('the record changed');
  });

  it('keeps the newer records when the older read answers after a newer one', async () => {
    const listeners: Array<(event: string, data?: unknown) => void> = [];
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      listeners.push(callback as (event: string, data?: unknown) => void);
      return () => {};
    });
    let intentFirst: ((value: PlanIntentRecord | null) => void) | undefined;
    let intentSecond: ((value: PlanIntentRecord | null) => void) | undefined;
    let intentThird: ((value: PlanIntentRecord | null) => void) | undefined;
    let outlineSecond: ((value: OutlineRecord | null) => void) | undefined;
    let outlineThird: ((value: OutlineRecord | null) => void) | undefined;
    const intentRead = vi
      .spyOn(apiClient, 'getPlanIntent')
      .mockResolvedValueOnce(intentRecord)
      .mockReturnValueOnce(new Promise((resolve) => (intentFirst = resolve)))
      .mockReturnValueOnce(new Promise((resolve) => (intentSecond = resolve)))
      .mockReturnValueOnce(new Promise((resolve) => (intentThird = resolve)))
      .mockResolvedValue(intentRecord);
    const outlineRead = vi
      .spyOn(apiClient, 'getPlanOutline')
      .mockResolvedValueOnce(outlineRecord)
      .mockReturnValueOnce(new Promise((resolve) => (outlineSecond = resolve)))
      .mockReturnValueOnce(new Promise((resolve) => (outlineThird = resolve)))
      .mockResolvedValue(outlineRecord);
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    expect(await screen.findByTestId('plan-intent-panel')).toBeInTheDocument();
    expect(await screen.findByTestId('outline-panel')).toBeInTheDocument();

    // Two refreshes start before either intent read answers.
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    await waitFor(() => expect(intentRead).toHaveBeenCalledTimes(3));

    // The newer read answers first: the accepted record, then its outline read.
    intentSecond?.(intent({ revision: 5 }));
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(2));
    // The older intent read answers last; its continuation must not overwrite the newer record.
    intentFirst?.(intent({ revision: 4 }));
    await Promise.resolve();
    await Promise.resolve();
    await tick();
    expect(screen.getByTestId('intent-head')).toHaveTextContent('revision 5');

    // A third refresh supersedes the second one's outline read.
    for (const listener of listeners) {
      listener('phase.changed', { plan_id: 'fix-relay' });
    }
    await waitFor(() => expect(intentRead).toHaveBeenCalledTimes(4));
    intentThird?.(intent({ revision: 6 }));
    await waitFor(() => expect(outlineRead).toHaveBeenCalledTimes(3));
    outlineThird?.(
      outline({
        revision: 6,
        deliverables: [
          {
            number: 1,
            title: 'The newest outline.',
            intent_gloss: 'newest',
            affected_files: [],
            depends_on: [],
            satisfies: [],
          },
        ],
      }),
    );
    await waitFor(() =>
      expect(screen.getByTestId('outline-deliverable-1')).toHaveTextContent('The newest outline.'),
    );

    // The second refresh's older outline answers last: its continuation is dropped.
    outlineSecond?.(
      outline({
        revision: 5,
        deliverables: [
          {
            number: 1,
            title: 'The older outline.',
            intent_gloss: 'older',
            affected_files: [],
            depends_on: [],
            satisfies: [],
          },
        ],
      }),
    );
    await Promise.resolve();
    await Promise.resolve();
    await tick();
    expect(screen.getByTestId('intent-head')).toHaveTextContent('revision 6');
    expect(screen.getByTestId('outline-deliverable-1')).toHaveTextContent('The newest outline.');
    expect(screen.queryByText('The older outline.')).toBeNull();
  });

  it('lays the process side by side at a 720 px column and stacked at 719 px', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');

    const column = screen.getByTestId('object-page-main');
    const host = screen.getByTestId('plan-panel-host');
    reportBox(column, 720, 600);
    await tick();
    expect(host).toHaveAttribute('data-layout', 'side');

    reportBox(column, 719, 600);
    await tick();
    expect(host).toHaveAttribute('data-layout', 'stacked');

    // Stacked, the route is not cut at a fixed share of the column: the stacked content scrolls
    // while the route keeps its whole height (WR2-081).
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanView.svelte'));
    expect(ruleOf(stylesheet, ".plan-panel-host[data-layout='stacked'] .plan-content")).toMatch(
      /overflow-y:\s*auto;/,
    );
    expect(stylesheet).toMatch(
      /\.plan-panel-host\[data-layout='stacked'\] \.plan-tree-panel,\s*\.plan-panel-host\[data-layout='stacked'\] \.plan-detail-panel\s*\{[^}]*overflow:\s*visible;/,
    );
  });

  it('observes the column once, also across a read of the process (WC-179)', async () => {
    const getPlanProcess = vi
      .spyOn(apiClient, 'getPlanProcess')
      .mockImplementation(async () => ({ ...capturedPlan }));
    let onEvent: ((event: string, data?: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    const observe = vi.spyOn(globalThis.ResizeObserver.prototype, 'observe');

    render(PlanView);
    await screen.findByTestId('plan-title');
    const column = screen.getByTestId('object-page-main');
    const observed = (): number =>
      observe.mock.calls.filter(([target]) => target === column).length;
    await waitFor(() => expect(observed()).toBe(1));

    // Every event of the runtime reads the process again and replaces the plan the view holds.
    onEvent?.('activity.changed');
    await waitFor(() => expect(getPlanProcess).toHaveBeenCalledTimes(2));
    await tick();
    await tick();

    // The column is the same element: it is still measured, by the observer it had.
    expect(observed()).toBe(1);
    reportBox(column, 720, 600);
    await tick();
    expect(screen.getByTestId('plan-panel-host')).toHaveAttribute('data-layout', 'side');
  });

  it('re-measures the column when the object page is replaced for a task and back', async () => {
    const observe = vi.spyOn(globalThis.ResizeObserver.prototype, 'observe');
    const unobserve = vi.spyOn(globalThis.ResizeObserver.prototype, 'unobserve');
    render(PlanView);
    await screen.findByTestId('plan-title');
    const planMain = screen.getByTestId('object-page-main');
    await waitFor(() =>
      expect(observe.mock.calls.some(([target]) => target === planMain)).toBe(true),
    );

    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));
    await screen.findByTestId('task-column');
    // The plan becomes the compact list column beside the task: its object page is a new element
    // and the observer must measure that one now, leaving the old main behind.
    const compactPlan = screen.getByTestId('plan-list-column');
    const compactMain = compactPlan.querySelector<HTMLElement>('[data-testid="object-page-main"]');
    expect(compactMain).not.toBeNull();
    await waitFor(() =>
      expect(observe.mock.calls.some(([target]) => target === compactMain)).toBe(true),
    );
    expect(unobserve.mock.calls.some(([target]) => target === planMain)).toBe(true);
  });

  it('lays the changes side by side at a 720 px column and stacked at 719 px', async () => {
    render(PlanView);
    await screen.findByTestId('plan-title');

    await fireEvent.click(screen.getByTestId('plan-change-size'));
    const column = screen.getByTestId('object-page-main');
    const host = screen.getByTestId('plan-panel-host');

    reportBox(column, 720, 600);
    await tick();
    expect(host).toHaveAttribute('data-layout', 'side');
    expect(screen.getByTestId('plan-changes').querySelector('.plan-changes__body')).toHaveClass(
      'plan-changes__body--wide',
    );

    reportBox(column, 719, 600);
    await tick();
    expect(host).toHaveAttribute('data-layout', 'stacked');
    expect(screen.getByTestId('plan-changes').querySelector('.plan-changes__body')).not.toHaveClass(
      'plan-changes__body--wide',
    );
  });

  it('drops file= when Changes becomes Process and restores the file from memory', async () => {
    runtimeStore.update((state) => ({
      ...state,
      objectTab: 'changes',
      changeFile: 'pm-relay/src/main/java/Transport.java',
    }));
    window.history.replaceState(
      {},
      '',
      '/plans/fix-relay?tab=changes&file=pm-relay%2Fsrc%2Fmain%2Fjava%2FTransport.java',
    );

    render(PlanView);
    await screen.findByTestId('plan-title');
    await screen.findByTestId('plan-changes');
    expect(window.location.search).toContain('file=');

    const processTab = screen.getAllByRole('tab')[0];
    await fireEvent.click(processTab);
    await waitFor(() => expect(get(runtimeStore).objectTab).toBe('process'));
    expect(window.location.search).not.toContain('file=');

    const changesTab = screen.getAllByRole('tab')[2];
    await fireEvent.click(changesTab);
    await waitFor(() => expect(get(runtimeStore).objectTab).toBe('changes'));
    expect(get(runtimeStore).changeFile).toBe('pm-relay/src/main/java/Transport.java');
    // The address carries the file the tab shows, not only the memory of the view.
    expect(new URL(window.location.href).searchParams.get('file')).toBe(
      'pm-relay/src/main/java/Transport.java',
    );
  });

  it('starts the Intent tab in its loading state before the first read answers', async () => {
    let answer: ((value: PlanIntentRecord | null) => void) | undefined;
    vi.spyOn(apiClient, 'getPlanIntent').mockReturnValue(
      new Promise<PlanIntentRecord | null>((resolve) => {
        answer = resolve;
      }),
    );
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(await screen.findByTestId('plan-intent-loading')).toBeInTheDocument();
    expect(screen.queryByTestId('plan-intent-none')).toBeNull();

    answer?.(intentRecord);
    await screen.findByTestId('plan-intent-panel');
    expect(screen.queryByTestId('plan-intent-loading')).toBeNull();
  });

  it('links a criterion’s deliverable to the outline’s fragment target', async () => {
    vi.spyOn(apiClient, 'getPlanIntent').mockResolvedValue({
      ...intentRecord,
      criteria: [{ id: 'C-1', text: 'The tab loads first', satisfies: [2] }],
    });
    vi.spyOn(apiClient, 'getPlanOutline').mockResolvedValue({
      ...outlineRecord,
      deliverables: [
        {
          number: 2,
          title: 'Intent tab',
          intent_gloss: 'The tab loads first.',
          affected_files: [],
          depends_on: [],
          satisfies: [],
        },
      ],
    });
    runtimeStore.update((state) => ({ ...state, objectTab: 'intent' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');

    render(PlanView);
    await screen.findByTestId('plan-title');

    const row = await screen.findByTestId('criterion-deliverables-C-1');
    const link = row.querySelector('a');
    expect(link).not.toBeNull();
    expect(link).toHaveAttribute('href', '#deliverable-2');
  });

  it('ends the activity feed when the task level is left through a part', async () => {
    const unsubscribe = vi.fn();
    const subscribe = vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(unsubscribe);
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);
    await screen.findByTestId('activity-feed');
    expect(subscribe).toHaveBeenCalled();

    // Selecting a part closes the task: the plan is the object column again and the stream ends
    // (`plan-view-interaction.adoc#addresses`).
    await fireEvent.click(screen.getByTestId('select-node-execute'));
    await waitFor(() => expect(unsubscribe).toHaveBeenCalled());
    expect(screen.queryByTestId('activity-feed')).toBeNull();
    expect(await screen.findByTestId('node-narrative')).toBeInTheDocument();
  });

  it('opens Process and replaces an address that names a tab of another object', async () => {
    // `access` is a settings tab: no tab of this view, so Process stands in and the address is rewritten.
    runtimeStore.update((state) => ({ ...state, objectTab: 'access' }));
    window.history.replaceState({}, '', '/plans/fix-relay?tab=access');

    render(PlanView);
    await screen.findByTestId('plan-title');

    await waitFor(() => expect(get(runtimeStore).objectTab).toBe('process'));
    expect(window.location.search).not.toContain('tab=access');
    expect(screen.queryByTestId('plan-changes')).toBeNull();
  });

  describe('the process tab’s rows', () => {
    it('names each outline row after the node it opens', async () => {
      useOutlineView();
      render(PlanView);

      const row = await screen.findByTestId('select-node-execute');
      expect(row).toHaveAccessibleName(/execute/);
      expect(row).toHaveAttribute('aria-expanded', 'true');
      expect(row).toHaveAttribute('aria-level', '1');
    });

    it('opens the task level when a task row of the outline is chosen', async () => {
      useOutlineView();
      render(PlanView);

      const row = await screen.findByTestId('task-TASK-003');
      expect(row).toHaveAttribute('role', 'treeitem');
      await fireEvent.click(row);
      expect(get(runtimeStore).currentRoute).toBe('task');
    });
  });

  describe('Up link at every width and parent isolation (PLAN-209 D3)', () => {
    const originalMatchMedia = window.matchMedia;
    const samplePlan: ProcessTree = {
      plan_id: 'fix-relay',
      title: 'fix-relay',
      project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
      current_phase: 'execute',
      phase_state: 'running',
      instance_version: 1,
      needs_operator: false,
      duration_seconds: 100,
      tokens_so_far: {
        total: 100,
        input: 80,
        output: 20,
        floor: false,
        tasks_total: 1,
        tasks_measured: 1,
        none_yet: false,
        not_measured: false,
      },
      current_position_path: ['execute', 'TASK-003'],
      nodes: [
        {
          node_id: 'execute',
          title: 'execute',
          kind: 'phase',
          state: 'running',
          run_count: 1,
          current_run: 1,
          duration_seconds: 100,
          sub_nodes: [],
          leaf_tasks: [
            {
              task_id: 'TASK-003',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'running',
              duration_seconds: 50,
              tokens_so_far: 50,
            },
          ],
        },
      ],
    };

    function mockViewportWidth(narrow: boolean): void {
      window.matchMedia = vi.fn().mockReturnValue({
        matches: narrow,
        addEventListener: () => {},
        removeEventListener: () => {},
      }) as unknown as typeof window.matchMedia;
    }

    beforeEach(() => {
      vi.restoreAllMocks();
      resetChatStores();
      window.history.replaceState({}, '', '/plans/fix-relay');
      runtimeStore.set(
        makeRuntimeState({
          isInitialized: true,
          isPaired: true,
          isOnboarded: true,
          deviceLabel: 'test',
          machineName: 'test-mac',
          currentRoute: 'plan',
          selectedPlanId: 'fix-relay',
          selectedEpicId: 'relay-hardening',
          selectedTaskId: null,
        }),
      );
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        plans: [],
        epics: [],
        alongside_landings: [],
      });
      vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
        task_id: 'TASK-003',
        role: 'implement',
        harness: 'claude',
        model: 'sonnet',
        attempt: 1,
        duration_seconds: 50,
        tokens_so_far: 50,
        entries: [],
      });
      vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
    });

    afterEach(() => {
      cleanup();
      window.matchMedia = originalMatchMedia;
    });

    it('keeps Up visible at wide width when the plan fails to load and no list column stands', async () => {
      mockViewportWidth(false);
      vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(
        Object.assign(new Error('scope_not_found'), { status: 404 }),
      );
      window.history.replaceState({}, '', '/plans/unknown-plan');
      runtimeStore.update((state) => ({
        ...state,
        selectedPlanId: 'unknown-plan',
        selectedEpicId: null,
        selectedProjectId: null,
        currentProcessTree: null,
      }));

      render(PlanView);
      await screen.findByTestId('plan-error');

      expect(screen.queryByTestId('work-list-column')).toBeNull();
      const upWrap = screen.getByTestId('plan-view-up');
      expect(within(upWrap).getByTestId('up-link')).toHaveAttribute('href', '/overview');
    });

    it('shows Up immediately at narrow width while the first plan read is in flight', () => {
      mockViewportWidth(true);
      vi.spyOn(apiClient, 'getPlanProcess').mockReturnValue(new Promise(() => {}));
      runtimeStore.update((state) => ({
        ...state,
        selectedPlanId: 'fix-relay',
        selectedEpicId: null,
        selectedProjectId: null,
        currentProcessTree: null,
      }));

      render(PlanView);

      expect(screen.getByTestId('plan-loading')).toBeInTheDocument();
      const upWrap = screen.getByTestId('plan-view-up');
      expect(within(upWrap).getByTestId('up-link')).toHaveAttribute('href', '/overview');
    });

    it('names the parent from a cached tree of the shown plan during the first read', () => {
      mockViewportWidth(true);
      vi.spyOn(apiClient, 'getPlanProcess').mockReturnValue(new Promise(() => {}));
      runtimeStore.update((state) => ({
        ...state,
        selectedPlanId: 'fix-relay',
        selectedEpicId: null,
        selectedProjectId: null,
        currentProcessTree: {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients', link: '' },
          epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', link: '' },
        } as unknown as ProcessTree,
      }));

      render(PlanView);

      // L3-2: the cached tree of the *same object* is enough while the read is pending, so the Up
      // names the project's epic instead of the lens.
      expect(screen.getByTestId('plan-loading')).toBeInTheDocument();
      const upWrap = screen.getByTestId('plan-view-up');
      expect(within(upWrap).getByTestId('up-link')).toHaveAttribute(
        'href',
        '/epics/relay-hardening',
      );
    });

    it('carries one Up on the task level at wide width, in the work list column', async () => {
      mockViewportWidth(false);
      window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'task',
        selectedTaskId: 'TASK-003',
      }));

      render(PlanView);
      await screen.findByTestId('task-column');

      // The object column's head carries no second path (`navigation.adoc#up`): the one Up is the
      // work list column's, and it leads from the plans list to the epic.
      expect(screen.queryByTestId('plan-view-up')).toBeNull();
      const upLink = screen.getByTestId('up-link');
      expect(upLink).toHaveAttribute('href', '/epics/relay-hardening');
    });

    it('keeps a task level’s Up during its pending first read', async () => {
      mockViewportWidth(true);
      vi.spyOn(apiClient, 'getPlanProcess').mockReturnValue(new Promise(() => {}));
      window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'task',
        selectedTaskId: 'TASK-003',
        currentProcessTree: null,
      }));

      render(PlanView);

      // L3-2 holds on the task level too: the chain already knows the plan, so the way back stands
      // while the read is pending, and the task column's own Up takes over once it has loaded.
      expect(screen.getByTestId('plan-loading')).toBeInTheDocument();
      const upWrap = screen.getByTestId('plan-view-up');
      expect(within(upWrap).getByTestId('up-link')).toHaveAttribute('href', '/plans/fix-relay');
    });

    it('drops the previous plan’s captured change when the plan switches', async () => {
      mockViewportWidth(false);
      let emit: ((event: string, data: unknown) => void) | null = null;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
        emit = handler;
        return () => {};
      });
      const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);

      render(PlanView);
      await screen.findByTestId('plan-title');

      // The stream announces a capture of the plan on screen.
      emit!('plan.change_captured', {
        plan_id: 'fix-relay',
        head: 'a1b2c3d4e5f6a',
        files_total: 13,
        insertions_total: 350,
        deletions_total: 27,
        unplanned_total: 2,
      });
      await tick();
      expect(screen.getByTestId('plan-change-size')).toHaveTextContent(
        '13 files · +350 −27 · 2 unplanned',
      );

      // Act: the view opens another plan, whose read carries no capture.
      getProcess.mockResolvedValue({ ...samplePlan, plan_id: 'other-plan' });
      runtimeStore.update((state) => ({ ...state, selectedPlanId: 'other-plan' }));

      // Assert: the size the previous plan announced is gone the moment its plan is replaced, so
      // Changes cannot show the old capture's figures under the new plan.
      await waitFor(() => expect(screen.queryByTestId('plan-change-size')).toBeNull());
      expect(screen.queryByRole('tab', { name: 'Changes' })).toBeNull();
    });

    it('keeps the task level’s Up in its own column where the window shows it alone, pointing back to the plan', async () => {
      window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'task',
        selectedTaskId: 'TASK-003',
      }));

      render(PlanView);
      await screen.findByTestId('task-column');
      reportBox(screen.getByTestId('triage-page'), 700, 800);

      const upWrap = await screen.findByTestId('plan-view-up');
      expect(within(upWrap).getByTestId('up-link')).toHaveAttribute('href', '/plans/fix-relay');
      expect(screen.getAllByTestId('up-link')).toHaveLength(1);
      expect(screen.queryByTestId('plan-list-column')).toBeNull();
    });

    it('leads Up from the plan’s list column to the plan’s parent while its task is the object beside it (WR2-001)', async () => {
      window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'task',
        selectedTaskId: 'TASK-003',
      }));

      render(PlanView);
      await screen.findByTestId('task-column');
      // Room for one list beside the object: the plan and its task, the work list hidden.
      reportBox(screen.getByTestId('triage-page'), 900, 800);

      const upWrap = await screen.findByTestId('plan-view-up');
      expect(screen.getByTestId('plan-list-column')).toBeInTheDocument();
      expect(screen.queryByTestId('work-list-column')).toBeNull();
      expect(within(upWrap).getByTestId('up-link')).not.toHaveAttribute('href', '/plans/fix-relay');
      expect(screen.getAllByTestId('up-link')).toHaveLength(1);
    });

    it('ignores stale selectedProjectId and stale currentProcessTree while switching plans', async () => {
      mockViewportWidth(false);
      const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);
      const getDetail = vi.spyOn(apiClient, 'getProjectDetail');

      render(PlanView);
      await screen.findByTestId('plan-title');
      await screen.findByTestId('work-list-column');
      getDetail.mockClear();

      getProcess.mockReturnValue(new Promise(() => {}));
      runtimeStore.update((state) => ({
        ...state,
        selectedPlanId: 'other-plan',
        selectedProjectId: 'stale-proj',
      }));
      await tick();

      // The column keeps the project of the plan it showed, never the stale one, and the stale tree
      // is no part of the loading view.
      expect(screen.getByTestId('work-list-column')).toBeInTheDocument();
      expect(getDetail).not.toHaveBeenCalledWith('stale-proj');
      expect(screen.getByTestId('plan-loading')).toBeInTheDocument();
    });

    it('keeps the work list column mounted across an in-place switch', async () => {
      mockViewportWidth(false);
      let answer: ((value: ProcessTree) => void) | undefined;
      const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);
      const getDetail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        plans: [],
        epics: [],
        alongside_landings: [],
      });

      render(PlanView);
      await screen.findByTestId('plan-title');
      const column = await screen.findByTestId('work-list-column');
      column.scrollTop = 120;

      getProcess.mockReturnValue(
        new Promise<ProcessTree>((resolve) => {
          answer = resolve;
        }),
      );
      runtimeStore.update((state) => ({ ...state, selectedPlanId: 'other-plan' }));
      await tick();

      // Pending: the column does not leave, it keeps the scroll, and it reads nothing again.
      expect(screen.getByTestId('work-list-column')).toBe(column);
      expect(column.isConnected).toBe(true);
      expect(column.scrollTop).toBe(120);
      expect(getDetail).toHaveBeenCalledTimes(1);

      // The same project's plan answers: still the column the person scrolled.
      answer?.({ ...samplePlan, plan_id: 'other-plan', title: 'other-plan' });
      await waitFor(() => expect(screen.getByTestId('plan-title')).toHaveTextContent('other-plan'));
      expect(screen.getByTestId('work-list-column')).toBe(column);
      expect(getDetail).toHaveBeenCalledTimes(1);
    });

    it('shows no work list of the plan left behind when the new plan’s read is rejected', async () => {
      mockViewportWidth(false);
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);
      vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        plans: [],
        epics: [],
        alongside_landings: [],
      });

      render(PlanView);
      await screen.findByTestId('work-list-column');

      // The switch's read is refused: nobody established the new plan's project, so the column of
      // the plan left behind must not stand under it.
      vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(new ClientError('network_offline'));
      runtimeStore.update((state) => ({ ...state, selectedPlanId: 'other-plan' }));

      await waitFor(() => expect(screen.queryByTestId('work-list-column')).toBeNull());
    });

    it('reads the other project’s list when a switch lands on a plan of that project', async () => {
      mockViewportWidth(false);
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(samplePlan);
      const getDetail = vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
        project_id: 'pm-mcp-clients',
        display_name: 'pm-mcp-clients',
        plans: [],
        epics: [],
        alongside_landings: [],
      });

      render(PlanView);
      await screen.findByTestId('plan-title');
      await screen.findByTestId('work-list-column');
      getDetail.mockClear();

      getDetail.mockResolvedValue({
        project_id: 'pm-mcp-core',
        display_name: 'pm-mcp-core',
        plans: [
          {
            plan_id: 'core-plan',
            title: 'Core plan',
            current_phase: 'execute',
            phase_state: 'running',
          },
        ],
        epics: [],
        alongside_landings: [],
      });
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        ...samplePlan,
        plan_id: 'other-plan',
        epic: null,
        project: { project_id: 'pm-mcp-core', display_name: 'pm-mcp-core' },
      });
      runtimeStore.update((state) => ({ ...state, selectedPlanId: 'other-plan' }));

      // The switch reads the new project, and the column lists the row only that read carries:
      // a regression that kept the old project's list would leave the row absent.
      await waitFor(() => expect(getDetail).toHaveBeenCalledWith('pm-mcp-core'));
      expect(await screen.findByTestId('work-item-core-plan')).toBeInTheDocument();
    });
  });
});

/**
 * A task is the plan's next level (`plan-view-interaction.adoc#layout`): the plan stands as the
 * list column with its compact head and the tree, and the task as the object column beside it.
 */
describe('PlanView on a task’s level', () => {
  const mockPlanForTask: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'fix-relay',
    project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
    epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
    current_phase: 'execute',
    phase_state: 'running',
    instance_version: 1,
    needs_operator: false,
    pull_request_number: 214,
    pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
    duration_seconds: 7800,
    tokens_so_far: {
      total: 412000,
      input: 380000,
      output: 32000,
      floor: false,
      tasks_total: 10,
      tasks_measured: 10,
      none_yet: false,
      not_measured: false,
    },
    current_position_path: ['execute', 'execute.envelope', 'TASK-003'],
    nodes: [
      {
        node_id: 'execute',
        title: 'execute',
        kind: 'phase',
        state: 'running',
        run_count: 1,
        current_run: 1,
        duration_seconds: 1500,
        sub_nodes: [],
        leaf_tasks: [
          {
            task_id: 'TASK-003',
            role: 'implement',
            harness: 'claude',
            model: 'sonnet',
            attempt: 1,
            status: 'running',
            duration_seconds: 360,
            tokens_so_far: 48000,
            off_track: { signal: 'repeating', action: 'shown', value: 5, threshold: 5 },
          },
        ],
      },
    ],
  };

  const mockTaskActivityForLevel: TaskActivity = {
    task_id: 'TASK-003',
    role: 'implement',
    harness: 'claude',
    model: 'sonnet',
    attempt: 1,
    duration_seconds: 360,
    tokens_so_far: 48000,
    off_track: { signal: 'repeating', action: 'shown', value: 5, threshold: 5 },
    entries: [
      journal(1, at(14, 2, 11), 'text', { text: 'Reading the relay transport.' }),
      journal(2, at(14, 2, 14), 'tool_call', { tool: { name: 'read', target: 'Transport.java' } }),
      journal(3, at(14, 2, 20), 'tool_call', { tool: { name: 'bash', target: './mvnw test' } }),
      journal(4, at(14, 3, 2), 'file_changed', { path: 'Transport.java' }, 'runtime'),
    ],
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'plan',
        selectedPlanId: 'fix-relay',
        selectedEpicId: 'relay-hardening',
        selectedTaskId: null,
      }),
    );
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlanForTask);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue(mockTaskActivityForLevel);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
  });

  afterEach(() => {
    cleanup();
  });

  it('opens a task on its own address, with the plan as the list column and no tab of the plan', async () => {
    useOutlineView();
    window.history.replaceState({}, '', '/plans/fix-relay');

    render(PlanView);
    await screen.findByTestId('plan-title');

    await fireEvent.click(await screen.findByTestId('task-TASK-003'));

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('task'));
    expect(window.location.pathname).toBe('/plans/fix-relay/tasks/TASK-003');
    expect(window.location.search).not.toContain('tab=');

    // The plan is the list column: the compact head and the tree, and none of its tabs.
    const list = await screen.findByTestId('plan-list-column');
    expect(within(list).getByTestId('object-page')).toHaveClass('object-page--compact');
    expect(within(list).getByTestId('plan-head')).toHaveTextContent('fix-relay');
    expect(within(list).getByTestId('process-tree')).toBeInTheDocument();
    expect(screen.queryByTestId('object-page-tabs')).toBeNull();
    expect(screen.queryByRole('tab')).toBeNull();

    // The task is the object column beside it.
    const column = await screen.findByTestId('task-column');
    expect(within(column).getByTestId('task-title')).toHaveTextContent('TASK-003');
    expect(within(column).getByTestId('activity-feed')).toBeInTheDocument();
  });

  it('opens the page of the plan with its chat from the compact card of the list column', async () => {
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
      chatOpen: false,
    }));
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    // The compact head shows one act: here the runtime offers the chat alone.
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      state: 'running',
      actions: [{ action: 'chat', available: true }],
    } as never);
    const request = vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve({
          id: 'C-0001',
          subject: { kind: 'plan', id: 'fix-relay' },
          role: { name: 'replan', model: 'sonnet' },
          scope: 'plan',
          state: 'chat.open',
          context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
          proposal: null,
          turns: [],
          before: null,
        }) as never;
      }
      return Promise.resolve(target.endsWith('/holds') ? [] : {}) as never;
    });

    render(PlanView);
    const list = await screen.findByTestId('plan-list-column');
    expect(screen.queryByTestId('side-column')).toBeNull();
    await fireEvent.click(await within(list).findByTestId('action-chat'));

    // The list column has no side column: the act opens the plan's own page, whose side column
    // holds the chat, and the task leaves the address.
    await waitFor(() => expect(window.location.pathname).toBe('/plans/fix-relay'));
    expect(window.location.search).toContain('chat=open');
    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(await screen.findByTestId('side-column')).toBeInTheDocument();
    await waitFor(() =>
      expect(request).toHaveBeenCalledWith('GET', '/api/v1/plans/fix-relay/chat'),
    );
  });

  it('returns to the plan’s tabs when the plan’s head is selected', async () => {
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);

    await fireEvent.click(await screen.findByTestId('plan-head'));

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('plan'));
    expect(window.location.pathname).toBe('/plans/fix-relay');
    await screen.findByTestId('object-page-tabs');
    expect(screen.queryByTestId('task-column')).toBeNull();
  });

  it('returns to the part the process is at when the plan’s head closes the task', async () => {
    useOutlineView();
    // The plan was loaded on a part (`node=`), so its address remembers one and the view's fallback
    // is empty: only the return from the task can name the part the plan shows.
    window.history.replaceState({}, '', '/plans/fix-relay?node=execute');
    runtimeStore.update((state) => ({ ...state, phaseNode: 'execute' }));

    render(PlanView);
    await screen.findByTestId('plan-title');
    await fireEvent.click(await screen.findByTestId('task-TASK-003'));
    await screen.findByTestId('activity-feed');

    await fireEvent.click(await screen.findByTestId('plan-head'));

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('plan'));
    // The returned address names no node: the view shows the part the process is at, never "select
    // something" while the tree shows an item (`plan-view-interaction.adoc#defaults`).
    expect(screen.queryByTestId('nothing-selected')).toBeNull();
    expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('execute');
    expect(get(runtimeStore).phaseNode).toBeNull();
  });

  it('closes the task and keeps the part’s node when a part of the list is selected', async () => {
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);

    await fireEvent.click(await screen.findByTestId('select-node-execute'));

    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('plan'));
    expect(window.location.pathname).toBe('/plans/fix-relay');
    expect(window.location.search).toContain('node=execute');
    expect(screen.queryByTestId('task-column')).toBeNull();
  });

  it('stands the activity rows and the off-track banner in the task’s column, not in the plan’s', async () => {
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);

    const column = await screen.findByTestId('task-column');
    expect(within(column).getByTestId('activity-feed')).toBeInTheDocument();
    expect(within(column).getByTestId('off-track-alert')).toHaveTextContent(/off track: repeating/);
    expect(within(column).getAllByTestId('activity-entry')).toHaveLength(4);

    const list = screen.getByTestId('plan-list-column');
    expect(within(list).queryByTestId('activity-feed')).toBeNull();
    expect(within(list).queryByTestId('activity-entry')).toBeNull();
    expect(within(list).queryByTestId('off-track-alert')).toBeNull();
  });

  it('shows no worker activity on the plan’s own page, whose selection is a part', async () => {
    window.history.replaceState({}, '', '/plans/fix-relay');

    render(PlanView);
    await screen.findByTestId('plan-title');

    expect(screen.queryByTestId('activity-feed')).toBeNull();
    expect(await screen.findByTestId('node-narrative')).toBeInTheDocument();
  });

  it('opens no activity stream while the task’s column cannot render', async () => {
    vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(new Error('scope_not_found'));
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);

    expect(await screen.findByTestId('plan-error')).toBeInTheDocument();
    expect(screen.queryByTestId('task-column')).toBeNull();
    expect(apiClient.subscribeTaskActivity).not.toHaveBeenCalled();
    expect(apiClient.getTaskActivity).not.toHaveBeenCalled();
  });

  it('retries a failed activity read on the next accepted refresh', async () => {
    let onRuntimeEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onRuntimeEvent = handler;
      return () => {};
    });
    const subscribe = vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
    const getActivity = vi
      .spyOn(apiClient, 'getTaskActivity')
      .mockRejectedValueOnce(new Error('boom'))
      .mockResolvedValue(mockTaskActivityForLevel);
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);
    await screen.findByTestId('task-column');
    await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(1));
    expect(subscribe).not.toHaveBeenCalled();

    // The next accepted read of the plan retries the read, so a transient failure never leaves the
    // column empty until the operator navigates away and back.
    onRuntimeEvent?.('phase.changed', {});
    await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(await screen.findByTestId('activity-feed')).toHaveTextContent('Reading the relay');
  });

  it('keeps the task’s feed across a refresh of any plan', async () => {
    let onRuntimeEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onRuntimeEvent = handler;
      return () => {};
    });
    const unsubscribe = vi.fn();
    const subscribe = vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(unsubscribe);
    const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlanForTask);
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);
    await screen.findByTestId('activity-feed');
    expect(subscribe).toHaveBeenCalledTimes(1);

    // A read of the same plan is the refresh the event asked for: it must leave the feed alone, so
    // a phase change elsewhere never closes and reopens the stream (`plan-view-interaction.adoc#addresses`).
    onRuntimeEvent?.('phase.changed', { plan: 'another-plan' });
    await waitFor(() => expect(getProcess).toHaveBeenCalledTimes(2));

    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(unsubscribe).not.toHaveBeenCalled();
    expect(screen.getAllByTestId('activity-entry')).toHaveLength(4);
  });

  it('closes one plan’s stream when another plan’s task opens and its read fails', async () => {
    const unsubscribe = vi.fn();
    const subscribe = vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(unsubscribe);
    const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlanForTask);
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);
    await screen.findByTestId('activity-feed');
    expect(subscribe).toHaveBeenCalledTimes(1);

    getProcess.mockRejectedValue(new Error('scope_not_found'));
    runtimeStore.update((state) => ({
      ...state,
      selectedPlanId: 'other-plan',
      selectedTaskId: 'TASK-009',
    }));

    // The old plan’s stream ends at once, and the failed read starts none.
    await waitFor(() => expect(unsubscribe).toHaveBeenCalled());
    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(screen.queryAllByTestId('activity-entry')).toHaveLength(0);
  });

  it('returns to the part the process is at after a refresh at the task level', async () => {
    let onRuntimeEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onRuntimeEvent = handler;
      return () => {};
    });
    const movedPlan: ProcessTree = {
      ...mockPlanForTask,
      current_position_path: ['finalize', 'TASK-004'],
      nodes: [
        { ...mockPlanForTask.nodes[0]!, state: 'done', leaf_tasks: [] },
        {
          node_id: 'finalize',
          title: 'finalize',
          kind: 'phase',
          state: 'running',
          run_count: 1,
          current_run: 1,
          duration_seconds: 30,
          sub_nodes: [],
          leaf_tasks: [],
        },
      ],
    };
    const getProcess = vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue(mockPlanForTask);
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'task',
      selectedTaskId: 'TASK-003',
    }));

    render(PlanView);
    await screen.findByTestId('task-column');

    // One refresh keeps the part the process was at; the next reports it has moved on. Neither may
    // leave a fall-back behind, so the return picks the part the process is at then
    // (`plan-view-interaction.adoc#defaults`).
    onRuntimeEvent?.('phase.changed', {});
    await waitFor(() => expect(getProcess).toHaveBeenCalledTimes(2));
    getProcess.mockResolvedValue(movedPlan);
    onRuntimeEvent?.('phase.changed', {});
    await waitFor(() => expect(getProcess).toHaveBeenCalledTimes(3));

    await fireEvent.click(await screen.findByTestId('plan-head'));
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('plan'));
    expect(await screen.findByTestId('node-narrative-title')).toHaveTextContent('finalize');
    expect(get(runtimeStore).phaseNode).toBeNull();
  });
});

describe('PlanView chat side column', () => {
  const chatResource = () => ({
    id: 'C-0001',
    subject: { kind: 'plan', id: 'fix-relay' },
    role: { name: 'replan', model: 'sonnet' },
    scope: 'plan',
    state: 'chat.open',
    context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
    proposal: null,
    turns: [],
    before: null,
  });

  beforeEach(() => {
    vi.restoreAllMocks();
    resetChatStores();
    window.history.replaceState({}, '', '/plans/fix-relay');
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'plan',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
        openDecisionsCount: 0,
        selectedPlanId: 'fix-relay',
        selectedEpicId: 'relay-hardening',
        selectedTaskId: null,
      }),
    );
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      plan_id: 'fix-relay',
      title: 'Fix Relay Transport',
      project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
      current_phase: 'execute',
      phase_state: 'running',
      instance_version: 1,
      needs_operator: false,
      tokens_so_far: {
        total: 100,
        input: 80,
        output: 20,
        floor: false,
        tasks_total: 1,
        tasks_measured: 1,
        none_yet: false,
        not_measured: false,
      },
      current_position_path: [],
      nodes: [],
    } as never);
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue([] as never);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation((_method, path) => {
      const target = String(path);
      if (target.endsWith('/chat')) {
        return Promise.resolve(chatResource()) as never;
      }
      if (target.endsWith('/actions')) {
        return Promise.resolve({ state: 'running' }) as never;
      }
      if (target.endsWith('/holds')) {
        return Promise.resolve([]) as never;
      }
      return Promise.resolve({}) as never;
    });
  });

  it("takes a dictation into the plan's chat, for the plan's project", async () => {
    const { sentFrom } = allowDictation();
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));
    render(PlanView);

    const field = await screen.findByRole('textbox', { name: 'Your message' });
    await screen.findByTestId('plan-title');

    expect((await sentFrom(field)).project).toBe('pm-mcp-clients');
  });

  it('opens the plan chat in the side column from chat=open and hides it by replacing the address', async () => {
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(PlanView);
    await screen.findByTestId('side-column');

    expect(screen.getByTestId('chat')).toBeInTheDocument();
    // The chat is a side column of the column window, beside the plan's own column.
    expect(screen.getByTestId('triage-page')).toContainElement(screen.getByTestId('side-column'));
    expect(screen.getByTestId('object-page')).not.toHaveClass('object-page--side');

    // A draft typed here stays with the chat across a hide (`chat.adoc#placement`).
    await fireEvent.input(screen.getByRole('textbox', { name: 'Your message' }), {
      target: { value: 'half a thought' },
    });

    const historyBefore = window.history.length;
    await fireEvent.click(
      within(screen.getByTestId('side-column')).getByRole('button', { name: 'Hide the chat' }),
    );

    await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
    expect(get(runtimeStore).chatOpen).toBe(false);
    expect(window.location.search).not.toContain('chat');
    expect(window.history).toHaveLength(historyBefore);

    await fireEvent.click(screen.getByTestId('action-chat'));
    await screen.findByTestId('side-column');
    expect(screen.getByRole('textbox', { name: 'Your message' })).toHaveValue('half a thought');
  });

  describe('the chat of an ended plan', () => {
    const ENDED_CHAT = '/api/v1/plans/fix-relay/chat';
    const subject = { kind: 'plan' as const, id: 'fix-relay' };

    /** Answers the plan's process as an ended one and the chat's requests with `answer`. */
    function arrangeEnded(answer: (method: string, address: string) => unknown) {
      vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
        plan_id: 'fix-relay',
        title: 'Fix Relay Transport',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
        epic: { epic_id: 'relay-hardening', title: 'relay-hardening' },
        current_phase: 'finalize',
        phase_state: 'ended',
        instance_version: 1,
        needs_operator: false,
        tokens_so_far: {
          total: 100,
          input: 80,
          output: 20,
          floor: false,
          tasks_total: 1,
          tasks_measured: 1,
          none_yet: false,
          not_measured: false,
        },
        current_position_path: [],
        nodes: [],
        duration_seconds: 100,
        ended: { outcome: 'merged', reason: null, ended_at: '2026-10-16T11:20:00Z' },
      });
      return vi.spyOn(apiClient, 'request').mockImplementation((method, path) => {
        const target = String(path);
        if (target.startsWith(ENDED_CHAT)) {
          return Promise.resolve(answer(method, target)) as never;
        }
        return Promise.resolve(target.endsWith('/holds') ? [] : {}) as never;
      });
    }

    it('stands in the side column of the page, and not in the panel of its acts', async () => {
      const pathEvents = vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const request = arrangeEnded(() => endedChat(subject));

      render(PlanView);
      await screen.findByTestId('plan-title');
      expect(screen.queryByTestId('side-column')).toBeNull();
      expect(screen.queryByTestId('chat')).toBeNull();
      await fireEvent.click(await screen.findByTestId('action-chat'));

      const column = await screen.findByTestId('side-column');
      expect(screen.getByTestId('triage-page')).toContainElement(column);
      const chat = await within(column).findByTestId('chat');
      // The one chat of the page is the column's: the panel of the plan's acts draws none.
      expect(screen.getAllByTestId('chat')).toEqual([chat]);
      expect(screen.getByTestId('object-page')).not.toContainElement(chat);
      expect(
        await within(column).findByText('You cancelled it: replaced by relay-v2.'),
      ).toBeInTheDocument();
      expect(within(column).getByText('read only: the archive stays as it is')).toBeInTheDocument();
      expect(request).toHaveBeenCalledWith('GET', ENDED_CHAT);
      expect(get(runtimeStore).chatOpen).toBe(true);
      expect(window.location.search).toContain('chat=open');
      // The chat about the archive is the only reader of the plan's stream: no live chat docked.
      expect(
        pathEvents.mock.calls.filter(([path]) => String(path) === '/api/v1/plans/fix-relay/events'),
      ).toHaveLength(1);
    });

    it('opens from the address, follows Back, and gives the focus to the chat act when hidden', async () => {
      arrangeEnded(() => endedChat(subject));
      runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

      render(PlanView);
      const column = await screen.findByTestId('side-column');
      await within(column).findByTestId('chat');

      // A browser Back clears the flag: the column the address opened closes with it.
      runtimeStore.update((state) => ({ ...state, chatOpen: false }));
      await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());

      runtimeStore.update((state) => ({ ...state, chatOpen: true }));
      await fireEvent.click(
        within(await screen.findByTestId('side-column')).getByRole('button', {
          name: 'Hide the chat',
        }),
      );

      await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
      expect(get(runtimeStore).chatOpen).toBe(false);
      // No act opened this chat, the address did: the focus goes to the page's chat act.
      await waitFor(() => expect(document.activeElement).toBe(screen.getByTestId('action-chat')));
    });

    it('starts the follow-up, links the entry it opened, and the card is gone after Accept', async () => {
      let accepted = false;
      const request = arrangeEnded((method, address) => {
        accepted = accepted || (method === 'POST' && address.endsWith('/proposal/accept'));
        return endedChat(subject, {
          proposal: followUpProposal(accepted ? { state: 'applied', entry_id: 'ent-7c1d' } : {}),
        });
      });
      const process = vi.mocked(apiClient.getPlanProcess);

      render(PlanView);
      await fireEvent.click(await screen.findByTestId('action-chat'));
      const column = await screen.findByTestId('side-column');
      const accept = await within(column).findByRole('button', { name: 'Start a plan with it' });
      // The card's second act is the chat's own word, as for every proposal.
      expect(within(column).getByRole('button', { name: 'Reject' })).toBeInTheDocument();
      expect(within(column).queryByRole('button', { name: 'Discard' })).toBeNull();
      expect(within(column).getByTestId('proposal-card')).toBeInTheDocument();
      const readsBefore = process.mock.calls.length;
      await fireEvent.click(accept);

      await waitFor(() =>
        expect(request).toHaveBeenCalledWith('POST', `${ENDED_CHAT}/proposal/accept`, {
          turn_id: 'T-0208',
        }),
      );
      const folded = await within(column).findByTestId('proposal-folded');
      expect(folded).toHaveTextContent(
        'A new plan is being started in pm-mcp-clients with this description, as entry ent-7c1d',
      );
      expect(within(folded).getByRole('link', { name: 'Open it' })).toHaveAttribute(
        'href',
        '/entries/ent-7c1d',
      );
      // The card folded into its line: no second Accept stands in the chat.
      expect(within(column).queryByTestId('proposal-card')).toBeNull();
      expect(within(column).queryByRole('button', { name: 'Start a plan with it' })).toBeNull();
      // The page reads the plan again, and the chat goes on.
      await waitFor(() => expect(process.mock.calls.length).toBeGreaterThan(readsBefore));
      expect(within(column).getByRole('textbox', { name: 'Your message' })).not.toBeDisabled();
    });

    it('does not read the plan again for a follow-up applied before the chat opened', async () => {
      arrangeEnded(() => endedChat(subject, { proposal: followUpProposal({ state: 'applied' }) }));
      const process = vi.mocked(apiClient.getPlanProcess);

      render(PlanView);
      await fireEvent.click(await screen.findByTestId('action-chat'));
      const readsBefore = process.mock.calls.length;

      expect(
        await within(await screen.findByTestId('side-column')).findByTestId('proposal-folded'),
      ).toHaveTextContent('A new plan is being started in pm-mcp-clients with this description');
      expect(process).toHaveBeenCalledTimes(readsBefore);
    });

    it('shows a refused follow-up and keeps the proposal open', async () => {
      arrangeEnded((method, address) => {
        if (method === 'POST' && address.endsWith('/proposal/accept')) {
          return Promise.reject(new Error('conflict'));
        }
        return endedChat(subject, { proposal: followUpProposal() });
      });

      render(PlanView);
      await fireEvent.click(await screen.findByTestId('action-chat'));
      const column = await screen.findByTestId('side-column');
      await fireEvent.click(
        await within(column).findByRole('button', { name: 'Start a plan with it' }),
      );

      expect(await within(column).findByTestId('chat-act-failure')).toHaveTextContent(
        'Could not accept the proposal.',
      );
      expect(within(column).getByTestId('proposal-card')).toBeInTheDocument();
    });

    it('answers a message in it, for the project of the plan', async () => {
      let emit: (event: string, data: unknown) => void = () => {};
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
        emit = onEvent as (event: string, data: unknown) => void;
        return () => {};
      });
      const request = arrangeEnded((_method, address) =>
        address.endsWith('/turns') ? { turn_id: 'T-0209' } : endedChat(subject),
      );
      const { sentFrom } = allowDictation();

      render(PlanView);
      await fireEvent.click(await screen.findByTestId('action-chat'));
      const column = await screen.findByTestId('side-column');
      const composer = await within(column).findByRole('textbox', { name: 'Your message' });
      expect((await sentFrom(composer)).project).toBe('pm-mcp-clients');
      await fireEvent.input(composer, { target: { value: 'What would a new attempt need?' } });
      await fireEvent.click(within(column).getByRole('button', { name: 'Send' }));

      await waitFor(() =>
        expect(request).toHaveBeenCalledWith(
          'POST',
          `${ENDED_CHAT}/turns`,
          expect.objectContaining({ text: 'What would a new attempt need?' }),
        ),
      );
      emit('chat.turn.completed', {
        chat_id: 'C-0003',
        turn_id: 'T-0210',
        kind: 'message',
        status: 'complete',
        untrusted: false,
        text: 'A regression test for the Codeberg provider.',
        refs: [],
        lines: [],
      });
      expect(
        await within(column).findByText('A regression test for the Codeberg provider.'),
      ).toBeInTheDocument();
    });
  });

  it('keeps the one chat in the side column when the page’s chat act is chosen again', async () => {
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(PlanView);
    const column = await screen.findByTestId('side-column');
    const chat = await within(column).findByTestId('chat');

    await fireEvent.click(await screen.findByTestId('action-chat'));

    expect(screen.getByTestId('side-column')).toBe(column);
    expect(screen.getAllByTestId('chat')).toEqual([chat]);
  });

  it('counts the replies that arrive while the plan chat is hidden on its act', async () => {
    let emit: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emit = onEvent;
      return () => {};
    });
    runtimeStore.update((state) => ({ ...state, chatOpen: true, chatTurn: null }));

    render(PlanView);
    await screen.findByTestId('side-column');
    await fireEvent.click(
      within(screen.getByTestId('side-column')).getByRole('button', { name: 'Hide the chat' }),
    );
    await waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());

    emit('chat.turn.completed', {
      chat_id: 'C-0001',
      turn_id: 'T-9002',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'A reply that arrived meanwhile.',
    });

    await waitFor(() =>
      expect(
        screen.getByTestId('action-chat').querySelector('[data-testid="count-badge"]'),
      ).not.toBeNull(),
    );
  });
});

describe('PlanView draws the entries of the activity journal (PLAN-34 D3)', () => {
  const task: TaskActivity = {
    task_id: 'TASK-003',
    role: 'implement',
    harness: 'claude',
    model: 'sonnet',
    attempt: 1,
    duration_seconds: 360,
    tokens_so_far: 48000,
    entries: [],
  };

  /** One entry of each kind of the journal, a kind no client knows, and a text the journal cut. */
  const allKinds: ActivityEntry[] = [
    journal(1, at(14, 2, 11), 'text', { text: "Reading the relay's transport." }),
    journal(2, at(14, 2, 14), 'tool_call', {
      tool: { name: 'read', target: 'pm-relay/Transport.java' },
    }),
    journal(3, at(14, 2, 15), 'tool_result', { result: { bytes: 2048, failed: false } }),
    journal(4, at(14, 2, 20), 'tool_call', { tool: { name: 'bash', target: './mvnw test' } }),
    journal(5, at(14, 2, 58), 'tool_result', { result: { bytes: 4096, failed: true } }),
    journal(6, at(14, 2, 59), 'tool_call', { tool: { name: 'read', target: 'A.java' } }),
    journal(7, at(14, 3, 2), 'file_changed', { path: 'pm-relay/Transport.java' }, 'runtime'),
    journal(8, at(14, 3, 5), 'turn', { stop_reason: 'tool_use', usage: { input_tokens: 1200 } }),
    journal(9, at(14, 3, 40), 'link', { link: { rel: 'submit', target: 'TASK-003' } }, 'server'),
    journal(10, at(14, 3, 41), 'question', { question_id: 'Q-014' }, 'server'),
    journal(11, at(14, 3, 50), 'answer_ack', { question_id: 'Q-014' }, 'server'),
    journal(
      12,
      at(14, 3, 55),
      'signal',
      { signal: { signal: 'repeating', action: 'nudge' } },
      'server',
    ),
    journal(
      13,
      at(14, 4, 0),
      'egress',
      { egress: { destination: 'registry.example.org:443' } },
      'server',
    ),
    journal(
      14,
      at(14, 4, 5),
      'model_differs',
      { launch_model: 'sonnet', served_model: 'sonnet-5.5' },
      'server',
    ),
    journal(15, at(14, 4, 10), 'attempt_end', { end: 'closed', unmapped_lines: 0 }, 'server'),
    journal(16, at(14, 4, 15), 'reasoning', { text: 'hidden' }),
    journal(17, at(14, 4, 20), 'text', { text: 'cut text', truncated: true }),
  ];

  /** The rows of {@link allKinds}: the clock, the word of the kind, and what the kind shows. */
  const allKindsRows = [
    ['14:02:11', 'wrote', "Reading the relay's transport."],
    ['14:02:14', 'tool', 'read pm-relay/Transport.java 2 KB'],
    ['14:02:20', 'tool', 'bash ./mvnw test failed · 4 KB'],
    ['14:02:59', 'tool', 'read A.java'],
    ['14:03:02', 'changed', 'pm-relay/Transport.java'],
    ['14:03:40', 'link', 'submits TASK-003'],
    ['14:03:41', 'asked', 'Q-014'],
    ['14:03:50', 'answer received', 'Q-014'],
    ['14:03:55', 'off track', 'repeating: nudged'],
    ['14:04:00', 'refused', 'connection to registry.example.org:443'],
    ['14:04:05', 'model', 'answered by sonnet-5.5 instead of sonnet'],
    ['14:04:10', 'ended', 'attempt 1: closed the task'],
    ['14:04:15', 'other', 'reasoning'],
    ['14:04:20', 'wrote', 'cut text …'],
  ];

  let emit: ((event: string, data: unknown) => void) | null = null;

  beforeEach(() => {
    vi.restoreAllMocks();
    emit = null;
    window.history.replaceState({}, '', '/plans/fix-relay/tasks/TASK-003');
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'task',
        selectedPlanId: 'fix-relay',
        selectedTaskId: 'TASK-003',
      }),
    );
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      plan_id: 'fix-relay',
      title: 'Fix Relay Transport',
      project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      current_phase: 'execute',
      phase_state: 'running',
      instance_version: 1,
      needs_operator: false,
      duration_seconds: 360,
      tokens_so_far: {
        total: 48000,
        input: 40000,
        output: 8000,
        floor: false,
        tasks_total: 1,
        tasks_measured: 1,
        none_yet: false,
        not_measured: false,
      },
      current_position_path: ['execute', 'TASK-003'],
      nodes: [
        {
          node_id: 'execute',
          title: 'execute',
          kind: 'phase',
          state: 'running',
          run_count: 1,
          current_run: 1,
          duration_seconds: 360,
          sub_nodes: [],
          leaf_tasks: [
            {
              task_id: 'TASK-003',
              role: 'implement',
              harness: 'claude',
              model: 'sonnet',
              attempt: 1,
              status: 'running',
              duration_seconds: 360,
              tokens_so_far: 48000,
            },
          ],
        },
      ],
    });
    vi.spyOn(apiClient, 'getProjectDetail').mockResolvedValue({
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      plans: [],
      epics: [],
      alongside_landings: [],
    });
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'subscribeTaskActivity').mockImplementation((_planId, _taskId, handler) => {
      emit = handler;
      return () => {};
    });
  });

  it('draws one entry of each kind from the first read', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({ ...task, entries: allKinds });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    await waitFor(() => expect(activityRowTexts()).toEqual(allKindsRows));
    // The failed call carries its failure and its size on its own row, and no result has a row.
    expect(screen.getAllByTestId('tool-failed')).toHaveLength(1);
    expect(screen.getAllByTestId('tool-size')).toHaveLength(1);
  });

  it('draws the same rows for the same entries from the stream', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({ ...task, entries: [] });

    render(PlanView);
    await screen.findByTestId('activity-feed');
    await waitFor(() => expect(emit).not.toBeNull());
    for (const entry of allKinds) {
      emit!('activity', {
        event: 'activity',
        scope: { project_id: 'pm-mcp-clients', plan_id: 'fix-relay' },
        ...entry,
      });
    }

    await waitFor(() => expect(activityRowTexts()).toEqual(allKindsRows));
  });

  it('says how many older entries gave way to the bound, and that the harness reports no steps', async () => {
    // No count is served: the first position the journal still holds shows the gap.
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [{ ...allKinds[0], seq: 4 }],
      server_only: true,
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    expect(await screen.findByTestId('activity-gap')).toHaveTextContent('3 older entries gave way');
    expect(screen.getByTestId('activity-server-only')).toHaveTextContent(
      'This harness reports no steps; only what the server saw is shown.',
    );
  });

  it('reads the activity page by page and opens the stream at the last position it holds', async () => {
    const getActivity = vi
      .spyOn(apiClient, 'getTaskActivity')
      .mockResolvedValueOnce({
        ...task,
        entries: allKinds.slice(0, 2),
        next_cursor: 2,
        has_more: true,
      })
      .mockResolvedValueOnce({
        ...task,
        entries: allKinds.slice(2, 4),
        next_cursor: 4,
        has_more: true,
      })
      .mockResolvedValue({
        ...task,
        entries: allKinds.slice(4),
        next_cursor: allKinds.length,
        has_more: false,
      });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    await waitFor(() => expect(activityRowTexts()).toEqual(allKindsRows));
    expect(getActivity).toHaveBeenCalledTimes(3);
    // The first page is asked without a position, each further one at the last position held.
    expect(getActivity.mock.calls[0]).toHaveLength(2);
    expect(getActivity.mock.calls[1][2]).toBe(2);
    expect(getActivity.mock.calls[2][2]).toBe(4);
    expect(screen.queryByTestId('activity-gap')).toBeNull();
    const subscribe = vi.mocked(apiClient.subscribeTaskActivity);
    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(subscribe.mock.calls[0][4]).toBe(allKinds.length);
  });

  it('stops reading pages when a page does not move the position on', async () => {
    const getActivity = vi
      .spyOn(apiClient, 'getTaskActivity')
      .mockResolvedValueOnce({
        ...task,
        entries: allKinds.slice(0, 2),
        next_cursor: 2,
        has_more: true,
      })
      .mockResolvedValue({ ...task, entries: [], next_cursor: 2, has_more: true });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    await waitFor(() => expect(activityRowTexts()).toHaveLength(2));
    expect(getActivity).toHaveBeenCalledTimes(2);
    await waitFor(() => expect(apiClient.subscribeTaskActivity).toHaveBeenCalledTimes(1));
  });

  it.each([{ server_only: false }, { gap_count: 3, server_only: 'yes' }, {}])(
    'draws no notice for %j: a whole journal, a count the contract no longer serves, no member',
    async (members) => {
      vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
        ...task,
        entries: [allKinds[0]],
        ...members,
      } as unknown as TaskActivity);

      render(PlanView);
      await screen.findByTestId('activity-feed');

      await waitFor(() => expect(activityRowTexts()).toHaveLength(1));
      expect(screen.queryByTestId('activity-gap')).toBeNull();
      expect(screen.queryByTestId('activity-server-only')).toBeNull();
    },
  );

  it('draws a call without its result, and adds the result to its row when it arrives', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [
        journal(1, at(14, 2, 20), 'tool_call', { tool: { name: 'bash', target: './mvnw test' } }),
      ],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');
    await waitFor(() =>
      expect(activityRowTexts()).toEqual([['14:02:20', 'tool', 'bash ./mvnw test']]),
    );
    emit!(
      'activity',
      journal(2, at(14, 2, 58), 'tool_result', { result: { bytes: 4096, failed: true } }),
    );

    await waitFor(() =>
      expect(activityRowTexts()).toEqual([['14:02:20', 'tool', 'bash ./mvnw test failed · 4 KB']]),
    );
  });

  it('draws each result at its call when they arrive in the other order, and never the id of a call', async () => {
    const tool = (name: string) => ({ tool: { name, target: null } });
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [
        journal(1, at(14, 2, 20), 'tool_call', { ...tool('read'), call_id: 'call-of-read' }),
        journal(2, at(14, 2, 21), 'tool_call', { ...tool('bash'), call_id: 'call-of-bash' }),
        journal(3, at(14, 2, 22), 'tool_result', {
          result: { bytes: 4096, failed: true },
          call_id: 'call-of-bash',
        }),
      ],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');
    await waitFor(() =>
      expect(activityRowTexts()).toEqual([
        ['14:02:20', 'tool', 'read'],
        ['14:02:21', 'tool', 'bash failed · 4 KB'],
      ]),
    );
    emit!(
      'activity',
      journal(4, at(14, 2, 58), 'tool_result', {
        result: { bytes: 2048, failed: false },
        call_id: 'call-of-read',
      }),
    );

    await waitFor(() =>
      expect(activityRowTexts()).toEqual([
        ['14:02:20', 'tool', 'read 2 KB'],
        ['14:02:21', 'tool', 'bash failed · 4 KB'],
      ]),
    );
    expect(document.documentElement.outerHTML).not.toContain('call-of-');
  });

  it('never draws a kind it does not know as what the model wrote', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [
        journal(1, at(14, 4, 15), 'assistant_text', { text: 'hidden' }),
        journal(2, at(14, 4, 16), 'tool', { tool: { name: 'read', target: 'A.java' } }),
      ],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    await waitFor(() =>
      expect(activityRowTexts()).toEqual([
        ['14:04:15', 'other', 'assistant_text'],
        ['14:04:16', 'other', 'tool'],
      ]),
    );
    expect(screen.getByTestId('activity-feed')).not.toHaveTextContent('hidden');
  });

  it('says that an activity of turns alone has no entries to show', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [journal(1, at(14, 3, 5), 'turn', { stop_reason: 'end_turn' })],
    });

    render(PlanView);

    const feed = await screen.findByTestId('activity-feed');
    await waitFor(() => expect(feed).toHaveTextContent('No activity entries yet.'));
    expect(screen.queryAllByTestId('activity-entry')).toHaveLength(0);
  });

  /** Entries with members of the wrong type, between two well-formed ones. */
  const malformed: unknown[] = [
    journal(1, at(14, 0, 1), 'text', { text: 'before' }),
    journal(2, at(14, 0, 2), 'tool_call', { tool: 7 }),
    journal(3, at(14, 0, 3), 'link', { link: null }),
    journal(4, at(14, 0, 4), 'tool_call', { tool: { name: 'read', target: 5 } }),
    journal(5, at(14, 0, 5), 'tool_result', { result: 'large' }),
    journal(6, at(14, 0, 6), 'text', { text: { unexpected: true }, truncated: 'yes' }),
    journal(7, at(14, 0, 7), 'signal', { signal: 'repeating' }),
    journal(8, at(14, 0, 8), 'egress', { egress: [] }),
    journal(9, at(14, 0, 9), 'attempt_end', { end: 3 }),
    journal(10, at(14, 0, 10), 'file_changed', { path: ['a', 'b'] }, 'runtime'),
    journal(11, at(14, 0, 11), 'question', { question_id: 14 }, 'server'),
    journal(12, at(14, 0, 12), 'model_differs', { launch_model: 1, served_model: null }, 'server'),
    'no entry',
    null,
    42,
    { seq: 13, attempt: 1, source: 'harness', kind: 42, at: at(14, 0, 13) },
    { seq: 'x', attempt: [], source: 3, kind: 'text', at: 99, text: 'head of the wrong type' },
    journal(14, at(14, 0, 14), 'text', { text: 'after' }),
  ];

  /** The rows of {@link malformed}: every well-formed part is drawn, every other part is dropped. */
  const malformedRows = [
    ['14:00:01', 'wrote', 'before'],
    ['14:00:02', 'tool', ''],
    ['14:00:03', 'link', ''],
    ['14:00:04', 'tool', 'read'],
    ['14:00:06', 'wrote', ''],
    ['14:00:07', 'off track', ''],
    ['14:00:08', 'refused', ''],
    ['14:00:09', 'ended', 'attempt 1:'],
    ['14:00:10', 'changed', ''],
    ['14:00:11', 'asked', ''],
    ['14:00:12', 'model', 'answered by instead of'],
    ['14:00:13', 'other', ''],
    ['', 'wrote', 'head of the wrong type'],
    ['14:00:14', 'wrote', 'after'],
  ];

  it('drops a member of the wrong type from the first read and draws the other rows', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: malformed as ActivityEntry[],
    });

    render(PlanView);
    await screen.findByTestId('activity-feed');

    await waitFor(() => expect(activityRowTexts()).toEqual(malformedRows));
  });

  it('drops a member of the wrong type from the stream and draws the other rows', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({ ...task, entries: [] });

    render(PlanView);
    await screen.findByTestId('activity-feed');
    await waitFor(() => expect(emit).not.toBeNull());
    for (const entry of malformed) {
      emit!('activity', entry);
    }

    await waitFor(() => expect(activityRowTexts()).toEqual(malformedRows));
  });

  it('reads entries that are no list as no entries', async () => {
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: { 0: 'no list' } as unknown as ActivityEntry[],
    });

    render(PlanView);

    const feed = await screen.findByTestId('activity-feed');
    await waitFor(() => expect(feed).toHaveTextContent('No activity entries yet.'));
  });

  it('removes a control sequence from a text, a tool target, a path and a destination', async () => {
    const esc = '\u001b[31m';
    const osc = '\u001b]0;title\u0007';
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
      ...task,
      entries: [
        journal(1, at(14, 2, 11), 'text', { text: `${esc}Injected${osc} text` }),
        journal(2, at(14, 2, 14), 'tool_call', {
          tool: { name: `${esc}bash`, target: `${esc}rm${osc} -rf` },
        }),
        journal(3, at(14, 3, 2), 'file_changed', { path: `${esc}a/${osc}b.java` }, 'runtime'),
        journal(4, at(14, 4, 0), 'egress', {
          egress: { destination: `${esc}evil.example${osc}:443` },
        }),
        journal(5, at(14, 4, 1), 'link', { link: { rel: `${esc}odd`, target: `${esc}TASK-1` } }),
        journal(6, at(14, 4, 2), 'question', { question_id: `${esc}Q-001` }, 'server'),
        journal(7, at(14, 4, 3), 'attempt_end', { end: `${esc}odd_end` }, 'server'),
        journal(8, at(14, 4, 4), `${esc}odd`),
        journal(9, at(14, 4, 5), 'text', { text: '<img src=x onerror="window.injected = true">' }),
        journal(
          10,
          at(14, 4, 6),
          'signal',
          { signal: { signal: `${esc}odd_signal`, action: `${esc}odd_action` } },
          'server',
        ),
      ],
    });

    render(PlanView);
    const feed = await screen.findByTestId('activity-feed');

    await waitFor(() =>
      expect(activityRowTexts()).toEqual([
        ['14:02:11', 'wrote', 'Injected text'],
        ['14:02:14', 'tool', 'bash rm -rf'],
        ['14:03:02', 'changed', 'a/b.java'],
        ['14:04:00', 'refused', 'connection to evil.example:443'],
        ['14:04:01', 'link', 'odd TASK-1'],
        ['14:04:02', 'asked', 'Q-001'],
        ['14:04:03', 'ended', 'attempt 1: odd_end'],
        ['14:04:04', 'other', 'odd'],
        ['14:04:05', 'wrote', '<img src=x onerror="window.injected = true">'],
        ['14:04:06', 'off track', 'odd_signal: odd_action'],
      ]),
    );
    // The text is a text node: nothing of an entry becomes an element or a link.
    expect(feed.querySelector('img')).toBeNull();
    expect(feed.querySelector('.activity-entries a')).toBeNull();
    expect(feed.textContent).not.toContain('\u001b');
  });

  it('draws the rows in German with the words of the terminal', async () => {
    const { setLocale, messagesStore } = await import('../i18n');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale) => loadMessages(locale));
    vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({ ...task, entries: allKinds });
    render(PlanView);
    await screen.findByTestId('activity-feed');

    try {
      await setLocale('de');

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row.slice(1))).toEqual([
          ['schrieb', "Reading the relay's transport."],
          ['Werkzeug', 'read pm-relay/Transport.java 2 KB'],
          ['Werkzeug', 'bash ./mvnw test fehlgeschlagen · 4 KB'],
          ['Werkzeug', 'read A.java'],
          ['geändert', 'pm-relay/Transport.java'],
          ['Link', 'übergibt TASK-003'],
          ['fragte', 'Q-014'],
          ['Antwort erhalten', 'Q-014'],
          ['vom Weg ab', 'wiederholend: angestoßen'],
          ['abgelehnt', 'Verbindung zu registry.example.org:443'],
          ['Modell', 'beantwortet von sonnet-5.5 statt sonnet'],
          ['beendet', 'Versuch 1: Aufgabe geschlossen'],
          ['Sonstiges', 'reasoning'],
          ['schrieb', 'cut text …'],
        ]),
      );
    } finally {
      messagesStore.set(loadMessages('en'));
      await setLocale('en');
    }
  });

  describe('the visible word of a kind (PLAN-35 D2)', () => {
    it('shows the word of each kind and of an unknown one as text on the screen', async () => {
      vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({ ...task, entries: allKinds });

      render(PlanView);
      await screen.findByTestId('activity-feed');

      await waitFor(() => expect(screen.getAllByTestId('activity-kind')).toHaveLength(14));
      expect(
        screen.getAllByTestId('activity-kind').map((kind) => kind.textContent?.trim()),
      ).toEqual(allKindsRows.map((row) => row[1]));
    });

    it('holds the word once in the accessible text of a row: the icon beside it is decorative', async () => {
      vi.spyOn(apiClient, 'getTaskActivity').mockResolvedValue({
        ...task,
        entries: [
          journal(
            1,
            at(14, 4, 0),
            'egress',
            { egress: { destination: 'registry.example.org:443' } },
            'server',
          ),
        ],
      });

      render(PlanView);
      await screen.findByTestId('activity-feed');

      const row = await screen.findByTestId('activity-entry');
      expect(row.textContent?.match(/refused/g)).toHaveLength(1);
      // No element of the row names itself: the visible word is the one a screen reader hears.
      expect(row.querySelector('[aria-label]')).toBeNull();
      expect(row.querySelector('[role="img"]')).toBeNull();
      expect(row.querySelector('.ui-icon')).toHaveAttribute('aria-hidden', 'true');
    });
  });

  describe('reads again when the stream lost entries (PLAN-35 D1)', () => {
    const call = (seq: number, target: string) =>
      journal(seq, at(14, 2, seq), 'tool_call', { tool: { name: 'read', target } });
    const result = (seq: number, bytes: number, failed: boolean) =>
      journal(seq, at(14, 2, seq), 'tool_result', { result: { bytes, failed } });
    const text = (seq: number, words: string) =>
      journal(seq, at(14, 2, seq), 'text', { text: words });

    /** A read the test answers when it chooses to. */
    function deferredRead(): {
      promise: Promise<TaskActivity>;
      resolve: (value: TaskActivity) => void;
    } {
      let resolve: (value: TaskActivity) => void = () => {};
      const promise = new Promise<TaskActivity>((done) => {
        resolve = done;
      });
      return { promise, resolve };
    }

    it('reads again on reset after a lost result, so each result stands on its own call', async () => {
      const whole = [
        call(1, 'A.java'),
        call(2, 'B.java'),
        result(3, 2048, false),
        result(4, 4096, true),
      ];
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: whole.slice(0, 2) })
        .mockResolvedValue({ ...task, entries: whole });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      // The stream lost the result of the first call, says so, and goes on with the second result.
      emit!('reset', {});
      emit!('activity', whole[3]);

      await waitFor(() =>
        expect(activityRowTexts()).toEqual([
          ['14:02:01', 'tool', 'read A.java 2 KB'],
          ['14:02:02', 'tool', 'read B.java failed · 4 KB'],
        ]),
      );
      expect(getActivity).toHaveBeenCalledTimes(2);
      // The read uses the open stream: it starts no second one beside it.
      expect(apiClient.subscribeTaskActivity).toHaveBeenCalledTimes(1);
    });

    it('reads again on an entry whose position jumps past the next one', async () => {
      const whole = [text(1, 'one'), text(2, 'two'), text(3, 'three')];
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: whole.slice(0, 1) })
        .mockResolvedValue({ ...task, entries: whole });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('activity', whole[2]);

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two', 'three']),
      );
      expect(getActivity).toHaveBeenCalledTimes(2);
    });

    it('does not read again on a repeated or an older position, nor on the next one', async () => {
      const whole = [text(1, 'one'), text(2, 'two'), text(3, 'three')];
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValue({ ...task, entries: whole });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('activity', whole[2]);
      emit!('activity', whole[0]);
      emit!('activity', text(4, 'four'));

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two', 'three', 'four']),
      );
      expect(getActivity).toHaveBeenCalledTimes(1);
    });

    it('does not take the first entry on an empty activity for a jump', async () => {
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValue({ ...task, entries: [] });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('activity', text(5, 'five'));

      await waitFor(() => expect(activityRowTexts().map((row) => row[2])).toEqual(['five']));
      expect(getActivity).toHaveBeenCalledTimes(1);
    });

    it('keeps the rows during the read and shows an entry that arrives meanwhile once', async () => {
      const second = deferredRead();
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockReturnValueOnce(second.promise);

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      // The answer of the read holds the third entry; the fourth is newer than it and arrives
      // twice while the read runs.
      emit!('activity', text(3, 'three'));
      emit!('activity', text(4, 'four'));
      emit!('activity', text(4, 'four'));

      // The rows stay on screen while the read runs: no spinner replaces them.
      expect(activityRowTexts().map((row) => row[2])).toEqual(['one']);
      second.resolve({ ...task, entries: [text(1, 'one'), text(2, 'two'), text(3, 'three')] });

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two', 'three', 'four']),
      );
      expect(getActivity).toHaveBeenCalledTimes(2);
    });

    it('reads once more when an entry that arrived meanwhile jumps beyond the answer', async () => {
      const second = deferredRead();
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockReturnValueOnce(second.promise)
        .mockResolvedValueOnce({
          ...task,
          entries: [text(1, 'one'), text(2, 'two'), text(3, 'three')],
        });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      // The answer was taken before the second entry was journaled; the third shows that.
      emit!('activity', text(3, 'three'));
      second.resolve({ ...task, entries: [text(1, 'one')] });

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two', 'three']),
      );
      expect(getActivity).toHaveBeenCalledTimes(3);
    });

    it('keeps the order of the journal when it dropped entries below one that arrived meanwhile', async () => {
      const second = deferredRead();
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockReturnValueOnce(second.promise);

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      emit!('activity', text(2, 'two'));
      second.resolve({ ...task, entries: [text(3, 'three'), text(4, 'four')] });

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['two', 'three', 'four']),
      );
      expect(getActivity).toHaveBeenCalledTimes(2);
    });

    it('reads once more when the stream says reset again while a read runs', async () => {
      const second = deferredRead();
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockReturnValueOnce(second.promise)
        .mockResolvedValue({
          ...task,
          entries: [text(1, 'one'), text(2, 'two'), text(3, 'three')],
        });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      emit!('reset', {});
      expect(getActivity).toHaveBeenCalledTimes(2);
      second.resolve({ ...task, entries: [text(1, 'one'), text(2, 'two')] });

      await waitFor(() =>
        expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two', 'three']),
      );
      expect(getActivity).toHaveBeenCalledTimes(3);
    });

    it('starts nothing when the task is left during the read', async () => {
      const second = deferredRead();
      const unsubscribe = vi.fn();
      const subscribe = vi
        .spyOn(apiClient, 'subscribeTaskActivity')
        .mockImplementation((_planId, _taskId, handler) => {
          emit = handler;
          return unsubscribe;
        });
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockReturnValueOnce(second.promise);

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      window.history.replaceState({}, '', '/plans/fix-relay');
      runtimeStore.update((state) => ({ ...state, currentRoute: 'plan', selectedTaskId: null }));
      await waitFor(() => expect(unsubscribe).toHaveBeenCalledTimes(1));
      second.resolve({ ...task, entries: [text(1, 'one'), text(2, 'two')] });
      await second.promise;
      // What the closed stream still delivers reads nothing either.
      emit!('reset', {});

      await waitFor(() => expect(screen.queryByTestId('activity-feed')).toBeNull());
      expect(getActivity).toHaveBeenCalledTimes(2);
      expect(subscribe).toHaveBeenCalledTimes(1);
    });

    it('keeps the rows when the read fails and reads again on the next accepted refresh', async () => {
      let onRuntimeEvent: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
        onRuntimeEvent = handler;
        return () => {};
      });
      const getActivity = vi
        .spyOn(apiClient, 'getTaskActivity')
        .mockResolvedValueOnce({ ...task, entries: [text(1, 'one')] })
        .mockRejectedValueOnce(new Error('boom'))
        .mockResolvedValue({ ...task, entries: [text(1, 'one'), text(2, 'two')] });

      render(PlanView);
      await screen.findByTestId('activity-feed');
      await waitFor(() => expect(emit).not.toBeNull());
      emit!('reset', {});
      await waitFor(() => expect(getActivity).toHaveBeenCalledTimes(2));
      await waitFor(() => expect(onRuntimeEvent).toBeDefined());
      expect(activityRowTexts().map((row) => row[2])).toEqual(['one']);
      onRuntimeEvent?.('phase.changed', {});

      await waitFor(() => expect(activityRowTexts().map((row) => row[2])).toEqual(['one', 'two']));
      expect(getActivity).toHaveBeenCalledTimes(3);
      // The retry is a read: the stream that is open stays the one stream.
      expect(apiClient.subscribeTaskActivity).toHaveBeenCalledTimes(1);
    });
  });
});
