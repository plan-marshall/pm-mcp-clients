import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { expectNothingRedAtRest } from './helpers/acts.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * Opens the runtime card's act menu and chooses one of its lifecycle acts: a stop, a restart and
 * an upgrade live in the `ActionBar`'s overflow, behind their confirmation.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {string} name the accessible name of the entry
 */
async function chooseRuntimeAct(page, name) {
  await page.getByTestId('action-bar-overflow').click();
  await page.getByRole('menuitem', { name }).click();
}

test.describe('System View, Runtime Lifecycle & Cleanup (UC-SYS-1..3)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch mock runtime to system scenario
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'system' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage and pair with code
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Navigate to System view
    const systemNavBtn = page.getByRole('link', { name: /System/i });
    await expect(systemNavBtn).toBeVisible();
    await systemNavBtn.click();
    await expect(page.getByTestId('system-view')).toBeVisible();
  });

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup
    }
  });

  test('renders 6-part system dashboard with metrics and cards', async ({ page }) => {
    // The rail's "Work" group and the System view's "Work" card share a word: the dashboard
    // assertions read the view, never the frame.
    const view = page.getByTestId('system-view');

    // 1. Runtime Card
    await expect(view.getByRole('heading', { name: 'Runtime' })).toBeVisible();
    await expect(view.getByText(/pm-mcpd 0\.9\.1/i).first()).toBeVisible();
    await expect(view.getByText(/CPU/i)).toBeVisible();

    // 2. Work Card
    await expect(view.getByRole('heading', { name: 'Work', exact: true })).toBeVisible();
    await expect(view.getByText('Plans', { exact: true })).toBeVisible();

    // 3. Workers Card
    await expect(view.getByRole('heading', { name: 'Workers' })).toBeVisible();
    await expect(view.getByText(/busy/i).first()).toBeVisible();
    await expect(view.getByText(/idle/i).first()).toBeVisible();

    // 4. Jobs Card
    await expect(view.getByRole('heading', { name: 'Jobs' })).toBeVisible();
    await expect(view.getByText(/build/i).first()).toBeVisible();

    // 5. Models Card
    await expect(view.getByRole('heading', { name: 'Models' })).toBeVisible();

    // 6. The line of the cleanup
    await expect(page.getByRole('region', { name: 'Cleanup', exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: /Review…/i })).toBeVisible();
  });

  test('toggles model time windows (Today, 7 days)', async ({ page }) => {
    const todayBtn = page.getByRole('radio', { name: 'Today' });
    const weekBtn = page.getByRole('radio', { name: '7 days' });

    await expect(todayBtn).toBeVisible();
    await expect(weekBtn).toBeVisible();

    // Switch to Today
    await todayBtn.click();
    await expect(todayBtn).toBeChecked();

    // Switch to 7 days
    await weekBtn.click();
    await expect(weekBtn).toBeChecked();
  });

  test('opens lifecycle confirmation modal and closes it', async ({ page }) => {
    await chooseRuntimeAct(page, 'Stop…');

    // Confirmation modal should be visible
    const modal = page.getByRole('dialog');
    await expect(modal).toBeVisible();
    await expect(modal.getByText(/Stop the runtime\?/i)).toBeVisible();
    await expect(modal.getByText(/When what runs is done/i)).toBeVisible();
    await expect(modal.getByText('Now', { exact: true })).toBeVisible();

    // Click "Keep it running" to close without action
    const keepBtn = modal.getByRole('button', { name: /Keep it running/i });
    await expect(keepBtn).toBeVisible();
    await keepBtn.click();

    await expect(modal).not.toBeVisible();
  });

  test('covers the open view with one page once the runtime is stopped', async ({ page }) => {
    await chooseRuntimeAct(page, 'Stop…');
    await page.getByRole('radio', { name: /^Now/ }).click();
    await page.getByRole('button', { name: 'Stop now' }).click();

    const stopped = page.getByTestId('stopped-view');
    await expect(stopped.getByRole('heading', { level: 1 })).toContainText(
      'The runtime is stopped',
    );
    await expect(stopped.getByRole('button', { name: /pm-operator runtime start/ })).toBeVisible();
    await expect(page.getByTestId('system-view')).toBeHidden();
    await expect(page.locator('.nav-rail')).toHaveCount(0);
  });

  test('navigates to cleanup review, unchecks item, and opens deletion modal', async ({ page }) => {
    const reviewBtn = page.getByRole('button', { name: /Review…/i });
    await expect(reviewBtn).toBeVisible();
    await reviewBtn.click();

    // Cleanup view mounted
    await expect(page.getByTestId('cleanup-view')).toBeVisible();
    await expect(page.getByText('Summary')).toBeVisible();
    await expect(page.getByText('fix-relay')).toBeVisible();

    // Verify checkboxes
    const checkboxes = page.locator('input[type="checkbox"]');
    const count = await checkboxes.count();
    expect(count).toBeGreaterThan(0);

    // Uncheck first item
    await checkboxes.first().click();

    // Delete button should name what is still checked
    // The checks act on the whole job: the act names the job less the plan that was unchecked.
    const deleteBtn = page.getByRole('button', { name: /Delete 11 plans .*…$/i });
    await expect(deleteBtn).toBeVisible();
    await deleteBtn.click();

    // Confirmation dialog
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await expect(dialog.getByText(/cannot be undone/i)).toBeVisible();

    // Cancel deletion
    const backBtn = dialog.getByRole('button', { name: 'Back' });
    await expect(backBtn).toBeVisible();
    await backBtn.click();

    await expect(dialog).not.toBeVisible();
  });
});

