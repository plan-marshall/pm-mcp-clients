<script lang="ts" module>
  import type { IdentityGlyph } from '../icons/identity/identityIcons';

  /** The ten identity hues of components-identity.adoc, Identity Colours, in their order. */
  export const IDENTITY_HUES = Object.freeze([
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
  ] as const);

  /** One of the ten identity hues. */
  export type IdentityHue = (typeof IDENTITY_HUES)[number];

  /** The six epic tones of the project's hue, in the order they are proposed. */
  export const IDENTITY_TONES = Object.freeze([1, 2, 3, 4, 5, 6] as const);

  /** One of the six epic tones. */
  export type IdentityTone = (typeof IDENTITY_TONES)[number];

  /** The delivered tile sizes of a mark, in px. */
  export const MARK_SIZES = Object.freeze([20, 24, 32, 48] as const);

  /** One delivered tile size. */
  export type MarkSize = (typeof MARK_SIZES)[number];

  /** The size a refusal tile takes when the size it was given is none of the delivered ones. */
  export const DEFAULT_MARK_SIZE: MarkSize = 24;

  /** @param value a candidate hue @returns whether it is one of the ten identity hues */
  export function isIdentityHue(value: unknown): value is IdentityHue {
    return (IDENTITY_HUES as readonly unknown[]).includes(value);
  }

  /** @param value a candidate tone @returns whether it is one of the six epic tones */
  export function isIdentityTone(value: unknown): value is IdentityTone {
    return (IDENTITY_TONES as readonly unknown[]).includes(value);
  }

  /** @param value a candidate size @returns whether it is one of the delivered tile sizes */
  export function isMarkSize(value: unknown): value is MarkSize {
    return (MARK_SIZES as readonly unknown[]).includes(value);
  }

  /** The content of a project's mark: its hue, its two letters and, when chosen, its glyph. */
  export interface Mark {
    hue: IdentityHue;
    letters: string;
    glyph?: IdentityGlyph;
  }

  /** The content of an epic's mark: the project mark's fields and an optional tone of the project hue. */
  export interface EpicMarkData extends Mark {
    /** A tone of the project's hue; omitted means the chosen identity fill itself. */
    tone?: IdentityTone;
  }

  /**
   * The user-perceived length of mark letters, so a base letter with a combining mark counts once.
   *
   * @param value the letters text
   * @returns the number of grapheme clusters
   */
  export function graphemeLength(value: string): number {
    return [...new Intl.Segmenter(undefined, { granularity: 'grapheme' }).segment(value)].length;
  }
</script>

<script lang="ts">
  import { identityGlyphUrl } from '../icons/identity/identityIcons';

  /**
   * The project mark (components-identity.adoc, The Two Marks): a tile in the project's
   * identity colour with its two letters, or its chosen glyph in place of them. The letters are
   * always present: a mark given none is refused and never draws an empty tile, and the letters are
   * always the accessible name even where the glyph is shown. The hue and the size are checked
   * against their closed lists before either reaches a style: a value outside them is refused the
   * same way, so no unknown text is ever written into the tile's style.
   */
  interface Props {
    /** The project's mark: its identity colour, its two letters and its chosen glyph. */
    mark: Mark;
    /** The delivered tile size: 20, 24, 32 or 48 px. */
    size?: MarkSize;
    /**
     * Hides the mark from the accessibility tree, for a place whose name follows the mark: the
     * letters would otherwise be read before the name they abbreviate.
     */
    decorative?: boolean;
  }

  let { mark, size = DEFAULT_MARK_SIZE, decorative = false }: Props = $props();

  const letters = $derived((mark.letters ?? '').trim());
  const hasLetters = $derived(graphemeLength(letters) === 2);
  const drawable = $derived(hasLetters && isIdentityHue(mark.hue) && isMarkSize(size));
  const refusalSize = $derived(isMarkSize(size) ? size : DEFAULT_MARK_SIZE);
  const glyphUrl = $derived(identityGlyphUrl(mark.glyph));
  const fillToken = $derived(`--color-id-${mark.hue}`);
  const markStyle = $derived(
    `--identity-fill: var(${fillToken}); --identity-ink: var(--color-on-id); --identity-size: ${size}px;`,
  );

  $effect(() => {
    if (!import.meta.env.DEV || drawable) return;
    console.warn(
      hasLetters
        ? '[ProjectMark] a mark whose hue or size is outside the closed lists is refused'
        : '[ProjectMark] a mark with no letters is refused: the Letters rule needs two',
    );
  });
</script>

{#if !drawable}
  <span
    class="identity-mark identity-mark--refused"
    data-refused
    role={decorative ? undefined : 'img'}
    aria-label={decorative ? undefined : '!'}
    aria-hidden={decorative ? 'true' : undefined}
    style={`--identity-size: ${refusalSize}px;`}>!</span
  >
{:else}
  <span
    class="identity-mark"
    role={decorative ? undefined : 'img'}
    aria-label={decorative ? undefined : letters}
    aria-hidden={decorative ? 'true' : undefined}
    title={letters}
    data-hue={mark.hue}
    data-size={size}
    style={markStyle}
  >
    {#if glyphUrl}
      <span
        class="identity-mark__glyph"
        aria-hidden="true"
        style={`--identity-glyph-url: url("${glyphUrl}");`}
      ></span>
    {:else}
      <span class="identity-mark__letters" aria-hidden="true">{letters}</span>
    {/if}
  </span>
{/if}

<style>
  .identity-mark {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    inline-size: var(--identity-size);
    block-size: var(--identity-size);
    border-radius: calc(var(--identity-size) * 0.22);
    background-color: var(--identity-fill);
    color: var(--identity-ink);
    font-weight: var(--weight-semibold);
    line-height: 1;
    vertical-align: middle;
  }

  .identity-mark__letters {
    font-size: calc(var(--identity-size) * 0.38);
    letter-spacing: 0.02em;
    white-space: nowrap;
  }

  .identity-mark__glyph {
    flex: 0 0 auto;
    inline-size: calc(var(--identity-size) * 0.62);
    block-size: calc(var(--identity-size) * 0.62);
    background-color: currentColor;
    -webkit-mask-image: var(--identity-glyph-url);
    mask-image: var(--identity-glyph-url);
    -webkit-mask-repeat: no-repeat;
    mask-repeat: no-repeat;
    -webkit-mask-position: center;
    mask-position: center;
    -webkit-mask-size: contain;
    mask-size: contain;
  }

  .identity-mark--refused {
    background-color: transparent;
    color: var(--color-danger);
    outline: 1px dashed var(--color-danger);
  }

  /* Forced colours and print draw the tile in outline, so the mark stays legible without its fill. */
  @media (forced-colors: active) {
    .identity-mark {
      background-color: transparent;
      color: var(--color-text-primary);
      outline: 1px solid var(--color-text-primary);
    }

    .identity-mark__glyph {
      color: CanvasText;
      forced-color-adjust: none;
    }
  }

  @media print {
    .identity-mark {
      background-color: transparent;
      /* The mascot outline is dark in both themes, so printed letters stay on paper. */
      color: var(--color-mascot-outline);
      outline: 1px solid var(--color-mascot-outline);
    }

    .identity-mark__glyph {
      -webkit-print-color-adjust: exact;
      print-color-adjust: exact;
      forced-color-adjust: none;
    }
  }
</style>
