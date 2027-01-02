import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import SystemView from './SystemView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type SystemSnapshot } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { get } from 'svelte/store';

/**
 * The figures of the system view: whose they are, since when, which count, what an old figure
 * looks like and how a failed read is told (`doc/design/shared/system.adoc`, The Figures).
 */

/** @param locale the interface locale whose catalogue the view reads */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/** @returns a snapshot as the client holds it after reading the runtime's answer */
function snapshotOf(change: Partial<SystemSnapshot> = {}): SystemSnapshot {
  return {
    runtime: {
      version: '0.9.1',
      build_date: '2026-10-02',
      started_at: 'today 08:14',
      uptime_seconds: 22320,
      memory_used_bytes: 432013312,
      memory_max_bytes: 1073741824,
      memory_resident_bytes: 713031680,
      cpu_percent: 4,
      cpu_measured: true,
      machine_store_bytes: 2469606195,
      disk_free_bytes: 40802189312,
      disk_measured_at: '13:40',
      socket_listener: true,
      loopback_address: '127.0.0.1:7420',
      lan_address: null,
      lan_devices_count: 0,
      upgrade_available_version: null,
      upgrade_possible: true,
    },
    work: {
      plans_by_state: { running: 3 },
      epics_by_state: { running: 1 },
      tasks_running: 4,
      tasks_queued: 6,
      active_projects_count: 2,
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
    ],
    jobs: {
      build: { slots_used: 1, slots_total: 2, queued: 1 },
      test: { slots_used: 0, slots_total: 1, queued: 0 },
      locks_held: 3,
      locks: [
        { kind: 'plan', title: 'fix-relay', project: 'pm-mcp-clients', since: 'today 13:58' },
        { kind: 'epic', title: 'relay-hardening', project: 'pm-mcp-clients', since: 'today 12:10' },
        { kind: 'workspace', title: 'pm-mcp-core', since: 'today 13:40' },
      ],
    },
    models: [],
    cleanup: {
      plans_count: 0,
      epics_count: 0,
      logs_count: 0,
      read_reports_count: 0,
      unenrolled_projects_count: 0,
      freed_bytes: 0,
      kept_for_good_count: 4,
      last_sweep_at: 'today 03:00',
      next_check_at: 'tomorrow 03:00',
    },
    window: 'hour',
    project: null,
    ...change,
  };
}

/** @param overrides the runtime figures this test changes @returns the snapshot with them */
function withRuntime(overrides: Partial<SystemSnapshot['runtime']>): SystemSnapshot {
  const snapshot = snapshotOf();
  return { ...snapshot, runtime: { ...snapshot.runtime, ...overrides } };
}

/** Renders the view on a snapshot and waits for its cards. */
async function show(snapshot: SystemSnapshot = snapshotOf()): Promise<void> {
  vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(snapshot);
  render(SystemView);
  await screen.findByRole('heading', { level: 2, name: /^(Runtime|Laufzeit)$/ });
}

const VIEW = path.resolve(__dirname, 'SystemView.svelte');

