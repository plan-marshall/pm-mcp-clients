import { describe, it, expect, vi, beforeEach, afterEach, onTestFinished } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { get } from 'svelte/store';
import {
  apiClient,
  type DecisionEnvelope,
  type EpicResource,
  type ProcessTree,
  type ProjectOverviewResponse,
  type ReportItem,
  type ReportsPage,
  type StatusResponse,
  type EventStreamState,
} from '../api/client';
import { actFailureReason, ClientError, StorageUnavailableError } from '../api/errors';
import { stepOfState } from '../machineSteps';
import {
  addressOfState,
  adoptRouteFromLocation,
  checkUrlHashForCode,
  createDecisionAnnouncer,
  DECISION_BURST_MS,
  completedStepNumbers,
  handleRuntimeEvent,
  initRuntime,
  isRuntimeRecovering,
  leaveGoneObject,
  startRouteFor,
  navigateTo,
  openAttention,
  openEpicDecomposition,
  openEpicView,
  openPlanView,
  openProjectOnboarding,
  openRunningWork,
  openStartPage,
  openTaskLevel,
  closeTaskLevel,
  pairBrowser,
  pushRoute,
  RECONNECT_INTERVAL_MS,
  replaceDesignerProject,
  retryEventStream,
  retryRuntime,
  routeParamsOf,
  runtimeStore,
  RUNTIME_EVENT_NAMES,
  setChatOpen,
  setChatTurn,
  startOnboardingAuto,
  stopRuntimeRecovery,
  endPairing,
  ensureMachineSpeech,
  loadMachineSettings,
  storeCredential,
  loadOnboardingState,
  openMachineAspect,
  openMachineAspectAsked,
  selectObjectTab,
  selectPlanNode,
  stepOnboarding,
  updateMachineSetting,
  withdrawConsent,
  type AppRoute,
  type RevokedInfo,
  type RouteParams,
} from './runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { readRememberedPlace, writeRememberedPlace } from '../navigation/rememberedPlace';
import { formatAddress } from '../routes';
import {
  positionOfState,
  resetHistoryPosition,
  resetOpenedFromOutside,
} from '../navigation/history';
import { passesLeaveGuards, registerLeaveGuard } from '../forms';
import { IDENTITY_MARK_EVENTS, PROJECT_REFRESH_EVENTS } from './refreshEvents';
import { attentionStore, resetAttention } from './attention';
import { translate } from '../i18n';

const PAIRED_STATUS: StatusResponse = {
  status: 'ready',
  onboarded: true,
  machine: { name: 'mbp-oliver', onboarded: true },
};

/**
 * @param id the id of a decision of the plan `fix-relay`
 * @param members the members the event carries beside its address
 * @returns the payload the catalogue gives an event of that decision, with its envelope
 */
function decisionEvent(id: string, members: Record<string, unknown> = {}) {
  return {
    address: `fix-relay/${id}`,
    revision: 1,
    scope: { kind: 'plan', id: 'fix-relay', project_id: 'pm-mcp-clients' },
    ...members,
  };
}

/** A drain the operator asked for, as the catalogue's `runtime.draining` carries it. */
const DRAINING = {
  asked_by: 'operator',
  withdrawable: true,
  then: 'exit',
  deadline_at: '2026-10-14T14:12:00Z',
};

/** The envelope's scope of an event of the machine itself. */
const MACHINE_SCOPE = { kind: 'machine', id: null, project_id: null };

/** A setting of the machine that another client changed. */
const MACHINE_SETTING_CHANGED = {
  scope: MACHINE_SCOPE,
  level: 'machine',
  keys: ['documents_mode'],
  revision: 6,
  channel: 'cli',
};

const EMPTY_REPORTS: ReportsPage = {
  items: [],
  unread_count: 0,
  has_older: false,
  older_count: 0,
};

/**
 * The pairing lifecycle and the connection state: a paired browser never redeems a code again,
 * and a recovered connection clears the offline state.
 */
describe('the runtime store', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/pair');
    runtimeStore.set(makeRuntimeState());
  });

  afterEach(() => {
    // A failed start leaves the store retrying; no retry outlives its test.
    stopRuntimeRecovery();
    vi.useRealTimers();
  });

  it('does not redeem from an already paired browser', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_still_valid');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    const pair = vi.spyOn(apiClient, 'pair');

    // Act
    const redeemed = await checkUrlHashForCode();

    // Assert: the probe keeps the pairing and drops the single-use code without consuming it.
    expect(redeemed).toBe(false);
    expect(pair).not.toHaveBeenCalled();
    expect(window.location.hash).toBe('');
  });

  it('gives the entry its position with the mark when the code leaves an address that is no page', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_still_valid');
    window.history.replaceState(null, '', '/no/such/page#code=KXQB-MRTN');
    resetHistoryPosition();
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);

    await checkUrlHashForCode();

    expect(`${window.location.pathname}${window.location.hash}`).toBe('/no/such/page');
    expect(window.history.state).toMatchObject({ path: '/no/such/page', pmApp: true });
    expect(positionOfState()).toBe(0);
  });

  it('redeems a code once that the start and the change of the address both see', async () => {
    // Arrange: a runtime that takes a code once, as the real one does
    window.history.replaceState(null, '', '/#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    const pair = vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
    pair.mockImplementationOnce(async () => {
      await Promise.resolve();
      localStorage.setItem('pm_device_secret', 'pmw_fresh');
      return { device_secret: 'pmw_fresh', device_id: 'dev-2', label: 'Firefox' };
    });

    // Act: the event of the address change arrives while the start redeems the code
    const started = initRuntime();
    const changed = checkUrlHashForCode();
    await Promise.all([started, changed]);

    // Assert
    expect(pair).toHaveBeenCalledOnce();
    expect(get(runtimeStore).isPaired).toBe(true);
    expect(get(runtimeStore).pairingFailed).toBeFalsy();
  });

  it('redeems the code when the stored secret is no longer accepted', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_revoked');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new Error('unauthorized'))
      .mockResolvedValue(PAIRED_STATUS);
    const pair = vi.spyOn(apiClient, 'pair').mockResolvedValue({
      device_secret: 'pmw_fresh',
      device_id: 'dev-2',
      label: 'Firefox',
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });

    // Act
    const redeemed = await checkUrlHashForCode();

    // Assert
    expect(redeemed).toBe(true);
    expect(pair).toHaveBeenCalledWith('KXQB-MRTN');
  });

  it('keeps the fragment when the machine cannot be reached', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new Error('network_offline'));
    const pair = vi.spyOn(apiClient, 'pair');

    // Act
    const redeemed = await checkUrlHashForCode();

    // Assert: nothing is consumed, and the fragment is kept for a later retry.
    expect(redeemed).toBe(false);
    expect(pair).not.toHaveBeenCalled();
    expect(window.location.hash).toBe('#code=KXQB-MRTN');
    expect(get(runtimeStore).isOffline).toBe(true);
  });

  it('keeps the addressed route and the stored pairing when the status read fails', async () => {
    // Arrange: the browser is paired and an address names a plan, but the machine is unreachable.
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');
    window.history.replaceState(null, '', '/plans/fix-relay');
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

    // Act
    await initRuntime();

    // Assert: the view the address names is the one that draws the failed load, not the pair page.
    const state = get(runtimeStore);
    expect(state.isInitialized).toBe(true);
    expect(state.isPaired).toBe(true);
    expect(state.isOffline).toBe(true);
    expect(state.deviceLabel).toBe('Firefox on mbp-oliver');
    expect(state.currentRoute).toBe('plan');
    expect(state.selectedPlanId).toBe('fix-relay');
  });

  it('keeps the previous route when a failed status read addresses the pairing page', async () => {
    // Arrange: the address names the pairing page, which is not a view to land on.
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState(null, '', '/pair');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'overview' }));
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).currentRoute).toBe('overview');
    expect(get(runtimeStore).isPaired).toBe(true);
  });

  it('clears the offline state when the connection returns', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(makeRuntimeState({ isOffline: true }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).isOffline).toBe(false);
  });

  it('shows the draining lifecycle the status reports', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_count: 2,
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).isDraining).toBe(true);
    // The status names who asked in words of its own; only the event names a value of the catalogue.
    expect(get(runtimeStore).drainInfo?.askedBy).toBeUndefined();
    expect(get(runtimeStore).drainInfo?.count).toBe(2);
  });

  it('applies the draining lifecycle fields when pairing', async () => {
    // Arrange
    vi.spyOn(apiClient, 'pair').mockImplementation(async () => {
      localStorage.setItem('pm_device_secret', 'pmw_fresh');
      return {
        device_secret: 'pmw_fresh',
        device_id: 'dev-2',
        label: 'Firefox',
      };
    });
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_count: 2,
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await pairBrowser('KXQB-MRTN');

    // Assert: lifecycle fields are preserved in the store upon pairing
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).drainInfo).toEqual({
      count: 2,
      items: undefined,
    });
  });

  it('preserves the drain count when status reports empty items array beside a positive count', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_count: 3,
      drain_remaining_items: [],
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert: count is preserved from drain_remaining_count rather than collapsed to empty list length
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).drainInfo?.count).toBe(3);
  });

  it('shows the stopped lifecycle the status reports', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(
      makeRuntimeState({ isDraining: true, drainInfo: { askedBy: 'operator', count: 2 } }),
    );
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'stopped',
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).isStopped).toBe(true);
    expect(get(runtimeStore).isDraining).toBe(false);
  });

  it('clears the stopped flag when the status reports running', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(makeRuntimeState({ isStopped: true }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'running',
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).isStopped).toBe(false);
  });

  it('clears the stopped flag when a drain event arrives', () => {
    // Arrange
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));
    runtimeStore.set(makeRuntimeState({ isStopped: true }));

    // Act
    handleRuntimeEvent('runtime.draining', DRAINING);

    // Assert
    expect(get(runtimeStore)).toMatchObject({ isStopped: false, isDraining: true });
  });

  it('finds who asked for a drain in the event, and what it waits for in the status', async () => {
    // Arrange: the event says who asked; only the status resource names what still runs
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      drain_remaining_count: 2,
      drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
    });

    // Act
    handleRuntimeEvent('runtime.draining', DRAINING);

    // Assert
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).drainInfo?.askedBy).toBe('operator');
    await vi.waitFor(() =>
      expect(get(runtimeStore).drainInfo).toEqual({
        askedBy: 'operator',
        count: 2,
        items: ['execute task of fix-relay', 'build of fix-relay'],
        after: 'exit',
      }),
    );
  });

  it('reads no other spelling of what the drain event carries', async () => {
    // Arrange
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValue(new ClientError('network_offline'));

    // Act: members the catalogue does not have
    handleRuntimeEvent('runtime.draining', {
      who: 'the console',
      draining_by: 'the console',
      count: 9,
      remaining_count: 9,
      remaining_work_count: 9,
      remaining_items: ['build of fix-relay'],
      items: ['build of fix-relay'],
    });
    await vi.waitFor(() => expect(status).toHaveBeenCalled());

    // Assert
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).drainInfo?.askedBy).toBeUndefined();
    expect(get(runtimeStore).drainInfo?.count).toBeUndefined();
    expect(get(runtimeStore).drainInfo?.items).toBeUndefined();
  });

  it('takes no asker of a drain that the catalogue does not have', () => {
    // Arrange
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

    // Act
    handleRuntimeEvent('runtime.draining', { ...DRAINING, asked_by: 'somebody' });

    // Assert
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).drainInfo?.askedBy).toBeUndefined();
  });

  it('drops the status a drain event asked for when the drain was withdrawn meanwhile', async () => {
    // Arrange: the read of the drain answers after the withdrawal
    let answer: (status: StatusResponse) => void = () => {};
    vi.spyOn(apiClient, 'getStatus').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    handleRuntimeEvent('runtime.draining', DRAINING);

    // Act
    handleRuntimeEvent('runtime.drain_withdrawn', {});
    answer({ ...PAIRED_STATUS, lifecycle_state: 'draining', drain_remaining_count: 2 });
    await Promise.resolve();
    await Promise.resolve();

    // Assert
    expect(get(runtimeStore)).toMatchObject({ isDraining: false, drainInfo: null });
  });

  it('marks the runtime stopped when a stop that exits arrives', () => {
    // Arrange
    runtimeStore.set(
      makeRuntimeState({ isDraining: true, drainInfo: { askedBy: 'operator', count: 1 } }),
    );

    // Act
    handleRuntimeEvent('runtime.stopping', { then: 'exit' });

    // Assert
    expect(get(runtimeStore)).toMatchObject({ isDraining: false, isStopped: true });
  });

  it('never shows the stopped page for a restart', () => {
    // Arrange
    runtimeStore.set(
      makeRuntimeState({ isDraining: true, drainInfo: { askedBy: 'operator', count: 1 } }),
    );

    // Act
    handleRuntimeEvent('runtime.stopping', { then: 'restart' });

    // Assert
    expect(get(runtimeStore)).toMatchObject({
      isDraining: false,
      drainInfo: null,
      isStopped: false,
    });
  });

  it.each([
    ['a drain', 'runtime.draining', DRAINING],
    ['a restart', 'runtime.stopping', { then: 'restart' }],
  ])('takes the runtime for running again once %s shows it', (_case, event, payload) => {
    // Arrange
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));
    runtimeStore.set(makeRuntimeState({ isStopped: true }));

    // Act
    handleRuntimeEvent(event, payload);

    // Assert
    expect(get(runtimeStore).isStopped).toBe(false);
  });

  it('clears the drain info when the status is not draining', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(
      makeRuntimeState({ isDraining: true, drainInfo: { askedBy: 'operator', count: 2 } }),
    );
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'running',
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).isDraining).toBe(false);
    expect(get(runtimeStore).drainInfo).toBeNull();
  });

  it('does not open a start page while the browser is unpaired', async () => {
    // Arrange
    const projects = vi.spyOn(apiClient, 'getProjects');
    runtimeStore.set(makeRuntimeState({ isPaired: false, currentRoute: 'pair' }));

    // Act
    await openStartPage();

    // Assert
    expect(projects).not.toHaveBeenCalled();
    expect(get(runtimeStore).currentRoute).toBe('pair');
  });

  it('leaves the address bar alone when the start page is already shown', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState(null, '', '/?lens=waits');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'inbox', isPaired: true, isOnboarded: true }),
    );
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    const push = vi.spyOn(window.history, 'pushState');

    // Act
    await openStartPage();

    // Assert: the target is the current route, so no duplicate history entry is pushed.
    expect(window.location.pathname).toBe('/');
    expect(get(runtimeStore).currentRoute).toBe('inbox');
    expect(push).not.toHaveBeenCalled();
  });

  it('replaces the designer project in the store and the address bar', () => {
    // Arrange
    window.history.replaceState(null, '', '/projects');

    // Act
    replaceDesignerProject('pm-mcp-clients');

    // Assert: the query names the project, and the entry is replaced rather than pushed.
    expect(get(runtimeStore).designerProjectId).toBe('pm-mcp-clients');
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=pm-mcp-clients',
    );
    expect(window.history).toHaveLength(1);
  });

  it('writes a plain designer path for machine scope', () => {
    // Arrange
    window.history.replaceState(null, '', '/designer?project=pm-mcp-clients');

    // Act
    replaceDesignerProject(null);

    // Assert
    expect(get(runtimeStore).designerProjectId).toBeNull();
    expect(window.location.pathname + window.location.search).toBe('/designer');
  });

  it('adopts the decision the address names', () => {
    // Arrange: the palette opens a decision through this route, so a reload or a shared link must
    // land on the same decision.
    window.history.replaceState(null, '', '/decisions?decision=dec-101');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'overview', selectedDecisionId: null }));

    // Act
    const route = adoptRouteFromLocation();

    // Assert
    expect(route).toBe('decisions');
    expect(get(runtimeStore).selectedDecisionId).toBe('dec-101');
  });

  it('lands by the rule alone when localStorage holds a stale start route', async () => {
    // Arrange: a stale start route in localStorage must be ignored.
    const staleStartRouteKey = ['pm', 'start', 'route'].join('_');
    localStorage.setItem(staleStartRouteKey, 'projects');

    // Act & Assert 1: without a remembered place the start rule opens what waits, despite the key
    expect(startRouteFor(null, true, {}, { workRunning: true }, false)).toBe('inbox');

    // Act & Assert 2: a fresh paired browser lands on the list of what waits by the rule
    vi.spyOn(apiClient, 'pair').mockImplementation(async () => {
      localStorage.setItem('pm_device_secret', 'pmw_fresh');
      return {
        device_secret: 'pmw_fresh',
        device_id: 'dev-1',
        label: 'Chrome',
      };
    });
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      projects: [
        {
          project_id: 'p-1',
          display_name: 'Project 1',
          active_plans_count: 1,
          active_epics_count: 0,
          needs_operator_count: 0,
          setup_needs_operator: false,
        },
      ],
    });
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    await pairBrowser('KXQB-MRTN');
    expect(get(runtimeStore).currentRoute).toBe('inbox');

    // Act & Assert 3: the brand click opens what waits when no work runs, despite the stale key
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    localStorage.setItem(staleStartRouteKey, 'overview');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'overview', isPaired: true, isOnboarded: true }),
    );
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });

    await openStartPage();
    expect(get(runtimeStore).currentRoute).toBe('inbox');
  });
});

/**
 * The remembered place at the two entry points: a mark-less load is filled by a replace, a click
 * on Running work by a push, and neither a marked reload nor `/?lens=waits` is filled at all.
 */
describe('the remembered place at the start', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.restoreAllMocks();
    // Each case is another load of the app: the start mark is read once per load.
    resetOpenedFromOutside();
    runtimeStore.set(makeRuntimeState({ isInitialized: false, isOnboarded: false }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
      projects: [
        {
          project_id: 'p-1',
          display_name: 'Project 1',
          active_plans_count: 1,
          active_epics_count: 0,
          needs_operator_count: 0,
          setup_needs_operator: false,
        },
      ],
    });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    writeRememberedPlace({ project: 'p-1', planId: 'fix-relay' });
  });

  afterEach(() => {
    stopRuntimeRecovery();
  });

  it('fills a mark-less load at /overview from the place, by a replace', async () => {
    // Arrange: a typed address carries no mark of the app.
    window.history.replaceState(null, '', '/overview');
    const replace = vi.spyOn(window.history, 'replaceState');
    const push = vi.spyOn(window.history, 'pushState');

    // Act
    await initRuntime();

    // Assert: the remembered plan opens, and the entry is replaced rather than pushed.
    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(get(runtimeStore).selectedPlanId).toBe('fix-relay');
    expect(replace).toHaveBeenCalled();
    expect(push).not.toHaveBeenCalled();
  });

  it('leaves a marked reload where it is', async () => {
    // Arrange: an entry the app wrote carries its mark.
    window.history.replaceState({ path: '/overview', pmApp: true }, '', '/overview');

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).currentRoute).toBe('overview');
    expect(get(runtimeStore).selectedPlanId).toBeNull();
  });

  it('never fills the lens of what waits', async () => {
    // Arrange: `/?lens=waits` names its lens, so it is a full address.
    window.history.replaceState(null, '', '/?lens=waits');

    // Act
    await initRuntime();

    // Assert
    expect(get(runtimeStore).selectedPlanId).toBeNull();
    expect(window.location.pathname).toBe('/');
  });

  it('fills a mark-less load at the start page from the place, by a replace', async () => {
    // Arrange: a typed `/` carries no mark of the app, and a place was left.
    window.history.replaceState(null, '', '/');
    const replace = vi.spyOn(window.history, 'replaceState');

    // Act
    await initRuntime();

    // Assert: the remembered plan opens, and the entry is replaced rather than pushed.
    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(get(runtimeStore).selectedPlanId).toBe('fix-relay');
    expect(replace).toHaveBeenCalled();
  });

  it.each([
    ['plan', { planId: 'fix-relay' }, 'getPlanProcess'],
    ['epic', { epicId: 'relay-hardening' }, 'getEpicResource'],
  ] as const)(
    'opens the project without a message when the remembered %s is gone, and forgets it',
    async (_kind, object, read) => {
      writeRememberedPlace({ project: 'p-1', ...object });
      window.history.replaceState(null, '', '/');
      vi.spyOn(apiClient, read).mockRejectedValue(
        Object.assign(new Error('scope_not_found'), { status: 404 }),
      );

      await initRuntime();

      expect(window.location.pathname + window.location.search).toBe('/overview?project=p-1');
      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'overview',
        lensProject: 'p-1',
        selectedPlanId: null,
        selectedEpicId: null,
      });
      expect(readRememberedPlace()).toEqual({ project: 'p-1', group: 'plan' });
    },
  );

  it.each([
    ['plan', { planId: 'fix-relay' }, 'getPlanProcess', { ended: { outcome: 'merged' } }],
    ['epic', { epicId: 'relay-hardening' }, 'getEpicResource', { terminal_reason: 'completed' }],
  ] as const)(
    'opens the project of a remembered %s that has ended',
    async (_kind, object, read, answer) => {
      writeRememberedPlace({ project: 'p-1', ...object });
      window.history.replaceState(null, '', '/');
      vi.spyOn(apiClient, read).mockResolvedValue(answer as never);

      await initRuntime();

      expect(window.location.pathname + window.location.search).toBe('/overview?project=p-1');
    },
  );

  it.each([
    ['plan', { planId: 'fix-relay' }, 'getPlanProcess', { ended: { outcome: 'merged' } }],
    ['epic', { epicId: 'relay-hardening' }, 'getEpicResource', { terminal_reason: 'completed' }],
  ] as const)(
    'opens the plan another tab remembered while the remembered %s was read, whatever that read says',
    async (_kind, object, read, answer) => {
      writeRememberedPlace({ project: 'p-1', ...object });
      window.history.replaceState(null, '', '/');
      vi.spyOn(apiClient, read).mockImplementation((() => {
        // Another tab of this browser opens a plan that runs, while this read is in flight.
        writeRememberedPlace({ project: 'p-1', planId: 'add-login' });
        return Promise.resolve(answer);
      }) as never);

      await initRuntime();

      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'plan',
        selectedPlanId: 'add-login',
      });
      expect(window.location.pathname).toBe('/plans/add-login');
    },
  );

  it('keeps the plan another tab remembered while the read of a plan that is gone failed', async () => {
    window.history.replaceState(null, '', '/');
    vi.spyOn(apiClient, 'getPlanProcess').mockImplementation(() => {
      writeRememberedPlace({ project: 'p-1', planId: 'add-login' });
      return Promise.reject(Object.assign(new Error('scope_not_found'), { status: 404 }));
    });

    await initRuntime();

    expect(readRememberedPlace()).toMatchObject({ project: 'p-1', planId: 'add-login' });
    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'plan', selectedPlanId: 'add-login' });
  });

  it('asks for no remembered object where the address names its own page', async () => {
    window.history.replaceState(null, '', '/reports');
    const plan = vi.spyOn(apiClient, 'getPlanProcess');

    await initRuntime();

    expect(get(runtimeStore).currentRoute).toBe('reports');
    expect(plan).not.toHaveBeenCalled();
  });

  it('shows Running work at once, before the projects were read', async () => {
    window.history.replaceState({ path: '/reports', pmApp: true }, '', '/reports');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'reports' }));
    let answer: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => {
        answer = resolve;
      }),
    );

    const opened = openRunningWork();

    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'overview', lensProject: 'p-1' });
    expect(window.location.search).toBe('?project=p-1');

    // The remembered project runs nothing any more: the list of projects takes the place, and Back
    // returns to the page the person came from, not to the place that fell away.
    const entries = window.history.length;
    answer({ projects: [{ project_id: 'p-1', active_plans_count: 0 }] } as never);
    await opened;
    expect(get(runtimeStore).currentRoute).toBe('projects');
    expect(window.location.pathname).toBe('/projects');
    expect(window.history).toHaveLength(entries);
  });

  it('keeps the project a person selected in Running work while the projects were being read', async () => {
    window.history.replaceState({ path: '/reports', pmApp: true }, '', '/reports');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'reports' }));
    let answer: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => (answer = resolve)),
    );
    const opened = openRunningWork();

    // The lens writes the selection itself: the store and the address, and no navigation.
    runtimeStore.update((s) => ({ ...s, lensProject: 'p-2' }));
    window.history.replaceState(window.history.state, '', '/overview?project=p-2');
    answer({ projects: [{ project_id: 'p-1', active_plans_count: 0 }] } as never);
    await opened;

    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'overview', lensProject: 'p-2' });
    expect(window.location.search).toBe('?project=p-2');
  });

  it('keeps the ended work a person opened in the same project meanwhile', async () => {
    window.history.replaceState({ path: '/reports', pmApp: true }, '', '/reports');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'reports' }));
    let answer: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => (answer = resolve)),
    );
    const opened = openRunningWork();

    runtimeStore.update((s) => ({ ...s, lensMode: 'ended' }));
    answer({ projects: [{ project_id: 'p-1', active_plans_count: 0 }] } as never);
    await opened;

    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'overview', lensProject: 'p-1' });
  });

  it('leaves the destination a person picked while Running work was being read', async () => {
    // Arrange: the summary read is held open while the person taps What waits.
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState({ path: '/', pmApp: true }, '', '/');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'inbox', isPaired: true, isOnboarded: true }),
    );
    let release: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockImplementation(
      () =>
        new Promise<ProjectOverviewResponse>((resolve) => {
          release = resolve;
        }),
    );

    // Act
    const pending = openRunningWork();
    openAttention();
    release({ projects: [] });
    await pending;

    // Assert: the earlier answer does not move the person back.
    expect(get(runtimeStore).currentRoute).toBe('inbox');
  });

  it('lets the start page win when Running work began first', async () => {
    // Arrange: both reads are held open, and Running work's answer arrives first.
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState({ path: '/reports', pmApp: true }, '', '/reports');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'reports', isPaired: true, isOnboarded: true }),
    );
    const resolvers: Array<(value: ProjectOverviewResponse) => void> = [];
    vi.spyOn(apiClient, 'getProjects').mockImplementation(
      () =>
        new Promise<ProjectOverviewResponse>((resolve) => {
          resolvers.push(resolve);
        }),
    );

    // Act: Running work begins first, the start page second.
    const running = openRunningWork();
    const start = openStartPage();
    resolvers[0]?.({ projects: [] });
    await running;
    resolvers[1]?.({ projects: [] });
    await start;

    // Assert: the later choice is where the person stands.
    expect(get(runtimeStore).currentRoute).toBe('inbox');
  });

  it('opens the list of what waits from the rail with its own lens', () => {
    // Arrange: a paired browser that is already somewhere else.
    window.history.replaceState({ path: '/reports', pmApp: true }, '', '/reports');
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'reports', isPaired: true, isOnboarded: true }),
    );

    // Act
    openAttention();

    // Assert: the pushed entry names the lens, so a reload of it stays on the list.
    expect(get(runtimeStore).currentRoute).toBe('inbox');
    expect(window.location.pathname).toBe('/');
    expect(window.location.search).toBe('?lens=waits');
  });

  it('pushes the filled lens from a click on Running work', async () => {
    // Arrange
    window.history.replaceState({ path: '/overview', pmApp: true }, '', '/overview');
    const push = vi.spyOn(window.history, 'pushState');

    // Act
    await openRunningWork();

    // Assert: the lens opens in running work, scoped to the remembered project, by a push.
    expect(window.location.pathname).toBe('/overview');
    expect(window.location.search).toBe('?project=p-1');
    expect(push).toHaveBeenCalledWith(
      expect.objectContaining({ pmApp: true, path: '/overview?project=p-1' }),
      '',
      '/overview?project=p-1',
    );
  });

  it('keeps a destination opened while the projects are read over Running work', async () => {
    // Arrange: the projects read does not answer at once.
    let answerProjects: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => {
        answerProjects = resolve;
      }),
    );
    window.history.replaceState({ path: '/overview', pmApp: true }, '', '/overview');

    // Act: Running work is asked for, and another destination opens before the read answers.
    const running = openRunningWork();
    navigateTo('reports');
    answerProjects({ projects: [] });
    await running;

    // Assert: the newer destination stands; the late Running work navigation was dropped.
    expect(get(runtimeStore).currentRoute).toBe('reports');
    expect(window.location.pathname).toBe('/reports');
  });

  it('keeps a return navigation that lands on the address Running work started from', async () => {
    // Arrange: the projects read does not answer at once.
    let answerProjects: (value: ProjectOverviewResponse) => void = () => {};
    vi.spyOn(apiClient, 'getProjects').mockReturnValue(
      new Promise<ProjectOverviewResponse>((resolve) => {
        answerProjects = resolve;
      }),
    );
    window.history.replaceState({ path: '/overview', pmApp: true }, '', '/overview');

    // Act: Running work is asked for, another destination opens, and Back returns to the entry
    // Running work started from — the same address, but a newer navigation.
    const running = openRunningWork();
    navigateTo('reports');
    window.history.replaceState({ path: '/overview', pmApp: true }, '', '/overview');
    adoptRouteFromLocation();
    answerProjects({ projects: [] });
    await running;

    // Assert: the return navigation stands; Running work did not push the remembered project.
    expect(get(runtimeStore).currentRoute).toBe('overview');
    expect(get(runtimeStore).lensProject).toBeNull();
  });
});

