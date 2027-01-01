import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor, within, cleanup } from '@testing-library/svelte';
import SettingsView from './SettingsView.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore, navigateTo } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/** The machine settings a test reads back: every aspect, the consents, the tokens, the durations. */
const settings: MachineSettingsRecord = {
  revision: 4,
  aspects: [
    { aspect: 'language', step: 1, summary: 'Deutsch, models English', current: 'de' },
    { aspect: 'harness', step: 2, summary: 'Claude Code 2.4.1 (default)', current: 'claude' },
    { aspect: 'catalogue', step: 3, summary: '3 models on 2 harnesses', current: '3' },
    { aspect: 'roles', step: 4, summary: '31 roles', current: '31' },
    { aspect: 'store', step: 5, summary: 'macOS Keychain', current: 'os' },
    { aspect: 'providers', step: 6, summary: 'GitHub (gh)', current: 'github' },
    { aspect: 'defaults', step: 7, summary: 'Pull Request · Test first', current: 'landing' },
  ],
  language_interface: 'de',
  language_model: 'en',
  documents_mode: 'ask',
  cleanup_durations: {
    plans_after_days: 30,
    epics_after_days: 30,
    logs_after_days: 30,
    reports_after_days: 30,
    unenrolled_after_days: 30,
    remind_after_days: 3,
  },
  plan_defaults: {
    landing: 'landing.pull-request',
    method: 'method.test-first',
    asking: 'ask.key-points',
  },
  consents: [
    {
      consent_id: 'con-scan_harnesses',
      kind: 'scan_harnesses',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-12T09:00:00Z',
      channel: 'terminal',
    },
    {
      consent_id: 'con-probe_harness_login',
      kind: 'probe_harness_login',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-12T09:10:00Z',
      channel: 'Firefox on mbp-oliver',
    },
  ],
  credentials: [
    {
      key: 'github',
      provider: 'GitHub',
      kind: 'fine-grained',
      expires_in_days: 9,
      expired: false,
    },
    {
      key: 'sonar',
      provider: 'SonarCloud',
      kind: 'user token',
      expired: true,
      held_plan: 'fix-relay',
    },
  ],
};

/**
 * @param id the device id
 * @returns the row the device draws its acts in
 */
function deviceRow(id: string): HTMLElement {
  return screen.getByTestId(`device-row-${id}`);
}

/**
 * @param name the visible label of the tab
 */
async function openTab(name: string): Promise<void> {
  await fireEvent.click(screen.getByRole('tab', { name }));
}

/**
 * Lets every microtask a read's chain needs run: the promise reactions of `Promise.all`, the
 * component's continuation, and Svelte's own flush.
 */
async function settleMicrotasks(): Promise<void> {
  for (let step = 0; step < 6; step += 1) {
    await Promise.resolve();
  }
  await tick();
}

/**
 * Runs a test body in a browser that reached the machine over the network listener.
 *
 * @param body what the test does while the page is served from a host of the network
 */
async function onTheNetwork(body: () => Promise<void>): Promise<void> {
  const originalLocation = window.location;
  Object.defineProperty(window, 'location', {
    writable: true,
    value: { ...originalLocation, hostname: 'mbp-oliver.local' },
  });
  try {
    await body();
  } finally {
    Object.defineProperty(window, 'location', { writable: true, value: originalLocation });
  }
}

/**
 * Runs a test body with the German catalogue, and leaves the English one behind.
 *
 * @param body what the test does in German
 */
async function inGerman(body: () => Promise<void>): Promise<void> {
  currentLocale.set('de');
  messagesStore.set(loadMessages('de'));
  try {
    await body();
  } finally {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  }
}

/** The figures a runtime serves beside each aspect's sentence, which the page writes its words from. */
const settingsWithValues: MachineSettingsRecord = {
  ...settings,
  aspects: [
    { aspect: 'language', step: 1, summary: 'Deutsch, models English', current: 'de' },
    {
      aspect: 'harness',
      step: 3,
      summary: 'Claude Code 2.4.1 (default), OpenCode 1.9.0',
      current: 'claude',
      values: {
        harnesses: [
          { name: 'Claude Code', version: '2.4.1', default: true },
          { name: 'OpenCode', version: '1.9.0', default: false },
        ],
      },
    },
    {
      aspect: 'catalogue',
      step: 4,
      summary: '4 models on 2 harnesses',
      current: '4',
      values: { model_count: 4, harness_count: 2 },
    },
    { aspect: 'roles', step: 5, summary: '31 roles', current: '31', values: { role_count: 31 } },
    {
      aspect: 'store',
      step: 6,
      summary: 'macOS Keychain',
      current: 'os',
      values: { store_name: 'macOS Keychain' },
    },
    {
      aspect: 'providers',
      step: 7,
      summary: 'GitHub (gh); SonarCloud not available',
      current: 'github',
      values: {
        providers: [
          { provider: 'github', name: 'GitHub', variant: 'gh', available: true },
          { provider: 'sonar', name: 'SonarCloud', available: false },
        ],
      },
    },
    { aspect: 'defaults', step: 8, summary: 'Pull Request · Test first', current: 'landing' },
  ],
};

