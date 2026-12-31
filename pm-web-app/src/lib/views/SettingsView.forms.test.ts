import { describe, it, expect, vi, beforeEach } from 'vitest';
import path from 'node:path';
import { get } from 'svelte/store';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { passesLeaveGuards } from '../forms';
import SettingsView from './SettingsView.svelte';
import NavRail from '../shell/NavRail.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord } from '../api/client';
import { ClientError } from '../api/errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The two forms of the settings page (the documents mode, the retention) and the question a
 * remembered consent asks before it is withdrawn: where a field's error stands, what the forms
 * show and write, where their result is said, and that leaving a changed form asks first.
 */

const settings: MachineSettingsRecord = {
  revision: 4,
  aspects: [
    { aspect: 'language', step: 1, summary: 'Deutsch, models English', current: 'de' },
    { aspect: 'store', step: 6, summary: 'macOS Keychain', current: 'os' },
  ],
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
    {
      consent_id: 'con-inspect_checkout',
      kind: 'inspect_checkout',
      status: 'remembered',
      remember: true,
      granted_at: '2026-10-13T09:10:00Z',
      channel: 'terminal',
      project: 'pm-mcp-core',
    },
  ],
  credentials: [],
};

/** A write the runtime applies. */
const APPLIED = { applied: true, conflict: false, revision: 5 };

/**
 * @param name the visible label of the tab
 */
async function openTab(name: string): Promise<void> {
  await fireEvent.click(screen.getByRole('tab', { name }));
}

/**
 * Types a value into a number field and leaves the field.
 *
 * @param testId the field
 * @param value what is typed
 */
async function typeAndLeave(testId: string, value: string): Promise<void> {
  const field = screen.getByTestId(testId);
  await fireEvent.input(field, { target: { value } });
  await fireEvent.blur(field);
}

