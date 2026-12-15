<script lang="ts">
  import { untrack } from 'svelte';
  import { t } from '../i18n';
  import Dialog from './Dialog.svelte';
  import CheckField from './CheckField.svelte';
  import NumberField from './NumberField.svelte';
  import Button from './Button.svelte';
  import FormStatus from './FormStatus.svelte';

  /**
   * Epic settings dialogue (`work-actions.adoc` § An Epic's Settings): shows the epic's existing
   * values (`auto_start`, `overlap_max_files`, `scope`) without inventing origins the epic resource
   * does not serve, and applies editable changes through the host's action callbacks.
   */
  interface Props {
    /** Identifier of the epic whose settings are shown. */
    epicId: string;
    /** Whether the dialogue is open. */
    open?: boolean;
    /** Whether an action is currently running in the host. */
    busy?: boolean;
    /** Current automatic-start value of the epic. */
    autoStart: boolean;
    /** Current common-files limit (`overlap_max_files`) of the epic. */
    commonFiles: number;
    /** Current parallelization scope of the epic (read-only). */
    scope: number;
    /** Whether the epic's own resource is read; without it the scope is unknown. */
    scopeKnown?: boolean;
    /** Number of currently running plans in the epic, or `null` when unknown. */
    running?: number | null;
    /** Whether the epic's current state offers the `auto` act. */
    autoEditable?: boolean;
    /** Reason shown when `auto` is read-only in the current state. */
    autoDisabledReason?: string;
    /** Whether the epic's current state offers the `common_files` act. */
    commonFilesEditable?: boolean;
    /** Reason shown when `common_files` is read-only in the current state. */
    commonFilesDisabledReason?: string;
    /** Refusal or status notice returned by the host for this dialogue. */
    notice?: string;
    /** Optional element that receives focus when the dialogue closes. */
    returnFocusElement?: HTMLElement | null;
    /** Applies the new automatic-start state (`{enabled}`, never a flip). */
    onApplyAuto?: (enabled: boolean) => boolean | void | Promise<boolean | void>;
    /** Applies the new common-files limit (`{count}`). */
    onApplyCommonFiles?: (count: number) => boolean | void | Promise<boolean | void>;
    /** Reports that the operator asked to close the dialogue. */
    onClose?: () => void;
  }

  let {
    epicId,
    open = false,
    busy = false,
    autoStart,
    commonFiles,
    scope,
    scopeKnown = true,
    running = null,
    autoEditable = true,
    autoDisabledReason = '',
    commonFilesEditable = true,
    commonFilesDisabledReason = '',
    notice = '',
    returnFocusElement = null,
    onApplyAuto = () => {},
    onApplyCommonFiles = () => {},
    onClose = () => {},
  }: Props = $props();

  let seededAuto = $state(untrack(() => autoStart));
  let seededCommonFiles = $state(untrack(() => commonFiles));
  let draftAuto = $state(untrack(() => autoStart));
  let draftCommonFiles = $state<number | null>(untrack(() => commonFiles));
  let saved = $state(false);
  let commonFilesError = $state<string | null>(null);

  let wasOpen = false;
  let lastPropAuto = untrack(() => autoStart);
  let lastPropCommonFiles = untrack(() => commonFiles);

  $effect(() => {
    if (open && !wasOpen) {
      wasOpen = true;
      seededAuto = autoStart;
      seededCommonFiles = commonFiles;
      draftAuto = autoStart;
      draftCommonFiles = commonFiles;
      lastPropAuto = autoStart;
      lastPropCommonFiles = commonFiles;
      saved = false;
      commonFilesError = null;
      return;
    }
    if (!open && wasOpen) {
      wasOpen = false;
      return;
    }
    if (autoStart !== lastPropAuto) {
      const autoDirty = draftAuto !== seededAuto;
      lastPropAuto = autoStart;
      seededAuto = autoStart;
      if (!autoDirty) {
        draftAuto = autoStart;
      }
    }
    if (commonFiles !== lastPropCommonFiles) {
      const commonDirty = draftCommonFiles !== seededCommonFiles;
      lastPropCommonFiles = commonFiles;
      seededCommonFiles = commonFiles;
      if (!commonDirty) {
        draftCommonFiles = commonFiles;
      }
    }
  });

  const autoChanged = $derived(autoEditable && draftAuto !== seededAuto);
  const commonFilesChanged = $derived(
    commonFilesEditable && draftCommonFiles !== seededCommonFiles,
  );
  const hasChanges = $derived(autoChanged || commonFilesChanged);

  const saveReason = $derived(
    busy ? undefined : !hasChanges ? $t('control.settings.reason.nothing_changed') : undefined,
  );

  function validateCommonFiles(): boolean {
    if (!commonFilesEditable) {
      commonFilesError = null;
      return true;
    }
    if (
      draftCommonFiles === null ||
      !Number.isFinite(draftCommonFiles) ||
      !Number.isInteger(draftCommonFiles) ||
      draftCommonFiles < 0
    ) {
      commonFilesError = $t('control.epic.settings.common_files_invalid');
      return false;
    }
    commonFilesError = null;
    return true;
  }

  async function save(): Promise<void> {
    if (busy || !hasChanges) return;
    if (commonFilesChanged && !validateCommonFiles()) {
      document.getElementById('epic-settings-common-files')?.focus();
      return;
    }

    saved = false;
    let allApplied = true;

    if (autoChanged) {
      const wantedAuto = draftAuto;
      const applied = await onApplyAuto(wantedAuto);
      if (applied === true) {
        seededAuto = wantedAuto;
      } else {
        allApplied = false;
      }
    }

    if (allApplied && commonFilesChanged && draftCommonFiles !== null) {
      const wantedCount = draftCommonFiles;
      const applied = await onApplyCommonFiles(wantedCount);
      if (applied === true) {
        seededCommonFiles = wantedCount;
      } else {
        allApplied = false;
      }
    }

    saved = allApplied;
  }

  function handleSubmit(event: SubmitEvent): void {
    event.preventDefault();
    void save();
  }
