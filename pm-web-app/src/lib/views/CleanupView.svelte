<script lang="ts">
  import { onMount, onDestroy } from 'svelte';
  import { get } from 'svelte/store';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { currentLocale, t } from '../i18n';
  import Button from '../components/Button.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import CheckField from '../components/CheckField.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import Dialog from '../components/Dialog.svelte';
  import DashboardPage from '../templates/DashboardPage.svelte';
  import KindMark, { type Kind } from '../components/KindMark.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';
  import Link from '../components/Link.svelte';
  import Tabs from '../components/Tabs.svelte';
  import KeyValueList, { type KeyValueItem } from '../components/KeyValueList.svelte';
  import { actFailureText, errorCodeOf, runtimeWasMissed } from '../api/errors';
  import {
    apiClient,
    type CleanupJob,
    type CleanupItemEntry,
    type CleanupKeptItem,
  } from '../api/client';
  import { navigateTo, runtimeStore } from '../stores/runtime';
  import { changesIdentityMark } from '../stores/refreshEvents';
  import { formatBytes, formatDay, formatTime } from '../display/format';
  import { displayState } from '../display';
  import { namedBranches } from '../utils/reportSubject';

  let job = $state.raw<CleanupJob | null>(null);
  let keptItems = $state.raw<CleanupKeptItem[]>([]);
  let isLoading = $state(true);
  /** The code of a failed read, `null` while none failed and empty when no code could be read. */
  let loadError = $state<string | null>(null);
  /** Whether a cleanup read has been served at least once, so a later failure is an arrival. */
  let hasShownCleanup = $state(false);
  let actionError = $state('');
  let actionSuccess = $state('');

  // Unchecked items (checked items are the ones to be deleted; unchecking excludes them and keeps them for good)
  let uncheckedIds = $state<Record<string, boolean>>({});

  // The item whose read-only preview is open, kept on the route so going back keeps the checks.
  let previewItemId = $state<string | null>(null);

  // Active view tab: 'job' or 'kept'
  let activeTab = $state<'job' | 'kept'>('job');

  // Confirmation modal state
  let isDeleteModalOpen = $state(false);
  let isDeleting = $state(false);

  // The kept items selected to be let go
  let selectedKeptIds = $state<Record<string, boolean>>({});

  /** Whether the question before every kept item is let go is open. */
  let isLetAllGoOpen = $state(false);

  /** The kept item whose read-only preview is open. */
  let previewKeptId = $state<string | null>(null);

  /** Whether a decision on the job is on its way, so a second press sends nothing. */
  let isDeciding = false;

  /** Whether kept items are being let go, so a second press sends nothing. */
  let isLettingGo = false;

  /**
   * The jobs this page decided itself, each with how far its request is: their `cleanup.decided`
   * is no decision taken elsewhere. `pending` has no answer yet, `announced` has none either but
   * its event arrived, `answered` succeeded and waits for its event, and `unknown` lost its answer
   * (a timeout, no connection), so the runtime may have taken it. A refused decision is forgotten,
   * and so is every other once its event was consumed.
   */
  const ownDecisions = new Map<string, 'pending' | 'announced' | 'answered' | 'unknown'>();
  /** Whether a cleanup ended while a load or the own delete ran, which owes one more read. */
  let readOwed = false;

  /** Ends the view's subscription to the runtime's events. */
  let unsubscribeEvents: (() => void) | null = null;

  onMount(() => {
    // The system view links to the kept list, which is a tab of this page.
    if (typeof window !== 'undefined' && window.location.hash === `#${KEPT_SECTION_ID}`) {
      activeTab = 'kept';
    }
    void loadData();
    // A card names its project by its mark, and only the read carries a mark.
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      if (changesIdentityMark(event)) {
        void readMarksAgain();
      } else if (event === 'cleanup.decided') {
        followDecision(data);
      } else if (event === 'cleanup.done') {
        // The end of a delete, here or elsewhere: the job and the kept list are read again. A
        // read under way may have been answered before the end, and the page's own delete reads
        // when its answer arrives: both owe one read after them.
        if (isLoading || isDeleting) readOwed = true;
        else void loadData();
      }
    });
  });

  /** The ids of the parts another view links to. */
  const KEPT_SECTION_ID = 'cleanup-kept';
  const RESIDUE_SECTION_ID = 'cleanup-residue';
  const DURATIONS_SECTION_ID = 'cleanup-durations';

  /**
   * The timer that leaves the cleanup after a decision.
   *
   * It is kept so the view can clear it: a person who leaves within the 1.5 s would otherwise be
   * pulled back to the system view by the timer of a view that is gone (UA-050).
   */
  let leaveTimer: ReturnType<typeof setTimeout> | null = null;
  /** Whether this view was destroyed, so a request that answers later schedules nothing. */
  let isDestroyed = false;
  /** Counts the reads of the job: the one asked for last is the one that is shown. */
  let jobRead = 0;
  /** Whether a mark changed while a load or a delete ran, which reads the marks when it ends. */
  let marksOwed = false;

  onDestroy(() => {
    isDestroyed = true;
    unsubscribeEvents?.();
    unsubscribeEvents = null;
    if (leaveTimer !== null) {
      clearTimeout(leaveTimer);
      leaveTimer = null;
    }
  });

  /** Leaves the system view after the success sentence had its moment. */
  function leaveForSystem(): void {
    // A decision that answers after the view is gone must not move the person anywhere else.
    if (isDestroyed) return;
    // A second click replaces the timer, never leaving an untracked one behind.
    if (leaveTimer !== null) clearTimeout(leaveTimer);
    // `navigateTo` asks the leaving guard as every change of the page does.
    leaveTimer = setTimeout(() => navigateTo('system'), 1500);
  }

  /**
   * Keeps the selection on the runtime store, so a preview or another view returns to it.
   */
  function persistSelection(): void {
    runtimeStore.update((s) => ({
      ...s,
      cleanupSelectionJobId: job?.job_id ?? null,
      cleanupUncheckedIds: { ...uncheckedIds },
    }));
  }

  /** Clears the checks and the preview a job held, so a later job starts clean. */
  function clearRememberedSelection(): void {
    uncheckedIds = {};
    previewItemId = null;
    runtimeStore.update((s) => ({
      ...s,
      cleanupSelectionJobId: null,
      cleanupUncheckedIds: {},
      cleanupPreviewItemId: null,
    }));
  }

  /**
   * Opens an item's read-only preview without deciding anything about it.
   *
   * @param item the item to inspect
   */
  function openPreview(item: CleanupItemEntry): void {
    previewItemId = item.id;
    runtimeStore.update((s) => ({ ...s, cleanupPreviewItemId: item.id }));
  }

  /** Closes the preview and returns to the job with its checks as they were. */
  function closePreview(): void {
    previewItemId = null;
    runtimeStore.update((s) => ({ ...s, cleanupPreviewItemId: null }));
  }

  /**
   * Reads the job again for the marks of its projects. The read is quiet: no skeleton, the checks
   * and the open preview stay, and a job that is no longer the one shown is left to the next load.
   */
  async function readMarksAgain(): Promise<void> {
    const shown = job;
    if (isDestroyed) return;
    if (isLoading || isDeleting) {
      // The read under way may have been answered before the mark changed: the marks are read
      // once it has ended, by the load that ends a delete as well.
      marksOwed = true;
      return;
    }
    if (!shown) return;
    const read = ++jobRead;
    const fresh = await apiClient.getCleanupJob().catch(() => null);
    // The read asked for last wins: an answer a later read or a load overtook is dropped.
    if (isDestroyed || read !== jobRead || !fresh) return;
    if (job?.job_id === shown.job_id && fresh.job_id === shown.job_id) job = fresh;
  }

  async function loadData() {
    jobRead += 1;
    // This read starts after every end of a cleanup that is known by now.
    readOwed = false;
    isLoading = true;
    loadError = null;
    try {
      const [cleanupJob, keptRes] = await Promise.all([
        // A job the runtime has none of is an answer, not a failure; every other refusal is the
        // load's own and reaches the error pattern below.
        apiClient.getCleanupJob().catch((err: unknown) => {
          if ((err as Error & { status?: number })?.status === 404) return null;
          throw err;
        }),
        // The kept list is a soft read on purpose: a failure here must not hide the delete list
        // that the person came for, so the kept tab shows none rather than an error.
        apiClient.getKeptCleanup().catch(() => ({ items: [] })),
      ]);
      job = cleanupJob;
      keptItems = keptRes?.items ?? [];
      if (previewKeptId && !keptItems.some((kept) => kept.item_id === previewKeptId)) {
        previewKeptId = null;
      }
      hasShownCleanup = true;
      const remembered = get(runtimeStore);
      if (job && remembered.cleanupSelectionJobId === job.job_id) {
        uncheckedIds = { ...(remembered.cleanupUncheckedIds ?? {}) };
        previewItemId = remembered.cleanupPreviewItemId ?? null;
      } else {
        clearRememberedSelection();
        if (job) {
          runtimeStore.update((s) => ({ ...s, cleanupSelectionJobId: cleanupJob?.job_id ?? null }));
        }
      }
    } catch (err: unknown) {
      loadError = errorCodeOf(err);
    } finally {
      isLoading = false;
      if (readOwed && !isDestroyed) {
        // A cleanup ended while this read ran: the next read carries the marks as well.
        marksOwed = false;
        void loadData();
      } else if (marksOwed) {
        marksOwed = false;
        void readMarksAgain();
      }
    }
  }

  /**
   * Notes that an own decision was answered: its event is awaited, or was consumed already.
   *
   * @param jobId the job the page decided
   */
  function ownDecisionAnswered(jobId: string): void {
    if (ownDecisions.get(jobId) === 'announced') ownDecisions.delete(jobId);
    else ownDecisions.set(jobId, 'answered');
  }

  /**
   * Follows an own decision that failed. Where the runtime gave no answer the outcome is unknown
   * and the job stays remembered, so its event is not read as a decision taken elsewhere. A
   * refusal forgets it and reads the job again: one decided meanwhile is closed on the page, and
   * the event that said so was held back as the page's own.
   *
   * @param jobId the job the page tried to decide
   * @param err the failure of the request
   * @param fallback the act's own failure text
   */
  function ownDecisionFailed(jobId: string, err: unknown, fallback: string): void {
    const announced = ownDecisions.get(jobId) === 'announced';
    if (runtimeWasMissed(err) && !announced) {
      ownDecisions.set(jobId, 'unknown');
      actionError = actFailureText(err, fallback);
      return;
    }
    ownDecisions.delete(jobId);
    // A lost answer whose event arrived is a decision that was taken: there is no failure to say.
    actionError = runtimeWasMissed(err) ? '' : actFailureText(err, fallback);
    if (isDestroyed) return;
    void loadData().then(() => {
      // The question about a delete is about a job that may be closed by now.
      if (job?.job_id !== jobId) isDeleteModalOpen = false;
    });
  }

  // Count checked and unchecked
  let allItems = $derived.by(() => {
    const list: CleanupItemEntry[] = [];
    if (job?.projects) {
      for (const p of job.projects) {
        list.push(...p.items);
      }
    }
    return list;
  });

  /** The items of the job that are listed and not checked. */
  let uncheckedItems = $derived(allItems.filter((item) => uncheckedIds[item.id]));

  /**
   * Whether nothing that is listed is checked, which is when _Delete_ refuses. The route takes the
   * ids of the unchecked items only, so a row the page has not loaded cannot be unchecked: with
   * every listed row unchecked the act is refused, also where the job holds more.
   */
  let isNothingChecked = $derived(allItems.length > 0 && uncheckedItems.length === allItems.length);

  let previewItem = $derived.by<CleanupItemEntry | null>(() => {
    if (!previewItemId) return null;
    return allItems.find((item) => item.id === previewItemId) ?? null;
  });

  let previewKept = $derived.by<CleanupKeptItem | null>(() => {
    if (!previewKeptId) return null;
    return keptItems.find((kept) => kept.item_id === previewKeptId) ?? null;
  });

  /**
   * @param value an instant of the runtime
   * @returns the moment to the minute in the interface language; a value that is no instant as sent
   */
  function momentText(value: string | undefined): string {
    if (!value) return '';
    return formatTime(value, 'short', $currentLocale) || value;
  }

  /**
   * @param value an instant of the runtime
   * @returns its day in the interface language; a value that is no instant as sent
   */
  function dayText(value: string | undefined): string {
    if (!value) return '';
    return formatDay(value, $currentLocale) || value;
  }

  /**
   * @param value a value of the runtime
   * @returns whether it is an instant the client can write itself
   */
  function isInstant(value: string | undefined): boolean {
    return Boolean(value) && formatDay(value, $currentLocale) !== '';
  }

  /** The ways a plan ends that the catalogue names: read without values, the text shows them. */
  let planOutcomes = $derived(new Set(namedBranches($t('overview.ended.outcome'), 'outcome')));

  /** The ways an epic ends that the catalogue names. */
  let epicEnds = $derived(new Set(namedBranches($t('overview.ended.epic_end'), 'end')));

  /**
   * @param item a plan or an epic of the job
   * @returns how it ended, in the words of ended work; a value the catalogue does not name as sent
   */
  function outcomeText(item: CleanupItemEntry): string {
    const outcome = item.outcome ?? '';
    if (item.kind === 'plan' && planOutcomes.has(outcome)) {
      return $t('overview.ended.outcome', { outcome });
    }
    if (item.kind === 'epic' && epicEnds.has(outcome)) {
      return $t('overview.ended.epic_end', { end: outcome });
    }
    return outcome;
  }

  /**
   * @param kind the kind of an item
   * @returns whether the item opens read-only: a plan or an epic does, nothing else has a view
   */
  function opens(kind: string): boolean {
    return kind === 'plan' || kind === 'epic';
  }

  /** The facts of the job's open item, in the shared key-value layout. */
  let previewFacts = $derived.by<KeyValueItem[]>(() => {
    if (!previewItem) return [];
    const items: KeyValueItem[] = [];
    const outcome = outcomeText(previewItem);
    if (outcome) {
      items.push({ label: $t('system.cleanup.preview.detail'), value: outcome });
    }
    if (previewItem.ended_at) {
      items.push({
        label: $t('system.cleanup.details.ended', { time: dayText(previewItem.ended_at) }),
        value: '',
      });
    }
    if (previewItem.logs_count) {
      items.push({
        label: $t('system.cleanup.details.logs', { count: previewItem.logs_count }),
        value: '',
      });
    }
    items.push({
      label: $t('system.cleanup.preview.size'),
      value: formatBytes(previewItem.freed_bytes, $currentLocale),
    });
    return items;
  });

  /** The item a report's detail asked this visit to highlight, where it named one. */
  let highlightedItemId = $derived($runtimeStore.cleanupHighlightItemId ?? null);

  /** Whether a job is shown; a job read again for its marks is the same job, and scrolls nothing. */
  let hasJob = $derived(job !== null);

  $effect(() => {
    const id = highlightedItemId;
    if (!id || !hasJob || typeof document === 'undefined') return;
    const target =
      document.getElementById(`cleanup-item-${id}`) ?? document.getElementById('cleanup-summary');
    target?.scrollIntoView?.({ block: 'center' });
  });

  /** What one kind of the job counts. */
  interface KindCounts {
    plans: number;
    epics: number;
    logs: number;
    reports: number;
    projects: number;
  }

  /**
   * @param item one item of the job
   * @returns what it adds to the counts of the job: a plan goes with its logs, a row of logs or of
   *   read reports stands for as many as it counts
   */
  function countsOfItem(item: CleanupItemEntry): KindCounts {
    const counts: KindCounts = { plans: 0, epics: 0, logs: 0, reports: 0, projects: 0 };
    switch (item.kind) {
      case 'plan':
        counts.plans = 1;
        counts.logs = item.logs_count ?? 0;
        break;
      case 'epic':
        counts.epics = 1;
        break;
      case 'logs':
        counts.logs = item.logs_count ?? 0;
        break;
      case 'read_reports':
        counts.reports = item.read_reports_count ?? 0;
        break;
      case 'unenrolled_project':
        counts.projects = 1;
        break;
    }
    return counts;
  }

  /** The counts of the whole job, as the runtime counts them. */
  let jobCounts = $derived<KindCounts>({
    plans: job?.summary.plans_count ?? 0,
    epics: job?.summary.epics_count ?? 0,
    logs: job?.summary.logs_count ?? 0,
    reports: job?.summary.read_reports_count ?? 0,
    projects: job?.summary.unenrolled_projects_count ?? 0,
  });

  /**
   * What _Delete_ removes: the whole job less what is unchecked. The checks act on every item of
   * the job, also on those the page has not loaded, so the counts start from the summary.
   */
  let checkedCounts = $derived.by<KindCounts>(() => {
    const counts = { ...jobCounts };
    for (const item of uncheckedItems) {
      const own = countsOfItem(item);
      counts.plans = Math.max(0, counts.plans - own.plans);
      counts.epics = Math.max(0, counts.epics - own.epics);
      counts.logs = Math.max(0, counts.logs - own.logs);
      counts.reports = Math.max(0, counts.reports - own.reports);
      counts.projects = Math.max(0, counts.projects - own.projects);
    }
    return counts;
  });

  let uncheckedCount = $derived(uncheckedItems.length);

  /** The space the checked items free: the job's less that of what is unchecked. */
  let selectedFreedBytes = $derived(
    Math.max(
      0,
      (job?.summary.freed_bytes ?? 0) -
        uncheckedItems.reduce((sum, item) => sum + item.freed_bytes, 0),
    ),
  );

  /**
   * @param counts the counts per kind
   * @returns them in the catalogue's words, a kind with none left out
   */
  function whatOf(counts: KindCounts): string {
    const parts: string[] = [];
    if (counts.plans > 0) parts.push($t('system.cleanup.summary.plans', { count: counts.plans }));
    if (counts.epics > 0) parts.push($t('system.cleanup.summary.epics', { count: counts.epics }));
    if (counts.logs > 0) parts.push($t('system.cleanup.summary.logs', { count: counts.logs }));
    if (counts.reports > 0) {
      parts.push($t('system.cleanup.summary.read_reports', { count: counts.reports }));
    }
    if (counts.projects > 0) {
      parts.push($t('system.cleanup.summary.unenrolled', { count: counts.projects }));
    }
    return parts.join(' · ');
  }

  /** The summary of the whole job. */
  let summaryWhat = $derived(whatOf(jobCounts));

  /** What _Delete_ removes, in the catalogue's own words; empty while nothing is checked. */
  let deleteWhat = $derived(isNothingChecked ? '' : whatOf(checkedCounts));

  /**
   * The kinds of which the page lists fewer than the job holds: the runtime pages the details, and
   * the page says so instead of letting the list pass for the job.
   */
  let partialParts = $derived.by<string[]>(() => {
    const parts: string[] = [];
    const shownPlans = allItems.filter((item) => item.kind === 'plan').length;
    const shownEpics = allItems.filter((item) => item.kind === 'epic').length;
    if (shownPlans < jobCounts.plans) {
      parts.push(
        $t('system.cleanup.details.shown', {
          what: $t('system.cleanup.summary.plans', { count: jobCounts.plans }),
          shown: shownPlans,
        }),
      );
    }
    if (shownEpics < jobCounts.epics) {
      parts.push(
        $t('system.cleanup.details.shown', {
          what: $t('system.cleanup.summary.epics', { count: jobCounts.epics }),
          shown: shownEpics,
        }),
      );
    }
    return parts;
  });

  /**
   * Whether the page lists every item of the job: what its rows count reaches the summary in each
   * kind, not only in plans and epics.
   */
  let isWholeJob = $derived.by<boolean>(() => {
    const listed = allItems.map(countsOfItem);
    return (Object.keys(jobCounts) as (keyof KindCounts)[]).every(
      (kind) => listed.reduce((sum, counts) => sum + counts[kind], 0) >= jobCounts[kind],
    );
  });

  /** The days after which a postponed job comes back, or `null` where the runtime named none. */
  let remindDays = $derived(job?.durations ? job.durations.remind_days : null);

  /** The durations in force, one row per kind. */
  let durationRows = $derived.by<{ kind: string; days: number }[]>(() => {
    const durations = job?.durations;
    if (!durations) return [];
    return [
      { kind: 'plans', days: durations.plans_days },
      { kind: 'epics', days: durations.epics_days },
      { kind: 'logs', days: durations.logs_days },
      { kind: 'reports', days: durations.reports_days },
      { kind: 'unenrolled', days: durations.unenrolled_days },
      { kind: 'remind', days: durations.remind_days },
    ];
  });

  /** The sweep steps with what each removed. */
  let residue = $derived(job?.residue ?? []);

  /** The one time every step that ran names, or `null` where they differ or none ran. */
  let commonSweep = $derived.by<string | null>(() => {
    const sweeps = new Set(residue.map((step) => step.last_sweep).filter(Boolean));
    return sweeps.size === 1 ? ([...sweeps][0] ?? null) : null;
  });

  /**
   * @param step one sweep step
   * @returns what it removed when it last ran, or that it has not run yet
   */
  function residueFigures(step: CleanupJob['residue'][number]): string {
    if (!step.last_sweep) return $t('system.cleanup.residue.not_run');
    const parts = [String(step.count)];
    if (step.bytes > 0) parts.push(formatBytes(step.bytes, $currentLocale));
    if (commonSweep === null) {
      parts.push($t('system.cleanup.residue.last', { time: momentText(step.last_sweep) }));
    }
    return parts.join(' · ');
  }

  function openDeleteModal() {
    actionError = '';
    isDeleteModalOpen = true;
  }

  function closeDeleteModal() {
    isDeleteModalOpen = false;
  }

  async function confirmDelete() {
    if (!job) return;
    // The sentence names what was removed, read before the call that empties the list underneath it.
    const what = deleteWhat;
    isDeleting = true;
    actionError = '';
    const jobId = job.job_id;
    ownDecisions.set(jobId, 'pending');
    try {
      const excluded = Object.keys(uncheckedIds);
      const res = await apiClient.executeCleanup(jobId, excluded);
      ownDecisionAnswered(jobId);
      actionSuccess = $t('system.cleanup.deleted', {
        what,
        size: formatBytes(res.freed_bytes, $currentLocale),
      });
      closeDeleteModal();
      // The act that had the focus is gone with what it deleted: the focus goes to the page's
      // heading instead of falling to the page (`navigation.adoc#keys`).
      // A page the operator left meanwhile is not there to take it.
      if (!isDestroyed) void focusOpenedHeading({ always: true });
      uncheckedIds = {};
      previewItemId = null;
      runtimeStore.update((s) => ({
        ...s,
        cleanupUncheckedIds: {},
        cleanupPreviewItemId: null,
        cleanupHighlightItemId: null,
      }));
      void loadData();
    } catch (err: unknown) {
      // Before the flag falls, so a refusal's read is the load the end below sees.
      ownDecisionFailed(jobId, err, $t('system.cleanup.failed'));
    } finally {
      isDeleting = false;
      // A delete that started no load reads here what changed while it ran.
      if (!isLoading && !isDestroyed) {
        if (readOwed) {
          marksOwed = false;
          void loadData();
        } else if (marksOwed) {
          marksOwed = false;
          void readMarksAgain();
        }
      }
    }
  }

  /**
   * Closes the job on the page after a decision that deleted nothing: the checks go, and the page
   * is read again, so it shows what the runtime holds now and offers no act of the closed job.
   */
  function closeDecidedJob(): void {
    clearRememberedSelection();
    if (isDestroyed) return;
    void loadData();
    leaveForSystem();
  }

  /**
   * Follows `cleanup.decided`: a job another client decided while this page shows it is closed
   * here, and the page says what was decided. The event carries the decision alone, so the line
   * names nobody (`cleanup.adoc#several`).
   *
   * @param data the event's payload: the job's id and the decision
   */
  function followDecision(data: unknown): void {
    const payload = (data ?? {}) as { job_id?: unknown; decision?: unknown };
    const jobId = typeof payload.job_id === 'string' ? payload.job_id : '';
    if (isDestroyed || !jobId) return;
    // The event of the page's own decision arrives too; its own result is already said.
    const own = ownDecisions.get(jobId);
    if (own === 'pending') {
      // No answer yet: the event is the page's own or another client's, which the answer tells.
      ownDecisions.set(jobId, 'announced');
      return;
    }
    if (own === 'announced') return;
    if (own === 'answered') {
      ownDecisions.delete(jobId);
      return;
    }
    if (!job || jobId !== job.job_id) {
      ownDecisions.delete(jobId);
      return;
    }
    if (own === 'unknown') {
      // The answer was lost and the decision was taken: the failure said is none, and the page
      // cannot tell whose decision it was, so it names none and shows what the runtime holds.
      ownDecisions.delete(jobId);
      actionError = '';
      isDeleteModalOpen = false;
      clearRememberedSelection();
      void loadData();
      return;
    }
    actionError = '';
    actionSuccess = $t('system.cleanup.decided_elsewhere', {
      decision: typeof payload.decision === 'string' ? payload.decision : '',
    });
    // The question about a delete is about a job that is closed.
    isDeleteModalOpen = false;
    clearRememberedSelection();
    void loadData();
  }

  async function handleRemind() {
    if (!job || isDeciding) return;
    isDeciding = true;
    actionError = '';
    const days = remindDays;
    const jobId = job.job_id;
    ownDecisions.set(jobId, 'pending');
    try {
      const answer = await apiClient.remindCleanup(jobId);
      ownDecisionAnswered(jobId);
      // The runtime names the day; one that does not is asked again after the days in force.
      const comesBack =
        answer.remind_at ??
        (days === null ? undefined : new Date(Date.now() + days * 86_400_000).toISOString());
      // Without a day and without the days in force the sentence names no day.
      actionSuccess = comesBack
        ? $t('system.cleanup.reminded', { date: dayText(comesBack) })
        : $t('system.cleanup.reminded_undated');
      closeDecidedJob();
    } catch (err: unknown) {
      ownDecisionFailed(jobId, err, $t('system.cleanup.postpone_failed'));
    } finally {
      isDeciding = false;
    }
  }

  async function handleIgnore() {
    if (!job || isDeciding) return;
    isDeciding = true;
    actionError = '';
    // The rows are counted only where they are the whole job: a client never counts the rows it
    // has loaded as the job (`cleanup.adoc#summary`).
    const count = isWholeJob ? allItems.length : null;
    const jobId = job.job_id;
    ownDecisions.set(jobId, 'pending');
    try {
      await apiClient.ignoreCleanup(jobId);
      ownDecisionAnswered(jobId);
      actionSuccess =
        count === null
          ? $t('system.cleanup.ignored_all')
          : $t('system.cleanup.ignored', { count });
      closeDecidedJob();
    } catch (err: unknown) {
      ownDecisionFailed(jobId, err, $t('system.cleanup.ignore_failed'));
    } finally {
      isDeciding = false;
    }
  }

  /** The ids of the kept items that are selected. */
  let selectedKept = $derived(
    keptItems.filter((kept) => selectedKeptIds[kept.item_id]).map((kept) => kept.item_id),
  );

  /**
   * Lets kept items go: they are offered again by the next check where they are old enough.
   *
   * @param all whether every kept item goes, which the page asks about first
   */
  async function letKeptGo(all = false) {
    isLetAllGoOpen = false;
    if (isLettingGo) return;
    isLettingGo = true;
    // What was selected at the press: the checks stay usable while the requests run.
    const pressed = new Set(all ? keptItems.map((kept) => kept.item_id) : selectedKept);
    try {
      actionError = '';
      let res: { released_count?: number } | undefined;
      if (all) {
        res = await apiClient.releaseKeptCleanup([], true);
      } else {
        // The request carries the list as the operator leaves it: what is no longer in it is let
        // go. The list is read right before, so an item another client kept meanwhile stays.
        const fresh = await apiClient.getKeptCleanup();
        const stays = fresh.items
          .filter((kept) => !pressed.has(kept.item_id))
          .map((kept) => kept.item_id);
        res = await apiClient.releaseKeptCleanup(stays, false);
      }
      actionSuccess = $t('system.cleanup.kept.released', {
        count: typeof res?.released_count === 'number' ? res.released_count : pressed.size,
      });
      // What was selected meanwhile was not let go, so it stays selected.
      selectedKeptIds = Object.fromEntries(
        Object.entries(selectedKeptIds).filter(([id]) => !pressed.has(id)),
      );
      // The preview of an item that went closes with the read; that of another item stays.
      void loadData();
    } catch (err: unknown) {
      actionError = actFailureText(err, $t('system.cleanup.release_failed'));
    } finally {
      isLettingGo = false;
    }
  }

  function toggleKeptItem(id: string) {
    if (selectedKeptIds[id]) {
      const copy = { ...selectedKeptIds };
      delete copy[id];
      selectedKeptIds = copy;
    } else {
      selectedKeptIds = { ...selectedKeptIds, [id]: true };
    }
  }

  /**
   * @param kept one kept item
   * @returns how it came to be kept, when and by whom
   */
  function keptWhy(kept: CleanupKeptItem): string {
    return $t('system.cleanup.kept.why', {
      how: kept.why,
      time: dayText(kept.kept_at),
      who: kept.who,
    });
  }

  /**
   * @param kept one kept item
   * @returns its name behind its project; an item of the machine has none
   */
  function keptName(kept: CleanupKeptItem): string {
    return kept.project_id ? `${kept.project_id} › ${kept.title}` : kept.title;
  }

  /** Checks every item of the job: the one act the details head offers over all projects. */
  function checkAllItems(): void {
    uncheckedIds = {};
    persistSelection();
  }

  /** Unchecks every item the page lists, so _Delete_ refuses until one is checked again. */
  function uncheckAllItems(): void {
    const copy: Record<string, boolean> = {};
    for (const item of allItems) {
      copy[item.id] = true;
    }
    uncheckedIds = copy;
    persistSelection();
  }

  /**
   * @param item one item of the job
   * @returns whether _Delete_ would send it
   */
  function isItemChecked(item: CleanupItemEntry): boolean {
    return !uncheckedIds[item.id];
  }

  /**
   * @param item the item whose check changed
   * @param checked whether the item is checked now
   */
  function setItemChecked(item: CleanupItemEntry, checked: boolean): void {
    if (checked === isItemChecked(item)) return;
    const copy = { ...uncheckedIds };
    if (checked) {
      delete copy[item.id];
    } else {
      copy[item.id] = true;
    }
    uncheckedIds = copy;
    persistSelection();
  }

  /**
   * @param kind the kind of an item or a kept entry
   * @returns the kind mark the row carries; a row of logs has none, as in the design
   */
  function kindOf(kind: string): Kind | null {
    switch (kind) {
      case 'plan':
        return 'plan';
      case 'epic':
        return 'epic';
      case 'unenrolled_project':
        return 'project';
      case 'read_reports':
        return 'report';
      default:
        return null;
    }
  }

  /**
   * The kinds the cleanup knows, so only a kind of a later runtime is written as a word. The list
   * is the page's own: the served catalogue names a later kind too, which the page still has no
   * mark and no count for. A test holds it against `CleanupKind` of the contract.
   */
  const KNOWN_KINDS = new Set(['plan', 'epic', 'logs', 'read_reports', 'unenrolled_project']);

  /**
   * @param item one item of the job
   * @returns its name: read reports are counted in the client's words, everything else is named
   *   as the runtime names it
   */
  function itemTitle(item: CleanupItemEntry): string {
    if (item.kind === 'read_reports' && item.read_reports_count) {
      return $t('system.cleanup.details.reports', { count: item.read_reports_count });
    }
    return item.title;
  }

  /**
   * @param item one item of the job
   * @returns the detail line: how and when it ended and what goes with it; the size stands in its
   *   own column
   */
  function itemDescription(item: CleanupItemEntry): string {
    const parts: string[] = [];
    if (!KNOWN_KINDS.has(item.kind)) {
      const kind = displayState('cleanup', item.kind, $t);
      if (kind) parts.push(kind);
    }
    if (item.kind === 'logs' || item.kind === 'read_reports') {
      if (item.kind === 'logs' && item.logs_count) {
        parts.push($t('system.cleanup.details.logs', { count: item.logs_count }));
      }
      if (isInstant(item.kept_until)) {
        const date = dayText(item.kept_until);
        parts.push(
          item.kind === 'logs'
            ? $t('system.cleanup.details.plan_kept_until', { date })
            : $t('system.cleanup.details.read_before', { date }),
        );
      } else if (item.kept_until) {
        parts.push(item.kept_until);
      }
      return parts.join(' · ');
    }
    const outcome = outcomeText(item);
    if (outcome) parts.push(outcome);
    if (item.ended_at) {
      parts.push($t('system.cleanup.details.ended', { time: dayText(item.ended_at) }));
    }
    if (item.kind === 'plan' && item.logs_count) {
      parts.push($t('system.cleanup.details.logs', { count: item.logs_count }));
    }
    return parts.join(' · ');
  }

  /**
   * @param project one group of the details
   * @returns whether it is the group of the unenrolled projects, which stands at the end
   */
  function isUnenrolledGroup(project: CleanupJob['projects'][number]): boolean {
    return (
      project.items.length > 0 && project.items.every((item) => item.kind === 'unenrolled_project')
    );
  }

  /** The tabs of the view, the kept list carrying its count. */
  let tabs = $derived([
    { id: 'job', label: $t('system.cleanup.title') },
    { id: 'kept', label: $t('system.cleanup.kept.title'), count: keptItems.length },
  ]);
