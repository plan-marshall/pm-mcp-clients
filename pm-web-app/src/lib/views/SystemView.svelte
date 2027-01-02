<script lang="ts">
  import { onMount, onDestroy, tick } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import Button from '../components/Button.svelte';
  import Icon from '../components/Icon.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { actFailureReason, actFailureText, errorCodeOf, runtimeWasMissed } from '../api/errors';
  import {
    apiClient,
    type SystemSnapshot,
    type WorkerMetric,
    type ModelMetric,
    type WorkMetrics,
    type SystemLock,
    type EnrolledProject,
    type DiskState,
  } from '../api/client';
  import {
    runtimeStore,
    navigateTo,
    openProjectInExplorer,
    lifecycleEpochOf,
    followOwnStop,
  } from '../stores/runtime';
  import { setReloadDeferred } from '../stores/reloadDeferred';
  import { SYSTEM_DISKS_ID } from '../stores/attention';
  import { displayState, stateTone } from '../display';
  import { cleanupWhat } from '../utils/cleanupSummaryText';
  import {
    hasUnsentInput,
    hasUnsentInputStore,
    startUnsentInputTracking,
  } from '../stores/unsentInput';
  import {
    formatSplit,
    formatBytes,
    formatDuration,
    formatPercent,
    formatTime,
  } from '../display/format';
  import DashboardPage from '../templates/DashboardPage.svelte';
  import ActionBar from '../components/ActionBar.svelte';
  import SegmentedControl from '../components/SegmentedControl.svelte';
  import IconButton from '../components/IconButton.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import DataTable, {
    type DataTableColumn,
    type DataTableRow,
  } from '../components/DataTable.svelte';
  import Dialog from '../components/Dialog.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import RadioGroup from '../components/RadioGroup.svelte';
  import CheckField from '../components/CheckField.svelte';
  import ExternalLink from '../components/ExternalLink.svelte';
  import { actsFor } from '../actions/byState';

  /** The browser's remembered filters: the window, the grouping, and all or per project. */
  const SYSTEM_FILTERS_KEY = 'pm_system_filters';

  /** A project whose work is shown on lines of its own. */
  type WorkProject = { id: string; name: string };

  let snapshot = $state<SystemSnapshot | null>(null);
  let projects = $state<EnrolledProject[]>([]);
  let isLoading = $state(true);
  let loadError = $state<string | null>(null);
  /** The reads the operator asked for that still run. */
  let announcedReads = $state(0);
  /** Whether a read runs over figures that are shown: the quiet cue of a refresh. */
  let isRefreshing = $derived(announcedReads > 0);
  /** Whether a `reset` came while an act on the upgrade was not answered: its read is owed. */
  let upgradeReadOwed = false;
  /** Counts the events and the accepted acts of the upgrade: each is newer than a read before it. */
  let upgradeEpoch = 0;
  /** Counts the reads of the upgrade, and the latest whose answer was taken up. */
  let upgradeReads = 0;
  /** How many reads of the upgrade's status are in flight for each upgrade epoch. */
  const inFlightUpgradeReads = new Map<number, number>();
  let upgradeAnswered = 0;
  /** When the figures shown were read, so a read that fails can say how old they are. */
  let snapshotAt = $state<Date | null>(null);
  /** Counts the reads of the figures, and the latest whose answer was taken up. */
  let snapshotReads = 0;
  let snapshotAnswered = 0;
  /** Whether the list of locks with their holders is open. */
  let locksOpen = $state(false);
  let actionError = $state('');
  let actionSuccess = $state('');

  // Selected filters
  let selectedWindow = $state<'hour' | 'today' | '7d'>('hour');
  /** Whether the work is shown once per project with running work instead of together. */
  let perProject = $state(false);
  /**
   * Whether the list of projects could not be read: no project can then be asked for, so the work
   * is shown together until a read succeeds, and the remembered choice stays as it is.
   */
  let projectsUnread = $state(false);
  /** Whether the work is drawn once per project now. */
  let showsPerProject = $derived(perProject && !projectsUnread);
  /**
   * The work of each project with running work, as the runtime answered it per project; `null`
   * where its read failed. The client never adds them up. Itself `null` until the first round is
   * answered: only then can it be said that nothing runs.
   */
  let projectWork = $state<(WorkProject & { work: WorkMetrics | null })[] | null>(null);
  /** Whether a round of reads per project still runs, and whether another is owed after it. */
  let projectWorkRunning = false;
  let projectWorkOwed = false;
  /** Whether the next round reads the list of projects first, and the work counted at its last read. */
  let projectsStale = true;
  let countedWork = '';
  let selectedGroupBy = $state<'model' | 'role'>('model');

  /** How often the page is looked at for unsent text while the reload after an upgrade waits. */
  const UNSENT_LOOK_MS = 1000;

  /** The places of the check list an upgrade walks through. */
  const UPGRADE_STEPS = ['fetch', 'verify', 'install', 'wait', 'stop', 'start'] as const;

  /** The place in the check list each step of `runtime.upgrading` stands for. */
  const PLACE_OF_STEP: Readonly<Record<string, (typeof UPGRADE_STEPS)[number]>> = {
    fetching: 'fetch',
    verifying: 'verify',
    unpacking: 'install',
    switching: 'install',
    draining: 'wait',
  };

  /** The steps of `runtime.upgrading` before the links are switched: a failure there changes nothing. */
  const STEPS_BEFORE_SWITCH: ReadonlySet<string> = new Set(['fetching', 'verifying', 'unpacking']);

  /** Where the upgrade is: offered, consented to, running, failed, or waiting to reload. */
  type UpgradePhase = 'idle' | 'consent' | 'progress' | 'withdrawn' | 'failed' | 'reload';
  let upgradePhase = $state<UpgradePhase>('idle');
  let upgradeInfo = $state<{
    version?: string;
    /** The place in the check list the upgrade reached, one of {@link UPGRADE_STEPS}. */
    step?: string;
    installed?: string;
    withdrawable?: boolean;
    /** Whether the upgrade was last seen before it switches the links. */
    isBeforeSwitch?: boolean;
    reason?: string;
    /** Whether the runtime went back to the installed release after the new one did not start. */
    rolledBack?: boolean;
  }>({});
  let reloadWaitsForInput = $state(false);
  /**
   * The page heading, which takes the focus back when the consent closes: the control that opened
   * the dialog — the panel's Upgrade button — is unmounted while the runtime reads as upgrading, and
   * a removed element cannot take the focus back.
   */
  let pageHeading = $state<HTMLElement | null>(null);

  // Confirmation modal state for lifecycle actions
  let activeModal = $state<'stop' | 'restart' | null>(null);
  let modalWhen = $state<'drain' | 'now'>('drain');
  /** The remember choice of the upgrade's confirmation: unchecked each time it opens. */
  let rememberUpgrade = $state(false);
  /**
   * Whether the machine remembers the consent `check_updates`; `null` until its settings are read
   * or where they cannot be read. Without that consent no newer version is known, so the remember
   * choice says what it needs.
   */
  let checksForUpdates = $state<boolean | null>(null);
  /** Counts the reads of the settings, so the answer of an older one is dropped. */
  let checksRead = 0;
  let isExecutingAction = $state(false);
  let isWithdrawingUpgrade = $state(false);

  let unsubscribeEvents: (() => void) | null = null;
  let isMounted = true;

  /**
   * Reads the filters the browser remembered, keeping only values this view understands.
   */
  function restoreFilters(): void {
    try {
      const raw = window.localStorage.getItem(SYSTEM_FILTERS_KEY);
      if (!raw) return;
      const saved = JSON.parse(raw) as {
        window?: string;
        groupBy?: string;
        perProject?: boolean;
      };
      if (saved.window === 'hour' || saved.window === 'today' || saved.window === '7d') {
        selectedWindow = saved.window;
      }
      if (saved.groupBy === 'model' || saved.groupBy === 'role') {
        selectedGroupBy = saved.groupBy;
      }
      if (saved.perProject === true) {
        perProject = true;
      }
    } catch {
      // A disabled or unreadable storage keeps the defaults; the view still works.
    }
  }

  /** Writes the filters to the browser, so the next visit opens where this one was. */
  function persistFilters(): void {
    try {
      window.localStorage.setItem(
        SYSTEM_FILTERS_KEY,
        JSON.stringify({
          window: selectedWindow,
          groupBy: selectedGroupBy,
          perProject,
        }),
      );
    } catch {
      // Full, disabled, or private-mode storage: the filters apply to this visit only.
    }
  }

  onMount(() => {
    isMounted = true;
    restoreFilters();
    startUnsentInputTracking();
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      handleSystemEvent(event, data);
    });
    // Shown per project, the first figures start the round that reads the list.
    if (!perProject) void readProjects();
    void loadSnapshot(true);
  });

  // The frame covers the view while the runtime is stopped; the figures are read again once it runs.
  let wasStopped = false;
  $effect(() => {
    const isStopped = $runtimeStore.isStopped;
    if (wasStopped && !isStopped) void loadSnapshot(false);
    wasStopped = isStopped;
  });

  onDestroy(() => {
    isMounted = false;
    // The deferred reload is this view's obligation: when it goes, the deferral goes with it, so a
    // language change is not blocked for the rest of the session.
    setReloadDeferred(false);
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  /**
   * Reads the figures. The first read draws the skeleton; a later one keeps the figures where they
   * are and says quietly that it reads. A read that fails keeps them too, marked with their time.
   * Reads overlap: one that ends after a later one was answered, or that asked for a window that is
   * no longer chosen, changes nothing. A later read that failed answered nothing.
   *
   * @param announce whether the operator asked for the read, so it is told while it runs
   */
  async function loadSnapshot(announce = false) {
    if (announce && !snapshot) isLoading = true;
    // Only a read the operator asked for is told, and only its own end takes the cue away: a quiet
    // read that ends first says nothing about it.
    const told = announce && snapshot !== null;
    if (told) {
      announcedReads += 1;
      projectsStale = true;
    }
    snapshotReads += 1;
    const read = snapshotReads;
    const asked = selectedWindow;
    /** @returns whether the end of this read still says something about what is shown */
    const counts = () => isMounted && read > snapshotAnswered && asked === selectedWindow;
    try {
      const snap = await apiClient.getSystemSnapshot(asked);
      if (counts()) {
        snapshotAnswered = read;
        showSnapshot(snap);
      }
    } catch (err: unknown) {
      if (counts()) showLoadError(err);
    } finally {
      if (told) announcedReads -= 1;
    }
    // The list of projects that could not be read is asked for again with the figures.
    if (told && isMounted && projectsUnread && !perProject) void readProjects();
  }

  /** The disk of the machine store, whose free space the store's own line says. */
  const storeDisk = $derived(snapshot?.runtime.disks?.find((disk) => disk.machine_store));
  /** The other disks that hold an enrolled project, each with a line of its own. */
  const otherDisks = $derived(
    (snapshot?.runtime.disks ?? []).filter(
      (disk) => !disk.machine_store && disk.projects.length > 0,
    ),
  );

  /** Scrolls to the disks where the address names them, which are there only with the figures. */
  async function showDisksOfAddress(): Promise<void> {
    if (window.location.hash !== `#${SYSTEM_DISKS_ID}`) return;
    await tick();
    document.getElementById(SYSTEM_DISKS_ID)?.scrollIntoView?.();
  }

  /** @param snap the figures the runtime answered, shown from now on */
  function showSnapshot(snap: SystemSnapshot): void {
    if (snapshot === null) void showDisksOfAddress();
    snapshot = snap;
    snapshotAt = new Date();
    loadError = null;
    isLoading = false;
    // Other counts of work can mean another project with work; the same counts read no list again,
    // so work that ends in one project as it starts in another shows with the next change.
    const { plans_by_state, epics_by_state, active_projects_count } = snap.work;
    const counted = JSON.stringify([plans_by_state, epics_by_state, active_projects_count]);
    if (counted !== countedWork) projectsStale = true;
    countedWork = counted;
    if (perProject) void loadProjectWork();
  }

  /** @param err why the figures could not be read; the ones shown stay */
  function showLoadError(err: unknown): void {
    // The failure is a state, not a text: the code is read where it renders, so the words follow
    // a language switch and never show a key.
    loadError = errorCodeOf(err);
    isLoading = false;
    if (loadError === 'network_offline') {
      runtimeStore.update((s) => ({ ...s, isOffline: true }));
    }
  }

  /**
   * Reads the list of projects: which of them have running work is what the per-project lines
   * are asked for. Without the list the work is shown together.
   */
  async function readProjects(): Promise<void> {
    try {
      const response = await apiClient.getProjectExplorer();
      if (!isMounted) return;
      projects = response.all_projects ?? [];
      projectsUnread = false;
    } catch {
      // The projects known from an earlier read stay; without any, none can be asked for.
      if (isMounted && projects.length === 0) projectsUnread = true;
      // The next round asks again, also where the counted work stays the same.
      projectsStale = true;
    }
  }

  /**
   * Reads the work once per project with running work. The runtime answers per project; a project
   * whose read fails says so in its own lines, and the others stay. A round reads the list of
   * projects first where it can have changed: one that started work since belongs to the lines, one
   * that ended does not.
   */
  async function loadProjectWork(): Promise<void> {
    // The runtime sends changed figures up to once a second: a round that still runs is not
    // started again for each of them, one more follows it.
    if (projectWorkRunning) {
      projectWorkOwed = true;
      return;
    }
    projectWorkRunning = true;
    if (projectsStale) {
      projectsStale = false;
      await readProjects();
    }
    const active = projects.filter((p) => p.active_plans_count > 0 || p.active_epics_count > 0);
    const answers = await Promise.all(
      active.map(async (project) => {
        const entry = { id: project.project_id, name: project.display_name };
        try {
          const answer = await apiClient.getSystemSnapshot(selectedWindow, project.project_id);
          return { ...entry, work: answer.work };
        } catch {
          return { ...entry, work: null };
        }
      }),
    );
    projectWorkRunning = false;
    if (!isMounted) return;
    projectWork = answers;
    if (projectWorkOwed) {
      projectWorkOwed = false;
      if (perProject) void loadProjectWork();
    }
  }

  function handleWindowChange(win: 'hour' | 'today' | '7d') {
    selectedWindow = win;
    persistFilters();
    void loadSnapshot(true);
  }

  /** @param choice whether the work is shown together or once per project */
  function handleProjectsChoice(choice: string): void {
    perProject = choice === 'project';
    persistFilters();
    projectsStale = true;
    if (perProject) void loadProjectWork();
  }

  function handleGroupChange(groupBy: 'model' | 'role') {
    selectedGroupBy = groupBy;
    persistFilters();
  }

  /**
   * Opens the overview on the work kind a figure counts.
   *
   * @param focus whether the plans or the epics are shown
   */
  function openOverview(focus: 'plans' | 'epics'): void {
    runtimeStore.update((s) => ({ ...s, overviewFocus: focus }));
    navigateTo('overview');
  }

  /** @returns what the link of a figure of work says of where it leads, see {@link openWork} */
  function workLinkText(
    project: WorkProject | null,
    focus: 'plans' | 'epics',
    state: string,
    count: number,
  ): string {
    if (project) return $t('system.work.link.project', { project: project.name });
    return focus === 'plans'
      ? $t('system.work.link.plans', { state: displayState('plan', state, $t), count })
      : $t('system.work.link.epics', { state: displayState('epic', state, $t), count });
  }

  /**
   * Opens what a figure of work leads to: the project's own view where the figure is one project's,
   * otherwise the overview (`system.adoc#one-step`).
   *
   * @param project the project whose figure it is; `null` for the work of all
   * @param focus whether the plans or the epics are shown in the overview
   */
  function openWork(project: WorkProject | null, focus: 'plans' | 'epics'): void {
    if (project) openProjectInExplorer(project.id);
    else openOverview(focus);
  }

  /**
   * Handles the runtime's events: the metrics refresh, and the upgrade's steps.
   *
   * @param event the event's name
   * @param data its payload
   */
  function handleSystemEvent(event: string, data: unknown): void {
    if (
      event === 'system.metrics' ||
      // A disk that runs short or has space again is announced as an item of what waits.
      event === 'needs_operator.changed' ||
      event === 'runtime.draining' ||
      event === 'runtime.drain_withdrawn'
    ) {
      void loadSnapshot(false);
      return;
    }
    if (event === 'reset') {
      // The runtime no longer holds the events this client missed: the figures are read again, and
      // an upgrade whose steps were among them is asked for (`06-event-catalogue.adoc`, `reset`).
      projectsStale = true;
      void loadSnapshot(false);
      // While an act on the upgrade is not answered the runtime has not said what it does, so
      // nothing it answers now ends the progress: the read follows the answer.
      if (upgradePhase === 'progress') {
        if (isExecutingAction) upgradeReadOwed = true;
        else void readUpgradeAgain();
      }
      return;
    }
    if (event === 'runtime.upgrading') {
      upgradeEpoch += 1;
      const { version, step, withdrawable } = (data ?? {}) as {
        version?: string;
        step?: string;
        withdrawable?: boolean;
      };
      upgradePhase = 'progress';
      upgradeInfo = {
        ...upgradeInfo,
        version: version ?? upgradeInfo.version,
        step: PLACE_OF_STEP[step ?? ''] ?? upgradeInfo.step,
        isBeforeSwitch: STEPS_BEFORE_SWITCH.has(step ?? ''),
        withdrawable,
      };
      return;
    }
    if (event === 'runtime.stopping') {
      // The upgrade stops the runtime to start it again; any other stop is not its step. Once it
      // stops, nothing more is offered (`system.adoc#upgrade-progress`).
      const { then } = (data ?? {}) as { then?: string };
      if (upgradePhase === 'progress' && then === 'restart') {
        upgradeEpoch += 1;
        upgradeInfo = {
          ...upgradeInfo,
          step: 'stop',
          isBeforeSwitch: false,
          withdrawable: false,
        };
      }
      return;
    }
    if (event === 'runtime.upgraded') {
      upgradeEpoch += 1;
      const { to_version: version } = (data ?? {}) as { to_version?: string };
      upgradeInfo = { ...upgradeInfo, version: version ?? upgradeInfo.version };
      upgradePhase = 'reload';
      reloadWaitsForInput = false;
      void loadSnapshot(false);
      maybeReloadAfterUpgrade();
      return;
    }
    if (event === 'runtime.upgrade_failed') {
      upgradeEpoch += 1;
      const {
        version,
        reason,
        rolled_back: rolledBack,
      } = (data ?? {}) as {
        version?: string;
        reason?: string;
        rolled_back?: boolean;
      };
      upgradePhase = 'failed';
      upgradeInfo = { ...upgradeInfo, version: version ?? upgradeInfo.version, reason, rolledBack };
      return;
    }
  }

  /**
   * Asks the runtime where an upgrade is whose events were lost: one that still runs keeps its
   * progress, one that ended on the new release asks for the new app, and one that ended on the
   * installed release gives the progress up, since its failure is told by a report. An event of the
   * upgrade, an act the runtime accepted, or the answer of a later read is newer than the answer; an
   * act that is not answered owes the read.
   */
  async function readUpgradeAgain(): Promise<void> {
    const epoch = upgradeEpoch;
    upgradeReads += 1;
    const read = upgradeReads;
    inFlightUpgradeReads.set(epoch, (inFlightUpgradeReads.get(epoch) ?? 0) + 1);
    let status: Awaited<ReturnType<typeof apiClient.getStatus>> | null = null;
    try {
      status = await apiClient.getStatus();
    } catch {
      status = null;
    } finally {
      const left = (inFlightUpgradeReads.get(epoch) ?? 1) - 1;
      if (left > 0) inFlightUpgradeReads.set(epoch, left);
      else inFlightUpgradeReads.delete(epoch);
    }
    if (!isMounted || epoch !== upgradeEpoch || read < upgradeAnswered) return;
    if (!status) {
      // A read of this epoch that fails leaves no proof that the upgrade still runs: with no
      // earlier read of the same epoch in flight the old progress is taken away.
      if (
        (inFlightUpgradeReads.get(epoch) ?? 0) === 0 &&
        upgradePhase === 'progress' &&
        !isExecutingAction
      ) {
        upgradeAnswered = read;
        upgradePhase = 'idle';
        upgradeInfo = {};
      }
      return;
    }
    upgradeAnswered = read;
    if (upgradePhase !== 'progress') return;
    if (isExecutingAction) {
      upgradeReadOwed = true;
      return;
    }
    const lifecycle = status.state ?? status.lifecycle_state;
    if (lifecycle === 'upgrading' || lifecycle === 'draining' || lifecycle === 'stopped') return;
    if (status.version && status.version === upgradeInfo.version) {
      upgradePhase = 'reload';
      reloadWaitsForInput = false;
      maybeReloadAfterUpgrade();
      return;
    }
    upgradePhase = 'idle';
    upgradeInfo = {};
  }

  /**
   * Loads the app again after an upgrade, unless a field holds text the operator has not sent.
   */
  function maybeReloadAfterUpgrade(force = false): void {
    if (!force && hasUnsentInput()) {
      reloadWaitsForInput = true;
      setReloadDeferred(true);
      return;
    }
    reloadWaitsForInput = false;
    try {
      window.location.reload();
    } catch {
      // A browser that refuses the reload keeps the notice with its own Load again button. Nothing
      // waits for a text then, so nothing tries again by itself.
      setReloadDeferred(true);
      return;
    }
    // Only a reload that returned without navigating leaves the page running the old code: the
    // held catalogue is released then, never before the call that unloads the page.
    setReloadDeferred(false);
  }

  // The reload waits while a field holds text; once the operator sends or clears it, the wait
  // ends and the app loads the new release by itself.
  $effect(() => {
    if (upgradePhase === 'reload' && reloadWaitsForInput && !$hasUnsentInputStore) {
      maybeReloadAfterUpgrade();
    }
  });

  // A send empties its field without an event, and a field can leave the page with its text: while
  // the reload waits, the page is looked at again.
  $effect(() => {
    if (upgradePhase !== 'reload' || !reloadWaitsForInput) return;
    const look = setInterval(() => {
      if (!hasUnsentInput()) maybeReloadAfterUpgrade();
    }, UNSENT_LOOK_MS);
    return () => clearInterval(look);
  });

  function openModal(action: 'stop' | 'restart') {
    activeModal = action;
    modalWhen = 'drain';
    actionError = '';
    actionSuccess = '';
  }

  /** Opens the upgrade's consent screen: the checks first, then the choice of when. */
  function openUpgradeConsent() {
    upgradePhase = 'consent';
    upgradeInfo = {
      version: snapshot?.runtime.upgrade_available_version ?? undefined,
      installed: snapshot?.runtime.version,
      withdrawable: true,
    };
    modalWhen = 'drain';
    rememberUpgrade = false;
    actionError = '';
    actionSuccess = '';
    void readChecksForUpdates();
  }

  /** Reads whether the machine remembers the consent to look for a newer version. */
  async function readChecksForUpdates(): Promise<void> {
    const read = ++checksRead;
    // What an earlier confirmation read says nothing of this one.
    checksForUpdates = null;
    let checks: boolean | null;
    try {
      const settings = await apiClient.getMachineSettings();
      checks = (settings.consents ?? []).some((consent) => consent.kind === 'check_updates');
    } catch {
      // Settings that cannot be read leave the choice open: the runtime decides the upgrade.
      checks = null;
    }
    if (read !== checksRead) return;
    checksForUpdates = checks;
    // A choice taken before the answer does not stand beside the reason it cannot be taken.
    if (checks === false) rememberUpgrade = false;
  }

  function closeModal() {
    activeModal = null;
    actionError = '';
  }

  async function executeLifecycleAction() {
    if (!activeModal) return;
    // The operator can change the radio group while the request runs: the choice the request was
    // sent with is the one the state update must follow.
    const when = modalWhen;
    isExecutingAction = true;
    actionError = '';
    try {
      // An event that arrives while the request is pending is newer than its answer.
      const epochAsked = lifecycleEpochOf();
      if (activeModal === 'stop') {
        await apiClient.stopRuntime(when);
        followOwnStop(when, 'exit', epochAsked);
      } else {
        await apiClient.stopRuntime(when, 'restart');
        followOwnStop(when, 'restart', epochAsked);
      }
      closeModal();
      void loadSnapshot(false);
    } catch (err: unknown) {
      actionError = actFailureText(err, $t('system.action.failed'));
    } finally {
      isExecutingAction = false;
      readOwedUpgrade();
    }
  }

  /** Consents to the upgrade and starts it with the chosen `when`. */
  async function confirmUpgrade() {
    const version = upgradeInfo.version ?? snapshot?.runtime.upgrade_available_version ?? undefined;
    isExecutingAction = true;
    actionError = '';
    upgradeInfo = {
      ...upgradeInfo,
      version,
      step: 'fetch',
      isBeforeSwitch: true,
      installed: snapshot?.runtime.version,
      withdrawable: true,
      rolledBack: false,
    };
    upgradePhase = 'progress';
    // A read owed to an earlier upgrade says nothing of this one.
    upgradeReadOwed = false;
    try {
      await apiClient.upgradeRuntime(
        version,
        modalWhen,
        rememberUpgrade && checksForUpdates !== false,
      );
      upgradeEpoch += 1;
      void loadSnapshot(false);
    } catch (err: unknown) {
      upgradePhase = 'failed';
      upgradeInfo = {
        ...upgradeInfo,
        step: 'fetch',
        // A lost response leaves open whether the upgrade began: nothing is said of what runs.
        isBeforeSwitch: !runtimeWasMissed(err),
        reason: actFailureReason(err, $t('system.action.failed')),
      };
    } finally {
      isExecutingAction = false;
      readOwedUpgrade();
    }
  }

  /** Withdraws the upgrade while it has not switched the links yet. */
  async function withdrawUpgrade() {
    isWithdrawingUpgrade = true;
    actionError = '';
    try {
      await apiClient.withdrawUpgrade();
      upgradePhase = 'withdrawn';
    } catch (err: unknown) {
      // The refusal's own code picks the sentence; it is never printed. Only `not_withdrawable`
      // means the links are switched: another refusal, or a bare HTTP status, is not "too late".
      if (errorCodeOf(err) === 'not_withdrawable') {
        actionError = $t('system.upgrade.too_late');
      } else {
        actionError = $t('system.upgrade.withdraw_failed', {
          reason: actFailureReason(err, $t('system.action.failed')),
        });
      }
    } finally {
      isWithdrawingUpgrade = false;
    }
  }

  /** Hurries the waiting upgrade into the stop now. */
  async function upgradeNow() {
    const version = upgradeInfo.version ?? snapshot?.runtime.upgrade_available_version ?? undefined;
    isExecutingAction = true;
    try {
      await apiClient.upgradeRuntime(version, 'now');
      upgradeEpoch += 1;
      upgradeInfo = { ...upgradeInfo, step: 'stop', isBeforeSwitch: false };
      upgradePhase = 'progress';
    } catch (err: unknown) {
      actionError = actFailureText(err, $t('system.action.failed'));
    } finally {
      isExecutingAction = false;
      readOwedUpgrade();
    }
  }

  /** Makes up the read a `reset` asked for while an act on the upgrade was not answered. */
  function readOwedUpgrade(): void {
    if (!upgradeReadOwed) return;
    upgradeReadOwed = false;
    if (upgradePhase === 'progress') void readUpgradeAgain();
  }

  /** Dismisses a failed upgrade's notice, keeping the system view as it is. */
  function dismissUpgrade(): void {
    upgradePhase = 'idle';
    upgradeInfo = {};
    actionError = '';
  }

  /**
   * The runtime's lifecycle state, which selects its acts (UC-P-02). A withdrawn upgrade leaves the
   * runtime running as it was, so only its notice stays.
   */
  let runtimeState = $derived(
    $runtimeStore.isDraining
      ? 'draining'
      : upgradePhase !== 'idle' && upgradePhase !== 'withdrawn'
        ? 'upgrading'
        : snapshot?.runtime.upgrade_available_version
          ? 'update_available'
          : 'running',
  );

  /** While the runtime drains or upgrades, its own panel carries the acts. */
  let showRuntimeActs = $derived(runtimeState === 'running' || runtimeState === 'update_available');

  /** The runtime card's acts, from the state's table. */
  let runtimeActs = $derived(
    actsFor('runtime', runtimeState).map((spec) => ({
      id: spec.id,
      label: $t(spec.labelKey),
      advisory: spec.advisoryKey ? $t(spec.advisoryKey) : undefined,
      role: spec.role,
      destructive: spec.destructive,
      // An installation the runtime cannot upgrade keeps the act in view, disabled with its reason.
      ...(spec.id === 'upgrade' && snapshot?.runtime.upgrade_possible === false
        ? {
            disabled: true,
            disabledReason: $t('system.upgrade.disabled', {
              reason: snapshot.runtime.upgrade_disabled_reason ?? $t('system.figure.unavailable'),
            }),
          }
        : {}),
    })),
  );

  /** @param id the act the runtime bar reports */
  function handleRuntimeAct(id: string): void {
    switch (id) {
      case 'check':
        void handleCheckUpgrade();
        return;
      case 'stop':
        openModal('stop');
        return;
      case 'restart':
        openModal('restart');
        return;
      case 'upgrade':
        openUpgradeConsent();
        return;
    }
  }

  /**
   * @returns the step index the upgrade reached, for the check list
   */
  let upgradeStepIndex = $derived.by(() => {
    const index = UPGRADE_STEPS.findIndex((step) => step === upgradeInfo.step);
    return Math.max(index, 0);
  });

  /**
   * The sentence of a failed upgrade: a rollback says that the new release did not start and the
   * installed one runs again; a failure before the links are switched changed nothing. The event
   * names no step, so a client that saw none says the failure and its reason alone, and so does one
   * that saw the switch begin and hears of no rollback: nothing says which release runs then.
   */
  const upgradeFailure = $derived.by(() => {
    const reason = upgradeInfo.reason ?? $t('system.figure.unavailable');
    const releases = {
      version: upgradeInfo.version ?? '',
      reason,
      installed: upgradeInfo.installed ?? snapshot?.runtime.version ?? '',
    };
    if (upgradeInfo.rolledBack) return $t('system.upgrade.failed_start', releases);
    const { step, isBeforeSwitch } = upgradeInfo;
    if (!step || !isBeforeSwitch) return $t('system.upgrade.failed', releases);
    return $t('system.upgrade.failed_before', { ...releases, step });
  });

  /**
   * @param step the upgrade step
   * @returns its place in the check list
   */
  function stepState(step: string): 'done' | 'running' | 'pending' {
    const index = UPGRADE_STEPS.findIndex((place) => place === step);
    if (index < upgradeStepIndex) return 'done';
    if (index === upgradeStepIndex) return 'running';
    return 'pending';
  }

  /**
   * The words of one step: what is done is written as done, what is under way or still to come as
   * under way, so the mark and the word never say two things.
   *
   * @param step the upgrade step
   * @param state its place in the check list
   * @returns the step's text
   */
  function stepText(step: string, state: 'done' | 'running' | 'pending'): string {
    return $t(state === 'done' ? 'system.upgrade.step' : 'system.upgrade.step_open', {
      step,
      installed: upgradeInfo.installed ?? snapshot?.runtime.version ?? '',
      version: upgradeInfo.version ?? '',
    });
  }

  /** The version the upgrade leads to, as its panels and its spoken line name it. */
  let upgradeVersion = $derived(
    upgradeInfo.version ?? snapshot?.runtime.upgrade_available_version ?? '',
  );

  /** What a screen reader is told of the upgrade as it goes on: the step alone, never the acts. */
  let upgradeSpoken = $derived.by(() => {
    if (upgradePhase === 'progress') {
      const step = UPGRADE_STEPS[upgradeStepIndex];
      const title = $t('system.upgrade.title', { version: upgradeVersion });
      return `${title} · ${stepText(step, 'running')}`;
    }
    if (upgradePhase === 'reload') {
      const loads = $t('system.mismatch.web', { version: upgradeVersion });
      return reloadWaitsForInput ? `${loads} ${$t('system.upgrade.reload.unsent')}` : loads;
    }
    return '';
  });

  async function handleCheckUpgrade() {
    try {
      actionError = '';
      actionSuccess = '';
      await apiClient.checkUpgrade();
      void loadSnapshot(false);
      actionSuccess = $t('system.upgrade.check_done');
    } catch (err: unknown) {
      actionError = $t('system.upgrade.check_failed', {
        reason: actFailureReason(err, $t('system.action.failed')),
      });
    }
  }

  /**
   * A size the runtime measured, or `not available` where it sent none: an unmeasured figure is
   * never shown as `0 B` (system.adoc, The Requests: `unavailable` where it is not measured).
   *
   * @param bytes the measured size, absent when not measured
   * @returns the text of the figure
   */
  function bytesFigure(bytes: number | undefined): string {
    return bytes === undefined
      ? $t('system.figure.unavailable')
      : formatBytes(bytes, $currentLocale);
  }

  /**
   * A moment the runtime names: an instant is written in the form of the language, and a text the
   * runtime wrote for it is shown as it came. Only a moment that was not sent is not available.
   *
   * @param value the instant or the runtime's text
   * @returns the moment, or an empty string where none was sent
   */
  function momentText(value: string | null | undefined): string {
    return formatTime(value, 'short', $currentLocale) || (value ?? '').trim();
  }

  /** The release that runs with its build, as far as the runtime names one. */
  let versionText = $derived.by(() => {
    if (!snapshot) return '';
    const { version, build_date: date, git_commit: commit } = snapshot.runtime;
    const build = [date, commit ? `(${commit})` : ''].filter(Boolean).join(' ');
    return build ? $t('system.runtime.version_build', { version, build }) : `pm-mcpd ${version}`;
  });

  /** When the runtime last looked for a newer version; empty where it names no check. */
  let checkedAt = $derived(momentText(snapshot?.runtime.upgrade_checked_at));

  /** The jobs that run and those that wait for a slot, over every kind the runtime names. */
  let jobCounts = $derived.by(() => {
    // Every kind the runtime names carries its slots as an object; the locks are a count and a list.
    const kinds = Object.values(snapshot?.jobs ?? {}).flatMap((kind) =>
      kind !== null && typeof kind === 'object' && !Array.isArray(kind)
        ? [kind as { slots_used?: number; queued?: number }]
        : [],
    );
    return {
      running: kinds.reduce((sum, kind) => sum + (kind?.slots_used ?? 0), 0),
      queued: kinds.reduce((sum, kind) => sum + (kind?.queued ?? 0), 0),
    };
  });

  /**
   * @param lock one lock with what holds it
   * @returns the holder, its project and since when it holds the lock, as far as the runtime says
   */
  function lockText(lock: SystemLock): string {
    const since = momentText(lock.since);
    return [
      $t('system.jobs.lock', { kind: lock.kind, title: lock.title }),
      lock.project ?? '',
      since ? $t('common.time.since', { time: since }) : '',
    ]
      .filter((part) => part !== '')
      .join(' · ');
  }

  /**
   * What runs now, as the confirmation of a stop, a restart and an upgrade names it: the running
   * plans and epics, the tasks worked, the running jobs and the workers with those that are busy;
   * `null` where nothing runs (`system.adoc#stop`).
   */
  let runningNow = $derived.by(() => {
    if (!snapshot) return null;
    const plans = snapshot.work.plans_by_state?.running ?? 0;
    const epics = snapshot.work.epics_by_state?.running ?? 0;
    const tasks = snapshot.work.tasks_running ?? 0;
    const jobs = jobCounts.running;
    const workers = snapshot.workers.length;
    const busy = snapshot.workers.filter((w) => w.state.toLowerCase() === 'busy').length;
    if (plans + epics + tasks + jobs + busy === 0) return null;
    const what =
      $t('system.confirm.what', { plans, epics, tasks, jobs, workers }).replace(/^ · /, '') +
      (workers > 0 ? $t('system.confirm.workers_busy', { busy }) : '');
    return $t('system.confirm.running', { what });
  });

  /** Whether the open cleanup job has anything due. */
  let isCleanupDue = $derived(
    snapshot !== null &&
      (snapshot.cleanup.plans_count > 0 ||
        snapshot.cleanup.epics_count > 0 ||
        snapshot.cleanup.logs_count > 0 ||
        (snapshot.cleanup.read_reports_count ?? 0) > 0 ||
        (snapshot.cleanup.unenrolled_projects_count ?? 0) > 0),
  );

  // Derived filtered models
  let displayModels = $derived.by(() => {
    if (!snapshot?.models) return [];
    if (selectedGroupBy === 'role') {
      const byRole = new Map<string, ModelMetric>();
      for (const m of snapshot.models) {
        // A model the runtime names no role for stands under its own name, as in the terminal.
        const key = m.role || m.id;
        let sum = byRole.get(key);
        if (!sum) {
          sum = {
            id: key,
            role: key,
            calls_count: 0,
            tokens_total: 0,
            tokens_in: 0,
            tokens_out: 0,
            errors_count: 0,
            retries_count: 0,
            unmeasured_calls: 0,
            tokens_unmeasured: false,
          };
          byRole.set(key, sum);
        }
        sum.calls_count += m.calls_count;
        sum.tokens_total += m.tokens_total;
        sum.tokens_in += m.tokens_in;
        sum.tokens_out += m.tokens_out;
        sum.errors_count += m.errors_count;
        sum.retries_count += m.retries_count;
        if (m.tokens_unmeasured) {
          sum.tokens_unmeasured = true;
          sum.unmeasured_calls =
            (sum.unmeasured_calls || 0) + (m.unmeasured_calls || m.calls_count);
        }
      }
      return [...byRole.values()];
    }
    return snapshot.models;
  });

  /**
   * @param url the release-notes address the runtime offers, a path of the app or an absolute one
   * @returns an absolute http(s) address, resolved against the app's own origin where it is a path
   */
  function releaseNotesHref(url: string): string {
    if (/^https?:\/\//i.test(url)) return url;
    if (typeof window === 'undefined') return url;
    try {
      return new URL(url, window.location.origin).href;
    } catch {
      return url;
    }
  }

  /** The window: three options that switch what the same figures count. */
  let windowOptions = $derived([
    { id: 'hour', label: $t('system.models.window', { window: 'hour' }) },
    { id: 'today', label: $t('system.models.window', { window: 'today' }) },
    { id: '7d', label: $t('system.models.window', { window: 'week' }) },
  ]);

  /** The grouping of the models: per model or per role. */
  let groupOptions = $derived([
    { id: 'model', label: $t('system.models.per_model') },
    { id: 'role', label: $t('system.models.per_role') },
  ]);

  /** All work together, or the same lines once per project. */
  let projectsChoice = $derived([
    { id: 'together', label: $t('system.work.together') },
    { id: 'project', label: $t('system.work.per_project') },
  ]);

  /** The choice of when a lifecycle act takes effect, drain preselected. */
  let whenOptions = $derived([
    {
      value: 'drain',
      label: $t('system.confirm.drain'),
      description: $t(
        activeModal === 'restart'
          ? 'system.confirm.drain_explain_restart'
          : 'system.confirm.drain_explain',
      ),
    },
    {
      value: 'now',
      label: $t('system.confirm.now'),
      description: $t('system.confirm.now_explain'),
    },
  ]);

  /** The workers as the table's rows; every cell is text the view already formatted. */
  let workerColumns = $derived<DataTableColumn[]>([
    { id: 'role', header: $t('system.workers.col.role'), width: '8rem' },
    { id: 'harness', header: $t('system.workers.col.harness'), width: '5.5rem' },
    { id: 'model', header: $t('system.workers.col.model'), width: '6.5rem' },
    { id: 'state', header: $t('system.workers.col.state'), width: '7rem' },
    { id: 'item', header: $t('system.workers.col.current_item'), width: '8rem' },
  ]);

  let workerRows = $derived<DataTableRow[]>(
    (snapshot?.workers ?? []).map((worker, index) => ({
      id: `${worker.role}-${worker.model}-${index}`,
      cells: {
        role: worker.role,
        harness: worker.harness,
        model: worker.model,
        // A worker whose harness reached its usage limit waits until the limit resets, whatever
        // state it is in beside that (system.adoc, Workers).
        state: worker.usage_limit
          ? $t('common.time.state.usage_limit', {
              harness: worker.usage_limit.harness,
              time: momentText(worker.usage_limit.resets_at),
            })
          : displayState('worker', worker.state, $t),
        item: worker.current_plan_title || '—',
      },
    })),
  );

  /** The models as the table's rows, the same figures the role grouping sums. */
  let modelColumns = $derived<DataTableColumn[]>([
    {
      id: 'model',
      header: $t(
        selectedGroupBy === 'model' ? 'system.models.col.model' : 'system.models.col.role',
      ),
      width: '13rem',
    },
    { id: 'calls', header: $t('system.models.col.calls'), width: '5rem', numeric: true },
    { id: 'tokens', header: $t('system.models.col.tokens'), width: '17rem', numeric: true },
    { id: 'status', header: $t('system.models.col.status'), width: '9rem' },
  ]);

  /**
   * @param model one model row
   * @returns the token figure, or the words of an unmeasured model
   */
  function tokenFigure(model: ModelMetric): string {
    if (model.tokens_unmeasured && model.tokens_total === 0) {
      return $t('system.models.not_measured', { model: model.id.split(':')[0] || model.id });
    }
    return formatSplit(
      model.tokens_total,
      model.tokens_in,
      model.tokens_out,
      false,
      $currentLocale,
    );
  }

  /**
   * @param model one model row
   * @returns what its status cell says: the retries and errors, or the word for a healthy model
   */
  function modelStatus(model: ModelMetric): string {
    const parts: string[] = [];
    if (model.retries_count > 0) {
      parts.push($t('system.models.retry', { count: model.retries_count }));
    }
    if (model.errors_count > 0) {
      parts.push($t('system.models.error', { count: model.errors_count }));
    }
    return parts.length > 0 ? parts.join(' · ') : $t('system.models.ok');
  }

  let modelRows = $derived<DataTableRow[]>(
    displayModels.map((model) => ({
      id: model.id,
      cells: {
        model: model.id,
        calls: String(model.calls_count),
        tokens: tokenFigure(model),
        status: modelStatus(model),
      },
    })),
  );
</script>

{#snippet shortOfSpace(disk: DiskState)}
  {[
    $t('overview.needs.disk_short'),
    ...(disk.jobs_waiting > 0
      ? [$t('overview.needs.disk.waiting', { count: disk.jobs_waiting })]
      : []),
  ].join(' · ')}
  <Button variant="ghost" onclick={() => navigateTo('cleanup')}>
    {$t('overview.needs.act.cleanup_due')}
  </Button>
{/snippet}

<!-- The lines of the work: once for all of it, or once per project with running work. -->
{#snippet workLines(work: WorkMetrics, project: WorkProject | null)}
  <div class="metrics-list list-rows">
    <div class="metric-row list-row">
      <span class="metric-label">{$t('system.work.field.plans')}</span>
      <div class="metric-value tags-row">
        {#if Object.values(work.plans_by_state ?? {}).some((count) => count > 0)}
          {#each Object.entries(work.plans_by_state ?? {}) as [st, count] (st)}
            {#if count > 0}
              <Button
                variant="ghost"
                size="sm"
                aria-label={`${count} ${displayState('plan', st, $t)} — ${workLinkText(
                  project,
                  'plans',
                  st,
                  count,
                )}`}
                onclick={() => openWork(project, 'plans')}
              >
                <CountBadge {count} />
                <StatusLabel tone={stateTone(st)} label={displayState('plan', st, $t)} />
              </Button>
            {/if}
          {/each}
        {:else}
          <span class="text-muted tags-row__plain">{$t('system.work.none_running')}</span>
        {/if}
      </div>
    </div>

    <div class="metric-row list-row">
      <span class="metric-label">{$t('system.work.field.epics')}</span>
      <div class="metric-value tags-row">
        {#if Object.values(work.epics_by_state ?? {}).some((count) => count > 0)}
          {#each Object.entries(work.epics_by_state ?? {}) as [st, count] (st)}
            {#if count > 0}
              <Button
                variant="ghost"
                size="sm"
                aria-label={`${count} ${displayState('epic', st, $t)} — ${workLinkText(
                  project,
                  'epics',
                  st,
                  count,
                )}`}
                onclick={() => openWork(project, 'epics')}
              >
                <CountBadge {count} />
                <StatusLabel tone={stateTone(st)} label={displayState('epic', st, $t)} />
              </Button>
            {/if}
          {/each}
        {:else}
          <span class="text-muted tags-row__plain">{$t('system.work.none_running')}</span>
        {/if}
      </div>
    </div>

    <div class="metric-row list-row">
      <span class="metric-label">{$t('system.work.field.tasks')}</span>
      <span class="metric-value">
        {$t('system.work.tasks', {
          running: work.tasks_running || 0,
          queued: work.tasks_queued || 0,
        })}
      </span>
    </div>

    {#if !project}
      <div class="metric-row list-row">
        <span class="metric-label">{$t('system.work.field.projects')}</span>
        <span class="metric-value tags-row">
          <Button
            variant="ghost"
            size="sm"
            aria-label={`${$t('system.work.projects', {
              count: work.active_projects_count || 0,
            })} — ${$t('system.work.link.projects', {
              count: work.active_projects_count || 0,
            })}`}
            onclick={() => navigateTo('projects')}
          >
            {$t('system.work.projects', { count: work.active_projects_count || 0 })}
          </Button>
        </span>
      </div>
    {/if}
  </div>
{/snippet}

<DashboardPage>
  <div slot="title" class="system-header__titles">
    <h1 class="system-title" tabindex="-1" bind:this={pageHeading}>{$t('system.view.title')}</h1>
    {#if snapshot?.runtime}
      <span class="system-subtitle mono">
        pm-mcpd {snapshot.runtime.version}
      </span>
    {/if}
  </div>

  <div slot="controls" class="system-header__controls">
    {#if projects.length > 0}
      <SegmentedControl
        label={$t('system.work.projects_choice')}
        value={showsPerProject ? 'project' : 'together'}
        options={projectsChoice}
        onChange={handleProjectsChoice}
      />
    {/if}

    <SegmentedControl
      label={$t('system.view.window_label')}
      value={selectedWindow}
      options={windowOptions}
      onChange={(id) => handleWindowChange(id as 'hour' | 'today' | '7d')}
    />

    <IconButton
      icon="act.refresh"
      label={$t('system.view.refresh')}
      advisory={$t('system.view.refresh')}
      onclick={() => loadSnapshot(true)}
    />
  </div>

  <div class="system-container" data-testid="system-view">
    <!-- The region of the notices and of the upgrade: it stands before its text, and holds no act. -->
    <div role="status">
      {#if actionSuccess}
        <div class="notice-alert notice-alert--success">{actionSuccess}</div>
      {/if}
      {#if upgradePhase === 'withdrawn'}
        <div class="notice-alert notice-alert--success" data-testid="upgrade-withdrawn">
          {$t('system.upgrade.withdrawn', {
            installed: upgradeInfo.installed ?? snapshot?.runtime.version ?? '',
          })}
        </div>
      {/if}
      {#if upgradeSpoken}
        <p class="sr-only">{upgradeSpoken}</p>
      {/if}
    </div>

    {#if actionError && activeModal === null}
      <div class="notice-alert notice-alert--danger" role="alert">
        {actionError}
      </div>
    {/if}

    {#if upgradePhase === 'progress'}
      <section class="upgrade-panel" aria-labelledby="upgrade-progress">
        <h2 id="upgrade-progress" class="upgrade-panel__title">
          {$t('system.upgrade.title', { version: upgradeVersion })}
        </h2>
        <ul class="upgrade-steps list-rows" data-testid="upgrade-steps">
          {#each UPGRADE_STEPS as step (step)}
            {@const state = stepState(step)}
            <li
              class="upgrade-step list-row upgrade-step--{state}"
              data-testid={`upgrade-step-${step}`}
            >
              <span class="upgrade-step__glyph" aria-hidden="true">
                {#if state === 'done'}<Icon
                    name="state.check"
                    size={16}
                  />{:else if state === 'running'}<Icon name="state.clock" size={16} />{:else}<Icon
                    name="state.dot"
                    size={16}
                  />{/if}
              </span>
              {stepText(step, state)}
            </li>
          {/each}
        </ul>
        <div class="upgrade-panel__actions">
          {#if upgradeInfo.withdrawable}
            <Button variant="secondary" loading={isWithdrawingUpgrade} onclick={withdrawUpgrade}>
              {$t('system.upgrade.withdraw')}
            </Button>
          {/if}
          {#if upgradeInfo.step === 'wait'}
            <Button variant="primary" loading={isExecutingAction} onclick={upgradeNow}>
              {$t('system.upgrade.now')}
            </Button>
          {/if}
        </div>
      </section>
    {:else if upgradePhase === 'failed'}
      <section class="upgrade-panel upgrade-panel--failed" data-testid="upgrade-failed">
        <p role="alert">
          {upgradeFailure}
        </p>
        <div class="upgrade-panel__actions">
          <Button variant="secondary" onclick={dismissUpgrade}>
            {$t('system.upgrade.dismiss')}
          </Button>
          <Button variant="primary" onclick={openUpgradeConsent}>
            {$t('system.upgrade.try_again')}
          </Button>
        </div>
      </section>
    {:else if upgradePhase === 'reload'}
      <section class="upgrade-panel" data-testid="upgrade-reload">
        <p>{$t('system.mismatch.web', { version: upgradeVersion })}</p>
        {#if reloadWaitsForInput}
          <p class="text-muted text-sm">{$t('system.upgrade.reload.unsent')}</p>
        {/if}
        <div class="upgrade-panel__actions">
          <Button variant="primary" onclick={() => maybeReloadAfterUpgrade(true)}>
            {$t('system.mismatch.load_again')}
          </Button>
        </div>
      </section>
    {/if}

    {#if isLoading && !snapshot}
      <div class="system-loading">
        <Skeleton shape="card" rows={3} label={$t('system.view.loading')} />
      </div>
    {:else if loadError !== null && !snapshot}
      <!-- The page's own first state, in the plain form every page tells it. -->
      <div data-testid="system-error">
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={() => loadSnapshot(true)}
          titleLevel={2}
          announce={false}
        />
      </div>
    {:else if snapshot}
      {#if isRefreshing}
        <p class="system-reading" role="status">{$t('system.view.reading')}</p>
      {/if}
      {#if loadError !== null}
        <!-- A read that failed keeps the figures and says how old they are. -->
        <div class="system-stale" data-testid="system-stale">
          <ErrorState
            code={loadError}
            actionLabel={$t('common.action.retry')}
            onAct={() => loadSnapshot(true)}
            titleLevel={2}
            compact
          />
          <p class="system-stale__time">
            {$t('system.figure.as_of', {
              time:
                formatTime(snapshotAt?.toISOString(), 'short', $currentLocale) ||
                $t('system.figure.unavailable'),
            })}
          </p>
        </div>
      {/if}

      <!-- The one line of the cleanup, also while nothing is due (system.adoc, Cleanup). -->
      <div class="cleanup-line" role="region" aria-label={$t('system.cleanup.title')}>
        <div class="cleanup-line__info">
          <span class="cleanup-line__label"
            ><Icon name="act.clean" size={16} /> {$t('system.cleanup.title')}</span
          >
          <span class="cleanup-line__text">
            {#if isCleanupDue}
              {$t('system.cleanup.line_due', {
                what: cleanupWhat(
                  {
                    plans: snapshot.cleanup.plans_count,
                    epics: snapshot.cleanup.epics_count,
                    logs: snapshot.cleanup.logs_count,
                    reports: snapshot.cleanup.read_reports_count ?? 0,
                    projects: snapshot.cleanup.unenrolled_projects_count ?? 0,
                  },
                  $t,
                ),
                size: formatBytes(snapshot.cleanup.freed_bytes, $currentLocale),
              })}
            {:else}
              {$t('system.cleanup.line_none', {
                time: momentText(snapshot.cleanup.next_check_at) || $t('system.figure.unavailable'),
              })}
            {/if}
          </span>
          <span class="cleanup-line__kept">
            {$t('system.cleanup.line_kept', {
              count: snapshot.cleanup.kept_for_good_count,
              time: momentText(snapshot.cleanup.last_sweep_at) || $t('system.figure.unavailable'),
            })}
          </span>
        </div>
        <Button
          variant={isCleanupDue ? 'secondary' : 'ghost'}
          onclick={() => navigateTo('cleanup')}
        >
          {isCleanupDue ? $t('system.cleanup.review') : $t('system.cleanup.open')}
        </Button>
      </div>

      <div class="system-grid">
        <!-- 1. Runtime Card -->
        <section class="card" aria-labelledby="heading-runtime">
          <div class="card-header">
            <h2 id="heading-runtime" class="card-title">{$t('system.runtime.title')}</h2>
            {#if showRuntimeActs}
              <div class="card-actions">
                <ActionBar acts={runtimeActs} busy={isExecutingAction} onAct={handleRuntimeAct} />
              </div>
            {/if}
          </div>

          <div class="metrics-list list-rows">
            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.version')}</span>
              <span class="metric-value mono">{versionText}</span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.update')}</span>
              {#if snapshot.runtime.upgrade_available_version}
                <span class="metric-value update-value">
                  <strong
                    >{$t('system.runtime.available', {
                      version: snapshot.runtime.upgrade_available_version,
                    })}</strong
                  >
                  {#if snapshot.runtime.upgrade_available_date}
                    <span class="text-muted">{snapshot.runtime.upgrade_available_date}</span>
                  {/if}
                  {#if snapshot.runtime.upgrade_release_notes_url}
                    <ExternalLink
                      href={releaseNotesHref(snapshot.runtime.upgrade_release_notes_url)}
                      label={$t('system.runtime.release_notes')}
                    />
                  {/if}
                  {#if snapshot.runtime.upgrade_release_notes_summary}
                    <span class="update-value__line text-muted"
                      >{snapshot.runtime.upgrade_release_notes_summary}</span
                    >
                  {/if}
                </span>
              {:else}
                <span class="metric-value text-muted">
                  {checkedAt
                    ? $t('system.runtime.checked_at', { time: checkedAt })
                    : $t('system.runtime.not_checked')}
                </span>
              {/if}
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.uptime')}</span>
              <span class="metric-value">
                {momentText(snapshot.runtime.started_at) || $t('system.figure.unavailable')}
                {#if snapshot.runtime.uptime_seconds !== undefined}
                  · {formatDuration(snapshot.runtime.uptime_seconds * 1000, $currentLocale)}
                {/if}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.memory')}</span>
              <span class="metric-value">
                {$t('system.runtime.memory', {
                  used: bytesFigure(snapshot.runtime.memory_used_bytes),
                  max: bytesFigure(snapshot.runtime.memory_max_bytes),
                  resident: bytesFigure(snapshot.runtime.memory_resident_bytes),
                })}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.cpu')}</span>
              <span class="metric-value">
                {#if snapshot.runtime.cpu_measured && typeof snapshot.runtime.cpu_percent === 'number'}
                  {formatPercent(snapshot.runtime.cpu_percent, $currentLocale)}
                {:else}
                  <span class="text-muted">{$t('system.figure.unavailable_reason')}</span>
                {/if}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.store')}</span>
              <span class="metric-value" id={SYSTEM_DISKS_ID}>
                {$t('system.runtime.store', {
                  size: bytesFigure(snapshot.runtime.machine_store_bytes),
                  free: bytesFigure(snapshot.runtime.disk_free_bytes),
                  time:
                    momentText(snapshot.runtime.disk_measured_at) ||
                    $t('system.figure.unavailable'),
                })}
                {#if storeDisk?.short}
                  <span class="disk-line" data-testid="system-store-short">
                    {@render shortOfSpace(storeDisk)}
                  </span>
                {/if}
                {#each otherDisks as disk (disk.projects.map((project) => project.id).join(' '))}
                  <span class="disk-line" data-testid="system-disk">
                    {$t('overview.needs.subject.disk_projects', {
                      projects: disk.projects
                        .map((project) => project.title || project.id)
                        .join(', '),
                    })} · {$t('overview.needs.disk.free', { free: bytesFigure(disk.free_bytes) })}
                    {#if disk.short}
                      · {@render shortOfSpace(disk)}
                    {/if}
                  </span>
                {/each}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.runtime.field.listeners')}</span>
              <span class="metric-value">
                {$t('system.runtime.listeners', {
                  loopback: snapshot.runtime.loopback_address ? 'open' : 'off',
                  loopback_address: snapshot.runtime.loopback_address || '',
                  lan: snapshot.runtime.lan_address ? 'open' : 'off',
                  lan_address: snapshot.runtime.lan_address || '',
                  devices: snapshot.runtime.lan_devices_count || 0,
                })}
              </span>
            </div>
          </div>
        </section>

        <!-- 2. Work Card -->
        <section class="card" aria-labelledby="heading-work">
          <div class="card-header">
            <h2 id="heading-work" class="card-title">{$t('system.work.title')}</h2>
            {#if snapshot.work.recovering_projects && snapshot.work.recovering_projects.length > 0}
              <span class="text-muted text-sm">
                {$t('system.work.recovering')}: {snapshot.work.recovering_projects.join(', ')}
              </span>
            {/if}
          </div>

          {#if showsPerProject && !projectWork}
            <p class="text-muted text-sm">{$t('system.view.reading')}</p>
          {:else if showsPerProject}
            {#each projectWork ?? [] as project (project.id)}
              <div class="project-work" role="group" aria-label={project.name}>
                <h3 class="project-work__name">{project.name}</h3>
                {#if project.work}
                  {@render workLines(project.work, project)}
                {:else}
                  <p class="text-muted text-sm">{$t('system.figure.unavailable')}</p>
                {/if}
              </div>
            {:else}
              <p class="text-muted text-sm">{$t('system.work.none_running')}</p>
            {/each}
          {:else}
            {@render workLines(snapshot.work, null)}
          {/if}
        </section>

        <!-- 3. Workers Card -->
        <section class="card" aria-labelledby="heading-workers">
          <div class="card-header">
            <h2 id="heading-workers" class="card-title">{$t('system.workers.title')}</h2>
            <CountBadge
              count={snapshot.workers.length}
              label={$t('system.workers.count', {
                count: snapshot.workers.length,
                busy: snapshot.workers.filter((w) => w.state.toLowerCase() === 'busy').length,
                idle: snapshot.workers.filter((w) => w.state.toLowerCase() === 'idle').length,
              })}
            />
          </div>

          <DataTable
            columns={workerColumns}
            rows={workerRows}
            label={$t('system.workers.title')}
            compact
            stack
          >
            <svelte:fragment slot="empty">
              <span class="text-muted text-center">{$t('system.workers.none')}</span>
            </svelte:fragment>
          </DataTable>
        </section>

        <!-- 4. Jobs Card -->
        <section class="card" aria-labelledby="heading-jobs">
          <div class="card-header">
            <h2 id="heading-jobs" class="card-title">{$t('system.jobs.title')}</h2>
            <CountBadge
              count={jobCounts.running + jobCounts.queued}
              label={$t('system.jobs.count', jobCounts)}
            />
          </div>

          <div class="metrics-list list-rows">
            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.jobs.field.build_slots')}</span>
              <span class="metric-value">
                {$t('system.jobs.slots', {
                  used: snapshot.jobs.build?.slots_used || 0,
                  total: snapshot.jobs.build?.slots_total ?? 0,
                  queued: snapshot.jobs.build?.queued || 0,
                })}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.jobs.field.test_slots')}</span>
              <span class="metric-value">
                {$t('system.jobs.slots', {
                  used: snapshot.jobs.test?.slots_used || 0,
                  total: snapshot.jobs.test?.slots_total ?? 0,
                  queued: snapshot.jobs.test?.queued || 0,
                })}
              </span>
            </div>

            <div class="metric-row list-row">
              <span class="metric-label">{$t('system.jobs.field.locks')}</span>
              {#if snapshot.jobs.locks && snapshot.jobs.locks.length > 0}
                <!-- The count is one step from the locks it counts (system.adoc, One Step). -->
                <div class="metric-value tags-row locks">
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-expanded={locksOpen}
                    aria-controls="system-locks"
                    onclick={() => {
                      locksOpen = !locksOpen;
                    }}
                  >
                    {$t('system.jobs.locks_held', { count: snapshot.jobs.locks_held || 0 })}
                  </Button>
                  <ul
                    id="system-locks"
                    class="locks__list"
                    aria-label={$t('system.jobs.field.locks')}
                    hidden={!locksOpen}
                  >
                    {#each snapshot.jobs.locks as lock, index (`${lock.kind}:${lock.title}:${index}`)}
                      <li>{lockText(lock)}</li>
                    {/each}
                  </ul>
                </div>
              {:else}
                <span class="metric-value">
                  {$t('system.jobs.locks_held', { count: snapshot.jobs.locks_held || 0 })}
                </span>
              {/if}
            </div>
          </div>
        </section>

        <!-- 5. Models Usage Card -->
        <section class="card card--full models-card" aria-labelledby="heading-models">
          <div class="card-header">
            <div class="models-title-row">
              <h2 id="heading-models" class="card-title">{$t('system.models.title')}</h2>
              <span class="text-muted text-sm">
                <!-- The window the figures are of, which a read that fails leaves behind the choice. -->
                {$t('system.models.window', {
                  window: snapshot.window === '7d' ? 'week' : snapshot.window,
                })}
              </span>
            </div>

            <SegmentedControl
              label={$t('system.models.grouping')}
              value={selectedGroupBy}
              options={groupOptions}
              onChange={(id) => handleGroupChange(id as 'model' | 'role')}
            />
          </div>

          <DataTable
            columns={modelColumns}
            rows={modelRows}
            label={$t('system.models.title')}
            compact
            stack
          >
            <svelte:fragment slot="empty">
              <span class="text-muted text-center">{$t('system.models.none')}</span>
            </svelte:fragment>
          </DataTable>
        </section>
      </div>
    {/if}
  </div>
</DashboardPage>

<!-- Upgrade Consent Dialogue -->
<Dialog
  open={upgradePhase === 'consent' && snapshot !== null}
  title={snapshot
    ? $t('system.upgrade.consent', {
        installed: snapshot.runtime.version,
        version: snapshot.runtime.upgrade_available_version ?? '',
      })
    : ''}
  testid="upgrade-consent"
  returnFocusElement={pageHeading}
  onClose={() => {
    upgradePhase = 'idle';
  }}
>
  {#if snapshot}
    <p class="upgrade-summary text-sm">
      <span>
        {$t('system.upgrade.summary', {
          installed: snapshot.runtime.version,
          version: snapshot.runtime.upgrade_available_version ?? '',
          date: snapshot.runtime.upgrade_available_date ?? 'none',
        })}
      </span>
      {#if snapshot.runtime.upgrade_release_notes_url}
        <ExternalLink
          href={releaseNotesHref(snapshot.runtime.upgrade_release_notes_url)}
          label={$t('system.runtime.release_notes')}
        />
      {/if}
    </p>
    <p class="text-sm">{runningNow ?? $t('system.confirm.nothing_runs')}</p>
    <p class="text-muted text-sm">
      {$t('system.upgrade.explain', {
        installed: snapshot.runtime.version,
        version: snapshot.runtime.upgrade_available_version ?? '',
      })}
    </p>

    <h3 class="dialog-section-title">{$t('system.upgrade.check.title')}</h3>
    <ul class="upgrade-check-list list-rows" data-testid="upgrade-check-list">
      <!-- What is in the way is waited for: a clock, never the tick of a passed check. -->
      {#each [{ key: 'running_workers', count: snapshot.workers.filter((w) => w.state.toLowerCase() === 'busy').length }, { key: 'active_builds', count: snapshot.jobs.build?.slots_used ?? 0 }] as check (check.key)}
        <li class="upgrade-check list-row">
          <span class="upgrade-step__glyph" aria-hidden="true"
            ><Icon name={check.count > 0 ? 'state.clock' : 'state.check'} size={16} /></span
          >
          {$t(`system.upgrade.check.${check.key}`, { count: check.count })}
        </li>
      {/each}
      <li class="upgrade-check list-row">
        {#if snapshot.runtime.dirty_worktrees !== null && snapshot.runtime.dirty_worktrees !== undefined}
          <span class="upgrade-step__glyph" aria-hidden="true">
            <Icon
              name={snapshot.runtime.dirty_worktrees === 0 ? 'state.check' : 'state.error'}
              size={16}
            />
          </span>
          {$t('system.upgrade.check.dirty_worktrees', {
            count: snapshot.runtime.dirty_worktrees,
          })}
        {:else}
          <span class="upgrade-step__glyph" aria-hidden="true"
            ><Icon name="state.dot" size={16} /></span
          >
          {$t('system.upgrade.check.dirty_reported')}
        {/if}
      </li>
    </ul>

    <RadioGroup
      legend={$t('system.confirm.when')}
      name="upgradeWhen"
      value={modalWhen}
      options={whenOptions}
      onchange={(value) => {
        modalWhen = value as 'drain' | 'now';
      }}
    />

    <!-- The one remember choice of the confirmation, unchecked (system.adoc, upgrade-remember). -->
    <CheckField
      bind:checked={rememberUpgrade}
      label={$t('system.upgrade.remember')}
      disabled={checksForUpdates === false}
      disabledReason={$t('system.upgrade.remember_needs_check')}
      testid="upgrade-remember"
    />
  {/if}

  <svelte:fragment slot="footer">
    <Button
      variant="ghost"
      onclick={() => {
        upgradePhase = 'idle';
      }}
    >
      {$t('system.confirm.not_now')}
    </Button>
    <Button variant="primary" loading={isExecutingAction} onclick={confirmUpgrade}>
      {$t('system.confirm.do', { act: 'upgrade', when: modalWhen })}
    </Button>
  </svelte:fragment>
</Dialog>

<!-- Modal Confirmation Dialogue -->
<ConfirmDialog
  open={activeModal !== null}
  title={$t('system.confirm.title', {
    act: activeModal ?? '',
    version: snapshot?.runtime.upgrade_available_version || '',
  })}
  consequences={[
    runningNow ?? $t('system.confirm.nothing_runs'),
    activeModal === 'stop' ? $t('system.confirm.stop_note') : $t('system.confirm.restart_note'),
  ]}
  actionLabel={$t('system.confirm.do', {
    act: activeModal ?? '',
    when: runningNow === null ? 'none' : modalWhen,
  })}
  cancelLabel={activeModal === 'restart' ? $t('common.action.cancel') : $t('system.confirm.keep')}
  busy={isExecutingAction}
  testid="lifecycle-confirm"
  onConfirm={executeLifecycleAction}
  onClose={closeModal}
>
  <!-- With nothing running there is nothing to wait for, so no choice of when is asked. -->
  {#if runningNow !== null}
    <RadioGroup
      legend={$t('system.confirm.when')}
      name="modalWhen"
      value={modalWhen}
      options={whenOptions}
      onchange={(value) => {
        modalWhen = value as 'drain' | 'now';
      }}
    />
  {/if}
  {#if actionError}
    <p class="notice-alert notice-alert--danger" role="alert" data-testid="lifecycle-error">
      {actionError}
    </p>
  {/if}
</ConfirmDialog>

<style>
  .system-container {
    min-inline-size: 0;
    max-inline-size: 100%;
    inline-size: 100%;
  }

  .system-title {
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    margin: 0;
    color: var(--color-text-primary);
  }

  .system-header__titles {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .system-subtitle {
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  .system-header__controls {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  .system-reading,
  .system-stale__time {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .system-reading {
    margin-block-end: var(--space-3);
  }

  /* Old figures: the failure and their time stand above them, in the plain form of every page. */
  .system-stale {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    margin-block-end: var(--space-4);
  }

  .cleanup-line {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-4);
    padding: var(--space-4) var(--space-6);
    background-color: var(--color-bg-subtle);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    margin-block-end: var(--space-6);
    min-inline-size: 0;
  }

  .cleanup-line__info {
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: var(--space-1) var(--space-3);
    min-inline-size: 0;
  }

  .cleanup-line__label {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .cleanup-line__text {
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }

  .cleanup-line__kept {
    flex-basis: 100%;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .system-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: var(--space-6);
  }

  .card {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-5);
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    min-inline-size: 0;
  }

  .card--full {
    grid-column: 1 / -1;
  }

  .card-header {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    align-items: center;
    gap: var(--space-3);
    border-block-end: 1px solid var(--color-border);
    padding-block-end: var(--space-3);
    min-inline-size: 0;
  }

  .card-title {
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    margin: 0;
    color: var(--color-text-primary);
  }

  .card-actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  /* One label column per card: the list sets the two columns and every row takes them over, so
     the longest label of the card decides where all its values start. */
  .metrics-list {
    display: grid;
    grid-template-columns: max-content minmax(0, 1fr);
    /* The line separates the rows, so no gap between them; the label column keeps its distance. */
    gap: 0 var(--space-4);
  }

  .metric-row {
    display: grid;
    grid-column: 1 / -1;
    grid-template-columns: subgrid;
    align-items: start;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
  }

  .metric-label {
    color: var(--color-text-secondary);
    font-weight: var(--weight-medium);
    min-inline-size: 5rem;
  }

  .metric-value {
    color: var(--color-text-primary);
    text-align: start;
    min-inline-size: 0;
  }

  .disk-line {
    display: block;
    margin-block-start: var(--space-1);
  }

  .tags-row {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    justify-content: flex-start;
    align-items: center;
    /* A chip's own inset is taken back, so its text starts on the line of the plain values. */
    margin-inline-start: calc(-1 * var(--space-3));
  }

  .tags-row__plain {
    margin-inline-start: var(--space-3);
  }

  .update-value {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-1) var(--space-3);
  }

  .update-value__line {
    flex-basis: 100%;
  }

  .locks {
    flex-direction: column;
    align-items: flex-start;
  }

  .locks__list {
    margin: 0;
    padding-inline-start: calc(var(--space-3) + 1.25rem);
  }

  .project-work {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .project-work__name {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  /* The table fills its full-width card instead of stopping at the sum of its columns. */
  .models-card :global(.data-table) {
    max-inline-size: none;
  }

  .upgrade-panel {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-4) var(--space-5);
    margin-block-end: var(--space-5);
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .upgrade-panel--failed {
    border-color: var(--color-danger);
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
  }

  .upgrade-panel__title {
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    margin: 0;
  }

  .upgrade-panel__actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-3);
    flex-wrap: wrap;
  }

  .upgrade-steps,
  .upgrade-check-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .upgrade-step,
  .upgrade-check {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
  }

  .upgrade-step--pending {
    color: var(--color-text-muted);
  }

  .upgrade-step--running {
    font-weight: var(--weight-semibold);
  }

  .upgrade-step__glyph {
    inline-size: 1rem;
    text-align: center;
    font-weight: var(--weight-semibold);
  }

  .upgrade-summary {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-1) var(--space-3);
    margin: 0;
  }

  .dialog-section-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    margin: var(--space-4) 0 var(--space-2) 0;
  }

  .notice-alert {
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    margin-block-end: var(--space-4);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }

  .notice-alert--success {
    background-color: var(--color-success-subtle);
    color: var(--color-success);
  }

  .notice-alert--danger {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
  }

  @media (max-width: 899px) {
    .system-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
