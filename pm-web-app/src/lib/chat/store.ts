import { writable, type Readable } from 'svelte/store';
import type { EventStreamState } from '../api/client';
import {
  acceptChatProposal,
  createClientTurnId,
  endChat,
  isMissingChatError,
  openChat,
  readChat,
  readPlanSnapshot,
  readPlanVersion,
  rejectChatProposal,
  sendChatTurn,
  stopChatTurn,
  subscribeTargetEvents,
} from './client';
import { storageKeyForDraft } from './routes';
import {
  isChatEndedState,
  type CataloguedChatEvent,
  type ChatEndedPayload,
  type ChatEventPayloadMap,
  type ChatProposalPayload,
  type ChatResource,
  type ChatStatus,
  type ChatTarget,
  type ChatTurn,
  type ChatTurnCompletedPayload,
  type ChatTurnDeltaPayload,
  type ChatTurnProgressPayload,
  type ChatTurnStartedPayload,
  type LocalChatTurn,
  type MessageText,
  type ProposalState,
} from './types';

export type ChatAct = 'accept' | 'reject' | 'stop' | 'end';

/** What an act failure line states: the act, and the refusal's finding when it names one. */
export interface ChatActFailure {
  act: ChatAct;
  finding: MessageText | null;
}

export interface ChatStoreState {
  target: ChatTarget;
  /** Whether the chat is about ended work's archived record: the record is read-only, the chat acts. */
  archive: boolean;
  chat: ChatResource | null;
  turns: LocalChatTurn[];
  hasOlder: boolean;
  oldestTurnId: string | null;
  loading: boolean;
  loadingOlder: boolean;
  sending: boolean;
  proposalBusy: boolean;
  error: unknown;
  /** A failed page read only, so the older-turns retry never speaks for another act. */
  olderError: unknown;
  /** The failure line of the last Accept, Reject, Stop or End, cleared by the next act. */
  failure: ChatActFailure | null;
  draft: string;
  endedBy: ChatEndedPayload | null;
  streamState: EventStreamState;
  /** Replies that completed while the chat was hidden, for the act's `CountBadge`. */
  hiddenReplies: number;
}

export interface ChatStore extends Readable<ChatStoreState> {
  connect: (options?: { turnId?: string | null }) => Promise<void>;
  disconnect: () => void;
  retryStream: () => void;
  openNew: () => Promise<ChatResource | null>;
  loadOlder: () => Promise<void>;
  loadToTurn: (turnId: string) => Promise<boolean>;
  setDraft: (text: string) => void;
  /** Marks the chat hidden or shown; a hidden chat counts the replies that complete meanwhile. */
  setVisible: (visible: boolean) => void;
  send: (overrideText?: string) => Promise<void>;
  retryTurn: (clientTurnId: string) => Promise<void>;
  editFailedTurn: (clientTurnId: string) => void;
  stopReply: (turnId?: string) => Promise<void>;
  acceptProposal: (turnId: string) => Promise<void>;
  rejectProposal: (turnId: string) => Promise<void>;
  end: () => Promise<void>;
}

interface StoredDraft {
  chatId: string | null;
  text: string;
  clientTurnId: string | null;
}

const MAX_BUFFERED_STREAM_EVENTS = 500;

function readStoredDraft(key: string): StoredDraft {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return { chatId: null, text: '', clientTurnId: null };
    const parsed = JSON.parse(raw) as Partial<StoredDraft>;
    if (typeof parsed.text === 'string') {
      return {
        chatId: typeof parsed.chatId === 'string' ? parsed.chatId : null,
        text: parsed.text,
        clientTurnId: typeof parsed.clientTurnId === 'string' ? parsed.clientTurnId : null,
      };
    }
    return { chatId: null, text: raw, clientTurnId: null };
  } catch {
    return { chatId: null, text: '', clientTurnId: null };
  }
}

function writeStoredDraft(
  key: string,
  chatId: string | null,
  text: string,
  clientTurnId: string | null = null,
): void {
  try {
    if (!text) {
      localStorage.removeItem(key);
      return;
    }
    localStorage.setItem(
      key,
      JSON.stringify(clientTurnId ? { chatId, text, clientTurnId } : { chatId, text }),
    );
  } catch {
    // Ignore storage failures so sending stays unaffected.
  }
}

function clearStoredDraft(key: string): void {
  try {
    localStorage.removeItem(key);
  } catch {
    // Ignore storage failures.
  }
}

/**
 * @param clientTurnId the id the failed POST carried
 * @param text the turn's text
 * @param at when the turn was restored
 * @returns the Not-sent operator turn a stored draft stands for
 */
function notSentOperatorTurn(clientTurnId: string, text: string, at: string): LocalChatTurn {
  return {
    turn_id: clientTurnId,
    client_turn_id: clientTurnId,
    kind: 'message',
    author: 'operator',
    status: 'failed',
    delivery: 'not_sent',
    format: 'plain',
    untrusted: false,
    model: null,
    text,
    steps: [],
    refs: [],
    at,
    reason: null,
    lines: [],
  };
}

/**
 * @param turns every loaded turn
 * @returns the operator turns whose POST is in flight or whose POST failed
 */
function pendingOperatorTurns(turns: LocalChatTurn[]): LocalChatTurn[] {
  return turns.filter(
    (turn) =>
      turn.author === 'operator' && (turn.delivery === 'not_sent' || turn.delivery === 'sending'),
  );
}

function collectIdsAfter(seqMap: ReadonlyMap<string, number>, baseline: number): Set<string> {
  const result = new Set<string>();
  for (const [id, seq] of seqMap) {
    if (seq > baseline) {
      result.add(id);
    }
  }
  return result;
}

function localDeliveryFields(prev: LocalChatTurn | undefined): Partial<LocalChatTurn> {
  if (!prev) return {};
  return {
    ...(prev.client_turn_id ? { client_turn_id: prev.client_turn_id } : {}),
    ...(prev.delivery ? { delivery: prev.delivery } : {}),
  };
}

