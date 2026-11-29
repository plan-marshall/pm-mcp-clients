<script lang="ts">
  import { onMount, onDestroy } from 'svelte';
  import { get } from 'svelte/store';
  import { t, currentLocale } from '../i18n';
  import Button from '../components/Button.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { errorCodeOf } from '../api/errors';
  import FilterInput from '../components/FilterInput.svelte';
  import WorkControlPanel from '../components/WorkControlPanel.svelte';
  import KindMark from '../components/KindMark.svelte';
  import ReasonBadge from '../components/ReasonBadge.svelte';
  import PhaseLabel from '../components/PhaseLabel.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import SegmentedControl from '../components/SegmentedControl.svelte';
  import IconButton from '../components/IconButton.svelte';
  import { buildHaystack, matchesHaystack, tokenize } from '../utils/filterText';
  import { displayState, displayUnit, hasUnitName } from '../display';
  import { projectCountsText } from '../display/projectCounts';
  import { formatDuration, formatTime } from '../display/format';
  import {
    apiClient,
    type ProjectSummary,
    type ProjectDetailResponse,
    type ActivePlanSummary,
    type ActiveEpicSummary,
    type AlongsideLanding,
    type EndedWorkPage,
    type QueuedRevisionRecord,
  } from '../api/client';
  import {
    runtimeStore,
    openPlanView,
    openEpicView,
    openEndedPlanView,
    openCompletionReport,
    type RuntimeState,
  } from '../stores/runtime';
  import { readRememberedPlace, writeRememberedPlace } from '../navigation/rememberedPlace';
  import { carriesAppMark, openedFromOutside, writeAddress } from '../navigation/history';
  import { openStartWork, openStartEntry } from '../stores/start';
  import { openGitSource } from '../stores/gitSource';

  let projects: ProjectSummary[] = [];
  let selectedProjectId: string | null = null;
  let detail: ProjectDetailResponse | null = null;
  let viewMode: 'plan' | 'epic' = 'plan';

  let showEnded = false;
  let endedPage: EndedWorkPage | null = null;
  let currentEndedPage = 1;
  let detailRequestGeneration = 0;
  let endedRequestGeneration = 0;
  let mounted = false;
  let lastStoreEnded = false;
  let lastStoreGroup: 'epic' | null = null;
  let lastStoreProject: string | null = null;

  $: viewOptions = [
    { id: 'plan', label: $t('overview.view.by_plan') },
    { id: 'epic', label: $t('overview.view.by_epic') },
  ];

  let isLoadingProjects = false;
  let isLoadingDetail = false;
  let isLoadingEnded = false;
  let errorCode: string | null = null;
  /** Whether the projects read has been served at least once, so a later failure is an arrival. */
  let hasShownProjects = false;
  /** The code of a failed detail read, which `ErrorState` resolves to its words. */
  let detailError: string | null = null;
  /** The code of a failed read of the ended-work page, or `null`. */
  let endedError: string | null = null;
  // The page that failed to load: Try again asks for it, not for the page that was open before.
  let failedEndedPage = 1;

  let unsubscribeEvents: (() => void) | null = null;
  /** The plan or epic whose actions the operator opened from its row. */
  let controlSubject: { kind: 'plan' | 'epic'; id: string } | null = null;

  /** The filter of the running-work lists; the project tiles are navigation, not list items. */
  let runningQuery = '';
  /** The filter of the ended-work page. */
  let endedQuery = '';

  /**
   * @param plan a running plan
   * @returns the identifier the list and the filter use
   */
  function planKeyOf(plan: ActivePlanSummary): string {
    return plan.plan_id;
  }

  /**
   * @param epic a running epic
   * @returns the identifier the list and the filter use
   */
  function epicKeyOf(epic: ActiveEpicSummary): string {
    return epic.epic_id;
  }

  /**
   * @param item an ended-work row
   * @returns the identifier the table and the filter use
   */
  function endedKeyOf(item: EndedWorkPage['items'][number]): string {
    return item.id ?? item.item_id ?? item.title;
  }

  /**
   * The fields a running plan shows, for the shared filter.
   *
   * @param plan the running plan
   * @returns every visible value
   */
  function planFilterFields(plan: ActivePlanSummary): Array<string | null | undefined> {
    return [
      plan.plan_id,
      plan.title,
      selectedProject?.display_name,
      selectedProject?.project_id,
      plan.epic_id,
      plan.epic_title,
      getPlanPhase(plan),
      getPlanState(plan),
      plan.off_track_signal,
    ];
  }

  /**
   * The fields a running epic shows, for the shared filter.
   *
   * @param epic the running epic
   * @returns every visible value
   */
  function epicFilterFields(epic: ActiveEpicSummary): Array<string | null | undefined> {
    const epicPlans = getEpicPlans(epic, detail?.plans ?? []);
    return [
      epic.epic_id,
      epic.title,
      selectedProject?.display_name,
      selectedProject?.project_id,
      epic.needs_operator_kind,
      ...epicPlans.flatMap((plan) => [plan.title, plan.plan_id]),
    ];
  }

  /**
   * The fields an ended-work row shows, for the shared filter.
   *
   * @param item the ended-work row
   * @returns every visible value
   */
  function endedFilterFields(
    item: EndedWorkPage['items'][number],
  ): Array<string | null | undefined> {
    return [
      item.id,
      item.item_id,
      item.kind,
      item.title,
      item.outcome,
      item.terminal_reason,
      item.reason,
      item.ended_at,
      formatRelative(item.ended_at),
    ];
  }

  /**
   * Builds one normalized haystack per item, so filtering does not re-normalize on each keystroke.
   *
   * @param items the list
   * @param keyOf the identifier of an item
   * @param fieldsOf the values the item shows
   * @returns the haystacks by identifier
   */
  function indexItems<T>(
    items: T[],
    keyOf: (item: T) => string,
    fieldsOf: (item: T) => Array<string | null | undefined>,
  ): Map<string, string> {
    const index = new Map<string, string>();
    for (const item of items) index.set(keyOf(item), buildHaystack(fieldsOf(item)));
    return index;
  }

  /**
   * @param items the list
   * @param query the operator's query
   * @param keyOf the identifier of an item
   * @param index the item haystacks
   * @returns the items that match, in the served order
   */
  function applyFilter<T>(
    items: T[],
    query: string,
    keyOf: (item: T) => string,
    index: Map<string, string>,
  ): T[] {
    const tokens = tokenize(query);
    if (tokens.length === 0) return items;
    return items.filter((item) => matchesHaystack(tokens, index.get(keyOf(item)) ?? ''));
  }

  $: planHaystacks = indexItems(detail?.plans ?? [], planKeyOf, planFilterFields);
  $: epicHaystacks = indexItems(detail?.epics ?? [], epicKeyOf, epicFilterFields);
  $: endedHaystacks = indexItems(endedPage?.items ?? [], endedKeyOf, endedFilterFields);
  $: filteredPlans = applyFilter(detail?.plans ?? [], runningQuery, planKeyOf, planHaystacks);
  $: filteredEpics = applyFilter(detail?.epics ?? [], runningQuery, epicKeyOf, epicHaystacks);
  $: filteredEndedItems = applyFilter(
    endedPage?.items ?? [],
    endedQuery,
    endedKeyOf,
    endedHaystacks,
  );

  $: selectedProject = projects.find((p) => p.project_id === selectedProjectId) || null;

  function syncFromAddress(address: RuntimeState): void {
    const focus = address.overviewFocus;
    if (focus === 'plans') {
      viewMode = 'plan';
      runtimeStore.update((state) => ({ ...state, overviewFocus: null }));
    } else if (focus === 'epics') {
      viewMode = 'epic';
      runtimeStore.update((state) => ({ ...state, overviewFocus: null }));
    }

    const storeGroup = address.lensGroup ?? null;
    if (storeGroup !== lastStoreGroup) {
      lastStoreGroup = storeGroup;
      viewMode = storeGroup === 'epic' ? 'epic' : 'plan';
    }

    // The project is applied before the mode: an ended page belongs to the project it was read
    // for, so the mode's read must already see the project the address now names.
    const storeProject = address.lensProject ?? null;
    let projectChanged = false;
    if (storeProject !== lastStoreProject) {
      if (
        storeProject &&
        storeProject !== selectedProjectId &&
        projects.some((p) => p.project_id === storeProject)
      ) {
        // The marker advances only for a project this view applied. A project the address names
        // while the list is still loading is applied by `loadProjects` when the list arrives.
        lastStoreProject = storeProject;
        projectChanged = true;
        detailRequestGeneration += 1;
        selectedProjectId = storeProject;
        void loadProjectDetail(storeProject);
      } else if (!storeProject) {
        lastStoreProject = null;
      }
    }

    const storeEnded = address.lensMode === 'ended';
    if (storeEnded !== lastStoreEnded) {
      lastStoreEnded = storeEnded;
      if (storeEnded) {
        showEnded = true;
        currentEndedPage = 1;
        if (selectedProjectId) {
          void loadEndedWork(selectedProjectId, 1);
        }
      } else {
        showEnded = false;
        currentEndedPage = 1;
        endedRequestGeneration += 1;
        endedPage = null;
        endedError = null;
      }
    } else if (storeEnded && projectChanged) {
      // The ended page holds the rows of the project it was read for. A new project drops them and
      // reads its own, so the heading and the rows never name two projects.
      currentEndedPage = 1;
      endedRequestGeneration += 1;
      endedPage = null;
      endedError = null;
      if (selectedProjectId) {
        void loadEndedWork(selectedProjectId, 1);
      }
    }
  }

  $: if (mounted && $runtimeStore.currentRoute === 'overview') {
    syncFromAddress($runtimeStore);
  }

  // The app renders in the browser only (`ssr = false` in the root layout), so the view reaches
  // `localStorage` without asking whether a window exists.
  onMount(async () => {
    // The address wins over the remembered place: the lens's grouping and its scope are read from
    // it, and only where it names neither — and the history entry is not a marked bare /overview —
    // does the place decide.
    const address = get(runtimeStore);
    const place = readRememberedPlace();
    const markedBareOverview =
      typeof window !== 'undefined' &&
      (carriesAppMark(window.history.state) || !openedFromOutside()) &&
      window.location.pathname === '/overview' &&
      window.location.search === '';
    if (address.lensGroup === 'epic' || (!markedBareOverview && place.group === 'epic')) {
      viewMode = 'epic';
    }
    // A figure of the system view asked for the plans or the epics; consume it once.
    const focus = address.overviewFocus;
    if (focus === 'plans') {
      viewMode = 'plan';
      runtimeStore.update((state) => ({ ...state, overviewFocus: null }));
    } else if (focus === 'epics') {
      viewMode = 'epic';
      runtimeStore.update((state) => ({ ...state, overviewFocus: null }));
    }
    if (address.lensProject) {
      selectedProjectId = address.lensProject;
    } else if (address.selectedProjectId) {
      selectedProjectId = address.selectedProjectId;
    } else if (!markedBareOverview && place.project) {
      selectedProjectId = place.project;
    }
    // The mode is the address's, never the remembered place's: a running-work address opens
    // running work even after the operator looked at Ended Work last time.
    showEnded = address.lensMode === 'ended';
    // The store names the project another view opened one step ago; it wins over the one this
    // browser last selected.
    const fromStore = get(runtimeStore).selectedProjectId;
    if (fromStore) {
      selectedProjectId = fromStore;
      // The store names a project another view opened one step ago. Consume it once, so a
      // later visit falls back to the browser's own selection rather than snapping back.
      runtimeStore.update((s) => ({ ...s, selectedProjectId: null }));
    }

    lastStoreEnded = address.lensMode === 'ended';
    lastStoreGroup = address.lensGroup ?? null;
    lastStoreProject = address.lensProject ?? null;
    mounted = true;

    unsubscribeEvents = apiClient.subscribeEvents((event) => {
      if (
        event === 'project.work_started' ||
        event === 'project.work_ended' ||
        event === 'project.changed' ||
        event === 'phase.changed' ||
        event === 'activity.changed' ||
        event === 'needs_operator.changed' ||
        event === 'task.off_track'
      ) {
        void refreshAll();
      }
    });

    await loadProjects();
    if (showEnded && selectedProjectId) {
      await loadEndedWork(selectedProjectId, currentEndedPage);
    }
  });

  onDestroy(() => {
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  async function loadProjects() {
    isLoadingProjects = true;
    errorCode = null;
    try {
      const res = await apiClient.getProjects();
      projects = res.projects || [];
      hasShownProjects = true;
      if (projects.length > 0) {
        // A project the address names wins over the fallback: the address may have changed while
        // this list was loading, and the first project is only what a silent list falls back to.
        const addressed = get(runtimeStore).lensProject ?? null;
        if (addressed !== null && projects.some((p) => p.project_id === addressed)) {
          lastStoreProject = addressed;
          selectedProjectId = addressed;
        } else if (
          !selectedProjectId ||
          !projects.some((p) => p.project_id === selectedProjectId)
        ) {
          selectedProjectId = projects[0].project_id;
        }
        await loadProjectDetail(selectedProjectId ?? projects[0].project_id);
      } else {
        selectedProjectId = null;
        detail = null;
      }
    } catch (err: unknown) {
      errorCode = errorCodeOf(err);
    } finally {
      isLoadingProjects = false;
    }
  }

  async function loadProjectDetail(projectId: string) {
    const requestGeneration = ++detailRequestGeneration;
    isLoadingDetail = true;
    detailError = null;
    try {
      const res = await apiClient.getProjectDetail(projectId);
      if (projectId === selectedProjectId && requestGeneration === detailRequestGeneration) {
        detail = res;
      }
    } catch (err: unknown) {
      if (projectId === selectedProjectId && requestGeneration === detailRequestGeneration) {
        detail = null;
        detailError = errorCodeOf(err);
      }
    } finally {
      if (requestGeneration === detailRequestGeneration) {
        isLoadingDetail = false;
      }
    }
  }

  async function refreshAll() {
    try {
      const res = await apiClient.getProjects();
      projects = res.projects || [];
      hasShownProjects = true;
      if (selectedProjectId) {
        if (projects.some((p) => p.project_id === selectedProjectId)) {
          await loadProjectDetail(selectedProjectId);
          if (showEnded) {
            await loadEndedWork(selectedProjectId, currentEndedPage);
          }
        } else if (projects.length > 0) {
          selectProject(projects[0].project_id);
        } else {
          selectedProjectId = null;
          detail = null;
        }
      }
    } catch {
      // background refresh fail soft
    }
  }

  /**
   * Opens the actions of one plan or epic beside the project, without leaving the overview.
   *
   * @param kind the subject's kind
   * @param id the plan or epic
   */
  function openControls(kind: 'plan' | 'epic', id: string) {
    controlSubject = { kind, id };
  }

  function closeControls() {
    controlSubject = null;
  }

  function selectProject(projectId: string) {
    detailRequestGeneration += 1;
    endedRequestGeneration += 1;
    selectedProjectId = projectId;
    showEnded = false;
    endedPage = null;
    endedError = null;
    currentEndedPage = 1;
    writeRememberedPlace({
      ...readRememberedPlace(),
      project: projectId,
      planId: null,
      epicId: null,
    });
    // The scope is the address's: the writer replaces `/overview` with the project it names.
    lastStoreProject = projectId;
    lastStoreEnded = false;
    runtimeStore.update((s) => ({
      ...s,
      lensProject: projectId,
      selectedProjectId: projectId,
      lensMode: null,
    }));
    writeAddress(
      {
        route: 'overview',
        project: projectId,
        group: viewMode === 'epic' ? 'epic' : undefined,
      },
      'replace',
    );
    void loadProjectDetail(projectId);
  }

  /**
   * Opens an ended item as it ended: a plan in its plan view, an epic in its epic view.
   *
   * @param item the ended work row
   */
  function openEndedItem(item: EndedWorkPage['items'][number]) {
    const id = item.id ?? item.item_id;
    if (!id) return;
    if (item.kind === 'epic') {
      openEpicView(id);
      return;
    }
    openEndedPlanView({
      plan_id: id,
      outcome: item.outcome ?? null,
      reason: item.reason ?? null,
      ended_at: item.ended_at ?? null,
    });
  }

  /**
   * Opens an ended plan's completion report in one step.
   *
   * @param item the ended work row of a plan
   */
  function openEndedReport(item: EndedWorkPage['items'][number]) {
    const id = item.id ?? item.item_id;
    if (!id) return;
    openCompletionReport(id);
  }

  function setViewMode(mode: 'plan' | 'epic') {
    viewMode = mode;
    writeRememberedPlace({ ...readRememberedPlace(), group: mode });
    // The grouping is the address's too, so a reload opens the same list — on the project the view
    // shows, which the address may not name yet (a first-project fallback, a remembered place).
    const project = selectedProjectId ?? get(runtimeStore).lensProject;
    lastStoreGroup = mode === 'epic' ? 'epic' : null;
    runtimeStore.update((s) => ({ ...s, lensGroup: mode === 'epic' ? 'epic' : null, lensProject: project }));
    writeAddress(
      {
        route: 'overview',
        project: project ?? undefined,
        group: mode === 'epic' ? 'epic' : undefined,
        mode: showEnded ? 'ended' : undefined,
      },
      'replace',
    );
  }

  async function openEndedWork() {
    showEnded = true;
    currentEndedPage = 1;
    // The mode is the address's: the view writes it so a reload and the browser's back return to
    // Ended Work, and a click on Running work (a push of an address without it) leaves it.
    const project = selectedProjectId ?? undefined;
    lastStoreEnded = true;
    runtimeStore.update((s) => ({ ...s, lensMode: 'ended' }));
    writeAddress(
      {
        route: 'overview',
        project,
        mode: 'ended',
        group: viewMode === 'epic' ? 'epic' : undefined,
      },
      'replace',
    );
    if (selectedProjectId) {
      await loadEndedWork(selectedProjectId, 1);
    }
  }

  async function loadEndedWork(projectId: string, page: number) {
    const requestGeneration = ++endedRequestGeneration;
    isLoadingEnded = true;
    endedError = null;
    try {
      const res = await apiClient.getEndedWork(projectId, page);
      if (projectId === selectedProjectId && requestGeneration === endedRequestGeneration) {
        endedPage = res;
        currentEndedPage = page;
      }
    } catch (err: unknown) {
      // A page that could not be read is a failure with its code, never "no ended work".
      if (projectId === selectedProjectId && requestGeneration === endedRequestGeneration) {
        endedPage = null;
        failedEndedPage = page;
        endedError = errorCodeOf(err);
      }
    } finally {
      if (requestGeneration === endedRequestGeneration) {
        isLoadingEnded = false;
      }
    }
  }

  /**
   * @param isoStr the instant the runtime sends
   * @returns its age in the unit that age has (`9 d ago`), or `since 14:02` for a moment of today
   */
  function formatRelative(isoStr?: string | null): string {
    return formatTime(isoStr, 'relative', $currentLocale);
  }

  /**
   * @param isoStr the instant the runtime sends
   * @returns the moment itself, for a list row's hover advisory
   */
  function formatMoment(isoStr?: string | null): string {
    return formatTime(isoStr, 'short', $currentLocale);
  }

  /**
   * @param isoStr the instant a phase started
   * @returns how long the phase has run, `2 h 10 min`
   */
  function phaseDuration(isoStr?: string | null): string {
    if (!isoStr) return '';
    const started = new Date(isoStr);
    if (Number.isNaN(started.getTime())) return '';
    return formatDuration(Math.max(0, Date.now() - started.getTime()), $currentLocale);
  }

  function getPlanPhase(p: ActivePlanSummary): string {
    return p.current_phase;
  }

  function getPlanState(p: ActivePlanSummary): string {
    // The wire value stays as the contract sends it: the display layer names it, and the badge
    // class matches both spellings (`badge--state-waiting_for_you`). The contract always sends it.
    return p.phase_state;
  }

  // The overview endpoints answer in the snake_case spelling of the API contract only
  // (`ActivePlanSummary`, `ActiveEpicSummary` of pm-api), so the accessors read those keys.

  function planIdOf(plan: ActivePlanSummary): string {
    return plan.plan_id;
  }

  function epicIdOf(epic: ActiveEpicSummary): string {
    return epic.epic_id;
  }

  function getNeedsOperatorCount(item: ActivePlanSummary | ActiveEpicSummary): number {
    return item.needs_operator_count ?? 0;
  }

  function getNeedsOperatorKind(item: ActivePlanSummary | ActiveEpicSummary): string {
    return item.needs_operator_kind ?? '';
  }

  function getPlanTasksTotal(p: ActivePlanSummary): number {
    return p.tasks_total ?? 0;
  }

  function getPlanTasksDone(p: ActivePlanSummary): number {
    return p.tasks_done ?? 0;
  }

  function getPlanEpicTitle(p: ActivePlanSummary): string {
    return p.epic_title || p.epic_id || '';
  }

  function getPlanOffTrack(p: ActivePlanSummary): string {
    return p.off_track_signal || '';
  }

  function getPlanPrNumber(p: ActivePlanSummary): number | null {
    return p.pull_request_number ?? null;
  }

  /**
   * @param p a plan row
   * @returns the chat revision it queued, or `null` when none waits
   */
  function getPlanQueuedRevision(p: ActivePlanSummary): QueuedRevisionRecord | null {
    return p.queued_revision ?? null;
  }

  /**
   * @param revision the revision a plan waits for
   * @param planId the plan it belongs to
   * @returns the words the plan head uses for it
   */
  function queuedRevisionWords(revision: QueuedRevisionRecord, planId: string): string {
    const key = revision.applies?.key ?? '';
    if (key === 'chat.applies.on_start') {
      return $t('control.chat.revision_queued', { applies: 'on_start', plan: planId });
    }
    if (key === 'chat.applies.after_task') {
      const task = revision.applies.args?.task_id;
      return $t('control.chat.revision_queued', {
        applies: 'after_task',
        task_id: typeof task === 'string' ? task : '',
      });
    }
    return $t('control.chat.revision_queued_unscheduled');
  }

  function getPlanPrUrl(p: ActivePlanSummary): string {
    return p.pull_request_url || '#';
  }

  function getPlanPhaseEnteredAt(p: ActivePlanSummary): string | null {
    return p.phase_entered_at || null;
  }

  /**
   * Maps a plan phase state to its `StatusLabel` tone (`components-tags.adoc#status-label`).
   *
   * @param state the runtime's plan state value
   * @returns the matching semantic tone
   */
  function planStateTone(state: string): 'neutral' | 'running' | 'attention' | 'danger' | 'success' {
    switch (state) {
      case 'running':
      case 'pausing':
        return 'running';
      case 'waiting':
      case 'waiting_for_you':
      case 'held':
      case 'stalled':
        return 'attention';
      case 'failed':
      case 'aborted':
        return 'danger';
      case 'done':
      case 'merged':
      case 'completed':
        return 'success';
      default:
        return 'neutral';
    }
  }

  function getEpicPlans(
    e: ActiveEpicSummary,
    plans: ActivePlanSummary[] = filteredPlans,
  ): ActivePlanSummary[] {
    return plans.filter(
      (p) =>
        p.epic_id === e.epic_id ||
        (!p.epic_id &&
          Boolean(e.title) &&
          p.epic_title === e.title &&
          // A plan that names only a title belongs to that epic only when the title identifies
          // one epic; two epics of the same title would otherwise both show and count the row.
          (detail?.epics ?? []).filter((other) => other.title === e.title).length === 1),
    );
  }

  function getEpicRunningCount(
    e: ActiveEpicSummary,
    plans: ActivePlanSummary[] = filteredPlans,
  ): number {
    return getEpicPlans(e, plans).length;
  }

  function getEpicStagedCount(e: ActiveEpicSummary): number {
    return e.staged_plans_count;
  }

  function formatProjectCounts(p: ProjectSummary): string {
    return projectCountsText(p, $t);
  }
</script>

<div class="overview overview-container" data-testid="overview-view">
  <!-- Left Column / Projects Sidebar -->
  <aside class="overview-sidebar" aria-label={$t('overview.running.title')}>
    <div class="sidebar-header">
      <h2 class="sidebar-title">{$t('overview.running.title')}</h2>
      <div class="sidebar-header__actions">
        {#if isLoadingProjects}
          <Skeleton shape="row" label={$t('overview.projects.loading')} />
        {/if}
      </div>
    </div>

    {#if errorCode !== null}
      <div class="sidebar-error" data-testid="overview-error">
        <ErrorState
          code={errorCode}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadProjects()}
          titleLevel={3}
          announce={hasShownProjects}
        />
      </div>
    {:else if projects.length === 0 && !isLoadingProjects}
      <div class="sidebar-empty">
        <p>{$t('overview.projects.empty')}</p>
      </div>
    {:else}
      <div class="project-list" role="tablist" aria-label={$t('project.explorer.title')}>
        {#each projects as proj}
          <button
            class="project-item"
            class:project-item--selected={proj.project_id === selectedProjectId}
            role="tab"
            aria-selected={proj.project_id === selectedProjectId}
            on:click={() => selectProject(proj.project_id)}
          >
            <div class="project-item__header">
              {#if proj.needs_operator_count > 0}
                <span class="badge badge--attention" title={$t('overview.needs.attention_hint')}>
                  ! {proj.needs_operator_count}
                </span>
              {:else if proj.setup_needs_operator}
                <span class="badge badge--attention" title={$t('overview.needs.setup_hint')}
                  >! 1</span
                >
              {/if}
              <span class="project-item__name">{proj.display_name}</span>
            </div>
            <div class="project-item__meta">
              <span class="project-item__counts">{formatProjectCounts(proj)}</span>
              {#if proj.last_activity_at}
                <span class="project-item__time" title={formatMoment(proj.last_activity_at)}
                  >{formatRelative(proj.last_activity_at)}</span
                >
              {/if}
            </div>
          </button>
        {/each}
      </div>
    {/if}
  </aside>

  <!-- Main Panel -->
  <main class="overview-main">
    {#if !selectedProject}
      <div class="main-empty">
        <p>{$t('overview.projects.empty')}</p>
      </div>
    {:else if showEnded}
      <!-- Ended Work View -->
      <section class="ended-view" aria-label={$t('overview.ended.title')}>
        <div class="ended-header">
          <div>
            <h1 class="project-title">
              {selectedProject.display_name} · {$t('overview.ended.title')}
            </h1>
            {#if endedPage}
              <span class="ended-page-info">
                {$t('overview.ended.page', { page: endedPage.page, pages: endedPage.total_pages })}
              </span>
            {/if}
          </div>
        </div>

        {#if isLoadingEnded}
          <div class="ended-loading">
            <Skeleton shape="card" rows={3} label={$t('overview.ended.loading')} />
          </div>
        {:else if endedError !== null}
          <div data-testid="overview-ended-error">
            <ErrorState
              code={endedError}
              actionLabel={$t('common.action.retry')}
              onAct={() => void loadEndedWork(selectedProjectId ?? '', failedEndedPage)}
              titleLevel={3}
            />
          </div>
        {:else if !endedPage || endedPage.items.length === 0}
          <p class="empty-text">
            {$t('overview.ended.empty', { project: selectedProject.display_name })}
          </p>
        {:else}
          <FilterInput
            value={endedQuery}
            label={$t('common.filter.label', { what: $t('overview.ended.title') })}
            placeholder={$t('common.filter.placeholder')}
            resultCount={filteredEndedItems.length}
            onchange={(value) => (endedQuery = value)}
          />
          {#if filteredEndedItems.length === 0}
            <p class="empty-text" data-testid="ended-filter-empty">{$t('common.filter.empty')}</p>
          {:else}
            <div class="ended-table-wrap">
              <table class="data-table" data-layout="fixed">
                <colgroup>
                  <col data-column="kind" />
                  <col data-column="title" />
                  <col data-column="outcome" />
                  <col data-column="pull_request" />
                  <col data-column="ended" />
                  <col data-column="actions" />
                </colgroup>
                <thead>
                  <tr>
                    <th scope="col">{$t('overview.ended.col.kind')}</th>
                    <th scope="col">{$t('overview.ended.col.title')}</th>
                    <th scope="col">{$t('overview.ended.col.outcome')}</th>
                    <th scope="col">{$t('overview.ended.col.pull_request')}</th>
                    <th scope="col">{$t('overview.ended.col.ended')}</th>
                    <th scope="col">{$t('overview.ended.col.actions')}</th>
                  </tr>
                </thead>
                <tbody>
                  {#each filteredEndedItems as item}
                    <tr class="ended-row" data-testid="ended-item">
                      <td>
                        <span class="badge--kind badge--{item.kind}">
                          <KindMark kind={item.kind === 'epic' ? 'epic' : 'plan'} />
                        </span>
                      </td>
                      <td>
                        <button
                          class="ended-open"
                          on:click={() => openEndedItem(item)}
                          data-testid="ended-open-{item.id ?? item.item_id}"
                        >
                          {item.title}
                        </button>
                      </td>
                      <td>
                        {#if item.outcome}
                          <span class="badge badge--outcome badge--{item.outcome}">
                            {$t('overview.ended.outcome', { outcome: item.outcome })}
                          </span>
                        {:else if item.terminal_reason}
                          <span class="badge badge--outcome badge--{item.terminal_reason}">
                            {$t('overview.ended.epic_end', { end: item.terminal_reason })}
                          </span>
                        {/if}
                        {#if item.reason}
                          <span class="ended-reason"
                            >{$t('overview.ended.reason', { reason: item.reason })}</span
                          >
                        {/if}
                      </td>
                      <td>
                        {#if item.pull_request_number}
                          <a
                            href={item.pull_request_url || '#'}
                            target="_blank"
                            rel="noreferrer"
                            class="pr-link"
                          >
                            #{item.pull_request_number}
                          </a>
                        {:else}
                          —
                        {/if}
                      </td>
                      <td class="text-muted" title={formatMoment(item.ended_at)}
                        >{formatRelative(item.ended_at)}</td
                      >
                      <td>
                        {#if item.kind === 'plan'}
                          <button
                            class="ended-report"
                            on:click={() => openEndedReport(item)}
                            data-testid="ended-report-{item.id ?? item.item_id}"
                            data-advisory={$t('report.completion.open.title')}
                          >
                            {$t('report.completion.open')}
                          </button>
                        {/if}
                      </td>
                    </tr>
                  {/each}
                </tbody>
              </table>
            </div>

            <div class="ended-pagination">
              <Button
                variant="secondary"
                disabled={!endedPage.has_newer || currentEndedPage <= 1}
                on:click={() => loadEndedWork(selectedProjectId!, currentEndedPage - 1)}
                data-advisory={$t('overview.ended.newer.title')}
              >
                {$t('overview.ended.newer')}
              </Button>
              <Button
                variant="secondary"
                disabled={!endedPage.has_older}
                on:click={() => loadEndedWork(selectedProjectId!, currentEndedPage + 1)}
                data-advisory={$t('overview.ended.older.title')}
              >
                {$t('overview.ended.older')}
              </Button>
            </div>
          {/if}
        {/if}
      </section>
    {:else}
      <!-- Running Work View -->
      <section class="project-detail" aria-label={selectedProject.display_name}>
        <!-- Project Title Bar & Controls -->
        <div class="project-header">
          <div class="project-header__info">
            <h1 class="project-title">{selectedProject.display_name}</h1>
            <span class="project-header__counts">{formatProjectCounts(selectedProject)}</span>
          </div>

          <div class="project-header__actions">
            <SegmentedControl
              label={$t('overview.view.label')}
              value={viewMode}
              options={viewOptions}
              onChange={(id) => setViewMode(id as 'plan' | 'epic')}
            />

            <Button
              variant="secondary"
              on:click={openEndedWork}
              data-advisory={$t('overview.ended.open.title')}
            >
              {$t('overview.ended.open')}
            </Button>

            {#each detail?.open_entries ?? [] as entry (entry.entry_id)}
              <Button
                variant="secondary"
                on:click={() => openStartEntry(entry.entry_id, selectedProjectId!)}
              >
                {$t('start.entry.continue', { count: entry.source_count })}
              </Button>
            {/each}

            <Button variant="primary" on:click={() => openStartWork(selectedProjectId!, 'plan')}>
              {$t('start.ready.start_plan')}
            </Button>
            <Button variant="secondary" on:click={() => openStartWork(selectedProjectId!, 'epic')}>
              {$t('start.ready.start_epic')}
            </Button>
            <Button variant="secondary" on:click={() => openGitSource(selectedProjectId!)}>
              {$t('git_sources.mode.adopt_pr')}
            </Button>
          </div>
        </div>

        {#if controlSubject}
          <section class="overview-control" data-testid="overview-control">
            <div class="overview-control__head">
              <button type="button" class="overview-control__close" on:click={closeControls}>
                {$t('common.action.close')}
              </button>
            </div>
            <WorkControlPanel
              subjectId={controlSubject.id}
              subjectKind={controlSubject.kind}
              projectId={selectedProjectId ?? ''}
              onReview={() => {
                if (controlSubject?.kind === 'epic') {
                  openEpicView(controlSubject.id);
                }
              }}
              onDecompose={() => {
                if (controlSubject?.kind === 'epic') {
                  openEpicView(controlSubject.id);
                }
              }}
              onChanged={refreshAll}
            />
          </section>
        {/if}

        {#if isLoadingDetail}
          <div class="detail-loading">
            <Skeleton shape="card" rows={3} label={$t('overview.details.loading')} />
          </div>
        {:else if detailError !== null}
          <div data-testid="overview-detail-error">
            <ErrorState
              code={detailError}
              actionLabel={$t('common.action.retry')}
              onAct={() => void loadProjectDetail(selectedProjectId ?? '')}
              titleLevel={3}
            />
          </div>
        {:else if !detail}
          <p class="empty-text">{$t('overview.projects.none_active')}</p>
        {:else}
          <!-- Cards Container -->
          {#snippet planRow(plan: ActivePlanSummary, inEpic: boolean)}
            <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
            <div
              class="work-card work-card--plan plan-card"
              class:nested-plan-row={inEpic}
              data-testid="plan-card"
              on:click={(event) => {
                // Every row is a plan row, nested or not: it opens its plan and never its epic.
                event.stopPropagation();
                openPlanView(planIdOf(plan));
              }}
            >
              <div class="plan-row">
                <div class="plan-row__col plan-row__col--main" data-testid="col-main">
                  <div class="plan-row__heading">
                    <KindMark kind="plan" />
                    <h3 class="work-card__title">
                      <button
                        type="button"
                        class="work-card__open"
                        on:click={(event) => {
                          event.stopPropagation();
                          openPlanView(planIdOf(plan));
                        }}
                      >
                        {plan.title}
                      </button>
                    </h3>
                  </div>
                  {#if (!inEpic && getPlanEpicTitle(plan)) || getPlanPrNumber(plan) || getPlanQueuedRevision(plan)}
                    <div class="plan-row__sub">
                      {#if !inEpic && getPlanEpicTitle(plan)}
                        <span class="plan-row__meta">
                          {$t('overview.plan.belongs_to', {
                            epic: getPlanEpicTitle(plan),
                          })}
                        </span>
                      {/if}
                      {#if getPlanPrNumber(plan)}
                        <a
                          href={getPlanPrUrl(plan)}
                          target="_blank"
                          rel="noreferrer"
                          class="pr-link"
                          on:click|stopPropagation
                        >
                          #{getPlanPrNumber(plan)}
                        </a>
                      {/if}
                      {#if getPlanQueuedRevision(plan)}
                        <span class="plan-row__revision" data-testid="plan-row-revision">
                          {queuedRevisionWords(getPlanQueuedRevision(plan)!, planIdOf(plan))}
                        </span>
                      {/if}
                    </div>
                  {/if}
                </div>

                <div class="plan-row__col plan-row__col--needs" data-testid="col-needs">
                  {#if getNeedsOperatorCount(plan) > 0}
                    <span
                      class="badge--attention needs-slot"
                      data-testid="needs-badge-{plan.plan_id}"
                    >
                      <ReasonBadge
                        reason={getNeedsOperatorKind(plan) || 'other'}
                        count={getNeedsOperatorCount(plan)}
                      />
                    </span>
                  {/if}
                  {#if getPlanOffTrack(plan)}
                    <span
                      class="badge badge--warning badge--off-track"
                      data-testid="off-track-badge"
                    >
                      {$t('overview.plan.off_track', {
                        signal: displayState('signal', getPlanOffTrack(plan), $t),
                      })}
                    </span>
                  {/if}
                </div>

                <div class="plan-row__col plan-row__col--phase" data-testid="col-phase">
                  <span class="badge--phase phase-slot">
                    <PhaseLabel phase={getPlanPhase(plan)} />
                  </span>
                </div>

                <div class="plan-row__col plan-row__col--state" data-testid="col-state">
                  <span class="badge--state badge--state-{getPlanState(plan)} state-slot">
                    <StatusLabel
                      label={displayState('plan', getPlanState(plan), $t)}
                      tone={planStateTone(getPlanState(plan))}
                      fixed={true}
                    />
                  </span>
                </div>

                <div class="plan-row__col plan-row__col--progress" data-testid="col-progress">
                  {#if getPlanTasksTotal(plan) > 0}
                    <span class="plan-row__meta">
                      {$t('overview.progress.tasks', {
                        done: getPlanTasksDone(plan),
                        total: getPlanTasksTotal(plan),
                      })}
                    </span>
                  {/if}
                </div>

                <div class="plan-row__col plan-row__col--since" data-testid="col-since">
                  {#if getPlanPhaseEnteredAt(plan)}
                    <span class="plan-row__meta">
                      {$t('overview.time.in_phase', {
                        phase: getPlanPhase(plan),
                        duration: phaseDuration(getPlanPhaseEnteredAt(plan)),
                      })}
                    </span>
                  {/if}
                </div>

                <div class="plan-row__col plan-row__col--actions card-action" data-testid="col-actions">
                  <IconButton
                    icon="act.more"
                    size="sm"
                    label={$t('control.actions.open')}
                    advisory={$t('control.actions.open.title')}
                    data-testid="overview-actions-{plan.plan_id}"
                    on:click={(event) => {
                      event.stopPropagation();
                      openControls('plan', plan.plan_id);
                    }}
                  />
                </div>
              </div>
            </div>
          {/snippet}

          <div class="cards-container">
            {#if (viewMode === 'plan' ? detail.plans.length : detail.epics.length + detail.plans.length) > 0}
              <FilterInput
                value={runningQuery}
                label={$t('common.filter.label', { what: $t('overview.running.title') })}
                placeholder={$t('common.filter.placeholder')}
                resultCount={viewMode === 'plan' ? filteredPlans.length : filteredEpics.length}
                onchange={(value) => (runningQuery = value)}
              />
            {/if}
            {#if viewMode === 'plan'}
              <!-- Plans List -->
              {#if filteredPlans.length === 0}
                <p class="empty-text" data-testid="running-filter-empty">
                  {$t('common.filter.empty')}
                </p>
              {:else}
                <div class="plan-cards">
                  {#each filteredPlans as plan}
                    {@render planRow(plan, false)}
                  {/each}
                </div>
              {/if}
            {:else}
              <!-- By Epic List -->
              {#if filteredEpics.length === 0 && filteredPlans.length === 0}
                <p class="empty-text" data-testid="running-filter-empty">
                  {$t('common.filter.empty')}
                </p>
              {:else}
                <div class="epic-cards">
                  {#each filteredEpics as epic}
                    <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
                    <div
                      class="work-card work-card--epic epic-card"
                      data-testid="epic-card"
                      on:click={() => openEpicView(epicIdOf(epic))}
                    >
                      <div class="work-card__header">
                        <div class="work-card__title-group">
                          <KindMark kind="epic" />
                          <h3 class="work-card__title">
                            <button
                              type="button"
                              class="work-card__open"
                              on:click|stopPropagation={() => openEpicView(epicIdOf(epic))}
                            >
                              {epic.title}
                            </button>
                          </h3>
                        </div>

                        <div class="work-card__badges">
                          {#if getNeedsOperatorCount(epic) > 0}
                            <span
                              class="badge--attention needs-slot"
                              data-testid="needs-badge-epic-{epicIdOf(epic)}"
                            >
                              <ReasonBadge
                                reason={getNeedsOperatorKind(epic) || 'other'}
                                count={getNeedsOperatorCount(epic)}
                              />
                            </span>
                          {/if}
                          <span class="badge badge--counts">
                            {$t('overview.epic.plans', {
                              running: getEpicRunningCount(epic, filteredPlans),
                              staged: getEpicStagedCount(epic),
                            })}
                          </span>
                          <div class="plan-row__col plan-row__col--actions card-action">
                            <IconButton
                              icon="act.more"
                              size="sm"
                              label={$t('control.actions.open')}
                              advisory={$t('control.actions.open.title')}
                              data-testid="overview-actions-epic-{epicIdOf(epic)}"
                              on:click={(event) => {
                                event.stopPropagation();
                                openControls('epic', epicIdOf(epic));
                              }}
                            />
                          </div>
                        </div>
                      </div>

                      <!-- Nested Plans -->
                      {#if getEpicPlans(epic, filteredPlans).length > 0}
                        <div class="nested-plans">
                          {#each getEpicPlans(epic, filteredPlans) as childPlan}
                            {@render planRow(childPlan, true)}
                          {/each}
                        </div>
                      {/if}
                    </div>
                  {/each}

                  <!-- Without Epic Section -->
                  {#if filteredPlans.some((p) => !filteredEpics.some((e) => getEpicPlans(e, [p]).length > 0))}
                    <div class="without-epic-section">
                      <h4 class="section-subtitle">{$t('overview.group.without_epic')}</h4>
                      <div class="plan-cards">
                        {#each filteredPlans.filter((p) => !filteredEpics.some((e) => getEpicPlans(e, [p]).length > 0)) as plan}
                          {@render planRow(plan, false)}
                        {/each}
                      </div>
                    </div>
                  {/if}
                </div>
              {/if}
            {/if}

            <!-- Alongside Section -->
            {#if detail.alongside_landings && detail.alongside_landings.length > 0}
              <div class="alongside-section" data-testid="alongside-section">
                <h4 class="section-subtitle">{$t('overview.group.alongside')}</h4>
                {#each detail.alongside_landings as landing}
                  <div class="alongside-row">
                    <KindMark kind="side_job" />
                    {#if landing.state === 'failed'}
                      <span class="badge--attention needs-slot">
                        <ReasonBadge reason="landing_failed" />
                      </span>
                    {/if}
                    <span class="alongside-desc">
                      {#if landing.unit}
                        {$t('overview.landing.unit', {
                          unit: displayUnit(landing.unit, $t),
                          state: displayState('landing', landing.state, $t),
                        })}
                        {#if !hasUnitName(landing.unit)}
                          <span class="chip chip--unit">{landing.unit}</span>
                        {/if}
                      {:else if landing.count}
                        {$t('overview.landing.removal', {
                          count: landing.count,
                          state: displayState('landing', landing.state, $t),
                        })}
                      {:else}
                        {displayState('landing', landing.state, $t)}
                      {/if}
                    </span>
                    <span class="badge badge--state badge--state-{landing.state}"
                      >{displayState('landing', landing.state, $t)}</span
                    >
                  </div>
                {/each}
              </div>
            {/if}
          </div>
        {/if}
      </section>
    {/if}
  </main>
</div>

<style>
  .overview-container {
    display: flex;
    flex-direction: row;
    height: 100%;
    min-height: calc(100vh - 4rem);
    background-color: var(--color-bg-app);
  }

  /* Sidebar */
  .overview-sidebar {
    width: 280px;
    flex-shrink: 0;
    border-right: 1px solid var(--color-border);
    background-color: var(--color-bg-surface);
    display: flex;
    flex-direction: column;
  }

  .sidebar-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--space-4);
    border-bottom: 1px solid var(--color-border-subtle);
  }

  .sidebar-title {
    font-size: var(--text-base);
    font-weight: 600;
    margin: 0;
    color: var(--color-text-primary);
  }

  .sidebar-header__actions {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .sidebar-empty {
    padding: var(--space-4);
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .project-list {
    display: flex;
    flex-direction: column;
    overflow-y: auto;
  }

  .project-item {
    display: flex;
    flex-direction: column;
    padding: var(--space-3) var(--space-4);
    text-align: left;
    background: none;
    border: none;
    border-left: 3px solid transparent;
    border-bottom: 1px solid var(--color-border-subtle);
    cursor: pointer;
    transition: background-color 0.15s ease;
  }

  .project-item:hover {
    background-color: var(--color-bg-subtle);
  }

  .project-item--selected {
    background-color: var(--color-primary-subtle);
    border-left-color: var(--color-primary);
  }

  .project-item__header {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin-bottom: var(--space-1);
  }

  .project-item__name {
    font-weight: 600;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .project-item__meta {
    display: flex;
    justify-content: space-between;
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  /* Main Panel */
  .overview-main {
    flex: 1;
    min-width: 0;
    overflow-y: auto;
    padding: var(--space-6);
  }

  .main-empty {
    padding: var(--space-8);
    text-align: center;
    color: var(--color-text-muted);
  }

  .project-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: var(--space-4);
    margin-bottom: var(--space-6);
    padding-bottom: var(--space-4);
    border-bottom: 1px solid var(--color-border);
  }

  .project-title {
    font-size: var(--text-xl);
    font-weight: 700;
    margin: 0 0 var(--space-1) 0;
    color: var(--color-text-primary);
  }

  .project-header__counts {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .project-header__actions {
    display: flex;
    align-items: center;
    gap: var(--space-3);
  }

  /* Cards */
  .cards-container {
    container-type: inline-size;
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .plan-cards,
  .epic-cards {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .work-card {
    background: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-4);
    box-shadow: var(--shadow-sm);
  }

  .plan-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2) var(--space-3);
  }

  .plan-row__col {
    min-width: 0;
  }

  .plan-row__col--main {
    flex: 1 1 100%;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .plan-row__heading {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    min-width: 0;
  }

  .plan-row__sub {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .plan-row__revision {
    font-family: var(--font-mono);
    color: var(--color-text-muted);
  }

  .plan-row__meta {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .plan-row__col--needs {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1);
  }

  .plan-row__col--actions {
    margin-left: auto;
    display: inline-flex;
    align-items: center;
    justify-content: flex-end;
  }

  @container (min-width: 760px) {
    .plan-row {
      display: grid;
      grid-template-columns: minmax(0, 1fr) 128px 112px 136px 88px 120px 28px;
      align-items: center;
      gap: var(--space-2);
    }

    .plan-row__col--main {
      flex: none;
    }

    .plan-row__col--actions {
      margin-left: 0;
    }
  }

  .work-card__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: var(--space-2);
    margin-bottom: var(--space-2);
  }

  .work-card__title-group {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .work-card__title {
    margin: 0;
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-text-primary);
  }

  /* The title is the keyboard route into the card, so the whole heading is one control. */
  .work-card__open {
    padding: 0;
    border: none;
    background: none;
    color: inherit;
    font: inherit;
    text-align: start;
    cursor: pointer;
  }

  .work-card__badges {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  /* Nested Plans */
  .nested-plans {
    margin-top: var(--space-3);
    padding-top: var(--space-3);
    padding-left: 0;
    border-top: 1px solid var(--color-border-subtle);
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .nested-plan-row {
    box-shadow: none;
    padding: var(--space-2) var(--space-3);
  }

  /* Alongside Section */
  .section-subtitle {
    font-size: var(--text-sm);
    letter-spacing: 0.05em;
    color: var(--color-text-muted);
    margin: var(--space-4) 0 var(--space-2) 0;
  }

  .alongside-row {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-2) var(--space-3);
    background: var(--color-bg-surface);
    border: 1px solid var(--color-border-subtle);
    border-radius: var(--radius-md);
    font-size: var(--text-sm);
  }

  .alongside-desc {
    flex: 1;
  }

  /* The id of a unit the catalogue does not name: a chip beside the unknown word, so two
     landings of unnamed units stay distinguishable (CC-P-01). */
  .chip--unit {
    display: inline-block;
    margin-inline-start: 0.35rem;
    padding: 0 0.35rem;
    border: 1px solid var(--color-border-subtle);
    border-radius: var(--radius-sm);
    font-family: var(--font-mono);
    font-size: var(--text-xs);
  }

  /* Ended Work */
  .ended-view {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .ended-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-4);
  }

  .ended-page-info {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .ended-table-wrap {
    background: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    overflow-x: auto;
  }

  .ended-table-wrap .data-table {
    width: 100%;
    border-collapse: collapse;
    table-layout: fixed;
    min-width: 680px;
  }

  .ended-table-wrap .data-table th,
  .ended-table-wrap .data-table td {
    padding: var(--space-2) var(--space-3);
    text-align: left;
    vertical-align: middle;
  }

  .ended-table-wrap .data-table th {
    border-bottom: 1px solid var(--color-border);
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-muted);
  }

  .ended-table-wrap .data-table tbody tr + tr td {
    border-top: 1px solid var(--color-border-subtle);
  }

  .ended-table-wrap .data-table th:nth-child(1),
  .ended-table-wrap .data-table td:nth-child(1) {
    width: 4.5rem;
  }

  .ended-table-wrap .data-table th:nth-child(3),
  .ended-table-wrap .data-table td:nth-child(3) {
    width: 12rem;
  }

  .ended-table-wrap .data-table th:nth-child(4),
  .ended-table-wrap .data-table td:nth-child(4) {
    width: 5.5rem;
  }

  .ended-table-wrap .data-table th:nth-child(5),
  .ended-table-wrap .data-table td:nth-child(5) {
    width: 7rem;
  }

  .ended-table-wrap .data-table th:nth-child(6),
  .ended-table-wrap .data-table td:nth-child(6) {
    width: 7.5rem;
  }

  .ended-reason {
    display: block;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .ended-open {
    padding: 0;
    border: none;
    background: none;
    color: var(--color-text-primary);
    font-weight: 600;
    font-size: inherit;
    font-family: inherit;
    text-align: left;
    cursor: pointer;
    text-decoration: underline;
    text-decoration-color: var(--color-border);
  }

  .ended-open:hover {
    color: var(--color-primary);
  }

  .ended-report {
    padding: 0;
    border: none;
    background: none;
    color: var(--color-primary);
    font-size: var(--text-xs);
    font-family: inherit;
    cursor: pointer;
    text-decoration: underline;
  }

  .ended-pagination {
    display: flex;
    justify-content: flex-end;
    gap: var(--space-2);
  }

  /* Badges */
  .badge {
    display: inline-flex;
    align-items: center;
    gap: 0.35em;
    padding: 0.125rem 0.5rem;
    font-size: var(--text-xs);
    font-weight: 500;
    border-radius: var(--radius-full);
  }

  .badge--attention {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger-text);
    font-weight: 600;
  }

  .needs-slot {
    background-color: transparent;
  }

  .badge--kind {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
  }

  .badge--phase {
    background-color: var(--color-bg-inset);
    color: var(--color-text-primary);
    font-family: var(--font-mono);
  }

  .badge--phase.phase-slot {
    background-color: transparent;
    font-family: inherit;
  }

  .badge--state {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
  }

  .badge--state-running {
    background-color: var(--color-success-subtle);
    color: var(--color-success-text);
  }

  .badge--state-waiting,
  .badge--state-waiting_for_you {
    background-color: var(--color-warning-subtle);
    color: var(--color-warning-text);
  }

  .badge--state-paused,
  .badge--state-pausing {
    background-color: var(--color-bg-inset);
    color: var(--color-text-secondary);
  }

  .badge--state.state-slot {
    background-color: transparent;
  }

  .badge--warning {
    background-color: var(--color-warning-subtle);
    color: var(--color-warning-text);
    font-weight: 600;
  }

  .badge--outcome {
    font-weight: 600;
  }

  .badge--merged,
  .badge--completed {
    background-color: var(--color-success-subtle);
    color: var(--color-success-text);
  }

  .badge--cancelled,
  .badge--aborted {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger-text);
  }

  .pr-link {
    color: var(--color-primary);
    text-decoration: none;
    font-family: var(--font-mono);
  }

  .pr-link:hover {
    text-decoration: underline;
  }

  /* Responsive Design down to 320px */
  @media (max-width: 768px) {
    .overview-container {
      flex-direction: column;
    }

    .overview-sidebar {
      width: 100%;
      border-right: none;
      border-bottom: 1px solid var(--color-border);
      max-height: 200px;
    }

    .overview-main {
      padding: var(--space-3);
    }

    .project-header {
      flex-direction: column;
      align-items: flex-start;
    }

    .project-header__actions {
      width: 100%;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--space-2);
    }

    .work-card__header {
      flex-direction: column;
      align-items: flex-start;
    }
  }
</style>
