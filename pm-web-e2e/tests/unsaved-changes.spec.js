import { test, expect } from '@playwright/test';
import {
  addSource,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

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

  test('asks at the browser’s Back and Forward, keeps all on Stay, takes the step on Leave and lets Forward lead back', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');
    const settingsUrl = page.url();

    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    // The step was taken back: the page, its address and its text stay.
    await expect(page).toHaveURL(settingsUrl);
    await expect(page.getByTestId('cleanup-days')).toHaveValue('45');

    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(settingsUrl);
    await expect(page.getByTestId('cleanup-days')).toHaveValue('45');

    // A second Back asks again, and Leave takes the step once.
    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/\/reports/);
    await expect(page.getByTestId('settings-view')).toHaveCount(0);

    // Forward still leads back to the settings entry.
    await page.evaluate(() => window.history.forward());
    await expect(page).toHaveURL(settingsUrl);
    await expect(page.getByTestId('settings-view')).toBeVisible();
  });
});

test.describe('Back and Forward over a changed form of the start (PLAN-UI3-31)', () => {
  let projectUrl = '';

  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'start');
    await pair(page, request);
    await openProject(page, 'pm-mcp-clients');
    projectUrl = page.url();
    await openStartSources(page);
    await addSource(page, 'description');
    await page.getByTestId('description-input').fill('Add a Codeberg provider for issues');
    await expect(page.getByTestId('description-input')).toHaveValue(
      'Add a Codeberg provider for issues',
    );
  });

  test('asks at Back, keeps text and address on Stay, and takes the step on Leave with Forward leading back', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');
    const startUrl = page.url();

    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    await expect(page).toHaveURL(startUrl);
    await expect(page.getByTestId('description-input')).toHaveValue(
      'Add a Codeberg provider for issues',
    );

    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(startUrl);
    await expect(page.getByTestId('description-input')).toHaveValue(
      'Add a Codeberg provider for issues',
    );

    // A second Back asks again.
    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(projectUrl);
    await expect(page.getByTestId('start-view')).toHaveCount(0);

    await page.evaluate(() => window.history.forward());
    await expect(page).toHaveURL(startUrl);
    await expect(page.getByTestId('start-view')).toBeVisible();
  });

  test('leaves an unchanged form at Back without a question', async ({ page }) => {
    await page.getByTestId('description-input').fill('');

    await page.evaluate(() => window.history.back());
    await expect(page).toHaveURL(projectUrl);
    await expect(page.getByTestId('start-view')).toHaveCount(0);
  });
});

test.describe('Back and Forward over a changed form of a project’s setup (PLAN-UI3-31)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);
    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
    // Two app-written entries before the setup, so the step back has positions to compare.
    await page.locator('.nav-rail').getByRole('link', { name: /Reports/i }).click();
    await expect(page).toHaveURL(/\/reports/);
    await page.locator('.nav-rail').getByRole('link', { name: /Projects/i }).click();
    await expect(page).toHaveURL(/\/projects$/);
    await page.getByTestId('being-added-menu').click();
    await page.getByTestId('action-continue').click();
    await expect(page).toHaveURL(/\/projects\/onboarding\/ent-cui$/);
    await expect(page.getByTestId('project-identity-step')).toBeVisible();
    await page.getByTestId('project-identity-name').fill('cui-parent-edited');
    await expect(page.getByTestId('project-identity-name')).toHaveValue('cui-parent-edited');
  });

  test('asks at Back, keeps the setup and its text on Stay, and takes the step on Leave', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');
    const setupUrl = page.url();

    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    await expect(page).toHaveURL(setupUrl);
    await expect(page.getByTestId('project-identity-name')).toHaveValue('cui-parent-edited');

    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(setupUrl);
    await expect(page.getByTestId('project-identity-name')).toHaveValue('cui-parent-edited');

    await page.evaluate(() => window.history.back());
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/\/projects$/);
    await expect(page.getByTestId('project-onboarding-view')).toHaveCount(0);

    await page.evaluate(() => window.history.forward());
    await expect(page).toHaveURL(setupUrl);
    await expect(page.getByTestId('project-onboarding-view')).toBeVisible();
  });
});

test.describe('a step over several entries and two quick presses (PLAN-UI3-31)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'entry-device-lifecycle');
    await pair(page, request);
    await page.locator('.nav-rail').getByRole('link', { name: /Reports/i }).click();
    await expect(page).toHaveURL(/\/reports/);
    await page.locator('.nav-rail').getByRole('link', { name: /Projects/i }).click();
    await expect(page).toHaveURL(/\/projects$/);
    await page.locator('.nav-rail').getByRole('link', { name: /Settings/i }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Retention' }).click();
    await page.getByTestId('cleanup-days').fill('45');
    await expect(page.getByTestId('cleanup-changed-plans')).toBeVisible();
  });

  test('asks one question over several entries and ends on the entry the step led to', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');

    // The list behind the Back button: two entries back, from the settings to the reports.
    await page.evaluate(() => window.history.go(-2));
    await expect(question).toBeVisible();
    await expect(page).toHaveURL(/tab=retention$/);
    await expect(page.getByTestId('cleanup-days')).toHaveValue('45');

    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/\/reports/);
  });

  test('asks one question for two quick presses and ends on the entry the later press led to', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');

    await page.evaluate(() => {
      window.history.back();
      window.history.back();
    });
    await expect(question).toBeVisible();
    await expect(page).toHaveURL(/tab=retention$/);

    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    // Two presses back from the settings: projects, then reports.
    await expect(page).toHaveURL(/\/reports/);
  });
});

test.describe('a double Back with forward entries behind the changed form (PLAN-UI3-31)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'entry-device-lifecycle');
    await pair(page, request);
    await page.locator('.nav-rail').getByRole('link', { name: /Reports/i }).click();
    await expect(page).toHaveURL(/\/reports/);
    await page.locator('.nav-rail').getByRole('link', { name: /Projects/i }).click();
    await expect(page).toHaveURL(/\/projects$/);
    await page.locator('.nav-rail').getByRole('link', { name: /Settings/i }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Retention' }).click();
    await expect(page).toHaveURL(/tab=retention$/);
    // Two entries ahead of the settings, then back to the settings: reports and projects stand in
    // the forward stack of the changed form.
    await page.locator('.nav-rail').getByRole('link', { name: /Reports/i }).click();
    await expect(page).toHaveURL(/\/reports/);
    await page.locator('.nav-rail').getByRole('link', { name: /Projects/i }).click();
    await expect(page).toHaveURL(/\/projects$/);
    await page.evaluate(() => window.history.go(-2));
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await expect(page).toHaveURL(/tab=retention$/);
    await page.getByTestId('cleanup-days').fill('45');
    await expect(page.getByTestId('cleanup-changed-plans')).toBeVisible();
  });

  test('does not cycle through the forward entries and ends on the entry the presses led to', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');

    await page.evaluate(() => {
      window.history.back();
      window.history.back();
    });
    await expect(question).toBeVisible();
    await expect(page).toHaveURL(/tab=retention$/);

    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    // Two presses back from the settings: projects, then reports.
    await expect(page).toHaveURL(/\/reports/);
  });
});
