import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';
import { openAnyPlan, openPlan } from './helpers/plans.js';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import {
  STREAM_OFFLINE_NOTICE_TIMEOUT_MS,
  dropMockStream,
  restoreMockStream,
} from './helpers/mockRuntime.js';

/**
 * The web chrome, navigation and action advisories: the frame is a rail with three groups and a
 * top bar with the path, the search trigger and the machine pill; the brand opens the start page,
 * an action explains itself on hover only where the label does not already say it, and the
 * designer is reachable from the rail and from a plan.
 */
test.describe('Web chrome, navigation and action advisories', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'plan-view');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('keeps the connection status in the top bar and drops the full-width banner', async ({
    page,
  }) => {
    await expect(page.getByTestId('connection-status-banner')).toHaveCount(0);

    const badge = page.getByTestId('header-machine');
    await expect(badge).toBeVisible();
    const description = page.getByTestId('header-machine-connection');
    await expect(description).toHaveAttribute('data-connection-mode', /loopback|lan/);
    await expect(description).toContainText(/paired device/);
  });

  test('gives an action a hover advisory only where it adds something', async ({ page }) => {
    const brand = page.getByTestId('brand-home');
    await expect(brand).toHaveAttribute('title', /wherever you usually start/);
    await expect(brand).not.toHaveAttribute('title', 'Start page');

    // A text button whose label says it all carries no tooltip of its own.
    await expect(page.getByTestId('nav-projects-btn')).not.toHaveAttribute('title');
    await expect(page.getByTestId('nav-designer-btn')).not.toHaveAttribute('title');

    // Theme and language are asked at the first call and changed in the settings, never here.
    await expect(page.getByTestId('nav-rail').getByRole('radio')).toHaveCount(0);

    // No control repeats its own visible label on hover.
    const repeated = await page.locator('.app-header__actions button').evaluateAll((buttons) =>
      buttons
        .map((button) => ({
          title: (button.getAttribute('title') ?? '').trim(),
          label: (button.textContent ?? '').trim(),
        }))
        .filter(({ title, label }) => title.length > 0 && title === label),
    );
    expect(repeated).toEqual([]);

    await page.getByTestId('nav-projects-btn').click();
    await expect(page.locator('[data-testid^="project-row-"]').first()).toBeVisible();

    // The icon-only favourite control explains itself; the list's text buttons do not.
    await expect(page.locator('[data-testid^="star-btn-"]').first()).toHaveAttribute(
      'title',
      /favourite/,
    );
    await expect(page.locator('[data-testid^="add-plan-"]').first()).not.toHaveAttribute('title');
  });

  test('gives the plan actions an advisory that differs from their label', async ({ page }) => {
    await page.goto('/overview');
    // The advisories are the plan view's own, so any plan serves this test.
    await openAnyPlan(page);

    const jump = page.getByTestId('jump-btn');
    await expect(jump).toHaveAttribute('aria-label', 'Jump to now');
    await expect(jump).toHaveAttribute('title', /position that runs now/);
    await expect(jump).not.toHaveAttribute('title', /^jump to now$/i);
    await expect(page.getByTestId('back-btn')).toHaveCount(0);
  });

  test('keeps the chosen theme across a full load', async ({ page }) => {
    await page.goto('/settings?tab=browser');
    // The choice is this browser's, not the operating system's. The system preference is set
    // against the choice in each direction, so a start-up that follows the machine instead of the
    // stored choice fails here instead of passing by accident.
    await page.emulateMedia({ colorScheme: 'light' });
    await page.getByTestId('browser-theme-dark').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');

    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');

    await page.emulateMedia({ colorScheme: 'dark' });
    await page.getByTestId('browser-theme-light').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');

    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  });

  test('reaches This browser from the Settings destination and keeps light and German through a reload', async ({
    page,
  }) => {
    await page.getByTestId('nav-settings-btn').click();
    await expect(page).toHaveURL(/\/settings/);

    await page.getByRole('tab', { name: 'This browser' }).click();
    await expect(page).toHaveURL(/tab=browser/);

    // Dark first, so the light choice below is a real change and not the system default.
    await page.getByTestId('browser-theme-dark').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.getByTestId('browser-theme-light').click();
    await page.getByTestId('browser-language-de').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
    expect(await page.evaluate(() => localStorage.getItem('pm_theme'))).toBe('light');

    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
    await expect(page.getByRole('tab', { name: 'Dieser Browser' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
  });

  test('draws the project mark in the rail head at desktop width', async ({ page }) => {
    const rail = page.getByTestId('nav-rail');
    const mark = rail.getByTestId('brand-mark');
    await expect(mark).toBeVisible();
    await expect(mark).toHaveAttribute('aria-hidden', 'true');
    await expect(mark).toHaveAttribute('data-size', '28');
    await expect(mark).toHaveAttribute('data-rendering', 'colour');
    // The badge stands on the rail itself: no plate is drawn behind it.
    await expect(page.locator('.brand-mark-plate')).toHaveCount(0);
    await expect(page.getByTestId('brand-mark-plate')).toHaveCount(0);

    const box = await mark.boundingBox();
    expect(box).not.toBeNull();
    expect(box.width).toBeGreaterThanOrEqual(28);
    expect(box.height).toBeGreaterThanOrEqual(28);
  });

  test('shows the mark alone in the collapsed rail, named by the wordmark', async ({ page }) => {
    const rail = page.getByTestId('nav-rail');
    await page.getByTestId('rail-toggle').click();
    await expect(rail).toHaveClass(/nav-rail--collapsed/);

    try {
      const brand = rail.getByTestId('brand-home');
      await expect(brand).toBeVisible();
      await expect(brand.getByTestId('brand-mark')).toBeVisible();
      await expect(brand.getByTestId('brand-mark')).toHaveAttribute('data-size', '28');
      await expect(brand.getByTestId('brand-mark')).toHaveAttribute('data-rendering', 'colour');
      // The wordmark is not drawn beside the mark, yet it names the brand control.
      await expect(brand.locator('.nav-rail__title')).toBeHidden();
      await expect(brand).toHaveAccessibleName(/plan-marshall/);
    } finally {
      // The collapse is kept in the browser: the following tests start from the expanded rail.
      await page.getByTestId('rail-toggle').click();
      await expect(rail).not.toHaveClass(/nav-rail--collapsed/);
    }
  });

  test('opens the start page from the brand', async ({ page }) => {
    await page.goto('/reports');
    await expect(page.getByTestId('brand-home')).toBeVisible();

    await page.getByTestId('brand-home').click();

    // The start page is what waits (needs-and-find.adoc, The Start Page Is What Waits).
    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByTestId('inbox-view')).toBeVisible();
  });

  test('opens the designer from the rail and from a plan, keeping the project across a reload', async ({
    page,
  }) => {
    await page.getByTestId('nav-designer-btn').click();
    await expect(page.getByTestId('process-designer')).toBeVisible();
    await expect(page).toHaveURL(/\/designer$/);

    await page.goto('/overview');
    // The designer keeps the project of the plan it was opened from, so the test names it.
    await openPlan(page, 'Fix Relay Transport');

    await page.getByTestId('design-process-link').click();
    await expect(page).toHaveURL(/\/designer\?project=pm-mcp-clients$/);

    await page.reload();
    await expect(page.getByTestId('process-designer')).toBeVisible();
    await expect(page.getByTestId('designer-checked')).toContainText('pm-mcp-clients');
  });
});

