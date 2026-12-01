<script lang="ts">
  import Button from '../../components/Button.svelte';
  import { t } from '../../i18n';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The confirmation of the enrolled harnesses (`harness.confirm`, `harness.add-confirm`): what is
   * enrolled, which one is the default, and the links that enrol or go back.
   */
  let { view }: ScreenProps = $props();
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} fallback="onboard.harness.confirm.title" />
  </div>
  {#if view.field('default')}
    <p class="state-card__summary">
      {$t('onboard.harness.choose.default_label')}:
      <span class="mono">{view.field('default')}</span>
    </p>
  {/if}
  <div class="state-card__actions">
    {#each view.links as { id, isPrimary }}
      <Button
        variant={isPrimary ? 'primary' : 'secondary'}
        loading={view.busy}
        on:click={() => view.onLink(id)}
      >
        {view.linkLabel(id)}
      </Button>
    {/each}
  </div>
</div>
