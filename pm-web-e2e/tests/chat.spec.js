import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { pair, switchScenario } from './helpers/pairing.js';
import { openPlan } from './helpers/plans.js';

/**
 * The plan's and the epic's chat in the template's side column (`chat.adoc#placement`,
 * `navigation.adoc#side-columns`): open, stream, stop, hide and return, reload, a second device
 * through the mock's broadcast, and the widths, the rail and the two themes.
 *
 * The mock's `running-work` scenario seeds the `fix-relay` plan's chat and the `relay-hardening`
 * epic's chat. Every expectation waits on the event the app produces, never on a timer.
 */

const SIDE = '[data-testid="side-column"]';
const CHAT = '[data-testid="chat"]';
const SEEDED_REPLY = 'Yes. TASK-4 tests one transport only; I propose a second test.';

/**
 * Opens the operator's plan and its chat from the plan page.
 *
 * @param page the Playwright page
 */
async function openPlanChat(page) {
  await openPlan(page, 'Fix Relay Transport');
  await page.getByTestId('action-chat').click();
  await expect(page.locator(SIDE)).toBeVisible();
  await expect(page.locator(CHAT)).toBeVisible();
}

test.describe('the chat about ended work', () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'fully-onboarded');
    await pair(page, request);
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup: the next suite's own switch is the authority.
    }
  });

  /**
   * Opens the ended subject's chat from its acts, writes to the role, reads the reply, accepts the
   * follow-up proposal and sees the notice with the chat still open (`chat.adoc#everywhere`).
   *
   * @param page the Playwright page
   * @param path the ended plan's or epic's address
   * @param seededReply the reply the archived chat already holds
   */
  async function talkToEndedWork(page, path, seededReply) {
    await page.goto(path);
    await page.getByTestId('action-chat').click();

    // The chat about ended work stands beside it, in the page's side column, like any other.
    await expect(page).toHaveURL(/chat=open/);
    const chat = page.locator(SIDE).getByTestId('chat');
    await expect(chat).toBeVisible();
    await expect(page.getByTestId('chat')).toHaveCount(1);
    await expect(chat).toContainText(seededReply);

    const composer = page.getByRole('textbox', { name: 'Your message' });
    await composer.fill('What would a new attempt need?');
    await page.getByRole('button', { name: 'Send' }).click();
    await expect(chat).toContainText('What would a new attempt need?');
    await expect(chat).toContainText('Here is what I would change.', { timeout: 15000 });

    // The role's one proposal is the follow-up plan; accepting it opens the start.
    const accept = chat.getByRole('button', { name: 'Start a plan with it' });
    await expect(accept).toBeVisible({ timeout: 15000 });
    // The card's other act is the chat's own word, as for every proposal.
    await expect(chat.getByRole('button', { name: 'Reject' })).toBeVisible();
    await accept.click();

    await expect(chat).toContainText(
      'A new plan is being started in pm-mcp-clients with this description',
      { timeout: 15000 },
    );
    // The chat goes on: it is not ended by the accept, and the composer stays usable.
    await expect(chat.getByRole('textbox', { name: 'Your message' })).toBeEnabled();
    await expect(chat).toContainText(seededReply);
  }

  test('opens the ended plan’s chat, answers a message and starts the follow-up plan', async ({
    page,
  }) => {
    await talkToEndedWork(page, '/plans/docs-typo', 'You cancelled it: replaced by relay-v2.');
  });

  test('opens the ended epic’s chat, answers a message and starts the follow-up plan', async ({
    page,
  }) => {
    await page.goto('/epics/relay-legacy-epic');
    await expect(page.getByTestId('epic-state')).toHaveText('ended', { timeout: 15000 });
    await talkToEndedWork(
      page,
      '/epics/relay-legacy-epic',
      'Start from the two documents it landed, and keep the plan small.',
    );
  });
});

