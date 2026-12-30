import { test, expect } from '@playwright/test';
import {
  addSource,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

/**
 * The keys of the forms of the start (WC-188): each form has a submit button, so the browser's own
 * submission adds the source on Enter; the description is a text area, where Enter is a new line
 * and Ctrl+Enter adds. A unit test cannot show this: jsdom has no implicit submission.
 */
test.describe('Adding a source by the keyboard (WC-188)', () => {
  /**
   * @param page the Playwright page
   * @param request the Playwright request fixture
   * @param scenario the scenario of the mock runtime
   */
  async function openSources(page, request, scenario) {
    await switchScenario(request, scenario);
    await pair(page, request);
    await openProject(page, 'pm-mcp-clients');
    await openStartSources(page);
  }

  test('adds the description on Ctrl+Enter, and Enter alone is a new line', async ({
    page,
    request,
  }) => {
    await openSources(page, request, 'start');
    const field = page.getByTestId('description-input');
    await field.fill('Add a Codeberg provider');

    await field.press('Enter');
    await field.pressSequentially('for issues');
    await expect(field).toHaveValue('Add a Codeberg provider\nfor issues');

    await field.press('Control+Enter');
    await expect(page.getByTestId('source-list')).toContainText('Add a Codeberg provider');
  });

  test('adds the issue on Enter in its field', async ({ page, request }) => {
    await openSources(page, request, 'start');
    await addSource(page, 'issue');
    const field = page.getByTestId('issue-input');
    await field.fill('https://github.com/cuioss/cui-http/issues/42');

    await field.press('Enter');

    // The issue of another repository asks for its grant: the form was submitted.
    await expect(page.getByTestId('grant-modal')).toBeVisible();
    await expect(page.getByTestId('grant-modal')).toContainText('cuioss/cui-http');
  });

  test('adds the pull request on Enter in its field', async ({ page, request }) => {
    await openSources(page, request, 'git_sources');
    await addSource(page, 'pull_request');
    const field = page.getByTestId('pr-input');
    await field.fill('https://github.com/plan-marshall/pm-mcp-clients/pull/214');

    await field.press('Enter');

    await expect(page.getByTestId('pr-panel')).toHaveCount(0);
    await expect(page.getByTestId('source-list')).toContainText('Add the Codeberg provider');
  });
});
