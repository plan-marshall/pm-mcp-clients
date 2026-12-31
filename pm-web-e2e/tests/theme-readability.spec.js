import { test, expect } from '@playwright/test';
import path from 'path';
import fs from 'fs';
import { fileURLToPath } from 'url';
import { setTheme, auditViewContrast } from './helpers/contrast.js';
import {
  pair,
  switchScenario,
  openProject,
  openStartSources,
  addDescription,
  continueAndStart,
  startAsAskedBrowser,
  openPairingCode,
} from './helpers/pairing.js';
import { collectTextGuardViolations, formatViolation } from './helpers/textGuard.js';
import { auditViewA11y, formatViolation as formatA11yViolation } from './helpers/a11y.js';
import { openAnyPlan, showPlanCards } from './helpers/plans.js';
import { makeRuntimeUnreachable } from './helpers/unreachable.js';
import { BASE_URL } from './helpers/ports.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

/**
 * Authoritative inventory of view targets derived from `pm-web-app/src/lib/views/*.svelte`
 * (excluding the top-level dispatcher `AppRouter.svelte`).
 */
const VIEWS_DIR = path.resolve(__dirname, '../../pm-web-app/src/lib/views');

export const DECLARED_VIEWS = fs
  .readdirSync(VIEWS_DIR)
  .filter((f) => f.endsWith('.svelte') && f !== 'AppRouter.svelte')
  .map((f) => f.replace('.svelte', ''))
  .sort();

/** Tracks views that have been audited during test execution. */
const AUDIT_CACHE_FILE = path.resolve(__dirname, '../.audited-views.json');
const auditedViews = new Set();

/** The two interface locales every declared view is read in. */
const GUARD_LOCALES = ['de', 'en'];

/**
 * Asserts that every view collected during a journey has zero text-guard violations.
 *
 * @param {Record<string, Array<{ rule: string, word: string, context?: string }>>} located the
 *   violations per view with the element they stand in, so any failure names its source
 * @param {string} locale the interface locale the views were read in
 */
function assertNoGuardViolations(located, locale) {
  const failures = [];
  for (const [view, violations] of Object.entries(located)) {
    for (const violation of violations) {
      failures.push(`${view} (${locale}): ${formatViolation(violation)}`);
    }
  }
  expect(
    failures,
    `The text guard found interface text violations.\n${failures.join('\n')}`,
  ).toEqual([]);
}

/** Interface labels of the routes and radio buttons, in both interface languages. */
const LABELS = {
  overview: /Laufende Arbeit|Running work/i,
  projects: /^Projekte$|^Projects$/i,
  decisions: /^Entscheidungen$|^Decisions$/i,
  reports: /^Berichte$|^Reports$/i,
  designer: /Prozess-Designer|Process designer/i,
  system: /^System$/,
  settings: /^Einstellungen$|^Settings$/i,
  byEpic: /nach Epic|by epic/i,
  review: /Review…|Sieh es dir an…/i,
  startPlan: /Starte den Plan|Start the plan/i,
  startEpic: /Starte das Epic|Start the epic/i,
};

/**
 * Waits until the app has initialized its runtime, which follows the catalogue load, so the
 * page is rendered in the locale the browser stored before the navigation.
 *
 * The store is read by an awaited evaluation: `waitForFunction` does not await a predicate that
 * returns a promise, so it took the pending promise as a truthy answer and returned before the
 * app had started. A journey that cut the runtime off then, as the unreachable one does, cut off
 * the catalogue as well, and the page fell back to the English labels of the pairing.
 *
 * @param {import('@playwright/test').Page} page the page to wait for
 */
async function waitForApp(page) {
  await expect
    .poll(
      () =>
        page.evaluate(async () => {
          const { runtimeStore } = await import('/src/lib/stores/runtime.ts');
          let initialized = false;
          const unsubscribe = runtimeStore.subscribe((state) => {
            initialized = state.isInitialized;
          });
          unsubscribe();
          return initialized;
        }),
      { timeout: 20000 },
    )
    .toBe(true);
}

/**
 * Stores the interface language before the next document load, so the app boots in it.
 *
 * @param {import('@playwright/test').Page} page the page of the running app
 * @param {string} locale the interface locale
 */
async function storeLocale(page, locale) {
  await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
}

/**
 * Switches the mock scenario, pairs, and reloads the shell in the requested language.
 *
 * @param {import('@playwright/test').Page} page the page of the running app
 * @param {import('@playwright/test').APIRequestContext} request the request fixture
 * @param {string} scenario the mock scenario
 * @param {string} locale the interface locale
 */
async function pairInLocale(page, request, scenario, locale) {
  await switchScenario(request, scenario);
  await pair(page, request);
  await storeLocale(page, locale);
  await page.reload();
  await waitForApp(page);
}

/**
 * Shows the page of the stopped runtime, without stopping the mock the other journeys use.
 *
 * @param {import('@playwright/test').Page} page the page of the running app
 */
async function stopRuntimeInStore(page) {
  await page.evaluate(async () => {
    const { runtimeStore } = await import('/src/lib/stores/runtime.ts');
    runtimeStore.update((state) => ({ ...state, isStopped: true }));
  });
  await expect(page.getByTestId('stopped-view')).toBeVisible();
}

/**
 * Opens a route of the paired app in the requested language.
 *
 * @param {import('@playwright/test').Page} page the page of the running app
 * @param {string} locale the interface locale
 * @param {string} route the path to open
 */
async function gotoInLocale(page, locale, route) {
  await storeLocale(page, locale);
  await page.goto(route);
  await waitForApp(page);
}

/**
 * Opens the overview of one project through the header, in either language.
 *
 * @param {import('@playwright/test').Page} page the page of the running app
 * @param {string} projectId the project to select
 */
async function openProjectOverview(page, projectId) {
  await page.goto('/overview');
  await expect(page.locator('.overview')).toBeVisible();
  await page
    .locator('.project-list')
    .getByRole('link', { name: new RegExp(projectId, 'i') })
    .click();
  await expect(page.locator('.project-title')).toContainText(projectId);
}

