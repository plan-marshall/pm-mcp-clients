<script lang="ts">
  import { onMount, type Snippet } from 'svelte';
  import type { ThemeChoice } from '../theme';
  import { runtimeStore } from '../stores/runtime';
  import { sideColumnStore } from '../stores/sideColumn';
  import NavRail from './NavRail.svelte';
  import TopBar from './TopBar.svelte';
  import BottomBar from './BottomBar.svelte';
  import CommandPalette from './CommandPalette.svelte';
  import { readRailCollapsed, writeRailCollapsed } from './nav';

  interface Props {
    /** The theme this browser chose. */
    themeChoice: ThemeChoice;
    /** Applies a theme the person picked. */
    onChooseTheme: (choice: ThemeChoice) => void;
    /** The notices above the view (a drain, a stop), when the frame has one. */
    notices?: Snippet;
    /** The view the route shows. */
    content: Snippet;
  }

  let { themeChoice, onChooseTheme, notices, content }: Props = $props();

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

  onMount(() => {
    if (typeof window.matchMedia !== 'function') {
      return;
    }
    const media = window.matchMedia('(max-width: 767px)');
    const update = () => {
      phone = media.matches;
    };
    update();
    media.addEventListener('change', update);
    return () => media.removeEventListener('change', update);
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
      '.nav-rail, [data-testid="top-bar"], [data-testid="bottom-bar"]',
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
  <NavRail {collapsed} onToggle={toggle} {themeChoice} {onChooseTheme} />

  <div class="app-shell__main">
    <TopBar />
    {#if notices}
      {@render notices()}
    {/if}
    <main class="app-body">{@render content()}</main>
  </div>

  <BottomBar {themeChoice} {onChooseTheme} />

  <!-- The onboarding fills the whole app and offers no search: the palette opens no page yet. -->
  {#if $runtimeStore.isOnboarded}
    <CommandPalette />
  {/if}
</div>

<style>
  .app-shell {
    display: flex;
    flex: 1 1 auto;
    min-block-size: 100vh;
    min-inline-size: 0;
    background-color: var(--color-bg-app);
  }

  .app-shell__main {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-inline-size: 0;
    min-block-size: 100vh;
  }

  .app-body {
    flex: 1 1 auto;
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
    min-block-size: 0;
  }

  @media (max-width: 767px) {
    /* The rail is hidden, so the frame is one column: the view above, the bottom bar below. */
    .app-shell {
      flex-direction: column;
      min-block-size: 100vh;
    }

    .app-shell__main {
      flex: 1 1 auto;
      min-block-size: 0;
    }
  }
</style>
