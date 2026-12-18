import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { contrastRatio, parseHex } from '../test/colourMetrics';
import { parseThemes, type ThemeBlocks } from '../lib/test/stylesheet';

/**
 * The identity colour contract of `tokens.css` (components-identity.adoc, Identity Colours and
 * Epic Tones):
 *
 * - the ten identity fills and their letter colours keep at least 4.71:1 in both themes;
 * - every tone of all ten hues and its letter colour keep at least 5.66:1 in both themes;
 * - every tone hex is the derivation of its lightness, chroma and hue, with the chroma reduced at
 *   fixed lightness and hue until the colour is inside sRGB, within one 8-bit step per channel;
 * - the letter token is white below lightness 0.6 and ink above it.
 */

const TOKENS_PATH = path.resolve(__dirname, 'tokens.css');

/** A hue's OKLCH chroma and hue and its identity-fill hex, per theme, from the spec's table. */
interface HueDefinition {
  light: { c: number; h: number; hex: string };
  dark: { c: number; h: number; hex: string };
}

const HUES: Record<string, HueDefinition> = {
  indigo: {
    light: { c: 0.13, h: 270, hex: '#3F53A3' },
    dark: { c: 0.12, h: 270, hex: '#87A0F0' },
  },
  ocean: {
    light: { c: 0.11, h: 235, hex: '#006C98' },
    dark: { c: 0.11, h: 235, hex: '#57AFE0' },
  },
  lagoon: {
    light: { c: 0.09, h: 195, hex: '#007979' },
    dark: { c: 0.10, h: 195, hex: '#50BFBE' },
  },
  pine: {
    light: { c: 0.10, h: 165, hex: '#117555' },
    dark: { c: 0.11, h: 165, hex: '#58BA93' },
  },
  moss: {
    light: { c: 0.11, h: 135, hex: '#4F7A34' },
    dark: { c: 0.12, h: 135, hex: '#8CBF70' },
  },
  ochre: {
    light: { c: 0.11, h: 85, hex: '#926E10' },
    dark: { c: 0.12, h: 85, hex: '#DBB155' },
  },
  rust: {
    light: { c: 0.14, h: 45, hex: '#A84811' },
    dark: { c: 0.13, h: 45, hex: '#E7885D' },
  },
  brick: {
    light: { c: 0.15, h: 20, hex: '#A12E39' },
    dark: { c: 0.14, h: 20, hex: '#E8777A' },
  },
  plum: {
    light: { c: 0.13, h: 325, hex: '#7B3A7F' },
    dark: { c: 0.13, h: 325, hex: '#C781CB' },
  },
  slate: {
    light: { c: 0.03, h: 250, hex: '#515F6E' },
    dark: { c: 0.03, h: 250, hex: '#97A7B7' },
  },
};

const LIGHT_TONE_LIGHTNESS = [0.38, 0.74, 0.3, 0.68, 0.44, 0.82];
const DARK_TONE_LIGHTNESS = [0.86, 0.48, 0.93, 0.42, 0.8, 0.66];
const WHITE = '#FFFFFF';
const INK = '#0E1116';

/** @param theme the theme and its palette @returns the palette keys for the theme */
function paletteFor(themes: ThemeBlocks, theme: 'light' | 'dark'): Record<string, string> {
  return { ...themes.root, ...(theme === 'light' ? themes.light : themes.dark) };
}

/**
 * @param l OKLCH lightness
 * @param c OKLCH chroma
 * @param h OKLCH hue in degrees
 * @returns the linear sRGB channels
 */
function oklchToLinear(l: number, c: number, h: number): [number, number, number] {
  const radians = (h * Math.PI) / 180;
  const a = c * Math.cos(radians);
  const b = c * Math.sin(radians);
  const lPrime = l + 0.3963377774 * a + 0.2158037573 * b;
  const mPrime = l - 0.1055613458 * a - 0.0638541728 * b;
  const sPrime = l - 0.0894841775 * a - 1.291485548 * b;
  const l3 = lPrime ** 3;
  const m3 = mPrime ** 3;
  const s3 = sPrime ** 3;
  return [
    4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3,
    -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3,
    -0.0041960863 * l3 - 0.7034186147 * m3 + 1.707614701 * s3,
  ];
}

/** @param value a linear sRGB channel @returns the gamma-encoded channel */
function linearToSrgb(value: number): number {
  return value <= 0.0031308 ? 12.92 * value : 1.055 * value ** (1 / 2.4) - 0.055;
}

/** @param rgb linear sRGB channels @returns whether every channel lies inside sRGB */
function inGamut(rgb: [number, number, number]): boolean {
  const epsilon = 1e-7;
  return rgb.every((channel) => channel >= -epsilon && channel <= 1 + epsilon);
}

/**
 * The derivation rule of components-identity.adoc: fixed lightness, chroma and hue, the chroma
 * reduced by bisection until inside sRGB, then the standard OKLab matrices and 8-bit rounding.
 *
 * @param l OKLCH lightness
 * @param c OKLCH chroma
 * @param h OKLCH hue in degrees
 * @returns the derived `#rrggbb` hex literal
 */
