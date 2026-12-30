import { test, expect } from '@playwright/test';
import {
  addDescription,
  continueAndStart,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

async function pairOnDecompositionScenario(page, request) {
  await switchScenario(request, 'decomposition');
  await pair(page, request);

  await page.goto('/epics/relay-hardening/decomposition');
  await expect(page.getByTestId('decomposition-title')).toContainText(
    'Relay Hardening · decomposition',
    { timeout: 15000 },
  );
}

test.describe('Epic Decomposition (UC-STA-6)', () => {
  test.beforeEach(async ({ page, request }) => {
    await pairOnDecompositionScenario(page, request);
  });

  test('shows the workstreams, the staged plans, and the failing check', async ({ page }) => {
    await expect(page.getByTestId('workstream-WS-1')).toContainText('Reconnect');
    await expect(page.getByTestId('workstream-WS-2')).toContainText('Authentication');
    await expect(page.getByTestId('plan-relay-auth-v2')).toContainText('relay-auth-v2');
    await expect(page.getByTestId('plan-relay-auth-v2')).toContainText('check failed');
    await expect(page.getByTestId('plan-relay-reconnect-backoff')).toContainText('checked');
    await expect(page.getByTestId('plan-surface-relay-auth-v2')).toContainText('pm-api/src/cursor');
    // The reason stands once, in the state of the plan it concerns; no banner repeats it.
    await expect(page.getByTestId('plan-status-relay-auth-v2')).toContainText(
      'check failed: surface overlaps',
    );
    await expect(page.getByTestId('conflict-banner')).toHaveCount(0);
    await expect(page.getByTestId('decomposition-checks')).toContainText('1 check fails');
    await expect(page.getByTestId('plan-objective-relay-auth-v2')).toContainText(
      'a token exchange the relay renews by itself',
    );
    await expect(page.getByTestId('workstream-about-WS-2')).toContainText('the token work');
    await expect(page.getByTestId('agree-commit')).toHaveAttribute('aria-disabled', 'true');
    await expect(page.getByTestId('agree-commit')).toHaveAttribute('aria-describedby');
  });

  test('edits a plan, reads the change back, and agrees the cut', async ({ page }) => {
    await page.getByTestId('plan-edit-relay-auth-v2').click();

    const modal = page.getByTestId('instruct-modal');
    await expect(modal).toBeVisible();

    // Escape closes Dialog
    await page.keyboard.press('Escape');
    await expect(modal).not.toBeVisible();

    // Reopen and submit via Compose
    await page.getByTestId('plan-edit-relay-auth-v2').click();
    await expect(modal).toBeVisible();
    const input = modal.getByRole('textbox');
    await input.fill('the exchange belongs into pm-relay');
    await input.press('Enter');

    const readBack = page.getByTestId('read-back');
    await expect(readBack).toBeVisible();
    await expect(readBack).toContainText('Surface');
    await expect(readBack).toContainText('pm-relay/src/relay-auth-v2');

    await page.getByTestId('read-back-accept').click();
    await expect(page.getByTestId('plan-surface-relay-auth-v2')).toContainText(
      'pm-relay/src/relay-auth-v2',
    );

    await expect(page.getByTestId('agree-commit')).toBeEnabled();
    await page.getByTestId('agree-commit').click();
    await expect(page.getByTestId('decomposition-committed')).toContainText(
      'relay-hardening: 2 workstreams, 4 plans committed',
    );
  });

  test('adds a plan through the instruction modal', async ({ page }) => {
    await page.getByTestId('add-plan').click();
    const modal = page.getByTestId('instruct-modal');
    await expect(modal).toBeVisible();
    await expect(modal.getByRole('heading')).toHaveText('What should the new plan do?');
    const input = modal.getByRole('textbox');
    await input.fill('add a docs plan for pm-relay');
    await input.press('Enter');
    await expect(page.getByTestId('read-back')).toBeVisible();
  });

  test('offers no Drop control on any staged plan', async ({ page }) => {
    await expect(page.getByRole('button', { name: 'Drop' })).toHaveCount(0);
    await expect(page.locator('[data-testid^="plan-drop-"]')).toHaveCount(0);
  });

  // PLAN-UI3-26: the runtime writes the sentence once, from the side of the first plan.
  test('says the overlap on each plan naming the other one, never the plan itself', async ({
    page,
  }) => {
    await expect(page.getByTestId('plan-status-relay-cursor-order')).toContainText(
      'check failed: surface overlaps relay-auth-v2 (pm-api/src/cursor)',
    );
    const named = page.getByTestId('plan-status-relay-auth-v2');
    await expect(named).toContainText('check failed: surface overlaps relay-cursor-order');
    await expect(named).not.toContainText('surface overlaps relay-auth-v2');
  });

  // PLAN-UI3-26: Escape over typed words asks first, in the words of a dialogue that closes.
  test('asks before Escape loses the words of an instruction', async ({ page }) => {
    await page.getByTestId('plan-edit-relay-auth-v2').click();
    const modal = page.getByTestId('instruct-modal');
    const input = modal.getByRole('textbox');
    await input.fill('the exchange belongs into pm-relay');

    await page.keyboard.press('Escape');

    const question = page.getByTestId('unsaved-changes-dialog');
    await expect(question).toContainText('Close without saving?');
    await question.getByRole('button', { name: 'Keep editing' }).click();
    await expect(question).toHaveCount(0);
    await expect(input).toHaveValue('the exchange belongs into pm-relay');

    await page.keyboard.press('Escape');
    await page
      .getByTestId('unsaved-changes-dialog')
      .getByRole('button', { name: 'Close without saving' })
      .click();
    await expect(modal).not.toBeVisible();
    // Nothing was sent: the draft is as it was.
    await expect(page.getByTestId('read-back')).toHaveCount(0);
    await expect(page.getByTestId('decomposition-checks')).toContainText('1 check fails');
  });
});

// PLAN-UI3-26: the wizard's review of a started epic's draft. The start scenario has no draft of
// its own, so the started epic shows the canonical one, whose two plans overlap.
test.describe('The draft of a started epic (UC-STA-6)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'start');
    await pair(page, request);
    await openProject(page, 'pm-mcp-clients');
    await openStartSources(page, 'epic');
    await addDescription(page, 'Relay hardening');
    await continueAndStart(page);
    await page.getByTestId('started-decompose').click();
    await expect(page.getByTestId('decomposition-review')).toBeVisible({ timeout: 15000 });
  });

  test('an edit that resolves the overlap makes Agree possible without another act', async ({
    page,
  }) => {
    await expect(page.getByTestId('decomposition-checks')).toContainText('1 check fails');
    await expect(page.getByTestId('agree-commit')).toHaveAttribute('aria-disabled', 'true');
    // The overlap is said once on each plan, and never inside itself.
    await expect(page.getByTestId('plan-conflict-relay-auth-v2')).toHaveText(
      'surface overlaps relay-cursor-order',
    );
    await expect(page.getByTestId('plan-conflict-relay-cursor-order')).toHaveText(
      'surface overlaps relay-auth-v2 (pm-api/src/cursor)',
    );

    await page.getByTestId('plan-edit-relay-auth-v2').click();
    const input = page.getByTestId('decomposition-instruction').getByRole('textbox');
    await input.fill('the exchange belongs into pm-relay');
    await input.press('Enter');
    await expect(page.getByTestId('decomposition-read-back')).toContainText(
      'pm-relay/src/relay-auth-v2',
    );

    // Accept goes on to the checks: the answer of the instruction still carried the old finding.
    await page.getByTestId('read-back-accept').click();

    await expect(page.getByTestId('decomposition-checks')).toContainText('every check passes');
    await expect(page.getByTestId('plan-conflict-relay-auth-v2')).toHaveCount(0);
    await expect(page.getByTestId('agree-commit')).toBeEnabled();
    // The check of Agree brings the plans that were agreed to: the agreement stands.
    await page.getByTestId('agree-commit').click();
    await expect(page.getByTestId('decomposition-committed')).toBeVisible();
    await expect(page.getByTestId('decomposition-agree-changed')).toHaveCount(0);
  });
});
