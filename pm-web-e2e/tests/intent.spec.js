import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { auditViewA11y, formatViolation } from './helpers/a11y.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * The plan's intent and its outline on the development page (design
 * `intent-and-outline.adoc#intent`, `#outline`, `#builder`), and the epic's intent (design
 * `#epic-destination`, `#epic-rest`).
 *
 * The fixture there reads the mock runtime's `fix-relay` and `relay-hardening` records through the
 * real client, so this walk covers the read routes, the panels that draw them and the words of both
 * languages. The panels are shown on `/dev/components` until PLAN-55 places them in the plan's Intent
 * tab and PLAN-58/PLAN-59 in the epic's and the project's.
 */

/** The fixture's own hook, one per theme: each id names the fixture of that theme alone. */
const FIXTURES = { light: 'intent-fixture-light', dark: 'intent-fixture-dark' };

/** The epic's intent panel inside the fixture, one per theme. */
const EPIC_FIXTURES = { light: 'epic-fixture-light', dark: 'epic-fixture-dark' };

/**
 * @param {import('@playwright/test').Page} page the running app
 * @param {string} locale the interface locale the app boots in
 */
async function openFixtureIn(page, locale) {
  await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
  await page.goto('/dev/components');
  await expect(page.getByTestId(FIXTURES.light)).toHaveCount(1);
  await expect(page.getByTestId(FIXTURES.dark)).toHaveCount(1);
}

