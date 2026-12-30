<script lang="ts">
  import { harnessUsageText, type HarnessTokenInfo } from '../../display/harnessUsage';
  import { t } from '../../i18n';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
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

  /** The harnesses with a key each: the id, else the name. */
  const harnesses = $derived(
    keyedRows(
      view.arrayField<Harness>('harnesses'),
      (harness) => harness.harness_id ?? harness.name,
    ),
  );
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ul class="completed-list list-rows" {...listRole} data-testid="token-reporting">
    {#each harnesses as { row: harness, key } (key)}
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
