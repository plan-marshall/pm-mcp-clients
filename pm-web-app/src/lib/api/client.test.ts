import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import {
  ApiClient,
  identityMarkRecordOf,
  identityMarkRefusalIn,
  identityMarkRefusalOf,
  normaliseReportItem,
  type DecisionEnvelope,
} from './client';
import { scenario, type ScenarioName } from '../test/scenarioMockFetch';
import { errorCodeOf, isClientError, isStorageUnavailable } from './errors';

describe('ApiClient', () => {
  let client: ApiClient;

  beforeEach(() => {
    localStorage.clear();
    client = new ApiClient('http://localhost:7420');
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it.each([
    ['204', { ok: true, status: 204 }],
    ['205', { ok: true, status: 205 }],
    [
      '200 that announces no content',
      { ok: true, status: 200, headers: new Headers({ 'Content-Length': '0' }) },
    ],
  ])(
    'takes an answer %s without a body as the success of a call that expects none (WC-067)',
    async (_case, answer) => {
      // Arrange: a body that holds no JSON, as an empty one does
      localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
      const offline = vi.fn();
      client.setOnOffline(offline);
      globalThis.fetch = vi.fn().mockResolvedValue({
        ...answer,
        json: () => Promise.reject(new SyntaxError('Unexpected end of JSON input')),
      }) as unknown as typeof fetch;

      // Act & Assert
      await expect(client.revokeDevice('dev-1')).resolves.toBeUndefined();
      expect(offline).not.toHaveBeenCalled();
    },
  );

  describe('an empty answer to a call that expects a record', () => {
    const EMPTY = [
      ['204', { ok: true, status: 204 }],
      [
        '200 that announces no content',
        { ok: true, status: 200, headers: new Headers({ 'Content-Length': '0' }) },
      ],
    ] as const;

    /** @param answer the answer of the runtime, whose body holds no JSON */
    function answerWith(answer: object): void {
      globalThis.fetch = vi.fn().mockResolvedValue({
        ...answer,
        json: () => Promise.reject(new SyntaxError('Unexpected end of JSON input')),
      }) as unknown as typeof fetch;
    }

    it.each(EMPTY)(
      'is an unreadable answer, never a record that is not there (%s)',
      async (_case, answer) => {
        localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
        answerWith(answer);

        const failure = await client.getUnclaimedLessons('pm-mcp-clients').catch((e: unknown) => e);

        expect(isClientError(failure)).toBe(true);
        expect(errorCodeOf(failure)).toBe('invalid_response');
      },
    );

    it.each(EMPTY)('is no pairing, and no word about site data (%s)', async (_case, answer) => {
      answerWith(answer);

      const failure = await client.pair('KXQB-MRTN').catch((e: unknown) => e);

      expect(isStorageUnavailable(failure)).toBe(false);
      expect(errorCodeOf(failure)).toBe('invalid_response');
      expect(client.isPaired()).toBe(false);
    });

    it('is no pairing where the record names no secret', async () => {
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => ({ device_id: 'dev-1', label: 'Firefox' }),
      }) as unknown as typeof fetch;

      const failure = await client.pair('KXQB-MRTN').catch((e: unknown) => e);

      expect(isStorageUnavailable(failure)).toBe(false);
      expect(failure).toMatchObject({
        code: 'invalid_response',
        member: 'PairingResponse.device_secret',
      });
      expect(client.isPaired()).toBe(false);
    });
  });

  it('still reports an answer whose body is cut short as an unknown outcome', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.reject(new SyntaxError('Unexpected end of JSON input')),
    }) as unknown as typeof fetch;

    await expect(client.request('GET', '/api/v1/status')).rejects.toThrow('network_offline');
  });

  it('refuses a configuration whose speech methods are no list as an unreadable answer (WC-071)', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [{ key: 'transcribe.methods', value: 'local' }],
    }) as unknown as typeof fetch;

    // Act
    const failure = await client.getProjectSpeechMethods('pm-mcp-clients').catch((e: unknown) => e);

    // Assert: the client's own code, never the daemon's code of a refused decision answer
    expect(errorCodeOf(failure)).toBe('invalid_response');
  });

  it('says that the code is spent when the browser refuses to keep the pairing it was given (WC-032)', async () => {
    // Arrange: the runtime redeems the code, and the browser's storage takes nothing
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ device_secret: 'pmw_secret_123', device_id: 'dev-1', label: 'Firefox' }),
    }) as unknown as typeof fetch;
    // The secret is really kept before the next write fails: a pairing left half-kept would show.
    const store = globalThis.localStorage.setItem.bind(globalThis.localStorage);
    const keep = vi.spyOn(globalThis.localStorage, 'setItem').mockImplementation((key, value) => {
      if (key === 'pm_device_id') throw new DOMException('quota', 'QuotaExceededError');
      store(key, value);
    });

    // Act
    const failure = await client.pair('KXQB-MRTN').catch((e: unknown) => e);
    keep.mockRestore();

    // Assert
    expect(isStorageUnavailable(failure)).toBe(true);
    expect(failure).toMatchObject({ codeSpent: true });
    expect(client.isPaired()).toBe(false);
  });

  it('pairs successfully and saves credentials in localStorage', async () => {
    // Arrange
    const mockResponse = {
      device_secret: 'pmw_secret_123',
      device_id: 'mock-device-1',
      label: 'Test Browser',
    };

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => mockResponse,
    });

    // Act
    const res = await client.pair('KXQB-MRTN');

    // Assert
    expect(res.device_secret).toBe('pmw_secret_123');
    expect(client.getSecret()).toBe('pmw_secret_123');
    expect(client.getLabel()).toBe('Test Browser');
    expect(client.isPaired()).toBe(true);
  });

  it('throws an error when pairing fails with 400', async () => {
    // Arrange
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ error: 'invalid_code', message: 'Code does not match' }),
    });

    // Act & Assert
    await expect(client.pair('WRONGCODE')).rejects.toThrow('invalid_code');
    expect(client.isPaired()).toBe(false);
  });

  it('attaches Authorization header when secret is present', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    let capturedHeaders: Record<string, string> = {};

    globalThis.fetch = vi.fn().mockImplementation((_url, init) => {
      capturedHeaders = init?.headers as Record<string, string>;
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ status: 'ready' }),
      });
    });

    // Act
    const status = await client.getStatus();

    // Assert
    expect(status.status).toBe('ready');
    expect(capturedHeaders['Authorization']).toBe('Bearer pmw_stored_secret');
  });

  it('clears credentials and triggers callback on 401 unauthorized', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_revoked');
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);

    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ error: 'unauthorized' }),
    });

    // Act & Assert
    await expect(client.getStatus()).rejects.toThrow('unauthorized');
    expect(client.getSecret()).toBeNull();
    expect(onRevoked).toHaveBeenCalledWith('unauthorized');
  });

  it('keeps the new pairing when a request of the ended one is refused late', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);
    let refuse: () => void = () => {};
    globalThis.fetch = vi.fn().mockReturnValue(
      new Promise((resolve) => {
        refuse = () => resolve({ ok: false, status: 401, json: async () => ({}) });
      }),
    );
    const late = client.getStatus();

    localStorage.setItem('pm_device_secret', 'pmw_new');
    refuse();

    await expect(late).rejects.toThrow('unauthorized');
    expect(client.getSecret()).toBe('pmw_new');
    expect(onRevoked).not.toHaveBeenCalled();
  });

  it.each([
    ['tells the end nobody heard to the one who listens later', null, 1],
    ['forgets it where the browser was paired again meanwhile', 'pmw_new', 0],
  ])('%s', async (_case, secret, calls) => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: false, status: 401, json: async () => ({}) });
    await expect(client.getStatus()).rejects.toThrow('unauthorized');
    if (secret !== null) localStorage.setItem('pm_device_secret', secret);
    const onRevoked = vi.fn();

    client.setOnRevoked(onRevoked);

    expect(onRevoked).toHaveBeenCalledTimes(calls);
    // It is told once, whoever listens next.
    client.setOnRevoked(onRevoked);
    expect(onRevoked).toHaveBeenCalledTimes(calls);
  });

  it('keeps the new pairing when the stream of the ended one closes late', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);
    let close: () => void = () => {};
    const body = new ReadableStream({
      start(controller) {
        close = () => {
          const last = 'event: stream.closed\ndata: {"reason":"device_revoked"}\n\n';
          controller.enqueue(new TextEncoder().encode(last));
          controller.close();
        };
      },
    });
    const fetched = vi.fn().mockResolvedValue({ ok: true, status: 200, body });
    globalThis.fetch = fetched as unknown as typeof fetch;
    const listener = vi.fn();
    const off = client.subscribeEvents(listener);
    await vi.waitFor(() => expect(fetched).toHaveBeenCalled());

    localStorage.setItem('pm_device_secret', 'pmw_new');
    close();

    const last = ['stream.closed', { reason: 'device_revoked' }];
    await vi.waitFor(() => expect(listener).toHaveBeenCalledWith(...last));
    off();
    expect(client.getSecret()).toBe('pmw_new');
    expect(onRevoked).not.toHaveBeenCalled();
  });

  describe('a stream whose pairing another tab replaced', () => {
    const REVOKED = 'id: 41\nevent: stream.closed\ndata: {"reason":"device_revoked"}\n\n';
    let states: string[];
    let fetched: ReturnType<typeof vi.fn>;
    let answer: (response: unknown) => void;
    let cancelled: ReturnType<typeof vi.fn<() => void>>;

    /** @param status the status the stream is answered with @param text what it delivers */
    function answerWith(status: number, text = ''): void {
      const body = new ReadableStream({
        start: (controller) => controller.enqueue(new TextEncoder().encode(text)),
        cancel: () => cancelled(),
      });
      answer({ ok: status === 200, status, body, json: async () => ({}) });
    }

    beforeEach(() => {
      vi.useFakeTimers();
      localStorage.setItem('pm_device_secret', 'pmw_ended');
      states = [];
      cancelled = vi.fn<() => void>();
      client.setOnStreamState((state) => states.push(state));
      fetched = vi.fn(() => new Promise((resolve) => (answer = resolve)));
      globalThis.fetch = fetched as unknown as typeof fetch;
    });

    afterEach(() => vi.useRealTimers());

    it.each([
      ['is told that its device was revoked', 200, REVOKED],
      ['is refused', 401, ''],
    ])('goes on with the new one when it %s', async (_case, status, text) => {
      const off = client.subscribeEvents(() => {});
      localStorage.setItem('pm_device_secret', 'pmw_new');

      answerWith(status, text);
      await vi.advanceTimersByTimeAsync(2_000);

      expect(fetched).toHaveBeenCalledTimes(2);
      // The position belongs to the stream of the ended pairing, whose end a replay would repeat.
      expect(fetched.mock.calls[1][1].headers).toEqual({ Authorization: 'Bearer pmw_new' });
      expect(cancelled).toHaveBeenCalledTimes(status === 200 ? 1 : 0);
      expect(states).not.toContain('offline');
      off();
    });

    it('is not counted as a failure of the connection', async () => {
      const off = client.subscribeEvents(() => {});
      for (let attempt = 1; attempt < 10; attempt += 1) {
        answerWith(503);
        await vi.advanceTimersByTimeAsync(2_000);
      }
      expect(fetched).toHaveBeenCalledTimes(10);
      localStorage.setItem('pm_device_secret', 'pmw_new');

      answerWith(401);
      await vi.advanceTimersByTimeAsync(2_000);

      expect(fetched).toHaveBeenCalledTimes(11);
      expect(states).not.toContain('offline');
      off();
    });

    it('is back at its quick pace also after it had given up, for the machine answered', async () => {
      const off = client.subscribeEvents(() => {});
      for (let attempt = 1; attempt <= 10; attempt += 1) {
        answerWith(503);
        await vi.advanceTimersByTimeAsync(attempt < 10 ? 2_000 : 0);
      }
      expect(states.at(-1)).toBe('offline');
      window.dispatchEvent(new Event('focus'));
      expect(fetched).toHaveBeenCalledTimes(11);
      localStorage.setItem('pm_device_secret', 'pmw_new');

      answerWith(401);
      await vi.advanceTimersByTimeAsync(2_000);

      expect(fetched).toHaveBeenCalledTimes(12);
      expect(states.at(-1)).not.toBe('offline');
      off();
    });

    it('ends, and says so, when no pairing is left at its next attempt', async () => {
      const onRevoked = vi.fn();
      client.setOnRevoked(onRevoked);
      const off = client.subscribeEvents(() => {});
      localStorage.setItem('pm_device_secret', 'pmw_new');
      answerWith(200, REVOKED);
      await vi.advanceTimersByTimeAsync(1_000);

      localStorage.removeItem('pm_device_secret');
      await vi.advanceTimersByTimeAsync(1_000);

      expect(fetched).toHaveBeenCalledOnce();
      expect(states.at(-1)).toBe('offline');
      expect(onRevoked).toHaveBeenCalledExactlyOnceWith('unauthorized');
      off();
    });
  });

  it('rejects protocol-relative and slash-backslash paths', async () => {
    await expect(client.request('GET', '//attacker.com')).rejects.toThrow('Invalid request path');
    await expect(client.request('GET', '/\\attacker.com')).rejects.toThrow('Invalid request path');
    await expect(client.request('GET', 'http://attacker.com')).rejects.toThrow(
      'Invalid request path',
    );
    await expect(client.request('GET', '/\t/attacker.example/path')).rejects.toThrow(
      'Invalid request path',
    );
    await expect(client.request('GET', '/\n/attacker.example/path')).rejects.toThrow(
      'Invalid request path',
    );
  });

  it('fetches a message catalogue via API', async () => {
    // Arrange
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      if (url.endsWith('/api/v1/messages/en/common')) {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ 'web.common.copy': 'Copy' }),
        });
      }
      return Promise.reject(new Error(`Unexpected url: ${url}`));
    });

    // Act
    const messages = await client.getMessages('en', 'common');

    // Assert
    expect(messages['web.common.copy']).toBe('Copy');
  });

  describe('a decision is answered below the scope that asked it', () => {
    const SCOPES: [string, Partial<DecisionEnvelope>, string][] = [
      ['a plan', { scope: 'plan', plan: 'p 1' }, '/api/v1/plans/p%201/decisions/Q-7'],
      ['an epic', { scope: 'epic', address: 'e-1/Q-7' }, '/api/v1/epics/e-1/decisions/Q-7'],
      ['an entry', { scope: 'entry', address: 'ent-1/Q-7' }, '/api/v1/entries/ent-1/decisions/Q-7'],
      [
        'a setup',
        { scope: 'setup', project: 'pm' },
        '/api/v1/projects/pm/workspace/decisions/Q-7',
      ],
      [
        'the machine',
        { scope: 'machine', address: 'machine/Q-7' },
        '/api/v1/machine/decisions/Q-7',
      ],
    ];

    /** @returns the requests sent, each as its method, path and body */
    function serve(): [string, string, unknown][] {
      const sent: [string, string, unknown][] = [];
      globalThis.fetch = vi.fn().mockImplementation(async (url: string, init?: RequestInit) => {
        sent.push([
          init?.method ?? 'GET',
          url.replace('http://localhost:7420', ''),
          JSON.parse(String(init?.body ?? 'null')),
        ]);
        return { ok: true, status: 200, json: async () => ({}) };
      });
      return sent;
    }

    it.each(SCOPES)('%s, with the revision that was shown', async (_name, scope, path) => {
      const sent = serve();
      const decision = { id: 'Q-7', revision: 4, scope: 'plan', ...scope };

      await client.getDecision(decision);
      await client.answerDecision(decision, { option: '2' });
      await client.interpretDecision(decision, 'rebase');
      await client.withdrawDecision(decision);

      expect(sent).toEqual([
        ['GET', path, null],
        ['POST', `${path}/answer`, { option: '2', revision: 4 }],
        ['POST', `${path}/interpret`, { words: 'rebase' }],
        ['POST', `${path}/withdraw`, { revision: 4 }],
      ]);
    });

    it.each([
      ['a scope this version does not know', { scope: 'galaxy', address: 'g-1/Q-7' }],
      ['an epic whose address is not served', { scope: 'epic' }],
    ])('sends nothing for %s', async (_name, scope) => {
      const sent = serve();
      const decision = { id: 'Q-7', revision: 4, ...scope };

      for (const act of [
        () => client.getDecision(decision),
        () => client.answerDecision(decision, { option: '2' }),
        () => client.interpretDecision(decision, 'rebase'),
        () => client.withdrawDecision(decision),
      ]) {
        await expect(act()).rejects.toThrow('decision_scope_unknown');
      }

      expect(sent).toEqual([]);
      expect(client.takeLocalAnswer('/api/v1/epics/g-1/decisions/Q-7')).toBe(false);
    });
  });

  it('fetches decisions and answers a decision', async () => {
    // Arrange
    const decision = { id: 'Q-007', revision: 1, scope: 'plan', plan: 'fix-relay' };
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      if (url.includes('/api/v1/decisions?project=pm-mcp-clients')) {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => [{ id: 'Q-007', title: 'Rebase conflict', subject: 'plan fix-relay' }],
        });
      }
      if (url.endsWith('/api/v1/plans/fix-relay/decisions/Q-007/answer') && init?.method === 'POST') {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ ok: true }),
        });
      }
      if (url.endsWith('/api/v1/plans/fix-relay/decisions/Q-007/interpret') && init?.method === 'POST') {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ interpretation_type: 'OPTION', read_back_text: 'Rebase onto main' }),
        });
      }
      if (url.endsWith('/api/v1/plans/fix-relay/decisions/Q-007/withdraw') && init?.method === 'POST') {
        return Promise.resolve({
          ok: true,
          status: 200,
          json: async () => ({ ok: true }),
        });
      }
      return Promise.reject(new Error(`Unexpected url: ${url}`));
    });

    // Act
    const list = await client.getDecisions({ project: 'pm-mcp-clients' });
    const answerRes = await client.answerDecision(decision, { option: '2' });
    const interp = await client.interpretDecision(decision, 'rebase');
    const withdrawRes = await client.withdrawDecision(decision);

    // Assert
    expect(list).toHaveLength(1);
    expect(list[0].id).toBe('Q-007');
    expect(answerRes.ok).toBe(true);
    expect(interp.read_back_text).toBe('Rebase onto main');
    expect(withdrawRes.ok).toBe(true);
  });

  it('fetches system snapshot with query parameters', async () => {
    let capturedUrl = '';
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      capturedUrl = url;
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({
          runtime: { version: '0.9.1' },
          work: { tasks_running: 4 },
          workers: [],
          jobs: {},
          models: [],
          cleanup: { plans_count: 12, freed_bytes: 1932735283 },
          window: 'today',
          project: 'prj-1',
        }),
      });
    });

    const snapshot = await client.getSystemSnapshot('today', 'prj-1');
    expect(capturedUrl).toContain('/api/v1/system?window=today&project=prj-1');
    expect(snapshot.runtime.version).toBe('0.9.1');
    expect(snapshot.cleanup.freed_bytes).toBe(1932735283);
  });

  it('posts the bulk read as report_ids and never a bare or all body', async () => {
    let readUrl = '';
    let readMethod = '';
    let readBody: unknown = null;
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      readUrl = url;
      readMethod = init?.method || '';
      if (init?.body) {
        readBody = JSON.parse(init.body as string);
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ marked_count: 2 }),
      });
    });

    const result = await client.markAllReportsRead(['rep-0142', 'rep-0139']);

    expect(readMethod).toBe('POST');
    expect(readUrl).toContain('/api/v1/reports/read');
    expect(readBody).toEqual({ report_ids: ['rep-0142', 'rep-0139'] });
    expect(readBody).not.toHaveProperty('all');
    expect(result.marked_count).toBe(2);
  });

  it('fetches and normalises a single report item via getReport', async () => {
    let requestUrl = '';
    let requestMethod = '';
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      requestUrl = url;
      requestMethod = init?.method || '';
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({
          id: 'rep-0142',
          title: 'Report 142',
          summary: 'Report summary',
          created: '2026-11-23T10:00:00Z',
          unread: true,
        }),
      });
    });

    const report = await client.getReport('rep-0142');
    expect(requestMethod).toBe('GET');
    expect(requestUrl).toContain('/api/v1/reports/rep-0142');
    expect(report.id).toBe('rep-0142');
    expect(report.title).toBe('Report 142');
  });

  it('handles stopRuntime and withdrawStop lifecycle methods', async () => {
    let stopBody: unknown = null;
    let stopMethod = '';
    globalThis.fetch = vi.fn().mockImplementation((_url: string, init?: RequestInit) => {
      stopMethod = init?.method || '';
      if (init?.body) {
        stopBody = JSON.parse(init.body as string);
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ lifecycle_state: 'draining' }),
      });
    });

    const res = await client.stopRuntime('drain');
    expect(stopMethod).toBe('POST');
    expect(stopBody).toEqual({ now: false, drain: true });
    expect(res.lifecycle_state).toBe('draining');

    await client.withdrawStop();
    expect(stopMethod).toBe('DELETE');
  });

  it('handles cleanup operations: job, execute, remind, and ignore', async () => {
    let lastUrl = '';
    let lastMethod = '';
    let lastBody: unknown = null;

    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      lastUrl = url;
      lastMethod = init?.method || 'GET';
      if (init?.body) {
        lastBody = JSON.parse(init.body as string);
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => {
          if (url.includes('/delete')) {
            return { status: 'deleted', freed_bytes: 1825361100 };
          }
          if (url.endsWith('/system/cleanup/kept') && init?.method === 'PUT') {
            return { released_count: 2 };
          }
          return { job_id: 'cln-0007', summary: { freed_bytes: 1932735283 } };
        },
      });
    });

    const job = await client.getCleanupJob();
    expect(lastUrl).toContain('/api/v1/system/cleanup');
    expect(job.job_id).toBe('cln-0007');

    const deleteRes = await client.executeCleanup('cln-0007', ['item-1']);
    expect(lastUrl).toContain('/api/v1/system/cleanup/cln-0007/delete');
    expect(lastBody).toEqual({ unchecked_ids: ['item-1'] });
    expect(deleteRes.freed_bytes).toBe(1825361100);

    await client.remindCleanup('cln-0007');
    expect(lastUrl).toContain('/api/v1/system/cleanup/cln-0007/remind');
    expect(lastMethod).toBe('POST');

    await client.ignoreCleanup('cln-0007');
    expect(lastUrl).toContain('/api/v1/system/cleanup/cln-0007/ignore');
    expect(lastMethod).toBe('POST');

    const releaseRes = await client.releaseKeptCleanup(['k-1', 'k-2']);
    expect(lastUrl).toContain('/api/v1/system/cleanup/kept');
    expect(lastMethod).toBe('PUT');
    expect(lastBody).toEqual({ item_ids: ['k-1', 'k-2'] });
    expect(releaseRes.released_count).toBe(2);
  });

  it('handles the process-designer workflow methods', async () => {
    let lastUrl = '';
    let lastMethod = '';
    let lastBody: unknown = null;

    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      lastUrl = url;
      lastMethod = init?.method || 'GET';
      if (init?.body) {
        lastBody = JSON.parse(init.body as string);
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => {
          if (url.endsWith('/catalogue')) {
            return {
              scope: 'pm-mcp-clients',
              runtime_version: '0.9.0',
              digest: 'sha256:cat',
              blocks: [],
            };
          }
          if (url.includes('/workflows/validate')) {
            return { valid: true, stages: [], findings: [] };
          }
          if (url.includes('/workflows/')) {
            return {
              unit: 'phase-6-finalize',
              target: 'pm-mcp-clients',
              status: 'landed',
              steps: ['written'],
            };
          }
          return [
            {
              name: 'phase-6-finalize',
              group: 'project_owned',
              level_in_force: 'project',
              levels: [],
            },
          ];
        },
      });
    });

    const units = await client.getWorkflows('pm-mcp-clients');
    expect(lastUrl).toContain('/api/v1/projects/pm-mcp-clients/workflows');
    expect(units[0].name).toBe('phase-6-finalize');

    await client.getWorkflowCatalogue('pm-mcp-clients');
    expect(lastUrl).toContain('/api/v1/projects/pm-mcp-clients/workflows/catalogue');

    const validation = await client.validateWorkflow({ text: 'x', unit_name: 'phase-6-finalize' });
    expect(lastUrl).toContain('/api/v1/workflows/validate');
    expect(lastMethod).toBe('POST');
    expect(validation.valid).toBe(true);

    const placed = await client.placeWorkflowUnit('pm-mcp-clients', 'phase-6-finalize', {
      text: 'x',
    });
    expect(lastUrl).toContain('/api/v1/projects/pm-mcp-clients/workflows/phase-6-finalize');
    expect(lastMethod).toBe('PUT');
    expect(lastBody).toEqual({ text: 'x' });
    expect(placed.status).toBe('landed');

    await client.removeWorkflowUnit(null, 'phase-6-finalize');
    expect(lastUrl).toContain('/api/v1/workflows/phase-6-finalize');
    expect(lastMethod).toBe('DELETE');
  });

  it('reads and steps a project onboarding, keeping a conflict body', async () => {
    // Arrange
    let lastUrl = '';
    let lastMethod = '';
    let lastBody: unknown;
    let status = 200;
    let responseBody: Record<string, unknown> = {
      project_id: 'pm-mcp-clients',
      step: 2,
      state: 'project.identity',
    };
    globalThis.fetch = vi.fn().mockImplementation((url, init) => {
      lastUrl = String(url);
      lastMethod = init?.method ?? 'GET';
      lastBody = init?.body ? JSON.parse(String(init.body)) : undefined;
      return Promise.resolve({
        ok: status < 400,
        status,
        json: async () => responseBody,
      });
    });

    // Act
    const run = await client.getProjectOnboarding('pm-mcp-clients');

    // Assert
    expect(lastMethod).toBe('GET');
    expect(lastUrl).toContain('/api/v1/projects/pm-mcp-clients/onboarding');
    expect(run.step).toBe(2);

    // Arrange: another client changed the value first
    status = 409;
    responseBody = {
      conflict: true,
      current_value: 'landing.main',
      wanted_value: 'landing.files',
      revision: 9,
    };

    // Act
    const conflicted = await client.stepProjectOnboarding('pm-mcp-clients', 'own', {
      value: 'landing.files',
    });

    // Assert
    expect(lastMethod).toBe('POST');
    expect(lastUrl).toContain('/api/v1/projects/pm-mcp-clients/onboarding/step');
    expect(lastBody).toEqual({ step: 'own', value: 'landing.files' });
    expect(conflicted.conflict).toBe(true);
    expect(conflicted.current_value).toBe('landing.main');
  });

  it('saves a project value against the revision it was read at', async () => {
    // Arrange
    let lastBody: unknown;
    let status = 200;
    let responseBody: Record<string, unknown> = { applied: true, conflict: false, revision: 8 };
    globalThis.fetch = vi.fn().mockImplementation((_url, init) => {
      lastBody = init?.body ? JSON.parse(String(init.body)) : undefined;
      return Promise.resolve({
        ok: status < 400,
        status,
        json: async () => responseBody,
      });
    });

    // Act
    const applied = await client.saveProjectSettings(
      'pm-mcp-clients',
      'landing',
      'landing.files',
      7,
    );

    // Assert
    expect(lastBody).toEqual({
      aspect: 'landing',
      value: 'landing.files',
      expected_revision: 7,
    });
    expect(applied.applied).toBe(true);

    // Arrange: the revision moved on
    status = 409;
    responseBody = {
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'landing.pull-request',
    };

    // Act
    const refused = await client.saveProjectSettings(
      'pm-mcp-clients',
      'landing',
      'landing.files',
      7,
    );

    // Assert
    expect(refused.conflict).toBe(true);
    expect(refused.current_value).toBe('landing.pull-request');
  });

  it('persists the favourite order through the explorer contract', async () => {
    // Arrange
    let lastUrl = '';
    let lastMethod = '';
    let lastBody: unknown;
    globalThis.fetch = vi.fn().mockImplementation((url, init) => {
      lastUrl = String(url);
      lastMethod = init?.method ?? 'GET';
      lastBody = init?.body ? JSON.parse(String(init.body)) : undefined;
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ status: 'ok', project_ids: ['pm-mcp-core', 'pm-mcp-clients'] }),
      });
    });

    // Act
    const result = await client.reorderFavouriteProjects(['pm-mcp-core', 'pm-mcp-clients']);

    // Assert
    expect(lastMethod).toBe('PUT');
    expect(lastUrl).toContain('/api/v1/explorer/favourites');
    expect(lastBody).toEqual({ project_ids: ['pm-mcp-core', 'pm-mcp-clients'] });
    expect(result.project_ids).toEqual(['pm-mcp-core', 'pm-mcp-clients']);
  });

  it('clears the pairing when a conflict-capable call is refused with 401', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_revoked');
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ error: 'unauthorized' }),
    });

    // Act & Assert
    await expect(
      client.saveProjectSettings('pm-mcp-clients', 'landing', 'landing.files', 7),
    ).rejects.toThrow('unauthorized');
    expect(onRevoked).toHaveBeenCalledWith('unauthorized');
    expect(client.isPaired()).toBe(false);
  });

  it('leaves the pairing untouched when an unauthenticated call is refused with 401', async () => {
    // Arrange: no secret is stored, so this 401 says "pair first", not "pairing revoked".
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ error: 'unauthorized' }),
    });

    // Act & Assert
    await expect(client.getStatus()).rejects.toThrow('unauthorized');
    expect(onRevoked).not.toHaveBeenCalled();
    expect(client.getSecret()).toBeNull();
  });

  it('gives the withdraw of a stop a deadline of its own when the caller brings none', async () => {
    // Arrange: a runtime that never answers the DELETE.
    const timeout = vi.spyOn(AbortSignal, 'timeout');
    let capturedSignal: AbortSignal | undefined;
    globalThis.fetch = vi.fn().mockImplementation((_url, init) => {
      capturedSignal = (init as RequestInit)?.signal as AbortSignal | undefined;
      return new Promise(() => {});
    });

    // Act: the caller passes no signal, so the client's own bound is the one that applies.
    void client.withdrawStop();

    // Assert: the request is bounded by the client's 15-second deadline.
    expect(timeout).toHaveBeenCalledWith(15_000);
    expect(capturedSignal).toBeInstanceOf(AbortSignal);
    expect(capturedSignal?.aborted).toBe(false);
  });

  it('ends a request that never answers in the timeout code after the client limit', async () => {
    // Arrange: the client's own deadline has passed and the fetch reports the abort.
    const timeout = vi.spyOn(AbortSignal, 'timeout').mockReturnValue(AbortSignal.abort());
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    // Act & Assert: the failure is the typed timeout, not a bare AbortError.
    await expect(client.getReports()).rejects.toMatchObject({ code: 'timeout' });
    expect(timeout).toHaveBeenCalledWith(15_000);
  });

  it('reports a caller deadline that fires mid-body as the timeout code', async () => {
    // Arrange: the status line arrives, and the caller's own deadline fires while the body is read.
    const controller = new AbortController();
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        controller.abort(new DOMException('The operation timed out.', 'TimeoutError'));
        throw new TypeError('The operation was aborted');
      },
    });

    // Act & Assert: the same bound says the same thing whether it fires before or inside the body.
    await expect(client.getStatus(controller.signal)).rejects.toMatchObject({ code: 'timeout' });
  });

  it('ends a request that never answers in the timeout code when the limit passes, and not before', async () => {
    // Arrange: a runtime that never answers, and the client's own bound driven by the fake clock.
    vi.useFakeTimers();
    const deadline = new AbortController();
    vi.spyOn(AbortSignal, 'timeout').mockImplementation((milliseconds: number) => {
      setTimeout(
        () => deadline.abort(new DOMException('The operation timed out.', 'TimeoutError')),
        milliseconds,
      );
      return deadline.signal;
    });
    globalThis.fetch = vi.fn().mockImplementation((_url, init) => {
      const signal = (init as RequestInit).signal as AbortSignal;
      return new Promise((_resolve, reject) => {
        signal.addEventListener(
          'abort',
          () => reject(Object.assign(new Error('aborted'), { name: 'AbortError' })),
          { once: true },
        );
      });
    });
    let failure: unknown = null;
    const request = client.getReports().catch((err: unknown) => {
      failure = err;
    });

    // Act & Assert: nothing is reported a second before the 15-second limit passes.
    await vi.advanceTimersByTimeAsync(14_000);
    expect(failure).toBeNull();

    // The limit passes and the request ends in the typed code.
    await vi.advanceTimersByTimeAsync(1_500);
    await request;
    expect(failure).toMatchObject({ code: 'timeout' });
  });

  it('gives a check the longer client limit', async () => {
    // Arrange
    const timeout = vi.spyOn(AbortSignal, 'timeout').mockReturnValue(AbortSignal.abort());
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    // Act & Assert
    await expect(client.checkUpgrade()).rejects.toMatchObject({ code: 'timeout' });
    expect(timeout).toHaveBeenCalledWith(30_000);
  });

  it('keeps a caller abort distinct from the client deadline', async () => {
    // Arrange: the caller's own controller is the one that aborted.
    const controller = new AbortController();
    controller.abort();
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    // Act & Assert: a superseded read is not reported as a timeout.
    await expect(client.getStatus(controller.signal)).rejects.not.toMatchObject({
      code: 'timeout',
    });
  });

  it('reports a caller deadline that fired as the timeout code', async () => {
    // Arrange: the caller's bound is a deadline, not a cancellation.
    const controller = new AbortController();
    controller.abort(new DOMException('The operation timed out.', 'TimeoutError'));
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    // Act & Assert
    await expect(client.getStatus(controller.signal)).rejects.toMatchObject({ code: 'timeout' });
  });

  it('turns a body lost mid-transfer into the unknown outcome', async () => {
    // Arrange: the status line arrives, the body is cut by the connection.
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        throw new TypeError('Failed to fetch');
      },
    });

    // Act & Assert
    await expect(client.getReports()).rejects.toMatchObject({ code: 'network_offline' });
  });

  it('turns a truncated response body into the unknown outcome', async () => {
    // Arrange: the status line and headers arrive, the body never completes.
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        throw new SyntaxError('Unexpected end of JSON input');
      },
    });

    // Act & Assert: the client cannot tell whether the runtime acted, so the outcome is unknown.
    await expect(client.getReports()).rejects.toMatchObject({ code: 'network_offline' });
  });

  it('turns a truncated pairing body into the unknown outcome', async () => {
    // Arrange
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        throw new SyntaxError('Unexpected end of JSON input');
      },
    });

    // Act & Assert
    await expect(client.pair('KXQB-MRTN')).rejects.toMatchObject({ code: 'network_offline' });
    expect(client.isPaired()).toBe(false);
  });

  it('turns a truncated conflict-capable body into the unknown outcome', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        throw new SyntaxError('Unexpected end of JSON input');
      },
    });

    // Act & Assert
    await expect(
      client.saveProjectSettings('pm-mcp-clients', 'landing', 'landing.files', 7),
    ).rejects.toMatchObject({ code: 'network_offline' });
  });

  it('refuses a path that is not one this client may call', async () => {
    await expect(client.request('GET', '//evil')).rejects.toThrow('Invalid request path');
  });

  it('ends a pairing that never answers in the timeout code', async () => {
    vi.spyOn(AbortSignal, 'timeout').mockReturnValue(AbortSignal.abort());
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    await expect(client.pair('KXQB-MRTN')).rejects.toMatchObject({ code: 'timeout' });
  });

  it('ends a conflict-capable call that never answers in the timeout code', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    vi.spyOn(AbortSignal, 'timeout').mockReturnValue(AbortSignal.abort());
    globalThis.fetch = vi
      .fn()
      .mockRejectedValue(Object.assign(new Error('aborted'), { name: 'AbortError' }));

    await expect(
      client.saveProjectSettings('pm-mcp-clients', 'landing', 'landing.files', 7),
    ).rejects.toMatchObject({ code: 'timeout' });
  });

  it('reports a body the client deadline cut as the timeout', async () => {
    vi.spyOn(AbortSignal, 'timeout').mockReturnValue(AbortSignal.abort());
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => {
        throw new TypeError('terminated');
      },
    });

    await expect(client.getReports()).rejects.toMatchObject({ code: 'timeout' });
  });

  it('reports online again after a failed request and the next success', async () => {
    // Arrange
    const onOffline = vi.fn();
    const onOnline = vi.fn();
    client.setOnOffline(onOffline);
    client.setOnOnline(onOnline);
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('down'));

    // Act: the first call fails, the next one succeeds.
    await expect(client.getStatus()).rejects.toThrow('network_offline');
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ status: 'ready' }),
    });
    await client.getStatus();

    // Assert
    expect(onOffline).toHaveBeenCalledTimes(1);
    expect(onOnline).toHaveBeenCalledTimes(1);
  });

  it('shares one event stream among subscribers', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    const encoder = new TextEncoder();
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      body: new ReadableStream<Uint8Array>({
        start(controller) {
          controller.enqueue(encoder.encode('event: report.sent\ndata: {"subject":"Plan 7"}\n\n'));
        },
      }),
    });
    globalThis.fetch = fetchMock;
    const first = vi.fn();
    const second = vi.fn();

    // Act
    const offFirst = client.subscribeEvents(first);
    const controller = new AbortController();
    const offSecond = client.subscribeEvents(second, controller.signal);

    // Assert: one connection carries the event to both listeners.
    await vi.waitFor(() =>
      expect(first).toHaveBeenCalledWith('report.sent', { subject: 'Plan 7' }),
    );
    expect(second).toHaveBeenCalledWith('report.sent', { subject: 'Plan 7' });
    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(String(fetchMock.mock.calls[0][0])).toContain('/api/v1/events');

    // The connection stays open until the last listener leaves.
    const signal = (fetchMock.mock.calls[0][1] as RequestInit).signal as AbortSignal;
    offFirst();
    expect(signal.aborted).toBe(false);
    controller.abort();
    expect(signal.aborted).toBe(true);
    // The manual unsubscribe after the abort is a harmless no-op.
    offSecond();
  });

  it('reports a 401 on the shared event stream once', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_revoked');
    const onRevoked = vi.fn();
    client.setOnRevoked(onRevoked);
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ error: 'unauthorized' }),
    });

    // Act
    const offFirst = client.subscribeEvents(() => {});
    const offSecond = client.subscribeEvents(() => {});

    // Assert
    await vi.waitFor(() => expect(onRevoked).toHaveBeenCalledTimes(1));
    expect(onRevoked).toHaveBeenCalledWith('unauthorized');
    expect(client.getSecret()).toBeNull();
    offFirst();
    offSecond();
  });

  it('reports online when the event stream reconnects', async () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    const onOnline = vi.fn();
    client.setOnOnline(onOnline);
    globalThis.fetch = vi.fn().mockImplementation(() =>
      Promise.resolve({
        ok: true,
        status: 200,
        body: new ReadableStream<Uint8Array>({
          start(controller) {
            controller.close();
          },
        }),
      }),
    );
    vi.useFakeTimers();

    // Act: the reader closes and reconnects after the retry delay.
    const off = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(onOnline).toHaveBeenCalledTimes(1);
    await vi.advanceTimersByTimeAsync(2000);
    expect(onOnline).toHaveBeenCalledTimes(2);

    // Assert
    off();
    vi.useRealTimers();
  });

  it('does not open a stream for a subscriber whose signal is already aborted', () => {
    // Arrange
    localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    const fetchMock = vi.fn();
    globalThis.fetch = fetchMock;
    const controller = new AbortController();
    controller.abort();
    const listener = vi.fn();

    // Act
    const off = client.subscribeEvents(listener, controller.signal);
    off();

    // Assert
    expect(fetchMock).not.toHaveBeenCalled();
    expect(listener).not.toHaveBeenCalled();
  });

  it('reads the matches of finding work by name from the runtime', async () => {
    // Arrange
    let requested = '';
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      requested = url;
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ page: 1, total_pages: 1, query: 'a b/c', matches: [] }),
      });
    }) as unknown as typeof fetch;

    // Act
    const page = await client.findWork('a b/c');

    // Assert
    expect(requested).toBe('http://localhost:7420/api/v1/find?q=a%20b%2Fc');
    expect(page.query).toBe('a b/c');
    expect(page.matches).toEqual([]);
  });

  it('does not report the machine offline when a read is aborted', async () => {
    // Arrange
    const onOffline = vi.fn();
    client.setOnOffline(onOffline);
    const inits: Array<RequestInit | undefined> = [];
    globalThis.fetch = vi.fn().mockImplementation((_url: string, init?: RequestInit) => {
      inits.push(init);
      const aborted = new Error('The operation was aborted');
      aborted.name = 'AbortError';
      return Promise.reject(aborted);
    }) as unknown as typeof fetch;
    const controller = new AbortController();
    controller.abort();

    // Act & Assert
    await expect(client.findWork('relay', controller.signal)).rejects.toThrow('aborted');
    // The caller's abort reaches the request (beside the client's own deadline), so aborting the
    // search stops the read itself.
    const bounded = inits[0]?.signal as AbortSignal | undefined;
    expect(bounded).toBeInstanceOf(AbortSignal);
    expect(bounded?.aborted).toBe(true);
    expect(onOffline).not.toHaveBeenCalled();
  });

  describe('acts sent to the runtime', () => {
    type Sent = { method: string; url: string; body: unknown };
    let sent: Sent[];

    /** Answers every request with the given status and body and records what was sent. */
    function answer(status: number, body: unknown): void {
      sent = [];
      globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
        sent.push({
          method: init?.method ?? 'GET',
          url: url.replace('http://localhost:7420', ''),
          body: typeof init?.body === 'string' ? JSON.parse(init.body) : undefined,
        });
        return Promise.resolve({
          ok: status >= 200 && status < 300,
          status,
          json: async () => body,
        });
      }) as unknown as typeof fetch;
    }

    it.each([
      ['a refusal with its code', 409, { error: 'not_withdrawable' }, 'not_withdrawable'],
      ['an answer without a code', 404, {}, 'HTTP 404'],
    ])(
      'withdraws an upgrade on the runtime route only and hands on %s',
      async (_case, status, body, message) => {
        // Arrange
        answer(status, body);

        // Act & Assert: no second request to a route the contract does not have
        await expect(client.withdrawUpgrade()).rejects.toThrow(message);
        expect(sent).toEqual([
          { method: 'DELETE', url: '/api/v1/operator/runtime/upgrade', body: undefined },
        ]);
      },
    );

    it.each([
      ['a refusal with its code', 409, { error: 'act_not_available' }, 'act_not_available'],
      ['an answer without a code', 404, {}, 'HTTP 404'],
    ])(
      'turns the network listener off on its own route and hands on %s',
      async (_case, status, body, message) => {
        // Arrange
        answer(status, body);

        // Act & Assert: the listener is never re-written through PUT /api/v1/web
        await expect(client.turnOffLanListener()).rejects.toThrow(message);
        expect(sent).toEqual([
          { method: 'DELETE', url: '/api/v1/web/listeners/lan', body: undefined },
        ]);
      },
    );

    it('turns the network listener off with one request', async () => {
      // Arrange
      answer(200, {});

      // Act
      await client.turnOffLanListener();

      // Assert
      expect(sent).toEqual([
        { method: 'DELETE', url: '/api/v1/web/listeners/lan', body: undefined },
      ]);
    });

    it('sends a machine setting and its withdrawal against the revision read', async () => {
      // Arrange
      answer(200, { status: 'applied', revision: 8 });

      // Act
      const changed = await client.updateMachineSetting('documents_mode', 'copy', 7);
      await client.withdrawConsent('git_push', 8);

      // Assert: MachineSettingsUpdateRequest {key, value, revision}; a withdrawal has no value
      expect(changed).toEqual({ status: 'applied', revision: 8 });
      expect(sent).toEqual([
        {
          method: 'PUT',
          url: '/api/v1/machine/settings',
          body: { key: 'documents_mode', value: 'copy', revision: 7 },
        },
        {
          method: 'PUT',
          url: '/api/v1/machine/settings',
          body: { key: 'consent:git_push', value: null, revision: 8 },
        },
      ]);
    });

    it('reads the speech role of the machine, and no method where the answer names no role', async () => {
      // Arrange
      const role = {
        methods: [
          { method: 'browser', allowed: true, available: true },
          { method: 'local', allowed: true, available: false, reason: 'model_not_found' },
        ],
      };
      answer(200, { machine_id: 'mbp', speech: role });

      // Act
      const read = await client.getMachineSpeech();

      // Assert
      expect(read).toEqual(role);
      expect(sent[0]).toMatchObject({ method: 'GET', url: '/api/v1/machine' });

      answer(200, { machine_id: 'mbp' });
      expect(await client.getMachineSpeech()).toEqual({ methods: [] });
    });

    it('returns a conflicting change of a setting instead of throwing it', async () => {
      // Arrange
      answer(409, { status: 'conflict', current_value: 'ask', revision: 9 });

      // Act
      const result = await client.updatePlanSettings('plan-1', 'landing', 'pr', 3);

      // Assert: the screen shows the current value beside the operator's choice
      expect(result).toEqual({ status: 'conflict', current_value: 'ask', revision: 9 });
      expect(sent).toEqual([
        {
          method: 'PUT',
          url: '/api/v1/plans/plan-1/settings',
          body: { aspect: 'landing', value: 'pr', revision: 3 },
        },
      ]);
    });

    it.each([
      ['a refusal with its code', { error: 'axis_bound' }, 'axis_bound'],
      ['an answer without a code', {}, 'HTTP 500'],
    ])('throws %s of a setting change other than a conflict', async (_case, body, message) => {
      // Arrange
      answer(500, body);

      // Act & Assert
      await expect(client.updatePlanSettings('plan-1', 'landing', null, 3)).rejects.toThrow(
        message,
      );
    });

    it('ends a setting change in network_offline when the runtime cannot be reached', async () => {
      // Arrange
      const onOffline = vi.fn();
      client.setOnOffline(onOffline);
      globalThis.fetch = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));

      // Act & Assert
      await expect(client.updateMachineSetting('documents_mode', 'ask', 1)).rejects.toThrow(
        'network_offline',
      );
      expect(onOffline).toHaveBeenCalledTimes(1);
    });

    it('treats a 401 to a setting change as the loss of the pairing', async () => {
      // Arrange
      localStorage.setItem('pm_device_secret', 'pmw_revoked');
      const onRevoked = vi.fn();
      client.setOnRevoked(onRevoked);
      answer(401, {});

      // Act & Assert
      await expect(client.updatePlanSettings('plan-1', 'landing', 'pr', 1)).rejects.toThrow(
        'unauthorized',
      );
      expect(sent[0]).toMatchObject({ method: 'PUT' });
      expect(client.isPaired()).toBe(false);
      expect(onRevoked).toHaveBeenCalledWith('unauthorized');
    });

    it.each([
      ['without a reason', undefined, { act: 'continue' }],
      ['with the reason the act requires', 'superseded', { act: 'abandon', reason: 'superseded' }],
    ])('resolves a hold %s', async (_case, reason, body) => {
      // Arrange
      answer(200, { status: 'resolved' });

      // Act
      await client.resolveHold('plan 1', 'hold/7', body.act, reason);

      // Assert: HoldResolutionRequest {act, reason?}, ids encoded into the path
      expect(sent).toEqual([
        { method: 'POST', url: '/api/v1/plans/plan%201/holds/hold%2F7/resolve', body },
      ]);
    });
  });

  describe('event streams', () => {
    const encoder = new TextEncoder();

    /** A stream body that sends the given text and stays open, or closes after it. */
    function sseBody(text: string, close = false): ReadableStream<Uint8Array> {
      return new ReadableStream<Uint8Array>({
        start(controller) {
          if (text) controller.enqueue(encoder.encode(text));
          if (close) controller.close();
        },
      });
    }

    beforeEach(() => {
      localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
    });

    it.each([
      ['an unreachable runtime', () => Promise.reject(new TypeError('Failed to fetch'))],
      ['an answer that is no stream', () => Promise.resolve({ ok: false, status: 503 })],
    ])(
      'reports %s as reconnecting, gives up offline after ten attempts and connects again on Try again',
      async (_case, answer) => {
        // Arrange
        vi.useFakeTimers();
        const fetchMock = vi.fn().mockImplementation(answer);
        globalThis.fetch = fetchMock as unknown as typeof fetch;
        const states: string[] = [];
        client.setOnStreamState((state) => states.push(state));

        // Act: the first attempt and the nine retries, two seconds apart
        const off = client.subscribeEvents(() => {});
        await vi.advanceTimersByTimeAsync(0);
        await vi.advanceTimersByTimeAsync(9 * 2000);

        // Assert: the stream state names what the stream does, and the quick attempts end at the limit
        expect(fetchMock).toHaveBeenCalledTimes(10);
        expect(states).toEqual(['connecting', 'reconnecting', 'offline']);
        await vi.advanceTimersByTimeAsync(10 * 2000);
        expect(fetchMock).toHaveBeenCalledTimes(10);

        // Act: the operator's Try again
        void client.retryEventStream();
        await vi.advanceTimersByTimeAsync(0);

        // Assert: one new attempt, and the notice stays until the stream is connected
        expect(fetchMock).toHaveBeenCalledTimes(11);
        expect(states.slice(3)).toEqual([]);
        off();
        expect(states.at(-1)).toBe('offline');
      },
    );

    it('does not open a second connection on Try again while the stream is live', async () => {
      // Arrange
      const fetchMock = vi
        .fn()
        .mockResolvedValue({ ok: true, status: 200, body: sseBody('event: a\ndata: {}\n\n') });
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const listener = vi.fn();
      const off = client.subscribeEvents(listener);
      await vi.waitFor(() => expect(listener).toHaveBeenCalledTimes(1));

      // Act
      void client.retryEventStream();

      // Assert
      expect(fetchMock).toHaveBeenCalledTimes(1);
      off();
    });

    it.each([
      ['device_revoked', true],
      ['device_expired', true],
      ['listener_closed', false],
    ])(
      'ends the pairing when the stream closes with %s only if the device lost it',
      async (reason, revoked) => {
        // Arrange
        const onRevoked = vi.fn();
        client.setOnRevoked(onRevoked);
        const states: string[] = [];
        client.setOnStreamState((state) => states.push(state));
        globalThis.fetch = vi.fn().mockResolvedValue({
          ok: true,
          status: 200,
          body: sseBody(`event: stream.closed\ndata: {"reason":"${reason}"}\n\n`),
        }) as unknown as typeof fetch;
        const listener = vi.fn();

        // Act
        const off = client.subscribeEvents(listener);
        await vi.waitFor(() => expect(listener).toHaveBeenCalledWith('stream.closed', { reason }));

        // Assert
        if (revoked) {
          await vi.waitFor(() => expect(onRevoked).toHaveBeenCalledWith({ reason }));
          expect(client.isPaired()).toBe(false);
          expect(states.at(-1)).toBe('offline');
        } else {
          expect(onRevoked).not.toHaveBeenCalled();
          expect(client.isPaired()).toBe(true);
          expect(states.at(-1)).toBe('connected');
        }
        off();
      },
    );

    it('hands data that is no JSON on as text and skips a message without data', async () => {
      // Arrange
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody('event: ping\n\nevent: log.line\ndata: plain text\n\n'),
      }) as unknown as typeof fetch;
      const listener = vi.fn();

      // Act
      const off = client.subscribeEvents(listener);

      // Assert
      await vi.waitFor(() => expect(listener).toHaveBeenCalledWith('log.line', 'plain text'));
      expect(listener).toHaveBeenCalledTimes(1);
      off();
    });

    it.each([
      ['an event line without a colon', 'event\ndata: text\n\n', 'message'],
      ['an event line with an empty value', 'event:\ndata: text\n\n', 'message'],
      ['no event line', 'data: text\n\n', 'message'],
      ['an event line that names a type', 'event: update\ndata: text\n\n', 'update'],
    ])('dispatches a message with %s under its type', async (_case, message, type) => {
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody(message),
      }) as unknown as typeof fetch;
      const listener = vi.fn();

      const off = client.subscribeEvents(listener);

      await vi.waitFor(() => expect(listener).toHaveBeenCalled());
      expect(listener).toHaveBeenCalledExactlyOnceWith(type, 'text');
      off();
    });

    it.each([
      [
        'joins the data lines of a message with a line feed',
        'data: first\ndata: second\n\n',
        'first\nsecond',
      ],
      [
        'strips one space after the colon and keeps the others',
        'data:   indented\n\n',
        '  indented',
      ],
      [
        'reads a data line without a colon as an empty line',
        'data: first\ndata\ndata: third\n\n',
        'first\n\nthird',
      ],
      ['leaves a comment line out', ': keep-alive\ndata: text\n\n', 'text'],
    ])('%s (WC-259)', async (_case, message, expected) => {
      // Arrange
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody(`event: log.line\n${message}`),
      }) as unknown as typeof fetch;
      const listener = vi.fn();

      // Act
      const off = client.subscribeEvents(listener);

      // Assert
      await vi.waitFor(() => expect(listener).toHaveBeenCalled());
      expect(listener).toHaveBeenCalledExactlyOnceWith('log.line', expected);
      off();
    });

    it.each([
      ['the shared stream', (listener: () => void) => client.subscribeEvents(listener)],
      [
        'a stream of its own',
        (listener: () => void) => client.subscribePathEvents('/api/v1/plans/p-1/events', listener),
      ],
    ])(
      'reports the failure of a listener of %s where a developer sees it (WC-260)',
      async (_case, subscribe) => {
        // Arrange
        globalThis.fetch = vi.fn().mockResolvedValue({
          ok: true,
          status: 200,
          body: sseBody('event: report.sent\ndata: {"subject":"Plan 7"}\n\n'),
        }) as unknown as typeof fetch;
        const failure = new Error('listener failed');
        const reported = vi.spyOn(console, 'error').mockImplementation(() => {});
        const broken = vi.fn(() => {
          throw failure;
        });

        // Act
        const off = subscribe(broken);
        await vi.waitFor(() => expect(broken).toHaveBeenCalled());

        // Assert
        await vi.waitFor(() => expect(reported).toHaveBeenCalledTimes(1));
        expect(reported.mock.calls[0]).toContain(failure);
        off();
      },
    );

    it('reports the failure of a listener of the stream state where a developer sees it (WC-260)', async () => {
      // Arrange
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody(''),
      }) as unknown as typeof fetch;
      const failure = new Error('state listener failed');
      const reported = vi.spyOn(console, 'error').mockImplementation(() => {});
      const heard: string[] = [];

      // Act: the listener fails on the state it is told at once, and on every later one
      const off = client.subscribePathEvents(
        '/api/v1/events',
        () => {},
        undefined,
        (state) => {
          heard.push(state);
          throw failure;
        },
      );

      // Assert
      await vi.waitFor(() => expect(heard).toContain('connected'));
      expect(reported).toHaveBeenCalledTimes(heard.length);
      expect(reported.mock.calls[0]).toContain(failure);
      off();
    });

    it('keeps delivering to the other listeners when one of them throws', async () => {
      // Arrange
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody('event: report.sent\ndata: {"subject":"Plan 7"}\n\n'),
      }) as unknown as typeof fetch;
      const broken = vi.fn(() => {
        throw new Error('listener failed');
      });
      const healthy = vi.fn();
      const states: string[] = [];
      client.setOnStreamState((state) => states.push(state));

      // Act
      const offBroken = client.subscribeEvents(broken);
      const offHealthy = client.subscribeEvents(healthy);

      // Assert: the failure stays with its listener and is no stream failure
      await vi.waitFor(() =>
        expect(healthy).toHaveBeenCalledWith('report.sent', { subject: 'Plan 7' }),
      );
      expect(broken).toHaveBeenCalledTimes(1);
      expect(states.at(-1)).toBe('connected');
      offBroken();
      offHealthy();
    });

    it('keeps live path streams open past connect timeout and isolates shared path listener errors on abort', async () => {
      vi.useFakeTimers();
      let signalRef: AbortSignal | undefined;
      let streamClosed = false;
      globalThis.fetch = vi.fn((_url, init?: RequestInit) => {
        signalRef = init?.signal ?? undefined;
        const body = new ReadableStream<Uint8Array>({
          start() {},
          cancel() {
            streamClosed = true;
          },
        });
        return Promise.resolve({ ok: true, status: 200, body } as Response);
      }) as unknown as typeof fetch;

      const states: string[] = [];
      const offPath = client.subscribePathEvents('/api/v1/plans/p-1/events', () => {}, undefined, (s) =>
        states.push(s),
      );
      await vi.advanceTimersByTimeAsync(25_000);
      expect(signalRef?.aborted).toBe(false);
      expect(streamClosed).toBe(false);
      expect(states).toContain('connected');
      offPath();

      // Shared /api/v1/events state listeners isolate errors, support duplicate callbacks, and clean up on abort.
      let resolveFetch!: (res: Response) => void;
      let sharedSignalRef: AbortSignal | undefined;
      globalThis.fetch = vi.fn((_url, init?: RequestInit) => {
        sharedSignalRef = init?.signal ?? undefined;
        return new Promise<Response>((resolve) => {
          resolveFetch = resolve;
        });
      }) as unknown as typeof fetch;

      const runtimeStates: string[] = [];
      client.setOnStreamState((s) => runtimeStates.push(s));
      let shouldThrow = false;
      const brokenStates = vi.fn(() => {
        if (shouldThrow) throw new Error('state boom');
      });
      const sharedEventCb = vi.fn();
      const sharedStateCb = vi.fn();
      const abortCtl = new AbortController();
      const unsubBroken = client.subscribePathEvents(
        '/api/v1/events',
        sharedEventCb,
        abortCtl.signal,
        brokenStates,
      );
      const unsubOk = client.subscribePathEvents('/api/v1/events', sharedEventCb, undefined, sharedStateCb);

      // An onRetry callback that aborts immediately during setup prevents lingering listener registration.
      const abortDuringSetup = new AbortController();
      client.subscribePathEvents('/api/v1/events', () => {}, abortDuringSetup.signal, undefined, () => {
        abortDuringSetup.abort();
      });

      shouldThrow = true;
      resolveFetch({
        ok: true,
        status: 200,
        body: new ReadableStream<Uint8Array>({ start() {} }),
      } as Response);
      await vi.waitFor(() => expect(sharedStateCb).toHaveBeenCalledWith('connected'));
      expect(brokenStates).toHaveBeenCalledWith('connected');

      abortCtl.abort();
      brokenStates.mockClear();
      unsubOk();
      expect(sharedSignalRef?.aborted).toBe(true);
      expect(runtimeStates.at(-1)).toBe('offline');
      expect(brokenStates).not.toHaveBeenCalled();
      unsubBroken();
      vi.useRealTimers();
    });

    it('reads the activity of one task from its own route and stops on unsubscribe', async () => {
      // Arrange
      const fetchMock = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody(
          'event: activity.entry\ndata: {"kind":"tool"}\n\nevent: activity.note\ndata: raw\n\n',
        ),
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const onEvent = vi.fn();

      // Act
      const off = client.subscribeTaskActivity('plan 1', 'task/2', onEvent);

      // Assert
      await vi.waitFor(() => expect(onEvent).toHaveBeenCalledWith('activity.note', 'raw'));
      expect(onEvent).toHaveBeenCalledWith('activity.entry', { kind: 'tool' });
      expect(String(fetchMock.mock.calls[0][0])).toBe(
        'http://localhost:7420/api/v1/plans/plan%201/tasks/task%2F2/activity/events',
      );
      const signal = (fetchMock.mock.calls[0][1] as RequestInit).signal as AbortSignal;
      off();
      expect(signal.aborted).toBe(true);
    });

    it('opens the activity stream at the position the client holds', async () => {
      const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, body: sseBody('') });
      globalThis.fetch = fetchMock as unknown as typeof fetch;

      const off = client.subscribeTaskActivity('plan-1', 'task-1', vi.fn(), undefined, 41);

      await vi.waitFor(() => expect(fetchMock).toHaveBeenCalled());
      expect(String(fetchMock.mock.calls[0][0])).toBe(
        'http://localhost:7420/api/v1/plans/plan-1/tasks/task-1/activity/events?cursor=41',
      );
      off();
    });

    it('opens no activity stream without a pairing and delivers nothing for a refused one', async () => {
      // Arrange
      const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 404 });
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const onEvent = vi.fn();

      // Act: once unpaired, once refused
      localStorage.clear();
      client.subscribeTaskActivity('plan-1', 'task-1', onEvent)();
      localStorage.setItem('pm_device_secret', 'pmw_stored_secret');
      client.subscribeTaskActivity('plan-1', 'task-1', onEvent);
      await vi.waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(1));

      // Assert
      expect(onEvent).not.toHaveBeenCalled();
    });

    it('reconnects with the last id it saw, and sends none before the stream saw one', async () => {
      // Arrange: the first answer carries an id and ends; the second stays open
      vi.useFakeTimers();
      const encoder = new TextEncoder();
      let call = 0;
      const fetchMock = vi.fn().mockImplementation(() => {
        call += 1;
        const body = new ReadableStream<Uint8Array>({
          start(controller) {
            if (call === 1) {
              controller.enqueue(encoder.encode('id: 7\nevent: a\ndata: {"n":1}\n\n'));
              controller.close();
            }
          },
        });
        return Promise.resolve({ ok: true, status: 200, body });
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const listener = vi.fn();

      // Act: the first connect, its end, and the retry
      const off = client.subscribeEvents(listener);
      await vi.advanceTimersByTimeAsync(0);
      await vi.advanceTimersByTimeAsync(2000);

      // Assert
      expect(fetchMock).toHaveBeenCalledTimes(2);
      const firstHeaders = (fetchMock.mock.calls[0][1] as RequestInit).headers as Record<
        string,
        string
      >;
      const retryHeaders = (fetchMock.mock.calls[1][1] as RequestInit).headers as Record<
        string,
        string
      >;
      expect(firstHeaders['Last-Event-ID']).toBeUndefined();
      expect(retryHeaders['Last-Event-ID']).toBe('7');
      expect(retryHeaders.Authorization).toBe('Bearer pmw_stored_secret');
      off();
    });

    it('moves the last id on a message without data, as the SSE rule says', async () => {
      // Arrange: the only message is a bare `id:`, which carries no data and is still an id
      vi.useFakeTimers();
      const encoder = new TextEncoder();
      let call = 0;
      const fetchMock = vi.fn().mockImplementation(() => {
        call += 1;
        const body = new ReadableStream<Uint8Array>({
          start(controller) {
            if (call === 1) {
              controller.enqueue(encoder.encode('id: 9\n\n'));
              controller.close();
            }
          },
        });
        return Promise.resolve({ ok: true, status: 200, body });
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;

      // Act
      const off = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(0);
      await vi.advanceTimersByTimeAsync(2000);

      // Assert
      expect(fetchMock).toHaveBeenCalledTimes(2);
      expect(
        ((fetchMock.mock.calls[1][1] as RequestInit).headers as Record<string, string>)[
          'Last-Event-ID'
        ],
      ).toBe('9');
      off();
    });

    it('sends no Last-Event-ID on a reconnect whose messages carried no id', async () => {
      // Arrange: two answers, both without an `id:` line, so the stream has no position
      vi.useFakeTimers();
      const encoder = new TextEncoder();
      let call = 0;
      const fetchMock = vi.fn().mockImplementation(() => {
        call += 1;
        const body = new ReadableStream<Uint8Array>({
          start(controller) {
            if (call === 1) {
              controller.enqueue(encoder.encode('event: a\ndata: {"n":1}\n\n'));
              controller.close();
            }
          },
        });
        return Promise.resolve({ ok: true, status: 200, body });
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;

      // Act
      const off = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(0);
      await vi.advanceTimersByTimeAsync(2000);

      // Assert
      expect(fetchMock).toHaveBeenCalledTimes(2);
      const retryHeaders = (fetchMock.mock.calls[1][1] as RequestInit).headers as Record<
        string,
        string
      >;
      expect(retryHeaders['Last-Event-ID']).toBeUndefined();
      off();
    });

    it('clears the last id on an empty id field, as the SSE rule says', async () => {
      // Arrange: the stream sees an id, then the empty id that resets its position
      vi.useFakeTimers();
      const encoder = new TextEncoder();
      let call = 0;
      const fetchMock = vi.fn().mockImplementation(() => {
        call += 1;
        const body = new ReadableStream<Uint8Array>({
          start(controller) {
            if (call === 1) {
              controller.enqueue(
                encoder.encode('id: 7\nevent: a\ndata: {"n":1}\n\nid:\n\nevent: b\ndata: {}\n\n'),
              );
              controller.close();
            }
          },
        });
        return Promise.resolve({ ok: true, status: 200, body });
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;

      // Act
      const off = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(0);
      await vi.advanceTimersByTimeAsync(2000);

      // Assert: the empty id is a position of its own, so no Last-Event-ID is sent
      expect(fetchMock).toHaveBeenCalledTimes(2);
      const retryHeaders = (fetchMock.mock.calls[1][1] as RequestInit).headers as Record<
        string,
        string
      >;
      expect(retryHeaders['Last-Event-ID']).toBeUndefined();
      off();
    });

    it.each([
      ['in one chunk', ['event: x\r\ndata: {"a":1}\r\n\r\n']],
      ['split across two chunks', ['event: x\r\ndata: {"a":1}\r\n\r', '\n']],
      ['with a CRLF blank line after an LF', ['event: x\ndata: {"a":1}\n\r\n']],
      ['with bare CR line endings', ['event: x\rdata: {"a":1}\r\r']],
    ])('reads one CRLF-framed message %s as one event', async (_name, chunks) => {
      // Arrange
      const encoder = new TextEncoder();
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: new ReadableStream<Uint8Array>({
          start(controller) {
            for (const chunk of chunks) controller.enqueue(encoder.encode(chunk));
          },
        }),
      }) as unknown as typeof fetch;
      const listener = vi.fn();

      // Act
      const off = client.subscribeEvents(listener);

      // Assert
      await vi.waitFor(() => expect(listener).toHaveBeenCalled());
      expect(listener).toHaveBeenCalledTimes(1);
      expect(listener).toHaveBeenCalledWith('x', { a: 1 });
      off();
    });

    it('calls a throwing path-stream listener exactly once per message, never with the raw text', async () => {
      // Arrange
      const listener = vi.fn(() => {
        throw new Error('listener failed');
      });
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody('event: activity.entry\ndata: {"kind":"tool"}\n\n'),
      }) as unknown as typeof fetch;

      // Act
      const off = client.subscribePathEvents('/api/v1/plans/p-1/events', listener);
      await vi.waitFor(() => expect(listener).toHaveBeenCalled());

      // Assert
      expect(listener).toHaveBeenCalledTimes(1);
      expect(listener).toHaveBeenCalledWith('activity.entry', { kind: 'tool' });
      off();
    });

    it('reconnects the task activity stream and clears the pairing on a 401', async () => {
      // Arrange: the first answer ends at once, the retry is refused
      vi.useFakeTimers();
      const encoder = new TextEncoder();
      let call = 0;
      const fetchMock = vi.fn().mockImplementation(() => {
        call += 1;
        if (call === 1) {
          const body = new ReadableStream<Uint8Array>({
            start(controller) {
              controller.enqueue(
                encoder.encode('event: activity.entry\ndata: {"kind":"tool"}\n\n'),
              );
              controller.close();
            },
          });
          return Promise.resolve({ ok: true, status: 200, body });
        }
        return Promise.resolve({ ok: false, status: 401 });
      });
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const onEvent = vi.fn();

      // Act
      const off = client.subscribeTaskActivity('plan-1', 'task-1', onEvent);
      await vi.advanceTimersByTimeAsync(0);
      await vi.advanceTimersByTimeAsync(2000);

      // Assert
      expect(fetchMock).toHaveBeenCalledTimes(2);
      expect(onEvent).toHaveBeenCalledWith('activity.entry', { kind: 'tool' });
      expect(client.isPaired()).toBe(false);
      off();
    });

    it('handles stream.closed with null payload without throwing or breaking later events', async () => {
      const listener = vi.fn();
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: sseBody(
          'event: stream.closed\ndata: null\n\nevent: after.closed\ndata: {"ok":true}\n\n',
        ),
      }) as unknown as typeof fetch;

      const off = client.subscribeEvents(listener);
      await vi.waitFor(() => expect(listener).toHaveBeenCalledWith('after.closed', { ok: true }));

      expect(listener).toHaveBeenCalledWith('stream.closed', null);
      off();
    });
  });

  it('reads the runtime figures of the system snapshot under their wire names', async () => {
    // Arrange: the runtime part as RuntimeMetrics writes it
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        runtime: {
          version: '0.9.1',
          build: '2026-11-01',
          heap_used_bytes: 100,
          heap_max_bytes: 400,
          resident_memory_bytes: 300,
          measured_at: '2026-11-13T10:00:00Z',
          socket_listener: true,
          loopback_listener: '127.0.0.1:7420',
          network_listener: 'off',
          paired_devices_count: 2,
          newer_version: '0.9.2',
          newer_version_date: '2026-11-10',
          newer_version_checked_at: '2026-11-13T09:00:00Z',
          release_notes_link: 'https://example.invalid/notes',
          upgrade_supported: true,
          upgrade_unsupported_reason: 'none',
        },
      }),
    }) as unknown as typeof fetch;

    // Act
    const { runtime } = await client.getSystemSnapshot('hour');

    // Assert: the view's names carry the wire values; a listener that is off is none
    expect(runtime).toMatchObject({
      version: '0.9.1',
      build_date: '2026-11-01',
      memory_used_bytes: 100,
      memory_max_bytes: 400,
      memory_resident_bytes: 300,
      cpu_percent: null,
      cpu_measured: false,
      disk_measured_at: '2026-11-13T10:00:00Z',
      socket_listener: true,
      loopback_address: '127.0.0.1:7420',
      lan_address: null,
      lan_devices_count: 2,
      upgrade_available_version: '0.9.2',
      upgrade_available_date: '2026-11-10',
      upgrade_checked_at: '2026-11-13T09:00:00Z',
      upgrade_release_notes_url: 'https://example.invalid/notes',
      upgrade_possible: true,
      upgrade_disabled_reason: 'none',
    });
  });
});

