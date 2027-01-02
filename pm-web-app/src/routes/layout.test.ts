import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { createRawSnippet, tick } from 'svelte';
import { get, type Writable } from 'svelte/store';
import { currentLocale, messagesStore } from '../lib/i18n';
import Layout from './+layout.svelte';
import AppRouter from '../lib/views/AppRouter.svelte';
import {
  apiClient,
  EVENT_STREAM_STATES,
  type NeedsOperatorPage,
  type ProcessTree,
  type ReportsPage,
  type StatusResponse,
  type EpicDecomposition,
  type EpicProcess,
  type EpicResource,
} from '../lib/api/client';
import { ClientError } from '../lib/api/errors';
import {
  runtimeStore,
  retryEventStream,
  handleRuntimeEvent,
  isRuntimeRecovering,
  retryRuntime,
  RECONNECT_INTERVAL_MS,
  stopRuntimeRecovery,
  lifecycleFieldsOf,
  openAddress,
} from '../lib/stores/runtime';
import { heldFigure, holdFigure } from '../lib/stores/heldFigure';
import { attentionStore, resetAttention } from '../lib/stores/attention';
import { makeRuntimeState } from '../lib/test/runtimeState';
import { mountDirtyForm } from '../lib/test/leaveGuard';
import { loadMessages } from '../test/catalogue-fixture';

/** A plan whose read has landed: the tab reads its title (`CC-V-04`). */
function planTree(planId: string, title: string): ProcessTree {
  return {
    plan_id: planId,
    title,
    project: { project_id: 'pm-mcp-clients' },
    epic: null,
    current_phase: 'execute',
    phase_state: 'running',
    needs_operator: false,
    instance_version: 1,
    tokens_so_far: {
      total: 0,
      input: 0,
      output: 0,
      floor: false,
      tasks_total: 0,
      tasks_measured: 0,
      none_yet: true,
      not_measured: true,
    },
    nodes: [],
    current_position_path: [],
    duration_seconds: 0,
  };
}

// The held figure is a session store fetched once; the shell only starts the fetch and the pages
// only read it, so the test sets the held URL itself.
vi.mock('../lib/stores/heldFigure', async () => {
  const { writable } = await import('svelte/store');
  return { heldFigure: writable(''), holdFigure: vi.fn() };
});

// The offline notice's act is observed without reconnecting a live stream in the shell test.
vi.mock('../lib/stores/runtime', async () => {
  const actual =
    await vi.importActual<typeof import('../lib/stores/runtime')>('../lib/stores/runtime');
  return { ...actual, retryEventStream: vi.fn() };
});

const held = heldFigure as Writable<string>;

// A failed start leaves the store retrying; no retry outlives its test.
afterEach(() => {
  stopRuntimeRecovery();
});

/** The browser of these cases was asked for its theme and language before, so nothing is asked. */
function keepBrowserChoices(): void {
  localStorage.setItem('pm_theme', 'light');
  localStorage.setItem('pm_locale', 'en');
}

const STATUS: StatusResponse = {
  status: 'ready',
  onboarded: true,
  machine: { name: 'mbp-oliver', onboarded: true },
};

/** The one list of what waits, empty: an unanswered read of it would report the runtime offline. */
const NOTHING_WAITS: NeedsOperatorPage = {
  page: 1,
  total_pages: 1,
  has_newer: false,
  has_older: false,
  total: 0,
  items: [],
};

const REPORTS: ReportsPage = { items: [], unread_count: 0, has_older: false, older_count: 0 };

/**
 * The app shell: the header is the only always-on status row, the brand opens the start page, and
 * the designer is reachable from the header.
 */