describe('the figures of the system view', () => {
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
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 3,
          active_epics_count: 1,
          is_favourite: true,
          is_released: false,
        },
        {
          project_id: 'pm-mcp-core',
          display_name: 'pm-mcp-core',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 1,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
        {
          project_id: 'docs',
          display_name: 'docs',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
  });

  afterEach(() => {
    useCatalogue('en');
  });

  describe('since when (WR2-237)', () => {
    it('says since when the runtime runs and for how long', async () => {
      await show();

      const row = screen.getByText('Running since').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('today 08:14 · 6 h 12 min');
    });

    it('writes an instant of the runtime in the form of the language', async () => {
      useCatalogue('de');
      const started = new Date();
      started.setHours(8, 14, 0, 0);

      await show(withRuntime({ started_at: started.toISOString() }));

      const row = screen.getByText('Läuft seit').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('heute 08:14 · 6 h 12 min');
    });

    it('shows the time the store was measured as the runtime sent it, never as not available', async () => {
      await show();

      const row = screen.getByText('Store').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('measured 13:40');
      expect(row).not.toHaveTextContent('not available');
    });

    it('says not available only where the runtime sent no time', async () => {
      await show(withRuntime({ disk_measured_at: undefined }));

      const row = screen.getByText('Store').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('measured not available');
    });
  });

  describe('the line of the cleanup (WR2-389, WR2-237)', () => {
    it('says that nothing is due and when the next check is, one step from the cleanup', async () => {
      await show();

      const region = screen.getByRole('region', { name: 'Cleanup' });
      expect(region).toHaveTextContent('nothing due · next check tomorrow 03:00');
      await fireEvent.click(within(region).getByRole('button', { name: 'Open the cleanup' }));
      expect(get(runtimeStore).currentRoute).toBe('cleanup');
    });

    it('counts what is kept for good and says when the sweep last ran', async () => {
      await show();

      const region = screen.getByRole('region', { name: 'Cleanup' });
      expect(region).toHaveTextContent('4 kept for good · last sweep today 03:00');
    });

    it('keeps the counts and Review for a job that is due', async () => {
      const snapshot = snapshotOf();
      await show({
        ...snapshot,
        cleanup: { ...snapshot.cleanup, plans_count: 2, freed_bytes: 1932735283 },
      });

      const region = screen.getByRole('region', { name: 'Cleanup' });
      expect(region).toHaveTextContent('due: 2 plans · frees 1.8 GB');
      expect(within(region).getByRole('button', { name: 'Review…' })).toBeInTheDocument();
      expect(region).not.toHaveTextContent('nothing due');
    });

    it('starts the cleanup line with the first kind due, without a leading separator', async () => {
      const snapshot = snapshotOf();
      await show({
        ...snapshot,
        cleanup: {
          ...snapshot.cleanup,
          plans_count: 0,
          epics_count: 2,
          logs_count: 0,
          freed_bytes: 2097152,
        },
      });

      const region = screen.getByRole('region', { name: 'Cleanup' });
      expect(region).toHaveTextContent('due: 2 epics · frees 2 MB');
      expect(region).not.toHaveTextContent('· 2 epics');
    });
  });

  describe('together or per project (WR2-239)', () => {
    it('offers two named choices instead of a select that reads "Per project: All"', async () => {
      await show();

      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });
      expect(within(choice).getByRole('radio', { name: 'Together' })).toHaveAttribute(
        'aria-checked',
        'true',
      );
      expect(within(choice).getByRole('radio', { name: 'Per project' })).toBeInTheDocument();
      expect(screen.queryByTestId('system-project-filter')).not.toBeInTheDocument();
    });

    it('shows the lines of the work once per project with running work, as the runtime answers them', async () => {
      const whole = snapshotOf();
      const read = vi
        .spyOn(apiClient, 'getSystemSnapshot')
        .mockImplementation(async (_window, project) => {
          if (project === 'pm-mcp-clients') {
            return {
              ...whole,
              work: {
                ...whole.work,
                plans_by_state: { running: 2 },
                tasks_running: 3,
                tasks_queued: 1,
              },
            };
          }
          if (project === 'pm-mcp-core') {
            return {
              ...whole,
              work: {
                ...whole.work,
                plans_by_state: { running: 1 },
                epics_by_state: {},
                tasks_running: 1,
                tasks_queued: 5,
              },
            };
          }
          return whole;
        });
      render(SystemView);
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });

      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));

      const clients = await screen.findByRole('group', { name: 'pm-mcp-clients' });
      expect(clients).toHaveTextContent('3 running · 1 queued');
      const core = screen.getByRole('group', { name: 'pm-mcp-core' });
      expect(core).toHaveTextContent('1 running · 5 queued');
      expect(core).toHaveTextContent('none running');
      // A project without running work has no lines, and the client adds nothing up.
      expect(screen.queryByRole('group', { name: 'docs' })).not.toBeInTheDocument();
      expect(read).not.toHaveBeenCalledWith(expect.anything(), 'docs');
    });

    it('keeps the remembered choice when the list of projects cannot be read (review)', async () => {
      window.localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({ window: 'hour', groupBy: 'model', perProject: true }),
      );
      vi.spyOn(apiClient, 'getProjectExplorer').mockRejectedValue(new Error('HTTP 503'));
      await show();

      // No project can be asked for, so no choice is offered and no project's lines are drawn.
      expect(screen.queryByRole('radiogroup', { name: 'Projects' })).not.toBeInTheDocument();
      expect(screen.queryByRole('group', { name: 'pm-mcp-clients' })).not.toBeInTheDocument();
      // The work is shown together for now; what the operator chose is not overwritten.
      expect(JSON.parse(window.localStorage.getItem('pm_system_filters') ?? '{}')).toMatchObject({
        perProject: true,
      });
    });

    it('reads the list of projects again with a refresh after it could not be read (review)', async () => {
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const list = await explorer();
      explorer.mockClear();
      explorer.mockRejectedValueOnce(new Error('HTTP 503'));
      explorer.mockResolvedValue(list);
      await show();
      expect(screen.queryByRole('radiogroup', { name: 'Projects' })).not.toBeInTheDocument();

      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));

      expect(await screen.findByRole('radiogroup', { name: 'Projects' })).toBeInTheDocument();
    });

    it('keeps the choice and the projects it knows when a later read of the list fails (review)', async () => {
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const list = await explorer();
      explorer.mockClear();
      explorer.mockResolvedValueOnce(list);
      explorer.mockRejectedValue(new Error('HTTP 503'));
      await show();
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });

      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));

      expect(await screen.findByRole('group', { name: 'pm-mcp-clients' })).toBeInTheDocument();
      expect(within(choice).getByRole('radio', { name: 'Per project' })).toHaveAttribute(
        'aria-checked',
        'true',
      );
    });

    it('reads the list of projects again with the choice, so a project that started work since is shown (review)', async () => {
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const first = await explorer();
      explorer.mockClear();
      explorer.mockResolvedValueOnce({ ...first, all_projects: first.all_projects.slice(0, 1) });
      explorer.mockResolvedValue(first);
      await show();
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });

      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));

      expect(await screen.findByRole('group', { name: 'pm-mcp-core' })).toBeInTheDocument();
    });

    it('shows a project that started work since, once the runtime sends changed figures (review)', async () => {
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const later = await explorer();
      explorer.mockResolvedValue({ ...later, all_projects: later.all_projects.slice(0, 1) });
      await show();
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });
      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));
      await screen.findByRole('group', { name: 'pm-mcp-clients' });
      expect(screen.queryByRole('group', { name: 'pm-mcp-core' })).not.toBeInTheDocument();
      explorer.mockResolvedValue(later);
      const whole = snapshotOf();
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...whole,
        work: { ...whole.work, plans_by_state: { ...whole.work.plans_by_state, running: 9 } },
      });

      eventHandler?.('system.metrics', {});

      expect(await screen.findByRole('group', { name: 'pm-mcp-core' })).toBeInTheDocument();
    });

    it('asks for the list of projects again after a read that failed, though the work counts the same (review)', async () => {
      window.localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({ window: 'hour', groupBy: 'model', perProject: true }),
      );
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      explorer.mockRejectedValueOnce(new Error('HTTP 503'));
      await show();
      await waitFor(() => expect(explorer.mock.calls).toHaveLength(1));

      eventHandler?.('system.metrics', {});

      expect(await screen.findByRole('group', { name: 'pm-mcp-core' })).toBeInTheDocument();
    });

    it.each(['a refresh', 'a reset'])(
      'reads the list of projects again with %s, though the work counts the same (review)',
      async (how) => {
        const explorer = vi.mocked(apiClient.getProjectExplorer);
        const later = await explorer();
        explorer.mockResolvedValue({ ...later, all_projects: later.all_projects.slice(0, 1) });
        await show();
        const choice = await screen.findByRole('radiogroup', { name: 'Projects' });
        await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));
        await screen.findByRole('group', { name: 'pm-mcp-clients' });
        explorer.mockResolvedValue(later);

        if (how === 'a reset') eventHandler?.('reset', {});
        else await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));

        expect(await screen.findByRole('group', { name: 'pm-mcp-core' })).toBeInTheDocument();
      },
    );

    it('says that nothing runs only once the projects were asked for (review)', async () => {
      window.localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({ window: 'hour', groupBy: 'model', perProject: true }),
      );
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const list = await explorer();
      let answer: () => void = () => {};
      explorer.mockReturnValue(
        new Promise((resolve) => {
          answer = () => resolve({ ...list, all_projects: [] });
        }),
      );
      await show();
      const card = (await screen.findByRole('heading', { level: 2, name: 'Work' })).closest(
        'section',
      ) as HTMLElement;
      expect(card).toHaveTextContent('Reading the figures…');
      expect(card).not.toHaveTextContent('none running');

      answer();

      await waitFor(() => expect(card).toHaveTextContent('none running'));
    });

    it('reads the list of projects once on opening, and not for figures that count the same work (review)', async () => {
      window.localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({ window: 'hour', groupBy: 'model', perProject: true }),
      );
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(snapshotOf());
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      render(SystemView);
      await screen.findByRole('group', { name: 'pm-mcp-core' });
      const core = (): number => read.mock.calls.filter((call) => call[1] === 'pm-mcp-core').length;
      expect(core()).toBe(1);

      eventHandler?.('system.metrics', {});
      await waitFor(() => expect(core()).toBe(2));

      expect(explorer.mock.calls).toHaveLength(1);
    });

    it.each(['plans', 'epics'])(
      'leads from the %s of one project to that project (review)',
      async (kind) => {
        await show();
        const choice = await screen.findByRole('radiogroup', { name: 'Projects' });
        await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));
        const core = await screen.findByRole('group', { name: 'pm-mcp-core' });

        const links = within(core).getAllByRole('button', {
          name: /Show the project pm-mcp-core$/,
        });
        await fireEvent.click(kind === 'plans' ? links[0] : links[links.length - 1]);

        expect(get(runtimeStore)).toMatchObject({
          currentRoute: 'project',
          selectedProjectId: 'pm-mcp-core',
        });
      },
    );

    it('starts no second round of reads per project while one is still running (review)', async () => {
      const whole = snapshotOf();
      const pending: Array<(snapshot: SystemSnapshot) => void> = [];
      const read = vi
        .spyOn(apiClient, 'getSystemSnapshot')
        .mockImplementation((_window, project) =>
          project
            ? new Promise<SystemSnapshot>((resolve) => {
                pending.push(resolve);
              })
            : Promise.resolve(whole),
        );
      render(SystemView);
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });
      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));
      await waitFor(() => expect(pending).toHaveLength(2));
      const perProject = (): number => read.mock.calls.filter((call) => call[1]).length;

      // The runtime sends changed figures up to once a second.
      eventHandler?.('system.metrics', {});
      eventHandler?.('system.metrics', {});
      eventHandler?.('system.metrics', {});
      await waitFor(() =>
        expect(read.mock.calls.filter((call) => !call[1]).length).toBeGreaterThan(3),
      );

      expect(perProject()).toBe(2);
      // Once the round is answered, one more follows for the events that came meanwhile.
      pending.splice(0).forEach((resolve) => resolve(whole));
      await waitFor(() => expect(perProject()).toBe(4));
    });

    it('remembers the choice with the view', async () => {
      await show();
      const choice = await screen.findByRole('radiogroup', { name: 'Projects' });

      await fireEvent.click(within(choice).getByRole('radio', { name: 'Per project' }));

      expect(JSON.parse(window.localStorage.getItem('pm_system_filters') ?? '{}')).toMatchObject({
        perProject: true,
      });
    });
  });

  describe('jobs and locks (WR2-240, WR2-384)', () => {
    it('counts the jobs beside the title Jobs, not the locks', async () => {
      await show();

      const card = screen.getByRole('heading', { level: 2, name: 'Jobs' }).closest('section');
      expect(within(card as HTMLElement).getByText('1 running · 1 queued')).toBeInTheDocument();
      expect(within(card as HTMLElement).queryByText('locks 3 held')).not.toBeInTheDocument();
    });

    it('opens the locks with what holds each and since when', async () => {
      await show();

      const opener = screen.getByRole('button', { name: '3 held' });
      expect(opener).toHaveAttribute('aria-expanded', 'false');
      await fireEvent.click(opener);

      expect(opener).toHaveAttribute('aria-expanded', 'true');
      const list = screen.getByRole('list', { name: 'Locks' });
      const holders = within(list).getAllByRole('listitem');
      expect(holders).toHaveLength(3);
      expect(holders[0]).toHaveTextContent('plan fix-relay · pm-mcp-clients · since today 13:58');
      expect(holders[2]).toHaveTextContent('workspace of pm-mcp-core · since today 13:40');
    });

    it('keeps the count as text where the runtime names no holder', async () => {
      const snapshot = snapshotOf();
      await show({ ...snapshot, jobs: { ...snapshot.jobs, locks: undefined } });

      expect(screen.queryByRole('button', { name: '3 held' })).not.toBeInTheDocument();
      expect(screen.getByText('3 held')).toBeInTheDocument();
    });
  });

  describe('a read that fails (WR2-388, WR2-373)', () => {
    it('says quietly that it reads while a refresh runs', async () => {
      let answer: (snapshot: SystemSnapshot) => void = () => {};
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValueOnce(snapshotOf());
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      read.mockReturnValueOnce(
        new Promise<SystemSnapshot>((resolve) => {
          answer = resolve;
        }),
      );

      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));

      expect(await screen.findByText('Reading the figures…')).toBeInTheDocument();
      // The figures stay where they are while it reads.
      expect(screen.getByRole('heading', { level: 2, name: 'Runtime' })).toBeInTheDocument();
      answer(snapshotOf());
      await waitFor(() => {
        expect(screen.queryByText('Reading the figures…')).not.toBeInTheDocument();
      });
    });

    it('keeps saying that it reads when a quiet read ends before the one the operator asked for (review)', async () => {
      let answer: (snapshot: SystemSnapshot) => void = () => {};
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValueOnce(snapshotOf());
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      read.mockReturnValueOnce(
        new Promise<SystemSnapshot>((resolve) => {
          answer = resolve;
        }),
      );
      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));
      await screen.findByText('Reading the figures…');
      read.mockResolvedValue(snapshotOf());
      const before = read.mock.calls.length;

      eventHandler?.('system.metrics', {});
      await waitFor(() => expect(read.mock.calls).toHaveLength(before + 1));
      await Promise.resolve();

      expect(screen.getByText('Reading the figures…')).toBeInTheDocument();
      answer(snapshotOf());
      await waitFor(() => {
        expect(screen.queryByText('Reading the figures…')).not.toBeInTheDocument();
      });
    });

    it('keeps the figures of a refresh that failed, says so and names the time they are from', async () => {
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValueOnce(snapshotOf());
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      read.mockRejectedValueOnce(new Error('HTTP 503'));

      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));

      const stale = await screen.findByTestId('system-stale');
      expect(within(stale).getByRole('alert')).toBeInTheDocument();
      expect(stale).toHaveTextContent(/The figures are from today \d\d:\d\d\./);
      expect(screen.getByRole('heading', { level: 2, name: 'Runtime' })).toBeInTheDocument();
    });

    it('drops the mark once a read works again', async () => {
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValueOnce(snapshotOf());
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      read.mockRejectedValueOnce(new Error('HTTP 503'));
      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));
      await screen.findByTestId('system-stale');
      read.mockResolvedValueOnce(snapshotOf());

      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));

      await waitFor(() => {
        expect(screen.queryByTestId('system-stale')).not.toBeInTheDocument();
      });
    });

    it('tells a page that could not load in the plain form of the other pages, not in a red panel', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockRejectedValue(new Error('HTTP 503'));
      render(SystemView);

      const error = await screen.findByTestId('system-error');
      expect(within(error).getByTestId('error-state')).toBeInTheDocument();
      expect(error).not.toHaveClass('notice-alert--danger');
      expect(error).not.toHaveClass('notice-alert');
    });
  });

  describe('the window the figures are from (WC-030)', () => {
    it('keeps the name of the window whose figures stand when the read of another one fails', async () => {
      const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValueOnce(snapshotOf());
      render(SystemView);
      const heading = await screen.findByRole('heading', { level: 2, name: 'Models' });
      read.mockRejectedValueOnce(new Error('HTTP 503'));

      await fireEvent.click(screen.getByRole('radio', { name: '7 days' }));

      await screen.findByTestId('system-stale');
      expect(heading.parentElement).toHaveTextContent('Last hour');
      // The control keeps what the operator chose, so the next read asks for it.
      expect(screen.getByRole('radio', { name: '7 days' })).toHaveAttribute('aria-checked', 'true');
    });
  });

  describe('reads that are answered out of order (WC-031)', () => {
    type Read = { answer: (snapshot: SystemSnapshot) => void; fail: (err: Error) => void };
    let reads: Read[];

    /** @param uptime the hours that tell one answer from another @returns the figures with them */
    const figures = (uptime: number, window: SystemSnapshot['window'] = 'hour') => ({
      ...withRuntime({ uptime_seconds: uptime * 3600 }),
      window,
    });
    const uptimeRow = () => screen.getByText('Running since').closest('.metric-row') as HTMLElement;

    /** Shows the view with its first read answered and every later one left open. */
    async function showOpen(): Promise<void> {
      reads = [];
      vi.spyOn(apiClient, 'getSystemSnapshot').mockImplementation(
        () => new Promise((answer, fail) => reads.push({ answer, fail })),
      );
      render(SystemView);
      reads[0].answer(figures(1));
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
    }

    /** Waits until the view took up the end of a read. */
    async function takenUp(index: number): Promise<void> {
      await Promise.allSettled([vi.mocked(apiClient.getSystemSnapshot).mock.results[index].value]);
      await tick();
      await tick();
    }

    it('keeps the figures of the later read when an earlier one is answered after it', async () => {
      await showOpen();
      eventHandler?.('system.metrics', {});
      eventHandler?.('system.metrics', {});
      reads[2].answer(figures(3));
      await waitFor(() => expect(uptimeRow()).toHaveTextContent('3 h'));

      reads[1].answer(figures(2));
      await takenUp(1);

      expect(uptimeRow()).toHaveTextContent('3 h');
    });

    it('marks nothing as old when an earlier read fails after a later one was answered', async () => {
      await showOpen();
      eventHandler?.('system.metrics', {});
      eventHandler?.('system.metrics', {});
      reads[2].answer(figures(3));
      await waitFor(() => expect(uptimeRow()).toHaveTextContent('3 h'));

      reads[1].fail(new Error('HTTP 503'));
      await takenUp(1);

      expect(screen.queryByTestId('system-stale')).not.toBeInTheDocument();
    });

    it('takes up the earlier answer when the later read fails', async () => {
      await showOpen();
      eventHandler?.('system.metrics', {});
      eventHandler?.('system.metrics', {});
      reads[2].fail(new Error('HTTP 503'));
      await screen.findByTestId('system-stale');

      reads[1].answer(figures(2));

      await waitFor(() => expect(uptimeRow()).toHaveTextContent('2 h'));
      expect(screen.queryByTestId('system-stale')).not.toBeInTheDocument();
    });

    it('shows no figures of a window that is no longer chosen', async () => {
      await showOpen();
      eventHandler?.('system.metrics', {});
      await fireEvent.click(screen.getByRole('radio', { name: '7 days' }));

      reads[1].answer(figures(2));
      await takenUp(1);
      expect(uptimeRow()).toHaveTextContent('1 h');

      reads[2].answer(figures(3, '7d'));
      await waitFor(() => expect(uptimeRow()).toHaveTextContent('3 h'));
      const models = screen.getByRole('heading', { level: 2, name: 'Models' }).parentElement;
      expect(models).toHaveTextContent('7 days');
    });

    it('keeps saying that it loads while the read of the window chosen last still runs', async () => {
      reads = [];
      vi.spyOn(apiClient, 'getSystemSnapshot').mockImplementation(
        () => new Promise((answer, fail) => reads.push({ answer, fail })),
      );
      const { container } = render(SystemView);
      await fireEvent.click(screen.getByRole('radio', { name: '7 days' }));

      reads[0].answer(figures(1));
      await takenUp(0);

      expect(container.querySelector('.system-loading')).not.toBeNull();
      reads[1].answer(figures(2, '7d'));
      expect(await screen.findByRole('heading', { level: 2, name: 'Runtime' })).toBeInTheDocument();
    });

    it('asks for the projects again after a refresh whose answer a later read overtook', async () => {
      const explorer = vi.mocked(apiClient.getProjectExplorer);
      const list = await explorer();
      explorer.mockRejectedValueOnce(new Error('HTTP 503'));
      explorer.mockResolvedValue(list);
      await showOpen();
      expect(screen.queryByRole('radiogroup', { name: 'Projects' })).not.toBeInTheDocument();
      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));
      eventHandler?.('system.metrics', {});
      reads[2].answer(figures(3));
      await waitFor(() => expect(uptimeRow()).toHaveTextContent('3 h'));

      reads[1].answer(figures(2));

      expect(await screen.findByRole('radiogroup', { name: 'Projects' })).toBeInTheDocument();
    });
  });

  describe('words and figures in the language (WC-168)', () => {
    it.each([
      ['en', '· build 2026-10-02 (a1b2c3d)', '9.5 %'],
      ['de', '· Build 2026-10-02 (a1b2c3d)', '9,5 %'],
    ] as const)(
      'writes the build and the share of the processors (%s)',
      async (locale, build, cpu) => {
        useCatalogue(locale);
        await show(withRuntime({ build_date: '2026-10-02 (a1b2c3d)', cpu_percent: 9.5 }));

        const row = screen.getByText('Version').closest('.metric-row') as HTMLElement;
        expect(row).toHaveTextContent(`pm-mcpd 0.9.1 ${build}`);
        expect(screen.getByText('CPU').closest('.metric-row')).toHaveTextContent(cpu);
      },
    );

    it('names the release alone where the runtime sends no build', async () => {
      await show(withRuntime({ build_date: undefined }));

      const row = screen.getByText('Version').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent(/pm-mcpd 0\.9\.1$/);
    });

    it('names a model without a role by itself per role, as the terminal does', async () => {
      const figure = {
        calls_count: 2,
        tokens_total: 10,
        tokens_in: 8,
        tokens_out: 2,
        errors_count: 0,
        retries_count: 0,
      };
      await show(
        snapshotOf({
          models: [
            { id: 'claude:opus-4.5', role: 'planner', ...figure },
            { id: 'claude:haiku-4.5', ...figure },
          ],
        }),
      );

      await fireEvent.click(screen.getByRole('radio', { name: 'Per role' }));

      const table = screen.getByRole('table', { name: 'Models' });
      expect(within(table).getByText('claude:haiku-4.5')).toBeInTheDocument();
      expect(within(table).getByText('planner')).toBeInTheDocument();
      expect(within(table).queryByText('unknown')).not.toBeInTheDocument();
    });
  });

  describe('when a newer version was looked for (WC-029)', () => {
    it.each([
      ['en', 'checked today 09:00', 'newer version not checked'],
      ['de', 'geprüft heute 09:00', 'neuere Version nicht geprüft'],
    ] as const)(
      'says when it last checked where nothing newer is known (%s)',
      async (locale, checked, unchecked) => {
        useCatalogue(locale);
        const at = new Date();
        at.setHours(9, 0, 0, 0);
        await show(withRuntime({ upgrade_checked_at: at.toISOString() }));

        const row = screen.getByText('Update').closest('.metric-row') as HTMLElement;
        expect(row).toHaveTextContent(checked);
        expect(row).not.toHaveTextContent(unchecked);
      },
    );

    it('says that it did not check only where the runtime names no check', async () => {
      await show();

      const row = screen.getByText('Update').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('newer version not checked');
    });
  });

  describe('the newer version (WR2-364)', () => {
    const NEWER = {
      upgrade_available_version: '0.10.0',
      upgrade_available_date: '2026-10-16',
      upgrade_release_notes_url: '/api/v1/system/release-notes?version=0.10.0',
    };

    it('tells the newer version once, in the row Update, with its date and notes', async () => {
      await show(withRuntime(NEWER));

      expect(screen.getAllByText(/0\.10\.0 available/)).toHaveLength(1);
      const row = screen.getByText('Update').closest('.metric-row') as HTMLElement;
      expect(row).toHaveTextContent('0.10.0 available');
      expect(row).toHaveTextContent('2026-10-16');
      expect(within(row).getByRole('link', { name: /Release notes/ })).toBeInTheDocument();
      expect(screen.queryByText('0.10.0 is available.')).not.toBeInTheDocument();
    });

    it('keeps Upgrade in view, disabled with the reason, where the runtime cannot upgrade', async () => {
      await show(
        withRuntime({
          ...NEWER,
          upgrade_possible: false,
          upgrade_disabled_reason: 'PM_MCP_HOME is set',
        }),
      );

      const card = screen.getByRole('heading', { level: 2, name: 'Runtime' }).closest('section');
      const upgrade = within(card as HTMLElement).getByRole('button', { name: 'Upgrade…' });
      // Disabled with a reason: it stays reachable, so the reason can be read (Button).
      expect(upgrade).toHaveAttribute('aria-disabled', 'true');
      await fireEvent.click(upgrade);
      expect(screen.queryByTestId('upgrade-consent')).not.toBeInTheDocument();
      expect(card).toHaveTextContent(
        'This installation is not upgraded by the runtime: PM_MCP_HOME is set.',
      );
    });

    it('offers the upgrade as the one plain act of the card, not behind the menu of destructive acts', async () => {
      await show(withRuntime(NEWER));

      const upgrade = screen.getByRole('button', { name: 'Upgrade…' });
      expect(upgrade).toHaveClass('btn--primary');
      expect(upgrade).not.toHaveClass('btn--danger');
    });
  });

  describe('the steps of an upgrade (WR2-366)', () => {
    it('writes the step under way as under way, and the ones before it as done', async () => {
      await show(withRuntime({ upgrade_available_version: '0.10.0' }));

      eventHandler?.('runtime.upgrading', {
        version: '0.10.0',
        step: 'verifying',
        withdrawable: true,
      });

      const verify = await screen.findByTestId('upgrade-step-verify');
      expect(verify).toHaveTextContent('verifying');
      expect(verify).not.toHaveTextContent('verified');
      expect(screen.getByTestId('upgrade-step-fetch')).toHaveTextContent('fetched');
      expect(screen.getByTestId('upgrade-step-install')).toHaveTextContent(
        'installing beside 0.9.1',
      );
    });

    it('does so in German too', async () => {
      useCatalogue('de');
      await show(withRuntime({ upgrade_available_version: '0.10.0' }));

      eventHandler?.('runtime.upgrading', {
        version: '0.10.0',
        step: 'fetching',
        withdrawable: true,
      });

      const fetch = await screen.findByTestId('upgrade-step-fetch');
      expect(fetch).toHaveTextContent('wird geholt');
      expect(screen.getByTestId('upgrade-step-verify')).toHaveTextContent('wird geprüft');
    });
  });

  describe('a worker that waits for a usage limit (Settle first, UC-SYS-2)', () => {
    it.each([
      ['en', 'waits for the usage limit of claude, until'],
      ['de', 'wartet auf das Nutzungslimit von claude, bis'],
    ] as const)('says so with the time the limit resets (%s)', async (locale, words) => {
      useCatalogue(locale);
      const snapshot = snapshotOf();
      snapshot.workers = [
        {
          role: 'implementer',
          harness: 'claude',
          model: 'sonnet-4.5',
          state: 'idle',
          current_plan_title: null,
          usage_limit: { harness: 'claude', resets_at: '2026-10-16T18:00:00Z', text: 'resets 6pm' },
        },
      ];
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(snapshot);

      render(SystemView);

      const row = (await screen.findByText('implementer')).closest('tr') as HTMLElement;
      expect(row).toHaveTextContent(words);
      // The reset is an instant, written in the form of the language, never the harness's own words.
      expect(row).toHaveTextContent(/\d{1,2}[:.]\d{2}/);
      expect(row).not.toHaveTextContent('resets 6pm');
    });
  });

  describe('the head of the page (WR2-231)', () => {
    it('leaves room between the name of the page and the line below it', () => {
      const titles = ruleOf(stylesheetOf(VIEW), '.system-header__titles');
      expect(titles).toContain('flex-direction: column');
      expect(titles).toMatch(/gap:\s*var\(--space-2\)/);
    });
  });

  describe('the layout of the cards (WR2-365, WR2-236, WR2-027)', () => {
    const css = stylesheetOf(VIEW);

    it('takes every weight from the scale and every side from the writing direction (WC-169)', () => {
      expect(css).not.toMatch(/font-weight:\s*\d/);
      expect(css).not.toMatch(/(?:^|[\s;{])(?:min-|max-)?(?:width|height):/);
      expect(css).not.toMatch(/(?:margin|padding|border)-(?:top|right|bottom|left)/);
    });

    it('gives the labels of one card one column, so every value starts on one line', () => {
      expect(ruleOf(css, '.metrics-list')).toMatch(
        /grid-template-columns:\s*max-content minmax\(0, 1fr\)/,
      );
      expect(ruleOf(css, '.metric-row')).toMatch(/grid-template-columns:\s*subgrid/);
      expect(ruleOf(css, '.metric-row')).toMatch(/grid-column:\s*1 \/ -1/);
    });

    it('starts a row of chips on the line of the plain values', () => {
      expect(ruleOf(css, '.tags-row')).toMatch(
        /margin-inline-start:\s*calc\(-1 \* var\(--space-3\)\)/,
      );
    });

    it('sets the cards in one column below 900 px', () => {
      expect(css).toMatch(
        /@media \(max-width: 899px\)\s*\{\s*\.system-grid\s*\{\s*grid-template-columns:\s*1fr/,
      );
    });

    it('lets both tables turn their rows into blocks where the card is narrow', async () => {
      await show();

      for (const table of screen.getAllByTestId('data-table')) {
        expect(table).toHaveAttribute('data-stack');
      }
    });
  });

  describe('the disks', () => {
    const store = {
      machine_store: true,
      projects: [{ id: 'pm-mcp-clients', title: 'pm-mcp-clients' }],
      free_bytes: 40802189312,
      short: false,
      jobs_waiting: 0,
    };
    const other = {
      machine_store: false,
      projects: [
        { id: 'pm-mcp-core', title: 'pm-mcp-core' },
        { id: 'plan-marshall', title: 'plan-marshall' },
      ],
      free_bytes: 3328599654,
      short: true,
      jobs_waiting: 4,
    };

    it.each([
      [
        'en',
        'disk of pm-mcp-core, plan-marshall · 3.1 GB free · disk almost full · 4 jobs wait',
        'Clean up',
      ],
      [
        'de',
        'Festplatte von pm-mcp-core, plan-marshall · 3,1 GB frei · Festplatte fast voll · 4 Jobs warten',
        'Aufräumen',
      ],
    ] as const)(
      'has a line for each other disk and the cleanup beside a short one (%s)',
      async (locale, line, act) => {
        useCatalogue(locale);
        await show(withRuntime({ disks: [store, other] }));

        const disks = document.getElementById('disks') as HTMLElement;
        const lines = within(disks).getAllByTestId('system-disk');
        expect(lines).toHaveLength(1);
        expect(lines[0]).toHaveTextContent(line);
        expect(within(disks).getAllByRole('button')).toHaveLength(1);

        await fireEvent.click(within(lines[0]).getByRole('button', { name: act }));
        expect(get(runtimeStore).currentRoute).toBe('cleanup');
      },
    );

    it('offers no cleanup beside a disk that has space', async () => {
      await show(withRuntime({ disks: [store, { ...other, short: false, jobs_waiting: 0 }] }));

      const disks = document.getElementById('disks') as HTMLElement;
      expect(within(disks).getByTestId('system-disk')).toHaveTextContent(
        'disk of pm-mcp-core, plan-marshall · 3.1 GB free',
      );
      expect(disks).not.toHaveTextContent('almost full');
      expect(within(disks).queryByRole('button')).toBeNull();
    });

    it('says of the disk of the machine store too how many jobs wait', async () => {
      await show(withRuntime({ disks: [{ ...store, short: true, jobs_waiting: 1 }] }));

      const disks = document.getElementById('disks') as HTMLElement;
      expect(within(disks).queryByTestId('system-disk')).toBeNull();
      expect(within(disks).getByTestId('system-store-short')).toHaveTextContent(
        'disk almost full · 1 job waits',
      );
      expect(within(disks).getByRole('button', { name: 'Clean up' })).toBeVisible();
    });

    it('reads the disks again when what waits for the operator changes', async () => {
      await show(withRuntime({ disks: [store, other] }));
      expect(screen.getByTestId('system-disk')).toBeVisible();
      vi.mocked(apiClient.getSystemSnapshot).mockResolvedValue(withRuntime({ disks: [store] }));

      eventHandler?.('needs_operator.changed', {});

      await waitFor(() => expect(screen.queryByTestId('system-disk')).toBeNull());
    });

    it('scrolls to the disks once they are read when the address names them', async () => {
      const scrolled = vi.fn();
      Element.prototype.scrollIntoView = scrolled;
      window.location.hash = '#disks';
      try {
        await show(withRuntime({ disks: [store, other] }));

        await waitFor(() => expect(scrolled).toHaveBeenCalledOnce());
        expect(scrolled.mock.contexts[0]).toBe(document.getElementById('disks'));
      } finally {
        window.location.hash = '';
        Reflect.deleteProperty(Element.prototype, 'scrollIntoView');
      }
    });
  });
});
