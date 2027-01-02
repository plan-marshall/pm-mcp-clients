import { tick } from 'svelte';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import SystemView from './SystemView.svelte';
import { handleRuntimeEvent, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type StatusResponse, type SystemSnapshot } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * Stopping, restarting and upgrading from the system view: what runs, one sentence for each act
 * (`doc/design/shared/system.adoc`, Acting on the Runtime).
 */

/** @param locale the interface locale whose catalogue the view reads */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

const SNAPSHOT: SystemSnapshot = {
  runtime: {
    version: '0.9.1',
    started_at: 'today 08:14',
    uptime_seconds: 22320,
    upgrade_available_version: '0.10.0',
    upgrade_available_date: '2026-10-16',
    upgrade_release_notes_url: '/api/v1/system/release-notes?version=0.10.0',
    upgrade_possible: true,
  },
  work: {
    plans_by_state: { running: 3, paused: 2 },
    epics_by_state: { running: 1 },
    tasks_running: 4,
    tasks_queued: 6,
    active_projects_count: 3,
    recovering_projects: [],
  },
  workers: [
    {
      role: 'planner',
      harness: 'claude',
      model: 'opus-4.5',
      state: 'busy',
      current_plan_title: 'fix-relay',
    },
    {
      role: 'implementer',
      harness: 'claude',
      model: 'sonnet-4.5',
      state: 'busy',
      current_plan_title: 'relay-docs',
    },
    {
      role: 'implementer',
      harness: 'codex',
      model: 'gpt-5',
      state: 'idle',
      current_plan_title: null,
    },
  ],
  jobs: {
    build: { slots_used: 1, slots_total: 2, queued: 1 },
    test: { slots_used: 1, slots_total: 1, queued: 0 },
    locks_held: 0,
  },
  models: [],
  cleanup: {
    plans_count: 0,
    epics_count: 0,
    logs_count: 0,
    freed_bytes: 0,
    kept_for_good_count: 0,
  },
  window: 'hour',
  project: null,
};

const STATUS: StatusResponse = {
  status: 'ready',
  onboarded: true,
  machine: { name: 'mbp', onboarded: true },
  version: '0.9.1',
  lifecycle_state: 'running',
};

/** Opens an act of the runtime card's menu. */
async function openAct(name: string): Promise<void> {
  await fireEvent.click(await screen.findByTestId('action-bar-overflow'));
  await fireEvent.click(screen.getByRole('menuitem', { name }));
}

