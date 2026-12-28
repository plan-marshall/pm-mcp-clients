<script context="module" lang="ts">
  export const BUTTON_VARIANTS = ['primary', 'secondary', 'danger', 'ghost'] as const;
  export type ButtonVariant = (typeof BUTTON_VARIANTS)[number];

  export const BUTTON_ICON_SIZES = { sm: 16, md: 20, lg: 20 } as const;
  export type ButtonSize = keyof typeof BUTTON_ICON_SIZES;
  export const BUTTON_SIZES = ['sm', 'md', 'lg'] as const satisfies readonly ButtonSize[];
</script>

<script lang="ts">
  import { advisory } from '../utils/advisoryTitle';
  import Icon from './Icon.svelte';
  import { uniqueId } from '../utils/uniqueId';
  import {
    formatAriaKeyShortcuts,
    formatShortcutHint,
    isSingleKeyShortcut,
    shortcutsStore,
    singleKeyShortcutsEnabled,
  } from './shortcuts';

  /**
   * A control of the design system (VD-P-05): its four variants, its three sizes, an optional icon,
   * and a disabled state that says why.
   *
   * An act that cannot run because of a reason (`disabledReason`) stays in the tab order
   * (`aria-disabled="true"` instead of native `disabled`; title and `aria-describedby` carry the
   * reason; click does nothing), and the reason stands as visible text right after the button, so
   * it is read without a pointer and without the focus. An act with no reason keeps native
   * `disabled`. A label longer than the button's container wraps; it is never cut.
   * A loading button keeps its label text alongside its spinner and ignores clicks.
   * Inside `<form>`, disabled and loading buttons prevent submission.
   */
  export let variant: ButtonVariant = 'secondary';
  export let type: 'button' | 'submit' | 'reset' = 'button';
  /** The size: sm, md, or lg. */
  export let size: ButtonSize = 'md';
  /** The icon left of the label, from the delivered UI icon set. */
  export let icon: string | null | undefined = undefined;
  export let disabled = false;
  /** Why the control cannot act; the reason becomes its advisory and its description. */
  export let disabledReason: string | null | undefined = undefined;
  /**
   * Whether the reason is drawn as visible text after the button. A caller that prints the same
   * sentence itself — once for several acts, or in its form's status line — passes `false`; the
   * reason then stays the advisory and the description only.
   */
  export let showReason = true;
  export let loading = false;
  export let buttonElement: HTMLButtonElement | null = null;
  /** Optional shortcut binding id registered in `shortcuts.ts` for hint text and `aria-keyshortcuts`. */
  export let shortcut: string | undefined = undefined;
  /**
   * The look: the design button (four variants, three sizes), or `bare`, which draws no box of its
   * own so a view's own control class is the whole look. Opt-in; the boxed look is the default.
   */
  export let look: 'boxed' | 'bare' = 'boxed';

  /** The id of the element that carries the reason, for `aria-describedby`. */
  const reasonId = uniqueId('btn-reason');

  $: hasReason = disabled && !!disabledReason;
  $: isAriaDisabled = hasReason;
  $: isNativeDisabled = disabled && !disabledReason;
  $: reason = hasReason ? (disabledReason as string) : '';
  $: describedBy =
    [reason ? reasonId : null, $$restProps['aria-describedby']].filter(Boolean).join(' ') ||
    undefined;
  $: shortcutEntry = shortcut ? $shortcutsStore.find((item) => item.id === shortcut) : undefined;
  $: shortcutActive =
    shortcutEntry !== undefined &&
    ($singleKeyShortcutsEnabled ||
      !(shortcutEntry.singleKey ?? isSingleKeyShortcut(shortcutEntry.keys)));
  $: shortcutHint = shortcutActive && shortcutEntry ? formatShortcutHint(shortcutEntry.keys) : '';
  $: shortcutAria =
    shortcutActive && shortcutEntry
      ? formatAriaKeyShortcuts(shortcutEntry.keys) || undefined
      : undefined;
  $: baseTitle =
    reason ||
    ($$restProps['title'] as string | undefined) ||
    ($$restProps['data-advisory'] as string | undefined);
  $: effectiveTitle = shortcutHint
    ? baseTitle
      ? `${baseTitle} (${shortcutHint})`
      : shortcutHint
    : baseTitle;
  $: iconSize = BUTTON_ICON_SIZES[size];
  $: boxClass =
    look === 'bare'
      ? ($$restProps['class'] as string | undefined)
      : ['btn', `btn--${variant}`, `btn--${size}`, $$restProps['class'] as string | undefined]
          .filter(Boolean)
          .join(' ');

  function handleClick(event: MouseEvent): void {
    if (disabled || loading) {
      event.preventDefault();
      event.stopPropagation();
      event.stopImmediatePropagation();
      return;
    }
  }
