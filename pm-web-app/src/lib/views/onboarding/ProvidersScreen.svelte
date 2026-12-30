<script lang="ts">
  import AspectChoice, { type ProviderRow } from '../../components/AspectChoice.svelte';
  import { t } from '../../i18n';
  import LaterRunRecorded from './LaterRunRecorded.svelte';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import { isLaterRunState, recordedList } from './laterRun';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * What the machine works with (`providers.select`, `providers.reconfigure`): the providers the
   * operator leaves ticked, each with its variant, are the body of the act.
   */
  let { view }: ScreenProps = $props();

  const providers = $derived(view.arrayField<ProviderRow>('providers'));

  const laterRun = $derived(isLaterRunState(view.state));

  /**
   * The providers a later run proposes as chosen: the ones the machine uses now (`use`, the ids
   * divided by commas). A `use` that is there and empty says that none is in use, and none is
   * ticked. The first run serves no `use` and proposes every available provider.
   */
  const inUse = $derived(laterRun ? recordedList(view.state, 'use') : undefined);

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));
</script>

{#if laterRun && providers.length === 0 && inUse}
  <!-- The providers in use arrived without the rows to choose from: they are shown, and kept. -->
  <LaterRunRecorded
    {view}
    values={inUse}
    keepLabel={$t('onboard.providers.select.action', { count: inUse.length })}
  />
{:else if laterRun && providers.length === 0}
  <LaterRunUnread {view} />
{:else}
  <div class="state-card">
    <div class="state-card__header">
      <StateHeading {view} />
    </div>
    <AspectChoice
      kind="providers"
      {providers}
      chosen={inUse}
      busy={view.busy}
      notOffered={notOffered ? $t(notOffered) : undefined}
      onRecord={(chosen) => {
        const target = ownActOf(view, 'set', 'record');
        if (target) view.onLink(target.id, { providers: chosen });
      }}
    >
      {#snippet wayBack()}<ScreenBack {view} />{/snippet}
    </AspectChoice>
  </div>
{/if}
