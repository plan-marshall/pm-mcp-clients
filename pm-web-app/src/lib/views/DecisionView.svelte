<script lang="ts">
  import { onMount, onDestroy, tick } from 'svelte';
  import { registerShortcut, registerShortcuts } from '../components/shortcuts';
  import { t, currentLocale } from '../i18n';
  import { formatTime } from '../display/format';
  import { blockWordText } from '../display/decisionBlocks';
  import Button from '../components/Button.svelte';
  import Chip from '../components/Chip.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import FilterInput from '../components/FilterInput.svelte';
  import FormStatus from '../components/FormStatus.svelte';
  import RowLink from '../components/RowLink.svelte';
  import Link from '../components/Link.svelte';
  import RadioGroup, { type RadioOption } from '../components/RadioGroup.svelte';
  import CheckGroup, { type CheckOption } from '../components/CheckGroup.svelte';
  import TextArea from '../components/TextArea.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import PhaseLabel from '../components/PhaseLabel.svelte';
  import EvidenceView from '../components/EvidenceView.svelte';
  import Chat from '../components/Chat.svelte';
  import TriagePage, { type Level, type PinnedRow } from '../templates/TriagePage.svelte';
  import {
    decisionKeyOf,
    decisionNamesOf,
    decisionOfEvent,
    decisionPathOf,
    decisionScopeOf,
    isKeyOfDecision,
    scopedDecisionId,
    type AddressedDecision,
  } from '../api/decisionAddress';
  import { actFailureText, errorCodeOf, runtimeWasMissed } from '../api/errors';
  import { DECISION_EVENTS, handlesDecisionViewEvent } from './decisionEvents';
  import { changesIdentityMark } from '../stores/refreshEvents';
  import {
    apiClient,
    type DecisionEnvelope,
    type DecisionPart,
    type DecisionInterpretation,
    type IdentityMarkRecord,
  } from '../api/client';
  import SubjectMark from '../components/SubjectMark.svelte';
  import {
    runtimeStore,
    refreshDecisionsCount,
    setChatOpen,
  } from '../stores/runtime';
  import { chatStoreFor, releaseChatStoreByKey } from '../chat/registry';
  import { subjectKeyFor } from '../chat/routes';
  import type { ChatStore } from '../chat/store';
  import { isChatEndedState, type ChatProposal, type ChatTarget } from '../chat/types';
  import { writeAddress } from '../navigation/history';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { buildHaystack, matchesHaystack, tokenize } from '../utils/filterText';

  /**
   * Decisions as the triage list of `decisions.adoc`: the open decisions beside the one that is
   * shown, in the column engine of `navigation.adoc#lenses`.
   *
   * The list is the lens's column and the decision its object column, at `/decisions/{id}`. A row
   * carries the subject as a chip, the phase, and one detail line of the path, what it blocks, how
   * reversible it is and since when it waits; the description stands in the detail alone, never
   * twice. The rows are grouped by project, each head with its count, and they are ordered blocking
   * first and then oldest — the order the runtime serves, made visible (`#order`).
   *
   * `Enter` decides a decision whose option is chosen. The answer line is the form's `FormStatus`,
   * never a toast, and after an answer the next decision stands in the object column by a
   * `replaceState`, so the history does not fill with decisions the operator has answered.
   */

  const NOTIFY_KEY = 'pm_decision_notify';

  /** An in-place rendering of one decision: the object alone, beside its plan (`open=decision:{id}`). */
  interface DecisionInPlace {
    /** The decision the column shows. */
    id: string;
    /** The plan whose head opened it: a decision of another plan is not this column's. */
    planId: string;
    /** Closes the column: the history's back, or the caller's address when the entry was loaded. */
    onClose: () => void;
  }

  let { inPlace = null }: { inPlace?: DecisionInPlace | null } = $props();

  let decisions = $state<DecisionEnvelope[]>([]);
  let isLoading = $state(true);
  let errorMessage = $state('');
  /** The act that owns the banner, so another act's success cannot clear its failure. */
  let errorOwner: string | null = $state(null);
  /** The code of a failed list read, which `ErrorState` resolves to its words. */
  let loadError = $state<string | null>(null);
  /** Whether the list has been served at least once, so a later failure is an arrival. */
  let hasShownDecisions = $state(false);

  /** The filter query; it runs over the loaded decisions only. */
  let query = $state('');
  /** The decision the object column shows, or `null` for the list alone. */
  let activeId = $state<string | null>(null);
  /**
   * The decision that id was resolved to. The id alone can name another one once this one has left, and
   * the next key would answer that one unseen, so an id is resolved once, in place once for each plan.
   */
  let resolved = $state.raw<{ id: string; planId?: string; key: string } | null>(null);
  /** The route value the view last synced, so it follows the address and does not fight it. */
  let syncedRouteDecision: string | null | undefined;
  /** The decisions read that owns the list; a superseded answer never writes it. */
  let decisionsRequest = 0;
  /** The read of the list that started last. */
  let newestRead: Promise<void> = Promise.resolve();

  /** The line the last answer produced: the form's `FormStatus`, not a toast. */
  let outcome = $state<{ tone: 'neutral' | 'success' | 'danger'; text: string } | null>(null);

  let partAnswers = $state<Record<string, Record<string, string>>>({});
  let partNotes = $state<Record<string, string>>({});
  let ownWordsTexts = $state<Record<string, string>>({});
  let ownWordsMode = $state<Record<string, boolean>>({});
  let interpretations = $state<Record<string, DecisionInterpretation | null>>({});
  let isInterpreting = $state<Record<string, boolean>>({});
  let isSubmitting = $state<Record<string, boolean>>({});
  let waiverReasons = $state<Record<string, string>>({});
  let revealed = $state<Record<string, boolean>>({});
  let reopened = $state<Record<string, { n: number; m: number }>>({});
  let revisedNotices = $state<Record<string, string>>({});
  let notices = $state<Array<{ id: string; text: string }>>([]);

  let notifyState = $state<'default' | 'granted' | 'denied'>('default');
  let notifyAsked = $state(false);
  /** Whether a decision arrived in this session; the permission is asked only then, never at start. */
  let sawDecisionEvent = $state(false);
  let notifyMessage = $state('');

  /**
   * The chat belongs to the decision the object column shows, held by the page: the side column
   * docks `Chat`, and hiding it keeps the store — its stream, its draft and the turns that arrive
   * meanwhile (`chat.adoc#placement`, `navigation.adoc#side-columns`).
   */
  // `$state.raw`: the store is assigned, never mutated through the proxy, and the registry's
  // release compares it by identity — a proxied copy would never match the store it holds.
  let chatStore = $state.raw<ChatStore | null>(null);
  let chatStoreKey = $state('');
  let chatConnected: ChatStore | null = null;
  /** Why the answers are held back: a reply being written, or a proposal waiting for an answer. */
  let chatHold = $state<'reply' | 'proposal' | null>(null);
  /** The proposal turn already taken, so one accepted answer reaches the decision once. */
  let consumedProposal = $state<string | null>(null);
  /** The first chat snapshot is read as settled: an applied answer it already carries is not taken. */
  let seededSnapshot = $state(false);
  /** The proposal turn whose open state named the decision revision it was made against. */
  let watchedProposalTurn = $state<string | null>(null);
  /** Whether that revision is known: a proposal already open at first read carries none. */
  let proposalRevisionKnown = $state(false);
  /** The revision the proposal stands on; an answer to an earlier revision applies nothing. */
  let openedRevision = $state(1);
  /** The replies that arrived while the chat was hidden, which the act counts. */
  let chatHiddenReplies = $state(0);

  /**
   * The answers of this client the runtime has not responded to yet, by decision, each with the
   * events of the decision that arrived meanwhile. No event says whose answer it reports: only the
   * response to this client's request does, so its events wait for that response (`#outcomes`).
   */
  const answering = new Map<string, { requestId: string; held: Array<[string, unknown]> }>();

  /**
   * The decisions an answer of this client is on its way for, as the template reads them: a revision
   * that arrives meanwhile drops what was chosen and submitted, and the act stays withheld all the
   * same until the response is there.
   */
  let answeringKeys = $state<Record<string, boolean>>({});

  /**
   * Notes an answer that is sent now.
   *
   * @param key the key of the decision
   * @param requestId the request that carries the answer
   */
  function beginAnswer(key: string, requestId: string): void {
    answering.set(key, { requestId, held: [] });
    answeringKeys[key] = true;
  }

  /**
   * The answers the runtime accepted from this client whose `decision.answered` has not been handled
   * yet, by decision, each with the words that name the chosen answer. A reload can drop the decision
   * before its event arrives; the kept words name the answer until the event, the close, or that
   * reload is handled.
   */
  const pendingOwnAnswers = new Map<string, string>();

  /** The decisions whose own outcome line the reload already wrote; a late event adds no second one. */
  const announcedOwnAnswers = new Set<string>();

  /**
   * The answers that were sent and never confirmed, as the response was lost, by decision, each with
   * the revision it was given to: the runtime may have taken it, so the event that ends that
   * revision does not say whose answer it was.
   */
  const unconfirmedAnswers = new Map<string, number>();

  /**
   * The decisions an event ended, until a list holds them again, each with what the page still owes
   * an answer that was on its way: nothing where the end wrote its line, otherwise how it closed.
   */
  const endedDecisions = new Map<string, 'told' | 'withdrawn' | 'closed'>();

  /** The names of every decision the list ever held, by its key. */
  const everNamed = new Map<string, string[]>();

  /**
   * The read each announced decision waits for, by its key; the end of the decision drops it, and so
   * does a list that was asked for later, which says itself whether the decision is open.
   */
  const announcedReads = new Map<string, symbol>();

  let unsubscribeEvents: (() => void) | null = null;
  let isMounted = true;

  /** The normalized query tokens, computed once per keystroke rather than once per decision. */
  const queryTokens = $derived(tokenize(query));

  /** One normalized haystack per loaded decision, rebuilt only when the list changes. */
  const decisionHaystacks = $derived.by(() => {
    const haystacks = new Map<string, string>();
    for (const dec of decisions) {
      haystacks.set(decisionKeyOf(dec), buildHaystack(decisionVisibleFields(dec)));
    }
    return haystacks;
  });

  /** The loaded decisions that match the filter. */
  const matchingDecisions = $derived.by(() =>
    queryTokens.length === 0
      ? decisions
      : decisions.filter((dec) =>
          matchesHaystack(queryTokens, decisionHaystacks.get(decisionKeyOf(dec)) ?? ''),
        ),
  );

  /** The matching decisions in the order the list shows them: blocking first, then unknown, then oldest. */
  const orderedDecisions = $derived.by(() =>
    [...matchingDecisions].sort((left, right) => {
      const blocking = blockingRank(left) - blockingRank(right);
      if (blocking !== 0) return blocking;
      const leftAt = left.delivered_at ? Date.parse(left.delivered_at) : Number.POSITIVE_INFINITY;
      const rightAt = right.delivered_at ? Date.parse(right.delivered_at) : Number.POSITIVE_INFINITY;
      if (leftAt !== rightAt) return leftAt - rightAt;
      return left.id.localeCompare(right.id);
    }),
  );

  /** One group of the list: a project and its open decisions. */
  interface DecisionGroup {
    key: string;
    title: string;
    items: DecisionEnvelope[];
    /** The project's identity mark, from the first of its decisions that carries one. */
    mark: IdentityMarkRecord | null;
  }

  /** The matching decisions grouped by the project they belong to, in the list's order. */
  const groups = $derived.by<DecisionGroup[]>(() => {
    const byProject = new Map<string, DecisionEnvelope[]>();
    for (const dec of orderedDecisions) {
      const key = dec.project ?? '';
      byProject.set(key, [...(byProject.get(key) ?? []), dec]);
    }
    return [...byProject.entries()].map(([key, items]) => ({
      key,
      title: key === '' ? $t('decisions.list.other_group') : key,
      items,
      mark: key === '' ? null : (items.find((dec) => dec.project_mark)?.project_mark ?? null),
    }));
  });

  /** The decisions in the order the list draws them: group after group, as the page shows them. */
  const displayedDecisions = $derived.by(() => groups.flatMap((group) => group.items));

  /** The decision the object column shows, or `null` while the list stands alone. */
  const activeDecision = $derived.by(() => {
    if (activeId === null) return null;
    const known = resolved;
    if (known?.id === activeId && known.planId === inPlace?.planId) {
      return decisions.find((dec) => decisionKeyOf(dec) === known.key) ?? null;
    }
    // Before the first read has ended, an id alone may name one more than an event has brought so far.
    if (isLoading && !hasShownDecisions && !activeId.includes('/')) return null;
    return namedDecision(decisions, activeId);
  });

  $effect(() => {
    if (activeId === null || activeDecision === null) return;
    if (resolved?.id === activeId && resolved.planId === inPlace?.planId) return;
    resolved = { id: activeId, planId: inPlace?.planId, key: decisionKeyOf(activeDecision) };
  });

  // The trail names the open decision by its title.
  $effect(() => {
    const title = activeDecision ? displayTitle(activeDecision) : null;
    if ($runtimeStore.currentDecisionTitle !== title) {
      runtimeStore.update((s) => ({ ...s, currentDecisionTitle: title }));
    }
  });

  /**
   * The decisions the list has served, so one that never arrived is not mistaken for one that left.
   */
  const seenKeys = new Set<string>();

  /**
   * Finds the decision an address names: by its address across scopes, or by its id alone. Two scopes
   * can ask a question of the same id; the id alone then names none of them, and the list shows both. So
   * does the address of a plan and an epic of one id, since it does not say the kind of its scope.
   *
   * @param list the decisions to search
   * @param id the id or the address across scopes
   * @returns the decision, or `null` when the list holds none or several have the name
   */
  function namedDecision(list: readonly DecisionEnvelope[], id: string): DecisionEnvelope | null {
    const named = list.filter(
      (dec) => decisionNamesOf(dec).includes(id) && (!inPlace || isOfPlan(dec, inPlace.planId)),
    );
    // An address names its decision before the project of another one does.
    const exact = named.filter((dec) => dec.id !== id && scopedDecisionId(dec) === id);
    if (exact.length > 0 || named.length < 2) return onlyOf(exact.length > 0 ? exact : named);
    // In place, the one known to be the plan's goes before one whose scope is not known.
    return inPlace ? onlyOf(named.filter((dec) => dec.plan || decisionScopeOf(dec) !== null)) : null;
  }

  function onlyOf(list: readonly DecisionEnvelope[]): DecisionEnvelope | null {
    return list.length === 1 ? list[0] : null;
  }

  /** @returns whether a decision is the plan's; one whose scope is not known is not another plan's */
  function isOfPlan(dec: DecisionEnvelope, planId: string): boolean {
    if (dec.plan) return dec.plan === planId;
    const scope = decisionScopeOf(dec);
    return scope === null || (scope.kind === 'plan' && scope.id === planId);
  }

  /** Remembers that the list held a decision. */
  function remember(dec: DecisionEnvelope): void {
    const key = decisionKeyOf(dec);
    seenKeys.add(key);
    endedDecisions.delete(key);
    announcedOwnAnswers.delete(key);
    everNamed.set(key, decisionNamesOf(dec));
  }

  /** @returns whether the list has served the decision the id or the address names */
  function wasServed(id: string): boolean {
    return resolved?.id === id || [...seenKeys].some((key) => everNamed.get(key)?.includes(id));
  }

  function isSame(one: DecisionEnvelope | null, other: DecisionEnvelope): boolean {
    return one !== null && decisionKeyOf(one) === decisionKeyOf(other);
  }

  /** The address a decision opens at. */
  function hrefOf(dec: DecisionEnvelope): string {
    return `/decisions/${encodeURIComponent(scopedDecisionId(dec))}`;
  }

  /**
   * An id the address names that the list never held: the object column shows the not-found block
   * instead of silently falling back to the list.
   */
  const decisionNotFound = $derived(
    !inPlace &&
      activeId !== null &&
      !isLoading &&
      loadError === null &&
      hasShownDecisions &&
      activeDecision === null &&
      !wasServed(activeId),
  );

  /** The chain the column engine draws: the list, and the decision beside it once one is open. */
  const levels = $derived.by<Level[]>(() => {
    const list: Level = {
      key: 'decisions',
      kind: 'decision',
      title: $t('decisions.list.title'),
      href: '/decisions',
      state: '',
    };
    if (activeDecision === null) {
      if (!decisionNotFound || activeId === null) return [list];
      const missingLevel: Level = {
        key: `decision:${activeId}`,
        kind: 'decision',
        title: activeId,
        href: `/decisions/${encodeURIComponent(activeId)}`,
        state: '',
      };
      return [list, missingLevel];
    }
    const decisionLevel: Level = {
      key: `decision:${decisionKeyOf(activeDecision)}`,
      kind: 'decision',
      title: displayTitle(activeDecision),
      href: hrefOf(activeDecision),
      state: '',
    };
    // In place the decision is the whole chain: no list column stands beside it.
    if (inPlace) {
      return [decisionLevel];
    }
    return [list, decisionLevel];
  });

  /** The chat's subject: the decision's own, below the scope that asked it (`decisions.adoc#chat`). */
  const chatTarget = $derived(
    activeDecision === null || activeDecision.is_waiver
      ? null
      : chatTargetFor(activeDecision),
  );

  /** `chat=open` docks the chat beside the decision; in place, the decision's own address hosts it. */
  const chatOpen = $derived($runtimeStore.chatOpen ?? false);
  const chatDocked = $derived(chatOpen && !inPlace && chatTarget !== null);
  /** The chat's subject as the component names it, or `null` before a decision has one. */
  const chatSubject = $derived(
    chatTarget === null ? null : { ...chatTarget, title: chatTarget.id },
  );

  /** What the object column says instead of a chat the decision has none of. */
  const chatUnavailable = $derived.by(() => {
    const dec = activeDecision;
    if (!chatOpen || inPlace || dec === null || chatTarget !== null) {
      return '';
    }
    return $t(chatNotOfferedKey(dec));
  });

  $effect(() => {
    const target = chatTarget;
    if (!chatDocked || target === null) {
      return;
    }
    const key = subjectKeyFor(target);
    if (key === chatStoreKey) {
      return;
    }
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
      chatConnected = null;
    }
    chatStoreKey = key;
    chatStore = chatStoreFor(target);
    consumedProposal = null;
    seededSnapshot = false;
    watchedProposalTurn = null;
    proposalRevisionKnown = false;
    openedRevision = activeDecision?.revision ?? 1;
    chatHiddenReplies = 0;
  });

  $effect(() => {
    const store = chatStore;
    if (store === null) {
      chatHold = null;
      return;
    }
    return store.subscribe((value) => {
      chatHiddenReplies = value.hiddenReplies;
      const chat = value.chat;
      const proposal = chat?.proposal;
      const streaming = value.turns.some(
        (turn) => turn.author !== 'operator' && turn.status === 'streaming',
      );
      // An ended chat holds nothing back: its proposal can no longer be answered.
      const ended = chat !== null && isChatEndedState(chat.state);
      chatHold =
        !ended && proposal && (proposal.state === 'open' || proposal.state === 'refused')
          ? 'proposal'
          : !ended && streaming
            ? 'reply'
            : null;
      if (!ended && proposal && (proposal.state === 'open' || proposal.state === 'refused')) {
        // The revision the proposal was made against, for an answer that arrives after a revision.
        if (proposal.turn_id !== watchedProposalTurn) {
          watchedProposalTurn = proposal.turn_id;
          // A proposal already open in the chat's first snapshot was made before this page read
          // it, so its revision is unknown here and only the runtime's `changed_since` check guards
          // it; a proposal this page watched open is bound to the revision it stood on.
          if (seededSnapshot) {
            openedRevision = activeDecision?.revision ?? openedRevision;
            proposalRevisionKnown = true;
          } else {
            proposalRevisionKnown = false;
          }
        }
      }
      if (proposal && proposal.kind === 'answer' && proposal.state === 'applied') {
        if (!seededSnapshot) {
          // An answer proposal the chat already carries when it opens was answered before this
          // page saw it: it is read as settled, never taken as this page's own answer.
          seededSnapshot = true;
          consumedProposal = proposal.turn_id;
          return;
        }
        if (proposal.turn_id !== consumedProposal) {
          consumedProposal = proposal.turn_id;
          // The acceptance belongs to the chat's own decision, never to whichever is shown now.
          takeProposedAnswer(proposal, value.target);
        }
      }
      if (chat !== null) {
        seededSnapshot = true;
      }
    });
  });

  $effect(() => {
    const store = chatStore;
    if (store === null || !chatDocked || store === chatConnected) {
      return;
    }
    chatConnected = store;
    void store.connect({ turnId: $runtimeStore.chatTurn });
  });

  // A subject change while the chat is hidden releases the chat the page held before.
  $effect(() => {
    const key = chatTarget === null ? '' : subjectKeyFor(chatTarget);
    if (chatStoreKey !== '' && key !== chatStoreKey) {
      retireChat();
    }
  });

  $effect(() => {
    chatStore?.setVisible(chatDocked);
  });

  onDestroy(() => {
    retireChat();
  });

  /**
   * A selection the filter hides stays visible as one pinned row at the top of the list
   * (`navigation.adoc#missing`), so the object column never stands beside a list that lost it.
   */
  const pinned = $derived.by<PinnedRow | null>(() => {
    if (inPlace) return null;
    const active = activeDecision;
    if (active === null) return null;
    if (matchingDecisions.some((dec) => isSame(dec, active))) return null;
    return {
      level: {
        key: `decision:${decisionKeyOf(active)}`,
        kind: 'decision',
        title: displayTitle(active),
        href: hrefOf(active),
        state: '',
      },
      reason: 'filtered',
    };
  });

  /** The values a decision blocks its subject with; `nothing` and `task` hold nothing up. */
  const BLOCKING_VALUES: ReadonlySet<string> = new Set(['plan', 'epic', 'setup', 'entry']);
  /** The closed vocabulary of `blocks`; a value outside it is worded as the unknown word. */
  const BLOCK_VOCABULARY: ReadonlySet<string> = new Set([
    'plan',
    'epic',
    'setup',
    'entry',
    'task',
    'nothing',
  ]);

  /**
   * @param dec a decision
   * @returns its place in the list: a blocker first, an unknown value next, what holds nothing up last
   */
  function blockingRank(dec: DecisionEnvelope): number {
    const value = (dec.blocks ?? '').trim().toLowerCase();
    if (!BLOCK_VOCABULARY.has(value)) {
      // The wire may omit `blocks`, and a value outside the vocabulary words as the unknown word:
      // neither is a claim that the decision blocks its subject (`needs-and-find.adoc`, What It Blocks).
      return 1;
    }
    return BLOCKING_VALUES.has(value) ? 0 : 2;
  }

  /**
   * @param dec a decision
   * @returns the title the row and the object column show
   */
  function displayTitle(dec: DecisionEnvelope): string {
    return dec.is_waiver
      ? $t('decision.waiver.title', {
          plan: dec.subject || $t('decision.waiver.plan_fallback'),
        })
      : dec.title;
  }

  /**
   * @param dec a decision
   * @returns the path the row names: project and plan, then its subject
   */
  function pathOf(dec: DecisionEnvelope): string {
    const parts = [dec.project, dec.plan].filter(
      (part): part is string => typeof part === 'string' && part.length > 0,
    );
    return parts.length > 0 ? parts.join(' › ') : dec.subject;
  }

  /**
   * @param dec a decision
   * @returns the address of its subject's own view, or `''` where the project offers none
   */
  function subjectHref(dec: DecisionEnvelope): string {
    if (dec.plan) return `/plans/${encodeURIComponent(dec.plan)}`;
    if (dec.scope === 'epic' && dec.subject.startsWith('epic ')) {
      return `/epics/${encodeURIComponent(dec.subject.slice('epic '.length))}`;
    }
    if (dec.project) return `/projects/${encodeURIComponent(dec.project)}`;
    return '';
  }

  /**
   * @param dec a decision
   * @returns the one line under the row: the path, what it blocks, how reversible it is, since when
   */
  function rowDetail(dec: DecisionEnvelope): string {
    const pieces = [pathOf(dec), blockWordText(dec.blocks, $t)];
    pieces.push($t(`decision.reversibility.${dec.reversibility}`));
    if (dec.delivered_at) {
      pieces.push(
        $t('decisions.list.since', {
          time: formatTime(dec.delivered_at, 'short', $currentLocale),
        }),
      );
    }
    return pieces.join(' · ');
  }

  /**
   * The fields the decision views can show.
   *
   * The row, the waiver card, the option list, and the evidence block all contribute, so a query
   * that matches only an option, the gate, or the evidence finds the decision.
   *
   * @param dec the decision
   * @returns every visible value, for the shared haystack
   */
  function decisionVisibleFields(dec: DecisionEnvelope): Array<string | null | undefined> {
    const values: Array<string | null | undefined> = [
      dec.id,
      dec.title,
      dec.header,
      dec.subject,
      dec.project,
      dec.plan,
      dec.scope,
      dec.asking_phase,
      dec.asking_role,
      dec.blocks,
      blockWordText(dec.blocks, $t),
      dec.reversibility,
      $t(`decision.reversibility.${dec.reversibility}`),
      dec.description,
      dec.change,
      dec.waiver_gate,
      dec.waiver_result,
      dec.waiver_reason,
      dec.evidence ? JSON.stringify(dec.evidence) : '',
      dec.delivered_at,
      dec.is_waiver ? $t('decision.waiver.title', { plan: dec.subject ?? '' }) : '',
    ];
    dec.parts.forEach((part: DecisionPart, index: number) => {
      values.push(
        part.question,
        part.recommendation,
        part.recommendation_rationale,
        part.recommending_role,
        part.answer_type,
        part.dependency,
        partNotes[keyOf(dec, part, index)],
      );
      for (const option of part.options) {
        values.push(
          option.key,
          option.label,
          option.tradeoff_description,
          option.consequences,
          option.quorum_support?.dissent_summary,
        );
        if (part.recommendation === option.key) values.push(option.label);
      }
    });
    return values;
  }

  onMount(async () => {
    isMounted = true;
    readNotifyPreference();
    unsubscribeEvents = apiClient.subscribeEvents((event, data) => {
      handleEvent(event, data);
    });
    const requested = inPlace?.id ?? $runtimeStore.selectedDecisionId ?? null;
    activeId = requested;
    syncedRouteDecision = requested;
    await loadDecisions();
  });

  onDestroy(() => {
    isMounted = false;
    if (unsubscribeEvents) {
      unsubscribeEvents();
      unsubscribeEvents = null;
    }
  });

  // The route is the address: a header visit to Decisions, the browser's Back, and a decision the
  // palette opened all move the store, and the object column follows it.
  $effect(() => {
    // In place the address is the caller's, not a decision's: the column follows the prop alone.
    if (inPlace) return;
    const route = $runtimeStore.currentRoute;
    if (route !== 'decisions' && route !== 'decision') return;
    const routeDecision = $runtimeStore.selectedDecisionId ?? null;
    if (routeDecision === syncedRouteDecision) return;
    syncedRouteDecision = routeDecision;
    activeId = routeDecision;
    resolved = null;
  });

  // A decision that left the list cannot stay in the object column: the view falls back to the list
  // and says so through the address, replacing the entry so Back does not return into it. A decision
  // the list has not served yet keeps its place: its request waits for the next read.
  $effect(() => {
    const active = activeId;
    if (active === null || isLoading || decisions.length === 0) return;
    if (activeDecision !== null || !wasServed(active)) return;
    // In place the effect above owns the close, so the two never move the history in one update.
    if (inPlace) return;
    closeDetail();
  });

  // An in-place address that names no open decision of this plan — stale, answered elsewhere, or of
  // another plan — has nothing to show: it closes back to the caller instead of leaving a skeleton
  // that never resolves (`plan-view-interaction.adoc#changes`'s rule, applied to this address). A
  // failed read is not a missing decision: it keeps the column open and shows the error.
  $effect(() => {
    if (!inPlace || activeId === null || isLoading || loadError !== null) return;
    if (activeDecision !== null) return;
    inPlace.onClose();
  });

  /** Reads the permission the operator gave once, if any. */
  function readNotifyPreference(): void {
    try {
      const stored = window.localStorage.getItem(NOTIFY_KEY);
      if (stored === 'granted' || stored === 'denied') {
        notifyState = stored;
        notifyAsked = true;
        return;
      }
      if (typeof Notification !== 'undefined') {
        const permission = Notification.permission;
        notifyState =
          permission === 'granted' ? 'granted' : permission === 'denied' ? 'denied' : 'default';
        notifyAsked = permission !== 'default';
      }
    } catch {
      notifyState = 'denied';
      notifyAsked = true;
    }
  }

  async function allowNotifications(): Promise<void> {
    notifyAsked = true;
    try {
      // A browser without the API refuses like one that blocks the prompt; the outcome is stored
      // either way, so the banner does not ask again on the next visit.
      if (typeof Notification === 'undefined') throw new Error('no notifications');
      const permission = await Notification.requestPermission();
      notifyState = permission === 'granted' ? 'granted' : 'denied';
      notifyMessage =
        notifyState === 'granted' ? $t('decision.notify.granted') : $t('decision.notify.denied');
    } catch {
      notifyState = 'denied';
      notifyMessage = $t('decision.notify.failed');
    }
    window.localStorage.setItem(NOTIFY_KEY, notifyState);
  }

  function denyNotifications(): void {
    notifyAsked = true;
    notifyState = 'denied';
    notifyMessage = $t('decision.notify.denied');
    window.localStorage.setItem(NOTIFY_KEY, 'denied');
  }

  /**
   * Replaces a decision with its newer revision and drops the answers to the old one.
   *
   * @param revised the newer revision
   */
  function applyRevision(revised: DecisionEnvelope): void {
    const key = decisionKeyOf(revised);
    revisedNotices[key] = $t('decision.outcome.revised', {
      change: $t('decision.changed'),
    });
    clearDecisionState(key);
    // The answer that was lost was to the question before: it cannot have ended this one.
    unconfirmedAnswers.delete(key);
    // A proposal the chat made for the old question must not be taken for the revised one, and the
    // chat about the old question is retired with it.
    if (ownsChatOf(key)) {
      hideDecisionChat();
      retireChat();
    }
    decisions = decisions.map((entry) => (isSame(entry, revised) ? revised : entry));
  }

  /**
   * Counts the times a decision's state was dropped: an interpretation that was asked before the
   * drop and answers after it belongs to a question that no longer stands.
   */
  const stateEpochs: Record<string, number> = {};

  /** Counts each part's readings, so only the latest one publishes its read-back or its failure. */
  const interpretSeq: Record<string, number> = {};

  /**
   * Whether a note is typed and not sent: leaving the decisions would drop it, so the view asks
   * first (components-fields.adoc, Submitting). A note goes with its answer, and an answered or
   * revised decision drops it, so nothing stands here after either.
   */
  const noteUnsent = $derived(Object.values(partNotes).some((note) => note.trim() !== ''));

  /** Drops every answer, note, interpretation, and submission the decision carried. */
  function clearDecisionState(decisionKey: string): void {
    stateEpochs[decisionKey] = (stateEpochs[decisionKey] ?? 0) + 1;
    const prefix = `${decisionKey}:`;
    delete partAnswers[decisionKey];
    delete reopened[decisionKey];
    for (const map of [ownWordsMode, ownWordsTexts, interpretations, isInterpreting, partNotes]) {
      for (const key of Object.keys(map)) {
        if (key.startsWith(prefix)) delete map[key];
      }
    }
    delete isSubmitting[decisionKey];
    for (const key of Object.keys(isSubmitting)) {
      if (key.startsWith(prefix)) delete isSubmitting[key];
    }
  }

  /**
   * Reads the decision an event announces and puts it into the list. The event names the decision and
   * carries nothing of it. One the event does not name, or that cannot be read, is a read of the list.
   *
   * @param data the event's data
   */
  async function readAnnounced(data: unknown): Promise<void> {
    const named = decisionOfEvent(data);
    if (named === null || decisionPathOf(named) === null) {
      void loadDecisions();
      return;
    }
    const key = decisionKeyOf(named);
    const read = Symbol(key);
    announcedReads.set(key, read);
    const dec = await apiClient.getDecision(named).catch(() => null);
    // The decision ended, or was announced again, while it was read.
    if (!isMounted || announcedReads.get(key) !== read) return;
    announcedReads.delete(key);
    if (dec === null) {
      void loadDecisions();
      return;
    }
    const existing = decisions.find((entry) => isSame(entry, dec));
    if (existing && dec.revision <= existing.revision) return;
    if (existing) {
      applyRevision(dec);
    } else {
      decisions = [dec, ...decisions];
      remember(dec);
    }
    // A list read still in flight can predate this event: read again so its answer can neither drop
    // the decision the event just added nor put the revision back that the event just replaced. The
    // banner stays as that read left it: the read that takes its place is no news about an act.
    if (isLoading) void loadDecisions(true);
  }

  /**
   * The line that ends a decision's chat when the decision was answered elsewhere.
   *
   * @param id the decision
   * @param channel the channel the answer names, if any
   * @returns the line
   */
  function answeredElsewhereNotice(id: string, channel?: string): string {
    if (channel !== 'cli' && channel !== 'web') return $t('decision.chat.answered', { id });
    return $t('decision.chat.closed_elsewhere_no_device', {
      id,
      channel: $t(`decision.channel.${channel}`),
    });
  }

  /**
   * Ends the chat of a decision that closed elsewhere and says so.
   *
   * @param key the key of the decision whose chat ended
   * @param line the line that says why
   */
  function endChatOf(key: string, line: string): void {
    if (!ownsChatOf(key)) {
      return;
    }
    setChatOpen(false);
    notices = [{ id: `${key}-chat`, text: line }, ...notices];
  }

  /**
   * @param dec a decision
   * @param optionKey the option key an answer names
   * @param part the part the option belongs to, where the caller knows it
   * @returns the option's own label, or the key where the decision does not carry it
   */
  function optionLabelOf(
    dec: DecisionEnvelope | undefined,
    optionKey: string,
    part?: DecisionPart,
  ): string {
    const scoped = part?.options.find((entry) => entry.key === optionKey)?.label;
    if (scoped) return scoped;
    const option = dec?.parts.flatMap((entry) => entry.options).find((e) => e.key === optionKey);
    return option?.label || optionKey;
  }

  /**
   * @param dec a decision this client is answering
   * @returns the words that name the chosen answer, option label by option label
   */
  function ownAnswerText(dec: DecisionEnvelope): string {
    return dec.parts
      .map((part, index) => {
        const key = answerOf(dec, part, index);
        if (!key) return '';
        // Own words map to an option where the read-back named one; otherwise the words are the answer.
        if (key === 'own_words') {
          return ownWordsTexts[keyOf(dec, part, index)]?.trim() || optionLabelOf(dec, key, part);
        }
        // A several-options answer carries its keys comma-joined; each one names its own label.
        return key
          .split(',')
          .map((entry) => (entry ? optionLabelOf(dec, entry, part) : ''))
          .filter((label) => label !== '')
          .join(', ');
      })
      .filter((label) => label !== '')
      .join(', ');
  }

  /**
   * The runtime accepted an answer of this client: its words are kept until its event, its close, or
   * a reload that drops the decision is handled, and the events that waited for it follow.
   *
   * @param key the key of the decision this client just answered
   * @param requestId the request that was accepted
   * @param answer the words that name the answer that was sent
   */
  function acceptAnswer(key: string, requestId: string, answer: string): void {
    // An event that already dropped the decision owns the answer: no words to keep for it.
    if (seenKeys.has(key)) pendingOwnAnswers.set(key, answer);
    unconfirmedAnswers.delete(key);
    settleAnswer(key, requestId);
  }

  /**
   * Handles the events that waited for the response to an answer, in the order they arrived.
   *
   * @param key the key of the decision an answer was sent for
   * @param requestId the request that settled; a newer one keeps its own events
   */
  function settleAnswer(key: string, requestId: string): void {
    const settled = answering.get(key);
    if (settled?.requestId !== requestId) return;
    answering.delete(key);
    delete answeringKeys[key];
    for (const [event, data] of settled.held) handleEvent(event, data);
  }

  /**
   * Handles an answer that failed: a refusal changed nothing, and a lost response leaves open
   * whether the runtime took the answer.
   *
   * @param dec the decision that was answered
   * @param requestId the request that failed
   * @param act the act that failed: it owns the failure's banner, and its text is the fallback
   * @param err the failure
   */
  async function handleFailedAnswer(
    dec: DecisionEnvelope,
    requestId: string,
    act: { owner: string; fallback: string },
    err: unknown,
  ): Promise<void> {
    const key = decisionKeyOf(dec);
    const listed = decisions.find((entry) => decisionKeyOf(entry) === key);
    const isReplaced = listed !== undefined && listed.revision > dec.revision;
    const isLost = runtimeWasMissed(err);
    if (isLost && !isReplaced) unconfirmedAnswers.set(key, dec.revision);
    // Clear only this attempt's record: a newer attempt keeps its own.
    settleAnswer(key, requestId);
    if (!isMounted) return;
    const end = endedDecisions.get(key);
    if (end !== undefined) {
      // The question is over: nothing is left to try again, and an end without a line gets one.
      unconfirmedAnswers.delete(key);
      if (end !== 'told') tellEnd(dec, end, isLost);
      return;
    }
    if (listed === undefined && unconfirmedAnswers.has(key)) {
      // A list dropped it while its answer was on the way.
      announceDroppedOwnAnswers();
      return;
    }
    // The newer revision took the question's place, and its notice says so.
    if (isLost && isReplaced) return;
    if (await showsNewerRevision(dec, err)) return;
    showActFailure(act.owner, actFailureText(err, act.fallback));
  }

  /**
   * Says how a question closed that an answer of this client did not reach, or not for sure.
   *
   * @param dec the decision that ended
   * @param end how it closed
   * @param isLost whether the response to the answer was lost, so it may have been taken
   */
  function tellEnd(
    dec: Pick<DecisionEnvelope, 'id'>,
    end: 'withdrawn' | 'closed',
    isLost: boolean,
  ): void {
    const closed = isLost
      ? $t('decision.outcome.answered_unconfirmed')
      : $t('operator.decision.closed_meanwhile', { id: dec.id });
    outcome = {
      tone: 'neutral',
      text: end === 'withdrawn' ? $t('decision.outcome.withdrawn') : closed,
    };
  }

  /**
   * Takes the failure of an answer off the page once its question is over: nothing can be tried again.
   *
   * @param key the key of the decision that ended
   */
  function clearAnswerFailure(key: string): void {
    const owner = errorOwner;
    if (owner === null) return;
    const isOfDecision = [`answer:${key}`, `waiver:${key}`, `withdraw:${key}`].some(
      (act) => owner === act || owner.startsWith(`${act}:`),
    );
    if (isOfDecision) clearActFailure(owner);
  }

  /**
   * Names an own answer a reload dropped before its event, and moves on, as the event does. Of an
   * answer whose response was lost it says that nothing confirmed it.
   *
   * @param order the list as it stood before the reload, so the successor is the one after it
   */
  function announceDroppedOwnAnswers(order: DecisionEnvelope[] = decisions): void {
    for (const [key, answer] of pendingOwnAnswers) {
      // A decision still listed, or one that never arrived, has nothing to announce here.
      if (decisions.some((dec) => decisionKeyOf(dec) === key) || !seenKeys.has(key)) continue;
      pendingOwnAnswers.delete(key);
      announcedOwnAnswers.add(key);
      outcome = { tone: 'success', text: $t('decision.outcome.answered', { answer }) };
      removeDecision(key, order);
    }
    for (const key of [...unconfirmedAnswers.keys()]) {
      // An answer that was sent again is still on its way: its response says more.
      if (answering.has(key)) continue;
      if (decisions.some((dec) => decisionKeyOf(dec) === key) || !seenKeys.has(key)) continue;
      unconfirmedAnswers.delete(key);
      announcedOwnAnswers.add(key);
      clearAnswerFailure(key);
      outcome = { tone: 'neutral', text: $t('decision.outcome.answered_unconfirmed') };
      removeDecision(key, order);
    }
  }

  /**
   * The decision an event means: the one of the scope it names. Without a scope the id names it only
   * where no other decision of that id was ever listed.
   *
   * @param event the decision as the event names it
   * @returns the key of the decision, or `null` when it can be more than one
   */
  function keyOfEvent(event: AddressedDecision): string | null {
    const { id } = event;
    const path = decisionPathOf(event);
    // A decision whose scope this version does not know is kept under its id: the event can mean that one
    // or one the list never served.
    if (path !== null) return !everNamed.has(path) && everNamed.has(id) ? null : path;
    const known = [...everNamed.keys()].filter((key) => isKeyOfDecision(key, id));
    return known.length > 1 ? null : (known[0] ?? id);
  }

  function handleEvent(event: string, data: unknown) {
    // A decision names its project by the project's mark, and only the read carries a mark. The
    // banner of an act stays: a changed mark answers for no act.
    if (isMounted && changesIdentityMark(event)) {
      void loadDecisions(true);
      return;
    }
    if (!isMounted || !handlesDecisionViewEvent(event)) return;
    if (event === DECISION_EVENTS.OPENED) sawDecisionEvent = true;
    if (event === DECISION_EVENTS.OPENED || event === DECISION_EVENTS.CHANGED) {
      void readAnnounced(data);
    } else {
      handleEnd(event, data);
    }
  }

  /**
   * Handles the end of a decision: `decision.answered` or `decision.closed`.
   *
   * @param event the name of the event
   * @param data its payload
   */
  function handleEnd(event: string, data: unknown): void {
    const { channel, closure, revision } = (data ?? {}) as {
      channel?: string;
      closure?: string;
      revision?: number;
    };
    const named = decisionOfEvent(data);
    const key = named ? keyOfEvent(named) : null;
    if (named === null || key === null) {
      void loadDecisions();
      void refreshDecisionsCount();
      return;
    }
    announcedReads.delete(key);
    const sent = answering.get(key);
    // An answer over the console is never this client's, whatever its own request is doing.
    if (sent && channel !== 'cli') {
      sent.held.push([event, data]);
      return;
    }
    const kept = pendingOwnAnswers.get(key);
    const announced = announcedOwnAnswers.delete(key);
    pendingOwnAnswers.delete(key);
    const unconfirmed = unconfirmedAnswers.get(key);
    const isUnconfirmed =
      unconfirmed !== undefined && (revision === undefined || revision === unconfirmed);
    unconfirmedAnswers.delete(key);
    const end = closure === 'withdrawn' ? 'withdrawn' : 'closed';
    const isTold =
      event !== DECISION_EVENTS.CLOSED || announced || endedDecisions.get(key) === 'told';
    endedDecisions.set(key, isTold ? 'told' : end);
    clearAnswerFailure(key);
    if (event === DECISION_EVENTS.CLOSED) {
      // A revision that removed the need for the decision withdraws it, and the event carries no
      // reason; every other closure is an answer, and the chat ends with it as answered.
      endChatOf(
        key,
        closure === 'withdrawn'
          ? $t('decision.chat.withdrawn_plain', { id: named.id })
          : $t('decision.chat.answered', { id: named.id }),
      );
      // The answer that was lost before gets its line now; no request is left to write one.
      if (isUnconfirmed) {
        endedDecisions.set(key, 'told');
        tellEnd(named, end, true);
      }
    } else if (announced) {
      // The reload that already named this answer owns the line; its late event adds none.
    } else if (kept !== undefined && channel !== 'cli') {
      outcome = { tone: 'success', text: $t('decision.outcome.answered', { answer: kept }) };
      // The answer ends the chat the person is in: closed here, before the successor is selected, so
      // it never stands open over the next decision. An in-place decision owns none of the caller's
      // chat, so its answer never closes the chat beside its caller.
      if (ownsChatOf(key)) hideDecisionChat();
    } else if (isUnconfirmed && channel !== 'cli') {
      outcome = { tone: 'neutral', text: $t('decision.outcome.answered_unconfirmed') };
      endChatOf(key, $t('decision.chat.answered', { id: named.id }));
    } else {
      // The event names the channel and not the answer, and no text names the one without the other.
      outcome = { tone: 'neutral', text: $t('decision.refused.already_answered') };
      endChatOf(key, answeredElsewhereNotice(named.id, channel));
    }
    removeDecision(key);
    void refreshDecisionsCount();
  }

  /**
   * Shows one act's failure, owning the banner.
   *
   * @param owner the act that failed
   * @param message the sentence to show
   */
  function showActFailure(owner: string, message: string): void {
    errorOwner = owner;
    errorMessage = message;
  }

  /**
   * Clears the banner when this act owns it.
   *
   * @param owner the act that succeeded
   */
  function clearActFailure(owner: string): void {
    if (errorOwner !== owner) return;
    errorOwner = null;
    errorMessage = '';
  }

  /**
   * Reads the open decisions again.
   *
   * @param keepBanner whether another act's failure stays on screen; the reload that follows a
   *   successful answer reconciles the list and is not news about that failure
   */
  function loadDecisions(keepBanner = false): Promise<void> {
    newestRead = readDecisions(keepBanner);
    return newestRead;
  }

  /** Waits for the list as it stands: a read that is overtaken by a newer one leaves the list as it was. */
  async function listSettled(): Promise<void> {
    let awaited: Promise<void> | null = null;
    while (awaited !== newestRead) {
      awaited = newestRead;
      await awaited;
    }
  }

  async function readDecisions(keepBanner: boolean): Promise<void> {
    const request = ++decisionsRequest;
    const announcedBefore = [...announcedReads];
    isLoading = true;
    loadError = null;
    // A reload answers for the act the banner reported too: the act's failure is no longer news.
    if (!keepBanner) {
      errorMessage = '';
      errorOwner = null;
    }
    try {
      const loaded = await apiClient.getDecisions();
      // A response an older read started is dropped: a newer list already answers this view. One that
      // comes after the view is gone moves nobody to another decision.
      if (!isMounted || request !== decisionsRequest) return;
      for (const [key, read] of announcedBefore) {
        if (announcedReads.get(key) === read) announcedReads.delete(key);
      }
      // A reload can answer for an own answer before its event arrives: keep the displayed order.
      const previous = displayedDecisions;
      for (const dec of loaded) {
        // The answers belong to the revision they were given to, however the newer one arrives.
        const shown = decisions.find((entry) => isSame(entry, dec));
        if (shown && dec.revision > shown.revision) applyRevision(dec);
      }
      // What was typed for a decision the list no longer names goes with it, as with an end event.
      for (const gone of decisions) {
        if (!loaded.some((dec) => isSame(dec, gone))) clearDecisionState(decisionKeyOf(gone));
      }
      decisions = loaded;
      for (const dec of decisions) remember(dec);
      announceDroppedOwnAnswers(previous);
      hasShownDecisions = true;
      void refreshDecisionsCount();
    } catch (err: unknown) {
      if (request !== decisionsRequest) return;
      loadError = errorCodeOf(err);
    } finally {
      if (request === decisionsRequest) isLoading = false;
    }
  }

  /** The key of one part of a decision, in the state maps. */
  function keyOf(dec: DecisionEnvelope, part: DecisionPart, index: number): string {
    return `${decisionKeyOf(dec)}:${part.part_id || index}`;
  }

  /** The question a part asks, which a revision replaces: a dictation for the one before is dropped. */
  function questionOf(dec: DecisionEnvelope, part: DecisionPart, index: number): string {
    return `${keyOf(dec, part, index)}@${dec.revision ?? 1}`;
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @returns the recommendation the design preselects, or `''` where it preselects none
   */
  function preselectedOptionOf(dec: DecisionEnvelope, part: DecisionPart): string {
    // The design preselects the recommendation of a reversible decision only (`#recommendation`).
    if (dec.reversibility !== 'reversible' || !part.recommendation) return '';
    const recommended = part.options.find((option) => option.key === part.recommendation);
    // A recommendation the options do not carry is advice, not an option to choose.
    if (!recommended) return '';
    const quorum = recommended.quorum_support;
    // Without a quorum the recommendation is the asking role's own word: shown, and preselected.
    if (!quorum) return part.recommendation;
    return quorum.band === 'unanimous' || quorum.band === 'clear_majority'
      ? part.recommendation
      : '';
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @param index the part's index
   * @returns the operator's own answer, or the recommendation the design preselects
   */
  function answerOf(dec: DecisionEnvelope, part: DecisionPart, index: number): string {
    return (
      partAnswers[decisionKeyOf(dec)]?.[part.part_id || String(index)] ??
      preselectedOptionOf(dec, part)
    );
  }

  function setAnswer(
    dec: DecisionEnvelope,
    part: DecisionPart,
    index: number,
    value: string,
  ): void {
    const partId = part.part_id || String(index);
    const key = decisionKeyOf(dec);
    partAnswers[key] = { ...(partAnswers[key] ?? {}), [partId]: value };
  }

  /** The 1-based part a dependency string names, if it names one. */
  function dependencyIndex(dec: DecisionEnvelope, part: DecisionPart): number | null {
    if (!part.dependency) return null;
    const match = /(\d+)/.exec(part.dependency);
    if (match) {
      const number = Number.parseInt(match[1], 10);
      if (number >= 1 && number <= dec.parts.length) return number;
    }
    const byId = dec.parts.findIndex((entry) => entry.part_id === part.dependency);
    return byId >= 0 ? byId + 1 : null;
  }

  function partAvailable(
    dec: DecisionEnvelope,
    part: DecisionPart,
    index: number,
    seen = new Set<number>(),
  ): boolean {
    if (!part.dependency) return true;
    const dependency = dependencyIndex(dec, part);
    if (dependency === null) return true;
    const earlier = dec.parts[dependency - 1];
    if (!earlier) return true;
    // A part waits for its prerequisite to be available too: a hidden part opens no chain.
    if (seen.has(index)) return false;
    seen.add(index);
    return (
      partAvailable(dec, earlier, dependency - 1, seen) &&
      Boolean(answerOf(dec, earlier, dependency - 1))
    );
  }

  /** The answer of the part a dependency names, for the line that names it. */
  function dependencyAnswer(dec: DecisionEnvelope, part: DecisionPart): string {
    const dependency = dependencyIndex(dec, part);
    if (dependency === null) return '';
    const earlier = dec.parts[dependency - 1];
    if (!earlier) return '';
    const answer = answerOf(dec, earlier, dependency - 1);
    return optionLabelOf(dec, answer, earlier);
  }

  function selectOption(
    dec: DecisionEnvelope,
    part: DecisionPart,
    index: number,
    key: string,
  ): void {
    // Only a part that already had an answer opened its dependants; a first answer opens them fresh.
    const wasAnswered = Boolean(answerOf(dec, part, index));
    setAnswer(dec, part, index, key);
    ownWordsMode[keyOf(dec, part, index)] = false;
    interpretations[keyOf(dec, part, index)] = null;
    if (wasAnswered) reopenDependants(dec, index + 1);
  }

  /** Opens the parts that depend on the one just changed, and drops their answers. */
  function reopenDependants(dec: DecisionEnvelope, changedPart: number): void {
    // Only a part that was answered (by the operator or the recommendation) was open to reopen.
    const opened = dec.parts
      .map((entry, index) => ({ entry, index }))
      .filter(({ entry, index }) => dependencyIndex(dec, entry) === changedPart)
      .filter(({ entry, index }) => Boolean(answerOf(dec, entry, index)))
      .map(({ index }) => index + 1);
    clearDependants(dec, changedPart);
    const last = opened.at(-1);
    if (last !== undefined) reopened[decisionKeyOf(dec)] = { n: last, m: changedPart };
  }

  /**
   * Drops the answers of every part that depends on the given part, transitively.
   *
   * An explicit empty answer keeps the recommendation from answering for the operator: a reopened
   * part is unanswered until the operator picks again.
   *
   * @param dec a decision
   * @param changedPart the 1-based part whose answer changed
   * @param seen the parts already cleared, so a malformed cycle terminates
   */
  function clearDependants(
    dec: DecisionEnvelope,
    changedPart: number,
    seen = new Set<number>(),
  ): void {
    dec.parts.forEach((entry, index) => {
      if (dependencyIndex(dec, entry) !== changedPart || seen.has(index)) return;
      seen.add(index);
      const partId = entry.part_id || String(index);
      const decision = decisionKeyOf(dec);
      partAnswers[decision] = { ...(partAnswers[decision] ?? {}), [partId]: '' };
      clearDependants(dec, index + 1, seen);
    });
  }

  function allPartsAnswered(dec: DecisionEnvelope): boolean {
    return dec.parts.every((part, index) => {
      if (!partAvailable(dec, part, index)) return false;
      return Boolean(answerOf(dec, part, index));
    });
  }

  /**
   * @param dec a decision
   * @returns whether an act on it is on its way: an answer to one of its parts, or its withdraw
   */
  function isSubmittingDecision(dec: DecisionEnvelope): boolean {
    return (
      Boolean(answeringKeys[decisionKeyOf(dec)]) ||
      Boolean(isSubmitting[decisionKeyOf(dec)]) ||
      dec.parts.some((part, index) => Boolean(isSubmitting[keyOf(dec, part, index)]))
    );
  }

  /**
   * Why _Decide_ cannot run, as the sentence shown beside it (`components-fields.adoc#validation`):
   * the chat holds the answers, own words wait for their read-back, or an answer is missing. A
   * decision that is being sent has no reason: its act is busy, not blocked.
   *
   * @param dec the decision
   * @returns the reason, or `undefined` where _Decide_ can run or is busy
   */
  function decideReason(dec: DecisionEnvelope): string | undefined {
    if (isSubmittingDecision(dec)) return undefined;
    if (answersHeld(dec)) {
      return $t('web.chat.answers_wait', {
        reason: chatHold === 'proposal' ? 'proposal' : 'other',
      });
    }
    if (allPartsAnswered(dec)) return undefined;
    // A part that is hidden again keeps its own-words mark and offers no read-back: it does not count.
    const ownWords = dec.parts.some(
      (part, index) => partAvailable(dec, part, index) && ownWordsMode[keyOf(dec, part, index)],
    );
    if (ownWords) return $t('decision.confirm.waits', { state: 'read_back' });
    return $t('decision.confirm.waits', { state: dec.parts.length > 1 ? 'parts' : 'choice' });
  }

  /**
   * Whether this page holds the decision's own chat: the decision stands at its own address and its
   * store is the one the page holds. An in-place decision owns none of the caller's chat.
   *
   * @param id the decision
   * @returns `true` when the page's chat session belongs to that decision
   */
  function ownsChatOf(key: string): boolean {
    return (
      !inPlace &&
      chatStoreKey !== '' &&
      chatTarget !== null &&
      activeDecision !== null &&
      decisionKeyOf(activeDecision) === key
    );
  }

  /**
   * Whether the decision's answers are held back: the page holds its chat and the role is writing a
   * reply or a proposal waits for _Accept_ or _Reject_ (`chat.adoc`, `decisions.adoc#chat`). A hidden
   * chat with an open proposal holds them too, and its line opens the chat.
   *
   * @param dec a decision
   * @returns `true` while an answer would cut into the chat's work
   */
  function answersHeld(dec: DecisionEnvelope): boolean {
    return ownsChatOf(decisionKeyOf(dec)) && chatHold !== null;
  }

  /** A new client request id, so the answered event can be attributed to this client's answer. */
  function newRequestId(): string {
    const cryptoApi = globalThis.crypto;
    if (cryptoApi?.randomUUID) return cryptoApi.randomUUID();
    return `web-${Date.now()}-${Math.random().toString(36).slice(2)}`;
  }

  /**
   * Reads a decision again whose act the runtime refused because it changed meanwhile. The newer revision
   * replaces the one shown, and its notice says so in place of a failure; one that is closed by now is
   * told as closed.
   *
   * @param dec the decision as it was shown
   * @param err the failure of the act
   * @returns whether the decision is told as it stands, so that no failure is
   */
  async function showsNewerRevision(dec: DecisionEnvelope, err: unknown): Promise<boolean> {
    if (errorCodeOf(err) !== 'conflict') return false;
    void loadDecisions(true);
    await listSettled();
    if (loadError !== null) return false;
    const current = decisions.find((entry) => isSame(entry, dec));
    if (current === undefined) {
      outcome = {
        tone: 'neutral',
        text: $t('operator.decision.closed_meanwhile', { id: dec.id }),
      };
      return true;
    }
    return current.revision > dec.revision;
  }

  async function handleWaiver(dec: DecisionEnvelope, action: 'waive' | 'decline') {
    const key = decisionKeyOf(dec);
    const reason = waiverReasons[key]?.trim() || '';
    // One answer at a time: a second one would take the events the first one's response waits for.
    if (!reason || answering.has(key)) return;
    const requestId = newRequestId();
    beginAnswer(key, requestId);
    isSubmitting[key] = true;
    try {
      await apiClient.answerDecision(dec, { action, reason, request_id: requestId });
      clearActFailure(`waiver:${key}`);
      acceptAnswer(key, requestId, $t(`decision.waiver.${action}`));
      // The list follows the answer even when the stream is down: the runtime no longer lists it.
      void loadDecisions(true);
    } catch (err: unknown) {
      const act = { owner: `waiver:${key}`, fallback: $t('decision.waiver.failed') };
      await handleFailedAnswer(dec, requestId, act, err);
    } finally {
      isSubmitting[key] = false;
    }
  }

  async function interpretOwnWords(
    dec: DecisionEnvelope,
    part: DecisionPart,
    index: number,
  ): Promise<void> {
    const key = keyOf(dec, part, index);
    const words = ownWordsTexts[key]?.trim() || '';
    if (!words) return;
    const epoch = stateEpochs[decisionKeyOf(dec)] ?? 0;
    // The latest reading of a part is the one that publishes: an older answer cannot replace it.
    const seq = (interpretSeq[key] ?? 0) + 1;
    interpretSeq[key] = seq;
    const isOutdated = () =>
      (stateEpochs[decisionKeyOf(dec)] ?? 0) !== epoch || (interpretSeq[key] ?? 0) !== seq;
    isInterpreting[key] = true;
    try {
      const interpretation = await apiClient.interpretDecision(dec, words);
      if (isOutdated()) return;
      interpretations[key] = interpretation;
      clearActFailure(`interpret:${key}`);
    } catch (err: unknown) {
      if (isOutdated()) return;
      showActFailure(`interpret:${key}`, actFailureText(err, $t('decision.interpret.failed')));
    } finally {
      if ((stateEpochs[decisionKeyOf(dec)] ?? 0) === epoch && (interpretSeq[key] ?? 0) === seq) {
        isInterpreting[key] = false;
      }
    }
  }

  async function submitOwnWordsAnswer(
    dec: DecisionEnvelope,
    part: DecisionPart,
    index: number,
  ): Promise<void> {
    const key = keyOf(dec, part, index);
    const interp = interpretations[key];
    const option = interp?.mapped_option_key || 'own_words';
    if (dec.parts.length > 1) {
      // Record this part's reading; the Decide button submits all parts together.
      const wasAnswered = Boolean(answerOf(dec, part, index));
      setAnswer(dec, part, index, option);
      if (wasAnswered) reopenDependants(dec, index + 1);
      ownWordsMode[key] = false;
      interpretations[key] = null;
      return;
    }
    // One answer at a time: a second one would take the events the first one's response waits for.
    if (answering.has(decisionKeyOf(dec))) return;
    const requestId = newRequestId();
    beginAnswer(decisionKeyOf(dec), requestId);
    isSubmitting[key] = true;
    // The answer that is sent is the one named later, whatever the operator picks meanwhile.
    const answerText =
      option === 'own_words'
        ? ownWordsTexts[key]?.trim() || optionLabelOf(dec, option, part)
        : optionLabelOf(dec, option, part);
    try {
      await apiClient.answerDecision(dec, {
        words: ownWordsTexts[key],
        option,
        note: partNotes[key],
        request_id: requestId,
      });
      clearActFailure(`answer:${key}`);
      setAnswer(dec, part, index, option);
      acceptAnswer(decisionKeyOf(dec), requestId, answerText);
      void loadDecisions(true);
    } catch (err: unknown) {
      const act = { owner: `answer:${key}`, fallback: $t('decision.answer.failed') };
      await handleFailedAnswer(dec, requestId, act, err);
    } finally {
      isSubmitting[key] = false;
    }
  }

  async function submitDecision(dec: DecisionEnvelope): Promise<void> {
    // One answer at a time: a second one would take the events the first one's response waits for.
    if (!allPartsAnswered(dec) || answering.has(decisionKeyOf(dec))) return;
    const submittingKey = dec.parts[0] ? keyOf(dec, dec.parts[0], 0) : decisionKeyOf(dec);
    const requestId = newRequestId();
    beginAnswer(decisionKeyOf(dec), requestId);
    isSubmitting[submittingKey] = true;
    // The answer that is sent is the one named later, whatever the operator picks meanwhile.
    const answerText = ownAnswerText(dec);
    try {
      if (dec.parts.length === 1) {
        const part = dec.parts[0];
        await apiClient.answerDecision(dec, {
          option: answerOf(dec, part, 0),
          note: partNotes[keyOf(dec, part, 0)],
          request_id: requestId,
        });
      } else {
        const answers: Record<string, string> = {};
        const notes: string[] = [];
        for (const [index, part] of dec.parts.entries()) {
          const partId = part.part_id || String(index);
          const answer = answerOf(dec, part, index);
          // Own words are sent as the typed text; the runtime never reads the sentinel.
          answers[partId] =
            answer === 'own_words'
              ? ownWordsTexts[keyOf(dec, part, index)]?.trim() || answer
              : answer;
          const note = partNotes[keyOf(dec, part, index)]?.trim();
          if (note) notes.push(note);
        }
        await apiClient.answerDecision(dec, {
          part_answers: answers,
          ...(notes.length > 0 ? { note: notes.join('\n') } : {}),
          request_id: requestId,
        });
      }
      clearActFailure(`answer:${submittingKey}`);
      acceptAnswer(decisionKeyOf(dec), requestId, answerText);
      // An answer closes the decision, and its chat ends with it: the next decision inherits none.
      if (ownsChatOf(decisionKeyOf(dec))) hideDecisionChat();
      void loadDecisions(true);
    } catch (err: unknown) {
      const act = { owner: `answer:${submittingKey}`, fallback: $t('decision.answer.failed') };
      await handleFailedAnswer(dec, requestId, act, err);
    } finally {
      isSubmitting[submittingKey] = false;
    }
  }

  async function submitWithdraw(dec: DecisionEnvelope) {
    // One act at a time: the withdraw that is on its way answers for the second one too.
    if (isSubmittingDecision(dec)) return;
    isSubmitting[decisionKeyOf(dec)] = true;
    try {
      await apiClient.withdrawDecision(dec);
      clearActFailure(`withdraw:${decisionKeyOf(dec)}`);
      void loadDecisions(true);
    } catch (err: unknown) {
      // Its end came first: nothing is left to try again.
      if (endedDecisions.has(decisionKeyOf(dec))) return;
      if (await showsNewerRevision(dec, err)) return;
      showActFailure(
        `withdraw:${decisionKeyOf(dec)}`,
        actFailureText(err, $t('decision.withdraw.failed')),
      );
    } finally {
      isSubmitting[decisionKeyOf(dec)] = false;
    }
  }

  /**
   * Drops a decision that was answered or closed, and moves on.
   *
   * The next decision stands in the object column by a `replaceState`, so the history does not fill
   * with decisions the operator has answered (`#order`); where none is left, the list stands alone.
   * The runtime's event carries the option's label and whether the answer was this client's own
   * (`#outcomes`). A reload that drops the decision before its event is handled first, by
   * `announceDroppedOwnAnswers`, which names the answer from the words kept at the answer.
   *
   * @param key the key of the decision that left
   * @param order the order it stood in; the successor is the next open one after it
   */
  function removeDecision(key: string, order: DecisionEnvelope[] = displayedDecisions): void {
    const index = order.findIndex((dec) => decisionKeyOf(dec) === key);
    const stillOpen = (dec: DecisionEnvelope) =>
      decisionKeyOf(dec) !== key && decisions.some((entry) => isSame(entry, dec));
    const successor =
      index >= 0
        ? (order.slice(index + 1).find(stillOpen) ??
          order.slice(0, Math.max(index, 0)).find(stillOpen) ??
          null)
        : (decisions.find((dec) => decisionKeyOf(dec) !== key) ?? null);
    const active = activeId;
    const shown =
      resolved?.id === active ? resolved?.key : activeDecision && decisionKeyOf(activeDecision);
    const wasShown =
      active !== null && (shown ? shown === key : (everNamed.get(key)?.includes(active) ?? false));
    seenKeys.delete(key);
    // What was typed for a decision that is gone goes with it: nothing of it can be sent any more.
    clearDecisionState(key);
    decisions = decisions.filter((dec) => decisionKeyOf(dec) !== key);
    if (wasShown) {
      selectDecision(successor, 'replace');
    }
  }

  /** Hides the chat; the address loses `chat` and the decision keeps the space. */
  function hideDecisionChat(): void {
    setChatOpen(false);
  }

  /** Forgets the page's chat store, so the next open reads a fresh chat for the decision. */
  function retireChat(): void {
    if (chatStore !== null) {
      releaseChatStoreByKey(chatStoreKey, chatStore);
    }
    chatStore = null;
    chatStoreKey = '';
    chatConnected = null;
    chatHold = null;
    consumedProposal = null;
    seededSnapshot = false;
    watchedProposalTurn = null;
    proposalRevisionKnown = false;
    chatHiddenReplies = 0;
  }

  /**
   * Opens the decision's own chat at the address; a chat already docked takes the focus instead. In
   * place the footer's act is the decision's own address (`decisions.adoc#chat`).
   *
   * @param dec the decision the act belongs to
   */
  function openDecisionChat(dec: DecisionEnvelope): void {
    if (chatDocked && isSame(activeDecision, dec)) {
      focusChat();
      return;
    }
    if (chatTargetFor(dec) === null) {
      return;
    }
    if (!isSame(activeDecision, dec)) {
      selectDecision(dec, 'replace');
    }
    setChatOpen(true);
  }

  /** Moves the focus into the docked chat's composer. */
  function focusChat(): void {
    const field = document.querySelector<HTMLElement>('[data-testid="chat"] .chat__composer textarea');
    field?.focus();
  }

  /**
   * Leaves a decision unanswered: it answers nothing, so the decision stays open and in the list.
   *
   * @param dec the decision the operator leaves
   */
  function handleLater(dec: DecisionEnvelope): void {
    outcome = null;
    if (isSame(activeDecision, dec)) closeDetail();
  }

  /**
   * @param dec a decision
   * @returns the catalogue key of why the decision has no chat (`decisions.adoc#chat`)
   */
  function chatNotOfferedKey(dec: DecisionEnvelope): string {
    if (dec.is_waiver) return 'decision.chat.none_for_waiver';
    const scope = decisionScopeOf(dec);
    if (scope === null) return 'common.error.decision_scope_unknown.fix';
    return scope.kind === 'machine' ? 'decision.chat.none_for_machine' : 'decision.chat.no_role';
  }

  /**
   * @param dec a decision
   * @returns the chat's subject for the decision, or `null` for one that has no chat
   */
  function chatTargetFor(dec: DecisionEnvelope): ChatTarget | null {
    const scope = dec.is_waiver ? null : decisionScopeOf(dec);
    if (scope === null || scope.kind === 'machine') return null;
    // A question the setup's workflow raised itself has no role to chat with.
    if (scope.kind === 'workspace' && !dec.asking_role) return null;
    return { kind: 'decision', id: dec.id, scope };
  }

  /**
   * Takes an accepted proposal as the operator's own words: the chat ends with it, and the words go
   * to `decision.interpret` so the read-back stands in the decision's column, never in the chat.
   *
   * @param proposal the accepted `answer` proposal
   */
  function takeProposedAnswer(proposal: ChatProposal, target: ChatTarget): void {
    if (!proposal.after) {
      return;
    }
    const dec = decisions.find((entry) => {
      const own = chatTargetFor(entry);
      return own !== null && subjectKeyFor(own) === subjectKeyFor(target);
    });
    if (!dec || dec.parts.length === 0) {
      return;
    }
    // A proposal this page watched open knows the revision it stood on; one already open at the
    // first read does not, and there the runtime's own `changed_since` check decides.
    if (proposalRevisionKnown && (dec.revision ?? 1) !== openedRevision) {
      setChatOpen(false);
      return;
    }
    setChatOpen(false);
    // The contract names no part on an `answer` proposal (`ChatProposal.applies` is a time point), so
    // the words answer the decision's first part, as the chat's read-back always did.
    const part = dec.parts[0];
    const key = keyOf(dec, part, 0);
    ownWordsTexts[key] = proposal.after;
    ownWordsMode[key] = true;
    interpretations[key] = null;
    void interpretOwnWords(dec, part, 0);
  }

  /** Whether a costly or irreversible decision keeps its recommendation one step away. */
  function recommendationOnRequest(dec: DecisionEnvelope): boolean {
    return dec.reversibility === 'costly' || dec.reversibility === 'irreversible';
  }

  function recommendationVisible(dec: DecisionEnvelope): boolean {
    return !recommendationOnRequest(dec) || Boolean(revealed[decisionKeyOf(dec)]);
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @returns the sentence that says what the asking role recommends, with the option's own label
   */
  function recommendationSentence(dec: DecisionEnvelope, part: DecisionPart): string {
    return $t('decision.recommendation.by', {
      role: part.recommending_role || dec.asking_role || 'reviewer',
      option: optionLabelOf(dec, part.recommendation ?? '', part),
    });
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @returns the cards the choice control draws, each with its support, consequences and dissent
   */
  function optionsOf(dec: DecisionEnvelope, part: DecisionPart): RadioOption[] {
    const firstSingleIndex = dec.parts.findIndex(
      (candidate, idx) =>
        partAvailable(dec, candidate, idx) &&
        (!candidate.answer_type || candidate.answer_type === 'one_option'),
    );
    const isPrimaryChoice = firstSingleIndex >= 0 && dec.parts[firstSingleIndex] === part;
    return choiceOptionsOf(dec, part).map((option, index) => ({
      ...option,
      shortcut: isPrimaryChoice && index < 9 ? `decision.pick.${index + 1}` : undefined,
    }));
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @returns the cards a part that takes several answers draws
   */
  function checkOptionsOf(dec: DecisionEnvelope, part: DecisionPart): CheckOption[] {
    return choiceOptionsOf(dec, part);
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @returns one card per option, with its consequences, support and dissent as its description
   */
  function choiceOptionsOf(
    dec: DecisionEnvelope,
    part: DecisionPart,
  ): Array<RadioOption & CheckOption> {
    const disabled = answersHeld(dec);
    return part.options.map((option) => {
      const support = option.quorum_support;
      const pieces = [
        option.tradeoff_description,
        option.consequences,
        support
          ? $t('decision.support.votes', {
              votes: support.votes_count,
              total: support.total_votes,
              models: support.models_count,
            }) +
            ' · ' +
            $t(`decision.support.band.${support.band}`)
          : '',
        support?.dissent_summary
          ? $t('decision.dissent', {
              role: part.recommending_role || 'reviewer',
              reason: support.dissent_summary,
            })
          : '',
      ].filter((piece): piece is string => typeof piece === 'string' && piece.length > 0);
      return {
        value: option.key,
        label: option.label,
        description: pieces.length > 0 ? pieces.join(' · ') : undefined,
        marker:
          recommendationVisible(dec) && part.recommendation === option.key
            ? ('recommended' as const)
            : undefined,
        disabled,
      };
    });
  }

  /**
   * @param dec a decision
   * @param part one of its parts
   * @param index the part's index
   * @returns the answers chosen for a part that takes several
   */
  function answerValuesOf(dec: DecisionEnvelope, part: DecisionPart, index: number): string[] {
    return answerOf(dec, part, index)
      .split(',')
      .filter((value) => value.length > 0);
  }

  /**
   * Opens a decision in the object column and writes its address.
   *
   * @param dec the decision to show
   */
  function openDecision(dec: DecisionEnvelope): void {
    outcome = null;
    selectDecision(dec, 'push');
  }

  /**
   * Shows a decision in the object column and writes its address with the given intent.
   *
   * @param dec the decision to show, or `null` for the list alone
   * @param intent whether the change pushes or replaces the history entry
   */
  function selectDecision(dec: DecisionEnvelope | null, intent: 'push' | 'replace'): void {
    if (inPlace) {
      // The column belongs to the caller's address: an answer or a close leaves it, it writes none.
      inPlace.onClose();
      return;
    }
    const id = dec === null ? null : scopedDecisionId(dec);
    activeId = id;
    resolved = dec === null || id === null ? null : { id, key: decisionKeyOf(dec) };
    if (id === null) {
      syncedRouteDecision = null;
      // The list address carries no chat: the flag that docked one decision's chat ends here.
      runtimeStore.update((s) => ({
        ...s,
        currentRoute: 'decisions',
        selectedDecisionId: null,
        chatOpen: false,
        chatTurn: null,
      }));
      writeAddress({ route: 'decisions' }, intent);
      // The column that held the pressed act is gone (`navigation.adoc#keys`).
      void focusOpenedHeading({ onlyIfLost: true });
      return;
    }
    syncedRouteDecision = id;
    runtimeStore.update((s) => ({ ...s, currentRoute: 'decision', selectedDecisionId: id }));
    // The address keeps the chat it shows: moving to a sibling decision must not drop `chat=open`.
    writeAddress(
      {
        route: 'decision',
        decisionId: id,
        ...(chatOpen
          ? { chat: true, turn: $runtimeStore.chatTurn ?? undefined }
          : {}),
      },
      intent,
    );
    void tick().then(() => {
      const heading = document.querySelector<HTMLElement>('[data-testid="decision-detail"] h1');
      heading?.focus();
    });
  }

  /** Returns to the list, clearing the decision from the address. */
  function closeDetail(): void {
    selectDecision(null, 'replace');
  }

  /**
   * Handles a click on a row: the whole row opens the decision, except a control inside it.
   *
   * @param event the click
   * @param dec the decision the row stands for
   */
  function onRowClick(event: MouseEvent, dec: DecisionEnvelope): void {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return;
    }
    const target = event.target as HTMLElement | null;
    // A chip inside the row copies, and a control of its own stays its own target.
    if (target?.closest('button') !== null) return;
    const anchor = target?.closest('a');
    if (anchor !== null && !anchor.classList.contains('row-link__title')) return;
    event.preventDefault();
    openDecision(dec);
  }

  /** Whether the decision detail container owns the keyboard target for Enter-to-decide. */
  function canDecideWithEnter(target: EventTarget | null): boolean {
    const dec = activeDecision;
    if (dec === null || dec.is_waiver || answersHeld(dec) || isSubmittingDecision(dec)) return false;
    if (!allPartsAnswered(dec)) return false;
    const detail = document.querySelector<HTMLElement>('[data-testid="decision-detail"]');
    if (!detail || !(target instanceof HTMLElement) || !detail.contains(target)) return false;
    const control = target.closest('button, a, input, textarea, select, summary');
    const isOptionRadio =
      control instanceof HTMLInputElement &&
      control.type === 'radio' &&
      control.closest('[data-testid^="options-"]') !== null;
    if ((control !== null && !isOptionRadio) || target.isContentEditable) {
      return false;
    }
    return true;
  }

  /** Returns whether the event target is inside the open decision detail pane. */
  function isInsideDecisionDetail(target: EventTarget | null): boolean {
    const detail = document.querySelector<HTMLElement>('[data-testid="decision-detail"]');
    return detail !== null && target instanceof Node && detail.contains(target);
  }

  /** Picks the 1-based option of the first available single-choice part (UX-P-06). */
  function pickOptionByDigit(digit: number): boolean {
    const dec = activeDecision;
    if (dec === null || dec.is_waiver || answersHeld(dec) || isSubmittingDecision(dec)) {
      return false;
    }
    const partIndex = dec.parts.findIndex(
      (part, idx) =>
        partAvailable(dec, part, idx) && (!part.answer_type || part.answer_type === 'one_option'),
    );
    if (partIndex < 0) return false;
    const part = dec.parts[partIndex];
    if (!part) return false;
    const options = optionsOf(dec, part);
    const chosen = options[digit - 1];
    if (!chosen) return false;
    selectOption(dec, part, partIndex, chosen.value);
    return true;
  }

  onMount(() =>
    registerShortcuts([
      {
        id: 'decision.decide',
        scope: 'sheet',
        keys: 'Enter',
        labelKey: 'shortcuts.action.decide',
        whenEvent: (event) => canDecideWithEnter(event.target),
        handler: () => {
          const dec = activeDecision;
          if (dec !== null) {
            void submitDecision(dec);
          }
        },
      },
      ...[1, 2, 3, 4, 5, 6, 7, 8, 9].map((digit) => ({
        id: `decision.pick.${digit}`,
        scope: 'sheet' as const,
        keys: String(digit),
        labelKey: 'shortcuts.action.pick_option',
        labelArgs: { number: digit },
        when: () => {
          const dec = activeDecision;
          if (dec === null || dec.is_waiver || answersHeld(dec) || isSubmittingDecision(dec)) {
            return false;
          }
          const partIndex = dec.parts.findIndex(
            (part, idx) =>
              partAvailable(dec, part, idx) &&
              (!part.answer_type || part.answer_type === 'one_option'),
          );
          if (partIndex < 0) return false;
          const part = dec.parts[partIndex];
          return Boolean(part && optionsOf(dec, part)[digit - 1]);
        },
        whenEvent: (event: KeyboardEvent) => isInsideDecisionDetail(event.target),
        handler: () => {
          pickOptionByDigit(digit);
        },
      })),
    ]),
  );
</script>

{#snippet outcomeLine()}
  <div class="outcome-line" data-testid="decision-outcome">
    <FormStatus message={outcome?.text ?? ''} tone={outcome?.tone ?? 'neutral'} />
  </div>
{/snippet}

{#snippet listColumn(_level: Level)}
  <div class="decisions-list-pane">
    <header class="decisions-header">
      {#if activeDecision !== null}
        <h2 class="decisions-heading" tabindex="-1">{$t('decisions.list.title')}</h2>
      {:else}
        <h1 class="decisions-heading" tabindex="-1">{$t('decisions.list.title')}</h1>
      {/if}
      {#if decisions.length > 0}
        <CountBadge count={decisions.length} label={$t('decisions.list.open', { count: decisions.length })} />
      {/if}
    </header>

    {#if activeDecision === null}
      {@render outcomeLine()}
    {/if}

    {#if notifyState === 'default' && !notifyAsked && sawDecisionEvent && decisions.length > 0}
      <div class="notify-banner" data-testid="notify-banner" role="region">
        <p class="notify-banner__text">{$t('decision.notify.ask')}</p>
        <div class="notify-banner__actions">
          <Button
            variant="secondary"
            onclick={denyNotifications}
            data-advisory={$t('decision.notify.deny.title')}
          >
            {$t('decision.notify.deny')}
          </Button>
          <Button
            variant="primary"
            onclick={allowNotifications}
            data-advisory={$t('decision.notify.allow.title')}
          >
            {$t('decision.notify.allow')}
          </Button>
        </div>
      </div>
    {/if}
    {#if notifyMessage}
      <p class="notify-message" data-testid="notify-message" role="status">{notifyMessage}</p>
    {/if}

    {#if notices.length > 0}
      <div class="notice-list" data-testid="decision-notices">
        {#each notices as notice (notice.id)}
          <div class="notice-line" role="status" data-notice-id={notice.id}>
            <span>{notice.text}</span>
            <Button
              variant="ghost"
              size="sm"
              aria-label={$t('common.action.close')}
              data-advisory={$t('decision.notice.dismiss.title')}
              onclick={() => (notices = notices.filter((entry) => entry.id !== notice.id))}
            >
              ×
            </Button>
          </div>
        {/each}
      </div>
    {/if}

    {#if errorMessage}
      <div class="error-banner" role="alert">
        <p>{errorMessage}</p>
        <Button variant="secondary" size="sm" onclick={() => void loadDecisions()}
          >{$t('common.action.retry')}</Button
        >
      </div>
    {/if}

    {#if loadError !== null && decisions.length > 0}
      <div class="error-banner" data-testid="decisions-error">
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadDecisions()}
        />
      </div>
    {/if}

    {#if isLoading}
      <div class="loading-state" data-testid="decisions-loading">
        <Skeleton shape="card" rows={3} label={$t('decisions.list.loading')} />
      </div>
    {:else if loadError !== null && decisions.length === 0}
      <div class="error-banner" data-testid="decisions-error">
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadDecisions()}
          announce={hasShownDecisions}
        />
      </div>
    {:else if decisions.length === 0}
      <div class="empty-state">
        <p class="empty-title">
          {$t('decisions.list.empty')}
        </p>
      </div>
    {:else}
      <FilterInput
        value={query}
        label={$t('common.filter.label', { what: $t('decisions.list.title') })}
        placeholder={$t('decisions.filter.placeholder')}
        resultCount={matchingDecisions.length}
        onchange={(value) => (query = value)}
      />

      {#if matchingDecisions.length === 0}
        <div class="empty-state" data-testid="decisions-filter-empty">
          <p class="empty-title">{$t('decisions.filter.no_matches')}</p>
        </div>
      {:else}
        <div class="decisions-tree">
          {#each groups as group (group.key)}
            <section class="decisions-group" data-testid="decisions-group">
              <h3 class="decisions-group__head">
                <!-- Projects mix in this list, and the head is the row that names each: its mark
                     stands first. The name follows, so the letters are not read before it; a
                     project without a mark keeps the head as it was. -->
                <SubjectMark kind="project" mark={group.mark} alone decorative />
                <span class="decisions-group__title">{group.title}</span>
                <CountBadge
                  count={group.items.length}
                  label={$t('decisions.list.open', { count: group.items.length })}
                />
              </h3>
              <div class="decisions-group__rows">
                {#each group.items as dec (decisionKeyOf(dec))}
                  <!-- svelte-ignore a11y_click_events_have_key_events -->
                  <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
                  <div
                    class="decisions-row"
                    data-decision-id={dec.id}
                    role="presentation"
                    onclick={(event) => onRowClick(event, dec)}
                  >
                    <RowLink
                      href={hrefOf(dec)}
                      title={displayTitle(dec)}
                      current={isSame(activeDecision, dec)}
                    >
                      {#snippet tags()}
                        {#if dec.subject}
                          <Chip value={dec.subject} />
                        {/if}
                        {#if dec.asking_phase}
                          <PhaseLabel phase={dec.asking_phase} role={dec.asking_role} />
                        {/if}
                      {/snippet}
                      {#snippet detail()}
                        <span class="decisions-row__detail">{rowDetail(dec)}</span>
                      {/snippet}
                    </RowLink>
                  </div>
                {/each}
              </div>
            </section>
          {/each}
        </div>
      {/if}
    {/if}
  </div>
{/snippet}

{#snippet objectColumn(_level: Level)}
  {#if activeDecision !== null}
    <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
    <div
      class="decision-detail"
      data-testid="decision-detail"
      data-decision-id={activeDecision.id}
      role="group"
      aria-label={displayTitle(activeDecision)}
    >
      {#if inPlace && errorMessage}
        <!-- A failed act's explanation stands in the object column when it is alone: an in-place
             column has no list beside it to carry the message. -->
        <div class="error-banner" role="alert" data-testid="decision-action-error">
          <p>{errorMessage}</p>
          <Button variant="secondary" size="sm" onclick={() => void loadDecisions()}
            >{$t('common.action.retry')}</Button
          >
        </div>
      {/if}
      {@render outcomeLine()}
      {#if chatUnavailable}
        <p class="decision-chat__notice" role="alert" data-testid="decision-chat-notice">
          <span>{chatUnavailable}</span>
          <Button variant="ghost" size="sm" onclick={() => setChatOpen(false)}>
            {$t('common.action.close')}
          </Button>
        </p>
      {/if}
      {#if activeDecision.is_waiver}
        {@render waiverDetail(activeDecision)}
      {:else}
        {@render standardDetail(activeDecision)}
      {/if}
    </div>
  {/if}
{/snippet}

{#snippet decisionHead(dec: DecisionEnvelope)}
  <header class="decision-head">
    <h1 class="decision-title" tabindex="-1">{displayTitle(dec)}</h1>
    <div class="decision-head__meta">
      {#if dec.subject}
        <Link href={subjectHref(dec)} label={dec.subject} look="chip" />
      {/if}
      {#if dec.asking_phase}
        <PhaseLabel phase={dec.asking_phase} role={dec.asking_role} />
      {/if}
      {#if dec.delivered_at}
        <span class="decision-head__waiting">
          {$t('decisions.list.since', {
            time: formatTime(dec.delivered_at, 'short', $currentLocale),
          })}
        </span>
      {/if}
    </div>
    <p class="decision-head__path" data-testid="decision-path">{pathOf(dec)}</p>
    <p class="decision-head__why">
      {blockWordText(dec.blocks, $t)} · {$t(`decision.reversibility.${dec.reversibility}`)}
    </p>
  </header>
{/snippet}

{#snippet waiverDetail(dec: DecisionEnvelope)}
  {@render decisionHead(dec)}
  <div class="waiver-details">
    <div class="detail-row">
      <span class="detail-label">{$t('decision.waiver.gate')}:</span>
      <span class="detail-value mono"
        >{dec.waiver_gate || $t('decision.waiver.gate_fallback')}</span
      >
    </div>
    <div class="detail-row">
      <span class="detail-label">{$t('decision.waiver.result')}:</span>
      <span class="detail-value">{dec.waiver_result || $t('decision.waiver.result_failed')}</span>
    </div>
    <div class="detail-row">
      <span class="detail-label">{$t('decision.waiver.asked_by')}:</span>
      <span class="detail-value"
        >{[dec.asking_phase, dec.asking_role].filter(Boolean).join(' · ')}</span
      >
    </div>
    <div class="detail-row">
      <span class="detail-label">{$t('decision.waiver.its_reason')}:</span>
      <span class="detail-value" data-model-text
        >{dec.waiver_reason || dec.description || ''}</span
      >
    </div>
  </div>

  {#if dec.evidence && Object.keys(dec.evidence).length > 0}
    <EvidenceView evidence={dec.evidence} titleLevel={2} />
  {/if}

  {@render revisedNotice(dec)}

  <div class="waiver-form">
    <TextArea
      value={waiverReasons[decisionKeyOf(dec)] ?? ''}
      label={$t('decision.waiver.reason')}
      hint={$t('decision.waiver.reason_required')}
      rows={2}
      testid="waiver-reason"
      dictation={{ project: dec.project, subject: decisionKeyOf(dec) }}
      oninput={(event) => (waiverReasons[decisionKeyOf(dec)] = event.currentTarget.value)}
    />
  </div>

  <footer class="decision-actions">
    <Button
      variant="ghost"
      onclick={() => handleLater(dec)}
      data-advisory={$t('decision.waiver.later.title')}
    >
      {$t('common.action.later')}
    </Button>
    <Button
      variant="secondary"
      disabled={!waiverReasons[decisionKeyOf(dec)]?.trim() || isSubmittingDecision(dec)}
      onclick={() => handleWaiver(dec, 'decline')}
      data-advisory={$t('decision.waiver.decline.title')}
    >
      {$t('decision.waiver.decline')}
    </Button>
    <Button
      variant="secondary"
      disabled={!waiverReasons[decisionKeyOf(dec)]?.trim() || isSubmittingDecision(dec)}
      onclick={() => handleWaiver(dec, 'waive')}
      data-advisory={$t('decision.waiver.waive.title')}
    >
      {$t('decision.waiver.waive')}
    </Button>
  </footer>
{/snippet}

{#snippet revisedNotice(dec: DecisionEnvelope)}
  {#if revisedNotices[decisionKeyOf(dec)]}
    <p class="decision-revised" data-testid="decision-revised-{dec.id}" role="status">
      {revisedNotices[decisionKeyOf(dec)]}
    </p>
  {/if}
{/snippet}

{#snippet standardDetail(dec: DecisionEnvelope)}
  {@render decisionHead(dec)}

  {#if dec.description && dec.description !== dec.title}
    <p class="decision-description" data-model-text>{dec.description}</p>
  {/if}

  {@render revisedNotice(dec)}

  {#if dec.evidence && Object.keys(dec.evidence).length > 0}
    <EvidenceView evidence={dec.evidence} titleLevel={2} />
  {/if}

  {#each dec.parts as part, pIdx (part.part_id || pIdx)}
    <div class="decision-part">
      {#if dec.parts.length > 1}
        <div class="part-position">
          {$t('decision.part.position', { n: pIdx + 1, total: dec.parts.length })}
        </div>
      {/if}

      {#if !partAvailable(dec, part, pIdx)}
        <!-- The question of a part that is offered is the legend of its choice control; a part
             that waits has no control yet and keeps its question here. -->
        <p class="part-question">{part.question}</p>
      {/if}

      {#if part.dependency}
        {#if partAvailable(dec, part, pIdx)}
          <p class="part-dependency" data-testid="part-dependency-{dec.id}">
            {$t('decision.part.depends_on', {
              n: dependencyIndex(dec, part) ?? 0,
              answer: dependencyAnswer(dec, part),
            })}
          </p>
        {:else}
          <p class="part-dependency part-dependency--waiting">
            {$t('decision.part.waiting', {
              n: dependencyIndex(dec, part) ?? 0,
            })}
          </p>
        {/if}
      {/if}

      {#if partAvailable(dec, part, pIdx) && reopened[decisionKeyOf(dec)]?.n === pIdx + 1}
        <p class="part-reopened" data-testid="part-reopened-{dec.id}" role="status">
          {$t('decision.part.reopened', {
            n: reopened[decisionKeyOf(dec)].n,
            m: reopened[decisionKeyOf(dec)].m,
          })}
        </p>
      {/if}

      {#if part.recommendation}
        {#if recommendationVisible(dec)}
          <p class="recommendation-line" data-testid="recommendation-{dec.id}">
            {recommendationSentence(dec, part)}
          </p>
          {#if part.recommendation_rationale}
            <p class="recommendation-rationale">
              {$t('decision.recommendation.rationale', {
                rationale: part.recommendation_rationale,
              })}
            </p>
          {/if}
        {:else}
          <div class="recommendation-on-request" data-testid="recommendation-hidden-{dec.id}">
            <p class="recommendation-request-text">
              {$t('decision.recommendation.on_request')}
            </p>
            <Button
              size="sm"
              variant="secondary"
              onclick={() => (revealed[decisionKeyOf(dec)] = true)}
            >
              {$t('decision.recommendation.show')}
            </Button>
          </div>
        {/if}
      {/if}

      {#if partAvailable(dec, part, pIdx)}
        {#if !part.answer_type || part.answer_type === 'one_option'}
          <RadioGroup
            legend={part.question}
            name="opt-{dec.id}-{pIdx}"
            variant="card"
            value={ownWordsMode[keyOf(dec, part, pIdx)] ? '' : answerOf(dec, part, pIdx)}
            options={optionsOf(dec, part)}
            testid="options-{dec.id}-{pIdx}"
            onchange={(value) => selectOption(dec, part, pIdx, value)}
          />
        {:else}
          <CheckGroup
            legend={part.question}
            variant="card"
            values={answerValuesOf(dec, part, pIdx)}
            options={checkOptionsOf(dec, part)}
            testid="options-{dec.id}-{pIdx}"
            onchange={(values) => {
              // Only a part that already had an answer opened its dependants.
              const wasAnswered = Boolean(answerOf(dec, part, pIdx));
              setAnswer(dec, part, pIdx, values.join(','));
              if (wasAnswered) reopenDependants(dec, pIdx + 1);
            }}
          />
        {/if}

        {#if part.allow_own_words !== false}
          <div class="own-words-section">
            <Button
              variant="secondary"
              size="sm"
              class="own-words-toggle"
              disabled={answersHeld(dec)}
              aria-pressed={ownWordsMode[keyOf(dec, part, pIdx)] ? 'true' : 'false'}
              data-advisory={$t('decision.answer.own_words.title')}
              onclick={() => {
                const key = keyOf(dec, part, pIdx);
                const wasAnswered = Boolean(answerOf(dec, part, pIdx));
                ownWordsMode[key] = !ownWordsMode[key];
                if (ownWordsMode[key]) {
                  setAnswer(dec, part, pIdx, '');
                  // Clearing an answered part changes it: the parts that depend on it reopen.
                  if (wasAnswered) reopenDependants(dec, pIdx + 1);
                }
              }}
            >
              {$t('decision.answer.own_words')}
            </Button>

            {#if ownWordsMode[keyOf(dec, part, pIdx)]}
              <div class="own-words-box">
                {#if !interpretations[keyOf(dec, part, pIdx)]}
                  <TextArea
                    value={ownWordsTexts[keyOf(dec, part, pIdx)] ?? ''}
                    label={$t('decision.answer.own_words')}
                    placeholder={$t('decision.answer.own_words_placeholder')}
                    rows={3}
                    testid="own-words-{dec.id}-{pIdx}"
                    dictation={{ project: dec.project, subject: questionOf(dec, part, pIdx) }}
                    oninput={(event) =>
                      (ownWordsTexts[keyOf(dec, part, pIdx)] = event.currentTarget.value)}
                  />
                  <div class="own-words-actions">
                    <Button
                      size="sm"
                      variant="secondary"
                      disabled={!ownWordsTexts[keyOf(dec, part, pIdx)]?.trim() ||
                        isInterpreting[keyOf(dec, part, pIdx)]}
                      onclick={() => void interpretOwnWords(dec, part, pIdx)}
                    >
                      {$t('decision.readback.action')}
                    </Button>
                  </div>
                  {#if isInterpreting[keyOf(dec, part, pIdx)]}
                    <p class="own-words-working" role="status">
                      {$t('decision.interpret.working', {
                        role: part.recommending_role || 'interpret',
                      })}
                    </p>
                  {/if}
                {:else}
                  <div class="readback-box">
                    {#if interpretations[keyOf(dec, part, pIdx)]?.interpretation_type === 'UNCLEAR'}
                      <p class="readback-text">
                        {$t('decision.interpret.unclear_bound', {
                          reason:
                            interpretations[keyOf(dec, part, pIdx)]?.clarification_question ||
                            $t('decision.interpret.unclear_reason'),
                        })}
                      </p>
                    {:else}
                      <p class="readback-text">
                        {$t('decision.readback.understood', {
                          reading: interpretations[keyOf(dec, part, pIdx)]?.read_back_text || '',
                        })}
                      </p>
                    {/if}
                    <div class="readback-actions">
                      {#if interpretations[keyOf(dec, part, pIdx)]?.interpretation_type !== 'UNCLEAR'}
                        <Button
                          size="sm"
                          variant="primary"
                          data-advisory={$t('decision.readback.confirm.title')}
                          disabled={answersHeld(dec) || isSubmittingDecision(dec)}
                          onclick={() => submitOwnWordsAnswer(dec, part, pIdx)}
                        >
                          {$t('decision.readback.confirm')}
                        </Button>
                      {/if}
                      <Button
                        size="sm"
                        variant="secondary"
                        onclick={() => {
                          interpretations[keyOf(dec, part, pIdx)] = null;
                        }}
                      >
                        {$t('decision.readback.edit')}
                      </Button>
                      <Button
                        size="sm"
                        variant="secondary"
                        onclick={() => {
                          ownWordsMode[keyOf(dec, part, pIdx)] = false;
                          interpretations[keyOf(dec, part, pIdx)] = null;
                        }}
                      >
                        {$t('decision.readback.choose')}
                      </Button>
                    </div>
                  </div>
                {/if}
              </div>
            {/if}
          </div>
        {/if}

        {#if part.allow_note}
          <div class="note-section">
            <TextArea
              value={partNotes[keyOf(dec, part, pIdx)] ?? ''}
              label={$t('decision.answer.note')}
              optional={true}
              rows={2}
              testid="note-{dec.id}-{pIdx}"
              dictation={{ project: dec.project, subject: questionOf(dec, part, pIdx) }}
              oninput={(event) => (partNotes[keyOf(dec, part, pIdx)] = event.currentTarget.value)}
            />
          </div>
        {/if}
      {/if}
    </div>
  {/each}

  <footer class="decision-actions">
    {#if answersHeld(dec)}
      <Button
        variant="ghost"
        size="sm"
        data-testid="decision-chat-hold"
        onclick={() => openDecisionChat(dec)}
      >
        {$t('web.chat.answers_wait', {
          reason: chatHold === 'proposal' ? 'proposal' : 'other',
        })}
      </Button>
    {/if}
    <Button
      variant="primary"
      disabled={!allPartsAnswered(dec) || isSubmittingDecision(dec) || answersHeld(dec)}
      disabledReason={decideReason(dec)}
      showReason={!answersHeld(dec)}
      onclick={() => submitDecision(dec)}
      data-advisory={$t('decision.confirm.action.title')}
    >
      {$t('decision.confirm.action')}
    </Button>
    {#if inPlace && chatTargetFor(dec) !== null}
      <span class="decision-chat-act">
        <Link
          look="button"
          href={`${hrefOf(dec)}?chat=open`}
          label={$t('decision.chat.open')}
        />
      </span>
    {:else}
      <Button
        variant="secondary"
        disabled={isSubmittingDecision(dec) || chatTargetFor(dec) === null}
        disabledReason={chatTargetFor(dec) === null ? $t(chatNotOfferedKey(dec)) : undefined}
        onclick={() => openDecisionChat(dec)}
        data-advisory={$t('decision.answer.chat.title')}
      >
        {$t('decision.chat.open')}
        {#if chatHiddenReplies > 0}
          <CountBadge
            count={chatHiddenReplies}
            label={$t('control.chat.replies', { count: chatHiddenReplies })}
          />
        {/if}
      </Button>
    {/if}
    <Button
      variant="secondary"
      disabled={isSubmittingDecision(dec) || answersHeld(dec)}
      onclick={() => submitWithdraw(dec)}
      data-advisory={$t('decision.answer.none_fits.title', { subject: dec.scope })}
    >
      {$t('decision.answer.none_fits', { subject: dec.scope })}
    </Button>
    <Button
      variant="ghost"
      onclick={() => handleLater(dec)}
      data-advisory={$t('decision.answer.later.title')}
    >
      {$t('decision.answer.later')}
    </Button>
  </footer>
{/snippet}

{#snippet decisionNotFoundColumn()}
  <div class="decisions-in-place" data-testid="decision-not-found">
    <ErrorState
      code="decision_not_found"
      actionLabel={$t('web.frame.nav.decisions')}
      onAct={closeDetail}
      titleLevel={2}
    />
  </div>
{/snippet}

{#snippet chatSide()}
  <div class="decision-chat" data-testid="decision-chat">
    {#if chatStore && chatSubject}
      <Chat
        subject={chatSubject}
        project={activeDecision?.project}
        scope="decision"
        archive={false}
        store={chatStore}
        turnId={$runtimeStore.chatTurn}
        hideAct={false}
        onhide={hideDecisionChat}
      />
    {/if}
  </div>
{/snippet}

<UnsavedChangesGuard dirty={noteUnsent} />

<div class="decisions-view">
  {#if inPlace && activeDecision === null}
    {#if loadError !== null}
      <div class="decisions-view__in-place" data-testid="decision-in-place">
        <ErrorState
          code={loadError}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadDecisions()}
          titleLevel={2}
        />
      </div>
    {:else if isLoading}
      <div class="decisions-view__in-place" data-testid="decision-in-place">
        <Skeleton shape="card" rows={3} label={$t('decisions.list.title')} />
      </div>
    {/if}
  {:else}
    <TriagePage
      {levels}
      label={$t('decisions.list.title')}
      column={listColumn}
      object={activeDecision === null
        ? decisionNotFound
          ? decisionNotFoundColumn
          : undefined
        : objectColumn}
      {pinned}
      side={chatDocked ? chatSide : undefined}
      sideOpen={chatDocked}
      onHideSide={hideDecisionChat}
    />
  {/if}
</div>

<style>
  .decisions-view {
    inline-size: 100%;
    min-inline-size: 0;
    /* A lens: it takes the height the frame's content leaves and no more, and hands it to the
       column engine, whose columns scroll on their own (`navigation.adoc#window`). */
    display: flex;
    flex-direction: column;
    flex: 1 1 0;
    min-block-size: 0;
    padding: var(--space-6) var(--space-4);
  }

  .decisions-list-pane,
  .decision-detail {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
    padding-inline: var(--space-2);
  }

  .decisions-header {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    border-bottom: 1px solid var(--color-border);
    padding-bottom: var(--space-3);
  }

  .decisions-heading {
    margin: 0;
    font-size: var(--text-2xl);
    font-weight: 700;
    color: var(--color-text-primary);
  }

  .decisions-tree {
    display: flex;
    flex-direction: column;
    gap: var(--space-5);
  }

  .decisions-group__head {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    margin: 0 0 var(--space-2);
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .decisions-group__title {
    overflow-wrap: anywhere;
  }

  .decisions-group__rows {
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  /* The row is one target; RowLink's own `aria-current` and ground mark the selected one. */
  .decisions-row {
    border-radius: var(--radius-sm);
  }

  /* The triage facts wrap below the title instead of being cut by the row's detail slot. */
  .decisions-row :global(.row-link__detail) {
    overflow: visible;
    text-overflow: clip;
    white-space: normal;
  }

  .decisions-row__detail {
    overflow-wrap: anywhere;
    white-space: normal;
  }

  .decision-head {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .decision-title {
    margin: 0;
    font-size: var(--text-xl);
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .decision-head__meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .decision-head__waiting {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .decision-head__path {
    margin: 0;
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
    overflow-wrap: anywhere;
  }

  .decision-head__why {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .decision-description {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .recommendation-line {
    margin: 0 0 var(--space-1);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }

  .recommendation-rationale,
  .recommendation-request-text {
    margin: 0 0 var(--space-2);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .decision-part {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-4);
  }

  .part-question {
    margin: 0;
    font-weight: var(--weight-medium);
    color: var(--color-text-primary);
  }

  .part-position,
  .part-dependency {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .part-reopened,
  .decision-revised {
    margin: 0;
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
    font-size: var(--text-sm);
  }

  .own-words-section,
  .note-section,
  .waiver-form {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .own-words-section :global(.own-words-toggle) {
    align-self: flex-start;
  }

  .own-words-box,
  .readback-box {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-2) 0;
  }

  .readback-actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .readback-text {
    margin: 0;
    color: var(--color-text-primary);
    font-size: var(--text-sm);
  }

  .own-words-working {
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .decision-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-3);
  }

  .waiver-details {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .detail-row {
    display: grid;
    grid-template-columns: minmax(6rem, max-content) 1fr;
    gap: var(--space-3);
    align-items: baseline;
  }

  .detail-label {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .detail-value {
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    overflow-wrap: anywhere;
  }

  .mono {
    font-family: var(--font-mono);
    font-size: var(--text-xs);
  }

  .error-banner {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: var(--space-3) var(--space-4);
    background-color: var(--color-danger-subtle);
    border: 1px solid var(--color-danger);
    border-radius: var(--radius-md);
    color: var(--color-danger);
  }

  .loading-state,
  .empty-state {
    padding: var(--space-10) var(--space-4);
    text-align: center;
    color: var(--color-text-muted);
  }

  .notify-banner {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    padding: var(--space-3) var(--space-4);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
  }

  .notify-banner__text,
  .notify-message {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .notify-banner__actions {
    display: flex;
    flex-wrap: wrap;
    max-inline-size: 100%;
    gap: var(--space-2);
  }

  .notice-list {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .notice-line {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    padding: var(--space-1) var(--space-2);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .decision-chat {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-2);
  }

  .decision-chat__notice {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .decision-chat-act {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
  }

  @media (max-width: 767px) {
    .decisions-view {
      padding: var(--space-3);
    }

    .decisions-list-pane,
    .decision-detail {
      padding-inline: 0;
    }
  }
</style>