describe('the forms of the settings page', () => {
  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('pm_device_secret', 'secret123');
    localStorage.setItem('pm_device_label', 'Firefox on mbp-oliver');
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    window.history.replaceState(null, '', '/settings?tab=retention');

    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: true,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'settings',
        objectTab: 'retention',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
      }),
    );

    vi.spyOn(apiClient, 'isPaired').mockReturnValue(true);
    vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
    vi.spyOn(apiClient, 'getDevices').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    vi.spyOn(apiClient, 'getStatus').mockResolvedValue({
      status: 'ready',
      web: { enabled: true, lan: true, port: 7420 },
    });
  });

  describe('a number out of range (WR2-055)', () => {
    it('marks the field, says the minimum under it and holds Save back with the reason', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');

      await typeAndLeave('cleanup-days', '-5');

      const field = screen.getByTestId('cleanup-days');
      expect(field).toHaveAttribute('aria-invalid', 'true');
      const error = within(screen.getByTestId('cleanup-form')).getByRole('alert');
      expect(error).toHaveTextContent('At least 7 days, or never.');
      expect(field).toHaveAttribute('aria-describedby', error.id);
      // Nothing of it stands outside the form, at the top of the page.
      const outside = screen.getByTestId('settings-view').cloneNode(true) as HTMLElement;
      outside.querySelector('[data-testid="cleanup-form"]')?.remove();
      expect(outside).not.toHaveTextContent('At least 7 days');

      const save = screen.getByTestId('save-cleanup');
      expect(save).toHaveAttribute('aria-disabled', 'true');
      expect(save).toHaveAccessibleDescription('At least 7 days, or never.');
      await fireEvent.click(save);
      expect(update).not.toHaveBeenCalled();
    });

    it('takes the error away as soon as the value is valid', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await typeAndLeave('cleanup-days', '-5');

      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      expect(screen.getByTestId('cleanup-days')).not.toHaveAttribute('aria-invalid');
      expect(within(screen.getByTestId('cleanup-form')).queryByRole('alert')).toBeNull();
      expect(screen.getByTestId('save-cleanup')).not.toHaveAttribute('aria-disabled');
    });

    it('moves the focus to the first invalid field when Save is pressed before the field was left', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days-logs'), { target: { value: '3' } });

      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await waitFor(() => expect(screen.getByTestId('cleanup-days-logs')).toHaveFocus());
      expect(screen.getByTestId('cleanup-days-logs')).toHaveAttribute('aria-invalid', 'true');
      expect(update).not.toHaveBeenCalled();
    });

    it('says the refusal of the runtime in the form’s own line, never at the top of the page', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockRejectedValue(new ClientError('timeout'));
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await waitFor(() =>
        expect(screen.getByTestId('cleanup-form-status')).toHaveTextContent(
          'The change was not saved.',
        ),
      );
      const outside = screen.getByTestId('settings-view').cloneNode(true) as HTMLElement;
      outside.querySelector('[data-testid="cleanup-form"]')?.remove();
      expect(outside).not.toHaveTextContent('The change was not saved.');
    });
  });

  describe('an emptied retention field (review R1)', () => {
    /** The sentence under a retention field that holds no figure. */
    const EMPTY = 'Enter a number of days, or choose never.';

    /**
     * @param testId a retention field
     * @returns the never box beside it
     */
    function neverBoxOf(testId: string): HTMLInputElement {
      const row = screen.getByTestId(testId).closest('.field-row') as HTMLElement;
      return within(row).getByRole('checkbox', { name: 'Never' });
    }

    it.each([
      'cleanup-days',
      'cleanup-days-epics',
      'cleanup-days-logs',
      'cleanup-days-reports',
      'cleanup-days-unenrolled',
    ])('writes nothing for an emptied %s, says so at the field and holds Save', async (testId) => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      if (neverBoxOf(testId).checked) await fireEvent.click(neverBoxOf(testId));
      const field = screen.getByTestId(testId);

      await fireEvent.input(field, { target: { value: '' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await waitFor(() => expect(field).toHaveAttribute('aria-invalid', 'true'));
      expect(within(screen.getByTestId('cleanup-form')).getByRole('alert')).toHaveTextContent(
        EMPTY,
      );
      expect(screen.getByTestId('save-cleanup')).toHaveAccessibleDescription(EMPTY);
      expect(neverBoxOf(testId)).not.toBeChecked();
      expect(update).not.toHaveBeenCalled();
    });

    it('writes nothing when Enter submits the form with an emptied field', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      const field = screen.getByTestId('cleanup-days');
      await fireEvent.input(field, { target: { value: '' } });

      await fireEvent.keyDown(field, { key: 'Enter' });
      await fireEvent.submit(screen.getByTestId('cleanup-form'));

      await waitFor(() => expect(field).toHaveAttribute('aria-invalid', 'true'));
      expect(update).not.toHaveBeenCalled();
    });

    it('still writes never for the never box, also over a field that was emptied before', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '' } });
      await fireEvent.blur(screen.getByTestId('cleanup-days'));

      await fireEvent.click(neverBoxOf('cleanup-days'));
      await fireEvent.click(neverBoxOf('cleanup-days-epics'));

      expect(within(screen.getByTestId('cleanup-form')).queryByRole('alert')).toBeNull();
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await waitFor(() => expect(update).toHaveBeenCalledOnce());
      const sent = JSON.parse(update.mock.calls[0]?.[1] ?? '{}') as Record<string, number>;
      expect(sent.plans_after_days).toBe(-1);
      expect(sent.epics_after_days).toBe(-1);
      expect(sent.logs_after_days).toBe(14);
    });

    it('shows the record again on reset, also a never over a field that was emptied', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.click(neverBoxOf('cleanup-days-unenrolled'));
      await fireEvent.input(screen.getByTestId('cleanup-days-unenrolled'), {
        target: { value: '' },
      });

      await fireEvent.click(screen.getByTestId('cleanup-reset'));

      await waitFor(() => expect(neverBoxOf('cleanup-days-unenrolled')).toBeChecked());
      expect(screen.getByTestId('cleanup-days-unenrolled')).toBeDisabled();
    });

    it('takes never off a record that holds it: the field holds days again, and they are what is written (second reading T11)', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      // The record holds never for the checkouts that are no longer enrolled.
      expect(neverBoxOf('cleanup-days-unenrolled')).toBeChecked();

      await fireEvent.click(neverBoxOf('cleanup-days-unenrolled'));

      // No figure stood there before, and none is made up: the field is empty and says so.
      const field = screen.getByTestId('cleanup-days-unenrolled');
      await waitFor(() => expect(field).toBeEnabled());
      expect(field).toHaveValue(null);
      expect(neverBoxOf('cleanup-days-unenrolled')).not.toBeChecked();
      expect(screen.getByTestId('cleanup-changed-unenrolled')).toBeInTheDocument();
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await waitFor(() =>
        expect(screen.getByTestId('save-cleanup')).toHaveAccessibleDescription(EMPTY),
      );
      expect(update).not.toHaveBeenCalled();
      await typeAndLeave('cleanup-days-unenrolled', '20');
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await waitFor(() => expect(update).toHaveBeenCalledOnce());
      const sent = JSON.parse(update.mock.calls[0]?.[1] ?? '{}') as Record<string, number>;
      expect(sent.unenrolled_after_days).toBe(20);
      expect(Object.values(sent)).not.toContain(-1);
    });

    it('shows an emptied field as emptied again after another tab was open, not as never (second reading T11)', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await typeAndLeave('cleanup-days', '');

      await openTab('Setup');
      await openTab('Retention');

      const field = await screen.findByTestId('cleanup-days');
      expect(neverBoxOf('cleanup-days')).not.toBeChecked();
      expect(field).toBeEnabled();
      expect(field).toHaveValue(null);
      // The never the record holds is still never.
      expect(neverBoxOf('cleanup-days-unenrolled')).toBeChecked();
    });

    it('keeps an emptied field emptied through a conflict of the other form, and writes no never for it (second reading T11)', async () => {
      const update = vi
        .spyOn(apiClient, 'updateMachineSetting')
        .mockResolvedValueOnce({
          applied: false,
          conflict: true,
          revision: 6,
          current_value: 'ask',
        })
        .mockResolvedValue({ applied: true, conflict: false, revision: 7 });
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({ ...settings, revision: 6 });
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await typeAndLeave('cleanup-days', '');
      await openTab('Setup');
      await fireEvent.click(
        within(await screen.findByTestId('documents-choice')).getAllByRole('radio')[0],
      );
      await fireEvent.click(screen.getByTestId('save-documents'));

      await fireEvent.click(await screen.findByTestId('conflict-apply'));

      await waitFor(() => expect(update).toHaveBeenCalledTimes(2));
      await openTab('Retention');
      const field = await screen.findByTestId('cleanup-days');
      expect(field).toHaveValue(null);
      expect(neverBoxOf('cleanup-days')).not.toBeChecked();
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await waitFor(() => expect(field).toHaveAttribute('aria-invalid', 'true'));
      // Both writes were the documents mode: nothing was written for the retention.
      expect(update.mock.calls.map((call) => call[0])).toEqual([
        'documents_mode',
        'documents_mode',
      ]);
    });

    it('says whole days for a fraction, and follows the language while the error stands (R18)', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await typeAndLeave('cleanup-days', '7.5');
      const error = within(screen.getByTestId('cleanup-form')).getByRole('alert');
      expect(error).toHaveTextContent('Enter whole days.');

      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));

      await waitFor(() =>
        expect(within(screen.getByTestId('cleanup-form')).getByRole('alert')).toHaveTextContent(
          'Gib ganze Tage ein.',
        ),
      );
    });
  });

  describe('a conflict over a record that names only some kinds (review R7)', () => {
    it('sends again only what the operator changed, and keeps a kind the other client set', async () => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
        ...settings,
        cleanup_durations: { plans_after_days: 30, remind_after_days: 3 },
      });
      const update = vi
        .spyOn(apiClient, 'updateMachineSetting')
        .mockResolvedValueOnce({
          applied: false,
          conflict: true,
          revision: 9,
          current_value: JSON.stringify({
            plans_after_days: 30,
            epics_after_days: 90,
            remind_after_days: 3,
          }),
        })
        .mockResolvedValue({ applied: true, conflict: false, revision: 10 });
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await fireEvent.click(await screen.findByTestId('conflict-apply'));

      await waitFor(() => expect(update).toHaveBeenCalledTimes(2));
      const sent = JSON.parse(update.mock.calls[1]?.[1] ?? '{}') as Record<string, number>;
      expect(sent.plans_after_days).toBe(45);
      // The epics were never touched here: the 90 of the other client stands.
      expect(sent.epics_after_days).toBe(90);
    });
  });

  describe('a changed form and the acts of another part (review R6, R8)', () => {
    /** The first token of the machine, as the record names it once it is stored. */
    const GITHUB = {
      key: 'github',
      provider: 'GitHub',
      kind: 'fine-grained',
      expires_in_days: 90,
      expired: false,
    };

    /** Changes the retention of the plans to 45 days, without saving. */
    async function changeRetention(): Promise<void> {
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
    }

    /** Expects the retention change still to stand, unsaved. */
    async function expectRetentionKept(): Promise<void> {
      await openTab('Retention');
      expect(await screen.findByTestId('cleanup-days')).toHaveValue(45);
      expect(screen.getByTestId('cleanup-changed-plans')).toBeInTheDocument();
    }

    /** Chooses Copy on the Setup tab and saves it against a runtime that answers a conflict. */
    async function saveDocumentsIntoConflict(): Promise<void> {
      await openTab('Setup');
      await fireEvent.click(
        within(await screen.findByTestId('documents-choice')).getAllByRole('radio')[0],
      );
      await fireEvent.click(screen.getByTestId('save-documents'));
      await screen.findByTestId('conflict-dialog');
    }

    it('keeps an unsaved retention figure when the first token is stored', async () => {
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({ ...settings, revision: 5, credentials: [GITHUB] });
      vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
      render(SettingsView);
      await changeRetention();
      await openTab('Credentials');
      await fireEvent.input(await screen.findByTestId('credential-secret-input'), {
        target: { value: 'ghp_secret' },
      });

      await fireEvent.submit(screen.getByTestId('credential-form'));

      await screen.findByTestId('rotate-github');
      await expectRetentionKept();
    });

    it('says that the token is stored in a region that stood before, and gives its row the focus (R8)', async () => {
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({ ...settings, revision: 5, credentials: [GITHUB] });
      vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
      render(SettingsView);
      await openTab('Credentials');
      const status = within(await screen.findByTestId('token-notice')).getByRole('status');
      expect(status).toHaveTextContent('');
      await fireEvent.input(screen.getByTestId('credential-secret-input'), {
        target: { value: 'ghp_secret' },
      });

      await fireEvent.submit(screen.getByTestId('credential-form'));

      await waitFor(() => expect(status).toHaveTextContent('Stored on this machine.'));
      // The region is the one that stood before the act: it was never taken out of the page.
      expect(within(screen.getByTestId('token-notice')).getByRole('status')).toBe(status);
      expect(status).toBeInTheDocument();
      const row = (await screen.findByTestId('rotate-github')).closest('li');
      await waitFor(() => expect(row).toHaveFocus());
    });

    it('keeps an unsaved retention figure when a documents conflict keeps the current value', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: false,
        conflict: true,
        revision: 9,
        current_value: 'move',
      });
      render(SettingsView);
      await changeRetention();
      await saveDocumentsIntoConflict();
      vi.mocked(apiClient.getMachineSettings).mockResolvedValue({
        ...settings,
        revision: 9,
        documents_mode: 'move',
      });

      await fireEvent.click(screen.getByTestId('conflict-keep'));

      await waitFor(() => expect(screen.queryByTestId('conflict-dialog')).toBeNull());
      await expectRetentionKept();
    });

    it('keeps an unsaved retention figure when a documents conflict is applied again', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting')
        .mockResolvedValueOnce({
          applied: false,
          conflict: true,
          revision: 9,
          current_value: 'move',
        })
        .mockResolvedValue({ applied: true, conflict: false, revision: 10 });
      render(SettingsView);
      await changeRetention();
      await saveDocumentsIntoConflict();

      await fireEvent.click(screen.getByTestId('conflict-apply'));

      await waitFor(() =>
        expect(screen.getByTestId('documents-form-status')).toHaveTextContent('Saved'),
      );
      await expectRetentionKept();
    });

    it('follows the record another client left where no form holds a change: the next write aims at its revision', async () => {
      const update = vi
        .spyOn(apiClient, 'updateMachineSetting')
        .mockResolvedValueOnce({
          applied: false,
          conflict: true,
          revision: 9,
          current_value: JSON.stringify({ ...settings.cleanup_durations, plans_after_days: 60 }),
        })
        .mockResolvedValue({ applied: true, conflict: false, revision: 10 });
      render(SettingsView);
      await fireEvent.input(await screen.findByTestId('cleanup-days'), { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await screen.findByTestId('conflict-dialog');
      // The other client changed the documents mode too: the record the page read is not the one
      // held.
      vi.mocked(apiClient.getMachineSettings).mockResolvedValue({
        ...settings,
        revision: 9,
        documents_mode: 'move',
        cleanup_durations: { ...settings.cleanup_durations, plans_after_days: 60 },
      });

      await fireEvent.click(screen.getByTestId('conflict-keep'));
      await waitFor(() => expect(screen.queryByTestId('conflict-dialog')).toBeNull());
      await openTab('Setup');
      await fireEvent.click(
        within(await screen.findByTestId('documents-choice')).getAllByRole('radio')[0],
      );
      await fireEvent.click(screen.getByTestId('save-documents'));

      await waitFor(() =>
        expect(update).toHaveBeenLastCalledWith('documents_mode', expect.any(String), 9),
      );
    });

    it('keeps an unsaved documents mode when a retention conflict keeps the current value', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue({
        applied: false,
        conflict: true,
        revision: 9,
        current_value: JSON.stringify({ ...settings.cleanup_durations, plans_after_days: 60 }),
      });
      render(SettingsView);
      await openTab('Setup');
      await fireEvent.click(
        within(await screen.findByTestId('documents-choice')).getAllByRole('radio')[0],
      );
      await openTab('Retention');
      await changeRetention();
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await screen.findByTestId('conflict-dialog');
      vi.mocked(apiClient.getMachineSettings).mockResolvedValue({
        ...settings,
        revision: 9,
        cleanup_durations: { ...settings.cleanup_durations, plans_after_days: 60 },
      });

      await fireEvent.click(screen.getByTestId('conflict-keep'));

      await waitFor(() => expect(screen.getByTestId('cleanup-days')).toHaveValue(60));
      await openTab('Setup');
      expect(await screen.findByTestId('documents-changed')).toBeInTheDocument();
    });
  });

  describe('the five kinds and the reminder (WR2-216)', () => {
    it('shows a figure for each kind of ended work, and the reminder', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');

      expect(screen.getByLabelText('Archived plans')).toHaveValue(30);
      expect(screen.getByLabelText('Archived epics')).toHaveValue(60);
      expect(screen.getByLabelText('Logs of ended work')).toHaveValue(14);
      expect(screen.getByLabelText('Read reports')).toHaveValue(90);
      // A kind that is never offered has its never choice ticked and no figure.
      expect(screen.getByLabelText('Unenrolled projects')).toBeDisabled();
      expect(screen.getByLabelText('Reminder after')).toHaveValue(3);
    });

    it('writes the kind that was changed and keeps the others as they were read', async () => {
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');

      await typeAndLeave('cleanup-days-epics', '120');
      expect(screen.getByTestId('cleanup-changed-epics')).toBeInTheDocument();
      expect(screen.queryByTestId('cleanup-changed-plans')).toBeNull();
      await fireEvent.click(screen.getByTestId('save-cleanup'));

      await waitFor(() => expect(update).toHaveBeenCalledTimes(1));
      expect(JSON.parse(update.mock.calls[0]?.[1] ?? '{}')).toEqual({
        plans_after_days: 30,
        epics_after_days: 120,
        logs_after_days: 14,
        reports_after_days: 90,
        unenrolled_after_days: -1,
        remind_after_days: 3,
      });
    });

    it('names the kinds in German too', async () => {
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      render(SettingsView);
      await screen.findByTestId('save-cleanup');

      expect(screen.getByLabelText('Archivierte Epics')).toHaveValue(60);
      expect(screen.getByLabelText('Nicht mehr registrierte Projekte')).toBeDisabled();
    });
  });

  describe('the line of the form (WR2-290, WR2-354, WC-158)', () => {
    it('says Saved once, in the form, in the success tone', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      await fireEvent.click(screen.getByTestId('save-cleanup'));

      const status = within(screen.getByTestId('cleanup-form-status')).getByRole('status');
      await waitFor(() => expect(status).toHaveTextContent('Saved'));
      expect(status).toHaveClass('form-status--success');
      expect(screen.getAllByText('Saved')).toHaveLength(1);
    });

    it('says the listener is off once on the Access tab, in the success tone', async () => {
      vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue();
      render(SettingsView);
      await openTab('Access');

      await fireEvent.click(await screen.findByTestId('listener-off-button'));

      const status = within(screen.getByTestId('listener-notice')).getByRole('status');
      await waitFor(() => expect(status).toHaveTextContent('The network listener is off'));
      expect(status).toHaveClass('form-status--success');
      expect(screen.getAllByText(/The network listener is off/)).toHaveLength(1);
    });

    it('says Saved once for the documents mode too', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      render(SettingsView);
      await openTab('Setup');
      await fireEvent.click(await screen.findByLabelText(/^Copy/));

      await fireEvent.click(screen.getByTestId('save-documents'));

      const status = within(screen.getByTestId('documents-form-status')).getByRole('status');
      await waitFor(() => expect(status).toHaveTextContent('Saved'));
      expect(screen.getAllByText('Saved')).toHaveLength(1);
    });

    it('says a refused documents mode in its form', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockRejectedValue(new ClientError('timeout'));
      render(SettingsView);
      await openTab('Setup');
      await fireEvent.click(await screen.findByLabelText(/^Copy/));

      await fireEvent.click(screen.getByTestId('save-documents'));

      await waitFor(() =>
        expect(screen.getByTestId('documents-form-status')).toHaveTextContent(
          'The change was not saved.',
        ),
      );
      expect(screen.getAllByText('The change was not saved.')).toHaveLength(1);
    });

    it('puts the line above the buttons where the row is too narrow for both', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
      const footer = ruleOf(sheet, '.form-footer');
      expect(footer).toContain('display: flex');
      expect(footer).toContain('flex-wrap: wrap');
      // The line takes the room that is left and keeps its sentence on one line: when it does not
      // fit beside the acts, the acts go under it.
      const status = ruleOf(sheet, '.form-footer__status');
      expect(status).toMatch(/flex:\s*1 0 auto/);
      expect(ruleOf(sheet, '.form-footer__acts')).toContain('margin-inline-start: auto');
      expect(blockOf(sheet, '@media (max-width: 767px)')).not.toContain('.form-footer');
    });
  });

  describe('Design a unit (WR2-353)', () => {
    it('is as wide as its text', () => {
      const sheet = stylesheetOf(path.resolve(__dirname, 'SettingsView.svelte'));
      expect(ruleOf(sheet, '.section-acts')).toContain('display: flex');
      expect(ruleOf(sheet, '.section-acts')).toContain('justify-content: flex-start');
    });

    it('stands in a row of acts, not in the footer of a form', async () => {
      render(SettingsView);
      await openTab('Setup');

      const act = await screen.findByTestId('machine-design-unit');
      expect(act.closest('.form-footer')).toBeNull();
      expect(act.closest('.section-acts')).not.toBeNull();
    });
  });

  describe('withdrawing a remembered consent (WR2-217, WC-027)', () => {
    it('asks in place, names the consent and where it is asked again, and withdraws nothing yet', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      render(SettingsView);
      await openTab('Consents');

      await fireEvent.click(await screen.findByTestId('withdraw-probe_harness_login'));

      const row = screen.getByTestId('consent-row-probe_harness_login');
      expect(row).toHaveTextContent('Withdraw "check whether a harness is logged in"?');
      expect(row).toHaveTextContent(
        'Asked again in the step Harnesses, the next time its action runs. Nothing recorded with it changes.',
      );
      expect(within(row).getByRole('button', { name: 'Withdraw' })).toBeInTheDocument();
      // The way back takes the focus the act held, never the act that withdraws.
      await waitFor(() =>
        expect(within(row).getByRole('button', { name: 'Keep it' })).toHaveFocus(),
      );
      expect(withdrawn).not.toHaveBeenCalled();
    });

    it('names the project where a consent of a project is asked again', async () => {
      render(SettingsView);
      await openTab('Consents');

      await fireEvent.click(await screen.findByTestId('withdraw-inspect_checkout'));

      expect(screen.getByTestId('consent-row-inspect_checkout')).toHaveTextContent(
        'Asked again in the setup of pm-mcp-core, the next time its action runs.',
      );
    });

    it('keeps the consent with Keep it, and gives the focus back to Withdraw', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));

      await fireEvent.click(screen.getByTestId('withdraw-keep-scan_harnesses'));

      const row = screen.getByTestId('consent-row-scan_harnesses');
      expect(row).not.toHaveTextContent('Withdraw "look for harnesses"?');
      await waitFor(() => expect(screen.getByTestId('withdraw-scan_harnesses')).toHaveFocus());
      expect(withdrawn).not.toHaveBeenCalled();
    });

    it('withdraws on the second act and says so in the place of the row’s line', async () => {
      const withdrawn = vi.spyOn(apiClient, 'withdrawConsent').mockResolvedValue(undefined);
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockResolvedValue({
          ...settings,
          revision: 5,
          consents: settings.consents.filter((consent) => consent.kind !== 'scan_harnesses'),
        });
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      const row = screen.getByTestId('consent-row-scan_harnesses');
      const status = within(row).getByRole('status');

      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));

      await waitFor(() => expect(withdrawn).toHaveBeenCalledWith('con-scan_harnesses'));
      // The row stays where it was, with the consent's name and the result in its line.
      await waitFor(() =>
        expect(status).toHaveTextContent('Withdrawn: you will be asked again next time.'),
      );
      expect(screen.getByTestId('consent-row-scan_harnesses')).toBe(row);
      expect(row).toHaveTextContent('look for harnesses');
      expect(within(row).queryByRole('button')).toBeNull();
      expect(status).toHaveClass('form-status--success');
      // The other consents keep their rows and their act.
      expect(screen.getByTestId('withdraw-probe_harness_login')).toBeInTheDocument();
      expect(screen.getAllByText('Withdrawn: you will be asked again next time.')).toHaveLength(1);
    });

    it('says a failed withdrawal in the row and keeps the question', async () => {
      vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(new ClientError('timeout'));
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));

      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));

      const row = screen.getByTestId('consent-row-scan_harnesses');
      await waitFor(() => expect(row).toHaveTextContent('The change was not saved.'));
      expect(within(row).getByRole('button', { name: 'Keep it' })).toBeInTheDocument();
    });
  });

  describe('an act that is running (WC-162)', () => {
    /**
     * @returns a request that stays open until the test ends it
     */
    function held<T>(): { promise: Promise<T>; finish: (value: T) => void } {
      let finish: (value: T) => void = () => {};
      const promise = new Promise<T>((resolve) => {
        finish = resolve;
      });
      return { promise, finish };
    }

    it('saves the retention once while its request is open, by the button and by the shortcut', async () => {
      const request = held<typeof APPLIED>();
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      const save = await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      await fireEvent.keyDown(document.body, { key: 'Enter', ctrlKey: true });
      await waitFor(() => expect(update).toHaveBeenCalledOnce());
      await waitFor(() => expect(save).toHaveAttribute('aria-busy', 'true'));

      await fireEvent.keyDown(document.body, { key: 'Enter', ctrlKey: true });
      await fireEvent.submit(screen.getByTestId('cleanup-form'));
      request.finish(APPLIED);

      await waitFor(() => expect(save).not.toHaveAttribute('aria-busy'));
      expect(update).toHaveBeenCalledOnce();
    });

    it('saves the documents mode once while its request is open', async () => {
      const request = held<typeof APPLIED>();
      const update = vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Setup');
      const save = await screen.findByTestId('save-documents');
      await fireEvent.click(
        within(screen.getByTestId('documents-choice')).getAllByRole('radio')[0],
      );

      await fireEvent.submit(screen.getByTestId('documents-form'));
      await waitFor(() => expect(save).toHaveAttribute('aria-busy', 'true'));
      await fireEvent.submit(screen.getByTestId('documents-form'));
      request.finish(APPLIED);

      await waitFor(() => expect(save).not.toHaveAttribute('aria-busy'));
      expect(update).toHaveBeenCalledOnce();
    });

    it('withdraws a consent once while its request is open, and shows that it runs', async () => {
      const request = held<void>();
      const update = vi.spyOn(apiClient, 'withdrawConsent').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      const confirm = screen.getByTestId('withdraw-confirm-scan_harnesses');

      await fireEvent.click(confirm);
      await waitFor(() => expect(confirm).toHaveAttribute('aria-busy', 'true'));
      // The way back is closed while the withdrawal is on its way.
      expect(screen.getByTestId('withdraw-keep-scan_harnesses')).toBeDisabled();
      await fireEvent.click(confirm);
      request.finish();

      await waitFor(() =>
        expect(screen.getByTestId('consent-row-scan_harnesses')).toHaveTextContent('Withdrawn'),
      );
      expect(update).toHaveBeenCalledOnce();
    });

    it('turns the listener off once while its request is open, and shows that it runs', async () => {
      const request = held<void>();
      const off = vi.spyOn(apiClient, 'turnOffLanListener').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Access');
      const button = await screen.findByTestId('listener-off-button');

      await fireEvent.click(button);
      await waitFor(() => expect(button).toHaveAttribute('aria-busy', 'true'));
      await fireEvent.click(button);
      request.finish();

      await waitFor(() =>
        expect(screen.getByTestId('listener-notice')).toHaveTextContent(
          'The network listener is off',
        ),
      );
      expect(off).toHaveBeenCalledOnce();
    });
  });

  describe('acts while they run and after them (review R10, R11, R13, R15, R18)', () => {
    /**
     * @returns a request that stays open until the test ends it
     */
    function open<T>(): { promise: Promise<T>; finish: (value: T) => void } {
      let finish: (value: T) => void = () => {};
      const promise = new Promise<T>((resolve) => {
        finish = resolve;
      });
      return { promise, finish };
    }

    it('opens an aspect once while Change runs, and holds the other Changes with the reason (R10)', async () => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
        ...settings,
        aspects: [
          ...settings.aspects,
          { aspect: 'roles', step: 5, summary: '31 roles', current: '' },
        ],
      });
      render(SettingsView);
      await openTab('Setup');
      const change = await screen.findByTestId('change-aspect-language');
      const request = open<never>();
      const read = vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(request.promise);

      await fireEvent.click(change);
      await waitFor(() => expect(change).toHaveAttribute('aria-busy', 'true'));
      await fireEvent.click(change);
      const other = screen.getByTestId('change-aspect-roles');
      expect(other).toHaveAttribute('aria-disabled', 'true');
      expect(other).toHaveAccessibleDescription('Another step is being opened.');
      await fireEvent.click(other);

      expect(read).toHaveBeenCalledOnce();
      request.finish(null as never);
      await waitFor(() => expect(change).not.toHaveAttribute('aria-busy'));
      expect(screen.getByTestId('change-aspect-roles')).not.toHaveAttribute('aria-disabled');
    });

    it('holds the fields of a form while it saves (R11)', async () => {
      const request = open<typeof APPLIED>();
      vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      await fireEvent.submit(screen.getByTestId('cleanup-form'));

      await waitFor(() => expect(screen.getByTestId('cleanup-days')).toBeDisabled());
      expect(screen.getByTestId('cleanup-remind-days')).toBeDisabled();
      expect(screen.getByTestId('cleanup-reset')).toBeDisabled();
      request.finish(APPLIED);
      await waitFor(() => expect(screen.getByTestId('cleanup-days')).not.toBeDisabled());
      expect(screen.getByTestId('cleanup-days')).toHaveValue(45);
    });

    it('holds the choice of the documents mode while it saves (R11)', async () => {
      const request = open<typeof APPLIED>();
      vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Setup');
      const radios = within(await screen.findByTestId('documents-choice')).getAllByRole('radio');
      await fireEvent.click(radios[0]);

      await fireEvent.submit(screen.getByTestId('documents-form'));

      await waitFor(() => expect(radios[0]).toBeDisabled());
      request.finish(APPLIED);
      await waitFor(() => expect(radios[0]).not.toBeDisabled());
    });

    it('gives the focus back to Save when the browser took it from the running button (R13)', async () => {
      const request = open<typeof APPLIED>();
      vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      const save = await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      save.focus();
      await fireEvent.click(save);
      await waitFor(() => expect(save).toHaveAttribute('aria-busy', 'true'));
      // What a browser does with the focus of a button that is disabled while it runs.
      save.blur();

      request.finish(APPLIED);

      await waitFor(() => expect(save).not.toHaveAttribute('aria-busy'));
      await waitFor(() => expect(save).toHaveFocus());
    });

    it('gives the focus back to the field Enter was pressed in (R13)', async () => {
      const request = open<typeof APPLIED>();
      vi.spyOn(apiClient, 'updateMachineSetting').mockReturnValue(request.promise);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      const field = screen.getByTestId('cleanup-days');
      field.focus();
      await fireEvent.input(field, { target: { value: '45' } });
      await fireEvent.submit(screen.getByTestId('cleanup-form'));
      await waitFor(() => expect(field).toBeDisabled());
      field.blur();

      request.finish(APPLIED);

      await waitFor(() => expect(field).toHaveFocus());
    });

    it('gives the focus back to Withdraw after a withdrawal that failed (R13)', async () => {
      let refuse: (cause: unknown) => void = () => {};
      vi.spyOn(apiClient, 'withdrawConsent').mockReturnValue(
        new Promise<void>((_resolve, reject) => {
          refuse = reject;
        }),
      );
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));
      const confirm = screen.getByTestId('withdraw-confirm-scan_harnesses');
      confirm.focus();
      await fireEvent.click(confirm);
      await waitFor(() => expect(confirm).toHaveAttribute('aria-busy', 'true'));
      confirm.blur();

      refuse(new Error('target_not_found'));

      await waitFor(() => expect(confirm).not.toHaveAttribute('aria-busy'));
      await waitFor(() => expect(confirm).toHaveFocus());
    });

    it('says that a consent was not withdrawn when the runtime did not apply it (R15)', async () => {
      vi.spyOn(apiClient, 'withdrawConsent').mockRejectedValue(new Error('target_not_found'));
      render(SettingsView);
      await openTab('Consents');
      await fireEvent.click(await screen.findByTestId('withdraw-scan_harnesses'));

      await fireEvent.click(screen.getByTestId('withdraw-confirm-scan_harnesses'));

      const row = screen.getByTestId('consent-row-scan_harnesses');
      await waitFor(() => expect(row).toHaveTextContent('The change was not saved.'));
      expect(row).not.toHaveTextContent('Withdrawn');
      expect(within(row).getByRole('button', { name: 'Keep it' })).toBeInTheDocument();
    });

    it('moves the focus to the act that stays in the bar when the listener is off (R13)', async () => {
      vi.spyOn(apiClient, 'turnOffLanListener').mockResolvedValue();
      render(SettingsView);
      await openTab('Access');
      const button = await screen.findByTestId('listener-off-button');
      button.focus();

      await fireEvent.click(button);

      await waitFor(() => expect(screen.queryByTestId('listener-off-button')).toBeNull());
      await waitFor(() => expect(screen.getByTestId('lan-details-button')).toHaveFocus());
    });

    it('keeps Try again on the page, running, while the settings are read again (R13)', async () => {
      const request = open<MachineSettingsRecord>();
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockReturnValue(request.promise);
      render(SettingsView);
      const failed = await screen.findByTestId('settings-read-failed');
      const retry = within(failed).getByRole('button', { name: 'Try again' });
      retry.focus();

      await fireEvent.click(retry);

      await waitFor(() => expect(retry).toHaveAttribute('aria-busy', 'true'));
      expect(retry).toBeInTheDocument();
      request.finish(settings);
      // The act leaves with the error; the focus goes to the content that takes its place.
      await waitFor(() => expect(screen.queryByTestId('settings-read-failed')).toBeNull());
      await waitFor(() =>
        expect(screen.getByTestId('settings-view')).toContainElement(
          document.activeElement as HTMLElement,
        ),
      );
      expect(document.activeElement).not.toBe(document.body);
    });

    it('names the reset of a machine form by what it does (R18)', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      expect(screen.getByTestId('cleanup-reset')).toHaveTextContent('Use the recorded value');
      await openTab('Setup');
      expect(await screen.findByTestId('documents-reset')).toHaveTextContent(
        'Use the recorded value',
      );
    });
  });

  describe('the second reading of the settings lane (T3, T5, T6)', () => {
    /**
     * @returns a request that stays open until the test ends it
     */
    function open<T>(): {
      promise: Promise<T>;
      finish: (value: T) => void;
      fail: (cause: unknown) => void;
    } {
      let finish: (value: T) => void = () => {};
      let fail: (cause: unknown) => void = () => {};
      const promise = new Promise<T>((resolve, reject) => {
        finish = resolve;
        fail = reject;
      });
      return { promise, finish, fail };
    }

    /** The first token of the machine, as the record names it once it is stored. */
    const GITHUB = {
      key: 'github',
      provider: 'GitHub',
      kind: 'fine-grained',
      expires_in_days: 90,
      expired: false,
    };

    it.each([
      ['Change', 'change-aspect-language', 'change-aspect-roles'],
      ['Ask the steward…', 'ask-steward', 'change-aspect-language'],
    ])(
      'shows %s running after Leave, and holds the other acts, while the step is opened (T3)',
      async (_name, pressed, waiting) => {
        vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
          ...settings,
          aspects: [
            ...settings.aspects,
            { aspect: 'roles', step: 5, summary: '31 roles', current: '', acts: ['steward'] },
          ],
        });
        const request = open<never>();
        const read = vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(request.promise);
        render(SettingsView);
        await screen.findByTestId('save-cleanup');
        await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
        await openTab('Setup');
        const act = await screen.findByTestId(pressed);

        await fireEvent.click(act);
        await screen.findByTestId('unsaved-changes-dialog');
        expect(read).not.toHaveBeenCalled();
        await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

        await waitFor(() => expect(act).toHaveAttribute('aria-busy', 'true'));
        const other = screen.getByTestId(waiting);
        expect(other).toHaveAttribute('aria-disabled', 'true');
        expect(other).toHaveAccessibleDescription('Another step is being opened.');
        await fireEvent.click(other);
        await fireEvent.click(act);
        expect(read).toHaveBeenCalledOnce();
        request.finish(null as never);
        await waitFor(() => expect(act).not.toHaveAttribute('aria-busy'));
      },
    );

    it('gives the forms up on Leave, so the page that stays shows the values in force', async () => {
      const request = open<never>();
      vi.spyOn(apiClient, 'getOnboardingState').mockReturnValue(request.promise);
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      await openTab('Setup');
      const act = await screen.findByTestId('change-aspect-language');
      await fireEvent.click(act);
      await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
      await waitFor(() => expect(act).toHaveAttribute('aria-busy', 'true'));

      // The step could not be opened: the page stays, without the change that was given up.
      request.fail(new ClientError('timeout'));
      await waitFor(() => expect(act).not.toHaveAttribute('aria-busy'));
      await openTab('Retention');

      expect(await screen.findByTestId('cleanup-days')).not.toHaveValue(45);
      expect(passesLeaveGuards(vi.fn())).toBe(true);
    });

    it('says that the token is stored also when the list could not be read again (T5)', async () => {
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockRejectedValue(new ClientError('timeout'));
      vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
      render(SettingsView);
      await openTab('Credentials');
      await fireEvent.input(await screen.findByTestId('credential-secret-input'), {
        target: { value: 'ghp_secret' },
      });

      await fireEvent.submit(screen.getByTestId('credential-form'));

      await screen.findByTestId('settings-read-failed');
      expect(within(screen.getByTestId('token-notice')).getByRole('status')).toHaveTextContent(
        'Stored on this machine.',
      );
    });

    it('keeps an unsaved retention figure when Try again reads the settings after such a failure (T5)', async () => {
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockResolvedValueOnce(settings)
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockResolvedValue({ ...settings, revision: 5, credentials: [GITHUB] });
      vi.spyOn(apiClient, 'setCredential').mockResolvedValue();
      render(SettingsView);
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      await openTab('Credentials');
      await fireEvent.input(await screen.findByTestId('credential-secret-input'), {
        target: { value: 'ghp_secret' },
      });
      await fireEvent.submit(screen.getByTestId('credential-form'));
      const failed = await screen.findByTestId('settings-read-failed');

      await fireEvent.click(within(failed).getByRole('button', { name: 'Try again' }));

      await screen.findByTestId('rotate-github');
      await openTab('Retention');
      expect(await screen.findByTestId('cleanup-days')).toHaveValue(45);
      expect(screen.getByTestId('cleanup-changed-plans')).toBeInTheDocument();
    });

    it('gives the focus back to Try again when the read fails again (T6)', async () => {
      const request = open<MachineSettingsRecord>();
      vi.spyOn(apiClient, 'getMachineSettings')
        .mockRejectedValueOnce(new ClientError('timeout'))
        .mockReturnValue(request.promise);
      render(SettingsView);
      const failed = await screen.findByTestId('settings-read-failed');
      const retry = within(failed).getByRole('button', { name: 'Try again' });
      retry.focus();
      await fireEvent.click(retry);
      await waitFor(() => expect(retry).toHaveAttribute('aria-busy', 'true'));
      // A browser takes the focus from a button that is disabled while it runs.
      retry.blur();

      request.fail(new ClientError('timeout'));

      await waitFor(() => expect(retry).not.toHaveAttribute('aria-busy'));
      await waitFor(() => expect(retry).toHaveFocus());
    });

    it('gives the focus back to the act when the listener could not be turned off (T6)', async () => {
      const request = open<void>();
      vi.spyOn(apiClient, 'turnOffLanListener').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Access');
      const button = await screen.findByTestId('listener-off-button');
      button.focus();
      await fireEvent.click(button);
      await waitFor(() => expect(button).toHaveAttribute('aria-busy', 'true'));
      button.blur();

      request.fail(new ClientError('timeout'));

      await waitFor(() => expect(button).not.toHaveAttribute('aria-busy'));
      await waitFor(() => expect(button).toHaveFocus());
    });

    it('gives the focus back to Save when a name could not be saved (T6)', async () => {
      vi.spyOn(apiClient, 'getDevices').mockResolvedValue([
        {
          device_id: 'dev-2',
          label: 'Safari on iPad',
          paired_from: 'network',
          created_at: '2026-05-20T10:00:00Z',
          last_used_at: '2026-10-13T10:00:00Z',
        },
      ] as never);
      const request = open<never>();
      vi.spyOn(apiClient, 'renameDevice').mockReturnValue(request.promise);
      render(SettingsView);
      await openTab('Access');
      const row = await screen.findByTestId('device-row-dev-2');
      await fireEvent.click(within(row).getByTestId('action-rename'));
      await fireEvent.input(await screen.findByTestId('rename-input-dev-2'), {
        target: { value: 'iPad' },
      });
      const save = screen.getByTestId('save-rename-dev-2');
      save.focus();
      await fireEvent.click(save);
      await waitFor(() => expect(save).toHaveAttribute('aria-busy', 'true'));
      save.blur();

      request.fail(new ClientError('timeout'));

      await waitFor(() => expect(save).not.toHaveAttribute('aria-busy'));
      await waitFor(() => expect(save).toHaveFocus());
    });
  });

  describe('leaving with a change that is not saved (WR2-022)', () => {
    /** Renders the rail beside the page, as the shell does. */
    function renderWithRail(): void {
      render(NavRail, { props: { collapsed: false, onToggle: () => {} } });
      render(SettingsView);
    }

    it('asks before a destination of the rail is opened, and stays with the value', async () => {
      renderWithRail();
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });

      await fireEvent.click(screen.getByTestId('nav-projects-btn'));

      const dialog = await screen.findByTestId('unsaved-changes-dialog');
      expect(dialog).toHaveTextContent('Leave this page?');
      expect(get(runtimeStore).currentRoute).toBe('settings');
      expect(window.location.pathname).toBe('/settings');

      await fireEvent.click(screen.getByTestId('confirm-dialog-cancel'));

      await waitFor(() => expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull());
      expect(get(runtimeStore).currentRoute).toBe('settings');
      expect(screen.getByTestId('cleanup-days')).toHaveValue(45);
    });

    it('goes where the click led once leaving is confirmed', async () => {
      renderWithRail();
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('nav-projects-btn'));
      await screen.findByTestId('unsaved-changes-dialog');

      await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

      await waitFor(() => expect(get(runtimeStore).currentRoute).toBe('projects'));
      expect(window.location.pathname).toBe('/projects');
    });

    it('asks nothing when no field was changed, and nothing after the change was saved', async () => {
      vi.spyOn(apiClient, 'updateMachineSetting').mockResolvedValue(APPLIED);
      renderWithRail();
      await screen.findByTestId('save-cleanup');
      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      await fireEvent.click(screen.getByTestId('save-cleanup'));
      await waitFor(() =>
        expect(screen.getByTestId('cleanup-form-status')).toHaveTextContent('Saved'),
      );

      await fireEvent.click(screen.getByTestId('nav-projects-btn'));

      expect(screen.queryByTestId('unsaved-changes-dialog')).toBeNull();
      expect(get(runtimeStore).currentRoute).toBe('projects');
    });

    it('asks for a changed documents mode too', async () => {
      renderWithRail();
      await openTab('Setup');
      await fireEvent.click(await screen.findByLabelText(/^Copy/));

      await fireEvent.click(screen.getByTestId('nav-projects-btn'));

      expect(await screen.findByTestId('unsaved-changes-dialog')).toBeInTheDocument();
      expect(get(runtimeStore).currentRoute).toBe('settings');
    });

    it('asks the browser’s own question on a reload while a field is changed, and not before', async () => {
      render(SettingsView);
      await screen.findByTestId('save-cleanup');

      const clean = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(clean);
      expect(clean.defaultPrevented).toBe(false);

      await fireEvent.input(screen.getByTestId('cleanup-days'), { target: { value: '45' } });
      const changed = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(changed);
      expect(changed.defaultPrevented).toBe(true);
    });
  });
});
