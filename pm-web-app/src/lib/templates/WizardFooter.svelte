<script lang="ts">
  import type { Snippet } from 'svelte';

  /**
   * The footer of the wizard's card (UX-P-03, template C): Back at the start, the secondary acts and
   * the primary act at the end. `WizardPage` draws it for a view that fills its footer slots; a screen
   * that is a component of its own, as each state of the onboarding is, draws it at the end of what it
   * puts into the card.
   *
   * The row is drawn only while it holds something: a view that passes its footer slots and fills
   * none of them for a step gets no row, so no rule stands above nothing.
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

  /** What counts as held: a control. Text alone counts too; an empty wrapper does not. */
  const CONTROLS = 'button, a[href], input, select, textarea, [role="button"], [role="link"]';

  /**
   * Hides the row while it holds no control and no text, and shows it again when one arrives.
   *
   * @param node the footer
   * @returns the cleanup that stops watching its content
   */
  function hideWhileEmpty(node: HTMLElement): () => void {
    const measure = (): void => {
      node.hidden = node.querySelector(CONTROLS) === null && (node.textContent ?? '').trim() === '';
    };
    measure();
    const content = new MutationObserver(measure);
    content.observe(node, { childList: true, subtree: true, characterData: true });
    return () => content.disconnect();
  }
</script>

<footer
  class={['wizard-page__footer', className]}
  data-testid="wizard-page-footer"
  {@attach hideWhileEmpty}
>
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

  /* The row's own display would show a hidden row: a row that holds nothing takes no space. */
  .wizard-page__footer:global([hidden]) {
    display: none;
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
