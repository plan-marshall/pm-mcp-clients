<script lang="ts">
  import Button from './Button.svelte';
  import Icon from './Icon.svelte';
  import { t } from '../i18n';
  import { displayError } from '../display';

  /**
   * The block a view draws when what it wanted to show could not be read (VD-P-05, VD-S-04,
   * UX-S-06): the title, the one sentence and the one act the error's code stands for, with the
   * cause and the technical code folded under `Details`.
   *
   * The texts are not the view's: `displayError` resolves them from the shared catalogue, so a
   * missing text is a catalogue gap reported to the set's owner, never a sentence written here.
   */
  /**
   * The error code the block speaks about; an unknown code draws the shared fallback, and no code
   * at all draws it without the technical line — the state a view reports when it read no code.
   */
  export let code: string | null | undefined = undefined;
  /** The values the code's texts name, such as the project id of `enrolment_tampered`. */
  export let params: Record<string, string> | undefined = undefined;
  /** The one act, from the view's catalogue key; omitted when there is none. */
  export let actionLabel: string | undefined = undefined;
  /** Reports the act the person took. */
  export let onAct: () => void = () => {};
  /** Whether the act's own read runs, so the act can say so instead of inviting a second click. */
  export let busy = false;
  /** The heading level of the title, so a view keeps its outline in order. */
  export let titleLevel: 1 | 2 | 3 | 4 | 5 | 6 = 3;
  /**
   * Whether the block appeared after the page was shown and is therefore announced.
   *
   * A block that is the page's own first state is static: it is read where it stands, and a live
   * role would announce it a second time over the content beside it.
   */
  export let announce = true;
  /**
   * One line: the mark, the title, the act and the folded cause, without the fix sentence.
   *
   * A notice above the content takes this form, so the frame keeps at most one line per kind while
   * the full sentence stays available under `Details`.
   */
  export let compact = false;

  $: error = displayError(code, $t, params);
  $: hasCode = (code ?? '').trim().length > 0;
</script>

<div
  class="error-state"
  class:error-state--compact={compact}
  data-testid="error-state"
  role={announce ? 'alert' : undefined}
>
  <span class="error-state__mark"><Icon name="state.error" size={compact ? 16 : 24} /></span>
  <svelte:element this={`h${titleLevel}`} class="error-state__title" tabindex="-1"
    >{error.title}</svelte:element
  >
  {#if !compact}
    <p class="error-state__message">{error.fix}</p>
  {/if}
  {#if actionLabel}
    <Button variant="secondary" size={compact ? 'sm' : 'md'} loading={busy} on:click={onAct}
      >{actionLabel}</Button
    >
  {/if}
  <details class="error-state__details">
    <summary class="error-state__summary">{$t('common.action.details')}</summary>
    <p class="error-state__cause">{error.cause}</p>
    {#if hasCode}
      <code class="error-state__code">{code}</code>
    {/if}
  </details>
</div>

<style>
  .error-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-10) var(--space-6);
    text-align: center;
  }

  .error-state--compact {
    flex-direction: row;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    text-align: start;
  }

  /* The failed state takes the danger role the design system gives it, and its word says so too. */
  .error-state__mark {
    display: inline-flex;
    color: var(--color-danger);
  }

  .error-state__title {
    margin: 0;
    color: var(--color-text-primary);
    font-size: var(--text-md);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-md);
  }

  .error-state__message {
    max-inline-size: 52ch;
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  .error-state--compact .error-state__title {
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  .error-state__details {
    max-inline-size: 100%;
    margin-block-start: var(--space-2);
    color: var(--color-text-muted);
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
  }

  .error-state--compact .error-state__details {
    margin-block-start: 0;
  }

  .error-state__summary {
    cursor: pointer;
  }

  .error-state__cause {
    max-inline-size: 52ch;
    margin-block-start: var(--space-2);
    margin-block-end: 0;
  }

  .error-state__code {
    display: block;
    margin-block-start: var(--space-2);
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-family: var(--font-mono);
    overflow-wrap: anywhere;
  }
</style>
