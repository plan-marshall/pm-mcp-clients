import { describe, it, expect, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { flushSync } from 'svelte';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import NavRail from './NavRail.svelte';
import MascotFigure from '../components/MascotFigure.svelte';
import * as runtime from '../stores/runtime';
import { runtimeStore } from '../stores/runtime';
import { attentionStore } from '../stores/attention';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';
import { reportBox } from '../test/resizeObserver';
import { ALL_NAV_ITEMS } from './nav';

const COMPONENT_PATH = path.resolve(__dirname, 'NavRail.svelte');

/** The window heights the bear of the rail shows in (brand-mark-mascot.adoc, The Bear of the Rail). */
const BEAR_WINDOW = '@media (min-height: 680px)';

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

  it('carries neither the theme nor the language: both are asked at the first call', () => {
    useCatalogue('en');

    const rail = renderRail(false);

    expect(rail.querySelectorAll('input[type="radio"]')).toHaveLength(0);
    expect(within(rail).getAllByRole('button')).toEqual([
      screen.getByTestId('brand-home'),
      screen.getByTestId('rail-toggle'),
    ]);
  });

  // The conditions themselves are `frame.test.ts`'s.
  it('is absent on a page that leads nowhere yet', () => {
    useCatalogue('en');
    runtimeStore.update((state) => ({ ...state, isPaired: false }));

    render(NavRail, { props: { collapsed: false, onToggle: () => {} } });

    expect(screen.queryByTestId('nav-rail')).not.toBeInTheDocument();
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
    const countRule = ruleOf(
      stylesheet,
      '.nav-rail--collapsed .nav-rail__entry :global(.nav-rail__count)',
    );
    expect(countRule).toMatch(/position:\s*absolute/);
    expect(countRule).not.toMatch(/(^|[^-])order:/);
  });

  it('hides collapsed rail labels visually instead of display: none', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);
    const rule = ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__item-label');

    expect(rule).not.toMatch(/display:\s*none/);
  });

  it('sets a count of the collapsed rail to the corner above its icon, inside the rail (WR2-287)', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);

    expect(ruleOf(stylesheet, '.nav-rail__groups')).toMatch(/overflow-x:\s*hidden/);
    const count = ruleOf(
      stylesheet,
      '.nav-rail--collapsed .nav-rail__entry :global(.nav-rail__count)',
    );
    expect(count).toMatch(/inset-inline-end:\s*0/);
    expect(count).not.toMatch(/transform/);
    // The entry grows by the height of the count, so the icon starts below it.
    const item = ruleOf(
      stylesheet,
      '.nav-rail--collapsed .nav-rail__entry :global(.nav-rail__item:has(.nav-rail__count))',
    );
    expect(item).toMatch(/padding-block-start:\s*calc\(20px \+ var\(--space-1\)\)/);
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
    it('draws the 28 px colour mark without a plate', () => {
      useCatalogue('en');
      renderRail(false);

      const brand = screen.getByTestId('brand-home');
      const marks = brand.querySelectorAll('[data-testid="brand-mark"]');

      expect(marks).toHaveLength(1);
      expect(marks[0]).toHaveAttribute('data-size', '28');
      expect(marks[0]).toHaveAttribute('data-rendering', 'colour');
      expect(marks[0]).toHaveAttribute('aria-hidden', 'true');
      expect(screen.queryByTestId('brand-mark-plate')).not.toBeInTheDocument();
      expect(brand.querySelector('.brand-mark-plate')).toBeNull();
    });

    it.each(['en', 'de'] as const)(
      'names the brand on the collapsed home control in %s',
      (locale) => {
        useCatalogue(locale);
        renderRail(true);

        expect(screen.getByTestId('brand-home')).toHaveAccessibleName(/plan-marshall/);
      },
    );

    it.each([false, true])(
      'carries the control that folds the rail, a quiet icon of a window (collapsed: %s)',
      (collapsed) => {
        useCatalogue('en');
        const rail = renderRail(collapsed);

        const head = rail.querySelector('.nav-rail__head') as HTMLElement;
        const fold = within(head).getByTestId('rail-toggle');
        expect(fold.querySelector('[data-icon="act.rail"]')).not.toBeNull();
        expect(within(head).getByTestId('brand-home').compareDocumentPosition(fold)).toBe(
          Node.DOCUMENT_POSITION_FOLLOWING,
        );
      },
    );

    it('draws the control at 32 px at the end of the head, and below the icon when collapsed', () => {
      const stylesheet = stylesheetOf(COMPONENT_PATH);

      const fold = ruleOf(stylesheet, '.nav-rail__head :global(.nav-rail__fold)');
      expect(fold).toMatch(/inline-size:\s*32px/);
      expect(fold).toMatch(/block-size:\s*32px/);
      expect(fold).not.toMatch(/border:\s*1px/);
      expect(ruleOf(stylesheet, '.nav-rail__head')).toMatch(/justify-content:\s*space-between/);
      expect(ruleOf(stylesheet, '.nav-rail--collapsed .nav-rail__head')).toMatch(
        /flex-direction:\s*column/,
      );
    });
  });

  // README.adoc, The App Shell: the rail is as long as its destinations and fades below the last.
  describe('the length of the rail', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);

    it('ends with its content, at most at the end of the window, where its groups scroll', () => {
      const rail = ruleOf(stylesheet, '.nav-rail');
      expect(rail).toMatch(/align-self:\s*flex-start/);
      expect(rail).toMatch(/max-block-size:\s*100%/);
      expect(rail).not.toMatch(/min-block-size/);

      const groups = ruleOf(stylesheet, '.nav-rail__groups');
      expect(groups).toMatch(/flex:\s*0 1 auto/);
      expect(groups).toMatch(/overflow-y:\s*auto/);
      expect(ruleOf(stylesheet, '.nav-rail__head')).toMatch(/flex:\s*0 0 auto/);
    });

    it('fades its ground and its line over 6rem below the last destination', () => {
      expect(ruleOf(stylesheet, '.nav-rail')).toMatch(/--rail-fade:\s*6rem/);

      const ground = ruleOf(stylesheet, '.nav-rail::before');
      expect(ground).toMatch(/background-color:\s*var\(--color-bg-rail\)/);
      expect(ground).toMatch(/border-inline-end:\s*1px solid var\(--color-border\)/);
      expect(ground).toMatch(
        /[^-]mask-image:\s*linear-gradient\([^;]*var\(--rail-fade\)[^;]*transparent/,
      );

      // The room of the fade follows the last destination, so the fade lies behind no label.
      expect(ruleOf(stylesheet, '.nav-rail::after')).toMatch(/flex:\s*0 0 var\(--rail-fade\)/);
    });
  });

  describe('the bear of the rail', () => {
    const stylesheet = stylesheetOf(COMPONENT_PATH);
    /** @returns the rules of a window tall enough for the bear */
    const tall = (): string => blockOf(stylesheet, BEAR_WINDOW);

    beforeEach(() => useCatalogue('en'));

    it('carries the bear class on the expanded rail', () => {
      expect(renderRail(false)).toHaveClass('nav-rail--bear');
    });

    it('drops the bear class on the collapsed rail', () => {
      expect(renderRail(true)).not.toHaveClass('nav-rail--bear');
    });

    it('drops the bear class while a mascot figure is on screen', () => {
      render(MascotFigure, { props: { pose: 'all-clear', crop: 'bust', height: 140 } });
      reportBox(screen.getByTestId('mascot-figure'), 108, 140);

      expect(renderRail(false)).not.toHaveClass('nav-rail--bear');
    });

    it('follows the figure as the page hides and shows it again', () => {
      render(MascotFigure, { props: { pose: 'welcome', height: 320, eager: true } });
      const figure = screen.getByTestId('mascot-figure');
      const rail = renderRail(false);
      // A mounted figure without a box is a figure the page hides.
      expect(rail).toHaveClass('nav-rail--bear');

      reportBox(figure, 218, 320);
      flushSync();
      expect(rail).not.toHaveClass('nav-rail--bear');

      // The page narrows below the figure's container query.
      reportBox(figure, 0, 0);
      flushSync();
      expect(rail).toHaveClass('nav-rail--bear');
    });

    it('sets no style attribute on the rail', () => {
      const rail = renderRail(false);

      expect(rail).not.toHaveAttribute('style');
    });

    it('fades over 13rem, and draws the bust of the default marshal there at 0.18', () => {
      expect(ruleOf(tall(), '.nav-rail--bear')).toMatch(/--rail-fade:\s*13rem/);

      const bear = ruleOf(tall(), '.nav-rail--bear::after');
      expect(bear).toMatch(
        /image-set\(\s*url\('\.\.\/assets\/mascot\/mascot-source-bust-1x\.webp'\)\s*1x,/,
      );
      expect(bear).toMatch(/url\('\.\.\/assets\/mascot\/mascot-source-bust-2x\.webp'\)\s*2x/);
      expect(bear).toMatch(/bottom center \/ 100% auto no-repeat/);
      expect(bear).toMatch(/opacity:\s*0\.18\s*;/);
      expect(bear).toMatch(/[^-]mask-image:\s*linear-gradient\([^;]*transparent\)/);
      expect(bear).not.toMatch(/animation|transition/);
    });

    it('draws the bust at 0.12 in the dark theme', () => {
      expect(ruleOf(tall(), ":global([data-theme='dark']) .nav-rail--bear::after")).toMatch(
        /opacity:\s*0\.12\s*;/,
      );
    });

    it('shows only in a window from 680 px height on', () => {
      expect(stylesheet.replace(tall(), '')).not.toContain('nav-rail--bear');
    });

    it('is hidden on the phone with the rail', () => {
      expect(ruleOf(blockOf(stylesheet, '@media (max-width: 767px)'), '.nav-rail')).toMatch(
        /display:\s*none\s*;/,
      );
    });
  });
});
