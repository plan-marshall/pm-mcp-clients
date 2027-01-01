import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import SettingsView from './SettingsView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord, type PairedDevice } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * What an act of the settings page touches, and what the page follows while it stands
 * (PLAN-UI3-27, deliverable 3): a withdrawal takes the one consent its row names, the devices and
 * the network listener follow their events, a conflict and a failure stand with the part they
 * belong to, and a figure the contract refuses is said at its field.
 */

const settings: MachineSettingsRecord = {
  revision: 4,
  aspects: [{ aspect: 'language', step: 1, summary: 'Deutsch, models English', current: 'de' }],
  language_interface: 'de',
  language_model: 'en',
  documents_mode: 'ask',
  cleanup_durations: {
    plans_after_days: 30,
    epics_after_days: 60,
    logs_after_days: 14,
    reports_after_days: 90,
    unenrolled_after_days: -1,
    remind_after_days: 3,
  },
  plan_defaults: {
    landing: 'landing.pull-request',
    method: 'method.test-first',
    asking: 'ask.key-points',
  },
  consents: [
    {
      // A record of a runtime that names no id: it cannot be addressed.
      kind: 'scan_harnesses',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-12T09:00:00Z',
      channel: 'terminal',
    },
    {
      consent_id: 'con-clients',
      kind: 'inspect_checkout',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-13T09:10:00Z',
      channel: 'terminal',
      project: 'pm-mcp-clients',
    },
    {
      consent_id: 'con-core',
      kind: 'inspect_checkout',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-14T09:10:00Z',
      channel: 'Firefox on mbp-oliver',
      project: 'pm-mcp-core',
    },
  ],
  credentials: [],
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
];

/** A device that pairs while the page stands. */
const PAIRED = { device_id: 'dev-3', label: 'Chrome on Pixel', paired_from: 'lan' };

/** A write the runtime applies. */
const APPLIED = { applied: true, conflict: false, revision: 5 };

/** Sends an event of the runtime to the page, as the stream does. */
let deliver: (event: string, data: unknown) => void = () => {};

/**
 * @param name the visible label of the tab
 */
async function openTab(name: string): Promise<void> {
  await fireEvent.click(screen.getByRole('tab', { name }));
}

/**
 * @param tab the tab the page opens on
 */
function show(tab: string): void {
  runtimeStore.update((s) => ({ ...s, objectTab: tab }));
  render(SettingsView);
}

/**
 * @param kind the kind of a consent
 * @param project its project, for a kind of a project
 * @returns the row of that one consent: two projects share the kind, never the row
 */
async function consentRow(kind: string, project = ''): Promise<HTMLElement> {
  return waitFor(() => {
    const row = document.querySelector<HTMLElement>(`[data-consent-row="${kind}|${project}"]`);
    if (!row) throw new Error(`no row for ${kind} ${project}`);
    return row;
  });
}

/** Opens the question of _Revoke all others_. */
async function askRevokeOthers(): Promise<HTMLElement> {
  const acts = await screen.findByTestId('devices-section-acts');
  await fireEvent.click(within(acts).getByTestId('action-bar-overflow'));
  await fireEvent.click(await within(acts).findByTestId('action-revoke_others'));
  return screen.findByTestId('confirm-dialog');
}

/**
 * Opens the question that revokes one device.
 *
 * @param id the device
 */
async function askRevoke(id: string): Promise<HTMLElement> {
  const row = await screen.findByTestId(`device-row-${id}`);
  await fireEvent.click(within(row).getByTestId('action-bar-overflow'));
  await fireEvent.click(await within(row).findByTestId('action-revoke'));
  return screen.findByTestId('confirm-dialog');
}

