import { test, expect } from '@playwright/test';
import { MOCK_RUNTIME_URL } from './helpers/ports.js';

test.describe('Process Designer Flow (UC-PLN-3)', () => {
  test.beforeEach(async ({ page, request }) => {
    // Switch the mock runtime to the designer scenario
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'designer' },
    });
    expect(res.ok()).toBeTruthy();

    // Clear localStorage and pair with the scenario's code
    await page.goto('/');
    await page.evaluate(() => localStorage.clear());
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
    await expect(page.getByTestId('validation-findings')).toContainText('workflow <name>');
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
        'workflow landing.pull-request version 2 format 1\n' +
          '---\nname: Landing\ntype: subworkflow\nentry start\nexit done\n---\n' +
          'state start\n  done -> done\n',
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

    await expect(page.getByTestId('designer-place-done')).toContainText('Placed:', {
      timeout: 15000,
    });
  });

  test('tests the rail and the outline through the designer at 1440 and 390 px', async ({
    page,
  }) => {
    for (const width of [1440, 390]) {
      await page.setViewportSize({ width, height: 900 });
      await page.goto('/designer');
      await page.evaluate(() => localStorage.removeItem('pm_flow_view'));
      await page.reload();
      await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow landing\.pull-request/);

      await page.getByTestId('validate-button').click();
      const rail = page.getByRole('group', { name: /The flow of / });
      const tree = page.getByRole('tree', { name: 'Structure' });
      if (width >= 768) {
        await expect(rail).toBeVisible();
        await page.getByTestId('rail-select-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
        await page.keyboard.press('Alt+O');
        await expect(rail).toBeVisible();
      } else {
        await expect(tree).toBeVisible();
        await page.getByTestId('outline-state-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(rail).toBeVisible();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
      }

      const focused =
        width >= 768
          ? page.getByTestId('rail-select-landing.open')
          : page.getByTestId('outline-state-landing.open');
      await focused.focus();
      const clipped = await page.evaluate(() => {
        const active = document.activeElement;
        if (!active) return ['no active element'];
        // The ring is drawn on the row of an outline item (its children sit below it), or on the
        // rail's select button itself.
        const ringed = active.matches('.outline-tree__item')
          ? (active.querySelector(':scope > .outline-tree__row') ?? active)
          : active;
        const rect = ringed.getBoundingClientRect();
        const failures = [];
        for (let element = ringed.parentElement; element; element = element.parentElement) {
          const style = getComputedStyle(element);
          const scrolls =
            /(auto|scroll)/.test(style.overflowY) || /(auto|scroll)/.test(style.overflowX);
          if (!scrolls) continue;
          const box = element.getBoundingClientRect();
          if (
            rect.left < box.left - 1 ||
            rect.right > box.right + 1 ||
            rect.top < box.top - 1 ||
            rect.bottom > box.bottom + 1
          ) {
            failures.push(
              `${element.className}: ${JSON.stringify({ rect: { left: rect.left, right: rect.right, top: rect.top, bottom: rect.bottom }, box: { left: box.left, right: box.right, top: box.top, bottom: box.bottom } })}`,
            );
          }
        }
        return failures;
      });
      expect(clipped).toEqual([]);

      if (width >= 768) {
        await page.getByTestId('rail-select-landing.open').focus();
        await page.keyboard.press('Alt+O');
        await expect(tree).toBeVisible();
      }
      const call = page.getByTestId('outline-call-landing.open-git.commit_and_push');
      await call.focus();
      await page.keyboard.press('Enter');
      await expect(page.getByTestId('workflow-text')).toHaveValue(
        /workflow git\.commit_and_push/,
      );
      await expect(page).toHaveURL(/unit=git\.commit_and_push/);
      await expect(page).toHaveURL(/level=machine/);
    }
  });
});

test.describe('Process Designer: intake, draft, frontmatter, and phone width (UC-PLN-3)', () => {
  test.beforeEach(async ({ page, request }) => {
    const res = await request.post(`${MOCK_RUNTIME_URL}/mock/scenario`, {
      data: { scenario: 'designer' },
    });
    expect(res.ok()).toBeTruthy();
    await page.goto('/');
    await page.evaluate(() => localStorage.clear());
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
        'workflow uploaded-unit version 1 format 1\n' +
          '---\nname: Uploaded\ntype: subworkflow\nentry start\nexit done\n---\n' +
          'state start\n  done -> done\n',
      ),
    });

    await expect(page.getByTestId('workflow-text')).toHaveValue(/workflow uploaded-unit/);
    await expect(page.getByTestId('designer-unit')).toHaveText('uploaded-unit');
  });

  test('keeps the draft across a reload and says when it is from', async ({ page }) => {
    await page
      .getByTestId('workflow-text')
      .fill(
        'workflow landing.pull-request version 9 format 1\n---\nname: Drafted\n---\nstate start\n',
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
    await expect(page.getByTestId('workflow-text')).toHaveValue(/modified: \d{4}-\d{2}-\d{2}/);
  });

  test('jumps to the line of a validation finding', async ({ page }) => {
    // A `goto` line is refused by the static rules at the line it stands on, so the finding's line
    // is the one the jump must reach — not the end of the text the field was filled with.
    const text = [
      'workflow landing.pull-request version 3 format 1',
      '---',
      'name: Jumped',
      'type: subworkflow',
      'entry start',
      'exit done',
      '---',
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
    // Hold the comparison's own read open, so the dismissal happens while it is in flight.
    let releaseComparison;
    const comparisonHeld = new Promise((resolve) => {
      releaseComparison = resolve;
    });
    await page.route('**/api/v1/projects/*/workflows', async (route) => {
      await comparisonHeld;
      await route.continue();
    });

    await page.getByTestId('validate-button').click();
    await expect(page.getByTestId('place-button')).toBeEnabled();
    await page.getByTestId('place-button').click();
    const dialog = page.getByTestId('place-dialog');
    await expect(dialog).toBeVisible();

    // The first project of the target list: the comparison then reads that project's units.
    await dialog.getByRole('radio').nth(1).check();
    const comparisonResponse = page.waitForResponse(
      (response) =>
        response.url().includes('/api/v1/projects/') && response.url().endsWith('/workflows'),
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
    // The pack and the design say what takes over: no copy is in force after the machine's removal.
    await expect(dialog).toContainText('No copy is in force afterwards.');

    // Nothing is removed before the confirmation.
    await expect(page.getByTestId('unit-row-landing.pull-request')).toBeVisible();
    await page.getByTestId('confirm-dialog-confirm').click();

    await expect(dialog).toHaveCount(0);
    await expect(page.getByTestId('unit-row-landing.pull-request')).toHaveCount(0);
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
