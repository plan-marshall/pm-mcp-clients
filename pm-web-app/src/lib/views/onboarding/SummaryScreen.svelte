<script lang="ts">
  import { t } from '../../i18n';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** One recorded aspect of the setup, as the runtime reports it. */
  interface Aspect {
    aspect?: string;
    step?: number;
    summary?: string;
  }

  /**
   * The read-only review of the setup (`onboard.summary`): the runtime's summary and the summary it
   * recorded for each of the steps, with the links that go on.
   */
  let { view }: ScreenProps = $props();

  /** The recorded aspects with a key each: the step, which a summary names once. */
  const aspects = $derived(keyedRows(view.arrayField<Aspect>('aspects'), (aspect) => aspect.step));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ul class="completed-list list-rows" data-testid="setup-summary" {...listRole}>
    {#each aspects as { row: aspect, key } (key)}
      <li class="completed-row list-row completed-row--pair">
        <span class="completed-row__name">
          {$t(`onboard.step.${view.stepKey(aspect.step ?? 0)}`)}
        </span>
        <span class="completed-row__value">{aspect.summary ?? ''}</span>
      </li>
    {/each}
  </ul>
  <ScreenActs {view} />
</div>
