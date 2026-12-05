import { describe, it, expect, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within, waitFor } from '@testing-library/svelte';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import RevokedView from './RevokedView.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { apiClient } from '../api/client';
import { themeChoiceStore } from '../shell/preferences';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';
import { loadMessages } from '../../test/catalogue-fixture';

/** The container query under which the figure is hidden: a page too narrow for it beside the card. */
const FIGURE_HIDDEN_NARROW = '@container revoked-view (max-width: 36rem)';

describe('RevokedView component', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: false,
        isOnboarded: true,
        deviceLabel: 'Firefox on mbp-oliver',
        machineName: 'mbp-oliver',
        currentRoute: 'revoked',
        currentState: null,
        isRevoked: true,
        revokedReason: 'device_revoked',
        revokedInfo: {
          reason: 'device_revoked',
          revoked_by: 'the terminal client',
          revoked_at: 'today at 14:10',
        },
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );
  });

  it('renders revoked title, reason and how to pair back', () => {
    render(RevokedView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'This browser is no longer paired',
    );
    expect(screen.getByTestId('revoked-reason')).toHaveTextContent(
      'It was revoked in the terminal today at 14:10.',
    );
    expect(
      screen.getByText(/To use the web app here again, pair it with a new code/i),
    ).toBeInTheDocument();
    expect(screen.getByTestId('pair-browser-button')).toHaveTextContent('Pair this browser');
  });

  it('offers the theme and language choices and applies them at once', async () => {
    themeChoiceStore.set('system');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale: string) =>
      loadMessages(locale as 'en' | 'de'),
    );

    try {
      render(RevokedView);

      expect(screen.getByTestId('revoked-preferences')).toBeInTheDocument();
      expect(screen.getByTestId('revoked-theme-dark')).toBeInTheDocument();
      expect(screen.getByTestId('revoked-language-toggle')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('radio', { name: 'Dark' }));
      expect(get(themeChoiceStore)).toBe('dark');
      expect(document.documentElement.dataset.theme).toBe('dark');

      await fireEvent.click(screen.getByTestId('revoked-language-toggle'));
      await waitFor(() => expect(get(currentLocale)).toBe('de'));
      expect(screen.getByTestId('revoked-theme-dark')).toHaveTextContent('Dunkel');
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
      themeChoiceStore.set('system');
    }
  });

  describe('reason lines (the reasons the wire sends)', () => {
    const reasonCases: Array<[string, Record<string, string> | null, string]> = [
      [
        'a device (device_revoked, revoked_by a device label)',
        { reason: 'device_revoked', revoked_by: 'iPad (Safari)', revoked_at: '14:32' },
        'It was revoked from iPad (Safari) 14:32.',
      ],
      [
        'the terminal (device_revoked, revoked_by terminal)',
        { reason: 'device_revoked', revoked_by: 'terminal', revoked_at: '14:32' },
        'It was revoked in the terminal 14:32.',
      ],
      [
        'the terminal client label the mock sends',
        { reason: 'device_revoked', revoked_by: 'the terminal client', revoked_at: 'today at 14:10' },
        'It was revoked in the terminal today at 14:10.',
      ],
      [
        'a device whose label contains terminal',
        { reason: 'device_revoked', revoked_by: 'Terminal Mac', revoked_at: '14:32' },
        'It was revoked from Terminal Mac 14:32.',
      ],
      [
        'expiry (device_expired)',
        { reason: 'device_expired', revoked_at: 'yesterday' },
        'It expired after not being used since yesterday.',
      ],
      ['no reason (the page was not open)', null, 'Its pairing is no longer accepted.'],
      [
        'a device_revoked with no actor',
        { reason: 'device_revoked', revoked_by: '', revoked_at: '14:32' },
        'Its pairing is no longer accepted.',
      ],
      [
        'a device_revoked with no time',
        { reason: 'device_revoked', revoked_by: 'Firefox' },
        'Its pairing is no longer accepted.',
      ],
      [
        'an expired device with no time',
        { reason: 'device_expired' },
        'Its pairing is no longer accepted.',
      ],
    ];

    it.each(reasonCases)('shows the line for %s', (_label, revokedInfo, expected) => {
      runtimeStore.update((s) => ({ ...s, revokedInfo, revokedReason: '' }));
      render(RevokedView);
      expect(screen.getByTestId('revoked-reason')).toHaveTextContent(expected);
    });

    it('updates reason text when locale messages change dynamically', async () => {
      runtimeStore.update((s) => ({
        ...s,
        revokedInfo: {
          reason: 'device_revoked',
          revoked_by: 'terminal',
          revoked_at: '14:32',
        },
      }));

      try {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
        render(RevokedView);
        expect(screen.getByTestId('revoked-reason')).toHaveTextContent(
          'It was revoked in the terminal 14:32.',
        );

        currentLocale.set('de');
        messagesStore.set(loadMessages('de'));
        await tick();
        expect(screen.getByTestId('revoked-reason')).toHaveTextContent(
          'Er wurde 14:32 im Terminal entfernt.',
        );
      } finally {
        currentLocale.set('en');
        messagesStore.set(loadMessages('en'));
      }
    });
  });

  describe('the figure', () => {
    it('draws the access-ended figure, full, at 180 px', () => {
      render(RevokedView);
      const figure = within(screen.getByTestId('revoked-view')).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('data-pose', 'access-ended');
      expect(figure).toHaveAttribute('data-crop', 'full');
      expect(figure).toHaveAttribute('height', '180');
      expect(figure).toHaveAttribute('alt', '');
      expect(figure).toHaveAttribute('aria-hidden', 'true');
    });

    it('stands beside the text, never above it or inside the card', () => {
      render(RevokedView);
      const view = screen.getByTestId('revoked-view');
      const figure = within(view).getByTestId('mascot-figure');
      const card = screen.getByRole('heading', { level: 1 }).closest('.revoked-card');

      expect(figure.parentElement).toBe(view);
      expect(card?.parentElement).toBe(view);
      expect(card?.querySelector('img')).toBeNull();
    });

    it('sets no style attribute', () => {
      const { container } = render(RevokedView);

      expect(container.querySelectorAll('[style]')).toHaveLength(0);
    });
  });

  describe('the narrow page', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'RevokedView.svelte'));

    it('makes the page, not the viewport, the width the figure follows', () => {
      const topLevel = withoutBlocks(stylesheet, FIGURE_HIDDEN_NARROW);

      expect(ruleOf(topLevel, '.revoked-view')).toMatch(
        /container:\s*revoked-view\s*\/\s*inline-size\s*;/,
      );
      expect(stylesheet).not.toMatch(/@media[^{]*max-width/);
    });

    it('hides the figure where the page is narrow, and never stacks it', () => {
      const narrow = blockOf(stylesheet, FIGURE_HIDDEN_NARROW);

      expect(ruleOf(narrow, '.revoked-view :global(.mascot-figure)')).toMatch(
        /display:\s*none\s*;/,
      );
      expect(stylesheet).not.toMatch(/flex-direction:\s*column/);
    });

    it('lets the card take the width the figure leaves', () => {
      expect(ruleOf(stylesheet, '.revoked-card')).toMatch(/width:\s*100%\s*;/);
    });
  });

  it('navigates to pairing page when pair button is clicked', async () => {
    render(RevokedView);

    const btn = screen.getByTestId('pair-browser-button');
    await fireEvent.click(btn);

    const state = get(runtimeStore);
    expect(state.currentRoute).toBe('pair');
    expect(state.isRevoked).toBe(false);
  });
});