test.describe('System: figures, filters, upgrade, and cleanup preview (UC-SYS-1..3)', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'system' },
    });
    expect(res.ok()).toBeTruthy();
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
    await page.getByRole('link', { name: /System/i }).click();
    await expect(page.getByTestId('system-view')).toBeVisible();
  });

  test('remembers the window, the grouping, and the project across a reload', async ({ page }) => {
    await page.getByRole('radio', { name: 'Today', exact: true }).click();
    await page.getByRole('radio', { name: 'Per role' }).click();
    await page.getByRole('radio', { name: 'Per project' }).click();

    await page.reload();
    await expect(page.getByTestId('system-view')).toBeVisible();

    await expect(page.getByRole('radio', { name: 'Today', exact: true })).toBeChecked();
    await expect(page.getByRole('radio', { name: 'Per role' })).toBeChecked();
    await expect(page.getByRole('radio', { name: 'Per project' })).toBeChecked();
  });

  test('opens the locks with what holds each, and counts the jobs beside the title', async ({
    page,
  }) => {
    const view = page.getByTestId('system-view');
    const locks = view.getByRole('button', { name: /3 held/ });
    await expect(locks).toHaveAttribute('aria-expanded', 'false');

    await locks.click();

    await expect(locks).toHaveAttribute('aria-expanded', 'true');
    const list = view.getByRole('list', { name: 'Locks' });
    await expect(list.getByRole('listitem')).toHaveCount(3);
    await expect(list.getByRole('listitem').first()).toContainText('fix-relay');
  });

  for (const width of [390, 768]) {
    test(`stacks the tables of workers and models at ${width} px, with nothing cut off`, async ({
      page,
    }) => {
      await page.setViewportSize({ width, height: 900 });
      await page.reload();
      const view = page.getByTestId('system-view');
      await expect(view).toBeVisible();

      // Each table keeps inside its card: no cell is wider than the page, and none scrolls sideways.
      const tables = view.locator('table[data-stack]');
      await expect(tables.first()).toBeVisible();
      const widths = await tables.evaluateAll((all) =>
        all.map((table) => ({
          scroll: table.parentElement.scrollWidth,
          client: table.parentElement.clientWidth,
        })),
      );
      for (const { scroll, client } of widths) {
        expect(scroll).toBeLessThanOrEqual(client + 1);
      }
      // The page itself does not scroll sideways either.
      const page_ = await page.evaluate(() => ({
        scroll: document.documentElement.scrollWidth,
        client: document.documentElement.clientWidth,
      }));
      expect(page_.scroll).toBeLessThanOrEqual(page_.client + 1);
    });
  }

  test('links a work figure to what it counts', async ({ page }) => {
    await page
      .getByRole('button', { name: /running plans in the overview/i })
      .first()
      .click();
    await expect(page).toHaveURL(/\/overview$/);
  });

  test('shows the pre-upgrade checks, consents, and withdraws the upgrade', async ({ page }) => {
    await page
      .getByRole('button', { name: /Upgrade/i })
      .first()
      .click();

    const consent = page.getByTestId('upgrade-consent');
    await expect(consent).toBeVisible();
    await expect(consent).toContainText('Upgrade 0.9.1 to 0.10.0?');
    await expect(page.getByTestId('upgrade-check-list')).toContainText('workers are busy');

    await page.getByRole('button', { name: /Upgrade when done/i }).click();

    await expect(page.getByTestId('upgrade-steps')).toBeVisible();
    await page.getByRole('button', { name: /Withdraw the upgrade/i }).click();
    await expect(page.getByTestId('upgrade-withdrawn')).toContainText('0.9.1 keeps running');
  });

  test('returns the focus to a visible element when the upgrade consent closes on Escape', async ({
    page,
  }) => {
    await page
      .getByRole('button', { name: /Upgrade/i })
      .first()
      .click();
    const consent = page.getByTestId('upgrade-consent');
    await expect(consent).toBeVisible();

    await page.keyboard.press('Escape');
    await expect(consent).toHaveCount(0);

    // The opener is unmounted with the "update available" panel, so the focus must land on
    // something that is still there and still shown — never on the page body.
    const focus = await page.evaluate(() => {
      const element = document.activeElement;
      if (!element) return { onBody: true, visible: false, text: '' };
      const box = element.getBoundingClientRect();
      const style = window.getComputedStyle(element);
      return {
        onBody: element === document.body,
        visible: box.height > 0 && box.width > 0 && style.visibility !== 'hidden',
        text: element.textContent?.trim() ?? '',
      };
    });
    expect(focus.onBody).toBe(false);
    expect(focus.visible).toBe(true);
    expect(focus.text).toBe('System');
  });

  test('returns the focus to a visible element when the consent closes on Not now', async ({
    page,
  }) => {
    await page
      .getByRole('button', { name: /Upgrade/i })
      .first()
      .click();
    const consent = page.getByTestId('upgrade-consent');
    await expect(consent).toBeVisible();

    await page.getByRole('button', { name: 'Not now' }).click();
    await expect(consent).toHaveCount(0);

    const focus = await page.evaluate(() => {
      const element = document.activeElement;
      if (!element) return { onBody: true, visible: false, text: '' };
      const box = element.getBoundingClientRect();
      const style = window.getComputedStyle(element);
      return {
        onBody: element === document.body,
        visible: box.height > 0 && box.width > 0 && style.visibility !== 'hidden',
        text: element.textContent?.trim() ?? '',
      };
    });
    expect(focus.onBody).toBe(false);
    expect(focus.visible).toBe(true);
    expect(focus.text).toBe('System');
  });

  test('lists what the drain still runs, counts it, and shrinks it as it ends', async ({
    page,
    request,
  }) => {
    const scenario = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'reports-and-system' },
    });
    expect(scenario.ok()).toBeTruthy();
    const draining = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/system.draining`);
    expect(draining.ok()).toBeTruthy();
    await page.reload();
    await expect(page.getByTestId('system-view')).toBeVisible();

    const banner = page.getByTestId('draining-banner');
    await expect(banner).toBeVisible();
    await expect(banner.getByTestId('draining-text')).toContainText(
      '2 left: execute task of fix-relay, build of fix-relay',
    );
    // The names stand once, in the line (system.adoc, While It Stops).
    await expect(banner.getByTestId('draining-list')).toHaveCount(0);
    await expect(banner.getByRole('button', { name: 'Keep it running' })).toBeVisible();
    await expect(banner.getByRole('button', { name: 'Stop now' })).toBeVisible();

    // The runtime reports the work that finished: the line shrinks with it. The
    // state is entered again while the page is open, so the scheduled events reach this stream
    // rather than a page that was still reloading when they fired.
    const restart = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/system.running`, {
      data: {},
    });
    expect(restart.ok()).toBeTruthy();
    const drainAgain = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/system.draining`, {
      data: {},
    });
    expect(drainAgain.ok()).toBeTruthy();
    await expect(banner.getByTestId('draining-text')).toContainText(
      '1 left: execute task of fix-relay',
    );

    // The drain's acts stand in the banner; the runtime card draws no bar of its own.
    await expect(banner.getByTestId('action-bar')).toHaveCount(1);
    await expect(page.getByTestId('system-view').getByTestId('action-bar')).toHaveCount(0);

    // Nothing red at rest, and the draining state carries no upgrade consent.
    await expect(page.getByTestId('upgrade-consent')).toHaveCount(0);
    await expectNothingRedAtRest(page);
  });

  test('opens a cleanup item read-only and keeps the unchecked items', async ({ page }) => {
    await page.getByRole('button', { name: /Review…/i }).click();
    await expect(page.getByTestId('cleanup-view')).toBeVisible();

    const first = page.locator('input[type="checkbox"]').first();
    await first.click();
    await expect(first).not.toBeChecked();

    await page.getByRole('button', { name: /Open fix-relay read-only/i }).click();
    await expect(page.getByTestId('cleanup-preview')).toBeVisible();
    await expect(page.getByText(/opening an item decides nothing/i)).toBeVisible();

    await page.getByRole('button', { name: /Back to the job/i }).click();
    await expect(page.locator('input[type="checkbox"]').first()).not.toBeChecked();
  });
});

/**
 * Starts the mock in a state of the scenario `reports-and-system` and pairs the browser.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {import('@playwright/test').APIRequestContext} request the request fixture
 * @param {string} scenario the scenario, with its state after `#` where one is meant
 */
