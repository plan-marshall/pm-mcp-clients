<script lang="ts">
  import type { MascotPose } from '../assets/mascot/mascotFiles';
  import Button from './Button.svelte';
  import Icon from './Icon.svelte';
  import MascotFigure from './MascotFigure.svelte';

  /**
   * The block a list draws instead of an empty list (VD-P-05, VD-P-08, VD-S-04): the mascot's bust
   * on a calm empty state, or an icon in `--color-text-muted` on any other, then a title, one
   * sentence and one act.
   *
   * The sentence says what is missing and what the person can do about it; the act is that step.
   * An empty state is not an error, so it carries neither a danger colour nor a retry of its own.
   */
  export let title: string;
  /** The one sentence under the title, from the view's catalogue key. */
  export let message: string;
  /** The icon above the title, from the delivered UI icon set, for an empty state that is not calm. */
  export let icon: string | null | undefined = undefined;
  /**
   * The pose of the mascot's bust above the title, for a calm empty state (brand-mark-mascot.adoc,
   * Surfaces); it takes the place of the icon.
   */
  export let mascot: MascotPose | undefined = undefined;
  /** The one act, from the view's catalogue key; omitted when there is none. */
  export let actionLabel: string | undefined = undefined;
  /** Reports the act the person took. */
  export let onAct: () => void = () => {};
  /** The heading level of the title, so a view keeps its outline in order. */
  export let titleLevel: 1 | 2 | 3 | 4 | 5 | 6 = 3;
  /** Test id for querying in tests. */
  export let testid: string = 'empty-state';

  /** The bust's height on an empty state, within the design's 120–160 px. */
  const MASCOT_HEIGHT = 140;
</script>

<div class="empty-state" data-testid={testid}>
  {#if mascot}
    <MascotFigure pose={mascot} crop="bust" height={MASCOT_HEIGHT} />
  {:else if icon}
    <span class="empty-state__mark"><Icon name={icon} size={24} /></span>
  {/if}
  <svelte:element this={`h${titleLevel}`} class="empty-state__title">{title}</svelte:element>
  <p class="empty-state__message">{message}</p>
  {#if actionLabel}
    <Button variant="primary" on:click={onAct}>{actionLabel}</Button>
  {/if}
</div>

<style>
  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-10) var(--space-6);
    text-align: center;
  }

  /* The icon is a watermark, not a picture: the muted role keeps it behind the words. */
  .empty-state__mark {
    display: inline-flex;
    color: var(--color-text-muted);
  }

  .empty-state__title {
    margin: 0;
    color: var(--color-text-primary);
    font-size: var(--text-md);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-md);
  }

  .empty-state__message {
    max-inline-size: 52ch;
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }
</style>
