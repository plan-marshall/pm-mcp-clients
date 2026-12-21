import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import BrowserSettingsView from './BrowserSettingsView.svelte';
import { currentLocale, messagesStore, setLocale, forgetVisitChoice } from '../i18n';
import { apiClient } from '../api/client';
import { loadMessages } from '../../test/catalogue-fixture';
import { themeChoiceStore } from '../shell/preferences';
import { THEME_STORAGE_KEY } from '../theme';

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
    expect((screen.getByRole('radio', { name: 'Deutsch' }) as HTMLInputElement).checked).toBe(false);

    expect(screen.queryByRole('button', { name: /save/i })).toBeNull();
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
      expect(
        (screen.getByRole('radio', { name: 'English' }) as HTMLInputElement).checked,
      ).toBe(true),
    );
    expect((screen.getByRole('radio', { name: 'Deutsch' }) as HTMLInputElement).checked).toBe(false);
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