/**
 * One route through the app that ends at declared views, in the order the pages are shown.
 *
 * `open` prepares the app for the locale, `walk` reaches every view and hands each one to the
 * recorder. Every declared view of `DECLARED_VIEWS` is reached exactly once per locale.
 */
const GUARD_JOURNEYS = [
  {
    title: 'overview and epic',
    views: ['OverviewView', 'EpicView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'running-work', locale);
    },
    async walk(page, record) {
      await page.goto('/overview');
      await expect(page.locator('.overview')).toBeVisible();
      // The overview needs some plan card on screen; which plan it is does not matter.
      await expect(page.locator('[data-testid="plan-card"]').first()).toBeVisible();
      await record('OverviewView');

      await page.getByRole('radio', { name: LABELS.byEpic }).click({ force: true });
      const epicCard = page.getByTestId('epic-card').first();
      await expect(epicCard).toBeVisible();
      await epicCard.locator('.epic-card__row .row-link__title').click();
      await expect(page.getByTestId('epic-view')).toBeVisible();
      // A static loading placeholder passes the quiet check and would be recorded as the view.
      await expect(page.getByTestId('epic-loading')).toHaveCount(0, { timeout: 15000 });
      await record('EpicView');
    },
  },
  {
    title: 'what waits',
    views: ['InboxView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'running-work', locale);
    },
    async walk(page, record) {
      await page.goto('/?lens=waits');
      await expect(page.getByTestId('inbox-view')).toBeVisible();
      await expect(page.getByTestId('inbox-row').first()).toBeVisible({ timeout: 15000 });
      await record('InboxView');
    },
  },
  {
    title: 'plan',
    views: ['PlanView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'plan-view', locale);
    },
    async walk(page, record) {
      await page.goto('/overview');
      await expect(page.locator('.overview')).toBeVisible();
      // The journey records the plan view itself, so any plan serves it.
      await openAnyPlan(page);
      await expect(page.getByTestId('plan-loading')).toHaveCount(0, { timeout: 15000 });
      await expect(page.getByTestId('plan-title')).toBeVisible();
      await record('PlanView');
    },
  },
  {
    title: 'reports and completion report',
    views: ['ReportsView', 'CompletionReportView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'reports', locale);
    },
    async walk(page, record) {
      await page.goto('/reports');
      await expect(page.locator('.reports-view')).toBeVisible();
      await expect(page.locator('.report-card').first()).toBeVisible({ timeout: 15000 });
      await record('ReportsView');

      const card = page.locator('.report-card', { hasText: 'fix-relay' });
      await expect(card).toBeVisible();
      await card.getByTestId('report-details').click();
      await expect(page.locator('.completion-report')).toBeVisible();
      await expect(page.locator('.report-title')).toBeVisible();
      await record('CompletionReportView');
    },
  },
  {
    title: 'decisions',
    views: ['DecisionView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'decisions', locale);
    },
    async walk(page, record) {
      await page.goto('/decisions');
      await expect(page.locator('.decisions-view')).toBeVisible();
      await expect(page.locator('.decisions-row').first()).toBeVisible({
        timeout: 15000,
      });
      await record('DecisionView');
    },
  },
  {
    title: 'system and cleanup',
    views: ['SystemView', 'CleanupView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'system', locale);
    },
    async walk(page, record) {
      await page.goto('/system');
      await expect(page.getByTestId('system-view')).toBeVisible();
      await expect(page.locator('[data-testid="system-view"] .card').first()).toBeVisible({
        timeout: 15000,
      });
      await record('SystemView');

      const review = page.getByRole('button', { name: LABELS.review });
      await expect(review).toBeVisible();
      await review.click();
      await expect(page.getByTestId('cleanup-view')).toBeVisible();
      // The loading placeholder would be recorded as the view; the cleanup's own content is not.
      await expect(page.locator('.cleanup-loading')).toHaveCount(0, { timeout: 15000 });
      await record('CleanupView');
    },
  },
  {
    title: 'settings and designer',
    views: ['SettingsView', 'BrowserSettingsView', 'ProcessDesigner'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'designer', locale);
    },
    async walk(page, record) {
      await page.goto('/settings');
      await expect(page.getByTestId('settings-view')).toBeVisible();
      await expect(page.getByTestId('settings-panel-setup')).toBeVisible();
      // The setup panel carries the aspects and the forms; its loading line is not the page's text.
      await expect(page.locator('.loading-text')).toHaveCount(0, { timeout: 15000 });
      await record('SettingsView');

      await page.goto('/settings?tab=browser');
      await expect(page.getByTestId('settings-view')).toBeVisible();
      await expect(page.getByTestId('browser-settings')).toBeVisible();
      await expect(page.getByTestId('browser-settings').getByRole('group').first()).toBeVisible();
      await record('BrowserSettingsView');

      await page.goto('/settings');
      await expect(page.getByTestId('settings-view')).toBeVisible();
      await page.getByTestId('open-designer-btn').click();
      await expect(page.getByTestId('process-designer')).toBeVisible();
      await expect(page.getByTestId('designer-title')).toBeVisible();
      await expect(page.getByTestId('workflow-text')).not.toHaveValue('', { timeout: 15000 });
      const paletteOpen = page.getByTestId('panel-open');
      if (await paletteOpen.isVisible()) {
        await paletteOpen.click();
      }
      // All three tabs of the panel are audited under the one view, each in its own state.
      await expect(page.getByTestId('panel-units')).toBeVisible();
      await record('ProcessDesigner');
      await page.locator('#designer-tab-blocks').click();
      await expect(page.getByTestId('block-palette')).toBeVisible();
      await record('ProcessDesigner');
      await page.locator('#designer-tab-about').click();
      await expect(page.getByTestId('panel-about')).toBeVisible();
      await record('ProcessDesigner');
    },
  },
  {
    title: 'project explorer and project onboarding',
    views: ['ProjectExplorerView', 'ProjectOnboardingView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'projects', locale);
      await gotoInLocale(page, locale, '/projects');
    },
    async walk(page, record) {
      await expect(page.getByTestId('project-explorer-view')).toBeVisible();
      await expect(page.getByTestId('section-all-projects')).toBeVisible({ timeout: 15000 });
      await record('ProjectExplorerView');

      const add = page.getByTestId('add-project-btn');
      await expect(add).toBeVisible();
      await add.click();
      await expect(page).toHaveURL(/\/projects\/onboarding$/);
      await expect(page.getByTestId('project-onboarding-view')).toBeVisible();
      await expect(
        page.getByTestId('project-onboarding-view').locator('h1.project-onboarding__title'),
      ).toBeVisible();
      await expect(page.getByTestId('project-checkout-step')).toBeVisible({ timeout: 15000 });
      await record('ProjectOnboardingView');
    },
  },
  {
    title: 'start and recipe ready',
    views: ['StartView', 'RecipeReadyView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'start', locale);
    },
    async walk(page, record) {
      await openProjectOverview(page, 'pm-mcp-clients');
      await page.getByRole('button', { name: LABELS.startPlan }).click();
      await expect(page.getByTestId('start-view')).toBeVisible();
      await expect(page.getByTestId('start-loading')).toHaveCount(0, { timeout: 15000 });
      await record('StartView');

      await page.getByTestId('choose-recipe').click();
      await page.getByTestId('recipe-choose-code-review').click();
      await page.getByTestId('recipe-continue').click();
      await expect(page.getByTestId('recipe-ready')).toBeVisible();
      await record('RecipeReadyView');
    },
  },
  {
    title: 'decomposition review',
    views: ['DecompositionReviewView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'start', locale);
    },
    async walk(page, record) {
      await openProjectOverview(page, 'pm-mcp-clients');
      await page.getByRole('button', { name: LABELS.startEpic }).click();
      await expect(page.getByTestId('start-view')).toBeVisible({ timeout: 15000 });
      await expect(page.getByTestId('start-loading')).toHaveCount(0, { timeout: 15000 });
      if (await page.getByTestId('choose-sources').isVisible()) {
        await page.getByTestId('choose-sources').click();
      } else if (await page.getByTestId('epic-adopt').isVisible()) {
        await page.getByTestId('adopt-new').click();
      }
      await expect(page.getByTestId('source-list')).toBeVisible({ timeout: 15000 });
      await addDescription(page, 'Relay hardening');
      await continueAndStart(page);

      const decompose = page.getByTestId('started-decompose');
      await expect(decompose).toBeVisible();
      await decompose.click();
      await expect(page.getByTestId('decomposition-review')).toBeVisible();
      await expect(
        page.getByTestId('decomposition-review').getByTestId('decomposition-title'),
      ).toBeVisible();
      await expect(page.getByTestId('agree-commit')).toBeVisible({ timeout: 15000 });
      await record('DecompositionReviewView');
    },
  },
  {
    title: 'epic adopt',
    views: ['EpicAdoptView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'start-epic-adopt', locale);
      await gotoInLocale(page, locale, '/entries/ent-7a2e4f01');
    },
    async walk(page, record) {
      await expect(page.getByTestId('start-view')).toBeVisible();
      await expect(page.getByTestId('epic-adopt')).toBeVisible();
      await expect(page.getByTestId('epic-adopt').getByTestId('adopt-new')).toBeVisible();
      await record('EpicAdoptView');
    },
  },
  {
    title: 'onboarding',
    views: ['OnboardingView'],
    async open(page, request, locale) {
      await switchScenario(request, 'onboarding');
      await page.goto('/');
      await startAsAskedBrowser(page);
      await storeLocale(page, locale);
      await page.goto('/pair#code=KXQB-MRTN');
      await waitForApp(page);
    },
    async walk(page, record) {
      await expect(page).toHaveURL(/\/onboarding$/);
      await expect(page.getByTestId('onboarding-view')).toBeVisible();
      await expect(page.getByTestId('steps-overview')).toBeVisible({ timeout: 15000 });
      await record('OnboardingView');
    },
  },
  {
    title: 'pairing',
    views: ['PairingView'],
    async open(page, request, locale) {
      await switchScenario(request, 'web-pairing');
      await page.goto('/');
      await page.evaluate(() => localStorage.clear());
      await storeLocale(page, locale);
      await page.goto('/pair');
      await waitForApp(page);
    },
    async walk(page, record) {
      await expect(page.getByTestId('pairing-view')).toBeVisible();
      await expect(page.getByTestId('pairing-view').locator('h1.pair-card__title')).toBeVisible();
      await record('PairingView');
    },
  },
  {
    title: 'first call',
    views: ['FirstCallView'],
    async open(page, request, locale) {
      await switchScenario(request, 'paired-devices');
      await page.goto('/');
      await page.evaluate(() => localStorage.clear());
      // The browser keeps its language and is asked for its theme alone.
      await storeLocale(page, locale);
      await page.goto(`/pair#code=${await openPairingCode(request)}`);
      await waitForApp(page);
    },
    async walk(page, record) {
      await expect(page.getByTestId('first-call-view').getByRole('radio').first()).toBeVisible();
      await record('FirstCallView');
    },
  },
  {
    title: 'listener off',
    views: ['ListenerOffView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'paired-devices', locale);
    },
    async walk(page, record) {
      await expect(async () => {
        await page.evaluate(async () => {
          const { runtimeStore } = await import('/src/lib/stores/runtime.ts');
          runtimeStore.update((state) => ({
            ...state,
            isPaired: true,
            isRevoked: false,
            isListenerClosed: true,
            currentRoute: 'listener-off',
          }));
        });
        await expect(page.getByTestId('listener-off-view')).toBeVisible({ timeout: 1000 });
      }).toPass({ timeout: 15000 });
      await expect(
        page.getByTestId('listener-off-view').locator('h1.listener-off__title'),
      ).toBeVisible();
      await record('ListenerOffView');
    },
  },
  {
    title: 'runtime not reachable',
    views: ['UnreachableView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'fully-onboarded', locale);
    },
    async walk(page, record) {
      await makeRuntimeUnreachable(page);
      await record('UnreachableView');
    },
  },
  {
    title: 'stopped',
    views: ['StoppedView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'fully-onboarded', locale);
    },
    async walk(page, record) {
      await stopRuntimeInStore(page);
      await record('StoppedView');
    },
  },
  {
    title: 'an address that leads nowhere',
    views: ['NowhereView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'fully-onboarded', locale);
      await gotoInLocale(page, locale, '/no/such/page');
    },
    async walk(page, record) {
      await expect(page.getByTestId('nowhere-view')).toBeVisible();
      await record('NowhereView');
    },
  },
  {
    title: 'epic decomposition',
    views: ['EpicDecompositionView'],
    async open(page, request, locale) {
      await pairInLocale(page, request, 'decomposition', locale);
      await gotoInLocale(
        page,
        locale,
        '/epics/relay-hardening/decomposition?project=pm-mcp-clients',
      );
    },
    async walk(page, record) {
      await expect(page.getByTestId('epic-decomposition')).toBeVisible();
      await expect(page.getByTestId('decomposition-title')).toBeVisible({ timeout: 15000 });
      await record('EpicDecompositionView');
    },
  },
];

