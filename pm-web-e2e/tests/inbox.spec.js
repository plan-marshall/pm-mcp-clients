import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';

/**
 * The start page: the list of what waits (UC-PLN-7; needs-and-find.adoc, What Waits).
 *
 * It is `/`, the list column of the lens What waits: the rows in the order the runtime serves them
 * (blocking first), each with its reason, the second line and the act that opens its place; an item
 * resolved in another client leaves with the quiet notice; and nothing waits shows the empty state
 * with the running work.
 */
test.describe('The start page: what waits', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'running-work');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('lists what waits in the served order, blocking first', async ({ page, request }) => {
    await page.goto('/');
    await expect(page.getByTestId('inbox-view')).toBeVisible();

    const rows = page.getByTestId('inbox-row');
    await expect(rows.first()).toBeVisible();

    // The runtime's own order, read with the browser's pairing: the client keeps it and sorts nothing.
    const secret = await page.evaluate(() => localStorage.getItem('pm_device_secret'));
    const answer = await request.get(`${MOCK_RUNTIME_URL}/api/v1/machine/needs-operator?page=1`, {
      headers: { Authorization: `Bearer ${secret}` },
    });
    expect(answer.ok()).toBeTruthy();
    const served = (await answer.json()).items;

    const shown = await rows.evaluateAll((elements) =>
      elements.map((element) => element.getAttribute('data-kind')),
    );
    expect(shown).toEqual(served.map((item) => item.kind));
    expect(shown.length).toBeGreaterThan(5);

    // Every item carries one value of the one vocabulary; blocking first: no item that blocks
    // nothing stands above one that blocks work, and everything below the first free item blocks
    // nothing.
    expect(served.every((item) => typeof item.blocks === 'string' && item.blocks.length > 0)).toBe(
      true,
    );
    const firstFree = served.findIndex((item) => item.blocks === 'nothing');
    expect(firstFree).toBeGreaterThan(0);
    expect(served.slice(0, firstFree).every((item) => item.blocks !== 'nothing')).toBe(true);
    expect(served.slice(firstFree).every((item) => item.blocks === 'nothing')).toBe(true);

    // A decision carries no reason badge; every other kind names its reason.
    const decision = page.locator('[data-testid="inbox-row"][data-kind="decision"]').first();
    await expect(decision.locator('.reason-badge')).toHaveCount(0);
    const held = page.locator('[data-testid="inbox-row"][data-kind="held"]').first();
    await expect(held.locator('.reason-badge')).toContainText('held');
    await expect(held.getByTestId('inbox-detail')).toContainText('waits since');
    await expect(held.getByTestId('inbox-detail')).toContainText('blocks the plan');
  });

  test('keeps the reason left of the act on the first line at 1024 px, and below the name only where the two do not fit (WR2-035)', async ({
    page,
  }) => {
    /** Where the name, the reason and the act of every row with a reason stand. */
    const places = () =>
      page.locator('[data-testid="inbox-row"]:has(.reason-badge)').evaluateAll((rows) =>
        rows.map((row) => {
          const title = row.querySelector('.row-link__title').getBoundingClientRect();
          const reason = row.querySelector('.reason-badge').getBoundingClientRect();
          const act = row.querySelector('.row-link__acts').getBoundingClientRect();
          const sameLine = (a, b) => a.top < b.bottom && a.bottom > b.top;
          return {
            name: row.querySelector('.row-link__title').textContent.trim(),
            reasonOnNameLine: sameLine(reason, title),
            reasonLeftOfAct: reason.right <= act.left + 1,
            reasonBelowName: reason.top >= title.bottom - 1,
            actOnNameLine: sameLine(act, title),
          };
        }),
      );

    for (const locale of ['en', 'de']) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);

      await page.setViewportSize({ width: 1024, height: 900 });
      await page.goto('/');
      await expect(page.getByTestId('inbox-row').first()).toBeVisible();
      await expect(page.locator('html')).toHaveAttribute('lang', locale);
      const wide = await places();
      expect(wide.length).toBeGreaterThan(3);
      for (const row of wide) {
        const where = `1024 px ${locale}: ${row.name}`;
        expect(row.reasonOnNameLine, `${where}: the reason stands on the name's line`).toBe(true);
        expect(row.reasonLeftOfAct, `${where}: the reason stands left of the act`).toBe(true);
        expect(row.actOnNameLine, `${where}: the act stands on the name's line`).toBe(true);
      }

      await page.setViewportSize({ width: 390, height: 800 });
      await expect(page.getByTestId('inbox-row').first()).toBeVisible();
      for (const row of await places()) {
        const where = `390 px ${locale}: ${row.name}`;
        // The act never leaves the first line; the reason is beside the name or on the line below.
        expect(row.actOnNameLine, `${where}: the act stands on the name's line`).toBe(true);
        expect(
          (row.reasonOnNameLine && row.reasonLeftOfAct) || row.reasonBelowName,
          `${where}: the reason stands before the act or below the name`,
        ).toBe(true);
      }
    }
  });

  test('opens the place of each act', async ({ page }) => {
    await page.goto('/');

    // A due cleanup opens the cleanup job.
    const cleanup = page.locator('[data-testid="inbox-row"][data-kind="cleanup_due"]').first();
    await cleanup.getByRole('button', { name: 'Clean up' }).click();
    await expect(page).toHaveURL(/\/system\/cleanup$/);

    // A credential opens the settings' providers.
    await page.goto('/');
    const credential = page.locator('[data-testid="inbox-row"][data-kind="credential"]').first();
    await credential.getByRole('button', { name: 'Renew' }).click();
    await expect(page).toHaveURL(/\/settings\?tab=credentials$/);

    // An item that belongs to a plan opens the plan.
    await page.goto('/');
    const held = page.locator('[data-testid="inbox-row"][data-kind="held"]').first();
    await held.getByRole('button').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay$/);
    await expect(page.getByTestId('plan-view')).toBeVisible();
  });

  test('lets an item resolved in another client leave, with the quiet notice', async ({
    page,
    request,
  }) => {
    await page.goto('/');
    await expect(
      page.locator('[data-testid="inbox-row"][data-kind="decision"]').first(),
    ).toBeVisible();

    // Another client resolves what waits: the runtime serves a list without those items and
    // announces the change on the stream.
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/overview.needs-changed`);
    expect(moved.ok()).toBeTruthy();

    await expect(page.locator('[data-testid="inbox-row"][data-kind="decision"]')).toHaveCount(0, {
      timeout: 15000,
    });
    // The list still holds what waits, and the frame's polite region names what left.
    await expect(page.getByTestId('inbox-row').first()).toBeVisible();
    await expect
      .poll(
        () =>
          page.evaluate(() =>
            [...document.querySelectorAll('[aria-live="polite"]')]
              .map((region) => (region.textContent ?? '').trim())
              .join(' '),
          ),
        { timeout: 15000 },
      )
      .toContain('was resolved in another client');
  });

  test('shows the same total in the rail, the tab title and the list', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByTestId('inbox-view')).toBeVisible();

    const entries = page.getByTestId('nav-rail').locator('.nav-rail__item');
    await expect(entries.first()).toContainText('What waits');
    await expect(page.getByTestId('nav-inbox-btn')).toHaveAttribute('aria-current', 'page');

    const count = ((await page.getByTestId('inbox-count').textContent()) ?? '').replace(/\D/g, '');
    expect(count).not.toBe('');
    // The rail's badge carries the attention form with the same figure ("! 18").
    await expect(
      page.getByTestId('nav-inbox-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText(new RegExp(`^!\\s*${count}$`));
    await expect(page).toHaveTitle(new RegExp(`${count} items? waits?`));
  });

  test('shows the empty state when nothing waits', async ({ page, request }) => {
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/overview.empty`);
    expect(moved.ok()).toBeTruthy();

    await page.goto('/');

    const empty = page.getByTestId('inbox-empty');
    await expect(empty).toBeVisible();
    await expect(empty).toContainText('Nothing waits for you.');
    await expect(page.getByTestId('inbox-row')).toHaveCount(0);
  });
});
