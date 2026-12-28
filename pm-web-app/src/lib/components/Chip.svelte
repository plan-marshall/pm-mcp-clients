<script lang="ts">
  import { onDestroy } from 'svelte';
  import { advisory } from '../utils/advisoryTitle';
  import { t } from '../i18n';
  import { copyToClipboard } from '../utils/clipboard';
  import { uniqueId } from '../utils/uniqueId';

  /**
   * An id, branch or version (VD-P-05, components-tags.adoc: chip) in `--text-xs` monospace on
   * `--color-bg-subtle`, copied on click.
   *
   * The value is the visible label, so a chip never says what it copies twice; its accessible name
   * names the act with the value (`common.chip.copy`), so a keyboard, touch or screen-reader user
   * learns that it copies without the hover advisory. A refused clipboard changes nothing on screen
   * rather than claiming a copy that did not happen, and the confirmation clears itself.
   */
  export let value: string;
  /** Visually hidden text shown before the value, e.g. the "Machine:" label. */
  export let prefix = '';
  /** The id of an adjacent element that describes the chip (its connection mode). */
  export let describedBy: string | undefined = undefined;

  /** The id of the hidden prefix, so it reaches the accessible description beside `describedBy`. */
  const prefixId = uniqueId('chip-prefix');
  $: descriptionIds = [prefix ? prefixId : undefined, describedBy].filter(Boolean).join(' ');

  /** How long the confirmation stays beside the value. */
  const COPIED_MS = 2000;

  /** Whether the last click copied, for the short confirmation beside the value. */
  let copied = false;
  let resetTimer: ReturnType<typeof setTimeout> | undefined;

  async function copy(): Promise<void> {
    const done = await copyToClipboard(value);
    copied = done;
    clearTimeout(resetTimer);
    if (done) {
      resetTimer = setTimeout(() => {
        copied = false;
      }, COPIED_MS);
    }
  }

  onDestroy(() => clearTimeout(resetTimer));
</script>

{#if value}
  <button
    type="button"
    class="chip"
    aria-label={$t('common.chip.copy', { value })}
    aria-describedby={descriptionIds || undefined}
    data-advisory={$t('web.common.copy.title')}
    use:advisory
    on:click={copy}
  >
    {#if prefix}<span class="sr-only" id={prefixId}>{prefix}</span>{/if}
    <span class="chip__value">{value}</span>
    <span class="chip__state" aria-live="polite">{copied ? $t('web.common.copied') : ''}</span>
  </button>
{/if}

<style>
  .chip {
    display: inline-flex;
    align-items: center;
    max-inline-size: 100%;
    min-inline-size: 0;
    padding: var(--space-1) var(--space-2);
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    cursor: pointer;
  }

  .chip:hover {
    color: var(--color-text-primary);
    border-color: var(--color-border);
  }

  .chip__value {
    min-inline-size: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .chip__state {
    font-family: var(--font-sans);
    color: var(--color-text-muted);
  }

  /* The live region stays in the document and out of the layout while empty, so a confirmation that
     arrives later is an update the screen reader announces, not a region it never saw. */
  .chip__state:not(:empty) {
    margin-inline-start: var(--space-1);
  }

  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  /* A phone gets the 44 px target, as every control of the design system does. */
  @media (max-width: 767px) {
    .chip {
      min-block-size: 44px;
    }
  }
</style>
