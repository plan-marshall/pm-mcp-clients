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

    // The epic starts in pm-mcp-clients, the project whose recipes the scenario declares, which
    // first takes the mark its settings propose.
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
    // epic's on its card among the epics of its project, in front of the tile of that project.
    await openProject(page, 'pm-mcp-clients');
    await expect(addedMark).toHaveAttribute('data-hue', 'plum');
    await expect(
      page.getByTestId('project-row-pm-mcp-clients').locator('.identity-mark'),
    ).toHaveAttribute('title', 'CL');
    await page.getByRole('radio', { name: /by epic/i }).click();
    const epicMark = page
      .getByTestId('epic-card')
      .filter({ hasText: 'Relay hardening' })
      .locator('.epic-mark');
    await expect(epicMark).toHaveAttribute('title', 'RH');
    await expect(epicMark).toHaveAttribute('data-hue', 'indigo');
    await expect(epicMark).toHaveAttribute('style', /--color-id-indigo-tone-3\b/);
  });

  for (const { width, height, locale, ended } of [
    { width: 1440, height: 900, locale: 'en', ended: 'ended' },
    { width: 390, height: 844, locale: 'de', ended: 'beendet' },
  ]) {
    test(`the find panel heads each kind once, names every place and keeps marks and title on one line at ${width} in ${locale} (WR2-051, WR2-300, WR2-301)`, async ({
      page,
      request,
    }) => {
      await switchScenario(request, MARKS_CHOSEN);
      await pair(page, request);
      await page.setViewportSize({ width, height });
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.goto('/overview');
      await expect(page.locator('html')).toHaveAttribute('lang', locale);
      await expect(page.locator('.overview')).toBeVisible();
      await page.keyboard.press('Control+K');
      await page.getByTestId('command-palette-field').fill('relay');
      const list = page.locator('#command-palette-rows');
      const matches = page.getByTestId('command-palette-match');
      await expect(matches.first()).toBeVisible();

      // WR2-051: each heading stands once, and the ended work of every kind is the last group.
      const headings = (await list.locator('h3').allTextContents()).map((text) => text.trim());
      expect(new Set(headings).size, headings.join(' | ')).toBe(headings.length);
      expect(headings.at(-1)).toBe(ended);
      await expect(list.locator('h3.sr-only')).toHaveCount(0);

      // WR2-051: every match but a project says where it belongs.
      const places = await matches.evaluateAll((rows) =>
        rows
          .filter((row) => row.dataset.kind !== 'project')
          .map((row) => ({
            title: row.querySelector('.command-palette__match-title')?.textContent ?? '',
            place: row.querySelector('.command-palette__match-location')?.textContent?.trim() ?? '',
          })),
      );
      expect(places.length).toBeGreaterThan(0);
      expect(places.filter((row) => row.place.length === 0)).toEqual([]);

      // WR2-301: a decision leads with the tile of its project, before the diamond.
      const decision = matches.filter({ hasText: 'fix-relay asks for a waiver' });
      const tile = decision.locator('.identity-mark');
      await expect(tile).toHaveAttribute('aria-label', 'CL');
      const tileBox = await tile.boundingBox();
      const diamondBox = await decision.locator('.kind-mark').boundingBox();
      expect(tileBox.x + tileBox.width).toBeLessThanOrEqual(diamondBox.x);

      // WR2-300: the marks and the first line of the title stand on one line, the title beside
      // the marks also where it wraps.
      const lines = await matches.evaluateAll((rows) =>
        rows.map((row) => {
          const centre = (rect) => rect.top + rect.height / 2;
          const marks = row.querySelector('.command-palette__match-marks');
          const title = row.querySelector('.command-palette__match-title');
          const text = document.createRange();
          text.selectNodeContents(title);
          const firstLine = text.getClientRects()[0];
          return {
            title: title.textContent,
            marksEnd: marks.getBoundingClientRect().right,
            titleStart: firstLine.left,
            offsets: Array.from(
              marks.querySelectorAll('.identity-mark, .epic-mark, .kind-mark__icon'),
            ).map((mark) => Math.abs(centre(mark.getBoundingClientRect()) - centre(firstLine))),
          };
        }),
      );
      for (const line of lines) {
        expect(line.titleStart, line.title).toBeGreaterThanOrEqual(line.marksEnd);
        for (const offset of line.offsets) {
          expect(offset, line.title).toBeLessThanOrEqual(3);
        }
      }

      // WR2-051: a list that goes on below its edge shows it there, and no longer at its end.
      const edge = (pseudo) =>
        list.evaluate((box, name) => Number(getComputedStyle(box, name).opacity), pseudo);
      const scrolls = await list.evaluate((box) => box.scrollHeight > box.clientHeight + 1);
      if (width === 1440) {
        expect(scrolls).toBe(true);
      }
      if (scrolls) {
        await expect.poll(() => edge('::after')).toBeGreaterThan(0);
        await expect.poll(() => edge('::before')).toBe(0);
        await list.evaluate((box) => box.scrollTo(0, box.scrollHeight));
        await expect.poll(() => edge('::after')).toBe(0);
        await expect.poll(() => edge('::before')).toBeGreaterThan(0);
      }
    });
  }
});
