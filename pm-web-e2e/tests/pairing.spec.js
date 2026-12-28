import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser, switchScenario } from './helpers/pairing.js';

/** A desktop with enough free height for the hero. */
const TALL_DESKTOP = { width: 1280, height: 800 };

/** A desktop below the hero's free-height threshold (520 px). */
const SHORT_DESKTOP = { width: 1280, height: 480 };

/** The phone, where the page carries no hero. */
const PHONE = { width: 390, height: 844 };

/** A desktop whose page is too narrow for the hero and a whole card beside each other. */
const MID_DESKTOP = { width: 800, height: 800 };

/** A tablet in portrait, where the page keeps its margins although the hero is hidden. */
const TABLET = { width: 768, height: 1024 };

test.describe('Web Client Pairing Flow', () => {
  test.beforeEach(async ({ page, request }) => {
    // A pairing code is single use, so each test starts from a fresh scenario.
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'web-pairing' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage to ensure clean state
    await page.goto('/');
    await page.evaluate(() => localStorage.clear());
    await page.reload();
  });

  test('asks a new browser once for its theme and its language, and keeps both', async ({ page }) => {
    await page.setViewportSize(PHONE);
    await page.goto('/pair#code=KXQB-MRTN');

    const firstCall = page.getByTestId('first-call-view');
    await expect(firstCall.getByRole('heading', { name: 'Set up this browser' })).toBeFocused();
    await expect(firstCall.getByRole('status')).toContainText('Paired as');
    await expect(page.getByTestId('top-bar')).toHaveCount(0);
    await expect(page.getByTestId('bottom-bar')).toHaveCount(0);

    // A choice shows at once and is not kept yet: a reload asks again.
    await firstCall.getByText('Dark', { exact: true }).click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.reload();
    await expect(firstCall).toBeVisible();

    await firstCall.getByText('Dark', { exact: true }).click();
    await firstCall.getByText('Deutsch', { exact: true }).click();
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
    await firstCall.getByRole('button', { name: 'Speichern' }).click();

    // The new machine goes on to its onboarding, and a reload asks nothing.
    await expect(page.getByTestId('onboarding-view')).toBeVisible();
    await page.reload();
    await expect(page.getByTestId('onboarding-view')).toBeVisible();
    await expect(firstCall).toHaveCount(0);
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
  });

  test('says who it is paired as, in a note, where the browser was asked before', async ({
    page,
    request,
  }) => {
    await switchScenario(request, 'paired-devices');
    await startAsAskedBrowser(page);
    await page.goto('/pair#code=KXQB-MRTN');

    const note = page.locator('.toast');
    await expect(note).toContainText('Paired as');
    await note.getByRole('button', { name: 'Rename' }).click();
    await expect(page).toHaveURL(/\/settings\?tab=access$/);
    await expect(page.getByTestId('devices-table')).toBeVisible();
  });

  test('displays pairing form when not paired, accepts code in any case and with/without dash, and copies the commands', async ({
    page,
    context,
  }) => {
    // A click grants a person's browser the clipboard; the automated one has to be told.
    await context.grantPermissions(['clipboard-read', 'clipboard-write']);
    await page.goto('/');

    await expect(page.locator('h1')).toHaveText('Pair this browser');
    const codeInput = page.locator('#pairing-code');
    await expect(codeInput).toBeVisible();

    const pairBtn = page.getByRole('button', { name: 'Pair this browser' });
    await expect(pairBtn).toBeDisabled();

    // Below 8 chars: button disabled
    await codeInput.fill('kxqb');
    await expect(pairBtn).toBeDisabled();
    await codeInput.fill('KXQB-MR');
    await expect(pairBtn).toBeDisabled();

    // 8 chars in any case with or without dash enables button
    for (const code of ['kxqb-mrtn', 'kxqbmrtn', 'KXQBMRTN', 'KXQB-MRTN']) {
      await codeInput.fill(code);
      await expect(pairBtn).not.toBeDisabled();
    }

    // Each command has a visible Copy beside it.
    const copies = page.getByRole('button', { name: /^Copy pm-operator web / });
    await expect(copies).toHaveCount(2);
    await expect(copies).toHaveText(['Copy', 'Copy']);
    await copies.first().click();
    await expect(page.locator('.cmd-row').first()).toContainText('Copied');
    expect(await page.evaluate(() => navigator.clipboard.readText())).toBe(
      'pm-operator web open --pair',
    );
  });

  test('presents the mark, the wordmark, the code and the QR on the pairing page', async ({
    page,
  }) => {
    await page.setViewportSize(TALL_DESKTOP);
    await page.goto('/pair');

    // Beside the hero the page carries the colour mark at 28 px, beside the visible wordmark.
    const pairView = page.getByTestId('pairing-view');
    const mark = page.getByTestId('pairing-mark-28').getByTestId('brand-mark');
    await expect(mark).toBeVisible();
    await expect(mark).toHaveAttribute('data-size', '28');
    await expect(mark).toHaveAttribute('data-rendering', 'colour');
    await expect(pairView.getByText('plan-marshall')).toBeVisible();

    // The code is entered in CodeField monospace (VD-P-08, --text-2xl).
    const code = page.locator('#pairing-code');
    await expect(code).toBeVisible();
    const codeStyle = await code.evaluate((el) => {
      const style = getComputedStyle(el);
      return { fontSize: style.fontSize, fontFamily: style.fontFamily };
    });
    expect(codeStyle.fontSize).toBe('28px');
    expect(codeStyle.fontFamily.toLowerCase()).toContain('mono');

    // The complete code is also presented as a QR code, drawn locally.
    await code.fill('KXQB-MRTN');
    const qr = page.getByTestId('pairing-qr');
    await expect(qr).toBeVisible();
    expect(await qr.locator('svg rect').count()).toBeGreaterThan(20);
  });

  test('shows the welcome hero beside the card with the 28 px mark at 1280 px', async ({
    page,
  }) => {
    await page.setViewportSize(TALL_DESKTOP);
    await page.goto('/pair');

    const hero = page.getByTestId('pairing-hero').getByTestId('mascot-figure');
    await expect(hero).toBeVisible();
    await expect(hero).toHaveAttribute('data-pose', 'welcome');
    await expect(hero).toHaveAttribute('loading', 'eager');
    await expect(hero).toHaveAttribute('alt', '');
    const box = await hero.boundingBox();
    expect(box?.height).toBeCloseTo(320, 0);

    // The hero stands beside the card, not above or below it.
    const card = await page.getByTestId('pairing-view').boundingBox();
    expect(box?.x).toBeGreaterThanOrEqual((card?.x ?? 0) + (card?.width ?? 0));

    await expect(page.getByTestId('pairing-mark-28').getByTestId('brand-mark')).toBeVisible();
    await expect(page.getByTestId('pairing-mark-64').getByTestId('brand-mark')).toBeHidden();
  });

  for (const [where, viewport] of [
    ['on the phone', PHONE],
    ['below the free-height threshold', SHORT_DESKTOP],
  ]) {
    test(`hides the hero and shows the 64 px mark ${where}`, async ({ page }) => {
      await page.setViewportSize(viewport);
      await page.goto('/pair');

      await expect(page.getByTestId('pairing-view')).toBeVisible();
      await expect(page.getByTestId('pairing-hero')).toBeHidden();
      const large = page.getByTestId('pairing-mark-64').getByTestId('brand-mark');
      await expect(large).toBeVisible();
      await expect(large).toHaveAttribute('data-size', '64');
      await expect(page.getByTestId('pairing-mark-28').getByTestId('brand-mark')).toBeHidden();
    });
  }

  test('hides the hero and keeps the command rows whole on a narrow desktop', async ({
    page,
  }) => {
    await page.setViewportSize(MID_DESKTOP);
    await page.goto('/pair');

    await expect(page.getByTestId('nav-rail')).toHaveCount(0);

    const card = page.getByTestId('pairing-view');
    await expect(card).toBeVisible();
    await expect(page.getByTestId('pairing-hero')).toBeHidden();
    await expect(page.getByTestId('pairing-mark-64').getByTestId('brand-mark')).toBeVisible();

    // Every command row, its copy button included, lies inside the card: nothing is clipped.
    const cardBox = await card.boundingBox();
    const rows = card.locator('.cmd-row');
    await expect(rows).toHaveCount(2);
    for (const row of await rows.all()) {
      const box = await row.boundingBox();
      expect(box?.x).toBeGreaterThanOrEqual(cardBox?.x ?? 0);
      expect((box?.x ?? 0) + (box?.width ?? 0)).toBeLessThanOrEqual(
        (cardBox?.x ?? 0) + (cardBox?.width ?? 0),
      );
      const copy = row.getByRole('button');
      await expect(copy).toBeVisible();
      const copyBox = await copy.boundingBox();
      expect((copyBox?.x ?? 0) + (copyBox?.width ?? 0)).toBeLessThanOrEqual(
        (cardBox?.x ?? 0) + (cardBox?.width ?? 0),
      );
    }
  });

  test('keeps a margin on both sides of the card at 768 px', async ({ page }) => {
    await page.setViewportSize(TABLET);
    await page.goto('/pair');

    const card = page.getByTestId('pairing-view');
    await expect(card).toBeVisible();
    const box = await card.boundingBox();
    expect(box?.x).toBeGreaterThanOrEqual(16);
    expect(TABLET.width - (box?.x ?? 0) - (box?.width ?? 0)).toBeGreaterThanOrEqual(16);
  });

  test('takes the QR code and the refusal away for another code only', async ({ page }) => {
    await page.goto('/pair');
    const input = page.locator('#pairing-code');
    await input.fill('ABCD-EFGH');
    await expect(page.getByTestId('pairing-qr')).toBeVisible();

    await page.getByRole('button', { name: 'Pair this browser' }).click();

    const refusal = page.getByText('A code works once. Get a fresh one in a terminal of the machine.');
    await expect(refusal).toBeVisible();
    await expect(page.getByTestId('pairing-qr')).toHaveCount(0);

    await input.fill('KXQB-MRTN');
    await expect(page.getByTestId('pairing-qr')).toBeVisible();
    await expect(refusal).toHaveCount(0);
  });

  test('enables pair button and pairs successfully with code', async ({ page }) => {
    await startAsAskedBrowser(page);
    await page.goto('/');

    const input = page.locator('#pairing-code');
    await input.fill('KXQB-MRTN');

    const pairBtn = page.getByRole('button', { name: 'Pair this browser' });
    await expect(pairBtn).not.toBeDisabled();

    await pairBtn.click();

    // After pairing against web-pairing scenario, should transition to onboard.mode or the start point
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
  });

  test('automatically pairs when URL contains fragment #code=...', async ({ page }) => {
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');

    // Should automatically pair, strip the fragment, and open the app's route.
    await expect(page).not.toHaveURL(/#code=/);
    await expect(page).toHaveURL(/\/(onboarding|workspace|projects|overview)$/);
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
  });

  test('keeps a paired browser in the app when the same code URL is opened again', async ({
    page,
  }) => {
    // Arrange: pair once, which consumes the single-use code.
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Act: open the very same URL in the already paired browser.
    await page.goto('/#code=KXQB-MRTN');

    // Assert: no re-redemption, no refusal, no revoked page; the fragment is dropped.
    await expect(page).not.toHaveURL(/#code=/);
    await expect(page.locator('.field-error')).toHaveCount(0);
    await expect(page.getByText('This browser is no longer paired')).toHaveCount(0);
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
  });

  test('refuses the consumed code in a second browser with the single-use message under the field', async ({
    page,
    browser,
  }) => {
    // Arrange: the first browser consumes the scenario's code.
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Act: a second browser redeems the same, already consumed code.
    const secondContext = await browser.newContext();
    const secondPage = await secondContext.newPage();
    await secondPage.goto('/#code=KXQB-MRTN');

    // Assert: a single-use explanation under the field, not a revoked pairing.
    await expect(secondPage.locator('.field-error')).toContainText(
      'A code works once. Get a fresh one in a terminal of the machine.',
    );
    await expect(secondPage.locator('#pairing-code')).toHaveAttribute('aria-invalid', 'true');
    await expect(secondPage.getByText('This browser is no longer paired')).toHaveCount(0);

    await secondContext.close();
  });

  test('pairs a second browser with the fresh code the development loop issues', async ({
    page,
    browser,
    request,
  }) => {
    // Arrange: the first browser consumes the scenario's code, then the mock issues the next one.
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    const issued = await request.post(`${MOCK_RUNTIME_URL}/mock/pairing`);
    expect(issued.ok()).toBeTruthy();
    const { code } = await issued.json();
    expect(code).toBeTruthy();
    expect(code).not.toBe('KXQB-MRTN');

    // Act: the second browser pairs with the fresh code.
    const secondContext = await browser.newContext();
    const secondPage = await secondContext.newPage();
    await secondPage.goto('/');
    await startAsAskedBrowser(secondPage);
    await secondPage.goto(`/#code=${code}`);

    // Assert
    await expect(secondPage.locator('.app-header__machine')).toContainText('Machine:');
    await expect(secondPage).not.toHaveURL(/#code=/);

    await secondContext.close();
  });
});