describe('the app shell', () => {
  beforeEach(() => {
    localStorage.clear();
    keepBrowserChoices();
    runtimeStore.set(
      makeRuntimeState({ isInitialized: false, isPaired: false, currentRoute: 'pair' }),
    );
    window.history.replaceState(null, '', '/reports');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue(NOTHING_WAITS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  it('keeps the machine badge as the only status row, with the mode and device count', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_url: 'http://127.0.0.1:7420',
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 2,
      onboarded: true,
    });

    render(Layout);

    await screen.findByTestId('header-machine');
    const badge = screen.getByTestId('header-machine');
    expect(badge.querySelector('.chip')).not.toBeNull();
    const description = screen.getByTestId('header-machine-connection');
    expect(description).toHaveAttribute('data-connection-mode', 'loopback');
    await waitFor(() => expect(description).toHaveTextContent('2 paired devices'));
    expect(screen.queryByTestId('connection-status-banner')).not.toBeInTheDocument();
  });

  it('opens the start page from the brand and the designer from the header', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });

    render(Layout);
    await screen.findByTestId('brand-home');

    await fireEvent.click(screen.getByTestId('brand-home'));
    // The start page is what waits: the list at `/` (needs-and-find.adoc, The Start Page).
    await waitFor(() => expect(window.location.pathname).toBe('/'));

    await fireEvent.click(screen.getByTestId('nav-designer-btn'));
    await waitFor(() => expect(window.location.pathname).toBe('/designer'));
    expect(get(runtimeStore).currentRoute).toBe('designer');
  });

  it('does not start the runtime when the shell unmounts while the catalogue loads', async () => {
    // The catalogue the load itself produces is the condition to wait on: it is set just before the
    // shell would hand over to `initRuntime`. With the `shellGone` guard the runtime never starts;
    // without it, `isInitialized` flips and the top bar asks for the connection status.
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    messagesStore.set({});
    let resolveMessages!: (messages: Record<string, string>) => void;
    const pendingMessages = new Promise<Record<string, string>>((resolve) => {
      resolveMessages = resolve;
    });
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    const getMessagesSpy = vi.spyOn(apiClient, 'getMessages').mockReturnValue(pendingMessages);
    const getConnSpy = vi.spyOn(apiClient, 'getConnectionStatus');

    const { unmount } = render(Layout);
    await waitFor(() => expect(getMessagesSpy).toHaveBeenCalled());
    unmount();

    resolveMessages(loadMessages('en'));
    await waitFor(() => expect(get(messagesStore)['web.frame.brand']).toBeDefined());
    await tick();

    expect(get(runtimeStore).isInitialized).toBe(false);
    expect(getConnSpy).not.toHaveBeenCalled();
  });

  it('gives the header actions a hover advisory that adds to their label', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });

    render(Layout);
    await screen.findByTestId('brand-home');

    const brand = screen.getByTestId('brand-home');
    expect(brand).toHaveAttribute(
      'title',
      'Open the overview or the projects, wherever you usually start',
    );
    expect(brand).not.toHaveAttribute('title', 'Start page');

    // A text button whose label says it all keeps no tooltip of its own.
    expect(screen.getByTestId('nav-projects-btn')).not.toHaveAttribute('title');
    expect(screen.getByTestId('nav-designer-btn')).not.toHaveAttribute('title');
  });

  it('shows the project mark in the linked brand beside the visible text', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });

    render(Layout);
    const brand = await screen.findByTestId('brand-home');

    expect(brand.querySelectorAll('[data-testid="brand-mark"]')).toHaveLength(1);
    expect(brand).toHaveTextContent('plan-marshall');
  });

  it('leaves the brand to the pairing page while the browser is unpaired', async () => {
    render(Layout);

    expect(await screen.findByTestId('pairing-view')).toHaveTextContent('plan-marshall');
    expect(screen.queryByTestId('top-bar')).not.toBeInTheDocument();
    expect(screen.queryByTestId('nav-rail')).not.toBeInTheDocument();
  });

  it('names the network mode in the pill title and keeps its data hook', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockRejectedValue(new Error('unavailable'));
    vi.spyOn(window, 'location', 'get').mockReturnValue({
      ...window.location,
      hostname: '192.168.1.20',
      origin: 'http://192.168.1.20:5173',
      pathname: '/reports',
    } as Location);

    render(Layout);

    const badge = await screen.findByTestId('header-machine');
    expect(badge.querySelector('.chip')).not.toBeNull();
    const description = screen.getByTestId('header-machine-connection');
    await waitFor(() => expect(description).toHaveAttribute('data-connection-mode', 'lan'));
    expect(description).toHaveTextContent(
      'This browser reaches the machine over HTTPS on the network.',
    );
  });

  it('names what the drain still runs and lets the list shrink as work ends', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isDraining: true,
        drainInfo: {
          askedBy: 'operator',
          count: 2,
          items: ['execute task of fix-relay', 'build of fix-relay'],
        },
      }),
    );

    render(Layout);

    const banner = await screen.findByTestId('draining-banner');
    expect(banner).toHaveTextContent('2 left: execute task of fix-relay, build of fix-relay');

    runtimeStore.update((state) => ({
      ...state,
      drainInfo: {
        askedBy: 'operator',
        count: 1,
        items: ['build of fix-relay'],
      },
    }));

    await waitFor(() => {
      expect(screen.getByTestId('draining-banner')).toHaveTextContent('1 left: build of fix-relay');
    });
  });

  /**
   * Draws the shell of a runtime that drains, as a browser that loads the app during a drain.
   *
   * @param drain what the status says of the drain, beside its state
   */
  async function renderDraining(drain: Partial<StatusResponse>): Promise<void> {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      ...drain,
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(makeRuntimeState({ isInitialized: false }));
    render(Layout);
    await screen.findByTestId('draining-banner');
  }

  it('keeps the acts and the refusal of a drain outside the line that is its status (WC-063)', async () => {
    await renderDraining({ drain_remaining_items: ['build of fix-relay'] });
    vi.spyOn(apiClient, 'withdrawStop').mockRejectedValue(new Error('too late'));
    const banner = screen.getByTestId('draining-banner');

    const act = within(banner).getByRole('button', { name: 'Keep it running' });
    await fireEvent.click(act);
    const refusal = await screen.findByTestId('draining-failure');

    const status = within(banner).getByRole('status');
    expect(status).toContainElement(screen.getByTestId('draining-text'));
    expect(status).not.toContainElement(act);
    expect(status).not.toContainElement(refusal);
    expect(refusal).toHaveAttribute('role', 'alert');
  });

  it.each([
    ['signal', 'by a signal'],
    ['service_manager', 'by the service manager'],
  ])(
    'offers no Keep it running for a drain asked %s, which could only be refused (WR2-028)',
    async (askedBy, sentence) => {
      await renderDraining({ drain_remaining_count: 1 });

      handleRuntimeEvent('runtime.draining', {
        asked_by: askedBy,
        withdrawable: false,
        then: 'exit',
      });

      await waitFor(() => expect(screen.getByTestId('draining-asked')).toHaveTextContent(sentence));
      const banner = screen.getByTestId('draining-banner');
      expect(within(banner).queryByRole('button', { name: 'Keep it running' })).toBeNull();
      expect(within(banner).getByRole('button', { name: 'Stop now' })).toBeInTheDocument();
    },
  );

  it('offers no Keep it running where the status says the drain cannot be withdrawn (review)', async () => {
    // A page loaded during the drain of a signal got no event: only the status says it.
    await renderDraining({ drain_remaining_count: 1, can_withdraw: false });

    const banner = screen.getByTestId('draining-banner');
    expect(within(banner).queryByRole('button', { name: 'Keep it running' })).toBeNull();
    expect(within(banner).getByRole('button', { name: 'Stop now' })).toBeInTheDocument();
  });

  it('offers no Keep it running where the event says the drain cannot be withdrawn (review)', async () => {
    await renderDraining({ drain_remaining_count: 1 });

    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: false,
      then: 'exit',
    });

    await waitFor(() => expect(screen.getByTestId('draining-asked')).toBeInTheDocument());
    expect(
      within(screen.getByTestId('draining-banner')).queryByRole('button', {
        name: 'Keep it running',
      }),
    ).toBeNull();
  });

  it('no longer says that a stop was withdrawn once a read finds the runtime draining again (review)', async () => {
    await renderDraining({ drain_remaining_count: 1 });
    handleRuntimeEvent('runtime.drain_withdrawn', {});
    await screen.findByTestId('drain-withdrawn');

    // A later drain whose event was lost with the stream, read from the status, and its end.
    runtimeStore.update((s) => ({
      ...s,
      ...lifecycleFieldsOf({ ...STATUS, lifecycle_state: 'draining' }),
    }));
    await waitFor(() => expect(screen.queryByTestId('drain-withdrawn')).toBeNull());
    runtimeStore.update((s) => ({
      ...s,
      ...lifecycleFieldsOf({ ...STATUS, lifecycle_state: 'running' }),
    }));

    await waitFor(() => expect(screen.queryByTestId('draining-banner')).toBeNull());
    expect(screen.queryByTestId('drain-withdrawn')).toBeNull();
  });

  it('offers Keep it running, under the name of the design, for a drain asked in a client (WR2-238)', async () => {
    await renderDraining({ drain_remaining_count: 1 });

    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: true,
      then: 'exit',
    });

    await waitFor(() => expect(screen.getByTestId('draining-asked')).toBeInTheDocument());
    const banner = screen.getByTestId('draining-banner');
    expect(within(banner).getByRole('button', { name: 'Keep it running' })).toBeInTheDocument();
    expect(within(banner).queryByRole('button', { name: 'Withdraw the stop' })).toBeNull();
  });

  it('names what the drain still runs once, in its line (WR2-238)', async () => {
    await renderDraining({
      drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
    });

    const banner = screen.getByTestId('draining-banner');
    expect(banner.textContent?.split('build of fix-relay')).toHaveLength(2);
    expect(screen.queryByTestId('draining-list')).toBeNull();
  });

  it('closes the confirmation of Stop now with Back, since Keep it running withdraws the stop (WR2-244)', async () => {
    await renderDraining({ drain_remaining_items: ['build of fix-relay'] });

    await fireEvent.click(
      within(screen.getByTestId('draining-banner')).getByRole('button', { name: 'Stop now' }),
    );

    const dialog = screen.getByTestId('stop-now-confirm');
    expect(within(dialog).getByRole('button', { name: 'Back' })).toBeInTheDocument();
    expect(within(dialog).queryByRole('button', { name: 'Keep it running' })).toBeNull();
  });

  it('says that the stop was withdrawn where its line stood (WR2-280)', async () => {
    await renderDraining({ drain_remaining_count: 1 });

    handleRuntimeEvent('runtime.drain_withdrawn', {});

    const note = await screen.findByTestId('drain-withdrawn');
    expect(note).toHaveTextContent('The runtime keeps running; the stop was withdrawn.');
    expect(note).toHaveAttribute('role', 'status');
    expect(screen.queryByTestId('draining-banner')).toBeNull();
  });

  it('says so too when this browser withdrew the stop, and no longer once the runtime drains again', async () => {
    await renderDraining({ drain_remaining_count: 1 });
    vi.spyOn(apiClient, 'withdrawStop').mockResolvedValue(undefined as never);

    await fireEvent.click(
      within(screen.getByTestId('draining-banner')).getByRole('button', {
        name: 'Keep it running',
      }),
    );

    expect(await screen.findByTestId('drain-withdrawn')).toBeInTheDocument();
    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: true,
      then: 'exit',
    });
    await waitFor(() => expect(screen.queryByTestId('drain-withdrawn')).toBeNull());
  });

  it.each([
    ['report', 'quietReportNotice', 'quietReportSeq'],
    ['decision', 'quietDecisionNotice', 'quietDecisionSeq'],
  ] as const)(
    'announces a second %s with the words of the first again (WC-003)',
    async (_kind, notice, seq) => {
      await renderDraining({ drain_remaining_count: 1 });
      const region = screen.getByTestId('arrival-notices');
      runtimeStore.update((state) => ({ ...state, [notice]: 'The same words', [seq]: 1 }));
      await waitFor(() => expect(region).toHaveTextContent('The same words'));
      const first = region.textContent;

      runtimeStore.update((state) => ({ ...state, [seq]: 2 }));

      await waitFor(() => expect(region.textContent).not.toBe(first));
      expect(region).toHaveTextContent('The same words');
    },
  );

  it.each([
    ['disk_short', 'There is space on the disk again; the entry left the list.'],
    ['decision', 'resolved in another client'],
  ] as const)('announces that %s left the list with its own words', async (kind, sentence) => {
    await renderDraining({ drain_remaining_count: 1 });

    attentionStore.update((state) => ({ ...state, leftNotice: kind, leftSeq: 1 }));

    await waitFor(() => expect(screen.getByTestId('arrival-notices')).toHaveTextContent(sentence));
  });

  it.each([
    ['operator', 'asked in a client'],
    ['signal', 'by a signal'],
    ['service_manager', 'by the service manager'],
  ])('says that a drain was asked by %s, beside what it still runs', async (askedBy, sentence) => {
    await renderDraining({ drain_remaining_count: 3 });
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
    });

    handleRuntimeEvent('runtime.draining', { asked_by: askedBy, withdrawable: true, then: 'exit' });

    await waitFor(() =>
      expect(screen.getByTestId('draining-text')).toHaveTextContent(
        '2 left: execute task of fix-relay, build of fix-relay',
      ),
    );
    expect(screen.queryByTestId('draining-asked')).toHaveTextContent(sentence);
  });

  it('keeps who asked when it reads the runtime again after an act without an answer', async () => {
    await renderDraining({ drain_remaining_count: 3 });
    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: true,
      then: 'exit',
    });
    vi.spyOn(apiClient, 'withdrawStop').mockRejectedValue(new Error('network_offline'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      drain_remaining_count: 1,
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Keep it running' }));

    await waitFor(() =>
      expect(screen.getByTestId('draining-text')).toHaveTextContent('1 left: running work'),
    );
    expect(screen.queryByTestId('draining-asked')).toHaveTextContent('asked in a client');
  });

  it('names nobody for a drain that only the status names, in words of its own', async () => {
    await renderDraining({ drain_remaining_count: 2 });

    expect(screen.getByTestId('draining-banner')).toHaveTextContent('2 left');
    expect(screen.getByTestId('draining-banner')).not.toHaveTextContent('the console');
    expect(screen.queryByTestId('draining-asked')).toBeNull();
  });

  it('caps the names at three and counts the rest', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['one', 'two', 'three', 'four', 'five'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isDraining: true,
        drainInfo: {
          askedBy: 'operator',
          count: 5,
          items: ['one', 'two', 'three', 'four', 'five'],
        },
      }),
    );

    render(Layout);

    expect(await screen.findByTestId('draining-more')).toHaveTextContent('+2 more');
  });

  it('asks before Stop now and clears the drain when the runtime takes it', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    const stopNow = vi
      .spyOn(apiClient, 'stopRuntime')
      .mockResolvedValue({ lifecycle_state: 'stopping' });

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');

    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    expect(screen.getByTestId('stop-now-confirm')).toHaveTextContent(
      'Withdraw what still runs (1 left) and stop now?',
    );
    expect(stopNow).not.toHaveBeenCalled();
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    expect(stopNow).toHaveBeenCalledWith('now', 'exit');

    // The accepted stop ends the drain at once, even before a lifecycle event arrives.
    await waitFor(() => {
      expect(screen.queryByTestId('draining-banner')).not.toBeInTheDocument();
      expect(get(runtimeStore).isStopped).toBe(true);
    });
    expect(get(runtimeStore)).toMatchObject({ isDraining: false, isStopped: true });
  });

  it('ends the drain without a stopped runtime when Stop now ends in a restart', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: {
          askedBy: 'operator',
          count: 1,
          items: ['build of fix-relay'],
          after: 'restart',
        },
      }),
    );
    const stopNow = vi
      .spyOn(apiClient, 'stopRuntime')
      .mockResolvedValue({ lifecycle_state: 'running' });

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    expect(within(banner).getByTestId('draining-text')).toHaveTextContent(
      'Restarting … the clients connect again by themselves.',
    );
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    expect(stopNow).toHaveBeenCalledWith('now', 'restart');

    await waitFor(() => expect(screen.queryByTestId('draining-banner')).not.toBeInTheDocument());
    expect(get(runtimeStore)).toMatchObject({ isDraining: false, isStopped: false });
  });

  it('shows the refusal of a withdraw and ignores a second click', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    let refuseWithdraw: (reason: Error) => void = () => {};
    const pending = new Promise<void>((_resolve, reject) => {
      refuseWithdraw = reject;
    });
    const withdraw = vi.spyOn(apiClient, 'withdrawStop').mockReturnValue(pending);

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Keep it running' }));
    await fireEvent.click(within(banner).getByRole('button', { name: 'Keep it running' }));
    expect(withdraw).toHaveBeenCalledOnce();

    refuseWithdraw(new Error('too late'));
    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The stop could not be withdrawn: Action failed.',
    );
  });

  it('shows the refusal of Stop now and ignores a second confirm while it runs', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    let refuseStopNow: (reason: Error) => void = () => {};
    const pending = new Promise<{ lifecycle_state: string }>((_resolve, reject) => {
      refuseStopNow = reject;
    });
    const stopNow = vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(pending);

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    const confirm = screen.getByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirm);
    await fireEvent.click(confirm);
    expect(stopNow).toHaveBeenCalledOnce();

    refuseStopNow(new Error('already stopping'));
    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The stop now could not be started: Action failed.',
    );
  });

  it('ignores a stop-now answer that a newer lifecycle event has already outdated', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    let answerStopNow: (answer: { lifecycle_state: string }) => void = () => {};
    const pending = new Promise<{ lifecycle_state: string }>((resolve) => {
      answerStopNow = resolve;
    });
    vi.spyOn(apiClient, 'stopRuntime').mockReturnValue(pending);

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    handleRuntimeEvent('runtime.stopping', { then: 'exit' });
    expect(get(runtimeStore).isStopped).toBe(true);

    answerStopNow({ lifecycle_state: 'running' });

    await waitFor(() => expect(screen.queryByTestId('confirm-dialog-confirm')).toBeNull());
    expect(get(runtimeStore).isStopped).toBe(true);
  });

  it('lets go of a hung withdrawal, saying so and re-enabling both drain acts', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    const status = vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    const withdraw = vi
      .spyOn(apiClient, 'withdrawStop')
      .mockRejectedValue(new DOMException('The operation timed out.', 'TimeoutError'));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    const withdrawAct = within(banner).getByRole('button', { name: 'Keep it running' });
    const stopAct = within(banner).getByRole('button', { name: 'Stop now' });

    await fireEvent.click(withdrawAct);

    // The client's own request limit bounds the act, so the view passes no deadline of its own.
    expect(withdraw).toHaveBeenCalledWith();
    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The withdrawal was sent but not confirmed; check the runtime state.',
    );
    await waitFor(() => {
      expect(withdrawAct).toBeEnabled();
      expect(stopAct).toBeEnabled();
    });
    // The withdrawal may have arrived: what the runtime does is read again, within its own bound.
    await waitFor(() =>
      expect(status.mock.calls.some((call) => call[0] instanceof AbortSignal)).toBe(true),
    );
  });

  it('shows the unknown withdraw notice on timeout or connection loss in en', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'withdrawStop').mockRejectedValue(
      new DOMException('The operation timed out.', 'TimeoutError'),
    );

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Keep it running' }));

    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The withdrawal was sent but not confirmed; check the runtime state.',
    );
  });

  it('shows the unknown withdraw notice on timeout or connection loss in de', async () => {
    localStorage.setItem('pm_locale', 'de');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale) =>
      loadMessages(locale ?? 'de'),
    );
    messagesStore.set(loadMessages('de'));
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'withdrawStop').mockRejectedValue(
      new DOMException('The operation timed out.', 'TimeoutError'),
    );

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Lass sie laufen' }));

    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'Die Rücknahme wurde gesendet, aber nicht bestätigt; prüfe den Zustand der Runtime.',
    );
  });

  it('shows the unknown withdraw notice when connection is offline', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'withdrawStop').mockRejectedValue(new Error('network_offline'));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Keep it running' }));

    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The withdrawal was sent but not confirmed; check the runtime state.',
    );
  });

  it('does not let a stale refresh snapshot overwrite a later successful withdraw', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    let resolveStaleStatus: (value: StatusResponse) => void = () => {};
    const staleStatusPromise = new Promise<StatusResponse>((resolve) => {
      resolveStaleStatus = resolve;
    });

    vi.spyOn(apiClient, 'getStatus').mockImplementation((signal) => {
      if (signal instanceof AbortSignal) {
        return staleStatusPromise;
      }
      return Promise.resolve({
        ...STATUS,
        lifecycle_state: 'draining',
        draining_by: 'the console',
        drain_remaining_items: ['build of fix-relay'],
      });
    });

    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );

    vi.spyOn(apiClient, 'withdrawStop')
      .mockRejectedValueOnce(new DOMException('The operation timed out.', 'TimeoutError'))
      .mockResolvedValueOnce(undefined);

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    const withdrawBtn = within(banner).getByRole('button', { name: 'Keep it running' });

    // First attempt times out -> outcomeUnknown -> starts refreshLifecycle() with staleStatusPromise
    await fireEvent.click(withdrawBtn);
    expect(await screen.findByTestId('draining-failure')).toBeInTheDocument();
    await waitFor(() => {
      expect(withdrawBtn).toBeEnabled();
    });

    // Second attempt succeeds -> should advance epoch and clear draining in store
    await fireEvent.click(withdrawBtn);
    await waitFor(() => {
      expect(get(runtimeStore).isDraining).toBe(false);
    });

    // The stale refresh read finally resolves with draining state
    resolveStaleStatus({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });

    // Allow promise microtasks to process
    await Promise.resolve();
    await Promise.resolve();

    // Assert: stale snapshot did not re-enable draining
    expect(get(runtimeStore).isDraining).toBe(false);
    expect(screen.queryByTestId('draining-banner')).not.toBeInTheDocument();
  });

  it('treats a lost stop-now response as an unknown outcome and reads the state again', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    const status = vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(new Error('network_offline'));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await screen.findByTestId('header-machine');
    // No read of the status carries a bound of its own before the act.
    expect(status.mock.calls.some((call) => call[0] instanceof AbortSignal)).toBe(false);

    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    // A response that never arrived is not a refusal: the act ends as an unknown outcome.
    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The stop now was sent but not confirmed; check the runtime state.',
    );
    // And the state is read again, within a bound of its own.
    await waitFor(() =>
      expect(status.mock.calls.some((call) => call[0] instanceof AbortSignal)).toBe(true),
    );
  });

  it('ends a stop now that timed out with the same unknown notice', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(
      new DOMException('The operation timed out.', 'TimeoutError'),
    );

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('draining-failure')).toHaveTextContent(
      'The stop now was sent but not confirmed; check the runtime state.',
    );
  });

  it('ignores a second stop-now confirm through the dialog’s busy prop while the act runs', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      draining_by: 'the console',
      drain_remaining_items: ['build of fix-relay'],
    });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    const stopNow = vi
      .spyOn(apiClient, 'stopRuntime')
      .mockReturnValue(new Promise<{ lifecycle_state: string }>(() => {}));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    const confirm = screen.getByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirm);
    expect(stopNow).toHaveBeenCalledOnce();

    // In jsdom, a dispatched click event reaches the element's handler. ConfirmDialog
    // ignores it because busy is true; the view's own handler is not reached a second time.
    confirm.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));

    // The stop is sent once: ConfirmDialog's busy prop keeps the request single while
    // the action is in flight.
    expect(stopNow).toHaveBeenCalledOnce();
  });

  it('shrinks the drain list when the runtime reports one item less', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isDraining: true,
        drainInfo: {
          askedBy: 'operator',
          count: 3,
          items: ['execute task of fix-relay', 'build of fix-relay', 'release of fix-relay'],
        },
      }),
    );

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    expect(banner).toHaveTextContent('3 left: execute task of fix-relay, build of fix-relay');

    // The runtime says that the drain moved, and its status names what is left.
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      drain_remaining_items: ['execute task of fix-relay', 'build of fix-relay'],
    });
    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: true,
      then: 'exit',
    });

    await waitFor(() => {
      expect(screen.getByTestId('draining-banner')).toHaveTextContent(
        '2 left: execute task of fix-relay, build of fix-relay',
      );
    });
  });

  it('applies what the refresh read, including the daemon’s own state key', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    // The mount's reads carry no signal; the refresh does, and it reports the stop.
    vi.spyOn(apiClient, 'getStatus').mockImplementation((signal?: AbortSignal) =>
      Promise.resolve(
        signal
          ? ({ ...STATUS, state: 'stopped' } as never)
          : ({ ...STATUS, lifecycle_state: 'draining' } as never),
      ),
    );
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(new Error('network_offline'));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    // The shell is initialized before the act: its own mount read must not land afterwards.
    await screen.findByTestId('header-machine');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(get(runtimeStore).isStopped).toBe(true));
    expect(get(runtimeStore)).toMatchObject({ isDraining: false, isStopped: true });
    expect(screen.queryByTestId('draining-banner')).not.toBeInTheDocument();
  });

  it('lets a lifecycle event that arrives during the refresh win over the older answer', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    let settleRead: (status: unknown) => void = () => {};
    const pendingRead = new Promise<never>((resolve) => {
      settleRead = resolve as (status: unknown) => void;
    });
    vi.spyOn(apiClient, 'getStatus').mockImplementation((signal?: AbortSignal) =>
      signal
        ? (pendingRead as never)
        : Promise.resolve({ ...STATUS, lifecycle_state: 'draining' } as never),
    );
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isDraining: true,
        drainInfo: { askedBy: 'operator', count: 1, items: ['build of fix-relay'] },
      }),
    );
    vi.spyOn(apiClient, 'stopRuntime').mockRejectedValue(new Error('network_offline'));

    render(Layout);
    const banner = await screen.findByTestId('draining-banner');
    await screen.findByTestId('header-machine');
    await fireEvent.click(within(banner).getByRole('button', { name: 'Stop now' }));
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await screen.findByTestId('draining-failure');

    // The runtime withdraws the drain while the refresh is in flight, then the older answer lands.
    handleRuntimeEvent('runtime.drain_withdrawn', {});
    settleRead({ ...STATUS, lifecycle_state: 'draining' });
    // Let the refresh continuation run, so a stale snapshot would already have been applied.
    await pendingRead;
    await Promise.resolve();
    expect(get(runtimeStore).isDraining).toBe(false);
  });

  it('keeps the count the runtime reports when it names no items', async () => {
    runtimeStore.set(makeRuntimeState({ isDraining: false }));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      lifecycle_state: 'draining',
      drain_remaining_items: [],
      drain_remaining_count: 2,
    });

    handleRuntimeEvent('runtime.draining', {
      asked_by: 'operator',
      withdrawable: true,
      then: 'exit',
    });

    // An empty list says nothing: the count the runtime reported beside it stands.
    await waitFor(() => expect(get(runtimeStore).drainInfo?.count).toBe(2));
  });

  it('says that the runtime is stopping, and no number, until it knows what is left', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ ...STATUS, lifecycle_state: 'draining' });
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    runtimeStore.set(makeRuntimeState({ isInitialized: false }));

    render(Layout);

    expect(await screen.findByTestId('draining-text')).toHaveTextContent(
      'The runtime is stopping; nothing new starts.',
    );
    await fireEvent.click(screen.getByRole('button', { name: 'Stop now' }));
    expect(screen.getByTestId('stop-now-confirm')).toHaveTextContent(
      'Stop the running work now; the work in progress is interrupted',
    );
  });

  it('probes the connection again after 30 seconds and reports the machine online again', async () => {
    // Only the interval is faked: promise callbacks and `waitFor` keep real time, so the probe's
    // completion and the store update it triggers are observed without clock gymnastics.
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    const originalFetch = globalThis.fetch;
    try {
      localStorage.setItem('pm_device_secret', 'pmw_valid');
      vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
      globalThis.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => ({
          loopback_url: 'http://127.0.0.1:7420',
          loopback_open: true,
          lan_enabled: false,
          paired_devices_count: 1,
          onboarded: true,
        }),
      });
      // The spy calls through: the real request runs and its success reports the machine online.
      const probe = vi.spyOn(apiClient, 'getConnectionStatus');

      render(Layout);
      await waitFor(() => expect(probe).toHaveBeenCalledTimes(1));

      // The machine was reported offline; the next heartbeat reaches it again and clears the flag
      // the requests keep, so the shell drops the unreachable page again.
      runtimeStore.update((state) => ({ ...state, isOffline: true }));
      expect(get(runtimeStore).isOffline).toBe(true);
      vi.advanceTimersByTime(30_000);

      await waitFor(() => expect(probe).toHaveBeenCalledTimes(2));
      await waitFor(() => expect(get(runtimeStore).isOffline).toBe(false));
    } finally {
      globalThis.fetch = originalFetch;
      vi.useRealTimers();
    }
  });
});

