import { describe, it, expect, beforeEach, vi } from 'vitest';
import path from 'node:path';
import { tick } from 'svelte';
import { render, fireEvent } from '@testing-library/svelte';
import BottomBar from './BottomBar.svelte';
import * as runtime from '../stores/runtime';
import { runtimeStore } from '../stores/runtime';
import { attentionStore } from '../stores/attention';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { ruleOf, stylesheetOf } from '../test/stylesheet';
import type { AppRoute } from '../routes';

/**
 * The phone's bottom bar (navigation.adoc, The Phone): What waits · Running work · Decisions · More.
 * A destination of the bar carries the selection on its own route; a route whose destination lives
 * in the More sheet marks More, so a phone never shows four unselected items.
 */

/** @param route the route the store shows */
function openRoute(route: AppRoute): void {
  runtimeStore.update((state) => ({
    ...state,
    isPaired: true,
    isOnboarded: true,
    isInitialized: true,
    isRevoked: false,
    isListenerClosed: false,
    currentRoute: route,
  }));
}

/**
 * @param locale the language of the catalogue
 * @returns the bar, rendered against that catalogue
 */
function renderBar(locale: 'de' | 'en' = 'en') {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
  return render(BottomBar);
}

describe('BottomBar component', () => {
  beforeEach(() => {
    runtimeStore.update((state) => ({
      ...state,
      openDecisionsCount: 0,
      unreadReportsCount: 0,
    }));
    attentionStore.update((state) => ({ ...state, total: 0 }));
  });

  it('renders the bar items: What waits, Running work, Decisions, and More', () => {
    openRoute('overview');

    const { getByTestId } = renderBar();

    expect(getByTestId('bottom-needs')).toBeInTheDocument();
    expect(getByTestId('bottom-running')).toBeInTheDocument();
    expect(getByTestId('bottom-decisions')).toBeInTheDocument();
    expect(getByTestId('bottom-more')).toBeInTheDocument();
  });

  it('keeps the destination of its own route selected', () => {
    openRoute('inbox');

    const { getByTestId } = renderBar();

    expect(getByTestId('bottom-needs')).toHaveAttribute('aria-current', 'page');
    expect(getByTestId('bottom-more')).not.toHaveAttribute('aria-current');
  });

  it('marks More for a route whose destination the sheet holds', () => {
    openRoute('reports');

    const { getByTestId } = renderBar();

    expect(getByTestId('bottom-more')).toHaveAttribute('aria-current', 'page');
    expect(getByTestId('bottom-more')).toHaveClass('bottom-bar__item--active');
    expect(getByTestId('bottom-needs')).not.toHaveAttribute('aria-current');
  });

  it('carries the unread reports on More, where the reports are', () => {
    openRoute('reports');
    runtimeStore.update((state) => ({ ...state, unreadReportsCount: 5 }));

    const { getByTestId } = renderBar();

    expect(getByTestId('bottom-more-count')).toHaveTextContent('5');
  });

  it('shows neither theme nor language in the More sheet', async () => {
    openRoute('overview');
    const { getByTestId, queryByTestId } = renderBar();

    await fireEvent.click(getByTestId('bottom-more'));

    expect(queryByTestId('sheet-group-frame')).toBeNull();
    expect(queryByTestId('sheet-theme-light')).toBeNull();
    expect(getByTestId('sheet-reports')).toBeInTheDocument();
  });

  // WR2-053: the sheet carries the rail's list, its counts included, and a close a person can see.
  it.each([
    ['en', 'Close'],
    ['de', 'Schließen'],
  ] as const)(
    'carries the counts of the rail and a visible close in the sheet (%s)',
    async (locale, close) => {
      openRoute('overview');
      attentionStore.update((state) => ({ ...state, total: 18 }));
      runtimeStore.update((state) => ({ ...state, openDecisionsCount: 3, unreadReportsCount: 5 }));
      const { getByTestId, getByRole, queryByTestId, queryByRole } = renderBar(locale);

      getByTestId('bottom-more').focus();
      await fireEvent.click(getByTestId('bottom-more'));

      expect(getByTestId('sheet-needs-count')).toHaveTextContent('! 18');
      expect(getByTestId('sheet-decisions-count')).toHaveTextContent('3');
      expect(getByTestId('sheet-reports-count')).toHaveTextContent('5');
      expect(queryByTestId('sheet-running-count')).toBeNull();

      const button = getByRole('button', { name: close });
      expect(button).toHaveTextContent(close);
      await fireEvent.click(button);
      expect(queryByRole('dialog')).toBeNull();
      expect(document.activeElement).toBe(getByTestId('bottom-more'));
    },
  );

  it('closes the More sheet when the page changes, and More opens it again', async () => {
    openRoute('overview');
    const { getByTestId, queryByRole } = renderBar();
    await fireEvent.click(getByTestId('bottom-more'));
    expect(queryByRole('dialog')).toBeInTheDocument();

    runtimeStore.update((state) => ({ ...state, currentRoute: 'reports' }));
    await tick();

    expect(getByTestId('bottom-more')).toHaveAttribute('aria-expanded', 'false');
    expect(queryByRole('dialog')).toBeNull();

    await fireEvent.click(getByTestId('bottom-more'));
    expect(queryByRole('dialog')).toBeInTheDocument();
  });

  it('keeps the More sheet closed after a break of the runtime', async () => {
    openRoute('overview');
    const { getByTestId, queryByRole } = renderBar();
    await fireEvent.click(getByTestId('bottom-more'));
    expect(queryByRole('dialog')).toBeInTheDocument();

    runtimeStore.update((state) => ({ ...state, isOffline: true }));
    await tick();
    runtimeStore.update((state) => ({ ...state, isOffline: false }));
    await tick();

    expect(getByTestId('bottom-more')).toHaveAttribute('aria-expanded', 'false');
    expect(queryByRole('dialog')).toBeNull();
  });

  it('calls openAttention when What waits is clicked', async () => {
    openRoute('overview');
    const attentionSpy = vi.spyOn(runtime, 'openAttention').mockImplementation(() => {});

    const { getByTestId } = renderBar();
    await fireEvent.click(getByTestId('bottom-needs'));

    expect(attentionSpy).toHaveBeenCalled();
  });

  it('calls openRunningWork when Running work is clicked', async () => {
    openRoute('inbox');
    const runningWorkSpy = vi.spyOn(runtime, 'openRunningWork').mockResolvedValue(undefined);

    const { getByTestId } = renderBar();
    await fireEvent.click(getByTestId('bottom-running'));

    expect(runningWorkSpy).toHaveBeenCalled();
  });

  it('renders CountBadge with attention tone for What waits and neutral for Decisions and More', () => {
    openRoute('overview');
    attentionStore.update((state) => ({ ...state, total: 18 }));
    runtimeStore.update((state) => ({
      ...state,
      openDecisionsCount: 3,
      unreadReportsCount: 5,
    }));

    const { getByTestId } = renderBar();

    const needsBadge = getByTestId('bottom-needs-count').querySelector(
      '[data-testid="count-badge"]',
    );
    expect(needsBadge).toHaveClass('count-badge--attention');
    expect(needsBadge).toHaveTextContent('! 18');

    const decisionsBadge = getByTestId('bottom-decisions-count').querySelector(
      '[data-testid="count-badge"]',
    );
    expect(decisionsBadge).toHaveClass('count-badge--neutral');
    expect(decisionsBadge).toHaveTextContent('3');

    const moreBadge = getByTestId('bottom-more-count').querySelector('[data-testid="count-badge"]');
    expect(moreBadge).toHaveClass('count-badge--neutral');
    expect(moreBadge).toHaveTextContent('5');
  });

  it('allows bottom bar labels to wrap without ellipsis, nowrap or hyphenation', () => {
    openRoute('overview');
    const { getByTestId } = renderBar();
    expect(getByTestId('bottom-decisions').querySelector('.bottom-bar__label')).not.toBeNull();
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'BottomBar.svelte'));
    const labelRule = ruleOf(stylesheet, '.bottom-bar__label');

    expect(labelRule).not.toMatch(/text-overflow:\s*ellipsis/);
    expect(labelRule).not.toMatch(/white-space:\s*nowrap/);
    expect(labelRule).toMatch(/hyphens:\s*none\s*;/);
    expect(labelRule).toMatch(/overflow-wrap:\s*normal\s*;/);
  });

  it('renders bar and sheet destinations as links while keeping More as a button', async () => {
    openRoute('decisions');
    const { getByTestId } = renderBar();

    expect(getByTestId('bottom-needs').tagName).toBe('A');
    expect(getByTestId('bottom-needs')).toHaveAttribute('href', '/?lens=waits');
    expect(getByTestId('bottom-running').tagName).toBe('A');
    expect(getByTestId('bottom-running')).toHaveAttribute('href', '/overview');
    expect(getByTestId('bottom-decisions').tagName).toBe('A');
    expect(getByTestId('bottom-decisions')).toHaveAttribute('href', '/decisions');
    expect(getByTestId('bottom-decisions')).toHaveAttribute('aria-current', 'page');

    const more = getByTestId('bottom-more');
    expect(more.tagName).toBe('BUTTON');
    expect(more).toHaveAttribute('aria-expanded', 'false');

    await fireEvent.click(more);
    expect(more).toHaveAttribute('aria-expanded', 'true');
    expect(getByTestId('sheet-reports').tagName).toBe('A');
    expect(getByTestId('sheet-reports')).toHaveAttribute('href', '/reports');
    expect(getByTestId('sheet-decisions')).toHaveAttribute('aria-current', 'page');
  });

  it('prevents default only on unmodified clicks in bar and More sheet', async () => {
    openRoute('overview');
    const navSpy = vi.spyOn(runtime, 'navigateTo').mockImplementation(() => {});
    const { getByTestId } = renderBar();

    const barLink = getByTestId('bottom-decisions');
    const modified = new MouseEvent('click', { bubbles: true, cancelable: true, ctrlKey: true });
    barLink.dispatchEvent(modified);
    expect(modified.defaultPrevented).toBe(false);
    expect(navSpy).not.toHaveBeenCalled();

    const plain = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    barLink.dispatchEvent(plain);
    expect(plain.defaultPrevented).toBe(true);
    expect(navSpy).toHaveBeenCalledWith('decisions');

    navSpy.mockClear();
    await fireEvent.click(getByTestId('bottom-more'));
    const sheetLink = getByTestId('sheet-reports');
    const sheetModified = new MouseEvent('click', {
      bubbles: true,
      cancelable: true,
      metaKey: true,
    });
    sheetLink.dispatchEvent(sheetModified);
    expect(sheetModified.defaultPrevented).toBe(false);
    expect(navSpy).not.toHaveBeenCalled();

    const sheetPlain = new MouseEvent('click', { bubbles: true, cancelable: true, button: 0 });
    sheetLink.dispatchEvent(sheetPlain);
    expect(sheetPlain.defaultPrevented).toBe(true);
    expect(navSpy).toHaveBeenCalledWith('reports');
  });
});
