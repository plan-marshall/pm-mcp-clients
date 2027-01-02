import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { expectNothingRedAtRest, openOverflow } from './helpers/acts.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

// Controlling work (UC-CTL-1..5): the mock runtime's contract for a plan's and an epic's actions,
// its holds, and a plan's settings, and the web app's own views of them.
const BASE = MOCK_RUNTIME_URL;

test.describe('Controlling work (UC-CTL-1..5)', () => {
  let secret;

  test.beforeAll(async ({ request }) => {
    const scenario = await request.post(`${BASE}/mock/scenario`, {
      data: { scenario: 'control' },
    });
    expect(scenario.ok()).toBeTruthy();

    const pair = await request.post(`${BASE}/api/v1/pair`, { data: { code: 'KXQB-MRTN' } });
    expect(pair.ok()).toBeTruthy();
    secret = (await pair.json()).device_secret;
  });

  const auth = () => ({ Authorization: `Bearer ${secret}` });

  async function pairBrowser(page, request) {
    const scenario = await request.post(`${BASE}/mock/scenario`, {
      data: { scenario: 'control' },
    });
    expect(scenario.ok()).toBeTruthy();
    const reset = await request.post(`${BASE}/mock/reset`, { data: {} });
    expect(reset.ok()).toBeTruthy();
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:', {
      timeout: 30000,
    });
  }

  test('serves the actions of a running plan with their availability', async ({ request }) => {
    const res = await request.get(`${BASE}/api/v1/plans/fix-relay/actions`, { headers: auth() });
    expect(res.ok()).toBeTruthy();
    const body = await res.json();
    expect(body.subject_id).toBe('fix-relay');
    expect(body.state).toBe('running');
    expect(body.actions.map((entry) => entry.action)).toEqual(
      expect.arrayContaining(['pause', 'cancel', 'chat', 'settings']),
    );
  });

  test('pauses a plan at its point and starts it again', async ({ request }) => {
    const pause = await request.post(`${BASE}/api/v1/plans/relay-auth-v2/actions/pause`, {
      headers: auth(),
      data: { point: 'phase' },
    });
    expect(pause.ok()).toBeTruthy();
    const paused = await pause.json();
    expect(paused.state).toBe('pausing');
    expect(paused.pausing_point).toBe('phase');

    const start = await request.post(`${BASE}/api/v1/plans/relay-auth-v2/actions/start`, {
      headers: auth(),
      data: {},
    });
    expect((await start.json()).state).toBe('running');
  });

  test('shows an integrity hold and releases it only on an accept', async ({ request }) => {
    const list = await request.get(`${BASE}/api/v1/plans/relay-cursor-order/holds`, {
      headers: auth(),
    });
    expect(list.ok()).toBeTruthy();
    const holds = await list.json();
    expect(holds).toHaveLength(1);
    expect(holds[0].kind).toBe('integrity_hold');
    expect(holds[0].file_path).toBe('references.json');

    const retry = await request.post(
      `${BASE}/api/v1/plans/relay-cursor-order/holds/H-0001/resolve`,
      { headers: auth(), data: { act: 'retry' } },
    );
    expect(retry.status()).toBe(409);

    const accept = await request.post(
      `${BASE}/api/v1/plans/relay-cursor-order/holds/H-0001/resolve`,
      { headers: auth(), data: { act: 'accept-edit' } },
    );
    expect((await accept.json()).released).toBe(true);
  });

  test('serves an epic archive disabled while the ledger lands and toggles automatic', async ({
    request,
  }) => {
    const landing = await request.get(`${BASE}/api/v1/epics/relay-docs-epic/actions`, {
      headers: auth(),
    });
    const landingBody = await landing.json();
    const archive = landingBody.actions.find((entry) => entry.action === 'archive');
    expect(archive.available).toBe(false);
    expect(archive.reason).toBe('the ledger is landing');

    const auto = await request.post(`${BASE}/api/v1/epics/relay-hardening/actions/auto`, {
      headers: auth(),
      data: { enabled: false },
    });
    expect((await auto.json()).auto_enabled).toBe(false);
  });

  test('guards a plan settings change against a stale revision', async ({ request }) => {
    const currentRes = await request.get(`${BASE}/api/v1/plans/fix-relay/settings`, {
      headers: auth(),
    });
    const settings = await currentRes.json();
    expect(settings.revision).toBe(7);

    const stale = await request.put(`${BASE}/api/v1/plans/fix-relay/settings`, {
      headers: auth(),
      data: { aspect: 'method', value: 'method.tests-after', revision: 6 },
    });
    expect(stale.status()).toBe(409);
    expect((await stale.json()).conflict).toBe(true);

    const applied = await request.put(`${BASE}/api/v1/plans/fix-relay/settings`, {
      headers: auth(),
      data: { aspect: 'method', value: 'method.tests-after', revision: 7 },
    });
    expect(applied.ok()).toBeTruthy();
    expect((await applied.json()).applied).toBe(true);
  });

  test('shows a running plan’s acts, its pause dialogue, and the point it holds at', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');

    await expect(page.getByTestId('plan-title')).toHaveText('Fix Relay Transport');
    await expect(page.getByTestId('action-pause')).toBeVisible();
    await expect(page.getByTestId('action-chat')).toBeVisible();
    // A destructive act is never at rest: cancel lives in the overflow.
    await expect(page.getByTestId('action-cancel')).toHaveCount(0);
    await expectNothingRedAtRest(page);

    await page.getByTestId('action-pause').click();
    await expect(page.getByRole('dialog', { name: 'Pause fix-relay?' })).toBeVisible();
    await page.getByLabel('After the current phase').check();
    await page.getByTestId('pause-confirm').click();

    await expect(page.getByTestId('action-start')).toBeVisible({ timeout: 5000 });
  });

  // WR2-322: a native radio takes the app's accent, the violet of the brand, not the browser's blue.
  test('draws the radios of the pause dialogue in the app’s accent colour', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');
    await page.getByTestId('action-pause').click();
    const dialog = page.getByRole('dialog', { name: 'Pause fix-relay?' });
    await expect(dialog).toBeVisible();

    const colours = await dialog.locator('input[type="radio"]').evaluateAll((radios) => {
      // The brand token, resolved by the browser to the same notation the accent is computed in.
      const probe = document.createElement('span');
      probe.style.color = 'var(--color-brand)';
      document.body.append(probe);
      const brand = getComputedStyle(probe).color;
      probe.remove();
      return { brand, accents: radios.map((radio) => getComputedStyle(radio).accentColor) };
    });
    expect(colours.accents.length).toBeGreaterThan(0);
    for (const accent of colours.accents) {
      expect(accent).toBe(colours.brand);
    }
  });

  test('keeps settings and cancel in the overflow of a running plan', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');

    const menu = await openOverflow(page.getByTestId('control-actions'));
    await expect(menu.getByTestId('action-settings')).toBeVisible();
    await expect(menu.getByTestId('action-cancel')).toBeVisible();
  });

  test('draws one primary act per state', async ({ page, request }) => {
    await pairBrowser(page, request);

    await page.goto('/plans/relay-metrics');
    await expect(page.getByTestId('action-start')).toBeVisible();
    await expect(page.locator('[data-testid="control-actions"] .btn--primary')).toHaveCount(1);

    await page.goto('/plans/fix-relay');
    await expect(page.getByTestId('action-pause')).toBeVisible();
    await expect(page.locator('[data-testid="control-actions"] .btn--primary')).toHaveCount(0);
  });

  test('shows what ends before a cancel and asks for the reason', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');

    await openOverflow(page.getByTestId('control-actions'));
    await page.getByTestId('action-cancel').click();
    await expect(page.getByRole('dialog', { name: 'End fix-relay?' })).toBeVisible();
    await expect(page.getByTestId('control-end-what-ends')).toBeVisible();
    await expect(page.getByTestId('confirm-dialog-confirm')).toBeDisabled();

    await page.getByTestId('end-reason').fill('replaced by plan relay-v2');
    await expect(page.getByTestId('confirm-dialog-confirm')).toBeEnabled();
    await page.getByTestId('confirm-dialog-confirm').click();
    await expect(page.getByTestId('action-pause')).toHaveCount(0, { timeout: 5000 });
  });

  test('resolves the integrity hold of a held plan through the design dialog, and shows what still holds', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/relay-cursor-order');

    // The holds are listed; the dialogue opens only from the Unblock act, titled by the cause.
    await page.getByTestId('open-hold-H-0001').click();
    const dialog = page.getByRole('dialog', {
      name: /The store file differs from its recorded digest\./,
    });
    await expect(dialog).toBeVisible();
    await expect(dialog.getByTestId('key-value-list')).toContainText('references.json');
    await expect(page.getByTestId('hold-act-accept-edit')).toHaveClass(/btn--secondary/);
    await expect(page.getByTestId('hold-close-button')).toHaveClass(/btn--ghost/);

    // An act that cannot be undone opens its own confirmation, with the reason as a TextField.
    await page.getByTestId('hold-act-accept-edit').click();
    const confirm = page.getByRole('dialog', { name: 'Accept the change' });
    await expect(confirm).toBeVisible();
    await confirm.getByRole('textbox', { name: 'Reason for this act' }).fill('the change is mine');
    await confirm.getByRole('button', { name: 'Back' }).click();

    await page.getByTestId('hold-act-accept-edit').click();
    await page
      .getByRole('dialog', { name: 'Accept the change' })
      .getByRole('button', { name: 'Accept the change' })
      .click();
    await expect(page.getByTestId('open-hold-H-0001')).toHaveCount(0, { timeout: 5000 });
    await expect(page.getByTestId('control-notice')).toContainText('relay-cursor-order goes on');
  });

  test('shows a held item with its acts', async ({ page, request }) => {
    await pairBrowser(page, request);

    await page.goto('/plans/relay-docs');
    await page.getByTestId('open-hold-H-0002').click();
    const held = page.getByRole('dialog', { name: /The task that served the item was lost\./ });
    await expect(held).toBeVisible();
    await expect(page.getByTestId('hold-act-cancel')).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(held).toHaveCount(0);
  });

  test('Escape closes the hold dialog and gives the focus back to the act of the view', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/relay-cursor-order');
    const opener = page.getByTestId('open-hold-H-0001');
    await opener.click();
    const dialog = page.getByRole('dialog', {
      name: /The store file differs from its recorded digest\./,
    });
    await expect(dialog).toBeVisible();

    await page.keyboard.press('Escape');

    await expect(dialog).toHaveCount(0);
    await expect(opener).toBeFocused();
  });

  test('offers a plan’s settings and reports a refused value', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');

    await openOverflow(page.getByTestId('control-actions'));
    await page.getByTestId('action-settings').click();
    await expect(page.getByTestId('settings-modal')).toBeVisible();
    await expect(page.getByTestId('settings-origin-landing')).toContainText('from the project');

    await page.getByTestId('settings-value-landing').selectOption('landing.main');
    await page.getByTestId('settings-save').click();

    await expect(page.getByTestId('settings-notice')).toContainText('is refused', {
      timeout: 5000,
    });
  });

  test('shows an epic’s workstreams, registers, tokens, events, and actions', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/epics/relay-hardening');

    await expect(page.getByTestId('epic-workstreams')).toBeVisible();
    await expect(page.getByTestId('workstream-WS-1')).toContainText('Reconnect');
    await expect(page.getByTestId('epic-row-relay-cursor-order')).toBeVisible();
    await expect(page.getByTestId('epic-mode')).toContainText('Automatic: on');

    // The sources, the landings, the reviews and the events are the epic's tabs (D6-1).
    await page.getByRole('tab', { name: 'Intent' }).click();
    await expect(page.getByTestId('epic-intent-sources')).toContainText('2 documents');

    await page.getByRole('tab', { name: 'Landings' }).click();
    await expect(page.getByTestId('epic-landing-count')).toHaveText('1 landing');

    await page.getByRole('tab', { name: 'Reviews' }).click();
    await expect(page.getByTestId('epic-findings')).toHaveText(/0 new · \d+ open · \d+ kept/);
    await expect(page.getByTestId('epic-watches')).toContainText('4 open');

    await page.getByRole('tab', { name: 'Events' }).click();
    await expect(page.getByTestId('epic-events')).toContainText('relay-auth-v2 asks a decision');

    // The tokens are the head line, with its one-step disclosure per plan.
    await expect(page.getByTestId('epic-tokens')).toBeVisible();
    await page.getByTestId('epic-tokens-disclosure').click();
    await expect(page.getByTestId('epic-own-tokens')).toBeVisible();

    await expect(page.getByTestId('action-next')).toBeVisible();
    const menu = await openOverflow(page.getByTestId('control-actions'));
    await expect(menu.getByTestId('action-auto')).toContainText('Automatic: on');
    await expect(menu.getByTestId('action-archive')).toBeVisible();
  });

  test('does not read a mounted dialog as an act at rest', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/plans/fix-relay');

    // The pause dialogue has no danger act, so only the mounted-dialog guard can refuse it.
    await page.getByTestId('action-pause').click();
    await expect(page.getByTestId('control-dialog-pause')).toBeVisible();

    const refused = await expectNothingRedAtRest(page, { timeout: 500 }).then(
      () => false,
      () => true,
    );
    expect(refused).toBe(true);
  });

  test('reaches a disabled overflow act with the keyboard and names its reason', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.goto('/epics/relay-docs-epic');

    const menu = await openOverflow(page.getByTestId('control-actions'));
    const archive = menu.getByTestId('action-archive');
    await expect(archive).toHaveAttribute('aria-disabled', 'true');
    await expect(archive).toHaveAttribute('title', 'the ledger is landing');

    const describedBy = await archive.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    await expect(page.locator(`#${describedBy}`)).toHaveText('the ledger is landing');
    // The reason is a second line under the entry at rest, before the focus reaches it (WR2-138).
    await expect(archive).not.toBeFocused();
    await expect(page.locator(`#${describedBy}`)).toBeVisible();
    const entryBox = await archive.boundingBox();
    const reasonBox = await page.locator(`#${describedBy}`).boundingBox();
    expect(reasonBox.y).toBeGreaterThan(entryBox.y);
    expect(reasonBox.y + reasonBox.height).toBeLessThanOrEqual(entryBox.y + entryBox.height);

    // The entry a disabled act hides behind is still reachable with the arrow keys.
    await page.keyboard.press('Home');
    await expect(archive).toBeFocused();
  });

  test('gives an overflow entry a 44 px target on a phone', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/plans/fix-relay');

    const menu = await openOverflow(page.getByTestId('control-actions'));
    const entry = menu.getByTestId('action-cancel');
    await expect(entry).toBeVisible();

    const box = await entry.boundingBox();
    expect(box).not.toBeNull();
    expect(box.height).toBeGreaterThanOrEqual(44);
  });

  test('toggles an epic’s automatic mode with the value it sets', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/epics/relay-hardening');

    const menu = await openOverflow(page.getByTestId('control-actions'));
    await expect(menu.getByTestId('action-auto')).toContainText('Automatic: on');
    await menu.getByTestId('action-auto').click();

    await expect(page.getByTestId('control-notice')).toContainText('starts no plan by itself', {
      timeout: 5000,
    });
    await openOverflow(page.getByTestId('control-actions'));
    await expect(page.getByTestId('action-auto')).toContainText('Automatic: off');
  });

  test('shows the archive check and the open finding that holds it', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/epics/relay-hardening');

    await openOverflow(page.getByTestId('control-actions'));
    await page.getByTestId('action-archive').click();

    await expect(page.getByRole('dialog', { name: 'Archive relay-hardening?' })).toBeVisible();
    await expect(page.getByTestId('archive-line-control.archive.open_findings')).toBeVisible();
    await expect(page.getByTestId('archive-carried')).toContainText('3 kept findings');
    await expect(page.getByTestId('archive-confirm')).toBeDisabled();
  });

  test('opens the findings review with every disposition', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.goto('/epics/relay-hardening');

    // The reviews are the epic's Reviews tab (D6-1).
    await page.getByRole('tab', { name: 'Reviews' }).click();
    await page.getByTestId('open-findings-review').click();

    await expect(page.getByTestId('review-modal')).toBeVisible();
    await expect(page.getByRole('dialog', { name: /findings review/ })).toBeVisible();
    await expect(page.getByTestId('review-item-F-0004')).toContainText(
      'Reconnect loses the last event',
    );
    await expect(page.getByTestId('review-item-F-0004')).toHaveClass(/btn--secondary/);
    await page.getByTestId('review-item-F-0005').click();
    await expect(page.getByTestId('review-untrusted')).toBeVisible();
  });

  test('opens a plan’s actions from its row in Running Work', async ({ page, request }) => {
    await pairBrowser(page, request);
    await page.getByRole('link', { name: /Running work/i }).click();

    await page.getByTestId('overview-actions-fix-relay').click();

    await expect(page.getByTestId('action-pause')).toBeVisible();
  });

  test('gives the focus back to a row’s menu trigger after its pause, and opens the plan’s page for its chat', async ({
    page,
    request,
  }) => {
    await pairBrowser(page, request);
    await page.getByRole('link', { name: /Running work/i }).click();

    const trigger = page.getByTestId('overview-actions-fix-relay');

    // The pause dialogue returns the focus to the control that opened it, which is the row's menu
    // trigger the menu hands it back to when it closes.
    await trigger.click();
    await page.getByTestId('action-pause').click();
    await expect(page.getByRole('dialog', { name: 'Pause fix-relay?' })).toBeVisible();
    await page.getByTestId('pause-keep').click();
    await expect(trigger).toBeFocused();

    // The list has no side column for a chat: the row's chat act opens the plan's page, whose
    // side column holds the chat, and Escape in it hides the chat and leaves the page.
    await trigger.click();
    await page.getByTestId('action-chat').click();
    await expect(page).toHaveURL(/\/plans\/fix-relay\?.*chat=open/);
    const column = page.getByTestId('side-column');
    await expect(column.getByTestId('chat')).toBeVisible();
    await expect(column.getByRole('textbox', { name: 'Your message' })).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(column).toHaveCount(0);
    await expect(page).not.toHaveURL(/chat=open/);
    await expect(page).toHaveURL(/\/plans\/fix-relay/);
  });

  for (const width of [1440, 390]) {
    test(`chats about a finding beside it in the review at ${width} px, and the item shows what the accepted proposal changed`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width, height: 900 });
      await pairBrowser(page, request);
      await page.goto('/epics/relay-hardening');
      await page.getByRole('tab', { name: 'Reviews' }).click();
      await page.getByTestId('open-findings-review').click();
      const review = page.getByRole('dialog', { name: /findings review/ });
      await expect(review).toBeVisible();
      const item = page.getByTestId('review-item-F-0004');
      await expect(item).toContainText('open');
      await item.click();

      await page.getByTestId('review-chat').click();

      // The chat is a column inside the dialog; the address names no chat.
      const column = review.getByTestId('side-column');
      const chat = column.getByTestId('chat');
      await expect(chat).toBeVisible();
      await expect(page).not.toHaveURL(/chat=open/);
      const itemColumn = page.getByTestId('review-object-column');
      if (width === 390) {
        // Both do not fit: the chat takes the dialog's space.
        await expect(itemColumn).toBeHidden();
      } else {
        await expect(itemColumn).toBeVisible();
        const [itemBox, chatBox] = [await itemColumn.boundingBox(), await column.boundingBox()];
        expect(chatBox.x).toBeGreaterThanOrEqual(itemBox.x + itemBox.width - 1);
      }

      const composer = chat.getByRole('textbox', { name: 'Your message' });
      await composer.fill('Does it have to be fixed now?');
      await chat.getByRole('button', { name: 'Send' }).click();
      await expect(chat).toContainText('Three points:', { timeout: 15000 });
      await expect(chat.getByRole('button', { name: 'Send' })).toBeVisible({ timeout: 15000 });
      await composer.fill('Then what do you propose?');
      await chat.getByRole('button', { name: 'Send' }).click();
      await expect(chat).toContainText('Here is what I would change.', { timeout: 15000 });
      const accept = chat.getByRole('button', { name: 'Accept' });
      await expect(accept).toBeVisible({ timeout: 15000 });
      await accept.click();

      // Hiding the chat returns to the item, which shows its new disposition without a reload.
      await expect(chat.getByTestId('proposal-folded')).toBeVisible({ timeout: 15000 });
      await column.getByRole('button', { name: 'Hide the chat' }).click();
      await expect(column).toHaveCount(0);
      await expect(review).toBeVisible();
      await expect(item).toContainText('watch');
      await expect(page.getByTestId('review-changed-F-0004')).toHaveText('changed in the chat');
    });
  }

  for (const { width, path, locale } of [
    { width: 390, path: '/plans/fix-relay', locale: 'en' },
    { width: 390, path: '/plans/fix-relay', locale: 'de' },
    { width: 768, path: '/epics/relay-docs-epic', locale: 'en' },
    { width: 1024, path: '/epics/relay-docs-epic', locale: 'en' },
    { width: 1440, path: '/epics/relay-docs-epic', locale: 'de' },
  ]) {
    test(`keeps every entry of the head's menu inside the viewport at ${width} px in ${locale} on ${path} (WR2-005)`, async ({
      page,
      request,
    }) => {
      await page.setViewportSize({ width, height: 844 });
      await pairBrowser(page, request);
      await page.evaluate((value) => localStorage.setItem('pm_locale', value), locale);
      await page.goto(path);
      await expect(page.locator('html')).toHaveAttribute('lang', locale);

      const menu = await openOverflow(page.getByTestId('control-actions'));
      await expect(menu).toBeVisible();
      await expect(menu).toHaveAttribute('data-side', /^(start|end)$/);

      const entries = await menu.getByRole('menuitem').all();
      expect(entries.length).toBeGreaterThan(0);
      for (const entry of [menu, ...entries]) {
        const box = await entry.boundingBox();
        expect(box.x).toBeGreaterThanOrEqual(0);
        expect(box.x + box.width).toBeLessThanOrEqual(width);
      }
    });
  }
});
