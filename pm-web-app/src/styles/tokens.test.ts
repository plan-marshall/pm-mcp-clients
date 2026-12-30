import { describe, it, expect } from 'vitest';
import { LAYER_TOKENS as SHARED_LAYER_TOKENS } from './layers';
import fs from 'fs';
import path from 'path';
import { contrastRatio, deltaE00, hueDistance, toOklch } from '../test/colourMetrics';
import { blockOf, declarations, parseThemes, ruleOf, stylesheetOf, withoutComments } from '../lib/test/stylesheet';
import { styleRulesOf } from '../test/templateStyle';
import { DEPRECATED_TOKEN_NAMES } from './deprecatedTokenNames.js';
import { REMOVED_OUTLINE, TRANSPARENT_OUTLINE } from '../test/fieldContract';

/**
 * The design system v2 contract of `tokens.css` (VD-P-02, VD-P-03, VD-P-04).
 *
 * The file is read as text and asserted declaration by declaration, so a token that is renamed,
 * retyped or dropped fails here instead of quietly falling back in the browser. The colour pairs
 * listed below — every text-on-surface and state-dot-on-surface pair the views render, and the
 * documented exceptions such as ink on a brand fill — are audited for WCAG 2.1 AA in both themes.
 */

const TOKENS_PATH = path.resolve(__dirname, 'tokens.css');

/**
 * Allowlisted local custom properties that are component-scoped and dynamically bound in templates.
 */
const ALLOWLISTED_LOCAL_TOKENS = new Set([
  '--ui-icon-size', // Component-local size bound inline on Icon
  '--ui-icon-url', // Component-local mask-image URL bound inline on Icon
  '--workflow-icon-size', // Component-local size bound inline on WorkflowIcon
  '--workflow-icon-url', // Component-local mask-image URL bound inline on WorkflowIcon
  '--compose-lines', // Component-local line count Compose sets from script on its text area
  '--voice-level', // Component-local loudness VoiceInput binds on its level meter
  '--triage-inset', // Component-local page inset the column engine measures and binds
  '--wizard-inset', // Component-local page inset the wizard measures and binds
  '--side-width', // Component-local width the side column template computes and binds
  '--toggle-size', // Component-local width the tree's toggle hands its leaf spacer
  '--identity-fill', // Component-local identity fill token ProjectMark and EpicMark bind inline
  '--identity-ink', // Component-local letters colour token the identity marks bind inline
  '--identity-back-fill', // Component-local back-tile colour token EpicMark binds inline
  '--identity-size', // Component-local tile size ProjectMark and EpicMark bind inline
  '--identity-glyph-url', // Component-local mask-image URL bound inline by the identity marks
  '--identity-ring', // The ground colour a place hands EpicMark for the ring between its two tiles
  '--designer-line-height', // Component-local line height shared by the gutter, the text and the scroll
  '--diff-numbers', // Component-local count of line-number columns PlanChanges binds on a file's hunks
  '--rail-fade', // Local to NavRail: the height over which the rail fades below its last destination
  '--scroll-mask', // Local to base.css: the opaque part of the mask a marked scroll edge fades from
  '--scroll-fade', // Local to base.css: the width of the fade at a marked scroll edge
  '--scroll-fade-width', // The fade width a scrolling box sets for itself (Tabs), read by base.css
  '--speech-method-indent', // Local to SpeechScreen: where the text of a method's row starts
  '--action-bar-wrap', // Whether ActionBar's acts wrap: a place that keeps them on one line sets it
]);

/**
 * Allowlisted files permitted to contain hard-coded color literals, with justification.
 */
const ALLOWLISTED_COLOR_LITERAL_FILES = new Set([
  path.normalize('lib/components/PairingQr.svelte'), // High-contrast black/white scannable QR modules
]);

/**
 * Allowlisted modals and views that still draw their own z-index layer, each mapped to the part
 * or plan that removes it. It is empty: neither `ProjectExplorerView` (which declares no z-index,
 * its entry stale since PLAN-59) nor `SideColumn` (which draws `var(--layer-menu)`, a token)
 * declares a numeric z-index. Reintroducing an entry means deleting the list-is-empty assertion
 * below as a deliberate act, and the per-entry check then holds the new entry to a real one.
 */
const ALLOWLISTED_Z_INDEX_FILES: Record<string, string> = {};

/** The z-index scan's own pattern: a numeric z-index, signed, across a line break. */
const Z_INDEX_PATTERN = /z-index\s*:\s*([+-]?\d+)\b/gi;

const LAYER_TOKENS: Record<string, number> = {
  '--layer-sticky': 1,
  '--layer-bar': 20,
  '--layer-menu': 30,
  '--layer-toast': 90,
  '--layer-dialog': 100,
};

/** The ten identity hues of components-identity.adoc, Identity Colours. */
const IDENTITY_HUES = [
  'indigo',
  'ocean',
  'lagoon',
  'pine',
  'moss',
  'ochre',
  'rust',
  'brick',
  'plum',
  'slate',
] as const;

/** The six epic tones of every identity hue. */
const IDENTITY_TONES = [1, 2, 3, 4, 5, 6] as const;

/** The identity fills, epic tones and their letter tokens, declared in every theme block. */
const IDENTITY_TOKENS = [
  ...IDENTITY_HUES.map((hue) => `--color-id-${hue}`),
  ...IDENTITY_HUES.flatMap((hue) => IDENTITY_TONES.map((tone) => `--color-id-${hue}-tone-${tone}`)),
  '--color-on-id',
  ...IDENTITY_TONES.map((tone) => `--color-on-id-tone-${tone}`),
];

/** The colour palette of VD-P-02, with the two tuned brand values and the two tokens the proposal does not name documented in `theme-readability.adoc`. */
const COLOUR_TOKENS: Record<string, { dark: string; light: string }> = {
  '--color-bg-app': { dark: '#0E1116', light: '#F7F7F5' },
  '--color-bg-rail': { dark: '#12161D', light: '#EFEFEB' },
  '--color-bg-surface': { dark: '#161B22', light: '#FFFFFF' },
  '--color-bg-raised': { dark: '#1C2230', light: '#FFFFFF' },
  '--color-bg-subtle': { dark: '#1E2433', light: '#F0F0EC' },
  '--color-border': { dark: '#2A3140', light: '#E3E3DE' },
  '--color-border-strong': { dark: '#65718B', light: '#888880' },
  '--color-text-primary': { dark: '#E6EAF2', light: '#16181D' },
  '--color-text-secondary': { dark: '#AEB6C4', light: '#3E4450' },
  '--color-text-muted': { dark: '#8B95A7', light: '#5F6672' },
  '--color-brand': { dark: '#8B7EF9', light: '#5B4BDB' },
  '--color-brand-hover': { dark: '#A093FB', light: '#4A3BC4' },
  '--color-brand-subtle': { dark: '#1E2240', light: '#EEEBFF' },
  '--color-attention': { dark: '#F2A93B', light: '#B86E00' },
  '--color-attention-subtle': { dark: '#2A2112', light: '#FFF4E0' },
  '--color-attention-text': { dark: '#F6C46B', light: '#8A5200' },
  '--color-running': { dark: '#4C9AFF', light: '#1F5FBF' },
  '--color-danger': { dark: '#F25F5C', light: '#C0362F' },
  '--color-danger-subtle': { dark: '#2C1517', light: '#FDECEA' },
  '--color-success': { dark: '#3FB37F', light: '#1E7A4E' },
  '--color-success-subtle': { dark: '#15271D', light: '#E9F6EE' },
  '--color-diff-removed': { dark: '#3D1F24', light: '#FBE3E1' },
  '--color-diff-added': { dark: '#132E22', light: '#DDF2E5' },
  '--color-neutral': { dark: '#8B95A7', light: '#7A808B' },
  '--color-kind-project': { dark: '#ADCD4A', light: '#606700' },
  '--color-kind-epic': { dark: '#EF8BC5', light: '#BB2D8C' },
  '--color-kind-plan': { dark: '#3BCDDC', light: '#007785' },
  /** The ink on a brand-coloured fill; the proposal names the brand fill but not the text on it. */
  '--color-on-brand': { dark: '#0E1116', light: '#FFFFFF' },
  '--color-overlay': { dark: 'rgb(0 0 0 / 0.7)', light: 'rgb(15 23 42 / 0.5)' },
};

