<script lang="ts">
  import Dialog from '../../lib/components/Dialog.svelte';
  import Button from '../../lib/components/Button.svelte';

  /**
   * A dialog whose footer act is replaced by another one while it stays open — the shape a stage
   * change takes (Compare becomes Retry). The act that held the focus is removed, so the dialog has
   * to take the focus back rather than let it fall to the page behind it.
   */
  export let title: string;
  export let firstLabel: string;
  export let secondLabel: string;

  let replaced = false;
</script>

<Dialog {title} open={true}>
  <slot />
  <svelte:fragment slot="footer">
    {#if replaced}
      <Button variant="primary">{secondLabel}</Button>
    {:else}
      <Button variant="primary" on:click={() => (replaced = true)}>{firstLabel}</Button>
    {/if}
  </svelte:fragment>
</Dialog>