describe('what an act of the settings page touches (PLAN-UI3-27)', () => {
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
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue(devices);
    vi.spyOn(apiClient, 'getDeviceId').mockReturnValue('dev-1');
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      status: 'ready',
      web: { enabled: true, lan: true, port: 7420 },
    });
  });

  describe('withdrawing one consent of a kind two projects remembered', () => {
    it('sends the id of the row’s consent, and leaves the other project’s in the list', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({
          ...settings,
          revision: 5,
          consents: settings.consents.filter((consent) => consent.consent_id !== 'con-core'),
        });
      show('consents');
      const core = await consentRow('inspect_checkout', 'pm-mcp-core');

      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));

      await waitFor(() => expect(withdrawn).toHaveBeenCalledWith('con-core'));
      expect(withdrawn).toHaveBeenCalledTimes(1);
      // The kind is no address: nothing is written under it.
      expect(update).not.toHaveBeenCalled();
      await waitFor(() =>
        expect(core).toHaveTextContent('Withdrawn: you will be asked again next time.'),
      );
      const clients = await consentRow('inspect_checkout', 'pm-mcp-clients');
      expect(clients).toHaveTextContent('pm-mcp-clients');
      expect(clients).not.toHaveTextContent('Withdrawn');
      expect(within(clients).getByRole('button', { name: 'Withdraw' })).not.toHaveAttribute(
        'aria-disabled',
      );
    });

    it('offers no withdrawal for a consent the runtime names no id for, and says why', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      show('consents');
      const row = await consentRow('scan_harnesses');

      const act = within(row).getByRole('button', { name: 'Withdraw' });
      await fireEvent.click(act);

      expect(act).toHaveAttribute('aria-disabled', 'true');
      expect(act).toHaveAccessibleDescription(
        'This consent cannot be withdrawn from here: the runtime names no id for it.',
      );
      expect(row).not.toHaveTextContent('Withdraw "look for harnesses"?');
      expect(withdrawn).not.toHaveBeenCalled();
    });

    it('says in the row that a consent was not withdrawn when the runtime refuses its id', async () => {
      vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(new Error('target_not_found'));
      show('consents');
      const core = await consentRow('inspect_checkout', 'pm-mcp-core');
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));

      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));

      await waitFor(() => expect(core).toHaveTextContent('The change was not saved.'));
      expect(within(core).getByRole('button', { name: 'Keep it' })).toBeInTheDocument();
    });
  });

  describe('the devices while the page stands', () => {
    it('shows a device that is paired meanwhile', async () => {
      show('access');
      await screen.findByTestId('device-row-dev-2');

      deliver('device.paired', PAIRED);

      expect(await screen.findByTestId('device-row-dev-3')).toHaveTextContent('Chrome on Pixel');
      expect(screen.getByTestId('devices-summary')).toHaveTextContent('3 devices');
    });

    it('names a device paired while Revoke all others is asked, before it can be confirmed', async () => {
      const revokeOthers = vi.spyOn(apiClient, 'revokeOtherDevices').mockResolvedValue();
      show('access');
      const dialog = await askRevokeOthers();
      expect(dialog).toHaveTextContent('This device is revoked: Safari on iPad.');

      deliver('device.paired', PAIRED);

      await waitFor(() =>
        expect(dialog).toHaveTextContent(
          'These devices are revoked: Safari on iPad, Chrome on Pixel.',
        ),
      );
      expect(dialog).toHaveTextContent('Revoke 2 devices other than this one');
      // The question was not confirmed for a device it did not name.
      expect(revokeOthers).not.toHaveBeenCalled();
    });

    it('says a failed revocation in the dialogue that asked for it', async () => {
      vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new Error('conflict'));
      show('access');
      const dialog = await askRevoke('dev-2');

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      const failure = await within(dialog).findByRole('alert');
      expect(failure).not.toHaveTextContent(/^$/);
      // The sentence stands once, in the dialogue: the page behind it says nothing.
      expect(screen.getAllByText(failure.textContent ?? '')).toHaveLength(1);
      expect(screen.getByTestId('device-row-dev-2')).toBeInTheDocument();
    });

    it('says a failed Revoke all others in its dialogue too', async () => {
      vi.spyOn(apiClient, 'revokeOtherDevices').mockRejectedValue(new Error('conflict'));
      show('access');
      const dialog = await askRevokeOthers();
      await fireEvent.input(screen.getByTestId('confirm-dialog-input'), {
        target: { value: 'Firefox on mbp-oliver' },
      });

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      const failure = await within(dialog).findByRole('alert');
      expect(screen.getAllByText(failure.textContent ?? '')).toHaveLength(1);
    });

    it('takes the failure of a revocation away when its dialogue is asked again', async () => {
      vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new Error('conflict'));
      show('access');
      const dialog = await askRevoke('dev-2');
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await within(dialog).findByRole('alert');
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

      const again = await askRevoke('dev-2');

      expect(within(again).queryByRole('alert')).toBeNull();
    });
  });

  describe('renaming a device while its save runs', () => {
    /** A save of a name the test answers itself. */
    function heldRename(): { answer: (label: string) => void } {
      let settle: (device: PairedDevice) => void = () => {};
      vi.spyOn(apiClient, 'renameDevice').mockImplementation(
        (deviceId) =>
          new Promise<PairedDevice>((resolve) => {
            settle = resolve;
            void deviceId;
          }),
      );
      return { answer: (label) => settle({ ...devices[1], label }) };
    }

    /** Opens the name of the iPad, types another and presses Save. */
    async function saveAnotherName(): Promise<HTMLElement> {
      const row = await screen.findByTestId('device-row-dev-2');
      await fireEvent.click(within(row).getByTestId('action-rename'));
      const input = screen.getByTestId('rename-input-dev-2');
      await fireEvent.input(input, { target: { value: 'iPad Oliver' } });
      await fireEvent.click(screen.getByTestId('save-rename-dev-2'));
      return input;
    }

    it('holds Escape and Cancel until the save has answered: neither says the name was given up', async () => {
      const held = heldRename();
      show('access');
      const input = await saveAnotherName();

      await fireEvent.keyDown(input, { key: 'Escape' });

      // The name is on its way: the field stays, so the row does not show the old name as kept.
      expect(screen.getByTestId('rename-input-dev-2')).toBeInTheDocument();
      const cancel = within(screen.getByTestId('device-row-dev-2')).getByRole('button', {
        name: 'Cancel',
      });
      expect(cancel).toBeDisabled();
      await fireEvent.click(cancel);
      expect(screen.getByTestId('rename-input-dev-2')).toBeInTheDocument();
      held.answer('iPad Oliver');
      await waitFor(() => expect(screen.queryByTestId('rename-input-dev-2')).toBeNull());
      expect(screen.getByTestId('device-row-dev-2')).toHaveTextContent('iPad Oliver');
    });

    it('leaves the name of another row open when the save of the first answers', async () => {
      const held = heldRename();
      show('access');
      await saveAnotherName();
      await fireEvent.click(
        within(screen.getByTestId('device-row-dev-1')).getByTestId('action-rename'),
      );
      expect(screen.getByTestId('rename-input-dev-1')).toBeInTheDocument();

      held.answer('iPad Oliver');

      await waitFor(() =>
        expect(screen.getByTestId('device-row-dev-2')).toHaveTextContent('iPad Oliver'),
      );
      expect(screen.getByTestId('rename-input-dev-1')).toBeInTheDocument();
    });
  });

  describe('the network listener while the page stands', () => {
    it('follows the listener when it is turned off and on elsewhere', async () => {
      show('access');
      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.'),
      );

      deliver('listener.changed', { listener: 'lan', state: 'closed', port: 7420 });

      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: off.'),
      );
      expect(screen.getByTestId('devices-summary')).toHaveTextContent('network listener off');
      expect(screen.queryByTestId('listener-off-button')).toBeNull();

      deliver('listener.changed', { listener: 'lan', state: 'open', port: 7420 });

      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.'),
      );
      expect(screen.getByTestId('listener-off-button')).toBeInTheDocument();
    });

    it('takes the state of the listener from the event where the status could not be read', async () => {
      vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new ClientError('timeout'));
      show('access');
      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent(
          'Network listener: unknown.',
        ),
      );

      deliver('listener.changed', { listener: 'lan', state: 'open', port: 7420 });

      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.'),
      );
    });

    it('leaves the line alone for a listener that is not the network’s', async () => {
      show('access');
      await waitFor(() =>
        expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.'),
      );

      deliver('listener.changed', { listener: 'loopback', state: 'closed', port: 7421 });

      // The devices follow the next event: by then the line would have changed.
      deliver('device.paired', PAIRED);
      await screen.findByTestId('device-row-dev-3');
      expect(screen.getByTestId('listener-status')).toHaveTextContent('Network listener: on.');
    });

    it('offers to keep the listener on, in the words of its own question', async () => {
      const originalLocation = window.location;
      Object.defineProperty(window, 'location', {
        writable: true,
        value: { ...originalLocation, hostname: 'mbp-oliver.local' },
      });
      try {
        show('access');
        await fireEvent.click(await screen.findByTestId('listener-off-button'));

        const dialog = await screen.findByTestId('confirm-dialog');

        expect(within(dialog).getByTestId('confirm-dialog-cancel')).toHaveTextContent('Keep it on');
      } finally {
        Object.defineProperty(window, 'location', { writable: true, value: originalLocation });
      }
    });

    it('offers to keep the listener on in German too: Lass ihn an', async () => {
      const originalLocation = window.location;
      Object.defineProperty(window, 'location', {
        writable: true,
        value: { ...originalLocation, hostname: 'mbp-oliver.local' },
      });
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      try {
        show('access');
        await fireEvent.click(await screen.findByTestId('listener-off-button'));

        const dialog = await screen.findByTestId('confirm-dialog');

        expect(within(dialog).getByTestId('confirm-dialog-cancel')).toHaveTextContent(
          'Lass ihn an',
        );
      } finally {
        Object.defineProperty(window, 'location', { writable: true, value: originalLocation });
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });
  });

  describe('a setting changed elsewhere', () => {
    it('aims the next Save at the revision another setting moved, where this form’s value stood', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      show('setup');
      await screen.findByTestId('save-documents');

      // The store reads the record again on `settings.changed`: the terminal changed the language.
      runtimeStore.update((s) => ({
        ...s,
        machineSettings: { ...settings, revision: 5, language_interface: 'en' },
      }));
      await fireEvent.click(screen.getByLabelText(/^Move/));
      await fireEvent.click(screen.getByTestId('save-documents'));

      await waitFor(() => expect(update).toHaveBeenCalledWith('documents_mode', 'move', 5));
    });

    it('keeps the revision it read where the other client changed the value of this form', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      show('setup');
      await screen.findByTestId('save-documents');

      runtimeStore.update((s) => ({
        ...s,
        machineSettings: { ...settings, revision: 5, documents_mode: 'copy' },
      }));
      await fireEvent.click(screen.getByLabelText(/^Move/));
      await fireEvent.click(screen.getByTestId('save-documents'));

      // The page showed a value the runtime no longer holds: its write is a conflict, as it was.
      await waitFor(() => expect(update).toHaveBeenCalledWith('documents_mode', 'move', 4));
    });

    it('aims the documents Save at a retention changed elsewhere: each form compares its own value', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      show('setup');
      await screen.findByTestId('save-documents');

      runtimeStore.update((s) => ({
        ...s,
        machineSettings: {
          ...settings,
          revision: 5,
          cleanup_durations: { ...settings.cleanup_durations, plans_after_days: 60 },
        },
      }));
      await fireEvent.click(screen.getByLabelText(/^Move/));
      await fireEvent.click(screen.getByTestId('save-documents'));

      // The documents mode did not change: its save takes the new revision and is no conflict.
      await waitFor(() => expect(update).toHaveBeenCalledWith('documents_mode', 'move', 5));
    });

    it('aims the retention Save at a documents mode changed elsewhere: each form compares its own value', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      show('retention');
      const field = await screen.findByTestId('cleanup-days');

      runtimeStore.update((s) => ({
        ...s,
        machineSettings: { ...settings, revision: 5, documents_mode: 'copy' },
      }));
      await fireEvent.input(field, { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      // The retention did not change up there: its save takes the new revision and is no conflict.
      await waitFor(() =>
        expect(update).toHaveBeenCalledWith(
          'cleanup_durations',
          expect.stringContaining('"plans_after_days":45'),
          5,
        ),
      );
    });

    it('shows a conflict of the retention in its form, and on no other tab', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: false,
        conflict: true,
        revision: 5,
        current_value: JSON.stringify({ ...settings.cleanup_durations, plans_after_days: 60 }),
      });
      show('retention');
      const field = await screen.findByTestId('cleanup-days');
      await fireEvent.input(field, { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      const conflict = await screen.findByTestId('conflict-dialog');

      expect(screen.getByTestId('cleanup-section')).toContainElement(conflict);
      await openTab('Setup');
      expect(screen.queryByTestId('conflict-dialog')).toBeNull();
      // The question is the form's: it stands there again when its tab is opened.
      await openTab('Retention');
      expect(
        within(screen.getByTestId('cleanup-section')).getByTestId('conflict-dialog'),
      ).toBeInTheDocument();
    });

    it('shows a conflict of the documents mode in its form', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: false,
        conflict: true,
        revision: 5,
        current_value: 'copy',
      });
      show('setup');
      await screen.findByTestId('save-documents');
      await fireEvent.click(screen.getByLabelText(/^Move/));
      await fireEvent.click(screen.getByTestId('save-documents'));

      const conflict = await screen.findByTestId('conflict-dialog');

      expect(screen.getByTestId('documents-section')).toContainElement(conflict);
    });
  });

  describe('a token typed in the dialogue of the Credentials tab (deliverable 2)', () => {
    /** The record with one token kept, which Rotate asks a new secret for. */
    const withToken: MachineSettingsRecord = {
      ...settings,
      credentials: [
        {
          key: 'github',
          provider: 'GitHub',
          kind: 'fine-grained',
          expires_in_days: 9,
          expired: false,
        },
      ],
    };

    /** Opens _Rotate_ of the token and types a secret into its field. */
    async function typeToken(): Promise<HTMLElement> {
      await fireEvent.click(await screen.findByTestId('rotate-github'));
      const field = screen.getByTestId('rotate-secret');
      await fireEvent.input(field, { target: { value: 'ghp_typed' } });
      return field;
    }

    beforeEach(() => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(withToken);
    });

    it('empties the field when the store is refused, and says the refusal', async () => {
      vi.spyOn(apiClient, 'setCredential').mockRejectedValue(
        new Error('credential_store_unavailable'),
      );
      show('credentials');
      const field = await typeToken();

      await fireEvent.click(screen.getByTestId('rotate-save'));

      expect(await screen.findByTestId('rotate-error')).not.toBeEmptyDOMElement();
      expect(field).toHaveValue('');
    });

    it('says why Store the new token cannot run while nothing is typed', async () => {
      show('credentials');
      await fireEvent.click(await screen.findByTestId('rotate-github'));

      const store = screen.getByTestId('rotate-save');

      expect(store).toHaveAttribute('aria-disabled', 'true');
      expect(store).toHaveAccessibleDescription('Enter the token first.');
    });

    it.each([
      ['Back to the settings', () => fireEvent.click(screen.getByTestId('rotate-cancel'))],
      ['Escape', () => fireEvent.keyDown(window, { key: 'Escape' })],
    ])('drops what was typed on %s, without a question', async (_way, leave) => {
      show('credentials');
      await typeToken();

      await leave();

      await waitFor(() => expect(screen.queryByTestId('rotate-modal')).toBeNull());
      expect(screen.queryByRole('alertdialog')).toBeNull();
      await fireEvent.click(screen.getByTestId('rotate-github'));
      expect(screen.getByTestId('rotate-secret')).toHaveValue('');
    });

    it('closes the dialogue and drops what was typed when the tab is left', async () => {
      show('credentials');
      await typeToken();

      // The address moves the page to another tab, as Back and a link do.
      runtimeStore.update((s) => ({ ...s, objectTab: 'setup' }));

      await waitFor(() => expect(screen.queryByTestId('rotate-modal')).toBeNull());
      runtimeStore.update((s) => ({ ...s, objectTab: 'credentials' }));
      await fireEvent.click(await screen.findByTestId('rotate-github'));
      expect(screen.getByTestId('rotate-secret')).toHaveValue('');
    });

    it('keeps the token out of the browser’s storage and the address', async () => {
      vi.spyOn(apiClient, 'setCredential').mockRejectedValue(new ClientError('timeout'));
      show('credentials');
      await typeToken();
      await fireEvent.click(screen.getByTestId('rotate-save'));
      await screen.findByTestId('rotate-error');

      const kept = JSON.stringify([
        { ...localStorage },
        { ...sessionStorage },
        window.location.href,
        window.history.state,
      ]);

      expect(kept).not.toContain('ghp_typed');
    });
  });

  describe('the reminder (0 days)', () => {
    it('says the minimum at the field and keeps the figure that was typed', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      show('retention');
      const field = await screen.findByTestId('cleanup-remind-days');

      await fireEvent.input(field, { target: { value: '0' } });
      await fireEvent.change(field);
      await fireEvent.blur(field);

      // The field does not turn the 0 into a 1 without a word.
      expect(field).toHaveValue(0);
      expect(field).toHaveAttribute('aria-invalid', 'true');
      const error = within(screen.getByTestId('cleanup-form')).getByRole('alert');
      expect(error).toHaveTextContent('At least 1 day.');
      expect(field).toHaveAttribute('aria-describedby', error.id);
      const save = screen.getByTestId('save-cleanup');
      expect(save).toHaveAttribute('aria-disabled', 'true');
      await fireEvent.click(save);
      expect(update).not.toHaveBeenCalled();
    });
  });
});
