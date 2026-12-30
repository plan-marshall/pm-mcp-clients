import { test, expect } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { pair, switchScenario } from './helpers/pairing.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

/**
 * The screenshots of the chat dialog: the branch base (the drawer) and the head, so the pair can be
 * compared. The stage is `after` by default; the run that restores the drawer sets `before`.
 */
const STAGE = process.env.PM_E2E_CHAT_DIALOG_STAGE === 'before' ? 'before' : 'after';

/** The directory the chat-dialog screenshots are written to (`test-results` is not committed). */
const SHOT_DIR = path.resolve(__dirname, '../../.plan/temp/playwright-mcp');

/** The two interface locales and the two themes the dialog is read in. */
const LOCALES = ['en', 'de'];
const THEMES = ['light', 'dark'];

/** The desktop and the phone width the dialog is read at. */
const WIDTHS = [
  { width: 1440, height: 900 },
  { width: 390, height: 844 },
];

/** The dialog's title and its field label per locale, read from the catalogue. */
const TITLES = { en: 'Questions about this step', de: 'Fragen zu diesem Schritt' };
const LABELS = { en: 'Your question', de: 'Deine Frage' };

/**
 * A setup run addressed by its project id, with one turn. The mock serves no project setup with a
 * project id, so the run is answered here through `page.route`, as `decomposition.spec.js` does.
 */
const CHAT_RUN = {
  project_id: 'plan-marshall',
  onboarding_id: 'onb-plan-marshall',
  checkout_path: '~/git/plan-marshall',
  step: 3,
  total_steps: 10,
  state: 'project.enrolment',
  summary: 'Enrol plan-marshall with these settings?',
  chat_available: true,
  chat: [
    {
      role: 'steward',
      text: 'The step asks for the Sonar credential.',
      at: '2026-11-30T09:00:00Z',
      untrusted: true,
    },
  ],
  links: { enrol: { href: '/api/v1/projects/plan-marshall/onboarding/step' } },
};

/**
 * @param {{ width: number, locale: string, theme: string }} combination one captured combination
 * @returns the path of the screenshot file
 */
function shotPath({ width, locale, theme }) {
  return path.join(SHOT_DIR, `223-chat-dialog-${width}-${locale}-${theme}-${STAGE}.png`);
}

/**
 * Opens the setup of the project that needs it, through its row act _Continue the setup_, never by
 * `goto`: the address loses the project id on reload.
 *
 * @param {import('@playwright/test').Page} page the paired page
 * @returns the locator of _Ask about this step_
 */
async function openSetup(page) {
  await page.goto('/projects');
  await expect(page.getByTestId('project-explorer-view')).toBeVisible({ timeout: 20000 });
  await page.getByTestId('section-recent').getByTestId('row-menu-plan-marshall').click();
  await page.getByTestId('action-continue_setup').click();
  await expect(page).toHaveURL(/\/projects\/onboarding\/plan-marshall$/);
  const opener = page.getByTestId('project-chat-open');
  await expect(opener).toBeEnabled({ timeout: 20000 });
  return opener;
}

