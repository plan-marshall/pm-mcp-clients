<script lang="ts">
  import { onMount } from 'svelte';
  import { runtimeStore } from '../stores/runtime';
  import { t } from '../i18n';
  import {
    ALL_NAV_ITEMS,
    BOTTOM_ITEMS,
    RAIL_GROUPS,
    activeNavRoute,
    type ShellNavItem,
  } from './nav';
  import { pageLeadsOn } from './frame';
  import { navItemHref, activateNavItem } from './navActions';
  import Dialog from '../components/Dialog.svelte';
  import Button from '../components/Button.svelte';
  import Icon from '../components/Icon.svelte';
  import NavLink from '../components/NavLink.svelte';
  import NavCount from './NavCount.svelte';

  /**
   * The phone's bottom bar (UX-P-02): What waits, Running work, Decisions and "More".
   *
   * Below 768 px the rail has no room, so the destinations a person opens most stand at the foot
   * of the page; "More" opens a sheet with every destination, the same three groups the rail
   * carries, with their counts. The reports stand in the sheet, so "More" carries their unread
   * count; each item keeps a visible label: a phone has no hover for a tooltip. A page that leads
   * nowhere yet carries no bar at all.
   */

  const active = $derived(activeNavRoute($runtimeStore.currentRoute));

  /** Whether the route's destination is one the sheet holds, so More stands selected for it. */
  const moreActive = $derived(!BOTTOM_ITEMS.some((item) => active === item.route));

  /** The destination whose count More carries: the sheet holds it, the bar does not. */
  const REPORTS = ALL_NAV_ITEMS.find((item) => item.id === 'reports') as ShellNavItem;

  /** The shown route, so a change of page closes the sheet (a Back would leave it over it). */
  const currentRoute = $derived($runtimeStore.currentRoute);

  /** Whether the page carries the bar; the sheet closes with it and does not come back with it. */
  const leadsOn = $derived(pageLeadsOn($runtimeStore));

  /**
   * Whether the sheet of the remaining destinations is open. It is closed again by every change of
   * the route and of the bar itself: the value follows both, and More and Close write it between.
   */
  let sheetOpen = $derived.by(() => {
    void currentRoute;
    void leadsOn;
    return false;
  });

  // The sheet is the phone's; a window that grows past the breakpoint shows the rail instead, so
  // an open sheet would sit over a frame that no longer has the bar it came from.
  onMount(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const desktop = window.matchMedia('(min-width: 768px)');
    const closeOnDesktop = (): void => {
      if (desktop.matches) {
        sheetOpen = false;
      }
    };
    desktop.addEventListener('change', closeOnDesktop);
    return () => desktop.removeEventListener('change', closeOnDesktop);
  });

  /**
   * Opens a destination and closes the sheet.
   *
   * @param item the destination
   */
  function open(item: ShellNavItem): void {
    sheetOpen = false;
    activateNavItem(item);
  }
</script>