/**
 * @param overrides the members this test changes
 * @returns a `ChatResource` as the runtime writes it
 */
function chatResource(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: 'chat-1',
    subject: { kind: 'entry', id: 'ent-showroom' },
    role: { name: 'refine', model: 'sonnet' },
    scope: 'entry',
    state: 'chat.read-back',
    context: { knows: [{ key: 'chat.knows.description' }], as_of: '2026-10-14T10:00:00Z' },
    proposal: {
      turn_id: 'T-0003',
      reply_turn_id: 'T-0002',
      kind: 'description',
      summary: 'a description with fsynced',
      applies: { key: 'chat.applies.after_task', args: { task_id: 'TASK-3' } },
      before: 'the description before',
      after: 'the description with fsynced',
      state: 'open',
    },
    turns: [
      {
        turn_id: 'T-0001',
        kind: 'message',
        author: 'operator',
        status: 'complete',
        format: 'plain',
        untrusted: false,
        text: 'add fsynced',
        steps: [],
        refs: [],
        at: '2026-10-14T10:00:00Z',
      },
      {
        turn_id: 'T-0002',
        kind: 'message',
        author: 'refine',
        status: 'complete',
        format: 'markdown',
        untrusted: false,
        model: 'sonnet',
        text: 'The description with fsynced',
        steps: [],
        refs: [],
        at: '2026-10-14T10:00:05Z',
      },
    ],
    ...overrides,
  };
}

