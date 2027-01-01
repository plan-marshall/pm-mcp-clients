import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';

/**
 * The list separation rule at 1024 px: one list of each kind reads a computed 1px solid rule in
 * `--color-border` under its elements. This is the only place the computed separator is asserted;
 * the component tests read the rule text through `stylesheetOf`.
 */

/**
 * @param {import('@playwright/test').Page} page the running app
 * @param {string} selector the element that carries the separator
 * @returns {Promise<{width: string, style: string, color: string}>} its computed bottom border
 */
async function separatorOf(page, selector) {
  const element = page.locator(selector).first();
  await expect(element, selector).toBeVisible();
  return element.evaluate((node) => {
    const style = getComputedStyle(node);
    return {
      width: style.borderBottomWidth,
      style: style.borderBottomStyle,
      color: style.borderBottomColor,
    };
  });
}

/**
 * @param {import('@playwright/test').Page} page the running app
 * @returns {Promise<string>} the browser-resolved colour of `--color-border`
 */
async function expectedBorderColor(page) {
  return page.evaluate(() => {
    const probe = document.createElement('span');
    probe.style.borderBottom = '1px solid var(--color-border)';
    document.body.appendChild(probe);
    const color = getComputedStyle(probe).borderBottomColor;
    probe.remove();
    return color;
  });
}

/**
 * @param {import('@playwright/test').Page} page the running app
 * @param {string} selector the element that carries the separator
 */
async function expectSeparator(page, selector) {
  const separator = await separatorOf(page, selector);
  expect(separator.width, selector).toBe('1px');
  expect(separator.style, selector).toBe('solid');
  expect(separator.color, selector).toBe(await expectedBorderColor(page));
}

test.describe('List separation at 1024 px', () => {
  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('reads the flat, grouped, table, horizontal and palette separators', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 1024, height: 900 });
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);

    // Flat list: a RowLink row of the project explorer.
    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
    await expectSeparator(page, '[data-testid="section-all-projects"] .row-link');

    // The rule is straight, and the row's content is centred between the rule above and its own
    // (WR2-283).
    const rows = await page
      .locator('[data-testid="section-all-projects"] .row-link')
      .evaluateAll((elements) =>
        elements.map((row) => {
          const style = getComputedStyle(row);
          const box = row.getBoundingClientRect();
          const content = row.querySelector('.row-link__grid').getBoundingClientRect();
          return {
            radii: [style.borderBottomLeftRadius, style.borderBottomRightRadius],
            above: content.top - box.top,
            below: box.bottom - parseFloat(style.borderBottomWidth) - content.bottom,
          };
        }),
      );
    expect(rows.length).toBeGreaterThan(0);
    for (const row of rows) {
      expect(row.radii).toEqual(['0px', '0px']);
      expect(Math.abs(row.above - row.below)).toBeLessThanOrEqual(1);
    }

    // Grouped list: a report group head and its report rows.
    await page.goto('/reports');
    await expect(page.locator('.reports-tree')).toBeVisible();
    await expectSeparator(page, '.project-header');
    // Every report row carries the rule but the one that ends a project's card: the card's edge
    // follows it (WR2-361).
    const cards = await page
      .locator('.project-section')
      .evaluateAll((sections) =>
        sections.map((section) =>
          [...section.querySelectorAll('.report-card')].map(
            (row) => getComputedStyle(row).borderBottomWidth,
          ),
        ),
      );
    expect(cards.length).toBeGreaterThan(0);
    for (const rules of cards) {
      expect(rules.at(-1)).toBe('0px');
      expect(rules.slice(0, -1).every((width) => width === '1px')).toBe(true);
    }
    expect(cards.some((rules) => rules.length > 1)).toBe(true);
    await expectSeparator(page, '.report-card:not(:last-child)');

    // Table: a DataTable on System. In a card of two columns the table is narrower than its
    // columns need and stacks: the rule then closes the row, not each of its cells.
    await page.goto('/system');
    await expect(page.getByTestId('system-view')).toBeVisible();
    await expectSeparator(page, '.data-table[data-stack] tbody tr.data-table__row');

    // Horizontal sequence: the project onboarding step line.
    await page.goto('/projects/onboarding');
    await expect(page.getByTestId('project-onboarding-view')).toBeVisible();
    await expectSeparator(page, '.step-line__item');

    // Chat and palette: a command palette result.
    await page.goto('/projects');
    await page.getByTestId('search-trigger').click();
    await expect(page.getByTestId('command-palette')).toBeVisible();
    await page.getByTestId('command-palette-field').fill('relay');
    await expect(page.getByTestId('command-palette-match').first()).toBeVisible();
    await expectSeparator(page, '.command-palette__row');
  });

  test('reads the key-value and tree separators', async ({ page, request }) => {
    await page.setViewportSize({ width: 1024, height: 900 });
    await switchScenario(request, 'running-work');
    await pair(page, request);

    // Key-value list: the shared component's fixture on the development page.
    await page.goto('/dev/components');
    await expect(page.locator('.key-value-list').first()).toBeVisible();
    await expectSeparator(page, '.key-value-list dt');

    // Tree and outline: the plan's outline deliverables.
    await page.goto('/plans/fix-relay?tab=intent');
    await expect(page.getByTestId('outline-panel')).toBeVisible();
    await expectSeparator(page, '.outline-deliverable');
  });
});
