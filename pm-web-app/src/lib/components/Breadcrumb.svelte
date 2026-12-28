<script module lang="ts">
  import type { IdentityMarkRecord } from '../api/client';
  import type { Kind } from './KindMark.svelte';

  /** One segment of the trail: what it says and where it leads, when it leads anywhere. */
  export interface Crumb {
    /** The visible segment, from the view's catalogue key or a formatted id. */
    label: string;
    /** The address the segment leads to; the last segment carries none. */
    href?: string;
    /**
     * Whether the label is an identifier. Where a phone has no room for it, an identifier is
     * shortened in its middle and a title at its end.
     */
    id?: boolean;
    /** The kind of the object, for the KindMark. */
    kind?: Kind;
    /** The identity mark of the project or the epic the segment names; it replaces the kind icon. */
    mark?: IdentityMarkRecord | null;
    /** For an epic's segment: the mark of its project, the tile behind the epic's. */
    projectMark?: IdentityMarkRecord | null;
    /** An optional action when the segment is clicked (e.g. pushState). */
    onclick?: () => void;
  }
</script>

<script lang="ts">
  import KindMark from './KindMark.svelte';
  import SubjectMark from './SubjectMark.svelte';

  /**
   * The trail to the page a person stands on (VD-P-05, VD-S-03): links in
   * `--color-text-secondary`, the last segment in `--color-text-primary` and marked as the current
   * page.
   *
   * A phone has one row for the trail (WR2-038): the page itself and the way up to the segment
   * above it, whose mark stands for its name. A word the row cannot hold ends with an ellipsis; an
   * identifier gives way in its middle, since its head names the kind and its tail tells two apart.
   * A wider window draws every segment in full and wraps rather than clipping a word.
   *
   * The segment of a project or an epic carries its identity mark in place of the kind icon, and
   * the kind icon where the record carries no mark. The name follows the mark, so the mark is
   * decorative there.
   */
  export let crumbs: Crumb[] = [];
  /** The accessible name of the trail, from the view's catalogue key. */
  export let label: string;

  /** An identifier longer than this is split, so its tail stays while its head gives way. */
  const SPLIT_FROM = 24;
  /** The characters of the tail that tell two identifiers apart. */
  const TAIL = 8;

  /** The rows the trail draws, each with its place in the phone's one row. */
  $: rows = crumbs.map((crumb, index) => {
    const last = crumbs.length - 1;
    const leads = index < last && crumb.href !== undefined;
    const above = index === last - 1 && leads;
    return {
      ...crumb,
      tail: crumb.id === true && crumb.label.length > SPLIT_FROM ? crumb.label.slice(-TAIL) : '',
      current: index === last,
      leads,
      /** On a phone the segment above the page leads up, by its mark where it has one. */
      up: above && crumb.kind !== undefined,
      /** A phone leaves out what is neither the page nor the way up from it. */
      far: index < last && !above,
    };
  });
</script>

{#snippet mark(row: Crumb)}
  {#if row.kind === 'project' || row.kind === 'epic'}
    <SubjectMark kind={row.kind} mark={row.mark} projectMark={row.projectMark} decorative />
  {:else if row.kind}
    <KindMark kind={row.kind} wordHidden />
  {/if}
{/snippet}

<!-- A split identifier is a picture of the label; its name stays the whole label. -->
{#snippet text(row: Crumb & { tail: string })}
  {#if row.tail}
    <span class="breadcrumb__text breadcrumb__text--split" aria-hidden="true"
      ><span class="breadcrumb__head">{row.label.slice(0, -TAIL)}</span><span
        class="breadcrumb__tail">{row.tail}</span
      ></span
    ><span class="sr-only">{row.label}</span>
  {:else}
    <span class="breadcrumb__text">{row.label}</span>
  {/if}
{/snippet}

<nav class="breadcrumb" data-testid="breadcrumb" aria-label={label}>
  <ol class="breadcrumb__list">
    {#each rows as row, index (index)}
      <li
        class="breadcrumb__item"
        class:breadcrumb__item--up={row.up}
        class:breadcrumb__item--far={row.far}
      >
        {#if row.leads}
          <a
            class="breadcrumb__link"
            href={row.href}
            onclick={(e) => {
              if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
              if (row.onclick) {
                e.preventDefault();
                row.onclick();
              }
            }}>{@render mark(row)}{@render text(row)}</a
          >
        {:else}
          <span class="breadcrumb__current" aria-current={row.current ? 'page' : undefined}>
            {@render mark(row)}{@render text(row)}
          </span>
        {/if}
      </li>
    {/each}
  </ol>
</nav>

<style>
  .breadcrumb__list {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin: 0;
    padding: 0;
    list-style: none;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  .breadcrumb__item {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  .breadcrumb__item + .breadcrumb__item::before {
    content: '/';
    color: var(--color-text-muted);
  }

  .breadcrumb__link,
  .breadcrumb__current {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
  }

  .breadcrumb__link {
    color: var(--color-text-secondary);
    text-decoration: none;
  }

  .breadcrumb__link:hover {
    color: var(--color-text-primary);
    text-decoration: underline;
  }

  .breadcrumb__current {
    color: var(--color-text-primary);
  }

  @media (max-width: 767px) {
    .breadcrumb__list {
      flex-wrap: nowrap;
    }

    .breadcrumb__item--far {
      display: none;
    }

    .breadcrumb__item--far + .breadcrumb__item::before {
      content: none;
    }

    .breadcrumb__item--up {
      flex: none;
    }

    .breadcrumb__link,
    .breadcrumb__current {
      min-inline-size: 0;
    }

    .breadcrumb__text,
    .breadcrumb__head {
      min-inline-size: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .breadcrumb__text--split {
      display: flex;
    }

    .breadcrumb__tail {
      flex: none;
    }

    /* The mark stands for the name; the name stays the link's. */
    .breadcrumb__item--up .breadcrumb__text {
      position: absolute;
      inline-size: 1px;
      block-size: 1px;
      clip-path: inset(50%);
    }

    /* The mark alone is a small target: the link answers in the 44 px around it. */
    .breadcrumb__item--up .breadcrumb__link {
      position: relative;
    }

    .breadcrumb__item--up .breadcrumb__link::after {
      content: '';
      position: absolute;
      inset-block-start: 50%;
      inset-inline-start: 50%;
      inline-size: 44px;
      block-size: 44px;
      transform: translate(-50%, -50%);
    }
  }
</style>
