/**
 * Stylelint configuration (VD-S-08): the token rules of the design system, enforced on every
 * stylesheet and every Svelte <style> block of the app.
 *
 * A Svelte style block is not CSS until it is extracted from the component, so the svelte override
 * below parses those files with `postcss-html`. `src/styles/tokens.css`, the one file that defines
 * the colour literals, is the single ignore; every other file spends its colours through a token,
 * or carries a described per-line disable where the design fixes the literal (the QR card).
 *
 * `reportDescriptionlessDisables` and `reportNeedlessDisables` are on, so the only exception path —
 * a per-line disable carrying its reason — is itself guarded: a disable without a reason is a
 * finding, and so is a disable that no longer suppresses anything.
 */

/** The 26 v1 token names retired by VD-S-08, each as a whole token: the trailing guard makes
 * `--color-primary` match `var(--color-primary)` only, never a name that merely starts with it
 * (today its `-hover`, `-subtle` and `-text` siblings are listed as well, so the guard changes
 * nothing; it keeps a future token that shares the prefix out of the rule). */
const OLD_TOKEN_PATTERNS = [
  /--color-bg-base(?![\w-])/,
  /--color-bg-inset(?![\w-])/,
  /--color-bg-subtle-hover(?![\w-])/,
  /--color-border-subtle(?![\w-])/,
  /--color-text-inverse(?![\w-])/,
  /--color-primary(?![\w-])/,
  /--color-primary-hover(?![\w-])/,
  /--color-primary-subtle(?![\w-])/,
  /--color-primary-text(?![\w-])/,
  /--color-accent(?![\w-])/,
  /--color-accent-hover(?![\w-])/,
  /--color-success-hover(?![\w-])/,
  /--color-success-border(?![\w-])/,
  /--color-success-text(?![\w-])/,
  /--color-warning(?![\w-])/,
  /--color-warning-hover(?![\w-])/,
  /--color-warning-subtle(?![\w-])/,
  /--color-warning-border(?![\w-])/,
  /--color-warning-text(?![\w-])/,
  /--color-danger-hover(?![\w-])/,
  /--color-danger-border(?![\w-])/,
  /--color-danger-text(?![\w-])/,
  /--color-danger-contrast(?![\w-])/,
  /--color-star(?![\w-])/,
  /--shadow-sm(?![\w-])/,
  /--shadow-md(?![\w-])/,
];

/** The state dots, which are graphical objects and never a readable foreground. */
const DOT_TOKEN_PATTERNS = [
  /var\(--color-attention\)/,
  /var\(--color-neutral\)/,
];

/**
 * A literal time in a transition value, except the two zero values a stylesheet legitimately
 * writes: an animated duration is a motion token (`--duration-fast`), so `0.15s` and `150ms` are
 * findings while `0s`, `0ms` and `var(--duration-fast)` are not.
 */
const LITERAL_DURATION_PATTERN = /(?!0m?s\b)\b\d*\.?\d+m?s\b/;

export default {
  ignoreFiles: ['src/styles/tokens.css'],
  reportDescriptionlessDisables: true,
  reportNeedlessDisables: true,
  overrides: [
    {
      files: ['**/*.svelte'],
      customSyntax: 'postcss-html',
    },
  ],
  rules: {
    // No raw hex literal, and no named colour, anywhere but `tokens.css`.
    'color-no-hex': true,
    'color-named': 'never',

    // No colour constructor with a literal: `color-mix()` stays allowed with token arguments,
    // and a literal inside it is caught by the hex, named-colour and constructor rules.
    'function-disallowed-list': [
      'rgb',
      'rgba',
      'hsl',
      'hsla',
      'hwb',
      'lab',
      'lch',
      'oklab',
      'oklch',
      'color',
    ],

    // The same rule reads three uses against every property (custom properties included): a v1
    // token name, a dot token spent as text, and a literal transition time.
    'declaration-property-value-disallowed-list': {
      '/.+/': OLD_TOKEN_PATTERNS,
      color: DOT_TOKEN_PATTERNS,
      transition: [LITERAL_DURATION_PATTERN],
      'transition-duration': [LITERAL_DURATION_PATTERN],
      'transition-delay': [LITERAL_DURATION_PATTERN],
    },
  },
};
