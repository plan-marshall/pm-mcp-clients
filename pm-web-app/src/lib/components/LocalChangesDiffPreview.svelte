<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import { displayUnit } from '../display';
  import Button from './Button.svelte';
  import ErrorState from './ErrorState.svelte';
  import PathText from './PathText.svelte';
  import {
    apiClient,
    type LocalChangesPreview,
    type LocalChangesCaptureResult,
  } from '../api/client';
  import { actFailureText, errorCodeOf } from '../api/errors';

  /**
   * The checkout's own changes (UC-STA-9): each changed file shows its additions and its deletions
   * with their sign. A preview that cannot be taken says why in one sentence, with the landing's
   * name or that the checkout has no changes left; a preview that could not be read says so and
   * offers the read again.
   *
   * The acts are the caller's where it fills the slot `acts` (the start adds the preview as a
   * source); left empty, the capture that lands the changes stands there and waits for the
   * operator's confirmation. The sentence of a preview that cannot be taken is printed once, above
   * the acts: an act it holds back carries it as its description (`showReason={false}`).
   */
  export let projectId = '';
  export let onCaptured: (result: LocalChangesCaptureResult) => void = () => {};

  // Cast, not annotated: an annotation would narrow the value the slot `acts` is given to `null`.
  let preview = null as LocalChangesPreview | null;
  let confirmed = false;
  let reading = false;
  /** The code of the failed read, or `null` where the preview was read or is being read. */
  let failure: string | null = null;
  let busy = false;
  let error = '';

  /** The reason of a preview the checkout has no changes for any more. */
  const NO_LOCAL_CHANGES = 'no_local_changes';

  onMount(load);

  $: ineligible = preview !== null && !preview.eligible;
  // A checkout with nothing left to capture is not a landing that refuses the changes.
  $: ineligibleSentence =
    preview?.reason === NO_LOCAL_CHANGES
      ? $t('start.cause.no_local_changes')
      : $t('start.sources.local_changes_landing', { landing: displayUnit(preview?.landing, $t) });
  $: captureReason = reasonOf(busy, preview, failure, confirmed, ineligibleSentence);

  /**
   * @returns why the capture cannot run, or `undefined` while it can (a running request shows
   *   `loading`)
   */
  function reasonOf(
    running: boolean,
    shown: LocalChangesPreview | null,
    failed: string | null,
    agreed: boolean,
    sentence: string,
  ): string | undefined {
    if (running) return undefined;
    if (shown === null) {
      return failed === null
        ? $t('git_sources.local.reason.reading')
        : $t('git_sources.local.reason.read_failed');
    }
    if (!shown.eligible) return sentence;
    return agreed ? undefined : $t('git_sources.local.reason.confirm');
  }

  async function load(): Promise<void> {
    reading = true;
    failure = null;
    error = '';
    try {
      preview = await apiClient.previewLocalChanges(projectId);
    } catch (e) {
      failure = errorCodeOf(e);
    } finally {
      reading = false;
    }
  }

  async function capture(): Promise<void> {
    busy = true;
    error = '';
    try {
      const result = await apiClient.captureLocalChanges(projectId, preview?.preview_id);
      onCaptured(result);
    } catch (e) {
      error = actFailureText(e, $t('error.unknown.fix'));
    } finally {
      busy = false;
    }
  }
</script>

<div class="local-changes" data-testid="local-changes">
  {#if preview}
    <p class="local-changes__summary" data-testid="local-preview">
      {preview.branch
        ? $t('git_sources.local.preview', {
            count: preview.changed_files.length,
            branch: preview.branch,
          })
        : $t('start.local_changes.changed_files', { count: preview.changed_files.length })}
    </p>

    <ul class="local-changes__files list-rows" data-testid="local-files">
      {#each preview.changed_files as file (file.path)}
        <li class="local-changes__file list-row" data-testid="local-file">
          <PathText path={file.path} />
          <span class="local-changes__add" data-testid="local-additions">
            {$t('git_sources.local.line_additions', { additions: file.additions })}
          </span>
          <span class="local-changes__del" data-testid="local-deletions">
            {$t('git_sources.local.line_deletions', { deletions: file.deletions })}
          </span>
        </li>
      {/each}
    </ul>

    {#if ineligible}
      <p class="local-changes__ineligible" data-testid="local-ineligible">
        {ineligibleSentence}
      </p>
    {/if}
  {:else if reading}
    <p class="local-changes__status" data-testid="local-reading">
      {$t('git_sources.local.reason.reading')}
    </p>
  {:else if failure !== null}
    <ErrorState
      code={failure}
      actionLabel={$t('common.action.retry')}
      onAct={() => void load()}
      titleLevel={4}
      compact
    />
  {/if}

  {#if error}
    <p class="local-changes__error" role="alert" data-testid="local-error">
      {$t('git_sources.error', { cause: error })}
    </p>
  {/if}

  <div class="local-changes__acts">
    <slot name="acts" {preview} {ineligibleSentence}>
      {#if preview?.eligible}
        <p class="local-changes__eligible" data-testid="local-eligible">
          {$t('git_sources.local.eligible', { landing: displayUnit(preview.landing, $t) })}
        </p>
        <label class="local-changes__confirm">
          <input type="checkbox" data-testid="local-confirm" bind:checked={confirmed} />
          <span>{$t('git_sources.local.confirm')}</span>
        </label>
      {/if}
      <div class="local-changes__capture">
        <Button
          variant="secondary"
          data-testid="local-capture"
          disabled={reading || busy || !preview?.eligible || !confirmed}
          disabledReason={captureReason}
          showReason={preview !== null && !ineligible}
          loading={busy}
          on:click={capture}
        >
          {$t('git_sources.local.capture')}
        </Button>
      </div>
    </slot>
  </div>
</div>

<style>
  .local-changes {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .local-changes__files {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .local-changes__file {
    display: flex;
    justify-content: space-between;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-family: var(--font-mono);
    font-size: var(--text-sm);
  }

  /* The counts keep their width; the path beside them gives way in its middle (`PathText`). */
  .local-changes__add {
    flex: 0 0 auto;
    margin-inline-start: auto;
    color: var(--color-success);
  }

  .local-changes__del {
    flex: 0 0 auto;
    color: var(--color-danger);
  }

  .local-changes__ineligible,
  .local-changes__error {
    margin: 0;
    color: var(--color-danger);
  }

  .local-changes__status {
    margin: 0;
    color: var(--color-text-muted);
  }

  .local-changes__acts {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .local-changes__confirm {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    min-height: 44px;
  }

  .local-changes__capture {
    display: flex;
    align-self: flex-start;
  }

  @media (max-width: 480px) {
    .local-changes__capture {
      align-self: stretch;
    }

    .local-changes__capture :global(.btn) {
      flex: 1;
    }
  }
</style>