/** An address that is not one of the app's (`entry.adoc#unknown-address`). */
describe('an address that leads nowhere', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.restoreAllMocks();
    resetOpenedFromOutside();
    window.history.replaceState(null, '', '/no/such/page?x=1');
    runtimeStore.set(makeRuntimeState({ isInitialized: false, currentRoute: 'pair' }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  afterEach(() => {
    stopRuntimeRecovery();
  });

  it('is a page of its own at the start, and stays in the address bar', async () => {
    adoptRouteFromLocation();
    await initRuntime();

    expect(get(runtimeStore).currentRoute).toBe('nowhere');
    expect(window.location.pathname + window.location.search).toBe('/no/such/page?x=1');
  });

  it('stays that page when the machine cannot be reached', async () => {
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

    adoptRouteFromLocation();
    await initRuntime();

    expect(get(runtimeStore)).toMatchObject({ currentRoute: 'nowhere', isOffline: true });
  });

  it('gives way to the onboarding on a machine that is not set up, and to the page of an ended pairing', async () => {
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ status: 'ready', onboarded: false });
    adoptRouteFromLocation();
    await initRuntime();
    expect(get(runtimeStore).currentRoute).toBe('onboarding');

    localStorage.removeItem('pm_device_secret');
    window.history.replaceState(null, '', '/no/such/page');
    adoptRouteFromLocation();
    await initRuntime();
    expect(get(runtimeStore).currentRoute).toBe('revoked');
  });

  it('comes back with the browser’s back', () => {
    adoptRouteFromLocation();
    openAttention();
    expect(get(runtimeStore).currentRoute).toBe('inbox');

    window.history.replaceState(null, '', '/no/such/page');
    adoptRouteFromLocation();
    expect(get(runtimeStore).currentRoute).toBe('nowhere');
  });
});

/** An object that is gone while it is shown (`navigation.adoc#missing`). */
describe('leaving an object that is gone', () => {
  it('replaces its address by Running work of its project, and says so in one line', () => {
    window.history.pushState({ path: '/plans/fix-relay', pmApp: true }, '', '/plans/fix-relay');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'plan', selectedPlanId: 'fix-relay' }));
    const entries = window.history.length;

    writeRememberedPlace({ project: 'pm-mcp-clients', planId: 'fix-relay' });

    leaveGoneObject(
      { kind: 'plan', id: 'fix-relay', name: 'Fix Relay Transport' },
      'pm-mcp-clients',
    );

    expect(window.location.pathname + window.location.search).toBe(
      '/overview?project=pm-mcp-clients',
    );
    expect(window.history).toHaveLength(entries);
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'overview',
      lensProject: 'pm-mcp-clients',
      goneNotice: 'Fix Relay Transport no longer exists.',
      quietNavigationNotice: 'Fix Relay Transport no longer exists.',
    });

    expect(readRememberedPlace()).toEqual({ project: 'pm-mcp-clients', group: 'plan' });

    // The line belongs to the page it was said on.
    navigateTo('reports');
    expect(get(runtimeStore).goneNotice).toBeNull();
  });

  it.each([
    ['another plan', { planId: 'add-login' }],
    ['an epic', { epicId: 'relay-hardening' }],
  ] as const)(
    'keeps %s another tab remembered meanwhile: only the object that is gone is forgotten',
    (_what, remembered) => {
      runtimeStore.set(makeRuntimeState({ currentRoute: 'plan', selectedPlanId: 'fix-relay' }));
      writeRememberedPlace({ project: 'pm-mcp-clients', ...remembered });

      leaveGoneObject(
        { kind: 'plan', id: 'fix-relay', name: 'Fix Relay Transport' },
        'pm-mcp-clients',
      );

      expect(readRememberedPlace()).toMatchObject({ project: 'pm-mcp-clients', ...remembered });
      expect(get(runtimeStore).goneNotice).toBe('Fix Relay Transport no longer exists.');
    },
  );

  it('forgets an epic that is gone, and keeps the grouping it was found by', () => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'epic', selectedEpicId: 'relay-hardening' }));
    writeRememberedPlace({ project: 'pm-mcp-clients', group: 'epic', epicId: 'relay-hardening' });

    leaveGoneObject(
      { kind: 'epic', id: 'relay-hardening', name: 'Relay hardening' },
      'pm-mcp-clients',
    );

    expect(readRememberedPlace()).toEqual({ project: 'pm-mcp-clients', group: 'epic' });
  });
});

/**
 * The address feeds every view: each one reads the selection its own address names, and an old
 * address of a moved view is replaced by the scheme's address when it is opened.
 */
describe('the address feeds the views', () => {
  beforeEach(() => {
    localStorage.clear();
    runtimeStore.set(makeRuntimeState({ isInitialized: true, isPaired: true, isOnboarded: true }));
  });

  it('gives one decision its selection from its own path', () => {
    window.history.replaceState(null, '', '/decisions/Q-007');

    expect(adoptRouteFromLocation()).toBe('decision');
    expect(get(runtimeStore).selectedDecisionId).toBe('Q-007');
  });

  it('gives one report its selection, and the view resolves its plan', () => {
    window.history.replaceState(null, '', '/reports/r-42');

    expect(adoptRouteFromLocation()).toBe('report');
    expect(get(runtimeStore).selectedReportId).toBe('r-42');
  });

  it('gives the project page its project', () => {
    window.history.replaceState(null, '', '/projects/pm-mcp-clients');

    expect(adoptRouteFromLocation()).toBe('project');
    expect(get(runtimeStore).selectedProjectId).toBe('pm-mcp-clients');
  });

  it('gives a task its plan and its task', () => {
    window.history.replaceState(null, '', '/plans/fix-relay/tasks/TASK-4');

    expect(adoptRouteFromLocation()).toBe('task');
    expect(get(runtimeStore).selectedPlanId).toBe('fix-relay');
    expect(get(runtimeStore).selectedTaskId).toBe('TASK-4');
  });

  it('gives the overview its scope, grouping and mode from the query', () => {
    window.history.replaceState(null, '', '/overview?project=p-1&group=epic&mode=ended');

    expect(adoptRouteFromLocation()).toBe('overview');
    expect(get(runtimeStore).selectedProjectId).toBe('p-1');
    expect(get(runtimeStore).lensGroup).toBe('epic');
    expect(get(runtimeStore).lensMode).toBe('ended');
  });

  it('gives the plan its tab, node, file and chat from the query', () => {
    window.history.replaceState(null, '', '/plans/fix-relay?tab=changes&file=pm-relay/pom.xml');

    expect(adoptRouteFromLocation()).toBe('plan');
    expect(get(runtimeStore).objectTab).toBe('changes');
    expect(get(runtimeStore).changeFile).toBe('pm-relay/pom.xml');
    expect(get(runtimeStore).phaseNode).toBeNull();

    window.history.replaceState(null, '', '/plans/fix-relay?node=execute/land&chat=open');
    adoptRouteFromLocation();
    expect(get(runtimeStore).phaseNode).toBe('execute/land');
    expect(get(runtimeStore).chatOpen).toBe(true);
  });
});

/**
 * The recovery after a failed start: the store owns the retry of the initialization, not the page
 * of the lost connection, so a request that clears the offline state before the first retry does
 * not leave a runtime whose state was never loaded. A retry that lands late never takes the person
 * back from a route they moved to while it waited.
 */
describe('the recovery of a failed start', () => {
  /**
   * A deferred answer to the status read, so the test can act while the initialization waits.
   *
   * @returns the pending answer with the hands that settle it
   */
  function deferredStatus(): {
    promise: Promise<StatusResponse>;
    resolve: (status: StatusResponse) => void;
    reject: (err: Error) => void;
  } {
    let resolve!: (status: StatusResponse) => void;
    let reject!: (err: Error) => void;
    const promise = new Promise<StatusResponse>((res, rej) => {
      resolve = res;
      reject = rej;
    });
    return { promise, resolve, reject };
  }

  /**
   * Stubs the reads a successful initialization makes after the status.
   *
   * @returns the spy on the event stream's subscription, which only a successful start opens
   */
  function stubLoadedRuntime() {
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    return vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  }

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/plans/fix-relay');
    runtimeStore.set(makeRuntimeState({ isInitialized: false, isOnboarded: false }));
  });

  afterEach(() => {
    stopRuntimeRecovery();
    vi.useRealTimers();
  });

  it('completes the initialization although a probe cleared the offline state before the first retry', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValue(PAIRED_STATUS);
    const subscribe = stubLoadedRuntime();

    await initRuntime();
    expect(get(runtimeStore).isOffline).toBe(true);
    expect(isRuntimeRecovering()).toBe(true);

    // The connection probe reaches the runtime first and clears the offline state, as any
    // successful request does; the page of the lost connection and its timer go with it.
    runtimeStore.update((s) => ({ ...s, isOffline: false }));
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);

    await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(1));
    expect(status).toHaveBeenCalledTimes(2);
    expect(get(runtimeStore).isOnboarded).toBe(true);
    expect(get(runtimeStore).machineName).toBe('mbp-oliver');
    expect(isRuntimeRecovering()).toBe(false);
  });

  it('knows what the first call asks although the start could not read the runtime', async () => {
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');
    vi.spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValue(PAIRED_STATUS);
    stubLoadedRuntime();

    await initRuntime();

    expect(get(runtimeStore)).toMatchObject({
      isOffline: true,
      statusOwed: true,
      firstCall: { theme: true, language: true },
    });

    await initRuntime();

    expect(get(runtimeStore)).toMatchObject({ isOffline: false, statusOwed: false });
  });

  it('owes no status after a failed retry of a runtime that was read before', async () => {
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

    await initRuntime();

    expect(get(runtimeStore)).toMatchObject({ isOffline: true, statusOwed: false });
  });

  it('stops retrying after the first successful initialization', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValue(PAIRED_STATUS);
    const subscribe = stubLoadedRuntime();

    await initRuntime();
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);
    await vi.waitFor(() => expect(subscribe).toHaveBeenCalledTimes(1));
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS * 3);

    expect(status).toHaveBeenCalledTimes(2);
    expect(isRuntimeRecovering()).toBe(false);
  });

  it('keeps retrying while the runtime stays unreachable', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValue(new ClientError('network_offline'));

    await initRuntime();
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS * 2);

    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(3));
    expect(isRuntimeRecovering()).toBe(true);
  });

  it('stops retrying on teardown', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValue(new ClientError('network_offline'));

    await initRuntime();
    stopRuntimeRecovery();
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS * 2);

    expect(status).toHaveBeenCalledTimes(1);
    expect(isRuntimeRecovering()).toBe(false);
  });

  it('starts no retry after a successful start', async () => {
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    stubLoadedRuntime();

    await initRuntime();

    expect(isRuntimeRecovering()).toBe(false);
  });

  it('opens the route its start read when the person stayed', async () => {
    runtimeStore.set(makeRuntimeState({ isInitialized: true, currentRoute: 'plan' }));
    const answer = deferredStatus();
    vi.spyOn(apiClient, 'getStatus').mockReturnValue(answer.promise);
    stubLoadedRuntime();

    const pending = initRuntime();
    answer.resolve(PAIRED_STATUS);
    await pending;

    expect(get(runtimeStore).currentRoute).toBe('plan');
    expect(get(runtimeStore).selectedPlanId).toBe('fix-relay');
  });

  it('keeps a navigation made while a successful initialization awaited', async () => {
    runtimeStore.set(makeRuntimeState({ isInitialized: true, currentRoute: 'plan' }));
    const answer = deferredStatus();
    const status = vi.spyOn(apiClient, 'getStatus').mockReturnValue(answer.promise);
    stubLoadedRuntime();

    const pending = initRuntime();
    // The start has read the address and asked for the status; the person moves before the answer.
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(1));
    navigateTo('reports');
    answer.resolve(PAIRED_STATUS);
    await pending;

    expect(get(runtimeStore).currentRoute).toBe('reports');
    expect(window.location.pathname).toBe('/reports');
    expect(get(runtimeStore).isOnboarded).toBe(true);
  });

  it('keeps a navigation made while a failed initialization awaited', async () => {
    runtimeStore.set(makeRuntimeState({ isInitialized: true, currentRoute: 'plan' }));
    const answer = deferredStatus();
    const status = vi.spyOn(apiClient, 'getStatus').mockReturnValue(answer.promise);

    const pending = initRuntime();
    // The start has read the address and asked for the status; the person moves before the answer.
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(1));
    navigateTo('reports');
    answer.reject(new ClientError('network_offline'));
    await pending;

    expect(get(runtimeStore).currentRoute).toBe('reports');
    expect(get(runtimeStore).isOffline).toBe(true);
  });

  it('runs one retry at a time', async () => {
    const answer = deferredStatus();
    const status = vi.spyOn(apiClient, 'getStatus').mockReturnValue(answer.promise);
    stubLoadedRuntime();

    const first = retryRuntime();
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(1));
    // The page of the unreachable runtime retries while the store's own retry still waits.
    const second = retryRuntime();
    answer.resolve(PAIRED_STATUS);
    await Promise.all([first, second]);

    expect(status).toHaveBeenCalledTimes(1);
  });

  it('retries again once the retry in flight has finished', async () => {
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValue(PAIRED_STATUS);
    stubLoadedRuntime();

    await retryRuntime();
    await retryRuntime();

    expect(status).toHaveBeenCalledTimes(2);
  });

  describe('createReconnectLoop', () => {
    it('manages timer and reconnects via retryRuntime', async () => {
      vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
      const status = vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
      stubLoadedRuntime();

      const mod = await import('./runtime');
      const loop = mod.createReconnectLoop();

      expect(loop).toBeDefined();
      loop.start();

      await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);
      expect(status).toHaveBeenCalled();

      loop.stop();
      vi.useRealTimers();
    });

    it('starts one interval even when started twice', async () => {
      vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
      stubLoadedRuntime();

      const mod = await import('./runtime');
      const loop = mod.createReconnectLoop();
      loop.start();
      loop.start();

      // A second start neither leaks the first interval nor installs a second one.
      expect(vi.getTimerCount()).toBe(1);

      loop.stop();
      expect(vi.getTimerCount()).toBe(0);
      vi.useRealTimers();
    });
  });

  it('stops retrying when the runtime refuses the stored pairing', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockRejectedValue(new Error('unauthorized'));
    await initRuntime();
    expect(isRuntimeRecovering()).toBe(true);

    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(2));

    await vi.waitFor(() => expect(isRuntimeRecovering()).toBe(false));
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS * 2);
    expect(status).toHaveBeenCalledTimes(2);
  });

  it('stops retrying when the browser no longer holds a pairing', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValue(new ClientError('network_offline'));
    await initRuntime();
    expect(isRuntimeRecovering()).toBe(true);

    // Another tab met the end and dropped the secret both share.
    apiClient.clearAuth();
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);

    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('revoked'));
    expect(isRuntimeRecovering()).toBe(false);
    expect(status).toHaveBeenCalledTimes(1);
  });

  it('starts no retry for a start that fails after the teardown', async () => {
    const answer = deferredStatus();
    const status = vi.spyOn(apiClient, 'getStatus').mockReturnValue(answer.promise);

    const pending = initRuntime();
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(1));
    // The shell is torn down while the start still waits for its answer.
    stopRuntimeRecovery();
    answer.reject(new ClientError('network_offline'));
    await pending;

    expect(get(runtimeStore).isOffline).toBe(true);
    expect(isRuntimeRecovering()).toBe(false);
  });

  it('starts the retry again for a start that began after the teardown', async () => {
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));
    stopRuntimeRecovery();

    await initRuntime();

    expect(isRuntimeRecovering()).toBe(true);
  });
});

