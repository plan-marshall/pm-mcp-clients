<script module lang="ts">
  /** One tab of the list: what it selects, what it says, and what it counts. */
  export interface TabItem {
    /** The id the view selects and the list reports. */
    id: string;
    /** The visible label, from the view's catalogue key. */
    label: string;
    /** The number the tab counts, drawn as a `CountBadge`; omitted when the tab counts nothing. */
    count?: number;
    /** The phrase that names the number for a screen reader, including the figure; e.g. "2 needs you". */
    countLabel?: string;
    /** Whether the number names something that waits for the operator. */
    attention?: boolean;
    /** The id of the panel the tab controls, when the view draws one. */
    panelId?: string;
    /** The id of the tab element itself, which the panel names as its `aria-labelledby`. */
    tabId?: string;
  }
</script>

<script lang="ts">
  import { afterUpdate, onMount } from 'svelte';
  import CountBadge from './CountBadge.svelte';
  import { scrollEdges } from '../utils/scrollEdges';

  /**
   * The underline tab list (VD-P-05, VD-S-03): the active tab carries the brand underline, the
   * others stay in text-secondary, and a tab that counts something carries its `CountBadge`.
   *
   * The keyboard belongs to the widget: the arrow keys move within the list and wrap at its ends,
   * Home and End jump to either end, and the tab a person lands on is the tab that selects — which
   * is the row of a tab list, where the panel follows the focus.
   *
   * The list stays on one line and scrolls sideways where its tabs do not fit; it shows no scroll
   * bar, so `scrollEdges` marks the edge behind which more tabs follow and the list fades there.
   */
  export let tabs: TabItem[] = [];
  /** The selected tab; a view that keeps the selection itself passes it and follows `onSelect`. */
  export let active: string | undefined = undefined;
  /** The accessible name of the list, from the view's catalogue key. */
  export let label: string;
  /** Reports the tab a person chose. */
  export let onSelect: (id: string) => void = () => {};

  /** The tab the list draws as selected; the prop wins whenever the view changes it. */
  let selected: string = active ?? tabs[0]?.id ?? '';
  /** The prop value the list has already followed, so its own selection is not undone. */
  let followed: string | undefined = active;

  $: if (active === undefined) {
    followed = undefined;
  } else if (active !== followed) {
    followed = active;
    selected = active;
  }

  // A view may fill its tabs after its fetch, or drop the one that was selected: the list then
  // takes the view's tab when it arrives, and otherwise selects its first tab instead of handing
  // every tab a `tabindex="-1"` and dying for the keyboard.
  $: if (!tabs.some((tab) => tab.id === selected)) {
    selected =
      active !== undefined && tabs.some((tab) => tab.id === active) ? active : (tabs[0]?.id ?? '');
  }

  /** The list's own element, for the keyboard to move within. */
  let host: HTMLDivElement | undefined = undefined;
  /** The selection and tab list last scrolled into view, so an unrelated update does not move it. */
  let scrolledFor = '';

  /** Scrolls the currently selected tab into view when the strip overflows. */
  function scrollActiveTabIntoView(): void {
    if (!host || host.scrollWidth <= host.clientWidth) return;
    const activeTab = host.querySelector<HTMLButtonElement>('[role="tab"][aria-selected="true"]');
    activeTab?.scrollIntoView?.({ block: 'nearest', inline: 'nearest' });
  }

  /**
   * Adjusts only the strip's horizontal scroll position so resize and font-load events never jump
   * ancestor containers or the page vertically via `scrollIntoView`.
   */
  function scrollActiveTabHorizontally(): void {
    if (!host || host.scrollWidth <= host.clientWidth) return;
    const activeTab = host.querySelector<HTMLButtonElement>('[role="tab"][aria-selected="true"]');
    if (!activeTab) return;
    const padding = Number.parseFloat(getComputedStyle(host).scrollPaddingInlineStart) || 0;
    const hostRect = host.getBoundingClientRect();
    const tabRect = activeTab.getBoundingClientRect();
    const visibleLeft = hostRect.left + padding;
    const visibleRight = hostRect.right - padding;
    if (tabRect.left < visibleLeft) {
      host.scrollLeft += tabRect.left - visibleLeft;
    } else if (tabRect.right > visibleRight) {
      host.scrollLeft += tabRect.right - visibleRight;
    }
  }

  // A one-line tab strip scrolls sideways: every selection change brings the selected tab into view
  // where the strip overflows.
  afterUpdate(() => {
    if (!host || host.scrollWidth <= host.clientWidth) return;
    const key = `${selected}|${tabs.map((tab) => tab.id).join(',')}`;
    if (key === scrolledFor) return;
    scrolledFor = key;
    scrollActiveTabIntoView();
  });

  // Also bring the active tab into view when the strip itself resizes (viewport change or late
  // font load) without a selection or tab-list change (D8b).
  onMount(() => {
    if (!host || typeof ResizeObserver === 'undefined') {
      return;
    }
    const observer = new ResizeObserver(() => {
      scrollActiveTabHorizontally();
    });
    observer.observe(host);
    document.fonts?.addEventListener('loadingdone', scrollActiveTabHorizontally);
    return () => {
      observer.disconnect();
      document.fonts?.removeEventListener('loadingdone', scrollActiveTabHorizontally);
    };
  });

  /** @param id the tab to select */
  function select(id: string): void {
    selected = id;
    onSelect(id);
  }

  /** @returns the tabs in document order, which is the order the keyboard walks */
  function tabElements(): HTMLButtonElement[] {
    return host ? Array.from(host.querySelectorAll<HTMLButtonElement>('[role="tab"]')) : [];
  }

  /** @param event the key press inside the list */
  function onKeydown(event: KeyboardEvent): void {
    const elements = tabElements();
    if (elements.length === 0) {
      return;
    }
    const target = (event.target as HTMLElement | null)?.closest('[role="tab"]');
    const current = target
      ? elements.indexOf(target as HTMLButtonElement)
      : elements.indexOf(document.activeElement as HTMLButtonElement);
    // A press on the list's own box — the gap between tabs, the bottom border — puts the focus on
    // the list, not on a tab, so the walk starts from the tab that is selected.
    const from =
      current >= 0
        ? current
        : Math.max(
            0,
            tabs.findIndex((tab) => tab.id === selected),
          );
    let next: number;
    switch (event.key) {
      case 'ArrowRight':
        next = (from + 1 + elements.length) % elements.length;
        break;
      case 'ArrowLeft':
        next = (from - 1 + elements.length) % elements.length;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = elements.length - 1;
        break;
      default:
        return;
    }
    event.preventDefault();
    elements[next]?.focus();
    const id = tabs[next]?.id;
    if (id !== undefined) {
      select(id);
    }
  }
