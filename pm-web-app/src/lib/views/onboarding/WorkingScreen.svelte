<script lang="ts">
  import { fromStore } from 'svelte/store';
  import Icon from '../../components/Icon.svelte';
  import Spinner from '../../components/Spinner.svelte';
  import WaitingMark from '../../components/WaitingMark.svelte';
  import { hasMessage, t } from '../../i18n';
  import { listRole } from './listRole';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';
  import {
    harnessCheckItems,
    modelProbeItems,
    operatorActs,
    recordedSentence,
    workingItems,
  } from './working';

  /**
   * A state the runtime works in (onboarding.adoc, Frame: Waits).
   *
   * While it works, the waiting mark stands beside the line that says what runs — the model at
   * work where the state names role, harness and model — and each item the state checks is a line
   * of its own, with a spinner until the state says that it is ready or not; where the models are
   * listed, each enrolled harness is a line with what its probe found. A state that reports
   * a finished record shows a tick and the sentence of the record instead, and no wait at all.
   *
   * The runtime works here, so the state offers the operator nothing to press: a link of a working
   * state and the outcomes of a job are not drawn.
   */
  let { view }: ScreenProps = $props();

  /** The active catalogue's translator, so the words follow a language switch. */
  const translator = fromStore(t);
  const catalogue = $derived({ t: translator.current, has: hasMessage });

  const served = $derived(view.state as Record<string, unknown> | null);
  const recorded = $derived(recordedSentence(served, catalogue));
  /** The states that list the models of the enrolled harnesses, alone or before the advice. */
  const MODEL_PROBE_STATES = new Set(['catalogue.models', 'catalogue.advise']);

  /** Whether this state lists the models: its lines are results and stand before what runs. */
  const listsModels = $derived(
    typeof served?.state === 'string' && MODEL_PROBE_STATES.has(served.state),
  );
  const items = $derived(
    listsModels ? modelProbeItems(served, catalogue) : workingItems(served, catalogue),
  );
  /** The harnesses the check of the chosen ones runs for, each with its checks. */
  const harnessChecks = $derived(
    served?.state === 'harness.probe' ? harnessCheckItems(served, catalogue) : [],
  );
  const acts = $derived(operatorActs(served, view.links));

  const role = $derived(view.field('role'));
  const harness = $derived(view.field('harness'));
  const model = $derived(view.field('model'));

  /** What runs: the model at work where the state names all three of its parts. */
  const running = $derived(
    role && harness && model
      ? translator.current('common.model.working', { role, harness, model })
      : translator.current('web.onboard.working'),
  );
</script>

{#snippet lines()}
  <ul class="working-items list-rows" data-testid="working-items" {...listRole}>
    {#each items as item (item.id)}
      <li class="working-item list-row" data-mark={item.mark}>
        <span class="working-item__name">{item.name}</span>
        {#if item.mark === 'running'}
          <Spinner size="1rem" label={item.word} />
        {:else}
          <span class="working-item__state">
            <Icon name={item.mark === 'ok' ? 'state.check' : 'state.error'} size={16} />
            <span>{item.word}</span>
          </span>
        {/if}
      </li>
    {/each}
  </ul>
{/snippet}

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  {#if recorded !== null}
    <p class="working-recorded" data-testid="working-recorded">
      <span class="working-recorded__mark" aria-hidden="true">
        <Icon name="state.check" size={16} />
      </span>
      <span>{recorded}</span>
    </p>
  {:else}
    {#if items.length > 0 && listsModels}
      {@render lines()}
    {/if}
    <div class="model-working">
      <WaitingMark label={running} />
      {#if view.field('tokens')}
        <p class="model-working__estimate">{view.field('tokens')}</p>
      {/if}
    </div>
    {#if items.length > 0 && !listsModels}
      {@render lines()}
    {/if}
    {#if harnessChecks.length > 0}
      <ul class="harness-checks" data-testid="harness-checks" {...listRole}>
        {#each harnessChecks as harness (harness.id)}
          <li class="harness-check" data-testid="harness-check" data-mark={harness.mark}>
            <div class="working-item" data-mark={harness.mark}>
              <span class="working-item__name">
                {harness.name}
                {#if harness.isDefault}
                  <span class="harness-check__default" data-testid="harness-check-default"
                    >{$t('onboard.harness.choose.default_label')}</span
                  >
                {/if}
              </span>
              {#if harness.mark === 'running'}
                <Spinner size="1rem" label={harness.word} />
              {:else}
                <span class="working-item__state" data-testid="harness-check-state">
                  <Icon name={harness.mark === 'ok' ? 'state.check' : 'state.error'} size={16} />
                  <span>{harness.word}</span>
                </span>
              {/if}
            </div>
            {#if harness.lines.length > 0}
              <ul class="harness-check__lines" {...listRole}>
                <!-- A check the state names twice has two lines: the place tells them apart. -->
                {#each harness.lines as line, place (`${line.id} ${place}`)}
                  <li
                    class="harness-check__line"
                    data-testid="harness-check-line"
                    data-mark={line.mark}
                  >
                    {#if line.mark === 'running'}
                      <Spinner size="1rem" label={$t('onboard.harness.probe.checking')} />
                    {:else}
                      <Icon
                        name={line.mark === 'ok' ? 'state.check' : 'state.error'}
                        size={16}
                        label={line.result}
                      />
                    {/if}
                    <span>{line.text}</span>
                  </li>
                {/each}
              </ul>
            {/if}
          </li>
        {/each}
      </ul>
    {/if}
    <p class="model-working__note" data-testid="working-leave-note">
      {$t('common.model.leave_note')}
    </p>
  {/if}
  <ScreenActs {view} links={acts} />
</div>
