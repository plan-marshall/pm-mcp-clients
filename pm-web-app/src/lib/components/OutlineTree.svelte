<script module lang="ts">
  /** The tone of a status word, as `StatusLabel` draws it. */
  export type OutlineTone = 'neutral' | 'running' | 'attention' | 'danger' | 'success';

  /** A status word shown on a row through the app's `StatusLabel`. */
  export interface OutlineTreeStatus {
    tone: OutlineTone;
    label: string;
  }

  /**
   * One row of the outline tree.
   *
   * The outline is the text equivalent of a flow (design: `components.adoc`, `outline-tree`): a
   * real tree of `treeitem` rows, each carrying its `aria-level`, `aria-expanded` where it opens,
   * and `aria-current` on the selected row. Every text is rendered through `{expression}`; the
   * component never writes a user-facing literal.
   */
  export interface OutlineTreeRow {
    /** The stable id the tree tracks expansion and focus by. */
    id: string;
    /** The row's visible text. */
    label: string;
    /** A workflow icon id shown before the label. */
    iconId?: string;
    /** A UI icon name shown after the label (the plan node's state glyph). */
    glyph?: string;
    /** The state glyph's test id. */
    glyphTestid?: string;
    /** A status word with its tone, drawn through `StatusLabel`. */
    status?: OutlineTreeStatus;
    /** Secondary text after the label (a state word, a role line). */
    secondary?: string;
    /** A duration text after the label. */
    duration?: string;
    /** A note after the status (an off-track signal). */
    note?: string;
    /** The source line the row stands for; drawn muted when positive. */
    line?: number;
    /** Whether the row is a link-like row (a call) that Enter and click open. */
    link?: boolean;
    /** Whether the row stands for a step the process did not take (muted). */
    notTaken?: boolean;
    /** The finding's rule; drawn with a `✗` before the label so the mark is never colour alone. */
    finding?: string;
    /** Whether the row starts open; a row with children opens by default. */
    defaultExpanded?: boolean;
    /** The row's test id. */
    testid?: string;
    /** The row's children. */
    children?: OutlineTreeRow[];
  }
</script>

