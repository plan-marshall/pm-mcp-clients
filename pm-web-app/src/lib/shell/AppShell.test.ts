import path from 'node:path';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/svelte';
import { createRawSnippet, tick } from 'svelte';
import { get } from 'svelte/store';
import AppShell from './AppShell.svelte';
import FilterInput from '../components/FilterInput.svelte';
import SideColumn from '../templates/SideColumn.svelte';
import { runtimeStore } from '../stores/runtime';
import { commandPaletteOpen, searchIndexStore } from '../stores/searchIndex';
import { clearAllShortcuts } from '../components/shortcuts';
import { makeRuntimeState } from '../test/runtimeState';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';

/**
 * The frame's own gate: the command palette opens no page while the onboarding fills the app.
 *
 * The palette searches the pages of a machine that is set up; on the onboarding frame there are
 * none, so the frame does not mount it at all (PLAN-66 residue, D3).
 */
const content = createRawSnippet(() => ({ render: () => '<p>page</p>' }));

/** The chat a page docks in its side column. */
const chat = createRawSnippet(() => ({ render: () => '<p>chat</p>' }));

function arrange(isOnboarded: boolean): void {
  runtimeStore.set(
    makeRuntimeState({
      isInitialized: true,
      isPaired: true,
      isOnboarded,
      currentRoute: isOnboarded ? 'overview' : 'onboarding',
    }),
  );
}