async function pairInScenario(page, request, scenario) {
  const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, { data: { scenario } });
  expect(res.ok()).toBeTruthy();
  await page.goto('/');
  await startAsAskedBrowser(page);
  await page.goto('/#code=KXQB-MRTN');
  await expect(page.locator('.app-header__machine')).toContainText('Machine:');
}

/**
 * Opens the confirmation of the upgrade on the system view.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {RegExp} [act] the name of the act in the language the page is shown in
 * @returns {Promise<import('@playwright/test').Locator>} the confirmation
 */
async function openUpgradeConfirmation(page, act = /Upgrade/i) {
  await page.goto('/system');
  await expect(page.getByTestId('system-view')).toBeVisible();
  await page.getByRole('button', { name: act }).first().click();
  const consent = page.getByTestId('upgrade-consent');
  await expect(consent).toBeVisible();
  return consent;
}

test.describe('Consents to updates (consents.adoc, The Kinds; system.adoc, Don’t Ask Again)', () => {
  const UPDATES = 'reports-and-system#system.updates';
  const REMEMBER = "Don't ask again: upgrade by itself when no work runs";

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup
    }
  });

  test('remembers the upgrade by itself on the choice, and withdrawing it removes it', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, UPDATES);
    const consent = await openUpgradeConfirmation(page);
    const choice = consent.getByTestId('upgrade-remember');
    await expect(consent).toContainText(REMEMBER);
    await expect(choice).toBeEnabled();
    await expect(choice).not.toBeChecked();

    await choice.check();
    await page.getByRole('button', { name: /Upgrade when done/i }).click();
    await expect(page.getByTestId('upgrade-steps')).toBeVisible();
    await page.getByRole('button', { name: /Withdraw the upgrade/i }).click();
    await expect(page.getByTestId('upgrade-withdrawn')).toBeVisible();

    await page.goto('/settings?tab=consents');
    const row = page.getByTestId('consent-row-install_release');
    await expect(row).toContainText('upgrade PM-MCP without asking');
    await page.getByTestId('withdraw-install_release').click();
    await expect(row).toContainText('Withdraw "upgrade PM-MCP without asking"?');
    await expect(row).toContainText('the system view');
    await page.getByTestId('withdraw-confirm-install_release').click();
    await expect(row).toContainText('Withdrawn: you will be asked again next time.');

    await page.reload();
    await expect(page.getByTestId('consent-row-check_updates')).toBeVisible();
    await expect(page.getByTestId('consent-row-install_release')).toHaveCount(0);
  });

  test('remembers nothing when the upgrade is confirmed without the choice', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, UPDATES);
    const consent = await openUpgradeConfirmation(page);
    await expect(consent.getByTestId('upgrade-remember')).not.toBeChecked();

    await page.getByRole('button', { name: /Upgrade when done/i }).click();
    await expect(page.getByTestId('upgrade-steps')).toBeVisible();
    await page.getByRole('button', { name: /Withdraw the upgrade/i }).click();
    await expect(page.getByTestId('upgrade-withdrawn')).toBeVisible();

    await page.goto('/settings?tab=consents');
    await expect(page.getByTestId('consent-row-check_updates')).toBeVisible();
    await expect(page.getByTestId('consent-row-install_release')).toHaveCount(0);
  });

  test('says what the choice needs where the check for a newer version is off', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, 'system');
    const consent = await openUpgradeConfirmation(page);

    await expect(consent.getByTestId('upgrade-remember')).toBeDisabled();
    await expect(consent).toContainText('Needs the daily check for a newer version, which is off.');

    await page.evaluate(() => localStorage.setItem('pm_locale', 'de'));
    const german = await openUpgradeConfirmation(page, /Aktualisiere/);
    await expect(german).toContainText(
      'Nicht mehr fragen: von selbst aktualisieren, wenn keine Arbeit läuft',
    );
    await expect(german).toContainText(
      'Braucht die tägliche Suche nach einer neueren Version, die ausgeschaltet ist.',
    );
  });

  test('lists a consent of an unknown kind with its technical name and withdraws it', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, UPDATES);
    await page.goto('/settings?tab=consents');

    // The record's other values are read with it: the consents the client knows stand beside it.
    await expect(page.getByTestId('consent-row-update_kit_skill')).toContainText(
      'update skills without asking',
    );
    await expect(page.getByTestId('consent-row-update_project_skill')).toContainText(
      'update the skills of api-sheriff without asking',
    );
    const row = page.getByTestId('consent-row-sync_calendar');
    await expect(row).toContainText('sync_calendar');

    await page.getByTestId('withdraw-sync_calendar').click();
    await expect(row).toContainText('Withdraw "sync_calendar"?');
    await page.getByTestId('withdraw-confirm-sync_calendar').click();
    await expect(row).toContainText('Withdrawn: you will be asked again next time.');

    await page.reload();
    await expect(page.getByTestId('consent-row-update_kit_skill')).toBeVisible();
    await expect(page.getByTestId('consent-row-sync_calendar')).toHaveCount(0);
  });

  test('shows the reports of an update, an upgrade and a failed upgrade in both languages, and an upgrade opens the system view', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, UPDATES);
    await page.goto('/reports');

    await expect(page.getByText('Fancy MCP updated to 1.04')).toBeVisible();
    await expect(page.getByText('PM-MCP upgraded to 0.9.1')).toBeVisible();
    await expect(
      page.getByText('The upgrade to 0.10.0 failed: the release is not attested'),
    ).toBeVisible();

    await page.evaluate(() => localStorage.setItem('pm_locale', 'de'));
    await page.goto('/reports');
    await expect(page.getByText('Fancy MCP auf 1.04 aktualisiert')).toBeVisible();
    await expect(page.getByText('PM-MCP auf 0.9.1 aktualisiert')).toBeVisible();
    const failed = page.locator('.report-card').filter({
      hasText: 'Das Upgrade auf 0.10.0 ist fehlgeschlagen: the release is not attested',
    });
    await expect(failed).toBeVisible();

    // The update of the kit leads nowhere until the kit is built; the upgrade leads to the system.
    const kit = page.locator('.report-card').filter({ hasText: 'Fancy MCP auf 1.04 aktualisiert' });
    await expect(kit.getByRole('button', { name: 'Zeige die Details' })).toHaveCount(0);
    await failed.getByRole('button', { name: 'Zeige die Details' }).click();
    await expect(page).toHaveURL(/\/system$/);
    await expect(page.getByTestId('system-view')).toBeVisible();
  });
});