/**
 * The elements exempt from the contrast audit.
 *
 * Every entry names the selector it exempts and the reason the pair behind it cannot meet the
 * WCAG threshold. The list is empty: the audit judges every text and state pair the views render.
 * An entry without a reason fails the guard test below, so a future exemption cannot stay silent.
 */
export const CONTRAST_ALLOWLIST = [];

/**
 * @param failure one contrast failure of the audit
 * @returns whether an allowlist entry that states its reason exempts the failure
 */
function isExempt(failure) {
  return CONTRAST_ALLOWLIST.some(
    (entry) =>
      typeof entry.selector === 'string' &&
      entry.selector.trim().length > 0 &&
      typeof entry.reason === 'string' &&
      entry.reason.trim().length > 0 &&
      failure.selector.includes(entry.selector),
  );
}

async function auditView(page, testInfo, { view, theme, viewport }, options = {}) {
  auditedViews.add(view);
  try {
    let recorded = [];
    if (fs.existsSync(AUDIT_CACHE_FILE)) {
      recorded = JSON.parse(fs.readFileSync(AUDIT_CACHE_FILE, 'utf8'));
    }
    if (!recorded.includes(view)) {
      recorded.push(view);
      fs.writeFileSync(AUDIT_CACHE_FILE, JSON.stringify(recorded));
    }
  } catch {
    // Non-fatal cache write
  }
  const result = await auditViewContrast(page, testInfo, { view, theme, viewport }, options);
  const failures = result.failures.filter((failure) => !isExempt(failure));
  expect(failures).toEqual([]);
  return result;
}

