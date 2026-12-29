/**
 * The focus after the app opened something (`navigation.adoc#keys`).
 *
 * A change of depth or of lens replaces what the content area shows, and the control that had the
 * focus is usually gone with it: the focus would fall to the page, and the next Tab would start at
 * the skip link. So after such a change the focus goes to the heading of what was opened — unless
 * the opened view placed it itself (a wizard's first field, the chat's field).
 */

import { tick } from 'svelte';

/** Ends the wait of the last call, so a second opening never focuses the heading of the first. */
let endPendingWait: (() => void) | null = null;

/**
 * Finds the heading of what the content area shows: the object's own title where the view has one,
 * else the first heading of the content. The object's title is an `h1`; a level that stands beside
 * it as a compact column (the plan beside its task) carries the same mark on an `h2` and comes
 * first in the page, so the `h1` is asked for before any title.
 *
 * @returns the heading, or `null` while a view that reads its object shows none yet
 */
function findOpenedHeading(): HTMLElement | null {
  return (
    document.querySelector<HTMLElement>('#project-page-title') ??
    document.querySelector<HTMLElement>('h1[data-testid="object-page-title"]') ??
    document.querySelector<HTMLElement>('[data-testid="object-page-title"]') ??
    document.querySelector<HTMLElement>('[data-testid="decision-detail"] h1') ??
    document.querySelector<HTMLElement>('[data-testid="report-detail"] h1') ??
    document.querySelector<HTMLElement>('[data-testid="plan-error"] .error-state__title') ??
    document.querySelector<HTMLElement>('#main-content h1') ??
    document.querySelector<HTMLElement>('main h1') ??
    document.querySelector<HTMLElement>('h1')
  );
}

/**
 * Focuses a heading, making it focusable by script when it is not.
 *
 * @param heading the heading to focus
 */
function focusHeading(heading: HTMLElement): void {
  if (!heading.hasAttribute('tabindex')) {
    heading.setAttribute('tabindex', '-1');
  }
  heading.focus();
}

/**
 * Whether the opened view placed the focus itself since the opening began.
 *
 * @param before the element that had the focus when the opening began
 * @returns `true` when another control of the page has it now
 */
function placedByTheView(before: Element | null): boolean {
  const active = document.activeElement;
  return active !== null && active !== document.body && active !== before && active.isConnected;
}

/**
 * Whether the operator works in a dialog that is still open: the control that had the focus when
 * the opening began still has it and stands in a dialog. An opening that answers late (a read
 * comes first) must not take the focus out of a panel the operator opened meanwhile.
 *
 * @param before the element that had the focus when the opening began
 * @returns `true` when that control keeps the focus
 */
function heldByADialog(before: Element | null): boolean {
  return (
    before !== null &&
    before === document.activeElement &&
    before.closest('[role="dialog"], dialog[open]') !== null
  );
}

/** @returns whether a dialog stands open in the page, wherever the focus is */
function aDialogStandsOpen(): boolean {
  return document.querySelector('[role="dialog"], dialog[open]') !== null;
}

/**
 * Whether the focus is on nothing: the page body, or a control that left the page.
 *
 * @returns `true` when no control of the page has the focus
 */
function focusIsLost(): boolean {
  const active = document.activeElement;
  return active === null || active === document.body || !active.isConnected;
}

/**
 * Moves the focus to the heading of what was just opened.
 *
 * A view that reads its object shows a skeleton before its heading: the content area is then
 * watched until a heading appears, and the wait ends at the operator's next key or pointer press,
 * so a late heading never takes the focus from what the operator does meanwhile.
 *
 * @param options `always` takes the focus also from a control that received it meanwhile: the find
 *   panel hands its focus back to the control that opened it when it closes, and that control is
 *   not what was opened. `onlyIfLost` is for a change that keeps the level, where the row that was
 *   selected usually stays and keeps the focus: the heading takes it only once the focus is on
 *   nothing, because the control that had it left the page with what the change replaced
 * @returns a promise that settles once the heading has the focus or the wait for it has begun
 */
export async function focusOpenedHeading(
  options: { always?: boolean; onlyIfLost?: boolean } = {},
): Promise<void> {
  endPendingWait?.();
  const before = typeof document === 'undefined' ? null : document.activeElement;
  const keeps = (): boolean => {
    if (options.onlyIfLost === true) {
      return !focusIsLost();
    }
    return options.always !== true && (placedByTheView(before) || heldByADialog(before));
  };

  await tick();
  if (typeof document === 'undefined') {
    return;
  }
  // A change that keeps the level may replace the page a moment later than this call: the wait
  // below then sees the focus fall and the new heading arrive, in either order.
  const held = keeps();
  if (held && options.onlyIfLost !== true) {
    return;
  }
  const immediate = held ? null : findOpenedHeading();
  if (immediate) {
    focusHeading(immediate);
    return;
  }
  waitForOpenedHeading(keeps, options.onlyIfLost === true);
}