test.describe('The app shell on fully-onboarded', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('draws three rail groups with the counts the header carried', async ({ page }) => {
    const rail = page.getByTestId('nav-rail');
    await expect(rail).toBeVisible();

    const groups = rail.getByTestId(/^rail-group-/);
    await expect(groups).toHaveCount(3);
    await expect(rail.getByTestId('rail-group-work')).toContainText('Work');
    await expect(rail.getByTestId('rail-group-records')).toContainText('Records');
    await expect(rail.getByTestId('rail-group-machine')).toContainText('Machine');

    // The counts are the ones the header carried before the shell: 3 open decisions and 5 unread
    // reports in this scenario.
    await expect(
      page.getByTestId('nav-decisions-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText('3');
    await expect(
      page.getByTestId('nav-reports-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText('5');
  });

  test('keeps the collapsed rail across a reload', async ({ page }) => {
    const rail = page.getByTestId('nav-rail');
    await expect(rail).not.toHaveClass(/nav-rail--collapsed/);

    await page.getByTestId('rail-toggle').click();
    await expect(rail).toHaveClass(/nav-rail--collapsed/);
    await expect(rail.getByTestId('nav-projects-btn')).toHaveAttribute('title', 'Projects');

    await page.reload();
    await expect(page.getByTestId('nav-rail')).toHaveClass(/nav-rail--collapsed/);
    await expect(page.getByTestId('nav-projects-btn')).toHaveAttribute('title', 'Projects');

    await page.getByTestId('rail-toggle').click();
    await expect(page.getByTestId('nav-rail')).not.toHaveClass(/nav-rail--collapsed/);
  });

  // README.adoc, The App Shell: the rail is as long as its destinations and fades below the last.
  test('ends the rail below its last destination, with the bear from 680 px height on', async ({
    page,
  }) => {
    const rail = page.getByTestId('nav-rail');
    /** @returns {Promise<object>} the rail's box, what it holds, and what closes it */
    const read = () =>
      rail.evaluate((element) => {
        const groups = element.querySelector('.nav-rail__groups');
        const last = element.querySelector('[data-testid="nav-settings-btn"]');
        const end = getComputedStyle(element, '::after');
        return {
          height: element.getBoundingClientRect().height,
          belowLast: element.getBoundingClientRect().bottom - last.getBoundingClientRect().bottom,
          room: groups.scrollHeight - groups.clientHeight,
          bear: end.backgroundImage.includes('url('),
          faint: Number(end.opacity),
          ground: getComputedStyle(element, '::before').maskImage,
        };
      });

    for (const locale of ['en', 'de']) {
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.setViewportSize({ width: 1440, height: 900 });
      await page.goto('/overview');
      await expect(page.getByTestId('overview-view')).toBeVisible();

      const tall = await read();
      expect(tall.belowLast).toBeCloseTo(208, 0);
      expect(tall.height).toBeLessThan(700);
      expect(tall.bear).toBe(true);
      expect(tall.faint).toBeLessThanOrEqual(0.18);
      expect(tall.ground).toContain('linear-gradient');

      // At the bear's lowest window every destination still stands without scrolling.
      await page.setViewportSize({ width: 1440, height: 680 });
      expect(await read()).toMatchObject({ bear: true, room: 0 });

      await page.setViewportSize({ width: 1440, height: 679 });
      const low = await read();
      expect(low.belowLast).toBeCloseTo(96, 0);
      expect(low.bear).toBe(false);
    }
  });

  test('scrolls the groups of the rail in a low window and keeps its head', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 400 });
    await page.goto('/overview');
    const rail = page.getByTestId('nav-rail');
    await expect(rail).toBeVisible();

    await page.getByTestId('nav-settings-btn').focus();

    await expect(page.getByTestId('nav-settings-btn')).toBeInViewport();
    await expect(page.getByTestId('brand-home')).toBeInViewport();
    await expect(page.getByTestId('rail-toggle')).toBeInViewport();
    const box = await rail.boundingBox();
    expect(box.y).toBe(0);
    expect(box.height).toBeLessThanOrEqual(400);
  });

  test('folds the rail from its head: at the end of the wordmark, below the icon once folded', async ({
    page,
  }) => {
    const brand = page.getByTestId('brand-home');
    const fold = page.getByTestId('rail-toggle');
    const brandBox = await brand.boundingBox();
    const foldBox = await fold.boundingBox();
    expect(foldBox.width).toBe(32);
    expect(foldBox.height).toBe(32);
    expect(foldBox.x).toBeGreaterThanOrEqual(brandBox.x + brandBox.width);
    expect(foldBox.y).toBeLessThan(brandBox.y + brandBox.height);

    await fold.click();
    await expect(page.getByTestId('nav-rail')).toHaveClass(/nav-rail--collapsed/);
    const folded = await fold.boundingBox();
    const icon = await brand.boundingBox();
    expect(folded.y).toBeGreaterThanOrEqual(icon.y + icon.height);
    expect(folded.x + folded.width).toBeLessThanOrEqual(64);
  });

  // WR2-287: the mark "! 18" covered the upper part of the icon of What waits.
  test('sets the counts of the folded rail outside their icons', async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);
    await expect(page.getByTestId('nav-decisions-btn-count')).toBeVisible();
    await page.getByTestId('rail-toggle').click();
    await expect(page.getByTestId('nav-rail')).toHaveClass(/nav-rail--collapsed/);

    const counts = page.getByTestId('nav-rail').locator('.nav-rail__count');
    expect(await counts.count()).toBeGreaterThan(0);
    const boxes = await counts.evaluateAll((elements) =>
      elements.map((element) => {
        const icon = element.closest('a').querySelector('[data-icon]').getBoundingClientRect();
        const count = element.getBoundingClientRect();
        return { count: count.toJSON(), icon: icon.toJSON() };
      }),
    );
    for (const { count, icon } of boxes) {
      expect(count.bottom).toBeLessThanOrEqual(icon.top);
      expect(count.left).toBeGreaterThanOrEqual(0);
      expect(count.right).toBeLessThanOrEqual(64);
    }
  });

  test('renders every route of the rail and the top bar inside the shell', async ({ page }) => {
    const routes = [
      { path: '/overview', view: '[data-testid="overview-view"]' },
      { path: '/plans/fix-relay', view: '[data-testid="plan-view"]' },
      { path: '/epics/relay-hardening', view: '[data-testid="epic-view"]' },
      { path: '/projects', view: '[data-testid="project-explorer-view"]' },
      { path: '/decisions', view: '.decisions-view' },
      { path: '/reports', view: '.reports-view' },
      { path: '/designer', view: '[data-testid="process-designer"]' },
      { path: '/system', view: '[data-testid="system-view"]' },
      { path: '/system/cleanup', view: '[data-testid="cleanup-view"]' },
      { path: '/settings', view: '[data-testid="settings-view"]' },
    ];

    for (const route of routes) {
      await page.goto(route.path);
      await expect.soft(page).toHaveURL(new RegExp(`${route.path}$`));
      await expect.soft(page.locator(route.view)).toBeVisible();
      await expect.soft(page.getByTestId('nav-rail')).toBeVisible();
      await expect.soft(page.getByTestId('top-bar')).toBeVisible();
    }
  });

  test('names where the person stands in the top bar', async ({ page }) => {
    await page.goto('/system/cleanup');
    const topBar = page.getByTestId('top-bar');
    await expect(topBar).toContainText('Machine');
    await expect(topBar).toContainText('System');
    await expect(topBar).toContainText('Cleanup');

    await page.goto('/plans/fix-relay');
    await expect(topBar).toContainText('Running work');
    await expect(topBar).toContainText('Fix Relay Transport');

    // WR2-292: a lens starts its own trail, without the group of the rail above it.
    for (const { path, name, kind } of [
      { path: '/projects', name: 'Projects', kind: 'project' },
      { path: '/decisions', name: 'Decisions', kind: 'decision' },
      { path: '/reports', name: 'Reports', kind: 'report' },
    ]) {
      await page.goto(path);
      const segments = page.getByTestId('breadcrumb').getByRole('listitem');
      await expect(segments).toHaveCount(1);
      await expect(segments).toContainText(name);
      await expect(segments.locator(`[data-kind="${kind}"]`)).toBeVisible();
    }
  });

  test('shows the bottom bar on the phone, with What waits first', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/overview');
    await expect(page.getByTestId('nav-rail')).toBeHidden();

    const bar = page.getByTestId('bottom-bar');
    await expect(bar).toBeVisible();
    // The three destinations are links; More opens the sheet and stays the bar's only button.
    await expect(bar.getByRole('link')).toHaveCount(3);
    await expect(bar.getByRole('button')).toHaveCount(1);
    const labels = await bar
      .locator('.bottom-bar__item')
      .evaluateAll((items) => items.map((item) => (item.textContent ?? '').trim()));
    expect(labels[0]).toContain('What waits');
    expect(labels[1]).toContain('Running work');
    expect(labels[2]).toContain('Decisions');
    expect(labels[3]).toContain('More');

    // The reports moved into the More sheet, so More carries their unread count.
    await expect(
      page.getByTestId('bottom-more-count').locator('[aria-hidden="true"]'),
    ).toHaveText('5');

    // Opening More shows the destinations the sheet carries, including Reports.
    await page.getByTestId('bottom-more').click();
    await expect(page.getByTestId('sheet-reports')).toBeVisible();
  });
});

