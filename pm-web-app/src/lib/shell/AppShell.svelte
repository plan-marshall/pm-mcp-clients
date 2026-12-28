<script lang="ts">
  import { onMount, type Snippet } from 'svelte';
  import { t } from '../i18n';
  import { runtimeStore } from '../stores/runtime';
  import { sideColumnStore } from '../stores/sideColumn';
  import NavRail from './NavRail.svelte';
  import TopBar from './TopBar.svelte';
  import BottomBar from './BottomBar.svelte';
  import CommandPalette from './CommandPalette.svelte';
  import ShortcutHelp from '../components/ShortcutHelp.svelte';
  import Link from '../components/Link.svelte';
  import { ALL_NAV_ITEMS, readRailCollapsed, writeRailCollapsed } from './nav';
  import { activateNavItem } from './navActions';
  import { registerShortcuts } from '../components/shortcuts';

  interface Props {
    /** The notices above the view (a drain, a stop), when the frame has one. */
    notices?: Snippet;
    /** The view the route shows. */
    content: Snippet;
  }

  let { notices, content }: Props = $props();

  /** Whether the rail shows icons only; this browser keeps the choice. */
  let collapsed = $state(readRailCollapsed());

  /**
   * Whether the viewport is a phone, where a page's chat takes the whole screen as a fixed layer
   * (`SideColumn`'s media query). The shell's own regions then leave the tab and screen-reader
   * order, so the chat is the only thing reachable.
   */
  let phone = $state(false);
  /** The shell itself, whose regions the phone chat makes inert. */
  let shell = $state<HTMLElement | null>(null);
  /** The main content landmark, target of the skip link (VA-50, WCAG 2.4.1). */
  let mainElement = $state<HTMLElement | null>(null);

  /** Moves keyboard focus straight to the main content landmark (WCAG 2.4.1). */
  function skipToMain(): void {
    mainElement?.focus();
  }

  onMount(() => {
    // Register go-to-lens sequences (`g` + `1`..`8`) following the rail's configured order.
    const unregisterNav = registerShortcuts(
      ALL_NAV_ITEMS.slice(0, 9).map((item, index) => ({
        id: `nav.lens.${index + 1}`,
        scope: 'global' as const,
        keys: `g ${index + 1}`,
        labelKey: item.labelKey,
        when: () =>
          $runtimeStore.isPaired &&
          $runtimeStore.isOnboarded &&
          !$runtimeStore.isRevoked &&
          !($runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'),
        handler: () => {
          activateNavItem(item);
        },
      })),
    );
    if (typeof window.matchMedia !== 'function') {
      return unregisterNav;
    }
    const media = window.matchMedia('(max-width: 767px)');
    const update = () => {
      phone = media.matches;
    };
    update();
    media.addEventListener('change', update);
    return () => {
      unregisterNav();
      media.removeEventListener('change', update);
    };
  });

  $effect(() => {
    const root = shell;
    if (root === null) {
      return;
    }
    // The bars' roots appear with the runtime's own flags: read the store so a region created while
    // the chat takes the screen is marked too (`BottomBar`'s and `TopBar`'s conditional roots).
    void $runtimeStore;
    // Only a side column that takes the screen is a chat to dismiss: the address's `?chat=open`
    // alone leaves routes that host none reachable (`navigation.adoc#side-columns`).
    const inert = phone && $sideColumnStore.taken > 0;
    for (const region of root.querySelectorAll(
      '[data-testid="skip-link"], .nav-rail, [data-testid="top-bar"], [data-testid="bottom-bar"]',
    )) {
      region.toggleAttribute('inert', inert);
    }
  });

  /** Turns the rail between its full and its icon width, and keeps the choice. */
  function toggle(): void {
    collapsed = !collapsed;
    writeRailCollapsed(collapsed);
  }
</script>

<div class="app-shell" bind:this={shell}>
  <Link
    href="#main-content"
    look="bare"
    class="skip-link"
    testid="skip-link"
    label={$t('shortcuts.skip_to_main')}
    onactivate={skipToMain}
  />
  <NavRail {collapsed} onToggle={toggle} />

  <div class="app-shell__main">
    <TopBar />
    {#if notices}
      {@render notices()}
    {/if}
    <main id="main-content" class="app-body" tabindex="-1" bind:this={mainElement}>
      {@render content()}
    </main>
  </div>

  <BottomBar />

  <!-- The onboarding fills the whole app and offers no search: the palette opens no page yet. -->
  {#if $runtimeStore.isOnboarded}
    <CommandPalette />
    <ShortcutHelp />
  {/if}
</div>

<style>
  /*
   * The frame has the height of the window: the rail and the top bar stay, and the content is the
   * one scroll container (`README.adoc#frame`). `100vh` stands for a browser without the dynamic unit.
   */
  .app-shell {
    display: flex;
    flex: 1 1 auto;
    block-size: 100vh;
    block-size: 100dvh;
    min-inline-size: 0;
    overflow: hidden;
    background-color: var(--color-bg-app);
  }

  .app-shell :global(.skip-link) {
    position: absolute;
    inset-block-start: var(--space-2);
    inset-inline-start: var(--space-2);
    z-index: var(--layer-dialog);
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    font-weight: 600;
    text-decoration: none;
    clip-path: inset(50%);
    overflow: hidden;
    width: 1px;
    height: 1px;
    white-space: nowrap;
  }

  .app-shell :global(.skip-link:focus-visible) {
    clip-path: none;
    width: auto;
    height: auto;
    overflow: visible;
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring), var(--shadow-2);
  }

  .app-shell__main {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 0;
  }

  /* The content scrolls, nothing else: a lens bounds its columns to this box and scrolls each. */
  .app-body {
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
    min-block-size: 0;
    overflow-x: hidden;
    overflow-y: auto;
  }

  @media (max-width: 767px) {
    /* The rail is hidden, so the frame is one column: the view above, the bottom bar below. */
    .app-shell {
      flex-direction: column;
    }

    .app-shell__main {
      flex: 1 1 auto;
      min-block-size: 0;
    }
  }
</style>
