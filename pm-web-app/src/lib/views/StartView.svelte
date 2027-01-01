<script lang="ts">
  import { onDestroy, onMount, tick } from 'svelte';
  import { keepFocusOffThePage } from '../navigation/openedHeading';
  import { get } from 'svelte/store';
  import { t } from '../i18n';
  import { displayUnit } from '../display';
  import { focusedControl, returnFocusAfterChat } from '../chat/focus';
  import {
    apiClient,
    identityMarkRefusalOf,
    type EpicDecomposition,
    type IdentityMarkRecord,
    type IdentityMarkRefusal,
    type RecipeRef,
    type StagedPlanRecord,
    type StartReadyResource,
    type StartState,
    type StartStateResource,
    type UnclaimedLessonSummary,
  } from '../api/client';
  import {
    navigateTo,
    openEpicView,
    openPlanView,
    openProjectOnboarding,
    runtimeStore,
    setChatOpen,
  } from '../stores/runtime';
  import { refreshesEntry } from '../stores/refreshEvents';
  import SourceList from '../components/SourceList.svelte';
  import ConfinedFilePicker from '../components/ConfinedFilePicker.svelte';
  import GrantModal from '../components/GrantModal.svelte';
  import Chat from '../components/Chat.svelte';
  import { chatStoreFor, releaseChatStoreByKey } from '../chat/registry';
  import { subjectKeyFor } from '../chat/routes';
  import { agreedCutStands, createCutOrder } from '../display/cutFreshness';
  import { failingChecks } from '../display/decompositionPlans';
  import { whatFollowsTheCommit, type WhatFollows } from '../display/decompositionThen';
  import type { ChatStore } from '../chat/store';
  import { isChatEndedState, type ChatTarget } from '../chat/types';
  import RecipeReadyView from './RecipeReadyView.svelte';
  import IdentityMarkChoice from '../components/IdentityMarkChoice.svelte';
  import EpicAdoptView from './EpicAdoptView.svelte';
  import DecompositionReviewView from './DecompositionReviewView.svelte';
  import { changedPlan, cutChanged, planOf, type ChangedPlan } from './decompositionDiff';
  import { commitRefusalCause, committedWork, isReady, refusesId } from './startAnswer';
  import ErrorState from '../components/ErrorState.svelte';
  import EmptyState from '../components/EmptyState.svelte';
  import Spinner from '../components/Spinner.svelte';
  import Button from '../components/Button.svelte';
  import LessonPicker from '../components/LessonPicker.svelte';
  import LocalChangesDiffPreview from '../components/LocalChangesDiffPreview.svelte';
  import ConfirmDialog from '../components/ConfirmDialog.svelte';
  import RowMenu from '../components/RowMenu.svelte';
  import TextArea from '../components/TextArea.svelte';
  import TextField from '../components/TextField.svelte';
  import RadioGroup, { type RadioOption } from '../components/RadioGroup.svelte';
  import CheckField from '../components/CheckField.svelte';
  import WizardPage from '../templates/WizardPage.svelte';
  import { actFailureText, errorCodeOf } from '../api/errors';
  import { createFormKeyboard, handleTextAreaKeyDown } from '../forms';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import {
    remoteInfo,
    acceptedSource,
    forgeUrlKind,
    readForgeReference,
    settledSource,
    type ForgeReferenceKind,
    type RemoteInfo,
  } from '../start/sourceLabels';

  export let projectId: string | null = null;
  export let entryId: string | null = null;
  export let kind: 'plan' | 'epic' = 'plan';

  /**
   * The bound of the setup gate (UX-P-07): the opening call is the gate, and an answer that does
   * not arrive within this limit is the gate's slow case, shown with its cause and _Try again_.
   */
  const GATE_BOUND_MS = 20_000;

  /** The card that holds the step, whose heading takes a focus that fell to the page. */
  const STEP_CARD = '[data-testid="wizard-page-card"]';
  /** The chat act of the step: the one of the sources, or the one of the draft. */
  const CHAT_ACT = ':is([data-testid="source-chat"], [data-testid="decomposition-chat"])';

  /** One step of the wizard, as the view draws it. */
  type StartStep =
    | 'no-project'
    | 'checking'
    | 'error'
    | 'refused'
    | 'choose'
    | 'sources'
    | 'recipe'
    | 'parameters'
    | 'ready'
    | 'started'
    | 'adopt'
    | 'decomposition';

  /** The steps of an entry that is open and not started: what was typed for it can still be added. */
  const UNSTARTED_STEPS: ReadonlySet<StartStep> = new Set<StartStep>([
    'choose',
    'sources',
    'recipe',
    'parameters',
    'ready',
    'adopt',
  ]);

  let state: StartState | null = null;
  let operatorLinks: unknown = null;
  let loading = true;
  /** The acts of the shown entry that have not answered yet; an entry switch drops them. */
  let runningActs: symbol[] = [];
  let busy = false;
  $: busy = runningActs.length > 0;
  /** The code of the failed load, which `ErrorState` resolves to its words. */
  let loadError: string | null = null;
  /**
   * Whether the failing read was the setup gate itself. The gate's own bound is what its sentence
   * names, so a timeout of another read never borrows it.
   */
  let gateTimedOut = false;
  /** The gate's request, aborted when the view is destroyed or read again. */
  let gateRequest: AbortController | null = null;
  /** How many reads completed: a failure after a shown state is announced, a cold one is not. */
  let completedReads = 0;
  /** Whether the operator asked for the read again, whose own failure is announced in turn. */
  let retried = false;
  /** Whether the entry's stream was asked for again after a refusal; once per opened entry. */
  let streamReopened = false;
  /** Whether the entry's stream was refused twice: the page then has no live connection. */
  let streamLost = false;
  let actionError = '';

  let projectRemote: RemoteInfo | null = null;
  /** The project's forge read, which an issue submission waits for before it compares. */
  let projectRemoteRead: Promise<void> | null = null;

  let descriptionText = '';
  /** The guard of the page's typed text, which Continue asks before the step goes on. */
  let leaveGuard: UnsavedChangesGuard | undefined;
  let addDescriptionOpen = false;

  let pickerOpen = false;
  let documentModeOpen = false;
  let alwaysDocumentsMode = false;
  /** The copy-or-move choice the form posts only when the operator adds the documents. */
  let documentsMode: 'copy' | 'move' = 'copy';

  let issueOpen = false;
  let issueReference = '';
  let issueError = '';
  /** The repository whose issues the person answered No for, while the field still names it. */
  let issueDeclined = '';
  /**
   * The generation of the entry whose issue submission is waiting for the project's forge read or
   * whose act is on its way: it belongs to that entry, never to the one opened meanwhile.
   */
  let issueSubmittingFor = -1;
  let issueSubmitting = false;
  let prOpen = false;
  /** The generation of the entry whose pull request submission is on its way, as for issues. */
  let prSubmittingFor = -1;
  let prSubmitting = false;
  let prReference = '';
  let prError = '';
  /** The reason form of a source in the list, kept here so a failed read does not drop its text. */
  let acceptSourceId = '';
  let acceptReason = '';
  /**
   * The text of ① the person already chose to start without on a confirmed _Start_: a refused start
   * keeps it, and the next _Start_ does not ask about the same text again.
   */
  let declinedSourceText: string | null = null;
  /** The mark changed at ② Ready, kept while the step is left and shown again on return. */
  let parkedMark: { mark: IdentityMarkRecord; touched: boolean } | null = null;

  let grantOpen = false;
  let grantRepository = '';
  let grantReference = '';

  let localOpen = false;

  let lessonsOpen = false;
  let lessonsLoading = false;
  let lessons: UnclaimedLessonSummary[] = [];
  /** The code of the failed read of the lessons, or `null`: a failed read is not "none". */
  let lessonsFailure: string | null = null;
  /** The reads of the lessons that were sent: only the last one's answer is the list. */
  let lessonsRead = 0;

  /**
   * The chat belongs to the entry, held by the page: the side column docks `Chat`, and hiding it
   * keeps the store — its stream, its draft and the turns that arrive meanwhile
   * (`chat.adoc#placement`, `navigation.adoc#side-columns`).
   */
  let chatStore: ChatStore | null = null;
  let chatStoreKey = '';
  let chatConnected: ChatStore | null = null;
  /** The open the store still answers, so an entry act never races it (`endLiveChat`). */
  let chatConnecting: Promise<void> | null = null;
  /** Whether the chat has stayed open continuously, so a hide is a new open the rule governs. */
  let chatKeptDocked = false;
  let chatTargetId = '';
  /** Whether the next loaded chat snapshot is read as a new open, which starts a chat when it ended. */
  let startFreshChat = false;
  /** The proposal turn already consumed, so one applied description reads the entry once. */
  let appliedProposal: string | null = null;
  /** The replies that arrived while the chat was hidden, which the act counts. */
  let chatHiddenReplies = 0;
  /** Ends the store subscription that follows the held chat's snapshot. */
  let unsubscribeChat: (() => void) | null = null;

  let readyTitle = '';
  /**
   * What the person typed into the id's field of ② Ready, also the empty text, or `null` while the
   * field is untouched: only a typed id is sent, and without one the runtime makes it from the title.
   */
  let readyTypedId: string | null = null;
  /**
   * The free id the runtime answered a refused id with, while it is still what the runtime
   * proposes: it was made from no title, also once a later answer no longer carries the cause.
   */
  let refusedFreeId: string | null = null;
  /** The title the runtime proposed with that free id: under another title the id is a new one. */
  let refusedFreeTitle: string | null = null;
  /** Whether the person typed the title of ② Ready: another proposal replaces it until then. */
  let readyTitleTyped = false;
  /** Whether the person changed the mark of ② Ready. */
  let readyMarkTouched = false;
  let parameters: Record<string, string> = {};

  /** Whether the runtime answered a creation with a state that is neither a start nor a refusal. */
  let createUnknown = false;
  let createdId = '';
  let createdTitle = '';
  /**
   * The mark fields of ② Ready, asked for the mark at the start: they wait for a proposal that is
   * still on its way, so a quick press never starts the epic without the mark the step shows.
   */
  let markChoice: IdentityMarkChoice | undefined;
  /** Whether a start was held back for the mark's letters, which the field then names. */
  let epicMarkErrors = false;
  /**
   * Why the runtime did not take the pair the start asked for. The mark travels with the start
   * (`mark` of the entry's `create` link), so a pair in use creates nothing: ② Ready stands, and its
   * field names the holder and the free pairs.
   */
  let epicMarkRefusal: IdentityMarkRefusal | null = null;
  /** Why the last act of the entry brought no answer, or `null` where it brought one. */
  let actFailure: unknown = null;

  /** Whether the abandon question is open; the entry is deleted only on its confirm. */
  let abandonOpen = false;

  let showDecomposition = false;
  let decomposition: EpicDecomposition | null = null;
  let decompositionReadBack: ChangedPlan | null = null;
  let decompositionCommitted = false;
  /** Whether an agreement met another draft than the one shown: nothing was committed then. */
  let decompositionAgreeChanged = false;
  let decompositionError = '';
  /**
   * What follows the agreed cut, by the mode of the epic: the plans it started or the ones that can
   * start now. `null` until the epic was read after the commit, and where that read failed: the
   * line then says nothing, never a mode that was not read.
   */
  let decompositionThen: WhatFollows | null = null;

  let lastState = '';
  let unsubscribeEntry: (() => void) | null = null;
  let destroyed = false;
  let mounted = false;
  let loadedEntryId: string | null = entryId;
  let entryGeneration = 0;
  /** Numbers the entry reads in the order they started; `appliedEntryRead` is the newest one applied. */
  let entryReadSeq = 0;
  let appliedEntryRead = 0;

  $: entry = state?.entry ?? null;
  $: ready = state?.ready ?? null;
  $: recipes = state?.recipes ?? [];
  $: currentProject = entry?.project_id ?? projectId ?? '';
  /** Whether ② still waits for a title: a recipe's run is named by its key and the time. */
  $: readyTitleMissing = !readyTitle.trim() && !ready?.recipe;
  /** Whether the entry has no source yet: the description then stands open without being chosen. */
  $: noSourceYet = (entry?.sources.length ?? 0) === 0;
  /** Whether the list was empty when it was looked at last: the description stood open by itself. */
  let listWasEmpty = true;
  // The description that stood open on the empty list and holds text stays open when the first
  // source arrives beside it: the text is not dropped inside the same form. "Not now" closes it
  // like every other form; the text then waits behind "Add a source", and Continue asks about it.
  $: keepTypedDescription(noSourceYet);

  /** @param empty whether the list of sources is empty now */
  function keepTypedDescription(empty: boolean): void {
    if (listWasEmpty && !empty && descriptionText.trim().length > 0) addDescriptionOpen = true;
    listWasEmpty = empty;
  }
  /** Whether the form of another kind than the description is open. */
  /** Whether the form of a kind the operator chose stands open, beside the description. */
  $: kindFormOpen = issueOpen || prOpen || localOpen || lessonsOpen;
  $: otherFormOpen = kindFormOpen || documentModeOpen;
  /**
   * Whether the question of the picked documents, copy or move, is shown: it is a form like the
   * others, so a kind chosen while it is asked takes its place, and it returns once that form is
   * left. The documents wait for its answer, so no other form closes the question itself.
   */
  $: documentsQuestionShown = documentModeOpen && !kindFormOpen && !addDescriptionOpen;
  $: epic = (entry?.kind ?? kind) === 'epic';
  /** The sources that still owe a state, which is why Continue is held back. */
  $: waitingSources =
    (entry?.sources.length ?? 0) === 0
      ? 1
      : (entry?.sources ?? []).filter((candidate) => !settledSource(candidate)).length;
  /**
   * The flagged and the unscreened sources the operator has not accepted. Continue waits for them
   * whatever the runtime offers: work never starts on such a source without its acceptance.
   */
  $: unacceptedSources = (entry?.sources ?? []).filter(
    (candidate) =>
      (candidate.state === 'flagged' || candidate.state === 'unscreened') &&
      !acceptedSource(candidate),
  ).length;
  $: canContinue = (entry?.can_continue ?? false) && unacceptedSources === 0;
  $: continueWaits =
    unacceptedSources > 0
      ? $t('start.sources.waits_acceptance', { count: unacceptedSources })
      : $t('start.sources.waits', { count: waitingSources });
  $: step = stepOf(
    projectId,
    entryId,
    loading,
    loadError,
    state,
    showDecomposition,
    decompositionCommitted,
  );

  /** The page's root, whose heading takes the focus a replaced step leaves behind. */
  let pageRoot: HTMLElement | null = null;
  /** The step the page stood on before this one. */
  let previousStep: StartStep | null = null;
  // A step replaces the act that led to it, and the focus would fall to the page: it goes to the
  // step's heading (`navigation.adoc#keys`). The first step is the page opening, which the
  // navigation places itself.
  $: if (step !== previousStep) {
    const first = previousStep === null || previousStep === 'checking';
    previousStep = step;
    if (!first && step !== 'checking') {
      void keepFocusOffThePage(pageRoot, STEP_CARD);
    }
  }

  /**
   * Whether a draft of the decomposition is shown that can still change. The epic exists by then
   * (`createdId`): the draft was read for it.
   */
  $: draftShown =
    step === 'decomposition' &&
    decomposition !== null &&
    !decompositionCommitted &&
    // A cut that was committed before it was read here, on another device or before a reload, is
    // no draft either.
    decomposition.status !== 'commit' &&
    createdId !== '';
  /**
   * The chat's subject: the draft while one is shown, else the entry the start opened; while the
   * sources are collected the chat is the entry's.
   */
  $: chatTarget = draftShown
    ? ({ kind: 'decomposition', id: createdId } as const)
    : chatTargetOf(entry?.entry_id);
  /** `chat=open` opens the chat; the wizard owns the act that hides it (`navigation.adoc#side-columns`). */
  $: chatOpen = $runtimeStore.chatOpen ?? false;
  /**
   * The chat docks while it is open: the entry's offering rule decides a new open, and a chat that is
   * already docked stays docked when a later source is screened (`entry.chat_available`).
   */
  $: chatDocked =
    chatOpen &&
    chatTarget !== null &&
    (draftShown || chatKeptDocked || (entry?.chat_available ?? false));
  // Latch the continuous session as soon as the rule allows it, so an availability change cannot
  // hide a chat that is open; a hide or a new entry ends the latch.
  $: if (chatOpen && !chatKeptDocked && (entry?.chat_available ?? false)) {
    chatKeptDocked = true;
  }
  $: if (!chatOpen) {
    chatKeptDocked = false;
  }
  // A new entry is a new session: the latch does not carry over from the one before.
  $: if (chatTargetId !== chatTargetIdOf(chatTarget)) {
    chatTargetId = chatTargetIdOf(chatTarget);
    chatKeptDocked = false;
  }

  // The target is an argument, not only a dependency of the statement: a subject change while the
  // chat stays docked must acquire the new entry's store.
  $: if (mounted && chatDocked) ensureChatStore(chatTarget);
  $: if (mounted) chatStore?.setVisible(chatDocked);

  /** The forge and repository the typed issue reference names, for the field's hint. */
  $: issueParsed = referenceOf(issueReference, 'issue', projectRemote);
  $: issueForge = issueParsed ? `${issueParsed.forge} · ${issueParsed.repository}` : undefined;
  $: issueHint =
    issueDeclined && issueDeclined === issueParsed?.repository
      ? $t('start.issue.grant.declined', { repository: issueDeclined })
      : issueForge;

  /** The two choices of the copy-or-move form; _Copy_ is the preselected one. */
  $: documentModeOptions = [
    {
      value: 'copy',
      label: $t('start.documents.mode.copy'),
      description: $t('start.documents.mode.preselected'),
    },
    { value: 'move', label: $t('start.documents.mode.move') },
  ] satisfies RadioOption[];

  /**
   * The step of the entry itself, behind the block of a read that runs or failed: what was typed
   * for it is kept while that block stands in its place, and is still what leaving would lose.
   */
  $: entryStep = stepOf(
    projectId,
    entryId,
    false,
    null,
    state,
    showDecomposition,
    decompositionCommitted,
  );
  /**
   * Whether a reference of ① is on its way into the entry: from the press of its Add, through the
   * read of the project's repository it may wait for, to the answer of its act. It counts as no
   * unsent text, so the step neither goes on nor starts over it: it would be given up unasked.
   */
  $: referenceSubmitting = issueSubmitting || prSubmitting;
  /** Why an act waits while a reference is being added. */
  $: referenceWaitReason = referenceSubmitting ? $t('start.source.adding') : undefined;
  /**
   * Whether text of ① Sources was typed and not added: a description, a reference, the reason for
   * accepting a source. One rule for every form: the text counts whether its form stands open or
   * was closed by "Not now", because it waits behind its kind either way. A reference whose add is
   * under way is being sent and is not counted.
   */
  $: sourceTextTyped =
    descriptionText.trim().length > 0 ||
    (!issueSubmitting && issueReference.trim().length > 0) ||
    (!prSubmitting && prReference.trim().length > 0) ||
    acceptReason.trim().length > 0;
  /** Whether a title, an id or the mark was typed at ② Ready; it stays when the step is left. */
  $: readyTyped = readyTitleTyped || readyTypedId !== null || readyMarkTouched;
  /**
   * Whether the page holds text that was typed and not sent, on every step of an entry that is not
   * started yet: the text of ①, since a start would pass over it, or a title, an id or the mark of
   * ② Ready, which waits for the step also while another one is shown. Leaving then asks first; the
   * entry and its sources wait in the runtime and are never what would be lost.
   */
  $: typedAndNotSent = UNSTARTED_STEPS.has(entryStep) && (sourceTextTyped || readyTyped);

  const descriptionKeyboard = createFormKeyboard(() => void addDescription());
  const issueKeyboard = createFormKeyboard(() => void submitIssue());
  const prKeyboard = createFormKeyboard(() => void submitPullRequest());
  const documentsKeyboard = createFormKeyboard(() => void chooseDocumentsMode(documentsMode));

  /**
   * @returns the step the wizard stands on, derived from what the entry resource holds
   */
  function stepOf(
    project: string | null,
    entryIdent: string | null,
    isLoading: boolean,
    error: string | null,
    resource: StartState | null,
    showsDecomposition: boolean,
    committed: boolean,
  ): StartStep {
    if (project === null && entryIdent === null) return 'no-project';
    if (isLoading) return 'checking';
    if (error !== null) return 'error';
    if (resource?.refusal) return 'refused';
    if (showsDecomposition || committed) return 'decomposition';
    if (committedWork(resource) !== null) return 'started';
    const id = resource?.entry?.state ?? '';
    if (id === 'start-epic.adopt' || id === 'start-epic.adopt-failed') return 'adopt';
    if (id === 'start.choose') return 'choose';
    if (id === 'start.recipe' || id === 'recipe.choose') return 'recipe';
    if (id === 'recipe.parameters') return 'parameters';
    if (isReady(id) || id === 'start.recipe-create') return 'ready';
    return 'sources';
  }

  /**
   * @returns the number of the step the wizard stands on (`1` for ①, `2` for ②, `3` for the
   *   started step, `4` for the epic's decomposition)
   */
  function stepNumber(current: StartStep): number {
    if (current === 'ready') return 2;
    if (current === 'started') return 3;
    if (current === 'decomposition') return 4;
    return 1;
  }

  /** One step of the start's trail, named and marked. */
  interface TrailStep {
    /** The catalogue key of the step's name. */
    key: string;
    /** The step's number, `1` to `4`. */
    number: number;
    /** The mark: the step's number until it is done, then a check. */
    mark: string;
    /** Whether the step is behind the current one. */
    done: boolean;
    /** Whether the step is the one the wizard stands on. */
    active: boolean;
    /** Whether it is the current step, carrying the `start-step` test hook. */
    current: boolean;
  }

  /**
   * @param current the step the wizard stands on
   * @param withDecomposition whether the epic's decomposition is a step of the run
   * @returns every step of the trail, named in order
   */
  function trailStepsOf(current: StartStep, withDecomposition: boolean): TrailStep[] {
    const number = stepNumber(current);
    const trail: TrailStep[] = [
      {
        key: 'start.step.sources',
        number: 1,
        mark: number > 1 ? '✓' : '①',
        done: number > 1,
        active: number === 1,
        current: number === 1,
      },
      {
        key: 'start.step.ready',
        number: 2,
        mark: number > 2 ? '✓' : '②',
        done: number > 2,
        active: number === 2,
        current: number === 2,
      },
      {
        key: 'start.step.started',
        number: 3,
        mark: '✓',
        done: number > 3,
        active: number === 3,
        current: number === 3,
      },
    ];
    if (withDecomposition) {
      trail.push({
        key: 'start.step.decomposition',
        number: 4,
        mark: '③',
        done: number > 4,
        active: number === 4,
        current: number === 4,
      });
    }
    return trail;
  }

  $: trailSteps = trailStepsOf(step, epic);

  /** Whether the contract offers the Back link for this state. */
  function hasBackLink(links: unknown): boolean {
    return (
      Array.isArray(links) &&
      links.some(
        (link) =>
          typeof link === 'object' && link !== null && (link as { id?: unknown }).id === 'back',
      )
    );
  }

  /** Whether the step offers the contract's own Back link; `recipe-create` offers only `create`. */
  $: backShown = hasBackLink(operatorLinks) && step !== 'started';

  /**
   * @param id the entry the start opened
   * @returns the chat's subject, or `null` before an entry exists
   */
  function chatTargetOf(id: string | undefined): ChatTarget | null {
    return id ? { kind: 'entry', id } : null;
  }

  /**
   * @param target the chat's subject
   * @returns the subject's identity, so a new entry is seen as a new session
   */
  function chatTargetIdOf(target: ChatTarget | null): string {
    return target === null ? '' : subjectKeyFor(target);
  }

  /**
   * Holds the entry's chat store and connects it, so a hide and a second open reach the same chat.
   *
   * @param target the chat's subject, the entry the start opened
   */
  function ensureChatStore(target: ChatTarget | null): void {
    if (target === null) return;
    const key = subjectKeyFor(target);
    if (key !== chatStoreKey) {
      if (chatStore !== null) {
        releaseChatStoreByKey(chatStoreKey, chatStore);
      }
      chatStoreKey = key;
      chatStore = chatStoreFor(target);
      chatConnected = null;
      appliedProposal = null;
      chatHiddenReplies = 0;
      chatConnecting = null;
      unsubscribeChat?.();
      unsubscribeChat = null;
      watchAppliedProposal(chatStore, target.kind === 'decomposition');
    }
    const store = chatStore;
    if (store === null || store === chatConnected) return;
    chatConnected = store;
    chatConnecting = store.connect({ turnId: $runtimeStore.chatTurn });
  }

  /**
   * Reads what the chat changed once it applied a proposal — the entry for a description, the draft
   * with its checks for a change to the decomposition — and keeps the count of the replies that
   * arrived while the chat was hidden (`chat.adoc#placement`).
   *
   * @param store the chat store the page holds
   * @param ofDraft whether the chat is about the draft of the decomposition
   */
  function watchAppliedProposal(store: ChatStore, ofDraft: boolean): void {
    unsubscribeChat?.();
    unsubscribeChat = store.subscribe((value) => {
      chatHiddenReplies = value.hiddenReplies;
      if (startFreshChat && value.chat !== null) {
        // An ended chat is not re-shown: opening the start's chat starts the next one.
        startFreshChat = false;
        if (isChatEndedState(value.chat.state)) {
          chatConnecting = store.openNew().then(() => undefined);
        }
      }
      const proposal = value.chat?.proposal;
      if (!proposal || proposal.state !== 'applied' || proposal.turn_id === appliedProposal) {
        return;
      }
      appliedProposal = proposal.turn_id;
      if (ofDraft) {
        // Only the draft on screen is read again: a store still held for a draft the page left
        // never brings its step back.
        if (draftShown) void loadDecomposition();
      } else {
        void refresh();
      }
    });
  }

  /** Releases the chat store the page holds, with its stream and its subscription. */
  function dropChatStore(): void {
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
      chatStoreKey = '';
      chatConnected = null;
      appliedProposal = null;
      chatHiddenReplies = 0;
    }
    unsubscribeChat?.();
    unsubscribeChat = null;
  }

  /** The act that opened the chat, which takes the focus back when the chat is hidden. */
  let chatOpener: HTMLElement | null = null;

  /** Opens the chat of the step in the wizard's side column, replacing the address. */
  function openChat(): void {
    chatOpener = focusedControl();
    setChatOpen(true);
  }

  /** Opens the start's chat, which begins anew. */
  function openStartChat(): void {
    openChat();
    startFreshChat = true;
  }

  /**
   * Hides the chat, replacing the address without `chat`. The act that hid it leaves with it, so
   * the focus returns to the act that opened the chat, or to the chat act of the step where the
   * address opened it; on a narrow window the wizard has returned it already.
   */
  function hideStartChat(): void {
    setChatOpen(false);
    startFreshChat = false;
    void returnFocusAfterChat(
      chatOpener,
      () => pageRoot?.querySelector<HTMLElement>(CHAT_ACT) ?? null,
    );
    chatOpener = null;
  }

  onMount(() => {
    mounted = true;
    if (projectId === null && entryId === null) {
      // Nothing to open: the page shows the error pattern with its act, which is no read.
      loading = false;
      return;
    }
    void load(++entryGeneration);
  });

  $: if (mounted && entryId && entryId !== loadedEntryId) {
    loadedEntryId = entryId;
    unsubscribeEntry?.();
    unsubscribeEntry = null;
    // The chat belongs to the entry it was read for: a new entry never reuses the old store, or a
    // cached transcript or proposal turn could travel to it.
    dropChatStore();
    // What the last creation answered belongs to the entry it was sent for.
    createUnknown = false;
    epicMarkRefusal = null;
    epicMarkErrors = false;
    // A confirmation opened for the entry that was shown does not carry to the one now addressed.
    abandonOpen = false;
    // Nor does its draft: the cut, its read-back and its commit belong to the entry that was shown.
    decomposition = null;
    showDecomposition = false;
    decompositionReadBack = null;
    decompositionError = '';
    decompositionCommitted = false;
    decompositionAgreeChanged = false;
    decompositionThen = null;
    forgetEntryInput();
    void load(nextEntryGeneration());
  }

  /**
   * Starts another generation of the page's entry: another entry, or the same one read anew. The
   * acts that are under way belong to the generation before (`beginAct`), so they hold nothing of
   * this one.
   *
   * @returns the new generation
   */
  function nextEntryGeneration(): number {
    entryGeneration += 1;
    return entryGeneration;
  }

  /** An act of the entry, from the moment it was started. */
  interface EntryAct {
    /** Whether the entry the act was started for is still the one shown. */
    current: () => boolean;
    /** Frees the act; an entry switch has already dropped the held acts, so then it frees none. */
    end: () => void;
  }

  /**
   * Holds the acts of the page for an act of the entry shown now. `busy`, the act's failure and
   * its line belong to that entry: an act that outlasts it neither frees the acts of the entry
   * shown then nor writes its failure there. A read again of the same entry keeps the act held
   * until it answers, while its answers still belong to the generation before.
   *
   * @returns the act, which says whether its entry is still shown and frees its own hold
   */
  function beginAct(): EntryAct {
    const generation = entryGeneration;
    const current = (): boolean => !destroyed && generation === entryGeneration;
    const token = Symbol('start-act');
    runningActs = [...runningActs, token];
    return {
      current,
      end: () => {
        runningActs = runningActs.filter((held) => held !== token);
      },
    };
  }

  /** The text of ① that the person typed, as one value, to tell whether it changed meanwhile. */
  function sourceTextKey(): string {
    return JSON.stringify([
      descriptionText,
      issueReference,
      prReference,
      acceptSourceId,
      acceptReason,
    ]);
  }

  /**
   * Gives up the text of ① that was typed and not added, once the person said so and the step
   * went on: nothing of it is left to ask about. Where the person typed into a field while the act
   * ran, what is newer stays.
   *
   * @param taken what the fields held when the step went on; left out, everything is given up
   */
  function discardSourceText(taken?: {
    descriptionText: string;
    issueReference: string;
    prReference: string;
    acceptSourceId: string;
    acceptReason: string;
  }): void {
    if (!taken || descriptionText === taken.descriptionText) descriptionText = '';
    if (!taken || issueReference === taken.issueReference) issueReference = '';
    if (!taken || prReference === taken.prReference) prReference = '';
    if (
      !taken ||
      (acceptSourceId === taken.acceptSourceId && acceptReason === taken.acceptReason)
    ) {
      acceptSourceId = '';
      acceptReason = '';
    }
    closeSourceForms();
    declinedSourceText = null;
  }

  /**
   * Forgets what was typed, opened and answered for the entry that was shown: the forms of its
   * sources, a question about a repository, the work it created and the last failure.
   */
  function forgetEntryInput(): void {
    closeSourceForms();
    pickerOpen = false;
    documentModeOpen = false;
    grantOpen = false;
    grantRepository = '';
    grantReference = '';
    descriptionText = '';
    issueReference = '';
    issueError = '';
    issueDeclined = '';
    issueSubmitting = false;
    issueSubmittingFor = -1;
    prReference = '';
    prError = '';
    prSubmitting = false;
    prSubmittingFor = -1;
    acceptSourceId = '';
    acceptReason = '';
    declinedSourceText = null;
    lessons = [];
    lessonsFailure = null;
    actionError = '';
    actFailure = null;
    createdId = '';
    createdTitle = '';
    // The state and what was typed at ② Ready: the next entry is applied as a new one.
    lastState = '';
    readyTitleTyped = false;
    readyMarkTouched = false;
    readyTitle = '';
    readyTypedId = null;
    parkedMark = null;
    refusedFreeId = null;
    refusedFreeTitle = null;
    // The acts of the entry before belong to it: they hold nothing of the entry shown now.
    runningActs = [];
  }

  onDestroy(() => {
    destroyed = true;
    // A gate still in flight is cancelled: an entry opened after the operator left addresses no one.
    gateRequest?.abort();
    gateRequest = null;
    unsubscribeEntry?.();
    unsubscribeEntry = null;
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatStore = null;
    }
    unsubscribeChat?.();
    unsubscribeChat = null;
  });

  async function load(generation: number): Promise<void> {
    const requestedEntryId = entryId;
    loading = true;
    loadError = null;
    gateTimedOut = false;
    // Another entry, or the same one opened again on the person's word: its stream starts anew.
    streamReopened = false;
    streamLost = false;
    try {
      if (requestedEntryId) {
        const resource = await apiClient.getEntry(requestedEntryId);
        if (destroyed || generation !== entryGeneration || requestedEntryId !== entryId) return;
        loadedEntryId = requestedEntryId;
        apply(resource);
        const project = resource.start.entry?.project_id ?? '';
        // The top bar titles the start from the store: it follows the entry, whatever kind the tab
        // started last.
        const entryKind = resource.start.entry?.kind;
        if (project || entryKind) {
          runtimeStore.update((current) => ({
            ...current,
            startProjectId: project || current.startProjectId,
            startKind: entryKind ?? current.startKind,
          }));
        }
        subscribeEntry(requestedEntryId);
      } else if (projectId) {
        // The opening call is the setup gate. It carries the gate's own bound beside the client's,
        // so a gate that never answers is the slow case, not a request held for the client's limit.
        // The gate's request is also aborted on destroy and before it is asked again, so one gate at
        // a time is in flight and a left view leaves none behind.
        gateRequest?.abort();
        const controller = new AbortController();
        gateRequest = controller;
        const opened = await apiClient.openEntry(
          projectId,
          { kind },
          AbortSignal.any([controller.signal, AbortSignal.timeout(GATE_BOUND_MS)]),
          GATE_BOUND_MS,
        );
        if (destroyed || generation !== entryGeneration) return;
        apply(opened);
        const id = opened.start.entry?.entry_id;
        if (id) {
          loadedEntryId = id;
          runtimeStore.update((current) => ({ ...current, startEntryId: id }));
          subscribeEntry(id);
        }
      }
      // The page is drawn now: the project's forge reference is read beside it, so a slow explorer
      // read never keeps the gate's spinner on screen. An issue submission waits for this read.
      projectRemoteRead = resolveProjectRepository(
        generation,
        state?.entry?.project_id ?? projectId ?? '',
      );
    } catch (e) {
      if (generation === entryGeneration) {
        loadError = errorCodeOf(e);
        gateTimedOut = requestedEntryId === null && projectId !== null && loadError === 'timeout';
      }
    } finally {
      if (generation === entryGeneration) {
        loading = false;
        if (loadError === null) {
          completedReads += 1;
        }
      }
    }
  }

  /**
   * Reads the project's forge repository from the explorer, so a bare issue number and the
   * grant question compare against `owner/repo`, not the project id.
   */
  async function resolveProjectRepository(generation: number, project: string): Promise<void> {
    projectRemote = null;
    if (!project) return;
    try {
      const explorer = await apiClient.getProjectExplorer();
      if (destroyed || generation !== entryGeneration) return;
      const enrolled = [...explorer.favourites, ...explorer.recent, ...explorer.all_projects].find(
        (candidate) => candidate.project_id === project,
      );
      projectRemote = remoteInfo(enrolled?.remote_url ?? '');
    } catch {
      if (generation === entryGeneration) {
        projectRemote = null;
      }
    }
  }

  function subscribeEntry(id: string): void {
    if (destroyed) return;
    unsubscribeEntry?.();
    // The chat's turns and proposals reach the chat's own store, never this stream: the entry is
    // read again only for what the entry itself holds (`chat.adoc#placement`).
    unsubscribeEntry = apiClient.subscribeEntryEvents(
      id,
      (event) => {
        if (refreshesEntry(event)) {
          void refresh();
        }
      },
      { onEnd: () => void entryStreamEnded(id) },
    );
  }

  /**
   * The runtime refused the entry's stream and it ended itself: the entry is read once more, and the
   * page shows what that read answers. An entry that still stands and is not started gets its
   * stream asked for one more time; an entry whose work is started needs none. When that second
   * stream is refused too, nothing is asked by itself any more, so a runtime that refuses the
   * stream and still serves the entry is not asked in a loop: the page says that it has no live
   * connection, and the notice's act asks again.
   *
   * @param id the entry whose stream ended
   */
  async function entryStreamEnded(id: string): Promise<void> {
    unsubscribeEntry = null;
    if (streamReopened) {
      streamLost = true;
      return;
    }
    const generation = entryGeneration;
    await refresh(true);
    const stands =
      !destroyed &&
      generation === entryGeneration &&
      loadError === null &&
      entry?.entry_id === id &&
      committedWork(state) === null;
    if (stands) {
      streamReopened = true;
      subscribeEntry(id);
    }
  }

  /**
   * Asks for the entry's stream again on the person's word, with one more try of its own, and reads
   * the entry: what changed while no stream reported it is shown, and a read that fails says so.
   * The act leaves with its notice, so the focus goes to the heading of the step.
   */
  function retryEntryStream(): void {
    const id = entry?.entry_id;
    if (!id) return;
    streamLost = false;
    streamReopened = false;
    subscribeEntry(id);
    void refresh(true);
    void keepFocusOffThePage(pageRoot, STEP_CARD);
  }

  /**
   * Reads the entry again and shows it.
   *
   * @param showsFailure whether a read that fails takes the page's error block; left out, a failed
   *   read leaves the shown representation as it is
   */
  async function refresh(showsFailure = false): Promise<void> {
    const target = entry?.entry_id;
    if (!target) return;
    const generation = entryGeneration;
    const read = ++entryReadSeq;
    try {
      const resource = await apiClient.getEntry(target);
      if (
        destroyed ||
        generation !== entryGeneration ||
        // an older read that completes after a newer one has applied must not restore what it saw
        read < appliedEntryRead ||
        resource.start.entry?.entry_id !== target ||
        target !== (entryId ?? target)
      ) {
        return;
      }
      appliedEntryRead = read;
      apply(resource);
    } catch (e) {
      // A read that fails after a newer read or act was applied says nothing of what is shown: it
      // is as stale as an answer of it would be.
      const stale = destroyed || generation !== entryGeneration || read < appliedEntryRead;
      if (showsFailure && !stale) {
        loadError = errorCodeOf(e);
      }
    }
  }

  /**
   * Follows the free id of a taken id: remembered from the answer that refused the taken one,
   * with the title it was proposed under, and forgotten once the runtime proposes another id or
   * another title (an answer without the ready step proposes nothing and forgets nothing). Only a taken id is answered with a free one: an id refused for another reason
   * is still made from the title.
   *
   * @param start the start the runtime answered
   */
  function followFreeId(start: StartState): void {
    // An answer of another step proposes nothing: the id is remembered across a step back to the
    // sources, and the entry that goes takes it along.
    if (!start.ready) return;
    const proposed = start.ready.plan_id ?? null;
    const title = start.ready.title ?? null;
    if (start.commit_refused?.reason === 'plan_id_taken') {
      refusedFreeId = proposed;
      refusedFreeTitle = title;
    } else if (proposed !== refusedFreeId || title !== refusedFreeTitle) {
      refusedFreeId = null;
      refusedFreeTitle = null;
    }
  }

  function apply(resource: StartStateResource): void {
    state = resource.start;
    operatorLinks = resource.links ?? null;
    followFreeId(resource.start);
    const work = committedWork(resource.start);
    if (work !== null) {
      createUnknown = false;
      createdId = work.id;
      createdTitle = work.title;
    }
    const id = resource.start.entry?.state ?? '';
    if (id !== lastState) {
      // What was typed at ② Ready is kept when the step is left and stands again on return.
      if (isReady(lastState) && !isReady(id) && markChoice) {
        const snapshot = markChoice.park();
        if (snapshot?.touched) parkedMark = snapshot;
      }
      lastState = id;
      if (id === 'recipe.parameters') {
        applyParameters(resource.start.entry?.recipe?.parameters ?? []);
      }
    }
    if (isReady(id)) {
      applyReady(resource.start.ready ?? null);
    }
  }

  function applyReady(readyState: StartReadyResource | null): void {
    if (!readyState) return;
    // Each field knows for itself whether it was typed: an id or a mark does not hold the title.
    if (!readyTitleTyped) readyTitle = readyState.title ?? '';
    if (readyState.parameters.length > 0) {
      applyParameters(readyState.parameters);
    }
  }

  function applyParameters(
    list: { name: string; value?: string | null; options: string[] }[],
  ): void {
    const next: Record<string, string> = {};
    for (const parameter of list) {
      next[parameter.name] = parameter.value ?? parameter.options[0] ?? '';
    }
    parameters = next;
  }

  /**
   * @param error the failure an act reported
   * @returns the sentence the operator reads: the one the failure's code stands for, or the act's
   *   own failure text where the failure carries no code
   */
  function messageOf(error: unknown): string {
    return actFailureText(error, $t('system.action.failed'));
  }

  /**
   * @param resource the answer of an entry call
   * @param target the entry the call addressed
   * @param generation the selection generation the call was made under
   * @returns whether the answer may still be applied
   */
  function accepts(resource: StartStateResource, target: string, generation: number): boolean {
    return (
      !destroyed && generation === entryGeneration && resource.start.entry?.entry_id === target
    );
  }

  async function act(link: string, body: Record<string, unknown> = {}): Promise<StartState | null> {
    const target = entry?.entry_id;
    if (!target || (entryId !== null && target !== entryId)) return null;
    const generation = entryGeneration;
    const read = ++entryReadSeq;
    const running = beginAct();
    actionError = '';
    actFailure = null;
    createUnknown = false;
    try {
      const resource = await apiClient.actEntry(target, link, body);
      if (!accepts(resource, target, generation)) {
        return null;
      }
      if (read >= appliedEntryRead) {
        appliedEntryRead = read;
        apply(resource);
      }
      return resource.start;
    } catch (e) {
      // The failure is the act's entry's: where another entry is shown by now, it says nothing there.
      if (running.current()) {
        actFailure = e;
        actionError = messageOf(e);
        await refresh();
      }
      return null;
    } finally {
      running.end();
    }
  }

  /**
   * Puts the focus into the field of the panel a chosen kind opened: the menu that had it closed,
   * and the next thing the person does is fill that field (`navigation.adoc#keys`).
   *
   * @param panel the test id of the panel that opens
   */
  async function focusNewField(panel: string): Promise<void> {
    await tick();
    document.querySelector<HTMLElement>(`[data-testid="${panel}"] :is(textarea, input)`)?.focus();
  }

  /** Closes the form of every kind: one form is open at a time, the one chosen last. */
  function closeSourceForms(): void {
    addDescriptionOpen = false;
    issueOpen = false;
    prOpen = false;
    localOpen = false;
    lessonsOpen = false;
  }

  function addSource(sourceKind: string): void {
    actionError = '';
    // The picker of documents is a dialog over the step, so the form under it stays.
    if (sourceKind !== 'documents') closeSourceForms();
    switch (sourceKind) {
      case 'description':
        addDescriptionOpen = true;
        void focusNewField('description-editor');
        break;
      case 'documents':
        pickerOpen = true;
        break;
      case 'issue':
        issueOpen = true;
        void focusNewField('issue-panel');
        break;
      case 'pull_request':
        prOpen = true;
        void focusNewField('pr-panel');
        break;
      case 'local_changes':
        openLocalChanges();
        break;
      case 'lesson':
        openLessons();
        break;
      default:
        break;
    }
  }

  async function addDescription(): Promise<void> {
    // The key follows the button: neither sends while an act of the entry is on its way.
    if (busy || !descriptionText.trim()) return;
    const result = await act('add_description', { text: descriptionText.trim() });
    if (result) {
      descriptionText = '';
      addDescriptionOpen = false;
    }
  }

  async function removeSource(sourceId: string): Promise<void> {
    await act(`remove:${sourceId}`);
  }

  async function retrySource(sourceId: string): Promise<void> {
    await act(`retry:${sourceId}`);
  }

  /**
   * Accepts a flagged or an unscreened source with the person's reason.
   *
   * @param sourceId the source
   * @param reason the reason typed for it
   * @returns whether the source is accepted now: `false` where the act failed or the entry it
   *   answered with still holds the source unaccepted, so the list keeps the reason in its form
   */
  async function acceptSource(sourceId: string, reason: string): Promise<boolean> {
    const result = await act(`accept:${sourceId}`, { reason });
    const accepted = result?.entry?.sources.find((source) => source.source_id === sourceId);
    return accepted !== undefined && acceptedSource(accepted);
  }

  async function continueToReady(): Promise<void> {
    if (!canContinue || referenceSubmitting) return;
    // Text that was typed and not added does not go on with the step: the person is asked first.
    const leave = (await leaveGuard?.canLeave()) ?? true;
    if (!leave) return;
    // What the person goes on without is fixed when the step goes on: text typed while the act
    // runs is newer than the question and stays.
    const taken = {
      descriptionText,
      issueReference,
      prReference,
      acceptSourceId,
      acceptReason,
    };
    // The text is given up only when the step went on: a refused start keeps it in its field.
    if (await act('start')) discardSourceText(taken);
  }

  /** Goes back one step: the server owns the steps, so Back follows the offered `back` link. */
  async function goBack(): Promise<void> {
    await act('back');
  }

  async function addDocuments(paths: string[], byOthers: boolean): Promise<void> {
    pickerOpen = false;
    const result = await act('pick', { paths, by_others: byOthers });
    if (
      result?.entry?.sources.some(
        (source) => source.kind === 'documents' && source.state === 'checking',
      )
    ) {
      documentsMode = 'copy';
      documentModeOpen = true;
      // The documents wait for this answer: a form that stood open under the picker gives way to
      // the question. What was typed in it stays and is there when its kind is chosen again.
      closeSourceForms();
    }
  }

  async function chooseDocumentsMode(mode: 'copy' | 'move'): Promise<void> {
    if (busy) return;
    const suffix = alwaysDocumentsMode ? '_always' : '';
    documentModeOpen = false;
    await act(`documents_mode:${mode}${suffix}`);
  }

  /**
   * @param reference the typed reference
   * @param kind what the field it was typed in reads, which a bare number is taken for
   * @param remote the project's forge read, named so the caller's reactivity tracks it
   * @returns the reference's parts, or `null` where it names none
   */
  function referenceOf(
    reference: string,
    kind: ForgeReferenceKind,
    remote: RemoteInfo | null = projectRemote,
  ): ReturnType<typeof readForgeReference> {
    return readForgeReference(
      reference,
      kind,
      remote?.repository ?? '',
      remote?.forge ?? 'GitHub',
      remote?.baseUrl ?? 'https://github.com',
    );
  }

  async function submitIssue(): Promise<void> {
    if (busy || issueSubmitting || !issueReference.trim()) return;
    // The reference and the entry belong to the moment the operator submitted: a read that
    // answers later must neither take an edited reference nor post to an entry the view left.
    const target = entry?.entry_id ?? null;
    const reference = issueReference;
    const generation = entryGeneration;
    issueSubmitting = true;
    issueSubmittingFor = generation;
    issueError = '';
    issueDeclined = '';
    try {
      // The comparison needs the project's own repository, so a read still in flight is awaited
      // rather than guessed from the project id.
      await (projectRemoteRead ?? Promise.resolve());
      if (generation !== entryGeneration || target === null || entry?.entry_id !== target) return;
      // An act that started during the wait goes first: the reference stays in its form.
      if (busy) return;
      const parsed = referenceOf(reference, 'issue', projectRemote);
      if (!parsed) {
        // An address of a pull request is no unknown forge: the field says what it is.
        issueError =
          forgeUrlKind(reference) === 'pull_request'
            ? $t('start.issue.is_pull_request')
            : $t('start.cause.unknown_forge');
        return;
      }
      if (!isOwnRepository(parsed.repository)) {
        grantRepository = parsed.repository;
        grantReference = parsed.url;
        grantOpen = true;
        return;
      }
      await addIssue(parsed.url);
    } finally {
      if (issueSubmittingFor === generation) {
        issueSubmitting = false;
        issueSubmittingFor = -1;
      }
    }
  }

  /**
   * @param repository the `owner/repo` of a reference
   * @returns whether it is the project's own repository; where the project names no remote it is
   *   not known to be, so the design's grant question is asked
   */
  function isOwnRepository(repository: string): boolean {
    return projectRemote !== null && repository === projectRemote.repository;
  }

  async function addIssue(reference: string): Promise<void> {
    issueError = '';
    // While the act is under way the reference is being sent: its field is held still, and leaving
    // asks nothing about it. The hold belongs to this entry: another entry's hold is its own.
    const generation = entryGeneration;
    issueSubmitting = true;
    issueSubmittingFor = generation;
    try {
      // The form goes once the issue is in the entry, and its reference with it; after an act that
      // failed it stays with its reference, which leaving then asks about again.
      if (await act('add_issue', { reference })) {
        if (generation === entryGeneration) {
          issueOpen = false;
          issueReference = '';
        }
      }
    } finally {
      if (issueSubmittingFor === generation) {
        issueSubmitting = false;
        issueSubmittingFor = -1;
      }
    }
  }

  function refuseGrant(): void {
    grantOpen = false;
    // The answer is the person's own, so the field says what follows from it and reports no error.
    issueDeclined = grantRepository;
  }

  function grantIssue(): void {
    grantOpen = false;
    void addIssue(grantReference);
  }

  async function submitPullRequest(): Promise<void> {
    if (busy || prSubmitting || !prReference.trim()) return;
    const generation = entryGeneration;
    prSubmitting = true;
    prSubmittingFor = generation;
    prError = '';
    // The reference and the entry belong to the moment the person submitted: a read that answers
    // later must neither take an edited reference nor post to an entry the view left.
    const target = entry?.entry_id ?? null;
    const reference = prReference;
    try {
      // A bare number names the project's own pull request, so a read still in flight is awaited
      // rather than read as a forge this machine does not know.
      await (projectRemoteRead ?? Promise.resolve());
      if (generation !== entryGeneration || target === null || entry?.entry_id !== target) return;
      // An act that started during the wait goes first: the reference stays in its form.
      if (busy) return;
      const parsed = referenceOf(reference, 'pull_request', projectRemote);
      if (!parsed) {
        // An address of an issue is no unknown forge: the field says what it is.
        prError =
          forgeUrlKind(reference) === 'issue'
            ? $t('start.pr.is_issue')
            : $t('start.cause.unknown_forge');
        return;
      }
      // The form goes once the pull request is in the entry: after an act that failed it stays
      // with its reference, which leaving then still asks about.
      if (await act('add_pull_request', { reference: parsed.url })) {
        if (generation === entryGeneration) {
          prOpen = false;
          prReference = '';
        }
      }
    } finally {
      if (prSubmittingFor === generation) {
        prSubmitting = false;
        prSubmittingFor = -1;
      }
    }
  }

  /**
   * Puts the focus on the heading of the panel a kind opened, whose content is still being read:
   * the menu that had the focus closed, and the panel is where the person goes on.
   *
   * @param panel the test id of the panel
   */
  async function focusPanel(panel: string): Promise<void> {
    await tick();
    document.querySelector<HTMLElement>(`[data-testid="${panel}"] h3`)?.focus();
  }

  function openLocalChanges(): void {
    localOpen = true;
    void focusPanel('local-changes-panel');
  }

  async function addLocalChanges(previewId: string | undefined): Promise<void> {
    localOpen = false;
    await act('add_local_changes', { preview_id: previewId });
  }

  function openLessons(): void {
    lessonsOpen = true;
    void focusPanel('lessons-panel');
    void readLessons();
  }

  /** Reads the lessons no plan has taken yet, for the entry that is addressed now. */
  async function readLessons(): Promise<void> {
    // The entry the read is for: an answer that returns to another entry is not its list.
    const generation = entryGeneration;
    const read = ++lessonsRead;
    const current = (): boolean =>
      !destroyed && generation === entryGeneration && read === lessonsRead;
    lessonsLoading = true;
    lessonsFailure = null;
    try {
      const list = await apiClient.getUnclaimedLessons(currentProject);
      if (current()) lessons = list;
    } catch (e) {
      if (current()) lessonsFailure = errorCodeOf(e);
    } finally {
      if (current()) lessonsLoading = false;
    }
  }

  async function chooseLesson(lesson: UnclaimedLessonSummary): Promise<void> {
    lessonsOpen = false;
    await act('add_lesson', { lesson_id: lesson.lesson_id });
  }

  async function chooseRecipe(recipe: RecipeRef): Promise<void> {
    await act(`choose:${recipe.key}`);
  }

  async function continueFromParameters(): Promise<void> {
    await act('set', { parameters });
  }

  /** Ends the live chat, if there is one; an ended chat is never ended twice. */
  async function endLiveChat(): Promise<void> {
    // An open a press started is settled first, so a chat the runtime opened is not left behind.
    if (chatConnecting !== null) {
      await chatConnecting.catch(() => undefined);
      chatConnecting = null;
    }
    const store = chatStore;
    if (store === null) return;
    const current = get(store).chat;
    if (current === null || isChatEndedState(current.state)) return;
    await store.end().catch(() => undefined);
  }

  async function create(): Promise<void> {
    // Nothing starts without a title: Enter in the empty field is the same press as the act.
    if (!entry?.entry_id || busy || referenceSubmitting || readyTitleMissing) return;
    // The entry the press was made on: the waits below can outlast it, and a start that waited
    // for one entry's proposal is never sent to the entry that was opened meanwhile.
    const pressedOn = entry.entry_id;
    const generation = entryGeneration;
    const stillPressedOn = (): boolean =>
      !destroyed && generation === entryGeneration && entry?.entry_id === pressedOn;
    // Text of ① that is still not added (the step went on from elsewhere, or by a way that never
    // asked) does not go into the work, and the start does not go on over it unasked. The same
    // text was already given up once when the person confirmed it, so a refused start asks no more.
    const sourceKey = sourceTextKey();
    if (sourceTextTyped && declinedSourceText !== sourceKey) {
      const leave = (await leaveGuard?.canLeave()) ?? true;
      if (!leave || !stillPressedOn() || busy) return;
      declinedSourceText = sourceTextKey();
    }
    // Reading the mark and ending the chat hold the acts, so a second press cannot start twice.
    const waiting = beginAct();
    let mark: IdentityMarkRecord | null | undefined;
    try {
      // `undefined` without a mark field (the proposal could not be read), `null` for no pair.
      mark = epic ? await markChoice?.settled() : undefined;
      if (!stillPressedOn()) return;
      if (mark === null) {
        // The letters are no pair: the field names it and nothing is started.
        epicMarkErrors = true;
        return;
      }
      epicMarkErrors = false;
      await endLiveChat();
    } finally {
      waiting.end();
    }
    if (!stillPressedOn()) return;
    const body: Record<string, unknown> = { title: readyTitle };
    // An id the person typed is sent; a free id the runtime proposed after refusing a taken one is
    // sent too while the field still shows it, so the work gets the id it read. Without either the
    // runtime makes the id from the title, so a changed title starts under no id of the title before.
    let idToSend = readyTypedId?.trim() ?? '';
    // The field still shows the runtime's free id only while the person has not typed into it: an
    // emptied field sends no id, so the work never gets an id the screen does not show.
    if (
      readyTypedId === null &&
      ready?.id_editable &&
      ready.plan_id &&
      ready.plan_id === refusedFreeId
    ) {
      const showsProposal =
        !ready.id_from_title ||
        (readyTitle.trim() !== '' &&
          (ready.title === null ||
            ready.title === undefined ||
            readyTitle.trim() === ready.title.trim()));
      if (showsProposal) idToSend = ready.plan_id;
    }
    if (ready?.id_editable && idToSend) {
      body[epic ? 'epic_slug' : 'plan_slug'] = idToSend;
    }
    // The mark travels with the start: `create` takes it as `mark`, and no second act sets it.
    if (mark) body.mark = mark;
    epicMarkRefusal = null;
    const result = await act('create', body);
    if (!result) {
      const refusal = identityMarkRefusalOf(actFailure);
      if (refusal && stillPressedOn()) {
        // Nothing was created. The field names the holder and the free pairs, in place of the line
        // of a failed act.
        epicMarkRefusal = refusal;
        actionError = '';
      }
      return;
    }
    if (result.commit_refused) {
      // Nothing was created: the step stands with the cause. What was typed stays, but an id that was
      // itself refused gives way to the free one the runtime proposes, which is not a typed one.
      if (refusesId(result.commit_refused)) readyTypedId = null;
      return;
    }
    if (committedWork(result) === null) {
      createUnknown = true;
      return;
    }
    // The work is started: text of ① the person chose to start without is given up with the entry.
    discardSourceText();
  }

  async function abandon(): Promise<void> {
    abandonOpen = false;
    await endLiveChat();
    // The route is left only once the entry is gone: a failed act names its failure on the step,
    // and the operator stays where the entry still is.
    const result = await act('abandon');
    if (result) {
      // The entry is gone and what was typed for it with it: this leave is meant and asks nothing.
      forgetEntryInput();
      await tick();
      navigateTo('projects');
    }
  }

  function follow(): void {
    if (epic) {
      openEpicView(createdId);
    } else {
      openPlanView(createdId);
    }
  }

  async function adoptEpic(epicId: string): Promise<void> {
    // The answered state is shown as it is: the started step for a committed epic, the ledger's
    // failure for one that could not be adopted.
    await act(`adopt:${epicId}`);
  }

  /**
   * The order of the answers that bring the draft: of the reads and of the instructions alike.
   * A revision orders two cuts; within one revision, which an instruction keeps, only a request
   * sent after the shown cut had arrived is the later one.
   */
  const cutOrder = createCutOrder();
  /** Counts the cuts that were shown: a read that fails after a newer one says nothing of it. */
  let cutsShown = 0;
  /**
   * Whether the error beside the draft is of a read of it: a draft that an answer brings after
   * the failure is newer than that read, and the error goes with it. An act's failure stays.
   */
  let decompositionErrorOfRead = false;

  /**
   * Shows the cut an answer brought where it is the later one. Where nothing orders it against
   * the cut that is shown, the page keeps what it shows and reads the cut again: that read is sent
   * after both.
   *
   * @param arrived the cut the answer brought
   * @param sent the mark the request took when it was sent
   * @returns whether the cut is shown now
   */
  function takeCut(arrived: EpicDecomposition, sent: number): boolean {
    const verdict = cutOrder.judge(decomposition, arrived, sent);
    if (verdict === 'replace') {
      decomposition = arrived;
      cutsShown += 1;
      if (decompositionErrorOfRead) {
        decompositionError = '';
        decompositionErrorOfRead = false;
      }
      return true;
    }
    if (verdict === 'read-again') void loadDecomposition();
    return false;
  }

  /**
   * Says why an act on the draft failed. The line is the act's own: no later draft takes it away.
   *
   * @param failure what the act threw
   */
  function decompositionActFailed(failure: unknown): void {
    decompositionError = messageOf(failure);
    decompositionErrorOfRead = false;
  }

  async function loadDecomposition(): Promise<void> {
    showDecomposition = true;
    decompositionError = '';
    // The epic and the entry the read is for: an answer that returns to another one is dropped.
    // The entry is the addressed one, by its generation: the entry that is shown still names the
    // one before while the read of the addressed one is on its way.
    const forEpic = createdId;
    const generation = entryGeneration;
    const current = (): boolean =>
      !destroyed && generation === entryGeneration && createdId === forEpic;
    const sent = cutOrder.sent();
    const shownBefore = cutsShown;
    try {
      const read = await apiClient.getDecomposition(currentProject, forEpic);
      if (!current()) return;
      // An older cut than the one shown is dropped, whichever answer arrived first; one that
      // nothing orders against the shown one is read again.
      if (!takeCut(read, sent)) return;
      if (
        read.status === 'commit' &&
        chatStoreKey === subjectKeyFor({ kind: 'decomposition', id: createdId })
      ) {
        // The cut is committed and no draft any more: the store of its chat goes before the
        // page turns to another one, and the address stops naming the chat that was the draft's.
        dropChatStore();
        if (!destroyed && chatOpen) setChatOpen(false);
      }
    } catch (e) {
      // A read that fails after a newer answer brought the draft is overtaken: its failure says
      // nothing about the draft that is shown.
      if (!current() || cutsShown !== shownBefore) return;
      decompositionError = messageOf(e);
      decompositionErrorOfRead = true;
    }
  }

  /**
   * Sends an instruction to the draft and reads its change back.
   *
   * @param planId the plan the instruction is about, or `null` for a new plan or a new draft
   * @param instruction the person's words
   * @param action what the instruction asks for
   * @returns whether the runtime took the instruction: a refusal leaves the words in their form
   */
  async function instructDecomposition(
    planId: string | null,
    instruction: string,
    action: 'edit' | 'add' | 'rewrite' = planId ? 'edit' : 'add',
  ): Promise<boolean> {
    // The acts are held for the entry shown now, and freed only while it is still shown.
    const running = beginAct();
    decompositionError = '';
    // The entry the instruction is for: an answer that returns to another entry changes nothing
    // there.
    const generation = entryGeneration;
    try {
      // The cut the instruction starts from: a removal or an addition is found by walking it and
      // the answer, so a null-plan instruction reads its changed plan back too.
      const beforeCut = decomposition;
      const sent = cutOrder.sent();
      const result = await apiClient.instructDecomposition(currentProject, createdId, {
        plan_id: planId,
        instruction,
        action,
      });
      if (destroyed || generation !== entryGeneration) return false;
      // The answer of an instruction that a newer cut overtook does not replace that cut.
      takeCut(result, sent);
      let changed: ChangedPlan | null = null;
      if (planId) {
        changed = {
          planId,
          before: beforeCut ? planOf(beforeCut, planId) : null,
          after: planOf(result, planId),
          beforeCut: beforeCut ?? null,
          afterCut: result,
        };
      } else if (beforeCut) {
        const moved = changedPlan(beforeCut, result);
        if (moved) {
          // A plan moved to another workstream keeps both cuts beside its old and new side.
          changed = { ...moved, beforeCut, afterCut: result };
        } else if (cutChanged(beforeCut, result)) {
          // An instruction that changed only a workstream still has a read-back, so _Accept_ runs
          // the checks on the changed draft.
          changed = {
            planId: '',
            before: null,
            after: null,
            beforeCut,
            afterCut: result,
          };
        }
      }
      if (changed) {
        decompositionReadBack = changed;
      }
      return true;
    } catch (e) {
      if (destroyed || generation !== entryGeneration) return false;
      decompositionActFailed(e);
      return false;
    } finally {
      running.end();
    }
  }

  function discardReadBack(): void {
    decompositionReadBack = null;
    void loadDecomposition();
  }

  /**
   * Runs the server's checks on the draft and shows the checked draft where it is the later one.
   * The one path to the checks: _Accept_ of a read-back and _Agree_ both go through it.
   *
   * @param generation the entry the check is for
   * @returns the checked draft, or `null` where the answer returned to another entry
   */
  async function checkedDraft(generation: number): Promise<EpicDecomposition | null> {
    const sent = cutOrder.sent();
    const checked = await apiClient.checkDecomposition(currentProject, createdId);
    if (destroyed || generation !== entryGeneration) return null;
    takeCut(checked, sent);
    return checked;
  }

  /**
   * Accepts the read-back and goes on to the checks (`starting-work.adoc#decomposition`), as the
   * epic's own page does: an edit can resolve a failing check or cause one, and only a check says
   * which, so _Agree_ and the line beside it follow the edited draft, not the one before it.
   */
  async function acceptReadBack(): Promise<void> {
    // The acts are held for the entry shown now, and freed only while it is still shown.
    const running = beginAct();
    decompositionError = '';
    // The entry the check is for: an answer that returns to another entry changes nothing there.
    const generation = entryGeneration;
    try {
      // The read-back stays open until the check has answered: a check that fails leaves it so
      // _Accept_ can be pressed again.
      const checked = await checkedDraft(generation);
      if (destroyed || generation !== entryGeneration) return;
      if (checked !== null) decompositionReadBack = null;
    } catch (e) {
      if (destroyed || generation !== entryGeneration) return;
      decompositionActFailed(e);
    } finally {
      running.end();
    }
  }

  /**
   * Agrees to the draft on screen. Only the draft the person sees is committed
   * (`starting-work.adoc#decomposition`): the draft is checked first, and where the checked draft
   * holds other plans than the one shown at the click, it is shown, one line says so, and nothing
   * is committed until the person agrees to what is shown now. A read that answered while the
   * check was under way keeps the page; the agreement then stands where the checked plans are
   * those of the click and those on the page.
   *
   * @param agreedTo the draft as it stood at the click
   */
  async function commitDecomposition(agreedTo: EpicDecomposition): Promise<void> {
    // The acts are held for the entry shown now, and freed only while it is still shown.
    const running = beginAct();
    decompositionError = '';
    decompositionAgreeChanged = false;
    // The entry the commit is for: an answer that returns to another entry changes nothing there.
    const generation = entryGeneration;
    try {
      const checked = await checkedDraft(generation);
      if (checked === null) return;
      if (!agreedCutStands(agreedTo, checked, decomposition)) {
        decompositionAgreeChanged = true;
        return;
      }
      // A check that fails now holds the act back as the draft's own checks do: it is on screen,
      // or the draft on screen, which a read brought meanwhile, shows one of its own.
      if (failingChecks(checked).length > 0 || failingChecks(decomposition).length > 0) return;
      await apiClient.commitDecomposition(currentProject, createdId);
      if (destroyed || generation !== entryGeneration) return;
      decompositionCommitted = true;
      void readWhatFollows(generation, decomposition);
      // A committed draft has no chat: its store and its stream go, and the address stops naming
      // a chat.
      dropChatStore();
      if (chatOpen) setChatOpen(false);
    } catch (e) {
      if (destroyed || generation !== entryGeneration) return;
      decompositionActFailed(e);
    } finally {
      running.end();
    }
  }

  /**
   * Reads the epic whose cut was agreed, for the line after `committed`; what the line says is the
   * one rule of `whatFollowsTheCommit`, which the decomposition's own page reads too. A failed read
   * leaves the line out.
   *
   * @param generation the entry the commit was for
   * @param cut the agreed draft
   */
  async function readWhatFollows(generation: number, cut: EpicDecomposition | null): Promise<void> {
    if (cut === null) return;
    try {
      const epic = await apiClient.getEpicResource(createdId);
      if (destroyed || generation !== entryGeneration) return;
      decompositionThen = whatFollowsTheCommit(epic, cut);
    } catch {
      // The cut is committed; what the epic does next is said on the epic.
    }
  }

  /**
   * The replies the act of the draft's chat counts: those that arrived while that chat was hidden.
   * Until the draft's chat was opened the page still holds the store of the entry's chat, whose
   * replies are not the draft's.
   */
  $: draftChatReplies =
    chatStoreKey === subjectKeyFor({ kind: 'decomposition', id: createdId })
      ? chatHiddenReplies
      : 0;

  type Refusal = NonNullable<StartState['refusal']>;

  /**
   * @param refusal the gate's refusal the start opened on
   * @returns what is missing, for the machine or for the project
   */
  function refusalText(refusal: Refusal): string {
    return refusal.reason === 'machine_not_onboarded'
      ? $t('start.gate.machine', { need: refusal.need ?? '' })
      : $t('start.gate.project', {
          project: refusal.project_id ?? currentProject,
          need: refusal.need ?? '',
        });
  }

  /**
   * Goes on where the refusal is fixed: the machine's onboarding, or the project's.
   *
   * @param refusal the gate's refusal the start opened on
   */
  function openRefusalAction(refusal: Refusal): void {
    if (refusal.reason === 'machine_not_onboarded') {
      navigateTo('onboarding');
    } else {
      openProjectOnboarding(null, refusal.project_id ?? currentProject);
    }
  }

  function recipeUnavailable(recipe: RecipeRef): boolean {
    return recipe.parameters.some((parameter) => !parameter.available);
  }
