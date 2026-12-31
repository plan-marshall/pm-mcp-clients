<script module lang="ts">
  /** One column of the table's spec: its id, its heading, its fixed width, its alignment. */
  export interface DataTableColumn {
    /** The column's id; a row carries its cell text under this key. */
    id: string;
    /** The heading of the column, from the view's catalogue key. */
    header: string;
    /** The fixed width of the column, as a CSS length (`16rem`, `20%`). */
    width: string;
    /** A number column: its cells are right-aligned and set in tabular figures. */
    numeric?: boolean;
  }

  /** One row of the table: what identifies it and the text of each of its cells. */
  export interface DataTableRow {
    /** What identifies the row, reported by the row menu. */
    id: string;
    /** The row's text per column id. */
    cells: Record<string, string>;
  }
</script>

<script lang="ts">
  import IconButton from './IconButton.svelte';

  /**
   * The table of the design system (VD-P-05, VD-S-04): every column takes the fixed width its spec
   * names, a number column is right-aligned in tabular figures, the head stays in place while the
   * rows scroll under it, a row is 40 px high (32 px in the compact density), the row menu stands in
   * the last column, and a table without rows draws the empty slot its view fills.
   *
   * Every cell is a text sink: the view hands in text it already formatted, so no value of the
   * runtime or of a model can reach the DOM as markup.
   */
  export let columns: DataTableColumn[] = [];
  export let rows: DataTableRow[] = [];
  /** The accessible name of the table, from the view's catalogue key. */
  export let label: string;
  /** The compact density, for a row of 32 px instead of 40 px. */
  export let compact = false;
  /**
   * The accessible name of the row menu. A table whose view names no menu draws none, so a view
   * that has no act per row keeps the last column for its data.
   */
  export let menuLabel: string | undefined = undefined;
  /**
   * Whether the rows turn into small blocks where the table's own place is narrower than its
   * columns: each cell then stands on a line of its own behind the heading of its column, so no
   * column is cut off and nothing scrolls sideways (WCAG 1.4.10).
   */
  export let stack = false;
  /** Reports the row whose menu was opened. */
  export let onMenu: (rowId: string) => void = () => {};

  /** The columns the body spans: the spec's own plus the menu's, where the view names one. */
  $: columnCount = columns.length + (menuLabel ? 1 : 0);

  /**
   * @param row one row of the table
   * @returns the accessible name of that row's menu, which carries the row's first cell so a reader
   *          can tell two menus apart before opening either
   */
  function menuNameOf(row: DataTableRow): string {
    const first = columns[0];
    const identifying = first ? (row.cells[first.id] ?? '').trim() : '';
    return identifying ? `${menuLabel ?? ''}: ${identifying}` : (menuLabel ?? '');
  }
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<!-- The scroll area of a wide table must be a keyboard stop of its own (WCAG 2.1.1; axe's
     scrollable-region-focusable): a person who cannot use a pointer scrolls it with the keys. It
     is a named region so that stop is announced as the table's own scroll area, not as a nameless
     group in the middle of the page. -->
<div
  class="data-table__scroll"
  class:data-table__scroll--stack={stack}
  role="region"
  aria-label={label}
  tabindex="0"