describe('AppShell', () => {
  beforeEach(() => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    commandPaletteOpen.set(false);
    clearAllShortcuts();
    vi.restoreAllMocks();
  });

  it('opens no command palette while the onboarding fills the app', () => {
    arrange(false);

    render(AppShell, {
      props: {
        content,
      },
    });
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', metaKey: true }));

    expect(screen.queryByTestId('command-palette')).toBeNull();
  });

  // The rail, the bars, the shortcuts and the search ask one question (`frame.test.ts`).
  it.each([
    ['the onboarding', { isOnboarded: false, currentRoute: 'onboarding' as const }],
    ['the pairing page', { isPaired: false }],
    ['the page of an ended pairing', { isRevoked: true }],
    ['an unreachable runtime', { isOffline: true }],
  ])('draws %s without the rail, its bars, its shortcuts and the search', async (_page, change) => {
    arrange(true);
    runtimeStore.update((state) => ({ ...state, ...change }));
    const route = window.location.pathname;

    render(AppShell, { props: { content } });
    await fireEvent.keyDown(document.body, { key: 'k', metaKey: true });
    await fireEvent.keyDown(document.body, { key: 'g', code: 'KeyG' });
    await fireEvent.keyDown(document.body, { key: '5', code: 'Digit5' });

    expect(screen.getByText('page')).toBeInTheDocument();
    for (const part of ['nav-rail', 'bottom-bar', 'skip-link', 'command-palette']) {
      expect(screen.queryByTestId(part), part).toBeNull();
    }
    expect(window.location.pathname).toBe(route);
  });

  it('opens the command palette once the machine is onboarded', async () => {
    arrange(true);

    render(AppShell, {
      props: {
        content,
      },
    });
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', metaKey: true }));

    expect(await screen.findByTestId('command-palette')).toBeInTheDocument();
  });

  // The frame withdraws both dialogs with the rail; the runtime's return must not open them again.
  it.each([
    ['the command palette', { key: 'k', metaKey: true }, 'command-palette'],
    ['the shortcut help', { key: '?' }, 'shortcut-help-dialog'],
  ])('keeps %s closed after a break of the runtime', async (_dialog, key, testid) => {
    arrange(true);
    render(AppShell, { props: { content } });
    await fireEvent.keyDown(document.body, key);
    expect(await screen.findByTestId(testid)).toBeInTheDocument();
    if (testid === 'command-palette') {
      await fireEvent.input(screen.getByRole('combobox'), { target: { value: 'relay' } });
      expect(get(searchIndexStore).text).toBe('relay');
    }

    runtimeStore.update((state) => ({ ...state, isOffline: true }));
    await tick();
    expect(screen.queryByTestId(testid)).toBeNull();
    runtimeStore.update((state) => ({ ...state, isOffline: false }));
    await tick();

    expect(screen.getByTestId('nav-rail')).toBeInTheDocument();
    expect(screen.queryByTestId(testid)).toBeNull();
    expect(get(searchIndexStore).text).toBe('');
  });

  it('makes the shell regions inert while the phone chat takes the screen', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: true,
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;

    try {
      arrange(true);
      // A page that docks the chat draws its side column, and on a phone that column takes the
      // screen: the shell reacts to the drawn column, not to the address.
      const column = render(SideColumn, { props: { side: chat, width: 480, takesSpace: true } });

      render(AppShell, {
        props: { content },
      });

      await vi.waitFor(() => {
        expect(screen.getByTestId('top-bar')).toHaveAttribute('inert');
      });
      expect(screen.getByTestId('bottom-bar')).toHaveAttribute('inert');
      expect(screen.getByTestId('nav-rail')).toHaveAttribute('inert');
      // The skip link leads to the content the chat covers: it is out of reach with the frame.
      expect(screen.getByTestId('skip-link')).toHaveAttribute('inert');
      column.unmount();
    } finally {
      window.matchMedia = original;
    }
  });

  it('leaves the shell reachable when the address opens a chat that nothing hosts', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: true,
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;

    try {
      arrange(true);
      // `/decisions/<id>?chat=open` and `/entries/<id>?chat=open` carry the flag without a hosted
      // chat: the address alone must not take the shell's regions out of reach.
      runtimeStore.update((state) => ({ ...state, chatOpen: true }));

      render(AppShell, {
        props: { content },
      });

      expect(screen.getByTestId('top-bar')).not.toHaveAttribute('inert');
      expect(screen.getByTestId('bottom-bar')).not.toHaveAttribute('inert');
      expect(screen.getByTestId('nav-rail')).not.toHaveAttribute('inert');
    } finally {
      window.matchMedia = original;
    }
  });

  it('leaves the shell alone while the chat is closed', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: true,
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;

    try {
      arrange(true);
      runtimeStore.update((state) => ({ ...state, chatOpen: false }));

      render(AppShell, {
        props: { content },
      });

      expect(screen.getByTestId('top-bar')).not.toHaveAttribute('inert');
      expect(screen.getByTestId('bottom-bar')).not.toHaveAttribute('inert');
    } finally {
      window.matchMedia = original;
    }
  });

  it('places the skip link as the first focusable element and moves focus to #main-content', async () => {
    arrange(true);

    const { container } = render(AppShell, {
      props: { content },
    });

    const firstFocusable = container.querySelector<HTMLElement>(
      'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
    );
    expect(firstFocusable).toHaveAttribute('href', '#main-content');
    expect(firstFocusable).toHaveTextContent('Skip to main content');

    const main = container.querySelector<HTMLElement>('main#main-content');
    expect(main).not.toBeNull();

    firstFocusable?.focus();
    await fireEvent.click(firstFocusable!);
    expect(document.activeElement).toBe(main);
  });

  it('focuses the view filter on / when present and opens the command palette elsewhere', async () => {
    arrange(true);
    render(AppShell, { props: { content } });

    // No filter mounted: `/` opens the command palette (VA-48).
    await fireEvent.keyDown(document.body, { key: '/', code: 'Slash' });
    expect(await screen.findByTestId('command-palette')).toBeInTheDocument();

    commandPaletteOpen.set(false);
    const filter = render(FilterInput, {
      props: { label: 'Filter plans', onchange: vi.fn() },
    });

    try {
      await fireEvent.keyDown(document.body, { key: '/', code: 'Slash' });
      expect(screen.getByTestId('filter-input')).toHaveFocus();
      expect(screen.queryByTestId('command-palette')).toBeNull();
    } finally {
      filter.unmount();
    }
  });

  it('jumps to a rail lens on g then its 1-based position (D5)', async () => {
    arrange(true);
    const { container } = render(AppShell, { props: { content } });

    // Inside a text input, g 3 does nothing.
    const input = document.createElement('input');
    container.appendChild(input);
    input.focus();
    await fireEvent.keyDown(input, { key: 'g', code: 'KeyG' });
    await fireEvent.keyDown(input, { key: '3', code: 'Digit3' });
    expect(window.location.pathname).not.toBe('/projects');

    // Outside a text input, g 3 navigates to Projects (rail item 3).
    const main = container.querySelector<HTMLElement>('main#main-content');
    main?.focus();
    await fireEvent.keyDown(document.body, { key: 'g', code: 'KeyG' });
    await fireEvent.keyDown(document.body, { key: '3', code: 'Digit3' });
    expect(window.location.pathname).toBe('/projects');
  });

  describe('the frame keeps the height of the window (WR2-264)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'AppShell.svelte'));
    const wide = withoutBlocks(stylesheet, '@media (max-width: 767px)');

    it('binds the shell to the window, so the rail and the top bar never scroll away', () => {
      const shell = ruleOf(wide, '.app-shell');

      expect(shell).toMatch(/(^|[\s;])block-size:\s*100dvh/);
      expect(shell).toMatch(/overflow:\s*hidden/);
      expect(shell).not.toMatch(/min-block-size/);
    });

    it('lets the column of the top bar and the view shrink to the window', () => {
      expect(ruleOf(wide, '.app-shell__main')).toMatch(/min-block-size:\s*0/);
    });

    it('scrolls the content alone, as the one scroll container of the frame', () => {
      const body = ruleOf(wide, '.app-body');

      expect(body).toMatch(/overflow-y:\s*auto/);
      expect(body).toMatch(/min-block-size:\s*0/);
      expect(body).toMatch(/scrollbar-gutter:\s*stable/);
    });

    it('keeps room at the edges for a control the keyboard scrolls into view (WR2-270)', () => {
      expect(ruleOf(wide, '.app-body')).toMatch(/scroll-padding-block:\s*var\(--space-4\)/);
    });

    it('lets go of the window on paper, so a page longer than the window prints whole', () => {
      const print = blockOf(stylesheet, '@media print');

      expect(ruleOf(print, '.app-shell')).toMatch(/block-size:\s*auto/);
      expect(ruleOf(print, '.app-shell')).toMatch(/overflow:\s*visible/);
      expect(ruleOf(print, '.app-body')).toMatch(/overflow:\s*visible/);
    });

    it('keeps the frame bound on a phone, the view above the bottom bar', () => {
      const phone = blockOf(stylesheet, '@media (max-width: 767px)');

      expect(phone).not.toMatch(/min-block-size:\s*100vh/);
      expect(ruleOf(phone, '.app-shell__main')).toMatch(/min-block-size:\s*0/);
    });
  });
});
