<script lang="ts">
  import { fromStore } from 'svelte/store';
  import Button from '../../components/Button.svelte';
  import { hasMessage, t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
  import ScreenBack from './ScreenBack.svelte';
  import { headingTextsOf, type ScreenProps } from './screens';

  /**
   * A later run that carries what is recorded and no list to choose from: the page shows the
   * recorded value, each entry as a row, and claims nothing more. It does not say that the value
   * could not be read, because it was, and it does not invite a change, because none can be made
   * here. The one act keeps what is recorded; a value with nothing in it has no act but the way
   * back.
   */
  interface Props extends ScreenProps {
    /** What is recorded, one row each, as the state names it. */
    values: readonly string[];
    /** The words of the act that keeps it. */
    keepLabel: string;
    /** What the act sends with the link the runtime preselects. */
    keepBody?: Record<string, unknown>;
  }

  let { view, values, keepLabel, keepBody = {} }: Props = $props();

  /** The active catalogue's translator, so the heading follows a language switch. */
  const translator = fromStore(t);

  const title = $derived(
    headingTextsOf(
      view.state,
      view.field('summary'),
      translator.current,
      hasMessage,
      view.laterRun,
    ).title,
  );

  /** The recorded entries with a key each: a value may name one entry twice. */
  const rows = $derived(keyedRows(values, (value) => value));

  /** The act that keeps the value: the link the runtime preselects, the way back apart. */
  const keep = $derived(view.links.find((link) => link.isPrimary && link.id !== 'back'));
</script>

<div class="state-card" data-testid="later-run-recorded">
  <div class="state-card__header">
    <h1 class="state-card__title" tabindex="-1">{title}</h1>
  </div>
  {#if values.length > 0}
    <ul class="later-run-recorded list-rows" {...listRole}>
      {#each rows as { row, key } (key)}
        <li class="list-row">{row}</li>
      {/each}
    </ul>
    <p class="state-card__next">{$t('web.onboard.reconfigure.recorded')}</p>
  {:else}
    <p class="state-card__next">{$t('web.onboard.reconfigure.recorded_none')}</p>
  {/if}
  <WizardFooter class="state-card__actions">
    {#snippet back()}<ScreenBack {view} />{/snippet}
    {#if keep && values.length > 0}
      <Button variant="primary" loading={view.busy} onclick={() => view.onLink(keep.id, keepBody)}>
        {keepLabel}
      </Button>
    {/if}
  </WizardFooter>
</div>

<style>
  .later-run-recorded {
    margin: 0;
    padding: 0;
    list-style: none;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }
</style>
