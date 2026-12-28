import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * The critical journeys at phone width (WEB-1): the onboarding wizard and the running-work
 * overview must render without a horizontal scrollbar and keep their controls reachable.
 *
 * The two viewports are the narrowest the design promises (320x568) and a common phone
 * (375x667); the layout collapses the sidebar and the card headers below 768px.
 */

const PHONES = [
  { label: '320x568', width: 320, height: 568 },
  { label: '375x667', width: 375, height: 667 },
];

async function useScenario(request, scenario) {
  const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
    data: { scenario },
  });
  expect(res.ok()).toBeTruthy();
}

async function pair(page, path = '/pair#code=KXQB-MRTN') {
  await page.goto('/');
  await startAsAskedBrowser(page);
  await page.goto(path);
  await expect(page.locator('.app-header__machine .chip')).toBeVisible();
}

async function expectNoHorizontalOverflow(page) {
  const overflow = await page.evaluate(
    () => Math.max(
          document.documentElement.scrollWidth - document.documentElement.clientWidth,
          // The frame's content is its own scroller and clips what leaves it sideways.
          (document.querySelector('#main-content')?.scrollWidth ?? 0) -
            (document.querySelector('#main-content')?.clientWidth ?? 0),
        ),
  );
  expect(overflow).toBeLessThanOrEqual(1);
}

async function expectWithinViewport(page, locator, width) {
  await expect(locator).toBeVisible();
  const box = await locator.boundingBox();
  expect(box).not.toBeNull();
  expect(box.x).toBeGreaterThanOrEqual(0);
  expect(box.x + box.width).toBeLessThanOrEqual(width + 1);
}

