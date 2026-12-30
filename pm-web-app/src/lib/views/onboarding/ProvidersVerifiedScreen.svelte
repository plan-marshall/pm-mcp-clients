<script lang="ts">
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The end of a provider check from the settings (`providers.verified`): each provider that was
   * checked with its result, and the plans that waited for the token and go on now
   * (machine-settings.adoc, A Token Rotated or Replaced).
   */
  let { view }: ScreenProps = $props();

  /** One checked provider, as the state serves it. */
  interface CheckedProvider {
    provider: string;
    name?: string;
    ready?: boolean;
    cause?: string;
  }

  const providers = $derived(view.arrayField<CheckedProvider>('providers'));

  /** The plans that go on, as the state names them: one text, the names divided by commas. */
  const plans = $derived(view.field('plans') ?? '');

  const planCount = $derived(plans.split(',').filter((name) => name.trim() !== '').length);
</script>

<div class="state-card" data-testid="providers-verified">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  {#if planCount > 0}
    <p class="state-card__summary" data-testid="providers-verified-plans">
      {$t('onboard.settings.credential.plans_go_on', { count: planCount, plans })}
    </p>
  {/if}
  {#if providers.length > 0}
    <dl class="detail-list list-rows">
      {#each providers as provider (provider.provider)}
        <div class="detail-row list-row">
          <dt>{provider.name ?? provider.provider}</dt>
          <dd>
            <!-- A row that carries no result says nothing of one: it was checked, no more is known. -->
            {#if provider.ready === true}
              <span aria-hidden="true">✓</span>
              {$t('onboard.providers.verify.ready')}
            {:else if provider.ready === false}
              <span aria-hidden="true">✗</span>
              {$t('onboard.providers.verify.not_ready')}{#if provider.cause}: {provider.cause}{/if}
            {:else if provider.cause}
              {provider.cause}
            {/if}
          </dd>
        </div>
      {/each}
    </dl>
  {/if}
  <ScreenActs {view} />
</div>
