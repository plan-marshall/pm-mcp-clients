import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { auditViewA11y, formatViolation } from './helpers/a11y.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * The speech role in the roles step and in the machine settings (PM-WF-24; PLAN-36 D3), against
 * the mock runtime: two methods are allowed through their consents, the settings name them, and a
 * withdrawn consent takes its method out of the line without a reload.
 */

const WIDTHS = [
  { name: 'desktop', width: 1440, height: 900 },
  { name: 'phone', width: 390, height: 844 },
];

/**
 * Audits the part of the page a selector names at both widths, and leaves the desktop width set.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {string} view the name the report gives the view
 * @param {string} include the selector the audit stays inside
 */
async function expectNoA11yFindings(page, view, include) {
  for (const size of [...WIDTHS].reverse()) {
    await page.setViewportSize({ width: size.width, height: size.height });
    await expect(page.locator(include).first()).toBeVisible();
    const { failing, violations } = await auditViewA11y(page, { include });
    const label = `${view} (${size.name})`;
    expect(
      violations.map((violation) => formatViolation(label, violation)),
      `axe findings of ${label}`,
    ).toEqual([]);
    expect(failing).toEqual([]);
  }
}

test.describe('The speech role (PM-WF-24)', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'fully-onboarded' },
    });
    expect(res.ok()).toBeTruthy();
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/pair#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/roles.review@later`);
    expect(moved.ok()).toBeTruthy();
  });

  // WR2-347: one line above the dictation and one above the acts. This state lists no role above
  // the dictation and the mock has no state for the setup's summary, so the rule that a list ending
  // right above one of the two draws no line of its own is held by the unit test of the onboarding
  // view; this test guards the two lines themselves.
  test('draws one line above the dictation and one above the acts', async ({ page }) => {
    await page.goto('/onboarding');
    await expect(page.getByTestId('roles-screen')).toBeVisible();
    await expect(page.getByTestId('speech-line')).toBeVisible();
    const rules = await page.getByTestId('roles-screen').evaluate((screen) => ({
      dictation: getComputedStyle(screen.querySelector('[data-testid="speech-line"]'))
        .borderTopWidth,
      foot: getComputedStyle(screen.querySelector('[data-testid="wizard-page-footer"]'))
        .borderTopWidth,
    }));
    expect(rules).toEqual({ dictation: '1px', foot: '1px' });
  });

  test('allows two methods, shows them in the settings, and follows a withdrawn consent', async ({
    page,
  }) => {
    await page.goto('/onboarding');
    await expect(page.getByTestId('roles-screen')).toBeVisible();
    await expect(page.getByTestId('speech-line-status')).toHaveText('no method allowed');
    await expectNoA11yFindings(page, 'the line of the speech role', '[data-testid="speech-line"]');

    // The choice of methods: the browser's recognition and a local model with its model file.
    await page.getByTestId('speech-choose').click();
    await expect(page.getByTestId('speech-screen')).toBeVisible();
    await page.getByTestId('speech-method-browser-check').check();
    await page.getByTestId('speech-method-local-check').check();
    await page.getByTestId('speech-model-file').fill('~/models/ggml-small.bin');
    await expectNoA11yFindings(
      page,
      'the methods of the speech role',
      '[data-testid="speech-screen"]',
    );
    await page.getByRole('button', { name: 'Allow 2 methods' }).click();

    // One consent per chosen method, in turn, each with its own answer.
    const consent = page.getByTestId('consent-box');
    await expect(consent).toContainText("The browser's recognition");
    await expectNoA11yFindings(page, 'a speech consent', '[data-testid="consent-box"]');
    await consent.locator('button.btn--primary').click();
    await expect(consent).toContainText('the program whisper-cli of a local speech model');
    await consent.getByTestId('consent-remember').check();
    await consent.locator('button.btn--primary').click();

    // The check ran and the methods are recorded: the overview names them.
    await expect(page.getByTestId('speech-line-status')).toHaveText('browser, local model');
    await expect(page.getByTestId('speech-check-local')).toContainText('whisper.cpp small found');
    await expectNoA11yFindings(page, 'the line with two methods', '[data-testid="speech-line"]');

    // The machine settings name them under the roles step.
    await page.goto('/settings');
    const line = page.getByTestId('settings-speech-line');
    await expect(line).toHaveText('Dictation · the speech role: browser, local model');
    await expectNoA11yFindings(page, 'the settings line', '[data-aspect="roles"]');

    // A withdrawn speech consent takes its method out of the line, without a reload.
    await page.getByRole('tab', { name: 'Consents' }).click();
    await page.getByTestId('withdraw-transcribe_browser').click();
    // The question in place: withdrawing is its second act.
    await page.getByTestId('withdraw-confirm-transcribe_browser').click();
    await expect(page.getByText('Withdrawn: you will be asked again next time.')).toBeVisible();
    await page.getByRole('tab', { name: 'Setup' }).click();
    await expect(line).toHaveText('Dictation · the speech role: local model');
  });

  test('returns to the methods with the reason when the check of a local model fails', async ({
    page,
  }) => {
    await page.goto('/onboarding');
    await page.getByTestId('speech-choose').click();
    await page.getByTestId('speech-method-local-check').check();
    await page.getByTestId('speech-model-file').fill('~/models/ggml-broken.bin');
    await page.getByRole('button', { name: 'Allow 1 method' }).click();
    const consent = page.getByTestId('consent-box');
    await consent.getByTestId('consent-remember').check();
    await consent.locator('button.btn--primary').click();

    // The check did not pass: the methods stand again with the reason, the tried one still chosen,
    // and none is allowed.
    await expect(page.getByTestId('speech-local-status')).toHaveText(
      '✗ the model did not understand the sample',
    );
    await expect(page.getByTestId('speech-method-local-check')).toBeChecked();
    await expectNoA11yFindings(page, 'a failed check', '[data-testid="speech-screen"]');
    await page.getByTestId('speech-back').click();
    await expect(page.getByTestId('speech-line-status')).toHaveText('no method allowed');
  });
});
