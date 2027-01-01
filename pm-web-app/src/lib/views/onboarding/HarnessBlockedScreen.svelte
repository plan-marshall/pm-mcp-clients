<script lang="ts">
  import { t } from '../../i18n';
  import HarnessCommand from './HarnessCommand.svelte';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * A harness that cannot be used as it stands (`harness.blocked`): its name, cause, fix and the
   * acts. A fix that is a command is served as `command` and stands with its Copy and the words
   * that it runs in a terminal of this machine; a fix that only repeats the command is not printed
   * twice.
   *
   * The state names the harness by its id (`harness`); the heading and the act that checks it again
   * name it by the name the scan listed for that id (`view.harnessNames`), as the other screens of
   * the step do, and without a name by the id itself. A state that serves the name itself uses it,
   * and a state that serves no harness at all keeps the heading of every state: the catalogue's
   * title, else its form without a name.
   */
  let { view }: ScreenProps = $props();

  /** The id of the blocked harness, where the state names one. */
  const harnessId = $derived(view.field('harness'));

  /**
   * The name of the blocked harness: as the state names it, else as the scan listed its id, else
   * the id itself, so a reload or another device still names the harness.
   */
  const name = $derived(
    view.field('name') ?? (harnessId ? (view.harnessNames[harnessId] ?? harnessId) : undefined),
  );

  /**
   * @param id the id of a link
   * @returns its words: the check names the harness where its name is known
   */
  function label(id: string): string {
    return id === 'recheck' && name
      ? $t('onboard.harness.blocked.recheck', { name })
      : view.linkLabel(id);
  }

  const command = $derived(view.field('command'));
  const fix = $derived(view.field('fix'));
  const fixSentence = $derived(fix !== undefined && fix !== command ? fix : undefined);
</script>

<div class="state-card">
  <div class="state-card__header">
    {#if name}
      <h1 class="state-card__title" tabindex="-1">
        {$t('onboard.harness.blocked.title', { name })}
      </h1>
    {:else}
      <StateHeading {view} />
    {/if}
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
  <ScreenActs {view} {label} />
</div>

<style>
  .harness-fix {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }
</style>