/** The events of the runtime stream the store follows itself. */
describe('the runtime events the store follows', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
    runtimeStore.set(makeRuntimeState());
  });

  it('marks the network listener closed and open again as listener.changed names it', () => {
    // Act: ListenerChangedEvent {listener, state, port}; this browser is on the loopback listener
    handleRuntimeEvent('listener.changed', { listener: 'lan', state: 'closed', port: 7421 });

    // Assert: the banner changes, the loopback browser stays where it is
    expect(get(runtimeStore)).toMatchObject({ isListenerClosed: true, currentRoute: 'overview' });
    expect(get(runtimeStore).listenerClosedAt).not.toBeNull();

    // Act
    handleRuntimeEvent('listener.changed', { listener: 'lan', state: 'open', port: 7421 });

    // Assert
    expect(get(runtimeStore)).toMatchObject({ isListenerClosed: false, listenerClosedAt: null });
  });

  it('ignores a change of the loopback listener', () => {
    // Act
    handleRuntimeEvent('listener.changed', { listener: 'loopback', state: 'closed', port: 7420 });

    // Assert
    expect(get(runtimeStore).isListenerClosed).toBe(false);
  });

  it.each(PROJECT_REFRESH_EVENTS)('tells the project views that %s happened', (event) => {
    // Act
    handleRuntimeEvent(event, { project_id: 'pm-mcp-clients' });

    // Assert
    expect(get(runtimeStore).projectEventNotice).toMatch(new RegExp(`^${event}_\\d+$`));
  });

  it.each([...IDENTITY_MARK_EVENTS])(
    'reads the list of what waits again when %s announces a changed mark',
    async (event) => {
      // Arrange: a paired browser whose list carries the mark of its project
      localStorage.setItem('pm_device_secret', 'pmw_marks');
      resetAttention();
      const needs = vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({
        page: 1,
        total_pages: 1,
        has_newer: false,
        has_older: false,
        total: 1,
        items: [
          {
            kind: 'decision',
            blocks: 'plan',
            project: { id: 'pm-mcp-clients', mark: { letters: 'C2', colour: 'rust' } },
          },
        ],
      } as never);

      // Act
      handleRuntimeEvent(event, { project_id: 'pm-mcp-clients' });

      // Assert: the record is read again, and the store holds the mark the read carried
      await vi.waitFor(() => expect(needs).toHaveBeenCalledTimes(1));
      await vi.waitFor(() =>
        expect(get(attentionStore).items[0]?.project?.mark).toEqual({
          letters: 'C2',
          colour: 'rust',
        }),
      );
      // The followed set is what makes it a refresh: a name removed from it reads nothing.
      expect(PROJECT_REFRESH_EVENTS).toContain(event);
    },
  );

  it.each([...IDENTITY_MARK_EVENTS])(
    'counts %s for the places that read their own record, and keeps the count across a later project event',
    (event) => {
      vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [] } as never);
      const before = get(runtimeStore).identityMarkChanges ?? 0;

      handleRuntimeEvent(event, { project_id: 'pm-mcp-clients' });
      handleRuntimeEvent('project.changed', { project_id: 'pm-mcp-clients' });

      expect(get(runtimeStore).identityMarkChanges).toBe(before + 1);
      expect(get(runtimeStore).projectEventNotice).toMatch(/^project\.changed_/);
    },
  );

  it('reads the epic the shell holds again on a mark event, and leaves another epic alone', async () => {
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [] } as never);
    const held = { epic_id: 'relay-hardening', project_id: 'pm-mcp-clients' };
    const read = vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      ...held,
      mark: { letters: 'RH', colour: 'tone:2' },
      project_mark: { letters: 'C2', colour: 'rust' },
    } as never);
    runtimeStore.update((s) => ({ ...s, currentEpicResource: held as never }));

    handleRuntimeEvent('epic.mark_changed', { epic_id: 'relay-hardening' });

    await vi.waitFor(() =>
      expect(get(runtimeStore).currentEpicResource?.mark).toEqual({
        letters: 'RH',
        colour: 'tone:2',
      }),
    );
    expect(read).toHaveBeenCalledWith('relay-hardening');

    // An answer for an epic that is no longer the one held is dropped.
    read.mockResolvedValue({ ...held, mark: { letters: 'XX', colour: 'tone:3' } } as never);
    handleRuntimeEvent('epic.mark_changed', { epic_id: 'relay-hardening' });
    runtimeStore.update((s) => ({
      ...s,
      currentEpicResource: { epic_id: 'web-pairing', project_id: 'pm-mcp-clients' } as never,
    }));
    await vi.waitFor(() => expect(read).toHaveBeenCalledTimes(2));
    await Promise.resolve();
    await Promise.resolve();

    expect(get(runtimeStore).currentEpicResource?.epic_id).toBe('web-pairing');
    expect(get(runtimeStore).currentEpicResource?.mark).toBeUndefined();
    runtimeStore.update((s) => ({ ...s, currentEpicResource: null }));
  });

  it('keeps the answer of the read of the held epic that was asked for last', async () => {
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [] } as never);
    const held = { epic_id: 'relay-hardening', project_id: 'pm-mcp-clients' };
    const answers: Array<(resource: unknown) => void> = [];
    const read = vi.spyOn(apiClient, 'getEpicResource').mockImplementation(
      () =>
        new Promise((resolve) => {
          answers.push(resolve as (resource: unknown) => void);
        }),
    );
    runtimeStore.update((s) => ({ ...s, currentEpicResource: held as never }));

    handleRuntimeEvent('epic.mark_changed', { epic_id: 'relay-hardening' });
    handleRuntimeEvent('epic.mark_changed', { epic_id: 'relay-hardening' });
    expect(read).toHaveBeenCalledTimes(2);
    // The second read answers first, with the mark of now; the first one after it, with the old.
    answers[1]?.({ ...held, mark: { letters: 'R2', colour: 'tone:2' } });
    await vi.waitFor(() =>
      expect(get(runtimeStore).currentEpicResource?.mark).toEqual({
        letters: 'R2',
        colour: 'tone:2',
      }),
    );
    answers[0]?.({ ...held, mark: { letters: 'RH', colour: 'tone:1' } });
    await Promise.resolve();
    await Promise.resolve();

    expect(get(runtimeStore).currentEpicResource?.mark).toEqual({
      letters: 'R2',
      colour: 'tone:2',
    });
    runtimeStore.update((s) => ({ ...s, currentEpicResource: null }));
  });

  it('reads the selected epic again once it is held when its mark changed while a view was reading it', async () => {
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [] } as never);
    const held = { epic_id: 'relay-hardening', project_id: 'pm-mcp-clients' };
    const read = vi
      .spyOn(apiClient, 'getEpicResource')
      .mockResolvedValue({ ...held, mark: { letters: 'R2', colour: 'tone:2' } } as never);
    runtimeStore.update((s) => ({
      ...s,
      selectedEpicId: 'relay-hardening',
      currentEpicResource: null,
    }));

    handleRuntimeEvent('epic.mark_changed', { epic_id: 'relay-hardening' });
    expect(read).not.toHaveBeenCalled();
    // The view's own read was sent before the change: it answers with the mark of then.
    runtimeStore.update((s) => ({
      ...s,
      currentEpicResource: { ...held, mark: { letters: 'RH', colour: 'tone:1' } } as never,
    }));

    await vi.waitFor(() =>
      expect(get(runtimeStore).currentEpicResource?.mark).toEqual({
        letters: 'R2',
        colour: 'tone:2',
      }),
    );
    expect(read).toHaveBeenCalledTimes(1);
    runtimeStore.update((s) => ({ ...s, selectedEpicId: null, currentEpicResource: null }));
  });

  it('reads no epic again that comes to be held without a change of a mark before it', async () => {
    const held = { epic_id: 'relay-hardening', project_id: 'pm-mcp-clients' };
    const read = vi.spyOn(apiClient, 'getEpicResource');

    runtimeStore.update((s) => ({
      ...s,
      selectedEpicId: 'relay-hardening',
      currentEpicResource: held as never,
    }));
    await Promise.resolve();

    expect(read).not.toHaveBeenCalled();
    runtimeStore.update((s) => ({ ...s, selectedEpicId: null, currentEpicResource: null }));
  });

  it('reads nothing for an event no set follows', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_marks');
    const needs = vi.spyOn(apiClient, 'getNeedsOperator');

    // Act
    handleRuntimeEvent('project.work_started', { project_id: 'pm-mcp-clients' });

    // Assert
    expect(needs).not.toHaveBeenCalled();
    expect(get(runtimeStore).projectEventNotice ?? null).toBeNull();
  });

  it.each([
    ['progress.changed', { scope: MACHINE_SCOPE, done: 3, of: 7 }, 'getOnboardingState'],
    [
      'state.entered',
      { scope: MACHINE_SCOPE, node_id: 'onboard', state_id: 'onboard.roles', kind: 'screen' },
      'getOnboardingState',
    ],
    ['settings.changed', MACHINE_SETTING_CHANGED, 'getMachineSettings'],
  ] as const)('reads again what %s changed on the machine', async (event, payload, read) => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    const reread = vi.spyOn(apiClient, read).mockRejectedValue(new Error('not needed'));

    // Act
    handleRuntimeEvent(event, payload);

    // Assert
    await vi.waitFor(() => expect(reread).toHaveBeenCalledTimes(1));
  });

  it.each([
    ['progress.changed', { scope: { kind: 'plan', id: 'fix-relay' }, done: 3, of: 7 }],
    ['state.entered', { scope: { kind: 'plan', id: 'fix-relay' }, node_id: 'execute' }],
    ['settings.changed', { level: 'project', keys: ['build'], revision: 2, channel: 'web' }],
    ['settings.changed', { level: 'plan', keys: ['build'], revision: 2, channel: 'web' }],
  ] as const)('reads nothing of the machine for %s of another scope', (event, payload) => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    const onboarding = vi.spyOn(apiClient, 'getOnboardingState');
    const settings = vi.spyOn(apiClient, 'getMachineSettings');

    // Act
    handleRuntimeEvent(event, payload);

    // Assert
    expect(onboarding).not.toHaveBeenCalled();
    expect(settings).not.toHaveBeenCalled();
  });

  it('reads the speech role again after an onboarding step where the settings hold it', async () => {
    // Arrange: a role recorded without a new consent announces no settings change
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    const before = { methods: [{ method: 'browser', allowed: false, available: false }] };
    const after = { methods: [{ method: 'browser', allowed: true, available: true }] };
    runtimeStore.update((s) => ({ ...s, machineSpeech: before as never }));
    vi.spyOn(apiClient, 'getOnboardingState').mockRejectedValue(new Error('not needed'));
    vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue(after as never);

    // Act
    handleRuntimeEvent('progress.changed', { scope: MACHINE_SCOPE, done: 5, of: 7 });

    // Assert
    await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(after));
  });
});

/** The pairing, the revocation and the stream's Try again, as the shell sees them in the store. */
describe('the pairing state the store keeps', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/pair');
    runtimeStore.set(makeRuntimeState());
  });

  afterEach(() => {
    stopRuntimeRecovery();
  });

  it('keeps the code and shows the refusal when the runtime refuses it', async () => {
    // Arrange: an unpaired browser opens a pairing link whose code the runtime refuses
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));

    // Act
    const redeemed = await checkUrlHashForCode();

    // Assert: the pairing page names the refusal, and the code stays for the person to read
    expect(redeemed).toBe(false);
    expect(get(runtimeStore).pairingFailed).toBe(true);
    expect(window.location.hash).toBe('#code=KXQB-MRTN');
  });

  it.each(['network_offline', 'timeout'])(
    'refuses no code when the runtime was not reached (%s)',
    async (code) => {
      window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error(code));

      await checkUrlHashForCode();

      expect(get(runtimeStore).pairingFailed).toBe(true);
      expect(get(runtimeStore).refusedCode).toBeUndefined();
    },
  );

  it.each([
    ['keeps the code that was never sent', false, '#code=KXQB-MRTN'],
    ['drops the code the runtime redeemed', true, ''],
  ])(
    'says that the browser keeps no site data, and %s (WC-032)',
    async (_case, codeSpent, fragment) => {
      window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new StorageUnavailableError(codeSpent));

      await checkUrlHashForCode();

      expect(get(runtimeStore)).toMatchObject({
        pairingFailed: true,
        pairingNoSiteData: true,
        pairingCodeSpent: codeSpent,
      });
      expect(window.location.hash).toBe(fragment);
    },
  );

  it('says that the answer was not readable for a code of the address, and nothing of the code (WC-032)', async () => {
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'pair').mockRejectedValue(new ClientError('invalid_response'));

    await checkUrlHashForCode();

    expect(get(runtimeStore)).toMatchObject({
      pairingFailed: true,
      pairingUnreadable: true,
      pairingNoSiteData: false,
    });
    // The answer said nothing of the code: it is not the refused one.
    expect(get(runtimeStore).refusedCode).toBeUndefined();
    expect(window.location.hash).toBe('#code=KXQB-MRTN');
  });

  it('counts every refusal of a code of the address, so the page tells the second from the first', async () => {
    vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    await checkUrlHashForCode();
    const first = get(runtimeStore).pairingRefusals ?? 0;

    window.history.replaceState(null, '', '/pair#code=ABCD-EFGH');
    await checkUrlHashForCode();

    expect(first).toBeGreaterThan(0);
    expect(get(runtimeStore)).toMatchObject({ pairingFailed: true, pairingRefusals: first + 1 });
  });

  describe('what a failed pairing left, once the failure is over', () => {
    /** Nothing of the failure stands. */
    const OVER = {
      pairingFailed: false,
      pairingNoSiteData: false,
      pairingCodeSpent: false,
      pairingUnreadable: false,
    };

    beforeEach(() => {
      window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
      runtimeStore.set(
        makeRuntimeState({
          pairingFailed: true,
          pairingNoSiteData: true,
          pairingCodeSpent: true,
          pairingUnreadable: true,
        }),
      );
    });

    it('goes when the browser is found paired', async () => {
      localStorage.setItem('pm_device_secret', 'pmw_kept');
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ status: 'ready' });

      await checkUrlHashForCode();

      expect(get(runtimeStore)).toMatchObject(OVER);
    });

    it("goes when the runtime is not reached for the browser's own pairing", async () => {
      localStorage.setItem('pm_device_secret', 'pmw_kept');
      vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));

      await checkUrlHashForCode();

      expect(get(runtimeStore)).toMatchObject({ ...OVER, isOffline: true });
    });

    it('goes when a code pairs the browser', async () => {
      vi.spyOn(apiClient, 'pair').mockImplementation(async () => {
        localStorage.setItem('pm_device_secret', 'pmw_new');
        return { device_secret: 'pmw_new', device_id: 'dev-1', label: 'Firefox' };
      });
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ status: 'ready', onboarded: false });

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore)).toMatchObject({ ...OVER, isPaired: true });
    });
  });

  it('says nothing of site data for a code the runtime refused', async () => {
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    runtimeStore.update((s) => ({ ...s, pairingNoSiteData: true, pairingCodeSpent: true }));
    vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));

    await checkUrlHashForCode();

    expect(get(runtimeStore)).toMatchObject({
      pairingFailed: true,
      pairingNoSiteData: false,
      pairingCodeSpent: false,
    });
  });

  it('refuses a code that is no valid encoding, and the start goes on', async () => {
    window.history.replaceState(null, '', '/pair#code=%E0');
    vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
    runtimeStore.set(makeRuntimeState({ isInitialized: false, isPaired: false }));

    await initRuntime();

    expect(get(runtimeStore)).toMatchObject({
      isInitialized: true,
      currentRoute: 'pair',
      pairingFailed: true,
      refusedCode: '%E0',
    });
  });

  it.each([
    ['a reason', 'unauthorized', { reason: 'unauthorized' }],
    [
      'the revocation record',
      { reason: 'device_revoked', channel: 'cli' },
      { reason: 'device_revoked', channel: 'cli' },
    ],
  ] as const)(
    'shows the revoked page when the client reports %s',
    async (_kind, info, expected) => {
      // Arrange: the store hands the client its revocation hook when it starts
      const hook = vi.spyOn(apiClient, 'setOnRevoked');
      await initRuntime();
      const onRevoked = hook.mock.calls[0][0] as unknown as (info: string | RevokedInfo) => void;

      // Act
      onRevoked(info);

      // Assert
      expect(get(runtimeStore)).toMatchObject({
        isPaired: false,
        isRevoked: true,
        revokedReason: expected.reason,
        revokedInfo: expected,
        currentRoute: 'revoked',
      });
    },
  );

  describe('what is known of an ended pairing', () => {
    const RECORD = {
      reason: 'device_revoked',
      channel: 'web',
      device: 'iPad (Safari)',
      revoked_at: '2026-10-16T14:32:00Z',
    };

    /** @returns the store's revocation hook, as the client holds it */
    async function hookOfStart(): Promise<(info: string | RevokedInfo) => void> {
      const hook = vi.spyOn(apiClient, 'setOnRevoked');
      await initRuntime();
      return hook.mock.calls[0][0] as unknown as (info: string | RevokedInfo) => void;
    }

    it('stays when a refused request reports the same end with less', async () => {
      const onRevoked = await hookOfStart();
      onRevoked(RECORD);

      onRevoked('unauthorized');

      expect(get(runtimeStore)).toMatchObject({
        revokedReason: 'device_revoked',
        revokedInfo: RECORD,
      });
    });

    it('gives way to a report that knows more', async () => {
      const onRevoked = await hookOfStart();
      onRevoked('unauthorized');

      onRevoked(RECORD);

      expect(get(runtimeStore)).toMatchObject({
        revokedReason: 'device_revoked',
        revokedInfo: RECORD,
      });
    });

    it('is what the runtime reports, not what the page assumed of its own act, in either order', async () => {
      const ASSUMED = { ...RECORD, device: 'Firefox', revoked_at: '2026-10-16T14:33:00Z' };
      const onRevoked = await hookOfStart();

      endPairing(ASSUMED, true);
      expect(get(runtimeStore).revokedInfo).toEqual(ASSUMED);
      onRevoked(RECORD);
      expect(get(runtimeStore).revokedInfo).toEqual(RECORD);
      endPairing(ASSUMED, true);
      expect(get(runtimeStore).revokedInfo).toEqual(RECORD);
    });

    it('belongs to one pairing: the end of the next one tells its own', async () => {
      const onRevoked = await hookOfStart();
      onRevoked(RECORD);
      runtimeStore.update((s) => ({ ...s, isRevoked: false, isPaired: true }));

      onRevoked('unauthorized');

      expect(get(runtimeStore).revokedInfo).toEqual({ reason: 'unauthorized' });
    });

    it('takes the notes of the page and of the pairing with it', async () => {
      const onRevoked = await hookOfStart();
      runtimeStore.update((s) => ({
        ...s,
        goneNotice: 'Fix Relay no longer exists.',
        quietNavigationNotice: 'Fix Relay no longer exists.',
        pairedNote: true,
      }));

      onRevoked('unauthorized');

      expect(get(runtimeStore)).toMatchObject({
        goneNotice: null,
        quietNavigationNotice: null,
        pairedNote: false,
      });
    });
  });

  it('keeps the start waiting while a code of the address replaces a refused secret', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 401 })));
    let refuse: (err: Error) => void = () => {};
    const pair = vi
      .spyOn(apiClient, 'pair')
      .mockReturnValue(new Promise((_resolve, reject) => (refuse = reject)));
    runtimeStore.set(makeRuntimeState({ isInitialized: false }));

    const started = initRuntime();
    await vi.waitFor(() => expect(pair).toHaveBeenCalled());

    expect(get(runtimeStore)).toMatchObject({ isRevoked: true, isInitialized: false });

    refuse(new Error('invalid_code'));
    await started;
    vi.unstubAllGlobals();
    expect(get(runtimeStore)).toMatchObject({
      isInitialized: true,
      currentRoute: 'revoked',
      pairingFailed: true,
      refusedCode: 'KXQB-MRTN',
    });
  });

  it('waits also when the app had started before the secret was refused', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 401 })));
    let refuse: (err: Error) => void = () => {};
    const pair = vi
      .spyOn(apiClient, 'pair')
      .mockReturnValue(new Promise((_resolve, reject) => (refuse = reject)));
    runtimeStore.set(makeRuntimeState({ isInitialized: true, isOffline: true }));
    apiClient.setOnRevoked((info) =>
      endPairing(typeof info === 'object' ? info : { reason: info }),
    );

    const changed = checkUrlHashForCode();
    await vi.waitFor(() => expect(pair).toHaveBeenCalled());
    expect(get(runtimeStore)).toMatchObject({ isRevoked: true, isInitialized: false });

    refuse(new Error('invalid_code'));
    await changed;
    vi.unstubAllGlobals();
    expect(get(runtimeStore)).toMatchObject({ isRevoked: true, isInitialized: true });
  });

  it('ends the wait of a start whose secret is refused', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new Error('unauthorized'));
    runtimeStore.set(makeRuntimeState({ isInitialized: false }));

    await initRuntime();

    expect(get(runtimeStore).isInitialized).toBe(true);
  });

  it('shows the ended pairing when the refusal came before the store listened', async () => {
    // Arrange: the client met the refusal before anybody listened, and tells it on registration.
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    vi.spyOn(apiClient, 'setOnRevoked').mockImplementation((listener) => {
      apiClient.clearAuth();
      listener('unauthorized');
    });

    // Act
    await initRuntime();

    // Assert: the page of an ended pairing, not that of a first visit
    expect(get(runtimeStore)).toMatchObject({
      isInitialized: true,
      isPaired: false,
      isRevoked: true,
      currentRoute: 'revoked',
    });
  });

  it('leaves the start spinner when the status read is refused', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 401 })));
    runtimeStore.set(makeRuntimeState({ isInitialized: false }));

    await initRuntime();
    vi.unstubAllGlobals();

    expect(get(runtimeStore)).toMatchObject({ isInitialized: true, isRevoked: true });
  });

  describe('a pairing that ends, or is replaced, while the start reads', () => {
    /** Ends the pairing as the client does: the secret goes, and the store hears of it. */
    function endAsTheClientDoes(info: RevokedInfo): void {
      apiClient.clearAuth();
      endPairing(info);
    }

    beforeEach(() => {
      localStorage.setItem('pm_device_secret', 'pmw_former');
      vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      runtimeStore.set(makeRuntimeState({ isInitialized: false, isPaired: false }));
    });

    it('redeems the code of the address, which is needed now', async () => {
      window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
      vi.spyOn(apiClient, 'getStatus')
        .mockImplementationOnce(async () => {
          endAsTheClientDoes({ reason: 'device_revoked' });
          return PAIRED_STATUS;
        })
        .mockResolvedValue(PAIRED_STATUS);
      const pair = vi.spyOn(apiClient, 'pair').mockImplementation(async () => {
        localStorage.setItem('pm_device_secret', 'pmw_1');
        return { device_secret: 'pmw_1', device_id: 'dev-1', label: 'Firefox' };
      });

      await initRuntime();

      expect(pair).toHaveBeenCalledExactlyOnceWith('KXQB-MRTN');
      expect(get(runtimeStore)).toMatchObject({ isPaired: true, isRevoked: false });
    });

    it('keeps the code of the address unused where another tab was paired meanwhile', async () => {
      window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
      vi.spyOn(apiClient, 'getStatus')
        .mockImplementationOnce(async () => {
          localStorage.setItem('pm_device_secret', 'pmw_other_tab');
          throw new Error('unauthorized');
        })
        .mockResolvedValue(PAIRED_STATUS);
      const pair = vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));

      await initRuntime();

      expect(pair).not.toHaveBeenCalled();
      expect(get(runtimeStore).isPaired).toBe(true);
    });

    it.each([
      ['refused', new Error('unauthorized')],
      ['answered', null],
    ])('starts with the pairing another tab made meanwhile (%s)', async (_case, failure) => {
      localStorage.setItem('pm_device_label', 'Firefox');
      vi.spyOn(apiClient, 'getStatus')
        .mockImplementationOnce(async () => {
          localStorage.setItem('pm_device_secret', 'pmw_other_tab');
          localStorage.setItem('pm_device_label', 'Firefox in the other tab');
          if (failure) throw failure;
          return PAIRED_STATUS;
        })
        .mockResolvedValue(PAIRED_STATUS);

      await initRuntime();

      expect(get(runtimeStore)).toMatchObject({
        isInitialized: true,
        isPaired: true,
        deviceLabel: 'Firefox in the other tab',
      });
      expect(apiClient.subscribeEvents).toHaveBeenCalledOnce();
    });

    it.each([
      ['the first read is lost with the connection', 'getStatus', 'network_offline'],
      ['the second read is refused', 'getProjects', 'unauthorized'],
    ] as const)('opens no app when %s', async (_case, read, failure) => {
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
      // Another tab met the end and dropped the secret both share; nobody told this store.
      vi.spyOn(apiClient, read).mockImplementation(async () => {
        apiClient.clearAuth();
        throw new Error(failure);
      });

      await initRuntime();

      expect(get(runtimeStore)).toMatchObject({
        isInitialized: true,
        isPaired: false,
        isRevoked: true,
        currentRoute: 'revoked',
      });
      expect(apiClient.subscribeEvents).not.toHaveBeenCalled();
    });
  });

  describe('what a pairing asks and says', () => {
    const paired = { device_secret: 'pmw_1', device_id: 'dev-1', label: 'Firefox on mbp-oliver' };

    beforeEach(() => {
      vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'pair').mockImplementation(async () => {
        localStorage.setItem('pm_device_secret', paired.device_secret);
        return paired;
      });
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      runtimeStore.set(
        makeRuntimeState({
          isPaired: false,
          isRevoked: true,
          revokedInfo: { reason: 'device_revoked' },
        }),
      );
    });

    it('asks a browser that keeps neither value, and shows no note yet', async () => {
      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore)).toMatchObject({
        firstCall: { theme: true, language: true },
        pairedNote: false,
        isRevoked: false,
        revokedInfo: null,
      });
    });

    it('asks a browser that keeps both values nothing, and notes the pairing', async () => {
      localStorage.setItem('pm_theme', 'dark');
      localStorage.setItem('pm_locale', 'de');

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore)).toMatchObject({ firstCall: null, pairedNote: true });
    });

    it('opens the page of an address that leads nowhere, and keeps the address as it was typed', async () => {
      window.history.replaceState(null, '', '/no/such/page');
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore).currentRoute).toBe('nowhere');
      expect(window.location.pathname).toBe('/no/such/page');
    });

    it('opens the onboarding first at such an address while the machine is not set up', async () => {
      window.history.replaceState(null, '', '/no/such/page');
      vi.mocked(apiClient.getStatus).mockResolvedValue({ ...PAIRED_STATUS, onboarded: false });

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore).currentRoute).toBe('onboarding');
    });

    it('opens what waits where the code was typed on the pairing page', async () => {
      window.history.replaceState(null, '', '/pair');
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore).currentRoute).toBe('inbox');
    });

    it('names the pairing the browser holds, also where another tab made it meanwhile', async () => {
      vi.mocked(apiClient.getStatus).mockImplementation(async () => {
        localStorage.setItem('pm_device_secret', 'pmw_other_tab');
        localStorage.setItem('pm_device_label', 'Firefox in the other tab');
        return PAIRED_STATUS;
      });

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore).deviceLabel).toBe('Firefox in the other tab');
    });

    describe('that the runtime ends before the app opened', () => {
      const FORMER = {
        reason: 'device_revoked',
        channel: 'web',
        device: 'iPad (Safari)',
        revoked_at: '2026-10-16T14:32:00Z',
      };

      beforeEach(() => {
        runtimeStore.update((s) => ({ ...s, revokedInfo: FORMER }));
      });

      it.each([
        ['getStatus', 'unauthorized'],
        ['getStatus', 'network_offline'],
        ['getProjects', 'unauthorized'],
      ] as const)('is over again (%s, %s)', async (read, failure) => {
        vi.spyOn(apiClient, read).mockImplementation(async () => {
          apiClient.clearAuth();
          endPairing({ reason: 'unauthorized' });
          throw new Error(failure);
        });

        await pairBrowser('KXQB-MRTN');

        // The page of the ended pairing, with the reason of this one and no note.
        expect(get(runtimeStore)).toMatchObject({
          isInitialized: true,
          isPaired: false,
          isRevoked: true,
          revokedInfo: { reason: 'unauthorized' },
          currentRoute: 'revoked',
          pairedNote: false,
        });
        expect(apiClient.subscribeEvents).not.toHaveBeenCalled();
      });

      it('keeps what the runtime told of this end', async () => {
        const TOLD = { ...FORMER, device: 'Safari on Mac' };
        runtimeStore.update((s) => ({ ...s, revokedInfo: { reason: 'unauthorized' } }));
        vi.mocked(apiClient.getStatus).mockImplementation(async () => {
          apiClient.clearAuth();
          endPairing(TOLD);
          throw new Error('unauthorized');
        });

        await pairBrowser('KXQB-MRTN');

        expect(get(runtimeStore).revokedInfo).toEqual(TOLD);
      });
    });

    it('waits for a machine it could not read, and never takes it for one that is not set up', async () => {
      vi.mocked(apiClient.getStatus).mockRejectedValue(new Error('timeout'));

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore)).toMatchObject({ isPaired: true, statusOwed: true });
      expect(get(runtimeStore).currentRoute).not.toBe('onboarding');
    });

    it('takes the line about an object that is gone away', async () => {
      runtimeStore.update((s) => ({ ...s, goneNotice: 'Fix Relay no longer exists.' }));

      await pairBrowser('KXQB-MRTN');

      expect(get(runtimeStore).goneNotice).toBeNull();
    });

    it('notes the pairing only once the page that says it is drawn', async () => {
      localStorage.setItem('pm_theme', 'dark');
      localStorage.setItem('pm_locale', 'de');
      const seen: Array<[boolean, boolean]> = [];
      const stop = runtimeStore.subscribe((s) => seen.push([s.isPaired, s.pairedNote === true]));

      await pairBrowser('KXQB-MRTN');
      stop();

      expect(seen).toContainEqual([true, false]);
      expect(seen.at(-1)).toEqual([true, true]);
    });

    it('never asks the machine which language it recorded', async () => {
      const settings = vi.spyOn(apiClient, 'getMachineSettings');

      await pairBrowser('KXQB-MRTN');

      expect(settings).not.toHaveBeenCalled();
    });

    it('asks a paired browser that left before it saved again at its next start', async () => {
      localStorage.setItem('pm_device_secret', 'pmw_1');
      localStorage.setItem('pm_theme', 'light');

      await initRuntime();

      expect(get(runtimeStore).firstCall).toEqual({ theme: false, language: true });
    });
  });

  it('clears the list of what waits when the pairing is revoked', async () => {
    // Arrange: a paired start that loaded one item of the list
    localStorage.setItem('pm_device_secret', 'pmw_revoked');
    resetAttention();
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({
      page: 1,
      total_pages: 1,
      has_newer: false,
      has_older: false,
      total: 1,
      items: [{ kind: 'cleanup_due', blocks: 'nothing' }],
    } as never);
    const hook = vi.spyOn(apiClient, 'setOnRevoked');
    await initRuntime();
    await vi.waitFor(() => expect(get(attentionStore).total).toBe(1));
    const onRevoked = hook.mock.calls[0][0] as unknown as (info: string) => void;

    // Act
    onRevoked('unauthorized');

    // Assert: the revoked page keeps no list and no count of a pairing it lost
    expect(get(attentionStore).items).toHaveLength(0);
    expect(get(attentionStore).total).toBe(0);
  });

  it('reconnects the stream at once and reads the runtime again on Try again', async () => {
    // Arrange
    runtimeStore.set(makeRuntimeState({ streamState: 'offline' }));
    const retry = vi.spyOn(apiClient, 'retryEventStream').mockResolvedValue();
    const status = vi.spyOn(apiClient, 'getStatus');
    const shown: string[] = [];
    const unsubscribe = runtimeStore.subscribe((s) => shown.push(s.streamState));

    // Act
    const retried = retryEventStream();
    unsubscribe();

    // Assert: the notice stays until the stream is connected, the stream is retried, the start runs
    // again and finds no pairing any more, and the caller learns when that is over
    expect(shown).toEqual(['offline']);
    expect(retry).toHaveBeenCalledTimes(1);
    await retried;
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('revoked'));
    expect(status).not.toHaveBeenCalled();
  });
});

