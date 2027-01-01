/**
 * The one writer of the address bar.
 *
 * Every entry the app creates carries the app's mark in `history.state`, so a load without the
 * mark is the app opened from outside it (a typed address, a bookmark, a new tab) and may be
 * filled from the remembered place. `navigation.adoc#url` states which changes push an entry and
 * which replace the current one, and this module is the only place that decides it:
 *
 * - a change of depth (a child opened, Up, a breadcrumb segment) and a change of lens push;
 * - opening an object in place pushes, so the history's back closes it;
 * - a sibling in the same column, a tab, a node, a mode or a scope, and the opening or hiding of
 *   a side column replace;
 * - every selection the app makes on its own (the fallback after a deletion, filling a bare lens,
 *   the next decision) replaces, even when it changes the depth.
 *
 * One write does not change the address: `openedFromOutside` re-applies the mark to the current
 * entry when the framework dropped it on hydration, so a reload of the app's own entry stays the
 * app's own. A pairing code lives in the fragment and is redeemed before the first write; no write
 * of this module ever puts a fragment in the address, so the code never reaches the history.
 */

import { type Address, type ObjectTab, formatAddress, parseAddress } from '../routes';

/** The key of the app's mark inside `history.state`. */
export const APP_MARK = 'pmApp';

/**
 * The key of the entry's position inside `history.state`: the app's entries are numbered in
 * history order, so a step the browser took over a changed form is taken back by the difference of
 * the positions (`writeAddress` is the one writer; every other `replaceState` keeps the position).
 */
export const APP_POSITION = 'pmPosition';

/** How a write changes the history: one new entry, or the current one replaced. */
export type WriteIntent = 'push' | 'replace';

/** The state every entry the app writes carries. */
interface MarkedState {
  path: string;
  [APP_MARK]: true;
  [APP_POSITION]: number;
}

/**
 * Reads the position of a history state.
 *
 * @param state the state read from `history.state`, or another state to test
 * @returns the position, or `null` for an entry the app did not write
 */
export function positionOfState(state: unknown = history.state): number | null {
  if (typeof state !== 'object' || state === null) return null;
  const position = (state as Record<string, unknown>)[APP_POSITION];
  return typeof position === 'number' && Number.isInteger(position) ? position : null;
}

/** The position of the entry at load, before the framework replaced the state on hydration. */
const initialPosition = typeof history !== 'undefined' ? positionOfState(history.state) : null;

/** The position of the entry the app currently shows, or `null` for an entry it did not write. */
let trackedPosition: number | null = initialPosition;

/**
 * Where to continue numbering after entries the app did not write: the last position the app was
 * at before them and how many such entries lie between it and the current one. They keep the
 * difference of the positions equal to the difference of the history indices.
 */
let gapBase: number | null = null;
let gapCount = 0;
let gapState: unknown = null;

/**
 * Notes that the current entry has no position, counting it as part of the gap after the last
 * positioned entry.
 */
function noteUnpositioned(state: unknown): void {
  if (state === gapState && gapState !== null) return;
  if (trackedPosition !== null) {
    gapBase = trackedPosition;
    gapCount = 1;
  } else if (gapBase !== null) {
    gapCount += 1;
  }
  gapState = state;
}

/** Forgets the gap of unnumbered entries: a positioned entry was just shown or written. */
function clearGap(): void {
  gapBase = null;
  gapCount = 0;
  gapState = null;
}

/**
 * @returns the position of the entry the app currently shows, or `null` for one it did not write
 */
export function currentHistoryPosition(): number | null {
  return trackedPosition;
}

/**
 * Records the position of the entry the app now shows, after a browser step it adopted or took
 * back.
 *
 * @param position the position of the entry, or `null` for one the app did not write
 */
export function adoptHistoryPosition(position: number | null): void {
  if (position === null) {
    noteUnpositioned(typeof history !== 'undefined' ? history.state : null);
    trackedPosition = null;
    return;
  }
  trackedPosition = position;
  clearGap();
}

/**
 * Reads the position of the current entry again, for a test that starts another page.
 */
export function resetHistoryPosition(): void {
  trackedPosition = positionOfState(window.history.state);
  clearGap();
}

/**
 * Whether a history state carries the app's mark.
 *
 * Read once at start: a load whose state has none is the app opened from outside, and filling it
 * from the remembered place is allowed. A write during the same load never changes that answer.
 *
 * @param state the state read from `history.state`, or another state to test
 * @returns `true` when the app created the entry
 */
export function carriesAppMark(state: unknown = history.state): boolean {
  return typeof state === 'object' && state !== null && (state as Record<string, unknown>)[APP_MARK] === true;
}

/**
 * Whether this load was opened from outside the app: read once, at start, and remembered.
 *
 * A fresh document load answers from `history.state` before the app writes anything, so a write of
 * this same load (the pairing fragment dropped, the first address written) never changes it. A
 * reload or a history traversal of an entry the app wrote answers `false` from the mark the entry
 * carried at start (`initialMarked`), because SvelteKit replaces `history.state` on client
 * hydration: the answer is fixed for the load, and the mark is re-applied to the current entry so
 * the next reload of it stays the app's own (a reload of an unfilled lens stays unfilled).
 *
 * @returns `true` when the load carried no mark of the app
 */
