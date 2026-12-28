import { test, expect } from '@playwright/test';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { openPairingCode } from './helpers/pairing.js';

/**
 * The onboarding route (UC-ONB-1..10) at desktop and phone width, in light and dark.
 *
 * One route renders the state the runtime reports; the done steps are read-only summaries.
 */

/** The shell's destinations, read from the one list that defines them (`nav.ts`). */
function destinationTestIds() {
  const source = fs.readFileSync(
    fileURLToPath(new URL('../../pm-web-app/src/lib/shell/nav.ts', import.meta.url)),
    'utf8',
  );
  return [...source.matchAll(/testId:\s*'([^']+)'/g)].map((match) => match[1]);
}

async function openOnboarding(page, request, scenario = 'onboarding') {
  const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
    data: { scenario },
  });
  expect(res.ok()).toBeTruthy();

  await page.goto('/');
  await page.evaluate(() => localStorage.clear());
  await page.goto('/pair#code=KXQB-MRTN');
  await expect(page.locator('.app-header__machine')).toContainText('Machine:');
}

test.describe('Onboarding route (UC-ONB-1..10)', () => {
  test.beforeEach(async ({ page, request }) => {
    await openOnboarding(page, request);
    // A machine that is not onboarded opens the onboarding on its own route.
    await expect(page).toHaveURL(/\/onboarding$/);
  });

  test('opens the onboarding at the mode choice on its own route', async ({ page }) => {
    await expect(page.getByTestId('onboarding-view')).toBeVisible();
    await expect(page.locator('.step-bar')).toBeVisible();
    await expect(page.getByRole('button', { name: /Begin with step 1/i })).toBeVisible();
    await expect(page.getByRole('button', { name: /Decide everything for me/i })).toBeVisible();
  });

  test('offers no navigation and marks no step before the machine is onboarded', async ({
    page,
  }) => {
    // The frame carries the brand, the machine, the language and the theme, and nothing else.
    await expect(page.getByTestId('brand-inert')).toBeVisible();
    await expect(page.getByTestId('header-machine')).toBeVisible();
    await expect(page.getByTestId('language-toggle')).toBeVisible();
    await expect(page.getByRole('group', { name: 'Theme' })).toBeVisible();

    // No destination, no way into the pages of the app and no search before onboarding is done.
    const destinations = destinationTestIds();
    expect(destinations.length).toBeGreaterThan(0);
    for (const control of ['brand-home', 'search-trigger', ...destinations]) {
      await expect(page.getByTestId(control)).toHaveCount(0);
    }

    // The mode screen is the onboarding's step 0: the bar marks no step at all.
    await expect(page.locator('.step-bar__item--active')).toHaveCount(0);
  });

  test('walks from the mode choice into the language step', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();

    await expect(page.getByRole('heading', { name: 'Choose your languages' })).toBeVisible();
    await expect(page.getByTestId('language-screen')).toBeVisible();
  });

  test('asks the harness-scan consent and holds on not now', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    // The consent's flow is read in English here: the interface language is chosen explicitly so
    // the recorded language does not turn the very next screen into German.
    await page.locator('input[name="interface-language"][value="en"]').check();
    await page.getByTestId('language-record').click();

    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine?' }),
    ).toBeVisible();
    await expect(page.getByText('claude, opencode, codex, agy')).toBeVisible();

    // A declined required consent stays in the same state.
    await page.getByRole('button', { name: /^Not now$/i }).click();
    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine?' }),
    ).toBeVisible();

    // Accepting it moves on to the harness choice.
    await page.getByRole('button', { name: /^Look for harnesses$/i }).click();
    await expect(
      page.getByRole('heading', { name: 'Choose the harnesses to enrol' }),
    ).toBeVisible();
  });

  test('lists the found harnesses with their tokens and the default', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await page.locator('input[name="interface-language"][value="en"]').check();
    await page.getByTestId('language-record').click();
    await page.getByRole('button', { name: /^Look for harnesses$/i }).click();

    await expect(page.getByTestId('harness-toggle-claude')).toBeChecked();
    await expect(page.getByTestId('harness-toggle-codex')).toBeDisabled();
    await expect(page.getByText('cannot run workers')).toBeVisible();
    await expect(page.getByTestId('harness-check')).toContainText(
      'Check 2 harnesses, Claude Code the default',
    );
  });

  test('opens the automatic run at its one consent', async ({ page }) => {
    await page.getByRole('button', { name: /Decide everything for me/i }).click();

    await expect(page.getByRole('heading', { name: 'Decide everything for me?' })).toBeVisible();
    await expect(page.getByText('This consent is for this run only.')).toBeVisible();
  });

  test('renders at phone width without horizontal overflow', async ({ page }) => {
    await page.setViewportSize({ width: 375, height: 812 });

    await expect(page.getByTestId('onboarding-view')).toBeVisible();
    const overflow = await page.evaluate(() =>
      Math.max(
        document.documentElement.scrollWidth - document.documentElement.clientWidth,
        // The frame's content is its own scroller and clips what leaves it sideways.
        (document.querySelector('#main-content')?.scrollWidth ?? 0) -
          (document.querySelector('#main-content')?.clientWidth ?? 0),
      ),
    );
    expect(overflow).toBeLessThanOrEqual(1);
  });

  test('fits its page and its card into 390 px', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(page.getByTestId('wizard-page-card')).toBeVisible();

    // The page and its card clip what is too wide, so each is measured beside the document.
    for (const box of ['html', '.wizard-page', '[data-testid="wizard-page-card"]']) {
      const overflow = await page
        .locator(box)
        .evaluate((element) => element.scrollWidth - element.clientWidth);
      expect(overflow, box).toBeLessThanOrEqual(1);
    }
  });

  test('renders in the dark theme from the custom properties', async ({ page }) => {
    await page.emulateMedia({ colorScheme: 'dark' });
    await page.reload();
    await expect(page.getByTestId('onboarding-view')).toBeVisible();

    const background = await page.evaluate(() =>
      getComputedStyle(document.documentElement).getPropertyValue('--color-bg-app').trim(),
    );
    // The catalogue's hex spelling is the formatter's; the token's value is what matters here.
    expect(background.toUpperCase()).toBe('#0E1116');
  });

  test('shows the screen after "Use Deutsch for both" in German', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await expect(page.getByTestId('language-screen')).toBeVisible();

    // The machine's proposal is Deutsch for the interface and "same as above" for the models, so
    // the button is the design's "Use Deutsch for both".
    await page.locator('input[name="interface-language"][value="de"]').check();
    await page.locator('input[name="model-language"][value="same"]').check();
    await expect(page.getByTestId('language-record')).toHaveText('Use Deutsch for both');
    await page.getByTestId('language-record').click();

    // The next screen is the harness-scan consent, in the language the step just recorded — no
    // reload, and no frame still in English. The runtime's own sentence in the card is its
    // fixture's, so the check reads the words the app itself supplies: the frame's step bar, the
    // page title and the consent's acts.
    await expect(page.getByRole('button', { name: 'Nicht jetzt' })).toBeVisible();
    await expect(page).toHaveTitle('Maschine für plan-marshall einrichten');
    await expect(page.locator('.step-bar')).toContainText('Sprache');
  });
});

