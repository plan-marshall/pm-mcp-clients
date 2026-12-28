<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import PathText from './PathText.svelte';
  import {
    apiClient,
    type LocalChangesPreview,
    type LocalChangesCaptureResult,
  } from '../api/client';
  import { actFailureText } from '../api/errors';

  /**
   * The checkout's own changes and the capture that lands them (UC-STA-9): each changed file shows
   * its additions and its deletions with their sign, and the capture waits for the operator's
   * confirmation. A capture that cannot run says why, in the control's own description.
   */
  export let projectId = '';
  export let onCaptured: (result: LocalChangesCaptureResult) => void = () => {};

  let preview: LocalChangesPreview | null = null;
  let confirmed = false;
  let reading = false;
  let failed = false;
  let busy = false;
  let error = '';

  onMount(load);

  /** Why the capture cannot run, or `undefined` while it can (a running request shows `loading`). */
  $: captureReason = busy
    ? undefined
    : !preview
      ? failed
        ? $t('git_sources.local.reason.read_failed')
        : $t('git_sources.local.reason.reading')
      : !preview.eligible
        ? $t('git_sources.local.reason.ineligible')
        : !confirmed
          ? $t('git_sources.local.reason.confirm')
          : undefined;

  async function load(): Promise<void> {
    reading = true;
    failed = false;
    error = '';
    try {
      preview = await apiClient.previewLocalChanges(projectId);
    } catch (e) {
      failed = true;
      error = actFailureText(e, $t('error.unknown.fix'));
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
      {$t('git_sources.local.preview', {
        count: preview.changed_files.length,
        branch: preview.branch || '?',
      })}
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

    {#if preview.eligible}
      <p class="local-changes__eligible" data-testid="local-eligible">
        {$t('git_sources.local.eligible', { landing: preview.landing || '?' })}
      </p>
      <label class="local-changes__confirm">
        <input type="checkbox" data-testid="local-confirm" bind:checked={confirmed} />
        <span>{$t('git_sources.local.confirm')}</span>
      </label>
    {:else}
      <p class="local-changes__ineligible" data-testid="local-ineligible">
        {$t('git_sources.local.ineligible', { landing: preview.landing || '?' })}
      </p>
      <p class="local-changes__ineligible" data-testid="local-pm-wf-25">
        {$t('git_sources.local.pm_wf_25')}
      </p>
    {/if}
  {/if}

  {#if error}
    <p class="local-changes__error" data-testid="local-error">
      {$t('git_sources.error', { cause: error })}
    </p>
  {/if}

  <div class="local-changes__capture">
    <Button
      variant="secondary"
      data-testid="local-capture"
      disabled={reading || busy || !preview || !preview.eligible || !confirmed}
      disabledReason={captureReason}
      loading={busy}
      on:click={capture}
    >
      {$t('git_sources.local.capture')}
    </Button>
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
    color: var(--color-danger);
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
