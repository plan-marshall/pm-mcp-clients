import fs from 'node:fs';
import path from 'node:path';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { get } from 'svelte/store';
import { apiClient, type EventStreamState } from '../api/client';
import { ClientError } from '../api/errors';
import { createClientTurnId } from './client';
import { CHAT_SCOPE_KINDS, CHAT_STATUSES, CHAT_SUBJECT_KINDS } from './types';
import {
  chatRoutesFor,
  createChatStore,
  hrefForTurnRef,
  isMissingChatError,
  parseSafeWebUrl,
  formatExternalLabel,
  rejectChatProposal,
  storageKeyForDraft,
  tokenizeMarkdown,
  translateChatMessage,
  type ChatResource,
  type ChatTarget,
  type ChatTurn,
} from './index';
import { currentLocale, messagesStore, t } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

function makeChat(overrides: Partial<ChatResource> = {}): ChatResource {
  return {
    id: 'chat-1',
    subject: { kind: 'plan', id: 'fix-relay' },
    role: { name: 'planner', model: 'sonnet' },
    scope: 'plan',
    state: 'chat.open',
    context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
    proposal: null,
    turns: [],
    before: null,
    ...overrides,
  };
}

describe('chat store and follow lifecycle', () => {
  const planTarget: ChatTarget = { kind: 'plan', id: 'fix-relay' };

  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('opens the subject event stream before reading chat, buffers connect-window events without reverting completed turns, and applies post-settle deltas in order', async () => {
    const order: string[] = [];
    let emitEvent: (event: string, data: unknown) => void = () => {};
    let resolveRead!: (value: ChatResource) => void;

    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((path, onEvent) => {
      order.push(`stream:${path}`);
      emitEvent = onEvent;
      return () => order.push('unsubscribe');
    });
    vi.spyOn(apiClient, 'request').mockImplementation((method, path) => {
      order.push(`${method}:${path}`);
      return new Promise<ChatResource>((resolve) => {
        resolveRead = resolve;
      }) as Promise<never>;
    });

    const store = createChatStore(planTarget);
    const pendingConnect = store.connect();

    // Stream opens strictly before GET .../chat is dispatched.
    expect(order[0]).toBe('stream:/api/v1/plans/fix-relay/events');
    expect(order[1]).toBe('GET:/api/v1/plans/fix-relay/chat');

    // Event for an already-completed snapshot turn stays ignored; a live turn missed by snapshot is buffered and applied.
    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-done',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      model: 'sonnet',
      context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
      text: null,
    });
    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-buffered',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      model: 'sonnet',
      context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
      text: null,
    });
    emitEvent('chat.turn.delta', { chat_id: 'chat-1', turn_id: 't-buffered', text: 'Buffered!' });

    resolveRead(
      makeChat({
        turns: [
          {
            turn_id: 't-done',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Already in snapshot',
            steps: [],
            refs: [],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await pendingConnect;
    expect(get(store).turns.find((t) => t.turn_id === 't-done')?.status).toBe('complete');
    expect(get(store).turns.find((t) => t.turn_id === 't-done')?.text).toBe('Already in snapshot');
    expect(get(store).turns.find((t) => t.turn_id === 't-buffered')?.text).toBe('Buffered!');

    // Post-settle events for another chat are ignored.
    emitEvent('chat.turn.started', {
      chat_id: 'chat-other',
      turn_id: 't-other',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      model: 'sonnet',
      context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
      text: null,
    });
    expect(get(store).turns.some((t) => t.turn_id === 't-other')).toBe(false);

    // Post-settle deltas append in order.
    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-reply',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      model: 'sonnet',
      context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
      text: null,
    });
    emitEvent('chat.turn.progress', {
      chat_id: 'chat-1',
      turn_id: 't-reply',
      step: { key: 'chat.step.reading', args: {} },
    });
    emitEvent('chat.turn.delta', { chat_id: 'chat-1', turn_id: 't-reply', text: 'First ' });
    emitEvent('chat.turn.delta', { chat_id: 'chat-1', turn_id: 't-reply', text: 'second.' });

    const reply = get(store).turns.find((t) => t.turn_id === 't-reply');
    expect(reply?.text).toBe('First second.');
    expect(reply?.steps).toEqual([{ key: 'chat.step.reading', args: {} }]);
    expect(reply?.status).toBe('streaming');

    emitEvent('chat.turn.completed', {
      chat_id: 'chat-1',
      turn_id: 't-reply',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'First second.',
      refs: [],
      reason: null,
      lines: [],
    });
    expect(get(store).turns.find((t) => t.turn_id === 't-reply')?.status).toBe('complete');
    store.disconnect();
    expect(order).toContain('unsubscribe');
  });

  it('re-reads the chat when the stream emits reset', async () => {
    let emitEvent: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emitEvent = onEvent;
      return () => {};
    });
    const req = vi
      .spyOn(apiClient, 'request')
      .mockResolvedValueOnce(makeChat({ turns: [] }))
      .mockResolvedValueOnce(
        makeChat({
          turns: [
            {
              turn_id: 't-after-reset',
              kind: 'message',
              author: 'planner',
              status: 'complete',
              format: 'markdown',
              untrusted: false,
              model: 'sonnet',
              text: 'Recovered after reset.',
              steps: [],
              refs: [],
              at: '2026-11-27T10:01:00Z',
              reason: null,
              lines: [],
            },
          ],
        }),
      );

    const store = createChatStore(planTarget);
    await store.connect();
    expect(get(store).turns).toHaveLength(0);

    emitEvent('reset', {});

    await vi.waitFor(() => {
      expect(req).toHaveBeenCalledTimes(2);
      expect(get(store).turns[0]?.text).toBe('Recovered after reset.');
    });
  });

  it('opens an unseeded chat before sending the first turn', async () => {
    const calls: string[] = [];
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      calls.push(`${method}:${path}`);
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
        throw Object.assign(new Error('target_not_found'), { status: 404 });
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat') {
        return makeChat({ id: 'chat-new' });
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/turns') {
        return { turn_id: 't-1' };
      }
      throw new Error(`Unexpected ${method} ${path}`);
    });

    const store = createChatStore(planTarget);
    await store.send('Start from scratch');

    expect(calls).toEqual([
      'POST:/api/v1/plans/fix-relay/chat',
      'POST:/api/v1/plans/fix-relay/chat/turns',
    ]);
  });

  it('keeps the draft on failure and sends the same client_turn_id on retry until 202 clears it', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const sentPayloads: Array<{ text: string; client_turn_id: string }> = [];
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path, body) => {
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
        return makeChat();
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/turns') {
        const payload = body as { text: string; client_turn_id: string };
        sentPayloads.push(payload);
        if (sentPayloads.length === 1) {
          throw new ClientError('network_offline');
        }
        return { turn_id: 't-server-1' };
      }
      throw new Error(`Unexpected ${method} ${path}`);
    });

    const store = createChatStore(planTarget);
    await store.connect();
    store.setDraft('Keep this draft safe');

    await store.send();

    const failedState = get(store);
    expect(failedState.draft).toBe('Keep this draft safe');
    expect(localStorage.getItem('pm_chat_draft:plan:fix-relay')).toContain('Keep this draft safe');
    const failedTurn = failedState.turns.find((t) => t.delivery === 'not_sent');
    expect(failedTurn).toBeTruthy();
    expect(failedTurn?.client_turn_id).toBeTruthy();

    await store.retryTurn(failedTurn!.client_turn_id!);

    expect(sentPayloads).toHaveLength(2);
    expect(sentPayloads[1].client_turn_id).toBe(sentPayloads[0].client_turn_id);
    expect(get(store).draft).toBe('');
    expect(localStorage.getItem('pm_chat_draft:plan:fix-relay')).toBeNull();
    expect(
      get(store).turns.some((t) => t.turn_id === 't-server-1' && t.delivery === 'accepted'),
    ).toBe(true);
  });

  describe('Send after a failed send', () => {
    const turnsPath = '/api/v1/plans/fix-relay/chat/turns';

    function mockFirstPostFails(): Array<{ text: string; client_turn_id: string }> {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const sentPayloads: Array<{ text: string; client_turn_id: string }> = [];
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path, body) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          sentPayloads.push(body as { text: string; client_turn_id: string });
          if (sentPayloads.length === 1) {
            throw new ClientError('network_offline');
          }
          return { turn_id: 't-server-1' };
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });
      return sentPayloads;
    }

    it('posts the first client_turn_id and leaves one operator turn when the unchanged draft is sent', async () => {
      const sentPayloads = mockFirstPostFails();
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep this draft safe');
      await store.send();
      expect(get(store).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);

      await store.send();

      expect(sentPayloads).toHaveLength(2);
      expect(sentPayloads[1].client_turn_id).toBe(sentPayloads[0].client_turn_id);
      expect(sentPayloads[1].text).toBe('Keep this draft safe');
      const operatorTurns = get(store).turns.filter((turn) => turn.author === 'operator');
      expect(operatorTurns).toHaveLength(1);
      expect(operatorTurns[0].delivery).toBe('accepted');
      expect(get(store).draft).toBe('');
    });

    it('removes the Not-sent turn and posts a new client_turn_id when an edited draft is sent', async () => {
      const sentPayloads = mockFirstPostFails();
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep this draft safe');
      await store.send();
      expect(get(store).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);

      store.setDraft('Edited before sending again');
      await store.send();

      expect(sentPayloads).toHaveLength(2);
      expect(sentPayloads[1].client_turn_id).not.toBe(sentPayloads[0].client_turn_id);
      expect(sentPayloads[1].text).toBe('Edited before sending again');
      const operatorTurns = get(store).turns.filter((turn) => turn.author === 'operator');
      expect(operatorTurns).toHaveLength(1);
      expect(operatorTurns[0].text).toBe('Edited before sending again');
      expect(get(store).turns.some((turn) => turn.delivery === 'not_sent')).toBe(false);
    });

    it('keeps another Not-sent turn when a historical text is sent again', async () => {
      const sentPayloads = mockFirstPostFails();
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep this draft safe');
      await store.send();
      expect(get(store).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);

      await store.send('A historical reply sent again');

      expect(sentPayloads).toHaveLength(2);
      expect(sentPayloads[1].client_turn_id).not.toBe(sentPayloads[0].client_turn_id);
      expect(sentPayloads[1].text).toBe('A historical reply sent again');
      const operatorTurns = get(store).turns.filter((turn) => turn.author === 'operator');
      expect(operatorTurns).toHaveLength(2);
      expect(operatorTurns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);
      expect(get(store).draft).toBe('Keep this draft safe');
    });

    it('keeps one Not-sent turn with its text when Try again on an ended chat fails again', async () => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const calls: string[] = [];
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        calls.push(`${method}:${path}`);
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          throw new ClientError('network_offline');
        }
        if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/end') {
          return makeChat({ state: 'chat.end' });
        }
        if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat({ id: 'chat-2' });
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Do not lose me');
      await store.send();
      await store.end();
      expect(get(store).chat?.state).toBe('chat.end');
      const failedTurn = get(store).turns.find((turn) => turn.delivery === 'not_sent');
      expect(failedTurn).toBeTruthy();

      await store.retryTurn(failedTurn!.client_turn_id!);

      expect(calls).toContain('POST:/api/v1/plans/fix-relay/chat');
      expect(get(store).chat?.id).toBe('chat-2');
      const turns = get(store).turns;
      expect(turns).toHaveLength(1);
      expect(turns[0].delivery).toBe('not_sent');
      expect(turns[0].text).toBe('Do not lose me');
      expect(turns[0].client_turn_id).toBe(failedTurn!.client_turn_id);
      expect(get(store).draft).toBe('Do not lose me');
    });

    it('posts nothing and leaves the turn unchanged when Try again names an accepted turn', async () => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const acceptedTurn = {
        turn_id: 't-op',
        client_turn_id: 'ct-op',
        delivery: 'accepted' as const,
        kind: 'message' as const,
        author: 'operator',
        status: 'complete' as const,
        format: 'plain' as const,
        untrusted: false,
        model: null,
        text: 'Delivered once',
        steps: [],
        refs: [],
        at: '2026-11-27T10:00:00Z',
        reason: null,
        lines: [],
      };
      const request = vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat({ turns: [acceptedTurn] });
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      const before = get(store).turns;

      await store.retryTurn('ct-op');

      expect(request.mock.calls.filter(([method]) => method === 'POST')).toHaveLength(0);
      expect(get(store).turns).toEqual(before);
      expect(get(store).turns[0]?.delivery).toBe('accepted');
    });

    it('starts no second POST while a send is in flight and keeps sending true until it ends', async () => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      const sent: string[] = [];
      let resolveSecond!: (value: { turn_id: string }) => void;
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path, body) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          const payload = body as { text: string; client_turn_id: string };
          sent.push(payload.client_turn_id);
          if (sent.length === 1) throw new ClientError('network_offline');
          if (sent.length === 2) {
            return new Promise<{ turn_id: string }>((resolve) => {
              resolveSecond = resolve;
            });
          }
          throw new ClientError('network_offline');
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('First attempt');
      await store.send();
      const failed = get(store).turns.find((turn) => turn.delivery === 'not_sent');
      expect(failed?.client_turn_id).toBeTruthy();

      const secondSend = store.send('Second attempt');
      await vi.waitFor(() => expect(get(store).sending).toBe(true));

      await store.retryTurn(failed!.client_turn_id!);

      expect(sent).toHaveLength(2);
      expect(get(store).sending).toBe(true);

      resolveSecond({ turn_id: 't-second' });
      await secondSend;
      expect(get(store).sending).toBe(false);
    });

    it('restores a Not-sent turn and its id after a reload so the unchanged draft sends once', async () => {
      const sentPayloads = mockFirstPostFails();
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep this draft safe');
      await store.send();
      const failed = get(store).turns.find((turn) => turn.delivery === 'not_sent');
      const clientTurnId = failed!.client_turn_id;
      expect(clientTurnId).toBeTruthy();

      const reloaded = createChatStore(planTarget);
      await reloaded.connect();

      const restored = get(reloaded).turns.filter((turn) => turn.delivery === 'not_sent');
      expect(restored).toHaveLength(1);
      expect(restored[0].text).toBe('Keep this draft safe');
      expect(get(reloaded).draft).toBe('Keep this draft safe');

      await reloaded.send();

      expect(sentPayloads).toHaveLength(2);
      expect(sentPayloads[1].client_turn_id).toBe(clientTurnId);
    });

    it('does not move a stored Not-sent turn into a replacement chat when the operator typed first', async () => {
      localStorage.setItem(
        storageKeyForDraft(planTarget),
        JSON.stringify({ chatId: 'chat-old', text: 'Old text', clientTurnId: 'ct-old' }),
      );
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ id: 'chat-2' }));

      const store = createChatStore(planTarget);
      store.setDraft('Typed before the read');
      await store.connect();

      expect(get(store).turns).toHaveLength(0);
      expect(get(store).draft).toBe('Typed before the read');
    });

    it('keeps the Not-sent id when the draft returns to its text', async () => {
      const sentPayloads = mockFirstPostFails();
      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep this draft safe');
      await store.send();
      const failed = get(store).turns.find((turn) => turn.delivery === 'not_sent');
      const clientTurnId = failed!.client_turn_id;

      store.setDraft('Keep this draft safety');
      store.setDraft('Keep this draft safe');

      const raw = localStorage.getItem(storageKeyForDraft(planTarget));
      expect(JSON.parse(raw!) as { clientTurnId?: string }).toMatchObject({ clientTurnId });

      const reloaded = createChatStore(planTarget);
      await reloaded.connect();
      expect(get(reloaded).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);
      await reloaded.send();
      expect(sentPayloads).toHaveLength(2);
      expect(sentPayloads[1].client_turn_id).toBe(clientTurnId);
    });

    it('keeps the restored turn id when the composer is edited before the first read', async () => {
      localStorage.setItem(
        storageKeyForDraft(planTarget),
        JSON.stringify({ chatId: 'chat-1', text: 'X', clientTurnId: 'ct-1' }),
      );
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat());

      const store = createChatStore(planTarget);
      store.setDraft('X');
      await store.connect();

      expect(get(store).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);
      const raw = JSON.parse(localStorage.getItem(storageKeyForDraft(planTarget))!) as {
        chatId?: string;
        clientTurnId?: string;
      };
      expect(raw).toMatchObject({ chatId: 'chat-1', clientTurnId: 'ct-1' });

      const reloaded = createChatStore(planTarget);
      await reloaded.connect();
      expect(get(reloaded).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);
    });

    it('does not persist the id of a turn still sending when the draft returns to its text', async () => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      let resolveSend!: (value: { turn_id: string }) => void;
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          return new Promise<{ turn_id: string }>((resolve) => {
            resolveSend = resolve;
          });
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Sent once');
      const sending = store.send();
      await vi.waitFor(() => expect(resolveSend).toBeTypeOf('function'));

      store.setDraft('Sent twice');
      store.setDraft('Sent once');
      resolveSend({ turn_id: 't-sent-once' });
      await sending;

      const raw = localStorage.getItem(storageKeyForDraft(planTarget)) ?? '';
      expect(raw).not.toContain('clientTurnId');
      const reloaded = createChatStore(planTarget);
      await reloaded.connect();
      expect(get(reloaded).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(0);
    });

    it('keeps a Not-sent turn and the draft when a reset brings a snapshot of another chat', async () => {
      let emitEvent: (event: string, data: unknown) => void = () => {};
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
        emitEvent = onEvent;
        return () => {};
      });
      const reads: ChatResource[] = [makeChat(), makeChat({ id: 'chat-2' })];
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return reads.shift() ?? makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          throw new ClientError('network_offline');
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep me');
      await store.send();
      const failed = get(store).turns.find((turn) => turn.delivery === 'not_sent');
      expect(failed?.client_turn_id).toBeTruthy();
      expect(get(store).turns.filter((turn) => turn.delivery === 'not_sent')).toHaveLength(1);

      emitEvent('reset', {});

      await vi.waitFor(() => expect(get(store).chat?.id).toBe('chat-2'));
      const notSent = get(store).turns.filter((turn) => turn.delivery === 'not_sent');
      expect(notSent).toHaveLength(1);
      expect(notSent[0].text).toBe('Keep me');
      expect(notSent[0].client_turn_id).toBe(failed!.client_turn_id);
      expect(get(store).draft).toBe('Keep me');
    });

    it('ends a send that fails after a reset to another chat as one Not-sent turn and restores the draft', async () => {
      let emitEvent: (event: string, data: unknown) => void = () => {};
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
        emitEvent = onEvent;
        return () => {};
      });
      const reads: ChatResource[] = [makeChat(), makeChat({ id: 'chat-2' })];
      let rejectSend!: (error: Error) => void;
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return reads.shift() ?? makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          return new Promise<{ turn_id: string }>((_resolve, reject) => {
            rejectSend = reject;
          });
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Keep me');
      const sending = store.send();
      await vi.waitFor(() => expect(rejectSend).toBeTypeOf('function'));
      const inFlight = get(store).turns.find((turn) => turn.delivery === 'sending');
      expect(inFlight?.client_turn_id).toBeTruthy();

      emitEvent('reset', {});
      await vi.waitFor(() => expect(get(store).chat?.id).toBe('chat-2'));

      rejectSend(new ClientError('network_offline'));
      await sending;

      const notSent = get(store).turns.filter((turn) => turn.delivery === 'not_sent');
      expect(notSent).toHaveLength(1);
      expect(notSent[0].text).toBe('Keep me');
      expect(notSent[0].client_turn_id).toBe(inFlight!.client_turn_id);
      expect(get(store).draft).toBe('Keep me');
      expect(localStorage.getItem(storageKeyForDraft(planTarget))).toContain('Keep me');
    });

    it('does not show a send accepted after a chat change in the new chat', async () => {
      let emitEvent: (event: string, data: unknown) => void = () => {};
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
        emitEvent = onEvent;
        return () => {};
      });
      const reads: ChatResource[] = [makeChat(), makeChat({ id: 'chat-2' })];
      let resolveSend!: (value: { turn_id: string }) => void;
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
          return reads.shift() ?? makeChat();
        }
        if (method === 'POST' && path === turnsPath) {
          return new Promise<{ turn_id: string }>((resolve) => {
            resolveSend = resolve;
          });
        }
        throw new Error(`Unexpected ${method} ${path}`);
      });

      const store = createChatStore(planTarget);
      await store.connect();
      store.setDraft('Sent before the change');
      const sending = store.send();
      await vi.waitFor(() => expect(resolveSend).toBeTypeOf('function'));
      const clientTurnId = get(store).turns.find((turn) => turn.delivery === 'sending')?.client_turn_id;

      emitEvent('reset', {});
      await vi.waitFor(() => expect(get(store).chat?.id).toBe('chat-2'));

      resolveSend({ turn_id: 't-accepted-elsewhere' });
      await sending;

      const turns = get(store).turns;
      expect(turns.some((turn) => turn.client_turn_id === clientTurnId)).toBe(false);
      expect(turns.some((turn) => turn.turn_id === 't-accepted-elsewhere')).toBe(false);
    });
  });

  it('stops, ends, answers proposals, and loads older pages before a turn without duplicates', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockImplementation(async (method, path, body) => {
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
        return makeChat({
          before: 't-2',
          turns: [
            {
              turn_id: 't-2',
              kind: 'message',
              author: 'operator',
              status: 'complete',
              format: 'plain',
              untrusted: false,
              model: null,
              text: 'Newer turn',
              steps: [],
              refs: [],
              at: '2026-11-27T10:02:00Z',
              reason: null,
              lines: [],
            },
          ],
          proposal: {
            turn_id: 't-prop',
            reply_turn_id: 't-2',
            kind: 'revision',
            summary: 'Update step 2',
            applies: null,
            before: 'old',
            after: 'new',
            state: 'open',
            finding: null,
          },
        });
      }
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat?before=t-2') {
        return makeChat({
          before: null,
          turns: [
            {
              turn_id: 't-1',
              kind: 'message',
              author: 'operator',
              status: 'complete',
              format: 'plain',
              untrusted: false,
              model: null,
              text: 'Older turn',
              steps: [],
              refs: [],
              at: '2026-11-27T10:01:00Z',
              reason: null,
              lines: [],
            },
          ],
        });
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/turns/t-2/stop') {
        return makeChat();
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/proposal/accept') {
        expect(body).toEqual({ turn_id: 't-prop' });
        return makeChat({ proposal: null });
      }
      if (method === 'POST' && path === '/api/v1/plans/fix-relay/chat/end') {
        return makeChat({ state: 'chat.end' });
      }
      throw new Error(`Unexpected ${method} ${path}`);
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.loadOlder();
    expect(get(store).turns.map((t) => t.turn_id)).toEqual(['t-1', 't-2']);

    await store.stopReply('t-2');
    await store.acceptProposal('t-prop');
    await store.end();

    expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat/turns/t-2/stop', {});
    expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat/proposal/accept', {
      turn_id: 't-prop',
    });
    expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat/end', {});
    expect(get(store).chat?.state).toBe('chat.end');
  });

  it('puts an already-queued refusal under the proposal, as the runtime sends it', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        return { instance_version: 1, queued_revision: { chat_id: 'c', turn_id: 't' } };
      }
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number; detail?: string };
        error.status = 409;
        error.detail = 'chat.finding.already_queued';
        throw error;
      }
      return makeChat({ proposal });
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.acceptProposal('t-prop');

    expect(get(store).chat?.proposal?.state).toBe('open');
    expect(get(store).chat?.proposal?.finding).toEqual({
      key: 'chat.finding.already_queued',
      args: { plan: 'fix-relay' },
    });
    expect(get(store).error).toBeNull();
  });

  it('records the act on a 409 accept refusal that carries no finding key', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    vi.spyOn(apiClient, 'request').mockImplementation(async (_method, path) => {
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number };
        error.status = 409;
        throw error;
      }
      return makeChat({ proposal });
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.acceptProposal('t-prop');

    expect(get(store).failure).toEqual({ act: 'accept', finding: null });
  });

  it('puts a changed-since refusal under the proposal with the plan’s version', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        return { instance_version: 8 };
      }
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number; detail?: string };
        error.status = 409;
        error.detail = 'chat.finding.changed_since';
        throw error;
      }
      return makeChat({ proposal });
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.acceptProposal('t-prop');

    expect(get(store).chat?.proposal?.finding?.key).toBe('chat.finding.changed_since');
    expect(get(store).chat?.proposal?.finding?.args).toEqual({ plan: 'fix-relay', version: 8 });
  });

  it('names the plan, not the decision, in a decision chat’s changed-since refusal', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/p-1/process') {
        return { instance_version: 8 };
      }
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number; detail?: string };
        error.status = 409;
        error.detail = 'chat.finding.changed_since';
        throw error;
      }
      return makeChat({ subject: { kind: 'decision', id: 'Q-007' }, proposal });
    });

    const store = createChatStore({
      kind: 'decision',
      id: 'Q-007',
      scope: { kind: 'plan', id: 'p-1' },
    });
    await store.connect();
    await store.acceptProposal('t-prop');

    expect(get(store).chat?.proposal?.finding?.args).toEqual({ plan: 'p-1', version: 8 });
  });

  it.each([
    [1, null],
    [2, 'chat.finding.changed_since'],
  ])(
    'resolves an already-queued proposal when its revision clears (plan version %i)',
    async (clearedVersion, expectedKey) => {
      let onEvent: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
        onEvent = callback;
        return () => {};
      });
      let versionReads = 0;
      const proposal = {
        turn_id: 't-prop',
        reply_turn_id: 't-1',
        kind: 'revision' as const,
        summary: 'A revision',
        applies: null,
        before: null,
        after: null,
        state: 'open' as const,
        finding: null,
      };
      vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
        if (path === '/api/v1/plans/fix-relay/process') {
          versionReads += 1;
          // The accept's base read and the post-install reconcile still see the other revision
          // queued; the reads after the clearance event see the cleared plan.
          if (versionReads <= 2) {
            return { instance_version: 1, queued_revision: { chat_id: 'c', turn_id: 't' } };
          }
          return { instance_version: clearedVersion };
        }
        if (path.endsWith('/proposal/accept')) {
          const error = new Error('conflict') as Error & { status?: number; detail?: string };
          error.status = 409;
          error.detail = 'chat.finding.already_queued';
          throw error;
        }
        return makeChat({ proposal });
      });

      const store = createChatStore(planTarget);
      await store.connect();
      await store.acceptProposal('t-prop');
      expect(get(store).chat?.proposal?.finding?.key).toBe('chat.finding.already_queued');

      onEvent?.('plan.revision_queued', { plan_id: 'fix-relay', queued_revision: null });

      await vi.waitFor(() => {
        expect(get(store).chat?.proposal?.finding?.key ?? null).toBe(expectedKey);
        expect(get(store).failure?.finding?.key ?? null).toBe(expectedKey);
      });
    },
  );

  it('keeps an act failure that lands while a snapshot read is in flight', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    let reads = 0;
    let resolveReset!: (resource: ChatResource) => void;
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        return { instance_version: 1 };
      }
      if (path.endsWith('/proposal/accept')) {
        throw new Error('network_offline');
      }
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
        reads += 1;
        if (reads === 1) {
          return makeChat({ proposal });
        }
        return new Promise<ChatResource>((resolve) => {
          resolveReset = resolve;
        });
      }
      throw new Error(`Unexpected ${method} ${path}`);
    });

    const store = createChatStore(planTarget);
    await store.connect();
    onEvent?.('reset', {});
    await vi.waitFor(() => expect(resolveReset).toBeTypeOf('function'));

    await store.acceptProposal('t-prop');
    expect(get(store).failure?.act).toBe('accept');

    resolveReset(
      makeChat({
        proposal,
        turns: [
          {
            turn_id: 't-after-reset',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: 'sonnet',
            text: 'After the reset',
            steps: [],
            refs: [],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await vi.waitFor(() =>
      expect(get(store).turns.some((turn) => turn.turn_id === 't-after-reset')).toBe(true),
    );
    expect(get(store).failure?.act).toBe('accept');
  });

  it('does not clear a Reject failure when a queued clearance resolves', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    let resolveClearance!: (value: { instance_version: number }) => void;
    let versionReads = 0;
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        versionReads += 1;
        if (versionReads <= 2) {
          return { instance_version: 1, queued_revision: { chat_id: 'c', turn_id: 't' } };
        }
        return new Promise<{ instance_version: number }>((resolve) => {
          resolveClearance = resolve;
        });
      }
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number; detail?: string };
        error.status = 409;
        error.detail = 'chat.finding.already_queued';
        throw error;
      }
      if (path.endsWith('/proposal/reject')) {
        throw new Error('network_offline');
      }
      return makeChat({ proposal });
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.acceptProposal('t-prop');
    expect(get(store).failure?.act).toBe('accept');

    onEvent?.('plan.revision_queued', { plan_id: 'fix-relay', queued_revision: null });
    await vi.waitFor(() => expect(resolveClearance).toBeTypeOf('function'));
    await store.rejectProposal('t-prop');
    expect(get(store).failure?.act).toBe('reject');

    resolveClearance({ instance_version: 1 });
    await vi.waitFor(() => expect(get(store).chat?.proposal?.finding ?? null).toBeNull());
    expect(get(store).failure?.act).toBe('reject');
  });

  it('keeps a queued-clearance failure through a snapshot that started earlier', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    let resolveClearance!: (value: { instance_version: number }) => void;
    let resolveReset!: (resource: ChatResource) => void;
    let versionReads = 0;
    let reads = 0;
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        versionReads += 1;
        if (versionReads <= 2) {
          return { instance_version: 1, queued_revision: { chat_id: 'c', turn_id: 't' } };
        }
        return new Promise<{ instance_version: number }>((resolve) => {
          resolveClearance = resolve;
        });
      }
      if (path.endsWith('/proposal/accept')) {
        const error = new Error('conflict') as Error & { status?: number; detail?: string };
        error.status = 409;
        error.detail = 'chat.finding.already_queued';
        throw error;
      }
      if (method === 'GET' && path === '/api/v1/plans/fix-relay/chat') {
        reads += 1;
        if (reads === 1) {
          return makeChat({ proposal });
        }
        return new Promise<ChatResource>((resolve) => {
          resolveReset = resolve;
        });
      }
      return makeChat({ proposal });
    });

    const store = createChatStore(planTarget);
    await store.connect();
    await store.acceptProposal('t-prop');
    expect(get(store).failure?.finding?.key).toBe('chat.finding.already_queued');

    onEvent?.('reset', {});
    await vi.waitFor(() => expect(resolveReset).toBeTypeOf('function'));
    onEvent?.('plan.revision_queued', { plan_id: 'fix-relay', queued_revision: null });
    await vi.waitFor(() => expect(resolveClearance).toBeTypeOf('function'));

    resolveClearance({ instance_version: 2 });
    await vi.waitFor(() =>
      expect(get(store).failure?.finding?.key).toBe('chat.finding.changed_since'),
    );

    resolveReset(
      makeChat({
        proposal: {
          ...proposal,
          finding: {
            key: 'chat.finding.changed_since',
            args: { plan: 'fix-relay', version: 2 },
          },
        },
        turns: [
          {
            turn_id: 't-after-reset',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: 'sonnet',
            text: 'After the reset',
            steps: [],
            refs: [],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await vi.waitFor(() =>
      expect(get(store).turns.some((turn) => turn.turn_id === 't-after-reset')).toBe(true),
    );
    expect(get(store).failure?.finding?.key).toBe('chat.finding.changed_since');
  });

  it('lapses an open proposal when the runtime announces it lapsed', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    const proposal = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision' as const,
      summary: 'A revision',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };
    vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ proposal }));

    const store = createChatStore(planTarget);
    await store.connect();

    onEvent?.('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision',
      state: 'lapsed',
    });

    await vi.waitFor(() => expect(get(store).chat?.proposal?.state).toBe('lapsed'));
  });

  describe('the entry an accepted follow-up opened', () => {
    const followUp = {
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'follow_up' as const,
      summary: 'Codeberg issues, second pass',
      applies: null,
      before: null,
      after: 'Read the Codeberg issues the first pass left open.',
      state: 'open' as const,
      finding: null,
    };

    /**
     * @returns the store connected to a chat whose follow-up waits, and the stream's own emitter
     */
    async function connectWithFollowUp(): Promise<{
      store: ReturnType<typeof createChatStore>;
      emit: (event: string, data: unknown) => void;
    }> {
      let onEvent: ((event: string, data: unknown) => void) | undefined;
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
        onEvent = callback;
        return () => {};
      });
      vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ proposal: followUp }));
      const store = createChatStore(planTarget);
      await store.connect();
      return { store, emit: (event, data) => onEvent?.(event, data) };
    }

    it('carries the entry_id of the chat.proposal payload into the proposal', async () => {
      const { store, emit } = await connectWithFollowUp();

      emit('chat.proposal', {
        chat_id: 'chat-1',
        turn_id: 't-prop',
        reply_turn_id: 't-1',
        kind: 'follow_up',
        state: 'applied',
        entry_id: 'codeberg-issues-2',
      });

      await vi.waitFor(() => expect(get(store).chat?.proposal?.state).toBe('applied'));
      expect(get(store).chat?.proposal?.entry_id).toBe('codeberg-issues-2');
    });

    it('names no entry when the chat.proposal payload carries none', async () => {
      const { store, emit } = await connectWithFollowUp();

      emit('chat.proposal', {
        chat_id: 'chat-1',
        turn_id: 't-prop',
        reply_turn_id: 't-1',
        kind: 'follow_up',
        state: 'applied',
      });

      await vi.waitFor(() => expect(get(store).chat?.proposal?.state).toBe('applied'));
      expect(get(store).chat?.proposal?.entry_id).toBeNull();
    });

    it('keeps the entry_id the accept answered with, as the record carries it', async () => {
      const { store } = await connectWithFollowUp();
      vi.spyOn(apiClient, 'request').mockResolvedValue(
        makeChat({
          proposal: { ...followUp, state: 'applied', entry_id: 'codeberg-issues-2' },
        }),
      );

      await store.acceptProposal('t-prop');

      expect(get(store).chat?.proposal).toMatchObject({
        state: 'applied',
        entry_id: 'codeberg-issues-2',
      });
    });
  });

  it('pages back through ?before= cursors on loadToTurn and stops cleanly when absent', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation(async (_method, path) => {
      if (path === '/api/v1/plans/fix-relay/chat') {
        return makeChat({
          before: 't-page2',
          turns: [
            {
              turn_id: 't-newest',
              kind: 'message',
              author: 'operator',
              status: 'complete',
              format: 'plain',
              untrusted: false,
              model: null,
              text: 'Newest',
              steps: [],
              refs: [],
              at: '2026-11-27T10:03:00Z',
              reason: null,
              lines: [],
            },
          ],
        });
      }
      if (path === '/api/v1/plans/fix-relay/chat?before=t-page2') {
        return makeChat({
          before: 't-page1',
          turns: [
            {
              turn_id: 't-target',
              kind: 'message',
              author: 'planner',
              status: 'complete',
              format: 'markdown',
              untrusted: false,
              model: 'sonnet',
              text: 'Target turn',
              steps: [],
              refs: [],
              at: '2026-11-27T10:01:00Z',
              reason: null,
              lines: [],
            },
          ],
        });
      }
      return makeChat({ before: null, turns: [] });
    });

    const store = createChatStore(planTarget);
    await store.connect({ turnId: 't-target' });
    expect(get(store).turns.map((turn) => turn.turn_id)).toEqual(['t-target', 't-newest']);

    const foundMissing = await store.loadToTurn('t-does-not-exist');
    expect(foundMissing).toBe(false);
  });

  it('preserves named parameters for chat.knows.* and chat.applies.* keys', () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    const translate = get(t);

    expect(
      translateChatMessage(
        (key, params) => {
          if (key === 'control.chat.knows.item') {
            return `${params?.item}:${params?.count}`;
          }
          return translate(key, params);
        },
        { key: 'chat.knows.tasks', args: { count: 7 } },
      ),
    ).toBe('tasks:7');

    expect(
      translateChatMessage(
        (key, params) => {
          if (key === 'control.chat.revision_queued') {
            return `${params?.applies}:${params?.task_id}`;
          }
          return translate(key, params);
        },
        { key: 'chat.applies.after_task', args: { task_id: 'TASK-4' } },
      ),
    ).toBe('after_task:TASK-4');

    expect(
      translateChatMessage(translate, { key: 'chat.reason.lost', args: { reason: 'timeout' } }),
    ).toContain('The reply was lost');
    expect(
      translateChatMessage(translate, {
        key: 'chat.finding.changed_since',
        args: { plan: 'fix-relay', version: 4 },
      }),
    ).toContain('fix-relay changed since');
    expect(
      translateChatMessage(translate, {
        key: 'chat.line.decision_answered',
        args: { id: 'Q-1', channel: 'web' },
      }),
    ).toBe('Q-1 answered in the web app');
    expect(
      translateChatMessage((key, params) => `${key}:${String(params?.flag)}`, {
        key: 'custom.raw',
        args: { flag: true },
      }),
    ).toBe('custom.raw:true');
  });

  it('resolves routes and draft storage keys for every ChatTarget scope', () => {
    expect(chatRoutesFor({ kind: 'epic', id: 'ui-imp' }).streamPath).toBe(
      '/api/v1/epics/ui-imp/events',
    );
    expect(chatRoutesFor({ kind: 'entry', id: 'ent-1' }).chatPath).toBe(
      '/api/v1/entries/ent-1/chat',
    );
    expect(
      chatRoutesFor({ kind: 'decision', id: 'Q-1', scope: { kind: 'plan', id: 'p1' } }).chatPath,
    ).toBe('/api/v1/plans/p1/decisions/Q-1/chat');
    expect(
      chatRoutesFor({ kind: 'decision', id: 'Q-1', scope: { kind: 'epic', id: 'e1' } }).chatPath,
    ).toBe('/api/v1/epics/e1/decisions/Q-1/chat');
    expect(
      chatRoutesFor({ kind: 'decision', id: 'Q-1', scope: { kind: 'entry', id: 'ent-1' } })
        .chatPath,
    ).toBe('/api/v1/entries/ent-1/decisions/Q-1/chat');
    expect(
      chatRoutesFor({
        kind: 'decision',
        id: 'Q-1',
        scope: { kind: 'workspace', projectId: 'proj-a' },
      }).streamPath,
    ).toBe('/api/v1/projects/proj-a/workspace/events');
    expect(
      storageKeyForDraft({
        kind: 'decision',
        id: 'Q-1',
        scope: { kind: 'workspace', projectId: 'p' },
      }),
    ).toBe('pm_chat_draft:decision:workspace:p:Q-1');
    expect(
      storageKeyForDraft({ kind: 'decision', id: 'Q-1', scope: { kind: 'plan', id: 'fix' } }),
    ).toBe('pm_chat_draft:decision:plan:fix:Q-1');
  });

  it('handles proposal, ended events, editFailedTurn, rejectProposal, and corrupt storage safely', async () => {
    localStorage.setItem('pm_chat_draft:plan:fix-relay', '{not-valid-json');
    let emitEvent: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emitEvent = onEvent;
      return () => {};
    });
    const req = vi
      .spyOn(apiClient, 'request')
      .mockResolvedValueOnce(
        makeChat({
          state: 'chat.read-back',
          proposal: {
            turn_id: 't-prop',
            reply_turn_id: 't-1',
            kind: 'revision',
            summary: 'Change',
            applies: null,
            before: null,
            after: null,
            state: 'open',
            finding: null,
          },
        }),
      )
      .mockResolvedValueOnce(makeChat({ state: 'chat.open', proposal: null }))
      .mockRejectedValueOnce(new ClientError('network_offline'));

    const store = createChatStore(planTarget);
    await store.connect();
    expect(get(store).draft).toBe('');

    // Notice arrival on unknown turn id creates a notice turn cleanly.
    emitEvent('chat.turn.completed', {
      chat_id: 'chat-1',
      turn_id: 't-notice',
      kind: 'notice',
      status: 'complete',
      untrusted: false,
      text: '',
      lines: [],
    });
    expect(get(store).turns.some((turn) => turn.turn_id === 't-notice')).toBe(true);

    // Proposal transition moves state out of chat.read-back; unknown proposal triggers refresh.
    emitEvent('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision',
      state: 'accepted',
    });
    expect(get(store).chat?.state).toBe('chat.apply');

    emitEvent('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop-new',
      reply_turn_id: 't-2',
      kind: 'revision',
      state: 'open',
    });
    await vi.waitFor(() => expect(req).toHaveBeenCalledTimes(2));

    await rejectChatProposal(planTarget, 't-prop-2').catch(() => {});
    emitEvent('chat.ended', { chat_id: 'chat-1', ended_by: 'proposal_carried' });
    expect(get(store).chat?.state).toBe('chat.carried');

    // editFailedTurn + error paths + isMissingChatError non-ClientError path.
    expect(isMissingChatError(new Error('target_not_found'))).toBe(true);
    expect(isMissingChatError({ status: 404 })).toBe(true);
    req.mockRejectedValueOnce(new ClientError('network_offline'));
    await store.rejectProposal('t-prop-3');
    expect(get(store).error).toBeInstanceOf(ClientError);
  });

  it('covers markdown helpers for all ref kinds, tilde fences, and safe external URLs', () => {
    expect(parseSafeWebUrl('//evil.com')).toBeNull();
    expect(parseSafeWebUrl('not-a-url')).toBeNull();
    expect(formatExternalLabel('docs.org/guide', new URL('https://docs.org/guide'))).toBe(
      'docs.org/guide',
    );
    expect(hrefForTurnRef({ kind: 'plan', id: 'p-1' }, { kind: 'epic', id: 'e-1' })).toBe(
      '/epics/e-1?open=plan:p-1&chat=open',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'Q-2' }, { kind: 'plan', id: 'p-1' })).toBe(
      '/plans/p-1?open=decision:Q-2&chat=open',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'p-1/Q-2' }, { kind: 'plan', id: 'p-1' })).toBe(
      '/plans/p-1?open=decision:Q-2&chat=open',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'Q-2' }, { kind: 'epic', id: 'e-1' })).toBe(
      '/decisions/e-1%2FQ-2',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'Q-2' })).toBe('/decisions/Q-2');
    expect(hrefForTurnRef({ kind: 'decision', id: 'Q-2' }, { kind: 'entry', id: 'e-7' })).toBe(
      '/decisions/e-7%2FQ-2',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'Q-2' }, { kind: 'decision', id: 'p-1/Q-1' })).toBe(
      '/decisions/p-1%2FQ-2',
    );
    expect(hrefForTurnRef({ kind: 'decision', id: 'other/Q-2' }, { kind: 'plan', id: 'p-1' })).toBe(
      '/decisions/other%2FQ-2',
    );
    expect(
      hrefForTurnRef(
        { kind: 'decision', id: 'Q-2', subject: { kind: 'plan', id: 'other' } },
        { kind: 'plan', id: 'p-1' },
      ),
    ).toBe('/plans/other?open=decision:Q-2');
    expect(hrefForTurnRef({ kind: 'task', id: 'TASK-4' })).toBe('/plans?open=task:TASK-4');
    expect(
      hrefForTurnRef({ kind: 'decision', id: 'Q-2' }, { kind: 'plan', id: 'p-1' }, {
        oneColumn: true,
      }),
    ).toBe('/plans/p-1?open=decision:Q-2');
    expect(hrefForTurnRef({ kind: 'hold' }, { kind: 'epic', id: 'e-1' })).toBe(
      '/epics/e-1?chat=open',
    );
    expect(hrefForTurnRef({ kind: 'act' })).toBe('/overview');

    const tokens = tokenizeMarkdown('~~~\nopen fence', true);
    expect(tokens[0]?.type).toBe('code_pending');
    expect(tokenizeMarkdown('')).toEqual([]);
  });

  it('covers store error, archive, and missing-id guard branches cleanly', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const boom = new ClientError('network_offline');
    vi.spyOn(apiClient, 'request')
      .mockRejectedValueOnce(Object.assign(new Error('target_not_found'), { status: 404 }))
      .mockResolvedValueOnce(makeChat({ before: 't-prev' }))
      .mockRejectedValue(boom);

    const endedStore = createChatStore(planTarget, { archive: true });
    await endedStore.connect();
    // Ended work without a chat opens one about its archived record; the 404 is not an error there.
    expect(get(endedStore).error).toBeNull();
    expect(get(endedStore).chat?.before).toBe('t-prev');
    await endedStore.send('a message about the archive');
    expect(get(endedStore).error).toBeTruthy();

    const store = createChatStore(planTarget);
    await store.connect();
    await store.loadOlder();
    expect(get(store).error).toBe(boom);

    await store.openNew();
    expect(get(store).error).toBeTruthy();

    await store.acceptProposal('p-1');
    expect(get(store).error).toBeTruthy();

    await store.rejectProposal('p-1');
    expect(get(store).error).toBeTruthy();

    await store.end();
    expect(get(store).error).toBeTruthy();

    await store.stopReply();
    await store.stopReply('t-active');
    expect(get(store).error).toBeTruthy();

    await store.retryTurn('non-existent');
    store.editFailedTurn('non-existent');
    await store.send('   ');
    store.disconnect();
    await store.loadToTurn('t-none');
  });

  it('covers missing-chat auto-open, openNew, stopReply, proposal accept/reject, end, stream state, and turn transitions', async () => {
    let emitEvent: (event: string, data: unknown) => void = () => {};
    let emitStreamState: (state: EventStreamState) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(
      (_path, onEvent, _onError, onState) => {
        emitEvent = onEvent;
        emitStreamState = onState ?? (() => {});
        return () => {};
      },
    );

    const streamingTurn: ChatTurn = {
      turn_id: 't-reply-1',
      kind: 'message',
      author: 'Planner',
      status: 'streaming',
      format: 'markdown',
      untrusted: false,
      model: 'claude-sonnet',
      text: 'Working',
      steps: [],
      refs: [],
      at: '2026-11-27T09:00:01Z',
      reason: null,
      lines: [],
    };
    const openProposal = {
      turn_id: 't-prop-1',
      reply_turn_id: 't-reply-1',
      kind: 'revision' as const,
      summary: 'Update scope',
      applies: null,
      before: null,
      after: null,
      state: 'open' as const,
      finding: null,
    };

    const req = vi
      .spyOn(apiClient, 'request')
      // connect(): initial read returns target_not_found -> falls back to openChat
      .mockRejectedValueOnce(Object.assign(new Error('target_not_found'), { status: 404 }))
      .mockResolvedValueOnce(
        makeChat({
          state: 'chat.read-back',
          turns: [streamingTurn],
          proposal: openProposal,
        }),
      )
      // acceptProposal's baseline read, before the attempt
      .mockResolvedValueOnce({ instance_version: 1, queued_revision: null })
      // acceptProposal -> accepted snapshot
      .mockResolvedValueOnce(
        makeChat({
          state: 'chat.apply',
          proposal: { ...openProposal, state: 'accepted' },
        }),
      )
      // rejectProposal -> rejected snapshot
      .mockResolvedValueOnce(
        makeChat({
          state: 'chat.open',
          proposal: { ...openProposal, state: 'rejected' },
        }),
      )
      // stopReply -> stopped snapshot containing t-stream-2
      .mockResolvedValueOnce(
        makeChat({
          state: 'chat.open',
          turns: [
            {
              ...streamingTurn,
              turn_id: 't-stream-2',
              status: 'stopped',
            },
          ],
        }),
      )
      // end() -> ended snapshot
      .mockResolvedValueOnce(makeChat({ state: 'chat.end' }))
      // openNew() from ended state -> skips endChat, calls openChat
      .mockResolvedValueOnce(makeChat({ id: 'chat-2', state: 'chat.open', turns: [] }))
      // openNew() from active state -> calls endChat then openChat
      .mockResolvedValueOnce(makeChat({ id: 'chat-2', state: 'chat.end', turns: [] }))
      .mockResolvedValueOnce(makeChat({ id: 'chat-3', state: 'chat.open', turns: [] }));

    const store = createChatStore(planTarget);
    await store.connect();
    expect(get(store).chat?.id).toBe('chat-1');
    emitStreamState('connected');
    expect(get(store).streamState).toBe('connected');

    // Ignored invalid / mismatched / reset-before-settled branches are already safe; test settled reset error & invalid events.
    emitEvent('unknown.event', { chat_id: 'chat-1' });
    emitEvent('chat.turn.delta', null);
    emitEvent('chat.turn.delta', { chat_id: 'wrong-chat', turn_id: 't-reply-1', text: 'x' });
    emitEvent('chat.turn.delta', { chat_id: 'chat-1', turn_id: 'missing', text: 'x' });
    emitEvent('chat.turn.progress', {
      chat_id: 'wrong-chat',
      turn_id: 't-reply-1',
      step: { id: 's-1', label: 'No', status: 'done', at: '2026-11-27T09:00:02Z' },
    });
    emitEvent('chat.turn.progress', {
      chat_id: 'chat-1',
      turn_id: 'missing',
      step: { id: 's-1', label: 'No', status: 'done', at: '2026-11-27T09:00:02Z' },
    });

    // Re-announced turn updates existing turn + active operator pending match.
    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-reply-1',
      kind: 'message',
      author: 'Planner',
      format: 'markdown',
      untrusted: false,
      text: 'Restarted',
    });
    emitEvent('chat.turn.progress', {
      chat_id: 'chat-1',
      turn_id: 't-reply-1',
      step: { id: 's-2', label: 'Scan', status: 'done', at: '2026-11-27T09:00:03Z' },
    });
    emitEvent('chat.turn.completed', {
      chat_id: 'chat-1',
      turn_id: 't-reply-1',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'Done with proposal',
      lines: [],
    });
    expect(get(store).chat?.state).toBe('chat.read-back');

    // Proposal events: open keeps read-back, rejected transitions to chat.open.
    emitEvent('chat.proposal', {
      chat_id: 'wrong-chat',
      turn_id: 't-prop-1',
      reply_turn_id: 't-reply-1',
      kind: 'revision',
      state: 'open',
    });
    emitEvent('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop-1',
      reply_turn_id: 't-reply-1',
      kind: 'revision',
      state: 'open',
    });
    expect(get(store).chat?.state).toBe('chat.read-back');
    emitEvent('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop-1',
      reply_turn_id: 't-reply-1',
      kind: 'revision',
      state: 'rejected',
      finding: { key: 'proposal.needs_tests', args: { count: 2 } },
    });
    expect(get(store).chat?.state).toBe('chat.open');
    expect(get(store).chat?.proposal?.finding).toEqual({
      key: 'proposal.needs_tests',
      args: { count: 2 },
    });

    // Success paths for acceptProposal, rejectProposal, stopReply (with auto-found active turn), end, openNew.
    await store.acceptProposal('t-prop-1');
    expect(get(store).chat?.state).toBe('chat.apply');

    await store.rejectProposal('t-prop-1');
    expect(get(store).chat?.state).toBe('chat.open');

    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-stream-2',
      kind: 'message',
      author: 'Planner',
      format: 'markdown',
      untrusted: false,
    });
    await store.stopReply();
    expect(req.mock.calls.some(([m, u]) => m === 'POST' && String(u).endsWith('/turns/t-stream-2/stop'))).toBe(true);
    expect(get(store).turns.find((t) => t.turn_id === 't-stream-2')?.status).toBe('stopped');

    emitEvent('chat.ended', { chat_id: 'wrong-chat', ended_by: 'operator' });
    emitEvent('chat.turn.started', {
      chat_id: 'chat-1',
      turn_id: 't-stream-3',
      kind: 'message',
      author: 'Planner',
      format: 'markdown',
      untrusted: false,
    });
    emitEvent('chat.ended', { chat_id: 'chat-1', ended_by: 'operator' });
    expect(get(store).chat?.state).toBe('chat.end');
    expect(get(store).turns.find((t) => t.turn_id === 't-stream-3')?.status).toBe('stopped');

    await store.end();
    await store.openNew();
    expect(get(store).chat?.id).toBe('chat-2');

    await store.openNew();
    expect(get(store).chat?.id).toBe('chat-3');
    expect(req).toHaveBeenCalledTimes(10);
  });

  it('hardens draft isolation, stream-ahead snapshot protection, operator ID reconciliation, retry draft preservation, stale loadOlder rejection, UUID fallback, and archive openNew guard', async () => {
    let emitEvent: (event: string, data: unknown) => void = () => {};
    const pathRetry = vi.fn().mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(
      (_path, onEvent, _sig, _onState, onRetry) => {
        emitEvent = onEvent;
        onRetry?.(pathRetry);
        return () => {};
      },
    );

    // 1. Draft saved under chat-1 must NOT leak into replaced chat-2; retry must NOT overwrite newer draft B.
    localStorage.setItem(
      storageKeyForDraft(planTarget),
      JSON.stringify({ chatId: 'chat-1', text: 'Old draft from chat-1' }),
    );

    let resolveOlderPage!: (res: ChatResource) => void;
    let resolveStop!: (res: ChatResource) => void;
    let resolveSecondSend!: (res: { turn_id: string }) => void;

    const req = vi
      .spyOn(apiClient, 'request')
      .mockResolvedValueOnce(makeChat({ id: 'chat-2', before: 't-0' }))
      // Older page request that stays in flight across openNew()
      .mockImplementationOnce(
        () =>
          new Promise<ChatResource>((resolve) => {
            resolveOlderPage = resolve;
          }),
      )
      // openNew() ends chat-2 then opens chat-3
      .mockResolvedValueOnce(makeChat({ id: 'chat-2', state: 'chat.end' }))
      .mockResolvedValueOnce(makeChat({ id: 'chat-3', state: 'chat.open', turns: [] }))
      // Retry turn A fails, then second send succeeds; or first send fails, user types B, retries A:
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockResolvedValueOnce({ turn_id: 't-retried-A' })
      // Concurrent send of 'Continue' from another device before 202:
      .mockImplementationOnce(
        () =>
          new Promise<{ turn_id: string }>((resolve) => {
            resolveSecondSend = resolve;
          }),
      )
      // stopReply snapshot resolves slower than a delta arriving after stop started:
      .mockImplementationOnce(
        () =>
          new Promise<ChatResource>((resolve) => {
            resolveStop = resolve;
          }),
      );

    const store = createChatStore(planTarget);
    await store.connect();
    expect(get(store).draft).toBe('');
    expect(localStorage.getItem(storageKeyForDraft(planTarget))).toBeNull();

    // retryStream triggers path retry callback without remounting.
    store.retryStream();
    expect(pathRetry).toHaveBeenCalledTimes(1);

    // Stale loadOlder from chat-2 must be ignored after openNew switches to chat-3, and loadingOlder stays false.
    const staleOlder = store.loadOlder();
    await store.openNew();
    expect(get(store).chat?.id).toBe('chat-3');
    expect(get(store).loadingOlder).toBe(false);
    resolveOlderPage(
      makeChat({
        id: 'chat-2',
        turns: [
          {
            turn_id: 't-leak',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Leaked from chat-2',
            steps: [],
            refs: [],
            at: '2026-11-27T08:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await staleOlder;
    expect(get(store).turns.some((t) => t.turn_id === 't-other')).toBe(false);

    // Works when crypto.randomUUID is unavailable (LAN HTTP fallback).
    const origRandomUUID = crypto.randomUUID;
    Object.defineProperty(crypto, 'randomUUID', { value: undefined, configurable: true });
    try {
      store.setDraft('Failed A');
      await store.send();
      const failedA = get(store).turns[0];
      expect(failedA?.delivery).toBe('not_sent');
      expect(failedA?.client_turn_id).toMatch(/^[0-9a-f-]{36}$/);

      // User types newer draft B, then clicks Retry on failed A: retry success must preserve draft B.
      store.setDraft('Draft B stays');
      await store.retryTurn(failedA!.client_turn_id!);
      expect(get(store).draft).toBe('Draft B stays');
      expect(get(store).turns[0]?.turn_id).toBe('t-retried-A');
      expect(get(store).turns[0]?.delivery).toBe('accepted');
    } finally {
      Object.defineProperty(crypto, 'randomUUID', { value: origRandomUUID, configurable: true });
    }

    // Other device sends identical text 'Continue' before local 202: reconciles by ID only, keeping both turns.
    store.setDraft('Continue');
    const localContinue = store.send();
    emitEvent('chat.turn.started', {
      chat_id: 'chat-3',
      turn_id: 't-other-device',
      kind: 'message',
      author: 'operator',
      format: 'plain',
      untrusted: false,
      text: 'Continue',
    });
    expect(
      get(store).turns.some((t) => Boolean(t.client_turn_id && t.delivery === 'sending')),
    ).toBe(true);
    await vi.waitFor(() => expect(resolveSecondSend).toBeTypeOf('function'));
    resolveSecondSend({ turn_id: 't-local-continue' });
    await localContinue;
    expect(get(store).turns.filter((t) => t.text === 'Continue')).toHaveLength(2);
    expect(get(store).turns.find((t) => t.turn_id === 't-local-continue')?.delivery).toBe(
      'accepted',
    );

    // Slower stopReply snapshot must NOT overwrite streamed deltas that arrived while stop was in flight.
    emitEvent('chat.turn.started', {
      chat_id: 'chat-3',
      turn_id: 't-stream',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      text: 'Part 1',
    });
    const stopPromise = store.stopReply('t-stream');
    emitEvent('chat.turn.delta', { chat_id: 'chat-3', turn_id: 't-stream', text: ' Part 2' });
    resolveStop(
      makeChat({
        id: 'chat-3',
        turns: [
          {
            turn_id: 't-stream',
            kind: 'message',
            author: 'planner',
            status: 'stopped',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Part 1',
            steps: [],
            refs: [],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await stopPromise;
    expect(get(store).turns.find((t) => t.turn_id === 't-stream')?.text).toBe('Part 1 Part 2');
    expect(get(store).turns.find((t) => t.turn_id === 't-stream')?.status).toBe('stopped');

    // Ended work withholds New chat: an ended subject has one chat, so no request is issued.
    const callsBeforeNewChat = req.mock.calls.length;
    const endedStore = createChatStore(planTarget, { archive: true });
    expect(await endedStore.openNew()).toBeNull();
    expect(req.mock.calls).toHaveLength(callsBeforeNewChat);
  });

  it('reuses shared /api/v1/events connection and wires retry when subscribePathEvents targets /api/v1/events', () => {
    const states: string[] = [];
    const retryFns: Array<() => Promise<void>> = [];
    const subSpy = vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});

    const unsub = apiClient.subscribePathEvents(
      '/api/v1/events',
      () => {},
      undefined,
      (s) => states.push(s),
      (retry) => {
        retryFns.push(retry);
      },
    );
    expect(subSpy).toHaveBeenCalledTimes(1);
    expect(states[0]).toBe('connecting');
    void retryFns[0]?.();
    unsub();
  });

  it('generates UUID v4 identifiers across randomUUID and getRandomValues, and refuses missing crypto on send', async () => {
    const uuidRe = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
    expect(createClientTurnId()).toMatch(uuidRe);

    const getRandomValues = vi.fn((arr: Uint8Array) => {
      arr.fill(0xab);
      return arr;
    });
    vi.stubGlobal('crypto', { getRandomValues });
    try {
      expect(createClientTurnId()).toMatch(uuidRe);
      expect(getRandomValues).toHaveBeenCalledTimes(1);

      vi.stubGlobal('crypto', {});
      expect(() => createClientTurnId()).toThrow();

      const store = createChatStore(planTarget);
      store.setDraft('Keep this draft');
      await store.send();
      expect(get(store).draft).toBe('Keep this draft');
      expect(get(store).error).toBeInstanceOf(Error);
    } finally {
      vi.unstubAllGlobals();
    }
  });

  it('keeps optimistic first turn on send before chat opens, retries initial read on retryStream, and invalidates stale reads on openNew', async () => {
    let emitStream: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emitStream = onEvent;
      return () => {};
    });

    let resolveResetRead!: (chat: ChatResource) => void;
    const req = vi
      .spyOn(apiClient, 'request')
      // connect() fails initial read; retryStream() retries initial read -> chat-a
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValueOnce(makeChat({ id: 'chat-a', state: 'chat.open', turns: [] }))
      // reset triggers slower read for chat-a
      .mockImplementationOnce(
        () =>
          new Promise<ChatResource>((resolve) => {
            resolveResetRead = resolve;
          }),
      )
      // openNew -> ends chat-a, opens chat-b
      .mockResolvedValueOnce(makeChat({ id: 'chat-a', state: 'chat.end', turns: [] }))
      .mockResolvedValueOnce(makeChat({ id: 'chat-b', state: 'chat.open', turns: [] }));

    const store = createChatStore(planTarget);
    await store.connect();
    expect(get(store).chat).toBeNull();
    expect(get(store).error).toBeInstanceOf(Error);

    // Buffered event arriving before retry succeeds still replays after initial read settles.
    emitStream('chat.turn.started', {
      chat_id: 'chat-a',
      turn_id: 't-buf',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      text: 'Buffered reply',
    });
    store.retryStream();
    await vi.waitFor(() => expect(get(store).chat?.id).toBe('chat-a'));
    expect(get(store).turns.some((t) => t.turn_id === 't-buf')).toBe(true);

    // Trigger reset read for chat-a, then openNew -> chat-b before reset settles.
    emitStream('reset', {});
    await vi.waitFor(() => expect(resolveResetRead).toBeTypeOf('function'));
    await store.openNew();
    expect(get(store).chat?.id).toBe('chat-b');
    store.setDraft('Typed in chat B');

    resolveResetRead(makeChat({ id: 'chat-a', state: 'chat.open', turns: [] }));
    await Promise.resolve();
    expect(get(store).chat?.id).toBe('chat-b');
    expect(get(store).draft).toBe('Typed in chat B');

    // First send without an open chat keeps optimistic turn across openChat() and reconciles 202.
    req.mockReset();
    req
      .mockResolvedValueOnce(makeChat({ id: 'chat-fresh', state: 'chat.open', turns: [] }))
      .mockResolvedValueOnce({ turn_id: 't-first-202' });
    const freshStore = createChatStore({ kind: 'plan', id: 'fresh-plan' });
    freshStore.setDraft('Hello first send');
    await freshStore.send();
    expect(get(freshStore).chat?.id).toBe('chat-fresh');
    expect(get(freshStore).turns).toHaveLength(1);
    expect(get(freshStore).turns[0]).toMatchObject({
      turn_id: 't-first-202',
      delivery: 'accepted',
      text: 'Hello first send',
    });

    // applyEndedEvent protects stopped turn status from a slower snapshot reporting streaming.
    let resolveSlowRefresh!: (chat: ChatResource) => void;
    req.mockImplementationOnce(
      () =>
        new Promise<ChatResource>((resolve) => {
          resolveSlowRefresh = resolve;
        }),
    );
    emitStream('chat.turn.started', {
      chat_id: 'chat-b',
      turn_id: 't-live',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      text: 'Working',
    });
    emitStream('reset', {});
    emitStream('chat.ended', { chat_id: 'chat-b', ended_by: 'operator' });
    resolveSlowRefresh(
      makeChat({
        id: 'chat-b',
        state: 'chat.open',
        turns: [
          {
            turn_id: 't-live',
            kind: 'message',
            author: 'planner',
            status: 'streaming',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Working',
            steps: [],
            refs: [],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    await Promise.resolve();
    expect(get(store).turns.find((t) => t.turn_id === 't-live')?.status).toBe('stopped');

    // Progress-only update preserves steps while applying terminal text/refs/lines from snapshot.
    let resolveProgressRefresh!: (chat: ChatResource) => void;
    req.mockImplementationOnce(
      () =>
        new Promise<ChatResource>((resolve) => {
          resolveProgressRefresh = resolve;
        }),
    );
    emitStream('chat.turn.started', {
      chat_id: 'chat-b',
      turn_id: 't-prog',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      text: '',
    });
    emitStream('reset', {});
    emitStream('chat.turn.progress', {
      chat_id: 'chat-b',
      turn_id: 't-prog',
      step: { key: 'chat.step.inspect', args: { target: 'src/lib' } },
    });
    resolveProgressRefresh(
      makeChat({
        id: 'chat-b',
        turns: [
          {
            turn_id: 't-prog',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Final reply',
            steps: [],
            refs: [{ kind: 'task', id: 'TASK-9', subject: { kind: 'plan', id: 'fix-relay' } }],
            at: '2026-11-27T10:00:00Z',
            reason: null,
            lines: [
              {
                key: 'chat.line.task_ended',
                args: { task_id: 'TASK-9', outcome: 'done' },
                refs: [],
                at: '2026-11-27T10:01:05Z',
              },
            ],
          },
        ],
      }),
    );
    await vi.waitFor(() =>
      expect(get(store).turns.find((t) => t.turn_id === 't-prog')?.status).toBe('complete'),
    );
    const progTurn = get(store).turns.find((t) => t.turn_id === 't-prog');
    expect(progTurn?.text).toBe('Final reply');
    expect(progTurn?.steps.some((s) => s.key === 'chat.step.inspect')).toBe(true);
    expect(progTurn?.refs).toHaveLength(1);
    expect(progTurn?.lines).toHaveLength(1);

    // Accepted send stays visible across a stale snapshot started before 202.
    let resolveStaleSnap!: (chat: ChatResource) => void;
    req
      .mockImplementationOnce(
        () =>
          new Promise<ChatResource>((resolve) => {
            resolveStaleSnap = resolve;
          }),
      )
      .mockResolvedValueOnce({ turn_id: 't-accepted-202' });
    emitStream('reset', {});
    store.setDraft('Accepted turn kept');
    await store.send();
    resolveStaleSnap(makeChat({ id: 'chat-b', turns: [] }));
    await Promise.resolve();
    expect(get(store).turns.some((t) => t.turn_id === 't-accepted-202')).toBe(true);

    // Deep-link pagination resumes after buffered reset, and obsolete 404 after disconnect skips openChat.
    let resolveInitRead!: (chat: ChatResource) => void;
    let emitDeepStream: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_p, onEvent) => {
      emitDeepStream = onEvent;
      return () => {};
    });
    req.mockReset();
    req
      .mockImplementationOnce(
        () =>
          new Promise<ChatResource>((resolve) => {
            resolveInitRead = resolve;
          }),
      )
      .mockResolvedValueOnce(makeChat({ id: 'chat-deep', before: 'cur-1', turns: [] }))
      .mockResolvedValueOnce(
        makeChat({
          id: 'chat-deep',
          before: null,
          turns: [
            {
              turn_id: 't-deep-target',
              kind: 'message',
              author: 'planner',
              status: 'complete',
              format: 'plain',
              untrusted: false,
              model: null,
              text: 'Found deep',
              steps: [],
              refs: [],
              at: '2026-11-27T09:00:00Z',
              reason: null,
              lines: [],
            },
          ],
        }),
      );
    const deepStore = createChatStore(planTarget);
    const deepPromise = deepStore.connect({ turnId: 't-deep-target' });
    emitDeepStream('reset', {});
    resolveInitRead(makeChat({ id: 'chat-deep', before: 'cur-1', turns: [] }));
    await deepPromise;
    await vi.waitFor(() =>
      expect(get(deepStore).turns.some((t) => t.turn_id === 't-deep-target')).toBe(true),
    );

    let rejectAbandoned!: (err: unknown) => void;
    req.mockReset();
    req.mockImplementationOnce(
      () =>
        new Promise((_resolve, reject) => {
          rejectAbandoned = reject;
        }),
    );
    const abandonedStore = createChatStore(planTarget);
    const abandonedPromise = abandonedStore.connect();
    abandonedStore.disconnect();
    rejectAbandoned(Object.assign(new Error('target_not_found'), { status: 404 }));
    await abandonedPromise;
    expect(req).toHaveBeenCalledTimes(1);
  });

  it('opens one new chat when New chat is pressed twice while the first open is in flight', async () => {
    const posted: string[] = [];
    let resolveOpen!: (value: ChatResource) => void;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(() => () => {});
    vi.spyOn(apiClient, 'request').mockImplementation((method, requestPath) => {
      const call = `${method}:${requestPath}`;
      posted.push(call);
      if (method === 'POST' && String(requestPath).endsWith('/chat')) {
        return new Promise<ChatResource>((resolve) => {
          resolveOpen = resolve;
        }) as Promise<never>;
      }
      return Promise.resolve(makeChat()) as Promise<never>;
    });

    const store = createChatStore(planTarget);
    const first = store.openNew();
    const second = store.openNew();

    expect(posted.filter((call) => call === 'POST:/api/v1/plans/fix-relay/chat')).toHaveLength(1);

    resolveOpen(makeChat({ id: 'chat-2' }));
    const [a, b] = await Promise.all([first, second]);

    expect(a?.id).toBe('chat-2');
    expect(b?.id).toBe('chat-2');
    expect(get(store).chat?.id).toBe('chat-2');
  });

  describe("an ended work's chat", () => {
    const endedTarget: ChatTarget = { kind: 'plan', id: 'docs-typo' };

    /**
     * @param overrides fields the test's own resource names
     * @returns the archived record's chat, as the mock serves it (`scope: archive`, two turns)
     */
    function endedChat(overrides: Partial<ChatResource> = {}): ChatResource {
      return makeChat({
        id: 'C-0003',
        subject: { kind: 'plan', id: 'docs-typo' },
        scope: 'archive',
        state: 'chat.turn',
        turns: [
          {
            turn_id: 'T-0006',
            kind: 'message',
            author: 'operator',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: null,
            text: 'Why was it cancelled?',
            steps: [],
            refs: [],
            at: '2026-10-14T10:00:00Z',
            reason: null,
            lines: [],
          },
          {
            turn_id: 'T-0007',
            kind: 'message',
            author: 'replan',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'You cancelled it: replaced by relay-v2.',
            steps: [],
            refs: [],
            at: '2026-10-14T10:00:00Z',
            reason: null,
            lines: [],
          },
        ],
        ...overrides,
      });
    }

    type RequestCall = [method: string, path: string, body: unknown];

    /**
     * @param responses what each method answers, the chat's read first
     * @returns the store of the ended plan's chat and the requests it issued
     */
    async function openEnded(
      responses: Partial<Record<'GET' | 'POST', unknown>> = {},
    ): Promise<{ store: ReturnType<typeof createChatStore>; calls: RequestCall[] }> {
      const calls: RequestCall[] = [];
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(() => () => {});
      vi.spyOn(apiClient, 'request').mockImplementation((method, requestPath, body) => {
        calls.push([method, requestPath, body]);
        if (method === 'GET') {
          return Promise.resolve(endedChat()) as Promise<never>;
        }
        return Promise.resolve(responses.POST ?? endedChat()) as Promise<never>;
      });
      const store = createChatStore(endedTarget, { archive: true });
      await store.connect();
      return { store, calls };
    }

    it('sends a message (the act the read-only archive refused)', async () => {
      const accepted = { POST: { turn_id: 'T-0208' } };
      const { store, calls } = await openEnded(accepted);

      await store.send('Why was it cancelled?');

      expect(calls).toContainEqual([
        'POST',
        '/api/v1/plans/docs-typo/chat/turns',
        expect.objectContaining({ text: 'Why was it cancelled?' }),
      ]);
    });

    it('stops a reply (the act the read-only archive refused)', async () => {
      const { store, calls } = await openEnded();

      await store.stopReply('T-0007');

      expect(calls).toContainEqual(['POST', '/api/v1/plans/docs-typo/chat/turns/T-0007/stop', {}]);
    });

    it('accepts the open proposal (the act the read-only archive refused)', async () => {
      const { store, calls } = await openEnded();

      await store.acceptProposal('T-0208');

      expect(calls).toContainEqual([
        'POST',
        '/api/v1/plans/docs-typo/chat/proposal/accept',
        { turn_id: 'T-0208' },
      ]);
    });

    it('rejects the open proposal (the act the read-only archive refused)', async () => {
      const { store, calls } = await openEnded();

      await store.rejectProposal('T-0208');

      expect(calls).toContainEqual([
        'POST',
        '/api/v1/plans/docs-typo/chat/proposal/reject',
        { turn_id: 'T-0208' },
      ]);
    });

    it('ends the chat (the act the read-only archive refused)', async () => {
      const { store, calls } = await openEnded();

      await store.end();

      expect(calls).toContainEqual(['POST', '/api/v1/plans/docs-typo/chat/end', {}]);
    });

    it('posts every act to the chat routes of the ended subject, and nowhere else', async () => {
      const { store, calls } = await openEnded();

      await store.send('Why was it cancelled?');
      await store.stopReply('T-0007');
      await store.acceptProposal('T-0208');
      await store.rejectProposal('T-0208');
      await store.end();

      const posts = calls.filter(([method]) => method === 'POST').map(([, path]) => path);
      expect(posts).toHaveLength(5);
      for (const path of posts) {
        expect(path.startsWith('/api/v1/plans/docs-typo/chat')).toBe(true);
      }
    });

    it('withholds New chat: an ended subject has one chat', async () => {
      const { store } = await openEnded();

      expect(await store.openNew()).toBeNull();
    });

    it('opens the archived record\'s chat when the runtime holds none yet', async () => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(() => () => {});
      const request = vi
        .spyOn(apiClient, 'request')
        .mockRejectedValueOnce(Object.assign(new Error('target_not_found'), { status: 404 }))
        .mockResolvedValueOnce(endedChat());

      const store = createChatStore(endedTarget, { archive: true });
      await store.connect();

      expect(request).toHaveBeenCalledWith('POST', '/api/v1/plans/docs-typo/chat');
      expect(get(store).error).toBeNull();
      expect(get(store).chat?.id).toBe('C-0003');
    });
  });

  it('keeps ChatSubjectKind, ChatScopeKind, and ChatStatus aligned with pm-api Java enums', () => {
    const javaDir = path.resolve(__dirname, '../../../../pm-api/src/main/java/de/planmarshall/api/chat');
    const extractWireValues = (file: string): string[] => {
      const src = fs.readFileSync(path.join(javaDir, file), 'utf-8');
      return Array.from(src.matchAll(/^[ \t]+[A-Z][A-Z0-9_]*\("([^"]+)"\)/gm), (m) => m[1]);
    };
    expect(CHAT_SUBJECT_KINDS).toEqual(extractWireValues('ChatSubjectKind.java'));
    expect(CHAT_SCOPE_KINDS).toEqual(extractWireValues('ChatScopeKind.java'));
    expect(CHAT_STATUSES).toEqual(extractWireValues('ChatStatus.java'));
  });
});
