import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';

/**
 * Running work, a plan and an epic in the column window (`doc/design/web-app/navigation.adoc#window`),
 * and the frame that keeps the height of the window (`README.adoc#frame`).
 *
 * Every figure is read from the rendered boxes, at the widths the design's table names: one column
 * at `768 px`, one list beside the object at `1024 px`, the lists beside the object at `1440 px`.
 */

/** The least width the design gives the object column. */
const OBJECT_MIN = 480;

/**
 * Reads the columns the engine rendered and how far the page and its content reach sideways.
 *
 * @param {import('@playwright/test').Page} page the browser page
 * @returns {Promise<{columns: {kind: string, left: number, width: number}[], sideways: number, pageScrolls: number}>}
 */
async function readColumns(page) {
  return page.evaluate(() => {
    const root = document.documentElement;
    const main = document.querySelector('#main-content');
    const columns = [...document.querySelectorAll('[data-column-index]')]
      .filter((element) => element.getClientRects().length > 0)
      .map((element) => {
        const box = element.getBoundingClientRect();
        return {
          kind: element.getAttribute('data-testid') ?? '',
          left: Math.round(box.left),
          width: Math.round(box.width),
        };
      });
    return {
      columns,
      sideways: Math.max(
        root.scrollWidth - root.clientWidth,
        main === null ? 0 : main.scrollWidth - main.clientWidth,
      ),
      pageScrolls: root.scrollHeight - root.clientHeight,
    };
  });
}

