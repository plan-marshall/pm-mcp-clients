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

/** The text typed into the description of a start. */
const DESCRIPTION = 'Add a Codeberg provider for issues';

/**
 * The three forms, each opened in the app from a page that was opened by its address, with what is
 * typed into it. The entry a page load opened on is asked about like every other one.
 */
const FORMS = [
  {
    name: 'the start',
    scenario: 'start',
    /** Opens the project's page by its address, then the start from it. */
    async open(page) {
      await openProject(page, 'pm-mcp-clients');
      const projectUrl = page.url();
      await page.goto(projectUrl);
      await expect(page.locator('.project-title')).toContainText('pm-mcp-clients');
      await openStartSources(page);
      return projectUrl;
    },
    async change(page) {
      if (!(await page.getByTestId('description-input').isVisible())) {
        await addSource(page, 'description');
      }
      await page.getByTestId('description-input').fill(DESCRIPTION);
    },
    shown: (page) => page.getByTestId('start-sources-step'),
    field: (page) => page.getByTestId('description-input'),
    value: DESCRIPTION,
  },
  {
    name: 'a project’s setup',
    scenario: 'projects-and-start',
    async open(page) {
      await page.goto('/projects');
      await page.getByTestId('being-added-menu').click();
      await page.getByTestId('action-continue').click();
      await expect(page).toHaveURL(/\/projects\/onboarding\/ent-cui$/);
      return page.url().replace('/onboarding/ent-cui', '');
    },
    change: (page) => page.getByTestId('project-identity-name').fill('cui-parent-edited'),
    shown: (page) => page.getByTestId('project-identity-name'),
    field: (page) => page.getByTestId('project-identity-name'),
    value: 'cui-parent-edited',
  },
  {
    name: 'the settings',
    scenario: 'entry-device-lifecycle',
    async open(page) {
      await page.goto('/reports');
      const reportsUrl = page.url();
      await page
        .locator('.nav-rail')
        .getByRole('link', { name: /Settings/i })
        .click();
      await page.getByRole('tab', { name: 'Retention' }).click();
      await expect(page).toHaveURL(/tab=retention$/);
      return reportsUrl;
    },
    change: (page) => page.getByTestId('cleanup-days').fill('45'),
    shown: (page) => page.getByTestId('cleanup-days'),
    field: (page) => page.getByTestId('cleanup-days'),
    value: '45',
  },
];

/**
 * Takes a step of the browser over a changed form twice: _Stay_ keeps text and address, and
 * _Leave_ arrives. Each step is asked about once.
 *
 * @param page the Playwright page
 * @param form the form, changed
 * @param step `back` or `forward`
 * @param target the address the step leads to
 */
async function askedAtStep(page, form, step, target) {
  const question = page.getByTestId('unsaved-changes-dialog');
  const formUrl = page.url();

  await page.evaluate((way) => window.history[way](), step);
  await expect(question).toHaveCount(1);
  await expect(question).toContainText('Leave this page?');
  await expect(page).toHaveURL(formUrl);
  await page.getByTestId('confirm-dialog-cancel').click();
  await expect(question).toHaveCount(0);
  await expect(page).toHaveURL(formUrl);
  await expect(form.field(page)).toHaveValue(form.value);

  await page.evaluate((way) => window.history[way](), step);
  await expect(question).toHaveCount(1);
  await page.getByTestId('confirm-dialog-confirm').click();
  await expect(page).toHaveURL(target);
  await expect(question).toHaveCount(0);
  await expect(form.field(page)).toHaveCount(0);
}

test.describe('the entry a page load opened on (PLAN-UI3-40)', () => {
  for (const form of FORMS) {
    test(`asks at Back from ${form.name} to the page that was opened by its address`, async ({
      page,
      request,
    }) => {
      await switchScenario(request, form.scenario);
      await pair(page, request);
      const openedOn = await form.open(page);
      await expect(form.shown(page)).toBeVisible();
      await form.change(page);

      await askedAtStep(page, form, 'back', openedOn);
    });

    test(`asks at Forward over ${form.name} that was opened by its address`, async ({
      page,
      request,
    }) => {
      await switchScenario(request, form.scenario);
      await pair(page, request);
      await form.open(page);
      await expect(form.shown(page)).toBeVisible();
      const formUrl = page.url();
      // The form's own address, as a bookmark opens it, then one page further and back again.
      await page.goto(formUrl);
      await expect(form.shown(page)).toBeVisible();
      await page
        .locator('.nav-rail')
        .getByRole('link', { name: /System/i })
        .click();
      await expect(page).toHaveURL(/\/system/);
      const further = page.url();
      await page.evaluate(() => window.history.back());
      await expect(page).toHaveURL(formUrl);
      await expect(form.shown(page)).toBeVisible();
      await form.change(page);

      await askedAtStep(page, form, 'forward', further);
    });
  }
});

test.describe('a form opened by a plain link (PLAN-UI3-40)', () => {
  /** The durations act of the cleanup is a plain link: the router makes the entry, not the app. */
  const FORM = FORMS.find((form) => form.name === 'the settings');

  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'reports-and-system');
    await pair(page, request);
    await page.goto('/system/cleanup');
    await page.getByTestId('cleanup-view').locator('a[href="/settings?tab=retention"]').click();
    await expect(page).toHaveURL(/\/settings\?tab=retention$/);
    await expect(FORM.shown(page)).toBeVisible();
  });

  test('asks at Back, keeps the typed value on Stay and moves one step on Leave', async ({
    page,
    baseURL,
  }) => {
    await FORM.change(page);
    // A slow machine: the way back of the guard starts late, and the router must not use the time
    // to swap the page under the form.
    await page.evaluate(() => {
      const start = window.setTimeout.bind(window);
      window.setTimeout = (handler, delay, ...rest) => start(handler, delay || 100, ...rest);
    });

    await askedAtStep(page, FORM, 'back', new URL('/system/cleanup', baseURL).href);

    await page.evaluate(() => window.history.forward());
    await expect(FORM.shown(page)).toBeVisible();
  });
});
