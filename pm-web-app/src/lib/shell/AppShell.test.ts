import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen } from '@testing-library/svelte';
import { createRawSnippet } from 'svelte';
import AppShell from './AppShell.svelte';
import SideColumn from '../templates/SideColumn.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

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
    vi.restoreAllMocks();
  });

  it('opens no command palette while the onboarding fills the app', () => {
    arrange(false);

    render(AppShell, {
      props: {
        themeChoice: 'system',
        onChooseTheme: () => {},
        content,
      },
    });
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', metaKey: true }));

    expect(screen.queryByTestId('command-palette')).toBeNull();
  });

  it('opens the command palette once the machine is onboarded', async () => {
    arrange(true);

    render(AppShell, {
      props: {
        themeChoice: 'system',
        onChooseTheme: () => {},
        content,
      },
    });
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', metaKey: true }));

    expect(await screen.findByTestId('command-palette')).toBeInTheDocument();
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
        props: { themeChoice: 'system', onChooseTheme: () => {}, content },
      });

      await vi.waitFor(() => {
        expect(screen.getByTestId('top-bar')).toHaveAttribute('inert');
      });
      expect(screen.getByTestId('bottom-bar')).toHaveAttribute('inert');
      expect(screen.getByTestId('nav-rail')).toHaveAttribute('inert');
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
        props: { themeChoice: 'system', onChooseTheme: () => {}, content },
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
        props: { themeChoice: 'system', onChooseTheme: () => {}, content },
      });

      expect(screen.getByTestId('top-bar')).not.toHaveAttribute('inert');
      expect(screen.getByTestId('bottom-bar')).not.toHaveAttribute('inert');
    } finally {
      window.matchMedia = original;
    }
  });
});
