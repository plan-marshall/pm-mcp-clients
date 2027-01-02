<script lang="ts" module>
  /** Words an instruction left for a plan the draft no longer has. */
  export interface GoneWords {
    /** The words as the view keeps them: the same object for as long as they wait. */
    kept: object;
    /** The name the plan had when the words were typed. */
    plan: string;
    /** The words. */
    words: string;
  }
</script>

<script lang="ts">
  import { onDestroy, tick } from 'svelte';
  import { t } from '../i18n';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { copyToClipboard } from '../utils/clipboard';
  import Button from './Button.svelte';

  /**
   * The words that wait for a plan a later draft no longer has (starting-work.adoc, the
   * decomposition). No dialogue gives them back, so they stand on the page with the name of their
   * plan, to copy or to drop.
   */
  interface Props {
    /** The words, the oldest first. */
    words: readonly GoneWords[];
    /** Whether dropping waits for an act of the page that is under way. */
    disabled?: boolean;
    /** Drops the words the view keeps as this object. */
    ondrop: (kept: object) => void;
  }

  let { words, disabled = false, ondrop }: Props = $props();

  /** How long the confirmation of a copy stays. */
  const COPIED_MS = 2000;

  /** The words that were copied last, as the view keeps them, while the page says so. */
  let copied = $state.raw<object | null>(null);
  let resetTimer: ReturnType<typeof setTimeout> | undefined;

  /** @param one the words to copy; what became of other rows meanwhile changes nothing */
  async function copy(one: GoneWords): Promise<void> {
    const done = await copyToClipboard(one.words);
    clearTimeout(resetTimer);
    copied = done ? one.kept : null;
    if (done) {
      resetTimer = setTimeout(() => {
        copied = null;
      }, COPIED_MS);
    }
  }

  /** @param kept the words to drop; the act goes with them, so the focus moves on */
  async function drop(kept: object): Promise<void> {
    ondrop(kept);
    await tick();
    await focusOpenedHeading({ onlyIfLost: true });
  }

  onDestroy(() => clearTimeout(resetTimer));
</script>

{#if words.length > 0}
  <ul class="words-gone" data-testid="words-gone">
    {#each words as one, index (one.kept)}
      <li class="words-gone__item">
        <p class="words-gone__line" role="status" id={`words-gone-${index}`}>
          {$t('decomposition.words_gone', { plan: one.plan })}
        </p>
        <p class="words-gone__words">{one.words}</p>
        <div class="words-gone__acts">
          <Button
            variant="secondary"
            size="sm"
            aria-describedby={`words-gone-${index}`}
            onclick={() => void copy(one)}
          >
            {$t('web.common.copy')}
          </Button>
          <Button
            variant="ghost"
            size="sm"
            {disabled}
            aria-describedby={`words-gone-${index}`}
            onclick={() => void drop(one.kept)}
          >
            {$t('decomposition.words_gone.drop')}
          </Button>
          <span class="words-gone__state" aria-live="polite">
            {copied === one.kept ? $t('web.common.copied') : ''}
          </span>
        </div>
      </li>
    {/each}
  </ul>
{/if}

<style>
  .words-gone {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .words-gone__item {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
  }

  .words-gone__line,
  .words-gone__words {
    margin: 0;
    overflow-wrap: anywhere;
  }

  .words-gone__words {
    white-space: pre-wrap;
  }

  .words-gone__acts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .words-gone__state {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
  }
</style>
