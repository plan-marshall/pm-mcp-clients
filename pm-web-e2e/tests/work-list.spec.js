import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';

/**
 * The right edge of every row menu trigger among the matched rows.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {string} rowSelector the selector of the rows
 * @returns {Promise<number[]>} the right edges in CSS px
 */
async function menuRightEdges(page, rowSelector) {
  return page.locator(`${rowSelector} [aria-haspopup="menu"]`).evaluateAll((buttons) =>
    buttons.map((button) => {
      const box = button.getBoundingClientRect();
      return Math.round((box.left + box.width) * 10) / 10;
    }),
  );
}

/**
 * The left edge of every fixed state dot among the matched rows.
 *
 * @param {import('@playwright/test').Page} page the page
 * @param {string} rowSelector the selector of the rows
 * @returns {Promise<number[]>} the left edges in CSS px
 */
async function dotLefts(page, rowSelector) {
  return page
    .locator(`${rowSelector} .status-label--fixed .status-label__dot`)
    .evaluateAll((dots) =>
      dots.map((dot) => Math.round(dot.getBoundingClientRect().left * 10) / 10),
    );
}

/**
 * Asserts that every measured face of the rows shares one coordinate.
 *
 * @param {number[]} values the measured edges
 * @param {string} what the measurement named in a failure
 */
function expectSharedEdge(values, what) {
  expect(values.length, `${what}: no row was measured`).toBeGreaterThan(1);
  const distinct = [...new Set(values)];
  expect(distinct, `${what}: the edges differ (${values.join(', ')})`).toHaveLength(1);
}

/**
 * Work list column, Up navigation and top bar breadcrumb (PLAN-144 D5).
 *
 * Verifies on scenario `running-work`:
 * - Work list column beside a plan/epic with sibling replacement
 * - Up navigation from plan to epic and epic to project
 * - Top bar breadcrumb segments with KindMark and unfilled lens list behavior
 * - Phone layout hiding work list and showing the bottom bar
 */
