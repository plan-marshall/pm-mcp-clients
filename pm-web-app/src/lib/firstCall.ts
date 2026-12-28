import { keepsLocale } from './i18n';
import { keepsTheme } from './theme';

/** Which of its two own values this browser still has to be asked for. */
export interface FirstCall {
  /** Whether the browser keeps no theme yet. */
  theme: boolean;
  /** Whether the browser keeps no language yet. */
  language: boolean;
}

/** Whether the first call was answered in this visit although the browser did not keep the answer. */
let answeredUnkept = false;

/** @returns the values this browser does not keep, or null when it keeps both */
function missingValues(): FirstCall | null {
  const missing = { theme: !keepsTheme(), language: !keepsLocale() };
  return missing.theme || missing.language ? missing : null;
}

/**
 * What the first call asks of this browser (`entry.adoc`, The First Call): only the value it does
 * not keep, so a browser that lost one of the two is not asked for the other again.
 *
 * @returns the values to ask for, or null when the browser keeps both or was answered in this visit
 */
export function askedAtFirstCall(): FirstCall | null {
  return answeredUnkept ? null : missingValues();
}

/** Notes that the person answered the first call, so a browser that refuses to keep it asks once a visit. */
export function settleFirstCall(): void {
  answeredUnkept = missingValues() !== null;
}
