import { test, expect } from '@playwright/test';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { openPairingCode, startAsAskedBrowser } from './helpers/pairing.js';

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
  await startAsAskedBrowser(page);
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
    // The top bar carries the brand and the machine, and nothing else: there is no rail yet.
    const topBar = page.getByTestId('top-bar');
    await expect(topBar.getByTestId('brand-inert')).toHaveText('plan-marshall');
    await expect(topBar.getByTestId('header-machine')).toBeVisible();
    await expect(page.getByTestId('nav-rail')).toHaveCount(0);
    await expect(page.getByTestId('breadcrumb')).toHaveCount(0);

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

    await expect(
      page.getByRole('heading', { name: 'Choose the language of the models' }),
    ).toBeVisible();
    await expect(page.getByTestId('language-screen')).toBeVisible();
  });

  test('asks the harness-scan consent and holds on not now', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await page.getByTestId('language-terminal-other').click();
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
    await expect(page.getByTestId('consent-box').getByText('Nothing was done.')).toBeVisible();

    // Accepting it moves on to the harness choice.
    await page.getByRole('button', { name: /^Look for harnesses$/i }).click();
    await expect(
      page.getByRole('heading', { name: 'Choose the harnesses to enrol' }),
    ).toBeVisible();
  });

  test('lists the found harnesses with their tokens and the default', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await page.getByTestId('language-terminal-other').click();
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

  test('stays in the language of this browser after "Use Deutsch"', async ({ page }) => {
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await expect(page.getByTestId('language-screen')).toBeVisible();

    // Deutsch for the terminal, opened through "Choose another", and "the same as plan-marshall"
    // for the models: the button is the design's "Use Deutsch".
    await page.getByTestId('language-terminal-other').click();
    await page.locator('input[name="interface-language"][value="de"]').check();
    await page.locator('input[name="model-language"][value="same"]').check();
    await expect(page.getByTestId('language-record')).toHaveText('Use Deutsch');
    await page.getByTestId('language-record').click();

    // The next screen is the harness-scan consent, in the language this browser keeps: what the
    // step recorded is the language of the terminal client and of the runtime's own texts.
    await expect(page.getByRole('button', { name: 'Not now' })).toBeVisible();
    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
    await expect(page.locator('.step-bar')).toContainText('Language');
  });
});

test.describe('The language of a fresh browser', () => {
  test('a fresh browser is asked for its own language, whatever onboarding recorded', async ({
    page,
    request,
    browser,
  }) => {
    // Arrange: onboarding records German for the interface and the models.
    await openOnboarding(page, request);
    await page.getByRole('button', { name: /Begin with step 1/i }).click();
    await page.getByTestId('language-terminal-other').click();
    await page.locator('input[name="interface-language"][value="de"]').check();
    await page.locator('input[name="model-language"][value="de"]').check();
    await page.getByTestId('language-record').click();
    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine?' }),
    ).toBeVisible();

    // Act: a fresh browser — empty storage — pairs with the same machine.
    const freshContext = await browser.newContext();
    const freshPage = await freshContext.newPage();
    const code = await openPairingCode(request);
    await freshPage.goto('/');
    await freshPage.evaluate(() => localStorage.clear());
    await freshPage.goto(`/#code=${code}`);

    // Assert: the language onboarding recorded is the machine's; the browser is asked for its own.
    await expect(freshPage.getByTestId('first-call-view')).toBeVisible({ timeout: 20000 });
    await expect(freshPage.locator('html')).toHaveAttribute('lang', 'en');
    expect(await freshPage.evaluate(() => localStorage.getItem('pm_locale'))).toBeNull();

    // The choice opens the onboarding in that language; its brand opens nothing before it is done.
    const languages = freshPage.getByTestId('first-language-choice');
    await languages.getByRole('radio', { name: 'Deutsch' }).check();
    await freshPage.getByRole('button', { name: 'Speichern' }).click();
    await expect(freshPage.getByTestId('onboarding-view')).toBeVisible();
    await expect(freshPage.getByTestId('brand-inert')).toBeVisible();
    await expect(freshPage.locator('.step-bar')).toContainText('Sprache');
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

  test('records the language of a Change of the result on a page that was loaded again', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request);
    // The result is reached by the client's own steps: a jump of the mock would seed it anew.
    await page.getByRole('button', { name: /Decide everything for me/i }).click();
    await page.getByTestId('consent-accept').click();
    // The mock announces no end of the run: the page reads the result once the mock stands in it.
    await expect
      .poll(async () => (await (await request.get(`${MOCK_RUNTIME_URL}/mock/state`)).json()).state)
      .toBe('auto.result');
    await page.reload();
    await expect(page.getByTestId('auto-result')).toBeVisible();
    await page.getByTestId('auto-result-change-language').click();
    await expect(page.getByTestId('language-screen')).toBeVisible();

    // The machine is not set up before the result is accepted, and the page forgets that it
    // opened the Change: the state alone says that the aspect runs again.
    await page.reload();
    await expect(page.getByTestId('language-screen')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Back to the settings' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Change the languages again' })).toBeVisible();
    await page.getByTestId('language-terminal-other').click();
    const german = page.locator('input[name="interface-language"][value="de"]');
    await expect(german).not.toBeChecked();
    await german.check();
    await page.getByTestId('language-record').click();

    // The Change returns to the result, and the settings name the language it recorded.
    await expect(page.getByTestId('auto-result')).toBeVisible();
    await page.getByRole('button', { name: 'Finish' }).click();
    await expect(page.getByTestId('nav-rail')).toBeVisible();
    await page.goto('/settings');
    await expect(
      page.getByTestId('aspect-list').locator('[data-aspect="language"] .aspect-row__summary'),
    ).toContainText('Deutsch');
  });
});

