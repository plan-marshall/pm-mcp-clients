<script lang="ts">
  import Button from '../../lib/components/Button.svelte';

  /**
   * A `Button` in the bare look whose content is its slot: the view draws the whole control, so the
   * slot must reach the button unwrapped (PLAN-259). The text is passed in, because a fixture names
   * no user-facing literal of its own.
   */
  interface Props {
    look?: 'boxed' | 'bare';
    className?: string;
    text?: string;
  }

  let { look = 'boxed', className = undefined, text = '' }: Props = $props();
</script>

<Button {look} class={className} aria-expanded="false">
  <span data-testid="bare-content">{text}</span>
</Button>
