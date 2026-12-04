<script lang="ts">
  import Button from '../../components/Button.svelte';
  import HarnessChoice from '../../components/HarnessChoice.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The harness choice screen (`harness.choose`, its not-logged-in and all-failed variants, and
   * `harness.reconfigure`): every found harness with what it reports of its tokens.
   *
   * A later run offers `back` beside its `set`, so the screen draws the links the choice itself does
   * not take: leaving the later run returns to the settings, as the design states.
   */
  let { view }: ScreenProps = $props();

  /** The links the choice does not take: the later run's `back`. */
  const secondaryLinks = $derived(view.links.filter((link) => !link.isPrimary));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <HarnessChoice
    harnesses={view.arrayField('harnesses')}
    busy={view.busy}
    onCheck={() => {
      const target = view.linkBy('choose', 'check') ?? view.links[view.links.length - 1];
      if (target) view.onLink(target.id);
    }}
  />
  {#if secondaryLinks.length > 0}
    <div class="state-card__actions">
      {#each secondaryLinks as { id } (id)}
        <Button variant="secondary" loading={view.busy} on:click={() => view.onLink(id)}>
          {view.linkLabel(id)}
        </Button>
      {/each}
    </div>
  {/if}
</div>
