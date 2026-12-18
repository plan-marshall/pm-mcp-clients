/**
 * The delivered identity glyphs and the names that resolve to them.
 *
 * The visual contract is `doc/design/web-app/components-identity.adoc` (The Glyph Set): 24
 * original line drawings on the workflow icon contract — a 24 × 24 grid, a 1.5 px stroke,
 * `currentColor`, no text, no fill beyond a dot — under `identity/`, named by the glyph name. A
 * glyph is a choice, never a proposal; the letters stay the mark's name.
 */

import anchorUrl from './anchor.svg?url';
import boltUrl from './bolt.svg?url';
import bridgeUrl from './bridge.svg?url';
import cloudUrl from './cloud.svg?url';
import compassUrl from './compass.svg?url';
import cupUrl from './cup.svg?url';
import dropUrl from './drop.svg?url';
import featherUrl from './feather.svg?url';
import fishUrl from './fish.svg?url';
import flameUrl from './flame.svg?url';
import gemUrl from './gem.svg?url';
import keyUrl from './key.svg?url';
import kiteUrl from './kite.svg?url';
import lanternUrl from './lantern.svg?url';
import leafUrl from './leaf.svg?url';
import moonUrl from './moon.svg?url';
import mountainUrl from './mountain.svg?url';
import planetUrl from './planet.svg?url';
import rocketUrl from './rocket.svg?url';
import shellUrl from './shell.svg?url';
import sparkUrl from './spark.svg?url';
import sproutUrl from './sprout.svg?url';
import treeUrl from './tree.svg?url';
import waveUrl from './wave.svg?url';

/** Every delivered identity glyph name, in the agreed scheme's order. */
export const IDENTITY_GLYPH_IDS = Object.freeze([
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
] as const);

/** One delivered identity glyph name. */
export type IdentityGlyph = (typeof IDENTITY_GLYPH_IDS)[number];

/** The delivered asset URL of every glyph. */
const GLYPH_URLS: Readonly<Record<IdentityGlyph, string>> = Object.freeze({
  feather: featherUrl,
  wave: waveUrl,
  mountain: mountainUrl,
  flame: flameUrl,
  drop: dropUrl,
  key: keyUrl,
  compass: compassUrl,
  anchor: anchorUrl,
  cup: cupUrl,
  moon: moonUrl,
  cloud: cloudUrl,
  rocket: rocketUrl,
  bridge: bridgeUrl,
  leaf: leafUrl,
  gem: gemUrl,
  tree: treeUrl,
  fish: fishUrl,
  sprout: sproutUrl,
  bolt: boltUrl,
  spark: sparkUrl,
  planet: planetUrl,
  shell: shellUrl,
  lantern: lanternUrl,
  kite: kiteUrl,
});

/** @param name a candidate glyph name @returns whether the set delivers it */
export function isIdentityGlyphId(name: string): name is IdentityGlyph {
  return (IDENTITY_GLYPH_IDS as readonly string[]).includes(name);
}

/**
 * Resolves a glyph name to its delivered asset.
 *
 * @param name the glyph name
 * @returns the asset URL, or `null` for a name the set does not deliver
 */
export function identityGlyphUrl(name: string | null | undefined): string | null {
  const key = (name ?? '').trim();
  return isIdentityGlyphId(key) ? GLYPH_URLS[key] : null;
}