test.describe('The command palette', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('opens the first match for a name with Ctrl+K, the name, and Enter', async ({ page }) => {
    await page.goto('/overview');
    const palette = page.getByTestId('command-palette');
    const field = page.getByTestId('command-palette-field');

    // The search button of the top bar is no longer disabled and opens the panel.
    const trigger = page.getByTestId('search-trigger');
    await expect(trigger).toBeEnabled();
    await trigger.click();
    await expect(palette).toBeVisible();
    await expect(field).toBeFocused();

    // The panel is modal: Tab walks its own controls and never reaches the page behind it.
    await page.keyboard.press('Tab');
    expect(
      await page.evaluate(
        () => document.activeElement?.closest('[data-testid="command-palette"]') !== null,
      ),
    ).toBe(true);
    await page.keyboard.press('Shift+Tab');
    expect(
      await page.evaluate(
        () => document.activeElement?.closest('[data-testid="command-palette"]') !== null,
      ),
    ).toBe(true);

    // Esc returns to the view the panel was opened from.
    await page.keyboard.press('Escape');
    await expect(palette).toHaveCount(0);
    await expect(page).toHaveURL(/\/overview$/);

    // Ctrl+K opens the same panel from anywhere; on a view with a filter, `/` focuses the filter
    // instead (VA-48), and on a view without a filter `/` opens the palette.
    await page.keyboard.press('Control+K');
    await expect(palette).toBeVisible();
    await page.keyboard.press('Escape');
    await page.goto('/settings');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('/');
    await expect(palette).toBeVisible();

    // The runtime answers the name; the first match is the running epic, and Enter opens it.
    await expect(field).toBeFocused();
    await field.fill('relay');
    const first = page.getByTestId('command-palette-match').first();
    await expect(first).toContainText('Relay Hardening');
    await page.keyboard.press('Enter');

    await expect(page).toHaveURL(/\/epics\/relay-hardening$/);
    await expect(page.getByTestId('epic-view')).toBeVisible();
    await expect(palette).toHaveCount(0);
  });

  test('finds the plan of pull request 214 by its number', async ({ page }) => {
    await page.goto('/overview');
    // The panel is part of the shell: it answers once the frame is up.
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    await field.fill('214');

    const match = page.getByTestId('command-palette-match').first();
    await expect(match).toContainText('Fix Relay Transport');
    await match.click();

    await expect(page).toHaveURL(/\/plans\/fix-relay$/);
    await expect(page.getByTestId('plan-view')).toBeVisible();
  });

  test('opens a decision where it belongs', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    await field.fill('rebase');

    const match = page.getByTestId('command-palette-match').first();
    await expect(match).toContainText('Resolve rebase conflict');
    await match.click();

    // The decision opens at its address across scopes, in the object column beside the list.
    await expect(page).toHaveURL(/\/decisions\/fix-relay%2FQ-007$/);
    await expect(page.getByTestId('decision-detail')).toHaveAttribute(
      'data-decision-id',
      'Q-007',
    );
  });

  test('keeps the matched project ahead of its start act', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    await field.fill('pm-mcp-core');

    // The project is the first match, and every act follows the matches it belongs to.
    const match = page.getByTestId('command-palette-match').first();
    await expect(match).toContainText('pm-mcp-core');
    const order = await page.evaluate(() =>
      [
        ...document.querySelectorAll(
          '[data-testid="command-palette-match"],[data-testid="command-palette-act"]',
        ),
      ].map((row) => row.getAttribute('data-testid')),
    );
    const firstAct = order.indexOf('command-palette-act');
    expect(firstAct).toBeGreaterThan(0);
    expect(order.slice(0, firstAct).every((kind) => kind === 'command-palette-match')).toBe(true);

    // Enter opens the matched project, not its start route.
    await page.keyboard.press('Enter');
    await expect(page).toHaveURL(/\/projects\/pm-mcp-core$/);
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
  });

  test('closes the panel from a labelled control on a phone', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const palette = page.getByTestId('command-palette');
    await expect(palette).toBeVisible();
    const close = page.getByTestId('command-palette-close');
    await expect(close).toBeVisible();
    await expect(close).toHaveAccessibleName('Close');
    await close.click();

    await expect(palette).toHaveCount(0);
    await expect(page).toHaveURL(/\/overview$/);
  });

  test('exposes the arrow-key selection as a combobox', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    await expect(field).toHaveAttribute('role', 'combobox');
    await expect(field).toHaveAttribute('aria-expanded', 'false');
    await field.fill('relay');
    await expect(page.getByTestId('command-palette-match').first()).toBeVisible();
    await expect(field).toHaveAttribute('aria-expanded', 'true');

    // The selected row is announced through the field's active descendant.
    const selected = await field.getAttribute('aria-activedescendant');
    expect(selected).toBeTruthy();
    const option = page.locator(`#${selected}`);
    await expect(option).toHaveAttribute('role', 'option');
    await expect(option).toHaveAttribute('aria-selected', 'true');
    await expect(page.getByRole('listbox')).toBeVisible();

    // ArrowDown moves the selection and the announcement together.
    await page.keyboard.press('ArrowDown');
    const moved = await field.getAttribute('aria-activedescendant');
    expect(moved).not.toBe(selected);
    await expect(page.locator(`#${moved}`)).toHaveAttribute('aria-selected', 'true');
  });

  test('keeps the name when nothing matches', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    await field.fill('relayy');

    await expect(page.getByTestId('command-palette-empty')).toContainText(
      'Nothing matches \u201crelayy\u201d.',
    );
    await expect(field).toHaveValue('relayy');
  });

  test('walks Tab through Close, the field and back, never out of the panel', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    const field = page.getByTestId('command-palette-field');
    const help = page.getByTestId('command-palette-shortcut-help');
    const close = page.getByTestId('command-palette-close');
    await expect(field).toBeFocused();

    // Tab walks the field, shortcut help, Close, then wraps to the field again; Shift+Tab walks back.
    await page.keyboard.press('Tab');
    await expect(help).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(close).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(field).toBeFocused();
    await page.keyboard.press('Shift+Tab');
    await expect(close).toBeFocused();
  });

  test('keeps the empty text outside the listbox when nothing matches', async ({ page }) => {
    await page.goto('/overview');
    await expect(page.getByTestId('top-bar')).toBeVisible();
    await page.keyboard.press('Control+K');

    await page.getByTestId('command-palette-field').fill('relayy');

    await expect(page.getByTestId('command-palette-empty')).toBeVisible();
    await expect(
      page.locator('[role="listbox"] [data-testid="command-palette-empty"]'),
    ).toHaveCount(0);
  });

  test('keeps Retry outside the listbox after the find read fails', async ({ page }) => {
    // The mock cannot serve a failing read: the failure is put in the way of the read itself,
    // never waited for on a timer.
    await page.route('**/api/v1/find**', (route) =>
      route.fulfill({
        status: 500,
        contentType: 'application/json',
        body: '{"error":"unavailable"}',
      }),
    );

    try {
      await page.goto('/overview');
      await expect(page.getByTestId('top-bar')).toBeVisible();
      await page.keyboard.press('Control+K');

      await page.getByTestId('command-palette-field').fill('relay');

      const retry = page.getByTestId('command-palette-retry');
      await expect(retry).toBeVisible();
      // WR2-061: a sentence says what happened, before the act that tries it again.
      const said = page.getByTestId('command-palette-status').getByText('The search did not work.');
      await expect(said).toBeVisible();
      const saidBox = await said.boundingBox();
      const retryBox = await retry.boundingBox();
      expect(
        saidBox.y + saidBox.height <= retryBox.y || saidBox.x + saidBox.width <= retryBox.x,
      ).toBe(true);
      await page.evaluate(() => localStorage.setItem('pm_locale', 'de'));
      await page.reload();
      await expect(page.getByTestId('top-bar')).toBeVisible();
      await page.keyboard.press('Control+K');
      await page.getByTestId('command-palette-field').fill('relay');
      await expect(page.getByTestId('command-palette-status')).toContainText(
        'Die Suche hat nicht funktioniert.',
      );
      await expect(retry).toBeVisible();
      await expect(
        page.locator('[role="listbox"] [data-testid="command-palette-retry"]'),
      ).toHaveCount(0);
      await expect(page.getByTestId('command-palette-field')).toHaveAttribute(
        'aria-expanded',
        'false',
      );
    } finally {
      await page.unroute('**/api/v1/find**');
    }
  });
});