describe('ApiClient chat on the B1 contract', () => {
  let client: ApiClient;
  let requested: Array<{ method: string; url: string; body: unknown }>;

  beforeEach(() => {
    localStorage.clear();
    client = new ApiClient('http://localhost:7420');
    requested = [];
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  /**
   * @param answers the body to answer the nth request with
   * @param status the HTTP status of every answer
   */
  function respondWith(answers: unknown[], status = 200): void {
    let next = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      requested.push({
        method: init?.method ?? 'GET',
        url,
        body: typeof init?.body === 'string' ? JSON.parse(init.body) : undefined,
      });
      const body = answers[Math.min(next, answers.length - 1)];
      next += 1;
      return Promise.resolve({ ok: true, status, json: async () => body });
    }) as unknown as typeof fetch;
  }

  it('reads a chat on its ChatRoutes address as a ChatResource', async () => {
    // Arrange
    respondWith([chatResource()]);

    // Act
    const chat = await client.getChat('fix-relay');

    // Assert: the B1 body of the answer becomes the chat the views read
    expect(requested).toEqual([
      {
        method: 'GET',
        url: 'http://localhost:7420/api/v1/plans/fix-relay/chat',
        body: undefined,
      },
    ]);
    expect(chat.chat_id).toBe('chat-1');
    expect(chat.subject_id).toBe('ent-showroom');
    expect(chat.subject_kind).toBe('entry');
    expect(chat.role).toBe('refine');
    expect(chat.turns.map((turn) => turn.role)).toEqual(['operator', 'refine']);
    expect(chat.proposal?.turn_id).toBe('T-0003');
    expect(chat.proposal?.after).toBe('the description with fsynced');
  });

  it('sends a turn with a client_turn_id and reads on until the reply turn is complete', async () => {
    // Arrange: the first read still shows the reply streaming, the second shows it complete.
    const operatorTurn = {
      turn_id: 'T-0011',
      kind: 'message',
      author: 'operator',
      status: 'complete',
      format: 'plain',
      untrusted: false,
      text: 'add fsynced',
      steps: [],
      refs: [],
      at: '2026-10-14T10:00:00Z',
    };
    const streaming = chatResource({
      turns: [
        operatorTurn,
        {
          turn_id: 'T-0012',
          kind: 'message',
          author: 'refine',
          status: 'streaming',
          format: 'markdown',
          untrusted: false,
          model: 'sonnet',
          text: 'The desc',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:01Z',
        },
      ],
      proposal: null,
    });
    const complete = chatResource({
      turns: [
        operatorTurn,
        {
          turn_id: 'T-0012',
          kind: 'message',
          author: 'refine',
          status: 'complete',
          format: 'markdown',
          untrusted: false,
          model: 'sonnet',
          text: 'The description with fsynced',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:02Z',
        },
      ],
      proposal: null,
    });
    respondWith([{ turn_id: 'T-0011' }, streaming, complete], 202);
    vi.useFakeTimers();

    // Act
    const pending = client.chatWithSubject('fix-relay', 'add fsynced');
    await vi.advanceTimersByTimeAsync(5000);
    const chat = await pending;

    // Assert: the message carries the client's own turn id, and the read follows the turn
    expect(requested[0]).toMatchObject({
      method: 'POST',
      url: 'http://localhost:7420/api/v1/plans/fix-relay/chat/turns',
      body: { text: 'add fsynced' },
    });
    const sentBody = requested[0]?.body as Record<string, unknown>;
    expect(sentBody['client_turn_id']).toEqual(expect.any(String));
    expect(String(sentBody['client_turn_id']).length).toBeGreaterThan(0);
    expect(requested.slice(1).map((call) => call.url)).toEqual([
      'http://localhost:7420/api/v1/plans/fix-relay/chat',
      'http://localhost:7420/api/v1/plans/fix-relay/chat',
    ]);
    expect(chat.turns.map((turn) => turn.text)).toContain('The description with fsynced');
  });

  it('sends the client_turn_id again when the same message is retried', async () => {
    // Arrange: the first answer is lost, so the second send repeats the same message
    const bodies: unknown[] = [];
    let call = 0;
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      void url;
      call += 1;
      if (init?.method === 'POST') {
        bodies.push(init?.body);
      }
      if (call === 1) {
        return Promise.reject(new Error('Failed to fetch'));
      }
      if (call === 2) {
        return Promise.resolve({
          ok: true,
          status: 202,
          json: async () => ({ turn_id: 'T-0001' }),
        }) as unknown as Promise<Response>;
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => chatResource(),
      }) as unknown as Promise<Response>;
    }) as unknown as typeof fetch;

    // Act
    const chat = await client.chatWithSubject('fix-relay', 'add fsynced');

    // Assert: one client turn id for the message, so the runtime records it once
    const first = JSON.parse(String(bodies[0])) as { client_turn_id: string };
    const second = JSON.parse(String(bodies[1])) as { client_turn_id: string };
    expect(second.client_turn_id).toBe(first.client_turn_id);
    expect(chat.chat_id).toBe('chat-1');
  });

  it('accepts a chat proposal with the proposal turn_id', async () => {
    // Arrange
    respondWith([chatResource()]);

    // Act
    await client.answerSubjectChatProposal('fix-relay', 'T-0003', true);

    // Assert
    expect(requested).toEqual([
      {
        method: 'POST',
        url: 'http://localhost:7420/api/v1/plans/fix-relay/chat/proposal/accept',
        body: { turn_id: 'T-0003' },
      },
    ]);
  });

  it.each([
    ['plan', 'fix-relay', '/api/v1/plans/fix-relay/chat'],
    ['epic', 'epic:relay-hardening', '/api/v1/epics/relay-hardening/chat'],
  ] as const)(
    'reads and writes the chat of a %s on its ChatRoutes address',
    async (kind, subjectId, path) => {
      // Arrange
      respondWith([chatResource({ subject: { kind, id: subjectId }, scope: kind })]);

      // Act
      await client.getChat(subjectId);
      await client.answerSubjectChatProposal(subjectId, 'T-0031', false);
      await client.endChat(subjectId);

      // Assert: the proposal's answer names the turn, the end carries no body
      expect(requested).toEqual([
        { method: 'GET', url: `http://localhost:7420${path}`, body: undefined },
        {
          method: 'POST',
          url: `http://localhost:7420${path}/proposal/reject`,
          body: { turn_id: 'T-0031' },
        },
        { method: 'POST', url: `http://localhost:7420${path}/end`, body: undefined },
      ]);
    },
  );

  it('sends a plan chat turn with a client_turn_id', async () => {
    // Arrange
    respondWith([
      { turn_id: 'T-0041' },
      chatResource({
        subject: { kind: 'plan', id: 'fix-relay' },
        turns: [
          {
            turn_id: 'T-0041',
            kind: 'message',
            author: 'operator',
            status: 'complete',
            format: 'plain',
            untrusted: false,
            text: 'why is it held?',
            steps: [],
            refs: [],
            at: '2026-10-14T10:00:00Z',
          },
          {
            turn_id: 'T-0042',
            kind: 'message',
            author: 'replan',
            status: 'complete',
            format: 'markdown',
            untrusted: false,
            model: 'sonnet',
            text: 'It waits for the scope.',
            steps: [],
            refs: [],
            at: '2026-10-14T10:00:02Z',
          },
        ],
        proposal: null,
      }),
    ]);

    // Act
    await client.chatWithSubject('fix-relay', 'why is it held?');

    // Assert
    expect(requested[0]).toMatchObject({
      method: 'POST',
      url: 'http://localhost:7420/api/v1/plans/fix-relay/chat/turns',
      body: { text: 'why is it held?' },
    });
    expect((requested[0]?.body as Record<string, unknown>)['client_turn_id']).toEqual(
      expect.any(String),
    );
  });

  it('stops reading at the bound while the reply keeps streaming', async () => {
    // Arrange: every read still shows the reply being written.
    const streaming = chatResource({
      turns: [
        {
          turn_id: 'T-0071',
          kind: 'message',
          author: 'operator',
          status: 'complete',
          format: 'plain',
          untrusted: false,
          text: 'add fsynced',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:00Z',
        },
        {
          turn_id: 'T-0072',
          kind: 'message',
          author: 'refine',
          status: 'streaming',
          format: 'markdown',
          untrusted: false,
          model: 'sonnet',
          text: 'The desc',
          steps: [],
          refs: [],
          at: '2026-10-14T10:00:01Z',
        },
      ],
      proposal: null,
    });
    respondWith([{ turn_id: 'T-0071' }, streaming]);
    vi.useFakeTimers();

    // Act
    const pending = client.chatWithSubject('fix-relay', 'add fsynced');
    await vi.advanceTimersByTimeAsync(25_000);
    const chat = await pending;

    // Assert: the bound ends the wait and the chat is returned as it stands.
    expect(chat.turns.map((turn) => turn.text)).toContain('The desc');
  });
});

