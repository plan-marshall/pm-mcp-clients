import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';
import { startAsAskedBrowser } from './helpers/pairing.js';

/**
 * Focuses a control with the keyboard modality and asserts that its focus ring is present and
 * that no scrolling or clipping ancestor cuts it off, the box inflated by the 4 px ring.
 *
 * @param {import('@playwright/test').Page} page the browser page
 * @param {import('@playwright/test').Locator} locator the control to focus
 */
async function expectFocusRing(page, locator) {
  await page.keyboard.press('Shift');
  await locator.focus();
  const result = await locator.evaluate((element) => {
    // The ring is drawn on the row of an outline item (its children sit below it), or on the
    // focused control itself.
    const ringed = element.matches('.outline-tree__item')
      ? (element.querySelector(':scope > .outline-tree__row') ?? element)
      : element;
    const style = getComputedStyle(ringed);
    const ringPresent = style.boxShadow !== 'none' && style.boxShadow.includes('rgb');
    const ring = 4;
    const rect = ringed.getBoundingClientRect();
    const inflated = {
      left: rect.left - ring,
      right: rect.right + ring,
      top: rect.top - ring,
      bottom: rect.bottom + ring,
    };
    const failures = [];
    for (let ancestor = ringed.parentElement; ancestor; ancestor = ancestor.parentElement) {
      const ancestorStyle = getComputedStyle(ancestor);
      const clips = /(auto|scroll|hidden|clip)/.test(
        `${ancestorStyle.overflowX} ${ancestorStyle.overflowY}`,
      );
      if (!clips) continue;
      const box = ancestor.getBoundingClientRect();
      const clip = {
        left: box.left + (Number.parseFloat(ancestorStyle.borderLeftWidth) || 0),
        right: box.right - (Number.parseFloat(ancestorStyle.borderRightWidth) || 0),
        top: box.top + (Number.parseFloat(ancestorStyle.borderTopWidth) || 0),
        bottom: box.bottom - (Number.parseFloat(ancestorStyle.borderBottomWidth) || 0),
      };
      if (
        inflated.left < clip.left - 1 ||
        inflated.right > clip.right + 1 ||
        inflated.top < clip.top - 1 ||
        inflated.bottom > clip.bottom + 1
      ) {
        failures.push(
          `${ancestor.className || ancestor.tagName}: ${JSON.stringify({ inflated, clip })}`,
        );
      }
    }
    return { ringPresent, boxShadow: style.boxShadow, failures };
  });
  expect(result.ringPresent, `focus ring present: ${result.boxShadow}`).toBe(true);
  expect(result.failures).toEqual([]);
}