/**
 * How long the dev server may take to serve the app for the first time. It compiles the app at its
 * first request, which on a machine under load takes longer than a test's own limit.
 */
const COLD_SERVER_TIMEOUT_MS = 120000;

test.describe('Theme Readability and Contrast Audit Matrix', () => {
  // The audit is the first to ask the dev server of a run of its own (`npm run test:theme`). The
  // first request pays for the compilation of the app, and that wait is no part of what the first
  // browser test measures: it is paid here, once, under a limit of its own. The app renders in the
  // browser only (`ssr = false`), so an element with a test id says that it was compiled and ran.
  test.beforeAll(async ({ browser }) => {
    test.setTimeout(COLD_SERVER_TIMEOUT_MS);
    const page = await browser.newPage();
    try {
      await page.goto(BASE_URL, { timeout: COLD_SERVER_TIMEOUT_MS });
      await expect(page.locator('[data-testid]').first()).toBeAttached({
        timeout: COLD_SERVER_TIMEOUT_MS,
      });
    } finally {
      await page.close();
    }
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup
    }
  });

  const THEMES = ['light', 'dark'];
  const VIEWPORTS = [
    { name: 'desktop', width: 1280, height: 800 },
    { name: 'mobile', width: 375, height: 667 },
    { name: 'narrow', width: 320, height: 568 },
  ];

  test('every contrast allowlist entry carries its selector and its reason', () => {
    const incomplete = CONTRAST_ALLOWLIST.filter(
      (entry) =>
        typeof entry.selector !== 'string' ||
        entry.selector.trim().length === 0 ||
        typeof entry.reason !== 'string' ||
        entry.reason.trim().length === 0,
    );

    expect(incomplete).toEqual([]);
  });

  for (const theme of THEMES) {
    test.describe(`Reported Flow: Findings Review ("Prüfen") in ${theme} mode`, () => {
      for (const vp of VIEWPORTS) {
        test(`exact flow on ${vp.name} (${vp.width}x${vp.height})`, async ({
          page,
          request,
        }, testInfo) => {
          await page.setViewportSize({ width: vp.width, height: vp.height });
          await switchScenario(request, 'running-work');
          await pair(page, request);
          await setTheme(page, theme);

          // 1. Overview page
          await page.goto('/overview');
          await expect(page.locator('.overview')).toBeVisible();
          // The flow needs some plan card on screen; which plan it is does not matter. In one
          // column the list of the lens stands alone until a project is chosen.
          await showPlanCards(page);

          // 2. Switch to by epic
          const byEpicBtn = page.getByRole('radio', { name: /by epic/i });
          await byEpicBtn.click();
          const epicCard = page.getByTestId('epic-card').first();
          await expect(epicCard).toBeVisible();

          // 3. Open epic
          await epicCard.locator('.epic-card__row .row-link__title').click();
          await expect(page.getByTestId('epic-view')).toBeVisible();

          // 4. Open the Reviews tab and assert the findings review button ("Review" / "Prüfen")
          await page.getByRole('tab', { name: /Reviews|Prüfungen/ }).click();
          const reviewBtn = page.getByTestId('open-findings-review');
          await expect(reviewBtn).toBeVisible();

          // Audit epic page contrast
          const { failures: epicFailures, all: epicElements } = await auditViewContrast(
            page,
            testInfo,
            { view: 'EpicView', theme, viewport: vp },
          );
          expect(epicFailures).toEqual([]);

          // Specifically check review button contrast >= 4.5:1
          const btnAudit = epicElements.find((r) => r.selector.includes('open-findings-review'));
          expect(btnAudit).toBeDefined();
          expect(btnAudit?.passed).toBe(true);
          expect(btnAudit?.ratio).toBeGreaterThanOrEqual(4.5);

          // Capture screenshot of epic view
          await page.screenshot({
            path: `test-results/theme-epic-${theme}-${vp.name}.png`,
            fullPage: false,
          });

          // 5. Open Findings Review Modal
          await reviewBtn.click();
          const modal = page.getByTestId('review-modal');
          await expect(modal).toBeVisible();

          // Audit modal contrast
          const { failures: modalFailures } = await auditViewContrast(page, testInfo, {
            view: 'FindingsReviewModal',
            theme,
            viewport: vp,
          });
          expect(modalFailures).toEqual([]);

          // Capture screenshot of review modal
          await page.screenshot({
            path: `test-results/theme-modal-${theme}-${vp.name}.png`,
            fullPage: false,
          });

          // Close modal
          await page.getByTestId('review-close').click();
          await expect(modal).not.toBeVisible();
        });
      }
    });

    for (const vp of VIEWPORTS) {
      test.describe(`Core Views Contrast Audit Matrix (${theme} / ${vp.name})`, () => {
        test.beforeEach(async ({ page }) => {
          await page.setViewportSize({ width: vp.width, height: vp.height });
        });

        test(`Overview (by plan & by epic) in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'running-work');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/overview');
          await expect(page.locator('.overview')).toBeVisible();

          // In one column the list of the lens stands alone until a project is chosen
          // (`navigation.adoc#phone`): that state is audited too, then the first project is chosen.
          const byPlanRadio = page.getByRole('radio', { name: /by plan/i });
          await expect(
            byPlanRadio.or(page.locator('[data-testid^="project-row-"]').first()).first(),
          ).toBeVisible();
          if (!(await byPlanRadio.isVisible())) {
            await auditView(page, testInfo, { view: 'OverviewView', theme, viewport: vp });
          }
          await showPlanCards(page);

          // Audit by-plan
          await byPlanRadio.click();
          await auditView(page, testInfo, { view: 'OverviewView', theme, viewport: vp });

          // Audit by-epic
          const byEpicRadio = page.getByRole('radio', { name: /by epic/i });
          await byEpicRadio.click({ force: true });
          await auditView(page, testInfo, { view: 'OverviewView', theme, viewport: vp });
        });

        test(`PlanView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'plan-view');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/overview');
          await expect(page.locator('.overview')).toBeVisible();

          // The audit is of the plan view itself, so any plan serves it.
          await openAnyPlan(page);
          await auditView(page, testInfo, { view: 'PlanView', theme, viewport: vp });
        });

        test(`InboxView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'running-work');
          await pair(page, request);

          await page.goto('/?lens=waits');
          await expect(page.getByTestId('inbox-view')).toBeVisible();
          await expect(page.getByTestId('inbox-row').first()).toBeVisible({ timeout: 15000 });
          // The theme is applied after the navigation: it writes the current document.
          await setTheme(page, theme);

          await auditView(page, testInfo, { view: 'InboxView', theme, viewport: vp });
        });

        test(`EpicView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'running-work');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/overview');
          await expect(page.locator('.overview')).toBeVisible();
          await showPlanCards(page);

          const byEpicRadio = page.getByRole('radio', { name: /by epic/i });
          await byEpicRadio.click({ force: true });
          const epicCard = page.getByTestId('epic-card').first();
          await expect(epicCard).toBeVisible();
          await epicCard.locator('.epic-card__row .row-link__title').click();

          await expect(page.getByTestId('epic-view')).toBeVisible();
          await auditView(page, testInfo, { view: 'EpicView', theme, viewport: vp });
        });

        test(`ReportsView and CompletionReport in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'reports');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/reports');
          await expect(page.locator('.reports-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'ReportsView', theme, viewport: vp });

          // Open and audit CompletionReportView without silent skips
          const planCard = page.locator('.report-card', { hasText: 'fix-relay' });
          await expect(planCard).toBeVisible();
          const detailBtn = planCard.getByTestId('report-details');
          await expect(detailBtn).toBeVisible();
          await detailBtn.click();
          await expect(page.locator('.completion-report')).toBeVisible();

          await auditView(page, testInfo, { view: 'CompletionReportView', theme, viewport: vp });
        });

        test(`DecisionsView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'decisions');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/decisions');
          await expect(page.locator('.decisions-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'DecisionView', theme, viewport: vp });
        });

        test(`SystemView and CleanupView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'system');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/system');
          await expect(page.getByTestId('system-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'SystemView', theme, viewport: vp });

          // Navigate to CleanupView and audit it without silent skips
          const reviewBtn = page.getByRole('button', { name: /Review…/i });
          await expect(reviewBtn).toBeVisible();
          await reviewBtn.click();
          await expect(page.getByTestId('cleanup-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'CleanupView', theme, viewport: vp });
        });

        test(`SettingsView (access and setup) in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'designer');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/settings');
          await expect(page.getByTestId('settings-view')).toBeVisible();
          await page.getByRole('tab').nth(1).click();

          await auditView(page, testInfo, { view: 'SettingsView', theme, viewport: vp });

          await page.getByRole('tab').nth(0).click();
          await expect(page.getByTestId('settings-panel-setup')).toBeVisible();

          await auditView(page, testInfo, { view: 'SettingsView (setup)', theme, viewport: vp });
        });

        test(`BrowserSettingsView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'designer');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/settings?tab=browser');
          await expect(page.getByTestId('settings-view')).toBeVisible();
          await expect(page.getByTestId('browser-settings')).toBeVisible();

          await auditView(page, testInfo, { view: 'BrowserSettingsView', theme, viewport: vp });
        });

        test(`ProcessDesigner in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'designer');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/settings');
          await expect(page.getByTestId('settings-view')).toBeVisible();
          await page.getByTestId('open-designer-btn').click();
          await expect(page.getByTestId('process-designer')).toBeVisible();

          await auditView(page, testInfo, { view: 'ProcessDesigner', theme, viewport: vp });
        });

        test(`ProjectExplorerView and ProjectOnboardingView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'projects');
          await pair(page, request);

          await page.goto('/projects');
          await setTheme(page, theme);
          await expect(page.getByTestId('project-explorer-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'ProjectExplorerView', theme, viewport: vp });

          const addBtn = page.getByTestId('add-project-btn');
          await expect(addBtn).toBeVisible();
          await addBtn.click();
          await expect(page).toHaveURL(/\/projects\/onboarding$/);
          await expect(page.getByTestId('project-onboarding-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'ProjectOnboardingView', theme, viewport: vp });
        });

        test(`StartView and RecipeReadyView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'start');
          await pair(page, request);
          await setTheme(page, theme);

          await openProject(page, 'pm-mcp-clients');
          await page.getByRole('button', { name: 'Start the plan' }).click();
          await expect(page.getByTestId('start-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'StartView', theme, viewport: vp });

          await page.getByTestId('choose-recipe').click();
          await page.getByTestId('recipe-choose-code-review').click();
          await page.getByTestId('recipe-continue').click();
          await expect(page.getByTestId('recipe-ready')).toBeVisible();

          await auditView(page, testInfo, { view: 'RecipeReadyView', theme, viewport: vp });
        });

        test(`DecompositionReviewView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'start');
          await pair(page, request);
          await setTheme(page, theme);

          await openProject(page, 'pm-mcp-clients');
          await openStartSources(page, 'epic');
          await addDescription(page, 'Relay hardening');
          await continueAndStart(page);

          const decomposeBtn = page.getByTestId('started-decompose');
          await expect(decomposeBtn).toBeVisible();
          await decomposeBtn.click();
          await expect(page.getByTestId('decomposition-review')).toBeVisible();

          await auditView(page, testInfo, { view: 'DecompositionReviewView', theme, viewport: vp });
        });

        test(`EpicAdoptView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'start-epic-adopt');
          await pair(page, request);

          await page.goto('/entries/ent-7a2e4f01');
          await setTheme(page, theme);
          await expect(page.getByTestId('start-view')).toBeVisible();
          await expect(page.getByTestId('epic-adopt')).toBeVisible();

          await auditView(page, testInfo, { view: 'EpicAdoptView', theme, viewport: vp });
        });

        test(`OnboardingView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'onboarding');
          await page.goto('/');
          await startAsAskedBrowser(page);
          await page.goto('/pair#code=KXQB-MRTN');
          await setTheme(page, theme);

          await expect(page).toHaveURL(/\/onboarding$/);
          await expect(page.getByTestId('onboarding-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'OnboardingView', theme, viewport: vp });
        });

        test(`PairingView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'web-pairing');
          await page.goto('/');
          await page.evaluate(() => localStorage.clear());
          await page.goto('/pair');
          await setTheme(page, theme);

          await expect(page.getByTestId('pairing-view')).toBeVisible();

          await auditView(page, testInfo, { view: 'PairingView', theme, viewport: vp });
        });

        test(`PairingView with its reason in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'paired-devices');
          await pair(page, request);
          await setTheme(page, theme);

          await page.goto('/settings');
          await expect(page.locator('.settings-view')).toBeVisible();
          await page.getByRole('tab').nth(1).click();

          const row = page.getByTestId('device-row-dev-1');
          await row.getByTestId('action-bar-overflow').click();
          const revokeBtn = row.getByTestId('action-revoke');
          await expect(revokeBtn).toBeVisible();
          await revokeBtn.click();

          const dialog = page.getByTestId('confirm-dialog');
          await expect(dialog).toBeVisible();
          const confirmBtn = page.getByTestId('confirm-dialog-confirm');
          await confirmBtn.click();

          await expect(page.getByTestId('revoked-reason')).toBeVisible();
          await auditView(page, testInfo, { view: 'PairingView', theme, viewport: vp });
        });

        test(`FirstCallView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'paired-devices');
          await page.goto('/');
          await page.evaluate(() => localStorage.clear());
          await page.goto(`/pair#code=${await openPairingCode(request)}`);
          await expect(page.getByTestId('first-call-view')).toBeVisible();
          await page.getByTestId(`first-theme-${theme}`).click();
          await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
          // The page applied the theme itself; this waits until its colours have changed over.
          await setTheme(page, theme);

          await auditView(page, testInfo, { view: 'FirstCallView', theme, viewport: vp });
        });

        test(`ListenerOffView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'paired-devices');
          await pair(page, request);

          await page.evaluate(async () => {
            const { runtimeStore } = await import('/src/lib/stores/runtime.ts');
            runtimeStore.update((s) => ({
              ...s,
              isPaired: true,
              isRevoked: false,
              isListenerClosed: true,
              currentRoute: 'listener-off',
            }));
          });

          await setTheme(page, theme);
          await expect(page.getByTestId('listener-off-view')).toBeVisible();
          await auditView(page, testInfo, { view: 'ListenerOffView', theme, viewport: vp });
        });

        test(`UnreachableView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'fully-onboarded');
          await pair(page, request);
          await setTheme(page, theme);

          await makeRuntimeUnreachable(page);
          await auditView(page, testInfo, { view: 'UnreachableView', theme, viewport: vp });
        });

        test(`StoppedView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'fully-onboarded');
          await pair(page, request);
          await setTheme(page, theme);

          await stopRuntimeInStore(page);
          await auditView(page, testInfo, { view: 'StoppedView', theme, viewport: vp });
        });

        test(`NowhereView in ${theme} (${vp.name})`, async ({ page, request }, testInfo) => {
          await switchScenario(request, 'fully-onboarded');
          await pair(page, request);
          await page.goto('/no/such/page');
          await setTheme(page, theme);

          await expect(page.getByTestId('nowhere-view')).toBeVisible();
          await auditView(page, testInfo, { view: 'NowhereView', theme, viewport: vp });
        });

        test(`EpicDecompositionView in ${theme} (${vp.name})`, async ({
          page,
          request,
        }, testInfo) => {
          await switchScenario(request, 'decomposition');
          await pair(page, request);

          await page.goto('/epics/relay-hardening/decomposition?project=pm-mcp-clients');
          await setTheme(page, theme);
          await expect(page.getByTestId('epic-decomposition')).toBeVisible();

          await auditView(page, testInfo, { view: 'EpicDecompositionView', theme, viewport: vp });
        });
      });
    }
  }

  test.describe('Identity marks on the components page', () => {
    /** The ten identity hues of components-identity.adoc, Identity Colours. */
    const IDENTITY_HUES = [
      'indigo',
      'ocean',
      'lagoon',
      'pine',
      'moss',
      'ochre',
      'rust',
      'brick',
      'plum',
      'slate',
    ];

    /**
     * Measures the letter contrast of every identity mark and epic tone in one theme's fixture.
     *
     * @param {import('@playwright/test').Page} page the page of the running app
     * @param {'light' | 'dark'} theme the theme section to read
     * @returns {Promise<Array<{ hue: string, tone: string | null, ratio: number }>>} one row per mark
     */
    async function measureIdentityMarks(page, theme) {
      return page.evaluate((activeTheme) => {
        const section = document.querySelector(
          `section[data-theme="${activeTheme}"] [data-testid="identity-marks"]`,
        );
        if (!section) return [];

        /**
         * @param {string} colour a computed rgb() or rgba() colour
         * @returns {[number, number, number] | null} the three 0..255 channels, or null when the colour is not opaque
         */
        function channels(colour) {
          const match = colour.match(/rgba?\(([^)]+)\)/);
          if (!match) return null;
          const components = match[1]
            .split(/[,\s/]+/)
            .filter(Boolean)
            .map(Number);
          if (components.length < 3) return null;
          const alpha = components.length >= 4 ? components[3] : 1;
          if (alpha < 1) return null;
          return [components[0], components[1], components[2]];
        }

        /** @param {number} channel a 0..255 sRGB channel @returns the linear-light channel */
        function linear(channel) {
          const value = channel / 255;
          return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
        }

        /** @param {[number, number, number]} rgb @returns the WCAG relative luminance */
        function luminance([r, g, b]) {
          return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b);
        }

        /** @param {[number, number, number]} first @param {[number, number, number]} second @returns the contrast ratio */
        function ratio(first, second) {
          const a = luminance(first);
          const b = luminance(second);
          return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
        }

        const rows = [];
        for (const mark of section.querySelectorAll(
          '.identity-mark:not(.identity-mark--refused), .epic-mark:not(.epic-mark--refused)',
        )) {
          const epic = mark.classList.contains('epic-mark');
          const tile = epic ? mark.querySelector('.epic-mark__front') : mark;
          const letters = mark.querySelector('.identity-mark__letters, .epic-mark__letters');
          if (!tile || !letters) continue;
          const foreground = channels(window.getComputedStyle(letters).color);
          const background = channels(window.getComputedStyle(tile).backgroundColor);
          if (!foreground || !background) continue;
          rows.push({
            hue: mark.getAttribute('data-hue'),
            tone: epic ? mark.getAttribute('data-tone') : null,
            ratio: Math.round(ratio(foreground, background) * 100) / 100,
          });
        }
        return rows;
      }, theme);
    }

    for (const theme of ['light', 'dark']) {
      test(`covers every identity fill and every epic tone in the ${theme} section`, async ({
        page,
        request,
      }) => {
        test.setTimeout(120_000);
        await page.setViewportSize({ width: 1440, height: 900 });
        await switchScenario(request, 'running-work');
        await pair(page, request);
        await page.goto('/dev/components');
        await setTheme(page, theme);
        const fixture = page.locator(
          `section[data-theme="${theme}"] [data-testid="identity-marks"]`,
        );
        await expect(fixture).toBeVisible({ timeout: 30_000 });
        await expect(
          fixture.locator('.identity-mark__letters, .epic-mark__letters').first(),
        ).toBeVisible({ timeout: 30_000 });

        const rows = await measureIdentityMarks(page, theme);
        const fills = new Set(rows.filter((row) => row.tone === null).map((row) => row.hue));
        const tones = new Set(
          rows.filter((row) => row.tone !== null).map((row) => `${row.hue}:${row.tone}`),
        );
        expect([...fills].sort()).toEqual([...IDENTITY_HUES].sort());
        expect([...tones].sort()).toEqual(
          IDENTITY_HUES.flatMap((hue) => [1, 2, 3, 4, 5, 6].map((tone) => `${hue}:${tone}`)).sort(),
        );

        const fillFailures = rows.filter((row) => row.tone === null && row.ratio < 4.71);
        const toneFailures = rows.filter((row) => row.tone !== null && row.ratio < 5.66);
        expect(fillFailures, `identity fill contrast below 4.71:1 in ${theme}`).toEqual([]);
        expect(toneFailures, `epic tone contrast below 5.66:1 in ${theme}`).toEqual([]);

        const favicon = fixture.getByTestId('identity-favicon');
        await expect(favicon).toBeVisible({ timeout: 30_000 });
        await expect(favicon.locator('img')).toHaveAttribute('width', '16');
      });
    }
  });

  test.describe('Text Guard', () => {
    test('every declared view is reached by exactly one journey', () => {
      const reached = GUARD_JOURNEYS.flatMap((journey) => journey.views);
      expect(reached.slice().sort()).toEqual(DECLARED_VIEWS.slice().sort());
    });

    test('the guard covers every locale the application declares', () => {
      const source = fs.readFileSync(
        path.resolve(__dirname, '../../pm-web-app/src/lib/i18n/index.ts'),
        'utf8',
      );
      const declaration = source.match(/export const LOCALES\s*=\s*\[([^\]]+)\]/);
      expect(
        declaration,
        'the application declares its interface locales as `export const LOCALES = [...]`',
      ).not.toBeNull();
      // Every element counts, and each is a quoted name: a constant named `en` that holds another
      // language would read as the language `en` once its quotes were assumed.
      const elements = declaration[1]
        .split(',')
        .map((element) => element.trim())
        .filter((element) => element !== '');
      const quoted = /^(['"])([A-Za-z-]+)\1$/;
      expect(
        elements.filter((element) => !quoted.test(element)),
        'every element of `LOCALES` is a quoted name of a language',
      ).toEqual([]);
      const declared = elements.map((element) => element.replace(quoted, '$2'));
      expect(GUARD_LOCALES.slice().sort()).toEqual(declared.sort());
    });

    for (const locale of GUARD_LOCALES) {
      test.describe(`collected interface text in ${locale}`, () => {
        for (const journey of GUARD_JOURNEYS) {
          test(`${journey.title} (${locale})`, async ({ page, request }) => {
            await page.setViewportSize({ width: 1440, height: 900 });
            await journey.open(page, request, locale);
            const located = {};
            await journey.walk(page, async (view) => {
              const found = await collectTextGuardViolations(page, { locale });
              located[view] = [...(located[view] ?? []), ...found];
              const listed =
                found.map((violation) => formatViolation(violation)).join(', ') || 'none';
              console.log(`[text-guard] ${view} (${locale}): ${found.length} - ${listed}`);
            });
            expect(Object.keys(located).sort()).toEqual(journey.views.slice().sort());
            assertNoGuardViolations(located, locale);
          });
        }
      });
    }
  });

  test.describe('Accessibility audit (axe-core)', () => {
    /**
     * Every declared view is opened by the journey that already reaches it and audited where it
     * stands, so the audit runs on the same rendered page the text guard reads.
     */
    for (const journey of GUARD_JOURNEYS) {
      test(`${journey.title}`, async ({ page, request }) => {
        await page.setViewportSize({ width: 1440, height: 900 });
        await journey.open(page, request, 'de');
        const audited = {};
        await journey.walk(page, async (view) => {
          const { violations, failing } = await auditViewA11y(page);
          for (const violation of violations) {
            if (!failing.includes(violation)) {
              console.log(`[a11y] ${formatA11yViolation(view, violation)}`);
            }
          }
          audited[view] = [...(audited[view] ?? []), ...failing];
        });

        expect(Object.keys(audited).sort()).toEqual(journey.views.slice().sort());
        const failures = Object.entries(audited).flatMap(([view, violations]) =>
          violations.map((violation) => formatA11yViolation(view, violation)),
        );
        expect(failures, `serious accessibility issues found:\n${failures.join('\n')}`).toEqual([]);
      });
    }
  });

  test.describe('Accessibility audit of the command palette (axe-core)', () => {
    /** The two widths of the palette audit: the desktop and the phone. */
    const PALETTE_VIEWPORTS = [
      { name: 'desktop', width: 1440, height: 900 },
      { name: 'phone', width: 390, height: 844 },
    ];

    /** The four states the palette is opened in. */
    const PALETTE_STATES = ['empty field', 'results', 'no match', 'failed read'];

    /** The selector the palette audit stays inside. */
    const PALETTE_SELECTOR = '[data-testid="command-palette"]';

    /**
     * Opens the palette over the overview in one state.
     *
     * @param {import('@playwright/test').Page} page the page of the paired app
     * @param {string} state one entry of `PALETTE_STATES`
     */
    async function openPalette(page, state) {
      await page.goto('/overview');
      await expect(page.getByTestId('top-bar')).toBeVisible();
      await page.keyboard.press('Control+K');
      await expect(page.getByTestId('command-palette')).toBeVisible();

      const field = page.getByTestId('command-palette-field');
      if (state === 'empty field') {
        return;
      }
      if (state === 'failed read') {
        // The mock cannot serve a failing read, so the failure is put in the way of the read.
        await page.route('**/api/v1/find**', (route) =>
          route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: '{"error":"unavailable"}',
          }),
        );
      }
      await field.fill(state === 'results' ? 'relay' : 'relayy');
      if (state === 'results') {
        await expect(page.getByTestId('command-palette-match').first()).toBeVisible();
      } else if (state === 'no match') {
        await expect(page.getByTestId('command-palette-empty')).toBeVisible();
      } else {
        await expect(page.getByTestId('command-palette-retry')).toBeVisible();
      }
    }

    for (const locale of GUARD_LOCALES) {
      for (const viewport of PALETTE_VIEWPORTS) {
        for (const state of PALETTE_STATES) {
          test(`palette: ${state} in ${locale} at ${viewport.width}px`, async ({
            page,
            request,
          }) => {
            await page.setViewportSize({ width: viewport.width, height: viewport.height });
            await pairInLocale(page, request, 'fully-onboarded', locale);

            try {
              await openPalette(page, state);
              const { violations, failing } = await auditViewA11y(page, {
                include: PALETTE_SELECTOR,
              });
              const label = `command palette: ${state} (${locale}, ${viewport.name})`;
              for (const violation of violations) {
                if (!failing.includes(violation)) {
                  console.log(`[a11y] ${formatA11yViolation(label, violation)}`);
                }
              }
              const failures = failing.map((violation) => formatA11yViolation(label, violation));
              expect(
                failures,
                `serious accessibility issues found:\n${failures.join('\n')}`,
              ).toEqual([]);
            } finally {
              await page.unroute('**/api/v1/find**');
            }
          });
        }
      }
    }
  });

  test.describe('Declared View Coverage Guard', () => {
    test('all discovered views in src/lib/views/ are present and were audited', () => {
      expect(DECLARED_VIEWS.length).toBeGreaterThan(0);

      // Every discovered view must have been audited across the matrix execution
      let recorded = Array.from(auditedViews);
      try {
        if (fs.existsSync(AUDIT_CACHE_FILE)) {
          const fromFile = JSON.parse(fs.readFileSync(AUDIT_CACHE_FILE, 'utf8'));
          recorded = Array.from(new Set([...recorded, ...fromFile]));
        }
      } catch {
        // Fallback to in-memory set
      }
      const missingAudits = DECLARED_VIEWS.filter((v) => !recorded.includes(v));
      expect(missingAudits).toEqual([]);
    });
  });
});
