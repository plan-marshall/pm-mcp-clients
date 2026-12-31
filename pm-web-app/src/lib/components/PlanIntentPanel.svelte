<script lang="ts">
  import { t } from '../i18n';
  import {
    CRITERION_STATUSES,
    INTENT_DECIDERS,
    type PlanIntentRecord,
    type OutlineDeliverableRecord,
  } from '../api/client';
  import { formatAddress } from '../routes';
  import { stripControlSequences } from '../utils/outputSafety';
  import { isPathLike } from '../utils/shortenMiddle';
  import Button from './Button.svelte';
  import Link from './Link.svelte';
  import PathText from './PathText.svelte';
  import StatusLabel from './StatusLabel.svelte';

  /**
   * The plan's intent (design `intent-and-outline.adoc#intent`, web part `#web`): the head with the
   * plan, the revision, the goal and the counts by verdict; the criteria with their verdict as a
   * `StatusLabel` and the reason one expansion away; the non-goals by their own ids; the choices
   * grouped by who made them, the operator's and a quorum's first and the model's own calls apart;
   * and the open questions and the deferred items with their reasons.
   *
   * Every text of the record may come from a model or a source, so it reaches the DOM as text after
   * `stripControlSequences`, never as HTML. A verdict is never derived from a deliverable's state,
   * and a field the record does not carry is left out.
   */
  interface Props {
    /** The plan the record belongs to; its title is the plan view's head, one step away. */
    planId: string;
    /** The record the plan view read, or `null` where refine has not written one. */
    record: PlanIntentRecord | null;
    /**
     * The outline's deliverables, so a criterion names the deliverables that satisfy it by number
     * and title rather than by number alone. Empty where the caller read no outline.
     */
    deliverables?: OutlineDeliverableRecord[];
    /** The address of the outline's deliverable, or `''` where the caller has none. */
    deliverableHref?: (number: number) => string;
    /** The address of a decided question, or `''` where the caller has none. */
    questionHref?: (questionId: string) => string;
    /**
     * Prefixes the ids the panel draws, so a page that draws it more than once keeps them unique.
     * Empty by default: the plan view needs no prefix.
     */
    idPrefix?: string;
  }

  let {
    planId,
    record,
    deliverables = [],
    deliverableHref = () => '',
    questionHref = (questionId: string) =>
      formatAddress({ route: 'decision', decisionId: `${planId}/${questionId}` }) ?? '',
    idPrefix = '',
  }: Props = $props();

  /** The criteria and questions whose detail the operator opened, by id, kept across a refresh. */
  let expanded = $state<Record<string, boolean>>({});

  /** The verdict's tone: `not verified` and `not reviewed yet` are neutral, never a warning. */
  const TONES: Record<string, 'success' | 'danger' | 'neutral'> = {
    met: 'success',
    not_met: 'danger',
    not_verified: 'neutral',
  };

  /**
   * The deciders in the order the design shows them: the operator and a quorum first. The set is the
   * contract's own, so an added decider is shown rather than silently left out.
   */
  const DECIDER_ORDER = INTENT_DECIDERS;

  /** @param id the criterion or question whose detail is toggled */
  function toggle(id: string): void {
    expanded = { ...expanded, [id]: !expanded[id] };
  }

  /** @param value a record text @returns it as plain text, never as markup */
  function safe(value: string | null | undefined): string {
    return stripControlSequences(value);
  }

  /**
   * @param status the criterion's verdict, or `undefined` before the self-review
   * @returns the shared word of the verdict
   */
  function verdictWord(status: string | undefined): string {
    return $t(`state.criterion.${status ?? 'not_reviewed'}`);
  }

  /**
   * @param status the criterion's verdict, or `undefined` before the self-review
   * @returns the StatusLabel tone of the verdict; `not verified` and `not reviewed` are neutral
   */
  function verdictTone(status: string | undefined): 'success' | 'danger' | 'neutral' {
    return status === undefined ? 'neutral' : (TONES[status] ?? 'neutral');
  }

  /** @returns whether the self-review has judged at least one criterion */
  function reviewed(): boolean {
    return (record?.criteria ?? []).some((criterion) => criterion.status !== undefined);
  }

  /** @returns the head's counts by verdict, joined with the design's separator */
  function countsLine(): string {
    const criteria = record?.criteria ?? [];
    const parts = [$t('intent.head.criteria', { criteria: criteria.length })];
    let reviewed = 0;
    for (const status of CRITERION_STATUSES) {
      const count = criteria.filter((criterion) => criterion.status === status).length;
      if (count > 0) {
        reviewed += count;
        parts.push($t('intent.head.count', { count, state: $t(`state.criterion.${status}`) }));
      }
    }
    // The criteria the self-review has not judged are a count of their own, never an omission.
    const notReviewed = criteria.length - reviewed;
    if (notReviewed > 0) {
      parts.push(
        $t('intent.head.count', {
          count: notReviewed,
          state: $t('state.criterion.not_reviewed'),
        }),
      );
    }
    return parts.join(' · ');
  }

  /**
   * @param criterionNumber the deliverable's number
   * @returns its number and title where the outline was read, otherwise its number
   */
  function deliverableLabel(criterionNumber: number): string {
    const deliverable = deliverables.find((entry) => entry.number === criterionNumber);
    return deliverable
      ? $t('intent.outline.deliverable', {
          number: deliverable.number,
          title: safe(deliverable.title),
        })
      : String(criterionNumber);
  }

  /**
   * @param decider the decider of a group
   * @returns the choices it made, in the record's order
   */
  function choicesOf(decider: string) {
    return (record?.decisions ?? []).filter((choice) => choice.decider === decider);
  }

  /** @returns the deciders that carry at least one choice, in the design's order */
  function deciders(): string[] {
    return DECIDER_ORDER.filter((decider) => choicesOf(decider).length > 0);
  }
