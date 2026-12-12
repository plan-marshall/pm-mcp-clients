<script lang="ts">
  import { onMount } from 'svelte';
  import { runtimeStore } from '../stores/runtime';
  import { attentionStore } from '../stores/attention';
  import { t } from '../i18n';
  import { RAIL_GROUPS, BOTTOM_ITEMS, activeNavRoute, type ShellNavItem } from './nav';
  import { navItemHref, activateNavItem } from './navActions';
  import Dialog from '../components/Dialog.svelte';
  import Button from '../components/Button.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import Icon from '../components/Icon.svelte';
  import NavLink from '../components/NavLink.svelte';

  /**
   * The phone's bottom bar (UX-P-02): What waits, Running work, Decisions and "More".
   *
   * Below 768 px the rail has no room, so the destinations a person opens most stand at the foot
   * of the page; "More" opens a sheet with every destination, the same three groups the rail
   * carries. The reports moved into the sheet, so "More" carries their unread count; each item
   * keeps a visible label: a phone has no hover for a tooltip. The theme and language controls
   * live in the rail on a desktop and on the entry pages and the settings page on a phone; the
   * sheet carries neither, and a page with no destination carries no bar at all.
   */

  const active = $derived(activeNavRoute($runtimeStore.currentRoute));

  /** Whether the route's destination is one the sheet holds, so More stands selected for it. */
  const moreActive = $derived(!BOTTOM_ITEMS.some((item) => active === item.route));

  /** The same condition the rail uses: a destination is offered only where it can open. */
  const canNavigate = $derived(
    $runtimeStore.isPaired &&
      !$runtimeStore.isRevoked &&
      $runtimeStore.isOnboarded &&
      !($runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'),
  );

  /**
   * The count a destination carries, as the rail shows it at desktop width.
   *
   * @param item the destination
   * @returns the items that wait, the open decisions or the unread reports, or `0` for none
   */
  function countOf(item: ShellNavItem): number {
    if (item.count === 'attention') {
      return $attentionStore.total;
    }
    if (item.count === 'decisions') {
      return $runtimeStore.openDecisionsCount;
    }
    if (item.count === 'reports') {
      return $runtimeStore.unreadReportsCount;
    }
    return 0;
  }

  /**
   * The accessible name of the count the phone bar shows beside a label.
   *
   * @param item the destination
   * @param count the count it shows
   * @returns the catalogue text the badge carries
   */
  function countLabel(item: ShellNavItem, count: number): string {
    if (item.count === 'attention') {
      return $t('overview.needs.count', { count });
    }
    return item.count === 'decisions'
      ? $t('decisions.list.open', { count })
      : $t('report.list.unread', { count });
  }

  /** Whether the sheet of the remaining destinations is open. */
  let sheetOpen = $state(false);

  /** The shown route, so a change of page closes the sheet (a Back would leave it over it). */
  const currentRoute = $derived($runtimeStore.currentRoute);

  $effect(() => {
    void currentRoute;
    sheetOpen = false;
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

{#if canNavigate}
  <nav class="bottom-bar" data-testid="bottom-bar" aria-label={$t('web.frame.bottom.label')}>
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
        {#if countOf(item) > 0}
          <span class="bottom-bar__count" data-testid={`bottom-${item.id}-count`}>
            <CountBadge
              count={countOf(item)}
              attention={item.count === 'attention'}
              label={countLabel(item, countOf(item))}
            />
          </span>
        {/if}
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
      {#if $runtimeStore.unreadReportsCount > 0}
        <span class="bottom-bar__count" data-testid="bottom-more-count">
          <CountBadge
            count={$runtimeStore.unreadReportsCount}
            label={$t('report.list.unread', { count: $runtimeStore.unreadReportsCount })}
          />
        </span>
      {/if}
    </Button>
  </nav>

  <Dialog open={sheetOpen} title={$t('web.frame.bottom.title')} onClose={() => (sheetOpen = false)}>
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
    font-weight: 600;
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
      font-weight: 600;
    }

    .bottom-bar__label {
      max-inline-size: 100%;
      text-align: center;
      line-height: 1.2;
      hyphens: auto;
      overflow-wrap: break-word;
    }

    /* The desktop rail is hidden, so the phone carries the same counts beside the labels. */
    .bottom-bar__count {
      display: inline-flex;
    }
  }
</style>
