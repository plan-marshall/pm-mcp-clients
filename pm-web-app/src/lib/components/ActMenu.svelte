<script context="module" lang="ts">
  /** A side of the trigger on the inline axis. */
  export type MenuSide = 'end' | 'start';

  /** The room the menu keeps from the viewport's edge, `--space-2`. */
  const EDGE = 8;

  export interface ActMenuItem {
    id: string;
    label: string;
    destructive?: boolean;
    disabled?: boolean;
    disabledReason?: string;
    advisory?: string;
    title?: string;
    /** A number the act carries (the chat's replies that arrived while hidden). */
    count?: number;
    /** The accessible name of that number. */
    countLabel?: string;
    onclick?: (event: MouseEvent) => void | Promise<void>;
  }
</script>

<script lang="ts">
  import { onMount, tick } from 'svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import CountBadge from './CountBadge.svelte';
  import { uniqueId } from '../utils/uniqueId';
  import { t } from '../i18n';
  import { registerShortcut } from './shortcuts';

  export let items: ActMenuItem[] = [];
  export let label: string;
  export let open = false;
  export let above = false;
  export let busy = false;
  export let confirmDestructive = true;
  export let triggerElement: HTMLElement | null = null;
  export let maxBlockSize: string | undefined = undefined;
  /**
   * The side of its trigger the menu opens at: the inline end, or the inline start for a trigger
   * that stands at the start of its line. The menu turns to the other side where only that one
   * fits (`doc/design/web-app/components.adoc#row-menu-placement`).
   */
  export let align: MenuSide = 'end';
  export let onAct: (item: ActMenuItem, event?: MouseEvent) => void = () => {};
  export let onSelect: (item: ActMenuItem, event?: MouseEvent) => void = () => {};
  export let onClose: (returnFocus?: boolean) => void = () => {};

  let menuElement: HTMLElement | null = null;
  /** The side the open menu was placed at; `null` until it was measured. */
  let side: MenuSide | null = null;
  /** What the menu is moved by where neither side fits, in px; 0 where one does. */
  let shift = 0;
  let confirmingItem: ActMenuItem | null = null;

  const reasonPrefix = uniqueId('act-menu-reason');

  function reasonIdOf(id: string): string {
    return `${reasonPrefix}-${id}`;
  }

  export function getMenuElement(): HTMLElement | null {
    return menuElement;
  }

  export function menuEntries(): HTMLButtonElement[] {
    if (!menuElement) return [];
    return Array.from(menuElement.querySelectorAll<HTMLButtonElement>('[role="menuitem"]'));
  }

  export function focusFirst(): void {
    const entries = menuEntries();
    if (entries.length === 0) return;
    const target = entries.find((e) => e.getAttribute('aria-disabled') !== 'true') ?? entries[0];
    target?.focus();
  }

  /**
   * Where the menu's left edge lies at a side of its host, in the viewport.
   *
   * @param at the side asked for
   * @param host the box of the menu's positioned parent, the trigger's own box
   * @param width the menu's width
   * @param rtl whether the inline axis runs from right to left
   * @returns the left edge in px
   */
  function leftAt(at: MenuSide, host: DOMRect, width: number, rtl: boolean): number {
    return (at === 'start') === rtl ? host.right - width : host.left;
  }

  /**
   * Places the open menu on the inline axis: at the side asked for where it fits the viewport, at
   * the other side where only that one fits, and otherwise moved into the viewport by what it
   * passes the edge with, so no entry lies beyond it.
   */
  function placeInline(): void {
    const host = menuElement?.parentElement;
    if (!menuElement || !host) return;
    const hostBox = host.getBoundingClientRect();
    const width = menuElement.getBoundingClientRect().width;
    const viewport = document.documentElement.clientWidth || window.innerWidth;
    const rtl = getComputedStyle(menuElement).direction === 'rtl';
    const fits = (at: MenuSide): boolean => {
      const left = leftAt(at, hostBox, width, rtl);
      return left >= EDGE && left + width <= viewport - EDGE;
    };
    const other: MenuSide = align === 'end' ? 'start' : 'end';
    side = fits(align) || !fits(other) ? align : other;
    const left = leftAt(side, hostBox, width, rtl);
    const overEnd = left + width - (viewport - EDGE);
    if (left < EDGE) {
      shift = EDGE - left;
    } else {
      shift = overEnd > 0 ? -Math.min(overEnd, left - EDGE) : 0;
    }
  }

  let wasOpen = false;
  $: if (open && !wasOpen) {
    wasOpen = true;
    side = null;
    shift = 0;
    tick().then(() => {
      placeInline();
      if (menuElement && !menuElement.contains(document.activeElement)) {
        focusFirst();
      }
    });
  } else if (!open && wasOpen) {
    wasOpen = false;
  }

  export function close(returnFocus = false): void {
    if (!open) return;
    open = false;
    onClose(returnFocus);
    if (returnFocus && triggerElement) {
      triggerElement.focus();
    }
  }

  async function choose(item: ActMenuItem, event: MouseEvent): Promise<void> {
    if (busy || item.disabled) return;
    if (confirmDestructive && item.destructive) {
      confirmingItem = item;
      return;
    }
    close(true);
    let promise: void | Promise<void> = undefined;
    if (item.onclick) {
      promise = item.onclick(event);
    }
    onSelect(item, event);
    onAct(item, event);
    if (promise) {
      await promise;
    }
  }

  async function confirmDestructiveAction(): Promise<void> {
    if (busy) return;
    const pending = confirmingItem;
    confirmingItem = null;
    close(true);
    const item = pending ? items.find((candidate) => candidate.id === pending.id) : undefined;
    if (item && !item.disabled) {
      let promise: void | Promise<void> = undefined;
      if (item.onclick) {
        promise = item.onclick(new MouseEvent('click'));
      }
      onSelect(item);
      onAct(item);
      if (promise) {
        await promise;
      }
    }
  }

  function cancelDestructiveAction(): void {
    confirmingItem = null;
    void close(true);
  }

  function onMenuKeydown(event: KeyboardEvent): void {
    const entries = menuEntries();
    if (event.key === 'Escape') {
      event.stopPropagation();
      event.preventDefault();
      void close(true);
      return;
    }
    if (event.key === 'Tab') {
      event.preventDefault();
      void close(true);
      return;
    }
    if (event.key === 'Home') {
      event.preventDefault();
      entries[0]?.focus();
      return;
    }
    if (event.key === 'End') {
      event.preventDefault();
      entries[entries.length - 1]?.focus();
      return;
    }
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      if (entries.length === 0) return;
      const current = document.activeElement as HTMLButtonElement;
      const index = entries.indexOf(current);
      const next = (index + 1 + entries.length) % entries.length;
      entries[next]?.focus();
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      if (entries.length === 0) return;
      const current = document.activeElement as HTMLButtonElement;
      const index = entries.indexOf(current);
      const prev = (index - 1 + entries.length) % entries.length;
      entries[prev]?.focus();
      return;
    }
  }

  function onWindowClick(event: MouseEvent): void {
    if (!open || !menuElement || confirmingItem) return;
    const target = event.target as Node;
    if (menuElement.contains(target) || (triggerElement && triggerElement.contains(target))) {
      return;
    }
    void close(false);
  }

  onMount(() => {
    return registerShortcut({
      id: `actmenu.escape.${reasonPrefix}`,
      scope: 'dialog',
      keys: 'Escape',
      labelKey: 'shortcuts.action.close',
      when: () => open && !confirmingItem,
      handler: (event) => {
        event.stopPropagation();
        void close(true);
      },
    });
  });