test.describe('The setup chat is a modal dialog (UA-002, UA-021 input)', () => {
  test.beforeEach(async ({ page, request }) => {
    await page.setViewportSize(WIDTHS[0]);
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);
    await page.route('**/api/v1/projects/plan-marshall/onboarding', async (route) => {
      if (route.request().method() !== 'GET') {
        await route.continue();
        return;
      }
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(CHAT_RUN),
      });
    });
  });

  test('keeps the focus and the keyboard inside the chat dialog', async ({ page }) => {
    const opener = await openSetup(page);
    await opener.focus();
    await page.keyboard.press('Enter');

    const dialog = page.getByTestId('project-chat-drawer');
    await expect(dialog).toBeVisible();

    const focusInside = () =>
      page.evaluate(() => {
        const box = document.querySelector('[data-testid="project-chat-drawer"]');
        const active = document.activeElement;
        return box !== null && active !== null && box.contains(active);
      });

    expect(await focusInside(), 'the focus did not move into the dialog').toBe(true);

    for (let press = 1; press <= 8; press++) {
      await page.keyboard.press('Tab');
      expect(await focusInside(), `Tab ${press} left the dialog`).toBe(true);
      const onOpener = await page.evaluate(
        () => document.activeElement === document.querySelector('[data-testid="project-chat-open"]'),
      );
      expect(onOpener, `Tab ${press} reached the opener behind the dialog`).toBe(false);
    }

    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(opener).toBeFocused();
  });

  test('fits the viewport in both widths, languages and themes, and writes the screenshots', async ({
    page,
  }) => {
    test.setTimeout(180_000);
    fs.mkdirSync(SHOT_DIR, { recursive: true });
    const readings = [];

    for (const { width, height } of WIDTHS) {
      for (const locale of LOCALES) {
        for (const theme of THEMES) {
          await page.setViewportSize({ width, height });
          await page.evaluate(
            ({ activeLocale, activeTheme }) => {
              localStorage.setItem('pm_locale', activeLocale);
              localStorage.setItem('pm_theme', activeTheme);
            },
            { activeLocale: locale, activeTheme: theme },
          );

          const opener = await openSetup(page);
          await opener.click();
          const dialog = page.getByTestId('project-chat-drawer');
          await expect(dialog).toBeVisible();
          await expect(page.locator('html')).toHaveAttribute('data-theme', theme);

          const box = await dialog.boundingBox();
          const noSidewaysScroll = await page.evaluate(
            () =>
              document.documentElement.scrollWidth <= window.innerWidth &&
              // The frame's content is its own scroller and clips what leaves it sideways.
              (document.querySelector('#main-content')?.scrollWidth ?? 0) <=
                (document.querySelector('#main-content')?.clientWidth ?? 0) + 1,
          );
          const titleVisible = await dialog
            .getByRole('heading', { name: TITLES[locale] })
            .isVisible();
          const fieldVisible = await dialog
            .getByRole('textbox', { name: LABELS[locale] })
            .isVisible();
          const file = shotPath({ width, locale, theme });
          await page.screenshot({ path: file });

          readings.push({
            width,
            height,
            locale,
            theme,
            box,
            noSidewaysScroll,
            titleVisible,
            fieldVisible,
            file,
          });
        }
      }
    }

    // The assertions run after every capture, so a run against the drawer still writes every
    // "before" screenshot before the head-only checks fail.
    for (const reading of readings) {
      const where = `${reading.width} ${reading.locale} ${reading.theme}`;
      expect(fs.existsSync(reading.file), `${where}: ${reading.file} was not written`).toBe(true);
      expect(fs.statSync(reading.file).size, `${where}: the screenshot is empty`).toBeGreaterThan(0);
      expect(reading.box, `${where}: the dialog has no box`).not.toBeNull();
      expect(
        reading.box.x,
        `${where}: the dialog starts left of the viewport`,
      ).toBeGreaterThanOrEqual(-0.5);
      expect(
        reading.box.y,
        `${where}: the dialog starts above the viewport`,
      ).toBeGreaterThanOrEqual(-0.5);
      expect(
        reading.box.x + reading.box.width,
        `${where}: the dialog passes the right edge`,
      ).toBeLessThanOrEqual(reading.width + 0.5);
      expect(
        reading.box.y + reading.box.height,
        `${where}: the dialog passes the bottom`,
      ).toBeLessThanOrEqual(reading.height + 0.5);
      expect(reading.noSidewaysScroll, `${where}: the page scrolls sideways`).toBe(true);
      expect(reading.titleVisible, `${where}: the title is not the locale's`).toBe(true);
      expect(reading.fieldVisible, `${where}: the field has no locale label`).toBe(true);
    }
  });
});

/**
 * The Projects lens of the web app (PLAN-59 D1, D4): the list of project rows and the one project
 * page beside it, the visible _Add a plan_ on a ready row, and the two destructive acts that stay
 * in the row menu behind their confirmation.
 *
 * A project is listed in more than one group (a favourite is also in _All projects_), so every
 * locator is scoped to the section it reads.
 */