/** A state answered in the terminal or on another device is replaced with a word (WR2-273). */
describe('a setup step answered elsewhere', () => {
  /**
   * @param state the state's id
   * @param kind the kind of the state: a wait for the operator, or the server at work
   * @returns the state as the runtime reports it
   */
  function reported(state: string, kind = 'operator_wait'): never {
    return { state, operator: { state: { state_id: state, kind } } } as never;
  }

  beforeEach(() => {
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
  });

  it('says so when a read finds the wait answered without a step of this browser', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('language.choose'))
      .mockResolvedValueOnce(reported('harness.consent'))
      .mockResolvedValue(reported('harness.consent'));

    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();

    await loadOnboardingState();
    expect(get(runtimeStore).onboarding?.state).toBe('harness.consent');
    expect(get(runtimeStore).onboardingMoved).toBe(true);

    // The same state read again keeps the line: nothing new was answered.
    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBe(true);
  });

  it('says nothing after this browser’s own step, nor for a read asked while it was under way', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('language.choose'))
      .mockResolvedValue(reported('harness.consent'));
    let answer: ((state: never) => void) | undefined;
    vi.spyOn(apiClient, 'stepOnboarding').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    await loadOnboardingState();

    // The stream announces the step this browser took before the step's own answer lands.
    const step = stepOnboarding('set', {});
    await loadOnboardingState();
    answer?.(reported('harness.consent'));
    await step;

    expect(get(runtimeStore).onboarding?.state).toBe('harness.consent');
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('says nothing for a read asked while this browser’s automatic run was starting (review F6)', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('onboard.mode'))
      .mockResolvedValue(reported('auto.consent'));
    let answer: ((state: never) => void) | undefined;
    vi.spyOn(apiClient, 'startOnboardingAuto').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    await loadOnboardingState();

    // The stream announces the run this browser started before the start's own answer lands.
    const start = startOnboardingAuto();
    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
    answer?.(reported('auto.consent'));
    await start;

    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('counts a refused automatic run as over: a later read is again a read (review F6)', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('onboard.mode'))
      .mockResolvedValue(reported('language.choose'));
    vi.spyOn(apiClient, 'startOnboardingAuto').mockRejectedValue(new Error('refused'));
    await loadOnboardingState();

    await startOnboardingAuto();
    await loadOnboardingState();

    expect(get(runtimeStore).onboardingMoved).toBe(true);
  });

  it('says nothing when the server moved on from its own work', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('harness.scan', 'working'))
      .mockResolvedValue(reported('harness.choose'));

    await loadOnboardingState();
    await loadOnboardingState();

    expect(get(runtimeStore).onboarding?.state).toBe('harness.choose');
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('keeps the line while the server moves on through its own work, until this browser’s next step (PLAN-UI3-27)', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('harness.consent'))
      .mockResolvedValueOnce(reported('harness.scan', 'working'))
      .mockResolvedValueOnce(reported('harness.choose'))
      .mockResolvedValue(reported('harness.choose'));
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(reported('harness.probe-consent'));
    await loadOnboardingState();

    // The consent is answered in the terminal: the server scans, then asks for the choice.
    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBe(true);
    await loadOnboardingState();

    expect(get(runtimeStore).onboarding?.state).toBe('harness.choose');
    expect(get(runtimeStore).onboardingMoved).toBe(true);

    await stepOnboarding('choose', {});
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('says it where the same state now asks for another provider (PLAN-UI3-27)', async () => {
    const asking = (provider: string): never =>
      ({ ...(reported('providers.credentials') as object), provider_id: provider }) as never;
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(asking('github'))
      .mockResolvedValueOnce(asking('github'))
      .mockResolvedValue(asking('sonar'));
    await loadOnboardingState();

    // The same wait read again is no answer.
    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();

    // The token of the first provider is entered in the terminal: the state asks for the next.
    await loadOnboardingState();
    expect(get(runtimeStore).onboarding?.state).toBe('providers.credentials');
    expect(get(runtimeStore).onboardingMoved).toBe(true);
  });

  it('says nothing for the read that opens the setup, and drops the line at the next own step', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('language.choose'))
      .mockResolvedValueOnce(reported('harness.consent'))
      .mockResolvedValueOnce(reported('harness.choose'))
      .mockResolvedValueOnce(reported('catalogue.consent'))
      .mockResolvedValue(reported('roles.review'));
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(reported('store.choose'));

    await loadOnboardingState();
    // The setup is opened again after a visit elsewhere: what moved meanwhile was not open here.
    await loadOnboardingState({ opening: true });
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();

    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBe(true);
    await loadOnboardingState({ opening: true });
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();

    await loadOnboardingState();
    expect(get(runtimeStore).onboardingMoved).toBe(true);
    await stepOnboarding('yes', {});
    expect(get(runtimeStore).onboardingMoved).toBeFalsy();
  });

  it('says so when this browser’s step was refused because the state had moved', async () => {
    vi.spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValueOnce(reported('language.choose'))
      .mockResolvedValue(reported('harness.consent'));
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('conflict'));
    await loadOnboardingState();

    await stepOnboarding('set', {});

    expect(get(runtimeStore).onboarding?.state).toBe('harness.consent');
    expect(get(runtimeStore).onboardingMoved).toBe(true);
  });
});

/** The onboarding's step bar follows the state the runtime reports. */
describe('the onboarding step of a state', () => {
  it.each([
    [undefined, 0],
    ['onboard.mode', 0],
    ['onboard.entry', 0],
    ['language.choose', 1],
    ['harness.choose', 3],
    ['models.choose', 4],
    ['catalogue.review', 4],
    ['roles.assign', 5],
    ['store.choose', 6],
    ['providers.verify', 7],
    ['defaults.review', 8],
    ['plans.defaults', 8],
    ['onboard.completed', 9],
    // WR2-181: every family stands on its own step, and a state of none marks none.
    ['onboard.summary', 9],
    ['auto.consent', 0],
    ['auto.scan', 0],
    ['auto.result', 0],
    ['settings.choose', 9],
    ['entry.ready', 0],
    ['wait.choose', 0],
  ] as [string | undefined, number][])('places %s on step %i', (state, step) => {
    expect(stepOfState(state)).toBe(step);
  });

  it('numbers the done steps to the eighth and leaves out the ecosystems, which nothing serves', () => {
    expect(completedStepNumbers(2)).toEqual([1]);
    expect(completedStepNumbers(12)).toEqual([1, 3, 4, 5, 6, 7, 8]);
  });

  it('follows the lines of the automatic run over the count: a line with its reason is done, an open one is not (PLAN-UI3-40)', () => {
    const results = [
      { aspect: 'language', value: 'English', reason: 'detected' },
      { aspect: 'harness' },
      { aspect: 'models', value: '8 models', reason: 'default' },
      { aspect: 'roles', value: 'deciding' },
    ];

    // The count stands at the fifth step; the run left the harnesses open and works on the roles.
    expect(completedStepNumbers(5, { state: 'auto.scan', results })).toEqual([1, 4]);
    // A run that counts nothing keeps what its lines recorded.
    expect(completedStepNumbers(0, { state: 'auto.scan', results })).toEqual([1, 4]);
    // A step no line names follows the count, and so does a state without lines.
    expect(completedStepNumbers(6, { state: 'auto.scan', results })).toEqual([1, 4, 6]);
    expect(completedStepNumbers(4, { state: 'auto.scan' })).toEqual([1, 3, 4]);
    // A step of the first run serves no lines of its own, whatever a member is called.
    expect(completedStepNumbers(4, { state: 'roles.review', results })).toEqual([1, 3, 4]);
  });

  it('applies the state the automatic run reports, and keeps it when the run is refused', async () => {
    // Arrange
    runtimeStore.set(makeRuntimeState());
    const auto = vi
      .spyOn(apiClient, 'startOnboardingAuto')
      .mockResolvedValueOnce({ state: 'roles.assign' } as never)
      .mockRejectedValueOnce(new Error('act_not_available'));

    // Act
    await startOnboardingAuto();

    // Assert
    expect(get(runtimeStore).activeStep).toBe(5);
    expect(get(runtimeStore).completedSteps).toBe(4);

    // Act: a refused run changes nothing
    await startOnboardingAuto();

    // Assert
    expect(auto).toHaveBeenCalledTimes(2);
    expect(get(runtimeStore).activeStep).toBe(5);
  });
  it('says why the automatic run was refused, and takes the word back when a run starts (PLAN-UI3-27)', async () => {
    // Arrange
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'startOnboardingAuto')
      .mockRejectedValueOnce(new Error('refused'))
      .mockResolvedValueOnce({ state: 'auto.consent' } as never);

    // Act
    await startOnboardingAuto();

    // Assert: the refusal is on screen, as that of a refused step is
    expect(get(runtimeStore).onboardingRefusal).toBe('The step was refused; nothing changed');

    // Act: the next start is taken
    await startOnboardingAuto();

    // Assert
    expect(get(runtimeStore).onboarding?.state).toBe('auto.consent');
    expect(get(runtimeStore).onboardingRefusal).toBeNull();
  });

  it('keeps a step’s newer answer over a load that started before it and lands after it', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'secret123');
    runtimeStore.set(makeRuntimeState());
    let resolveLoad: ((state: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
      new Promise((resolve) => {
        resolveLoad = resolve;
      }) as never,
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue({ state: 'harness.choose' } as never);

    // Act: the load is asked first, the step second; the step answers first.
    const load = loadOnboardingState();
    await stepOnboarding('set', {});

    // Assert: the newer request's state stands, and the older load does not replace it.
    expect(get(runtimeStore).onboarding?.state).toBe('harness.choose');
    resolveLoad?.({ state: 'language.choose' });
    await load;
    expect(get(runtimeStore).onboarding?.state).toBe('harness.choose');
  });

  it('reads the state again when a step was made against an older revision, and keeps the refusal beside it', async () => {
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('conflict'));
    const read = vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
      state: 'roles.speech-consent',
      kind: 'transcribe_provider',
      revision: 5,
    } as never);

    await stepOnboarding('yes_remember', { kind: 'transcribe_provider', revision: 4 });

    expect(read).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).onboarding?.revision).toBe(5);
    expect(get(runtimeStore).onboardingRefusal).toBeTruthy();
  });

  it('reads the state again when the act is one the state no longer offers', async () => {
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('act_not_available'));
    const read = vi
      .spyOn(apiClient, 'getOnboardingState')
      .mockResolvedValue({ state: 'harness.choose' } as never);

    await stepOnboarding('set', {});

    // Another client moved the runtime on: the screen follows it, and says why the act did nothing.
    expect(read).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).onboarding?.state).toBe('harness.choose');
    expect(get(runtimeStore).onboardingRefusal).toBeTruthy();
  });

  it('says the refusal of an older revision also where the state cannot be read again', async () => {
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('conflict'));
    vi.spyOn(apiClient, 'getOnboardingState').mockRejectedValue(new Error('timeout'));

    await stepOnboarding('yes_remember', { kind: 'transcribe_provider', revision: 4 });

    expect(get(runtimeStore).onboardingRefusal).toBeTruthy();
  });

  it('applies a load asked after a step even when it answers last', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'secret123');
    runtimeStore.set(makeRuntimeState());
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue({ state: 'harness.choose' } as never);
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
      state: 'roles.review',
    } as never);

    // Act
    await stepOnboarding('set', {});
    await loadOnboardingState();

    // Assert: the newer read is the state the runtime means.
    expect(get(runtimeStore).onboarding?.state).toBe('roles.review');
  });
  it('keeps a project onboarding run’s own id in the address, so a reload lands on the run', () => {
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'project-onboarding', selectedOnboardingId: 'ent-cui' }),
    );

    const params = routeParamsOf(get(runtimeStore));

    expect(params.onboardingId).toBe('ent-cui');
    expect(formatAddress({ route: 'project-onboarding', ...params })).toBe(
      '/projects/onboarding/ent-cui',
    );
  });

  it('carries no onboarding id on another route', () => {
    runtimeStore.set(
      makeRuntimeState({ currentRoute: 'projects', selectedOnboardingId: 'ent-cui' }),
    );

    expect(routeParamsOf(get(runtimeStore)).onboardingId).toBeUndefined();
  });

  it('keeps a run opened by its project in the address the layout writes', () => {
    // Arrange: the explorer opens a project's onboarding without an onboarding id of its own
    window.history.replaceState(null, '', '/projects');

    // Act
    openProjectOnboarding(null, 'pm-mcp-clients');

    // Assert: the address the layout writes for the store still names the run
    const address = addressOfState(get(runtimeStore));
    expect(address.onboardingId).toBe('pm-mcp-clients');
    expect(formatAddress(address)).toBe('/projects/onboarding/pm-mcp-clients');
    expect(window.location.pathname).toBe('/projects/onboarding/pm-mcp-clients');
  });
});

/** The route a view opens, and the identifiers the store keeps for it. */
describe('the identifiers a route carries', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/overview');
    runtimeStore.set(
      makeRuntimeState({
        startProjectId: 'shown-project',
        selectedPlanId: 'shown-plan',
        selectedEpicId: 'shown-epic',
      }),
    );
  });

  it("replaces for a plan a column lists beside the open epic, and pushes for the epic's own plan", () => {
    // Arrange: the address reads both alike, a plan one level below an epic
    window.history.replaceState(null, '', '/epics/relay');
    const entries = window.history.length;

    // Act: the project's column names the sibling; the epic's page names nothing
    openPlanView('beside', null, 'replace');
    const afterSibling = window.history.length;
    window.history.replaceState(null, '', '/epics/relay');
    openPlanView('child');

    // Assert
    expect(afterSibling).toBe(entries);
    expect(window.history).toHaveLength(entries + 1);
    expect(window.location.pathname).toBe('/plans/child');
  });

  it('replaces for an epic a column lists beside the open plan of no epic', () => {
    window.history.replaceState(null, '', '/plans/alone');
    const entries = window.history.length;

    openEpicView('relay', 'replace');

    expect(window.history).toHaveLength(entries);
    expect(window.location.pathname).toBe('/epics/relay');
  });

  it.each([
    ['start', { projectId: 'p-1', entryId: 'e-1' }, { startProjectId: 'p-1', startEntryId: 'e-1' }],
    [
      'plan',
      { planId: 'fix', taskId: 'TASK-3' },
      { selectedPlanId: 'fix', selectedTaskId: 'TASK-3' },
    ],
    ['epic', { epicId: 'relay' }, { selectedEpicId: 'relay' }],
    ['decomposition', { epicId: 'relay' }, { selectedEpicId: 'relay' }],
    ['decision', { decisionId: 'Q-7' }, { selectedDecisionId: 'Q-7' }],
    ['project', { projectId: 'p-1' }, { selectedProjectId: 'p-1' }],
    ['designer', { projectId: 'p-1' }, { designerProjectId: 'p-1' }],
  ] as [AppRoute, RouteParams, Record<string, unknown>][])(
    'opens %s with the identifiers it names',
    (route, params, expected) => {
      // Act
      pushRoute(route, params);

      // Assert
      expect(get(runtimeStore)).toMatchObject({ currentRoute: route, ...expected });
    },
  );

  it.each([
    ['start', { startProjectId: 'shown-project', startEntryId: null }],
    ['plan', { selectedPlanId: 'shown-plan', selectedTaskId: null }],
    ['epic', { selectedEpicId: 'shown-epic' }],
    ['reports', { selectedReportDetailPlanId: null }],
    ['decisions', { selectedDecisionId: null }],
    ['projects', { selectedProjectId: null }],
    ['designer', { designerProjectId: null }],
  ] as [AppRoute, Record<string, unknown>][])(
    'opens %s without identifiers on the one shown, or on none',
    (route, expected) => {
      // Act
      pushRoute(route);

      // Assert
      expect(get(runtimeStore)).toMatchObject({ currentRoute: route, ...expected });
    },
  );

  it('opens an epic decomposition under the project it belongs to', () => {
    // Act
    openEpicDecomposition('relay', 'pm-mcp-clients');

    // Assert
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'decomposition',
      selectedEpicId: 'relay',
      selectedProjectId: 'pm-mcp-clients',
    });
  });
});

