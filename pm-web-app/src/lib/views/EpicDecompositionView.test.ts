import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import EpicDecompositionView from './EpicDecompositionView.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { apiClient, type EpicDecomposition, type EpicResource } from '../api/client';
import { ClientError } from '../api/errors';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { allowDictation, microphoneOf } from '../test/voice';
import { actSettled } from '../test/settled';

function cut(overrides: Partial<EpicDecomposition> = {}): EpicDecomposition {
  return {
    epic_id: 'relay-hardening',
    status: 'check',
    revision: 3,
    workstreams: [
      {
        id: 'WS-1',
        name: 'Reconnect',
        order: 1,
        staged_plans: [
          {
            plan_id: 'relay-cursor-order',
            title: 'relay-cursor-order',
            expected_surface: ['pm-relay/src/cursor', 'pm-api/src/cursor'],
            dependencies: [],
            status: 'staged',
          },
        ],
      },
      {
        id: 'WS-2',
        name: 'Authentication',
        order: 2,
        staged_plans: [
          {
            plan_id: 'relay-auth-v2',
            title: 'relay-auth-v2',
            objective: 'a token exchange',
            expected_surface: ['pm-api/src/cursor'],
            dependencies: [],
            status: 'staged',
          },
        ],
      },
    ],
    findings: [
      {
        severity: 'error',
        rule: 'surface_overlap',
        affected_plans: ['relay-cursor-order', 'relay-auth-v2'],
        message: 'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
      },
    ],
    ...overrides,
  };
}

/** @param epicId an epic @returns the payload that says its cut changed, with its envelope */
function cutChangedOf(epicId: string) {
  return {
    state: 'epic.review',
    scope: { kind: 'epic', id: epicId, project_id: 'plan-marshall' },
  };
}

/**
 * @param projectId the project the epic belongs to, per its resource
 * @returns an epic resource with the members this view reads
 */
function epicResource(projectId: string): EpicResource {
  return {
    epic_id: 'relay-hardening',
    project_id: projectId,
    display_name: projectId,
  } as EpicResource;
}

