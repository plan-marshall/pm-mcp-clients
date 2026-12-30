import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';

/**
 * Leaving the machine settings with a change that is not saved (WR2-022): the app's own route
 * changes ask first, in a real browser.
 */
test.describe('Unsaved changes of the machine settings (WR2-022)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'entry-device-lifecycle');
    await pair(page, request);
    // An entry of the app's own to go back to, then the settings on the tab of the retention.
    await page
      .locator('.nav-rail')
      .getByRole('link', { name: /Reports/i })
      .click();
    await expect(page).toHaveURL(/\/reports/);
    await page
      .locator('.nav-rail')
      .getByRole('link', { name: /Settings/i })
      .click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Retention' }).click();
    await expect(page.getByTestId('settings-panel-retention')).toBeVisible();
    await expect(page).toHaveURL(/tab=retention$/);

    await page.getByTestId('cleanup-days').fill('45');
    await expect(page.getByTestId('cleanup-changed-plans')).toBeVisible();
  });

  test('asks before a destination of the rail is opened, keeps the form with Stay and leaves with Leave', async ({
    page,
  }) => {
    const reports = page.locator('.nav-rail').getByRole('link', { name: /Reports/i });

    await reports.click();

    const question = page.getByTestId('unsaved-changes-dialog');
    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    await expect(page).toHaveURL(/tab=retention$/);

    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/tab=retention$/);
    await expect(page.getByTestId('cleanup-days')).toHaveValue('45');
    await expect(page.getByTestId('cleanup-changed-plans')).toBeVisible();

    await reports.click();
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/\/reports/);
    await expect(page.getByTestId('settings-view')).toHaveCount(0);
  });
});
