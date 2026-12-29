<script lang="ts">
  import type { Snippet } from 'svelte';
  import Button from '../components/Button.svelte';
  import { registerSideColumn } from '../stores/sideColumn';
  import { t } from '../i18n';

  /**
   * The side column of `navigation.adoc#side-columns`: the chat, docked to the right of the object
   * column of the column engine or of a wizard's content. The template owns the column — its width,
   * its bounded height, the act that hides it and the phone that makes it take the whole screen — and
   * the view gives only its content, so no view builds a side column of its own.
   *
   * It is never a level: the gap strip does not show it, and it takes no part of the chain.
   */
  interface Props {
    /** The chat's content. */
    side: Snippet;
    /** The width the template computed for the column, in px. */
    width: number;
    /** Whether the column takes the template's whole space, the object hidden. */
    takesSpace?: boolean;
    /** The act _Hide the chat_ performs (`Escape` is the template's to route). */
    onHide?: () => void;
  }

  let { side, width, takesSpace = false, onHide = () => {} }: Props = $props();

  // The shell leaves its regions reachable unless a page's chat truly takes the screen: the column
  // reports itself here, and a change of `takesSpace` re-registers, so the shell follows the layout
  // rather than the address's `?chat=open` (`navigation.adoc#side-columns`).
  $effect(() => {
    return registerSideColumn({ taken: takesSpace });
  });
</script>

<aside
  class="side-column"
  class:side-column--taken={takesSpace}
  data-testid="side-column"
  data-side-column
  style:--side-width={`${width}px`}
>
  <header class="side-column__head">
    <Button variant="ghost" size="sm" onclick={() => onHide()}>{$t('control.chat.hide')}</Button>
  </header>
  <div class="side-column__body">
    {@render side()}
  </div>
</aside>

<style>
  /*
   * The column has the height of the template that docks it and never scrolls as a whole: its body
   * hands the chat a definite height, and the chat scrolls its transcript inside it, with the head
   * above and the composer below always in view (`chat.adoc#live`).
   */
  .side-column {
    display: flex;
    flex-direction: column;
    flex: 0 0 auto;
    align-self: stretch;
    box-sizing: border-box;
    inline-size: var(--side-width, 0);
    gap: var(--space-3);
    min-inline-size: 0;
    block-size: 100%;
    min-block-size: 0;
    max-block-size: 100%;
    overflow: hidden;
  }

  .side-column__head {
    display: flex;
    justify-content: flex-end;
    padding-block: var(--space-1);
  }

  .side-column__body {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
  }

  /*
   * On a phone the chat takes the whole screen, the bottom bar included: it stands above the shell
   * at a layer of its own, and _Hide the chat_ (or Escape) is the only way back. `inset: 0` alone
   * fills the screen, so no viewport unit is needed.
   */
  @media (max-width: 767px) {
    .side-column--taken {
      position: fixed;
      inset: 0;
      /* `inset: 0` alone fills the screen: the template's own width must not narrow it. */
      inline-size: auto;
      block-size: auto;
      z-index: var(--layer-menu);
      padding: var(--space-3);
      background-color: var(--color-bg-app);
    }
  }
</style>