test.describe('Project onboarding step line and page edges (VA-29)', () => {
  async function openProjectOnboarding(page, request) {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'fully-onboarded' },
    });
    expect(res.ok()).toBeTruthy();

    await page.goto('/');
    await startAsAskedBrowser(page);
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
    // The title of the later run's consent needs no fact and is usable, so it is the heading;
    // the summary equals it and is suppressed.
    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine again?' }),
    ).toBeVisible();
    await page.getByRole('button', { name: 'Look for harnesses' }).click();
    await expect(page.getByTestId('harness-choose-screen')).toBeVisible();

    await page.getByTestId('harness-check').click();
    await expect(page.getByTestId('auto-result')).toBeVisible();
  });

  test('stays at the declined harness consent of a later run, as the catalogue keeps the scope', async ({
    page,
    request,
  }) => {
    await openResult(page, request);

    await page.getByTestId('auto-result-change-harness').click();
    const declined = page.waitForResponse(
      (res) => res.url().includes('/api/v1/onboarding/step') && res.request().method() === 'POST',
    );
    await page.getByRole('button', { name: 'Not now' }).click();
    expect((await declined).ok()).toBeTruthy();

    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine again?' }),
    ).toBeVisible();
    await expect(page.getByTestId('harness-choose-screen')).toHaveCount(0);
    await expect(page.getByTestId('onboarding-refusal')).toHaveCount(0);
    // The mock keys the later run's consent with a mark and serves it as `harness.consent`.
    await expect.poll(() => mockState(request)).toBe('harness.consent@later');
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
    // The later run shows the stores: its way back stands in the row of the act.
    await page.getByRole('button', { name: 'Back to the settings' }).click();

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
    // The question in place: withdrawing is its second act.
    await page.getByTestId('withdraw-confirm-scan_harnesses').click();
    await expect(page.getByText('Withdrawn: you will be asked again next time.')).toBeVisible();
  });

  test('opens the onboarding at the aspect whose Change was clicked', async ({ page, request }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    // The paired devices' state offers neither the aspect's link nor a way to the settings' own
    // state; the Change starts where the settings stand, which offers `reconfigure:language`.
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/settings.choose`);
    expect(moved.ok()).toBeTruthy();
    await page.goto('/settings');
    await expect(page.getByTestId('aspect-list')).toBeVisible();

    await page.getByTestId('change-aspect-language').click();

    // The address names no step: the later run is the runtime's state, so a reload shows it again.
    await expect(page).toHaveURL(/\/onboarding$/);
    await expect(page.getByTestId('onboarding-view')).toBeVisible();
    // The bar of a later run holds that aspect alone, marked, and is named after the settings.
    const steps = page
      .getByRole('navigation', { name: 'Settings: Language' })
      .getByRole('listitem');
    await expect(steps).toHaveCount(1);
    await expect(steps).toHaveText(/Language/);
    await expect(steps).toHaveAttribute('aria-current', 'step');
    // The screen is the aspect's own, with the way back to the settings beside its act.
    await expect(page.getByTestId('language-screen')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Back to the settings' })).toBeVisible();
  });

  test('walks a later run of the harnesses in the states of the first run (PLAN-UI3-27)', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/settings.choose`);
    expect(moved.ok()).toBeTruthy();
    await page.goto('/settings');
    await expect(page.getByTestId('aspect-list')).toBeVisible();

    await page.getByTestId('change-aspect-harness').click();

    // The consent of the scan is the state of the first run, under the title of a later one.
    await expect(
      page.getByRole('heading', { name: 'Look for harnesses on this machine again?' }),
    ).toBeVisible();
    await expect(page.getByRole('button', { name: 'Back to the settings' })).toBeVisible();
    await page.getByRole('button', { name: 'Look for harnesses' }).click();

    // The choice starts from what is enrolled: a harness found since is offered, not taken.
    await expect(page.getByTestId('harness-choose-screen')).toBeVisible();
    await expect(page.getByTestId('harness-toggle-claude')).toBeChecked();
    await expect(page.getByTestId('harness-toggle-opencode')).toBeChecked();
    await expect(page.getByTestId('harness-toggle-codex')).not.toBeChecked();
    await expect(page.getByTestId('harness-new-codex')).toHaveText('new since the last run');
    // A role runs on the default: the role locks it first, and says so.
    await expect(page.getByTestId('harness-locked-claude')).toContainText(
      'used by 1 role; reassign them first:',
    );

    await page.getByTestId('harness-check').click();

    // Its act returns to the settings, and the runtime stands in their own state.
    await expect(page).toHaveURL(/\/settings/);
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await expect
      .poll(async () => (await (await request.get(`${MOCK_RUNTIME_URL}/mock/state`)).json()).state)
      .toBe('settings.choose');
  });

  test('opens the roles from Reassign them, not the settings on the way (PLAN-UI3-40)', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/settings.choose`);
    expect(moved.ok()).toBeTruthy();
    await page.goto('/settings');
    await page.getByTestId('change-aspect-harness').click();
    await page.getByRole('button', { name: 'Look for harnesses' }).click();

    await page.getByTestId('harness-reassign-claude').click();

    await expect(page.getByTestId('roles-screen')).toBeVisible();
    await expect(page).toHaveURL(/\/onboarding$/);
    await expect
      .poll(async () => (await (await request.get(`${MOCK_RUNTIME_URL}/mock/state`)).json()).state)
      .toBe('roles.review@later');
  });

  test('takes a provider out in a later run, and the settings no longer name it (PLAN-UI3-27)', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request, 'entry-device-lifecycle');
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/settings.choose`);
    expect(moved.ok()).toBeTruthy();
    // The providers stand with the credentials, and the later run returns to that tab.
    await page.goto('/settings?tab=credentials');
    await expect(page.locator('[data-aspect="providers"]')).toContainText('GitHub');

    await page.getByTestId('change-aspect-providers').click();
    await expect(page.getByTestId('provider-toggle-github')).toBeChecked();
    await page.getByTestId('provider-toggle-sonar').check();
    await page.getByTestId('provider-toggle-github').uncheck();
    await page.getByTestId('providers-record').click();

    await expect(page).toHaveURL(/\/settings\?tab=credentials$/);
    const providers = page.locator('[data-aspect="providers"]');
    await expect(providers).toContainText('SonarCloud');
    await expect(providers).not.toContainText('GitHub');
  });

  test('withdraws the consent of one project and keeps the other project’s (PLAN-UI3-27)', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request, 'fully-onboarded');
    await page.goto('/settings');
    await page.getByRole('tab', { name: 'Consents' }).click();

    const core = page.locator('li[data-consent-row="inspect_checkout|pm-mcp-core"]');
    const clients = page.locator('li[data-consent-row="inspect_checkout|pm-mcp-clients"]');
    await core.getByTestId('withdraw-inspect_checkout').click();
    await core.getByTestId('withdraw-confirm-inspect_checkout').click();

    await expect(core).toContainText('Withdrawn: you will be asked again next time.');
    await expect(clients.getByTestId('withdraw-inspect_checkout')).toBeVisible();

    // The mock holds the same: read anew, the one record is gone and the other stands.
    await page.reload();
    await expect(clients.getByTestId('withdraw-inspect_checkout')).toBeVisible();
    await expect(core).toHaveCount(0);
  });

  test('follows a device paired elsewhere and the listener turned off elsewhere (PLAN-UI3-27)', async ({
    page,
    request,
  }) => {
    await openOnboarding(page, request, 'fully-onboarded');
    await page.goto('/settings');
    await page.getByRole('tab', { name: 'Access' }).click();
    await expect(page.getByTestId('listener-status')).toBeVisible();

    const paired = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: {
        event: 'device.paired',
        data: { device_id: 'dev-e2e-27', label: 'Firefox on Tablet', paired_from: '192.0.2.27' },
      },
    });
    expect(paired.ok()).toBeTruthy();
    await expect(page.getByTestId('device-row-dev-e2e-27')).toContainText('Firefox on Tablet');

    const closed = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: {
        event: 'listener.changed',
        data: { listener: 'lan', state: 'closed', port: Number(new URL(MOCK_RUNTIME_URL).port) },
      },
    });
    expect(closed.ok()).toBeTruthy();
    await expect(page.getByTestId('listener-status')).toHaveText('Network listener: off.');
    await expect(page.getByTestId('listener-off-button')).toHaveCount(0);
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
