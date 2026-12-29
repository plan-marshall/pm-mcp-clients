<script lang="ts">
  import { get, writable } from 'svelte/store';
  import type { ChatStore, ChatStoreState } from '../chat/store';
  import type { ChatProposal, ChatResource, ChatTarget, LocalChatTurn } from '../chat/types';
  import Chat from '../components/Chat.svelte';
  import ChatMarkdown from '../components/ChatMarkdown.svelte';
  import ChatStatusCard from '../components/ChatStatusCard.svelte';
  import ChatTurn from '../components/ChatTurn.svelte';
  import ProposalCard from '../components/ProposalCard.svelte';
  import { t } from '../i18n';

  function buildFixture(tr: (key: string) => string) {
    const subj: ChatTarget & { title?: string } = {
      kind: 'plan',
      id: 'fix-relay',
      title: tr('web.dev.chat_fixture.title'),
    };
    const proposal: ChatProposal = {
      turn_id: 'dev-t4',
      reply_turn_id: 'dev-t4',
      kind: 'revision',
      summary: tr('web.dev.chat_fixture.proposal_summary'),
      applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-4' } },
      before: tr('web.dev.chat_fixture.proposal_before'),
      after: tr('web.dev.chat_fixture.proposal_after'),
      state: 'open',
      finding: null,
    };
    const turns: LocalChatTurn[] = [
      {
        turn_id: 'dev-t1',
        kind: 'message',
        author: 'operator',
        status: 'complete',
        format: 'plain',
        untrusted: false,
        model: null,
        text: tr('web.dev.chat_fixture.operator_turn'),
        steps: [],
        refs: [],
        at: '2026-11-27T09:10:00Z',
        reason: null,
        lines: [],
      },
      {
        turn_id: 'dev-t2',
        kind: 'message',
        author: 'planner',
        status: 'complete',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: tr('web.dev.chat_fixture.role_turn'),
        steps: [
          { key: 'chat.step.read', args: { target: 'src/RelayClient.ts' } },
          { key: 'chat.step.search', args: { target: 'TASK-4' } },
        ],
        refs: [
          { kind: 'task', id: 'TASK-4', subject: { kind: 'plan', id: 'fix-relay' } },
          { kind: 'file', id: 'src/RelayClient.ts:42', subject: { kind: 'plan', id: 'fix-relay' } },
        ],
        at: '2026-11-27T09:11:00Z',
        reason: null,
        lines: [],
      },
      {
        turn_id: 'dev-t3',
        kind: 'notice',
        author: 'planner',
        status: 'complete',
        format: 'plain',
        untrusted: false,
        model: null,
        text: '',
        steps: [],
        refs: [],
        at: '2026-11-27T09:12:00Z',
        reason: null,
        lines: [
          {
            key: 'chat.line.task_ended',
            args: { task_id: 'TASK-3', outcome: 'done' },
            refs: [],
            at: '2026-11-27T09:12:00Z',
          },
          {
            key: 'chat.line.decision_opened',
            args: { id: 'Q-009', blocks: 'plan' },
            refs: [{ kind: 'decision', id: 'Q-009', subject: { kind: 'plan', id: 'fix-relay' } }],
            at: '2026-11-27T09:13:00Z',
          },
          {
            key: 'chat.line.hold_opened',
            args: { reason: 'awaiting the operator' },
            refs: [{ kind: 'hold', id: 'fix-relay', subject: { kind: 'plan', id: 'fix-relay' } }],
            at: '2026-11-27T09:14:00Z',
          },
          {
            key: 'chat.line.version_changed',
            args: { version: 8, cause: 'chat' },
            refs: [{ kind: 'act', act: 'Pause', subject: { kind: 'plan', id: 'fix-relay' } }],
            at: '2026-11-27T09:15:00Z',
          },
          {
            key: 'chat.line.pr_opened',
            args: { number: 198 },
            refs: [],
            at: '2026-11-27T09:16:00Z',
          },
        ],
      },
      {
        turn_id: 'dev-t4',
        kind: 'message',
        author: 'planner',
        status: 'complete',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: tr('web.dev.chat_fixture.role_turn'),
        steps: [],
        refs: [],
        at: '2026-11-27T09:17:00Z',
        reason: null,
        lines: [],
      },
    ];
    const chat: ChatResource = {
      id: 'dev-chat-1',
      subject: { kind: 'plan', id: 'fix-relay' },
      role: { name: 'planner', model: 'sonnet' },
      scope: 'plan',
      state: 'chat.open',
      context: {
        knows: [
          { key: 'chat.knows.description', args: {} },
          { key: 'chat.knows.tasks', args: { count: 4 } },
        ],
        as_of: '2026-11-27T09:12:00Z',
      },
      proposal,
      turns,
      before: null,
    };
    return { subj, turns, chat, proposal };
  }

  /** The fixture in the language shown: every text of it comes from the catalogue. */
  const fixture = $derived(buildFixture($t));
  const subject = $derived(fixture.subj);
  const fixtureChat = $derived(fixture.chat);
  const fixtureProposal = $derived(fixture.proposal);

  const initialFixture = buildFixture(get(t));

  const inner = writable<ChatStoreState>({
    target: initialFixture.subj,
    archive: false,
    chat: initialFixture.chat,
    turns: initialFixture.turns,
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
    streamState: 'connected',
    hiddenReplies: 0,
  });

  // The chat reads a store, which is not the component's state: it is told of the new language.
  $effect(() => {
    const next = fixture;
    inner.update((s) => ({
      ...s,
      target: next.subj,
      chat: next.chat,
      turns: next.turns,
    }));
  });

  const fixtureStore: ChatStore = {
    subscribe: inner.subscribe,
    connect: async () => {},
    disconnect: () => {},
    retryStream: () => {},
    openNew: async () => fixtureChat,
    loadOlder: async () => {},
    loadToTurn: async () => true,
    setDraft: (draft) => inner.update((s) => ({ ...s, draft })),
    setVisible: () => {},
    send: async () => {},
    retryTurn: async () => {},
    editFailedTurn: () => {},
    stopReply: async () => {},
    acceptProposal: async () => {},
    rejectProposal: async () => {},
    end: async () => {},
  };

  const standaloneTurn: LocalChatTurn = {
    turn_id: 'dev-t-stopped',
    kind: 'message',
    author: 'planner',
    status: 'stopped',
    format: 'markdown',
    untrusted: false,
    model: 'sonnet',
    text: '',
    steps: [{ key: 'chat.step.read', args: { target: 'ChatTurn.svelte' } }],
    refs: [],
    at: '2026-11-27T09:13:00Z',
    reason: null,
    lines: [],
  };

  let changedSince: ChatProposal = $derived({
    ...fixtureProposal,
    turn_id: 'dev-cs',
    state: 'open',
    finding: { key: 'chat.finding.changed_since', args: { plan: 'fix-relay', version: 8 } },
  });
  let alreadyQueued: ChatProposal = $derived({
    ...fixtureProposal,
    turn_id: 'dev-aq',
    state: 'open',
    finding: { key: 'chat.finding.already_queued', args: { plan: 'fix-relay' } },
  });
  let lapsed: ChatProposal = $derived({ ...fixtureProposal, turn_id: 'dev-lp', state: 'lapsed' });
  let accepted: ChatProposal = $derived({
    ...fixtureProposal,
    turn_id: 'dev-ac',
    state: 'accepted',
  });
