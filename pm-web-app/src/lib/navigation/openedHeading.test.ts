import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { waitFor } from '@testing-library/svelte';
import { tick } from 'svelte';
import { focusOpenedHeading, holdFocusOverTheView, keepFocusOffThePage } from './openedHeading';
import { openPlanView, pushRoute, runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';

/**
 * Puts a frame with its content landmark in the document.
 *
 * @returns the content landmark
 */
function mountMain(): HTMLElement {
  const main = document.createElement('main');
  main.id = 'main-content';
  document.body.append(main);
  return main;
}

/**
 * Adds an element to a parent.
 *
 * @param parent the element that receives it
 * @param tag the tag to create
 * @param text its text
 * @returns the element
 */
function add<K extends keyof HTMLElementTagNameMap>(
  parent: HTMLElement,
  tag: K,
  text: string,
): HTMLElementTagNameMap[K] {
  const element = document.createElement(tag);
  element.textContent = text;
  parent.append(element);
  return element;
}

describe('the focus after something was opened (WR2-265)', () => {
  let main: HTMLElement;

  beforeEach(() => {
    window.history.replaceState(null, '', '/');
    runtimeStore.set(makeRuntimeState());
    main = mountMain();
  });

  afterEach(() => {
    main.remove();
  });

  it('puts the focus on the heading of what was opened', async () => {
    const heading = add(main, 'h1', 'Fix Relay Transport');

    await focusOpenedHeading();

    expect(document.activeElement).toBe(heading);
    expect(heading).toHaveAttribute('tabindex', '-1');
  });

  it('prefers the heading of the object over the first heading of the page', async () => {
    add(main, 'h1', 'Plans');
    const title = add(main, 'h1', 'Fix Relay Transport');
    title.dataset.testid = 'object-page-title';

    await focusOpenedHeading();

    expect(document.activeElement).toBe(title);
  });

  it('takes the title of the object, not the title of the compact level that stands before it', async () => {
    const plan = add(main, 'h2', 'Plan');
    plan.dataset.testid = 'object-page-title';
    const task = add(main, 'h1', 'TASK-003');
    task.dataset.testid = 'object-page-title';

    await focusOpenedHeading();

    expect(document.activeElement).toBe(task);
  });

  it('waits for a view that reads its object before it shows a heading', async () => {
    const pending = focusOpenedHeading();
    await pending;
    expect(document.activeElement).toBe(document.body);

    const heading = add(main, 'h1', 'Fix Relay Transport');

    await waitFor(() => expect(document.activeElement).toBe(heading));
  });

  it('leaves the focus where the opened view put it itself', async () => {
    add(main, 'h1', 'Start a plan');
    const field = add(main, 'input', '');

    const pending = focusOpenedHeading();
    field.focus();
    await pending;

    expect(document.activeElement).toBe(field);
  });

  it('takes the focus from the row that was clicked, which belongs to the list left behind', async () => {
    const row = add(main, 'a', 'Fix Relay Transport');
    row.href = '/plans/fix-relay';
    row.focus();
    const heading = add(main, 'h1', 'Fix Relay Transport');

    await focusOpenedHeading();

    expect(document.activeElement).toBe(heading);
  });

  it('leaves the focus in a dialog the operator opened before the opening answered', async () => {
    add(main, 'h1', 'Running work');
    const panel = add(document.body, 'div', '');
    panel.setAttribute('role', 'dialog');
    const field = add(panel, 'input', '');
    field.focus();

    await focusOpenedHeading();

    expect(document.activeElement).toBe(field);
    panel.remove();
  });

  it('stops waiting when the operator acts first', async () => {
    await focusOpenedHeading();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab' }));

    add(main, 'h1', 'Fix Relay Transport');
    await Promise.resolve();
    await Promise.resolve();

    expect(document.activeElement).toBe(document.body);
  });

  it('leaves the focus on a control that is still there when it only repairs a lost focus', async () => {
    add(main, 'h1', 'Plan');
    const row = add(main, 'a', 'Other plan');
    row.href = '/plans/other';
    row.focus();

    await focusOpenedHeading({ onlyIfLost: true });
    add(main, 'p', 'A later change of the page');
    await Promise.resolve();
    await Promise.resolve();

    expect(document.activeElement).toBe(row);
  });

  it('takes a lost focus once the control that had it left the page', async () => {
    const first = add(main, 'h1', 'Plan');
    const row = add(main, 'a', 'Other plan');
    row.href = '/plans/other';
    row.focus();

    await focusOpenedHeading({ onlyIfLost: true });
    // The page is replaced a moment later: the row and the old heading go, the new heading comes.
    row.remove();
    first.remove();
    expect(document.activeElement).toBe(document.body);
    const heading = add(main, 'h1', 'Other plan');

    await waitFor(() => expect(document.activeElement).toBe(heading));
  });

  it('gives a focus that fell to the page to the heading of the step, not to one beside it', async () => {
    add(main, 'h1', 'Start');
    add(main, 'h2', 'Chat');
    const step = add(main, 'div', '');
    step.dataset.testid = 'step';
    const heading = add(step, 'h2', 'Sources');

    await keepFocusOffThePage(main, '[data-testid="step"]');

    expect(document.activeElement).toBe(heading);
  });

  it('gives it to the heading of the page where the step has none', async () => {
    const page = add(main, 'h1', 'Start');
    add(main, 'h2', 'Chat').dataset.testid = 'beside';
    add(main, 'div', '').dataset.testid = 'step';

    await keepFocusOffThePage(main, '[data-testid="step"]');

    expect(document.activeElement).toBe(page);
  });

  it('leaves the focus on a control of the page that still has it', async () => {
    add(main, 'h2', 'Sources');
    const act = add(main, 'button', 'Continue');
    act.focus();

    await keepFocusOffThePage(main);

    expect(document.activeElement).toBe(act);
  });

  it('follows a change of depth the app writes: opening a plan from a list', async () => {
    pushRoute('overview');
    const heading = add(main, 'h1', 'Fix Relay Transport');
    heading.dataset.testid = 'object-page-title';

    openPlanView('fix-relay');

    await waitFor(() => expect(document.activeElement).toBe(heading));
  });

  it('leaves the focus alone for a change that replaces the entry: a sibling in the same column', async () => {
    openPlanView('fix-relay');
    const heading = add(main, 'h1', 'Plan');
    await waitFor(() => expect(document.activeElement).toBe(heading));
    const row = add(main, 'a', 'Other plan');
    row.href = '/plans/other';
    row.focus();

    openPlanView('other');
    await tick();
    await tick();
    add(main, 'p', 'A later change of the page');
    await tick();

    expect(document.activeElement).toBe(row);
  });

  it('takes the focus for a change that replaces the entry once the row that had it is gone', async () => {
    // An epic's row opens a plan: the same level, so the entry is replaced, and the row leaves the
    // page with the epic. The focus would fall to the page.
    openPlanView('fix-relay');
    const first = add(main, 'h1', 'Plan');
    await waitFor(() => expect(document.activeElement).toBe(first));
    const row = add(main, 'a', 'Other plan');
    row.href = '/plans/other';
    row.focus();

    openPlanView('other');
    await Promise.resolve();
    // The view reads the plan: the row and the old heading go, the new heading comes later.
    row.remove();
    first.remove();
    expect(document.activeElement).toBe(document.body);
    const heading = add(main, 'h1', 'Other plan');
    heading.dataset.testid = 'object-page-title';

    await waitFor(() => expect(document.activeElement).toBe(heading));
  });
});

describe('the focus while a page covers the open view', () => {
  let main: HTMLElement;
  let row: HTMLButtonElement;

  beforeEach(() => {
    main = mountMain();
    row = add(main, 'button', 'Fix Relay');
    row.focus();
  });

  afterEach(() => {
    main.remove();
  });

  /** @returns the end of a covering page whose heading took over, with the heading it had */
  function cover(title: string): { heading: HTMLElement; end: () => void } {
    const heading = add(document.body, 'h1', title);
    const { destroy } = holdFocusOverTheView(heading);
    return {
      heading,
      end: () => {
        heading.remove();
        destroy();
      },
    };
  }

  it('goes to the heading of the page and back to the control that had it', async () => {
    const page = cover('The runtime is stopped.');
    expect(page.heading).toHaveFocus();

    page.end();
    await tick();

    expect(row).toHaveFocus();
  });

  it('stays in a dialog that is open above the page', async () => {
    const dialog = add(document.body, 'div', '');
    dialog.setAttribute('role', 'dialog');
    const field = add(dialog, 'input', '');
    field.focus();

    const page = cover('The runtime is not reachable.');
    expect(field).toHaveFocus();

    page.end();
    await tick();
    expect(field).toHaveFocus();
    dialog.remove();
  });

  it('takes the focus a dialog leaves behind when it closes above the page', async () => {
    const dialog = add(document.body, 'div', '');
    dialog.setAttribute('role', 'dialog');
    add(dialog, 'input', '').focus();
    const page = cover('The runtime is not reachable.');

    // The dialog returns the focus to the view, which is hidden: it falls to the page.
    dialog.remove();

    await waitFor(() => expect(page.heading).toHaveFocus());
    page.end();
  });

  it('leaves the focus to a dialog that stays open when a control in it is replaced', async () => {
    const dialog = add(document.body, 'div', '');
    dialog.setAttribute('role', 'dialog');
    const send = add(dialog, 'button', 'Send');
    send.focus();
    const page = cover('The runtime is not reachable.');

    // The dialog replaces its control: the focus is lost for a moment, and it is the dialog's.
    send.remove();
    add(dialog, 'button', 'Sending');
    await tick();

    expect(page.heading).not.toHaveFocus();
    dialog.remove();
    page.end();
  });

  it('leaves a focus that is not lost where it is while the page changes', async () => {
    const page = cover('The runtime is not reachable.');
    const retry = add(document.body, 'button', 'Try again');
    retry.focus();

    add(document.body, 'p', 'The runtime was asked again.');
    await tick();

    expect(retry).toHaveFocus();
    retry.remove();
    page.end();
  });

  it('watches the page no longer once it is gone', async () => {
    const heading = add(document.body, 'h1', 'The runtime is stopped.');
    const { destroy } = holdFocusOverTheView(heading);
    row.remove();
    destroy();
    await tick();
    const dialog = add(document.body, 'div', '');
    dialog.setAttribute('role', 'dialog');
    add(dialog, 'input', '').focus();

    dialog.remove();
    // A change the observer would have answered to, had it still watched.
    add(document.body, 'p', 'later').remove();
    await tick();

    expect(heading).not.toHaveFocus();
    heading.remove();
  });

  it.each([
    ['comes before the first one goes', true],
    ['comes in the moment after it', false],
  ])('returns to the control also when a second page %s', async (_order, overlaps) => {
    const first = cover('The runtime is not reachable.');
    if (!overlaps) first.end();
    const second = cover('The runtime is stopped.');
    if (overlaps) first.end();
    await tick();
    expect(second.heading).toHaveFocus();

    second.end();
    await tick();

    expect(row).toHaveFocus();
  });

  it('goes to the heading of the view when the control left it meanwhile', async () => {
    const heading = add(main, 'h1', 'Reports');
    const page = cover('The runtime is stopped.');
    row.remove();

    page.end();

    await waitFor(() => expect(heading).toHaveFocus());
  });
});
