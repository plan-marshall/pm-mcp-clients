<script lang="ts">
  import Button from '../../components/Button.svelte';
  import HarnessChoice from '../../components/HarnessChoice.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The harness choice screen (`harness.choose`, its not-logged-in and all-failed variants, and
   * `harness.reconfigure`): every found harness with what it reports of its tokens.
   *
   * A later run offers `back` beside its `set`, so the screen draws that one link the choice itself
   * does not take: leaving the later run returns to the settings, as the design states. The first
   * run's `add` action is not drawn here; it belongs behind the design's *Advanced* disclosure.
   */
  let { view }: ScreenProps = $props();

  /** The later run's step out, when the state offers one. */
  const backLink = $derived(view.linkBy('back'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <HarnessChoice
    harnesses={view.arrayField('harnesses')}
    busy={view.busy}
    onCheck={(chosen, defaultId) => {
      const target = view.linkBy('choose', 'check') ?? view.links[view.links.length - 1];
      if (target) view.onLink(target.id, { harnesses: chosen, default: defaultId });
    }}
  />
  {#if backLink}
    <div class="state-card__actions">
      <Button variant="secondary" loading={view.busy} on:click={() => view.onLink(backLink.id)}>
        {view.linkLabel(backLink.id)}
      </Button>
    </div>
  {/if}
</div>