test.describe('Work list column and navigation (PLAN-144 D5)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'running-work');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup
    }
  });

  test('lists the siblings of the open object and navigates back by Up', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });

    // Open fix-relay plan
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();

    // The column lists the plans of the plan's epic — its siblings — not the project's epics
    const workList = page.getByTestId('work-list-column');
    await expect(workList).toBeVisible();

    const fixRelayRow = page.getByTestId('work-item-fix-relay');
    await expect(fixRelayRow).toBeVisible();
    await expect(fixRelayRow.getByRole('link')).toHaveAttribute('aria-current', 'page');
    await expect(page.getByTestId('work-item-relay-hardening')).toHaveCount(0);

    // Up in the column head points to the parent epic (Relay Hardening)
    const planUpLink = workList.getByTestId('up-link');
    await expect(planUpLink).toBeVisible();
    await expect(planUpLink).toContainText('Relay Hardening');
    await expect(planUpLink).toHaveAttribute('href', '/epics/relay-hardening');

    await planUpLink.click();
    await expect(page).toHaveURL(/\/epics\/relay-hardening/);
    await expect(page.getByTestId('epic-view')).toBeVisible();

    // From the epic, the column lists the project's epics and the plans that belong to none
    const epicLinkInList = page.getByTestId('work-item-relay-hardening').getByRole('link');
    await expect(epicLinkInList).toHaveAttribute('aria-current', 'page');
    await expect(page.getByTestId('work-item-drop-legacy-api')).toBeVisible();

    // From epic, Up leads to the project's level of Running work
    const epicUpLink = page.getByTestId('work-list-column').getByTestId('up-link');
    await expect(epicUpLink).toBeVisible();
    await expect(epicUpLink).toContainText('pm-mcp-clients');
    await expect(epicUpLink).toHaveAttribute('href', '/overview?project=pm-mcp-clients');

    // One step to the plan that belongs to no epic: it is a row of the epic's column
    await page.getByTestId('work-item-drop-legacy-api').getByRole('link').click();
    await expect(page).toHaveURL(/\/plans\/drop-legacy-api/);
    await expect(page.getByTestId('plan-view')).toBeVisible();

    // Its own Up is the project, since no epic stands between them
    const looseUpLink = page.getByTestId('work-list-column').getByTestId('up-link');
    await expect(looseUpLink).toHaveAttribute('href', '/overview?project=pm-mcp-clients');

    await looseUpLink.click();
    await expect(page).toHaveURL(/\/overview\?project=pm-mcp-clients/);
    await expect(page.locator('.overview')).toBeVisible();
  });

  test('gives the list column the dots of Running work: waiting for you amber, paused neutral (WR2-069)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    const states = [];
    // A loose plan that waits, with its project's work beside it, and a plan of an epic, with the
    // epic's other plans beside it.
    for (const address of ['/plans/drop-legacy-api', '/plans/fix-relay']) {
      await page.goto(address);
      const column = page.getByTestId('work-list-column');
      await expect(column).toBeVisible();
      await expect(column.locator('.status-label').first()).toBeVisible();
      states.push(
        ...(await column.locator('.status-label').evaluateAll((labels) =>
          labels.map((label) => ({
            word: label.querySelector('.status-label__word').textContent.trim(),
            tone: [...label.classList].find((name) => /^status-label--(?!fixed)/.test(name)),
          })),
        )),
      );
    }
    // The table of components-tags.adoc, StatusLabel: the expectation, so it is written out.
    const tones = {
      shipped: 'status-label--success',
      running: 'status-label--running',
      pausing: 'status-label--running',
      'waiting for you': 'status-label--attention',
      held: 'status-label--attention',
      paused: 'status-label--neutral',
      staged: 'status-label--neutral',
    };
    expect(states.map((state) => state.word)).toContain('waiting for you');
    for (const state of states) {
      expect(state.tone, `the dot of "${state.word}"`).toBe(tones[state.word]);
    }
  });

  test('renders top bar breadcrumb segments with KindMark and navigates to levels', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });

    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();

    const breadcrumb = page.getByTestId('breadcrumb');
    await expect(breadcrumb).toBeVisible();

    // Segments: Running work › pm-mcp-clients › Relay Hardening › Fix Relay Transport
    const links = breadcrumb.locator('.breadcrumb__link');
    await expect(links).toHaveCount(3);

    // Lens segment
    await expect(links.nth(0)).toContainText('Running work');
    await expect(links.nth(0).locator('.kind-mark[data-kind="plan"]')).toBeVisible();

    // Project segment
    await expect(links.nth(1)).toContainText('pm-mcp-clients');
    await expect(links.nth(1).locator('.kind-mark[data-kind="project"]')).toBeVisible();

    // Epic segment
    await expect(links.nth(2)).toContainText('Relay Hardening');
    await expect(links.nth(2).locator('.kind-mark[data-kind="epic"]')).toBeVisible();

    // Current plan segment
    const currentCrumb = breadcrumb.locator('.breadcrumb__current');
    await expect(currentCrumb).toContainText('Fix Relay Transport');
    await expect(currentCrumb.locator('.kind-mark[data-kind="plan"]')).toBeVisible();
    await expect(currentCrumb).toHaveAttribute('aria-current', 'page');

    // Click epic segment navigates to epic
    await links.nth(2).click();
    await expect(page).toHaveURL(/\/epics\/relay-hardening/);
    await expect(page.getByTestId('epic-view')).toBeVisible();
  });

  test('lens segment in breadcrumb opens unfilled list and reload keeps it unfilled', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });

    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();

    // Click lens crumb (Running work)
    const breadcrumb = page.getByTestId('breadcrumb');
    const lensCrumb = breadcrumb.locator('.breadcrumb__link').nth(0);
    await expect(lensCrumb).toContainText('Running work');
    await lensCrumb.click();

    // Pushes bare unfilled /overview
    await expect(page).toHaveURL(/\/overview$/);
    await expect(page.locator('.overview')).toBeVisible();

    // Reload page: state carries app mark, so it stays unfilled on /overview
    await page.reload();
    await expect(page.locator('.app-header__machine')).toBeVisible();
    await expect(page).toHaveURL(/\/overview$/);
    await expect(page.locator('.overview')).toBeVisible();
  });

  test('scrolls a long work list and keeps the selected row in view', async ({ page, request }) => {
    const jump = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/work.long-list`);
    expect(jump.ok()).toBeTruthy();
    await pair(page, request);
    await page.setViewportSize({ width: 1440, height: 900 });

    // The plan opened last in its epic: the column has more rows than it can hold.
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();

    const workList = page.getByTestId('work-list-column');
    await expect(workList).toBeVisible();
    const selected = page.getByTestId('work-item-fix-relay');
    await expect(selected).toBeVisible();

    // The column overflows and the selected row sits inside its visible box.
    const overflow = await workList.evaluate((el) => ({
      scrollHeight: el.scrollHeight,
      clientHeight: el.clientHeight,
      scrollTop: el.scrollTop,
    }));
    expect(overflow.scrollHeight).toBeGreaterThan(overflow.clientHeight);
    expect(overflow.scrollTop).toBeGreaterThan(0);

    const rowBox = await selected.boundingBox();
    const listBox = await workList.boundingBox();
    expect(rowBox).not.toBeNull();
    expect(listBox).not.toBeNull();
    expect(rowBox.y).toBeGreaterThanOrEqual(listBox.y - 1);
    expect(rowBox.y + rowBox.height).toBeLessThanOrEqual(listBox.y + listBox.height + 1);
  });

  test('keeps the row menu in the last slot and the state dots in one column at 1024 and 1440 px in en and de (VA-24, VA-25)', async ({
    page,
  }) => {
    test.setTimeout(120_000);
    for (const width of [1024, 1440]) {
      await page.setViewportSize({ width, height: 900 });
      for (const locale of ['en', 'de']) {
        const where = `${width} px ${locale}`;
        await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);

        await page.goto('/overview?project=pm-mcp-clients');
        await expect(page.locator('[data-testid="plan-card"]').first()).toBeVisible();
        await expect(page.locator('html')).toHaveAttribute('lang', locale);
        expectSharedEdge(
          await menuRightEdges(page, '[data-testid="plan-card"]'),
          `${where}: running work row menu right edge`,
        );
        expectSharedEdge(
          await dotLefts(page, '[data-testid="plan-card"]'),
          `${where}: running work state dots`,
        );

        await page.goto('/projects');
        await expect(page.locator('.project-row').first()).toBeVisible();
        expectSharedEdge(await dotLefts(page, '.project-row'), `${where}: projects state dots`);

        await page.goto('/projects/pm-mcp-clients');
        await expect(page.getByTestId('project-page')).toBeVisible();
        await expect(page.locator('.projects-list--bounded .project-row').first()).toBeVisible();
        expectSharedEdge(
          await dotLefts(page, '.projects-list--bounded .project-row'),
          `${where}: project panel state dots`,
        );

        await page.goto('/epics/relay-hardening');
        await expect(page.locator('.workstream__row').first()).toBeVisible();
        expectSharedEdge(
          await dotLefts(page, '.workstream__row'),
          `${where}: epic workstream state dots`,
        );
      }
    }
  });

  test('keeps the top bar one trail line at 390 px, right-aligns the actions at 1024 px and lets the list column fill the window without a ground of its own', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();
    await expect(page.getByTestId('top-bar')).toBeVisible();
    const phone = await page.evaluate(() => {
      const box = (selector) => document.querySelector(selector)?.getBoundingClientRect() ?? null;
      const header = box('.app-header');
      const path = box('.app-header__path');
      const actions = box('.app-header__actions');
      return {
        headerHeight: header?.height ?? 0,
        pathHeight: path?.height ?? 0,
        sameRow:
          header !== null &&
          path !== null &&
          actions !== null &&
          actions.top >= header.top &&
          actions.bottom <= header.bottom &&
          path.top >= header.top &&
          path.bottom <= header.bottom,
        overflow: Math.max(
          document.documentElement.scrollWidth - document.documentElement.clientWidth,
          // The frame's content is its own scroller and clips what leaves it sideways.
          (document.querySelector('#main-content')?.scrollWidth ?? 0) -
            (document.querySelector('#main-content')?.clientWidth ?? 0),
        ),
      };
    });
    expect(phone.headerHeight).toBeLessThanOrEqual(72);
    expect(phone.pathHeight).toBeLessThanOrEqual(24);
    expect(phone.sameRow).toBe(true);
    expect(phone.overflow).toBeLessThanOrEqual(1);

    await page.setViewportSize({ width: 1024, height: 768 });
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();
    const mid = await page.evaluate(() => {
      const box = (selector) => document.querySelector(selector)?.getBoundingClientRect() ?? null;
      const header = box('.app-header');
      const path = box('.app-header__path');
      const actions = box('.app-header__actions');
      return {
        headerHeight: header?.height ?? 0,
        actionsRightGap: header !== null && actions !== null ? header.right - actions.right : 999,
        actionsInside:
          header !== null &&
          path !== null &&
          actions !== null &&
          actions.top >= header.top &&
          actions.bottom <= header.bottom &&
          path.top >= header.top &&
          path.bottom <= header.bottom,
      };
    });
    expect(mid.headerHeight).toBeLessThanOrEqual(80);
    expect(mid.actionsInside).toBe(true);
    expect(mid.actionsRightGap).toBeGreaterThanOrEqual(0);
    expect(mid.actionsRightGap).toBeLessThanOrEqual(32);

    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();
    // The list is a list column of the column window: it stands inside the window's inset like
    // every other one, and draws no ground or rule of its own that would end above the page's end.
    const column = page.locator('.work-list-column');
    await expect(column).toBeVisible();
    const drawn = await column.evaluate((element) => {
      const style = getComputedStyle(element);
      const frame = document.querySelector('.triage-page__window').getBoundingClientRect();
      const box = element.getBoundingClientRect();
      return {
        ground: style.backgroundColor,
        rule: style.borderInlineEndWidth,
        fills: Math.abs(box.bottom - frame.bottom) + Math.abs(box.top - frame.top),
      };
    });
    expect(drawn.ground).toBe('rgba(0, 0, 0, 0)');
    expect(drawn.rule).toBe('0px');
    // It fills the height of the window, so its rows scroll inside it.
    expect(drawn.fills).toBeLessThanOrEqual(2);
  });

  test('hides work list column on phone, shows Up there, and displays bottom bar', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });

    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();

    // Work list column is hidden on phone
    await expect(page.getByTestId('work-list-column')).toBeHidden();

    // Up is in the object column's head, leading to the plan's epic at every width
    await expect(page.getByTestId('up-link')).toBeVisible();
    await expect(page.getByTestId('up-link')).toHaveAttribute('href', '/epics/relay-hardening');

    // Bottom bar is visible on phone
    const bottomBar = page.getByTestId('bottom-bar');
    await expect(bottomBar).toBeVisible();

    // Bottom items: What waits (needs), Running work (running), Decisions, More
    await expect(bottomBar.getByTestId('bottom-needs')).toBeVisible();
    await expect(bottomBar.getByTestId('bottom-running')).toBeVisible();
    await expect(bottomBar.getByTestId('bottom-decisions')).toBeVisible();
    await expect(bottomBar.getByTestId('bottom-more')).toBeVisible();
  });
});