>
  <table
    class="data-table"
    class:data-table--compact={compact}
    data-layout="fixed"
    data-stack={stack ? '' : undefined}
    data-density={compact ? 'compact' : 'default'}
    data-testid="data-table"
    aria-label={label}
  >
    <colgroup>
      {#each columns as column (column.id)}
        <col data-column={column.id} style={`width: ${column.width}`} />
      {/each}
      {#if menuLabel}
        <col class="data-table__menu-col" />
      {/if}
    </colgroup>
    <thead>
      <tr>
        {#each columns as column (column.id)}
          <th
            scope="col"
            data-align={column.numeric ? 'end' : 'start'}
            class:data-table__numeric={column.numeric}
          >
            {column.header}
          </th>
        {/each}
        {#if menuLabel}
          <th scope="col" class="data-table__menu-head"><span class="sr-only">{menuLabel}</span></th
          >
        {/if}
      </tr>
    </thead>
    <tbody>
      {#if rows.length === 0}
        <tr class="data-table__empty-row">
          <td class="data-table__empty" colspan={columnCount}>
            <slot name="empty" />
          </td>
        </tr>
      {:else}
        {#each rows as row (row.id)}
          <tr class="data-table__row" data-row={row.id}>
            {#each columns as column (column.id)}
              <td
                data-label={column.header}
                data-align={column.numeric ? 'end' : 'start'}
                class:data-table__numeric={column.numeric}
              >
                {row.cells[column.id] ?? ''}
              </td>
            {/each}
            {#if menuLabel}
              <td class="data-table__menu">
                <IconButton
                  icon="act.more"
                  size="sm"
                  label={menuNameOf(row)}
                  on:click={() => onMenu(row.id)}
                />
              </td>
            {/if}
          </tr>
        {/each}
      {/if}
    </tbody>
  </table>
</div>

<style>
  /* A wide table scrolls inside its own wrapper; the page itself never scrolls sideways. */
  .data-table__scroll {
    max-inline-size: 100%;
    /* A scroll container on both axes, so the head that sticks at the top of it stays in place
       while the rows scroll under it. */
    max-block-size: 70vh;
    overflow: auto;
  }

  /* A scroll area is a keyboard stop of its own: without one the region it scrolls is unreachable
     by a keyboard (WCAG 2.1.1, axe's scrollable-region-focusable), so it takes the focus ring the
     rest of the design system gives every control. */
  .data-table__scroll:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  /* A table that may stack answers to its own width, not to the window's: the same table is narrow
     in a card of two columns and wide in a card of the whole page. */
  .data-table__scroll--stack {
    container-type: inline-size;
  }

  /* Narrower than the columns need: every row is a block, every cell a line behind the heading of
     its column. The head row is taken out, because each cell carries its heading itself. */
  @container (width < 44rem) {
    .data-table[data-stack],
    .data-table[data-stack] tbody,
    .data-table[data-stack] tr,
    .data-table[data-stack] td {
      display: block;
    }

    .data-table[data-stack] {
      max-inline-size: 100%;
    }

    .data-table[data-stack] colgroup,
    .data-table[data-stack] thead {
      display: none;
    }

    .data-table[data-stack] tbody tr.data-table__row {
      padding-block: var(--space-2);
      border-block-end: 1px solid var(--color-border);
    }

    .data-table[data-stack] tbody tr.data-table__row td {
      display: grid;
      grid-template-columns: minmax(6rem, 40%) minmax(0, 1fr);
      column-gap: var(--space-3);
      block-size: auto;
      padding-block: var(--space-1);
      border-block-end: 0;
      text-align: start;
    }

    .data-table[data-stack] tbody tr.data-table__row td[data-label]::before {
      content: attr(data-label);
      color: var(--color-text-secondary);
      font-weight: var(--weight-medium);
    }
  }

  .data-table {
    /* The spec's widths are the column widths: the table takes the sum of its columns and never
       grows to the wrapper, so a declared 14rem is drawn at 14rem. */
    inline-size: 100%;
    max-inline-size: max-content;
    border-collapse: collapse;
    table-layout: fixed;
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  .data-table thead th {
    position: sticky;
    inset-block-start: 0;
    z-index: var(--layer-sticky);
    padding: var(--space-2) var(--space-3);
    border-block-end: 1px solid var(--color-border-strong);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-weight: var(--weight-semibold);
    text-align: start;
    white-space: nowrap;
  }

  .data-table tbody td {
    block-size: 40px;
    padding: var(--space-2) var(--space-3);
    border-block-end: 1px solid var(--color-border);
    overflow-wrap: anywhere;
    text-align: start;
  }

  /* The compact density of VD-P-05: a row of 32 px instead of 40 px. The vertical padding comes
     down with it, or the cell's own line and padding would keep every row above 32 px. */
  .data-table--compact tbody td {
    block-size: 32px;
    padding-block: var(--space-1);
  }

  /* A number is right-aligned and set in tabular figures, so a column of them lines up. */
  .data-table [data-align='end'] {
    text-align: end;
  }

  .data-table__numeric {
    font-variant-numeric: tabular-nums;
  }

  .data-table tbody tr:hover {
    background-color: var(--color-bg-subtle);
  }

  /* The column holds the row menu at every density: the 28 px control of a desktop, and the 44 px
     touch target a phone takes. */
  .data-table__menu-col,
  .data-table__menu-head {
    inline-size: calc(44px + var(--space-2) * 2);
  }

  /* From the tablet width up the control draws the word that names it beside the glyph, so the
     column is as wide as that control: 9rem holds "Row menu" and "Zeilenmenü" inside the cell. */
  @media (min-width: 768px) {
    .data-table__menu-col,
    .data-table__menu-head {
      inline-size: 9rem;
    }
  }

  .data-table tbody td.data-table__menu {
    padding-inline: var(--space-2);
    /* The control, not the cell's padding, decides the row: 28 px of control inside 40 px of row. */
    padding-block: 0;
    text-align: end;
  }

  /* An empty table says so in one cell that spans every column, and keeps no row height. */
  .data-table tbody tr.data-table__empty-row td {
    block-size: auto;
    padding: var(--space-6);
    border-block-end: 0;
    text-align: center;
  }

  .data-table tbody tr.data-table__empty-row:hover {
    background-color: transparent;
  }
</style>