function mergeServerTurn(
  turn: ChatTurn,
  prev: LocalChatTurn | undefined,
  contentTouchedTurns: ReadonlySet<string>,
  progressTouchedTurns: ReadonlySet<string>,
): LocalChatTurn {
  if (prev && contentTouchedTurns.has(turn.turn_id)) {
    if (prev.status === 'streaming' && turn.status !== 'streaming') {
      return {
        ...prev,
        status: turn.status,
        reason: turn.reason ?? prev.reason,
        refs: turn.refs.length > 0 ? turn.refs : prev.refs,
        lines: (turn.lines?.length ?? 0) > 0 ? turn.lines : prev.lines,
      };
    }
    return prev;
  }
  if (prev && progressTouchedTurns.has(turn.turn_id)) {
    const steps = prev.steps.length >= turn.steps.length ? prev.steps : turn.steps;
    return {
      ...turn,
      steps,
      ...localDeliveryFields(prev),
    };
  }
  return {
    ...turn,
    ...localDeliveryFields(prev),
  };
}

function shouldRetainPendingTurn(
  turn: LocalChatTurn,
  seenIds: ReadonlySet<string>,
  retainedAcceptedTurns: ReadonlySet<string>,
): boolean {
  if (seenIds.has(turn.turn_id)) return false;
  if (turn.delivery === 'not_sent' || turn.delivery === 'sending') return true;
  return turn.delivery === 'accepted' && retainedAcceptedTurns.has(turn.turn_id);
}

function mergeServerAndPending(
  serverTurns: ChatTurn[],
  previousTurns: LocalChatTurn[],
  contentTouchedTurns: ReadonlySet<string>,
  progressTouchedTurns: ReadonlySet<string>,
  retainedAcceptedTurns: ReadonlySet<string>,
): LocalChatTurn[] {
  const prevById = new Map(previousTurns.map((prev) => [prev.turn_id, prev]));
  const seenIds = new Set<string>();
  const merged = serverTurns.map((turn) => {
    seenIds.add(turn.turn_id);
    return mergeServerTurn(
      turn,
      prevById.get(turn.turn_id),
      contentTouchedTurns,
      progressTouchedTurns,
    );
  });

  // Preserve pending/failed/unconfirmed accepted local turns not yet reflected in server turns.
  for (const prev of previousTurns) {
    if (shouldRetainPendingTurn(prev, seenIds, retainedAcceptedTurns)) {
      merged.push(prev);
    }
  }
  return merged;
}

function oldestServerTurnId(chat: ChatResource): string | null {
  return chat.before ?? null;
}

function nextStateAfterTurnCompleted(chat: ChatResource): ChatStatus {
  if (isChatEndedState(chat.state)) {
    return chat.state;
  }
  if (chat.proposal?.state === 'open') {
    return 'chat.read-back';
  }
  return 'chat.open';
}

function nextStateAfterProposalUpdate(
  currentState: ChatStatus,
  proposalState: ProposalState,
): ChatStatus {
  if (proposalState === 'open' || currentState !== 'chat.read-back') {
    return currentState;
  }
  return proposalState === 'accepted' ? 'chat.apply' : 'chat.open';
}

/**
 * Creates a self-contained reactive chat store bound to one `ChatTarget`.
 *
 * Follows the ordering rule: subscribes to the subject's event stream before reading chat state,
 * buffers events until the initial snapshot settles, filters events by `chat_id`, preserves newer
 * stream updates against slower snapshots, and re-reads when the stream emits `reset`.
 *
 * A store created for ended work (`{ archive }`) is about the archived record: the record never
 * changes, while the chat about it acts as any chat does - only New chat is withheld, because an
 * ended subject has one chat.
 *
 * @param target chat subject
 * @param options `{ archive }` when the chat is about ended work's archived record
 * @returns reactive store with actions
 */
