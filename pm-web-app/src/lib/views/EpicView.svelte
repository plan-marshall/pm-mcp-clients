<script lang="ts">
  import { onMount, onDestroy } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import { errorCodeOf, missingObjectCodeOf, actFailureText } from '../api/errors';
  import FilterInput from '../components/FilterInput.svelte';
  import Button from '../components/Button.svelte';
  import DecomposeAgainDialog from '../components/DecomposeAgainDialog.svelte';
  import ExternalLink from '../components/ExternalLink.svelte';
  import WorkControlPanel from '../components/WorkControlPanel.svelte';
  import WorkListColumn from '../components/WorkListColumn.svelte';
  import UpLink from '../components/UpLink.svelte';
  import FindingsReviewModal from '../components/FindingsReviewModal.svelte';
  import Chat from '../components/Chat.svelte';
  import { chatStoreFor, releaseChatStoreByKey } from '../chat/registry';
  import { chatActIn, focusedControl, returnFocusAfterChat } from '../chat/focus';
  import { subjectKeyFor } from '../chat/routes';
  import type { ChatStore } from '../chat/store';
  import Chip from '../components/Chip.svelte';
  import SubjectMark from '../components/SubjectMark.svelte';
  import RowLink from '../components/RowLink.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import EpicIntentPanel from '../components/EpicIntentPanel.svelte';
  import Tabs, { type TabItem } from '../components/Tabs.svelte';
  import ObjectPage from '../templates/ObjectPage.svelte';
  import { displayState, stateTone } from '../display';
  import { EPIC_TABS, formatAddress, type EpicTab } from '../routes';
  import { stripControlSequences } from '../utils/outputSafety';
  import {
    apiClient,
    type EpicProcess,
    type EpicResource,
    type EpicWorkRow,
    type ReviewItemAction,
    type ReviewResource,
    type WatchTrigger,
    type TokenFigure,
  } from '../api/client';
  import {
    runtimeStore,
    leaveGoneObject,
    openLensList,
    openPlanView,
    openEpicDecomposition,
    selectObjectTab,
    setChatOpen,
  } from '../stores/runtime';
  import { formatSplit, formatTime } from '../display/format';
  import { buildHaystack, matchesHaystack, tokenize } from '../utils/filterText';
  import { buildChain, upOf } from '../navigation/chain';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import { instructionOpener, proposalsAsSeen } from '../utils/reviewProposal';
  import { refreshesEpicView } from './epicEvents';

  let epicId = $derived($runtimeStore.selectedEpicId || '');
  let lastLoadedEpicId: string | null = null;

  $effect(() => {
    const current = epicId;
    if (current && lastLoadedEpicId !== null && current !== lastLoadedEpicId) {
      lastLoadedEpicId = current;
      epic = null;
      resource = null;
      // A failed read of the epic left behind is a claim about an epic that is no longer on
      // screen: the skeleton of the new epic needs both codes clear, or the old error stands
      // with a busy retry beside it (PLAN-179 L3-1).
      errorCode = null;
      resourceErrorCode = null;
      runtimeStore.update((s) => ({ ...s, currentEpicResource: null, currentEpicTitle: null }));
      review = null;
      reviewOpen = false;
      reviewNotice = '';
      // The question of _Decompose again_ was asked for the epic left behind.
      decomposeOpen = false;
      void loadEpic(true);
    } else if (current && lastLoadedEpicId === null) {
      lastLoadedEpicId = current;
    }
  });

  let epic = $state<EpicProcess | null>(null);
  let resource = $state<EpicResource | null>(null);
  const shownResource = $derived(resource?.epic_id === epicId ? resource : null);
  const shownEpicProcess = $derived(epic?.epic_id === epicId ? epic : null);
  const epicProjectId = $derived(
    shownResource?.project_id ?? shownEpicProcess?.project ?? '',
  );
  /**
   * The project whose work list the column shows. It comes from the epic that loaded and is held
   * across a switch, so a switch inside one project keeps the column — with its scroll and focus —
   * while the next epic loads; an epic of another project replaces it and the column reads that one.
   */
  let listProjectId = $state('');
  /** The epic the retained project belongs to, so another epic's failed reads never keep it. */
  let listProjectFor = $state('');

  // The page owns its subject's chat side column, as the plan page does: hiding it keeps the store
  // running, and the chat act counts the replies that arrived meanwhile.
  const chatTarget = $derived({ kind: 'epic' as const, id: epicId });
  const chatOpen = $derived($runtimeStore.chatOpen ?? false);
  // `$state.raw`: the store is assigned, never mutated through the proxy, and the registry's
  // release compares it by identity — a proxied copy would never match the store it holds.
  let chatStore = $state.raw<ChatStore | null>(null);
  let chatStoreKey = $state('');
  let chatHiddenReplies = $state(0);
  let chatConnected: ChatStore | null = null;

  $effect(() => {
    // The page docks no chat before its own epic read has answered: only then does it know whether
    // the epic has ended, and an ended epic docks no live chat (`chat.adoc#placement`). The gate is
    // the shown epic, not the declaration order of the switch effect above: a late answer of the
    // epic left behind never docks its chat under this one.
    if (!chatShown || shownEpicProcess === null) {
      return;
    }
    const key = subjectKeyFor(chatTarget);
    if (key === chatStoreKey) {
      return;
    }
    // A change of epic leaves no stream and no store behind: the old chat is released first.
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
    if (store === null || !chatShown || store === chatConnected) {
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
    chatStore?.setVisible(chatShown);
    // An epic that ends releases the live chat the page held: the chat about the ended work takes
    // its place in the side column, and the stream the running epic opened no longer serves a
    // visible purpose (`chat.adoc#placement`). A running epic keeps its store while its chat is
    // hidden.
    if (!chatShown && ended && chatStore !== null) {
      // The registry's release disconnects the store itself, so a second disconnect here would
      // close the same stream twice.
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
      chatStoreKey = '';
      chatConnected = null;
    }
  });

  /** The parent Up leads to, from what this view already holds: the epic's project. */
  const storedEpicResource = $derived(
    $runtimeStore.currentEpicResource?.epic_id === epicId
      ? $runtimeStore.currentEpicResource
      : null,
  );
  const upParent = $derived(
    upOf(
      buildChain(
        $runtimeStore.currentRoute,
        {
          epic: shownResource ?? storedEpicResource,
          epicId,
          projectId: epicProjectId || null,
        },
        $t,
      ),
      $runtimeStore.currentRoute,
    ),
  );
  let isLoading = $state(true);
  let errorCode = $state<string | null>(null);
  /** The code of a failed epic-resource read: the page keeps the epic's head and says so. */
  let resourceErrorCode = $state<string | null>(null);
  /** Whether a re-read of the epic's resource runs, so its retry can say so. */
  let resourceLoading = $state(false);

  let unsubscribeEvents: (() => void) | null = null;

  let reviewRegister = $state<'findings' | 'watches'>('findings');
  let review = $state.raw<ReviewResource | null>(null);
  /** The review an act could not read again; as long as it is shown, it may not be how things stand. */
  let notReadAgain = $state.raw<ReviewResource | null>(null);
  let reviewOpen = $state(false);
  /** The reviews an act is under way for; one can run on while another review is opened. */
  let busyReviews = $state.raw<OpenedReview[]>([]);
  const reviewBusy = $derived(busyReviews.some(isShown));
  let reviewNotice = $state('');
  const reviewNotices = $derived(
    [
      reviewNotice,
      review && review === notReadAgain ? $t('control.review.not_read_again') : '',
    ]
      .filter(Boolean)
      .join(' '),
  );


  /** The status line an act of the epic leaves, shown in the page's notice region above the view. */
  let controlNotice = $state('');

  /**
   * The closed row statuses of plans that already ended: the `PlanOutcome` wire values
   * (`merged`, `no_change`, `handed_back`, `returned`, `cancelled`, `abandoned`, `released`,
   * `aborted`) plus the row aliases of the catalogue (`shipped`, `completed`, `done`, `ended`).
   */
  const ENDED_ROW_STATES = new Set([
    'merged',
    'no_change',
    'handed_back',
    'returned',
    'cancelled',
    'abandoned',
    'released',
    'aborted',
    'shipped',
    'completed',
    'done',
    'ended',
  ]);

  /** Whether the tokens line shows its plan-by-plan disclosure. */
  let tokensOpen = $state(false);

  /** The workstreams the operator has folded or unfolded, overriding the resource's own default. */
  let workstreamToggles = $state<Record<string, boolean>>({});

  /** The filter over the workstream plans. */
  let query = $state('');

  /** The normalized query tokens, computed once per keystroke. */
  const queryTokens = $derived(tokenize(query));

  /**
   * Whether the epic stands as a list column: one of its plans is open to its right, which the
   * address carries as an object opened in place (`navigation.adoc#url`).
   */
  const listColumn = $derived($runtimeStore.openObject?.kind === 'plan');

  /**
   * Whether the epic has ended: its tabs stand, none of them opens an act, and its chat act opens
   * the ended work's chat in the control panel instead of docking the live chat. The resource read
   * decides while it has answered; a failed resource read leaves the fresh process state to decide, so a stale
   * running resource never masks an ended process.
   */
  const ended = $derived(
    ((resourceErrorCode === null ? resource?.state : null) ?? epic?.state ?? '') === 'ended',
  );

  /**
   * Whether the epic's chat docks beside the page: the live chat of a running epic, and the chat
   * about the archived record of an ended one (`chat.adoc#placement`). The page owns the chat only
   * where its side column is drawn: in a list column `ObjectPage` draws none.
   */
  const chatColumnShown = $derived(chatOpen && !listColumn);
  /**
   * Whether the docked chat is the live one, whose store the page holds. An ended epic has none:
   * no store connects for it, and an epic that ends while its chat is open releases its stream.
   */
  const chatShown = $derived(chatColumnShown && !ended);

  /**
   * The levels the column window shows (`navigation.adoc#window`): the work list of the epic's
   * project and the epic, which is the object column.
   */
  const columnLevels = $derived.by<Level[]>(() => {
    const epicLevel: Level = {
      key: 'epic',
      kind: 'epic',
      title: stripControlSequences(epic?.title ?? epicId),
      href: formatAddress({ route: 'epic', epicId }) ?? '#',
      state: '',
    };
    if (!listProjectId) {
      return [epicLevel];
    }
    return [
      {
        key: 'work',
        kind: 'project',
        title: $t('overview.running.title'),
        href: formatAddress({ route: 'overview', project: listProjectId }) ?? '#',
        state: '',
        // The work list names its parent in its own head.
        ownUp: true,
      },
      epicLevel,
    ];
  });

  /**
   * The tab the address names, or the default one the address omits.
   *
   * @param value the store's tab, if it carries one
   * @returns the tab this page draws
   */
  function epicTab(value: string | null | undefined): EpicTab {
    return (EPIC_TABS as ReadonlyArray<string>).includes(value ?? '')
      ? (value as EpicTab)
      : 'plans';
  }

  /** The tab this page draws. */
  const activeTab = $derived(epicTab($runtimeStore.objectTab));

  /**
   * @param tab a tab of the epic
   * @returns the id of its panel while that tab is the shown one, and none for the others
   */
  function panelIdOf(tab: EpicTab): string | undefined {
    // Only the shown tab has a panel in the document, so only it may name one: a tab whose
    // `aria-controls` pointed at an absent panel would tell an assistive reader it controls nothing.
    return tab === activeTab ? `epic-panel-${tab}` : undefined;
  }

  /**
   * @param tab a tab of the epic
   * @returns the id of the tab element, which its panel names as `aria-labelledby`
   */
  function tabElementId(tab: EpicTab): string {
    return `epic-tab-${tab}`;
  }

  /** The number of findings that are new since the last review, or `0` where none is. */
  const newFindings = $derived(resource?.findings.new ?? 0);

  // A review or its chat opened while the epic ran closes when the epic ends on an event (or a
  // read reports it): their acts belong to a running epic (`epic-view.adoc#tabs`).
  $effect(() => {
    if (!ended) {
      return;
    }
    reviewOpen = false;
  });

  /** The five tabs of the epic's object column, the `! n` badge while findings are new. */
  const tabItems = $derived<TabItem[]>(
    // The strip is derived from the route model's own tab set, so a tab the address accepts can
    // never be missing here and one here can never be unknown to the address.
    EPIC_TABS.map((tab) => ({
      id: tab,
      label: tabLabel(tab),
      tabId: tabElementId(tab),
      panelId: panelIdOf(tab),
      ...(tab === 'reviews' && newFindings > 0 && !ended
        ? {
            count: newFindings,
            attention: true,
            countLabel: $t('overview.epic.new_findings', { count: newFindings }),
          }
        : {}),
    })),
  );

  /**
   * @param tab a tab of the epic's column
   * @returns its visible label, from the catalogue
   */
  function tabLabel(tab: EpicTab): string {
    switch (tab) {
      case 'plans':
        return $t('overview.epic.tab.plans');
      case 'intent':
        return $t('intent.tab.title');
      case 'landings':
        return $t('overview.epic.landings');
      case 'reviews':
        return $t('overview.epic.tab.reviews');
      case 'events':
        return $t('overview.epic.events');
    }
  }

  /**
   * Writes the chosen tab into the address, by a replace.
   *
   * The tab is not a level: switching it replaces the current entry, so Back leaves the epic
   * rather than walking through its tabs (`navigation.adoc#url`).
   *
   * @param id the tab a person chose
   */
  function selectTab(id: string): void {
    selectObjectTab(epicTab(id));
  }

  /** The tokens line's figure: the sums the resource carries, never a figure of this view's own. */
  function totalLine(figure: TokenFigure | null | undefined): string {
    if (!figure || !figure.measured) {
      return $t('common.tokens.not_measured');
    }
    return formatSplit(figure.total, figure.input, figure.output, figure.floor, $currentLocale);
  }

  /**
   * The workstreams whose rows match the filter; an empty workstream disappears with the rows
   * that gave it its heading.
   */
  const filteredWorkstreams = $derived.by(() => {
    if (!resource) return [];
    if (queryTokens.length === 0) return resource.workstreams;
    return resource.workstreams
      .map((workstream) => ({
        ...workstream,
        rows: workstream.rows.filter((row) =>
          matchesHaystack(queryTokens, workstreamHaystack(workstream, row)),
        ),
      }))
      .filter((workstream) => workstream.rows.length > 0);
  });

  /** How many workstream plans the filter leaves visible. */
  const matchingPlanCount = $derived(
    filteredWorkstreams.reduce((count, workstream) => count + workstream.rows.length, 0),
  );

  /**
   * The fields a workstream plan shows, plus the name of its workstream.
   *
   * @param workstream the workstream the row belongs to
   * @param row the plan row
   * @returns every visible value, for the shared filter
   */
  function workstreamHaystack(workstream: { id: string; name: string }, row: EpicWorkRow): string {
    return buildHaystack([
      workstream.id,
      workstream.name,
      row.plan_id,
      row.title,
      row.status,
      row.wait_reason,
      row.wait_plan_id,
      row.change,
      row.objective,
      ...(row.deliverables ?? []),
      ...(row.surface ?? []),
      ...(row.dependencies ?? []),
      ...(row.overlap_files ?? []),
    ]);
  }

  /** A landing row: a shipped row the runtime served a pull request number for. */
  type LandingRow = EpicWorkRow & { pull_request_number: number };

  /** The epic's landings: the shipped rows that carry a pull request. */
  let landings = $derived(
    resource
      ? resource.workstreams.flatMap((workstream) =>
          workstream.rows.filter(
            (row): row is LandingRow =>
              rowStatusKey(row.status) === 'shipped' && typeof row.pull_request_number === 'number',
          ),
        )
      : [],
  );

  onMount(async () => {
    unsubscribeEvents = apiClient.subscribeEvents((event) => {
      // The closed catalogue's events that move anything the epic's view shows
      // (specification, Event Catalogue); the set is checked against EventName by a unit test.
      if (refreshesEpicView(event)) {
        void loadEpic(false);
      }
    });

    await loadEpic(true);
  });

  onDestroy(() => {
    // A read still in flight belongs to the view that is going away: advancing the generation makes
    // its continuation return before it writes a title or a resource into the store.
    epicLoadGeneration++;
    // An act that ends later asks for the epic once more: that read is not begun at all.
    destroyed = true;
    runtimeStore.update((s) => ({ ...s, currentEpicResource: null, currentEpicTitle: null }));
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
    }
  });

  /** The act that opened the chat, which takes the focus back when the chat is hidden. */
  let chatOpener: HTMLElement | null = null;
  /** The acts of the epic on its own page, among which the chat act is found when the address opened the chat. */
  let ownActs = $state<HTMLElement | null>(null);

  /** Opens the epic's chat in the page's side column. */
  function openEpicChat(): void {
    chatOpener = focusedControl();
    setChatOpen(true);
  }

  /** Hides the epic's chat, replacing the address without `chat`; the focus returns to its act. */
  function hideEpicChat(): void {
    setChatOpen(false);
    void returnFocusAfterChat(chatOpener, () => chatActIn(ownActs));
    chatOpener = null;
  }

  /**
   * The record whose marks are the newest: both carry the epic's mark and its project's, and a
   * read of one can fail while the other answers with a mark that changed.
   */
  let marksFrom = $state<'process' | 'resource'>('process');
  /** The epic's mark and its project's, from the record read last, else from the other. */
  const shownMarks = $derived.by(() => {
    const ofProcess = { mark: epic?.mark, project: epic?.project_mark };
    const ofResource = { mark: shownResource?.mark, project: shownResource?.project_mark };
    const [first, second] = marksFrom === 'resource' ? [ofResource, ofProcess] : [ofProcess, ofResource];
    return {
      mark: first.mark ?? second.mark ?? null,
      project: first.project ?? second.project ?? null,
    };
  });

  /** @param read a finished read of the epic @returns whether the machine no longer has the epic */
  function isGone(read: PromiseSettledResult<unknown>): boolean {
    return (
      read.status === 'rejected' && missingObjectCodeOf(read.reason, 'epic') === 'epic_not_found'
    );
  }

  let epicLoadGeneration = 0;
  /** Whether the view is gone: nothing is read for it then, so no late answer leaves a page. */
  let destroyed = false;
  async function loadEpic(initial = false) {
    if (!epicId || destroyed) return;
    const currentId = epicId;
    const gen = ++epicLoadGeneration;
    if (initial) isLoading = true;
    // The failure of an earlier read of this epic stays on screen until a read answers: a page that
    // blanked its banner, or its error, the moment a retry started would tell the operator the
    // failure is gone while the bar still says the read runs. A change of epic is not that case:
    // the switch branch clears both codes before the new epic's reads begin.
    resourceLoading = true;
    const [process, epicResource] = await Promise.allSettled([
      apiClient.getEpicProcess(currentId),
      apiClient.getEpicResource(currentId),
    ]);
    if (gen !== epicLoadGeneration) return;
    resourceLoading = false;
    if (isGone(process) && isGone(epicResource) && shownEpicProcess) {
      // An epic that is gone while its page shows it leaves the page to its project.
      const projectId = shownResource?.project_id ?? shownEpicProcess.project ?? null;
      leaveGoneObject(
        {
          kind: 'epic',
          id: currentId,
          name: stripControlSequences(shownEpicProcess.title ?? currentId),
        },
        projectId,
      );
      return;
    }
    // The marks come from the record that answered: the process where it did, else the resource.
    if (process.status === 'fulfilled') marksFrom = 'process';
    else if (epicResource.status === 'fulfilled') marksFrom = 'resource';
    if (process.status === 'fulfilled') {
      epic = process.value;
      errorCode = null;
      // The epic's own title, beside the resource its own read writes: a failed resource read then
      // still leaves the crumb with the title it shows as the page's head.
      const title = process.value.title;
      runtimeStore.update((s) => ({
        ...s,
        currentEpicTitle: title ? { epicId: currentId, title } : null,
      }));
    }
    if (epicResource.status === 'fulfilled') {
      resource = epicResource.value;
      runtimeStore.update((s) => ({ ...s, currentEpicResource: epicResource.value }));
      // A read that answers clears the failure of one that was still in flight: the retry the
      // panel names would otherwise stay on offer beside content that is current.
      resourceErrorCode = null;
    } else {
      // A read that failed says so and can be retried: a page that showed the epic's head while
      // its resource stayed null would claim the epic "is still being read" for ever.
      resourceErrorCode = errorCodeOf(epicResource.reason);
      if (initial) {
        resource = null;
      }
    }
    if (!epic) {
      errorCode = missingObjectCodeOf(process.status === 'rejected' ? process.reason : '', 'epic');
    }
    // The work list column follows the project of the epic it loaded; holding it here is what keeps
    // the column mounted while a switch inside the project loads.
    const projectOfEpic =
      epicResource.status === 'fulfilled'
        ? epicResource.value.project_id
        : process.status === 'fulfilled'
          ? (process.value.project ?? '')
          : '';
    if (projectOfEpic) {
      listProjectId = projectOfEpic;
      listProjectFor = currentId;
    } else if (listProjectFor !== currentId) {
      // The reads of another epic established no project: the retained column belongs to the epic
      // left behind, so it goes rather than showing that epic's rows under this one.
      listProjectId = '';
      listProjectFor = '';
    }
    if (gen === epicLoadGeneration) {
      isLoading = false;
    }
  }

  /**
   * Opens a plan from its row: a plain click anywhere on the row, except on a target of its own
   * (the id chip's copy, the pull request), opens the plan's view.
   *
   * @param event the click
   * @param pId the plan the row stands for
   */
  function onPlanRowClick(event: MouseEvent, pId: string): void {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return;
    }
    const target = event.target as HTMLElement | null;
    if (target?.closest('button') !== null) return;
    const anchor = target?.closest('a');
    if (anchor !== null && !anchor.classList.contains('row-link__title')) return;
    event.preventDefault();
    openPlanView(pId);
  }

  /** Whether _Decompose again_ asks for its instruction. */
  let decomposeOpen = $state(false);

  /** _Decompose again_ asks for the instruction first; the decomposition opens with it. */
  function decompose() {
    decomposeOpen = true;
  }

  /** The readable label of a row's status, with the wire value as the last resort. */
  function rowStatus(status: string): string {
    const key = rowStatusKey(status);
    const known = [
      'shipped',
      'staged',
      'running',
      'pausing',
      'paused',
      'waiting',
      'held',
      'handed_back',
      'cancelled',
      'abandoned',
      'ended',
    ];
    return known.includes(key) ? $t(`epic.views.row.${key}`) : status;
  }

  /** What a row waits for, where it waits for anything; the row names the plan, the text does not. */
  function waitLabel(row: EpicWorkRow): string {
    const other = row.wait_plan_id ?? '';
    switch (row.wait_reason) {
      case 'dependency':
        return $t('epic.views.wait.dependency', { other });
      case 'lock':
        return $t('epic.views.wait.lock');
      case 'scope':
        return $t('epic.views.wait.scope');
      case 'overlap':
        return $t('epic.views.wait.overlap', { other });
      case 'unreadable':
        return $t('epic.views.wait.unreadable');
      case 'held':
        return $t('epic.views.wait.held');
      case 'none':
        return '';
      default:
        // An unknown reason is echoed, never dropped: a wait the client cannot name still waits.
        return row.wait_reason
          ? $t('epic.views.wait.other', { reason: row.wait_reason }) : '';
    }
  }

  /**
   * Since when a row waits, in the interface's relative notation.
   *
   * @param at the instant the row began to wait
   * @returns `9 d ago`, `since 11:25`, or nothing where the moment has not begun
   */
  function waitSince(at: string | null | undefined): string {
    if (!at) return '';
    return formatTime(at, 'relative', $currentLocale);
  }

  /** The plan the epic would start next: the first launchable staged row, else one awaiting scope. */
  function nextPlanId(): string {
    if (!resource) return '';
    let scopeWait = '';
    for (const workstream of resource.workstreams) {
      for (const row of workstream.rows) {
        if (row.status !== 'staged') continue;
        if (!row.wait_reason || row.wait_reason === 'none') {
          return row.plan_id;
        }
        if (row.wait_reason === 'scope' && scopeWait === '') {
          scopeWait = row.plan_id;
        }
      }
    }
    return scopeWait;
  }

  /**
   * @returns why no plan can start now, one named row after another, for the disabled Next plan's
   *   reason (`control.epic.next_none`)
   */
  function nextBlockedReasons(): string {
    if (!resource) return '';
    const parts: string[] = [];
    for (const workstream of resource.workstreams) {
      for (const row of workstream.rows) {
        if (ENDED_ROW_STATES.has(rowStatusKey(row.status))) continue;
        const wait = waitLabel(row);
        parts.push(`${row.plan_id} ${wait || rowStatus(row.status)}`);
      }
    }
    return parts.length > 0 ? parts.join('; ') : $t('epic.plans.none');
  }

  /**
   * @returns how many of the epic's plans that are not yet ended fall under an end, by state
   */
  function planStateCounts(): { status: string; count: number }[] {
    if (!resource) return [];
    const counts = new Map<string, number>();
    for (const workstream of resource.workstreams) {
      for (const row of workstream.rows) {
        const key = rowStatusKey(row.status);
        if (!ENDED_ROW_STATES.has(key)) {
          counts.set(key, (counts.get(key) ?? 0) + 1);
        }
      }
    }
    return [...counts.entries()].map(([status, count]) => ({ status, count }));
  }

  /** Whether a workstream shows its rows: the operator's fold wins over the resource's default. */
  function isWorkstreamOpen(workstream: { id: string; open: boolean }): boolean {
    return workstreamToggles[workstream.id] ?? workstream.open;
  }

  function toggleWorkstream(workstream: { id: string; open: boolean }) {
    workstreamToggles = {
      ...workstreamToggles,
      [workstream.id]: !isWorkstreamOpen(workstream),
    };
  }

  /** The statuses a workstream counts, in the order the design writes them. */
  const COUNTED_STATUSES = [
    'shipped',
    'running',
    'pausing',
    'paused',
    'waiting',
    'held',
    'staged',
    'cancelled',
    'abandoned',
  ] as const;

  /** The workstream's plan counts per status, e.g. `1 shipped · 1 running · 1 staged`. */
  function countsText(rows: { status: string }[]): string {
    const parts: string[] = [];
    for (const status of COUNTED_STATUSES) {
      const count = rows.filter((row) => rowStatusKey(row.status) === status).length;
      if (count > 0) {
        parts.push($t(`overview.epic.counts.${status}`, { count }));
      }
    }
    return parts.join(' · ');
  }

  /** The closed status vocabulary's key for a row's wire status. */
  function rowStatusKey(status: string): string {
    // The queue writes the two two-word statuses with a space; the vocabulary keys them with `_`.
    if (status === 'waiting for you') return 'waiting';
    if (status === 'handed back') return 'handed_back';
    // A row the queue reports as `merged` or `completed` has shipped (`epic-view.adoc#layout`).
    if (status === 'merged' || status === 'completed') return 'shipped';
    return status;
  }

  /**
   * The wall time of an event to the second, in the interface's own notation.
   *
   * The wire sends an instant; a value that is already a clock is shown as it arrives.
   */
  function formatEventTime(at: string): string {
    return formatTime(at, 'clock', $currentLocale) || at;
  }

  /**
   * The pull request's address, only where the runtime served an http(s) one: a value another
   * scheme could carry never becomes a link the operator is invited to follow.
   */
  function pullRequestUrl(url: string | null | undefined): string {
    return url && /^https?:\/\//i.test(url) ? url : '';
  }

  function figureLine(figure: TokenFigure): string {
    if (!figure.measured) {
      return $t('common.tokens.not_measured');
    }
    return formatSplit(figure.total, figure.input, figure.output, figure.floor, $currentLocale);
  }

  function unmeasuredLine(count: number): string {
    if (count <= 0) return '';
    return $t('epic.views.not_measured', { count });
  }

  /** A review as an act finds it: the operator may open another one before the act is answered. */
  interface OpenedReview {
    epic: string;
    register: 'findings' | 'watches';
  }

  function openedReview(): OpenedReview {
    return { epic: epicId, register: reviewRegister };
  }

  /** @returns whether the view still stands at this review; only then its answers are shown */
  function isShown(opened: OpenedReview): boolean {
    return opened.epic === epicId && opened.register === reviewRegister;
  }

  async function openReview(register: 'findings' | 'watches') {
    reviewRegister = register;
    reviewNotice = '';
    const opened = openedReview();
    let answer: ReviewResource | null = null;
    let notice = '';
    try {
      answer = await apiClient.getEpicReview(opened.epic, opened.register);
    } catch (err: unknown) {
      notice = $t('control.review.failed', { reason: reasonOf(err) });
    }
    if (!isShown(opened)) return;
    review = answer;
    reviewNotice = notice;
    reviewOpen = true;
  }

  function reasonOf(err: unknown): string {
    return actFailureText(err, $t('error.unknown.fix'));
  }

  /** Why an act on an item was refused, with the item, since the operator may stand at another. */
  function itemRefusal(itemId: string, err: unknown): string {
    return $t('control.review.failed_item', { item: itemId, reason: reasonOf(err) });
  }

  /**
   * Reads the review again after an act that was refused: it may stand in another state meanwhile.
   *
   * @returns whether it was read
   */
  async function readReviewAgain(opened: OpenedReview): Promise<boolean> {
    try {
      const answer = await apiClient.getEpicReview(opened.epic, opened.register);
      if (isShown(opened)) review = answer;
      return true;
    } catch {
      // The review stays as it was read last, and a line says so until it is read or answered again.
      if (isShown(opened)) notReadAgain = review;
      return false;
    }
  }

  /**
   * Runs acts of the review that is shown, and marks it as busy meanwhile.
   *
   * @param run sends the acts to the review it is given
   */
  async function whileBusy(run: (opened: OpenedReview) => Promise<void>) {
    const opened = openedReview();
    busyReviews = [...busyReviews, opened];
    reviewNotice = '';
    try {
      await run(opened);
    } finally {
      busyReviews = busyReviews.filter((busy) => busy !== opened);
    }
  }

  /**
   * Sends one act of the review and shows the review it is answered with.
   *
   * @param act sends the act
   * @param effect what the act does beside the review: whether the epic is read again, and the item
   *     a refusal names
   * @returns whether the act was taken
   */
  async function reviewAct(
    act: (opened: OpenedReview) => Promise<ReviewResource>,
    { reloads = false, itemId = '' }: { reloads?: boolean; itemId?: string } = {},
  ): Promise<boolean> {
    let taken = false;
    await whileBusy(async (opened) => {
      try {
        const answer = await act(opened);
        if (isShown(opened)) review = answer;
        taken = true;
      } catch (err: unknown) {
        if (isShown(opened)) {
          reviewNotice = itemId
            ? itemRefusal(itemId, err)
            : $t('control.review.failed', { reason: reasonOf(err) });
        }
        await readReviewAgain(opened);
      }
      if (taken && reloads) await loadEpic(false).catch(() => {});
    });
    return taken;
  }

  /** Sends one act on an item, for the review it is started in. */
  function itemAct(
    itemId: string,
    action: ReviewItemAction,
    body: Record<string, unknown> = {},
  ): (opened: OpenedReview) => Promise<ReviewResource> {
    return ({ epic, register }) =>
      apiClient.actOnReviewItem(epic, register, itemId, action, body);
  }

  /** Keeps an item; a finding that becomes a watch names what makes it be checked again. */
  async function keepItem(itemId: string, as: 'finding' | 'watch', trigger?: WatchTrigger) {
    const body = trigger ? { as, trigger: { kind: trigger } } : { as };
    await reviewAct(itemAct(itemId, 'keep', body), { reloads: true, itemId });
  }

  /** @returns whether the item was dropped; a refused drop keeps the reason the operator typed */
  function dropItem(itemId: string, reason: string): Promise<boolean> {
    return reviewAct(itemAct(itemId, 'drop', { reason }), { reloads: true, itemId });
  }

  /** @returns whether the planning role was asked for the draft */
  function promoteItem(itemId: string): Promise<boolean> {
    return reviewAct(itemAct(itemId, 'promote'));
  }

  /**
   * Sends the operator's words, after the act that opens the instruction in the state the review stands
   * in. Refused words leave the instruction open; the review read again then says so.
   *
   * @returns whether the words were taken
   */
  function instructItem(itemId: string, text: string): Promise<boolean> {
    const opener = review ? instructionOpener(review) : null;
    return reviewAct(async (opened) => {
      if (opener) await itemAct(itemId, opener)(opened);
      return itemAct(itemId, 'instruct', { text })(opened);
    });
  }

  async function acceptReadBack(itemId: string) {
    await reviewAct(itemAct(itemId, 'accept'), { reloads: true });
  }

  async function discardReadBack(itemId: string) {
    await reviewAct(itemAct(itemId, 'discard'));
  }

  async function stageDraft(itemId: string) {
    await reviewAct(itemAct(itemId, 'stage'), { reloads: true });
  }

  async function leaveDraft(itemId: string) {
    await reviewAct(itemAct(itemId, 'back'));
  }

  /**
   * Accepts the proposal of every undecided item in one act, each as it is shown. Where one changed
   * since, the runtime accepts nothing; the review is read again either way.
   *
   * @returns how many proposals were sent and how many of their items stay open, or `null` where
   *     nothing was accepted
   */
  async function acceptRemaining(): Promise<{ sent: number; leftOpen: number } | null> {
    const items = review ? proposalsAsSeen(review) : [];
    let taken: { sent: number; leftOpen: number } | null = null;
    let failure: unknown = null;
    await whileBusy(async (opened) => {
      try {
        const answer = await apiClient.acceptRemainingProposals(
          opened.epic,
          opened.register,
          items,
        );
        taken = { sent: items.length, leftOpen: answer.left_open.length };
      } catch (err: unknown) {
        failure = err;
      }
      const isReadAgain = await readReviewAgain(opened);
      if (failure && isShown(opened)) {
        reviewNotice =
          errorCodeOf(failure) === 'conflict' && isReadAgain
            ? $t('control.review.remaining_conflict')
            : $t('control.review.failed', { reason: reasonOf(failure) });
      }
      if (taken) await loadEpic(false).catch(() => {});
    });
    return taken;
  }

  async function commitReview() {
    const opened = openedReview();
    const taken = await reviewAct(({ epic, register }) => apiClient.finishReview(epic, register), {
      reloads: true,
    });
    if (taken && isShown(opened)) reviewOpen = false;
  }

  /**
   * Reads the review again after a proposal accepted in its chat changed an item, so the item shows
   * its new disposition or text at once.
   */
  async function reviewChangedInChat() {
    await readReviewAgain(openedReview());
    await loadEpic(false).catch(() => {});
  }
