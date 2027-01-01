<script lang="ts">
  import { t } from '../i18n';
  import type { PlanSettingsRecord } from '../api/client';
  import { displaySettingAspect, displaySettingChoice } from '../display';
  import Dialog from './Dialog.svelte';
  import SelectField from './SelectField.svelte';
  import Button from './Button.svelte';
  import FormStatus from './FormStatus.svelte';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';

  /** A value another client changed while this dialogue was open. */
  interface SettingsConflict {
    aspect: string;
    currentValue: string;
    wantedValue: string;
    revision: number;
  }

  export let planId: string;
  export let settings: PlanSettingsRecord | null = null;
  export let open = false;
  export let busy = false;
  /** A change another client made first, shown until the operator decides. */
  export let conflict: SettingsConflict | null = null;
  /** A refusal or a too-late answer the runtime gave for this dialogue. */
  export let notice = '';
  export let onApply: (payload: {
    aspect: string;
    value: string | null;
    revision: number;
  }) => void | boolean | Promise<void | boolean> = () => {};
  export let onApplyAgain: (payload: {
    aspect: string;
    value: string | null;
    revision: number;
  }) => void | boolean | Promise<void | boolean> = () => {};
  export let onKeepCurrent: () => void = () => {};
  export let onClose: () => void = () => {};

  const GROUPS = ['plan_defaults', 'roles', 'integrations', 'providers'] as const;
  /** The value each aspect carried when the dialogue opened, so a change is visible and countable. */
  let seeded: Record<string, string> = {};
  let chosen: Record<string, string> = {};
  let seededRevision: number | null = null;
  /** Whether the last Save went through, for the form's own `Saved` line. */
  let saved = false;
  /** The fields this Save already applied; their server value is the answer, not a pending edit. */
  let appliedAspects: ReadonlySet<string> = new Set();

  // A new revision is the runtime's value: reseed the fields, so a kept or applied change does not
  // leave the operator's rejected value selected. A field the operator changed and the runtime has
  // not applied yet keeps its pending value, so a Save of several fields never loses one.
  $: if (settings && settings.revision !== seededRevision) {
    seededRevision = settings.revision;
    const server = Object.fromEntries(
      settings.values.map((entry) => [entry.aspect, entry.value ?? '']),
    );
    const next: Record<string, string> = { ...server };
    for (const [aspect, value] of Object.entries(chosen)) {
      if (!appliedAspects.has(aspect) && value !== (seeded[aspect] ?? '')) {
        next[aspect] = value;
      }
    }
    chosen = next;
    seeded = server;
    saved = false;
    // The applied writes are in the new server values, so they are no pending choice any more.
    appliedAspects = new Set();
  }

  function groupFor(aspect: string): string {
    if (aspect.startsWith('role.')) return 'roles';
    if (aspect.startsWith('integration.')) return 'integrations';
    if (aspect.startsWith('provider.')) return 'providers';
    return 'plan_defaults';
  }

  function groups(): string[] {
    if (!settings) return [];
    const present = new Set(settings.values.map((entry) => groupFor(entry.aspect)));
    return GROUPS.filter((group) => present.has(group));
  }

  /** The aspects a Save sends, in the record's order: one payload per changed field. */
  $: changedList = settings
    ? settings.values
        .map((entry) => entry.aspect)
        .filter((aspect) => (chosen[aspect] ?? '') !== (seeded[aspect] ?? ''))
    : ([] as string[]);

  /** Why Save cannot run, or `undefined` while it can (a running Save shows `loading`). */
  $: saveReason = busy
    ? undefined
    : conflict !== null
      ? $t('control.settings.reason.conflict')
      : changedList.length === 0
        ? $t('control.settings.reason.nothing_changed')
        : undefined;

  /** The guard of the dialogue's leaving: it asks while a value is changed and not saved. */
  let leaveGuard: UnsavedChangesGuard | undefined;

  /** Whether this dialogue's Save runs: from its first field to its last, over the gaps between. */
  let saving = false;

  /**
   * Closes the dialogue, as Escape and Close ask for it. A value that was changed and not saved
   * asks first (components-fields.adoc, Submitting); leaving gives the change up, so the dialogue
   * opens again with the values in force and no pending one.
   */
  async function requestClose(): Promise<void> {
    // A save is under way: the dialogue stays until it has settled, so what the runtime refuses
    // is said here, and the value it refused is asked about like any other unsaved one.
    if (saving || busy) return;
    const leave = (await leaveGuard?.canLeave()) ?? true;
    if (!leave) return;
    dropPending();
    onClose();
  }

  /** Puts the values in force back, as leaving the dialogue does. */
  function dropPending(): void {
    chosen = { ...seeded };
    saved = false;
  }

  /** Drops the plan's own value, so the field reads the inherited one again. */
  function inherit(aspect: string): void {
    chosen = { ...chosen, [aspect]: '' };
    markEdited(aspect);
  }

  /**
   * Marks a field the operator changed: its earlier applied marker goes, so a reseed after a refresh
   * keeps the new, unapplied edit instead of taking the server value for an applied one.
   *
   * @param aspect the aspect the operator edited
   */
  function markEdited(aspect: string): void {
    if (appliedAspects.has(aspect)) {
      appliedAspects = new Set([...appliedAspects].filter((entry) => entry !== aspect));
    }
    saved = false;
  }

  /**
   * Keeps the value another client wrote, as the conflict dialogue offers: the field's pending
   * edit goes, so a later Save cannot write the value the operator just discarded.
   */
  function keep(): void {
    if (!conflict) {
      onKeepCurrent();
      return;
    }
    // The value now in force is the server's answer for this field: the edit stops being a
    // change, so the shared Save has nothing left to send for it.
    chosen = { ...chosen, [conflict.aspect]: conflict.currentValue };
    seeded = { ...seeded, [conflict.aspect]: conflict.currentValue };
    saved = false;
    onKeepCurrent();
  }

  /**
   * Sends the value the conflict refused once more, as _Apply again_ asks. A value the runtime
   * applied is the server's from then on: the field stops counting as changed, also where the
   * value was the removal of the plan's own one, which the record answers with the inherited value
   * and never with the empty one that was sent.
   */
  async function applyAgain(): Promise<void> {
    if (!conflict || !settings) return;
    const { aspect, wantedValue, revision } = conflict;
    const revisionBefore = settings.revision;
    const applied = await onApplyAgain({
      aspect,
      value: wantedValue === '' ? null : wantedValue,
      revision,
    });
    if (applied !== true) return;
    if (settings.revision === revisionBefore) {
      // The record is read again after this answer: the reseed takes its value for the applied one.
      seeded = { ...seeded, [aspect]: wantedValue };
      appliedAspects = new Set([...appliedAspects, aspect]);
    } else if (chosen[aspect] === wantedValue) {
      // The record was read again before the answer, while the field still counted as pending: it
      // shows the value now in force.
      chosen = { ...chosen, [aspect]: seeded[aspect] ?? '' };
    }
  }

  /**
   * Applies every changed field with the revision the dialogue's last applied answer carried, then
   * says it saved. The runtime answers each field on its own, so a conflict names the field it
   * belongs to.
   */
  async function save(): Promise<void> {
    if (!settings) return;
    // A conflict is the operator's decision: Save stays out of it until Keep current or Apply again.
    if (conflict) return;
    const aspects = changedList;
    if (aspects.length === 0 || saving) return;
    // The values as they were submitted: every field of this Save is sent from them.
    const submitted = { ...chosen };
    saved = false;
    appliedAspects = new Set();
    saving = true;
    try {
      saved = await sendEach(aspects, submitted);
    } finally {
      saving = false;
    }
  }

  /**
   * @param aspects the changed fields, in the record's order
   * @param submitted the values the Save was pressed with
   * @returns whether the runtime applied every field
   */
  async function sendEach(aspects: string[], submitted: Record<string, string>): Promise<boolean> {
    if (!settings) return false;
    let every = true;
    for (const aspect of aspects) {
      // Each field's own baseline: a refresh that landed after the field before it must not decide
      // this field's.
      const revisionBefore = settings.revision;
      const applied = await onApply({
        aspect,
        value: submitted[aspect] === '' ? null : submitted[aspect],
        revision: settings.revision,
      });
      if (applied !== true) {
        // The dialog stops at the first refusal: its notice and the pending value stay put.
        every = false;
        break;
      }
      // The field is the server's now. A record the write refreshed already reseeded the baseline;
      // only a refresh that did not land leaves it to this line, so a later Save never resends a
      // write that already landed.
      if (settings.revision === revisionBefore) {
        seeded = { ...seeded, [aspect]: submitted[aspect] ?? '' };
      } else if (chosen[aspect] === submitted[aspect]) {
        // The record was read again before the answer, while the field still counted as pending:
        // it shows the value now in force (the inherited one after a removal), not the sent one.
        chosen = { ...chosen, [aspect]: seeded[aspect] ?? '' };
      }
      appliedAspects = new Set([...appliedAspects, aspect]);
    }
    return every;
  }
