<script lang="ts">
  import AspectChoice from '../../components/AspectChoice.svelte';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** What the machine works with (`providers.select`, `providers.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** The later run's step out, when the state offers one. */
  const backLinks = $derived(view.links.filter((link) => link.id === 'back'));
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
  <ScreenActs {view} links={backLinks} />
</div>