/**
 * The brand palette of the mascot (`theme-readability.adoc`, Mascot Palette Tokens): declared once
 * in `:root`, overridden by no theme block, so both themes resolve the same value.
 */
const MASCOT_TOKENS: Record<string, string> = {
  '--color-mascot-fur': '#E17512',
  '--color-mascot-gold': '#F2B630',
  '--color-mascot-hat': '#A0602E',
  '--color-mascot-cream': '#F6DDB0',
  '--color-mascot-outline': '#2A1A10',
};

/** The type scale of VD-P-03, in the px the proposal states; the file declares the rem equivalents. */
const TYPE_SCALE: Record<string, { size: number; line: number }> = {
  '--text-xs': { size: 12, line: 16 },
  '--text-sm': { size: 13, line: 18 },
  '--text-base': { size: 14, line: 20 },
  '--text-md': { size: 16, line: 24 },
  '--text-lg': { size: 18, line: 26 },
  '--text-xl': { size: 22, line: 28 },
  '--text-2xl': { size: 28, line: 34 },
  '--text-3xl': { size: 36, line: 42 },
};

/** The weights of the type scale of VD-P-03. */
const WEIGHT_TOKENS: Record<string, string> = {
  '--weight-regular': '400',
  '--weight-medium': '500',
  '--weight-semibold': '600',
};

/** The spacing scale of VD-P-04: the 4 px scale of today plus 48 px and 64 px. */
const SPACING_TOKENS: Record<string, number> = {
  '--space-1': 4,
  '--space-2': 8,
  '--space-3': 12,
  '--space-4': 16,
  '--space-5': 20,
  '--space-6': 24,
  '--space-8': 32,
  '--space-10': 40,
  '--space-12': 48,
  '--space-16': 64,
};

/** The radius scale of VD-P-04. */
const RADIUS_TOKENS: Record<string, string> = {
  '--radius-sm': '6px',
  '--radius-md': '8px',
  '--radius-lg': '12px',
  '--radius-full': '9999px',
};

/** The elevation steps of VD-P-04, declared per theme. */
const ELEVATION_TOKENS = ['--shadow-1', '--shadow-2', '--shadow-overlay'];

/** The motion tokens of VD-P-04. */
const MOTION_TOKENS: Record<string, string> = {
  '--duration-fast': '120ms',
  '--duration-base': '200ms',
  '--ease-standard': 'cubic-bezier(0.2, 0, 0, 1)',
};

/** The breakpoints of VD-P-04: phone below 768 px, tablet 768–1279 px, desktop from 1280 px. */
const BREAKPOINT_TOKENS: Record<string, string> = {
  '--breakpoint-tablet': '768px',
  '--breakpoint-desktop': '1280px',
};

/** The surfaces text is rendered on. */
const SURFACES = [
  '--color-bg-app',
  '--color-bg-rail',
  '--color-bg-surface',
  '--color-bg-raised',
  '--color-bg-subtle',
];

/**
 * Every text pair the interface renders: the three text roles on every surface, and each accent
 * role on the surfaces it actually appears on.
 */
const TEXT_PAIRS: Array<[string, string]> = [
  ...SURFACES.flatMap((surface) =>
    ['--color-text-primary', '--color-text-secondary', '--color-text-muted'].map(
      (text): [string, string] => [text, surface],
    ),
  ),
  ['--color-brand', '--color-bg-app'],
  ['--color-brand', '--color-bg-rail'],
  ['--color-brand', '--color-bg-surface'],
  ['--color-brand', '--color-bg-raised'],
  ['--color-brand', '--color-brand-subtle'],
  ['--color-brand-hover', '--color-bg-app'],
  ['--color-brand-hover', '--color-bg-rail'],
  ['--color-brand-hover', '--color-bg-surface'],
  ['--color-brand-hover', '--color-bg-raised'],
  ['--color-brand-hover', '--color-bg-subtle'],
  ['--color-text-primary', '--color-brand-subtle'],
  ['--color-text-secondary', '--color-brand-subtle'],
  ['--color-text-primary', '--color-danger-subtle'],
  ['--color-on-brand', '--color-brand'],
  ['--color-on-brand', '--color-brand-hover'],
  ['--color-on-brand', '--color-danger'],
  ['--color-attention-text', '--color-attention-subtle'],
  ['--color-text-primary', '--color-attention-subtle'],
  ['--color-danger', '--color-danger-subtle'],
  ['--color-success', '--color-success-subtle'],
  ['--color-text-primary', '--color-success-subtle'],
  ['--color-text-secondary', '--color-success-subtle'],
  ['--color-text-primary', '--color-diff-added'],
  ['--color-text-primary', '--color-diff-removed'],
  ['--color-text-secondary', '--color-diff-added'],
  ['--color-text-secondary', '--color-diff-removed'],
  ['--color-text-muted', '--color-diff-added'],
  ['--color-text-muted', '--color-diff-removed'],
  ['--color-success', '--color-diff-added'],
  ['--color-danger', '--color-diff-removed'],
  ['--color-attention-text', '--color-bg-surface'],
  ['--color-running', '--color-bg-surface'],
  ['--color-danger', '--color-bg-surface'],
  ['--color-success', '--color-bg-surface'],
  ['--color-kind-epic', '--color-bg-subtle'],
];

/** The state dots and edges, which are graphical objects and owe WCAG's 3:1, not the text ratio. */
const STATE_DOTS = [
  '--color-attention',
  '--color-running',
  '--color-danger',
  '--color-success',
  '--color-neutral',
];

/** The tints of the three tinted kinds (`components-tags.adoc`, The Three Kind Tints). */
const KIND_TINTS = ['--color-kind-project', '--color-kind-epic', '--color-kind-plan'];

/**
 * The colours a kind tint must keep clear of: the state tones, the brand and the mascot's orange and
 * gold. The state tones are `STATE_DOTS` itself, so a state token added there is checked here too.
 */
const TINT_NEIGHBOURS = [
  ...STATE_DOTS,
  '--color-brand',
  '--color-mascot-fur',
  '--color-mascot-gold',
];

/** Every ground a kind icon stands on, the selected row's brand-subtle among them. */
const TINT_GROUNDS = [...SURFACES, '--color-brand-subtle'];

/**
 * The dotted pairs of the state colours on every ground a marked row or chip paints, the selected
 * row's brand-subtle among them.
 */
const DOT_PAIRS: Array<[string, string]> = TINT_GROUNDS.flatMap((ground) =>
  STATE_DOTS.map((dot): [string, string] => [dot, ground]),
);

/**
 * @param rows measurements, each with its raw `value`
 * @param minimum the least value that passes
 * @returns the rows whose raw value is below the minimum, with the value rounded for the report only
 */
function belowMinimum<T extends { value: number }>(rows: readonly T[], minimum: number): T[] {
  return rows
    .filter((row) => row.value < minimum)
    .map((row) => ({ ...row, value: Math.round(row.value * 100) / 100 }));
}

/**
 * @param block a declaration block
 * @returns the names of the custom properties the block declares
 */
function declaredNames(block: string): Set<string> {
  return new Set(Object.keys(declarations(block)));
}

/**
 * @param px a length in CSS pixels, at the 16 px root the design assumes
 * @returns the rem length the stylesheet declares
 */
function rem(px: number): string {
  return `${px / 16}rem`;
}

/**
 * @param palette the theme's declarations, aliases included
 * @returns the palette with every `var(--token)` alias replaced by the token it names
 */
function resolveAliases(palette: Record<string, string>): Record<string, string> {
  const resolved = { ...palette };
  for (let pass = 0; pass < 5; pass += 1) {
    for (const [name, value] of Object.entries(resolved)) {
      const alias = /^var\((--[a-zA-Z0-9_-]+)\)$/.exec(value.trim());
      const target = alias ? resolved[alias[1]] : undefined;
      if (target && !target.startsWith('var(')) {
        resolved[name] = target;
      }
    }
  }
  return resolved;
}