/**
 * The stream that gave up is the one connection notice: a compact `ErrorState` in the shell's
 * notices slot with `Try again`; nothing is drawn while the stream connects, reconnects or is
 * connected, and the unreachable page is not shown beside the notice.
 */
describe('the stream offline notice', () => {
  beforeEach(() => {
    vi.mocked(retryEventStream).mockClear();
    localStorage.clear();
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(
      makeRuntimeState({ isInitialized: false, isPaired: false, currentRoute: 'pair' }),
    );
    window.history.replaceState(null, '', '/reports');
    currentLocale.set('en');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  it.each(EVENT_STREAM_STATES)(
    'draws no status named live in the top bar while the stream is %s',
    async (streamState) => {
      render(Layout);
      await screen.findByTestId('top-bar');
      runtimeStore.set(makeRuntimeState({ streamState }));
      await tick();

      const topBar = screen.getByTestId('top-bar');
      expect(within(topBar).queryByRole('status')).not.toBeInTheDocument();
      expect(within(topBar).queryByText(/^Live$/)).not.toBeInTheDocument();
    },
  );

  it.each(EVENT_STREAM_STATES.filter((state) => state !== 'offline'))(
    'draws no offline notice while the stream is %s',
    async (streamState) => {
      render(Layout);
      await screen.findByTestId('top-bar');
      runtimeStore.set(makeRuntimeState({ streamState }));
      await tick();

      expect(screen.queryByTestId('error-state')).not.toBeInTheDocument();
      expect(
        screen.queryByRole('heading', { name: /^No live connection/ }),
      ).not.toBeInTheDocument();
    },
  );

  it('shows the compact ErrorState notice in the shell notices slot with Try again that retries the stream', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ streamState: 'offline' }));

    const heading = await screen.findByRole('heading', {
      level: 2,
      name: /^No live connection/,
    });
    const notice = screen.getByTestId('error-state');
    expect(notice).toHaveClass('error-state--compact');
    expect(notice).toContainElement(heading);
    expect(notice.querySelector('.error-state__mark')).not.toBeNull();
    expect(notice.querySelector('.error-state__message')).toBeNull();
    const details = notice.querySelector('details');
    expect(details).not.toBeNull();
    expect(details).not.toHaveAttribute('open');
    expect(details?.textContent).toContain(
      'The connection over which the runtime reports changes is lost. The app keeps trying by itself.',
    );
    const main = document.querySelector('main.app-body');
    expect(main).not.toBeNull();
    expect(main).not.toContainElement(notice);
    expect(notice.compareDocumentPosition(main!) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();

    let settle: () => void = () => {};
    vi.mocked(retryEventStream).mockReturnValueOnce(
      new Promise<void>((resolve) => {
        settle = resolve;
      }),
    );
    const act = within(notice).getByRole('button', { name: 'Try again' });
    await fireEvent.click(act);
    expect(retryEventStream).toHaveBeenCalledTimes(1);
    // The notice stands still while the attempt runs, and its act says that one runs.
    expect(act).toHaveAttribute('aria-busy', 'true');
    settle();
    await waitFor(() => expect(act).not.toHaveAttribute('aria-busy', 'true'));
  });

  it('gives the focus back to Try again after an attempt, and to the page once the notice is gone', async () => {
    const page = createRawSnippet(() => ({ render: () => '<h1>Reports</h1>' }));
    render(Layout, { props: { children: page } });
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ streamState: 'offline' }));
    const act = await screen.findByRole('button', { name: 'Try again' });
    let settle: () => void = () => {};
    vi.mocked(retryEventStream).mockReturnValueOnce(
      new Promise<void>((resolve) => (settle = resolve)),
    );
    act.focus();
    await fireEvent.click(act);
    // A browser takes the focus from a control that is disabled while its act runs.
    act.blur();

    settle();
    await waitFor(() => expect(act).toHaveFocus());

    runtimeStore.update((state) => ({ ...state, streamState: 'connected' }));
    await waitFor(() => expect(screen.getByRole('heading', { name: 'Reports' })).toHaveFocus());
  });

  it('owes the page no focus once the person pressed beside Try again', async () => {
    const page = createRawSnippet(() => ({ render: () => '<h1>Reports</h1>' }));
    render(Layout, { props: { children: page } });
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ streamState: 'offline' }));
    const act = await screen.findByRole('button', { name: 'Try again' });
    act.focus();
    await fireEvent.click(act);
    await waitFor(() => expect(act).not.toHaveAttribute('aria-busy', 'true'));

    await fireEvent.pointerDown(document.body);
    act.blur();
    runtimeStore.update((state) => ({ ...state, streamState: 'connected' }));
    await waitFor(() => expect(act).not.toBeInTheDocument());
    await tick();

    expect(document.body).toHaveFocus();
  });

  it('draws no offline notice beside the page of the stopped runtime', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ streamState: 'offline', isStopped: true }));

    expect(await screen.findByTestId('stopped-view')).toBeInTheDocument();
    expect(screen.queryByTestId('error-state')).not.toBeInTheDocument();
  });

  it('says in one line above the page what is gone', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    expect(screen.queryByTestId('gone-notice')).not.toBeInTheDocument();
    runtimeStore.set(makeRuntimeState({ goneNotice: 'Fix Relay no longer exists.' }));

    expect(await screen.findByTestId('gone-notice')).toHaveTextContent(
      'Fix Relay no longer exists.',
    );
  });

  it('loads the mark of a failure with the app, before a failure needs it', async () => {
    // A machine that hangs answers no further file: a mark first asked for then stays away.
    render(Layout);
    await screen.findByTestId('top-bar');

    const mark = document.querySelector('[data-icon="state.error"]');
    expect(mark).not.toBeNull();
    expect(mark?.parentElement).toHaveAttribute('aria-hidden', 'true');
  });

  it('draws no offline notice beside the unreachable page', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ streamState: 'offline', isOffline: true }));

    expect(await screen.findByTestId('unreachable-view')).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: /^No live connection/ })).not.toBeInTheDocument();
    expect(screen.queryByTestId('error-state')).not.toBeInTheDocument();
  });

  it('draws no offline notice while the runtime is unpaired (D8)', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ isPaired: false, streamState: 'offline' }));
    await tick();

    expect(screen.queryByRole('heading', { name: /^No live connection/ })).not.toBeInTheDocument();
    expect(screen.queryByTestId('error-state')).not.toBeInTheDocument();
  });

  it('draws no offline notice while the runtime is revoked (D8)', async () => {
    render(Layout);
    await screen.findByTestId('top-bar');
    runtimeStore.set(makeRuntimeState({ isPaired: true, isRevoked: true, streamState: 'offline' }));
    await tick();

    expect(screen.queryByRole('heading', { name: /^No live connection/ })).not.toBeInTheDocument();
    expect(screen.queryByTestId('error-state')).not.toBeInTheDocument();
  });
});

