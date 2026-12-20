<script lang="ts">
  import { tick } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import Icon from './Icon.svelte';
  import type { WorkflowValidationResult } from '../api/client';

  interface Props {
    result?: WorkflowValidationResult | null;
    projectLabel?: string;
    outdated?: boolean;
    onPreview?: () => void;
    onSelectLine?: (line: number) => void;
  }

  let {
    result = null,
    projectLabel = '',
    outdated = false,
    onPreview = () => {},
    onSelectLine = (_line: number) => {},
  }: Props = $props();

  /** Whether the band is opened to the findings or to the composed process. */
  let open = $state(false);
  /** The opener button, which holds the focus again after Close. */
  let toggleButton = $state<HTMLButtonElement | null>(null);

  /** The scope the composition is checked against, named in words when no project is chosen. */
  const scopeLabel = $derived(projectLabel || $t('designer.scope.machine'));

  function statusIcon(status: string): 'state.check' | 'state.error' | 'state.dot' {
    if (status === 'passed') return 'state.check';
    if (status === 'failed') return 'state.error';
    return 'state.dot';
  }

  /**
   * @param status a stage's status
   * @returns the result the glyph carries as its accessible name, empty where the visible word
   *   already states it
   */
  function statusResultLabel(status: string): string {
    if (status === 'passed') return $t('designer.validate.result.passed');
    if (status === 'failed') return $t('designer.validate.result.failed');
    return '';
  }

  /** @param status a stage's status @returns the visible word of a stage that did not run */
  function statusNote(status: string): string {
    return status === 'not_run' ? $t('designer.validate.not_run') : '';
  }

  /** Closes the band and gives the focus back to its opener. */
  async function close(): Promise<void> {
    open = false;
    await tick();
    toggleButton?.focus();
  }
</script>

<div class="validation" data-testid="validation-results">
  <div class="validation__bar">
    {#if result}
      <ul class="validation__stages" data-testid="validation-stages">
        {#each result.stages as stage (stage.name)}
          {@const resultLabel = statusResultLabel(stage.status)}
          <li
            class="validation__stage validation__stage--{stage.status}"
            data-testid={`validation-stage-${stage.name}`}
          >
            <span class="validation__glyph" aria-hidden={resultLabel ? undefined : 'true'}
              ><Icon name={statusIcon(stage.status)} size={16} label={resultLabel || undefined} /></span
            >
            <span class="validation__stage-name">
              {$t('designer.validate.stage', { stage: stage.name, project: scopeLabel })}
            </span>
            {#if statusNote(stage.status)}
              <span class="validation__stage-note">{statusNote(stage.status)}</span>
            {/if}
          </li>
        {/each}
      </ul>
    {/if}

    <p class="validation__status" role="status" data-testid="validation-status">
      {#if result}
        {#if outdated}
          <span class="validation__outdated" data-testid="validation-outdated">
            {$t('designer.validate.outdated')}
          </span>
        {:else if result.valid}
          <span class="validation__valid" data-testid="validation-valid">
            <span class="validation__glyph" aria-hidden="true"
              ><Icon name="state.check" size={16} /></span
            >
            <span>{$t('designer.validate.valid')}</span>
          </span>
        {:else}
          <span class="validation__summary" data-testid="validation-summary">
            {$t('designer.validate.findings', { count: result.findings.length })}
          </span>
        {/if}
      {/if}
    </p>

    {#if result}
      <Button
        variant="ghost"
        size="sm"
        onclick={() => (open = !open)}
        aria-expanded={open}
        aria-controls="validation-body"
        bind:buttonElement={toggleButton}
        data-testid="validation-toggle"
      >
        {$t('common.action.details')}
      </Button>
    {/if}
  </div>

  {#if result && open}
    <div class="validation__body" id="validation-body" data-testid="validation-body">
      {#if !outdated && result.valid}
        <div class="validation__actions">
          {#if result.composed}
            <Button variant="ghost" on:click={onPreview} data-testid="preview-button">
              {$t('designer.preview.open')}
            </Button>
          {/if}
          <Button variant="ghost" data-testid="validation-close" on:click={close}>
            {$t('common.action.close')}
          </Button>
        </div>
      {:else if !result.valid}
        <ul class="validation__findings" data-testid="validation-findings">
          {#each result.findings as finding, index (index)}
            <li class="validation__finding" data-testid={`finding-${index}`}>
              <button
                type="button"
                class="validation__finding-button"
                onclick={() => onSelectLine(finding.line)}
              >
                {$t('designer.validate.finding', {
                  rule: finding.rule,
                  line: finding.line,
                  column: finding.column,
                  message: finding.message,
                })}
              </button>
              {#if finding.project}
                <span class="validation__finding-project">{finding.project}</span>
              {/if}
            </li>
          {/each}
        </ul>
        <div class="validation__actions">
          <Button variant="ghost" data-testid="validation-close" on:click={close}>
            {$t('common.action.close')}
          </Button>
        </div>
      {:else}
        <div class="validation__actions">
          <Button variant="ghost" data-testid="validation-close" on:click={close}>
            {$t('common.action.close')}
          </Button>
        </div>
      {/if}
    </div>
  {/if}
</div>

<style>
  .validation {
    flex: 0 0 auto;
    border-top: 1px solid var(--color-border);
    background-color: var(--color-bg-surface);
    padding: var(--space-2) var(--space-4);
    min-height: 2.5rem;
  }

  .validation__bar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2) var(--space-4);
  }

  .validation__stages {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-4);
  }

  .validation__stage {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-sm);
  }

  .validation__stage--failed {
    color: var(--color-danger);
  }

  .validation__stage--not_run {
    color: var(--color-text-muted);
  }

  .validation__glyph {
    font-weight: 700;
  }

  .validation__stage-note {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .validation__status {
    margin: 0;
  }

  .validation__valid {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    color: var(--color-success);
    font-size: var(--text-sm);
    font-weight: 500;
  }

  .validation__outdated {
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .validation__summary {
    color: var(--color-danger);
    font-size: var(--text-sm);
    font-weight: 500;
  }

  .validation__body {
    margin-top: var(--space-2);
  }

  .validation__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    margin-top: var(--space-1);
  }

  .validation__findings {
    list-style: none;
    margin: var(--space-1) 0 0 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .validation__finding {
    font-size: var(--text-sm);
    color: var(--color-danger);
  }

  .validation__finding-button {
    background: none;
    border: none;
    padding: 0;
    font: inherit;
    color: inherit;
    text-align: left;
    text-decoration: underline;
    cursor: pointer;
  }

  .validation__finding-project {
    margin-left: var(--space-2);
    color: var(--color-text-muted);
  }
</style>