/** One act of the client: the call, and the request it must send. */
type RouteRow = [
  name: string,
  call: (client: ApiClient) => Promise<unknown>,
  method: string,
  path: string,
  body: unknown,
];

/**
 * The routes the client sends its acts and reads to. Each row is a route the mock runtime serves
 * (its route constants) or the pm-api contract names; the request's method, path and body are the
 * contract the runtime reads, so a changed segment, a lost optional parameter or a wrong body is
 * caught here before the runtime refuses it.
 */
describe('ApiClient routes', () => {
  let client: ApiClient;
  let sent: { url: string; method: string; body: unknown }[];

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_secret');
    client = new ApiClient('http://localhost:7420');
    sent = [];
    globalThis.fetch = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      sent.push({
        url,
        method: init?.method ?? 'GET',
        body: typeof init?.body === 'string' ? JSON.parse(init.body) : undefined,
      });
      return Promise.resolve({ ok: true, status: 200, json: async () => ({}) });
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  const rows: RouteRow[] = [
    ['getDevices', (c) => c.getDevices(), 'GET', '/api/v1/web/devices', undefined],
    [
      'renameDevice',
      (c) => c.renameDevice('dev 1', 'Laptop'),
      'PUT',
      '/api/v1/web/devices/dev%201',
      { label: 'Laptop' },
    ],
    [
      'revokeDevice',
      (c) => c.revokeDevice('dev-1'),
      'DELETE',
      '/api/v1/web/devices/dev-1',
      undefined,
    ],
    [
      'revokeOtherDevices',
      (c) => c.revokeOtherDevices(),
      'DELETE',
      '/api/v1/web/devices?others',
      undefined,
    ],
    [
      'stepOnboarding',
      (c) => c.stepOnboarding('next', { language: 'de' }),
      'POST',
      '/api/v1/onboarding/step',
      { link: 'next', language: 'de' },
    ],
    ['startOnboardingAuto', (c) => c.startOnboardingAuto(), 'POST', '/api/v1/onboarding/auto', {}],
    [
      'openEntry',
      (c) => c.openEntry('p-1', { kind: 'plan' } as never),
      'POST',
      '/api/v1/projects/p-1/entries',
      { kind: 'plan' },
    ],
    ['getEntry', (c) => c.getEntry('e-1'), 'GET', '/api/v1/entries/e-1', undefined],
    [
      'actEntry without a body',
      (c) => c.actEntry('e-1', 'chat'),
      'POST',
      '/api/v1/entries/e-1/links/chat',
      {},
    ],
    [
      'actEntry with a body',
      (c) => c.actEntry('e-1', 'choose:fix', { recipe: 'fix' }),
      'POST',
      '/api/v1/entries/e-1/links/choose:fix',
      { recipe: 'fix' },
    ],
    [
      'listProjectFiles at the checkout root',
      (c) => c.listProjectFiles('p-1'),
      'GET',
      '/api/v1/projects/p-1/files?root=checkout',
      undefined,
    ],
    [
      'listProjectFiles below the home',
      (c) => c.listProjectFiles('p-1', 'home', 'docs'),
      'GET',
      '/api/v1/projects/p-1/files?root=home&path=docs',
      undefined,
    ],
    [
      'getDecomposition',
      (c) => c.getDecomposition('p-1', 'ep-1'),
      'GET',
      '/api/v1/projects/p-1/epics/ep-1/decomposition',
      undefined,
    ],
    [
      'checkDecomposition',
      (c) => c.checkDecomposition('p-1', 'ep-1'),
      'POST',
      '/api/v1/projects/p-1/epics/ep-1/decomposition/check',
      {},
    ],
    [
      'instructDecomposition',
      (c) => c.instructDecomposition('p-1', 'ep-1', { action: 'split' } as never),
      'POST',
      '/api/v1/projects/p-1/epics/ep-1/decomposition/instruct',
      { action: 'split' },
    ],
    [
      'commitDecomposition',
      (c) => c.commitDecomposition('p-1', 'ep-1'),
      'POST',
      '/api/v1/projects/p-1/epics/ep-1/decomposition/commit',
      {},
    ],
    [
      'getUnclaimedLessons',
      (c) => c.getUnclaimedLessons('p-1'),
      'GET',
      '/api/v1/projects/p-1/sources/lessons',
      undefined,
    ],
    [
      'observePullRequest',
      (c) => c.observePullRequest('p-1', '#214'),
      'POST',
      '/api/v1/projects/p-1/sources/pr/observe',
      { pr_url: '#214' },
    ],
    [
      'adoptPullRequest',
      (c) => c.adoptPullRequest({ project_id: 'p-1' } as never),
      'POST',
      '/api/v1/projects/p-1/sources/pr/adopt',
      { project_id: 'p-1' },
    ],
    [
      'previewLocalChanges',
      (c) => c.previewLocalChanges('p-1'),
      'GET',
      '/api/v1/projects/p-1/sources/local-changes/preview',
      undefined,
    ],
    [
      'captureLocalChanges',
      (c) => c.captureLocalChanges('p-1', 'pv-1'),
      'POST',
      '/api/v1/projects/p-1/sources/local-changes/capture',
      { project_id: 'p-1', preview_id: 'pv-1', confirmed: true },
    ],
    [
      'setCredential',
      (c) => c.setCredential('github', 'ghp_x'),
      'PUT',
      '/api/v1/credentials/github',
      { secret: 'ghp_x' },
    ],
    ['getProjects', (c) => c.getProjects(), 'GET', '/api/v1/projects', undefined],
    [
      'getProjectExplorer',
      (c) => c.getProjectExplorer(),
      'GET',
      '/api/v1/projects?all=true',
      undefined,
    ],
    [
      'toggleFavourite',
      (c) => c.toggleFavourite('p-1', true),
      'PUT',
      '/api/v1/projects/p-1/favourite',
      { favourite: true },
    ],
    [
      'startProjectOnboarding',
      (c) => c.startProjectOnboarding('/src/new'),
      'POST',
      '/api/v1/project-onboardings',
      { path: '/src/new' },
    ],
    [
      'releaseProject by default',
      (c) => c.releaseProject('p-1'),
      'POST',
      '/api/v1/projects/p-1/release',
      { project_id: 'p-1', confirm_release: true, force: false },
    ],
    [
      'releaseProject forced',
      (c) => c.releaseProject('p-1', 'moved', true),
      'POST',
      '/api/v1/projects/p-1/release',
      { project_id: 'p-1', confirm_release: true, force: true, reason: 'moved' },
    ],
    ['unenrolProject', (c) => c.unenrolProject('p-1'), 'POST', '/api/v1/projects/p-1/unenrol', {}],
    [
      'abandonOnboarding by its id',
      (c) => c.abandonOnboarding('onb 1'),
      'DELETE',
      '/api/v1/project-onboardings/onb%201',
      undefined,
    ],
    [
      'abandonOnboarding by its link',
      (c) => c.abandonOnboarding('/api/v1/project-onboardings/onb-1/abandon'),
      'DELETE',
      '/api/v1/project-onboardings/onb-1/abandon',
      undefined,
    ],
    [
      'getProjectDetail',
      (c) => c.getProjectDetail('p-1'),
      'GET',
      '/api/v1/projects/p-1',
      undefined,
    ],
    [
      'getEndedWork on its first page',
      (c) => c.getEndedWork('p-1'),
      'GET',
      '/api/v1/projects/p-1/ended?page=1',
      undefined,
    ],
    [
      'getEndedWork on a later page',
      (c) => c.getEndedWork('p-1', 3),
      'GET',
      '/api/v1/projects/p-1/ended?page=3',
      undefined,
    ],
    [
      'getReports older of a project',
      (c) => c.getReports(true, 'p-1'),
      'GET',
      '/api/v1/reports?older=true&project=p-1',
      undefined,
    ],
    ['markReportRead', (c) => c.markReportRead('rep-1'), 'POST', '/api/v1/reports/rep-1/read', {}],
    [
      'getDecisions of a plan',
      (c) => c.getDecisions({ project: 'p-1', plan: 'fix' }),
      'GET',
      '/api/v1/decisions?project=p-1&plan=fix',
      undefined,
    ],
    [
      'getSystemSnapshot of a window and project',
      (c) => c.getSystemSnapshot('today', 'p-1'),
      'GET',
      '/api/v1/system?window=today&project=p-1',
      undefined,
    ],
    [
      'getSystemSnapshot by default',
      (c) => c.getSystemSnapshot(),
      'GET',
      '/api/v1/system',
      undefined,
    ],
    [
      'stopRuntime after a drain',
      (c) => c.stopRuntime('drain'),
      'POST',
      '/api/v1/runtime/stop',
      { now: false, drain: true },
    ],
    [
      'stopRuntime now and restart',
      (c) => c.stopRuntime('now', 'restart'),
      'POST',
      '/api/v1/runtime/stop',
      { now: true, drain: false, then: 'restart' },
    ],
    [
      'upgradeRuntime by default',
      (c) => c.upgradeRuntime(),
      'POST',
      '/api/v1/operator/runtime/upgrade',
      { when: 'drain' },
    ],
    [
      'upgradeRuntime to a version now',
      (c) => c.upgradeRuntime('0.10.0', 'now'),
      'POST',
      '/api/v1/operator/runtime/upgrade',
      { when: 'now', version: '0.10.0' },
    ],
    [
      'executeCleanup of every item',
      (c) => c.executeCleanup('cln-1'),
      'POST',
      '/api/v1/system/cleanup/cln-1/delete',
      { unchecked_ids: [] },
    ],
    [
      'executeCleanup leaving items out',
      (c) => c.executeCleanup('cln-1', ['a']),
      'POST',
      '/api/v1/system/cleanup/cln-1/delete',
      { unchecked_ids: ['a'] },
    ],
    [
      'releaseKeptCleanup of items',
      (c) => c.releaseKeptCleanup(['a']),
      'PUT',
      '/api/v1/system/cleanup/kept',
      { item_ids: ['a'] },
    ],
    [
      'releaseKeptCleanup of none named',
      (c) => c.releaseKeptCleanup(),
      'PUT',
      '/api/v1/system/cleanup/kept',
      { item_ids: [] },
    ],
    [
      'releaseKeptCleanup of all',
      (c) => c.releaseKeptCleanup(undefined, true),
      'PUT',
      '/api/v1/system/cleanup/kept',
      { all: true },
    ],
    [
      'getPlanProcess',
      (c) => c.getPlanProcess('fix'),
      'GET',
      '/api/v1/plans/fix/process',
      undefined,
    ],
    [
      'getTaskActivity',
      (c) => c.getTaskActivity('fix', 'TASK-3'),
      'GET',
      '/api/v1/plans/fix/tasks/TASK-3/activity',
      undefined,
    ],
    [
      'getTaskActivity, a further page',
      (c) => c.getTaskActivity('fix', 'TASK-3', 41),
      'GET',
      '/api/v1/plans/fix/tasks/TASK-3/activity?cursor=41',
      undefined,
    ],
    [
      'getEpicProcess',
      (c) => c.getEpicProcess('relay'),
      'GET',
      '/api/v1/epics/relay/process',
      undefined,
    ],
    ['getEpicResource', (c) => c.getEpicResource('relay'), 'GET', '/api/v1/epics/relay', undefined],
    [
      'getEpicReview',
      (c) => c.getEpicReview('relay', 'watches'),
      'GET',
      '/api/v1/epics/relay/registers/watches',
      undefined,
    ],
    [
      'actOnReviewItem with what the act carries',
      (c) =>
        c.actOnReviewItem('relay', 'findings', 'F-1', 'keep', {
          as: 'watch',
          trigger: { kind: 'landing' },
        }),
      'POST',
      '/api/v1/epics/relay/registers/findings/items/F-1/actions/keep',
      { as: 'watch', trigger: { kind: 'landing' } },
    ],
    [
      'actOnReviewItem without a body of its own',
      (c) => c.actOnReviewItem('relay', 'watches', 'W/1', 'instruct_again'),
      'POST',
      '/api/v1/epics/relay/registers/watches/items/W%2F1/actions/instruct_again',
      {},
    ],
    [
      'acceptRemainingProposals',
      (c) =>
        c.acceptRemainingProposals('relay', 'findings', [
          {
            item_id: 'F-1',
            proposal: { kind: 'keep', rationale: 'still true' },
            version: 'sha256:1',
          },
        ]),
      'POST',
      '/api/v1/epics/relay/registers/findings/actions/accept_remaining',
      {
        items: [
          {
            item_id: 'F-1',
            proposal: { kind: 'keep', rationale: 'still true' },
            version: 'sha256:1',
          },
        ],
      },
    ],
    [
      'finishReview',
      (c) => c.finishReview('relay', 'findings'),
      'POST',
      '/api/v1/epics/relay/registers/findings/actions/finish',
      {},
    ],
    [
      'applyPlanAction without a body',
      (c) => c.applyPlanAction('fix', 'pause'),
      'POST',
      '/api/v1/plans/fix/actions/pause',
      {},
    ],
    [
      'applyPlanAction with a body',
      (c) => c.applyPlanAction('fix', 'abandon', { reason: 'r' }),
      'POST',
      '/api/v1/plans/fix/actions/abandon',
      { reason: 'r' },
    ],
    [
      'applyEpicAction without a body',
      (c) => c.applyEpicAction('relay', 'auto'),
      'POST',
      '/api/v1/epics/relay/actions/auto',
      {},
    ],
    [
      'applyEpicAction with a body',
      (c) => c.applyEpicAction('relay', 'auto', { on: true }),
      'POST',
      '/api/v1/epics/relay/actions/auto',
      { on: true },
    ],
    [
      'getPlanSettings',
      (c) => c.getPlanSettings('fix'),
      'GET',
      '/api/v1/plans/fix/settings',
      undefined,
    ],
  ];

  it.each(rows)(
    '%s sends its request to the runtime route',
    async (_name, call, method, path, body) => {
      // Act
      await call(client);

      // Assert: one request, to the route, with the method and the body the runtime reads
      expect(sent).toEqual([{ url: `http://localhost:7420${path}`, method, body }]);
    },
  );
});