/**
 * The first call of a browser (entry.adoc, The First Call): right after the pairing, in the place
 * of the pairing page and before anything else opens; the frame has no way past it.
 */
describe('the first call of a browser', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    window.history.replaceState(null, '', '/reports');
    runtimeStore.set(
      makeRuntimeState({ isInitialized: false, isPaired: false, currentRoute: 'pair' }),
    );
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new Error('network_offline'));
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue(NOTHING_WAITS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  const openView = createRawSnippet(() => ({
    render: () => '<h1 data-testid="opened-view">Reports</h1>',
  }));

  it('stands before the view the address names, takes the focus, and opens the view on Save', async () => {
    render(Layout, { props: { children: openView } });

    await screen.findByTestId('first-call-view');
    const heading = screen.getByRole('heading', { name: 'Set up this browser' });
    await waitFor(() => expect(heading).toHaveFocus());
    expect(screen.queryByTestId('opened-view')).toBeNull();
    expect(screen.queryByTestId('nav-rail')).toBeNull();
    expect(screen.queryByTestId('top-bar')).toBeNull();

    await fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    const opened = await screen.findByTestId('opened-view');
    await waitFor(() => expect(opened).toHaveFocus());
    expect(screen.queryByTestId('first-call-view')).toBeNull();
    expect(window.location.pathname).toBe('/reports');
  });

  it('comes before the first step of a new machine', async () => {
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      ...STATUS,
      onboarded: false,
      machine: { name: 'mbp-oliver', onboarded: false },
    });
    render(Layout, { props: { children: openView } });

    expect(await screen.findByTestId('first-call-view')).toBeInTheDocument();
    expect(screen.queryByTestId('onboarding-view')).toBeNull();
  });

  it('waits behind the page of a runtime that is not reachable', async () => {
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('first-call-view');

    runtimeStore.update((state) => ({ ...state, isOffline: true }));

    expect(await screen.findByTestId('unreachable-view')).toBeInTheDocument();
    expect(screen.queryByTestId('first-call-view')).toBeNull();
    expect(screen.queryByTestId('opened-view')).toBeNull();
  });

  it('waits also when the runtime was not reachable from the start, and nothing opens before it', async () => {
    const status = vi.mocked(apiClient.getStatus);
    status.mockRejectedValue(new ClientError('network_offline'));
    render(Layout, { props: { children: openView } });

    expect(await screen.findByTestId('unreachable-view')).toBeInTheDocument();
    expect(screen.queryByTestId('opened-view')).toBeNull();

    status.mockResolvedValue(STATUS);
    await retryRuntime();

    expect(await screen.findByTestId('first-call-view')).toBeInTheDocument();
    expect(screen.queryByTestId('unreachable-view')).toBeNull();
    expect(screen.queryByTestId('opened-view')).toBeNull();
  });

  it('is not shown to a browser that keeps both values', async () => {
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    render(Layout, { props: { children: openView } });

    expect(await screen.findByTestId('opened-view')).toBeInTheDocument();
    expect(screen.queryByTestId('first-call-view')).toBeNull();
  });

  it('says who the browser is paired as when the pairing asked nothing, with the way to rename it', async () => {
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('opened-view');

    runtimeStore.update((state) => ({
      ...state,
      deviceLabel: 'Firefox on mbp-oliver',
      pairedNote: true,
    }));

    expect(await screen.findByText('Paired as Firefox on mbp-oliver')).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'Rename' }));

    expect(`${window.location.pathname}${window.location.search}`).toBe('/settings?tab=access');
    expect(screen.queryByText('Paired as Firefox on mbp-oliver')).toBeNull();
  });

  it('opens the paired devices as one address: a form that keeps the page keeps its address too', async () => {
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('opened-view');
    runtimeStore.update((state) => ({
      ...state,
      deviceLabel: 'Firefox on mbp-oliver',
      pairedNote: true,
    }));
    await screen.findByText('Paired as Firefox on mbp-oliver');
    const before = `${window.location.pathname}${window.location.search}`;
    const form = mountDirtyForm();
    try {
      await fireEvent.click(screen.getByRole('button', { name: 'Rename' }));

      expect(form.asked()).toBe(true);
      await form.settle(false);
      // Stay: the page and its address are as they were, and the note is still there to act on.
      expect(`${window.location.pathname}${window.location.search}`).toBe(before);
      expect(screen.getByText('Paired as Firefox on mbp-oliver')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('button', { name: 'Rename' }));
      await form.settle(true);

      expect(`${window.location.pathname}${window.location.search}`).toBe('/settings?tab=access');
      expect(get(runtimeStore).objectTab).toBe('access');
    } finally {
      form.unmount();
    }
  });

  it('writes the address of a change that came while a step of the browser was asked about', async () => {
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('opened-view');
    openAddress({ route: 'reports' });
    openAddress({ route: 'settings', tab: 'access' });
    await waitFor(() => expect(window.location.search).toBe('?tab=access'));
    const form = mountDirtyForm();
    try {
      window.history.back();
      await waitFor(() => expect(form.asked()).toBe(true));
      // The page changes by itself while the question stands, and nothing changes after it.
      runtimeStore.update((state) => ({ ...state, objectTab: 'retention' }));
      await tick();
      await form.settle(false);

      await waitFor(() =>
        expect(`${window.location.pathname}${window.location.search}`).toBe(
          '/settings?tab=retention',
        ),
      );
    } finally {
      form.unmount();
    }
  });

  it('shows the pairing page with its reason once the pairing ended', async () => {
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('first-call-view');

    runtimeStore.update((state) => ({
      ...state,
      isPaired: false,
      isRevoked: true,
      currentRoute: 'revoked',
    }));

    expect(await screen.findByTestId('revoked-reason')).toHaveTextContent(
      'Its pairing is no longer accepted.',
    );
    expect(screen.getByLabelText('Code')).toBeInTheDocument();
  });
});

