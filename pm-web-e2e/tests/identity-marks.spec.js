import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import {
  addDescription,
  openPairingCode,
  openProject,
  openStartSources,
  pair,
  switchScenario,
} from './helpers/pairing.js';

// The identity marks of projects and epics (components-identity.adoc, Where the Marks Stand):
// where they stand, the tab's icon, and the fields the operator chooses them with.
const MOCK = MOCK_RUNTIME_URL;

/** The running-work scenario in the state where two projects and one epic hold a chosen mark. */
const MARKS_CHOSEN = 'running-work#identity.marks-chosen';

/**
 * Pairs a device over the API, for a request the test sends itself.
 *
 * @param request the Playwright request fixture
 * @returns the headers that authorise a request of that device
 */
async function deviceHeaders(request) {
  const code = await openPairingCode(request);
  const paired = await request.post(`${MOCK}/api/v1/pair`, { data: { code } });
  expect(paired.ok()).toBeTruthy();
  const { device_secret: secret } = await paired.json();
  return { Authorization: `Bearer ${secret}` };
}

/**
 * Reads the marks of the overview's project list: the letters, the hue and whether a glyph is
 * drawn, by the project's name.
 *
 * @param page the Playwright page
 * @returns one entry per project row that draws a mark
 */
async function projectListMarks(page) {
  return page.locator('.project-list .identity-mark').evaluateAll((marks) =>
    marks.map((mark) => ({
      letters: mark.getAttribute('title'),
      hue: mark.dataset.hue,
      glyph: mark.querySelector('.identity-mark__glyph') !== null,
    })),
  );
}

