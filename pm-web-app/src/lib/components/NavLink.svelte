<script lang="ts">
  import type { Snippet } from 'svelte';
  import { isAppPath } from './Link.svelte';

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
    class?: string | undefined;
    onActivate: () => void;
    children: Snippet;
  }

  let {
    href,
    current = undefined,
    title = undefined,
    testId = undefined,
    class: className = '',
    onActivate,
    children,
  }: NavLinkProps = $props();

  const safeHref = $derived(isAppPath(href) ? href : undefined);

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
  {title}
  onclick={handleClick}
>
  {@render children()}
</a>
