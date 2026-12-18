/**
 * The browser's local storage, guarded.
 *
 * A browser that blocks site data (Safari's "block all cookies", a sandboxed or opaque frame)
 * answers the `localStorage` getter itself with a `SecurityError`: reading the property throws
 * before any method of the storage is called, so a default parameter or a bare `localStorage.…`
 * expression fails outside every `try` its caller wrote. The shell reads storage through this
 * accessor, so the browser starts without one instead of refusing to start at all.
 *
 * @returns the browser's local storage, or `undefined` when this browser does not hand one out
 */
export function browserStorage(): Storage | undefined {
  try {
    return globalThis.localStorage;
  } catch {
    return undefined;
  }
}

/** The two ways a flow is shown: the drawn rail and its text equivalent, the outline. */
export type FlowView = 'flow' | 'outline';

/** The key the browser remembers the Flow/Outline choice under, beside `pm_rail_collapsed`. */
export const FLOW_VIEW_KEY = 'pm_flow_view';

/**
 * Reads the remembered Flow/Outline choice of this browser.
 *
 * @returns the stored choice, or `null` when nothing (or nothing valid) is stored
 */
export function readFlowView(): FlowView | null {
  let raw: string | null = null;
  try {
    raw = browserStorage()?.getItem(FLOW_VIEW_KEY) ?? null;
  } catch {
    return null;
  }
  return raw === 'flow' || raw === 'outline' ? raw : null;
}

/**
 * Remembers the Flow/Outline choice in this browser.
 *
 * @param view the chosen view
 */
export function writeFlowView(view: FlowView): void {
  try {
    browserStorage()?.setItem(FLOW_VIEW_KEY, view);
  } catch {
    // A browser that refuses storage keeps the choice for this visit only.
  }
}

/**
 * The default view at a width: Flow on the desktop, Outline at the phone width.
 *
 * @param phoneWidth whether the window is at the phone width
 * @returns the default view
 */
export function defaultFlowView(phoneWidth: boolean): FlowView {
  return phoneWidth ? 'outline' : 'flow';
}

/**
 * The view a view opens with: a remembered choice wins over the width default.
 *
 * @param phoneWidth whether the window is at the phone width
 * @returns the initial view
 */
export function initialFlowView(phoneWidth: boolean): FlowView {
  return readFlowView() ?? defaultFlowView(phoneWidth);
}