test.describe('Projects lens (UC-PRJ-1..3)', () => {
  test.beforeEach(async ({ page, request }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);

    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
    await expect(page.getByTestId('section-favourites')).toBeVisible();
  });

  test('lists the projects as rows at 1440 px with their state words and what they need', async ({
    page,
  }) => {
    await expect(page.getByTestId('section-recent')).toBeVisible();
    await expect(page.getByTestId('section-all-projects')).toBeVisible();
    await expect(page.getByTestId('being-added-row')).toContainText('~/git/cui-parent');

    const favourites = page.getByTestId('section-favourites');
    const favourite = favourites.getByTestId('project-row-pm-mcp-clients');
    await expect(favourite).toBeVisible();
    await expect(favourite).toContainText('plan-marshall/pm-mcp-clients');
    await expect(favourite.getByText('ready')).toBeVisible();
    // The work counts and the age of the last activity are the row's own line.
    await expect(favourite).toContainText('3 plans');
    await expect(favourite).toContainText('1 epic');
    await expect(favourites.getByTestId('star-btn-pm-mcp-clients')).toBeVisible();

    // A project whose setup is open reads its state word, never the wire's own value.
    const recent = page.getByTestId('section-recent');
    const notReady = recent.getByTestId('project-row-plan-marshall');
    await expect(notReady.getByText('setup open')).toBeVisible();
    await expect(notReady.getByText('! setup')).toBeVisible();

    // The list is a column of rows, not a card grid: the rows stack one under the other.
    const first = await favourite.boundingBox();
    const second = await favourites.getByTestId('project-row-pm-mcp-core').boundingBox();
    expect(first).not.toBeNull();
    expect(second).not.toBeNull();
    expect(second.y).toBeGreaterThan(first.y);
  });

  // WR2-380: the path of a new project is a form, so Enter presses "Start the setup".
  test('starts the setup of a new project with Enter in the path field', async ({ page }) => {
    await page.goto('/projects/onboarding');
    const field = page.getByTestId('project-checkout-path');
    await expect(field).toBeVisible({ timeout: 15000 });

    // Enter with no path starts nothing: the act is not ready.
    let started = 0;
    page.on('request', (sent) => {
      if (sent.method() === 'POST' && sent.url().endsWith('/api/v1/project-onboardings')) {
        started += 1;
      }
    });
    await field.press('Enter');
    await expect(page.getByTestId('project-checkout-start')).toBeDisabled();
    expect(started).toBe(0);

    await field.fill('~/git/new-service');
    const start = page.waitForRequest(
      (sent) => sent.method() === 'POST' && sent.url().endsWith('/api/v1/project-onboardings'),
    );
    await field.press('Enter');
    expect((await start).postDataJSON()).toEqual({ path: '~/git/new-service' });
  });

  // WR2-288: the state word stands on the line of its dot, not about 5 px below it.
  test('sets the state word of a project row on the line of its dot', async ({ page }) => {
    const labels = page.getByTestId('project-explorer-view').locator('.status-label');
    await expect(labels.first()).toBeVisible();
    const offsets = await labels.evaluateAll((elements) =>
      elements
        .filter((label) => label.getClientRects().length > 0)
        .map((label) => {
          const dot = label.querySelector('.status-label__dot').getBoundingClientRect();
          const word = label.querySelector('.status-label__word');
          // The word's first letter: a wrapped word keeps the dot on its first line.
          const first = document.createRange();
          first.setStart(word.firstChild, 0);
          first.setEnd(word.firstChild, 1);
          const line = first.getBoundingClientRect();
          return {
            word: word.textContent,
            offset: Math.abs((dot.top + dot.bottom) / 2 - (line.top + line.bottom) / 2),
          };
        }),
    );
    expect(offsets.length).toBeGreaterThan(0);
    for (const { word, offset } of offsets) {
      expect(offset, `the dot of "${word}" stands on the word's line`).toBeLessThanOrEqual(2.5);
    }
  });

  test('keeps every project name readable beside the open project page at 1440 px in German, with the three acts in reach', async ({
    page,
  }) => {
    await page.evaluate(() => localStorage.setItem('pm_locale', 'de'));
    // The list is the narrow column here: the project page stands to its right.
    await page.goto('/projects/pm-mcp-clients');
    await expect(page.getByTestId('project-page')).toBeVisible();
    await expect(page.getByTestId('section-all-projects')).toBeVisible();

    const reading = await page.evaluate(() => {
      const rows = [...document.querySelectorAll('[data-testid^="project-row-"]')];
      const titles = rows.map((row) => row.querySelector('.row-link__title'));
      const longest = titles.reduce((a, b) =>
        b.textContent.length > a.textContent.length ? b : a,
      );
      // The laid-out width of the first twelve characters, in the title's own font: text-overflow
      // changes the painting only, so the range measures the characters where they are laid out.
      const range = document.createRange();
      range.setStart(longest.firstChild, 0);
      range.setEnd(longest.firstChild, 12);
      return {
        longestName: longest.textContent,
        twelve: range.getBoundingClientRect().width,
        rows: rows.map((row, index) => {
          const title = titles[index].getBoundingClientRect();
          const box = row.getBoundingClientRect();
          // The favourite, Add a plan (on a released row Enrol again in its place) and the row
          // menu, each by its own test id.
          const acts = [
            '[data-testid^="star-btn-"]',
            ':is([data-testid^="add-plan-"], [data-testid^="enrol-again-"])',
            '[data-testid^="row-menu-"]',
          ]
            .map((own) => row.querySelector(`.row-link__acts ${own}`))
            .filter((act) => act !== null)
            .map((act) => act.getBoundingClientRect());
          return {
            id: row.getAttribute('data-testid'),
            shown: titles[index].clientWidth,
            needed: titles[index].scrollWidth,
            acts: acts.length,
            actsInsideRow: acts.every(
              (act) => act.width > 0 && act.left >= box.left && act.right <= box.right,
            ),
            actsBelowTitle: acts.every((act) => act.top >= title.bottom),
          };
        }),
      };
    });

    expect(reading.longestName).toBe('plan-marshall/pm-mcp-clients');
    expect(reading.twelve).toBeGreaterThan(60);
    expect(reading.rows.length).toBeGreaterThanOrEqual(8);
    for (const row of reading.rows) {
      // No name is narrower than the first twelve characters of the longest one, unless the name
      // itself is shorter than that …
      expect(row.shown, `${row.id} shows ${row.shown} px`).toBeGreaterThanOrEqual(
        Math.min(reading.twelve, row.needed),
      );
      // … and here every name is shown whole, because the acts stand on a line below it.
      expect(row.shown, `${row.id} is cut`).toBeGreaterThanOrEqual(row.needed);
      expect(row.acts, `${row.id} keeps its three acts`).toBe(3);
      expect(row.actsInsideRow, `${row.id} keeps its acts inside the row`).toBe(true);
      expect(row.actsBelowTitle, `${row.id} draws its acts below the name`).toBe(true);
    }

    // Each act is a target of its own: a trial click reaches it, nothing lies over it.
    const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-core');
    await row.getByTestId('star-btn-pm-mcp-core').click({ trial: true });
    await row.getByTestId('add-plan-pm-mcp-core').click({ trial: true });
    await expect(row.getByTestId('add-plan-pm-mcp-core')).toHaveText('Füge einen Plan hinzu');
    await row.getByRole('button', { name: 'Aktionen für plan-marshall/pm-mcp-core' }).click();
    await expect(row.getByTestId('action-add_epic')).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(row.getByTestId('action-add_epic')).toHaveCount(0);

    // The name is still the row's link: it opens the other project's page.
    await row.getByRole('link', { name: 'plan-marshall/pm-mcp-core' }).click();
    await expect(page).toHaveURL(/\/projects\/pm-mcp-core$/);
  });

  test("keeps the acts on the name's line in the wide list, and renders the by-name heading with its space", async ({
    page,
  }) => {
    for (const [locale, heading] of [
      ['de', 'Alle Projekte (nach Name)'],
      ['en', 'All projects (by name)'],
    ]) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
      await page.goto('/projects');
      const all = page.getByTestId('section-all-projects');
      await expect(all).toBeVisible();

      // innerText is the rendered text: a space the layout collapsed would be missing from it.
      expect(await all.getByRole('heading', { level: 2 }).evaluate((h) => h.innerText)).toBe(
        heading,
      );

      const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients');
      const line = await row.evaluate((element) => {
        const title = element.querySelector('.row-link__title');
        const box = title.getBoundingClientRect();
        const acts = element.querySelector('.row-link__acts').getBoundingClientRect();
        return {
          whole: title.clientWidth >= title.scrollWidth,
          sameLine: acts.top < box.bottom && acts.bottom > box.top,
        };
      });
      expect(line).toEqual({ whole: true, sameLine: true });
    }
  });

  test('opens the one project page from a row', async ({ page }) => {
    await page
      .getByTestId('section-favourites')
      .getByTestId('project-row-pm-mcp-clients')
      .getByRole('link')
      .first()
      .click();

    await expect(page).toHaveURL(/\/projects\/pm-mcp-clients$/);
    const projectPage = page.getByTestId('project-page');
    await expect(projectPage).toBeVisible();
    await expect(projectPage.getByRole('heading', { level: 1 })).toContainText(
      'plan-marshall/pm-mcp-clients',
    );
    await expect(page.getByTestId('project-page-work')).toBeVisible();
  });

  test('keeps release and unenrol in the row menu, never on the row', async ({ page }) => {
    const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients');
    await expect(row.getByRole('button', { name: 'Release…' })).toHaveCount(0);
    await expect(row.getByRole('button', { name: 'Unenrol…' })).toHaveCount(0);

    await row.getByRole('button', { name: 'Actions for plan-marshall/pm-mcp-clients' }).click();

    await expect(page.getByTestId('action-release')).toBeVisible();
    await expect(page.getByTestId('action-unenrol')).toBeVisible();
    await expect(page.getByTestId('action-add_epic')).toBeVisible();
  });

  test('releases a project through the menu and its confirmation', async ({ page }) => {
    const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients');
    await row.getByRole('button', { name: 'Actions for plan-marshall/pm-mcp-clients' }).click();
    await page.getByTestId('action-release').click();

    const dialog = page.getByTestId('release-modal');
    await expect(dialog).toBeVisible();
    await page.getByTestId('release-reason-input').fill('The project moved to another machine');
    await dialog.getByTestId('confirm-dialog-confirm').click();

    await expect(dialog).toHaveCount(0);
    // A released project stays listed, reading its state word, and can be enrolled again.
    const released = page
      .getByTestId('section-favourites')
      .getByTestId('project-row-pm-mcp-clients');
    await expect(released).toContainText('released');
  });

  test('starts a plan from a ready row without selecting the project first', async ({ page }) => {
    await page
      .getByTestId('section-favourites')
      .getByTestId('add-plan-pm-mcp-clients')
      .click();

    await expect(page.getByTestId('start-view')).toBeVisible();
    await expect(page).not.toHaveURL(/\/projects\/?$/);
  });

  test('shows the three identity fields of a project being added', async ({ page }) => {
    // The row has no button of its own: Continue and Abandon… are the entries of its menu.
    const being = page.getByTestId('being-added-row');
    await being.getByTestId('being-added-menu').click();
    await expect(page.getByTestId('action-abandon')).toHaveText('Abandon…');
    await page.getByTestId('action-continue').click();

    await expect(page).toHaveURL(/\/projects\/onboarding\/ent-cui$/);
    const identity = page.getByTestId('project-identity-step');
    await expect(identity).toBeVisible();
    await expect(page.getByTestId('project-identity-id')).toHaveValue('cui-parent');
    await expect(page.getByTestId('project-identity-name')).toHaveValue('cui-parent');
    await expect(page.getByTestId('project-identity-pilot')).toBeVisible();

    await page.reload();
    await expect(page).toHaveURL(/\/projects\/onboarding\/ent-cui$/);
    await expect(identity).toBeVisible();
  });

  test('ends a setup with the card of the ready project, not with the form that starts one (WR2-030)', async ({
    page,
  }) => {
    await page.goto('/projects/onboarding/ent-cui');
    await expect(page.getByTestId('project-identity-step')).toBeVisible();
    // One main act, and the act that discards the run only in the menu.
    await expect(page.getByTestId('project-continue')).toHaveCount(0);
    await page.getByTestId('project-step-menu').click();
    await expect(page.getByTestId('action-abandon')).toHaveText('Abandon…');
    await page.keyboard.press('Escape');

    await page.getByTestId('project-identity-save').click();

    const ready = page.getByTestId('project-onboarding-complete');
    await expect(ready).toContainText('cui-parent is ready');
    await expect(page.getByTestId('project-checkout-step')).toHaveCount(0);
    // The three actions of the project, and its name leading to it.
    await expect(ready.getByTestId('action-add_plan')).toBeVisible();
    await expect(ready.getByTestId('action-add_epic')).toBeVisible();
    await expect(ready.getByRole('link', { name: 'cui-parent is ready' })).toHaveAttribute(
      'href',
      '/projects/cui-parent',
    );
    await ready.getByTestId('action-open_running_work').click();
    await expect(page).toHaveURL(/\/projects\/cui-parent(\?|$)/);
  });

  test('shows Add a plan disabled with its reason on a project that is not ready', async ({
    page,
  }) => {
    const addPlan = page.getByTestId('section-recent').getByTestId('add-plan-plan-marshall');
    await expect(addPlan).toHaveAttribute('aria-disabled', 'true');
    await expect(addPlan).toHaveAttribute('title', /plan-marshall is not ready: setup/);
  });
});