/**
 * The runtime that is not reachable (entry.adoc, After Pairing): the shell shows its page with the
 * held `searching` figure over the open view, which stays mounted but hidden, so the view and its
 * unsent input are there again once the runtime is back. The listener turned off keeps its own page.
 */
describe('the runtime that is not reachable', () => {
  /** The open view the route renders, standing in for any view with input of its own. */
  const openView = createRawSnippet(() => ({
    render: () => '<input data-testid="open-view-input" aria-label="Unsent input" />',
  }));

  /**
   * Generated input: an object URL of the kind the app holds for the disconnected states.
   *
   * @returns a `blob:` URL with a random id
   */
  function generatedObjectUrl(): string {
    return `blob:http://localhost/${crypto.randomUUID()}`;
  }

  /**
   * Renders the shell of a paired, onboarded browser with the open view, and waits until it has
   * started and reached its origin.
   */
  async function renderStartedShell(): Promise<void> {
    const probe = vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('open-view-input');
    await waitFor(() => expect(probe).toHaveBeenCalled());
  }

  beforeEach(() => {
    localStorage.clear();
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    runtimeStore.set(
      makeRuntimeState({ isInitialized: false, isPaired: false, currentRoute: 'pair' }),
    );
    window.history.replaceState(null, '', '/reports');
    held.set('');
    vi.mocked(holdFigure).mockClear();
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue(NOTHING_WAITS);
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  });

  it('starts the one fetch of the held figure once the app has started and reaches its origin', async () => {
    await renderStartedShell();

    await waitFor(() => expect(holdFigure).toHaveBeenCalled());
  });

  it('shows the unreachable page with the searching figure at 180 px from the held URL', async () => {
    const objectUrl = generatedObjectUrl();
    held.set(objectUrl);
    await renderStartedShell();

    runtimeStore.update((state) => ({ ...state, isOffline: true }));

    const page = await screen.findByTestId('unreachable-view');
    const figure = within(page).getByTestId('mascot-figure');
    expect(figure).toHaveAttribute('data-pose', 'searching');
    expect(figure).toHaveAttribute('height', '180');
    expect(figure).toHaveAttribute('src', objectUrl);
    expect(within(page).getByRole('heading', { level: 1 })).toHaveTextContent(
      'plan-marshall is not reachable on this machine',
    );
  });

  it('shows the unreachable page as text alone while no figure is held', async () => {
    await renderStartedShell();

    runtimeStore.update((state) => ({ ...state, isOffline: true }));

    const page = await screen.findByTestId('unreachable-view');
    expect(within(page).queryByTestId('mascot-figure')).toBeNull();
    expect(page).toHaveTextContent(
      'Start it in a terminal: pm-operator. This page reconnects on its own.',
    );
  });

  it('keeps the listener-off page ahead of the unreachable page', async () => {
    held.set(generatedObjectUrl());
    await renderStartedShell();

    runtimeStore.update((state) => ({
      ...state,
      isOffline: true,
      isListenerClosed: true,
      currentRoute: 'listener-off',
    }));

    expect(await screen.findByTestId('listener-off-view')).toBeInTheDocument();
    expect(screen.queryByTestId('unreachable-view')).not.toBeInTheDocument();
  });

  it.each([
    ['not reachable', { isOffline: true }, { isOffline: false }],
    ['stopped', { isStopped: true }, { isStopped: false }],
  ])(
    'takes the focus while the runtime is %s and gives it back to the field that had it',
    async (_case, covering, uncovering) => {
      await renderStartedShell();
      const input = screen.getByTestId('open-view-input');
      input.focus();

      runtimeStore.update((state) => ({ ...state, ...covering }));

      await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveFocus());

      runtimeStore.update((state) => ({ ...state, ...uncovering }));

      await waitFor(() => expect(input).toHaveFocus());
    },
  );

  it('shows the same open view with its unsent input again after the runtime is back', async () => {
    await renderStartedShell();
    const input = screen.getByTestId('open-view-input') as HTMLInputElement;
    const unsent = crypto.randomUUID();
    await fireEvent.input(input, { target: { value: unsent } });

    runtimeStore.update((state) => ({ ...state, isOffline: true }));

    await screen.findByTestId('unreachable-view');
    // The view is still in the document, hidden behind the page rather than replaced by it.
    expect(screen.getByTestId('open-view')).toHaveAttribute('hidden');
    expect(screen.getByTestId('open-view-input')).toBe(input);

    runtimeStore.update((state) => ({ ...state, isOffline: false }));

    await waitFor(() => expect(screen.queryByTestId('unreachable-view')).not.toBeInTheDocument());
    expect(screen.getByTestId('open-view')).not.toHaveAttribute('hidden');
    expect(screen.getByTestId('open-view-input')).toBe(input);
    expect(input.value).toBe(unsent);
  });
});