/** The machine settings a screen changes, against the revision the store read. */
describe('the machine settings the store writes', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.restoreAllMocks();
    runtimeStore.set(makeRuntimeState({ machineSettings: { revision: 4 } as never }));
  });

  it('reports a token the runtime refused, and reads nothing back', async () => {
    // Arrange
    const refusal = new Error('cli_only');
    vi.spyOn(apiClient, 'setCredential').mockRejectedValue(refusal);
    const reread = vi.spyOn(apiClient, 'getMachineSettings');

    // Act
    const result = await storeCredential('github', 'ghp_new');

    // Assert
    expect(result).toEqual({
      ok: false,
      cause: actFailureReason(refusal, ''),
      kindFailed: false,
      refreshFailed: false,
    });
    expect(reread).not.toHaveBeenCalled();
  });

  it('records the kind of a replaced token against the revision it read', async () => {
    // Arrange
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    const kind = vi
      .spyOn(apiClient, 'updateMachineSetting')
      .mockResolvedValue({ applied: true } as never);
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);

    // Act
    const result = await storeCredential('github', 'ghp_new', 'pat');

    // Assert
    expect(kind).toHaveBeenCalledWith('credential:github', 'pat', 4);
    expect(result).toEqual({ ok: true, cause: '', kindFailed: false, refreshFailed: false });
    expect(get(runtimeStore).machineSettings?.revision).toBe(5);
  });

  it('reads the speech role with the machine settings, and keeps the last role when its read fails', async () => {
    // Arrange
    const role = { methods: [{ method: 'browser', allowed: true, available: true }] };
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);
    const speech = vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValueOnce(role);

    // Act
    await loadMachineSettings();

    // Assert
    await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(role));

    speech.mockRejectedValueOnce(new Error('network_offline'));
    const settings = await loadMachineSettings();
    expect(settings?.revision).toBe(5);
    await vi.waitFor(() => expect(speech).toHaveBeenCalledTimes(2));
    expect(get(runtimeStore).machineSpeech).toEqual(role);
  });

  it('answers the machine settings without waiting for the speech role', async () => {
    // Arrange: a read of the role that does not answer before the settings do
    let answerRole: (role: { methods: [] }) => void = () => {};
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 6 } as never);
    const role = new Promise<{ methods: [] }>((resolve) => (answerRole = resolve));
    vi.spyOn(apiClient, 'getMachineSpeech').mockReturnValue(role);

    // Act
    const settings = await loadMachineSettings();

    // Assert
    expect(settings?.revision).toBe(6);
    expect(get(runtimeStore).machineSettings?.revision).toBe(6);
    answerRole({ methods: [] });
    await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual({ methods: [] }));
  });

  describe('the speech role for a page with a field to dictate into', () => {
    const role = { methods: [{ method: 'local', allowed: true, available: true }] };

    beforeEach(() => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      runtimeStore.update((s) => ({ ...s, machineSpeech: undefined }));
    });

    it('is read once, however many fields ask', async () => {
      const speech = vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue(role);
      await Promise.all([ensureMachineSpeech(), ensureMachineSpeech()]);
      await ensureMachineSpeech();
      expect(speech).toHaveBeenCalledOnce();
      expect(get(runtimeStore).machineSpeech).toEqual(role);
    });

    it('is read again by the next page after a read that failed', async () => {
      const speech = vi
        .spyOn(apiClient, 'getMachineSpeech')
        .mockRejectedValueOnce(new Error('network_offline'))
        .mockResolvedValue(role);
      await ensureMachineSpeech();
      await ensureMachineSpeech();
      expect(speech).toHaveBeenCalledTimes(2);
      expect(get(runtimeStore).machineSpeech).toEqual(role);
    });

    it.each([
      ['settings.changed', MACHINE_SETTING_CHANGED],
      ['reset', {}],
    ])('is read again on %s, also where the settings cannot be read', async (event, payload) => {
      const none = { methods: [] };
      runtimeStore.update((s) => ({ ...s, machineSpeech: role }));
      vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new Error('network_offline'));
      vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue(none);
      handleRuntimeEvent(event, payload);
      await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(none));
    });
  });

  describe('the speech role over a lost pairing and a lost connection', () => {
    const role = { methods: [{ method: 'local', allowed: true, available: true }] };
    const none = { methods: [] };

    beforeEach(() => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      runtimeStore.update((s) => ({ ...s, machineSpeech: undefined }));
    });

    it('is forgotten with the pairing, also by a read still under way', async () => {
      const hook = vi.spyOn(apiClient, 'setOnRevoked');
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
      await initRuntime();
      const onRevoked = hook.mock.calls[0][0] as unknown as (info: string) => void;
      let answer: (value: typeof role) => void = () => {};
      vi.spyOn(apiClient, 'getMachineSpeech')
        .mockReturnValueOnce(new Promise((resolve) => (answer = resolve)))
        .mockResolvedValue(none);
      runtimeStore.update((s) => ({ ...s, machineSpeech: undefined }));
      const early = ensureMachineSpeech();

      onRevoked('unauthorized');
      const later = ensureMachineSpeech();
      answer(role);
      await Promise.all([early, later]);
      expect(get(runtimeStore).machineSpeech).toEqual(none);

      onRevoked('unauthorized');
      expect(get(runtimeStore).machineSpeech).toBeUndefined();
    });

    it('is read when the stream comes back, where the first read failed', async () => {
      vi.spyOn(apiClient, 'getMachineSpeech')
        .mockRejectedValueOnce(new Error('network_offline'))
        .mockResolvedValue(role);
      await ensureMachineSpeech();
      handleRuntimeEvent('reset', {});
      await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(role));
    });

    it('takes no first answer from before a change of settings that cannot be read', async () => {
      let answer: (value: typeof role) => void = () => {};
      vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new Error('network_offline'));
      vi.spyOn(apiClient, 'getMachineSpeech')
        .mockReturnValueOnce(new Promise((resolve) => (answer = resolve)))
        .mockResolvedValue(none);
      const first = ensureMachineSpeech();
      handleRuntimeEvent('settings.changed', MACHINE_SETTING_CHANGED);
      await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(none));
      answer(role);
      await first;
      expect(get(runtimeStore).machineSpeech).toEqual(none);
    });
  });

  it('drops the answer of a read of the speech role that a later read overtook', async () => {
    // Arrange: the first read answers after the second
    const before = { methods: [{ method: 'browser', allowed: true, available: true }] };
    const after = { methods: [{ method: 'browser', allowed: false, available: false }] };
    let answerFirst: (role: typeof before) => void = () => {};
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);
    vi.spyOn(apiClient, 'getMachineSpeech')
      .mockReturnValueOnce(new Promise((resolve) => (answerFirst = resolve)) as never)
      .mockResolvedValueOnce(after as never);

    // Act
    await loadMachineSettings();
    await loadMachineSettings();
    await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(after));
    answerFirst(before);
    await Promise.resolve();

    // Assert
    expect(get(runtimeStore).machineSpeech).toEqual(after);
  });

  it.each([
    ['transcribe_browser', 'browser'],
    ['transcribe_provider', 'provider'],
  ])(
    'takes the method of the withdrawn consent %s out of use when the role cannot be read again',
    async (kind, method) => {
      // Arrange
      const other = method === 'browser' ? 'provider' : 'browser';
      runtimeStore.update((s) => ({
        ...s,
        machineSpeech: {
          methods: [
            { method, allowed: true, available: true },
            { method: other, allowed: true, available: true },
          ],
        } as never,
      }));
      vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);
      const speech = vi
        .spyOn(apiClient, 'getMachineSpeech')
        .mockRejectedValue(new Error('network_offline'));

      // Act
      await withdrawConsent('con-speech', kind);
      await vi.waitFor(() => expect(speech).toHaveBeenCalled());

      // Assert
      expect(get(runtimeStore).machineSpeech?.methods).toEqual([
        { method, allowed: true, available: false, reason: 'consent_missing' },
        { method: other, allowed: true, available: true },
      ]);
    },
  );

  it('drops a read from before a withdrawal when the settings cannot be read again', async () => {
    // Arrange: a read of the role is under way when the consent is withdrawn
    const before = { methods: [{ method: 'browser', allowed: true, available: true }] };
    let answerBefore: (role: typeof before) => void = () => {};
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce({ revision: 5 } as never)
      .mockRejectedValueOnce(new Error('network_offline'));
    vi.spyOn(apiClient, 'getMachineSpeech').mockReturnValueOnce(
      new Promise((resolve) => (answerBefore = resolve)) as never,
    );
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    runtimeStore.update((s) => ({ ...s, machineSpeech: before as never }));

    // Act
    await loadMachineSettings();
    await withdrawConsent('con-browser', 'transcribe_browser');
    answerBefore(before);
    await new Promise<void>((resolve) => queueMicrotask(resolve));

    // Assert
    expect(get(runtimeStore).machineSpeech?.methods).toEqual([
      { method: 'browser', allowed: true, available: false, reason: 'consent_missing' },
    ]);
  });

  it('reads the role again after an onboarding step while its first read is under way', async () => {
    // Arrange: the first read answers last, with the role from before the step
    const before = { methods: [{ method: 'browser', allowed: true, available: true }] };
    const after = { methods: [{ method: 'browser', allowed: false, available: false }] };
    let answerBefore: (role: typeof before) => void = () => {};
    runtimeStore.update((s) => ({ ...s, machineSpeech: undefined }));
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);
    vi.spyOn(apiClient, 'getOnboardingState').mockRejectedValue(new Error('not needed'));
    vi.spyOn(apiClient, 'getMachineSpeech')
      .mockReturnValueOnce(new Promise((resolve) => (answerBefore = resolve)) as never)
      .mockResolvedValueOnce(after as never);

    // Act
    await loadMachineSettings();
    handleRuntimeEvent('progress.changed', { scope: MACHINE_SCOPE, done: 5, of: 7 });
    await vi.waitFor(() => expect(get(runtimeStore).machineSpeech).toEqual(after));
    answerBefore(before);
    await new Promise<void>((resolve) => queueMicrotask(resolve));

    // Assert
    expect(get(runtimeStore).machineSpeech).toEqual(after);
  });

  it('keeps a checked local model in use when the consent to look for one is withdrawn', async () => {
    // Arrange
    const role = { methods: [{ method: 'local', allowed: true, available: true }] };
    runtimeStore.update((s) => ({ ...s, machineSpeech: role as never }));
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ revision: 5 } as never);
    const speech = vi
      .spyOn(apiClient, 'getMachineSpeech')
      .mockRejectedValue(new Error('network_offline'));

    // Act
    await withdrawConsent('con-model', 'scan_speech_model');
    await vi.waitFor(() => expect(speech).toHaveBeenCalled());

    // Assert
    expect(get(runtimeStore).machineSpeech).toEqual(role);
  });

  it('keeps a stored token when its kind and the read-back fail', async () => {
    // Arrange
    vi.spyOn(apiClient, 'setCredential').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'updateMachineSetting').mockRejectedValue(new Error('conflict'));
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new Error('network_offline'));

    // Act
    const result = await storeCredential('github', 'ghp_new', 'pat');

    // Assert
    expect(result).toEqual({ ok: true, cause: '', kindFailed: true, refreshFailed: true });
  });

  it('keeps the refusal’s code when the runtime refuses a setting at no revision', async () => {
    // Arrange: the store has read no settings yet, so the change applies to revision 0
    runtimeStore.set(makeRuntimeState({ machineSettings: null }));
    const update = vi
      .spyOn(apiClient, 'updateMachineSetting')
      .mockRejectedValue(new Error('invalid_value'));

    // Act
    const result = await updateMachineSetting('documents_mode', 'copy');

    // Assert: nothing was applied, and the page can name the rule the value missed.
    expect(result).toEqual({
      applied: false,
      conflict: false,
      revision: 0,
      errorCode: 'invalid_value',
    });
    expect(update).toHaveBeenCalledWith('documents_mode', 'copy', 0);
  });

  it('says a consent was not withdrawn when the runtime refuses its id', async () => {
    // Arrange
    const withdraw = vi
      .spyOn(apiClient, 'withdrawConsent')
      .mockRejectedValue(new Error('target_not_found'));

    // Act
    const result = await withdrawConsent('con-telemetry', 'telemetry');

    // Assert: the record is addressed by its id alone, never by its kind or a revision
    expect(result).toBe(false);
    expect(withdraw).toHaveBeenCalledWith('con-telemetry');
  });

  it('reads the settings again and treats a withdrawal answered 404 as done', async () => {
    // Arrange: another client withdrew the consent, so the runtime no longer holds its id.
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    const withdraw = vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(absent);
    const read = vi
      .spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValue({ revision: 5, consents: [] } as never);
    vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue({ methods: [] } as never);

    // Act
    const result = await withdrawConsent('con-telemetry', 'telemetry');

    // Assert: the settings are read again and the consent is gone for this page.
    expect(result).toBe(true);
    expect(withdraw).toHaveBeenCalledWith('con-telemetry');
    expect(read).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).machineSettings?.revision).toBe(5);
  });
});

/**
 * The decision announcer (`decisions.adoc#announce`): one notification for what is new, none for
 * what a start, a reload or a reconnect finds by reading everything again, and none for a decision
 * answered before its window closed. It is driven with a fake clock and a fake browser.
 */
describe('the decision announcer', () => {
  /** One notification the fake browser was asked to show. */
  interface Shown {
    title: string;
    onclick: () => void;
  }

  let shown: Shown[];
  let opened: string[];
  let openList: ReturnType<typeof vi.fn<() => void>>;

  beforeEach(() => {
    vi.useFakeTimers();
    shown = [];
    opened = [];
    openList = vi.fn<() => void>();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  /**
   * @param permission the permission the browser gave
   * @param openDecisions the decisions the silent prime reads
   * @param visible whether the tab stands in front
   * @returns the announcer under test, over the fake clock and the fake browser
   */
  function announcer(
    permission: 'granted' | 'denied' = 'granted',
    openDecisions: ReadonlyArray<{ id: string }> = [],
    visible = false,
  ) {
    return createDecisionAnnouncer({
      permission: () => permission,
      visible: () => visible,
      openDecisions: async () => openDecisions,
      notify: (notification) => shown.push(notification),
      openList,
      openDecision: (id) => opened.push(id),
      setTimer: (callback, ms) => setTimeout(callback, ms),
      clearTimer: (timer) => clearTimeout(timer),
    });
  }

  it('raises none for what a start, a reload or a reconnect finds by reading everything again', async () => {
    // Arrange: the prime of a reconnect reads two open decisions.
    const view = announcer('granted', [{ id: 'dec-1' }, { id: 'dec-2' }]);

    // Act: both are named by events after the prime, as a re-read of the same list does.
    await view.prime();
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert: the primed set is silent; only an unannounced decision is announced.
    expect(shown).toEqual([]);
  });

  it.each([
    ['holds the decision', async () => [{ id: 'dec-1' }], []],
    ['does not hold it', async () => [{ id: 'dec-9' }], ['one asks a decision']],
    [
      'cannot be read',
      async () => {
        throw new ClientError('network_offline');
      },
      ['one asks a decision'],
    ],
  ])(
    'waits with what a returned stream replays for the list, which %s',
    async (_case, list, titles) => {
      const read = Promise.withResolvers<void>();
      const view = createDecisionAnnouncer({
        permission: () => 'granted',
        visible: () => false,
        openDecisions: async () => {
          await read.promise;
          return await list();
        },
        notify: (notification) => shown.push(notification),
        openList,
        openDecision: (id) => opened.push(id),
        setTimer: (callback, ms) => setTimeout(callback, ms),
        clearTimer: (timer) => clearTimeout(timer),
      });
      const primed = view.prime();

      view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
      vi.advanceTimersByTime(DECISION_BURST_MS);
      expect(shown).toEqual([]);
      read.resolve();
      await primed;

      expect(shown.map((notification) => notification.title)).toEqual(titles);
    },
  );

  it('keeps an arrival of before the prime, whatever its list holds', async () => {
    const view = announcer('granted', [{ id: 'dec-1' }]);
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });

    await view.prime();
    vi.advanceTimersByTime(DECISION_BURST_MS);

    expect(shown.map((notification) => notification.title)).toEqual(['one asks a decision']);
  });

  /**
   * @returns an announcer whose prime still reads, and the act that lets it read a list that holds
   *   none of the arrivals
   */
  function announcerWhilePriming() {
    const read = Promise.withResolvers<void>();
    const view = createDecisionAnnouncer({
      permission: () => 'granted',
      visible: () => false,
      openDecisions: async () => {
        await read.promise;
        return [];
      },
      notify: (notification) => shown.push(notification),
      openList,
      openDecision: (id) => opened.push(id),
      setTimer: (callback, ms) => setTimeout(callback, ms),
      clearTimer: (timer) => clearTimeout(timer),
    });
    const primed = view.prime();
    return {
      view,
      finishPrime: async () => {
        read.resolve();
        await primed;
      },
    };
  }

  it('keeps a burst that ended while the prime read apart from the window that opened after it', async () => {
    // Arrange: the first burst ends at one second, while the prime still reads.
    const { view, finishPrime } = announcerWhilePriming();
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS + 100);

    // Act: the next decision arrives after that second, and the prime ends inside its window.
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(400);
    await finishPrime();

    // Assert: the burst that had ended shows alone; the later window is still open.
    expect(shown.map((notification) => notification.title)).toEqual(['one asks a decision']);

    // Act: a third decision arrives within the second of the second one.
    vi.advanceTimersByTime(500);
    view.decisionOpened({ id: 'dec-3', subject: 'plan three' });
    vi.advanceTimersByTime(99);
    expect(shown).toHaveLength(1);
    vi.advanceTimersByTime(1);

    // Assert: the two of one second make one notification, at the end of their own window.
    expect(shown.map((notification) => notification.title)).toEqual([
      'one asks a decision',
      '2 decisions wait for you',
    ]);
  });

  it('leaves no timer of a delayed burst behind when the pairing ends', async () => {
    // Arrange: a burst ended while the prime read, and a second window opened before the prime ended.
    const { view, finishPrime } = announcerWhilePriming();
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS + 100);
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(400);
    await finishPrime();

    // Act: the pairing ends, and the first decision after it arrives.
    view.pairingEnded();
    view.decisionOpened({ id: 'dec-3', subject: 'plan three' });
    vi.advanceTimersByTime(DECISION_BURST_MS - 1);

    // Assert: the window that ended with the pairing cuts nothing off the second of the new one.
    expect(shown.map((notification) => notification.title)).not.toContain('three asks a decision');
    vi.advanceTimersByTime(1);
    expect(shown.map((notification) => notification.title)).toContain('three asks a decision');
  });

  it('gives the first decision after an ended pairing a whole second of its own', () => {
    const view = announcer();
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS - 100);

    view.pairingEnded();
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(DECISION_BURST_MS - 1);
    expect(shown).toEqual([]);
    vi.advanceTimersByTime(1);

    expect(shown.map((notification) => notification.title)).toEqual(['two asks a decision']);
  });

  it('announces the first decision the prime did not find', async () => {
    // Arrange
    const view = announcer('granted', [{ id: 'dec-1' }]);
    await view.prime();

    // Act
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert
    expect(shown.map((notification) => notification.title)).toEqual(['two asks a decision']);
  });

  it('announces a decision whose id another scope uses already, and opens that one', async () => {
    const view = announcer('granted', [
      { id: 'Q-001', scope: 'plan', address: 'one/Q-001' } as { id: string },
    ]);
    await view.prime();

    view.decisionOpened({ id: 'Q-001', scope: 'plan', address: 'two/Q-001', subject: 'plan two' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    expect(shown.map((notification) => notification.title)).toEqual(['two asks a decision']);
    shown[0].onclick();
    expect(opened).toEqual(['two/Q-001']);
  });

  it('keeps a decision in the burst when one of its id closes in another scope', () => {
    const view = announcer();
    view.decisionOpened({ id: 'Q-001', scope: 'plan', address: 'one/Q-001', subject: 'plan one' });
    view.decisionOpened({ id: 'Q-001', scope: 'plan', address: 'two/Q-001', subject: 'plan two' });

    view.decisionClosed({ id: 'Q-001', scope: 'plan', address: 'one/Q-001' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    expect(shown.map((notification) => notification.title)).toEqual(['two asks a decision']);
  });

  it('keeps a decision of a known scope in the burst when a close names no scope', () => {
    const view = announcer();
    view.decisionOpened({ id: 'Q-001', scope: 'plan', address: 'one/Q-001', subject: 'plan one' });

    view.decisionClosed({ id: 'Q-001' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    expect(shown.map((notification) => notification.title)).toEqual(['one asks a decision']);
  });

  it('makes one notification for three decisions within one second, which opens the list', () => {
    // Arrange
    const view = announcer();

    // Act: the three arrive inside the first window.
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(300);
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(300);
    view.decisionOpened({ id: 'dec-3', subject: 'plan three' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert: one title for the three, and its click opens the list of open decisions.
    expect(shown.map((notification) => notification.title)).toEqual(['3 decisions wait for you']);
    shown[0].onclick();
    expect(openList).toHaveBeenCalledOnce();
    expect(opened).toEqual([]);
  });

  it('makes one notification for a single decision, which opens that decision', () => {
    // Arrange
    const view = announcer();

    // Act
    view.decisionOpened({ id: 'dec-9', subject: 'plan Rebase onto main' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert: the title names the subject alone, never the decision's content.
    expect(shown.map((notification) => notification.title)).toEqual([
      'Rebase onto main asks a decision',
    ]);
    shown[0].onclick();
    expect(opened).toEqual(['dec-9']);
    expect(openList).not.toHaveBeenCalled();
  });

  it('names a waiver as a waiver in the single notification', () => {
    // Arrange
    const view = announcer();

    // Act
    view.decisionOpened({ id: 'dec-w', subject: 'plan Release', is_waiver: true });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert
    expect(shown.map((notification) => notification.title)).toEqual(['Release asks for a waiver']);
  });

  it('drops a decision answered before its notification shows', () => {
    // Arrange
    const view = announcer();

    // Act: the decision closes inside the window it opened.
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    view.decisionClosed({ id: 'dec-1' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert
    expect(shown).toEqual([]);
  });

  it('opens a new window after the burst showed, and never announces a decision twice', () => {
    // Arrange: the window does not slide, so a steady stream still announces.
    const view = announcer();

    // Act
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS);
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS);
    view.decisionOpened({ id: 'dec-2', subject: 'plan two' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert: the repeat of a decision already announced adds nothing.
    expect(shown.map((notification) => notification.title)).toEqual([
      'one asks a decision',
      'two asks a decision',
    ]);
  });

  it('shows nothing while the browser gave no permission', () => {
    // Arrange
    const view = announcer('denied');

    // Act
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert
    expect(shown).toEqual([]);
  });

  it('shows nothing while the tab stands in front', () => {
    // Arrange: the app's own notice, badge and tab title carry the arrival on the page itself.
    const view = announcer('granted', [], true);

    // Act
    view.decisionOpened({ id: 'dec-1', subject: 'plan one' });
    vi.advanceTimersByTime(DECISION_BURST_MS);

    // Assert
    expect(shown).toEqual([]);
  });

  it('changes nothing for an event the runtime never sends (D2)', () => {
    // Arrange: a plan is on screen
    window.history.pushState(null, '', '/plans/pln-1');
    adoptRouteFromLocation();
    const before = get(runtimeStore);

    // Act: an event named like a deletion, which the catalogue does not carry
    handleRuntimeEvent('plan.deleted', { plan_id: 'pln-1', title: 'Fix relay' });

    // Assert: the address and the whole state are what they were
    expect(window.location.pathname).toBe('/plans/pln-1');
    expect(get(runtimeStore)).toEqual(before);
  });

  it('keeps an answered decision in view when its closure follows (D2)', () => {
    // Arrange: the operator is looking at a decision, in the order the mock sends
    window.history.pushState(null, '', '/decisions/dec-1');
    adoptRouteFromLocation();
    expect(get(runtimeStore).currentRoute).toBe('decision');

    // Act: the answer arrives, then the closure of the same decision
    handleRuntimeEvent('decision.answered', decisionEvent('dec-1', { channel: 'web' }));
    handleRuntimeEvent('decision.closed', decisionEvent('dec-1', { closure: 'answered' }));

    // Assert: the view owns the decision, so the address stays and nothing says it is gone
    expect(window.location.pathname).toBe('/decisions/dec-1');
    expect(get(runtimeStore).currentRoute).toBe('decision');
    expect(get(runtimeStore).selectedDecisionId).toBe('dec-1');
    expect(get(runtimeStore).quietNavigationNotice ?? '').not.toContain('no longer exists');
  });

  it('falls back to the ended work for a deleted plan, and says that it is gone (D2)', async () => {
    // Arrange: the cleanup deleted the plan on screen
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/plans/pln-1');
    adoptRouteFromLocation();
    runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'pln-1',
        title: 'Fix Relay',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      } as unknown as ProcessTree,
    }));
    vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0001', deleted: 4 });

    // Assert: the project's ended work, and who decided and when stay unsaid: nothing names them
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(window.location.pathname).toBe('/overview');
    expect(window.location.search).toBe('?project=pm-mcp-clients&mode=ended');
    expect(get(runtimeStore).quietNavigationNotice).toContain('Fix Relay no longer exists');
  });

  it('goes to the unscoped ended work when the deleted plan is not the cached one (D3, L3-3)', async () => {
    // Arrange: plan A is deleted while the cache holds plan B, a project stays selected and the
    // lens still names an earlier project
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/plans/pln-1');
    adoptRouteFromLocation();
    runtimeStore.update((s) => ({
      ...s,
      lensMode: null,
      lensProject: 'stale-lens-project',
      selectedProjectId: 'pm-mcp-clients',
      currentProcessTree: {
        plan_id: 'pln-2',
        title: 'Another Plan',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      } as unknown as ProcessTree,
    }));
    vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0003', deleted: 1 });

    // Assert: the ended work, never a project taken from the selection, the cached plan or the lens
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(window.location.pathname).toBe('/overview');
    expect(window.location.search).toBe('?mode=ended');
    expect(get(runtimeStore).lensProject).toBeNull();
  });

  it('names the deleted plan by its id when the cache holds another plan (D3, L3-6)', async () => {
    // Arrange: the notice for plan A, while the cache still holds plan B
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/plans/pln-1');
    adoptRouteFromLocation();
    runtimeStore.update((s) => ({
      ...s,
      lensMode: null,
      lensProject: null,
      currentProcessTree: {
        plan_id: 'pln-2',
        title: 'Another Plan',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
      } as unknown as ProcessTree,
    }));
    vi.spyOn(apiClient, 'getPlanProcess').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0004', deleted: 1 });

    // Assert: the deleted plan's own id, never the cached plan's title
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    const notice = get(runtimeStore).quietNavigationNotice ?? '';
    expect(notice).toContain('pln-1 no longer exists');
    expect(notice).not.toContain('Another Plan');
  });

  it('names a deleted epic by its title, never by the resource’s display_name', async () => {
    // Arrange: a plan of another project is still cached when the epic is on screen
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/epics/ep-1');
    adoptRouteFromLocation();
    runtimeStore.update((s) => ({
      ...s,
      lensMode: null,
      lensProject: null,
      currentProcessTree: {
        plan_id: 'other-plan',
        title: 'Other project’s plan',
        project: { project_id: 'another-project', display_name: 'another-project' },
      } as unknown as ProcessTree,
      currentEpicResource: {
        epic_id: 'ep-1',
        project_id: 'pm-mcp-clients',
        // The project's display name, which must never stand in for the epic's title.
        display_name: 'The Project’s Display Name',
      } as unknown as EpicResource,
      currentEpicTitle: { epicId: 'ep-1', title: 'UI Overhaul' },
    }));
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0001' });

    // Assert: the epic's own project, and its own title, never the cached plan's or display_name
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    expect(window.location.search).toBe('?project=pm-mcp-clients&mode=ended');
    const notice = get(runtimeStore).quietNavigationNotice ?? '';
    expect(notice).toContain('UI Overhaul no longer exists');
    expect(notice).not.toContain('The Project’s Display Name');
  });

  it('names a deleted epic by its id when the title is unknown, never by display_name', async () => {
    // Arrange
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/epics/ep-9');
    adoptRouteFromLocation();
    runtimeStore.update((s) => ({
      ...s,
      lensMode: null,
      lensProject: null,
      currentEpicResource: {
        epic_id: 'ep-9',
        project_id: 'pm-mcp-clients',
        display_name: 'The Project’s Display Name',
      } as unknown as EpicResource,
      currentEpicTitle: null,
    }));
    vi.spyOn(apiClient, 'getEpicResource').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0002' });

    // Assert
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('overview'));
    const notice = get(runtimeStore).quietNavigationNotice ?? '';
    expect(notice).toContain('ep-9 no longer exists');
    expect(notice).not.toContain('The Project’s Display Name');
  });

  it('falls back to the reports list for a deleted report, and says that it is gone (D2)', async () => {
    // Arrange
    const absent = Object.assign(new Error('target_not_found'), { status: 404 });
    window.history.pushState(null, '', '/reports/rep-1');
    adoptRouteFromLocation();
    vi.spyOn(apiClient, 'getReport').mockRejectedValue(absent);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0001' });

    // Assert
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('reports'));
    expect(window.location.pathname).toBe('/reports');
    expect(get(runtimeStore).quietNavigationNotice).toContain('rep-1 no longer exists');
  });

  it('falls back to its plan for a deleted task, and says that it is gone (D2)', async () => {
    // Arrange
    window.history.pushState(null, '', '/plans/pln-1/tasks/tsk-1');
    adoptRouteFromLocation();
    vi.spyOn(apiClient, 'getPlanProcess').mockResolvedValue({
      plan_id: 'pln-1',
      nodes: [{ node_id: 'execute', leaf_tasks: [] }],
    } as unknown as ProcessTree);

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0001' });

    // Assert
    await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('plan'));
    expect(window.location.pathname).toBe('/plans/pln-1');
    expect(get(runtimeStore).quietNavigationNotice).toContain('tsk-1 no longer exists');
  });

  it('leaves the address alone when the re-probe still finds the object (D2)', async () => {
    // Arrange
    window.history.pushState(null, '', '/reports/rep-2');
    adoptRouteFromLocation();
    const present = vi
      .spyOn(apiClient, 'getReport')
      .mockResolvedValue({ id: 'rep-2', kind: 'completion' } as unknown as ReportItem);
    present.mockClear();

    // Act
    handleRuntimeEvent('cleanup.done', { job_id: 'cln-0001' });
    await vi.waitFor(() => expect(present).toHaveBeenCalled());

    // Assert
    expect(get(runtimeStore).currentRoute).toBe('report');
    expect(window.location.pathname).toBe('/reports/rep-2');
  });

  it('opens project onboarding with a dedicated address and restores run on reload', () => {
    openProjectOnboarding('ent-cui');
    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(get(runtimeStore).selectedOnboardingId).toBe('ent-cui');
    expect(window.location.pathname).toBe('/projects/onboarding/ent-cui');

    // Simulate reload at run's address
    adoptRouteFromLocation();
    expect(get(runtimeStore).currentRoute).toBe('project-onboarding');
    expect(get(runtimeStore).selectedOnboardingId).toBe('ent-cui');

    // Address of a project called onboard still opens the project
    window.history.pushState(null, '', '/projects/onboard');
    adoptRouteFromLocation();
    expect(get(runtimeStore).currentRoute).toBe('project');
    expect(get(runtimeStore).selectedProjectId).toBe('onboard');
  });

  it('sets chat open, turn, and keeps chat=open across subject targets via replace', () => {
    window.history.replaceState(null, '', '/plans/fix-relay');
    adoptRouteFromLocation();
    const pushSpy = vi.spyOn(window.history, 'pushState');
    const replaceSpy = vi.spyOn(window.history, 'replaceState');

    setChatOpen(true, 't-42');
    expect(get(runtimeStore).chatOpen).toBe(true);
    expect(get(runtimeStore).chatTurn).toBe('t-42');
    expect(window.location.pathname + window.location.search).toBe(
      '/plans/fix-relay?chat=open&turn=t-42',
    );
    expect(pushSpy).not.toHaveBeenCalled();
    expect(replaceSpy).toHaveBeenCalled();

    setChatTurn('t-99');
    expect(get(runtimeStore).chatTurn).toBe('t-99');
    expect(window.location.search).toBe('?chat=open&turn=t-99');

    // Opening a task of the same plan keeps chat=open
    openPlanView('fix-relay', 'task-1');
    expect(get(runtimeStore).chatOpen).toBe(true);
    expect(window.location.pathname).toBe('/plans/fix-relay/tasks/task-1');
    expect(window.location.search).toContain('chat=open');

    setChatOpen(false);
    expect(get(runtimeStore).chatOpen).toBe(false);
    expect(get(runtimeStore).chatTurn).toBeNull();
    expect(window.location.search).toBe('');
  });
});

describe('an object opened in place', () => {
  it('does not travel with a route the app pushes', () => {
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'plan',
        selectedPlanId: 'fix-relay',
        openObject: { kind: 'decision', id: 'Q-007' },
      }),
    );

    openPlanView('next-plan');

    expect(get(runtimeStore).selectedPlanId).toBe('next-plan');
    expect(get(runtimeStore).openObject).toBeNull();
  });

  it('does not carry a plan’s file into the next plan', () => {
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'plan',
        selectedPlanId: 'fix-relay',
        changeFile: 'pm-relay/pom.xml',
      }),
    );

    openPlanView('next-plan');

    expect(get(runtimeStore).changeFile).toBeNull();
  });
});

