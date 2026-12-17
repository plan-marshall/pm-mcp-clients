import { describe, it, expect, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { get } from 'svelte/store';
import { render, screen, fireEvent, within, waitFor } from '@testing-library/svelte';
import PairingView from './PairingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { currentLocale, messagesStore } from '../i18n';
import { apiClient } from '../api/client';
import { themeChoiceStore } from '../shell/preferences';
import { loadMessages } from '../../test/catalogue-fixture';
import { makeRuntimeState } from '../test/runtimeState';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';

/**
 * The pairing page (entry.adoc, The Pairing Page): the form, the revoked banner, and the `welcome`
 * hero beside the card, whose stylesheet hides it where the page is too narrow to hold both and
 * below the free-height threshold, and switches the brand icon from 28 px to 64 px with it.
 */

const COMPONENT_PATH = path.resolve(__dirname, 'PairingView.svelte');

/**
 * The container query under which the hero is hidden: a page too narrow for the hero beside a
 * whole card. It reads the page's width, not the viewport's, which the rail also takes from.
 */
const HERO_HIDDEN_NARROW = '@container pairing-page (max-width: 50rem)';

/** The media query under which the hero is hidden: too little free height. */
const HERO_HIDDEN_SHORT = '@media (max-height: 520px)';

/** Both conditions that hide the hero; each one carries the whole switch of the brand block. */
const HERO_HIDDEN = [
  ['the page is narrow', HERO_HIDDEN_NARROW],
  ['the page is short', HERO_HIDDEN_SHORT],
] as const;

describe('PairingView component', () => {
  const stylesheet = stylesheetOf(COMPONENT_PATH);

  beforeEach(() => {
    runtimeStore.set(
      makeRuntimeState({
        isInitialized: true,
        isPaired: false,
        isOnboarded: false,
        deviceLabel: '',
        machineName: 'mbp-oliver',
        currentRoute: 'pair',
        currentState: null,
        isRevoked: false,
        revokedReason: '',
        isOffline: false,
        isListenerClosed: false,
        completedSteps: 0,
        activeStep: 1,
      }),
    );
  });

  it('offers the theme and language choices and applies them at once', async () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    themeChoiceStore.set('system');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale: string) =>
      loadMessages(locale as 'en' | 'de'),
    );

    try {
      render(PairingView);

      expect(screen.getByTestId('pairing-preferences')).toBeInTheDocument();
      expect(screen.getByTestId('pairing-theme-dark')).toBeInTheDocument();
      expect(screen.getByTestId('pairing-language-toggle')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('radio', { name: 'Dark' }));
      expect(get(themeChoiceStore)).toBe('dark');
      expect(document.documentElement.dataset.theme).toBe('dark');

      await fireEvent.click(screen.getByTestId('pairing-language-toggle'));
      await waitFor(() => expect(get(currentLocale)).toBe('de'));
      // The texts are in the other language now: the theme option reads German.
      expect(screen.getByTestId('pairing-theme-dark')).toHaveTextContent('Dunkel');
    } finally {
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
      themeChoiceStore.set('system');
    }
  });

  it('places the pairing form before the theme and language controls in DOM order', () => {
    render(PairingView);

    const form = document.querySelector('.pair-card__form') as HTMLElement;
    const preferences = screen.getByTestId('pairing-preferences');
    expect(form).not.toBeNull();
    expect(form.compareDocumentPosition(preferences) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('renders pairing page title and input with CodeField', () => {
    render(PairingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Pair this browser');
    const input = screen.getByLabelText(/code/i);
    expect(input).toBeInTheDocument();
    expect(input).toHaveClass('code-field__input');
  });

  it.each([
    ['lowercase with dash', 'kxqb-mrtn'],
    ['lowercase without dash', 'kxqbmrtn'],
    ['uppercase with dash', 'KXQB-MRTN'],
    ['uppercase without dash', 'KXQBMRTN'],
  ])('accepts the code in %s and enables the pair button', async (_label, code) => {
    render(PairingView);

    const input = screen.getByLabelText(/code/i);
    const submitBtn = screen.getByRole('button', { name: /pair this browser/i });

    expect(submitBtn).toBeDisabled();
    await fireEvent.input(input, { target: { value: code } });
    expect(submitBtn).not.toBeDisabled();
  });

  it.each([
    ['empty', ''],
    ['4 characters', 'kxqb'],
    ['7 characters', 'KXQB-MR'],
  ])('disables pairing button below eight characters (%s)', async (_label, partialCode) => {
    render(PairingView);

    const input = screen.getByLabelText(/code/i);
    const submitBtn = screen.getByRole('button', { name: /pair this browser/i });

    if (partialCode) {
      await fireEvent.input(input, { target: { value: partialCode } });
    }
    expect(submitBtn).toBeDisabled();
  });

  it('renders the line under the field for a failed code as FieldError', () => {
    runtimeStore.update((s) => ({
      ...s,
      pairingFailed: true,
    }));

    const { container } = render(PairingView);

    const input = screen.getByLabelText(/code/i);
    expect(input).toHaveAttribute('aria-invalid', 'true');
    const describedBy = input.getAttribute('aria-describedby') ?? '';
    expect(describedBy).toContain('pairing-code-error');

    const err = container.querySelector('.field-error');
    expect(err).toBeInTheDocument();
    expect(err).toHaveAttribute('id', 'pairing-code-error');
    expect(err).toHaveTextContent('A code works once. Get a fresh one in a terminal of the machine.');

    // No top-level alert banner should be rendered
    expect(container.querySelector('.alert--danger')).toBeNull();
  });

  it('renders the two commands to get a code as Chips that copy on click', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.assign(navigator, {
      clipboard: { writeText },
    });

    const { container } = render(PairingView);

    const chips = container.querySelectorAll('.chip');
    expect(chips).toHaveLength(2);

    const localChip = chips[0];
    const remoteChip = chips[1];

    expect(localChip).toHaveTextContent('pm-operator web open --pair');
    expect(remoteChip).toHaveTextContent('pm-operator web pair');

    await fireEvent.click(localChip);
    expect(writeText).toHaveBeenCalledWith('pm-operator web open --pair');

    await fireEvent.click(remoteChip);
    expect(writeText).toHaveBeenCalledWith('pm-operator web pair');
  });

  it('displays revoked banner when device was revoked', () => {
    runtimeStore.update((s) => ({
      ...s,
      isRevoked: true,
      revokedReason: 'It was revoked in the terminal at 14:32.',
    }));

    render(PairingView);

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent(
      'This browser is no longer paired',
    );
    expect(screen.getByText('It was revoked in the terminal at 14:32.')).toBeInTheDocument();
  });

  it('gives the pairing spinner the catalogue label while pairing is in flight', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(() => new Promise(() => {}));
    try {
      const { container } = render(PairingView);

      await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'KXQB-MRTN' } });
      await fireEvent.click(screen.getByRole('button', { name: /pair this browser/i }));

      const loading = container.querySelector('.pair-card__loading');
      expect(loading).not.toBeNull();
      const spinner = loading?.querySelector('.spinner');
      expect(spinner).toHaveAttribute('aria-label', 'Pairing this browser …');
    } finally {
      fetchSpy.mockRestore();
    }
  });

  it('hides the duplicate pairing paragraph under prefers-reduced-motion: reduce', () => {
    const reduceBlock = blockOf(stylesheet, '@media (prefers-reduced-motion: reduce)');
    expect(ruleOf(reduceBlock, '.pair-card__loading-text')).toMatch(/display:\s*none\s*;/);
  });

  describe('the hero', () => {
    it('draws the welcome figure, full, at 320 px beside the card', () => {
      render(PairingView);
      const hero = screen.getByTestId('pairing-hero');
      const figure = within(hero).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('data-pose', 'welcome');
      expect(figure).toHaveAttribute('data-crop', 'full');
      expect(figure).toHaveAttribute('height', '320');
      expect(within(screen.getByTestId('pairing-view')).queryByTestId('mascot-figure')).toBeNull();
    });

    it('loads the figure eagerly and enters it once', () => {
      render(PairingView);
      const figure = within(screen.getByTestId('pairing-hero')).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('loading', 'eager');
      expect(figure).toHaveClass('mascot-figure--entrance');
    });

    it('does not load eagerly on a narrow screen where the stylesheet hides it', () => {
      const originalWidth = window.innerWidth;
      try {
        window.innerWidth = 500;
        render(PairingView);
        const figure = within(screen.getByTestId('pairing-hero')).getByTestId('mascot-figure');
        expect(figure).not.toHaveAttribute('loading', 'eager');
      } finally {
        window.innerWidth = originalWidth;
      }
    });

    it('keeps the figure decorative', () => {
      render(PairingView);
      const figure = within(screen.getByTestId('pairing-hero')).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('alt', '');
      expect(figure).toHaveAttribute('aria-hidden', 'true');
    });

    it('is placed and hidden by the stylesheet, never by a style attribute', () => {
      const { container } = render(PairingView);

      expect(container.querySelectorAll('[style]')).toHaveLength(0);
    });

    it.each(HERO_HIDDEN)('is hidden where %s', (_case, opener) => {
      const hidden = blockOf(stylesheet, opener);

      expect(ruleOf(hidden, '.pairing-page__hero')).toMatch(/display:\s*none\s*;/);
    });

    it('is hidden by the width of the page, never by the width of the viewport', () => {
      const topLevel = withoutBlocks(stylesheet, HERO_HIDDEN_NARROW, HERO_HIDDEN_SHORT);

      expect(ruleOf(topLevel, '.pairing-frame')).toMatch(
        /container:\s*pairing-page\s*\/\s*inline-size\s*;/,
      );
      expect(ruleOf(topLevel, '.pairing-page__hero')).not.toMatch(/display:\s*none/);
      // The phone rules of the viewport shape the card only; the hero follows the page.
      expect(blockOf(stylesheet, '@media (max-width: 767px)')).not.toContain('.pairing-page__hero');
      expect(blockOf(stylesheet, '@media (max-width: 767px)')).not.toContain('.pair-card__mark');
    });

    it('stands inside the query container, which the page itself is not', () => {
      render(PairingView);
      const hero = screen.getByTestId('pairing-hero');

      expect(hero.closest('.pairing-frame')).not.toBeNull();
      expect(hero.parentElement).toHaveClass('pairing-page');
      expect(hero.parentElement?.parentElement).toHaveClass('pairing-frame');
    });

    it('drops the page margin where the page is narrow', () => {
      const narrow = blockOf(stylesheet, HERO_HIDDEN_NARROW);

      expect(ruleOf(narrow, '.pairing-page')).toMatch(/padding:\s*0\s*;/);
      expect(ruleOf(narrow, '.pairing-page')).toMatch(/margin:\s*var\(--space-4\) auto\s*;/);
    });
  });

  describe('the brand block', () => {
    it('carries the icon at 28 px and at 64 px, beside the wordmark', () => {
      render(PairingView);

      const withHero = screen.getByTestId('pairing-mark-28');
      const alone = screen.getByTestId('pairing-mark-64');
      expect(within(withHero).getByTestId('brand-mark')).toHaveAttribute('data-size', '28');
      expect(within(alone).getByTestId('brand-mark')).toHaveAttribute('data-size', '64');
      expect(withHero.parentElement).toHaveTextContent('plan-marshall');
    });

    it('shows the 28 px icon beside the wordmark while the hero shows', () => {
      const topLevel = withoutBlocks(stylesheet, HERO_HIDDEN_NARROW, HERO_HIDDEN_SHORT);

      expect(ruleOf(topLevel, '.pair-card__mark')).toMatch(/display:\s*inline-flex\s*;/);
      expect(ruleOf(topLevel, '.pair-card__mark--alone')).toMatch(/display:\s*none\s*;/);
      // Only the hero-hiding rules hide the 28 px icon; outside them, it keeps the shared display.
      expect(topLevel).not.toContain('.pair-card__mark--with-hero');
      expect(ruleOf(topLevel, '.pair-card__brand')).not.toMatch(/flex-direction:\s*column/);
    });

    it.each(HERO_HIDDEN)('shows the 64 px icon above the wordmark where %s', (_case, opener) => {
      const hidden = blockOf(stylesheet, opener);

      expect(ruleOf(hidden, '.pair-card__mark--with-hero')).toMatch(/display:\s*none\s*;/);
      expect(ruleOf(hidden, '.pair-card__mark--alone')).not.toMatch(/display:\s*none/);
      expect(ruleOf(hidden, '.pair-card__brand')).toMatch(/flex-direction:\s*column\s*;/);
    });
  });

  describe('the revoked banner', () => {
    it('takes no figure, and the page keeps the welcome hero alone', () => {
      runtimeStore.update((s) => ({
        ...s,
        isRevoked: true,
        revokedReason: 'It was revoked in the terminal at 14:32.',
      }));

      render(PairingView);
      const banner = screen.getByRole('heading', { level: 2 }).closest('.revoked-banner');
      const figures = screen.getAllByTestId('mascot-figure');

      expect(banner).not.toBeNull();
      expect(banner?.querySelector('img')).toBeNull();
      expect(figures).toHaveLength(1);
      expect(figures[0]).toHaveAttribute('data-pose', 'welcome');
    });
  });
});
