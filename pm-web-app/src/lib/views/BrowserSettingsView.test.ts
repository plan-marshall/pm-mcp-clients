import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import BrowserSettingsView from './BrowserSettingsView.svelte';
import { currentLocale, messagesStore, setLocale, forgetVisitChoice } from '../i18n';
import { apiClient } from '../api/client';
import { loadMessages } from '../../test/catalogue-fixture';
import { themeChoiceStore } from '../shell/preferences';
import { THEME_STORAGE_KEY } from '../theme';
import { allowDictation } from '../test/voice';
import { runtimeStore } from '../stores/runtime';
import { chooseVoiceLanguage, chooseVoiceMethod } from '../voice/preferences';

/**
 * The "This browser" tab (settings): the theme and the interface language, applied at once, kept in
 * this browser under `pm_theme` and `pm_locale`, with no form and no Save button.
 */
describe('BrowserSettingsView component', () => {
  beforeEach(async () => {
    localStorage.clear();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    themeChoiceStore.set('system');
    forgetVisitChoice();
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale: string) =>
      loadMessages(locale as 'en' | 'de'),
    );
    await setLocale('en');
  });

  it('offers the three theme choices and the two languages, the current ones marked, and no save control', () => {
    render(BrowserSettingsView);

    const theme = screen.getByRole('group', { name: 'Theme' });
    expect(
      within(theme)
        .getAllByRole('radio')
        .map((radio) => (radio as HTMLInputElement).labels?.[0]?.textContent?.trim()),
    ).toEqual(['Light', 'Dark', 'System']);
    expect((screen.getByRole('radio', { name: 'System' }) as HTMLInputElement).checked).toBe(true);

    expect((screen.getByRole('radio', { name: 'English' }) as HTMLInputElement).checked).toBe(true);
    expect((screen.getByRole('radio', { name: 'Deutsch' }) as HTMLInputElement).checked).toBe(
      false,
    );

    expect(screen.queryByRole('button', { name: /save/i })).toBeNull();
  });

  describe('dictation (PM-WF-24)', () => {
    const method = (name: string, more = {}) => ({
      method: name,
      allowed: true,
      available: true,
      ...more,
    });
    const methods = () =>
      within(screen.getByRole('group', { name: 'Dictation in this browser' }))
        .getAllByRole<HTMLInputElement>('radio')
        .map((radio) => `${radio.value}${radio.checked ? ' *' : ''}`);

    beforeEach(() => {
      allowDictation();
      chooseVoiceMethod('off');
      chooseVoiceLanguage('');
    });

    afterEach(() => {
      vi.unstubAllGlobals();
      runtimeStore.update((state) => ({ ...state, machineSpeech: undefined }));
    });

    function allow(...allowed: ReturnType<typeof method>[]): void {
      runtimeStore.update((state) => ({ ...state, machineSpeech: { methods: allowed } }));
    }

    it('offers Off and the methods that are allowed and available, Off chosen first', () => {
      allow(method('browser'), method('local'), method('provider', { available: false }));
      render(BrowserSettingsView);
      // This browser has no recognition of its own, so the allowed one is not offered.
      expect(methods()).toEqual(['off *', 'local']);
    });

    it('offers the recognition of a browser that has one', () => {
      vi.stubGlobal('SpeechRecognition', class {});
      allow(method('browser'), method('local', { allowed: false }));
      render(BrowserSettingsView);
      expect(methods()).toEqual(['off *', 'browser']);
    });

    it('keeps the method and the language in this browser', async () => {
      allow(method('local'));
      render(BrowserSettingsView);
      expect(screen.queryByLabelText('Language you dictate in')).toBeNull();

      await fireEvent.click(screen.getByRole('radio', { name: /A local model on this machine/ }));
      const language = screen.getByLabelText<HTMLSelectElement>('Language you dictate in');
      expect([...language.options].slice(0, 4).map((option) => option.label)).toEqual([
        'Detected',
        'English',
        'Deutsch',
        'Català',
      ]);
      await fireEvent.change(language, { target: { value: 'de' } });

      expect(localStorage.getItem('pm_voice_method')).toBe('local');
      expect(localStorage.getItem('pm_voice_language')).toBe('de');
    });

    it('says that an English-only model needs English until it is chosen', async () => {
      const hint = 'The local model knows English only. Choose English to dictate with it.';
      chooseVoiceMethod('local');
      allow(method('local', { model: { english_only: true } }));
      render(BrowserSettingsView);
      expect(screen.getByText(hint)).toBeVisible();
      await fireEvent.change(screen.getByLabelText('Language you dictate in'), {
        target: { value: 'en' },
      });
      expect(screen.queryByText(hint)).toBeNull();
    });

    it('says which language the recognition of the browser takes', () => {
      vi.stubGlobal('SpeechRecognition', class {});
      chooseVoiceMethod('browser');
      allow(method('browser'));
      render(BrowserSettingsView);
      expect(
        screen.getByText(
          "This browser's recognition detects no language; while none is chosen it takes the app's.",
        ),
      ).toBeVisible();
    });

    it('shows a withdrawn method as off, takes no other, and has it back when it is allowed again', async () => {
      chooseVoiceMethod('local');
      allow(method('local'), method('provider'));
      render(BrowserSettingsView);
      expect(methods()).toEqual(['off', 'local *', 'provider']);
      allow(method('provider'));
      await waitFor(() => expect(methods()).toEqual(['off *', 'provider']));
      allow(method('local'), method('provider'));
      await waitFor(() => expect(methods()).toEqual(['off', 'local *', 'provider']));
    });
  });

  it('applies a theme at once and stores it under pm_theme', async () => {
    render(BrowserSettingsView);

    await fireEvent.click(screen.getByRole('radio', { name: 'Dark' }));

    expect(get(themeChoiceStore)).toBe('dark');
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');
    expect(document.documentElement.dataset.theme).toBe('dark');
  });

  it('applies a language at once and stores it under pm_locale', async () => {
    render(BrowserSettingsView);

    await fireEvent.click(screen.getByRole('radio', { name: 'Deutsch' }));

    await waitFor(() => expect(get(currentLocale)).toBe('de'));
    expect(localStorage.getItem('pm_locale')).toBe('de');
    // The texts of the panel are the other language now, without a reload.
    expect(
      screen.getByText('In diesem Browser gespeichert. Es wird nicht an die Maschine gesendet.'),
    ).toBeInTheDocument();
  });

  it('keeps the radio on the language the screen shows when a switch cannot load its catalogue', async () => {
    vi.mocked(apiClient.getMessages).mockRejectedValue(new Error('offline'));
    render(BrowserSettingsView);

    await fireEvent.click(screen.getByRole('radio', { name: 'Deutsch' }));

    await waitFor(() =>
      expect((screen.getByRole('radio', { name: 'English' }) as HTMLInputElement).checked).toBe(
        true,
      ),
    );
    expect((screen.getByRole('radio', { name: 'Deutsch' }) as HTMLInputElement).checked).toBe(
      false,
    );
    expect(get(currentLocale)).toBe('en');
  });

  it('announces the sentence that the choice is kept in this browser', () => {
    render(BrowserSettingsView);

    expect(screen.getByTestId('browser-settings')).toHaveTextContent(
      'Kept in this browser. It is not sent to the machine.',
    );
  });

  it('names each choice group once, with no heading repeating its legend (D5)', () => {
    render(BrowserSettingsView);

    expect(screen.queryAllByRole('heading')).toHaveLength(0);
    expect(screen.getAllByText('Theme')).toHaveLength(1);
    expect(screen.getAllByText('Language')).toHaveLength(1);
    expect(screen.getByRole('group', { name: 'Theme' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Language' })).toBeInTheDocument();
  });

  it('toggles single-key shortcuts browser-locally under pm_single_key_shortcuts', async () => {
    render(BrowserSettingsView);
    const toggle = screen.getByTestId('single-key-shortcuts-toggle') as HTMLInputElement;
    expect(toggle.checked).toBe(true);

    await fireEvent.click(toggle);
    expect(toggle.checked).toBe(false);
    expect(localStorage.getItem('pm_single_key_shortcuts')).toBe('false');
  });
});
