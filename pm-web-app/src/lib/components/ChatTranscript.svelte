<script lang="ts">
  import { tick } from 'svelte';
  import type { ChatProposal, ChatScopeKind, ChatSubject, LocalChatTurn } from '../chat/types';
  import { dayOf, formatDay } from '../display/format';
  import { currentLocale, t } from '../i18n';
  import Button from './Button.svelte';
  import ChatTurn from './ChatTurn.svelte';
  import ProposalCard from './ProposalCard.svelte';

  export interface ChatTranscriptProps {
    turns: LocalChatTurn[];
    scope?: ChatScopeKind;
    subject?: ChatSubject | null;
    subjectLabel?: string;
    localDevice?: string | null;
    hasOlder?: boolean;
    loadingOlder?: boolean;
    announcement?: string;
    focusTurnId?: string | null;
    /** Counts navigation requests, so a repeated request for the same turn scrolls again. */
    focusRequest?: number;
    proposal?: ChatProposal | null;
    proposalBusy?: boolean;
    proposalVersion?: number | null;
    plan?: string;
    endedNotice?: string;
    /** The chat's scroll memory: the position is kept per chat across a hide (`chat.adoc#placement`). */
    scrollKey?: string;
    onloadolder?: () => Promise<void> | void;
    onretry?: (clientTurnId: string) => void;
    onedit?: (clientTurnId: string) => void;
    onlostretry?: (turnId: string) => void;
    onacceptproposal?: (turnId: string) => void;
    onrejectproposal?: (turnId: string) => void;
    /** The mount's own words for the proposal's acts, where it names them. */
    acceptLabel?: string | null;
    rejectLabel?: string | null;
    /** The project a follow-up proposal opens its start in, where the mount knows it. */
    followUpProject?: string | null;
  }

  let {
    turns,
    scope = 'plan',
    subject = null,
    subjectLabel = '',
    localDevice = null,
    hasOlder = false,
    loadingOlder = false,
    announcement = '',
    focusTurnId = null,
    focusRequest = 0,
    proposal = null,
    proposalBusy = false,
    proposalVersion = null,
    plan = '',
    endedNotice = '',
    scrollKey = '',
    onloadolder,
    onretry,
    onedit,
    onlostretry,
    onacceptproposal,
    onrejectproposal,
    acceptLabel = null,
    rejectLabel = null,
    followUpProject = null,
  }: ChatTranscriptProps = $props();

  let logEl: HTMLElement | undefined = $state();
  let pinnedToBottom = $state(true);
  let hasUnreadReply = $state(false);
  let missingFocusTurnId = $state<string | null>(null);
  let topLoading = false;
  let userScrolledDuringLoad = false;
  let pendingUserTop = 0;
  let previousTurnCount = 0;
  let previousFirstId: string | null = null;
  let previousLastText = '';
  let scrolledFocusTurnId = '';
  /** The navigation request the scroll last served, so a repeated "Show it" scrolls again. */
  let scrolledRequest = -1;
  /** The scroll memory's key, and the position a previous mount of the same chat left. */
  const SCROLL_KEY_PREFIX = 'pm_chat_scroll:';
  let restoredScrollKey = '';

  /** Keeps the reader's place for this chat, so hiding and returning never jumps to the end. */
  function saveScroll(): void {
    if (!scrollKey || !logEl) {
      return;
    }
    try {
      sessionStorage.setItem(SCROLL_KEY_PREFIX + scrollKey, String(Math.round(logEl.scrollTop)));
    } catch {
      // A browser that refuses storage keeps the position for this mount only.
    }
  }

  let isBusy = $derived(
    turns.some((turn) => turn.author !== 'operator' && turn.status === 'streaming'),
  );

  function dayKeyOf(iso: string): string {
    const day = dayOf(iso);
    if (!day) return '';
    return `${day.getFullYear()}-${day.getMonth() + 1}-${day.getDate()}`;
  }

  function sameGroup(prev: LocalChatTurn | undefined, curr: LocalChatTurn): boolean {
    if (!prev) return false;
    if (prev.kind === 'notice' || curr.kind === 'notice') return false;
    if (curr.delivery === 'not_sent' || prev.delivery === 'not_sent') return false;
    if (dayKeyOf(prev.at) !== dayKeyOf(curr.at)) return false;
    return prev.author === curr.author && (prev.model ?? null) === (curr.model ?? null);
  }

  /**
   * @param all the loaded turns
   * @param index the index of a lost role turn
   * @returns whether the operator message that produced it is loaded, so Try again can re-send it
   */
  function hasOperatorSource(all: LocalChatTurn[], index: number): boolean {
    for (let cursor = index - 1; cursor >= 0; cursor--) {
      const previous = all[cursor];
      if (previous.author === 'operator') {
        return previous.text.trim().length > 0;
      }
    }
    return false;
  }

  function handleScroll(): void {
    if (!logEl) return;
    saveScroll();
    if (topLoading) {
      userScrolledDuringLoad = true;
      pendingUserTop = logEl.scrollTop;
    }
    const distanceFromBottom = logEl.scrollHeight - logEl.scrollTop - logEl.clientHeight;
    pinnedToBottom = distanceFromBottom <= 24;
    if (pinnedToBottom) {
      hasUnreadReply = false;
    }
    if (logEl.scrollTop <= 16 && hasOlder && !loadingOlder && !topLoading && onloadolder) {
      void loadOlderPreservingAnchor();
    }
  }

  function jumpToBottom(): void {
    if (!logEl) return;
    logEl.scrollTop = logEl.scrollHeight;
    pinnedToBottom = true;
    hasUnreadReply = false;
    saveScroll();
  }

  function findTurnElement(container: HTMLElement, targetTurnId: string): HTMLElement | null {
    const nodes = container.querySelectorAll('[data-turn-id]');
    for (const node of nodes) {
      if (node instanceof HTMLElement && node.getAttribute('data-turn-id') === targetTurnId) {
        return node;
      }
    }
    return null;
  }

  async function loadOlderPreservingAnchor(): Promise<void> {
    if (!logEl || !onloadolder || topLoading) return;
    topLoading = true;
    userScrolledDuringLoad = false;
    const beforeHeight = logEl.scrollHeight;
    const beforeTop = logEl.scrollTop;
    pendingUserTop = beforeTop;
    const anchorEl = logEl.querySelector('[data-turn-id]');
    const anchorId = anchorEl instanceof HTMLElement ? anchorEl.getAttribute('data-turn-id') : null;
    const beforeAnchorTop = anchorEl instanceof HTMLElement ? anchorEl.offsetTop : 0;
    try {
      await onloadolder();
      await tick();
      if (!logEl) return;
      const baseTop = userScrolledDuringLoad ? pendingUserTop : beforeTop;
      if (anchorId) {
        const afterAnchorEl = findTurnElement(logEl, anchorId);
        if (afterAnchorEl) {
          const offsetDelta = afterAnchorEl.offsetTop - beforeAnchorTop;
          if (offsetDelta > 0) {
            logEl.scrollTop = baseTop + offsetDelta;
            return;
          }
        }
      }
      logEl.scrollTop = baseTop + (logEl.scrollHeight - beforeHeight);
    } finally {
      topLoading = false;
      userScrolledDuringLoad = false;
    }
  }

  // A chat the page re-mounts returns to the place the reader left, per chat (`chat.adoc#placement`).
  $effect(() => {
    const key = scrollKey;
    const element = logEl;
    if (!key || !element || restoredScrollKey === key) {
      return;
    }
    restoredScrollKey = key;
    let stored: number | null = null;
    try {
      const raw = sessionStorage.getItem(SCROLL_KEY_PREFIX + key);
      if (raw !== null) {
        stored = Number.parseInt(raw, 10);
      }
    } catch {
      stored = null;
    }
    if (stored === null || Number.isNaN(stored)) {
      return;
    }
    void tick().then(() => {
      if (!logEl) {
        return;
      }
      logEl.scrollTop = stored as number;
      pinnedToBottom = logEl.scrollHeight - logEl.scrollTop - logEl.clientHeight <= 24;
    });
  });

  $effect(() => {
    const count = turns.length;
    const firstId = turns[0]?.turn_id ?? null;
    const lastText = turns[turns.length - 1]?.text ?? '';
    const prepended =
      firstId !== null &&
      previousFirstId !== null &&
      firstId !== previousFirstId &&
      count > previousTurnCount;
    const appendedOrUpdated =
      !prepended && (count > previousTurnCount || lastText !== previousLastText);

    previousTurnCount = count;
    previousFirstId = firstId;
    previousLastText = lastText;

    if (
      appendedOrUpdated &&
      (!focusTurnId ||
        scrolledFocusTurnId === focusTurnId ||
        missingFocusTurnId === focusTurnId)
    ) {
      if (pinnedToBottom) {
        void tick().then(() => {
          if (logEl) {
            logEl.scrollTop = logEl.scrollHeight;
          }
        });
      } else {
        hasUnreadReply = true;
      }
    }
  });

  $effect(() => {
    // Track turns, hasOlder, and loadingOlder reactively so delayed/paged focus resolution re-runs.
    const count = turns.length;
    const morePages = hasOlder;
    const paging = loadingOlder;
    const request = focusRequest;
    if (!focusTurnId) {
      scrolledFocusTurnId = '';
      scrolledRequest = -1;
      missingFocusTurnId = null;
      return;
    }
    if (
      !logEl ||
      (focusTurnId === scrolledFocusTurnId && request === scrolledRequest) ||
      (focusTurnId === missingFocusTurnId && request === scrolledRequest)
    ) {
      return;
    }
    const match = findTurnElement(logEl, focusTurnId);
    if (match) {
      scrolledFocusTurnId = focusTurnId;
      scrolledRequest = request;
      missingFocusTurnId = null;
      pinnedToBottom = false;
      // A proposal card stands in a sibling wrapper after its turn; scroll the card when there is one.
      const next = match.nextElementSibling;
      const card =
        next instanceof HTMLElement && next.classList.contains('chat-transcript__proposal')
          ? next
          : match;
      card.scrollIntoView?.({ block: 'nearest' });
    } else if (count > 0 && !morePages && !paging) {
      missingFocusTurnId = focusTurnId;
      scrolledRequest = request;
      jumpToBottom();
    }
  });