describe('acting on the runtime from the system view', () => {
  let eventHandler: ((event: string, data: unknown) => void) | null = null;

  beforeEach(() => {
    vi.restoreAllMocks();
    window.localStorage.clear();
    useCatalogue('en');
    runtimeStore.set(
      makeRuntimeState({ isInitialized: true, isPaired: true, currentRoute: 'system' }),
    );
    eventHandler = null;
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      eventHandler = handler;
      return () => {};
    });
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [],
      being_added: [],
    });
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(SNAPSHOT);
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new Error('not asked here'));
  });

  afterEach(() => {
    useCatalogue('en');
  });

  it('shows a failed stop inside the open confirmation, never on the page behind it', async () => {
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(new ClientError('timeout'));
    render(SystemView);
    await openAct('Stop…');
    const dialog = screen.getByTestId('lifecycle-confirm');
    await fireEvent.click(within(dialog).getByRole('button', { name: 'Stop when done' }));

    const error = await within(dialog).findByTestId('lifecycle-error');
    expect(error).toHaveTextContent(
      'Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(screen.getByTestId('lifecycle-confirm')).toBeInTheDocument();
    expect(screen.queryAllByTestId('lifecycle-error')).toHaveLength(1);
  });

  describe('the confirmation of a stop (WR2-242)', () => {
    it('names everything that runs, as the page behind it counts it', async () => {
      render(SystemView);

      await openAct('Stop…');

      expect(screen.getByTestId('lifecycle-confirm')).toHaveTextContent(
        'Running now: 3 plans · 1 epic · 4 tasks · 2 jobs · 3 workers, 2 busy',
      );
    });

    it('says that nothing runs, and asks for no choice of when', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...SNAPSHOT,
        work: { plans_by_state: {}, epics_by_state: {}, tasks_running: 0, tasks_queued: 0 },
        workers: [],
        jobs: {},
      });
      render(SystemView);

      await openAct('Stop…');

      const dialog = screen.getByTestId('lifecycle-confirm');
      expect(dialog).toHaveTextContent('Nothing runs.');
      expect(within(dialog).queryByRole('radiogroup')).not.toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Stop' })).toBeInTheDocument();
    });
  });

  describe('the confirmation of a restart (WR2-375)', () => {
    it.each([
      ['en', 'Restart…', 'then the runtime restarts', 'Cancel'],
      ['de', 'Starte neu…', 'dann startet die Runtime neu', 'Abbrechen'],
    ] as const)(
      'speaks of a restart and closes with Cancel (%s)',
      async (locale, act, words, cancel) => {
        useCatalogue(locale);
        render(SystemView);

        await openAct(act);

        const dialog = screen.getByTestId('lifecycle-confirm');
        expect(dialog).toHaveTextContent(words);
        expect(dialog).not.toHaveTextContent(/then the runtime stops|dann stoppt die Runtime/);
        expect(within(dialog).getByRole('button', { name: cancel })).toBeInTheDocument();
        expect(
          within(dialog).queryByRole('button', { name: /Keep it running|Lass sie laufen/ }),
        ).toBeNull();
      },
    );

    it('keeps the words of a stop for a stop', async () => {
      render(SystemView);

      await openAct('Stop…');

      const dialog = screen.getByTestId('lifecycle-confirm');
      expect(dialog).toHaveTextContent('then the runtime stops');
      expect(within(dialog).getByRole('button', { name: 'Keep it running' })).toBeInTheDocument();
    });
  });

  describe('the confirmation of an upgrade (WR2-243)', () => {
    it('is no danger: the title and the act keep the plain colours', async () => {
      render(SystemView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

      const dialog = await screen.findByTestId('upgrade-consent');
      expect(dialog.querySelector('.dialog--danger, [data-danger="true"]')).toBeNull();
      const act = within(dialog).getByRole('button', { name: 'Upgrade when done' });
      expect(act).toHaveClass('btn--primary');
      expect(act).not.toHaveClass('btn--danger');
    });

    it('marks what is in the way as waited for, not as a passed check', async () => {
      render(SystemView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

      const list = await screen.findByTestId('upgrade-check-list');
      const workers = within(list).getByText('2 workers are busy').closest('li') as HTMLElement;
      expect(workers.querySelector('[data-icon="state.clock"]')).not.toBeNull();
      expect(workers.querySelector('[data-icon="state.check"]')).toBeNull();
      const builds = within(list).getByText('1 build runs').closest('li') as HTMLElement;
      expect(builds.querySelector('[data-icon="state.clock"]')).not.toBeNull();
    });

    it('keeps the tick for a check that is passed', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...SNAPSHOT,
        workers: [],
        jobs: {},
      });
      render(SystemView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

      const list = await screen.findByTestId('upgrade-check-list');
      const workers = within(list).getByText('No worker is busy').closest('li') as HTMLElement;
      expect(workers.querySelector('[data-icon="state.check"]')).not.toBeNull();
    });

    it('names the date of the release, its notes and what runs now', async () => {
      render(SystemView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

      const dialog = await screen.findByTestId('upgrade-consent');
      expect(dialog).toHaveTextContent('installed 0.9.1 → 0.10.0 (2026-10-16)');
      expect(within(dialog).getByRole('link', { name: /Release notes/ })).toBeInTheDocument();
      expect(dialog).toHaveTextContent(
        'Running now: 3 plans · 1 epic · 4 tasks · 2 jobs · 3 workers, 2 busy',
      );
    });
  });

  describe('the drain this tab asked for (handed over)', () => {
    it('keeps the count and the items when runtime.draining arrives before the answer', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ lifecycle_state: 'draining' } as never);
        }),
      );
      const draining = {
        ...STATUS,
        lifecycle_state: 'draining',
        drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
      };
      let serve: (status: StatusResponse) => void = () => {};
      vi.spyOn(apiClient, 'getStatus')
        .mockReturnValueOnce(
          new Promise<StatusResponse>((resolve) => {
            serve = resolve;
          }),
        )
        .mockResolvedValue(draining);
      render(SystemView);
      await openAct('Stop…');
      await fireEvent.click(screen.getByRole('button', { name: 'Stop when done' }));

      // The event comes first and starts its read of the status; then the request is answered,
      // and only then the read of the event.
      handleRuntimeEvent('runtime.draining', {
        asked_by: 'operator',
        withdrawable: true,
        then: 'exit',
      });
      answer();
      await waitFor(() =>
        expect(screen.queryByTestId('lifecycle-confirm')).not.toBeInTheDocument(),
      );
      serve(draining);

      await waitFor(() =>
        expect(get(runtimeStore).drainInfo?.items).toEqual([
          'execute task of fix-relay',
          'build of fix-relay',
        ]),
      );
      expect(get(runtimeStore).drainInfo?.askedBy).toBe('operator');
    });
  });

  describe('the answer to an own stop that an event overtook (review)', () => {
    it('leaves the runtime stopped when it stopped before the request was answered', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ lifecycle_state: 'stopped' } as never);
        }),
      );
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ ...STATUS, lifecycle_state: 'stopped' });
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...SNAPSHOT,
        work: { plans_by_state: {}, epics_by_state: {}, tasks_running: 0, tasks_queued: 0 },
        workers: [],
        jobs: {},
      });
      render(SystemView);
      await openAct('Stop…');
      await fireEvent.click(screen.getByRole('button', { name: 'Stop' }));

      // Nothing ran, so the runtime stopped at once: its event is here before the answer.
      handleRuntimeEvent('runtime.stopping', { then: 'exit' });
      answer();

      await waitFor(() =>
        expect(screen.queryByTestId('lifecycle-confirm')).not.toBeInTheDocument(),
      );
      expect(get(runtimeStore).isStopped).toBe(true);
      expect(get(runtimeStore).isDraining).toBe(false);
    });

    it('keeps the count and the items of a restart when runtime.draining arrives before the answer', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ lifecycle_state: 'draining' } as never);
        }),
      );
      const draining = {
        ...STATUS,
        lifecycle_state: 'draining',
        drain_remaining_items: ['build of fix-relay'],
      };
      let serve: (status: StatusResponse) => void = () => {};
      vi.spyOn(apiClient, 'getStatus')
        .mockReturnValueOnce(
          new Promise<StatusResponse>((resolve) => {
            serve = resolve;
          }),
        )
        .mockResolvedValue(draining);
      render(SystemView);
      await openAct('Restart…');
      await fireEvent.click(screen.getByRole('button', { name: 'Restart when done' }));

      handleRuntimeEvent('runtime.draining', {
        asked_by: 'operator',
        withdrawable: true,
        then: 'restart',
      });
      answer();
      await waitFor(() =>
        expect(screen.queryByTestId('lifecycle-confirm')).not.toBeInTheDocument(),
      );
      serve(draining);

      await waitFor(() =>
        expect(get(runtimeStore).drainInfo?.items).toEqual(['build of fix-relay']),
      );
    });

    it('keeps the steps of an upgrade whose request is not answered yet when the stream resets', async () => {
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
      vi.spyOn(apiClient, 'upgradeRuntime').mockReturnValue(new Promise(() => {}));
      render(SystemView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));
      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade when done' }));
      const status = vi.mocked(apiClient.getStatus);
      const before = status.mock.calls.length;
      const figures = vi.mocked(apiClient.getSystemSnapshot);
      const readsBefore = figures.mock.calls.length;

      eventHandler?.('reset', {});

      // The runtime has not said yet that it upgrades: nothing it answers now ends the progress.
      await waitFor(() => expect(figures.mock.calls).toHaveLength(readsBefore + 1));
      expect(status.mock.calls).toHaveLength(before);
      expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();
    });
  });

  describe('a reset while the request for an upgrade is pending (review)', () => {
    it('asks where the upgrade is once the request is answered', async () => {
      let answer: () => void = () => {};
      vi.spyOn(apiClient, 'upgradeRuntime').mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ status: 'started' } as never);
        }),
      );
      // The runtime finished the upgrade meanwhile; its events were lost with the reset.
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ ...STATUS, version: '0.10.0' });
      render(SystemView);
      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));
      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade when done' }));
      const field = document.createElement('textarea');
      field.value = 'unsent';
      document.body.append(field);
      field.dispatchEvent(new Event('input', { bubbles: true }));
      eventHandler?.('reset', {});

      answer();

      expect(await screen.findByTestId('upgrade-reload')).toBeInTheDocument();
      field.remove();
    });
  });

  describe('a reset of the stream (handed over)', () => {
    it('reads the figures again', async () => {
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(SNAPSHOT);
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      const before = read.mock.calls.length;

      eventHandler?.('reset', {});

      await waitFor(() => expect(read.mock.calls).toHaveLength(before + 1));
    });

    it('ends the progress of an upgrade the runtime finished meanwhile, and asks to load the new app', async () => {
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ ...STATUS, version: '0.10.0' });
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'draining' });
      await screen.findByTestId('upgrade-steps');
      // A field holds text, so the page does not load itself again and the notice stays to be read.
      const field = document.createElement('textarea');
      field.value = 'unsent';
      document.body.append(field);
      field.dispatchEvent(new Event('input', { bubbles: true }));

      eventHandler?.('reset', {});

      expect(await screen.findByTestId('upgrade-reload')).toBeInTheDocument();
      expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument();
      field.remove();
    });

    it('takes the progress away when the runtime still runs the installed release', async () => {
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'fetching' });
      await screen.findByTestId('upgrade-steps');

      eventHandler?.('reset', {});

      await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
      expect(screen.queryByTestId('upgrade-reload')).not.toBeInTheDocument();
    });

    describe('reads of the upgrade that overlap (review)', () => {
      let reads: Array<{ resolve: (status: unknown) => void; reject: (err: Error) => void }>;

      /** Shows an upgrade that runs, with every read of the status left open. */
      async function showUpgrade(step = 'fetching') {
        reads = [];
        vi.spyOn(apiClient, 'getStatus').mockImplementation(
          () => new Promise((resolve, reject) => reads.push({ resolve: resolve as never, reject })),
        );
        render(SystemView);
        await screen.findByRole('heading', { level: 2, name: 'Runtime' });
        eventHandler?.('runtime.upgrading', { version: '0.10.0', step, withdrawable: false });
        await screen.findByTestId('upgrade-steps');
      }

      /** Asks for a read as a reset of the stream does. */
      async function reset() {
        const before = reads.length;
        eventHandler?.('reset', {});
        await waitFor(() => expect(reads).toHaveLength(before + 1));
      }

      /** Waits until the view took up the answer of a read: its own steps after it have run. */
      async function takenUp(index: number) {
        await Promise.allSettled([vi.mocked(apiClient.getStatus).mock.results[index].value]);
        await tick();
        await tick();
      }

      it('keeps the progress another client started while the runtime was asked', async () => {
        await showUpgrade();
        await reset();
        eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'verifying' });

        reads[0].resolve(STATUS);
        await takenUp(0);

        expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();
      });

      it('takes up the answer of a read though a plain stop was announced meanwhile', async () => {
        await showUpgrade();
        await reset();
        eventHandler?.('runtime.stopping', { then: 'exit' });

        reads[0].resolve(STATUS);

        await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
      });

      it('keeps what the later read said when an earlier one is answered after it', async () => {
        await showUpgrade();
        await reset();
        await reset();
        reads[1].resolve({ ...STATUS, lifecycle_state: 'upgrading' });
        await takenUp(1);

        reads[0].resolve(STATUS);
        await takenUp(0);

        expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();
      });

      it('takes up the earlier answer when the later read fails', async () => {
        await showUpgrade();
        await reset();
        await reset();
        reads[1].reject(new Error('HTTP 503'));

        reads[0].resolve(STATUS);

        await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
      });

      it('takes the stale progress away when the only read after reset fails', async () => {
        await showUpgrade();
        await reset();
        reads[0].reject(new Error('HTTP 503'));

        await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
      });

      it('takes the stale progress away although a read of an earlier epoch is still pending', async () => {
        await showUpgrade();
        await reset();
        eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'verifying' });
        await reset();
        reads[1].reject(new Error('HTTP 503'));

        await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
        reads[0].resolve(STATUS);
        await tick();
        expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument();
      });

      it('asks again after Upgrade now when a read was answered while the act was open', async () => {
        let answer: () => void = () => {};
        vi.spyOn(apiClient, 'upgradeRuntime').mockReturnValue(
          new Promise((resolve) => {
            answer = () => resolve({ status: 'started' } as never);
          }),
        );
        await showUpgrade('draining');
        await reset();
        await fireEvent.click(screen.getByRole('button', { name: 'Upgrade now' }));
        reads[0].resolve(STATUS);
        await takenUp(0);
        expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();

        answer();

        await waitFor(() => expect(reads).toHaveLength(2));
      });

      it('makes up the read after a stop that was open when the stream was reset', async () => {
        let answer: () => void = () => {};
        vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
          new Promise((resolve) => {
            answer = () => resolve({ status: 'stopping' } as never);
          }),
        );
        reads = [];
        vi.spyOn(apiClient, 'getStatus').mockImplementation(
          () => new Promise((resolve, reject) => reads.push({ resolve: resolve as never, reject })),
        );
        render(SystemView);
        await openAct('Stop…');
        eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'fetching' });
        await fireEvent.click(await screen.findByRole('button', { name: 'Stop when done' }));
        eventHandler?.('reset', {});
        expect(reads).toHaveLength(0);

        answer();

        await waitFor(() => expect(reads.length).toBeGreaterThan(0));
        for (const read of reads) read.resolve(STATUS);
        await waitFor(() => expect(screen.queryByTestId('upgrade-steps')).not.toBeInTheDocument());
      });
    });

    it('keeps the progress of an upgrade that still runs', async () => {
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
        ...STATUS,
        lifecycle_state: 'upgrading',
      });
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(SNAPSHOT);
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      eventHandler?.('runtime.upgrading', { version: '0.10.0', step: 'fetching' });
      await screen.findByTestId('upgrade-steps');
      const before = read.mock.calls.length;

      eventHandler?.('reset', {});

      await waitFor(() => expect(read.mock.calls).toHaveLength(before + 1));
      expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();
    });
  });
});
