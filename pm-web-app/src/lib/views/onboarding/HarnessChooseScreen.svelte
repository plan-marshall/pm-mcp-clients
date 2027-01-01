<script lang="ts">
  import HarnessChoice from '../../components/HarnessChoice.svelte';
  import { t } from '../../i18n';
  import { openMachineAspect } from '../../stores/runtime';
  import { dropHarnessAddDraft } from './harnessAdd';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The harness choice screen (`harness.choose`, its not-logged-in and all-failed variants, and
   * a later run's `harness.choose`): every found harness with what it reports of its tokens.
   *
   * A later run offers `step_out` (or `back`) beside its `set`, so the screen draws that one link
   * the choice itself does not take: leaving the later run returns to the settings, as the design
   * states. Where the state offers `recheck`, the choice draws *Look again*; where it offers `add`,
   * the choice holds it behind the design's *Advanced* disclosure.
   */
  let { view }: ScreenProps = $props();

  // The form for a harness that is not listed was left for the choice: what was typed into it is
  // forgotten, so the form opens the next time with what the state proposes.
  dropHarnessAddDraft();

  /**
   * A later run whose recorded harnesses did not arrive: it serves no harness, or no row that says
   * it is enrolled. Nothing is chosen then: a choice drawn from such rows would propose none of
   * the enrolled harnesses, and recording it would remove them all.
   */
  const noChoice = $derived(
    view.laterRun &&
      !view
        .arrayField('harnesses')
        .some((row) => (row as { enrolled?: unknown } | null)?.enrolled === true),
  );

  const lookAgain = $derived(view.linkBy('recheck'));
  const add = $derived(view.linkBy('add'));

  /** Why the check act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'choose', 'check'));
</script>

{#if noChoice}
  <LaterRunUnread {view} />
{:else}
  <div class="state-card">
    <div class="state-card__header">
      <StateHeading {view} />
    </div>
    <HarnessChoice
      harnesses={view.arrayField('harnesses')}
      busy={view.busy}
      laterRun={view.laterRun}
      onReassign={() => void openMachineAspect('roles')}
      notOffered={notOffered ? $t(notOffered) : undefined}
      onLookAgain={lookAgain ? () => view.onLink(lookAgain.id) : undefined}
      onAdd={add ? () => view.onLink(add.id) : undefined}
      onCheck={(chosen, defaultId) => {
        const target = ownActOf(view, 'choose', 'check');
        if (target) view.onLink(target.id, { harnesses: chosen, default: defaultId });
      }}
    >
      {#snippet wayBack()}<ScreenBack {view} />{/snippet}
    </HarnessChoice>
  </div>
{/if}
