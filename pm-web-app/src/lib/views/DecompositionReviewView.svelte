<script lang="ts">
  import { t } from '../i18n';
  import Icon from '../components/Icon.svelte';
  import Button from '../components/Button.svelte';
  import Compose from '../components/Compose.svelte';
  import CountBadge from '../components/CountBadge.svelte';
  import VoiceInput from '../components/VoiceInput.svelte';
  import KeyValueList, { type KeyValueItem } from '../components/KeyValueList.svelte';
  import type {
    DecompositionCheckFinding,
    EpicDecomposition,
    StagedPlanRecord,
    WorkstreamRecord,
  } from '../api/client';
  import { checkReason, failingChecks, unplacedChecks } from '../display/decompositionPlans';
  import { uniqueId } from '../utils/uniqueId';
  import UnsavedChangesGuard from '../forms/UnsavedChangesGuard.svelte';
  import WordsGone from '../components/WordsGone.svelte';
  import { cutLine, planOf, workstreamOfPlan, type ChangedPlan } from './decompositionDiff';

  export let decomposition: EpicDecomposition | null = null;
  export let readBack: ChangedPlan | null = null;
  export let busy = false;
  /** The project of the start, which a dictation names. */
  export let project: string | undefined = undefined;
  /**
   * Sends an instruction about one plan, or about a new one (`null`). It answers `false` where the
   * instruction was refused: the form then stands with its words.
   */
  export let onInstruct: (planId: string | null, instruction: string) => Answer = () => true;
  export let onAccept: () => void = () => {};
  export let onInstructAgain: () => void = () => {};
  export let onDiscard: () => void = () => {};
  /** Sends the instruction of a new draft; it answers as `onInstruct` does. */
  export let onDraftAgain: (instruction: string) => Answer = () => true;
  /** Agrees to the draft as it stood at the press, which a question may have outlasted. */
  export let onAgree: (agreedTo: EpicDecomposition) => void = () => {};
  export let onChat: () => void = () => {};
  /** The replies that arrived while the draft's chat was hidden, counted on its act. */
  export let chatCount = 0;

  /** What sending an instruction answers: `false` for a refusal, at once or once it is known. */
  type Answer = boolean | void | Promise<boolean | void>;

  /** One instruction form at a time: an edit of one plan, an added plan, or a new draft. */
  type FormKind = 'edit' | 'add' | 'draft';
  interface FormTarget {
    kind: FormKind;
    planId: string | null;
  }

  /** Words that wait for a form, with the name its plan had when they were typed. */
  interface WaitingWords extends FormTarget {
    planName: string;
    text: string;
  }

  let formKind: FormKind | null = null;
  let formPlanId: string | null = null;
  let instruction = '';
  let editing: string | null = null;
  let adding = false;
  let drafting = false;
  $: editing = formKind === 'edit' ? formPlanId : null;
  $: adding = formKind === 'add';
  $: drafting = formKind === 'draft';
  /** Whether an instruction is sent and not answered: its words stay, held, until it is. */
  let sending = false;
  /** The guard of the form's leaving: it asks while the form or a waiting text holds words. */
  let formGuard: UnsavedChangesGuard | undefined;
  /** The instruction last sent, with its form, which _Instruct again_ opens again. */
  let lastSent: (FormTarget & { words: string }) | null = null;
  /**
   * Words heard while an instruction of a form was sent and the instruction was taken, kept for
   * that form's next opening so nothing dictated is lost.
   */
  let pendingWords: WaitingWords[] = [];
  /** The text a dictation heard during sending holds for the open field. */
  let waitingWords = '';
  /** Whether the acts of the review are held: by the page's act, or by an instruction under way. */
  let held = false;
  $: held = busy || sending;
  /** The id of the hint that says the change stays, which the closing act is described by. */
  const closeHintId = uniqueId('read-back-hint');

  $: failures = failingChecks(decomposition);
  /** The failing checks no row says: they stand above the workstreams, each with its reason. */
  $: unplaced = unplacedChecks(decomposition);
  $: plans = (decomposition?.workstreams ?? []).flatMap((stream) => stream.staged_plans);
  /**
   * Whether an open form holds an instruction that was typed and not sent; one that is being sent
   * is no unsent text.
   */
  $: instructionTyped = formKind !== null && !sending && instruction.trim().length > 0;
  /** The waiting words whose plan a later draft no longer has: no form gives them back. */
  $: goneWords = pendingWords.filter((one) => planIsGone(decomposition, one.planId));
  /** Whether the review holds words that leaving would lose: the form's or those waiting for it. */
  $: formTyped = instructionTyped || pendingWords.length > 0;

  /**
   * @param kind the form
   * @param planId the plan of an edit form, or `null`
   * @returns whether that form is the open one
   */
  function formIs(kind: FormKind, planId: string | null): boolean {
    return formKind === kind && formPlanId === planId;
  }

  /**
   * @param kind the form
   * @param planId the plan of an edit form, or `null`
   * @returns the words heard for that form, taken from the waiting list
   */
  function takePending(kind: FormKind, planId: string | null): string {
    const index = pendingWords.findIndex((one) => one.kind === kind && one.planId === planId);
    if (index < 0) return '';
    const found = pendingWords[index];
    pendingWords = [...pendingWords.slice(0, index), ...pendingWords.slice(index + 1)];
    return found?.text ?? '';
  }

  /**
   * @param shown the draft that is shown
   * @param planId the plan words wait for, or `null` for an added plan or a new draft
   * @returns whether the draft no longer has that plan
   */
  function planIsGone(shown: EpicDecomposition | null, planId: string | null): boolean {
    return planId !== null && shown !== null && planOf(shown, planId) === null;
  }

  /** @param index the place of the words in the list of those whose plan is gone */
  function dropGone(index: number): void {
    const dropped = goneWords[index];
    pendingWords = pendingWords.filter((one) => one !== dropped);
  }

  /**
   * Agrees to the draft. The commit ends the review, so words that are typed or wait are asked
   * about first, as closing their form does.
   */
  async function agree(): Promise<void> {
    const agreedTo = decomposition;
    if (formTyped && !((await formGuard?.canLeave('step')) ?? true)) return;
    // The question can outlast the draft it was asked over: the agreement is to the draft pressed on.
    if (agreedTo === null || held || failures.length > 0) return;
    onAgree(agreedTo);
  }

  /**
   * @param first words already in the form
   * @param second words heard for it
   * @returns both, one after the other, when both are there
   */
  function joinWords(first: string, second: string): string {
    const left = first.trimEnd();
    const right = second.trimStart();
    if (!left) return right;
    if (!right) return left;
    return `${left} ${right}`;
  }

  /** Opens one form with its words, closing any other. */
  function openForm(kind: FormKind, planId: string | null, words = ''): void {
    formKind = kind;
    formPlanId = planId;
    instruction = words;
    waitingWords = '';
  }

  /**
   * Asks before words leave the form, once per way out.
   *
   * @returns whether the form may be closed or changed
   */
  async function mayLeaveForm(): Promise<boolean> {
    if (!instructionTyped) return true;
    return (await formGuard?.canLeave()) ?? true;
  }

  /** Closes the open form, asking first while it holds words. */
  async function closeForm(): Promise<void> {
    if (held) return;
    if (instructionTyped && !(await mayLeaveForm())) return;
    instruction = '';
    formKind = null;
    formPlanId = null;
    waitingWords = '';
  }

  /**
   * Opens the form asked for, asking first while the open one holds words.
   *
   * @param kind the form
   * @param planId the plan of an edit form, or `null`
   */
  async function switchForm(kind: FormKind, planId: string | null): Promise<void> {
    if (held || formIs(kind, planId)) return;
    if (instructionTyped && !(await mayLeaveForm())) return;
    openForm(kind, planId, takePending(kind, planId));
  }

  /**
   * Sends the words of the open form and keeps them until the instruction is answered: a refusal
   * leaves the form as it was, and only an instruction that was taken closes it. Words dictated
   * while it was sent wait for that form's next opening.
   *
   * @param send the act that sends the words
   * @param target the form that sends them
   */
  async function sendInstruction(
    send: (text: string) => Answer,
    target: FormTarget,
  ): Promise<void> {
    const text = instruction.trim();
    if (!text || sending) return;
    sending = true;
    // The instruction itself may remove the plan: its name is kept from the draft it was typed over.
    const planName =
      (target.planId && decomposition && planOf(decomposition, target.planId)?.title) ||
      (target.planId ?? '');
    try {
      if ((await send(text)) === false) return;
      const late = waitingWords.trim();
      waitingWords = '';
      lastSent = { ...target, words: text };
      instruction = '';
      formKind = null;
      formPlanId = null;
      if (late) pendingWords = [...pendingWords, { ...target, planName, text: late }];
    } finally {
      sending = false;
    }
  }

  /**
   * Sends the instruction the person typed, and nothing else: the objective is the plan's own and
   * is what the runtime keeps, so the message stays the one the base sent.
   */
  function submitInstruct(): void {
    if (formKind === null) return;
    const target: FormTarget = {
      kind: formKind,
      planId: formKind === 'edit' ? formPlanId : null,
    };
    void sendInstruction((text) => onInstruct(target.planId, text), target);
  }

  function submitDraft(): void {
    if (formKind === null) return;
    const target: FormTarget = { kind: formKind, planId: null };
    void sendInstruction((text) => onDraftAgain(text), target);
  }

  /**
   * Goes back to the words of the read-back's instruction: the form opens with the words sent
   * last and sends nothing by itself.
   */
  function instructAgain(): void {
    if (!readBack) return;
    // A removed plan has nothing to instruct again; a whole-draft read-back carries both cuts.
    if (readBack.planId !== '' && !readBack.after) return;
    const draftLast = lastSent;
    const target: FormTarget = readBack.planId
      ? lastSent && (lastSent.kind !== 'edit' || lastSent.planId === readBack.planId)
        ? { kind: lastSent.kind, planId: lastSent.planId }
        : { kind: 'edit', planId: readBack.planId }
      : draftLast && draftLast.kind !== 'edit'
        ? { kind: draftLast.kind, planId: draftLast.planId }
        : { kind: 'draft', planId: null };
    const sent =
      lastSent && lastSent.kind === target.kind && lastSent.planId === target.planId
        ? lastSent.words
        : '';
    const heard = takePending(target.kind, target.planId);
    openForm(target.kind, target.planId, joinWords(sent, heard));
    onInstructAgain();
  }

  $: beforeStream =
    readBack?.planId && readBack.beforeCut
      ? workstreamOfPlan(readBack.beforeCut, readBack.planId)
      : null;
  $: afterStream =
    readBack?.planId && readBack.afterCut
      ? workstreamOfPlan(readBack.afterCut, readBack.planId)
      : null;

  function rowsOf(stream: WorkstreamRecord): StagedPlanRecord[] {
    return stream.staged_plans;
  }

  function failed(planId: string): boolean {
    return failures.some((finding) => finding.affected_plans.includes(planId));
  }

  function findingText(
    finding: DecompositionCheckFinding,
    planId: string,
    translate: typeof $t,
  ): string {
    return checkReason(finding, planId, translate);
  }

  function planDetails(plan: StagedPlanRecord, translate: typeof $t): KeyValueItem[] {
    return [
      {
        label: translate('start.decomposition.objective'),
        value: plan.objective || translate('start.decomposition.none'),
      },
      {
        label: translate('start.decomposition.surface'),
        value:
          plan.expected_surface && plan.expected_surface.length > 0
            ? plan.expected_surface.join(', ')
            : translate('start.decomposition.none'),
      },
      {
        label: translate('start.decomposition.depends_on'),
        value:
          plan.dependencies && plan.dependencies.length > 0
            ? plan.dependencies.join(', ')
            : translate('start.decomposition.none'),
      },
    ];
  }
