<script lang="ts" module>
  import type { IdentityGlyph } from '../icons/identity/identityIcons';

  /** The ten identity hues of components-identity.adoc, Identity Colours. */
  export type IdentityHue =
    | 'indigo'
    | 'ocean'
    | 'lagoon'
    | 'pine'
    | 'moss'
    | 'ochre'
    | 'rust'
    | 'brick'
    | 'plum'
    | 'slate';

  /** The six epic tones of the project's hue, in the order they are proposed. */
  export type IdentityTone = 1 | 2 | 3 | 4 | 5 | 6;

  /** The delivered tile sizes of a mark. */
  export type MarkSize = 20 | 24 | 32 | 48;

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
   * always the accessible name even where the glyph is shown.
   */
  interface Props {
    /** The project's mark: its identity colour, its two letters and its chosen glyph. */
    mark: Mark;
    /** The delivered tile size: 20, 24, 32 or 48 px. */
    size?: MarkSize;
  }

  let { mark, size = 24 }: Props = $props();

  const letters = $derived((mark.letters ?? '').trim());
  const hasLetters = $derived(graphemeLength(letters) === 2);
  const glyphUrl = $derived(identityGlyphUrl(mark.glyph));
  const fillToken = $derived(`--color-id-${mark.hue}`);
  const markStyle = $derived(
    `--identity-fill: var(${fillToken}); --identity-ink: var(--color-on-id); --identity-size: ${size}px;`,
  );

  $effect(() => {
    if (import.meta.env.DEV && !hasLetters) {
      console.warn('[ProjectMark] a mark with no letters is refused: the Letters rule needs two');
    }
  });
</script>

{#if !hasLetters}
  <span
    class="identity-mark identity-mark--refused"
    data-refused
    role="img"
    aria-label="!"
    style={`--identity-size: ${size}px;`}>!</span
  >
{:else}
  <span
    class="identity-mark"
    role="img"
    aria-label={letters}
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
