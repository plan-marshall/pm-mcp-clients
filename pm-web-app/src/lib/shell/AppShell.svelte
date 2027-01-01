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
  import { pageLeadsOn } from './frame';
  import { registerShortcuts } from '../components/shortcuts';

  interface Props {
    /** The notices above the view (a drain, a stop), when the frame has one. */
    notices?: Snippet;
    /** The view the route shows. */
    content: Snippet;
  }

  let { notices, content }: Props = $props();

  /** Whether the page leads on to the destinations, so the frame offers them at all. */
  const leadsOn = $derived(pageLeadsOn($runtimeStore));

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
        when: () => leadsOn,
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
    // The regions carry the shell's own mark, never a name a test chose.
    for (const region of root.querySelectorAll('[data-shell-region]')) {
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
  <!-- Without the rail and the search nothing stands before the content that a person would skip. -->
  {#if leadsOn}
    <Link
      href="#main-content"
      look="bare"
      class="skip-link"
      testid="skip-link"
      data-shell-region
      label={$t('shortcuts.skip_to_main')}
      onactivate={skipToMain}
    />
  {/if}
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

  <!-- A page that leads nowhere yet offers no search: the palette opens no page there. -->
  {#if leadsOn}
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
    font-weight: var(--weight-semibold);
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
    /* The scrollbar's gutter is always reserved, so a scrollbar appearing never changes the width
       of the measured content under it. */
    scrollbar-gutter: stable;
    /* A control the keyboard scrolls into view stops clear of the edge, its focus ring included. */
    scroll-padding-block: var(--space-4);
  }

  /*
   * On paper the frame lets go of the window: it is as long as its content and nothing scrolls, so
   * a page longer than the window prints whole and not only the part that was in view.
   */
  @media print {
    .app-shell {
      block-size: auto;
      overflow: visible;
    }

    .app-shell__main {
      min-block-size: auto;
    }

    .app-body {
      min-block-size: auto;
      overflow: visible;
    }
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