/**
 * The rows and the head of the Projects lens in narrow windows and in the list column, and the dots
 * of a project's work (PLAN-UI3-6: WR2-064, -149, -151, -294, -335, -339, -342). The scenario is
 * `running-work`: its project has a plan that waits, one that runs and one that is paused, and
 * ended work of every outcome.
 */
test.describe('Projects lens: narrow rows, the head and the state dots (PLAN-UI3-6)', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'running-work');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup.
    }
  });

  test('gives a narrow project row one order: the name, the facts with the state last, the acts, and no web address (WR2-149)', async ({
    page,
  }) => {
    for (const locale of ['en', 'de']) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);

      // The phone: the name, below it the facts from the row's edge with the state last, the acts.
      await page.setViewportSize({ width: 390, height: 800 });
      await page.goto('/projects');
      await expect(page.getByTestId('section-all-projects')).toBeVisible();
      await expect(page.locator('html')).toHaveAttribute('lang', locale);
      const phone = await page
        .getByTestId('section-all-projects')
        .locator('[data-testid^="project-row-"]')
        .evaluateAll((rows) =>
          rows.map((row) => {
            const box = row.getBoundingClientRect();
            const title = row.querySelector('.row-link__title').getBoundingClientRect();
            const tags = row.querySelector('.row-link__tags');
            const facts = [...tags.children].filter((fact) => fact.getClientRects().length > 0);
            const first = facts[0].getBoundingClientRect();
            const state = tags.querySelector('.status-label').getBoundingClientRect();
            const acts = row.querySelector('.row-link__acts').getBoundingClientRect();
            const address = row.querySelector('.row-link__detail');
            return {
              id: row.getAttribute('data-testid'),
              factsBelowName: first.top >= title.bottom - 1,
              factsFromRowEdge: first.left - box.left,
              stateLast: facts.every((fact) => {
                const rect = fact.getBoundingClientRect();
                return (
                  rect.top <= state.top + 1 &&
                  (rect.bottom <= state.top + 1 || rect.left <= state.left)
                );
              }),
              actsBelowFacts: acts.top >= state.bottom - 1,
              addressShown: address !== null && address.getClientRects().length > 0,
              overflow: row.scrollWidth - row.clientWidth,
            };
          }),
        );
      expect(phone.length).toBeGreaterThan(1);
      for (const row of phone) {
        const where = `390 px ${locale}: ${row.id}`;
        expect(row.factsBelowName, `${where}: the facts stand below the name`).toBe(true);
        expect(
          row.factsFromRowEdge,
          `${where}: the facts start at the row's edge`,
        ).toBeLessThanOrEqual(12);
        expect(row.stateLast, `${where}: the state is the last fact`).toBe(true);
        expect(row.actsBelowFacts, `${where}: the acts follow the facts`).toBe(true);
        expect(row.addressShown, `${where}: the web address is left out`).toBe(false);
        expect(row.overflow, `${where}: nothing of the row is cut`).toBeLessThanOrEqual(1);
      }

      // The list column beside an open project: two lines, the state on the line of the acts.
      await page.setViewportSize({ width: 1440, height: 900 });
      await page.goto('/projects/pm-mcp-clients');
      await expect(page.getByTestId('project-page')).toBeVisible();
      const column = await page
        .getByTestId('section-all-projects')
        .locator('[data-testid^="project-row-"]')
        .evaluateAll((rows) =>
          rows.map((row) => {
            const box = row.getBoundingClientRect();
            const title = row.querySelector('.row-link__title').getBoundingClientRect();
            const state = row
              .querySelector('.row-link__tags .status-label')
              .getBoundingClientRect();
            const acts = row.querySelector('.row-link__acts').getBoundingClientRect();
            return {
              id: row.getAttribute('data-testid'),
              stateBelowName: state.top >= title.bottom - 1,
              stateFromRowEdge: state.left - box.left,
              stateOnActsLine: state.top < acts.bottom && state.bottom > acts.top,
            };
          }),
        );
      expect(column.length).toBeGreaterThan(1);
      for (const row of column) {
        const where = `list column ${locale}: ${row.id}`;
        expect(row.stateBelowName, `${where}: the state stands below the name`).toBe(true);
        expect(
          row.stateFromRowEdge,
          `${where}: the state starts at the row's edge`,
        ).toBeLessThanOrEqual(12);
        expect(row.stateOnActsLine, `${where}: the state shares the line of the acts`).toBe(true);
      }
    }
  });

  test('keeps the star beside the project name in the head at 1024, 768 and 390 px (WR2-335)', async ({
    page,
  }) => {
    for (const locale of ['en', 'de']) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
      for (const width of [1024, 768, 390]) {
        await page.setViewportSize({ width, height: 900 });
        await page.goto('/projects/pm-mcp-core');
        await expect(page.getByTestId('project-page')).toBeVisible();
        const place = await page.getByTestId('project-page').evaluate((card) => {
          const title = card.querySelector('#project-page-title').getBoundingClientRect();
          const star = card
            .querySelector('[data-testid="project-page-favourite"]')
            .getBoundingClientRect();
          return {
            onNameLine: star.top < title.bottom && star.bottom > title.top,
            afterName: star.left >= title.left,
            overflow: card.scrollWidth - card.clientWidth,
          };
        });
        const where = `${width} px ${locale}`;
        expect(place.onNameLine, `${where}: the star stands on the name's line`).toBe(true);
        expect(place.afterName, `${where}: the star follows the name`).toBe(true);
        expect(place.overflow, `${where}: the head is not cut`).toBeLessThanOrEqual(1);
      }
    }
  });

  test("keeps a gap between the list and the object's card, and the whole focus ring of the filter (WR2-294, WR2-339)", async ({
    page,
  }) => {
    for (const width of [1440, 1024]) {
      await page.setViewportSize({ width, height: 900 });
      await page.goto('/projects/pm-mcp-clients');
      await expect(page.getByTestId('project-page')).toBeVisible();
      const gap = await page.evaluate(() => {
        const card = document.querySelector('[data-testid="project-page"]').getBoundingClientRect();
        const add = document
          .querySelector('[data-testid="add-project-btn"]')
          .getBoundingClientRect();
        const rows = [...document.querySelectorAll('.projects-list .row-link')].map(
          (row) => card.left - row.getBoundingClientRect().right,
        );
        return { add: card.left - add.right, rows: Math.min(...rows) };
      });
      expect(gap.add, `${width} px: Add a project ends before the card`).toBeGreaterThanOrEqual(8);
      expect(gap.rows, `${width} px: the rows end before the card`).toBeGreaterThanOrEqual(8);
    }

    for (const width of [1024, 390]) {
      await page.setViewportSize({ width, height: 900 });
      await page.goto('/projects');
      const filter = page.getByTestId('project-explorer-view').getByRole('searchbox').first();
      await expect(filter).toBeVisible();
      await filter.focus();
      // The ring is drawn outside the field: the column that cuts what leaves it has to keep room.
      const room = await filter.evaluate((input) => {
        const box = input.getBoundingClientRect();
        let clip = input.parentElement;
        while (clip !== null && getComputedStyle(clip).overflowX === 'visible') {
          clip = clip.parentElement;
        }
        const edge = (clip ?? document.documentElement).getBoundingClientRect();
        return { start: box.left - edge.left, end: edge.right - box.right };
      });
      expect(room.start, `${width} px: room for the ring at the start`).toBeGreaterThanOrEqual(3);
      expect(room.end, `${width} px: room for the ring at the end`).toBeGreaterThanOrEqual(3);
    }
  });

  test('gives each plan of a project the dot of its state, and ended work without success the neutral dot (WR2-151, WR2-064)', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/projects/pm-mcp-clients');
    const work = page.getByTestId('project-page-work');
    await expect(work).toBeVisible();

    /** The tone of the state label that carries the word, within a scope. */
    const toneOf = async (scope, word) =>
      scope
        .locator('.status-label', { hasText: word })
        .first()
        .evaluate((label) =>
          [...label.classList].find((name) => /^status-label--(?!fixed)/.test(name)),
        );
    expect(await toneOf(work, 'waiting for you')).toBe('status-label--attention');
    expect(await toneOf(work, 'running')).toBe('status-label--running');
    expect(await toneOf(work, 'paused')).toBe('status-label--neutral');

    await page.getByTestId('project-ended-toggle').click();
    const ended = page.getByTestId('project-ended-rows');
    await expect(ended).toBeVisible();
    expect(await toneOf(ended, 'cancelled')).toBe('status-label--neutral');
    expect(await toneOf(ended, 'abandoned')).toBe('status-label--neutral');
    expect(await toneOf(ended, 'merged')).toBe('status-label--success');
  });

  test('draws ended work on the phone as the name with its kind mark, then the outcome and the time (WR2-342)', async ({
    page,
  }) => {
    for (const locale of ['en', 'de']) {
      await page.evaluate((active) => localStorage.setItem('pm_locale', active), locale);
      await page.setViewportSize({ width: 390, height: 800 });
      await page.goto('/projects/pm-mcp-clients');
      await page.getByTestId('project-ended-toggle').click();
      const list = page.getByTestId('project-ended-rows');
      await expect(list).toBeVisible();
      const rows = await list.locator('> li').evaluateAll((items) =>
        items.map((item) => {
          const title = item.querySelector('.row-link__title');
          const name = title.getBoundingClientRect();
          const time = item.querySelector('.project-ended-time');
          const state = item.querySelector('.status-label').getBoundingClientRect();
          const lineOf = (element) => parseFloat(getComputedStyle(element).lineHeight);
          return {
            name: title.textContent.trim(),
            kindMark: item.querySelector('.row-link__head .kind-mark') !== null,
            nameWhole: title.scrollWidth <= title.clientWidth + 1,
            timeOneLine: time.getBoundingClientRect().height <= lineOf(time) * 1.5,
            factsBesideOrBelow: state.left >= name.right || state.top >= name.bottom - 1,
            overflow: item.scrollWidth - item.clientWidth,
          };
        }),
      );
      expect(rows.length).toBeGreaterThan(2);
      for (const row of rows) {
        const where = `390 px ${locale}: ${row.name}`;
        expect(row.kindMark, `${where}: the row has its kind mark`).toBe(true);
        expect(row.nameWhole, `${where}: the name is not cut`).toBe(true);
        expect(row.timeOneLine, `${where}: the time stands on one line`).toBe(true);
        expect(row.factsBesideOrBelow, `${where}: the outcome stands after or below the name`).toBe(
          true,
        );
        expect(row.overflow, `${where}: nothing of the row is cut`).toBeLessThanOrEqual(1);
      }
    }
  });
});

