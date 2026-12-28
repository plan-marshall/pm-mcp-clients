import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import { get } from 'svelte/store';
import FirstCallView from './FirstCallView.svelte';
import { apiClient } from '../api/client';
import { askedAtFirstCall, settleFirstCall } from '../firstCall';
import { currentLocale, messagesStore } from '../i18n';
import { themeChoiceStore } from '../shell/preferences';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { loadMessages } from '../../test/catalogue-fixture';
import type { RuntimeState } from '../stores/runtime';

/** The first call of a browser (entry.adoc, The First Call). */
describe('FirstCallView', () => {
  /** @param overrides the fields this test sets */
  function arrange(overrides: Partial<RuntimeState> = {}): void {
    runtimeStore.set(
      makeRuntimeState({
        deviceLabel: 'Firefox on mbp-oliver',
        currentRoute: 'inbox',
        firstCall: { theme: true, language: true },
        ...overrides,
      }),
    );
  }

  /** @param languages the browser's own list */
  function browserWishes(...languages: string[]): void {
    vi.spyOn(navigator, 'languages', 'get').mockReturnValue(languages);
  }

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    themeChoiceStore.set('system');
    browserWishes('en');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale: string) =>
      loadMessages(locale as 'en' | 'de'),
    );
    vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue({
      language_interface: 'de',
      language_model: 'en',
    } as never);
    arrange();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    themeChoiceStore.set('system');
  });

  it('says under which name the browser is paired and asks for its two values', () => {
    render(FirstCallView);

    expect(screen.getByRole('status')).toHaveTextContent('Paired as Firefox on mbp-oliver');
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Set up this browser');
    expect(
      screen.getByText(
        'Both apply to this browser only. Later you change them in Settings, This browser.',
      ),
    ).toBeInTheDocument();
    expect(
      within(screen.getByRole('group', { name: 'Theme' })).getByLabelText('System'),
    ).toBeChecked();
    const language = screen.getByRole('group', { name: 'Language' });
    expect(within(language).getByLabelText('English')).toBeChecked();
    expect(within(language).getByLabelText('Deutsch')).not.toBeChecked();
    expect(screen.queryByTestId('mascot-figure')).toBeNull();
  });

  it('shows a choice at once and keeps neither before Save', async () => {
    render(FirstCallView);

    await fireEvent.click(screen.getByLabelText('Dark'));
    await fireEvent.click(screen.getByLabelText('Deutsch'));

    await waitFor(() =>
      expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
        'Richte diesen Browser ein',
      ),
    );
    expect(document.documentElement.dataset.theme).toBe('dark');
    expect(localStorage.getItem('pm_theme')).toBeNull();
    expect(localStorage.getItem('pm_locale')).toBeNull();
  });

  it('keeps both with Save and opens the app where it was going', async () => {
    render(FirstCallView);
    await fireEvent.click(screen.getByLabelText('Dark'));

    await fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    expect(localStorage.getItem('pm_theme')).toBe('dark');
    expect(localStorage.getItem('pm_locale')).toBe('en');
    expect(get(runtimeStore)).toMatchObject({ firstCall: null, currentRoute: 'inbox' });
  });

  it('is over for this visit where the browser refuses to keep the choices', async () => {
    const refused = vi.spyOn(localStorage, 'setItem').mockImplementation(() => {
      throw new DOMException('full', 'QuotaExceededError');
    });
    render(FirstCallView);

    await fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    refused.mockRestore();
    expect(get(runtimeStore).firstCall).toBeNull();
    expect(askedAtFirstCall()).toBeNull();
    localStorage.setItem('pm_theme', 'system');
    localStorage.setItem('pm_locale', 'en');
    settleFirstCall();
  });

  it('asks only for the value the browser does not keep, and leaves the other alone', async () => {
    localStorage.setItem('pm_theme', 'light');
    arrange({ firstCall: { theme: false, language: true } });
    render(FirstCallView);

    expect(screen.queryByRole('group', { name: 'Theme' })).toBeNull();
    expect(screen.getByRole('group', { name: 'Language' })).toBeInTheDocument();
    expect(
      screen.getByText(
        'It applies to this browser only. Later you change it in Settings, This browser.',
      ),
    ).toBeInTheDocument();

    await fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    expect(localStorage.getItem('pm_theme')).toBe('light');
    expect(localStorage.getItem('pm_locale')).toBe('en');
  });

  it('says why it starts in English where no wished language has a pack', async () => {
    browserWishes('fr-FR', 'it');
    render(FirstCallView);

    const reason =
      'Your browser asks for French. plan-marshall speaks English and German, so English is chosen.';
    expect(screen.getByText(reason)).toBeInTheDocument();

    await fireEvent.click(screen.getByLabelText('Deutsch'));
    await waitFor(() => expect(get(currentLocale)).toBe('de'));
    expect(screen.queryByText(/Dein Browser wünscht/)).toBeNull();
  });

  it('says nothing of a pack where the browser wishes a language the app speaks', () => {
    render(FirstCallView);

    expect(screen.queryByText(/Your browser asks for/)).toBeNull();
  });

  describe('on a machine that is set up', () => {
    it.each([
      [{ language_interface: 'de', language_model: 'en' }, 'English'],
      [{ language_interface: 'de', language_model: 'same' }, 'Deutsch'],
    ])('names the language of the models of %j', async (settings, language) => {
      vi.spyOn(apiClient, 'getMachineSettings').mockResolvedValue(settings as never);
      render(FirstCallView);

      expect(
        await screen.findByText(
          `Models on this machine write ${language}. That holds for every browser.`,
        ),
      ).toBeInTheDocument();
    });

    it('leaves the line out when the settings cannot be read', async () => {
      const read = vi
        .spyOn(apiClient, 'getMachineSettings')
        .mockRejectedValue(new Error('network_offline'));
      render(FirstCallView);

      await waitFor(() => expect(read).toHaveBeenCalled());
      expect(screen.queryByText(/Models on this machine/)).toBeNull();
    });

    it.each([
      ['Rename', '/settings?tab=access'],
      ['Languages in the Settings', '/settings?tab=setup'],
    ])('keeps both choices before %s opens its page', async (name, address) => {
      render(FirstCallView);
      await fireEvent.click(screen.getByLabelText('Dark'));

      await fireEvent.click(await screen.findByRole('button', { name }));

      expect(localStorage.getItem('pm_theme')).toBe('dark');
      expect(localStorage.getItem('pm_locale')).toBe('en');
      expect(get(runtimeStore)).toMatchObject({ firstCall: null, currentRoute: 'settings' });
      expect(`${window.location.pathname}${window.location.search}`).toBe(address);
    });
  });

  it('offers no way to the settings on a new machine', () => {
    arrange({ isOnboarded: false });
    const settings = vi.spyOn(apiClient, 'getMachineSettings');
    render(FirstCallView);

    expect(screen.getAllByRole('button')).toHaveLength(1);
    expect(screen.getByRole('button', { name: 'Save' })).toBeInTheDocument();
    expect(settings).not.toHaveBeenCalled();
  });
});
