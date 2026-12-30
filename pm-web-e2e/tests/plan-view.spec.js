import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { openPlan } from './helpers/plans.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * @param {string} iso an instant of the mock's journal
 * @returns {string} its clock as the app draws it, in the time zone the browser runs in
 */
function clockOf(iso) {
  const moment = new Date(iso);
  return [moment.getHours(), moment.getMinutes(), moment.getSeconds()]
    .map((part) => String(part).padStart(2, '0'))
    .join(':');
}

test.describe('Plan and Epic Views (UC-PLN-1, UC-PLN-5)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch mock runtime to plan-view scenario
    const switchRes = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'plan-view' },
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

  test('views the plan head on the object page and the process tree', async ({ page }) => {
    // Open the fix-relay plan from the overview.
    await openPlan(page, 'Fix Relay Transport');

    // The head draws the object template's slots: kind, title, id chip, PR chip, phase, state.
    await expect(page.getByTestId('plan-kind').locator('[data-kind="plan"]')).toBeVisible();
    await expect(page.getByTestId('plan-title')).toHaveText('Fix Relay Transport');
    await expect(page.getByTestId('plan-id-chip')).toHaveText('fix-relay');
    await expect(page.getByTestId('plan-pr-chip')).toContainText('PR #214');
    await expect(page.getByTestId('plan-phase')).toHaveText('execute');
    await expect(page.getByTestId('plan-state')).toHaveText('running');
    await expect(page.getByTestId('plan-state-sentence')).toContainText('for 2 h 10 min');

    // The top bar's breadcrumb is the only path: the head draws none (D1).
    await expect(page.getByTestId('plan-breadcrumb')).toHaveCount(0);
    await expect(page.getByTestId('breadcrumb')).toContainText('Fix Relay Transport');

    // Verify the process rail nodes and the outline one switch away.
    const tree = page.locator('[data-testid="process-tree"]');
    await expect(tree).toBeVisible();
    await expect(page.locator('[data-testid="node-init"]')).toBeVisible();
    await expect(page.locator('[data-testid="node-execute"]')).toBeVisible();

    // A node's row shows its own name: the kind is the icon beside it, never a word of the title.
    await expect(page.locator('[data-testid="select-node-execute"] .node-title')).toHaveText(
      'execute',
    );

    // The outline carries the leaf task rows.
    await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();
    const taskRow = page.locator('[data-testid="task-TASK-003"]');
    await expect(taskRow).toBeVisible();
    await expect(taskRow).toContainText('TASK-003');
    await expect(taskRow).toContainText('implement');

    // The plan's own page carries its tabs and the narrative, never the worker's activity: a task
    // is a level of its own (`plan-view-interaction.adoc#layout`).
    await expect(page.getByRole('tab', { name: 'Process' })).toBeVisible();
    await expect(page.locator('[data-testid="node-panel"]')).toBeVisible();
    await expect(page.locator('[data-testid="activity-feed"]')).toHaveCount(0);

    // Jump to now is an icon button named by the catalogue; it opens the running task as the next
    // level and brings its own row in the list column into view. The row is put out of the list's
    // view first, so the check sees the scroll the jump makes and not one the page already had.
    const jumpBtn = page.getByRole('button', { name: 'Jump to now' });
    await expect(jumpBtn).toHaveAttribute('data-testid', 'jump-btn');
    await page.setViewportSize({ width: 1440, height: 200 });
    await page.getByTestId('process-tree').evaluate((el) => {
      el.scrollTop = 0;
    });
    await expect(taskRow).not.toBeInViewport();

    await jumpBtn.click();
    await expect(page).toHaveURL(/\/plans\/fix-relay\/tasks\/TASK-003$/);
    await expect(page.getByTestId('task-column').getByTestId('task-title')).toHaveText('TASK-003');
    await expect(
      page.getByTestId('plan-list-column').getByTestId('task-TASK-003'),
    ).toBeInViewport();
    await page.setViewportSize({ width: 1440, height: 900 });
  });

  test('opens a task as the plan’s next level and returns through the head and Up', async ({
    page,
  }) => {
    await openPlan(page, 'Fix Relay Transport');

    // Selecting a task opens its own address; the plan becomes the list column beside it. The
    // leaf tasks stand on the outline, one switch away from the rail.
    await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();
    await page.getByTestId('task-TASK-003').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay\/tasks\/TASK-003$/);
    await expect(page).not.toHaveURL(/tab=/);

    const list = page.getByTestId('plan-list-column');
    await expect(list).toBeVisible();
    await expect(list.getByTestId('process-tree')).toBeVisible();
    await expect(list.getByTestId('plan-head')).toHaveText('Fix Relay Transport');

    // The plan shows only its compact head and the tree: no tab of it stands.
    await expect(page.getByRole('tab')).toHaveCount(0);
    await expect(page.getByTestId('plan-tokens')).toHaveCount(0);

    // The task is the object column: its head and the live activity of its worker.
    const column = page.getByTestId('task-column');
    await expect(column).toBeVisible();
    await expect(column.getByTestId('task-title')).toHaveText('TASK-003');
    await expect(column.getByTestId('activity-feed')).toContainText('Reading the relay');
    await expect(column.getByTestId('off-track-alert')).toContainText('off track: repeating');
    await expect(column.getByTestId('activity-entry').first()).toContainText(
      clockOf('2026-10-16T14:02:11Z'),
    );

    // A reload of the task's address opens the same level.
    await page.reload();
    await expect(page.getByTestId('plan-list-column')).toBeVisible();
    await expect(page.getByTestId('task-column').getByTestId('task-title')).toHaveText('TASK-003');
    await expect(page).toHaveURL(/tasks\/TASK-003$/);

    // Through the head: the plan is the object column again, with its tabs.
    await page.getByTestId('plan-head').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay$/);
    await expect(page.getByRole('tab', { name: 'Process' })).toBeVisible();
    await expect(page.getByTestId('task-column')).toHaveCount(0);

    // Through Up from the task level: at a narrow width the task is the one column, and Up leads
    // back to the plan (`navigation.adoc#window`).
    await page.getByTestId('task-TASK-003').click();
    await expect(page).toHaveURL(/tasks\/TASK-003$/);
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(page.getByTestId('plan-list-column')).toHaveCount(0);
    await expect(page.getByTestId('task-column')).toBeVisible();
    await page.getByTestId('plan-view-up').getByTestId('up-link').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay$/);
    await expect(page.getByRole('tab', { name: 'Process' })).toBeVisible();
  });

  test('draws a failed tool call with its failure and its size on the row of the call', async ({
    page,
  }) => {
    await openPlan(page, 'Fix Relay Transport');
    await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();
    await page.getByTestId('task-TASK-003').click();
    const column = page.getByTestId('task-column');
    const rows = column.getByTestId('activity-entry');

    // The call that failed: its failure and the size of its result stand on its own row.
    const failedCall = rows.filter({ hasText: './mvnw -pl pm-relay test' });
    await expect(failedCall).toHaveCount(1);
    await expect(failedCall.getByTestId('tool-failed')).toHaveText('failed · 4 KB');
    await expect(failedCall).toContainText(clockOf('2026-10-16T14:02:20Z'));

    // The call that succeeded carries the size alone.
    const readCall = rows.filter({ has: page.getByTestId('tool-size') });
    await expect(readCall).toHaveCount(1);
    await expect(readCall).toContainText('read');
    await expect(readCall.getByTestId('tool-size')).toHaveText('2 KB');
    await expect(readCall.getByTestId('tool-failed')).toHaveCount(0);

    // A result and a turn are no rows of their own.
    const kinds = column.getByTestId('activity-kind');
    await expect(kinds.getByText('tool', { exact: true })).toHaveCount(2);
    await expect(kinds.filter({ hasText: 'tool result' })).toHaveCount(0);
    await expect(kinds.getByText('turn', { exact: true })).toHaveCount(0);

    // The other kinds of the journal the mock serves for this task.
    await expect(column.getByTestId('activity-egress')).toHaveText(
      'connection to registry.example.org:443',
    );
    await expect(column.getByTestId('activity-signal')).toHaveText('repeating: shown');
    await expect(column.getByTestId('model-differs')).toHaveText(
      'answered by sonnet-5.5 instead of sonnet',
    );
    await expect(rows.filter({ hasText: 'submits TASK-003' })).toHaveCount(1);
    await expect(rows.filter({ hasText: 'Q-014' })).toHaveCount(1);
  });

  for (const width of [1440, 390]) {
    test(`shows the word of a refused connection on its row at ${width} px`, async ({ page }) => {
      await page.setViewportSize({ width: 1440, height: 900 });
      await openPlan(page, 'Fix Relay Transport');
      await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();
      await page.getByTestId('task-TASK-003').click();
      await page.setViewportSize({ width, height: 900 });
      const column = page.getByTestId('task-column');
      const egress = column
        .getByTestId('activity-entry')
        .filter({ has: page.getByTestId('activity-egress') });

      // The word of the kind is text on the row, beside what the row shows.
      await expect(egress).toHaveCount(1);
      await expect(egress.getByTestId('activity-kind')).toHaveText('refused');
      await expect(egress.getByText('refused', { exact: true })).toBeVisible();
      await expect(egress.getByTestId('activity-egress')).toHaveText(
        'connection to registry.example.org:443',
      );

      // The word stays and the body wraps: neither the page nor the column scrolls sideways.
      const overflow = await page.evaluate(() => {
        const taskColumn = document.querySelector('[data-testid="task-column"]');
        return {
          page: Math.max(
            document.documentElement.scrollWidth - document.documentElement.clientWidth,
            // The frame's content is its own scroller and clips what leaves it sideways.
            (document.querySelector('#main-content')?.scrollWidth ?? 0) -
              (document.querySelector('#main-content')?.clientWidth ?? 0),
          ),
          column: taskColumn ? taskColumn.scrollWidth - taskColumn.clientWidth : -1,
        };
      });
      expect(overflow.page).toBeLessThanOrEqual(1);
      expect(overflow.column).toBeGreaterThanOrEqual(0);
      expect(overflow.column).toBeLessThanOrEqual(1);
    });
  }

  test('shows taken and not-taken steps, leaf rows without a toggle and the prune reason', async ({
    page,
    request,
  }) => {
    // The `process.phase.execute` state of the running-work scenario serves the plan in execute.
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/process.phase.execute`);
    expect(moved.ok()).toBeTruthy();

    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('process-tree')).toBeVisible();
    await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();

    // The taken step runs; the step beside it and the sub-step below the planned sub-workflow are
    // muted, their state word kept.
    const notTakenStep = page.getByTestId('select-node-execute.remediation');
    await expect(notTakenStep).toHaveClass(/outline-tree__item--not_taken/);
    await expect(notTakenStep).toContainText('not taken');
    await expect(page.getByTestId('select-node-execute.verify')).not.toHaveClass(
      /outline-tree__item--not_taken/,
    );
    await expect(page.getByTestId('select-node-execute.verify.integration-tests')).toHaveClass(
      /outline-tree__item--not_taken/,
    );

    // A leaf has no expansion; a node with something to open carries its expanded state.
    await expect(notTakenStep).not.toHaveAttribute('aria-expanded', /.*/);
    await expect(page.getByTestId('select-node-execute.envelope')).toHaveAttribute(
      'aria-expanded',
      'true',
    );

    // The land-lane plan names why its phases were left out in the catalogue's words.
    const pruned = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/process.pruned-lane`);
    expect(pruned.ok()).toBeTruthy();
    await page.goto('/plans/docs-typo');
    const box = page.getByTestId('not-in-plan-box');
    await expect(box).toContainText('the planning lane this plan did not take');
    await expect(box).not.toContainText('other_lane');
  });

  test('keeps the selected node in the address across the tabs and a fresh load', async ({
    page,
  }) => {
    await openPlan(page, 'Fix Relay Transport');

    await page.getByTestId('select-node-init').click();
    await expect(page).toHaveURL(/[?&]node=init(&|$)/);

    await page.getByRole('tab', { name: 'Intent' }).click();
    await expect(page).toHaveURL(/tab=intent/);
    await expect(page).not.toHaveURL(/node=/);

    await page.getByRole('tab', { name: 'Process' }).click();
    await expect(page).toHaveURL(/[?&]node=init(&|$)/);

    const freshPage = await page.context().newPage();
    await freshPage.goto('/plans/fix-relay?node=init');
    await expect(freshPage.getByTestId('select-node-init')).toHaveAttribute('aria-current', 'true');
    await expect(freshPage.getByTestId('node-narrative-title')).toContainText('init');
    await freshPage.close();
  });

  test('links the narrative of refine to the Intent tab', async ({ page }) => {
    await openPlan(page, 'Fix Relay Transport');

    await page.getByTestId('select-node-refine').click();
    const link = page.getByTestId('node-intent-link');
    await expect(link).toHaveText('Intent');
    await link.click();

    await expect(page).toHaveURL(/tab=intent/);
    await expect(page).not.toHaveURL(/node=/);
    await expect(page.getByTestId('plan-intent-panel-tab')).toBeVisible();
  });

  test('draws the attention strip and the decision link of a waiting plan', async ({
    page,
    request,
  }) => {
    // The `decisions.open` state serves the plan that waits for its decision.
    const moved = await request.post(`${MOCK_RUNTIME_URL}/mock/goto/decisions.open`);
    expect(moved.ok()).toBeTruthy();

    await page.goto('/plans/drop-legacy-api');
    await expect(page.locator('[data-testid="plan-view"]')).toBeVisible();
    await expect(page.getByTestId('plan-title')).toHaveText('Drop the legacy endpoints');

    // The waiting plan says what it waits for, and the decision is a head link that opens it in
    // place beside the plan.
    await expect(page.getByTestId('plan-attention-strip')).toContainText('Waits for your decision');
    const link = page.getByTestId('plan-decision-link');
    await expect(link).toHaveText('Open the decision');
    await expect(link).toHaveAttribute('href', '/plans/drop-legacy-api?open=decision:Q-009');

    // The link opens the decision that waits in place, and the history's back returns to the plan.
    await page.setViewportSize({ width: 1440, height: 900 });
    await link.click();
    await expect(page).toHaveURL(/\/plans\/drop-legacy-api\?open=decision:Q-009$/);
    await expect(page.getByTestId('plan-view')).toBeVisible();
    await expect(page.getByTestId('decision-detail')).toContainText(
      'Delete the published v1 endpoints from the release branch?',
    );

    await page.goBack();
    await expect(page).toHaveURL(/\/plans\/drop-legacy-api$/);
    await expect(page.getByTestId('decision-detail')).toHaveCount(0);

    // A reload of the `open=` address closes back to the plan, the entry having nothing to return
    // to: a fresh page, so the plan's own entry is not behind it.
    const freshPage = await page.context().newPage();
    await freshPage.goto('/plans/drop-legacy-api?open=decision:Q-009');
    await expect(freshPage.getByTestId('decision-detail')).toBeVisible();
    await freshPage.getByTestId('plan-in-place-close').click();
    await expect(freshPage).toHaveURL(/\/plans\/drop-legacy-api$/);
    await expect(freshPage.getByTestId('decision-detail')).toHaveCount(0);
    await freshPage.close();
  });

  test('narrates every part of session-log, including done phases and done tasks', async ({
    page,
  }) => {
    // Open session-log from the overview: its project tab, then its own plan card.
    await page.getByRole('link', { name: /pm-mcp-core/ }).click();
    const sessionLogCard = page
      .locator('[data-testid="plan-card"]')
      .filter({ hasText: 'Session log and generations' });
    await expect(sessionLogCard).toBeVisible();
    await sessionLogCard.click();

    await expect(page.locator('[data-testid="plan-view"]')).toBeVisible();

    // The positive structure: the rail (the outline here, with the leaf tasks) on the left, the
    // narrative on the right.
    await expect(page.locator('[data-testid="process-tree"]')).toBeVisible();
    await expect(page.locator('[data-testid="node-panel"]')).toBeVisible();
    await page.getByTestId('plan-process-switch').getByRole('radio', { name: 'Outline' }).click();

    // A done phase narrates its own state and duration instead of leaving the panel at "select".
    await page.locator('[data-testid="select-node-init"]').click();
    const narrative = page.locator('[data-testid="node-narrative"]');
    await expect(narrative).toBeVisible();
    await expect(narrative.locator('[data-testid="node-narrative-title"]')).toContainText('init');
    await expect(narrative.locator('[data-testid="node-narrative-state"]')).toContainText('done');
    await expect(narrative.locator('[data-testid="node-narrative-duration"]')).toBeVisible();

    // A done leaf task opens as its own level and still shows its live-activity feed.
    await page.locator('[data-testid="task-TASK-001"]').click();
    await expect(page).toHaveURL(/tasks\/TASK-001$/);
    await expect(page.locator('[data-testid="task-title"]')).toHaveText('TASK-001');
    await expect(page.locator('[data-testid="activity-feed"]')).toContainText(
      'The session log now keeps its narrative per generation.',
    );

    // Expanding and collapsing is independent of the open task: the task's column stays.
    // The live feed may append an entry, so the stable head is what must not change.
    const column = page.locator('[data-testid="task-column"]');
    const headBefore = await column.locator('[data-testid="task-title"]').innerText();
    const executeRow = page.getByTestId('plan-list-column').getByTestId('select-node-execute');
    const executeToggle = executeRow.locator(
      ':scope > .outline-tree__row > .outline-tree__chevron',
    );
    await expect(executeRow).toHaveAttribute('aria-expanded', 'true');
    await executeToggle.click();
    await expect(executeRow).toHaveAttribute('aria-expanded', 'false');
    await expect(column.locator('[data-testid="task-title"]')).toHaveText(headBefore);
    await expect(page.locator('[data-testid="node-narrative"]')).toHaveCount(0);

    // Re-open the tasks, then prove the explicit empty route shows an empty feed, not a stale one.
    await executeToggle.click();
    await expect(executeRow).toHaveAttribute('aria-expanded', 'true');
    await page.locator('[data-testid="task-TASK-002"]').click();
    await expect(page).toHaveURL(/tasks\/TASK-002$/);
    const quietFeed = page.locator('[data-testid="activity-feed"]');
    await expect(page.locator('[data-testid="task-title"]')).toHaveText('TASK-002');
    await expect(quietFeed).toContainText('No activity entries yet.');
    await expect(page.locator('[data-testid="activity-entry"]')).toHaveCount(0);
  });

  test('discloses the token breakdown by phase and role', async ({ page }) => {
    await openPlan(page, 'Fix Relay Transport');
    await expect(page.locator('[data-testid="plan-tokens"]')).toBeVisible();

    const toggle = page.locator('[data-testid="tokens-toggle"]');
    await expect(toggle).toHaveAttribute('aria-expanded', 'false');
    await toggle.click();

    await expect(toggle).toHaveAttribute('aria-expanded', 'true');
    const breakdown = page.locator('[data-testid="token-breakdown"]');
    await expect(breakdown).toBeVisible();
    await expect(breakdown).toContainText('The breakdown by phase and role is not reported yet.');

    await toggle.click();
    await expect(breakdown).toHaveCount(0);
  });
});
