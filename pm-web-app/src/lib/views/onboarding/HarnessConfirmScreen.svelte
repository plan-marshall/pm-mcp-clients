<script lang="ts">
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The confirmation of the enrolled harnesses (`harness.confirm`, `harness.add-confirm`): what is
   * enrolled, which one is the default, and the links that enrol or go back.
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  {#if view.field('default')}
    <p class="state-card__summary">
      {$t('onboard.harness.choose.default_label')}:
      <span class="mono">{view.field('default')}</span>
    </p>
  {/if}
  <ScreenActs {view} />
</div>
