<script lang="ts">
  import { onMount, onDestroy, tick, untrack } from 'svelte';
  import { registerShortcut } from '../components/shortcuts';
  import { CHAT_SUBJECT_KINDS, type ChatSubjectKind } from '../chat/types';
  import { chatStoreFor, releaseChatStoreByKey } from '../chat/registry';
  import { chatActIn, focusedControl, returnFocusAfterChat } from '../chat/focus';
  import { subjectKeyFor } from '../chat/routes';
  import type { ChatStore } from '../chat/store';
  import Chat from '../components/Chat.svelte';
  import { t, currentLocale, hasMessage } from '../i18n';
  import Button from '../components/Button.svelte';
  import IconButton from '../components/IconButton.svelte';
  import NodeNarrative from '../components/NodeNarrative.svelte';
  import Spinner from '../components/Spinner.svelte';
  import Tabs, { type TabItem } from '../components/Tabs.svelte';
  import PlanChanges from '../components/PlanChanges.svelte';
  import PlanIntentPanel from '../components/PlanIntentPanel.svelte';
  import BuilderCheckList from '../components/BuilderCheckList.svelte';
  import OutlinePanel from '../components/OutlinePanel.svelte';
  import FlowRail, {
    type FlowRailNode,
  } from '../components/FlowRail.svelte';
  import OutlineTree, { type OutlineTreeRow } from '../components/OutlineTree.svelte';
  import SegmentedControl, {
    type SegmentedControlOption,
  } from '../components/SegmentedControl.svelte';
  import WorkControlPanel from '../components/WorkControlPanel.svelte';
  import WorkListColumn from '../components/WorkListColumn.svelte';
  import UpLink from '../components/UpLink.svelte';
  import ObjectPage from '../templates/ObjectPage.svelte';
  import KindMark from '../components/KindMark.svelte';
  import Chip from '../components/Chip.svelte';
  import PrChip from '../components/PrChip.svelte';
  import PhaseLabel from '../components/PhaseLabel.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import AttentionStrip from '../components/AttentionStrip.svelte';
  import Link from '../components/Link.svelte';
  import {
    ACTIVITY_EVENT,
    ACTIVITY_RESET_EVENT,
    apiClient,
    readActivityEntries,
    readActivityEntry,
    type ActivityEntry,
    type ProcessTree,
    type ProcessNode,
    type OpenWait,
    type LeafTask,
    type TaskActivity,
    type ProcessTokens,
    type ProcessEndedInfo,
    type TokenBreakdownItem,
    type ChangeSizeRecord,
    type OffTrackInfo,
    type OutlineRecord,
    type PlanIntentRecord,
  } from '../api/client';
  import {
    runtimeStore,
    addressOfState,
    closeTaskLevel,
    leaveGoneObject,
    openLensList,
    openTaskLevel,
    selectObjectTab,
    selectPlanChangeFile,
    selectPlanNode,
    setChatOpen,
  } from '../stores/runtime';
  import { changesIdentityMark, refreshesPlanProcess } from '../stores/refreshEvents';
  import { refreshesEpicView } from './epicEvents';
  import { PLAN_EVENTS, isPlanDecisionEvent } from './planEvents';
  import { refreshesIntentView, changedRevision } from '../components/intentEvents';
  import {
    formatBytes,
    formatSplit,
    formatTokens,
    formatDuration,
    formatDay,
    formatTime,
    dayOf,
    type Locale,
  } from '../display/format';
  import { stripControlSequences } from '../utils/outputSafety';
  import {
    getNodeDisplayName,
    getNodeKindIcon,
    getNodeStateIcon,
    getNodeStateText,
  } from '../utils/processNode';
  import {
    displayPruneReason,
    displayState,
    displayError,
    formatChangeSize,
    stateTone,
  } from '../display';
  import { activityRows, type ActivityRow } from '../display/activity';
  import { buildChain, upOf } from '../navigation/chain';
  import { formatAddress, PLAN_TABS, type Address, type PlanTab } from '../routes';
  import { writeAddress } from '../navigation/history';
  import CompletionReportView from './CompletionReportView.svelte';
  import DecisionView from './DecisionView.svelte';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import {
    initialFlowView,
    defaultFlowView,
    readFlowView,
    writeFlowView,
    type FlowView,
  } from '../utils/storage';
  import Icon from '../components/Icon.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { errorCodeOf, missingObjectCodeOf } from '../api/errors';

  let planId = $derived($runtimeStore.selectedPlanId || '');
  let lastLoadedPlanId: string | null = null;

  $effect(() => {
    const current = planId;
    if (current && lastLoadedPlanId !== null && current !== lastLoadedPlanId) {
      lastLoadedPlanId = current;
      plan = null;
      errorCode = null;
      // The size the previous plan's capture announced belongs to that plan: clear it here, because
      // `loadPlanProcess` reads `previousPlanId` from `plan`, which this branch has just emptied.
      changeFromEvent = null;
      runtimeStore.update((s) => ({ ...s, currentProcessTree: null }));
      reportPhaseBreakdown = null;
      reportRoleBreakdown = null;
      isLoadingBreakdown = false;
      showTokenBreakdown = false;
      queuedRevision = null;
      openDecision = null;
      decisionRequest += 1;
      intentLoading = false;
      intentSettled = false;
      intentError = null;
      outlineError = null;
      intentRequest += 1;
      intentRecord = null;
      outlineRecord = null;
      intentAnnounced = null;
      outlineAnnounced = null;
      // The drill path belongs to the plan left behind: a new plan opens at its top level.
      drillIds = [];
      drillOpenerId = null;
      void loadPlanProcess(true);
    } else if (current && lastLoadedPlanId === null) {
      lastLoadedPlanId = current;
    }
  });

  let plan = $state<ProcessTree | null>(null);
  const shownPlan = $derived(plan?.plan_id === planId ? plan : null);
  const storedPlan = $derived(
    $runtimeStore.currentProcessTree?.plan_id === planId
      ? $runtimeStore.currentProcessTree
      : null,
  );
  /**
   * The project whose work list the column shows. It comes from the plan that loaded and is held
   * across a switch, so a switch inside one project keeps the column — with its scroll and focus —
   * while the next plan loads; a plan of another project replaces it and the column reads that one.
   */
  let listProjectId = $state('');
  /** The epic of the plan the column's project came from, held across a switch inside it. */
  let listEpicId = $state<string | null>(null);
  /** The plan the retained project belongs to, so another plan's failed read never keeps it. */
  let listProjectFor = $state('');
  let isLoading = $state(true);
  let errorCode = $state<string | null>(null);

  // The page owns its subject's chat: the side column docks it, and hiding it keeps its store — and
  // its stream — running, so the act can count the replies that arrived meanwhile
  // (`chat.adoc#placement`, `navigation.adoc#side-columns`).
  const chatTarget = $derived({ kind: 'plan' as const, id: planId });
  const chatOpen = $derived($runtimeStore.chatOpen ?? false);
  // `$state.raw`: the store is assigned, never mutated through the proxy, and the registry's
  // release compares it by identity — a proxied copy would never match the store it holds.
  let chatStore = $state.raw<ChatStore | null>(null);
  let chatStoreKey = $state('');
  let chatHiddenReplies = $state(0);
  let chatConnected: ChatStore | null = null;

  $effect(() => {
    if (!liveChatDocked) {
      return;
    }
    const key = subjectKeyFor(chatTarget);
    if (key === chatStoreKey) {
      return;
    }
    // A change of subject leaves no stream and no store behind: the old chat is released first.
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatConnected = null;
    }
    chatStoreKey = key;
    chatStore = chatStoreFor(chatTarget);
  });

  $effect(() => {
    const store = chatStore;
    if (store === null) {
      chatHiddenReplies = 0;
      return;
    }
    return store.subscribe((value) => {
      chatHiddenReplies = value.hiddenReplies;
    });
  });

  $effect(() => {
    const store = chatStore;
    if (store === null || !liveChatDocked || store === chatConnected) {
      return;
    }
    chatConnected = store;
    void store.connect({ turnId: $runtimeStore.chatTurn });
  });

  // A subject change while the chat is hidden releases the chat the page held before.
  $effect(() => {
    const key = subjectKeyFor(chatTarget);
    if (chatStoreKey !== '' && key !== chatStoreKey) {
      if (chatStore !== null) {
        releaseChatStoreByKey(chatStoreKey, chatStore);
      }
      chatStore = null;
      chatStoreKey = '';
      chatConnected = null;
    }
  });

  $effect(() => {
    chatStore?.setVisible(liveChatDocked);
    // A plan that ends releases the live chat the page held: the chat about the ended work takes
    // its place in the side column, and the stream the running plan opened serves no visible
    // purpose any more. A running plan keeps its store while its chat is hidden.
    if (!liveChatDocked && ended !== null && chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
      chatStoreKey = '';
      chatConnected = null;
    }
  });

  onDestroy(() => {
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
    }
  });

  /** The act that opened the chat, which takes the focus back when the chat is hidden. */
  let chatOpener: HTMLElement | null = null;
  /** The acts of the plan on its own page, never those of a list column beside it. */
  let ownActs = $state<HTMLElement | null>(null);

  /** Opens the plan's chat in the page's side column. */
  function openPlanChat(): void {
    chatOpener = focusedControl();
    setChatOpen(true);
  }

  /** Hides the plan's chat, replacing the address without `chat`; the focus returns to its act. */
  function hidePlanChat(): void {
    setChatOpen(false);
    void returnFocusAfterChat(chatOpener, () => chatActIn(ownActs));
    chatOpener = null;
  }

  /**
   * The parent Up leads to, from what this view already holds: the epic of the plan, or the
   * project when the plan belongs to no epic (`navigation.adoc#up`).
   */
  const upParent = $derived(
    upOf(
      buildChain(
        $runtimeStore.currentRoute,
        {
          plan: shownPlan ?? storedPlan,
          planId,
          projectId: shownPlan?.project?.project_id ?? storedPlan?.project?.project_id ?? null,
        },
        $t,
      ),
      $runtimeStore.currentRoute,
    ),
  );
  /** The parent of the plan itself, for Up above the plan's column while a task is open beside it. */
  const planParent = $derived(
    upOf(
      buildChain(
        'plan',
        {
          plan: shownPlan ?? storedPlan,
          planId,
          projectId: shownPlan?.project?.project_id ?? storedPlan?.project?.project_id ?? null,
        },
        $t,
      ),
      'plan',
    ),
  );
  let showTokenBreakdown = $state(false);
  /** Whether the phone head's folded tokens and change line are open. */
  let headDetailsOpen = $state(false);
  let isLoadingBreakdown = $state(false);
  let reportPhaseBreakdown = $state<TokenBreakdownItem[] | null>(null);
  let reportRoleBreakdown = $state<TokenBreakdownItem[] | null>(null);
  /** The moment the day headers are measured at; a quiet timer moves it across midnight. */
  let clock = $state(Date.now());

  /**
   * The size the last `plan.change_captured` announced, or `null` before the plan's first capture
   * of this load.
   *
   * The line's figures come from the process resource or from the event, never summed here: the
   * plan's size is the whole change the runtime measured, and a list the runtime cut carries only
   * its listed files (`plan-view.adoc`, Change So Far).
   */
  let changeFromEvent = $state<ChangeSizeRecord | null>(null);

  /** A count the view raises on a capture, so the tab reads its list again. */
  let changesReloadToken = $state(0);

  /** The size of the plan's change: the event's figures, else the process resource's. */
  const changeSize = $derived<ChangeSizeRecord | null>(changeFromEvent ?? plan?.change ?? null);

  /** The tab a plan opens on when the address names none. */
  const DEFAULT_TAB: PlanTab = 'process';

  /**
   * The plan's tab the address names, or the default one the address omits.
   *
   * The plan carries the tab set of D6: Process (the default), Intent and Changes
   * (`plan-view-interaction.adoc#addresses`).
   */
  const activeTab = $derived<PlanTab>(
    PLAN_TABS.find((tab) => tab === $runtimeStore.objectTab) ?? DEFAULT_TAB,
  );

  /**
   * @param tab a tab of this view
   * @returns the id of its panel while that tab is the shown one, and none for the others
   */
  function panelIdOf(tab: PlanTab): string | undefined {
    // Only the shown tab has a panel in the document, so only it may name one.
    return tab === activeTab ? `plan-panel-${tab}` : undefined;
  }

  /** The catalogue key of each plan tab; the set itself is the router's `PLAN_TABS`. */
  const TAB_LABEL_KEYS: Record<PlanTab, string> = {
    process: 'plan.tab.process',
    intent: 'plan.tab.intent',
    changes: 'plan.tab.changes',
  };

  /**
   * The tabs of the plan's column, in the router's order: every plan tab, except Changes before
   * the first capture — the same condition as the size line's
   * (`plan-view-interaction.adoc#layout`).
   */
  const tabItems = $derived<TabItem[]>(
    PLAN_TABS.filter((tab) => tab !== 'changes' || changeSize !== null).map((tab) => ({
      id: tab,
      label: $t(TAB_LABEL_KEYS[tab]),
      panelId: panelIdOf(tab),
    })),
  );

  /**
   * @param tab the tab a person chose
   */
  function selectTab(tab: string): void {
    // The Tabs component emits the ids this view gave it, so the tab is one of the router's set.
    const known = PLAN_TABS.find((entry) => entry === tab);
    if (known) {
      selectObjectTab(known);
    }
  }

  /**
   * @param size the size the runtime served
   * @returns the catalogue's one-line form of it
   */
  function changeText(size: ChangeSizeRecord): string {
    return formatChangeSize(size, $t);
  }
  /**
   * How the plan on screen ended: the process resource's own record, or what Ended Work handed the
   * view. It reads the shown plan, so the plan the view left behind never says how this one ended.
   */
  let ended: ProcessEndedInfo | null = $derived(
    shownPlan?.ended ??
      ($runtimeStore.selectedPlanEnded?.plan_id === shownPlan?.plan_id
        ? $runtimeStore.selectedPlanEnded
        : null) ??
      null,
  );

  /**
   * Whether the plan's chat docks beside the page: the live chat of a running plan, and the chat
   * about the archived record of an ended one (`chat.adoc#placement`). Before the shown plan's own
   * read answers, nothing docks.
   */
  const chatDocked = $derived(chatOpen && shownPlan !== null);
  /** Whether the docked chat is the live one, whose store the page holds; an ended plan has none. */
  const liveChatDocked = $derived(chatDocked && ended === null);

  /** The plan waits for the operator: the strip and the decision head link belong to that state. */
  const waiting = $derived(
    plan !== null && (plan.phase_state === 'waiting_for_you' || plan.needs_operator),
  );

  /**
   * The open decision of the plan, read once the plan waits for one.
   *
   * The head link and the strip's wording both hang on it: a plan that waits for a hold or a
   * credential gets no decision sentence, and a plan whose decisions cannot be read keeps no link
   * to nowhere (`plan-view-interaction.adoc#layout`).
   */
  let openDecision = $state<{ planId: string; id: string } | null>(null);
  /** The decision read that owns the link; a superseded answer never writes it. */
  let decisionRequest = 0;
  /** Whether the last decision read failed, so a process refresh retries it. */
  let decisionReadFailed = $state(false);

  /**
   * The decision's id, when the link belongs to the plan on screen.
   *
   * The router reuses this view across plans, and a decision read that started for the previous
   * plan can land before the new plan's own read: the plan id kept beside the id keeps that
   * answer off the new plan's head.
   */
  const openDecisionId = $derived(
    openDecision !== null && openDecision.planId === planId ? openDecision.id : null,
  );

  async function loadOpenDecision(): Promise<void> {
    const request = ++decisionRequest;
    if (!planId) {
      openDecision = null;
      return;
    }
    const currentId = planId;
    try {
      const decisions = await apiClient.getDecisions({ plan: currentId });
      if (request !== decisionRequest || currentId !== planId) {
        return;
      }
      // Only a decision that blocks the plan is the plan's wait; one blocking an epic or a
      // project is not this page's.
      const decision = decisions.find((entry) => entry.blocks === 'plan') ?? null;
      openDecision = decision ? { planId: currentId, id: decision.id } : null;
      decisionReadFailed = false;
    } catch {
      if (request !== decisionRequest) {
        return;
      }
      openDecision = null;
      decisionReadFailed = true;
    }
  }

  $effect(() => {
    // Only the wait itself (and the plan) re-reads the decision: a process reload that leaves the
    // plan waiting keeps the link, so a refresh never adds a read of its own.
    const currentId = planId;
    if (currentId !== '' && waiting) {
      void loadOpenDecision();
    } else {
      decisionRequest += 1;
      openDecision = null;
    }
  });

  /** The queued revision the runtime reported for this plan, absent once it left the queue. */
  let queuedRevision = $state<QueuedRevisionView | null>(null);
  /** Counts the queued-revision events, so a process response that predates one yields to it. */
  let queuedRevisionEvent = 0;

  /** A queued revision as the plan head and its row show it. */
  interface QueuedRevisionView {
    /** The point it waits for. */
    applies: 'on_start' | 'after_task' | 'unknown';
    /** The task whose boundary it waits for, where the point is one. */
    taskId: string | null;
    /** Whether the chat that proposed it is still open. */
    chatOpen: boolean;
    /** The subject of that chat. */
    subjectKind: ChatSubjectKind | null;
    subjectId: string | null;
    /** The turn that proposed it, for the address of the chat at that turn. */
    turnId: string | null;
  }

  /**
   * Reads a queued revision as the wire carries it: the point it waits for and, where the point is
   * a task boundary, that task, and the chat that proposed it.
   *
   * @param value the revision (`queued_revision` of the resource or of its event)
   * @returns the revision, or `null` when nothing waits
   */
  function queuedRevisionOf(value: unknown): QueuedRevisionView | null {
    if (!value || typeof value !== 'object') {
      return null;
    }
    const record = value as Record<string, unknown>;
    const applies = record.applies;
    if (!applies || typeof applies !== 'object') {
      return null;
    }
    const key = textOf((applies as Record<string, unknown>).key) ?? '';
    const args = (applies as Record<string, unknown>).args;
    const taskId =
      args && typeof args === 'object' ? textOf((args as Record<string, unknown>).task_id) : null;
    const subject = record.subject;
    const subjectRecord =
      subject && typeof subject === 'object' ? (subject as Record<string, unknown>) : null;
    // Only a point the wire names is a point: an unknown key names no task, never a task boundary
    // with an empty id that the line would render as "applies after ".
    const point =
      key === 'chat.applies.on_start'
        ? ('on_start' as const)
        : key === 'chat.applies.after_task'
          ? ('after_task' as const)
          : ('unknown' as const);
    // A subject kind outside the closed set names no subject the app can route to.
    const rawKind = subjectRecord ? textOf(subjectRecord.kind) : null;
    const subjectKind =
      rawKind && (CHAT_SUBJECT_KINDS as readonly string[]).includes(rawKind)
        ? (rawKind as ChatSubjectKind)
        : null;
    return {
      applies: point,
      taskId,
      chatOpen: record.chat_open === true,
      subjectKind,
      subjectId: subjectRecord ? textOf(subjectRecord.id) : null,
      turnId: textOf(record.turn_id),
    };
  }

  /**
   * @param revision a queued revision
   * @returns the address of the chat that proposed it at its turn, or `null` when it has ended
   */
  function revisionChatHref(revision: QueuedRevisionView): string | null {
    if (!revision.chatOpen) {
      return null;
    }
    const turn = revision.turnId ? `&turn=${encodeURIComponent(revision.turnId)}` : '';
    const kind = revision.subjectKind;
    if (kind === null) {
      return plan ? `/plans/${encodeURIComponent(plan.plan_id)}?chat=open${turn}` : null;
    }
    switch (kind) {
      case 'decision':
        return revision.subjectId
          ? `/decisions/${encodeURIComponent(revision.subjectId)}?chat=open${turn}`
          : null;
      case 'epic':
        return revision.subjectId
          ? `/epics/${encodeURIComponent(revision.subjectId)}?chat=open${turn}`
          : null;
      case 'entry':
        return revision.subjectId
          ? `/entries/${encodeURIComponent(revision.subjectId)}?chat=open${turn}`
          : null;
      case 'plan':
        return revision.subjectId
          ? `/plans/${encodeURIComponent(revision.subjectId)}?chat=open${turn}`
          : plan
            ? `/plans/${encodeURIComponent(plan.plan_id)}?chat=open${turn}`
            : null;
    }
  }

  /**
   * @param revision a queued revision whose chat has ended
   * @returns where it came from, as the line names it
   */
  function revisionOriginOf(revision: QueuedRevisionView): string {
    return revision.subjectKind === 'decision' && revision.subjectId
      ? $t('control.chat.revision_origin', { origin: 'decision', id: revision.subjectId })
      : $t('control.chat.revision_origin', { origin: 'earlier' });
  }

  /**
   * Applies a `plan.revision_queued` of this plan: the chat revision it queued, and the point it
   * waits for. A payload without a `queued_revision` says the revision left the queue.
   *
   * @param data the event's payload
   */
  function applyQueuedRevision(data: unknown): void {
    if (!data || typeof data !== 'object') {
      return;
    }
    const payload = data as Record<string, unknown>;
    if (payload.plan_id !== planId) {
      return;
    }
    queuedRevisionEvent += 1;
    queuedRevision = queuedRevisionOf(payload.queued_revision);
  }

  /**
   * The plan-level off-track signal: the first off-track task's, found in the tree the process
   * resource already carries (the task-level banner stays in the inspector).
   */
  const planOffTrack = $derived<{ taskId: string; offTrack: OffTrackInfo } | null>(
    firstOffTrack(plan?.nodes ?? []),
  );

  /**
   * @param nodes the process tree
   * @returns the first off-track task and its signal at any depth, or `null`
   */
  function firstOffTrack(
    nodes: ProcessNode[],
  ): { taskId: string; offTrack: OffTrackInfo } | null {
    for (const node of nodes) {
      const task = (node.leaf_tasks ?? []).find((entry) => entry.off_track);
      if (task?.off_track) {
        return { taskId: task.task_id, offTrack: task.off_track };
      }
      const found = firstOffTrack(node.sub_nodes ?? []);
      if (found) {
        return found;
      }
    }
    return null;
  }

  /** The width of the object column itself, as its own `ResizeObserver` reports it. */
  let columnWidth = $state(0);
  /** The object column this view draws into; its width decides the side-by-side layout. */
  let columnElement = $state<HTMLElement | null>(null);
  /**
   * A node of the plan's object page. The column engine takes the object column off the page and
   * puts it back (a look at an earlier level, a chat that takes the room); the node is then a new
   * one, and the measuring below has to find the new main region.
   */
  let objectMark = $state<HTMLElement | null>(null);
  /** Whether the column is at least `720 px` wide, so Process and Changes stand side by side. */
  const wideColumn = $derived(columnWidth >= 720);

  /** The element whose width `columnObserver` reports. */
  let measuredColumn: HTMLElement | null = null;
  /** The one observer of the column's width, for as long as the view lives. */
  const columnObserver = new ResizeObserver((entries) => {
    columnWidth = entries.at(-1)?.contentRect.width ?? columnWidth;
  });
  onDestroy(() => columnObserver.disconnect());

  $effect(() => {
    // Re-observe when the page reaches the screen: its main region is the measured host, and it
    // only exists once the process has loaded.
    void plan;
    void isLoading;
    void objectMark;
    const host = columnElement;
    if (host === null) {
      return;
    }
    // The side column is inside this view: the main region is what actually narrows when the chat
    // docks, so the side-by-side layout is measured on the main, not on the outer column.
    const target = host.querySelector<HTMLElement>('[data-testid="object-page-main"]') ?? host;
    // A read of the process replaces `plan` and leaves the element as it is: the element is
    // observed once, and only another element is observed anew.
    if (target === measuredColumn) {
      return;
    }
    if (measuredColumn !== null) {
      columnObserver.unobserve(measuredColumn);
    }
    measuredColumn = target;
    columnObserver.observe(target);
  });

  /** The intent record the tab draws, and the outline it reads beside it. */
  let intentRecord = $state<PlanIntentRecord | null>(null);
  let outlineRecord = $state<OutlineRecord | null>(null);
  let intentLoading = $state(false);
  /**
   * Whether the Intent read answered at least once for this plan.
   *
   * The tab's first paint happens before its effect starts the read, so it must not say "not
   * written yet" in that moment; it waits in its loading state until the first answer arrives.
   */
  let intentSettled = $state(false);
  /** The failure of each record's read, until the next answer clears it. */
  let intentError = $state<string | null>(null);
  let outlineError = $state<string | null>(null);
  /** The revision each record announced on a runtime event, so `the record changed` is said once. */
  let intentAnnounced = $state<number | null>(null);
  let outlineAnnounced = $state<number | null>(null);
  /** Whether a superseded read asked for a change to be announced, so the newest read says it. */
  let announceCarried = false;
  /** The intent read that owns the tab; a superseded answer never writes a record. */
  let intentRequest = 0;

  /** The builder check the record carries, `null` where it carries none. */
  const intentCheck = $derived(intentRecord?.builder_check ?? null);

  /**
   * The failure a refresh answers, said once at the top of the tab. A first read draws its own
   * place instead: the tab's `ErrorState` for the intent, the outline's place for the outline.
   */
  const refreshError = $derived(
    intentError !== null && intentRecord !== null
      ? intentError
      : outlineError !== null && outlineRecord !== null
        ? outlineError
        : null,
  );

  /** Whether a refresh answered a new revision of either record. */
  const intentChanged = $derived(
    (intentAnnounced !== null && intentAnnounced === intentRecord?.revision) ||
      (outlineAnnounced !== null && outlineAnnounced === outlineRecord?.revision),
  );

  /**
   * Reads the intent record and the outline for the whole tab, the one reader of both in the plan
   * view: the panels draw what it hands them.
   *
   * The tab reads again whenever it is opened and whenever the runtime reports a change of the
   * records, so a record refine writes while the tab is closed reaches it. A failed refresh keeps
   * both records on screen and is said once at the top of the tab.
   *
   * `the record changed` is the runtime event's word alone: a reopened tab and a manual retry bring
   * the newer record without claiming a change happened under the person's eyes.
   *
   * @param announceChanges whether the read answers a change the runtime reported
   */
  async function loadIntent(announceChanges = false): Promise<void> {
    if (!planId) {
      return;
    }
    // A runtime event asked for the change to be said. A newer read may supersede this call before
    // it answers; the announcement then travels with the newest read, so a change under the
    // person's eyes is never dropped because a tab read overtook it.
    if (announceChanges) {
      announceCarried = true;
    }
    const request = ++intentRequest;
    const currentId = planId;
    intentLoading = true;
    // The tab's own effect reads this function: a state read before the first await would make
    // the settle of the read re-run the effect, and every open would cost a second read.
    const first = untrack(() => !intentSettled);
    try {
      const record = await apiClient.getPlanIntent(currentId);
      if (request !== intentRequest || currentId !== planId) {
        return;
      }
      intentAnnounced =
        announceChanges || announceCarried ? changedRevision(intentRecord, record, first) : null;
      intentRecord = record;
      intentError = null;
    } catch (err: unknown) {
      if (request !== intentRequest || currentId !== planId) {
        return;
      }
      // A failed read is not "refine wrote nothing": it says so and offers the read again.
      intentError = errorCodeOf(err);
    }
    if (intentRecord === null) {
      // Nothing stands to keep, so no outline read can change the tab: the tab's own state shows
      // the empty answer or the first read's failure, and the empty state stands at once. The
      // carried announcement belongs to the plan it was asked for; a read that ends here never
      // said it, so it must not travel to the next plan.
      intentLoading = false;
      intentSettled = true;
      announceCarried = false;
      return;
    }
    try {
      const outline = await apiClient.getPlanOutline(currentId);
      if (request !== intentRequest || currentId !== planId) {
        return;
      }
      outlineAnnounced =
        announceChanges || announceCarried ? changedRevision(outlineRecord, outline, first) : null;
      outlineRecord = outline;
      outlineError = null;
    } catch (err: unknown) {
      if (request !== intentRequest || currentId !== planId) {
        return;
      }
      // The records stay: a failed refresh is said beside them, never as a blank tab.
      outlineError = errorCodeOf(err);
    }
    if (request === intentRequest && currentId === planId) {
      intentLoading = false;
      intentSettled = true;
      // The newest read has answered: the carried announcement has been said.
      announceCarried = false;
    }
  }

  $effect(() => {
    if (activeTab === 'intent') {
      void loadIntent();
    }
  });

  /**
   * @param nodes the process tree
   * @returns the leaf task that runs, and its place among every leaf task, or `null`
   */
  function runningTaskPosition(nodes: ProcessNode[]): { n: number; m: number } | null {
    const tasks: LeafTask[] = [];
    function collect(list: ProcessNode[]): void {
      for (const node of list) {
        tasks.push(...(node.leaf_tasks ?? []));
        collect(node.sub_nodes ?? []);
      }
    }
    collect(nodes);
    const index = tasks.findIndex((task) => task.status === 'running');
    if (index < 0 || tasks.length === 0) {
      return null;
    }
    return { n: index + 1, m: tasks.length };
  }

  /** The duration phrase of the head's state sentence, and the task's place where the tree has one. */
  const stateSentence = $derived(
    [
      ...((plan?.duration_seconds ?? 0) > 0
        ? [
            $t('plan.view.state_for', {
              duration: formatDuration((plan?.duration_seconds ?? 0) * 1000, $currentLocale),
            }),
          ]
        : []),
      ...(() => {
        const position = plan ? runningTaskPosition(plan.nodes) : null;
        return position ? [$t('plan.view.task_position', { n: position.n, m: position.m })] : [];
      })(),
    ].join(' · '),
  );

  /** The address of the plan's process designer, the last of the plan's acts (`plan-view.adoc:59`). */
  const designerHref = $derived(
    plan ? `/designer?project=${encodeURIComponent(plan.project.project_id)}` : '',
  );

  /**
   * The caller's address: the store's own address for this plan, without the object opened in
   * place — its mode, tab, node, file, chat and lens context included, so a close returns to
   * exactly where the plan was opened from.
   *
   * @returns the caller's address
   */
  function callerAddress(): Address {
    const address: Address = { ...addressOfState($runtimeStore) };
    delete address.open;
    if (ended) address.mode = 'ended';
    return address;
  }

  /** The head link that opens the waiting decision in place beside the plan. */
  const decisionHref = $derived(
    openDecisionId === null
      ? ''
      : (formatAddress({ ...callerAddress(), open: { kind: 'decision', id: openDecisionId } }) ??
          ''),
  );

  /** The head link that opens the ended plan's completion report in place beside it. */
  const completionHref = $derived(
    ended
      ? (formatAddress({
          ...callerAddress(),
          open: { kind: 'completion-report', id: planId },
        }) ?? '')
      : '',
  );

  /** The decision the address opens in place beside the plan, when it names one. */
  const inPlaceDecisionId = $derived(
    $runtimeStore.openObject?.kind === 'decision' ? $runtimeStore.openObject.id : null,
  );

  /**
   * The completion report the address opens in place beside this plan, when it names one: another
   * plan's report is not this page's object.
   */
  const inPlaceReportId = $derived(
    $runtimeStore.openObject?.kind === 'completion-report' && $runtimeStore.openObject.id === planId
      ? $runtimeStore.openObject.id
      : null,
  );

  /** Whether this document opened the in-place object by a push of its own, so Back closes it. */
  let inPlacePushed = $state(false);
  /** Set while a close runs, so two close paths of one update never move the history twice. */
  let closingInPlace = false;

  // A new in-place object opens the next close again.
  $effect(() => {
    if ($runtimeStore.openObject !== null) {
      closingInPlace = false;
    } else {
      // No object is open: a flag from an earlier push must not make a later, loaded object close
      // by Back.
      inPlacePushed = false;
    }
  });

  /**
   * Opens one object in place beside the plan by a push of this document, so the history's back
   * closes it (`navigation.adoc#url`).
   *
   * @param kind the object's kind
   * @param id the object's id
   */
  function openInPlace(kind: 'decision' | 'completion-report', id: string | null): void {
    if (id === null) return;
    runtimeStore.update((s) => ({ ...s, openObject: { kind, id } }));
    // Only an address the writer actually pushed is closed by Back. A second activation of the same
    // link pushes nothing and keeps the flag of the push that opened the entry; one the bar already
    // showed when it was loaded leaves no entry, so its close replaces the address.
    if (writeAddress({ ...callerAddress(), open: { kind, id } }, 'push')) {
      inPlacePushed = true;
    }
  }

  /**
   * Closes the object opened in place: the history's back when this document pushed it, a replacing
   * write to the caller's address otherwise — an address that was loaded with `open=` has nothing
   * to go back to (`navigation.adoc#url`).
   */
  function closeInPlace(): void {
    if (closingInPlace) return;
    closingInPlace = true;
    if (inPlacePushed) {
      inPlacePushed = false;
      window.history.back();
      return;
    }
    runtimeStore.update((s) => ({ ...s, openObject: null }));
    writeAddress(callerAddress(), 'replace');
  }

  let tokenBreakdown: {
    byPhase: TokenBreakdownItem[];
    byRole: TokenBreakdownItem[];
  } = $derived({
    byPhase:
      (plan?.tokens_so_far?.by_phase?.length ? plan.tokens_so_far.by_phase : null) ??
      reportPhaseBreakdown ??
      [],
    byRole:
      (plan?.tokens_so_far?.by_role?.length ? plan.tokens_so_far.by_role : null) ??
      reportRoleBreakdown ??
      [],
  });

  /**
   * The task the address opens as this plan's next level, or `null` while the plan itself is the
   * object column. A task is a level of its own and carries the plan in its path
   * (`plan-view-interaction.adoc#layout`).
   */
  const taskLevelTaskId = $derived(
    $runtimeStore.currentRoute === 'task' ? ($runtimeStore.selectedTaskId ?? null) : null,
  );
  const ENDED_TASK_STATUSES = new Set(['done', 'failed', 'cancelled', 'ended', 'submitted']);

  /**
   * @param status a task's wire status
   * @returns whether the task has ended, so its tokens and activity speak in the past
   */
  function isEndedTaskStatus(status: string | null | undefined): boolean {
    return status !== null && status !== undefined && ENDED_TASK_STATUSES.has(status);
  }

  /** A refused act of the plan's control panel, drawn below the head so the acts do not jump. */
  let controlFailure = $state('');
  /** The status line an act of the plan leaves, shown in the page's notice region above the view. */
  let controlNotice = $state('');

  /**
   * The part the rail and the outline inspect. `phaseNode` is the path the address names; a plain
   * load names none, and the fallback stands in so the narrative never opens at "select something"
   * while the rail or the outline shows an item (`plan-view-interaction.adoc#defaults`).
   */
  let fallbackNodeId = $state<string | null>(null);
  const selectedNodeId = $derived(
    nodeIdOfPath(plan?.nodes ?? [], $runtimeStore.phaseNode ?? null) ?? fallbackNodeId,
  );
  const selectedNode = $derived(findNode(plan?.nodes ?? [], selectedNodeId));
  /** The part of the process the open task of the task level belongs to, or `null`. */
  const taskPartNodeId = $derived(
    taskLevelTaskId !== null && plan !== null ? findTaskNodeId(plan.nodes, taskLevelTaskId) : null,
  );
  let taskActivity = $state<TaskActivity | null>(null);
  let isLoadingActivity = $state(false);
  /** Set by a failed activity read, so the next accepted read of the plan reads it again. */
  let activityReadFailed = $state(false);
  /** Bumped when a failed activity read is to be retried; the effect below depends on it. */
  let activityRetryToken = $state(0);

  /** The view of the Process tab: the flow rail or its text equivalent, the outline. */
  let processView = $state<FlowView>('flow');
  /** Whether the operator chose the view during this visit, so a failed write keeps the choice. */
  let viewChosen = false;
  /** The ids of the nodes opened one step down in the rail (the path). */
  let drillIds = $state<string[]>([]);
  /** The node whose Open started the current drill step, to return the focus to on the way back. */
  let drillOpenerId: string | null = null;
  /** The rail and the outline, for moving the focus and revealing a row on the jump. */
  let railComponent = $state<{ focusNode: (id: string) => void } | null>(null);
  let outlineComponent = $state<{ reveal: (id: string) => void } | null>(null);
  /** The phone-width query that sets the default view when nothing is stored, and its listener. */
  let viewMediaQuery: MediaQueryList | null = null;

  /**
   * Follows the width's default while no view is stored; a remembered choice wins over it.
   *
   * @param event the media query change
   */
  function onViewMediaChange(event: MediaQueryListEvent): void {
    if (!viewChosen && readFlowView() === null) {
      processView = defaultFlowView(event.matches);
    }
  }

  /** Every node the process omitted from the tree, at any depth. */
  let prunedNodes = $derived(collectNotInPlan(plan?.nodes ?? []));

  /**
   * The distinct reasons of the omitted nodes, shown once in the pruned group through the
   * catalogue's words, never as the raw reason.
   */
  let prunedReasons = $derived([
    ...new Set(
      prunedNodes
        .map((node) => node.prune_reason)
        .filter((reason): reason is string => Boolean(reason)),
    ),
  ]);

  let unsubscribeEvents: (() => void) | null = null;
  let unsubscribeActivity: (() => void) | null = null;
  /** Bumped on epic-moving events, so the work column reloads the compact epic head and rows. */
  let epicListRefresh = $state(0);
  let clockTimer: ReturnType<typeof setInterval> | null = null;
  /**
   * The activity load that owns the panel.
   *
   * A task request can resolve after the operator selected something else; the generation is
   * bumped on every load and on every switch away from a task, so a stale answer never replaces
   * the current feed and never opens a subscription the operator cannot see.
   */
  let activityLoadGeneration = 0;
  /**
   * The read that replaces the list after the stream lost entries, while it runs: the entries the
   * stream delivers meanwhile, and whether the stream reported a loss again.
   *
   * `null` while no such read runs. The read belongs to the load of its generation: a newer load or
   * leaving the task drops it with everything it holds.
   */
  let activityReread: { held: ActivityEntry[]; again: boolean } | null = null;

  onMount(async () => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      viewMediaQuery = window.matchMedia('(max-width: 767px)');
      viewMediaQuery.addEventListener('change', onViewMediaChange);
    }
    processView = initialFlowView(viewMediaQuery?.matches === true);
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      // The runtime stream's events that change a plan's process (`EventName`).
      // A decision of this plan opening, changing or leaving re-reads the head's link. A decision
      // that opens for this plan is read even before the process reports the wait; one that leaves
      // matters while the plan waits or while its own decision stands beside it.
      if (isPlanDecisionEvent(event)) {
        const { scope } = (data ?? {}) as { scope?: { kind?: string; id?: string | null } };
        const namesThisPlan = scope?.kind === 'plan' && scope.id === planId;
        if (namesThisPlan || waiting || openDecision !== null) {
          void loadOpenDecision();
        }
      }
      // The process carries the marks of the plan's project and epic, which the trail draws.
      if (refreshesPlanProcess(event) || changesIdentityMark(event)) {
        void loadPlanProcess(false);
        // A read that failed is retried by the next process refresh, so a transient failure never
        // leaves a waiting plan without its link.
        if (decisionReadFailed && waiting) {
          void loadOpenDecision();
        }
      }
      if (refreshesEpicView(event)) {
        epicListRefresh += 1;
      }
      if (event === PLAN_EVENTS.REVISION_QUEUED) {
        applyQueuedRevision(data);
      }
      if (event === PLAN_EVENTS.CHANGE_CAPTURED) {
        applyCapturedChange(data);
      }
      if (refreshesIntentView(event, data, planId) && activeTab === 'intent') {
        void loadIntent(true);
      }
    });
    clockTimer = setInterval(() => {
      clock = Date.now();
    }, 30_000);

    await loadPlanProcess(true);
  });

  onDestroy(() => {
    viewMediaQuery?.removeEventListener('change', onViewMediaChange);
    viewMediaQuery = null;
    // A read still in flight must not open a subscription for a view that is gone, nor leave a
    // page the person went to since: the generation makes its answer stale, so it neither
    // writes, navigates nor subscribes.
    processLoadGeneration += 1;
    // An act that ends later asks for the plan once more: that read is not begun at all.
    destroyed = true;
    activityLoadGeneration += 1;
    activityReread = null;
    runtimeStore.update((s) => ({ ...s, currentProcessTree: null }));
    if (clockTimer !== null) {
      clearInterval(clockTimer);
      clockTimer = null;
    }
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
    if (unsubscribeActivity) {
      unsubscribeActivity();
      unsubscribeActivity = null;
    }
  });

  /**
   * The id of the plan whose process the view has accepted and shows.
   *
   * The effect below depends on this id, never on the `plan` object: a refresh reassigns that object
   * on every read, and an effect keyed on it would close and reopen the task's stream each time
   * (`plan-view-interaction.adoc#addresses`).
   */
  const shownPlanId = $derived(plan?.plan_id ?? null);

  $effect(() => {
    // The task's own level holds the live stream: leaving it ends the read and closes its
    // subscription, so a hidden stream never keeps appending to a column nobody sees
    // (`plan-view-interaction.adoc#addresses`). The stream waits for the read of *its* plan to be
    // accepted: a failed read shows its error and no column, and the retry starts the feed, while a
    // switch to another plan closes the old stream at once instead of opening one for a process the
    // view does not show.
    const loadedPlanId = shownPlanId;
    if (taskLevelTaskId && planId && loadedPlanId === planId) {
      // A failed read is retried once the plan's next read is accepted; a refresh alone leaves the
      // stream alone (`plan-view-interaction.adoc#addresses`).
      void activityRetryToken;
      void loadTaskActivity(planId, taskLevelTaskId);
    } else {
      activityLoadGeneration += 1;
      activityReread = null;
      activityReadFailed = false;
      taskActivity = null;
      if (unsubscribeActivity) {
        unsubscribeActivity();
        unsubscribeActivity = null;
      }
    }
  });

  $effect(() => {
    // The task's level names no node, and the part the plan remembered belongs to the plan, not to
    // the task: opening the task drops it, so the return picks the part the process is at then
    // (`plan-view-interaction.adoc#defaults`).
    if (taskLevelTaskId !== null) {
      fallbackNodeId = null;
      return;
    }
    if (plan !== null && selectedNodeId === null) {
      fallbackNodeId = defaultNodeSelection(plan.nodes);
    }
  });

  /** The plan the open waits belong to, the node they belong to (`time.now.node_id`), and the waits themselves. */
  let planWaitsPlanId = $state<string | null>(null);
  let planWaitsNodeId = $state<string | null>(null);
  let planWaits = $state<OpenWait[]>([]);
  /** The instant the plan's wait figures are of (`time.as_of`). */
  let planTimeAsOf = $state<string | null>(null);
  /** The browser's clock when that `time.as_of` arrived, so an open wait keeps advancing. */
  let planTimeAsOfReceivedAt = $state<number | null>(null);
  const planTimeAsOfLive = $derived.by(() => {
    if (!planTimeAsOf) return null;
    const base = Date.parse(planTimeAsOf);
    if (Number.isNaN(base) || planTimeAsOfReceivedAt === null) return planTimeAsOf;
    return new Date(base + Math.max(0, clock - planTimeAsOfReceivedAt)).toISOString();
  });
  let processLoadGeneration = 0;
  /** Whether the view is gone: nothing is read for it then, so no late answer leaves a page. */
  let destroyed = false;
  /**
   * Whether the plan's first accepted read is still to come.
   *
   * A process event can start a read while the initial one is in flight, and the newer read wins:
   * the initial answer is discarded. The first read that is accepted then owes what the initial one
   * carried — the expansion and the node the address names — so the address still takes effect.
   */
  let initialReadPending = true;
  async function loadPlanProcess(initial = false) {
    if (!planId || destroyed) return;
    const currentId = planId;
    const gen = ++processLoadGeneration;
    // A revision event that arrives while this read is in flight is newer than its answer.
    const queuedEventsAtStart = queuedRevisionEvent;
    if (initial) {
      isLoading = true;
      // Every initial read owes the expansion and the addressed node, including the read of
      // another plan the view opens in place: a superseding read must still honour it.
      initialReadPending = true;
    }
    errorCode = null;
    try {
      // The plan resource carries the open waits (`time.now.waits[]`); it is read beside the
      // process and never holds the process back. A runtime that serves none leaves the narrative
      // without a wait section.
      const waitsRead = apiClient.getPlanResource(currentId).catch(() => null);
      const res = await apiClient.getPlanProcess(currentId);
      if (gen !== processLoadGeneration) return;
      void waitsRead.then((resource) => {
        if (gen !== processLoadGeneration || destroyed) return;
        planWaitsPlanId = currentId;
        planWaitsNodeId = resource?.time?.now?.node_id ?? null;
        planWaits = resource?.time?.now?.waits ?? [];
        const asOf = resource?.time?.as_of ?? null;
        // An unchanged instant is the same figures: keep the origin so open waits do not rewind.
        if (asOf !== planTimeAsOf || planTimeAsOfReceivedAt === null) {
          planTimeAsOfReceivedAt = asOf ? Date.now() : null;
        }
        planTimeAsOf = asOf;
      });
      const first = initialReadPending;
      initialReadPending = false;
      const previousPlanId = plan?.plan_id ?? null;
      const previousSelectedId = selectedNodeId;
      const previousSelectedState =
        previousSelectedId === null
          ? null
          : (findNode(plan?.nodes ?? [], previousSelectedId)?.state ?? null);
      plan = res;
      const refreshedSelected = findNode(res.nodes ?? [], previousSelectedId);
      const becameOmitted =
        refreshedSelected?.state === 'not_in_plan' && previousSelectedState !== 'not_in_plan';
      // The work list column follows the project of the plan it loaded; holding it here is what keeps
      // the column mounted while a switch inside the project loads.
      if (res.project?.project_id) {
        listProjectId = res.project.project_id;
        listEpicId = res.epic?.epic_id ?? null;
        listProjectFor = res.plan_id;
      } else if (listProjectFor !== res.plan_id) {
        // The read established no project for this plan: the retained column belongs to the plan left
        // behind, so it goes rather than showing that project's rows under this one.
        listProjectId = '';
        listEpicId = null;
        listProjectFor = '';
      }
      // The resource carries the queued revision too, so a reload while one waits shows its line.
      if (queuedRevisionEvent === queuedEventsAtStart) {
        queuedRevision = queuedRevisionOf(res.queued_revision);
      }
      runtimeStore.update((s) => ({ ...s, currentProcessTree: res }));
      // An activity read that failed is tried again once this read is accepted: the effect below
      // depends on the token, so only a failure (never a plain refresh) reopens the stream.
      if (activityReadFailed && taskLevelTaskId !== null && res.plan_id === currentId) {
        activityReadFailed = false;
        if (taskActivity === null) {
          activityRetryToken += 1;
        } else if (unsubscribeActivity !== null) {
          // The read that failed was one beside the open stream: its rows are on screen and its
          // stream is open, so the retry is that read again and no new load.
          requestActivityReread(currentId, taskLevelTaskId, activityLoadGeneration);
        }
      }
      if (previousPlanId !== null && previousPlanId !== res.plan_id) {
        // Another plan is open: the size the last capture announced belonged to the old one, and
        // the part the view had chosen is no part of this plan.
        changeFromEvent = null;
        changesReloadToken += 1;
        fallbackNodeId = null;
        drillIds = [];
        drillOpenerId = null;
      }

      // A load whose address names a node the tree shows opens on that node, ahead of the default
      // order (`plan-view-interaction.adoc#addresses`).
      const addressed = first && res.nodes ? namedNodeIn(res.nodes) : null;
      if (addressed !== null) {
        fallbackNodeId = null;
        // The Flow rail shows one level: the addressed nested node opens its ancestors' path, so
        // its row exists with the current marker (`plan-view-interaction.adoc#addresses`).
        drillIds = ancestorIdsOf(res.nodes ?? [], addressed) ?? [];
        drillOpenerId = null;
        // An address that names another tab keeps it; the node waits for the return to Process.
        selectPlanNode(addressed, { keepTab: activeTab !== 'process' });
      } else if (
        taskLevelTaskId === null &&
        res.nodes &&
        (becameOmitted || !isNodeShown(res.nodes, namedNodeIn(res.nodes)))
      ) {
        // Keep the inspected part while it still exists; otherwise fall back deliberately, so a
        // refresh never leaves the narrative on an item the tree no longer shows. At the task level
        // nothing falls back: the return to the plan picks the part the process is at then, never a
        // part this refresh held only in the view (`plan-view-interaction.adoc#defaults`).
        const next = defaultNodeSelection(res.nodes);
        fallbackNodeId = next;
        syncStaleNode(res.nodes, next, becameOmitted);
      }
    } catch (err: unknown) {
      if (gen !== processLoadGeneration) return;
      const code = missingObjectCodeOf(err, 'plan');
      // A plan that is gone while its page shows it leaves the page to its project.
      if (code === 'plan_not_found' && shownPlan) {
        leaveGoneObject(
          { kind: 'plan', id: shownPlan.plan_id, name: stripControlSequences(shownPlan.title) },
          shownPlan.project.project_id,
        );
        return;
      }
      errorCode = code;
      // A failed read leaves no project of its own: the column of the plan left behind must not
      // stand under this one, whose project nobody established.
      if (listProjectFor !== currentId) {
        listProjectId = '';
        listEpicId = null;
        listProjectFor = '';
      }
    } finally {
      if (gen === processLoadGeneration) {
        isLoading = false;
      }
    }
  }

  /**
   * Applies a `plan.change_captured` of this plan: the size line moves to the announced figures and
   * the tab reads its list again.
   *
   * The payload names the figures, so the line needs no read and the view sums nothing up. A
   * payload without them still raises the token: the list is the answer that matters.
   *
   * @param data the event's payload
   */
  function applyCapturedChange(data: unknown): void {
    if (!data || typeof data !== 'object') {
      return;
    }
    const payload = data as Record<string, unknown>;
    if (payload.plan_id !== planId) {
      return;
    }
    const figure = (value: unknown): number | null =>
      typeof value === 'number' && Number.isInteger(value) && value >= 0 ? value : null;
    const files = figure(payload.files_total);
    const insertions = figure(payload.insertions_total);
    const deletions = figure(payload.deletions_total);
    const unplanned = figure(payload.unplanned_total);
    if (files !== null && insertions !== null && deletions !== null && unplanned !== null) {
      changeFromEvent = { files, insertions, deletions, unplanned };
    }
    changesReloadToken += 1;
  }

  // The address may name a tab this view does not draw — Changes before the plan's first capture,
  // or a tab of another object. The view then opens Process and replaces the address, so the
  // address never names a panel that is not there (`plan-view-interaction.adoc#changes`).
  $effect(() => {
    if (plan === null) {
      return;
    }
    if (activeTab === 'changes' && changeSize === null) {
      selectObjectTab('process');
      return;
    }
    const named = $runtimeStore.objectTab;
    // The plan tabs are the router's own set, so a tab added there is never rewritten here.
    if (typeof named === 'string' && !(PLAN_TABS as ReadonlyArray<string>).includes(named)) {
      selectObjectTab('process');
    }
  });

  function findRunningTask(nodes: ProcessNode[]): LeafTask | null {
    for (const node of nodes) {
      if (node.state === 'not_in_plan') continue;
      if (node.leaf_tasks && node.leaf_tasks.length > 0) {
        const running = node.leaf_tasks.find((t) => t.status === 'running');
        if (running) return running;
      }
      if (node.sub_nodes && node.sub_nodes.length > 0) {
        const found = findRunningTask(node.sub_nodes);
        if (found) return found;
      }
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @returns the visible node that holds the first running task, or `null`
   */
  function findRunningTaskNode(nodes: ProcessNode[]): ProcessNode | null {
    for (const node of nodes) {
      if (node.state === 'not_in_plan') continue;
      if (node.leaf_tasks?.some((task) => task.status === 'running')) {
        return node;
      }
      const found = findRunningTaskNode(node.sub_nodes ?? []);
      if (found) return found;
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @param nodeId the node to find, or `null`
   * @returns the node, or `null` when the tree does not carry it
   */
  function findNode(nodes: ProcessNode[], nodeId: string | null): ProcessNode | null {
    if (!nodeId) return null;
    for (const node of nodes) {
      if (node.node_id === nodeId) return node;
      const found = findNode(node.sub_nodes ?? [], nodeId);
      if (found) return found;
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @param taskId the leaf task to find
   * @returns the task, or `null` when no visible node carries it
   */
  function findTask(nodes: ProcessNode[], taskId: string): LeafTask | null {
    for (const node of nodes) {
      if (node.state === 'not_in_plan') continue;
      const task = node.leaf_tasks?.find((candidate) => candidate.task_id === taskId);
      if (task) return task;
      const found = findTask(node.sub_nodes ?? [], taskId);
      if (found) return found;
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @param taskId the leaf task to locate
   * @returns the id of the node that holds the task, or `null` when no visible node carries it
   */
  function findTaskNodeId(nodes: ProcessNode[], taskId: string): string | null {
    for (const node of nodes) {
      if (node.state === 'not_in_plan') continue;
      if (node.leaf_tasks?.some((task) => task.task_id === taskId)) return node.node_id;
      const found = findTaskNodeId(node.sub_nodes ?? [], taskId);
      if (found !== null) return found;
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @returns the first running node the tree shows, or `null`
   */
  function findRunningNode(nodes: ProcessNode[]): ProcessNode | null {
    for (const node of nodes) {
      if (node.state === 'not_in_plan') continue;
      if (node.state === 'running') return node;
      const found = findRunningNode(node.sub_nodes ?? []);
      if (found) return found;
    }
    return null;
  }

  /** The states a node waits for the operator in, under every name the runtime sends them. */
  const WAITING_NODE_STATES: readonly string[] = [
    'waiting',
    'waiting_for_you',
    'waiting_for_operator',
  ];

  /**
   * The node the process is at, read from the position's path: the deepest node of the path the
   * tree shows, when it runs or waits for the operator.
   *
   * @param current the process tree
   * @returns that node, or `null` when the path names no such node
   */
  function findCurrentPositionNode(current: ProcessTree): ProcessNode | null {
    const path = current.current_position_path ?? [];
    for (let index = path.length - 1; index >= 0; index -= 1) {
      const node = findNode(current.nodes, path[index]);
      if (node !== null) {
        return node.state === 'running' || WAITING_NODE_STATES.includes(node.state) ? node : null;
      }
    }
    return null;
  }

  /**
   * @param nodes the process tree
   * @returns the first node the tree shows, or `null`
   */
  function findFirstVisibleNode(nodes: ProcessNode[]): ProcessNode | null {
    return nodes.find((node) => node.state !== 'not_in_plan') ?? null;
  }

  /**
   * The deliberate fallback order of a load without a node: the node that holds the running task,
   * else a running node, else the first visible node. The narrative therefore always names
   * something the tree shows (`plan-view-interaction.adoc#defaults`).
   *
   * @param nodes the process tree
   * @returns the node to inspect, or `null` when the tree shows none
   */
  function defaultNodeSelection(nodes: ProcessNode[]): string | null {
    const runningTaskNode = findRunningTaskNode(nodes);
    if (runningTaskNode) {
      return runningTaskNode.node_id;
    }
    const runningNode = findRunningNode(nodes);
    if (runningNode) {
      return runningNode.node_id;
    }
    return findFirstVisibleNode(nodes)?.node_id ?? null;
  }

  /**
   * @param nodes the process tree
   * @param path the address's `node=`, the ids from the plan down joined by `/`
   * @returns the id of the node the path names when the tree shows it, or `null`
   */
  function nodeIdOfPath(nodes: ProcessNode[], path: string | null): string | null {
    if (!path) return null;
    // An engine's ids carry slashes of their own (`phases.execute/execute.envelope-ready`), so a
    // path is also a node id as it stands; only a path of flat ids (`execute/land`) needs walking.
    const direct = findNode(nodes, path);
    if (direct !== null) return direct.node_id;
    let segments = path.split('/').filter((segment) => segment.length > 0);
    if (segments.length === 0) return null;
    let level = nodes;
    let node: ProcessNode | null = null;
    while (segments.length > 0) {
      let next: ProcessNode | null = null;
      let consumed = 0;
      for (const candidate of level) {
        const idSegments = candidate.node_id.split('/').filter((segment) => segment.length > 0);
        if (idSegments.length === 0 || idSegments.length > segments.length) continue;
        if (idSegments.every((segment, index) => segment === segments[index])) {
          next = candidate;
          consumed = idSegments.length;
          break;
        }
      }
      if (next === null) return null;
      node = next;
      segments = segments.slice(consumed);
      level = node.sub_nodes ?? [];
    }
    return node?.node_id ?? null;
  }

  /**
   * @param nodes the process tree
   * @param nodeId the node to look for, or `null`
   * @returns whether the tree shows that node
   */
  function isNodeShown(nodes: ProcessNode[], nodeId: string | null): boolean {
    if (!nodeId) return false;
    // A part left out of the plan can be selected and shows its reason (`plan-view-interaction.adoc`).
    return findNode(nodes, nodeId) !== null;
  }

  /**
   * @param nodes the process tree the read just delivered
   * @returns the node the address names, resolved against that tree, or `null`
   */
  function namedNodeIn(nodes: ProcessNode[]): string | null {
    return nodeIdOfPath(nodes, $runtimeStore.phaseNode ?? null);
  }

  /**
   * Brings the node the store and the address name in line with the part a fallback chose.
   *
   * A node that disappeared, became `not_in_plan` or never was shown (an initial `node=`) would
   * otherwise stay in the address, and the return to Process would write it again. Nothing changes
   * while the store names no stale node, so a plain default selection writes no `node=`. The active
   * tab is kept: a tab other than Process records the node in the store without leaving the tab.
   *
   * @param nodes the process tree
   * @param nextNodeId the node the fallback chose, or `null`
   * @param force whether the selected node became omitted though its path still resolves
   */
  function syncStaleNode(nodes: ProcessNode[], nextNodeId: string | null, force = false): void {
    const named = [$runtimeStore.phaseNode ?? null, $runtimeStore.rememberedNode?.nodeId ?? null];
    const hasNamed = named.some((nodePath) => nodePath !== null);
    const stale =
      (force && hasNamed) ||
      named.some((nodePath) => nodePath !== null && nodeIdOfPath(nodes, nodePath) === null);
    if (!stale) return;
    selectPlanNode(nextNodeId, { keepTab: activeTab !== 'process' });
  }

  /** A field that is a string, or `null`; JSON says nothing about the type it carries. */
  function textOf(value: unknown): string | null {
    return typeof value === 'string' ? value : null;
  }

  /**
   * Takes one event of the task's activity stream.
   *
   * The stream can lose entries: it says so with `reset`, on which a client reads the scope's
   * resources again (the event catalogue), and an entry whose position lies more than one above
   * the highest one held shows it too. Either way the list is read again over the open stream. A
   * list that holds no position yet has nothing to measure a jump against. Whether the server
   * replays from a position is not the client's to assume, so it asks for none of its own.
   *
   * @param pId the plan the task belongs to
   * @param tId the task's id
   * @param generation the load the stream belongs to
   * @param event the name of the event
   * @param data its payload
   */
  function onActivityEvent(
    pId: string,
    tId: string,
    generation: number,
    event: string,
    data: unknown,
  ): void {
    if (generation !== activityLoadGeneration || !taskActivity) return;
    if (event === ACTIVITY_RESET_EVENT) {
      requestActivityReread(pId, tId, generation);
      return;
    }
    const entry = event === ACTIVITY_EVENT ? readActivityEntry(data) : null;
    if (!entry) return;
    if (activityReread) {
      // The answer of the running read decides what is new: the entry waits for it.
      activityReread.held.push(entry);
      return;
    }
    const highest = highestSeq(taskActivity.entries);
    if (highest > 0 && entry.seq > highest + 1) {
      requestActivityReread(pId, tId, generation, entry);
      return;
    }
    appendActivityEntries([entry]);
  }

  /**
   * Starts the read that replaces the list, or notes for the running one that it is to run again.
   *
   * @param pId the plan the task belongs to
   * @param tId the task's id
   * @param generation the load the read belongs to
   * @param entry the entry whose position showed the loss, kept for after the read
   */
  function requestActivityReread(
    pId: string,
    tId: string,
    generation: number,
    entry?: ActivityEntry,
  ): void {
    if (activityReread) {
      activityReread.again = true;
      return;
    }
    void rereadTaskActivity(pId, tId, generation, entry ? [entry] : []);
  }

  /**
   * Reads the task's activity again and replaces the list, beside the open stream.
   *
   * The rows stay on screen until the answer is there, and a failed read keeps them; it is tried
   * again on the next accepted read of the plan, as a failed first read is. An entry the stream
   * delivers meanwhile is added once after the answer, in the order of the journal. Where those
   * entries show a jump beyond the answer, the answer was older than the loss and one more read
   * follows. The read opens no stream.
   *
   * @param pId the plan the task belongs to
   * @param tId the task's id
   * @param generation the load the read belongs to
   * @param held the entries that already wait for the answer
   */
  async function rereadTaskActivity(
    pId: string,
    tId: string,
    generation: number,
    held: ActivityEntry[] = [],
  ): Promise<void> {
    const reread = { held, again: false };
    activityReread = reread;
    try {
      const first = await apiClient.getTaskActivity(pId, tId);
      const loaded = hasFurtherPage(first)
        ? await readActivityPages(pId, tId, first)
        : { ...first, entries: readActivityEntries(first.entries) };
      if (generation !== activityLoadGeneration) return;
      activityReread = null;
      const answered = loaded.entries;
      taskActivity = { ...loaded, entries: mergeHeldEntries(answered, reread.held) };
      activityReadFailed = false;
      if (reread.again || jumpsBeyond(answered, reread.held)) {
        void rereadTaskActivity(pId, tId, generation);
      }
    } catch {
      if (generation !== activityLoadGeneration) return;
      activityReread = null;
      appendActivityEntries(reread.held);
      activityReadFailed = true;
    }
  }

  /**
   * @param answered the entries a read answered
   * @param held the entries the stream delivered while the read ran
   * @returns the answer with the held entries it does not hold. Where every entry has a position
   *   the list stands in the order of the journal, also when the journal dropped its oldest entries
   *   between the stream's entry and the answer; an entry without a position stays where it came.
   */
  function mergeHeldEntries(answered: ActivityEntry[], held: ActivityEntry[]): ActivityEntry[] {
    const merged = [...answered];
    for (const entry of held) {
      if (!isKnownEntry(merged, entry.seq)) {
        merged.push(entry);
      }
    }
    if (merged.length > answered.length && merged.every((entry) => entry.seq > 0)) {
      merged.sort((a, b) => a.seq - b.seq);
    }
    return merged;
  }

  /**
   * @param answered the entries a read answered
   * @param held the entries the stream delivered while the read ran
   * @returns whether a held entry lies more than one above the position before it, counted from the
   *   highest position of the answer: entries were lost that the answer does not hold either
   */
  function jumpsBeyond(answered: ActivityEntry[], held: ActivityEntry[]): boolean {
    let highest = highestSeq(answered);
    if (highest === 0) return false;
    const above = held
      .map((entry) => entry.seq)
      .filter((seq) => seq > highest)
      .sort((a, b) => a - b);
    for (const seq of above) {
      if (seq > highest + 1) return true;
      highest = seq;
    }
    return false;
  }

  /**
   * Adds the entries the list does not hold yet, in the order they came.
   *
   * @param entries entries of the stream
   */
  function appendActivityEntries(entries: ActivityEntry[]): void {
    if (!taskActivity) return;
    const next = [...taskActivity.entries];
    for (const entry of entries) {
      if (!isKnownEntry(next, entry.seq)) {
        next.push(entry);
      }
    }
    if (next.length === taskActivity.entries.length) return;
    // The clock the day headers are measured at moves with the arrival: an entry recorded just
    // after midnight opens the new day as "today".
    clock = Date.now();
    taskActivity = { ...taskActivity, entries: next };
  }

  /**
   * @param page a page of a task's activity
   * @returns the position the page ended on, or `null` where the runtime names none
   */
  function cursorOf(page: TaskActivity): number | null {
    const cursor: unknown = page.next_cursor;
    return typeof cursor === 'number' && Number.isFinite(cursor) ? cursor : null;
  }

  /**
   * @param page a page of a task's activity
   * @returns whether the runtime says entries follow it and names the position to ask them at
   */
  function hasFurtherPage(page: TaskActivity): boolean {
    return page.has_more === true && cursorOf(page) !== null;
  }

  /**
   * Reads the further pages of a task's activity, until the runtime says that nothing follows.
   *
   * The first page was asked without a position; each further one is asked at the position the
   * page before ended on. A page that does not move that position on ends the reading, so a runtime
   * that keeps answering "more" cannot hold the view in a loop. The first read and the stream go
   * through the one reader of an entry: every member of an entry is untrusted, whichever way it
   * came.
   *
   * @param pId the plan the task belongs to
   * @param tId the task's id
   * @param first the first page, as the runtime answered it
   * @returns the activity with the entries of all its pages, in the order served, and the
   *   position and the word about more of its last page
   */
  async function readActivityPages(pId: string, tId: string, first: TaskActivity): Promise<TaskActivity> {
    let page = first;
    const entries = readActivityEntries(page.entries);
    const held = new Set(entries.map((entry) => entry.seq).filter((seq) => seq > 0));
    let cursor = cursorOf(page);
    while (page.has_more === true && cursor !== null) {
      const next = await apiClient.getTaskActivity(pId, tId, cursor);
      const moved = cursorOf(next);
      if (moved === null || moved <= cursor) break;
      for (const entry of readActivityEntries(next.entries)) {
        if (held.has(entry.seq)) continue;
        if (entry.seq > 0) held.add(entry.seq);
        entries.push(entry);
      }
      page = next;
      cursor = moved;
    }
    return { ...page, entries };
  }

  async function loadTaskActivity(pId: string, tId: string) {
    const generation = ++activityLoadGeneration;
    activityReread = null;
    // A failure belongs to the task it was read for: another task's load starts without it.
    activityReadFailed = false;
    if (unsubscribeActivity) {
      unsubscribeActivity();
      unsubscribeActivity = null;
    }

    isLoadingActivity = true;
    try {
      const first = await apiClient.getTaskActivity(pId, tId);
      // A journal of one page is drawn in the turn its answer arrives; only further pages wait.
      const loaded = hasFurtherPage(first)
        ? await readActivityPages(pId, tId, first)
        : { ...first, entries: readActivityEntries(first.entries) };
      if (generation !== activityLoadGeneration) return;
      taskActivity = loaded;
      // An entry the journal took between this read and the stream's first event shows as a jump
      // of the position, which reads the list again. The stream opens at the position the last
      // page ended on, so it brings what follows that page and nothing the pages already hold.
      const onEvent = (event: string, data: unknown) => onActivityEvent(pId, tId, generation, event, data);
      const cursor = cursorOf(loaded);
      unsubscribeActivity =
        cursor === null
          ? apiClient.subscribeTaskActivity(pId, tId, onEvent)
          : apiClient.subscribeTaskActivity(pId, tId, onEvent, undefined, cursor);
      activityReadFailed = false;
    } catch {
      if (generation === activityLoadGeneration) {
        taskActivity = null;
        // A failed read is retried on the next accepted read of the plan, so a transient failure
        // never leaves the column empty until the operator navigates away and back.
        activityReadFailed = true;
      }
    } finally {
      if (generation === activityLoadGeneration) {
        isLoadingActivity = false;
      }
    }
  }

  /**
   * Switches the Process tab's view and remembers the choice in this browser.
   *
   * @param view the chosen view
   */
  function setProcessView(view: FlowView): void {
    viewChosen = true;
    processView = view;
    writeFlowView(view);
  }

  let processPanel: HTMLElement | null = null;

  /**
   * Registers the Flow / Outline switch (`Alt+O`) through the shared shortcut registry.
   */
  onMount(() =>
    registerShortcut({
      id: 'plan.toggle_flow_outline',
      scope: 'lens',
      keys: 'Alt+O',
      labelKey: 'shortcuts.action.toggle_flow_outline',
      when: () => plan !== null && activeTab === 'process',
      handler: () => {
        setProcessView(processView === 'flow' ? 'outline' : 'flow');
        const panel = processPanel;
        // The switch replaces the focused rail or outline: when focus fell out of the panel,
        // move it onto the active switch radio so repeated Alt+O presses stay inside the panel.
        void tick().then(() => {
          if (panel && !panel.contains(document.activeElement)) {
            panel.querySelector<HTMLElement>('[role="radio"][aria-checked="true"]')?.focus();
          }
        });
      },
    }),
  );

  /**
   * Captures the process panel element for focus restoration after `Alt+O`.
   *
   * @param node the process panel's element
   * @returns the cleanup
   */
  function attachProcessKeydown(node: HTMLElement): () => void {
    processPanel = node;
    return () => {
      if (processPanel === node) {
        processPanel = null;
      }
    };
  }

  /** The nodes opened one step down, outermost first, read from the current tree. */
  const drillNodes = $derived.by<ProcessNode[]>(() => {
    if (!plan) return [];
    const found: ProcessNode[] = [];
    let level = plan.nodes;
    for (const id of drillIds) {
      const node = level.find((entry) => entry.node_id === id);
      if (!node) break;
      // A step opens a level: a node whose current children are all gone no longer holds a step.
      const children = visibleSubNodes(node);
      if (children.length === 0) break;
      found.push(node);
      level = children;
    }
    return found;
  });

  /** The nodes of the rail's current level. */
  const railLevelNodes = $derived.by<ProcessNode[]>(() => {
    if (!plan) return [];
    const opened = drillNodes.at(-1);
    const list = opened ? (opened.sub_nodes ?? []) : plan.nodes;
    return list.filter((node) => node.state !== 'not_in_plan');
  });

  /**
   * The node of the rail's drawn level that carries the selection: the node itself when this level
   * draws it, otherwise the closest ancestor that leads to it, so a nested default selection is
   * never unmarked.
   */
  const railSelectedId = $derived.by<string | null>(() => {
    // At the task level the part the open task belongs to is the selection of the plan's column.
    const target = taskLevelTaskId !== null ? (taskPartNodeId ?? selectedNodeId) : selectedNodeId;
    if (!target) return null;
    if (railLevelNodes.some((node) => node.node_id === target)) return target;
    const ancestors = plan ? (ancestorIdsOf(plan.nodes, target) ?? []) : [];
    for (const id of [...ancestors].reverse()) {
      if (railLevelNodes.some((node) => node.node_id === id)) return id;
    }
    return null;
  });

  // A refresh can drop an intermediate drilled node: the path stops at the last node still in the
  // tree, and the stored path follows it, so Back removes the last visible step and its opener is
  // always a node of the level it returns to.
  $effect(() => {
    if (!plan) return;
    const resolved = drillNodes.map((entry) => entry.node_id);
    if (
      resolved.length !== drillIds.length ||
      resolved.some((id, index) => drillIds[index] !== id)
    ) {
      drillIds = resolved;
      drillOpenerId = resolved.length > 0 ? resolved[resolved.length - 1] : null;
    }
  });

  /** The path of the opened level: the plan and the nodes opened one step down. */
  const railPath = $derived.by<string[]>(() => {
    if (drillNodes.length === 0 || !plan) return [];
    return [plan.title, ...drillNodes.map((node) => getNodeDisplayName(node, $t))];
  });

  /** The way back one step, named for the level it returns to. */
  const railBack = $derived.by<{ label: string; onclick: () => void } | undefined>(() => {
    if (drillNodes.length === 0 || !plan) return undefined;
    const parent =
      drillNodes.length >= 2
        ? getNodeDisplayName(drillNodes[drillNodes.length - 2], $t)
        : plan.title;
    return { label: $t('designer.path.back', { unit: parent }), onclick: goBackOneStep };
  });

  /**
   * @param state the node's state
   * @returns the bar the rail draws at the node's inline start
   */
  function nodeBar(
    state: string,
  ): 'success' | 'running' | 'danger' | 'attention' | 'neutral' | 'not_taken' {
    const lower = state?.toLowerCase() ?? '';
    if (lower === 'done') return 'success';
    if (lower === 'running') return 'running';
    if (lower === 'failed') return 'danger';
    if (lower === 'waiting' || lower === 'waiting_for_you' || lower === 'waiting_for_operator') {
      return 'attention';
    }
    if (lower === 'not_taken') return 'not_taken';
    return 'neutral';
  }

  /** The rail's nodes of the current level: one node per phase or sub-workflow. */
  const railNodes = $derived.by<FlowRailNode[]>(() =>
    railLevelNodes.map((node) => ({
      id: node.node_id,
      label: getNodeDisplayName(node, $t),
      iconId: getNodeKindIcon(node),
      iconLabel: displayState('node_kind', node.kind, $t),
      status: {
        glyph: getNodeStateIcon(node.state),
        tone: stateTone(node.state),
        label: getNodeStateText(node, $t),
        bar: nodeBar(node.state),
      },
      duration:
        node.duration_seconds > 0
          ? formatDuration(node.duration_seconds * 1000, $currentLocale)
          : undefined,
      tasks: node.leaf_tasks?.length ?? 0,
      opens: visibleSubNodes(node).length > 0,
      testid: `node-${node.node_id}`,
      selectTestid: `select-node-${node.node_id}`,
    })),
  );

  /**
   * Opens a node one step down: the rail then shows the node's sub-workflows.
   *
   * @param nodeId the node whose Open was activated
   */
  function openNodeOneStepDown(nodeId: string): void {
    const node = findNode(plan?.nodes ?? [], nodeId);
    if (!node || visibleSubNodes(node).length === 0) return;
    drillOpenerId = nodeId;
    drillIds = [...drillNodes.map((entry) => entry.node_id), nodeId];
    const first = visibleSubNodes(node)[0];
    void tick().then(() => {
      if (first) railComponent?.focusNode(first.node_id);
    });
  }

  /** Goes back one step out of an opened sub-workflow and returns the focus to its opener. */
  function goBackOneStep(): void {
    const resolved = drillNodes.map((entry) => entry.node_id);
    if (resolved.length === 0) {
      if (drillIds.length === 0) return;
      drillIds = [];
      drillOpenerId = null;
      return;
    }
    const opener = resolved[resolved.length - 1];
    drillIds = resolved.slice(0, -1);
    drillOpenerId = null;
    void tick().then(() => railComponent?.focusNode(opener));
  }

  /** The two views of the Process tab, as the Flow / Outline switch offers them. */
  const processViewOptions = $derived<SegmentedControlOption[]>([
    { id: 'flow', label: $t('plan.process.view.flow') },
    { id: 'outline', label: $t('plan.process.view.outline') },
  ]);

  /**
   * @param task a leaf task of a node
   * @returns the outline row of the task, with the app's StatusLabel
   */
  function taskOutlineRow(task: LeafTask): OutlineTreeRow {
    return {
      id: `task:${task.task_id}`,
      label: task.task_id,
      testid: `task-${task.task_id}`,
      status: { tone: stateTone(task.status), label: displayState('task', task.status, $t) },
      secondary: $t('plan.leaf.task', {
        role: task.role,
        harness: task.harness,
        model: task.model,
        attempt: task.attempt,
      }),
      note: task.off_track
        ? $t('plan.view.off_track', {
            signal: displayState('signal', task.off_track.signal, $t),
          })
        : undefined,
    };
  }

  /**
   * @param node a node of the process tree
   * @returns the outline row of the node, its sub-nodes and its leaf tasks under it
   */
  function nodeOutlineRow(node: ProcessNode): OutlineTreeRow {
    const children: OutlineTreeRow[] = [
      ...visibleSubNodes(node).map(nodeOutlineRow),
      ...(node.leaf_tasks ?? []).map(taskOutlineRow),
    ];
    return {
      id: `node:${node.node_id}`,
      label: getNodeDisplayName(node, $t),
      iconId: getNodeKindIcon(node),
      glyph: getNodeStateIcon(node.state),
      glyphTestid: `node-state-icon-${node.node_id}`,
      secondary: getNodeStateText(node, $t),
      notTaken: node.state === 'not_taken',
      duration:
        node.duration_seconds > 0
          ? formatDuration(node.duration_seconds * 1000, $currentLocale)
          : undefined,
      testid: `select-node-${node.node_id}`,
      children,
    };
  }

  /** The outline's rows: the whole process tree, the omitted nodes left to their group. */
  const processOutlineRows = $derived.by<OutlineTreeRow[]>(() => {
    if (!plan) return [];
    return plan.nodes.filter((node) => node.state !== 'not_in_plan').map(nodeOutlineRow);
  });

  /** The row the outline marks as current: the open task, else the selected node. */
  const outlineSelectedId = $derived(
    taskLevelTaskId !== null
      ? `task:${taskLevelTaskId}`
      : selectedNodeId !== null
        ? `node:${selectedNodeId}`
        : null,
  );

  /**
   * Chooses a row of the outline: a task opens the task's level, a node selects the node.
   *
   * @param row the row chosen
   */
  function selectOutlineNode(row: OutlineTreeRow): void {
    if (row.id.startsWith('task:')) {
      selectTask(row.id.slice('task:'.length));
      return;
    }
    if (row.id.startsWith('node:')) {
      selectNode(row.id.slice('node:'.length));
    }
  }

  /**
   * @param nodes the process tree
   * @param nodeId the node to locate
   * @returns the ids of the nodes that enclose the node, outermost first, or `null` when the tree
   *   does not carry it
   */
  function ancestorIdsOf(nodes: ProcessNode[], nodeId: string): string[] | null {
    for (const node of nodes) {
      if (node.node_id === nodeId) return [];
      const below = ancestorIdsOf(node.sub_nodes ?? [], nodeId);
      if (below !== null) return [node.node_id, ...below];
    }
    return null;
  }

  /** Opens the path to the current position and selects what runs there; offered with a plan. */
  async function jumpToCurrentPosition(current: ProcessTree) {
    let targetNode: ProcessNode | null = null;
    let taskId: string | null = null;
    const running = findRunningTask(current.nodes);
    if (running) {
      // Through the same path as a click on the task row, so no earlier node stays in the address.
      selectTask(running.task_id);
      taskId = running.task_id;
      targetNode = findRunningTaskNode(current.nodes);
    } else {
      // The position names the node the process is at, a waiting child of a running parent
      // included; the first running node of the tree is the parent and would miss it.
      targetNode = findCurrentPositionNode(current) ?? findRunningNode(current.nodes);
      if (targetNode) {
        // Through the same path as a click, so the address and the store name the node too.
        selectNode(targetNode.node_id);
      }
    }
    const ancestorIds = targetNode
      ? (ancestorIdsOf(current.nodes, targetNode.node_id) ?? [])
      : [];
    let targetTestId: string | null = null;
    if (processView === 'flow') {
      // The rail shows one level: open the ancestors so the target node is drawn.
      drillIds = ancestorIds;
      drillOpenerId = null;
      targetTestId = targetNode ? `node-${targetNode.node_id}` : null;
    } else if (taskId !== null) {
      await tick();
      outlineComponent?.reveal(`task:${taskId}`);
      targetTestId = `task-${taskId}`;
    } else if (targetNode) {
      await tick();
      outlineComponent?.reveal(`node:${targetNode.node_id}`);
      targetTestId = `select-node-${targetNode.node_id}`;
    }
    // The rows of the path just opened exist only once Svelte has drawn them: a target below a
    // node the operator had collapsed is looked up after that, never before.
    await tick();
    // The app renders in the browser only (`ssr = false` in the root layout). The item the jump
    // opened — the running task's row or the selected part's — is the row scrolled to; without one
    // a row not drawn, the first running or waiting row the page draws is.
    const el =
      (targetTestId === null
        ? null
        : document.querySelector(`[data-testid="${targetTestId}"]`)) ??
      document.querySelector(
        '.flow-rail__node--running, .flow-rail__node--attention, .outline-tree__row--selected',
      ) ??
      // A one-column window draws no rail, so the opened task has no row to scroll: its column's
      // head is the place the jump brings into view.
      (taskLevelTaskId !== null ? document.querySelector('[data-testid="task-column"]') : null);
    if (el) {
      // A person who asked for reduced motion gets the jump without the slide: CSS cannot reach
      // `scrollIntoView`, so the behaviour is read from the same media query (`TriagePage` does).
      el.scrollIntoView({ behavior: reducedMotion() ? 'auto' : 'smooth', block: 'center' });
    }
  }

  /**
   * @returns whether the person asked for reduced motion
   */
  function reducedMotion(): boolean {
    return globalThis.matchMedia?.('(prefers-reduced-motion: reduce)').matches === true;
  }

  function formatCoverage(tokens: ProcessTokens): string {
    return $t('common.tokens.coverage', {
      unmeasured: Math.max(0, tokens.tasks_total - tokens.tasks_measured),
      total: tokens.tasks_total,
      reason: 'none',
    });
  }

  /**
   * @param tokens the plan's tokens, which the process resource always carries
   * @param loc the interface language
   * @returns the tokens line
   */
  function formatTokensLine(tokens: ProcessTokens, loc: Locale): string {
    if (tokens.none_yet) {
      return $t('plan.view.tokens_none');
    }
    if (tokens.not_measured) {
      return `${$t('common.tokens.not_measured')} · ${formatCoverage(tokens)}`;
    }
    const split = formatSplit(tokens.total, tokens.input, tokens.output, tokens.floor, loc);
    if (tokens.floor && tokens.tasks_total > tokens.tasks_measured) {
      return `${split} · ${formatCoverage(tokens)}`;
    }
    return split;
  }

  /**
   * Opens or closes the one-step token breakdown.
   *
   * The process resource may carry the breakdown itself. When it does not, the completion
   * resource is the second source (its token usage record holds the same figure by phase and by
   * role); a plan that has not ended yet reports none, and the disclosure says so.
   */
  async function toggleTokenBreakdown() {
    showTokenBreakdown = !showTokenBreakdown;
    if (
      !showTokenBreakdown ||
      tokenBreakdown.byPhase.length > 0 ||
      tokenBreakdown.byRole.length > 0
    ) {
      return;
    }
    // A running plan has no completion report to read the breakdown from; the disclosure says
    // the figure is not reported yet rather than asking for a report that does not exist.
    if (!ended) {
      return;
    }
    isLoadingBreakdown = true;
    try {
      const report = await apiClient.getPlanCompletion(planId);
      reportPhaseBreakdown = report.token_usage?.by_phase ?? [];
      reportRoleBreakdown = report.token_usage?.by_role ?? [];
    } catch {
      reportPhaseBreakdown = [];
      reportRoleBreakdown = [];
    } finally {
      isLoadingBreakdown = false;
    }
  }

  function formatBreakdownValue(value?: number | null): string {
    return formatTokens(value ?? 0, false, $currentLocale);
  }

  /**
   * Formats the end time the ended plan carries.
   *
   * @param iso the runtime's ISO timestamp
   * @returns the moment to the minute, in the interface language
   */
  function formatEndedAt(iso: string): string {
    return formatTime(iso, 'short', $currentLocale);
  }

  /**
   * The wall clock of an activity entry.
   *
   * @param at the instant the entry was recorded at
   * @returns the clock, `14:02:11`; a value that is no instant as it came, without control sequences
   */
  function entryClock(at: string): string {
    return formatTime(at, 'clock', $currentLocale) || stripControlSequences(at).trim();
  }

  /**
   * Whether the activity already holds an entry of the journal.
   *
   * The first read and the stream can deliver the same entry; its position in the journal tells.
   * An entry without a position is never taken for one already held.
   *
   * @param entries the entries the activity holds
   * @param seq the position of the arriving entry
   * @returns whether an entry of that position is held
   */
  function isKnownEntry(entries: TaskActivity['entries'], seq: number): boolean {
    return seq > 0 && entries.some((entry) => entry.seq === seq);
  }

  /**
   * @param entries the entries the activity holds
   * @returns the highest position among them, or `0` where none carries one
   */
  function highestSeq(entries: TaskActivity['entries']): number {
    return entries.reduce((highest, entry) => Math.max(highest, entry.seq), 0);
  }

  /** The rows the feed draws: a result stands on the row of its call, a turn draws nothing. */
  const activityEntries = $derived(activityRows(taskActivity?.entries ?? []));

  /**
   * How many older entries gave way to the journal's bound. The contract serves no count: the
   * positions before the lowest one the journal still holds are the entries it dropped.
   */
  const activityGap = $derived.by(() => {
    const positions = (taskActivity?.entries ?? []).map((entry) => entry.seq).filter((seq) => seq > 0);
    // No spread: a journal read page by page can hold more entries than a call takes arguments.
    return positions.length > 0 ? positions.reduce((lowest, seq) => Math.min(lowest, seq)) - 1 : 0;
  });

  /**
   * @param row an activity row
   * @returns the word of its kind, the one the terminal prints in its kind column: the catalogue's
   *   word, and the neutral word for a kind the client does not know, never the word of what the
   *   model wrote
   */
  function activityKindWord(row: ActivityRow): string {
    return $t(`plan.activity.kind.${row.kind}`);
  }

  /**
   * @param key the catalogue key of a value's word
   * @param value the value as the entry carries it
   * @returns the word, or the value as it came, without control sequences, where the catalogue has
   *   no word for it
   */
  function wordOrValue(key: string, value: string): string {
    return value && hasMessage(key) ? $t(key) : stripControlSequences(value).trim();
  }

  /**
   * @param row a `text` row
   * @returns what the model wrote, with the mark of a text the journal cut
   */
  function activityText(row: ActivityRow): string {
    const text = stripControlSequences(row.entry.text).trim();
    return row.entry.truncated ? $t('plan.activity.text_cut', { text }) : text;
  }

  /**
   * @param row a `link` row
   * @returns what the link does: the action word of its relation, or the relation as it came where
   *   the catalogue has no word for it
   */
  function activityLinkAction(row: ActivityRow): string {
    const rel = row.entry.link?.rel ?? '';
    return wordOrValue(`plan.activity.link.${rel}`, rel);
  }

  /**
   * @param row a `signal` row
   * @returns the signal and what the server did, or nothing where the entry carries no signal
   */
  function activitySignal(row: ActivityRow): string {
    const raised = row.entry.signal;
    if (!raised) return '';
    return $t('plan.activity.signal', {
      signal: wordOrValue(`plan.signal.${raised.signal}`, raised.signal),
      action: wordOrValue(`plan.signal.action.${raised.action}`, raised.action),
    });
  }

  /**
   * @param row an `egress` row
   * @returns the connection the runtime refused, or nothing where the entry names no destination
   */
  function activityEgress(row: ActivityRow): string {
    const destination = row.entry.egress?.destination;
    if (destination === undefined) return '';
    return $t('plan.activity.egress', {
      destination: stripControlSequences(destination).trim(),
    });
  }

  /**
   * @param row an `attempt_end` row
   * @returns that the attempt ended and how: the word of its end, or the end as it came where the
   *   catalogue has no word for it
   */
  function activityAttemptEnd(row: ActivityRow): string {
    const end = row.entry.end ?? '';
    return $t('plan.activity.attempt_end', {
      attempt: row.entry.attempt,
      end: wordOrValue(`plan.activity.end.${end}`, end),
    }).trim();
  }

  /**
   * @param kind the activity kind
   * @returns the delivered icon of that kind
   */
  function activityKindIcon(kind: ActivityRow['kind']): string {
    switch (kind) {
      case 'tool_call':
        return 'kind.harness';
      case 'file_changed':
        return 'act.edit';
      case 'link':
        return 'act.external';
      case 'question':
        return 'kind.decision';
      case 'answer_ack':
      case 'attempt_end':
        return 'state.check';
      case 'signal':
      case 'egress':
      case 'model_differs':
        return 'state.alert';
      case 'text':
      default:
        return 'kind.document';
    }
  }

  /**
   * The day a row opens, where its entry carries an instant.
   *
   * The header follows the live clock: a page left open over midnight names the same day
   * `yesterday`, and the rows of one day stand under a single header.
   *
   * @param rows the rows of the task's activity
   * @param index the row's position
   * @returns the day to print above the row, or an empty string
   */
  function dayLabel(rows: ActivityRow[], index: number): string {
    const timestamp = rows[index]?.entry.at;
    const own = dayOf(timestamp);
    if (own === null) return '';
    const day = formatDay(timestamp, $currentLocale, new Date(clock));
    for (let cursor = index - 1; cursor >= 0; cursor -= 1) {
      const previous = dayOf(rows[cursor]?.entry.at);
      if (previous === null) continue;
      return previous.getTime() === own.getTime() ? '' : day;
    }
    return day;
  }

  /**
   * The cached tokens of a breakdown row: cache reads and cache writes, as the completion
   * report counts them.
   *
   * @param item one row of the runtime's breakdown
   * @returns the row's cached tokens, or `null` when the row reports no components
   */
  function cachedOf(item: TokenBreakdownItem): number | null {
    if (!item.components) {
      return null;
    }
    return (item.components.cache_read ?? 0) + (item.components.cache_write ?? 0);
  }

  /**
   * Formats one breakdown cell, naming an unreported component rather than showing a zero.
   *
   * @param value the token count, or `null` when the runtime did not report it
   * @returns the catalogue-formatted count, or a dash
   */
  function formatComponent(value: number | null): string {
    return value === null ? '—' : formatBreakdownValue(value);
  }

  /**
   * Opens a task as the plan's next level. A task is a level of its own, so its address is pushed
   * and the plan stands beside it as the list column (`plan-view-interaction.adoc#layout`).
   *
   * @param taskId the task a row selected
   */
  function selectTask(taskId: string) {
    openTaskLevel(planId, taskId);
  }

  /**
   * Inspects a part of the process and writes it into the address as `node=`; from the task level the
   * selection also closes the task, so the plan is the object column again with that part selected
   * (`plan-view-interaction.adoc#addresses`).
   *
   * @param nodeId the node a row body or the narrative's outline selected
   */
  function selectNode(nodeId: string) {
    if (taskLevelTaskId !== null) {
      closeTaskLevel(planId, nodeId);
      return;
    }
    selectPlanNode(nodeId);
  }

  /** The task the outline shows for the open level, or `null` while the read has not delivered it. */
  const taskAtLevel = $derived(
    taskLevelTaskId && plan ? findTask(plan.nodes, taskLevelTaskId) : null,
  );

  /** The role the open task was asked of, or `''`. */
  const taskLevelRole = $derived(taskAtLevel?.role ?? taskActivity?.role ?? '');

  /** The plan's own address: the level its head returns to from the open task. */
  const planLevelHref = $derived(
    formatAddress({
      route: 'plan',
      planId,
      ...($runtimeStore.lensMode ? { mode: $runtimeStore.lensMode } : {}),
    }) ?? '#',
  );

  /**
   * The levels the column window shows (`navigation.adoc#window`): the work list of the plan's
   * project, the plan, and the task that is open in it. The plan is the object column, or a list
   * column beside its open task; while the plan is still read, the object column waits alone.
   */
  const columnLevels = $derived.by<Level[]>(() => {
    const levels: Level[] = [];
    if (listProjectId) {
      levels.push({
        key: 'work',
        kind: 'project',
        title: $t('overview.running.title'),
        href: formatAddress({ route: 'overview', project: listProjectId }) ?? '#',
        state: '',
        // The work list names its parent in its own head.
        ownUp: true,
      });
    }
    const planLevel: Level = {
      key: 'plan',
      kind: 'plan',
      title: stripControlSequences(plan?.title ?? planId),
      href: planLevelHref,
      state: plan ? displayState('plan', plan.phase_state, $t) : '',
    };
    if (!taskLevelTaskId) {
      return [...levels, planLevel];
    }
    const taskLevel: Level = {
      // The key names the task: another task is another level, which ends a look at an earlier one.
      key: `task:${taskLevelTaskId}`,
      kind: 'task',
      title: stripControlSequences(taskLevelTaskId),
      href: '#',
      state: '',
    };
    // The plan stands beside its task only once it is read: its list is the plan's own process.
    return plan && !isLoading ? [...levels, planLevel, taskLevel] : [...levels, taskLevel];
  });

  /**
   * @param nodes the process tree
   * @returns every omitted node at any depth, without descending into an omitted node
   */
  function collectNotInPlan(nodes: ProcessNode[]): ProcessNode[] {
    const pruned: ProcessNode[] = [];
    for (const node of nodes) {
      if (node.state === 'not_in_plan') {
        pruned.push(node);
        continue;
      }
      pruned.push(...collectNotInPlan(node.sub_nodes ?? []));
    }
    return pruned;
  }

  /**
   * @param node a process node
   * @returns its sub-nodes that the tree shows
   */
  function visibleSubNodes(node: ProcessNode): ProcessNode[] {
    return (node.sub_nodes ?? []).filter((child) => child.state !== 'not_in_plan');
  }
</script>

{#snippet planProcess(current: ProcessTree)}
  <!-- The plan's process as the flow rail or its text equivalent, the outline, with the jump to
       where the process is (`navigation.adoc#levels`). -->
  <section
    class="plan-tree-panel"
    aria-label={$t('plan.view.tree_label')}
    data-testid="process-tree"
    {@attach attachProcessKeydown}
  >
    <div class="plan-tree-toolbar">
      <IconButton
        icon="nav.running"
        size="sm"
        label={$t('plan.path.jump')}
        advisory={$t('plan.path.jump.title')}
        onclick={() => void jumpToCurrentPosition(current)}
        data-testid="jump-btn"
      />
      <SegmentedControl
        options={processViewOptions}
        value={processView}
        label={$t('designer.view.switch')}
        onChange={(id) => setProcessView(id as FlowView)}
        data-testid="plan-process-switch"
      />
    </div>

    <div class="tree-container">
      {#if processView === 'flow'}
        <FlowRail
          bind:this={railComponent}
          nodes={railNodes}
          label={$t('designer.flow.name', { unit: current.title })}
          selectedId={railSelectedId}
          path={railPath}
          back={railBack}
          onSelect={(node) => selectNode(node.id)}
          onOpenNode={(node) => openNodeOneStepDown(node.id)}
        />
      {:else}
        <OutlineTree
          bind:this={outlineComponent}
          rows={processOutlineRows}
          label={$t('plan.view.tree_label')}
          selectedId={outlineSelectedId}
          onSelect={selectOutlineNode}
        />
      {/if}

      <!-- Pruned / Not in plan section: each omitted part can be selected and shows its reason. -->
      {#if prunedNodes.length > 0}
        <div class="not-in-plan-box" data-testid="not-in-plan-box">
          <span class="not-in-plan-glyph">·</span>
          <span class="not-in-plan-text">{$t('plan.not_in_plan.group')}: {#each prunedNodes as node, index (node.node_id)}<Button variant="ghost" size="sm" look="bare" class="not-in-plan-node" data-testid={`pruned-node-${node.node_id}`} aria-pressed={selectedNodeId === node.node_id} on:click={() => selectNode(node.node_id)}>{stripControlSequences(node.title)}{#if index < prunedNodes.length - 1},{' '}{/if}</Button>{/each}{#if prunedReasons.length > 0} ({prunedReasons.map((reason) => displayPruneReason(reason, $t)).join(' · ')}){/if}</span>
        </div>
      {/if}
    </div>
  </section>
{/snippet}

{#snippet planListColumn(current: ProcessTree)}
  <!-- The plan as a list column while a task of it is open: the compact head, whose selection
       closes the task, and the process (the rail or the outline) as its list (`navigation.adoc#column-types`). -->
  <div class="plan-list-column" data-testid="plan-list-column">
    <ObjectPage compact>
      <span slot="kind" data-testid="plan-kind"><KindMark kind="plan" /></span>
      <span slot="title" data-testid="plan-title">
        <Link
          href={planLevelHref}
          label={stripControlSequences(current.title)}
          advisory={$t('plan.view.open.title')}
          testid="plan-head"
          onactivate={() => closeTaskLevel(planId)}
        />
      </span>
      <span slot="state" data-testid="plan-state">
        <StatusLabel
          tone={stateTone(current.phase_state)}
          label={displayState('plan', current.phase_state, $t)}
        />
      </span>
      <div slot="primary" class="plan-acts">
        <WorkControlPanel
          subjectId={current.plan_id}
          subjectKind="plan"
          projectId={current.project.project_id}
          ended={Boolean(ended)}
          pullRequestNumber={current.pull_request_number ?? null}
          compact
          onChanged={() => void loadPlanProcess(false)}
        />
      </div>
    </ObjectPage>
    <div class="plan-list-column__body">
      {@render planProcess(current)}
    </div>
  </div>
{/snippet}

{#snippet taskColumn(taskId: string)}
  <!-- The task as the object column: its head and the activity of its worker
       (`plan-view.adoc#worker`). -->
  <div class="task-column" data-testid="task-column">
    <ObjectPage inColumn>
      <span slot="kind" data-testid="task-kind"><KindMark kind="task" /></span>
      <span slot="title" data-testid="task-title">{stripControlSequences(taskId)}</span>
      <span slot="id" data-testid="task-role"
        >{#if taskLevelRole}{$t('common.phase.role_label')} {taskLevelRole}{/if}</span
      >
      <span slot="state" class="task-state-line" data-testid="task-state-line">
        {#if taskAtLevel}
          <span data-testid="task-state">
            <StatusLabel
              tone={stateTone(taskAtLevel.status)}
              label={displayState('task', taskAtLevel.status, $t)}
            />
          </span>
          <span class="task-meta" data-testid="task-model"
            >{taskAtLevel.harness} {taskAtLevel.model}</span
          >
          <span class="task-meta" data-testid="task-attempt"
            >{$t('plan.node.attempt', { attempt: taskAtLevel.attempt })}</span
          >
          {#if taskAtLevel.duration_seconds > 0}
            <span class="task-meta mono"
              >{formatDuration(taskAtLevel.duration_seconds * 1000, $currentLocale)}</span
            >
          {/if}
          {#if taskAtLevel.tokens_so_far > 0}
            <span class="task-meta mono"
              >{formatTokens(taskAtLevel.tokens_so_far, false, $currentLocale)}
              {$t(
                isEndedTaskStatus(taskAtLevel.status)
                  ? 'plan.view.tokens_ended'
                  : 'plan.view.tokens',
              )}</span
            >
          {/if}
        {/if}
      </span>

      <section
        class="task-activity"
        aria-label={$t('plan.view.inspector_label')}
        data-testid="activity-feed"
      >
        {#if isLoadingActivity}
          <div class="detail-loading">
            <Spinner size="2rem" label={$t('plan.activity.loading')} />
          </div>
        {:else if taskActivity}
          <!-- Off-track alert banner -->
          {#if taskActivity.off_track}
            <div class="off-track-banner" data-testid="off-track-alert" role="alert">
              <span class="warning-icon"><Icon name="state.alert" size={16} /></span>
              <span class="off-track-msg">
                {$t('plan.activity.off_track', {
                  signal: displayState('signal', taskActivity.off_track.signal, $t),
                  value: taskActivity.off_track.value ?? '?',
                  threshold: taskActivity.off_track.threshold ?? '?',
                  action: displayState('action', taskActivity.off_track.action, $t),
                })}
              </span>
            </div>
          {/if}

          {#if taskActivity.server_only === true}
            <p class="activity-note" data-testid="activity-server-only">
              {$t('plan.activity.server_only')}
            </p>
          {/if}
          {#if activityGap > 0}
            <p class="activity-note" data-testid="activity-gap">
              {$t('plan.activity.gap', { count: activityGap })}
            </p>
          {/if}

          <!-- Activity Entries -->
          <div class="activity-entries">
            {#if activityEntries.length === 0}
              <div class="activity-empty text-muted"
                >{$t(
                  taskAtLevel && isEndedTaskStatus(taskAtLevel.status)
                    ? 'plan.activity.empty_ended'
                    : 'plan.activity.empty',
                )}</div
              >
            {:else}
              {#each activityEntries as row, index (row.index)}
                {@const entry = row.entry}
                {@const label = dayLabel(activityEntries, index)}
                {#if label}
                  <div class="activity-day mono" data-testid="activity-day">{label}</div>
                {/if}
                <div class="activity-entry activity-entry--{row.kind}" data-testid="activity-entry">
                  <span class="entry-time mono">{entryClock(entry.at)}</span>
                  <!-- The word of the kind stands on the row (`plan-view.adoc#worker`); the icon beside
                       it is decorative, so the word is read once. -->
                  <span class="entry-kind" data-testid="activity-kind">
                    <Icon name={activityKindIcon(row.kind)} size={16} />
                    <span class="entry-kind-word">{activityKindWord(row)}</span>
                  </span>
                  <!-- Every member of an entry is untrusted: each is drawn as a text node after
                       its control sequences are removed, never as markup and never as a link. -->
                  <div class="entry-body">
                    {#if row.kind === 'tool_call'}
                      <div class="tool-call mono">
                        <span class="tool-name" data-model-text
                          >{stripControlSequences(entry.tool?.name)}</span
                        >
                        <span class="tool-target" data-model-text
                          >{stripControlSequences(entry.tool?.target)}</span
                        >
                        {#if row.result?.failed}
                          <span class="tool-failure" data-testid="tool-failed">
                            <StatusLabel
                              tone="danger"
                              label={$t('plan.activity.kind.tool_failed', {
                                size: formatBytes(Math.max(0, row.result.bytes), $currentLocale),
                              })}
                            />
                          </span>
                        {:else if row.result}
                          <span class="tool-size" data-testid="tool-size"
                            >{formatBytes(Math.max(0, row.result.bytes), $currentLocale)}</span
                          >
                        {/if}
                      </div>
                    {:else if row.kind === 'file_changed'}
                      <div class="file-changed mono" data-model-text>
                        {stripControlSequences(entry.path)}
                      </div>
                    {:else if row.kind === 'link'}
                      <div class="entry-content mono" data-model-text>
                        {activityLinkAction(row)}
                        {stripControlSequences(entry.link?.target)}
                      </div>
                    {:else if row.kind === 'question' || row.kind === 'answer_ack'}
                      <div class="entry-content mono" data-model-text>
                        {stripControlSequences(entry.question_id)}
                      </div>
                    {:else if row.kind === 'signal'}
                      <div class="entry-content" data-testid="activity-signal">
                        {activitySignal(row)}
                      </div>
                    {:else if row.kind === 'egress'}
                      <div class="entry-content" data-testid="activity-egress" data-model-text>
                        {activityEgress(row)}
                      </div>
                    {:else if row.kind === 'model_differs'}
                      <div
                        class="entry-content model-differs"
                        data-testid="model-differs"
                        data-model-text
                      >
                        {$t('plan.activity.model_differs', {
                          served: stripControlSequences(entry.served_model).trim(),
                          launched: stripControlSequences(entry.launch_model).trim(),
                        })}
                      </div>
                    {:else if row.kind === 'attempt_end'}
                      <div class="entry-content" data-testid="activity-attempt-end">
                        {activityAttemptEnd(row)}
                      </div>
                    {:else if row.kind === 'unknown'}
                      <div class="entry-content mono text-muted" data-model-text>
                        {stripControlSequences(entry.kind)}
                      </div>
                    {:else}
                      <div class="entry-content" data-model-text>
                        {activityText(row)}
                      </div>
                    {/if}
                  </div>
                </div>
              {/each}
            {/if}
          </div>
        {:else}
          <div class="no-task-selected text-muted" data-testid="task-no-activity">
            <p
              >{$t(
                taskAtLevel && isEndedTaskStatus(taskAtLevel.status)
                  ? 'plan.activity.empty_ended'
                  : 'plan.activity.empty',
              )}</p
            >
          </div>
        {/if}
      </section>
    </ObjectPage>
  </div>
{/snippet}

{#snippet planChatSide()}
  {#if ended}
    <!-- Ended work's chat stands beside it like any other: the archived record is read-only, the
         chat acts, and its one proposal is the follow-up plan (`chat.adoc#everywhere`,
         `#proposals`). -->
    <Chat
      subject={{ kind: 'plan' as const, id: planId, title: plan?.title ?? planId }}
      project={plan?.project?.project_id}
      followUpProject={plan?.project?.project_id}
      scope="archive"
      archive={true}
      turnId={$runtimeStore.chatTurn}
      hideAct={false}
      onfollowupopened={() => void loadPlanProcess(false)}
      onhide={hidePlanChat}
    />
  {:else if chatStore}
    <Chat
      subject={{ kind: 'plan' as const, id: planId, title: plan?.title ?? planId }}
      project={plan?.project?.project_id}
      scope="plan"
      store={chatStore}
      turnId={$runtimeStore.chatTurn}
      hideAct={false}
      onhide={hidePlanChat}
    />
  {/if}
{/snippet}

{#snippet planColumn(level: Level)}
  {#if level.key === 'work'}
    <WorkListColumn
      projectId={listProjectId}
      currentPlanId={planId}
      parentEpicId={plan?.plan_id === planId ? (plan?.epic?.epic_id ?? null) : listEpicId}
      epicRefreshToken={epicListRefresh}
    />
  {:else if plan}
    {@render planListColumn(plan)}
  {/if}
{/snippet}

{#snippet planUp(level: Level)}
  <!-- Up in the head of the first column the window shows: from the task to its plan, from the
       plan to its epic or its project (`navigation.adoc#up`). The work list carries its own. -->
  {@const parent = level.key === 'plan' ? planParent : upParent}
  {#if parent?.kind && parent.address}
    <div class="plan-view__up" data-testid="plan-view-up">
      <UpLink kind={parent.kind} title={parent.title} address={parent.address} />
    </div>
  {/if}
{/snippet}

{#snippet planObject()}
    {#if isLoading}
      <div class="plan-view__loading" data-testid="plan-loading">
        <Skeleton shape="card" rows={3} label={$t('plan.view.loading')} />
      </div>
    {:else if errorCode !== null && !plan}
      <div class="plan-view__error" data-testid="plan-error">
        <ErrorState
          code={errorCode}
          params={{ project_id: listProjectId || '…' }}
          actionLabel={errorCode === 'plan_not_found'
            ? $t('overview.running.title')
            : $t('common.action.retry')}
          onAct={() =>
            errorCode === 'plan_not_found' ? openLensList() : void loadPlanProcess(true)}
          titleLevel={2}
          announce={plan !== null}
        />
      </div>
    {:else if plan}
      {#if errorCode !== null}
        <div class="plan-view__error" data-testid="plan-error">
          <ErrorState
            code={errorCode}
            params={{ project_id: plan.project.project_id }}
            actionLabel={$t('common.action.retry')}
            onAct={() => loadPlanProcess(false)}
            titleLevel={2}
          />
        </div>
      {/if}
      {#if taskLevelTaskId}
        <!-- The task level: the task is the object column, and the plan stands beside it as a list
           column where the window has room (`plan-view-interaction.adoc#layout`). -->
        {@render taskColumn(taskLevelTaskId)}
      {:else}
        <ObjectPage inColumn notice={controlFailure !== '' || controlNotice !== ''}>
          <div slot="notice">
            {#if controlFailure !== ''}
              <div
                class="plan-control-failure"
                data-testid="plan-control-failure"
                role="alert"
              >
                {controlFailure}
              </div>
            {/if}
            {#if controlNotice !== ''}
              <p class="plan-control-notice" data-testid="control-notice" role="status">
                {controlNotice}
              </p>
            {/if}
          </div>
          <span slot="kind" data-testid="plan-kind" bind:this={objectMark}><KindMark kind="plan" /></span>
          <span slot="title" data-testid="plan-title">{stripControlSequences(plan.title)}</span>
          <span slot="id" class="plan-id-chip" data-testid="plan-id-chip"
          ><Chip value={plan.plan_id} /></span
        >

          <span slot="state" class="plan-state-line" data-testid="plan-state-line">
            {#if plan.pull_request_number}
              <span class="plan-pr-chip" data-testid="plan-pr-chip">
                <PrChip
                  number={plan.pull_request_number}
                  href={plan.pull_request_url ?? undefined}
                />
              </span>
            {/if}
            <span data-testid="plan-phase"><PhaseLabel phase={plan.current_phase} /></span>
            <span data-testid="plan-state">
              <StatusLabel
                tone={stateTone(plan.phase_state)}
                label={displayState('plan', plan.phase_state, $t)}
              />
            </span>
            {#if stateSentence !== ''}
              <span class="plan-state__sep" aria-hidden="true">·</span>
              <span class="plan-state__sentence" data-testid="plan-state-sentence"
                >{stateSentence}</span
              >
            {/if}
          </span>

          <div slot="primary" class="plan-acts" bind:this={ownActs}>
            <!-- The plan's own actions, settings and holds; its chat is the page's side column.
                 The way to the process designer is the last of the row of acts. -->
            <WorkControlPanel
              subjectId={plan.plan_id}
              subjectKind="plan"
              projectId={plan.project.project_id}
              ended={Boolean(ended)}
              pullRequestNumber={plan.pull_request_number ?? null}
              onChat={openPlanChat}
              chatCount={chatHiddenReplies}
              showInlineFailure={false}
              onFailureChange={(message) => (controlFailure = message)}
              onNoticeChange={(message) => (controlNotice = message)}
              onChanged={() => void loadPlanProcess(false)}
            />
            <Link
              href={designerHref}
              label={$t('designer.plan.open')}
              advisory={$t('designer.plan.open.title')}
              testid="design-process-link"
            />
          </div>

          <div slot="secondary" class="plan-head-links">
            {#if ended}
              <Link
                href={completionHref}
                label={$t('report.completion.open')}
                advisory={$t('report.completion.open.title')}
                testid="completion-report-link"
                onactivate={() => openInPlace('completion-report', planId)}
              />
            {/if}
            {#if waiting && openDecisionId}
              <Link
                href={decisionHref}
                label={$t('control.plan.decision')}
                advisory={$t('control.plan.decision.title')}
                testid="plan-decision-link"
                onactivate={() => openInPlace('decision', openDecisionId)}
              />
            {/if}
          </div>

          <div slot="attention" class="plan-attention">
            {#if waiting && openDecisionId}
              <div data-testid="plan-attention-strip">
                <AttentionStrip message={$t('plan.view.waits_for_decision')} />
              </div>
            {/if}

            {#if planOffTrack}
              <div class="off-track-banner" data-testid="plan-off-track" role="alert">
                <span class="warning-icon"><Icon name="state.alert" size={16} /></span>
                <span class="off-track-msg">
                  {$t('plan.view.off_track', {
                    signal: displayState('signal', planOffTrack.offTrack.signal, $t),
                  })}
                  <Link
                    href={formatAddress({
                      route: 'task',
                      planId,
                      taskId: planOffTrack.taskId,
                    }) ?? '#'}
                    label={stripControlSequences(planOffTrack.taskId)}
                    advisory={$t('plan.view.select_task.title')}
                    testid="plan-off-track-task"
                    onactivate={() => selectTask(planOffTrack.taskId)}
                  />
                </span>
              </div>
            {/if}

            {#if queuedRevision}
              {@const revisionChat = revisionChatHref(queuedRevision)}
              <div class="plan-revision" data-testid="plan-revision-queued">
                {#if queuedRevision.applies === 'unknown'}
                  <span>{$t('control.chat.revision_queued_unscheduled')}</span>
                {:else}
                  <span>
                    {$t('control.chat.revision_queued', {
                      applies: queuedRevision.applies,
                      plan: plan.plan_id,
                      task_id: queuedRevision.taskId ?? '',
                    })}
                  </span>
                {/if}
                {#if revisionChat}
                  <Link look="text" href={revisionChat} label={$t('control.chat.card.open')} />
                {:else}
                  <span class="plan-revision__origin">{revisionOriginOf(queuedRevision)}</span>
                {/if}
              </div>
            {/if}

            {#if plan.origin}
              <p class="plan-version" data-testid="plan-version-from-chat">
                {$t('plan.view.version', { version: plan.instance_version })} ·
                {$t('control.chat.from_chat')}
              </p>
            {/if}

            {#if ended}
              <div class="ended-banner" data-testid="plan-ended">
                <div class="ended-banner__text">
                  <span class="ended-outcome">
                    {#if ended.outcome}
                      {$t('plan.view.ended', {
                        outcome: $t('overview.ended.outcome', { outcome: ended.outcome }),
                      })}
                    {:else}
                      {$t('plan.view.ended_none')}
                    {/if}
                  </span>
                  {#if ended.ended_at}
                    <span class="ended-time text-muted">
                      {$t('overview.ended.time', { time: formatEndedAt(ended.ended_at) })}
                    </span>
                  {/if}
                  {#if ended.reason}
                    <span class="ended-reason text-muted">
                      {$t('overview.ended.reason', { reason: ended.reason })}
                    </span>
                  {/if}
                </div>
              </div>
            {/if}
          </div>

          <div slot="tabs" class="plan-tabstrip">
            <div
              class="plan-head-details"
              class:plan-head-details--open={headDetailsOpen}
              id="plan-head-details"
            >
              <!-- Tokens So Far -->
              <div class="plan-tokens" data-testid="plan-tokens">
                <span class="tokens-label"
                  >{$t(ended ? 'plan.view.tokens_ended' : 'plan.view.tokens')}</span
                >
                <span class="tokens-value mono"
                  >{formatTokensLine(plan.tokens_so_far, $currentLocale)}</span
                >
                {#if !plan.tokens_so_far.none_yet}
                  <Button
                    variant="secondary"
                    size="sm"
                    aria-expanded={showTokenBreakdown}
                    aria-controls="plan-token-breakdown"
                    onclick={toggleTokenBreakdown}
                    data-testid="tokens-toggle"
                  >
                    {showTokenBreakdown
                      ? $t('plan.view.tokens_detail_hide')
                      : $t('plan.view.tokens_detail')}
                  </Button>
                {/if}
              </div>

              {#if showTokenBreakdown}
                <div class="token-breakdown" id="plan-token-breakdown" data-testid="token-breakdown">
                  {#if isLoadingBreakdown}
                    <div class="token-breakdown__empty">
                      <Spinner size="1rem" label={$t('plan.view.tokens_detail')} />
                    </div>
                  {:else if tokenBreakdown.byPhase.length === 0 && tokenBreakdown.byRole.length === 0}
                    <p class="token-breakdown__empty text-muted">
                      {$t('plan.view.tokens_detail_waiting')}
                    </p>
                  {:else}
                    {#if tokenBreakdown.byPhase.length > 0}
                      <section class="token-breakdown__group" data-testid="token-breakdown-phase">
                        <h3 class="token-breakdown__title">{$t('report.completion.by_phase')}</h3>
                        <table class="token-table">
                          <thead>
                            <tr>
                              <th scope="col">{$t('report.completion.by_phase')}</th>
                              <th scope="col">{$t('plan.tokens.col.input')}</th>
                              <th scope="col">{$t('plan.tokens.col.cached')}</th>
                              <th scope="col">{$t('plan.tokens.col.output')}</th>
                              <th scope="col">{$t('plan.tokens.col.total')}</th>
                            </tr>
                          </thead>
                          <tbody>
                            {#each tokenBreakdown.byPhase as item (item.name)}
                              <tr data-testid="token-phase-{item.name}">
                                <th scope="row" class="mono">{item.name}</th>
                                <td class="mono">{formatBreakdownValue(item.input)}</td>
                                <td class="mono">{formatComponent(cachedOf(item))}</td>
                                <td class="mono">{formatBreakdownValue(item.output)}</td>
                                <td class="mono">{formatBreakdownValue(item.total)}</td>
                              </tr>
                            {/each}
                          </tbody>
                        </table>
                      </section>
                    {/if}

                    {#if tokenBreakdown.byRole.length > 0}
                      <section class="token-breakdown__group" data-testid="token-breakdown-role">
                        <h3 class="token-breakdown__title">{$t('report.completion.by_role')}</h3>
                        <table class="token-table">
                          <thead>
                            <tr>
                              <th scope="col">{$t('report.completion.by_role')}</th>
                              <th scope="col">{$t('plan.tokens.col.input')}</th>
                              <th scope="col">{$t('plan.tokens.col.cached')}</th>
                              <th scope="col">{$t('plan.tokens.col.output')}</th>
                              <th scope="col">{$t('plan.tokens.col.total')}</th>
                            </tr>
                          </thead>
                          <tbody>
                            {#each tokenBreakdown.byRole as item (item.name)}
                              <tr data-testid="token-role-{item.name}">
                                <th scope="row" class="mono">{item.name}</th>
                                <td class="mono">{formatBreakdownValue(item.input)}</td>
                                <td class="mono">{formatComponent(cachedOf(item))}</td>
                                <td class="mono">{formatBreakdownValue(item.output)}</td>
                                <td class="mono">{formatBreakdownValue(item.total)}</td>
                              </tr>
                            {/each}
                          </tbody>
                        </table>
                      </section>
                    {/if}
                  {/if}
                </div>
              {/if}
              <!-- The size line of the change: it opens the Changes tab, and is absent before the first capture -->
              {#if changeSize}
                <div class="plan-change-size" data-testid="plan-change-size-row">
                  <span class="tokens-label">{$t('plan.change.so_far')}</span>
                  <Button
                    variant="ghost"
                    size="sm"
                    data-testid="plan-change-size"
                    onclick={() => {
                      if (activeTab !== 'changes') {
                        selectObjectTab('changes');
                      }
                    }}
                  >
                    {changeText(changeSize)}
                  </Button>
                </div>
              {/if}
            </div>

            <Button
              variant="ghost"
              size="sm"
              class="plan-head-disclosure"
              aria-expanded={headDetailsOpen}
              aria-controls="plan-head-details"
              onclick={() => (headDetailsOpen = !headDetailsOpen)}
              data-testid="plan-head-disclosure"
            >
              {$t('plan.view.head_fold')}
            </Button>

            <Tabs tabs={tabItems} active={activeTab} label={$t('plan.tabs')} onSelect={selectTab} />
          </div>

          <div
            class="plan-panel-host"
            data-testid="plan-panel-host"
            data-layout={wideColumn ? 'side' : 'stacked'}
          >
            {#if activeTab === 'changes' && changeSize}
              <div
                class="plan-changes-panel"
                id="plan-panel-changes"
                role="tabpanel"
                aria-label={$t('plan.tab.changes')}
                data-testid="plan-changes-panel"
              >
                <PlanChanges
                  planId={plan.plan_id}
                  change={changeSize}
                  selectedFile={$runtimeStore.changeFile ?? null}
                  onSelectFile={selectPlanChangeFile}
                  reloadToken={changesReloadToken}
                  wide={wideColumn}
                />
              </div>
            {:else if activeTab === 'intent'}
              <div
                class="plan-intent-panel"
                id="plan-panel-intent"
                role="tabpanel"
                aria-label={$t('intent.tab.title')}
                data-testid="plan-intent-panel-tab"
              >
                {#if intentError !== null && intentRecord === null}
                  <ErrorState
                    code={intentError}
                    actionLabel={$t('common.action.retry')}
                    onAct={() => void loadIntent()}
                    titleLevel={2}
                  />
                {:else if !intentSettled || (intentLoading && intentRecord === null)}
                  <div class="plan-intent-panel__loading" data-testid="plan-intent-loading">
                    <Spinner size="1.5rem" label={$t('intent.tab.loading')} />
                  </div>
                {:else if intentRecord === null}
                  <p class="text-muted" data-testid="plan-intent-none">{$t('intent.plan.none')}</p>
                {:else}
                  {#if refreshError !== null}
                    <p class="text-muted" data-testid="plan-intent-refresh-failed" role="status">
                      <span>
                        {$t('intent.record.read_failed', {
                          reason: displayError(refreshError, $t).title,
                        })}
                      </span>
                      <Button
                        variant="ghost"
                        size="sm"
                        loading={intentLoading}
                        data-testid="plan-intent-refresh-retry"
                        onclick={() => void loadIntent()}
                      >
                        {$t('common.action.retry')}
                      </Button>
                    </p>
                  {/if}
                  {#if intentChanged}
                    <p class="text-muted" data-testid="plan-intent-changed" role="status">
                      {$t('intent.record.changed')}
                    </p>
                  {/if}
                  <PlanIntentPanel
                    planId={plan.plan_id}
                    record={intentRecord}
                    deliverables={outlineRecord?.deliverables ?? []}
                    deliverableHref={(number) => `#deliverable-${number}`}
                  />
                  {#if intentCheck !== null}
                    <BuilderCheckList check={intentCheck} />
                  {/if}
                  {#if outlineError !== null && outlineRecord === null}
                    <ErrorState
                      code={outlineError}
                      actionLabel={$t('common.action.retry')}
                      onAct={() => void loadIntent()}
                      titleLevel={2}
                    />
                  {:else}
                    <OutlinePanel planId={plan.plan_id} record={outlineRecord} />
                  {/if}
                {/if}
              </div>
            {:else if activeTab === 'process'}
              <!-- Two-Panel Main Layout -->
              <div
                class="plan-content"
                id="plan-panel-process"
                role="tabpanel"
                aria-label={$t('plan.tab.process')}
              >
                <!-- Left: the flow rail or its outline -->
                {@render planProcess(plan)}

                <!-- Right: the narrative of the part the rail and the outline point at. A task is a level of its own, so
           its activity stands in the task's column, never here (`plan-view-interaction.adoc#layout`). -->
                <section
                  class="plan-detail-panel"
                  aria-label={$t('plan.node.narrative')}
                  data-testid="node-panel"
                >
                  {#if selectedNode}
                    <NodeNarrative
                      node={selectedNode}
                      {plan}
                      waits={planWaitsPlanId === plan?.plan_id &&
                      planWaitsNodeId === selectedNode.node_id
                        ? planWaits
                        : []}
                      asOf={planTimeAsOfLive}
                      onSelectTask={selectTask}
                      onSelectNode={selectNode}
                    />
                  {:else}
                    <div class="no-task-selected text-muted" data-testid="nothing-selected">
                      <p>{$t('plan.activity.select_item')}</p>
                    </div>
                  {/if}
                </section>
              </div>
            {/if}
          </div>
        </ObjectPage>
      {/if}
    {/if}
{/snippet}

<div
  class="plan-view-layout"
  class:plan-view-layout--with-object={inPlaceDecisionId !== null || inPlaceReportId !== null}
  data-testid="plan-view-layout"
>
  <div class="plan-view" data-testid="plan-view" bind:this={columnElement}>
    <TriagePage
      levels={columnLevels}
      label={$t('overview.running.title')}
      column={planColumn}
      object={planObject}
      up={planUp}
      side={planChatSide}
      sideOpen={chatDocked}
      onHideSide={hidePlanChat}
    />
  </div>
  {#if inPlaceDecisionId !== null || inPlaceReportId !== null}
    <aside class="plan-view-object" data-testid="plan-in-place">
      <header class="plan-view-object__head">
        <Button variant="ghost" size="sm" onclick={closeInPlace} data-testid="plan-in-place-close">
          {$t('common.action.close')}
        </Button>
      </header>
      <div class="plan-view-object__body">
        {#if inPlaceDecisionId !== null}
          {#key inPlaceDecisionId}
            <DecisionView inPlace={{ id: inPlaceDecisionId, planId, onClose: closeInPlace }} />
          {/key}
        {:else if inPlaceReportId !== null}
          {#key inPlaceReportId}
            <CompletionReportView planId={inPlaceReportId} titleLevel={2} />
          {/key}
        {/if}
      </div>
    </aside>
  {/if}
</div>

<style>
  /*
   * The view fills the content area of the frame and hands its height to the column engine, whose
   * columns scroll on their own; the object opened in place stands beside the engine.
   */
  .plan-view-layout {
    display: flex;
    flex-direction: row;
    align-items: stretch;
    flex: 1 1 0;
    inline-size: 100%;
    min-inline-size: 0;
    min-block-size: 0;
  }

  .plan-view {
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
    display: flex;
    flex-direction: column;
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .plan-view__loading,
  .plan-view__error {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: var(--space-8);
    gap: var(--space-4);
  }

  /* The plan as a list column beside its open task: the compact head, then the process as its
     list. The engine gives the column its width and its scroll. */
  .plan-list-column {
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    min-inline-size: 0;
    min-block-size: 100%;
    border-inline-end: 1px solid var(--color-border);
    background-color: var(--color-bg-surface);
  }

  .plan-list-column > :global(.object-page) {
    padding: var(--space-3) var(--space-4) 0;
  }

  .plan-list-column__body {
    min-inline-size: 0;
  }

  .plan-list-column__body .plan-tree-panel {
    border-inline-end: none;
    min-width: 0;
    padding: var(--space-3) var(--space-4);
  }

  .plan-tokens {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
    display: flex;
    align-items: baseline;
    gap: var(--space-2);
  }

  .plan-change-size {
    display: flex;
    align-items: baseline;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .plan-changes-panel {
    flex: 1 1 auto;
    min-block-size: 0;
    overflow: auto;
    padding: var(--space-4) var(--space-6);
  }

  .model-differs {
    color: var(--color-text-secondary);
  }

  .tokens-label {
    color: var(--color-text-muted);
  }

  .tokens-value {
    font-weight: 500;
  }

  .ended-banner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    flex-wrap: wrap;
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--color-border);
    border-left: 3px solid var(--color-text-muted);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
    font-size: var(--text-sm);
  }

  .ended-banner__text {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    flex-wrap: wrap;
  }

  .ended-outcome {
    font-weight: 600;
  }

  .token-breakdown {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-3);
  }

  .token-breakdown__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    overflow-x: auto;
  }

  .token-breakdown__title {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: 600;
  }

  .token-breakdown__empty {
    margin: 0;
    font-size: var(--text-xs);
  }

  .token-table {
    width: 100%;
    border-collapse: collapse;
    font-size: var(--text-xs);
  }

  .token-table th,
  .token-table td {
    padding: var(--space-1) var(--space-2);
    text-align: right;
    border-bottom: 1px solid var(--color-border);
  }

  .token-table th:first-child,
  .token-table td:first-child {
    text-align: left;
  }

  .token-table thead th {
    color: var(--color-text-muted);
    font-weight: 500;
  }

  /* Two-panel layout */
  .plan-content {
    display: flex;
    flex: 1;
    overflow: hidden;
    padding: var(--space-1);
  }

  .plan-tree-panel {
    flex: 1;
    min-inline-size: 0;
    border-inline-end: 1px solid var(--color-border);
    overflow-y: auto;
    padding: var(--space-4);
    background-color: var(--color-bg-surface);
  }

  .plan-detail-panel {
    flex: 1.2;
    min-width: 360px;
    overflow-y: auto;
    padding: var(--space-4);
    background-color: var(--color-bg-app);
  }

  .tree-container {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .plan-tree-toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    margin-bottom: var(--space-3);
  }

  .not-in-plan-box {
    margin-top: var(--space-4);
    padding: var(--space-3);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-md);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .not-in-plan-glyph {
    font-weight: bold;
    font-size: 1.1rem;
  }

  /* The task's column: its head and the activity of its worker. The engine scrolls it. */
  .task-column {
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
    padding-inline: var(--space-4);
  }

  .task-state-line {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .task-activity {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .task-meta {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .off-track-banner {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-3);
    background-color: var(--color-attention-subtle);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
    color: var(--color-attention-text);
    font-size: var(--text-sm);
    font-weight: 500;
  }

  .warning-icon {
    font-size: 1.2rem;
  }

  .activity-entries {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .activity-entry {
    display: flex;
    align-items: flex-start;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-sm);
    font-size: var(--text-xs);
  }

  .activity-day {
    padding: var(--space-1) 0;
    color: var(--color-text-muted);
    font-size: var(--text-xs);
    font-weight: 600;
  }

  .activity-note {
    margin: 0;
    padding: var(--space-1) 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .entry-time {
    color: var(--color-text-muted);
    flex-shrink: 0;
  }

  .entry-kind {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    flex-shrink: 0;
    color: var(--color-text-secondary);
  }

  /* The word keeps its line at every width; the body beside it takes what is left and wraps. */
  .entry-kind-word {
    white-space: nowrap;
  }

  .entry-body {
    flex: 1;
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  .tool-call {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
  }

  .tool-name {
    font-weight: 600;
    color: var(--color-text-primary);
  }

  .tool-target {
    color: var(--color-text-primary);
  }

  .tool-size {
    color: var(--color-text-muted);
  }

  .no-task-selected {
    padding: var(--space-8);
    text-align: center;
  }

  /* Responsive */
  .plan-state-line {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .plan-state__sep {
    color: var(--color-text-muted);
  }

  .plan-state__sentence {
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .plan-acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .plan-control-failure {
    margin: 0;
    padding: var(--space-2);
    border-radius: var(--radius-sm);
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
    font-size: var(--text-sm);
  }

  .plan-control-notice {
    margin: 0;
    padding: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .not-in-plan-node {
    padding: 0;
    border: 0;
    background: none;
    color: inherit;
    font: inherit;
    text-decoration: underline dotted;
    cursor: pointer;
  }

  .not-in-plan-node[aria-pressed='true'] {
    font-weight: var(--weight-semibold);
  }

  .plan-head-links {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .plan-tabstrip {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-inline-size: 0;
  }

  .plan-id-chip {
    white-space: nowrap;
  }

  .plan-pr-chip {
    white-space: nowrap;
  }

  /* On a wide screen the tokens and change line are always visible; the disclosure is for the phone. */
  .plan-head-details {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-inline-size: 0;
  }

  /* The Button's own .btn rule is more specific than a bare class; scope through the tab strip. */
  .plan-tabstrip :global(.plan-head-disclosure) {
    display: none;
  }

  .plan-revision {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin: 0;
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .plan-revision__origin {
    color: var(--color-text-muted);
  }

  .plan-version {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .plan-panel-host {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
  }

  /* The template's body carries the panels, so the column's height must reach them: each pane
     keeps its own scroll while they stand side by side (`plan-view-interaction.adoc#layout`). */
  .plan-view :global(.object-page) {
    flex: 1 1 auto;
    min-block-size: 0;
  }

  .plan-view :global(.object-page__body) {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-block-size: 0;
  }

  .plan-panel-host[data-layout='side'] .plan-content {
    flex: 1 1 auto;
    min-block-size: 0;
  }

  .plan-intent-panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    min-inline-size: 0;
  }

  .plan-intent-panel__loading {
    display: flex;
    justify-content: center;
    padding: var(--space-6);
  }

  /* Process: side by side while the object column is at least 720 px wide, stacked below it
     (`plan-view-interaction.adoc#layout`). The width is the column's own, never the viewport's. */
  .plan-panel-host[data-layout='side'] .plan-content {
    flex-direction: row;
  }

  .plan-panel-host[data-layout='stacked'] .plan-content {
    flex-direction: column;
    overflow-x: hidden;
    overflow-y: auto;
  }

  .plan-panel-host[data-layout='side'] .plan-tree-panel {
    flex: 0 1 420px;
    min-width: 320px;
    max-width: 480px;
  }

  .plan-panel-host[data-layout='side'] .plan-detail-panel {
    flex: 1 1 0;
    min-width: 0;
  }

  .plan-panel-host[data-layout='stacked'] .plan-tree-panel,
  .plan-panel-host[data-layout='stacked'] .plan-detail-panel {
    flex: 0 0 auto;
    min-inline-size: 0;
    overflow: visible;
    border-inline-end: none;
  }

  .plan-panel-host[data-layout='stacked'] .plan-tree-panel {
    border-bottom: 1px solid var(--color-border);
  }

  .plan-attention .off-track-banner {
    margin: 0;
  }

  .plan-attention {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-inline-size: 0;
  }

  /* The object opened in place beside the plan: its own column, its own scroll. */
  .plan-view-object {
    flex: 0 0 auto;
    inline-size: min(560px, 45vw);
    min-inline-size: 0;
    max-block-size: 100%;
    overflow-y: auto;
    overflow-x: hidden;
    border-inline-start: 1px solid var(--color-border);
    background-color: var(--color-bg-app);
  }

  .plan-view-object__head {
    display: flex;
    justify-content: flex-end;
    padding: var(--space-2) var(--space-3) 0;
  }

  .plan-view-object__body {
    min-inline-size: 0;
    padding: var(--space-2) var(--space-3) var(--space-4);
  }

  /* A phone has room for one column: the object takes the space the plan leaves (`navigation.adoc#window`). */
  @media (max-width: 767px) {
    .plan-view-object {
      inline-size: 100%;
    }

    .plan-view-layout--with-object .plan-view {
      display: none;
    }

    /* The head folds its tokens and change line behind one disclosure, closed on load. */
    .plan-tabstrip :global(.plan-head-disclosure) {
      display: inline-flex;
      align-self: flex-start;
    }

    .plan-head-details:not(.plan-head-details--open) {
      display: none;
    }

    /* The id chip, PR chip and state line keep one line; the sentence yields with an ellipsis. */
    .plan-view :global(.object-page__state) {
      flex-wrap: nowrap;
      align-items: center;
      min-inline-size: 0;
    }

    .plan-view :global(.object-page__state-sentence) {
      min-inline-size: 0;
      overflow: hidden;
    }

    .plan-state-line {
      flex-wrap: nowrap;
      min-inline-size: 0;
      max-inline-size: 100%;
      overflow: hidden;
    }

    .plan-state-line > :global(*) {
      flex-shrink: 0;
    }

    .plan-state__sentence {
      flex: 0 1 auto;
      min-inline-size: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .plan-id-chip :global(.chip),
    .plan-pr-chip :global(.link--chip) {
      min-block-size: auto;
    }

    .plan-head-links {
      flex-wrap: nowrap;
    }

    .plan-acts {
      flex-wrap: nowrap;
    }
  }
</style>
