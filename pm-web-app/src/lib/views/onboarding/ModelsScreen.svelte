<script lang="ts">
  import Button from '../../components/Button.svelte';
  import ModelsChoice, {
    type ModelHarnessInfo,
    type ModelRow,
  } from '../../components/ModelsChoice.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** The models a plan may use (`catalogue.select`, `catalogue.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** The later run's step out, when the state offers one. */
  const backLink = $derived(view.linkBy('back'));

  // The row names the recommendation ("the recommendation preselected"), and nothing more: the
  // screen reads no `reason`, `rationale` or advice object a state might carry, because no row and
  // no pm-api type publishes them.
  let recommendationText = $derived(view.field('recommendation'));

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

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ModelsChoice
    models={view.arrayField<ModelRow>('models')}
    harnesses={view.arrayField<ModelHarnessInfo>('harnesses')}
    harnessNames={view.harnessNames}
    defaultHarness={view.field('default')}
    recommendation={recommendationText}
    busy={view.busy}
    onRecord={(allowed, modified) => {
      const target = view.linkBy('set', 'record') ?? view.links[view.links.length - 1];
      if (target) view.onLink(target.id, modified ? { models: recordedModels(allowed) } : {});
    }}
  />
  {#if backLink}
    <div class="state-card__actions">
      <Button variant="secondary" loading={view.busy} on:click={() => view.onLink(backLink.id)}>
        {view.linkLabel(backLink.id)}
      </Button>
    </div>
  {/if}
</div>
