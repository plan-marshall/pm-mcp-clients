<script lang="ts">
  import TextField from '../../lib/components/TextField.svelte';

  /**
   * An inline `TextField` that hands its element back to the caller, the way the command palette
   * focuses its combobox (PLAN-259). Every visible text comes from the caller.
   */
  interface Props {
    placeholder?: string;
    label?: string;
  }

  let { placeholder = '', label = '' }: Props = $props();

  let element: HTMLInputElement | null = $state(null);
</script>

<TextField inline look="bare" bind:element {placeholder} aria-label={label} />
<span data-testid="bound-element">{element ? element.tagName : 'none'}</span>