export function createChatStore(
  target: ChatTarget,
  options: { archive?: boolean } = {},
): ChatStore {
  /** Whether the chat is about ended work's archived record: the record is read-only, the chat is not. */
  const archive = Boolean(options.archive);
  const draftKey = storageKeyForDraft(target);
  let pendingStoredDraft: StoredDraft | null = readStoredDraft(draftKey);
  // A draft that a failed send wrote carries the Not-sent turn's id, so a reload restores the turn.
  // The chat it belonged to is kept beside the turn: the composer may change before the first read.
  const restoredChatId = pendingStoredDraft.chatId;
  let restoredNotSentTurn: LocalChatTurn | null =
    pendingStoredDraft.clientTurnId && pendingStoredDraft.text
      ? notSentOperatorTurn(
          pendingStoredDraft.clientTurnId,
          pendingStoredDraft.text,
          new Date().toISOString(),
        )
      : null;
  // Pre-open drafts with no bound chatId remain immediately visible until connect() resolves chat.id.
  const preOpenText = pendingStoredDraft.chatId === null ? pendingStoredDraft.text : '';
  let draftTouched = false;
  let draftVersion = 0;
  /** The stream position of the latest act failure, so a snapshot that started before it cannot clear it. */
  let failureSeq = -1;
  /** The New chat open in flight, so a second press reuses it instead of opening again. */
  let openingNew: Promise<ChatResource | null> | null = null;
  /** Whether the chat is on screen; while it is hidden, completed replies are counted. */
  let chatVisible = true;

  let state: ChatStoreState = {
    target,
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
    draft: preOpenText,
    endedBy: null,
    streamState: 'connecting',
    hiddenReplies: 0,
  };

  const inner = writable<ChatStoreState>(state);
  const patch = (next: Partial<ChatStoreState>) => {
    state = { ...state, ...next };
    inner.set(state);
  };

  let unsubscribeStream: (() => void) | null = null;
  let retryStreamFn: (() => Promise<void>) | null = null;
  let initialTurnTarget: string | null = null;
  let settled = false;
  let bufferedEvents: Array<{ event: string; data: unknown }> = [];
  let readSeq = 0;
  let olderReqSeq = 0;
  let streamSeq = 0;
  let chatMetaTouchedSeq = 0;
  const turnContentTouchedSeq = new Map<string, number>();
  const turnProgressTouchedSeq = new Map<string, number>();
  const acceptedAtSeq = new Map<string, number>();
  /** The plan's version when an already-queued finding was set, so its clearance reads as applied. */
  let acceptedBaseVersion: number | null = null;
  /** Counts clearance starts, so a read from an earlier refusal cannot clear a later one. */
  let clearanceRequest = 0;

  /**
   * @returns the plan a finding about a revision names: the chat's own plan, or the plan of the
   *   decision a decision chat belongs to
   */
  function findingPlanId(): string {
    if (target.kind === 'decision' && target.scope) {
      const scope = target.scope;
      if (scope.kind === 'plan' || scope.kind === 'epic' || scope.kind === 'entry') {
        return scope.id;
      }
    }
    return target.id;
  }

  /**
   * Records an act failure on the stream clock, so a snapshot read that started earlier cannot clear it.
   *
   * @param act the act that failed
   * @param error the failure the act caught
   * @param finding the refusal's finding, or null when it names none
   */
  function recordActFailure(act: ChatAct, error: unknown, finding: MessageText | null): void {
    streamSeq += 1;
    failureSeq = streamSeq;
    patch({ error, failure: { act, finding } });
  }

  /**
   * @param text the composer text
   * @returns the id of the Not-sent operator turn that holds it, or null
   */
  function storedIdForDraftText(text: string): string | null {
    return (
      state.turns.find((turn) => turn.delivery === 'not_sent' && turn.text === text)?.client_turn_id ??
      null
    );
  }

  /**
   * @param resourceId the chat the snapshot opens
   * @param prevChatId the chat the store held before, or null on the first snapshot
   * @returns the Not-sent turn a stored draft stood for, once, when it belongs to this chat
   */
  function takeRestoredTurn(resourceId: string, prevChatId: string | null): LocalChatTurn | null {
    if (!restoredNotSentTurn || prevChatId !== null) return null;
    if (restoredChatId !== null && restoredChatId !== resourceId) {
      restoredNotSentTurn = null;
      return null;
    }
    const turn = restoredNotSentTurn;
    restoredNotSentTurn = null;
    return turn;
  }

  function resolveSnapshotDraft(
    resourceId: string,
    prevChatId: string | null,
  ): Partial<ChatStoreState> {
    if (prevChatId === resourceId) return {};
    if (prevChatId !== null) {
      pendingStoredDraft = null;
      draftTouched = false;
      const owner = pendingOperatorTurns(state.turns).find((turn) => turn.text === state.draft);
      if (state.sending || owner) {
        // A send in flight or a Not-sent turn still owns the text: the chat change keeps it.
        writeStoredDraft(draftKey, resourceId, state.draft, owner?.client_turn_id ?? null);
        return { endedBy: null };
      }
      clearStoredDraft(draftKey);
      draftVersion += 1;
      return { draft: '', endedBy: null };
    }
    const stored = pendingStoredDraft;
    pendingStoredDraft = null;
    if (!stored) return {};
    if (draftTouched) {
      writeStoredDraft(draftKey, resourceId, state.draft, storedIdForDraftText(state.draft));
      return {};
    }
    if (stored.chatId !== null && stored.chatId !== resourceId) {
      // Stored draft belongs to an earlier replaced chat: discard without leaking across chats.
      clearStoredDraft(draftKey);
      if (!state.draft) return {};
      draftVersion += 1;
      return { draft: '' };
    }
    if (stored.text && stored.chatId === null) {
      writeStoredDraft(draftKey, resourceId, stored.text, stored.clientTurnId);
    }
    if (state.draft === stored.text) return {};
    draftVersion += 1;
    return { draft: stored.text };
  }

  function applySnapshot(resource: ChatResource, baselineStreamSeq = streamSeq): void {
    const prevChatId = state.chat?.id ?? null;
    const sameChat = prevChatId === resource.id;
    let contentTouchedTurns = new Set<string>();
    let progressTouchedTurns = new Set<string>();
    let retainedAcceptedTurns = new Set<string>();
    if (sameChat) {
      contentTouchedTurns = collectIdsAfter(turnContentTouchedSeq, baselineStreamSeq);
      progressTouchedTurns = collectIdsAfter(turnProgressTouchedSeq, baselineStreamSeq);
      for (const turn of resource.turns) {
        acceptedAtSeq.delete(turn.turn_id);
      }
      retainedAcceptedTurns = collectIdsAfter(acceptedAtSeq, baselineStreamSeq);
    } else {
      turnContentTouchedSeq.clear();
      turnProgressTouchedSeq.clear();
      acceptedAtSeq.clear();
      chatMetaTouchedSeq = 0;
    }

    const restoredTurn = takeRestoredTurn(resource.id, prevChatId);
    if (restoredTurn?.text === state.draft) {
      // An edit before the first read cleared the stored id; the restored turn still owns the text.
      writeStoredDraft(
        draftKey,
        resource.id,
        restoredTurn.text,
        restoredTurn.client_turn_id ?? null,
      );
    }
    const previousTurns = sameChat ? state.turns : pendingOperatorTurns(state.turns);
    const turns = mergeServerAndPending(
      resource.turns,
      restoredTurn ? [...previousTurns, restoredTurn] : previousTurns,
      contentTouchedTurns,
      progressTouchedTurns,
      retainedAcceptedTurns,
    );
    const oldestTurnId = oldestServerTurnId(resource);
    const keepStreamMeta =
      sameChat && chatMetaTouchedSeq > baselineStreamSeq && state.chat !== null;
    const nextChat: ChatResource = keepStreamMeta
      ? {
          ...resource,
          state: state.chat!.state,
          proposal: state.chat!.proposal,
        }
      : resource;
    const draftPatch = resolveSnapshotDraft(resource.id, prevChatId);
    // A reply that only a recovery snapshot reports — the stream was away — is counted too.
    const completedBefore = new Set(
      state.turns
        .filter((turn) => turn.author !== 'operator' && turn.status === 'complete')
        .map((turn) => turn.turn_id),
    );
    const recoveredReplies = chatVisible
      ? 0
      : turns.filter(
          (turn) =>
            turn.author !== 'operator' &&
            turn.status === 'complete' &&
            !completedBefore.has(turn.turn_id),
        ).length;

    patch({
      chat: nextChat,
      turns,
      hasOlder: oldestTurnId !== null,
      oldestTurnId,
      loading: false,
      error: null,
      olderError: null,
      failure: failureSeq > baselineStreamSeq ? state.failure : null,
      ...(recoveredReplies > 0
        ? { hiddenReplies: state.hiddenReplies + recoveredReplies }
        : {}),
      ...draftPatch,
    });
  }

  async function refreshFromReset(turnId?: string | null): Promise<void> {
    const seq = ++readSeq;
    const baseline = streamSeq;
    try {
      const resource = await readChat(target);
      if (seq !== readSeq) return;
      applySnapshot(resource, baseline);
      if (turnId) {
        await loadPagesUntilTurn(turnId, seq);
      }
    } catch (error) {
      if (seq !== readSeq) return;
      patch({ error });
    }
  }

  function matchingActiveChat(chatId: string): ChatResource | null {
    return state.chat?.id === chatId ? state.chat : null;
  }

  function markTurnContentTouched(turnId: string): void {
    streamSeq += 1;
    turnContentTouchedSeq.set(turnId, streamSeq);
  }

  function markTurnProgressTouched(turnId: string): void {
    streamSeq += 1;
    turnProgressTouchedSeq.set(turnId, streamSeq);
  }

  function applyTurnStarted(payload: ChatTurnStartedPayload): void {
    const activeChat = matchingActiveChat(payload.chat_id);
    if (!activeChat) return;
    acceptedAtSeq.delete(payload.turn_id);
    markTurnContentTouched(payload.turn_id);
    const timestamp = payload.at ?? new Date().toISOString();
    const nextTurn: LocalChatTurn = {
      turn_id: payload.turn_id,
      kind: payload.kind,
      author: payload.author,
      status: payload.author === 'operator' ? 'complete' : 'streaming',
      format: payload.format,
      untrusted: payload.untrusted,
      model: payload.model ?? null,
      text: payload.text ?? '',
      steps: [],
      refs: [],
      at: timestamp,
      reason: null,
      lines: [],
    };
    const nextTurns = [...state.turns];
    const existingIndex = nextTurns.findIndex((turn) => turn.turn_id === payload.turn_id);
    if (existingIndex >= 0) {
      // A re-announced turn replaces partial text and steps cleanly while preserving local ack state.
      nextTurns[existingIndex] = {
        ...nextTurn,
        delivery: nextTurns[existingIndex].delivery,
        client_turn_id: nextTurns[existingIndex].client_turn_id,
      };
    } else {
      nextTurns.push(nextTurn);
    }
    patch({
      turns: nextTurns,
      chat: {
        ...activeChat,
        state: payload.author === 'operator' ? 'chat.turn' : 'chat.reply',
        context: payload.context ?? activeChat.context,
      },
    });
  }

  function applyTurnDelta(payload: ChatTurnDeltaPayload): void {
    if (!matchingActiveChat(payload.chat_id)) return;
    const index = state.turns.findIndex((turn) => turn.turn_id === payload.turn_id);
    if (index < 0) return;
    markTurnContentTouched(payload.turn_id);
    const nextTurns = [...state.turns];
    nextTurns[index] = {
      ...nextTurns[index],
      text: nextTurns[index].text + payload.text,
    };
    patch({ turns: nextTurns });
  }

  function applyTurnProgress(payload: ChatTurnProgressPayload): void {
    if (!matchingActiveChat(payload.chat_id)) return;
    const index = state.turns.findIndex((turn) => turn.turn_id === payload.turn_id);
    if (index < 0) return;
    markTurnProgressTouched(payload.turn_id);
    const nextTurns = [...state.turns];
    nextTurns[index] = {
      ...nextTurns[index],
      steps: [...nextTurns[index].steps, payload.step],
    };
    patch({ turns: nextTurns });
  }

  function applyTurnCompleted(payload: ChatTurnCompletedPayload): void {
    const activeChat = matchingActiveChat(payload.chat_id);
    if (!activeChat) return;
    acceptedAtSeq.delete(payload.turn_id);
    markTurnContentTouched(payload.turn_id);
    const nextTurns = [...state.turns];
    const index = nextTurns.findIndex((turn) => turn.turn_id === payload.turn_id);
    if (index >= 0) {
      nextTurns[index] = {
        ...nextTurns[index],
        kind: payload.kind,
        status: payload.status,
        untrusted: payload.untrusted,
        text: payload.text,
        refs: payload.refs ?? nextTurns[index].refs,
        reason: payload.reason ?? null,
        lines: payload.lines ?? nextTurns[index].lines,
      };
    } else {
      nextTurns.push({
        turn_id: payload.turn_id,
        kind: payload.kind,
        author: activeChat.role.name,
        status: payload.status,
        format: 'plain',
        untrusted: payload.untrusted,
        model: null,
        text: payload.text,
        steps: [],
        refs: payload.refs ?? [],
        at: payload.at ?? new Date().toISOString(),
        reason: payload.reason ?? null,
        lines: payload.lines ?? [],
      });
    }
    // A reply that completes while the chat is hidden is what the act's badge counts.
    const author = index >= 0 ? nextTurns[index].author : activeChat.role.name;
    patch({
      turns: nextTurns,
      chat: {
        ...activeChat,
        state: nextStateAfterTurnCompleted(activeChat),
      },
      ...(chatVisible || author === 'operator'
        ? {}
        : { hiddenReplies: state.hiddenReplies + 1 }),
    });
  }

  function applyProposalEvent(payload: ChatProposalPayload): void {
    const activeChat = matchingActiveChat(payload.chat_id);
    if (!activeChat) return;
    streamSeq += 1;
    chatMetaTouchedSeq = streamSeq;
    const current = activeChat.proposal;
    if (current?.turn_id !== payload.turn_id) {
      // A newly opened proposal's diff/summary lives on the resource, so re-read snapshot.
      void refreshFromReset();
      return;
    }
    const nextProposalState = payload.state;
    patch({
      chat: {
        ...activeChat,
        state: nextStateAfterProposalUpdate(activeChat.state, nextProposalState),
        proposal: {
          ...current,
          state: nextProposalState,
          finding: payload.finding ?? null,
          // The applied follow-up's event names the entry it opened; an event that names none
          // keeps the one the record already carries.
          entry_id: payload.entry_id ?? current.entry_id ?? null,
        },
      },
    });
  }

  function applyEndedEvent(payload: ChatEndedPayload): void {
    const activeChat = matchingActiveChat(payload.chat_id);
    if (!activeChat) return;
    streamSeq += 1;
    chatMetaTouchedSeq = streamSeq;
    const nextState = payload.ended_by === 'proposal_carried' ? 'chat.carried' : 'chat.end';
    const nextTurns = state.turns.map((turn) => {
      if (turn.status === 'streaming' && !turn.delivery) {
        turnContentTouchedSeq.set(turn.turn_id, streamSeq);
        return { ...turn, status: 'stopped' as const };
      }
      return turn;
    });
    patch({
      endedBy: payload,
      turns: nextTurns,
      chat: { ...activeChat, state: nextState },
    });
  }

  type ChatEventHandlers = {
    [K in CataloguedChatEvent]: (payload: ChatEventPayloadMap[K]) => void;
  };

  const eventHandlers: ChatEventHandlers = {
    'chat.turn.started': applyTurnStarted,
    'chat.turn.delta': applyTurnDelta,
    'chat.turn.progress': applyTurnProgress,
    'chat.turn.completed': applyTurnCompleted,
    'chat.proposal': applyProposalEvent,
    'chat.ended': applyEndedEvent,
  };

  function dispatchStreamEvent(event: string, data: unknown): void {
    if (event === 'reset') {
      void refreshFromReset();
      return;
    }
    if (event === 'plan.revision_queued') {
      applyRevisionQueued(data);
      return;
    }
    if (!Object.hasOwn(eventHandlers, event) || !data || typeof data !== 'object') {
      return;
    }
    const handler = eventHandlers[event as CataloguedChatEvent] as (payload: unknown) => void;
    handler(data);
  }

  function handleStreamEvent(event: string, data: unknown): void {
    if (!settled) {
      if (bufferedEvents.length < MAX_BUFFERED_STREAM_EVENTS) {
        bufferedEvents.push({ event, data });
      }
      return;
    }
    dispatchStreamEvent(event, data);
  }

  function flushBufferedEvents(turnId?: string | null): boolean {
    const queued = bufferedEvents;
    bufferedEvents = [];
    if (queued.length === 0) return false;
    if (queued.some((item) => item.event === 'reset')) {
      void refreshFromReset(turnId);
      return true;
    }
    for (const item of queued) {
      if (
        (item.event === 'chat.turn.started' ||
          item.event === 'chat.turn.delta' ||
          item.event === 'chat.turn.progress') &&
        item.data &&
        typeof item.data === 'object' &&
        'turn_id' in item.data
      ) {
        const queuedTurnId = (item.data as { turn_id?: unknown }).turn_id;
        const existing = state.turns.find((t) => t.turn_id === queuedTurnId);
        // Do not revert a turn that the initial snapshot already returned in a terminal state.
        if (existing && existing.status !== 'streaming') {
          continue;
        }
      }
      dispatchStreamEvent(item.event, item.data);
    }
    return false;
  }

  async function ensureChatOpen(pendingTurn?: LocalChatTurn): Promise<ChatResource> {
    if (state.chat && !isChatEndedState(state.chat.state)) {
      return state.chat;
    }
    const baseline = streamSeq;
    const opened = await openChat(target);
    applySnapshot(opened, baseline);
    if (
      pendingTurn &&
      !state.turns.some((turn) => turn.client_turn_id === pendingTurn.client_turn_id)
    ) {
      patch({ turns: [...state.turns, pendingTurn] });
    }
    return opened;
  }

  async function fetchOlderPage(
    cursor: string,
    seq: number,
    expectedChatId: string | null,
  ): Promise<boolean> {
    const pageSeq = ++olderReqSeq;
    patch({ loadingOlder: true });
    try {
      const page = await readChat(target, cursor);
      if (
        seq !== readSeq ||
        pageSeq !== olderReqSeq ||
        (expectedChatId !== null && state.chat?.id !== expectedChatId)
      ) {
        return false;
      }
      const existingIds = new Set(state.turns.map((turn) => turn.turn_id));
      const olderTurns = page.turns.filter((turn) => !existingIds.has(turn.turn_id));
      const nextCursor = oldestServerTurnId(page);
      const hasMore = Boolean(nextCursor && nextCursor !== cursor && page.turns.length > 0);
      patch({
        turns: [...olderTurns, ...state.turns],
        hasOlder: hasMore,
        oldestTurnId: hasMore ? nextCursor : null,
        loadingOlder: false,
        olderError: null,
      });
      return hasMore;
    } catch (error) {
      if (
        seq === readSeq &&
        pageSeq === olderReqSeq &&
        (expectedChatId === null || state.chat?.id === expectedChatId)
      ) {
        patch({ loadingOlder: false, error, olderError: error });
      }
      return false;
    }
  }

  async function loadPagesUntilTurn(turnId: string, seq: number): Promise<boolean> {
    const expectedChatId = state.chat?.id ?? null;
    while (
      seq === readSeq &&
      (expectedChatId === null || state.chat?.id === expectedChatId) &&
      !state.turns.some((turn) => turn.turn_id === turnId)
    ) {
      const cursor = state.oldestTurnId;
      if (!cursor) {
        return false;
      }
      const advanced = await fetchOlderPage(cursor, seq, expectedChatId);
      if (!advanced) {
        break;
      }
    }
    return state.turns.some((turn) => turn.turn_id === turnId);
  }

  function reconcileAcceptedTurn(clientTurnId: string, serverTurnId: string): LocalChatTurn[] {
    const hasStreamedServerTurn = state.turns.some(
      (turn) => turn.turn_id === serverTurnId && turn.client_turn_id !== clientTurnId,
    );
    if (hasStreamedServerTurn) {
      // Remove optimistic placeholder and attach client_turn_id / delivery to the canonical SSE turn.
      return state.turns
        .filter((turn) => !(turn.client_turn_id === clientTurnId && turn.turn_id === clientTurnId))
        .map((turn) =>
          turn.turn_id === serverTurnId
            ? { ...turn, client_turn_id: clientTurnId, delivery: 'accepted' as const }
            : turn,
        );
    }
    streamSeq += 1;
    acceptedAtSeq.set(serverTurnId, streamSeq);
    return state.turns.map((turn) =>
      turn.client_turn_id === clientTurnId
        ? {
            ...turn,
            turn_id: serverTurnId,
            status: 'complete' as const,
            delivery: 'accepted' as const,
          }
        : turn,
    );
  }

  async function loadInitialSnapshot(
    seq: number,
    baseline: number,
    turnId?: string | null,
  ): Promise<void> {
    try {
      let resource: ChatResource;
      try {
        resource = await readChat(target);
      } catch (error) {
        if (seq !== readSeq) return;
        if (isMissingChatError(error)) {
          // Ended work without a chat yet opens one about its archived record, like any subject.
          resource = await openChat(target);
        } else {
          throw error;
        }
      }
      if (seq !== readSeq) return;
      applySnapshot(resource, baseline);
      settled = true;
      const recoveringFromReset = flushBufferedEvents(turnId);
      if (turnId && !recoveringFromReset) {
        await loadPagesUntilTurn(turnId, seq);
      }
    } catch (error) {
      if (seq !== readSeq) return;
      bufferedEvents = [];
      patch({ loading: false, error });
    }
  }

  async function postWithTurnId(
    text: string,
    clientTurnId: string,
    ownedDraftVersion: number | null,
    pendingTurn?: LocalChatTurn,
  ): Promise<void> {
    patch({ sending: true, error: null });
    const chatIdBeforeSend = state.chat?.id ?? null;
    let draftOwner = ownedDraftVersion;
    try {
      await ensureChatOpen(pendingTurn);
      // The chat this POST targets: a later chat change must not take the accepted turn into itself.
      const targetChatId = state.chat?.id ?? null;
      // A replacement chat clears the composer and bumps the draft version. The turn still owns
      // the text it was given, so carry the ownership across — unless the operator typed since,
      // which the emptied draft would not show.
      if (draftOwner !== null && (state.chat?.id ?? null) !== chatIdBeforeSend && state.draft === '') {
        draftOwner = draftVersion;
      }
      const accepted = await sendChatTurn(target, text, clientTurnId);
      const nextTurns =
        (state.chat?.id ?? null) === targetChatId
          ? reconcileAcceptedTurn(clientTurnId, accepted.turn_id)
          : state.turns.filter((turn) => turn.client_turn_id !== clientTurnId);
      const shouldClearDraft = draftOwner !== null && draftOwner === draftVersion;
      if (shouldClearDraft) {
        clearStoredDraft(draftKey);
        draftVersion += 1;
        draftTouched = false;
      }
      patch({
        sending: false,
        ...(shouldClearDraft ? { draft: '' } : {}),
        turns: nextTurns,
      });
    } catch (error) {
      const shouldRestoreDraft = draftOwner !== null && draftOwner === draftVersion;
      if (shouldRestoreDraft) {
        writeStoredDraft(draftKey, state.chat?.id ?? null, text, clientTurnId);
      }
      const nextTurns = state.turns.map((turn) =>
        turn.client_turn_id === clientTurnId
          ? {
              ...turn,
              status: 'failed' as const,
              delivery: 'not_sent' as const,
            }
          : turn,
      );
      patch({
        sending: false,
        error,
        ...(shouldRestoreDraft ? { draft: text } : {}),
        turns: nextTurns,
      });
    }
  }

  async function retryByClientTurnId(clientTurnId: string): Promise<void> {
    if (state.sending) return;
    const targetTurn = state.turns.find((turn) => turn.client_turn_id === clientTurnId);
    // Only a turn whose POST failed is retried: a delivered turn is not re-posted.
    if (targetTurn?.delivery !== 'not_sent') return;
    const sendingTurn: LocalChatTurn = {
      ...targetTurn,
      status: 'streaming',
      delivery: 'sending',
    };
    patch({
      turns: state.turns.map((turn) => (turn === targetTurn ? sendingTurn : turn)),
    });
    // Only clear/restore composer draft if it still holds the failed turn's text; preserve any newer draft.
    const ownedDraftVersion = state.draft === targetTurn.text ? draftVersion : null;
    // The turn travels as pendingTurn: an ended chat is replaced, and the replacement drops it.
    await postWithTurnId(targetTurn.text, clientTurnId, ownedDraftVersion, sendingTurn);
  }

  /**
   * Reads a refused accept's finding key from the runtime's error body.
   *
   * @param error the failure the accept caught
   * @returns the finding as the card shows it, or `null` when the failure names none
   */
  function refusedFinding(error: unknown): MessageText | null {
    const detail = (error as { detail?: unknown } | null)?.detail;
    if (typeof detail !== 'string' || !detail.startsWith('chat.finding.')) {
      return null;
    }
    return { key: detail, args: { plan: findingPlanId() } };
  }

  /**
   * Resolves the clearance of the revision that made an already-queued finding: an unchanged plan
   * version says the other revision was refused (the line goes, Accept enabled), a raised one says it
   * was applied (the card reads the older-version line).
   *
   * @param turnId the turn of the proposal that waits
   * @param request the clearance start this read serves; a later refusal makes it stale
   */
  async function resolveQueuedClearance(turnId: string, request: number): Promise<void> {
    const snapshot = await readPlanSnapshot(findingPlanId());
    if (request !== clearanceRequest) {
      return;
    }
    const proposal = state.chat?.proposal;
    if (!proposal) {
      return;
    }
    if (
      proposal.turn_id !== turnId ||
      proposal.state !== 'open' ||
      proposal.finding?.key !== 'chat.finding.already_queued'
    ) {
      return;
    }
    // An unreadable plan, or a queue a replacement revision occupies, leaves the finding in place: the
    // refusal and the applied/cleared outcome cannot be told apart, so Accept stays blocked.
    if (!snapshot || snapshot.queued || snapshot.version === null) {
      return;
    }
    const base = acceptedBaseVersion;
    if (base === null) {
      return;
    }
    acceptedBaseVersion = null;
    streamSeq += 1;
    chatMetaTouchedSeq = streamSeq;
    // The clearance belongs to the Accept attempt that queued it: another act's failure stays.
    const ownsClearance =
      state.failure?.act === 'accept' &&
      state.failure.finding?.key === 'chat.finding.already_queued';
    if (snapshot.version > base) {
      const finding: MessageText = {
        key: 'chat.finding.changed_since',
        args: { plan: findingPlanId(), version: snapshot.version },
      };
      patch({
        chat: {
          ...state.chat!,
          proposal: {
            ...proposal,
            finding,
          },
        },
        failure: ownsClearance ? { act: 'accept', finding } : state.failure,
      });
      if (ownsClearance) {
        failureSeq = streamSeq;
      }
    } else {
      patch({
        chat: { ...state.chat!, proposal: { ...proposal, finding: null } },
        failure: ownsClearance ? null : state.failure,
      });
    }
  }

  /**
   * @returns the plan a `plan.revision_queued` on this chat is about: the chat's own plan, or the plan
   *   of the decision it belongs to
   */
  function queuedEventPlanId(): string | null {
    if (target.kind === 'plan') {
      return target.id;
    }
    if (target.kind === 'decision' && target.scope?.kind === 'plan') {
      return target.scope.id;
    }
    return null;
  }

  /**
   * Applies a plan's `plan.revision_queued` to an already-queued proposal: a cleared queue is resolved
   * once its outcome (applied or refused) is known.
   *
   * @param data the event's payload
   */
  function applyRevisionQueued(data: unknown): void {
    const planId = queuedEventPlanId();
    if (planId === null || !data || typeof data !== 'object') {
      return;
    }
    const payload = data as { plan_id?: unknown; queued_revision?: unknown };
    if (payload.plan_id !== planId || payload.queued_revision) {
      return;
    }
    const proposal = state.chat?.proposal;
    if (!proposal) {
      return;
    }
    if (
      proposal.state !== 'open' ||
      proposal.finding?.key !== 'chat.finding.already_queued'
    ) {
      return;
    }
    void resolveQueuedClearance(proposal.turn_id, ++clearanceRequest);
  }

  /**
   * Reconciles a just-installed already-queued finding with a queue that may have cleared while the
   * version was being read, so a clearance event that arrived too early is not lost.
   *
   * @param turnId the turn of the proposal that waits
   * @param request the clearance start this reconcile serves
   */
  async function reconcileQueuedState(turnId: string, request: number): Promise<void> {
    const snapshot = await readPlanSnapshot(findingPlanId());
    if (!snapshot || snapshot.queued || request !== clearanceRequest) {
      return;
    }
    await resolveQueuedClearance(turnId, request);
  }

  /**
   * Installs an accept refusal on the proposal it belongs to.
   *
   * @param error the failure the accept caught
   * @param turnId the turn the operator accepted
   * @param attemptBase the plan's version read just before the attempt, for an unchanged-version check
   */
  async function installAcceptRefusal(
    error: unknown,
    turnId: string,
    attemptBase: number | null,
  ): Promise<void> {
    const finding = refusedFinding(error);
    if (!finding) {
      recordActFailure('accept', error, null);
      return;
    }
    const planId = findingPlanId();
    if (finding.key === 'chat.finding.changed_since') {
      const version = await readPlanVersion(planId);
      if (version !== null) {
        finding.args = { ...finding.args, version };
      }
    } else if (finding.key === 'chat.finding.already_queued') {
      acceptedBaseVersion = attemptBase;
    }
    // The version read awaited; the proposal may have lapsed or been replaced meanwhile, so the
    // finding is installed only on the same, still-open proposal. The finding is chat metadata, so a
    // snapshot that started before it cannot overwrite it.
    const current = state.chat?.proposal;
    if (current?.turn_id === turnId && current.state === 'open') {
      streamSeq += 1;
      chatMetaTouchedSeq = streamSeq;
      failureSeq = streamSeq;
      patch({
        chat: { ...state.chat!, proposal: { ...current, finding } },
        error: null,
        failure: { act: 'accept', finding },
      });
      if (finding.key === 'chat.finding.already_queued') {
        const request = ++clearanceRequest;
        void reconcileQueuedState(turnId, request);
      }
    } else {
      recordActFailure('accept', error, finding);
    }
  }

  return {
    subscribe: inner.subscribe,

    async connect(options?: { turnId?: string | null }): Promise<void> {
      unsubscribeStream?.();
      retryStreamFn = null;
      initialTurnTarget = options?.turnId ?? null;
      settled = false;
      bufferedEvents = [];
      acceptedBaseVersion = null;
      olderReqSeq += 1;
      const seq = ++readSeq;
      const baseline = streamSeq;
      patch({ loading: true, loadingOlder: false, error: null, olderError: null, failure: null });

      // Follow rule: open the subject stream strictly before reading the chat.
      unsubscribeStream = subscribeTargetEvents(
        target,
        handleStreamEvent,
        undefined,
        (streamState) => {
          patch({ streamState });
        },
        (retry) => {
          retryStreamFn = retry;
        },
      );

      await loadInitialSnapshot(seq, baseline, initialTurnTarget);
    },

    disconnect(): void {
      unsubscribeStream?.();
      unsubscribeStream = null;
      retryStreamFn = null;
      settled = false;
      bufferedEvents = [];
      olderReqSeq += 1;
      readSeq += 1;
      patch({ loadingOlder: false });
    },

    retryStream(): void {
      // The stream's own notice says what became of the attempt: nothing here waits for it.
      void retryStreamFn?.();
      if (!settled && unsubscribeStream) {
        const seq = ++readSeq;
        const baseline = streamSeq;
        patch({ loading: true, error: null });
        void loadInitialSnapshot(seq, baseline, initialTurnTarget);
        return;
      }
      if (!retryStreamFn && !unsubscribeStream) {
        void this.connect({ turnId: initialTurnTarget });
      }
    },

    async openNew(): Promise<ChatResource | null> {
      // An ended subject has one chat: the card offers no New chat, and none is opened.
      if (archive) return null;
      // A second New chat while the first open is in flight reuses it: two opens would end and open
      // the chat twice and the slower snapshot would overwrite the newer one.
      if (openingNew !== null) return openingNew;
      const opening = (async (): Promise<ChatResource | null> => {
        olderReqSeq += 1;
        patch({ loading: true, loadingOlder: false, error: null, olderError: null, failure: null });
        try {
          if (state.chat && !isChatEndedState(state.chat.state)) {
            const endBaseline = streamSeq;
            const ended = await endChat(target);
            applySnapshot(ended, endBaseline);
          }
          const openBaseline = streamSeq;
          const opened = await openChat(target);
          readSeq += 1;
          clearStoredDraft(draftKey);
          draftTouched = false;
          draftVersion += 1;
          // A Not-sent or sending operator turn stays visible as the new chat opens.
          patch({ endedBy: null, draft: '' });
          applySnapshot(opened, openBaseline);
          settled = true;
          return opened;
        } catch (error) {
          patch({ loading: false, error });
          return null;
        }
      })();
      openingNew = opening;
      try {
        return await opening;
      } finally {
        if (openingNew === opening) openingNew = null;
      }
    },

    async loadOlder(): Promise<void> {
      if (!state.oldestTurnId || state.loadingOlder) return;
      const expectedChatId = state.chat?.id ?? null;
      const seq = readSeq;
      const pageSeq = ++olderReqSeq;
      patch({ loadingOlder: true });
      try {
        const page = await readChat(target, state.oldestTurnId);
        if (
          seq !== readSeq ||
          pageSeq !== olderReqSeq ||
          (expectedChatId !== null && state.chat?.id !== expectedChatId)
        ) {
          return;
        }
        const existingIds = new Set(state.turns.map((turn) => turn.turn_id));
        const olderTurns = page.turns.filter((turn) => !existingIds.has(turn.turn_id));
        const oldestTurnId = oldestServerTurnId(page);
        patch({
          turns: [...olderTurns, ...state.turns],
          hasOlder: oldestTurnId !== null && page.turns.length > 0,
          oldestTurnId: page.turns.length > 0 ? oldestTurnId : null,
          loadingOlder: false,
          olderError: null,
        });
      } catch (error) {
        if (
          seq === readSeq &&
          pageSeq === olderReqSeq &&
          (expectedChatId === null || state.chat?.id === expectedChatId)
        ) {
          patch({ loadingOlder: false, error, olderError: error });
        }
      }
    },

    async loadToTurn(turnId: string): Promise<boolean> {
      return loadPagesUntilTurn(turnId, readSeq);
    },

    setDraft(text: string): void {
      draftTouched = true;
      draftVersion += 1;
      pendingStoredDraft = null;
      writeStoredDraft(draftKey, state.chat?.id ?? null, text, storedIdForDraftText(text));
      patch({ draft: text });
    },

    setVisible(visible: boolean): void {
      chatVisible = visible;
      if (visible && state.hiddenReplies !== 0) {
        patch({ hiddenReplies: 0 });
      }
    },

    async send(overrideText?: string): Promise<void> {
      if (state.sending) return;
      const text = overrideText ?? state.draft;
      if (!text.trim()) return;
      const notSentTurn = [...state.turns]
        .reverse()
        .find((turn) => turn.author === 'operator' && turn.delivery === 'not_sent');
      if (notSentTurn?.client_turn_id && notSentTurn.text === text) {
        // The same text again is Try again: it keeps the id, so a lost answer never sends twice.
        await retryByClientTurnId(notSentTurn.client_turn_id);
        return;
      }
      let clientTurnId: string;
      try {
        clientTurnId = createClientTurnId();
      } catch (error) {
        patch({ error });
        return;
      }
      const ownedDraftVersion =
        overrideText === undefined || overrideText === state.draft ? draftVersion : null;
      const optimistic: LocalChatTurn = {
        turn_id: clientTurnId,
        client_turn_id: clientTurnId,
        kind: 'message',
        author: 'operator',
        status: 'streaming',
        delivery: 'sending',
        format: 'plain',
        untrusted: false,
        model: null,
        text,
        steps: [],
        refs: [],
        at: new Date().toISOString(),
        reason: null,
        lines: [],
      };
      // An edited composer text supersedes the Not-sent turn, as Edit does: it is removed and a new id
      // is drawn. A text the composer never held — a historical turn sent again — leaves it alone.
      const supersedesFailedTurn =
        notSentTurn !== undefined && (overrideText === undefined || overrideText === state.draft);
      const keptTurns = supersedesFailedTurn
        ? state.turns.filter((turn) => turn !== notSentTurn)
        : state.turns;
      patch({ turns: [...keptTurns, optimistic] });
      await postWithTurnId(text, clientTurnId, ownedDraftVersion, optimistic);
    },

    async retryTurn(clientTurnId: string): Promise<void> {
      await retryByClientTurnId(clientTurnId);
    },

    editFailedTurn(clientTurnId: string): void {
      const targetTurn = state.turns.find((turn) => turn.client_turn_id === clientTurnId);
      if (!targetTurn) return;
      draftTouched = true;
      draftVersion += 1;
      pendingStoredDraft = null;
      writeStoredDraft(draftKey, state.chat?.id ?? null, targetTurn.text);
      patch({
        draft: targetTurn.text,
        turns: state.turns.filter((turn) => turn.client_turn_id !== clientTurnId),
      });
    },

    async stopReply(turnId?: string): Promise<void> {
      const active =
        turnId ??
        [...state.turns]
          .reverse()
          .find((turn) => turn.author !== 'operator' && turn.status === 'streaming')?.turn_id;
      if (!active) return;
      const baseline = streamSeq;
      try {
        const updated = await stopChatTurn(target, active);
        applySnapshot(updated, baseline);
      } catch (error) {
        recordActFailure('stop', error, refusedFinding(error));
      }
    },

    async acceptProposal(turnId: string): Promise<void> {
      if (state.proposalBusy) return;
      const baseline = streamSeq;
      patch({ proposalBusy: true, error: null, failure: null });
      let attemptBase: number | null = null;
      try {
        // The baseline is read before the attempt: a revision that applies while the request waits
        // must not be mistaken for the refusal's own version.
        attemptBase = await readPlanVersion(findingPlanId());
        const updated = await acceptChatProposal(target, turnId);
        applySnapshot(updated, baseline);
      } catch (error) {
        await installAcceptRefusal(error, turnId, attemptBase);
      } finally {
        patch({ proposalBusy: false });
      }
    },

    async rejectProposal(turnId: string): Promise<void> {
      if (state.proposalBusy) return;
      const baseline = streamSeq;
      patch({ proposalBusy: true, error: null, failure: null });
      try {
        const updated = await rejectChatProposal(target, turnId);
        applySnapshot(updated, baseline);
      } catch (error) {
        recordActFailure('reject', error, refusedFinding(error));
      } finally {
        patch({ proposalBusy: false });
      }
    },

    async end(): Promise<void> {
      const baseline = streamSeq;
      try {
        const closed = await endChat(target);
        applySnapshot(closed, baseline);
      } catch (error) {
        recordActFailure('end', error, refusedFinding(error));
      }
    },
  };
}