</script>

{#if record === null}
  <div class="intent-panel" data-testid="plan-intent-panel">
    <p class="intent-panel__none">{$t('intent.plan.none')}</p>
  </div>
{:else}
  <section class="intent-panel" data-testid="plan-intent-panel" aria-label={$t('intent.tab.title')}>
    <h2 class="intent-panel__head" data-testid="intent-head">
      {$t('intent.head.title', { plan: safe(record.plan_id), revision: record.revision })}
    </h2>

    <p class="intent-panel__goal" data-testid="intent-goal">
      <span class="intent-panel__label">{$t('intent.head.goal')}</span>
      <span class="intent-panel__text">{safe(record.goal)}</span>
    </p>

    <p class="intent-panel__counts" data-testid="intent-counts">
      {#if reviewed()}
        {countsLine()}
      {:else}
        {$t('state.criterion.not_reviewed')}
      {/if}
    </p>

    <h3 class="intent-panel__title">{$t('intent.criteria.title')}</h3>
    <ul class="intent-criteria list-rows">
      {#each record.criteria as criterion (criterion.id)}
        <li
          class="intent-criterion list-row"
          id={`${idPrefix}criterion-${criterion.id}`}
          data-testid={`criterion-${criterion.id}`}
        >
          <span class="intent-criterion__id">{criterion.id}</span>
          <span class="intent-criterion__text" data-testid={`criterion-text-${criterion.id}`}>
            {safe(criterion.text)}
          </span>

          <span class="intent-criterion__verdict" data-testid={`criterion-verdict-${criterion.id}`}>
            {#if criterion.status_reason !== undefined}
              <Button
                variant="ghost"
                size="sm"
                data-testid={`criterion-reason-${criterion.id}`}
                aria-label={$t('intent.criteria.reason_toggle', {
                  state: verdictWord(criterion.status),
                  criterion: criterion.id,
                })}
                aria-expanded={Boolean(expanded[criterion.id])}
                aria-controls={
                  expanded[criterion.id]
                    ? `${idPrefix}criterion-reason-${criterion.id}`
                    : undefined
                }
                on:click={() => toggle(criterion.id)}
              >
                <StatusLabel
                  tone={verdictTone(criterion.status)}
                  label={verdictWord(criterion.status)}
                />
              </Button>
            {:else}
              <StatusLabel
                tone={verdictTone(criterion.status)}
                label={verdictWord(criterion.status)}
              />
            {/if}
          </span>

          {#if criterion.status_reason !== undefined && expanded[criterion.id]}
            <p
              class="intent-criterion__reason"
              id={`${idPrefix}criterion-reason-${criterion.id}`}
              data-testid={`criterion-reason-text-${criterion.id}`}
            >
              {$t('intent.criteria.reason', { reason: safe(criterion.status_reason) })}
            </p>
          {/if}

          <p
            class="intent-criterion__satisfied"
            data-testid={`criterion-deliverables-${criterion.id}`}
          >
            {#if criterion.satisfies.length === 0}
              {$t('intent.criteria.no_deliverable')}
            {:else}
              {$t('intent.criteria.satisfied_by', { deliverables: '' })}
              {#each criterion.satisfies as criterionNumber, index (criterionNumber)}
                {index > 0 ? ', ' : ''}<Link
                  href={deliverableHref(criterionNumber)}
                  label={deliverableLabel(criterionNumber)}
                />
              {/each}
            {/if}
          </p>
        </li>
      {/each}
    </ul>

    <h3 class="intent-panel__title">{$t('intent.non_goals.title')}</h3>
    {#if record.non_goals.length === 0}
      <p class="intent-panel__none" data-testid="intent-non-goals-none">
        {$t('intent.non_goals.none')}
      </p>
    {:else}
      <ul class="intent-non-goals list-rows">
        {#each record.non_goals as nonGoal (nonGoal.id)}
          <li
            class="intent-non-goal list-row"
            data-testid={`non-goal-${nonGoal.id}`}
            data-non-goal-id={nonGoal.id}
          >
            <span class="intent-non-goal__id">{nonGoal.id}</span>
            <span class="intent-non-goal__text">{safe(nonGoal.text)}</span>
          </li>
        {/each}
      </ul>
    {/if}

    <h3 class="intent-panel__title">{$t('intent.choices.title')}</h3>
    {#if deciders().length === 0}
      <p class="intent-panel__none" data-testid="intent-choices-none">
        {$t('intent.choices.none')}
      </p>
    {/if}
    {#each deciders() as decider (decider)}
      <div
        class="intent-choice-group"
        class:intent-choice-group--own-call={decider === 'role'}
        data-testid={`choice-group-${decider}`}
        data-decider={decider}
      >
        <h4 class="intent-choice-group__title">{$t(`intent.decider.${decider}`)}</h4>
        <ul class="intent-choices list-rows">
          {#each choicesOf(decider) as choice (choice.id)}
            <li class="intent-choice list-row" data-testid={`choice-${choice.id}`}>
              <span class="intent-choice__text">{safe(choice.text)}</span>

              {#if choice.options_weighed.length > 0}
                <p class="intent-choice__options" data-testid={`choice-options-${choice.id}`}>
                  {$t('intent.choice.options', {
                    options: choice.options_weighed.map((option) => safe(option)).join(', '),
                  })}
                </p>
              {/if}

              {#if choice.question_id !== undefined}
                <p class="intent-choice__question" data-testid={`choice-question-${choice.id}`}>
                  <Link
                    href={questionHref(choice.question_id)}
                    label={$t('intent.choice.question', { question: safe(choice.question_id) })}
                  />
                </p>
              {/if}

              {#if choice.adr !== undefined}
                <p class="intent-choice__adr" data-testid={`choice-adr-${choice.id}`}>
                  {$t('intent.choice.adr', {
                    relation: choice.adr.relation,
                    adr: safe(choice.adr.adr_id),
                  })}
                </p>
              {/if}

              {#if choice.evidence !== undefined}
                {@const shown = safe(choice.evidence)}
                <p class="intent-choice__evidence">
                  {$t('intent.record.evidence', { evidence: '' })}
                  {#if isPathLike(shown)}
                    <PathText path={shown} />
                  {:else}
                    {shown}
                  {/if}
                </p>
              {/if}
            </li>
          {/each}
        </ul>
      </div>
    {/each}

    <h3 class="intent-panel__title">{$t('intent.open_questions.title')}</h3>
    {#if record.open_questions.length === 0}
      <p class="intent-panel__none" data-testid="intent-open-questions-none">
        {$t('intent.open_questions.none')}
      </p>
    {:else}
      <ul class="intent-open-questions list-rows">
        {#each record.open_questions as question, index (index)}
          <li class="intent-open-question list-row">{safe(question)}</li>
        {/each}
      </ul>
    {/if}

    <h3 class="intent-panel__title">{$t('intent.deferred.title')}</h3>
    {#if record.deferred.length === 0}
      <p class="intent-panel__none" data-testid="intent-deferred-none">
        {$t('intent.deferred.none')}
      </p>
    {:else}
      <ul class="intent-deferred list-rows">
        {#each record.deferred as item (item.id)}
          <li class="intent-deferred__item list-row" data-testid={`deferred-${item.id}`}>
            <span class="intent-deferred__id">{item.id}</span>
            <span class="intent-deferred__text">{safe(item.text)}</span>
            <span class="intent-deferred__reason">
              {$t('intent.deferred.reason', { reason: safe(item.reason) })}
            </span>
          </li>
        {/each}
      </ul>
    {/if}
  </section>
{/if}

<style>
  .intent-panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .intent-panel__head {
    margin: 0;
    font-size: var(--text-base);
    line-height: var(--line-height-base);
  }

  .intent-panel__none {
    margin: 0;
    color: var(--color-text-secondary);
  }

  .intent-panel__label {
    margin-inline-end: var(--space-2);
    color: var(--color-text-muted);
  }

  .intent-panel__text,
  .intent-criterion__text,
  .intent-non-goal__text,
  .intent-choice__text,
  .intent-deferred__text {
    overflow-wrap: anywhere;
  }

  .intent-panel__counts,
  .intent-panel__goal {
    margin: 0;
  }

  .intent-panel__counts {
    color: var(--color-text-secondary);
  }

  .intent-panel__title {
    margin: var(--space-3) 0 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
  }

  .intent-criteria,
  .intent-non-goals,
  .intent-choices,
  .intent-open-questions,
  .intent-deferred {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .intent-criterion,
  .intent-non-goal,
  .intent-choice,
  .intent-open-question,
  .intent-deferred__item {
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .intent-criterion {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) minmax(0, 14rem);
    align-items: baseline;
    gap: var(--space-1) var(--space-2);
  }

  .intent-criterion__verdict {
    display: flex;
    justify-content: flex-end;
    grid-column: 3;
    justify-self: end;
  }

  .intent-criterion__reason,
  .intent-criterion__satisfied {
    grid-column: 1 / -1;
  }

  .intent-criterion__id,
  .intent-non-goal__id,
  .intent-deferred__id {
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .intent-criterion__text {
    flex: 1 1 16rem;
  }

  .intent-criterion__reason,
  .intent-criterion__satisfied,
  .intent-choice__options,
  .intent-choice__question,
  .intent-choice__adr,
  .intent-choice__evidence {
    flex: 1 1 100%;
    margin: 0;
    color: var(--color-text-secondary);
  }

  /* The model's own calls stand apart from the operator's: quieter, never on the same ground. */
  .intent-choice-group--own-call {
    padding-inline-start: var(--space-3);
    border-inline-start: 2px solid var(--color-border);
    color: var(--color-text-secondary);
  }

  .intent-choice-group__title {
    margin: 0;
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .intent-deferred__item {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
  }

  .intent-deferred__reason {
    flex: 1 1 100%;
    color: var(--color-text-secondary);
  }
</style>