test.describe('Process Designer Flow (UC-PLN-3)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch the mock runtime to the designer scenario
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'designer' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage and pair with the scenario's code
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');

    // Open the designer from the settings
    await page.getByRole('link', { name: 'Settings' }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByTestId('open-designer-btn').click();
    await expect(page.getByTestId('process-designer')).toBeVisible();
    await expect(page).toHaveURL(/\/designer(\?.*)?$/);
  });

  test.afterAll(async ({ request }) => {
    try {
      await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
        data: { scenario: 'web-pairing' },
      });
    } catch {
      // Best-effort cleanup
    }
  });

  test('loads the installed units and the building-block palette', async ({ page }) => {
    await expect(page.getByTestId('designer-title')).toHaveText('Process designer');
    await expect(page.getByTestId('designer-checked')).toContainText(
      "checked against this machine's projects",
    );

    // A machine unit is opened and its text is in the editor.
    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);
    await expect(page.getByRole('tab')).toHaveText(['Units', 'Building blocks', 'About']);

    // The compiled-only unit is marked in the units list.
    await expect(page.getByTestId('unit-compiled-epic')).toBeVisible();

    // The palette groups the blocks of the machine catalogue.
    await page.getByRole('tab', { name: 'Building blocks' }).click();
    await expect(page.getByTestId('block-palette')).toBeVisible();
    await expect(page.getByTestId('block-group-primitive')).toBeVisible();
    await expect(page.getByTestId('block-select-git.commit_and_push')).toBeVisible();
  });

  test('validates the unit and shows the composed process', async ({ page }) => {
    await page.getByTestId('validate-button').click();

    await expect(page.getByTestId('validation-stage-parse')).toContainText('parses');
    await expect(page.getByTestId('validation-valid')).toContainText('the runtime would load it');

    await page.getByTestId('validation-toggle').click();
    await page.getByTestId('preview-button').click();
    const preview = page.getByTestId('composed-preview');
    await expect(preview).toBeVisible();
    await expect(preview).toContainText('If a plan started now');
    await expect(page.getByTestId('preview-node-phase-6-finalize')).toBeVisible();
  });

  test('shows a parse finding for invalid text', async ({ page }) => {
    const editor = page.getByTestId('workflow-text');
    await editor.fill('this is not a workflow');

    await page.getByTestId('validate-button').click();

    await expect(page.getByTestId('validation-stage-parse')).toContainText('parses');
    await expect(page.getByTestId('validation-summary')).toContainText('1 finding');
    await page.getByTestId('validation-toggle').click();
    await expect(page.getByTestId('validation-findings')).toContainText(
      'the unit does not open with its frontmatter',
    );
    await expect(page.getByTestId('place-button')).toBeDisabled();
  });

  test('inserts a building block into the text', async ({ page }) => {
    await page.getByRole('tab', { name: 'Building blocks' }).click();
    await page.getByTestId('block-insert-git.commit_and_push').click();

    await expect(page.getByTestId('workflow-text')).toHaveValue(
      /call git\.commit_and_push entry commit/,
    );
  });

  test('shows the difference and places the open unit in a project', async ({ page }) => {
    // Choose the project explicitly so the placement lands there, and wait for the units the
    // choice reloads before editing: that load opens the project's unit and would replace the fill.
    const projectLoaded = page.waitForResponse(
      (response) =>
        response.url().includes('/api/v1/projects/pm-mcp-clients/workflows') && response.ok(),
    );
    await page.getByTestId('project-select').selectOption('pm-mcp-clients');
    await projectLoaded;

    // A changed unit is what the comparison and the placing are for; the same text is refused.
    await page
      .getByTestId('workflow-text')
      .fill(
        '---\nname: Landing\ndescription: A unit of the test.\ntype: subworkflow\n' +
          'icon: workflow.default\nentry: start\nexit: done\nmodification_date: 2026-10-14\n' +
          'version: 1.0.0\nauthor: Oliver Wolff\n---\n' +
          'workflow landing.pull-request version 2 format 1\nstate start\n  done -> done\n',
      );
    await expect(page.getByTestId('workflow-text')).toHaveValue(/state start/);

    await page.getByTestId('validate-button').click();
    await expect(page.getByTestId('validation-valid')).toBeVisible();

    await page.getByTestId('place-button').click();
    await expect(page.getByTestId('place-dialog')).toBeVisible();
    await page.getByTestId('place-compare').click();

    await expect(page.getByTestId('designer-diff')).toBeVisible();
    await expect(page.getByTestId('place-confirm')).toBeVisible();
    await page.getByTestId('place-confirm').click();

    // A thing that was committed and landed says where: the result names the project.
    await expect(page.getByTestId('designer-place-done')).toContainText(/Placed in .+: /, {
      timeout: 15000,
    });
  });

  test('tests the rail and the outline through the designer at 1440 and 390 px', async ({
    page,
  }) => {
    for (const width of [1440, 390]) {
      await page.setViewportSize({ width, height: width === 390 ? 844 : 900 });
      await page.goto('/designer');
      await page.evaluate(() => localStorage.removeItem('pm_flow_view'));
      await page.reload();
      await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);

      if (width >= 768) {
        for (const name of ['Units', 'Building blocks', 'About']) {
          await expectFocusRing(
            page,
            page.getByTestId('designer-panel').getByRole('tab', { name }),
          );
        }
      } else {
        await page.getByRole('tab', { name: 'Text' }).click();
        await page.getByTestId('panel-open').click();
        await expect(page.getByTestId('designer-panel')).toHaveAttribute(
          'data-drawer-open',
          'true',
        );
        // On the phone the drawer is the list of units over the whole width, without tabs of its
        // own: the four tabs of the phone stay the only ones.
        const drawer = page.getByTestId('designer-panel');
        await expect(drawer.getByRole('tab')).toHaveCount(0);
        await expect(drawer.getByTestId('units-list')).toBeVisible();
        const drawerBox = await drawer.boundingBox();
        const workspaceBox = await page.locator('.designer__workspace').boundingBox();
        expect(drawerBox.width).toBeGreaterThanOrEqual(workspaceBox.width - 1);
        await expectFocusRing(page, page.getByTestId('drawer-close'));
        await page.getByTestId('drawer-close').click();
        await expect(drawer).toHaveAttribute('data-drawer-open', 'false');
      }

      await page.getByTestId('validate-button').click();
      const rail = page.getByRole('group', { name: /The flow of / });
      const tree = page.getByRole('tree', { name: 'Structure' });
      if (width >= 768) {
        await expect(rail).toBeVisible();
        await expectFocusRing(page, page.getByTestId('rail-select-landing.open'));
        await page.getByTestId('rail-select-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
        await expectFocusRing(page, page.getByTestId('outline-state-landing.open'));
        await page.keyboard.press('Alt+O');
        await expect(rail).toBeVisible();
        await page.getByTestId('rail-select-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
      } else {
        await page.getByRole('tab', { name: 'Flow' }).click();
        await expect(tree).toBeVisible();
        await expectFocusRing(page, page.getByTestId('outline-state-landing.open'));
        await page.getByTestId('outline-state-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(rail).toBeVisible();
        await expectFocusRing(page, page.getByTestId('rail-select-landing.open'));
        await page.getByTestId('rail-select-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
      }

      const call = page.getByTestId('outline-call-landing.open-git.commit_and_push');
      await call.focus();
      await page.keyboard.press('Enter');
      if (width < 768) {
        await page.getByRole('tab', { name: 'Text' }).click();
      }
      await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow git\.commit_and_push/);
      await expect(page).toHaveURL(/unit=git\.commit_and_push/);
      await expect(page).toHaveURL(/level=machine/);
    }
  });

  test('shows the whole code of a unit on a line of its own at 1024 px in German', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1024, height: 900 });
    await page.evaluate(() => localStorage.setItem('pm_locale', 'de'));
    await page.goto('/designer');
    await expect(page.getByTestId('designer-title')).toHaveText('Prozess-Designer');
    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);

    // At 1024 px the units stand in the drawer, 17rem wide.
    await page.getByTestId('panel-open').click();
    await expect(page.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'true');
    await expect(page.getByTestId('unit-name-landing.pull-request')).toBeVisible();

    const codes = await page.getByTestId('units-list').evaluate((list) =>
      Array.from(list.querySelectorAll('[data-testid^="unit-name-"]')).map((name) => {
        const code = name.querySelector('code');
        const label = name.querySelector('.designer__unit-label');
        const style = getComputedStyle(code);
        return {
          unit: code.textContent,
          // How far the code's box reaches past the room its row leaves it.
          overhang: code.getBoundingClientRect().right - name.getBoundingClientRect().right,
          scrollWidth: code.scrollWidth,
          clientWidth: code.clientWidth,
          textOverflow: style.textOverflow,
          // Whether the code starts below its label, on a line of its own.
          below: label
            ? code.getBoundingClientRect().top >= label.getBoundingClientRect().bottom - 0.5
            : true,
        };
      }),
    );

    expect(codes.map((code) => code.unit)).toContain('landing.pull-request');
    for (const code of codes) {
      const described = JSON.stringify(code);
      // A code is what a workflow text calls: it is never cut, with or without an ellipsis.
      expect(code.overhang, described).toBeLessThanOrEqual(0.5);
      expect(code.scrollWidth, described).toBeLessThanOrEqual(code.clientWidth + 1);
      expect(code.textOverflow, described).not.toBe('ellipsis');
      expect(code.below, described).toBe(true);
    }
  });

  test('keeps each gutter number beside its source row at 1440 and 390 px', async ({ page }) => {
    for (const width of [1440, 390]) {
      await page.setViewportSize({ width, height: width === 390 ? 844 : 900 });
      await page.goto('/designer');
      await page.evaluate(() => localStorage.removeItem('pm_flow_view'));
      await page.reload();
      await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);

      const measured = await page.evaluate(() => {
        const editor = document.querySelector('[data-testid="workflow-text"]');
        const gutter = document.querySelector('[data-testid="designer-gutter"]');
        const lines = Array.from(gutter.querySelectorAll('button.gutter-line'));
        const editorStyle = getComputedStyle(editor);
        const gutterStyle = getComputedStyle(gutter);
        const first = lines[0].getBoundingClientRect();
        const second = lines[1].getBoundingClientRect();
        const textTop =
          editor.getBoundingClientRect().top +
          Number.parseFloat(editorStyle.paddingTop) +
          Number.parseFloat(editorStyle.borderTopWidth);
        const gutterTop =
          gutter.getBoundingClientRect().top + Number.parseFloat(gutterStyle.paddingTop);
        return {
          whiteSpace: editorStyle.whiteSpace,
          overflowX: editorStyle.overflowX,
          editorLineHeight: editorStyle.lineHeight,
          gutterLineHeight: gutterStyle.lineHeight,
          rowStep: second.top - first.top,
          topDelta: Math.abs(first.top - gutterTop) + Math.abs(textTop - gutterTop),
        };
      });
      expect(measured.whiteSpace).toBe('pre');
      expect(measured.overflowX).toBe('auto');
      expect(measured.editorLineHeight).toBe('20px');
      expect(measured.gutterLineHeight).toBe('20px');
      expect(measured.rowStep).toBe(20);
      expect(measured.topDelta).toBeLessThanOrEqual(1.5);
    }
  });

  test('wraps a long dotted id in the rail at 390 px without horizontal overflow', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/designer');
    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);
    const longId = 'state.very.long.dotted.identifier.for.the.phone.width.example';
    const text = [
      '---',
      'name: Long id',
      'description: A unit of the test.',
      'type: subworkflow',
      'icon: workflow.default',
      'entry: start',
      'exit: done',
      'modification_date: 2026-10-14',
      'version: 1.0.0',
      'author: Oliver Wolff',
      '---',
      'workflow landing.pull-request version 3 format 1',
      `state ${longId}`,
      '  done -> done',
      '',
    ].join('\n');
    await page.getByRole('tab', { name: 'Input' }).click();
    await page.getByRole('radio', { name: 'Paste text' }).click();
    await page.getByTestId('designer-paste').fill(text);
    await page.getByTestId('designer-paste-open').click();
    await page.getByRole('tab', { name: 'Text' }).click();
    await page.getByTestId('validate-button').click();
    await page.getByRole('tab', { name: 'Flow' }).click();
    await page.getByTestId('designer-view-switch').getByRole('radio', { name: 'Flow' }).click();

    const rail = page.getByTestId('flow-rail');
    await expect(rail).toBeVisible();
    const overflow = await rail.evaluate((element) => ({
      scrollWidth: element.scrollWidth,
      clientWidth: element.clientWidth,
    }));
    expect(overflow.scrollWidth).toBeLessThanOrEqual(overflow.clientWidth + 1);
    const label = page.getByTestId(`rail-node-${longId}`).locator('.flow-rail__label');
    const labelBox = await label.boundingBox();
    expect(labelBox?.height).toBeGreaterThan(16);
  });

  test('keeps the validation result and Show the composed process above the bottom bar at 390 x 844', async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/designer');
    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);

    await page.getByTestId('validate-button').click();
    await expect(page.getByTestId('validation-valid')).toContainText('the runtime would load it');
    await page.getByTestId('validation-toggle').click();
    const previewButton = page.getByTestId('preview-button');
    await expect(previewButton).toBeVisible();

    const bar = await page.getByTestId('bottom-bar').boundingBox();
    const results = await page.getByTestId('validation-results').boundingBox();
    const button = await previewButton.boundingBox();
    expect(bar).not.toBeNull();
    expect(results).not.toBeNull();
    expect(button).not.toBeNull();
    expect(results.y + results.height).toBeLessThanOrEqual(bar.y + 0.5);
    expect(button.y + button.height).toBeLessThanOrEqual(bar.y + 0.5);

    await previewButton.click();
    await expect(page.getByTestId('composed-preview')).toBeVisible();
    await expect(page.getByTestId('composed-preview')).toContainText('If a plan started now');
  });
});

