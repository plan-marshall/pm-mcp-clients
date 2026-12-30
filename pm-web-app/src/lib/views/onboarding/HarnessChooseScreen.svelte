<script lang="ts">
  import HarnessChoice from '../../components/HarnessChoice.svelte';
  import { t } from '../../i18n';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The harness choice screen (`harness.choose`, its not-logged-in and all-failed variants, and
   * `harness.reconfigure`): every found harness with what it reports of its tokens.
   *
   * A later run offers `back` beside its `set`, so the screen draws that one link the choice itself
   * does not take: leaving the later run returns to the settings, as the design states. The first
   * run's `add` action is not drawn here; it belongs behind the design's *Advanced* disclosure.
   */
  let { view }: ScreenProps = $props();

  /** Why the check act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'choose', 'check'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <HarnessChoice
    harnesses={view.arrayField('harnesses')}
    busy={view.busy}
    notOffered={notOffered ? $t(notOffered) : undefined}
    onCheck={(chosen, defaultId) => {
      const target = ownActOf(view, 'choose', 'check');
      if (target) view.onLink(target.id, { harnesses: chosen, default: defaultId });
    }}
  >
    {#snippet wayBack()}<ScreenBack {view} />{/snippet}
  </HarnessChoice>
</div>