{#if leadsOn}
  <nav
    class="bottom-bar"
    data-testid="bottom-bar"
    data-shell-region
    aria-label={$t('web.frame.bottom.label')}
  >
    {#each BOTTOM_ITEMS as item (item.id)}
      <NavLink
        href={navItemHref(item)}
        class={active === item.route
          ? 'bottom-bar__item bottom-bar__item--active'
          : 'bottom-bar__item'}
        testId={`bottom-${item.id}`}
        current={active === item.route ? 'page' : undefined}
        onActivate={() => open(item)}
      >
        <Icon name={item.icon} size={20} />
        <span class="bottom-bar__label">{$t(item.labelKey)}</span>
        <NavCount {item} class="bottom-bar__count" testId={`bottom-${item.id}-count`} />
      </NavLink>
    {/each}

    <Button
      look="bare"
      class="bottom-bar__item {moreActive ? 'bottom-bar__item--active' : ''}"
      data-testid="bottom-more"
      aria-haspopup="dialog"
      aria-expanded={sheetOpen}
      aria-current={moreActive ? 'page' : undefined}
      onclick={() => (sheetOpen = true)}
    >
      <Icon name="act.more" size={20} />
      <span class="bottom-bar__label">{$t('web.frame.bottom.more')}</span>
      <NavCount item={REPORTS} class="bottom-bar__count" testId="bottom-more-count" />
    </Button>
  </nav>

  <Dialog
    open={sheetOpen}
    title={$t('web.frame.bottom.title')}
    closeLabel={$t('common.action.close')}
    onClose={() => (sheetOpen = false)}
  >
    <div class="bottom-sheet">
      {#each RAIL_GROUPS as group (group.id)}
        <section class="bottom-sheet__group" data-testid={`sheet-group-${group.id}`}>
          <h3 class="bottom-sheet__title">{$t(group.labelKey)}</h3>
          <ul class="bottom-sheet__list">
            {#each group.items as item (item.id)}
              <li>
                <NavLink
                  href={navItemHref(item)}
                  class="bottom-sheet__item"
                  testId={`sheet-${item.id}`}
                  current={active === item.route ? 'page' : undefined}
                  onActivate={() => open(item)}
                >
                  <Icon name={item.icon} size={20} />
                  <span>{$t(item.labelKey)}</span>
                  <NavCount {item} class="bottom-sheet__count" testId={`sheet-${item.id}-count`} />
                </NavLink>
              </li>
            {/each}
          </ul>
        </section>
      {/each}
    </div>
  </Dialog>
{/if}

<style>
  .bottom-bar {
    display: none;
  }

  .bottom-sheet {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .bottom-sheet__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .bottom-sheet__title {
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-muted);
  }

  .bottom-sheet__list {
    display: flex;
    flex-direction: column;
    gap: 1px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .bottom-sheet :global(.bottom-sheet__item) {
    box-sizing: border-box;
    display: flex;
    align-items: center;
    gap: var(--space-2);
    inline-size: 100%;
    min-block-size: 44px;
    padding: var(--space-1) var(--space-2);
    border-radius: var(--radius-sm);
    font-size: var(--text-base);
    color: var(--color-text-secondary);
    text-align: start;
    text-decoration: none;
  }

  .bottom-sheet :global(.bottom-sheet__count) {
    display: inline-flex;
    margin-inline-start: auto;
  }

  .bottom-sheet :global(.bottom-sheet__item:hover),
  .bottom-sheet :global(.bottom-sheet__item[aria-current='page']) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
    text-decoration: none;
  }

  @media (max-width: 767px) {
    .bottom-bar {
      position: sticky;
      inset-block-end: 0;
      z-index: var(--layer-bar);
      display: flex;
      align-items: stretch;
      justify-content: space-around;
      gap: 1px;
      padding-block: var(--space-1);
      padding-inline: var(--space-1);
      background-color: var(--color-bg-surface);
      border-block-start: 1px solid var(--color-border);
    }

    .bottom-bar :global(.bottom-bar__item) {
      box-sizing: border-box;
      display: inline-flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 2px;
      flex: 1 1 0;
      min-inline-size: 0;
      min-block-size: 44px;
      padding: var(--space-1);
      border-radius: var(--radius-sm);
      font-size: var(--text-xs);
      color: var(--color-text-secondary);
      text-decoration: none;
    }

    .bottom-bar :global(.bottom-bar__item:hover) {
      text-decoration: none;
    }

    .bottom-bar :global(.bottom-bar__item--active) {
      color: var(--color-brand);
      font-weight: var(--weight-semibold);
    }

    .bottom-bar__label {
      max-inline-size: 100%;
      text-align: center;
      line-height: 1.2;
      hyphens: none;
      overflow-wrap: normal;
    }

    /* The desktop rail is hidden, so the phone carries the same counts beside the labels. */
    .bottom-bar :global(.bottom-bar__count) {
      display: inline-flex;
    }
  }
</style>
