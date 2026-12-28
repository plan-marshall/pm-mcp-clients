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
  <div class="row-link__grid">
    <span class="row-link__main">
      <span class="row-link__head">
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
      </span>
      {#if tags}<span class="row-link__tags">{@render tags()}</span>{/if}
    </span>
    {#if detail}<span class="row-link__detail">{@render detail()}</span>{/if}
    {#if acts}<span class="row-link__acts">{@render acts()}</span>{/if}
  </div>
</div>

<style>
  /*
   * A row of 40 px, 32 px compact, and 44 px on a phone (components.adoc, States). It is one target:
   * the title's stretched target covers it, and the controls inside sit above that target.
   *
   * The row has one form at every width (components-tags.adoc, One Fixed Place): the kind mark and
   * the title lead, the tags follow on the same line and the acts end it. Where the title and the
   * tags do not fit one line, the title keeps the first line with the acts and the tags take the
   * line below, in their own order and flush to the same right end, so the state and its time stay
   * last and the state dots of a list keep one edge. The line breaks by what the row holds, not at
   * a width, so a row with room for both never turns round. The detail line runs below over the
   * whole width.
   *
   * The row carries the rule and no radius: a radius on the element with the rule bends the rule's
   * ends upwards. Its content is centred between the rule above and its own.
   */
  .row-link {
    position: relative;
    display: grid;
    align-content: center;
    container-type: inline-size;
    min-block-size: 40px;
    padding: var(--space-1) var(--space-2);
    border-block-end: 1px solid var(--color-border);
    color: var(--color-text-primary);
  }

  /* Only the row that opens an object is interactive: a block that opens nothing gets no lift. */
  .row-link--opens {
    cursor: pointer;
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
    border-radius: var(--radius-sm);
    box-shadow: var(--focus-ring);
  }

  .row-link--current {
    background-color: var(--color-brand-subtle);
  }

  .row-link--compact {
    min-block-size: 32px;
  }

  /* The compact row's first line: 32 px less the row's own padding. */
  .row-link--compact .row-link__head,
  .row-link--compact .row-link__acts {
    min-block-size: var(--space-6);
  }

  .row-link__grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    grid-template-areas: 'main acts';
    align-items: start;
    column-gap: var(--space-2);
    row-gap: var(--space-1);
  }

  /* The title's piece and the tags share a line while both fit, and part where they do not. */
  .row-link__main {
    grid-area: main;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    column-gap: var(--space-2);
    row-gap: var(--space-1);
    min-inline-size: 0;
  }

  /*
   * The kind mark and the title never part. The piece asks for the title's whole width, so the
   * tags give way to the line below before a letter of the title does; a title longer than the
   * row wraps there.
   */
  .row-link__head {
    display: flex;
    flex: 0 1 auto;
    flex-wrap: nowrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    min-block-size: var(--space-8);
  }

  .row-link__kind {
    display: inline-flex;
    flex: 0 0 auto;
  }

  /* The title leads the row and is never cut: a long one wraps inside the row. */
  .row-link__title {
    min-inline-size: 0;
    overflow-wrap: anywhere;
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
    display: inline-flex;
    flex: 0 1 auto;
    flex-wrap: wrap;
    justify-content: flex-end;
    align-items: center;
    margin-inline-start: auto;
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
   * layer is written here; the layer tokens are owned elsewhere. The slot has the height of the
   * row's first line, so the acts and the title stand on one axis also where the tags took a line
   * of their own.
   */
  .row-link__acts {
    grid-area: acts;
    justify-self: end;
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    flex: 0 0 auto;
    min-block-size: var(--space-8);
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

    .row-link .row-link__head,
    .row-link .row-link__acts {
      min-block-size: calc(var(--space-8) + var(--space-1));
    }
  }
</style>
