import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { act, cleanup, render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import SystemView from './SystemView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore, lifecycleEpochOf, lifecycleFieldsOf } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import {
  apiClient,
  type MachineSettingsRecord,
  type SystemSnapshot,
  type StatusResponse,
} from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { reloadDeferred, setReloadDeferred } from '../stores/reloadDeferred';
import { loadMessages } from '../../test/catalogue-fixture';
import { get } from 'svelte/store';

/**
 * Puts one catalogue and its language in place, as a language switch does.
 *
 * @param locale the interface locale
 * @param overrides the entries this test changes
 */
function useCatalogue(locale: 'de' | 'en', overrides: Record<string, string> = {}): void {
  currentLocale.set(locale);
  messagesStore.set({ ...loadMessages(locale), ...overrides });
}

/**
 * Opens the runtime card's act menu and answers the entry it names: a stop, a restart and an
 * upgrade live in the `ActionBar`'s overflow, behind their confirmation.
 *
 * @param name the accessible name of the entry
 * @returns the menu entry
 */
async function openRuntimeAct(name: RegExp | string): Promise<HTMLElement> {
  await fireEvent.click(screen.getByTestId('action-bar-overflow'));
  return screen.getByRole('menuitem', { name });
}

describe('SystemView component', () => {
  let eventHandler: ((event: string, data: unknown) => void) | null = null;
  const mockSnapshot: SystemSnapshot = {
    runtime: {
      version: '0.9.1',
      build_date: '2026-10-02',
      git_commit: 'a1b2c3d',
      uptime_seconds: 22320,
      started_at: 'today 08:14',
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
      lan_address: '192.168.1.20:7421',
      lan_devices_count: 2,
      relays_behind_count: 0,
      upgrade_available_version: '0.10.0',
      upgrade_possible: true,
    },
    work: {
      plans_by_state: { running: 3, waiting_for_you: 1, held: 1, paused: 2 },
      epics_by_state: { running: 1, waiting_for_you: 1 },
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
      test: { slots_used: 0, slots_total: 1, queued: 0 },
      locks_held: 3,
    },
    models: [
      {
        id: 'claude:opus-4.5',
        role: 'planner',
        calls_count: 42,
        tokens_total: 2020000,
        tokens_in: 1900000,
        tokens_out: 120000,
        errors_count: 0,
        retries_count: 1,
      },
      {
        id: 'claude:sonnet-4.5',
        role: 'implementer',
        calls_count: 118,
        tokens_total: 3610000,
        tokens_in: 3200000,
        tokens_out: 410000,
        errors_count: 0,
        retries_count: 0,
      },
      {
        id: 'codex:gpt-5',
        role: 'implementer',
        calls_count: 12,
        tokens_total: 0,
        tokens_in: 0,
        tokens_out: 0,
        errors_count: 1,
        retries_count: 0,
        tokens_unmeasured: true,
        unmeasured_calls: 12,
      },
    ],
    cleanup: {
      plans_count: 12,
      epics_count: 2,
      logs_count: 40,
      read_reports_count: 5,
      unenrolled_projects_count: 1,
      freed_bytes: 1932735283,
      kept_for_good_count: 4,
      last_sweep_at: 'today 03:00',
      next_check_at: 'tomorrow 03:00',
    },
    window: 'hour',
    project: null,
  };

  beforeEach(() => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp',
        machineName: 'mbp-oliver',
        currentRoute: 'system',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        isDraining: false,
        drainInfo: null,
        isStopped: false,
        activeStep: 1,
        unreadReportsCount: 0,
      }),
    );
    vi.restoreAllMocks();
    eventHandler = null;
    setReloadDeferred(false);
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
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((handler) => {
      eventHandler = handler;
      return () => {};
    });
  });

  afterEach(() => {
    useCatalogue('en');
  });

  it('renders the 6-part dashboard with metrics and models', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    expect(screen.getAllByText(/pm-mcpd 0\.9\.1/)[0]).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^3 running/ })).toBeInTheDocument();
    // The workers' head carries its count as a CountBadge, whose accessible name is the sentence.
    expect(screen.getByText('3 · 2 busy · 1 idle')).toBeInTheDocument();
    expect(screen.getByText('fix-relay')).toBeInTheDocument();
    expect(screen.getByText('relay-docs')).toBeInTheDocument();
    expect(screen.getByText('claude:opus-4.5')).toBeInTheDocument();
    expect(screen.getByText(/1 retry/)).toBeInTheDocument();
    expect(screen.getByText(/1 error/)).toBeInTheDocument();
  });

  it.each([
    ['retry', '1 Wiederholung'],
    ['error', '1 Fehler'],
  ])('names the model status word %s in the interface language', async (_word, text) => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    useCatalogue('de');

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    expect(screen.getByText(text)).toBeInTheDocument();
  });

  it('pluralizes the retry status word for a count above one', async () => {
    const snapshot = {
      ...mockSnapshot,
      models: [{ ...mockSnapshot.models[0], retries_count: 2, errors_count: 0 }],
    };
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(snapshot);
    useCatalogue('de');

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    expect(screen.getByText('2 Wiederholungen')).toBeInTheDocument();
  });

  it('keeps each status word in the row of its own model', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    useCatalogue('de');

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    const retryRow = screen.getByText('claude:opus-4.5').closest('tr') as HTMLElement;
    const errorRow = screen.getByText('codex:gpt-5').closest('tr') as HTMLElement;
    expect(within(retryRow).getByText('1 Wiederholung')).toBeInTheDocument();
    expect(within(errorRow).getByText('1 Fehler')).toBeInTheDocument();
  });

  it('follows a language switch with the status words of a loaded snapshot', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    useCatalogue('de');

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('1 Wiederholung')).toBeInTheDocument();
    });

    useCatalogue('en');

    await waitFor(() => {
      expect(screen.getByText('1 retry')).toBeInTheDocument();
      expect(screen.getByText('1 error')).toBeInTheDocument();
    });
  });

  it('names the model status word ok from the catalogue', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    // The word of a healthy model reads the same in both packs, so only a changed pack shows
    // that the view reads it there instead of writing it in the markup.
    useCatalogue('de', { 'system.models.ok': 'einverstanden' });

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    expect(screen.getByText('einverstanden')).toBeInTheDocument();
  });

  it('follows a language switch with the text of a failed load', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockRejectedValue(new Error('boom'));
    useCatalogue('de');

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('Die Runtime hat die Anfrage abgelehnt')).toBeInTheDocument();
    });

    useCatalogue('en');

    await waitFor(() => {
      expect(screen.getByText('The runtime refused the request')).toBeInTheDocument();
    });
  });

  it('toggles time windows and triggers data reload with window query param', async () => {
    const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByText('System')).toBeInTheDocument();
    });

    const todayBtn = screen.getByRole('radio', { name: 'Today' });
    await fireEvent.click(todayBtn);

    expect(fetchSpy).toHaveBeenCalledWith('today');
  });

  it('opens lifecycle stop modal and calls stopRuntime with drain', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    const stopSpy = vi
      .spyOn(apiClient, 'stopRuntime')
      .mockResolvedValue({ lifecycle_state: 'draining' });

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument();
    });

    await fireEvent.click(await openRuntimeAct('Stop…'));

    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(screen.getByText('When what runs is done')).toBeInTheDocument();
    // The drain is preselected: the act names that choice.
    expect(screen.getByRole('radio', { name: /^When what runs is done/ })).toBeChecked();

    const confirmBtn = screen.getByRole('button', { name: /Stop when done/i });
    await fireEvent.click(confirmBtn);

    expect(stopSpy).toHaveBeenCalledWith('drain');
  });

  it('keeps the choice the request was sent with when the radio changes while the stop runs', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    let resolveStop: (value: unknown) => void = () => {};
    const stopSpy = vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
      new Promise((resolve) => {
        resolveStop = resolve;
      }) as never,
    );

    render(SystemView);
    await waitFor(() => expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument());
    await fireEvent.click(await openRuntimeAct('Stop…'));
    await fireEvent.click(screen.getByRole('button', { name: /Stop when done/i }));

    // The operator changes the radio while the request runs: the state update must follow the
    // choice the request carried — a drain, not the "now" typed afterwards — never the one typed.
    await fireEvent.click(screen.getByRole('radio', { name: /^Now/ }));
    resolveStop({ lifecycle_state: 'draining' });

    expect(stopSpy).toHaveBeenCalledExactlyOnceWith('drain');
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(get(runtimeStore).isDraining).toBe(true);
    expect(get(runtimeStore).isStopped).toBe(false);
  });

  it('closes the lifecycle dialog on Escape and returns the focus to the act that opened it', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);
    await waitFor(() => expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument());

    const trigger = screen.getByTestId('action-bar-overflow');
    await fireEvent.click(trigger);
    const entry = screen.getByRole('menuitem', { name: 'Stop…' });
    await fireEvent.click(entry);

    expect(await screen.findByRole('dialog')).toBeInTheDocument();

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(screen.queryByText('When what runs is done')).toBeNull();
    await waitFor(() => expect(trigger).toHaveFocus());
  });

  it('ignores a second confirmation while the stop runs', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    let resolveStop: (value: unknown) => void = () => {};
    const stopSpy = vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(
      new Promise((resolve) => {
        resolveStop = resolve;
      }) as never,
    );

    render(SystemView);
    await waitFor(() => expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument());
    await fireEvent.click(await openRuntimeAct('Stop…'));

    const confirm = screen.getByRole('button', { name: /Stop when done/i });
    await fireEvent.click(confirm);
    await fireEvent.click(confirm);

    expect(stopSpy).toHaveBeenCalledTimes(1);

    resolveStop({ lifecycle_state: 'draining' });
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
  });

  it("shows the sentence of the act failure's code instead of the code", async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(new ClientError('timeout'));

    render(SystemView);

    await waitFor(() => expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument());
    await fireEvent.click(await openRuntimeAct('Stop…'));
    await fireEvent.click(screen.getByRole('button', { name: /Stop when done/i }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent(
      'Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(alert).not.toHaveTextContent(/^timeout$/);
  });

  it('shows exactly one primary act when an upgrade is offered and cleanup is due', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    const { container } = render(SystemView);

    const upgrade = await screen.findByRole('button', { name: /Upgrade/i });
    const cleanup = await screen.findByRole('button', { name: /Review/i });
    expect(upgrade).toHaveClass('btn--primary');
    // The cleanup banner is not the object shown, so its Review is secondary: one primary at most.
    expect(cleanup).toHaveClass('btn--secondary');
    expect(container.querySelectorAll('.btn--primary')).toHaveLength(1);
  });

  it('navigates to cleanup route when review button is clicked', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Review/i })).toBeInTheDocument();
    });

    const reviewBtn = screen.getByRole('button', { name: /Review/i });
    await fireEvent.click(reviewBtn);

    let route = '';
    runtimeStore.subscribe((s) => {
      route = s.currentRoute;
    })();
    expect(route).toBe('cleanup');
  });

  it('reads the figures again once the stopped runtime runs', async () => {
    runtimeStore.update((s) => ({ ...s, isStopped: true }));
    const read = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);
    await waitFor(() => expect(read).toHaveBeenCalledTimes(1));

    runtimeStore.update((s) => ({ ...s, isStopped: false }));

    await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
  });

  it('remembers the window, the grouping, and all or per project per browser', async () => {
    const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);

    await waitFor(() => expect(screen.getByText('System')).toBeInTheDocument());

    await fireEvent.click(screen.getByRole('radio', { name: 'Today' }));
    await fireEvent.click(screen.getByRole('radio', { name: 'Per role' }));
    await fireEvent.click(await screen.findByRole('radio', { name: 'Per project' }));

    const saved = JSON.parse(localStorage.getItem('pm_system_filters') ?? '{}');
    expect(saved).toEqual({
      window: 'today',
      groupBy: 'role',
      perProject: true,
    });
    // The runtime answers per project: the one project with running work is asked for.
    await waitFor(() => expect(fetchSpy).toHaveBeenLastCalledWith('today', 'pm-mcp-clients'));
  });

  it('restores the remembered filters on mount', async () => {
    localStorage.setItem(
      'pm_system_filters',
      JSON.stringify({ window: '7d', groupBy: 'role', perProject: true }),
    );
    const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);

    await waitFor(() => expect(fetchSpy).toHaveBeenCalledWith('7d', 'pm-mcp-clients'));
    expect(await screen.findByRole('radio', { name: 'Per project' })).toHaveAttribute(
      'aria-checked',
      'true',
    );
  });

  it('makes the work figures links to what they count', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);

    await waitFor(() =>
      expect(screen.getByRole('button', { name: /running plans in the overview/i })).toBeVisible(),
    );

    await fireEvent.click(screen.getByRole('button', { name: /running plans in the overview/i }));
    expect(get(runtimeStore).currentRoute).toBe('overview');

    await fireEvent.click(screen.getByRole('button', { name: /projects with running work/i }));
    expect(get(runtimeStore).currentRoute).toBe('projects');
  });

  it('shows the pre-upgrade checks and consents to the upgrade', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    const upgradeSpy = vi
      .spyOn(apiClient, 'upgradeRuntime')
      .mockResolvedValue({ status: 'started' });

    render(SystemView);

    await waitFor(() =>
      expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
    );
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);

    const dialog = await screen.findByTestId('upgrade-consent');
    expect(dialog).toHaveTextContent('Upgrade 0.9.1 to 0.10.0?');
    expect(screen.getByTestId('upgrade-check-list')).toHaveTextContent('2 workers are busy');
    expect(screen.getByTestId('upgrade-check-list')).toHaveTextContent('1 build runs');

    await fireEvent.click(screen.getByRole('button', { name: /Upgrade when done/i }));
    expect(upgradeSpy).toHaveBeenCalledWith('0.10.0', 'drain', false);
  });

  /**
   * @param kinds the kinds of the consents the machine remembers
   * @returns the machine's settings with those consents
   */
  function settingsRemembering(kinds: string[]): MachineSettingsRecord {
    return {
      revision: 3,
      aspects: [],
      consents: kinds.map((kind) => ({ kind, status: 'remembered', remember: true })),
    } as unknown as MachineSettingsRecord;
  }

  /** Opens the upgrade's confirmation and returns its remember choice. */
  async function openUpgradeChoice(): Promise<HTMLInputElement> {
    render(SystemView);
    await waitFor(() =>
      expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
    );
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
    await screen.findByTestId('upgrade-consent');
    const choice = await screen.findByTestId<HTMLInputElement>('upgrade-remember');
    expect(choice.closest('label')).toHaveTextContent(
      "Don't ask again: upgrade by itself when no work runs",
    );
    return choice;
  }

  it('offers the remember choice unchecked, and sends it with the upgrade when it is chosen', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(
      settingsRemembering(['check_updates']),
    );
    const upgradeSpy = vi
      .spyOn(apiClient, 'upgradeRuntime')
      .mockResolvedValue({ status: 'started' });

    const choice = await openUpgradeChoice();
    await waitFor(() => expect(choice).toBeEnabled());
    expect(choice).not.toBeChecked();
    expect(screen.getByTestId('upgrade-consent')).not.toHaveTextContent(
      'Needs the daily check for a newer version, which is off.',
    );
    await fireEvent.click(choice);
    await fireEvent.click(screen.getByRole('button', { name: /Upgrade when done/i }));

    expect(upgradeSpy).toHaveBeenCalledWith('0.10.0', 'drain', true);
  });

  it('says what the remember choice needs where the check for a newer version is off', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(
      settingsRemembering(['scan_harnesses']),
    );
    const upgradeSpy = vi
      .spyOn(apiClient, 'upgradeRuntime')
      .mockResolvedValue({ status: 'started' });

    const choice = await openUpgradeChoice();

    await waitFor(() => expect(choice).toBeDisabled());
    expect(choice).not.toBeChecked();
    expect(screen.getByTestId('upgrade-consent')).toHaveTextContent(
      'Needs the daily check for a newer version, which is off.',
    );
    await fireEvent.click(screen.getByRole('button', { name: /Upgrade when done/i }));
    expect(upgradeSpy).toHaveBeenCalledWith('0.10.0', 'drain', false);
  });

  it('takes the choice back when the settings say that the check for a newer version is off', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    let answer: (settings: MachineSettingsRecord) => void = () => {};
    vi.spyOn(apiClient, 'getMachineSettings').mockReturnValue(
      new Promise<MachineSettingsRecord>((resolve) => {
        answer = resolve;
      }),
    );

    const choice = await openUpgradeChoice();
    await fireEvent.click(choice);
    expect(choice).toBeChecked();
    answer(settingsRemembering([]));

    await waitFor(() => expect(choice).toBeDisabled());
    expect(choice).not.toBeChecked();
  });

  it('keeps the answer of the newest read of the settings, also when an older one arrives late', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    let answerFirst: (settings: MachineSettingsRecord) => void = () => {};
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockReturnValueOnce(
        new Promise<MachineSettingsRecord>((resolve) => {
          answerFirst = resolve;
        }),
      )
      .mockResolvedValueOnce(settingsRemembering([]));

    await openUpgradeChoice();
    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));
    await waitFor(() => expect(screen.queryByTestId('upgrade-consent')).toBeNull());
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
    const again = await screen.findByTestId('upgrade-remember');
    await waitFor(() => expect(again).toBeDisabled());
    answerFirst(settingsRemembering(['check_updates']));
    await act(async () => {
      await Promise.resolve();
    });

    expect(again).toBeDisabled();
  });

  it('starts every confirmation with the remember choice unchecked', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(
      settingsRemembering(['check_updates']),
    );

    const choice = await openUpgradeChoice();
    await waitFor(() => expect(choice).toBeEnabled());
    await fireEvent.click(choice);
    expect(choice).toBeChecked();
    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));
    await waitFor(() => expect(screen.queryByTestId('upgrade-consent')).toBeNull());
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);

    const again = await screen.findByTestId('upgrade-remember');
    expect(again).not.toBeChecked();
  });

  it('returns the focus to the mounted page heading when the consent closes on Escape', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);
    await waitFor(() =>
      expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
    );
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
    await screen.findByTestId('upgrade-consent');

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => expect(screen.queryByTestId('upgrade-consent')).toBeNull());
    // The control that opened the dialog — the panel's own Upgrade button — is unmounted with the
    // panel, so the focus goes to the page heading, which outlives the dialog.
    expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1, name: 'System' }));
    expect(document.activeElement).not.toBe(document.body);
  });

  it('returns the focus to the mounted page heading when the consent closes on Not now', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

    render(SystemView);
    await waitFor(() =>
      expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
    );
    await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
    await screen.findByTestId('upgrade-consent');

    await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));

    await waitFor(() => expect(screen.queryByTestId('upgrade-consent')).toBeNull());
    expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1, name: 'System' }));
    expect(document.activeElement).not.toBe(document.body);
  });

  it('withdraws an upgrade that waits for what runs', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    const withdrawSpy = vi.spyOn(apiClient, 'withdrawUpgrade').mockResolvedValue();
    render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    eventHandler?.('runtime.upgrading', {
      version: '0.10.0',
      step: 'verifying',
      withdrawable: true,
    });

    await waitFor(() => expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument());
    await fireEvent.click(screen.getByRole('button', { name: /Withdraw the upgrade/i }));
    expect(withdrawSpy).toHaveBeenCalled();
    expect(await screen.findByTestId('upgrade-withdrawn')).toBeInTheDocument();
    // The runtime runs as it was, so its card offers its acts again beside the notice (WC-028).
    expect(screen.getByRole('button', { name: 'Upgrade…' })).toBeEnabled();
    expect(await openRuntimeAct('Stop…')).toBeInTheDocument();
    expect(screen.getByRole('menuitem', { name: 'Restart…' })).toBeInTheDocument();
  });

  it('replaces the notice of a withdrawn upgrade with the next consent (WC-028)', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    vi.spyOn(apiClient, 'withdrawUpgrade').mockResolvedValue();
    render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());
    eventHandler?.('runtime.upgrading', {
      version: '0.10.0',
      step: 'fetching',
      withdrawable: true,
    });
    await fireEvent.click(await screen.findByRole('button', { name: 'Withdraw the upgrade' }));
    await screen.findByTestId('upgrade-withdrawn');

    await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

    expect(await screen.findByTestId('upgrade-consent')).toBeInTheDocument();
    expect(screen.queryByTestId('upgrade-withdrawn')).toBeNull();
  });

  it('shows the cause of a failed upgrade and offers to try again', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    eventHandler?.('runtime.upgrading', {
      version: '0.10.0',
      step: 'verifying',
      withdrawable: true,
    });
    eventHandler?.('runtime.upgrade_failed', {
      version: '0.10.0',
      reason: 'digest_mismatch',
      rolled_back: false,
    });

    const failed = await screen.findByTestId('upgrade-failed');
    expect(failed).toHaveTextContent('failed while verifying: digest_mismatch');
    expect(screen.getByRole('button', { name: /Try again/i })).toBeInTheDocument();
  });

  it('waits for unsent text before reloading after an upgrade', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    const field = document.createElement('textarea');
    field.value = 'a half-written answer';
    document.body.appendChild(field);

    eventHandler?.('runtime.upgraded', { from_version: '0.9.1', to_version: '0.10.0' });

    const reload = await screen.findByTestId('upgrade-reload');
    expect(reload).toHaveTextContent('0.10.0');
    expect(reload).toHaveTextContent('waits until the text');
    field.remove();
  });

  it('holds the catalogue while the reload waits for text and releases it when the text is sent', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    const field = document.createElement('textarea');
    document.body.appendChild(field);
    field.value = 'a half-written answer';
    field.dispatchEvent(new Event('input', { bubbles: true }));

    eventHandler?.('runtime.upgraded', { from_version: '0.9.1', to_version: '0.10.0' });

    await screen.findByTestId('upgrade-reload');
    expect(get(reloadDeferred)).toBe(true);

    field.value = '';
    field.dispatchEvent(new Event('input', { bubbles: true }));

    await waitFor(() => expect(get(reloadDeferred)).toBe(false));
    field.remove();
  });

  describe('text that goes without an event of its field (WC-171)', () => {
    afterEach(() => {
      vi.useRealTimers();
    });

    /** Upgrades while a field holds text the operator typed, or text code put there. */
    async function waitWithText(typed: boolean): Promise<HTMLTextAreaElement> {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      const field = document.createElement('textarea');
      document.body.appendChild(field);
      field.value = 'a half-written answer';
      if (typed) field.dispatchEvent(new Event('input', { bubbles: true }));
      vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
      eventHandler?.('runtime.upgraded', { from_version: '0.9.1', to_version: '0.10.0' });
      await tick();
      expect(get(reloadDeferred)).toBe(true);
      return field;
    }

    it.each([
      ['a send that empties its field', true, (field: HTMLTextAreaElement) => (field.value = '')],
      ['a field that leaves the page', true, (field: HTMLTextAreaElement) => field.remove()],
      ['text no event told of', false, (field: HTMLTextAreaElement) => (field.value = '')],
    ])('ends the wait of the reload after %s', async (_case, typed, clear) => {
      const field = await waitWithText(typed);
      vi.advanceTimersByTime(5000);
      expect(get(reloadDeferred)).toBe(true);

      clear(field);
      vi.advanceTimersByTime(1000);

      expect(get(reloadDeferred)).toBe(false);
      field.remove();
    });

    it('looks no longer once the view is gone', async () => {
      const field = await waitWithText(true);
      expect(vi.getTimerCount()).toBe(1);

      cleanup();

      expect(vi.getTimerCount()).toBe(0);
      field.remove();
    });
  });

  it('releases the held catalogue when the system view goes', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    const { unmount } = render(SystemView);
    await waitFor(() => expect(eventHandler).not.toBeNull());

    const field = document.createElement('textarea');
    document.body.appendChild(field);
    field.value = 'a half-written answer';
    eventHandler?.('runtime.upgraded', { from_version: '0.9.1', to_version: '0.10.0' });
    await screen.findByTestId('upgrade-reload');
    expect(get(reloadDeferred)).toBe(true);

    unmount();

    expect(get(reloadDeferred)).toBe(false);
    field.remove();
  });

  it('advances the lifecycle epoch on a successful stop so a stale status read does not overwrite the result', async () => {
    vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
    const stopSpy = vi.spyOn(apiClient, 'stopRuntime').mockResolvedValue(undefined as never);

    render(SystemView);
    await waitFor(() => expect(screen.getByTestId('action-bar-overflow')).toBeInTheDocument());

    const epochBefore = lifecycleEpochOf();
    let resolveStaleStatus: (status: StatusResponse) => void = () => {};
    const pendingStatus = new Promise<StatusResponse>((resolve) => {
      resolveStaleStatus = resolve;
    });

    const inFlightRead = (async () => {
      const status = await pendingStatus;
      if (epochBefore !== lifecycleEpochOf()) return;
      runtimeStore.update((s) => ({ ...s, ...lifecycleFieldsOf(status) }));
    })();

    await fireEvent.click(await openRuntimeAct('Stop…'));
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: /Stop when done/i }));
    expect(stopSpy).toHaveBeenCalledWith('drain');

    resolveStaleStatus({ status: 'ready', onboarded: true });
    await inFlightRead;

    expect(get(runtimeStore).isDraining).toBe(true);
  });

  describe('the acts on the runtime and the upgrade', () => {
    /** The snapshot of a runtime with no newer version known, so its bar offers Check now. */
    const currentSnapshot: SystemSnapshot = {
      ...mockSnapshot,
      runtime: { ...mockSnapshot.runtime, upgrade_available_version: undefined },
    };

    /** Renders the view and waits until the runtime's upgrade is in the given step. */
    async function renderUpgrading(step: string, withdrawable = true): Promise<void> {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await waitFor(() => expect(eventHandler).not.toBeNull());
      eventHandler?.('runtime.upgrading', {
        version: '0.10.0',
        step,
        withdrawable,
      });
      await screen.findByTestId('upgrade-steps');
    }

    it.each([
      ['not_withdrawable', 'Too late to withdraw the upgrade; the links are switched.'],
      [
        'act_not_available',
        'The upgrade could not be withdrawn: Reload the view and choose an act the state offers.',
      ],
      // A refusal without a code is no "too late": only the runtime's code says the links switched.
      ['HTTP 409', 'The upgrade could not be withdrawn: Action failed.'],
    ])('answers a withdraw refused with %s by its own sentence', async (refusal, sentence) => {
      vi.spyOn(apiClient, 'withdrawUpgrade').mockRejectedValue(new Error(refusal));
      await renderUpgrading('fetching');

      await fireEvent.click(screen.getByRole('button', { name: 'Withdraw the upgrade' }));

      expect(await screen.findByRole('alert')).toHaveTextContent(sentence);
      expect(screen.getByTestId('upgrade-steps')).toBeInTheDocument();
    });

    it.each([
      ['fetching', 'fetch'],
      ['verifying', 'verify'],
      ['unpacking', 'install'],
      ['switching', 'install'],
      ['draining', 'wait'],
    ])('shows the step %s at its place in the check list', async (step, place) => {
      await renderUpgrading(step);

      expect(screen.getByTestId(`upgrade-step-${place}`)).toHaveClass('upgrade-step--running');
    });

    it('offers no withdraw once the links are switched, and hurries a waiting upgrade', async () => {
      const upgradeSpy = vi
        .spyOn(apiClient, 'upgradeRuntime')
        .mockResolvedValue({ status: 'upgrading' });
      await renderUpgrading('draining', false);

      expect(screen.queryByRole('button', { name: 'Withdraw the upgrade' })).toBeNull();
      await fireEvent.click(screen.getByRole('button', { name: 'Upgrade now' }));

      expect(upgradeSpy).toHaveBeenCalledWith('0.10.0', 'now');
      await waitFor(() =>
        expect(screen.getByTestId('upgrade-step-stop')).toHaveClass('upgrade-step--running'),
      );
      expect(screen.getByTestId('upgrade-step-wait')).toHaveClass('upgrade-step--done');
      expect(screen.queryByRole('button', { name: 'Upgrade now' })).toBeNull();
    });

    it("shows the refusal's sentence when hurrying the upgrade fails", async () => {
      vi.spyOn(apiClient, 'upgradeRuntime').mockRejectedValue(new Error('act_not_available'));
      await renderUpgrading('draining', false);

      await fireEvent.click(screen.getByRole('button', { name: 'Upgrade now' }));

      expect(await screen.findByRole('alert')).toHaveTextContent(
        'Reload the view and choose an act the state offers.',
      );
      expect(screen.getByRole('button', { name: 'Upgrade now' })).toBeInTheDocument();
    });

    it.each([
      [
        'without a rollback',
        false,
        'digest_mismatch',
        'The upgrade to 0.10.0 failed while verifying: digest_mismatch. 0.9.1 keeps running; nothing was changed.',
      ],
      [
        'with a rollback',
        true,
        'successor_unresponsive',
        '0.10.0 did not start: successor_unresponsive. 0.9.1 was restored and runs again; running work goes on from its last committed state.',
      ],
    ])('says what a failure %s left running', async (_case, rolledBack, reason, sentence) => {
      await renderUpgrading('verifying');

      eventHandler?.('runtime.upgrade_failed', {
        version: '0.10.0',
        reason,
        rolled_back: rolledBack,
      });

      expect(await screen.findByTestId('upgrade-failed')).toHaveTextContent(sentence);
    });

    it.each([
      ['fetching', 'Die Aktualisierung auf 0.10.0 ist beim Holen fehlgeschlagen'],
      ['verifying', 'Die Aktualisierung auf 0.10.0 ist beim Prüfen fehlgeschlagen'],
      ['unpacking', 'Die Aktualisierung auf 0.10.0 ist beim Installieren fehlgeschlagen'],
    ])('names the step %s of a failure in German too', async (step, sentence) => {
      await renderUpgrading(step);
      useCatalogue('de');

      eventHandler?.('runtime.upgrade_failed', {
        version: '0.10.0',
        reason: 'fetch_failed',
        rolled_back: false,
      });

      expect(await screen.findByTestId('upgrade-failed')).toHaveTextContent(sentence);
    });

    it.each(['switching', 'draining'])(
      'claims no running release for a failure at %s that was not rolled back',
      async (step) => {
        await renderUpgrading(step, false);

        eventHandler?.('runtime.upgrade_failed', {
          version: '0.10.0',
          reason: 'switch_failed',
          rolled_back: false,
        });

        const failed = await screen.findByTestId('upgrade-failed');
        expect(failed).toHaveTextContent('The upgrade to 0.10.0 failed: switch_failed.');
        expect(failed).not.toHaveTextContent('keeps running');
      },
    );

    it.each([
      ['draining', false, 'Upgrade now'],
      ['fetching', true, 'Withdraw the upgrade'],
    ])(
      'offers nothing more at %s once the runtime stops for the upgrade',
      async (step, withdrawable, act) => {
        await renderUpgrading(step, withdrawable);
        expect(screen.getByRole('button', { name: act })).toBeInTheDocument();

        eventHandler?.('runtime.stopping', { then: 'restart' });

        await waitFor(() =>
          expect(screen.getByTestId('upgrade-step-stop')).toHaveClass('upgrade-step--running'),
        );
        expect(screen.queryByRole('button', { name: act })).toBeNull();
      },
    );

    it('takes no other stop of the runtime for a step of the upgrade', async () => {
      await renderUpgrading('fetching');

      eventHandler?.('runtime.stopping', { then: 'exit' });
      eventHandler?.('runtime.upgrading', { version: '0.10.0', withdrawable: false });

      await waitFor(() =>
        expect(screen.queryByRole('button', { name: 'Withdraw the upgrade' })).toBeNull(),
      );
      expect(screen.getByTestId('upgrade-step-fetch')).toHaveClass('upgrade-step--running');
    });

    it('names no step of a failure when it saw none, as the event carries none', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await waitFor(() => expect(eventHandler).not.toBeNull());

      eventHandler?.('runtime.upgrade_failed', {
        version: '0.10.0',
        reason: 'fetch_failed',
        rolled_back: false,
      });

      const failed = await screen.findByTestId('upgrade-failed');
      expect(failed).toHaveTextContent('The upgrade to 0.10.0 failed: fetch_failed.');
    });

    it('dismisses a failed upgrade and offers the upgrade again', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await waitFor(() => expect(eventHandler).not.toBeNull());
      eventHandler?.('runtime.upgrade_failed', {
        version: '0.10.0',
        reason: 'fetch_failed',
        rolled_back: false,
      });
      await screen.findByTestId('upgrade-failed');

      await fireEvent.click(screen.getByRole('button', { name: 'Dismiss' }));

      expect(screen.queryByTestId('upgrade-failed')).toBeNull();
      expect(screen.getByRole('button', { name: 'Upgrade…' })).toBeEnabled();
      expect(screen.getByText('0.10.0 available')).toBeInTheDocument();
    });

    it('reports a consented upgrade the runtime refuses as failed while fetching', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      const upgradeSpy = vi
        .spyOn(apiClient, 'upgradeRuntime')
        .mockRejectedValue(new Error('act_not_available'));
      render(SystemView);
      await waitFor(() =>
        expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
      );
      await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
      await screen.findByTestId('upgrade-consent');

      await fireEvent.click(screen.getByRole('radio', { name: /^Now/ }));
      await fireEvent.click(screen.getByRole('button', { name: 'Upgrade now' }));

      expect(upgradeSpy).toHaveBeenCalledWith('0.10.0', 'now', false);
      expect(await screen.findByTestId('upgrade-failed')).toHaveTextContent(
        'The upgrade to 0.10.0 failed while fetching: Reload the view and choose an act the state offers',
      );
    });

    it('claims no running release when the response to the consent is lost', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      vi.spyOn(apiClient, 'upgradeRuntime').mockRejectedValue(new ClientError('timeout'));
      render(SystemView);
      await waitFor(() =>
        expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
      );
      await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
      await screen.findByTestId('upgrade-consent');
      await fireEvent.click(screen.getByRole('radio', { name: /^Now/ }));
      await fireEvent.click(screen.getByRole('button', { name: 'Upgrade now' }));

      const failed = await screen.findByTestId('upgrade-failed');
      expect(failed).toHaveTextContent('The upgrade to 0.10.0 failed:');
      expect(failed).not.toHaveTextContent('keeps running');
    });

    it('closes the consent on Not now without sending anything', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      const upgradeSpy = vi.spyOn(apiClient, 'upgradeRuntime');
      render(SystemView);
      await waitFor(() =>
        expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
      );
      await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);
      await screen.findByTestId('upgrade-consent');

      await fireEvent.click(screen.getByRole('button', { name: 'Not now' }));

      expect(screen.queryByTestId('upgrade-consent')).toBeNull();
      expect(upgradeSpy).not.toHaveBeenCalled();
    });

    it.each([
      [0, 'No worktree has uncommitted changes'],
      [2, '2 worktrees have uncommitted changes'],
    ])('lists %s dirty worktrees among the checks before upgrading', async (count, line) => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...mockSnapshot,
        runtime: { ...mockSnapshot.runtime, dirty_worktrees: count },
      });
      render(SystemView);
      await waitFor(() =>
        expect(screen.getAllByRole('button', { name: /Upgrade/i }).length).toBeGreaterThan(0),
      );

      await fireEvent.click(screen.getAllByRole('button', { name: /Upgrade/i })[0]);

      expect(await screen.findByTestId('upgrade-check-list')).toHaveTextContent(line);
    });

    it('disables the upgrade of an installation the runtime cannot upgrade and says why', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...mockSnapshot,
        runtime: {
          ...mockSnapshot.runtime,
          upgrade_possible: false,
          upgrade_disabled_reason: 'PM_MCP_HOME is set',
        },
      });
      render(SystemView);

      expect(
        await screen.findByText(
          'This installation is not upgraded by the runtime: PM_MCP_HOME is set.',
        ),
      ).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Upgrade…' })).toHaveAttribute(
        'aria-disabled',
        'true',
      );
    });

    it.each([
      [undefined, 'Update check completed.'],
      [new Error('act_not_available'), 'Could not check for a newer version: Reload the view'],
    ])('checks for a newer version and reports the outcome (%s)', async (failure, line) => {
      const snapshotSpy = vi
        .spyOn(apiClient, 'getSystemSnapshot')
        .mockResolvedValue(currentSnapshot);
      const checkSpy = vi.spyOn(apiClient, 'checkUpgrade');
      if (failure) checkSpy.mockRejectedValue(failure);
      else checkSpy.mockResolvedValue({ current_version: '0.9.1' });
      render(SystemView);
      await screen.findByText('newer version not checked');
      const readsBefore = snapshotSpy.mock.calls.length;

      await fireEvent.click(screen.getByRole('button', { name: 'Check now' }));

      const role = failure ? 'alert' : 'status';
      await waitFor(() => expect(screen.getByRole(role)).toHaveTextContent(line));
      expect(snapshotSpy.mock.calls).toHaveLength(failure ? readsBefore : readsBefore + 1);
    });

    it('restarts now with its own note and confirmation', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(currentSnapshot);
      const stopSpy = vi
        .spyOn(apiClient, 'stopRuntime')
        .mockResolvedValue({ lifecycle_state: 'stopping' });
      render(SystemView);
      await screen.findByTestId('action-bar-overflow');
      await fireEvent.click(await openRuntimeAct('Restart…'));

      expect(screen.getByText('Every client connects again by itself.')).toBeInTheDocument();
      await fireEvent.click(screen.getByRole('radio', { name: /^Now/ }));
      await fireEvent.click(screen.getByRole('button', { name: 'Restart now' }));

      expect(stopSpy).toHaveBeenCalledWith('now', 'restart');
      await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
      expect(get(runtimeStore).isStopped).toBe(false);
    });

    it('knows the runtime as stopped after a stop now, and keeps the runtime running on Keep', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(currentSnapshot);
      const stopSpy = vi
        .spyOn(apiClient, 'stopRuntime')
        .mockResolvedValue({ lifecycle_state: 'stopped' });
      render(SystemView);

      await screen.findByTestId('action-bar-overflow');
      await fireEvent.click(await openRuntimeAct('Stop…'));
      await fireEvent.click(screen.getByRole('button', { name: 'Keep it running' }));
      expect(screen.queryByRole('dialog')).toBeNull();
      expect(stopSpy).not.toHaveBeenCalled();

      await fireEvent.click(await openRuntimeAct('Stop…'));
      await fireEvent.click(screen.getByRole('radio', { name: /^Now/ }));
      await fireEvent.click(screen.getByRole('button', { name: 'Stop now' }));

      expect(stopSpy).toHaveBeenCalledWith('now');
      await waitFor(() => expect(get(runtimeStore).isStopped).toBe(true));
    });
  });

  describe('what a screen reader is told of an upgrade (WC-167)', () => {
    /** Renders the view and hands it the events of an upgrade. */
    async function showUpgrade(...events: Array<[string, object]>): Promise<void> {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await screen.findByRole('heading', { level: 2, name: 'Runtime' });
      for (const [event, data] of events) eventHandler?.(event, data);
      await tick();
    }

    it('says the step that runs in a region that was there before it, without the acts', async () => {
      await showUpgrade();
      const region = screen.getByRole('status');
      expect(region).toHaveTextContent(/^$/);

      eventHandler?.('runtime.upgrading', {
        version: '0.10.0',
        step: 'verifying',
        withdrawable: true,
      });

      await waitFor(() => expect(region).toHaveTextContent(/^Upgrading to 0\.10\.0 · verifying$/));
      expect(screen.getByRole('status')).toBe(region);
      expect(within(region).queryByRole('button')).toBeNull();
      expect(screen.getByRole('button', { name: 'Withdraw the upgrade' })).toBeInTheDocument();
    });

    it('says why the upgrade failed, without the acts', async () => {
      await showUpgrade(['runtime.upgrade_failed', { version: '0.10.0', reason: 'fetch_failed' }]);

      const alert = screen.getByRole('alert');
      expect(alert).toHaveTextContent('The upgrade to 0.10.0 failed: fetch_failed.');
      expect(within(alert).queryByRole('button')).toBeNull();
      expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
    });

    it('says that the app loads again and what it waits for, without the act', async () => {
      const field = document.createElement('textarea');
      field.value = 'a half-written answer';
      document.body.appendChild(field);
      await showUpgrade(['runtime.upgraded', { to_version: '0.10.0' }]);

      const region = screen.getByRole('status');
      expect(region).toHaveTextContent('The runtime now runs 0.10.0');
      expect(region).toHaveTextContent('waits until the text');
      expect(within(region).queryByRole('button')).toBeNull();
      expect(screen.getByRole('button', { name: 'Load again' })).toBeInTheDocument();
      field.remove();
    });
  });

  describe('the live figures and the filters', () => {
    it.each(['system.metrics', 'runtime.draining', 'runtime.drain_withdrawn'])(
      'reads the snapshot again on %s',
      async (event) => {
        const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
        render(SystemView);
        await screen.findByText('System');
        await waitFor(() => expect(eventHandler).not.toBeNull());
        const readsBefore = fetchSpy.mock.calls.length;

        eventHandler?.(event, {});

        await waitFor(() => expect(fetchSpy.mock.calls).toHaveLength(readsBefore + 1));
      },
    );

    it('shows the work together when the project list cannot be read', async () => {
      localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({ window: 'hour', groupBy: 'model', perProject: true }),
      );
      vi.spyOn(apiClient, 'getProjectExplorer').mockRejectedValue(new ClientError('timeout'));
      const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);

      render(SystemView);

      await screen.findByRole('button', { name: /^3 running/ });
      expect(fetchSpy).toHaveBeenLastCalledWith('hour');
      // What the operator chose stays remembered for the next read that succeeds.
      expect(JSON.parse(localStorage.getItem('pm_system_filters') ?? '{}').perProject).toBe(true);
      // Without the list no project can be asked for: the work is shown together.
      expect(screen.getByRole('button', { name: /^3 running/ })).toBeInTheDocument();
    });

    it('scrolls to the disks an address names once they are there, also after a failed read', async () => {
      const own = Object.getOwnPropertyDescriptor(Element.prototype, 'scrollIntoView');
      const scrolledTo: string[] = [];
      Element.prototype.scrollIntoView = function (this: Element) {
        scrolledTo.push(this.id);
      };
      const address = window.location.href;
      window.history.replaceState(null, '', '/system#disks');
      try {
        vi.spyOn(apiClient, 'getSystemSnapshot')
          .mockRejectedValueOnce(new ClientError('timeout'))
          .mockResolvedValue(mockSnapshot);
        render(SystemView);
        const failure = await screen.findByTestId('system-error');

        await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));

        await waitFor(() => expect(scrolledTo).toEqual(['disks']));
      } finally {
        window.history.replaceState(null, '', address);
        if (own) Object.defineProperty(Element.prototype, 'scrollIntoView', own);
        else delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView;
      }
    });

    it('marks the runtime offline when the snapshot cannot reach it, and retries', async () => {
      const fetchSpy = vi
        .spyOn(apiClient, 'getSystemSnapshot')
        .mockRejectedValueOnce(new ClientError('network_offline'))
        .mockResolvedValue(mockSnapshot);
      render(SystemView);

      const failure = await screen.findByTestId('system-error');
      expect(get(runtimeStore).isOffline).toBe(true);

      await fireEvent.click(within(failure).getByRole('button', { name: 'Try again' }));

      await waitFor(() => expect(screen.queryByTestId('system-error')).toBeNull());
      expect(fetchSpy).toHaveBeenCalledTimes(2);
    });

    it('sums the models per role, keeping an unmeasured role apart', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await screen.findByText('claude:opus-4.5');

      await fireEvent.click(screen.getByRole('radio', { name: 'Per role' }));

      const modelsTable = screen.getByRole('table', { name: 'Models' });
      const implementer = within(modelsTable).getByText('implementer').closest('tr');
      expect(implementer).not.toBeNull();
      // 118 + 12 calls; the unmeasured gpt-5 calls do not hide the measured tokens of sonnet.
      expect(within(implementer as HTMLElement).getByText('130')).toBeInTheDocument();
      expect(implementer).toHaveTextContent('1 error');
      expect(within(modelsTable).getByText('planner')).toBeInTheDocument();
    });

    it('says when nothing runs, no worker is active, and no model was called', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...mockSnapshot,
        work: { ...mockSnapshot.work, plans_by_state: {}, epics_by_state: {} },
        workers: [],
        models: [],
      });
      render(SystemView);

      expect(await screen.findAllByText('none running')).toHaveLength(2);
      expect(screen.getByText('No active workers.')).toBeInTheDocument();
      expect(screen.getByText('No model calls in this window.')).toBeInTheDocument();
    });

    it.each([
      ['Last hour', 'hour'],
      ['Today', 'today'],
      ['7 days', '7d'],
    ])('reads the window %s and names it above the models', async (label, wire) => {
      localStorage.setItem(
        'pm_system_filters',
        JSON.stringify({
          window: wire === 'hour' ? 'today' : 'hour',
          groupBy: 'model',
        }),
      );
      const fetchSpy = vi
        .spyOn(apiClient, 'getSystemSnapshot')
        .mockImplementation(async (window = 'hour') => ({ ...mockSnapshot, window }));
      render(SystemView);
      const group = await screen.findByRole('radiogroup', { name: /window/i });

      await fireEvent.click(within(group).getByRole('radio', { name: label }));

      expect(fetchSpy).toHaveBeenLastCalledWith(wire);
      const heading = screen.getByRole('heading', { name: 'Models' }).parentElement;
      await waitFor(() => expect(heading).toHaveTextContent(label));
      expect(heading).not.toHaveTextContent(/\b7d\b/);
    });

    it('reads the snapshot again on Refresh and switches the models back per model', async () => {
      const fetchSpy = vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);
      await screen.findByText('claude:opus-4.5');

      await fireEvent.click(screen.getByRole('button', { name: 'Refresh system view' }));
      await waitFor(() => expect(fetchSpy).toHaveBeenCalledTimes(2));

      await fireEvent.click(screen.getByRole('radio', { name: 'Per role' }));
      expect(screen.queryByText('claude:opus-4.5')).toBeNull();
      await fireEvent.click(screen.getByRole('radio', { name: 'Per model' }));
      expect(screen.getByText('claude:opus-4.5')).toBeInTheDocument();
      // The workers' table and the models' table both head their column Model again.
      expect(screen.getAllByRole('columnheader', { name: 'Model' })).toHaveLength(2);
    });

    it('shows the release notes of a newer version as text with an inert link', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...mockSnapshot,
        runtime: {
          ...mockSnapshot.runtime,
          upgrade_release_notes_summary: '<b>faster relay</b>',
          upgrade_release_notes_url: '/api/v1/system/release-notes?version=0.10.0',
        },
      });
      render(SystemView);

      expect(await screen.findByText('<b>faster relay</b>')).toBeInTheDocument();
      const links = screen.getAllByRole('link', { name: /Release notes/ });
      // The newer version is told once, in the row Update (WR2-364).
      expect(links).toHaveLength(1);
      for (const link of links) {
        // The runtime serves the notes at a path of the app; the link resolves it against the
        // origin and keeps the new tab the view has always opened it in.
        expect(link.getAttribute('href')).toMatch(
          /\/api\/v1\/system\/release-notes\?version=0\.10\.0$/,
        );
        expect(link).toHaveAttribute('target', '_blank');
        expect(link).toHaveAttribute('rel', 'noopener noreferrer');
      }
    });

    it('opens the consent from the act of the runtime card', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);

      await fireEvent.click(await screen.findByRole('button', { name: 'Upgrade…' }));

      expect(await screen.findByTestId('upgrade-consent')).toHaveTextContent(
        'Upgrade 0.9.1 to 0.10.0?',
      );
    });

    it('shows a figure the runtime did not measure as not available, never as zero', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue({
        ...mockSnapshot,
        runtime: {
          version: '0.9.1',
          cpu_percent: null,
          cpu_measured: false,
          socket_listener: true,
          loopback_address: null,
          lan_address: null,
          upgrade_possible: false,
        },
        work: { ...mockSnapshot.work, recovering_projects: ['pm-mcp-core'] },
      });
      render(SystemView);

      const memory = await screen.findByText(/^memory /);
      expect(memory).toHaveTextContent(
        'memory not available in use of not available · not available resident',
      );
      expect(screen.getByText(/^machine store /)).toHaveTextContent(
        'machine store not available · not available free on its disk · measured not available',
      );
      expect(screen.queryByText(/0 B/)).toBeNull();
      expect(screen.getByText('not measured on this platform')).toBeInTheDocument();
      expect(screen.getByText(/loopback off/)).toHaveTextContent('network off');
      expect(screen.getByText('newer version not checked')).toBeInTheDocument();
      expect(screen.getByText(/recovering: pm-mcp-core/)).toBeInTheDocument();
    });

    it('opens the overview on the epics an epic figure counts', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      render(SystemView);

      await fireEvent.click(
        await screen.findByRole('button', { name: /running epics in the overview/i }),
      );

      expect(get(runtimeStore)).toMatchObject({ currentRoute: 'overview', overviewFocus: 'epics' });
    });
  });

  describe('the page head and the key-value layout (D5)', () => {
    it('draws one head element with its title, subtitle and controls', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      const { container } = render(SystemView);
      await waitFor(() => expect(screen.getByText('System')).toBeInTheDocument());

      const heads = container.querySelectorAll('.dashboard-page__head');
      expect(heads).toHaveLength(1);
      expect(heads[0].querySelectorAll('h1')).toHaveLength(1);
      expect(heads[0]).toHaveTextContent('pm-mcpd 0.9.1');
      expect(heads[0].querySelector('[data-testid="dashboard-page-controls"]')).not.toBeNull();
    });

    it('spaces the head title and its subtitle through the component style', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'SystemView.svelte'));
      const rule = ruleOf(sheet, '.system-header__titles');
      expect(rule).toContain('display: flex');
      expect(rule).toContain('flex-direction: column');
      expect(rule).toMatch(/gap:\s*var\(--space-\d\)/);
    });

    it('draws one key-value layout per card with one row layout', async () => {
      vi.spyOn(apiClient, 'getSystemSnapshot').mockResolvedValue(mockSnapshot);
      const { container } = render(SystemView);
      await waitFor(() => expect(screen.getByText('System')).toBeInTheDocument());

      const cards = Array.from(container.querySelectorAll('.system-grid .card'));
      const withFigures = cards.filter((card) => card.querySelector('.metric-row') !== null);
      expect(withFigures.length).toBeGreaterThanOrEqual(3);
      for (const card of withFigures) {
        const lists = card.querySelectorAll('.metrics-list');
        expect(lists).toHaveLength(1);
        for (const row of Array.from(lists[0].children)) {
          expect(row).toHaveClass('metric-row');
          expect(row).toHaveClass('list-row');
          expect(row.children).toHaveLength(2);
        }
      }
    });

    it('sets the metric row as one two-column grid and stretches the models table to its card', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'SystemView.svelte'));
      const row = ruleOf(sheet, '.metric-row');
      expect(row).toContain('display: grid');
      expect(row).toMatch(/grid-template-columns:\s*subgrid/);
      expect(ruleOf(sheet, '.models-card :global(.data-table)')).toMatch(
        /max-inline-size:\s*none;/,
      );
    });

    it('draws the cleanup line and the update boxes without the brand colour', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'SystemView.svelte'));
      for (const selector of [
        '.cleanup-line',
        '.cleanup-line__label',
        '.update-value',
        '.upgrade-panel',
      ]) {
        expect(ruleOf(sheet, selector), selector).not.toContain('--color-brand');
      }
    });
  });
});