export function openedFromOutside(): boolean {
  startMark ??= !carriesAppMark();
  if (
    startMark === false &&
    typeof window !== 'undefined' &&
    typeof history !== 'undefined' &&
    !carriesAppMark(history.state)
  ) {
    const current =
      typeof history.state === 'object' && history.state !== null
        ? (history.state as Record<string, unknown>)
        : {};
    const position = positionOfState(history.state) ?? initialPosition;
    window.history.replaceState(
      {
        ...current,
        path: `${window.location.pathname}${window.location.search}`,
        [APP_MARK]: true,
        ...(position !== null ? { [APP_POSITION]: position } : {}),
      },
      '',
    );
    if (position !== null) {
      trackedPosition = position;
      clearGap();
    }
  }
  return startMark ?? false;
}

/**
 * Whether the current document load came from a browser reload or history traversal rather than a
 * fresh document navigation (`navigate`).
 *
 * @returns `true` when the navigation timing entry is `'reload'` or `'back_forward'`
 */
function isReloadOrHistoryTraversal(): boolean {
  if (typeof performance === 'undefined' || typeof performance.getEntriesByType !== 'function') {
    return false;
  }
  const nav = performance.getEntriesByType('navigation')[0] as
    | PerformanceNavigationTiming
    | undefined;
  return nav?.type === 'reload' || nav?.type === 'back_forward';
}

/** The answer of the first `openedFromOutside` of this load. */
const initialMarked =
  typeof history !== 'undefined' &&
  isReloadOrHistoryTraversal() &&
  carriesAppMark(history.state);
let startMark: boolean | null = initialMarked ? false : null;

/**
 * Forgets the answer of `openedFromOutside`, for a test that simulates another load of the app.
 *
 * The answer returns to what the module read at load: a load that began as a reload of the app's
 * own entry (`initialMarked`) keeps answering so, and any other load answers from the mark the
 * entry carries at the next call.
 */
export function resetOpenedFromOutside(): void {
  startMark = initialMarked ? false : null;
}

/**
 * The address of a location, or `null` when its path names none of the app's routes.
 *
 * @param pathname the path of the location
 * @param search the query of the location
 * @returns the address, or `null` for a path the app cannot open
 */
export function addressOf(pathname: string, search = ''): Address | null {
  return parseAddress(`${pathname}${search}`);
}

/**
 * The address the address bar shows.
 *
 * @returns the address, or `null` when the bar names none of the app's routes
 */
export function currentAddress(): Address | null {
  return addressOf(window.location.pathname, window.location.search);
}

/**
 * The level an address names, as the chain of columns orders it.
 *
 * A deeper level pushes when it opens and when it is left through Up; two addresses of one level
 * are siblings, and selecting between them replaces. A plan is the child of its epic
 * (`lens list › project › epic › plan › task`), so it stands one level below it. A plan without an
 * epic has the same address form and reads here as that level too, although it stands in the
 * project's column beside the epics: the address cannot tell the two, so the column that lists them
 * side by side names the replace itself when one of its rows is chosen (`pushRoute`, `how`).
 *
 * @param address the address
 * @returns the depth of its object
 */
export function levelOf(address: Address): number {
  switch (address.route) {
    case null:
      return 0;
    case 'task':
      return 4;
    case 'plan':
      return 3;
    case 'epic':
    case 'project':
    case 'decision':
    case 'report':
    case 'cleanup':
      return 2;
    default:
      return 1;
  }
}

/**
 * The lens an address belongs to: the rail entry it keeps.
 *
 * @param address the address
 * @returns the name of its lens
 */
export function lensOf(address: Address): string {
  switch (address.route) {
    case null:
      return 'waits';
    case 'overview':
    case 'plan':
    case 'epic':
    case 'task':
      return 'running';
    case 'projects':
    case 'project':
      return 'projects';
    case 'decisions':
    case 'decision':
      return 'decisions';
    case 'reports':
    case 'report':
      return 'reports';
    case 'settings':
      return 'settings';
    case 'system':
    case 'cleanup':
      return 'system';
    case 'designer':
      return 'designer';
    case 'start':
      return 'start';
    default:
      return address.route;
  }
}

/**
 * Whether a change between two addresses pushes a history entry or replaces the current one.
 *
 * @param previous the address the app showed, or `null` for its first write
 * @param next the address it is about to show
 * @returns the intent the change carries
 */
export function intentFor(previous: Address | null, next: Address): WriteIntent {
  if (!previous) return 'replace';
  if (lensOf(previous) !== lensOf(next)) return 'push';
  if (levelOf(previous) !== levelOf(next)) return 'push';
  if (next.open && !previous.open) return 'push';
  return 'replace';
}

/**
 * Whether the address bar already shows this address.
 *
 * @param path the address to test
 * @returns `true` when path and query both match
 */
function shows(path: string): boolean {
  return `${window.location.pathname}${window.location.search}${window.location.hash}` === path;
}

