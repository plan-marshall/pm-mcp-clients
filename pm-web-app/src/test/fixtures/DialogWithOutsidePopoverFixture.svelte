<script lang="ts">
  import Dialog from '../../lib/components/Dialog.svelte';
  import Button from '../../lib/components/Button.svelte';

  /**
   * A test fixture for `Dialog` with a layer OUTSIDE the box: a popover the page opened over the
   * dialog, which legitimately holds the focus the dialog's trap must not pull back.
   */
  export let openLabel: string;
  export let title: string;
  export let body: string;
  export let outsideLabel: string;

  let open = false;
</script>

<Button on:click={() => (open = true)}>{openLabel}</Button>

<div popover="manual" data-testid="outside-popover">
  <Button data-testid="outside-popover-action">{outsideLabel}</Button>
</div>

<Dialog {title} {open} onClose={() => (open = false)}>
  <p>{body}</p>
</Dialog>
