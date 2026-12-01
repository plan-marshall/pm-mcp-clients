<script lang="ts">
  import AspectChoice from '../../components/AspectChoice.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** What the machine works with (`providers.select`, `providers.reconfigure`). */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} fallback="onboard.providers.select.title" />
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
</div>
