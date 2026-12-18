<script lang="ts">
  import type { Snippet } from 'svelte';
  import { isAppPath } from './Link.svelte';

  /**
   * A row that opens the object it stands for: its title is the link and the link's target is
   * stretched over the whole row, so the row takes the hover, the pointer and the focus ring and a
   * click anywhere opens the object.
   *
   * The controls inside the row — its `RowMenu`, a favourite `Toggle`, a copy `Chip` — lie above the
   * link as targets of their own and never open it. The selected row of a list carries
   * `aria-current="page"` on the title anchor — never on the wrapper, where no assistive technology
   * would read the link as current — and the brand-subtle ground. A second line (`detail`) takes the
   * row's whole width below the title, for the path, the since and what the row blocks.
   *
   * `href` is guarded by the exported `isAppPath` of `Link.svelte`: an address that is not a path of
   * the app draws the title as text, never as an anchor. The controls are stacked above the stretched
   * target by their own positioned box, not by a numeric layer: the layer tokens are theirs to come.
   */
  interface Props {
    /** The place the row opens. */
    href: string;
    /** The row's title, which is the link's text. */
    title: string;
    /** Whether this is the selected row of a list. */
    current?: boolean;
    /** The row's compact height, 32 px instead of 40 px. */
    compact?: boolean;
    /** The row's kind mark, first. */
    kind?: Snippet;
    /** The detail line: a chip, a phase, a state, a time. */
    tags?: Snippet;
    /** The row's acts, the last element of its first line. */
    acts?: Snippet;
    /** The second line: the path, since and what the row blocks, below the first line. */
    detail?: Snippet;
  }

  let { href, title, current = false, compact = false, kind, tags, acts, detail }: Props = $props();

  /** The address that was checked and is rendered, without the white space around it. */
  const address = $derived(href.trim());
  const opens = $derived(isAppPath(address));
</script>

<div
  class="row-link"
  class:row-link--opens={opens}
  class:row-link--current={current}
  class:row-link--compact={compact}
>
  <div class="row-link__grid" class:row-link__grid--kind={Boolean(kind)}>
    {#if kind}<span class="row-link__kind">{@render kind()}</span>{/if}
    {#if opens}
      <a
        class="row-link__title"
        href={address}
        aria-current={current ? 'page' : undefined}>{title}</a
      >
    {:else}
      <span class="row-link__title">{title}</span>
    {/if}
    {#if tags}<span class="row-link__tags">{@render tags()}</span>{/if}
    {#if detail}<span class="row-link__detail">{@render detail()}</span>{/if}
    {#if acts}<span class="row-link__acts">{@render acts()}</span>{/if}
  </div>
</div>

<style>
  /*
   * A row of 40 px, 32 px compact, and 44 px on a phone (components.adoc, States). It is one target:
   * the title's stretched target covers it, and the controls inside sit above that target.
   *
   * The row's first line is kind mark, title, tags and the acts, the acts always the last element
   * at the row's right end; the detail line runs below them over the whole width. The row is its
   * own container, so a narrow row (a column, a list beside an open object) moves the tags onto a
   * line of their own instead of letting the acts fall onto a line under the tags.
   */
  .row-link {
    position: relative;
    display: block;
    container-type: inline-size;
    min-block-size: 40px;
    padding: var(--space-1) var(--space-2);
    border-block-end: 1px solid var(--color-border);
    border-radius: var(--radius-sm);
    color: var(--color-text-primary);
  }

  /* Only the row that opens an object is interactive: a block that opens nothing gets no lift. */
  .row-link--opens {
    cursor: pointer;
  }

  /*
   * A row whose menu is open is lifted above the rows after it. The row is a stacking context of
   * its own through `container-type: inline-size`, so without the lift the open menu paints only
   * inside its row and a later row covers it; the layer token keeps the menu on its own layer,
   * above the sticky chrome and below toast and dialog, and only while its trigger is expanded.
   */
  .row-link:has([aria-haspopup='menu'][aria-expanded='true']) {
    z-index: var(--layer-menu);
  }

  /* A table cell already carries the table's own rule; a RowLink inside one draws no second rule. */
  :global(.data-table) .row-link {
    border-block-end: 0;
  }

  /* A hover never replaces the selected row's ground: the selection stays visible under the pointer. */
  .row-link--opens:not(.row-link--current):hover {
    background-color: var(--color-bg-subtle);
  }

  /* The whole row carries the ring while its title anchor has the keyboard's focus. A mouse click
     into a nested control does not ring the row, so the anchor's own ring is never doubled. */
  .row-link:has(a:focus-visible) {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .row-link--current {
    background-color: var(--color-brand-subtle);
  }

  .row-link--compact {
    min-block-size: 32px;
  }

  .row-link__grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto auto;
    grid-template-areas: 'title tags acts';
    align-items: center;
    column-gap: var(--space-2);
    row-gap: var(--space-1);
  }

  .row-link__grid--kind {
    grid-template-columns: auto minmax(0, 1fr) auto auto;
    grid-template-areas: 'kind title tags acts';
  }

  /*
   * A narrow row keeps its kind mark, title and acts on the first line and gives the tags a line of
   * their own, flush to the row's right end: the acts never wrap below the tags and the state slot
   * keeps one place in every row of the list.
   */
  @container (max-width: 48rem) {
    .row-link__grid {
      grid-template-columns: minmax(0, 1fr) auto;
      grid-template-areas:
        'title acts'
        'tags tags';
    }

    .row-link__grid--kind {
      grid-template-columns: auto minmax(0, 1fr) auto;
      grid-template-areas:
        'kind title acts'
        'tags tags tags';
    }
  }

  .row-link__kind {
    grid-area: kind;
    display: inline-flex;
  }

  /* The title is one line of the fixed-height row: a long one is cut, never wrapped into a taller row. */
  .row-link__title {
    grid-area: title;
    min-inline-size: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: inherit;
    text-decoration: none;
  }

  /* The title's target, stretched over the whole row; a row that opens nothing has none. */
  a.row-link__title::after {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: var(--radius-sm);
  }

  .row-link__tags {
    grid-area: tags;
    display: inline-flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    color: var(--color-text-secondary);
  }

  /*
   * A copy chip stands in the row's tags slot with a box of its own above the stretched target, so a
   * click on it copies instead of opening the row.
   */
  .row-link__tags :global(.chip) {
    position: relative;
  }

  /* Another link in the tags slot (a pull request chip) is a target of its own above the row's. */
  .row-link__tags :global(a) {
    position: relative;
  }

  /*
   * The controls lie above the link's stretched target: a positioned box paints after the target in
   * document order, so the row menu, the favourite and the chip stay targets of their own. No numeric
   * layer is written here; the layer tokens are owned elsewhere.
   */
  .row-link__acts {
    grid-area: acts;
    justify-self: end;
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    flex: 0 0 auto;
  }

  /*
   * The second line runs over the row's whole width, so it sits below the first line and never
   * squeezes the title: the first line keeps its fixed height and the row grows by this line alone.
   * It is text, not a control, so the stretched title target stays the only target of the row.
   */
  .row-link__detail {
    grid-column: 1 / -1;
    min-inline-size: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  @media (max-width: 767px) {
    .row-link {
      min-block-size: 44px;
    }
  }
</style>
