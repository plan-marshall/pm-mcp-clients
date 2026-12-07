/**
 * The 26 v1 token names retired by VD-S-08 — one catalogue with two consumers, so the two can
 * never disagree about what "an old token name" means:
 *
 * - `styles/tokens.test.ts` walks `src/**\/*.{svelte,css}` with the plain names;
 * - `stylelint.config.js` derives its value patterns from them, one pattern per name.
 */

/** The retired names, verbatim. */
export const DEPRECATED_TOKEN_NAMES = [
  '--color-bg-base',
  '--color-bg-inset',
  '--color-bg-subtle-hover',
  '--color-border-subtle',
  '--color-text-inverse',
  '--color-primary',
  '--color-primary-hover',
  '--color-primary-subtle',
  '--color-primary-text',
  '--color-accent',
  '--color-accent-hover',
  '--color-success-hover',
  '--color-success-border',
  '--color-success-text',
  '--color-warning',
  '--color-warning-hover',
  '--color-warning-subtle',
  '--color-warning-border',
  '--color-warning-text',
  '--color-danger-hover',
  '--color-danger-border',
  '--color-danger-text',
  '--color-danger-contrast',
  '--color-star',
  '--shadow-sm',
  '--shadow-md',
];

/**
 * The stylelint patterns: each name as a whole token. The trailing guard makes `--color-primary`
 * match `var(--color-primary)` only, never a name that merely starts with it.
 */
export const DEPRECATED_TOKEN_PATTERNS = DEPRECATED_TOKEN_NAMES.map(
  // eslint-disable-next-line security/detect-non-literal-regexp -- the retired names are the data
  (name) => new RegExp(String.raw`${name}(?![\w-])`),
);
