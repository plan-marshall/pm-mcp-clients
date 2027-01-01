<script lang="ts">
  import { tick } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import EmptyState from './EmptyState.svelte';
  import type { BlockKind, BuildingBlock, WorkflowCatalogue } from '../api/client';

  export let catalogue: WorkflowCatalogue | null = null;
  export let selected: BuildingBlock | null = null;
  export let onInsert: (block: BuildingBlock) => void = () => {};
  export let onSelect: (block: BuildingBlock) => void = () => {};

  let query = '';
  /** The block that holds each group's single Tab stop. */
  let activeName: Record<string, string> = {};
  /** Groups the operator closed by hand; the search still opens groups that match. */
  let closedGroups: Record<string, boolean> = {};
  let paletteElement: HTMLDivElement | null = null;

  const groupOrder: BlockKind[] = [
    'keyword',
    'primitive',
    'guard',
    'link_relation',
    'condition',
    'sub_workflow',
    'role',
    'parameter',
  ];

  $: blocks = catalogue?.blocks ?? [];
  $: filtered = blocks.filter((block) => matches(block, query));
  $: groups = groupOrder
    .map((kind) => ({
      kind,
      items: filtered.filter((block) => block.kind === kind),
      total: blocks.filter((block) => block.kind === kind).length,
    }))
    .filter((group) => group.total > 0);
  $: visibleGroups = groups.map((group) => ({
    ...group,
    open: query ? group.items.length > 0 : !closedGroups[group.kind],
    active:
      activeName[group.kind] && group.items.some((block) => block.name === activeName[group.kind])
        ? activeName[group.kind]
        : (group.items[0]?.name ?? null),
  }));

  function matches(block: BuildingBlock, needle: string): boolean {
    if (!needle) return true;
    const lower = needle.toLowerCase();
    return (
      block.name.toLowerCase().includes(lower) ||
      block.summary.toLowerCase().includes(lower) ||
      block.parameters.some((parameter) => parameter.toLowerCase().includes(lower))
    );
  }

  function groupLabel(kind: BlockKind): string {
    return $t('designer.blocks.group', { group: kind });
  }

  /**
   * @param kind the group's kind
   * @param open whether the group was open
   */
  function toggleGroup(kind: BlockKind, open: boolean): void {
    // While a search runs, its matches decide which groups are open.
    if (query) return;
    closedGroups = { ...closedGroups, [kind]: open };
  }

  /**
   * @param kind the group's kind
   * @param name the block's name
   * @returns its select button in the group, when it is drawn
   */
  function selectButton(kind: BlockKind, name: string): HTMLButtonElement | null {
    if (!paletteElement) return null;
    const group = paletteElement.querySelector<HTMLElement>(`[data-testid="block-group-${kind}"]`);
    if (!group) return null;
    return (
      Array.from(group.querySelectorAll<HTMLButtonElement>('[data-block-select]')).find(
        (element) => element.dataset.blockSelect === name,
      ) ?? null
    );
  }

  /**
   * @param kind the group's kind
   * @returns the group's toggle button, when it is drawn
   */
  function toggleButton(kind: BlockKind): HTMLButtonElement | null {
    if (!paletteElement) return null;
    return (
      Array.from(paletteElement.querySelectorAll<HTMLButtonElement>('[data-group-toggle]')).find(
        (element) => element.dataset.groupToggle === kind,
      ) ?? null
    );
  }

  /**
   * Lets the keyboard open and close a group when its toggle has the focus.
   *
   * @param event the key press on the group's toggle
   * @param kind the group's kind
   * @param open whether the group is open
   */
  function onGroupToggleKeydown(event: KeyboardEvent, kind: BlockKind, open: boolean): void {
    if (event.key === 'ArrowRight' && !open) {
      event.preventDefault();
      toggleGroup(kind, false);
      void tick().then(() => {
        toggleButton(kind)
          ?.closest('section')
          ?.querySelector<HTMLButtonElement>('[data-block-select]')
          ?.focus();
      });
    } else if (event.key === 'ArrowLeft' && open) {
      event.preventDefault();
      toggleGroup(kind, true);
    }
  }

  /**
   * Moves the group's Tab stop with the arrow keys, Home and End, and leaves the list with
   * `ArrowLeft` to its group's toggle.
   *
   * @param event the key press inside one list
   * @param kind the list's kind
   * @param items the list's blocks
   */
  function onListKeydown(event: KeyboardEvent, kind: BlockKind, items: BuildingBlock[]): void {
    if (event.key === 'ArrowLeft') {
      event.preventDefault();
      toggleGroup(kind, true);
      void tick().then(() => toggleButton(kind)?.focus());
      return;
    }
    if (
      !['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key) ||
      items.length === 0
    ) {
      return;
    }
    event.preventDefault();
    const row = (event.target as HTMLElement).closest<HTMLElement>('[data-block-row]');
    const current = row?.dataset.blockRow ?? items[0]?.name;
    const index = Math.max(
      0,
      items.findIndex((block) => block.name === current),
    );
    let next = index;
    if (event.key === 'ArrowDown') next = Math.min(index + 1, items.length - 1);
    else if (event.key === 'ArrowUp') next = Math.max(index - 1, 0);
    else if (event.key === 'Home') next = 0;
    else if (event.key === 'End') next = items.length - 1;
    const target = items[next];
    if (!target) return;
    activeName = { ...activeName, [kind]: target.name };
    void tick().then(() => selectButton(kind, target.name)?.focus());
  }
</script>

<div class="palette" data-testid="block-palette" bind:this={paletteElement}>
  <div class="palette__head">
    <h2 class="palette__title">{$t('designer.blocks.title')}</h2>
    {#if catalogue}
      <span class="palette__version" data-testid="blocks-version">
        {$t('designer.blocks.version', { version: catalogue.runtime_version })}
      </span>
    {/if}
  </div>
  <p class="palette__scope" data-testid="blocks-scope">
    {$t('designer.blocks.scope', {
      scope: catalogue && catalogue.scope !== 'machine' ? 'project' : 'machine',
      project: catalogue?.scope ?? '',
    })}
  </p>

  {#if catalogue !== null && blocks.length === 0}
    <EmptyState
      title={$t('designer.blocks.title')}
      message={$t('designer.blocks.none')}
      titleLevel={3}
      testid="blocks-none"
    />
  {:else if catalogue !== null}
    <input
      class="palette__search"
      type="search"
      bind:value={query}
      placeholder={$t('designer.blocks.search')}
      aria-label={$t('designer.blocks.search')}
      data-testid="blocks-search"
    />

    {#if query && filtered.length === 0}
      <p class="palette__empty" data-testid="blocks-no-match">
        {$t('designer.blocks.no_match', { query })}
      </p>
    {:else}
      <div class="palette__groups">
        {#each visibleGroups as group (group.kind)}
          <section
            class="palette__group"
            data-testid={`block-group-${group.kind}`}
            data-expanded={group.open ? 'true' : 'false'}
          >
            <h3 class="palette__group-title">
              <button
                type="button"
                class="palette__group-toggle"
                aria-expanded={group.open}
                aria-disabled={query ? 'true' : undefined}
                tabindex={group.open ? -1 : 0}
                data-group-toggle={group.kind}
                data-testid={`block-group-toggle-${group.kind}`}
                onclick={() => toggleGroup(group.kind, group.open)}
                onkeydown={(event) => onGroupToggleKeydown(event, group.kind, group.open)}
              >
                {groupLabel(group.kind)}
                <span class="palette__count">{group.items.length}</span>
              </button>
            </h3>
            {#if group.open}
              <ul
                class="palette__list list-rows"
                onkeydown={(event) => onListKeydown(event, group.kind, group.items)}
              >
                {#each group.items as block (block.name)}
                  <li
                    class="palette__item list-row"
                    class:palette__item--selected={selected?.name === block.name}
                    data-block-row={block.name}
                  >
                    <button
                      type="button"
                      class="palette__name"
                      onclick={() => onSelect(block)}
                      onfocus={() => (activeName = { ...activeName, [group.kind]: block.name })}
                      aria-pressed={selected?.name === block.name ? 'true' : 'false'}
                      tabindex={group.active === block.name ? 0 : -1}
                      data-block-select={block.name}
                      data-testid={`block-select-${block.name}`}
                    >
                      <code>{block.name}</code>
                    </button>
                    <Button
                      variant="ghost"
                      tabindex="-1"
                      onclick={() => onInsert(block)}
                      aria-label={$t('designer.blocks.insert_named', { block: block.name })}
                      data-dsl-token="true"
                      data-testid={`block-insert-${block.name}`}
                    >
                      {$t('designer.blocks.insert')}
                    </Button>
                  </li>
                {/each}
              </ul>
            {/if}
          </section>
        {/each}
      </div>
    {/if}
  {/if}

  {#if selected}
    <div class="palette__detail" data-testid="block-detail">
      <h3 class="palette__detail-title"><code>{selected.name}</code></h3>
      <p class="palette__detail-summary">{selected.summary}</p>
      {#if selected.parameters.length > 0}
        <h4 class="palette__detail-heading">{$t('designer.blocks.detail.parameters')}</h4>
        <ul class="palette__detail-list">
          {#each selected.parameters as parameter, index (`${index}:${parameter}`)}
            <li>{parameter}</li>
          {/each}
        </ul>
      {/if}
      {#if selected.outcomes.length > 0}
        <h4 class="palette__detail-heading">{$t('designer.blocks.detail.outcomes')}</h4>
        <ul class="palette__detail-list">
          {#each selected.outcomes as outcome, index (`${index}:${outcome}`)}
            <li>{outcome}</li>
          {/each}
        </ul>
      {/if}
      {#if selected.constraints.length > 0}
        <h4 class="palette__detail-heading">{$t('designer.blocks.detail.needs')}</h4>
        <ul class="palette__detail-list">
          {#each selected.constraints as constraint, index (`${index}:${constraint}`)}
            <li>{constraint}</li>
          {/each}
        </ul>
      {/if}
      {#if selected.used_in.length > 0}
        <h4 class="palette__detail-heading">{$t('designer.blocks.detail.used_in')}</h4>
        <ul class="palette__detail-list">
          {#each selected.used_in as used, index (`${index}:${used}`)}
            <li>{used}</li>
          {/each}
        </ul>
      {/if}
      <h4 class="palette__detail-heading">{$t('designer.blocks.detail.inserts')}</h4>
      <pre class="palette__template" data-testid="block-template">{selected.template}</pre>
      <Button
        variant="secondary"
        onclick={() => onInsert(selected)}
        aria-label={$t('designer.blocks.insert_named', { block: selected.name })}
        data-dsl-token="true"
        data-testid="block-detail-insert"
      >
        {$t('designer.blocks.insert')}
      </Button>
    </div>
  {/if}
</div>

<style>
  .palette {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    height: 100%;
    padding: var(--space-3);
    overflow-y: auto;
    background-color: var(--color-bg-surface);
  }

  .palette__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
  }

  .palette__title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    letter-spacing: 0.05em;
    color: var(--color-text-secondary);
  }

  .palette__version {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .palette__scope {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    margin: 0;
  }

  .palette__search {
    width: 100%;
    padding: var(--space-2);
    font-size: var(--text-sm);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .palette__empty {
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  .palette__groups {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .palette__group-title {
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
    margin: 0 0 var(--space-1) 0;
  }

  .palette__group-toggle {
    display: flex;
    inline-size: 100%;
    align-items: center;
    justify-content: space-between;
    padding: 0;
    border: none;
    background: none;
    color: inherit;
    font: inherit;
    cursor: pointer;
  }

  .palette__group-toggle[aria-disabled='true'] {
    cursor: default;
  }

  .palette__group-toggle:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .palette__count {
    font-weight: var(--weight-medium);
    color: var(--color-text-muted);
  }

  .palette__list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  /* The name takes what is left and breaks; the act has a column of its own, so its word starts at
     one place in every row and never leaves the list. */
  .palette__item {
    display: grid;
    grid-template-columns: minmax(0, 1fr) max-content;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
  }

  .palette__item--selected {
    background-color: var(--color-brand-subtle);
  }

  .palette__name {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    text-align: left;
    padding: var(--space-1) var(--space-2);
    font-size: var(--text-sm);
    font-family: var(--font-mono, monospace);
    color: var(--color-text-primary);
    background: none;
    border: none;
    cursor: pointer;
  }

  .palette__detail {
    border-top: 1px solid var(--color-border);
    padding-top: var(--space-3);
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .palette__detail-title {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    margin: 0;
  }

  .palette__detail-summary {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    margin: 0;
  }

  .palette__detail-heading {
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
    margin: var(--space-1) 0 0 0;
  }

  .palette__detail-list {
    margin: 0;
    padding-left: var(--space-4);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .palette__template {
    margin: 0;
    padding: var(--space-2);
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-sm);
    font-size: var(--text-xs);
    white-space: pre-wrap;
    overflow-x: auto;
  }
</style>