/**
 * @param dir the directory to walk
 * @param extensions the file extensions to collect
 * @returns every file below `dir` with one of the extensions
 */
function walkFiles(dir: string, extensions: string[]): string[] {
  const result: string[] = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      result.push(...walkFiles(fullPath, extensions));
    } else if (extensions.some((ext) => entry.name.endsWith(ext))) {
      result.push(fullPath);
    }
  }
  return result;
}

describe('tokens.css: the design system v2 contract', () => {
  const css = fs.readFileSync(TOKENS_PATH, 'utf8');
  const themes = parseThemes(css);

  describe('VD-P-02 colour tokens', () => {
    it.each(Object.entries(COLOUR_TOKENS))('declares %s in both themes', (token, values) => {
      expect(themes.root[token]?.toLowerCase()).toBe(values.light.toLowerCase());
      expect(themes.light[token]?.toLowerCase()).toBe(values.light.toLowerCase());
      expect(themes.dark[token]?.toLowerCase()).toBe(values.dark.toLowerCase());
      expect(themes.mediaDark[token]?.toLowerCase()).toBe(values.dark.toLowerCase());
    });

    it('keeps the dark palette distinct from the light one for every theme-varying colour', () => {
      const repeated = Object.keys(COLOUR_TOKENS).filter(
        (token) => themes.dark[token]?.toLowerCase() === themes.light[token]?.toLowerCase(),
      );

      expect(repeated, 'a dark colour token repeats its light value').toEqual([]);
    });

    it('repeats every identity token unchanged in :root and the light block, and in the system-dark and dark blocks', () => {
      for (const token of IDENTITY_TOKENS) {
        expect(themes.root[token]?.toLowerCase(), `${token} in :root`).toBe(
          themes.light[token]?.toLowerCase(),
        );
        expect(themes.mediaDark[token]?.toLowerCase(), `${token} in the system-dark block`).toBe(
          themes.dark[token]?.toLowerCase(),
        );
      }
    });

    it('keeps the set of theme-varying tokens identical in light, dark and the system-dark block', () => {
      const themed = new Set([
        ...Object.keys(COLOUR_TOKENS),
        '--focus-ring',
        ...ELEVATION_TOKENS,
        ...IDENTITY_TOKENS,
      ]);
      const isThemedName = (name: string): boolean =>
        name.startsWith('--color-') || name.startsWith('--shadow-') || name === '--focus-ring';
      const stylesheet = withoutComments(css);

      const rootNames = declaredNames(blockOf(stylesheet, ':root'));
      const rootThemed = [...rootNames].filter(isThemedName);
      expect(
        rootThemed.filter((name) => !themed.has(name) && !(name in MASCOT_TOKENS)),
      ).toEqual([]);
      expect([...themed].filter((name) => !rootNames.has(name))).toEqual([]);

      for (const [label, block] of [
        ['light', blockOf(stylesheet, "[data-theme='light']")],
        ['dark', blockOf(stylesheet, "[data-theme='dark']")],
        [
          'media-dark',
          blockOf(blockOf(stylesheet, '@media (prefers-color-scheme: dark)'), ':root'),
        ],
      ] as const) {
        const declared = [...declaredNames(block)];
        expect(declared.filter(isThemedName).sort(), `${label} is missing a palette token`).toEqual(
          [...themed].sort(),
        );
      }
    });

    it('declares the mascot palette tokens in :root only, overridden by no theme block', () => {
      const stylesheet = withoutComments(css);
      for (const [label, block] of [
        ['light', blockOf(stylesheet, "[data-theme='light']")],
        ['dark', blockOf(stylesheet, "[data-theme='dark']")],
        [
          'media-dark',
          blockOf(blockOf(stylesheet, '@media (prefers-color-scheme: dark)'), ':root'),
        ],
      ] as const) {
        const declared = declaredNames(block);
        expect(
          Object.keys(MASCOT_TOKENS).filter((name) => declared.has(name)),
          `${label} overrides a mascot token`,
        ).toEqual([]);
      }
    });
  });

  describe('mascot palette tokens', () => {
    it.each(Object.entries(MASCOT_TOKENS))(
      'resolves %s to the same value in every palette',
      (token, value) => {
        const palettes = {
          light: resolveAliases({ ...themes.root, ...themes.light }),
          dark: resolveAliases({ ...themes.root, ...themes.dark }),
          'media-dark': resolveAliases({ ...themes.root, ...themes.mediaDark }),
        };
        for (const [label, palette] of Object.entries(palettes)) {
          expect(palette[token]?.toLowerCase(), `${token} in the ${label} palette`).toBe(
            value.toLowerCase(),
          );
        }
      },
    );
  });

  describe('VD-P-03 type scale', () => {
    it.each(Object.entries(TYPE_SCALE))('declares the size and line of %s', (token, scale) => {
      const lineToken = token.replace('--text-', '--line-height-');
      expect(themes.root[token]).toBe(rem(scale.size));
      expect(themes.root[lineToken]).toBe(rem(scale.line));
    });

    it.each(Object.entries(WEIGHT_TOKENS))('declares the weight %s', (token, value) => {
      expect(themes.root[token]).toBe(value);
    });

    it('declares a sans stack that starts with the self-hosted Inter face', () => {
      expect(themes.root['--font-sans']).toMatch(/^'Inter'/);
      expect(themes.root['--font-sans']).toContain('sans-serif');
    });

    it('declares the tabular-numeral feature settings', () => {
      expect(themes.root['--font-feature-settings']).toBe("'tnum' 1, 'cv11' 1");
    });
  });

  describe('VD-P-04 spacing, radius, elevation, motion and breakpoints', () => {
    it.each(Object.entries(SPACING_TOKENS))('declares the spacing %s', (token, px) => {
      expect(themes.root[token]).toBe(rem(px));
    });

    it.each(Object.entries(RADIUS_TOKENS))('declares the radius %s', (token, value) => {
      expect(themes.root[token]).toBe(value);
    });

    it.each(ELEVATION_TOKENS)('declares the elevation %s in both themes', (token) => {
      expect(themes.light[token]).toContain('rgb(');
      expect(themes.dark[token]).toContain('rgb(');
      expect(themes.dark[token]).not.toBe(themes.light[token]);
    });

    it.each(Object.entries(MOTION_TOKENS))('declares the motion token %s', (token, value) => {
      expect(themes.root[token]).toBe(value);
    });

    it('turns motion off where the person asked for reduced motion', () => {
      const reduced = blockOf(withoutComments(css), '@media (prefers-reduced-motion: reduce)');
      expect(reduced).toContain('--duration-fast: 0ms');
      expect(reduced).toContain('--duration-base: 0ms');
    });

    it.each(Object.entries(BREAKPOINT_TOKENS))('declares the breakpoint %s', (token, value) => {
      expect(themes.root[token]).toBe(value);
    });
  });

  describe('control tokens (components-fields.adoc, control-tokens)', () => {
    it('declares --control-height and --control-radius in :root', () => {
      expect(themes.root['--control-height']).toBe('34px');
      expect(themes.root['--control-radius']).toBe('var(--radius-md)');
    });

    it('re-declares --control-bg and --control-border in each data-theme block, so a subtree computes them from its own palette', () => {
      const expected = {
        '--control-bg': 'var(--color-bg-surface)',
        '--control-border': 'var(--color-border-strong)',
      };
      for (const [token, value] of Object.entries(expected)) {
        expect(themes.root[token], `${token} in :root`).toBe(value);
        expect(themes.light[token], `${token} in [data-theme='light']`).toBe(value);
        expect(themes.dark[token], `${token} in [data-theme='dark']`).toBe(value);
      }

      const light = resolveAliases({ ...themes.root, ...themes.light });
      const dark = resolveAliases({ ...themes.root, ...themes.dark });
      expect(light['--control-bg']).toBe(themes.light['--color-bg-surface']);
      expect(dark['--control-bg']).toBe(themes.dark['--color-bg-surface']);
      expect(light['--control-border']).toBe(themes.light['--color-border-strong']);
      expect(dark['--control-border']).toBe(themes.dark['--color-border-strong']);
      expect(dark['--control-bg']).not.toBe(light['--control-bg']);
      expect(dark['--control-border']).not.toBe(light['--control-border']);
    });

    it('declares the --state-slot-width token in :root', () => {
      expect(themes.root['--state-slot-width']).toBe('8.5rem');
    });

    it('sets --control-height to 44px on phone (below 768px)', () => {
      const phoneBlock = blockOf(withoutComments(css), '@media (max-width: 767px)');
      expect(phoneBlock).toContain('--control-height: 44px');
    });
  });

  describe('layer tokens', () => {
    it.each(Object.entries(LAYER_TOKENS))(
      'declares the layer token %s with value %i',
      (token, value) => {
        expect(Number(themes.root[token])).toBe(value);
      },
    );

    it('asserts the layer token order: sticky < bar < menu < toast < dialog', () => {
      const sticky = Number(themes.root['--layer-sticky']);
      const bar = Number(themes.root['--layer-bar']);
      const menu = Number(themes.root['--layer-menu']);
      const toast = Number(themes.root['--layer-toast']);
      const dialog = Number(themes.root['--layer-dialog']);

      expect(menu).toBeGreaterThan(bar); // menu above bar
      expect(toast).toBeLessThan(dialog); // toast below dialog
      expect(sticky).toBeLessThan(bar);
      expect(bar).toBeLessThan(menu);
      expect(menu).toBeLessThan(toast);
      expect(toast).toBeLessThan(dialog);
    });

    it('ensures shared LAYER_TOKENS exactly mirrors the layer declarations in tokens.css', () => {
      const declaredInCss = Object.keys(themes.root).filter((k) => k.startsWith('--layer-'));
      const sharedTokens = SHARED_LAYER_TOKENS.map((l) => l.token);
      expect(declaredInCss.sort()).toEqual(sharedTokens.sort());
      for (const entry of SHARED_LAYER_TOKENS) {
        expect(Number(themes.root[entry.token])).toBe(entry.value);
      }
    });
  });

  describe('WCAG 2.1 AA contrast of every pair, in both themes', () => {
    it.each(['light', 'dark'] as const)(
      'keeps every text pair at or above 4.5:1 in the %s theme',
      (theme) => {
        const palette = resolveAliases({
          ...themes.root,
          ...(theme === 'light' ? themes.light : themes.dark),
        });
        const failures = belowMinimum(
          TEXT_PAIRS.map(([foreground, background]) => ({
            foreground,
            background,
            value: contrastRatio(palette[foreground], palette[background]),
          })),
          4.5,
        );

        expect(failures).toEqual([]);
      },
    );

    it.each(['light', 'dark'] as const)(
      'keeps every state dot at or above 3:1 in the %s theme',
      (theme) => {
        const palette = resolveAliases({
          ...themes.root,
          ...(theme === 'light' ? themes.light : themes.dark),
        });
        const failures = belowMinimum(
          DOT_PAIRS.map(([foreground, background]) => ({
            foreground,
            background,
            value: contrastRatio(palette[foreground], palette[background]),
          })),
          3,
        );

        expect(failures).toEqual([]);
      },
    );

    it.each(['light', 'dark', 'media-dark'] as const)(
      'keeps --control-border at or above WCAG 1.4.11 3:1 against --control-bg and control surfaces in the %s palette',
      (label) => {
        const block =
          label === 'light'
            ? themes.light
            : label === 'dark'
              ? themes.dark
              : themes.mediaDark;
        const palette = resolveAliases({ ...themes.root, ...block });
        const grounds = ['--control-bg', '--color-bg-app', '--color-bg-surface', '--color-bg-raised', '--color-bg-subtle'];
        const failures = belowMinimum(
          grounds.map((ground) => ({
            foreground: '--control-border',
            background: ground,
            value: contrastRatio(palette['--control-border'], palette[ground]),
          })),
          3,
        );

        expect(failures).toEqual([]);
      },
    );
  });

  describe('the three kind tints keep clear of every other colour (components-tags.adoc, kind-tints)', () => {
    const palettes = {
      light: resolveAliases({ ...themes.root, ...themes.light }),
      dark: resolveAliases({ ...themes.root, ...themes.dark }),
    };
    const tintPairs = KIND_TINTS.flatMap((tint, index) =>
      KIND_TINTS.slice(index + 1).map((other): [string, string] => [tint, other]),
    );

    it.each(['light', 'dark'] as const)(
      'keeps a ΔE00 of at least 20 to each state, brand and mascot colour in the %s theme',
      (theme) => {
        const palette = palettes[theme];
        const failures = belowMinimum(
          KIND_TINTS.flatMap((tint) =>
            TINT_NEIGHBOURS.map((other) => ({
              tint,
              other,
              value: deltaE00(palette[tint], palette[other]),
            })),
          ),
          20,
        );

        expect(failures).toEqual([]);
      },
    );

    it.each(['light', 'dark'] as const)(
      'keeps an OKLCH hue at least 30° from each of those that has a hue in the %s theme',
      (theme) => {
        const palette = palettes[theme];
        const hued = TINT_NEIGHBOURS.filter((other) => toOklch(palette[other]).c > 0.06);
        const failures = belowMinimum(
          KIND_TINTS.flatMap((tint) =>
            hued.map((other) => ({
              tint,
              other,
              value: hueDistance(toOklch(palette[tint]).h, toOklch(palette[other]).h),
            })),
          ),
          30,
        );

        expect(hued).not.toContain('--color-neutral');
        expect(failures).toEqual([]);
      },
    );

    it.each(['light', 'dark'] as const)(
      'keeps a ΔE00 of at least 30 between the tints in the %s theme',
      (theme) => {
        const palette = palettes[theme];
        const failures = belowMinimum(
          tintPairs.map(([tint, other]) => ({
            tint,
            other,
            value: deltaE00(palette[tint], palette[other]),
          })),
          30,
        );

        expect(failures).toEqual([]);
      },
    );

    it.each(['light', 'dark'] as const)(
      'keeps every tint at or above 3:1 on every ground in the %s theme',
      (theme) => {
        const palette = palettes[theme];
        const failures = belowMinimum(
          KIND_TINTS.flatMap((tint) =>
            TINT_GROUNDS.map((ground) => ({
              tint,
              ground,
              value: contrastRatio(palette[tint], palette[ground]),
            })),
          ),
          3,
        );

        expect(failures).toEqual([]);
      },
    );

    it('declares none of the retired epic tokens in :root or any theme block', () => {
      const retired = ['--color-epic', '--color-epic-subtle', '--color-epic-text'];
      const declaredRetired = Object.entries(themes).flatMap(([block, declared]) =>
        retired.filter((name) => name in declared).map((name) => `${block}: ${name}`),
      );

      expect(declaredRetired).toEqual([]);
    });
  });

  describe('the reason tones (components-tags.adoc, reason-badge)', () => {
    /** The two pairs a `ReasonBadge` draws: amber for every reason, red for the two that stop work. */
    const REASON_TONE_PAIRS: Array<[string, string]> = [
      ['--color-attention-text', '--color-attention-subtle'],
      ['--color-danger', '--color-danger-subtle'],
    ];

    it('draws each tone from the pair audited below', () => {
      const source = fs.readFileSync(
        path.resolve(__dirname, '../lib/components/ReasonBadge.svelte'),
        'utf8',
      );

      expect(source).toContain('background-color: var(--color-attention-subtle)');
      expect(source).toContain('color: var(--color-attention-text)');
      expect(source).toContain('background-color: var(--color-danger-subtle)');
      expect(source).toContain('color: var(--color-danger)');
    });

    it.each(['light', 'dark'] as const)(
      'keeps both pairs at or above 4.5:1 in the %s theme',
      (theme) => {
        const palette = resolveAliases({
          ...themes.root,
          ...(theme === 'light' ? themes.light : themes.dark),
        });
        const failures = belowMinimum(
          REASON_TONE_PAIRS.map(([foreground, background]) => ({
            foreground,
            background,
            value: contrastRatio(palette[foreground], palette[background]),
          })),
          4.5,
        );

        expect(failures).toEqual([]);
      },
    );
  });
});

