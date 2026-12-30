import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { pair, startAsAskedBrowser } from './helpers/pairing.js';

test.describe('Routing, History & Frame', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch the mock runtime to the projects scenario
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'projects' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage and pair with the scenario's code
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // The explorer is the landing view when nothing needs the operator
    await page.getByTestId('nav-projects-btn').click();
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
  });

  test('lands on the project explorer with its own path, without the retired workspace', async ({
    page,
  }) => {
    await expect(page).toHaveURL(/\/projects$/);
    // The temporary workspace stub is gone: no tab bar of projects, plans, and system
    await expect(page.locator('.workspace__tabs')).toHaveCount(0);
    await expect(page.locator('.data-table')).toHaveCount(0);
    await expect(page.getByTestId('add-project-btn')).toBeVisible();
  });

  test('writes every view to the address bar and moves with browser history', async ({ page }) => {
    const header = page.locator('.nav-rail');
    await header.getByRole('link', { name: 'Running work' }).click();
    await expect(page).toHaveURL(/\/overview$/);

    await header.getByRole('link', { name: 'Reports' }).click();
    await expect(page).toHaveURL(/\/reports$/);

    // The browser's back returns to the view before, not to `/`
    await page.goBack();
    await expect(page).toHaveURL(/\/overview$/);

    await page.goForward();
    await expect(page).toHaveURL(/\/reports$/);
  });

  test('opens a deep link into the view it names', async ({ page }) => {
    await page.goto('/system');
    await expect(page).toHaveURL(/\/system$/);
    await expect(page.getByTestId('system-view')).toBeVisible();

    await page.goto('/settings/machine');
    await expect(page).toHaveURL(/\/settings\?tab=setup$/);
    await expect(page.getByTestId('settings-view')).toBeVisible();
  });

  test('navigates to the settings and their tabs by their own addresses', async ({ page }) => {
    await page.getByRole('link', { name: 'Settings' }).click();
    await expect(page).toHaveURL(/\/settings\?tab=setup$/);
    await expect(page.locator('.settings-view')).toBeVisible();
    await expect(page.getByTestId('settings-panel-setup')).toBeVisible();

    await page.getByRole('tab', { name: 'Access' }).click();
    await expect(page).toHaveURL(/\/settings\?tab=access$/);
    await expect(page.getByRole('heading', { name: 'Paired devices' })).toBeVisible();
  });

  test('switches the theme between the three choices', async ({ page }) => {
    await page.goto('/settings?tab=browser');
    await page.getByTestId('browser-theme-dark').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');

    await page.getByTestId('browser-theme-light').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  });
});

/**
 * The accessibility baseline of CC-P-07 (Escape and the focus it returns), checked on the running
 * work of the mock's `running-work` scenario: the pause panel of a plan's acts, its chat, and the
 * overflow that holds the frame on a phone.
 */
test.describe('Accessibility baseline: Escape and the focus it returns', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'running-work' },
    });
    expect(res.ok()).toBeTruthy();

    await pair(page, request);
    await page.goto('/overview');
    await expect(page.locator('.overview')).toBeVisible();
  });

  test('the plan’s pause dialog opens from the row menu and closes with Escape', async ({
    page,
  }) => {
    await page.getByTestId('overview-actions-fix-relay').click();
    await page.getByTestId('action-pause').click();
    await expect(page.getByRole('dialog', { name: 'Pause fix-relay?' })).toBeVisible();
    await expect(page.getByTestId('control-dialog-pause')).toBeVisible();

    await page.keyboard.press('Escape');

    await expect(page.getByTestId('control-dialog-pause')).toHaveCount(0);
  });

  test('the row menu’s chat opens the plan’s page with the chat in its side column, which Escape hides', async ({
    page,
  }) => {
    await page.getByTestId('overview-actions-fix-relay').click();
    await page.getByTestId('action-chat').click();

    await expect(page).toHaveURL(/\/plans\/fix-relay\?.*chat=open/);
    const column = page.getByTestId('side-column');
    await expect(column.getByTestId('chat')).toBeVisible();
    await expect(column.getByRole('textbox', { name: 'Your message' })).toBeFocused();

    await page.keyboard.press('Escape');

    await expect(column).toHaveCount(0);
    await expect(page).not.toHaveURL(/chat=open/);
  });

  test.describe('on a phone', () => {
    test.use({ viewport: { width: 390, height: 844 } });

    test('the overflow sheet closes with Escape and returns the focus to its opener', async ({
      page,
    }) => {
      const opener = page.getByTestId('bottom-more');
      await expect(opener).toBeVisible();
      await opener.click();
      await expect(page.getByTestId('dialog')).toBeVisible();

      await page.keyboard.press('Escape');

      await expect(page.getByTestId('dialog')).toHaveCount(0);
      await expect(opener).toBeFocused();
    });
  });
});
