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
      kind: 'scan_harnesses',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-12T09:00:00Z',
      channel: 'terminal',
    },
    {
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

  it('opens the network access modal and shows the credentials tab without a second credential act', async () => {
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
    workflows
      .mockRejectedValueOnce(new ClientError('timeout'))
      .mockResolvedValueOnce([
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
    expect(await within(section).findByTestId('machine-unit-landing.pull-request')).toBeInTheDocument();
    expect(section).not.toContainElement(error);
  });

  it('shows the workflow units even when the machine settings read fails', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockRejectedValue(new ClientError('timeout'));
    render(SettingsView);

    expect(
      await screen.findByTestId('machine-unit-landing.pull-request'),
    ).toBeInTheDocument();
  });

  it('shows the aspects of the setup and the documents mode on the setup tab', async () => {
    render(SettingsView);

    await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());

    for (const aspect of ['language', 'harness', 'catalogue', 'roles', 'defaults']) {
      expect(
        screen.getByTestId('aspect-list').querySelector(`[data-aspect="${aspect}"]`)?.getAttribute(
          'data-aspect',
        ),
      ).toBe(aspect);
    }
    expect(screen.getByTestId('documents-section')).toBeInTheDocument();
    expect(screen.getByLabelText('Copy')).toBeInTheDocument();
  });

  it('shows the store and the providers on the credentials tab', async () => {
    render(SettingsView);
    await openTab('Credentials');

    await waitFor(() =>
      expect(screen.getByTestId('aspect-list-credentials')).toBeInTheDocument(),
    );
    for (const aspect of ['store', 'providers']) {
      expect(
        screen
          .getByTestId('aspect-list-credentials')
          .querySelector(`[data-aspect="${aspect}"]`),
      ).not.toBeNull();
    }
    expect(screen.getByText('macOS Keychain')).toBeInTheDocument();
    expect(screen.getByText(/token expires in 9 days/)).toBeInTheDocument();
  });

  it('labels an aspect’s setup summary as the runtime’s own text, in English and German', async () => {
    const summary = 'Deutsch, models English';
    try {
      render(SettingsView);
      await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
      const language = screen.getByTestId('aspect-list').querySelector('[data-aspect="language"]');
      expect(language).toHaveTextContent(`From the runtime: ${summary}`);

      cleanup();
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      render(SettingsView);
      await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
      const languageDe = screen.getByTestId('aspect-list').querySelector('[data-aspect="language"]');
      expect(languageDe).toHaveTextContent(`Von der Runtime: ${summary}`);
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
    await waitFor(() =>
      expect(screen.getByTestId('aspect-list-credentials')).toBeInTheDocument(),
    );
    const credentialNames = Array.from(
      screen.getByTestId('aspect-list-credentials').querySelectorAll('.aspect-row__name'),
    );
    expect(credentialNames.length).toBeGreaterThan(0);
    for (const name of credentialNames) {
      expect(name.textContent?.trim() ?? '').not.toMatch(/^\d+\.\s/);
    }
  });

  it('aligns the form act row on one grid track (D5)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
    const footer = ruleOf(sheet, '.form-footer');
    expect(footer).toContain('display: grid');
    expect(footer).toMatch(/grid-template-columns:\s*minmax\(0, 1fr\) auto auto;/);
  });

  it('withdraws a remembered consent on the consents tab', async () => {
    const withdrawSpy = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
      applied: true,
      conflict: false,
      revision: 5,
    });
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValueOnce({ ...settings, revision: 5, consents: [] });

    render(SettingsView);
    await openTab('Consents');

    await waitFor(() => {
      expect(screen.getByTestId('withdraw-scan_harnesses')).toBeInTheDocument();
    });

    await fireEvent.click(screen.getByTestId('withdraw-scan_harnesses'));

    await waitFor(() => {
      expect(withdrawSpy).toHaveBeenCalledWith('consent:scan_harnesses', null, 4);
    });
  });

  it('aims the write after a withdrawal at the revision the withdrawal left behind', async () => {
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
    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith('consent:scan_harnesses', null, 4);
    });

    // Act: the next write of the page goes out after the withdrawal moved the record's revision.
    await openTab('Setup');
    await fireEvent.click(screen.getByLabelText('Move'));
    await fireEvent.click(screen.getByTestId('save-documents'));

    // Assert: the withdrawal's answer raised the revision, so the write is not a spurious conflict.
    await waitFor(() => {
      expect(updateSpy).toHaveBeenLastCalledWith('documents_mode', 'move', 5);
    });
  });

  it('keeps the old revision when a refresh moves a record the page has not read', async () => {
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
    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith('consent:scan_harnesses', null, 4);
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
    // A category the page does not show keeps the value the runtime holds.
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
    ['cleanup-days', '2.5', 'At least 7 days, or never.'],
    ['cleanup-days', '3', 'At least 7 days, or never.'],
    ['cleanup-remind-days', '', 'At least 1 day.'],
    ['cleanup-remind-days', '2.5', 'At least 1 day.'],
  ])('writes nothing when %s holds "%s" and names the minimum', async (testId, value, minimum) => {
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
    // the runtime fills with a default; the refusal names the minimum the value missed.
    await waitFor(() => {
      expect(screen.getByText(minimum)).toBeInTheDocument();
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

    await fireEvent.click(screen.getByLabelText('Move'));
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
    const getSettings = vi.spyOn(apiClient, 'getMachineSettings')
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
    expect(panel.querySelectorAll('[data-testid^="change-aspect-"]')).toHaveLength(0);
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
    expect(other).toHaveAccessibleDescription(
      'Another step is being opened. Wait until it is open.',
    );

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
      links: { 'reconfigure:language': { href: '/api/v1/onboarding/settings/reconfigure/language' } },
    } as never);
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue({ state: 'language.reconfigure', links: {} } as never);

    await fireEvent.click(screen.getByTestId('change-aspect-language'));

    // The link the settings offer for the aspect is sent; the onboarding shows what it answers.
    await waitFor(() => expect(step).toHaveBeenCalledWith('reconfigure:language', {}));
    await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('onboarding'));
    expect(get(runtimeStore).onboarding?.state).toBe('language.reconfigure');
  });
});