describe('SettingsView component', () => {
  const mockDevices = [
    {
      device_id: 'dev-1',
      label: 'Firefox on mbp-oliver',
      paired_from: 'loopback',
      created_at: '2026-05-12T10:00:00Z',
      last_used_at: '2026-10-16T14:02:00Z',
    },
    {
      device_id: 'dev-2',
      label: 'Safari on iPad',
      paired_from: 'network',
      created_at: '2026-05-20T10:00:00Z',
      last_used_at: '2026-10-13T10:00:00Z',
    },
  ];

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');

    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'settings',
        objectTab: 'access',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );

    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue(mockDevices);
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      status: 'ready',
      web: { enabled: true, lan: true, port: 7420 },
    });
  });

  it('renders paired devices list with this browser badge and network listener status', async () => {
    render(SettingsView);

    await waitFor(() => {
      expect(screen.getByText('Firefox on mbp-oliver')).toBeInTheDocument();
      expect(screen.getByText('Safari on iPad')).toBeInTheDocument();
    });

    expect(screen.getByTestId('this-browser-badge')).toHaveTextContent('this one');
    expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.');
    expect(screen.getByTestId('devices-section-acts')).toBeInTheDocument();
  });

  it('keeps a future last-used instant on the age wording, never the clock key', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 20, 9, 0, 0));
    try {
      vi.spyOn(apiClient, 'getDevices').mockResolvedValue([
        {
          ...mockDevices[0],
          last_used_at: new Date(2026, 9, 20, 10, 30, 0).toISOString(),
        },
      ]);
      render(SettingsView);

      await waitFor(() => expect(screen.getByText('Firefox on mbp-oliver')).toBeInTheDocument());
      const row = deviceRow('dev-1');
      expect(row).toHaveTextContent('last used');
      expect(row).not.toHaveTextContent('last used at');
    } finally {
      vi.useRealTimers();
    }
  });

  it('draws the access marker as the neutral marker, never a brand pill', async () => {
    render(SettingsView);

    const badge = await screen.findByTestId('this-browser-badge');
    expect(badge.querySelector('.marker')).not.toBeNull();
    const settingsSheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
    expect(settingsSheet).not.toMatch(/\.badge-current[^{]*\{/);
    expect(ruleOf(settingsSheet, '.this-one-marker')).not.toContain('--color-brand');
    const markerSheet = stylesheetOf(path.resolve(__dirname, '../components/Marker.svelte'));
    expect(markerSheet).toContain('var(--color-text-secondary)');
    expect(markerSheet).not.toContain('--color-brand');
  });

  it('allows renaming a device inline and saves the new label', async () => {
    const renameSpy = vi.spyOn(apiClient, 'renameDevice').mockResolvedValue({
      ...mockDevices[1],
      label: 'iPad Oliver',
    });

    render(SettingsView);

    await waitFor(() => {
      expect(within(deviceRow('dev-2')).getByTestId('action-rename')).toBeInTheDocument();
    });

    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-rename'));

    const input = screen.getByTestId('rename-input-dev-2');
    expect(input).toBeInTheDocument();

    await fireEvent.input(input, { target: { value: 'iPad Oliver' } });
    await fireEvent.click(screen.getByTestId('save-rename-dev-2'));

    expect(renameSpy).toHaveBeenCalledWith('dev-2', 'iPad Oliver');
    await waitFor(() => {
      expect(screen.getByText('iPad Oliver')).toBeInTheDocument();
    });
  });

  it('shows confirmation modal when revoking another device and removes it', async () => {
    const revokeSpy = vi.spyOn(apiClient, 'revokeDevice').mockResolvedValue();

    render(SettingsView);

    await waitFor(() => {
      expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')).toBeInTheDocument();
    });

    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));

    // The confirmation names the consequence, in the danger colour
    expect(await screen.findByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.getByText(/Revoke Safari on iPad\?/i)).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(revokeSpy).toHaveBeenCalledWith('dev-2');
    await waitFor(() => {
      expect(screen.queryByText('Safari on iPad')).not.toBeInTheDocument();
    });
  });

  it('says who revoked this browser and when, until the runtime reports it itself', async () => {
    vi.spyOn(apiClient, 'getDeviceId').mockReturnValue('dev-1');
    vi.spyOn(apiClient, 'revokeDevice').mockResolvedValue();
    const before = Date.now();
    render(SettingsView);

    const row = await screen.findByTestId('device-row-dev-1');
    await fireEvent.click(await within(row).findByTestId('action-bar-overflow'));
    await fireEvent.click(await within(row).findByTestId('action-revoke'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(get(runtimeStore).isRevoked).toBe(true));
    const { revokedInfo, revokedInfoAssumed } = get(runtimeStore);
    expect(revokedInfo).toMatchObject({
      reason: 'device_revoked',
      channel: 'web',
      device: 'Firefox on mbp-oliver',
    });
    expect(Date.parse(revokedInfo?.revoked_at ?? '')).toBeGreaterThanOrEqual(before);
    expect(revokedInfoAssumed).toBe(true);
  });

  it('holds the revoke confirmation open and ignores a second confirm while it runs', async () => {
    let settle: () => void = () => {};
    const pending = new Promise<void>((resolve) => {
      settle = resolve;
    });
    const revokeSpy = vi.spyOn(apiClient, 'revokeDevice').mockReturnValue(pending);

    render(SettingsView);

    await waitFor(() => {
      expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')).toBeInTheDocument();
    });
    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));

    const confirm = await screen.findByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirm);
    expect(revokeSpy).toHaveBeenCalledOnce();

    await fireEvent.click(confirm);
    expect(revokeSpy).toHaveBeenCalledOnce();
    expect(screen.getByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('confirm-dialog-cancel')).toBeDisabled();

    await fireEvent.keyDown(window, { key: 'Escape' });
    expect(screen.getByTestId('confirm-dialog')).toBeInTheDocument();

    settle();
    await waitFor(() => expect(screen.queryByTestId('confirm-dialog')).not.toBeInTheDocument());
  });

  it('ignores a second confirm through the dialog’s busy prop while revoke runs', async () => {
    // Arrange: the revoke runs, so the confirm button is disabled while the guard is what refuses.
    let settle: () => void = () => {};
    const pending = new Promise<void>((resolve) => {
      settle = resolve;
    });
    const revokeSpy = vi.spyOn(apiClient, 'revokeDevice').mockReturnValue(pending);

    render(SettingsView);
    await waitFor(() => {
      expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')).toBeInTheDocument();
    });
    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));

    const confirm = await screen.findByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirm);
    expect(revokeSpy).toHaveBeenCalledOnce();

    // In jsdom, a dispatched click event reaches the element's handler. ConfirmDialog
    // ignores it because busy is true; the view's own handler is not reached a second time.
    confirm.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));

    // The revoke is sent once: ConfirmDialog's busy prop keeps the request single while
    // revoke is in flight.
    expect(revokeSpy).toHaveBeenCalledOnce();
    settle();
  });

  it('asks for the typed name before revoking all other devices', async () => {
    const revokeOthersSpy = vi.spyOn(apiClient, 'revokeOtherDevices').mockResolvedValue();

    render(SettingsView);

    await waitFor(() => {
      expect(screen.getByTestId('devices-section-acts')).toBeInTheDocument();
    });
    // The list is read again after the revocation: the runtime then holds this device alone.
    const listed = await apiClient.getDevices();
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue(
      listed.filter((device) => device.label === 'Firefox on mbp-oliver'),
    );

    await fireEvent.click(
      within(screen.getByTestId('devices-section-acts')).getByTestId('action-bar-overflow'),
    );
    await fireEvent.click(
      await within(screen.getByTestId('devices-section-acts')).findByTestId('action-revoke_others'),
    );

    expect(await screen.findByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.getByText(/1 device other than this one/i)).toBeInTheDocument();

    const confirm = screen.getByTestId('confirm-dialog-confirm');
    expect(confirm).toBeDisabled();

    await fireEvent.input(screen.getByTestId('confirm-dialog-input'), {
      target: { value: 'Firefox on mbp-oliver' },
    });
    expect(confirm).toBeEnabled();
    await fireEvent.click(confirm);

    expect(revokeOthersSpy).toHaveBeenCalled();
    await waitFor(() => {
      expect(screen.queryByText('Safari on iPad')).not.toBeInTheDocument();
      expect(screen.getByText('Firefox on mbp-oliver')).toBeInTheDocument();
    });
  });

  it('turns network listener off and shows feedback message', async () => {
    const listenerSpy = vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue();

    render(SettingsView);

    await waitFor(() => {
      expect(screen.getByTestId('listener-off-button')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByTestId('listener-off-button'));

    expect(listenerSpy).toHaveBeenCalled();
    await waitFor(() => {
      expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: off.');
      expect(screen.getByTestId('listener-notice')).toBeInTheDocument();
      expect(screen.queryByTestId('listener-off-button')).not.toBeInTheDocument();
    });
  });

  it('opens the network listener dialogue and shows the credentials tab without a second credential act', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: true,
      lan_fingerprint: '4F:1A:9C',
      paired_devices_count: 2,
      onboarded: true,
    });

    render(SettingsView);

    await waitFor(() => expect(screen.getByTestId('lan-details-button')).toBeInTheDocument());

    await fireEvent.click(screen.getByTestId('lan-details-button'));

    await waitFor(() => expect(screen.getByTestId('lan-listener-modal')).toBeInTheDocument());
    expect(screen.getByTestId('lan-fingerprint')).toHaveTextContent('4F:1A:9C');

    await openTab('Credentials');
    await waitFor(() => expect(screen.getByTestId('credentials-section')).toBeInTheDocument());
    expect(screen.queryByTestId('credential-entry')).toBeNull();
  });

  it('ends a devices read that times out in the error state instead of waiting for it', async () => {
    // Arrange: the read carries the view's own abort controller, and answers with the failure a
    // client-level timeout produces.
    const signals: (AbortSignal | undefined)[] = [];
    vi.spyOn(apiClient, 'getDevices').mockImplementation((signal?: AbortSignal) => {
      signals.push(signal);
      return Promise.reject(new ClientError('timeout'));
    });

    // Act
    render(SettingsView);

    // Assert: the supersede signal is carried into the read, and its failure ends in the error state.
    expect(await screen.findByText('The request took too long')).toBeInTheDocument();
    expect(signals[0]).toBeInstanceOf(AbortSignal);
  });

  it('keeps the newer list when an older read answers after it', async () => {
    // Arrange: the first read answers; the reads the two timed-out revokes start stay open.
    const newerDevice = {
      device_id: 'dev-3',
      label: 'Chrome on build-box',
      paired_from: 'network',
      created_at: '2026-06-01T10:00:00Z',
      last_used_at: '2026-10-20T09:00:00Z',
    };
    const pending: Array<(rows: typeof mockDevices) => void> = [];
    vi.spyOn(apiClient, 'getDevices')
      .mockResolvedValueOnce(mockDevices)
      .mockImplementation(
        () =>
          new Promise<typeof mockDevices>((resolve) => {
            pending.push(resolve);
          }),
      );
    vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new ClientError('timeout'));

    render(SettingsView);
    await waitFor(() => expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')));

    // The first timed-out revoke starts the older read.
    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    // The second starts the newer one.
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    expect(pending).toHaveLength(2);

    // Act: the newer read answers, then the older one answers late.
    pending[1]([mockDevices[0], newerDevice]);
    expect(await screen.findByText('Chrome on build-box')).toBeInTheDocument();
    pending[0]([mockDevices[0]]);

    // Assert: the late answer never replaces what the newer read brought. The older read's chain
    // runs through promise reactions and Svelte's own microtask flush, so the assertions wait for
    // that chain to reach its end instead of racing it.
    await settleMicrotasks();
    expect(screen.queryByText('Safari on iPad')).not.toBeInTheDocument();
    expect(screen.getByText('Chrome on build-box')).toBeInTheDocument();
  });

  it('re-reads the list when a revoke lost its response', async () => {
    // Arrange: the revoke never hears the runtime, so the runtime may still have applied it.
    const getDevices = vi.spyOn(apiClient, 'getDevices').mockResolvedValue(mockDevices);
    vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new ClientError('network_offline'));

    render(SettingsView);
    await waitFor(() => expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')));

    // Act: the revoke ends in the lost-response outcome.
    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    // Assert: the view asks the runtime what the list looks like now.
    await waitFor(() => expect(getDevices).toHaveBeenCalledTimes(2));
  });

  it('bounds the read after a timed-out revoke and ends it in the error state', async () => {
    // Arrange: the revoke gives up on its deadline, and the recovery read gives up too.
    const signals: (AbortSignal | undefined)[] = [];
    vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new ClientError('timeout'));
    vi.spyOn(apiClient, 'getDevices').mockImplementation((signal?: AbortSignal) => {
      signals.push(signal);
      return signals.length === 1
        ? Promise.resolve(mockDevices)
        : Promise.reject(new ClientError('timeout'));
    });

    render(SettingsView);
    await waitFor(() => expect(within(deviceRow('dev-2')).getByTestId('action-bar-overflow')));

    // Act: the revoke times out and asks for the list again.
    await fireEvent.click(within(deviceRow('dev-2')).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(deviceRow('dev-2')).findByTestId('action-revoke'));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    // Assert: the recovery read is bounded, and its failure is the error state.
    expect(await screen.findByText('The request took too long')).toBeInTheDocument();
    expect(signals).toHaveLength(2);
    expect(signals[1]).toBeInstanceOf(AbortSignal);
    // The listener state the first read carried is not a current one any more.
    expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: unknown.');
  });

  it('shows an unknown listener state when the status read fails', async () => {
    // Arrange: the devices answer, the status does not — so nothing says how the listener stands.
    const reads: (AbortSignal | undefined)[] = [];
    vi.spyOn(apiClient, 'getStatus').mockImplementation((signal?: AbortSignal) => {
      reads.push(signal);
      return Promise.reject(new ClientError('timeout'));
    });

    // Act
    render(SettingsView);

    // Assert: an unknown state, never "on", and no act that would act on the guess.
    expect(await screen.findByText('Firefox on mbp-oliver')).toBeInTheDocument();
    expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: unknown.');
    expect(screen.queryByTestId('listener-off-button')).not.toBeInTheDocument();
    // The status read is bounded like the devices read beside it.
    expect(reads[0]).toBeInstanceOf(AbortSignal);
  });

  it('keeps every column of the devices on the phone, in a scroll area of its own (WR2-002, WC-163)', async () => {
    render(SettingsView);

    const table = await screen.findByTestId('devices-table');
    const area = table.closest('[role="region"]');
    expect(area).toHaveAttribute('tabindex', '0');
    expect(area).toHaveAccessibleName('Paired devices');

    const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
    expect(sheet).not.toMatch(/\.devices-table (th|td):nth-child\(\d\)[^{]*\{\s*display:\s*none/);
    expect(sheet).not.toMatch(/\.devices-table[^{]*:nth-child[^{]*\{[^}]*display:\s*none/);
    expect(ruleOf(sheet, '.devices-scroll')).toMatch(/overflow:\s*auto/);
    // A cell keeps its line, so a narrow page scrolls the table instead of crushing its columns.
    expect(ruleOf(sheet, '.devices-table th,\n  .devices-table td')).toMatch(
      /white-space:\s*nowrap/,
    );
  });

  it('hides the other acts of a row while its name is edited, on one line (WR2-045)', async () => {
    render(SettingsView);

    const row = await screen.findByTestId('device-row-dev-2');
    await fireEvent.click(within(row).getByTestId('action-rename'));

    expect(within(row).getByTestId('rename-input-dev-2')).toBeInTheDocument();
    expect(within(row).getByTestId('save-rename-dev-2')).toBeInTheDocument();
    expect(within(row).queryByTestId('action-bar')).toBeNull();
    // The other rows keep theirs.
    expect(within(deviceRow('dev-1')).getByTestId('action-bar')).toBeInTheDocument();

    const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
    expect(ruleOf(sheet, '.rename-inline')).toMatch(/flex-wrap:\s*nowrap/);
  });

  it('keeps the act and the row menu of a device on one line (WR2-285)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));

    expect(ruleOf(sheet, '.device-acts')).toMatch(/--action-bar-wrap:\s*nowrap/);
    const bar = stylesheetOf(path.resolve(__dirname, '../components/ActionBar.svelte'));
    expect(ruleOf(bar, '.action-bar')).toMatch(/flex-wrap:\s*var\(--action-bar-wrap,\s*wrap\)/);
  });

  it('speaks of several devices in the plural and names them before revoking all others (WR2-047)', async () => {
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue([
      ...mockDevices,
      { ...mockDevices[1], device_id: 'dev-3', label: 'Chrome on build-box' },
      { ...mockDevices[1], device_id: 'dev-4', label: 'iPad Oliver' },
    ]);
    render(SettingsView);

    const acts = await screen.findByTestId('devices-section-acts');
    await fireEvent.click(within(acts).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(acts).findByTestId('action-revoke_others'));

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent('Safari on iPad, Chrome on build-box, iPad Oliver');
    expect(dialog).toHaveTextContent(
      'They are signed out at once; their open pages close with the reason.',
    );
    expect(dialog).toHaveTextContent('Firefox on mbp-oliver stays paired.');
    expect(dialog).not.toHaveTextContent('It is signed out');
    expect(within(dialog).getByRole('button', { name: 'Keep them' })).toBeInTheDocument();
    expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent('Revoke 3 devices');
  });

  it('keeps the singular for one other device (WR2-047)', async () => {
    render(SettingsView);

    const acts = await screen.findByTestId('devices-section-acts');
    await fireEvent.click(within(acts).getByTestId('action-bar-overflow'));
    await fireEvent.click(await within(acts).findByTestId('action-revoke_others'));

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent(
      'It is signed out at once; its open pages close with the reason.',
    );
    expect(within(dialog).getByRole('button', { name: 'Keep it' })).toBeInTheDocument();
    expect(screen.getByTestId('confirm-dialog-confirm')).toHaveTextContent('Revoke 1 device');
  });

  it('does not render an in-page back button (D3)', async () => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'projects',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );
    navigateTo('settings');

    render(SettingsView);

    await waitFor(() => expect(screen.getByTestId('settings-view')).toBeInTheDocument());
    expect(screen.queryByTestId('settings-back-button')).not.toBeInTheDocument();
  });
});

