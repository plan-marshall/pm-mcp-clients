<script lang="ts">
  import type { Snippet } from 'svelte';
  import { isAppPath } from './Link.svelte';
  import {
    formatAriaKeyShortcuts,
    isSingleKeyShortcut,
    shortcutsStore,
    singleKeyShortcutsEnabled,
  } from './shortcuts';

  /**
   * Semantic anchor link for shell navigation destinations.
   *
   * Renders a native `<a href>` so browsers provide native link affordances (middle-click,
   * Ctrl/Cmd-click to open in a new tab, context menu, and status-bar URL preview) while
   * intercepting unmodified primary clicks so client-side routing updates in place.
   */
  interface NavLinkProps {
    href: string;
    current?: 'page' | undefined;
    title?: string | undefined;
    testId?: string | undefined;
    shortcut?: string | undefined;
    class?: string | undefined;
    onActivate: () => void;
    children: Snippet;
  }

  let {
    href,
    current = undefined,
    title = undefined,
    testId = undefined,
    shortcut = undefined,
    class: className = '',
    onActivate,
    children,
  }: NavLinkProps = $props();

  const safeHref = $derived(isAppPath(href) ? href : undefined);
  const shortcutEntry = $derived(
    shortcut ? $shortcutsStore.find((item) => item.id === shortcut) : undefined,
  );
  const shortcutActive = $derived(
    shortcutEntry !== undefined &&
      ($singleKeyShortcutsEnabled ||
        !(shortcutEntry.singleKey ?? isSingleKeyShortcut(shortcutEntry.keys))),
  );
  const ariaKeyshortcuts = $derived(
    shortcutActive && shortcutEntry
      ? formatAriaKeyShortcuts(shortcutEntry.keys) || undefined
      : undefined,
  );

  function handleClick(event: MouseEvent): void {
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0) {
      return;
    }
    event.preventDefault();
    onActivate();
  }
</script>

<a
  href={safeHref}
  class={className || undefined}
  data-testid={testId}
  aria-current={current}
  aria-keyshortcuts={ariaKeyshortcuts}
  {title}
  onclick={handleClick}
>
  {@render children()}
</a>
