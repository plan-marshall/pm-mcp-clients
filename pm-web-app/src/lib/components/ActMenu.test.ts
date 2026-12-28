import fs from 'node:fs';
import path from 'node:path';
import { describe, it, expect, vi } from 'vitest';
import { cleanup, render, screen, fireEvent, waitFor } from '@testing-library/svelte';
import ActMenu, { type ActMenuItem } from './ActMenu.svelte';
import { apiClient } from '../api/client';
import { styleOf, rulesOf } from '../../test/templateStyle';

describe('ActMenu component', () => {
  const sampleItems: ActMenuItem[] = [
    { id: 'act-1', label: 'Action 1', onclick: vi.fn() },
    { id: 'act-2', label: 'Action 2', onclick: vi.fn() },
    { id: 'act-3', label: 'Action 3', onclick: vi.fn() },
  ];

  it('renders menu items and focuses first item', async () => {
    const trigger = document.createElement('button');
    document.body.appendChild(trigger);

    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: sampleItems,
        triggerElement: trigger,
      },
    });

    const menu = screen.getByRole('menu', { name: 'Actions' });
    expect(menu).toBeInTheDocument();
    const items = screen.getAllByRole('menuitem');
    expect(items).toHaveLength(3);
    expect(items[0]).toHaveTextContent('Action 1');
    // The open moves the focus itself: a mouse open must not leave it on the trigger.
    await waitFor(() => {
      expect(document.activeElement).toBe(items[0]);
    });
  });

  it('navigates with ArrowDown and ArrowUp wrapping around, including disabled entries', async () => {
    const itemsWithDisabled: ActMenuItem[] = [
      { id: 'act-1', label: 'Action 1' },
      { id: 'act-2', label: 'Action 2', disabled: true, disabledReason: 'Not available' },
      { id: 'act-3', label: 'Action 3' },
    ];

    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: itemsWithDisabled,
      },
    });

    const menu = screen.getByRole('menu');
    const items = screen.getAllByRole('menuitem');

    items[0].focus();
    expect(document.activeElement).toBe(items[0]);

    // ArrowDown moves to disabled item
    await fireEvent.keyDown(menu, { key: 'ArrowDown' });
    expect(document.activeElement).toBe(items[1]);

    // ArrowDown moves to third item
    await fireEvent.keyDown(menu, { key: 'ArrowDown' });
    expect(document.activeElement).toBe(items[2]);

    // ArrowDown wraps to first item
    await fireEvent.keyDown(menu, { key: 'ArrowDown' });
    expect(document.activeElement).toBe(items[0]);

    // ArrowUp wraps to last item
    await fireEvent.keyDown(menu, { key: 'ArrowUp' });
    expect(document.activeElement).toBe(items[2]);
  });

  it('moves to first and last entry with Home and End', async () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: sampleItems,
      },
    });

    const menu = screen.getByRole('menu');
    const items = screen.getAllByRole('menuitem');

    items[1].focus();
    expect(document.activeElement).toBe(items[1]);

    await fireEvent.keyDown(menu, { key: 'Home' });
    expect(document.activeElement).toBe(items[0]);

    await fireEvent.keyDown(menu, { key: 'End' });
    expect(document.activeElement).toBe(items[2]);
  });

  it.each([
    { key: 'Escape', desc: 'Escape' },
    { key: 'Tab', desc: 'Tab' },
  ])('closes menu and returns focus to trigger on $desc', async ({ key }) => {
    const trigger = document.createElement('button');
    document.body.appendChild(trigger);
    const onClose = vi.fn();

    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: sampleItems,
        triggerElement: trigger,
        onClose,
      },
    });

    const menu = screen.getByRole('menu');
    const items = screen.getAllByRole('menuitem');
    items[0].focus();

    await fireEvent.keyDown(menu, { key });
    expect(onClose).toHaveBeenCalledWith(true);
    await waitFor(() => {
      expect(document.activeElement).toBe(trigger);
    });
  });

  it('activation closes menu, returns focus, and runs the act', async () => {
    const trigger = document.createElement('button');
    document.body.appendChild(trigger);
    const onclick = vi.fn();
    const onAct = vi.fn();

    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: [{ id: 'run', label: 'Run', onclick }],
        triggerElement: trigger,
        onAct,
      },
    });

    const item = screen.getByRole('menuitem', { name: 'Run' });
    await fireEvent.click(item);

    expect(onclick).toHaveBeenCalled();
    expect(onAct).toHaveBeenCalledWith(expect.objectContaining({ id: 'run' }), expect.anything());
    await waitFor(() => {
      expect(document.activeElement).toBe(trigger);
    });
  });

  it('a destructive entry opens its ConfirmDialog before running', async () => {
    const onclick = vi.fn();
    const onAct = vi.fn();

    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: [{ id: 'delete', label: 'Delete item', destructive: true, onclick }],
        onAct,
      },
    });

    const item = screen.getByRole('menuitem', { name: 'Delete item' });
    await fireEvent.click(item);

    // Destructive entry opened confirm dialog without immediately running
    expect(onclick).not.toHaveBeenCalled();
    const dialog = screen.getByRole('dialog');
    expect(dialog).toBeInTheDocument();
    expect(dialog).toHaveTextContent('Delete item?');
    expect(dialog).toHaveTextContent('This action cannot be undone.');

    // Confirm runs the act
    const confirmBtn = screen.getByRole('button', { name: 'Delete item' });
    await fireEvent.click(confirmBtn);
    expect(onclick).toHaveBeenCalled();
    expect(onAct).toHaveBeenCalledWith(expect.objectContaining({ id: 'delete' }));
  });

  it('asserts web.confirm.destructive.title and consequence in German', async () => {
    const { setLocale } = await import('../i18n');
    const { loadMessages } = await import('../../test/catalogue-fixture');
    vi.spyOn(apiClient, 'getMessages').mockImplementation(async (locale) => loadMessages(locale));
    await setLocale('de');
    try {
      render(ActMenu, {
        props: {
          open: true,
          label: 'Aktionen',
          items: [{ id: 'delete', label: 'Löschen', destructive: true, onclick: vi.fn() }],
        },
      });

      const item = screen.getByRole('menuitem', { name: 'Löschen' });
      await fireEvent.click(item);

      const dialog = screen.getByRole('dialog');
      expect(dialog).toHaveTextContent('Löschen?');
      expect(dialog).toHaveTextContent('Diese Aktion kann nicht rückgängig gemacht werden.');
    } finally {
      await setLocale('en');
    }
  });

  it('does not confirm destructive action if busy becomes true while confirmation is open', async () => {
    const onclick = vi.fn();
    const onAct = vi.fn();

    const { rerender } = render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: [{ id: 'delete', label: 'Delete item', destructive: true, onclick }],
        onAct,
      },
    });

    const item = screen.getByRole('menuitem', { name: 'Delete item' });
    await fireEvent.click(item);

    expect(screen.getByRole('dialog')).toBeInTheDocument();

    // Now busy becomes true while dialog is open
    rerender({
      open: true,
      busy: true,
      label: 'Actions',
      items: [{ id: 'delete', label: 'Delete item', destructive: true, onclick }],
      onAct,
    });

    const confirmBtn = screen.getByRole('button', { name: 'Delete item' });
    await fireEvent.click(confirmBtn);
    expect(onclick).not.toHaveBeenCalled();
    expect(onAct).not.toHaveBeenCalled();
  });

  it('edge: no items draws no menu entries', () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Empty',
        items: [],
      },
    });

    const menu = screen.getByRole('menu');
    expect(menu.querySelectorAll('[role="menuitem"]')).toHaveLength(0);
  });

  it('edge: one entry navigates and activates cleanly', async () => {
    const onAct = vi.fn();
    render(ActMenu, {
      props: {
        open: true,
        label: 'Single',
        items: [{ id: 'only', label: 'Only act' }],
        onAct,
      },
    });

    const item = screen.getByRole('menuitem', { name: 'Only act' });
    expect(item).toBeInTheDocument();

    await fireEvent.keyDown(item, { key: 'ArrowDown' });
    expect(document.activeElement).toBe(item);

    await fireEvent.click(item);
    expect(onAct).toHaveBeenCalledWith(expect.objectContaining({ id: 'only' }), expect.anything());
  });

  it('edge: all entries disabled keeps the menu open and each reason reachable', async () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'All disabled',
        items: [
          { id: 'd1', label: 'First disabled', disabled: true, disabledReason: 'Reason 1' },
          { id: 'd2', label: 'Second disabled', disabled: true, disabledReason: 'Reason 2' },
        ],
      },
    });

    const items = screen.getAllByRole('menuitem');
    expect(items).toHaveLength(2);
    expect(items[0]).toHaveAttribute('aria-disabled', 'true');
    expect(items[1]).toHaveAttribute('aria-disabled', 'true');

    items[0].focus();
    expect(document.activeElement).toBe(items[0]);
    await fireEvent.keyDown(items[0], { key: 'ArrowDown' });
    expect(document.activeElement).toBe(items[1]);
  });

  it('focuses first disabled entry on opening when all entries are disabled', async () => {
    const { rerender } = render(ActMenu, {
      props: {
        open: false,
        label: 'All disabled',
        items: [
          { id: 'd1', label: 'First disabled', disabled: true, disabledReason: 'Reason 1' },
          { id: 'd2', label: 'Second disabled', disabled: true, disabledReason: 'Reason 2' },
        ],
      },
    });

    await rerender({
      open: true,
      label: 'All disabled',
      items: [
        { id: 'd1', label: 'First disabled', disabled: true, disabledReason: 'Reason 1' },
        { id: 'd2', label: 'Second disabled', disabled: true, disabledReason: 'Reason 2' },
      ],
    });

    const items = screen.getAllByRole('menuitem');
    expect(document.activeElement).toBe(items[0]);
  });

  it('edge: a disabled entry with and without a reason', () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Disabled variations',
        items: [
          {
            id: 'with-reason',
            label: 'With reason',
            disabled: true,
            disabledReason: 'Missing permission',
          },
          { id: 'without-reason', label: 'Without reason', disabled: true },
        ],
      },
    });

    const withReason = screen.getByRole('menuitem', { name: /With reason/ });
    expect(withReason).toHaveAttribute('aria-disabled', 'true');
    const describedBy = withReason.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(document.getElementById(describedBy as string)).toHaveTextContent('Missing permission');

    const withoutReason = screen.getByRole('menuitem', { name: 'Without reason' });
    expect(withoutReason).toHaveAttribute('aria-disabled', 'true');
    expect(withoutReason).not.toHaveAttribute('aria-describedby');
  });

  it('shows the disabled reason as a second line under the label, at rest, not only under the focus (WR2-138)', () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: [
          {
            id: 'd1',
            label: 'Locked task',
            disabled: true,
            disabledReason: 'Requires admin token',
          },
        ],
      },
    });

    const item = screen.getByRole('menuitem', { name: /Locked task/ });
    const reasonEl = screen.getByText('Requires admin token');
    const style = styleOf(path.resolve(__dirname, './ActMenu.svelte'));

    expect(reasonEl).toHaveClass('act-menu__reason');
    expect(item).toContainElement(reasonEl);
    expect(item.getAttribute('aria-describedby')).toBe(reasonEl.id);
    // The line is drawn at rest: no rule hides it and no class waits for the focus.
    expect(rulesOf(style, '.act-menu__reason').join(';')).not.toMatch(/display:\s*none/);
    expect(style).not.toContain('act-menu__reason--visible');
  });

  describe('the side that fits (WR2-005, WR2-166)', () => {
    /**
     * Lays out the menu's host at `hostLeft` with `hostWidth`, the menu `menuWidth` wide, in a
     * viewport `viewport` wide.
     */
    function layOut(hostLeft: number, hostWidth: number, menuWidth: number, viewport: number): () => void {
      const original = HTMLElement.prototype.getBoundingClientRect;
      const innerWidth = window.innerWidth;
      Object.defineProperty(window, 'innerWidth', { configurable: true, value: viewport });
      const spy = vi
        .spyOn(HTMLElement.prototype, 'getBoundingClientRect')
        .mockImplementation(function (this: HTMLElement) {
          if (this.classList.contains('act-menu')) {
            return DOMRect.fromRect({ x: 0, y: 40, width: menuWidth, height: 120 });
          }
          if (this.querySelector(':scope > .act-menu')) {
            return DOMRect.fromRect({ x: hostLeft, y: 0, width: hostWidth, height: 34 });
          }
          return original.call(this);
        });
      return () => {
        spy.mockRestore();
        Object.defineProperty(window, 'innerWidth', { configurable: true, value: innerWidth });
      };
    }

    async function openMenu(props: Record<string, unknown> = {}): Promise<HTMLElement> {
      render(ActMenu, { props: { open: true, label: 'Actions', items: sampleItems, ...props } });
      const menu = screen.getByRole('menu');
      await waitFor(() => expect(menu).toHaveAttribute('data-side'));
      return menu;
    }

    it('stays at the inline end of its trigger where it fits there', async () => {
      const restore = layOut(1300, 34, 220, 1440);
      try {
        const menu = await openMenu();

        expect(menu).toHaveAttribute('data-side', 'end');
        expect(menu).not.toHaveClass('act-menu--start');
        expect(menu.style.translate).toBe('');
      } finally {
        restore();
      }
    });

    it('turns to the inline start where the end would leave the viewport on the left', async () => {
      // The phone's head of a plan: the trigger stands at 95 px, the menu is 220 px wide.
      const restore = layOut(95, 44, 220, 390);
      try {
        const menu = await openMenu();

        expect(menu).toHaveAttribute('data-side', 'start');
        expect(menu).toHaveClass('act-menu--start');
        expect(menu.style.translate).toBe('');
      } finally {
        restore();
      }
    });

    it('opens at the inline start for a caller that asks for it, and turns to the end where the start does not fit', async () => {
      const restoreFits = layOut(40, 120, 220, 1440);
      try {
        const menu = await openMenu({ align: 'start' });
        expect(menu).toHaveAttribute('data-side', 'start');
      } finally {
        restoreFits();
      }
      cleanup();

      const restoreTurns = layOut(1250, 120, 220, 1440);
      try {
        const menu = await openMenu({ align: 'start' });
        expect(menu).toHaveAttribute('data-side', 'end');
        expect(menu).not.toHaveClass('act-menu--start');
      } finally {
        restoreTurns();
      }
    });

    it('moves into the viewport where neither side fits, so no entry lies beyond it', async () => {
      // End: 150 + 44 - 300 = -106. Start: 150 + 300 = 450 > 390. The menu keeps its side and is
      // moved by what it passes the edge with, plus the 8 px it keeps from the edge.
      const restore = layOut(150, 44, 300, 390);
      try {
        const menu = await openMenu();

        expect(menu).toHaveAttribute('data-side', 'end');
        expect(menu.style.translate).toBe('114px');
      } finally {
        restore();
      }
    });

    it('is placed again when the viewport changes its size', async () => {
      const restore = layOut(1300, 34, 220, 1440);
      let restoreNarrow = (): void => {};
      try {
        const menu = await openMenu();
        expect(menu).toHaveAttribute('data-side', 'end');

        restore();
        restoreNarrow = layOut(95, 44, 220, 390);
        await fireEvent(window, new Event('resize'));

        await waitFor(() => expect(menu).toHaveAttribute('data-side', 'start'));
      } finally {
        restoreNarrow();
      }
    });

    it('is as wide as its entries, capped to the viewport, and lets a long entry wrap', () => {
      const style = styleOf(path.resolve(__dirname, './ActMenu.svelte'));
      const menuRules = rulesOf(style, '.act-menu').join(';');

      expect(menuRules).toContain('inline-size: max-content');
      expect(menuRules).toMatch(/max-inline-size:\s*min\(20rem, calc\(100vw - 2 \* var\(--space-2\)\)\)/);
      expect(rulesOf(style, '.act-menu--start').join(';')).toContain('inset-inline-start: 0');
      expect(rulesOf(style, '.act-menu__label').join(';')).toContain('overflow-wrap: anywhere');
    });
  });

  it('edge: a menu taller than the room is capped and scrolls', () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: sampleItems,
        maxBlockSize: '120px',
      },
    });

    const menu = screen.getByRole('menu');
    expect(menu.getAttribute('style')).toContain('max-block-size: 120px');
  });

  it('edge: opening upward adds the above modifier class', () => {
    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        items: sampleItems,
        above: true,
      },
    });

    const menu = screen.getByRole('menu');
    expect(menu).toHaveClass('act-menu--above');
  });

  it('edge: busy renders every entry inert', async () => {
    const onAct = vi.fn();
    render(ActMenu, {
      props: {
        open: true,
        label: 'Busy menu',
        items: sampleItems,
        busy: true,
        onAct,
      },
    });

    const items = screen.getAllByRole('menuitem');
    for (const item of items) {
      expect(item).toHaveAttribute('aria-disabled', 'true');
      await fireEvent.click(item);
    }

    expect(onAct).not.toHaveBeenCalled();
  });

  it('destructive action: unchanged item executes once on confirmation', async () => {
    const onAct = vi.fn();
    const onClick = vi.fn();
    render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        confirmDestructive: true,
        items: [{ id: 'delete', label: 'Delete', destructive: true, onclick: onClick }],
        onAct,
      },
    });

    const deleteItem = screen.getByRole('menuitem', { name: 'Delete' });
    await fireEvent.click(deleteItem);

    const confirmButton = screen.getByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirmButton);

    expect(onClick).toHaveBeenCalledTimes(1);
    expect(onAct).toHaveBeenCalledTimes(1);
  });

  it('destructive action: item disabled while confirmation is open does not run', async () => {
    const onAct = vi.fn();
    const onClick = vi.fn();
    const { rerender } = render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        confirmDestructive: true,
        items: [{ id: 'delete', label: 'Delete', destructive: true, onclick: onClick }],
        onAct,
      },
    });

    const deleteItem = screen.getByRole('menuitem', { name: 'Delete' });
    await fireEvent.click(deleteItem);

    await rerender({
      open: true,
      label: 'Actions',
      confirmDestructive: true,
      items: [
        { id: 'delete', label: 'Delete', destructive: true, disabled: true, onclick: onClick },
      ],
      onAct,
    });

    const confirmButton = screen.getByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirmButton);

    expect(onClick).not.toHaveBeenCalled();
    expect(onAct).not.toHaveBeenCalled();
  });

  it('destructive action: item removed while confirmation is open does not run', async () => {
    const onAct = vi.fn();
    const onClick = vi.fn();
    const { rerender } = render(ActMenu, {
      props: {
        open: true,
        label: 'Actions',
        confirmDestructive: true,
        items: [{ id: 'delete', label: 'Delete', destructive: true, onclick: onClick }],
        onAct,
      },
    });

    const deleteItem = screen.getByRole('menuitem', { name: 'Delete' });
    await fireEvent.click(deleteItem);

    await rerender({
      open: true,
      label: 'Actions',
      confirmDestructive: true,
      items: [],
      onAct,
    });

    const confirmButton = screen.getByTestId('confirm-dialog-confirm');
    await fireEvent.click(confirmButton);

    expect(onClick).not.toHaveBeenCalled();
    expect(onAct).not.toHaveBeenCalled();
  });

  it('draws one focus mark, on keyboard focus only, and no hover on a disabled entry', () => {
    const style = styleOf(path.resolve(__dirname, './ActMenu.svelte'));
    const rules = [...style.replace(/\/\*[\s\S]*?\*\//g, '').matchAll(/([^{}]+)\{([^}]*)\}/g)];

    // The entry carries no second ring style: every rule that draws the shared ring is the one
    // keyboard-focus rule.
    const ringSelectors = rules
      .filter((rule) => rule[2].includes('var(--focus-ring)'))
      .map((rule) => rule[1].trim().replace(/\s+/g, ' '));
    expect(ringSelectors).toEqual(['.act-menu__item:focus-visible']);

    const focusVisible = rulesOf(style, '.act-menu__item:focus-visible').join(';');
    expect(focusVisible).toContain('box-shadow: var(--focus-ring)');
    expect(focusVisible).toContain('outline: 2px solid transparent');

    // A mouse press opens the menu and focuses its first entry; that entry draws no ring.
    expect(rulesOf(style, '.act-menu__item:focus')).toEqual([]);

    // A hover never lights an entry the menu marks disabled for assistive technology.
    const hoverSelectors = rules
      .filter((rule) => rule[1].includes(':hover') && rule[2].includes('background-color'))
      .map((rule) => rule[1].trim().replace(/\s+/g, ' '));
    expect(hoverSelectors).toEqual([".act-menu__item:hover:not([aria-disabled='true'])"]);
  });

  it('conforms to design tokens: layer-menu, focus ring, and mobile 44px height', () => {
    const style = styleOf(path.resolve(__dirname, './ActMenu.svelte'));
    const menuRules = rulesOf(style, '.act-menu').join(';');
    const itemRules = rulesOf(style, '.act-menu__item').join(';');

    expect(menuRules).toContain('z-index: var(--layer-menu)');
    expect(menuRules).toContain('overflow-y: auto');
    expect(itemRules).toContain('inline-size: 100%');
    expect(style).toContain('min-block-size: 44px');
  });

  it('keeps the focus ring off the dimmed element so ring and reason hold contrast in both themes', async () => {
    const { ruleOf, stylesheetOf, parseThemes, tokenOf } = await import('../test/stylesheet');
    const { contrastRatio } = await import('../../test/colourMetrics');

    const stylesheet = stylesheetOf(path.resolve(__dirname, './ActMenu.svelte'));
    const disabledRule = ruleOf(stylesheet, '.act-menu__item--disabled');

    // The focus ring lives on .act-menu__item:focus-visible (the <button>); putting `opacity`
    // directly on .act-menu__item--disabled dims the focus ring and the disabled reason with it.
    expect(disabledRule).not.toMatch(/\bopacity\s*:/);

    const opacityMatch = /\bopacity\s*:\s*([\d.]+)/.exec(disabledRule);
    const ringElementOpacity = opacityMatch ? Number(opacityMatch[1]) : 1;

    const blend = (fgHex: string, bgHex: string, alpha: number): string => {
      const parseChannel = (hex: string, offset: number) =>
        Number.parseInt(hex.slice(offset, offset + 2), 16);
      const ch = (fg: number, bg: number) =>
        Math.round(fg * alpha + bg * (1 - alpha))
          .toString(16)
          .padStart(2, '0');
      const r = ch(parseChannel(fgHex, 1), parseChannel(bgHex, 1));
      const g = ch(parseChannel(fgHex, 3), parseChannel(bgHex, 3));
      const b = ch(parseChannel(fgHex, 5), parseChannel(bgHex, 5));
      return `#${r}${g}${b}`;
    };

    const themes = parseThemes(fs.readFileSync(path.resolve(__dirname, '../../styles/tokens.css'), 'utf-8'));
    for (const mode of ['light', 'dark'] as const) {
      const tokens = themes[mode];
      const brand = tokenOf(tokens, '--color-brand');
      const bgSubtle = tokenOf(tokens, '--color-bg-subtle');
      const bgRaised = tokenOf(tokens, '--color-bg-raised');
      const textMuted = tokenOf(tokens, '--color-text-muted');

      const effectiveRingOnSubtle = blend(brand, bgSubtle, ringElementOpacity);
      const effectiveRingOnRaised = blend(brand, bgRaised, ringElementOpacity);
      const effectiveReasonOnSubtle = blend(textMuted, bgSubtle, ringElementOpacity);

      expect(
        contrastRatio(effectiveRingOnSubtle, bgSubtle),
        `${mode} theme focus ring on subtle surface`,
      ).toBeGreaterThanOrEqual(3);
      expect(
        contrastRatio(effectiveRingOnRaised, bgRaised),
        `${mode} theme focus ring on raised menu surface`,
      ).toBeGreaterThanOrEqual(3);
      expect(
        contrastRatio(effectiveReasonOnSubtle, bgSubtle),
        `${mode} theme disabled reason text contrast`,
      ).toBeGreaterThanOrEqual(4.5);
    }
  });
});