/**
 * What a release ends, and what refused an unenrolment, after the project was read (PLAN-UI3-26).
 * The scenario is `projects-and-start`, whose project `pm-mcp-clients` counts three running plans
 * and one epic: the read of the project lists the rows of those counts, so neither dialogue loses
 * them once the read has answered.
 */
test.describe('Projects lens: the running work of a release and of a refused unenrolment (PLAN-UI3-26)', () => {
  /** The read of the project both dialogues ask for once they are open. */
  const PROJECT_READ = /\/api\/v1\/projects\/pm-mcp-clients$/;

  test.beforeEach(async ({ page, request }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);

    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
    await expect(page.getByTestId('section-favourites')).toBeVisible();
  });

  /**
   * @param {import('@playwright/test').Page} page the paired page
   * @returns the read of the project the next act asks for, answered
   */
  function projectRead(page) {
    return page.waitForResponse(
      (response) =>
        response.request().method() === 'GET' &&
        PROJECT_READ.test(new URL(response.url()).pathname),
    );
  }

  test('names the running plans and the epic a release ends, also after the project was read', async ({
    page,
  }) => {
    const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients');
    await row.getByRole('button', { name: 'Actions for plan-marshall/pm-mcp-clients' }).click();
    const read = projectRead(page);
    await page.getByTestId('action-release').click();

    const dialog = page.getByTestId('release-modal');
    await expect(dialog).toBeVisible();
    const answer = await read;
    const project = await answer.json();
    expect(project.plans).toHaveLength(3);
    expect(project.epics).toHaveLength(1);

    await expect(dialog.getByTestId('release-what-ends')).toContainText(
      '3 plans, each ended as released and archived; 1 epic, released with its plans and archived',
    );
  });

  test('lists the running work that refused an unenrolment, each row opening it', async ({
    page,
  }) => {
    const row = page.getByTestId('section-favourites').getByTestId('project-row-pm-mcp-clients');
    await row.getByRole('button', { name: 'Actions for plan-marshall/pm-mcp-clients' }).click();
    await page.getByTestId('action-unenrol').click();
    const read = projectRead(page);
    await page.getByTestId('unenrol-modal').getByTestId('confirm-dialog-confirm').click();

    const refused = page.getByTestId('unenrol-refused');
    await expect(refused).toBeVisible();
    await read;

    const work = refused.getByTestId('unenrol-refused-work');
    await expect(work.locator('> li')).toHaveCount(4);
    await expect(work.getByRole('link', { name: 'Relay Hardening' })).toHaveAttribute(
      'href',
      /\/epics\/relay-hardening$/,
    );
    await expect(work.getByRole('link', { name: 'Fix Relay Transport' })).toHaveAttribute(
      'href',
      /\/plans\/fix-relay$/,
    );
  });
});