describe('the node of the plan’s process in the address', () => {
  /** @returns the `node=` the address bar names, or `null` */
  function nodeInAddress(): string | null {
    return new URLSearchParams(window.location.search).get('node');
  }

  /** @returns the `tab=` the address bar names, or `null` */
  function tabInAddress(): string | null {
    return new URLSearchParams(window.location.search).get('tab');
  }

  beforeEach(() => {
    runtimeStore.set(makeRuntimeState({ currentRoute: 'plan', selectedPlanId: 'fix-relay' }));
    window.history.replaceState({}, '', '/plans/fix-relay');
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('writes the selected node as node= by a replace, never a push', () => {
    const push = vi.spyOn(window.history, 'pushState');
    const replace = vi.spyOn(window.history, 'replaceState');

    selectPlanNode('execute');

    expect(nodeInAddress()).toBe('execute');
    expect(window.location.pathname).toBe('/plans/fix-relay');
    expect(push).not.toHaveBeenCalled();
    expect(replace).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).phaseNode).toBe('execute');
  });

  it('writes the path of ids from the plan down, and no follow=on', () => {
    window.history.replaceState({}, '', '/plans/fix-relay?follow=on');
    runtimeStore.update((s) => ({
      ...s,
      lensFollow: true,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'fix-relay',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
        current_phase: 'execute',
        phase_state: 'running',
        needs_operator: false,
        instance_version: 1,
        duration_seconds: 60,
        current_position_path: [],
        tokens_so_far: {
          total: 0,
          input: 0,
          output: 0,
          floor: false,
          tasks_total: 0,
          tasks_measured: 0,
          none_yet: true,
          not_measured: false,
        },
        nodes: [
          {
            node_id: 'execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 60,
            leaf_tasks: [],
            sub_nodes: [
              {
                node_id: 'land',
                title: 'land',
                kind: 'sub_workflow',
                state: 'running',
                run_count: 1,
                current_run: 1,
                duration_seconds: 30,
                leaf_tasks: [],
                sub_nodes: [],
              },
            ],
          },
        ],
      },
    }));

    selectPlanNode('land');

    expect(nodeInAddress()).toBe('execute/land');
    expect(new URLSearchParams(window.location.search).has('follow')).toBe(false);
    expect(get(runtimeStore).phaseNode).toBe('execute/land');
  });

  it('writes an engine id that carries the path slashes once, never the parent prefix twice', () => {
    runtimeStore.update((s) => ({
      ...s,
      currentProcessTree: {
        plan_id: 'fix-relay',
        title: 'fix-relay',
        project: { project_id: 'pm-mcp-clients', display_name: 'pm-mcp-clients' },
        current_phase: 'execute',
        phase_state: 'running',
        needs_operator: false,
        instance_version: 1,
        duration_seconds: 60,
        current_position_path: [],
        tokens_so_far: {
          total: 0,
          input: 0,
          output: 0,
          floor: false,
          tasks_total: 0,
          tasks_measured: 0,
          none_yet: true,
          not_measured: false,
        },
        nodes: [
          {
            node_id: 'phases.execute',
            title: 'execute',
            kind: 'phase',
            state: 'running',
            run_count: 1,
            current_run: 1,
            duration_seconds: 60,
            leaf_tasks: [],
            sub_nodes: [
              {
                node_id: 'phases.execute/execute.land',
                title: 'land',
                kind: 'sub_workflow',
                state: 'running',
                run_count: 1,
                current_run: 1,
                duration_seconds: 30,
                leaf_tasks: [],
                sub_nodes: [],
              },
            ],
          },
        ],
      },
    }));

    selectPlanNode('phases.execute/execute.land');

    expect(nodeInAddress()).toBe('phases.execute/execute.land');
    expect(get(runtimeStore).phaseNode).toBe('phases.execute/execute.land');
  });

  it('records the node without leaving the tab it is asked to keep', () => {
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');
    const replace = vi.spyOn(window.history, 'replaceState');

    selectPlanNode('refine', { keepTab: true });

    expect(replace).not.toHaveBeenCalled();
    expect(tabInAddress()).toBe('intent');
    expect(get(runtimeStore).phaseNode).toBe('refine');
    expect(get(runtimeStore).rememberedNode).toEqual({ planId: 'fix-relay', nodeId: 'refine' });
  });

  it('writes the node a kept tab recorded back on the return to Process', () => {
    window.history.replaceState({}, '', '/plans/fix-relay?tab=intent');
    selectPlanNode('refine', { keepTab: true });

    selectObjectTab('process');

    expect(nodeInAddress()).toBe('refine');
  });

  it('drops node= when nothing is selected', () => {
    selectPlanNode('execute');

    selectPlanNode(null);

    expect(nodeInAddress()).toBeNull();
    expect(get(runtimeStore).rememberedNode).toBeNull();
  });

  it.each(['intent', 'changes'] as const)('drops node= on the %s tab', (tab) => {
    selectPlanNode('execute');

    selectObjectTab(tab);

    expect(tabInAddress()).toBe(tab);
    expect(nodeInAddress()).toBeNull();
  });

  it.each(['intent', 'changes'] as const)(
    'clears the node from the store on the %s tab, so the layout cannot write it back',
    (tab) => {
      selectPlanNode('execute');

      selectObjectTab(tab);

      expect(get(runtimeStore).phaseNode).toBeNull();
      expect(addressOfState(get(runtimeStore)).node).toBeUndefined();
      expect(get(runtimeStore).rememberedNode).toEqual({ planId: 'fix-relay', nodeId: 'execute' });
    },
  );

  it('writes the remembered node back on the return to Process', () => {
    selectPlanNode('refine');
    selectObjectTab('intent');

    selectObjectTab('process');

    expect(nodeInAddress()).toBe('refine');
  });

  it('keeps the remembered node when a push clears the address’s node', () => {
    selectPlanNode('outline');
    pushRoute('plan', { planId: 'fix-relay' });
    expect(nodeInAddress()).toBeNull();

    selectObjectTab('process');

    expect(nodeInAddress()).toBe('outline');
    // The layout re-writes the address from the store, so the store must carry the node too.
    expect(get(runtimeStore).phaseNode).toBe('outline');
    expect(addressOfState(get(runtimeStore)).node).toBe('outline');
  });

  it('drops the remembered node when another plan opens', () => {
    selectPlanNode('execute');

    openPlanView('next-plan');
    selectObjectTab('process');

    expect(get(runtimeStore).rememberedNode).toBeNull();
    expect(nodeInAddress()).toBeNull();
  });

  it('drops the remembered node on a fresh open of the same plan', () => {
    selectPlanNode('execute');

    openPlanView('fix-relay');
    selectObjectTab('process');

    expect(get(runtimeStore).rememberedNode).toBeNull();
    expect(nodeInAddress()).toBeNull();
  });

  it('writes no node outside the plan’s address', () => {
    window.history.replaceState({}, '', '/overview');

    selectPlanNode('execute');

    expect(nodeInAddress()).toBeNull();
    expect(get(runtimeStore).rememberedNode).toBeNull();
  });
});

/**
 * A task is the plan's next level (`plan-view-interaction.adoc#layout`): opening it pushes its own
 * path, and returning through the plan's head pushes the plan's.
 */
describe('the task level', () => {
  /** @returns the `node=` the address bar names, or `null` */
  function nodeInAddress(): string | null {
    return new URLSearchParams(window.location.search).get('node');
  }

  beforeEach(() => {
    window.history.replaceState({}, '', '/plans/fix-relay?node=execute&follow=on');
    runtimeStore.set(
      makeRuntimeState({
        currentRoute: 'plan',
        selectedPlanId: 'fix-relay',
        phaseNode: 'execute',
        rememberedNode: { planId: 'fix-relay', nodeId: 'execute' },
        lensFollow: true,
      }),
    );
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('opens a task by a push, and ends the node and the follow mode with it', () => {
    const push = vi.spyOn(window.history, 'pushState');

    openTaskLevel('fix-relay', 'TASK-4');

    expect(push).toHaveBeenCalledTimes(1);
    expect(window.location.pathname).toBe('/plans/fix-relay/tasks/TASK-4');
    expect(window.location.search).toBe('');
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'task',
      selectedPlanId: 'fix-relay',
      selectedTaskId: 'TASK-4',
      phaseNode: null,
      rememberedNode: null,
      lensFollow: false,
    });
  });

  it('returns to the plan by a push, with the part a caller names', () => {
    openTaskLevel('fix-relay', 'TASK-4');
    const push = vi.spyOn(window.history, 'pushState');

    closeTaskLevel('fix-relay', 'refine');

    expect(push).toHaveBeenCalled();
    expect(window.location.pathname).toBe('/plans/fix-relay');
    expect(nodeInAddress()).toBe('refine');
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'plan',
      selectedTaskId: null,
      phaseNode: 'refine',
    });
  });

  it('returns to the plan without a node when no part is named', () => {
    openTaskLevel('fix-relay', 'TASK-4');

    closeTaskLevel('fix-relay');

    expect(window.location.pathname).toBe('/plans/fix-relay');
    expect(nodeInAddress()).toBeNull();
  });
});

/**
 * The shared stream of the shell, the counts it reads, and the list it keeps in step (`UA-043`..
 * `UA-045`, `UA-050`): a reconnect or a `reset` reads again, a count comes from a read, and Try
 * again never opens a second stream.
 */
