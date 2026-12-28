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
    client.retryEventStream();
    await vi.advanceTimersByTimeAsync(0);

    expect(states.at(-1)).toBe('connected');

    unsubscribe();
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

    client.retryEventStream();
    await vi.advanceTimersByTimeAsync(0);
    expect(states.at(-1)).toBe('connected');
    expect(globalThis.fetch).toHaveBeenCalledTimes(1);

    unsubscribe();
  });
});