</script>

{#snippet kindMark(kind: string)}
  {@const mark = kindOf(kind)}
  {#if mark}
    <KindMark kind={mark} wordHidden />
  {/if}
{/snippet}

{#snippet preview(
  title: string,
  kind: string,
  facts: KeyValueItem[],
  loses: string,
  close: () => void,
)}
  <aside class="card preview-card" aria-labelledby="heading-preview" data-testid="cleanup-preview">
    <div class="preview-head">
      {@render kindMark(kind)}
      <h2 id="heading-preview" class="preview-title">{title}</h2>
      <Button variant="ghost" size="sm" onclick={close}>
        {$t('system.cleanup.preview.back')}
      </Button>
    </div>
    <p class="text-muted text-sm">{$t('system.cleanup.preview.readonly')}</p>
    <KeyValueList items={facts} />
    {#if loses}
      <p class="preview-loses text-sm">{loses}</p>
    {/if}
  </aside>
{/snippet}

<DashboardPage>
  <div slot="title" class="cleanup-header__titles">
    <Link href="/system" label={$t('system.view.title')} />
    <h1 class="cleanup-title">{$t('system.cleanup.title')}</h1>
    {#if job?.due_since}
      <span class="text-muted text-sm">
        {$t('system.cleanup.due_since', { time: momentText(job.due_since) })}
      </span>
    {/if}
  </div>

  <div slot="controls">
    <Tabs
      label={$t('system.cleanup.title')}
      active={activeTab}
      {tabs}
      onSelect={(id) => {
        activeTab = id as 'job' | 'kept';
      }}
    />
  </div>

  <div class="cleanup-container" data-testid="cleanup-view">

  {#if actionSuccess}
    <div class="notice-alert notice-alert--success" role="status">
      {actionSuccess}
    </div>
  {/if}

  {#if actionError}
    <div class="notice-alert notice-alert--danger" role="alert">
      {actionError}
    </div>
  {/if}

  {#if isLoading}
    <div class="cleanup-loading" data-testid="cleanup-loading">
      <Skeleton shape="card" rows={3} label={$t('system.cleanup.loading')} />
    </div>
  {:else if loadError !== null}
    <div class="notice-alert notice-alert--danger" data-testid="cleanup-error">
      <ErrorState
        code={loadError}
        actionLabel={$t('common.action.retry')}
        onAct={() => loadData()}
        titleLevel={2}
        announce={hasShownCleanup}
      />
    </div>
  {:else if activeTab === 'job'}
    {#if !job || allItems.length === 0}
      <div class="empty-state card">
        <p class="empty-state__text" data-testid="cleanup-none">
          {#if job?.next_check_at}
            {$t('system.cleanup.none', { time: momentText(job.next_check_at) })}
          {:else}
            {$t('system.cleanup.nothing_due')}
          {/if}
        </p>
      </div>
    {:else}
      <!-- Summary Card -->
      <section
        id="cleanup-summary"
        class="card summary-card"
        class:summary-card--highlight={highlightedItemId}
        aria-labelledby="heading-summary"
      >
        <h2 id="heading-summary" class="card-title">{$t('system.cleanup.summary.title')}</h2>
        <div class="summary-content">
          <div class="summary-counts">
            <span>{summaryWhat}</span>
          </div>
          <div class="summary-freed">
            <span class="summary-freed__text">
              {$t('system.cleanup.summary.frees', {
                size: formatBytes(selectedFreedBytes, $currentLocale),
              })}
            </span>
          </div>
        </div>
      </section>

      <!-- The job, and beside it the item that is open -->
      <div class="cleanup-job" class:cleanup-job--open={previewItem !== null}>
        <div class="cleanup-job__list">
          <section class="projects-section" aria-labelledby="heading-details">
            <div class="details-head">
              <h2 id="heading-details" class="section-title">
                {$t('system.cleanup.details.title')}
              </h2>
              <div class="details-head__acts">
                <Button variant="secondary" onclick={checkAllItems}>
                  {$t('system.cleanup.details.check_all')}
                </Button>
                <Button variant="secondary" onclick={uncheckAllItems}>
                  {$t('system.cleanup.details.check_none')}
                </Button>
              </div>
            </div>

            {#if partialParts.length > 0}
              <p class="partial-note text-muted text-sm" data-testid="cleanup-partial">
                {partialParts.join(' · ')}
              </p>
            {/if}

            {#each job.projects as project (project.project_id)}
              <div class="card project-card">
                <div class="project-header">
                  <div class="project-name">
                    {#if isUnenrolledGroup(project)}
                      <h3>{$t('system.cleanup.details.unenrolled_title')}</h3>
                    {:else if project.project_id === ''}
                      <h3>{$t('system.cleanup.details.machine')}</h3>
                    {:else}
                      <!-- The cards are one per project: the mark stands first in the head that
                           names it, hidden beside the name; a project without one keeps the head. -->
                      <h3>
                        <SubjectMark kind="project" mark={project.mark} alone decorative />
                        {project.display_name}
                      </h3>
                      {#if project.display_name !== project.project_id}
                        <span class="mono text-muted text-xs">{project.project_id}</span>
                      {/if}
                    {/if}
                  </div>
                </div>

                <ul class="items-list list-rows">
                  {#each project.items as item (item.id)}
                    <li
                      id={`cleanup-item-${item.id}`}
                      class="item-row list-row"
                      class:item-row--highlight={item.id === highlightedItemId}
                    >
                      <div class="item-check">
                        <CheckField
                          checked={isItemChecked(item)}
                          label={itemTitle(item)}
                          description={itemDescription(item)}
                          onchange={(checked) => setItemChecked(item, checked)}
                        >
                          {#snippet mark()}
                            {@render kindMark(item.kind)}
                          {/snippet}
                        </CheckField>
                      </div>
                      {#if item.freed_bytes > 0}
                        <span class="item-size mono">
                          {formatBytes(item.freed_bytes, $currentLocale)}
                        </span>
                      {/if}
                      {#if opens(item.kind)}
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={$t('system.cleanup.preview.open', { item: item.title })}
                          onclick={() => openPreview(item)}
                        >
                          {$t('system.cleanup.details.open')}
                        </Button>
                      {/if}
                    </li>
                  {/each}
                </ul>
              </div>
            {/each}

            <p class="unchecked-note text-muted text-sm">
              {$t('system.cleanup.details.unchecked_note')}
            </p>
          </section>

          <!-- The acts of the job: Delete is plain here, and red only in its confirmation. -->
          <div class="cleanup-actions-bar">
            <Button
              variant="secondary"
              disabled={isNothingChecked}
              disabledReason={isNothingChecked
                ? $t('system.cleanup.action.nothing_checked')
                : undefined}
              onclick={openDeleteModal}
            >
              {$t('system.cleanup.action.delete', { what: deleteWhat })}
            </Button>
            <Button variant="secondary" onclick={handleRemind}>
              {#if remindDays === null}
                {$t('system.cleanup.action.remind_later')}
              {:else}
                {$t('system.cleanup.action.remind', { days: remindDays })}
              {/if}
            </Button>
            <Button variant="secondary" onclick={handleIgnore}>
              {$t('system.cleanup.action.ignore')}
            </Button>
          </div>
        </div>

        {#if previewItem}
          {@render preview(
            previewItem.title,
            previewItem.kind,
            previewFacts,
            $t('system.cleanup.preview.loses', { kind: previewItem.kind }),
            closePreview,
          )}
        {/if}
      </div>
    {/if}

    {#if durationRows.length > 0}
      <section id={DURATIONS_SECTION_ID} class="card" aria-labelledby="heading-durations">
        <div class="card-header">
          <h2 id="heading-durations" class="card-title">
            {$t('system.cleanup.durations.title')}
          </h2>
          <Link href="/settings?tab=retention" label={$t('system.cleanup.durations.change')} />
        </div>
        <dl class="facts-list">
          {#each durationRows as row (row.kind)}
            <div class="facts-row">
              <dt>{$t('system.cleanup.durations.kind', { kind: row.kind })}</dt>
              <dd>
                {$t('system.cleanup.durations.value', {
                  never: String(row.days < 0),
                  days: row.days,
                })}
              </dd>
            </div>
          {/each}
        </dl>
        <p class="text-muted text-sm">{$t('system.cleanup.durations.explain')}</p>
      </section>
    {/if}

    {#if residue.length > 0}
      <section id={RESIDUE_SECTION_ID} class="card" aria-labelledby="heading-residue">
        <div class="card-header">
          <h2 id="heading-residue" class="card-title">{$t('system.cleanup.residue.title')}</h2>
          {#if commonSweep}
            <span class="text-muted text-sm">
              {$t('system.cleanup.residue.last', { time: momentText(commonSweep) })}
            </span>
          {/if}
        </div>
        <ul class="facts-list">
          {#each residue as step (step.step)}
            <li class="facts-row">
              <span>{$t('system.cleanup.residue.step', { step: step.step })}</span>
              <span class="facts-row__figures">{residueFigures(step)}</span>
            </li>
          {/each}
        </ul>
        <p class="text-muted text-sm">{$t('system.cleanup.residue.explain')}</p>
      </section>
    {/if}
  {:else if activeTab === 'kept'}
    <!-- Kept for good tab -->
    <div class="cleanup-job" class:cleanup-job--open={previewKept !== null}>
      <section id={KEPT_SECTION_ID} class="card cleanup-job__list" aria-labelledby="heading-kept">
        <div class="card-header">
          <h2 id="heading-kept" class="card-title">{$t('system.cleanup.kept.title')}</h2>
          {#if keptItems.length > 0}
            <div class="card-actions">
              {#if selectedKept.length > 0}
                <Button variant="secondary" onclick={() => letKeptGo(false)}>
                  {$t('system.cleanup.kept.release', { count: selectedKept.length })}
                </Button>
              {/if}
              <Button
                variant="secondary"
                onclick={() => {
                  isLetAllGoOpen = true;
                }}
              >
                {$t('system.cleanup.kept.release_all')}
              </Button>
            </div>
          {/if}
        </div>

        {#if keptItems.length === 0}
          <p class="text-muted text-center cleanup-kept-empty">
            {$t('system.cleanup.kept.none')}
          </p>
        {:else}
          <ul class="items-list list-rows">
            {#each keptItems as k (k.item_id)}
              <li class="item-row list-row">
                <div class="item-check">
                  <CheckField
                    checked={Boolean(selectedKeptIds[k.item_id])}
                    label={keptName(k)}
                    description={keptWhy(k)}
                    onchange={() => toggleKeptItem(k.item_id)}
                  >
                    {#snippet mark()}
                      {@render kindMark(k.kind)}
                    {/snippet}
                  </CheckField>
                </div>
                {#if opens(k.kind)}
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-label={$t('system.cleanup.preview.open', { item: k.title })}
                    onclick={() => {
                      previewKeptId = k.item_id;
                    }}
                  >
                    {$t('system.cleanup.details.open')}
                  </Button>
                {/if}
              </li>
            {/each}
          </ul>
        {/if}
      </section>

      {#if previewKept}
        {@render preview(
          previewKept.title,
          previewKept.kind,
          [{ label: keptWhy(previewKept), value: '' }],
          '',
          () => {
            previewKeptId = null;
          },
        )}
      {/if}
    </div>
  {/if}
  </div>
</DashboardPage>

<!-- Delete Confirmation Dialogue -->
<ConfirmDialog
  open={isDeleteModalOpen}
  title={$t('system.cleanup.confirm.title', { what: deleteWhat })}
  consequences={[
    $t('system.cleanup.confirm.frees', { size: formatBytes(selectedFreedBytes, $currentLocale) }),
    $t('system.cleanup.confirm.stays'),
    ...(uncheckedCount > 0 ? [$t('system.cleanup.confirm.kept', { count: uncheckedCount })] : []),
  ]}
  actionLabel={$t('system.cleanup.confirm.do')}
  cancelLabel={$t('system.cleanup.confirm.back')}
  busy={isDeleting}
  testid="cleanup-confirm"
  onConfirm={confirmDelete}
  onClose={closeDeleteModal}
/>

<!-- Letting every kept item go asks first; it deletes nothing, so nothing of it is red. -->
<Dialog
  open={isLetAllGoOpen}
  title={$t('system.cleanup.kept.confirm_all', { count: keptItems.length })}
  testid="cleanup-let-all-go"
  onClose={() => {
    isLetAllGoOpen = false;
  }}
>
  <svelte:fragment slot="footer">
    <Button
      variant="ghost"
      onclick={() => {
        isLetAllGoOpen = false;
      }}
    >
      {$t('system.cleanup.confirm.back')}
    </Button>
    <Button variant="primary" onclick={() => letKeptGo(true)}>
      {$t('system.cleanup.kept.release_all')}
    </Button>
  </svelte:fragment>
</Dialog>

<style>
  .cleanup-container {
    /* The dashboard template owns the page's width and its inset; the view spans its grid. */
    grid-column: 1 / -1;
    min-inline-size: 0;
    container: cleanup / inline-size;
  }

  .cleanup-header__titles {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .cleanup-title {
    font-size: var(--text-2xl);
    font-weight: 700;
    margin: 0;
    color: var(--color-text-primary);
  }

  /* A sentence, so it wraps as running text with the line height of one. */
  .empty-state__text {
    margin: 0;
    color: var(--color-text-secondary);
    line-height: 1.5;
  }

  .card {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-5);
    margin-block-end: var(--space-6);
  }

  .summary-card {
    background-color: var(--color-bg-subtle);
  }

  .summary-card--highlight,
  .item-row--highlight {
    outline: 2px solid var(--color-brand);
    outline-offset: 2px;
  }

  /* The job is one column; an opened item stands beside it where the page is wide enough. */
  .cleanup-job {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-6);
    align-items: start;
  }

  @container cleanup (min-width: 60rem) {
    .cleanup-job--open {
      grid-template-columns: minmax(0, 3fr) minmax(0, 2fr);
    }
  }

  .cleanup-job__list {
    min-inline-size: 0;
  }

  /* The title and the words beside it stand on one line of text. */
  .preview-head {
    display: flex;
    align-items: baseline;
    gap: var(--space-3);
    flex-wrap: wrap;
    margin-block-end: var(--space-2);
  }

  .preview-title {
    flex: 1;
    min-inline-size: 0;
    margin: 0;
    font-size: var(--text-lg);
    font-weight: 600;
    overflow-wrap: anywhere;
  }

  .preview-loses {
    margin-block: var(--space-3) 0;
    color: var(--color-text-primary);
  }

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    flex-wrap: wrap;
    gap: var(--space-3);
    margin-block-end: var(--space-3);
  }

  .card-actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
  }

  .card-title {
    font-size: var(--text-lg);
    font-weight: 600;
    margin: 0 0 var(--space-3) 0;
  }

  .card-header .card-title {
    margin: 0;
  }

  .summary-content {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-4);
  }

  .summary-freed__text {
    font-weight: 700;
    color: var(--color-success);
  }

  .details-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-3);
    margin-block-end: var(--space-4);
  }

  .details-head__acts {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .section-title {
    font-size: var(--text-lg);
    font-weight: 600;
    margin-block-end: var(--space-4);
  }

  .partial-note {
    margin-block: 0 var(--space-3);
  }

  .project-card {
    padding: 0;
    overflow: hidden;
  }

  .project-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: var(--space-4) var(--space-5);
    background-color: var(--color-bg-subtle);
    border-block-end: 1px solid var(--color-border);
  }

  /* The mark stands first in the line of the name. */
  .project-name h3 {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin: 0;
    font-size: var(--text-base);
    font-weight: 600;
  }

  .items-list {
    list-style: none;
    padding: 0;
    margin: 0;
  }

  /* A row without a check keeps its colours: it is kept, not switched off. */
  .item-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-2) var(--space-5);
    border-block-end: 1px solid var(--color-border);
  }

  .item-check {
    flex: 1;
    min-inline-size: 0;
  }

  .item-size {
    white-space: nowrap;
  }

  .facts-list {
    list-style: none;
    margin: 0 0 var(--space-3) 0;
    padding: 0;
    font-size: var(--text-sm);
  }

  .facts-row {
    display: flex;
    justify-content: space-between;
    gap: var(--space-4);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .facts-row dt {
    color: var(--color-text-secondary);
  }

  .facts-row dd {
    margin: 0;
  }

  .facts-row__figures {
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
  }

  .cleanup-actions-bar {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-3);
    margin-block-start: var(--space-6);
    padding-block-start: var(--space-4);
    border-block-start: 1px solid var(--color-border);
  }

  .unchecked-note {
    margin-block-start: var(--space-2);
    font-style: italic;
  }

  .notice-alert {
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    margin-block-end: var(--space-4);
    font-size: var(--text-sm);
    font-weight: 500;
  }

  .notice-alert--success {
    background-color: var(--color-success-subtle);
    color: var(--color-success);
  }

  .notice-alert--danger {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
  }

  .cleanup-kept-empty {
    padding: var(--space-4);
  }

  @container cleanup (max-width: 40rem) {
    .cleanup-actions-bar {
      flex-direction: column;
      align-items: stretch;
    }
  }
</style>