test.describe('Narrow windows: running work, a plan and an epic on the column engine', () => {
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

  for (const route of [
    { name: 'a plan', path: '/plans/fix-relay', view: 'plan-view' },
    { name: 'an epic', path: '/epics/relay-hardening', view: 'epic-view' },
  ]) {
    test(`shows ${route.name} alone at 768 px, with Up in its head (WR2-001, WR2-054)`, async ({
      page,
    }) => {
      await page.setViewportSize({ width: 768, height: 900 });
      await page.goto(route.path);
      await expect(page.getByTestId(route.view)).toBeVisible();
      await expect(page.getByTestId('object-page-title')).toBeVisible();

      // One column, the object, at the whole content width: no list squeezes it, nothing is cut.
      await expect(page.getByTestId('work-list-column')).toHaveCount(0);
      const window_ = await readColumns(page);
      expect(window_.columns).toHaveLength(1);
      expect(window_.columns[0].kind).toBe('triage-detail');
      expect(window_.columns[0].width).toBeGreaterThanOrEqual(OBJECT_MIN);
      expect(window_.sideways).toBeLessThanOrEqual(0);

      // The level before it is one step away: Up stands in the head of the only column.
      await expect(page.getByTestId('triage-detail').getByTestId('up-link')).toBeVisible();
    });

    test(`shows one list beside ${route.name} at 1024 px and keeps the object at 480 px or more (WR2-001, WR2-135)`, async ({
      page,
    }) => {
      await page.setViewportSize({ width: 1024, height: 900 });
      await page.goto(route.path);
      await expect(page.getByTestId(route.view)).toBeVisible();
      // The rail is collapsed, so the window has room for the list beside the object.
      const rail = page.locator('.nav-rail');
      if (!((await rail.getAttribute('class')) ?? '').includes('nav-rail--collapsed')) {
        await page.getByTestId('rail-toggle').click();
        await expect(rail).toHaveClass(/nav-rail--collapsed/);
      }
      await expect(page.getByTestId('work-list-column')).toBeVisible();

      const window_ = await readColumns(page);
      expect(window_.columns.map((column) => column.kind)).toEqual([
        'triage-list',
        'triage-detail',
      ]);
      expect(window_.columns[0].width).toBeGreaterThanOrEqual(220);
      expect(window_.columns[0].width).toBeLessThanOrEqual(320);
      expect(window_.columns[1].width).toBeGreaterThanOrEqual(OBJECT_MIN);
      expect(window_.sideways).toBeLessThanOrEqual(0);
    });

    test(`shows the list beside ${route.name} at 1440 px (WR2-001)`, async ({ page }) => {
      await page.setViewportSize({ width: 1440, height: 900 });
      await page.goto(route.path);
      await expect(page.getByTestId(route.view)).toBeVisible();
      await expect(page.getByTestId('work-list-column')).toBeVisible();

      const window_ = await readColumns(page);
      expect(window_.columns.at(-1)?.kind).toBe('triage-detail');
      expect(window_.columns.at(-1)?.width).toBeGreaterThanOrEqual(OBJECT_MIN);
      expect(window_.columns.length).toBeGreaterThanOrEqual(2);
      expect(window_.sideways).toBeLessThanOrEqual(0);
    });
  }

  test('keeps a task at 480 px or more at 1024 px with the rail as the page opens, and names the level left of the window (WR2-001, WR2-054)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1024, height: 900 });
    await page.goto('/plans/fix-relay/tasks/TASK-003');
    await expect(page.getByTestId('task-column').getByTestId('task-title')).toHaveText('TASK-003');
    // The rail stays as the page opens it: expanded. That is the finding's worst case.
    await expect(page.locator('.nav-rail')).not.toHaveClass(/nav-rail--collapsed/);

    // The plan stands beside its task, and the task keeps its least width; nothing is cut.
    const window_ = await readColumns(page);
    expect(window_.columns.map((column) => column.kind)).toEqual(['triage-list', 'triage-detail']);
    expect(window_.columns[1].width).toBeGreaterThanOrEqual(OBJECT_MIN);
    expect(window_.sideways).toBeLessThanOrEqual(0);

    // The level the window has no room for is named at its left edge, and one press shows it.
    const strip = page.locator('.gap-strip--start');
    await expect(strip).toBeVisible();
    const mark = strip.locator('.gap-strip__mark');
    await expect(mark).toHaveCount(1);
    await expect(mark).toHaveAccessibleName(/Running work/);
    await mark.click();
    await expect(page.getByTestId('work-list-column')).toBeVisible();
  });

  test('shows a project of Running work alone at 768 px, with Up to the list (WR2-077)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 768, height: 900 });
    await page.goto('/overview?project=pm-mcp-clients');
    await expect(page.locator('.overview')).toBeVisible();
    // The list stands alone until the project of the address was read.
    await expect(page.getByTestId('triage-detail')).toBeVisible();

    const window_ = await readColumns(page);
    expect(window_.columns).toHaveLength(1);
    expect(window_.columns[0].kind).toBe('triage-detail');
    expect(window_.columns[0].width).toBeGreaterThanOrEqual(OBJECT_MIN);
    expect(window_.sideways).toBeLessThanOrEqual(0);

    const up = page.getByTestId('triage-detail').getByTestId('up-link');
    await expect(up).toBeVisible();
    await up.click();
    await expect(page).toHaveURL(/\/overview$/);
    // The list of the lens is the one column now.
    await expect(page.getByTestId('triage-list')).toBeVisible();
    await expect(page.getByTestId('triage-detail')).toHaveCount(0);
  });

  test('keeps the frame at the height of the window: the top bar stays and a long list scrolls in its column (WR2-087, WR2-264)', async ({
    page,
    request,
  }) => {
    const jump = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/work.long-list`);
    expect(jump.ok()).toBeTruthy();
    await pair(page, request);
    await page.setViewportSize({ width: 1440, height: 700 });
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();
    const list = page.getByTestId('work-list-column');
    await expect(list).toBeVisible();

    // The page itself has nothing to scroll: the frame ends at the window's end.
    const window_ = await readColumns(page);
    expect(window_.pageScrolls).toBeLessThanOrEqual(0);

    // The list is longer than its column and scrolls there, in its own box.
    const scrolled = await list.evaluate((element) => {
      element.scrollTop = element.scrollHeight;
      return { top: element.scrollTop, room: element.scrollHeight - element.clientHeight };
    });
    expect(scrolled.room).toBeGreaterThan(0);
    expect(scrolled.top).toBeGreaterThan(0);

    // The top bar and the object's head did not move with it.
    const bar = await page.locator('.app-header').boundingBox();
    expect(bar?.y).toBe(0);
    await expect(page.getByTestId('object-page-title')).toBeInViewport();
    const listBox = await list.boundingBox();
    expect((listBox?.y ?? 0) + (listBox?.height ?? 0)).toBeLessThanOrEqual(700);
  });

  test('puts the focus on the heading of the plan a row opened (WR2-265)', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/epics/relay-hardening');
    await expect(page.getByTestId('epic-view')).toBeVisible();

    await page
      .getByTestId('epic-view')
      .getByRole('link', { name: 'Reconnect backoff' })
      .first()
      .click();
    await expect(page).toHaveURL(/\/plans\/relay-reconnect-backoff/);
    await expect(page.getByTestId('plan-view')).toBeVisible();

    await expect(page.getByTestId('object-page-title')).toBeFocused();
  });

  test('moves between the columns with [ and ] while the focus is on nothing (WR2-268)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('plan-view')).toBeVisible();
    await expect(page.getByTestId('work-list-column')).toBeVisible();

    // A click on plain text leaves the focus on the page.
    await page.evaluate(() => {
      if (document.activeElement instanceof HTMLElement) {
        document.activeElement.blur();
      }
    });
    await expect
      .poll(() => page.evaluate(() => document.activeElement === document.body))
      .toBe(true);

    await page.keyboard.press('[');

    await expect
      .poll(() =>
        page.evaluate(
          () =>
            document.activeElement?.closest('[data-column-index]')?.getAttribute('data-testid') ??
            '',
        ),
      )
      .toBe('triage-list');

    await page.keyboard.press(']');

    await expect
      .poll(() =>
        page.evaluate(
          () =>
            document.activeElement?.closest('[data-column-index]')?.getAttribute('data-testid') ??
            '',
        ),
      )
      .toBe('triage-detail');
  });
});