describe('the machine settings panels of the one settings view', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');

    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'settings',
        objectTab: 'setup',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 7,
        activeStep: 8,
      }),
    );

    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      status: 'ready',
      web: { enabled: true, lan: true, port: 7420 },
    });
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      {
        name: 'landing.pull-request',
        group: 'axis_variant',
        level_in_force: 'machine',
        frontmatter: {
          display_name: 'Landing Pull Request',
          description: 'Lands the plan.',
          type: 'subworkflow',
          icon: 'axis.landing.pr',
          entries: ['start'],
          exits: ['merged'],
          author: 'Oliver Wolff',
          release: '0.9.0',
          signed: false,
        },
        levels: [
          {
            level: 'machine',
            text: 'workflow landing.pull-request version 1 format 1',
            revision: 1,
            digest: 'sha256:lp-m1',
          },
        ],
      },
    ]);
  });

  it('lists the workflow units of this machine with Open in the designer', async () => {
    render(SettingsView);

    const list = await screen.findByTestId('settings-machine-units');
    expect(list).toHaveTextContent('Workflow units of this machine');
    const row = await screen.findByTestId('machine-unit-landing.pull-request');
    expect(row).toHaveTextContent('Landing Pull Request');
    expect(within(row).getByRole('button', { name: 'Open in the designer' })).toBeInTheDocument();
  });

  it('shows a machine workflow read failure apart from the empty list and retries', async () => {
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockRejectedValueOnce(new ClientError('timeout')).mockResolvedValueOnce([
      {
        name: 'landing.pull-request',
        group: 'axis_variant',
        level_in_force: 'machine',
        levels: [
          {
            level: 'machine',
            text: 'workflow landing.pull-request version 1 format 1',
            revision: 1,
            digest: 'sha256:lp-m1',
          },
        ],
      },
    ]);

    render(SettingsView);

    const section = await screen.findByTestId('settings-machine-units');
    const error = await within(section).findByTestId('error-state');
    expect(section).not.toHaveTextContent('No workflow units are installed on this machine.');
    await fireEvent.click(within(error).getByRole('button', { name: /try again/i }));
    expect(
      await within(section).findByTestId('machine-unit-landing.pull-request'),
    ).toBeInTheDocument();
    expect(section).not.toContainElement(error);
  });

  it('shows the workflow units even when the machine settings read fails', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new ClientError('timeout'));
    render(SettingsView);

    expect(await screen.findByTestId('machine-unit-landing.pull-request')).toBeInTheDocument();
  });

  it('shows the aspects of the setup and the documents mode on the setup tab', async () => {
    render(SettingsView);

    await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());

    for (const aspect of ['language', 'harness', 'catalogue', 'roles', 'defaults']) {
      expect(
        screen
          .getByTestId('aspect-list')
          .querySelector(`[data-aspect="${aspect}"]`)
          ?.getAttribute('data-aspect'),
      ).toBe(aspect);
    }
    expect(screen.getByTestId('documents-section')).toBeInTheDocument();
    expect(screen.getByLabelText(/^Copy/)).toBeInTheDocument();
  });

  it('shows the store and the providers on the credentials tab', async () => {
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() => expect(screen.getByTestId('aspect-list-credentials')).toBeInTheDocument());
    for (const aspect of ['store', 'providers']) {
      expect(
        screen.getByTestId('aspect-list-credentials').querySelector(`[data-aspect="${aspect}"]`),
      ).not.toBeNull();
    }
    expect(screen.getByText('macOS Keychain')).toBeInTheDocument();
    expect(screen.getByText(/token expires in 9 days/)).toBeInTheDocument();
  });

  it('shows the value of an aspect alone, without a word about where it comes from (WR2-213)', async () => {
    try {
      render(SettingsView);
      await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
      expect(screen.getByTestId('settings-panel-setup')).not.toHaveTextContent('From the runtime');

      cleanup();
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      render(SettingsView);
      await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
      expect(screen.getByTestId('settings-panel-setup')).not.toHaveTextContent('Von der Runtime');
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    }
  });

  it('names each aspect without its number on both tabs (D5)', async () => {
    render(SettingsView);
    await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());

    const setupNames = Array.from(
      screen.getByTestId('aspect-list').querySelectorAll('.aspect-row__name'),
    );
    expect(setupNames.length).toBeGreaterThan(0);
    for (const name of setupNames) {
      expect(name.textContent?.trim() ?? '').not.toMatch(/^\d+\.\s/);
    }

    await openTab('Credentials');
    await waitFor(() => expect(screen.getByTestId('aspect-list-credentials')).toBeInTheDocument());
    const credentialNames = Array.from(
      screen.getByTestId('aspect-list-credentials').querySelectorAll('.aspect-row__name'),
    );
    expect(credentialNames.length).toBeGreaterThan(0);
    for (const name of credentialNames) {
      expect(name.textContent?.trim() ?? '').not.toMatch(/^\d+\.\s/);
    }
  });

  it('withdraws a remembered consent on the consents tab', async () => {
    const withdrawSpy = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValueOnce({ ...settings, revision: 5, consents: [] });

    render(SettingsView);
    await openTab('Consents');

    await waitFor(() => {
      expect(screen.getByTestId('withdraw-scan_harnesses')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByTestId('withdraw-scan_harnesses'));
    // The question in place: withdrawing is its second act.
    await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));

    await waitFor(() => {
      expect(withdrawSpy).toHaveBeenCalledWith('con-scan_harnesses');
    });
  });

  it('lists a consent of an unknown kind by its technical name and withdraws it', async () => {
    const withdrawSpy = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    const unknown = {
      consent_id: 'con-calendar',
      kind: 'sync_calendar',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-14T08:00:00Z',
      channel: 'terminal',
    };
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce({ ...settings, consents: [...settings.consents, unknown] })
      .mockResolvedValueOnce({ ...settings, revision: 5 });

    render(SettingsView);
    await openTab('Consents');

    const row = await screen.findByTestId('consent-row-sync_calendar');
    expect(row).toHaveTextContent('sync_calendar');
    expect(row).not.toHaveTextContent('Sync calendar');
    await fireEvent.click(screen.getByTestId('withdraw-sync_calendar'));
    expect(row).toHaveTextContent('Withdraw "sync_calendar"?');
    await fireEvent.click(screen.getByTestId('withdraw-confirm-sync_calendar'));

    await waitFor(() => {
      // By the id of the record, as every consent: the kind's name is only what the row shows.
      expect(withdrawSpy).toHaveBeenCalledWith('con-calendar');
    });
  });

  it('names the project in the title of a consent to update its skills', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
      ...settings,
      consents: [
        {
          consent_id: 'con-skills',
          kind: 'update_project_skill',
          status: 'remembered',
          remember: true,
          granted_at: '2026-10-13T10:32:00Z',
          channel: 'terminal',
          project: 'api-sheriff',
        },
      ],
    });

    render(SettingsView);
    await openTab('Consents');

    const row = await screen.findByTestId('consent-row-update_project_skill');
    expect(row).toHaveTextContent('update the skills of api-sheriff without asking');
    await fireEvent.click(screen.getByTestId('withdraw-update_project_skill'));
    expect(row).toHaveTextContent('Withdraw "update the skills of api-sheriff without asking"?');
    expect(row).not.toHaveTextContent('the setup of api-sheriff');
  });

  it('aims the write after a withdrawal at the revision the withdrawal left behind', async () => {
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    const updateSpy = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 5,
    });
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValueOnce({ ...settings, revision: 5, consents: [] })
      .mockResolvedValue({ ...settings, revision: 6, consents: [] });

    render(SettingsView);
    await openTab('Consents');
    await waitFor(() => {
      expect(screen.getByTestId('withdraw-scan_harnesses')).toBeInTheDocument();
    });
    await fireEvent.click(screen.getByTestId('withdraw-scan_harnesses'));
    // The question in place: withdrawing is its second act.
    await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));
    await waitFor(() => {
      expect(apiClient.withdrawConsent).toHaveBeenCalledWith('con-scan_harnesses');
    });

    // Act: the next write of the page goes out after the withdrawal moved the record's revision.
    await openTab('Setup');
    await fireEvent.click(screen.getByLabelText(/^Move/));
    await fireEvent.click(screen.getByTestId('save-documents'));

    // Assert: the withdrawal's answer raised the revision, so the write is not a spurious conflict.
    await waitFor(() => {
      expect(updateSpy).toHaveBeenLastCalledWith('documents_mode', 'move', 5);
    });
  });

  it('keeps the old revision when a refresh moves a record the page has not read', async () => {
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    const updateSpy = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 5,
    });
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValueOnce({
        ...settings,
        revision: 5,
        cleanup_durations: { ...settings.cleanup_durations, plans_after_days: 60 },
        consents: [],
      })
      .mockResolvedValue({ ...settings, revision: 6, consents: [] });

    render(SettingsView);
    await openTab('Consents');
    await waitFor(() => {
      expect(screen.getByTestId('withdraw-scan_harnesses')).toBeInTheDocument();
    });
    await fireEvent.click(screen.getByTestId('withdraw-scan_harnesses'));
    // The question in place: withdrawing is its second act.
    await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));
    await waitFor(() => {
      expect(apiClient.withdrawConsent).toHaveBeenCalledWith('con-scan_harnesses');
    });

    // Act: the page saves the cleanup record it read, while the withdrawal's reload carried
    // another client's newer record that the page has not read.
    await openTab('Retention');
    await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
    await fireEvent.click(screen.getByTestId('save-cleanup'));

    // Assert: the write still aims at the revision the page read, so the runtime reports the
    // conflict instead of accepting a record built from values the page never saw.
    await waitFor(() => {
      expect(updateSpy).toHaveBeenLastCalledWith('cleanup_durations', expect.any(String), 4);
    });
  });

  it('sends the reminder interval beside the days on the retention tab', async () => {
    let recorded: MachineSettingsRecord = settings;
    const updateSpy = vi
      .spyOn(apiClient, 'updateMachineSetting')
      .mockImplementation(async (key: string, value: string | null) => {
        // The runtime keeps what it was sent, so the reload reads it back from the update itself.
        if (key === 'cleanup_durations' && value) {
          recorded = {
            ...recorded,
            revision: recorded.revision + 1,
            cleanup_durations: {
              ...recorded.cleanup_durations,
              ...(JSON.parse(value) as Record<string, number>),
            },
          };
        }
        return { applied: true, conflict: false, revision: recorded.revision };
      });
    vi.spyOn(apiClient, 'getMachineSettings').mockImplementation(async () => recorded);

    const first = render(SettingsView);
    await openTab('Retention');

    await waitFor(() => {
      expect(screen.getByTestId('save-cleanup')).toBeInTheDocument();
    });
    await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
    await fireEvent.input(screen.getByTestId('cleanup-remind-days'), { target: { value: '7' } });
    await fireEvent.click(screen.getByTestId('save-cleanup'));

    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith('cleanup_durations', expect.any(String), 4);
    });
    const sent = JSON.parse(updateSpy.mock.calls[0]?.[1] ?? '{}') as Record<string, number>;
    expect(sent.plans_after_days).toBe(45);
    expect(sent.remind_after_days).toBe(7);
    // A category the operator did not change keeps the value the runtime holds.
    expect(sent.epics_after_days).toBe(settings.cleanup_durations.epics_after_days);

    // A reload reads the runtime's record back: the saved value is shown again.
    first.unmount();
    render(SettingsView);
    await openTab('Retention');
    await waitFor(() => {
      expect(screen.getByTestId('cleanup-remind-days')).toHaveValue(7);
    });
  });

  it.each([
    ['cleanup-days', '2.5', 'Enter whole days.'],
    ['cleanup-days', '3', 'At least 7 days, or never.'],
    ['cleanup-remind-days', '', 'Enter a number of days.'],
    ['cleanup-remind-days', '2.5', 'Enter whole days.'],
  ])('writes nothing when %s holds "%s" and says what it needs', async (testId, value, minimum) => {
    const updateSpy = vi
      .spyOn(apiClient, 'updateMachineSetting')
      .mockResolvedValue({ applied: true, conflict: false, revision: 5 });

    render(SettingsView);
    await openTab('Retention');

    await waitFor(() => {
      expect(screen.getByTestId('save-cleanup')).toBeInTheDocument();
    });
    await fireEvent.input(screen.getByTestId(testId), { target: { value } });
    await fireEvent.click(screen.getByTestId('save-cleanup'));

    // Each of these would reach the runtime as a value the contract refuses, or as a missing field
    // the runtime fills with a default; the field says what it needs instead.
    await waitFor(() => {
      expect(within(screen.getByTestId('cleanup-form')).getByRole('alert')).toHaveTextContent(
        minimum,
      );
    });
    expect(updateSpy).not.toHaveBeenCalled();
  });

  it('reports a conflict instead of overwriting the current value', async () => {
    vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
      applied: false,
      conflict: true,
      revision: 9,
      current_value: 'copy',
    });

    render(SettingsView);

    await waitFor(() => {
      expect(screen.getByTestId('save-documents')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByLabelText(/^Move/));
    await fireEvent.click(screen.getByTestId('save-documents'));

    await waitFor(() => {
      expect(screen.getByTestId('conflict-dialog')).toBeInTheDocument();
    });
    expect(screen.getByTestId('conflict-dialog')).toHaveTextContent('Current value: Copy');
    expect(screen.getByTestId('conflict-apply')).toBeInTheDocument();
    expect(screen.getByTestId('conflict-keep')).toBeInTheDocument();
  });

  it('marks an expired token with the plans it holds and offers rotate and replace', async () => {
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() => expect(screen.getByTestId('rotate-sonar')).toBeInTheDocument());
    expect(screen.getByText(/expired: holds 1 plan/)).toBeInTheDocument();
    expect(screen.getByText(/token expires in 9 days/)).toBeInTheDocument();
    expect(screen.getByTestId('replace-github')).toBeInTheDocument();
    // The row names the provider, never the machine key it is stored under, and the kind in words.
    expect(screen.getByText(/GitHub · Fine-grained/)).toBeInTheDocument();
  });

  it('offers the add act at the empty credential list, posts the credential and reloads the list', async () => {
    const getSettings = vi
      .spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce({
        ...settings,
        credentials: [],
      })
      .mockResolvedValueOnce({
        ...settings,
        credentials: [settings.credentials[0]],
      })
      .mockResolvedValue({
        ...settings,
        credentials: [settings.credentials[0]],
      });
    const setCredentialSpy = vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() => expect(screen.getByTestId('credentials-section')).toBeInTheDocument());
    expect(screen.getByTestId('credentials-section')).toHaveTextContent(
      'No token is kept on this machine.',
    );
    const entry = screen.getByTestId('credential-entry');
    expect(entry).toBeInTheDocument();
    expect(entry).toHaveTextContent('GitHub');
    expect(screen.getByTestId('credentials-section').querySelector('.credential-list')).toBeNull();

    await fireEvent.input(screen.getByTestId('credential-secret-input'), {
      target: { value: 'ghp_secret' },
    });
    await fireEvent.click(screen.getByRole('button', { name: /store the secret/i }));

    await waitFor(() => expect(setCredentialSpy).toHaveBeenCalledWith('github', 'ghp_secret'));
    await waitFor(() => expect(getSettings).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(screen.queryByTestId('credential-entry')).toBeNull());
    expect(screen.getByTestId('rotate-github')).toBeInTheDocument();
  });

  it('offers no second credential entry for the stored credential’s key', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
      ...settings,
      credentials: [settings.credentials[0]],
    });
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() => expect(screen.getByTestId('rotate-github')).toBeInTheDocument());
    const panel = screen.getByTestId('settings-panel-credentials');
    expect(screen.queryByTestId('credential-entry')).toBeNull();
    expect(panel.querySelectorAll('[data-testid="rotate-github"]')).toHaveLength(1);
    expect(panel.querySelectorAll('[data-testid="replace-github"]')).toHaveLength(1);
    expect(panel.querySelectorAll('[data-testid="credential-secret-input"]')).toHaveLength(0);
  });

  it('offers the credential acts only at the credential row', async () => {
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() => expect(screen.getByTestId('rotate-sonar')).toBeInTheDocument());
    const panel = screen.getByTestId('settings-panel-credentials');
    expect(screen.queryByTestId('credential-entry')).toBeNull();
    // Change belongs to the rows of the aspects (the store, the providers), never to a token's row.
    expect(panel.querySelectorAll('.credential-row [data-testid^="change-aspect-"]')).toHaveLength(
      0,
    );
    expect(screen.getAllByTestId('rotate-github')).toHaveLength(1);
    expect(screen.getAllByTestId('replace-github')).toHaveLength(1);
    for (const row of Array.from(panel.querySelectorAll('.credential-row'))) {
      expect(row.querySelector('[data-testid^="rotate-"]')).not.toBeNull();
      expect(row.querySelector('[data-testid^="replace-"]')).not.toBeNull();
    }
  });

  it('stores a rotated token and never shows it again', async () => {
    const setCredentialSpy = vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
    vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 5,
    });

    render(SettingsView);
    await openTab('Credentials');
    await waitFor(() => expect(screen.getByTestId('rotate-github')).toBeInTheDocument());

    await fireEvent.click(screen.getByTestId('rotate-github'));
    expect(screen.getByTestId('rotate-modal')).toBeInTheDocument();

    const input = screen.getByTestId('rotate-secret');
    expect(input).toHaveAttribute('type', 'password');
    await fireEvent.input(input, { target: { value: 'ghp_new_secret' } });
    await fireEvent.click(screen.getByTestId('rotate-save'));

    await waitFor(() => expect(setCredentialSpy).toHaveBeenCalledWith('github', 'ghp_new_secret'));
    await waitFor(() => expect(screen.getByTestId('token-notice')).toBeInTheDocument());
    expect(screen.queryByTestId('rotate-modal')).not.toBeInTheDocument();
  });

  it('shows which Change is being opened, and why the others wait (second reading G6)', async () => {
    render(SettingsView);
    await openTab('Setup');
    await waitFor(() => {
      expect(screen.getByTestId('change-aspect-language')).toBeInTheDocument();
    });
    const pressed = screen.getByTestId('change-aspect-language');
    const other = screen.getByTestId('change-aspect-roles');
    expect(pressed).not.toHaveAttribute('aria-busy', 'true');
    expect(other).not.toHaveAttribute('aria-disabled', 'true');

    runtimeStore.update((s) => ({ ...s, onboardingOpening: 'language' }));
    await tick();

    expect(pressed).toHaveAttribute('aria-busy', 'true');
    expect(other).toHaveAttribute('aria-disabled', 'true');
    expect(other).toHaveAccessibleDescription('Another step is being opened.');

    runtimeStore.update((s) => ({ ...s, onboardingOpening: null }));
    await tick();

    expect(pressed).not.toHaveAttribute('aria-busy', 'true');
    expect(other).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('opens the onboarding at the aspect whose Change was clicked', async () => {
    render(SettingsView);
    await openTab('Setup');

    await waitFor(() => {
      expect(screen.getByTestId('change-aspect-language')).toBeInTheDocument();
    });

    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
      state: 'settings.choose',
      links: {
        'reconfigure:language': { href: '/api/v1/onboarding/settings/reconfigure/language' },
      },
    } as never);
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue({ state: 'language.choose', links: {} } as never);

    await fireEvent.click(screen.getByTestId('change-aspect-language'));

    // The link the settings offer for the aspect is sent; the onboarding shows what it answers.
    await waitFor(() => expect(step).toHaveBeenCalledWith('reconfigure:language', {}));
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('onboarding'));
    expect(get(runtimeStore).onboarding?.state).toBe('language.choose');
  });

  it('offers Change on the store and on the providers of the credentials tab, and sends their link (WR2-020)', async () => {
    render(SettingsView);
    await openTab('Credentials');
    const list = await screen.findByTestId('aspect-list-credentials');
    expect(within(list).getByRole('button', { name: 'Change Credentials' })).toBe(
      screen.getByTestId('change-aspect-store'),
    );
    expect(within(list).getByRole('button', { name: 'Change Providers' })).toBe(
      screen.getByTestId('change-aspect-providers'),
    );

    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue({
      state: 'settings.choose',
      links: {
        'reconfigure:credentials': { href: '/api/v1/onboarding/settings/reconfigure/credentials' },
        'reconfigure:providers': { href: '/api/v1/onboarding/settings/reconfigure/providers' },
      },
    } as never);
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue({ state: 'store.choose', links: {} } as never);

    await fireEvent.click(screen.getByTestId('change-aspect-store'));

    // The record names the aspect `store`; the link the settings offer for it is the step's.
    await waitFor(() => expect(step).toHaveBeenCalledWith('reconfigure:credentials', {}));
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('onboarding'));
  });

  describe('Ask the steward… on the roles (WR2-212)', () => {
    /** The record of a machine whose roles say that the steward can be asked. */
    const OFFERING: MachineSettingsRecord = {
      ...settings,
      aspects: settings.aspects.map((aspect) =>
        aspect.aspect === 'roles' ? { ...aspect, acts: ['steward'] } : aspect,
      ),
    };

    /**
     * @param state the state's id
     * @param links the ids of the links the state offers
     * @returns the state as the runtime reports it
     */
    function offering(state: string, ...links: string[]): never {
      return {
        state,
        links: Object.fromEntries(links.map((id) => [id, { href: `/api/v1/onboarding/${id}` }])),
      } as never;
    }

    /**
     * @returns the row of the roles on the Setup tab
     */
    async function rolesRow(): Promise<HTMLElement> {
      await openTab('Setup');
      const list = await screen.findByTestId('aspect-list');
      return list.querySelector('[data-aspect="roles"]') as HTMLElement;
    }

    it('stands beside Change on a machine at rest whose record offers it, and opens the roles at the steward’s consent', async () => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(OFFERING);
      // A machine that is set up rests in a state that offers the settings, and nothing of them.
      const read = vi
        .spyOn(apiClient, 'getOnboardingState')
        .mockResolvedValue(offering('onboard.completed', 'settings'));
      const step = vi
        .spyOn(apiClient, 'stepOnboarding')
        .mockResolvedValueOnce(
          offering('settings.choose', 'reconfigure:roles', 'reconfigure:steward'),
        )
        .mockResolvedValueOnce(offering('roles.consent', 'yes', 'no'));
      render(SettingsView);
      const row = await rolesRow();

      const ask = within(row).getByRole('button', { name: 'Ask the steward…' });
      expect(within(row).getByRole('button', { name: 'Change Roles' })).toBeInTheDocument();
      // The page reads the record, never the state: the offer stands before the runtime is asked.
      expect(read).not.toHaveBeenCalled();
      await fireEvent.click(ask);

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('onboarding'));
      expect(step.mock.calls).toEqual([
        ['settings', {}],
        ['reconfigure:steward', {}],
      ]);
      expect(get(runtimeStore).onboarding?.state).toBe('roles.consent');
    });

    it('is absent where the record does not offer it, whatever the state offers: Change stands alone', async () => {
      vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
      runtimeStore.update((s) => ({
        ...s,
        onboarding: offering('settings.choose', 'reconfigure:roles', 'reconfigure:steward'),
      }));
      render(SettingsView);
      const row = await rolesRow();

      expect(within(row).getAllByRole('button')).toHaveLength(1);
      expect(screen.queryByRole('button', { name: 'Ask the steward…' })).toBeNull();
    });

    it('stands on the aspect that offers it only, and an act the page does not know draws nothing', async () => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
        ...OFFERING,
        aspects: OFFERING.aspects.map((aspect) =>
          aspect.aspect === 'language' ? { ...aspect, acts: ['translate'] } : aspect,
        ),
      });
      render(SettingsView);
      await rolesRow();

      expect(screen.getAllByRole('button', { name: 'Ask the steward…' })).toHaveLength(1);
      const language = screen
        .getByTestId('aspect-list')
        .querySelector('[data-aspect="language"]') as HTMLElement;
      expect(within(language).getAllByRole('button')).toHaveLength(1);
    });
  });

  it('says that the read of the settings failed, with Try again, on every tab that reads them (WR2-021)', async () => {
    const read = vi
      .spyOn(apiClient, 'getMachineSettings')
      .mockRejectedValue(new ClientError('timeout'));
    render(SettingsView);

    for (const [tab, panelId] of [
      ['Setup', 'settings-panel-setup'],
      ['Credentials', 'settings-panel-credentials'],
      ['Consents', 'settings-panel-consents'],
      ['Retention', 'settings-panel-retention'],
    ]) {
      await openTab(tab);
      const panel = screen.getByTestId(panelId);
      const failed = await within(panel).findByTestId('settings-read-failed');
      expect(failed).toHaveTextContent('The request took too long');
      expect(panel).not.toHaveTextContent('No aspect is recorded yet.');
    }

    read.mockResolvedValue(settings);
    await openTab('Setup');
    await fireEvent.click(
      within(screen.getByTestId('settings-read-failed')).getByRole('button', { name: 'Try again' }),
    );
    expect(await screen.findByTestId('aspect-list')).toBeInTheDocument();
    expect(screen.queryByTestId('settings-read-failed')).toBeNull();
  });

  it('says that a read failed also over the record an earlier read left (WR2-021)', async () => {
    runtimeStore.update((state) => ({ ...state, machineSettings: settings }));
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new ClientError('timeout'));
    render(SettingsView);

    expect(await screen.findByTestId('settings-read-failed')).toHaveTextContent(
      'The request took too long',
    );
  });

  it('keeps the empty sentence for a machine that has no aspect recorded (WR2-021)', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({ ...settings, aspects: [] });
    render(SettingsView);

    const panel = screen.getByTestId('settings-panel-setup');
    await waitFor(() => expect(panel).toHaveTextContent('No aspect is recorded yet.'));
    expect(screen.queryByTestId('settings-read-failed')).toBeNull();
    expect(screen.getByTestId('documents-section')).toBeInTheDocument();
  });

  it('marks a token that has expired or expires within 14 days, and no other (WR2-214)', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
      ...settings,
      credentials: [
        ...settings.credentials,
        { key: 'gitlab', provider: 'GitLab', kind: 'classic', expires_in_days: 15, expired: false },
        { key: 'jira', provider: 'Jira', kind: 'classic', expired: false },
      ],
    });
    render(SettingsView);
    await openTab('Credentials');

    const marked = (key: string) => {
      const expiry = screen.getByTestId(`expiry-${key}`);
      return {
        mark: expiry.querySelector('[data-icon="state.alert"]') !== null,
        colour: expiry.classList.contains('warn'),
      };
    };
    await waitFor(() => expect(screen.getByTestId('expiry-github')).toBeInTheDocument());
    expect(marked('github')).toEqual({ mark: true, colour: true });
    expect(marked('sonar')).toEqual({ mark: true, colour: true });
    expect(marked('gitlab')).toEqual({ mark: false, colour: false });
    expect(marked('jira')).toEqual({ mark: false, colour: false });
  });

  it.each([
    ['expires today', { expires_in_days: 0, expired: false }, true],
    ['expires in 13 days', { expires_in_days: 13, expired: false }, true],
    [
      'expires in 14 days, the last day of the warning',
      { expires_in_days: 14, expired: false },
      true,
    ],
    ['expires in 15 days', { expires_in_days: 15, expired: false }, false],
    ['has expired, with no days named', { expired: true }, true],
    ['names no expiry', { expired: false }, false],
  ])(
    'marks a token that %s as the design says (WR2-214, review R14)',
    async (_, expiry, warned) => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
        ...settings,
        credentials: [{ key: 'gitlab', provider: 'GitLab', kind: 'classic', ...expiry }],
      });
      render(SettingsView);
      await openTab('Credentials');

      const line = await screen.findByTestId('expiry-gitlab');
      expect(line.querySelector('[data-icon="state.alert"]') !== null).toBe(warned);
      expect(line.classList.contains('warn')).toBe(warned);
    },
  );

  it('shows the field and no terminal sentence in the token dialog on this machine (WR2-218)', async () => {
    render(SettingsView);
    await openTab('Credentials');
    await fireEvent.click(await screen.findByTestId('rotate-github'));

    const dialog = screen.getByTestId('rotate-modal');
    expect(within(dialog).getByTestId('rotate-secret')).toBeInTheDocument();
    expect(dialog).not.toHaveTextContent('pm-operator credentials');
  });

  it('replaces the field by the command that fits the act on a network session (WR2-218)', async () => {
    await onTheNetwork(async () => {
      render(SettingsView);
      await openTab('Credentials');
      await fireEvent.click(await screen.findByTestId('rotate-github'));

      const dialog = screen.getByTestId('rotate-modal');
      expect(within(dialog).queryByTestId('rotate-secret')).toBeNull();
      expect(within(dialog).queryByTestId('rotate-save')).toBeNull();
      expect(dialog).toHaveTextContent('pm-operator credentials rotate github');

      await fireEvent.click(within(dialog).getByTestId('rotate-cancel'));
      await fireEvent.click(screen.getByTestId('replace-github'));
      const replace = screen.getByTestId('rotate-modal');
      expect(within(replace).queryByTestId('rotate-secret')).toBeNull();
      expect(replace).toHaveTextContent('pm-operator credentials set github');
      expect(replace).not.toHaveTextContent('credentials rotate');
    });
  });

  it('names the kind once in the dialog of a rotated token and says where it is kept (WR2-219)', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settingsWithValues);
    render(SettingsView);
    await openTab('Credentials');
    await fireEvent.click(await screen.findByTestId('rotate-github'));

    const dialog = screen.getByTestId('rotate-modal');
    expect(dialog.textContent?.match(/Fine-grained/g)).toHaveLength(1);
    expect(dialog).toHaveTextContent(
      'Will be stored in macOS Keychain; it is never shown again and never reaches a model or a log.',
    );
  });

  it('asks the kind of a replaced token in a select of translated words (WR2-219)', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
      ...settings,
      credentials: [
        {
          key: 'sonar',
          provider: 'SonarCloud',
          kind: 'user token',
          expired: false,
          accepted_kinds: ['user token', 'classic'],
        },
      ],
    });
    await inGerman(async () => {
      render(SettingsView);
      await openTab('Zugangsdaten');
      await fireEvent.click(await screen.findByTestId('replace-sonar'));

      expect(
        screen.getByRole('dialog', { name: 'Ersetze das Token von SonarCloud' }),
      ).toBeInTheDocument();
      const kind = screen.getByTestId('replace-kind');
      expect(kind.tagName).toBe('SELECT');
      expect(
        Array.from(kind.querySelectorAll('option')).map((option) => option.textContent),
      ).toEqual(['Benutzer-Token', 'Klassisch']);
      expect((kind as HTMLSelectElement).value).toBe('user token');
    });
  });

  it('calls the network listener by one name and opens its dialog with an act (WR2-046)', async () => {
    vi.spyOn(apiClient, 'getConnectionStatus').mockResolvedValue({
      loopback_open: true,
      lan_enabled: true,
      paired_devices_count: 2,
      onboarded: true,
    });
    render(SettingsView);
    await openTab('Access');

    const open = await screen.findByTestId('lan-details-button');
    expect(open).toHaveTextContent('Show the addresses…');
    await fireEvent.click(open);
    expect(await screen.findByRole('dialog', { name: 'Network listener' })).toBeInTheDocument();
    expect(screen.getByTestId('settings-view')).not.toHaveTextContent('Network access');
  });

  it('calls the network listener by one name in German too (WR2-046)', async () => {
    await inGerman(async () => {
      render(SettingsView);
      await openTab('Zugang');

      await waitFor(() =>
        expect(screen.getByTestId('devices-summary')).toHaveTextContent('Netzwerk-Listener an'),
      );
      expect(screen.getByTestId('listener-status')).toHaveTextContent('Netzwerk-Listener: an');
      expect(screen.getByTestId('settings-view')).not.toHaveTextContent('Netzwerkzugang');
    });
  });

  it('says what Copy, Move and Ask mean, and nothing about the network on this machine (WR2-211)', async () => {
    render(SettingsView);

    const section = await screen.findByTestId('documents-section');
    expect(section).toHaveTextContent('they stay where they are; the copy is not kept in step');
    expect(section).toHaveTextContent('they leave where they are');
    expect(section).toHaveTextContent('the default; Copy is preselected when asked');
    expect(section).not.toHaveTextContent('Move is not offered on the network');
    expect(screen.getByLabelText(/^Move/)).toBeEnabled();
  });

  it('says why Move is disabled where it is disabled, on a network session (WR2-211)', async () => {
    await onTheNetwork(async () => {
      render(SettingsView);

      const section = await screen.findByTestId('documents-section');
      expect(screen.getByLabelText(/^Move/)).toBeDisabled();
      expect(
        section.textContent?.match(/Move is not offered on the network: it deletes your files\./g),
      ).toHaveLength(1);
    });
  });

  it('lists the machine’s own copies only, never a unit that is compiled only (WR2-372)', async () => {
    const workflows = vi.mocked(apiClient.getWorkflows);
    const [copy] = await workflows(null);
    workflows.mockResolvedValue([
      copy,
      {
        name: 'epic',
        group: 'workflow',
        level_in_force: 'default',
        levels: [
          {
            level: 'default',
            text: 'workflow epic version 1 format 1',
            revision: 1,
            digest: 'sha256:e',
          },
        ],
      },
    ]);
    render(SettingsView);

    expect(await screen.findByTestId('machine-unit-landing.pull-request')).toBeInTheDocument();
    expect(screen.queryByTestId('machine-unit-epic')).toBeNull();
  });

  it('calls the last aspect Plans, in German Pläne (WR2-210)', async () => {
    render(SettingsView);
    await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
    const name = () =>
      screen
        .getByTestId('aspect-list')
        .querySelector('[data-aspect="defaults"] .aspect-row__name')
        ?.textContent?.trim();
    expect(name()).toBe('Plans');

    cleanup();
    await inGerman(async () => {
      render(SettingsView);
      await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
      expect(name()).toBe('Pläne');
    });
  });

  it('writes the value of each aspect from the served figures, in the chosen language (WR2-179)', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settingsWithValues);
    await inGerman(async () => {
      render(SettingsView);
      const list = await screen.findByTestId('aspect-list');
      const value = (aspect: string, from: HTMLElement = list) =>
        from.querySelector(`[data-aspect="${aspect}"] .aspect-row__summary`)?.textContent?.trim();

      expect(value('language')).toBe('Terminal Deutsch, Modelle English');
      expect(value('harness')).toBe('Claude Code 2.4.1 (Vorgabe), OpenCode 1.9.0');
      expect(value('catalogue')).toBe('4 Modelle auf 2 Harnesses');
      expect(value('roles')).toBe('31 Rollen');
      expect(value('defaults')).toBe('Pull Request · Erst der Test · An Schlüsselstellen fragen');

      await openTab('Zugangsdaten');
      const credentials = await screen.findByTestId('aspect-list-credentials');
      expect(value('store', credentials)).toBe('macOS Keychain');
      expect(value('providers', credentials)).toBe('GitHub (gh); SonarCloud nicht verfügbar');
    });
  });
});
