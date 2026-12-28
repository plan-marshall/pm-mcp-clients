import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

test.describe('Overview View (UC-PLN-4)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch mock runtime to running-work scenario
    const switchRes = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'running-work' },
    });
    expect(switchRes.ok()).toBeTruthy();

    // Clear localStorage and pair with valid code
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Navigate to Running Work overview
    const overviewNav = page.locator('.nav-rail').getByRole('link', { name: /Running work/i });
    await expect(overviewNav).toBeVisible();
    await overviewNav.click();

    // Ensure overview container is mounted
    await expect(page.locator('.overview')).toBeVisible();
  });

  test.afterAll(async ({ request }) => {
    // Reset back to web-pairing scenario for other test suites
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup
    }
  });

  for (const { locale, count } of [
    { locale: 'en', count: /^(No matches|1 match|\d+ matches)$/ },
    { locale: 'de', count: /Treffer/ },
  ]) {
    test(`says the count of matches only while a filter is typed, and clears with one cross, in ${locale} (WR2-065, WR2-050)`, async ({
      page,
    }) => {
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.reload();
      await expect(page.locator('html')).toHaveAttribute('lang', locale);
      const filter = page.getByTestId('filter-input');
      const results = page.getByTestId('filter-results');
      await expect(filter).toBeVisible();

      // The region is in the document before anything is typed, empty, and takes no room.
      await expect(results).toHaveAttribute('aria-live', 'polite');
      await expect(results).toHaveText('');
      const room = () =>
        results.evaluate((region) => {
          const field = region.parentElement.querySelector('.filter__field');
          return {
            height: region.getBoundingClientRect().height,
            below:
              region.parentElement.getBoundingClientRect().bottom -
              field.getBoundingClientRect().bottom,
          };
        });
      expect((await room()).height).toBe(0);
      expect(Math.abs((await room()).below)).toBeLessThanOrEqual(1);

      await filter.fill('relay');
      await expect(results).toHaveText(count);
      expect((await room()).height).toBeGreaterThan(0);
      // One control clears the filter: the app's own. The browser's cross of a search field is
      // switched off by a rule of the loaded stylesheets that applies to this very field (the
      // computed style of that part of a field cannot be read from a page).
      await expect(page.getByTestId('filter-clear')).toHaveCount(1);
      await expect(filter).toHaveAttribute('type', 'search');
      const nativeCross = await filter.evaluate((field) => {
        const part = '::-webkit-search-cancel-button';
        const rules = [...document.styleSheets].flatMap((sheet) => [...sheet.cssRules]);
        return rules
          .filter((rule) => rule.selectorText?.endsWith(part))
          .filter((rule) => field.matches(rule.selectorText.slice(0, -part.length)))
          .map((rule) => rule.style.getPropertyValue('appearance'));
      });
      expect(nativeCross).toEqual(['none']);

      // A text that leaves no token filters nothing, so it has no count either.
      await filter.fill('...');
      await expect(results).toHaveText('');

      await filter.fill('relay');
      await page.getByTestId('filter-clear').click();
      await expect(filter).toHaveValue('');
      await expect(results).toHaveText('');
    });
  }

  test('views projects list and selects a project', async ({ page }) => {
    // Verify projects are rendered in sidebar
    const projectList = page.locator('.project-list');
    await expect(projectList).toBeVisible();

    const clientsItem = projectList.getByRole('link', { name: /pm-mcp-clients/i });
    const coreItem = projectList.getByRole('link', { name: /pm-mcp-core/i });
    const pmItem = projectList.getByRole('link', { name: /plan-marshall/i });

    await expect(clientsItem).toBeVisible();
    await expect(coreItem).toBeVisible();
    await expect(pmItem).toBeVisible();

    // pm-mcp-clients should be selected first by default (has needs-operator items)
    await expect(clientsItem).toHaveAttribute('aria-current', 'page');
    await expect(page.locator('.project-title')).toContainText('pm-mcp-clients');

    // Switch to pm-mcp-core
    await coreItem.click();
    await expect(coreItem).toHaveAttribute('aria-current', 'page');
    await expect(page.locator('.project-title')).toContainText('pm-mcp-core');

    // Verify pm-mcp-core details
    await expect(page.getByText('Session log and generations')).toBeVisible();
  });

  test('toggles between by-plan and by-epic views', async ({ page }) => {
    // In by-plan view (default)
    const byPlanBtn = page.getByRole('radio', { name: /by plan/i });
    const byEpicBtn = page.getByRole('radio', { name: /by epic/i });

    await expect(byPlanBtn).toBeVisible();
    await expect(byEpicBtn).toBeVisible();

    // Verify plans are shown directly
    await expect(page.getByText('Fix Relay Transport')).toBeVisible();
    await expect(page.getByText('Drop the legacy endpoints')).toBeVisible();
    await expect(page.getByText('Relay metrics')).toBeVisible();

    // Switch to by-epic view
    await byEpicBtn.click();
    await expect(byEpicBtn).toHaveAttribute('aria-checked', 'true');

    // In by-epic view, verify epic card and that both groupings hold the same plans and epic head count equals its rows
    const epicCard = page.getByTestId('epic-card');
    const epicTitle = epicCard.getByText('Relay Hardening');
    await expect(epicTitle).toBeVisible();
    await expect(epicCard.locator('[data-testid="plan-card"]')).toHaveCount(2);
    await expect(page.getByText('1 running · 3 staged', { exact: true })).toBeVisible();
    await expect(page.getByText('Fix Relay Transport')).toBeVisible();
    await expect(page.getByText('Drop the legacy endpoints')).toBeVisible();
    await expect(page.getByText('Relay metrics')).toBeVisible();

    // Switch back to by-plan
    await byPlanBtn.click();
    await expect(byPlanBtn).toHaveAttribute('aria-checked', 'true');
    await expect(page.getByText('Fix Relay Transport')).toBeVisible();
  });

  test('views attention markers and off-track indicators', async ({ page }) => {
    // pm-mcp-clients has 2 needs-operator plans: one reason badge with the count and the first reason.
    const clientsBadge = page.locator('.project-row .reason-badge').first();
    await expect(clientsBadge).toBeVisible();
    await expect(clientsBadge).toContainText('! 2 · decision');

    // Plan card attention marker
    const decisionBadge = page.locator('[data-testid="plan-card"] .reason-badge').first();
    await expect(decisionBadge).toBeVisible();

    // Verify the off-track mark on the plan with the repeating signal: a state label apart from the needs badge.
    const offTrackBadge = page.locator('[data-testid="off-track-badge"]').first();
    await expect(offTrackBadge).toBeVisible();
    await expect(offTrackBadge).toContainText('off track: repeating');
  });

  test('navigates to ended work, verifies outcome badges and pagination', async ({ page }) => {
    // Click Ended work link
    const endedLink = page.getByRole('button', { name: /^Ended work/i });
    await expect(endedLink).toBeVisible();
    await endedLink.click();

    // Verify Ended work table is displayed and columns are aligned
    const endedView = page.locator('.ended-view');
    await expect(endedView).toBeVisible();
    const table = endedView.locator('table.data-table');
    await expect(table).toBeVisible();

    const tableMetrics = await table.evaluate((el) => {
      const style = window.getComputedStyle(el);
      const ths = Array.from(el.querySelectorAll('thead th'));
      const firstRowTds = Array.from(el.querySelectorAll('tbody tr:first-child td'));
      const thRects = ths.map((th) => {
        const r = th.getBoundingClientRect();
        const cs = window.getComputedStyle(th);
        return { x: Math.round(r.x), width: Math.round(r.width), paddingLeft: parseFloat(cs.paddingLeft) };
      });
      const tdRects = firstRowTds.map((td) => {
        const r = td.getBoundingClientRect();
        const cs = window.getComputedStyle(td);
        return { x: Math.round(r.x), width: Math.round(r.width), paddingLeft: parseFloat(cs.paddingLeft) };
      });
      return {
        tableLayout: style.tableLayout,
        borderCollapse: style.borderCollapse,
        thRects,
        tdRects,
        hasKindMark: el.querySelectorAll('tbody tr .kind-mark').length,
        rowCount: el.querySelectorAll('tbody tr').length,
      };
    });
    expect(tableMetrics.tableLayout).toBe('fixed');
    expect(tableMetrics.borderCollapse).toBe('collapse');
    expect(tableMetrics.hasKindMark).toBe(tableMetrics.rowCount);
    expect(tableMetrics.thRects.length).toBe(6);
    expect(tableMetrics.tdRects.length).toBe(6);
    for (let i = 0; i < 6; i += 1) {
      expect(tableMetrics.thRects[i].paddingLeft).toBeGreaterThanOrEqual(12);
      expect(tableMetrics.tdRects[i].paddingLeft).toBeGreaterThanOrEqual(12);
    }

    // The title of an ended row is a RowLink to the object's address, not a plain text button.
    const firstEndedLink = endedView.locator('tbody tr:first-child a.row-link__title');
    await expect(firstEndedLink).toHaveCount(1);
    await expect(firstEndedLink).toHaveAttribute('href', /^\/(plans|epics)\//);

    // Verify outcomes (merged, cancelled)
    await expect(page.getByText('fix-relay')).toBeVisible();
    await expect(page.locator('.status-label').first()).toBeVisible();

    // Verify pagination controls
    const olderBtn = page.getByRole('button', { name: /Older/i });
    const newerBtn = page.getByRole('button', { name: /Newer/i });

    await expect(olderBtn).toBeVisible();
    await expect(olderBtn).toBeEnabled();
    await expect(newerBtn).toBeDisabled();

    // Click Older to load page 2
    await olderBtn.click();
    await expect(page.getByText(/page 2 of 3/i)).toBeVisible();
    await expect(newerBtn).toBeEnabled();
    await expect(olderBtn).toBeEnabled();

    // Click Newer to return to page 1
    await newerBtn.click();
    await expect(page.getByText(/page 1 of 3/i)).toBeVisible();

    // A page carries no Back act of its own: the rail's overview item returns to the running work,
    // and the running view lists its plan cards again.
    await page.getByTestId('nav-overview-btn').click();

    // Verify back on main running work view: some plan card is there, whichever the runtime serves.
    await expect(page.locator('.plan-card').first()).toBeVisible();
  });

  test('gives work that ended without success the neutral dot in Ended work, never the red one of a failure (WR2-064)', async ({
    page,
  }) => {
    await page.getByRole('button', { name: /^Ended work/i }).click();
    const endedView = page.locator('.ended-view');
    await expect(endedView).toBeVisible();
    await expect(endedView.locator('tbody .status-label').first()).toBeVisible();

    const colours = await page.evaluate(() => {
      const read = (token) => {
        const probe = document.createElement('span');
        probe.style.backgroundColor = `var(${token})`;
        document.body.appendChild(probe);
        const colour = getComputedStyle(probe).backgroundColor;
        probe.remove();
        return colour;
      };
      return { neutral: read('--color-neutral'), danger: read('--color-danger') };
    });
    const outcomes = await endedView.locator('tbody .status-label').evaluateAll((labels) =>
      labels.map((label) => ({
        word: label.textContent.trim(),
        dot: getComputedStyle(label.querySelector('.status-label__dot')).backgroundColor,
      })),
    );
    const cancelled = outcomes.filter((outcome) => outcome.word === 'cancelled');
    expect(cancelled.length).toBeGreaterThan(0);
    // Red is the dot of a failure alone: nothing on this page failed, so no outcome carries it.
    for (const outcome of outcomes) {
      expect(outcome.dot, `the dot of "${outcome.word}"`).not.toBe(colours.danger);
    }
    for (const outcome of cancelled) {
      expect(outcome.dot, 'the dot of "cancelled"').toBe(colours.neutral);
    }
  });

  test('never cuts the title of a plan row to make room for its tags (WR2-079)', async ({
    page,
  }) => {
    for (const [width, locale] of [
      [768, 'en'],
      [390, 'en'],
      [1440, 'de'],
      [768, 'de'],
    ]) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
      await page.setViewportSize({ width, height: 900 });
      await page.goto('/overview?project=pm-mcp-clients');
      await expect(page.locator('[data-testid="plan-card"]').first()).toBeVisible();
      await expect(page.locator('html')).toHaveAttribute('lang', locale);

      const cut = await page
        .locator('[data-testid="plan-card"] .row-link__title')
        .evaluateAll((titles) =>
          titles
            .filter(
              (title) =>
                title.scrollWidth > title.clientWidth + 1 ||
                getComputedStyle(title).textOverflow === 'ellipsis',
            )
            .map((title) => title.textContent.trim()),
        );
      expect(cut, `${width} px ${locale}: titles that are cut`).toEqual([]);
    }
  });

  test('opens an ended plan as it ended and its completion report in one step', async ({
    page,
  }) => {
    await page.getByRole('button', { name: /^Ended work/i }).click();
    await expect(page.locator('[data-testid="ended-item"]').first()).toBeVisible();

    // The title opens the plan's own view, and the lens's mode travels with the address.
    await page.locator('[data-testid="ended-open-fix-relay-v1"]').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay-v1\?mode=ended$/);
    await expect(page.locator('[data-testid="plan-view"]')).toBeVisible();

    // The browser's back returns to Ended Work, on the page the operator left.
    await page.goBack();
    await expect(page.locator('.ended-view')).toBeVisible();
    await expect(page.getByText(/page 1 of 3/i)).toBeVisible();

    // A plan's completion report is one step from its row.
    await page.locator('[data-testid="ended-report-fix-relay-v1"]').click();
    await expect(page).toHaveURL(/\/reports(\/[^/?]+)?$/);
    await expect(page.locator('.completion-report')).toBeVisible();
  });

  test('returns to the ended page it left on Back', async ({ page }) => {
    await page.getByRole('button', { name: /^Ended work/i }).click();
    await expect(page.locator('[data-testid="ended-item"]').first()).toBeVisible();

    await page.getByRole('button', { name: /Older/i }).click();
    await expect(page.getByText(/page 2 of 3/i)).toBeVisible();

    const first = page.locator('[data-testid="ended-item"]').first();
    await first.locator('.row-link__title').click();
    await expect(page).toHaveURL(/\/(plans|epics)\/[^?]+\?mode=ended$/);

    await page.goBack();
    await expect(page.locator('.ended-view')).toBeVisible();
    await expect(page.getByText(/page 2 of 3/i)).toBeVisible();
  });

  test('opens a plan row link in a new tab on a middle click, and its menu at the row by keyboard', async ({
    page,
  }) => {
    const row = page.locator('[data-testid="plan-card"]').first();
    const link = row.getByRole('link').first();
    const href = await link.getAttribute('href');
    expect(href).toMatch(/^\/plans\//);

    // A middle click opens the plan's address in a new tab, as a link does.
    const [popup] = await Promise.all([
      page.context().waitForEvent('page'),
      link.click({ button: 'middle' }),
    ]);
    await popup.waitForLoadState();
    expect(popup.url()).toContain(href);
    await popup.close();

    // The row menu opens at the row, by keyboard: the trigger takes the focus and Enter opens the menu.
    const trigger = row.getByRole('button').first();
    await trigger.focus();
    await page.keyboard.press('Enter');
    const menu = row.getByRole('menu');
    await expect(menu).toBeVisible();
    await expect(menu.locator('[role="menuitem"]:focus')).toHaveCount(1);
    await page.keyboard.press('ArrowDown');
    await expect(menu.locator('[role="menuitem"]:focus')).toHaveCount(1);
  });

  test('keeps a row in place while a live event refreshes the list', async ({ page, request }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    const row = page.locator('[data-testid="plan-card"]').first();
    const link = row.getByRole('link').first();
    await link.focus();
    const handle = await link.elementHandle();

    const refreshed = page.waitForResponse(
      (res) => res.url().includes('/api/v1/projects') && res.request().method() === 'GET',
    );
    const broadcast = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: { event: 'project.changed', data: {} },
    });
    expect(broadcast.ok()).toBeTruthy();
    await refreshed;

    // The old answer stays: no skeleton, the same node, still focused.
    await expect(page.locator('.skeleton')).toHaveCount(0);
    await expect(link).toBeFocused();
    expect(await handle.evaluate((el) => el.isConnected)).toBe(true);
  });

  test('renders the plan row menu as an icon button named for its row', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    const rows = page.locator('[data-testid="plan-card"]');
    await expect(rows).toHaveCount(3);

    const rowMenus = page.locator('[data-testid="plan-card"] [data-testid^="overview-actions-"]');
    const count = await rowMenus.count();
    expect(count).toBeGreaterThanOrEqual(2);
    for (let i = 0; i < count; i += 1) {
      const btn = rowMenus.nth(i);
      await expect(btn).toHaveClass(/\bicon-btn\b/);
      await expect(btn.locator('.ui-icon')).toBeVisible();
      expect((await btn.getAttribute('aria-label'))?.trim()).toBeTruthy();
      expect((await btn.innerText()).trim()).toBe('');
    }
  });

  test('the rail item opens running work after ended work was open, and a reload of the unfilled /overview stays unfilled', async ({
    page,
  }) => {
    await page.getByRole('button', { name: /^Ended work/i }).click();
    await expect(page.locator('.ended-view')).toBeVisible();
    await expect(page).toHaveURL(/mode=ended/);

    await page.locator('.nav-rail').getByRole('link', { name: /Running work/i }).click();
    await expect(page.locator('.ended-view')).toHaveCount(0);
    await expect(page.locator('[data-testid="plan-card"]').first()).toBeVisible();
    await expect(page).not.toHaveURL(/mode=ended/);

    // Record another project and grouping in localStorage, then reload a marked unfilled /overview.
    await page.locator('.project-list').getByRole('link', { name: /pm-mcp-core/i }).click();
    await expect(page.locator('.project-title')).toContainText('pm-mcp-core');
    await page.getByRole('radio', { name: /by epic/i }).click();
    await expect(page.getByRole('radio', { name: /by epic/i })).toHaveAttribute(
      'aria-checked',
      'true',
    );

    await page.evaluate(() => {
      window.history.pushState({ path: '/overview', pmApp: true }, '', '/overview');
    });
    await page.reload();
    await expect(page.locator('.overview')).toBeVisible();
    await expect(page).toHaveURL(/\/overview$/);
    await expect(page.getByRole('radio', { name: /by plan/i })).toHaveAttribute(
      'aria-checked',
      'true',
    );
    await expect(page.locator('.project-row .row-link--current')).toContainText('pm-mcp-clients');
  });

  test('leads to the waiting setup from the head and says under the grey starts why (WR2-004)', async ({
    page,
  }) => {
    await page
      .locator('.project-list')
      .getByRole('link', { name: /plan-marshall/i })
      .click();
    await expect(page.locator('.project-title')).toContainText('plan-marshall');

    const head = page.locator('.project-header');
    const setup = head.getByRole('button', { name: 'Continue the setup' });
    await expect(setup).toBeVisible();
    // The way to the setup is the head's one filled act; the starts stay, grey.
    await expect(head.locator('.btn--primary')).toHaveCount(1);
    await expect(setup).toHaveClass(/btn--primary/);
    const start = head.getByRole('button', { name: 'Start the plan' });
    await expect(start).toBeDisabled();
    await expect(head.getByRole('button', { name: 'Start the epic' })).toBeDisabled();

    // One visible line under the acts says why.
    const reason = head.getByTestId('project-setup-first');
    await expect(reason).toBeVisible();
    await expect(reason).toHaveText('Finish the setup first.');
    const startBox = await start.boundingBox();
    const reasonBox = await reason.boundingBox();
    expect(reasonBox.y).toBeGreaterThanOrEqual(startBox.y + startBox.height);

    await setup.click();
    await expect(page).toHaveURL(/\/projects\/onboarding/);
  });
});