/**
 * The three records of the intent and outline design (`intent-and-outline.adoc`): a plan's intent,
 * its outline, and the epic's intent. The client's types are the wire's, so every field the contract
 * carries is pinned against the mock's own record, and a record that does not fit the contract fails
 * closed instead of reaching a panel half read.
 */
describe('ApiClient intent and outline records', () => {
  let client: ApiClient;

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_secret');
    client = new ApiClient('http://localhost:7420');
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  /**
   * @param name the canonical scenario the runtime serves
   * @param route the route key of the scenario file
   * @returns the record the mock answers that route with
   */
  function served(name: ScenarioName, route: string): unknown {
    return scenario(name).routes[route].representation;
  }

  /**
   * @param body the answer the runtime gives
   * @param status the status of the answer
   */
  function answer(body: unknown, status = 200): void {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: status < 400,
      status,
      json: async () => body,
    });
  }

  it('reads a plan intent with every field of the contract', async () => {
    // Arrange: the mock's own record for fix-relay
    answer(served('running-work', 'GET /api/v1/plans/fix-relay/intent'));

    // Act
    const record = await client.getPlanIntent('fix-relay');

    // Assert
    expect(record).toEqual({
      plan_id: 'fix-relay',
      revision: 3,
      goal: 'Make the relay reconnect without losing queued events.',
      criteria: [
        {
          id: 'AC-001',
          text: 'When a relay connection drops, the relay shall reconnect within five seconds.',
          satisfies: [1, 2],
          status: 'met',
          status_reason: 'The reconnection and backoff tests pass.',
        },
        {
          id: 'AC-002',
          text: 'While the relay reconnects, the queue shall keep every accepted event.',
          satisfies: [2, 3],
          status: 'met',
        },
        {
          id: 'AC-003',
          text: 'The relay shall report the number of reconnects it performed.',
          satisfies: [3],
          status: 'not_verified',
          status_reason: 'The mock harness does not expose the reconnect counter.',
        },
        {
          id: 'AC-004',
          text: 'The old relay endpoint shall keep serving existing clients.',
          satisfies: [1],
          status: 'not_met',
          status_reason: 'The compatibility test still fails for the legacy event shape.',
        },
      ],
      non_goals: [
        { id: 'NG-1', text: 'Change the on-disk queue format.' },
        { id: 'NG-2', text: 'Support more than one relay per machine.' },
      ],
      decisions: [
        {
          id: 'DC-001',
          text: 'Retry with exponential backoff.',
          decider: 'operator',
          options_weighed: ['fixed interval', 'exponential backoff'],
          question_id: 'Q-007',
          adr: { adr_id: 'ADR-0001', relation: 'follows' },
        },
        {
          id: 'DC-002',
          text: 'The quorum set the backoff ceiling at five minutes.',
          decider: 'quorum',
          options_weighed: ['30 seconds', '5 minutes'],
          question_id: 'Q-008',
        },
        {
          id: 'DC-003',
          text: 'The transport stays HTTP/2.',
          decider: 'role',
          options_weighed: ['HTTP/1.1', 'HTTP/2'],
        },
        {
          id: 'DC-004',
          text: 'The existing queue already persists each accepted event.',
          decider: 'fact',
          options_weighed: [],
          evidence: 'pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java',
        },
        {
          id: 'DC-005',
          text: 'The reconnect count leaves the status resource for now.',
          decider: 'operator',
          options_weighed: ['keep the count', 'leave it out'],
          question_id: 'Q-009',
          adr: { adr_id: 'ADR-0002', relation: 'contradicts' },
        },
      ],
      open_questions: ['Does the relay need IPv6 support?'],
      deferred: [
        {
          id: 'DF-001',
          text: 'Add reconnect metrics to the status resource.',
          reason: "No metrics endpoint is in this plan's scope.",
        },
      ],
      builder_check: {
        resolution: 'pending',
        questions: [
          {
            id: 'BQ-001',
            text: 'Which timeout applies when the queue is full during a reconnect?',
            sort: 'operator',
            recommended: true,
            state: 'open',
          },
          {
            id: 'BQ-002',
            text: 'Use the existing retry helper from cui-http.',
            sort: 'minor',
            recommended: false,
            state: 'open',
          },
          {
            id: 'BQ-003',
            text: 'AC-002 answers the event-retention question.',
            sort: 'answered',
            recommended: false,
            state: 'answered',
            answer: 'AC-002',
          },
        ],
      },
    });
  });

  it('reads a plan outline with every field of the contract', async () => {
    // Arrange
    answer(served('running-work', 'GET /api/v1/plans/fix-relay/outline'));

    // Act
    const record = await client.getPlanOutline('fix-relay');

    // Assert
    expect(record).toEqual({
      plan_id: 'fix-relay',
      revision: 2,
      summary: 'Reconnect the relay with backoff and keep the queue durable.',
      deliverables: [
        {
          number: 1,
          title: 'Reconnect the relay',
          intent_gloss: 'Reconnect with exponential backoff.',
          affected_files: [
            {
              path: 'pm-relay/src/main/java/de/planmarshall/relay/RelayConnection.java',
              intent: 'write-replace',
            },
            {
              path: 'pm-relay/src/test/java/de/planmarshall/relay/RelayConnectionTest.java',
              intent: 'write-new',
            },
          ],
          depends_on: [],
          satisfies: ['AC-001', 'AC-004'],
          verification: 'RelayConnectionTest covers reconnect and legacy event shapes.',
        },
        {
          number: 2,
          title: 'Keep the queue durable',
          intent_gloss: 'Persist every accepted event before acknowledging it.',
          affected_files: [
            {
              path: 'pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java',
              intent: 'write-new',
            },
            {
              path: 'pm-relay/src/test/java/de/planmarshall/relay/EventQueueTest.java',
              intent: 'write-new',
            },
          ],
          depends_on: [1],
          satisfies: ['AC-002'],
          verification: 'EventQueueTest restarts the queue with a full buffer.',
        },
        {
          number: 3,
          title: 'Expose the reconnect count',
          intent_gloss: 'Report reconnects on the status resource.',
          affected_files: [
            {
              path: 'pm-relay/src/main/java/de/planmarshall/relay/RelayStatus.java',
              intent: 'write-conditional',
            },
          ],
          depends_on: [1],
          satisfies: ['AC-003'],
        },
      ],
    });
  });

  it('returns an outline without added_dependencies even when the wire carries one', async () => {
    // Arrange: a lagging wire response carrying the retired field
    const wire = {
      ...(served('running-work', 'GET /api/v1/plans/fix-relay/outline') as Record<string, unknown>),
      added_dependencies: [
        { name: 'de.cuioss:cui-http', justification: 'legacy wire lag', deliverable: 1 },
      ],
    };
    answer(wire);

    // Act
    const record = await client.getPlanOutline('fix-relay');

    // Assert
    expect(record).not.toBeNull();
    expect('added_dependencies' in (record as object)).toBe(false);
  });

  it('reads the epic intent with its checks, its plans, and the strings it carries', async () => {
    // Arrange
    answer(served('running-work', 'GET /api/v1/epics/relay-hardening/intent'));

    // Act
    const record = await client.getEpicIntent('relay-hardening');

    // Assert
    expect(record).toEqual({
      epic_id: 'relay-hardening',
      destination: 'The relay survives a dropped connection without losing an event.',
      done_when: [
        {
          text: 'The relay reconnects within five seconds after a dropped connection.',
          verdict: 'met',
          evidence: [
            'pm://plans/fix-relay/report',
            'pm-relay/src/test/java/de/planmarshall/relay/RelayConnectionTest.java',
          ],
        },
        {
          text: 'Every accepted event survives a relay restart.',
          verdict: 'met',
          evidence: ['pm://plans/fix-relay/report'],
        },
        {
          text: 'The reconnect count is observable on the status resource.',
          verdict: 'not_met',
          evidence: ['pm://plans/fix-relay/report'],
        },
        {
          text: 'The legacy relay endpoint keeps serving existing clients.',
          verdict: 'pending',
          evidence: [],
        },
      ],
      non_goals: ['Change the on-disk queue format.', 'Support more than one relay per machine.'],
      not_yet_specified: [
        'Does the relay need IPv6 support?',
        'Should reconnects be rate-limited per client?',
      ],
      plans: [
        {
          plan_id: 'fix-relay',
          title: 'Fix Relay Transport',
          done_when: [
            'The relay reconnects within five seconds.',
            'The queue keeps every accepted event.',
          ],
        },
        {
          plan_id: 'queue-format',
          title: 'Keep the Queue',
          done_when: ['The queue survives a restart.'],
        },
      ],
    });
  });

  it('sends each request to the record route of its own id', async () => {
    // Arrange: every answer is a valid record of its own kind
    const urls: string[] = [];
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      urls.push(url);
      const body = url.includes('/epics/')
        ? served('running-work', 'GET /api/v1/epics/relay-hardening/intent')
        : url.endsWith('/outline')
          ? served('running-work', 'GET /api/v1/plans/fix-relay/outline')
          : served('running-work', 'GET /api/v1/plans/fix-relay/intent');
      return Promise.resolve({ ok: true, status: 200, json: async () => body });
    });

    // Act: an id with a space is encoded into one path segment
    await client.getPlanIntent('fix relay');
    await client.getPlanOutline('fix relay');
    await client.getEpicIntent('relay hardening');

    // Assert
    expect(urls).toEqual([
      'http://localhost:7420/api/v1/plans/fix%20relay/intent',
      'http://localhost:7420/api/v1/plans/fix%20relay/outline',
      'http://localhost:7420/api/v1/epics/relay%20hardening/intent',
    ]);
  });

  it('reads the explicit nulls the engine writes as absent, as the pm-api contract does', async () => {
    // Arrange: a record whose optional members are present and null
    answer({
      plan_id: 'fix-relay',
      revision: 3,
      goal: 'Make the relay reconnect.',
      criteria: [{ id: 'AC-001', text: 'The relay shall reconnect.', satisfies: [], status: null }],
      non_goals: [{ id: 'NG-1', text: 'Do not change the format.' }],
      decisions: [
        {
          id: 'DC-001',
          text: 'The transport stays HTTP/2.',
          decider: 'role',
          options_weighed: [],
          question_id: null,
          evidence: null,
          adr: null,
        },
      ],
      open_questions: [],
      deferred: [],
      builder_check: { resolution: 'pending', questions: [], reason: null },
    });

    // Act
    const record = await client.getPlanIntent('fix-relay');

    // Assert
    expect(record?.criteria[0].status).toBeUndefined();
    expect(record?.decisions[0].adr).toBeUndefined();
    expect(record?.decisions[0].evidence).toBeUndefined();
    expect(record?.decisions[0].question_id).toBeUndefined();
    expect(record?.builder_check?.reason).toBeUndefined();
  });

  it('refuses a builder check that breaks its own rules, naming the field', async () => {
    // Arrange: the three refusals BuilderCheckResource makes, one record each
    const base = {
      plan_id: 'fix-relay',
      revision: 3,
      goal: 'Make the relay reconnect.',
      criteria: [{ id: 'AC-001', text: 'The relay shall reconnect.', satisfies: [] }],
      non_goals: [{ id: 'NG-1', text: 'Do not change the format.' }],
      decisions: [],
      open_questions: [],
      deferred: [],
    };
    const question = {
      id: 'BQ-001',
      text: 'Which timeout applies?',
      sort: 'operator',
      recommended: false,
      state: 'open',
    };

    // Act & Assert: a not_run without its reason, a not_run with questions, a pending with a reason
    answer({ ...base, builder_check: { resolution: 'not_run', questions: [] } });
    await expect(client.getPlanIntent('fix-relay')).rejects.toMatchObject({
      code: 'invalid_response',
      member: expect.stringMatching(/reason/),
    });

    answer({
      ...base,
      builder_check: { resolution: 'not_run', questions: [question], reason: 'lost' },
    });
    await expect(client.getPlanIntent('fix-relay')).rejects.toMatchObject({
      code: 'invalid_response',
      member: expect.stringMatching(/questions/),
    });

    answer({
      ...base,
      builder_check: { resolution: 'pending', questions: [], reason: 'not a reason to carry' },
    });
    await expect(client.getPlanIntent('fix-relay')).rejects.toMatchObject({
      code: 'invalid_response',
      member: expect.stringMatching(/reason/),
    });
  });

  it('answers an absent record with null, so a panel can say refine has not written it yet', async () => {
    // Arrange: the runtime has no record for the plan
    answer({ error: 'intent_not_found', message: 'No intent record' }, 404);

    // Act
    const record = await client.getPlanIntent('not-refined-yet');

    // Assert
    expect(record).toBeNull();
  });

  it('rethrows a read that failed for a reason other than an absent record', async () => {
    // Arrange: the runtime fails the read instead of answering that it has no record
    answer({ error: 'internal', message: 'the store could not be read' }, 500);

    // Act & Assert
    await expect(client.getPlanIntent('fix-relay')).rejects.toThrow();
  });

  it('fails closed on a malformed record instead of answering it half read', async () => {
    // Arrange: a 200 whose record breaks the contract in two places
    answer({
      plan_id: 'fix-relay',
      revision: 'three',
      criteria: [{ id: 'AC-001', text: 'x', satisfies: ['one'] }],
      non_goals: [],
    });

    // Act & Assert
    await expect(client.getPlanIntent('fix-relay')).rejects.toThrow(/invalid_response/);
  });

  it('raises a malformed record under the code its catalogue texts are filed under (WC-071)', async () => {
    // Arrange
    answer({ plan_id: 'fix-relay', revision: 'three', criteria: [], non_goals: [] });

    // Act
    const failure = await client.getPlanIntent('fix-relay').catch((e: unknown) => e);

    // Assert: the code is one of the client's own, and the broken member stays with the failure
    expect(isClientError(failure)).toBe(true);
    expect(errorCodeOf(failure)).toBe('invalid_response');
    expect((failure as { member?: string }).member).toBe('PlanIntentResource.revision');
  });

  it('reads a plan record whose non-goals list is empty, and refuses one without the member', async () => {
    // Arrange: the light lane's record may carry no non-goal, and the engine always writes the list
    const base = {
      plan_id: 'fix-relay',
      revision: 3,
      goal: 'Make the relay reconnect.',
      criteria: [{ id: 'AC-001', text: 'The relay shall reconnect.', satisfies: [] }],
      decisions: [],
      open_questions: [],
      deferred: [],
    };
    answer({ ...base, non_goals: [] });

    // Act
    const record = await client.getPlanIntent('fix-relay');

    // Assert
    expect(record?.non_goals).toEqual([]);

    answer(base);
    await expect(client.getPlanIntent('fix-relay')).rejects.toMatchObject({
      code: 'invalid_response',
      member: expect.stringMatching(/non_goals/),
    });
  });

  it('refuses an unknown closed value', async () => {
    // Arrange: a verdict outside the closed list
    answer({
      epic_id: 'relay-hardening',
      destination: 'd',
      done_when: [{ text: 't', verdict: 'maybe', evidence: [] }],
      non_goals: ['n'],
      not_yet_specified: [],
      plans: [],
    });
    await expect(client.getEpicIntent('relay-hardening')).rejects.toThrow(/invalid_response/);
  });
});

