import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * The fully-onboarded showroom: one machine that is onboarded and whose every operator domain is
 * populated at once. Each view is opened from the same scenario, without a scenario switch in the
 * middle of the walkthrough.
 */
test.describe('Fully onboarded showroom', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'fully-onboarded' },
    });
    expect(res.ok()).toBeTruthy();

    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine: mock-machine');
  });

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup
    }
  });

  test('shows the populated rail badges and the running work overview', async ({ page }) => {
    await expect(
      page.getByTestId('nav-decisions-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText('3');
    await expect(
      page.getByTestId('nav-reports-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText('5');

    // The app opens on what waits; the running work is one step away, from the rail.
    await page.getByTestId('nav-overview-btn').click();
    await expect(page.locator('.overview')).toBeVisible();
    await expect(page.locator('.project-list')).toBeVisible();
    await expect(
      page.locator('.project-list').getByRole('link', { name: /pm-mcp-clients/i }),
    ).toBeVisible();
    // The overview shows the running plans; the test asserts that a card is there, not which plan.
    await expect(page.locator('[data-testid="plan-card"]').first()).toBeVisible();
  });

  test('browses the three enrolled projects in the explorer', async ({ page }) => {
    await page.getByTestId('nav-projects-btn').click();
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();

    await expect(
      page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients'),
    ).toBeVisible();
    await expect(
      page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-core'),
    ).toBeVisible();
    await expect(
      page.getByTestId('section-recent').getByTestId('project-row-plan-marshall'),
    ).toBeVisible();
    await expect(page.getByTestId('section-all-projects')).toBeVisible();

    // No fourth project is enrolled in the showroom.
    await expect(page.getByTestId('project-row-API-Sheriff')).toHaveCount(0);
    await expect(page.getByTestId('project-row-legacy-portal')).toHaveCount(0);
  });

  test('opens the start entry with its sources and file tree', async ({ page }) => {
    await page.goto('/entries/ent-showroom');
    await expect(page.getByTestId('start-view')).toBeVisible();
    await expect(page.getByTestId('source-list')).toBeVisible();
    await expect(page.getByTestId('source-src-description-1')).toBeVisible();
    await expect(page.getByTestId('source-src-pr-1')).toBeVisible();
    await expect(page.getByTestId('source-src-local-1')).toBeVisible();
    await expect(page.getByTestId('source-src-lesson-1')).toBeVisible();

    // The confined file picker lists the checkout's files.
    await page.getByTestId('source-add-menu').click();
    await page.getByTestId('action-documents').click();
    await expect(page.getByTestId('confined-file-picker')).toBeVisible();
    await expect(page.getByTestId('picker-enter-doc')).toBeVisible();
    await expect(page.getByRole('checkbox', { name: 'pom.xml' })).toBeVisible();
  });

  /*
   * PLAN-133 (a139ec62) moved the mock runtime onto the B1 chat contract and left the web client's
   * chat behind; PLAN-161 (the chat bridge) migrated it, so the mark is gone. The start's chat is
   * the wizard's side column since PLAN-161/PLAN-252 (`Chat.svelte`), not the in-flow `ChatPanel`.
   */
  test("opens the start entry's refinement chat", async ({ page }) => {
    await page.goto('/entries/ent-showroom');
    await expect(page.getByTestId('start-view')).toBeVisible();

    // The refinement chat carries the read-back proposal in the side column.
    await page.getByTestId('source-chat').click();
    const chat = page.getByTestId('chat');
    await expect(chat).toBeVisible();
    await expect(page.getByTestId('chat-pinned-proposal')).toBeVisible();
    await expect(chat).toContainText('fsynced');
  });

  test('walks the six-phase process tree of the running plan', async ({ page }) => {
    // The app opens on what waits; the plan is opened from the running work beside it.
    await page.goto('/overview');
    // The runtime serves the plans that need the operator first, so the plan is named, not its
    // position: this walk is about fix-relay's six phases.
    const planCard = page
      .locator('[data-testid="plan-card"]')
      .filter({ hasText: 'Fix Relay Transport' });
    await expect(planCard).toBeVisible();
    await planCard.click();
    await expect(page.getByTestId('plan-view')).toBeVisible();
    await expect(page.getByTestId('plan-title')).toHaveText('Fix Relay Transport');

    for (const phase of ['init', 'refine', 'outline', 'plan', 'execute', 'finalize']) {
      await expect(page.getByTestId(`node-${phase}`)).toBeVisible();
    }

    // The leaf tasks stand on the outline, one switch away from the rail.
    await page
      .getByTestId('plan-process-switch')
      .getByRole('radio', { name: 'Outline' })
      .click();
    await expect(page.getByTestId('task-TASK-003')).toBeVisible();
    // The task is the plan's next level: selecting its row opens its own column and address.
    await page.getByTestId('task-TASK-003').click();
    await expect(page).toHaveURL(/tasks\/TASK-003$/);
    await expect(page.getByTestId('task-column').getByTestId('task-title')).toHaveText('TASK-003');
    await expect(page.getByTestId('activity-entry').first()).toBeVisible();
    await expect(page.getByTestId('off-track-alert')).toContainText('off track: repeating');
  });

  test('inspects the epic workstreams and its token split', async ({ page }) => {
    await page.goto('/epics/relay-hardening');
    await expect(page.getByTestId('epic-view')).toBeVisible();
    await expect(page.getByTestId('epic-title')).toHaveText('Relay Hardening');
    await expect(page.getByTestId('epic-state')).toHaveText('running');
    await expect(page.getByTestId('epic-tokens')).toContainText('Tokens');
    await expect(page.getByTestId('epic-workstreams')).toBeVisible();
    await expect(page.getByTestId('workstream-WS-1')).toBeVisible();
    // The split sits one step behind the tokens line (D6-1).
    await page.getByTestId('epic-tokens-disclosure').click();
    await expect(page.getByTestId('epic-token-breakdown')).toBeVisible();
    await expect(page.getByTestId('epic-own-tokens')).toBeVisible();
    await page.getByRole('tab', { name: 'Events' }).click();
    await expect(page.getByTestId('epic-events')).toBeVisible();
  });

  test('answers the three decisions, revealing a recommendation and switching parts', async ({
    page,
  }) => {
    await page.getByTestId('nav-decisions-btn').click();
    await expect(page.locator('.decisions-view')).toBeVisible();

    const rows = page.locator('.decisions-row');
    await expect(rows).toHaveCount(3);

    // The decision opens beside the list, with its recommendation standing out.
    await page.locator('.decisions-row[data-decision-id="Q-007"] a.row-link__title').click();
    const conflict = page.getByTestId('decision-detail');
    await expect(conflict).toContainText('Resolve rebase conflict');
    await expect(conflict.getByTestId('recommendation-Q-007')).toContainText('Recommended by');

    // The three-part decision shows its parts, one position line each.
    await page.locator('.decisions-row[data-decision-id="Q-012"] a.row-link__title').click();
    const multiPart = page.getByTestId('decision-detail');
    await expect(multiPart.locator('.decision-part')).toHaveCount(3);
    await expect(multiPart.locator('.part-position')).toHaveCount(3);
    await expect(multiPart).toContainText(/part 1 of 3/i);
  });

  test('reads the unread reports and opens the completion report', async ({ page }) => {
    await page.getByTestId('nav-reports-btn').click();
    await expect(page.locator('.reports-view')).toBeVisible();
    await expect(page.locator('.report-card')).toHaveCount(5);

    const ended = page.locator('.report-card', { hasText: 'ended: merged (#214)' });
    await expect(ended).toBeVisible();
    await ended.getByRole('button', { name: /Show the details/i }).click();

    await expect(page.locator('.completion-report')).toBeVisible();
    await expect(page.getByText('the pull request #214 was merged into main')).toBeVisible();
    await expect(page.getByText('cursor write order')).toBeVisible();
    await expect(page.locator('.tokens-section')).toBeVisible();
  });

  test('verifies the system metrics, the upgrade, and the cleanup preview', async ({ page }) => {
    await page.getByRole('link', { name: /System/i }).click();
    await expect(page.getByTestId('system-view')).toBeVisible();
    await expect(page.getByText(/pm-mcpd 0\.9\.1/i).first()).toBeVisible();
    await expect(page.getByText('Update', { exact: true })).toBeVisible();

    await page.getByRole('button', { name: /Review…/i }).click();
    await expect(page.getByTestId('cleanup-view')).toBeVisible();
    await expect(page.getByRole('tab', { name: 'Cleanup', selected: true })).toBeVisible();
    await expect(page.getByRole('tab', { name: /Kept for good/ })).toBeVisible();
  });

  test('verifies the machine settings and the paired devices', async ({ page }) => {
    await page.getByRole('link', { name: 'Settings' }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByRole('tab', { name: 'Access' }).click();
    await expect(page.getByTestId('devices-table')).toBeVisible();
    await expect(page.getByText('Primary Desktop Browser')).toBeVisible();
    await expect(page.getByText('Terminal Companion')).toBeVisible();

    await page.getByRole('tab', { name: 'Setup' }).click();
    await expect(page.getByTestId('settings-panel-setup')).toBeVisible();
    await expect(page.getByTestId('aspect-list')).toContainText('31 roles');
    await expect(page.getByTestId('aspect-list')).toContainText('Claude Code');
  });

  test('opens the process designer with its units and structure', async ({ page }) => {
    await page.goto('/designer');
    await expect(page.getByTestId('process-designer')).toBeVisible();
    await expect(page.getByTestId('designer-title')).toBeVisible();
    const panelOpen = page.getByTestId('panel-open');
    if (await panelOpen.isVisible()) {
      await panelOpen.click();
    }
    await expect(page.getByTestId('unit-row-landing.pull-request')).toBeVisible();
    await expect(page.getByTestId('unit-menu-landing.pull-request')).toBeVisible();
    await expect(page.getByTestId('structure-pane')).toBeVisible();
  });
});
