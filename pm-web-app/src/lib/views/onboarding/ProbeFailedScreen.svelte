<script lang="ts">
  import { t } from '../../i18n';
  import HarnessCommand from './HarnessCommand.svelte';
  import { keyedRows } from './keyedRows';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** One harness the probe could not use, as the runtime reports it. */
  interface Check {
    harness?: string;
    name?: string;
    result?: string;
    cause?: string;
    /** What repairs it, as a sentence. */
    fix?: string;
    /** The command that repairs it, where one exists. */
    command?: string;
  }

  /**
   * Every harness of the probe failed (`harness.probe-failed`, UC-F-05): what was checked, per
   * harness, with the cause and the fix the runtime names — never a bare state id. Only a command
   * stands in command type, with its Copy and the words that it runs in a terminal of this machine;
   * a fix that is a sentence is set as one.
   */
  let { view }: ScreenProps = $props();

  /** The checks with a key each: the harness, else its name. */
  const checks = $derived(
    keyedRows(view.arrayField<Check>('checks'), (check) => check.harness ?? check.name),
  );
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <dl class="detail-list list-rows" data-testid="probe-checks">
    {#each checks as { row: check, key } (key)}
      <div class="detail-row list-row">
        <dt>{check.name ?? check.harness ?? $t('onboard.state.unknown')}</dt>
        <dd class="probe-check">
          {#if check.cause}<span class="probe-check__cause">{check.cause}</span>{/if}
          {#if check.fix && check.fix !== check.command}
            <span class="probe-check__fix">{check.fix}</span>
          {/if}
          {#if check.command}
            <HarnessCommand
              command={check.command}
              testid={`probe-command-${check.harness ?? check.name ?? key}`}
            />
          {/if}
        </dd>
      </div>
    {/each}
  </dl>
  <ScreenActs {view} />
</div>

<style>
  .probe-check {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .probe-check__cause {
    color: var(--color-text-primary);
  }

  .probe-check__fix {
    color: var(--color-text-secondary);
  }
</style>
