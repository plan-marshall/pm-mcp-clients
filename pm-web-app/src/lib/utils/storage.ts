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
