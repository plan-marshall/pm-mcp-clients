<script lang="ts">
  import { onMount, tick, untrack } from 'svelte';
  import { registerShortcut } from '../components/shortcuts';
  import { t, currentLocale, hasMessage } from '../i18n';
  import { formatTime } from '../display/format';
  import { displayState, stateTone } from '../display';
  import { epicPlans, runningPlanCount, runningWorkText } from '../display/projectCounts';
  import { writeAddress } from '../navigation/history';
  import { pathForRoute, designerLevelOfWireLevel } from '../routes';
  import {
    navigateTo,
    openAddress,
    openProjectOnboarding,
    openEndedPlanView,
    openEpicView,
    pushRoute,
    runtimeStore,
    selectObjectTab,
  } from '../stores/runtime';
  import { openStartWork } from '../stores/start';
  import { projectStepLabelOfName } from './projectSteps';
  import Button from '../components/Button.svelte';
  import TextField from '../components/TextField.svelte';
  import Icon from '../components/Icon.svelte';
  import KindMark from '../components/KindMark.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';
  import IdentityMarkEditor from '../components/IdentityMarkEditor.svelte';
  import { sameMark } from '../display/identityMark';
  import RowLink from '../components/RowLink.svelte';
  import RowMenu from '../components/RowMenu.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import ReasonBadge from '../components/ReasonBadge.svelte';
  import FilterInput from '../components/FilterInput.svelte';
  import SelectField from '../components/SelectField.svelte';
  import Toggle from '../components/Toggle.svelte';
  import Tabs from '../components/Tabs.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import Dialog from '../components/Dialog.svelte';
  import TextArea from '../components/TextArea.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import { passesLeaveGuards } from '../forms';
  import { actsFor, type ActSpec } from '../actions/byState';
  import ActionBar, { type ActionBarAct } from '../components/ActionBar.svelte';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import { refreshesProjectView } from '../stores/refreshEvents';
  import { browserStorage } from '../utils/storage';
  import {
    apiClient,
    type ProjectExplorer,
    type EnrolledProject,
    type BeingAddedProject,
    type ProjectSettingsConflict,
    type ProjectSettingsRecord,
    type ProjectSettingsValue,
    type ProjectDetailResponse,
    type IdentityMarkRecord,
    type EndedWorkPage,
    type ProjectOnboardingState,
    type WorkflowUnit,
  } from '../api/client';

  /**
   * The Projects lens (UX-P-10): the list column of the operator's projects and, beside it, the one
   * project page (`/projects/{id}`) as the object column.
   *
   * A row is a `RowLink` — a click anywhere opens the project page — with the readiness as a
   * `StatusLabel`, what the setup needs as a `ReasonBadge`, the work counts and the age of the last
   * activity; a ready project carries _Add a plan_ beside its marks, so a plan starts without
   * opening the project first. Every other act lives in the row's `RowMenu`, the two destructive
   * ones included, each behind its own confirmation. The favourites are ordered by drag and by a
   * keyboard route (Alt with the arrow keys), never by arrow buttons.
   */

  let explorer = $state<ProjectExplorer | null>(null);
  let isLoading = $state(true);
  let errorMessage = $state<string | null>(null);
  /** A failed act on the list, shown beside it instead of replacing a loaded list. */
  let actionError = $state('');

  /** The one level of the lens, and the project page as its object column once one is open. */
  const lensLevels = $derived.by<Level[]>(() => {
    const list: Level = {
      key: 'projects',
      kind: 'project',
      title: $t('project.explorer.title'),
      href: pathForRoute('projects') ?? '/projects',
      state: '',
    };
    if (requestedProjectId === null) {
      return [list];
    }
    return [
      list,
      {
        key: `project:${requestedProjectId}`,
        kind: 'project',
        title: selectedProject?.display_name ?? requestedProjectId,
        href: pathForRoute('project', { projectId: requestedProjectId }) ?? '/projects',
        state: '',
      },
    ];
  });

  /** The keys this browser remembers the list's filter and sort under (`project-explorer.adoc`, #marks). */
  const FILTER_KEY = 'pm_projects_filter';
  const SORT_KEY = 'pm_projects_sort';

  let filter = $state(remembered(FILTER_KEY) ?? '');
  let sortBy = $state<'name' | 'most_used'>(
    remembered(SORT_KEY) === 'most_used' ? 'most_used' : 'name',
  );
  /** What the live region says of the favourite moved last; empty until one was moved. */
  let movedNotice = $state('');

  // Favourites ordering: the id being dragged, and whether a write is in flight.
  let dragId = $state<string | null>(null);
  /** The list of the favourites, in which a moved one takes the focus again. */
  let favouriteList = $state<HTMLUListElement>();
  let isReordering = $state(false);
  let reorderError = $state('');

  let releaseTarget = $state<EnrolledProject | null>(null);
  let releaseReason = $state('');
  let isReleasing = $state(false);
  let releaseError = $state<string | null>(null);
  /** What the project to release holds beside its running work: its starts not finished. */
  let releaseWork = $state<ProjectDetailResponse | null>(null);

  /**
   * The plans and epics a release ends: what the list counts for the project, or what the refusal of
   * its unenrolment has just read, which is newer than the list.
   */
  let releaseRunning = $state({ plans: 0, epics: 0 });
  /**
   * The act that opened a question of release or unenrolment. Every dialogue of that question, the
   * refusal and the release that follows it included, gives the focus back to it.
   */
  let questionOpener: HTMLElement | null = null;
  /** The opening of the release's question whose read is awaited; a close or a new one moves it. */
  let releaseOpening = 0;
  /** The same for the refusal of an unenrolment. */
  let refusalOpening = 0;

  let unenrolTarget = $state<EnrolledProject | null>(null);
  let isUnenrolling = $state(false);
  let unenrolError = $state<string | null>(null);
  /**
   * The project whose unenrolment the runtime refused because work runs in it: the question gives
   * way to the dialogue that lists that work (`project-explorer.adoc`, #release).
   */
  let unenrolRefused = $state<EnrolledProject | null>(null);
  /** What runs in that project, once it is read; the dialogue names the way out without it too. */
  let refusedWork = $state<ProjectDetailResponse | null>(null);

  let abandonTarget = $state<BeingAddedProject | null>(null);
  let isAbandoning = $state(false);
  let abandonError = $state<string | null>(null);

  // The project page's own reads: what runs, what ended, and — on its setup tab — the values and
  // the steps of the setup.
  let detail = $state<ProjectDetailResponse | null>(null);
  let isLoadingDetail = $state(false);
  let detailError = $state<string | null>(null);
  let endedWork = $state<EndedWorkPage | null>(null);
  let isLoadingEnded = $state(false);
  let endedError = $state<string | null>(null);
  let showEnded = $state(false);
  /**
   * The generation of the page: it moves only when another project takes the page, so an answer
   * that belongs to a project the operator has left never lands under another project's heading.
   * A read again of the same project retires neither a read of its ended work nor the answer to a
   * write.
   */
  let pageGeneration = 0;
  /** The read of the project's record asked last: of two that overlap, the later one is shown. */
  let detailRead = 0;
  /** The read of a page of ended work asked last. */
  let endedRead = 0;
  /** The page of ended work whose read failed last, which _Try again_ reads. */
  let endedFailedPage = 1;
  /**
   * The project whose ended work the operator asked for while opening it from the list. It names
   * the project, so an opening that a form held back leaves no wish behind for another project.
   */
  let pendingEnded: string | null = null;

  let settings = $state<ProjectSettingsRecord | null>(null);
  let settingsLoading = $state(false);
  let settingsLoadError = $state<string | null>(null);
  let settingsError = $state('');
  let settingsNotice = $state('');
  let settingsDrafts = $state<Record<string, string>>({});
  /**
   * The values whose save is under way, each with the project it is saved for: a save that
   * outlasts its project holds no field of the project shown then, and its answer frees none.
   * The list is only ever replaced, and an entry is taken out as the object it was put in as.
   */
  let savingValues = $state.raw<{ projectId: string; aspect: string }[]>([]);
  let settingsConflict = $state<ProjectSettingsConflict | null>(null);
  /** The read of the values asked last and the newest one applied: an older answer is dropped. */
  let valuesRead = 0;
  let appliedValuesRead = 0;
  /**
   * The values the operator typed into and has not settled (saved, or given up for the other
   * client's). A field counts as typed from its first input on, also where its text is the stored
   * value again: no read replaces it, and leaving the tab asks about it. A settled value is typed
   * no longer, so its field takes the stored value at the next read that succeeds, unless the
   * operator typed into it again meanwhile.
   */
  let typedFields = $state<string[]>([]);
  /** The project whose identity mark the operator changed on the setup tab and has not saved. */
  let markChangedFor = $state<string | null>(null);
  /**
   * The values as they were last read. It outlives a read that fails, which takes `settings` away:
   * the fields take these values again when the tab is left with typed ones.
   */
  let settingsBase: ProjectSettingsRecord | null = null;
  /** A write that landed while the panel could not read its values again: a refresh failure only. */
  let settingsRefreshError = $state<string | null>(null);

  let onboarding = $state<ProjectOnboardingState | null>(null);
  let isLoadingOnboarding = $state(false);
  let onboardingError = $state<string | null>(null);
  /** The project's installed workflow units, listed in its Process section. */
  let processUnits = $state<WorkflowUnit[]>([]);
  let processError = $state<string | null>(null);
  let processLoading = $state(true);

  /** The project the setup tab's reads belong to, so a page that is opened anew reads them again. */
  let setupProjectId = $state<string | null>(null);
  /** The generation of the setup tab's reads, independent of the page detail's own refreshes. */
  let setupGeneration = 0;

  /** The project the page's own reads belong to, so a re-render does not read them again. */
  let pageProjectId = $state<string | null>(null);

  const requestedProjectId = $derived(
    $runtimeStore.currentRoute === 'project' ? ($runtimeStore.selectedProjectId ?? null) : null,
  );
  /** The value the texts of a refused read name: the project the page shows. */
  const failureParams = $derived({ project_id: requestedProjectId ?? '…' });
  const activeTab = $derived($runtimeStore.objectTab === 'setup' ? 'setup' : 'work');
  const listProjects = $derived.by(() => {
    if (!explorer) return [];
    const seen = new Set<string>();
    return [...explorer.favourites, ...explorer.recent, ...explorer.all_projects].filter((p) => {
      if (seen.has(p.project_id)) return false;
      seen.add(p.project_id);
      return true;
    });
  });

  /** The record of the project the page shows, once it was read: a read again keeps it on screen. */
  const shownDetail = $derived(detail?.project_id === requestedProjectId ? detail : null);

  /** What the quiet line of a read again says: nothing while no read again runs. */
  const refreshingText = $derived(isLoadingDetail && shownDetail ? $t('project.page.loading') : '');

  const selectedProject = $derived.by(() => {
    if (!requestedProjectId) return null;
    return listProjects.find((p) => p.project_id === requestedProjectId) ?? null;
  });

  /**
   * Whether the setup tab holds what leaving would lose: a typed value that is not saved, or a
   * changed mark that is not saved (`components-fields.adoc#submit`). A value of a project that is
   * gone from the list cannot be saved and asks nothing.
   */
  const setupChanged = $derived(
    activeTab === 'setup' &&
      requestedProjectId !== null &&
      selectedProject !== null &&
      (typedFields.length > 0 ||
        (markChangedFor !== null && markChangedFor === requestedProjectId)),
  );

  /**
   * The identity mark of the project the page shows: the one its own record carries, and until that
   * is read the one of its row in the list.
   */
  const selectedProjectMark = $derived(
    (detail?.project_id === requestedProjectId ? detail?.mark : undefined) ??
      selectedProject?.mark ??
      null,
  );

  // The trail and the tab's icon draw the mark of the project the page is on.
  $effect(() => {
    if ($runtimeStore.currentRoute !== 'project' || !requestedProjectId) return;
    const held = $runtimeStore.currentProjectMark ?? null;
    if (held?.projectId === requestedProjectId && sameMark(held.mark, selectedProjectMark)) return;
    const projectId = requestedProjectId;
    const mark = selectedProjectMark;
    runtimeStore.update((s) => ({ ...s, currentProjectMark: { projectId, mark } }));
  });

  /** Whether the list holds nothing: the empty state carries the only act, with no filter or sort. */
  const isEmptyList = $derived(
    explorer !== null && explorer.all_projects.length === 0 && explorer.being_added.length === 0,
  );

  // The trail names the project, never its lens alone ("Work / Projects").
  $effect(() => {
    const title =
      $runtimeStore.currentRoute === 'project'
        ? (selectedProject?.display_name ?? requestedProjectId ?? null)
        : null;
    if ($runtimeStore.currentProjectTitle !== title) {
      runtimeStore.update((s) => ({ ...s, currentProjectTitle: title }));
    }
  });

  const filteredProjects = $derived.by(() => {
    const query = filter.trim().toLowerCase();
    if (!query) return [];
    return listProjects.filter(
      (p) =>
        p.project_id.toLowerCase().includes(query) || p.display_name.toLowerCase().includes(query),
    );
  });

  const sortedAllProjects = $derived.by(() => {
    if (!explorer) return [];
    const copy = [...explorer.all_projects];
    if (sortBy === 'name') {
      copy.sort((a, b) => a.display_name.localeCompare(b.display_name));
    }
    return copy;
  });

  /**
   * @param key a key of this browser's storage
   * @returns what it holds, or `null` where the browser hands out no storage
   */
  function remembered(key: string): string | null {
    try {
      return browserStorage()?.getItem(key) ?? null;
    } catch {
      return null;
    }
  }

  /**
   * Keeps one choice of the list for the next visit; a browser without storage keeps none.
   *
   * @param key the key of the choice
   * @param value what the operator chose
   */
  function remember(key: string, value: string): void {
    try {
      browserStorage()?.setItem(key, value);
    } catch {
      // The choice stands for this visit.
    }
  }

  /**
   * @param value the text of the filter
   */
  function setFilter(value: string): void {
    filter = value;
    remember(FILTER_KEY, value);
  }

  /**
   * @param value the chosen order of all projects
   */
  function setSort(value: string): void {
    sortBy = value === 'most_used' ? 'most_used' : 'name';
    remember(SORT_KEY, sortBy);
  }

  async function loadExplorer() {
    isLoading = true;
    errorMessage = null;
    // A reload answers for the last act's failure too: the banner it leaves is no longer news.
    actionError = '';
    try {
      explorer = await apiClient.getProjectExplorer();
    } catch (err: unknown) {
      errorMessage = errorCodeOf(err);
    } finally {
      isLoading = false;
    }
  }

  onMount(() => {
    void loadExplorer();

    const unsubscribeEvents = apiClient.subscribeEvents((event) => {
      if (refreshesProjectView(event)) {
        void loadExplorer();
        if (requestedProjectId) void loadProjectPage(requestedProjectId);
      }
    });

    return () => {
      unsubscribeEvents();
    };
  });

  // The page reads what it shows once per opened project: the work tab always, the setup tab's own
  // reads only while that tab is shown. The effect compares the project it has read with the one the
  // address names — never the read's own result — so the read cannot re-trigger it.
  $effect(() => {
    const projectId = requestedProjectId;
    if (projectId === pageProjectId) return;
    pageProjectId = projectId;
    // A newer project owns the page: every read and the operator's edits belong to it alone.
    pageGeneration += 1;
    detailRead += 1;
    endedRead += 1;
    detail = null;
    isLoadingDetail = false;
    endedWork = null;
    endedError = null;
    isLoadingEnded = false;
    const wantedEnded = projectId !== null && pendingEnded === projectId;
    showEnded = wantedEnded;
    pendingEnded = null;
    settings = null;
    settingsBase = null;
    typedFields = [];
    markChangedFor = null;
    settingsDrafts = {};
    settingsConflict = null;
    settingsError = '';
    settingsNotice = '';
    settingsRefreshError = null;
    onboarding = null;
    processUnits = [];
    processError = null;
    processLoading = true;
    setupProjectId = null;
    setupGeneration += 1;
    if (projectId) {
      void loadProjectPage(projectId);
      if (wantedEnded) void loadEndedWork(projectId, 1);
    }
  });

  $effect(() => {
    const projectId = requestedProjectId;
    if (!projectId || activeTab !== 'setup' || setupProjectId === projectId) return;
    void loadSetup(projectId);
  });

  // The setup tab that is left takes what was typed in it along, whichever way it was left (the
  // tab's own control after its question, an address, the browser's Back): the tab that is shown
  // holds nothing a later leave would ask about, and the setup opens on the stored values again.
  $effect(() => {
    if (activeTab === 'setup') return;
    untrack(dropSetupEdits);
  });

  /** Gives up what the operator typed on the setup tab and did not save. */
  function dropSetupEdits(): void {
    if (typedFields.length > 0) {
      typedFields = [];
      settingsConflict = null;
      if (settingsBase) settingsDrafts = draftsOf(settingsBase);
    }
    markChangedFor = null;
  }

  /**
   * Loads what the project page shows for one project.
   *
   * @param projectId the project
   */
  async function loadProjectPage(projectId: string): Promise<void> {
    const read = ++detailRead;
    isLoadingDetail = true;
    detailError = null;
    try {
      const loaded = await apiClient.getProjectDetail(projectId);
      if (read !== detailRead) return;
      detail = loaded;
    } catch (err: unknown) {
      if (read !== detailRead) return;
      // A read again of the project on screen that fails keeps what the last one brought: the
      // Setup tab's mark fields, with what the person typed in them, do not vanish for an event
      // that only asked to read again. The failure is said where the work is listed.
      if (detail?.project_id !== projectId) detail = null;
      detailError = errorCodeOf(err);
    } finally {
      if (read === detailRead) isLoadingDetail = false;
    }
  }

  /**
   * Loads the setup tab: the project's own values, the steps of its setup and its workflow units.
   *
   * @param projectId the project
   */
  async function loadSetup(projectId: string): Promise<void> {
    setupProjectId = projectId;
    const generation = ++setupGeneration;
    settingsLoading = true;
    settingsLoadError = null;
    settingsError = '';
    settingsRefreshError = null;
    onboardingError = null;
    isLoadingOnboarding = true;
    processLoading = true;
    const values = ++valuesRead;
    try {
      const loaded = await apiClient.getProjectSettings(projectId);
      if (generation === setupGeneration && values >= appliedValuesRead) {
        appliedValuesRead = values;
        takeValues(loaded);
      }
    } catch (err: unknown) {
      if (generation === setupGeneration && values >= appliedValuesRead) {
        settings = null;
        settingsLoadError = errorCodeOf(err);
      }
    } finally {
      if (generation === setupGeneration) settingsLoading = false;
    }
    try {
      const loaded = await apiClient.getProjectOnboarding(projectId);
      if (generation !== setupGeneration) return;
      onboarding = loaded;
    } catch (err: unknown) {
      if (generation !== setupGeneration) return;
      onboarding = null;
      onboardingError = errorCodeOf(err);
    } finally {
      if (generation === setupGeneration) isLoadingOnboarding = false;
    }
    try {
      const loadedUnits = await apiClient.getWorkflows(projectId);
      if (generation !== setupGeneration) return;
      processUnits = Array.isArray(loadedUnits) ? loadedUnits : [];
      processError = null;
    } catch (err: unknown) {
      if (generation !== setupGeneration) return;
      processUnits = [];
      processError = errorCodeOf(err);
    } finally {
      if (generation === setupGeneration) processLoading = false;
    }
  }

  /**
   * Opens the project page of one project.
   *
   * @param project the project
   */
  function openProject(project: EnrolledProject): void {
    pushRoute('project', { projectId: project.project_id });
  }

  /**
   * Opens one tab of the project page, from the list or from the page itself.
   *
   * @param projectId the project
   * @param tab the tab to show
   */
  function openProjectTab(projectId: string, tab: 'work' | 'setup'): void {
    if (requestedProjectId !== projectId) {
      // One address, tab included: a form that holds the leaving back keeps the page that stays
      // as it is, and on Leave the project opens on this tab. The page reads what the tab shows
      // once it is the project's.
      openAddress({ route: 'project', projectId, tab });
      return;
    }
    // The setup tab that holds a typed value or a changed mark asks before it is left, as a route
    // change does; on Leave the change of the tab is made again.
    if (activeTab === 'setup' && tab !== 'setup') {
      if (!passesLeaveGuards(() => openProjectTab(projectId, tab))) return;
    }
    selectObjectTab(tab);
    if (tab === 'setup' && settings === null) {
      void loadSetup(projectId);
    }
  }

  /**
   * Loads one page of the project's ended work.
   *
   * @param projectId the project
   * @param page the page to read, 1-based
   */
  async function loadEndedWork(projectId: string, page = 1): Promise<void> {
    const read = ++endedRead;
    isLoadingEnded = true;
    endedError = null;
    try {
      const loaded = await apiClient.getEndedWork(projectId, page);
      if (read !== endedRead) return;
      endedWork = loaded;
    } catch (err: unknown) {
      if (read !== endedRead) return;
      // The page that was read stays; the failure names the page to read again.
      endedFailedPage = page;
      endedError = errorCodeOf(err);
    } finally {
      if (read === endedRead) isLoadingEnded = false;
    }
  }

  /**
   * Turns the ended work one page, to the newer or to the older one.
   *
   * @param step `-1` for the newer page, `1` for the older one
   */
  function turnEndedPage(step: -1 | 1): void {
    if (!requestedProjectId || !endedWork) return;
    void loadEndedWork(requestedProjectId, endedWork.page + step);
  }

  /**
   * @param tab the chosen tab of the project page
   */
  function selectTab(tab: string): void {
    if (!requestedProjectId) return;
    openProjectTab(requestedProjectId, tab === 'setup' ? 'setup' : 'work');
  }

  async function handleToggleFavourite(project: EnrolledProject) {
    try {
      await apiClient.toggleFavourite(project.project_id, !project.is_favourite);
      await loadExplorer();
    } catch {
      actionError = $t('project.explorer.favourite_failed');
    }
  }

  async function handleStartOnboarding() {
    openProjectOnboarding();
  }

  /**
   * @param being the explorer's report of a being-added run
   * @returns the id the run is addressed by: its entry id, or its checkout where it names none
   */
  function onboardingRunId(being: BeingAddedProject): string {
    return (/\/entries\/([^/]+)\//.exec(being.continue_link ?? '')?.[1]) ?? being.checkout_path;
  }

  /**
   * Opens the run a being-added project waits at, on the project onboarding route.
   *
   * @param being the explorer's report of the run
   */
  function handleContinueOnboarding(being: BeingAddedProject) {
    openProjectOnboarding(onboardingRunId(being));
  }

  async function handleConfirmRelease() {
    if (!releaseTarget) return;
    isReleasing = true;
    releaseError = null;
    try {
      await apiClient.releaseProject(releaseTarget.project_id, releaseReason.trim() || undefined);
      closeRelease();
      releaseReason = '';
      await loadExplorer();
    } catch (err: unknown) {
      releaseError = actFailureText(err, $t('project.release.failed'));
    } finally {
      isReleasing = false;
    }
  }

  async function handleConfirmUnenrol() {
    if (!unenrolTarget) return;
    const target = unenrolTarget;
    isUnenrolling = true;
    unenrolError = null;
    try {
      await apiClient.unenrolProject(target.project_id);
      unenrolTarget = null;
      await loadExplorer();
      if (requestedProjectId === target.project_id) {
        // The project is gone from the list, and with it what its setup tab held: the leave the
        // act makes itself asks nothing.
        dropSetupEdits();
        await tick();
        navigateTo('projects');
      }
    } catch (err: unknown) {
      // The refusal's own code is what tells the two cases apart; it is never printed.
      if (errorCodeOf(err) === 'scope_active') {
        unenrolTarget = null;
        void openUnenrolRefused(target);
      } else {
        unenrolError = actFailureText(err, $t('project.release.unenrol_failed'));
      }
    } finally {
      isUnenrolling = false;
    }
  }

  /**
   * Opens the dialogue of an unenrolment that was refused while work runs, and reads that work.
   *
   * @param project the project that keeps its enrolment
   */
  async function openUnenrolRefused(project: EnrolledProject): Promise<void> {
    const opening = ++refusalOpening;
    unenrolRefused = project;
    refusedWork = null;
    try {
      const work = await apiClient.getProjectDetail(project.project_id);
      // The answer belongs to the opening that asked: one closed, or opened anew also for the same
      // project, takes none.
      if (opening === refusalOpening) refusedWork = work;
    } catch {
      // The dialogue stands without the list: its sentence and Release the project… are the way out.
    }
  }

  /** Closes the refusal of an unenrolment; an answer still on its way belongs to nothing. */
  function closeUnenrolRefused(): void {
    refusalOpening += 1;
    unenrolRefused = null;
  }

  /** Closes the question of a release; an answer still on its way belongs to nothing. */
  function closeRelease(): void {
    releaseOpening += 1;
    releaseTarget = null;
  }

  /** Leaves the refusal for the release of the same project, which ends the work that runs. */
  function releaseRefusedProject(): void {
    const project = unenrolRefused;
    const work = refusedWork;
    closeUnenrolRefused();
    if (project) askRelease(project, { seen: work });
  }

  /**
   * Opens the confirmation of an unenrolment.
   *
   * @param project the project to unenrol
   */
  function askUnenrol(project: EnrolledProject): void {
    questionOpener = document.activeElement as HTMLElement | null;
    // Another question opens: what an earlier dialogue still reads belongs to nothing.
    refusalOpening += 1;
    releaseOpening += 1;
    unenrolTarget = project;
    unenrolError = null;
  }

  /**
   * Opens the confirmation of a release.
   *
   * @param project the project to release
   * @param follows given where the release follows a refused unenrolment: the question stays the
   *   one its act opened, whether the refusal could read the running work (`seen`) or not; what
   *   it read is newer than the list's counts
   */
  function askRelease(
    project: EnrolledProject,
    follows?: { seen: ProjectDetailResponse | null },
  ): void {
    if (follows === undefined) questionOpener = document.activeElement as HTMLElement | null;
    const seen = follows?.seen ?? null;
    releaseRunning = seen
      ? runningOf(seen)
      : { plans: project.active_plans_count, epics: project.active_epics_count };
    releaseTarget = project;
    releaseReason = '';
    releaseError = null;
    void readReleaseWork(project);
  }

  /**
   * @param work the record of a project as it was just read
   * @returns the plans and epics that run in it
   */
  function runningOf(work: ProjectDetailResponse): { plans: number; epics: number } {
    return { plans: work.plans.length, epics: work.epics.length };
  }

  /**
   * Reads what a release ends beside the running work the list counts: the starts not finished.
   * The question stands without that line where the read fails.
   *
   * @param project the project to release
   */
  async function readReleaseWork(project: EnrolledProject): Promise<void> {
    const opening = ++releaseOpening;
    releaseWork = detail?.project_id === project.project_id ? detail : null;
    try {
      const work = await apiClient.getProjectDetail(project.project_id);
      // The answer belongs to the opening that asked: one closed, or opened anew also for the same
      // project, takes none.
      if (opening !== releaseOpening) return;
      releaseWork = work;
      // It is newer than the list's counts and than what a refusal read before it.
      releaseRunning = runningOf(work);
    } catch {
      // The lines the list's own counts give still stand.
    }
  }

  /**
   * Opens the confirmation of abandoning a project that is being added.
   *
   * @param being the run to abandon
   */
  function askAbandon(being: BeingAddedProject): void {
    abandonTarget = being;
    abandonError = null;
  }

  async function handleConfirmAbandon() {
    if (!abandonTarget) return;
    isAbandoning = true;
    abandonError = null;
    try {
      const link = abandonTarget.abandon_link || abandonTarget.checkout_path;
      await apiClient.abandonOnboarding(link);
      abandonTarget = null;
      await loadExplorer();
    } catch (err: unknown) {
      abandonError = actFailureText(err, $t('project.adding.abandon_failed'));
    } finally {
      isAbandoning = false;
    }
  }

  /**
   * Moves one favourite to another position and persists the operator's order.
   *
   * @param fromIndex the favourite's current index
   * @param toIndex the index it takes
   */
  function moveFavourite(fromIndex: number, toIndex: number): EnrolledProject | null {
    if (!explorer || isReordering) return null;
    if (fromIndex === toIndex || fromIndex < 0 || toIndex < 0) return null;
    const next = [...explorer.favourites];
    const [moved] = next.splice(fromIndex, 1);
    next.splice(toIndex, 0, moved);
    movedNotice = $t('project.explorer.moved', {
      project: moved.display_name,
      place: toIndex + 1,
      total: next.length,
    });
    void persistFavouriteOrder(next);
    return moved;
  }

  /**
   * Puts the focus back on the title of a favourite the keyboard moved: the list moves the row's
   * nodes, and a moved node loses the focus it held.
   *
   * @param projectId the favourite that was moved
   */
  async function focusFavourite(projectId: string): Promise<void> {
    await tick();
    const rows = favouriteList?.querySelectorAll<HTMLElement>('[data-favourite]') ?? [];
    const row = [...rows].find((candidate) => candidate.dataset.favourite === projectId);
    row?.querySelector<HTMLElement>('.row-link__title')?.focus();
  }

  /**
   * The keyboard route of the favourites' order: Alt with the arrow keys on the row moves it one
   * place, the route that replaces the arrow buttons (`project-explorer.adoc`, #marks).
   *
   * @param event the row's key event
   * @param index the favourite's index
   */
  function handleFavouriteKeydown(event: KeyboardEvent, index: number): void {
    if (!event.altKey || !explorer) return;
    // The route belongs to the row: the title link is the row's keyboard focus, so the keys work
    // there, while a key pressed in another control (the favourite toggle, Add a plan, the menu)
    // keeps its own meaning.
    const target = event.target as HTMLElement | null;
    const control = target?.closest('button, a, input, select, textarea') as HTMLElement | null;
    if (control !== null && !control.classList.contains('row-link__title')) return;
    const delta = event.key === 'ArrowUp' ? -1 : event.key === 'ArrowDown' ? 1 : 0;
    if (delta === 0) return;
    const neighbour = index + delta;
    if (neighbour < 0 || neighbour >= explorer.favourites.length) return;
    event.preventDefault();
    const moved = moveFavourite(index, neighbour);
    if (moved) void focusFavourite(moved.project_id);
  }

  /**
   * @param event the drag event
   * @param projectId the favourite being dragged
   */
  function startFavouriteDrag(event: DragEvent, projectId: string): void {
    dragId = projectId;
    event.dataTransfer?.setData('text/plain', projectId);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
    }
  }

  /**
   * Drops a favourite onto another, taking the dropped-on favourite's position.
   *
   * @param event the drop event
   * @param targetId the favourite it was dropped on
   */
  function dropFavourite(event: DragEvent, targetId: string): void {
    event.preventDefault();
    const sourceId = dragId ?? event.dataTransfer?.getData('text/plain') ?? '';
    dragId = null;
    if (!explorer || !sourceId || sourceId === targetId) return;
    const from = explorer.favourites.findIndex((project) => project.project_id === sourceId);
    const to = explorer.favourites.findIndex((project) => project.project_id === targetId);
    if (from < 0 || to < 0) return;
    moveFavourite(from, to);
  }

  /**
   * Writes the new order, and restores the old one when the runtime refuses it.
   *
   * @param next the favourites in their new order
   */
  async function persistFavouriteOrder(next: EnrolledProject[]): Promise<void> {
    if (!explorer) return;
    const previous = explorer;
    explorer = { ...explorer, favourites: next };
    isReordering = true;
    reorderError = '';
    try {
      await apiClient.reorderFavouriteProjects(next.map((project) => project.project_id));
    } catch {
      explorer = previous;
      // The favourite is back at its old place: the place announced for it is no longer true.
      movedNotice = '';
      reorderError = $t('project.explorer.reorder_failed');
    } finally {
      isReordering = false;
    }
  }

  /**
   * Saves one value against the revision the setup tab was opened with.
   *
   * @param value the aspect being saved
   */
  async function saveSetting(value: ProjectSettingsValue): Promise<void> {
    if (!settings || !requestedProjectId) return;
    await applyProjectSetting(
      value.aspect,
      settingsDrafts[value.aspect] ?? '',
      settings.revision,
    );
  }

  /**
   * Applies one value, and opens the conflict card instead of overwriting a value that changed in
   * another client.
   *
   * @param aspect the value's aspect
   * @param wanted this browser's choice
   * @param revision the revision the change is sent against
   */
  async function applyProjectSetting(
    aspect: string,
    wanted: string,
    revision: number,
  ): Promise<void> {
    const projectId = requestedProjectId;
    if (!projectId) return;
    const generation = pageGeneration;
    const saving = { projectId, aspect };
    savingValues = [...savingValues, saving];
    settingsError = '';
    settingsNotice = '';
    settingsRefreshError = null;
    settingsConflict = null;
    try {
      const result = await apiClient.saveProjectSettings(projectId, aspect, wanted, revision);
      // A write that lands after the operator left the project never touches the new project's panel.
      if (generation !== pageGeneration) return;
      if (result.conflict) {
        settingsConflict = {
          aspect,
          currentValue: result.current_value ?? '',
          wantedValue: wanted,
          revision: result.revision,
        };
        return;
      }
      if (!result.applied) {
        settingsError = $t('project.settings.update_failed');
        return;
      }
      settingsNotice = $t('project.settings.saved');
      // The field was held still while the act ran: what it holds is what was saved.
      settle(aspect);
      await readValuesAgain(projectId);
    } catch {
      if (generation === pageGeneration) settingsError = $t('project.settings.update_failed');
    } finally {
      savingValues = savingValues.filter((busy) => busy !== saving);
    }
  }

  /** Applies this browser's choice again, on the revision the other client left behind. */
  async function applyConflictAgain(): Promise<void> {
    if (!settingsConflict) return;
    const { aspect, wantedValue, revision } = settingsConflict;
    settingsConflict = null;
    await applyProjectSetting(aspect, wantedValue, revision);
  }

  /** Keeps the other client's value and closes the card, without writing anything. */
  async function keepCurrentValue(): Promise<void> {
    const aspect = settingsConflict?.aspect ?? null;
    settingsConflict = null;
    if (aspect !== null) settle(aspect);
    if (requestedProjectId) {
      await readValuesAgain(requestedProjectId);
    }
  }

  /**
   * Notes that a value was settled: its field is typed no longer and takes the stored value at
   * the next read that succeeds, also the one of _Try again_.
   *
   * @param aspect the value that was saved or given up
   */
  function settle(aspect: string): void {
    typedFields = typedFields.filter((typed) => typed !== aspect);
  }

  /**
   * Reads the project's values again after one of them was settled, in place: the rows stay, and
   * only the fields that are not typed take what is stored. A failure of this read is a read's,
   * never the write's.
   *
   * @param projectId the project
   */
  async function readValuesAgain(projectId: string): Promise<void> {
    const generation = pageGeneration;
    const read = ++valuesRead;
    try {
      const refreshed = await apiClient.getProjectSettings(projectId);
      // An answer of a read asked before a later one never puts an older value back.
      if (generation !== pageGeneration || read < appliedValuesRead) return;
      appliedValuesRead = read;
      takeValues(refreshed);
    } catch {
      if (generation === pageGeneration && read >= appliedValuesRead) {
        settingsRefreshError = $t('project.settings.refresh_failed');
      }
    }
  }

  /**
   * The fields' texts for a record of values that was just read. A field the operator changed and
   * has not saved keeps its text: each row has its own _Save_, so several open changes are the
   * ordinary case, and settling one value never discards the others.
   *
   * A field is the operator's from its first input on, whatever its text: typed back to the value
   * it was read with, it is still what the operator chose, and a value another client gave
   * meanwhile does not replace it. A settled value's field takes the stored value whatever it held.
   *
   * @param loaded the record as it was read
   * @returns the text of each field
   */
  function draftsOf(loaded: ProjectSettingsRecord): Record<string, string> {
    const drafts: Record<string, string> = {};
    for (const value of loaded.values) {
      const typed = typedFields.includes(value.aspect) ? settingsDrafts[value.aspect] : undefined;
      drafts[value.aspect] = typed ?? value.value ?? '';
    }
    return drafts;
  }

  /**
   * Takes a record of values that was just read: the typed fields keep their text, every other
   * field takes what is stored.
   *
   * @param loaded the record as it was read
   */
  function takeValues(loaded: ProjectSettingsRecord): void {
    settingsDrafts = draftsOf(loaded);
    settings = loaded;
    settingsBase = loaded;
  }

  /**
   * Notes what the operator put into a value's field. Into a settled value whose read failed it is
   * a new edit, kept like any other.
   *
   * @param aspect the value
   * @param text the field's text
   */
  function typeValue(aspect: string, text: string): void {
    // A field whose conflict stands is held still: no act on the card replaces what was typed.
    if (settingsConflict?.aspect === aspect) return;
    if (!typedFields.includes(aspect)) typedFields = [...typedFields, aspect];
    settingsDrafts = { ...settingsDrafts, [aspect]: text };
  }

  /**
   * @param aspect a value of the project the page shows
   * @returns whether a save of that value of that project is under way
   */
  function isSaving(aspect: string): boolean {
    return savingValues.some(
      (busy) => busy.projectId === requestedProjectId && busy.aspect === aspect,
    );
  }

  /**
   * @param projectId the project whose mark the editor shows
   * @returns what the editor reports its changed state to: the answer of a save that arrives
   *   after another project took the page says nothing about that project's mark
   */
  function markChangeOf(projectId: string): (changed: boolean) => void {
    return (changed) => {
      if (changed) {
        markChangedFor = projectId;
      } else if (markChangedFor === projectId) {
        markChangedFor = null;
      }
    };
  }

  /**
   * @param timeStr the instant the runtime sends
   * @returns its age in the unit that age has (`9 d ago`), or `since 14:02` for a moment of today
   */
  function formatRelative(timeStr?: string | null): string {
    return formatTime(timeStr, 'relative', $currentLocale);
  }

  /**
   * @param timeStr the instant the runtime sends
   * @returns the moment itself, for the row's hover advisory
   */
  function formatMoment(timeStr?: string | null): string {
    return formatTime(timeStr, 'short', $currentLocale);
  }

  /**
   * The readiness word, through the shared display vocabulary: `setup_needs` is the state the design
   * draws as `setup open`.
   *
   * @param project the project
   * @returns the word of its state
   */
  function readinessWord(project: EnrolledProject): string {
    const value = project.readiness === 'setup_needs' ? 'setup_open' : project.readiness;
    return displayState('project', value, $t);
  }

  /**
   * @param project the project
   * @returns the tone the readiness dot takes
   */
  function readinessTone(project: EnrolledProject): 'success' | 'attention' | 'neutral' {
    if (project.readiness === 'ready') return 'success';
    if (project.readiness === 'setup_needs') return 'attention';
    return 'neutral';
  }

  /**
   * @param project the project
   * @returns the state key of the project's acts table
   */
  function projectState(project: EnrolledProject): string {
    if (project.readiness === 'setup_needs') return 'setup_needs';
    if (project.readiness === 'released') return 'released';
    return 'ready';
  }

  /**
   * The acts of one project's state, with the catalogue words resolved.
   *
   * @param project the project
   * @returns its acts, the most important first
   */
  function projectActs(project: EnrolledProject): ActSpec[] {
    return actsFor('project', projectState(project));
  }

  /**
   * The reason an _Add a plan_ act is disabled on a project that is not ready, from the catalogue.
   *
   * @param project the project
   * @returns the advisory, or `undefined` when the act can run
   */
  function addPlanReason(project: EnrolledProject): string | undefined {
    if (project.readiness === 'ready') return undefined;
    return $t('project.action.disabled_not_ready', {
      project: project.display_name,
      need: $t('overview.needs.setup'),
    });
  }

  /**
   * Runs one act of the project's table.
   *
   * @param project the project
   * @param act the act chosen
   */
  function runProjectAct(project: EnrolledProject, act: string): void {
    switch (act) {
      case 'add_plan':
        openStartWork(project.project_id, 'plan');
        return;
      case 'add_epic':
        openStartWork(project.project_id, 'epic');
        return;
      case 'open_running_work':
        openProjectTab(project.project_id, 'work');
        return;
      case 'continue_setup':
      case 'enrol_again':
        openProjectOnboarding(null, project.project_id);
        return;
      case 'setup':
        openProjectTab(project.project_id, 'setup');
        return;
      case 'ended_work':
        openEnded(project);
        return;
      case 'release':
        askRelease(project);
        return;
      case 'unenrol':
        askUnenrol(project);
        return;
      default:
        return;
    }
  }

  /**
   * Opens the ended work of the project on its page.
   *
   * @param project the project
   */
  function openEnded(project: EnrolledProject): void {
    if (requestedProjectId !== project.project_id) {
      // The page's own effect opens the project; the intent that it shows the ended work travels
      // with it, so the deferred reset cannot close the section the operator asked for.
      pendingEnded = project.project_id;
      openProjectTab(project.project_id, 'work');
      return;
    }
    showEnded = true;
    void loadEndedWork(project.project_id, 1);
  }

  /**
   * The row menu's entries: the state's acts without the one visible act a row draws itself and
   * without the one a click on the row already takes. The two destructive acts stay in this menu,
   * behind the confirmation the view opens for them.
   *
   * @param project the project
   * @returns the menu's items
   */
  function rowMenuItems(project: EnrolledProject) {
    return projectActs(project)
      .filter((act) => act.id !== 'add_plan')
      .map((act) => {
        const notReady = project.readiness !== 'ready';
        const gate = notReady && (act.id === 'add_plan' || act.id === 'add_epic');
        return {
          id: act.id,
          label: $t(act.labelKey),
          advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
          destructive: act.destructive === true,
          disabled: gate || act.disabled,
          disabledReason: gate ? addPlanReason(project) : act.disabledReason,
          onclick: () => runProjectAct(project, act.id),
        };
      });
  }

  /**
   * Handles a click on a project row: the whole row opens the project page, except a control of its
   * own (the favourite toggle, _Add a plan_, the row menu), which stays its own target.
   *
   * @param event the click
   * @param project the project the row stands for
   */
  function onRowClick(event: MouseEvent, project: EnrolledProject): void {
    if (!opensRow(event)) return;
    event.preventDefault();
    openProject(project);
  }

  /**
   * @param event a click inside a row
   * @returns whether the click opens the row's object: a plain click that is not on a control of
   *   the row's own (a button, a menu, another link)
   */
  function opensRow(event: MouseEvent): boolean {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return false;
    }
    const target = event.target as HTMLElement | null;
    if (target?.closest('button') !== null) return false;
    if (target?.closest('[role="menu"]') !== null) return false;
    const anchor = target?.closest('a');
    return anchor === null || anchor === undefined || anchor.classList.contains('row-link__title');
  }

  /**
   * Handles a click on a row of ended work: the row opens the plan or the epic as it ended.
   *
   * @param event the click
   * @param item the ended plan or epic the row stands for
   */
  function onEndedRowClick(event: MouseEvent, item: EndedWorkPage['items'][number]): void {
    if (!opensRow(event)) return;
    event.preventDefault();
    openEndedItem(item);
  }

  /**
   * @param project the project
   * @returns the label of its row menu
   */
  function rowMenuLabel(project: EnrolledProject): string {
    return $t('project.action.more_for', { project: project.display_name });
  }

  /**
   * The acts the head of the project page offers, in their order. _Setup_ is not among them: its
   * tab stands right below the head. _Ended work_ of a released project is offered there only
   * while the work tab, which carries the same act under its list, is not the one shown.
   *
   * @param project the project
   * @returns the ids of the acts, the most important first
   */
  function pageActOrder(project: EnrolledProject): string[] {
    if (project.readiness === 'released') {
      return activeTab === 'work' ? ['enrol_again', 'unenrol'] : ['enrol_again', 'ended_work', 'unenrol'];
    }
    if (project.readiness === 'setup_needs') {
      return ['continue_setup', 'add_plan', 'add_epic', 'release', 'unenrol'];
    }
    return ['add_plan', 'add_epic', 'release', 'unenrol'];
  }

  /**
   * The acts of the project page's head as the `ActionBar` draws them: one primary, the secondary
   * acts beside it, and everything else — the two destructive acts included — in the overflow.
   *
   * @param project the project
   * @returns the bar's acts, the most important first
   */
  function pageActs(project: EnrolledProject): ActionBarAct[] {
    const order = pageActOrder(project);
    const byId = new Map(projectActs(project).map((act) => [act.id, act]));
    const acts: ActionBarAct[] = [];
    order.forEach((id, index) => {
      const act = byId.get(id);
      if (!act) return;
      const role: ActionBarAct['role'] =
        index === 0 ? 'primary' : index <= 2 ? 'secondary' : 'overflow';
      const notReady = project.readiness !== 'ready';
      const gate = notReady && (id === 'add_plan' || id === 'add_epic');
      acts.push({
        id: act.id,
        label: $t(act.labelKey),
        advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
        role,
        destructive: act.destructive,
        disabled: gate || act.disabled,
        disabledReason: gate ? addPlanReason(project) : act.disabledReason,
      });
    });
    return acts;
  }

  /**
   * @param item an ended plan or epic
   * @returns the id it is opened by, or `null` for a record that names none
   */
  function endedItemId(item: EndedWorkPage['items'][number]): string | null {
    return item.id ?? item.item_id ?? null;
  }

  /**
   * @param item an ended plan or epic
   * @returns the address its row opens, or an empty one for a record without an id: its row is
   *   then text, never a link that leads nowhere
   */
  function endedItemHref(item: EndedWorkPage['items'][number]): string {
    const id = endedItemId(item);
    if (!id) return '';
    return item.kind === 'epic' ? `/epics/${id}` : `/plans/${id}`;
  }

  /**
   * The menu of a project that is being added: the run where it stopped, and abandoning it behind
   * its confirmation (`project-explorer.adoc`, #project-row).
   *
   * @param being the run
   * @returns the menu's items
   */
  function beingAddedMenuItems(being: BeingAddedProject) {
    return [
      {
        id: 'continue',
        label: $t('project.adding.continue'),
        onclick: () => handleContinueOnboarding(being),
      },
      {
        id: 'abandon',
        label: $t('project.adding.offer_abandon'),
        destructive: true,
        onclick: () => askAbandon(being),
      },
    ];
  }

  /**
   * Opens an ended plan or epic of the project.
   *
   * @param item the ended work row
   */
  function openEndedItem(item: EndedWorkPage['items'][number]): void {
    const id = endedItemId(item);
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
   * @param project the enrolled project
   * @returns the reason key for ReasonBadge
   */
  function projectNeedsReason(project: EnrolledProject): string {
    if (project.readiness !== 'ready') return 'setup';
    // The wire names the count of what waits, never a kind: a ready project with a waiting item is
    // shown with the generic decision reason rather than a field no record carries.
    return 'decision';
  }

  /**
   * @param step the step of the project's setup
   * @returns its status word
   */
  function stepStatus(step: { status?: string | null }): string {
    const status = step.status ?? '';
    if (status === 'done') return $t('project.onboarding.step_done');
    if (status === 'waiting') return $t('project.onboarding.step_waiting');
    if (status === 'needs_repair') return $t('project.onboarding.step_waiting');
    return $t('project.onboarding.step_current');
  }

  onMount(() =>
    registerShortcut({
      id: 'lens.create',
      scope: 'lens',
      keys: 'c',
      labelKey: 'shortcuts.action.create',
      handler: () => {
        handleStartOnboarding();
      },
    }),
  );
</script>

{#snippet projectRow(project: EnrolledProject, index: number, draggable: boolean)}
  <!-- The row's own keyboard route is its RowLink anchor; the wrapper only carries the drag and the
       favourite order's Alt-with-arrows route, so it is a presentation box, never a control. -->
  <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
  <div
    class="project-row"
    role="presentation"
    class:project-row--draggable={draggable}
    draggable={draggable ? 'true' : undefined}
    ondragstart={draggable ? (event) => startFavouriteDrag(event, project.project_id) : undefined}
    ondragover={draggable ? (event) => event.preventDefault() : undefined}
    ondrop={draggable ? (event) => dropFavourite(event, project.project_id) : undefined}
    onkeydown={draggable ? (event) => handleFavouriteKeydown(event, index) : undefined}
    onclick={(event) => onRowClick(event, project)}
    data-testid="project-row-{project.project_id}"
  >
    <RowLink
      href={`/projects/${project.project_id}`}
      title={project.display_name}
      current={project.project_id === requestedProjectId}
    >
      {#snippet kind()}
        <SubjectMark kind="project" mark={project.mark} decorative />
      {/snippet}
      {#snippet tags()}
        {@const work = runningWorkText(project.active_plans_count, project.active_epics_count, $t)}
        {#if work}
          <span class="project-counts text-xs text-secondary">{work}</span>
        {/if}
        {#if project.last_active}
          <span class="project-last-active text-xs text-muted" title={formatMoment(project.last_active)}
            >{formatRelative(project.last_active)}</span
          >
        {/if}
        {#if project.needs_operator_count > 0}
          <ReasonBadge reason={projectNeedsReason(project)} count={project.needs_operator_count} />
        {/if}
        <StatusLabel tone={readinessTone(project)} label={readinessWord(project)} fixed />
      {/snippet}
      {#snippet acts()}
        <Toggle
          pressed={project.is_favourite}
          label={project.is_favourite
            ? $t('project.action.unfavourite')
            : $t('project.action.favourite')}
          icon="act.favourite"
          pressedIcon="act.favourite-on"
          onToggle={() => handleToggleFavourite(project)}
          data-testid="star-btn-{project.project_id}"
        />
        <!-- The one visible act stands in a slot as wide as the wider of its two labels, in every
             row: the label a row does not show lies under its act as a measure, unseen and no
             control. So the state dots before the acts stand in one column in either language. -->
        <span class="project-row__act">
          {#if project.readiness === 'released'}
            <!-- A released project takes no plan: its one visible act is the one that moves it on. -->
            <Button
              variant="secondary"
              size="sm"
              on:click={() => runProjectAct(project, 'enrol_again')}
              data-testid="enrol-again-{project.project_id}"
            >
              {$t('project.action.enrol_again')}
            </Button>
          {:else}
            <Button
              variant="secondary"
              size="sm"
              disabled={project.readiness !== 'ready'}
              showReason={false}
              disabledReason={addPlanReason(project)}
              on:click={() => runProjectAct(project, 'add_plan')}
              data-testid="add-plan-{project.project_id}"
            >
              {$t('project.action.add_plan')}
            </Button>
          {/if}
          <span class="project-row__act-measure" aria-hidden="true" inert>
            <Button variant="secondary" size="sm" tabindex={-1}>
              {project.readiness === 'released'
                ? $t('project.action.add_plan')
                : $t('project.action.enrol_again')}
            </Button>
          </span>
        </span>
        <RowMenu
          items={rowMenuItems(project)}
          label={rowMenuLabel(project)}
          advisory={$t('web.common.more.title')}
          confirmDestructive={false}
          data-testid="row-menu-{project.project_id}"
        />
      {/snippet}
      {#snippet detail()}
        {#if project.display_name !== project.project_id}
          <span class="mono project-id">{project.project_id}</span>
        {/if}
        {#if project.remote_url}
          <span class="project-remote">{project.remote_url}</span>
        {/if}
      {/snippet}
    </RowLink>
  </div>
{/snippet}

{#snippet workRows(work: ProjectDetailResponse, projectMark: IdentityMarkRecord | null)}
  {#each work.epics as epic (epic.epic_id)}
    <li>
      <RowLink href={`/epics/${epic.epic_id}`} title={epic.title}>
        {#snippet kind()}<SubjectMark kind="epic" mark={epic.mark} {projectMark} decorative />{/snippet}
        {#snippet tags()}
          {#if (epic.needs_operator_count ?? 0) > 0}
            <ReasonBadge
              reason={epic.needs_operator_kind || 'decision'}
              count={epic.needs_operator_count ?? 1}
            />
          {/if}
          <span class="text-xs text-secondary"
            >{$t('project.explorer.plans_count', {
              count: runningPlanCount(epicPlans(epic, work.plans, work.epics)),
            })}</span
          >
        {/snippet}
      </RowLink>
    </li>
  {/each}
  {#each work.plans as plan (plan.plan_id)}
    <li>
      <RowLink href={`/plans/${plan.plan_id}`} title={plan.title}>
        {#snippet kind()}<KindMark kind="plan" wordHidden />{/snippet}
        {#snippet tags()}
          {#if (plan.needs_operator_count ?? 0) > 0}
            <ReasonBadge
              reason={plan.needs_operator_kind || 'decision'}
              count={plan.needs_operator_count ?? 1}
            />
          {/if}
          <StatusLabel
            tone={stateTone(plan.phase_state)}
            label={displayState('plan', plan.phase_state, $t)}
            fixed
          />
        {/snippet}
      </RowLink>
    </li>
  {/each}
{/snippet}

<div class="project-explorer" data-testid="project-explorer-view">
  <TriagePage
    levels={lensLevels}
    label={$t('project.explorer.title')}
    column={listColumn}
    object={requestedProjectId === null ? undefined : objectColumn}
  />
</div>

{#snippet listColumn()}
  {@render listPane()}
{/snippet}

{#snippet objectColumn()}
  {@render detailPane()}
{/snippet}

{#snippet listPane()}
    <section
      class="projects-list"
      class:projects-list--bounded={requestedProjectId !== null}
      aria-labelledby="projects-list-title"
    >
      <header class="explorer-header">
        <div class="explorer-header__title-row">
          <h1 class="explorer-title" id="projects-list-title">{$t('project.explorer.title')}</h1>
          {#if !isEmptyList}
            <Button
              variant="primary"
              shortcut="lens.create"
              on:click={handleStartOnboarding}
              data-testid="add-project-btn"
            >
              + {$t('project.explorer.add')}
            </Button>
          {/if}
        </div>

        {#if !isEmptyList}
          <div class="explorer-controls">
            <FilterInput
              value={filter}
              label={$t('common.filter.label', { what: $t('project.explorer.title') })}
              placeholder={$t('project.explorer.filter')}
              testid="project-filter-input"
              onchange={setFilter}
            />

            <div class="explorer-sort">
              <label for="sort-select" class="sort-label">{$t('project.explorer.sort_label')}</label>
              <SelectField
                id="sort-select"
                ariaLabel={$t('project.explorer.sort_label')}
                options={[
                  { value: 'name', label: $t('project.explorer.by_name') },
                  { value: 'most_used', label: $t('project.explorer.most_used') },
                ]}
                value={sortBy}
                onchange={setSort}
                testid="project-sort-select"
              />
            </div>
          </div>
        {/if}
      </header>

      {#if isLoading && !explorer}
        <div class="explorer-loading" role="status">
          <Skeleton shape="card" rows={3} label={$t('project.explorer.loading')} />
        </div>
      {:else if errorMessage !== null && !explorer}
        <div class="alert alert--danger" data-testid="explorer-error">
          <ErrorState
            code={errorMessage}
            actionLabel={$t('common.action.retry')}
            onAct={loadExplorer}
            titleLevel={2}
            announce={explorer !== null}
          />
        </div>
      {:else if explorer}
        {#if errorMessage !== null}
          <!-- A refresh that failed leaves the rows the operator already has; the error stands beside
               them with its retry, never in place of the list. -->
          <div class="alert alert--danger" role="alert" data-testid="explorer-refresh-error">
            <ErrorState
              code={errorMessage}
              actionLabel={$t('common.action.retry')}
              onAct={loadExplorer}
              titleLevel={2}
              announce={true}
            />
          </div>
        {/if}
        {#if actionError}
          <div class="alert alert--danger" role="alert" data-testid="explorer-action-error">
            {actionError}
          </div>
        {/if}
        {#if reorderError}
          <div class="alert alert--danger" role="alert" data-testid="reorder-error">
            {reorderError}
          </div>
        {/if}
        <!-- The new place of a favourite the operator moved, said once to a screen reader. -->
        <p class="sr-only" role="status" aria-live="polite" data-testid="favourite-moved">{movedNotice}</p>

        {#if explorer.all_projects.length === 0 && explorer.being_added.length === 0}
          <div class="empty-state" data-testid="empty-projects-state">
            <p class="empty-state__text">
              {$t('web.project.explorer.empty', { act: $t('project.explorer.add') })}
            </p>
            <Button variant="primary" shortcut="lens.create" on:click={handleStartOnboarding}>
              + {$t('project.explorer.add')}
            </Button>
          </div>
        {:else if filter.trim().length > 0}
          <section class="explorer-section" data-testid="section-filtered-matches">
            <h2 class="section-title">
              {$t('project.explorer.matches', {
                filter: filter.trim(),
                count: filteredProjects.length,
              })}
            </h2>
            {#if filteredProjects.length === 0}
              <p class="text-muted">
                {$t('project.explorer.no_matches', { filter: filter.trim() })}
              </p>
            {:else}
              <ul class="project-rows">
                {#each filteredProjects as project (project.project_id)}
                  <li>{@render projectRow(project, -1, false)}</li>
                {/each}
              </ul>
            {/if}
          </section>
        {:else}
          {#if explorer.favourites.length > 0}
            <section class="explorer-section" data-testid="section-favourites">
              <h2 class="section-title">
                <Icon name="act.favourite-on" size={16} />
                {$t('project.explorer.favourites')}
                <span class="section-hint">{$t('project.explorer.reorder_hint')}</span>
              </h2>
              <ul class="project-rows" data-testid="favourite-rows" bind:this={favouriteList}>
                {#each explorer.favourites as project, index (project.project_id)}
                  <li data-favourite-index={index} data-favourite={project.project_id}>
                    {@render projectRow(project, index, true)}
                  </li>
                {/each}
              </ul>
            </section>
          {/if}

          {#if explorer.recent.length > 0}
            <section class="explorer-section" data-testid="section-recent">
              <h2 class="section-title">{$t('project.explorer.recent')}</h2>
              <ul class="project-rows">
                {#each explorer.recent as project (project.project_id)}
                  <li>{@render projectRow(project, -1, false)}</li>
                {/each}
              </ul>
            </section>
          {/if}

          {#if explorer.being_added.length > 0}
            <section class="explorer-section" data-testid="section-being-added">
              <h2 class="section-title">{$t('project.adding.title')}</h2>
              <ul class="project-rows">
                {#each explorer.being_added as being (being.checkout_path)}
                  <li class="being-added-row" data-testid="being-added-row">
                    <!-- The row's keyboard route is the RowLink anchor; this wrapper only carries the
                         pointer target, so it is a presentation box, never a control. -->
                    <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
                    <div
                      class="being-added-row__inner"
                      role="presentation"
                      onclick={(event) => {
                        const target = event.target as HTMLElement | null;
                        if (target?.closest('button') !== null) return;
                        if (target?.closest('[role="menu"]') !== null) return;
                        const anchor = target?.closest('a');
                        if (anchor !== null && !anchor.classList.contains('row-link__title')) return;
                        event.preventDefault();
                        handleContinueOnboarding(being);
                      }}
                    >
                      <RowLink
                        href={pathForRoute('project-onboarding', {
                          onboardingId: onboardingRunId(being),
                        }) ?? '/projects/onboarding'}
                        title={being.checkout_path}
                      >
                      {#snippet tags()}
                        <span class="being-added-step text-sm">
                          {$t('project.adding.step', {
                            step: being.step_number,
                            total: being.total_steps,
                            name: projectStepLabelOfName(being.current_step, $t, hasMessage),
                          })}
                        </span>
                      {/snippet}
                      {#snippet acts()}
                        <RowMenu
                          items={beingAddedMenuItems(being)}
                          label={$t('project.action.more_for', { project: being.checkout_path })}
                          advisory={$t('web.common.more.title')}
                          confirmDestructive={false}
                          data-testid="being-added-menu"
                        />
                      {/snippet}
                    </RowLink>
                    </div>
                  </li>
                {/each}
              </ul>
            </section>
          {/if}

          {#if explorer.all_projects.length > 0}
            <section class="explorer-section" data-testid="section-all-projects">
              <h2 class="section-title">
                {$t('project.explorer.all')}{sortBy === 'name'
                  ? ` (${$t('project.explorer.by_name')})`
                  : ''}
              </h2>
              <ul class="project-rows">
                {#each sortedAllProjects as project (project.project_id)}
                  <li>{@render projectRow(project, -1, false)}</li>
                {/each}
              </ul>
            </section>
          {/if}
        {/if}
      {/if}
    </section>
{/snippet}

{#snippet detailPane()}
    {#if requestedProjectId && !selectedProject}
      <section class="project-page" data-testid="project-page-pending">
        {#if isLoading && !explorer}
          <Skeleton shape="card" rows={3} label={$t('project.page.loading')} />
        {:else if errorMessage !== null}
          <div class="alert alert--danger">
            <ErrorState
              code={errorMessage}
              actionLabel={$t('common.action.retry')}
              onAct={loadExplorer}
              titleLevel={2}
            />
          </div>
        {:else}
          <!-- The list loaded and does not hold the id: the address is mistyped or stale, which is
               the error pattern's own state — the code is the client's, folded under Details. -->
          <div data-testid="project-page-not-found">
            <ErrorState
              code="project_not_found"
              actionLabel={$t('project.page.back')}
              onAct={() => navigateTo('projects')}
              titleLevel={2}
            />
          </div>
        {/if}
      </section>
    {:else if selectedProject}
      <section class="project-page" aria-labelledby="project-page-title" data-testid="project-page">
        <header class="project-page__head">
          <div class="project-page__back">
            <Button
              variant="ghost"
              size="sm"
              on:click={() => navigateTo('projects')}
              data-testid="project-page-back"
            >
              ← {$t('project.page.back')}
            </Button>
          </div>
          <div class="project-page__identity">
            <!-- The mark, the name and the star are one piece: the name wraps inside it, so the
                 star never falls onto a line of its own. -->
            <div class="project-page__name-line">
              <SubjectMark
                kind="project"
                mark={selectedProjectMark}
                size={24}
                decorative
                wordHidden={false}
              />
              <div class="project-page__names">
                <h1 class="project-page__title" id="project-page-title">
                  {selectedProject.display_name}
                </h1>
                {#if selectedProject.display_name !== selectedProject.project_id}
                  <span class="mono project-id">{selectedProject.project_id}</span>
                {/if}
              </div>
              <Toggle
                pressed={selectedProject.is_favourite}
                label={selectedProject.is_favourite
                  ? $t('project.action.unfavourite')
                  : $t('project.action.favourite')}
                icon="act.favourite"
                pressedIcon="act.favourite-on"
                onToggle={() => handleToggleFavourite(selectedProject)}
                data-testid="project-page-favourite"
              />
            </div>
            <StatusLabel
              tone={readinessTone(selectedProject)}
              label={readinessWord(selectedProject)}
            />
            {#if selectedProject.needs_operator_count > 0}
              <ReasonBadge
                reason={projectNeedsReason(selectedProject)}
                count={selectedProject.needs_operator_count}
              />
            {/if}
          </div>
          <div class="project-page__acts" data-testid="project-page-acts">
            <ActionBar
              acts={pageActs(selectedProject)}
              onAct={(id) => runProjectAct(selectedProject, id)}
            />
          </div>
        </header>

        <!-- Only the shown tab has its panel in the document, so only it names one. -->
        <Tabs
          tabs={[
            {
              id: 'work',
              label: $t('project.page.work'),
              tabId: 'project-tab-work',
              panelId: activeTab === 'work' ? 'project-panel-work' : undefined,
            },
            {
              id: 'setup',
              label: $t('project.page.setup'),
              tabId: 'project-tab-setup',
              panelId: activeTab === 'setup' ? 'project-panel-setup' : undefined,
            },
          ]}
          active={activeTab}
          label={selectedProject.display_name}
          onSelect={selectTab}
        />

        <div class="project-page__body">
        <!-- A read again keeps what is on screen and says here, quietly, that it reads. The line is
             always in the document and outside the panel that is busy meanwhile, so that it is heard,
             and it keeps the height of its line while it is empty, so it moves no row. -->
        <p class="page-refreshing" role="status" data-testid="project-page-refreshing">{refreshingText}</p>
        {#if activeTab === 'work'}
          <section
            class="project-page__panel"
            role="tabpanel"
            id="project-panel-work"
            aria-labelledby="project-tab-work"
            aria-busy={isLoadingDetail}
            data-testid="project-page-work"
          >
            {#if isLoadingDetail && !shownDetail}
              <Skeleton shape="card" rows={3} label={$t('project.page.loading')} />
            {:else if detailError !== null && !shownDetail}
              <div class="alert alert--danger">
                <ErrorState
                  code={detailError}
                  params={failureParams}
                  actionLabel={$t('common.action.retry')}
                  onAct={() => requestedProjectId && loadProjectPage(requestedProjectId)}
                  titleLevel={2}
                />
              </div>
            {:else if detail}
              {#if detailError !== null}
                <!-- A read again that failed leaves the rows the operator has; the failure stands
                     beside them with the act that reads once more. -->
                <div class="alert alert--danger" data-testid="project-page-refresh-error">
                  <ErrorState
                    code={detailError}
                    params={failureParams}
                    actionLabel={$t('common.action.retry')}
                    onAct={() => requestedProjectId && loadProjectPage(requestedProjectId)}
                    titleLevel={2}
                    announce={true}
                  />
                </div>
              {/if}
              <h2 class="section-title">{$t('project.action.running_work')}</h2>
              {#if detail.epics.length === 0 && detail.plans.length === 0}
                <p class="text-muted" data-testid="project-page-no-work">
                  {$t('project.page.no_work')}
                </p>
              {:else}
                <ul class="project-rows">
                  {@render workRows(detail, selectedProjectMark)}
                </ul>
              {/if}

              <div class="project-page__ended-toggle">
                <Button
                  variant="secondary"
                  size="sm"
                  on:click={() => {
                    showEnded = !showEnded;
                    if (showEnded && requestedProjectId && endedWork === null) {
                      void loadEndedWork(requestedProjectId);
                    }
                  }}
                  data-testid="project-ended-toggle"
                >
                  {$t('project.action.ended_work')}
                </Button>
              </div>

              {#if showEnded}
                {#if isLoadingEnded && !endedWork}
                  <Skeleton shape="card" rows={2} label={$t('project.page.loading')} />
                {:else}
                  {#if endedError !== null}
                    <div class="alert alert--danger" data-testid="project-ended-error">
                      <ErrorState
                        code={endedError}
                        params={failureParams}
                        actionLabel={$t('common.action.retry')}
                        onAct={() =>
                          requestedProjectId && loadEndedWork(requestedProjectId, endedFailedPage)}
                        titleLevel={2}
                        announce={endedWork !== null}
                      />
                    </div>
                  {/if}
                  {#if endedWork}
                  {#if endedWork.items.length === 0}
                    <p class="text-muted" data-testid="project-page-no-ended">
                      {$t('project.page.no_ended')}
                    </p>
                  {:else}
                    {#if endedWork.total_pages > 1}
                      <p class="text-xs text-muted" data-testid="project-ended-page">
                        {$t('overview.ended.page', {
                          page: endedWork.page,
                          pages: endedWork.total_pages,
                        })}
                      </p>
                    {/if}
                    <ul
                      class="project-rows"
                      aria-busy={isLoadingEnded}
                      data-testid="project-ended-rows"
                    >
                      {#each endedWork.items as item, place (endedItemId(item) ?? `no-id:${place}`)}
                        <!-- The row of running work: the kind mark, the name, then the outcome and
                             the time, which take the line below the name where the row is narrow.
                             The keyboard's route is the row's link; the wrapper carries the pointer. -->
                        <li data-testid="project-ended-{endedItemId(item) ?? `no-id-${place}`}">
                          <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
                          <div role="presentation" onclick={(event) => onEndedRowClick(event, item)}>
                          <RowLink
                            href={endedItemHref(item)}
                            title={item.title}
                          >
                            {#snippet kind()}
                              <KindMark kind={item.kind === 'epic' ? 'epic' : 'plan'} wordHidden />
                            {/snippet}
                            {#snippet tags()}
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
                              <span class="project-ended-time text-xs text-muted"
                                >{formatRelative(item.ended_at)}</span
                              >
                            {/snippet}
                          </RowLink>
                          </div>
                        </li>
                      {/each}
                    </ul>
                  {/if}
                  {#if endedWork.total_pages > 1}
                    <!-- Both acts stand on every page, so the one just pressed stays under the
                         pointer and the keyboard; the one that leads nowhere is disabled. -->
                    <div class="project-page__ended-pages">
                      <Button
                        variant="secondary"
                        size="sm"
                        disabled={!endedWork.has_newer || endedWork.page <= 1}
                        on:click={() => turnEndedPage(-1)}
                        data-advisory={$t('overview.ended.newer.title')}
                        data-testid="project-ended-newer"
                      >
                        {$t('overview.ended.newer')}
                      </Button>
                      <Button
                        variant="secondary"
                        size="sm"
                        disabled={!endedWork.has_older}
                        on:click={() => turnEndedPage(1)}
                        data-advisory={$t('overview.ended.older.title')}
                        data-testid="project-ended-older"
                      >
                        {$t('overview.ended.older')}
                      </Button>
                    </div>
                  {/if}
                  {/if}
                {/if}
              {/if}
            {/if}
          </section>
        {:else}
          <section
            class="project-page__panel"
            role="tabpanel"
            id="project-panel-setup"
            aria-labelledby="project-tab-setup"
            data-testid="project-page-setup"
          >
            {#if settingsLoading}
              <Skeleton shape="card" rows={3} label={$t('project.settings.loading')} />
            {:else if settingsLoadError !== null}
              <!-- The failure stands under the heading of the part that could not be read, so it
                   says what was refused and what still stands below it. -->
              <h2 class="section-title">{$t('project.settings.values')}</h2>
              <div class="alert alert--danger" data-testid="setup-values-unread">
                <ErrorState
                  code={settingsLoadError}
                  params={failureParams}
                  actionLabel={$t('common.action.retry')}
                  onAct={() => requestedProjectId && loadSetup(requestedProjectId)}
                  titleLevel={2}
                />
              </div>
            {:else if settings}
              {#if settingsError}
                <p class="error-text" role="alert" data-testid="setup-update-error">
                  {settingsError}
                </p>
              {/if}
              {#if settingsNotice}
                <p class="notice-text" data-testid="setup-notice">{settingsNotice}</p>
              {/if}
              {#if settingsRefreshError}
                <div class="alert alert--danger" role="alert" data-testid="setup-refresh-error">
                  <span>{settingsRefreshError}</span>
                  <Button
                    variant="secondary"
                    size="sm"
                    on:click={() => requestedProjectId && loadSetup(requestedProjectId)}
                    data-testid="setup-refresh-retry"
                  >
                    {$t('common.action.retry')}
                  </Button>
                </div>
              {/if}

              {#if settingsConflict}
                <div class="alert alert--warning" role="alert" data-testid="project-conflict">
                  <p class="conflict-line">
                    {$t('common.conflict.changed', { value: settingsConflict.currentValue })}
                  </p>
                  <p class="conflict-line">
                    {$t('common.conflict.yours')}: {settingsConflict.wantedValue}
                  </p>
                  <div class="conflict-actions">
                    <Button
                      variant="ghost"
                      on:click={keepCurrentValue}
                      data-testid="project-conflict-keep"
                    >
                      {$t('common.conflict.keep')}
                    </Button>
                    <Button
                      variant="primary"
                      on:click={applyConflictAgain}
                      data-testid="project-conflict-apply"
                    >
                      {$t('common.conflict.apply_again')}
                    </Button>
                  </div>
                </div>
              {/if}

              <h2 class="section-title">{$t('project.settings.values')}</h2>
              {#if settings.values.length === 0}
                <p class="text-muted">{$t('project.settings.empty')}</p>
              {:else}
                <ul class="setting-list list-rows">
                  {#each settings.values as value (value.aspect)}
                    {@const choices = value.choices}
                    <li class="setting-row list-row" data-aspect={value.aspect}>
                      <label class="setting-row__label" for="setting-{value.aspect}">
                        {value.aspect}
                        <span class="setting-row__origin">
                          {$t('project.settings.origin', { origin: value.origin })}
                        </span>
                      </label>
                      {#if choices && choices.length > 0}
                        <SelectField
                          id="setting-{value.aspect}"
                          options={choices.map((option) => ({ value: option, label: option }))}
                          value={settingsDrafts[value.aspect] ?? ''}
                          disabled={
                            isSaving(value.aspect) || settingsConflict?.aspect === value.aspect
                          }
                          onchange={(next) => typeValue(value.aspect, next)}
                          testid="setting-input-{value.aspect}"
                        />
                      {:else}
                        <TextField
                          inline
                          look="bare"
                          class="field-input"
                          id="setting-{value.aspect}"
                          value={settingsDrafts[value.aspect] ?? ''}
                          readonly={
                            isSaving(value.aspect) || settingsConflict?.aspect === value.aspect
                          }
                          oninput={(event) =>
                            typeValue(
                              value.aspect,
                              (event.currentTarget as HTMLInputElement).value,
                            )}
                          testid="setting-input-{value.aspect}"
                        />
                      {/if}
                      <Button
                        variant="secondary"
                        loading={isSaving(value.aspect)}
                        on:click={() => saveSetting(value)}
                        data-testid="save-setting-{value.aspect}"
                      >
                        {$t('project.settings.save')}
                      </Button>
                    </li>
                  {/each}
                </ul>
              {/if}
            {/if}

            {#if !selectedProject.is_released && detail?.project_id === selectedProject.project_id}
              <section class="settings-section" data-testid="project-mark-section">
                <h2 class="section-title">{$t('common.mark.title')}</h2>
                {#if detailError !== null}
                  <!-- The fields stay on the mark of the last read: the failure of the read again
                       is said beside them, with the act that reads once more. -->
                  <div class="alert alert--danger" data-testid="project-mark-unread">
                    <ErrorState
                      code={detailError}
                      params={failureParams}
                      actionLabel={$t('common.action.retry')}
                      onAct={() => requestedProjectId && loadProjectPage(requestedProjectId)}
                      titleLevel={3}
                    />
                  </div>
                {/if}
                {#key selectedProject.project_id}
                  <IdentityMarkEditor
                    subject="project"
                    projectId={selectedProject.project_id}
                    current={detail.mark ?? null}
                    onchanged={markChangeOf(selectedProject.project_id)}
                    testid="project-mark-editor"
                  />
                {/key}
              </section>
            {/if}

            <section class="settings-section" data-testid="project-process-section">
              <h2 class="section-title">{$t('project.process.title')}</h2>
              {#if processLoading}
                <Skeleton shape="card" rows={1} label={$t('project.settings.loading')} />
              {:else if processError !== null}
                <p class="text-muted">{$t('project.process.error')}</p>
              {:else if processUnits.length === 0}
                <p class="text-muted">{$t('project.process.empty')}</p>
              {:else}
                <ul class="setting-list list-rows" data-testid="project-process-units">
                  {#each processUnits as unit (unit.name)}
                    <li
                      class="process-row list-row"
                      data-testid={`project-process-unit-${unit.name}`}
                    >
                      <span class="process-row__name"
                        >{unit.frontmatter?.display_name || unit.name}</span
                      >
                      <code class="text-xs text-muted">{unit.name}</code>
                      <span class="text-xs text-muted">
                        {$t(`designer.level.${unit.level_in_force}`)}
                      </span>
                      <Button
                        variant="ghost"
                        on:click={() =>
                          navigateTo('designer', {
                            projectId: requestedProjectId ?? undefined,
                            unit: unit.name,
                            level: designerLevelOfWireLevel(unit.level_in_force),
                          })}
                        data-testid={`project-process-open-${unit.name}`}
                      >
                        {$t('project.process.open')}
                      </Button>
                    </li>
                  {/each}
                </ul>
              {/if}
              <div class="project-page__acts">
                <Button
                  variant="secondary"
                  on:click={() =>
                    navigateTo('designer', { projectId: requestedProjectId ?? undefined })}
                  data-testid="project-design-unit"
                >
                  {$t('project.process.design')}
                </Button>
              </div>
            </section>

            <!-- One failure behind both parts of the setup is said once, by the first. -->
            {#if onboardingError === null || onboardingError !== settingsLoadError}
              <h2 class="section-title">{$t('project.onboarding.steps')}</h2>
              {#if isLoadingOnboarding}
                <Skeleton shape="card" rows={2} label={$t('project.onboarding.loading')} />
              {:else if onboardingError !== null}
                <div class="alert alert--danger">
                  <ErrorState
                    code={onboardingError}
                    params={failureParams}
                    actionLabel={$t('common.action.retry')}
                    onAct={() => requestedProjectId && loadSetup(requestedProjectId)}
                    titleLevel={2}
                  />
                </div>
              {:else if onboarding?.steps && onboarding.steps.length > 0}
                <ul class="setup-steps list-rows" data-testid="project-setup-steps">
                  {#each onboarding.steps as step (step.step)}
                    <li class="setup-step list-row" data-step={step.step}>
                      <span class="setup-step__number">{step.step}</span>
                      {#if step.summary}
                        <span class="setup-step__name">{step.summary}</span>
                      {/if}
                      <span class="setup-step__status text-xs text-muted">{stepStatus(step)}</span>
                    </li>
                  {/each}
                </ul>
              {/if}
            {/if}

            <h2 class="section-title">{$t('project.page.end_of_setup')}</h2>
            <div class="project-page__destructive">
              {#if !selectedProject.is_released}
                <Button
                  variant="secondary"
                  on:click={() => askRelease(selectedProject)}
                  data-testid="setup-release-btn"
                >
                  {$t('project.release.offer_release')}
                </Button>
              {/if}
              <Button
                variant="secondary"
                on:click={() => askUnenrol(selectedProject)}
                data-testid="setup-unenrol-btn"
              >
                {$t('project.release.offer_unenrol')}
              </Button>
            </div>
          </section>
        {/if}
        </div>
      </section>
    {/if}
{/snippet}

<!-- Leaving the setup tab asks first while it holds a typed value or a changed mark not saved. -->
<UnsavedChangesGuard dirty={setupChanged} />

{#if releaseTarget}
  {@const running = releaseRunning.plans + releaseRunning.epics}
  {@const entries = releaseWork?.open_entries?.length ?? 0}
  <ConfirmDialog
    open={true}
    title={$t('project.release.title', {
      project: releaseTarget.display_name,
      action: 'release',
    })}
    actionLabel={$t('project.release.action_release')}
    cancelLabel={$t('common.action.cancel')}
    busy={isReleasing}
    confirmDisabled={releaseReason.trim().length === 0}
    confirmDisabledReason={$t('common.field.reason_required')}
    testid="release-modal"
    returnFocusElement={questionOpener}
    onConfirm={handleConfirmRelease}
    onClose={closeRelease}
  >
    <!-- What ends and what stays are two labelled parts: only what ends is a consequence, so only
         it takes the danger colour (`project-explorer.adoc`, #release). -->
    <dl class="release-facts">
      {#if running + entries > 0}
        <div class="release-facts__part" data-testid="release-what-ends">
          <dt class="release-facts__label">{$t('project.release.what_ends')}</dt>
          {#if running > 0}
            <dd class="release-facts__value release-facts__value--ends">
              {$t('project.release.ends', {
                plans: releaseRunning.plans,
                epics: releaseRunning.epics,
                both: releaseRunning.plans > 0 && releaseRunning.epics > 0 ? 'yes' : 'no',
              })}
            </dd>
          {/if}
          {#if entries > 0}
            <dd class="release-facts__value release-facts__value--ends">
              {$t('project.release.entries', { count: entries })}
            </dd>
          {/if}
        </div>
      {/if}
      <div class="release-facts__part" data-testid="release-what-stays">
        <dt class="release-facts__label">{$t('project.release.what_stays')}</dt>
        <dd class="release-facts__value">{$t('project.release.stays')}</dd>
      </div>
    </dl>
    <TextArea
      label={$t('project.release.reason')}
      placeholder={$t('project.release.reason_placeholder')}
      value={releaseReason}
      readonly={isReleasing}
      testid="release-reason-input"
      dictation={{ project: releaseTarget.project_id }}
      oninput={(event) => (releaseReason = (event.currentTarget as HTMLTextAreaElement).value)}
    />
    <dl class="release-facts">
      <div class="release-facts__part" data-testid="release-afterwards">
        <dt class="release-facts__label">{$t('project.release.afterwards')}</dt>
        <dd class="release-facts__value">
          {$t('project.release.afterwards_release', { project: releaseTarget.display_name })}
        </dd>
      </div>
    </dl>
    {#if releaseError}
      <p class="error-text" role="alert" data-testid="release-error-banner">{releaseError}</p>
    {/if}
  </ConfirmDialog>
{/if}

{#if unenrolTarget}
  <ConfirmDialog
    open={true}
    title={$t('project.release.unenrol_title', { project: unenrolTarget.display_name })}
    consequences={[$t('project.release.unenrol_explain')]}
    actionLabel={$t('project.release.action_unenrol')}
    cancelLabel={$t('common.action.cancel')}
    busy={isUnenrolling}
    testid="unenrol-modal"
    returnFocusElement={questionOpener}
    onConfirm={handleConfirmUnenrol}
    onClose={() => {
      unenrolTarget = null;
    }}
  >
    {#if unenrolError}
      <p class="error-text" role="alert" data-testid="unenrol-error-banner">{unenrolError}</p>
    {/if}
  </ConfirmDialog>
{/if}

{#if unenrolRefused}
  <!-- The unenrolment the runtime refused while work runs: the question is gone, and in its place
       stand the work that runs, each row opening it, and the release that ends it. -->
  <Dialog
    open={true}
    title={$t('project.release.refused', { project: unenrolRefused.display_name })}
    testid="unenrol-refused"
    returnFocusElement={questionOpener}
    onClose={closeUnenrolRefused}
  >
    {#if refusedWork && refusedWork.epics.length + refusedWork.plans.length > 0}
      <ul class="project-rows" data-testid="unenrol-refused-work">
        {@render workRows(refusedWork, refusedWork.mark ?? unenrolRefused.mark ?? null)}
      </ul>
    {/if}
    <p class="refused-hint">{$t('project.release.refused_hint')}</p>

    <svelte:fragment slot="footer">
      <Button
        variant="ghost"
        on:click={closeUnenrolRefused}
        data-testid="unenrol-refused-close"
      >
        {$t('common.action.close')}
      </Button>
      <Button
        variant="secondary"
        on:click={releaseRefusedProject}
        data-testid="unenrol-refused-release"
      >
        {$t('project.release.offer_release')}
      </Button>
    </svelte:fragment>
  </Dialog>
{/if}

{#if abandonTarget}
  <ConfirmDialog
    open={true}
    title={$t('project.adding.abandon_title', { path: abandonTarget.checkout_path })}
    consequences={[$t('project.adding.abandon_confirm')]}
    actionLabel={$t('project.adding.abandon')}
    cancelLabel={$t('common.action.cancel')}
    busy={isAbandoning}
    testid="abandon-modal"
    onConfirm={handleConfirmAbandon}
    onClose={() => {
      abandonTarget = null;
    }}
  >
    {#if abandonError}
      <p class="error-text" role="alert">{abandonError}</p>
    {/if}
  </ConfirmDialog>
{/if}

<style>
  .project-explorer {
    /* The column engine owns the page's width and its split; the view only wraps it. */
    min-inline-size: 0;
    /* A lens: it takes the height the frame's content leaves and no more, and hands it to the
       column engine, whose columns scroll on their own (`navigation.adoc#window`). */
    display: flex;
    flex-direction: column;
    flex: 1 1 0;
    min-block-size: 0;
  }

  /* The list keeps the inset Decisions gives its list: with the object's own it is the gap between
     the two columns, and it is the room a focus ring needs in a column that cuts what leaves it. */
  .projects-list {
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
    min-inline-size: 220px;
    padding-inline: var(--space-2);
    container-type: inline-size;
    container-name: projects-list;
  }

  /* Beside an open project page the list column keeps the shared inline-size bound (navigation.adoc). */
  .projects-list--bounded {
    max-inline-size: 320px;
  }

  /* At the narrow list-column bound (320 px) the rows stay compact: the space-taking extras hide,
     and the fixed state slot keeps the dots in one column. */
  @container projects-list (max-width: 320px) {
    .projects-list :global(.reason-badge),
    .projects-list .project-counts,
    .projects-list .project-last-active {
      display: none;
    }

    .projects-list :global(.row-link__detail) {
      display: none;
    }

    /* Only the state is left of a project row's facts here. It shares the second line with the
       acts, so the row has two lines and the state stands on none alone. The list's name in the
       selector lets these rules win over the row's own narrow form further down. */
    .projects-list .project-row :global(.row-link__grid) {
      grid-template-columns: minmax(0, 1fr) auto;
      grid-template-areas:
        'head head'
        'tags acts';
      align-items: center;
    }

    .projects-list .project-row :global(.row-link__main) {
      display: contents;
    }

    .projects-list .project-row :global(.row-link__head) {
      grid-area: head;
    }

    .projects-list .project-row :global(.row-link__tags) {
      grid-area: tags;
    }

    .projects-list .project-row :global(.row-link__acts) {
      grid-area: acts;
    }

    .projects-list .being-added-step {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .explorer-header {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-4);
  }

  .explorer-header__title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-4);
  }

  .explorer-title {
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
  }

  .explorer-controls {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    flex-wrap: wrap;
    gap: var(--space-4);
  }

  .explorer-sort {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .sort-label {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .explorer-loading {
    display: flex;
    justify-content: center;
    align-items: center;
    min-height: 200px;
  }

  .explorer-section {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .section-title {
    display: flex;
    align-items: baseline;
    gap: var(--space-2);
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
  }

  .section-hint {
    font-size: var(--text-xs);
    font-weight: var(--weight-regular);
    color: var(--color-text-muted);
  }

  .project-rows {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
  }

  .project-row--draggable {
    cursor: grab;
  }

  /*
   * A narrow project row gives its name the whole first line. A project row carries three acts (the
   * favourite, Add a plan, the row menu), 219 px of them in German, which left the name 53 px of a
   * 320 px row. Below 32rem the row has one order: the name, below it the facts with the state
   * last, then the acts on a line of their own at the row's right end. The web address is left
   * out; the project page shows it. The query is the row's own (RowLink is the container), so the
   * list column beside an open project page gets it in a wide window too.
   */
  @container (max-width: 32rem) {
    .project-row :global(.row-link__grid) {
      grid-template-columns: minmax(0, 1fr);
      grid-template-areas: 'main';
    }

    .project-row :global(.row-link__acts) {
      grid-area: auto;
      grid-column: 1 / -1;
    }

    .project-row :global(.row-link__detail) {
      display: none;
    }

    /* The facts start under the name and the state follows them, so it stands on no line alone. */
    .project-row :global(.row-link__tags) {
      justify-content: flex-start;
      margin-inline-start: 0;
    }
  }

  .project-counts {
    white-space: nowrap;
  }

  .project-last-active {
    white-space: nowrap;
  }

  .project-id {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .project-remote {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .being-added-step {
    color: var(--color-text-secondary);
  }

  .being-added-row__inner {
    display: block;
  }

  /* The project page: the object column of the lens. */
  .project-page {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    min-inline-size: 0;
    margin-inline: var(--space-2);
    padding: var(--space-4);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    background-color: var(--color-bg-surface);
  }

  .project-page__head {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-3);
  }

  /* The back step belongs to the phone, where the page takes the screen and the list waits. */
  .project-page__back {
    display: none;
  }

  .project-page__identity {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .project-page__name-line {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
  }

  .project-page__names {
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
  }

  .project-page__title {
    font-size: var(--text-xl);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
    overflow-wrap: anywhere;
  }

  .project-page__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .project-page__panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .project-page__ended-toggle {
    display: flex;
    gap: var(--space-2);
  }

  .project-page__destructive {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  /* A part of the setup tab: its heading stands off its content, and the part off the one above. */
  .settings-section {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin-block-start: var(--space-4);
  }

  /* A unit of the process is one line: its name takes the room, its id, its level and its act
     follow, and they move to the next line whole where the row is narrow. */
  .process-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .process-row__name {
    flex: 1 1 8rem;
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  /* The release: what ends and what stays, each under its label. */
  .release-facts {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin: 0;
  }

  .release-facts__label {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .release-facts__value {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .release-facts__value--ends {
    color: var(--color-danger);
  }

  .refused-hint {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  /* The time of an ended row is one piece: it moves to the next line whole, never breaks in two. */
  .project-ended-time {
    white-space: nowrap;
  }

  :global(.field-input) {
    width: 100%;
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
  }

  .setting-list {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
  }

  .setting-row {
    display: grid;
    grid-template-columns: 1fr auto;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .setting-row__label {
    grid-column: 1 / -1;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .setting-row__origin {
    margin-inline-start: var(--space-2);
    font-weight: var(--weight-regular);
    color: var(--color-text-muted);
  }

  .setup-steps {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
  }

  .setup-step {
    display: flex;
    align-items: baseline;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .setup-step__number {
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .alert {
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: var(--space-3);
  }

  .alert--danger {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
    border: 1px solid var(--color-danger);
  }

  .alert--warning {
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
    border: 1px solid var(--color-attention);
    flex-direction: column;
    align-items: stretch;
  }

  .conflict-line {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .conflict-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-2);
    margin-top: var(--space-2);
  }

  .notice-text {
    font-size: var(--text-sm);
    color: var(--color-brand);
  }

  .error-text {
    font-size: var(--text-sm);
    color: var(--color-danger);
  }

  .empty-state {
    text-align: center;
    padding: var(--space-10);
    background-color: var(--color-bg-surface);
    border: 1px dashed var(--color-border);
    border-radius: var(--radius-lg);
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--space-4);
  }

  .empty-state__text {
    font-size: var(--text-base);
    color: var(--color-text-secondary);
    margin: 0;
  }

  /* The tab's panel, and before it the line of a read again. */
  .project-page__body {
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
  }

  /* The line keeps its height while it says nothing, so the rows never move when it speaks. */
  .page-refreshing {
    min-block-size: 1.5em;
    margin: 0;
    font-size: var(--text-xs);
    line-height: 1.5;
    color: var(--color-text-muted);
    text-align: end;
  }

  /* Both labels of the row's visible act lie in one cell, so the slot is as wide as the wider. */
  .project-row__act {
    display: inline-grid;
  }

  .project-row__act > :global(*) {
    grid-area: 1 / 1;
  }

  .project-row__act-measure {
    visibility: hidden;
    pointer-events: none;
  }

  .project-page__ended-pages {
    display: flex;
    justify-content: flex-end;
    gap: var(--space-2);
  }

  /* The phone: an opened project takes the screen, and its head carries the way back to the list. */
  @media (max-width: 1023px) {
    .project-page__back {
      display: block;
    }
  }

  @media (max-width: 767px) {
    .explorer-header__title-row,
    .explorer-controls {
      flex-direction: column;
      align-items: stretch;
    }

    .setting-row {
      grid-template-columns: 1fr;
      align-items: stretch;
    }
  }
</style>
