<script lang="ts">
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * A harness plan-marshall has no profile for (`harness.unknown`): the heading names it, the way
   * back leaves it out, and the act that opens its form names the harness it adds.
   */
  let { view }: ScreenProps = $props();

  const name = $derived(view.field('name'));

  /** @param id a link of the state @returns its words: the act `add` names the harness */
  function label(id: string): string {
    return id === 'add' && name !== undefined
      ? $t('onboard.harness.unknown.add', { name })
      : view.linkLabel(id);
  }
</script>

<div class="state-card" data-testid="harness-unknown">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ScreenActs {view} {label} />
</div>