describe('the shared stream and the counts', () => {
  let onState: ((state: EventStreamState) => void) | undefined;
  let onEvent: ((event: string, data: unknown) => void) | undefined;
  let unsubscribe: () => void;

  const ONE_ITEM = {
    page: 1,
    total_pages: 1,
    has_newer: false,
    has_older: false,
    total: 1,
    items: [{ kind: 'cleanup_due', blocks: 'nothing' }],
  };

  function serveRuntime(): void {
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(PAIRED_STATUS);
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue(ONE_ITEM as never);
    unsubscribe = vi.fn(() => {});
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      onEvent = handler;
      return unsubscribe;
    });
    vi.spyOn(apiClient, 'setOnStreamState').mockImplementation((callback) => {
      onState = callback;
    });
  }

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.restoreAllMocks();
    runtimeStore.set(makeRuntimeState());
    resetAttention();
    onState = undefined;
    onEvent = undefined;
  });

  afterEach(() => {
    stopRuntimeRecovery();
    vi.useRealTimers();
  });

  it('reads the lifecycle again when the stream comes back, so a drain that ended meanwhile leaves the frame', async () => {
    // Arrange: a drain the store knows, whose end the stream missed while it was away
    serveRuntime();
    await initRuntime();
    runtimeStore.update((s) => ({
      ...s,
      isDraining: true,
      drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
    }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'running',
    });

    // Act
    onState?.('reconnecting');
    onState?.('connected');

    // Assert: no line with Stop now is left over a runtime that works
    await vi.waitFor(() => expect(get(runtimeStore).isDraining).toBe(false));
    expect(get(runtimeStore).drainInfo).toBeNull();
  });

  it('keeps the later answer when an earlier read of the lifecycle is answered after it (review)', async () => {
    serveRuntime();
    await initRuntime();
    const answers: Array<(status: unknown) => void> = [];
    vi.spyOn(apiClient, 'getStatus').mockImplementation(
      () => new Promise((resolve) => answers.push(resolve as never)),
    );
    for (let i = 0; i < 2; i += 1) {
      onState?.('reconnecting');
      onState?.('connected');
      await vi.waitFor(() => expect(answers).toHaveLength(i + 1));
    }

    answers[1]({ ...PAIRED_STATUS, lifecycle_state: 'running' });
    answers[0]({ ...PAIRED_STATUS, lifecycle_state: 'draining', drain_remaining_items: ['a'] });
    // Both answers are taken up before the check.
    await Promise.all(vi.mocked(apiClient.getStatus).mock.results.map((read) => read.value));
    await Promise.resolve();

    expect(get(runtimeStore).isDraining).toBe(false);
  });

  it('takes up the earlier answer when the later read of the lifecycle fails (review)', async () => {
    serveRuntime();
    await initRuntime();
    runtimeStore.update((s) => ({ ...s, isDraining: true }));
    const reads: Array<{ resolve: (status: unknown) => void; reject: (err: Error) => void }> = [];
    vi.spyOn(apiClient, 'getStatus').mockImplementation(
      () => new Promise((resolve, reject) => reads.push({ resolve: resolve as never, reject })),
    );
    for (let i = 0; i < 2; i += 1) {
      onState?.('reconnecting');
      onState?.('connected');
      await vi.waitFor(() => expect(reads).toHaveLength(i + 1));
    }

    reads[1].reject(new Error('HTTP 503'));
    reads[0].resolve({ ...PAIRED_STATUS, lifecycle_state: 'running' });

    await vi.waitFor(() => expect(get(runtimeStore).isDraining).toBe(false));
  });

  it('shows a drain that began while the stream was away, without who asked for it', async () => {
    serveRuntime();
    await initRuntime();
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });

    onState?.('reconnecting');
    onState?.('connected');

    await vi.waitFor(() => expect(get(runtimeStore).isDraining).toBe(true));
    expect(get(runtimeStore).drainInfo).toEqual({ items: ['build of fix-relay'], count: 1 });
  });

  it.each([['drain_withdrawable'], ['can_withdraw']] as const)(
    'reads from the status that a drain cannot be withdrawn, under the member %s',
    async (member) => {
      // The contract writes `drain_withdrawable`; the mock writes `can_withdraw`.
      serveRuntime();
      await initRuntime();
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
        ...PAIRED_STATUS,
        lifecycle_state: 'draining',
        drain_remaining_count: 1,
        [member]: false,
      });

      onState?.('reconnecting');
      onState?.('connected');

      await vi.waitFor(() => expect(get(runtimeStore).drainInfo?.canWithdraw).toBe(false));
    },
  );

  it('forgets a withdrawn stop when the stream comes back to a runtime that drains again', async () => {
    serveRuntime();
    await initRuntime();
    runtimeStore.update((s) => ({ ...s, stopWithdrawn: true }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...PAIRED_STATUS,
      lifecycle_state: 'draining',
      drain_remaining_count: 1,
    });

    onState?.('reconnecting');
    onState?.('connected');

    await vi.waitFor(() => expect(get(runtimeStore).isDraining).toBe(true));
    expect(get(runtimeStore).stopWithdrawn).toBe(false);
  });

  it('reads the counts and the list again when the stream comes back, and on a reset', async () => {
    // Arrange: a paired start that opened the shared stream
    serveRuntime();
    const reports = vi.spyOn(apiClient, 'getReports');
    const decisions = vi.spyOn(apiClient, 'getDecisions');
    const needs = vi.spyOn(apiClient, 'getNeedsOperator');
    await initRuntime();
    reports.mockClear();
    decisions.mockClear();
    needs.mockClear();
    reports.mockResolvedValue({ ...EMPTY_REPORTS, unread_count: 3 });
    decisions.mockResolvedValue([{}, {}] as never);
    needs.mockResolvedValue(ONE_ITEM as never);

    // Act: the dropped stream is back
    onState?.('reconnecting');
    onState?.('connected');
    // Assert: what it missed is read, not announced
    await vi.waitFor(() => expect(reports).toHaveBeenCalled());
    expect(decisions).toHaveBeenCalled();
    expect(needs).toHaveBeenCalled();
    expect(get(runtimeStore).unreadReportsCount).toBe(3);
    expect(get(runtimeStore).openDecisionsCount).toBe(2);
    expect(get(attentionStore).total).toBe(1);

    // Act: the runtime says its history is gone
    reports.mockClear();
    decisions.mockClear();
    needs.mockClear();
    reports.mockResolvedValue({ ...EMPTY_REPORTS, unread_count: 4 });
    needs.mockResolvedValue({ ...ONE_ITEM, total: 2, items: ONE_ITEM.items } as never);
    onEvent?.('reset', {});

    // Assert: the same reads
    await vi.waitFor(() => expect(reports).toHaveBeenCalledTimes(1));
    expect(decisions).toHaveBeenCalled();
    expect(needs).toHaveBeenCalled();
    expect(get(runtimeStore).unreadReportsCount).toBe(4);
  });

  it('moves a count from a read, never by ±1, and coalesces a burst into one read', async () => {
    // Arrange
    const reports = vi.spyOn(apiClient, 'getReports').mockResolvedValue({
      ...EMPTY_REPORTS,
      unread_count: 5,
    });
    const decisions = vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([{}, {}, {}] as never);
    vi.spyOn(apiClient, 'getReport').mockImplementation(
      async (id) => ({ id, subject: `subject of ${id}` }) as unknown as ReportItem,
    );
    runtimeStore.set(makeRuntimeState({ unreadReportsCount: 9, openDecisionsCount: 9 }));

    // Act: three arrivals in one burst
    handleRuntimeEvent('report.sent', { report_id: 'a' });
    handleRuntimeEvent('report.sent', { report_id: 'b' });
    handleRuntimeEvent('report.sent', { report_id: 'c' });

    // Assert: one read, its value, and the notice still says what arrived
    await vi.waitFor(() => expect(get(runtimeStore).unreadReportsCount).toBe(5));
    expect(reports).toHaveBeenCalledTimes(1);
    await vi.waitFor(() => expect(get(runtimeStore).quietReportNotice).toBe('subject of c'));

    // Act: two reads of one report
    handleRuntimeEvent('report.read', {});
    handleRuntimeEvent('report.read', {});

    // Assert: one read, and the count is what the read answers
    await vi.waitFor(() => expect(reports).toHaveBeenCalledTimes(2));
    expect(get(runtimeStore).unreadReportsCount).toBe(5);

    // Act: one decision answered and closed
    handleRuntimeEvent('decision.answered', decisionEvent('Q-1', { channel: 'web' }));
    handleRuntimeEvent('decision.closed', decisionEvent('Q-1', { closure: 'answered' }));

    // Assert: one read, not two decrements
    await vi.waitFor(() => expect(decisions).toHaveBeenCalled());
    expect(decisions).toHaveBeenCalledTimes(1);
    expect(get(runtimeStore).openDecisionsCount).toBe(3);
  });

  it('announces a report with the subject the client writes from its kind and values', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getReport').mockResolvedValue({
      id: 'rep-1',
      from: {},
      kind: 'kit.updated',
      subject: 'served in the language of the runtime',
      subject_params: { item: 'Fancy MCP', release: '1.04' },
      created_at: '2026-10-15T03:00:00Z',
    } as ReportItem);

    handleRuntimeEvent('report.sent', { report_id: 'rep-1' });

    await vi.waitFor(() =>
      expect(get(runtimeStore).quietReportNotice).toBe('Fancy MCP updated to 1.04'),
    );
  });

  it('announces a report it cannot read without a subject', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getReport').mockRejectedValue(new Error('network_offline'));

    handleRuntimeEvent('report.sent', { report_id: 'rep-1' });

    await vi.waitFor(() =>
      expect(get(runtimeStore).quietReportNotice).toBe(translate('en', 'report.arrival.quiet')),
    );
  });

  it('counts every arrival of a report, also one with the words of the one before (WC-003)', async () => {
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
    vi.spyOn(apiClient, 'getReport').mockRejectedValue(new Error('network_offline'));

    handleRuntimeEvent('report.sent', { report_id: 'rep-1' });
    await vi.waitFor(() =>
      expect(get(runtimeStore).quietReportNotice).toBe(translate('en', 'report.arrival.quiet')),
    );
    const first = get(runtimeStore).quietReportSeq ?? 0;
    handleRuntimeEvent('report.sent', { report_id: 'rep-2' });

    await vi.waitFor(() => expect(get(runtimeStore).quietReportSeq).toBe(first + 1));
    expect(get(runtimeStore).quietReportNotice).toBe(translate('en', 'report.arrival.quiet'));
  });

  it('counts every arrival of a decision, also one with the words of the one before (WC-003)', async () => {
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getDecision').mockRejectedValue(new Error('network_offline'));

    handleRuntimeEvent('decision.opened', decisionEvent('Q-1'));
    await vi.waitFor(() =>
      expect(get(runtimeStore).quietDecisionNotice).toBe(translate('en', 'decision.arrival.quiet')),
    );
    const first = get(runtimeStore).quietDecisionSeq ?? 0;
    handleRuntimeEvent('decision.opened', decisionEvent('Q-2'));

    await vi.waitFor(() => expect(get(runtimeStore).quietDecisionSeq).toBe(first + 1));
    expect(get(runtimeStore).quietDecisionNotice).toBe(translate('en', 'decision.arrival.quiet'));
    await endTheBurst();
  });

  /** Lets the burst an opened decision began end: the app has one announcer, which every test shares. */
  async function endTheBurst(): Promise<void> {
    await vi.advanceTimersByTimeAsync(DECISION_BURST_MS);
  }

  /** Puts the tab in the background of a browser that may notify. @returns the notifications it shows */
  function inTheBackground(): { title: string; onclick: (() => void) | null }[] {
    vi.useFakeTimers();
    onTestFinished(() => {
      vi.unstubAllGlobals();
      vi.restoreAllMocks();
    });
    const shown: { title: string; onclick: (() => void) | null }[] = [];
    vi.stubGlobal(
      'Notification',
      class {
        static readonly permission = 'granted';
        onclick: (() => void) | null = null;
        constructor(readonly title: string) {
          shown.push(this);
        }
      },
    );
    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden');
    vi.spyOn(window, 'focus').mockImplementation(() => {});
    return shown;
  }

  it('reads an opened decision at its address and says what it asks', async () => {
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    const read = vi
      .spyOn(apiClient, 'getDecision')
      .mockResolvedValue({ id: 'Q-1', title: 'Select merge strategy' } as DecisionEnvelope);

    handleRuntimeEvent('decision.opened', decisionEvent('Q-1'));

    await vi.waitFor(() =>
      expect(get(runtimeStore).quietDecisionNotice).toBe('Select merge strategy'),
    );
    expect(read).toHaveBeenCalledExactlyOnceWith({
      id: 'Q-1',
      scope: 'plan',
      address: 'fix-relay/Q-1',
    });
    await endTheBurst();
  });

  it('announces a decision it cannot read without its subject', async () => {
    vi.useFakeTimers();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getDecision').mockRejectedValue(new Error('network_offline'));

    handleRuntimeEvent('decision.opened', decisionEvent('Q-1'));

    await vi.waitFor(() =>
      expect(get(runtimeStore).quietDecisionNotice).toBe(translate('en', 'decision.arrival.quiet')),
    );
    await endTheBurst();
  });

  it('notifies of a decision it cannot read, and opens it at the address the event names', async () => {
    const shown = inTheBackground();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getDecision').mockRejectedValue(new ClientError('network_offline'));

    // Act
    handleRuntimeEvent('decision.opened', decisionEvent('Q-unread'));
    await endTheBurst();

    // Assert: the title says no more than the event does
    expect(shown.map((notification) => notification.title)).toEqual([
      'A new decision requires attention',
    ]);
    shown[0].onclick?.();
    expect(get(runtimeStore)).toMatchObject({
      currentRoute: 'decision',
      selectedDecisionId: 'fix-relay/Q-unread',
    });
  });

  it('makes one notification of what arrives within a second, however long the reads take', async () => {
    const shown = inTheBackground();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getDecision').mockImplementation(
      async ({ id }) =>
        await new Promise((resolve) =>
          setTimeout(
            () => resolve({ id, scope: 'plan', address: `fix-relay/${id}` } as DecisionEnvelope),
            id === 'Q-slow' ? 1_400 : 0,
          ),
        ),
    );

    handleRuntimeEvent('decision.opened', decisionEvent('Q-quick'));
    await vi.advanceTimersByTimeAsync(100);
    handleRuntimeEvent('decision.opened', decisionEvent('Q-slow'));
    await vi.advanceTimersByTimeAsync(3 * DECISION_BURST_MS);

    expect(shown.map((notification) => notification.title)).toEqual([
      translate('en', 'decision.notify.several', { count: 2 }),
    ]);
  });

  it('names the subject in the notification once the decision is read', async () => {
    const shown = inTheBackground();
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getDecision').mockResolvedValue({
      id: 'Q-named',
      scope: 'plan',
      address: 'fix-relay/Q-named',
      subject: 'plan fix-relay',
    } as DecisionEnvelope);

    handleRuntimeEvent('decision.opened', decisionEvent('Q-named'));
    await endTheBurst();

    expect(shown.map((notification) => notification.title)).toEqual([
      translate('en', 'decision.notify.title', {
        subject: 'other',
        name: 'fix-relay',
        kind: 'decision',
      }),
    ]);
  });

  /**
   * Announces decisions whose reads wait.
   *
   * @param ids the decisions, in the order they arrive
   * @returns the act that answers the read of one of them with its envelope
   */
  function openedWithSlowReads(...ids: string[]): (id: string, title: string) => Promise<void> {
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    const reads = new Map(ids.map((id) => [id, Promise.withResolvers<DecisionEnvelope>()]));
    vi.spyOn(apiClient, 'getDecision').mockImplementation(({ id }) => reads.get(id)!.promise);
    for (const id of ids) handleRuntimeEvent('decision.opened', decisionEvent(id));
    return async (id, title) => {
      reads.get(id)?.resolve({
        id,
        title,
        scope: 'plan',
        address: `fix-relay/${id}`,
        subject: `plan ${id}`,
      } as DecisionEnvelope);
      await vi.advanceTimersByTimeAsync(0);
    };
  }

  it('keeps the notice of the decision that arrived last, whichever read answers last', async () => {
    // Arrange: two decisions arrive, the older one first.
    vi.useFakeTimers();
    const answer = openedWithSlowReads('Q-older', 'Q-newer');

    // Act: the read of the newer one answers first, the read of the older one after it.
    await answer('Q-newer', 'Newer B');
    expect(get(runtimeStore).quietDecisionNotice).toBe('Newer B');
    await answer('Q-older', 'Older A');

    // Assert: the older answer replaces no newer notice.
    expect(get(runtimeStore).quietDecisionNotice).toBe('Newer B');
    await endTheBurst();
  });

  it('names an overtaken decision by its read in the notification that waits', async () => {
    // Arrange: the newer of two decisions is read first and closes again.
    // The app has one announcer, which announces a decision once: these two are this test's own.
    const shown = inTheBackground();
    const answer = openedWithSlowReads('Q-overtaken', 'Q-quicker');
    await answer('Q-quicker', 'Newer B');
    handleRuntimeEvent('decision.closed', decisionEvent('Q-quicker', { closure: 'withdrawn' }));

    // Act: the read of the older one answers late, inside its burst.
    await answer('Q-overtaken', 'Older A');
    await endTheBurst();

    // Assert: the notification names the subject its read brought.
    expect(shown.map((notification) => notification.title)).toEqual([
      translate('en', 'decision.notify.title', {
        subject: 'other',
        name: 'Q-overtaken',
        kind: 'decision',
      }),
    ]);
  });

  describe('when the pairing ended', () => {
    it('says nothing of a report or a decision that was still being read', async () => {
      const shown = inTheBackground();
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      const report = Promise.withResolvers<ReportItem>();
      const decision = Promise.withResolvers<DecisionEnvelope>();
      vi.spyOn(apiClient, 'getReport').mockReturnValue(report.promise);
      vi.spyOn(apiClient, 'getDecision').mockReturnValue(decision.promise);
      handleRuntimeEvent('report.sent', { report_id: 'rep-1' });
      handleRuntimeEvent('decision.opened', decisionEvent('Q-late'));

      endPairing({ reason: 'device_revoked' });
      report.resolve({ id: 'rep-1', subject: 'a subject' } as ReportItem);
      decision.resolve({ id: 'Q-late', title: 'a title' } as DecisionEnvelope);
      await endTheBurst();

      expect(get(runtimeStore).quietReportNotice ?? null).toBeNull();
      expect(get(runtimeStore).quietDecisionNotice ?? null).toBeNull();
      expect(shown).toEqual([]);
    });

    it('says nothing of what a stream still delivers', async () => {
      const shown = inTheBackground();
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      vi.spyOn(apiClient, 'getReport').mockRejectedValue(new ClientError('unauthorized'));
      vi.spyOn(apiClient, 'getDecision').mockRejectedValue(new ClientError('unauthorized'));
      endPairing({ reason: 'device_revoked' });

      handleRuntimeEvent('report.sent', { report_id: 'rep-1' });
      handleRuntimeEvent('decision.opened', decisionEvent('Q-after'));
      await endTheBurst();

      expect(get(runtimeStore)).toMatchObject({
        quietReportNotice: null,
        quietDecisionNotice: null,
      });
      expect(shown).toEqual([]);
    });

    it('takes back what it said, and the notification that waits', async () => {
      const shown = inTheBackground();
      vi.spyOn(apiClient, 'getReports').mockResolvedValue(EMPTY_REPORTS);
      vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
      vi.spyOn(apiClient, 'getReport').mockResolvedValue({
        id: 'rep-1',
        subject: 'a subject',
      } as ReportItem);
      vi.spyOn(apiClient, 'getDecision').mockResolvedValue({
        id: 'Q-said',
        title: 'a title',
        scope: 'plan',
        address: 'fix-relay/Q-said',
      } as DecisionEnvelope);
      handleRuntimeEvent('report.sent', { report_id: 'rep-1' });
      handleRuntimeEvent('decision.opened', decisionEvent('Q-said'));
      await vi.advanceTimersByTimeAsync(0);
      expect(get(runtimeStore)).toMatchObject({
        quietReportNotice: 'a subject',
        quietDecisionNotice: 'a title',
      });

      endPairing({ reason: 'device_revoked' });
      await endTheBurst();

      expect(get(runtimeStore)).toMatchObject({
        quietReportNotice: null,
        quietDecisionNotice: null,
      });
      expect(shown).toEqual([]);
    });
  });

  it.each([
    [
      'closed while it was read',
      () => handleRuntimeEvent('decision.closed', decisionEvent('Q-1', { closure: 'withdrawn' })),
      (answer: PromiseWithResolvers<DecisionEnvelope>) =>
        answer.resolve({ id: 'Q-1', title: 'Select merge strategy' } as DecisionEnvelope),
    ],
    [
      'is no longer open when it is read',
      () => {},
      (answer: PromiseWithResolvers<DecisionEnvelope>) =>
        answer.reject(Object.assign(new Error('scope_not_found'), { status: 404 })),
    ],
  ])('announces no decision that %s', async (_case, meanwhile, settle) => {
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    const answer = Promise.withResolvers<DecisionEnvelope>();
    vi.spyOn(apiClient, 'getDecision').mockReturnValue(answer.promise);

    handleRuntimeEvent('decision.opened', decisionEvent('Q-1'));
    meanwhile();
    settle(answer);
    await answer.promise.catch(() => {});
    await Promise.resolve();
    await Promise.resolve();

    expect(get(runtimeStore).quietDecisionNotice ?? null).toBeNull();
  });

  it('applies only the newest count read, never an older answer that arrives late', async () => {
    // Arrange: the first read answers after the second one
    let answerFirst!: (page: ReportsPage) => void;
    const reports = vi
      .spyOn(apiClient, 'getReports')
      .mockImplementationOnce(
        () =>
          new Promise<ReportsPage>((resolve) => {
            answerFirst = resolve;
          }),
      )
      .mockResolvedValueOnce({ ...EMPTY_REPORTS, unread_count: 9 });
    vi.spyOn(apiClient, 'getReport').mockRejectedValue(new Error('network_offline'));
    runtimeStore.set(makeRuntimeState({ unreadReportsCount: 2 }));

    // Act: two bursts, the second while the first read is still in flight
    handleRuntimeEvent('report.sent', { report_id: 'a' });
    await Promise.resolve();
    handleRuntimeEvent('report.sent', { report_id: 'b' });
    await vi.waitFor(() => expect(get(runtimeStore).unreadReportsCount).toBe(9));

    // Assert: the older answer that lands last changes nothing
    answerFirst({ ...EMPTY_REPORTS, unread_count: 3 });
    await Promise.resolve();
    await Promise.resolve();
    expect(get(runtimeStore).unreadReportsCount).toBe(9);
    expect(reports).toHaveBeenCalledTimes(2);
  });

  it('leaves a live stream in place on Try again, instead of opening a second one', async () => {
    // Arrange
    serveRuntime();
    const needs = vi.spyOn(apiClient, 'getNeedsOperator');
    const subscribe = vi.spyOn(apiClient, 'subscribeEvents');
    await initRuntime();
    onState?.('connected');
    const retry = vi.spyOn(apiClient, 'retryEventStream').mockResolvedValue();

    // Act
    void retryEventStream();
    await vi.waitFor(() => expect(retry).toHaveBeenCalled());

    // Assert: the retried initialization ran to its end, and the subscription is still the same one
    await vi.waitFor(() => expect(needs).toHaveBeenCalledTimes(2));
    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(unsubscribe).not.toHaveBeenCalled();
    // A live stream stays connected: Try again has nothing to reconnect.
    expect(get(runtimeStore).streamState).toBe('connected');
    expect(get(runtimeStore).isOffline).toBe(false);
  });

  it('is over with Try again only once the attempt of the stream is over too', async () => {
    serveRuntime();
    await initRuntime();
    let streamAnswered: () => void = () => {};
    vi.spyOn(apiClient, 'retryEventStream').mockReturnValue(
      new Promise<void>((resolve) => {
        streamAnswered = resolve;
      }),
    );
    // The retried start reads the open decisions last: their count in the store says it is through.
    vi.mocked(apiClient.getDecisions).mockResolvedValue([{}, {}] as never);
    let over = false;

    void retryEventStream().then(() => (over = true));
    await vi.waitFor(() => expect(get(runtimeStore).openDecisionsCount).toBe(2));
    // The runtime was read again, and the stream has not answered yet.
    expect(over).toBe(false);

    streamAnswered();
    await vi.waitFor(() => expect(over).toBe(true));
  });

  it('starts no second initialization while a retry of it is in flight', async () => {
    // Arrange: the status read the Try again triggers never answers in this test
    serveRuntime();
    let release!: (status: StatusResponse) => void;
    const status = vi.spyOn(apiClient, 'getStatus').mockImplementation(
      () =>
        new Promise<StatusResponse>((resolve) => {
          release = resolve;
        }),
    );
    vi.spyOn(apiClient, 'retryEventStream').mockResolvedValue();

    // Act: Try again twice while the retried initialization is in flight
    void retryEventStream();
    void retryEventStream();

    // Assert: one initialization
    await vi.waitFor(() => expect(status).toHaveBeenCalledTimes(1));
    // And the second click changed no stream state: the stream is still the live one.
    expect(get(runtimeStore).streamState).toBe('connected');
    release(PAIRED_STATUS);
  });

  it('lands on the pairing page when the browser refuses its storage', async () => {
    // Arrange: a first visit, and the localStorage getter itself throws
    runtimeStore.set(makeRuntimeState({ isInitialized: false, isPaired: false }));
    const descriptor = Object.getOwnPropertyDescriptor(globalThis, 'localStorage');
    Object.defineProperty(globalThis, 'localStorage', {
      configurable: true,
      get() {
        throw new DOMException('site data blocked', 'SecurityError');
      },
    });

    try {
      // Act
      await initRuntime();

      // Assert: the shell initialises and lands on the pairing page instead of rejecting
      expect(get(runtimeStore)).toMatchObject({
        isInitialized: true,
        isPaired: false,
        currentRoute: 'pair',
      });
    } finally {
      if (descriptor) Object.defineProperty(globalThis, 'localStorage', descriptor);
    }
  });

  it('takes the name of the pairing the stream goes on with', async () => {
    serveRuntime();
    await initRuntime();
    onState?.('reconnecting');
    localStorage.setItem('pm_device_label', 'Firefox in the other tab');

    onState?.('connected');

    expect(get(runtimeStore).deviceLabel).toBe('Firefox in the other tab');
  });

  it('keeps an open stream in place when the recovery timer succeeds', async () => {
    vi.useFakeTimers();
    serveRuntime();
    const subscribe = vi.spyOn(apiClient, 'subscribeEvents');
    await initRuntime();
    onState?.('connected');
    expect(subscribe).toHaveBeenCalledTimes(1);

    vi.spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValue(PAIRED_STATUS);

    await retryRuntime();
    expect(isRuntimeRecovering()).toBe(true);

    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);
    await Promise.resolve();
    await Promise.resolve();

    expect(get(runtimeStore).isOffline).toBe(false);
    expect(subscribe).toHaveBeenCalledTimes(1);
    expect(unsubscribe).not.toHaveBeenCalled();
  });
});

/**
 * `EventName` is the closed catalogue of every event the runtime streams. The runtime store only
 * chooses which of them it follows; a name the catalogue does not hold is a stale member, and a
 * rename in `pm-api` would silently stop the store from following an event.
 */
const EVENT_NAME_SOURCE = path.resolve(
  __dirname,
  '../../../../pm-api/src/main/java/de/planmarshall/api/event/EventName.java',
);

/** @returns the wire names of the closed `EventName` catalogue */
function catalogueNames(): Set<string> {
  const source = fs.readFileSync(EVENT_NAME_SOURCE, 'utf-8');
  const names = new Set<string>();
  // A member is `NAME("wire", STREAM, ...)`: the wire name comes first, its streams follow.
  for (const match of source.matchAll(/^\s*[A-Z][A-Z0-9_]*\("([^"]+)"[,)]/gm)) {
    names.add(match[1]);
  }
  return names;
}

describe('the runtime events the store matches', () => {
  it('follows only names of the catalogue, without an exception', () => {
    expect(RUNTIME_EVENT_NAMES.length).toBeGreaterThan(10);
    const catalogue = catalogueNames();
    // A source read that finds no name would let every name pass as unknown, never as known.
    expect(catalogue).toContain('decision.opened');
    expect(RUNTIME_EVENT_NAMES.filter((event) => !catalogue.has(event))).toEqual([]);
  });

  it('pins the set as a literal inventory, so a dropped member fails', () => {
    const expected = [
      'stream.closed',
      'listener.changed',
      'report.sent',
      'report.read',
      'report.unread',
      'decision.opened',
      'decision.answered',
      'decision.closed',
      'runtime.draining',
      'runtime.drain_withdrawn',
      'runtime.stopping',
      'cleanup.done',
      'project.changed',
      'favourites.changed',
      'project.mark_changed',
      'epic.mark_changed',
      'progress.changed',
      'state.entered',
      'settings.changed',
      'needs_operator.changed',
      'reset',
    ];

    expect([...RUNTIME_EVENT_NAMES].sort()).toEqual([...expected].sort());
  });
});

