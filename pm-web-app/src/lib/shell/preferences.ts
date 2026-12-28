/**
 * The theme this browser chose, shared by every control that offers it.
 *
 * The storage and the document's `data-theme` stay the work of `theme.ts` (PLAN-04, PLAN-211);
 * this store only lets the first call of a browser and its settings read and set the same choice.
 * The chosen locale needs no store here: `currentLocale` and `setLocale` of `i18n` already are the
 * one source.
 */

import { writable, get } from 'svelte/store';
import { applyTheme, readThemeChoice, writeThemeChoice, type ThemeChoice } from '../theme';
import { setSingleKeyShortcutsEnabled } from '../components/shortcuts';

/** Storage key for the browser-local single-key shortcuts setting (WCAG 2.1 SC 2.1.4). */
export const SINGLE_KEY_SHORTCUTS_KEY = 'pm_single_key_shortcuts';

/**
 * @returns whether single-key shortcuts are enabled in this browser (default `true`)
 */
export function readSingleKeyShortcuts(): boolean {
  if (typeof window === 'undefined') {
    return true;
  }
  try {
    return window.localStorage.getItem(SINGLE_KEY_SHORTCUTS_KEY) !== 'false';
  } catch {
    return true;
  }
}

/**
 * Stores the browser-local single-key shortcuts preference.
 *
 * @param enabled whether single-key shortcuts stay enabled
 */
export function writeSingleKeyShortcuts(enabled: boolean): void {
  if (typeof window === 'undefined') {
    return;
  }
  try {
    window.localStorage.setItem(SINGLE_KEY_SHORTCUTS_KEY, String(enabled));
  } catch {
    // Storage refused the write; the preference still applies for this visit.
  }
}

/** The theme this browser chose; `app.html` already applied it before the first paint. */
export const themeChoiceStore = writable<ThemeChoice>(readThemeChoice());

const initialSingleKey = readSingleKeyShortcuts();
setSingleKeyShortcutsEnabled(initialSingleKey);

/** Whether single-key shortcuts are enabled in this browser. */
export const singleKeyShortcutsStore = writable<boolean>(initialSingleKey);

/**
 * Applies a theme the person picked and keeps it for the next visit.
 *
 * @param choice the picked theme
 * @param options `keep` is false where the choice is shown before it is saved (the first call)
 */
export function chooseTheme(choice: ThemeChoice, options: { keep?: boolean } = {}): void {
  themeChoiceStore.set(choice);
  if (options.keep ?? true) writeThemeChoice(choice);
  applyTheme(choice);
}

/**
 * Updates the browser-local single-key shortcuts setting and applies it immediately to the
 * shortcut registry.
 *
 * @param enabled whether single-key shortcuts should fire and display hints
 */
export function chooseSingleKeyShortcuts(enabled: boolean): void {
  singleKeyShortcutsStore.set(enabled);
  writeSingleKeyShortcuts(enabled);
  setSingleKeyShortcutsEnabled(enabled);
}

/**
 * @returns the theme this browser currently chose
 */
export function currentThemeChoice(): ThemeChoice {
  return get(themeChoiceStore);
}