/**
 * A browser that blocks site data answers the `localStorage` getter itself with a `SecurityError`,
 * so the property must not be read outside a guard.
 */
describe('ApiClient with a storage that cannot be read', () => {
  let restore: () => void;

  beforeEach(() => {
    const descriptor = Object.getOwnPropertyDescriptor(globalThis, 'localStorage');
    Object.defineProperty(globalThis, 'localStorage', {
      configurable: true,
      get() {
        throw new DOMException('site data blocked', 'SecurityError');
      },
    });
    restore = () => {
      if (descriptor) {
        Object.defineProperty(globalThis, 'localStorage', descriptor);
      }
    };
  });

  afterEach(() => {
    restore();
  });

  it('answers "not paired" instead of throwing', () => {
    // Arrange
    const client = new ApiClient('http://localhost:7420');

    // Act & Assert
    expect(() => client.isPaired()).not.toThrow();
    expect(client.isPaired()).toBe(false);
    expect(client.getSecret()).toBeNull();
    expect(client.getDeviceId()).toBeNull();
    expect(client.getLabel()).toBeNull();
    expect(() => client.clearAuth()).not.toThrow();
  });

  it('refuses a pairing it cannot keep instead of reporting one', async () => {
    // Arrange: the runtime accepts the code, the browser cannot keep the secret
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        device_secret: 'pmw_secret_123',
        device_id: 'mock-device-1',
        label: 'Test Browser',
      }),
    }) as unknown as typeof fetch;
    const client = new ApiClient('http://localhost:7420');

    // Act
    const failure = await client.pair('KXQB-MRTN').catch((e: unknown) => e);

    // Assert: the cause is told apart, and the code was never sent, so it is still fresh
    expect(isStorageUnavailable(failure)).toBe(true);
    expect(failure).toMatchObject({ codeSpent: false });
    expect(globalThis.fetch).not.toHaveBeenCalled();
  });
});

