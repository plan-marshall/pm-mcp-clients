<script lang="ts">
  import HarnessChoice from '../../components/HarnessChoice.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The harness choice screen (`harness.choose`, its not-logged-in and all-failed variants, and
   * `harness.reconfigure`): every found harness with what it reports of its tokens.
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} fallback="onboard.harness.choose.title" />
  </div>
  <HarnessChoice
    harnesses={view.arrayField('harnesses')}
    busy={view.busy}
    onCheck={() => {
      const target = view.linkBy('choose', 'check') ?? view.links[view.links.length - 1];
      if (target) view.onLink(target.id);
    }}
  />
</div>
