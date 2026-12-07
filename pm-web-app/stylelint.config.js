/**
 * Stylelint configuration (VD-S-08): the token rules of the design system, enforced on every
 * stylesheet and every Svelte <style> block of the app.
 *
 * A Svelte style block is not CSS until it is extracted from the component, so the svelte override
 * below parses those files with `postcss-html`. `src/styles/tokens.css`, the one file that defines
 * the colour literals, is the single ignore; every other file spends its colours through a token,
 * or carries a described per-line disable where the design fixes the literal (the QR card).
 *
 * `reportDescriptionlessDisables`, `reportNeedlessDisables` and `reportUnscopedDisables` are on,
 * so the only exception path — a disable that names its rule and carries its reason — is itself
 * guarded: a disable without a reason is a finding, so is a disable that no longer suppresses
 * anything, and so is a `stylelint-disable` that names no rule at all (it would switch every rule
 * off for the rest of the file).
 */

import {
  DEPRECATED_TOKEN_PATTERNS,
} from './src/styles/deprecatedTokenNames.js';

/** The 26 v1 token names retired by VD-S-08, derived from the one catalogue the token scan reads. */
const OLD_TOKEN_PATTERNS = DEPRECATED_TOKEN_PATTERNS;

/** The state dots, which are graphical objects and never a readable foreground. A declaration may
 * pad the name or carry a fallback (`var( --color-attention, currentColor )`); both forms are the
 * same use of the dot and are refused. */
const DOT_TOKEN_PATTERNS = [
  /var\(\s*--color-attention(?![\w-])\s*(?:,[^)]*)?\)/,
  /var\(\s*--color-neutral(?![\w-])\s*(?:,[^)]*)?\)/,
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
  reportUnscopedDisables: true,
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
