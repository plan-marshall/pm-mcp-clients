<script lang="ts">
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * Adding a harness the machine does not know (`harness.add`, `harness.unknown`): the executable
   * the runtime found, the name it proposes, and the links that add it or use its shipped settings.
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <dl class="detail-list list-rows">
    {#if view.field('name')}
      <div class="detail-row list-row">
        <dt>{$t('onboard.harness.add.name')}</dt>
        <dd>{view.field('name')}</dd>
      </div>
    {/if}
    {#if view.field('executable')}
      <div class="detail-row list-row">
        <dt>{$t('onboard.harness.add.executable')}</dt>
        <dd class="mono">{view.field('executable')}</dd>
      </div>
    {/if}
  </dl>
  <ScreenActs {view} />
</div>