</script>

<div class="chat-fixture">
  <div class="chat-fixture__column">
    <Chat {subject} scope="plan" store={fixtureStore} />
  </div>
  <div class="chat-fixture__turn">
    <ChatTurn turn={standaloneTurn} scope="plan" subject={fixtureChat.subject} />
  </div>
  <div class="chat-fixture__proposal">
    <ProposalCard proposal={changedSince} subjectLabel="fix-relay" />
  </div>
  <div class="chat-fixture__proposal">
    <ProposalCard proposal={alreadyQueued} subjectLabel="fix-relay" />
  </div>
  <div class="chat-fixture__proposal">
    <ProposalCard proposal={lapsed} subjectLabel="fix-relay" />
  </div>
  <div class="chat-fixture__proposal">
    <ProposalCard proposal={accepted} subjectLabel="fix-relay" />
  </div>
  <div class="chat-fixture__proposal">
    <ChatStatusCard
      kind="decision"
      id="Q-007"
      state={$t('web.dev.chat_fixture.card_state')}
      href="/plans/fix-relay?open=decision:Q-007&chat=open"
    />
  </div>
  <div class="chat-fixture__markdown">
    <ChatMarkdown text={$t('web.dev.chat_fixture.markdown_sample')} />
  </div>
</div>

<style>
  .chat-fixture {
    display: grid;
    gap: var(--space-3);
  }

  .chat-fixture__column {
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    height: 420px;
    overflow: hidden;
  }

  .chat-fixture__turn,
  .chat-fixture__proposal,
  .chat-fixture__markdown {
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    padding: var(--space-2);
  }
</style>
