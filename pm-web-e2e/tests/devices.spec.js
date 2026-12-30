import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { expectNothingRedAtRest, openOverflow } from './helpers/acts.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

test.describe('Paired Devices Flow (UC-ENT-2)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch mock runtime to paired-devices scenario
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'paired-devices' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage and pair with code
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Open Settings view on the tab that carries the paired devices.
    const settingsBtn = page.getByRole('link', { name: /Settings/i });
    await expect(settingsBtn).toBeVisible();
    await settingsBtn.click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Access' }).click();
    await expect(page.getByTestId('settings-panel-access')).toBeVisible();
  });

  test('displays paired devices table with columns and network listener status', async ({
    page,
  }) => {
    await expect(page.getByTestId('paired-devices-section')).toBeVisible();
    await expect(page.locator('.devices-table')).toBeVisible();

    // Verify seeded devices
    await expect(page.getByText('Firefox on mbp-oliver')).toBeVisible();
    await expect(page.getByText('Safari on iPad')).toBeVisible();
    await expect(page.getByText('Chrome on build-box')).toBeVisible();

    // Verify network listener status
    await expect(page.getByTestId('listener-status')).toContainText('Network listener: on.');
  });

  test('draws rename beside a device and revoke in its overflow, nothing red at rest', async ({
    page,
  }) => {
    const row = page.getByTestId('device-row-dev-3');

    await expect(row.getByTestId('action-rename')).toBeVisible();
    await expect(row.getByTestId('action-revoke')).toHaveCount(0);
    await expectNothingRedAtRest(page);

    const menu = await openOverflow(row);
    await expect(menu.getByTestId('action-revoke')).toBeVisible();
  });

  test('renames a device and updates the table', async ({ page }) => {
    const row = page.getByTestId('device-row-dev-2');
    const renameBtn = row.getByTestId('action-rename');
    await expect(renameBtn).toBeVisible();
    await renameBtn.click();

    const input = page.getByTestId('rename-input-dev-2');
    await expect(input).toBeVisible();
    // While the name is edited the row offers the field, Save and Cancel, and no other act.
    await expect(row.getByTestId('action-bar')).toHaveCount(0);
    await input.fill('iPad Oliver');

    const saveBtn = page.getByTestId('save-rename-dev-2');
    await saveBtn.click();

    await expect(page.getByText('iPad Oliver')).toBeVisible();
  });

  test('turns network listener off and shows explanatory notice', async ({ page }) => {
    const listenerOffBtn = page.getByTestId('listener-off-button');
    await expect(listenerOffBtn).toBeVisible();
    await listenerOffBtn.click();

    await expect(page.getByTestId('listener-status')).toContainText('Network listener: off.');
    await expect(page.getByTestId('listener-notice')).toBeVisible();
    await expect(page.getByTestId('listener-off-button')).not.toBeVisible();
  });

  test('revokes another device via the confirmation dialog', async ({ page }) => {
    const row = page.getByTestId('device-row-dev-3');
    await openOverflow(row);
    await row.getByTestId('action-revoke').click();

    // The confirmation names the consequence in the danger colour
    const dialog = page.getByTestId('confirm-dialog');
    await expect(dialog).toBeVisible();
    await expect(dialog).toContainText('Revoke Chrome on build-box?');
    await expect(dialog).toContainText('It is signed out at once');

    const confirmBtn = page.getByTestId('confirm-dialog-confirm');
    await confirmBtn.click();
    await expect(dialog).not.toBeVisible();

    // Verify device removed
    await expect(page.getByTestId('device-row-dev-3')).not.toBeVisible();
  });

  test('revoking this browser opens the pairing page with the reason above its form', async ({
    page,
  }) => {
    // The pairing names the device this browser is; its row is the one that ends the session.
    const deviceId = await page.evaluate(() => localStorage.getItem('pm_device_id'));
    const row = page.getByTestId(`device-row-${deviceId}`);
    await openOverflow(row);
    await row.getByTestId('action-revoke').click();

    const dialog = page.getByTestId('confirm-dialog');
    await expect(dialog).toBeVisible();

    const confirmBtn = page.getByTestId('confirm-dialog-confirm');
    await confirmBtn.click();

    // Revoking this browser clears its secret and lands on the page that says so.
    await expect(page.getByTestId('revoked-reason')).toBeVisible();
    await expect(page.locator('#pairing-code')).toBeVisible();
  });

  test('asks for the typed name before revoking all others', async ({ page }) => {
    const section = page.getByTestId('devices-section-acts');
    await section.getByTestId('action-bar-overflow').click();
    await section.getByTestId('action-revoke_others').click();

    const dialog = page.getByTestId('confirm-dialog');
    await expect(dialog).toBeVisible();
    const confirmBtn = page.getByTestId('confirm-dialog-confirm');
    await expect(confirmBtn).toBeDisabled();

    // Several devices are named and spoken of as several, and the one that stays is named.
    await expect(dialog).toContainText('Safari on iPad');
    await expect(dialog).toContainText('Chrome on build-box');
    await expect(dialog).toContainText('They are signed out at once');
    await expect(dialog).toContainText('stays paired.');
    await expect(confirmBtn).toHaveText(/Revoke \d+ devices/);
    await expect(dialog.getByRole('button', { name: 'Keep them' })).toBeVisible();

    // The dialog names the exact label to type; typing it enables the act.
    const text = await dialog.innerText();
    const name = /Type (.+) to confirm/.exec(text)?.[1];
    expect(name).toBeTruthy();
    await page.getByTestId('confirm-dialog-input').fill(name);
    await expect(confirmBtn).toBeEnabled();
  });

  test('keeps every column of the devices on a phone, inside the table’s own scroll area', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });

    const area = page.getByRole('region', { name: 'Paired devices' });
    await expect(area).toBeVisible();
    for (const column of ['Device', 'Paired', 'Last used', 'Action']) {
      await expect(area.getByRole('columnheader', { name: column, exact: true })).toHaveCount(1);
    }
    // No column is taken out of the layout: the hidden ones were `display: none` before.
    const hidden = await area
      .locator('th, td')
      .evaluateAll(
        (cells) => cells.filter((cell) => getComputedStyle(cell).display === 'none').length,
      );
    expect(hidden).toBe(0);
    // The page itself does not scroll sideways; the table's area does.
    const pageOverflows = await page.evaluate(
      () => document.documentElement.scrollWidth > document.documentElement.clientWidth,
    );
    expect(pageOverflows).toBe(false);
    // The shell clips what is wider than the content, so the document alone would not show it:
    // the content itself is no wider than its place, and the table's area carries the scroll.
    const contentOverflows = await page
      .locator('#main-content')
      .evaluate((main) => main.scrollWidth > main.clientWidth);
    expect(contentOverflows).toBe(false);
    const action = area.getByRole('columnheader', { name: 'Action', exact: true });
    await action.scrollIntoViewIfNeeded();
    await expect(action).toBeInViewport();
  });
});
