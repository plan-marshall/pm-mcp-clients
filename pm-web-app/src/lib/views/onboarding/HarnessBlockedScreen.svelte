<script lang="ts">
  import { t } from '../../i18n';
  import HarnessCommand from './HarnessCommand.svelte';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * A harness that cannot be used as it stands (`harness.blocked`): cause, fix and the acts. A fix
   * that is a command is served as `command` and stands with its Copy and the words that it runs in
   * a terminal of this machine; a fix that only repeats the command is not printed twice.
   */
  let { view }: ScreenProps = $props();

  const command = $derived(view.field('command'));
  const fix = $derived(view.field('fix'));
  const fixSentence = $derived(fix !== undefined && fix !== command ? fix : undefined);
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <dl class="detail-list list-rows">
    {#if view.field('cause')}
      <div class="detail-row list-row">
        <dt>{$t('onboard.state.cause')}</dt>
        <dd>{view.field('cause')}</dd>
      </div>
    {/if}
    {#if fixSentence || command}
      <div class="detail-row list-row">
        <dt>{$t('onboard.state.fix')}</dt>
        <dd class="harness-fix">
          {#if fixSentence}<span>{fixSentence}</span>{/if}
          {#if command}<HarnessCommand {command} testid="harness-command" />{/if}
        </dd>
      </div>
    {/if}
  </dl>
  <ScreenActs {view} />
</div>

<style>
  .harness-fix {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }
</style>
