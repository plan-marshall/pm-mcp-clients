<script lang="ts">
  import { runtimeStore, openStartPage } from '../stores/runtime';
  import { t } from '../i18n';
  import { ALL_NAV_ITEMS, RAIL_GROUPS, activeNavRoute, type ShellNavItem } from './nav';
  import { pageLeadsOn } from './frame';
  import BrandMark from '../components/BrandMark.svelte';
  import Button from '../components/Button.svelte';
  import IconButton from '../components/IconButton.svelte';
  import NavLink from '../components/NavLink.svelte';
  import NavCount from './NavCount.svelte';
  import { navItemHref, activateNavItem } from './navActions';
  import Icon from '../components/Icon.svelte';
  import { mascotFiguresOnScreen } from '../components/MascotFigure.svelte';

  /**
   * The rail of the shell: the brand, the control that folds it, and the three groups of
   * destinations (README.adoc, The App Shell). It is as long as its destinations and fades into the
   * page below the last one; a page that leads nowhere yet has none.
   */
  interface Props {
    /** Whether the rail shows icons only. */
    collapsed: boolean;
    /** Reports the collapse the rail asks for. */
    onToggle: () => void;
  }

  let { collapsed, onToggle }: Props = $props();

  /**
   * Whether the bear of the rail may show (brand-mark-mascot.adoc, The Bear of the Rail): not on
   * the collapsed rail, and never beside a mascot figure, so a screen shows one mascot at most. The
   * stylesheet hides it in a window that is too low for it.
   */
  const showsBear = $derived(!collapsed && $mascotFiguresOnScreen === 0);

  /** The destination that stays selected for the shown route. */
  const active = $derived(activeNavRoute($runtimeStore.currentRoute));

  /** Returns the registry shortcut id for a rail item's `g 1`..`g 9` binding. */
  function navShortcutId(item: ShellNavItem): string | undefined {
    const index = ALL_NAV_ITEMS.indexOf(item);
    return index >= 0 && index < 9 ? `nav.lens.${index + 1}` : undefined;
  }
</script>

