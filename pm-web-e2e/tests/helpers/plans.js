import { expect } from '@playwright/test';

/**
 * The plan cards of the overview, chosen by what the test means.
 *
 * The runtime serves the plans that need the operator first and a client does not sort them again
 * (`doc/design/shared/plan-overview.adoc`), so a card's position is not the plan's identity: a test
 * that asserts something about a plan names it, and a test that only needs some plan says so.
 */

/**
 * Brings the plan cards of Running work on screen.
 *
 * Where the window has room for one column only, the list of the lens stands alone until a project
 * is chosen (`navigation.adoc#phone`): the first project of the list is chosen then. Beside the
 * list the cards are there already.
 *
 * @param page the Playwright page
 */
export async function showPlanCards(page) {
  const card = page.locator('[data-testid="plan-card"]').first();
  const row = page.locator('[data-testid^="project-row-"]').first();
  await expect(card.or(row).first()).toBeVisible();
  if (!(await card.isVisible())) {
    await row.click();
  }
  await expect(card).toBeVisible();
}

/**
 * Opens a plan from the overview by its title.
 *
 * @param page the Playwright page
 * @param title the plan's title in its card
 */
export async function openPlan(page, title) {
  await showPlanCards(page);
  const planCard = page.locator('[data-testid="plan-card"]').filter({ hasText: title });
  await expect(planCard).toBeVisible();
  await planCard.click();
  await expect(page.locator('[data-testid="plan-view"]')).toBeVisible();
}

/**
 * Opens any plan from the overview, for a test that only needs a plan view on screen.
 *
 * The test asserts nothing about which plan it is, so the first card the runtime serves is as good
 * as any other.
 *
 * @param page the Playwright page
 */
export async function openAnyPlan(page) {
  await showPlanCards(page);
  const planCard = page.locator('[data-testid="plan-card"]').first();
  await planCard.click();
  await expect(page.locator('[data-testid="plan-view"]')).toBeVisible();
}
