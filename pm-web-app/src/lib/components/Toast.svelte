<script lang="ts">
  import { onDestroy } from 'svelte';
  import Button from './Button.svelte';

  /**
   * A short confirmation (VD-P-05, VD-S-03): bottom right, bottom on a phone, four seconds on
   * screen, with an optional act.
   *
   * It is a live region, so a screen reader announces it without the focus moving: the person who
   * triggered the act learns the result where they are. The region stays in the document while the
   * toast is empty — a region that arrives with its text is a node several screen readers never
   * announce — so the message is an update to a region the reader already knows. The act sits
   * beside the region, not inside it, because the act is a control and a live region is not.
   */
  export let open = false;
  /** The sentence the toast carries, from the view's catalogue key. */
  export let message: string;
  /** The act beside the sentence, from the view's catalogue key; omitted when there is none. */
  export let actionLabel: string | undefined = undefined;
  /** Reports the act the person took. */
  export let onAction: () => void = () => {};
  /** Reports the end of the four seconds, so the view can take the toast off. */
  export let onDismiss: () => void = () => {};
  /** How long the toast stays; four seconds is the value of the design system. */
  export let durationMs = 4000;

  let timer: ReturnType<typeof setTimeout> | undefined = undefined;
  /** Whether the countdown is already running, so a re-render does not restart it. */
  let counting = false;
  /** Whether the countdown has fired for this opening, so it does not arm itself again. */
  let fired = false;

  /** What is left of the countdown, as of the moment it last began to run. */
  let remainingMs = 0;
  let runningSince = 0;
  /** What holds the countdown: a person who points at the toast or works in it is not done with it. */
  let pointerInside = false;
  let focusInside = false;

  /** Stops the countdown of a toast that left the screen early or was replaced. */
  function stopTimer(): void {
    if (timer !== undefined) {
      clearTimeout(timer);
      timer = undefined;
    }
    counting = false;
    pointerInside = false;
    focusInside = false;
  }

  /** @param ms how long the toast stays from now on */
  function run(ms: number): void {
    remainingMs = ms;
    runningSince = Date.now();
    timer = setTimeout(() => {
      timer = undefined;
      counting = false;
      fired = true;
      onDismiss();
    }, ms);
  }

  /** Holds the countdown while the pointer or the focus is inside, and runs its rest after both. */
  function holdOrRun(): void {
    if (!counting) return;
    if (pointerInside || focusInside) {
      if (timer === undefined) return;
      clearTimeout(timer);
      timer = undefined;
      remainingMs -= Date.now() - runningSince;
    } else if (timer === undefined) {
      run(Math.max(0, remainingMs));
    }
  }

  /** @param inside whether the pointer is inside the toast */
  function onPointer(inside: boolean): void {
    pointerInside = inside;
    holdOrRun();
  }

  /** @param inside whether the focus is inside the toast */
  function onFocus(inside: boolean): void {
    focusInside = inside;
    holdOrRun();
  }

  // The countdown starts on the opening alone: a view that re-renders while the toast is on screen
  // does not get a fifth second, and one that keeps it open after the call back does not get a
  // second countdown.
  $: if (open && !counting && !fired) {
    counting = true;
    run(durationMs);
  } else if (!open && (counting || fired)) {
    stopTimer();
    fired = false;
  }

  onDestroy(stopTimer);
</script>

<div
  class="toast"
  class:toast--hidden={!open}
  role="presentation"
  on:pointerenter={() => onPointer(true)}
  on:pointerleave={() => onPointer(false)}
  on:focusin={() => onFocus(true)}
  on:focusout={() => onFocus(false)}
>
  <span class="toast__status" role="status" aria-live="polite">{open ? message : ''}</span>
  {#if open && actionLabel}
    <Button variant="ghost" size="sm" on:click={onAction}>{actionLabel}</Button>
  {/if}
</div>

<style>
  .toast {
    position: fixed;
    inset-block-end: var(--space-6);
    inset-inline-end: var(--space-6);
    z-index: var(--layer-toast);
    display: inline-flex;
    align-items: center;
    gap: var(--space-3);
    max-inline-size: min(420px, calc(100vw - var(--space-8)));
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-raised);
    box-shadow: var(--shadow-2);
    color: var(--color-text-primary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  /* An empty toast keeps its region in the accessibility tree without drawing anything: clipped to
     a pixel, it is still a live region a later message can update. */
  .toast--hidden {
    inline-size: 1px;
    block-size: 1px;
    padding: 0;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  /* A phone puts the toast across the bottom, where the thumb already is. */
  @media (max-width: 767px) {
    .toast {
      inset-inline: var(--space-4);
      inset-block-end: var(--space-4);
      max-inline-size: none;
    }
  }
</style>
