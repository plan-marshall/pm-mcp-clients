import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within, waitFor } from '@testing-library/svelte';
import path from 'node:path';
import ActionBar from './ActionBar.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

/**
 * `ActionBar` (VD-P-05, VP-UX-04): one primary act, up to three secondary acts, and an overflow
 * `IconButton` that holds the rest in a menu. This is the bar's shape; which acts a state offers
 * comes with `web-actions-by-state`.
 */

const FIVE_ACTS = [
  { id: 'next', label: 'Start the next plan' },
  { id: 'pause', label: 'Pause' },
  { id: 'chat', label: 'Chat' },
  { id: 'settings', label: 'Settings' },
  { id: 'archive', label: 'Archive' },
];

describe('ActionBar', () => {
  it('draws one primary, three secondary and holds the fifth act in the overflow', async () => {
    const { container } = render(ActionBar, { props: { acts: FIVE_ACTS } });

    expect(container.querySelectorAll('.btn--primary')).toHaveLength(1);
    expect(container.querySelectorAll('.btn--secondary')).toHaveLength(3);
    const overflow = screen.getByTestId('action-bar-overflow');
    expect(within(container).queryByText('Archive')).toBeNull();
    // The control of the closed menu names the acts it keeps, so a page finds an act that is there.
    expect(overflow).toHaveAttribute('data-menu-acts', 'archive');

    await fireEvent.click(overflow);

    const menu = screen.getByRole('menu');
    expect(within(menu).getByText('Archive')).toBeInTheDocument();
    expect(within(menu).getAllByRole('menuitem')).toHaveLength(1);
  });

  it('closes the open menu and returns focus when the breakpoint changes', async () => {
    const original = window.matchMedia;
    let phoneListener: ((event: MediaQueryListEvent) => void) | undefined;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
        if (query === '(max-width: 767px)') {
          phoneListener = listener;
        }
      },
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(ActionBar, { props: { acts: FIVE_ACTS } });
      const overflow = screen.getByTestId('action-bar-overflow');
      await fireEvent.click(overflow);
      expect(screen.getByRole('menu')).toBeInTheDocument();

      phoneListener?.({ matches: false, media: '(max-width: 767px)' } as MediaQueryListEvent);

      await waitFor(() => {
        expect(screen.queryByRole('menu')).not.toBeInTheDocument();
      });
      expect(document.activeElement).toBe(overflow);
    } finally {
      window.matchMedia = original;
    }
  });

  it('needs no overflow while every act fits', () => {
    render(ActionBar, { props: { acts: FIVE_ACTS.slice(0, 3) } });

    expect(screen.queryByTestId('action-bar-overflow')).not.toBeInTheDocument();
  });

  it('draws the main act alone as a secondary button in a list column’s compact head', async () => {
    const onAct = vi.fn();
    const { container } = render(ActionBar, { props: { acts: FIVE_ACTS, compact: true, onAct } });

    expect(container.querySelectorAll('.btn--primary')).toHaveLength(0);
    expect(container.querySelectorAll('.btn--secondary')).toHaveLength(1);
    expect(screen.queryByText('Pause')).toBeNull();
    expect(screen.queryByTestId('action-bar-overflow')).not.toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('action-next'));
    expect(onAct).toHaveBeenCalledWith('next');
  });

  it('carries the first act a state offers as the compact head’s main act without a primary', async () => {
    // A running plan names no primary act: pause, chat, settings and cancel are all secondary or
    // later, and the compact head still needs its one act.
    const runningPlan = [
      { id: 'pause', label: 'Pause', role: 'secondary' as const },
      { id: 'chat', label: 'Chat', role: 'secondary' as const },
      { id: 'settings', label: 'Settings', role: 'overflow' as const },
      { id: 'cancel', label: 'End the plan', role: 'overflow' as const, destructive: true },
    ];
    render(ActionBar, { props: { acts: runningPlan, compact: true } });

    expect(screen.getByTestId('action-pause')).toHaveTextContent('Pause');
    expect(screen.getByTestId('action-pause')).toHaveClass('btn--secondary');
    expect(screen.queryByText('Chat')).toBeNull();
  });

  it('keeps the focus on the act a person chose outside the menu', async () => {
    const onAct = vi.fn();
    render(ActionBar, { props: { acts: FIVE_ACTS, onAct } });
    const pause = screen.getByRole('button', { name: 'Pause' });

    await fireEvent.click(pause);

    expect(onAct).toHaveBeenCalledWith('pause');
    expect(document.activeElement).toBe(pause);
  });

  it('reports an act chosen from the overflow menu, and closes the menu', async () => {
    const onAct = vi.fn();
    render(ActionBar, { props: { acts: FIVE_ACTS, onAct } });

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    await fireEvent.click(screen.getByRole('menuitem'));

    expect(onAct).toHaveBeenCalledWith('archive');
    expect(screen.queryByRole('menu')).not.toBeInTheDocument();
  });

  it('says why an act cannot run', () => {
    render(ActionBar, {
      props: {
        acts: [{ id: 'next', label: 'Next', disabled: true, disabledReason: 'Every slot is busy' }],
      },
    });

    const next = screen.getByRole('button', { name: 'Next' });
    expect(next).not.toBeDisabled();
    expect(next).toHaveAttribute('aria-disabled', 'true');
    expect(next.getAttribute('title')).toBe('Every slot is busy');
  });

  // A regression guard, not a proof: Svelte 5's handler wrapper already skips a forwarded `on:click`
  // once the act's own handler stopped propagation, so this test passes on the code before PLAN-172
  // too. The raw-`addEventListener` tests of `Button.test.ts` and `IconButton.test.ts` are the ones
  // that pin `stopImmediatePropagation`.
  it('regression guard: a click on a disabled-with-reason primary act through on:click calls nothing', async () => {
    const onAct = vi.fn();
    render(ActionBar, {
      props: {
        acts: [{ id: 'next', label: 'Next', disabled: true, disabledReason: 'Every slot is busy' }],
        onAct,
      },
    });

    const next = screen.getByRole('button', { name: 'Next' });
    await fireEvent.click(next);

    expect(onAct).not.toHaveBeenCalled();
  });

  it('carries the advisory of an act, primary included', () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next', advisory: 'Start the plan that is staged' },
          { id: 'pause', label: 'Pause' },
        ],
      },
    });

    expect(screen.getByRole('button', { name: 'Next' }).getAttribute('title')).toBe(
      'Start the plan that is staged',
    );
  });

  it('puts the focus on the first entry, moves it with the arrow keys and gives it back', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next' },
          { id: 'pause', label: 'Pause' },
          { id: 'chat', label: 'Chat' },
          { id: 'settings', label: 'Settings' },
          { id: 'archive', label: 'Archive' },
          { id: 'copy', label: 'Copy' },
        ],
      },
    });
    const overflow = screen.getByTestId('action-bar-overflow');

    await fireEvent.click(overflow);
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Archive' }));

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'ArrowDown' });
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Copy' }));

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'ArrowUp' });
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Archive' }));

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' });
    expect(screen.queryByRole('menu')).not.toBeInTheDocument();
    expect(document.activeElement).toBe(overflow);
  });

  it('names the reason of a disabled entry and keeps it reachable with the arrow keys', async () => {
    const onAct = vi.fn();
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next' },
          { id: 'pause', label: 'Pause' },
          { id: 'chat', label: 'Chat' },
          { id: 'settings', label: 'Settings' },
          { id: 'later', label: 'Later', disabled: true, disabledReason: 'Not yet' },
          { id: 'archive', label: 'Archive' },
        ],
        onAct,
      },
    });

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));

    // Opening the menu still starts on the first entry that can run.
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Archive' }));

    const later = screen.getByRole('menuitem', { name: 'Later' });
    expect(later).toHaveAttribute('aria-disabled', 'true');
    const describedBy = later.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)).toHaveTextContent('Not yet');

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'ArrowUp' });
    expect(document.activeElement).toBe(later);

    await fireEvent.click(later);
    expect(onAct).not.toHaveBeenCalled();
  });

  it('describes the reason of a disabled menu entry and shows it as its second line (WR2-138)', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next' },
          { id: 'pause', label: 'Pause' },
          { id: 'chat', label: 'Chat' },
          { id: 'settings', label: 'Settings' },
          { id: 'extra', label: 'Extra' },
          { id: 'later', label: 'Later', disabled: true, disabledReason: 'Not yet' },
        ],
      },
    });

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    const later = screen.getByRole('menuitem', { name: /Later/ });
    const describedBy = later.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    const reasonEl = document.getElementById(describedBy as string);
    expect(reasonEl).toHaveTextContent('Not yet');

    expect(reasonEl).toHaveClass('act-menu__reason');
    expect(later).toContainElement(reasonEl);
  });

  it('shows the reason of a disabled act beside it, and keeps it out of the compact head', () => {
    const acts = [{ id: 'next', label: 'Next plan', disabled: true, disabledReason: 'The ledger is landing' }];
    const { unmount } = render(ActionBar, { props: { acts } });
    expect(screen.getByText('The ledger is landing')).toHaveClass('btn-reason');
    unmount();

    render(ActionBar, { props: { acts, compact: true } });
    expect(screen.getByText('The ledger is landing')).toHaveClass('sr-only');
  });

  it('closes on Tab and gives the focus back to the button', async () => {
    render(ActionBar, { props: { acts: FIVE_ACTS } });
    const overflow = screen.getByTestId('action-bar-overflow');

    await fireEvent.click(overflow);
    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Tab' });

    expect(screen.queryByRole('menu')).not.toBeInTheDocument();
    expect(document.activeElement).toBe(overflow);
  });

  it('moves to the first and the last entry with Home and End', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next' },
          { id: 'pause', label: 'Pause' },
          { id: 'chat', label: 'Chat' },
          { id: 'settings', label: 'Settings' },
          { id: 'archive', label: 'Archive' },
          { id: 'copy', label: 'Copy' },
          { id: 'retry', label: 'Retry' },
        ],
      },
    });
    await fireEvent.click(screen.getByTestId('action-bar-overflow'));

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'End' });
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Retry' }));

    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Home' });
    expect(document.activeElement).toBe(screen.getByRole('menuitem', { name: 'Archive' }));
  });

  it('keeps the overflow trigger beside the act before it, so it never falls alone onto a line (WR2-335)', () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'start', label: 'Start', role: 'primary' },
          { id: 'chat', label: 'Chat', role: 'secondary' },
          { id: 'pause', label: 'Pause', role: 'secondary' },
          { id: 'settings', label: 'Settings', role: 'overflow' },
        ],
      },
    });

    // The last act and the menu wrap together: the group they share never breaks between them.
    const tail = screen.getByTestId('action-bar-overflow').closest('.action-bar__tail');
    expect(tail).not.toBeNull();
    expect(tail).toContainElement(screen.getByRole('button', { name: 'Pause' }));
    expect(tail).not.toContainElement(screen.getByRole('button', { name: 'Chat' }));
    const rule = ruleOf(
      stylesheetOf(path.resolve(__dirname, './ActionBar.svelte')),
      '.action-bar__tail',
    );
    expect(rule).toContain('flex-wrap: nowrap');
  });

  it('keeps the overflow trigger beside the primary act where no other act is drawn (WR2-335)', () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'start', label: 'Start', role: 'primary' },
          { id: 'settings', label: 'Settings', role: 'overflow' },
        ],
      },
    });

    const tail = screen.getByTestId('action-bar-overflow').closest('.action-bar__tail');
    expect(tail).toContainElement(screen.getByRole('button', { name: 'Start' }));
  });

  it('renders the role an act carries, not its position', async () => {
    const onAct = vi.fn();
    render(ActionBar, {
      props: {
        acts: [
          { id: 'chat', label: 'Chat', role: 'secondary' },
          { id: 'start', label: 'Start', role: 'primary' },
          { id: 'settings', label: 'Settings', role: 'overflow' },
          { id: 'pause', label: 'Pause', role: 'secondary' },
        ],
        onAct,
      },
    });

    const start = screen.getByRole('button', { name: 'Start' });
    expect(start.className).toContain('btn--primary');
    expect(screen.getByRole('button', { name: 'Chat' }).className).toContain('btn--secondary');
    expect(screen.queryByText('Settings')).not.toBeInTheDocument();

    await fireEvent.click(start);
    expect(onAct).toHaveBeenCalledWith('start');
  });

  it('keeps a destructive act out of the bar, in the overflow', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'chat', label: 'Chat', role: 'primary' },
          { id: 'revoke', label: 'Revoke it', role: 'overflow', destructive: true },
        ],
      },
    });

    expect(screen.queryByText('Revoke it')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revoke it' })).not.toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    expect(screen.getByRole('menuitem', { name: 'Revoke it' })).toBeInTheDocument();
  });

  it('never draws a destructive act as the primary act, whatever the caller marks', () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'revoke', label: 'Revoke it', role: 'primary', destructive: true },
          { id: 'chat', label: 'Chat', role: 'secondary' },
        ],
      },
    });

    expect(screen.queryByRole('button', { name: 'Revoke it' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Chat' })).toBeInTheDocument();
  });

  it('keeps a destructive act out of a roleless list’s bar too', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'chat', label: 'Chat' },
          { id: 'revoke', label: 'Revoke it', destructive: true },
        ],
      },
    });

    expect(screen.getByRole('button', { name: 'Chat' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revoke it' })).not.toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    expect(screen.getByRole('menuitem', { name: 'Revoke it' })).toBeInTheDocument();
  });

  it('gives every act its id as its test id', async () => {
    render(ActionBar, {
      props: {
        acts: [
          { id: 'start', label: 'Start', role: 'primary' },
          { id: 'chat', label: 'Chat', role: 'secondary' },
          { id: 'archive', label: 'Archive', role: 'overflow' },
        ],
      },
    });

    expect(screen.getByTestId('action-start')).toBeInTheDocument();
    expect(screen.getByTestId('action-chat')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    expect(screen.getByTestId('action-archive')).toBeInTheDocument();
  });

  it('edge: draws nothing when acts is empty', () => {
    const { container } = render(ActionBar, { props: { acts: [] } });
    expect(container.querySelector('[data-testid="action-bar"]')).toBeNull();
  });

  it('edge: destructive entry in overflow reports onAct for view confirmation', async () => {
    const onAct = vi.fn();
    render(ActionBar, {
      props: {
        acts: [
          { id: 'next', label: 'Next' },
          { id: 'pause', label: 'Pause' },
          { id: 'chat', label: 'Chat' },
          { id: 'settings', label: 'Settings' },
          { id: 'delete', label: 'Delete epic', destructive: true },
        ],
        onAct,
      },
    });

    await fireEvent.click(screen.getByTestId('action-bar-overflow'));
    const item = screen.getByRole('menuitem', { name: 'Delete epic' });
    await fireEvent.click(item);

    expect(onAct).toHaveBeenCalledWith('delete');
  });

  it('edge: busy renders the overflow trigger and entries inert', async () => {
    render(ActionBar, {
      props: {
        acts: FIVE_ACTS,
        busy: true,
      },
    });

    const overflow = screen.getByTestId('action-bar-overflow');
    expect(overflow).toBeDisabled();
  });

  it('restores focus to its own bar button when two ActionBars are mounted (D8c)', async () => {
    const original = window.matchMedia;
    const listeners: Array<(event: MediaQueryListEvent) => void> = [];
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
        if (query === '(max-width: 767px)') {
          listeners.push(listener);
        }
      },
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      const first = render(ActionBar, { props: { acts: FIVE_ACTS } });
      const second = render(ActionBar, { props: { acts: FIVE_ACTS } });

      const secondOverflow = within(second.container).getByTestId('action-bar-overflow');
      await fireEvent.click(secondOverflow);
      // Detach the stored trigger so restoreFocusAfterLayoutChange falls back to `.btn`.
      secondOverflow.remove();

      for (const listener of listeners) {
        listener({ matches: false, media: '(max-width: 767px)' } as MediaQueryListEvent);
      }

      await waitFor(() => {
        expect(second.container.contains(document.activeElement)).toBe(true);
      });
      expect(first.container.contains(document.activeElement)).toBe(false);
    } finally {
      window.matchMedia = original;
    }
  });

  describe('on a phone (WR2-070)', () => {
    /**
     * Renders the bar as a phone would, and puts the window's own answer back afterwards.
     *
     * @param acts the acts of the state
     * @param check what the test asserts on the rendered bar
     */
    async function onPhone(
      acts: { id: string; label: string; role?: 'primary' | 'secondary' | 'overflow' }[],
      check: (container: HTMLElement) => Promise<void>,
    ): Promise<void> {
      const original = window.matchMedia;
      window.matchMedia = vi.fn().mockImplementation((query: string) => ({
        matches: query === '(max-width: 767px)',
        media: query,
        addEventListener: () => {},
        removeEventListener: () => {},
      })) as unknown as typeof window.matchMedia;
      try {
        const { container } = render(ActionBar, { props: { acts } });
        await check(container);
      } finally {
        window.matchMedia = original;
      }
    }

    it('draws the first act of a state without a primary in the weight it has at 1440', async () => {
      await onPhone(
        [
          { id: 'pause', label: 'Pause', role: 'secondary' },
          { id: 'chat', label: 'Chat', role: 'secondary' },
          { id: 'settings', label: 'Settings', role: 'overflow' },
        ],
        async (container) => {
          // A running plan asks for nothing: no act of it is the filled one, on a phone either.
          expect(container.querySelectorAll('.btn--primary')).toHaveLength(0);
          expect(screen.getByRole('button', { name: 'Pause' }).className).toContain(
            'btn--secondary',
          );
          // The other acts stay one step away, in the menu.
          expect(screen.queryByRole('button', { name: 'Chat' })).not.toBeInTheDocument();
          await fireEvent.click(screen.getByTestId('action-bar-overflow'));
          const entries = within(screen.getByRole('menu')).getAllByRole('menuitem');
          expect(entries.map((entry) => entry.textContent?.trim())).toEqual(['Chat', 'Settings']);
        },
      );
    });

    it('keeps the primary act of a state that names one filled, alone beside the menu', async () => {
      await onPhone(
        [
          { id: 'chat', label: 'Chat', role: 'secondary' },
          { id: 'start', label: 'Start', role: 'primary' },
        ],
        async (container) => {
          expect(screen.getByRole('button', { name: 'Start' }).className).toContain('btn--primary');
          expect(container.querySelectorAll('.btn--secondary')).toHaveLength(0);
        },
      );
    });
  });
});
