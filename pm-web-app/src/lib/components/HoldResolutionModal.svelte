<script lang="ts">
  import { hasMessage, t, currentLocale } from '../i18n';
  import { formatTime } from '../display/format';
  import { awaitedText, holdCauseText } from '../utils/holdAwaits';
  import { stripControlSequences } from '../utils/outputSafety';
  import type { HoldRecord, HoldResolutionResult } from '../api/client';
  import Dialog from './Dialog.svelte';
  import ConfirmDialog from './ConfirmDialog.svelte';
  import Button from './Button.svelte';
  import TextField from './TextField.svelte';
  import KeyValueList, { type KeyValueItem } from './KeyValueList.svelte';

  /**
   * The dialogue of a hold (work-actions.adoc § #holds): its title, the cause and the facts the
   * runtime reports, and the acts it offers. It is the design `Dialog`; the acts are secondary by
   * the hierarchy and leaving without acting is its ghost act, and an act that cannot be undone
   * opens the act's own `ConfirmDialog` with the operator's reason as a `TextField`.
   */
  export let hold: HoldRecord | null = null;
  export let open = false;
  export let busy = false;
  /** The project whose access a grant names. */
  export let project = '';
  /** What the last act did: released the subject, or showed what still holds. */
  export let outcome: HoldResolutionResult | null = null;
  /** Why the last act failed, shown in the confirmation that stays open until the answer is there. */
  export let failure = '';
  export let onResolve: (payload: { act: string; reason?: string }) => void = () => {};
  export let onClose: () => void = () => {};

  const ACT_KEYS: Record<string, string> = {
    retry: 'control.hold.act.retry',
    retry_now: 'control.hold.act.retry',
    recycle: 'control.hold.act.recycle',
    recycle_worker: 'control.hold.act.recycle',
    observe_now: 'control.hold.act.observe_now',
    cancel_run: 'control.hold.act.cancel_run',
    grant: 'control.hold.act.grant',
    add_credential: 'control.hold.act.add_credential',
    raise_budget: 'control.hold.act.raise_budget',
    accept: 'control.hold.act.accept_change',
    'accept-edit': 'control.hold.act.accept_change',
    show_pr: 'control.hold.act.show_pr',
    rebaseline: 'control.hold.act.rebaseline',
    commit_or_restore: 'control.hold.act.commit_or_restore',
    accept_paths: 'control.hold.act.accept_paths',
    refuse_paths: 'control.hold.act.refuse_paths',
    stage_again: 'control.hold.act.stage_again',
    drop_row: 'control.hold.act.drop_row',
    give_up_removal: 'control.hold.act.give_up_removal',
    give_up_landing: 'control.hold.act.give_up_landing',
    end_plan: 'control.hold.act.end_plan',
    abort: 'control.hold.act.abort_plan',
    cancel_epic: 'control.hold.act.cancel_epic',
  };

  const IRREVERSIBLE = new Set([
    'accept',
    'accept-edit',
    'accept_paths',
    'rebaseline',
    'end_plan',
    'abort',
    'cancel_epic',
    'cancel',
    'give_up_removal',
    'give_up_landing',
    'cancel_run',
    'drop_row',
    'grant',
    'add_credential',
    'raise_budget',
    'commit_or_restore',
  ]);

  let confirming: string | null = null;
  /** Whether the confirmed act was sent and its answer is awaited. */
  let submitted = false;
  let reason = '';

  /** @param act an offered act @returns the catalogue key of its label */
  function actKey(act: string): string {
    if (act === 'cancel') {
      if (hold?.subject_kind === 'epic') return 'control.hold.act.cancel_epic';
      return hold?.kind === 'integrity_hold'
        ? 'control.hold.act.abort_plan'
        : 'control.hold.act.end_plan';
    }
    return ACT_KEYS[act] ?? act;
  }

  /** The pull request number of a `show_pr` act, read from the pull segment of its URL only. */
  function pullRequestNumber(): number {
    const match = /\/(?:pull|merge_requests)\/(\d+)(?:$|[/?#])/.exec(hold?.pull_request_url ?? '');
    return match ? Number.parseInt(match[1], 10) : 0;
  }

  function actLabel(act: string): string {
    const key = actKey(act);
    if (act === 'grant') {
      return $t(key, { project: project || hold?.subject_id || '' });
    }
    if (act === 'show_pr') {
      return $t(key, { number: pullRequestNumber() });
    }
    if (act === 'commit_or_restore') {
      return $t(key, { path: hold?.file_path ?? '' });
    }
    return $t(key);
  }

  /** What an act that cannot be undone does, before the operator confirms it. */
  function explanation(act: string): string {
    if (act === 'accept' || act === 'accept-edit') {
      return $t('control.hold.integrity.no_restore');
    }
    if (act === 'give_up_removal') {
      return $t('control.hold.give_up_removal.explain');
    }
    if (act === 'give_up_landing') {
      return $t('control.hold.give_up_landing.explain');
    }
    if (act === 'rebaseline') {
      return $t('control.hold.rebaseline.explain');
    }
    if (act === 'cancel_run') {
      return $t('control.hold.cancel_run.explain');
    }
    if (act === 'accept_paths') {
      return $t('control.hold.accept_paths.explain');
    }
    if (
      act === 'drop_row' ||
      act === 'grant' ||
      act === 'add_credential' ||
      act === 'raise_budget' ||
      act === 'commit_or_restore'
    ) {
      return '';
    }
    if (act === 'cancel_epic' || (act === 'cancel' && hold?.subject_kind === 'epic')) {
      return $t('control.cancel_epic.afterwards');
    }
    if (act === 'abort' || (act === 'cancel' && hold?.kind === 'integrity_hold')) {
      return $t('control.end.afterwards', { outcome: 'aborted' });
    }
    return $t('control.end.afterwards', { outcome: 'cancelled' });
  }

  /** The acts that end the subject: the one reason rule of the plan and the hold's end. */
  function requiresReason(act: string): boolean {
    return act === 'end_plan' || act === 'abort' || act === 'cancel_epic' || act === 'cancel';
  }

  /** @param text an act's label @returns the label without its trailing ellipsis, for a confirmation */
  function withoutDots(text: string): string {
    return text.replace(/\u2026$/, '');
  }

  function startAct(act: string): void {
    if (IRREVERSIBLE.has(act)) {
      confirming = act;
      submitted = false;
      reason = '';
      return;
    }
    onResolve({ act });
  }

  function confirmAct(): void {
    if (!confirming || busy) return;
    const act = confirming;
    const text = reason.trim();
    // The confirmation stays with its text and a busy sign until the answer is there; a failure
    // stands in it, so the reason can be corrected and sent again.
    submitted = true;
    onResolve(text ? { act, reason: text } : { act });
  }

  function cancelConfirm(): void {
    if (busy) return;
    confirming = null;
    submitted = false;
    reason = '';
  }

  function close(): void {
    if (busy) return;
    confirming = null;
    submitted = false;
    reason = '';
    onClose();
  }

  // A confirmation belongs to the opening it was asked in: a modal its owner closes, or a hold the
  // runtime no longer reports, leaves no pending act behind.
  $: if (!open || hold === null) {
    confirming = null;
    submitted = false;
    reason = '';
  }

  // The answer arrived without a failure: the confirmation closes. A failure keeps it open with
  // the typed text.
  let lastOutcome: HoldResolutionResult | null = null;
  $: if (outcome !== lastOutcome) {
    lastOutcome = outcome;
    if (outcome !== null) {
      submitted = false;
      confirming = null;
      reason = '';
    }
  }

  $: causeSentence = hold === null ? '' : holdCauseText(hold, $t);

  $: title =
    hold === null
      ? ''
      : causeSentence ||
        $t('control.hold.title', {
          kind: stripControlSequences(hold.kind ?? ''),
          name: stripControlSequences(hold.subject_id),
          awaited: hold.awaited?.kind ?? 'other',
        });

  /** The figures of the hold, as the one list of figures: its kind, since when, what it awaits, the tampered file. */
  $: facts = ((): KeyValueItem[] => {
    if (hold === null) {
      return [];
    }
    const kindKey = `control.hold.kind.${hold.kind}`;
    const items: KeyValueItem[] = [
      {
        label: $t('control.hold.kind_label'),
        value: hasMessage(kindKey) ? $t(kindKey) : stripControlSequences(hold.kind ?? ''),
      },
    ];
    if (hold.since) {
      items.push({
        label: $t('control.hold.since_label'),
        value: formatTime(hold.since, 'short', $currentLocale),
      });
    }
    if (hold.awaited) {
      items.push({
        label: $t('control.hold.awaits'),
        value: awaitedText(hold, $t, $currentLocale),
      });
    }
    if (hold.last_tried_at) {
      items.push({
        label: '',
        value: $t('control.hold.tried', {
          count: hold.attempts,
          time: formatTime(hold.last_tried_at, 'short', $currentLocale),
        }),
      });
    }
    if (hold.file_path) {
      items.push(
        { label: $t('control.hold.integrity.file'), value: stripControlSequences(hold.file_path) },
        {
          label: '',
          value: $t('control.hold.integrity.recorded', {
            size: hold.recorded_size ?? 0,
            digest: stripControlSequences(hold.recorded_digest ?? ''),
          }),
        },
        {
          label: '',
          value: $t('control.hold.integrity.current', {
            size: hold.current_size ?? 0,
            digest: stripControlSequences(hold.current_digest ?? ''),
          }),
        },
      );
    }
    return items;
  })();
</script>

{#if hold !== null}
  <Dialog {open} {title} onClose={close} testid="hold-modal">
    {#if outcome}
      <p
        class="hold-modal__outcome"
        data-testid={outcome.released ? 'hold-released' : 'hold-still-held'}
        role="status"
      >
        {#if outcome.released}
          {$t('control.hold.released', {
            subject: stripControlSequences(outcome.subject || hold.subject_id),
          })}
        {:else}
          {$t('control.hold.still_held', {
            cause: holdCauseText({ kind: hold.kind, cause: outcome.cause || hold.cause }, $t),
          })}
        {/if}
      </p>
    {/if}

    <KeyValueList items={facts} />

    {#if failure && !confirming}
      <p class="hold-modal__failure" role="alert" data-testid="hold-failure">{failure}</p>
    {/if}

    <svelte:fragment slot="footer">
      <div class="hold-modal__acts">
        <Button variant="ghost" data-testid="hold-close-button" on:click={close}>
          {$t('common.action.close')}
        </Button>
        {#each hold.acts as act (act)}
          <Button
            variant="secondary"
            data-testid={`hold-act-${act}`}
            disabled={busy}
            on:click={() => startAct(act)}
          >
            {actLabel(act)}
          </Button>
        {/each}
      </div>
    </svelte:fragment>
  </Dialog>
{/if}

{#if confirming}
  <ConfirmDialog
    open={true}
    title={withoutDots(actLabel(confirming))}
    consequences={[explanation(confirming)].filter((line) => line !== '')}
    actionLabel={withoutDots(actLabel(confirming))}
    cancelLabel={$t('common.action.back')}
    {busy}
    confirmDisabled={requiresReason(confirming) && !reason.trim()}
    confirmDisabledReason={$t('control.end.reason_required')}
    testid="hold-confirm"
    onConfirm={confirmAct}
    onClose={cancelConfirm}
  >
    <TextField
      label={$t('control.hold.reason')}
      testid="hold-reason"
      bind:value={reason}
      autocomplete="off"
    />
    {#if failure}
      <p class="hold-modal__failure" role="alert" data-testid="hold-confirm-failure">
        {failure}
      </p>
    {/if}
  </ConfirmDialog>
{/if}

<style>
  .hold-modal__outcome {
    margin: 0;
    padding: var(--space-2);
    border-left: 3px solid var(--color-brand);
    background-color: var(--color-bg-subtle);
    font-size: var(--text-sm);
  }

  .hold-modal__failure {
    margin: 0;
    color: var(--color-danger);
    font-size: var(--text-sm);
  }

  .hold-modal__acts {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-2);
  }

  .hold-modal__acts :global(button) {
    max-inline-size: 100%;
    white-space: normal;
    overflow-wrap: anywhere;
    text-align: start;
  }
</style>
