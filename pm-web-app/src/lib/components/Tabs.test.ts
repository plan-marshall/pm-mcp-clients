import path from 'node:path';
import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import Tabs from './Tabs.svelte';
import { ruleOf, stylesheetOf } from '../test/stylesheet';

/**
 * `Tabs` (VD-P-05, VD-S-03): the underline tab list, the active tab in the brand colour, and the
 * counts of a tab as `CountBadge`. The keyboard belongs to the widget: the arrow keys move within
 * the list, Home and End jump to either end, and the tab a person lands on is the one that selects.
 */

const LABEL = 'Plan sections';

const TABS = [
  { id: 'open', label: 'Open', count: 2 },
  { id: 'done', label: 'Done' },
  { id: 'failed', label: 'Failed', count: 3, attention: true },
];

describe('Tabs', () => {
  it('draws one tab per entry and selects the given one alone', () => {
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL } });
    const tabs = screen.getAllByRole('tab');

    expect(tabs.map((tab) => tab.textContent?.trim())).toEqual(['Open 2', 'Done', 'Failed ! 3']);
    expect(tabs[0]).toHaveAttribute('aria-selected', 'true');
    expect(tabs[1]).toHaveAttribute('aria-selected', 'false');
    expect(tabs[2]).toHaveAttribute('aria-selected', 'false');
  });

  it('names the list, so a page with two of them tells them apart', () => {
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL } });

    expect(screen.getByRole('tablist', { name: LABEL })).toBeInTheDocument();
  });

  it('keeps only the selected tab in the tab sequence', () => {
    render(Tabs, { props: { tabs: TABS, active: 'done', label: LABEL } });
    const tabs = screen.getAllByRole('tab');

    expect(tabs[0]).toHaveAttribute('tabindex', '-1');
    expect(tabs[1]).toHaveAttribute('tabindex', '0');
    expect(tabs[2]).toHaveAttribute('tabindex', '-1');
  });

  it('reports the tab a person clicks', async () => {
    const onSelect = vi.fn();
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL, onSelect } });

    await fireEvent.click(screen.getByRole('tab', { name: /Done/ }));

    expect(onSelect).toHaveBeenCalledWith('done');
    expect(screen.getByRole('tab', { name: /Done/ })).toHaveAttribute('aria-selected', 'true');
  });

  it('moves through the tabs with the arrow keys, wrapping at the ends', async () => {
    const onSelect = vi.fn();
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL, onSelect } });
    const tabs = screen.getAllByRole('tab');

    tabs[0].focus();
    await fireEvent.keyDown(tabs[0], { key: 'ArrowRight' });

    expect(document.activeElement).toBe(tabs[1]);
    expect(onSelect).toHaveBeenLastCalledWith('done');

    await fireEvent.keyDown(tabs[1], { key: 'ArrowLeft' });

    expect(document.activeElement).toBe(tabs[0]);
    expect(onSelect).toHaveBeenLastCalledWith('open');

    await fireEvent.keyDown(tabs[0], { key: 'ArrowLeft' });

    expect(document.activeElement).toBe(tabs[2]);
    expect(onSelect).toHaveBeenLastCalledWith('failed');
  });

  it('moves from the list’s own box to the selected tab, then through the tabs', async () => {
    const onSelect = vi.fn();
    render(Tabs, { props: { tabs: TABS, active: 'done', label: LABEL, onSelect } });
    const tablist = screen.getByRole('tablist', { name: LABEL });
    const tabs = screen.getAllByRole('tab');

    // A press on the gap between tabs puts the focus on the list, not on a tab: the walk starts at
    // the tab that is selected.
    tablist.focus();
    await fireEvent.keyDown(tablist, { key: 'ArrowRight' });

    expect(document.activeElement).toBe(tabs[2]);
    expect(onSelect).toHaveBeenLastCalledWith('failed');

    await fireEvent.keyDown(tabs[2], { key: 'ArrowRight' });

    expect(document.activeElement).toBe(tabs[0]);
    expect(onSelect).toHaveBeenLastCalledWith('open');
  });

  it('jumps to the first and the last tab with Home and End', async () => {
    const onSelect = vi.fn();
    render(Tabs, { props: { tabs: TABS, active: 'done', label: LABEL, onSelect } });
    const tabs = screen.getAllByRole('tab');

    tabs[1].focus();
    await fireEvent.keyDown(tabs[1], { key: 'End' });

    expect(document.activeElement).toBe(tabs[2]);
    expect(onSelect).toHaveBeenLastCalledWith('failed');

    await fireEvent.keyDown(tabs[2], { key: 'Home' });

    expect(document.activeElement).toBe(tabs[0]);
    expect(onSelect).toHaveBeenLastCalledWith('open');
  });

  it('draws the count of a tab as a badge, and none for a tab without one', () => {
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL } });
    const badges = screen.getAllByTestId('count-badge');

    expect(badges.map((badge) => badge.textContent?.trim())).toEqual(['2', '! 3']);
    expect(screen.getByRole('tab', { name: /Done/ }).querySelector('[data-testid]')).toBeNull();
  });

  it('ignores keys that are not the widget’s own', async () => {
    const onSelect = vi.fn();
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL, onSelect } });
    const tabs = screen.getAllByRole('tab');

    tabs[0].focus();
    await fireEvent.keyDown(tabs[0], { key: 'a' });

    expect(document.activeElement).toBe(tabs[0]);
    expect(onSelect).not.toHaveBeenCalled();
  });

  it('selects its first tab when the view fills the list after the render', async () => {
    const { rerender } = render(Tabs, { props: { tabs: [], active: undefined, label: LABEL } });

    await rerender({ tabs: TABS });

    const tabs = screen.getAllByRole('tab');
    expect(tabs[0]).toHaveAttribute('aria-selected', 'true');
    expect(tabs[0]).toHaveAttribute('tabindex', '0');
  });

  it('takes the tab the view selected when that tab arrives with the list', async () => {
    const { rerender } = render(Tabs, { props: { tabs: [], active: 'failed', label: LABEL } });

    await rerender({ tabs: TABS });

    expect(screen.getByRole('tab', { name: /Failed/ })).toHaveAttribute('aria-selected', 'true');
  });

  it('falls back to the first tab when the selected one leaves the list', async () => {
    const { rerender } = render(Tabs, { props: { tabs: TABS, active: 'failed', label: LABEL } });

    await rerender({ tabs: TABS.slice(0, 2), active: 'failed' });

    const tabs = screen.getAllByRole('tab');
    expect(tabs[0]).toHaveAttribute('aria-selected', 'true');
  });

  it('takes the tab the view selects again after clearing the selection', async () => {
    const { rerender } = render(Tabs, { props: { tabs: TABS, active: 'done', label: LABEL } });

    await rerender({ tabs: TABS, active: undefined });
    await fireEvent.click(screen.getByRole('tab', { name: /Failed/ }));
    await rerender({ tabs: TABS, active: 'done' });

    expect(screen.getByRole('tab', { name: /Done/ })).toHaveAttribute('aria-selected', 'true');
  });

  it('scrolls the tab list on one line and brings the selected tab into view', async () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'Tabs.svelte'));
    const list = ruleOf(stylesheet, '.tabs');
    expect(list).toMatch(/flex-wrap:\s*nowrap;/);
    expect(list).toMatch(/overflow-x:\s*auto;/);
    const tab = ruleOf(stylesheet, '.tabs__tab');
    expect(tab).toMatch(/flex:\s*0\s+0\s+auto;/);
    expect(tab).toMatch(/scroll-snap-align:\s*start;/);

    const scrolled: HTMLElement[] = [];
    const original = HTMLElement.prototype.scrollIntoView;
    HTMLElement.prototype.scrollIntoView = function scrollIntoView(this: HTMLElement) {
      scrolled.push(this);
    } as typeof HTMLElement.prototype.scrollIntoView;
    try {
      const { rerender } = render(Tabs, {
        props: { tabs: TABS, active: 'open', label: LABEL },
      });
      const tablist = screen.getByRole('tablist', { name: LABEL });
      Object.defineProperty(tablist, 'scrollWidth', { configurable: true, value: 300 });
      Object.defineProperty(tablist, 'clientWidth', { configurable: true, value: 120 });
      scrolled.length = 0;
      await rerender({ tabs: TABS, active: 'failed' });

      expect(scrolled.at(-1)).toBe(screen.getByRole('tab', { name: /Failed/ }));
    } finally {
      HTMLElement.prototype.scrollIntoView = original;
    }
  });

  it('names the count and the panel a tab controls when the view does', () => {
    render(Tabs, {
      props: {
        tabs: [
          {
            id: 'open',
            label: 'Open',
            count: 2,
            countLabel: '2 need you',
            panelId: 'panel-open',
          },
        ],
        active: 'open',
        label: LABEL,
      },
    });
    const tab = screen.getByRole('tab', { name: 'Open 2 need you' });

    expect(tab).toHaveAttribute('aria-controls', 'panel-open');
    expect(within(tab).getByText('Open')).toBeInTheDocument();
  });

  it('leaves room for the focus ring inside the scrolling tab strip (D8a)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'Tabs.svelte'));
    const list = ruleOf(stylesheet, '.tabs');
    expect(list).toMatch(/padding:\s*var\(--space-1\);/);
    expect(list).toMatch(/scroll-padding-inline:\s*var\(--space-1\);/);
  });

  it('scrolls the active tab into view when the strip resizes without a selection change (D8b)', async () => {
    let resizeCallback: ResizeObserverCallback | undefined;
    const originalRO = globalThis.ResizeObserver;
    globalThis.ResizeObserver = class MockResizeObserver {
      constructor(cb: ResizeObserverCallback) {
        resizeCallback = cb;
      }
      observe(): void {}
      unobserve(): void {}
      disconnect(): void {}
    } as unknown as typeof ResizeObserver;

    const scrolled: HTMLElement[] = [];
    const originalScroll = HTMLElement.prototype.scrollIntoView;
    HTMLElement.prototype.scrollIntoView = function scrollIntoView(this: HTMLElement) {
      scrolled.push(this);
    } as typeof HTMLElement.prototype.scrollIntoView;

    try {
      render(Tabs, { props: { tabs: TABS, active: 'failed', label: LABEL } });
      const tablist = screen.getByRole('tablist', { name: LABEL });
      const activeTab = screen.getByRole('tab', { name: /Failed/ });
      Object.defineProperty(tablist, 'scrollWidth', { configurable: true, value: 300 });
      Object.defineProperty(tablist, 'clientWidth', { configurable: true, value: 120 });
      tablist.scrollLeft = 0;
      vi.spyOn(tablist, 'getBoundingClientRect').mockReturnValue({
        left: 0,
        right: 120,
        top: 0,
        bottom: 40,
        width: 120,
        height: 40,
        x: 0,
        y: 0,
        toJSON: () => ({}),
      });
      vi.spyOn(activeTab, 'getBoundingClientRect').mockReturnValue({
        left: 180,
        right: 260,
        top: 0,
        bottom: 40,
        width: 80,
        height: 40,
        x: 180,
        y: 0,
        toJSON: () => ({}),
      });
      scrolled.length = 0;

      expect(resizeCallback).toBeDefined();
      resizeCallback?.([], {} as ResizeObserver);
      expect(tablist.scrollLeft).toBe(140);
      expect(scrolled).toHaveLength(0);
    } finally {
      globalThis.ResizeObserver = originalRO;
      HTMLElement.prototype.scrollIntoView = originalScroll;
    }
  });

  it('marks the edge behind which more tabs follow, and no edge of a list that shows them all (WR2-048)', async () => {
    render(Tabs, { props: { tabs: TABS, active: 'open', label: LABEL } });
    const tablist = screen.getByRole('tablist', { name: LABEL });

    // Every tab is in view: the list ends cleanly at both edges.
    await fireEvent.scroll(tablist);
    expect(tablist).not.toHaveAttribute('data-scroll-end');
    expect(tablist).not.toHaveAttribute('data-scroll-start');

    // Tabs follow behind the end: that edge says so.
    Object.defineProperty(tablist, 'scrollWidth', { configurable: true, value: 300 });
    Object.defineProperty(tablist, 'clientWidth', { configurable: true, value: 120 });
    tablist.scrollLeft = 0;
    await fireEvent.scroll(tablist);
    expect(tablist).toHaveAttribute('data-scroll-end');
    expect(tablist).not.toHaveAttribute('data-scroll-start');

    // Scrolled to the last tab: the start is the edge that hides tabs now.
    tablist.scrollLeft = 180;
    await fireEvent.scroll(tablist);
    expect(tablist).not.toHaveAttribute('data-scroll-end');
    expect(tablist).toHaveAttribute('data-scroll-start');
  });
});
