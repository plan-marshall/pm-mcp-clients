import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import WorkControlPanel from './WorkControlPanel.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import {
  apiClient,
  type ArchiveCheck,
  type HoldRecord,
  type PlanSettingsRecord,
  type WorkActions,
} from '../api/client';
import { PLAN_ACTS, EPIC_ACTS, handledActIds, tableActIds } from '../actions/byState';
import { get } from 'svelte/store';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { ClientError } from '../api/errors';
import { mountDirtyForm } from '../test/leaveGuard';

/**
 * `WorkControlPanel` (UC-CTL-1..5, UX-P-04): it draws the acts the state offers through
 * `ActionBar`, keeps the destructive ones behind the overflow and their confirmation, and carries
 * the panel's own dialogues.
 */

/**
 * Opens the bar's overflow so an act that lives there can be chosen.
 *
 * @returns the open menu
 */
async function openOverflow(): Promise<HTMLElement> {
  await fireEvent.click(await screen.findByTestId('action-bar-overflow'));
  return screen.findByRole('menu');
}

describe('WorkControlPanel component', () => {
  const running: WorkActions = {
    subject_id: 'fix-relay',
    subject_kind: 'plan',
    state: 'running',
    epic_id: 'relay-hardening',
    actions: [
      { action: 'pause', available: true },
      { action: 'cancel', available: true },
      { action: 'chat', available: true },
      { action: 'settings', available: true },
    ],
  };

  const settings: PlanSettingsRecord = {
    plan_id: 'fix-relay',
    revision: 7,
    values: [
      {
        aspect: 'landing',
        value: 'landing.pull-request',
        origin: 'project',
        choices: ['landing.pull-request', 'landing.main', 'landing.files'],
      },
    ],
  };

  const archiveCheck: ArchiveCheck = {
    epic_id: 'relay-hardening',
    lines: [
      { label: 'control.archive.no_plan_active', passed: true },
      {
        label: 'control.archive.open_findings',
        passed: false,
        note: '2',
        action: 'review-findings',
      },
      { label: 'control.archive.carried', passed: true, note: '3 kept findings · 5 watches' },
    ],
    carried_findings: 3,
    carried_watches: 5,
    completion_review_first: false,
    passed: false,
  };

  beforeEach(() => {
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue(running);
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue(running);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    vi.spyOn(apiClient, 'getPlanSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'updatePlanSettings').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 8,
    });
    vi.spyOn(apiClient, 'applyPlanAction').mockResolvedValue(running);
    vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue(running);
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([]);
  });

  it('draws a skeleton while the actions are still loading', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockReturnValue(new Promise(() => {}));
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const actions = await screen.findByTestId('control-actions');
    expect(within(actions).getByTestId('skeleton')).toBeInTheDocument();
    expect(within(actions).getByLabelText('Reading the actions…')).toBeInTheDocument();
  });

  it('says that the actions could not be read and offers Try again (WC-008)', async () => {
    vi.spyOn(apiClient, 'getPlanActions')
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await fireEvent.click(await screen.findByRole('button', { name: 'Try again' }));

    expect(await screen.findByTestId('action-pause')).toBeInTheDocument();
  });

  it('loads the plan actions and offers them', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('action-pause')).toBeInTheDocument();
    expect(apiClient.getPlanActions).toHaveBeenCalledWith('fix-relay');
    expect(screen.getByTestId('action-chat')).toBeInTheDocument();
    expect(screen.queryByTestId('action-cancel')).not.toBeInTheDocument();

    const menu = await openOverflow();
    expect(within(menu).getByTestId('action-settings')).toBeInTheDocument();
    expect(within(menu).getByTestId('action-settings')).toHaveTextContent('Plan settings…');
    expect(within(menu).getByTestId('action-cancel')).toHaveTextContent('End the plan…');
  });

  it('applies the pause the dialogue asked for and tells the view', async () => {
    const onChanged = vi.fn();
    render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan', onChanged },
    });

    await fireEvent.click(await screen.findByTestId('action-pause'));
    await fireEvent.click(screen.getByTestId('pause-confirm'));

    await waitFor(() => {
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('fix-relay', 'pause', {
        point: 'task',
      });
    });
    expect(onChanged).toHaveBeenCalled();
  });

  it('asks where a plan holds before it sends the pause', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await fireEvent.click(await screen.findByTestId('action-pause'));
    const pauseDialog = await screen.findByRole('dialog', { name: 'Pause fix-relay?' });
    expect(pauseDialog).toBeInTheDocument();
    expect(pauseDialog).toHaveTextContent('the task finishes; nothing new starts');
    expect(pauseDialog).toHaveTextContent(
      'what runs is withdrawn; it runs again when the plan starts',
    );
    expect(pauseDialog).toHaveTextContent('the phase runs to its end');
    await fireEvent.click(screen.getByLabelText('After the current phase'));
    await fireEvent.click(screen.getByTestId('pause-confirm'));

    await waitFor(() => {
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('fix-relay', 'pause', {
        point: 'phase',
      });
    });
  });

  it('confirms an end with a required reason and the pull request choice', async () => {
    render(WorkControlPanel, {
      props: {
        subjectId: 'fix-relay',
        subjectKind: 'plan',
        pullRequestNumber: 214,
      },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    expect(await screen.findByRole('dialog', { name: 'End fix-relay?' })).toBeInTheDocument();
    expect(screen.getByTestId('confirm-dialog-confirm')).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(
        screen.getByTestId('confirm-dialog-confirm').getAttribute('aria-describedby') as string,
      ),
    ).toHaveTextContent('Give a reason first.');

    await fireEvent.input(screen.getByTestId('end-reason'), {
      target: { value: 'the approach is replaced by plan relay-v2' },
    });
    expect(screen.getByTestId('confirm-dialog-confirm')).not.toHaveAttribute(
      'aria-disabled',
      'true',
    );
    await fireEvent.click(screen.getByLabelText('Close the pull request with the reason'));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => {
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('fix-relay', 'cancel', {
        reason: 'the approach is replaced by plan relay-v2',
        close_pr: true,
      });
    });
    expect(await screen.findByTestId('control-notice')).toHaveTextContent(
      'fix-relay has ended. Find it under Ended work.',
    );
  });

  it('confirms an abandon of a paused plan', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      subject_id: 'relay-metrics',
      state: 'paused',
      actions: [
        { action: 'start', available: true },
        { action: 'abandon', available: true },
      ],
    });
    render(WorkControlPanel, { props: { subjectId: 'relay-metrics', subjectKind: 'plan' } });

    expect(await screen.findByTestId('action-start')).toBeInTheDocument();
    expect(screen.queryByTestId('action-pause')).not.toBeInTheDocument();
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-abandon'));
    expect(
      await screen.findByRole('dialog', { name: 'Abandon relay-metrics?' }),
    ).toBeInTheDocument();
    await fireEvent.input(screen.getByTestId('end-reason'), { target: { value: 'obsolete' } });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => {
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('relay-metrics', 'abandon', {
        reason: 'obsolete',
        close_pr: false,
      });
    });
  });

  it('names what ends and that the epic is told in the end dialogue (WR2-127)', async () => {
    runtimeStore.update((state) => ({
      ...state,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'fix-relay',
        epic: { epic_id: 'relay-hardening', title: 'Relay Hardening' },
        nodes: [
          {
            node_id: 'execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 60,
            sub_nodes: [
              {
                node_id: 'execute.envelope',
                title: 'execute.envelope',
                kind: 'tasks',
                state: 'running',
                run_count: 1,
                current_run: 1,
                duration_seconds: 60,
                sub_nodes: [],
                leaf_tasks: [
                  {
                    task_id: 'TASK-1',
                    role: 'implement',
                    harness: 'claude',
                    model: 'sonnet',
                    attempt: 1,
                    status: 'running',
                    duration_seconds: 60,
                    tokens_so_far: 0,
                  },
                  {
                    task_id: 'TASK-2',
                    role: 'implement',
                    harness: 'claude',
                    model: 'sonnet',
                    attempt: 1,
                    status: 'running',
                    duration_seconds: 60,
                    tokens_so_far: 0,
                  },
                ],
                leaf_job: {
                  job_id: 'j-1',
                  kind: 'build',
                  status: 'running',
                  duration_seconds: 10,
                  tokens_so_far: 0,
                },
              },
            ],
            leaf_tasks: [],
          },
        ],
      } as never,
    }));
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));

    expect(await screen.findByTestId('control-end-what-ends')).toHaveTextContent(
      'the running work: 1 job, 2 tasks',
    );
    expect(screen.getByTestId('control-end-epic-told')).toHaveTextContent(
      'Relay Hardening is told',
    );
    runtimeStore.update((state) => ({ ...state, currentProcessTree: null }));
  });

  it('names no running work when a paused plan is abandoned (WR2-127)', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      state: 'paused',
      actions: [{ action: 'abandon', available: true }],
    });
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-abandon'));

    expect(await screen.findByRole('dialog', { name: 'Abandon fix-relay?' })).toBeInTheDocument();
    expect(screen.queryByTestId('control-end-what-ends')).not.toBeInTheDocument();
  });

  it('disables Next plan with why no plan can start and says which one started (WR2-134)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue({
      ...running,
      subject_kind: 'epic',
      started_plan: 'relay-reconnect-metrics',
    } as never);
    const { unmount } = render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        scopeKnown: true,
        scope: 3,
        running: 1,
        nextPlan: '',
        nextBlockedReason: 'relay-docs waits: overlap with relay-auth-v2',
      },
    });

    const next = await screen.findByTestId('action-next');
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next).toHaveAttribute(
      'title',
      'No plan can start: relay-docs waits: overlap with relay-auth-v2',
    );
    unmount();

    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        scopeKnown: true,
        scope: 3,
        running: 1,
        nextPlan: 'relay-reconnect-metrics',
      },
    });
    await fireEvent.click(await screen.findByTestId('action-next'));
    expect(await screen.findByTestId('control-notice')).toHaveTextContent(
      'started relay-reconnect-metrics (2 of 3 at once)',
    );
  });

  it('draws a notice as a plain line of text, not a violet box that looks like a button (WR2-129)', async () => {
    render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan' },
    });
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    await fireEvent.input(screen.getByTestId('end-reason'), { target: { value: 'replaced' } });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    const notice = await screen.findByTestId('control-notice');
    expect(notice).toHaveClass('work-control__notice');
    const sheet = stylesheetOf(path.resolve(__dirname, 'WorkControlPanel.svelte'));
    const rule = ruleOf(sheet, '.work-control__notice');
    expect(rule).toMatch(/background-color:\s*transparent;/);
    expect(rule).toMatch(/color:\s*var\(--color-text-secondary\);/);
    expect(rule).not.toMatch(/color-brand/);
  });

  it('words the common-files dialog without the doubled title and says no file for zero (WR2-323)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      overlap_max_files: 0,
      actions: [{ action: 'common_files', available: true }],
    } as never);
    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        autoStart: true,
        overlapMaxFiles: 0,
        scope: 3,
      },
    });
    await fireEvent.click(await screen.findByTestId('action-bar-overflow'));
    await fireEvent.click(await screen.findByTestId('action-common_files'));

    expect(
      await screen.findByRole('dialog', { name: 'Change the common files allowed' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('control-dialog-overlap')).toHaveTextContent(
      'only while they share no file',
    );
    expect(screen.getByTestId('control-dialog-overlap')).not.toHaveTextContent('at most no file');
    expect(screen.getByTestId('overlap-count').closest('label')).toHaveTextContent(
      'Common files allowed: 0',
    );
  });

  it('names the abort of an integrity hold as the end act', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      subject_id: 'relay-cursor-order',
      state: 'held',
      hold_kind: 'integrity_hold',
      actions: [{ action: 'cancel', available: true }],
    });
    render(WorkControlPanel, { props: { subjectId: 'relay-cursor-order', subjectKind: 'plan' } });

    await openOverflow();
    const cancel = screen.getByTestId('action-cancel');
    expect(cancel).toHaveTextContent('Abort the plan');
    await fireEvent.click(cancel);
    expect(
      await screen.findByRole('dialog', { name: 'Abort relay-cursor-order?' }),
    ).toBeInTheDocument();
    await fireEvent.input(screen.getByTestId('end-reason'), { target: { value: 'replaced' } });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => {
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('relay-cursor-order', 'cancel', {
        reason: 'replaced',
        close_pr: false,
      });
    });
  });

  it('asks before an epic cancel and sends nothing until it is confirmed', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      overlap_max_files: 0,
      actions: [
        { action: 'next', available: true },
        { action: 'cancel', available: true },
      ],
    });
    const apply = vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue(running);
    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        running: 2,
        planStateCounts: [
          { status: 'running', count: 2 },
          { status: 'paused', count: 1 },
        ],
      },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    expect(await screen.findByTestId('confirm-dialog')).toHaveTextContent('End relay-hardening?');
    expect(screen.getByTestId('epic-cancel-plans')).toHaveTextContent('2 running · 1 paused');
    expect(apply).not.toHaveBeenCalled();

    await fireEvent.input(screen.getByTestId('epic-cancel-reason'), {
      target: { value: 'superseded by the next epic' },
    });
    await fireEvent.click(screen.getByLabelText('Let them run on without the epic'));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => {
      expect(apply).toHaveBeenCalledWith('relay-hardening', 'cancel', {
        with_plans: false,
        reason: 'superseded by the next epic',
      });
    });
  });

  it('keeps an epic cancel notice when the epic ends after the successful act (WR2-266)', async () => {
    const epicActions = {
      subject_id: 'relay-hardening',
      subject_kind: 'epic' as const,
      state: 'running',
      actions: [{ action: 'cancel', available: true }],
    };
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue(epicActions);
    vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue({
      ...epicActions,
      state: 'ended',
      actions: [],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    const { rerender } = render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
    });
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    await screen.findByTestId('confirm-dialog');
    await fireEvent.input(screen.getByTestId('epic-cancel-reason'), {
      target: { value: 'replaced' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(screen.getByTestId('control-notice')).toBeInTheDocument());

    await rerender({
      subjectId: 'relay-hardening',
      subjectKind: 'epic',
      ended: true,
    });
    expect(screen.getByTestId('control-notice')).toBeInTheDocument();
  });

  it('keeps the epic cancel dialogue open when the runtime refuses it, and clears it with the subject', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      overlap_max_files: 0,
      actions: [{ action: 'cancel', available: true }],
    });
    vi.spyOn(apiClient, 'applyEpicAction').mockRejectedValue(new Error('the epic is landing'));
    const { rerender } = render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    await screen.findByTestId('confirm-dialog');
    await fireEvent.input(screen.getByTestId('epic-cancel-reason'), {
      target: { value: 'superseded' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('epic-cancel-failure')).toHaveTextContent(
      'The action did not go through: Update the client and try again; if the refusal stays, look at the details.',
    );
    expect(screen.getByTestId('confirm-dialog')).toBeInTheDocument();

    await rerender({ subjectId: 'relay-docs', subjectKind: 'epic' });
    await waitFor(() => {
      expect(screen.queryByTestId('confirm-dialog')).not.toBeInTheDocument();
    });
  });

  it('names no plan count when the view does not know how many run', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      overlap_max_files: 0,
      actions: [{ action: 'cancel', available: true }],
    });
    render(WorkControlPanel, { props: { subjectId: 'relay-hardening', subjectKind: 'epic' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));

    expect(await screen.findByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-cancel-plans')).not.toBeInTheDocument();
  });

  it('clears the refusal of the last epic cancel when the dialogue opens again', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      overlap_max_files: 0,
      actions: [{ action: 'cancel', available: true }],
    });
    vi.spyOn(apiClient, 'applyEpicAction').mockRejectedValue(new Error('the epic is landing'));
    render(WorkControlPanel, { props: { subjectId: 'relay-hardening', subjectKind: 'epic' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    await screen.findByTestId('confirm-dialog');
    await fireEvent.input(screen.getByTestId('epic-cancel-reason'), {
      target: { value: 'superseded' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    expect(await screen.findByTestId('epic-cancel-failure')).toHaveTextContent(
      'The action did not go through: Update the client and try again; if the refusal stays, look at the details.',
    );

    // The operator keeps the epic and opens the dialogue again: the last refusal belonged to the
    // attempt before, not to this one.
    await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));

    expect(await screen.findByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.queryByTestId('epic-cancel-failure')).not.toBeInTheDocument();
  });

  it('says the running count is unknown in the raise dialogue instead of naming zero', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const apply = vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue(running);
    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        scope: 3,
        running: null,
        nextPlan: 'relay-token-rotation',
      },
    });

    await fireEvent.click(await screen.findByTestId('action-next'));

    const line = await screen.findByTestId('over-scope');
    expect(line).toHaveTextContent('How many plans run is not known');
    expect(line).not.toHaveTextContent('runs 0 of 3');
    expect(screen.getByTestId('over-scope-confirm').textContent?.trim()).toBe('Start it anyway');
    expect(apply).not.toHaveBeenCalled();
  });

  it('starts the next plan at once where the view knows no scope', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const apply = vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'relay-hardening', subjectKind: 'epic' } });

    await fireEvent.click(await screen.findByTestId('action-next'));

    // A row of Running Work knows neither the scope nor the count: nothing is weighed, so the act
    // starts the plan instead of asking about a scope it cannot name.
    await waitFor(() => {
      expect(apply).toHaveBeenCalledWith('relay-hardening', 'next', { over_scope: false });
    });
    expect(screen.queryByTestId('over-scope-confirm')).not.toBeInTheDocument();
  });

  it('waits with the next plan while the epic itself is not read', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    const apply = vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue(running);
    render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic', scopeKnown: false },
    });

    const next = await screen.findByTestId('action-next');

    // Nothing weighs a scope it has not read: the act is refused with its reason, and sends nothing.
    expect(next).not.toBeDisabled();
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next).toHaveAttribute(
      'title',
      'The epic is still being read; the next plan cannot start yet.',
    );
    await fireEvent.click(next);
    expect(apply).not.toHaveBeenCalled();
  });

  it('keeps the hold dialogue shut when the read behind it fails', async () => {
    const hold = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'the plan reads cui-http, which this project may not read',
      attempts: 3,
      acts: ['retry', 'end_plan'],
    };
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      state: 'held',
      actions: [{ action: 'resolve_hold', available: true }],
    });
    vi.spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([hold])
      .mockRejectedValue(new Error('the ledger is landing'));

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    // The hold is listed, never opened on its own.
    expect(await screen.findByTestId('control-hold-H-0001')).toBeInTheDocument();
    expect(screen.queryByTestId('hold-modal')).not.toBeInTheDocument();

    // Act: the fresh read fails, so the dialogue would show a hold nobody confirmed any more.
    await fireEvent.click(await screen.findByTestId('action-resolve_hold'));

    expect(await screen.findByTestId('control-failure')).toHaveTextContent(
      'The act did not go through: Update the client and try again; if the refusal stays, look at the details.',
    );
    expect(screen.queryByTestId('hold-modal')).not.toBeInTheDocument();
  });

  it('ignores an earlier hold read that settles after the subject changed', async () => {
    const holdA: HoldRecord = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 1,
      acts: ['retry'],
    };
    const holdB: HoldRecord = {
      hold_id: 'H-0002',
      subject_id: 'relay-metrics',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 1,
      acts: ['retry'],
    };
    let settleA: (holds: HoldRecord[]) => void = () => {};
    const pendingA = new Promise<HoldRecord[]>((resolve) => {
      settleA = resolve;
    });
    let fixReads = 0;
    vi.spyOn(apiClient, 'getPlanActions').mockImplementation(async (id) => ({
      ...running,
      subject_id: id,
      state: 'held',
      actions: [{ action: 'resolve_hold', available: true }],
    }));
    vi.spyOn(apiClient, 'getPlanHolds').mockImplementation((id) => {
      if (id === 'fix-relay') {
        fixReads += 1;
        return fixReads === 1 ? Promise.resolve([holdA]) : pendingA;
      }
      return Promise.resolve([holdB]);
    });
    const { rerender } = render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan' },
    });

    await screen.findByTestId('control-hold-H-0001');
    await fireEvent.click(await screen.findByTestId('action-resolve_hold'));
    await rerender({ subjectId: 'relay-metrics', subjectKind: 'plan' });
    await waitFor(() => expect(apiClient.getPlanActions).toHaveBeenLastCalledWith('relay-metrics'));
    await fireEvent.click(await screen.findByTestId('action-resolve_hold'));
    expect(await screen.findByTestId('hold-modal')).toHaveTextContent(
      'A precondition of the step is not met.',
    );

    settleA([holdA]);
    await tick();
    expect(screen.getByTestId('hold-modal')).toHaveTextContent(
      'A precondition of the step is not met.',
    );
    expect(screen.queryByTestId('control-hold-H-0001')).not.toBeInTheDocument();
    expect(screen.getByTestId('control-hold-H-0002')).toBeInTheDocument();
  });

  it('draws no act the panel cannot run, and posts none', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      actions: [...running.actions, { action: 'teleport', available: true }],
    });
    const apply = vi.spyOn(apiClient, 'applyPlanAction').mockResolvedValue(running);

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('action-pause')).toBeInTheDocument();
    const menu = await openOverflow();

    // The runtime's own acts still stand, in the bar and in its overflow.
    expect(within(menu).getByTestId('action-cancel')).toBeInTheDocument();
    expect(screen.queryByTestId('action-teleport')).not.toBeInTheDocument();
    expect(apply).not.toHaveBeenCalled();
  });

  it('counts the started plan in the Next notice from the count before the action (WR2-134)', async () => {
    let settle: (actions: WorkActions) => void = () => {};
    const pending = new Promise<WorkActions>((resolve) => {
      settle = resolve;
    });
    const epicRunning = {
      subject_id: 'relay-hardening',
      subject_kind: 'epic' as const,
      state: 'running',
      actions: [{ action: 'next', available: true }],
    };
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue(epicRunning);
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    vi.spyOn(apiClient, 'applyEpicAction').mockReturnValue(pending);
    const { rerender } = render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic', running: 1, scope: 3 },
    });
    await fireEvent.click(await screen.findByTestId('action-next'));
    // An event refresh moves the prop to two while the action response is still in flight.
    await rerender({
      subjectId: 'relay-hardening',
      subjectKind: 'epic',
      running: 2,
      scope: 3,
    });
    settle({
      ...epicRunning,
      started_plan: 'relay-token-store',
      actions: [],
    });
    await waitFor(() =>
      expect(screen.getByTestId('control-notice')).toHaveTextContent('2 of 3 at once'),
    );
  });

  it('keeps a reopened dialogue when an earlier opening’s completion lands', async () => {
    let settle: (actions: WorkActions) => void = () => {};
    const pending = new Promise<WorkActions>((resolve) => {
      settle = resolve;
    });
    const onChanged = vi.fn();
    vi.spyOn(apiClient, 'applyPlanAction').mockReturnValue(pending);
    const rendered = render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan', onChanged },
    });

    await fireEvent.click(await screen.findByTestId('action-pause'));
    await fireEvent.click(screen.getByTestId('pause-confirm'));
    await fireEvent.click(screen.getByTestId('pause-keep'));
    await waitFor(() =>
      expect(screen.queryByTestId('control-dialog-pause')).not.toBeInTheDocument(),
    );

    // The row menu opens the same plan's pause again while the first request still runs.
    await rendered.component.runAct('pause');
    await waitFor(() => expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument());

    settle(running);
    await waitFor(() => expect(onChanged).toHaveBeenCalled());
    expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument();
  });

  it('gives the focus back to the opener once the confirmed act settles', async () => {
    let settle: (actions: WorkActions) => void = () => {};
    const pending = new Promise<WorkActions>((resolve) => {
      settle = resolve;
    });
    vi.spyOn(apiClient, 'applyPlanAction').mockReturnValue(pending);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const pause = await screen.findByTestId('action-pause');
    await fireEvent.click(pause);
    await fireEvent.click(screen.getByTestId('pause-confirm'));

    // While the request runs the dialogue stays open, showing the act is on its way, and the
    // opener is disabled: it cannot take the focus yet.
    await waitFor(() => {
      expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument();
    });
    expect(document.activeElement).not.toBe(pause);

    settle(running);

    await waitFor(() => {
      expect(screen.queryByTestId('control-dialog-pause')).not.toBeInTheDocument();
      expect(document.activeElement).toBe(pause);
    });
  });

  it('moves the focus to the first control that can run when the act removes the opener', async () => {
    let settle: (actions: WorkActions) => void = () => {};
    const pending = new Promise<WorkActions>((resolve) => {
      settle = resolve;
    });
    vi.spyOn(apiClient, 'getPlanActions')
      .mockResolvedValueOnce(running)
      .mockResolvedValue({
        ...running,
        state: 'paused',
        actions: [{ action: 'start', available: true }],
      });
    vi.spyOn(apiClient, 'applyPlanAction').mockReturnValue(pending);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await fireEvent.click(await screen.findByTestId('action-pause'));
    await fireEvent.click(screen.getByTestId('pause-confirm'));
    settle(running);

    await waitFor(() => {
      expect(screen.queryByTestId('action-pause')).not.toBeInTheDocument();
      expect(document.activeElement).toBe(screen.getByTestId('action-start'));
    });
  });

  it('keeps the focus in the end dialogue and names its consequence', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    const dialog = await screen.findByTestId('control-dialog-end');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog.querySelector('.dialog__consequences')).toHaveTextContent(
      'the plan is archived as cancelled',
    );

    const reason = screen.getByTestId('end-reason');
    reason.focus();
    const buttons = Array.from(
      dialog.querySelectorAll<HTMLElement>('button:not([disabled]), input:not([disabled])'),
    );
    const last = buttons[buttons.length - 1];
    last.focus();
    const tab = new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true });
    last.dispatchEvent(tab);
    expect(tab.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(buttons[0]);
  });

  it('moves the focus from the dialog box to its last control on Shift+Tab', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-cancel'));
    const dialog = await screen.findByTestId('control-dialog-end');

    // The box itself takes the focus when the dialogue opens: it is the trap's own starting point.
    await waitFor(() => expect(document.activeElement).toBe(dialog));

    const controls = Array.from(
      dialog.querySelectorAll<HTMLElement>('button:not([disabled]), input:not([disabled])'),
    );
    const last = controls[controls.length - 1];
    const shiftTab = new KeyboardEvent('keydown', {
      key: 'Tab',
      shiftKey: true,
      bubbles: true,
      cancelable: true,
    });

    dialog.dispatchEvent(shiftTab);

    expect(shiftTab.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(last);
  });

  it('closes a dialogue on Escape and gives the focus back', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const pause = await screen.findByTestId('action-pause');
    await fireEvent.click(pause);
    expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument();

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => {
      expect(screen.queryByTestId('control-dialog-pause')).not.toBeInTheDocument();
    });
    expect(document.activeElement).toBe(pause);
  });

  it('drops the decision act another view owns instead of posting it', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      state: 'waiting',
      actions: [{ action: 'decision', available: true }],
    });
    const apply = vi.spyOn(apiClient, 'applyPlanAction').mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await screen.findByTestId('control-actions');
    expect(screen.queryByTestId('action-decision')).not.toBeInTheDocument();
    expect(apply).not.toHaveBeenCalled();
  });

  it('routes the report act to the completion report instead of posting it', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      state: 'waiting',
      actions: [
        { action: 'pause', available: true },
        { action: 'report', available: true },
      ],
    });
    const apply = vi.spyOn(apiClient, 'applyPlanAction').mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-report'));

    await waitFor(() => expect(window.location.pathname).toBe('/reports'));
    // The act knows the plan; the report's own address follows once the view resolves its id.
    expect(window.location.search).toBe('');
    expect(apply).not.toHaveBeenCalled();
  });

  it('opens the plan’s hold for the resolve_hold act instead of posting it', async () => {
    const hold = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'the plan reads cui-http, which this project may not read',
      attempts: 3,
      acts: ['retry', 'end_plan'],
    };
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      state: 'held',
      actions: [{ action: 'resolve_hold', available: true }],
    });
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([hold]);
    const apply = vi.spyOn(apiClient, 'applyPlanAction').mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('control-hold-H-0001')).toBeInTheDocument();

    await fireEvent.click(await screen.findByTestId('action-resolve_hold'));

    expect(await screen.findByTestId('hold-modal')).toBeInTheDocument();
    expect(apply).not.toHaveBeenCalledWith('fix-relay', 'resolve_hold', expect.anything());
  });

  it('opens the plan settings and reports where a change applies', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    expect(await screen.findByTestId('settings-modal')).toBeInTheDocument();

    await fireEvent.change(screen.getByTestId('settings-value-landing'), {
      target: { value: 'landing.main' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    await waitFor(() => {
      expect(apiClient.updatePlanSettings).toHaveBeenCalledWith(
        'fix-relay',
        'landing',
        'landing.main',
        7,
      );
    });
    expect(await screen.findByTestId('settings-notice')).toHaveTextContent(
      "Applies where fix-relay next reads it; the plan's version becomes 8.",
    );
  });

  it('sends the second write of one Save with the revision the first returned', async () => {
    const twoFields: PlanSettingsRecord = {
      plan_id: 'fix-relay',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.pull-request',
          origin: 'project',
          choices: ['landing.pull-request', 'landing.main'],
        },
        {
          aspect: 'method',
          value: 'method.test-first',
          origin: 'machine',
          choices: ['method.test-first', 'method.tests-after'],
        },
      ],
    };
    vi.spyOn(apiClient, 'getPlanSettings')
      .mockResolvedValueOnce(twoFields)
      .mockResolvedValue({
        ...twoFields,
        revision: 8,
        values: twoFields.values.map((entry) =>
          entry.aspect === 'landing' ? { ...entry, value: 'landing.main' } : entry,
        ),
      });
    const update = vi
      .spyOn(apiClient, 'updatePlanSettings')
      .mockResolvedValue({ applied: true, conflict: false, revision: 8 });

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    await fireEvent.change(await screen.findByTestId('settings-value-landing'), {
      target: { value: 'landing.main' },
    });
    await fireEvent.change(screen.getByTestId('settings-value-method'), {
      target: { value: 'method.tests-after' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    await waitFor(() => expect(update).toHaveBeenCalledTimes(2));
    expect(update.mock.calls[0][3]).toBe(7);
    expect(update.mock.calls[1][3]).toBe(8);
    expect(update.mock.calls[1][2]).toBe('method.tests-after');
  });

  it('sends the second write with the dialogue’s own last answer, so a foreign write between them conflicts', async () => {
    const twoFields: PlanSettingsRecord = {
      plan_id: 'fix-relay',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.pull-request',
          origin: 'project',
          choices: ['landing.pull-request', 'landing.main'],
        },
        {
          aspect: 'method',
          value: 'method.test-first',
          origin: 'machine',
          choices: ['method.test-first', 'method.tests-after'],
        },
      ],
    };
    // The panel's fresh read sees revision 9: another client wrote between the two fields.
    vi.spyOn(apiClient, 'getPlanSettings')
      .mockResolvedValueOnce(twoFields)
      .mockResolvedValue({
        ...twoFields,
        revision: 9,
        values: twoFields.values.map((entry) =>
          entry.aspect === 'method' ? { ...entry, value: 'method.tests-after' } : entry,
        ),
      });
    // A server like the runtime's: the revision it holds decides, not the one the panel read.
    const update = vi
      .spyOn(apiClient, 'updatePlanSettings')
      .mockImplementation(async (_plan, _aspect, _value, revision) =>
        revision === 7
          ? { applied: true, conflict: false, revision: 8 }
          : { applied: false, conflict: true, revision: 9, current_value: 'method.tests-after' },
      );

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    await fireEvent.change(await screen.findByTestId('settings-value-landing'), {
      target: { value: 'landing.main' },
    });
    await fireEvent.change(screen.getByTestId('settings-value-method'), {
      target: { value: 'method.tests-after' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    await waitFor(() => expect(update).toHaveBeenCalledTimes(2));
    expect(update.mock.calls[1][3]).toBe(8);
    expect(await screen.findByTestId('settings-conflict')).toBeInTheDocument();
  });

  it('keeps a committed write when the refresh that follows fails', async () => {
    const twoFields: PlanSettingsRecord = {
      plan_id: 'fix-relay',
      revision: 7,
      values: [
        {
          aspect: 'landing',
          value: 'landing.pull-request',
          origin: 'project',
          choices: ['landing.pull-request', 'landing.main'],
        },
      ],
    };
    vi.spyOn(apiClient, 'getPlanSettings')
      .mockResolvedValueOnce(twoFields)
      .mockRejectedValue(new Error('503'));
    vi.spyOn(apiClient, 'updatePlanSettings').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 8,
    });

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });
    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    await fireEvent.change(await screen.findByTestId('settings-value-landing'), {
      target: { value: 'landing.main' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    // The field was written: the panel says where it applies, never that it was refused.
    expect(await screen.findByTestId('settings-notice')).toHaveTextContent('Applies where');
    expect(screen.getByTestId('settings-notice')).not.toHaveTextContent('is refused');
  });

  it('keeps Save out of a conflict, so a second Save cannot overwrite the foreign value', async () => {
    const update = vi.spyOn(apiClient, 'updatePlanSettings').mockResolvedValue({
      applied: false,
      conflict: true,
      revision: 8,
      current_value: 'landing.main',
    });
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    await fireEvent.change(await screen.findByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));
    expect(await screen.findByTestId('settings-conflict')).toBeInTheDocument();

    // Save stays out of the conflict: only the operator's choice moves it on.
    expect(screen.getByTestId('settings-save')).toHaveAttribute('aria-disabled', 'true');
    await fireEvent.click(screen.getByTestId('settings-conflict-apply-again'));
    await waitFor(() => expect(update).toHaveBeenCalledTimes(2));
    // Apply again carries the conflict's own revision, never the form's token.
    expect(update.mock.calls[1][3]).toBe(8);
  });

  it('shows a conflict and applies the same change against the current revision', async () => {
    vi.spyOn(apiClient, 'updatePlanSettings').mockResolvedValueOnce({
      applied: false,
      conflict: true,
      revision: 8,
      current_value: 'landing.main',
    });
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));
    await fireEvent.change(await screen.findByTestId('settings-value-landing'), {
      target: { value: 'landing.files' },
    });
    await fireEvent.click(screen.getByTestId('settings-save'));

    expect(await screen.findByTestId('settings-conflict')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('settings-conflict-apply-again'));

    await waitFor(() => {
      expect(apiClient.updatePlanSettings).toHaveBeenLastCalledWith(
        'fix-relay',
        'landing',
        'landing.files',
        8,
      );
    });
  });

  it('toggles a named value of an epic rather than flipping it', async () => {
    const epic: WorkActions = {
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      auto_enabled: true,
      overlap_max_files: 0,
      actions: [
        { action: 'next', available: true },
        { action: 'auto', available: true },
      ],
    };
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue(epic);
    render(WorkControlPanel, { props: { subjectId: 'relay-hardening', subjectKind: 'epic' } });

    expect(await screen.findByTestId('action-next')).toBeInTheDocument();
    await openOverflow();
    expect(screen.getByTestId('action-auto')).toHaveTextContent('Automatic: on');
    await fireEvent.click(screen.getByTestId('action-auto'));

    await waitFor(() => {
      expect(apiClient.applyEpicAction).toHaveBeenCalledWith('relay-hardening', 'auto', {
        enabled: false,
      });
    });
  });

  it('shows the archive check and keeps archiving disabled until every line passes', async () => {
    const onReview = vi.fn();
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'archive', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockResolvedValue(archiveCheck);
    render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic', onReview },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-archive'));
    expect(
      await screen.findByRole('dialog', { name: 'Archive relay-hardening?' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('archive-line-control.archive.open_findings')).toBeInTheDocument();
    expect(
      screen
        .getByTestId('archive-line-control.archive.open_findings')
        .querySelector('[role="img"]')
        ?.getAttribute('aria-label'),
    ).toBe('not met');
    expect(
      screen
        .getByTestId('archive-line-control.archive.no_plan_active')
        .querySelector('[role="img"]')
        ?.getAttribute('aria-label'),
    ).toBe('passed');
    expect(screen.getByTestId('archive-carried')).toHaveTextContent('3 kept findings');
    expect(screen.queryByTestId('archive-line-control.archive.carried')).not.toBeInTheDocument();
    expect(screen.getByTestId('control-dialog-archive')).not.toHaveTextContent('{findings');
    expect(screen.getByTestId('archive-confirm')).toHaveAttribute('aria-disabled', 'true');
    expect(
      document.getElementById(
        screen.getByTestId('archive-confirm').getAttribute('aria-describedby') as string,
      ),
    ).toHaveTextContent('Resolve the open check first.');

    await fireEvent.click(screen.getByTestId('archive-review-findings'));
    expect(onReview).toHaveBeenCalledWith('findings');
  });

  it('names the archive check’s failed read, not a bare ellipsis', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'archive', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockRejectedValue(new Error('none'));
    render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-archive'));

    const failed = await screen.findByTestId('archive-check-failed');
    expect(failed).toHaveTextContent('The archive check could not be read');
    const dialog = screen.getByTestId('control-dialog-archive');
    expect(within(dialog).queryByText('…')).toBeNull();
  });

  it('holds the archive check’s retry while its read runs, so one click reads once', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'archive', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck')
      .mockRejectedValueOnce(new Error('none'))
      // The retry's own read never answers within the test: it is still pending.
      .mockReturnValue(new Promise<ArchiveCheck>(() => {}));
    render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-archive'));
    await screen.findByTestId('archive-check-retry');

    await fireEvent.click(screen.getByTestId('archive-check-retry'));

    // The read the first click started is pending: the act says so and takes no second click.
    await waitFor(() => expect(screen.getByTestId('archive-check-retry')).toBeDisabled());
    await fireEvent.click(screen.getByTestId('archive-check-retry'));
    expect(apiClient.getEpicArchiveCheck).toHaveBeenCalledTimes(2);
  });

  it('opens the pause as a modal dialog named by its title and gives the focus back on Escape', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const pause = await screen.findByTestId('action-pause');
    pause.focus();
    await fireEvent.click(pause);
    const dialog = await screen.findByRole('dialog', { name: 'Pause fix-relay?' });

    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog.contains(document.activeElement)).toBe(true);

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() =>
      expect(screen.queryByTestId('control-dialog-pause')).not.toBeInTheDocument(),
    );
    expect(document.activeElement).toBe(pause);
  });

  it('opens raise, overlap and archive as modal dialogs that close on Escape', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [
        { action: 'next', available: true },
        { action: 'common_files', available: true },
        { action: 'archive', available: true },
      ],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockResolvedValue(archiveCheck);
    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        scope: 3,
        running: 3,
      },
    });

    const cases = [
      { act: 'next', name: 'Next plan', inBar: true, openerId: 'action-next' },
      {
        act: 'common_files',
        name: 'Change the common files allowed',
        inBar: false,
        openerId: 'action-bar-overflow',
      },
      {
        act: 'archive',
        name: 'Archive relay-hardening?',
        inBar: false,
        openerId: 'action-bar-overflow',
      },
    ];
    for (const entry of cases) {
      let opener: HTMLElement | null;
      if (entry.inBar) {
        opener = await screen.findByTestId(`action-${entry.act}`);
      } else {
        const menu = await openOverflow();
        opener = menu.querySelector<HTMLElement>(`[data-testid="action-${entry.act}"]`);
      }
      opener?.focus();
      await fireEvent.click(opener as HTMLElement);

      const dialog = await screen.findByRole('dialog', { name: entry.name });
      expect(dialog.contains(document.activeElement)).toBe(true);

      await fireEvent.keyDown(window, { key: 'Escape' });

      await waitFor(() =>
        expect(screen.queryByRole('dialog', { name: entry.name })).not.toBeInTheDocument(),
      );
      expect(document.activeElement).toBe(screen.getByTestId(entry.openerId));
    }
  });

  it('changes nothing on a window Escape while no dialog is open', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });
    await screen.findByTestId('action-pause');

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(apiClient.applyPlanAction).not.toHaveBeenCalled();
  });

  it('closes the plan settings on Escape and returns the focus to the overflow trigger', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });
    const trigger = await screen.findByTestId('action-bar-overflow');

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-settings'));

    const dialog = await screen.findByRole('dialog', { name: 'Settings · fix-relay' });
    expect(dialog.contains(document.activeElement)).toBe(true);

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => expect(screen.queryByTestId('settings-modal')).not.toBeInTheDocument());
    expect(document.activeElement).toBe(trigger);
  });

  it('offers to start one plan over the full scope, which stays as it is (CC-032)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'next', available: true }],
    });
    render(WorkControlPanel, {
      props: {
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        scope: 3,
        running: 3,
        nextPlan: 'relay-token-rotation',
      },
    });

    await fireEvent.click(await screen.findByTestId('action-next'));
    expect(screen.getByTestId('over-scope-confirm')).toHaveTextContent(
      'Start it anyway (4 of 3 at once)',
    );
    await fireEvent.click(screen.getByTestId('over-scope-confirm'));

    await waitFor(() => {
      expect(apiClient.applyEpicAction).toHaveBeenCalledWith('relay-hardening', 'next', {
        over_scope: true,
      });
    });
  });

  it('opens the hold that holds the plan and reports a release', async () => {
    const hold = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'the plan reads cui-http, which this project may not read',
      attempts: 3,
      acts: ['retry', 'end_plan'],
    };
    vi.spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([hold])
      .mockResolvedValueOnce([hold])
      .mockResolvedValue([]);
    vi.spyOn(apiClient, 'resolveHold').mockResolvedValue({
      hold_id: 'H-0001',
      released: true,
      subject: 'fix-relay',
    });

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('control-hold-H-0001')).toBeInTheDocument();
    expect(screen.queryByTestId('hold-modal')).not.toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('open-hold-H-0001'));
    expect(await screen.findByTestId('hold-modal')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('hold-act-retry'));

    await waitFor(() => {
      expect(apiClient.resolveHold).toHaveBeenCalledWith('fix-relay', 'H-0001', 'retry', undefined);
    });
  });

  it('lists every hold with its cause, since when and what it awaits, and opens no dialogue on its own (WR2-121, WR2-122, WR2-123, WR2-142)', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-12-30T10:00:00Z'));
    const holds = [
      {
        hold_id: 'H-0001',
        subject_id: 'fix-relay',
        subject_kind: 'plan',
        kind: 'overdue',
        cause: 'no_change',
        since: '2026-12-30T10:00:00Z',
        attempts: 0,
        acts: ['observe_now', 'cancel_run', 'end_plan'],
        pull_request_url: 'https://github.com/plan-marshall/pm-mcp-clients/pull/214',
        awaited: {
          kind: 'wait',
          id: 'ci-214',
          since: '2026-12-30T09:00:00Z',
          duration: 900,
          last_change: '2026-12-30T09:15:00Z',
        },
      },
      {
        hold_id: 'H-0003',
        subject_id: 'fix-relay',
        subject_kind: 'plan',
        kind: 'condition',
        cause: 'precondition_unmet',
        since: '2026-12-30T10:00:00Z',
        attempts: 0,
        acts: ['retry'],
        awaited: {
          kind: 'job',
          id: 'build-17',
          since: '2026-12-30T09:00:00Z',
          duration: 600,
        },
      },
      {
        hold_id: 'H-0002',
        subject_id: 'fix-relay',
        subject_kind: 'plan',
        kind: 'condition',
        cause: 'precondition_unmet',
        attempts: 1,
        acts: ['retry', 'end_plan'],
      },
    ];
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue(holds as never);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const list = await screen.findByTestId('control-holds');
    expect(list).toContainElement(screen.getByTestId('control-hold-H-0001'));
    expect(list).toContainElement(screen.getByTestId('control-hold-H-0002'));
    expect(screen.getByTestId('control-hold-H-0001')).toHaveTextContent(
      'The awaited object showed no change within its bound.',
    );
    expect(screen.getByTestId('hold-awaited-H-0001')).toHaveTextContent(
      'Awaits: the checks of #214 · no change for 45 min · expected 15 min',
    );
    expect(screen.getByTestId('hold-awaited-H-0003')).toHaveTextContent(
      /Awaits: job build-17 · since .* · expected 10 min/,
    );
    expect(screen.getByTestId('open-hold-H-0001')).toHaveTextContent('Unblock');
    expect(screen.getByTestId('open-hold-H-0001')).toHaveAccessibleName(
      'Unblock: The awaited object showed no change within its bound.',
    );
    expect(screen.getByTestId('open-hold-H-0002')).toHaveAccessibleName(
      'Unblock: A precondition of the step is not met.',
    );
    expect(screen.queryByTestId('hold-modal')).not.toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('open-hold-H-0002'));
    expect(await screen.findByTestId('hold-modal')).toHaveTextContent(
      'A precondition of the step is not met.',
    );
    vi.useRealTimers();
  });

  it('uses the sentence of the kind where a cause is not in the closed list', async () => {
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValue([
      {
        hold_id: 'H-0001',
        subject_id: 'fix-relay',
        subject_kind: 'plan',
        kind: 'condition',
        cause: 'a future cause',
        attempts: 0,
        acts: ['retry'],
      },
    ]);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('control-hold-H-0001')).toHaveTextContent(
      'A condition holds the plan.',
    );
    expect(screen.getByTestId('control-hold-H-0001')).not.toHaveTextContent('a future cause');
  });

  it('says that a plan ended when a hold act released it, never that it goes on', async () => {
    const hold = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 0,
      acts: ['end_plan'],
    };
    vi.spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([hold])
      .mockResolvedValueOnce([hold])
      .mockResolvedValue([]);
    vi.spyOn(apiClient, 'resolveHold').mockResolvedValue({
      hold_id: 'H-0001',
      released: true,
      subject: 'fix-relay',
    });
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await screen.findByTestId('control-hold-H-0001');
    await fireEvent.click(screen.getByTestId('open-hold-H-0001'));
    await fireEvent.click(await screen.findByTestId('hold-act-end_plan'));
    await fireEvent.input(screen.getByTestId('hold-reason'), {
      target: { value: 'obsolete' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('control-notice')).toHaveTextContent(
      'fix-relay has ended. Find it under Ended work.',
    );
    expect(screen.getByTestId('control-notice')).not.toHaveTextContent('goes on');
  });

  it('keeps the confirmation and its typed reason while the act runs and when it is refused', async () => {
    const hold = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 0,
      acts: ['end_plan'],
    };
    vi.spyOn(apiClient, 'getPlanHolds').mockResolvedValueOnce([hold]).mockResolvedValueOnce([hold]);
    let rejectResolve: (reason: unknown) => void = () => {};
    vi.spyOn(apiClient, 'resolveHold').mockReturnValue(
      new Promise((_resolve, reject) => {
        rejectResolve = reject;
      }) as never,
    );
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await screen.findByTestId('control-hold-H-0001');
    await fireEvent.click(screen.getByTestId('open-hold-H-0001'));
    await fireEvent.click(await screen.findByTestId('hold-act-end_plan'));
    await fireEvent.input(screen.getByTestId('hold-reason'), {
      target: { value: 'the reason typed' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(screen.getByTestId('confirm-dialog-confirm')).toHaveAttribute('aria-busy', 'true'),
    );
    expect(screen.getByTestId('hold-confirm')).toBeInTheDocument();
    expect(screen.getByTestId('hold-reason')).toHaveValue('the reason typed');

    rejectResolve(new ClientError('timeout'));
    expect(await screen.findByTestId('hold-confirm-failure')).toHaveTextContent(
      'The act did not go through: Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(screen.getByTestId('hold-confirm')).toBeInTheDocument();
    expect(screen.getByTestId('hold-reason')).toHaveValue('the reason typed');
  });

  it('moves the focus to the page heading when no act is left in its own panel', async () => {
    const planA: WorkActions = {
      ...running,
      subject_id: 'plan-a',
      actions: [
        { action: 'pause', available: true },
        { action: 'cancel', available: true },
      ],
    };
    const planAEnded: WorkActions = {
      ...planA,
      state: 'ended',
      actions: [],
    };
    const planB: WorkActions = { ...running, subject_id: 'plan-b' };
    vi.spyOn(apiClient, 'getPlanActions').mockImplementation(async (id) =>
      id === 'plan-a' ? planA : planB,
    );
    const pauseA = Promise.withResolvers<WorkActions>();
    vi.spyOn(apiClient, 'applyPlanAction').mockReturnValue(pauseA.promise);
    const heading = document.createElement('h1');
    heading.textContent = 'Page heading';
    document.body.append(heading);
    try {
      const other = render(WorkControlPanel, {
        props: { subjectId: 'plan-b', subjectKind: 'plan' },
      });
      const own = render(WorkControlPanel, {
        props: { subjectId: 'plan-a', subjectKind: 'plan' },
      });
      await within(own.container).findByTestId('action-pause');
      await within(other.container).findByTestId('action-pause');
      vi.mocked(apiClient.getPlanActions).mockImplementation(async (id) =>
        id === 'plan-a' ? planAEnded : planB,
      );
      await fireEvent.click(within(own.container).getByTestId('action-pause'));
      await fireEvent.click(await screen.findByTestId('pause-confirm'));
      pauseA.resolve(planA);

      await waitFor(() => expect(document.activeElement).toBe(heading));
      expect(within(other.container).getByTestId('action-pause')).not.toHaveFocus();
    } finally {
      heading.remove();
    }
  });

  it('moves the focus into its own panel, not into a second panel on the page', async () => {
    const planA: WorkActions = {
      ...running,
      subject_id: 'plan-a',
      actions: [
        { action: 'pause', available: true },
        { action: 'cancel', available: true },
      ],
    };
    const planAPaused: WorkActions = {
      ...planA,
      state: 'paused',
      actions: [{ action: 'start', available: true }],
    };
    const planB: WorkActions = {
      ...running,
      subject_id: 'plan-b',
      actions: [
        { action: 'pause', available: true },
        { action: 'cancel', available: true },
      ],
    };
    vi.spyOn(apiClient, 'getPlanActions').mockImplementation(async (id) =>
      id === 'plan-a' ? planA : planB,
    );
    const pauseA = Promise.withResolvers<WorkActions>();
    vi.spyOn(apiClient, 'applyPlanAction').mockReturnValue(pauseA.promise);

    const second = render(WorkControlPanel, {
      props: { subjectId: 'plan-b', subjectKind: 'plan' },
    });
    const first = render(WorkControlPanel, {
      props: { subjectId: 'plan-a', subjectKind: 'plan' },
    });
    await within(first.container).findByTestId('action-pause');
    await within(second.container).findByTestId('action-pause');

    vi.mocked(apiClient.getPlanActions).mockImplementation(async (id) =>
      id === 'plan-a' ? planAPaused : planB,
    );
    await fireEvent.click(within(first.container).getByTestId('action-pause'));
    await fireEvent.click(await screen.findByTestId('pause-confirm'));
    pauseA.resolve(planA);

    await waitFor(() => expect(within(first.container).getByTestId('action-start')).toHaveFocus());
    expect(within(second.container).getByTestId('action-pause')).not.toHaveFocus();
  });

  it('reads the acts and holds again when an event of the subject arrives, not for another subject', async () => {
    let handler: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((listen) => {
      handler = listen as (event: string, data: unknown) => void;
      return () => {};
    });
    const holdA = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 0,
      acts: ['retry'],
    };
    const holdB = { ...holdA, hold_id: 'H-0002', cause: 'footprint_violation' };
    const actions = vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue(running);
    const holds = vi
      .spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([holdA])
      .mockResolvedValue([holdB]);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    await screen.findByTestId('control-hold-H-0001');
    const actionsBefore = actions.mock.calls.length;
    const holdsBefore = holds.mock.calls.length;
    const emit = (event: string, data: unknown) =>
      (handler as ((event: string, data: unknown) => void) | null)?.(event, data);
    emit('hold.opened', {
      scope: { kind: 'plan', id: 'fix-relay' },
      hold_id: 'H-0002',
      kind: 'held',
    });
    await waitFor(() => expect(screen.getByTestId('control-hold-H-0002')).toBeInTheDocument());
    expect(holds.mock.calls.length).toBeGreaterThan(holdsBefore);
    expect(actions.mock.calls.length).toBeGreaterThan(actionsBefore);

    const readAgain = holds.mock.calls.length;
    emit('hold.cleared', {
      scope: { kind: 'plan', id: 'fix-relay' },
      hold_id: 'H-0002',
      kind: 'held',
      cleared_by: 'act',
    });
    await waitFor(() => expect(holds.mock.calls.length).toBeGreaterThan(readAgain));

    const beforeOther = holds.mock.calls.length;
    emit('hold.opened', {
      scope: { kind: 'plan', id: 'relay-other' },
      hold_id: 'H-0003',
      kind: 'held',
    });
    await tick();
    expect(holds.mock.calls).toHaveLength(beforeOther);
  });

  it('waits for a newer hold read before opening a hold after an event', async () => {
    let handler: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((listen) => {
      handler = listen as (event: string, data: unknown) => void;
      return () => {};
    });
    const hold: HoldRecord = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 0,
      acts: ['retry'],
    };
    const openRead = Promise.withResolvers<HoldRecord[]>();
    const loadRead = Promise.withResolvers<HoldRecord[]>();
    const holds = vi
      .spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([hold])
      .mockReturnValueOnce(openRead.promise as never)
      .mockReturnValueOnce(loadRead.promise as never)
      .mockResolvedValue([]);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    // The operator clicks Unblock just before a hold event starts a newer panel read.
    await screen.findByTestId('open-hold-H-0001');
    await fireEvent.click(screen.getByTestId('open-hold-H-0001'));
    await waitFor(() => expect(holds).toHaveBeenCalledTimes(2));
    (handler as ((event: string, data: unknown) => void) | null)?.('hold.cleared', {
      scope: { kind: 'plan', id: 'fix-relay' },
      hold_id: 'H-0001',
      kind: 'held',
      cleared_by: 'act',
    });
    await waitFor(() => expect(holds).toHaveBeenCalledTimes(3));
    openRead.resolve([hold]);
    await waitFor(() => expect(holds).toHaveBeenCalledTimes(4));
    loadRead.reject(new ClientError('timeout'));

    await waitFor(() => expect(screen.queryByTestId('hold-modal')).not.toBeInTheDocument());
    expect(screen.queryByTestId('hold-act-retry')).not.toBeInTheDocument();
  });

  it('keeps a newer open-hold read when an older panel hold read settles after it', async () => {
    let handler: ((event: string, data: unknown) => void) | null = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((listen) => {
      handler = listen as (event: string, data: unknown) => void;
      return () => {};
    });
    const hold: HoldRecord = {
      hold_id: 'H-0001',
      subject_id: 'fix-relay',
      subject_kind: 'plan',
      kind: 'condition',
      cause: 'precondition_unmet',
      attempts: 0,
      acts: ['retry'],
    };
    const panelRead = Promise.withResolvers<HoldRecord[]>();
    const holds = vi
      .spyOn(apiClient, 'getPlanHolds')
      .mockResolvedValueOnce([hold])
      .mockReturnValueOnce(panelRead.promise as never)
      .mockResolvedValue([]);
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue(running);
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    // An event starts a panel read that captures the old hold and stays pending.
    await screen.findByTestId('open-hold-H-0001');
    (handler as ((event: string, data: unknown) => void) | null)?.('hold.opened', {
      scope: { kind: 'plan', id: 'fix-relay' },
      hold_id: 'H-0001',
      kind: 'condition',
    });
    await waitFor(() => expect(holds).toHaveBeenCalledTimes(2));

    // The hold cleared; the operator's open-hold read sees no hold.
    await fireEvent.click(screen.getByTestId('open-hold-H-0001'));
    await waitFor(() => expect(holds).toHaveBeenCalledTimes(3));
    await waitFor(() => expect(screen.queryByTestId('control-hold-H-0001')).toBeNull());

    // The older panel read answers later and must not restore the cleared hold.
    panelRead.resolve([hold]);
    await tick();
    expect(screen.queryByTestId('control-hold-H-0001')).toBeNull();
  });

  describe('the chat act', () => {
    beforeEach(() => {
      window.history.replaceState({}, '', '/');
      runtimeStore.set(makeRuntimeState({ currentRoute: 'overview', chatOpen: false }));
    });

    it.each([
      {
        name: 'a plan in a host without a chat column',
        props: { subjectId: 'fix-relay', subjectKind: 'plan' as const },
        address: '/plans/fix-relay?chat=open',
      },
      {
        name: 'an epic in a host without a chat column',
        props: { subjectId: 'relay-hardening', subjectKind: 'epic' as const },
        address: '/epics/relay-hardening?chat=open',
      },
      {
        name: 'an ended plan in a host without a chat column',
        props: { subjectId: 'codeberg-issues', subjectKind: 'plan' as const, ended: true },
        address: '/plans/codeberg-issues?chat=open',
      },
      {
        name: 'an ended epic in a host without a chat column',
        props: { subjectId: 'relay-hardening', subjectKind: 'epic' as const, ended: true },
        address: '/epics/relay-hardening?chat=open',
      },
    ])(
      'opens the page with its chat for $name, and draws no chat itself',
      async ({ props, address }) => {
        const request = vi.spyOn(apiClient, 'request');

        render(WorkControlPanel, { props: { ...props, projectId: 'pm-mcp-clients' } });
        await fireEvent.click(await screen.findByTestId('action-chat'));

        await waitFor(() =>
          expect(window.location.pathname + window.location.search).toBe(address),
        );
        expect(get(runtimeStore).chatOpen).toBe(true);
        // The chat stands beside its subject on that page: the panel reads none and draws none.
        expect(screen.queryByTestId('chat')).toBeNull();
        expect(request.mock.calls.filter(([, path]) => String(path).endsWith('/chat'))).toEqual([]);
      },
    );

    it('opens neither the page nor the chat while a form with unsaved changes keeps the page', async () => {
      const before = window.location.pathname + window.location.search;
      const form = mountDirtyForm();
      try {
        render(WorkControlPanel, {
          props: { subjectId: 'relay-hardening', subjectKind: 'epic', projectId: 'pm-mcp-clients' },
        });
        await fireEvent.click(await screen.findByTestId('action-chat'));

        expect(form.asked()).toBe(true);
        await form.settle(false);
        // Stay: the page that stays gets no chat column and no `chat=open` of the page not opened.
        expect(get(runtimeStore).chatOpen).toBe(false);
        expect(window.location.pathname + window.location.search).toBe(before);

        await fireEvent.click(screen.getByTestId('action-chat'));
        await form.settle(true);

        expect(window.location.pathname + window.location.search).toBe(
          '/epics/relay-hardening?chat=open',
        );
        expect(get(runtimeStore).chatOpen).toBe(true);
      } finally {
        form.unmount();
      }
    });

    it('keeps how the plan ended when the chat act opens the page of an ended plan', async () => {
      const endedPlan = { plan_id: 'codeberg-issues', outcome: 'merged' } as NonNullable<
        ReturnType<typeof makeRuntimeState>['selectedPlanEnded']
      >;
      runtimeStore.update((state) => ({ ...state, selectedPlanEnded: endedPlan }));

      render(WorkControlPanel, {
        props: {
          subjectId: 'codeberg-issues',
          subjectKind: 'plan',
          ended: true,
          projectId: 'pm-mcp-clients',
        },
      });
      await fireEvent.click(await screen.findByTestId('action-chat'));

      await waitFor(() => expect(get(runtimeStore).chatOpen).toBe(true));
      expect(window.location.pathname).toBe('/plans/codeberg-issues');
      expect(get(runtimeStore).selectedPlanEnded).toEqual(endedPlan);
    });

    it.each([
      { name: 'running work', ended: false },
      { name: 'ended work', ended: true },
    ])('hands the chat of $name to the page that hosts the panel', async ({ ended }) => {
      const onChat = vi.fn();

      render(WorkControlPanel, {
        props: { subjectId: 'fix-relay', subjectKind: 'plan', ended, onChat },
      });
      await fireEvent.click(await screen.findByTestId('action-chat'));

      expect(onChat).toHaveBeenCalledTimes(1);
      // The page's own column shows the chat: the address is the page's to write.
      expect(window.location.pathname + window.location.search).toBe('/');
      expect(screen.queryByTestId('chat')).toBeNull();
    });
  });

  it('reloads the actions when the subject changes', async () => {
    const { rerender } = render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan' },
    });

    expect(await screen.findByTestId('action-pause')).toBeInTheDocument();
    expect(apiClient.getPlanActions).toHaveBeenCalledWith('fix-relay');

    await rerender({ subjectId: 'relay-metrics', subjectKind: 'plan' });

    await waitFor(() => {
      expect(apiClient.getPlanActions).toHaveBeenLastCalledWith('relay-metrics');
    });
  });

  it('says why an action cannot run, as the advisory and as its description', async () => {
    vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
      ...running,
      actions: [
        { action: 'pause', available: false, reason: 'the ledger is landing' },
        { action: 'chat', available: true },
      ],
    });

    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    const pause = await screen.findByTestId('action-pause');
    const describedBy = pause.getAttribute('aria-describedby');

    expect(pause).not.toBeDisabled();
    expect(pause).toHaveAttribute('aria-disabled', 'true');
    expect(pause.getAttribute('title')).toBe('the ledger is landing');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)?.textContent).toContain(
      'the ledger is landing',
    );
  });

  it('shows why Archive cannot run under the entry of a landing epic, in the words of the catalogue (WR2-138)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'landing',
      overlap_max_files: 0,
      actions: [
        { action: 'chat', available: true },
        { action: 'archive', available: false, reason: 'ledger_landing' },
        { action: 'cancel', available: true },
      ],
    });
    render(WorkControlPanel, { props: { subjectId: 'relay-hardening', subjectKind: 'epic' } });

    await fireEvent.click(await screen.findByTestId('action-bar-overflow'));
    const archive = await screen.findByTestId('action-archive');
    const reason = document.getElementById(archive.getAttribute('aria-describedby') as string);

    expect(archive).toHaveAttribute('aria-disabled', 'true');
    expect(archive).toContainElement(reason);
    expect(reason).toHaveClass('act-menu__reason');
    expect(reason).toHaveTextContent('the ledger is landing');
  });

  it('names the panel and every control it offers', async () => {
    render(WorkControlPanel, { props: { subjectId: 'fix-relay', subjectKind: 'plan' } });

    expect(await screen.findByTestId('action-pause')).toBeInTheDocument();
    expect(screen.getByTestId('work-control')).toHaveAccessibleName();
    for (const button of screen.getAllByRole('button')) {
      expect(button).toHaveAccessibleName();
    }
  });

  it('draws no named landmark while it runs a row menu’s act without a bar', async () => {
    const rendered = render(WorkControlPanel, {
      props: { subjectId: 'fix-relay', subjectKind: 'plan', hideBar: true },
    });
    await waitFor(() => expect(apiClient.getPlanActions).toHaveBeenCalled());
    await waitFor(() => expect(screen.getByTestId('work-control')).toBeInTheDocument());

    // The row menu runs its act here: the panel then stands as the dialogues' host and nothing else.
    await rendered.component.runAct('pause');
    await waitFor(() => expect(screen.getByTestId('control-dialog-pause')).toBeInTheDocument());

    // The headless runner is a bare host for the dialogues: an empty "Actions · id" region would be
    // a landmark that names no content (`control.actions.title`).
    expect(screen.getByTestId('work-control').tagName).not.toBe('SECTION');
    expect(screen.queryByRole('region', { name: /Actions/ })).toBeNull();
  });

  it('derives handled act ids from the action tables and posts a dynamically added table act', async () => {
    expect(handledActIds('plan')).toEqual(tableActIds(PLAN_ACTS, ['decision']));
    expect(handledActIds('epic')).toEqual(tableActIds(EPIC_ACTS, ['decision']));

    const customAct = {
      id: 'custom_inspect',
      labelKey: 'control.plan.custom_inspect',
      role: 'overflow' as const,
    };
    PLAN_ACTS.running.push(customAct);
    try {
      vi.spyOn(apiClient, 'getPlanActions').mockResolvedValue({
        ...running,
        actions: [...running.actions!, { action: 'custom_inspect', available: true }],
      });

      const { unmount } = render(WorkControlPanel, {
        props: { subjectId: 'fix-relay', subjectKind: 'plan' },
      });

      const menu = await openOverflow();
      const customButton = within(menu).getByTestId('action-custom_inspect');
      expect(customButton).toBeInTheDocument();

      await fireEvent.click(customButton);
      expect(apiClient.applyPlanAction).toHaveBeenCalledWith('fix-relay', 'custom_inspect', {});
      unmount();
    } finally {
      const idx = PLAN_ACTS.running.indexOf(customAct);
      if (idx !== -1) {
        PLAN_ACTS.running.splice(idx, 1);
      }
    }

    const customEpicAct = {
      id: 'custom_epic_inspect',
      labelKey: 'control.epic.custom_epic_inspect',
      role: 'overflow' as const,
    };
    EPIC_ACTS.running.push(customEpicAct);
    try {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        actions: [
          { action: 'next', available: true },
          { action: 'custom_epic_inspect', available: true },
        ],
      });
      vi.spyOn(apiClient, 'getEpicArchiveCheck').mockResolvedValue(archiveCheck);

      const { unmount } = render(WorkControlPanel, {
        props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
      });

      const menu = await openOverflow();
      const customEpicButton = within(menu).getByTestId('action-custom_epic_inspect');
      expect(customEpicButton).toBeInTheDocument();

      await fireEvent.click(customEpicButton);
      expect(apiClient.applyEpicAction).toHaveBeenCalledWith(
        'relay-hardening',
        'custom_epic_inspect',
        {},
      );
      unmount();
    } finally {
      const idx = EPIC_ACTS.running.indexOf(customEpicAct);
      if (idx !== -1) {
        EPIC_ACTS.running.splice(idx, 1);
      }
    }
  });

  describe('epic settings act (PLAN-16 D3)', () => {
    it.each([
      {
        state: 'running',
        actions: [
          { action: 'next', available: true },
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      },
      {
        state: 'waiting',
        actions: [
          { action: 'next', available: true },
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      },
      {
        state: 'held',
        actions: [
          { action: 'auto', available: true },
          { action: 'chat', available: true },
        ],
      },
      { state: 'landing', actions: [{ action: 'chat', available: true }] },
    ])(
      'offers Epic settings… on a $state epic even when the server omits settings',
      async ({ state, actions }) => {
        vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
          subject_id: 'relay-hardening',
          subject_kind: 'epic',
          state,
          actions,
        });

        render(WorkControlPanel, {
          props: {
            subjectId: 'relay-hardening',
            subjectKind: 'epic',
            autoStart: true,
            overlapMaxFiles: 0,
            scope: 3,
          },
        });

        const menu = await openOverflow();
        expect(within(menu).getByTestId('action-settings')).toHaveTextContent('Epic settings…');
      },
    );

    it('does not offer Epic settings… on an ended epic', async () => {
      render(WorkControlPanel, {
        props: { subjectId: 'relay-hardening', subjectKind: 'epic', ended: true },
      });

      expect(await screen.findByTestId('action-chat')).toBeInTheDocument();
      expect(screen.queryByTestId('action-bar-overflow')).toBeNull();
      expect(screen.queryByTestId('action-settings')).toBeNull();
    });

    it('offers Automatic editable and Common files allowed read-only on a held epic', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'held',
        auto_enabled: true,
        overlap_max_files: 2,
        actions: [
          { action: 'auto', available: true },
          { action: 'chat', available: true },
        ],
      });

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 2,
          scope: 3,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));

      expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();
      expect(screen.getByTestId('epic-settings-auto')).toBeChecked();
      expect(screen.queryByTestId('epic-settings-common-files')).toBeNull();
      expect(screen.getByTestId('epic-settings-common-files-value')).toHaveTextContent('2');
      expect(screen.getByTestId('epic-settings-common-files-reason')).toHaveTextContent(
        'Cannot be changed while the epic is held.',
      );
    });

    it('offers both Automatic and Common files allowed read-only on a landing epic', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'landing',
        auto_enabled: false,
        overlap_max_files: 1,
        actions: [{ action: 'chat', available: true }],
      });

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: false,
          overlapMaxFiles: 1,
          scope: 2,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));

      expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();
      expect(screen.queryByTestId('epic-settings-auto')).toBeNull();
      expect(screen.getByTestId('epic-settings-auto-value')).toHaveTextContent('off');
      expect(screen.getByTestId('epic-settings-auto-reason')).toHaveTextContent(
        'Cannot be changed while the epic is landing.',
      );
      expect(screen.queryByTestId('epic-settings-common-files')).toBeNull();
      expect(screen.getByTestId('epic-settings-common-files-value')).toHaveTextContent('1');
      expect(screen.getByTestId('epic-settings-common-files-reason')).toHaveTextContent(
        'Cannot be changed while the epic is landing.',
      );
    });

    it('keeps both settings read-only when the server lists acts the state table does not (D8)', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'landing',
        auto_enabled: true,
        overlap_max_files: 2,
        actions: [
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      });

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 2,
          scope: 3,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));
      expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();

      // The state table for landing lists neither act: the fields the server offers stay
      // read-only, whatever the server's action list carries.
      expect(screen.queryByTestId('epic-settings-auto')).toBeNull();
      expect(screen.getByTestId('epic-settings-auto-value')).toHaveTextContent('on');
      expect(screen.queryByTestId('epic-settings-common-files')).toBeNull();
      expect(screen.getByTestId('epic-settings-common-files-value')).toHaveTextContent('2');
    });

    it('shows the refusal notice in the settings dialog when the runtime rejects the change (D8)', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: true,
        overlap_max_files: 0,
        actions: [
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      });
      vi.spyOn(apiClient, 'applyEpicAction').mockRejectedValue(new Error('the epic is landing'));

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 0,
          scope: 3,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));
      await screen.findByTestId('epic-settings-dialog');

      await fireEvent.click(screen.getByTestId('epic-settings-auto'));
      await fireEvent.click(screen.getByTestId('epic-settings-save'));

      expect(await screen.findByTestId('epic-settings-notice')).toHaveTextContent(
        'The action did not go through: Update the client and try again; if the refusal stays, look at the details.',
      );
    });

    it('sends changes through handleAction via callback props and makes no plan-settings read', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: true,
        overlap_max_files: 0,
        actions: [
          { action: 'next', available: true },
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      });
      const applyEpic = vi.spyOn(apiClient, 'applyEpicAction').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: false,
        overlap_max_files: 3,
        actions: [],
      });
      const planSettings = vi.spyOn(apiClient, 'getPlanSettings');

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 0,
          scope: 3,
          running: 1,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));

      expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();
      expect(screen.queryByTestId('settings-modal')).toBeNull();
      expect(planSettings).not.toHaveBeenCalled();

      await fireEvent.click(screen.getByTestId('epic-settings-auto'));
      await fireEvent.input(screen.getByTestId('epic-settings-common-files'), {
        target: { value: '3' },
      });
      await fireEvent.click(screen.getByTestId('epic-settings-save'));

      await waitFor(() => {
        expect(applyEpic).toHaveBeenCalledWith('relay-hardening', 'auto', { enabled: false });
        expect(applyEpic).toHaveBeenCalledWith('relay-hardening', 'common_files', { count: 3 });
      });
      expect(planSettings).not.toHaveBeenCalled();
    });

    it('does not offer or open Epic settings in a hideBar host without an epic resource', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        actions: [{ action: 'next', available: true }],
      });

      const rendered = render(WorkControlPanel, {
        props: { subjectId: 'relay-hardening', subjectKind: 'epic', hideBar: true },
      });
      await waitFor(() => expect(apiClient.getEpicActions).toHaveBeenCalled());

      await rendered.component.runAct('settings');
      expect(screen.queryByTestId('epic-settings-dialog')).toBeNull();
      expect(screen.queryByTestId('settings-modal')).toBeNull();
      expect(apiClient.getPlanSettings).not.toHaveBeenCalled();
    });

    it('returns the focus to the act on close', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: true,
        overlap_max_files: 0,
        actions: [
          { action: 'next', available: true },
          { action: 'auto', available: true },
        ],
      });

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 0,
          scope: 3,
        },
      });

      const trigger = await screen.findByTestId('action-bar-overflow');
      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));

      const dialog = await screen.findByTestId('epic-settings-dialog');
      expect(dialog.contains(document.activeElement)).toBe(true);

      await fireEvent.keyDown(window, { key: 'Escape' });

      await waitFor(() => expect(screen.queryByTestId('epic-settings-dialog')).toBeNull());
      expect(document.activeElement).toBe(trigger);
    });

    it('renders unknown scope when scopeKnown is false', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: true,
        overlap_max_files: 0,
        actions: [
          { action: 'next', available: true },
          { action: 'auto', available: true },
        ],
      });

      render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 0,
          scope: 0,
          scopeKnown: false,
          running: null,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));

      const dialog = await screen.findByTestId('epic-settings-dialog');
      expect(within(dialog).getByTestId('epic-settings-scope-value')).toHaveTextContent(
        '? of ? at once',
      );
    });

    it('keeps local auto and common-files values over a lagging read and releases them once the server changes', async () => {
      vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
        subject_id: 'relay-hardening',
        subject_kind: 'epic',
        state: 'running',
        auto_enabled: true,
        overlap_max_files: 0,
        actions: [
          { action: 'auto', available: true },
          { action: 'common_files', available: true },
        ],
      });
      vi.spyOn(apiClient, 'applyEpicAction').mockImplementation(async (_id, action) =>
        action === 'auto'
          ? {
              subject_id: 'relay-hardening',
              subject_kind: 'epic',
              state: 'running',
              auto_enabled: false,
              overlap_max_files: 0,
              actions: [
                { action: 'auto', available: true },
                { action: 'common_files', available: true },
              ],
            }
          : {
              subject_id: 'relay-hardening',
              subject_kind: 'epic',
              state: 'running',
              auto_enabled: false,
              overlap_max_files: 2,
              actions: [
                { action: 'auto', available: true },
                { action: 'common_files', available: true },
              ],
            },
      );

      const rendered = render(WorkControlPanel, {
        props: {
          subjectId: 'relay-hardening',
          subjectKind: 'epic',
          autoStart: true,
          overlapMaxFiles: 0,
          scope: 3,
        },
      });

      const menu = await openOverflow();
      await fireEvent.click(within(menu).getByTestId('action-settings'));
      expect(await screen.findByTestId('epic-settings-dialog')).toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('epic-settings-auto'));
      await fireEvent.input(screen.getByTestId('epic-settings-common-files'), {
        target: { value: '2' },
      });
      await fireEvent.click(screen.getByTestId('epic-settings-save'));
      expect(await screen.findByText('Saved')).toBeInTheDocument();

      // Immediate reload (mocked above) still returns pre-act values; local override holds them.
      expect(screen.getByTestId('epic-settings-auto')).not.toBeChecked();
      expect(screen.getByTestId('epic-settings-common-files')).toHaveValue(2);

      // Server catches up with the committed values, releasing the local overrides.
      await rendered.rerender({
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        autoStart: false,
        overlapMaxFiles: 2,
        scope: 3,
      });
      // Subsequent external server update flows straight to the dialog and overflow labels.
      await rendered.rerender({
        subjectId: 'relay-hardening',
        subjectKind: 'epic',
        autoStart: true,
        overlapMaxFiles: 4,
        scope: 3,
      });

      expect(screen.getByTestId('epic-settings-auto')).toBeChecked();
      expect(screen.getByTestId('epic-settings-common-files')).toHaveValue(4);
    });
  });

  it('takes the shared list row separation for the archive checks (D7)', async () => {
    vi.spyOn(apiClient, 'getEpicActions').mockResolvedValue({
      subject_id: 'relay-hardening',
      subject_kind: 'epic',
      state: 'running',
      actions: [{ action: 'archive', available: true }],
    });
    vi.spyOn(apiClient, 'getEpicArchiveCheck').mockResolvedValue(archiveCheck);
    render(WorkControlPanel, {
      props: { subjectId: 'relay-hardening', subjectKind: 'epic' },
    });

    await openOverflow();
    await fireEvent.click(screen.getByTestId('action-archive'));
    await screen.findByRole('dialog', { name: 'Archive relay-hardening?' });

    const line = screen.getByTestId('archive-line-control.archive.open_findings');
    expect(line).toHaveClass('list-row');
    expect(line.parentElement).toHaveClass('list-rows');

    const sheet = stylesheetOf(path.resolve(__dirname, 'WorkControlPanel.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) =>
        rule.selector
          .split(',')
          .map((part) => part.trim())
          .includes('.control-body__check'),
      )
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