</script>

{#snippet epicChatSide()}
  {#if ended}
    <!-- Ended work's chat stands beside it like any other: the archived record is read-only, the
         chat acts, and its one proposal is the follow-up plan (`chat.adoc#everywhere`,
         `#proposals`). -->
    <Chat
      subject={{ kind: 'epic' as const, id: epicId, title: epic?.title ?? epicId }}
      project={epicProjectId || null}
      followUpProject={epicProjectId || null}
      scope="archive"
      archive={true}
      turnId={$runtimeStore.chatTurn}
      hideAct={false}
      onfollowupopened={() => void loadEpic(false)}
      onhide={hideEpicChat}
    />
  {:else if chatStore}
    <Chat
      subject={{ kind: 'epic' as const, id: epicId, title: epic?.title ?? epicId }}
      project={epicProjectId || null}
      scope="epic"
      store={chatStore}
      turnId={$runtimeStore.chatTurn}
      hideAct={false}
      onhide={hideEpicChat}
    />
  {/if}
{/snippet}

{#snippet workColumn()}
  <WorkListColumn projectId={listProjectId} currentEpicId={epicId} />
{/snippet}

{#snippet epicUp()}
  <!-- Up in the head of the epic's column where the window shows it alone (`navigation.adoc#up`);
       the work list carries its own. -->
  {#if upParent?.kind && upParent.address}
    <div class="epic-view__up" data-testid="epic-view-up">
      <UpLink kind={upParent.kind} title={upParent.title} address={upParent.address} />
    </div>
  {/if}
{/snippet}

{#snippet epicObject()}
  {#if isLoading && epic === null && errorCode === null}
    <div class="epic-view__loading" data-testid="epic-loading">
      <Skeleton shape="card" rows={3} label={$t('epic.view.loading')} />
    </div>
  {:else if errorCode !== null}
    <div class="epic-view__error" data-testid="epic-error">
      <ErrorState
        code={errorCode}
        params={{ project_id: listProjectId || '…' }}
        actionLabel={errorCode === 'epic_not_found'
          ? $t('overview.running.title')
          : $t('common.action.retry')}
        busy={resourceLoading}
        onAct={() => (errorCode === 'epic_not_found' ? openLensList() : void loadEpic(false))}
        titleLevel={2}
        announce={epic !== null}
      />
    </div>
  {:else if epic}
    <ObjectPage
      compact={listColumn}
      inColumn={!listColumn}
      notice={resourceErrorCode !== null || controlNotice !== ''}
    >
      <!-- The head names the epic: its mark replaces the kind icon, hidden beside the title
           below it, and the kind's word stays as it stood. -->
      <span slot="kind"
        ><SubjectMark
          kind="epic"
          mark={shownMarks.mark}
          projectMark={shownMarks.project}
          size={24}
          decorative
          wordHidden={false}
        /></span
      >
      <span slot="title" data-testid="epic-title">{epic.title}</span>
      <span slot="id">{epic.epic_id}</span>

      <div slot="state" class="epic-state" data-testid="epic-state-line">
        <span data-testid="epic-state">
          <StatusLabel
            tone={stateTone(resource?.state ?? epic.state)}
            label={displayState('epic', resource?.state ?? epic.state, $t)}
          />
        </span>
        {#if epic.review_ready}
          <span class="epic-state__word" data-testid="review-ready-badge">
            {$t('epic.review.ready')}
          </span>
        {/if}
        {#if resource}
          <span class="epic-state__word" data-testid="epic-mode">
            {$t('epic.views.mode', {
              mode: resource.auto_start ? $t('epic.views.mode_on') : $t('epic.views.mode_off'),
            })}
          </span>
          <span class="epic-state__word" data-testid="epic-scope">
            {$t('overview.epic.at_once', {
              running: resource.running ?? '?',
              scope: resource.scope,
            })}
          </span>
          {#if resource.state === 'ended' && resource.terminal_reason}
            <span class="epic-state__word" data-testid="epic-end">
              {$t('overview.ended.epic_end', { end: resource.terminal_reason })}
            </span>
          {/if}
          {#if resourceErrorCode === null && nextPlanId()}
            <span class="epic-state__word" data-testid="epic-next-plan">
              {$t('epic.views.next_plan', { plan: nextPlanId() })}
            </span>
          {/if}
        {/if}
      </div>

      <div slot="primary" class="epic-acts" bind:this={ownActs}>
        <WorkControlPanel
          subjectId={epic.epic_id}
          subjectKind="epic"
          projectId={resource?.project_id ?? epic.project}
          ended={ended}
          scope={resource?.scope ?? 0}
          scopeKnown={resource !== null && resourceErrorCode === null}
          resourceFailed={resourceErrorCode !== null}
          running={resource?.running ?? null}
          planStateCounts={resourceErrorCode === null ? planStateCounts() : []}
          nextPlan={resourceErrorCode === null ? nextPlanId() : ''}
          nextBlockedReason={resourceErrorCode === null && nextPlanId() === ''
            ? nextBlockedReasons()
            : ''}
          autoStart={resource?.auto_start ?? null}
          epicTitle={epic.title}
          epicMark={shownMarks.mark}
          overlapMaxFiles={resource?.overlap_max_files ?? null}
          onReview={(register) => void openReview(register)}
          onDecompose={decompose}
          onChat={listColumn ? null : openEpicChat}
          chatCount={listColumn ? 0 : chatHiddenReplies}
          onNoticeChange={(message) => (controlNotice = message)}
          onChanged={() => void loadEpic(false)}
        />
      </div>

      <div slot="tabs" class="epic-tabstrip">
        {#if resource}
          <div class="epic-tokens" data-testid="epic-tokens">
            <span class="tokens-label">{$t('overview.epic.tokens')}:</span>
            <span class="tokens-value mono">{totalLine(resource.tokens.total)}</span>
            {#if resource.tokens.total.not_measured_tasks > 0}
              <span class="tokens-unmeasured" data-testid="epic-tokens-unmeasured">
                {unmeasuredLine(resource.tokens.total.not_measured_tasks)}
              </span>
            {/if}
            {#if resource.tokens.plans.length > 0 || resource.tokens.own.measured}
              <Button
                variant="secondary"
                size="sm"
                aria-expanded={tokensOpen}
                data-testid="epic-tokens-disclosure"
                data-advisory={$t('epic.views.tokens_detail.title')}
                onclick={() => (tokensOpen = !tokensOpen)}
              >
                {$t('overview.epic.tokens_detail')}
              </Button>
            {/if}
          </div>
          {#if tokensOpen}
            <dl class="token-facts" data-testid="epic-token-breakdown">
              <dt>{$t('epic.views.tokens_own')}</dt>
              <dd data-testid="epic-own-tokens">{figureLine(resource.tokens.own)}</dd>
              {#each resource.tokens.plans as plan (plan.plan_id)}
                <dt class="mono">{plan.plan_id}</dt>
                <dd data-testid={`epic-plan-tokens-${plan.plan_id}`}>{figureLine(plan.figure)}</dd>
              {/each}
            </dl>
          {/if}
          <Tabs tabs={tabItems} active={activeTab} label={$t('epic.views.tabs')} onSelect={selectTab} />
        {/if}
      </div>

      {#if resource}
        {#if activeTab === 'plans'}
          <div
            id="epic-panel-plans"
            role="tabpanel"
            aria-labelledby={tabElementId('plans')}
            data-testid="epic-panel-plans"
          >
            {@render plans(true)}
          </div>
        {:else if activeTab === 'intent'}
          <div
            id="epic-panel-intent"
            role="tabpanel"
            aria-labelledby={tabElementId('intent')}
            data-testid="epic-panel-intent"
          >
            <section class="epic-facts" data-testid="epic-intent-sources">
              <h2 class="section-title">{$t('overview.epic.sources')}</h2>
              {#if resource.sources.length > 0}
                <ul class="fact-list list-rows">
                  {#each resource.sources as source}
                    <li class="list-row">{source}</li>
                  {/each}
                </ul>
              {:else}
                <p class="text-muted" data-testid="epic-sources-empty">
                  {$t('epic.views.no_sources')}
                </p>
              {/if}
            </section>
            {#key epicId}
              <EpicIntentPanel {epicId} />
            {/key}
          </div>
        {:else if activeTab === 'landings'}
          <div
            id="epic-panel-landings"
            role="tabpanel"
            aria-labelledby={tabElementId('landings')}
            data-testid="epic-panel-landings"
          >
            <p data-testid="epic-landing-count">
              {$t('epic.views.landing_count', { count: landings.length })}
            </p>
            {#if landings.length > 0}
              <ul class="landing-list list-rows">
                {#each landings as landing (landing.plan_id)}
                  <li class="landing-item list-row" data-testid={`epic-landing-${landing.plan_id}`}>
                    <span class="landing-item__plan mono">{landing.plan_id}</span>
                    {#if pullRequestUrl(landing.pull_request_url)}
                      <span class="landing-item__pr">
                        <ExternalLink
                          href={pullRequestUrl(landing.pull_request_url)}
                          label={$t('epic.views.pr', { number: landing.pull_request_number })}
                        />
                      </span>
                    {:else}
                      <span class="landing-item__pr mono">
                        {$t('epic.views.pr', { number: landing.pull_request_number })}
                      </span>
                    {/if}
                  </li>
                {/each}
              </ul>
            {:else}
              <p class="text-muted" data-testid="epic-landings-empty">
                {$t('epic.views.no_landings')}
              </p>
            {/if}
            {#if epic.alongside_landings && epic.alongside_landings.length > 0}
              <section class="epic-facts" data-testid="epic-alongside">
                <h2 class="section-title">{$t('epic.views.alongside')}</h2>
                <div class="alongside-list">
                  {#each epic.alongside_landings as landing}
                    <div class="alongside-item mono" data-testid="alongside-item">{landing}</div>
                  {/each}
                </div>
              </section>
            {/if}
            <p class="text-muted" data-testid="epic-analysis-missing">
              {$t('epic.views.analysis_missing')}
            </p>
          </div>
        {:else if activeTab === 'reviews'}
          <div
            id="epic-panel-reviews"
            role="tabpanel"
            aria-labelledby={tabElementId('reviews')}
            data-testid="epic-panel-reviews"
          >
            <section class="epic-registers" data-testid="epic-registers">
              <div class="register" data-testid="epic-findings">
                <h2 class="section-title">{$t('overview.epic.findings')}</h2>
                <p class="register__counts">
                  {$t('overview.epic.findings_counts', {
                    new: resource.findings.new,
                    open: resource.findings.open,
                    kept: resource.findings.kept,
                  })}
                </p>
                {#if resource.state !== 'ended'}
                  <Button
                    variant="secondary"
                    data-testid="open-findings-review"
                    data-advisory={$t('epic.views.review_open.title')}
                    onclick={() => void openReview('findings')}
                  >
                    {$t('epic.views.review_open')}
                  </Button>
                {/if}
              </div>
              <div class="register" data-testid="epic-watches">
                <h2 class="section-title">{$t('overview.epic.watches')}</h2>
                <p class="register__counts">
                  {$t('overview.epic.watches_counts', {
                    open: resource.watches.open,
                    kept: resource.watches.kept,
                  })}
                </p>
                {#if resource.state !== 'ended'}
                  <Button
                    variant="secondary"
                    data-testid="open-watches-review"
                    data-advisory={$t('epic.views.review_watches.title')}
                    onclick={() => void openReview('watches')}
                  >
                    {$t('epic.views.review_open')}
                  </Button>
                {/if}
              </div>
            </section>
          </div>
        {:else}
          <div
            id="epic-panel-events"
            role="tabpanel"
            aria-labelledby={tabElementId('events')}
            data-testid="epic-panel-events"
          >
            <section class="epic-events" data-testid="epic-events">
              <h2 class="section-title">{$t('overview.epic.events')}</h2>
              {#if resource.events.length > 0}
                <ol class="event-list list-rows">
                  {#each resource.events as event}
                    <li class="event-item list-row">
                      <span class="event-time mono">{formatEventTime(event.at)}</span>
                      <span class="event-text">{event.text}</span>
                    </li>
                  {/each}
                </ol>
              {:else}
                <p class="text-muted" data-testid="epic-events-empty">{$t('epic.views.no_events')}</p>
              {/if}
            </section>
          </div>
        {/if}
      {/if}

      <svelte:fragment slot="notice">
        {#if controlNotice !== ''}
          <p class="epic-view__notice" data-testid="control-notice" role="status">{controlNotice}</p>
        {/if}
        {#if resourceErrorCode !== null && resource !== null}
          <p class="epic-view__stale" data-testid="epic-resource-stale" role="status">
            <span>{$t('epic.views.read_failed')}</span>
            <Button
              variant="ghost"
              size="sm"
              loading={resourceLoading}
              data-testid="epic-resource-retry"
              onclick={() => void loadEpic(false)}
            >
              {$t('common.action.retry')}
            </Button>
          </p>
        {:else if resourceErrorCode !== null}
          <div class="epic-view__resource-error" data-testid="epic-resource-error">
            <ErrorState
              code={resourceErrorCode}
              actionLabel={$t('common.action.retry')}
              onAct={() => loadEpic(true)}
              titleLevel={2}
              announce={true}
            />
          </div>
        {/if}
      </svelte:fragment>
    </ObjectPage>

    {#if listColumn && resource}
      <div class="epic-list-column" data-testid="epic-list-column">
        {@render plans(false)}
      </div>
    {/if}
  {/if}
{/snippet}

<div class="epic-view-layout" data-testid="epic-view-layout">
  <div class="epic-view" data-testid="epic-view">
    <TriagePage
      levels={columnLevels}
      label={$t('overview.running.title')}
      column={workColumn}
      object={epicObject}
      up={epicUp}
      side={epicChatSide}
      sideOpen={chatColumnShown && epic !== null && errorCode === null}
      onHideSide={hideEpicChat}
    />
  </div>
</div>

{#snippet plans(withTitle: boolean)}
  <section class="plans-section" data-testid="epic-workstreams">
    {#if withTitle}
      <h2 class="section-title">{$t('epic.views.workstreams')}</h2>
    {/if}
    {#if resource && resource.workstreams.length > 0}
      <FilterInput
        value={query}
        label={$t('common.filter.label', { what: $t('epic.views.workstreams') })}
        placeholder={$t('common.filter.placeholder')}
        resultCount={matchingPlanCount}
        onchange={(value) => (query = value)}
      />
    {/if}
    {#if filteredWorkstreams.length === 0}
      <p class="text-muted" data-testid="epic-filter-empty">{$t('common.filter.empty')}</p>
    {/if}
    {#each filteredWorkstreams as workstream (workstream.id)}
      <div class="workstream" data-testid={`workstream-${workstream.id}`}>
        <h3 class="workstream__title">
          <Button
            variant="ghost"
            size="sm"
            aria-expanded={isWorkstreamOpen(workstream)}
            data-testid={`workstream-toggle-${workstream.id}`}
            data-advisory={$t('epic.views.toggle_workstream.title')}
            onclick={() => toggleWorkstream(workstream)}
          >
            <span class="workstream__marker" aria-hidden="true">
              {isWorkstreamOpen(workstream) ? '▾' : '▸'}
            </span>
            <span class="workstream__id mono">{workstream.id}</span>
            <span class="workstream__name">{workstream.name}</span>
          </Button>
          <span class="workstream__counts" data-testid={`workstream-counts-${workstream.id}`}>
            {countsText(workstream.rows)}
          </span>
        </h3>
        {#if queryTokens.length > 0 || isWorkstreamOpen(workstream)}
          <div class="workstream__rows list-rows">
            {#each workstream.rows as row (row.plan_id)}
              <!-- The row every list has (components-tags.adoc, One Fixed Place): the title opens the
                   plan, the id, the pull request and the state follow it, the state last, and what
                   the plan waits for stands on the line below the name. -->
              {#snippet waitLine()}
                <span class="workstream__wait" data-testid={`wait-${row.plan_id}`}>
                  <span>{waitLabel(row)}</span>
                  {#if row.wait_since && waitSince(row.wait_since)}
                    <span class="workstream__sep" aria-hidden="true">·</span>
                    <time
                      class="workstream__since"
                      datetime={row.wait_since}
                      data-testid={`wait-since-${row.plan_id}`}>{waitSince(row.wait_since)}</time
                    >
                  {/if}
                </span>
              {/snippet}
              <!-- svelte-ignore a11y_click_events_have_key_events a11y_no_static_element_interactions -->
              <div
                class="workstream__row"
                role="presentation"
                data-testid={`epic-row-${row.plan_id}`}
                data-advisory={$t('epic.views.open_plan.title')}
                onclick={(event) => onPlanRowClick(event, row.plan_id)}
              >
                <RowLink
                  href={`/plans/${row.plan_id}`}
                  title={row.title}
                  detail={waitLabel(row) ? waitLine : undefined}
                >
                  {#snippet tags()}
                    {#if row.title !== row.plan_id}
                      <span
                        class="workstream__row__chip"
                        data-testid={`epic-plan-chip-${row.plan_id}`}
                        ><Chip value={row.plan_id} /></span
                      >
                    {/if}
                    {#if row.pull_request_number}
                      <!-- A row shows its pull request whatever its state; only a shipped row is a landing. -->
                      {#if pullRequestUrl(row.pull_request_url)}
                        <ExternalLink
                          href={pullRequestUrl(row.pull_request_url)}
                          label={$t('epic.views.pr', { number: row.pull_request_number })}
                          chip
                          testid={`epic-pr-${row.plan_id}`}
                        />
                      {:else}
                        <span class="pr-link mono" data-testid={`epic-pr-${row.plan_id}`}>
                          {$t('epic.views.pr', { number: row.pull_request_number })}
                        </span>
                      {/if}
                    {/if}
                    <span data-testid={`epic-plan-status-${row.plan_id}`}>
                      <StatusLabel
                        tone={stateTone(rowStatusKey(row.status))}
                        label={rowStatus(row.status)}
                        fixed
                      />
                    </span>
                  {/snippet}
                </RowLink>
              </div>
            {/each}
          </div>
        {/if}
      </div>
    {/each}
  </section>
{/snippet}

<FindingsReviewModal
  {epicId}
  project={epicProjectId || undefined}
  register={reviewRegister}
  {review}
  open={reviewOpen}
  busy={reviewBusy}
  notice={reviewNotices}
  onKeep={keepItem}
  onDrop={dropItem}
  onPromote={promoteItem}
  onInstruct={instructItem}
  onAcceptReadBack={acceptReadBack}
  onDiscardReadBack={discardReadBack}
  onStagePlan={stageDraft}
  onBack={leaveDraft}
  onAcceptRemaining={acceptRemaining}
  onCommit={commitReview}
  onChatApplied={() => void reviewChangedInChat()}
  onClose={() => (reviewOpen = false)}
/>

{#if decomposeOpen}
  <DecomposeAgainDialog
    {epicId}
    projectId={resource?.project_id ?? epic?.project ?? ''}
    onClose={() => (decomposeOpen = false)}
  />
{/if}

<style>
  /*
   * The view fills the content area of the frame and hands its height to the column engine, whose
   * columns scroll on their own.
   */
  .epic-view-layout {
    display: flex;
    flex-direction: row;
    align-items: stretch;
    flex: 1 1 0;
    inline-size: 100%;
    min-inline-size: 0;
    min-block-size: 0;
  }

  .epic-view {
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
    display: flex;
    flex-direction: column;
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .epic-view__loading,
  .epic-view__error,
  .epic-view__resource-error {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: var(--space-8);
    gap: var(--space-4);
  }

  .epic-view__notice {
    margin: 0;
    padding: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .epic-view__stale {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .epic-state {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .epic-state__word {
    color: var(--color-text-secondary);
  }

  .epic-acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  .epic-acts :global(.work-control) {
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  /* The list column's own body, under the compact head (`epic-view.adoc#tabs`). Its inset comes
     from the engine's column once the column chain renders it; until then it keeps the page's. */
  .epic-list-column {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    padding: var(--space-4) var(--space-6);
    min-inline-size: 0;
  }

  /* The tokens line and the tabs share the region between the head and the body (D6-1). */
  .epic-tabstrip {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-inline-size: 0;
  }

  .epic-tokens {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
    display: flex;
    gap: var(--space-2);
    flex-wrap: wrap;
    align-items: baseline;
  }

  .tokens-label {
    color: var(--color-text-muted);
  }

  .tokens-value {
    font-weight: 500;
  }

  .tokens-unmeasured {
    color: var(--color-text-muted);
  }

  .token-facts {
    display: grid;
    grid-template-columns: minmax(8rem, max-content) 1fr;
    gap: var(--space-1) var(--space-3);
    margin: 0;
    font-size: var(--text-sm);
  }

  .plans-section,
  .epic-facts,
  .epic-events {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  /* The plans measure the column they stand in: the object page's body, or the narrow list column
     beside an open plan. The compact row below asks this container, never the window. */
  .plans-section {
    container-type: inline-size;
    container-name: epic-plans;
  }

  .section-title {
    font-size: var(--text-base);
    font-weight: 600;
    margin: 0;
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .workstream {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .workstream__title {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    flex-wrap: wrap;
    min-inline-size: 0;
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .workstream__marker {
    width: 1ch;
    color: var(--color-text-muted);
  }

  .workstream__id {
    color: var(--color-text-muted);
  }

  .workstream__name {
    font-weight: 600;
    /* The toggle is a shared `Button` (`nowrap` for its own labels): a workstream name may be long,
       so it wraps and breaks inside the column instead of overflowing it at phone width. */
    white-space: normal;
    overflow-wrap: anywhere;
  }

  .workstream__counts {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .workstream__rows {
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  /* The row that ends a workstream's card: the card's edge follows it, so it draws no rule. */
  .workstream__rows > :last-child :global(.row-link) {
    border-block-end: 0;
  }

  /* Why the plan waits is the row's line below the name. It wraps there instead of being cut: a
     touch screen has no hover that could reach a text cut off with an ellipsis. */
  .workstream__row :global(.row-link__detail) {
    overflow: visible;
    text-overflow: clip;
    white-space: normal;
  }

  .workstream__wait {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    overflow-wrap: anywhere;
  }

  .workstream__since {
    color: var(--color-text-secondary);
  }

  .workstream__sep {
    color: var(--color-text-muted);
  }

  .pr-link {
    color: var(--color-brand);
    font-size: var(--text-xs);
  }

  .landing-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
    font-size: var(--text-sm);
  }

  .landing-item {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .landing-item__pr {
    color: var(--color-brand);
    font-size: var(--text-xs);
  }

  .fact-list {
    margin: 0;
    padding-left: var(--space-4);
    font-size: var(--text-sm);
  }

  .fact-list li {
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .epic-registers {
    display: flex;
    flex-direction: row;
    flex-wrap: wrap;
    gap: var(--space-4);
  }

  .register {
    flex: 1 1 16rem;
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .register__counts {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .event-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .event-item {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
  }

  .event-time {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .alongside-list {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .alongside-item {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-sm, 4px);
    font-size: var(--text-xs);
  }

  /* The compact workstream. It follows the width of the column the plans stand in, so the list
     column beside an open plan gets it inside a wide window as a phone does. Its rows are placed
     by `RowLink`, at every width. */
  @container epic-plans (max-width: 480px) {
    .workstream {
      padding: var(--space-2);
    }
  }

  @media (max-width: 480px) {
    .epic-registers {
      flex-direction: column;
    }

    .register {
      flex: 1 1 auto;
    }

    .token-facts {
      grid-template-columns: 1fr;
    }

    .event-item {
      flex-direction: column;
      align-items: flex-start;
    }
  }
</style>