test.describe("the plan's chat in the side column", () => {
  test.beforeEach(async ({ page, request }) => {
    await switchScenario(request, 'running-work');
    await pair(page, request);
    await page.goto('/overview');
    await expect(page.locator('.overview')).toBeVisible();
  });

  test.afterAll(async ({ request }) => {
    try {
      await switchScenario(request, 'web-pairing');
    } catch {
      // Best-effort cleanup: the next suite's own switch is the authority.
    }
  });

  test('opens, hides with its address, returns, and survives a reload', async ({ page }) => {
    await openPlanChat(page);
    await expect(page.locator(CHAT)).toContainText(SEEDED_REPLY);
    await expect(page).toHaveURL(/chat=open/);

    // The template's _Hide the chat_ replaces the address; the chat's own act is not drawn beside it.
    const side = page.locator(SIDE);
    await expect(side.getByRole('button', { name: 'Hide the chat' })).toHaveCount(1);
    await side.getByRole('button', { name: 'Hide the chat' }).click();
    await expect(page.locator(SIDE)).toHaveCount(0);
    await expect(page).not.toHaveURL(/chat=open/);

    // Opening again returns to the same chat, and a reload restores it from the address.
    await page.getByTestId('action-chat').click();
    await expect(page.locator(CHAT)).toContainText(SEEDED_REPLY);
    await page.reload();
    await expect(page.locator(SIDE)).toBeVisible();
    await expect(page.locator(CHAT)).toContainText(SEEDED_REPLY);
  });

  test('sends, streams a reply, stops it, and keeps the stopped reply', async ({
    page,
    request,
  }) => {
    await openPlanChat(page);

    const composer = page.getByRole('textbox', { name: 'Your message' });
    await composer.fill('Please also cover the retry path.');
    await page.getByRole('button', { name: 'Send' }).click();
    await expect(page.locator(CHAT)).toContainText('Please also cover the retry path.');

    // The streaming reply offers Stop; stopping ends it with the text so far.
    const stop = page.getByRole('button', { name: 'Stop the reply' });
    await expect(stop).toBeVisible({ timeout: 15000 });
    await stop.click();
    await expect(stop).toHaveCount(0, { timeout: 15000 });
    await expect(page.locator(CHAT)).toContainText('Stopped; the reply so far is kept.');

    // A stop the runtime refuses shows its own line, never a silent pass.
    await composer.fill('A second message, so another reply is written.');
    await page.getByRole('button', { name: 'Send' }).click();
    await expect(stop).toBeVisible({ timeout: 15000 });
    const armed = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { failure: 'http_error', status: 503, code: 'act_not_available' },
    });
    expect(armed.ok()).toBeTruthy();
    await stop.click();
    await expect(page.getByTestId('chat-act-failure')).toContainText('Could not stop the reply.');
  });

  test('asks again for a lost reply and adds one operator turn', async ({ page, request }) => {
    await openPlanChat(page);

    const armed = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { failure: 'lost' },
    });
    expect(armed.ok()).toBeTruthy();

    const composer = page.getByRole('textbox', { name: 'Your message' });
    await composer.fill('This reply will be lost once.');
    await page.getByRole('button', { name: 'Send' }).click();

    await expect(page.locator(CHAT)).toContainText('The reply was lost');
    await page.getByRole('button', { name: 'Try again' }).click();
    // The lost turn stays, and the retry adds the operator turn that asks again.
    await expect(page.locator(CHAT).getByText('This reply will be lost once.')).toHaveCount(2);
  });

  test('receives the reply of a second device through the mock broadcast', async ({
    page,
    request,
  }) => {
    await openPlanChat(page);

    const sent = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: {
        event: 'chat.turn.started',
        data: {
          chat_id: 'C-0001',
          turn_id: 'T-9001',
          kind: 'message',
          author: 'operator',
          format: 'plain',
          untrusted: false,
          text: 'Sent from the phone.',
        },
      },
    });
    expect(sent.ok()).toBeTruthy();

    await expect(page.locator(CHAT)).toContainText('Sent from the phone.');
  });

  test('keeps a failed send Not sent across a reload, and Retry delivers it once', async ({
    page,
    request,
  }) => {
    await openPlanChat(page);
    const composer = page.getByRole('textbox', { name: 'Your message' });
    await composer.fill('This send will fail once.');

    const armed = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { failure: 'http_error', status: 503, code: 'act_not_available' },
    });
    expect(armed.ok()).toBeTruthy();

    await page.getByRole('button', { name: 'Send' }).click();
    await expect(page.locator(CHAT)).toContainText('Not sent');

    // The turn survives the reload: the same one, Not sent, with Retry.
    await page.reload();
    await expect(page.locator(CHAT)).toContainText('This send will fail once.');
    await expect(page.locator(CHAT)).toContainText('Not sent');

    await page.getByRole('button', { name: 'Try again' }).click();
    await expect(page.locator(CHAT)).not.toContainText('Not sent');
    await expect(page.getByRole('button', { name: 'Try again' })).toHaveCount(0);
    await expect(page.locator(CHAT).getByText('This send will fail once.')).toHaveCount(1);
  });

  test('shows the accept and reject failure lines when the acts are refused', async ({
    page,
    request,
  }) => {
    await openPlanChat(page);

    const acceptArmed = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { failure: 'http_error', status: 503, code: 'act_not_available' },
    });
    expect(acceptArmed.ok()).toBeTruthy();
    await page.getByRole('button', { name: 'Accept' }).click();
    await expect(page.getByTestId('chat-act-failure')).toContainText(
      'Could not accept the proposal.',
    );

    const rejectArmed = await request.post(`${MOCK_RUNTIME_URL}/mock/inject`, {
      data: { failure: 'http_error', status: 503, code: 'act_not_available' },
    });
    expect(rejectArmed.ok()).toBeTruthy();
    await page.getByRole('button', { name: 'Reject' }).click();
    await expect(page.getByTestId('chat-act-failure')).toContainText(
      'Could not reject the proposal.',
    );
  });

  test('docks beside the plan on a wide screen and takes the space below', async ({ page }) => {
    await page.setViewportSize({ width: 1920, height: 1000 });
    await openPlanChat(page);
    await expect(page.locator(SIDE)).not.toHaveClass(/side-column--taken/);
    const wide = Number.parseFloat(
      await page.locator(SIDE).evaluate((el) => el.style.getPropertyValue('--side-width')),
    );
    expect(wide).toBe(480);

    // At 1440 the window shows the plan beside its chat: the object keeps 480 px or more and the
    // chat takes the narrow side width (`navigation.adoc#side-columns`, WR2-135).
    await page.setViewportSize({ width: 1440, height: 900 });
    await expect(page.locator(SIDE)).not.toHaveClass(/side-column--taken/);
    await expect
      .poll(() => page.locator(SIDE).evaluate((el) => el.style.getPropertyValue('--side-width')))
      .toBe('400px');
    await expect(page.getByTestId('object-page-main')).toBeVisible();
    const objectBox = await page.getByTestId('triage-detail').boundingBox();
    expect(objectBox?.width ?? 0).toBeGreaterThanOrEqual(480);

    await page.setViewportSize({ width: 1024, height: 800 });
    await expect(page.locator(SIDE)).toHaveClass(/side-column--taken/);

    await page.setViewportSize({ width: 390, height: 844 });
    await expect(page.locator(SIDE)).toHaveClass(/side-column--taken/);
    await expect(page.getByTestId('object-page-main')).not.toBeVisible();
  });

  for (const viewport of [
    { width: 1440, height: 900 },
    { width: 390, height: 844 },
  ]) {
    test(`follows the conversation at ${viewport.width} px: the field stays in view and the log rests at its end (WR2-032)`, async ({
      page,
    }) => {
      await page.setViewportSize(viewport);
      // The address opens the chat at every width; on a phone its act stands in the plan's menu.
      await page.goto('/plans/fix-relay?chat=open');
      await expect(page.locator(CHAT)).toBeVisible();
      await expect(page.locator(CHAT)).toContainText(SEEDED_REPLY);
      const composer = page.getByRole('textbox', { name: 'Your message' });
      const log = page.locator(`${CHAT} [role="log"]`);
      const atEnd = () =>
        log.evaluate((el) => Math.round(el.scrollHeight - el.scrollTop - el.clientHeight));

      // The chat opens at its end, with the field inside the window.
      await expect(composer).toBeInViewport({ ratio: 1 });
      await expect.poll(atEnd).toBeLessThanOrEqual(24);

      for (const text of ['Please also cover the retry path.', 'And name the test for it.']) {
        await composer.fill(text);
        await page.getByRole('button', { name: 'Send' }).click();
        await expect(page.locator(CHAT)).toContainText(text);
        const stop = page.getByRole('button', { name: 'Stop the reply' });
        await expect(stop).toBeVisible({ timeout: 15000 });
        await expect(stop).toHaveCount(0, { timeout: 30000 });

        // The transcript scrolled in its own box: the page did not grow, the field did not leave
        // the window, and the reader who was at the end is still there.
        await expect(composer).toBeInViewport({ ratio: 1 });
        await expect.poll(atEnd).toBeLessThanOrEqual(24);
        // The frame's content is the page's scroller: neither the document nor it may grow.
        const pageGrew = await page.evaluate(() => {
          const root = document.documentElement;
          const main = document.querySelector('#main-content');
          return Math.max(
            root.scrollHeight - root.clientHeight,
            main === null ? 0 : main.scrollHeight - main.clientHeight,
          );
        });
        expect(pageGrew).toBeLessThanOrEqual(1);
      }

      // Scrolled up, the transcript stays where the reader put it and the pill names the new reply.
      await log.evaluate((el) => {
        el.scrollTop = 0;
        el.dispatchEvent(new Event('scroll'));
      });
      await composer.fill('One more, while I read above.');
      await page.getByRole('button', { name: 'Send' }).click();
      // The reply itself has come and ended before the place is read: the operator's own turn
      // raises the pill too, and a reply that scrolled the reader down would arrive after it.
      await expect(page.locator(CHAT)).toContainText('One more, while I read above.');
      const replying = page.getByRole('button', { name: 'Stop the reply' });
      await expect(replying).toBeVisible({ timeout: 15000 });
      await expect(replying).toHaveCount(0, { timeout: 30000 });
      await expect(page.getByRole('button', { name: 'New reply' })).toBeVisible({ timeout: 30000 });
      expect(await log.evaluate((el) => el.scrollTop)).toBeLessThan(24);
      await page.getByRole('button', { name: 'New reply' }).click();
      await expect.poll(atEnd).toBeLessThanOrEqual(24);
    });
  }

  test('docks in German, in the dark, with the rail collapsed', async ({ page }) => {
    await page.setViewportSize({ width: 1920, height: 1000 });
    await page.evaluate(() => {
      localStorage.setItem('pm_theme', 'dark');
      localStorage.setItem('pm_locale', 'de');
    });
    await page.reload();
    await page.getByRole('button', { name: 'Navigation einklappen' }).click();

    await openPlanChat(page);

    await expect(page.locator(SIDE)).not.toHaveClass(/side-column--taken/);
    await expect(page.getByRole('button', { name: 'Blende den Chat aus' })).toBeVisible();
  });
});