/** A Change of the settings runs one aspect again: the link is sent, the answer is shown (WR2-207). */
describe('one aspect of the machine’s setup run again', () => {
  /**
   * @param state the state's id
   * @param links the ids of the links the state offers
   * @returns the state as the runtime reports it
   */
  function offering(state: string, ...links: string[]): never {
    return {
      state,
      links: Object.fromEntries(links.map((id) => [id, { href: `/api/v1/onboarding/${id}` }])),
    } as never;
  }

  beforeEach(() => {
    window.history.replaceState(null, '', '/settings?tab=setup');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'settings', isOnboarded: true }));
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
  });

  it('keeps the tab of the settings a Change started on, for the way back', async () => {
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      offering('settings.choose', 'reconfigure:store'),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      offering('store.choose', 'step_out', 'set'),
    );
    runtimeStore.update((s) => ({ ...s, currentRoute: 'settings', objectTab: 'credentials' }));

    await openMachineAspect('store');

    expect(get(runtimeStore).currentRoute).toBe('onboarding');
    expect(get(runtimeStore).onboardingReturnTab).toBe('credentials');
  });

  it('sends the link the settings offer for the aspect and opens the state it answers', async () => {
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      offering('settings.choose', 'reconfigure:language', 'reconfigure:roles'),
    );
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(offering('language.choose', 'step_out', 'set'));

    const opened = await openMachineAspect('language');

    expect(opened).toBe(true);
    expect(step).toHaveBeenCalledTimes(1);
    expect(step).toHaveBeenCalledWith('reconfigure:language', {});
    const state = get(runtimeStore);
    expect(state.onboarding?.state).toBe('language.choose');
    expect(state.currentRoute).toBe('onboarding');
    expect(state.onboardingUnopened).toBeFalsy();
    // The address names no step: a reload reads the runtime's state, which is the later run.
    expect(window.location.pathname + window.location.search).toBe('/onboarding');
  });

  it.each([
    // The state the link answers is the first of the aspect's own states: a later run has no other.
    ['harness', 'reconfigure:harnesses', 'harness.consent'],
    ['catalogue', 'reconfigure:models', 'catalogue.select'],
    ['store', 'reconfigure:credentials', 'store.choose'],
    ['defaults', 'reconfigure:plan-defaults', 'defaults.review'],
    ['providers', 'reconfigure:providers', 'providers.select'],
  ])(
    'takes the aspect %s as the settings name it, and sends %s',
    async (aspect, link, answered) => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('settings.choose', link),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering(answered, 'step_out', 'set'));

      expect(await openMachineAspect(aspect)).toBe(true);
      expect(step).toHaveBeenCalledWith(link, {});
    },
  );

  it('goes to the settings’ own state first where the runtime stands elsewhere', async () => {
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      offering('showroom.active', 'settings'),
    );
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:roles'))
      .mockResolvedValueOnce(offering('roles.review', 'step_out', 'set'));

    expect(await openMachineAspect('roles')).toBe(true);
    expect(step.mock.calls.map(([link]) => link)).toEqual(['settings', 'reconfigure:roles']);
    expect(get(runtimeStore).onboarding?.state).toBe('roles.review');
  });

  it('says that the step could not be opened where no state offers it (WR2-220)', async () => {
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(offering('running_work.active'));
    const step = vi.spyOn(apiClient, 'stepOnboarding');

    expect(await openMachineAspect('language')).toBe(false);

    expect(step).not.toHaveBeenCalled();
    const state = get(runtimeStore);
    expect(state.currentRoute).toBe('onboarding');
    expect(state.onboardingUnopened).toBe('language');
  });

  it('says so too where the runtime refuses the link or cannot be read', async () => {
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      offering('settings.choose', 'reconfigure:language'),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('conflict'));

    expect(await openMachineAspect('language')).toBe(false);
    expect(get(runtimeStore).onboardingUnopened).toBe('language');

    vi.spyOn(apiClient, 'getOnboardingState').mockRejectedValue(new Error('unreachable'));
    expect(await openMachineAspect('roles')).toBe(false);
    expect(get(runtimeStore).onboardingUnopened).toBe('roles');
  });

  it('drops the word once the step opens', async () => {
    runtimeStore.update((s) => ({ ...s, onboardingUnopened: 'language' }));
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
      offering('settings.choose', 'reconfigure:language'),
    );
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
      offering('language.choose', 'step_out', 'set'),
    );

    expect(await openMachineAspect('language')).toBe(true);
    expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
  });

  describe('from a later run that was left without Back or Set (review F1)', () => {
    it('opens the route at once where the runtime already stands in that aspect’s later run', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      expect(await openMachineAspect('language')).toBe(true);

      expect(step).not.toHaveBeenCalled();
      expect(get(runtimeStore).currentRoute).toBe('onboarding');
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('leaves another aspect’s later run by its step_out with a fixed reason, then asks for the aspect', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:roles'))
        .mockResolvedValueOnce(offering('roles.review', 'step_out', 'set'));

      expect(await openMachineAspect('roles')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['step_out', 'reconfigure:roles']);
      expect(step.mock.calls[0][1]).toEqual({ reason: 'Went back to the settings' });
      expect(get(runtimeStore).onboarding?.state).toBe('roles.review');
    });

    it('leaves another aspect’s later run by step_out during a change from the auto result, as Reassign does', async () => {
      runtimeStore.update((s) => ({ ...s, isOnboarded: false, onboardingChange: true }));
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('harness.choose', 'step_out', 'set'),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:roles'))
        .mockResolvedValueOnce(offering('roles.review', 'step_out', 'set'));

      expect(await openMachineAspect('roles')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['step_out', 'reconfigure:roles']);
      expect(get(runtimeStore).onboarding?.state).toBe('roles.review');
    });

    it('answers no consent on its own: a consent that offers no way to the settings stays closed', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('roles.speech-consent', 'yes', 'yes_remember', 'no'),
      );
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      expect(await openMachineAspect('language')).toBe(false);

      expect(step).not.toHaveBeenCalled();
      expect(get(runtimeStore).onboardingUnopened).toBe('language');
      expect(get(runtimeStore).onboardingUnopenedWorking).toBeFalsy();
    });

    it('opens the consent of the aspect’s own later run without answering it', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('harness.consent', 'yes', 'no'),
      );
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      expect(await openMachineAspect('harness')).toBe(true);
      expect(step).not.toHaveBeenCalled();
    });

    it('says that the step did not open where the back is refused, and asks for it once', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const step = vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('refused'));

      expect(await openMachineAspect('roles')).toBe(false);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['step_out']);
      expect(get(runtimeStore).onboardingUnopened).toBe('roles');
      // The page says it; the refusal's own line would say it twice.
      expect(get(runtimeStore).onboardingRefusal).toBeFalsy();
    });

    it('goes on from the state the runtime moved to between the read and the step', async () => {
      // The read finds the settings; the step is refused as made against an older state, and the
      // read after it finds another aspect's later run.
      vi.spyOn(apiClient, 'getOnboardingState')
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:roles'))
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockRejectedValueOnce(new Error('conflict'))
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:roles'))
        .mockResolvedValueOnce(offering('roles.review', 'step_out', 'set'));

      expect(await openMachineAspect('roles')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual([
        'reconfigure:roles',
        'step_out',
        'reconfigure:roles',
      ]);
      expect(get(runtimeStore).onboardingRefusal).toBeFalsy();
    });
  });

  describe('from the tail of a later run (second reading G2, G4, G5)', () => {
    /** The links a `Change` must never send on its own: each of them decides something. */
    const DECIDING = ['stored', 'done', 'keep', 'yes', 'yes_remember', 'no', 'withdraw', 'set'];

    it.each([
      ['settings.store-credential', ['stored', 'settings']],
      ['settings.verify-providers', ['yes', 'settings']],
      ['providers.verified', ['done', 'settings']],
      ['settings.withdraw', ['withdraw', 'keep', 'settings']],
      ['harness.consent', ['yes', 'yes_remember', 'no', 'settings']],
    ])('leaves %s by the link settings and opens the aspect', async (tail, links) => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(offering(tail, ...links));
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:language'))
        .mockResolvedValueOnce(offering('language.choose', 'step_out', 'set'));

      expect(await openMachineAspect('language')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['settings', 'reconfigure:language']);
      expect(get(runtimeStore).onboarding?.state).toBe('language.choose');
    });

    it.each([
      ['settings.store-credential', ['stored']],
      ['settings.verify-providers', ['yes']],
      ['providers.verified', ['done']],
      ['settings.withdraw', ['withdraw', 'keep']],
      ['harness.consent', ['yes', 'yes_remember', 'no']],
    ])('sends nothing from %s where it offers no way that decides nothing', async (tail, links) => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(offering(tail, ...links));
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      expect(await openMachineAspect('language')).toBe(false);

      const sent = step.mock.calls.map(([link]) => link);
      expect(sent.filter((link) => DECIDING.includes(link))).toEqual([]);
      expect(sent).toEqual([]);
      expect(get(runtimeStore).onboardingUnopened).toBe('language');
      expect(get(runtimeStore).onboardingUnopenedWorking).toBeFalsy();
    });

    it.each([
      ['roles.speech-write', 'job'],
      ['roles.speech-check', 'job'],
      ['settings.record', 'working'],
    ])('says that the runtime is working where %s offers no link', async (stateId, kind) => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
        state: stateId,
        links: {},
        operator: { state: { kind } },
      } as never);
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      expect(await openMachineAspect('language')).toBe(false);

      expect(step).not.toHaveBeenCalled();
      expect(get(runtimeStore).onboardingUnopened).toBe('language');
      expect(get(runtimeStore).onboardingUnopenedWorking).toBe(true);
    });

    it('drops the working word with the next Change that finds a waiting state', async () => {
      runtimeStore.update((s) => ({
        ...s,
        onboardingUnopened: 'language',
        onboardingUnopenedWorking: true,
      }));
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(offering('running_work.active'));

      expect(await openMachineAspect('language')).toBe(false);

      expect(get(runtimeStore).onboardingUnopenedWorking).toBeFalsy();
    });

    it('sends one link for an aspect no list names, and takes the later run it answers', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('settings.choose', 'reconfigure:ecosystems'),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('ecosystems.choose', 'step_out', 'set'));

      expect(await openMachineAspect('ecosystems')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['reconfigure:ecosystems']);
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('takes a status state of the aspect’s family as not yet there (G5)', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('providers.verified', 'done', 'settings'),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(offering('settings.choose', 'reconfigure:providers'))
        .mockResolvedValueOnce(offering('providers.select', 'step_out', 'set'));

      expect(await openMachineAspect('providers')).toBe(true);

      expect(step.mock.calls.map(([link]) => link)).toEqual(['settings', 'reconfigure:providers']);
      expect(get(runtimeStore).onboarding?.state).toBe('providers.select');
    });
  });

  describe('which Change is under way (second reading G6)', () => {
    it('names the aspect that is opening, and no aspect before and after', async () => {
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise((resolve) => {
          answer = resolve;
        }),
      );
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      expect(get(runtimeStore).onboardingOpening).toBeFalsy();

      const opening = openMachineAspect('language');
      expect(get(runtimeStore).onboardingOpening).toBe('language');
      // A Change of another aspect is refused and leaves the first one's name.
      expect(await openMachineAspect('roles')).toBe(false);
      expect(get(runtimeStore).onboardingOpening).toBe('language');
      answer(offering('settings.choose', 'reconfigure:language'));

      expect(await opening).toBe(true);
      expect(get(runtimeStore).onboardingOpening).toBeFalsy();
    });

    it('names no aspect once a Change failed', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockRejectedValue(new Error('unreachable'));

      expect(await openMachineAspect('language')).toBe(false);

      expect(get(runtimeStore).onboardingOpening).toBeFalsy();
    });
  });

  describe('asked twice, or left meanwhile (review F5)', () => {
    /** @returns a read that answers when the test lets it */
    function heldRead(): { answer: (state: never) => void } {
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise((resolve) => {
          answer = resolve;
        }),
      );
      return { answer: (state) => answer(state) };
    }

    it('takes a second Change of the same aspect as the first one: one link is sent', async () => {
      const read = heldRead();
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));

      const first = openMachineAspect('language');
      const second = openMachineAspect('language');
      read.answer(offering('settings.choose', 'reconfigure:language'));

      expect(await first).toBe(true);
      expect(await second).toBe(true);
      expect(step).toHaveBeenCalledTimes(1);
      expect(get(runtimeStore).onboardingRefusal).toBeFalsy();
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('refuses a Change of another aspect while one is under way, and touches nothing', async () => {
      const read = heldRead();
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));

      const first = openMachineAspect('language');
      const before = get(runtimeStore);
      expect(await openMachineAspect('roles')).toBe(false);
      expect(get(runtimeStore)).toBe(before);
      read.answer(offering('settings.choose', 'reconfigure:language'));

      expect(await first).toBe(true);
      expect(step).toHaveBeenCalledTimes(1);
    });

    it('counts a step as opened by the state it answers, not by a state that differs', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('settings.choose', 'reconfigure:language'),
      );
      // The runtime answers with a state that is no later run of the language.
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(offering('wait.choose'));

      expect(await openMachineAspect('language')).toBe(false);
      expect(get(runtimeStore).onboardingUnopened).toBe('language');
    });

    it('leaves a person where they went while the step was asked for', async () => {
      const read = heldRead();
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );

      const opening = openMachineAspect('language');
      runtimeStore.update((s) => ({ ...s, currentRoute: 'projects' }));
      window.history.replaceState(null, '', '/projects');
      read.answer(offering('running_work.active'));

      expect(await opening).toBe(false);
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(window.location.pathname).toBe('/projects');
      // The word belongs to the onboarding's page, which is not where the person is.
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('opens the step for a person who left meanwhile, and pushes no route (G7)', async () => {
      const read = heldRead();
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));

      const opening = openMachineAspect('language');
      runtimeStore.update((s) => ({ ...s, currentRoute: 'projects' }));
      window.history.replaceState(null, '', '/projects');
      read.answer(offering('settings.choose', 'reconfigure:language'));

      // The runtime stands in the later run: that is what the answer says, wherever the person is.
      expect(await opening).toBe(true);
      expect(step).toHaveBeenCalledWith('reconfigure:language', {});
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(window.location.pathname).toBe('/projects');
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('does not pull back a person who left the settings and came back meanwhile', async () => {
      const read = heldRead();
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const startedOn = get(runtimeStore).currentRoute;

      const opening = openMachineAspect('language');
      pushRoute('projects');
      pushRoute(startedOn);
      read.answer(offering('settings.choose', 'reconfigure:language'));

      expect(await opening).toBe(true);
      // The visit the Change was asked on is over: the person is on a new one of the same page.
      expect(get(runtimeStore).currentRoute).toBe(startedOn);
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('does not pull away a person who went to another tab of the settings meanwhile', async () => {
      const read = heldRead();
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const startedOn = get(runtimeStore).currentRoute;

      const opening = openMachineAspect('language');
      selectObjectTab('browser');
      read.answer(offering('settings.choose', 'reconfigure:language'));

      expect(await opening).toBe(true);
      // The Change was asked on another tab: the person reads this one, and stays on it.
      expect(get(runtimeStore).currentRoute).toBe(startedOn);
      expect(get(runtimeStore).objectTab).toBe('browser');
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('takes the later run of another aspect as not opened', async () => {
      const read = heldRead();
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('roles.review', 'step_out', 'set'),
      );

      const opening = openMachineAspect('language');
      read.answer(offering('settings.choose', 'reconfigure:language'));

      // The link was taken, and the runtime stands in the roles' run: that is not the language's.
      expect(await opening).toBe(false);
      expect(get(runtimeStore).onboardingUnopened).toBe('language');
    });

    it('leaves no refusal behind for a person who left while the link was refused (G7)', async () => {
      const read = heldRead();
      vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('refused'));

      const opening = openMachineAspect('language');
      runtimeStore.update((s) => ({ ...s, currentRoute: 'projects' }));
      read.answer(offering('settings.choose', 'reconfigure:language'));

      expect(await opening).toBe(false);
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(get(runtimeStore).onboardingRefusal).toBeFalsy();
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });
  });
});

/**
 * A form with a change that is not saved holds the route changes of the store (review R2, R5): the
 * person's act is asked once, where it starts, and what the app does after it is not asked again.
 */
describe('a route change of the store while a form holds unsaved changes', () => {
  /** What the guard of a changed form was asked, and the way to leave it was handed. */
  let asked: Array<() => Promise<void>>;
  /** Takes the changed form away again. */
  let unmountForm: () => void = () => {};
  /** Whether the changed form's question is on screen. */
  let questionOpen = false;

  /** Mounts a changed form whose question the test answers: each entry of `asked` chooses Leave. */
  function mountChangedForm(): void {
    unmountForm = registerLeaveGuard({
      guard: {
        shouldAsk: () => true,
        canLeave: () =>
          new Promise<boolean>((resolve) => {
            asked.push(async () => {
              resolve(true);
              await Promise.resolve();
              await Promise.resolve();
            });
          }),
      },
      asking: () => questionOpen,
    });
  }

  /**
   * @param state the state's id
   * @param links the ids of the links the state offers
   * @returns the state as the runtime reports it
   */
  function offering(state: string, ...links: string[]): never {
    return {
      state,
      links: Object.fromEntries(links.map((id) => [id, { href: `/api/v1/onboarding/${id}` }])),
    } as never;
  }

  beforeEach(() => {
    asked = [];
    questionOpen = false;
    window.history.replaceState({ path: '/settings', pmApp: true }, '', '/settings?tab=retention');
    runtimeStore.set(makeRuntimeState({ currentRoute: 'settings', isOnboarded: true }));
    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    mountChangedForm();
  });

  afterEach(() => {
    unmountForm();
  });

  describe('Change of an aspect (R2)', () => {
    it('sends nothing to the runtime and leaves the address alone while the question stands', async () => {
      const read = vi.spyOn(apiClient, 'getOnboardingState');
      const step = vi.spyOn(apiClient, 'stepOnboarding');

      const opened = await openMachineAspect('language');

      expect(opened).toBe(false);
      expect(asked).toHaveLength(1);
      expect(read).not.toHaveBeenCalled();
      expect(step).not.toHaveBeenCalled();
      expect(window.location.pathname + window.location.search).toBe('/settings?tab=retention');
      expect(get(runtimeStore).currentRoute).toBe('settings');
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('sends the step once and opens the route once after Leave', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('settings.choose', 'reconfigure:language'),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));
      await openMachineAspect('language');
      const entries = window.history.length;

      await asked[0]();

      await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('onboarding'));
      expect(step).toHaveBeenCalledTimes(1);
      // The leave was confirmed once: the repeated act asks nobody again.
      expect(asked).toHaveLength(1);
      expect(window.location.pathname + window.location.search).toBe('/onboarding');
      expect(window.history).toHaveLength(entries + 1);
    });

    it('does not pull the person back who went elsewhere while the step was held (second reading T4)', async () => {
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise<never>((resolve) => {
          answer = resolve;
        }),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));
      await openMachineAspect('language');
      await asked[0]();
      // The page was left a second time, for the projects, while the runtime had not answered.
      unmountForm();
      navigateTo('projects');

      answer(offering('settings.choose', 'reconfigure:language'));

      await vi.waitFor(() => expect(step).toHaveBeenCalledOnce());
      await vi.waitFor(() => expect(get(runtimeStore).onboarding?.state).toBe('language.choose'));
      expect(get(runtimeStore).currentRoute).toBe('projects');
      expect(window.location.pathname).toBe('/projects');
      expect(get(runtimeStore).onboardingUnopened).toBeFalsy();
    });

    it('asks before the route opens for a form that was changed while the step was opened', async () => {
      // The page was unchanged when Change was pressed: nothing was asked there.
      unmountForm();
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise<never>((resolve) => {
          answer = resolve;
        }),
      );
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValue(offering('language.choose', 'step_out', 'set'));
      const opening = openMachineAspect('language');
      // The person changes a form of the page while the runtime has not answered.
      mountChangedForm();

      answer(offering('settings.choose', 'reconfigure:language'));
      await opening;

      expect(step).toHaveBeenCalledOnce();
      expect(asked).toHaveLength(1);
      expect(get(runtimeStore).currentRoute).toBe('settings');
      await asked[0]();
      expect(get(runtimeStore).currentRoute).toBe('onboarding');
    });

    it('asks for a form the view changed again after Leave, where the view asked itself', async () => {
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise<never>((resolve) => {
          answer = resolve;
        }),
      );
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      let opening: Promise<boolean> | null = null;
      passesLeaveGuards(() => {
        opening = openMachineAspectAsked('language');
      });
      // Leave: the view drops what its forms held; the stub stands for a form changed after that.
      await asked[0]();

      answer(offering('settings.choose', 'reconfigure:language'));
      await opening;

      expect(asked).toHaveLength(2);
      expect(get(runtimeStore).currentRoute).toBe('settings');
    });

    it('opens no route under a question that stands: the person is deciding where to go', async () => {
      let answer: (state: never) => void = () => {};
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(
        new Promise<never>((resolve) => {
          answer = resolve;
        }),
      );
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      const opening = openMachineAspect('language');
      await asked[0]();
      // The person asked for another destination meanwhile, and its question is on screen.
      questionOpen = true;

      answer(offering('settings.choose', 'reconfigure:language'));
      await vi.waitFor(() => expect(get(runtimeStore).onboarding?.state).toBe('language.choose'));
      await opening;

      expect(get(runtimeStore).currentRoute).toBe('settings');
    });

    it('opens the step without a second question for a caller that asked itself, after Leave (second reading T3)', async () => {
      vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(
        offering('settings.choose', 'reconfigure:language'),
      );
      vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(
        offering('language.choose', 'step_out', 'set'),
      );
      let opened: Promise<boolean> | null = null;
      // The view asks the forms itself, and makes the act again once the person chose to leave.
      passesLeaveGuards(() => {
        opened = openMachineAspectAsked('language');
      });

      // Leave: the view puts its forms back, so nothing is changed when the step answers.
      unmountForm();
      await asked[0]();

      await expect(opened).resolves.toBe(true);
      expect(asked).toHaveLength(1);
      expect(get(runtimeStore).currentRoute).toBe('onboarding');
    });
  });

  describe('the onboarding of a project (second reading T9)', () => {
    it('changes neither the selection nor the address while the question stands', () => {
      runtimeStore.update((s) => ({ ...s, selectedProjectId: 'p-1' }));

      openProjectOnboarding('ent-cui');

      expect(asked).toHaveLength(1);
      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'settings',
        selectedProjectId: 'p-1',
      });
      expect(get(runtimeStore).selectedOnboardingId).not.toBe('ent-cui');
      expect(window.location.pathname + window.location.search).toBe('/settings?tab=retention');
    });

    it('opens the run with one entry after Leave, and asks nobody again', async () => {
      openProjectOnboarding('ent-cui');
      const entries = window.history.length;

      await asked[0]();

      expect(asked).toHaveLength(1);
      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'project-onboarding',
        selectedOnboardingId: 'ent-cui',
      });
      expect(window.location.pathname).toBe('/projects/onboarding/ent-cui');
      expect(window.history).toHaveLength(entries + 1);
    });
  });

  describe('what the app does after the person’s act (R5)', () => {
    it('asks once for Running work, at the click, and nothing when the projects arrive', async () => {
      writeRememberedPlace({ project: 'p-1' });
      const projects = vi
        .spyOn(apiClient, 'getProjects')
        .mockResolvedValue({ projects: [{ project_id: 'p-1', active_plans_count: 0 }] } as never);

      await openRunningWork();

      // Stay: the page is the settings, nothing was read for a place the person did not go to.
      expect(asked).toHaveLength(1);
      expect(projects).not.toHaveBeenCalled();
      expect(get(runtimeStore).currentRoute).toBe('settings');
    });

    it('opens Running work and settles it unasked after Leave', async () => {
      writeRememberedPlace({ project: 'p-1' });
      vi.spyOn(apiClient, 'getProjects').mockResolvedValue({
        projects: [{ project_id: 'p-1', active_plans_count: 0 }],
      } as never);
      await openRunningWork();

      await asked[0]();

      // The remembered project runs nothing: the list of projects takes the place, unasked.
      await vi.waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(asked).toHaveLength(1);
    });

    it('leaves a plan that is gone without a question: its page cannot stay', () => {
      window.history.replaceState(
        { path: '/plans/fix-relay', pmApp: true },
        '',
        '/plans/fix-relay',
      );
      runtimeStore.set(makeRuntimeState({ currentRoute: 'plan', selectedPlanId: 'fix-relay' }));

      leaveGoneObject({ kind: 'plan', id: 'fix-relay', name: 'Fix Relay Transport' }, 'p-1');

      expect(asked).toHaveLength(0);
      expect(get(runtimeStore)).toMatchObject({
        currentRoute: 'overview',
        goneNotice: 'Fix Relay Transport no longer exists.',
      });
      expect(window.location.pathname + window.location.search).toBe('/overview?project=p-1');
    });
  });
});
