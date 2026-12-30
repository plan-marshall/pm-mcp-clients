<script lang="ts">
  import { t, currentLocale } from '../i18n';
  import { formatDay } from '../display/format';
  import Button from './Button.svelte';
  import ErrorState from './ErrorState.svelte';
  import type { UnclaimedLessonSummary } from '../api/client';

  /**
   * The lessons no plan has taken yet (`starting-work.adoc`, The Kinds of Sources): each with its
   * title and when it was recorded, the act at the end of its row. A read that failed says so and
   * offers the read again; it never reads as a project without lessons.
   */
  export let lessons: UnclaimedLessonSummary[] = [];
  export let loading = false;
  /** The code of the failed read, or `null` where the list was read. */
  export let failure: string | null = null;
  /** Whether an act of the caller is on its way, which holds every act of the list back. */
  export let busy = false;
  export let onSelect: (lesson: UnclaimedLessonSummary) => void = () => {};
  export let onRetry: () => void = () => {};

  function recordedLine(lesson: UnclaimedLessonSummary, locale: typeof $currentLocale): string {
    const date = formatDay(lesson.recorded_at, locale);
    if (lesson.citing_plan_id) {
      return $t('lesson_source.list.recorded_by', { date, plan: lesson.citing_plan_id });
    }
    return $t('lesson_source.list.recorded', { date });
  }
</script>

<div class="lesson-picker" data-testid="lesson-picker">
  {#if loading}
    <p class="lesson-picker__status" data-testid="lesson-picker-loading">
      {$t('start.state.checking')}
    </p>
  {:else if failure !== null}
    <ErrorState
      code={failure}
      actionLabel={$t('common.action.retry')}
      onAct={onRetry}
      titleLevel={4}
      compact
    />
  {:else if lessons.length === 0}
    <p class="lesson-picker__empty" data-testid="lesson-picker-empty">
      {$t('start.sources.no_lessons')}
    </p>
  {:else}
    <ul class="lesson-picker__list list-rows">
      {#each lessons as lesson (lesson.lesson_id)}
        <li class="lesson-picker__item list-row" data-testid={`lesson-item-${lesson.lesson_id}`}>
          <span class="lesson-picker__lesson-title">{lesson.title}</span>
          <span class="lesson-picker__meta">{recordedLine(lesson, $currentLocale)}</span>
          <span class="lesson-picker__act">
            <Button
              variant="secondary"
              data-testid={`lesson-select-${lesson.lesson_id}`}
              aria-label={`${$t('start.source.add_act')} ${lesson.title}`}
              disabled={busy}
              on:click={() => onSelect(lesson)}
            >
              {$t('start.source.add_act')}
            </Button>
          </span>
        </li>
      {/each}
    </ul>
  {/if}
</div>

<style>
  .lesson-picker {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .lesson-picker__list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  .lesson-picker__item {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    padding-block: var(--space-2);
    min-inline-size: 0;
  }

  .lesson-picker__lesson-title {
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  .lesson-picker__meta {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  /* The act of a row stands at its end, at the same place in every row. */
  .lesson-picker__act {
    margin-inline-start: auto;
  }

  .lesson-picker__status,
  .lesson-picker__empty {
    margin: 0;
    color: var(--color-text-muted);
  }
</style>
