<script lang="ts">
  import { tick, untrack } from 'svelte';
  import { t } from '../i18n';
  import { watchApplied } from '../chat/appliedWatch';
  import { chatStoreFor, releaseChatStore } from '../chat/registry';
  import { subjectKeyFor } from '../chat/routes';
  import type { ChatStore } from '../chat/store';
  import type { ChatTarget } from '../chat/types';
  import { MEASURE_FALLBACK, windowFor } from '../templates/columnWindow';
  import SideColumn from '../templates/SideColumn.svelte';
  import Chat from './Chat.svelte';
  import {
    WATCH_TRIGGERS,
    type DraftedPlan,
    type ReviewItem,
    type ReviewReadBack,
    type ReviewResource,
    type WatchTrigger,
  } from '../api/client';
  import {
    hasKnownProposal,
    hasProposalToAnswer,
    isDecidedByItsProposal,
  } from '../utils/reviewProposal';
  import Dialog from './Dialog.svelte';
  import Button from './Button.svelte';
  import Compose from './Compose.svelte';
  import VoiceInput from './VoiceInput.svelte';
  import TextField from './TextField.svelte';
  import StatusLabel from './StatusLabel.svelte';

  /** How many proposals were sent, and how many of their items stay open. */
  interface Remaining {
    sent: number;
    leftOpen: number;
  }

  /** The words of the triggers a new watch is offered. */
  const TRIGGER_WORDS: Record<WatchTrigger, string> = {
    landing: 'control.review.trigger_landing',
    base_advanced: 'control.review.trigger_base',
  };

  /**
   * The review of a register (work-actions.adoc § #review): the items beside the one shown, the item
   * with its rules, origin and proposal, and the acts that decide it.
   *
   * It is the design `Dialog`: the title names the register, the item rows are `Button`s, each row's
   * disposition is a `StatusLabel`, the acts follow the hierarchy (_Finish_ primary, the named acts
   * secondary, the ways out ghost), the operator's words are a `Compose` and the drop reason a
   * `TextField`. The order of the items, the first-open selection and the register's logic are the
   * review's own.
   *
   * _Chat_ opens the shared `Chat` as a side column inside the dialog, beside the item: about the
   * item that is shown, and about the whole register where none is (`chat.adoc#placement`). Where the
   * dialog cannot show both, the chat takes its space. A review has no address, so the chat writes
   * none.
   */
  interface Props {
    epicId: string;
    /** The project of the epic, which a dictation names. */
    project?: string;
    register?: 'findings' | 'watches';
    review?: ReviewResource | null;
    open?: boolean;
    busy?: boolean;
    notice?: string;
    /** Keeps the item; a finding that becomes a watch comes with what makes it be checked again. */
    onKeep?: (itemId: string, as: 'finding' | 'watch', trigger?: WatchTrigger) => void;
    /** Drops the item; `false` says that the drop was refused, and the typed reason then stays. */
    onDrop?: (itemId: string, reason: string) => void | Promise<boolean>;
    /** Has a plan drafted for the item; `false` says that the act was refused. */
    onPromote?: (itemId: string) => void | Promise<boolean>;
    /**
     * Sends the operator's words on what to change in the item, or in the plan drafted for it; `false`
     * says that they were refused.
     */
    onInstruct?: (itemId: string, text: string) => void | Promise<boolean>;
    onAcceptReadBack?: (itemId: string) => void;
    onDiscardReadBack?: (itemId: string) => void;
    onStagePlan?: (itemId: string) => void;
    /** Returns from the drafted plan to its item and stages nothing. */
    onBack?: (itemId: string) => void;
    /** Accepts the remaining proposals; answers what was taken, or `null` where nothing was. */
    onAcceptRemaining?: () => void | Promise<Remaining | null>;
    onCommit?: () => void;
    /** Told when a proposal accepted in the chat changed the review, which is then read again. */
    onChatApplied?: () => void;
    onClose?: () => void;
  }

  let {
    epicId,
    project,
    register = 'findings',
    review = null,
    open = false,
    busy = false,
    notice = '',
    onKeep = () => {},
    onDrop = () => {},
    onPromote = () => {},
    onInstruct = () => {},
    onAcceptReadBack = () => {},
    onDiscardReadBack = () => {},
    onStagePlan = () => {},
    onBack = () => {},
    onAcceptRemaining = () => {},
    onCommit = () => {},
    onChatApplied = () => {},
    onClose = () => {},
  }: Props = $props();

  let selectedId = $state<string | null>(null);
  let dropReason = $state('');
  let editing = $state(false);
  let promoting = $state(false);
  let confirmingRemaining = $state(false);
  /** The reason typed for each drop the runtime refused, by the item, offered again with it. */
  const refusedReasons = new Map<string, string>();
  /** Whether the operator is asked what makes the new watch be checked again. */
  let askingTrigger = $state(false);
  /**
   * The item a change or a plan was asked for last, which its read-back and its draft belong to, with
   * the review it is of: they wait in that review, also while it is closed.
   */
  let asked = $state.raw<{ review: string; itemId: string } | null>(null);
  /** What was taken of the remaining proposals, which the lines on it tell. */
  let remaining = $state.raw<(Remaining & { withoutProposal: number }) | null>(null);
  /** Counts the drafts forgotten, so that an answer that comes after one is not told. */
  let forgotten = 0;
  /** Whether the chat stands beside the item. */
  let chatShown = $state(false);
  /** The act that opened the chat, which takes the focus back when the chat is hidden. */
  let chatOpener: HTMLElement | null = null;
  /** The box of the item and its chat, whose width decides whether both fit. */
  let frameWidth = $state(0);
  let frame = $state<HTMLElement>();

  let selected = $derived<ReviewItem | null>(
    review?.items.find((item) => item.item_id === selectedId) ?? null,
  );
  let openItems = $derived(review?.items.filter((item) => item.disposition === 'open') ?? []);
  let proposedCount = $derived(openItems.filter(hasProposalToAnswer).length);
  let decidedCount = $derived(openItems.filter(isDecidedByItsProposal).length);
  let shownReview = $derived(`${epicId}/${register}`);
  let workedOn = $derived(asked?.review === shownReview ? asked.itemId : null);
  let isWorkedOn = $derived(workedOn === null || workedOn === selectedId);
  let drafted: DraftedPlan | null = $derived(review?.drafted_plan ?? null);
  let readBack: ReviewReadBack | null = $derived(review?.read_back ?? null);

  /** What the chat is about: the item that is shown, or the whole register where none is. */
  let chatTarget = $derived<ChatTarget & { title: string }>(
    selected
      ? {
          kind: 'item',
          id: selected.item_id,
          epicId,
          register,
          title: selected.item_id,
        }
      : {
          kind: 'register',
          id: epicId,
          register,
          title: $t('control.review.title', { epic: epicId, register }),
        },
  );
  // The side column's measures are the page's, taken on the dialog's own box, never the viewport.
  let chatLayout = $derived(
    windowFor({
      container: frameWidth > 0 ? frameWidth : MEASURE_FALLBACK,
      depth: 1,
      sideOpen: chatShown,
    }),
  );
  /** The items a proposal accepted in a chat of this review changed, marked until it is closed. */
  let changedInChat = $state.raw<ReadonlySet<string>>(new Set());

  /** A chat the open review holds: its subject, its store and the end of the watch on it. */
  interface HeldChat {
    target: ChatTarget;
    store: ChatStore;
    endWatch: () => void;
  }
  /**
   * The chats the open review holds, one per item or register it chatted about. The review holds
   * the stores, not the `Chat` component (`chat.adoc#placement`): an accept that is answered after
   * the chat was hidden, or after another item was shown, still reaches the item it was for.
   */
  const heldChats = new Map<string, HeldChat>();
  /** The store of the chat that is shown. */
  let chatStore = $state.raw<ChatStore | null>(null);
  /**
   * The one held store whose stream is open: the chat that is shown, or was shown last. A chat of
   * another item keeps its store and its watch, so the answer of an accept still reaches it, but
   * not its stream: a review worked through item by item holds one stream, not one per item.
   */
  let connected: ChatStore | null = null;

  /**
   * @param target the item or the register the chat is about
   * @returns the store the review holds for it, connected and watched from its first use
   */
  function holdChat(target: ChatTarget): ChatStore {
    const key = subjectKeyFor(target);
    const held = heldChats.get(key);
    if (held !== undefined) {
      return held.store;
    }
    const store = chatStoreFor(target);
    const endWatch = watchApplied(store, (kind) => chatApplied(kind, target));
    heldChats.set(key, { target, store, endWatch });
    return store;
  }

  /**
   * Opens the stream of the chat that is shown and closes the one of the chat shown before.
   *
   * @param store the store of the chat that is shown
   */
  function connectShown(store: ChatStore): void {
    if (connected === store) {
      return;
    }
    connected?.disconnect();
    connected = store;
    void store.connect();
  }

  /** Releases every chat the review held, with its stream and its watch. */
  function releaseChats(): void {
    for (const held of heldChats.values()) {
      held.endWatch();
      releaseChatStore(held.target, held.store);
    }
    heldChats.clear();
    connected = null;
    chatStore = null;
  }

  // The held chats belong to one review: another epic or register, and the end of the dialog,
  // release them. Declared before the effect that holds a chat, so it runs first.
  $effect(() => {
    void epicId;
    void register;
    return () => untrack(releaseChats);
  });

  $effect(() => {
    if (!chatShown) {
      chatStore = null;
      return;
    }
    // The subject without its title: the title is the column's, not the chat's address.
    const target: ChatTarget = selected
      ? { kind: 'item', id: selected.item_id, epicId, register }
      : { kind: 'register', id: epicId, register };
    chatStore = untrack(() => {
      const store = holdChat(target);
      connectShown(store);
      return store;
    });
  });

  // The review opens on its first open item: a review is read by working through what is still
  // open, so the panel never opens on a decided item, or on nothing at all. A selection the person
  // made stays theirs — only an empty one, or one the review no longer carries, is replaced.
  $effect(() => {
    if (!open) {
      // A close — whether the modal's own or a parent's — forgets the selection, so the next open
      // selects its own first open item instead of a decided one it still remembers.
      selectedId = null;
      refusedReasons.clear();
      resetDraft();
      chatShown = false;
      chatOpener = null;
      changedInChat = new Set();
      untrack(releaseChats);
      return;
    }
    const items = review?.items ?? [];
    if (selectedId !== null && items.some((item) => item.item_id === selectedId)) {
      return;
    }
    const firstOpen = items.find((item) => item.disposition === 'open');
    if (firstOpen !== undefined) {
      // The item that takes the selection must not inherit what was typed for the one the review
      // no longer carries: the words, the panels and the confirmations belong to that item alone.
      select(firstOpen);
    }
  });

  /** The readable label of an item's disposition. */
  function stateLabel(state: string): string {
    return $t(`control.review.state.${state}`);
  }

  /** The tone of a disposition: what still waits for the operator is attention, a promotion succeeds. */
  function toneOf(state: string): 'attention' | 'success' | 'neutral' {
    if (state === 'open') {
      return 'attention';
    }
    return state === 'promoted' ? 'success' : 'neutral';
  }

  /** What the planning role proposes for an item, in the catalogue's word. */
  function proposalWord(item: ReviewItem): string {
    return $t('control.review.proposal_kind', { kind: item.proposal?.kind ?? 'none' });
  }

  /** An item's proposal in the confirmation: whether it stays open, and the planning role's reason. */
  function proposalLine(item: ReviewItem): string {
    const parts = [proposalWord(item)];
    if (!isDecidedByItsProposal(item)) parts.push($t('control.review.stays_open'));
    if (item.proposal && hasKnownProposal(item)) parts.push(item.proposal.rationale);
    return parts.join(' · ');
  }

  function select(item: ReviewItem): void {
    selectedId = item.item_id;
    resetDraft();
    dropReason = refusedReasons.get(item.item_id) ?? '';
  }

  /** Forgets the words, the panels and the confirmations of the item selected before. */
  function resetDraft(): void {
    dropReason = '';
    editing = false;
    promoting = false;
    confirmingRemaining = false;
    askingTrigger = false;
    remaining = null;
    forgotten += 1;
  }

  function keepAs(): 'finding' | 'watch' {
    if (register === 'findings') {
      return 'finding';
    }
    return 'watch';
  }

  function moveTo(): 'finding' | 'watch' {
    return keepAs() === 'finding' ? 'watch' : 'finding';
  }

  function keep(): void {
    askingTrigger = false;
    if (selected) onKeep(selected.item_id, keepAs());
  }

  /**
   * Moves the item to the other register; what becomes a watch is asked for its trigger first, and a
   * second press takes the question back.
   */
  function move(): void {
    if (!selected) return;
    if (moveTo() === 'watch') {
      askingTrigger = !askingTrigger;
    } else {
      onKeep(selected.item_id, 'finding');
    }
  }

  function watch(trigger: WatchTrigger): void {
    askingTrigger = false;
    if (selected) onKeep(selected.item_id, 'watch', trigger);
  }

  function close(): void {
    selectedId = null;
    resetDraft();
    chatShown = false;
    onClose();
  }

  /** Opens the chat beside the item, about the item that is shown or the whole register. */
  function openChat(event: Event): void {
    chatOpener = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    chatShown = true;
  }

  /** Hides the chat and returns to the item; the chat itself goes on in the runtime. */
  async function hideChat(): Promise<void> {
    chatShown = false;
    // The act that opened the chat is shown again only after the update.
    await tick();
    if (chatOpener?.isConnected) {
      chatOpener.focus();
    } else {
      frame?.closest<HTMLElement>('[role="dialog"]')?.focus();
    }
  }

  /**
   * `Escape` while the chat is shown hides the chat and leaves the review open; it closes the
   * review only from the review's own part. The focus that fell to the dialog itself — an accepted
   * proposal took its act away — is still the chat's: the chat may be all the dialog shows.
   */
  function dismiss(): void {
    const focused = document.activeElement;
    const inReview =
      focused instanceof Element &&
      focused.closest('[data-testid="review-object-column"], .dialog__footer') !== null;
    if (chatShown && !inReview) {
      void hideChat();
      return;
    }
    close();
  }

  /**
   * A proposal accepted in the chat changed what the review shows, which is read again. Only a
   * proposal about the item marks it: another kind changed something else.
   *
   * @param kind the kind of the applied proposal
   * @param about the subject of the chat that applied it, which may not be the one shown
   */
  function chatApplied(kind: string, about: ChatTarget): void {
    if (
      kind === 'item' &&
      about.kind === 'item' &&
      about.epicId === epicId &&
      about.register === register
    ) {
      changedInChat = new Set([...changedInChat, about.id]);
    }
    onChatApplied();
  }

  async function drop(): Promise<void> {
    if (!selected || !dropReason.trim()) return;
    askingTrigger = false;
    const itemId = selected.item_id;
    const reason = dropReason.trim();
    if ((await onDrop(itemId, reason)) === false) {
      refusedReasons.set(itemId, reason);
      return;
    }
    refusedReasons.delete(itemId);
    // Another item may be selected by now, with a reason of its own.
    if (selectedId === itemId) dropReason = '';
  }

  async function acceptRemaining(): Promise<void> {
    confirmingRemaining = false;
    const withoutProposal = openItems.length - proposedCount;
    const askedAt = forgotten;
    const taken = await onAcceptRemaining();
    if (taken && askedAt === forgotten) remaining = { ...taken, withoutProposal };
  }

  function edit(): void {
    askingTrigger = false;
    promoting = false;
    editing = true;
  }

  /** Sends the operator's words on the item or on the plan drafted for it. */
  function instruct(text: string): void {
    if (selected && text.trim()) void workOn(selected.item_id, onInstruct, text.trim());
  }

  /**
   * Sends an act whose read-back or draft belongs to the item. One that is refused leaves them where
   * they were.
   */
  async function workOn<Words extends string[]>(
    itemId: string,
    act: (itemId: string, ...words: Words) => void | Promise<boolean>,
    ...words: Words
  ): Promise<void> {
    const before = asked;
    const now = { review: shownReview, itemId };
    asked = now;
    const taken = await act(itemId, ...words);
    if (taken === false && asked === now) asked = before;
  }

  /** Has a plan drafted for the item, or shows the one that waits. */
  function promote(): void {
    if (!selected) return;
    askingTrigger = false;
    editing = false;
    promoting = true;
    if (!drafted || !isWorkedOn) void workOn(selected.item_id, onPromote);
  }

  function acceptReadBack(): void {
    if (selected) onAcceptReadBack(selected.item_id);
    editing = false;
  }

  function discardReadBack(): void {
    if (selected) onDiscardReadBack(selected.item_id);
    editing = false;
  }

  function stagePlan(): void {
    if (selected) onStagePlan(selected.item_id);
    promoting = false;
  }

  function leaveDraft(): void {
    if (selected) onBack(selected.item_id);
    promoting = false;
  }