test.describe('A disk short of space (needs-and-find.adoc, The Kinds; system.adoc, The Figures)', () => {
  /**
   * Moves the mock to a state of the scenario, as the runtime's own sweep would.
   *
   * @param {import('@playwright/test').APIRequestContext} request the request fixture
   * @param {string} state the state
   */
  async function moveTo(request, state) {
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/${state}`);
    expect(moved.ok()).toBeTruthy();
  }

  test('stands in the list with the machine, leads to the disk and goes when it recovers', async ({
    page,
    request,
  }) => {
    await pairInScenario(page, request, 'reports-and-system#system.running');
    await page.goto('/');
    await moveTo(request, 'system.disk-short');

    const row = page.locator('[data-testid="inbox-row"][data-kind="disk_short"]');
    await expect(row).toContainText('disk of pm-mcp-core');
    await expect(row).toContainText('3.1 GB free · 4 jobs wait');
    await expect(row.locator('.kind-mark')).toHaveAttribute('data-kind', 'machine');
    // The app has no page of the kit yet: that row says the command and opens nothing.
    const kit = page.locator('[data-testid="inbox-row"][data-kind="kit_refused"]');
    await expect(kit).toContainText('in the terminal: kit');
    await expect(kit.getByRole('button')).toHaveCount(0);

    await row.getByRole('button', { name: /^Show the disk/ }).click();
    await expect(page).toHaveURL(/\/system#disks$/);
    const disk = page.getByTestId('system-disk');
    await expect(disk).toContainText(
      'disk of pm-mcp-core · 3.1 GB free · disk almost full · 4 jobs wait',
    );
    await expect(disk).toBeInViewport();
    await expect(disk.getByRole('button', { name: 'Clean up' })).toBeVisible();

    await moveTo(request, 'system.disk-recovered');
    await expect(disk).toContainText('disk of pm-mcp-core · 52 GB free');
    await expect(disk).not.toContainText('almost full');
    await page.goto('/');
    await expect(page.locator('[data-testid="inbox-row"][data-kind="kit_refused"]')).toBeVisible();
    await expect(row).toHaveCount(0);
  });

  test('opens the disk from the title of its row too', async ({ page, request }) => {
    await pairInScenario(page, request, 'reports-and-system#system.disk-short');
    await page.goto('/');

    await page.getByRole('link', { name: 'disk of pm-mcp-core' }).click();

    await expect(page).toHaveURL(/\/system#disks$/);
    await expect(page.getByTestId('system-disk')).toBeInViewport();
  });
});