describe('tokens.css: static scans over the source tree', () => {
  const css = fs.readFileSync(TOKENS_PATH, 'utf8');

  it('ensures every var(--...) referenced in src/**/*.{svelte,css} is defined in tokens.css or allowlisted', () => {
    const allDefinedTokens = new Set<string>();
    const defRegex = /(--[a-zA-Z0-9_-]+)\s*:/g;
    let m;
    while ((m = defRegex.exec(css)) !== null) {
      allDefinedTokens.add(m[1]);
    }

    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']);

    const varRegex = /var\(\s*(--[a-zA-Z0-9_-]+)/g;
    const undefinedUsages: { file: string; token: string }[] = [];

    for (const file of sourceFiles) {
      const content = fs.readFileSync(file, 'utf8');
      while ((m = varRegex.exec(content)) !== null) {
        const token = m[1];
        if (!allDefinedTokens.has(token) && !ALLOWLISTED_LOCAL_TOKENS.has(token)) {
          undefinedUsages.push({
            file: path.relative(srcDir, file),
            token,
          });
        }
      }
    }

    expect(undefinedUsages).toEqual([]);
  });

  it('ensures no hard-coded color literals exist in views or components outside the allowlist', () => {
    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']).filter(
      (f) => !f.endsWith('tokens.css'),
    );

    const hexRegex = /#([0-9a-fA-F]{3,8})\b/g;
    const rgbRegex = /rgba?\([^)]+\)/g;
    const hslRegex = /hsla?\([^)]+\)/g;
    const violations: { file: string; line: number; literal: string; snippet: string }[] = [];

    for (const file of sourceFiles) {
      const relPath = path.normalize(path.relative(srcDir, file));
      if (ALLOWLISTED_COLOR_LITERAL_FILES.has(relPath)) continue;

      const lines = fs.readFileSync(file, 'utf8').split('\n');
      lines.forEach((line, idx) => {
        const trimmed = line.trim();
        if (
          trimmed.startsWith('/*') ||
          trimmed.startsWith('//') ||
          trimmed.startsWith('*') ||
          trimmed.startsWith('<!--')
        ) {
          return;
        }

        let match;
        while ((match = hexRegex.exec(line)) !== null) {
          violations.push({ file: relPath, line: idx + 1, literal: match[0], snippet: trimmed });
        }
        while ((match = rgbRegex.exec(line)) !== null) {
          violations.push({ file: relPath, line: idx + 1, literal: match[0], snippet: trimmed });
        }
        while ((match = hslRegex.exec(line)) !== null) {
          violations.push({ file: relPath, line: idx + 1, literal: match[0], snippet: trimmed });
        }
      });
    }

    expect(violations).toEqual([]);
  });

  it('ensures no mascot colour literal appears in a .svelte or .css file under src/ other than tokens.css', () => {
    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']).filter(
      (f) => path.resolve(f) !== TOKENS_PATH,
    );
    const literals = Object.values(MASCOT_TOKENS).map((value) => value.toLowerCase());
    const violations: { file: string; line: number; literal: string }[] = [];

    for (const file of sourceFiles) {
      const lines = fs.readFileSync(file, 'utf8').toLowerCase().split('\n');
      lines.forEach((line, idx) => {
        for (const literal of literals) {
          if (line.includes(literal)) {
            violations.push({ file: path.relative(srcDir, file), line: idx + 1, literal });
          }
        }
      });
    }

    expect(violations).toEqual([]);
  });

  it('keeps the dead lesson-source modal out of the tree: no import and no mount', () => {
    const srcDir = path.resolve(__dirname, '..');
    const thisTest = path.resolve(__dirname, 'tokens.test.ts');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.ts']).filter(
      (file) => path.resolve(file) !== thisTest,
    );
    const offenders: string[] = [];
    for (const file of sourceFiles) {
      const content = fs.readFileSync(file, 'utf8');
      if (/\bLessonSourceModal\b|\blessonSourceModalStore\b|\blessonSource\b/.test(content)) {
        offenders.push(path.relative(srcDir, file));
      }
    }
    expect(offenders).toEqual([]);
  });

  it('ensures every allowlisted z-index file has a valid reason', () => {
    for (const [file, reason] of Object.entries(ALLOWLISTED_Z_INDEX_FILES)) {
      expect(typeof reason).toBe('string');
      expect(
        reason.trim().length,
        `Allowlisted file ${file} lost its removal reason`,
      ).toBeGreaterThan(0);
    }
  });

  function sanitizeSource(content: string, isCss: boolean): string {
    let result = content
      .replace(/\/\*[\s\S]*?\*\//g, (m) => m.replace(/[^\n]/g, ' '))
      .replace(/<!--[\s\S]*?-->/g, (m) => m.replace(/[^\n]/g, ' '));
    if (!isCss) {
      result = result.replace(/<script[\s\S]*?<\/script>/gi, (scriptBlock) =>
        scriptBlock.replace(/\/\/.*$/gm, (m) => ' '.repeat(m.length)),
      );
    }
    return result;
  }

  it('no longer allowlists the onboarding view for a numeric z-index', () => {
    expect(ALLOWLISTED_Z_INDEX_FILES).not.toHaveProperty(
      path.normalize('lib/views/ProjectOnboardingView.svelte'),
    );
  });

  it('no longer allowlists the modals that moved onto Dialog', () => {
    for (const file of [
      'lib/components/PlanSettingsModal.svelte',
      'lib/components/GitSourceIntakeModal.svelte',
      'lib/components/LessonSourceModal.svelte',
    ]) {
      expect(ALLOWLISTED_Z_INDEX_FILES).not.toHaveProperty(path.normalize(file));
    }
  });

  it('ensures no numeric z-index exists outside the allowlist', () => {
    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']);
    const violations: { file: string; line: number; value: string; snippet: string }[] = [];

    for (const file of sourceFiles) {
      const relPath = path.normalize(path.relative(srcDir, file));
      const isAllowlisted = relPath in ALLOWLISTED_Z_INDEX_FILES;
      const isCss = file.endsWith('.css');

      const content = fs.readFileSync(file, 'utf8');
      const sanitized = sanitizeSource(content, isCss);

      for (const match of sanitized.matchAll(Z_INDEX_PATTERN)) {
        if (!isAllowlisted) {
          const lineNumber = sanitized.slice(0, match.index).split('\n').length;
          const snippetStart = Math.max(0, match.index - 20);
          const snippetEnd = Math.min(sanitized.length, match.index + match[0].length + 20);
          violations.push({
            file: relPath,
            line: lineNumber,
            value: match[1],
            snippet: sanitized.slice(snippetStart, snippetEnd).trim().replace(/\s+/g, ' '),
          });
        }
      }
    }

    expect(violations).toEqual([]);
  });

  it('keeps every allowlisted z-index file on a numeric z-index', () => {
    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']);
    const entries = Object.keys(ALLOWLISTED_Z_INDEX_FILES);
    // This plan took the last two entries out, both stale. The emptiness is asserted so that a
    // reintroduced entry is a deliberate edit that also has to pass the per-entry check below.
    expect(entries.length, 'the allowlist names no file any more').toBe(0);

    for (const file of entries) {
      const target = sourceFiles.find(
        (candidate) => path.normalize(path.relative(srcDir, candidate)) === file,
      );
      expect(target, `allowlisted file ${file} exists`).toBeDefined();
      const sanitized = sanitizeSource(
        fs.readFileSync(target ?? '', 'utf8'),
        (target ?? '').endsWith('.css'),
      );
      const declarations = [...sanitized.matchAll(Z_INDEX_PATTERN)];
      expect(
        declarations.length,
        `allowlisted file ${file} still declares a numeric z-index`,
      ).toBeGreaterThan(0);
    }
  });

  it('removes every v1 token name from tokens.css and from every .svelte and .css file under src/', () => {
    const oldSet = new Set(DEPRECATED_TOKEN_NAMES);
    expect(oldSet.size).toBe(26);

    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']);
    const tokenRegex = /--[a-zA-Z0-9_-]+/g;
    const violations: { file: string; line: number; token: string }[] = [];

    for (const file of sourceFiles) {
      const sanitized = sanitizeSource(fs.readFileSync(file, 'utf8'), file.endsWith('.css'));
      const lines = sanitized.split('\n');
      lines.forEach((line, idx) => {
        let match: RegExpExecArray | null;
        while ((match = tokenRegex.exec(line)) !== null) {
          if (oldSet.has(match[0])) {
            violations.push({
              file: path.relative(srcDir, file).replace(/\\/g, '/'),
              line: idx + 1,
              token: match[0],
            });
          }
        }
      });
    }

    expect(violations).toEqual([]);
  });

  it('forbids dot-only state tokens in color: declarations across src/', () => {
    const textOnSurface = new Set(
      TEXT_PAIRS.filter(([, ground]) => ground === '--color-bg-surface').map(([fg]) => fg),
    );
    const dotOnlyTokens = new Set(STATE_DOTS.filter((dot) => !textOnSurface.has(dot)));
    expect([...dotOnlyTokens].sort()).toEqual(['--color-attention', '--color-neutral']);

    const srcDir = path.resolve(__dirname, '..');
    const sourceFiles = walkFiles(srcDir, ['.svelte', '.css']);
    const colorDeclRegex = /(?:^|[;{\s])color\s*:\s*([^;{}]+)/gi;
    const tokenRegex = /--[a-zA-Z0-9_-]+/g;
    const violations: { file: string; line: number; token: string; declaration: string }[] = [];

    expect(colorDeclRegex.test('background-color: var(--color-attention);')).toBe(false);
    expect(colorDeclRegex.test('border-color: var(--color-attention);')).toBe(false);
    colorDeclRegex.lastIndex = 0;

    for (const file of sourceFiles) {
      const raw = fs.readFileSync(file, 'utf8');
      const isCss = file.endsWith('.css');
      const blocks = isCss
        ? [{ offset: 0, text: raw }]
        : [...raw.matchAll(/<style[^>]*>([\s\S]*?)<\/style>/gi)].map((m) => ({
            offset: raw.slice(0, m.index! + m[0].indexOf('>') + 1).split('\n').length - 1,
            text: m[1],
          }));

      for (const block of blocks) {
        const sanitized = sanitizeSource(block.text, true);
        let match: RegExpExecArray | null;
        while ((match = colorDeclRegex.exec(sanitized)) !== null) {
          const declValue = match[1];
          let tokMatch: RegExpExecArray | null;
          while ((tokMatch = tokenRegex.exec(declValue)) !== null) {
            if (dotOnlyTokens.has(tokMatch[0])) {
              const colorOffset = match[0].toLowerCase().indexOf('color');
              const line =
                block.offset + sanitized.slice(0, match.index + colorOffset).split('\n').length;
              violations.push({
                file: path.relative(srcDir, file).replace(/\\/g, '/'),
                line,
                token: tokMatch[0],
                declaration: match[0].trim(),
              });
            }
          }
        }
      }
    }

    expect(violations).toEqual([]);
  });

  function styleBlocksUnderSrc(): { file: string; css: string }[] {
    const srcDir = path.resolve(__dirname, '..');
    return walkFiles(srcDir, ['.svelte', '.css'])
      .filter((file) => {
        const rel = path.relative(srcDir, file).replace(/\\/g, '/');
        return !rel.startsWith('routes/dev/') && !rel.startsWith('lib/dev/');
      })
      .map((file) => {
        const source = fs.readFileSync(file, 'utf8');
        return {
          file: path.relative(srcDir, file).replace(/\\/g, '/'),
          css: file.endsWith('.svelte')
            ? (/<style[^>]*>([\s\S]*?)<\/style>/i.exec(source)?.[1] ?? '')
            : source,
        };
      })
      .filter((entry) => entry.css.trim().length > 0);
  }

  function focusRingRules(): { file: string; selector: string; body: string }[] {
    return styleBlocksUnderSrc().flatMap(({ file, css }) =>
      styleRulesOf(css)
        .filter((rule) => rule.body.includes('var(--focus-ring)'))
        .map((rule) => ({ file, selector: rule.selector, body: rule.body })),
    );
  }

  it('keeps a transparent outline beside every focus ring and removes none', () => {
    const rules = focusRingRules();

    // The population is derived from the source, and the floor is every ring rule the tree carries
    // today: the spec's 17 (base.css and the 16 component/view rules), the six fields that already
    // set the outline, and the radio option's label ring (the rail's theme choice, PLAN-259). The
    // More sheet's rule left with the phone bar's theme and language controls (PLAN-85), so the floor
    // is one lower. PLAN-252 moved the plan view's change-size link onto `Button`, whose
    // `.btn:focus-visible` ring is the one that now draws it, so that view's own rule left too. A
    // deleted rule cannot shrink the population below it.
    expect(rules.length).toBeGreaterThanOrEqual(23);
    for (const rule of rules) {
      expect(
        rule.body,
        `${rule.file} ${rule.selector} draws the ring and removes the outline`,
      ).not.toMatch(REMOVED_OUTLINE);
      expect(
        rule.body,
        `${rule.file} ${rule.selector} draws the ring without the transparent outline`,
      ).toMatch(TRANSPARENT_OUTLINE);
    }
  });

  it('forbids outline: none/0 and !important declarations in components/ rules', () => {
    expect(REMOVED_OUTLINE.test('outline: none !important;')).toBe(true);
    expect(REMOVED_OUTLINE.test('outline: 0 !important;')).toBe(true);
    expect(
      styleRulesOf('@container (max-width: 30rem) { .foo:focus-visible { outline: none !important; } }'),
    ).toHaveLength(1);

    const componentEntries = styleBlocksUnderSrc().filter((entry) =>
      entry.file.startsWith('lib/components/'),
    );
    expect(componentEntries.length).toBeGreaterThanOrEqual(40);

    const offendingOutlines: { file: string; selector: string; body: string }[] = [];
    const offendingImportant: { file: string; selector: string; body: string }[] = [];

    for (const { file, css } of componentEntries) {
      for (const rule of styleRulesOf(css)) {
        if (REMOVED_OUTLINE.test(rule.body)) {
          offendingOutlines.push({ file, selector: rule.selector, body: rule.body });
        }
        if (/!\s*important\b/i.test(rule.body)) {
          offendingImportant.push({ file, selector: rule.selector, body: rule.body });
        }
      }
    }

    expect(offendingOutlines).toEqual([]);
    expect(offendingImportant).toEqual([]);
  });

  it('rings the button-like controls on keyboard focus only', () => {
    const rules = focusRingRules();
    for (const file of [
      'lib/components/Button.svelte',
      'lib/components/IconButton.svelte',
      'lib/components/Toggle.svelte',
      'lib/components/SegmentedControl.svelte',
    ]) {
      const own = rules.filter((rule) => rule.file === file);
      expect(own.length, `${file} draws its ring`).toBeGreaterThan(0);
      for (const rule of own) {
        expect(rule.selector, `${file} rings on a mouse press`).toContain(':focus-visible');
        // The `:focus-visible` text is dropped first, so a rule that also carries a bare `:focus`
        // is caught rather than read as the keyboard one.
        expect(
          rule.selector.replace(/:focus-visible/g, ''),
          `${file} keeps a :focus rule that draws the ring`,
        ).not.toContain(':focus');
      }
    }
  });

  it('detects numeric z-index declarations on universal selectors and across line breaks', () => {
    const raw = `
      /* comment */
      * { position: relative; z-index: 999; }
      .multiline {
        position: fixed;
        z-index:
          888;
      }
      .signed {
        position: absolute;
        Z-INDEX: +777;
      }
      .css-strings {
        content: "//";
        position: relative;
        z-index: 666;
      }
    `;
    const sanitized = sanitizeSource(raw, true);
    const zIndexRegex = /z-index\s*:\s*([+-]?\d+)\b/gi;
    const matches: string[] = [];
    let match;
    while ((match = zIndexRegex.exec(sanitized)) !== null) {
      matches.push(match[1]);
    }
    expect(matches).toEqual(['999', '888', '+777', '666']);
  });

  /** @param value a class attribute's value @returns each space-separated class name it spells */
  function classTokens(value: string): string[] {
    return value.split(/\s+/).filter((token) => token.length > 0);
  }

  /**
   * @param attrs one tag's attributes
   * @param open the index of the `{` opening a bound attribute value
   * @returns the index just past the `}` that closes it, or the end of the text
   */
  function boundValueEnd(attrs: string, open: number): number {
    let depth = 0;
    let quote: string | null = null;
    for (let index = open; index < attrs.length; index += 1) {
      const char = attrs[index];
      if (quote) {
        if (char === quote && attrs[index - 1] !== '\\') quote = null;
      } else if (char === '"' || char === "'") {
        quote = char;
      } else if (char === '{') {
        depth += 1;
      } else if (char === '}') {
        depth -= 1;
        if (depth === 0) return index + 1;
      }
    }
    return attrs.length;
  }

  /**
   * Reads the class names an attribute list carries: a quoted `class="…"` value whole — a value
   * that holds the other quote keeps it as part of the class it belongs to — and every string
   * literal of a bound `class={…}` expression. A `data-class` attribute is not a class attribute.
   *
   * @param attrs the attributes of one tag, without the tag name
   * @returns the class names, in source order
   */
  function classNamesOf(attrs: string): string[] {
    const names: string[] = [];
    const attribute = /(?:^|[\s/])class\s*=\s*/g;
    let match: RegExpExecArray | null;
    while ((match = attribute.exec(attrs)) !== null) {
      const index = match.index + match[0].length;
      const char = attrs[index];
      if (char === '"' || char === "'") {
        const end = attrs.indexOf(char, index + 1);
        names.push(...classTokens(attrs.slice(index + 1, end < 0 ? attrs.length : end)));
        attribute.lastIndex = end < 0 ? attrs.length : end + 1;
      } else if (char === '{') {
        const end = boundValueEnd(attrs, index);
        const expression = attrs.slice(index + 1, end - 1);
        const literal = /['"]([^'"]*)['"]/g;
        let literalMatch: RegExpExecArray | null;
        while ((literalMatch = literal.exec(expression)) !== null) {
          names.push(...classTokens(literalMatch[1]));
        }
        attribute.lastIndex = end;
      }
    }
    return names;
  }

  function readSvelteControlMetadata(template: string): {
    classes: Set<string>;
    tags: Set<string>;
  } {
    const EXCLUDED_INPUT_TYPES = new Set(['checkbox', 'radio', 'hidden', 'range']);
    const classes = new Set<string>();
    const tags = new Set<string>();
    // The field components render the control themselves, so a class a view hands one of them
    // (`<TextField class="field-input">`) belongs to the scan exactly like a native tag's.
    const tagStart =
      /<(input|select|textarea|TextField|TextArea|SelectField|NumberField|CodeField|SecretField|FilterInput)(?=[\s/>])/gi;
    let m: RegExpExecArray | null;
    while ((m = tagStart.exec(template)) !== null) {
      const tagName = m[1].toLowerCase();
      let idx = m.index + m[0].length;
      let braceDepth = 0;
      let quote: string | null = null;
      while (idx < template.length) {
        const ch = template[idx];
        if (quote) {
          if (ch === quote && template[idx - 1] !== '\\') quote = null;
        } else if (ch === '"' || ch === "'") {
          quote = ch;
        } else if (ch === '{') {
          braceDepth++;
        } else if (ch === '}') {
          braceDepth = Math.max(0, braceDepth - 1);
        } else if (ch === '>' && braceDepth === 0) {
          break;
        }
        idx++;
      }
      const attrs = template.slice(m.index + m[0].length, idx);
      if (tagName === 'input') {
        const typeMatch = /\btype\s*=\s*["']([^"']+)["']/i.exec(attrs);
        if (typeMatch && EXCLUDED_INPUT_TYPES.has(typeMatch[1].toLowerCase())) {
          continue;
        }
      }
      tags.add(tagName);
      for (const cls of classNamesOf(attrs)) {
        classes.add(cls);
      }
      const directiveRegex = /\bclass:([a-zA-Z0-9_-]+)/g;
      let dm: RegExpExecArray | null;
      while ((dm = directiveRegex.exec(attrs)) !== null) {
        classes.add(dm[1]);
      }
    }
    return { classes, tags };
  }

  function selectorTargetsControl(
    selector: string,
    classes: Set<string>,
    tags: Set<string>,
  ): boolean {
    // Explicit exclusions: non-rest state modifiers (disabled, hover, focus, active, pseudo-elements)
    // and validation-error selectors (`--invalid`, `[aria-invalid`) that override border with `--color-danger`.
    const STATE_MARKERS = [
      ':disabled',
      '[disabled',
      '[aria-disabled',
      '--invalid',
      '[aria-invalid',
      ':hover',
      ':focus',
      ':active',
      '::',
    ];
    return selector.split(',').some((rawPart) => {
      const part = rawPart.trim();
      // `:global(.field-input)` names the same class as `.field-input`: the bare controls draw
      // their border from the view's rule, and the scan must still read it (PLAN-259).
      const positivePart = part
        .replace(/:global\(([^)]*)\)/g, '$1')
        .replace(/:not\([^)]*\)/gi, '')
        .trim();
      if (!positivePart || STATE_MARKERS.some((marker) => positivePart.includes(marker))) {
        return false;
      }
      const compound = positivePart.split(/[\s>+~]+/).pop() ?? '';
      const dotParts = compound.split('.');
      const tagPart = dotParts[0].split('[')[0].toLowerCase();
      const clsParts = dotParts.slice(1).map((c) => c.split('[')[0]);
      if (clsParts.some((c) => classes.has(c))) return true;
      return clsParts.length === 0 && tags.has(tagPart);
    });
  }

  function isBorderlessDeclaration(decl: string): boolean {
    const ZERO_WIDTH_RE = /^0(?:\.0+)?(?:[a-z%]+)?$/;
    const colon = decl.indexOf(':');
    const prop = (colon === -1 ? '' : decl.slice(0, colon)).trim().toLowerCase();
    const value = (colon === -1 ? decl : decl.slice(colon + 1)).trim().toLowerCase();
    const tokens = value.split(/\s+/).filter(Boolean);
    if (
      /^border-(?:(?:top|right|bottom|left|inline|block)(?:-(?:start|end))?-)?color$/.test(prop)
    ) {
      return tokens.length > 0 && tokens.every((part) => part === 'transparent');
    }
    return tokens.some(
      (part) => part === 'none' || part === 'transparent' || ZERO_WIDTH_RE.test(part),
    );
  }

  function collectBorderDeclarations(ruleBody: string): string[] {
    const declarations: string[] = [];
    // Every side a border can take, the logical sides included: `border-inline-start` and
    // `border-block-end-color` draw a control's edge as much as `border-bottom` does.
    const borderRegex =
      /(?:^|;)\s*(border(?:-(?:top|right|bottom|left|inline|block)(?:-(?:start|end))?)?(?:-color)?\s*:\s*[^;]+)/gi;
    let bm: RegExpExecArray | null;
    while ((bm = borderRegex.exec(ruleBody)) !== null) {
      declarations.push(bm[1].trim());
    }
    return declarations;
  }

  /**
   * Every stylesheet the bordered-control scan reads, with the class names and the control tags
   * its markup declares. A component of `src/lib` or `src/routes` is read through its markup; a
   * shared stylesheet of `src/styles` draws its control with a raw tag selector and carries no
   * markup of its own. `tokens.css` is excluded: it declares tokens, never a control.
   */
  function borderedControlSources(): {
    file: string;
    css: string;
    classes: Set<string>;
    tags: Set<string>;
  }[] {
    const srcDir = path.resolve(__dirname, '..');
    const components = [
      ...walkFiles(path.join(srcDir, 'lib'), ['.svelte']),
      ...walkFiles(path.join(srcDir, 'routes'), ['.svelte']),
    ].flatMap((file) => {
      const content = fs.readFileSync(file, 'utf8');
      const styleMatch = /<style[^>]*>([\s\S]*?)<\/style>/i.exec(content);
      if (!styleMatch) return [];
      const template = content
        .replace(/<script[\s\S]*?<\/script>/gi, '')
        .replace(/<style[\s\S]*?<\/style>/gi, '');
      const { classes, tags } = readSvelteControlMetadata(template);
      if (tags.size === 0) return [];
      return [
        {
          file: path.relative(srcDir, file).replace(/\\/g, '/'),
          css: styleMatch[1],
          classes,
          tags,
        },
      ];
    });

    const sharedStylesheets = walkFiles(__dirname, ['.css'])
      .filter((file) => path.resolve(file) !== TOKENS_PATH)
      .map((file) => ({
        file: path.relative(srcDir, file).replace(/\\/g, '/'),
        css: fs.readFileSync(file, 'utf8'),
        classes: new Set<string>(),
        tags: new Set(['input', 'select', 'textarea']),
      }));

    return [...components, ...sharedStylesheets];
  }

  it('reads the components, the routes and the shared stylesheets', () => {
    const files = borderedControlSources().map((source) => source.file);

    expect(files.some((file) => file.startsWith('routes/'))).toBe(true);
    expect(files).toContain('styles/base.css');
    expect(files.some((file) => file.endsWith('tokens.css'))).toBe(false);
  });

  it('derives all active bordered inputs and selects from Svelte sources and requires --control-border', () => {
    const STRONG_BORDER_TOKENS = ['var(--control-border)', 'var(--color-border-strong)'];
    const inspected: { file: string; selector: string }[] = [];
    const violations: { file: string; selector: string; declaration: string }[] = [];

    for (const source of borderedControlSources()) {
      for (const rule of styleRulesOf(source.css)) {
        if (!selectorTargetsControl(rule.selector, source.classes, source.tags)) continue;
        for (const decl of collectBorderDeclarations(rule.body)) {
          if (isBorderlessDeclaration(decl)) continue;
          inspected.push({ file: source.file, selector: rule.selector });
          if (!STRONG_BORDER_TOKENS.some((tok) => decl.includes(tok))) {
            violations.push({ file: source.file, selector: rule.selector, declaration: decl });
          }
        }
      }
    }

    // A control whose class the view hands to a field component is read from that component's tag
    // (the scan takes `TextField` and its siblings as controls), so the floor is the full migrated
    // population: the fourteen rules the tree carries, three of them handed to a shared field.
    expect(inspected.length).toBeGreaterThanOrEqual(14);
    expect(violations).toEqual([]);
  });

  it('reads both classes of a bound class attribute and keeps a class that holds the other quote', () => {
    const bound = readSvelteControlMetadata(`<input class={on ? 'field-a' : 'field-b'}>`);
    expect([...bound.classes].sort()).toEqual(['field-a', 'field-b']);

    const mixed = readSvelteControlMetadata(`<input class="x 'y'">`);
    expect([...mixed.classes].sort()).toEqual(["'y'", 'x']);
  });

  it('does not read a class from data-class', () => {
    const metadata = readSvelteControlMetadata(`<input data-class="z">`);

    expect([...metadata.classes]).toEqual([]);
    expect([...metadata.tags]).toEqual(['input']);
  });

  it('collects a logical border side as a declaration', () => {
    expect(
      collectBorderDeclarations('border-inline-start: 1px solid var(--color-border)'),
    ).toEqual(['border-inline-start: 1px solid var(--color-border)']);
  });

  it('declares no CSS rule reader of its own', () => {
    const source = fs.readFileSync(path.resolve(__dirname, 'tokens.test.ts'), 'utf8');

    expect(source).not.toContain(['function', 'collectStyleRules'].join(' '));
  });

  it('flags non-zero decimal widths, partial transparent border-color, negated disabled, and side-specific overrides', () => {
    expect(isBorderlessDeclaration('border: none')).toBe(true);
    expect(isBorderlessDeclaration('border: 0')).toBe(true);
    expect(isBorderlessDeclaration('border: 0px solid var(--color-border)')).toBe(true);
    expect(isBorderlessDeclaration('border-color: transparent')).toBe(true);
    expect(isBorderlessDeclaration('border-color: transparent transparent')).toBe(true);
    expect(isBorderlessDeclaration('border-bottom-color: transparent')).toBe(true);
    expect(isBorderlessDeclaration('border: 0.0625rem solid var(--color-border)')).toBe(false);
    expect(isBorderlessDeclaration('border: 0.5px solid var(--color-border)')).toBe(false);
    expect(isBorderlessDeclaration('border-color: transparent var(--color-border)')).toBe(false);
    expect(isBorderlessDeclaration('border-bottom-color: var(--color-border)')).toBe(false);

    const classes = new Set(['field-input']);
    const tags = new Set(['input']);
    expect(selectorTargetsControl('input:not(:disabled)', classes, tags)).toBe(true);
    expect(selectorTargetsControl('.field-input:not([disabled])', classes, tags)).toBe(true);
    expect(selectorTargetsControl('input:disabled', classes, tags)).toBe(false);
    expect(selectorTargetsControl('input:not(:disabled):hover', classes, tags)).toBe(false);

    expect(
      collectBorderDeclarations(
        'border: 1px solid var(--control-border); border-bottom-color: var(--color-border); border-width: 1px; border-style: solid; border-left: 2px solid var(--color-border)',
      ),
    ).toEqual([
      'border: 1px solid var(--control-border)',
      'border-bottom-color: var(--color-border)',
      'border-left: 2px solid var(--color-border)',
    ]);
  });
});