test.describe('The recorded interface language', () => {
  test('a fresh browser opens in German after onboarding recorded Deutsch for both', async ({
    page,
    request,
    browser,
  }) => {
    // Arrange: onboarding records German for the interface and the models.
    await openOnboarding(page, request);
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await page.locator('input[name="interface-language"][value="de"]').check();
    await page.locator('input[name="model-language"][value="de"]').check();
    await page.getByTestId('language-record').click();
    // The consent screen comes up in the language just recorded, as the previous case asserts.
    await expect(
      page.getByRole('heading', { name: 'Auf dieser Maschine nach Harnesses suchen?' }),
    ).toBeVisible();

    // Act: a fresh browser — empty storage — pairs with the same machine.
    const freshContext = await browser.newContext();
    const freshPage = await freshContext.newPage();
    const code = await openPairingCode(request);
    await freshPage.goto('/');
    await freshPage.evaluate(() => localStorage.clear());
    await freshPage.goto(`/#code=${code}`);

    // Assert: it opens in the recorded language, without a reload. The onboarding state is shared
    // with the browser above, so the page may stand on any step; the frame is German either way.
    await expect(freshPage.getByTestId('onboarding-view')).toBeVisible({ timeout: 20000 });
    // The frame carries the brand, and the brand opens nothing before onboarding is done.
    await expect(freshPage.getByTestId('brand-inert')).toBeVisible({ timeout: 20000 });
    await expect(freshPage.getByRole('button', { name: 'Sprache wechseln' })).toBeVisible();
    // The frame's own text is German too, not only the control's accessible name.
    await expect(freshPage.locator('.step-bar')).toContainText('Sprache');
    const stored = await freshPage.evaluate(() => localStorage.getItem('pm_locale'));
    expect(stored).toBeNull();
    await freshContext.close();
  });
});