describe('the identity marks a report names', () => {
  it('keeps the marks of the project and the epic of a report through the normaliser', () => {
    const item = normaliseReportItem({
      id: 'rep-1',
      kind: 'plan.ended',
      subject: 'Ended',
      from: {
        project_id: 'pm-mcp-clients',
        epic_id: 'relay-hardening',
        project_mark: { letters: 'CR', colour: 'ocean', glyph: 'anchor' },
        epic_mark: { letters: 'RH', colour: 'tone:1' },
      },
    } as never);

    expect(item.from?.project_mark).toEqual({ letters: 'CR', colour: 'ocean', glyph: 'anchor' });
    expect(item.from?.epic_mark).toEqual({ letters: 'RH', colour: 'tone:1' });
  });

  it.each([
    ['no member', undefined],
    ['null', null],
    ['a text', 'CL'],
    ['letters without a colour', { letters: 'CL' }],
    ['a colour that is no text', { letters: 'CL', colour: 3 }],
  ])('reads %s as no mark', (_name, raw) => {
    expect(identityMarkRecordOf(raw)).toBeUndefined();
  });

  it('keeps the mark of a project of the cleanup job through the normaliser', async () => {
    localStorage.clear();
    const client = new ApiClient('http://localhost:7420');
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({
        job_id: 'cln-0007',
        projects: [
          { project_id: 'pm-mcp-clients', mark: { letters: 'CL', colour: 'indigo' }, items: [] },
          { project_id: 'pm-mcp-core', items: [] },
        ],
      }),
    });

    const job = await client.getCleanupJob();

    expect(job.projects.map((project) => project.mark)).toEqual([
      { letters: 'CL', colour: 'indigo' },
      undefined,
    ]);
  });

  it('drops a glyph that is no text and keeps the letters and the colour', () => {
    expect(identityMarkRecordOf({ letters: 'CL', colour: 'indigo', glyph: 7 })).toEqual({
      letters: 'CL',
      colour: 'indigo',
    });
  });
});

