import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import SettingsView from './SettingsView.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord, type PairedDevice } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * How the settings page behaves around its acts: what it announces, what a message belongs to, how
 * a name is edited by the keyboard, and that its lists follow what they show.
 */

const settings: MachineSettingsRecord = {
  revision: 4,
  aspects: [
    { aspect: 'language', step: 1, summary: 'Deutsch, models English', current: 'de' },
    { aspect: 'harness', step: 3, summary: 'Claude Code 2.4.1 (default)', current: 'claude' },
    { aspect: 'catalogue', step: 4, summary: '3 models on 2 harnesses', current: '3' },
    { aspect: 'store', step: 6, summary: 'macOS Keychain', current: 'os' },
    { aspect: 'providers', step: 7, summary: 'GitHub (gh)', current: 'github' },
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
    { key: 'github', provider: 'GitHub', kind: 'fine-grained', expires_in_days: 9, expired: false },
    { key: 'sonar', provider: 'SonarCloud', kind: 'user token', expired: false },
  ],
};

const devices: PairedDevice[] = [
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
  {
    device_id: 'dev-3',
    label: 'Chrome on build-box',
    paired_from: 'loopback',
    created_at: '2026-06-02T10:00:00Z',
    last_used_at: '2026-08-13T10:00:00Z',
  },
];

/** The event handler the view subscribed with, so a test can deliver a device event. */
let deliver: (event: string, data: unknown) => void = () => {};

/**
 * @param name the visible label of the tab
 */
async function openTab(name: string): Promise<void> {
  await fireEvent.click(screen.getByRole('tab', { name }));
}

/**
 * @param id the device id
 * @returns the row of the device
 */
function deviceRow(id: string): HTMLElement {
  return screen.getByTestId(`device-row-${id}`);
}

/** Opens the dialog that revokes every other device. */
async function askToRevokeOthers(): Promise<void> {
  const acts = await screen.findByTestId('devices-section-acts');
  await fireEvent.click(within(acts).getByTestId('action-bar-overflow'));
  await fireEvent.click(await within(acts).findByTestId('action-revoke_others'));
}

