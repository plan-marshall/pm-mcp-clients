<script lang="ts">
  import { onMount, onDestroy, untrack } from 'svelte';
  import { hasMessage, t } from '../i18n';
  import Button from '../components/Button.svelte';
  import Dialog from '../components/Dialog.svelte';
  import Compose from '../components/Compose.svelte';
  import VoiceInput from '../components/VoiceInput.svelte';
  import StatusLabel from '../components/StatusLabel.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import EmptyState from '../components/EmptyState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import Chat from '../components/Chat.svelte';
  import WordsGone from '../components/WordsGone.svelte';
  import WizardPage from '../templates/WizardPage.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import { watchApplied } from '../chat/appliedWatch';
  import { returnFocusAfterChat } from '../chat/focus';
  import { chatStoreFor, releaseChatStore } from '../chat/registry';
  import type { ChatStore } from '../chat/store';
  import type { ChatTarget } from '../chat/types';
  import { agreedCutStands, createCutOrder } from '../display/cutFreshness';
  import {
    checkReason,
    failingChecks,
    isDroppedPlan,
    isLockedPlan,
    unplacedChecks,
  } from '../display/decompositionPlans';
  import { whatFollowsTheCommit, type WhatFollows } from '../display/decompositionThen';
  import { errorCodeOf, missingObjectCodeOf } from '../api/errors';
  import {
    apiClient,
    type DecompositionCommitResult,
    type DecompositionInstructRequest,
    type EpicDecomposition,
    type EpicResource,
    type StagedPlanRecord,
  } from '../api/client';
  import {
    runtimeStore,
    navigateTo,
    openAddress,
    openLensList,
    setChatOpen,
  } from '../stores/runtime';
  import {
    changedPlan,
    cutChanged,
    cutLine,
    planOf,
    workstreamOfPlan,
    type ChangedPlan,
  } from './decompositionDiff';
  import { uniqueId } from '../utils/uniqueId';

  let epicId = $derived($runtimeStore.selectedEpicId || '');
  /**
   * The epic's project, resolved from the epic itself — never the selection (a remembered place or
   * the lens may name another project) and never a literal.
   */
  let projectId = $state('');
  let projectResolvedFor = '';
  /** The read that owns the view's state: an answer from an earlier epic is dropped. */
  let loadGeneration = 0;

  let cut = $state<EpicDecomposition | null>(null);
  let isLoading = $state(true);
  let errorMessage = $state<string | null>(null);
  /** The code of a failed cut read, which replaces the cut with the error pattern. */
  let loadError = $state<string | null>(null);
  /**
   * The code of a read that failed while a draft was shown: the draft and its chat stay, and the
   * failure stands above them with the act that reads again.
   */
  let readError = $state<string | null>(null);
  /**
   * Whether an _Agree_ committed nothing because its check did not become the draft the page shows
   * (the draft changed meanwhile); the page says so until the draft is agreed or the epic changes.
   */
  let agreeChanged = $state(false);
  /**
   * The order of the answers that bring a cut, reads and acts alike: an instruction and a check
   * keep the revision, so the revision alone does not say which of two answers is the later one.
   */
  const cutOrder = createCutOrder();
  let busy = $state(false);
  /**
   * The act generation: a switch starts a new one, and an answer of the previous epic clears the
   * busy flag only if the generation it started in still owns the view.
   */
  let actionGeneration = 0;
  let committed = $state<DecompositionCommitResult | null>(null);
  /** What follows the commit, as the epic's mode read after it decides; `null` where unread. */
  let then = $state<WhatFollows | null>(null);

  let instructOpen = $state(false);
  let instructAction = $state<'edit' | 'add' | 'rewrite'>('edit');
  let instructPlanId = $state<string | null>(null);
  let instruction = $state('');
  /** The code of a failed instruct submit, drawn inside the dialog the person is still in. */
  let dialogError = $state('');
  /**
   * Counts the questions the instruct dialog asked: an answer belongs to the question that sent
   * its instruction, and closes or fails no other one.
   */
  let instructAsked = $state(0);
  /**
   * The question whose instruction is under way, or `null`: the page's `busy` covers every act,
   * while only the dialog that sent the request holds its words still.
   */
  let instructSent = $state<number | null>(null);
  /** Whether the open dialog is the one whose instruction is under way. */
  let sending = $derived(instructOpen && instructSent === instructAsked);
  /**
   * The words of instructions whose dialog was not open when they were refused or heard, each
   * with the dialog they belong to: they stand again the next time that dialog is opened. Every
   * refusal adds its own words; a later refusal never replaces the words waiting before.
   */
  let pendingWords = $state<InstructedWords[]>([]);
  /** The waiting words whose plan a later draft no longer has: no dialog gives them back. */
  let goneWords = $derived(
    pendingWords.filter(
      (one) => one.planId !== null && cut !== null && planOf(cut, one.planId) === null,
    ),
  );
  /** The text a dictation heard while the open dialog sends holds for its field. */
  let lateWords = $state('');
  /** The instruction whose request is on its way, which owns the text dictated meanwhile. */
  let sentInstruct = $state<InstructedWords | null>(null);
  /** The guard of the dialog's leaving: it asks while words are typed, waiting or not sent. */
  let instructGuard = $state<UnsavedChangesGuard>();
  /**
   * The read-back of an instruction: the cut before and after it, the plan it was about (`null`
   * for one about the whole draft), captured with the answer because the dialog's own plan changes
   * with the next _Edit_, `sent`, the mark its request took in the order of the cuts, and the
   * dialog's action and words, which _Instruct again_ opens again.
   */
  let readBack = $state<{
    before: EpicDecomposition;
    after: EpicDecomposition;
    planId: string | null;
    sent: number;
    action: InstructedWords['action'];
    words: string;
  } | null>(null);
  /** The id of the hint that says the change stays, which the closing act is described by. */
  const closeHintId = uniqueId('read-back-hint');

  /**
   * Whether the cut is committed: here, or before it was read (on another device, before a reload).
   * A committed cut is no draft and has no chat.
   */
  let cutCommitted = $derived(committed !== null || cut?.status === 'commit');

  /**
   * The chat about the draft stands in the page's side column while the address says `chat=open`
   * and a draft is shown that can still change (`chat.adoc#placement`).
   */
  let chatShown = $derived(
    ($runtimeStore.chatOpen ?? false) && cut !== null && loadError === null && !cutCommitted,
  );
  /** The act that opened the chat, which takes the focus back when the chat is hidden. */
  let chatOpener: HTMLElement | null = null;

  /**
   * The store of the draft's chat. The page holds it from the chat's first open, not the `Chat`
   * component (`chat.adoc#placement`): a hidden chat keeps its stream, and a proposal that is
   * applied while it is hidden is still told to the page, which reads the draft and its checks.
   */
  let chatStore = $state.raw<ChatStore | null>(null);
  let chatStoreTarget: ChatTarget | null = null;
  let endChatWatch: (() => void) | null = null;

  /** Holds, connects and watches the store of this epic's draft chat. */
  function holdChatStore(): void {
    if (chatStore !== null || !epicId) return;
    const target: ChatTarget = { kind: 'decomposition', id: epicId };
    const store = chatStoreFor(target);
    chatStoreTarget = target;
    chatStore = store;
    endChatWatch = watchApplied(store, () => void load(false));
    void store.connect({ turnId: $runtimeStore.chatTurn });
  }

  /** Releases the store of the draft's chat, with its stream and its watch. */
  function releaseChat(): void {
    endChatWatch?.();
    endChatWatch = null;
    if (chatStore !== null && chatStoreTarget !== null) {
      releaseChatStore(chatStoreTarget, chatStore);
    }
    chatStore = null;
    chatStoreTarget = null;
  }

  $effect(() => {
    if (chatShown) untrack(holdChatStore);
  });
  $effect(() => {
    chatStore?.setVisible(chatShown);
  });
  /** The replies that arrived while the chat was hidden, which the act that opens it counts. */
  let chatHiddenReplies = $state(0);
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
  // A committed cut is no draft: its chat goes, also when it was hidden.
  $effect(() => {
    if (cutCommitted) untrack(releaseChat);
  });

  /** Opens the chat about the draft, replacing the address. */
  function openChat(event: Event): void {
    chatOpener = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    setChatOpen(true);
  }

  /** The page's element, in which the chat act is found when the address opened the chat. */
  let pageElement = $state<HTMLElement | null>(null);

  /** Hides the chat, replacing the address without `chat`; the focus returns to its act. */
  function hideChat(): void {
    setChatOpen(false);
    void returnFocusAfterChat(
      chatOpener,
      () => pageElement?.querySelector<HTMLElement>('[data-act="chat"]') ?? null,
    );
    chatOpener = null;
  }

  /** Whether the page was left: a late answer then reads nothing. */
  let destroyed = false;
  let unsubscribeEvents: (() => void) | null = null;
  let loadedFor = '';
  /** The epic whose title this view has read, so a failed or superseded read is retried. */
  let titleResolvedFor = '';

  onMount(() => {
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      if (event !== 'epic.decomposition_changed') return;
      // The epic is the envelope's scope; the cut of another epic leaves this one as it is.
      const { scope } = (data ?? {}) as { scope?: { id?: string | null } };
      if (scope?.id === epicId) void load(false);
    });
  });

  $effect(() => {
    if (!epicId) {
      loadedFor = '';
      resetForSwitch();
      isLoading = false;
      return;
    }
    if (epicId === loadedFor) return;
    loadedFor = epicId;
    resetForSwitch();
    void load(true);
  });

  /**
   * A switch is a new epic: nothing of the one before it survives — not the cut with its banner,
   * not the error, not a read-back, not a request's busy flag, and not the resolved project or an
   * open dialog. The dialog is closed so an instruction can never post the old epic's project under
   * the new epic's id.
   */
  function resetForSwitch(): void {
    visit += 1;
    releaseChat();
    cut = null;
    committed = null;
    then = null;
    readBack = null;
    errorMessage = null;
    loadError = null;
    readError = null;
    agreeChanged = false;
    // The previous epic's request keeps running, but its busy flag belongs to it: the new epic's
    // Agree and Send are not held shut by work the person has already left.
    busy = false;
    actionGeneration += 1;
    dialogError = '';
    instructOpen = false;
    instructSent = null;
    pendingWords = [];
    lateWords = '';
    instructPlanId = null;
    instructAction = 'edit';
    instruction = '';
    projectId = '';
    projectResolvedFor = '';
    runtimeStore.update((s) => ({ ...s, currentEpicResource: null }));
  }

  onDestroy(() => {
    destroyed = true;
    releaseChat();
    // A read still in flight belongs to the view that is going away: advancing the generation makes
    // its continuation return before it writes a title, then the tab's name is dropped.
    loadGeneration += 1;
    // The tab named this epic while it stood: leaving the page drops that name, as the epic's own
    // page does, so the next route keeps its own loading text rather than a stale title.
    runtimeStore.update((s) => ({ ...s, currentEpicTitle: null, currentEpicResource: null }));
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  /**
   * Opens the epics of the project on screen, so an empty decomposition leads to the list that has
   * the epics to decompose.
   */
  function openEpics(): void {
    const project = $runtimeStore.lensProject ?? $runtimeStore.selectedProjectId ?? undefined;
    openAddress({ route: 'overview', project, group: 'epic' });
  }

  /** Counts the visits of an epic: a switch starts a new one, also back to the epic before. */
  let visit = 0;

  /**
   * Shows the cut an answer brought where it is the later one. Where nothing orders it against
   * the cut that is shown (one revision, and the two requests were under way together), the page
   * keeps what it shows and reads the cut again: that read is sent after both.
   *
   * @param arrived the cut the answer brought
   * @param sent the mark the request took when it was sent
   * @returns whether the cut is shown now
   */
  function takeCut(arrived: EpicDecomposition, sent: number): boolean {
    const verdict = cutOrder.judge(cut, arrived, sent);
    if (verdict === 'replace') {
      showCut(arrived);
      return true;
    }
    if (verdict === 'read-again') readAgain();
    return false;
  }

  /** Counts the cuts that were shown: a read that fails after a newer one says nothing of it. */
  let cutsShown = 0;

  /**
   * Shows a cut the order of the answers let in. The failure of a read that stood above the draft
   * goes with it: it was about a draft the page no longer shows.
   *
   * @param arrived the cut to show
   */
  function showCut(arrived: EpicDecomposition): void {
    cut = arrived;
    cutsShown += 1;
    readError = null;
  }

  /** Reads the cut again behind the page, without the skeleton. */
  function readAgain(): void {
    load(false).catch(() => {
      // `load` shows its own failure above the draft; nothing is left to report here.
    });
  }

  async function load(initial = false) {
    if (!epicId) return;
    // The epic this load serves, captured before any await: the route may change while a read
    // runs, and a late answer must never be stored as the new epic's project.
    const targetId = epicId;
    const generation = ++loadGeneration;
    // The visit of the epic this load serves: a read of an earlier visit of the same epic is dropped.
    const visited = visit;
    if (initial) isLoading = true;
    loadError = null;
    const shownBefore = cutsShown;
    try {
      // The epic's own resource names its project; read once per epic. While it is unresolved the
      // view stays in its loading state, and a failed read shows the error pattern without ever
      // sending a decomposition request under a guessed project.
      if (projectResolvedFor !== targetId) {
        const resource = await apiClient.getEpicResource(targetId);
        if (generation !== loadGeneration) return;
        projectId = resource.project_id;
        projectResolvedFor = targetId;
        const epicResource: EpicResource = resource;
        runtimeStore.update((s) => ({
          ...s,
          currentEpicResource: epicResource.epic_id === targetId ? epicResource : null,
        }));
      }
      // The tab names the epic as the epic's own page does, once per epic. A superseded or failed
      // read leaves this unset, so the next load retries it without repeating the project read.
      if (titleResolvedFor !== targetId) {
        try {
          const process = await apiClient.getEpicProcess(targetId);
          if (generation !== loadGeneration) return;
          titleResolvedFor = targetId;
          runtimeStore.update((s) => ({
            ...s,
            currentEpicTitle: process.title ? { epicId: targetId, title: process.title } : null,
          }));
        } catch {
          // The cut is the page's subject; a failed title read is retried on the next load.
        }
      }
      const sent = cutOrder.sent();
      const nextCut = await apiClient.getDecomposition(projectId, targetId);
      // The cut of the epic that is shown is ordered by its revision and, within one revision, by
      // the order of the cuts, never by which read started or answered last. An answer for
      // another epic is dropped.
      if (targetId !== epicId || visited !== visit || destroyed) return;
      if (generation === loadGeneration) readError = null;
      if (!takeCut(nextCut, sent)) return;
      // A committed cut has no chat: an address that still names one stops naming it.
      if (nextCut.status === 'commit' && $runtimeStore.chatOpen) setChatOpen(false);
    } catch (err: unknown) {
      if (generation !== loadGeneration) return;
      // Only the epic's own read says that there is no such epic; its cut may be missing alone.
      const code =
        projectResolvedFor === targetId ? errorCodeOf(err) : missingObjectCodeOf(err, 'epic');
      // A draft that is shown stays with its chat; only an epic that is gone takes the page.
      if (cut !== null && code !== 'epic_not_found') {
        // A read that fails after a newer answer brought the draft is overtaken: its failure says
        // nothing about the draft that is shown.
        if (cutsShown === shownBefore) readError = code;
      } else {
        loadError = code;
      }
    } finally {
      // The newest read owns the loading state, whether it is the initial one or a reload that
      // overtook it: leaving it to the initial read alone would strand the skeleton when an event
      // superseded that read.
      if (generation === loadGeneration) isLoading = false;
    }
  }

  function everyCheckPasses(value: EpicDecomposition | null): boolean {
    return value !== null && failingChecks(value).length === 0;
  }

  let errorFindings = $derived(failingChecks(cut));

  /**
   * The failing checks no card carries: a check says its reason once, on the plans it concerns,
   * and only one whose reason no card says stands above them. A dropped plan's card says
   * `dropped` and no reason (`checkStateOf`), so a check that concerns dropped plans alone stands
   * above as well.
   */
  let unplacedFindings = $derived(unplacedChecks(cut, (plan) => !isDroppedPlan(plan)));

  /**
   * The word of the cut's state. The catalogue is the list of the states that have a word: a state
   * it carries no key for shows its wire value, and one it gains is said without a change here.
   */
  let stateWord = $derived.by(() => {
    if (!cut) return '';
    const say = $t;
    const key = `decomposition.state.${cut.status}`;
    return hasMessage(key) ? say(key) : cut.status;
  });

  /** The epic's name in the heading: its title once it is read, its id until then. */
  let epicName = $derived.by(() => {
    const named = $runtimeStore.currentEpicTitle;
    return named?.epicId === epicId && named.title ? named.title : (cut?.epic_id ?? epicId);
  });

  /** The question the instruct dialog asks: a new plan and a new draft have nothing to change yet. */
  let instructTitle = $derived.by(() => {
    if (instructAction === 'add') return $t('decomposition.instruct.add.title');
    if (instructAction === 'rewrite') return $t('decomposition.instruct.rewrite.title');
    return $t('decomposition.instruct.title', { plan: instructPlanId ?? '' });
  });

  function conflictsFor(planId: string) {
    return errorFindings.filter((finding) => finding.affected_plans.includes(planId));
  }

  function surfaceOf(plan: StagedPlanRecord): string {
    return plan.expected_surface.length
      ? plan.expected_surface.join(', ')
      : $t('decomposition.none');
  }

  function changeMarker(plan: StagedPlanRecord): string | null {
    // The dropped and locked states are the check state's own words: a second tag would repeat them.
    if (
      plan.status === 'staged' ||
      plan.status === 'committed' ||
      isLockedPlan(plan) ||
      isDroppedPlan(plan)
    ) {
      return null;
    }
    return $t('decomposition.change', { change: plan.status });
  }

  interface PlanCheckState {
    tone: 'success' | 'danger' | 'neutral' | 'attention';
    label: string;
  }

  function checkStateOf(plan: StagedPlanRecord): PlanCheckState {
    const conflicts = conflictsFor(plan.plan_id);
    if (isDroppedPlan(plan)) {
      return {
        tone: 'neutral',
        label: $t('decomposition.check.dropped'),
      };
    }
    if (conflicts.length > 0) {
      const reason = conflicts.map((c) => checkReason(c, plan.plan_id, $t)).join('; ');
      return {
        tone: 'danger',
        label: $t('decomposition.check.failed', { reason }),
      };
    }
    if (isLockedPlan(plan)) {
      return {
        tone: 'neutral',
        label: $t('decomposition.check.locked'),
      };
    }
    if (plan.status === 'committed') {
      return {
        tone: 'success',
        label: $t('decomposition.check.committed'),
      };
    }
    if (plan.status === 'changed') {
      return {
        tone: 'attention',
        label: $t('decomposition.check.edited'),
      };
    }
    // A plan whose checks passed is checked, whether or not another plan lands before it: a
    // dependency is not a failed check.
    return {
      tone: 'success',
      label: $t('decomposition.check.checked'),
    };
  }

  /** The words of one instruction and the dialog they were typed in. */
  interface InstructedWords {
    planId: string | null;
    action: 'edit' | 'add' | 'rewrite';
    words: string;
    /** The name the plan had when the words were sent, which outlives the plan. */
    planName?: string;
  }

  /** @param index the place of the words in the list of those whose plan is gone */
  function dropGone(index: number): void {
    const dropped = goneWords[index];
    pendingWords = pendingWords.filter((one) => one !== dropped);
  }

  /**
   * Opens the dialog of one question as a new one.
   *
   * @param asked the dialog and the words it opens on
   * @param failure the code of the refusal it opens on, or none
   */
  function showInstruct(asked: InstructedWords, failure = ''): void {
    instructPlanId = asked.planId;
    instructAction = asked.action;
    instruction = asked.words;
    // Words dictated while an instruction is still on its way belong to that instruction, never
    // to this dialog: they wait for its next opening.
    if (lateWords.trim().length > 0 && sentInstruct !== null) {
      pendingWords = [...pendingWords, { ...sentInstruct, words: lateWords }];
      lateWords = '';
    } else if (sentInstruct === null) {
      lateWords = '';
    }
    dialogError = failure;
    instructAsked += 1;
    instructOpen = true;
  }

  /**
   * @param planId the dialog's plan, or `null`
   * @param action the dialog's action
   * @returns the words waiting for that dialog, taken from the list, and whether there were any
   */
  function takePendingWords(
    planId: string | null,
    action: InstructedWords['action'],
  ): { words: string; found: boolean } {
    const index = pendingWords.findIndex((one) => isDialogOf(one, planId, action));
    if (index < 0) return { words: '', found: false };
    const found = pendingWords[index];
    pendingWords = [...pendingWords.slice(0, index), ...pendingWords.slice(index + 1)];
    return { words: found?.words ?? '', found: true };
  }

  function openInstruct(planId: string | null, action: 'edit' | 'add' | 'rewrite') {
    // Words of this dialog that a refusal or a dictation left behind stand again, once.
    const { words } = takePendingWords(planId, action);
    showInstruct({ planId, action, words });
  }

  /**
   * Goes back to the words of the read-back's instruction: the dialog opens with the words sent
   * last and sends nothing by itself.
   */
  function instructAgain(): void {
    const current = readBack;
    if (!current) return;
    const pending = takePendingWords(current.planId, current.action);
    const first = current.words.trimEnd();
    const second = pending.found ? pending.words.trimStart() : '';
    const words = first && second ? `${first} ${second}` : first || second;
    readBack = null;
    showInstruct({ planId: current.planId, action: current.action, words });
  }

  /**
   * @param asked the words of an instruction with their dialog
   * @param planId the plan a dialog asks about, or none
   * @param action what that dialog asks for
   * @returns whether the words were typed in that dialog
   */
  function isDialogOf(
    asked: InstructedWords,
    planId: string | null,
    action: InstructedWords['action'],
  ): boolean {
    return asked.planId === planId && asked.action === action;
  }

  /**
   * Says the refusal of an instruction where the person is. In the dialog that sent it, if that is
   * still the open one, and in the same dialog opened anew while it holds no words yet. Else that
   * dialog opens again with its words and the refusal, unless another one is open or the same one
   * holds new words: then the page says it, and the words wait for their dialog.
   *
   * @param sent the instruction that was refused
   * @param asked the question that sent it
   * @param code the code of the refusal
   */
  function instructRefused(sent: InstructedWords, asked: number, code: string): void {
    if (asked === instructAsked) {
      dialogError = code;
    } else if (
      instructOpen &&
      isDialogOf(sent, instructPlanId, instructAction) &&
      instruction.trim().length === 0
    ) {
      instruction = sent.words;
      dialogError = code;
    } else if (instructOpen) {
      errorMessage = code;
      // A second refusal adds its own words; it never replaces the words already waiting.
      pendingWords = [...pendingWords, sent];
    } else {
      showInstruct(sent, code);
    }
  }

  /**
   * Closes the instruct dialog as Escape asks for it. Words that were typed and not sent are asked
   * about first, as leaving every changed form is (`components-fields.adoc#submit`); the question
   * names the dialogue that closes, not a page.
   */
  async function closeInstruct(): Promise<void> {
    const leave = (await instructGuard?.canLeave()) ?? true;
    if (leave) discardInstruct();
  }

  /** Closes the instruct dialog without its words: _Discard_ names what it loses. */
  function discardInstruct(): void {
    instructOpen = false;
    // The question is over: an answer to its instruction finds no dialog of its own.
    instructAsked += 1;
  }

  async function submitInstruct() {
    if (!cut || instruction.trim().length === 0) return;
    // The cut and the epic the instruction belongs to, captured before any await: a later answer
    // must never turn into the new epic's read-back, and the diff is the one the person asked for.
    const before = cut;
    const targetId = epicId;
    const generation = actionGeneration;
    // The question that sends the instruction: the person may close it and ask another one while
    // the instruction is under way, and the answer then leaves that other one and its words alone.
    const asked = instructAsked;
    // The words are kept until the instruction is answered: a dialog closed meanwhile loses none.
    const instructed: InstructedWords = {
      planId: instructPlanId,
      action: instructAction,
      words: instruction,
      planName: (instructPlanId && planOf(before, instructPlanId)?.title) || undefined,
    };
    const pendingAtSend = pendingWords;
    busy = true;
    instructSent = asked;
    sentInstruct = instructed;
    errorMessage = null;
    dialogError = '';
    try {
      const request: DecompositionInstructRequest = {
        plan_id: instructed.planId,
        instruction: instructed.words.trim(),
        action: instructed.action,
      };
      const sent = cutOrder.sent();
      const after = await apiClient.instructDecomposition(projectId, targetId, request);
      if (generation !== actionGeneration) return;
      const heard = lateWords.trim();
      lateWords = '';
      readBack = {
        before,
        after,
        planId: request.plan_id ?? null,
        sent,
        action: instructed.action,
        words: request.instruction,
      };
      if (asked === instructAsked) instructOpen = false;
      // Words an earlier refusal kept for this dialog are older than the instruction just taken;
      // words that arrived while it was sent stay for the dialog's next opening.
      pendingWords = pendingWords.filter(
        (one) =>
          !pendingAtSend.includes(one) ||
          !isDialogOf(one, instructed.planId, instructed.action),
      );
      // A dictation heard while the instruction was sent waits for that dialog's next opening.
      if (heard) {
        pendingWords = [
          ...pendingWords,
          { ...instructed, words: heard },
        ];
      }
    } catch (err: unknown) {
      if (generation !== actionGeneration) return;
      // The failure is drawn where the person is, never behind a backdrop and never in a dialog
      // that asks something else.
      instructRefused(instructed, asked, errorCodeOf(err));
    } finally {
      // Only the generation that started this act clears the flags: an answer of the epic left
      // behind never opens the new epic's acts while its own request still waits.
      if (generation === actionGeneration) {
        busy = false;
        instructSent = null;
        sentInstruct = null;
      }
    }
  }

  async function acceptReadBack(): Promise<void> {
    if (!readBack || busy) return;
    // A cut read meanwhile may be later than the one the read-back was made from; the check below
    // brings the cut in either case.
    if (cutOrder.judge(cut, readBack.after, readBack.sent) === 'replace') showCut(readBack.after);
    // An edit can resolve a check: re-run the server's checks so the commit gate follows the
    // changed plan instead of the findings of the cut before the edit. The epic this check serves
    // is captured first: a switch during the request must keep its answer out of the new view.
    // The read-back stays open until the check has answered, so _Accept_ can be pressed again.
    const targetId = epicId;
    const generation = actionGeneration;
    busy = true;
    errorMessage = null;
    try {
      const sent = cutOrder.sent();
      const checked = await apiClient.checkDecomposition(projectId, targetId);
      if (generation !== actionGeneration) return;
      takeCut(checked, sent);
      readBack = null;
    } catch (err: unknown) {
      if (generation === actionGeneration) errorMessage = errorCodeOf(err);
    } finally {
      if (generation === actionGeneration) busy = false;
    }
  }

  function discardReadBack() {
    readBack = null;
  }

  /**
   * Reads the mode of the epic whose cut was agreed, for the line after `committed`. A failed read
   * leaves the line out: the page never states a mode it did not read.
   *
   * @param targetId the epic the commit was for
   * @param generation the act the commit belonged to
   * @param agreed the committed cut
   */
  async function readWhatFollows(
    targetId: string,
    generation: number,
    agreed: EpicDecomposition,
  ): Promise<void> {
    try {
      const epic = await apiClient.getEpicResource(targetId);
      if (destroyed || generation !== actionGeneration) return;
      then = whatFollowsTheCommit(epic, agreed);
    } catch {
      // The cut is committed; what the epic does next is said on the epic.
    }
  }

  async function agree() {
    if (!cut) return;
    // The epic this act serves, captured before any await: a switch during the check or the commit
    // must never install the old epic's cut, nor commit under the new epic's ids.
    const targetId = epicId;
    const generation = actionGeneration;
    // The draft the person agrees to: the one on the page at the click.
    const agreedTo = cut;
    // Words that wait have no dialog any more once the draft is committed: they are asked about.
    if (pendingWords.length > 0 && !((await instructGuard?.canLeave('step')) ?? true)) return;
    if (generation !== actionGeneration || busy) return;
    busy = true;
    errorMessage = null;
    try {
      const sent = cutOrder.sent();
      const checked = await apiClient.checkDecomposition(projectId, targetId);
      if (generation !== actionGeneration) return;
      // Only the draft the person saw is committed: the checked plans are those of the click and
      // those on the page now, whichever answer the page shows (a read that answered while the
      // check was under way keeps the page, and its plans decide). A check that brings other plans
      // is shown, not committed, and a failing check on the page holds the act back as it does
      // before the click.
      takeCut(checked, sent);
      const stands = agreedCutStands(agreedTo, checked, cut);
      agreeChanged = !stands;
      if (stands && everyCheckPasses(checked) && everyCheckPasses(cut)) {
        const committedCut = await apiClient.commitDecomposition(projectId, targetId);
        if (generation !== actionGeneration) return;
        committed = committedCut;
        // The person went on without them.
        pendingWords = [];
        void readWhatFollows(targetId, generation, checked);
        // A committed draft has no chat: the address stops naming one.
        if (!destroyed && $runtimeStore.chatOpen) setChatOpen(false);
      }
    } catch (err: unknown) {
      if (generation === actionGeneration) errorMessage = errorCodeOf(err);
    } finally {
      if (generation === actionGeneration) busy = false;
    }
  }

  interface DiffRow {
    label: string;
    before: string;
    after: string;
  }

  let readBackPlan = $derived.by<ChangedPlan | null>(() => {
    if (!readBack) return null;
    const planId = readBack.planId;
    if (planId) {
      return {
        planId,
        before: planOf(readBack.before, planId),
        after: planOf(readBack.after, planId),
      };
    }
    return changedPlan(readBack.before, readBack.after);
  });

  /** Whether the read-back is of a change no plan carries: the draft stands then, old against new. */
  let readBackOfCut = $derived(
    readBack !== null && readBackPlan === null && cutChanged(readBack.before, readBack.after),
  );

  let readBackRows = $derived.by<DiffRow[]>(() => {
    if (readBack && readBackOfCut) {
      return [
        {
          label: $t('decomposition.workstream_label'),
          before: cutLine(readBack.before),
          after: cutLine(readBack.after),
        },
      ];
    }
    if (!readBackPlan) return [];
    const before = readBackPlan.before;
    const after = readBackPlan.after;
    const planId = readBackPlan.planId;
    const beforeStream = readBack ? workstreamOfPlan(readBack.before, planId) : null;
    const afterStream = readBack ? workstreamOfPlan(readBack.after, planId) : null;
    const rows: DiffRow[] = [];
    const pairs: Array<[string, string, string]> = [
      [$t('decomposition.plan_title'), before?.title ?? '', after?.title ?? ''],
      [$t('decomposition.objective'), before?.objective ?? '', after?.objective ?? ''],
      [
        $t('decomposition.surface'),
        before ? before.expected_surface.join(', ') : '',
        after ? after.expected_surface.join(', ') : '',
      ],
      [
        $t('decomposition.depends_on'),
        before ? before.dependencies.join(', ') : '',
        after ? after.dependencies.join(', ') : '',
      ],
      [
        $t('decomposition.workstream_label'),
        beforeStream?.name ?? '',
        afterStream?.name ?? '',
      ],
    ];
    for (const [label, oldValue, newValue] of pairs) {
      if (oldValue !== newValue) rows.push({ label, before: oldValue, after: newValue });
    }
    return rows;
  });

  function countPlans(value: EpicDecomposition): number {
    return value.workstreams.reduce((sum, workstream) => sum + workstream.staged_plans.length, 0);
  }
</script>

<!-- While the instruction is sent its words are the request: what is heard then waits for the field. -->
{#snippet microphone(field: HTMLTextAreaElement | undefined)}
  <VoiceInput
    target={field}
    disabled={sending}
    project={projectId || undefined}
    subject={instructPlanId ?? ''}
    bind:waiting={lateWords}
  />
{/snippet}

{#snippet draftChat()}
  {#if chatStore}
    <Chat
      subject={{ kind: 'decomposition', id: epicId, title: $t('decomposition.title', { epic: epicName }) }}
      scope="draft"
      project={projectId || null}
      store={chatStore}
      turnId={$runtimeStore.chatTurn}
      hideAct={false}
      onhide={hideChat}
    />
  {/if}
{/snippet}

<WizardPage side={draftChat} sideOpen={chatShown} onHideSide={hideChat}>
<div class="decomposition" data-testid="epic-decomposition" bind:this={pageElement}>
  {#if isLoading}
    <div class="decomposition__loading">
      <Skeleton shape="card" rows={3} label={$t('decomposition.loading')} />
    </div>
  {:else if loadError !== null}
    <div class="decomposition__error" data-testid="decomposition-error">
      <ErrorState
        code={loadError}
        params={{ project_id: projectId || '…' }}
        actionLabel={loadError === 'epic_not_found'
          ? $t('overview.running.title')
          : $t('common.action.retry')}
        onAct={() => (loadError === 'epic_not_found' ? openLensList() : void load(true))}
        titleLevel={2}
        announce={cut !== null}
      />
    </div>
  {:else if cut}
    {#if errorMessage !== null}
      <div class="decomposition__error" data-testid="decomposition-action-error">
        <ErrorState code={errorMessage} titleLevel={2} />
      </div>
    {/if}
    {#if pendingWords.length > goneWords.length}
      <p class="decomposition__notice" role="status" data-testid="decomposition-words-waiting">
        {$t('decomposition.words_waiting')}
      </p>
    {/if}
    <WordsGone
      words={goneWords.map((one) => ({
        plan: one.planName ?? one.planId ?? '',
        words: one.words,
      }))}
      disabled={busy}
      ondrop={dropGone}
    />
    {#if agreeChanged}
      <p class="decomposition__notice" role="status" data-testid="decomposition-agree-changed">
        {$t('decomposition.agree_changed')}
      </p>
    {/if}
    {#if readError !== null}
      <div data-testid="decomposition-read-error">
        <ErrorState
          code={readError}
          params={{ project_id: projectId || '…' }}
          actionLabel={$t('common.action.retry')}
          onAct={readAgain}
          titleLevel={2}
          compact
        />
      </div>
    {/if}
    <header class="decomposition__header">
      <h1 class="decomposition__title" data-testid="decomposition-title">
        {$t('decomposition.title', { epic: epicName })}
      </h1>
      <div class="decomposition__head-actions">
        <span class="badge" data-testid="decomposition-status">{stateWord}</span>
      </div>
    </header>

    {#if unplacedFindings.length > 0}
      <div class="conflict-banner" role="alert" data-testid="conflict-banner">
        <strong>{$t('decomposition.checks_fail', { count: unplacedFindings.length })}</strong>
        <ul>
          {#each unplacedFindings as finding (finding)}
            <li data-testid="conflict-finding">{finding.message}</li>
          {/each}
        </ul>
      </div>
    {/if}

    {#if committed}
      <div class="committed" role="status" data-testid="decomposition-committed">
        {$t('decomposition.committed', {
          epic: cut.epic_id,
          workstreams: cut.workstreams.length,
          plans: countPlans(cut),
        })}
        {#if then}
          <span class="committed__then" data-testid="decomposition-then">
            {$t('start.decomposition.then', { ...then })}
          </span>
        {/if}
      </div>
    {/if}

    <section class="workstreams">
      {#each cut.workstreams as workstream (workstream.id)}
        <div class="workstream" data-testid="workstream-{workstream.id}">
          <h2 class="workstream__title">
            {$t('decomposition.workstream', { id: workstream.id, name: workstream.name })}
          </h2>
          {#if workstream.description}
            <p class="workstream__about" data-testid="workstream-about-{workstream.id}">
              {workstream.description}
            </p>
          {/if}
          <div class="plans">
            {#each workstream.staged_plans as plan (plan.plan_id)}
              {@const check = checkStateOf(plan)}
              <div class="plan" data-testid="plan-{plan.plan_id}">
                <div class="plan__status" data-testid="plan-status-{plan.plan_id}">
                  <StatusLabel tone={check.tone} label={check.label} />
                </div>
                <div class="plan__head">
                  <span class="plan__title">{plan.title}</span>
                  {#if changeMarker(plan)}
                    <span class="plan__tag" data-testid="plan-change">{changeMarker(plan)}</span>
                  {/if}
                  {#if plan.origin && !cutCommitted}
                    <span class="plan__tag" data-testid="plan-chat-changed-{plan.plan_id}">
                      {$t('control.chat.changed_in_chat')}
                    </span>
                  {/if}
                </div>
                {#if plan.objective}
                  <div class="plan__objective" data-testid="plan-objective-{plan.plan_id}">
                    <span class="plan__label">{$t('decomposition.objective')}</span>
                    <span>{plan.objective}</span>
                  </div>
                {/if}
                <div class="plan__surface" data-testid="plan-surface-{plan.plan_id}">
                  <span class="plan__label">{$t('decomposition.surface')}</span>
                  <span class="mono">{surfaceOf(plan)}</span>
                </div>
                {#if plan.dependencies.length > 0}
                  <div class="plan__depends">
                    <span class="plan__label">{$t('decomposition.depends_on')}</span>
                    <span class="mono">{plan.dependencies.join(', ')}</span>
                  </div>
                {/if}
                <div class="plan__actions">
                  <Button
                    variant="secondary"
                    size="sm"
                    data-testid="plan-edit-{plan.plan_id}"
                    disabled={busy}
                    onclick={() => openInstruct(plan.plan_id, 'edit')}
                  >
                    {$t('decomposition.edit')}
                  </Button>
                </div>
              </div>
            {/each}
          </div>
        </div>
      {/each}
    </section>

    {#if readBack}
      <div class="read-back" data-testid="read-back">
        <h3>
          {readBackOfCut
            ? $t('start.decomposition.read_back.cut')
            : $t('decomposition.read_back.title', { plan: readBackPlan?.planId ?? '—' })}
        </h3>
        {#if readBackRows.length === 0}
          <p class="text-muted">{$t('decomposition.none')}</p>
        {:else}
          <ul class="read-back__rows list-rows">
            {#each readBackRows as row (row.label)}
              <li class="read-back__row list-row" data-testid="read-back-row">
                <span class="read-back__label">{row.label}</span>
                <span class="read-back__before">− {row.before || $t('decomposition.none')}</span>
                {#if readBackOfCut || readBackPlan?.after}
                  <span class="read-back__after">+ {row.after || $t('decomposition.none')}</span>
                {/if}
              </li>
            {/each}
          </ul>
        {/if}
        <div class="read-back__actions">
          <Button
            variant="secondary"
            onclick={acceptReadBack}
            disabled={busy}
            data-testid="read-back-accept">{$t('decomposition.accept')}</Button
          >
          {#if readBackPlan === null || readBackPlan.after !== null}
            <Button
              variant="secondary"
              data-testid="read-back-instruct"
              disabled={busy}
              onclick={instructAgain}
            >
              {$t('decomposition.instruct_again')}
            </Button>
          {/if}
          <Button
            variant="ghost"
            data-testid="read-back-discard"
            onclick={discardReadBack}
            aria-describedby={closeHintId}
          >
            {$t('decomposition.read_back.close')}
          </Button>
        </div>
        <!-- Beside the act that closes the read-back: the change is already on the server. -->
        <p class="read-back__hint" id={closeHintId}>{$t('decomposition.read_back.hint')}</p>
      </div>
    {/if}

    <footer class="decomposition__footer">
      <Button variant="secondary" data-testid="add-plan" onclick={() => openInstruct(null, 'add')}>
        {$t('decomposition.add')}
      </Button>
      <Button
        variant="secondary"
        data-testid="draft-again"
        onclick={() => openInstruct(null, 'rewrite')}
      >
        {$t('decomposition.draft_again')}
      </Button>
      {#if !cutCommitted}
        <Button
          variant="secondary"
          data-testid="decomposition-chat"
          data-act="chat"
          onclick={openChat}
        >
          {$t('decomposition.chat')}
          {#if chatHiddenReplies > 0}
            <CountBadge
              count={chatHiddenReplies}
              label={$t('control.chat.replies', { count: chatHiddenReplies })}
            />
          {/if}
        </Button>
      {/if}
      <span class="checks" data-testid="decomposition-checks">
        {everyCheckPasses(cut)
          ? $t('decomposition.checks_pass')
          : $t('decomposition.checks_fail', { count: errorFindings.length })}
      </span>
      <Button
        variant="primary"
        disabled={!everyCheckPasses(cut) || busy}
        showReason={false}
        disabledReason={!everyCheckPasses(cut)
          ? $t('decomposition.checks_fail', { count: errorFindings.length })
          : undefined}
        onclick={agree}
        data-testid="agree-commit"
      >
        {$t('decomposition.agree')}
      </Button>
    </footer>
  {:else}
    <div class="decomposition__empty" data-testid="decomposition-empty">
      <EmptyState
        title={$t('decomposition.empty.title')}
        message={$t('decomposition.empty.message')}
        actionLabel={$t('decomposition.empty.action')}
        onAct={openEpics}
        titleLevel={2}
        testid="decomposition-empty-state"
      />
    </div>
  {/if}
</div>
</WizardPage>

<UnsavedChangesGuard
  bind:this={instructGuard}
  closes="dialogue"
  dirty={pendingWords.length > 0 || (instructOpen && !sending && instruction.trim().length > 0)}
  dirtyWhenClosing={instructOpen && !sending && instruction.trim().length > 0}
/>
<Dialog open={instructOpen} title={instructTitle} onClose={closeInstruct} testid="instruct-modal">
  {#if dialogError}
    <div data-testid="instruct-error">
      <ErrorState code={dialogError} titleLevel={3} />
    </div>
  {/if}
  <Compose
    bind:value={instruction}
    label={$t('decomposition.instruct.prompt')}
    sendLabel={$t('decomposition.instruct.send')}
    disabledReason={busy ? undefined : $t('decomposition.instruct.required')}
    inputTestid="instruct-input"
    submitTestid="instruct-submit"
    disabled={busy || instruction.trim().length === 0}
    readonly={sending}
    tools={microphone}
    onsend={submitInstruct}
  />
  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="instruct-cancel" onclick={discardInstruct}>
      {$t('decomposition.discard')}
    </Button>
  </svelte:fragment>
</Dialog>

<style>
  .decomposition {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    color: var(--color-text-primary);
  }

  .decomposition__loading,
  .decomposition__error {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--space-4);
    padding: var(--space-8);
  }

  .decomposition__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-4);
    flex-wrap: wrap;
  }

  .decomposition__title {
    font-size: var(--text-2xl);
    font-weight: 700;
    margin: 0;
  }

  .decomposition__head-actions {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .conflict-banner {
    background-color: var(--color-attention-subtle);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
    padding: var(--space-3) var(--space-4);
    font-size: var(--text-sm);
  }

  .conflict-banner ul {
    margin: var(--space-1) 0 0;
    padding-left: var(--space-4);
  }

  .committed {
    background-color: var(--color-success-subtle);
    border-radius: var(--radius-md);
    padding: var(--space-3) var(--space-4);
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .decomposition__notice {
    background-color: var(--color-attention-subtle);
    border-radius: var(--radius-md);
    padding: var(--space-3) var(--space-4);
  }

  .committed__then {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .workstreams {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .workstream__title {
    font-size: var(--text-base);
    font-weight: 600;
    margin: 0 0 var(--space-2);
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .workstream__about {
    margin: 0 0 var(--space-2);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .plans {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
    gap: var(--space-2);
  }

  .plan {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md, 6px);
    padding: var(--space-3);
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .plan__head {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
  }

  .plan__title {
    font-weight: 600;
    font-size: var(--text-sm);
  }

  .plan__tag {
    font-size: var(--text-xs);
    padding: 1px 6px;
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
  }

  .plan__label {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
    margin-right: var(--space-1);
  }

  .plan__objective {
    font-size: var(--text-sm);
  }

  .plan__actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    margin-top: var(--space-1);
  }

  .plan__status {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-sm);
  }

  .read-back {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    padding: var(--space-3) var(--space-4);
  }

  .read-back ul {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .read-back__row {
    display: flex;
    gap: var(--space-3);
    flex-wrap: wrap;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
  }

  .read-back__label {
    font-weight: 600;
    min-width: 8rem;
  }

  .read-back__before,
  .read-back__after {
    color: var(--color-text-primary);
  }

  .read-back__actions {
    display: flex;
    gap: var(--space-2);
    margin-top: var(--space-2);
  }

  /* The hint stands under the acts, at the reading size: the act's own words, never a tooltip. */
  .read-back__hint {
    margin: var(--space-2) 0 0;
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .decomposition__footer {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    flex-wrap: wrap;
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-3);
  }

  .decomposition__footer .checks {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    margin-left: auto;
  }

  .mono {
    font-family: var(--font-mono);
  }

  .text-muted {
    color: var(--color-text-muted);
  }

  @media (max-width: 480px) {
    .decomposition {
      padding: var(--space-3);
    }
  }
</style>