</script>

{#snippet stillOpen(leftOpen: number, withoutProposal: number)}
  {#if leftOpen > 0}
    <p>{$t('control.review.remaining_left', { count: leftOpen })}</p>
  {/if}
  {#if withoutProposal > 0}
    <p>{$t('control.review.remaining_none', { count: withoutProposal })}</p>
  {/if}
{/snippet}

{#snippet microphone(field: HTMLTextAreaElement | undefined)}
  <VoiceInput target={field} {project} subject={selected?.item_id} />
{/snippet}

<Dialog
  {open}
  title={$t('control.review.title', { epic: epicId, register })}
  size={chatShown ? 'wide' : 'default'}
  footer={!(chatShown && chatLayout.sideTakesSpace)}
  onClose={dismiss}
  testid="review-modal"
>
  <div class="review-modal__head">
    <span class="review-modal__progress" data-testid="review-progress">
      {$t('control.review.progress', { done: review?.decided ?? 0, total: review?.total ?? 0 })}
    </span>
    <span class="review-modal__open" data-testid="review-open-count">
      {$t('control.review.open_count', { count: openItems.length })}
    </span>
  </div>

  {#if notice}
    <p class="review-modal__notice" data-testid="review-notice" role="alert">{notice}</p>
  {/if}

  <div role="status">
    {#if remaining}
      <div class="review-modal__told" data-testid="review-remaining-told">
        <p>
          {$t('control.review.remaining_taken', { count: remaining.sent - remaining.leftOpen })}
        </p>
        {@render stillOpen(remaining.leftOpen, remaining.withoutProposal)}
      </div>
    {/if}
  </div>

  <div
    class="review-modal__frame"
    class:review-modal__frame--chat={chatShown}
    bind:this={frame}
    bind:clientWidth={frameWidth}
  >
  <div
    class="review-modal__host"
    data-testid="review-object-column"
    hidden={chatLayout.sideTakesSpace}
    style:inline-size={chatShown ? `${chatLayout.objectWidth}px` : undefined}
  >
    <div class="review-modal__body">
    <nav class="review-modal__items" aria-label={$t('control.review.items')}>
      <h3 class="review-modal__subtitle">{$t('control.review.items')}</h3>
      {#if review && review.items.length > 0}
        <ul class="review-modal__list list-rows">
          {#each review.items as item (item.item_id)}
            <li class="review-modal__row">
              <Button
                variant="secondary"
                size="sm"
                aria-current={selectedId === item.item_id ? 'true' : undefined}
                data-testid={`review-item-${item.item_id}`}
                on:click={() => select(item)}
              >
                <span class="review-modal__item-id mono">{item.item_id}</span>
                <span class="review-modal__item-text">{item.statement}</span>
                <StatusLabel fixed tone={toneOf(item.disposition)} label={stateLabel(item.disposition)} />
                {#if changedInChat.has(item.item_id)}
                  <span
                    class="review-modal__changed"
                    data-testid={`review-changed-${item.item_id}`}
                  >
                    {$t('control.chat.changed_in_chat')}
                  </span>
                {/if}
              </Button>
            </li>
          {/each}
        </ul>
      {:else}
        <p class="review-modal__empty" data-testid="review-empty">
          {$t('control.review.no_items')}
        </p>
      {/if}
    </nav>

    <section class="review-modal__detail">
      {#if selected}
        <h3 class="review-modal__statement" data-testid="review-statement">
          {selected.statement}
        </h3>
        {#if selected.trust === 'untrusted'}
          <p class="review-modal__untrusted" data-testid="review-untrusted">
            {$t('control.review.untrusted')} · {$t('control.review.untrusted_text')}
          </p>
        {/if}

        <dl class="review-modal__facts">
          <dt>{$t('control.review.rules')}</dt>
          <dd data-testid="review-rules">
            {#if selected.rules.length > 0}
              <ul class="review-modal__rules list-rows">
                {#each selected.rules as rule}
                  <li>{rule}</li>
                {/each}
              </ul>
            {:else}
              {$t('control.review.rules_empty')}
            {/if}
          </dd>
          <dt>{$t('control.review.origin')}</dt>
          <dd data-testid="review-origin">{selected.origin}</dd>
          {#if selected.proposal && hasKnownProposal(selected)}
            <dt>{$t('control.review.proposal')}</dt>
            <dd data-testid="review-proposal">
              {proposalWord(selected)} · {selected.proposal.rationale}
            </dd>
          {/if}
        </dl>

        <div class="review-modal__actions">
          <Button
            variant="secondary"
            data-testid="review-keep"
            disabled={busy}
            on:click={keep}
          >
            {$t('control.review.keep_finding', { register })}
          </Button>
          <Button
            variant="secondary"
            data-testid="review-move"
            disabled={busy}
            on:click={move}
          >
            {$t('control.review.keep_watch', { register })}
          </Button>
          <Button
            variant="secondary"
            data-testid="review-promote"
            disabled={busy}
            on:click={promote}
          >
            {$t('control.review.promote')}
          </Button>
          <Button variant="secondary" data-testid="review-edit" disabled={busy} on:click={edit}>
            {$t('control.review.edit')}
          </Button>
          <Button
            variant="secondary"
            data-testid="review-chat"
            disabled={busy}
            on:click={openChat}
          >
            {$t('control.review.chat')}
          </Button>
        </div>

        {#if askingTrigger}
          <div class="review-modal__actions" data-testid="review-trigger">
            <p id="review-trigger-question">{$t('control.review.trigger')}</p>
            {#each WATCH_TRIGGERS as trigger (trigger)}
              <Button
                variant="secondary"
                aria-describedby="review-trigger-question"
                data-testid={`review-trigger-${trigger}`}
                disabled={busy}
                on:click={() => watch(trigger)}
              >
                {$t(TRIGGER_WORDS[trigger])}
              </Button>
            {/each}
          </div>
        {/if}

        <div class="review-modal__drop">
          <TextField
            label={$t('control.review.drop_reason')}
            testid="review-drop-reason"
            bind:value={dropReason}
            autocomplete="off"
          />
          <Button
            variant="secondary"
            data-testid="review-drop"
            disabled={busy || !dropReason.trim()}
            on:click={drop}
          >
            {$t('control.review.drop')}
          </Button>
        </div>

        {#if editing}
          {#key selected.item_id}
            <div class="review-modal__edit" data-testid="review-edit-panel">
              <Compose
                label={$t('control.review.instruct_plan')}
                sendLabel={$t('control.review.instruct_again')}
                inputTestid="review-instruction"
                submitTestid="review-instruct"
                disabled={busy}
                tools={microphone}
                onsend={instruct}
              />
            </div>
          {/key}
        {/if}

        {#if readBack && isWorkedOn}
          <div class="review-modal__read-back" data-testid="review-read-back">
            <h4 class="review-modal__subtitle">{$t('control.review.read_back')}</h4>
            {#if readBack.before}
              <p class="review-modal__before">{readBack.before}</p>
            {/if}
            {#if readBack.after}
              <p class="review-modal__after">{readBack.after}</p>
            {/if}
            <div class="review-modal__actions">
              <Button
                variant="secondary"
                data-testid="review-read-back-accept"
                disabled={busy}
                on:click={acceptReadBack}
              >
                {$t('control.review.accept_change')}
              </Button>
              <Button
                variant="secondary"
                data-testid="review-read-back-instruct"
                disabled={busy}
                on:click={() => (editing = true)}
              >
                {$t('control.review.instruct_again')}
              </Button>
              <Button
                variant="secondary"
                data-testid="review-read-back-discard"
                disabled={busy}
                on:click={discardReadBack}
              >
                {$t('control.review.discard')}
              </Button>
            </div>
          </div>
        {/if}

        {#if promoting && drafted && isWorkedOn}
          {#key selected.item_id}
            <div class="review-modal__draft" data-testid="review-drafted-plan">
              <h4 class="review-modal__subtitle">{$t('control.review.draft_plan')}</h4>
              <p class="review-modal__draft-id mono">{drafted.plan_id}</p>
              {#if drafted.objective}
                <p>{drafted.objective}</p>
              {/if}
              <ul class="review-modal__rules list-rows">
                {#each drafted.deliverables as deliverable}
                  <li>{deliverable}</li>
                {/each}
              </ul>
              <Compose
                label={$t('control.review.instruct_plan')}
                sendLabel={$t('control.review.instruct_again')}
                inputTestid="review-plan-instruction"
                submitTestid="review-plan-redraft"
                disabled={busy}
                tools={microphone}
                onsend={instruct}
              />
              <div class="review-modal__actions">
                <Button
                  variant="secondary"
                  data-testid="review-plan-stage"
                  disabled={busy}
                  on:click={stagePlan}
                >
                  {$t('control.review.stage_plan')}
                </Button>
                <Button
                  variant="ghost"
                  data-testid="review-plan-back"
                  disabled={busy}
                  on:click={leaveDraft}
                >
                  {$t('control.review.back')}
                </Button>
              </div>
            </div>
          {/key}
        {/if}
      {:else}
        <p class="review-modal__empty">{$t('control.review.select_item')}</p>
        <div class="review-modal__actions">
          <Button
            variant="secondary"
            data-testid="review-chat"
            disabled={busy}
            on:click={openChat}
          >
            {$t('control.review.chat')}
          </Button>
        </div>
      {/if}

      {#if confirmingRemaining}
        <div class="review-modal__confirm" data-testid="review-remaining-confirm">
          <ul class="review-modal__rules list-rows">
            {#each openItems as item (item.item_id)}
              <li>
                <span class="mono">{item.item_id}</span>
                {item.statement}
                <span class="review-modal__proposal">{proposalLine(item)}</span>
              </li>
            {/each}
          </ul>
          {#if decidedCount > 0}
            <p>{$t('control.review.accept_remaining_confirm', { count: decidedCount })}</p>
          {:else}
            {@render stillOpen(proposedCount, openItems.length - proposedCount)}
          {/if}
        </div>
      {/if}
    </section>
    </div>
  </div>
  {#if chatShown}
    <SideColumn
      width={chatLayout.sideWidth}
      takesSpace={chatLayout.sideTakesSpace}
      onHide={() => void hideChat()}
    >
      {#snippet side()}
        {#if chatStore}
          <Chat
            subject={chatTarget}
            scope={chatTarget.kind === 'item' ? 'item' : 'register'}
            project={project ?? null}
            store={chatStore}
            hideAct={false}
            onhide={() => void hideChat()}
          />
        {/if}
      {/snippet}
    </SideColumn>
  {/if}
  </div>

  <svelte:fragment slot="footer">
    <Button variant="ghost" data-testid="review-close" on:click={close}>
      {$t('common.action.close')}
    </Button>
    {#if confirmingRemaining}
      {#if decidedCount > 0}
        <Button
          variant="secondary"
          data-testid="review-remaining-yes"
          disabled={busy}
          on:click={acceptRemaining}
        >
          {$t('control.review.accept')}
        </Button>
      {/if}
      <Button
        variant="ghost"
        data-testid="review-remaining-no"
        on:click={() => (confirmingRemaining = false)}
      >
        {$t('control.review.back')}
      </Button>
    {:else}
      <Button
        variant="secondary"
        data-testid="review-accept-remaining"
        disabled={busy || proposedCount === 0}
        on:click={() => {
          remaining = null;
          confirmingRemaining = true;
        }}
      >
        {$t('control.review.accept_remaining', { count: proposedCount })}
      </Button>
    {/if}
    <Button variant="primary" data-testid="review-commit" disabled={busy} on:click={onCommit}>
      {$t('control.review.finish')}
    </Button>
  </svelte:fragment>
</Dialog>

<style>
  .review-modal__head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-2);
  }

  .review-modal__progress,
  .review-modal__open {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  /*
   * The item and, beside it, its chat. The chat's column needs a height of its own to scroll its
   * transcript in, so the frame takes one while the chat is shown; alone, the item keeps its own.
   */
  .review-modal__frame {
    display: flex;
    flex-direction: row;
    align-items: stretch;
    min-inline-size: 0;
    min-block-size: 0;
  }

  .review-modal__frame--chat {
    block-size: 60vh;
    gap: var(--space-4);
  }

  .review-modal__host {
    container-type: inline-size;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-height: 0;
  }

  .review-modal__frame--chat .review-modal__host {
    flex: 0 0 auto;
    overflow-y: auto;
  }

  /* The item stays mounted while the chat takes the space: what was typed for it is kept. */
  .review-modal__host[hidden] {
    display: none;
  }

  .review-modal__changed {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .review-modal__body {
    display: grid;
    grid-template-columns: minmax(9rem, 12rem) 1fr;
    gap: var(--space-4);
    min-height: 0;
  }

  .review-modal__items,
  .review-modal__detail {
    min-height: 0;
    overflow-y: auto;
    max-block-size: 60vh;
  }

  .review-modal__list,
  .review-modal__rules {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .review-modal__list li {
    margin: 0;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .review-modal__rules li {
    margin: 0;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  /* A row is a Button; its three parts stand one under the other, and the whole row is the target. */
  .review-modal__row :global(.btn) {
    display: flex;
    inline-size: 100%;
    min-block-size: 44px;
    block-size: auto;
    padding: var(--space-2);
    white-space: normal;
    text-align: start;
    justify-content: flex-start;
  }

  .review-modal__row :global(.btn__content) {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-1);
  }

  .review-modal__row :global(.btn[aria-current='true']) {
    border-color: var(--color-brand);
    background-color: var(--color-brand-subtle);
  }

  .review-modal__item-id {
    font-size: var(--text-xs);
  }

  .review-modal__item-text {
    font-size: var(--text-sm);
    white-space: normal;
  }

  .review-modal__subtitle {
    margin: 0 0 var(--space-2) 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .review-modal__statement {
    margin: 0 0 var(--space-2) 0;
    font-size: var(--text-base);
  }

  .review-modal__facts {
    display: grid;
    grid-template-columns: max-content 1fr;
    gap: var(--space-1) var(--space-3);
    margin: 0 0 var(--space-3) 0;
    font-size: var(--text-sm);
  }

  .review-modal__untrusted {
    margin: 0 0 var(--space-2) 0;
    padding: var(--space-2);
    border-left: 3px solid var(--color-attention);
    background-color: var(--color-attention-subtle);
    font-size: var(--text-xs);
  }

  .review-modal__actions,
  .review-modal__drop {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    align-items: flex-end;
  }

  .review-modal__read-back,
  .review-modal__draft,
  .review-modal__edit,
  .review-modal__drop {
    flex-direction: column;
    align-items: stretch;
    margin-top: var(--space-3);
    padding: var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
  }

  .review-modal__before {
    margin: 0;
    text-decoration: line-through;
    color: var(--color-text-muted);
  }

  .review-modal__after {
    margin: 0;
  }

  .review-modal__told p {
    margin: 0;
    font-size: var(--text-sm);
  }

  .review-modal__proposal {
    display: block;
    color: var(--color-text-secondary);
  }

  .review-modal__confirm {
    flex: 1 1 100%;
    margin: var(--space-3) 0 0 0;
    font-size: var(--text-sm);
  }

  .review-modal__notice {
    margin: 0;
    padding: var(--space-2);
    background-color: var(--color-danger-subtle);
    color: var(--color-danger);
    font-size: var(--text-sm);
    /* One line for each refused act. */
    white-space: pre-line;
  }

  .review-modal__empty {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  @container (max-width: 30rem) {
    .review-modal__body {
      grid-template-columns: 1fr;
    }

    .review-modal__items,
    .review-modal__detail {
      max-block-size: none;
    }
  }
</style>
