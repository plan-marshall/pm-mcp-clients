<script lang="ts">
  import CopyCommand from '../../components/CopyCommand.svelte';
  import { t } from '../../i18n';

  /**
   * A command that repairs a harness (`harness.blocked`, `harness.probe-failed`): the words that it
   * runs in a terminal of this machine, and the command with its visible Copy. The web app runs
   * nothing itself.
   */
  interface Props {
    /** The command, exactly as it is typed. */
    command: string;
    /** The test id of the block, where the screen names one. */
    testid?: string;
  }

  let { command, testid }: Props = $props();
</script>

<span class="harness-command" data-testid={testid}>
  <span class="harness-command__where">{$t('web.onboard.harness.run_in_terminal')}</span>
  <CopyCommand {command} />
</span>

<style>
  .harness-command {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    min-inline-size: 0;
  }

  .harness-command__where {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }
</style>