test.describe('The cut-back onboarding states (D1, D2)', () => {
  test('names how to install each known harness at harness.none, and offers recheck and add only', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request);
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/harness.none`);
    expect(moved.ok()).toBeTruthy();
    await page.reload();

    await expect(page.getByRole('heading', { name: 'No harness found' })).toBeVisible();
    const install = page.getByTestId('harness-none-install');
    await expect(install).toContainText('docs.anthropic.com/en/docs/claude-code/setup');
    await expect(install).toContainText('opencode.ai/docs/');
    await expect(page.getByRole('button', { name: 'Check again' })).toBeVisible();
    await expect(
      page.getByRole('button', { name: 'Add a harness that is not listed' }),
    ).toBeVisible();
    await expect(page.getByRole('button', { name: 'Later' })).toHaveCount(0);
  });

  test('runs a Change from auto.result through the aspect and back to the result', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request);
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/auto.result`);
    expect(moved.ok()).toBeTruthy();
    await page.reload();

    await expect(page.getByTestId('auto-result')).toBeVisible();
    await page.getByTestId('auto-result-change-language').click();

    // The aspect's own later run is what the Change opens.
    await expect(page.getByTestId('language-screen')).toBeVisible();
    await page.getByTestId('language-record').click();

    // Its answer is the automatic run's result again.
    await expect(page.getByTestId('auto-result')).toBeVisible();
  });
});

test.describe('Project onboarding step line and page edges (VA-29)', () => {
  async function openProjectOnboarding(page, request) {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'fully-onboarded' },
    });
    expect(res.ok()).toBeTruthy();

    await page.goto('/');
    await page.evaluate(() => localStorage.clear());
    await page.goto('/pair#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
    await page.goto('/projects/onboarding');
    await expect(page.getByTestId('project-onboarding-view')).toBeVisible();
  }

  test('keeps the step bar inside its column or shows a visible scroll cue, and puts title, bar and card on one left edge at 1440 px', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await openProjectOnboarding(page, request);
    await expect(page.locator('.step-line__item')).toHaveCount(10);

    const reading = await page.evaluate(() => {
      const rect = (selector) => {
        const element = document.querySelector(selector);
        if (element === null) return null;
        const box = element.getBoundingClientRect();
        return { left: box.left, right: box.right, width: box.width };
      };
      const line = document.querySelector('.step-line');
      const items = Array.from(document.querySelectorAll('.step-line__item'));
      const cue = document.querySelector('.step-line__cue');
      const cueStyle = cue === null ? null : getComputedStyle(cue);
      return {
        title: rect('.project-onboarding__title'),
        bar: rect('.step-line'),
        card: rect('.state-card'),
        lastItemRight: Math.max(...items.map((item) => item.getBoundingClientRect().right)),
        lineRight: line === null ? 0 : line.getBoundingClientRect().right,
        lineOverflow: line === null ? 0 : line.scrollWidth - line.clientWidth,
        cueVisible:
          cueStyle !== null &&
          cueStyle.display !== 'none' &&
          cueStyle.visibility !== 'hidden' &&
          cueStyle.visibility !== '',
      };
    });

    // The bar fits its column — every step stays inside the bar's right edge — or shows a cue.
    if (reading.lineOverflow <= 1) {
      expect(reading.lastItemRight).toBeLessThanOrEqual(reading.lineRight + 1);
    } else {
      expect(reading.cueVisible).toBe(true);
    }
    expect(reading.title).not.toBeNull();
    expect(reading.bar).not.toBeNull();
    expect(reading.card).not.toBeNull();
    // Title, step bar and card share one left edge, and the bar stays inside the card's column.
    expect(Math.abs(reading.title.left - reading.bar.left)).toBeLessThanOrEqual(1);
    expect(Math.abs(reading.bar.left - reading.card.left)).toBeLessThanOrEqual(1);
    expect(reading.bar.right).toBeLessThanOrEqual(reading.card.right + 1);
  });
});