{#if pageLeadsOn($runtimeStore)}
  <nav
    class="nav-rail"
    class:nav-rail--collapsed={collapsed}
    class:nav-rail--bear={showsBear}
    data-testid="nav-rail"
    data-shell-region
    aria-label={$t('web.frame.rail.label')}
  >
    <div class="nav-rail__head">
      <Button
        look="bare"
        class="nav-rail__brand"
        aria-label={`${$t('web.frame.brand')} — ${$t('web.frame.home')}`}
        data-advisory={$t('web.frame.home.title')}
        data-testid="brand-home"
        onclick={() => void openStartPage()}
      >
        <BrandMark size={28} />
        <span class="nav-rail__title">{$t('web.frame.brand')}</span>
      </Button>
      <IconButton
        look="bare"
        class="nav-rail__fold"
        data-testid="rail-toggle"
        icon="act.rail"
        label={$t(collapsed ? 'web.frame.rail.expand' : 'web.frame.rail.collapse')}
        onclick={onToggle}
      />
    </div>

    <div class="nav-rail__groups">
      {#each RAIL_GROUPS as group (group.id)}
        <section class="nav-rail__group" data-testid={`rail-group-${group.id}`}>
          <h2 class="nav-rail__group-title" class:sr-only={collapsed}>{$t(group.labelKey)}</h2>
          <ul class="nav-rail__list">
            {#each group.items as item (item.id)}
              <li class="nav-rail__entry">
                <NavLink
                  href={navItemHref(item)}
                  class={active === item.route
                    ? 'nav-rail__item nav-rail__item--active'
                    : 'nav-rail__item'}
                  testId={item.testId}
                  shortcut={navShortcutId(item)}
                  current={active === item.route ? 'page' : undefined}
                  title={collapsed ? $t(item.labelKey) : undefined}
                  onActivate={() => activateNavItem(item)}
                >
                  <Icon name={item.icon} size={20} />
                  <span class="nav-rail__item-label">{$t(item.labelKey)}</span>
                  <NavCount {item} class="nav-rail__count" testId={`${item.testId}-count`} />
                </NavLink>
              </li>
            {/each}
          </ul>
        </section>
      {/each}
    </div>
  </nav>
{/if}

<style>
  /* As long as its destinations and never longer than the window, where its groups scroll. */
  .nav-rail {
    --rail-fade: 6rem;
    position: relative;
    display: flex;
    flex-direction: column;
    flex: 0 0 auto;
    align-self: flex-start;
    inline-size: 232px;
    max-block-size: 100%;
    padding: var(--space-3) var(--space-2) 0;
    gap: var(--space-4);
  }

  /* The ground and the line of the rail fade out at its end; the head and the groups stand on it. */
  .nav-rail::before {
    content: '';
    position: absolute;
    inset: 0;
    background-color: var(--color-bg-rail);
    border-inline-end: 1px solid var(--color-border);
    -webkit-mask-image: linear-gradient(
      to bottom,
      var(--color-text-primary) calc(100% - var(--rail-fade)),
      transparent
    );
    mask-image: linear-gradient(
      to bottom,
      var(--color-text-primary) calc(100% - var(--rail-fade)),
      transparent
    );
  }

  /* The room of the fade, right below the last destination, so it lies behind no label. */
  .nav-rail::after {
    content: '';
    flex: 0 0 var(--rail-fade);
    margin-block-start: calc(-1 * var(--space-4));
  }

  .nav-rail--collapsed {
    inline-size: 64px;
    padding-inline: var(--space-1);
  }

  .nav-rail__head {
    position: relative;
    display: flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-2);
    padding-inline-start: var(--space-2);
  }

  .nav-rail--collapsed .nav-rail__head {
    flex-direction: column;
    padding-inline: 0;
  }

  .nav-rail__head :global(.nav-rail__brand) {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    padding: var(--space-1) 0;
    color: var(--color-text-primary);
    border-radius: var(--radius-sm);
    text-align: start;
  }

  .nav-rail__head :global(.nav-rail__brand:hover .nav-rail__title) {
    text-decoration: underline;
  }

  .nav-rail__head :global(.nav-rail__fold) {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    inline-size: 32px;
    block-size: 32px;
    border-radius: var(--radius-sm);
    color: var(--color-text-secondary);
  }

  .nav-rail__head :global(.nav-rail__fold:hover) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .nav-rail__title {
    font-size: var(--text-base);
    font-weight: var(--weight-semibold);
    white-space: nowrap;
  }

  .nav-rail--collapsed .nav-rail__title {
    display: none;
  }

  /* Visually hidden, not display: none, so a collapsed entry keeps its destination name first. */
  .nav-rail--collapsed .nav-rail__item-label {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
    border: 0;
  }

  .nav-rail__groups {
    position: relative;
    display: flex;
    flex-direction: column;
    flex: 0 1 auto;
    gap: var(--space-4);
    overflow-x: hidden;
    overflow-y: auto;
  }

  .nav-rail__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .nav-rail__group-title {
    padding-inline: var(--space-2);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    letter-spacing: 0.02em;
    color: var(--color-text-muted);
  }

  .nav-rail__list {
    display: flex;
    flex-direction: column;
    gap: 1px;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .nav-rail__entry {
    position: relative;
    min-inline-size: 0;
  }

  .nav-rail__entry :global(.nav-rail__item) {
    box-sizing: border-box;
    display: flex;
    align-items: center;
    gap: var(--space-2);
    inline-size: 100%;
    min-block-size: 36px;
    padding: var(--space-1) var(--space-2);
    border-radius: var(--radius-sm);
    font-size: var(--text-base);
    color: var(--color-text-secondary);
    text-align: start;
    text-decoration: none;
  }

  .nav-rail__entry :global(.nav-rail__item:hover) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
    text-decoration: none;
  }

  .nav-rail__entry :global(.nav-rail__item--active) {
    background-color: var(--color-brand-subtle);
    color: var(--color-brand);
    font-weight: var(--weight-semibold);
  }

  .nav-rail__item-label {
    flex: 1 1 auto;
    min-inline-size: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .nav-rail--collapsed .nav-rail__entry :global(.nav-rail__item) {
    justify-content: center;
  }

  .nav-rail__entry :global(.nav-rail__count) {
    display: inline-flex;
    flex: 0 0 auto;
  }

  /*
   * The 64 px have no room for a count beside its icon: it stands in the entry's corner above the
   * icon, and the entry grows by the count's own 20 px, so a wide one such as "! 18" covers nothing.
   */
  .nav-rail--collapsed .nav-rail__entry :global(.nav-rail__item:has(.nav-rail__count)) {
    padding-block-start: calc(20px + var(--space-1));
  }

  .nav-rail--collapsed .nav-rail__entry :global(.nav-rail__count) {
    position: absolute;
    inset-block-start: 2px;
    inset-inline-end: 0;
  }

  /*
   * The bear closes the rail: the bust of the default marshal, as wide as the rail, stands in the
   * room of the fade. From the middle of the figure on it dissolves with the ground.
   */
  @media (min-height: 680px) {
    .nav-rail--bear {
      --rail-fade: 13rem;
    }

    .nav-rail--bear::after {
      margin-inline: calc(-1 * var(--space-2));
      background: image-set(
          url('../assets/mascot/mascot-source-bust-1x.webp') 1x,
          url('../assets/mascot/mascot-source-bust-2x.webp') 2x
        )
        bottom center / 100% auto no-repeat;
      opacity: 0.18;
      -webkit-mask-image: linear-gradient(to bottom, var(--color-text-primary) 55%, transparent);
      mask-image: linear-gradient(to bottom, var(--color-text-primary) 55%, transparent);
      pointer-events: none;
    }

    :global([data-theme='dark']) .nav-rail--bear::after {
      opacity: 0.12;
    }
  }

  @media (max-width: 767px) {
    /* The phone has no rail: the bottom bar carries the destinations. */
    .nav-rail {
      display: none;
    }
  }
</style>
