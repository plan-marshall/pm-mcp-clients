import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { openPlan } from './helpers/plans.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

test.describe('A plan’s changes (PLAN-164)', () => {
  test.beforeEach(async ({ page, request }) => {
    // The plan-view scenario is the running-work start state: its capture is fix-relay's.
    const switchRes = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'plan-view' },
    });
    expect(switchRes.ok()).toBeTruthy();

    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    const overviewNav = page.locator('.nav-rail').getByRole('link', { name: /Running work/i });
    await expect(overviewNav).toBeVisible();
    await overviewNav.click();
    await expect(page.locator('.overview')).toBeVisible();
  });

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup, as the other plan-view suites do.
    }
  });

  test('opens the tab from the size line, a file from its row, and keeps both through a reload', async ({
    page,
  }, testInfo) => {
    await openPlan(page, 'Fix Relay Transport');

    // The size line opens the tab and says the figures of the same capture.
    const size = page.locator('[data-testid="plan-change-size"]');
    await expect(size).toContainText('16 files');
    await expect(size).toContainText('+340');
    await size.click();

    await expect(page).toHaveURL(/tab=changes/);
    const changes = page.locator('[data-testid="plan-changes"]');
    await expect(changes).toBeVisible();
    await expect(changes.locator('[data-testid="changes-title"]')).toContainText(
      'changes · at 9f3c2ab',
    );
    await expect(page.locator('[data-testid="change-row"]')).toHaveCount(12);

    // The special rows the fixture carries: a renamed file, a binary one and an unplanned one.
    await expect(changes).toContainText(
      '← pm-api/src/test/java/de/planmarshall/api/overview/PlanChangesContractTest.java',
    );
    await expect(changes).toContainText('binary');
    await expect(changes).toContainText('unplanned');

    // A row opens its hunks, with the old and the new line numbers.
    const row = page
      .locator('[data-testid="change-row"]')
      .filter({ hasText: 'changes/PlanChanges.java' });
    await row.click();
    await expect(page).toHaveURL(
      /\/plans\/fix-relay\?tab=changes&file=pm-api\/src\/main\/java\/de\/planmarshall\/api\/changes\/PlanChanges\.java/,
    );
    const hunks = page.locator('[data-testid="change-hunks"]');
    await expect(hunks).toBeVisible();
    await expect(hunks.locator('[data-testid="diff-line"]').first()).toContainText('/*');
    await expect(hunks.locator('[data-testid="line-new"]').first()).toHaveText('1');

    await testInfo.attach('plan-changes-tab', {
      body: await page.screenshot({ fullPage: false }),
      contentType: 'image/png',
    });

    // The address survives a reload: the same tab, the same file.
    await page.reload();
    await expect(page.locator('[data-testid="plan-changes"]')).toBeVisible();
    await expect(page.getByRole('tab', { name: 'Changes' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    await expect(page.locator('[data-testid="change-hunks"]')).toContainText('PlanChanges');
    await expect(
      page.locator('[data-testid="change-row"]').filter({ hasText: 'changes/PlanChanges.java' }),
    ).toHaveAttribute('aria-current', 'true');
  });

  // WR2-006 and WR2-104: a path keeps its file name, and the change scrolls as one box that says so.
  for (const width of [1440, 1024, 768, 390]) {
    test(`keeps the file name of a path and scrolls the change as one box at ${width} px`, async ({
      page,
    }) => {
      await openPlan(page, 'Fix Relay Transport');
      await page.locator('[data-testid="plan-change-size"]').click();
      await expect(page.locator('[data-testid="plan-changes"]')).toBeVisible();
      await page.setViewportSize({ width, height: 900 });

      // Every row shows its whole file name inside the row, whatever the directories lose.
      const rows = page.locator('[data-testid="change-row"]');
      await expect(rows).toHaveCount(12);
      const names = await rows.evaluateAll((elements) =>
        elements.map((row) => {
          const name = row.querySelector('.change-path .path-text__name');
          const box = row.getBoundingClientRect();
          const nameBox = name.getBoundingClientRect();
          return {
            text: name.textContent,
            whole: name.scrollWidth <= name.clientWidth,
            inside: nameBox.left >= box.left - 1 && nameBox.right <= box.right + 1,
          };
        }),
      );
      for (const name of names) {
        expect(name.text, 'the name is the last segment of the path').toMatch(/^\/?[^/]+$/);
        expect(name.whole, `${name.text} is not cut`).toBe(true);
        expect(name.inside, `${name.text} stands inside its row`).toBe(true);
      }

      // A new file: its change is one scroller, and no column of old line numbers stands empty.
      await rows.filter({ hasText: 'changes/PlanChanges.java' }).click();
      const scroller = page.locator('[data-testid="change-scroller"]');
      await expect(scroller).toBeVisible();
      await expect(page.locator('[data-testid="line-old"]')).toHaveCount(0);
      await expect(page.locator('[data-testid="line-new"]').first()).toHaveText('1');
      const lines = await page
        .locator('[data-testid="diff-line"] .diff-text')
        .evaluateAll((elements) =>
          elements.every((line) => getComputedStyle(line).overflowX === 'visible'),
        );
      expect(lines, 'no line scrolls on its own').toBe(true);

      const overflows = await scroller.evaluate((box) => box.scrollWidth > box.clientWidth + 1);
      if (width <= 768) {
        expect(overflows, 'the fixture file is wider than a narrow window').toBe(true);
      }
      if (overflows) {
        // The edge the change goes on behind is marked and drawn; at the end the mark is gone.
        await expect(scroller).toHaveAttribute('data-scroll-end', '');
        expect(await scroller.evaluate((box) => getComputedStyle(box).maskImage)).toContain(
          'linear-gradient',
        );
        await scroller.evaluate((box) => {
          box.scrollLeft = box.scrollWidth;
        });
        await expect(scroller).not.toHaveAttribute('data-scroll-end');
        await expect(scroller).toHaveAttribute('data-scroll-start', '');
      } else {
        await expect(scroller).not.toHaveAttribute('data-scroll-end');
      }
      // Nothing of the change leaves the window sideways.
      const pageOverflows = await page.evaluate(
        () =>
          document.documentElement.scrollWidth > document.documentElement.clientWidth + 1 ||
          // The frame's content is its own scroller and clips what leaves it sideways.
          (document.querySelector('#main-content')?.scrollWidth ?? 0) >
            (document.querySelector('#main-content')?.clientWidth ?? 0) + 1,
      );
      expect(pageOverflows).toBe(false);
    });
  }

  test('names an opened binary file above the word "binary" (WR2-006)', async ({ page }) => {
    await openPlan(page, 'Fix Relay Transport');
    await page.locator('[data-testid="plan-change-size"]').click();
    await page.locator('[data-testid="change-row"][data-status="binary"]').first().click();

    await expect(page.locator('[data-testid="change-file-binary"]')).toBeVisible();
    await expect(page.locator('[data-testid="change-file-path"]')).toContainText('doc/design/');
  });
});
