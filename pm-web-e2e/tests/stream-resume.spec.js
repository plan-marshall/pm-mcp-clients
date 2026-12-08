import { test, expect } from '@playwright/test';
import { pair, switchScenario } from './helpers/pairing.js';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';

/**
 * The event stream resumes where it stopped (UA-043).
 *
 * A dropped `/api/v1/events` reconnects with the id the stream saw last, so the runtime replays
 * what was missed; and the store reads the counts and the list again on that reconnect instead of
 * waiting for the next event or a reload. The reconnect proof is a route-level cut of the stream:
 * the pinned browser tool cannot cut a request (`AGENTS.md` § Browser checks, Re-Grounding 2026-11-30).
 */
test.describe('The event stream resumes after a drop', () => {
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

  test('reconnects with Last-Event-ID and reads the open decisions again', async ({
    page,
    request,
  }) => {
    // Arrange: the first answer carries an id no buffered event follows and ends, the second is
    // dropped, and the third is held until the decision below exists. The high id keeps the runtime
    // from replaying the event to the resumed connection, so only the reconnect's own read can show
    // it. A route a page registers cannot abort a response that is already streaming, so the drop is
    // a refused request, not a cut live connection.
    const streamHeaders = [];
    let streamCount = 0;
    let releaseResume;
    const resumeGate = new Promise((resolve) => {
      releaseResume = resolve;
    });
    await page.route('**/api/v1/events', async (route) => {
      streamHeaders.push(route.request().headers());
      streamCount += 1;
      if (streamCount === 1) {
        await route.fulfill({
          status: 200,
          contentType: 'text/event-stream',
          body: 'id: 999999\nevent: ping\ndata: {"n":1}\n\n',
        });
        return;
      }
      if (streamCount === 2) {
        await route.abort('failed');
        return;
      }
      await resumeGate;
      await route.continue();
    });

    await page.goto('/');
    await expect(page.getByTestId('inbox-view')).toBeVisible();
    await expect.poll(() => streamCount, { timeout: 20000 }).toBeGreaterThanOrEqual(3);

    // Assert: the first connect sent no id, and the connect after the drop resumed from it
    expect(streamHeaders[0]['last-event-id']).toBeUndefined();
    expect(streamHeaders[2]['last-event-id']).toBe('999999');

    // Act: a decision opens on the runtime while the client is still away, and only then does the
    // stream come back — so nothing but the reconnect's own read can show it.
    const opened = await request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
      data: {
        event: 'decision.opened',
        data: {
          id: 'Q-203',
          revision: 1,
          title: 'A decision during the drop',
          subject: 'plan fix-relay',
          scope: 'plan',
          asking_phase: 'execute',
          asking_role: 'implement',
          blocks: 'plan',
          reversibility: 'reversible',
          parts: [],
        },
      },
    });
    expect(opened.ok()).toBeTruthy();
    releaseResume();

    // Assert: the store reads the open decisions again, so the new one shows without a reload
    const secret = await page.evaluate(() => localStorage.getItem('pm_device_secret'));
    const decisions = await request.get(`${MOCK_RUNTIME_URL}/api/v1/decisions`, {
      headers: { Authorization: `Bearer ${secret}` },
    });
    expect(decisions.ok()).toBeTruthy();
    const open = await decisions.json();
    expect(open.some((decision) => decision.id === 'Q-203')).toBe(true);
    await expect(
      page.getByTestId('nav-decisions-btn-count').locator('[aria-hidden="true"]'),
    ).toHaveText(String(open.length), {
      timeout: 30000,
    });
  });
});
