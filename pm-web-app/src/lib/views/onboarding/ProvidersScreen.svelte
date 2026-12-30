<script lang="ts">
  import AspectChoice from '../../components/AspectChoice.svelte';
  import { t } from '../../i18n';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** What the machine works with (`providers.select`, `providers.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <AspectChoice
    kind="providers"
    providers={view.arrayField('providers')}
    busy={view.busy}
    notOffered={notOffered ? $t(notOffered) : undefined}
    onRecord={() => {
      const target = ownActOf(view, 'set', 'record');
      if (target) view.onLink(target.id);
    }}
  >
    {#snippet wayBack()}<ScreenBack {view} />{/snippet}
  </AspectChoice>
</div>