/**
 * The runtime that was stopped (`shared/system.adoc#stopped`): one page of the frame in place of
 * the view that was open, whichever it was. The view stays mounted but hidden, as for a runtime
 * that is not reachable.
 */
describe('the runtime that is stopped', () => {
  const openView = createRawSnippet(() => ({
    render: () => '<input data-testid="open-view-input" aria-label="Unsent input" />',
  }));

  beforeEach(async () => {
    localStorage.clear();
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    window.history.replaceState(null, '', '/reports');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [], total: 0 } as never);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    runtimeStore.set(makeRuntimeState({ isInitialized: false, currentRoute: 'pair' }));
    render(Layout, { props: { children: openView } });
    await screen.findByTestId('open-view-input');
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('takes the place of the view that was open, on any page, and keeps its input', async () => {
    const input = screen.getByTestId('open-view-input') as HTMLInputElement;
    await fireEvent.input(input, { target: { value: 'half a sentence' } });

    runtimeStore.update((state) => ({ ...state, isStopped: true }));

    const page = await screen.findByTestId('stopped-view');
    // The event carries neither who nor when: the page invents neither.
    expect(within(page).getByRole('heading', { level: 1 })).toHaveTextContent(
      /^The runtime is stopped\.$/,
    );
    expect(page).toHaveTextContent('This page connects again by itself once it runs.');
    expect(page).toHaveTextContent('pm-operator runtime start');
    // One sentence is announced; the heading is read with the focus it takes.
    expect(within(page).getByRole('alert')).toHaveTextContent(/^Start it/);
    expect(within(page).getByRole('button', { name: /pm-operator runtime start/ })).toBeVisible();
    expect(screen.getByTestId('open-view')).toHaveAttribute('hidden');

    runtimeStore.update((state) => ({ ...state, isStopped: false }));
    await waitFor(() => expect(screen.queryByTestId('stopped-view')).not.toBeInTheDocument());
    expect(screen.getByTestId('open-view')).not.toHaveAttribute('hidden');
    expect(screen.getByTestId('open-view-input')).toBe(input);
    expect(input.value).toBe('half a sentence');
  });

  it('stays the one page when the stopped runtime no longer answers', async () => {
    runtimeStore.update((state) => ({ ...state, isStopped: true, isOffline: true }));

    expect(await screen.findByTestId('stopped-view')).toBeInTheDocument();
    expect(screen.queryByTestId('unreachable-view')).not.toBeInTheDocument();
  });

  it('connects again by itself once the runtime runs', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    runtimeStore.update((state) => ({ ...state, isStopped: true }));
    await screen.findByTestId('stopped-view');

    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);

    await waitFor(() => expect(screen.queryByTestId('stopped-view')).not.toBeInTheDocument());
    expect(screen.getByTestId('open-view-input')).toBeVisible();
  });
});

