<script lang="ts">
  import { runtimeStore, openStartPage } from '../stores/runtime';
  import { attentionStore } from '../stores/attention';
  import { currentLocale, setLocale, t } from '../i18n';
  import { THEME_CHOICES, type ThemeChoice } from '../theme';
  import { RAIL_GROUPS, activeNavRoute, type ShellNavItem } from './nav';
  import BrandMark from '../components/BrandMark.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import NavLink from '../components/NavLink.svelte';
  import { navItemHref, activateNavItem } from './navActions';
  import Icon from '../components/Icon.svelte';
  import { mascotFiguresOnScreen } from '../components/MascotFigure.svelte';

  interface Props {
    /** Whether the rail shows icons only. */
    collapsed: boolean;
    /** Reports the collapse the rail asks for. */
    onToggle: () => void;
    /** The theme this browser chose. */
    themeChoice: ThemeChoice;
    /** Applies a theme the person picked. */
    onChooseTheme: (choice: ThemeChoice) => void;
  }

  let { collapsed, onToggle, themeChoice, onChooseTheme }: Props = $props();

  /**
   * The brand is inert while the app has no usable page to open.
   *
   * Before the machine is onboarded the onboarding fills the whole app (onboarding.adoc, Frame), so
   * the brand opens nothing either: the frame carries it, and no destination is offered yet.
   */
  const canGoHome = $derived(
    $runtimeStore.isPaired &&
      $runtimeStore.isOnboarded &&
      !$runtimeStore.isRevoked &&
      !($runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'),
  );

  /**
   * Whether the rail-foot bear may show (brand-mark-mascot.adoc, The Rail-Foot Bear): not on the
   * collapsed rail, and never beside a mascot figure, so a screen shows one mascot at most. The
   * stylesheet hides it where the free height below the last destination is too small.
   */
  const showsBear = $derived(!collapsed && $mascotFiguresOnScreen === 0);

  /** The destination that stays selected for the shown route. */
  const active = $derived(activeNavRoute($runtimeStore.currentRoute));

  /**
   * Whether the destinations may be opened.
   *
   * The onboarding shows itself until the machine is onboarded, and a browser that lost the
   * network listener waits on its own page: a destination there would only rewrite the address.
   */
  const canNavigate = $derived(
    $runtimeStore.isPaired &&
      !$runtimeStore.isRevoked &&
      $runtimeStore.isOnboarded &&
      !($runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'),
  );

  /**
   * The count a destination carries, or `0` when it carries none.
   *
   * The attention count is the list's own total, the figure the tab title and the tab icon read,
   * so the three never disagree.
   *
   * @param item the destination
   * @returns the items that wait, the open decisions or the unread reports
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
   * The accessible name of a destination's count.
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
</script>

<nav
  class="nav-rail"
  class:nav-rail--collapsed={collapsed}
  class:nav-rail--bear={showsBear}
  data-testid="nav-rail"
  aria-label={$t('web.frame.rail.label')}
>
  <div class="nav-rail__head">
    {#if canGoHome}
      <button
        type="button"
        class="nav-rail__brand"
        aria-label={`${$t('web.frame.brand')} — ${$t('web.frame.home')}`}
        data-advisory={$t('web.frame.home.title')}
        data-testid="brand-home"
        onclick={() => void openStartPage()}
      >
        <BrandMark size={28} />
        <span class="nav-rail__title">{$t('web.frame.brand')}</span>
      </button>
    {:else}
      <!-- Collapsed, the mark stands alone and carries the wordmark as its name; expanded, the
           visible wordmark beside it names the brand and the mark stays decorative. -->
      <span class="nav-rail__brand nav-rail__brand--inert" data-testid="brand-inert">
        <BrandMark size={28} label={collapsed ? $t('web.frame.brand') : undefined} />
        <span class="nav-rail__title">{$t('web.frame.brand')}</span>
      </span>
    {/if}
  </div>

  {#if canNavigate}
    <div class="nav-rail__groups">
      {#each RAIL_GROUPS as group (group.id)}
        <section class="nav-rail__group" data-testid={`rail-group-${group.id}`}>
          <h2 class="nav-rail__group-title" class:sr-only={collapsed}>{$t(group.labelKey)}</h2>
          <ul class="nav-rail__list">
            {#each group.items as item (item.id)}
              {@const count = countOf(item)}
              <li class="nav-rail__entry">
                <NavLink
                  href={navItemHref(item)}
                  class={active === item.route
                    ? 'nav-rail__item nav-rail__item--active'
                    : 'nav-rail__item'}
                  testId={item.testId}
                  current={active === item.route ? 'page' : undefined}
                  title={collapsed ? $t(item.labelKey) : undefined}
                  onActivate={() => activateNavItem(item)}
                >
                  <Icon name={item.icon} size={20} />
                  <span class="nav-rail__item-label">{$t(item.labelKey)}</span>
                  {#if count > 0}
                    <span class="nav-rail__count" data-testid={`${item.testId}-count`}>
                      <CountBadge
                        {count}
                        attention={item.count === 'attention'}
                        label={countLabel(item, count)}
                      />
                    </span>
                  {/if}
                </NavLink>
              </li>
            {/each}
          </ul>
        </section>
      {/each}
    </div>
  {/if}

  <!-- The free height below the last destination; the rail-foot bear stands at its bottom. -->
  <div class="nav-rail__spacer" data-testid="rail-spacer">
    <span class="nav-rail__bear" aria-hidden="true"></span>
  </div>

  <div class="nav-rail__foot">
    <button
      type="button"
      class="nav-rail__foot-control"
      data-testid="language-toggle"
      onclick={() => setLocale($currentLocale === 'en' ? 'de' : 'en')}
      aria-label={`${$t('web.frame.toggle_language')}: ${$currentLocale === 'en' ? 'DE' : 'EN'}`}
      data-advisory={$t('web.frame.toggle_language.title')}
    >
      {$currentLocale === 'en' ? 'DE' : 'EN'}
    </button>

    <fieldset class="theme-choice">
      <legend class="sr-only">{$t('web.frame.theme.label')}</legend>
      {#each THEME_CHOICES as choice (choice)}
        <input
          class="theme-choice__input"
          type="radio"
          name="pm-theme"
          id={`theme-${choice}`}
          value={choice}
          checked={themeChoice === choice}
          onchange={() => onChooseTheme(choice)}
        />
        <label class="theme-choice__option" for={`theme-${choice}`} data-testid={`theme-${choice}`}>
          {$t(`web.frame.theme.${choice}`)}
        </label>
      {/each}
    </fieldset>

    <button
      type="button"
      class="nav-rail__foot-control nav-rail__toggle"
      data-testid="rail-toggle"
      aria-label={$t(collapsed ? 'web.frame.rail.expand' : 'web.frame.rail.collapse')}
      onclick={onToggle}
    >
      <span class="nav-rail__toggle-icon" class:nav-rail__toggle-icon--collapsed={collapsed}>
        <Icon name="act.back" size={16} />
      </span>
    </button>
  </div>
</nav>

<style>
  .nav-rail {
    display: flex;
    flex-direction: column;
    flex: 0 0 auto;
    inline-size: 232px;
    min-block-size: 100vh;
    padding: var(--space-3) var(--space-2);
    gap: var(--space-4);
    background-color: var(--color-bg-rail);
    border-inline-end: 1px solid var(--color-border);
  }

  .nav-rail--collapsed {
    inline-size: 64px;
    padding-inline: var(--space-1);
  }

  .nav-rail__head {
    padding-inline: var(--space-2);
  }

  .nav-rail--collapsed .nav-rail__head {
    padding-inline: 0;
    display: flex;
    justify-content: center;
  }

  .nav-rail__brand {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    padding: var(--space-1) 0;
    color: var(--color-text-primary);
    border-radius: var(--radius-sm);
    text-align: start;
  }

  .nav-rail__brand:hover .nav-rail__title {
    text-decoration: underline;
  }

  .nav-rail__brand--inert {
    cursor: default;
  }

  .nav-rail__brand--inert:hover .nav-rail__title {
    text-decoration: none;
  }

  .nav-rail__title {
    font-size: var(--text-base);
    font-weight: 700;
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
    font-weight: 600;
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
    font-weight: 600;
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

  .nav-rail__count {
    display: inline-flex;
    flex: 0 0 auto;
  }

  /* Anchored to the entry's own corner: a wider badge such as "! 18" stays inside the 64 px rail. */
  .nav-rail--collapsed .nav-rail__count {
    position: absolute;
    inset-block-start: 0;
    inset-inline-end: 0;
    transform: translateY(-4px);
  }

  /*
   * The free height below the last destination, measured as a size container for the bear. It
   * takes back the rail's gap above it, so the destinations and the foot keep their spacing.
   */
  .nav-rail__spacer {
    position: relative;
    flex: 1 1 0;
    min-block-size: 0;
    margin-block-start: calc(-1 * var(--space-4));
    container: rail-free / size;
  }

  /*
   * The rail-foot bear: the source bust as a faint background, as wide as the rail and anchored to
   * the bottom of the free height, its box ending --space-2 above the foot. It shows only with the
   * class on the rail and where the free height reaches 260 px; it never moves.
   */
  @container rail-free (min-height: 260px) {
    .nav-rail--bear .nav-rail__bear {
      position: absolute;
      inset-inline: calc(-1 * var(--space-2));
      inset-block-end: calc(var(--space-2) - var(--space-4));
      aspect-ratio: 258 / 200;
      background: image-set(
          url('../assets/mascot/mascot-bust-1x.webp') 1x,
          url('../assets/mascot/mascot-bust-2x.webp') 2x
        )
        bottom center / 100% auto no-repeat;
      opacity: 0.18;
      pointer-events: none;
    }

    :global([data-theme='dark']) .nav-rail--bear .nav-rail__bear {
      opacity: 0.12;
    }
  }

  .nav-rail__foot {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding: var(--space-2);
    border-block-start: 1px solid var(--color-border);
  }

  .nav-rail--collapsed .nav-rail__foot {
    flex-direction: column;
    padding-inline: 0;
  }

  .nav-rail__foot-control {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-inline-size: 32px;
    min-block-size: 32px;
    padding: var(--space-1) var(--space-2);
    border-radius: var(--radius-sm);
    border: 1px solid var(--color-border-strong);
    font-size: var(--text-sm);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .nav-rail__foot-control:hover {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .nav-rail__toggle-icon {
    display: inline-flex;
    transition: transform var(--duration-fast) var(--ease-standard);
  }

  .nav-rail__toggle-icon--collapsed {
    transform: rotate(180deg);
  }

  /* The theme choices are one control: a radio group, so the frame says they belong together. */
  .theme-choice {
    display: inline-flex;
    align-items: center;
    gap: 1px;
    margin: 0;
    padding: 1px;
    border: 1px solid var(--color-border);
    border-radius: var(--radius-sm);
  }

  .nav-rail--collapsed .theme-choice {
    flex-direction: column;
    inline-size: 100%;
  }

  /* The radio itself stays reachable for the keyboard and the screen reader. */
  .theme-choice__input {
    position: absolute;
    width: 1px;
    height: 1px;
    margin: -1px;
    padding: 0;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  .theme-choice__option {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: var(--space-1) var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
    border-radius: calc(var(--radius-sm) - 1px);
    cursor: pointer;
  }

  .theme-choice__option:hover {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .theme-choice__input:checked + .theme-choice__option {
    background-color: var(--color-brand-subtle);
    color: var(--color-brand);
    font-weight: 600;
  }

  .theme-choice__input:focus-visible + .theme-choice__option {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  @media (max-width: 767px) {
    /* The phone has no rail: the bottom bar carries the destinations. */
    .nav-rail {
      display: none;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .nav-rail__toggle-icon {
      transition: none;
    }
  }
</style>