/**
 * The setup tab of a project keeps what was typed (PLAN-UI3-26): leaving it with a value that is
 * not saved asks first, by its own tab and by the rail, and _Stay_ keeps the tab and the value.
 * The mock serves no values of a project, so the read is answered here through `page.route`.
 */
test.describe('Projects lens: the setup tab asks before a typed value is lost (PLAN-UI3-26)', () => {
  /** The values of the project, as the runtime serves them. */
  const VALUES = {
    project_id: 'pm-mcp-clients',
    revision: 7,
    values: [
      {
        aspect: 'landing',
        value: 'landing.main',
        origin: 'team',
        choices: ['landing.main', 'landing.files'],
      },
      { aspect: 'branch_prefix', value: 'feature/', origin: 'team' },
    ],
  };

  test.beforeEach(async ({ page, request }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await switchScenario(request, 'projects-and-start');
    await pair(page, request);
    await page.route('**/api/v1/projects/pm-mcp-clients/settings', async (route) => {
      if (route.request().method() !== 'GET') {
        await route.continue();
        return;
      }
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(VALUES),
      });
    });

    await page.goto('/projects');
    await expect(page.getByTestId('project-explorer-view')).toBeVisible();
    await page
      .getByTestId('section-favourites')
      .getByTestId('project-row-pm-mcp-clients')
      .getByRole('link')
      .first()
      .click();
    await expect(page.getByTestId('project-page')).toBeVisible();
    await page.getByRole('tab', { name: 'Setup' }).click();
    await expect(page).toHaveURL(/\/projects\/pm-mcp-clients\?tab=setup$/);
    await page.getByTestId('setting-input-branch_prefix').fill('fix/');
  });

  test('asks before its own tab leaves it: Stay keeps the tab and the value, Leave shows the work and asks nothing after it', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');

    await page.getByRole('tab', { name: 'Work' }).click();

    await expect(question).toBeVisible();
    await expect(question).toContainText('Leave this page?');
    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/tab=setup$/);
    await expect(page.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');

    await page.getByRole('tab', { name: 'Work' }).click();
    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(question).toHaveCount(0);
    await expect(page.getByTestId('project-page-work')).toBeVisible();

    // What was typed went with the tab: the rail is followed without a second question.
    await page
      .locator('.nav-rail')
      .getByRole('link', { name: /Reports/i })
      .click();
    await expect(page).toHaveURL(/\/reports/);
    await expect(question).toHaveCount(0);
  });

  test('asks before the rail leaves the page, and Stay keeps the project, its tab and the value', async ({
    page,
  }) => {
    const question = page.getByTestId('unsaved-changes-dialog');

    await page
      .locator('.nav-rail')
      .getByRole('link', { name: /Reports/i })
      .click();

    await expect(question).toBeVisible();
    await page.getByTestId('confirm-dialog-cancel').click();
    await expect(question).toHaveCount(0);
    await expect(page).toHaveURL(/\/projects\/pm-mcp-clients\?tab=setup$/);
    await expect(page.getByTestId('setting-input-branch_prefix')).toHaveValue('fix/');
  });
});
