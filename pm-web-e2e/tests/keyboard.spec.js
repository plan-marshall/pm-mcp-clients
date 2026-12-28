import { test, expect } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { pair, switchScenario } from './helpers/pairing.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SHOT_DIR = path.resolve(__dirname, '../../.plan/temp/playwright-mcp');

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

  for (const { locale, slash, search } of [
    {
      locale: 'en',
      slash: 'Filter the list, or search where there is none',
      search: 'Open the search',
    },
    {
      locale: 'de',
      slash: 'Filtere die Liste oder suche, wo es keine gibt',
      search: 'Öffne die Suche',
    },
  ]) {
    test(`lists / once in the shortcut help and names the search as the app does, in ${locale} (WR2-052)`, async ({
      page,
    }) => {
      await page.setViewportSize({ width: 1440, height: 900 });
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      const dialog = page.getByTestId('shortcut-help-dialog');
      /** The rows of the help whose key is `/`. */
      const slashRows = dialog
        .locator('.shortcut-help__row')
        .filter({ has: page.locator('kbd', { hasText: /^\/$/ }) });

      // A view with a filter of its own, and one without: the key stands once in both.
      for (const address of ['/overview', '/settings']) {
        await page.goto(address);
        await expect(page.locator('html')).toHaveAttribute('lang', locale);
        await expect(page.getByTestId('top-bar')).toBeVisible();
        if (address === '/overview') {
          await expect(page.getByTestId('filter-input')).toBeVisible();
        }
        await page.locator('main#main-content').focus();
        await page.keyboard.press('?');
        await expect(dialog).toBeVisible();

        await expect(slashRows).toHaveCount(1);
        await expect(slashRows).toContainText(slash);
        await expect(dialog).toContainText(search);
        await expect(dialog).not.toContainText(/command palette|Befehlspalette/i);

        await page.keyboard.press('Escape');
        await expect(dialog).toBeHidden();
      }
    });
  }

  test('drives search, go to a lens, create, save and close by keyboard only', async ({ page }) => {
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

    // Trigger create with c from Projects list outside text fields.
    await page.locator('main#main-content').focus();
    await page.keyboard.press('c');
    await expect(page).toHaveURL(/\/projects\/onboard/);

    // Go to Settings (rail item 8) via g then 8, change documents mode by keyboard, and save with Control+Enter.
    await page.locator('main#main-content').focus();
    await page.keyboard.press('g');
    await page.keyboard.press('8');
    await expect(page).toHaveURL(/\/settings/);
    await expect(page.getByTestId('top-bar')).toBeVisible();
    const saveBtn = page.getByTestId('save-documents');
    await expect(saveBtn).toBeDisabled();
    const copyRadio = page.getByTestId('documents-choice').getByRole('radio').first();
    await copyRadio.focus();
    await page.keyboard.press('Space');
    await expect(saveBtn).toBeEnabled();
    await page.keyboard.press('Control+Enter');
    await expect(saveBtn).toBeDisabled();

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
    fs.mkdirSync(SHOT_DIR, { recursive: true });
    for (const width of [1440, 1024, 390]) {
      await page.setViewportSize({ width, height: 900 });
      const wrapper = page.getByTestId('header-machine');
      const chip = wrapper.locator('button.chip');
      await chip.focus();
      await expect(chip).toBeFocused();

      const clipReport = await chip.evaluate((btn) => {
        const bRect = btn.getBoundingClientRect();
        let node = btn.parentElement;
        while (node && node !== document.documentElement) {
          const style = getComputedStyle(node);
          const clipsX = style.overflowX !== 'visible';
          const clipsY = style.overflowY !== 'visible';
          if (clipsX || clipsY) {
            const cRect = node.getBoundingClientRect();
            const padRing = 3.5;
            if (
              (clipsX && (bRect.left - cRect.left < padRing || cRect.right - bRect.right < padRing)) ||
              (clipsY && (bRect.top - cRect.top < padRing || cRect.bottom - bRect.bottom < padRing))
            ) {
              return { clipped: true, tag: node.tagName, cls: node.className };
            }
          }
          node = node.parentElement;
        }
        return { clipped: false, tag: null, cls: null };
      });
      await page.screenshot({ path: path.join(SHOT_DIR, `d7-chip-${width}.png`) });
      expect(clipReport.clipped, `chip focus ring clipped at ${width}px by ${clipReport.tag}.${clipReport.cls}`).toBe(
        false,
      );
    }
  });

  test('keeps Tabs focus ring unclipped inside scrolling strip at 390 px (D8)', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/settings');

    const tablist = page.getByRole('tablist').first();
    await expect(tablist).toBeVisible();
    const overflows = await tablist.evaluate((list) => list.scrollWidth > list.clientWidth);
    expect(overflows, 'tablist should overflow horizontally at 390 px').toBe(true);

    const tabs = tablist.getByRole('tab');
    const count = await tabs.count();
    expect(count).toBeGreaterThan(1);

    for (const index of [0, count - 1]) {
      const tab = tabs.nth(index);
      if (index === 0) {
        await tab.focus();
      } else {
        await tabs.nth(0).focus();
        await page.keyboard.press('End');
      }
      await expect(tab).toBeFocused();

      const measureRoom = async () =>
        tablist.evaluate((list, idx) => {
          const items = list.querySelectorAll('[role="tab"]');
          const active = items[idx];
          if (!active) return null;
          const lRect = list.getBoundingClientRect();
          const tRect = active.getBoundingClientRect();
          return {
            left: tRect.left - lRect.left,
            right: lRect.right - tRect.right,
            top: tRect.top - lRect.top,
            bottom: lRect.bottom - tRect.bottom,
          };
        }, index);
      await expect.poll(async () => (await measureRoom())?.left ?? -1).toBeGreaterThanOrEqual(3.5);
      await expect.poll(async () => (await measureRoom())?.right ?? -1).toBeGreaterThanOrEqual(3.5);
      const room = await measureRoom();
      expect(room).not.toBeNull();
      expect(room.left, `tab ${index} left ring clipped`).toBeGreaterThanOrEqual(3.5);
      expect(room.right, `tab ${index} right ring clipped`).toBeGreaterThanOrEqual(3.5);
      expect(room.top, `tab ${index} top ring clipped`).toBeGreaterThanOrEqual(3.5);
      expect(room.bottom, `tab ${index} bottom ring clipped`).toBeGreaterThanOrEqual(3.5);
    }
  });
});
