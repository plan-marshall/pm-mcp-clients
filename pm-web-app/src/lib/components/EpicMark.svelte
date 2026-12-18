<script lang="ts">
  import { identityGlyphUrl } from '../icons/identity/identityIcons';
  import { graphemeLength } from './ProjectMark.svelte';
  import type { EpicMarkData, Mark, MarkSize } from './ProjectMark.svelte';

  /**
   * The epic mark (components-identity.adoc, The Two Marks): a stacked tile whose back tile is
   * always the project's colour and whose front tile takes a tone of the project's hue or a chosen
   * identity colour. The letters are always present and are the accessible name, a chosen glyph
   * replaces them in the front tile, and a mark given none is refused.
   */
  interface Props {
    /** The epic's mark: its colour (or tone), its two letters and its chosen glyph. */
    mark: EpicMarkData;
    /** The project's own mark, whose identity colour is the back tile of the stack. */
    project: Mark;
    /** The delivered tile size: 20, 24, 32 or 48 px. */
    size?: MarkSize;
  }

  let { mark, project, size = 24 }: Props = $props();

  const letters = $derived((mark.letters ?? '').trim());
  const hasLetters = $derived(graphemeLength(letters) === 2);
  const glyphUrl = $derived(identityGlyphUrl(mark.glyph));
  const fillToken = $derived(
    mark.tone ? `--color-id-${project.hue}-tone-${mark.tone}` : `--color-id-${mark.hue}`,
  );
  const hue = $derived(mark.tone ? project.hue : mark.hue);
  const inkToken = $derived(mark.tone ? `--color-on-id-tone-${mark.tone}` : '--color-on-id');
  const backToken = $derived(`--color-id-${project.hue}`);
  const markStyle = $derived(
    `--identity-back-fill: var(${backToken}); --identity-fill: var(${fillToken}); --identity-ink: var(${inkToken}); --identity-size: ${size}px;`,
  );

  $effect(() => {
    if (import.meta.env.DEV && !hasLetters) {
      console.warn('[EpicMark] a mark with no letters is refused: the Letters rule needs two');
    }
  });
</script>

{#if !hasLetters}
  <span
    class="epic-mark epic-mark--refused"
    data-mark="epic"
    data-refused
    role="img"
    aria-label="!"
    style={`--identity-size: ${size}px;`}>!</span
  >
{:else}
  <span
    class="epic-mark"
    data-mark="epic"
    role="img"
    aria-label={letters}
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