/** An address that is not one of the app's (`entry.adoc#unknown-address`), in the frame. */
describe('an address that leads nowhere', () => {
  beforeEach(() => {
    localStorage.clear();
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    localStorage.setItem('pm_theme', 'dark');
    localStorage.setItem('pm_locale', 'en');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getNeedsOperator').mockResolvedValue({ items: [], total: 0 } as never);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    resetAttention();
    runtimeStore.set(makeRuntimeState({ isInitialized: false, currentRoute: 'pair' }));
  });

  it('keeps the rail with no destination marked, names itself, and leaves the address', async () => {
    window.history.replaceState(null, '', '/no/such/page');

    render(Layout);

    const rail = await screen.findByTestId('nav-rail');
    expect(rail.querySelector('[aria-current]')).toBeNull();
    expect(screen.getByTestId('top-bar')).toHaveTextContent('Unknown address');
    await waitFor(() => expect(document.title).toBe('There is no such page'));
    expect(window.location.pathname).toBe('/no/such/page');
  });

  it('says that it pairs also while the code replaces a secret the runtime refused', async () => {
    localStorage.setItem('pm_device_secret', 'pmw_ended');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.mocked(apiClient.getStatus).mockRestore();
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 401 })));
    vi.spyOn(apiClient, 'pair').mockReturnValue(new Promise(() => {}));

    render(Layout);

    expect(await screen.findByText('Pairing this browser …')).toBeInTheDocument();
    expect(screen.queryByTestId('revoked-reason')).toBeNull();
    vi.unstubAllGlobals();
    window.history.replaceState(null, '', '/pair');
  });

  it('says that it pairs while the code of the address is redeemed', async () => {
    localStorage.removeItem('pm_device_secret');
    window.history.replaceState(null, '', '/pair#code=KXQB-MRTN');
    vi.spyOn(apiClient, 'pair').mockReturnValue(new Promise(() => {}));

    render(Layout);

    expect(await screen.findByText('Pairing this browser …')).toBeInTheDocument();
    expect(screen.queryByText('Initializing application…')).not.toBeInTheDocument();
    window.history.replaceState(null, '', '/pair');
  });
});

/**
 * The recovery after a failed start: the shell, not the page of the unreachable runtime, owns the
 * retry of the initialization. A successful request that clears the offline state removes that
 * page and its timer, and the retry still loads the runtime's state and opens the event stream.
 */