test.describe('The stream offline notice', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);
  });

  test.afterEach(async () => {
    try {
      await restoreMockStream();
    } catch {
      // Best-effort cleanup: the check's own failure is the one worth reporting.
    }
  });

  test('shows the compact notice when the stream is dropped and drops it again on Try again', async ({
    page,
    request,
  }) => {
    test.setTimeout(90_000);

    await dropMockStream();
    const notice = page
      .getByTestId('error-state')
      .filter({ hasText: 'The event stream is offline' });
    await expect(notice).toBeVisible({ timeout: STREAM_OFFLINE_NOTICE_TIMEOUT_MS });
    await expect(notice).toHaveClass(/error-state--compact/);
    await expect(
      notice.getByRole('heading', { level: 2, name: 'The event stream is offline' }),
    ).toBeVisible();
    await expect(notice.locator('.error-state__mark')).toHaveCount(0);
    await expect(notice.locator('details')).not.toHaveAttribute('open');

    const reconnected = page.waitForResponse(
      (response) => response.url().includes('/api/v1/events') && response.status() === 200,
    );
    await restoreMockStream();
    await notice.getByRole('button', { name: 'Try again' }).click();
    await reconnected;

    // A live event after the reconnect must reach the page: the notice only stays away when
    // the stream really resumed, not just while the retry is connecting.
    const refreshed = page.waitForResponse(
      (response) =>
        response.url().includes('/api/v1/decisions') && response.request().method() === 'GET',
    );
    const broadcast = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: {
        event: 'decision.opened',
        data: {
          id: 'Q-867',
          revision: 1,
          title: 'A decision after the stream resumed',
          subject: 'plan fix-relay',
          scope: 'plan',
          asking_phase: 'execute',
          asking_role: 'implement',
          blocks: 'plan',
          reversibility: 'reversible',
          parts: [],
        },
      },
    });
    expect(broadcast.ok()).toBeTruthy();
    await expect(
      page
        .locator('.sr-only[aria-live="polite"]')
        .filter({ hasText: 'A decision after the stream resumed' }),
    ).toHaveCount(1, { timeout: 15000 });
    await refreshed;
    const secret = await page.evaluate(() => localStorage.getItem('pm_device_secret'));
    const decisions = await request.get(`${MOCK_RUNTIME_URL}/api/v1/decisions`, {
      headers: { Authorization: `Bearer ${secret}` },
    });
    expect(decisions.ok()).toBeTruthy();
    const open = await decisions.json();
    await expect(
      page.getByTestId('nav-decisions-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText(String(open.length), { timeout: 15000 });
    await expect(notice).toHaveCount(0, { timeout: 15000 });
  });
});
