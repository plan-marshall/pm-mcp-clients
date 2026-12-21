import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';

/**
 * Keyboard-only workday path and Escape guard (PLAN-2 Deliverable 6, Q7, VA-48/VA-49/VA-50) plus
 * focus-ring clipping checks for TopBar machine chip (PLAN-8 / D7) and Tabs strip at 390 px
 * (PLAN-9 / D8).
 */
test.describe('Keyboard shortcuts, help dialog, skip link and focus rings', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'running-work');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('moves focus to main content via the skip link (VA-50)', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.keyboard.press('Tab');

    const skipLink = page.getByTestId('skip-link');
    await expect(skipLink).toBeFocused();
    await page.keyboard.press('Enter');

    await expect(page.locator('main#main-content')).toBeFocused();
  });

  test('opens shortcut help with ? and closes it with one Escape press (Q7)', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.locator('main#main-content').focus();

    await page.keyboard.press('?');
    const dialog = page.getByTestId('shortcut-help-dialog');
    await expect(dialog).toBeVisible();

    // Move focus to the Close button and verify ONE Escape press closes the dialog (WCAG 1.4.13).
    const closeBtn = page.getByTestId('shortcut-help-close');
    await closeBtn.focus();
    await expect(closeBtn).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
  });

  test('drives search, go to a lens, create and close by keyboard only', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });

    // Open command palette with Control+k and close with Escape.
    await page.keyboard.press('Control+k');
    const palette = page.getByTestId('command-palette');
    await expect(palette).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(palette).toBeHidden();

    // Go to Projects (rail item 3) via g then 3.
    await page.locator('main#main-content').focus();
    await page.keyboard.press('g');
    await page.keyboard.press('3');
    await expect(page).toHaveURL(/\/projects/);

    // Focus filter on / when present.
    await page.keyboard.press('/');
    await expect(page.getByTestId('project-filter-input')).toBeFocused();
    await page.keyboard.press('Escape');

    // Navigate back to What waits via g then 1 and open palette search result (VA-49).
    await page.locator('main#main-content').focus();
    await page.keyboard.press('g');
    await page.keyboard.press('1');
    await expect(page).toHaveURL(/\/\?lens=waits|\/$/);

    await page.keyboard.press('Control+k');
    await page.getByTestId('command-palette-field').fill('relay');
    const firstMatch = page.getByTestId('command-palette-match').first();
    await expect(firstMatch).toBeVisible();
    await page.keyboard.press('Enter');
    await expect(palette).toBeHidden();

    // Focus lands on the opened view heading (h1), not body.
    await expect
      .poll(async () => page.evaluate(() => document.activeElement?.tagName ?? ''))
      .toBe('H1');
  });

  test('keeps the TopBar machine chip focus ring unclipped at 1440, 1024 and 390 px (D7)', async ({
    page,
  }) => {
    for (const width of [1440, 1024, 390]) {
      await page.setViewportSize({ width, height: 900 });
      const wrapper = page.getByTestId('header-machine');
      const chip = wrapper.locator('button.chip');
      await chip.focus();
      await expect(chip).toBeFocused();

      const clipped = await wrapper.evaluate((el) => {
        const style = getComputedStyle(el);
        const btn = el.querySelector('button.chip');
        if (!btn) return true;
        const wRect = el.getBoundingClientRect();
        const bRect = btn.getBoundingClientRect();
        if (style.overflow === 'visible') return false;
        // Ring extends 4 px outside border box (`--focus-ring`).
        return (
          bRect.left - wRect.left < 3.5 ||
          wRect.right - bRect.right < 3.5 ||
          bRect.top - wRect.top < 3.5 ||
          wRect.bottom - bRect.bottom < 3.5
        );
      });
      expect(clipped, `chip focus ring clipped at ${width}px`).toBe(false);
    }
  });

  test('keeps Tabs focus ring unclipped inside scrolling strip at 390 px (D8)', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/settings');

    const tablist = page.getByRole('tablist').first();
    await expect(tablist).toBeVisible();
    const tabs = tablist.getByRole('tab');
    const count = await tabs.count();
    expect(count).toBeGreaterThan(1);

    for (const index of [0, count - 1]) {
      const tab = tabs.nth(index);
      await tab.focus();
      await expect(tab).toBeFocused();

      const room = await tablist.evaluate((list, idx) => {
        const items = list.querySelectorAll('[role="tab"]');
        const active = items[idx];
        if (!active) return null;
        const style = getComputedStyle(list);
        const padTop = Number.parseFloat(style.paddingTop);
        const padBottom = Number.parseFloat(style.paddingBottom);
        const padLeft = Number.parseFloat(style.paddingLeft);
        const padRight = Number.parseFloat(style.paddingRight);
        return { padTop, padBottom, padLeft, padRight };
      }, index);
      expect(room).not.toBeNull();
      expect(room.padTop).toBeGreaterThanOrEqual(4);
      expect(room.padBottom).toBeGreaterThanOrEqual(4);
      expect(room.padLeft).toBeGreaterThanOrEqual(4);
      expect(room.padRight).toBeGreaterThanOrEqual(4);
    }
  });
});
