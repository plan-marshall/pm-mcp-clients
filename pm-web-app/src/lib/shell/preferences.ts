/**
 * The theme this browser chose, shared by every control that offers it.
 *
 * The storage and the document's `data-theme` stay the work of `theme.ts` (PLAN-04, PLAN-211);
 * this store only lets the rail's control and the controls on the entry and settings pages read
 * and set the same choice without threading a prop through every route page. The chosen locale
 * needs no store here: `currentLocale` and `setLocale` of `i18n` already are the one source.
 */

import { writable, get } from 'svelte/store';
import { applyTheme, readThemeChoice, writeThemeChoice, type ThemeChoice } from '../theme';

/** The theme this browser chose; `app.html` already applied it before the first paint. */
export const themeChoiceStore = writable<ThemeChoice>(readThemeChoice());

/**
 * Applies a theme the person picked and keeps it for the next visit.
 *
 * @param choice the picked theme
 */
export function chooseTheme(choice: ThemeChoice): void {
  themeChoiceStore.set(choice);
  writeThemeChoice(choice);
  applyTheme(choice);
}

/**
 * @returns the theme this browser currently chose
 */
export function currentThemeChoice(): ThemeChoice {
  return get(themeChoiceStore);
}