/**
 * Whether the bar shows this address with a place inside its view (`/system#disks`). The view reads
 * the place once its content is there, so writing the same address again keeps it. The fragment of
 * a pairing is no place: it carries the code, which never stays in the bar.
 *
 * @param path the address to test
 * @returns `true` when path and query match and the fragment names a place
 */
function showsPlaceWithin(path: string): boolean {
  const { pathname, search, hash } = window.location;
  return hash.length > 1 && !hash.includes('code=') && `${pathname}${search}` === path;
}

/**
 * Follows the position of an entry the app showed without writing it: an unnumbered entry the
 * framework made keeps the gap after the last positioned one.
 *
 * @param present the position of the entry, or `null` for one without
 */
function trackShownPosition(present: number | null): void {
  if (present !== null) {
    trackedPosition = present;
    clearGap();
    return;
  }
  noteUnpositioned(window.history.state);
  trackedPosition = null;
}

/**
 * Numbers the entry a write creates: a push takes the place after the entry it leaves, a replace
 * keeps that entry's position, and entries the app did not write keep their index distance.
 *
 * @param intent whether the write pushes or replaces
 * @param present the position of the current entry, or `null` for one without
 * @returns the position the written entry carries
 */
function positionForWrite(intent: WriteIntent, present: number | null): number {
  if (present !== null) return intent === 'push' ? present + 1 : present;
  if (gapBase !== null) return gapBase + gapCount + (intent === 'push' ? 1 : 0);
  return intent === 'push' ? 1 : 0;
}

/**
 * Writes an address to the address bar, marked as the app's own.
 *
 * @param address the address to show
 * @param intent whether to push a new entry or replace the current one
 * @returns `true` when the bar changed; `false` for an address that has no path
 */
export function writeAddress(address: Address, intent: WriteIntent): boolean {
  const path = formatAddress(address);
  if (!path) return false;
  const present = positionOfState(window.history.state);
  if (shows(path) || (intent === 'replace' && showsPlaceWithin(path))) {
    trackShownPosition(present);
    return false;
  }
  const position = positionForWrite(intent, present);
  const state: MarkedState = { path, [APP_MARK]: true, [APP_POSITION]: position };
  if (intent === 'push') {
    window.history.pushState(state, '', path);
  } else {
    window.history.replaceState(state, '', path);
  }
  trackedPosition = position;
  clearGap();
  return true;
}

/**
 * The ended-work page the current history entry holds, if it holds one.
 *
 * The page of Ended work is not in the address (`navigation.adoc#url`), so it lives in the state of
 * the entry that showed it: Back from an ended plan returns to that entry, and the view reads the
 * page back instead of opening page one again.
 *
 * @returns the page, or `null` when the entry names none
 */
export function readEndedPage(): number | null {
  const state = window.history.state as Record<string, unknown> | null;
  if (!state) return null;
  const page = state.endedPage;
  return typeof page === 'number' && Number.isInteger(page) && page > 0 ? page : null;
}

/**
 * Writes the ended-work page into the current history entry, without a new entry or a new address.
 *
 * @param page the page shown, or `null` to forget it
 */
export function writeEndedPage(page: number | null): void {
  const current = window.history.state;
  const base =
    typeof current === 'object' && current !== null
      ? (current as Record<string, unknown>)
      : {};
  const next: Record<string, unknown> = {
    ...base,
    path: `${window.location.pathname}${window.location.search}`,
    [APP_MARK]: true,
  };
  if (page === null) {
    delete next.endedPage;
  } else {
    next.endedPage = page;
  }
  window.history.replaceState(next, '', window.location.href);
}

/**
 * The address a selection falls back to when its object was deleted while it was shown.
 *
 * The fallback is the parent in the chain — a task to its plan, a plan or an epic to the lens,
 * one decision or report to its list, the project page to the projects — and it replaces the
 * address rather than pushing, so Back never returns to the deleted object.
 *
 * @param address the address whose object went away
 * @returns the parent's address, or `null` when it already names the top of its chain
 */
export function parentOf(address: Address): Address | null {
  switch (address.route) {
    case 'task': {
      if (!address.planId) return null;
      const parent: Address = { route: 'plan', planId: address.planId };
      if (address.mode) parent.mode = address.mode;
      return parent;
    }
    case 'plan':
    case 'epic': {
      const parent: Address = { route: 'overview' };
      if (address.project) parent.project = address.project;
      if (address.mode) parent.mode = address.mode;
      return parent;
    }
    case 'decision':
      return { route: 'decisions' };
    case 'report':
      return { route: 'reports' };
    case 'project':
      return { route: 'projects' };
    default:
      return null;
  }
}

/**
 * The address a tab switch writes: the chosen tab, and the other tab's key dropped.
 *
 * The view keeps the other tab's selection in memory while the object stays open; the address
 * carries only the shown tab, so a reload never opens a key of a tab that is not there.
 *
 * @param address the address of the object
 * @param tab the tab being opened
 * @returns the address of that tab
 */
export function switchTab(address: Address, tab: ObjectTab): Address {
  const next: Address = { ...address, tab };
  delete next.node;
  delete next.file;
  return next;
}
