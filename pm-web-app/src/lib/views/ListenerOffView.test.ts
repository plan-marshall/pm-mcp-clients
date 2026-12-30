import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import type { Writable } from 'svelte/store';
import { render, screen, within, fireEvent } from '@testing-library/svelte';
import ListenerOffView from './ListenerOffView.svelte';
import { heldFigure } from '../stores/heldFigure';
import { runtimeStore } from '../stores/runtime';
import * as runtimeModule from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The page of a device whose network listener was turned off: the `searching` figure stands beside
 * the unchanged texts when the app holds its object URL, and the texts stand alone without it. Where
 * the page is too narrow to hold both, the stylesheet hides the figure rather than stacking it.
 */

/** The container query under which the figure is hidden: a page too narrow for it beside the card. */
const FIGURE_HIDDEN_NARROW = '@container listener-off (max-width: 36rem)';

// The held figure is a session store fetched once; the page only reads it, so the test sets it.
vi.mock('../stores/heldFigure', async () => {
  const { writable } = await import('svelte/store');
  return { heldFigure: writable(''), holdFigure: vi.fn() };
});

const held = heldFigure as Writable<string>;

/**
 * Generated input: an object URL of the kind the app holds for the disconnected states.
 *
 * @returns a `blob:` URL with a random id
 */
function generatedObjectUrl(): string {
  return `blob:http://localhost/${crypto.randomUUID()}`;
}

