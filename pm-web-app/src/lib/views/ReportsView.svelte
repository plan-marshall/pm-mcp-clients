<script lang="ts">
  import { onMount, onDestroy, tick, untrack } from 'svelte';
  import { registerShortcut } from '../components/shortcuts';
  import { t, currentLocale, hasMessage } from '../i18n';
  import { formatDay, formatTime as formatInstant } from '../display/format';
  import Button from '../components/Button.svelte';
  import KindMark, { type Kind } from '../components/KindMark.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';
  import Link from '../components/Link.svelte';
  import RowMenu from '../components/RowMenu.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import FilterInput from '../components/FilterInput.svelte';
  import EmptyState from '../components/EmptyState.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import Toast from '../components/Toast.svelte';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import {
    apiClient,
    type IdentityMarkRecord,
    type ReportItem,
    type ReportsPage,
  } from '../api/client';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import { pathForRoute } from '../routes';
  import {
    runtimeStore,
    openProjectInExplorer,
    refreshReportsCount,
    navigateTo,
    announceNavigation,
  } from '../stores/runtime';
  import { writeAddress, type WriteIntent } from '../navigation/history';
  import { passesLeaveGuards } from '../forms';
  import { buildHaystack, matchesHaystack, tokenize } from '../utils/filterText';
  import { viewOfDetail } from '../utils/reportDetail';
  import { reportSubject } from '../utils/reportSubject';
  import CompletionReportView from './CompletionReportView.svelte';
  import { REPORTS_EVENTS, handlesReportsViewEvent } from './reportsEvents';
  import { changesIdentityMark } from '../stores/refreshEvents';

  /**
   * The group key of the reports the machine itself writes (`system.*`); it stands apart. The NUL
   * prefix is a character no project id may carry, so no project can share the machine's group.
   */
  const MACHINE_GROUP_KEY = '\u0000machine';

  let items = $state.raw<ReportItem[]>([]);
  let unreadCount = $state(0);
  let hasOlder = $state(false);
  let olderCount = $state(0);
  let isLoading = $state(true);
  /** Whether a reload runs behind rows that stay on screen (the refresh form of the pattern). */
  let refreshing = $state(false);
  let isLoadingOlder = $state(false);
  let isMarkingAll = $state(false);
  /** A failed read of the list; the list area says so and offers the retry. */
  let loadError = $state<string | null>(null);
  /** A failed act on an already loaded list (mark read, mark all, older page). */
  let actionError = $state('');
  /** The act the error line's Retry repeats; `null` means a plain reload of the list. */
  let retryAction = $state<(() => Promise<void>) | null>(null);
  /** The heading of the list, so a retry that clears the error has somewhere to put the focus. */
  let listHeading = $state<HTMLElement | null>(null);
  /** The block of a failed read, so a retry that fails again leaves the focus on the error. */
  let loadErrorRegion = $state<HTMLElement | null>(null);
  /** Whether the list has been served at least once, so an error beside it is an arrival. */
  let hasShownList = $state(false);
  /** The generation of the newest list read; an answer older than it is dropped. */
  let loadGeneration = 0;
  /** The generation of the list that is shown: the newest that was read and not overtaken. */
  let shownGeneration = 0;
  /** Whether the older reports were added to the list, which a read of the marks then covers too. */
  let olderShown = false;
  /** How many list mutations an event made, so a snapshot taken before one is not applied. */
  let listEpoch = 0;

  /** The coalesced quiet notice of the reports that arrived while this view was open. */
  let noticeCount = $state(0);
  let noticeFrom = $state('');
  let noticeSubject = $state('');
  let noticeTimer: ReturnType<typeof setTimeout> | null = null;
  let unresolvableReportNotice = $state<string | null>(null);
  /** The moment the ages are measured at; a quiet timer moves it so an idle list stays true. */
  let clock = $state(Date.now());
  let clockTimer: ReturnType<typeof setInterval> | null = null;

  let activeDetailPlanId = $state<string | null>(null);
  let activeDetailReportId = $state<string | null>(null);
  let syncedRouteReportPlan: string | null | undefined;

  /** The report whose detail stands in the object column, for the trail's title. */
  const activeReport = $derived.by(() => {
    if (activeDetailPlanId === null) return null;
    // A selected report id is only that report: a plan can carry more than one report, and another
    // report's title never stands in for the one the address names.
    if (activeDetailReportId) {
      return items.find((item) => item.id === activeDetailReportId) ?? null;
    }
    return items.find((item) => planIdOf(item) === activeDetailPlanId) ?? null;
  });

  // The trail names the open report by its title, or by its subject with the plan or the epic it
  // is about where the subject says only how that one ended.
  $effect(() => {
    const title = activeReport
      ? activeReport.title || lineOf(activeReport) || subjectLabelOf(activeReport)
      : null;
    if ($runtimeStore.currentReportTitle !== title) {
      runtimeStore.update((s) => ({ ...s, currentReportTitle: title }));
    }
  });

  /** The filter query; it runs over the loaded reports only. */
  let query = $state('');
  /** The reports whose body is open past its one line in the list. */
  let shownBodies = $state<Record<string, boolean>>({});
  /** The reports whose body is longer than the one line the list gives it. */
  let overflowingBodies = $state<Set<string>>(new Set());
  /**
   * The reports read by opening their detail in the list beside it: they stay in the list, marked
   * read, until the detail closes, so the selected row does not vanish under the pointer.
   */
  let retainedReadIds = $state<Record<string, boolean>>({});
  /**
   * The reports whose mark-read request is still in flight, and how many requests hold each one.
   *
   * A row whose read is in flight must not be dropped yet: a failed request has to put it back as
   * unread, and a reload must keep the read accounted for until the response settles. A mark-all and
   * a single mark-read can hold the same row at once, so the count decides when it is settled —
   * the first request to finish does not release the other one's hold.
   */
  const pendingReadIds = new Map<string, number>();
  /**
   * The reads this view has already counted against the unread count.
   *
   * The runtime's `report.read` event and the mark-read response report the same read; whichever
   * arrives first counts it, and the other finds the marker and leaves the count alone. A repeated
   * event is a no-op for the same reason.
   */
  const countedReadIds = new Set<string>();
  /**
   * The reports whose unread state is currently part of `unreadCount`: kept independently of
   * whether their row is on the loaded page, so a read of an off-page report still moves the count.
   */
  const unreadInCountIds = new Set<string>();

  /**
   * Records one request holding a row's read.
   *
   * @param id the report id
   */
  function holdPendingRead(id: string): void {
    pendingReadIds.set(id, (pendingReadIds.get(id) ?? 0) + 1);
  }

  /**
   * Releases one request's hold on a row's read, keeping the row in flight while another holds it.
   *
   * @param id the report id
   */
  function releasePendingRead(id: string): void {
    const holds = (pendingReadIds.get(id) ?? 0) - 1;
    if (holds > 0) {
      pendingReadIds.set(id, holds);
    } else {
      pendingReadIds.delete(id);
    }
    if (isReadOwed && pendingReadIds.size === 0) {
      isReadOwed = false;
      void loadReports();
    }
  }

  /**
   * Whether a report became unread again while a read of it was in flight: which of the two the
   * runtime did last is not known here, so the list is read again once that read has settled.
   */
  let isReadOwed = false;

  /** How many `report.unread` events came, and at which of them each report was unread again. */
  let unreadEvents = 0;
  const unreadAgainAt = new Map<string, number>();

  /**
   * @param ids the reports an answer says a marking read
   * @param since how many `report.unread` events had come when the marking was sent
   * @returns those that are still read: one that was unread again meanwhile has nothing to take back
   */
  function stillRead(ids: string[], since: number): string[] {
    return ids.filter((id) => (unreadAgainAt.get(id) ?? 0) <= since);
  }

  /** A marking of the operator that can be taken back (`reports.adoc#undo-read`). */
  interface Marking {
    /** The place of the marking among those the operator made. */
    order: number;
    /** The reports this marking itself read, and none that was read before it. */
    ids: string[];
  }
  /** The marking the list's head offers to take back: the last one, until the list is left. */
  let undoable = $state.raw<Marking | null>(null);
  let isUndoing = $state(false);
  /** The taking back the error line repeats, for as long as its reports are read. */
  let failedUndo = $state.raw<Marking | null>(null);
  /** The reports a `report.read` or a `report.unread` named while a taking back was on its way. */
  const readWhileUndoing = new Set<string>();
  const unreadWhileUndoing = new Set<string>();

  /**
   * Says that an act failed, in place of the failure said before.
   *
   * @param message what failed
   * @param retry the act the line's _Try again_ repeats
   */
  function sayFailed(message: string, retry: () => Promise<void>): void {
    failedUndo = null;
    retryAction = retry;
    actionError = message;
  }

  /**
   * @param marking a marking
   * @param gone the reports that are unread again
   * @returns the marking with the reports that are still read, or null where none is left
   */
  function without(marking: Marking | null, gone: Set<string>): Marking | null {
    const ids = marking?.ids.filter((id) => !gone.has(id)) ?? [];
    return marking !== null && ids.length > 0 ? { ...marking, ids } : null;
  }
  /** How many markings the operator made, and which of them was answered last. */
  let markings = 0;
  let answeredMarking = 0;

  let isToastOpen = $state(false);
  let toastText = $state('');
  /** Whether the toast says that reports were read, and not that they are unread again. */
  let isToastOfMarking = $state(false);

  /**
   * Shows a toast. One that is still shown is closed first, so its region and its four seconds
   * begin anew.
   *
   * @param text the sentence
   * @param ofMarking whether the toast offers to take the marking back
   */
  async function showToast(text: string, ofMarking: boolean): Promise<void> {
    isToastOpen = false;
    await tick();
    toastText = text;
    isToastOfMarking = ofMarking;
    isToastOpen = true;
  }

  /**
   * Offers to take a marking back, in the toast and in the list's head. The marking made last is
   * the one that is offered, also where an earlier one is answered after it.
   *
   * @param order the place of the marking
   * @param ids the reports it read; none where the runtime does not say which they were
   * @param count how many reports it read
   */
  function offerUndo(order: number, ids: string[], count: number): void {
    if (order < answeredMarking) return;
    answeredMarking = order;
    undoable = ids.length > 0 ? { order, ids } : null;
    if (count > 0) void showToast($t('report.read.done', { count }), true);
    else isToastOpen = false;
  }

  /** Takes the failure of a taking back away. */
  function dropFailedUndo(): void {
    failedUndo = null;
    actionError = '';
  }

  /** Puts the focus on the list's heading where the control that had it is gone. */
  async function keepFocus(): Promise<void> {
    await tick();
    const focused = document.activeElement;
    if (focused === null || focused === document.body) listHeading?.focus();
  }

  /**
   * Makes the reports of a marking unread again. A failure says so, keeps the act, and is repeated
   * for the same reports, also where another marking was made meanwhile.
   *
   * @param marking the marking to take back
   */
  async function undoRead(marking: Marking | null): Promise<void> {
    if (marking === null || isUndoing) return;
    isUndoing = true;
    readWhileUndoing.clear();
    unreadWhileUndoing.clear();
    if (failedUndo?.order === marking.order) dropFailedUndo();
    isToastOpen = false;
    void keepFocus();
    try {
      const back = await apiClient.markReportsUnread(marking.ids);
      if (undoable?.order === marking.order) undoable = null;
      // One that was read after it was unread again stays read, whichever answer comes last.
      putUnread(back.filter((id) => !readWhileUndoing.has(id)));
      void showToast($t('report.unread.done', { count: back.length }), false);
      void keepFocus();
    } catch (err: unknown) {
      // The events tell what the lost answer did: what is unread again is not taken back twice, since
      // another device can have read it meanwhile.
      const left = without(marking, unreadWhileUndoing);
      if (left !== null) {
        failedUndo = left;
        actionError = actFailureText(err, $t('report.list.undo_read_failed'));
      }
    } finally {
      isUndoing = false;
    }
  }

  /** @param again reports that are unread again: no act offers to take their reading back */
  function withdrawUndo(again: Set<string>): void {
    undoable = without(undoable, again);
    if (failedUndo === null) return;
    failedUndo = without(failedUndo, again);
    if (failedUndo === null) actionError = '';
  }

  /**
   * Takes over that reports are unread again, by this client's act or by another's: they count
   * again, nothing is left to take back for them, and the list is read for their rows.
   *
   * @param ids the reports that are unread now
   */
  function putUnread(ids: string[]): void {
    const again = new Set(ids);
    for (const id of again) {
      countedReadIds.delete(id);
      unreadInCountIds.add(id);
    }
    if (ids.some((id) => pendingReadIds.has(id))) isReadOwed = true;
    retainedReadIds = Object.fromEntries(
      Object.entries(retainedReadIds).filter(([id]) => !again.has(id)),
    );
    items = items.map((item) => (again.has(item.id) ? { ...item, read_at: undefined } : item));
    withdrawUndo(again);
    listEpoch++;
    void loadReports();
  }

  let unsubscribeEvents: (() => void) | null = null;
  let isMounted = true;

  interface ProjectGroup {
    key: string;
    isMachine: boolean;
    epicGroups: Record<string, ReportItem[]>;
    planItems: ReportItem[];
    projectItems: ReportItem[];
    /** The project's identity mark, from the first of its reports that carries one. */
    mark: IdentityMarkRecord | null;
    /** The identity mark of each epic of the group, from the first of its reports that carries one. */
    epicMarks: Record<string, IdentityMarkRecord | null>;
  }

  /** The normalized query tokens, computed once per keystroke rather than once per item. */
  const queryTokens = $derived(tokenize(query));
  const isFiltered = $derived(queryTokens.length > 0);

  /** One normalized haystack per loaded report, rebuilt only when the list or locale changes. */
  const reportHaystacks = $derived.by(() => {
    const unreadLabel = $t('report.state.unread');
    const readLabel = $t('report.state.read');
    const haystacks = new Map<string, string>();
    for (const item of items) {
      haystacks.set(
        item.id,
        buildHaystack(
          reportVisibleFields(item, retainedReadIds[item.id] ? readLabel : unreadLabel),
        ),
      );
    }
    return haystacks;
  });

  /** Whether a loaded report is unread: only then is there something to mark read. */
  const hasUnreadShown = $derived(items.some((item) => !retainedReadIds[item.id]));

  /** The loaded reports that match the filter, in the served order. */
  const matchingItems = $derived.by(() => {
    if (!isFiltered) return items;
    return items.filter((item) => matchesHaystack(queryTokens, reportHaystacks.get(item.id) ?? ''));
  });

  let groupedReports = $derived.by<ProjectGroup[]>(() => {
    const projectMap: Record<string, ProjectGroup> = {};

    for (const item of matchingItems) {
      const key = groupKeyOf(item);
      if (!projectMap[key]) {
        projectMap[key] = {
          key,
          isMachine: key === MACHINE_GROUP_KEY,
          epicGroups: {},
          planItems: [],
          projectItems: [],
          mark: null,
          epicMarks: {},
        };
      }
      const group = projectMap[key];
      // A machine report can name the project that happened to run; its group is the machine's.
      if (!group.isMachine) group.mark ??= item.from?.project_mark ?? null;
      if (item.from?.epic) {
        if (!group.epicGroups[item.from.epic]) {
          group.epicGroups[item.from.epic] = [];
        }
        group.epicMarks[item.from.epic] ??= item.from.epic_mark ?? null;
        group.epicGroups[item.from.epic].push(item);
      } else if (item.from?.plan) {
        group.planItems.push(item);
      } else {
        group.projectItems.push(item);
      }
    }

    return Object.values(projectMap);
  });

  /**
   * The group a report belongs to: its project, or the group of the machine when the runtime wrote
   * it about the machine itself (`system.*`). A machine report stays out of a project's group even
   * where the wire names the project that happened to be running.
   *
   * @param item a report
   * @returns its group key
   */
  function groupKeyOf(item: ReportItem): string {
    if (item.kind?.startsWith('system.')) return MACHINE_GROUP_KEY;
    return item.from?.project || MACHINE_GROUP_KEY;
  }

  function measureOverflow(): void {
    const overflow = new Set<string>();
    for (const node of document.querySelectorAll<HTMLElement>('.report-card__body')) {
      const id = node.closest<HTMLElement>('.report-card')?.dataset.reportId;
      if (!id) continue;
      const clamped = node.classList.contains('report-card__body--clamped');
      if (!clamped || node.scrollHeight === 0 || node.scrollHeight > node.clientHeight + 1) {
        overflow.add(id);
      }
    }
    overflowingBodies = overflow;
  }

  let measured = $state(0);
  const viewportWidth = typeof window !== 'undefined' ? window.innerWidth : 0;
  onMount(() =>
    registerShortcut({
      id: 'reports.page_next',
      scope: 'lens',
      keys: 'Alt+PageDown',
      labelKey: 'shortcuts.action.page_next',
      when: () => hasOlder && !isLoadingOlder && loadError === null,
      handler: () => {
        void loadOlder();
      },
    }),
  );

  /** The page's own container, which the layout is measured on. */
  let frame = $state<HTMLElement | null>(null);
  /**
   * The width the page stands on: the template's own container, never the viewport. Until a layout
   * engine reports a box (a unit test, or the first frame) the viewport stands in, so the first
   * paint uses the same measure the browser would.
   */
  const width = $derived(measured > 0 ? measured : viewportWidth);
  const isNarrow = $derived(width < 1100);
  /**
   * Whether the filter's field holds the hint that lists what it searches. Beside an opened report
   * and on a phone the column cuts it, and a hint that does not fit says less than the short one.
   */
  const hasRoomForLongHint = $derived(activeDetailPlanId === null && width >= 640);

  /**
   * The chain the column engine draws: the lens list, and — once a report is open — the report
   * beside it as the object column. With nothing selected the list is the rightmost column and
   * takes the object column's width (`navigation.adoc#column-types`).
   */
  const reportLevels = $derived.by<Level[]>(() => {
    const list: Level = {
      key: 'reports',
      kind: 'report',
      title: $t('report.list.title'),
      href: '/reports',
      state: '',
    };
    if (activeDetailPlanId === null) {
      return [list];
    }
    return [
      list,
      {
        key: `report:${activeDetailPlanId}`,
        kind: 'report',
        title: activeDetailPlanId,
        // The detail address is written by the writer when it opens; the column descriptor names
        // the list it stands beside.
        href: '/reports',
        state: '',
      },
    ];
  });

  function handleWindowResize(): void {
    measureOverflow();
  }

  // The page measures its own container, as the templates do: the rail's choice and a docked
  // column count, the viewport does not. The observer replaces the fallback on its first report.
  $effect(() => {
    const element = frame;
    if (element === null) {
      return;
    }
    const initial = element.getBoundingClientRect().width;
    if (initial > 0) {
      measured = initial;
    }
    if (typeof ResizeObserver === 'undefined') {
      return;
    }
    const observer = new ResizeObserver((entries) => {
      const entry = entries[entries.length - 1];
      if (entry) {
        measured = entry.contentRect.width;
        measureOverflow();
      }
    });
    observer.observe(element);
    return () => observer.disconnect();
  });

  // The body control is offered only where the clamped line actually hides text. The measurement
  // runs after the list or either pane changes; a layout-less environment (a unit test) reports no
  // height at all and keeps the control, so the branch stays reachable there.
  $effect(() => {
    void items;
    void query;
    void activeDetailPlanId;
    measureOverflow();
  });

  /**
   * @param item a report
   * @returns whether the list still shows it as unread
   */
  function isUnread(item: ReportItem): boolean {
    return !retainedReadIds[item.id];
  }

  /**
   * The fields the list can show for one report.
   *
   * A filter over the subject alone would miss the body, the origin, and the state; this is the
   * matrix the design note publishes for `/reports`.
   *
   * @param item the report
   * @param readState the localized unread or read state the list shows
   * @returns every visible value, for the shared haystack
   */
  function reportVisibleFields(
    item: ReportItem,
    readState: string,
  ): Array<string | null | undefined> {
    return [
      item.from?.project,
      item.from?.project_title,
      item.from?.epic,
      item.from?.epic_title,
      item.from?.plan,
      item.from?.plan_title,
      item.from?.phase,
      item.from?.role,
      item.from?.harness,
      item.from?.model,
      item.title,
      item.subject,
      subjectOf(item),
      item.kind,
      item.body,
      item.summary,
      item.status,
      readState,
      formatReportTime(item),
      item.created_at,
    ];
  }

  /**
   * Drops the rows that opening a detail read in place.
   *
   * A row whose read request is still in flight stays: its outcome decides whether it goes as
   * read or comes back as unread, and dropping it now would lose it if the request fails.
   */
  function flushRetainedReads(): void {
    const settled = Object.keys(retainedReadIds).filter((id) => !pendingReadIds.has(id));
    for (const id of settled) dropRetainedRow(id);
  }

  /**
   * Drops the retained rows that have no open detail any more, once the requests in flight settled.
   *
   * A detail the operator closes while a request runs cannot drop its row then — the outcome decides
   * whether it goes or comes back as unread — so the drop happens when that request is done.
   */
  function settleRetainedReads(): void {
    for (const id of Object.keys(retainedReadIds)) {
      if (pendingReadIds.has(id)) continue;
      const row = items.find((item) => item.id === id);
      if (!row || activeDetailPlanId === null || planIdOf(row) !== activeDetailPlanId) {
        dropRetainedRow(id);
      }
    }
  }

  /**
   * Drops one retained row.
   *
   * The row's read stays counted: its event may still arrive after the detail closed, and a second
   * decrement for the same read would be wrong.
   *
   * @param id the report id to remove from the list
   */
  function dropRetainedRow(id: string): void {
    delete retainedReadIds[id];
    retainedReadIds = { ...retainedReadIds };
    items = items.filter((item) => item.id !== id);
  }

  /**
   * The plan whose completion report the route opened, from `/reports?plan={id}` or the store a
   * plan view set when it led here.
   *
   * @returns the plan id, or `null` for the plain list
   */
  function requestedReportPlan(): string | null {
    if (typeof window !== 'undefined') {
      const fromQuery = new URLSearchParams(window.location.search).get('plan');
      if (fromQuery) return fromQuery;
    }
    return $runtimeStore.selectedReportDetailPlanId ?? null;
  }

  // The reports route stays the same while its detail changes (a header visit to Reports, the
  // browser's back between two reports). Follow the store so the view does not keep a plan the
  // address no longer names.
  $effect(() => {
    const route = $runtimeStore.currentRoute;
    if (route !== 'reports' && route !== 'report') return;
    const routePlan = $runtimeStore.selectedReportDetailPlanId ?? null;
    const routeReport = $runtimeStore.selectedReportId ?? null;
    activeDetailReportId = routeReport;
    if (routeReport === null) {
      openedReportId = null;
    } else if (hasResolvedFirstAddress && routeReport !== openedReportId) {
      // The address names a report this view has not opened: the history's Forward, after Back
      // closed it. It opens as an address does, read once and without a step of its own.
      openedReportId = routeReport;
      untrack(() => void openRequestedReport(routeReport));
    }
    if (routePlan === syncedRouteReportPlan) return;
    syncedRouteReportPlan = routePlan;
    activeDetailPlanId = routePlan;
    if (routePlan === null) {
      activeDetailReportId = null;
      flushRetainedReads();
    }
  });

  onMount(async () => {
    isMounted = true;
    const initialPlan = requestedReportPlan();
    activeDetailPlanId = initialPlan;
    syncedRouteReportPlan = initialPlan;
    runtimeStore.update((s) => ({ ...s, selectedReportDetailPlanId: initialPlan }));
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      handleEvent(event, data);
    });
    clockTimer = setInterval(() => {
      clock = Date.now();
    }, 30_000);
    await loadReports();
    // A report's own address names the report; a completion report opened from an act names the
    // plan. Both resolve to the same detail, and the address is replaced with the report's own
    // once the row is known. A request that cannot be resolved stays pending, so a retry of the
    // list still opens it.
    if (!isMounted) return;
    const requestedReportId = $runtimeStore.selectedReportId;
    try {
      if (requestedReportId) {
        openedReportId = requestedReportId;
        await openRequestedReport(requestedReportId);
      } else {
        const plan = $runtimeStore.selectedReportDetailPlanId;
        if (plan) {
          showDetail(plan);
        }
      }
    } finally {
      hasResolvedFirstAddress = true;
    }
  });

  /** The report whose address this view has opened or is opening; `null` at the list. */
  let openedReportId: string | null = null;
  /**
   * Whether the address the view was mounted with is resolved: later ones are the history's. It is
   * reactive, so a report selected while the first one was still read opens once that has ended.
   */
  let hasResolvedFirstAddress = $state(false);

  /**
   * Opens the report an address names: from the list, from the older reports, or read by its id.
   * One that does not exist, was deleted with its subject or has no detail leaves the list with
   * the reason.
   *
   * @param requestedReportId the report the address names
   */
  async function openRequestedReport(requestedReportId: string): Promise<void> {
    let requestedReport = items.find((item) => item.id === requestedReportId);

    if (!requestedReport && hasOlder) {
      while (!requestedReport && hasOlder && isMounted) {
        if ($runtimeStore.selectedReportId !== requestedReportId) return;
        const prevCount = items.length;
        await loadOlder();
        if (items.length <= prevCount) break;
        requestedReport = items.find((item) => item.id === requestedReportId);
      }
    }

    if (!requestedReport && isMounted) {
      if ($runtimeStore.selectedReportId !== requestedReportId) return;
      // The report read by its id brings a row too: a mark that changes meanwhile is read once
      // the row is there.
      rowReads += 1;
      try {
        const fetched = await apiClient.getReport(requestedReportId);
        if (!isMounted || $runtimeStore.selectedReportId !== requestedReportId) return;
        if (fetched) {
          requestedReport = fetched;
          if (!items.some((i) => i.id === fetched.id)) {
            items = [...items, fetched];
          }
        }
      } catch {
        // Not found
      } finally {
        rowReads -= 1;
        readOwedMarks();
      }
    }

    if (!isMounted || $runtimeStore.selectedReportId !== requestedReportId) return;

    if (!requestedReport) {
      stayAtTheList($t('report.detail.not_found', { id: requestedReportId }));
    } else if (requestedReport.subject_deleted) {
      stayAtTheList(
        $t('report.detail.deleted_by_cleanup', {
          item: subjectLabelOf(requestedReport),
          date: reportDay(requestedReport),
        }),
      );
    } else if (!viewOfDetail(requestedReport.detail)) {
      stayAtTheList(
        $t(
          requestedReport.detail
            ? 'operator.reports.detail_unreadable'
            : 'operator.reports.no_detail',
          {
            id: requestedReport.id,
          },
        ),
      );
    } else {
      // The address already names the report: opening it writes no step of its own.
      void openDetail(requestedReport, 'replace');
    }
  }

  /** Shows the list with the reason why the report of the address does not open. */
  function stayAtTheList(reason: string): void {
    unresolvableReportNotice = reason;
    announceNavigation(reason);
    writeAddress({ route: 'reports' }, 'replace');
    runtimeStore.update((s) => ({ ...s, selectedReportId: null, currentRoute: 'reports' }));
  }

  onDestroy(() => {
    isMounted = false;
    if (clockTimer !== null) {
      clearInterval(clockTimer);
      clockTimer = null;
    }
    if (noticeTimer) {
      clearTimeout(noticeTimer);
      noticeTimer = null;
    }
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  function handleEvent(event: string, data: unknown) {
    // A report names its project and its epic by their marks, and only the read carries a mark.
    if (isMounted && changesIdentityMark(event)) {
      void readMarksAgain();
      return;
    }
    if (event === 'reset') {
      // The stream lost events: which reports they read or brought back is not known.
      if (!isMounted) return;
      // A reading under way can be answered after this read, and take a row away that it brought back.
      if (pendingReadIds.size > 0) isReadOwed = true;
      void loadReports();
      return;
    }
    if (!isMounted || !handlesReportsViewEvent(event)) return;
    if (event === REPORTS_EVENTS.SENT) {
      void addArrivedReport((data as { report_id?: string } | null)?.report_id);
    } else if (event === REPORTS_EVENTS.READ) {
      const ids = (data as { report_ids?: string[] } | null)?.report_ids ?? [];
      if (ids.length > 0) {
        // One read counts once, and the ids are taken before the list drops them. A report outside
        // the loaded page still counts: the server's unread count includes it, and a read of an
        // older report on another client must move the unread count too.
        const newlyRead = [...new Set(ids)].filter((id) => !countedReadIds.has(id));
        for (const id of newlyRead) countedReadIds.add(id);
        for (const id of ids) unreadInCountIds.delete(id);
        for (const id of ids.filter((read) => arriving.has(read))) readWhileArriving.add(id);
        if (isUndoing) for (const id of ids) readWhileUndoing.add(id);
        // The row of the open detail stays beside it, also where the report was unread again.
        if (activeReport && ids.includes(activeReport.id)) retainedReadIds[activeReport.id] = true;
        items = items.filter((i) => !ids.includes(i.id) || retainedReadIds[i.id]);
        unreadCount = Math.max(0, unreadCount - newlyRead.length);
        listEpoch++;
      } else {
        void loadReports();
      }
    } else {
      const ids = (data as { report_ids?: string[] } | null)?.report_ids ?? [];
      unreadEvents += 1;
      for (const id of ids) unreadAgainAt.set(id, unreadEvents);
      if (isUndoing) for (const id of ids) unreadWhileUndoing.add(id);
      putUnread(ids);
    }
  }

  /** The order the reports arrived in, by their id: a later one has the higher number. */
  const arrivalOrder = new Map<string, number>();
  let arrivals = 0;
  /** The arrivals whose report is being read. */
  const arriving = new Set<string>();
  /**
   * The arrivals a `report.read` named while their report was read. A list that is shown meanwhile
   * takes the marker of a counted read away, and this one stays until the arrival's read answers.
   */
  const readWhileArriving = new Set<string>();

  /**
   * Puts an arrived report into the list, the newest first, and announces it. The event names the
   * report and its origin; the report itself is read, and where it cannot be, the list is. It counts
   * from its arrival, so a read of it that is reported meanwhile takes the count back.
   *
   * Whether its row is put in and whether it is announced are two questions: a list that was asked
   * for after the arrival owns the rows, and an arrival it does not hold is still announced where
   * that list is a first page with older reports behind it, whose silence proves no read.
   *
   * @param reportId the report the event names
   */
  async function addArrivedReport(reportId: string | undefined): Promise<void> {
    if (!reportId) {
      void loadReports();
      return;
    }
    if (arriving.has(reportId) || items.some((shown) => shown.id === reportId)) return;
    arriving.add(reportId);
    arrivalOrder.set(reportId, ++arrivals);
    unreadCount++;
    unreadInCountIds.add(reportId);
    // A list on its way may be older than this report: it is read again instead of being shown.
    listEpoch++;
    const generation = loadGeneration;
    // The row brings its mark, like the rows of a list: a mark that changes meanwhile waits for it.
    rowReads += 1;
    try {
      const report = await apiClient.getReport(reportId).catch(() => null);
      if (!isMounted) return;
      if (!report?.id) {
        void loadReports();
        return;
      }
      if (countedReadIds.has(reportId) || readWhileArriving.has(reportId)) return;
      // Another read may have brought the row meanwhile. Where none did, a list that was asked for
      // after the arrival and is shown by now owns the rows: the snapshot of the arrival is not put
      // among them. Such a list says that the report is unread no more only where it is whole.
      if (!items.some((shown) => shown.id === reportId)) {
        const isBehindLaterList = shownGeneration > generation;
        if (isBehindLaterList && !hasOlder) return;
        if (!isBehindLaterList) insertArrival(report);
      }
      showArrivalNotice(report);
    } finally {
      arriving.delete(reportId);
      readWhileArriving.delete(reportId);
      rowReads -= 1;
      readOwedMarks();
    }
  }

  /** @param report the arrived report, which stands below those that arrived after it */
  function insertArrival(report: ReportItem): void {
    const order = arrivalOrder.get(report.id) ?? 0;
    const at = items.findIndex((shown) => (arrivalOrder.get(shown.id) ?? 0) < order);
    items = items.toSpliced(at < 0 ? items.length : at, 0, report);
  }

  /**
   * Shows the quiet notice of an arrival, coalescing the reports that arrive together.
   *
   * The notice is a polite live region: it never takes the focus, never ends a dialogue, and
   * leaves the tab title alone.
   *
   * @param report the report that arrived
   */
  function showArrivalNotice(report: ReportItem): void {
    noticeCount++;
    noticeFrom = fromLabel(report);
    noticeSubject = subjectOf(report);
    if (noticeTimer) clearTimeout(noticeTimer);
    noticeTimer = setTimeout(() => {
      noticeCount = 0;
      noticeTimer = null;
    }, 6000);
  }

  /**
   * @param report a report
   * @returns the deepest part of its origin, as the notice names it
   */
  function fromLabel(report: ReportItem): string {
    return (
      report.from?.plan ?? report.from?.epic ?? report.from?.project ?? $t('report.list.machine')
    );
  }

  /** @param reports reports a list served as unread, also where the event that said so was lost */
  function leaveNothingToTakeBack(reports: ReportItem[]): void {
    const again = new Set(reports.map((report) => report.id));
    if (isUndoing) for (const id of again) unreadWhileUndoing.add(id);
    withdrawUndo(again);
  }

  async function loadReports() {
    const generation = ++loadGeneration;
    const epochAtStart = listEpoch;
    rowReads += 1;
    // The refresh form of the loading pattern: a list that was ever on screen is not replaced by
    // skeletons — that would take the scroll position, the focus and an open row menu with it.
    // Only a read before the page was shown draws the skeletons.
    const hadRows = hasShownList;
    isLoading = !hadRows;
    refreshing = hadRows;
    loadError = null;
    // An undo that failed is still owed: a new list does not do it.
    if (failedUndo === null) actionError = '';
    try {
      const page: ReportsPage = await apiClient.getReports();
      // A newer read owns the list now: this answer is older than it, even though it arrived last.
      if (generation !== loadGeneration) return;
      // An event or a local mark-read mutation changed the list while the read was in flight; its
      // mutation is newer than this snapshot, so read again instead of putting the older list back.
      if (epochAtStart !== listEpoch) {
        void loadReports();
        return;
      }
      shownGeneration = generation;
      const served = page.items || [];
      const servedIds = new Set(served.map((fresh) => fresh.id));
      // A report served as unread is unread: a stream that lost events did not say so of the row
      // beside its open detail.
      const stale = served.filter(
        (fresh) => !fresh.read_at && retainedReadIds[fresh.id] && !pendingReadIds.has(fresh.id),
      );
      for (const { id } of stale) {
        delete retainedReadIds[id];
        countedReadIds.delete(id);
      }
      // Nor is there anything left to take back for it.
      leaveNothingToTakeBack(
        served.filter((fresh) => !fresh.read_at && !pendingReadIds.has(fresh.id)),
      );
      // A row read beside its open detail stays in the list even when a reload no longer serves it:
      // the runtime has marked it read, and the detail still shows it. Only closing the detail (or
      // opening another one) drops it ({@link flushRetainedReads}). Each retained row keeps its
      // place among the rows the reload still serves, so the newest-first order stands.
      // The same holds for a row that became unread again beside its open detail and lies behind the
      // first page.
      const openUnreadId =
        activeReport && !countedReadIds.has(activeReport.id) ? activeReport.id : null;
      const merged = [...served];
      for (const row of items) {
        const isKept = Boolean(retainedReadIds[row.id]) || row.id === openUnreadId;
        if (!isKept || servedIds.has(row.id)) continue;
        const successor = items
          .slice(items.indexOf(row) + 1)
          .find((later) => servedIds.has(later.id));
        const at = successor ? merged.findIndex((later) => later.id === successor.id) : -1;
        merged.splice(at < 0 ? merged.length : at, 0, row);
      }
      items = merged;
      // The reloaded count already includes every read this view counted, so those markers go.
      // A read whose response is still in flight keeps its marker: that response must not subtract
      // a read the fresh count already reflects.
      for (const id of [...countedReadIds]) {
        if (!pendingReadIds.has(id) && !retainedReadIds[id]) countedReadIds.delete(id);
      }
      unreadCount = page.unread_count ?? items.length;
      for (const row of items) {
        if (row.read_at) unreadInCountIds.delete(row.id);
        else unreadInCountIds.add(row.id);
      }
      hasOlder = page.has_older;
      olderCount = page.older_count;
      hasShownList = true;
      void refreshReportsCount();
    } catch (err: unknown) {
      if (generation !== loadGeneration) return;
      loadError = errorCodeOf(err);
    } finally {
      if (generation === loadGeneration) {
        isLoading = false;
        refreshing = false;
      }
      rowReads -= 1;
      readOwedMarks();
    }
  }

  /**
   * Retries a failed read and keeps the focus where it was: on the error's own heading while the
   * retry still shows one, or on the list. The button that carried the focus is gone once the retry
   * runs, and the browser drops the focus to the body then.
   */
  async function retryListLoad(): Promise<void> {
    await loadReports();
    await tick();
    const target =
      loadError !== null
        ? (loadErrorRegion?.querySelector<HTMLElement>('.error-state__title') ?? loadErrorRegion)
        : listHeading;
    target?.focus();
  }

  /**
   * Repeats the act the error line reports, or reloads the list where the failure was no act of its
   * own.
   */
  async function retryFailedAction(): Promise<void> {
    if (failedUndo !== null) {
      // One taking back runs at a time: the line stays until the one under way is answered.
      if (!isUndoing) await undoRead(failedUndo);
      return;
    }
    const action = retryAction;
    retryAction = null;
    actionError = '';
    await (action ?? loadReports)();
  }

  /** Counts the reads of the marks: the one asked for last is the one that is drawn. */
  let marksRead = 0;
  /** The reads on their way that bring rows: the list's and the one for the older reports. */
  let rowReads = 0;
  /** Whether a mark changed while such a read ran, which reads the marks when the last has ended. */
  let marksOwed = false;

  /** Reads the marks a row-bringing read left owed, once none of those reads runs any more. */
  function readOwedMarks(): void {
    if (!marksOwed || rowReads > 0 || !isMounted) return;
    marksOwed = false;
    void readMarksAgain();
  }

  /**
   * Reads the marks of the projects and epics the rows name again, and changes nothing else. The
   * rows stay as they are: the older ones that were shown and a row kept beside its open detail
   * are neither dropped nor read for their state. The marks come from the reports the runtime
   * serves now, and for a project or an epic none of them names any more, from the project itself.
   */
  async function readMarksAgain(): Promise<void> {
    if (rowReads > 0) {
      // A read that brings rows is on its way and may have been answered before the mark
      // changed: the marks are read once it has put its rows on screen.
      marksOwed = true;
      return;
    }
    const read = ++marksRead;
    const projectMarks = new Map<string, IdentityMarkRecord | null>();
    const epicMarks = new Map<string, IdentityMarkRecord | null>();
    const epicKey = (project: string, epic: string): string => `${project}\n${epic}`;
    const pages = await Promise.all([
      apiClient.getReports().catch(() => null),
      olderShown ? apiClient.getReports(true).catch(() => null) : null,
    ]);
    for (const row of pages.flatMap((page) => page?.items ?? [])) {
      const project = row.from?.project;
      if (!project) continue;
      projectMarks.set(project, row.from?.project_mark ?? null);
      if (row.from?.epic)
        epicMarks.set(epicKey(project, row.from.epic), row.from.epic_mark ?? null);
    }
    const unread = new Set<string>();
    for (const row of items) {
      const project = row.from?.project;
      if (!project) continue;
      const epic = row.from?.epic;
      if (!projectMarks.has(project) || (epic && !epicMarks.has(epicKey(project, epic)))) {
        unread.add(project);
      }
    }
    await Promise.all(
      [...unread].map(async (project) => {
        const detail = await apiClient.getProjectDetail(project).catch(() => null);
        if (!detail) return;
        projectMarks.set(project, detail.mark ?? null);
        for (const epic of detail.epics ?? []) {
          epicMarks.set(epicKey(project, epic.epic_id), epic.mark ?? null);
        }
      }),
    );
    if (!isMounted || read !== marksRead) return;
    items = items.map((row) => {
      const project = row.from?.project;
      if (!row.from || !project || !projectMarks.has(project)) return row;
      const epic = row.from.epic ? epicKey(project, row.from.epic) : null;
      return {
        ...row,
        from: {
          ...row.from,
          project_mark: projectMarks.get(project) ?? null,
          epic_mark:
            epic && epicMarks.has(epic) ? (epicMarks.get(epic) ?? null) : row.from.epic_mark,
        },
      };
    });
  }

  async function loadOlder() {
    isLoadingOlder = true;
    rowReads += 1;
    try {
      const page: ReportsPage = await apiClient.getReports(true);
      olderShown = true;
      const existingIds = new Set(items.map((i) => i.id));
      // The page may be older than a read that was counted while it was on its way: a report that
      // was read meanwhile is not put back among the unread ones.
      const newItems = (page.items || []).filter(
        (i) => !existingIds.has(i.id) && !countedReadIds.has(i.id),
      );
      items = [...items, ...newItems];
      for (const item of newItems) {
        if (!item.read_at) unreadInCountIds.add(item.id);
      }
      hasOlder = page.has_older;
      olderCount = page.older_count;
    } catch (err: unknown) {
      sayFailed(actFailureText(err, $t('report.list.older_failed')), loadOlder);
    } finally {
      isLoadingOlder = false;
      rowReads -= 1;
      readOwedMarks();
    }
  }

  /**
   * Marks a report read.
   *
   * In the list beside the detail the row stays, marked read, so the detail keeps its selected row
   * beside it; {@link flushRetainedReads} drops it once the detail closes.
   *
   * The retained marker is set before the request rather than after it: the runtime can emit
   * `report.read` while the mark-read request is still in flight, and a marker set afterwards
   * would let that event filter out the row the detail is showing. A failed request removes the
   * marker again, so the row returns to unread; closing the detail before the request settles
   * keeps the row until the outcome is known.
   *
   * Every read is in flight until its response settles, retained or not, so a reload that lands
   * before the response keeps the read accounted for instead of counting it twice.
   *
   * @param item the report to read
   * @param retain whether the row stays in the list until the detail closes
   * @param marking the place among the operator's markings, where the reading is one; opening a
   *                detail is none and cannot be taken back
   */
  async function markRead(item: ReportItem, retain = false, marking = 0) {
    // A report the runtime served as read (one opened by its address again) moves no count either.
    const alreadyRead = Boolean(retainedReadIds[item.id]) || Boolean(item.read_at);
    const since = unreadEvents;
    holdPendingRead(item.id);
    if (retain) retainedReadIds[item.id] = true;
    try {
      const answer = await apiClient.markReportRead(item.id);
      if (marking > 0) {
        // The runtime says whether this act read it: another device can have read it before, and its
        // event may not have come yet.
        const read = answer.report_ids ?? (answer.marked_count === 1 ? [item.id] : []);
        offerUndo(marking, stillRead(read, since), answer.marked_count);
      }
      listEpoch++;
      // The read event and this response report the same read. Whichever arrives first counts it,
      // and the other finds the marker and leaves the unread count alone. A row already read beside
      // its detail was counted when it was read; marking it read again moves no count.
      if (!alreadyRead && !countedReadIds.has(item.id)) {
        countedReadIds.add(item.id);
        unreadCount = Math.max(0, unreadCount - 1);
      }
      unreadInCountIds.delete(item.id);
      releasePendingRead(item.id);
      if (retain) {
        // The detail may have closed while the request was in flight; a row no longer beside an
        // open detail goes as read now.
        const stillSelected = activeDetailPlanId !== null && planIdOf(item) === activeDetailPlanId;
        if (!stillSelected) dropRetainedRow(item.id);
      } else {
        items = items.filter((i) => i.id !== item.id);
      }
      void refreshReportsCount();
    } catch (err: unknown) {
      releasePendingRead(item.id);
      // A read the runtime has already reported stays read, and a row another request still holds
      // keeps its marker: only a read nobody else holds and nobody reported returns to unread.
      const stillHeld = (pendingReadIds.get(item.id) ?? 0) > 0;
      if (retainedReadIds[item.id] && !countedReadIds.has(item.id) && !stillHeld) {
        delete retainedReadIds[item.id];
        retainedReadIds = { ...retainedReadIds };
      }
      sayFailed(actFailureText(err, $t('report.list.mark_read_failed')), () =>
        markRead(item, retain, marking > 0 ? ++markings : 0),
      );
      settleRetainedReads();
    }
  }

  /**
   * Marks every shown report read and takes the resulting list and count from the server.
   *
   * The shown ids are marked in flight before the request, so a reload that lands first keeps a
   * read it has already counted and the response cannot subtract that read a second time. The count
   * itself is subtracted only when the response settles. A failed request cannot unmake a read the
   * runtime has already reported: such a row stays read. The first page of the unread list is then
   * reloaded after a success, so the server is the authority on what is left and the retained open
   * row stays beside its detail through the reload.
   *
   * A report opened through `?plan=` is shown and retained without ever being read beside its
   * detail, so it is counted by this request exactly like every other shown report.
   */
  async function markAllShownRead() {
    if (isMarkingAll || matchingItems.length === 0) return;
    const shownIds = matchingItems.map((i) => i.id);
    const unreadIds = matchingItems
      .filter((i) => !i.read_at && !countedReadIds.has(i.id))
      .map((i) => i.id);
    await markReportsRead(shownIds, unreadIds);
  }

  /**
   * Marks the given reports read. The ids are fixed by the press that started the act, so a retry
   * marks the same set even when the filter cleared or a report arrived meanwhile.
   *
   * @param shownIds the reports the press marked
   * @param unreadIds those the page held as unread at the press
   */
  async function markReportsRead(shownIds: string[], unreadAtPress: string[]) {
    if (isMarkingAll || shownIds.length === 0) return;
    isMarkingAll = true;
    const marking = ++markings;
    const since = unreadEvents;
    const shownIdSet = new Set(shownIds);
    const unreadIds = shownIds.filter((id) => {
      if (countedReadIds.has(id)) return false;
      const row = items.find((entry) => entry.id === id);
      if (row) return !row.read_at;
      return unreadAtPress.includes(id) || unreadAgainAt.has(id);
    });
    for (const id of shownIds) holdPendingRead(id);

    // Pre-mark retention for the open report among shown items before the network request
    // so an early report.read event does not discard it while in flight.
    let preMarkedRetention = false;
    if (activeDetailPlanId !== null) {
      for (const item of items) {
        if (
          shownIdSet.has(item.id) &&
          planIdOf(item) === activeDetailPlanId &&
          !retainedReadIds[item.id]
        ) {
          retainedReadIds[item.id] = true;
          preMarkedRetention = true;
        }
      }
      if (preMarkedRetention) {
        retainedReadIds = { ...retainedReadIds };
      }
    }

    let failed = false;
    let failure: unknown;
    try {
      const answer = await apiClient.markAllReportsRead(shownIds);
      // Another client may have read some of them before. Where the runtime does not name those this
      // act read, they are known only if every shown one was unread here and it read them all; a guess
      // could make another client's reading undone, so otherwise nothing is offered.
      const areAllMarked =
        unreadIds.length === shownIds.length && answer.marked_count === shownIds.length;
      const marked = answer.report_ids ?? (areAllMarked ? shownIds : []);
      offerUndo(
        marking,
        stillRead(marked, since),
        answer.report_ids?.length ?? answer.marked_count,
      );
      // Count every shown read the view has not counted yet, the retained open row included. The
      // `report.read` event and this response report the same read; the marker the event set keeps
      // whichever arrives first from counting it twice.
      const newlyRead = shownIds.filter((id) => !countedReadIds.has(id));
      for (const id of newlyRead) countedReadIds.add(id);
      const newlyCounted = newlyRead.filter((id) => unreadInCountIds.has(id));
      for (const id of newlyCounted) unreadInCountIds.delete(id);
      unreadCount = Math.max(0, unreadCount - newlyCounted.length);

      for (const item of items) {
        if (!shownIdSet.has(item.id)) continue;
        const stillSelected = activeDetailPlanId !== null && planIdOf(item) === activeDetailPlanId;
        if (stillSelected) {
          retainedReadIds[item.id] = true;
        } else {
          delete retainedReadIds[item.id];
        }
      }
      retainedReadIds = { ...retainedReadIds };
      items = items.filter((i) => !shownIdSet.has(i.id) || Boolean(retainedReadIds[i.id]));

      // Take the first unread page and its count from the server after the request. A reload that
      // was already in flight now cannot make this act subtract the same read twice.
      await loadReports();
    } catch (err: unknown) {
      failed = true;
      failure = err;
    } finally {
      for (const id of shownIds) releasePendingRead(id);
      // After the release, which can read the list again: a read takes the failure said before away.
      if (failed) {
        sayFailed(actFailureText(failure, $t('report.list.mark_all_failed')), () =>
          markReportsRead(shownIds, unreadIds),
        );
      }
      if (failed) {
        // Clear any unconfirmed retention marker once the last hold on it settles on failure,
        // keeping markers for reads already confirmed by the runtime or still held by another act.
        let cleared = false;
        for (const id of shownIds) {
          if (retainedReadIds[id] && !countedReadIds.has(id) && !pendingReadIds.has(id)) {
            delete retainedReadIds[id];
            cleared = true;
          }
        }
        if (cleared) {
          retainedReadIds = { ...retainedReadIds };
        }
      }
      isMarkingAll = false;
      // A detail that closed while the act ran leaves no row to keep beside it: the outcome is
      // known now, so a retained row without an open detail goes.
      settleRetainedReads();
    }
  }

  /**
   * Opens a report's detail and records the plan on the route, so a plain visit to Reports
   * closes it the same way it closes a detail reached by its query.
   *
   * @param planId the plan whose completion report to show
   * @param reportId the report that is opened, where the caller knows it
   * @param intent whether the address is a step of the history: the operator's opening of a report
   *               from the list is one (`navigation.adoc#url`), every other writing replaces
   */
  function showDetail(planId: string, reportId?: string, intent: WriteIntent = 'replace'): void {
    activeDetailPlanId = planId;
    // A row the previous detail read has no detail of its own any more; it goes unless its own read
    // request is still in flight, whose outcome decides whether it goes or comes back as unread.
    for (const id of Object.keys(retainedReadIds)) {
      if (pendingReadIds.has(id)) continue;
      const row = items.find((item) => item.id === id);
      if (!row || planIdOf(row) !== planId) dropRetainedRow(id);
    }
    syncedRouteReportPlan = planId;
    // The address of the report names the report, not the plan: the route and the report id are
    // kept in the store so the writer reproduces the same address, and the address is replaced
    // with it now that the row is known.
    const report = reportId
      ? (items.find((item) => item.id === reportId) ??
        items.find((item) => planIdOf(item) === planId))
      : items.find((item) => planIdOf(item) === planId);
    const effectiveReportId = reportId ?? report?.id ?? null;
    activeDetailReportId = effectiveReportId;
    openedReportId = effectiveReportId;
    runtimeStore.update((s) => ({
      ...s,
      selectedReportDetailPlanId: planId,
      selectedReportId: effectiveReportId,
      currentRoute: 'report',
    }));
    if (effectiveReportId) {
      writeAddress({ route: 'report', reportId: effectiveReportId }, intent);
    }
  }

  /**
   * @param report a report
   * @returns its subject in the chosen language, written from its kind and its values; the served
   *          subject where the catalogue has no text for the kind or a value is missing
   */
  function subjectOf(report: ReportItem): string {
    return reportSubject(report, { t: $t, has: hasMessage });
  }

  /**
   * The name a row leads its subject with. The subject of a plan or an epic that ended says only
   * how it ended (`ended: merged (#214)`), so the row's own cell names it (reports.adoc, What
   * Reports There Are); every other subject names what it is about itself.
   *
   * @param report a report
   * @returns the plan or the epic that ended, or `null` where the subject names its own
   */
  function ownNameOf(report: ReportItem): string | null {
    const named =
      report.kind === 'plan.ended' ? 'plan' : report.kind === 'epic.ended' ? 'epic' : null;
    if (named === null) return null;
    const fromParams = report.subject_params?.[named];
    return (
      report.from?.[named] || (typeof fromParams === 'string' && fromParams ? fromParams : null)
    );
  }

  /**
   * @param report a report
   * @returns its subject as one line that stands alone, led by the name its row leads with
   */
  function lineOf(report: ReportItem): string {
    const name = ownNameOf(report);
    const subject = subjectOf(report);
    return name && subject ? `${name} ${subject}` : subject;
  }

  /**
   * @param report a report
   * @returns the kind of the report's subject
   */
  function subjectKindOf(report: ReportItem): string {
    if (report.subject_kind) return report.subject_kind;
    if (report.kind?.startsWith('system.cleanup')) return 'cleanup';
    if (report.kind?.startsWith('source.')) return 'start';
    return report.kind?.split('.')[0] || 'plan';
  }

  /**
   * @param report a report
   * @returns whether its detail is offered at all
   */
  function hasDetail(report: ReportItem): boolean {
    return Boolean(report.subject_deleted) || viewOfDetail(report.detail) !== null;
  }

  /**
   * @param report a report
   * @returns the kind of its subject, for the row's leading KindMark
   */
  function kindMarkOf(report: ReportItem): Kind {
    if (report.kind?.startsWith('system.')) return 'machine';
    const kind = subjectKindOf(report);
    if (kind === 'cleanup') return 'machine';
    if (kind === 'project') return 'project';
    if (kind === 'epic') return 'epic';
    if (kind === 'decision') return 'decision';
    if (kind === 'plan' || kind === 'plan_completed') return 'plan';
    if (report.from?.plan) return 'plan';
    if (report.from?.epic) return 'epic';
    if (report.from?.project) return 'project';
    return 'report';
  }

  /**
   * @param report a report
   * @returns the plan id its kind names, where it names one
   */
  function planIdOf(report: ReportItem): string | null {
    const detail = viewOfDetail(report.detail);
    if (detail?.view === 'completion' || detail?.view === 'plan') return detail.id;
    if (report.from?.plan) return report.from.plan;
    const params = report.subject_params ?? {};
    const fromParams = params['plan'];
    return typeof fromParams === 'string' && fromParams.length > 0 ? fromParams : null;
  }

  /**
   * @param report a report
   * @returns the cleanup item its subject names, where it names one
   */
  function cleanupItemOf(report: ReportItem): string | null {
    const params = report.subject_params ?? {};
    for (const key of ['item', 'candidate', 'plan', 'epic']) {
      const value = params[key];
      if (typeof value === 'string' && value.length > 0) return value;
    }
    return null;
  }

  /**
   * Opens a report's detail and reads the report in the same act.
   *
   * A detail that is another view leaves this page: a form with unsaved changes asks first, and
   * until the operator has chosen to leave nothing of the opening happens. The report stays unread
   * and no item of the cleanup is marked.
   *
   * @param item the report to open
   * @param intent how the address of a report opened beside the list is written; left out, the
   *               operator opened it from the list: the first one is a step of the history, so
   *               Back returns to the list, and another one beside it replaces its sibling
   */
  async function openDetail(item: ReportItem, intent?: WriteIntent) {
    if (item.subject_deleted) return;
    const detail = viewOfDetail(item.detail);
    // Nothing opens, so nothing is read: _Mark read_ is the act of such a report.
    if (!detail) return;
    if (detail.view !== 'completion' && !passesLeaveGuards(() => void openDetail(item, intent))) {
      return;
    }

    // Opening the details reads the report, in the same act. The list beside the detail keeps the
    // row it read in place, so it does not lose its selection.
    void markRead(item, detail.view === 'completion');

    switch (detail.view) {
      case 'completion':
        showDetail(
          detail.id,
          item.id,
          intent ?? (activeDetailPlanId === null ? 'push' : 'replace'),
        );
        break;
      case 'plan':
        navigateTo('plan', { planId: detail.id });
        break;
      case 'epic':
        navigateTo('epic', { epicId: detail.id });
        break;
      case 'project':
        openProjectInExplorer(detail.id);
        break;
      case 'start':
        navigateTo('start', { projectId: item.from?.project });
        break;
      case 'cleanup':
        runtimeStore.update((s) => ({
          ...s,
          cleanupHighlightItemId: cleanupItemOf(item),
        }));
        navigateTo('cleanup');
        break;
      case 'decisions':
        navigateTo('decisions');
        break;
      case 'system':
        navigateTo('system');
        break;
    }
  }

  /**
   * @param report a report
   * @returns the accessible name of its actions menu, carrying its origin and subject so two
   *          reports with the same subject text still differ
   */
  function rowMenuLabel(report: ReportItem): string {
    const subject = subjectOf(report).trim();
    const origin = fromLabel(report);
    return subject
      ? `${$t('report.list.row_menu')}: ${origin}: ${subject}`
      : `${$t('report.list.row_menu')}: ${origin}`;
  }

  /**
   * Chosen from the row menu: mark the report read.
   *
   * The row leaves the list when the read settles; the focus then moves to the next row's menu, the
   * previous one's, or the heading, so a keyboard operator keeps their place.
   *
   * @param item the report the act names
   */
  async function chooseMarkRead(item: ReportItem): Promise<void> {
    const cards = Array.from(document.querySelectorAll<HTMLElement>('.report-card'));
    const index = cards.findIndex((card) => card.dataset.reportId === item.id);
    const successor =
      cards[index + 1]?.querySelector<HTMLElement>('[data-testid="report-row-menu"]') ??
      cards[index - 1]?.querySelector<HTMLElement>('[data-testid="report-row-menu"]');

    // A row beside its open detail keeps its place, whether its menu repeats the read or reads it
    // again after it became unread.
    const staysBesideDetail = Boolean(retainedReadIds[item.id]) || activeReport?.id === item.id;
    await markRead(item, staysBesideDetail, ++markings);

    const remaining = Array.from(document.querySelectorAll<HTMLElement>('.report-card'));
    const row = remaining.find((card) => card.dataset.reportId === item.id);
    if (row) {
      // The read failed: the row is still there, and its own control takes the focus back.
      row.querySelector<HTMLElement>('[data-testid="report-row-menu"]')?.focus();
      return;
    }
    // A read event can remove the successor row while the request settles; a detached control
    // cannot take the focus, so the heading is the fallback.
    const target = successor?.isConnected
      ? successor
      : document.querySelector<HTMLElement>('.reports-heading');
    target?.focus();
  }

  /**
   * @param report a report
   * @returns the name the deleted-subject explanation uses
   */
  function subjectLabelOf(report: ReportItem): string {
    return report.from?.plan ?? report.from?.epic ?? subjectOf(report);
  }

  function formatReportTime(item: ReportItem): string {
    const now = new Date(clock);
    const created = formatInstant(item.created_at, 'relative', $currentLocale, now);
    const isSentLater = Boolean(
      item.sent_at && item.created_at && item.sent_at !== item.created_at,
    );

    if (isSentLater) {
      const sent = formatInstant(item.sent_at, 'short', $currentLocale, now) || item.sent || '';
      return `${created} · ${$t('report.list.sent_at', { time: sent })}`;
    }
    return created;
  }

  /**
   * Measures the report bodies whenever the list container is mounted, so a list that comes back
   * after the detail closed on a narrow container offers its clamp controls again.
   *
   * @param node the list container
   */
  function measureWhenMounted(node: HTMLElement): void {
    void node;
    measureOverflow();
  }

  /**
   * @param item a report
   * @returns the moment itself, for the row's hover advisory
   */
  function reportMoment(item: ReportItem): string {
    return formatInstant(item.created_at, 'short', $currentLocale, new Date(clock));
  }

  /**
   * @param item a report
   * @returns the day the report was made, in the interface language
   */
  function reportDay(item: ReportItem): string {
    return formatDay(item.created_at, $currentLocale);
  }
  /**
   * @param report a report
   * @param open   whether the body is open
   * @returns the toggle's accessible name, carrying its origin and subject so two reports with the
   *          same subject text still differ
   */
  function bodyToggleLabel(report: ReportItem, open: boolean): string {
    const action = $t(open ? 'report.body.less' : 'report.body.more');
    const subject = subjectOf(report).trim();
    const origin = fromLabel(report);
    return subject ? `${action}: ${origin}: ${subject}` : `${action}: ${origin}`;
  }
</script>

<svelte:window onresize={handleWindowResize} />

<div class="reports-view" data-testid="reports-view" bind:this={frame}>
  <TriagePage
    levels={reportLevels}
    label={$t('report.list.title')}
    column={listColumn}
    object={activeDetailPlanId === null ? undefined : objectColumn}
  />
</div>

{#snippet listColumn()}
  {@render listPane()}
{/snippet}

{#snippet objectColumn()}
  {@render detailPane()}
{/snippet}

{#snippet listPane()}
  <div class="reports-container" use:measureWhenMounted>
    <!-- Header -->
    <header class="reports-header">
      <div class="reports-header__title-row">
        <!-- One head line: the count belongs to the title and never stands apart from it. -->
        <div class="reports-header__title">
          {#if !isNarrow || activeDetailPlanId === null}
            <h1 class="reports-heading" tabindex="-1" bind:this={listHeading}>
              {$t('report.list.title')}
            </h1>
          {:else}
            <h2 class="reports-heading" tabindex="-1" bind:this={listHeading}>
              {$t('report.list.title')}
            </h2>
          {/if}
          {#if unreadCount > 0}
            <span class="unread-count__sep" aria-hidden="true">·</span>
            <span class="unread-count" data-testid="unread-count">
              {$t('report.list.unread', { count: unreadCount })}
            </span>
          {/if}
        </div>
        <div class="reports-header__actions">
          {#if undoable !== null}
            <Button
              variant="ghost"
              size="sm"
              data-testid="reports-undo"
              onclick={() => undoRead(undoable)}
              title={$t('report.action.undo_read.title')}
              aria-disabled={isUndoing ? 'true' : undefined}
              aria-busy={isUndoing ? 'true' : undefined}
            >
              {$t('report.action.undo_read')}
            </Button>
          {/if}
          {#if hasUnreadShown}
            <Button
              variant="secondary"
              size="sm"
              onclick={markAllShownRead}
              title={$t('report.action.mark_all_read.title')}
              aria-disabled={isMarkingAll ? 'true' : undefined}
              aria-busy={isMarkingAll ? 'true' : undefined}
            >
              {#if isMarkingAll}
                <span class="mark-all-cue" data-testid="mark-all-busy" aria-hidden="true"></span>
              {/if}
              {$t('report.action.mark_all_read')}
            </Button>
          {/if}
        </div>
      </div>
      {#if items.length > 0}
        <div class="reports-filter" data-testid="reports-filter">
          <FilterInput
            value={query}
            label={$t('common.filter.label', { what: $t('report.list.title') })}
            placeholder={$t(
              hasRoomForLongHint ? 'report.filter.placeholder' : 'common.filter.placeholder',
            )}
            resultCount={isFiltered ? matchingItems.length : undefined}
            onchange={(value) => (query = value)}
          />
        </div>
      {/if}
    </header>

    {#if actionError}
      <div class="error-line" role="alert">
        <p>{actionError}</p>
        <Button variant="ghost" size="sm" onclick={retryFailedAction}>
          {$t('common.action.retry')}
        </Button>
      </div>
    {/if}

    {#if unresolvableReportNotice}
      <div class="error-line" role="alert" data-testid="unresolvable-report-notice">
        <p>{unresolvableReportNotice}</p>
      </div>
    {/if}

    <p class="reports-refreshing" role="status" aria-live="polite" data-testid="reports-refreshing">
      {refreshing ? $t('report.list.loading') : ''}
    </p>
    {#if loadError !== null && items.length > 0}
      <div
        class="reports-error"
        data-testid="reports-error"
        bind:this={loadErrorRegion}
        tabindex="-1"
      >
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={retryListLoad}
          titleLevel={2}
        />
      </div>
    {/if}

    {#if isLoading && items.length === 0}
      <div class="loading-state">
        <Skeleton shape="card" rows={3} label={$t('report.list.loading')} />
      </div>
    {:else if loadError !== null && items.length === 0}
      <!-- An error that arrived before the list was ever served is the page's own state: static. -->
      <div bind:this={loadErrorRegion} tabindex="-1">
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={retryListLoad}
          titleLevel={2}
          announce={hasShownList}
        />
      </div>
    {:else if items.length === 0}
      <EmptyState
        title={$t('report.list.empty.title')}
        message={$t('report.list.empty.message')}
        mascot="all-clear"
        titleLevel={2}
      />
    {:else if matchingItems.length === 0}
      <EmptyState
        title={$t('common.filter.empty')}
        message={$t('report.filter.no_matches')}
        icon="act.search"
        titleLevel={2}
        testid="report-filter-empty"
      />
    {:else}
      <!-- Grouped List -->
      <div class="reports-tree">
        {#each groupedReports as pGroup (pGroup.key)}
          <section class="project-section">
            <h2 class="project-header">
              {#if pGroup.isMachine}
                <KindMark kind="machine" wordHidden />
              {:else}
                <SubjectMark kind="project" mark={pGroup.mark} decorative />
              {/if}
              <span class="project-title">
                {pGroup.isMachine ? $t('report.list.machine') : pGroup.key}
              </span>
            </h2>

            <div class="project-content">
              <!-- Epic groups -->
              {#each Object.entries(pGroup.epicGroups) as [epicName, epicItems] (epicName)}
                <div class="epic-section">
                  <h3 class="epic-header">
                    <SubjectMark
                      kind="epic"
                      mark={pGroup.epicMarks[epicName]}
                      projectMark={pGroup.mark}
                      decorative
                    />
                    <span class="epic-title">{epicName}</span>
                  </h3>
                  <div class="items-list list-rows">
                    {#each epicItems as item (item.id)}
                      {@render reportCard(item)}
                    {/each}
                  </div>
                </div>
              {/each}

              <!-- Plan items under project without epic -->
              {#if pGroup.planItems.length > 0}
                <div class="items-list list-rows">
                  {#each pGroup.planItems as item (item.id)}
                    {@render reportCard(item)}
                  {/each}
                </div>
              {/if}

              <!-- Project-level items -->
              {#if pGroup.projectItems.length > 0}
                <div class="items-list list-rows">
                  {#each pGroup.projectItems as item (item.id)}
                    {@render reportCard(item)}
                  {/each}
                </div>
              {/if}
            </div>
          </section>
        {/each}
      </div>
    {/if}

    <!-- Pagination -->
    {#if hasOlder && !isLoading && loadError === null}
      {#if isFiltered}
        <p class="loaded-only-hint" data-testid="loaded-only-hint">
          {$t('report.filter.loaded_only')}
        </p>
      {/if}
      <div class="pagination-bar">
        <Button
          variant="secondary"
          disabled={isLoadingOlder}
          shortcut="reports.page_next"
          onclick={loadOlder}
          title={$t('report.list.show_older.title')}
        >
          {#if isLoadingOlder}
            {$t('report.list.loading_older')}
          {:else if olderCount > 0}
            {$t('report.list.show_older', { count: olderCount })}
          {:else}
            {$t('report.list.show_older_plain')}
          {/if}
        </Button>
      </div>
    {/if}
  </div>
{/snippet}

{#snippet detailPane()}
  {#if activeDetailPlanId}
    {#key activeDetailPlanId}
      <CompletionReportView planId={activeDetailPlanId} titleLevel={isNarrow ? 1 : 2} />
    {/key}
  {/if}
{/snippet}

{#snippet reportCard(item: ReportItem)}
  {@const isActive =
    activeDetailPlanId !== null &&
    (activeDetailReportId
      ? item.id === activeDetailReportId
      : activeDetailPlanId === planIdOf(item))}
  {@const unread = isUnread(item)}
  <article
    class="report-card list-row"
    class:report-card--deleted={item.subject_deleted}
    class:report-card--active={isActive}
    class:report-card--unread={unread}
    aria-current={isActive ? 'true' : undefined}
    data-report-id={item.id}
    data-unread={unread ? 'true' : 'false'}
  >
    <div class="report-card__header">
      <span class="report-card__lead">
        <!-- A report about the project or the epic itself is led by that one's mark. Its subject is
             the report's own line, not the name, so the letters are the mark's name here. -->
        {#if kindMarkOf(item) === 'project'}
          <SubjectMark kind="project" mark={item.from?.project_mark} />
        {:else if kindMarkOf(item) === 'epic'}
          <SubjectMark
            kind="epic"
            mark={item.from?.epic_mark}
            projectMark={item.from?.project_mark}
          />
        {:else}
          <KindMark kind={kindMarkOf(item)} wordHidden />
        {/if}
        {#if ownNameOf(item)}
          <span
            class="report-card__own-name"
            class:report-card__subject--unread={unread}
            data-testid="report-own-name">{ownNameOf(item)}</span
          >
        {/if}
        <span class="report-card__subject" class:report-card__subject--unread={unread}>
          {subjectOf(item)}
        </span>
      </span>
      <div class="report-card__tail">
        <span
          class="report-card__read-state"
          data-testid={unread ? 'report-unread-state' : 'report-read-state'}
        >
          <StatusLabel
            tone={unread ? 'running' : 'neutral'}
            label={unread ? $t('report.state.unread') : $t('report.state.read')}
          />
        </span>
        <span class="item-time text-muted" title={reportMoment(item)}>{formatReportTime(item)}</span
        >
        <div class="report-card__menu">
          <RowMenu
            icon="act.more"
            size="sm"
            data-testid="report-row-menu"
            label={rowMenuLabel(item)}
            advisory={$t('report.list.row_menu.title')}
            items={[
              {
                id: 'mark-read',
                label: $t('report.action.mark_read'),
                title: $t('report.action.mark_read.title'),
                onclick: () => chooseMarkRead(item),
              },
            ]}
          />
        </div>
      </div>
    </div>

    <!-- A paragraph: its links are links in running text, which take the height of their line. -->
    <p class="report-from mono">
      {#if item.from?.project}
        <Link
          href={pathForRoute('project', { projectId: item.from.project }) ?? ''}
          label={item.from.project}
        />
      {:else}
        <span class="text-muted">{$t('report.list.machine')}</span>
      {/if}
      {#if item.from?.epic}
        <span class="path-sep" aria-hidden="true">›</span>
        <Link
          href={pathForRoute('epic', { epicId: item.from.epic }) ?? ''}
          label={item.from.epic}
        />
      {/if}
      {#if item.from?.plan}
        <span class="path-sep" aria-hidden="true">›</span>
        <Link
          href={pathForRoute('plan', { planId: item.from.plan }) ?? ''}
          label={item.from.plan}
        />
      {/if}
    </p>

    {#if item.body || item.summary}
      {@const bodyOpen = Boolean(shownBodies[item.id])}
      <div
        class="report-card__body text-muted"
        class:report-card__body--clamped={!bodyOpen}
        data-model-text
      >
        {item.body || item.summary}
      </div>
      {#if overflowingBodies.has(item.id)}
        <div class="report-card__body-toggle">
          <Button
            variant="secondary"
            size="sm"
            aria-expanded={bodyOpen}
            aria-label={bodyToggleLabel(item, bodyOpen)}
            onclick={() => (shownBodies[item.id] = !bodyOpen)}
          >
            {bodyOpen ? $t('report.body.less') : $t('report.body.more')}
          </Button>
        </div>
      {/if}
    {/if}

    {#if hasDetail(item)}
      <div class="report-card__actions">
        <Button
          variant="secondary"
          size="sm"
          data-testid="report-details"
          disabled={item.subject_deleted}
          showReason={false}
          disabledReason={item.subject_deleted
            ? $t('report.action.details.deleted.title', {
                item: subjectLabelOf(item),
                date: reportDay(item),
              })
            : undefined}
          title={$t('report.action.details.title')}
          onclick={() => openDetail(item)}
        >
          {$t('report.action.details')}
        </Button>
        {#if item.subject_deleted}
          <span class="deleted-note text-muted">
            {$t('report.detail.deleted_by_cleanup', {
              item: subjectLabelOf(item),
              date: reportDay(item),
            })}
          </span>
        {/if}
      </div>
    {/if}
  </article>
{/snippet}

<div class="arrival-notice" role="status" aria-live="polite" data-testid="report-arrival-notice">
  {#if noticeCount === 1}
    {$t('report.notice.one', { from: noticeFrom, subject: noticeSubject })}
  {:else if noticeCount > 1}
    {$t('report.notice.many', { count: noticeCount, from: noticeFrom })}
  {/if}
</div>

<Toast
  open={isToastOpen}
  message={toastText}
  actionLabel={isToastOfMarking && undoable !== null ? $t('report.action.undo_read') : undefined}
  onAction={() => undoRead(undoable)}
  onDismiss={() => (isToastOpen = false)}
/>

<style>
  /* The triage template owns the page's width and its split; the view owns its items. */
  .reports-view {
    inline-size: 100%;
    min-inline-size: 0;
    /* A lens: it takes the height the frame's content leaves and no more, and hands it to the
       column engine, whose columns scroll on their own (`navigation.adoc#window`). */
    display: flex;
    flex-direction: column;
    flex: 1 1 0;
    min-block-size: 0;
  }

  .reports-container {
    min-inline-size: 0;
    padding-inline: var(--space-4);
  }

  .reports-header__actions {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    flex-wrap: wrap;
  }

  .reports-filter {
    margin-block-start: var(--space-3);
  }

  /* The mark-all act keeps its place in the tab order (aria-disabled, never native disabled); the
     spinner is the visible cue that the request is still running. */
  .mark-all-cue {
    display: inline-block;
    inline-size: 0.85em;
    block-size: 0.85em;
    margin-inline-end: var(--space-2);
    border: 2px solid currentColor;
    border-right-color: transparent;
    border-radius: 50%;
    vertical-align: -0.1em;
    animation: mark-all-spin 0.75s linear infinite;
  }

  @keyframes mark-all-spin {
    to {
      transform: rotate(360deg);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .mark-all-cue {
      animation: none;
    }
  }

  .loaded-only-hint {
    margin: var(--space-4) 0 0 0;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .reports-header {
    margin-bottom: var(--space-4);
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-4);
  }

  .arrival-notice {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  .reports-header__title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-3);
  }

  .reports-header__title {
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    column-gap: var(--space-2);
    min-inline-size: 0;
  }

  .unread-count__sep {
    color: var(--color-text-muted);
  }

  .reports-heading {
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0;
  }

  /* The unread count is text, not a pill: the design system names a state in words. */
  .unread-count {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .error-line {
    background: var(--color-danger-subtle);
    border: 1px solid var(--color-danger);
    color: var(--color-danger);
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    margin-bottom: var(--space-4);
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: var(--space-3);
  }

  .error-line p {
    margin: 0;
  }

  .loading-state {
    padding: var(--space-4) 0;
  }

  /* The quiet cue of a refresh: the rows stay, so the words sit above them and say what runs. */
  .reports-refreshing {
    margin: 0 0 var(--space-2);
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .reports-refreshing:empty {
    margin: 0;
  }

  .reports-error {
    margin-bottom: var(--space-3);
  }

  .reports-tree {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .project-section {
    background: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-4);
  }

  .project-header {
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    margin: 0 0 var(--space-3) 0;
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .project-content {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    padding-left: var(--space-3);
  }

  .epic-section {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .epic-header {
    font-size: var(--text-base);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
    margin: 0;
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .items-list {
    display: flex;
    flex-direction: column;
    gap: 0;
    padding-left: 0;
  }

  /* The shared list rule closes every report row including the last; the nested indent is gone. */
  .report-card {
    background: transparent;
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
    padding: var(--space-2) 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  /* The row that ends a project's card: the card's edge follows it, so it draws no rule. */
  .project-content > :last-child .report-card:last-child {
    border-block-end: 0;
  }

  .report-card__header {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
    font-size: var(--text-sm);
  }

  /* State, time and the menu are one unit: it moves below the subject whole and never breaks. */
  .report-card__tail {
    display: inline-flex;
    align-items: center;
    gap: var(--space-3);
    margin-left: auto;
    flex: none;
    flex-wrap: nowrap;
    white-space: nowrap;
  }

  .report-card__read-state {
    display: inline-flex;
    align-items: center;
  }

  .report-from {
    display: block;
    margin: 0;
    white-space: normal;
    overflow-wrap: anywhere;
    color: var(--color-text-secondary);
    font-size: var(--text-xs);
    padding-left: var(--space-4);
  }

  .path-sep {
    color: var(--color-text-muted);
  }

  .deleted-note {
    font-size: var(--text-xs);
    font-style: italic;
  }

  .report-card--deleted {
    opacity: 0.85;
  }

  .report-card--active {
    box-shadow: inset 3px 0 0 var(--color-brand);
  }

  .report-card__lead {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    flex: 1 1 12rem;
    min-inline-size: 0;
  }

  .report-card__subject {
    color: var(--color-text-primary);
    min-inline-size: 0;
  }

  .report-card__own-name {
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .report-card__subject--unread {
    font-weight: var(--weight-semibold);
  }

  .item-time {
    font-size: var(--text-xs);
  }

  .report-card__body {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    padding-left: var(--space-4);
  }

  /* The list shows the body on one line; the control below opens the rest in place. */
  .report-card__body--clamped {
    display: -webkit-box;
    -webkit-line-clamp: 1;
    line-clamp: 1;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  /* The act that opens the text starts where the text starts, in the look of the row's other act. */
  .report-card__body-toggle {
    display: flex;
    justify-content: flex-start;
    padding-left: var(--space-4);
  }

  .report-card__actions {
    display: flex;
    gap: var(--space-2);
    align-items: center;
    margin-top: var(--space-1);
    padding-left: var(--space-4);
  }

  .report-card__menu {
    position: relative;
    display: inline-flex;
  }

  .pagination-bar {
    display: flex;
    justify-content: center;
    margin-top: var(--space-6);
  }

  @media (max-width: 640px) {
    .project-content {
      padding-left: 0;
    }

    .items-list {
      padding-left: 0;
    }

    .report-card__tail {
      margin-left: 0;
    }
  }
</style>
