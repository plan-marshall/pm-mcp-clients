<script lang="ts">
  import { onDestroy, onMount, tick } from 'svelte';
  import { currentLocale, t } from '../i18n';
  import { formatTime } from '../display/format';
  import { awaitedText, holdCauseText } from '../utils/holdAwaits';
  import { stripControlSequences } from '../utils/outputSafety';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { subscribeRuntimeEvents } from '../stores/eventStream';
  import ErrorState from './ErrorState.svelte';
  import Skeleton from './Skeleton.svelte';
  import ActionBar from './ActionBar.svelte';
  import Button from './Button.svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import Dialog from './Dialog.svelte';
  import HoldResolutionModal from './HoldResolutionModal.svelte';
  import PlanSettingsModal from './PlanSettingsModal.svelte';
  import EpicSettingsDialog from './EpicSettingsDialog.svelte';
  import Icon from './Icon.svelte';
  import { EPIC_ACTS, actsFor, handledActIds, type ActSpec } from '../actions/byState';
  import {
    apiClient,
    type ArchiveCheck,
    type HoldRecord,
    type HoldResolutionResult,
    type IdentityMarkRecord,
    type PlanSettingsRecord,
    type WorkActions,
  } from '../api/client';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import { passesLeaveGuards } from '../forms';
  import {
    openCompletionReport,
    openEndedPlanView,
    openEpicView,
    openPlanView,
    runtimeStore,
    setChatOpen,
  } from '../stores/runtime';

  interface SettingsConflict {
    aspect: string;
    currentValue: string;
    wantedValue: string;
    revision: number;
  }

  interface Props {
    subjectId: string;
    subjectKind?: 'plan' | 'epic';
    projectId?: string;
    ended?: boolean;
    scope?: number;
    /** Whether the epic's own resource is read; without it the scope and the count are unknown. */
    scopeKnown?: boolean;
    /** Whether that read failed, so the bar says the true thing instead of "still being read". */
    resourceFailed?: boolean;
    /** How many of the epic's plans run; `null` when the view does not know, and then the question says the count is unknown. */
    running?: number | null;
    /** How many plans an epic's end affects, by their state (`3 running · 1 paused`). */
    planStateCounts?: { status: string; count: number }[];
    /** Why no plan of an epic can start now, named in the disabled Next plan's reason. */
    nextBlockedReason?: string;
    /** Whether a refused act is drawn in the panel itself; a view with a notice region below the head says `false` and renders the message there. */
    showInlineFailure?: boolean;
    /** Receives the failure message, cleared to `''` when it goes, when the panel does not draw it inline. */
    onFailureChange?: ((message: string) => void) | null;
    /** Receives the status line the panel would draw, cleared to `''` when it goes, so a view shows it above itself. */
    onNoticeChange?: ((message: string) => void) | null;
    nextPlan?: string;
    pullRequestNumber?: number | null;
    /** Whether an epic starts its plans by itself, as the epic resource reports it. */
    autoStart?: boolean | null;
    /** An epic's title, which _Epic settings…_ proposes the letters of its mark from. */
    epicTitle?: string;
    /** The identity mark an epic holds, which _Epic settings…_ opens its mark fields on. */
    epicMark?: IdentityMarkRecord | null;
    /** How many files a starting plan may share with a running one, as the epic resource reports it. */
    overlapMaxFiles?: number | null;
    onChanged?: () => void;
    /** An epic's review is opened by its view, which owns the review screen. */
    onReview?: (register: 'findings' | 'watches') => void;
    onDecompose?: () => void;
    /** Whether the panel stands in a list column's compact head: its main act alone, and no hold resolution (that stays on the plan's own page). */
    compact?: boolean;
    /**
     * The act that opens the chat in the side column of the page that hosts the panel. A host that
     * has no such column (a row menu, a list column's compact head) hands none, and the chat act
     * then opens the page of the plan or the epic with its chat (`chat.adoc#placement`).
     */
    onChat?: (() => void) | null;
    /** Replies that arrived while the chat was hidden, for the chat act's `CountBadge`. */
    chatCount?: number;
    /** Whether the bar is hidden: the panel is a headless act runner, its dialogues only (a row menu's acts). */
    hideBar?: boolean;
  }

  let {
    subjectId,
    subjectKind = 'plan',
    projectId = '',
    ended = false,
    scope = 0,
    scopeKnown = true,
    resourceFailed = false,
    running = null,
    planStateCounts = [],
    nextBlockedReason = '',
    showInlineFailure = true,
    onFailureChange = null,
    onNoticeChange = null,
    nextPlan = '',
    pullRequestNumber = null,
    autoStart = null,
    epicTitle = '',
    epicMark = null,
    overlapMaxFiles = null,
    onChanged = () => {},
    onReview = () => {},
    onDecompose = () => {},
    compact = false,
    onChat = null,
    chatCount = 0,
    hideBar = false,
  }: Props = $props();

  let actions = $state<WorkActions | null>(null);
  /** The automatic mode the last act set, paired with the authoritative value it superseded so a lagging read cannot undo it while any later change releases it. */
  let autoValue = $state<boolean | null>(null);
  let autoBaseline = $state<boolean | null | undefined>(undefined);
  /** The common-files limit the last act set, paired with the authoritative value it superseded. */
  let overlapValue = $state<number | null>(null);
  let overlapBaseline = $state<number | null | undefined>(undefined);
  let archiveCheck = $state<ArchiveCheck | null>(null);
  /** Whether the archive check read failed, so its absence is not "still being read". */
  let archiveCheckFailed = $state(false);
  let busy = $state(false);
  let notice = $state('');
  let failure = $state('');
  /** The hold-read warning currently shown, so a later successful read clears only that one. */
  let holdReadFailure = $state('');
  let alive = true;
  let holdRequest = 0;
  let holdDialog = 0;
  let dialogOpening = 0;
  let lastSubjectKey = '';
  onDestroy(() => {
    alive = false;
  });

  /** The label of the archive check's carried line: the counts print below the checks, never raw. */
  const ARCHIVE_CARRIED = 'control.archive.carried';

  /** @param message the failure to show, or `''` to clear it */
  function setFailure(message: string): void {
    if (!alive) return;
    failure = message;
    onFailureChange?.(message);
  }

  /** @param message the notice to show, or `''` to clear it */
  function setNotice(message: string): void {
    if (!alive) return;
    notice = message;
    onNoticeChange?.(message);
  }

  /** @param subject the subject identity a request was started for @returns whether it still owns the panel */
  function ownsSubject(subject: string): boolean {
    return alive && subjectIdentity() === subject;
  }

  /** The process tree of this plan, when the store holds it; the end dialogue counts what ends from it. */
  const endTree = $derived(
    subjectKind === 'plan' && $runtimeStore.currentProcessTree?.plan_id === subjectId
      ? $runtimeStore.currentProcessTree
      : null,
  );

  /**
   * @param tree a plan's process tree
   * @returns how many of its jobs and tasks run now
   */
  function runningWork(tree: typeof endTree): { jobs: number; tasks: number } {
    let jobs = 0;
    let tasks = 0;
    const visit = (node: NonNullable<typeof endTree>['nodes'][number]): void => {
      if (node.state === 'not_in_plan') return;
      if (node.leaf_job?.status === 'running') jobs++;
      for (const task of node.leaf_tasks ?? []) {
        if (task.status === 'running') tasks++;
      }
      for (const sub of node.sub_nodes ?? []) visit(sub);
    };
    for (const node of tree?.nodes ?? []) visit(node);
    return { jobs, tasks };
  }

  /** The epic an ended plan tells, where the plan belongs to one. */
  const endEpicTitle = $derived(endTree?.epic?.title || endTree?.epic?.epic_id || '');

  let settings = $state<PlanSettingsRecord | null>(null);
  let settingsOpen = $state(false);
  let settingsConflict = $state<SettingsConflict | null>(null);
  let settingsNotice = $state('');

  let epicSettingsOpen = $state(false);
  let epicSettingsNotice = $state('');

  let holds = $state<HoldRecord[]>([]);
  /** The error code of a failed read of the acts, or null while the read succeeded or runs. */
  let loadFailed = $state<string | null>(null);
  /** The panel's own root element: the focus recovery searches its own acts, never another panel's. */
  let rootElement: HTMLElement | null = null;
  let holdOutcome = $state<HoldResolutionResult | null>(null);
  let holdOpen = $state(false);
  let activeHold = $state<HoldRecord | null>(null);

  let loadedSubject = $state('');

  type ControlDialog = 'pause' | 'end' | 'over-scope' | 'overlap' | 'archive' | null;

  let dialog = $state<ControlDialog>(null);
  let pausePoint = $state('task');
  let endAction = $state<'cancel' | 'abandon' | 'abort'>('cancel');
  let endReason = $state('');
  let closePullRequest = $state(false);
  let overlapCount = $state(0);

  /** The epic's own cancellation, which asks for the plans and a reason (<<cancel-epic>>). */
  let epicCancelOpen = $state(false);
  let cancelWithPlans = $state(true);
  let cancelReason = $state('');

  /**
   * The control the focus goes back to once `busy` clears, when the opener was disabled while the
   * act ran. Without it the focus would drop to the body: a disabled control cannot take it.
   */
  let focusAfterBusy = $state<HTMLElement | 'bar' | null>(null);

  /** The control that opened the dialog, so the focus goes back to it when the dialog closes. */
  let opener: HTMLElement | null = null;

  let authoritativeAuto = $derived(autoStart ?? actions?.auto_enabled);
  let authoritativeOverlap = $derived(overlapMaxFiles ?? actions?.overlap_max_files);
  let automatic = $derived(autoValue ?? authoritativeAuto !== false);
  let commonFiles = $derived(overlapValue ?? authoritativeOverlap ?? 0);
  let hasEpicResource = $derived(autoStart !== null || overlapMaxFiles !== null);
  let offerEpicSettings = $derived(
    subjectKind === 'epic' && !ended && (!hideBar || hasEpicResource),
  );

  /**
   * The acts of the subject's kind the panel runs, derived from the action tables with the plan
   * page's `decision` act excluded; anything else a runtime offers is dropped.
   */
  let handledActs = $derived(handledActIds(subjectKind === 'epic' ? 'epic' : 'plan'));

  /** The state the acts of this panel are derived from. */
  let actState = $derived(planState());
  let actSpecs = $derived(
    ended
      ? [
          {
            id: 'chat',
            labelKey: 'control.plan.chat',
            advisoryKey: 'control.plan.chat_ended.title',
            role: 'secondary' as const,
          },
        ]
      : // Only the acts this panel can run reach the bar: an id the runtime offers beyond this set
        // (the plan page's `decision` among them) would otherwise be posted to a route that does
        // not take it, or drawn with a label no catalogue carries.
        actsFor(subjectKind, actState, actions?.actions).filter(
          (spec) =>
            handledActs.has(spec.id) &&
            !(subjectKind === 'epic' && spec.id === 'settings' && !offerEpicSettings) &&
            !(compact && (spec.id === 'findings' || spec.id === 'watches')),
        ),
  );
  let barActs = $derived(actSpecs.map(toBarAct));

  let epicTableActs = $derived(new Set((EPIC_ACTS[actState] ?? []).map((spec) => spec.id)));
  let autoActionSpec = $derived(actSpecs.find((spec) => spec.id === 'auto'));
  let commonFilesActionSpec = $derived(actSpecs.find((spec) => spec.id === 'common_files'));
  let epicAutoEditable = $derived(
    epicTableActs.has('auto') && Boolean(autoActionSpec) && !autoActionSpec?.disabled,
  );
  let epicCommonFilesEditable = $derived(
    epicTableActs.has('common_files') &&
      Boolean(commonFilesActionSpec) &&
      !commonFilesActionSpec?.disabled,
  );
  let epicAutoDisabledReason = $derived(
    epicAutoEditable
      ? ''
      : (autoActionSpec?.disabledReason ??
          $t('control.epic.settings.unavailable_state', { state: actState })),
  );
  let epicCommonFilesDisabledReason = $derived(
    epicCommonFilesEditable
      ? ''
      : (commonFilesActionSpec?.disabledReason ??
          $t('control.epic.settings.unavailable_state', { state: actState })),
  );

  /**
   * @returns the state word the acts-by-state table knows
   */
  function planState(): string {
    const state = actions?.state ?? 'running';
    if (state === 'waiting') return 'waiting_for_you';
    if (ended) return 'ended';
    return state;
  }

  /**
   * @param spec the act's table entry
   * @returns why the act cannot run, in the client's words where the design names them: a landing
   *   epic's _Archive_ waits for its ledger (`work-actions.adoc#epic-actions`)
   */
  function actReasonOf(spec: ActSpec): string | undefined {
    const archiveWaits =
      subjectKind === 'epic' && actState === 'landing' && spec.id === 'archive' && spec.disabled;
    return archiveWaits ? $t('control.epic.archive_landing') : spec.disabledReason;
  }

  /**
   * @param spec the act's table entry
   * @returns the act as the bar draws it, refused while the epic's own resource is not read
   */
  function toBarAct(spec: ActSpec) {
    const waitingForEpic = subjectKind === 'epic' && !scopeKnown && spec.id === 'next';
    const noNextPlan =
      subjectKind === 'epic' &&
      scopeKnown &&
      spec.id === 'next' &&
      nextPlan === '' &&
      nextBlockedReason !== '';
    const disabled = spec.disabled || waitingForEpic || noNextPlan;
    return {
      id: spec.id,
      label: label(spec.id),
      advisory: spec.advisoryKey ? $t(spec.advisoryKey) : undefined,
      role: spec.role,
      destructive: spec.destructive,
      disabled,
      disabledReason: waitingForEpic
        ? $t(resourceFailed ? 'control.epic.next_unreadable' : 'control.epic.next_waiting')
        : noNextPlan
          ? $t('control.epic.next_none', { reasons: nextBlockedReason })
          : actReasonOf(spec),
      ...(spec.id === 'chat' && chatCount > 0
        ? {
            count: chatCount,
            countLabel: $t('control.chat.replies', { count: chatCount }),
          }
        : {}),
    };
  }

  /** The label of one action, by the subject's kind. */
  function label(action: string): string {
    if (subjectKind === 'epic') {
      switch (action) {
        case 'next':
          return nextPlan
            ? $t('control.epic.next', { plan: nextPlan })
            : $t('control.epic.next_any');
        case 'auto':
          return $t('control.epic.auto', {
            mode: automatic ? 'on' : 'off',
          });
        case 'common_files':
          return $t('control.epic.overlap', { count: commonFiles });
        case 'findings':
          return $t('control.epic.findings_review');
        case 'watches':
          return $t('control.epic.watches_review');
        case 'decompose':
          return $t('control.epic.decompose_again');
        case 'archive':
          return $t('control.epic.archive');
        case 'cancel':
          return $t('control.epic.cancel');
        case 'chat':
          return $t('control.epic.chat');
        case 'settings':
          return $t('control.epic.settings');
        default:
          return $t(`control.epic.${action}`);
      }
    }
    if (action === 'cancel' && actions?.hold_kind === 'integrity_hold') {
      return $t('control.end.action', { action: 'abort' });
    }
    return $t(`control.plan.${action}`);
  }

  /**
   * The wording of a plan's end: cancel, abandon, or the abort of an integrity hold. The action
   * the runtime offers for all three is `cancel` or `abandon`; abort is only the word for a plan
   * held by an integrity hold.
   */
  function endAct(): 'cancel' | 'abandon' | 'abort' {
    if (actions?.hold_kind === 'integrity_hold') {
      return 'abort';
    }
    return endAction;
  }

  /** @returns how the plan is archived, the word the end dialogue's consequence names */
  function endOutcome(): 'cancelled' | 'abandoned' | 'aborted' {
    const act = endAct();
    if (act === 'cancel') {
      return 'cancelled';
    }
    return act === 'abandon' ? 'abandoned' : 'aborted';
  }

  /**
   * Remembers the control that opened the next thing, so the focus can return to it.
   */
  function rememberOpener(): void {
    const active = document.activeElement;
    opener = active instanceof HTMLElement ? active : null;
  }

  /**
   * Opens a dialog, remembering the control the focus goes back to when it closes.
   *
   * @param next the dialog to show
   */
  function openDialog(next: Exclude<ControlDialog, null>): void {
    rememberOpener();
    setFailure('');
    dialogOpening += 1;
    dialog = next;
  }

  /**
   * Closes the dialog; its own `Dialog` gives the focus back to the control that opened it.
   *
   * A confirm disables the opener while the action runs, and a disabled control cannot take the
   * focus; the focus then waits for the request to settle, on the first act that can still run.
   */
  async function closeDialog(): Promise<void> {
    const previous = opener;
    dialog = null;
    opener = null;
    await tick();
    if (previous?.isConnected && !(previous as HTMLButtonElement).disabled) {
      return;
    }
    // The act that closed the dialog disables the whole bar while it runs. Keep the control to
    // return to, or the bar when it is gone, and give it the focus as soon as it is enabled again.
    focusAfterBusy = previous?.isConnected ? previous : 'bar';
  }

  // The confirmed act disables its opener until the request settles; the focus then returns to it,
  // or to the first control that can run when the act removed the opener (a pause leaves no pause).
  $effect(() => {
    if (busy || !focusAfterBusy) {
      return;
    }
    const target = focusAfterBusy;
    focusAfterBusy = null;
    if (target !== 'bar' && target.isConnected && !(target as HTMLButtonElement).disabled) {
      target.focus();
      return;
    }
    const ownAct = rootElement?.querySelector<HTMLButtonElement>(
      '[data-testid="control-actions"] button:not([disabled])',
    );
    if (ownAct) ownAct.focus();
    else void focusOpenedHeading({ onlyIfLost: true });
  });

  /** The events that change what the acts or holds of the subject offer. */
  const CONTROL_EVENTS: ReadonlySet<string> = new Set([
    'phase.changed',
    'plan.wait_changed',
    'activity.changed',
    'plan.revision_queued',
    'needs_operator.changed',
    'condition.raised',
    'condition.cleared',
    'hold.opened',
    'hold.changed',
    'hold.cleared',
    'scope.started',
    'scope.ended',
    'task.off_track',
    'step.opened',
    'step.closed',
    'instance.changed',
    'reset',
  ]);

  /**
   * @param event an event of the stream
   * @param data its payload
   * @returns whether the event names this panel's subject or one of its holds
   */
  function namesSubject(event: string, data: unknown): boolean {
    if (!CONTROL_EVENTS.has(event)) return false;
    if (event === 'reset') return true;
    const payload = (data ?? {}) as Record<string, unknown>;
    // The stream delivers the envelope's data, whose scope names the subject of the event.
    const scope = payload['scope'];
    if (scope !== null && typeof scope === 'object') {
      const record = scope as Record<string, unknown>;
      const kind = record['kind'];
      const id = record['id'];
      if (typeof kind === 'string' && kind !== subjectKind) return false;
      if (id === subjectId) return true;
    }
    const candidates = [
      payload['plan_id'],
      payload['epic_id'],
      payload['subject_id'],
      payload['id'],
    ];
    return candidates.some((value) => value === subjectId);
  }

  onMount(() => {
    const unsubscribe = subscribeRuntimeEvents((event, data) => {
      if (namesSubject(event, data)) void load({ silent: true });
    });
    return () => unsubscribe();
  });

  /** Why the archive cannot run, or `undefined` while it can. */
  let archiveReason = $derived(
    archiveCheckFailed
      ? $t('control.archive.reason.unreadable')
      : archiveCheck === null
        ? $t('control.archive.reason.unread')
        : archiveCheck.passed
          ? undefined
          : archiveCheck.completion_review_first
            ? $t('control.archive.reason.review_first')
            : $t('control.archive.reason.open_check'),
  );

  /**
   * Routes an act the bar reports: the dialogs stay here, and the panel applies the rest.
   *
   * @param id the chosen act
   */
  function chooseAct(id: string): void {
    if (ended) {
      // Ended work offers its chat alone; no act of the table is posted from here.
      if (id === 'chat' || id === 'follow_up') {
        requestChat();
      }
      return;
    }
    if (subjectKind === 'epic') {
      chooseEpic(id);
      return;
    }
    if (id === 'pause') {
      pausePoint = actions?.pausing_point ?? 'task';
      openDialog('pause');
      return;
    }
    if (id === 'cancel' || id === 'abandon') {
      endAction = id;
      endReason = '';
      closePullRequest = false;
      openDialog('end');
      return;
    }
    if (id === 'resolve_hold') {
      void openHold();
      return;
    }
    if (id === 'report') {
      openCompletionReport(subjectId);
      return;
    }
    if (id === 'follow_up') {
      requestChat();
      return;
    }
    void handleAction(id);
  }

  /**
   * Runs one act as the bar's own entry would, loading the subject's acts first when the panel was
   * just mounted for it. A row menu hands its entries here, so an act has one runner in the view.
   *
   * The subject identity is captured first: if another row is chosen while the load is in flight,
   * the act chosen for the old row never reaches the new row's action runner. An act the server
   * marks unavailable is refused with its reason here, since the row does not carry the offered
   * list the bar reads.
   *
   * @param id the chosen act
   */
  export async function runAct(id: string): Promise<void> {
    const subject = subjectIdentity();
    if (actions === null) {
      await load();
    }
    if (subjectIdentity() !== subject) return;
    const offered = actions?.actions?.find((entry) => entry.action === id);
    if (offered && offered.available === false) {
      setFailure(
        $t('control.action.failed', {
          reason: offered.reason ?? $t('state.unknown'),
        }),
      );
      return;
    }
    chooseAct(id);
  }

  /**
   * @returns the identity of the subject this panel runs acts for, or `''` when the panel is
   *   unmounting and the prop that names the subject can no longer be read
   */
  function subjectIdentity(): string {
    try {
      return `${subjectKind}:${subjectId}`;
    } catch {
      return '';
    }
  }

  /** @param id the chosen act of an epic */
  function chooseEpic(id: string): void {
    if (id === 'next') {
      // The epic's own resource is not read: neither the scope nor the count is known, so the act
      // waits (its control says why) instead of starting a plan nothing has weighed.
      if (!scopeKnown) {
        return;
      }
      // A count the view does not know cannot be read as "a place is free": where the epic's
      // scope is known, ask and say that the count is unknown instead of showing it as none.
      // Without a scope (a row of Running Work) there is nothing to weigh, so the act starts.
      if (scope > 0 && (running === null || running >= scope)) {
        openDialog('over-scope');
        return;
      }
      void handleAction('next', { over_scope: false });
      return;
    }
    if (id === 'common_files') {
      overlapCount = commonFiles;
      openDialog('overlap');
      return;
    }
    if (id === 'settings') {
      if (!offerEpicSettings) {
        return;
      }
      epicSettingsNotice = '';
      epicSettingsOpen = true;
      return;
    }
    if (id === 'archive') {
      openDialog('archive');
      return;
    }
    if (id === 'cancel') {
      // The dialogue is new: a refusal of the attempt before it must not stand in it.
      setFailure('');
      cancelWithPlans = true;
      cancelReason = '';
      epicCancelOpen = true;
      return;
    }
    void handleAction(id);
  }

  /**
   * Sends the epic's cancel the dialogue confirmed, with the choice it made for the epic's plans.
   *
   * The bar is disabled while the act runs, so the focus returns to it when `busy` clears.
   */
  async function confirmEpicCancel(): Promise<void> {
    const reason = cancelReason.trim();
    if (!reason || busy) {
      return;
    }
    const from = document.activeElement;
    // The dialog stays open while the act runs: its busy guard ignores a second confirm, and a
    // refusal leaves the dialogue in place so the reason can be corrected and sent again.
    const accepted = await handleAction('cancel', { with_plans: cancelWithPlans, reason });
    if (!accepted) {
      return;
    }
    epicCancelOpen = false;
    focusAfterBusy =
      document.querySelector<HTMLElement>('[data-testid="action-bar-overflow"]') ??
      (from instanceof HTMLElement ? from : null);
  }

  async function confirmPause(): Promise<void> {
    const opening = dialogOpening;
    const accepted = await handleAction('pause', { point: pausePoint });
    if (accepted && opening === dialogOpening) await closeDialog();
  }

  async function confirmEnd(): Promise<void> {
    if (!endReason.trim()) return;
    const opening = dialogOpening;
    // The act the runtime offers is cancel or abandon; abort of an integrity hold is its wording.
    const act = endAction;
    const accepted = await handleAction(act, {
      reason: endReason.trim(),
      close_pr: closePullRequest,
    });
    if (accepted && opening === dialogOpening) await closeDialog();
  }

  async function confirmOverScope(): Promise<void> {
    const opening = dialogOpening;
    const accepted = await handleAction('next', { over_scope: true });
    if (accepted && opening === dialogOpening) await closeDialog();
  }

  async function confirmOverlap(): Promise<void> {
    const opening = dialogOpening;
    const accepted = await handleAction('common_files', { count: overlapCount });
    if (accepted && opening === dialogOpening) await closeDialog();
  }

  // A new subject starts from nothing; the panel is reused when Overview switches rows. An ended
  // transition of the same subject keeps the notice an act just set.
  $effect(() => {
    const key = `${subjectKind}:${subjectId}:${ended}`;
    if (key === loadedSubject) return;
    loadedSubject = key;
    const subjectKey = subjectIdentity();
    const sameSubject = subjectKey === lastSubjectKey;
    lastSubjectKey = subjectKey;
    actions = null;
    archiveCheck = null;
    archiveCheckFailed = false;
    holds = [];
    holdOpen = false;
    holdDialog += 1;
    activeHold = null;
    holdOutcome = null;
    autoValue = null;
    autoBaseline = undefined;
    overlapValue = null;
    overlapBaseline = undefined;
    if (!sameSubject) {
      setNotice('');
    }
    setFailure('');
    settingsOpen = false;
    settingsConflict = null;
    settingsNotice = '';
    epicSettingsOpen = false;
    epicSettingsNotice = '';
    dialog = null;
    epicCancelOpen = false;
    cancelWithPlans = true;
    cancelReason = '';
    void load();
  });

  let loadGeneration = 0;
  /** The newest started hold read; only that read may commit hold data. */
  let holdReadSeq = 0;
  /** Whether a read of the panel's state is running, so a retry cannot start a second one. */
  let loadPending = $state(false);

  async function load(options: { silent?: boolean } = {}): Promise<void> {
    if (!options.silent) {
      setFailure('');
      holdReadFailure = '';
    }
    loadPending = true;
    const generation = ++loadGeneration;
    loadFailed = null;
    /** Whether this read is still the latest started for the panel. */
    const current = (): boolean => alive && generation === loadGeneration;
    try {
      const next = ended
        ? null
        : subjectKind === 'epic'
          ? await apiClient.getEpicActions(subjectId)
          : await apiClient.getPlanActions(subjectId);
      if (!current()) return;
      actions = next;
      if (subjectKind === 'epic') {
        try {
          const check = await apiClient.getEpicArchiveCheck(subjectId);
          if (!current()) return;
          archiveCheck = check;
          archiveCheckFailed = false;
        } catch {
          if (!current()) return;
          archiveCheck = null;
          archiveCheckFailed = true;
        }
      } else {
        const holdSeq = ++holdReadSeq;
        try {
          const nextHolds = await apiClient.getPlanHolds(subjectId);
          if (!current()) return;
          if (holdSeq !== holdReadSeq) return;
          holds = nextHolds;
          if (holdReadFailure && failure === holdReadFailure) {
            setFailure('');
          }
          holdReadFailure = '';
          if (activeHold !== null) {
            const pinned = nextHolds.find((hold) => hold.hold_id === activeHold?.hold_id);
            if (pinned) activeHold = pinned;
            else if (holdOpen) closeHold();
            else activeHold = null;
          }
        } catch (err: unknown) {
          if (!current() || holdSeq !== holdReadSeq) return;
          // A failed read keeps the last shown holds and an open confirmation, and says so.
          const message = $t('control.hold.read_failed', { reason: reasonOf(err) });
          holdReadFailure = message;
          setFailure(message);
        }
      }
    } catch (err: unknown) {
      if (!current()) return;
      // For an epic, the archive check is never read when this read fails: it is not "still being
      // read", so the reason the archive cannot run must say the read failed — and an earlier check
      // is no longer the answer, so the dialog shows the failure and its retry.
      if (subjectKind === 'epic') {
        archiveCheckFailed = true;
        archiveCheck = null;
      }
      loadFailed = errorCodeOf(err) || 'server_failed';
      actions = null;
      if (hideBar) {
        setFailure($t('control.action.failed', { reason: reasonOf(err) }));
      } else if (!options.silent) {
        setFailure('');
      }
    } finally {
      // The newest read owns the flag: an earlier answer that lands late must not claim the panel
      // is idle while the read it started with is still running.
      if (current()) {
        loadPending = false;
      }
    }
  }

  function reasonOf(err: unknown): string {
    return actFailureText(err, $t('error.unknown.fix'));
  }

  $effect(() => {
    if (busy) return;
    if (autoValue !== null && authoritativeAuto !== autoBaseline) {
      autoValue = null;
      autoBaseline = undefined;
    }
    if (overlapValue !== null && authoritativeOverlap !== overlapBaseline) {
      overlapValue = null;
      overlapBaseline = undefined;
    }
  });

  /**
   * Applies an act and says whether the runtime accepted it, so a dialog can stay open on a
   * refusal instead of closing over the reason the operator has to correct.
   *
   * @param action the act's id
   * @param payload the act's named parameters
   * @returns `true` when the act went through
   */
  async function handleAction(
    action: string,
    payload: Record<string, unknown> = {},
  ): Promise<boolean> {
    const subject = subjectIdentity();
    const runningAtStart = running;
    const scopeAtStart = scope;
    setNotice('');
    setFailure('');
    if (action === 'settings') {
      if (subjectKind === 'epic') {
        if (offerEpicSettings) {
          epicSettingsNotice = '';
          epicSettingsOpen = true;
        }
        return true;
      }
      await openSettings();
      return true;
    }
    if (action === 'chat') {
      requestChat();
      return true;
    }
    if (subjectKind === 'epic' && (action === 'findings' || action === 'watches')) {
      onReview(action === 'findings' ? 'findings' : 'watches');
      return true;
    }
    if (subjectKind === 'epic' && action === 'decompose') {
      onDecompose();
      return true;
    }
    busy = true;
    const previousAuto = actions?.auto_enabled;
    const previousAuthoritativeAuto = authoritativeAuto;
    const previousAuthoritativeOverlap = authoritativeOverlap;
    try {
      const wanted = action === 'auto' ? { enabled: payload.enabled ?? !automatic } : payload;
      const response =
        subjectKind === 'epic'
          ? await apiClient.applyEpicAction(subjectId, action, wanted)
          : await apiClient.applyPlanAction(subjectId, action, wanted);
      if (!ownsSubject(subject)) return false;
      actions = response;
      if (action === 'auto') {
        const nextAuto =
          typeof response.auto_enabled === 'boolean'
            ? response.auto_enabled
            : typeof wanted.enabled === 'boolean'
              ? wanted.enabled
              : null;
        if (nextAuto !== null && nextAuto !== previousAuthoritativeAuto) {
          autoBaseline = previousAuthoritativeAuto;
          autoValue = nextAuto;
        } else {
          autoValue = null;
          autoBaseline = undefined;
        }
      }
      if (action === 'common_files') {
        const nextOverlap =
          typeof response.overlap_max_files === 'number'
            ? response.overlap_max_files
            : typeof wanted.count === 'number'
              ? wanted.count
              : null;
        if (nextOverlap !== null && nextOverlap !== previousAuthoritativeOverlap) {
          overlapBaseline = previousAuthoritativeOverlap;
          overlapValue = nextOverlap;
        } else {
          overlapValue = null;
          overlapBaseline = undefined;
        }
      }
      setNotice(noticeFor(action, wanted, previousAuto, response, runningAtStart, scopeAtStart));
      await load();
      if (!ownsSubject(subject)) return false;
      onChanged();
      return true;
    } catch (err: unknown) {
      if (ownsSubject(subject)) {
        setFailure($t('control.action.failed', { reason: reasonOf(err) }));
      }
      return false;
    } finally {
      if (alive) {
        busy = false;
      }
    }
  }

  /** What an act says of itself, where the runtime reports the value it set. */
  function noticeFor(
    action: string,
    payload: Record<string, unknown>,
    previousAuto: boolean | null | undefined,
    response: WorkActions,
    runningAtStart: number | null,
    scopeAtStart: number,
  ): string {
    if (action === 'auto') {
      const wanted = payload.enabled === true;
      if (previousAuto === wanted) {
        return $t('control.epic.auto_already', {
          epic: subjectId,
          mode: wanted ? 'on' : 'off',
        });
      }
      return wanted
        ? $t('control.epic.auto_on_done', { epic: subjectId })
        : $t('control.epic.auto_off_done', { epic: subjectId });
    }
    if (action === 'common_files') {
      return $t('control.epic.overlap_done', {
        epic: subjectId,
        count: Number(payload.count ?? response.overlap_max_files ?? 0),
        started: 'none',
      });
    }
    if (action === 'cancel' || action === 'abandon' || action === 'abort') {
      return $t('control.plan.ended_notice', { plan: subjectId });
    }
    if (action === 'next' && response.started_plan) {
      return $t('overview.epic.event.started', {
        plan: response.started_plan,
        running: runningAtStart === null ? '?' : runningAtStart + 1,
        scope: scopeAtStart,
      });
    }
    return '';
  }

  async function applyEpicSetting(
    action: 'auto' | 'common_files',
    payload: Record<string, unknown>,
  ): Promise<boolean> {
    epicSettingsNotice = '';
    const accepted = await handleAction(action, payload);
    if (!accepted) {
      epicSettingsNotice = failure;
      return false;
    }
    return true;
  }

  async function openSettings(): Promise<void> {
    settingsConflict = null;
    settingsNotice = '';
    try {
      settings = await apiClient.getPlanSettings(subjectId);
      settingsFormRevision = settings.revision;
      settingsOpen = true;
    } catch (err: unknown) {
      setFailure($t('control.action.failed', { reason: reasonOf(err) }));
    }
  }

  /**
   * The revision the dialogue's own last applied answer carried.
   *
   * Each field of one Save writes against this, never against the freshest revision the panel
   * holds: a write by someone else that lands between two of the dialogue's fields then yields the
   * conflict instead of being overwritten without one.
   */
  let settingsFormRevision = $state<number | null>(null);

  /**
   * Applies one field's value.
   *
   * @param payload the aspect, the value and the revision the dialogue opened with
   * @param fromForm whether the write is one of the settings dialogue's own fields, which send the
   *   revision of the dialogue's last applied answer rather than a freshly read one
   * @returns whether the runtime applied it, so the dialogue says _Saved_ only then
   */
  async function applySetting(
    payload: { aspect: string; value: string | null; revision: number },
    fromForm = false,
  ): Promise<boolean> {
    busy = true;
    settingsNotice = '';
    let applied = false;
    try {
      const revision = fromForm ? (settingsFormRevision ?? payload.revision) : payload.revision;
      const result = await apiClient.updatePlanSettings(
        subjectId,
        payload.aspect,
        payload.value,
        revision,
      );
      if (result.applied) {
        settingsConflict = null;
        settingsFormRevision = result.revision;
        applied = true;
        onChanged();
        // The write stands even if the refresh that follows fails; the next open reads again.
        try {
          settings = await apiClient.getPlanSettings(subjectId);
        } catch {
          // Nothing to report here: the field was applied, and the dialogs re-read on open.
        }
        settingsNotice = $t('control.settings.applies', {
          plan: subjectId,
          version: result.revision,
        });
      } else if (result.conflict) {
        // The token keeps the revision of the last successful write: an ordinary Save after a
        // conflict is refused again until the operator resolves it, and Apply again carries its own.
        settingsConflict = {
          aspect: payload.aspect,
          currentValue: result.current_value ?? '',
          wantedValue: payload.value ?? '',
          revision: result.revision,
        };
      } else if (result.state) {
        settingsNotice = $t('control.settings.too_late', {
          plan: subjectId,
          position: result.state,
        });
      }
    } catch (err: unknown) {
      settingsNotice = $t('control.settings.refused', {
        value: payload.value ?? '',
        reason: reasonOf(err),
      });
    } finally {
      busy = false;
    }
    return applied;
  }

  async function keepCurrent(): Promise<void> {
    settingsConflict = null;
    try {
      settings = await apiClient.getPlanSettings(subjectId);
      settingsFormRevision = settings.revision;
    } catch {
      // Keeping the current value needs no further read; the next open reads it again.
    }
  }

  /**
   * Opens the chat beside its subject: the side column of the page that hosts the panel, or, from a
   * host without one, the page of the plan or the epic with `chat=open`.
   */
  function requestChat(): void {
    if (onChat !== null) {
      onChat();
      return;
    }
    // The page and its chat open together or not at all: a form with unsaved changes asks first,
    // and on Stay the page that stays gets no chat of the page that was not opened.
    if (!passesLeaveGuards(requestChat)) return;
    // The page is opened as its row opens it, so the lens and the remembered place are the row's;
    // the chat is then the page's side column.
    const endedPlan = $runtimeStore.selectedPlanEnded ?? null;
    if (subjectKind === 'epic') {
      openEpicView(subjectId);
    } else if (ended && endedPlan?.plan_id === subjectId) {
      // The page keeps how the plan ended: its chat is the archive's, not a live one.
      openEndedPlanView(endedPlan);
    } else {
      openPlanView(subjectId);
    }
    setChatOpen(true);
  }

  async function resolveHold(payload: { act: string; reason?: string }): Promise<void> {
    const hold = activeHold;
    if (!hold) return;
    const subject = subjectIdentity();
    const opening = holdDialog;
    busy = true;
    setFailure('');
    try {
      const result = await apiClient.resolveHold(
        subjectId,
        hold.hold_id,
        payload.act,
        payload.reason,
      );
      if (!ownsSubject(subject)) return;
      holds = await apiClient.getPlanHolds(subjectId).catch(() => []);
      if (!ownsSubject(subject)) return;
      const sameOpening = opening === holdDialog;
      if (sameOpening) {
        holdOutcome = result;
      }
      if (result.released) {
        if (sameOpening) {
          holdOpen = false;
          activeHold = null;
        }
        // An act that ends the plan says so, never that it goes on.
        const endsPlan =
          subjectKind === 'plan' &&
          (payload.act === 'end_plan' || payload.act === 'abort' || payload.act === 'cancel');
        setNotice(
          endsPlan
            ? $t('control.plan.ended_notice', { plan: subjectId })
            : $t('control.hold.released', {
                subject: result.subject || subjectId,
              }),
        );
      } else if (sameOpening) {
        activeHold = holds.find((entry) => entry.hold_id === hold.hold_id) ?? hold;
      }
      onChanged();
    } catch (err: unknown) {
      if (ownsSubject(subject)) {
        setFailure($t('control.hold.act_failed', { reason: reasonOf(err) }));
      }
    } finally {
      if (alive) {
        busy = false;
      }
    }
  }

  function closeHold(): void {
    holdOpen = false;
    holdDialog += 1;
    activeHold = null;
    holdOutcome = null;
    setFailure('');
  }

  /**
   * Opens one hold on a fresh read: an earlier read may have failed, and the dialogue needs the
   * hold the runtime reports now. A failed read is reported instead of opening a dialogue whose
   * hold nobody confirmed any more.
   *
   * @param wanted the hold the operator asked to unblock, or none for the first hold reported
   */
  async function openHold(wanted?: HoldRecord | null): Promise<void> {
    const explicit = wanted !== null && wanted !== undefined;
    const subject = subjectIdentity();
    const request = ++holdRequest;
    setFailure('');
    holdOutcome = null;
    const wantedId = explicit
      ? wanted!.hold_id
      : (activeHold?.hold_id ?? holds[0]?.hold_id ?? null);
    if (subjectKind === 'plan') {
      try {
        let nextHolds: HoldRecord[] | null = null;
        // A newer panel read started while this read ran owns the list: read again until no newer
        // read overtook this one, so an older response never restores a cleared hold.
        while (nextHolds === null) {
          const holdSeq = ++holdReadSeq;
          const answer = await apiClient.getPlanHolds(subjectId);
          if (request !== holdRequest || !ownsSubject(subject)) return;
          if (holdReadSeq === holdSeq) nextHolds = answer;
        }
        holds = nextHolds;
      } catch (err: unknown) {
        if (request !== holdRequest || !ownsSubject(subject)) return;
        setFailure($t('control.hold.act_failed', { reason: reasonOf(err) }));
        return;
      }
    }
    const selected = explicit
      ? (holds.find((entry) => entry.hold_id === wantedId) ?? null)
      : (holds.find((entry) => entry.hold_id === wantedId) ?? holds[0] ?? null);
    if (selected === null) {
      return;
    }
    activeHold = selected;
    holdDialog += 1;
    holdOpen = true;
  }