describe('EpicDecompositionView', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'test',
        machineName: 'test-mac',
        currentRoute: 'decomposition',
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
        selectedPlanId: null,
        selectedEpicId: 'relay-hardening',
        selectedProjectId: 'pm-mcp-clients',
        selectedTaskId: null,
      }),
    );
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    // The view resolves its project from the epic; every case answers with the epic's own project.
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('pm-mcp-clients'));
  });

  it('draws the error pattern with its act when the cut cannot be read', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockRejectedValue(new ClientError('network_offline'));

    render(EpicDecompositionView);

    const error = await screen.findByTestId('decomposition-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('says that there is no such epic and leads to Running work instead of offering a retry', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(
      Object.assign(new Error('scope_not_found'), { status: 404 }),
    );

    render(EpicDecompositionView);

    const error = await screen.findByTestId('decomposition-error');
    expect(within(error).getByRole('heading')).toHaveTextContent('There is no such epic');
    expect(within(error).queryByRole('button', { name: 'Try again' })).toBeNull();
    await fireEvent.click(within(error).getByRole('button', { name: 'Running work' }));
    expect(get(runtimeStore).currentRoute).toBe('overview');
  });

  it('takes the decomposition’s project from the epic, never from the selection', async () => {
    // A remembered place or the lens may select another project; the epic's own resource wins.
    runtimeStore.update((s) => ({ ...s, selectedProjectId: 'the-remembered-project' }));
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('plan-marshall'));
    const passing = cut({ status: 'review', findings: [] });
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
    const check = vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
    const commit = vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
      status: 'committed',
      ledger_revision: 4,
      launchable_plan_count: 2,
    });

    render(EpicDecompositionView);
    const agree = await screen.findByTestId('agree-commit');
    await fireEvent.click(agree);

    await vi.waitFor(() => expect(commit).toHaveBeenCalledWith('plan-marshall', 'relay-hardening'));
    expect(check).toHaveBeenCalledWith('plan-marshall', 'relay-hardening');
    expect(get).toHaveBeenCalledWith('plan-marshall', 'relay-hardening');
    expect(get).not.toHaveBeenCalledWith('the-remembered-project', 'relay-hardening');
  });

  describe('what follows the agreed decomposition (WC-020)', () => {
    /** Agrees a draft whose checks pass, with the epic as its resource reads. */
    async function agreeWith(epic: Partial<EpicResource> | Error): Promise<HTMLElement> {
      const resource = { ...epicResource('pm-mcp-clients'), scope: 2, ...epic } as EpicResource;
      const read = vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(resource);
      const passing = cut({ status: 'review', findings: [] });
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
      vi.spyOn(apiClient, 'commitDecomposition').mockImplementation(async () => {
        // The mode is read after the commit: the read before it says nothing of what follows.
        if (epic instanceof Error) read.mockRejectedValue(epic);
        return { status: 'committed', ledger_revision: 4, launchable_plan_count: 2 };
      });
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('agree-commit'));
      return screen.findByTestId('decomposition-committed');
    }

    it('says of an automatic epic that it starts its plans by itself, with the count it reports, and names no plan', async () => {
      const committed = await agreeWith({ auto_start: true, running: 1 });

      expect(await within(committed).findByTestId('decomposition-then')).toHaveTextContent(
        'the epic starts its plans by itself (1 of 2 at once)',
      );
      expect(screen.getByTestId('decomposition-then')).not.toHaveTextContent('relay-cursor-order');
      expect(committed).not.toHaveTextContent('it starts none by itself');
    });

    it('gives an automatic epic no running count the epic did not report', async () => {
      const committed = await agreeWith({ auto_start: true, running: null });

      expect(await within(committed).findByTestId('decomposition-then')).toHaveTextContent(
        'the epic starts its plans by itself, up to 2 at once',
      );
      expect(committed).not.toHaveTextContent('it starts none by itself');
    });

    it('names for a manual epic the plans that can start, and that it starts none by itself', async () => {
      const committed = await agreeWith({ auto_start: false, running: 0 });

      expect(await within(committed).findByTestId('decomposition-then')).toHaveTextContent(
        'can start now: relay-cursor-order, relay-auth-v2; it starts none by itself',
      );
    });

    it('says only that the cut is committed where the mode of the epic could not be read', async () => {
      const committed = await agreeWith(new ClientError('network_offline'));

      await vi.waitFor(() => expect(apiClient.getEpicResource).toHaveBeenCalledTimes(2));
      await tick();
      expect(within(committed).queryByTestId('decomposition-then')).toBeNull();
      expect(committed).not.toHaveTextContent('it starts none by itself');
    });
  });

  it('takes the project from the epic when the selection names none', async () => {
    runtimeStore.update((s) => ({ ...s, selectedProjectId: null }));
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('plan-marshall'));
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    expect(get).toHaveBeenCalledWith('plan-marshall', 'relay-hardening');
    expect(get).not.toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening');
  });

  it('shows the error pattern and sends no decomposition request when the epic cannot be read', async () => {
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(new ClientError('network_offline'));
    const get = vi.spyOn(apiClient, 'getDecomposition');

    render(EpicDecompositionView);

    const error = await screen.findByTestId('decomposition-error');
    expect(error).toHaveTextContent('The machine is not reachable');
    expect(get).not.toHaveBeenCalled();
  });

  it('shows an empty state with a link to the project’s epics when no epic is addressed', async () => {
    runtimeStore.update((s) => ({
      ...s,
      selectedEpicId: null,
      selectedProjectId: 'pm-mcp-clients',
    }));
    const get = (await import('svelte/store')).get;

    render(EpicDecompositionView);

    const empty = await screen.findByTestId('decomposition-empty');
    expect(empty).toHaveTextContent('No epic selected');
    expect(empty).toHaveTextContent('Open an epic and its decomposition from the project’s epics.');
    await fireEvent.click(within(empty).getByRole('button', { name: 'Open the epics' }));
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(get(runtimeStore).lensGroup).toBe('epic');
    expect(get(runtimeStore).lensProject).toBe('pm-mcp-clients');
  });

  it('pins the German texts of the empty decomposition state', () => {
    const de = loadMessages('de');
    expect(de['decomposition.empty.title']).toBe('Kein Epic ausgewählt');
    expect(de['decomposition.empty.message']).toBe(
      'Öffne ein Epic und seine Zerlegung über die Epics des Projekts.',
    );
    expect(de['decomposition.empty.action']).toBe('Die Epics öffnen');
  });

  it('keeps the project of the epic it started for when the route switches mid-read', async () => {
    // A's resource read stays pending while the route switches to B.
    let releaseA: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? new Promise<EpicResource>((resolve) => (releaseA = resolve))
        : Promise.resolve(epicResource('plan-marshall')),
    );
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    // A's resource read starts and stays pending before the route switches.
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('relay-hardening'),
    );
    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('plan-marshall', 'platform-setup'));

    // A answers late: its project must not be stored for B, and must send no request.
    releaseA?.(epicResource('pm-mcp-clients'));
    await tick();
    await tick();
    expect(get).toHaveBeenCalledTimes(1);
    expect(get).not.toHaveBeenCalledWith('pm-mcp-clients', 'platform-setup');
  });

  it('reuses the epic’s project on an event-driven reload', async () => {
    let deliver: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      deliver = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('plan-marshall'));
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    await vi.waitFor(() => expect(get).toHaveBeenCalledTimes(2));
    expect(get).toHaveBeenLastCalledWith('plan-marshall', 'relay-hardening');
    // The epic's resource is read once per epic: the event-driven reload reuses its project.
    expect(apiClient.getEpicResource).toHaveBeenCalledTimes(1);
  });

  it('shows the newer cut when the read that started first brings it and answers last', async () => {
    let deliver: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      deliver = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('plan-marshall'));
    const answers: ((value: EpicDecomposition) => void)[] = [];
    const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');
    read.mockImplementation(() => new Promise((resolve) => answers.push(resolve)));
    deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    await vi.waitFor(() => expect(answers).toHaveLength(2));

    answers[1](cut({ revision: 4, findings: [] }));
    await vi.waitFor(() =>
      expect(screen.getByTestId('decomposition-checks')).not.toHaveTextContent('1 check fails'),
    );
    answers[0](cut({ revision: 5 }));

    await vi.waitFor(() =>
      expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
    );
  });

  it('keeps its cut when the cut of another epic changed', async () => {
    let deliver: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      deliver = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue({
      title: 'Relay hardening',
    } as Awaited<ReturnType<typeof apiClient.getEpicProcess>>);
    const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');
    read.mockClear();

    // The change of this epic follows: once its read ran, a read for the other one would have too.
    deliver?.('epic.decomposition_changed', cutChangedOf('platform-setup'));
    deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));

    await vi.waitFor(() => expect(read).toHaveBeenCalled());
    await tick();
    expect(read).toHaveBeenCalledTimes(1);
  });

  it('leaves the loading state when a reload overtakes the first read', async () => {
    let deliver: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      deliver = callback;
      return () => {};
    });
    let releaseFirst: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource')
      .mockImplementationOnce(
        () => new Promise<EpicResource>((resolve) => (releaseFirst = resolve)),
      )
      .mockResolvedValue(epicResource('pm-mcp-clients'));
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await vi.waitFor(() => expect(apiClient.getEpicResource).toHaveBeenCalledTimes(1));

    // The event's reload answers before the first read: the cut must leave the skeleton.
    deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    expect(await screen.findByTestId('plan-relay-cursor-order')).toBeInTheDocument();

    // The overtaken first read answers late: it must not restore the skeleton.
    releaseFirst?.(epicResource('pm-mcp-clients'));
    await tick();
    await tick();
    expect(screen.getByTestId('plan-relay-cursor-order')).toBeInTheDocument();
  });

  it('draws skeletons while the cut is being read', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockReturnValue(new Promise(() => {}));

    render(EpicDecompositionView);

    const loading = await screen.findByTestId('skeleton');
    expect(loading).toHaveAttribute('data-shape', 'card');
  });

  it('renders the workstreams, the plans, and the failing check on its plan', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);

    expect(await screen.findByTestId('decomposition-title')).toHaveTextContent(
      'relay-hardening · decomposition',
    );
    expect(screen.getByTestId('workstream-WS-1')).toHaveTextContent('Reconnect');
    expect(screen.getByTestId('plan-relay-auth-v2')).toHaveTextContent('relay-auth-v2');
    expect(screen.getByTestId('plan-surface-relay-auth-v2')).toHaveTextContent('pm-api/src/cursor');
    expect(screen.getByTestId('plan-status-relay-auth-v2')).toHaveTextContent(
      'check failed: surface overlaps relay-cursor-order',
    );
    expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
  });

  it('shows the read-back when an instruction is submitted and accepts it', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    const rewritten = cut({
      status: 'read_back',
      findings: [],
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              expected_surface: ['pm-relay/src/cursor', 'pm-api/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
          ],
        },
        {
          id: 'WS-2',
          name: 'Authentication',
          order: 2,
          staged_plans: [
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              objective: 'the exchange belongs into pm-relay',
              expected_surface: ['pm-relay/src/relay-auth-v2'],
              dependencies: [],
              status: 'changed',
            },
          ],
        },
      ],
    });
    const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(rewritten);
    const check = vi
      .spyOn(apiClient, 'checkDecomposition')
      .mockResolvedValue({ ...rewritten, status: 'review', findings: [] });

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const modal = screen.getByTestId('instruct-modal');
    expect(modal).toBeInTheDocument();

    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, {
      target: { value: 'the exchange belongs into pm-relay' },
    });
    await fireEvent.keyDown(input, { key: 'Enter' });

    expect(await screen.findByTestId('read-back')).toBeInTheDocument();
    const rows = screen.getAllByTestId('read-back-row');
    expect(rows.length).toBeGreaterThan(0);
    expect(screen.getByTestId('read-back')).toHaveTextContent('Surface');
    expect(screen.getByTestId('read-back')).toHaveTextContent('pm-relay/src/relay-auth-v2');
    expect(instruct).toHaveBeenCalledWith(
      'pm-mcp-clients',
      'relay-hardening',
      expect.objectContaining({ plan_id: 'relay-auth-v2', action: 'edit' }),
    );

    await fireEvent.click(screen.getByTestId('read-back-accept'));
    expect(screen.getByTestId('plan-surface-relay-auth-v2')).toHaveTextContent(
      'pm-relay/src/relay-auth-v2',
    );
    // The accepted edit re-runs the checks, so a resolved finding opens the commit gate.
    expect(check).toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening');
    expect(await screen.findByTestId('agree-commit')).not.toBeDisabled();
  });

  it.each([
    { name: 'Edit of another plan', opener: 'plan-edit-relay-cursor-order' },
    { name: 'Add a plan', opener: 'add-plan' },
  ])(
    'keeps the read-back on the plan its instruction changed when $name is pressed (WC-016)',
    async ({ opener }) => {
      const base = cut();
      const rewritten = cut({
        status: 'read_back',
        findings: [],
        workstreams: base.workstreams.map((workstream) => ({
          ...workstream,
          staged_plans: workstream.staged_plans.map((plan) =>
            plan.plan_id === 'relay-auth-v2'
              ? { ...plan, objective: 'the exchange belongs into pm-relay', status: 'changed' }
              : plan,
          ),
        })),
      });
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(base);
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(rewritten);
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
      const input = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
      await fireEvent.keyDown(input, { key: 'Enter' });
      const readBack = await screen.findByTestId('read-back');
      expect(within(readBack).getByRole('heading')).toHaveTextContent(
        'relay-auth-v2: old against new',
      );

      await fireEvent.click(screen.getByTestId(opener));
      await fireEvent.click(
        within(await screen.findByTestId('instruct-modal')).getByTestId('instruct-cancel'),
      );

      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      expect(within(readBack).getByRole('heading')).toHaveTextContent(
        'relay-auth-v2: old against new',
      );
      expect(readBack).toHaveTextContent('the exchange belongs into pm-relay');
      expect(within(readBack).getAllByTestId('read-back-row').length).toBeGreaterThan(0);
    },
  );

  it('gives the held Send no reason that asks for words while the written instruction is under way', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    const instruct = vi
      .spyOn(apiClient, 'instructDecomposition')
      .mockReturnValue(new Promise<EpicDecomposition>(() => {}));
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    expect(modal).toHaveTextContent('Type what should change');

    await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
    await fireEvent.keyDown(input, { key: 'Enter' });

    await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
    await vi.waitFor(() => expect(within(modal).getByTestId('instruct-submit')).toBeDisabled());
    expect(modal).not.toHaveTextContent('Type what should change');
  });

  it('closes the read-back as Close, while the instruct dialog keeps its Discard', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    const rewritten = cut({
      status: 'read_back',
      findings: [],
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              objective: 'the exchange belongs into pm-relay',
              expected_surface: ['pm-relay/src/relay-auth-v2'],
              dependencies: [],
              status: 'changed',
            },
          ],
        },
      ],
    });
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(rewritten);

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    // The dialog's own Cancel keeps its meaning: it discards the instruction, not the read-back.
    const modal = screen.getByTestId('instruct-modal');
    expect(within(modal).getByTestId('instruct-cancel')).toHaveTextContent('Discard');

    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
    await fireEvent.keyDown(input, { key: 'Enter' });

    expect(await screen.findByTestId('read-back')).toBeInTheDocument();
    const closing = screen.getByTestId('read-back-discard');
    expect(closing).toHaveTextContent('Close');
    const describedBy = closing.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy ?? '')).toHaveTextContent(
      'The change stays on the server; closing only hides this read-back.',
    );

    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() => {
      expect(screen.getByTestId('read-back-discard')).toHaveTextContent('Schließen');
      expect(document.getElementById(describedBy ?? '')).toHaveTextContent(
        'Die Änderung bleibt auf dem Server; Schließen blendet nur diese Rückmeldung aus.',
      );
    });
  });

  it('names the instruct dialog’s discard in German', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    messagesStore.set(loadMessages('de'));

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    expect(screen.getByTestId('instruct-cancel')).toHaveTextContent('Verwirf die Änderung');
  });

  it('reads a removal back from the old cut, never from the first plan', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    const removed = cut({
      status: 'read_back',
      findings: [],
      workstreams: [cut().workstreams[0]!],
    });
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(removed);

    render(EpicDecompositionView);
    await screen.findByTestId('draft-again');
    await fireEvent.click(screen.getByTestId('draft-again'));

    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'drop the token work' } });
    await fireEvent.keyDown(input, { key: 'Enter' });

    const readBack = await screen.findByTestId('read-back');
    expect(readBack).toHaveTextContent('relay-auth-v2: old against new');
    expect(readBack).not.toHaveTextContent('relay-cursor-order');

    const rows = within(readBack).getAllByTestId('read-back-row');
    const objective = rows.find((row) => row.textContent?.includes('Objective'));
    expect(objective).toHaveTextContent('a token exchange');
    // A removal has no new side: the row carries no "+" value, so no "None" is invented.
    expect(objective?.querySelector('.read-back__after')).toBeNull();
  });

  it('shows no plan rows when the instruction’s answer equals the cut', async () => {
    const same = cut({ findings: [] });
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(same);
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(same);

    render(EpicDecompositionView);
    await screen.findByTestId('draft-again');
    await fireEvent.click(screen.getByTestId('draft-again'));

    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'say it once more' } });
    await fireEvent.keyDown(input, { key: 'Enter' });

    const readBack = await screen.findByTestId('read-back');
    expect(within(readBack).queryAllByTestId('read-back-row')).toHaveLength(0);
    // No plan is named either: the title asks about the cut, not about a plan that did not move.
    expect(within(readBack).getByRole('heading')).toHaveTextContent('—: old against new');
  });

  it('reads a change of a workstream alone back as the draft, old against new', async () => {
    const before = cut({ findings: [] });
    const after = cut({ findings: [] });
    after.workstreams[0]!.name = 'Reconnect and resume';
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(before);
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(after);
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('draft-again'));
    const input = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'name the first workstream better' } });

    await fireEvent.keyDown(input, { key: 'Enter' });

    const readBack = await screen.findByTestId('read-back');
    expect(within(readBack).getByRole('heading')).toHaveTextContent('The draft: old against new');
    const row = within(readBack).getByTestId('read-back-row');
    expect(row.querySelector('.read-back__before')).toHaveTextContent('Reconnect:');
    expect(row.querySelector('.read-back__after')).toHaveTextContent('Reconnect and resume:');
  });

  describe('words that wait for a dialogue (PLAN-UI3-40)', () => {
    /** Has an instruction on the token plan refused while another dialogue is open: its words wait. */
    async function leaveWordsWaiting(passing: EpicDecomposition): Promise<void> {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      let refuse: (error: Error) => void = () => {};
      vi.spyOn(apiClient, 'instructDecomposition').mockReturnValue(
        new Promise((_resolve, reject) => {
          refuse = reject;
        }),
      );
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: 'the exchange belongs into pm-relay' } });
      await fireEvent.keyDown(field, { key: 'Enter' });
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await fireEvent.click(screen.getByTestId('add-plan'));
      refuse(new ClientError('timeout'));
      await screen.findByTestId('decomposition-words-waiting');
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
    }

    it('asks before Agree commits over them, and asks nothing more once it did', async () => {
      const passing = cut({ status: 'review', findings: [] });
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
      const commit = vi
        .spyOn(apiClient, 'commitDecomposition')
        .mockResolvedValue({ status: 'committed', ledger_revision: 4, launchable_plan_count: 2 });
      await leaveWordsWaiting(passing);

      await fireEvent.click(screen.getByTestId('agree-commit'));
      expect(await screen.findByTestId('unsaved-changes-dialog')).toHaveTextContent(
        'Continue without what you typed?',
      );
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(commit).not.toHaveBeenCalled();
      expect(screen.getByTestId('decomposition-words-waiting')).toBeInTheDocument();

      await fireEvent.click(screen.getByTestId('agree-commit'));
      await screen.findByTestId('unsaved-changes-dialog');
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await screen.findByTestId('decomposition-committed');
      expect(commit).toHaveBeenCalledOnce();
      expect(screen.queryByTestId('decomposition-words-waiting')).toBeNull();
    });

    it('shows them with the name of their plan once a later draft no longer has it', async () => {
      const passing = cut({ status: 'review', findings: [] });
      passing.workstreams[1]!.staged_plans[0]!.title = 'The token exchange';
      let announce: (event: string, data?: unknown) => void = () => {};
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((listener) => {
        announce = listener as typeof announce;
        return () => {};
      });
      await leaveWordsWaiting(passing);
      vi.mocked(apiClient.getDecomposition).mockResolvedValue({
        ...passing,
        revision: passing.revision + 1,
        workstreams: [passing.workstreams[0]!],
      });

      announce('epic.decomposition_changed', { scope: { id: 'relay-hardening' } });

      const gone = await screen.findByTestId('words-gone');
      expect(gone).toHaveTextContent('The token exchange');
      expect(gone).toHaveTextContent('the exchange belongs into pm-relay');
      expect(screen.queryByTestId('decomposition-words-waiting')).toBeNull();
      await fireEvent.click(within(gone).getByRole('button', { name: 'Drop the words' }));
      await vi.waitFor(() => expect(screen.queryByTestId('words-gone')).toBeNull());
    });
  });

  it('Instruct again opens the dialog with the words sent last and sends nothing by itself', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    const instruct = vi
      .spyOn(apiClient, 'instructDecomposition')
      .mockResolvedValue(cut({ status: 'read_back', findings: [] }));
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'the exchange belongs into pm-relay' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await screen.findByTestId('read-back');

    await fireEvent.click(screen.getByTestId('read-back-instruct'));

    const modal = await screen.findByTestId('instruct-modal');
    expect(within(modal).getByRole('textbox')).toHaveValue('the exchange belongs into pm-relay');
    expect(instruct).toHaveBeenCalledTimes(1);
  });

  it('keeps the read-back open and Accept held while its check runs, and offers Accept again after a failure', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
      cut({ status: 'read_back', findings: [] }),
    );
    let fail: (error: Error) => void = () => {};
    const firstCheck = new Promise<EpicDecomposition>((_resolve, reject) => {
      fail = reject;
    });
    const check = vi
      .spyOn(apiClient, 'checkDecomposition')
      .mockReturnValueOnce(firstCheck)
      .mockResolvedValueOnce(cut({ status: 'review', findings: [] }));
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'the exchange belongs into pm-relay' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await screen.findByTestId('read-back');

    await fireEvent.click(screen.getByTestId('read-back-accept'));
    await vi.waitFor(() => expect(check).toHaveBeenCalledTimes(1));
    expect(screen.getByTestId('read-back-accept')).toBeDisabled();

    fail(new ClientError('timeout'));
    expect(await screen.findByTestId('decomposition-action-error')).toHaveTextContent(
      'if it keeps taking this long',
    );
    expect(screen.getByTestId('read-back')).toBeInTheDocument();
    expect(screen.getByTestId('read-back-accept')).not.toBeDisabled();

    await fireEvent.click(screen.getByTestId('read-back-accept'));
    await vi.waitFor(() => expect(check).toHaveBeenCalledTimes(2));
    await vi.waitFor(() => expect(screen.queryByTestId('read-back')).toBeNull());
    expect(screen.getByTestId('agree-commit')).not.toBeDisabled();
  });

  it('keeps the second refused instruction words waiting beside the first and says that they wait', async () => {
    const leavingAsks = (): boolean => {
      const leaving = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(leaving);
      return leaving.defaultPrevented;
    };
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    let refuseFirst: (error: Error) => void = () => {};
    let refuseSecond: (error: Error) => void = () => {};
    const instruct = vi
      .spyOn(apiClient, 'instructDecomposition')
      .mockImplementationOnce(
        () =>
          new Promise<EpicDecomposition>((_resolve, reject) => {
            refuseFirst = reject;
          }),
      )
      .mockImplementationOnce(
        () =>
          new Promise<EpicDecomposition>((_resolve, reject) => {
            refuseSecond = reject;
          }),
      );
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    let field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'first refused words' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
    await fireEvent.keyDown(window, { key: 'Escape' });
    await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
    await fireEvent.click(screen.getByTestId('add-plan'));
    await screen.findByTestId('instruct-modal');

    refuseFirst(new ClientError('timeout'));
    expect(await screen.findByTestId('decomposition-action-error')).toBeInTheDocument();
    expect(await screen.findByTestId('decomposition-words-waiting')).toHaveTextContent(
      'wait and stand again',
    );
    expect(leavingAsks()).toBe(true);
    await fireEvent.click(screen.getByTestId('instruct-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());

    await fireEvent.click(screen.getByTestId('plan-edit-relay-cursor-order'));
    field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'second refused words' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(2));
    await fireEvent.keyDown(window, { key: 'Escape' });
    await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
    await fireEvent.click(screen.getByTestId('add-plan'));
    await screen.findByTestId('instruct-modal');

    refuseSecond(new ClientError('timeout'));
    await vi.waitFor(() =>
      expect(screen.getByTestId('decomposition-action-error')).toBeInTheDocument(),
    );
    expect(screen.queryByTestId('instruct-error')).toBeNull();
    await fireEvent.click(screen.getByTestId('instruct-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue(
      'first refused words',
    );
    await fireEvent.click(screen.getByTestId('instruct-cancel'));
    await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
    await fireEvent.click(screen.getByTestId('plan-edit-relay-cursor-order'));
    expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue(
      'second refused words',
    );
  });

  it('keeps a dictation heard while an instruction is sent when that instruction is taken', async () => {
    const { stopIn } = allowDictation();
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    let resolveInstruct: (value: EpicDecomposition) => void = () => {};
    const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
      () =>
        new Promise<EpicDecomposition>((resolve) => {
          resolveInstruct = resolve;
        }),
    );
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
    await fireEvent.input(field, { target: { value: 'the exchange belongs into pm-relay' } });
    const { answer } = await stopIn(field);
    await fireEvent.keyDown(field, { key: 'Enter' });
    await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));

    answer();
    await actSettled(vi.mocked(apiClient.transcribe).mock.results.at(-1)?.value);
    resolveInstruct(cut({ status: 'read_back', findings: [] }));
    await screen.findByTestId('read-back');

    await fireEvent.click(screen.getByTestId('read-back-instruct'));
    const reopened = within(await screen.findByTestId('instruct-modal')).getByRole('textbox');
    expect(reopened).toHaveValue('the exchange belongs into pm-relay Add a retry.');
    expect(instruct).toHaveBeenCalledTimes(1);
  });

  it('drops an instruct answer that lands after the epic switched', async () => {
    let releaseInstruct: ((value: EpicDecomposition) => void) | undefined;
    let releaseB: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? Promise.resolve(epicResource('pm-mcp-clients'))
        : new Promise<EpicResource>((resolve) => (releaseB = resolve)),
    );
    const get = vi
      .spyOn(apiClient, 'getDecomposition')
      .mockImplementation((_projectId: string, targetId: string) =>
        Promise.resolve(cut({ epic_id: targetId })),
      );
    vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
      () =>
        new Promise<EpicDecomposition>((resolve) => {
          releaseInstruct = resolve;
        }),
    );

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'change it' } });
    await fireEvent.keyDown(input, { key: 'Enter' });
    await vi.waitFor(() => expect(apiClient.instructDecomposition).toHaveBeenCalled());

    // The route switches while the old epic's instruction is in flight.
    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('platform-setup'),
    );
    releaseB?.(epicResource('plan-marshall'));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('plan-marshall', 'platform-setup'));

    // The old epic's answer lands late: it must not become the new epic's read-back.
    releaseInstruct?.(cut({ epic_id: 'relay-hardening', status: 'read_back', findings: [] }));
    await tick();
    await tick();
    expect(screen.queryByTestId('read-back')).toBeNull();
  });

  it('drops the first visit’s instruct answer when the view returns to the same epic', async () => {
    let releaseInstruct: ((value: EpicDecomposition) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('pm-mcp-clients'));
    const get = vi
      .spyOn(apiClient, 'getDecomposition')
      .mockImplementation((_projectId: string, targetId: string) =>
        Promise.resolve(cut({ epic_id: targetId })),
      );
    vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
      () =>
        new Promise<EpicDecomposition>((resolve) => {
          releaseInstruct = resolve;
        }),
    );

    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'change it' } });
    await fireEvent.keyDown(input, { key: 'Enter' });
    await vi.waitFor(() => expect(apiClient.instructDecomposition).toHaveBeenCalled());

    // A → B → A: the return to A is a new visit, which resets the cut and the acts.
    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith(expect.anything(), 'platform-setup'));
    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'relay-hardening' }));
    await vi.waitFor(() => expect(get).toHaveBeenLastCalledWith(expect.anything(), 'relay-hardening'));

    // The first visit's answer lands late: the same epic id names another visit, so it installs no
    // read-back into the second one.
    releaseInstruct?.(cut({ epic_id: 'relay-hardening', status: 'read_back', findings: [] }));
    await tick();
    await tick();
    expect(screen.queryByTestId('read-back')).toBeNull();
  });

  it('drops an agree that lands after the epic switched', async () => {
    let releaseCheck: ((value: EpicDecomposition) => void) | undefined;
    let releaseB: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? Promise.resolve(epicResource('pm-mcp-clients'))
        : new Promise<EpicResource>((resolve) => (releaseB = resolve)),
    );
    const passing = cut({ status: 'review', findings: [] });
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
    vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
      () =>
        new Promise<EpicDecomposition>((resolve) => {
          releaseCheck = resolve;
        }),
    );
    const commit = vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
      status: 'committed',
      ledger_revision: 4,
      launchable_plan_count: 2,
    });

    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('agree-commit'));
    await vi.waitFor(() => expect(apiClient.checkDecomposition).toHaveBeenCalled());

    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('platform-setup'),
    );
    releaseB?.(epicResource('plan-marshall'));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('plan-marshall', 'platform-setup'));

    // A's check lands late: it must neither install A's cut nor commit under B's ids.
    releaseCheck?.(passing);
    await tick();
    await tick();
    expect(commit).not.toHaveBeenCalled();
    expect(screen.queryByTestId('decomposition-committed')).toBeNull();
  });

  it('drops a read-back accept that lands after the epic switched', async () => {
    let releaseCheck: ((value: EpicDecomposition) => void) | undefined;
    let releaseB: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? Promise.resolve(epicResource('pm-mcp-clients'))
        : new Promise<EpicResource>((resolve) => (releaseB = resolve)),
    );
    const get = vi
      .spyOn(apiClient, 'getDecomposition')
      .mockImplementation((_projectId: string, targetId: string) =>
        Promise.resolve(cut({ epic_id: targetId })),
      );
    vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(
      cut({ epic_id: 'relay-hardening', status: 'read_back', findings: [] }),
    );
    vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
      () =>
        new Promise<EpicDecomposition>((resolve) => {
          releaseCheck = resolve;
        }),
    );

    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'change it' } });
    await fireEvent.keyDown(input, { key: 'Enter' });
    await fireEvent.click(await screen.findByTestId('read-back-accept'));
    await vi.waitFor(() => expect(apiClient.checkDecomposition).toHaveBeenCalled());

    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('platform-setup'),
    );
    releaseB?.(epicResource('plan-marshall'));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('plan-marshall', 'platform-setup'));

    // A's check of the accepted read-back lands late: B's cut stays on screen.
    releaseCheck?.(cut({ epic_id: 'relay-hardening', findings: [] }));
    await tick();
    await tick();
    expect(screen.getByTestId('decomposition-title')).toHaveTextContent(
      'platform-setup · decomposition',
    );
  });

  it('clears the previous epic’s committed banner and dialog when the route switches before the new resource lands', async () => {
    let releaseB: ((value: EpicResource) => void) | undefined;
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? Promise.resolve(epicResource('pm-mcp-clients'))
        : new Promise<EpicResource>((resolve) => (releaseB = resolve)),
    );
    const passing = cut({ status: 'review', findings: [] });
    const get = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
    vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
    vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
      status: 'committed',
      ledger_revision: 4,
      launchable_plan_count: 2,
    });

    render(EpicDecompositionView);
    const agree = await screen.findByTestId('agree-commit');
    await fireEvent.click(agree);
    await screen.findByTestId('decomposition-committed');

    // A's instruct dialog is open when the route switches to B.
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    expect(screen.getByTestId('instruct-modal')).toBeInTheDocument();

    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('platform-setup'),
    );

    // B's resource read is still pending: A's dialog, banner and cut are gone, and no instruct is
    // offered under B's id with A's project.
    expect(screen.queryByTestId('instruct-modal')).toBeNull();
    expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    expect(screen.queryByTestId('plan-relay-cursor-order')).toBeNull();
    expect(screen.queryByTestId(/^plan-edit-/)).toBeNull();
    expect(await screen.findByTestId('skeleton')).toBeInTheDocument();

    // B's own project resolves the cut, and A's committed banner never comes back.
    releaseB?.(epicResource('plan-marshall'));
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('plan-marshall', 'platform-setup'));
    await screen.findByTestId('plan-relay-cursor-order');
    expect(screen.queryByTestId('decomposition-committed')).toBeNull();
  });

  it('shows neither the previous cut, its banner nor its error after a switch, and keeps the new epic’s acts usable', async () => {
    let releaseB: ((value: EpicResource) => void) | undefined;
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
      onEvent = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'getEpicResource').mockImplementation((id: string) =>
      id === 'relay-hardening'
        ? Promise.resolve(epicResource('pm-mcp-clients'))
        : new Promise<EpicResource>((resolve) => (releaseB = resolve)),
    );
    const passing = cut({ epic_id: 'platform-setup', status: 'review', findings: [] });
    let aFails = false;
    let bCheckFails = false;
    vi.spyOn(apiClient, 'getDecomposition').mockImplementation((_project: string, id: string) => {
      if (id === 'relay-hardening') {
        return aFails ? Promise.reject(new ClientError('timeout')) : Promise.resolve(cut());
      }
      return Promise.resolve(passing);
    });
    // A's first edit answers a read-back, its second one another, and its third stays in flight: the
    // busy flag of that request must not follow the switch.
    let instructs = 0;
    vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(() => {
      instructs += 1;
      if (instructs === 1) return Promise.resolve(cut());
      if (instructs === 2) return Promise.resolve(cut({ revision: 4 }));
      return new Promise<EpicDecomposition>(() => {});
    });
    vi.spyOn(apiClient, 'checkDecomposition').mockImplementation((_project: string, id: string) => {
      if (id === 'relay-hardening') return Promise.reject(new ClientError('timeout'));
      return bCheckFails ? Promise.reject(new ClientError('timeout')) : Promise.resolve(passing);
    });

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');
    expect(screen.getByTestId('plan-status-relay-auth-v2')).toHaveTextContent('check failed');

    // An edit's read-back accept fails on the checks: the action error is on screen.
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    let modal = screen.getByTestId('instruct-modal');
    await fireEvent.input(within(modal).getByRole('textbox'), { target: { value: 'retry' } });
    await fireEvent.keyDown(within(modal).getByRole('textbox'), { key: 'Enter' });
    await fireEvent.click(await screen.findByTestId('read-back-accept'));
    expect(await screen.findByTestId('decomposition-action-error')).toBeInTheDocument();

    // A second edit answers a read-back, and a third request then waits: both stand when the route
    // switches.
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    modal = screen.getByTestId('instruct-modal');
    await fireEvent.input(within(modal).getByRole('textbox'), { target: { value: 'again' } });
    await fireEvent.keyDown(within(modal).getByRole('textbox'), { key: 'Enter' });
    await screen.findByTestId('read-back');
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    modal = screen.getByTestId('instruct-modal');
    await fireEvent.input(within(modal).getByRole('textbox'), { target: { value: 'later' } });
    await fireEvent.keyDown(within(modal).getByRole('textbox'), { key: 'Enter' });
    await vi.waitFor(() => expect(apiClient.instructDecomposition).toHaveBeenCalledTimes(3));

    // A's own refresh then fails: its error stands above the draft, the read-back and the waiting request.
    aFails = true;
    onEvent?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    await screen.findByTestId('decomposition-read-error');

    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));
    await vi.waitFor(() =>
      expect(apiClient.getEpicResource).toHaveBeenCalledWith('platform-setup'),
    );

    // While B's resource read runs, nothing of A stands: no failing check, no error, no read-back.
    expect(screen.queryByTestId('plan-status-relay-auth-v2')).toBeNull();
    expect(screen.queryByTestId('decomposition-read-error')).toBeNull();
    expect(screen.queryByTestId('decomposition-action-error')).toBeNull();
    expect(screen.queryByTestId('decomposition-error')).toBeNull();
    expect(screen.queryByTestId('read-back')).toBeNull();
    expect(screen.queryByTestId('plan-relay-cursor-order')).toBeNull();
    expect(screen.queryByTestId('decomposition-title')).toBeNull();
    expect(await screen.findByTestId('skeleton')).toBeInTheDocument();

    // B's own cut renders, and A's pending request does not hold B's acts shut.
    releaseB?.(epicResource('plan-marshall'));
    await vi.waitFor(() =>
      expect(screen.getByTestId('decomposition-title')).toHaveTextContent('platform-setup'),
    );
    expect(screen.queryByTestId('decomposition-read-error')).toBeNull();
    expect(screen.queryByTestId('decomposition-action-error')).toBeNull();
    expect(screen.queryByTestId('read-back')).toBeNull();
    expect(screen.queryByTestId('decomposition-error')).toBeNull();
    expect(screen.getByTestId('agree-commit')).not.toBeDisabled();

    const edit = screen.getByTestId('plan-edit-relay-auth-v2');
    expect(edit).not.toBeDisabled();
    await fireEvent.click(edit);
    modal = screen.getByTestId('instruct-modal');
    await fireEvent.input(within(modal).getByRole('textbox'), { target: { value: 'B edit' } });
    expect(screen.getByTestId('instruct-submit')).not.toBeDisabled();
    await fireEvent.click(screen.getByTestId('instruct-cancel'));

    // B's own Agree then fails: its action error must not follow the route back to A.
    bCheckFails = true;
    aFails = false;
    await fireEvent.click(screen.getByTestId('agree-commit'));
    expect(await screen.findByTestId('decomposition-action-error')).toBeInTheDocument();

    runtimeStore.update((s) => ({ ...s, selectedEpicId: 'relay-hardening' }));
    await vi.waitFor(() =>
      expect(screen.getByTestId('decomposition-title')).toHaveTextContent('relay-hardening'),
    );
    expect(screen.queryByTestId('decomposition-action-error')).toBeNull();

    // A's refresh then fails, and the route leaves the decomposition: no failed read of the epic
    // stands as the empty view's error.
    aFails = true;
    onEvent?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
    await screen.findByTestId('decomposition-read-error');
    runtimeStore.update((s) => ({ ...s, selectedEpicId: null }));
    await vi.waitFor(() => expect(screen.queryByTestId('decomposition-read-error')).toBeNull());
    expect(screen.queryByTestId('decomposition-error')).toBeNull();
    expect(screen.queryByTestId('decomposition-title')).toBeNull();
  });

  it('agrees and commits a passing cut', async () => {
    const passing = cut({ status: 'review', findings: [] });
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
    vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
    const commit = vi
      .spyOn(apiClient, 'commitDecomposition')
      .mockResolvedValue({ status: 'committed', ledger_revision: 4, launchable_plan_count: 2 });

    render(EpicDecompositionView);
    const agree = await screen.findByTestId('agree-commit');
    expect(agree).not.toBeDisabled();

    await fireEvent.click(agree);

    expect(await screen.findByTestId('decomposition-committed')).toHaveTextContent(
      'relay-hardening: 2 workstreams, 2 plans committed',
    );
    expect(commit).toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening');
  });

  it('disables agree while a check fails with disabledReason', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);

    const agree = await screen.findByTestId('agree-commit');
    expect(agree).toHaveAttribute('aria-disabled', 'true');
    const describedBy = agree.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy!)).toHaveTextContent('1 check fails');
  });

  it('shows the check states by word with StatusLabel', async () => {
    const cutWithStates = cut({
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              expected_surface: ['pm-relay/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
            {
              plan_id: 'relay-reconnect-docs',
              title: 'relay-reconnect-docs',
              expected_surface: ['doc/relay'],
              dependencies: [],
              status: 'changed',
            },
            {
              plan_id: 'relay-locked',
              title: 'relay-locked',
              expected_surface: ['pm-relay/src/locked'],
              dependencies: [],
              status: 'locked',
            },
            {
              plan_id: 'relay-dropped',
              title: 'relay-archive',
              expected_surface: ['pm-relay/src/dropped'],
              dependencies: [],
              status: 'dropped',
            },
            {
              plan_id: 'relay-committed',
              title: 'relay-committed',
              expected_surface: ['pm-relay/src/committed'],
              dependencies: [],
              status: 'committed',
            },
          ],
        },
        {
          id: 'WS-2',
          name: 'Authentication',
          order: 2,
          staged_plans: [
            {
              plan_id: 'relay-auth-v2',
              title: 'relay-auth-v2',
              expected_surface: ['pm-api/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
            {
              plan_id: 'relay-token-rotation',
              title: 'relay-token-rotation',
              expected_surface: ['pm-api/src/tokens'],
              dependencies: ['relay-auth-v2'],
              status: 'staged',
            },
          ],
        },
      ],
      findings: [
        {
          severity: 'error',
          rule: 'surface_overlap',
          affected_plans: ['relay-auth-v2'],
          message: 'surface overlaps relay-cursor-order (pm-api)',
        },
      ],
    });
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cutWithStates);

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    // Checked plan: success tone, "checked" word
    const checkedPlan = screen.getByTestId('plan-relay-cursor-order');
    expect(checkedPlan.querySelector('.status-label--success')).toBeInTheDocument();
    expect(checkedPlan).toHaveTextContent('checked');

    // A plan whose checks passed keeps "checked" even where it waits for another plan.
    const waitingPlan = screen.getByTestId('plan-relay-token-rotation');
    expect(waitingPlan.querySelector('.status-label--success')).toBeInTheDocument();
    expect(waitingPlan).toHaveTextContent('checked');

    // Check failed plan: danger tone, "check failed" word with reason
    const failedPlan = screen.getByTestId('plan-relay-auth-v2');
    expect(failedPlan.querySelector('.status-label--danger')).toBeInTheDocument();
    expect(failedPlan).toHaveTextContent(
      'check failed: surface overlaps relay-cursor-order (pm-api)',
    );

    // Edited plan: attention tone, "edited" word
    const editedPlan = screen.getByTestId('plan-relay-reconnect-docs');
    expect(editedPlan.querySelector('.status-label--attention')).toBeInTheDocument();
    expect(editedPlan).toHaveTextContent('edited');

    // A locked plan is not "checked": it names why the decomposition leaves it alone.
    const lockedPlan = screen.getByTestId('plan-relay-locked');
    expect(lockedPlan.querySelector('.status-label--neutral')).toBeInTheDocument();
    expect(lockedPlan).toHaveTextContent('locked');

    // A plan dropped on a later run says so instead of showing the success tone.
    const droppedPlan = screen.getByTestId('plan-relay-dropped');
    expect(droppedPlan.querySelector('.status-label--neutral')).toBeInTheDocument();
    expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('dropped');

    // A committed plan names its own state.
    const committedPlan = screen.getByTestId('plan-relay-committed');
    expect(committedPlan.querySelector('.status-label--success')).toBeInTheDocument();
    expect(committedPlan).toHaveTextContent('committed');
  });

  it('uses Dialog for the instruct modal which closes on Escape', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const modal = screen.getByTestId('instruct-modal');
    expect(modal).toHaveAttribute('role', 'dialog');
    expect(modal).toHaveAttribute('aria-modal', 'true');

    // Escape closes Dialog
    await fireEvent.keyDown(window, { key: 'Escape' });
    expect(screen.queryByTestId('instruct-modal')).not.toBeInTheDocument();
  });

  describe('the words of the instruct dialog', () => {
    /** Opens the dialog of one plan's edit and types an instruction into it. */
    async function typeAnInstruction(words: string): Promise<HTMLElement> {
      await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
      const field = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(field, { target: { value: words } });
      return field;
    }

    it('asks before Escape loses typed words, in the words of a dialogue that closes: Keep editing keeps them', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      render(EpicDecompositionView);
      await typeAnInstruction('the exchange belongs into pm-relay');

      await fireEvent.keyDown(window, { key: 'Escape' });

      const question = await screen.findByTestId('unsaved-changes-dialog');
      expect(question).toHaveTextContent('Close without saving?');
      expect(question).toHaveTextContent(
        'Your changes are not saved. If you close the dialogue, they are lost.',
      );
      await fireEvent.click(within(question).getByRole('button', { name: 'Keep editing' }));
      await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue(
        'the exchange belongs into pm-relay',
      );
    });

    it('closes the dialog once the person chose to lose the words', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      render(EpicDecompositionView);
      await typeAnInstruction('the exchange belongs into pm-relay');
      await fireEvent.keyDown(window, { key: 'Escape' });

      const question = await screen.findByTestId('unsaved-changes-dialog');
      await fireEvent.click(within(question).getByRole('button', { name: 'Close without saving' }));

      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
    });

    it('holds the words read-only while their instruction is being sent', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      const instruct = vi
        .spyOn(apiClient, 'instructDecomposition')
        .mockReturnValue(new Promise<EpicDecomposition>(() => {}));
      render(EpicDecompositionView);
      const field = await typeAnInstruction('the exchange belongs into pm-relay');
      expect(field).not.toHaveAttribute('readonly');

      await fireEvent.keyDown(field, { key: 'Enter' });

      // What is typed now would be lost unasked once the instruction is taken.
      await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
    });

    it('asks nothing about words that are being sent: Escape closes the dialog', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      const instruct = vi
        .spyOn(apiClient, 'instructDecomposition')
        .mockReturnValue(new Promise<EpicDecomposition>(() => {}));
      render(EpicDecompositionView);
      const field = await typeAnInstruction('the exchange belongs into pm-relay');
      await fireEvent.keyDown(field, { key: 'Enter' });
      await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
      await vi.waitFor(() => expect(screen.getByTestId('instruct-submit')).toBeDisabled());

      await fireEvent.keyDown(window, { key: 'Escape' });

      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
    });

    /**
     * Sends an instruction about one plan whose answer the test brings, and closes its dialog with
     * Escape while it is under way.
     *
     * @returns the two ways to answer the instruction
     */
    async function sendAndClose(): Promise<{
      take: (value: EpicDecomposition) => void;
      refuse: (error: Error) => void;
    }> {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      let take: (value: EpicDecomposition) => void = () => {};
      let refuse: (error: Error) => void = () => {};
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () =>
          new Promise((resolve, reject) => {
            take = resolve;
            refuse = reject;
          }),
      );
      render(EpicDecompositionView);
      const field = await typeAnInstruction('the exchange belongs into pm-relay');
      await fireEvent.keyDown(field, { key: 'Enter' });
      await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
      await fireEvent.keyDown(window, { key: 'Escape' });
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      return { take: (value) => take(value), refuse: (error) => refuse(error) };
    }

    it('takes words into another dialog while the instruction of a closed one runs, and asks before Escape loses them', async () => {
      await sendAndClose();
      const user = userEvent.setup();

      await fireEvent.click(screen.getByTestId('add-plan'));
      const second = within(screen.getByTestId('instruct-modal')).getByRole('textbox');

      // The request under way is another dialog's: this one's field is the person's to type in.
      expect(second).not.toHaveAttribute('readonly');
      await user.type(second, 'a plan for the token rotation');
      expect(second).toHaveValue('a plan for the token rotation');
      await user.keyboard('{Escape}');
      const question = await screen.findByTestId('unsaved-changes-dialog');
      await fireEvent.click(within(question).getByRole('button', { name: 'Keep editing' }));
      await vi.waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue(
        'a plan for the token rotation',
      );
    });

    it('opens the dialog again with its words and the refusal when the instruction it sent is refused after it was closed', async () => {
      const sent = await sendAndClose();

      sent.refuse(new ClientError('timeout'));

      const modal = await screen.findByTestId('instruct-modal');
      expect(modal).toHaveTextContent('What should change in relay-auth-v2?');
      expect(within(modal).getByRole('textbox')).toHaveValue('the exchange belongs into pm-relay');
      expect(within(modal).getByRole('textbox')).not.toHaveAttribute('readonly');
      expect(within(modal).getByTestId('instruct-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      expect(screen.queryByTestId('decomposition-action-error')).toBeNull();
    });

    it('keeps the words of a refused instruction for its dialog while another one is open, and shows them when it is opened again', async () => {
      const sent = await sendAndClose();
      await fireEvent.click(screen.getByTestId('add-plan'));
      await screen.findByTestId('instruct-modal');

      sent.refuse(new ClientError('timeout'));

      // Another dialog is open: the refusal is said on the page, and that dialog stays as it is.
      await screen.findByTestId('decomposition-action-error');
      const other = screen.getByTestId('instruct-modal');
      expect(other).toHaveTextContent('What should the new plan do?');
      expect(within(other).getByRole('textbox')).toHaveValue('');
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());

      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

      expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue(
        'the exchange belongs into pm-relay',
      );
      // The words stand once: a dialog that was discarded opens empty the next time.
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
      expect(within(screen.getByTestId('instruct-modal')).getByRole('textbox')).toHaveValue('');
    });

    /**
     * Sends the words of _Add a plan_, closes its dialog while they are under way and opens the
     * same dialog again.
     *
     * @returns the two ways to answer the instruction, and the field of the dialog opened again
     */
    async function sendAnAddedPlanAndOpenAgain(): Promise<{
      take: (value: EpicDecomposition) => void;
      refuse: (error: Error) => void;
      field: HTMLElement;
    }> {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      let take: (value: EpicDecomposition) => void = () => {};
      let refuse: (error: Error) => void = () => {};
      const instruct = vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () =>
          new Promise((resolve, reject) => {
            take = resolve;
            refuse = reject;
          }),
      );
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('add-plan'));
      const first = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(first, { target: { value: 'a plan for the token rotation' } });
      await fireEvent.keyDown(first, { key: 'Enter' });
      await vi.waitFor(() => expect(instruct).toHaveBeenCalledTimes(1));
      await vi.waitFor(() => expect(first).toHaveAttribute('readonly'));
      await fireEvent.keyDown(window, { key: 'Escape' });
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      await fireEvent.click(screen.getByTestId('add-plan'));
      const field = within(await screen.findByTestId('instruct-modal')).getByRole('textbox');
      expect(field).toHaveValue('');
      return { take: (value) => take(value), refuse: (error) => refuse(error), field };
    }

    it('gives the words of a refused instruction back to its own dialog where that was opened again and holds none yet', async () => {
      const sent = await sendAnAddedPlanAndOpenAgain();

      sent.refuse(new ClientError('timeout'));

      const modal = screen.getByTestId('instruct-modal');
      await within(modal).findByTestId('instruct-error');
      expect(within(modal).getByRole('textbox')).toHaveValue('a plan for the token rotation');
      expect(screen.queryByTestId('decomposition-action-error')).toBeNull();
    });

    it('leaves new words of the dialog opened again as they are when the older instruction is refused, and keeps the older ones for no later opening once an instruction of it is taken', async () => {
      const sent = await sendAnAddedPlanAndOpenAgain();
      const user = userEvent.setup();
      await user.type(sent.field, 'a plan for the audit log');

      sent.refuse(new ClientError('timeout'));

      // The dialog holds newer words: the refusal is said on the page, and they stay.
      await screen.findByTestId('decomposition-action-error');
      expect(sent.field).toHaveValue('a plan for the audit log');
      vi.mocked(apiClient.instructDecomposition).mockResolvedValue(cut());
      await vi.waitFor(() => expect(screen.getByTestId('instruct-submit')).toBeEnabled());
      await fireEvent.click(screen.getByTestId('instruct-submit'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());

      await fireEvent.click(screen.getByTestId('add-plan'));

      expect(
        within(await screen.findByTestId('instruct-modal')).getByRole('textbox'),
      ).toHaveValue('');
    });

    it('holds the microphone off while the instruction of the dialog is sent', async () => {
      allowDictation();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      vi.spyOn(apiClient, 'instructDecomposition').mockReturnValue(
        new Promise<EpicDecomposition>(() => {}),
      );
      render(EpicDecompositionView);
      const field = await typeAnInstruction('the exchange belongs into pm-relay');
      await vi.waitFor(() => expect(microphoneOf(field)).not.toBeNull());
      expect(microphoneOf(field)).not.toBeDisabled();

      await fireEvent.keyDown(field, { key: 'Enter' });

      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));
      expect(microphoneOf(field)).toBeDisabled();
    });

    it('takes a dictation that is heard late into no instruction that is being sent, and into the words a refusal left', async () => {
      const { stopIn } = allowDictation();
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      let refuse: (error: Error) => void = () => {};
      const instruct = vi
        .spyOn(apiClient, 'instructDecomposition')
        .mockReturnValue(new Promise<EpicDecomposition>((_resolve, reject) => (refuse = reject)));
      render(EpicDecompositionView);
      const field = await typeAnInstruction('the exchange belongs into pm-relay');
      const { answer } = await stopIn(field);
      await fireEvent.keyDown(field, { key: 'Enter' });
      await vi.waitFor(() => expect(field).toHaveAttribute('readonly'));

      answer();
      await actSettled(vi.mocked(apiClient.transcribe).mock.results.at(-1)?.value);

      // The words under way are the ones that were sent: what is heard now is not among them.
      expect(field).toHaveValue('the exchange belongs into pm-relay');
      expect(instruct.mock.calls[0]?.[2]).toMatchObject({
        instruction: 'the exchange belongs into pm-relay',
      });

      refuse(new ClientError('timeout'));

      // The refusal left the words in the dialog, and what was heard meanwhile joins them.
      await vi.waitFor(() =>
        expect(field).toHaveValue('the exchange belongs into pm-relay Add a retry.'),
      );
    });

    it('leaves another dialog and its words as they are when the instruction of a closed one is answered late', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      let answer: ((value: EpicDecomposition) => void) | undefined;
      vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () => new Promise((resolve) => (answer = resolve)),
      );
      render(EpicDecompositionView);
      const first = await typeAnInstruction('the exchange belongs into pm-relay');
      await fireEvent.keyDown(first, { key: 'Enter' });
      await vi.waitFor(() => expect(answer).toBeDefined());
      // The person closes the dialog of the instruction under way and asks for a new plan.
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      await fireEvent.click(screen.getByTestId('add-plan'));
      const second = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(second, { target: { value: 'a plan for the token rotation' } });

      answer?.(cut({ status: 'read_back', findings: [] }));

      // The answer belongs to the dialog that sent it: it is read back, and the other one stands.
      await screen.findByTestId('read-back');
      const modal = screen.getByTestId('instruct-modal');
      expect(modal).toHaveTextContent('What should the new plan do?');
      expect(within(modal).getByRole('textbox')).toHaveValue('a plan for the token rotation');
    });

    it('says the refusal of an instruction on the page when its dialog was closed, never in another one', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      let refuse: ((error: Error) => void) | undefined;
      vi.spyOn(apiClient, 'instructDecomposition').mockImplementation(
        () => new Promise((_resolve, reject) => (refuse = reject)),
      );
      render(EpicDecompositionView);
      const first = await typeAnInstruction('the exchange belongs into pm-relay');
      await fireEvent.keyDown(first, { key: 'Enter' });
      await vi.waitFor(() => expect(refuse).toBeDefined());
      await fireEvent.click(screen.getByTestId('instruct-cancel'));
      await vi.waitFor(() => expect(screen.queryByTestId('instruct-modal')).toBeNull());
      await fireEvent.click(screen.getByTestId('add-plan'));

      refuse?.(new ClientError('timeout'));

      expect(await screen.findByTestId('decomposition-action-error')).toHaveTextContent(
        'if it keeps taking this long',
      );
      expect(screen.queryByTestId('instruct-error')).toBeNull();
    });
  });

  it('says an overlap on each plan naming the other one, never the plan itself', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);

    // The runtime writes the sentence once, from the side of relay-cursor-order.
    expect(await screen.findByTestId('plan-status-relay-cursor-order')).toHaveTextContent(
      'check failed: surface overlaps relay-auth-v2 (pm-api/src/cursor)',
    );
    expect(screen.getByTestId('plan-status-relay-auth-v2').textContent?.trim()).toBe(
      'check failed: surface overlaps relay-cursor-order',
    );
  });

  it('offers no Drop act on any staged plan in English or German, and still shows wire-dropped plans as dropped', async () => {
    const withDropped = cut({
      status: 'review',
      findings: [],
      workstreams: [
        {
          id: 'WS-1',
          name: 'Reconnect',
          order: 1,
          staged_plans: [
            {
              plan_id: 'relay-cursor-order',
              title: 'relay-cursor-order',
              expected_surface: ['pm-relay/src/cursor'],
              dependencies: [],
              status: 'staged',
            },
            {
              plan_id: 'relay-dropped',
              title: 'relay-archive',
              expected_surface: ['pm-relay/src/dropped'],
              dependencies: [],
              status: 'dropped',
            },
          ],
        },
      ],
    });
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(withDropped);

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    expect(screen.queryByRole('button', { name: 'Drop' })).toBeNull();
    expect(screen.queryByTestId('plan-drop-relay-cursor-order')).toBeNull();
    expect(screen.queryByTestId('plan-drop-relay-dropped')).toBeNull();
    const droppedCard = screen.getByTestId('plan-relay-dropped');
    expect(droppedCard.querySelector('.status-label--neutral')).toBeInTheDocument();
    expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('dropped');

    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() =>
      expect(screen.getByTestId('plan-status-relay-dropped')).toHaveTextContent('verworfen'),
    );
    expect(screen.queryByRole('button', { name: 'Lass ihn fallen' })).toBeNull();
  });

  it('offers no Keep act on a staged plan in English or German', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
    expect(screen.queryByRole('button', { name: 'Keep' })).toBeNull();

    messagesStore.set(loadMessages('de'));
    await vi.waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Behalte ihn' })).toBeNull(),
    );
    expect(screen.queryByTestId(/^plan-keep-/)).toBeNull();
  });

  it('agree checks and commits directly without sending an instruct drop rewrite', async () => {
    const passing = cut({ status: 'review', findings: [] });
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
    const instruct = vi.spyOn(apiClient, 'instructDecomposition');
    const check = vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(passing);
    const commit = vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
      status: 'committed',
      ledger_revision: 4,
      launchable_plan_count: 2,
    });

    render(EpicDecompositionView);
    const agree = await screen.findByTestId('agree-commit');
    await fireEvent.click(agree);

    await vi.waitFor(() =>
      expect(commit).toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening'),
    );
    expect(check).toHaveBeenCalledWith('pm-mcp-clients', 'relay-hardening');
    expect(instruct).not.toHaveBeenCalled();
  });

  it('draws a failed instruct inside the dialog, not behind its backdrop', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    vi.spyOn(apiClient, 'instructDecomposition').mockRejectedValue(new ClientError('timeout'));

    render(EpicDecompositionView);
    await screen.findByTestId('plan-edit-relay-auth-v2');
    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));

    const modal = screen.getByTestId('instruct-modal');
    const input = within(modal).getByRole('textbox');
    await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
    await fireEvent.keyDown(input, { key: 'Enter' });

    expect(await within(modal).findByTestId('instruct-error')).toHaveTextContent(
      'if it keeps taking this long',
    );
    expect(screen.getByTestId('instruct-modal')).toBeInTheDocument();
  });

  it('ends the acts that open a dialog in the ellipsis, and names the send apart with its reason', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('add-plan');

    expect(screen.getByTestId('add-plan').textContent?.trim()).toBe('Add a plan…');
    expect(screen.getByTestId('draft-again').textContent?.trim()).toBe('Draft again…');
    expect(screen.getByTestId('plan-edit-relay-auth-v2').textContent?.trim()).toBe('Edit…');

    await fireEvent.click(screen.getByTestId('plan-edit-relay-auth-v2'));
    const send = screen.getByTestId('instruct-submit');
    expect(send).toHaveAccessibleName('Send the instruction');
    expect(send).toHaveAttribute('aria-disabled', 'true');
    const describedBy = send.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy!)).toHaveTextContent('Type what should change');
  });

  it("takes a dictation into the instruction, for the epic's project", async () => {
    const { sentFrom } = allowDictation();
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue(epicResource('plan-marshall'));
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
    render(EpicDecompositionView);
    await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));

    const sent = await sentFrom(screen.getByTestId('instruct-input'));

    expect(sent).toMatchObject({ project: 'plan-marshall' });
  });

  it('holds the focus in the dialog on open and through Tab, and gives it back on Escape', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    const edit = await screen.findByTestId('plan-edit-relay-auth-v2');
    // A pointer press focuses the button, as a browser does; the dialog hands the focus back to it.
    edit.focus();
    await fireEvent.click(edit);

    const modal = screen.getByTestId('instruct-modal');
    await vi.waitFor(() => expect(modal.contains(document.activeElement)).toBe(true));

    // The first tab stop of the dialog is its own field: Tab moves the focus there, inside the dialog.
    await fireEvent.keyDown(window, { key: 'Tab' });
    expect(screen.getByTestId('instruct-input')).toHaveFocus();
    expect(modal.contains(document.activeElement)).toBe(true);

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(screen.queryByTestId('instruct-modal')).toBeNull();
    await vi.waitFor(() => expect(edit).toHaveFocus());
  });

  it('renders check failure for dependency_cycle errors affecting a plan', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(
      cut({
        findings: [
          {
            rule: 'dependency_cycle',
            severity: 'error',
            message: 'plans relay-cursor-order and relay-auth-v2 form a cycle',
            affected_plans: ['relay-cursor-order', 'relay-auth-v2'],
          },
        ],
      }),
    );

    render(EpicDecompositionView);
    await screen.findByTestId('plan-relay-cursor-order');

    const card = screen.getByTestId('plan-relay-cursor-order');
    expect(card.querySelector('.status-label--danger')).toBeInTheDocument();
    expect(card).toHaveTextContent(
      'check failed: plans relay-cursor-order and relay-auth-v2 form a cycle',
    );
  });

  it('puts a failed check’s danger colour on the dot of its state only, never on the card edge', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    const card = await screen.findByTestId('plan-relay-cursor-order');

    expect(card).not.toHaveClass('plan--error');
    expect(card.querySelector('.status-label--danger')).not.toBeNull();
    const sheet = stylesheetOf(path.resolve(__dirname, 'EpicDecompositionView.svelte'));
    expect(sheet).not.toContain('--color-danger');
  });

  describe('the chat about the draft', () => {
    const DRAFT_CHAT = '/api/v1/epics/relay-hardening/decomposition/chat';

    /** The draft's chat as the runtime answers it, with an open or an applied proposal. */
    function draftChat(proposalState: 'open' | 'applied' | null) {
      return {
        id: 'C-0009',
        subject: { kind: 'epic', id: 'relay-hardening/decomposition' },
        role: { name: 'decompose', model: 'sonnet' },
        scope: 'draft',
        state: proposalState === 'open' ? 'chat.read-back' : 'chat.turn',
        context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
        turns:
          proposalState === null
            ? []
            : [
                {
                  turn_id: 'T-0002',
                  kind: 'proposal',
                  author: 'decompose',
                  status: 'complete',
                  format: 'markdown',
                  untrusted: false,
                  text: 'Stage the cursor plan first.',
                  steps: [],
                  refs: [],
                  at: '2026-12-29T10:00:00Z',
                },
              ],
        proposal:
          proposalState === null
            ? null
            : {
                turn_id: 'T-0002',
                reply_turn_id: 'T-0001',
                kind: 'rows',
                summary: 'Stage the cursor plan first.',
                before: 'relay-auth-v2, relay-cursor-order',
                after: 'relay-cursor-order, relay-auth-v2',
                state: proposalState,
              },
        before: null,
      };
    }

    /** Answers the chat's requests with `answer` and returns the request spy. */
    function arrangeChat(answer: (address: string) => unknown) {
      localStorage.clear();
      window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      return vi
        .spyOn(apiClient, 'request')
        .mockImplementation((_method, address) => Promise.resolve(answer(String(address))) as never);
    }

    it('stands on the wizard page and opens the chat about the draft in its side column', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ findings: [] }));
      const request = arrangeChat(() => draftChat(null));
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      expect(screen.getByTestId('wizard-page')).toContainElement(
        screen.getByTestId('epic-decomposition'),
      );
      expect(screen.queryByTestId('side-column')).toBeNull();

      await fireEvent.click(screen.getByTestId('decomposition-chat'));

      const column = await screen.findByTestId('side-column');
      expect(screen.getByTestId('wizard-page')).toContainElement(column);
      await vi.waitFor(() => expect(request).toHaveBeenCalledWith('GET', DRAFT_CHAT));
      expect(within(column).getByTestId('chat')).toHaveTextContent('the decomposition draft');
      expect(get(runtimeStore).chatOpen).toBe(true);
      expect(window.location.search).toContain('chat=open');
    });

    it('opens the chat the address asks for', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ findings: [] }));
      const request = arrangeChat(() => draftChat(null));
      runtimeStore.update((state) => ({ ...state, chatOpen: true }));

      render(EpicDecompositionView);

      const column = await screen.findByTestId('side-column');
      await vi.waitFor(() => expect(request).toHaveBeenCalledWith('GET', DRAFT_CHAT));

      // No act opened this chat: hidden, the focus goes to the page's chat act.
      await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));
      await vi.waitFor(() =>
        expect(document.activeElement).toBe(screen.getByTestId('decomposition-chat')),
      );
    });

    it('shows the changed draft and its checks after Accept', async () => {
      let accepted = false;
      const read = vi
        .spyOn(apiClient, 'getDecomposition')
        .mockImplementation(async () => (accepted ? cut() : cut({ findings: [] })));
      const request = arrangeChat((address) => {
        accepted = accepted || address.endsWith('/proposal/accept');
        return draftChat(accepted ? 'applied' : 'open');
      });
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      await fireEvent.click(screen.getByTestId('decomposition-chat'));
      const column = await screen.findByTestId('side-column');
      expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes');
      const readsBefore = read.mock.calls.length;

      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));

      await vi.waitFor(() =>
        expect(request).toHaveBeenCalledWith('POST', `${DRAFT_CHAT}/proposal/accept`, {
          turn_id: 'T-0002',
        }),
      );
      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
      );
      expect(screen.getByTestId('plan-status-relay-auth-v2')).toHaveTextContent(
        'surface overlaps relay-cursor-order',
      );
      expect(read).toHaveBeenCalledTimes(readsBefore + 1);
    });

    it('reads the changed draft also when the chat was hidden before the accept was answered', async () => {
      let accepted = false;
      let answerAccept: (() => void) | null = null;
      const read = vi
        .spyOn(apiClient, 'getDecomposition')
        .mockImplementation(async () => (accepted ? cut() : cut({ findings: [] })));
      localStorage.clear();
      window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockImplementation((_method, address) => {
        if (!String(address).endsWith('/proposal/accept')) {
          return Promise.resolve(draftChat('open')) as never;
        }
        return new Promise((resolve) => {
          answerAccept = () => {
            accepted = true;
            resolve(draftChat('applied'));
          };
        }) as never;
      });
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      await fireEvent.click(screen.getByTestId('decomposition-chat'));
      const column = await screen.findByTestId('side-column');
      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));
      await vi.waitFor(() => expect(answerAccept).not.toBeNull());
      const readsBefore = read.mock.calls.length;

      await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));
      await vi.waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
      answerAccept!();

      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
      );
      expect(read).toHaveBeenCalledTimes(readsBefore + 1);
    });

    it('reads the changed draft once when the chat was hidden and shown again before the answer', async () => {
      let accepted = false;
      let answerAccept: (() => void) | null = null;
      const read = vi
        .spyOn(apiClient, 'getDecomposition')
        .mockImplementation(async () => (accepted ? cut() : cut({ findings: [] })));
      localStorage.clear();
      window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const request = vi.spyOn(apiClient, 'request').mockImplementation((_method, address) => {
        if (!String(address).endsWith('/proposal/accept')) {
          return Promise.resolve(draftChat('open')) as never;
        }
        return new Promise((resolve) => {
          answerAccept = () => {
            accepted = true;
            resolve(draftChat('applied'));
          };
        }) as never;
      });
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      await fireEvent.click(screen.getByTestId('decomposition-chat'));
      const column = await screen.findByTestId('side-column');
      await fireEvent.click(await within(column).findByRole('button', { name: 'Accept' }));
      await vi.waitFor(() => expect(answerAccept).not.toBeNull());
      await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));
      await vi.waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
      await fireEvent.click(screen.getByTestId('decomposition-chat'));
      const again = await screen.findByTestId('side-column');
      await within(again).findByTestId('chat');
      const readsBefore = read.mock.calls.length;
      // The page holds the chat's store: the chat that is shown again is the same chat, read once.
      expect(
        request.mock.calls.filter(
          ([method, address]) => method === 'GET' && address === DRAFT_CHAT,
        ),
      ).toHaveLength(1);

      answerAccept!();

      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails'),
      );
      await within(again).findByTestId('proposal-folded');
      expect(read).toHaveBeenCalledTimes(readsBefore + 1);
    });

    it('offers no chat for a cut that was committed before it was read, and drops chat=open', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(
        cut({ status: 'commit', findings: [] }),
      );
      const request = arrangeChat(() => draftChat(null));
      runtimeStore.update((state) => ({ ...state, chatOpen: true }));

      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');

      await vi.waitFor(() => expect(get(runtimeStore).chatOpen).toBe(false));
      expect(screen.queryByTestId('side-column')).toBeNull();
      expect(screen.queryByTestId('decomposition-chat')).toBeNull();
      expect(request).not.toHaveBeenCalledWith('GET', DRAFT_CHAT);
    });

    it('keeps the text that was not sent when the chat is hidden and opened again', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ findings: [] }));
      arrangeChat(() => draftChat(null));
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      const opener = screen.getByTestId('decomposition-chat');
      await fireEvent.click(opener);
      const field = await within(await screen.findByTestId('side-column')).findByRole('textbox');
      await fireEvent.input(field, { target: { value: 'Which plan is too large?' } });

      await fireEvent.click(
        within(screen.getByTestId('side-column')).getByRole('button', { name: 'Hide the chat' }),
      );

      await vi.waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
      expect(get(runtimeStore).chatOpen).toBe(false);
      expect(document.activeElement).toBe(opener);
      await fireEvent.click(opener);
      expect(
        await within(await screen.findByTestId('side-column')).findByRole('textbox'),
      ).toHaveValue('Which plan is too large?');
    });

    it('offers no chat about a draft that is committed', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ findings: [] }));
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(cut({ findings: [] }));
      vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
        epic_id: 'relay-hardening',
        revision: 4,
        staged_plans: 2,
      } as never);
      arrangeChat(() => draftChat(null));
      render(EpicDecompositionView);
      await screen.findByTestId('decomposition-title');
      await fireEvent.click(screen.getByTestId('decomposition-chat'));
      await screen.findByTestId('side-column');

      await fireEvent.click(screen.getByTestId('agree-commit'));

      await screen.findByTestId('decomposition-committed');
      expect(screen.queryByTestId('side-column')).toBeNull();
      expect(screen.queryByTestId('decomposition-chat')).toBeNull();
      // The address stops naming a chat the page no longer has.
      expect(get(runtimeStore).chatOpen).toBe(false);
      expect(window.location.search).not.toContain('chat=open');
    });
  });

  describe('a read and an act that bring one revision', () => {
    /** The cut after an edit that resolved the failing check, at the revision it had before. */
    function resolved(): EpicDecomposition {
      return cut({ status: 'read_back', findings: [] });
    }

    it('keeps the checked cut and reads again when a read sent before the check answers after it', async () => {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(resolved());
      let answerCheck: ((value: EpicDecomposition) => void) | undefined;
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
        () => new Promise((resolve) => (answerCheck = resolve)),
      );
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
      const input = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
      await fireEvent.keyDown(input, { key: 'Enter' });
      await screen.findByTestId('read-back');
      let answerRead: ((value: EpicDecomposition) => void) | undefined;
      read.mockImplementationOnce(() => new Promise((resolve) => (answerRead = resolve)));

      // The read of the event is sent while the check of Accept is under way: one revision, no order.
      await fireEvent.click(screen.getByTestId('read-back-accept'));
      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
      await vi.waitFor(() => expect(answerRead).toBeDefined());
      read.mockResolvedValue({ ...resolved(), status: 'review' });
      const readsBefore = read.mock.calls.length;
      answerCheck?.({ ...resolved(), status: 'review' });
      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes'),
      );
      // The read was served before the edit: the cut of the revision it brings is the older one.
      answerRead?.(cut());

      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes');
      expect(screen.getByTestId('agree-commit')).not.toBeDisabled();
    });

    /**
     * Agrees to a passing draft while the read of an event is under way: the read answers first
     * and is shown, so nothing orders the check, which was sent before it, against it.
     *
     * @param readBrings the draft of the same revision the read answers with
     * @returns the spies of the read and the commit, and the reads counted once the check answered
     */
    async function agreeWhileAReadAnswers(readBrings: EpicDecomposition) {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const passing = cut({ status: 'review', findings: [] });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      let answerCheck: ((value: EpicDecomposition) => void) | undefined;
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
        () => new Promise((resolve) => (answerCheck = resolve)),
      );
      const commit = vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
        status: 'committed',
        ledger_revision: 5,
        launchable_plan_count: 2,
      });
      render(EpicDecompositionView);
      const agree = await screen.findByTestId('agree-commit');
      await vi.waitFor(() => expect(agree).not.toBeDisabled());
      let answerRead: ((value: EpicDecomposition) => void) | undefined;
      read.mockImplementationOnce(() => new Promise((resolve) => (answerRead = resolve)));

      // The check of Agree and the read of an event are under way together: one revision, no order.
      await fireEvent.click(agree);
      await vi.waitFor(() => expect(answerCheck).toBeDefined());
      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
      await vi.waitFor(() => expect(answerRead).toBeDefined());
      answerRead?.(readBrings);
      await actSettled(read.mock.results.at(-1)?.value);
      const readsBefore = read.mock.calls.length;
      answerCheck?.(passing);
      // The page keeps what it shows and reads again, whatever it commits.
      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      return { commit };
    }

    it('commits the draft where a read that answered during the check of Agree brought the same plans', async () => {
      const { commit } = await agreeWhileAReadAnswers(cut({ status: 'review', findings: [] }));

      // The plans checked are those of the click and those on the page: nothing changed.
      expect(await screen.findByTestId('decomposition-committed')).toBeInTheDocument();
      expect(commit).toHaveBeenCalledTimes(1);
      expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull();
    });

    it('commits nothing where a read that answered during the check of Agree brought other plans', async () => {
      const passing = cut({ status: 'review', findings: [] });
      const { commit } = await agreeWhileAReadAnswers({
        ...passing,
        workstreams: passing.workstreams.map((workstream) => ({
          ...workstream,
          staged_plans: workstream.staged_plans.map((plan) =>
            plan.plan_id === 'relay-auth-v2' ? { ...plan, objective: 'two exchanges' } : plan,
          ),
        })),
      });

      // The page shows plans the check did not see: it commits no draft it does not show.
      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(commit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });

    it('commits nothing over a failing check the page shows, and does not call the same plans changed', async () => {
      // The read brings the plans of the click with a check that fails; the check of Agree passes.
      const { commit } = await agreeWhileAReadAnswers(cut());

      expect(commit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
      expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull();
    });

    it('says that the draft changed where the check of Agree is older than the draft shown, and takes the line away with the next agreement', async () => {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const passing = cut({ status: 'review', findings: [] });
      const newer = cut({ status: 'review', findings: [], revision: 4 });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      let answerCheck: ((value: EpicDecomposition) => void) | undefined;
      const check = vi
        .spyOn(apiClient, 'checkDecomposition')
        .mockImplementationOnce(() => new Promise((resolve) => (answerCheck = resolve)));
      const commit = vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
        status: 'committed',
        ledger_revision: 5,
        launchable_plan_count: 2,
      });
      render(EpicDecompositionView);
      const agree = await screen.findByTestId('agree-commit');
      await vi.waitFor(() => expect(agree).not.toBeDisabled());

      // While the check is under way, an event brings the next revision; the check's answer is older.
      await fireEvent.click(agree);
      await vi.waitFor(() => expect(answerCheck).toBeDefined());
      read.mockResolvedValue(newer);
      const readsBefore = read.mock.calls.length;
      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      await tick();
      answerCheck?.(passing);

      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(commit).not.toHaveBeenCalled();

      check.mockResolvedValue(newer);
      await vi.waitFor(() => expect(screen.getByTestId('agree-commit')).not.toBeDisabled());
      await fireEvent.click(screen.getByTestId('agree-commit'));

      await screen.findByTestId('decomposition-committed');
      expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull();
    });

    it('commits nothing and shows the checked draft where the check of Agree brings other plans than the page showed', async () => {
      const passing = cut({ status: 'review', findings: [] });
      const recut = cut({
        status: 'review',
        findings: [],
        revision: 4,
        workstreams: [
          {
            id: 'WS-9',
            name: 'Everything at once',
            order: 1,
            staged_plans: [
              {
                plan_id: 'relay-all-in-one',
                title: 'relay-all-in-one',
                expected_surface: ['pm-relay/src'],
                dependencies: [],
                status: 'new',
              },
            ],
          },
        ],
      });
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(recut);
      const commit = vi.spyOn(apiClient, 'commitDecomposition');
      render(EpicDecompositionView);
      const agree = await screen.findByTestId('agree-commit');
      await vi.waitFor(() => expect(agree).not.toBeDisabled());

      await fireEvent.click(agree);

      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(screen.getByTestId('workstream-WS-9')).toHaveTextContent('relay-all-in-one');
      expect(commit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('decomposition-committed')).toBeNull();
    });

    it('commits nothing where the check of Agree brings the same revision with a plan dropped meanwhile', async () => {
      const passing = cut({ status: 'review', findings: [] });
      const withDropped = cut({
        status: 'review',
        findings: [],
        workstreams: passing.workstreams.map((workstream) => ({
          ...workstream,
          staged_plans: workstream.staged_plans.map((plan) =>
            plan.plan_id === 'relay-auth-v2' ? { ...plan, status: 'dropped' } : plan,
          ),
        })),
      });
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(withDropped);
      const commit = vi.spyOn(apiClient, 'commitDecomposition');
      render(EpicDecompositionView);
      const agree = await screen.findByTestId('agree-commit');
      await vi.waitFor(() => expect(agree).not.toBeDisabled());

      await fireEvent.click(agree);

      expect(await screen.findByTestId('decomposition-agree-changed')).toHaveTextContent(
        'The draft changed while you agreed. Read it and agree again.',
      );
      expect(screen.getByTestId('plan-status-relay-auth-v2')).toHaveTextContent('dropped');
      expect(commit).not.toHaveBeenCalled();
    });

    it('takes the line about the changed draft away when the page is given another epic', async () => {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const passing = cut({ status: 'review', findings: [] });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(passing);
      let answerCheck: ((value: EpicDecomposition) => void) | undefined;
      vi.spyOn(apiClient, 'checkDecomposition').mockImplementation(
        () => new Promise((resolve) => (answerCheck = resolve)),
      );
      render(EpicDecompositionView);
      const agree = await screen.findByTestId('agree-commit');
      await vi.waitFor(() => expect(agree).not.toBeDisabled());
      await fireEvent.click(agree);
      await vi.waitFor(() => expect(answerCheck).toBeDefined());
      read.mockResolvedValue(cut({ status: 'review', findings: [], revision: 4 }));
      const readsBefore = read.mock.calls.length;
      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));
      await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(readsBefore + 1));
      await tick();
      answerCheck?.(passing);
      await screen.findByTestId('decomposition-agree-changed');

      read.mockResolvedValue(cut({ epic_id: 'platform-setup', status: 'review', findings: [] }));
      runtimeStore.update((s) => ({ ...s, selectedEpicId: 'platform-setup' }));

      await vi.waitFor(() =>
        expect(screen.queryByTestId('decomposition-agree-changed')).toBeNull(),
      );
    });
  });

  it('keeps a failed check above the plans where its only cards say dropped (a plan dropped in two workstreams)', async () => {
    const dropped = {
      plan_id: 'relay-docs',
      title: 'relay-docs',
      expected_surface: [],
      dependencies: [],
      status: 'dropped',
    };
    const base = cut();
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(
      cut({
        workstreams: base.workstreams.map((workstream) => ({
          ...workstream,
          staged_plans: [...workstream.staged_plans, dropped],
        })),
        findings: [
          {
            severity: 'error',
            rule: 'duplicate_plan',
            affected_plans: ['relay-docs'],
            message: 'relay-docs stands in two workstreams',
          },
        ],
      }),
    );

    render(EpicDecompositionView);

    const banner = await screen.findByTestId('conflict-banner');
    expect(banner).toHaveTextContent('relay-docs stands in two workstreams');
    expect(screen.getAllByTestId('plan-status-relay-docs')[0]).toHaveTextContent('dropped');
  });

  describe('a read that fails while a draft is shown', () => {
    it('keeps the draft and its chat, and says above it that the draft could not be read again', async () => {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      localStorage.clear();
      window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockResolvedValue({
        id: 'C-0009',
        subject: { kind: 'epic', id: 'relay-hardening/decomposition' },
        role: { name: 'decompose', model: 'sonnet' },
        scope: 'draft',
        state: 'chat.turn',
        context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
        turns: [],
        proposal: null,
        before: null,
      } as never);
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('decomposition-chat'));
      await screen.findByTestId('side-column');
      read.mockRejectedValueOnce(new ClientError('network_offline'));

      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));

      const notice = await screen.findByTestId('decomposition-read-error');
      expect(notice).toHaveTextContent('The machine is not reachable');
      expect(screen.getByTestId('plan-relay-auth-v2')).toBeInTheDocument();
      expect(screen.getByTestId('side-column')).toBeInTheDocument();
      expect(screen.queryByTestId('decomposition-error')).toBeNull();

      await fireEvent.click(within(notice).getByRole('button', { name: 'Try again' }));

      await vi.waitFor(() => expect(screen.queryByTestId('decomposition-read-error')).toBeNull());
      expect(screen.getByTestId('plan-relay-auth-v2')).toBeInTheDocument();
    });

    /**
     * Shows the read-back of an edit, with the check of its Accept answered by the edited draft.
     *
     * @returns the spy of the read and the way to deliver an event
     */
    async function readBackOfAnEdit() {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const edited = cut({ status: 'read_back', findings: [] });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      vi.spyOn(apiClient, 'instructDecomposition').mockResolvedValue(edited);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue({ ...edited, status: 'review' });
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('plan-edit-relay-auth-v2'));
      const input = within(screen.getByTestId('instruct-modal')).getByRole('textbox');
      await fireEvent.input(input, { target: { value: 'the exchange belongs into pm-relay' } });
      await fireEvent.keyDown(input, { key: 'Enter' });
      await screen.findByTestId('read-back');
      return {
        read,
        changed: () => deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening')),
      };
    }

    it('says nothing of a read that fails after an act brought the draft meanwhile', async () => {
      const { read, changed } = await readBackOfAnEdit();
      let failRead: ((error: Error) => void) | undefined;
      read.mockImplementationOnce(() => new Promise((_resolve, reject) => (failRead = reject)));
      changed();
      await vi.waitFor(() => expect(failRead).toBeDefined());

      // The check of Accept brings the draft while the read is still under way.
      await fireEvent.click(screen.getByTestId('read-back-accept'));
      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes'),
      );
      failRead?.(new ClientError('network_offline'));
      await actSettled(read.mock.results.at(-1)?.value);

      // The draft on the page is newer than the read that failed: its failure says nothing of it.
      expect(screen.queryByTestId('decomposition-read-error')).toBeNull();
    });

    it('takes the failure of a read away once an act brought the draft after it', async () => {
      const { read, changed } = await readBackOfAnEdit();
      read.mockRejectedValueOnce(new ClientError('network_offline'));
      changed();
      await screen.findByTestId('decomposition-read-error');

      await fireEvent.click(screen.getByTestId('read-back-accept'));

      await vi.waitFor(() =>
        expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('every check passes'),
      );
      expect(screen.queryByTestId('decomposition-read-error')).toBeNull();
    });

    it('still gives the page to the error when the epic is gone', async () => {
      let deliver: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((callback) => {
        deliver = callback;
        return () => {};
      });
      const read = vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      render(EpicDecompositionView);
      await screen.findByTestId('plan-relay-auth-v2');
      read.mockRejectedValueOnce(new ClientError('epic_not_found'));

      deliver?.('epic.decomposition_changed', cutChangedOf('relay-hardening'));

      expect(await screen.findByTestId('decomposition-error')).toHaveTextContent(
        'There is no such epic',
      );
      expect(screen.queryByTestId('plan-relay-auth-v2')).toBeNull();
    });
  });

  describe('what a card and the head say', () => {
    it('shows the objective of each plan and the description of its workstream (WR2-007)', async () => {
      const served = cut();
      served.workstreams[1].description = 'the token work';
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(served);

      render(EpicDecompositionView);

      const objective = await screen.findByTestId('plan-objective-relay-auth-v2');
      expect(objective).toHaveTextContent('Objective');
      expect(objective).toHaveTextContent('a token exchange');
      expect(screen.getByTestId('workstream-about-WS-2')).toHaveTextContent('the token work');
      // A plan without an objective and a workstream without a description show no empty line.
      expect(screen.queryByTestId('plan-objective-relay-cursor-order')).toBeNull();
      expect(screen.queryByTestId('workstream-about-WS-1')).toBeNull();
    });

    it('names the epic by its title in the heading once it is read (WR2-098)', async () => {
      vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue({
        title: 'Relay hardening',
      } as Awaited<ReturnType<typeof apiClient.getEpicProcess>>);
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

      render(EpicDecompositionView);

      expect(await screen.findByTestId('decomposition-title')).toHaveTextContent(
        'Relay hardening · decomposition',
      );
    });

    it('says the reason of a failing check once, on the plan it concerns (WR2-311)', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

      render(EpicDecompositionView);
      const card = await screen.findByTestId('plan-relay-auth-v2');

      // The card names the other plan of the overlap, not itself.
      const reason = 'surface overlaps relay-cursor-order';
      expect(card.textContent?.split(reason)).toHaveLength(2);
      expect(screen.queryByTestId('plan-conflict-relay-auth-v2')).toBeNull();
      // Every failing check stands on a card: no banner repeats them.
      expect(screen.queryByTestId('conflict-banner')).toBeNull();
      // One mark: the state's dot with its word, no second icon that says the same.
      expect(card.querySelector('.status-label--danger')).not.toBeNull();
      expect(card.querySelector('.plan__status-icon')).toBeNull();
      expect(screen.getByTestId('decomposition-checks')).toHaveTextContent('1 check fails');
    });

    it('keeps the banner for a failing check that no card of the draft carries (WR2-311)', async () => {
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(
        cut({
          findings: [
            {
              severity: 'error',
              rule: 'claim_unplaced',
              affected_plans: [],
              message: 'the point "rotate the token" is placed nowhere',
            },
          ],
        }),
      );

      render(EpicDecompositionView);

      const banner = await screen.findByTestId('conflict-banner');
      expect(banner).toHaveTextContent('the point "rotate the token" is placed nowhere');
    });

    it.each([
      { locale: 'en', status: 'draft', word: 'draft' },
      { locale: 'de', status: 'draft', word: 'Entwurf' },
      { locale: 'de', status: 'read_back', word: 'Rückmeldung' },
      { locale: 'de', status: 'review', word: 'in Durchsicht' },
    ])('says the state $status in words in $locale (WR2-097)', async ({ locale, status, word }) => {
      messagesStore.set(loadMessages(locale));
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ status }));

      render(EpicDecompositionView);

      expect(await screen.findByTestId('decomposition-status')).toHaveTextContent(word);
      messagesStore.set(loadMessages('en'));
    });

    it.each([
      { locale: 'en', act: 'add-plan', question: 'What should the new plan do?' },
      { locale: 'de', act: 'add-plan', question: 'Was soll der neue Plan leisten?' },
      { locale: 'en', act: 'draft-again', question: 'What should change in the draft?' },
      { locale: 'de', act: 'draft-again', question: 'Was soll sich am Entwurf ändern?' },
    ])('asks "$question" for $act in $locale (WR2-099)', async ({ locale, act, question }) => {
      messagesStore.set(loadMessages(locale));
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());
      render(EpicDecompositionView);

      await fireEvent.click(await screen.findByTestId(act));

      const modal = screen.getByTestId('instruct-modal');
      expect(within(modal).getByRole('heading')).toHaveTextContent(question);
      expect(modal).not.toHaveTextContent('der neue Plan ändern');
      messagesStore.set(loadMessages('en'));
    });

    it('marks a plan the chat changed until the draft is committed', async () => {
      const served = cut({ findings: [] });
      served.workstreams[1].staged_plans[0].origin = { chat_id: 'C-0009', turn_id: 'T-0002' };
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(served);
      vi.spyOn(apiClient, 'checkDecomposition').mockResolvedValue(served);
      vi.spyOn(apiClient, 'commitDecomposition').mockResolvedValue({
        status: 'committed',
        ledger_revision: 4,
        launchable_plan_count: 2,
      });

      render(EpicDecompositionView);

      expect(await screen.findByTestId('plan-chat-changed-relay-auth-v2')).toHaveTextContent(
        'changed in the chat',
      );
      expect(screen.queryByTestId('plan-chat-changed-relay-cursor-order')).toBeNull();

      await fireEvent.click(screen.getByTestId('agree-commit'));

      await screen.findByTestId('decomposition-committed');
      expect(screen.queryByTestId('plan-chat-changed-relay-auth-v2')).toBeNull();
    });

    it('counts the replies that arrive while the draft’s chat is hidden on its act', async () => {
      let emit: (event: string, data: unknown) => void = () => {};
      localStorage.clear();
      window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
        emit = onEvent;
        return () => {};
      });
      vi.spyOn(apiClient, 'request').mockResolvedValue({
        id: 'C-0009',
        subject: { kind: 'epic', id: 'relay-hardening/decomposition' },
        role: { name: 'decompose', model: 'sonnet' },
        scope: 'draft',
        state: 'chat.turn',
        context: { knows: [], as_of: '2026-12-29T10:00:00Z' },
        turns: [],
        proposal: null,
        before: null,
      } as never);
      vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut({ findings: [] }));
      render(EpicDecompositionView);
      await fireEvent.click(await screen.findByTestId('decomposition-chat'));
      const column = await screen.findByTestId('side-column');
      await within(column).findByTestId('chat');
      await fireEvent.click(within(column).getByRole('button', { name: 'Hide the chat' }));
      await vi.waitFor(() => expect(screen.queryByTestId('side-column')).toBeNull());
      expect(within(screen.getByTestId('decomposition-chat')).queryByTestId('count-badge')).toBeNull();

      emit('chat.turn.completed', {
        chat_id: 'C-0009',
        turn_id: 'T-9002',
        kind: 'message',
        status: 'complete',
        untrusted: false,
        text: 'A reply that arrived meanwhile.',
      });

      const badge = await within(screen.getByTestId('decomposition-chat')).findByTestId(
        'count-badge',
      );
      expect(badge).toHaveTextContent('1 new reply');
    });
  });

  it('does not render an in-page back button (D3)', async () => {
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue(cut());

    render(EpicDecompositionView);
    await screen.findByTestId('decomposition-title');

    expect(screen.queryByTestId('decomposition-back')).not.toBeInTheDocument();
  });
});