</script>

{#snippet sidePane()}
  <div class="start-view__chat" data-testid="start-chat">
    {#if chatStore}
      <Chat
        subject={draftShown
          ? {
              kind: 'decomposition' as const,
              id: createdId,
              title: createdTitle || createdId,
            }
          : {
              kind: 'entry' as const,
              id: entry?.entry_id ?? '',
              title: entry?.title || entry?.entry_id || '',
            }}
        project={currentProject || null}
        scope={draftShown ? 'draft' : 'entry'}
        archive={false}
        store={chatStore}
        turnId={$runtimeStore.chatTurn}
        hideAct={false}
        onhide={hideStartChat}
      />
    {/if}
  </div>
{/snippet}

<!-- A step that goes on passes over the text of ① only: what was typed at ② goes along. -->
<UnsavedChangesGuard
  bind:this={leaveGuard}
  dirty={typedAndNotSent}
  dirtyWhenClosing={sourceTextTyped}
  closes="step"
/>

<div
  class="start-view"
  class:start-view--chat={chatDocked}
  data-testid="start-view"
  bind:this={pageRoot}
>
  {#if streamLost && step !== 'error'}
    <ErrorState
      code="entry_stream_offline"
      actionLabel={$t('web.stream.retry')}
      onAct={retryEntryStream}
      compact
      titleLevel={2}
    />
  {/if}
  <WizardPage
    sideOpen={chatDocked}
    onHideSide={hideStartChat}
    side={entry !== null ? sidePane : undefined}
  >
    <div slot="steps" class="start-view__steps" data-testid="start-step-trail">
      <h1 class="start-view__title">
        {$t(
          currentProject
            ? epic
              ? 'start.epic.title'
              : 'start.plan.title'
            : epic
              ? 'start.epic.title.loading'
              : 'start.plan.title.loading',
          currentProject ? { project: currentProject } : {},
        )}
      </h1>
      {#if step !== 'no-project' && step !== 'checking' && step !== 'error' && step !== 'refused'}
        <span class="start-view__marks">
          {#each trailSteps as trailStep (trailStep.number)}
            {#if trailStep.number > 1}<span aria-hidden="true">─</span>{/if}
            <span
              class="start-view__trail-step"
              class:start-view__trail-step--active={trailStep.active}
              class:start-view__trail-step--done={trailStep.done}
              aria-current={trailStep.current ? 'step' : undefined}
            >
              <span
                class="start-view__mark"
                class:start-view__mark--active={trailStep.active}
                class:start-view__mark--done={trailStep.done}
                aria-hidden="true">{trailStep.mark}</span
              >
              <span
                class="start-view__step"
                data-testid={trailStep.current ? 'start-step' : undefined}>{$t(trailStep.key)}</span
              >
            </span>
          {/each}
        </span>
      {/if}
    </div>

    {#if step === 'no-project'}
      <div class="start-view__empty" data-testid="start-no-project">
        <EmptyState
          title={$t('common.error.no_project_to_start.title')}
          message={$t('common.error.no_project_to_start.fix')}
          actionLabel={$t('start.gate.choose_project')}
          onAct={() => navigateTo('projects')}
          titleLevel={2}
          testid="start-no-project-empty"
        />
      </div>
    {:else if step === 'checking'}
      <div class="start-view__loading" data-testid="start-loading">
        <div class="start-view__gate-check" data-testid="start-gate-checking">
          <Spinner label={$t('start.gate.checking')} />
          <p class="start-view__status">{$t('start.gate.checking')}</p>
        </div>
      </div>
    {:else if step === 'error'}
      <div class="start-view__error" data-testid="start-error">
        {#if loadError === 'timeout' && gateTimedOut}
          <p class="start-view__gate" data-testid="start-gate-cause">
            {$t('start.gate.slow', { seconds: GATE_BOUND_MS / 1000 })}
          </p>
        {/if}
        <ErrorState
          code={loadError}
          params={{ project_id: currentProject || '…' }}
          titleLevel={2}
          announce={loadError === 'timeout' || completedReads > 0 || retried}
        />
      </div>
    {:else if step === 'refused' && state?.refusal}
      {@const refusal = state.refusal}
      <section class="start-view__panel" data-testid="start-refused">
        <h2 class="start-view__subtitle">
          {$t('start.gate.title', {
            scope: refusal.reason === 'machine_not_onboarded' ? 'machine' : 'project',
          })}
        </h2>
        <p class="start-view__gate">{refusalText(refusal)}</p>
      </section>
    {:else if step === 'choose'}
      <section class="start-view__panel" data-testid="start-choose">
        <h2 class="start-view__subtitle">{$t('start.choose.title')}</h2>
        <div class="start-view__choices">
          <!-- The two ways on stand in the foot of the card, as every way on from a step does. -->
          <div class="start-view__choice" data-testid="choice-sources">
            <h3 class="start-view__card-title">{$t('start.mode.sources')}</h3>
          </div>
          <div class="start-view__choice" data-testid="choice-recipe">
            <h3 class="start-view__card-title">{$t('start.mode.recipe')}</h3>
            {#if recipes.length === 0}
              <p class="start-view__hint">
                {$t('start.choose.no_recipe', { project: currentProject })}
              </p>
            {/if}
          </div>
        </div>
      </section>
    {:else if step === 'recipe'}
      <section class="start-view__panel" data-testid="start-recipe">
        <h2 class="start-view__subtitle">{$t('start.recipe.choose.title')}</h2>
        {#if recipes.length === 0}
          <p class="start-view__hint">
            {$t('start.choose.no_recipe', { project: currentProject })}
          </p>
        {:else}
          <ul class="start-view__recipes list-rows">
            {#each recipes as recipe (recipe.key)}
              <li class="start-view__recipe list-row" data-testid={`recipe-${recipe.key}`}>
                <span class="start-view__recipe-name">{recipe.name}</span>
                <span class="start-view__recipe-description">{recipe.description}</span>
                <span class="start-view__recipe-origin">
                  {$t('start.recipe.from', { origin: recipe.origin })}
                </span>
                {#if recipeUnavailable(recipe)}
                  <span class="start-view__error" data-testid={`recipe-unavailable-${recipe.key}`}>
                    {#each recipe.parameters.filter((one) => !one.available) as parameter (parameter.name)}
                      <span class="start-view__recipe-reason">
                        {$t('start.recipe.no_option', {
                          parameter: parameter.name,
                          reason: parameter.reason ?? $t('start.recipe.no_module'),
                        })}
                      </span>
                    {/each}
                  </span>
                {/if}
                <span class="start-view__recipe-act">
                  <Button
                    variant="secondary"
                    data-testid={`recipe-choose-${recipe.key}`}
                    disabled={busy || recipeUnavailable(recipe)}
                    on:click={() => void chooseRecipe(recipe)}
                  >
                    {$t('start.recipe.use', { recipe: recipe.name })}
                  </Button>
                </span>
              </li>
            {/each}
          </ul>
        {/if}
      </section>
    {:else if step === 'parameters'}
      <RecipeReadyView
        mode="parameters"
        recipe={entry?.recipe ?? null}
        parameters={entry?.recipe?.parameters ?? []}
        kind={epic ? 'epic' : 'plan'}
        {busy}
        onParameter={(name, value) => (parameters = { ...parameters, [name]: value })}
      />
    {:else if step === 'ready'}
      <RecipeReadyView
        mode="ready"
        recipe={ready?.recipe ?? null}
        parameters={ready?.parameters ?? []}
        sources={entry?.sources ?? []}
        planId={ready?.plan_id ?? ''}
        typedId={readyTypedId}
        idEditable={ready?.id_editable ?? true}
        idFromTitle={ready?.id_from_title ?? false}
        title={readyTitle}
        proposedTitle={ready?.title ?? ''}
        proposedIdFree={refusedFreeId !== null && ready?.plan_id === refusedFreeId}
        kind={epic ? 'epic' : 'plan'}
        epicAutoStart={ready?.epic_auto_start ?? null}
        epicAutoStartOrigin={ready?.epic_auto_start_origin ?? null}
        parallelizationScope={ready?.parallelization_scope ?? null}
        overlapMaxFiles={ready?.overlap_max_files ?? null}
        {busy}
        onTitle={(value) => {
          readyTitleTyped = true;
          readyTitle = value;
        }}
        onId={(value) => {
          readyTypedId = value;
        }}
        onSubmit={create}
      />
      {#if epic && currentProject}
        <!-- A field of the mark the person changed is unsaved text of this step. The proposal the
             page writes into the fields raises no event, so it is never counted as an edit. -->
        <section
          class="start-view__identity"
          data-testid="ready-mark"
          on:input={() => (readyMarkTouched = true)}
          on:change={() => (readyMarkTouched = true)}
        >
          <h3 class="start-view__identity-title">{$t('common.mark.title')}</h3>
          <IdentityMarkChoice
            bind:this={markChoice}
            subject="epic"
            projectId={currentProject}
            title={readyTitle}
            restored={parkedMark}
            refusal={epicMarkRefusal}
            showErrors={epicMarkErrors}
            disabled={busy}
            testid="ready-mark-field"
          />
        </section>
      {/if}
      {#if ready?.landing && ready.landing === 'landing.files'}
        <p class="start-view__hint" data-testid="ready-landing">
          {$t('start.sources.local_changes_landing', { landing: displayUnit(ready.landing, $t) })}
        </p>
      {/if}
    {:else if step === 'started'}
      <section class="start-view__panel" data-testid="start-started">
        <p class="start-view__started" data-testid="started-title">
          {$t('start.started.title', { name: createdTitle || createdId })}
        </p>
      </section>
    {:else if step === 'decomposition'}
      {#if decompositionCommitted}
        <section class="start-view__panel" data-testid="decomposition-committed">
          <p>{$t('start.decomposition.committed')}</p>
          {#if decompositionThen}
            <p class="start-view__hint" data-testid="decomposition-then">
              {$t('start.decomposition.then', { ...decompositionThen })}
            </p>
          {/if}
        </section>
      {:else if decomposition}
        <DecompositionReviewView
          {decomposition}
          project={currentProject || undefined}
          readBack={decompositionReadBack}
          {busy}
          onInstruct={instructDecomposition}
          onAccept={() => void acceptReadBack()}
          onInstructAgain={() => {
            // The form opens with the words sent last and sends nothing by itself.
            decompositionReadBack = null;
          }}
          onDiscard={discardReadBack}
          onDraftAgain={(instruction) => instructDecomposition(null, instruction, 'rewrite')}
          onAgree={commitDecomposition}
          onChat={openChat}
          chatCount={draftChatReplies}
        />
        {#if decompositionAgreeChanged}
          <p class="start-view__hint" role="status" data-testid="decomposition-agree-changed">
            {$t('decomposition.agree_changed')}
          </p>
        {/if}
        {#if decompositionError}
          <p class="start-view__error" role="alert" data-testid="decomposition-error">
            {decompositionError}
          </p>
        {/if}
      {:else if decompositionError}
        <div class="start-view__error" data-testid="decomposition-error">
          <p role="alert">{decompositionError}</p>
          <Button
            variant="secondary"
            data-testid="decomposition-retry"
            on:click={() => void loadDecomposition()}
          >
            {$t('common.action.retry')}
          </Button>
        </div>
      {:else}
        <p class="start-view__status" data-testid="decomposition-loading">
          {$t('start.decomposition.drafting', { workstream: '' })}
        </p>
      {/if}
    {:else if step === 'adopt'}
      <EpicAdoptView
        epics={entry?.adoptable_epics ?? []}
        failure={state?.adoption_failure ?? entry?.adoption_failure ?? null}
        projectId={currentProject}
        {busy}
        onAdopt={(epicId) => void adoptEpic(epicId)}
        onNew={() => void act('new')}
        onRetry={() => void act('retry')}
        onAbandon={() => (abandonOpen = true)}
      />
    {:else}
      <section class="start-view__sources" data-testid="start-sources-step">
        <h2 class="start-view__subtitle" data-testid="sources-title">
          {$t('start.sources.title', { kind: epic ? 'epic' : 'plan' })}
        </h2>

        <SourceList
          sources={entry?.sources ?? []}
          offers={entry?.kind_offers ?? []}
          projectSettingsHref={currentProject
            ? `/projects/${encodeURIComponent(currentProject)}?tab=setup`
            : ''}
          chatAvailable={entry?.chat_available ?? false}
          chatDisabledReason={entry?.chat_disabled_reason ?? ''}
          chatCount={chatHiddenReplies}
          bind:acceptSourceId
          bind:acceptReason
          {busy}
          onAdd={addSource}
          onRemove={removeSource}
          onRetry={retrySource}
          onAccept={acceptSource}
          onChat={openStartChat}
        />

        {#if addDescriptionOpen || (noSourceYet && !otherFormOpen)}
          <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
          <form
            class="start-view__panel"
            data-testid="description-editor"
            on:submit|preventDefault={() => void addDescription()}
            on:keydown={descriptionKeyboard.keydown}
            on:keyup={descriptionKeyboard.keyup}
            on:compositionend={descriptionKeyboard.compositionend}
          >
            <h3 class="start-view__card-title">{$t('start.source.description')}</h3>
            <TextArea
              label={$t('start.field.prompt')}
              bind:value={descriptionText}
              disabled={busy}
              rows={4}
              testid="description-input"
              dictation={{ project: currentProject || undefined }}
              onkeydown={(event) => handleTextAreaKeyDown(event, () => void addDescription())}
            />
            <div class="start-view__actions">
              <Button
                type="submit"
                variant="secondary"
                data-testid="description-add"
                aria-label={`${$t('start.source.add_act')} ${$t('start.source.description')}`}
                disabled={busy || !descriptionText.trim()}
              >
                {$t('start.source.add_act')}
              </Button>
              {#if !noSourceYet}
                <Button variant="ghost" on:click={closeSourceForms}>
                  {$t('start.source.not_now')}
                </Button>
              {/if}
            </div>
          </form>
        {/if}

        {#if issueOpen}
          <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
          <form
            class="start-view__panel"
            data-testid="issue-panel"
            on:submit|preventDefault={() => void submitIssue()}
            on:keydown={issueKeyboard.keydown}
            on:keyup={issueKeyboard.keyup}
            on:compositionend={issueKeyboard.compositionend}
          >
            <h3 class="start-view__card-title">{$t('start.source.issue')}</h3>
            <TextField
              label={$t('start.issue.field')}
              bind:value={issueReference}
              hint={issueHint}
              error={issueError}
              readonly={issueSubmitting}
              testid="issue-input"
            />
            <div class="start-view__actions">
              <Button
                type="submit"
                variant="secondary"
                data-testid="issue-submit"
                aria-label={`${$t('start.source.add_act')} ${$t('start.source.issue')}`}
                disabled={busy || issueSubmitting || !issueReference.trim()}
                disabledReason={issueSubmitting
                  ? referenceWaitReason
                  : issueReference.trim()
                    ? undefined
                    : $t('start.source.type_reference')}
              >
                {$t('start.source.add_act')}
              </Button>
              <Button variant="ghost" on:click={closeSourceForms}>
                {$t('start.source.not_now')}
              </Button>
            </div>
          </form>
        {/if}

        {#if prOpen}
          <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
          <form
            class="start-view__panel"
            data-testid="pr-panel"
            on:submit|preventDefault={() => void submitPullRequest()}
            on:keydown={prKeyboard.keydown}
            on:keyup={prKeyboard.keyup}
            on:compositionend={prKeyboard.compositionend}
          >
            <h3 class="start-view__card-title">{$t('start.source.pull_request')}</h3>
            <TextField
              label={$t('start.pr.field')}
              bind:value={prReference}
              error={prError}
              readonly={prSubmitting}
              testid="pr-input"
            />
            <div class="start-view__actions">
              <Button
                type="submit"
                variant="secondary"
                data-testid="pr-submit"
                aria-label={`${$t('start.source.add_act')} ${$t('start.source.pull_request')}`}
                disabled={busy || prSubmitting || !prReference.trim()}
                disabledReason={prSubmitting
                  ? referenceWaitReason
                  : prReference.trim()
                    ? undefined
                    : $t('start.source.type_reference')}
              >
                {$t('start.source.add_act')}
              </Button>
              <Button variant="ghost" on:click={closeSourceForms}>
                {$t('start.source.not_now')}
              </Button>
            </div>
          </form>
        {/if}

        {#if documentsQuestionShown}
          <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
          <form
            class="start-view__panel"
            data-testid="documents-mode"
            on:submit|preventDefault={() => void chooseDocumentsMode(documentsMode)}
            on:keydown={documentsKeyboard.keydown}
            on:keyup={documentsKeyboard.keyup}
            on:compositionend={documentsKeyboard.compositionend}
          >
            <RadioGroup
              legend={$t('start.documents.mode.title')}
              name="documents-mode"
              value={documentsMode}
              options={documentModeOptions}
              disabled={busy}
              onchange={(value) => (documentsMode = value === 'move' ? 'move' : 'copy')}
            />
            <CheckField
              bind:checked={alwaysDocumentsMode}
              label={$t('start.documents.mode.always')}
              disabled={busy}
              testid="documents-always"
            />
            <div class="start-view__actions">
              <Button type="submit" variant="secondary" data-testid="documents-add" disabled={busy}>
                {$t('start.documents.add')}
              </Button>
            </div>
          </form>
        {/if}

        {#if localOpen}
          <section class="start-view__panel" data-testid="local-changes-panel">
            <h3 class="start-view__card-title" tabindex="-1">
              {$t('start.source.local_changes')}
            </h3>
            <LocalChangesDiffPreview projectId={currentProject}>
              <div class="start-view__actions" slot="acts" let:preview let:ineligibleSentence>
                {#if preview}
                  <Button
                    variant="secondary"
                    data-testid="local-changes-add"
                    disabled={busy || !preview.eligible}
                    disabledReason={preview.eligible ? undefined : ineligibleSentence}
                    showReason={false}
                    on:click={() => void addLocalChanges(preview.preview_id)}
                  >
                    {$t('start.local_changes.add')}
                  </Button>
                {/if}
                <Button
                  variant="ghost"
                  data-testid="local-changes-close"
                  on:click={() => (localOpen = false)}
                >
                  {$t('start.source.not_now')}
                </Button>
              </div>
            </LocalChangesDiffPreview>
          </section>
        {/if}

        {#if lessonsOpen}
          <section class="start-view__panel" data-testid="lessons-panel">
            <h3 class="start-view__card-title" tabindex="-1">{$t('start.lesson.open')}</h3>
            <LessonPicker
              {lessons}
              loading={lessonsLoading}
              failure={lessonsFailure}
              {busy}
              onSelect={(lesson) => void chooseLesson(lesson)}
              onRetry={() => void readLessons()}
            />
            <div class="start-view__actions">
              <Button variant="ghost" on:click={closeSourceForms}>
                {$t('start.source.not_now')}
              </Button>
            </div>
          </section>
        {/if}
      </section>
    {/if}

    {#if step === 'ready' && state?.commit_refused}
      <p class="start-view__error" role="alert" data-testid="start-create-refused">
        {$t('start.create.failed', {
          name: ready?.title || readyTypedId || (ready?.plan_id ?? ''),
          cause: commitRefusalCause($t, state.commit_refused),
        })}
      </p>
    {/if}

    {#if createUnknown}
      <p class="start-view__error" role="alert" data-testid="start-create-unknown">
        {$t('start.create.unknown_answer', { kind: epic ? 'epic' : 'plan' })}
      </p>
    {/if}

    {#if actionError}
      <p class="start-view__error" role="alert" data-testid="start-action-error">
        {$t('start.error', { cause: actionError })}
      </p>
    {/if}

    <div slot="back">
      {#if backShown}
        <Button
          variant="ghost"
          data-testid="start-back"
          disabled={busy}
          on:click={() => void goBack()}
        >
          {$t('common.action.back')}
        </Button>
      {/if}
    </div>

    <div slot="secondary">
      {#if step === 'choose' || step === 'sources' || step === 'recipe' || step === 'parameters' || step === 'ready'}
        <RowMenu
          label={$t('web.common.more')}
          advisory={$t('web.common.more.title')}
          items={[
            {
              id: 'abandon',
              label: $t('start.entry.abandon'),
              disabled: busy,
              onclick: () => {
                abandonOpen = true;
              },
            },
          ]}
        />
        {#if step === 'choose'}
          <Button
            variant="secondary"
            data-testid="choose-recipe"
            disabled={busy || recipes.length === 0}
            showReason={false}
            disabledReason={recipes.length === 0
              ? $t('start.choose.no_recipe', { project: currentProject })
              : undefined}
            on:click={() => void act('recipe')}
          >
            {$t('start.choose.recipe_act')}
          </Button>
        {/if}
      {:else if step === 'started'}
        <!-- Every way on from the started work stands in the card's foot, beside "Follow it". -->
        <Button
          variant="ghost"
          data-testid="started-back"
          disabled={busy}
          on:click={() => navigateTo('projects')}
        >
          {$t('start.started.back')}
        </Button>
        {#if epic}
          <Button
            variant="secondary"
            data-testid="started-decompose"
            disabled={busy}
            on:click={loadDecomposition}
          >
            {$t('start.step.decomposition')}
          </Button>
        {/if}
      {/if}
    </div>

    <div slot="primary" class="start-view__primary">
      {#if step === 'error'}
        <Button
          variant="primary"
          data-testid="start-gate-retry"
          on:click={() => {
            retried = true;
            void load(nextEntryGeneration());
          }}
        >
          {$t('common.action.retry')}
        </Button>
      {:else if step === 'choose'}
        <Button
          variant="primary"
          data-testid="choose-sources"
          disabled={busy}
          on:click={() => void act('sources')}
        >
          {$t('start.choose.sources_act')}
        </Button>
      {:else if step === 'sources'}
        <Button
          variant="primary"
          data-testid="source-continue"
          disabled={busy || referenceSubmitting || !canContinue}
          disabledReason={referenceSubmitting
            ? referenceWaitReason
            : canContinue
              ? undefined
              : continueWaits}
          on:click={continueToReady}
        >
          {$t('start.sources.continue')}
        </Button>
      {:else if step === 'parameters'}
        <Button
          variant="primary"
          data-testid="recipe-continue"
          disabled={busy ||
            (entry?.recipe?.parameters ?? []).some((parameter) => !parameter.available)}
          on:click={continueFromParameters}
        >
          {$t('start.sources.continue')}
        </Button>
      {:else if step === 'ready'}
        <Button
          variant="primary"
          data-testid="ready-start"
          disabled={busy || referenceSubmitting || readyTitleMissing}
          disabledReason={referenceSubmitting
            ? referenceWaitReason
            : readyTitleMissing
              ? $t('start.ready.title_missing', { kind: epic ? 'epic' : 'plan' })
              : undefined}
          on:click={create}
        >
          {$t(
            ready?.recipe
              ? 'start.recipe.run'
              : epic
                ? 'start.ready.start_epic'
                : 'start.ready.start_plan',
          )}
        </Button>
      {:else if step === 'started'}
        <Button variant="primary" data-testid="started-follow" disabled={busy} on:click={follow}>
          {$t('start.started.follow')}
        </Button>
      {:else if step === 'refused' && state?.refusal}
        <Button
          variant="primary"
          data-testid="refusal-action"
          on:click={() => state?.refusal && openRefusalAction(state.refusal)}
        >
          {$t(state.refusal.action_key)}
        </Button>
      {/if}
    </div>
  </WizardPage>
</div>

<ConfinedFilePicker
  open={pickerOpen}
  projectId={currentProject}
  onClose={() => (pickerOpen = false)}
  onAdd={addDocuments}
/>

<GrantModal
  open={grantOpen}
  repository={grantRepository}
  onGrant={grantIssue}
  onRefuse={refuseGrant}
/>

<ConfirmDialog
  open={abandonOpen}
  title={$t('start.entry.abandon_title')}
  consequences={[$t('start.entry.abandon_consequence')]}
  actionLabel={$t('start.entry.abandon')}
  cancelLabel={$t('common.action.cancel')}
  {busy}
  onConfirm={abandon}
  onClose={() => (abandonOpen = false)}
/>

<style>
  .start-view {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    inline-size: 100%;
    min-inline-size: 0;
  }

  /* The docked chat needs a bounded page: the view takes the height the frame leaves it. */
  .start-view--chat {
    flex: 1 1 0;
    min-block-size: 0;
  }

  .start-view__steps {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  /* The title stands above the steps, on a line of its own, and breaks rather than being cut. */
  .start-view__title {
    flex-basis: 100%;
    margin: 0;
    font-size: var(--text-xl);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .start-view__step {
    white-space: nowrap;
  }

  .start-view__loading,
  .start-view__error {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .start-view__gate-check {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  /* The spinner prints its own label under `reduce`, where its ring stands still: the sibling
     sentence would show the same text twice (`PairingView` applies the same rule). */
  @media (prefers-reduced-motion: reduce) {
    .start-view__gate-check .start-view__status {
      display: none;
    }
  }

  .start-view__choices {
    container: start-choices / inline-size;
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(16rem, 1fr));
    gap: 0;
  }

  .start-view__choice {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-2);
    padding: var(--space-3);
  }

  .start-view__choice + .start-view__choice {
    border-inline-start: 1px solid var(--color-border);
  }

  /* One column, once two of 16rem no longer fit: the divider between the choices becomes the line above the second one. */
  @container start-choices (width < 32rem) {
    .start-view__choice + .start-view__choice {
      border-inline-start: none;
      border-block-start: 1px solid var(--color-border);
    }
  }

  .start-view__marks {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    color: var(--color-text-muted);
  }

  .start-view__trail-step {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
  }

  .start-view__trail-step--active {
    color: var(--color-brand);
    font-weight: var(--weight-semibold);
  }

  .start-view__trail-step--done {
    color: var(--color-success);
  }

  .start-view__mark--active {
    color: var(--color-brand);
    font-weight: var(--weight-semibold);
  }

  .start-view__mark--done {
    color: var(--color-success);
  }

  .start-view__card-title {
    margin: 0;
    font-size: var(--text-md);
  }

  .start-view__identity {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding-block: var(--space-3);
    border-block-start: 1px solid var(--color-border);
  }

  .start-view__identity-title {
    margin: 0;
    font-size: var(--text-md);
  }

  .start-view__sources {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .start-view__panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding-block: var(--space-3);
    border-block-start: 1px solid var(--color-border);
  }

  /* A divider separates a panel from what stands above it: the first thing in the card has none. */
  .start-view__panel:first-child {
    padding-block-start: 0;
    border-block-start: 0;
  }

  .start-view__actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  /* The step's main act with what it waits for beside it, or under it where the row is short. */
  .start-view__primary {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-2);
    min-inline-size: 0;
  }

  .start-view__hint,
  .start-view__status {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
    overflow-wrap: anywhere;
  }

  .start-view__error {
    margin: 0;
    color: var(--color-danger);
    overflow-wrap: anywhere;
  }

  .start-view__recipes {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .start-view__recipe {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
  }

  /* The act of a row stands at its end, at the same place in every row. */
  .start-view__recipe-act {
    margin-inline-start: auto;
  }

  .start-view__recipe-name {
    font-weight: var(--weight-semibold);
  }

  .start-view__recipe-description,
  .start-view__recipe-origin {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .start-view__recipe-reason {
    display: block;
  }

  .start-view__gate {
    margin: 0;
    font-weight: var(--weight-semibold);
  }

  .start-view__started {
    margin: 0;
    font-weight: var(--weight-semibold);
  }

  .start-view__subtitle {
    margin: 0;
    font-size: var(--text-lg);
  }

  /* The docked chat fills the side column's body and may shrink below its transcript, which then
     scrolls in its own box while the field stays in view. */
  .start-view__chat {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
  }
</style>
