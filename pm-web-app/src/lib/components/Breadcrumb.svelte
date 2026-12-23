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
     * Whether the label is an identifier. Only an identifier is shortened in its middle on a phone:
     * a sentence a person reads is never cut, however long it is.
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
  import { onMount } from 'svelte';
  import { shortenMiddle } from '../utils/shortenMiddle';
  import KindMark from './KindMark.svelte';
  import SubjectMark from './SubjectMark.svelte';

  /**
   * The trail to the page a person stands on (VD-P-05, VD-S-03): links in
   * `--color-text-secondary`, the last segment in `--color-text-primary` and marked as the current
   * page.
   *
   * A phone has little room for the trail, so a segment that is longer than a row can hold is
   * shortened in its middle — the head names the kind, the tail tells two ids apart — while a
   * desktop draws every segment in full. A trail that still does not fit wraps rather than clipping
   * a word.
   *
   * The segment of a project or an epic carries its identity mark in place of the kind icon, and
   * the kind icon where the record carries no mark. The name follows the mark, so the mark is
   * decorative there.
   */
  export let crumbs: Crumb[] = [];
  /** The accessible name of the trail, from the view's catalogue key. */
  export let label: string;

  /** The longest segment a phone row keeps; the ellipsis is part of it. */
  const PHONE_MAX = 24;

  /** Whether the viewport is a phone, where the trail has one row. */
  let phone = false;

  onMount(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const query = window.matchMedia('(max-width: 767px)');
    phone = query.matches;
    const onChange = (event: MediaQueryListEvent): void => {
      phone = event.matches;
    };
    query.addEventListener('change', onChange);
    return () => query.removeEventListener('change', onChange);
  });

  /** The rows the trail draws; the shortening follows the viewport, so the template reads a value. */
  $: rows = crumbs.map((crumb, index) => {
    // Only an identifier the view classifies as such is shortened: a label is copy until the view
    // says otherwise, and copy is never cut — a catalogue label may be one long word.
    const shown = phone && crumb.id === true ? shortenMiddle(crumb.label, PHONE_MAX) : crumb.label;
    return {
      ...crumb,
      shown,
      shortened: shown !== crumb.label,
      current: index === crumbs.length - 1,
      leads: index < crumbs.length - 1 && crumb.href !== undefined,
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

<nav class="breadcrumb" data-testid="breadcrumb" aria-label={label}>
  <ol class="breadcrumb__list">
    {#each rows as row}
      <li class="breadcrumb__item">
        {#if row.leads}
          <!-- The shortened text is the visual form; the accessible name stays the whole label. -->
          <a
            class="breadcrumb__link"
            href={row.href}
            aria-label={row.shortened ? row.label : undefined}
            onclick={(e) => {
              if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
              if (row.onclick) {
                e.preventDefault();
                row.onclick();
              }
            }}>{@render mark(row)}{row.shown}</a
          >
        {:else if row.shortened}
          <span class="breadcrumb__current" aria-current={row.current ? 'page' : undefined}>
            {@render mark(row)}<span aria-hidden="true">{row.shown}</span><span class="sr-only"
              >{row.label}</span
            >
          </span>
        {:else}
          <span class="breadcrumb__current" aria-current={row.current ? 'page' : undefined}>
            {@render mark(row)}{row.label}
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
</style>