test.describe('Identity marks of projects and epics', () => {
  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK}/mock/scenario`, { data: { scenario: 'web-pairing' } });
    } catch {
      // Best-effort cleanup, as the neighbouring suites do.
    }
  });

  test('draws three distinct marks in the project list, the third as soon as it is set elsewhere', async ({
    page,
    request,
  }) => {
    await switchScenario(request, MARKS_CHOSEN);
    const headers = await deviceHeaders(request);
    await pair(page, request);
    await page.goto('/overview');
    await expect(page.locator('.overview')).toBeVisible();
    const list = page.locator('.project-list');
    await expect(list.getByRole('link', { name: /plan-marshall/i })).toBeVisible();

    // The scenario seeds two marks; the third project still draws its kind icon.
    await expect(list.locator('.identity-mark')).toHaveCount(2);
    expect(await projectListMarks(page)).toEqual([
      { letters: 'CL', hue: 'indigo', glyph: false },
      { letters: 'CR', hue: 'ocean', glyph: true },
    ]);

    // Another client sets the third mark; the list follows the event without a reload.
    const set = await request.put(`${MOCK}/api/v1/projects/plan-marshall/mark`, {
      headers,
      data: { letters: 'PM', colour: 'pine' },
    });
    expect(set.ok()).toBeTruthy();

    await expect(list.locator('.identity-mark')).toHaveCount(3);
    const marks = await projectListMarks(page);
    expect(marks.map((mark) => mark.letters).sort()).toEqual(['CL', 'CR', 'PM']);
    expect(new Set(marks.map((mark) => mark.hue)).size).toBe(3);
    expect(marks.find((mark) => mark.letters === 'PM')).toEqual({
      letters: 'PM',
      hue: 'pine',
      glyph: false,
    });
  });

  test("shows the mark as the tab's icon on a project's and an epic's route, and the brand mark elsewhere", async ({
    page,
    request,
  }) => {
    await switchScenario(request, MARKS_CHOSEN);
    await pair(page, request);
    const icon = page.locator('link[rel="icon"]');

    /** @returns the drawing the tab's icon addresses */
    const drawing = () =>
      page.evaluate(async () => {
        const href = document.querySelector('link[rel="icon"]').getAttribute('href');
        return (await fetch(href)).text();
      });

    await openProject(page, 'pm-mcp-clients');
    await expect(icon).toHaveAttribute('href', /^blob:/);
    expect(await drawing()).toContain('>CL</text>');

    await page.getByRole('radio', { name: /by epic/i }).click();
    const card = page.getByTestId('epic-card').filter({ hasText: 'Relay Hardening' });
    await card.locator('.epic-card__row .row-link__title').click();
    await expect(page.getByTestId('epic-view')).toBeVisible();
    await expect(icon).toHaveAttribute('href', /^blob:/);
    await expect.poll(drawing).toContain('>RH</text>');
    // An epic's drawing is two tiles: the project's behind its own.
    expect((await drawing()).match(/<rect /g)).toHaveLength(2);

    await page.goto('/system');
    await expect(icon).toHaveAttribute('href', /^\/brand-mark(-attention)?\.svg$/);
  });

  test('adds a project and starts an epic with a changed colour, and draws both marks in the overview', async ({
    page,
    request,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);
    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();

    // ② Identity of the project being added: the proposal stands in the fields. The scenario's
    // cui-http shares the leading word, so the letters come from `parent`.
    await page.getByTestId('being-added-row').getByTestId('continue-onboarding-btn').click();
    await expect(page.getByTestId('project-identity-step')).toBeVisible();
    const projectField = page.getByTestId('project-identity-mark');
    await expect(projectField.getByTestId('project-identity-mark-letters')).toHaveValue('PR');
    await projectField.locator('.mark-field__swatch[data-hue="plum"]').click();
    await expect(projectField.getByRole('radio', { name: /^Plum/ })).toBeChecked();
    await page.getByTestId('project-identity-save').click();
    await expect(page.getByTestId('project-identity-step')).toHaveCount(0, { timeout: 15000 });

    // The project is in the overview's list under its mark.
    await page.goto('/overview');
    await expect(page.locator('.overview')).toBeVisible();
    const addedMark = page.getByTestId('project-row-cui-parent').locator('.identity-mark');
    await expect(addedMark).toHaveAttribute('title', 'PR');
    await expect(addedMark).toHaveAttribute('data-hue', 'plum');

    // The mock starts work only in the projects its scenario declares, so the epic starts in
    // pm-mcp-clients, which first takes the mark its settings propose.
    await page.goto('/projects/pm-mcp-clients');
    await page.getByTestId('project-page').getByRole('tab', { name: 'Setup' }).click();
    const editor = page.getByTestId('project-mark-section');
    await expect(editor.getByTestId('project-mark-editor-field-letters')).toHaveValue('CL');
    await expect(editor.getByRole('radio', { name: 'Indigo (proposed)' })).toBeChecked();
    await editor.getByTestId('project-mark-editor-save').click();
    await expect(editor).toContainText('The mark is saved.');

    // ② Ready of an epic: the letters come from the title, the tones from the project's colour.
    await openProject(page, 'pm-mcp-clients');
    await openStartSources(page, 'epic');
    await addDescription(page, 'Relay hardening');
    await page.getByTestId('source-continue').click();
    await expect(page.getByTestId('recipe-ready')).toBeVisible({ timeout: 15000 });
    const epicField = page.getByTestId('ready-mark-field');
    await expect(epicField.getByTestId('ready-mark-field-letters')).toHaveValue('RH');
    await expect(epicField.getByRole('radio', { name: 'Tone 1 (proposed)' })).toBeChecked();
    await epicField.locator('.mark-field__swatch[data-tone="3"]').click();
    await expect(epicField.getByRole('radio', { name: 'Tone 3' })).toBeChecked();
    await page.getByTestId('ready-start').click();
    await expect(page.getByTestId('start-started')).toBeVisible({ timeout: 15000 });
    // The mark was taken with the start: the started step asks for none again.
    await expect(page.getByTestId('started-mark')).toHaveCount(0);

    // Both chosen marks stand in Running work: the added project's in its row of the list, and the
    // epic's in Find, in front of the tile of its project. The mock's list of a project's epics is
    // a fixture of the scenario and does not grow by an epic started in the run, so the epic is
    // read where the mock does name it.
    await openProject(page, 'pm-mcp-clients');
    await expect(addedMark).toHaveAttribute('data-hue', 'plum');
    await expect(
      page.getByTestId('project-row-pm-mcp-clients').locator('.identity-mark'),
    ).toHaveAttribute('title', 'CL');
    await page.getByRole('button', { name: 'Search' }).click();
    await page.getByTestId('command-palette-field').fill('Relay hardening');
    const epicMark = page
      .getByTestId('command-palette-match')
      .filter({ hasText: 'Relay hardening' })
      .locator('.epic-mark');
    await expect(epicMark).toHaveAttribute('title', 'RH');
    await expect(epicMark).toHaveAttribute('data-hue', 'indigo');
    await expect(epicMark).toHaveAttribute('style', /--color-id-indigo-tone-3\b/);
  });
});