function deriveTone(l: number, c: number, h: number): string {
  let rgb = oklchToLinear(l, c, h);
  if (!inGamut(rgb)) {
    let low = 0;
    let high = c;
    for (let step = 0; step < 60; step += 1) {
      const middle = (low + high) / 2;
      if (inGamut(oklchToLinear(l, middle, h))) {
        low = middle;
      } else {
        high = middle;
      }
    }
    rgb = oklchToLinear(l, low, h);
  }
  return `#${rgb
    .map((channel) =>
      Math.round(Math.max(0, Math.min(1, linearToSrgb(channel))) * 255)
        .toString(16)
        .padStart(2, '0'),
    )
    .join('')
    .toUpperCase()}`;
}

/** @param palette the palette @param foreground the foreground token @param background the background token @returns the contrast ratio */
function contrast(palette: Record<string, string>, foreground: string, background: string): number {
  return contrastRatio(palette[foreground], palette[background]);
}

/** @param ratio a contrast ratio @returns the figure at the two decimals the spec states */
function figure(ratio: number): number {
  return Math.round(ratio * 100) / 100;
}

/** @param palette the palette @returns every fill whose letter contrast falls below 4.71:1 */
function fillFailures(palette: Record<string, string>): string[] {
  return Object.keys(HUES).filter(
    (hue) => figure(contrast(palette, '--color-on-id', `--color-id-${hue}`)) < 4.71,
  );
}

/** @param palette the palette @returns every tone whose letter contrast falls below 5.66:1 */
function toneFailures(palette: Record<string, string>): string[] {
  const failures: string[] = [];
  for (const hue of Object.keys(HUES)) {
    for (let tone = 1; tone <= 6; tone += 1) {
      const ratio = contrast(
        palette,
        `--color-on-id-tone-${tone}`,
        `--color-id-${hue}-tone-${tone}`,
      );
      if (figure(ratio) < 5.66) {
        failures.push(`${hue}-tone-${tone}`);
      }
    }
  }
  return failures;
}

describe('identity colour tokens', () => {
  const css = fs.readFileSync(TOKENS_PATH, 'utf8');
  const themes = parseThemes(css);

  it.each(['light', 'dark'] as const)(
    'declares every identity fill literal of the spec table in the %s theme',
    (theme) => {
      const palette = paletteFor(themes, theme);
      for (const [hue, definition] of Object.entries(HUES)) {
        expect(palette[`--color-id-${hue}`]?.toLowerCase()).toBe(
          definition[theme].hex.toLowerCase(),
        );
      }
    },
  );

  it.each(['light', 'dark'] as const)(
    'keeps the letters on each of the ten identity fills at 4.71:1 or above in the %s theme',
    (theme) => {
      expect(fillFailures(paletteFor(themes, theme))).toEqual([]);
    },
  );

  it.each(['light', 'dark'] as const)(
    'keeps the letters on every tone of all ten hues at 5.66:1 or above in the %s theme',
    (theme) => {
      expect(toneFailures(paletteFor(themes, theme))).toEqual([]);
    },
  );

  it('fails a fill token changed below its contrast figure', () => {
    const broken = { ...paletteFor(themes, 'light'), '--color-id-ochre': '#FFFF00' };
    expect(fillFailures(broken)).toEqual(['ochre']);
  });

  it('fails a tone token changed below its contrast figure', () => {
    // Dark tone 2 carries white letters; a white fill makes the pair fail.
    const broken = { ...paletteFor(themes, 'dark'), '--color-id-plum-tone-2': '#FFFFFF' };
    expect(toneFailures(broken)).toEqual(['plum-tone-2']);
  });

  it.each(['light', 'dark'] as const)(
    'derives every tone hex from the lightness, chroma and hue of the %s theme within one 8-bit step',
    (theme) => {
      const palette = paletteFor(themes, theme);
      const lightnesses = theme === 'light' ? LIGHT_TONE_LIGHTNESS : DARK_TONE_LIGHTNESS;
      const mismatches: string[] = [];
      for (const [hue, definition] of Object.entries(HUES)) {
        const { c, h } = definition[theme];
        for (let tone = 1; tone <= 6; tone += 1) {
          const derived = parseHex(deriveTone(lightnesses[tone - 1], c, h));
          const literal = parseHex(palette[`--color-id-${hue}-tone-${tone}`]);
          const steps = [
            Math.abs(Math.round(derived.r * 255) - Math.round(literal.r * 255)),
            Math.abs(Math.round(derived.g * 255) - Math.round(literal.g * 255)),
            Math.abs(Math.round(derived.b * 255) - Math.round(literal.b * 255)),
          ];
          if (steps.some((step) => step > 1)) {
            mismatches.push(`${hue}-tone-${tone}: ${steps.join('/')}`);
          }
        }
      }
      expect(mismatches).toEqual([]);
    },
  );

  it.each(['light', 'dark'] as const)(
    'gives each tone the white or ink letter token its lightness requires in the %s theme',
    (theme) => {
      const palette = paletteFor(themes, theme);
      const lightnesses = theme === 'light' ? LIGHT_TONE_LIGHTNESS : DARK_TONE_LIGHTNESS;
      expect(palette['--color-on-id']?.toLowerCase()).toBe(
        (theme === 'light' ? WHITE : INK).toLowerCase(),
      );
      lightnesses.forEach((lightness, index) => {
        const expected = lightness < 0.6 ? WHITE : INK;
        expect(palette[`--color-on-id-tone-${index + 1}`]?.toLowerCase()).toBe(
          expected.toLowerCase(),
        );
      });
    },
  );
});
