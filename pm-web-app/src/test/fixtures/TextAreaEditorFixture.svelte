<script lang="ts">
  import TextArea from '../../lib/components/TextArea.svelte';

  /**
   * An inline `TextArea` used as an editor: it hands its element back and reports the click and the
   * scroll the editor's gutter sync is driven by (PLAN-259). Every visible text comes from the
   * caller.
   */
  interface Props {
    onclick?: () => void;
    onscroll?: () => void;
    label?: string;
  }

  let { onclick = () => {}, onscroll = () => {}, label = '' }: Props = $props();

  let element: HTMLTextAreaElement | null = $state(null);
</script>

<TextArea
  inline
  look="bare"
  class="designer__editor"
  bind:element
  data-code-editor="true"
  aria-label={label}
  {onclick}
  {onscroll}
/>
<span data-testid="bound-element">{element ? element.tagName : 'none'}</span>
