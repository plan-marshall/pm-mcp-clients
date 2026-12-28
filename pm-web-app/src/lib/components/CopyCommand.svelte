<script lang="ts">
  import { onDestroy } from 'svelte';
  import { t } from '../i18n';
  import { copyToClipboard } from '../utils/clipboard';
  import Button from './Button.svelte';

  /**
   * A command for a terminal with a visible Copy beside it (components-tags.adoc: CopyCommand).
   *
   * Unlike a `Chip`, whose value is its own control, the act is written out: a person who reads
   * the command for the first time sees that it can be copied. The confirmation stands outside the
   * button, where a live region is announced, and clears itself; a refused clipboard says nothing
   * rather than claiming a copy that did not happen.
   */
  interface Props {
    /** The command, exactly as it is typed. */
    command: string;
  }

  let { command }: Props = $props();

  /** How long the confirmation stays beside the button. */
  const COPIED_MS = 2000;

  let copied = $state(false);
  let resetTimer: ReturnType<typeof setTimeout> | undefined;

  /** Copies the command and confirms it for a moment. */
  async function copy(): Promise<void> {
    copied = await copyToClipboard(command);
    clearTimeout(resetTimer);
    if (copied) {
      resetTimer = setTimeout(() => {
        copied = false;
      }, COPIED_MS);
    }
  }

  onDestroy(() => clearTimeout(resetTimer));
</script>

<span class="copy-command">
  <code class="copy-command__text">{command}</code>
  <Button
    variant="secondary"
    size="sm"
    aria-label={$t('common.chip.copy', { value: command })}
    on:click={() => void copy()}
  >
    {$t('web.common.copy')}
  </Button>
  <span class="copy-command__state" aria-live="polite">{copied ? $t('web.common.copied') : ''}</span>
</span>

<style>
  .copy-command {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
  }

  .copy-command__text {
    min-inline-size: 0;
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
    overflow-wrap: anywhere;
  }

  .copy-command__state {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }
</style>
