import { describe, it, expect, vi, beforeEach } from 'vitest';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import SettingsView from './SettingsView.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord, type PairedDevice } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * What the reviews of PLAN-UI3-27 found in the settings page: an act confirms what the page shows
 * at that moment, a dialogue that is saving stays until the answer, and an id or an event the
 * runtime serves is taken only in the form the page can address.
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

/** Sends an event of the runtime to the page, as the stream does. */
let deliver: (event: string, data: unknown) => void = () => {};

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

/** The name the question of _Revoke all others_ asks for. */
const THIS_DEVICE = 'Firefox on mbp-oliver';

/** A request the test answers itself. */
function held<T>(): {
  promise: Promise<T>;
  resolve: (value: T) => void;
  reject: (e: Error) => void;
} {
  let resolve: (value: T) => void = () => {};
  let reject: (e: Error) => void = () => {};
  const promise = new Promise<T>((res, rej) => {
    resolve = res;
    reject = rej;
  });
  return { promise, resolve, reject };
}

describe('the findings of the reviews in the settings page (PLAN-UI3-27)', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    localStorage.setItem('pm_device_label', THIS_DEVICE);
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: THIS_DEVICE,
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

  describe('Revoke all others', () => {
    /** Types the name the question asks for. */
    async function typeName(): Promise<HTMLElement> {
      const input = screen.getByTestId('confirm-dialog-input');
      await fireEvent.input(input, { target: { value: THIS_DEVICE } });
      return input;
    }

    it('reads the list again after the revocation, so a device paired while it ran keeps its row', async () => {
      const revoke = held<void>();
      vi.spyOn(apiClient, 'revokeOtherDevices').mockReturnValue(revoke.promise);
      const read = vi
        .spyOn(apiClient, 'getDevices')
        .mockResolvedValueOnce(devices)
        .mockResolvedValue([devices[0], { ...devices[1], ...PAIRED }]);
      show('access');
      await askRevokeOthers();
      await typeName();
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      // The runtime revoked the others it held when the request arrived: this one came after.
      deliver('device.paired', PAIRED);
      revoke.resolve();

      await waitFor(() => expect(read).toHaveBeenCalledTimes(2));
      expect(await screen.findByTestId('device-row-dev-3')).toHaveTextContent('Chrome on Pixel');
      expect(screen.queryByTestId('device-row-dev-2')).toBeNull();
      expect(screen.queryByTestId('confirm-dialog')).toBeNull();
    });

    it('reads once more when an event changed the list while that read ran', async () => {
      vi.spyOn(apiClient, 'revokeOtherDevices').mockResolvedValue();
      const second = held<PairedDevice[]>();
      const read = vi
        .spyOn(apiClient, 'getDevices')
        .mockResolvedValueOnce(devices)
        .mockReturnValueOnce(second.promise)
        .mockResolvedValue([devices[0], { ...devices[1], ...PAIRED }]);
      show('access');
      await askRevokeOthers();
      await typeName();
      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(read).toHaveBeenCalledTimes(2));

      // The event of the revocation arrives while the list is read: that answer is not taken.
      deliver('device.revoked', { device_id: 'dev-2' });
      second.resolve([devices[0]]);

      await waitFor(() => expect(read).toHaveBeenCalledTimes(3));
      expect(await screen.findByTestId('device-row-dev-3')).toBeInTheDocument();
    });

    it('takes the typed name back when a device is paired while the question stands', async () => {
      const revokeOthers = vi.spyOn(apiClient, 'revokeOtherDevices').mockResolvedValue();
      show('access');
      const dialog = await askRevokeOthers();
      const input = await typeName();
      expect(screen.getByTestId('confirm-dialog-confirm')).not.toBeDisabled();

      deliver('device.paired', PAIRED);

      await waitFor(() => expect(dialog).toHaveTextContent('Safari on iPad, Chrome on Pixel.'));
      // The name was typed for the list before: the list that is shown now is confirmed anew.
      expect(input).toHaveValue('');
      const confirm = screen.getByTestId('confirm-dialog-confirm');
      await fireEvent.click(confirm);
      expect(revokeOthers).not.toHaveBeenCalled();
      await typeName();
      await fireEvent.click(confirm);
      await waitFor(() => expect(revokeOthers).toHaveBeenCalledTimes(1));
    });

    it('keeps the typed name while a device is only renamed', async () => {
      show('access');
      await askRevokeOthers();
      const input = await typeName();

      deliver('device.renamed', { device_id: 'dev-2', label: 'iPad Oliver' });

      await waitFor(() =>
        expect(screen.getByTestId('confirm-dialog')).toHaveTextContent('iPad Oliver'),
      );
      expect(input).toHaveValue(THIS_DEVICE);
    });
  });

  describe('an event whose fields are no strings', () => {
    it('adds no row for a paired device whose id or label is no string', async () => {
      show('access');
      await screen.findByTestId('device-row-dev-2');

      deliver('device.paired', { device_id: 7, label: 'Seven' });
      deliver('device.paired', { device_id: 'dev-9', label: { text: 'Nine' } });
      deliver('device.paired', PAIRED);

      await screen.findByTestId('device-row-dev-3');
      expect(screen.getByTestId('devices-summary')).toHaveTextContent('3 devices');
      expect(screen.queryByTestId('device-row-dev-9')).toBeNull();
    });

    it('keeps the name of a device whose renaming names no string', async () => {
      show('access');
      await screen.findByTestId('device-row-dev-2');

      deliver('device.renamed', { device_id: 'dev-2', label: { text: 'Nine' } });
      deliver('device.paired', PAIRED);

      await screen.findByTestId('device-row-dev-3');
      expect(screen.getByTestId('device-row-dev-2')).toHaveTextContent('Safari on iPad');
    });
  });

  describe('the devices are read before an act (PLAN-UI3-31)', () => {
    it('offers no Revoke all others over a list that was not read, and lists both devices once it is read', async () => {
      const read = vi
        .spyOn(apiClient, 'getDevices')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockResolvedValue([...devices, { ...devices[1], ...PAIRED }]);
      show('access');
      const section = await screen.findByTestId('paired-devices-section');
      await within(section).findByText('The request took too long');

      deliver('device.paired', PAIRED);
      await tick();

      // The event added a row, but the list was never read: no act may revoke others over it.
      expect(within(section).queryByTestId('devices-section-acts')).toBeNull();

      await fireEvent.click(within(section).getByRole('button', { name: 'Try again' }));

      expect(await screen.findByTestId('device-row-dev-3')).toHaveTextContent('Chrome on Pixel');
      expect(screen.getByTestId('device-row-dev-2')).toBeInTheDocument();
      expect(screen.getByTestId('devices-section-acts')).toBeInTheDocument();
      expect(read).toHaveBeenCalledTimes(2);
    });

    it('reads again when an event arrives while Try again is reading, keeping the whole list', async () => {
      const retry = held<PairedDevice[]>();
      const full = [...devices, { ...devices[1], ...PAIRED }];
      const read = vi
        .spyOn(apiClient, 'getDevices')
        .mockResolvedValueOnce(devices)
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockReturnValueOnce(retry.promise)
        .mockResolvedValue(full);
      vi.spyOn(apiClient, 'revokeDevice').mockRejectedValue(new ClientError('timeout'));
      show('access');
      await screen.findByTestId('device-row-dev-2');

      // A revoke that lost its answer reads the list again, and that read fails.
      const row = screen.getByTestId('device-row-dev-2');
      await fireEvent.click(within(row).getByTestId('action-bar-overflow'));
      await fireEvent.click(await within(row).findByTestId('action-revoke'));
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      const section = screen.getByTestId('paired-devices-section');
      await within(section).findByText('The request took too long');
      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

      // Try again is under way when a device pairs: the answer is taken and read once more.
      await fireEvent.click(within(section).getByRole('button', { name: 'Try again' }));
      await waitFor(() => expect(read).toHaveBeenCalledTimes(3));
      deliver('device.paired', PAIRED);
      retry.resolve(full);

      await waitFor(() => expect(read).toHaveBeenCalledTimes(4));
      expect(await screen.findByTestId('device-row-dev-2')).toBeInTheDocument();
      expect(screen.getByTestId('device-row-dev-3')).toBeInTheDocument();
    });
  });

  describe('a name opened in another row while the first is saved', () => {
    /** Saves another name for the iPad with a request the test answers, and opens this device's. */
    async function saveOneOpenAnother(): Promise<{
      answer: () => void;
      rename: ReturnType<typeof vi.spyOn>;
      input: HTMLElement;
    }> {
      const first = held<PairedDevice>();
      const rename = vi
        .spyOn(apiClient, 'renameDevice')
        .mockReturnValueOnce(first.promise)
        .mockResolvedValue({ ...devices[0], label: 'Fox' });
      show('access');
      const row = await screen.findByTestId('device-row-dev-2');
      await fireEvent.click(within(row).getByTestId('action-rename'));
      await fireEvent.input(screen.getByTestId('rename-input-dev-2'), {
        target: { value: 'iPad Oliver' },
      });
      await fireEvent.click(screen.getByTestId('save-rename-dev-2'));
      await fireEvent.click(
        within(screen.getByTestId('device-row-dev-1')).getByTestId('action-rename'),
      );
      return {
        answer: () => first.resolve({ ...devices[1], label: 'iPad Oliver' }),
        rename,
        input: screen.getByTestId('rename-input-dev-1'),
      };
    }

    it('gives the second row’s name up on Escape', async () => {
      const { input } = await saveOneOpenAnother();

      await fireEvent.keyDown(input, { key: 'Escape' });

      await waitFor(() => expect(screen.queryByTestId('rename-input-dev-1')).toBeNull());
    });

    it('saves the second row’s name on Enter', async () => {
      const { input, rename } = await saveOneOpenAnother();
      await fireEvent.input(input, { target: { value: 'Fox' } });

      await fireEvent.keyDown(input, { key: 'Enter' });

      await waitFor(() => expect(rename).toHaveBeenCalledWith('dev-1', 'Fox'));
      await waitFor(() => expect(screen.getByTestId('device-row-dev-1')).toHaveTextContent('Fox'));
    });
  });

  describe('a consent and its id', () => {
    it.each(['.', '..', ''])(
      'offers no withdrawal for a consent whose id is "%s": it is no address of one record',
      async (id) => {
        const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
        vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
          ...settings,
          consents: [{ ...settings.consents[2], consent_id: id }],
        });
        show('consents');
        const row = await consentRow('inspect_checkout', 'pm-mcp-core');

        const act = within(row).getByRole('button', { name: 'Withdraw' });
        await fireEvent.click(act);

        expect(act).toHaveAttribute('aria-disabled', 'true');
        expect(act).toHaveAccessibleDescription(
          'This consent cannot be withdrawn from here: the runtime names no id for it.',
        );
        expect(withdrawn).not.toHaveBeenCalled();
      },
    );

    it('reads again and shows as withdrawn a consent the runtime no longer holds (404)', async () => {
      vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(
        Object.assign(new Error('target_not_found'), { status: 404 }),
      );
      const read = vi
        .spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({
          ...settings,
          revision: 5,
          consents: settings.consents.slice(0, 2),
        });
      show('consents');
      const core = await consentRow('inspect_checkout', 'pm-mcp-core');
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));

      await waitFor(() => expect(core).toHaveTextContent('Withdrawn'));
      expect(read).toHaveBeenCalledTimes(2);
    });

    it('asks for the one record of two that share kind and project', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
        ...settings,
        consents: [
          { ...settings.consents[2], consent_id: 'con-a' },
          { ...settings.consents[2], consent_id: 'con-b', granted_at: '2026-10-15T09:10:00Z' },
        ],
      });
      show('consents');
      await consentRow('inspect_checkout', 'pm-mcp-core');
      const rows = Array.from(
        document.querySelectorAll<HTMLElement>('[data-consent-row="inspect_checkout|pm-mcp-core"]'),
      );
      expect(rows).toHaveLength(2);

      await fireEvent.click(within(rows[1]).getByRole('button', { name: 'Withdraw' }));

      // The question stands in the row that was asked, and the other keeps its act.
      expect(within(rows[1]).getByRole('button', { name: 'Keep it' })).toBeInTheDocument();
      expect(within(rows[0]).queryByRole('button', { name: 'Keep it' })).toBeNull();
      await fireEvent.click(within(rows[1]).getByRole('button', { name: 'Withdraw' }));
      await waitFor(() => expect(withdrawn).toHaveBeenCalledWith('con-b'));
      expect(withdrawn).toHaveBeenCalledTimes(1);
    });
  });

  describe('a withdrawn consent that is granted again under a new id', () => {
    /** Withdraws the consent of pm-mcp-core, which the next read no longer names. */
    async function withdrawCore(): Promise<void> {
      vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({ ...settings, revision: 5, consents: settings.consents.slice(0, 2) });
      show('consents');
      const core = await consentRow('inspect_checkout', 'pm-mcp-core');
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));
      await fireEvent.click(within(core).getByRole('button', { name: 'Withdraw' }));
      await waitFor(() => expect(core).toHaveTextContent('Withdrawn'));
    }

    it('shows the one row of the consent as remembered again', async () => {
      await withdrawCore();

      // Another client remembers it again: the record names it anew, under another id.
      runtimeStore.update((state) => ({
        ...state,
        machineSettings: {
          ...settings,
          revision: 6,
          consents: [
            ...settings.consents.slice(0, 2),
            {
              ...settings.consents[2],
              consent_id: 'con-core-2',
              granted_at: '2026-12-30T08:00:00Z',
            },
          ],
        },
      }));

      await waitFor(() =>
        expect(
          document.querySelector('[data-consent-row="inspect_checkout|pm-mcp-core"]'),
        ).not.toHaveTextContent('Withdrawn'),
      );
      expect(
        document.querySelectorAll('[data-consent-row="inspect_checkout|pm-mcp-core"]'),
      ).toHaveLength(1);
    });

    it('shows one withdrawn row when the consent granted again is withdrawn again', async () => {
      await withdrawCore();
      runtimeStore.update((state) => ({
        ...state,
        machineSettings: {
          ...settings,
          revision: 6,
          consents: [
            ...settings.consents.slice(0, 2),
            {
              ...settings.consents[2],
              consent_id: 'con-core-2',
              granted_at: '2026-12-30T08:00:00Z',
            },
          ],
        },
      }));
      const selector = '[data-consent-row="inspect_checkout|pm-mcp-core"]';
      await waitFor(() =>
        expect(document.querySelector(selector)).not.toHaveTextContent('Withdrawn'),
      );
      const again = document.querySelector<HTMLElement>(selector)!;

      await fireEvent.click(within(again).getByRole('button', { name: 'Withdraw' }));
      await fireEvent.click(within(again).getByRole('button', { name: 'Withdraw' }));

      await waitFor(() => expect(document.querySelector(selector)).toHaveTextContent('Withdrawn'));
      expect(apiClient.withdrawConsent).toHaveBeenLastCalledWith('con-core-2');
      expect(document.querySelectorAll(selector)).toHaveLength(1);
    });

    it('keeps the withdrawn row beside another record of its kind and project that stood there before', async () => {
      const twice = {
        ...settings,
        consents: [
          { ...settings.consents[2], consent_id: 'con-a' },
          { ...settings.consents[2], consent_id: 'con-b', granted_at: '2026-10-15T09:10:00Z' },
        ],
      };
      vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(twice)
        .mockResolvedValue({ ...twice, revision: 5, consents: [twice.consents[0]] });
      show('consents');
      await consentRow('inspect_checkout', 'pm-mcp-core');
      const second = document.querySelectorAll<HTMLElement>(
        '[data-consent-row="inspect_checkout|pm-mcp-core"]',
      )[1];
      await fireEvent.click(within(second).getByRole('button', { name: 'Withdraw' }));
      await fireEvent.click(within(second).getByRole('button', { name: 'Withdraw' }));

      await waitFor(() => expect(second).toHaveTextContent('Withdrawn'));
      const rows = document.querySelectorAll<HTMLElement>(
        '[data-consent-row="inspect_checkout|pm-mcp-core"]',
      );
      expect(rows).toHaveLength(2);
      expect(rows[0]).not.toHaveTextContent('Withdrawn');
    });
  });

  describe('the dialogue of a token while its store runs', () => {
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

    /** Opens _Rotate_, types a secret and stores it with a request the test answers. */
    async function storeHeld(): Promise<ReturnType<typeof held<void>>> {
      const store = held<void>();
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(withToken);
      vi.spyOn(apiClient, 'setCredential').mockReturnValue(store.promise);
      show('credentials');
      await fireEvent.click(await screen.findByTestId('rotate-github'));
      await fireEvent.input(screen.getByTestId('rotate-secret'), {
        target: { value: 'ghp_typed' },
      });
      await fireEvent.click(screen.getByTestId('rotate-save'));
      return store;
    }

    it('stays on Escape until the answer, and says the refusal in it', async () => {
      const store = await storeHeld();

      await fireEvent.keyDown(window, { key: 'Escape' });

      expect(screen.getByTestId('rotate-modal')).toBeInTheDocument();
      store.reject(new Error('credential_store_unavailable'));
      expect(await screen.findByTestId('rotate-error')).not.toBeEmptyDOMElement();
      // The answer is there: Escape closes the dialogue again.
      await fireEvent.keyDown(window, { key: 'Escape' });
      await waitFor(() => expect(screen.queryByTestId('rotate-modal')).toBeNull());
    });

    it('stays when the tab is left until the answer, and says the refusal in it', async () => {
      const store = await storeHeld();

      runtimeStore.update((s) => ({ ...s, objectTab: 'setup' }));
      await screen.findByTestId('settings-panel-setup');

      expect(screen.getByTestId('rotate-modal')).toBeInTheDocument();
      store.reject(new Error('credential_store_unavailable'));
      expect(await screen.findByTestId('rotate-error')).not.toBeEmptyDOMElement();
    });

    it('closes after a store that was taken although the tab was left meanwhile', async () => {
      const store = await storeHeld();
      runtimeStore.update((s) => ({ ...s, objectTab: 'setup' }));
      await screen.findByTestId('settings-panel-setup');

      store.resolve();

      await waitFor(() => expect(screen.queryByTestId('rotate-modal')).toBeNull());
    });
  });
});
