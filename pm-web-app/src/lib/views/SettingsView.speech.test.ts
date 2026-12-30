import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/svelte';
import SettingsView from './SettingsView.svelte';
import { handleRuntimeEvent, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type MachineSettingsRecord, type SpeechRole } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The speech role in the machine settings (machine-settings.adoc, The Speech Role): its line under
 * ④ Roles, and a speech consent withdrawn that takes its method out of the line without a reload.
 */

const consent = (kind: string) => ({
  kind,
  status: 'remembered',
  remember: true,
  granted_at: '2026-10-12T09:20:00Z',
  channel: 'terminal',
});

const settings = {
  revision: 4,
  aspects: [{ aspect: 'roles', step: 4, summary: '12 roles assigned', current: '' }],
  language_interface: 'en',
  language_model: 'en',
  documents_mode: 'ask',
  consents: [consent('transcribe_browser'), consent('scan_speech_model')],
  credentials: [],
} as unknown as MachineSettingsRecord;

const bothInUse: SpeechRole = {
  methods: [
    { method: 'browser', allowed: true, available: true },
    { method: 'local', allowed: true, available: true, model: { name: 'whisper.cpp small' } },
    { method: 'provider', allowed: false, available: false },
  ],
};

const browserWithdrawn: SpeechRole = {
  methods: [
    { method: 'browser', allowed: true, available: false, reason: 'consent_missing' },
    bothInUse.methods[1],
    bothInUse.methods[2],
  ],
};

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  currentLocale.set('en');
  messagesStore.set(loadMessages('en'));
  runtimeStore.set(
    makeRuntimeState({
      isInitialized: true,
      isPaired: true,
      isOnboarded: true,
      currentRoute: 'settings',
      objectTab: 'setup',
    }),
  );
  vi.spyOn(apiClient, 'getDevices').mockResolvedValue([]);
  vi.spyOn(apiClient, 'getStatus').mockResolvedValue({ status: 'ready' });
});

describe('the speech role in the machine settings', () => {
  it('names the methods in use under the roles step', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue(bothInUse);

    render(SettingsView);

    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent(
        'Dictation · the speech role: browser, local model',
      ),
    );
  });

  it('reads Off when the machine allows no method', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'getMachineSpeech').mockResolvedValue({ methods: [] });

    render(SettingsView);

    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent(
        'Dictation · the speech role: Off',
      ),
    );
  });

  it('takes a method out of the line when its consent is withdrawn, without a reload', async () => {
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValue({
        ...settings,
        revision: 5,
        consents: [consent('scan_speech_model')],
      } as unknown as MachineSettingsRecord);
    vi.spyOn(apiClient, 'getMachineSpeech')
      .mockResolvedValueOnce(bothInUse)
      .mockResolvedValue(browserWithdrawn);
    const withdrawSpy = vi
      .spyOn(apiClient, 'updateMachineSetting')
      .mockResolvedValue({ applied: true, conflict: false, revision: 5 });
    render(SettingsView);
    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent('browser, local model'),
    );

    await fireEvent.click(screen.getByRole('tab', { name: 'Consents' }));
    await fireEvent.click(await screen.findByTestId('withdraw-transcribe_browser'));
    // The question in place: withdrawing is its second act.
    await fireEvent.click(screen.getByTestId('withdraw-confirm-transcribe_browser'));
    await waitFor(() =>
      expect(withdrawSpy).toHaveBeenCalledWith('consent:transcribe_browser', null, 4),
    );
    await fireEvent.click(screen.getByRole('tab', { name: 'Setup' }));

    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent(
        'Dictation · the speech role: local model',
      ),
    );
  });

  it('shows a machine setting another client changed, with its speech role, without a reload', async () => {
    // Arrange
    vi.spyOn(apiClient, 'getMachineSettings')
      .mockResolvedValueOnce(settings)
      .mockResolvedValue({
        ...settings,
        revision: 5,
        aspects: [{ aspect: 'roles', step: 4, summary: '9 roles assigned', current: '' }],
      } as unknown as MachineSettingsRecord);
    vi.spyOn(apiClient, 'getMachineSpeech')
      .mockResolvedValueOnce(bothInUse)
      .mockResolvedValue(browserWithdrawn);
    render(SettingsView);
    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent('browser, local model'),
    );
    expect(screen.getByTestId('aspect-list')).toHaveTextContent('12 roles assigned');

    // Act
    handleRuntimeEvent('settings.changed', {
      scope: { kind: 'machine', id: null, project_id: null },
      level: 'machine',
      keys: ['roles'],
      revision: 5,
      channel: 'cli',
    });

    // Assert
    await waitFor(() =>
      expect(screen.getByTestId('aspect-list')).toHaveTextContent('9 roles assigned'),
    );
    await waitFor(() =>
      expect(screen.getByTestId('settings-speech-line')).toHaveTextContent(
        'Dictation · the speech role: local model',
      ),
    );
  });

  it('keeps the settings readable when the machine names no speech role', async () => {
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings);
    vi.spyOn(apiClient, 'getMachineSpeech').mockRejectedValue(new Error('network_offline'));

    render(SettingsView);

    await waitFor(() => expect(screen.getByTestId('aspect-list')).toBeInTheDocument());
    expect(screen.queryByTestId('settings-speech-line')).not.toBeInTheDocument();
  });
});
