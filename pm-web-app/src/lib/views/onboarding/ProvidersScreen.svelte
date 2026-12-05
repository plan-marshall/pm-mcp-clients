<script lang="ts">
  import AspectChoice from '../../components/AspectChoice.svelte';
  import Button from '../../components/Button.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** What the machine works with (`providers.select`, `providers.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** The later run's step out, when the state offers one. */
  const backLink = $derived(view.linkBy('back'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <AspectChoice
    kind="providers"
    providers={view.arrayField('providers')}
    busy={view.busy}
    onRecord={() => {
      const target = view.linkBy('set', 'record') ?? view.links[view.links.length - 1];
      if (target) view.onLink(target.id);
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