</script>

<svelte:element
  this={hideBar ? 'div' : 'section'}
  class="work-control"
  data-testid="work-control"
  bind:this={rootElement}
  aria-label={hideBar ? undefined : $t('control.actions.title', { subject: subjectId })}
>
  {#if notice && !onNoticeChange}
    <p class="work-control__notice" data-testid="control-notice" role="status">{notice}</p>
  {/if}
  {#if failure && showInlineFailure && !holdOpen}
    <p class="work-control__failure" data-testid="control-failure" role="alert">{failure}</p>
  {/if}

  {#if subjectKind === 'plan' && holds.length > 0 && !compact && !hideBar}
    <ul class="control-holds" data-testid="control-holds">
      {#each holds as hold (hold.hold_id)}
        <li class="control-hold" data-testid={`control-hold-${hold.hold_id}`}>
          <div class="control-hold__text">
            <span class="control-hold__cause">{holdCauseText(hold, $t)}</span>
            {#if hold.since}
              <span class="control-hold__since text-muted"
                >{$t('control.hold.since', {
                  time: formatTime(hold.since, 'short', $currentLocale),
                })}</span
              >
            {/if}
            {#if hold.awaited}
              <span
                class="control-hold__awaited text-muted"
                data-testid={`hold-awaited-${hold.hold_id}`}
                >{$t('control.hold.awaits')}: {awaitedText(hold, $t, $currentLocale)}</span
              >
            {/if}
          </div>
          <Button
            variant="secondary"
            size="sm"
            data-testid={`open-hold-${hold.hold_id}`}
            aria-label={`${$t('control.hold.resolve_title')}: ${holdCauseText(hold, $t)}`}
            on:click={() => void openHold(hold)}
          >
            {$t('control.hold.resolve_title')}
          </Button>
        </li>
      {/each}
    </ul>
  {/if}

  {#if !hideBar}
    {#if ended}
      <div data-testid="control-actions">
        <ActionBar acts={barActs} {busy} {compact} onAct={chooseAct} />
      </div>
    {:else if actions}
      <div data-testid="control-actions">
        <ActionBar acts={barActs} {busy} {compact} onAct={chooseAct} />
      </div>
    {:else if loadFailed !== null}
      <div data-testid="control-actions">
        <ErrorState
          code={loadFailed}
          actionLabel={$t('common.action.retry')}
          onAct={() => void load()}
          titleLevel={3}
          compact
        />
      </div>
    {:else}
      <div data-testid="control-actions" class="control-actions__loading">
        <Skeleton shape="row" label={$t('control.actions.loading')} />
      </div>
    {/if}
  {/if}

  <Dialog
    open={dialog === 'pause'}
    title={$t('control.pause.title', { plan: subjectId })}
    onClose={closeDialog}
    testid="control-dialog-pause"
  >
    <fieldset class="control-body__choices">
      <legend class="control-body__legend">{$t('control.pause.where')}</legend>
      {#each ['now', 'task', 'phase'] as point (point)}
        <label class="control-body__choice">
          <input
            type="radio"
            name="pause-point-{subjectId}"
            value={point}
            aria-label={point === 'now'
              ? $t('control.pause.now')
              : point === 'task'
                ? $t('control.pause.after_task')
                : $t('control.pause.after_phase')}
            checked={pausePoint === point}
            onchange={() => (pausePoint = point)}
          />
          <span class="control-body__choice-text">
            <span>
              {point === 'now'
                ? $t('control.pause.now')
                : point === 'task'
                  ? $t('control.pause.after_task')
                  : $t('control.pause.after_phase')}
            </span>
            <span class="control-body__choice-explain">
              {$t(
                point === 'now'
                  ? 'control.pause.now.explain'
                  : point === 'task'
                    ? 'control.pause.after_task.explain'
                    : 'control.pause.after_phase.explain',
              )}
            </span>
          </span>
        </label>
      {/each}
    </fieldset>
    {#if failure}
      <p class="control-body__hint" role="alert" data-testid="control-dialog-failure">{failure}</p>
    {/if}
    <svelte:fragment slot="footer">
      <Button variant="ghost" data-testid="pause-keep" on:click={closeDialog}>
        {$t('control.pause.keep_running')}
      </Button>
      <Button
        variant="primary"
        data-testid="pause-confirm"
        disabled={busy}
        loading={busy}
        on:click={confirmPause}
      >
        {$t('control.pause.action')}
      </Button>
    </svelte:fragment>
  </Dialog>

  <ConfirmDialog
    open={dialog === 'end'}
    title={$t('control.end.title', { action: endAct(), plan: subjectId })}
    consequences={[$t('control.end.afterwards', { outcome: endOutcome() })]}
    actionLabel={$t('control.end.action', { action: endAct() })}
    cancelLabel={$t('control.end.keep', { action: endAct() })}
    {busy}
    confirmDisabled={!endReason.trim()}
    confirmDisabledReason={$t('control.end.reason_required')}
    testid="control-dialog-end"
    onConfirm={confirmEnd}
    onClose={closeDialog}
  >
    {#if endAct() !== 'abandon' && endTree}
      {@const work = runningWork(endTree)}
      <p class="control-body__line" data-testid="control-end-what-ends">
        <span class="control-body__label">{$t('control.end.label.what_ends')}</span>
        {$t('control.end.what_ends', { jobs: work.jobs, tasks: work.tasks })}
      </p>
    {/if}
    {#if endEpicTitle}
      <p class="control-body__line" data-testid="control-end-epic-told">
        <span class="control-body__label">{$t('control.plan.label.epic')}</span>
        {$t('control.plan.epic_told', { epic: endEpicTitle })}
      </p>
    {/if}
    {#if pullRequestNumber !== null}
      <p class="control-body__line">
        {$t('control.end.pr_open', { number: pullRequestNumber })}
      </p>
      <label class="control-body__choice">
        <input type="checkbox" bind:checked={closePullRequest} />
        {$t('control.end.close_pr_choice')}
      </label>
    {/if}
    <label class="control-body__field">
      {$t('control.end.label.reason')}
      <input
        type="text"
        data-testid="end-reason"
        bind:value={endReason}
        placeholder={$t('control.end.reason_required')}
      />
    </label>
    {#if !endReason.trim()}
      <p class="control-body__hint">{$t('control.end.reason_required')}</p>
    {/if}
    {#if failure}
      <p class="control-body__hint" role="alert" data-testid="control-dialog-failure">{failure}</p>
    {/if}
  </ConfirmDialog>

  <Dialog
    open={dialog === 'over-scope'}
    title={$t('control.epic.next_any')}
    onClose={closeDialog}
    testid="control-dialog-over-scope"
  >
    <p class="control-body__line" data-testid="over-scope">
      {#if running === null}
        {$t('control.epic.scope_unknown', {
          epic: subjectId,
          scope,
          plan: nextPlan,
        })}
      {:else}
        {$t('control.epic.scope_full', {
          epic: subjectId,
          running,
          scope,
          plan: nextPlan,
        })}
      {/if}
    </p>
    {#if failure}
      <p class="control-body__hint" role="alert" data-testid="control-dialog-failure">{failure}</p>
    {/if}
    <svelte:fragment slot="footer">
      <Button variant="ghost" data-testid="over-scope-leave" on:click={closeDialog}>
        {$t('control.epic.next_leave')}
      </Button>
      <Button
        variant="primary"
        data-testid="over-scope-confirm"
        disabled={busy}
        loading={busy}
        on:click={confirmOverScope}
      >
        {$t('control.epic.start_over_scope', {
          running: running === null ? 'unknown' : running + 1,
          scope,
        })}
      </Button>
    </svelte:fragment>
  </Dialog>

  <Dialog
    open={dialog === 'overlap'}
    title={$t('control.epic.overlap_change')}
    onClose={closeDialog}
    testid="control-dialog-overlap"
  >
    <p class="control-body__line">
      {$t('control.epic.overlap_means', { count: overlapCount })}
    </p>
    <label class="control-body__field">
      {$t('control.epic.overlap', { count: overlapCount })}
      <input type="number" min="0" data-testid="overlap-count" bind:value={overlapCount} />
    </label>
    {#if failure}
      <p class="control-body__hint" role="alert" data-testid="control-dialog-failure">{failure}</p>
    {/if}
    <svelte:fragment slot="footer">
      <Button variant="ghost" data-testid="overlap-leave" on:click={closeDialog}>
        {$t('control.epic.leave_it')}
      </Button>
      <Button
        variant="primary"
        data-testid="overlap-confirm"
        disabled={busy}
        loading={busy}
        on:click={confirmOverlap}
      >
        {$t('control.epic.overlap_save')}
      </Button>
    </svelte:fragment>
  </Dialog>

  <Dialog
    open={dialog === 'archive'}
    title={$t('control.archive.title', { epic: subjectId })}
    onClose={closeDialog}
    testid="control-dialog-archive"
  >
    {#if archiveCheck}
      {#if archiveCheck.completion_review_first}
        <p class="control-body__line" data-testid="archive-review-first">
          {$t('control.archive.review_first')}
        </p>
      {:else}
        <ul class="control-body__checks list-rows">
          {#each archiveCheck.lines as line (line.label)}
            {#if line.label !== ARCHIVE_CARRIED}
              <li class="control-body__check list-row" data-testid={`archive-line-${line.label}`}>
                <span class="control-body__check-glyph"
                  ><Icon
                    name={line.passed ? 'state.check' : 'state.error'}
                    size={16}
                    label={$t(
                      line.passed ? 'control.archive.check.passed' : 'control.archive.check.failed',
                    )}
                  /></span
                >
                <span>{$t(line.label)}</span>
                {#if line.note}
                  <span class="control-body__check-note">{line.note}</span>
                {/if}
                {#if line.action === 'review-findings'}
                  <Button
                    variant="ghost"
                    size="sm"
                    data-testid="archive-review-findings"
                    on:click={() => onReview('findings')}
                  >
                    {$t('control.archive.review_findings')}
                  </Button>
                {/if}
              </li>
            {/if}
          {/each}
        </ul>
        <p class="control-body__line" data-testid="archive-carried">
          {$t('control.archive.carried', {
            findings: archiveCheck.carried_findings,
            watches: archiveCheck.carried_watches,
          })}
        </p>
      {/if}
    {:else if archiveCheckFailed}
      <p class="control-body__line" data-testid="archive-check-failed" role="status">
        <span>{$t('control.archive.check_failed')}</span>
        <Button
          variant="ghost"
          size="sm"
          data-testid="archive-check-retry"
          disabled={busy || loadPending}
          on:click={() => void load()}
        >
          {$t('common.action.retry')}
        </Button>
      </p>
    {:else}
      <p class="control-body__line">
        <Skeleton shape="row" label={$t('control.archive.checking')} />
      </p>
    {/if}
    {#if failure}
      <p class="control-body__hint" role="alert" data-testid="control-dialog-failure">{failure}</p>
    {/if}
    <svelte:fragment slot="footer">
      <Button variant="ghost" data-testid="archive-not-yet" on:click={closeDialog}>
        {$t('control.archive.not_yet')}
      </Button>
      <Button
        variant="primary"
        data-testid="archive-confirm"
        disabled={busy || !archiveCheck?.passed}
        disabledReason={archiveReason}
        loading={busy}
        on:click={() => {
          void (async () => {
            const opening = dialogOpening;
            const accepted = await handleAction('archive');
            if (accepted && opening === dialogOpening) await closeDialog();
          })();
        }}
      >
        {$t('control.archive.action')}
      </Button>
    </svelte:fragment>
  </Dialog>
</svelte:element>

<ConfirmDialog
  open={epicCancelOpen}
  title={$t('control.cancel_epic.title', { epic: subjectId })}
  consequences={[$t('control.cancel_epic.afterwards')]}
  actionLabel={$t('control.cancel_epic.action')}
  cancelLabel={$t('control.cancel_epic.keep')}
  {busy}
  confirmDisabled={!cancelReason.trim()}
  confirmDisabledReason={$t('control.end.reason_required')}
  onConfirm={confirmEpicCancel}
  onClose={() => (epicCancelOpen = false)}
>
  {#if planStateCounts.length > 0}
    <p class="control-body__line" data-testid="epic-cancel-plans">
      {planStateCounts
        .map(({ status, count }) => `${count} ${$t(`epic.views.row.${status}`)}`)
        .join(' · ')}
    </p>
  {:else if running !== null}
    <p class="control-body__line" data-testid="epic-cancel-plans">
      {$t('control.cancel_epic.plans_line', { count: running })}
    </p>
  {/if}
  <fieldset class="control-body__choices">
    <legend class="control-body__legend">{$t('control.cancel_epic.label.plans')}</legend>
    <label class="control-body__choice">
      <input type="radio" name="epic-cancel-plans" bind:group={cancelWithPlans} value={true} />
      {$t('control.cancel_epic.plans_too')}
    </label>
    <label class="control-body__choice">
      <input type="radio" name="epic-cancel-plans" bind:group={cancelWithPlans} value={false} />
      {$t('control.cancel_epic.plans_on')}
    </label>
  </fieldset>
  <label class="control-body__field">
    {$t('control.end.label.reason')}
    <input type="text" data-testid="epic-cancel-reason" bind:value={cancelReason} />
  </label>
  {#if !cancelReason.trim()}
    <p class="control-body__hint">{$t('control.end.reason_required')}</p>
  {/if}
  {#if failure}
    <p class="control-body__hint" role="alert" data-testid="epic-cancel-failure">{failure}</p>
  {/if}
</ConfirmDialog>

{#if subjectKind === 'epic'}
  <EpicSettingsDialog
    epicId={subjectId}
    open={epicSettingsOpen}
    {busy}
    {projectId}
    {epicTitle}
    mark={epicMark}
    {ended}
    autoStart={automatic}
    {commonFiles}
    {scope}
    {scopeKnown}
    {running}
    autoEditable={epicAutoEditable}
    autoDisabledReason={epicAutoDisabledReason}
    commonFilesEditable={epicCommonFilesEditable}
    commonFilesDisabledReason={epicCommonFilesDisabledReason}
    notice={epicSettingsNotice}
    onApplyAuto={(enabled) => applyEpicSetting('auto', { enabled })}
    onApplyCommonFiles={(count) => applyEpicSetting('common_files', { count })}
    onClose={() => (epicSettingsOpen = false)}
  />
{:else}
  <PlanSettingsModal
    planId={subjectId}
    {settings}
    open={settingsOpen}
    {busy}
    conflict={settingsConflict}
    notice={settingsNotice}
    onApply={(payload) => applySetting(payload, true)}
    onApplyAgain={applySetting}
    onKeepCurrent={keepCurrent}
    onClose={() => (settingsOpen = false)}
  />
{/if}

<HoldResolutionModal
  hold={holdOpen ? activeHold : (activeHold ?? holds[0] ?? null)}
  open={holdOpen && !compact}
  {busy}
  {failure}
  project={projectId}
  outcome={holdOutcome}
  onResolve={resolveHold}
  onClose={closeHold}
  onActStart={() => setFailure('')}
/>

<style>
  .work-control {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  .control-holds {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .control-hold {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    justify-content: space-between;
    gap: var(--space-2);
    padding: var(--space-2);
    border-inline-start: 3px solid var(--color-attention);
    background-color: var(--color-bg-subtle);
    font-size: var(--text-sm);
  }

  .control-hold__text {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-inline-size: 0;
  }

  .control-hold__cause {
    overflow-wrap: anywhere;
  }

  .work-control__notice,
  .work-control__failure {
    margin: 0;
    padding: var(--space-2);
    border-radius: var(--radius-sm);
    font-size: var(--text-sm);
  }

  .work-control__notice {
    padding: 0;
    background-color: transparent;
    color: var(--color-text-secondary);
    border-radius: 0;
  }

  .work-control__failure {
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
  }

  .control-body__choices {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    border: none;
    margin: 0;
    padding: 0;
  }

  .control-body__legend {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .control-body__choice {
    display: flex;
    align-items: flex-start;
    gap: var(--space-2);
    min-height: 44px;
    font-size: var(--text-sm);
  }

  .control-body__choice-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-inline-size: 0;
  }

  .control-body__choice-explain {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .control-body__field {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .control-body__field input {
    min-height: 44px;
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
  }

  .control-body__label {
    color: var(--color-text-secondary);
    font-size: var(--text-xs);
  }

  .control-body__line {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .control-body__hint {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-attention-text);
  }

  .control-body__checks {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .control-body__check {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
  }

  .control-body__check-glyph {
    font-weight: 700;
  }

  .control-body__check-note {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }
</style>