</script>

<div
  class="tabs"
  role="tablist"
  aria-label={label}
  tabindex="-1"
  bind:this={host}
  on:keydown={onKeydown}
  {@attach scrollEdges}
>
  {#each tabs as tab (tab.id)}
    <button
      type="button"
      role="tab"
      class="tabs__tab"
      id={tab.tabId}
      class:tabs__tab--active={selected === tab.id}
      aria-selected={selected === tab.id}
      aria-controls={tab.panelId}
      tabindex={selected === tab.id ? 0 : -1}
      on:click={() => select(tab.id)}
    >
      <span class="tabs__label">{tab.label}</span>
      {#if tab.count !== undefined}
        <CountBadge count={tab.count} attention={tab.attention ?? false} label={tab.countLabel} />
      {/if}
    </button>
  {/each}
</div>

<style>
  .tabs {
    display: flex;
    flex: 0 0 auto;
    flex-wrap: nowrap;
    align-items: flex-end;
    gap: var(--space-4);
    padding: var(--space-1);
    scroll-padding-inline: var(--space-1);
    overflow-x: auto;
    scroll-snap-type: inline proximity;
    scrollbar-width: none;
    /* A tab is short: the fade towards hidden tabs is narrower than a block of text gets. */
    --scroll-fade-width: var(--space-6);
    border-block-end: 1px solid var(--color-border);
  }

  .tabs__tab {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-2) 0;
    border: none;
    border-block-end: 2px solid transparent;
    background: none;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    white-space: nowrap;
    scroll-snap-align: start;
    cursor: pointer;
  }

  .tabs__tab:hover {
    color: var(--color-text-primary);
  }

  .tabs__tab--active {
    border-block-end-color: var(--color-brand);
    color: var(--color-text-primary);
    font-weight: var(--weight-semibold);
  }

  /* A phone gets the 44 px target, as every control of the system does. */
  @media (max-width: 767px) {
    .tabs__tab {
      min-height: 44px;
    }
  }
</style>