test.describe('The plan intent and outline panels', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'running-work' },
    });
    expect(res.ok()).toBeTruthy();

    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine: mock-machine');
  });

  test('opens the Intent tab of a plan from its address', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/plans/fix-relay?tab=intent');

    // The address opens the tab, and the tab list reports it as selected.
    await expect(page.getByTestId('plan-panel-host')).toBeVisible();
    await expect(page.getByRole('tab', { name: 'Intent' })).toHaveAttribute(
      'aria-selected',
      'true',
    );

    // The three panels stand in the order the design names: the intent, the builder check, the outline.
    await expect(page.getByTestId('plan-intent-panel')).toBeVisible();
    await expect(page.getByTestId('builder-check')).toBeVisible();
    await expect(page.getByTestId('outline-panel')).toBeVisible();
    const order = await page.evaluate(() =>
      Array.from(
        document.querySelectorAll(
          '[data-testid="plan-intent-panel"], [data-testid="builder-check"], [data-testid="outline-panel"]',
        ),
      ).map((element) => element.getAttribute('data-testid')),
    );
    expect(order).toEqual(['plan-intent-panel', 'builder-check', 'outline-panel']);
    await expect(page.getByTestId('intent-head')).toContainText('Intent · fix-relay');
  });

  test('refetches the plan intent on a live event that names the plan, and on no other', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/plans/fix-relay?tab=intent');
    await expect(page.getByTestId('intent-head')).toContainText('Intent · fix-relay');

    const reads = [];
    let processReads = 0;
    page.on('request', (request) => {
      if (request.url().includes('/api/v1/plans/fix-relay/intent')) {
        reads.push(request.url());
      }
      if (request.url().includes('/api/v1/plans/fix-relay/process')) {
        processReads += 1;
      }
    });

    // A phase change of another plan moves no part of this tab: the plan's own change is the
    // barrier. The tab is the intent's only reader now, so its own event costs one intent read; a
    // read for the foreign event would make the count two.
    await page.request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: { event: 'phase.changed', data: { plan_id: 'drop-legacy-api' } },
    });
    // The foreign event's own process read has been delivered: no intent read belongs to it.
    await expect.poll(() => processReads).toBe(1);
    const ownIntentRead = page.waitForRequest((request) =>
      request.url().includes('/api/v1/plans/fix-relay/intent'),
    );
    await page.request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: { event: 'phase.changed', data: { plan_id: 'fix-relay' } },
    });
    // The own event's intent read is the barrier: its request is recorded before the count is read.
    await ownIntentRead;
    expect(reads).toHaveLength(1);
  });

  test('says a failed refresh once, with one retry, in the tab', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    let intentAnswers = 0;
    await page.route('**/api/v1/plans/fix-relay/intent', async (route) => {
      intentAnswers += 1;
      if (intentAnswers > 1) {
        await route.fulfill({ status: 503, contentType: 'text/plain', body: 'unavailable' });
        return;
      }
      await route.continue();
    });
    let outlineAnswers = 0;
    await page.route('**/api/v1/plans/fix-relay/outline', async (route) => {
      outlineAnswers += 1;
      if (outlineAnswers > 1) {
        await route.fulfill({ status: 503, contentType: 'text/plain', body: 'unavailable' });
        return;
      }
      await route.continue();
    });

    await page.goto('/plans/fix-relay?tab=intent');
    await expect(page.getByTestId('intent-head')).toContainText('Intent · fix-relay');
    await expect(page.getByTestId('outline-panel')).toBeVisible();

    await page.request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: { event: 'phase.changed', data: { plan_id: 'fix-relay' } },
    });

    await expect(page.getByTestId('plan-intent-refresh-failed')).toContainText(
      'The record could not be read',
    );
    // One outage, one notice: no reader below the tab says it a second time.
    await expect(page.locator('[data-testid$="refresh-failed"]')).toHaveCount(1);
    await expect(page.locator('[data-testid$="refresh-retry"]')).toHaveCount(1);
    // Both records stay on screen beside the one notice.
    await expect(page.getByTestId('intent-head')).toBeVisible();
    await expect(page.getByTestId('outline-panel')).toBeVisible();
  });

  test('says refine has not written the intent for a plan the runtime has no record for', async ({
    page,
  }) => {
    await page.goto('/plans/profile-loader?tab=intent');

    await expect(page.getByTestId('plan-intent-none')).toHaveText(
      'Refine has not written the intent yet.',
    );
    await expect(page.getByTestId('plan-intent-panel')).toHaveCount(0);
  });

  test('draws a builder check that never ran as evidence with its reason', async ({ page }) => {
    await page.goto('/plans/relay-metrics?tab=intent');

    const builder = page.getByTestId('builder-check');
    await expect(builder.getByTestId('builder-state')).toContainText(
      'not run: The builder check task was lost before it could start.',
    );
    // A check that never ran is neither a pass nor a hold: it carries no state label of either tone.
    await expect(builder.locator('.status-label--success')).toHaveCount(0);
    await expect(builder.locator('.status-label--danger')).toHaveCount(0);
  });

  test('draws no builder check for a record that carries none', async ({ page }) => {
    await page.goto('/plans/relay-auth-v2?tab=intent');

    // The light-lane record carries no builder check, so the tab draws no such section.
    await expect(page.getByTestId('plan-intent-panel')).toBeVisible();
    await expect(page.getByTestId('builder-check')).toHaveCount(0);
  });

  test('says no non-goal is stated for the light lane record', async ({ page }) => {
    await page.goto('/plans/relay-auth-v2?tab=intent');

    await expect(page.getByTestId('intent-non-goals-none')).toHaveText('none stated');
    await expect(page.getByTestId('plan-intent-panel').locator('[data-non-goal-id]')).toHaveCount(0);
  });

  test('draws the intent, the builder check and the outline in English', async ({ page }) => {
    await openFixtureIn(page, 'en');
    const light = page.getByTestId(FIXTURES.light);

    // The head: the plan, its revision, the goal and the counts by verdict.
    const intent = light.getByTestId('plan-intent-panel');
    await expect(intent.getByTestId('intent-head')).toHaveText('Intent · fix-relay · revision 3');
    await expect(intent.getByTestId('intent-goal')).toContainText(
      'Make the relay reconnect without losing queued events.',
    );
    await expect(intent.getByTestId('intent-counts')).toHaveText(
      '4 criteria · 2 met · 1 not met · 1 not verified',
    );

    // The criteria carry their verdict and the reason one expansion away.
    await expect(intent.getByTestId('criterion-verdict-AC-004')).toHaveText('not met');
    await intent.getByTestId('criterion-reason-AC-004').click();
    await expect(intent.getByTestId('criterion-reason-text-AC-004')).toContainText(
      'The compatibility test still fails for the legacy event shape.',
    );
    await expect(intent.getByTestId('criterion-verdict-AC-003')).toHaveText('not verified');

    // The non-goals by the record's own ids, and the choices by who made them.
    await expect(intent.getByTestId('non-goal-NG-2')).toContainText(
      'Support more than one relay per machine.',
    );
    await expect(intent.getByTestId('choice-group-role')).toContainText("the model's call");
    await expect(intent.getByTestId('choice-DC-004')).toContainText(
      'evidence: pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java',
    );
    await expect(intent.getByTestId('choice-adr-DC-005')).toHaveText('contradicts ADR-0002');

    // The builder check waits, carries no bare recommendation marker and preselects nothing.
    const builder = light.getByTestId('builder-check');
    await expect(builder.getByTestId('builder-state')).toHaveText('questions wait');
    // The contract carries only the recommendation's boolean, so no bare marker is drawn.
    await expect(builder.getByTestId('builder-question-BQ-001')).not.toContainText('recommended');
    await expect(builder.locator('input')).toHaveCount(0);

    // The outline: the deliverables, the files with their intents, the dependencies.
    const outline = light.getByTestId('outline-panel');
    await expect(outline.getByTestId('outline-deliverable-1')).toContainText(
      '1 · Reconnect the relay',
    );
    await expect(outline.getByTestId('outline-file-1-0')).toContainText('replaced');
    await expect(outline.getByTestId('outline-depends-2')).toContainText(
      'depends on 1 · Reconnect the relay',
    );
  });

  test('draws both panels in the German catalogue', async ({ page }) => {
    await openFixtureIn(page, 'de');
    const light = page.getByTestId(FIXTURES.light);

    await expect(light.getByTestId('intent-head')).toHaveText('Absicht · fix-relay · Revision 3');
    await expect(light.getByTestId('intent-counts')).toHaveText(
      '4 Kriterien · 2 erfüllt · 1 nicht erfüllt · 1 nicht verifiziert',
    );
    await expect(light.getByTestId('non-goal-NG-1')).toContainText(
      'Change the on-disk queue format.',
    );
    await expect(light.getByTestId('builder-state')).toHaveText('Fragen warten');
  });

  test('draws the panels in both themes', async ({ page }) => {
    await openFixtureIn(page, 'en');

    for (const fixtureId of Object.values(FIXTURES)) {
      const fixture = page.getByTestId(fixtureId);
      await expect(fixture.getByTestId('plan-intent-panel')).toBeVisible();
      await expect(fixture.getByTestId('outline-panel')).toBeVisible();
      await expect(fixture.getByTestId('builder-check')).toBeVisible();
    }
  });

  test("draws the epic's intent with its verdicts, evidence and plans", async ({ page }) => {
    await openFixtureIn(page, 'en');
    const epic = page.getByTestId(FIXTURES.light).getByTestId(EPIC_FIXTURES.light);

    await expect(epic.getByTestId('epic-destination')).toHaveText(
      'The relay survives a dropped connection without losing an event.',
    );

    // The two decided checks, the one the review refused, and the one still pending.
    await expect(epic.getByTestId('epic-check-verdict-0')).toHaveText('met');
    await expect(epic.getByTestId('epic-check-verdict-1')).toHaveText('met');
    await expect(epic.getByTestId('epic-check-verdict-2')).toHaveText('not met');
    await expect(epic.getByTestId('epic-check-verdict-3')).toHaveText('pending');

    // The evidence stays text, one entry per line, and the last check carries none.
    await expect(epic.getByTestId('epic-check-evidence-0-0')).toHaveText(
      'evidence: pm://plans/fix-relay/report',
    );
    await expect(epic.getByTestId('epic-check-evidence-0-1')).toHaveText(
      'evidence: pm-relay/src/test/java/de/planmarshall/relay/RelayConnectionTest.java',
    );
    await expect(epic.getByTestId('epic-check-0').locator('a')).toHaveCount(0);
    await expect(epic.getByTestId('epic-check-evidence-3-0')).toHaveCount(0);

    // The non-goals, the questions not yet specified, and each plan's own criterion.
    await expect(epic.getByTestId('epic-non-goal-1')).toHaveText(
      'Support more than one relay per machine.',
    );
    await expect(epic.getByTestId('epic-question-1')).toHaveText(
      'Should reconnects be rate-limited per client?',
    );
    await expect(epic.getByTestId('epic-plan-fix-relay')).toContainText('Fix Relay Transport');
    await expect(epic.getByTestId('epic-plan-fix-relay-done-when-1')).toHaveText(
      'The queue keeps every accepted event.',
    );
    await expect(epic.getByTestId('epic-plan-queue-format')).toContainText('Keep the Queue');
  });

  test('draws the epic panel in the German catalogue', async ({ page }) => {
    await openFixtureIn(page, 'de');
    const fixture = page.getByTestId(FIXTURES.light);
    const epic = fixture.getByTestId(EPIC_FIXTURES.light);

    await expect(epic.getByTestId('epic-destination')).toHaveText(
      'The relay survives a dropped connection without losing an event.',
    );
    await expect(epic.getByTestId('epic-check-verdict-3')).toHaveText('ausstehend');
    await expect(epic.getByTestId('epic-non-goals')).toHaveText('Nicht-Ziele');
  });

  test('draws the epic panel in both themes', async ({ page }) => {
    await openFixtureIn(page, 'en');

    for (const theme of ['light', 'dark']) {
      const fixture = page.getByTestId(FIXTURES[theme]);
      await expect(
        fixture.getByTestId(EPIC_FIXTURES[theme]).getByTestId('epic-destination'),
      ).toBeVisible();
    }
  });

  test('passes the axe audit of both fixtures at phone width', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await openFixtureIn(page, 'en');

    // The audit reads the DOM as it stands, so both fixtures wait for their served content first:
    // a wrapper alone can be there while the record is still loading.
    for (const theme of ['light', 'dark']) {
      const fixture = page.getByTestId(FIXTURES[theme]);
      await expect(
        fixture.getByTestId(EPIC_FIXTURES[theme]).getByTestId('epic-destination'),
      ).toBeVisible();
    }

    const { violations, failing } = await auditViewA11y(page, {
      include: Object.values(EPIC_FIXTURES).map((id) => `[data-testid="${id}"]`),
    });
    const label = 'epic intent (en, phone)';
    for (const violation of violations) {
      if (!failing.includes(violation)) {
        console.log(`[a11y] ${formatViolation(label, violation)}`);
      }
    }
    const failures = failing.map((violation) => formatViolation(label, violation));
    expect(failures, `serious accessibility issues found:\n${failures.join('\n')}`).toEqual([]);
  });
});