describe('ListenerOffView', () => {
  beforeEach(() => {
    held.set('');
    runtimeStore.set(
      makeRuntimeState({
        isListenerClosed: true,
        currentRoute: 'listener-off',
      }),
    );
  });

  describe('the figure', () => {
    it('draws the searching figure from the held object URL at 180 px', () => {
      const objectUrl = generatedObjectUrl();
      held.set(objectUrl);

      render(ListenerOffView);
      const figure = within(screen.getByTestId('listener-off-view')).getByTestId('mascot-figure');

      expect(figure).toHaveAttribute('src', objectUrl);
      expect(figure).not.toHaveAttribute('srcset');
      expect(figure).toHaveAttribute('data-pose', 'searching');
      expect(figure).toHaveAttribute('height', '180');
    });

    it('draws no figure while none is held', () => {
      render(ListenerOffView);
      const view = screen.getByTestId('listener-off-view');

      expect(within(view).queryByTestId('mascot-figure')).toBeNull();
      expect(view.querySelector('img')).toBeNull();
    });
  });

  it('carries neither theme nor language: both live in the settings of this browser', () => {
    render(ListenerOffView);

    expect(screen.queryAllByRole('radio')).toHaveLength(0);
  });

  describe('the alert', () => {
    it('announces the static message, never the reconnect act', () => {
      runtimeStore.update((state) => ({ ...state, listenerClosedAt: new Date().toISOString() }));

      render(ListenerOffView);
      const view = screen.getByTestId('listener-off-view');
      const alert = within(view).getByRole('alert');

      // The row keeps the layout and loses the announcement; the inner message carries it.
      expect(view).not.toHaveAttribute('role', 'alert');
      expect(within(alert).getByRole('heading', { level: 1 })).toHaveTextContent(
        'This machine is not reachable over the network now',
      );
      expect(alert).toHaveTextContent('Its network listener was turned off at');

      // The act is not part of the announcement.
      expect(within(alert).queryByRole('button')).toBeNull();
      expect(alert.contains(screen.getByRole('button', { name: 'Try again' }))).toBe(false);
    });
  });

  describe('the act (WC-155)', () => {
    afterEach(() => {
      vi.useRealTimers();
      vi.restoreAllMocks();
    });

    /** @returns the retry of the runtime, held open until the test lets it end */
    function heldRetry(): { retry: ReturnType<typeof vi.spyOn>; end: () => void } {
      let end: () => void = () => {};
      const retry = vi.spyOn(runtimeModule, 'retryRuntime').mockImplementation(
        () =>
          new Promise<void>((resolve) => {
            end = resolve;
          }),
      );
      return { retry, end: () => end() };
    }

    it('is labelled with what it does, in the catalogue words of the act', () => {
      render(ListenerOffView);

      expect(
        screen.getByRole('button', { name: loadMessages('en')['common.action.retry'] }),
      ).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /Reconnecting/ })).toBeNull();
    });

    it('stays enabled and keeps the focus while the loop tries on its timer', async () => {
      vi.useFakeTimers();
      const { retry } = heldRetry();
      render(ListenerOffView);
      const act = screen.getByRole('button', { name: 'Try again' });
      act.focus();

      await vi.advanceTimersByTimeAsync(runtimeModule.RECONNECT_INTERVAL_MS);

      // The loop's own try runs now: the act says nothing of it.
      expect(retry).toHaveBeenCalledOnce();
      expect(act).toBeEnabled();
      expect(act).not.toHaveAttribute('aria-busy', 'true');
      expect(act).toHaveFocus();
    });

    it('is busy for the try the operator started, until that try is over', async () => {
      const { retry, end } = heldRetry();
      render(ListenerOffView);
      const act = screen.getByRole('button', { name: 'Try again' });

      await fireEvent.click(act);
      expect(retry).toHaveBeenCalledOnce();
      await vi.waitFor(() => expect(act).toHaveAttribute('aria-busy', 'true'));

      end();
      await vi.waitFor(() => expect(act).not.toHaveAttribute('aria-busy', 'true'));
      expect(act).toBeEnabled();
    });
  });

  describe('the narrow page', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'ListenerOffView.svelte'));

    it('makes the page, not the viewport, the width the figure follows', () => {
      const topLevel = withoutBlocks(stylesheet, FIGURE_HIDDEN_NARROW);

      expect(ruleOf(topLevel, '.listener-off')).toMatch(
        /container:\s*listener-off\s*\/\s*inline-size\s*;/,
      );
      expect(stylesheet).not.toMatch(/@media[^{]*max-width/);
    });

    it('hides the figure where the page is narrow, and never stacks it', () => {
      const narrow = blockOf(stylesheet, FIGURE_HIDDEN_NARROW);

      expect(ruleOf(narrow, '.listener-off :global(.mascot-figure)')).toMatch(
        /display:\s*none\s*;/,
      );
      expect(stylesheet).not.toMatch(/flex-direction:\s*column/);
    });

    it('lets the card take the width the figure leaves', () => {
      expect(ruleOf(stylesheet, '.listener-off__card')).toMatch(/width:\s*100%\s*;/);
    });
  });

  describe('the texts', () => {
    it.each([
      ['with', generatedObjectUrl()],
      ['without', ''],
    ])('keeps the title, the reason and the wait %s the figure', (_case, objectUrl) => {
      held.set(objectUrl);

      render(ListenerOffView);
      const view = screen.getByTestId('listener-off-view');
      const alert = within(view).getByRole('alert');

      expect(within(alert).getByRole('heading', { level: 1 })).toHaveTextContent(
        'This machine is not reachable over the network now',
      );
      expect(view).toHaveTextContent('This machine is not reachable over the network.');
      expect(view).toHaveTextContent('It reconnects by itself; you stay where you were.');
      expect(within(view).getByRole('button', { name: 'Try again' })).toBeInTheDocument();
    });

    it('names the time the listener was closed and the command that opens it', () => {
      runtimeStore.update((state) => ({ ...state, listenerClosedAt: new Date().toISOString() }));

      render(ListenerOffView);
      const view = screen.getByTestId('listener-off-view');

      expect(view).toHaveTextContent('Its network listener was turned off at');
      expect(view).toHaveTextContent(
        'This browser stays paired: it works again once the network listener is on (pm-operator web enable --lan).',
      );
      expect(view).not.toHaveTextContent('This machine is not reachable over the network.');
    });

    it('provides exactly one primary act for reconnecting', async () => {
      const retrySpy = vi.spyOn(runtimeModule, 'retryRuntime').mockResolvedValue(undefined);
      render(ListenerOffView);
      const view = screen.getByTestId('listener-off-view');
      const reconnectBtn = within(view).getByRole('button', {
        name: 'Try again',
      });
      expect(reconnectBtn).toHaveClass('btn--primary');
      await fireEvent.click(reconnectBtn);
      expect(retrySpy).toHaveBeenCalled();
    });
  });
});