describe('the recovery of a failed start', () => {
  /** The open view the route renders. */
  const openView = createRawSnippet(() => ({
    render: () => '<p data-testid="open-view-content">open view</p>',
  }));

  beforeEach(() => {
    // The spies of the tests above are counted afresh, so a call is this test's own.
    vi.restoreAllMocks();
    localStorage.clear();
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    // The machine is onboarded, but this browser has not loaded that yet.
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: false,
        isPaired: false,
        isOnboarded: false,
        currentRoute: 'pair',
      }),
    );
    window.history.replaceState(null, '', '/reports');
    held.set('');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(loadMessages('en'));
    messagesStore.set(loadMessages('en'));
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('loads the runtime and opens the stream although a probe removed the unreachable page first', async () => {
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    let reachable = false;
    vi.spyOn(apiClient, 'getStatus').mockImplementation(async () => {
      if (!reachable) throw new ClientError('network_offline');
      return STATUS;
    });
    // The stream itself is retried by the offline notice; only a successful initialization opens
    // it through the store and then reads the counts, which is what this test observes.
    const subscribe = vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    const decisions = vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);

    render(Layout, { props: { children: openView } });
    await screen.findByTestId('unreachable-view');
    expect(decisions).not.toHaveBeenCalled();
    expect(get(runtimeStore).isOnboarded).toBe(false);
    expect(isRuntimeRecovering()).toBe(true);

    // The runtime comes back, and a successful request clears the offline state before the first
    // retry tick. The machine was never read, so nothing is known of its setup: the page stays
    // until it is, and no onboarding shows on a machine already onboarded.
    reachable = true;
    subscribe.mockClear();
    runtimeStore.update((state) => ({ ...state, isOffline: false }));
    await tick();
    expect(screen.getByTestId('unreachable-view')).toBeInTheDocument();
    expect(screen.queryByTestId('onboarding-view')).toBeNull();
    await vi.advanceTimersByTimeAsync(RECONNECT_INTERVAL_MS);

    await waitFor(() => expect(decisions).toHaveBeenCalled());
    expect(subscribe).toHaveBeenCalled();
    expect(get(runtimeStore).isOnboarded).toBe(true);
    // The loaded state shows the open view, not the onboarding of a machine already onboarded.
    expect(await screen.findByTestId('open-view-content')).toBeInTheDocument();
    expect(isRuntimeRecovering()).toBe(false);
  });

  it('ends the retry with the shell', async () => {
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('network_offline'));
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});

    const { unmount } = render(Layout, { props: { children: openView } });
    await screen.findByTestId('unreachable-view');
    expect(isRuntimeRecovering()).toBe(true);

    unmount();

    expect(isRuntimeRecovering()).toBe(false);
  });

  it('starts no retry for a start that fails after the shell is gone', async () => {
    let fail!: (err: Error) => void;
    const answer = new Promise<StatusResponse>((_resolve, reject) => {
      fail = reject;
    });
    // The catalogue's read of the status fails at once, so the shell goes on to its start; the
    // start's own read waits for the answer.
    const status = vi
      .spyOn(apiClient, 'getStatus')
      .mockRejectedValueOnce(new ClientError('network_offline'))
      .mockReturnValue(answer);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    // The start registers its stream handler first, so a status read after it is the start's own.
    const started = vi.spyOn(apiClient, 'setOnStreamState');

    const { unmount } = render(Layout, { props: { children: openView } });
    await waitFor(() => {
      expect(started).toHaveBeenCalled();
      const startedAt = started.mock.invocationCallOrder[0];
      expect(status.mock.invocationCallOrder.some((order) => order > startedAt)).toBe(true);
    });
    // The shell goes while its start still waits for the status.
    unmount();
    fail(new ClientError('network_offline'));

    await waitFor(() => expect(get(runtimeStore).isOffline).toBe(true));
    expect(isRuntimeRecovering()).toBe(false);
  });
});

/**
 * The browser tab names the object on screen (`CC-V-04`): a plan and an epic read their own title
 * once it has loaded, in every language, and the open-decision count keeps its prefix.
 */
describe('the tab title', () => {
  beforeEach(() => {
    keepBrowserChoices();
    localStorage.setItem('pm_device_secret', 'pmw_valid');
    document.title = '';
    resetAttention();
    vi.spyOn(apiClient, 'getProjects').mockResolvedValue({ projects: [] });
    vi.spyOn(apiClient, 'getReports').mockResolvedValue(REPORTS);
    vi.spyOn(apiClient, 'getDecisions').mockResolvedValue([]);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue(STATUS);
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_url: 'http://127.0.0.1:7420',
      loopback_open: true,
      lan_enabled: false,
      paired_devices_count: 1,
      onboarded: true,
    });
  });

  it.each(['en', 'de'] as const)(
    'names a plan and an epic by their titles in %s',
    async (locale) => {
      const catalogue = loadMessages(locale);
      vi.spyOn(apiClient, 'getMessages').mockResolvedValue(catalogue);
      messagesStore.set(catalogue);

      render(Layout);

      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'plan',
        selectedPlanId: 'drop-legacy-api',
        currentProcessTree: planTree('drop-legacy-api', 'Drop the legacy API'),
      }));
      await waitFor(() => expect(document.title).toBe('Drop the legacy API'));

      runtimeStore.update((state) => ({
        ...state,
        currentRoute: 'epic',
        selectedEpicId: 'relay-hardening',
        currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay hardening' },
      }));
      await waitFor(() => expect(document.title).toBe('Relay hardening'));
    },
  );

  it('keeps the open-decision count before the plan title', async () => {
    const catalogue = loadMessages('en');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(catalogue);
    messagesStore.set(catalogue);

    render(Layout);

    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'plan',
      selectedPlanId: 'drop-legacy-api',
      currentProcessTree: planTree('drop-legacy-api', 'Drop the legacy API'),
    }));
    attentionStore.update((state) => ({ ...state, total: 3 }));

    await waitFor(() => expect(document.title).toBe('(3) Drop the legacy API'));
  });

  it('names the epic on the decomposition route by its title', async () => {
    const catalogue = loadMessages('en');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(catalogue);
    messagesStore.set(catalogue);
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      state: 'running',
    } as EpicResource);
    vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue({
      epic_id: 'relay-hardening',
      project: 'pm-mcp-clients',
      title: 'Relay hardening',
      state: 'running',
      running_plans: [],
      staged_plans: [],
      alongside_landings: [],
      review_ready: false,
    } as EpicProcess);
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue({
      epic_id: 'relay-hardening',
      status: 'review',
      revision: 1,
      workstreams: [],
      findings: [],
    } as EpicDecomposition);

    window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
    render(Layout);
    render(AppRouter);
    await screen.findByTestId('header-machine');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'decomposition',
      selectedEpicId: 'relay-hardening',
    }));

    // The title is the runtime's epic name, the same text in every locale; the locale is covered by
    // the catalogue test, not by this data value.
    await waitFor(() => expect(document.title).toBe('Relay hardening'));
  });

  it('keeps the open-decision count before the epic title on the decomposition route', async () => {
    const catalogue = loadMessages('en');
    vi.spyOn(apiClient, 'getMessages').mockResolvedValue(catalogue);
    messagesStore.set(catalogue);
    vi.spyOn(apiClient, 'getEpicResource').mockResolvedValue({
      epic_id: 'relay-hardening',
      project_id: 'pm-mcp-clients',
      display_name: 'pm-mcp-clients',
      state: 'running',
    } as EpicResource);
    vi.spyOn(apiClient, 'getEpicProcess').mockResolvedValue({
      epic_id: 'relay-hardening',
      project: 'pm-mcp-clients',
      title: 'Relay hardening',
      state: 'running',
      running_plans: [],
      staged_plans: [],
      alongside_landings: [],
      review_ready: false,
    } as EpicProcess);
    vi.spyOn(apiClient, 'getDecomposition').mockResolvedValue({
      epic_id: 'relay-hardening',
      status: 'review',
      revision: 1,
      workstreams: [],
      findings: [],
    } as EpicDecomposition);

    window.history.replaceState({}, '', '/epics/relay-hardening/decomposition');
    render(Layout);
    render(AppRouter);
    await screen.findByTestId('header-machine');
    runtimeStore.update((state) => ({
      ...state,
      currentRoute: 'decomposition',
      selectedEpicId: 'relay-hardening',
    }));
    attentionStore.update((state) => ({ ...state, total: 3 }));

    await waitFor(() => expect(document.title).toBe('(3) Relay hardening'));
  });
});
