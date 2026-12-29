import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { ApiClient, type EventStreamState } from './client';

/** A response body that never ends, so the stream stays connected while the test reads it. */
function hangingBody() {
  return {
    getReader: () => ({
      read: () => new Promise<never>(() => {}),
      cancel: () => Promise.resolve(),
    }),
  };
}

/**
 * The state of the shared event stream: what the stream reports while the machine goes away,
 * while the client retries, and after it gave up (UX-P-12).
 */
describe('the event stream state', () => {
  let client: ApiClient;
  let states: EventStreamState[];

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_secret_of_the_test_browser');
    client = new ApiClient('http://localhost:7420');
    states = [];
    client.setOnStreamState((state) => states.push(state));
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('reports connecting, then reconnecting while it retries, then offline once it gave up', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('the machine is away'));
    const unsubscribe = client.subscribeEvents(() => {});

    await vi.advanceTimersByTimeAsync(0);
    expect(states).toEqual(['connecting', 'reconnecting']);

    await vi.advanceTimersByTimeAsync(25_000);
    expect(states.at(-1)).toBe('offline');
    expect(states.filter((state) => state === 'offline')).toHaveLength(1);

    unsubscribe();
  });

  it('reports connected once the machine answers, and reconnecting when the stream drops', async () => {
    let reads = 0;
    const body = {
      getReader: () => ({
        read: () => {
          reads += 1;
          return reads === 1 ? Promise.resolve({ done: true }) : new Promise<never>(() => {});
        },
        cancel: () => Promise.resolve(),
      }),
    };
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body });

    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);

    // The first read ends the stream at once, so a live stream that drops reports the retry.
    expect(states).toContain('connected');
    expect(states.at(-1)).toBe('reconnecting');

    unsubscribe();
  });

  it('comes back live on the retry after it gave up', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('the machine is away'));
    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(25_000);
    expect(states.at(-1)).toBe('offline');

    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    void client.retryEventStream();
    await vi.advanceTimersByTimeAsync(0);

    expect(states.at(-1)).toBe('connected');

    unsubscribe();
  });

  describe('the attempt Try again starts', () => {
    /** Lets the stream give up, then answers the next attempts as the test says. */
    async function giveUp(): Promise<() => void> {
      globalThis.fetch = vi.fn().mockRejectedValue(new Error('the machine is away'));
      const unsubscribe = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(9 * 2000);
      expect(states.at(-1)).toBe('offline');
      return unsubscribe;
    }

    /** @param attempt the promise of an attempt @returns a reader of whether it has settled */
    function watch(attempt: Promise<void>): () => boolean {
      let settled = false;
      void Promise.resolve(attempt).then(() => (settled = true));
      return () => settled;
    }

    it.each([
      ['is connected', { ok: true, status: 200, body: hangingBody() }, 'connected'],
      ['has failed', new Error('the machine is away'), 'offline'],
    ] as const)('is over once the stream %s, not before', async (_end, answer, state) => {
      const unsubscribe = await giveUp();
      let respond: () => void = () => {};
      globalThis.fetch = vi.fn().mockImplementation(
        () =>
          new Promise((resolve, reject) => {
            respond = () => (answer instanceof Error ? reject(answer) : resolve(answer));
          }),
      ) as never;

      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);
      expect(over()).toBe(false);

      respond();
      await vi.advanceTimersByTimeAsync(0);
      expect(over()).toBe(true);
      expect(states.at(-1)).toBe(state);
      unsubscribe();
    });

    it('is over at the deadline of a connect the machine never answers', async () => {
      const unsubscribe = await giveUp();
      globalThis.fetch = vi.fn().mockImplementation(
        (_url: string, init: { signal: AbortSignal }) =>
          new Promise((_resolve, reject) => {
            init.signal.addEventListener('abort', () => reject(new Error('aborted')));
          }),
      ) as never;

      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(9_999);
      expect(over()).toBe(false);
      await vi.advanceTimersByTimeAsync(1);
      expect(over()).toBe(true);
      unsubscribe();
    });

    it('is the attempt that runs already, for a second press', async () => {
      const unsubscribe = await giveUp();
      let respond: () => void = () => {};
      const fetchMock = vi.fn().mockImplementation(
        () =>
          new Promise((resolve) => {
            respond = () => resolve({ ok: true, status: 200, body: hangingBody() });
          }),
      );
      globalThis.fetch = fetchMock as never;

      const first = watch(client.retryEventStream());
      const second = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);
      expect(fetchMock).toHaveBeenCalledTimes(1);
      expect([first(), second()]).toEqual([false, false]);

      respond();
      await vi.advanceTimersByTimeAsync(0);
      expect([first(), second()]).toEqual([true, true]);
      unsubscribe();
    });

    it('is over when the stream is ended while it runs', async () => {
      const unsubscribe = await giveUp();
      globalThis.fetch = vi.fn().mockImplementation(
        (_url: string, init: { signal: AbortSignal }) =>
          new Promise((_resolve, reject) => {
            init.signal.addEventListener('abort', () => reject(new Error('aborted')));
          }),
      ) as never;
      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);

      unsubscribe();
      await vi.advanceTimersByTimeAsync(0);

      expect(over()).toBe(true);
    });

    it('is over although the request ignores that the stream was ended', async () => {
      const unsubscribe = await giveUp();
      // A request that answers nothing, not even its abort.
      globalThis.fetch = vi.fn().mockImplementation(() => new Promise(() => {})) as never;
      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);
      expect(over()).toBe(false);

      unsubscribe();
      await vi.advanceTimersByTimeAsync(0);

      expect(over()).toBe(true);
    });

    it('is over at once for a stream of a browser that holds no pairing', async () => {
      localStorage.removeItem('pm_device_secret');
      const fetchMock = vi.fn();
      globalThis.fetch = fetchMock as never;
      const unsubscribe = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(0);

      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);

      expect(over()).toBe(true);
      expect(fetchMock).not.toHaveBeenCalled();
      unsubscribe();
    });

    it('is over for a press the moment the stream says that it is connected', async () => {
      const unsubscribe = await giveUp();
      globalThis.fetch = vi
        .fn()
        .mockResolvedValue({ ok: true, status: 200, body: hangingBody() }) as never;
      let over: () => boolean = () => false;
      client.setOnOnline(() => {
        over = watch(client.retryEventStream());
      });

      void client.retryEventStream();
      await vi.advanceTimersByTimeAsync(0);
      expect(states.at(-1)).toBe('connected');

      // The stream lives on: the press has nothing to wait for.
      await vi.advanceTimersByTimeAsync(10 * 60_000);
      expect(over()).toBe(true);
      unsubscribe();
    });

    it.each(['a live stream', 'no stream at all'])('is over at once for %s', async (what) => {
      globalThis.fetch = vi
        .fn()
        .mockResolvedValue({ ok: true, status: 200, body: hangingBody() }) as never;
      const unsubscribe = what === 'a live stream' ? client.subscribeEvents(() => {}) : () => {};
      await vi.advanceTimersByTimeAsync(0);

      const over = watch(client.retryEventStream());
      await vi.advanceTimersByTimeAsync(0);

      expect(over()).toBe(true);
      unsubscribe();
    });
  });

  it('goes on trying after it gave up, slowly, and stays offline until it is connected', async () => {
    const fetchMock = vi.fn().mockRejectedValue(new Error('the machine is away'));
    globalThis.fetch = fetchMock as unknown as typeof fetch;
    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(9 * 2000);
    expect(states).toEqual(['connecting', 'reconnecting', 'offline']);
    expect(fetchMock).toHaveBeenCalledTimes(10);

    // Two more attempts, half a minute apart, and no other word than offline.
    await vi.advanceTimersByTimeAsync(60_000);
    expect(fetchMock).toHaveBeenCalledTimes(12);
    expect(states).toEqual(['connecting', 'reconnecting', 'offline']);

    fetchMock.mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    await vi.advanceTimersByTimeAsync(30_000);
    expect(states).toEqual(['connecting', 'reconnecting', 'offline', 'connected']);

    unsubscribe();
  });

  it.each([
    ['reconnecting', 0],
    ['offline', 9 * 2000],
  ] as const)(
    'schedules no further attempt once a subscriber has ended the stream on hearing %s',
    async (heard, after) => {
      const fetchMock = vi.fn().mockRejectedValue(new Error('the machine is away'));
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      let unsubscribe = (): void => {};
      unsubscribe = client.subscribePathEvents(
        '/api/v1/plans/plan-1/events',
        () => {},
        undefined,
        (state) => {
          if (state === heard) unsubscribe();
        },
      );

      await vi.advanceTimersByTimeAsync(after);
      const attempts = fetchMock.mock.calls.length;

      // The stream is ended: no timer waits for it, and none tries again.
      expect(vi.getTimerCount()).toBe(0);
      await vi.advanceTimersByTimeAsync(60_000);
      expect(fetchMock).toHaveBeenCalledTimes(attempts);
    },
  );

  it('reads nothing of a stream a subscriber ended on hearing that it is connected', async () => {
    const getReader = vi.fn();
    const cancel = vi.fn().mockResolvedValue(undefined);
    globalThis.fetch = vi
      .fn()
      .mockResolvedValue({ ok: true, status: 200, body: { getReader, cancel } }) as never;
    const online = vi.fn();
    client.setOnOnline(online);
    let unsubscribe = (): void => {};
    unsubscribe = client.subscribePathEvents(
      '/api/v1/plans/plan-1/events',
      () => {},
      undefined,
      (state) => {
        if (state === 'connected') unsubscribe();
      },
    );

    await vi.advanceTimersByTimeAsync(0);

    expect(getReader).not.toHaveBeenCalled();
    expect(cancel).toHaveBeenCalledTimes(1);
    expect(vi.getTimerCount()).toBe(0);
    // The machine answered all the same: who waits to hear that it is back still hears it.
    expect(online).toHaveBeenCalledTimes(1);
  });

  it('reads nothing of a stream whose caller withdrew its signal on hearing that it is connected', async () => {
    const getReader = vi.fn();
    const cancel = vi.fn().mockResolvedValue(undefined);
    globalThis.fetch = vi
      .fn()
      .mockResolvedValue({ ok: true, status: 200, body: { getReader, cancel } }) as never;
    const caller = new AbortController();
    client.subscribePathEvents(
      '/api/v1/plans/plan-1/events',
      () => {},
      caller.signal,
      (state) => {
        if (state === 'connected') caller.abort();
      },
    );

    await vi.advanceTimersByTimeAsync(0);

    expect(getReader).not.toHaveBeenCalled();
    expect(cancel).toHaveBeenCalledTimes(1);
  });

  it.each(['focus', 'online'])(
    'tries at once when the window reports %s after it gave up',
    async (event) => {
      const fetchMock = vi.fn().mockRejectedValue(new Error('the machine is away'));
      globalThis.fetch = fetchMock as unknown as typeof fetch;
      const unsubscribe = client.subscribeEvents(() => {});
      await vi.advanceTimersByTimeAsync(9 * 2000);
      expect(fetchMock).toHaveBeenCalledTimes(10);

      fetchMock.mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
      window.dispatchEvent(new Event(event));
      await vi.advanceTimersByTimeAsync(0);
      expect(fetchMock).toHaveBeenCalledTimes(11);
      expect(states.at(-1)).toBe('connected');

      // A live stream has nothing to try, and an ended one listens no longer.
      window.dispatchEvent(new Event(event));
      unsubscribe();
      window.dispatchEvent(new Event(event));
      await vi.advanceTimersByTimeAsync(60_000);
      expect(fetchMock).toHaveBeenCalledTimes(11);
    },
  );

  it('reaches offline when the machine accepts the stream and ends it again without data', async () => {
    // A proxy or a half-open connection can accept the stream and close it at once. Only data
    // proves the connection alive, so these attempts count and the stream gives up eventually.
    const body = {
      getReader: () => ({
        read: () => Promise.resolve({ done: true }),
        cancel: () => Promise.resolve(),
      }),
    };
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body });

    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(25_000);

    expect(states.at(-1)).toBe('offline');

    unsubscribe();
  });

  it('reports offline when the last subscriber leaves', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(states.at(-1)).toBe('connected');

    unsubscribe();
    expect(states.at(-1)).toBe('offline');
  });

  it('keeps an entry stream retrying past the shared stream limit', async () => {
    // An entry has no offline notice and no Try again: it must outlast the shared stream's limit.
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('the machine is away'));
    const unsubscribe = client.subscribeEntryEvents('ent-1', () => {});

    await vi.advanceTimersByTimeAsync(25_000);

    expect(
      (globalThis.fetch as unknown as { mock: { calls: unknown[] } }).mock.calls.length,
    ).toBeGreaterThan(10);

    unsubscribe();
  });

  it.each([403, 404, 410])(
    'ends an entry stream the runtime refuses with %i, and tells the one that opened it (WC-070)',
    async (status) => {
      const fetchMock = vi.fn().mockResolvedValue({ ok: false, status });
      globalThis.fetch = fetchMock as never;
      const ended = vi.fn();
      const unsubscribe = client.subscribeEntryEvents('ent-gone', () => {}, { onEnd: ended });

      await vi.advanceTimersByTimeAsync(10 * 60_000);

      expect(fetchMock).toHaveBeenCalledTimes(1);
      expect(ended).toHaveBeenCalledOnce();
      unsubscribe();
    },
  );

  it.each([400, 409, 422])(
    'asks again for an entry stream answered with %i, which says nothing of the entry being gone',
    async (status) => {
      const fetchMock = vi.fn().mockResolvedValue({ ok: false, status });
      globalThis.fetch = fetchMock as never;
      const ended = vi.fn();
      const unsubscribe = client.subscribeEntryEvents('ent-1', () => {}, { onEnd: ended });

      await vi.advanceTimersByTimeAsync(4_000);

      expect(fetchMock).toHaveBeenCalledTimes(3);
      expect(ended).not.toHaveBeenCalled();
      unsubscribe();
    },
  );

  it('says nothing of an end when the refusal arrives after the subscriber left', async () => {
    // Arrange: the answer is there, and what the client makes of it has not run yet
    const answer = Promise.withResolvers<{ ok: boolean; status: number }>();
    globalThis.fetch = vi.fn().mockReturnValue(answer.promise) as never;
    const ended = vi.fn();
    const unsubscribe = client.subscribeEntryEvents('ent-gone', () => {}, { onEnd: ended });
    await vi.advanceTimersByTimeAsync(0);

    // Act
    answer.resolve({ ok: false, status: 404 });
    unsubscribe();
    await vi.advanceTimersByTimeAsync(60_000);

    // Assert
    expect(ended).not.toHaveBeenCalled();
  });

  it('tells the end of a refused entry stream once, whatever wakes the browser afterwards', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 404 });
    globalThis.fetch = fetchMock as never;
    const ended = vi.fn();
    const unsubscribe = client.subscribeEntryEvents('ent-gone', () => {}, { onEnd: ended });
    await vi.advanceTimersByTimeAsync(0);

    window.dispatchEvent(new Event('focus'));
    window.dispatchEvent(new Event('online'));
    await vi.advanceTimersByTimeAsync(60_000);
    unsubscribe();

    expect(ended).toHaveBeenCalledOnce();
    expect(fetchMock).toHaveBeenCalledOnce();
  });

  it('says nothing of an end to the one that ended an entry stream itself', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    const ended = vi.fn();
    const unsubscribe = client.subscribeEntryEvents('ent-1', () => {}, { onEnd: ended });
    await vi.advanceTimersByTimeAsync(0);

    unsubscribe();
    await vi.advanceTimersByTimeAsync(60_000);

    expect(ended).not.toHaveBeenCalled();
  });

  it.each([403, 404, 410])(
    'asks for a shared stream refused with %i slowly at once, and says that it is offline (WC-070)',
    async (status) => {
      const fetchMock = vi.fn().mockResolvedValue({ ok: false, status });
      globalThis.fetch = fetchMock as never;
      const unsubscribe = client.subscribeEvents(() => {});

      await vi.advanceTimersByTimeAsync(0);
      expect(states.at(-1)).toBe('offline');
      // The quick attempts of a dropped stream, two seconds apart, are not made.
      await vi.advanceTimersByTimeAsync(29_999);
      expect(fetchMock).toHaveBeenCalledTimes(1);
      await vi.advanceTimersByTimeAsync(1);
      expect(fetchMock).toHaveBeenCalledTimes(2);

      unsubscribe();
    },
  );

  it('takes a shared stream answered with 409 as a drop: the quick attempts are made', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 409 });
    globalThis.fetch = fetchMock as never;
    const unsubscribe = client.subscribeEvents(() => {});

    await vi.advanceTimersByTimeAsync(4_000);

    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect(states.at(-1)).not.toBe('offline');
    unsubscribe();
  });

  it('retries an answer of a failed server like a dropped stream', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 503 });
    globalThis.fetch = fetchMock as never;
    const unsubscribe = client.subscribeEntryEvents('ent-1', () => {});

    await vi.advanceTimersByTimeAsync(4_000);

    expect(fetchMock).toHaveBeenCalledTimes(3);
    unsubscribe();
  });

  it('opens a new shared stream for the next subscriber after the stream ended with its pairing (WC-069)', async () => {
    // Arrange: one subscriber outlives the end of the pairing
    const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 401 });
    globalThis.fetch = fetchMock as never;
    const outlives = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(localStorage.getItem('pm_device_secret')).toBeNull();
    expect(states.at(-1)).toBe('offline');

    // Act: the browser is paired again and the next subscriber arrives
    localStorage.setItem('pm_device_secret', 'pmw_secret_of_the_next_pairing');
    fetchMock.mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    const next = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);

    // Assert
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(states.at(-1)).toBe('connected');
    outlives();
    next();
  });

  it('opens the shared stream on Try again after it ended with its pairing (WC-069)', async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: false, status: 401 });
    globalThis.fetch = fetchMock as never;
    const outlives = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);

    localStorage.setItem('pm_device_secret', 'pmw_secret_of_the_next_pairing');
    fetchMock.mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    void client.retryEventStream();
    await vi.advanceTimersByTimeAsync(0);

    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(states.at(-1)).toBe('connected');
    outlives();
  });

  it('opens the shared stream for the next subscriber of a browser that was not paired at the first (WC-069)', async () => {
    // Arrange: a subscriber of a browser without a pairing, for which nothing is asked
    localStorage.removeItem('pm_device_secret');
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    globalThis.fetch = fetchMock as never;
    const early = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(fetchMock).not.toHaveBeenCalled();

    // Act
    localStorage.setItem('pm_device_secret', 'pmw_secret_of_the_test_browser');
    const next = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);

    // Assert
    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(states.at(-1)).toBe('connected');
    early();
    next();
  });

  it('ends a connect attempt that never answers and counts it as a failure', async () => {
    // A socket that is accepted and never answers must not pin the stream in `connecting`.
    globalThis.fetch = vi.fn(
      (_url: string, init?: RequestInit) =>
        new Promise((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () => reject(new Error('aborted')));
        }),
    ) as unknown as typeof fetch;

    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(states).toEqual(['connecting']);

    await vi.advanceTimersByTimeAsync(10_500);
    expect(states).toContain('reconnecting');

    unsubscribe();
  });

  it('does nothing on a retry while the stream is live', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 200, body: hangingBody() });
    const unsubscribe = client.subscribeEvents(() => {});
    await vi.advanceTimersByTimeAsync(0);
    expect(states.at(-1)).toBe('connected');

    void client.retryEventStream();
    await vi.advanceTimersByTimeAsync(0);
    expect(states.at(-1)).toBe('connected');
    expect(globalThis.fetch).toHaveBeenCalledTimes(1);

    unsubscribe();
  });
});
