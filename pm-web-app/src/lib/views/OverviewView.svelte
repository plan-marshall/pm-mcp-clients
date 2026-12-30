<script lang="ts">
  import { onMount, onDestroy, tick } from 'svelte';
  import { registerShortcuts } from '../components/shortcuts';
  import { get } from 'svelte/store';
  import { t, currentLocale } from '../i18n';
  import Button from '../components/Button.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { errorCodeOf } from '../api/errors';
  import FilterInput from '../components/FilterInput.svelte';
  import DecomposeAgainDialog from '../components/DecomposeAgainDialog.svelte';
  import WorkControlPanel from '../components/WorkControlPanel.svelte';
  import KindMark from '../components/KindMark.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';
  import { changesIdentityMark } from '../stores/refreshEvents';
  import { sameMark } from '../display/identityMark';
  import ReasonBadge from '../components/ReasonBadge.svelte';
  import PhaseLabel from '../components/PhaseLabel.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import PrChip from '../components/PrChip.svelte';
  import RowLink from '../components/RowLink.svelte';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import { MEASURE_FALLBACK, windowFor } from '../templates/columnWindow';
  import RowMenu from '../components/RowMenu.svelte';
  import SegmentedControl from '../components/SegmentedControl.svelte';
  import { actsFor, handledActIds, type ActSpec } from '../actions/byState';
  import { buildHaystack, matchesHaystack, tokenize } from '../utils/filterText';
  import { displayError, displayState, displayUnit, hasUnitName, stateTone } from '../display';
  import {
    epicPlans as resolveEpicPlans,
    planBelongsToEpic,
    projectCountsText,
    runningPlanCount,
  } from '../display/projectCounts';
  import { formatDuration, formatTime } from '../display/format';
  import {
    apiClient,
    type ActionAvailability,
    type ProjectSummary,
    type IdentityMarkRecord,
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
    openProjectOnboarding,
    type RuntimeState,
  } from '../stores/runtime';
  import { readRememberedPlace, writeRememberedPlace } from '../navigation/rememberedPlace';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { carriesAppMark, openedFromOutside, writeAddress, readEndedPage, writeEndedPage } from '../navigation/history';
  import { openStartWork, openStartEntry } from '../stores/start';
  import { openGitSource } from '../stores/gitSource';

  let projects: ProjectSummary[] = [];
  let selectedProjectId: string | null = null;
  /** The selected project when the served list no longer holds it, kept as one pinned row. */
  let pinnedProject: ProjectSummary | null = null;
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
  /**
   * The code of a read behind the rows that already show: the rows stay, and one notice beside them
   * says the read failed, so a refused refresh never blanks what the person is looking at. The list
   * read and a detail refresh are told apart, so a detail that answers again never clears the list's
   * failure, and a refresh's own progress is visible on the notice's retry.
   */
  let listError: string | null = null;
  let detailRefreshError: string | null = null;
  /** Whether a refresh the notice started is still running. */
  let refreshing = false;
  /** How many refreshes are in flight, so the spinner ends only when the last one does. */
  let refreshesInFlight = 0;
  /**
   * Counts the reads of the list of projects, the first one and every refresh: the read asked for
   * last is the one that is kept, so an older answer that arrives after it changes nothing.
   */
  let listReads = 0;
  /** Whether a refresh was asked for while the first read ran, which reads again once it ended. */
  let refreshOwed = false;
  let refreshError: string | null = null;
  $: refreshError = listError ?? detailRefreshError;
  /** The code of a failed read of the ended-work page, or `null`. */
  let endedError: string | null = null;
  // The page that failed to load: Try again asks for it, not for the page that was open before.
  let failedEndedPage = 1;

  let unsubscribeEvents: (() => void) | null = null;
  /** The plan or epic whose act the row menu opened; its dialogues are the shared panel's. */
  let controlSubject: { kind: 'plan' | 'epic'; id: string } | null = null;
  /** The mounted headless panel, whose exported `runAct` is the one act runner. */
  let controlPanel: { runAct: (id: string) => Promise<void> } | null = null;
  /**
   * The epic whose _Decompose again_ asks for its instruction, with the project it was chosen in;
   * `null` while nothing is asked. The two are kept together from the choice on: the question of
   * one project's epic is never sent with the project selected later.
   */
  let decomposeTarget: { epicId: string; projectId: string } | null = null;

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
    const childPlans = resolveEpicPlans(epic, detail?.plans ?? [], detail?.epics ?? []);
    return [
      epic.epic_id,
      epic.title,
      selectedProject?.display_name,
      selectedProject?.project_id,
      epic.needs_operator_kind,
      // A child plan's phase, state and off-track belong to its epic's haystack too, so a query that
      // matches the plan keeps its epic and never files the plan under "without epic" (L3-4).
      ...childPlans.flatMap((plan) => [
        plan.title,
        plan.plan_id,
        getPlanPhase(plan),
        getPlanState(plan),
        plan.off_track_signal,
      ]),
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

  $: selectedProject =
    projects.find((p) => p.project_id === selectedProjectId) ??
    (pinnedProject && pinnedProject.project_id === selectedProjectId ? pinnedProject : null);
  /** The width of the column window's container, as the engine measured it. */
  let windowContainer = MEASURE_FALLBACK;
  /**
   * Keeps the width the engine measured.
   *
   * @param container the container's width in px
   */
  function takeMeasure(container: number): void {
    if (container !== windowContainer) {
      windowContainer = container;
    }
  }
  /** Whether the window has room for the list and the project side by side. */
  let sideBySide = true;
  $: sideBySide =
    windowFor({ container: windowContainer, depth: 2, peek: null, sideOpen: false }).columns > 1;
  /**
   * Whether the project is a level of the window (`navigation.adoc#window`). A project the address
   * names always is. One the app filled on its own — the first of the list, the remembered one — is
   * shown only beside the list: in one column it would hide the list the person came for, and Up
   * from it would lead straight back to it.
   */
  let objectShown = false;
  $: objectShown =
    Boolean(selectedProject) &&
    errorCode === null &&
    (sideBySide || $runtimeStore.lensProject === selectedProject?.project_id);
  /**
   * The levels of the lens: its list, and the project that is open in it.
   *
   * @param title the list's title
   * @param project the open project, or `null` while the window shows the list alone
   * @returns the chain the column window draws
   */
  function levelsOf(title: string, project: { project_id: string; display_name: string } | null): Level[] {
    const list: Level = { key: 'running', kind: 'project', title, href: '/overview', state: '' };
    if (project === null) {
      return [list];
    }
    return [
      list,
      {
        key: `project:${project.project_id}`,
        kind: 'project',
        title: project.display_name,
        href: `/overview?project=${project.project_id}`,
        state: '',
      },
    ];
  }
  let lensLevels: Level[] = [];
  $: lensLevels = levelsOf(
    $t('overview.running.title'),
    objectShown && selectedProject ? selectedProject : null,
  );
  /** Whether the selected project's setup waits for the operator, which holds its starts back. */
  $: setupWaits = selectedProject?.setup_needs_operator === true;
  $: setupFirstReason = setupWaits ? $t('overview.project.setup_first') : undefined;

  /** The mark of the selected project: its row's, or the one its detail carries. */
  $: selectedProjectMark =
    selectedProject?.mark ?? (detail?.project_id === selectedProjectId ? detail?.mark : null) ?? null;

  // The trail and the tab's icon draw the mark of the project the lens is narrowed to; the store
  // keeps it with the project it was read for, and is written only when it changed.
  $: publishProjectMark(selectedProjectId, selectedProjectMark);

  /**
   * @param projectId the selected project
   * @param mark its identity mark, or `null` when its record carries none
   */
  function publishProjectMark(projectId: string | null, mark: IdentityMarkRecord | null): void {
    const held = get(runtimeStore).currentProjectMark ?? null;
    if (projectId === null) return;
    if (held?.projectId === projectId && sameMark(held.mark, mark)) return;
    runtimeStore.update((s) => ({ ...s, currentProjectMark: { projectId, mark } }));
  }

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
        pinnedProject = null;
        runningQuery = '';
        controlSubject = null;
        decomposeTarget = null;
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
        currentEndedPage = readEndedPage() ?? 1;
        if (selectedProjectId) {
          void loadEndedWork(selectedProjectId, currentEndedPage);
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
    // The page of Ended work lives in the history entry, not the address: Back from an ended plan
    // returns to the entry and to the page it showed (`navigation.adoc#url`).
    if (showEnded) {
      currentEndedPage = readEndedPage() ?? 1;
    }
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
        event === 'task.off_track' ||
        // The rows carry the marks of the projects and the epics, and only the read carries one.
        changesIdentityMark(event)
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
    const read = ++listReads;
    isLoadingProjects = true;
    errorCode = null;
    try {
      const res = await apiClient.getProjects();
      if (read !== listReads) return;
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
      if (read === listReads) errorCode = errorCodeOf(err);
    } finally {
      if (read === listReads) isLoadingProjects = false;
      if (refreshOwed && !isLoadingProjects) {
        refreshOwed = false;
        // A first read that failed chose no project and left its error on screen: what is owed
        // then is the first read again, which a refresh is not.
        void (errorCode === null ? refreshAll() : loadProjects());
      }
    }
  }

  /**
   * Reads the detail of one project.
   *
   * A background refresh never shows the skeleton: the rows of the old answer stay until the new
   * one replaces them, so a live event never moves a row under the pointer. Only the first read of
   * a project and a project switch take the skeleton.
   *
   * @param projectId the project to read
   * @param background whether the read is a refresh behind the rows already shown
   */
  /**
   * @returns whether this read answered and is the newest for the selected project: only then is
   *   `detail` what the runtime holds now
   */
  async function loadProjectDetail(projectId: string, background = false): Promise<boolean> {
    let answered = false;
    const requestGeneration = ++detailRequestGeneration;
    if (!background) {
      isLoadingDetail = true;
      detailError = null;
    }
    try {
      const res = await apiClient.getProjectDetail(projectId);
      if (projectId === selectedProjectId && requestGeneration === detailRequestGeneration) {
        detail = res;
        detailError = null;
        detailRefreshError = null;
        answered = true;
      }
    } catch (err: unknown) {
      if (projectId === selectedProjectId && requestGeneration === detailRequestGeneration) {
        // A background read keeps the rows it shows — but only rows of the project it read: a stale
        // background read of another project changes nothing at all.
        if (background) {
          if (detail?.project_id === projectId) {
            detailRefreshError = errorCodeOf(err);
          }
        } else {
          detail = null;
          detailError = errorCodeOf(err);
        }
      }
    } finally {
      if (requestGeneration === detailRequestGeneration) {
        isLoadingDetail = false;
      }
    }
    return answered;
  }

  async function refreshAll() {
    if (isLoadingProjects) {
      // The first read chooses the project the view opens on, which a refresh does not: the
      // refresh waits for it, and then reads what changed while it ran.
      refreshOwed = true;
      return;
    }
    const read = ++listReads;
    refreshesInFlight += 1;
    refreshing = true;
    try {
      const previousProjects = projects;
      const previousSelected = selectedProject;
      const res = await apiClient.getProjects();
      // A refresh that a newer read overtook changes nothing: not the list, not the pinned row,
      // and it starts no read of a detail.
      if (read !== listReads) return;
      projects = res.projects || [];
      hasShownProjects = true;
      listError = null;
      if (selectedProjectId) {
        if (projects.some((p) => p.project_id === selectedProjectId)) {
          pinnedProject = null;
          await loadProjectDetail(selectedProjectId, true);
          if (showEnded) {
            await loadEndedWork(selectedProjectId, currentEndedPage, true);
          }
        } else {
          // The selection stays. Its row is pinned at the top of the list, labelled ended, and its
          // detail is re-read so a pinned project never goes stale behind a refreshed list.
          const stillKnown =
            previousSelected?.project_id === selectedProjectId
              ? previousSelected
              : previousProjects.find((p) => p.project_id === selectedProjectId);
          pinnedProject = stillKnown ?? pinnedProject;
          const detailRead = await loadProjectDetail(selectedProjectId, true);
          // The pinned row is the list's last word about the project, its mark is not: the detail
          // just read carries the mark of now. A read that failed, or one a newer read overtook,
          // leaves the mark held: the detail on screen is then an older one.
          if (
            detailRead &&
            pinnedProject &&
            detail?.project_id === pinnedProject.project_id &&
            detail.mark &&
            !sameMark(detail.mark, pinnedProject.mark)
          ) {
            pinnedProject = { ...pinnedProject, mark: detail.mark };
          }
        }
      }
    } catch (err: unknown) {
      // The rows the view already shows stay: the notice beside them says the read failed. The
      // failure of a refresh that a newer one overtook is said only while that newer one still
      // runs, which then clears or replaces it: after it, the older failure says nothing true.
      if (read === listReads || refreshesInFlight > 1) listError = errorCodeOf(err);
    } finally {
      refreshesInFlight -= 1;
      refreshing = refreshesInFlight > 0;
    }
  }

  /**
   * Runs the act a row menu entry names, through the one shared act runner.
   *
   * The row menu is the act's trigger; the dialogues it opens (a reason, a confirmation, the
   * settings) are the ones the panel already runs, so no second runner of an act exists here.
   *
   * @param kind the subject's kind
   * @param id the plan or epic
   * @param act the act id the chosen entry names
   */
  async function runRowAct(kind: 'plan' | 'epic', id: string, act: string): Promise<void> {
    controlSubject = { kind, id };
    await tick();
    await controlPanel?.runAct(act);
  }

  /**
   * @param plan a running plan
   * @returns the state key the acts-by-state table knows
   */
  function planActState(plan: ActivePlanSummary): string {
    const state = getPlanState(plan) === 'waiting' ? 'waiting_for_you' : getPlanState(plan);
    return actsFor('plan', state).length > 0 ? state : 'running';
  }

  /**
   * The availability the server states for one row, read when its menu opens: the acts it offers,
   * and an epic's automatic mode where it reports one.
   */
  interface RowAvailability {
    actions?: ActionAvailability[];
    autoEnabled?: boolean | null;
  }

  /** What the server offered per subject, so a row menu shows a refused act with its reason. */
  let rowAvailability: Record<string, RowAvailability> = {};

  /** The read that owns each subject's entry, so an older answer never replaces or drops a newer one. */
  const latestOfferRead: Record<string, object> = {};

  /**
   * Reads the acts the server offers for a row. A row whose acts cannot be read drops its cached
   * offer, so the table's entries stand in again. An answer that is no longer the latest read for the
   * row changes nothing: closing and reopening a menu starts a new read, and the older one must not
   * win.
   *
   * @param kind the subject's kind
   * @param id the plan or epic
   */
  async function loadRowAvailability(kind: 'plan' | 'epic', id: string): Promise<void> {
    const key = `${kind}:${id}`;
    const owner = {};
    latestOfferRead[key] = owner;
    try {
      const answer =
        kind === 'epic' ? await apiClient.getEpicActions(id) : await apiClient.getPlanActions(id);
      if (latestOfferRead[key] !== owner) return;
      rowAvailability = {
        ...rowAvailability,
        [key]: { actions: answer.actions, autoEnabled: answer.auto_enabled },
      };
    } catch {
      if (latestOfferRead[key] !== owner) return;
      // The table's entries stand in again: a plan that meanwhile became pausable still offers `start`.
      const remaining = { ...rowAvailability };
      delete remaining[key];
      rowAvailability = remaining;
    }
  }

  /**
   * The label of one act as a row menu draws it: an act whose catalogue key needs a value the row
   * does not carry uses the catalogue's neutral form, never a message template.
   *
   * @param act the act's table entry
   * @param availability what the server offered for the row, when its menu read it
   * @returns the label
   */
  function rowActLabel(act: ActSpec, availability: RowAvailability | undefined): string {
    switch (act.id) {
      case 'next':
        return $t('control.epic.next_any');
      case 'auto':
        if (typeof availability?.autoEnabled !== 'boolean') return $t('control.epic.auto.title');
        return $t(availability.autoEnabled ? 'control.epic.auto_off' : 'control.epic.auto_on');
      case 'common_files':
        return $t('control.epic.overlap_change');
      default:
        return $t(act.labelKey);
    }
  }

  /**
   * The row menu's entries of one subject, from the acts-by-state table and the server's offer.
   *
   * Only the acts the shared runner can execute reach the menu (`handledActIds`), so the plan page's
   * `decision` act is not offered here. An act the server marks unavailable shows disabled with the
   * reason it states, never as a control-failure detached from the row.
   *
   * @param kind the subject's kind
   * @param state the state key the table knows
   * @param id the plan or epic
   * @returns the menu's entries, most important first
   */
  function rowMenuItems(
    kind: 'plan' | 'epic',
    state: string,
    id: string,
    availabilities: Record<string, RowAvailability>,
  ) {
    const handled = handledActIds(kind);
    const availability = availabilities[`${kind}:${id}`];
    // OverviewView hosts WorkControlPanel with hideBar and no epic resource, so epic row menus
    // do not offer client-only Epic settings… here.
    const isOffered = (act: ActSpec): boolean =>
      handled.has(act.id) && !(kind === 'epic' && act.id === 'settings');
    const offered = actsFor(kind, state, availability?.actions).filter(isOffered);
    // An offer that leaves nothing the runner can run (an empty list, or only acts of another page)
    // falls back to the table: a row without a menu could never read its offer again, because the
    // menu is what asks for it.
    const specs: ActSpec[] =
      offered.length > 0 || availability === undefined
        ? offered
        : actsFor(kind, state).filter(isOffered);
    return specs.map((act) => ({
      id: act.id,
      label: rowActLabel(act, availability),
      advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
      destructive: act.destructive === true,
      disabled: act.disabled,
      disabledReason: act.disabledReason,
      onclick: () => {
        void runRowAct(kind, id, act.id);
      },
    }));
  }

  /**
   * @param plan a running plan
   * @param availabilities what the server offered per subject, read as the menus open
   * @returns its row menu's entries
   */
  function planRowMenuItems(
    plan: ActivePlanSummary,
    availabilities: Record<string, RowAvailability>,
  ) {
    return rowMenuItems('plan', planActState(plan), planIdOf(plan), availabilities);
  }

  /**
   * @param epic a running epic
   * @param availabilities what the server offered per subject, read as the menus open
   * @returns its row menu's entries
   */
  function epicRowMenuItems(
    epic: ActiveEpicSummary,
    availabilities: Record<string, RowAvailability>,
  ) {
    return rowMenuItems('epic', 'running', epicIdOf(epic), availabilities);
  }

  /**
   * @param plan a running plan
   * @returns the label its row menu carries, naming the row
   */
  function planRowMenuLabel(plan: ActivePlanSummary): string {
    return $t('overview.row.more_for', { title: plan.title });
  }

  /**
   * @param epic a running epic
   * @returns the label its row menu carries, naming the row
   */
  function epicRowMenuLabel(epic: ActiveEpicSummary): string {
    return $t('overview.row.more_for', { title: epic.title });
  }

  /**
   * @param project the enrolled project
   * @returns the reason its needs mark names, from the closed list
   */
  function projectNeedsReason(project: ProjectSummary): string {
    if (project.needs_operator_count === 0 && project.setup_needs_operator) return 'setup';
    return project.needs_operator_summary ?? 'other';
  }

  /**
   * Opens a project row's project, keeping the row's anchor for a middle click and the keyboard.
   *
   * @param event the click on the row
   * @param projectId the project the row stands for
   */
  function onProjectRowClick(event: MouseEvent, projectId: string): void {
    if (!rowClickAllowed(event)) return;
    event.preventDefault();
    selectProject(projectId);
  }

  /**
   * Opens a plan row's plan, keeping the row's anchor for a middle click and the keyboard.
   *
   * @param event the click on the row
   * @param planId the plan the row stands for
   */
  function onPlanRowClick(event: MouseEvent, planId: string): void {
    if (!rowClickAllowed(event)) return;
    event.preventDefault();
    openPlanView(planId);
  }

  /**
   * Opens an epic row's epic, keeping the row's anchor for a middle click and the keyboard.
   *
   * @param event the click on the row
   * @param epicId the epic the row stands for
   */
  function onEpicRowClick(event: MouseEvent, epicId: string): void {
    if (!rowClickAllowed(event)) return;
    event.preventDefault();
    openEpicView(epicId);
  }

  /**
   * @param event the click on a row
   * @returns whether it is a plain left click the row itself should take
   */
  function rowClickAllowed(event: MouseEvent): boolean {
    if (
      event.button !== 0 ||
      event.metaKey ||
      event.ctrlKey ||
      event.shiftKey ||
      event.altKey
    ) {
      return false;
    }
    if (!(event.target instanceof HTMLElement)) return true;
    if (event.target.closest('button') !== null) return false;
    if (event.target.closest('[role="menu"]') !== null) return false;
    // A link inside the row that is not the row's own title (the pull request chip) stays its target.
    const anchor = event.target.closest('a');
    return anchor === null || anchor.classList.contains('row-link__title');
  }

  function selectProject(projectId: string) {
    detailRequestGeneration += 1;
    endedRequestGeneration += 1;
    selectedProjectId = projectId;
    // The pin belongs to the project that left the list; a listed project replaces it.
    pinnedProject = null;
    // The filter belongs to the project it was typed for.
    runningQuery = '';
    controlSubject = null;
    decomposeTarget = null;
    showEnded = false;
    endedPage = null;
    endedError = null;
    // The notice belongs to the project it described: the next project's first read starts clean.
    detailRefreshError = null;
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
      goneNotice: null,
    }));
    writeAddress(
      {
        route: 'overview',
        project: projectId,
        group: viewMode === 'epic' ? 'epic' : undefined,
      },
      'replace',
    );
    // In one column the list leaves the page with the row that had the focus: the focus then goes
    // to the project's heading. Beside the project the row stays, and keeps it.
    void focusOpenedHeading({ onlyIfLost: true });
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
    runtimeStore.update((s) => ({
      ...s,
      lensGroup: mode === 'epic' ? 'epic' : null,
      lensProject: project,
      goneNotice: null,
    }));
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
    runtimeStore.update((s) => ({ ...s, lensMode: 'ended', goneNotice: null }));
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

  onMount(() =>
    registerShortcuts([
      {
        id: 'overview.page_prev',
        scope: 'lens',
        keys: 'Alt+PageUp',
        labelKey: 'shortcuts.action.page_prev',
        when: () =>
          Boolean(selectedProjectId && endedPage?.has_newer && currentEndedPage > 1 && !isLoadingEnded),
        handler: () => {
          if (selectedProjectId) {
            void loadEndedWork(selectedProjectId, currentEndedPage - 1);
          }
        },
      },
      {
        id: 'overview.page_next',
        scope: 'lens',
        keys: 'Alt+PageDown',
        labelKey: 'shortcuts.action.page_next',
        when: () => Boolean(selectedProjectId && endedPage?.has_older && !isLoadingEnded),
        handler: () => {
          if (selectedProjectId) {
            void loadEndedWork(selectedProjectId, currentEndedPage + 1);
          }
        },
      },
    ]),
  );

  async function loadEndedWork(projectId: string, page: number, background = false) {
    const requestGeneration = ++endedRequestGeneration;
    if (!background) isLoadingEnded = true;
    endedError = null;
    // The page belongs to the entry it was read on: a read that settles after the operator left
    // the entry must not write its page into the next entry's history state.
    const entryPath = `${window.location.pathname}${window.location.search}`;
    try {
      const res = await apiClient.getEndedWork(projectId, page);
      if (projectId === selectedProjectId && requestGeneration === endedRequestGeneration) {
        endedPage = res;
        currentEndedPage = page;
        if (`${window.location.pathname}${window.location.search}` === entryPath) {
          writeEndedPage(page);
        }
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
    // The wire value stays as the contract sends it: the display layer names it, and the state
    // label's tone matches both spellings (`waiting` and `waiting_for_you`).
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

  function getPlanPhaseEnteredAt(p: ActivePlanSummary): string | null {
    return p.phase_entered_at || null;
  }

  function getEpicPlans(
    e: ActiveEpicSummary,
    plans: ActivePlanSummary[] = detail?.plans ?? [],
  ): ActivePlanSummary[] {
    // Resolve duplicate rows before filtering so a query cannot drop a flat row and resurrect a
    // stale nested duplicate of the same plan id.
    const merged = resolveEpicPlans(e, plans, detail?.epics ?? []);
    const tokens = tokenize(runningQuery);
    if (tokens.length === 0) return merged;
    return merged.filter((p) => matchesHaystack(tokens, buildHaystack(planFilterFields(p))));
  }

  function getEpicRunningCount(
    e: ActiveEpicSummary,
    plans: ActivePlanSummary[] = detail?.plans ?? [],
  ): number {
    // The head count is derived from the drawn rows through the one rule all three epic rows share
    // (`runningPlanCount`, per `doc/design/shared/plan-overview.adoc`: only `running` counts as
    // running in an epic's head, reading `N running · M staged`, while the breakdown of other states
    // lives on the epic page only), never from the server's `running_plans_count` field: a fixture
    // whose count disagrees with its own plans still shows what its rows say.
    return runningPlanCount(getEpicPlans(e, plans));
  }

  function getEpicStagedCount(e: ActiveEpicSummary): number {
    return e.staged_plans_count;
  }

  function formatProjectCounts(p: ProjectSummary): string {
    return projectCountsText(p, $t);
  }
</script>

{#snippet refreshNotice()}
  {#if refreshError !== null}
    <!-- One notice for a read behind the rows, whatever the panel shows: the rows stay, and the
         retry says so while it runs. -->
    <p class="detail-refresh-error" data-testid="overview-refresh-error" role="status">
      <span>
        {$t('overview.details.refresh_failed', {
          reason: displayError(refreshError, $t).title,
        })}
      </span>
      <Button
        variant="ghost"
        size="sm"
        loading={refreshing}
        data-testid="overview-refresh-retry"
        onclick={() => void refreshAll()}
      >
        {$t('common.action.retry')}
      </Button>
    </p>
  {/if}
{/snippet}

{#snippet listColumn()}
  <!-- The list of the lens: the projects with running work, a list column of the window. -->
  <div class="overview-sidebar">
    <div class="sidebar-header">
      <h2 class="sidebar-title">{$t('overview.running.title')}</h2>
      <div class="sidebar-header__actions">
        {#if isLoadingProjects}
          <Skeleton shape="row" label={$t('overview.projects.loading')} />
        {/if}
      </div>
    </div>

    {#if !objectShown}
      <!-- The list stands alone: the notice of a read behind its rows stands with it. -->
      {@render refreshNotice()}
    {/if}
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
    {:else if projects.length === 0 && !pinnedProject && !isLoadingProjects}
      <div class="sidebar-empty">
        <p>{$t('overview.projects.empty')}</p>
      </div>
    {:else}
      <div class="project-list list-rows" aria-label={$t('project.explorer.title')}>
        {#if pinnedProject}
          <div class="project-row list-row project-row--pinned" data-testid="pinned-project">
            <RowLink
              href={`/overview?project=${pinnedProject.project_id}`}
              title={pinnedProject.display_name}
              current
            >
              {#snippet kind()}<SubjectMark
                  kind="project"
                  mark={pinnedProject?.mark}
                  decorative
                />{/snippet}
              {#snippet tags()}
                <span class="project-row__pinned-reason">{$t('web.nav.pinned.ended')}</span>
              {/snippet}
            </RowLink>
          </div>
        {/if}
        {#each projects as proj (proj.project_id)}
          <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
          <div
            class="project-row list-row"
            role="presentation"
            data-testid="project-row-{proj.project_id}"
            onclick={(event) => onProjectRowClick(event, proj.project_id)}
          >
            <RowLink
              href={`/overview?project=${proj.project_id}`}
              title={proj.display_name}
              current={proj.project_id === selectedProjectId}
            >
              {#snippet kind()}<SubjectMark kind="project" mark={proj.mark} decorative />{/snippet}
              {#snippet tags()}
                {#if proj.needs_operator_count > 0 || proj.setup_needs_operator}
                  <ReasonBadge
                    reason={projectNeedsReason(proj)}
                    count={proj.needs_operator_count > 0 ? proj.needs_operator_count : 1}
                  />
                {/if}
                <span
                  class="project-row__counts"
                  data-testid="project-counts-{proj.project_id}"
                  >{formatProjectCounts(proj)}</span
                >
                {#if proj.last_activity_at}
                  <span class="project-row__time" title={formatMoment(proj.last_activity_at)}
                    >{formatRelative(proj.last_activity_at)}</span
                  >
                {/if}
              {/snippet}
            </RowLink>
          </div>
        {/each}
      </div>
    {/if}
  </div>
{/snippet}

{#snippet objectColumn()}
  <!-- The project the list names: the object column of the window. -->
  <div class="overview-main">
    {@render refreshNotice()}
    {#if errorCode !== null}
      <!-- The sidebar already states the failed read; the main panel adds no empty sentence. -->
    {:else if !selectedProject}
      <!-- The sidebar states that nothing runs, once (overview.projects.empty). -->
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
              params={{ project_id: selectedProjectId || '…' }}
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
                  {#each filteredEndedItems as item (endedKeyOf(item))}
                    <tr class="ended-row" data-testid="ended-item">
                      <td>
                        {#if item.kind === 'epic'}
                          <SubjectMark
                            kind="epic"
                            mark={item.mark}
                            projectMark={endedPage?.mark ?? selectedProjectMark}
                            decorative
                            wordHidden={false}
                          />
                        {:else}
                          <KindMark kind="plan" />
                        {/if}
                      </td>
                      <td>
                        <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
                        <div
                          role="presentation"
                          data-testid="ended-open-{item.id ?? item.item_id}"
                          onclick={(event) => {
                            if (!rowClickAllowed(event)) return;
                            event.preventDefault();
                            openEndedItem(item);
                          }}
                        >
                          <RowLink
                            href={item.kind === 'epic'
                              ? `/epics/${item.id ?? item.item_id}`
                              : `/plans/${item.id ?? item.item_id}`}
                            title={item.title}
                            compact
                          />
                        </div>
                      </td>
                      <td>
                        {#if item.outcome}
                          <StatusLabel
                            tone={stateTone(item.outcome)}
                            label={$t('overview.ended.outcome', { outcome: item.outcome })}
                            fixed
                          />
                        {:else if item.terminal_reason}
                          <StatusLabel
                            tone={stateTone(item.terminal_reason)}
                            label={$t('overview.ended.epic_end', { end: item.terminal_reason })}
                            fixed
                          />
                        {/if}
                        {#if item.reason}
                          <span class="ended-reason"
                            >{$t('overview.ended.reason', { reason: item.reason })}</span
                          >
                        {/if}
                      </td>
                      <td>
                        {#if item.pull_request_number}
                          <PrChip
                            number={item.pull_request_number}
                            href={item.pull_request_url ?? undefined}
                          />
                        {:else}
                          —
                        {/if}
                      </td>
                      <td class="text-muted" title={formatMoment(item.ended_at)}
                        >{formatRelative(item.ended_at)}</td
                      >
                      <td>
                        {#if item.kind === 'plan'}
                          <Button
                            variant="ghost"
                            size="sm"
                            data-testid="ended-report-{item.id ?? item.item_id}"
                            data-advisory={$t('report.completion.open.title')}
                            on:click={() => openEndedReport(item)}
                          >
                            {$t('report.completion.open')}
                          </Button>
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
                shortcut="overview.page_prev"
                on:click={() => loadEndedWork(selectedProjectId!, currentEndedPage - 1)}
                data-advisory={$t('overview.ended.newer.title')}
              >
                {$t('overview.ended.newer')}
              </Button>
              <Button
                variant="secondary"
                disabled={!endedPage.has_older}
                shortcut="overview.page_next"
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
            <h1 class="project-title">
              <!-- The head names the project: its mark stands first, hidden beside the name. -->
              <SubjectMark kind="project" mark={selectedProjectMark} size={24} alone decorative />
              {selectedProject.display_name}
            </h1>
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

            <!-- While the setup waits, the way to it is the head's one filled act; the starts stay,
                 grey, and one line under the acts says why (plan-overview.adoc, Setup). -->
            {#if setupWaits}
              <Button
                variant="primary"
                data-advisory={$t('project.action.continue_setup.title')}
                on:click={() => openProjectOnboarding(null, selectedProjectId)}
              >
                {$t('project.action.continue_setup')}
              </Button>
            {/if}
            <Button
              variant={setupWaits ? 'secondary' : 'primary'}
              disabled={setupWaits}
              disabledReason={setupFirstReason}
              showReason={false}
              on:click={() => openStartWork(selectedProjectId!, 'plan')}
            >
              {$t('start.ready.start_plan')}
            </Button>
            <Button
              variant="secondary"
              disabled={setupWaits}
              disabledReason={setupFirstReason}
              showReason={false}
              on:click={() => openStartWork(selectedProjectId!, 'epic')}
            >
              {$t('start.ready.start_epic')}
            </Button>
            <Button variant="secondary" on:click={() => openGitSource(selectedProjectId!)}>
              {$t('git_sources.mode.adopt_pr')}
            </Button>
            {#if setupWaits}
              <p class="project-header__reason" data-testid="project-setup-first">
                {setupFirstReason}
              </p>
            {/if}
          </div>
        </div>

        {#if isLoadingDetail}
          <div class="detail-loading">
            <Skeleton shape="card" rows={3} label={$t('overview.details.loading')} />
          </div>
        {:else if detailError !== null}
          <div data-testid="overview-detail-error">
            <ErrorState
              code={detailError}
              params={{ project_id: selectedProjectId || '…' }}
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
              class="plan-card"
              class:nested-plan-row={inEpic}
              role="presentation"
              data-testid="plan-card"
              onclick={(event) => onPlanRowClick(event, planIdOf(plan))}
            >
              <RowLink href={`/plans/${planIdOf(plan)}`} title={plan.title} compact={inEpic}>
                {#snippet kind()}<KindMark kind="plan" />{/snippet}
                {#snippet tags()}
                  <span class="plan-row__needs" data-testid="col-needs">
                    {#if getNeedsOperatorCount(plan) > 0}
                      <span data-testid="needs-badge-{plan.plan_id}">
                        <ReasonBadge
                          reason={getNeedsOperatorKind(plan) || 'other'}
                          count={getNeedsOperatorCount(plan)}
                        />
                      </span>
                    {/if}
                    {#if getPlanOffTrack(plan)}
                      <span data-testid="off-track-badge">
                        <StatusLabel
                          tone="attention"
                          label={$t('overview.plan.off_track', {
                            signal: displayState('signal', getPlanOffTrack(plan), $t),
                          })}
                        />
                      </span>
                    {/if}
                  </span>
                  <span data-testid="col-phase"><PhaseLabel phase={getPlanPhase(plan)} /></span>
                  {#if getPlanTasksTotal(plan) > 0}
                    <span class="plan-row__meta" data-testid="col-progress"
                      >{$t('overview.progress.tasks', {
                        done: getPlanTasksDone(plan),
                        total: getPlanTasksTotal(plan),
                      })}</span
                    >
                  {/if}
                  {#if getPlanPhaseEnteredAt(plan)}
                    <span class="plan-row__meta" data-testid="col-since"
                      >{phaseDuration(getPlanPhaseEnteredAt(plan))}</span
                    >
                  {/if}
                  {#if plan.pull_request_number}
                    <PrChip
                      number={plan.pull_request_number}
                      href={plan.pull_request_url ?? undefined}
                    />
                  {/if}
                  <span data-testid="col-state">
                    <StatusLabel
                      label={displayState('plan', getPlanState(plan), $t)}
                      tone={stateTone(getPlanState(plan))}
                      fixed={true}
                    />
                  </span>
                {/snippet}
                {#snippet acts()}
                  <span data-testid="col-actions" class="plan-row__acts">
                    <RowMenu
                      items={planRowMenuItems(plan, rowAvailability)}
                      label={planRowMenuLabel(plan)}
                      onopen={() => void loadRowAvailability('plan', planIdOf(plan))}
                      advisory={$t('web.common.more.title')}
                      confirmDestructive={false}
                      data-testid="overview-actions-{plan.plan_id}"
                    />
                  </span>
                {/snippet}
                {#snippet detail()}
                  {#if !inEpic && getPlanEpicTitle(plan)}
                    <span class="plan-row__meta"
                      >{$t('overview.plan.belongs_to', { epic: getPlanEpicTitle(plan) })}</span
                    >
                  {/if}
                  {#if getPlanQueuedRevision(plan)}
                    <span class="plan-row__revision" data-testid="plan-row-revision">
                      {queuedRevisionWords(getPlanQueuedRevision(plan)!, planIdOf(plan))}
                    </span>
                  {/if}
                {/snippet}
              </RowLink>
            </div>
          {/snippet}

          <div class="cards-container">
            {#if detail.plans.length === 0 && detail.epics.length === 0 && (detail.alongside_landings?.length ?? 0) === 0 && runningQuery.trim() === ''}
              <p class="empty-text" data-testid="running-none-active">
                {$t('overview.projects.none_active')}
              </p>
            {:else}
              {#if detail.plans.length > 0 || detail.epics.length > 0 || runningQuery.trim() !== ''}
                {#if (viewMode === 'plan' ? detail.plans.length : detail.epics.length + detail.plans.length) > 0 || runningQuery.trim() !== ''}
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
                  {#if runningQuery.trim() === '' && (detail.alongside_landings?.length ?? 0) === 0}
                    <p class="empty-text" data-testid="running-none-active">
                      {$t('overview.projects.none_active')}
                    </p>
                  {:else}
                    <p class="empty-text" data-testid="running-filter-empty">
                      {$t('common.filter.empty')}
                    </p>
                  {/if}
                {:else}
                  <div class="plan-cards">
                    {#each filteredPlans as plan (planKeyOf(plan))}
                      {@render planRow(plan, false)}
                    {/each}
                  </div>
                {/if}
              {:else}
                <!-- By Epic List -->
                {#if filteredEpics.length === 0 && filteredPlans.length === 0}
                  {#if runningQuery.trim() === '' && (detail.alongside_landings?.length ?? 0) === 0}
                    <p class="empty-text" data-testid="running-none-active">
                      {$t('overview.projects.none_active')}
                    </p>
                  {:else}
                    <p class="empty-text" data-testid="running-filter-empty">
                      {$t('common.filter.empty')}
                    </p>
                  {/if}
                {:else}
                  <div class="epic-cards">
                    {#each filteredEpics as epic (epicKeyOf(epic))}
                      <div class="epic-card" data-testid="epic-card">
                        <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
                        <div
                          class="epic-card__row"
                          role="presentation"
                          onclick={(event) => onEpicRowClick(event, epicIdOf(epic))}
                        >
                          <RowLink href={`/epics/${epicIdOf(epic)}`} title={epic.title}>
                            {#snippet kind()}<SubjectMark
                                kind="epic"
                                mark={epic.mark}
                                projectMark={selectedProjectMark}
                                decorative
                                wordHidden={false}
                              />{/snippet}
                            {#snippet tags()}
                              {#if getNeedsOperatorCount(epic) > 0}
                                <span data-testid="needs-badge-epic-{epicIdOf(epic)}">
                                  <ReasonBadge
                                    reason={getNeedsOperatorKind(epic) || 'other'}
                                    count={getNeedsOperatorCount(epic)}
                                  />
                                </span>
                              {/if}
                              <span
                                class="plan-row__meta"
                                data-testid="epic-counts-{epicIdOf(epic)}"
                              >
                                {$t('overview.epic.plans', {
                                  running: getEpicRunningCount(epic),
                                  staged: getEpicStagedCount(epic),
                                })}
                              </span>
                            {/snippet}
                            {#snippet acts()}
                              <RowMenu
                                items={epicRowMenuItems(epic, rowAvailability)}
                                label={epicRowMenuLabel(epic)}
                                onopen={() => void loadRowAvailability('epic', epicIdOf(epic))}
                                advisory={$t('web.common.more.title')}
                                confirmDestructive={false}
                                data-testid="overview-actions-epic-{epicIdOf(epic)}"
                              />
                            {/snippet}
                          </RowLink>
                        </div>

                        <!-- Nested Plans -->
                        {#if getEpicPlans(epic).length > 0}
                          <div class="nested-plans">
                            {#each getEpicPlans(epic) as childPlan (planKeyOf(childPlan))}
                              {@render planRow(childPlan, true)}
                            {/each}
                          </div>
                        {/if}
                      </div>
                    {/each}

                    <!-- Without Epic Section -->
                    {#if filteredPlans.some((p) => !filteredEpics.some((e) => planBelongsToEpic(p, e, detail?.epics ?? [])))}
                      <div class="without-epic-section">
                        <h4 class="section-subtitle">{$t('overview.group.without_epic')}</h4>
                        <div class="plan-cards">
                          {#each filteredPlans.filter((p) => !filteredEpics.some((e) => planBelongsToEpic(p, e, detail?.epics ?? []))) as plan (planKeyOf(plan))}
                            {@render planRow(plan, false)}
                          {/each}
                        </div>
                      </div>
                    {/if}
                  </div>
                {/if}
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
                        <ReasonBadge reason="landing_failed" />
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
                      <StatusLabel
                        tone={landing.state === 'failed'
                          ? 'danger'
                          : landing.state === 'running'
                            ? 'running'
                            : 'neutral'}
                        label={displayState('landing', landing.state, $t)}
                        fixed
                      />
                    </div>
                  {/each}
                </div>
              {/if}
            {/if}
          </div>
        {/if}
      </section>
    {/if}
  </div>
{/snippet}

<div class="overview overview-container" data-testid="overview-view">
  <TriagePage
    levels={lensLevels}
    label={$t('overview.running.title')}
    column={listColumn}
    object={objectShown ? objectColumn : undefined}
    onMeasure={takeMeasure}
  />
  {#if controlSubject}
    <!-- The row menu's act runner: the shared panel, without a bar or a side panel. It stands
       outside the columns: a window that narrows to the list alone takes the project's column
       off the page, and a dialog the operator is in must not leave with it. -->
    <WorkControlPanel
      bind:this={controlPanel}
      subjectId={controlSubject.id}
      subjectKind={controlSubject.kind}
      projectId={selectedProjectId ?? ''}
      hideBar={true}
      onReview={() => {
        if (controlSubject?.kind === 'epic') {
          openEpicView(controlSubject.id);
        }
      }}
      onDecompose={() => {
        if (controlSubject?.kind === 'epic') {
          decomposeTarget = { epicId: controlSubject.id, projectId: selectedProjectId ?? '' };
        }
      }}
      onChanged={refreshAll}
    />
  {/if}
  <!-- Beside the runner, not inside it: the runner leaves with its subject, the question stays. -->
  {#if decomposeTarget}
    <DecomposeAgainDialog
      epicId={decomposeTarget.epicId}
      projectId={decomposeTarget.projectId}
      onClose={() => (decomposeTarget = null)}
    />
  {/if}
</div>

<style>
  /* The notice a failed read behind the rows leaves: the rows stay, and this line says why. */
  .detail-refresh-error {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin-block: var(--space-2);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  /*
   * The view fills the content area of the frame and hands its height to the column engine: the
   * list of the lens and the open project are its columns, each with its own scroll.
   */
  .overview-container {
    display: flex;
    flex-direction: column;
    flex: 1 1 0;
    min-block-size: 0;
    min-inline-size: 0;
    background-color: var(--color-bg-app);
  }

  /* The list column's ground: the engine gives the column its width and its height. */
  .overview-sidebar {
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    min-block-size: 100%;
    min-inline-size: 0;
    border-inline-end: 1px solid var(--color-border);
    background-color: var(--color-bg-surface);
  }

  .sidebar-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--space-4);
    border-bottom: 1px solid var(--color-border);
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

  /* The running-work list: its column scrolls it. */
  .project-list {
    display: flex;
    flex-direction: column;
  }

  /* A row keeps its height, so the column scrolls instead of squeezing its rows. */
  .project-row {
    flex: 0 0 auto;
    border-block-end: 1px solid var(--color-border);
  }

  /* The project row carries the rule here, so the RowLink inside draws no second one. */
  .project-row :global(.row-link) {
    border-block-end: 0;
    border-radius: 0;
  }

  .project-row--pinned {
    border-left: 3px solid var(--color-border-strong);
    background-color: var(--color-brand-subtle);
  }

  .project-row__counts {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .project-row__time {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .project-row__pinned-reason {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  /* Main Panel */
  .overview-main {
    min-inline-size: 0;
    padding-inline: var(--space-6);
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
    /* The mark stands first in the line of the name. */
    display: flex;
    align-items: center;
    gap: var(--space-2);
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
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  /* Why the starts are grey: one line of its own under the acts. */
  .project-header__reason {
    flex-basis: 100%;
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  /* Cards */
  .cards-container {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .plan-cards,
  .epic-cards {
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .plan-card,
  .epic-card {
    background: transparent;
    border: 0;
    border-radius: 0;
    padding: 0;
    box-shadow: none;
  }

  .epic-card__row {
    padding: 0 var(--space-2);
  }

  .plan-row__needs {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1);
  }

  .plan-row__revision {
    font-family: var(--font-mono);
    color: var(--color-text-muted);
  }

  .plan-row__meta {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  /* Nested Plans */
  .nested-plans {
    margin-top: var(--space-3);
    padding-top: var(--space-3);
    padding-left: 0;
    border-top: 1px solid var(--color-border);
    display: flex;
    flex-direction: column;
    gap: 0;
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
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    padding-block: var(--space-2);
    background: transparent;
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
    font-size: var(--text-sm);
  }

  .alongside-desc {
    flex: 1 1 12rem;
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  /* The id of a unit the catalogue does not name: a chip beside the unknown word, so two
     landings of unnamed units stay distinguishable (CC-P-01). */
  .chip--unit {
    display: inline-block;
    margin-inline-start: 0.35rem;
    padding: 0 0.35rem;
    border: 1px solid var(--color-border);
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

  /* The table's cells are matched as they stand in the document (`:global` below the wrapper,
     which stays scoped): the table is in a snippet the column engine renders, and the compiler's
     search for the possible ancestors and siblings of every cell there takes it half a minute. */
  .ended-table-wrap :global(.data-table) {
    width: 100%;
    border-collapse: collapse;
    table-layout: fixed;
    min-width: 680px;
  }

  .ended-table-wrap :global(.data-table th),
  .ended-table-wrap :global(.data-table td) {
    padding: var(--space-2) var(--space-3);
    text-align: left;
    vertical-align: middle;
  }

  .ended-table-wrap :global(.data-table th) {
    border-bottom: 1px solid var(--color-border);
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-muted);
  }

  .ended-table-wrap :global(.data-table tbody tr + tr td) {
    border-top: 1px solid var(--color-border);
  }

  .ended-table-wrap :global(.data-table th:nth-child(1)),
  .ended-table-wrap :global(.data-table td:nth-child(1)) {
    width: 4.5rem;
  }

  .ended-table-wrap :global(.data-table th:nth-child(3)),
  .ended-table-wrap :global(.data-table td:nth-child(3)) {
    width: 12rem;
  }

  .ended-table-wrap :global(.data-table th:nth-child(4)),
  .ended-table-wrap :global(.data-table td:nth-child(4)) {
    width: 5.5rem;
  }

  .ended-table-wrap :global(.data-table th:nth-child(5)),
  .ended-table-wrap :global(.data-table td:nth-child(5)) {
    width: 7rem;
  }

  .ended-table-wrap :global(.data-table th:nth-child(6)),
  .ended-table-wrap :global(.data-table td:nth-child(6)) {
    width: 7.5rem;
  }

  .ended-reason {
    display: block;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .ended-pagination {
    display: flex;
    justify-content: flex-end;
    gap: var(--space-2);
  }

  /* Responsive Design down to 320px */
  @media (max-width: 767px) {
    .overview-main {
      padding-inline: 0;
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
  }
</style>
