<script lang="ts">
  import { onDestroy, onMount, untrack } from 'svelte';
  import { get } from 'svelte/store';
  import { acceptOnItsWay, firstTelling, forgetTelling, foundApplied } from '../chat/applied';
  import { readPlanSnapshot } from '../chat/client';
  import { subjectKeyFor } from '../chat/routes';
  import { translateChatMessage } from '../chat/messages';
  import {
    createChatStore,
    type ChatAct,
    type ChatStore,
    type ChatStoreState,
  } from '../chat/store';
  import type { ChatScopeKind, ChatSubject, ChatTarget, MessageText, TurnRef } from '../chat/types';
  import { formatTime } from '../display/format';
  import { currentLocale, t } from '../i18n';
  import Button from './Button.svelte';
  import ChatTranscript from './ChatTranscript.svelte';
  import Compose from './Compose.svelte';
  import VoiceInput from './VoiceInput.svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import KindMark, { type Kind } from './KindMark.svelte';

  export interface ChatProps {
    subject: ChatTarget & { title?: string };
    scope?: ChatScopeKind;
    archive?: boolean;
    turnId?: string | null;
    opener?: HTMLElement | null;
    localDevice?: string | null;
    /** Optional reference candidates known for the subject (tasks, files, decisions, plans). */
    references?: TurnRef[];
    /** The project a follow-up proposal opens its start in, where the mount knows it. */
    followUpProject?: string | null;
    /** The words of a proposal's accept act, where the mount names its own. */
    proposalAcceptLabel?: string | null;
    /** The words of a proposal's reject act, where the mount names its own. */
    proposalRejectLabel?: string | null;
    /** Told once when the chat's follow-up proposal is applied, so the view refreshes what it lists. */
    onfollowupopened?: () => void;
    /**
     * Told once when a proposal of the chat is applied to its subject (a draft, an item of a
     * register), so the view reads what the chat changed; it is handed the proposal's kind and the
     * subject the chat was about. A follow-up is `onfollowupopened`'s.
     */
    onapplied?: (kind: string, about: ChatTarget) => void;
    onhide?: () => void;
    onnew?: () => void;
    /** The project of the subject, which a dictation into the composer names. */
    project?: string | null;
    /** Optional externally managed store (used by stories and tests). */
    store?: ChatStore;
    /** Whether the chat draws its own _Hide the chat_ act; the side column's template owns it. */
    hideAct?: boolean;
  }

  let {
    subject,
    scope = 'plan',
    archive = false,
    turnId = null,
    opener = null,
    localDevice = null,
    references = [],
    followUpProject = null,
    proposalAcceptLabel = null,
    proposalRejectLabel = null,
    onfollowupopened,
    onapplied,
    onhide,
    onnew,
    project = null,
    store: injectedStore,
    hideAct = true,
  }: ChatProps = $props();

  // The store belongs to the subject, not to this component: a subject change swaps it, and the
  // page that injects its own store keeps it across a hide (`chat.adoc#placement`).
  const initial = untrack(() => ({
    key: subjectKeyFor(subject),
    store: injectedStore ? null : createChatStore(subject, { archive }),
  }));
  let storeKey = $state(initial.key);
  let ownedStore = $state<ChatStore | null>(initial.store);
  const activeStore = $derived((injectedStore ?? ownedStore) as ChatStore);

  let chatState = $state<ChatStoreState>(
    untrack(() => ({
      target: subject,
      archive,
      chat: null,
      turns: [],
      hasOlder: false,
      oldestTurnId: null,
      loading: false,
      loadingOlder: false,
      sending: false,
      proposalBusy: false,
      error: null,
      olderError: null,
      failure: null,
      draft: '',
      endedBy: null,
      streamState: 'connecting',
      hiddenReplies: 0,
    })),
  );

  /** How often this subject's chat became another one: a dictation belongs to the one it was for. */
  let replacedChats = $state(0);
  /** The store the subscription effect follows, so a swap re-subscribes. */
  let subscribedStore: ChatStore | null = null;
  /** The owned store that is connected, so a subject change connects the new one. */
  let connectedStore: ChatStore | null = null;

  $effect(() => {
    const key = subjectKeyFor(subject);
    if (key === storeKey) {
      return;
    }
    storeKey = key;
    if (injectedStore) {
      return;
    }
    ownedStore?.disconnect();
    ownedStore = createChatStore(subject, { archive });
  });

  $effect(() => {
    const store = activeStore;
    if (store === null || store === subscribedStore) {
      return;
    }
    subscribedStore = store;
    // A store swap is another subject: its first snapshot seeds the guard again.
    appliedSeeded = false;
    let chatId: string | null = null;
    return store.subscribe((value) => {
      const nextId = value.chat?.id ?? null;
      if (chatId !== null && nextId !== null && nextId !== chatId) replacedChats += 1;
      chatId = nextId ?? chatId;
      chatState = value;
    });
  });

  $effect(() => {
    const store = activeStore;
    if (store === null || store === connectedStore) {
      return;
    }
    connectedStore = store;
    if (!injectedStore) {
      void store.connect({ turnId });
    } else if (turnId) {
      void store.loadToTurn(turnId);
    }
  });

  let composeRef: { focus: () => void } | undefined = $state();
  let confirmNewOpen = $state(false);
  let dismissedRefToken = $state<string | null>(null);
  // The live region stays empty: the log reads a finished reply once. Only a new proposal is announced here.
  let scrollTarget = $state<string | null>(null);
  let scrollRequest = $state(0);
  let announcement = $state('');
  /** The frame that restores a repeated announcement, so it lands in a later frame. */
  let announcementFrame: number | null = null;
  /** The last proposal turn announced, seeded from the first snapshot so an open one is silent. */
  let announcedProposalId: string | null = null;
  let proposalSeeded = false;
  /** Whether the chat's first snapshot was seen, so a proposal applied before it is not told. */
  let appliedSeeded = false;

  /**
   * Writes an announcement into the polite region. A live region announces only a change, so the same
   * words again are cleared first and restored in a later frame.
   *
   * @param text the words to announce
   */
  function announce(text: string): void {
    if (announcementFrame !== null && typeof cancelAnimationFrame === 'function') {
      cancelAnimationFrame(announcementFrame);
      announcementFrame = null;
    }
    if (text !== announcement) {
      announcement = text;
      return;
    }
    announcement = '';
    if (typeof requestAnimationFrame !== 'function') {
      announcement = text;
      return;
    }
    announcementFrame = requestAnimationFrame(() => {
      announcementFrame = null;
      announcement = text;
    });
  }

  const MAX_LENGTH = 8000;
  const COUNTER_THRESHOLD = 7000;

  function kindMarkOf(kind: ChatTarget['kind']): Kind {
    switch (kind) {
      case 'epic':
      case 'decomposition':
      case 'register':
      case 'item':
        return 'epic';
      case 'decision':
        return 'decision';
      case 'plan':
      case 'entry':
        return 'plan';
    }
  }

  function toChatSubject(target: ChatTarget): ChatSubject | null {
    switch (target.kind) {
      case 'plan':
      case 'epic':
      case 'entry':
      case 'decision':
        return { kind: target.kind, id: target.id };
      // A chat a state of the epic calls is about the epic until its own read names its subject.
      case 'decomposition':
      case 'register':
        return { kind: 'epic', id: target.id };
      case 'item':
        return { kind: 'epic', id: target.epicId };
    }
  }

  function starterIndices(currentScope: ChatScopeKind): number[] {
    if (currentScope === 'plan' || currentScope === 'epic') {
      return [1, 2, 3];
    }
    return [1, 2];
  }

  function starterScopeKey(currentScope: ChatScopeKind): string {
    return `control.chat.starter.${currentScope}`;
  }

  function formatKnowsItem(msg: MessageText): string {
    const item = msg.key.startsWith('chat.knows.') ? msg.key.slice('chat.knows.'.length) : msg.key;
    const rawArgs: Record<string, string | number> = { item };
    if (msg.args) {
      for (const [k, v] of Object.entries(msg.args)) {
        rawArgs[k] = typeof v === 'boolean' ? String(v) : v;
      }
    }
    return $t('control.chat.knows.item', rawArgs);
  }

  function detectPlatform(): 'mac' | 'windows' | 'other' {
    if (typeof navigator === 'undefined') return 'other';
    const platform = `${navigator.platform ?? ''} ${navigator.userAgent ?? ''}`.toLowerCase();
    if (platform.includes('mac')) return 'mac';
    if (platform.includes('win')) return 'windows';
    return 'other';
  }

  let effectiveScope = $derived(chatState.chat?.scope ?? scope);
  let roleName = $derived(chatState.chat?.role.name ?? '');
  let roleModel = $derived(chatState.chat?.role.model ?? '');
  let subjectTitle = $derived(subject.title ?? subject.id);
  /**
   * The subject a reference of the chat is opened below. A chat a state of the epic calls names its
   * own subject by the epic's id and the path below it, which is no object with a page: its
   * references stay those of the epic.
   */
  let chatSubject = $derived(
    subject.kind === 'decomposition' || subject.kind === 'register' || subject.kind === 'item'
      ? toChatSubject(subject)
      : (chatState.chat?.subject ?? toChatSubject(subject)),
  );

  const ACT_FAILURE_KEYS: Record<ChatAct, string> = {
    accept: 'control.chat.failed.accept',
    reject: 'control.chat.failed.reject',
    stop: 'control.chat.failed.stop',
    end: 'control.chat.failed.end',
  };

  /** The failed act's line: the refusal's finding when it names one, else the act's generic text. */
  let failureText = $derived(
    chatState.failure
      ? chatState.failure.finding
        ? translateChatMessage($t, chatState.failure.finding)
        : $t(ACT_FAILURE_KEYS[chatState.failure.act])
      : '',
  );

  let streamingTurn = $derived(
    [...chatState.turns]
      .reverse()
      .find((turn) => turn.author !== 'operator' && turn.status === 'streaming') ?? null,
  );

  let openProposal = $derived(
    chatState.chat?.proposal &&
      (chatState.chat.proposal.state === 'open' || chatState.chat.proposal.state === 'refused')
      ? chatState.chat.proposal
      : null,
  );

  let pinnedLabel = $derived(
    openProposal
      ? $t('control.chat.pinned', {
          kind: $t('control.chat.proposal.kind', { kind: openProposal.kind }),
        })
      : '',
  );

  /** The plan's version after the applied proposal, read once, so its line can name it. */
  let appliedVersion = $state<number | null>(null);
  /** The chat and proposal turn that version belongs to, so a later chat never reuses it. */
  let appliedFor = $state<string | null>(null);

  $effect(() => {
    const chat = chatState.chat;
    const proposal = chat?.proposal;
    if (!chat || !proposal || proposal.state !== 'applied' || proposal.kind === 'follow_up') {
      appliedVersion = null;
      appliedFor = null;
      return;
    }
    if (subject.kind !== 'plan') {
      return;
    }
    const identity = `${chat.id}:${proposal.turn_id}`;
    if (appliedFor === identity) {
      return;
    }
    // A different chat or proposal: the previous version no longer describes this line.
    appliedVersion = null;
    appliedFor = null;
    const planId = subject.id;
    const turnId = proposal.turn_id;
    void readPlanSnapshot(planId).then((snapshot) => {
      // Only the version this proposal made, on the same chat and turn: the plan's origin names its turn.
      if (
        snapshot &&
        snapshot.version !== null &&
        snapshot.originTurnId === turnId &&
        chatState.chat?.id === chat.id &&
        chatState.chat?.proposal?.turn_id === turnId
      ) {
        appliedVersion = snapshot.version;
        appliedFor = identity;
      }
    });
  });

  /** The plan the chat's revisions belong to: the plan, or the plan of the decision it belongs to. */
  let revisionPlan = $derived.by(() => {
    if (subject.kind === 'decision' && subject.scope) {
      const scope = subject.scope;
      if (scope.kind === 'plan' || scope.kind === 'epic' || scope.kind === 'entry') {
        return scope.id;
      }
    }
    return subject.id;
  });

  /**
   * @param channel a channel the end of the chat names
   * @returns the channel's word, or another client's
   */
  function channelWord(channel?: string | null): string {
    return channel === 'web' || channel === 'cli'
      ? $t(`decision.channel.${channel}`)
      : $t('decision.channel.other');
  }

  /**
   * The line that says why the chat ended, one for each cause of `chat.ended`.
   */
  let endedNotice = $derived.by(() => {
    const ended = chatState.endedBy;
    if (!ended) return '';
    const label = subjectTitle;
    switch (ended.ended_by) {
      case 'operator':
        if (ended.channel && ended.device && ended.device !== localDevice) {
          return $t('control.chat.ended_elsewhere', {
            channel: channelWord(ended.channel),
            device: ended.device,
            subject: label,
          });
        }
        return $t('control.chat.ended', { subject: label });
      case 'proposal_carried':
        return $t('control.chat.carried', { subject: label });
      case 'answered_elsewhere':
        if (subject.kind === 'decision' && ended.channel) {
          return ended.device
            ? $t('decision.chat.closed_elsewhere', {
                id: label,
                channel: channelWord(ended.channel),
                device: ended.device,
              })
            : $t('decision.chat.closed_elsewhere_no_device', {
                id: label,
                channel: channelWord(ended.channel),
              });
        }
        return subject.kind === 'decision'
          ? $t('decision.chat.answered', { id: label })
          : $t('control.chat.subject_ended', { subject: label });
      case 'subject_ended':
        return subject.kind === 'decision'
          ? $t('decision.chat.answered', { id: label })
          : $t('control.chat.subject_ended', { subject: label });
      case 'entry_closed':
        return $t('control.chat.entry_closed', { outcome: 'other' });
    }
  });

  let knowsSummary = $derived.by(() => {
    const context = chatState.chat?.context;
    if (!context || context.knows.length === 0 || !roleName) return '';
    const items = context.knows.map(formatKnowsItem).join(', ');
    const time = formatTime(context.as_of, 'clock', $currentLocale) || context.as_of;
    return $t('control.chat.knows', { role: roleName, items, time });
  });

  let starters = $derived.by(() => {
    const key = starterScopeKey(effectiveScope);
    return starterIndices(effectiveScope).map((n) => $t(key, { n }));
  });

  let availableRefs = $derived.by(() => {
    const seen = new Set<string>();
    const list: Array<TurnRef & { id: string }> = [];
    const pushRef = (ref: TurnRef) => {
      if (!ref.id) return;
      const key = `${ref.kind}:${ref.id}`;
      if (seen.has(key)) return;
      seen.add(key);
      list.push({ ...ref, id: ref.id });
    };
    for (const ref of references) {
      pushRef(ref);
    }
    for (const knowsItem of chatState.chat?.context?.knows ?? []) {
      const idArg = knowsItem.args?.id;
      const kindArg = knowsItem.args?.item;
      if (typeof idArg === 'string' && idArg && kindArg === 'decision') {
        pushRef({ kind: 'decision', id: idArg, subject: chatSubject });
      }
    }
    for (const turn of chatState.turns) {
      for (const ref of turn.refs) {
        pushRef(ref);
      }
    }
    return list;
  });

  let hashMatch = $derived(/(?:^|\s)(#[^\s]*)$/.exec(chatState.draft));
  let hashToken = $derived(hashMatch ? hashMatch[1] : null);
  let refMenuOpen = $derived(hashToken !== null && hashToken !== dismissedRefToken);
  let refFilterQuery = $derived(hashToken ? hashToken.slice(1).toLowerCase() : '');
  let filteredRefs = $derived(
    availableRefs.filter((ref) => ref.id.toLowerCase().includes(refFilterQuery)),
  );

  let tooLong = $derived(chatState.draft.length > MAX_LENGTH);
  let showCounter = $derived(chatState.draft.length >= COUNTER_THRESHOLD);

  function focusComposer(): void {
    composeRef?.focus();
  }

  /**
   * Scrolls the transcript to the open proposal's card, as the pinned line's act does.
   */
  function showPinnedProposal(): void {
    if (!openProposal) return;
    const proposalTurnId = openProposal.turn_id;
    // A proposal older than the loaded page first needs its turn read, or the transcript has no card
    // to scroll to.
    void activeStore.loadToTurn(proposalTurnId).then((loaded) => {
      if (!loaded) {
        return;
      }
      scrollTarget = proposalTurnId;
      scrollRequest += 1;
    });
  }

  /**
   * Asks again for a lost reply: the operator's message is sent as a new turn, so the second message
   * is visible. A delivered turn is never re-posted under its old id; only a Not-sent turn keeps its
   * id, so it is never delivered twice.
   *
   * @param turnId the lost role turn
   */
  function retryLostReply(turnId: string): void {
    const index = chatState.turns.findIndex((turn) => turn.turn_id === turnId);
    if (index < 0) return;
    for (let cursor = index - 1; cursor >= 0; cursor--) {
      const previous = chatState.turns[cursor];
      if (previous.author !== 'operator') continue;
      if (previous.text.trim()) {
        void activeStore.send(previous.text);
        return;
      }
    }
  }

  function hideChat(): void {
    onhide?.();
    opener?.focus();
  }

  function handleChatKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Escape') return;
    if (confirmNewOpen) return;
    if (refMenuOpen && hashToken) {
      event.preventDefault();
      event.stopPropagation();
      dismissedRefToken = hashToken;
      return;
    }
    event.preventDefault();
    hideChat();
  }

  function applyStarter(starter: string): void {
    dismissedRefToken = null;
    activeStore.setDraft(starter);
    focusComposer();
  }

  function insertReference(refId: string): void {
    if (!hashToken) return;
    const at = chatState.draft.lastIndexOf(hashToken);
    if (at < 0) return;
    const next = `${chatState.draft.slice(0, at)}${refId} `;
    dismissedRefToken = null;
    activeStore.setDraft(next);
    focusComposer();
  }

  async function handleSend(text: string): Promise<void> {
    if (tooLong || chatState.sending || !text.trim()) return;
    dismissedRefToken = null;
    await activeStore.send(text);
  }

  function handleStop(): void {
    void activeStore.stopReply(streamingTurn?.turn_id);
    focusComposer();
  }

  function requestNewChat(): void {
    if (
      chatState.chat?.proposal?.state === 'open' ||
      chatState.chat?.proposal?.state === 'refused'
    ) {
      confirmNewOpen = true;
      return;
    }
    void confirmNewChat();
  }

  async function confirmNewChat(): Promise<void> {
    confirmNewOpen = false;
    await activeStore.openNew();
    onnew?.();
    focusComposer();
  }

  $effect(() => {
    if (hashToken === null) {
      dismissedRefToken = null;
    }
  });

  $effect(() => {
    // The polite region carries one thing: the announcement of a new proposal, once per turn id.
    // The first snapshot of a chat seeds it — whether or not it already carries a proposal — so a
    // proposal already open when the chat opens is not read again, and the first one to arrive
    // afterwards is announced.
    const chat = chatState.chat;
    if (!chat) return;
    if (!proposalSeeded) {
      proposalSeeded = true;
      announcedProposalId = chat.proposal?.turn_id ?? null;
      return;
    }
    const proposal = chat.proposal;
    if (proposal && proposal.state === 'open' && proposal.turn_id !== announcedProposalId) {
      announcedProposalId = proposal.turn_id;
      announce(
        $t('control.chat.proposal.announce', {
          kind: $t('control.chat.proposal.kind', { kind: proposal.kind }),
        }),
      );
    }
  });

  onMount(() => {
    focusComposer();
  });

  /**
   * Tells the view once that a proposal was applied: a follow-up opened the start of a new plan,
   * any other one changed the chat's subject.
   *
   * @param chat the chat as the store holds it
   */
  function tellApplied(chat: ChatStoreState['chat']): void {
    const proposal = chat?.proposal;
    if (!chat || proposal?.state !== 'applied') {
      return;
    }
    if (!firstTelling(chat.id, proposal.turn_id)) {
      return;
    }
    if (proposal.kind === 'follow_up') {
      onfollowupopened?.();
    } else {
      onapplied?.(proposal.kind, subject);
    }
  }

  /**
   * Accepts the proposal and tells the view what the accept applied, also when the chat was hidden
   * while the request was on its way: the view outlives the hidden chat, and what it shows changed.
   *
   * @param proposalTurnId the proposal's turn
   */
  async function acceptProposal(proposalTurnId: string): Promise<void> {
    const store = activeStore;
    const about = subject;
    const applied = onapplied;
    const followUpOpened = onfollowupopened;
    const chatId = get(store).chat?.id;
    const answered = chatId ? acceptOnItsWay(chatId, proposalTurnId) : () => {};
    try {
      await store.acceptProposal(proposalTurnId);
    } finally {
      answered();
    }
    if (store === activeStore) {
      tellApplied(get(store).chat);
      return;
    }
    // The chat is another subject's by now: the view is told about the subject the accept was
    // for, unless the event of the applied proposal told it already.
    const chat = get(store).chat;
    const proposal = chat?.proposal;
    if (!chat || proposal?.state !== 'applied' || !firstTelling(chat.id, proposal.turn_id)) {
      return;
    }
    if (proposal.kind === 'follow_up') {
      followUpOpened?.();
    } else {
      applied?.(proposal.kind, about);
    }
  }

  $effect(() => {
    // The view that mounts the chat reads its subject again, once per applied proposal. The first
    // snapshot of a chat seeds the guard, so a proposal already applied when the chat opens is not
    // told again.
    const chat = chatState.chat;
    if (!chat) return;
    if (!appliedSeeded) {
      appliedSeeded = true;
      const proposal = chat.proposal;
      if (proposal?.state === 'applied') {
        foundApplied(chat.id, proposal.turn_id);
      } else if (proposal) {
        // A chat that opens with the proposal not applied: nobody was told of it, so its
        // application is news.
        forgetTelling(chat.id, proposal.turn_id);
      }
      return;
    }
    tellApplied(chat);
  });

  onDestroy(() => {
    if (announcementFrame !== null && typeof cancelAnimationFrame === 'function') {
      cancelAnimationFrame(announcementFrame);
    }
    ownedStore?.disconnect();
  });
</script>

<!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
<section
  class="chat"
  data-testid="chat"
  aria-label={$t('control.chat.title', { subject: subjectTitle, role: roleName || 'planner' })}
  tabindex="-1"
  data-keeps-escape={refMenuOpen ? '' : undefined}
  onkeydown={handleChatKeydown}
>
  <header class="chat__head">
    <div class="chat__head-top">
      <div class="chat__title-group">
        <KindMark kind={kindMarkOf(subject.kind)} wordHidden />
        <h2 class="chat__title">{subjectTitle}</h2>
      </div>
      <div class="chat__head-actions">
        {#if hideAct}
          <Button variant="ghost" size="sm" onclick={hideChat}>
            {$t('control.chat.hide')}
          </Button>
        {/if}
        {#if !archive}
          <Button variant="secondary" size="sm" onclick={requestNewChat}>
            {$t('control.chat.new')}
          </Button>
        {/if}
      </div>
    </div>

    <div class="chat__subhead">
      {#if roleName}
        <span class="chat__role">
          {$t('web.chat.with', { role: roleName, model: roleModel })}
        </span>
      {/if}
      <span class="chat__scope">
        {$t('control.chat.scope', { scope: effectiveScope, item: subjectTitle })}
      </span>
      {#if archive}
        <span class="chat__archive">{$t('control.chat.read_only')}</span>
      {/if}
      {#if streamingTurn && roleName}
        <span class="chat__running">
          {$t('control.chat.answers', { role: roleName })}
        </span>
      {/if}
    </div>

    {#if knowsSummary}
      <p class="chat__knows">{knowsSummary}</p>
    {/if}
    {#if chatState.chat && chatState.streamState === 'offline'}
      <div class="chat__stream-offline" role="status">
        <span>{$t('web.stream.offline')}</span>
        <Button variant="ghost" size="sm" onclick={() => activeStore.retryStream()}>
          {$t('web.stream.retry')}
        </Button>
      </div>
    {/if}
  </header>

  <div class="chat__body">
    {#if failureText}
      <div class="chat__act-error" role="status" data-testid="chat-act-failure">
        <span>{failureText}</span>
      </div>
    {/if}
    {#if chatState.olderError && chatState.hasOlder}
      <div class="chat__older-error" role="status">
        <span>{$t('web.chat.older_failed')}</span>
        <Button variant="ghost" size="sm" onclick={() => void activeStore.loadOlder()}>
          {$t('common.action.retry')}
        </Button>
      </div>
    {/if}
    {#if chatState.error && !chatState.loading && !chatState.chat && chatState.turns.length === 0}
      <div class="chat__error" role="alert">
        <p class="chat__error-line">{$t('web.chat.load_failed')}</p>
        <Button variant="secondary" size="sm" onclick={() => void activeStore.connect({ turnId })}>
          {$t('common.action.retry')}
        </Button>
      </div>
    {:else if chatState.turns.length === 0 && !chatState.loading && !endedNotice}
      <div class="chat__empty">
        <p class="chat__empty-line">
          {$t('control.chat.empty', {
            role: roleName || 'planner',
            scope: effectiveScope,
            item: subjectTitle,
          })}
        </p>
        <div class="chat__starters">
          {#each starters as starter (starter)}
            <Button variant="secondary" size="sm" onclick={() => applyStarter(starter)}>
              {starter}
            </Button>
          {/each}
        </div>
      </div>
    {:else}
      <ChatTranscript
        turns={chatState.turns}
        scope={effectiveScope}
        subject={chatSubject}
        subjectLabel={subjectTitle}
        {localDevice}
        hasOlder={chatState.hasOlder}
        loadingOlder={chatState.loadingOlder}
        {announcement}
        focusTurnId={scrollTarget ?? turnId}
        focusRequest={scrollRequest}
        proposal={chatState.chat?.proposal ?? null}
        proposalBusy={chatState.proposalBusy}
        proposalVersion={appliedVersion}
        plan={revisionPlan}
        {endedNotice}
        scrollKey={
          chatState.chat?.id ? `${subjectKeyFor(subject)}:${chatState.chat.id}` : ''
        }
        onloadolder={() => activeStore.loadOlder()}
        onretry={(clientTurnId) => activeStore.retryTurn(clientTurnId)}
        onedit={(clientTurnId) => {
          activeStore.editFailedTurn(clientTurnId);
          focusComposer();
        }}
        onlostretry={retryLostReply}
        onacceptproposal={(proposalTurnId) => void acceptProposal(proposalTurnId)}
        onrejectproposal={(proposalTurnId) => void activeStore.rejectProposal(proposalTurnId)}
        acceptLabel={proposalAcceptLabel}
        rejectLabel={proposalRejectLabel}
        followUpProject={followUpProject}
      />
    {/if}
  </div>

  <div class="chat__composer">
    {#if openProposal}
      <div class="chat__pinned" data-testid="chat-pinned-proposal">
        <span>{pinnedLabel}</span>
        <Button variant="ghost" size="sm" onclick={showPinnedProposal}>
          {$t('control.chat.pinned.show')}
        </Button>
      </div>
    {/if}
    {#if refMenuOpen}
      <div class="chat__refs" role="listbox" aria-label={$t('control.chat.refs.label')}>
        <div class="chat__refs-head">{$t('control.chat.refs.label')}</div>
        {#if filteredRefs.length === 0}
          <div class="chat__refs-none">{$t('control.chat.refs.none')}</div>
        {:else}
          {#each filteredRefs as ref (ref.kind + ':' + ref.id)}
            <button
              type="button"
              role="option"
              aria-selected="false"
              class="chat__ref-option"
              onclick={() => insertReference(ref.id)}
            >
              {ref.id}
            </button>
          {/each}
        {/if}
      </div>
    {/if}

    {#snippet chatFooter()}
      <div class="chat__composer-footer">
        <span class="chat__voice-hint">
          {$t('web.voice.os_hint', { platform: detectPlatform() })}
        </span>
        {#if showCounter}
          <span class="chat__counter" class:chat__counter--over={tooLong}>
            {$t('control.chat.counter', { count: chatState.draft.length })}
          </span>
        {/if}
      </div>
    {/snippet}

    {#snippet microphone(field: HTMLTextAreaElement | undefined)}
      <VoiceInput
        target={field}
        project={project ?? undefined}
        subject={`${storeKey}#${replacedChats}`}
      />
    {/snippet}

    <Compose
      bind:this={composeRef}
      bind:value={() => chatState.draft, (next) => activeStore.setDraft(next)}
      ariaLabel={$t('control.chat.message')}
      sendLabel={$t('control.chat.send')}
      placeholder={$t('control.chat.example', { scope: effectiveScope })}
      disabled={tooLong || chatState.sending}
      disabledReason={tooLong ? $t('control.chat.too_long') : undefined}
      stop={streamingTurn ? { label: $t('control.chat.stop'), onstop: handleStop } : null}
      onsend={(text) => void handleSend(text)}
      tools={microphone}
      footer={chatFooter}
    />
  </div>

  <ConfirmDialog
    open={confirmNewOpen}
    title={$t('control.chat.new_confirm.title')}
    consequences={[
      $t('control.chat.new_confirm.body', {
        kind: chatState.chat?.proposal
          ? $t('control.chat.proposal.kind', { kind: chatState.chat.proposal.kind })
          : '',
        subject: subjectTitle,
      }),
    ]}
    actionLabel={$t('control.chat.new')}
    cancelLabel={$t('common.action.cancel')}
    onConfirm={() => void confirmNewChat()}
    onClose={() => {
      confirmNewOpen = false;
    }}
  />
</section>

<style>
  .chat {
    display: flex;
    flex-direction: column;
    height: 100%;
    min-height: 0;
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .chat__head {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding: var(--space-3);
    border-bottom: 1px solid var(--color-border);
  }

  .chat__head-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
  }

  .chat__title-group {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    min-width: 0;
  }

  .chat__title {
    margin: 0;
    font-size: var(--text-base);
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .chat__head-actions {
    display: flex;
    align-items: center;
    gap: var(--space-1);
    flex-shrink: 0;
  }

  .chat__subhead {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .chat__archive {
    color: var(--color-text-secondary);
  }

  .chat__running {
    color: var(--color-text-secondary);
  }

  .chat__knows {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .chat__stream-offline {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-danger);
  }

  .chat__body {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
  }

  .chat__error {
    padding: var(--space-4) var(--space-3);
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-2);
  }

  .chat__error-line {
    margin: 0;
    color: var(--color-danger);
    font-size: var(--text-base);
  }

  .chat__older-error {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    padding: var(--space-1) var(--space-3);
    font-size: var(--text-xs);
    color: var(--color-danger);
  }

  .chat__act-error {
    padding: var(--space-1) var(--space-3);
    font-size: var(--text-sm);
    color: var(--color-danger);
  }

  .chat__empty {
    padding: var(--space-4) var(--space-3);
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .chat__empty-line {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-base);
  }

  .chat__starters {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .chat__composer {
    position: relative;
    padding: var(--space-2) var(--space-3) var(--space-3);
    border-top: 1px solid var(--color-border);
  }

  .chat__pinned {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    margin-bottom: var(--space-2);
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .chat__refs {
    display: flex;
    flex-direction: column;
    gap: 2px;
    margin-bottom: var(--space-2);
    padding: var(--space-1);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .chat__refs-head {
    padding: var(--space-1) var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .chat__refs-none {
    padding: var(--space-1) var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .chat__ref-option {
    display: flex;
    width: 100%;
    text-align: left;
    padding: var(--space-1) var(--space-2);
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--color-text-primary);
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    cursor: pointer;
  }

  .chat__ref-option:hover,
  .chat__ref-option:focus-visible {
    background-color: var(--color-bg-subtle);
  }

  .chat__composer-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    width: 100%;
  }

  .chat__voice-hint {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .chat__counter {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    font-variant-numeric: tabular-nums;
  }

  .chat__counter--over {
    color: var(--color-danger);
  }
</style>
