<script module lang="ts">
  let instanceCount = 0;
</script>

<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import { registerShortcut } from './shortcuts';
  import { tokenize } from '../utils/filterText';

  let {
    value = '',
    label,
    placeholder,
    resultCount,
    onchange,
    testid = 'filter-input',
  }: {
    value?: string;
    /**
     * The field's label: the shared `common.filter.label` with the list's name as its argument
     * (`texts-and-languages.adoc`, Keys), so no view needs a filter label of its own.
     */
    label: string;
    placeholder?: string;
    resultCount?: number;
    onchange: (value: string) => void;
    testid?: string;
  } = $props();

  const inputId = `filter-input-${++instanceCount}`;
  let inputElement = $state<HTMLInputElement | undefined>(undefined);

  /**
   * The count in words, and nothing while no filter is active: a text that leaves no token filters
   * nothing (view-density-and-filtering.adoc, The control), so it has no count of matches either.
   */
  const countText = $derived(
    typeof resultCount === 'number' && tokenize(value).length > 0
      ? $t('common.filter.results', { count: resultCount })
      : '',
  );

  /**
   * Clears the filter on `Esc`.
   *
   * @param event the input key event
   */
  function clearOnEscape(event: KeyboardEvent): void {
    if (event.key !== 'Escape') return;
    event.preventDefault();
    onchange('');
    inputElement?.focus();
  }

  onMount(() => {
    return registerShortcut({
      id: `lens.filter.${inputId}`,
      scope: 'lens',
      keys: '/',
      labelKey: 'shortcuts.action.find_or_filter',
      handler: () => {
        inputElement?.focus();
      },
    });
  });
</script>

<div class="filter" role="search">
  <label class="filter__label" for={inputId}>
    {label}
  </label>
  <div class="filter__field">
    <input
      id={inputId}
      class="filter__input"
      type="search"
      autocomplete="off"
      {placeholder}
      {value}
      data-testid={testid}
      oninput={(event) => onchange((event.currentTarget as HTMLInputElement).value)}
      onkeydown={clearOnEscape}
      bind:this={inputElement}
    />
    {#if value}
      <button
        type="button"
        class="filter__clear"
        data-testid="filter-clear"
        aria-label={$t('common.filter.clear')}
        data-advisory={$t('common.filter.clear.title')}
        onclick={() => {
          onchange('');
          inputElement?.focus();
        }}
      >
        ×
      </button>
    {/if}
  </div>
  <!-- Always in the document, so the first count is a change of a region that was there. -->
  <span class="filter__results" data-testid="filter-results" aria-live="polite">{countText}</span>
</div>

<style>
  .filter {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .filter__label {
    font-size: var(--text-xs);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .filter__field {
    position: relative;
    display: flex;
    align-items: center;
  }

  .filter__input {
    width: 100%;
    padding: var(--space-2) var(--space-8) var(--space-2) var(--space-3);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
  }

  .filter__input:focus {
    outline: 2px solid transparent;
    border-color: var(--color-brand);
    box-shadow: var(--focus-ring);
  }

  /* The field has its own clear control; the cross a browser adds to a search field is a second one. */
  .filter__input::-webkit-search-cancel-button {
    appearance: none;
  }

  .filter__clear {
    position: absolute;
    right: var(--space-1);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 1.75rem;
    height: 1.75rem;
    border-radius: var(--radius-full);
    color: var(--color-text-muted);
    font-size: var(--text-lg);
    line-height: 1;
  }

  .filter__clear:hover {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .filter__results {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  /* The empty region takes no line and no gap. */
  .filter__results:empty {
    margin-block-start: calc(-1 * var(--space-1));
  }
</style>
