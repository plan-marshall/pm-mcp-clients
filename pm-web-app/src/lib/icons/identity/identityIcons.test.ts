import { describe, it, expect } from 'vitest';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import {
  IDENTITY_GLYPH_IDS,
  identityGlyphUrl,
  isIdentityGlyphId,
} from './identityIcons';

const iconDirectory = __dirname;

/** The 24 glyph names of components-identity.adoc, The Glyph Set, in the spec's order. */
const SPEC_GLYPHS = [
  'feather',
  'wave',
  'mountain',
  'flame',
  'drop',
  'key',
  'compass',
  'anchor',
  'cup',
  'moon',
  'cloud',
  'rocket',
  'bridge',
  'leaf',
  'gem',
  'tree',
  'fish',
  'sprout',
  'bolt',
  'spark',
  'planet',
  'shell',
  'lantern',
  'kite',
];

/** The shapes that already mean something in the app and are left out of the set by name. */
const EXCLUDED_SHAPES = [
  'flag',
  'gear',
  'lock',
  'clock',
  'cube',
  'layers',
  'play',
  'bell',
  'clipboard',
  'star',
];

describe('identity glyph set', () => {
  it('holds exactly the 24 names of the agreed scheme', () => {
    expect(IDENTITY_GLYPH_IDS).toEqual(SPEC_GLYPHS);
    expect(new Set(IDENTITY_GLYPH_IDS).size).toBe(24);
  });

  it('holds no glyph of the excluded shapes by name', () => {
    const excluded = new Set(EXCLUDED_SHAPES);
    expect(IDENTITY_GLYPH_IDS.filter((name) => excluded.has(name))).toEqual([]);
  });

  it('delivers one SVG per name and none beside the set', () => {
    const files = readdirSync(iconDirectory)
      .filter((name) => name.endsWith('.svg'))
      .sort();
    expect(files).toEqual(IDENTITY_GLYPH_IDS.map((name) => `${name}.svg`).sort());

    const assetUrls = import.meta.glob('./*.svg', {
      eager: true,
      query: '?url',
      import: 'default',
    }) as Record<string, string>;
    const urls = IDENTITY_GLYPH_IDS.map((name) => identityGlyphUrl(name));
    expect(new Set(urls).size).toBe(IDENTITY_GLYPH_IDS.length);

    for (const name of IDENTITY_GLYPH_IDS) {
      expect(existsSync(join(iconDirectory, `${name}.svg`)), `${name} is delivered`).toBe(true);
      expect(isIdentityGlyphId(name)).toBe(true);
      expect(identityGlyphUrl(name), `${name} resolves its own asset`).toBe(
        assetUrls[`./${name}.svg`],
      );
    }
    expect(identityGlyphUrl('flag')).toBeNull();
    expect(isIdentityGlyphId('not-a-glyph')).toBe(false);
  });

  it('draws every glyph on the icon contract: 24 grid, 1.5 stroke, currentColor', () => {
    for (const name of IDENTITY_GLYPH_IDS) {
      const file = join(iconDirectory, `${name}.svg`);
      const svg = readFileSync(file, 'utf8');

      expect(svg, file).toMatch(/<svg\s[^>]*viewBox="0 0 24 24"/);
      expect(svg, file).toContain('xmlns="http://www.w3.org/2000/svg"');
      expect(svg, file).toContain('fill="none"');
      expect(svg, file).toContain('stroke="currentColor"');
      expect(svg, file).toContain('stroke-width="1.5"');
      expect(svg, file).toContain('stroke-linecap="round"');
      expect(svg, file).toContain('stroke-linejoin="round"');
      expect((svg.match(/<svg/g) ?? []).length, `${file} has one root`).toBe(1);
      expect(
        (svg.match(/<(?:path|circle|line|polyline|rect|ellipse|polygon)\b/g) ?? []).length,
        `${file} draws a shape`,
      ).toBeGreaterThan(0);

      for (const forbidden of [
        '<text',
        '<script',
        '<image',
        '<use',
        '<foreignObject',
        '<style',
        'href=',
        'style=',
        'data:',
      ]) {
        expect(svg.includes(forbidden), `${file} contains ${forbidden}`).toBe(false);
      }

      const colours = [...svg.matchAll(/(?:fill|stroke)="([^"]+)"/g)].map((match) => match[1]);
      expect(colours.length, `${file} draws something`).toBeGreaterThan(0);
      for (const colour of colours) {
        expect(['none', 'currentColor'], `${file} colour ${colour}`).toContain(colour);
      }
    }
  });
});
