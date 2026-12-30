import { test, expect } from '@playwright/test';
import {
  addDescription,
  addSource,
  continueAndStart,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

test.describe('Web Client Starting Work (UC-STA-1..5)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'start');
    await pair(page, request);
    await openProject(page, 'pm-mcp-clients');
  });

  test('starts a plan from a description', async ({ page }) => {
    await openStartSources(page);
    await addDescription(page, 'Add a Codeberg provider for issues');

    await continueAndStart(page);

    await expect(page.getByTestId('started-title')).toContainText(
      '\u201cAdd a Codeberg provider for issues\u201d has started.',
    );
  });

  // WR2-337: the started card has no rule above nothing, and both ways on stand in its foot.
  test('puts both ways on into the foot of the started card, under one rule', async ({ page }) => {
    await openStartSources(page);
    await addDescription(page, 'Add a Codeberg provider for issues');
    await continueAndStart(page);

    const foot = page.getByTestId('wizard-page-footer');
    await expect(foot.getByTestId('started-back')).toBeVisible();
    await expect(foot.getByTestId('started-follow')).toBeVisible();
    await expect(page.getByTestId('start-started').getByRole('button')).toHaveCount(0);

    // The card's first part draws no divider above itself; the foot draws the one above the acts.
    const rules = await page.getByTestId('wizard-page-card').evaluate((card) => ({
      first: getComputedStyle(card.firstElementChild).borderTopWidth,
      foot: getComputedStyle(card.querySelector('[data-testid="wizard-page-footer"]'))
        .borderTopWidth,
    }));
    expect(rules).toEqual({ first: '0px', foot: '1px' });

    // The two acts share a line.
    const back = await foot.getByTestId('started-back').boundingBox();
    const follow = await foot.getByTestId('started-follow').boundingBox();
    expect(Math.abs(back.y + back.height / 2 - (follow.y + follow.height / 2))).toBeLessThan(2);
  });

  test('runs a recipe and derives its plan id', async ({ page }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-choose')).toBeVisible();
    await page.getByTestId('choose-recipe').click();

    await expect(page.getByTestId('start-recipe')).toBeVisible();
    await page.getByTestId('recipe-choose-code-review').click();

    // A recipe with parameters asks for them first.
    await expect(page.getByTestId('recipe-parameters')).toBeVisible();
    await page.getByTestId('recipe-continue').click();

    await expect(page.getByTestId('recipe-ready')).toBeVisible();
    await expect(page.getByTestId('ready-id')).toHaveValue(/^recipe-code-review-/);

    await page.getByTestId('ready-start').click();
    await expect(page.getByTestId('started-title')).toContainText(/recipe-code-review-/);
  });

  test('starts the recipe from the ready step by its one primary act', async ({ page }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-choose')).toBeVisible({ timeout: 15000 });
    await page.getByTestId('choose-recipe').click();

    await expect(page.getByTestId('start-recipe')).toBeVisible();
    // No recipe is the main one: every recipe is chosen by an outlined act that names it.
    await expect(page.locator('.btn--primary')).toHaveCount(0);
    await expect(page.getByTestId('recipe-choose-code-review')).toHaveText('Use code-review');
    await page.getByTestId('recipe-choose-code-review').click();
    await expect(page.getByTestId('recipe-parameters')).toBeVisible();
    await page.getByTestId('recipe-continue').click();

    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    await expect(page.locator('.btn--primary')).toHaveCount(1);
    await page.getByTestId('ready-start').click();
    await expect(page.getByTestId('started-title')).toContainText(/recipe-code-review-/);
  });

  test('starts the recipe from the ready step on the Enter of its title', async ({ page }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-choose')).toBeVisible({ timeout: 15000 });
    await page.getByTestId('choose-recipe').click();

    await expect(page.getByTestId('start-recipe')).toBeVisible();
    await page.getByTestId('recipe-choose-code-review').click();
    await expect(page.getByTestId('recipe-parameters')).toBeVisible();
    await page.getByTestId('recipe-continue').click();

    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    await page.getByTestId('ready-title').press('Enter');
    await expect(page.getByTestId('started-title')).toContainText(/recipe-code-review-/);
  });

  test('goes back from the recipe choice to the choose screen', async ({ page }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-choose')).toBeVisible({ timeout: 15000 });

    await page.getByTestId('choose-recipe').click();
    await expect(page.getByTestId('start-recipe')).toBeVisible();

    // Back at the recipe choice is the implicit step out to start.choose.
    await page.getByTestId('start-back').click();
    await expect(page.getByTestId('start-choose')).toBeVisible();
    await expect(page.getByTestId('start-back')).toHaveCount(0);
  });

  test("goes back from a recipe's parameters to the choose screen", async ({ page }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-choose')).toBeVisible({ timeout: 15000 });

    await page.getByTestId('choose-recipe').click();
    await page.getByTestId('recipe-choose-code-review').click();
    await expect(page.getByTestId('recipe-parameters')).toBeVisible();
    await expect(page.locator('.btn--primary')).toHaveCount(1);

    await page.getByTestId('start-back').click();
    await expect(page.getByTestId('start-choose')).toBeVisible();
    await expect(page.getByTestId('start-back')).toHaveCount(0);
  });

  test('starts an epic and reports it', async ({ page }) => {
    await openStartSources(page, 'epic');
    await addDescription(page, 'Relay hardening');

    await continueAndStart(page);

    await expect(page.getByTestId('started-title')).toContainText(
      '\u201cRelay hardening\u201d has started.',
    );
    await expect(page.getByTestId('started-decompose')).toBeVisible();
  });

  test('refuses a start in a project that is not ready', async ({ page }) => {
    // The scenario serves three projects; the bare plan-marshall one still asks for setup.
    await page
      .locator('.project-list')
      .getByRole('link', { name: 'plan-marshall', exact: true })
      .click();
    await expect(page.locator('.project-title')).toContainText('plan-marshall');

    await page.getByRole('button', { name: 'Start the plan' }).click();

    // The gate answers the catalogue's act_not_available (its reason project_not_ready stays
    // in the body); the view draws that code's title and keeps the code under Details.
    await expect(page.getByTestId('start-error')).toBeVisible({ timeout: 15000 });
    await expect(page.getByTestId('start-error')).toContainText('This act is not possible now');
    await expect(page.getByTestId('start-error')).toContainText('act_not_available');
  });

  test('keeps one primary act per step and goes back from the ready step to the sources', async ({
    page,
  }) => {
    await page.getByRole('button', { name: 'Start the plan' }).click();

    // ① asks what the plan starts from: one primary act, the choice of sources.
    await expect(page.getByTestId('start-choose')).toBeVisible({ timeout: 15000 });
    await expect(page.locator('.btn--primary')).toHaveCount(1);

    await page.getByTestId('choose-sources').click();
    await expect(page.getByTestId('source-list')).toBeVisible();
    await expect(page.locator('.btn--primary')).toHaveCount(1);

    await addDescription(page, 'Add a Codeberg provider for issues');
    await page.getByTestId('source-continue').click();

    // ② Ready: one primary act, the start of the plan.
    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    await expect(page.locator('.btn--primary')).toHaveCount(1);
    await expect(page.getByTestId('ready-start')).toBeVisible();

    // Back returns to the sources, whose own primary is the only one again.
    await page.getByTestId('start-back').click();
    await expect(page.getByTestId('source-list')).toBeVisible();
    await expect(page.getByTestId('start-back')).toHaveCount(0);
    await expect(page.locator('.btn--primary')).toHaveCount(1);
  });

  test('shows the setup gate with its cause and its retry after 20 s without an answer', async ({
    page,
  }) => {
    test.setTimeout(60000);
    // The gate is the opening call: an entry call that never answers is the slow case.
    await page.route('**/api/v1/projects/*/entries', () => {});

    await page.getByRole('button', { name: 'Start the plan' }).click();
    await expect(page.getByTestId('start-gate-checking')).toBeVisible();

    await expect(page.getByTestId('start-gate-cause')).toBeVisible({ timeout: 30000 });
    await expect(page.getByTestId('start-error')).toContainText('The request took too long');
    await expect(page.getByTestId('start-gate-retry')).toHaveText('Try again');
  });

  // PLAN-UI3-26: the link of a source without a credential is a plain link, which the router
  // follows while the start is still the shown view. The page of the settings takes its address,
  // and the leaving guard of the start asks once about the text that is typed and not added.
  test('leads from "Add a credential" to the credentials of the settings, and "Stay" keeps the start with its text', async ({
    page,
  }) => {
    // The entry holds an issue whose forge has no credential on this machine. The page does not
    // read the entry once: opening it, every act of its steps (the way to ① is one) and every read
    // again answer with the whole entry, so each of those answers carries the source. The stream
    // of the entry's events is no such answer and is left alone.
    const withoutCredential = {
      source_id: 'src-issue-no-credential',
      kind: 'issue',
      reference: 'https://github.com/plan-marshall/pm-mcp-clients/issues/212',
      state: 'failed',
      trust: 'untrusted',
      failure: { cause: 'no_credential', detail: 'GitHub' },
    };
    const ENTRY_ANSWER =
      /\/api\/v1\/(?:projects\/[^/?]+\/entries|entries\/[^/?]+(?:\/links\/[^/?]+)?)(?:\?.*)?$/;
    await page.route(ENTRY_ANSWER, async (route) => {
      const response = await route.fetch();
      const answered = await response.json().catch(() => null);
      const entry = answered?.start?.entry;
      if (!response.ok() || !Array.isArray(entry?.sources)) {
        await route.fulfill({ response });
        return;
      }
      const sources = entry.sources.some(
        (source) => source.source_id === withoutCredential.source_id,
      )
        ? entry.sources
        : [...entry.sources, withoutCredential];
      await route.fulfill({
        response,
        json: { ...answered, start: { ...answered.start, entry: { ...entry, sources } } },
      });
    });
    await openStartSources(page);
    const credential = page
      .getByTestId('source-src-issue-no-credential')
      .getByRole('link', { name: 'Add a credential' });
    // The row with its link stands before anything is typed: a start without it fails here, with
    // the reason, and not at the click.
    await expect(credential).toBeVisible();
    await addSource(page, 'description');
    const typed = 'Add a Codeberg provider for issues';
    await page.getByTestId('description-input').fill(typed);
    await expect(credential).toBeVisible();
    const question = page.getByTestId('unsaved-changes-dialog');

    await credential.click();

    // The text is not added yet: the guard asks before the page is left.
    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    await expect(page.getByTestId('confirm-dialog-cancel')).toHaveText('Stay on the page');
    await page.getByTestId('confirm-dialog-cancel').click();

    await expect(question).toHaveCount(0);
    await expect(page.getByTestId('start-sources-step')).toBeVisible();
    await expect(page.getByTestId('description-input')).toHaveValue(typed);
    // The address is still the entry's own, not the settings'.
    await expect(page).toHaveURL(/\/entries\/[^/?]+$/);

    await credential.click();
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();

    // The view follows the address: the credentials of the settings, and no second question.
    await expect(page).toHaveURL(/\/settings\?tab=credentials$/);
    await expect(page.getByTestId('settings-panel-credentials')).toBeVisible({ timeout: 15000 });
    await expect(page.getByTestId('credentials-section')).toBeVisible();
    await expect(page.getByTestId('start-view')).toHaveCount(0);
    await expect(question).toHaveCount(0);
  });

  test('shows the error pattern with its act for a start without a project', async ({ page }) => {
    await page.goto('/start');

    const pattern = page.getByTestId('start-no-project');
    await expect(pattern).toBeVisible();
    await expect(pattern).toContainText('Which project should the work start in?');
    await expect(pattern.locator('.error-state')).toHaveCount(0);
    // WR2-337: the step has no act for the card's foot, so the card draws no foot and no rule.
    await expect(page.getByTestId('wizard-page-footer')).toBeHidden();

    await pattern.getByRole('button', { name: 'Choose a project' }).click();
    await expect(page.getByTestId('project-explorer-view')).toBeVisible({ timeout: 15000 });
  });

  for (const width of [1440, 1024, 768, 390]) {
    test(`opens "Add a source" right below its trigger at ${width} px (WR2-166)`, async ({
      page,
    }) => {
      await page.setViewportSize({ width, height: 900 });
      await openStartSources(page);

      const trigger = page.getByTestId('source-add-menu');
      await trigger.click();
      const menu = page.getByTestId('source-add').getByRole('menu');
      await expect(menu).toBeVisible();
      await expect(menu).toHaveAttribute('data-side', /^(start|end)$/);

      const triggerBox = await trigger.boundingBox();
      const menuBox = await menu.boundingBox();
      // Below the trigger, starting with it or, where that side does not fit, ending with it.
      expect(menuBox.y).toBeGreaterThanOrEqual(triggerBox.y + triggerBox.height);
      expect(menuBox.y - (triggerBox.y + triggerBox.height)).toBeLessThanOrEqual(8);
      const startsWithTrigger = Math.abs(menuBox.x - triggerBox.x) <= 1;
      const endsWithTrigger =
        Math.abs(menuBox.x + menuBox.width - (triggerBox.x + triggerBox.width)) <= 1;
      expect(startsWithTrigger || endsWithTrigger).toBe(true);
      expect(menuBox.x).toBeGreaterThanOrEqual(0);
      expect(menuBox.x + menuBox.width).toBeLessThanOrEqual(width);
    });
  }

  test('prints what Continue waits for beside Continue, and Chat its own reason (WR2-161)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await openStartSources(page);

    const continued = page.getByTestId('source-continue');
    await expect(continued).toBeDisabled();
    const waits = page.locator('.start-view__primary .btn-reason');
    await expect(waits).toBeVisible();
    await expect(waits).toHaveText('waits for 1 source');
    // The sentence stands once on the step, in the row of Continue.
    await expect(page.getByText('waits for 1 source')).toHaveCount(1);
    const continueBox = await continued.boundingBox();
    const waitsBox = await waits.boundingBox();
    expect(
      Math.abs(waitsBox.y + waitsBox.height / 2 - (continueBox.y + continueBox.height / 2)),
    ).toBeLessThan(continueBox.height);

    const chat = page.getByTestId('source-chat');
    await expect(chat).toBeDisabled();
    const chatReason = page.locator('.source-list__footer .btn-reason');
    await expect(chatReason).toBeVisible();
    await expect(chatReason).toContainText('available once a source is stored');
    await expect(page.getByTestId('source-list')).not.toContainText('waits for 1 source');
  });
});
