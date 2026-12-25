<script lang="ts">
  import Spinner from '../../components/Spinner.svelte';
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * A state the runtime is working in: what it does, the tokens it expects where the runtime states
   * them, and the links that let the operator go on while it works — each in the words of its own id.
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <div class="model-working">
    <Spinner size="2rem" label={$t('web.onboard.working')} />
    <div class="model-working__details">
      {#if view.field('role') || view.field('harness') || view.field('model')}
        <p class="model-working__status">
          {$t('common.model.working', {
            role: view.field('role') ?? 'steward',
            harness: view.field('harness') ?? '',
            model: view.field('model') ?? '',
          })}
        </p>
      {/if}
      {#if view.field('tokens')}
        <p class="model-working__estimate">{view.field('tokens')}</p>
      {/if}
    </div>
  </div>
  <p class="model-working__note">{$t('common.model.leave_note')}</p>
  <ScreenActs {view} />
</div>