test.describe('The Change round trips of the harness and the store (D2)', () => {
  /** Moves the mock to auto.result and reloads, so every case starts at the result. */
  async function openResult(page, request) {
    await openOnboarding(page, request);
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/auto.result`);
    expect(moved.ok()).toBeTruthy();
    await page.reload();
    await expect(page.getByTestId('auto-result')).toBeVisible();
  }

  /** @returns the state the mock runtime reports now */
  async function mockState(request) {
    const read = await request.get(`${MOCK_RUNTIME_URL}/mock/state`);
    expect(read.ok()).toBeTruthy();
    return (await read.json()).state;
  }

  test('runs a harness Change through its consent and set, back to the result', async ({
    page,
    request,
  }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-harness').click();
    // The reconfigure consent's catalogue title needs no fact and is usable, so it is the heading;
    // the summary equals it and is suppressed.
    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine again?' }),
    ).toBeVisible();
    await page.getByRole('button', { name: 'Look for harnesses' }).click();
    await expect(page.getByTestId('harness-choose-screen')).toBeVisible();

    await page.getByTestId('harness-check').click();
    await expect(page.getByTestId('auto-result')).toBeVisible();
  });

  test('returns from a declined harness Change to its reconfigure state', async ({
    page,
    request,
  }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-harness').click();
    await page.getByRole('button', { name: 'Not now' }).click();

    await expect(page.getByTestId('harness-choose-screen')).toBeVisible();
    await expect.poll(() => mockState(request)).toBe('harness.reconfigure');
  });

  test('leaves a harness Change by Back to the settings state the scenario names', async ({
    page,
    request,
  }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-harness').click();
    await page.getByRole('button', { name: 'Look for harnesses' }).click();
    await page.getByRole('button', { name: 'Back to the settings' }).click();

    // Back leaves the onboarding for the settings, as the design states (`machine-settings.adoc:65`);
    // the fallback's "not available" card is not the landing.
    await expect(page).toHaveURL(/\/settings/);
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await expect(page.getByTestId('missing-screen')).toHaveCount(0);
    await expect.poll(() => mockState(request)).toBe('settings.choose');
  });

  test('runs a store Change through its set, back to the result', async ({ page, request }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-store').click();
    await page.getByTestId('store-record').click();

    await expect(page.getByTestId('auto-result')).toBeVisible();
    await expect.poll(() => mockState(request)).toBe('auto.result');
  });

  test('leaves a store Change by Back to the settings state the scenario names', async ({
    page,
    request,
  }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-store').click();
    await page.getByTestId('store-action-back').click();

    await expect(page).toHaveURL(/\/settings/);
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await expect(page.getByTestId('missing-screen')).toHaveCount(0);
    await expect.poll(() => mockState(request)).toBe('settings.choose');
  });
});

test.describe('The one settings view', () => {
  test('replaces the old machine settings address with the setup tab', async ({
    page,
    request,
  }) => {
    // The settings are reachable once the machine is onboarded.
    await openOnboarding(page, request, 'entry-device-lifecycle');

    await page.goto('/settings/machine');

    await expect(page).toHaveURL(/\/settings\?tab=setup$/);
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await expect(page.getByTestId('settings-panel-setup')).toBeVisible();
  });

  test('shows every tab of the one settings view', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    await page.goto('/settings');
    await expect(page.getByTestId('settings-view')).toBeVisible();

    for (const tab of ['Setup', 'Access', 'Credentials', 'Consents', 'Retention']) {
      await page.getByRole('tab', { name: tab }).click();
      await expect(page.getByTestId(`settings-panel-${tab.toLowerCase()}`)).toBeVisible();
      await expect(page).toHaveURL(new RegExp(`tab=${tab.toLowerCase()}$`));
    }
  });

  test('keeps the recorded setup on the setup tab', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    await page.goto('/settings');

    await expect(page.getByTestId('aspect-list')).toBeVisible();
    await expect(page.locator('[data-aspect="language"]')).toBeVisible();
    await expect(page.locator('[data-aspect="defaults"]')).toBeVisible();
  });

  test('withdraws a remembered consent on the consents tab', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    await page.goto('/settings');
    await page.getByRole('tab', { name: 'Consents' }).click();

    await page.getByTestId('withdraw-scan_harnesses').click();
    await expect(page.getByText('Withdrawn: you will be asked again next time.')).toBeVisible();
  });

  test('opens the onboarding at the aspect whose Change was clicked', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    await page.goto('/settings');
    await expect(page.getByTestId('aspect-list')).toBeVisible();

    await page.getByTestId('change-aspect-language').click();

    await expect(page).toHaveURL(/\/onboarding\?step=1$/);
    await expect(page.getByTestId('onboarding-view')).toBeVisible();
  });

  test('returns from the settings to the route it was opened from', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();

    await page.getByRole('link', { name: /Settings/i }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();

    await page.goBack();
    await expect(page).toHaveURL(/\/projects$/);
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
  });
});