</script>

<button
  bind:this={buttonElement}
  {type}
  class:btn--loading={look !== 'bare' && loading}
  class:btn--disabled={look !== 'bare' && disabled}
  disabled={isNativeDisabled || loading ? true : undefined}
  aria-disabled={isAriaDisabled ? 'true' : undefined}
  aria-busy={loading ? 'true' : undefined}
  {...$$restProps}
  class={boxClass}
  title={effectiveTitle}
  aria-keyshortcuts={shortcutAria ?? $$restProps['aria-keyshortcuts']}
  aria-describedby={describedBy}
  use:advisory
  on:click={handleClick}
  on:click
>
  {#if look === 'bare'}
    {#if loading}
      <span class="btn__spinner" aria-hidden="true"></span>
    {/if}
    <slot />
  {:else}
    {#if loading}
      <span class="btn__spinner" aria-hidden="true"></span>
    {:else if icon}
      <Icon name={icon} size={iconSize} />
    {/if}
    <span class="btn__content"><slot /></span>
  {/if}
</button>

{#if reason}
  <span class={showReason ? 'btn-reason' : 'sr-only'} id={reasonId}>{reason}</span>
{/if}

<style>
  .btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-4);
    font-size: var(--text-sm);
    font-weight: 500;
    line-height: 1.25;
    border-radius: var(--control-radius);
    transition:
      background-color var(--duration-fast) var(--ease-standard),
      border-color var(--duration-fast) var(--ease-standard),
      color var(--duration-fast) var(--ease-standard);
    border: 1px solid transparent;

    /* A label wraps where the button would pass its container, and a short button keeps its width
       beside a sibling that gives way. */
    max-inline-size: 100%;
    flex-shrink: 0;
  }

  .btn__content {
    min-inline-size: 0;
    overflow-wrap: break-word;
  }

  /* Why the act cannot run, read beside it or, where the row has no room, under it. */
  .btn-reason {
    min-inline-size: 0;
    font-size: var(--text-xs);
    line-height: var(--line-height-sm);
    color: var(--color-text-secondary);
    overflow-wrap: break-word;
  }

  .btn--sm {
    min-height: 28px;
    padding: var(--space-1) var(--space-3);
    font-size: var(--text-xs);
  }

  .btn--md {
    min-height: var(--control-height);
  }

  .btn--lg {
    min-height: 40px;
    padding: var(--space-2) var(--space-5);
    font-size: var(--text-base);
  }

  .btn:disabled {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-muted);
    border-color: var(--color-border);
    cursor: not-allowed;
  }

  .btn[aria-disabled='true'] {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-muted);
    border-color: var(--color-border);
    cursor: not-allowed;
  }

  .btn:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .btn--primary {
    background-color: var(--color-brand);
    color: var(--color-on-brand);
  }

  .btn--primary:hover:not(:disabled):not([aria-disabled='true']) {
    background-color: var(--color-brand-hover);
  }

  .btn--secondary {
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    border-color: var(--color-border-strong);
  }

  .btn--secondary:hover:not(:disabled):not([aria-disabled='true']) {
    background-color: var(--color-bg-subtle);
  }

  .btn--danger {
    background-color: var(--color-danger);
    color: var(--color-on-brand);
  }

  .btn--danger:hover:not(:disabled):not([aria-disabled='true']) {
    filter: brightness(0.9);
  }

  .btn--ghost {
    background-color: transparent;
    color: var(--color-text-secondary);
  }

  .btn--ghost:hover:not(:disabled):not([aria-disabled='true']) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .btn__spinner {
    width: 1em;
    height: 1em;
    border: 2px solid currentColor;
    border-right-color: transparent;
    border-radius: 50%;
    animation: spin 0.75s linear infinite;
  }

  /* A phone gets the 44 px target, whatever size the view asked for. */
  @media (max-width: 767px) {
    .btn {
      min-height: 44px;
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .btn {
      transition: none;
    }

    .btn__spinner {
      animation: none;
    }
  }

  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }
</style>