<script lang="ts">
  import Icon from './Icon.svelte';
  import WorkflowIcon from './WorkflowIcon.svelte';
  import StatusLabel from './StatusLabel.svelte';
  import { uniqueId } from '../utils/uniqueId';

  interface Props {
    /** The rows of the tree. */
    rows: OutlineTreeRow[];
    /** The tree's accessible name. */
    label: string;
    /** The id of the selected row (`aria-current="true"`). */
    selectedId?: string | null;
    /** Called when a row is chosen (click, or Enter on a row that is no link). */
    onSelect?: (row: OutlineTreeRow) => void;
    /** Called when a link row is followed (click, or Enter on a call). */
    onActivate?: (row: OutlineTreeRow) => void;
  }

  let { rows, label, selectedId = null, onSelect, onActivate }: Props = $props();

  interface VisibleRow {
    row: OutlineTreeRow;
    level: number;
    parentId: string | null;
    hasChildren: boolean;
    expanded: boolean;
  }

  /** The rows whose expansion the operator toggled; a row not listed follows its default. */
  let toggled = $state<Record<string, boolean>>({});
  /** The row the keyboard focus rests on. */
  let focusedId = $state<string | null>(null);
  /** The tree element, for moving the focus to a row. */
  let treeElement = $state<HTMLUListElement | null>(null);
  /** The prefix of the row labels' ids, unique to this tree instance. */
  const labelPrefix = uniqueId('outline');

  /**
   * @param id a row's id
   * @returns the id of the row's own label element, which names its treeitem
   */
  function labelElementId(id: string): string {
    return `${labelPrefix}-label-${encodeURIComponent(id)}`;
  }

  /**
   * @param id a row's id
   * @returns the id of the row's metadata element, which describes its treeitem
   */
  function metaElementId(id: string): string {
    return `${labelPrefix}-meta-${encodeURIComponent(id)}`;
  }

  /**
   * @param row a row
   * @returns whether the row's children are open
   */
  function isExpanded(row: OutlineTreeRow): boolean {
    return toggled[row.id] ?? row.defaultExpanded ?? true;
  }

  /**
   * @param id the row's id
   * @param value whether the row is open
   */
  function setExpanded(id: string, value: boolean): void {
    toggled = { ...toggled, [id]: value };
  }

  /** The rows the tree currently shows, in document order, each with its level. */
  let visible = $derived.by<VisibleRow[]>(() => {
    const found: VisibleRow[] = [];
    const walk = (items: OutlineTreeRow[], level: number, parentId: string | null): void => {
      for (const row of items) {
        const hasChildren = (row.children?.length ?? 0) > 0;
        const expanded = hasChildren && isExpanded(row);
        found.push({ row, level, parentId, hasChildren, expanded });
        if (expanded && row.children) {
          walk(row.children, level + 1, row.id);
        }
      }
    };
    walk(rows, 1, null);
    return found;
  });

  /** The row that holds the tree's single Tab stop. */
  let activeId = $derived.by<string | null>(() => {
    if (focusedId !== null && visible.some((item) => item.row.id === focusedId)) {
      return focusedId;
    }
    if (selectedId !== null && visible.some((item) => item.row.id === selectedId)) {
      return selectedId;
    }
    return visible[0]?.row.id ?? null;
  });

  /**
   * @param id the row's id
   * @returns the row's element, when it is drawn
   */
  function rowElement(id: string): HTMLElement | null {
    if (!treeElement) return null;
    return (
      Array.from(treeElement.querySelectorAll<HTMLElement>('[role="treeitem"]')).find(
        (element) => element.dataset.outlineId === id,
      ) ?? null
    );
  }

  /**
   * @param id the row to focus
   */
  function focusRow(id: string | null | undefined): void {
    if (!id) return;
    focusedId = id;
    rowElement(id)?.focus();
  }

  /**
   * @param row the row to choose or follow
   */
  function activate(row: OutlineTreeRow): void {
    if (row.link) {
      onActivate?.(row);
    } else {
      onSelect?.(row);
    }
  }

  /**
   * @param row the row the operator clicked or activated
   */
  function choose(row: OutlineTreeRow): void {
    focusRow(row.id);
    activate(row);
  }

  /**
   * Opens the rows that enclose a row, so the row is drawn (the plan view's jump to now).
   *
   * @param id the row's id
   */
  export function reveal(id: string): void {
    const next: Record<string, boolean> = { ...toggled };
    const walk = (items: OutlineTreeRow[], ancestors: string[]): boolean => {
      for (const row of items) {
        if (row.id === id) {
          for (const ancestor of ancestors) {
            next[ancestor] = true;
          }
          return true;
        }
        if (row.children && walk(row.children, [...ancestors, row.id])) {
          return true;
        }
      }
      return false;
    };
    if (walk(rows, [])) {
      toggled = next;
    }
  }

  /**
   * @param row the row whose children are opened or closed
   */
  function toggle(row: OutlineTreeRow): void {
    setExpanded(row.id, !isExpanded(row));
    if (
      focusedId !== null &&
      focusedId !== row.id &&
      !visible.some((item) => item.row.id === focusedId)
    ) {
      focusRow(row.id);
    }
  }

  /**
   * Walks the visible rows with the tree keys: arrows move and open or close, Home and End jump,
   * Enter chooses a row or follows a call's link.
   *
   * @param event the key press inside the tree
   */
  function onKeydown(event: KeyboardEvent): void {
    // Modified keys belong to the browser, the screen reader or the view's own shortcut
    // (Alt+Left is unbound, Alt+O switches the view): the tree's keys act on the bare key only.
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    const target = (event.target as HTMLElement | null)?.closest<HTMLElement>('[role="treeitem"]');
    const currentId = target?.dataset.outlineId ?? activeId;
    if (currentId === null || currentId === undefined) return;
    const items = visible;
    const index = items.findIndex((item) => item.row.id === currentId);
    const current = items[index];
    if (!current) return;
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        focusRow(items[Math.min(index + 1, items.length - 1)]?.row.id);
        return;
      case 'ArrowUp':
        event.preventDefault();
        focusRow(items[Math.max(index - 1, 0)]?.row.id);
        return;
      case 'Home':
        event.preventDefault();
        focusRow(items[0]?.row.id);
        return;
      case 'End':
        event.preventDefault();
        focusRow(items[items.length - 1]?.row.id);
        return;
      case 'ArrowRight':
        event.preventDefault();
        if (current.hasChildren && !current.expanded) {
          setExpanded(current.row.id, true);
        } else if (current.hasChildren && current.expanded) {
          const child = visible.find((item) => item.parentId === current.row.id);
          if (child) focusRow(child.row.id);
        }
        return;
      case 'ArrowLeft':
        event.preventDefault();
        if (current.hasChildren && current.expanded) {
          setExpanded(current.row.id, false);
        } else if (current.parentId !== null) {
          focusRow(current.parentId);
        }
        return;
      case 'Enter':
        event.preventDefault();
        activate(current.row);
        return;
      default:
        return;
    }
  }
</script>

<ul
  class="outline-tree"
  role="tree"
  aria-label={label}
  bind:this={treeElement}
>
  {@render renderRows(rows, 1)}
</ul>