</script>

<svelte:window on:click={onWindowClick} on:resize={() => open && placeInline()} />

{#if open}
  <!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
  <div
    class="act-menu row-menu__list"
    class:act-menu--above={above}
    class:row-menu__list--above={above}
    class:act-menu--start={side === 'start'}
    data-side={side ?? undefined}
    role="menu"
    tabindex="-1"
    aria-label={label}
    bind:this={menuElement}
    on:keydown={onMenuKeydown}
    style:max-block-size={maxBlockSize}
    style:translate={shift === 0 ? undefined : `${shift}px`}
  >
    {#each items as item (item.id)}
      {@const isDisabled = busy || item.disabled}
      {@const hasReason = item.disabled && !!item.disabledReason}
      {@const rId = reasonIdOf(item.id)}
      <button
        type="button"
        role="menuitem"
        tabindex="-1"
        class="act-menu__item"
        class:act-menu__item--destructive={item.destructive}
        class:act-menu__item--disabled={isDisabled}
        class:act-menu__item--with-reason={hasReason}
        aria-disabled={isDisabled ? 'true' : undefined}
        aria-describedby={hasReason ? rId : undefined}
        title={item.disabled
          ? (item.disabledReason ?? item.advisory ?? item.title)
          : (item.advisory ?? item.title)}
        data-testid={`action-${item.id}`}
        on:click={(event) => choose(item, event)}
      >
        <span class="act-menu__label">{item.label}</span>
        {#if item.count}
          <CountBadge count={item.count} label={item.countLabel} />
        {/if}
        {#if hasReason}
          <span class="act-menu__reason" id={rId} aria-hidden="true">{item.disabledReason}</span>
        {/if}
      </button>
    {/each}
    <slot />
  </div>
{/if}

{#if confirmingItem}
  <ConfirmDialog
    open={true}
    {busy}
    title={$t('web.confirm.destructive.title', { label: confirmingItem.label })}
    consequences={confirmingItem.disabledReason
      ? [confirmingItem.disabledReason]
      : [$t('web.confirm.destructive.consequence')]}
    actionLabel={confirmingItem.label}
    cancelLabel={$t('common.action.cancel')}
    returnFocusElement={triggerElement}
    onConfirm={confirmDestructiveAction}
    onClose={cancelDestructiveAction}
  />
{/if}

<style>
  .act-menu {
    position: absolute;
    inset-block-start: calc(100% + var(--space-1));
    inset-inline-end: 0;
    z-index: var(--layer-menu);
    display: flex;
    flex-direction: column;
    min-inline-size: 180px;

    /* As wide as its entries, whatever the width of its trigger, and never wider than the
       viewport: a long entry and a reason wrap. */
    inline-size: max-content;
    max-inline-size: min(20rem, calc(100vw - 2 * var(--space-2)));
    overflow-y: auto;
    padding: var(--space-1);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-raised);
    box-shadow: var(--shadow-2);
  }

  /* The side that fits: the menu starts at its trigger's inline start. */
  .act-menu--start {
    inset-inline-start: 0;
    inset-inline-end: auto;
  }

  .act-menu--above {
    inset-block-start: auto;
    inset-block-end: calc(100% + var(--space-1));
  }

  .act-menu__item {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    padding: var(--space-2) var(--space-3);
    border: none;
    border-radius: var(--radius-sm);
    background: none;
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    text-align: start;
    cursor: pointer;
    inline-size: 100%;
  }

  .act-menu__item--destructive {
    color: var(--color-danger);
  }

  /* A disabled entry keeps its ground under the pointer: `aria-disabled` is the state the control
     reports, and the hover never overrides it. */
  .act-menu__item:hover:not([aria-disabled='true']) {
    background-color: var(--color-bg-subtle);
  }

  /* One focus mark, on the keyboard's focus only: the shared ring with its transparent outline,
     instead of the second 2 px outline the entry used to carry. */
  .act-menu__item:focus-visible {
    background-color: var(--color-bg-subtle);
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .act-menu__item--disabled {
    cursor: not-allowed;
  }

  .act-menu__item--disabled .act-menu__label,
  .act-menu__item--disabled :global(.count-badge) {
    opacity: 0.5;
  }

  .act-menu__label {
    overflow-wrap: anywhere;
  }

  /* Why the entry cannot run: a second line under its label, at rest as under the focus. */
  .act-menu__reason {
    display: block;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    margin-block-start: var(--space-1);
    overflow-wrap: anywhere;
  }

  @media (max-width: 767px) {
    .act-menu__item {
      min-block-size: 44px;
    }
  }
</style>