test.describe('Process Designer: intake, draft, frontmatter, and phone width (UC-PLN-3)', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'designer' },
    });
    expect(res.ok()).toBeTruthy();
    await page.goto('/');
    await startAsAskedBrowser(page);
    await page.goto('/#code=KXQB-MRTN');
    await expect(page.locator('.app-header__machine')).toContainText('Machine:');
    await page.getByRole('link', { name: 'Settings' }).click();
    await expect(page.getByTestId('settings-view')).toBeVisible();
    await page.getByTestId('open-designer-btn').click();
    await expect(page.getByTestId('process-designer')).toBeVisible();
  });

  test('reads an uploaded unit in the browser', async ({ page }) => {
    await page.getByRole('radio', { name: 'Upload a file' }).click();
    await page.getByTestId('designer-file-input').setInputFiles({
      name: 'uploaded.pmwf',
      mimeType: 'text/plain',
      buffer: Buffer.from(
        '---\nname: Uploaded\ndescription: A unit of the test.\ntype: subworkflow\n' +
          'icon: workflow.default\nentry: start\nexit: done\nmodification_date: 2026-10-14\n' +
          'version: 1.0.0\nauthor: Oliver Wolff\n---\n' +
          'workflow uploaded-unit version 1 format 1\nstate start\n  done -> done\n',
      ),
    });

    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow uploaded-unit/);
    await expect(page.getByTestId('designer-unit')).toHaveText('uploaded-unit');
  });

  test('keeps the draft across a reload and says when it is from', async ({ page }) => {
    await page
      .getByTestId('workflow-text')
      .fill(
        '---\nname: Drafted\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow landing.pull-request version 9 format 1\nstate start\n\n\n',
      );
    page.on('dialog', (dialog) => dialog.accept());
    await page.reload();

    await expect(page.getByTestId('process-designer')).toBeVisible();
    await expect(page.getByTestId('workflow-text')).toHaveValue(/name: Drafted/);
    await expect(page.getByTestId('designer-notice')).toContainText('Your draft from');
  });

  test('writes a frontmatter change from the panel into the text', async ({ page }) => {
    await page.getByRole('tab', { name: 'About' }).click();
    await page.getByTestId('frontmatter-name').fill('Renamed');
    await expect(page.getByTestId('workflow-text')).toHaveValue(/name: Renamed/);
    await expect(page.getByTestId('workflow-text')).toHaveValue(
      /modification_date: \d{4}-\d{2}-\d{2}/,
    );
  });

  test('jumps to the line of a validation finding', async ({ page }) => {
    // A `goto` line is refused by the static rules at the line it stands on, so the finding's line
    // is the one the jump must reach — not the end of the text the field was filled with.
    const text = [
      '---',
      'name: Jumped',
      'description: A unit of the test.',
      'type: subworkflow',
      'icon: workflow.default',
      'entry: start',
      'exit: done',
      'modification_date: 2026-10-14',
      'version: 1.0.0',
      'author: Oliver Wolff',
      '---',
      'workflow landing.pull-request version 3 format 1',
      'state start',
      'goto nowhere',
      '  done -> done',
    ].join('\n');
    await page.getByTestId('workflow-text').fill(text);

    const validated = page.waitForResponse(
      (response) => response.url().includes('/api/v1/workflows/validate'),
      { timeout: 15000 },
    );
    await page.getByTestId('validate-button').click();
    const response = await validated;
    expect(response.status()).toBe(200);
    const body = await response.json();
    const expected = body.findings[0].line;
    expect(expected).toBeGreaterThan(1);

    await expect(page.getByTestId('validation-summary')).toContainText('1 finding', {
      timeout: 15000,
    });

    await page.getByTestId('validation-toggle').click();
    await page.getByTestId('finding-0').getByRole('button').click();

    const line = await page.getByTestId('workflow-text').evaluate((element) => {
      const field = element;
      return field.value.slice(0, field.selectionStart).split('\n').length;
    });
    expect(line).toBe(expected);
  });

  test('asks before discarding a changed draft', async ({ page }) => {
    await page.getByTestId('workflow-text').fill('workflow changed version 1 format 1\n');
    await page.getByTestId('unit-menu-epic').click();
    await page.getByTestId('action-unit-read-epic').click();

    const dialog = page.getByRole('dialog');
    await expect(dialog).toContainText('Discard the draft?');
    await dialog.getByRole('button', { name: 'Stay' }).click();
    await expect(page.getByTestId('process-designer')).toBeVisible();
  });

  test('keeps the place dialog closed when it is dismissed with Escape during the comparison', async ({
    page,
  }) => {
    await page.getByTestId('validate-button').click();
    await expect(page.getByTestId('place-button')).toBeEnabled();
    await page.getByTestId('place-button').click();
    const dialog = page.getByTestId('place-dialog');
    await expect(dialog).toBeVisible();

    // Hold the comparison's own validation open, so the dismissal happens while it is in flight.
    let releaseComparison;
    const comparisonHeld = new Promise((resolve) => {
      releaseComparison = resolve;
    });
    await page.route('**/api/v1/workflows/validate', async (route) => {
      await comparisonHeld;
      await route.continue();
    });

    // The first project of the target list: the comparison then validates against that project.
    await dialog.getByRole('radio').nth(1).check();
    const comparisonResponse = page.waitForResponse(
      (response) =>
        response.request().method() === 'POST' &&
        response.url().endsWith('/api/v1/workflows/validate'),
    );
    await page.getByTestId('place-compare').click();
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);

    releaseComparison();
    await comparisonResponse;
    await expect(page.getByTestId('process-designer')).toBeVisible();
    // The answer that arrived after the dismissal must not bring the dialog back.
    await expect(page.getByTestId('place-dialog')).toHaveCount(0);
    await expect(page.getByTestId('designer-diff')).toHaveCount(0);
  });

  test('asks before it removes a unit and removes it only on confirm', async ({ page }) => {
    await page.getByTestId('unit-menu-landing.pull-request').click();
    const remove = page.getByTestId('action-unit-remove-landing.pull-request');
    await expect(remove).toBeVisible();

    await remove.click();
    const dialog = page.getByTestId('confirm-dialog');
    await expect(dialog).toBeVisible();
    await expect(dialog).toContainText('Remove this machine');
    // The pack and the design say what follows: the unit is gone, and what calls it does not validate.
    await expect(dialog).toContainText(
      'This unit is then gone from this machine; a process that calls it does not validate.',
    );

    // Nothing is removed before the confirmation.
    await expect(page.getByTestId('unit-row-landing.pull-request')).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();

    await expect(dialog).toHaveCount(0);
    await expect(page.getByTestId('unit-row-landing.pull-request')).toHaveCount(0);
    // A deletion says that it happened, and no other unit opens by itself.
    await expect(page.getByTestId('designer-notice')).toContainText(
      "Removed: this machine's copy of landing.pull-request.",
    );
    await expect(page.getByTestId('workflow-text')).toHaveValue('');
  });

  test('keeps the page inside the viewport at tablet and desktop widths (VD-V-08)', async ({
    page,
  }) => {
    // The intake shows from 768 px up, and at 768 the shell rail leaves too little room for the
    // segmented control's unwrapped options: the last option's right edge reached 769.28 px on a
    // 768 px window before PLAN-258 (the verification's 16 px is `scrollWidth - clientWidth`, the
    // vertical scrollbar included). The offender's edge is what this case pins.
    for (const width of [768, 1280, 1920]) {
      await page.setViewportSize({ width, height: 900 });
      await expect(page.getByTestId('intake-mode-control')).toBeVisible();

      const measured = await page.evaluate(() => {
        const doc = document.documentElement;
        const options = Array.from(doc.querySelectorAll('.segmented-control__option'));
        return {
          overflow: doc.scrollWidth - doc.clientWidth,
          clientWidth: doc.clientWidth,
          rightEdge: Math.max(...options.map((option) => option.getBoundingClientRect().right)),
        };
      });
      expect(measured.overflow, `horizontal overflow at ${width}px`).toBeLessThanOrEqual(1);
      // The offender the verification named: an option whose right edge sits past the client width.
      expect(measured.rightEdge, `segmented control right edge at ${width}px`).toBeLessThanOrEqual(
        measured.clientWidth + 1,
      );
    }
  });

  test('is read only at phone width with Validate kept', async ({ page }) => {
    await page.setViewportSize({ width: 600, height: 900 });

    await expect(page.getByTestId('designer-phone-note')).toBeVisible();
    await expect(page.getByTestId('workflow-text')).toHaveAttribute('readonly', '');
    await expect(page.getByTestId('validate-button')).toBeVisible();
    await expect(page.getByTestId('place-button')).toHaveCount(0);
  });
});
