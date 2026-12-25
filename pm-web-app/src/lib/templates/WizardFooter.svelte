<script lang="ts">
  import type { Snippet } from 'svelte';

  /**
   * The footer of the wizard's card (UX-P-03, template C): Back at the start, the secondary acts and
   * the primary act at the end. `WizardPage` draws it for a view that fills its footer slots; a screen
   * that is a component of its own, as each state of the onboarding is, draws it at the end of what it
   * puts into the card.
   */
  interface Props {
    /** The act that leads back, at the start of the row. */
    back?: Snippet;
    /** The secondary acts and the primary act, in this order. */
    children?: Snippet;
    /** A class of the screen, for its own reference to the row. */
    class?: string;
  }

  let { back, children, class: className = '' }: Props = $props();
</script>

<footer class={['wizard-page__footer', className]} data-testid="wizard-page-footer">
  <div class="wizard-page__back">{@render back?.()}</div>
  <div class="wizard-page__acts">{@render children?.()}</div>
</footer>

<style>
  /* The card's own act row: its divider closes the content and its acts sit at the card's foot. */
  .wizard-page__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    margin-block-start: var(--space-5);
    padding-block-start: var(--space-4);
    border-block-start: 1px solid var(--color-border);
  }

  .wizard-page__back,
  .wizard-page__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .wizard-page__acts {
    justify-content: flex-end;
    margin-inline-start: auto;
  }
</style>
