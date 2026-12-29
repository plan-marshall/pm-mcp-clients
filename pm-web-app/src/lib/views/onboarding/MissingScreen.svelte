<script lang="ts">
  import Button from '../../components/Button.svelte';
  import Icon from '../../components/Icon.svelte';
  import { t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import type { ScreenProps } from './screens';

  /**
   * The fallback for a state no screen of the web app claims (UX-P-08 error pattern; PLAN-64
   * deliverable 2): it says the screen is not available here, names the terminal command that
   * shows the state, and offers to read the state again. It never prints the state's id as content.
   *
   * A later run from the settings that cannot be shown says so instead, offers to try again and
   * leads back to the settings (`machine-settings.adoc`, The Aspects): the step is one of the web
   * app's own, so the terminal is not what it lacks. Where the runtime was at work on an earlier
   * change, the card says that and to try again when it is done.
   */
  let { view }: ScreenProps = $props();

  const unopened = $derived(view.unopened);
</script>

<div class="state-card missing-screen" data-testid="missing-screen" role="alert">
  <div class="state-card__header">
    <span class="missing-screen__mark" aria-hidden="true"
      ><Icon name="state.error" size={24} /></span
    >
    {#if unopened}
      <h1 class="state-card__title">{$t('web.onboard.unopened.title')}</h1>
      <p class="state-card__summary">
        {$t(unopened.working ? 'web.onboard.unopened.working' : 'web.onboard.unopened.body')}
      </p>
    {:else}
      <h1 class="state-card__title">{$t('onboard.missing_screen.title')}</h1>
      <p class="state-card__summary">
        {$t('onboard.missing_screen.body', { command: $t('onboard.missing_screen.command') })}
      </p>
    {/if}
  </div>
  {#if unopened}
    <WizardFooter class="state-card__actions">
      {#snippet back()}
        <Button variant="secondary" on:click={unopened.onSettings}>
          {$t('web.settings.back')}
        </Button>
      {/snippet}
      <Button variant="primary" loading={view.busy} on:click={unopened.onRetry}>
        {$t('common.action.retry')}
      </Button>
    </WizardFooter>
  {:else}
    <p class="missing-screen__command">
      <code>{$t('onboard.missing_screen.command')}</code>
    </p>
    <WizardFooter class="state-card__actions">
      {#snippet back()}
        <Button variant="secondary" on:click={view.onBack}>
          {$t('onboard.missing_screen.back')}
        </Button>
      {/snippet}
    </WizardFooter>
  {/if}
</div>

<style>
  .missing-screen__mark {
    display: inline-flex;
    margin-bottom: var(--space-3);
    color: var(--color-danger);
  }

  .missing-screen__command {
    margin: 0;
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    overflow-wrap: anywhere;
  }
</style>