{#snippet renderRows(items: OutlineTreeRow[], level: number)}
  {#each items as row (row.id)}
    {@const hasChildren = (row.children?.length ?? 0) > 0}
    {@const expanded = hasChildren && isExpanded(row)}
    <li
      class="outline-tree__item"
      class:outline-tree__item--not_taken={Boolean(row.notTaken)}
      role="treeitem"
      aria-level={level}
      aria-expanded={hasChildren ? expanded : undefined}
      aria-selected={selectedId === row.id}
      aria-current={selectedId === row.id ? 'true' : undefined}
      aria-labelledby={labelElementId(row.id)}
      aria-describedby={metaElementId(row.id)}
      tabindex={activeId === row.id ? 0 : -1}
      data-outline-id={row.id}
      data-testid={row.testid}
      onkeydown={(event) => {
        if ((event.target as HTMLElement).closest('[role="treeitem"]') !== event.currentTarget) {
          return;
        }
        onKeydown(event);
      }}
      onclick={(event) => {
        const target = event.target as HTMLElement;
        if (target.closest('[role="treeitem"]') !== event.currentTarget) {
          return;
        }
        if (hasChildren && target.closest('.outline-tree__chevron')) {
          focusRow(row.id);
          toggle(row);
          return;
        }
        choose(row);
      }}
    >
      <div
        class="outline-tree__row list-row"
        class:outline-tree__row--selected={selectedId === row.id}
        class:outline-tree__row--finding={Boolean(row.finding)}
        class:outline-tree__row--link={Boolean(row.link)}
        class:outline-tree__row--not_taken={Boolean(row.notTaken)}
      >
        {#if hasChildren}
          <span class="outline-tree__chevron" aria-hidden="true">{expanded ? '▾' : '▸'}</span>
        {:else}
          <span class="outline-tree__chevron outline-tree__chevron--leaf" aria-hidden="true"
          ></span>
        {/if}
        {#if row.iconId}
          <WorkflowIcon id={row.iconId} size={16} />
        {/if}
        <span
          class="outline-tree__label"
          class:outline-tree__label--link={Boolean(row.link)}
          id={labelElementId(row.id)}
        >
          {#if row.finding}<span class="outline-tree__finding">✗</span>{/if}
          {row.label}
        </span>
        <span class="outline-tree__meta" id={metaElementId(row.id)}>
          {#if row.glyph}
            <span class="outline-tree__glyph" data-testid={row.glyphTestid}
              ><Icon name={row.glyph} size={16} /></span
            >
          {/if}
          {#if row.finding}
            <span class="outline-tree__rule">{row.finding}</span>
          {/if}
          {#if row.line !== undefined && row.line > 0}
            <span class="outline-tree__line" aria-hidden="true">{row.line}</span>
          {/if}
          {#if row.secondary}
            <span class="outline-tree__secondary">{row.secondary}</span>
          {/if}
          {#if row.duration}
            <span class="outline-tree__duration">{row.duration}</span>
          {/if}
          {#if row.status}
            <StatusLabel tone={row.status.tone} label={row.status.label} />
          {/if}
          {#if row.note}
            <span class="outline-tree__note">{row.note}</span>
          {/if}
        </span>
      </div>
      {#if expanded && row.children}
        <ul class="outline-tree__group" role="group">
          {@render renderRows(row.children, level + 1)}
        </ul>
      {/if}
    </li>
  {/each}
{/snippet}

<style>
  .outline-tree,
  .outline-tree__group {
    list-style: none;
    margin: 0;
    padding: 0;
  }

  .outline-tree__group {
    padding-inline-start: var(--space-4);
  }

  .outline-tree__item:focus-visible > .outline-tree__row {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .outline-tree__row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    padding-inline: var(--space-2);
    border-inline-start: 3px solid transparent;
    cursor: pointer;
  }

  .outline-tree__row:hover {
    background-color: var(--color-bg-subtle);
  }

  .outline-tree__row--selected {
    background-color: var(--color-brand-subtle);
    border-inline-start-color: var(--color-brand);
  }

  .outline-tree__row--not_taken {
    color: var(--color-text-muted);
  }

  .outline-tree__row--finding {
    border-inline-start-color: var(--color-danger);
  }

  .outline-tree__chevron {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-inline-size: 24px;
    min-block-size: 24px;
    flex: 0 0 auto;
    color: var(--color-text-secondary);
  }

  .outline-tree__chevron--leaf {
    visibility: hidden;
  }

  .outline-tree__label {
    min-inline-size: 0;
    overflow-wrap: break-word;
  }

  .outline-tree__label--link {
    color: var(--color-brand);
  }

  .outline-tree__row--link:hover .outline-tree__label--link {
    text-decoration: underline;
  }

  .outline-tree__finding,
  .outline-tree__rule {
    color: var(--color-danger);
    flex: 0 0 auto;
  }

  .outline-tree__line,
  .outline-tree__secondary,
  .outline-tree__duration,
  .outline-tree__note {
    color: var(--color-text-secondary);
    font-size: var(--text-xs);
    flex: 0 0 auto;
  }

  .outline-tree__meta {
    display: contents;
  }

  .outline-tree__glyph {
    display: inline-flex;
    flex: 0 0 auto;
  }

  .outline-tree__line {
    margin-inline-start: auto;
  }

  @media (max-width: 767px) {
    .outline-tree__chevron {
      min-inline-size: 44px;
      min-block-size: 44px;
    }
  }
</style>
