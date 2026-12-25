<script lang="ts">
  import { harnessUsageText, type HarnessTokenInfo } from '../../display/harnessUsage';
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** One harness as the token states report it. */
  interface Harness extends HarnessTokenInfo {
    harness_id?: string;
    name?: string;
  }

  /**
   * How a harness reports its tokens (`harness.tokens-complete`, `-partial`, `-not-reported`):
   * information, never a condition of the choice (onboarding.adoc, What a harness reports).
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ul class="completed-list list-rows" data-testid="token-reporting">
    {#each view.arrayField<Harness>('harnesses') as harness, idx (harness.harness_id ?? harness.name ?? idx)}
      <li class="completed-row list-row completed-row--pair">
        <span class="completed-row__name">{harness.name ?? harness.harness_id ?? ''}</span>
        <span class="completed-row__value">
          {harnessUsageText($t, harness)}
        </span>
      </li>
    {/each}
  </ul>
  <ScreenActs {view} />
</div>
