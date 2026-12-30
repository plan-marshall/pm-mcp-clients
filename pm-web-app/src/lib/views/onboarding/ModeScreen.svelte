<script lang="ts">
  import { t } from '../../i18n';
  import Button from '../../components/Button.svelte';
  import MascotFigure from '../../components/MascotFigure.svelte';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { listRole } from './listRole';
  import type { ScreenProps } from './screens';

  /**
   * The mode screen (`onboard.mode`, `onboard.entry`): the eight steps the machine goes through,
   * and the two ways to begin.
   */
  let { view }: ScreenProps = $props();

  /** The height of the start's figure in px (`onboarding.adoc`, Start). */
  const START_FIGURE_HEIGHT = 240;
</script>

<div class="state-card">
  <div class="state-card__header">
    <h1 class="state-card__title">{$t('onboard.entry.title')}</h1>
    <p class="state-card__summary">
      {$t('web.onboard.entry.intro', { steps: view.machineSteps.length })}
    </p>
    <!-- A declined consent led back here (the automatic run's): the place stands before its line. -->
    <div class="state-card__nothing" role="status">
      {#if view.declinedConsent !== null}
        <p>{$t('common.consent.nothing_done')}</p>
      {/if}
    </div>
  </div>

  <div class="steps-start">
    <ol class="steps-overview list-rows" data-testid="steps-overview" {...listRole}>
      {#each view.machineSteps as step (step)}
        <li>
          <strong>{step}. {$t(`onboard.step.${view.stepKey(step)}`)}</strong>
          ─ {$t(`onboard.entry.step.${view.stepKey(step)}`)}
        </li>
      {/each}
    </ol>
    <!-- Decorative, and without a box on a phone, where the list takes the width. -->
    <div class="steps-start__figure">
      <MascotFigure pose="welcome" height={START_FIGURE_HEIGHT} />
    </div>
  </div>

  <WizardFooter class="state-card__actions">
    {#if view.links.length > 0}
      {#each view.links as { id, isPrimary } (id)}
        <Button
          variant={isPrimary ? 'primary' : 'secondary'}
          loading={view.busy}
          on:click={() => view.onLink(id)}
        >
          {#if id === 'auto'}
            {$t('onboard.mode.auto')}
          {:else if id === 'begin'}
            {$t('onboard.mode.guided')}
          {:else}
            {view.linkLabel(id)}
          {/if}
        </Button>
      {/each}
    {:else}
      <Button variant="secondary" loading={view.busy} on:click={view.onAuto}>
        {$t('onboard.mode.auto')}
      </Button>
      <Button variant="primary" loading={view.busy} on:click={() => view.onLink('begin')}>
        {$t('onboard.mode.guided')}
      </Button>
    {/if}
  </WizardFooter>
</div>