</script>

<!-- A value that is changed and not saved asks before the dialogue closes or the app leaves it. -->
<UnsavedChangesGuard
  bind:this={leaveGuard}
  dirty={open && changedList.length > 0}
  closes="dialogue"
/>

<Dialog
  {open}
  title={$t('control.settings.title', { plan: planId })}
  onClose={() => void requestClose()}
  testid="settings-modal"
  size="wide"
>
  {#if notice}
    <p class="settings-modal__notice" data-testid="settings-notice" role="status">{notice}</p>
  {/if}

  {#if conflict}
    <div class="settings-modal__conflict" data-testid="settings-conflict" role="alert">
      <h3 class="settings-modal__conflict-title">
        {$t('control.settings.conflict_title')}
      </h3>
      <p>
        {$t('control.settings.conflict', {
          value: displaySettingChoice(conflict.currentValue, $t),
        })}
      </p>
      <dl class="settings-modal__conflict-facts">
        <dt>{$t('control.settings.yours')}</dt>
        <dd data-testid="settings-conflict-yours">
          {displaySettingChoice(conflict.wantedValue, $t)}
        </dd>
        <dt>{$t('control.settings.origin', { origin: 'plan' })}</dt>
        <dd data-testid="settings-conflict-current">
          {displaySettingChoice(conflict.currentValue, $t)}
        </dd>
      </dl>
      <div class="settings-modal__conflict-actions">
        <Button
          variant="secondary"
          disabled={busy}
          data-testid="settings-conflict-keep"
          onclick={() => keep()}
        >
          {$t('control.settings.keep_current')}
        </Button>
        <Button
          variant="primary"
          disabled={busy}
          data-testid="settings-conflict-apply-again"
          onclick={() => void applyAgain()}
        >
          {$t('control.settings.apply_again')}
        </Button>
      </div>
    </div>
  {/if}

  {#if settings}
    <form class="settings-modal__form">
      {#each groups() as group (group)}
        <section class="settings-modal__group list-rows" data-testid={`settings-group-${group}`}>
          <h3>{$t('control.settings.group', { group })}</h3>
          {#each settings.values.filter((entry) => groupFor(entry.aspect) === group) as entry (entry.aspect)}
            <div
              class="settings-modal__row list-row"
              data-testid={`settings-aspect-${entry.aspect}`}
            >
              <div class="settings-modal__field">
                {#if entry.choices && entry.choices.length > 0}
                  <SelectField
                    id={`settings-value-${entry.aspect}`}
                    label={displaySettingAspect(entry.aspect, $t)}
                    value={chosen[entry.aspect] ?? ''}
                    options={[
                      ...(entry.origin === 'plan'
                        ? [{ value: '', label: $t('control.settings.drop_own') }]
                        : []),
                      ...entry.choices.map((choice) => ({
                        value: choice,
                        label: displaySettingChoice(choice, $t),
                      })),
                    ]}
                    testid={`settings-value-${entry.aspect}`}
                    disabled={busy || saving}
                    onchange={(value) => {
                      chosen = { ...chosen, [entry.aspect]: value };
                      markEdited(entry.aspect);
                    }}
                  />
                {:else}
                  <span class="settings-modal__aspect"
                    >{displaySettingAspect(entry.aspect, $t)}</span
                  >
                  <span
                    class="settings-modal__value mono"
                    data-testid={`settings-value-${entry.aspect}`}
                    >{displaySettingChoice(chosen[entry.aspect], $t)}</span
                  >
                {/if}
              </div>

              <span class="settings-modal__origin" data-testid={`settings-origin-${entry.aspect}`}>
                {$t('control.settings.origin', { origin: entry.origin })}
              </span>

              {#if changedList.includes(entry.aspect)}
                <span
                  class="settings-modal__changed"
                  data-testid={`settings-changed-${entry.aspect}`}
                >
                  {$t('control.settings.changed')}
                </span>
              {/if}

              {#if entry.origin === 'plan' && chosen[entry.aspect] !== ''}
                <span class="settings-modal__inherit">
                  <Button
                    variant="ghost"
                    size="sm"
                    disabled={busy || saving}
                    onclick={() => inherit(entry.aspect)}
                    data-testid={`settings-inherit-${entry.aspect}`}
                  >
                    {$t('control.settings.drop_own')}
                  </Button>
                </span>
              {/if}
            </div>
          {/each}
        </section>
      {/each}
    </form>
  {:else}
    <!-- The read that fills the dialogue failed: its Close still stands, so the operator can leave
         it without reloading the page. -->
    <p class="settings-modal__empty">…</p>
  {/if}

  <svelte:fragment slot="footer">
    <div class="settings-modal__footer">
      <FormStatus
        message={saved ? $t('control.settings.saved') : ''}
        tone="success"
        id="settings-saved"
      />
      <div class="settings-modal__actions">
        <Button
          variant="ghost"
          data-testid="settings-close-button"
          disabled={saving || busy}
          onclick={() => void requestClose()}
        >
          {$t('control.settings.close')}
        </Button>
        {#if settings}
          <Button
            variant="primary"
            disabled={busy || saving || conflict !== null || changedList.length === 0}
            disabledReason={saveReason}
            loading={busy}
            onclick={() => void save()}
            data-testid="settings-save"
          >
            {$t('common.action.save')}
          </Button>
        {/if}
      </div>
    </div>
  </svelte:fragment>
</Dialog>

<style>
  .settings-modal__form {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .settings-modal__group {
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .settings-modal__group h3 {
    margin: 0;
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .settings-modal__row {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 9rem 6rem 11rem;
    gap: var(--space-2);
    align-items: end;
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .settings-modal__field {
    grid-column: 1;
    min-inline-size: 0;
  }

  /* A value without choices stands on its own line below its name, never run together with it. */
  .settings-modal__aspect,
  .settings-modal__value {
    display: block;
  }

  .settings-modal__aspect {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .settings-modal__origin {
    grid-column: 2;
  }

  .settings-modal__changed {
    grid-column: 3;
  }

  .settings-modal__inherit {
    grid-column: 4;
    justify-self: end;
  }

  .settings-modal__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
    inline-size: 100%;
  }

  .settings-modal__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-2);
    margin-inline-start: auto;
  }

  .settings-modal__changed {
    color: var(--color-attention-text);
    font-size: var(--text-xs);
    font-weight: var(--weight-medium);
  }

  .settings-modal__notice {
    margin: 0 0 var(--space-2) 0;
    padding: var(--space-2);
    border-left: 3px solid var(--color-attention);
    background-color: var(--color-attention-subtle);
    font-size: var(--text-sm);
  }

  .settings-modal__conflict {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    margin: 0 0 var(--space-3) 0;
    padding: var(--space-3);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
  }

  .settings-modal__conflict-title {
    margin: 0;
    font-size: var(--text-base);
  }

  .settings-modal__conflict-facts {
    display: grid;
    grid-template-columns: max-content 1fr;
    gap: var(--space-1) var(--space-3);
    margin: 0;
    font-size: var(--text-sm);
  }

  .settings-modal__conflict-actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  @media (max-width: 767px) {
    .settings-modal__row {
      grid-template-columns: 1fr;
    }

    .settings-modal__field,
    .settings-modal__origin,
    .settings-modal__changed,
    .settings-modal__inherit {
      grid-column: 1;
    }

    .settings-modal__origin,
    .settings-modal__changed,
    .settings-modal__inherit {
      justify-self: start;
    }
  }
</style>
