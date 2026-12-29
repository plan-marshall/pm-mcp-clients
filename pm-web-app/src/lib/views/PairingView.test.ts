import { describe, it, expect, afterEach, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within, waitFor } from '@testing-library/svelte';
import { get } from 'svelte/store';
import PairingView from './PairingView.svelte';
import { runtimeStore } from '../stores/runtime';
import { currentLocale, messagesStore } from '../i18n';
import { apiClient } from '../api/client';
import { ClientError, StorageUnavailableError } from '../api/errors';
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

/** The container query under which the card reaches both edges of the page: a phone. */
const CARD_FILLS_PAGE = '@container pairing-page (max-width: 30rem)';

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

  it('carries neither theme nor language: both are asked once the browser is paired', () => {
    render(PairingView);

    expect(screen.queryAllByRole('radio')).toHaveLength(0);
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
      refusedCode: 'KXQB-MRTN',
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

  it('offers a visible Copy beside each of the two commands', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.assign(navigator, { clipboard: { writeText } });
    render(PairingView);

    for (const command of ['pm-operator web open --pair', 'pm-operator web pair']) {
      expect(screen.getByText(command)).toBeInTheDocument();
      const copy = screen.getByRole('button', { name: `Copy ${command}` });
      expect(copy).toHaveTextContent('Copy');

      await fireEvent.click(copy);

      expect(writeText).toHaveBeenLastCalledWith(command);
    }
  });

  describe('the QR code of a refused code', () => {
    /** The line below the QR code, which stands with it and is drawn without a wait. */
    const hint = /^It carries the pairing code and reaches no server\./;

    /** Types a code and submits it. */
    async function submit(code: string): Promise<void> {
      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: code } });
      await fireEvent.click(screen.getByRole('button', { name: 'Pair this browser' }));
    }

    it('goes with the refusal and comes back, without the refusal, for another code', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
      const refusal = 'A code works once. Get a fresh one in a terminal of the machine.';
      render(PairingView);

      await submit('KXQB-MRTN');
      expect(await screen.findByText(refusal)).toBeInTheDocument();
      expect(screen.queryByText(hint)).toBeNull();

      // The same code in another spelling is still the refused one.
      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: 'kxqbmrtn' } });
      expect(screen.queryByText(hint)).toBeNull();

      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: 'ABCD-EFGH' } });
      expect(screen.getByText(hint)).toBeInTheDocument();
      expect(await screen.findByTestId('pairing-qr')).toBeInTheDocument();
      expect(screen.queryByText(refusal)).toBeNull();
    });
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
      expect(blockOf(stylesheet, CARD_FILLS_PAGE)).not.toContain('.pairing-page__hero');
      expect(blockOf(stylesheet, CARD_FILLS_PAGE)).not.toContain('.pair-card__mark');
    });

    it('stands inside the query container, which the page itself is not', () => {
      render(PairingView);
      const hero = screen.getByTestId('pairing-hero');

      expect(hero.closest('.pairing-frame')).not.toBeNull();
      expect(hero.parentElement).toHaveClass('pairing-page');
      expect(hero.parentElement?.parentElement).toHaveClass('pairing-frame');
    });

    it('keeps the page margin without the hero, and drops it only where the card fills the page', () => {
      const narrow = blockOf(stylesheet, HERO_HIDDEN_NARROW);
      const filled = blockOf(stylesheet, CARD_FILLS_PAGE);

      expect(ruleOf(narrow, '.pairing-page')).toMatch(/margin:\s*var\(--space-4\) auto\s*;/);
      expect(ruleOf(narrow, '.pairing-page')).not.toMatch(/padding/);
      expect(ruleOf(filled, '.pairing-page')).toMatch(/padding:\s*0\s*;/);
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

  describe('a code the address brought and the runtime refused', () => {
    beforeEach(() => {
      runtimeStore.update((s) => ({ ...s, pairingFailed: true, refusedCode: 'KXQB-MRTN' }));
    });

    it('is refused still when it is typed again', async () => {
      render(PairingView);

      await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'kxqbmrtn' } });

      expect(screen.getByText(/A code works once/)).toBeInTheDocument();
      expect(screen.queryByTestId('pairing-qr')).toBeNull();
    });

    it('is the newer refusal after one of the form, and goes with another code alone', async () => {
      runtimeStore.update((s) => ({ ...s, pairingFailed: false }));
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
      render(PairingView);
      const field = screen.getByLabelText(/code/i);
      await fireEvent.input(field, { target: { value: 'ABCD-EFGH' } });
      await fireEvent.click(screen.getByRole('button', { name: 'Pair this browser' }));
      await screen.findByText(/A code works once/);

      runtimeStore.update((s) => ({ ...s, pairingFailed: true }));
      await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'KXQB-MRTN' } });

      expect(screen.getByText(/A code works once/)).toBeInTheDocument();
    });

    it('is no refusal where the runtime was not reached: the code may be typed again', async () => {
      runtimeStore.update((s) => ({ ...s, refusedCode: undefined }));
      render(PairingView);
      expect(screen.getByText(/The machine cannot be reached right now/)).toBeInTheDocument();

      await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'KXQB-MRTN' } });

      expect(screen.queryByText(/The machine cannot be reached right now/)).toBeNull();
      expect(await screen.findByTestId('pairing-qr')).toBeInTheDocument();
    });

    it('is answered for good once another complete code was typed', async () => {
      render(PairingView);
      const field = screen.getByLabelText(/code/i);
      await fireEvent.input(field, { target: { value: 'ABCD-EFGH' } });
      expect(screen.queryByText(/A code works once/)).toBeNull();

      await fireEvent.input(field, { target: { value: 'ABCD-EFG' } });

      expect(screen.queryByText(/A code works once/)).toBeNull();
    });
  });

  describe('a browser that keeps no site data (WC-032)', () => {
    const noSiteData =
      'This browser keeps no site data, so it cannot stay paired. Allow site data for this address and try again.';

    const fresh = 'A code works once. Get a fresh one in a terminal of the machine.';

    /** Types a code and submits it. */
    async function submit(code: string): Promise<void> {
      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: code } });
      await fireEvent.click(screen.getByRole('button', { name: 'Pair this browser' }));
    }

    it('is told that storage is the cause, and keeps the code that was never sent', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new StorageUnavailableError(false));
      render(PairingView);

      await submit('KXQB-MRTN');

      expect(await screen.findByText(noSiteData)).toBeInTheDocument();
      expect(screen.queryByText(/A code works once/)).toBeNull();
      expect(screen.getByLabelText('Code')).toHaveValue('KXQB-MRTN');
    });

    it('does not offer a code again that the runtime redeemed before the storage failed', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new StorageUnavailableError(true));
      render(PairingView);

      await submit('KXQB-MRTN');

      // The code is used up, so the page does not end on "try again": a fresh code is needed.
      expect(await screen.findByText(`${noSiteData} ${fresh}`)).toBeInTheDocument();
      expect(screen.getByLabelText('Code')).toHaveValue('');
      expect(screen.queryByTestId('pairing-qr')).toBeNull();
    });

    it('asks for a fresh code too where the address brought the code that was redeemed', () => {
      runtimeStore.update((s) => ({
        ...s,
        pairingFailed: true,
        pairingNoSiteData: true,
        pairingCodeSpent: true,
        refusedCode: 'KXQB-MRTN',
      }));

      render(PairingView);

      expect(screen.getByText(`${noSiteData} ${fresh}`)).toBeInTheDocument();
    });

    it("takes all of the address's refusal off the store once another complete code is typed", async () => {
      runtimeStore.update((s) => ({
        ...s,
        pairingFailed: true,
        pairingNoSiteData: true,
        pairingCodeSpent: true,
        refusedCode: 'KXQB-MRTN',
      }));
      render(PairingView);

      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: 'ABCD-EFGH' } });

      expect(get(runtimeStore)).toMatchObject({
        pairingFailed: false,
        pairingNoSiteData: false,
        pairingCodeSpent: false,
      });
      expect(screen.queryByText(new RegExp(noSiteData.slice(0, 30)))).toBeNull();
    });

    it('is told the same for a code the address brought', () => {
      runtimeStore.update((s) => ({
        ...s,
        pairingFailed: true,
        pairingNoSiteData: true,
        refusedCode: 'KXQB-MRTN',
      }));

      render(PairingView);

      expect(screen.getByText(noSiteData)).toBeInTheDocument();
      expect(screen.queryByText(/A code works once/)).toBeNull();
    });

    it('says that the machine was not reached for a pairing that ran out of its time', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new ClientError('timeout'));
      render(PairingView);

      await submit('KXQB-MRTN');

      expect(
        await screen.findByText(/The machine cannot be reached right now/),
      ).toBeInTheDocument();
      expect(screen.queryByText(/A code works once/)).toBeNull();
    });

    it('says that the answer could not be read where the runtime sent no pairing record', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new ClientError('invalid_response'));
      render(PairingView);

      await submit('KXQB-MRTN');

      expect(
        await screen.findByText(/The machine sent an answer this client cannot read/),
      ).toBeInTheDocument();
      expect(screen.queryByText(/A code works once/)).toBeNull();
    });
  });

  it('says that the answer was not readable for a code the address brought, and the code may be typed again', async () => {
    runtimeStore.update((s) => ({ ...s, pairingFailed: true, pairingUnreadable: true }));

    render(PairingView);

    const unreadable = loadMessages('en')['common.error.invalid_response.title'];
    expect(screen.getByText(unreadable)).toBeInTheDocument();
    expect(screen.queryByText(/A code works once/)).toBeNull();
    expect(screen.queryByText(/cannot be reached/)).toBeNull();

    // The code is not a refused one: typed again, the line goes and the code is offered.
    await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'KXQB-MRTN' } });
    expect(screen.queryByText(unreadable)).toBeNull();
    expect(get(runtimeStore).pairingUnreadable).toBe(false);
  });

  describe('the focus after a refused code (WC-154)', () => {
    it('stands in the code field once the form is back', async () => {
      vi.spyOn(apiClient, 'pair').mockRejectedValue(new Error('invalid_code'));
      render(PairingView);
      await fireEvent.input(screen.getByLabelText('Code'), { target: { value: 'KXQB-MRTN' } });
      const act = screen.getByRole('button', { name: 'Pair this browser' });
      act.focus();

      await fireEvent.click(act);

      await screen.findByText(/A code works once/);
      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
    });

    it('stands in the code field for a code the address brought', async () => {
      runtimeStore.update((s) => ({ ...s, pairingFailed: true, refusedCode: 'KXQB-MRTN' }));

      render(PairingView);

      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
    });

    it('goes there when the address brings a refused code to the open page', async () => {
      render(PairingView);
      expect(screen.getByLabelText('Code')).not.toHaveFocus();

      runtimeStore.update((s) => ({ ...s, pairingFailed: true, refusedCode: 'KXQB-MRTN' }));

      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
    });

    it('goes there again for the next code of the address that is refused while the first refusal stands', async () => {
      runtimeStore.update((s) => ({
        ...s,
        pairingFailed: true,
        pairingRefusals: 1,
        refusedCode: 'KXQB-MRTN',
      }));
      render(PairingView);
      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
      const copy = screen.getAllByRole('button', { name: /copy/i })[0];
      copy.focus();

      // The address brings another code, refused too: the failure stands, the refusal is a new one.
      runtimeStore.update((s) => ({ ...s, pairingRefusals: 2, refusedCode: 'ABCD-EFGH' }));

      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
    });

    it('is not taken again while the refusal stands and the store changes', async () => {
      runtimeStore.update((s) => ({ ...s, pairingFailed: true, refusedCode: 'KXQB-MRTN' }));
      render(PairingView);
      await waitFor(() => expect(screen.getByLabelText('Code')).toHaveFocus());
      const copy = screen.getAllByRole('button', { name: /copy/i })[0];
      copy.focus();

      // Another change of the store, which the page draws: its heading says so once it followed.
      runtimeStore.update((s) => ({ ...s, isRevoked: true }));
      await waitFor(() =>
        expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
          loadMessages('en')['web.revoked.page.title'],
        ),
      );

      expect(copy).toHaveFocus();
    });
  });

  it('says that the pairing ended again, and asks for another code', async () => {
    // The app offers a way to the start; without the pairing nothing may lead there.
    window.history.replaceState(null, '', '/pair');
    vi.spyOn(apiClient, 'pair').mockResolvedValue({
      device_secret: 'pmw_1',
      device_id: 'dev-1',
      label: 'Firefox',
    });
    // The secret is gone again when the status is read.
    vi.spyOn(apiClient, 'getStatus').mockRejectedValue(new Error('unauthorized'));
    localStorage.clear();
    render(PairingView);
    await fireEvent.input(screen.getByLabelText(/code/i), { target: { value: 'KXQB-MRTN' } });

    await fireEvent.click(screen.getByRole('button', { name: 'Pair this browser' }));

    await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveFocus());
    expect(screen.getByRole('alert')).toHaveTextContent('Its pairing is no longer accepted.');
    expect(screen.getByLabelText(/code/i)).toHaveValue('');
    expect(screen.queryByTestId('pairing-qr')).toBeNull();
    expect(window.location.pathname).toBe('/pair');
  });

  describe('the page of an ended pairing', () => {
    /** @param revokedInfo what the runtime reported, or null when no page was open */
    function ended(revokedInfo: Record<string, string> | null): void {
      runtimeStore.update((s) => ({
        ...s,
        isRevoked: true,
        currentRoute: 'revoked',
        revokedInfo: revokedInfo as never,
      }));
    }

    beforeEach(() => {
      vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 9, 16, 18, 45) });
    });

    afterEach(() => {
      vi.useRealTimers();
      currentLocale.set('en');
      messagesStore.set(loadMessages('en'));
    });

    /** 14:32 of the pinned day, in the zone of the browser, as the runtime sends an instant. */
    const TODAY = new Date(2026, 9, 16, 14, 32).toISOString();
    const EARLIER = new Date(2026, 8, 2, 9, 5).toISOString();

    it.each([
      [
        'a device',
        {
          reason: 'device_revoked',
          channel: 'web',
          device: 'iPad (Safari)',
          revoked_at: TODAY,
        },
        'It was revoked from iPad (Safari) today 14:32.',
        'Er wurde heute 14:32 von iPad (Safari) aus entfernt.',
      ],
      [
        'the terminal',
        { reason: 'device_revoked', channel: 'cli', revoked_at: EARLIER },
        'It was revoked in the terminal 2 Sept, 09:05.',
        'Er wurde 2. Sept., 09:05 im Terminal entfernt.',
      ],
      [
        'a device whose label is the word for the terminal',
        { reason: 'device_revoked', channel: 'web', device: 'terminal', revoked_at: TODAY },
        'It was revoked from terminal today 14:32.',
        'Er wurde heute 14:32 von terminal aus entfernt.',
      ],
      [
        'the idle time, with the last use',
        { reason: 'device_expired', revoked_at: EARLIER },
        'It expired after not being used since 2 Sept, 09:05.',
        'Er ist abgelaufen, weil er seit 2. Sept., 09:05 nicht benutzt wurde.',
      ],
      [
        'the idle time alone',
        { reason: 'device_expired' },
        'It expired because it was not used for a long time.',
        'Er ist abgelaufen, weil er lange nicht benutzt wurde.',
      ],
      [
        'a browser the runtime did not name',
        { reason: 'device_revoked', channel: 'web', revoked_at: TODAY },
        'Its pairing is no longer accepted.',
        'Seine Kopplung wird nicht mehr akzeptiert.',
      ],
      [
        'a refused request',
        { reason: 'unauthorized' },
        'Its pairing is no longer accepted.',
        'Seine Kopplung wird nicht mehr akzeptiert.',
      ],
      [
        'a moment that is no instant',
        { reason: 'device_revoked', channel: 'cli', revoked_at: 'some time' },
        'Its pairing is no longer accepted.',
        'Seine Kopplung wird nicht mehr akzeptiert.',
      ],
    ])('says why it ended by %s, in both languages', async (_by, info, english, german) => {
      ended(info as unknown as Record<string, string>);
      render(PairingView);

      expect(screen.getByTestId('revoked-reason')).toHaveTextContent(english);

      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      await waitFor(() =>
        expect(screen.getByTestId('revoked-reason')).toHaveTextContent(german),
      );
    });

    it('is the pairing page with the reason above the field, the commands and the act', () => {
      ended(null);
      render(PairingView);

      const heading = screen.getByRole('heading', { level: 1 });
      const reason = screen.getByTestId('revoked-reason');
      const field = screen.getByLabelText('Code');
      expect(screen.getAllByRole('heading')).toHaveLength(1);
      expect(heading).toHaveTextContent('This browser is no longer paired');
      expect(reason).toHaveTextContent('Its pairing is no longer accepted.');
      expect(
        reason.compareDocumentPosition(field) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(screen.getByRole('button', { name: 'Copy pm-operator web pair' })).toBeVisible();
      expect(screen.getByRole('button', { name: 'Pair this browser' })).toBeDisabled();
    });

    it('takes the focus to its heading, which the page before it no longer holds', async () => {
      ended(null);
      render(PairingView);

      await waitFor(() => expect(screen.getByRole('heading', { level: 1 })).toHaveFocus());
      // The heading is read with the focus; the alert adds the reason and nothing twice.
      expect(screen.getByRole('alert')).toHaveTextContent(/^Its pairing is no longer accepted\.$/);
    });

    it('draws the access-ended figure at 180 px in place of the hero', () => {
      ended(null);
      render(PairingView);

      const figure = screen.getByTestId('mascot-figure');
      expect(figure).toHaveAttribute('data-pose', 'access-ended');
      expect(figure).toHaveAttribute('height', '180');
    });
  });
});