</script>

<!-- While the instruction is sent its words are the request: what is heard then waits for the field. -->
{#snippet microphone(field: HTMLTextAreaElement | undefined)}
  <VoiceInput
    target={field}
    disabled={sending}
    {project}
    subject={editing ?? ''}
    bind:waiting={waitingWords}
  />
{/snippet}

<UnsavedChangesGuard bind:this={formGuard} closes="dialogue" dirty={formTyped} />

<section class="decomposition-review" data-testid="decomposition-review">
  <h2 class="decomposition-review__title" data-testid="decomposition-title">
    {$t('start.decomposition.title', { epic: decomposition?.epic_id ?? '' })}
  </h2>

  {#if pendingWords.length > goneWords.length}
    <p class="decomposition-review__notice" role="status" data-testid="decomposition-words-waiting">
      {$t('decomposition.words_waiting')}
    </p>
  {/if}
  <WordsGone
    words={goneWords.map((one) => ({ plan: one.planName, words: one.text }))}
    disabled={held}
    ondrop={dropGone}
  />

  {#if readBack}
    <section class="decomposition-review__read-back" data-testid="decomposition-read-back">
      <h3>
        {readBack.planId
          ? $t('start.decomposition.read_back.title', { plan: readBack.planId })
          : $t('start.decomposition.read_back.cut')}
      </h3>
      <dl>
        {#if !readBack.planId && readBack.beforeCut && readBack.afterCut}
          <dt>{$t('decomposition.workstream_label')}</dt>
          <dd class="decomposition-review__old" data-testid="read-back-before">
            − {cutLine(readBack.beforeCut)}
          </dd>
          <dt>{$t('start.decomposition.after')}</dt>
          <dd class="decomposition-review__new" data-testid="read-back-after">
            + {cutLine(readBack.afterCut)}
          </dd>
        {/if}
        {#if readBack.planId && beforeStream?.name !== afterStream?.name}
          <dt>{$t('decomposition.workstream_label')}</dt>
          <dd class="decomposition-review__old" data-testid="read-back-workstream">
            {beforeStream?.name ?? ''} → {afterStream?.name ?? ''}
          </dd>
        {/if}
        {#if readBack.before}
          <dt>{$t('start.decomposition.edit')}</dt>
          <dd class="decomposition-review__old" data-testid="read-back-before">
            − {readBack.before.title}
            {#if readBack.before.objective}
              <span> · {readBack.before.objective}</span>
            {/if}
          </dd>
        {/if}
        {#if readBack.after}
          <dt>{$t('start.decomposition.after')}</dt>
          <dd class="decomposition-review__new" data-testid="read-back-after">
            + {readBack.after.title}
            {#if readBack.after.objective}
              <span> · {readBack.after.objective}</span>
            {/if}
            <span> · {readBack.after.expected_surface.join(', ')}</span>
          </dd>
        {/if}
      </dl>
      <div class="decomposition-review__actions">
        <Button variant="primary" data-testid="read-back-accept" disabled={held} onclick={onAccept}>
          {$t('start.decomposition.accept')}
        </Button>
        {#if readBack.after || !readBack.planId}
          <Button
            variant="secondary"
            data-testid="read-back-instruct"
            disabled={held}
            onclick={instructAgain}
          >
            {$t('start.decomposition.instruct_again')}
          </Button>
        {/if}
        <Button
          variant="ghost"
          data-testid="read-back-discard"
          disabled={held}
          onclick={onDiscard}
          aria-describedby={closeHintId}
        >
          {$t('start.decomposition.read_back.close')}
        </Button>
      </div>
      <!-- Beside the act that closes the read-back: the change is already on the server. -->
      <p class="decomposition-review__hint" id={closeHintId}>
        {$t('start.decomposition.read_back.hint')}
      </p>
    </section>
  {:else}
    {#if unplaced.length > 0}
      <!-- A failing check that stands on no row: its reason is said here, once. -->
      <div role="alert" data-testid="decomposition-unplaced">
        <ul class="decomposition-review__unplaced">
          {#each unplaced as finding (finding)}
            <li class="decomposition-review__conflict">{finding.message}</li>
          {/each}
        </ul>
      </div>
    {/if}
    <div class="decomposition-review__workstreams">
      {#each decomposition?.workstreams ?? [] as stream (stream.id)}
        <section class="decomposition-review__stream" data-testid={`workstream-${stream.id}`}>
          <h3 class="decomposition-review__stream-title">
            {stream.id} · {stream.name}
            <span class="decomposition-review__count">
              {$t('start.decomposition.plans', { count: stream.staged_plans.length })}
            </span>
          </h3>
          <ul class="decomposition-review__rows list-rows">
            {#each rowsOf(stream) as plan (plan.plan_id)}
              <li class="decomposition-review__row list-row" data-testid={`plan-${plan.plan_id}`}>
                <div class="decomposition-review__row-top">
                  <span class="decomposition-review__mark" aria-hidden="true">
                    <Icon
                      name={plan.status === 'dropped'
                        ? 'state.dot'
                        : failed(plan.plan_id)
                          ? 'state.error'
                          : 'state.check'}
                      size={16}
                    />
                  </span>
                  <span class="decomposition-review__plan-title">{plan.title}</span>
                  {#if plan.status === 'dropped'}
                    <span
                      class="decomposition-review__status"
                      data-testid={`plan-status-${plan.plan_id}`}
                    >
                      {$t('start.decomposition.change', { change: plan.status })}
                    </span>
                  {/if}
                  {#if plan.origin && decomposition?.status !== 'commit'}
                    <!-- The chat changed the row: it says so until the draft is committed. -->
                    <span
                      class="decomposition-review__status"
                      data-testid={`plan-chat-changed-${plan.plan_id}`}
                    >
                      {$t('control.chat.changed_in_chat')}
                    </span>
                  {/if}
                  <span
                    class="decomposition-review__surface"
                    data-testid={`plan-surface-${plan.plan_id}`}
                  >
                    {plan.expected_surface.join(', ')}
                  </span>
                  {#if failed(plan.plan_id)}
                    <span
                      class="decomposition-review__conflict"
                      data-testid={`plan-conflict-${plan.plan_id}`}
                    >
                      {#each failures.filter( (finding) => finding.affected_plans.includes(plan.plan_id) ) as finding}
                        {findingText(finding, plan.plan_id, $t)}
                      {/each}
                    </span>
                  {/if}
                  <span class="decomposition-review__row-actions">
                    <Button
                      variant="secondary"
                      size="sm"
                      data-testid={`plan-edit-${plan.plan_id}`}
                      disabled={held}
                      onclick={() => void switchForm('edit', plan.plan_id)}
                    >
                      {$t('start.decomposition.edit')}
                    </Button>
                  </span>
                </div>
                <div
                  class="decomposition-review__plan-details"
                  data-testid={`plan-details-${plan.plan_id}`}
                >
                  <KeyValueList items={planDetails(plan, $t)} />
                </div>
              </li>
            {/each}
          </ul>
        </section>
      {/each}
    </div>

    {#if formKind === 'edit' || formKind === 'add'}
      <section class="decomposition-review__instruction" data-testid="decomposition-instruction">
        <h3>
          {editing
            ? $t('start.decomposition.instruct.title', { plan: editing })
            : $t('decomposition.instruct.add.title')}
        </h3>
        {#if editing}
          <p class="decomposition-review__plan-title">{editing}</p>
        {/if}
        <Compose
          bind:value={instruction}
          label={$t('start.decomposition.instruct_prompt')}
          sendLabel={$t('start.decomposition.send')}
          disabledReason={$t('start.decomposition.instruct_held')}
          inputTestid="instruct-input"
          submitTestid="instruct-submit"
          disabled={held || !instruction.trim()}
          readonly={sending}
          tools={microphone}
          onsend={submitInstruct}
        />
        <div class="decomposition-review__actions">
          <Button
            variant="ghost"
            data-testid="instruct-cancel"
            disabled={held}
            onclick={() => void closeForm()}
          >
            {$t('common.action.close')}
          </Button>
        </div>
      </section>
    {/if}

    {#if formKind === 'draft'}
      <section class="decomposition-review__instruction" data-testid="draft-again-panel">
        <h3>{$t('start.decomposition.draft_again')}</h3>
        <Compose
          bind:value={instruction}
          label={$t('start.decomposition.draft_again')}
          sendLabel={$t('start.decomposition.send_draft')}
          disabledReason={$t('start.decomposition.instruct_held')}
          disabled={held || !instruction.trim()}
          readonly={sending}
          tools={microphone}
          onsend={submitDraft}
        />
        <div class="decomposition-review__actions">
          <Button
            variant="ghost"
            data-testid="draft-cancel"
            disabled={held}
            onclick={() => void closeForm()}
          >
            {$t('common.action.close')}
          </Button>
        </div>
      </section>
    {/if}

    <div class="decomposition-review__footer">
      <Button
        variant="secondary"
        data-testid="decomposition-add"
        disabled={held}
        onclick={() => void switchForm('add', null)}
      >
        {$t('start.decomposition.add')}
      </Button>
      {#if decomposition?.status !== 'commit'}
        <!-- A cut that is committed is no draft: it has no chat. -->
        <Button
          variant="secondary"
          data-testid="decomposition-chat"
          disabled={held}
          onclick={onChat}
        >
          {$t('start.decomposition.chat')}
          {#if chatCount > 0}
            <CountBadge
              count={chatCount}
              label={$t('control.chat.replies', { count: chatCount })}
            />
          {/if}
        </Button>
      {/if}
      <Button
        variant="secondary"
        data-testid="decomposition-draft-again"
        disabled={held}
        onclick={() => void switchForm('draft', null)}
      >
        {$t('start.decomposition.draft_again')}
      </Button>
      <Button
        variant="primary"
        data-testid="agree-commit"
        disabled={held || failures.length > 0}
        showReason={false}
        disabledReason={failures.length > 0
          ? $t('start.decomposition.checks_fail', { count: failures.length })
          : undefined}
        onclick={() => void agree()}
      >
        {$t('start.decomposition.agree')}
      </Button>
      <span class="decomposition-review__checks" data-testid="decomposition-checks">
        {failures.length > 0
          ? $t('start.decomposition.checks_fail', { count: failures.length })
          : $t('start.decomposition.checks_pass')}
      </span>
    </div>

    {#if plans.length === 0}
      <p class="decomposition-review__empty" data-testid="decomposition-empty">
        {$t('start.decomposition.plans', { count: 0 })}
      </p>
    {/if}
  {/if}
</section>

<style>
  .decomposition-review {
    display: flex;
    flex-direction: column;
    gap: var(--space-3, 0.75rem);
  }

  .decomposition-review__notice {
    margin: 0;
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    background-color: var(--color-attention-subtle);
  }

  .decomposition-review__stream {
    margin-bottom: var(--space-4, 1rem);
  }

  .decomposition-review__stream-title {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    padding-block-end: var(--space-2);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-base);
    font-weight: 600;
  }

  .decomposition-review__count {
    color: var(--color-text-muted);
    font-weight: 400;
  }

  .decomposition-review__rows,
  .decomposition-review__unplaced {
    list-style: none;
    padding: 0;
    margin: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .decomposition-review__row {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .decomposition-review__row-top {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
  }

  .decomposition-review__plan-details {
    padding-inline-start: var(--space-6);
  }

  .decomposition-review__mark {
    width: 1rem;
    text-align: center;
  }

  .decomposition-review__plan-title {
    font-weight: 600;
  }

  .decomposition-review__surface,
  .decomposition-review__status,
  .decomposition-review__checks,
  .decomposition-review__empty {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
    overflow-wrap: anywhere;
  }

  .decomposition-review__conflict {
    color: var(--color-danger);
    flex-basis: 100%;
  }

  .decomposition-review__row-actions,
  .decomposition-review__actions,
  .decomposition-review__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  /* The hint stands under the acts, at the reading size: the act's own words, never a tooltip. */
  .decomposition-review__hint {
    margin: var(--space-2) 0 0;
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .decomposition-review__old,
  .decomposition-review__new {
    margin: 0;
    color: var(--color-text-primary);
  }

  .decomposition-review dl {
    margin: 0;
  }

  @media (max-width: 640px) {
    .decomposition-review__surface {
      flex-basis: 100%;
    }
  }
</style>