</script>

<Dialog
  {open}
  title={$t('control.epic.settings.dialog_title', { epic: epicId })}
  {onClose}
  {returnFocusElement}
  testid="epic-settings-dialog"
  size="wide"
>
  {#if notice}
    <p class="epic-settings__notice" data-testid="epic-settings-notice" role="status">{notice}</p>
  {/if}

  <form class="epic-settings__form" onsubmit={handleSubmit}>
    <section class="epic-settings__group" data-testid="epic-settings-group">
      <h3>{$t('control.epic.settings.group')}</h3>

      <div class="epic-settings__row" data-testid="epic-settings-row-auto">
        <div class="epic-settings__field">
          {#if autoEditable}
            <CheckField
              id="epic-settings-auto"
              label={$t('control.epic.settings.auto')}
              description={$t('control.epic.settings.auto_hint')}
              checked={draftAuto}
              disabled={busy}
              testid="epic-settings-auto"
              onchange={(checked) => {
                draftAuto = checked;
                saved = false;
              }}
            />
          {:else}
            <div class="epic-settings__readonly" data-testid="epic-settings-auto-readonly">
              <span class="epic-settings__label">{$t('control.epic.settings.auto')}</span>
              <span class="epic-settings__value" data-testid="epic-settings-auto-value">
                {$t('control.epic.settings.auto_state', { mode: autoStart ? 'on' : 'off' })}
              </span>
              {#if autoDisabledReason}
                <p class="epic-settings__reason" data-testid="epic-settings-auto-reason">
                  {autoDisabledReason}
                </p>
              {/if}
            </div>
          {/if}
        </div>
        {#if autoChanged}
          <span class="epic-settings__changed" data-testid="epic-settings-changed-auto">
            {$t('control.settings.changed')}
          </span>
        {/if}
      </div>

      <div class="epic-settings__row" data-testid="epic-settings-row-common-files">
        <div class="epic-settings__field">
          {#if commonFilesEditable}
            <NumberField
              id="epic-settings-common-files"
              label={$t('control.epic.settings.common_files')}
              hint={$t('control.epic.overlap_means', {
                count: draftCommonFiles ?? commonFiles,
              })}
              error={commonFilesError}
              bind:value={draftCommonFiles}
              min={0}
              step={1}
              disabled={busy}
              testid="epic-settings-common-files"
              oninput={() => {
                commonFilesError = null;
                saved = false;
              }}
              onblur={() => {
                validateCommonFiles();
              }}
              onchange={(value) => {
                draftCommonFiles = value;
                validateCommonFiles();
                saved = false;
              }}
            />
          {:else}
            <div class="epic-settings__readonly" data-testid="epic-settings-common-files-readonly">
              <span class="epic-settings__label">{$t('control.epic.settings.common_files')}</span>
              <span
                class="epic-settings__value mono"
                data-testid="epic-settings-common-files-value"
              >
                {commonFiles}
              </span>
              {#if commonFilesDisabledReason}
                <p class="epic-settings__reason" data-testid="epic-settings-common-files-reason">
                  {commonFilesDisabledReason}
                </p>
              {/if}
            </div>
          {/if}
        </div>
        {#if commonFilesChanged}
          <span class="epic-settings__changed" data-testid="epic-settings-changed-common-files">
            {$t('control.settings.changed')}
          </span>
        {/if}
      </div>

      <div class="epic-settings__row" data-testid="epic-settings-row-scope">
        <div class="epic-settings__readonly" data-testid="epic-settings-scope-readonly">
          <span class="epic-settings__label">{$t('control.epic.settings.scope')}</span>
          <span class="epic-settings__value mono" data-testid="epic-settings-scope-value">
            {$t('control.epic.settings.scope_value', {
              running: running ?? '?',
              scope: scopeKnown ? scope : '?',
            })}
          </span>
          <p class="epic-settings__reason" data-testid="epic-settings-scope-ways">
            {$t('control.epic.settings.scope_ways')}
          </p>
        </div>
      </div>
    </section>
  </form>

  <svelte:fragment slot="footer">
    <div class="epic-settings__footer">
      <FormStatus
        message={saved ? $t('control.settings.saved') : ''}
        tone="success"
        id="epic-settings-saved"
      />
      <div class="epic-settings__actions">
        <Button variant="ghost" data-testid="epic-settings-close" onclick={() => onClose()}>
          {$t('control.settings.close')}
        </Button>
        <Button
          variant="primary"
          disabled={busy || !hasChanges}
          disabledReason={saveReason}
          loading={busy}
          onclick={() => void save()}
          data-testid="epic-settings-save"
        >
          {$t('common.action.save')}
        </Button>
      </div>
    </div>
  </svelte:fragment>
</Dialog>

<style>
  .epic-settings__form {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .epic-settings__group {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .epic-settings__group h3 {
    margin: 0;
    font-size: var(--text-base);
  }

  .epic-settings__row {
    display: grid;
    grid-template-columns: minmax(0, 1fr) max-content;
    gap: var(--space-2);
    align-items: start;
    padding: var(--space-1) 0;
  }

  .epic-settings__field {
    min-width: 0;
  }

  .epic-settings__readonly {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .epic-settings__label {
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    color: var(--color-text-primary);
  }

  .epic-settings__value {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .epic-settings__reason {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .epic-settings__changed {
    color: var(--color-attention-text);
    font-size: var(--text-xs);
    font-weight: var(--weight-medium);
  }

  .epic-settings__notice {
    margin: 0 0 var(--space-2) 0;
    padding: var(--space-2);
    border-left: 3px solid var(--color-attention);
    background-color: var(--color-attention-subtle);
    font-size: var(--text-sm);
  }

  .epic-settings__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    inline-size: 100%;
  }

  .epic-settings__actions {
    display: flex;
    gap: var(--space-2);
    margin-inline-start: auto;
  }

  @media (max-width: 480px) {
    .epic-settings__row {
      grid-template-columns: 1fr;
    }
  }
</style>
