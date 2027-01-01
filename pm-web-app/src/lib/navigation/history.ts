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
 * Two writes do not change the address: `openedFromOutside` re-applies the mark to the current
 * entry when the framework dropped it on hydration, so a reload of the app's own entry stays the
 * app's own, and an entry the app shows without having written it gets its position
 * (`takeCurrentEntry`). A pairing code lives in the fragment and is redeemed before the first write; no write
 * of this module ever puts a fragment in the address, so the code never reaches the history.
 */

import { type Address, type ObjectTab, formatAddress, parseAddress } from '../routes';

/** The key of the app's mark inside `history.state`. */
export const APP_MARK = 'pmApp';

/**
 * The key of the entry's position inside `history.state`: every entry the app shows is numbered in
 * history order, whoever made it (the app, the page load, the framework), so a step the browser
 * took over a changed form is taken back by the difference of the positions. An entry the app never
 * showed has none. A position is no mark: an entry the app only numbered is still one that was
 * opened from outside.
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
 * @returns the position, or `null` for an entry the app never showed
 */
export function positionOfState(state: unknown = history.state): number | null {
  if (typeof state !== 'object' || state === null) return null;
  const value = (state as Record<string, unknown>)[APP_POSITION];
  return typeof value === 'number' && Number.isInteger(value) ? value : null;
}

/** One address write held while a guarded browser step stands. */
interface DeferredAddressWrite {
  address: Address;
  intent: WriteIntent;
  owner: number | null;
}

/** Whether an address write is held because a guarded browser step stands, answering while it does. */
let addressWriteHeld: () => boolean = () => false;

/** Address writes held while a guarded browser step stands, in the order they were made. */
let deferredWrites: DeferredAddressWrite[] = [];

/** Whether held writes are being applied for the entry they belong to. */
let applyingDeferred = false;

/**
 * Lets the guard tell the writer when a browser step is held, so no background write can overwrite
 * the entry the browser transiently shows or the position tracking of the entry the step left.
 *
 * @param held answers whether a guarded browser step is in flight
 */
export function setAddressWriteGuard(held: () => boolean): void {
  addressWriteHeld = held;
}

/**
 * Applies the writes held while a guarded browser step stood, when the entry they belong to is
 * shown again. Writes of another entry are dropped, so a background change of the entry left
 * never lands on the entry a step led to.
 *
 * @param shownPosition the position of the entry now shown
 */
export function applyDeferredAddressWrite(shownPosition: number | null): void {
  const held = deferredWrites;
  deferredWrites = [];
  if (held.length === 0) return;
  applyingDeferred = true;
  try {
    for (const write of held) {
      if (write.owner === shownPosition) writeAddress(write.address, write.intent);
    }
  } finally {
    applyingDeferred = false;
  }
}

/** Drops the writes held for a browser step that ended without showing their entry. */
export function discardDeferredAddressWrite(): void {
  deferredWrites = [];
}

/**
 * The position of the entry the load opened on, read before the framework replaces the state on
 * hydration; `null` for an entry no earlier load numbered.
 */
let loadPosition: number | null =
  typeof history !== 'undefined' ? positionOfState(history.state) : null;

/** Whether the app has taken an entry over since the load: until then the current one is the load's. */
let entryTaken = false;

/** The position of the entry the app currently shows, or `null` before it has taken one over. */
let trackedPosition: number | null = loadPosition;

/**
 * The position of the current entry. An entry without one is the one the load opened on, or one
 * the framework or the browser made behind the entry the app showed last.
 *
 * @returns the position the entry carries, or the one it takes
 */
function positionOfCurrent(): number {
  const carried = positionOfState(window.history.state);
  if (carried !== null) return carried;
  return entryTaken && trackedPosition !== null ? trackedPosition + 1 : (loadPosition ?? 0);
}

/**
 * Notes the entry the app shows from now on.
 *
 * @param position the position of the entry
 */
function track(position: number): void {
  trackedPosition = position;
  entryTaken = true;
}

/** Takes the current entry over as the one the app shows: it gets its position, and no mark. */
function takeCurrentEntry(): void {
  const position = positionOfCurrent();
  const state: unknown = window.history.state;
  if (positionOfState(state) === null) {
    const kept = typeof state === 'object' && state !== null ? state : {};
    window.history.replaceState(
      { ...kept, [APP_POSITION]: position },
      '',
      window.location.href,
    );
  }
  track(position);
}

/**
 * Writes the app's mark and the entry's position into the current entry, without a new entry.
 *
 * @param url the address the entry keeps or takes; a fragment that must go is left out of it
 * @param base the members the entry keeps beside them
 */
export function markCurrentEntry(
  url: string,
  base: Record<string, unknown> = { ...(window.history.state as object | null) },
): void {
  const position = positionOfCurrent();
  const state: MarkedState & Record<string, unknown> = {
    ...base,
    path: `${window.location.pathname}${window.location.search}`,
    [APP_MARK]: true,
    [APP_POSITION]: position,
  };
  window.history.replaceState(state, '', url);
  track(position);
}

/**
 * @returns the position of the entry the app currently shows, or `null` before it has shown one
 */
export function currentHistoryPosition(): number | null {
  return trackedPosition;
}

/**
 * Records the entry the app now shows, after a browser step it adopted.
 *
 * @param position the position of the entry, or `null` for one the app never showed, which takes
 *   its own now
 */
export function adoptHistoryPosition(position: number | null): void {
  if (position === null) takeCurrentEntry();
  else track(position);
}

/**
 * Reads the position of the current entry again, for a test that starts another page.
 */
export function resetHistoryPosition(): void {
  loadPosition = positionOfState(window.history.state);
  trackedPosition = loadPosition;
  entryTaken = false;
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
    markCurrentEntry(window.location.href);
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
 * Writes an address to the address bar, marked as the app's own.
 *
 * @param address the address to show
 * @param intent whether to push a new entry or replace the current one
 * @returns `true` when the bar changed; `false` for an address that has no path
 */
export function writeAddress(address: Address, intent: WriteIntent): boolean {
  if (!applyingDeferred && addressWriteHeld()) {
    deferredWrites.push({ address, intent, owner: trackedPosition });
    return false;
  }
  const path = formatAddress(address);
  if (!path) return false;
  if (shows(path) || (intent === 'replace' && showsPlaceWithin(path))) {
    takeCurrentEntry();
    return false;
  }
  // An entry a push leaves behind is one the app showed: a step back to it is asked about too.
  if (intent === 'push') takeCurrentEntry();
  const present = positionOfCurrent();
  const position = intent === 'push' ? present + 1 : present;
  const state: MarkedState = { path, [APP_MARK]: true, [APP_POSITION]: position };
  if (intent === 'push') {
    window.history.pushState(state, '', path);
  } else {
    window.history.replaceState(state, '', path);
  }
  track(position);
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
  const next: Record<string, unknown> = { ...base };
  if (page === null) {
    delete next.endedPage;
  } else {
    next.endedPage = page;
  }
  markCurrentEntry(window.location.href, next);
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
