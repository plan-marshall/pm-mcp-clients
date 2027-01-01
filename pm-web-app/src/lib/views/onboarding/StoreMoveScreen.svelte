<script lang="ts">
  import { t } from '../../i18n';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The confirmation of a move of the tokens (`store.confirm-move`): how many tokens go from which
   * store to which, what happens to each, and what an interrupted move leaves behind
   * (onboarding-steps-4-7.adoc, Credentials).
   */
  let { view }: ScreenProps = $props();

  /** The move as the state serves it; `null` where a member is missing, so that no text has a gap. */
  const move = $derived.by(() => {
    const from = view.field('from');
    const to = view.field('to');
    const count = view.state?.count;
    return from && to && typeof count === 'number' ? { from, to, count } : null;
  });

  /** @param id a link of the state @returns its words: the move names the number of its tokens */
  function label(id: string): string {
    return id === 'move' && move
      ? $t('onboard.store.confirm-move.option.move', move)
      : view.linkLabel(id);
  }
</script>

<div class="state-card" data-testid="store-move">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  {#if move}
    <dl class="detail-list list-rows">
      <div class="detail-row list-row">
        <dt>{$t('onboard.store.confirm-move.moves')}</dt>
        <dd>{$t('onboard.store.confirm-move.moves_value', move)}</dd>
      </div>
      <div class="detail-row list-row">
        <dt>{$t('onboard.store.confirm-move.each')}</dt>
        <dd>{$t('onboard.store.confirm-move.each_value')}</dd>
      </div>
      <div class="detail-row list-row">
        <dt>{$t('onboard.store.confirm-move.if_stopped')}</dt>
        <dd>{$t('onboard.store.confirm-move.if_stopped_value')}</dd>
      </div>
    </dl>
  {/if}
  <ScreenActs {view} {label} />
</div>
