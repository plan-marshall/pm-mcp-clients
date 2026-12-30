import { test, expect } from '@playwright/test';
import {
  addSource,
  continueAndStart,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

test.describe('Web Client Git Plan Sources (UC-STA-7, UC-STA-9)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'git_sources');
    await pair(page, request);
    await openProject(page, 'pm-mcp-clients');
  });

  test('adds a pull request with its changed files and starts the plan', async ({ page }) => {
    await openStartSources(page);
    await addSource(page, 'pull_request');

    await expect(page.getByTestId('pr-panel')).toBeVisible();
    await page
      .getByTestId('pr-input')
      .fill('https://github.com/plan-marshall/pm-mcp-clients/pull/214');
    await page.getByTestId('pr-submit').click();

    await expect(page.getByTestId('pr-panel')).toHaveCount(0);
    const source = page.getByTestId('source-list');
    await expect(source).toContainText('Add the Codeberg provider');
    await expect(page.locator('[data-testid^="pr-files-"]')).toBeVisible();
    await expect(page.locator('[data-testid^="pr-files-"]')).toContainText('untrusted');

    // WR2-160: the changed files of a pull request keep their file names inside the card on a phone.
    await page.setViewportSize({ width: 390, height: 844 });
    const card = await page.getByTestId('source-list').boundingBox();
    const prFiles = await page
      .locator('[data-testid^="pr-files-"] .path-text__name')
      .evaluateAll((names) =>
        names.map((name) => ({
          text: name.textContent,
          whole: name.scrollWidth <= name.clientWidth,
          right: name.getBoundingClientRect().right,
        })),
      );
    expect(prFiles.length).toBeGreaterThan(0);
    for (const file of prFiles) {
      expect(file.whole, `${file.text} is not cut`).toBe(true);
      expect(file.right, `${file.text} stands inside the card`).toBeLessThanOrEqual(
        card.x + card.width + 1,
      );
    }
    await page.setViewportSize({ width: 1280, height: 720 });

    // The sources step keeps its one primary act, and Continue is it.
    await expect(page.locator('.btn--primary')).toHaveCount(1);

    await continueAndStart(page);

    await expect(page.getByTestId('started-title')).toBeVisible();
  });

  test('previews and adds the local changes', async ({ page }) => {
    await openStartSources(page);
    await addSource(page, 'local_changes');

    const panel = page.getByTestId('local-changes-panel');
    await expect(panel).toBeVisible();
    await expect(page.getByTestId('local-changes-summary')).toBeVisible();
    await expect(page.getByTestId('local-changes-ineligible')).toHaveCount(0);

    // WR2-160: on a phone a changed file's path gives way in its middle; the name stays in the card.
    await page.setViewportSize({ width: 390, height: 844 });
    const files = await panel.locator('.path-text').evaluateAll((elements) =>
      elements.map((element) => {
        const name = element.querySelector('.path-text__name');
        const row = element.closest('li').getBoundingClientRect();
        return {
          path: element.getAttribute('title'),
          name: name.textContent,
          whole: name.scrollWidth <= name.clientWidth,
          inside: name.getBoundingClientRect().right <= row.right + 1,
        };
      }),
    );
    expect(files.length).toBeGreaterThan(0);
    for (const file of files) {
      expect(file.path.endsWith(file.name), `${file.path} keeps its name`).toBe(true);
      expect(file.whole, `${file.name} is not cut`).toBe(true);
      expect(file.inside, `${file.name} stands inside its row`).toBe(true);
    }
    await page.setViewportSize({ width: 1280, height: 720 });

    await page.getByTestId('local-changes-add').click();

    await expect(page.getByTestId('local-changes-panel')).toHaveCount(0);
    await expect(page.getByTestId('source-list')).toContainText('2 files changed');

    // Back from the ready step returns to the sources, whose one primary is Continue again.
    await page.getByTestId('source-continue').click();
    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    await expect(page.locator('.btn--primary')).toHaveCount(1);
    await page.getByTestId('start-back').click();
    await expect(page.getByTestId('source-list')).toBeVisible();
    await expect(page.locator('.btn--primary')).toHaveCount(1);

    await page.getByTestId('source-continue').click();
    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    // The local changes alone propose no title: the start waits for one and says so.
    await expect(page.getByTestId('ready-start')).toHaveAttribute('aria-disabled', 'true');
    await expect(page.getByTestId('recipe-ready')).toContainText('Give the plan a title');
    await page.getByTestId('ready-title').fill('Land the local changes');
    await page.getByTestId('ready-start').click();
    await expect(page.getByTestId('started-title')).toContainText('Land the local changes');
  });
});
