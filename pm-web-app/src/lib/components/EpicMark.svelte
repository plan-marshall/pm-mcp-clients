<script lang="ts">
  import { identityGlyphUrl } from '../icons/identity/identityIcons';
  import {
    DEFAULT_MARK_SIZE,
    graphemeLength,
    isIdentityHue,
    isIdentityTone,
    isMarkSize,
  } from './ProjectMark.svelte';
  import type { EpicMarkData, Mark, MarkSize } from './ProjectMark.svelte';

  /**
   * The epic mark (components-identity.adoc, The Two Marks): a stacked tile whose back tile is
   * always the project's colour and whose front tile takes a tone of the project's hue or a chosen
   * identity colour. The letters are always present and are the accessible name, a chosen glyph
   * replaces them in the front tile, and a mark given none is refused. The hues, the tone and the
   * size are checked against their closed lists before any reaches a style: a value outside them is
   * refused the same way. The front tile is set off from the back tile by a ring in the colour of
   * the ground, so two tones of one hue never run into each other.
   */
  interface Props {
    /** The epic's mark: its colour (or tone), its two letters and its chosen glyph. */
    mark: EpicMarkData;
    /** The project's own mark, whose identity colour is the back tile of the stack. */
    project: Mark;
    /** The delivered tile size: 20, 24, 32 or 48 px. */
    size?: MarkSize;
    /**
     * Hides the mark from the accessibility tree, for a place whose name follows the mark: the
     * letters would otherwise be read before the name they abbreviate.
     */
    decorative?: boolean;
  }

  let { mark, project, size = DEFAULT_MARK_SIZE, decorative = false }: Props = $props();

  const letters = $derived((mark.letters ?? '').trim());
  const hasLetters = $derived(graphemeLength(letters) === 2);
  const toned = $derived(mark.tone !== undefined && mark.tone !== null);
  const drawable = $derived(
    hasLetters &&
      isMarkSize(size) &&
      isIdentityHue(project.hue) &&
      (toned ? isIdentityTone(mark.tone) : isIdentityHue(mark.hue)),
  );
  const refusalSize = $derived(isMarkSize(size) ? size : DEFAULT_MARK_SIZE);
  const glyphUrl = $derived(identityGlyphUrl(mark.glyph));
  const fillToken = $derived(
    toned ? `--color-id-${project.hue}-tone-${mark.tone}` : `--color-id-${mark.hue}`,
  );
  const hue = $derived(toned ? project.hue : mark.hue);
  const inkToken = $derived(toned ? `--color-on-id-tone-${mark.tone}` : '--color-on-id');
  const backToken = $derived(`--color-id-${project.hue}`);
  const markStyle = $derived(
    `--identity-back-fill: var(${backToken}); --identity-fill: var(${fillToken}); --identity-ink: var(${inkToken}); --identity-size: ${size}px;`,
  );

  $effect(() => {
    if (!import.meta.env.DEV || drawable) return;
    console.warn(
      hasLetters
        ? '[EpicMark] a mark whose hue, tone or size is outside the closed lists is refused'
        : '[EpicMark] a mark with no letters is refused: the Letters rule needs two',
    );
  });
</script>

{#if !drawable}
  <span
    class="epic-mark epic-mark--refused"
    data-mark="epic"
    data-refused
    role={decorative ? undefined : 'img'}
    aria-label={decorative ? undefined : '!'}
    aria-hidden={decorative ? 'true' : undefined}
    style={`--identity-size: ${refusalSize}px;`}>!</span
  >
{:else}
  <span
    class="epic-mark"
    data-mark="epic"
    role={decorative ? undefined : 'img'}
    aria-label={decorative ? undefined : letters}
    aria-hidden={decorative ? 'true' : undefined}
    title={letters}
    data-hue={hue}
    data-tone={mark.tone ?? ''}
    data-size={size}
    style={markStyle}
  >
    <span class="epic-mark__back" aria-hidden="true"></span>
    <span class="epic-mark__front">
      {#if glyphUrl}
        <span
          class="epic-mark__glyph"
          aria-hidden="true"
          style={`--identity-glyph-url: url("${glyphUrl}");`}
        ></span>
      {:else}
        <span class="epic-mark__letters" aria-hidden="true">{letters}</span>
      {/if}
    </span>
  </span>
{/if}

<style>
  .epic-mark {
    position: relative;
    display: inline-grid;
    inline-size: calc(var(--identity-size) * 1.18);
    block-size: calc(var(--identity-size) * 1.18);
    vertical-align: middle;
  }

  .epic-mark__back,
  .epic-mark__front {
    grid-area: 1 / 1;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    inline-size: var(--identity-size);
    block-size: var(--identity-size);
    border-radius: calc(var(--identity-size) * 0.22);
  }

  .epic-mark__back {
    align-self: start;
    justify-self: end;
    background-color: var(--identity-back-fill);
  }

  .epic-mark__front {
    align-self: end;
    justify-self: start;
    background-color: var(--identity-fill);
    /* The ring is the ground's colour, never an identity colour: a place on another ground sets
       --identity-ring to it. */
    box-shadow: 0 0 0 max(1px, calc(var(--identity-size) * 0.06))
      var(--identity-ring, var(--color-bg-surface));
    color: var(--identity-ink);
    font-weight: var(--weight-semibold);
    line-height: 1;
  }

  .epic-mark__letters {
    font-size: calc(var(--identity-size) * 0.36);
    letter-spacing: 0.02em;
    white-space: nowrap;
  }

  .epic-mark__glyph {
    flex: 0 0 auto;
    inline-size: calc(var(--identity-size) * 0.6);
    block-size: calc(var(--identity-size) * 0.6);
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

  .epic-mark--refused {
    background-color: transparent;
    color: var(--color-danger);
    outline: 1px dashed var(--color-danger);
  }

  /* Forced colours and print draw both tiles in outline, so the stack keeps its second edge. */
  @media (forced-colors: active) {
    .epic-mark__back,
    .epic-mark__front {
      background-color: transparent;
      outline: 1px solid var(--color-text-primary);
    }

    .epic-mark__glyph {
      color: CanvasText;
      forced-color-adjust: none;
    }
  }

  @media print {
    .epic-mark__back,
    .epic-mark__front {
      background-color: transparent;
      outline: 1px solid var(--color-mascot-outline);
    }

    .epic-mark__front {
      /* The mascot outline is dark in both themes, so printed letters stay on paper. */
      color: var(--color-mascot-outline);
    }

    .epic-mark__glyph {
      -webkit-print-color-adjust: exact;
      print-color-adjust: exact;
      forced-color-adjust: none;
    }
  }
</style>