describe('choosing an identity mark', () => {
  /**
   * @param status the status of the answer
   * @param body the body of the answer
   * @returns the stubbed fetch
   */
  function answer(status: number, body: unknown): ReturnType<typeof vi.fn> {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: status < 400,
      status,
      json: async () => body,
    });
    globalThis.fetch = fetchMock as unknown as typeof fetch;
    return fetchMock;
  }

  /** @returns a client without a kept token */
  function client(): ApiClient {
    localStorage.clear();
    return new ApiClient('http://localhost:7420');
  }

  it('reads the proposal for a project from its id alone', async () => {
    const fetchMock = answer(200, { letters: 'CL', colour: 'ocean' });

    const proposal = await client().getIdentityMarkProposal('pm-mcp-clients');

    expect(proposal).toEqual({ letters: 'CL', colour: 'ocean' });
    expect(String(fetchMock.mock.calls[0][0])).toBe(
      'http://localhost:7420/api/v1/identity-mark/proposal?project_id=pm-mcp-clients',
    );
    expect((fetchMock.mock.calls[0][1] as RequestInit).method).toBe('GET');
  });

  it('reads the proposal for an epic with its title, and with its id when it exists', async () => {
    const fetchMock = answer(200, { letters: 'RH', colour: 'tone:1' });

    await client().getIdentityMarkProposal('pm-mcp-clients', { title: 'Relay Hardening' });
    await client().getIdentityMarkProposal('pm-mcp-clients', {
      title: 'Relay Hardening',
      epicId: 'relay-hardening',
    });

    expect(String(fetchMock.mock.calls[0][0])).toBe(
      'http://localhost:7420/api/v1/identity-mark/proposal?project_id=pm-mcp-clients&title=Relay+Hardening',
    );
    expect(String(fetchMock.mock.calls[1][0])).toBe(
      'http://localhost:7420/api/v1/identity-mark/proposal?project_id=pm-mcp-clients&title=Relay+Hardening&epic_id=relay-hardening',
    );
  });

  it('sets the mark of a project and of an epic with a PUT on its address', async () => {
    const fetchMock = answer(200, { mark: { letters: 'CL', colour: 'rust', glyph: 'key' } });

    const kept = await client().setProjectMark('plan-marshall/core', {
      letters: 'CL',
      colour: 'rust',
      glyph: 'key',
    });
    await client().setEpicMark('relay-hardening', { letters: 'RH', colour: 'plum' });

    expect(kept.mark).toEqual({ letters: 'CL', colour: 'rust', glyph: 'key' });
    const [projectUrl, projectInit] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(String(projectUrl)).toBe(
      'http://localhost:7420/api/v1/projects/plan-marshall%2Fcore/mark',
    );
    expect(projectInit.method).toBe('PUT');
    expect(JSON.parse(String(projectInit.body))).toEqual({
      letters: 'CL',
      colour: 'rust',
      glyph: 'key',
    });
    const [epicUrl, epicInit] = fetchMock.mock.calls[1] as [string, RequestInit];
    expect(String(epicUrl)).toBe('http://localhost:7420/api/v1/epics/relay-hardening/mark');
    expect(epicInit.method).toBe('PUT');
    expect(JSON.parse(String(epicInit.body))).toEqual({ letters: 'RH', colour: 'plum' });
  });

  it('reads the holder, the pair and the free pairs off a refused pair', async () => {
    answer(409, {
      error: 'identity_mark_in_use',
      message: 'pm-mcp-core uses CR. Free pairs: CI, CN, C2.',
      holder: 'pm-mcp-core',
      pair: 'CR',
      free_pairs: ['CI', 'CN', 'C2'],
    });

    const failure = await client()
      .setProjectMark('pm-mcp-clients', { letters: 'CR', colour: 'ocean' })
      .catch((error: unknown) => error);

    expect(identityMarkRefusalOf(failure)).toEqual({
      holder: 'pm-mcp-core',
      pair: 'CR',
      free_pairs: ['CI', 'CN', 'C2'],
    });
  });

  it('reads a refusal without free pairs as one with none', async () => {
    answer(409, { error: 'identity_mark_in_use', holder: 'pm-mcp-core', pair: 'CR' });

    const failure = await client()
      .setEpicMark('relay-hardening', { letters: 'CR', colour: 'tone:1' })
      .catch((error: unknown) => error);

    expect(identityMarkRefusalOf(failure)).toEqual({
      holder: 'pm-mcp-core',
      pair: 'CR',
      free_pairs: [],
    });
  });

  it('reads another refusal, and one that names no holder, as no pair in use', async () => {
    answer(409, { error: 'identity_mark_invalid', holder: 'pm-mcp-core', pair: 'CR' });
    const other = await client()
      .setProjectMark('pm-mcp-clients', { letters: 'CR', colour: 'ocean' })
      .catch((error: unknown) => error);
    answer(409, { error: 'identity_mark_in_use' });
    const bare = await client()
      .setProjectMark('pm-mcp-clients', { letters: 'CR', colour: 'ocean' })
      .catch((error: unknown) => error);

    expect(other).toBeInstanceOf(Error);
    expect(identityMarkRefusalOf(other)).toBeNull();
    expect(bare).toBeInstanceOf(Error);
    expect(identityMarkRefusalOf(bare)).toBeNull();
    expect(identityMarkRefusalOf('identity_mark_in_use')).toBeNull();
    expect(identityMarkRefusalOf(new Error('identity_mark_in_use'))).toBeNull();
  });

  it('reads the refusal off the answer of a project onboarding step, whose 409 is no failure', async () => {
    answer(409, {
      error: 'identity_mark_in_use',
      holder: 'pm-mcp-core',
      pair: 'CR',
      free_pairs: ['CI'],
    });

    const result = await client().stepProjectOnboarding('pm-mcp-clients', 'set', {
      mark: { letters: 'CR', colour: 'ocean' },
    });

    expect(identityMarkRefusalIn(result)).toEqual({
      holder: 'pm-mcp-core',
      pair: 'CR',
      free_pairs: ['CI'],
    });
    expect(identityMarkRefusalIn({ onboarding_id: 'onb-1', step: 3 })).toBeNull();
    expect(identityMarkRefusalIn(null)).toBeNull();
  });
});

describe('the list of what waits', () => {
  /** The URL and page the last read answered. */
  let requested = '';
  let answer: unknown = null;
  /** The client of this block, built on a cleared browser storage. */
  let thisClient: ApiClient;

  beforeEach(() => {
    localStorage.clear();
    thisClient = new ApiClient('http://localhost:7420');
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      requested = url;
      return Promise.resolve({ ok: true, status: 200, json: async () => answer });
    });
  });

  it('reads one page with the runtime order, its total and its older page', async () => {
    answer = {
      page: 2,
      total_pages: 3,
      has_newer: true,
      has_older: true,
      total: 21,
      items: [
        {
          kind: 'decision',
          link: '/api/v1/plans/drop-legacy-api/decisions/Q-009',
          plan: { id: 'drop-legacy-api', title: 'Drop the legacy endpoints' },
          since: '2026-10-16T15:05:00Z',
          blocks: 'plan',
        },
        { kind: 'cleanup_due', link: '/api/v1/system/cleanup' },
      ],
    };

    const page = await thisClient.getNeedsOperator(2);

    expect(requested).toContain('/api/v1/machine/needs-operator?page=2');
    expect(page.total).toBe(21);
    expect(page.has_older).toBe(true);
    expect(page.items.map((item) => item.kind)).toEqual(['decision', 'cleanup_due']);
    expect(page.items[0].plan?.title).toBe('Drop the legacy endpoints');
  });

  it('asks for the first page when the caller names none', async () => {
    answer = { items: [] };

    await thisClient.getNeedsOperator();

    expect(requested).toContain('/api/v1/machine/needs-operator?page=1');
  });
});

describe('ApiClient plan changes', () => {
  it('encodes the plan id and the file path as the contract does, with /, ., a space and a non-ASCII character', async () => {
    // Arrange
    const client = new ApiClient('http://localhost:7420');
    const requested: string[] = [];
    globalThis.fetch = vi.fn().mockImplementation((url: string) => {
      requested.push(String(url));
      return Promise.resolve({
        ok: true,
        status: 200,
        json: async () => ({ plan_id: 'p', state: 'not_captured' }),
      });
    });

    // Act
    await client.getPlanChanges('plan/with space.ü');
    await client.getPlanChangeFile('plan/with space.ü', 'dir/a b.ü/File.ts');

    // Assert
    expect(requested[0]).toBe('http://localhost:7420/api/v1/plans/plan%2Fwith%20space.%C3%BC/changes');
    expect(requested[1]).toBe(
      'http://localhost:7420/api/v1/plans/plan%2Fwith%20space.%C3%BC/changes/file' +
        '?path=dir%2Fa%20b.%C3%BC%2FFile.ts',
    );
  });
});
