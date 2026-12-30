import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

test.describe('Web Client Entry & Connection (UC-ENT-1)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch mock runtime to the entry scenario (machine not onboarded yet, network listener open)
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'entry' },
    });
    expect(res.ok()).toBeTruthy();

    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
  });

  test('shows the connection status in the header badge after pairing', async ({ page }) => {
    await expect(page.getByTestId('connection-status-banner')).toHaveCount(0);

    const badge = page.getByTestId('header-machine');
    await expect(badge).toBeVisible();
    const description = page.getByTestId('header-machine-connection');
    await expect(description).toHaveAttribute('data-connection-mode', 'loopback');
    await expect(description).toContainText(
      'This browser is on the machine or reaches it through an SSH forward',
    );
    await expect(description).toContainText(/paired device/);
  });

  test('opens the network listener dialog from settings and shows the fingerprint', async ({
    page,
    request,
  }) => {
    // The machine settings are reached once the machine is onboarded.
    await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'entry-device-lifecycle' },
    });
    await page.goto('/settings');
    await expect(page.locator('.settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Access' }).click();

    await page.getByTestId('lan-details-button').click();

    const modal = page.getByTestId('lan-listener-modal');
    await expect(modal).toBeVisible();
    await expect(page.getByTestId('lan-listener-state')).toContainText('Network listener: on');
    await expect(page.getByTestId('lan-fingerprint')).toContainText('4F:1A:9C');
    await expect(page.getByTestId('lan-turn-off-button')).toBeVisible();
  });

  test('keeps the credential act in the credential row on the loopback connection', async ({
    page,
    request,
  }) => {
    await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'entry-device-lifecycle' },
    });
    await page.goto('/settings');
    await page.getByRole('tab', { name: 'Credentials' }).click();
    await expect(page.getByTestId('credentials-section')).toBeVisible();
    await expect(page.getByTestId('credential-entry')).toHaveCount(0);
    // Change belongs to the rows of the aspects (the store, the providers), never to a token's row
    // (WR2-020).
    await expect(page.getByTestId('change-aspect-store')).toBeVisible();
    await expect(page.getByTestId('change-aspect-providers')).toBeVisible();
    await expect(page.locator('.credential-row [data-testid^="change-aspect-"]')).toHaveCount(0);
  });

  test('draws the ring on the token field the page focuses on load', async ({ page, request }) => {
    const switched = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'entry-device-lifecycle' },
    });
    expect(switched.ok()).toBeTruthy();
    // A machine without a stored credential opens the entry itself; the mock's machine has some.
    await page.route('**/api/v1/machine/settings', async (route) => {
      if (route.request().method() !== 'GET') {
        await route.continue();
        return;
      }
      const response = await route.fetch();
      const settings = await response.json();
      await route.fulfill({ response, json: { ...settings, credentials: [] } });
    });

    await page.goto('/settings?tab=credentials');
    const field = page.getByTestId('credential-secret-input');
    // The focus is the entry's own `focus()` call on mount: nothing here clicks or tabs to it.
    await expect(field).toBeFocused();

    const drawn = () =>
      field.evaluate((input) => ({
        focusVisible: input.matches(':focus-visible'),
        ring: getComputedStyle(input).boxShadow,
      }));

    // Focus is never hidden: the field the page focuses itself shows the ring at once, before a
    // key is pressed.
    const onLoad = await drawn();
    expect(onLoad.focusVisible).toBe(true);
    expect(onLoad.ring).not.toBe('none');
    // The ring is the focus token's two shadows, not another rule's.
    expect(onLoad.ring.split('0px 0px 0px').length - 1).toBe(2);
  });

  test('shows the pairing page for an unpaired browser', async ({ page }) => {
    await page.goto('/');
    await page.evaluate(() => localStorage.clear());
    await page.reload();

    await expect(page.locator('h1')).toHaveText('Pair this browser');
    await expect(page.locator('#pairing-code')).toBeVisible();
  });
});