describe('forced colours: the focus mark survives', () => {
  const component = (relPath: string): string => stylesheetOf(path.resolve(__dirname, '..', relPath));

  it.each([
    ['lib/components/RadioGroup.svelte', '.radio-option__input:focus-visible + .radio-option__label'],
  ])('rings %s’s theme choice on its label, with the transparent outline', (file, selector) => {
    // The radio itself is clipped to a pixel, so the mark is drawn on its visible label; the
    // transparent outline is what a forced-colours user sees in place of the dropped ring.
    const rule = ruleOf(component(file), selector);

    expect(rule).toContain('box-shadow: var(--focus-ring)');
    expect(rule).toMatch(TRANSPARENT_OUTLINE);
  });

  it('draws the designer editor’s focus mark inside the clipped textarea', () => {
    const css = component('lib/views/ProcessDesigner.svelte');

    // The wrapper clips every reach outside the box, so the editor must not remove its outline; its
    // mark is an outline at a negative offset, which forced colours repaint in the system colour.
    expect(ruleOf(css, ':global(.designer__editor)')).not.toMatch(REMOVED_OUTLINE);
    const focus = ruleOf(css, ':global(.designer__editor):focus-visible');
    expect(focus).not.toMatch(REMOVED_OUTLINE);
    expect(focus).toContain('outline:');
    const offset = /outline-offset:\s*(-?\d+(?:\.\d+)?)px/.exec(focus);
    expect(offset, 'the mark is inset or drawn at a negative offset').not.toBeNull();
    expect(Number(offset![1])).toBeLessThan(0);
  });

  it('keeps the icon’s mask in the host’s forced system colour', () => {
    const forced = blockOf(component('lib/components/Icon.svelte'), '@media (forced-colors: active)');

    // The mask paints `currentColor`, which forced colours replace on the background; the opt-out
    // keeps that colour, so an icon-only control draws its glyph.
    expect(ruleOf(forced, '.ui-icon')).toMatch(/forced-color-adjust:\s*none\s*;/);

    const workflowForced = blockOf(
      component('lib/components/WorkflowIcon.svelte'),
      '@media (forced-colors: active)',
    );
    expect(ruleOf(workflowForced, '.workflow-icon')).toMatch(/forced-color-adjust:\s*none\s*;/);
  });
});

// WR2-039: every heading inherited the 20 px line of the body, so a large heading of two lines
// printed one line over the other.
describe('the line of a heading', () => {
  it('grows with the size of the heading and never falls below the line of the body', () => {
    const base = fs.readFileSync(path.resolve(__dirname, 'base.css'), 'utf8');

    expect(ruleOf(withoutComments(base), 'h1,\nh2,\nh3,\nh4,\nh5,\nh6')).toMatch(
      /line-height:\s*max\(var\(--line-height-base\), 1\.25em\);/,
    );
  });
});