describe('the settings page around its acts', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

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
      }),
    );

    deliver = () => {};
    vi.spyOn(apiClient, 'subscribeEvents').mockImplementation((onEvent) => {
      deliver = onEvent;
      return () => {};
    });
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue(devices);
    vi.spyOn(apiClient, 'getDeviceId').mockReturnValue('dev-1');
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      status: 'ready',
      web: { enabled: true, lan: true, port: 7420 },
    });
  });

  describe('status messages (WC-157)', () => {
    it('announces the result of turning the listener off through a region that already stands', async () => {
      vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue();
      render(SettingsView);

      const button = await screen.findByTestId('listener-off-button');
      const status = within(screen.getByTestId('listener-notice')).getByRole('status');
      expect(status).toHaveTextContent('');

      await fireEvent.click(button);

      await waitFor(() => expect(status).toHaveTextContent('The network listener is off'));
      expect(within(screen.getByTestId('listener-notice')).getByRole('status')).toBe(status);
    });

    it('announces a withdrawn consent through the status region its row already holds', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: true,
        conflict: false,
        revision: 5,
      });
      render(SettingsView);
      await openTab('Consents');

      const status = within(await screen.findByTestId('consent-row-scan_harnesses')).getByRole(
        'status',
      );
      expect(status).toHaveTextContent('');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      // The question in place: withdrawing is its second act.
      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));

      await waitFor(() =>
        expect(status).toHaveTextContent('Withdrawn: you will be asked again next time.'),
      );
    });

    it('announces a stored token through a region that already stands', async () => {
      vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
      render(SettingsView);
      await openTab('Credentials');

      await screen.findByTestId('rotate-github');
      const status = within(screen.getByTestId('token-notice')).getByRole('status');
      expect(status).toHaveTextContent('');

      await fireEvent.click(screen.getByTestId('rotate-github'));
      await fireEvent.input(screen.getByTestId('rotate-secret'), { target: { value: 'ghp_new' } });
      await fireEvent.click(screen.getByTestId('rotate-save'));

      await waitFor(() => expect(status).toHaveTextContent('Token github stored.'));
    });
  });

  describe('a message and its part (WC-158)', () => {
    it('drops the error of an act when another tab is chosen', async () => {
      vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(new ClientError('timeout'));
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      // The question in place: withdrawing is its second act.
      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));
      await waitFor(() =>
        expect(screen.getByTestId('settings-view')).toHaveTextContent('The change was not saved.'),
      );

      await openTab('Retention');

      expect(screen.getByTestId('settings-view')).not.toHaveTextContent(
        'The change was not saved.',
      );
    });

    it('shows a consent as remembered again when another client granted it after the withdrawal', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: true,
        conflict: false,
        revision: 5,
      });
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));
      await waitFor(() =>
        expect(screen.getByTestId('consent-row-scan_harnesses')).toHaveTextContent('Withdrawn'),
      );

      // Another client remembers the same consent again: the record names it with a newer grant.
      runtimeStore.update((state) => ({
        ...state,
        machineSettings: {
          ...settings,
          consents: settings.consents.map((consent) =>
            consent.kind === 'scan_harnesses'
              ? { ...consent, granted_at: '2026-12-30T08:00:00Z' }
              : consent,
          ),
        },
      }));

      await waitFor(() =>
        expect(screen.getByTestId('consent-row-scan_harnesses')).not.toHaveTextContent('Withdrawn'),
      );
      expect(screen.getByTestId('withdraw-scan_harnesses')).toBeInTheDocument();
    });

    it('keeps two withdrawn consents in the places their rows had', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: true,
        conflict: false,
        revision: 5,
      });
      // Each read after a withdrawal names one consent fewer.
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValueOnce({ ...settings, consents: settings.consents.slice(1) })
        .mockResolvedValue({ ...settings, consents: [] });
      render(SettingsView);
      await openTab('Consents');
      for (const kind of ['scan_harnesses', 'probe_harness_login']) {
        await fireEvent.click(await screen.findByTestId(`withdraw-${kind}`));
        await fireEvent.click(screen.getByTestId(`withdraw-confirm-${kind}`));
        await waitFor(() =>
          expect(screen.getByTestId(`consent-row-${kind}`)).toHaveTextContent('Withdrawn'),
        );
      }

      const rows = screen
        .getAllByTestId(/^consent-row-/)
        .map((row) => row.getAttribute('data-testid'));
      expect(rows).toEqual(['consent-row-scan_harnesses', 'consent-row-probe_harness_login']);
    });

    it('drops the result of an act when another tab is chosen', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: true,
        conflict: false,
        revision: 5,
      });
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      // The question in place: withdrawing is its second act.
      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));
      await waitFor(() =>
        expect(screen.getByTestId('settings-view')).toHaveTextContent('Withdrawn:'),
      );

      await openTab('Setup');

      expect(screen.getByTestId('settings-view')).not.toHaveTextContent('Withdrawn:');
    });

    it('drops the listener’s notice when the tab is left and opened again', async () => {
      vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue();
      render(SettingsView);
      await fireEvent.click(await screen.findByTestId('listener-off-button'));
      await waitFor(() =>
        expect(screen.getByTestId('listener-notice')).toHaveTextContent(
          'The network listener is off',
        ),
      );

      await openTab('Setup');
      await openTab('Access');

      expect(screen.getByTestId('listener-notice')).toHaveTextContent('');
    });
  });

  describe('renaming a device by the keyboard (WC-159)', () => {
    it('moves the focus into the field when the name is edited', async () => {
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );

      await waitFor(() => expect(screen.getByTestId('rename-input-dev-2')).toHaveFocus());
    });

    it('saves when the form of the name is submitted, as Enter does, and returns the focus to the row’s act', async () => {
      const rename = vi
        .spyOn(apiClient, 'renameDevice')
        .mockResolvedValue({ ...devices[1], label: 'iPad Oliver' });
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );
      const input = screen.getByTestId('rename-input-dev-2');
      await fireEvent.input(input, { target: { value: 'iPad Oliver' } });

      const form = input.closest('form');
      expect(form).not.toBeNull();
      expect(screen.getByTestId('save-rename-dev-2')).toHaveAttribute('type', 'submit');
      await fireEvent.submit(form as HTMLFormElement);

      await waitFor(() => expect(rename).toHaveBeenCalledWith('dev-2', 'iPad Oliver'));
      await waitFor(() =>
        expect(within(deviceRow('dev-2')).getByTestId('action-rename')).toHaveFocus(),
      );
    });

    it('saves on Enter, but not on the Enter that confirms a composition', async () => {
      const rename = vi
        .spyOn(apiClient, 'renameDevice')
        .mockResolvedValue({ ...devices[1], label: 'iPad Oliver' });
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );
      const input = screen.getByTestId('rename-input-dev-2');
      await fireEvent.input(input, { target: { value: 'iPad Oliver' } });

      await fireEvent.keyDown(input, { key: 'Enter', isComposing: true });
      expect(rename).not.toHaveBeenCalled();
      expect(screen.getByTestId('rename-input-dev-2')).toBeInTheDocument();

      await fireEvent.keyDown(input, { key: 'Enter' });
      await waitFor(() => expect(rename).toHaveBeenCalledWith('dev-2', 'iPad Oliver'));
    });

    it('cancels on Escape and returns the focus to the row’s act', async () => {
      const rename = vi.spyOn(apiClient, 'renameDevice');
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );
      const input = screen.getByTestId('rename-input-dev-2');
      await fireEvent.input(input, { target: { value: 'something else' } });

      await fireEvent.keyDown(input, { key: 'Escape' });

      await waitFor(() => expect(screen.queryByTestId('rename-input-dev-2')).toBeNull());
      expect(rename).not.toHaveBeenCalled();
      expect(deviceRow('dev-2')).toHaveTextContent('Safari on iPad');
      await waitFor(() =>
        expect(within(deviceRow('dev-2')).getByTestId('action-rename')).toHaveFocus(),
      );
    });

    it('says why Save cannot be used while the name is empty', async () => {
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );
      await fireEvent.input(screen.getByTestId('rename-input-dev-2'), { target: { value: '  ' } });

      const save = screen.getByTestId('save-rename-dev-2');
      // The act stays reachable by the keyboard and says its reason (Button, `aria-disabled`).
      expect(save).toHaveAttribute('aria-disabled', 'true');
      expect(deviceRow('dev-2')).toHaveTextContent('Enter a name first.');
    });
  });

  describe('lists keyed by what they show (WC-160)', () => {
    it('keeps the row of a device when a device before it is revoked', async () => {
      render(SettingsView);
      const second = await screen.findByTestId('device-row-dev-2');

      deliver('device.revoked', { device_id: 'dev-1' });
      await tick();

      expect(screen.queryByTestId('device-row-dev-1')).toBeNull();
      expect(deviceRow('dev-2')).toBe(second);
    });

    it('keeps the rows of the aspects, the tokens and the consents when one before them goes', async () => {
      render(SettingsView);
      const without = (change: Partial<MachineSettingsRecord>) =>
        runtimeStore.update((state) => ({ ...state, machineSettings: { ...settings, ...change } }));

      await openTab('Setup');
      const harness = (await screen.findByTestId('aspect-list')).querySelector(
        '[data-aspect="harness"]',
      );
      without({ aspects: settings.aspects.slice(1) });
      await tick();
      expect(screen.getByTestId('aspect-list').querySelector('[data-aspect="harness"]')).toBe(
        harness,
      );

      await openTab('Credentials');
      const providers = (await screen.findByTestId('aspect-list-credentials')).querySelector(
        '[data-aspect="providers"]',
      );
      const sonar = document.querySelector('[data-credential="sonar"]');
      without({
        aspects: settings.aspects.filter((aspect) => aspect.aspect !== 'store'),
        credentials: settings.credentials.slice(1),
      });
      await tick();
      expect(
        screen.getByTestId('aspect-list-credentials').querySelector('[data-aspect="providers"]'),
      ).toBe(providers);
      expect(document.querySelector('[data-credential="sonar"]')).toBe(sonar);

      await openTab('Consents');
      const probe = await waitFor(() => {
        const row = document.querySelector('[data-consent="probe_harness_login"]');
        expect(row).not.toBeNull();
        return row;
      });
      without({ consents: settings.consents.slice(1) });
      await tick();
      expect(document.querySelector('[data-consent="probe_harness_login"]')).toBe(probe);
    });
  });

  describe('labels and counts that follow (WC-161)', () => {
    it('names the section’s act in the language chosen while the page stands', async () => {
      render(SettingsView);
      await screen.findByTestId('devices-section-acts');

      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      await tick();

      const acts = screen.getByTestId('devices-section-acts');
      await fireEvent.click(within(acts).getByTestId('action-bar-overflow'));
      expect(await within(acts).findByTestId('action-revoke_others')).toHaveTextContent(
        'Entziehe allen anderen die Kopplung',
      );
    });

    it('counts and names in the dialog the devices the list holds now', async () => {
      render(SettingsView);
      await askToRevokeOthers();
      const dialog = await screen.findByTestId('confirm-dialog');
      expect(dialog).toHaveTextContent('Revoke 2 devices other than this one');

      deliver('device.revoked', { device_id: 'dev-3' });
      await tick();

      expect(dialog).toHaveTextContent('Revoke 1 device other than this one');
      expect(dialog).not.toHaveTextContent('Chrome on build-box');
      expect(dialog).toHaveTextContent('It is signed out at once');
    });
  });

  describe('the error of an act (WC-147, the same pattern in the view)', () => {
    it('says the sentence of the error when a rename fails with a code the catalogue knows', async () => {
      vi.spyOn(apiClient, 'renameDevice').mockRejectedValue(new ClientError('timeout'));
      render(SettingsView);
      await fireEvent.click(
        within(await screen.findByTestId('device-row-dev-2')).getByTestId('action-rename'),
      );
      await fireEvent.input(screen.getByTestId('rename-input-dev-2'), {
        target: { value: 'iPad Oliver' },
      });
      await fireEvent.submit(
        screen.getByTestId('rename-input-dev-2').closest('form') as HTMLFormElement,
      );

      const alert = await screen.findByRole('alert');
      expect(alert).not.toHaveTextContent('The device could not be renamed.');
      expect(alert.textContent?.trim().length).toBeGreaterThan(0);
    });
  });

  it('binds the rule of the rename field to the view’s own element (WC-274)', () => {
    const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));

    expect(sheet).not.toMatch(/(^|[{}])\s*:global\(\.rename-input\)\s*\{/);
    expect(sheet).toMatch(/\.rename-inline\s+:global\(\.rename-input\)\s*\{/);
  });
});
