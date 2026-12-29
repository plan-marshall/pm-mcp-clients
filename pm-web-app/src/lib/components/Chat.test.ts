import { fireEvent, render, screen, within } from '@testing-library/svelte';
import { tick } from 'svelte';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import Chat from './Chat.svelte';
import { apiClient } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import type { ChatResource, ChatTarget, LocalChatTurn } from '../chat/types';
import { allowDictation, microphoneOf } from '../test/voice';

function makeChat(overrides: Partial<ChatResource> = {}): ChatResource {
  return {
    id: 'chat-101',
    subject: { kind: 'plan', id: 'fix-relay' },
    role: { name: 'planner', model: 'sonnet' },
    scope: 'plan',
    state: 'chat.open',
    context: {
      knows: [
        { key: 'chat.knows.description', args: {} },
        { key: 'chat.knows.tasks', args: { count: 4 } },
      ],
      as_of: '2026-11-27T10:42:00Z',
    },
    proposal: null,
    turns: [],
    before: null,
    ...overrides,
  };
}

describe('Chat', () => {
  const subject: ChatTarget & { title?: string } = {
    kind: 'plan',
    id: 'fix-relay',
    title: 'Fix Relay Transport',
  };

  /**
   * @returns one complete role turn, so the transcript renders
   */
  function oneTurn(): LocalChatTurn {
    return {
      turn_id: 't-0',
      kind: 'message',
      author: 'planner',
      status: 'complete',
      format: 'plain',
      untrusted: false,
      model: null,
      text: 'A reply.',
      steps: [],
      refs: [],
      at: '2026-11-27T10:00:00Z',
      reason: null,
      lines: [],
    };
  }

  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders head, knows line, OS dictation hint, focuses composer on open, and hides returning focus to opener', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat());
    const opener = document.createElement('button');
    opener.textContent = 'Open chat';
    document.body.appendChild(opener);
    const onhide = vi.fn();

    render(Chat, {
      props: {
        subject,
        scope: 'plan',
        opener,
        onhide,
      },
    });

    const chatEl = screen.getByTestId('chat');
    expect(chatEl).toBeInTheDocument();
    expect(chatEl.querySelector('.compose__label')).toBeNull();
    expect(await screen.findByText('Fix Relay Transport')).toBeInTheDocument();
    expect(screen.getByText('with planner · sonnet')).toBeInTheDocument();
    expect(screen.getByText(/planner knows:.*as of/)).toBeInTheDocument();
    expect(screen.getByText(/Dictate with your system:/)).toBeInTheDocument();

    const field = screen.getByRole('textbox', { name: 'Your message' });
    await vi.waitFor(() => expect(field).toHaveFocus());

    await fireEvent.keyDown(chatEl, { key: 'Escape' });
    expect(onhide).toHaveBeenCalledTimes(1);
    expect(opener).toHaveFocus();
    opener.remove();
  });

  it('takes a dictation into the draft, for the project of the subject, and sends no message', async () => {
    const { sentFrom } = allowDictation();
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const request = vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat());
    render(Chat, { props: { subject, scope: 'plan', project: 'pm-relay' } });
    const field = await screen.findByRole('textbox', { name: 'Your message' });

    expect(await sentFrom(field)).toMatchObject({ project: 'pm-relay' });
    expect(request.mock.calls.filter(([method]) => method !== 'GET')).toEqual([]);
  });

  it('renders empty chat line and starter chips that fill the draft without sending', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat());

    render(Chat, { props: { subject, scope: 'plan' } });

    expect(await screen.findByText('Ask planner about the whole plan.')).toBeInTheDocument();
    const starter = screen.getByRole('button', { name: 'What is the riskiest open task?' });
    await fireEvent.click(starter);

    const field = screen.getByRole('textbox', { name: 'Your message' }) as HTMLTextAreaElement;
    expect(field.value).toBe('What is the riskiest open task?');
    expect(req).not.toHaveBeenCalledWith(
      'POST',
      expect.stringContaining('/turns'),
      expect.anything(),
    );
  });

  it('persists draft in localStorage across reload, enforces 7000 counter and 8000 send limit, and sends on Enter', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (method === 'GET') return makeChat();
      if (method === 'POST' && path.endsWith('/turns')) return { turn_id: 't-op-1' };
      return makeChat();
    });

    const first = render(Chat, { props: { subject, scope: 'plan' } });
    const field1 = (await first.findByRole('textbox', {
      name: 'Your message',
    })) as HTMLTextAreaElement;

    await fireEvent.input(field1, { target: { value: 'a'.repeat(7005) } });
    expect(screen.getByText('7005 of 8000')).toBeInTheDocument();

    await fireEvent.input(field1, { target: { value: 'a'.repeat(8001) } });
    expect(screen.getByRole('button', { name: 'Send' })).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByRole('button', { name: 'Send' })).toHaveAccessibleDescription(
      'At most 8000 characters.',
    );
    expect(field1).toHaveAccessibleDescription('At most 8000 characters.');

    await fireEvent.input(field1, { target: { value: 'Persisted question' } });
    first.unmount();

    // Reload mounts a fresh instance and restores draft from localStorage once chat.id resolves.
    render(Chat, { props: { subject, scope: 'plan' } });
    const field2 = (await screen.findByRole('textbox', {
      name: 'Your message',
    })) as HTMLTextAreaElement;
    await vi.waitFor(() => expect(field2.value).toBe('Persisted question'));

    await fireEvent.keyDown(field2, { key: 'Enter' });
    await vi.waitFor(() =>
      expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat/turns', {
        text: 'Persisted question',
        client_turn_id: expect.any(String),
      }),
    );
    expect(field2.value).toBe('');
  });

  it('shows Stop while a role reply streams and keeps focus in composer on stop', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockImplementation(async (method) => {
      if (method === 'GET') {
        return makeChat({
          state: 'chat.reply',
          turns: [
            {
              turn_id: 't-reply',
              kind: 'message',
              author: 'planner',
              status: 'streaming',
              format: 'markdown',
              untrusted: false,
              model: 'sonnet',
              text: 'Working on it',
              steps: [],
              refs: [],
              at: '2026-11-27T10:43:00Z',
              reason: null,
              lines: [],
            },
          ],
        });
      }
      return makeChat();
    });

    render(Chat, { props: { subject, scope: 'plan' } });

    const stopBtn = await screen.findByRole('button', { name: 'Stop the reply' });
    const field = screen.getByRole('textbox', { name: 'Your message' });
    await fireEvent.click(stopBtn);

    await vi.waitFor(() =>
      expect(req).toHaveBeenCalledWith(
        'POST',
        '/api/v1/plans/fix-relay/chat/turns/t-reply/stop',
        {},
      ),
    );
    expect(field).toHaveFocus();
  });

  it('offers # references list and inserts selected reference id, closing on Escape without hiding chat', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        turns: [
          {
            turn_id: 't-1',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'Check TASK-4.',
            steps: [],
            refs: [{ kind: 'task', id: 'TASK-4', subject: { kind: 'plan', id: 'fix-relay' } }],
            at: '2026-11-27T10:43:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );
    const onhide = vi.fn();

    render(Chat, { props: { subject, scope: 'plan', onhide } });
    const field = (await screen.findByRole('textbox', {
      name: 'Your message',
    })) as HTMLTextAreaElement;

    await fireEvent.input(field, { target: { value: 'Check #' } });
    expect(screen.getByText('Refer to')).toBeInTheDocument();

    await fireEvent.keyDown(screen.getByTestId('chat'), { key: 'Escape' });
    expect(screen.queryByText('Refer to')).toBeNull();
    expect(onhide).not.toHaveBeenCalled();

    await fireEvent.input(field, { target: { value: 'Check #ZZZ' } });
    expect(screen.getByText('Nothing matches.')).toBeInTheDocument();

    await fireEvent.input(field, { target: { value: 'Check #TA' } });
    await fireEvent.click(screen.getByRole('option', { name: /TASK-4/ }));
    expect(field.value).toBe('Check TASK-4 ');
  });

  it('confirms New chat only while a proposal is open and marks archive mode read-only with active composer', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        proposal: {
          turn_id: 't-prop',
          reply_turn_id: 't-1',
          kind: 'revision',
          summary: 'Update tasks',
          applies: null,
          before: 'a',
          after: 'b',
          state: 'open',
          finding: null,
        },
      }),
    );
    render(Chat, { props: { subject, scope: 'archive', archive: true } });

    expect(await screen.findByText('read only: the archive stays as it is')).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Your message' })).toBeEnabled();
    expect(screen.queryByRole('button', { name: 'New chat' })).toBeNull();
    expect(req).not.toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat');
  });

  it('offers the stream retry on the archive chat, whose replies arrive over that stream too', async () => {
    let emitState:
      ((state: 'connecting' | 'connected' | 'reconnecting' | 'offline') => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(
      (_path, _onEvent, _signal, onState) => {
        emitState = onState;
        return () => {};
      },
    );
    vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ scope: 'archive' }));

    render(Chat, { props: { subject, scope: 'archive', archive: true } });

    await screen.findByText('read only: the archive stays as it is');
    emitState?.('offline');
    // The ended chat acts on the runtime, so a stopped stream is recoverable here as on any chat.
    expect(await screen.findByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });

  it('asks for confirmation before New chat when a proposal is open on a live chat', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockImplementation(async (method) => {
      if (method === 'GET') {
        return makeChat({
          proposal: {
            turn_id: 't-prop',
            reply_turn_id: 't-1',
            kind: 'revision',
            summary: 'Update tasks',
            applies: null,
            before: null,
            after: null,
            state: 'open',
            finding: null,
          },
        });
      }
      return makeChat();
    });
    const onnew = vi.fn();

    render(Chat, { props: { subject, scope: 'plan', onnew } });
    await screen.findByText('Fix Relay Transport');

    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    expect(await screen.findByText('Start a new chat?')).toBeInTheDocument();

    const buttons = screen.getAllByRole('button', { name: 'New chat' });
    await fireEvent.click(buttons[buttons.length - 1]);
    await vi.waitFor(() => {
      expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat/end', {});
      expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat');
    });
    expect(onnew).toHaveBeenCalledTimes(1);
  });

  it('offers # references from subject props on an empty chat, shows read error with retry, and retries an offline stream', async () => {
    let onStateCb:
      ((state: 'connecting' | 'connected' | 'reconnecting' | 'offline') => void) | undefined;
    const retrySpy = vi.fn().mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation(
      (_path, _onEvent, _signal, onState, onRetry) => {
        onStateCb = onState;
        onRetry?.(retrySpy);
        return () => {};
      },
    );
    const req = vi
      .spyOn(apiClient, 'request')
      .mockRejectedValueOnce(new Error('network_offline'))
      .mockResolvedValueOnce(makeChat({ turns: [] }));

    render(Chat, {
      props: {
        subject,
        scope: 'plan',
        references: [{ kind: 'task', id: 'TASK-9', subject: { kind: 'plan', id: 'fix-relay' } }],
      },
    });

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load the chat.');
    expect(screen.queryByRole('button', { name: 'What is the riskiest open task?' })).toBeNull();

    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    const field = (await screen.findByRole('textbox', {
      name: 'Your message',
    })) as HTMLTextAreaElement;
    await vi.waitFor(() => expect(req).toHaveBeenCalledTimes(2));

    await fireEvent.input(field, { target: { value: '#TASK' } });
    expect(await screen.findByRole('option', { name: 'TASK-9' })).toBeInTheDocument();

    onStateCb?.('offline');
    expect(await screen.findByText('Offline')).toBeInTheDocument();
    await fireEvent.click(screen.getAllByRole('button', { name: 'Try again' })[0]);
    expect(retrySpy).toHaveBeenCalledTimes(1);
  });

  it('starts a new chat immediately without confirmation when no proposal is open', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const req = vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ proposal: null }));
    const onnew = vi.fn();

    render(Chat, { props: { subject, scope: 'plan', onnew } });
    await screen.findByText('Fix Relay Transport');

    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    expect(screen.queryByText('Start a new chat?')).toBeNull();
    await vi.waitFor(() =>
      expect(req).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat'),
    );
    expect(onnew).toHaveBeenCalledTimes(1);
  });

  it('keeps a text dictated for the chat before out of a new chat', async () => {
    const { stopIn } = allowDictation();
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    let opened = 100;
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (method === 'POST' && String(path).endsWith('/chat')) opened += 1;
      return makeChat({ id: `chat-${opened}` }) as never;
    });
    const onnew = vi.fn();
    render(Chat, { props: { subject, scope: 'plan', onnew } });
    const field = await screen.findByRole('textbox', { name: 'Your message' });
    await screen.findByText('Fix Relay Transport');
    const { answer } = await stopIn(field);

    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    await vi.waitFor(() => expect(onnew).toHaveBeenCalledOnce());
    answer();

    await vi.waitFor(() => expect(microphoneOf(field)).not.toBeNull());
    expect(field).toHaveValue('');
  });

  it('keeps a dictated text out of the chat another client replaced this one with', async () => {
    const { stopIn } = allowDictation();
    let reset = (): void => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      reset = () => onEvent('reset', {});
      return () => {};
    });
    const read = vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat());
    render(Chat, { props: { subject, scope: 'plan' } });
    await screen.findByText('Fix Relay Transport');
    const field = screen.getByRole('textbox', { name: 'Your message' });
    const { answer } = await stopIn(field);

    read.mockResolvedValue(
      makeChat({ id: 'chat-102', role: { name: 'successor', model: 'opus' } }),
    );
    reset();
    await screen.findAllByText(/successor/);
    answer();

    await vi.waitFor(() => expect(microphoneOf(field)).not.toBeNull());
    expect(field).toHaveValue('');
  });

  it('leaves the dictation of another subject alone when a new chat opens late', async () => {
    const { stopIn } = allowDictation();
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    let openLate = (): void => {};
    vi.spyOn(apiClient, 'request').mockImplementation((method, path) => {
      const plan = String(path).includes('fix-relay') ? 'fix-relay' : 'fix-daemon';
      const chat = makeChat({ id: `chat-${plan}`, subject: { kind: 'plan', id: plan } });
      if (method === 'POST' && String(path).endsWith('/chat'))
        return new Promise((resolve) => (openLate = () => resolve(chat as never)));
      return Promise.resolve(chat as never);
    });
    const onnew = vi.fn();
    const { rerender } = render(Chat, { props: { subject, scope: 'plan', onnew } });
    await screen.findByText('Fix Relay Transport');
    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    await vi.waitFor(() =>
      expect(apiClient.request).toHaveBeenCalledWith('POST', '/api/v1/plans/fix-relay/chat'),
    );

    await rerender({ subject: { kind: 'plan', id: 'fix-daemon', title: 'Fix Daemon' } });
    await screen.findByText('Fix Daemon');
    const field = screen.getByRole('textbox', { name: 'Your message' });
    const { answer } = await stopIn(field);
    openLate();
    await vi.waitFor(() => expect(onnew).toHaveBeenCalledOnce());
    answer();

    await vi.waitFor(() => expect(field).toHaveValue('Add a retry.'));
  });

  it('renders a completed notice line without announcing it again', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        turns: [
          {
            turn_id: 't-notice',
            kind: 'notice',
            author: 'planner',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: null,
            text: '',
            steps: [],
            refs: [],
            at: '2026-11-27T10:43:00Z',
            reason: null,
            lines: [
              {
                key: 'chat.line.task_ended',
                args: { task_id: 'TASK-3', outcome: 'done' },
                refs: [],
                at: '2026-11-27T10:43:00Z',
              },
            ],
          },
        ],
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });
    expect(await screen.findByText(/TASK-3 done/)).toBeInTheDocument();
    const live = await screen.findByTestId('chat-announcement');
    expect(live.textContent).toBe('');
  });

  const openingTurns: Array<{ name: string; turn: LocalChatTurn }> = [
    {
      name: 'a completed reply',
      turn: {
        turn_id: 't-reply',
        kind: 'message',
        author: 'planner',
        status: 'complete',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: 'The finished historic reply.',
        steps: [],
        refs: [],
        at: '2026-11-27T10:43:00Z',
        reason: null,
        lines: [],
      },
    },
    {
      name: 'a notice',
      turn: {
        turn_id: 't-notice',
        kind: 'notice',
        author: 'planner',
        status: 'complete',
        format: 'plain',
        untrusted: false,
        model: null,
        text: '',
        steps: [],
        refs: [],
        at: '2026-11-27T10:43:00Z',
        reason: null,
        lines: [
          {
            key: 'chat.line.task_ended',
            args: { task_id: 'TASK-3', outcome: 'done' },
            refs: [],
            at: '2026-11-27T10:43:00Z',
          },
        ],
      },
    },
    {
      name: 'a stopped turn',
      turn: {
        turn_id: 't-stopped',
        kind: 'message',
        author: 'planner',
        status: 'stopped',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: '',
        steps: [],
        refs: [],
        at: '2026-11-27T10:43:00Z',
        reason: null,
        lines: [],
      },
    },
  ];

  it.each(openingTurns)(
    'writes nothing into the live region when a chat opens on a snapshot whose newest turn is $name',
    async ({ turn }) => {
      vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
      vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ turns: [turn] }));

      render(Chat, { props: { subject, scope: 'plan' } });
      const live = await screen.findByTestId('chat-announcement');
      await screen.findByRole('log');
      await tick();

      expect(live.textContent?.trim()).toBe('');
    },
  );

  it('reads a streamed reply once: its text is in the log once and the live region stays empty', async () => {
    let emitEvent: (event: string, data: unknown) => void = () => {};
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, onEvent) => {
      emitEvent = onEvent;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(makeChat({ turns: [] }));

    render(Chat, { props: { subject, scope: 'plan' } });
    await screen.findByText('Ask planner about the whole plan.');

    emitEvent('chat.turn.started', {
      chat_id: 'chat-101',
      turn_id: 't-live',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      model: 'sonnet',
      context: { knows: [], as_of: '2026-11-27T10:42:00Z' },
      text: null,
    });
    await screen.findByRole('button', { name: 'Stop the reply' });
    emitEvent('chat.turn.delta', { chat_id: 'chat-101', turn_id: 't-live', text: 'Hello ' });
    emitEvent('chat.turn.delta', { chat_id: 'chat-101', turn_id: 't-live', text: 'world' });
    emitEvent('chat.turn.completed', {
      chat_id: 'chat-101',
      turn_id: 't-live',
      kind: 'message',
      status: 'complete',
      untrusted: false,
      text: 'Hello world',
      refs: [],
      reason: null,
      lines: [],
    });
    await vi.waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Stop the reply' })).toBeNull(),
    );
    await tick();

    expect(within(screen.getByRole('log')).getAllByText('Hello world')).toHaveLength(1);
    expect(screen.getAllByText('Hello world')).toHaveLength(1);
    expect(screen.getByTestId('chat-announcement').textContent?.trim()).toBe('');
  });

  it('stays silent on the proposal the first snapshot already carries', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        turns: [oneTurn()],
        proposal: {
          turn_id: 't-seeded',
          reply_turn_id: 't-0',
          kind: 'revision',
          summary: 'Seeded',
          applies: null,
          before: null,
          after: null,
          state: 'open',
          finding: null,
        },
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });
    const live = await screen.findByTestId('chat-announcement');
    await vi.waitFor(() => expect(screen.getByTestId('chat-pinned-proposal')).toBeInTheDocument());
    expect(live.textContent).toBe('');
  });

  it('announces the first proposal that arrives after an empty snapshot', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    const seeded = makeChat({ turns: [oneTurn()] });
    const fresh = makeChat({
      proposal: {
        turn_id: 't-prop',
        reply_turn_id: 't-1',
        kind: 'revision',
        summary: 'Fresh',
        applies: null,
        before: null,
        after: null,
        state: 'open',
        finding: null,
      },
      turns: [oneTurn()],
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(seeded);

    render(Chat, { props: { subject, scope: 'plan' } });
    const live = await screen.findByTestId('chat-announcement');
    await vi.waitFor(() => expect(live.textContent).toBe(''));

    vi.spyOn(apiClient, 'request').mockResolvedValue(fresh);
    onEvent?.('chat.proposal', {
      chat_id: 'chat-101',
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'revision',
      state: 'open',
    });

    await vi.waitFor(() => expect(live.textContent).toBe('Proposal: Change to the plan'));
  });

  it('pins the open proposal above the composer and shows it on request', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        proposal: {
          turn_id: 't-prop',
          reply_turn_id: 't-1',
          kind: 'revision',
          summary: 'Update tasks',
          applies: null,
          before: 'a',
          after: 'b',
          state: 'open',
          finding: null,
        },
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });
    const pinned = await screen.findByTestId('chat-pinned-proposal');
    expect(pinned).toHaveTextContent('1 open proposal: Change to the plan');
    expect(screen.getByRole('button', { name: 'Show it' })).toBeInTheDocument();
  });

  it('updates the knows line with the context of the latest turn', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        id: 'chat-101',
        context: {
          knows: [{ key: 'chat.knows.version', args: { version: 7 } }],
          as_of: '2026-11-27T10:42:00Z',
        },
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });
    expect(await screen.findByText(/planner knows:.*version 7/)).toBeInTheDocument();

    onEvent?.('chat.turn.started', {
      chat_id: 'chat-101',
      turn_id: 't-new',
      kind: 'message',
      author: 'planner',
      format: 'markdown',
      untrusted: false,
      context: {
        knows: [{ key: 'chat.knows.version', args: { version: 8 } }],
        as_of: '2026-11-27T11:00:00Z',
      },
    });

    await vi.waitFor(() =>
      expect(screen.getByText(/planner knows:/)).toHaveTextContent('version 8'),
    );
  });

  it.each([
    ['proposal_carried' as const, 'The proposal was carried out'],
    ['subject_ended' as const, 'has ended; the chat has ended with it'],
  ])('says why the chat ended for %s', async (endedBy, expected) => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({ id: 'chat-101', turns: [oneTurn()] }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });
    await screen.findByText('Fix Relay Transport');

    onEvent?.('chat.ended', {
      chat_id: 'chat-101',
      ended_by: endedBy,
    });
    await vi.waitFor(() =>
      expect(screen.getByTestId('chat-ended-notice')).toHaveTextContent(expected),
    );
  });

  it('names an answered decision without an absent device, never an empty parenthesis', async () => {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        id: 'chat-101',
        subject: { kind: 'decision', id: 'Q-007' },
        turns: [oneTurn()],
      }),
    );

    render(Chat, {
      props: {
        subject: { kind: 'decision', id: 'Q-007', scope: { kind: 'plan', id: 'fix-relay' } },
        scope: 'decision',
      },
    });
    await screen.findByText('Q-007');

    onEvent?.('chat.ended', {
      chat_id: 'chat-101',
      ended_by: 'answered_elsewhere',
      channel: 'web',
    });

    await vi.waitFor(() =>
      expect(screen.getByTestId('chat-ended-notice')).toHaveTextContent(
        'Q-007 was answered in the web app; the chat has ended.',
      ),
    );
    expect(screen.getByTestId('chat-ended-notice')).not.toHaveTextContent('(—)');
  });

  it('keeps the chat open with the follow-up line once ended work starts a plan', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        proposal: {
          turn_id: 't-prop',
          reply_turn_id: 't-1',
          kind: 'follow_up',
          summary: 'Start the follow-up plan',
          applies: null,
          before: null,
          after: null,
          state: 'applied',
          finding: null,
        },
        turns: [
          {
            turn_id: 't-prop',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: null,
            text: 'Here is the follow-up.',
            steps: [],
            refs: [],
            at: '2026-11-27T10:43:00Z',
            reason: null,
            lines: [],
          },
        ],
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });

    expect(await screen.findByTestId('proposal-folded')).toHaveTextContent(
      'go on with its sources',
    );
    expect(screen.getByRole('link', { name: 'Open it' })).toHaveAttribute('href', '/start');
    expect(screen.queryByTestId('chat-ended-notice')).toBeNull();
  });

  it('keeps a refused proposal pinned and still asks before New chat', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockResolvedValue(
      makeChat({
        turns: [oneTurn()],
        proposal: {
          turn_id: 't-prop',
          reply_turn_id: 't-1',
          kind: 'revision',
          summary: 'Refused',
          applies: null,
          before: null,
          after: null,
          state: 'refused',
          finding: { key: 'chat.finding.check_failed', args: { reason: 'stale' } },
        },
      }),
    );

    render(Chat, { props: { subject, scope: 'plan' } });

    expect(await screen.findByTestId('chat-pinned-proposal')).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    expect(await screen.findByText('Start a new chat?')).toBeInTheDocument();
  });

  it('names the version an applied revision made', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation(async (_method, path) => {
      if (path === '/api/v1/plans/fix-relay/process') {
        return {
          instance_version: 8,
          origin: { kind: 'chat', chat_id: 'chat-101', turn_id: 't-prop' },
        };
      }
      return makeChat({
        turns: [
          oneTurn(),
          {
            turn_id: 't-prop',
            kind: 'message',
            author: 'planner',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            model: null,
            text: 'I proposed a change.',
            steps: [],
            refs: [],
            at: '2026-11-27T10:44:00Z',
            reason: null,
            lines: [],
          },
        ],
        proposal: {
          turn_id: 't-prop',
          reply_turn_id: 't-1',
          kind: 'revision',
          summary: 'Applied',
          applies: null,
          before: null,
          after: null,
          state: 'applied',
          finding: null,
        },
      });
    });

    render(Chat, { props: { subject, scope: 'plan' } });

    await vi.waitFor(() =>
      expect(screen.getByTestId('proposal-folded')).toHaveTextContent(
        "the plan's version becomes 8",
      ),
    );
  });

  it('closes New chat confirmation on cancel and restores failed draft via Edit', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path) => {
      if (method === 'GET') {
        return makeChat({
          proposal: {
            turn_id: 't-prop',
            reply_turn_id: 't-1',
            kind: 'revision',
            summary: 'Update tasks',
            applies: null,
            before: null,
            after: null,
            state: 'open',
            finding: null,
          },
        });
      }
      if (method === 'POST' && path.endsWith('/turns')) {
        throw new Error('network_offline');
      }
      return makeChat();
    });

    render(Chat, { props: { subject, scope: 'plan' } });
    await screen.findByText('Fix Relay Transport');

    await fireEvent.click(screen.getByRole('button', { name: 'New chat' }));
    await fireEvent.click(await screen.findByRole('button', { name: 'Cancel' }));
    expect(screen.queryByText('Start a new chat?')).toBeNull();

    const field = screen.getByRole('textbox', { name: 'Your message' }) as HTMLTextAreaElement;
    await fireEvent.input(field, { target: { value: 'Retry me' } });
    await fireEvent.keyDown(field, { key: 'Enter' });
    const editBtn = await screen.findByRole('button', { name: 'Edit the message' });
    await fireEvent.click(editBtn);
    expect(field.value).toBe('Retry me');
    expect(field).toHaveFocus();
  });

  it('asks again under a new id when Try again retries a lost reply whose operator turn holds one', async () => {
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    const sentPayloads: Array<{ text: string; client_turn_id: string }> = [];
    const turns: LocalChatTurn[] = [
      {
        turn_id: 't-op',
        client_turn_id: 'ct-op',
        kind: 'message',
        author: 'operator',
        status: 'complete',
        format: 'plain',
        untrusted: false,
        model: null,
        text: 'Send this once',
        steps: [],
        refs: [],
        at: '2026-11-27T10:00:00Z',
        reason: null,
        lines: [],
      },
      {
        turn_id: 't-lost',
        kind: 'message',
        author: 'planner',
        status: 'failed',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: '',
        steps: [],
        refs: [],
        at: '2026-11-27T10:01:00Z',
        reason: { key: 'chat.reason.lost', args: { reason: 'timeout' } },
        lines: [],
      },
    ];
    vi.spyOn(apiClient, 'request').mockImplementation(async (method, path, body) => {
      if (method === 'GET') {
        return makeChat({ turns });
      }
      if (method === 'POST' && path.endsWith('/turns')) {
        sentPayloads.push(body as { text: string; client_turn_id: string });
        return { turn_id: 't-new' };
      }
      return makeChat();
    });

    render(Chat, { props: { subject, scope: 'plan' } });

    await screen.findByText('Send this once');
    await fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    await vi.waitFor(() => expect(sentPayloads).toHaveLength(1));
    expect(sentPayloads[0].text).toBe('Send this once');
    expect(sentPayloads[0].client_turn_id).toBeTruthy();
    expect(sentPayloads[0].client_turn_id).not.toBe('ct-op');
    await vi.waitFor(() => expect(screen.getAllByText('Send this once')).toHaveLength(2));
  });

  it.each([false, true])(
    'shows the failed act line after an accept refusal and not the older-turns error (hasOlder=%s)',
    async (hasOlder) => {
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
        if (method === 'POST' && path.endsWith('/proposal/accept')) {
          throw new Error('network_offline');
        }
        return makeChat({
          before: hasOlder ? 't-0' : null,
          proposal,
          turns: [{ ...oneTurn(), turn_id: 't-prop' }],
        });
      });

      render(Chat, { props: { subject, scope: 'plan' } });

      await screen.findByText('Fix Relay Transport');
      await fireEvent.click(await screen.findByRole('button', { name: 'Accept' }));

      expect(await screen.findByText('Could not accept the proposal.')).toBeInTheDocument();
      expect(screen.queryByText('Could not load the earlier turns.')).toBeNull();
    },
  );

  it('follows a change of subject: the chat of the new subject is read', async () => {
    const reads: string[] = [];
    vi.spyOn(apiClient, 'subscribePathEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'request').mockImplementation((method, path) => {
      reads.push(`${method}:${path}`);
      const next = String(path).includes('/plan-b/');
      return Promise.resolve(
        makeChat({
          id: next ? 'chat-b' : 'chat-a',
          subject: { kind: 'plan', id: next ? 'plan-b' : 'fix-relay' },
        }),
      ) as never;
    });

    const rendered = render(Chat, { props: { subject, scope: 'plan' } });
    await screen.findByText('Fix Relay Transport');

    await rendered.rerender({
      subject: { kind: 'plan', id: 'plan-b', title: 'Plan B' },
      scope: 'plan',
    });

    await vi.waitFor(() =>
      expect(reads.some((read) => read.includes('/plans/plan-b/chat'))).toBe(true),
    );
    expect(await screen.findByText('Plan B')).toBeInTheDocument();
  });
});