test.describe('Mobile viewports (WEB-1)', () => {
  for (const phone of PHONES) {
    test(`onboarding renders without horizontal overflow at ${phone.label}`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width: phone.width, height: phone.height });
      await useScenario(request, 'onboarding');
      await pair(page);
      await expect(page).toHaveURL(/\/onboarding$/);

      await expect(page.getByTestId('onboarding-view')).toBeVisible();
      await expectNoHorizontalOverflow(page);

      const begin = page.getByRole('button', { name: /Begin with step 1/i });
      await expectWithinViewport(page, begin, phone.width);

      await begin.click();
      await expect(page.getByTestId('language-screen')).toBeVisible();
      await expectNoHorizontalOverflow(page);
    });

    test(`running work keeps its attention band and cards reachable at ${phone.label}`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width: phone.width, height: phone.height });
      await useScenario(request, 'running-work');
      await pair(page);

      const overviewNav = page
        .locator('.bottom-bar')
        .getByRole('link', { name: /Running work/i });
      await expectWithinViewport(page, overviewNav, phone.width);
      await overviewNav.click();

      await expect(page.locator('.overview')).toBeVisible();
      // One column: the list of the lens stands alone until a project is chosen, and the chosen
      // project then stands alone with Up to the list (`navigation.adoc#phone`, WR2-077).
      await expect(page.getByTestId('triage-list')).toBeVisible();
      await expect(page.locator('.plan-card')).toHaveCount(0);
      await expectNoHorizontalOverflow(page);
      await page.locator('[data-testid^="project-row-"]').first().click();
      await expect(page).toHaveURL(/\/overview\?project=/);
      await expect(page.getByTestId('triage-detail').getByTestId('up-link')).toBeVisible();
      // The layout test needs some plan card at phone width; which plan it is does not matter.
      await expect(page.locator('.plan-card').first()).toBeVisible();
      await expect(page.locator('.reason-badge').first()).toBeVisible();
      await expectNoHorizontalOverflow(page);

      const cardAction = page.locator('.plan-card [data-testid^="overview-actions-"]').first();
      await expectWithinViewport(page, cardAction, phone.width);
      await expectNoHorizontalOverflow(page);
    });

    test(`reports filter and the triage pane stay usable at ${phone.label}`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width: phone.width, height: phone.height });
      await useScenario(request, 'reports');
      await pair(page);

      // The reports sit in the More sheet on a phone (needs-and-find.adoc, The Route and the Rail).
      await page.getByTestId('bottom-more').click();
      await page.getByTestId('sheet-reports').click();
      await expect(page.locator('.reports-view')).toBeVisible();
      await expect(page.locator('[data-testid="triage-page"]')).toBeVisible();

      const filter = page.getByTestId('filter-input');
      await expectWithinViewport(page, filter, phone.width);
      await filter.fill('overlap with relay-auth-v2');
      await expect(page.locator('.report-card')).toHaveCount(1);
      await expectNoHorizontalOverflow(page);

      // Below the triage breakpoint the window shows one column: with nothing selected that column
      // is the list, and the object column is not rendered at all.
      await filter.fill('');
      await expect(page.locator('.report-card').first()).toBeVisible();
      await expect(page.locator('[data-testid="triage-list"]')).toHaveCount(1);
      await expect(page.locator('[data-testid="triage-detail"]')).toHaveCount(0);
      await page
        .locator('.report-card', { hasText: 'Ended: merged (#214)' })
        .getByRole('button', { name: /Show the details/i })
        .click();
      await expect(page.locator('.completion-report')).toBeVisible();
      // The object column takes the only column; the list is out of the window, not moved aside.
      await expect(page.locator('[data-testid="triage-list"]')).toHaveCount(0);
      await expectNoHorizontalOverflow(page);
    });
  }

  test('carries four labelled destinations in the bottom bar', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'fully-onboarded');
    await pair(page);

    const bar = page.getByTestId('bottom-bar');
    await expect(bar).toBeVisible();
    // The three destinations are links now (a middle click and a copied address work); More opens
    // the sheet and stays the bar's only button.
    await expect(bar.getByRole('link')).toHaveCount(3);
    await expect(bar.getByRole('button')).toHaveCount(1);
    for (const name of [/What waits/i, /Running work/i, /Decisions/i]) {
      const item = bar.getByRole('link', { name });
      await expect(item).toBeVisible();
      await expect(item).toHaveText(/\S/);
    }
    const more = bar.getByRole('button', { name: /More/i });
    await expect(more).toBeVisible();
    await expect(more).toHaveText(/\S/);

    await expect(page.getByTestId('nav-rail')).toBeHidden();

    // The rail is hidden on a phone, so the counts it carries must stand beside the labels here.
    // The reports moved into the More sheet, so More carries their unread count.
    await expect(
      page.getByTestId('bottom-decisions-count').locator('[aria-hidden="true"]'),
    ).toHaveText('3');
    await expect(
      page.getByTestId('bottom-more-count').locator('[aria-hidden="true"]'),
    ).toHaveText('5');

    await more.click();
    const sheet = page.getByTestId('dialog');
    await expect(sheet).toBeVisible();
    await expect(page.getByTestId('sheet-group-work')).toBeVisible();
    await expect(page.getByTestId('sheet-group-records')).toBeVisible();
    await expect(page.getByTestId('sheet-group-machine')).toBeVisible();

    // The theme and the language are no longer in the sheet: on a phone they live on the entry
    // pages and in Settings → This browser.
    await expect(page.getByTestId('sheet-theme-light')).toHaveCount(0);
    await expect(page.getByTestId('sheet-group-frame')).toHaveCount(0);

    await page.getByTestId('sheet-system').click();
    await expect(page).toHaveURL(/\/system$/);
    await expect(page.getByTestId('dialog')).toHaveCount(0);
  });

  // WR2-053: the sheet had no close a person could see, and none of the counts of the rail.
  test('shows the counts and a close in the More sheet at 390 px', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'fully-onboarded');
    await pair(page);
    await page.goto('/overview');

    for (const { locale, close } of [
      { locale: 'en', close: 'Close' },
      { locale: 'de', close: 'Schließen' },
    ]) {
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.reload();
      await page.getByTestId('bottom-more').click();

      const sheet = page.getByTestId('dialog');
      await expect(sheet.getByTestId('sheet-decisions-count')).toContainText('3');
      await expect(sheet.getByTestId('sheet-reports-count')).toContainText('5');
      const button = sheet.getByRole('button', { name: close });
      await expectWithinViewport(page, button, 390);
      const title = await sheet.getByRole('heading', { level: 2 }).boundingBox();
      const box = await button.boundingBox();
      expect(box.x).toBeGreaterThanOrEqual(title.x + title.width);
      expect(box.height).toBeGreaterThanOrEqual(44);

      await button.click();
      await expect(sheet).toHaveCount(0);
      await expect(page.getByTestId('bottom-more')).toBeFocused();
    }
  });

  // WR2-038: the trail was cut in the middle of a letter, "Laufenc / does-" and "Work / What wai".
  for (const width of [390, 320]) {
    test(`ends a word of the trail with an ellipsis and keeps the way up at ${width} px`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width, height: 844 });
      await useScenario(request, 'fully-onboarded');
      await pair(page);

      for (const locale of ['en', 'de']) {
        await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
        for (const path of [
          '/',
          '/overview',
          '/plans/fix-relay',
          '/plans/a-plan-that-does-not-exist',
        ]) {
          await page.goto(path);
          const trail = page.getByTestId('breadcrumb');
          await expect(trail).toBeVisible();
          const seen = await trail.evaluate((element) => ({
            // Every word stands inside a box that ends what it cannot hold with an ellipsis.
            cut: [...element.querySelectorAll('.breadcrumb__text, .breadcrumb__head')]
              .filter((text) => text.scrollWidth > text.clientWidth + 1)
              .filter((text) => !text.closest('.breadcrumb__item--up'))
              .filter((text) => text.closest('li').getClientRects().length > 0)
              .every((text) => getComputedStyle(text).textOverflow === 'ellipsis'),
            right: Math.max(
              ...[...element.querySelectorAll('li')].map((li) => li.getBoundingClientRect().right),
            ),
            actions: document.querySelector('.app-header__actions').getBoundingClientRect().left,
          }));
          expect(seen.cut, `${locale} ${path}`).toBe(true);
          expect(seen.right, `${locale} ${path}`).toBeLessThanOrEqual(seen.actions);
        }

        // The mark of the segment above stands for its name and leads there.
        await page.goto('/plans/fix-relay');
        await expect(page.getByTestId('plan-view')).toBeVisible();
        const up = page.getByTestId('breadcrumb').getByRole('link');
        await expect(up).toHaveCount(1);
        await up.click();
        await expect(page).not.toHaveURL(/\/plans\//);
      }
    });
  }

  // WR2-039: a heading of two lines printed one line over the other, on the 20 px line of the body.
  test('gives every heading a line higher than its letters at 390 px', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'fully-onboarded');
    await pair(page);

    for (const path of ['/overview', '/decisions', '/reports', '/system', '/plans/fix-relay']) {
      await page.goto(path);
      const headings = page.locator('#main-content').locator('h1, h2, h3, h4, h5, h6');
      await expect(headings.first()).toBeVisible();
      const tight = await headings.evaluateAll((elements) =>
        elements
          .map((element) => ({ text: element.textContent, style: getComputedStyle(element) }))
          .filter(({ style }) => parseFloat(style.lineHeight) < 1.2 * parseFloat(style.fontSize))
          .map(({ text }) => text),
      );
      expect(tight, path).toEqual([]);
    }
  });

  // WR2-270: a control reached by the keyboard stopped under the bottom bar.
  test('stops a focused control clear of the bottom bar at 390 px', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'fully-onboarded');
    await pair(page);
    await page.goto('/system');
    await expect(page.getByTestId('system-view')).toBeVisible();

    const bar = await page.getByTestId('bottom-bar').boundingBox();
    const main = page.locator('#main-content');
    await main.focus();
    let walked = 0;
    for (;;) {
      await page.keyboard.press('Tab');
      const bottom = await main.evaluate((element) => {
        const active = document.activeElement;
        return element.contains(active) ? active.getBoundingClientRect().bottom : null;
      });
      if (bottom === null) break;
      expect(bottom).toBeLessThanOrEqual(bar.y);
      walked += 1;
    }
    expect(walked).toBeGreaterThan(3);
  });

  test('keeps every route without horizontal scroll at 390 px', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'fully-onboarded');
    await pair(page);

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
      { path: '/settings?tab=setup', view: '[data-testid="settings-panel-setup"]' },
      { path: '/projects/onboarding', view: '[data-testid="project-onboarding-view"]' },
    ];

    for (const route of routes) {
      await page.goto(route.path);
      await expect.soft(page.getByTestId('bottom-bar')).toBeVisible();
      // The routed view renders after its data: measure the page once it is on screen, not while
      // the loading state still owns the body.
      await expect.soft(page.locator(route.view)).toBeVisible();
      await expectNoHorizontalOverflow(page);
    }
  });

  test('keeps the start and decomposition pages without horizontal scroll at 390 px', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });

    // These two pages need a scenario of their own, so they stand beside the route sweep above.
    const pages = [
      {
        scenario: 'start-epic-adopt',
        path: '/entries/ent-7a2e4f01',
        view: '[data-testid="start-view"]',
      },
      {
        scenario: 'decomposition',
        path: '/epics/relay-hardening/decomposition?project=pm-mcp-clients',
        view: '[data-testid="epic-decomposition"]',
      },
    ];

    for (const entry of pages) {
      await useScenario(request, entry.scenario);
      await pair(page);
      await page.goto(entry.path);
      await expect(page.locator(entry.view)).toBeVisible({ timeout: 15000 });
      await expectNoHorizontalOverflow(page);
    }
  });

  // WR2-070: a running plan names no primary act, so its first act is outlined on a phone as it is
  // at 1440, and no act of its head is the filled one.
  test('draws the first act of a running plan outlined, not filled, at 390 px', async ({
    page,
    request,
  }) => {
    // The control scenario holds fix-relay as a running plan: its acts are pause, chat and the menu.
    await useScenario(request, 'control');
    await pair(page);

    for (const width of [1440, 390]) {
      await page.setViewportSize({ width, height: 844 });
      await page.goto('/plans/fix-relay');
      await expect(page.getByTestId('plan-title')).toHaveText('Fix Relay Transport');
      const pause = page.getByTestId('action-pause');
      await expect(pause, `Pause is in the head at ${width} px`).toBeVisible();
      await expect(pause).toHaveClass(/btn--secondary/);
      const bar = page.getByTestId('action-bar').filter({ has: pause });
      await expect(bar.locator('.btn--primary')).toHaveCount(0);
    }
  });

  // WR2-048: tabs that run out of a phone's window show an edge, in both languages.
  for (const locale of ['en', 'de']) {
    test(`fades the settings tabs towards the tabs that follow at 390 px (${locale})`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width: 390, height: 844 });
      await useScenario(request, 'fully-onboarded');
      await pair(page);
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.goto('/settings');
      await expect(page.getByTestId('settings-view')).toBeVisible();

      const tabs = page.getByTestId('settings-view').getByRole('tablist').first();
      await expect(tabs).toBeVisible();
      expect(
        await tabs.evaluate((list) => list.scrollWidth > list.clientWidth + 1),
        'the settings tabs do not fit a phone',
      ).toBe(true);

      // More tabs follow behind the end: the list is marked there and the mark is drawn.
      await expect(tabs).toHaveAttribute('data-scroll-end', '');
      await expect(tabs).not.toHaveAttribute('data-scroll-start');
      expect(await tabs.evaluate((list) => getComputedStyle(list).maskImage)).toContain(
        'linear-gradient',
      );

      // At the last tab the end is whole again and the start is the edge that hides tabs.
      await tabs.getByRole('tab', { selected: true }).focus();
      await page.keyboard.press('End');
      await expect(tabs).not.toHaveAttribute('data-scroll-end');
      await expect(tabs).toHaveAttribute('data-scroll-start', '');
      await expectWithinViewport(page, tabs.getByRole('tab').last(), 390);
    });
  }

  test('shows the pairing page’s own language and theme choices on a phone', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await useScenario(request, 'web-pairing');
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/pair');

    // A page with no destination carries no bottom bar; the page itself carries the two choices.
    await expect(page.getByTestId('bottom-bar')).toHaveCount(0);
    await expect(page.getByTestId('pairing-preferences')).toBeVisible();
    await expect(page.getByTestId('pairing-language-toggle')).toBeVisible();
    await expect(page.getByTestId('pairing-theme-dark')).toBeVisible();
  });

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup for the suites that run after this one.
    }
  });
});