</script>

<div class="chat-transcript">
  <div class="sr-only" data-testid="chat-announcement" aria-live="polite" aria-atomic="true">
    {announcement}
  </div>

  {#if hasOlder}
    <div class="chat-transcript__older">
      <Button
        variant="ghost"
        size="sm"
        disabled={loadingOlder}
        onclick={() => void loadOlderPreservingAnchor()}
      >
        {loadingOlder ? '…' : $t('control.chat.pinned.show')}
      </Button>
    </div>
  {/if}

  <div
    bind:this={logEl}
    class="chat-transcript__log"
    role="log"
    aria-busy={isBusy ? 'true' : undefined}
    onscroll={handleScroll}
  >
    {#each turns as turn, idx (turn.turn_id)}
      {@const prev = idx > 0 ? turns[idx - 1] : undefined}
      {@const showDay = !prev || dayKeyOf(prev.at) !== dayKeyOf(turn.at)}
      {#if showDay}
        <div class="chat-transcript__day" data-testid="chat-day-divider">
          <span>{formatDay(turn.at, $currentLocale)}</span>
        </div>
      {/if}
      <ChatTurn
        {turn}
        grouped={sameGroup(prev, turn)}
        {scope}
        {subject}
        {subjectLabel}
        deviceName={turn.author === 'operator' && localDevice ? localDevice : null}
        {onretry}
        {onedit}
        onlostretry={onlostretry && hasOperatorSource(turns, idx) ? () => onlostretry(turn.turn_id) : undefined}
      />
      {#if proposal && proposal.turn_id === turn.turn_id}
        <div class="chat-transcript__proposal">
          <ProposalCard
            {proposal}
            {subject}
            {subjectLabel}
            {plan}
            appliedVersion={proposalVersion}
            busy={proposalBusy}
            acceptLabel={acceptLabel}
            rejectLabel={rejectLabel}
            followUpProject={followUpProject}
            onaccept={onacceptproposal}
            onreject={onrejectproposal}
          />
        </div>
      {/if}
    {/each}
    {#if endedNotice}
      <p class="chat-transcript__ended" data-testid="chat-ended-notice">{endedNotice}</p>
    {/if}
  </div>

  {#if hasUnreadReply}
    <div class="chat-transcript__pill">
      <Button variant="secondary" size="sm" onclick={jumpToBottom}>
        {$t('web.chat.new_reply')}
      </Button>
    </div>
  {/if}
</div>

<style>
  .chat-transcript {
    position: relative;
    display: flex;
    flex-direction: column;
    flex: 1;
    min-height: 0;
  }

  .chat-transcript__older {
    display: flex;
    justify-content: center;
    padding: var(--space-1) 0;
  }

  .chat-transcript__log {
    position: relative;
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
  }

  .chat-transcript__day {
    display: flex;
    justify-content: center;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    margin: var(--space-2) 0;
  }

  .chat-transcript__pill {
    position: sticky;
    bottom: var(--space-2);
    align-self: center;
    z-index: var(--layer-sticky);
  }

  .chat-transcript__proposal {
    display: flex;
    flex-direction: column;
  }

  .chat-transcript__ended {
    margin: 0;
    padding: var(--space-1) 0;
    text-align: center;
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
    border: 0;
  }
</style>
