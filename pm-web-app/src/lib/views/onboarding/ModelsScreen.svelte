<script lang="ts">
  import ModelsChoice, {
    type ModelHarnessInfo,
    type ModelRow,
  } from '../../components/ModelsChoice.svelte';
  import { t } from '../../i18n';
  import LaterRunRecorded from './LaterRunRecorded.svelte';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import { isLaterRunState, recordedList } from './laterRun';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** The models a plan may use (`catalogue.select`, `catalogue.reconfigure`). */
  let { view }: ScreenProps = $props();

  // The row names the recommendation ("the recommendation preselected"), and nothing more: the
  // screen reads no `reason`, `rationale` or advice object a state might carry, because no row and
  // no pm-api type publishes them.
  let recommendationText = $derived(view.field('recommendation'));

  let models = $derived(view.arrayField<ModelRow>('models'));
  let harnesses = $derived(view.arrayField<ModelHarnessInfo>('harnesses'));

  /** A later run that serves neither a model nor a harness to type one for: nothing to choose. */
  let noChoice = $derived(
    isLaterRunState(view.state) && models.length === 0 && harnesses.length === 0,
  );

  /** The models the machine allows now, as a later run names them (`allow`). */
  let allowed = $derived(recordedList(view.state, 'allow'));

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));

  /**
   * The recorded entry is the one `catalogue.record` states (`19-…:58-64`: "the allowed models per
   * harness, each with its source (probe or operator) and when") and `ModelCatalogueEntry`
   * (pm-api) types: the harness, the model id and the row's source. The screen's own marks and
   * token figures never travel to the runtime, and a row the state did not label keeps the entry's
   * default (`probe`, `ModelCatalogueEntry.java:38`).
   *
   * @param allowed the rows the operator allowed
   * @returns the `models` body the state's link records
   */
  function recordedModels(allowed: readonly ModelRow[]): Array<Record<string, string>> {
    return allowed.map((row) => ({
      harness_id: row.harness_id,
      model_id: row.model_id,
      source: row.source ?? 'probe',
    }));
  }
</script>

{#if noChoice && allowed}
  <!-- The allowed models arrived without the rows to choose from: they are shown, and kept. -->
  <LaterRunRecorded
    {view}
    values={allowed}
    keepLabel={$t('onboard.catalogue.select.action', { count: allowed.length })}
  />
{:else if noChoice}
  <LaterRunUnread {view} />
{:else}
  <div class="state-card">
    <div class="state-card__header">
      <StateHeading {view} />
    </div>
    <ModelsChoice
      {models}
      {harnesses}
      harnessNames={view.harnessNames}
      defaultHarness={view.field('default')}
      recommendation={recommendationText}
      busy={view.busy}
      notOffered={notOffered ? $t(notOffered) : undefined}
      onRecord={(allowed, modified) => {
        const target = ownActOf(view, 'set', 'record');
        if (target) view.onLink(target.id, modified ? { models: recordedModels(allowed) } : {});
      }}
    >
      {#snippet wayBack()}<ScreenBack {view} />{/snippet}
    </ModelsChoice>
  </div>
{/if}
