import { keepsLocale } from './i18n';
import { keepsTheme } from './theme';

/** Which of its two own values this browser still has to be asked for. */
export interface FirstCall {
  /** Whether the browser keeps no theme yet. */
  theme: boolean;
  /** Whether the browser keeps no language yet. */
  language: boolean;
}

/**
 * What the first call asks of this browser (`entry.adoc`, The First Call): only the value it does
 * not keep, so a browser that lost one of the two is not asked for the other again.
 *
 * @returns the values to ask for, or null when the browser keeps both
 */
export function askedAtFirstCall(): FirstCall | null {
  const asked = { theme: !keepsTheme(), language: !keepsLocale() };
  return asked.theme || asked.language ? asked : null;
}
