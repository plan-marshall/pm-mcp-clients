import { describe, it, expect, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { flushSync } from 'svelte';
import { render, screen, fireEvent } from '@testing-library/svelte';
import NavRail from './NavRail.svelte';
import MascotFigure from '../components/MascotFigure.svelte';
import { mascotFiles } from '../assets/mascot/mascotFiles';
import * as runtime from '../stores/runtime';
import { runtimeStore } from '../stores/runtime';
import { attentionStore } from '../stores/attention';
import { currentLocale, messagesStore } from '../i18n';
import { apiClient } from '../api/client';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { reportBox } from '../test/resizeObserver';
import { ALL_NAV_ITEMS } from './nav';

const COMPONENT_PATH = path.resolve(__dirname, 'NavRail.svelte');

/** The size query under which the rail-foot bear shows: enough free height below the destinations. */
const BEAR_CONTAINER = '@container rail-free (min-height: 260px)';

function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/**
 * @param collapsed whether the rail shows icons only
 * @returns the rendered rail
 */
function renderRail(collapsed: boolean): HTMLElement {
  render(NavRail, {
    props: { collapsed, onToggle: () => {} },
  });
  return screen.getByTestId('nav-rail');
}

describe('NavRail component', () => {
  beforeEach(() => {
    runtimeStore.update((state) => ({
      ...state,
      isPaired: true,
      isOnboarded: true,
      isInitialized: true,
      currentRoute: 'projects',
      openDecisionsCount: 0,
      unreadReportsCount: 0,
    }));
    attentionStore.update((state) => ({ ...state, total: 0 }));
  });

  it('draws the list of what waits first, carrying the attention store’s total', () => {
    useCatalogue('en');
    attentionStore.update((state) => ({ ...state, total: 4 }));

    renderRail(false);

    const entries = Array.from(screen.getByTestId('nav-rail').querySelectorAll('.nav-rail__item'));
    expect(entries[0]).toHaveTextContent('What waits');
    const count = screen.getByTestId('nav-inbox-btn-count');
    expect(count).toHaveTextContent('! 4');
    expect(count.querySelector('[data-testid="count-badge"]')).toHaveClass(
      'count-badge--attention',
    );
  });

  it('keeps the entry visible without a count while nothing waits', () => {
    useCatalogue('en');

    renderRail(false);

    expect(screen.getByTestId('nav-inbox-btn')).toHaveTextContent('What waits');
    expect(screen.queryByTestId('nav-inbox-btn-count')).not.toBeInTheDocument();
  });

  it('calls openAttention when What waits is clicked', async () => {
    useCatalogue('en');
    const attentionSpy = vi.spyOn(runtime, 'openAttention').mockImplementation(() => {});

    renderRail(false);
    await fireEvent.click(screen.getByTestId('nav-inbox-btn'));

    expect(attentionSpy).toHaveBeenCalled();
  });

  it('calls openRunningWork when Running work is clicked', async () => {
    useCatalogue('en');
    const runningWorkSpy = vi.spyOn(runtime, 'openRunningWork').mockResolvedValue(undefined);

    renderRail(false);
    await fireEvent.click(screen.getByTestId('nav-overview-btn'));

    expect(runningWorkSpy).toHaveBeenCalled();
  });

  it('renders Settings in English and Einstellungen in German for the machine settings rail link', () => {
    useCatalogue('en');
    const { unmount } = render(NavRail, {
      props: {
        collapsed: false,
        onToggle: () => {},
      },
    });

    expect(screen.getByRole('link', { name: 'Settings' })).toBeInTheDocument();
    unmount();

    useCatalogue('de');
    render(NavRail, {
      props: {
        collapsed: false,
        onToggle: () => {},
      },
    });

    expect(screen.getByRole('link', { name: 'Einstellungen' })).toBeInTheDocument();
  });

  it('switches the interface language when the language toggle is clicked', async () => {
    useCatalogue('en');
    vi.spyOn(apiClient, 'getMessages').mockImplementation((locale) =>
      Promise.resolve(loadMessages(locale === 'de' ? 'de' : 'en')),
    );
    renderRail(false);
    const toggle = screen.getByTestId('language-toggle');
    expect(toggle).toHaveTextContent('DE');
    expect(toggle).toHaveAccessibleName('Toggle language: DE');

    await fireEvent.click(toggle);

    // The rail reads German, and the toggle offers the way back.
    expect(await screen.findByRole('link', { name: 'Einstellungen' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Settings' })).toBeNull();
    expect(toggle).toHaveTextContent('EN');
    expect(toggle).toHaveAccessibleName('Sprache wechseln: EN');
  });

  it('collapses the rail when its toggle is clicked, and expands it on the next click', async () => {
    useCatalogue('en');
    let collapsed = false;
    const onToggle = vi.fn(() => {
      collapsed = !collapsed;
    });
    const rendered = render(NavRail, { props: { collapsed, onToggle } });
    const rail = screen.getByTestId('nav-rail');
    expect(rail).not.toHaveClass('nav-rail--collapsed');

    await fireEvent.click(screen.getByRole('button', { name: 'Collapse the navigation' }));
    await rendered.rerender({ collapsed, onToggle });

    // The owner keeps the state; the rail shows it and names the way back.
    expect(onToggle).toHaveBeenCalledTimes(1);
    expect(rail).toHaveClass('nav-rail--collapsed');
    expect(screen.queryByRole('button', { name: 'Collapse the navigation' })).toBeNull();

    await fireEvent.click(screen.getByRole('button', { name: 'Expand the navigation' }));
    await rendered.rerender({ collapsed, onToggle });

    expect(onToggle).toHaveBeenCalledTimes(2);
    expect(rail).not.toHaveClass('nav-rail--collapsed');
    expect(screen.getByRole('button', { name: 'Collapse the navigation' })).toBeInTheDocument();
  });

  it('renders every rail destination as a link with its href and current marker', () => {
    useCatalogue('en');
    renderRail(false);

    const expectedHrefs: Record<string, string> = {
      needs: '/?lens=waits',
      running: '/overview',
      projects: '/projects',
      decisions: '/decisions',
      reports: '/reports',
      system: '/system',
      designer: '/designer',
      settings: '/settings',
    };

    for (const item of ALL_NAV_ITEMS) {
      const entry = screen.getByTestId(item.testId);
      expect(entry.tagName).toBe('A');
      expect(entry).toHaveAttribute('href', expectedHrefs[item.id]);
    }
    expect(screen.getByTestId('nav-projects-btn')).toHaveAttribute('aria-current', 'page');
    expect(screen.getByTestId('nav-decisions-btn')).not.toHaveAttribute('aria-current');
  });

  it('activates plain clicks with preventDefault while letting modified clicks follow href', () => {
    useCatalogue('en');
    const navSpy = vi.spyOn(runtime, 'navigateTo').mockImplementation(() => {});
    renderRail(false);

    const link = screen.getByTestId('nav-decisions-btn');

    const modified = new MouseEvent('click', { bubbles: true, cancelable: true, ctrlKey: true });
    link.dispatchEvent(modified);
    expect(modified.defaultPrevented).toBe(false);
    expect(navSpy).not.toHaveBeenCalled();

    const plain = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    link.dispatchEvent(plain);
    expect(plain.defaultPrevented).toBe(true);
    expect(navSpy).toHaveBeenCalledWith('decisions');
  });

  it('keeps destination names first in the collapsed rail, with count words after the label', () => {
    useCatalogue('en');
    attentionStore.update((state) => ({ ...state, total: 18 }));
    runtimeStore.update((state) => ({
      ...state,
      openDecisionsCount: 3,
      unreadReportsCount: 5,
    }));

    renderRail(true);

    const messages = loadMessages('en');
    for (const item of ALL_NAV_ITEMS) {
      const label = messages[item.labelKey];
      const entry = screen.getByTestId(item.testId);
      expect(entry).toHaveAccessibleName(new RegExp(`^${label}`));
    }
    expect(screen.getByTestId('nav-inbox-btn')).toHaveAccessibleName(/^What waits\s+!\s*18$/);
    expect(screen.getByTestId('nav-decisions-btn')).toHaveAccessibleName(/^Decisions\s+3 open$/);
    expect(screen.getByTestId('nav-reports-btn')).toHaveAccessibleName(
      /^Reports\s+5 unread reports$/,
    );

    // jsdom applies no component CSS, so the names above hold on any code: the rule that keeps the
    // name first is what the test asserts — the label is visually hidden, never display: none, and
    // the count is out of the flow beside it, so the name stands first wherever it is drawn.
    const stylesheet = stylesheetOf(COMPONENT_PATH);
    const labelRule = ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__item-label');
    expect(labelRule).not.toMatch(/display:\s*none/);
    expect(labelRule).toMatch(/clip-path:\s*inset\(50%\)/);
    const countRule = ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__count');
    expect(countRule).toMatch(/position:\s*absolute/);
    expect(countRule).not.toMatch(/(^|[^-])order:/);
  });

  it('hides collapsed rail labels visually instead of display: none', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);
    const rule = ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__item-label');

    expect(rule).not.toMatch(/display:\s*none/);
  });

  it('keeps the collapsed rail’s count badges inside the rail, so no horizontal scrollbar appears', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);

    expect(ruleOf(stylesheet, '.nav-rail__groups')).toMatch(/overflow-x:\s*hidden/);
    const collapsedCount = ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__count');
    expect(collapsedCount).toMatch(/inset-inline-end:\s*0/);
    expect(collapsedCount).not.toMatch(/translate\(\s*14px/);
  });

  it('renders CountBadge with attention tone for What waits and neutral for other counts', () => {
    useCatalogue('en');
    attentionStore.update((state) => ({ ...state, total: 18 }));
    runtimeStore.update((state) => ({
      ...state,
      openDecisionsCount: 3,
      unreadReportsCount: 5,
    }));

    renderRail(false);

    const needsBadge = screen
      .getByTestId('nav-inbox-btn-count')
      .querySelector('[data-testid="count-badge"]');
    expect(needsBadge).toHaveClass('count-badge--attention');
    expect(needsBadge).toHaveTextContent('! 18');

    const decisionsBadge = screen
      .getByTestId('nav-decisions-btn-count')
      .querySelector('[data-testid="count-badge"]');
    expect(decisionsBadge).toHaveClass('count-badge--neutral');
    expect(decisionsBadge).toHaveTextContent('3');

    const reportsBadge = screen
      .getByTestId('nav-reports-btn-count')
      .querySelector('[data-testid="count-badge"]');
    expect(reportsBadge).toHaveClass('count-badge--neutral');
    expect(reportsBadge).toHaveTextContent('5');
  });

  describe('the head', () => {
    /** Leaves the browser unpaired, so the head draws the inert brand. */
    function unpair(): void {
      runtimeStore.update((state) => ({ ...state, isPaired: false }));
    }

    it.each([
      ['brand-home', false],
      ['brand-inert', true],
    ] as const)(
      'draws the 28 px colour mark without a plate in the %s branch',
      (testId, unpaired) => {
        useCatalogue('en');
        if (unpaired) unpair();
        renderRail(false);

        const brand = screen.getByTestId(testId);
        const marks = brand.querySelectorAll('[data-testid="brand-mark"]');

        expect(marks).toHaveLength(1);
        expect(marks[0]).toHaveAttribute('data-size', '28');
        expect(marks[0]).toHaveAttribute('data-rendering', 'colour');
        expect(marks[0]).toHaveAttribute('aria-hidden', 'true');
        expect(screen.queryByTestId('brand-mark-plate')).not.toBeInTheDocument();
        expect(brand.querySelector('.brand-mark-plate')).toBeNull();
      },
    );

    it.each(['en', 'de'] as const)(
      'names the brand on the collapsed home control in %s',
      (locale) => {
        useCatalogue(locale);
        renderRail(true);

        expect(screen.getByTestId('brand-home')).toHaveAccessibleName(/plan-marshall/);
      },
    );

    it.each(['en', 'de'] as const)(
      'names the brand by the mark of the collapsed inert head in %s',
      (locale) => {
        useCatalogue(locale);
        unpair();
        renderRail(true);

        const inert = screen.getByTestId('brand-inert');
        const mark = inert.querySelector('[data-testid="brand-mark"]');

        expect(mark).toHaveAttribute('role', 'img');
        expect(mark).toHaveAccessibleName(/plan-marshall/);
        expect(mark).not.toHaveAttribute('aria-hidden');
      },
    );
  });

  describe('the rail-foot bear', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);

    beforeEach(() => useCatalogue('en'));

    it('carries the bear class on the expanded rail', () => {
      const rail = renderRail(false);

      expect(rail).toHaveClass('nav-rail--bear');
      expect(screen.getByTestId('rail-spacer').querySelector('.nav-rail__bear')).toHaveAttribute(
        'aria-hidden',
        'true',
      );
    });

    it('drops the bear class on the collapsed rail', () => {
      const rail = renderRail(true);

      expect(rail).not.toHaveClass('nav-rail--bear');
    });

    it('drops the bear class while a mascot figure is on screen', () => {
      render(MascotFigure, { props: { pose: 'all-clear', crop: 'bust', height: 140 } });
      reportBox(screen.getByTestId('mascot-figure'), 108, 140);

      const rail = renderRail(false);

      expect(rail).not.toHaveClass('nav-rail--bear');
    });

    it('keeps the bear beside a mounted figure the page hides', () => {
      // The pairing page between 768 and 1032 px with the expanded rail: its container query sets
      // the hero to display: none, so the figure is mounted but has no box.
      render(MascotFigure, { props: { pose: 'welcome', height: 320, eager: true } });

      const rail = renderRail(false);

      expect(screen.getByTestId('mascot-figure')).toBeInTheDocument();
      expect(rail).toHaveClass('nav-rail--bear');
    });

    it('follows the figure as the page hides and shows it again', () => {
      render(MascotFigure, { props: { pose: 'welcome', height: 320, eager: true } });
      const figure = screen.getByTestId('mascot-figure');
      const rail = renderRail(false);

      reportBox(figure, 218, 320);
      flushSync();
      expect(rail).not.toHaveClass('nav-rail--bear');

      // The page narrows below the figure's container query.
      reportBox(figure, 0, 0);
      flushSync();
      expect(rail).toHaveClass('nav-rail--bear');

      // The page widens again.
      reportBox(figure, 218, 320);
      flushSync();
      expect(rail).not.toHaveClass('nav-rail--bear');
    });

    it('sets no style attribute on the rail, the free height or the bear', () => {
      const rail = renderRail(false);
      const spacer = screen.getByTestId('rail-spacer');

      expect(rail).not.toHaveAttribute('style');
      expect(spacer).not.toHaveAttribute('style');
      expect(spacer.querySelectorAll('[style]')).toHaveLength(0);
    });

    it('draws the bust of the default marshal from the stylesheet at 0.18 in the light theme', () => {
      const bear = ruleOf(blockOf(stylesheet, BEAR_CONTAINER), '.nav-rail--bear .nav-rail__bear');

      expect(bear).toMatch(
        /image-set\(\s*url\('\.\.\/assets\/mascot\/mascot-source-bust-1x\.webp'\)\s*1x,/,
      );
      expect(bear).toMatch(/url\('\.\.\/assets\/mascot\/mascot-source-bust-2x\.webp'\)\s*2x/);
      expect(bear).toMatch(/opacity:\s*0\.18\s*;/);
      expect(bear).toMatch(/pointer-events:\s*none\s*;/);
      expect(bear).not.toMatch(/animation|transition/);
    });

    it('draws the bust at 0.12 in the dark theme', () => {
      const dark = ruleOf(
        blockOf(stylesheet, BEAR_CONTAINER),
        ":global([data-theme='dark']) .nav-rail--bear .nav-rail__bear",
      );

      expect(dark).toMatch(/opacity:\s*0\.12\s*;/);
    });

    it('sets aspect-ratio matching the bust crop dimensions in mascotFiles.ts', () => {
      const bear = ruleOf(blockOf(stylesheet, BEAR_CONTAINER), '.nav-rail--bear .nav-rail__bear');
      const bust = mascotFiles('welcome', 'bust');
      expect(bear).toMatch(
        new RegExp(String.raw`aspect-ratio:\s*${bust.width}\s*/\s*${bust.height}\s*;`),
      );
    });

    it('shows only where the free height below the destinations reaches 260 px', () => {
      expect(ruleOf(stylesheet, '.nav-rail__spacer')).toMatch(
        /container:\s*rail-free\s*\/\s*size\s*;/,
      );
      // Outside the size query no rule draws the bear, so too little free height leaves it empty.
      const outside = stylesheet.replace(blockOf(stylesheet, BEAR_CONTAINER), '');
      expect(outside).not.toContain('.nav-rail__bear');
    });

    it('is hidden on the phone with the rail', () => {
      expect(ruleOf(blockOf(stylesheet, '@media (max-width: 767px)'), '.nav-rail')).toMatch(
        /display:\s*none\s*;/,
      );
    });
  });
});