/**
 * Watches the content area until the heading of what was opened appears, and ends at the operator's
 * next key or pointer press.
 *
 * @param keeps answers whether the focus stays where it is
 * @param untilLost `true` while a control that still has the focus only postpones the heading
 */
function waitForOpenedHeading(keeps: () => boolean, untilLost: boolean): void {
  if (typeof MutationObserver === 'undefined') {
    return;
  }
  const root = document.querySelector('#main-content') ?? document.querySelector('main') ?? document.body;
  const observer = new MutationObserver(() => {
    if (untilLost && keeps()) {
      // The control still has the focus: nothing to repair yet.
      return;
    }
    const heading = findOpenedHeading();
    if (!heading) {
      return;
    }
    stop();
    if (!keeps()) {
      focusHeading(heading);
    }
  });
  const stop = (): void => {
    observer.disconnect();
    document.removeEventListener('pointerdown', stop, true);
    document.removeEventListener('keydown', stop, true);
    if (endPendingWait === stop) {
      endPendingWait = null;
    }
  };
  endPendingWait = stop;
  observer.observe(root, { childList: true, subtree: true });
  document.addEventListener('pointerdown', stop, true);
  document.addEventListener('keydown', stop, true);
}

/** How many covering pages stand now: one can follow another before the view is back. */
let covers = 0;
/** What had the focus when the first of them came; null while the view is not covered. */
let heldUnderCover: Element | null = null;

/**
 * An action for the heading of a page that covers the open view for a while (a runtime that is
 * stopped or not reachable): the heading takes the focus from the view it hides, and the control
 * that had it gets it back when no such page is left. A dialog lies above the page and stays open:
 * the person who works in it keeps the focus, and the heading takes it when the dialog closes.
 *
 * @param heading the heading of the covering page
 * @returns the end of the action, which gives the focus back
 */
export function holdFocusOverTheView(heading: HTMLElement): { destroy: () => void } {
  covers += 1;
  heldUnderCover ??= document.activeElement;
  if (!heldByADialog(document.activeElement)) {
    focusHeading(heading);
  }
  // A dialog that closes above the page gives the focus back to the view, which is hidden: the
  // focus falls to the page then, and the heading takes it. A focus that is held stays, and so does
  // one a dialog lost that still stands open: it is the dialog's to repair, in front of the page.
  const lostFocus = new MutationObserver(() => {
    if (focusIsLost() && heading.isConnected && !aDialogStandsOpen()) focusHeading(heading);
  });
  lostFocus.observe(document.body, { childList: true, subtree: true });
  return {
    destroy(): void {
      lostFocus.disconnect();
      covers -= 1;
      // The view is shown again in the same change, so the focus waits until it is. Another
      // covering page may have come in that change: the control stays held for it then.
      void tick().then(() => {
        if (covers > 0) return;
        const before = heldUnderCover;
        heldUnderCover = null;
        if (!focusIsLost() || before === null || before === document.body) return;
        if (before instanceof HTMLElement && before.isConnected) {
          before.focus();
        } else {
          void focusOpenedHeading({ onlyIfLost: true });
        }
      });
    },
  };
}

/** Ends a wait for a heading that has not appeared yet: the caller that began it is going away. */
export function cancelOpenedHeadingWait(): void {
  endPendingWait?.();
}

/**
 * Puts the focus on a heading when it fell to the page: a step of a page replaced the act that had
 * it. A control that still has the focus keeps it.
 *
 * @param root the page whose heading takes the focus
 * @param stepSelector the part of the page that holds the step: its heading comes first, so a
 *   heading of something beside the step (a docked conversation) is never taken for it
 * @returns a promise that settles once the focus is placed or left where it is
 */
export async function keepFocusOffThePage(
  root: ParentNode | null,
  stepSelector?: string,
): Promise<void> {
  await tick();
  if (root === null || typeof document === 'undefined') {
    return;
  }
  const active = document.activeElement;
  if (active !== null && active !== document.body && active.isConnected) {
    return;
  }
  const step = stepSelector === undefined ? root : root.querySelector(stepSelector);
  const heading = step?.querySelector<HTMLElement>('h2') ?? root.querySelector<HTMLElement>('h1');
  if (heading) {
    focusHeading(heading);
  }
}
