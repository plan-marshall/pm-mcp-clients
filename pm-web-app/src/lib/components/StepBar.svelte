<script lang="ts">
  import { t } from '../i18n';
  import Icon from './Icon.svelte';
  import { MACHINE_STEP_COUNT, MACHINE_STEP_KEYS, UNSERVED_STEPS } from '../machineSteps';

  /**
   * The step bar of the onboarding.
   *
   * It shows where the run is and lets a done step be opened read-only: the bar never navigates
   * ahead, and a done step is shown beside the current one, never re-run from here. A done step
   * the runtime reported no summary for says so (`onboard.completed.no_summary`). One step is
   * marked at most, the one the state belongs to; before the first step none is, and after the
   * last one *Done* is.
   */
  interface Props {
    /** The step the state belongs to: 1 to 8, 9 for done, 0 before the first step. */
    activeStep?: number;
    /** The steps the runtime recorded as done. */
    completedSteps?: number[];
    /** The done step opened to read, or `null`. */
    selectedStep?: number | null;
    /** The recorded summary of each done step, keyed by step number. */
    summaries?: Record<string, string>;
    /** Opens a done step to read; `0` closes the open one. */
    onSelectStep?: (step: number) => void;
    /**
     * The one step a later run from the settings shows: the bar then holds that step alone, with
     * nothing to open and no *Done* (`machine-settings.adoc`, The Aspects). `null` for the first run.
     */
    only?: number | null;
  }

  let {
    activeStep = 1,
    completedSteps = [],
    selectedStep = null,
    summaries = {},
    onSelectStep = () => {},
    only = null,
  }: Props = $props();

  /** The steps of the first run; one nothing serves is shown and never opened. */
  const allSteps = MACHINE_STEP_KEYS.map((key, index) => ({
    num: index + 1,
    key: `onboard.step.${key}`,
    opens: !UNSERVED_STEPS.has(index + 1),
  }));

  /** The steps the bar shows: all of the first run, or the one of a later run. */
  const steps = $derived(only === null ? allSteps : allSteps.filter((step) => step.num === only));

  /** The last step the runtime recorded as done; `0` where it recorded none. */
  const lastRecorded = $derived(Math.max(0, ...completedSteps));

  /**
   * The steps the run has passed, by number: those the runtime recorded as done, and a step nothing
   * serves as soon as a later step is done or active, so that it does not stand unticked between
   * ticked neighbours in a state of no step. A served step before the active one is not ticked on
   * its own: the automatic run can leave an aspect open while it works on a later one.
   */
  const doneSteps = $derived(
    new Set(
      allSteps
        .filter(
          (step) =>
            completedSteps.includes(step.num) ||
            (!step.opens && (activeStep > step.num || lastRecorded > step.num)),
        )
        .map((step) => step.num),
    ),
  );

  /** The name of the landmark: the setup for the first run, the settings' aspect for a later one. */
  const barName = $derived(
    only === null || steps.length === 0
      ? $t('onboard.frame.title')
      : $t('web.onboard.steps.later_run', { name: $t(steps[0].key) }),
  );

  /** Whether every step is taken: the bar then marks *Done*. */
  const allDone = $derived(activeStep > MACHINE_STEP_COUNT);

  /**
   * What the opened step shows: its recorded summary, or that none was reported for a ticked step,
   * so that a step that can be opened never opens to nothing. `null` where no step is open.
   */
  const opened = $derived.by((): string | null => {
    if (!selectedStep) return null;
    const summary = summaries[String(selectedStep)];
    if (summary) return summary;
    const step = allSteps[selectedStep - 1];
    return step?.opens && doneSteps.has(selectedStep) && only === null
      ? $t('onboard.completed.no_summary')
      : null;
  });

  function select(step: number): void {
    if (!doneSteps.has(step)) return;
    onSelectStep(selectedStep === step ? 0 : step);
  }
</script>

<nav class="step-bar" aria-label={barName}>
  <ol class="step-bar__list">
    {#each steps as step (step.num)}
      {@const done = doneSteps.has(step.num)}
      <li
        class={[
          'step-bar__item',
          {
            'step-bar__item--active': activeStep === step.num,
            'step-bar__item--done': done,
            'step-bar__item--selected': selectedStep === step.num,
          },
        ]}
        aria-current={activeStep === step.num ? 'step' : undefined}
      >
        {#if done && step.opens && only === null}
          <button
            type="button"
            class="step-bar__button"
            aria-pressed={selectedStep === step.num}
            aria-label={$t('onboard.completed.show_step', { step: step.num, name: $t(step.key) })}
            onclick={() => select(step.num)}
            data-testid={`step-button-${step.num}`}
          >
            <span class="step-bar__indicator" aria-hidden="true"
              ><Icon name="state.check" size={16} /></span
            >
            <span class="step-bar__label">{$t(step.key)}</span>
          </button>
        {:else}
          <span class="step-bar__static">
            <span class="step-bar__indicator" aria-hidden="true"
              >{#if done && only === null}<Icon
                  name="state.check"
                  size={16}
                />{:else}{step.num}{/if}</span
            >
            <span class="step-bar__label">{$t(step.key)}</span>
            {#if done && only === null}
              <span class="sr-only">{$t('web.onboard.step.passed')}</span>
            {/if}
          </span>
        {/if}
      </li>
    {/each}
    {#if only === null}
      <li
        class={['step-bar__item', { 'step-bar__item--active': allDone }]}
        aria-current={allDone ? 'step' : undefined}
      >
        <span class="step-bar__static">
          <span class="step-bar__indicator" aria-hidden="true">
            <Icon name={allDone ? 'state.check' : 'state.dot'} size={16} />
          </span>
          <span class="step-bar__label">{$t('onboard.step.done')}</span>
        </span>
      </li>
    {/if}
  </ol>

  {#if opened !== null}
    <div class="step-summary" data-testid="step-summary">
      <div class="step-summary__head">
        <h2 class="step-summary__title">
          {$t(allSteps[(selectedStep ?? 0) - 1]?.key ?? 'onboard.step.done')}
        </h2>
        <button
          type="button"
          class="step-summary__close"
          aria-label={$t('onboard.completed.hide_step')}
          onclick={() => onSelectStep(0)}
        >
          <Icon name="act.cancel" size={16} />
        </button>
      </div>
      <p class="step-summary__value">{opened}</p>
      <p class="step-summary__note">{$t('onboard.completed.readonly')}</p>
    </div>
  {/if}
</nav>

<style>
  /* The bar wraps: the wizard's 720 px hold it in one line where the names are short. */
  .step-bar {
    inline-size: 100%;
    min-inline-size: 0;
  }

  .step-bar__list {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    list-style: none;
    gap: var(--space-2);
  }

  .step-bar__item {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    padding-block-end: var(--space-1);
    border-block-end: 1px solid var(--color-border);
    font-size: var(--text-sm);
    color: var(--color-text-muted);
  }

  .step-bar__button,
  .step-bar__static {
    display: inline-flex;
    align-items: center;
    gap: var(--space-2);
    color: inherit;
    font-size: inherit;
    background: none;
    border: none;
    padding: 0;
  }

  .step-bar__button {
    cursor: pointer;
    border-radius: var(--radius-sm);
  }

  .step-bar__button:hover {
    color: var(--color-text-primary);
  }

  .step-bar__item--active {
    color: var(--color-brand);
    font-weight: 600;
  }

  .step-bar__item--done {
    color: var(--color-success);
  }

  .step-bar__item--selected {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  .step-bar__indicator {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 1.5rem;
    height: 1.5rem;
    border-radius: 50%;
    border: 1px solid currentColor;
    font-size: var(--text-xs);
  }

  .step-bar__item--active .step-bar__indicator {
    background-color: var(--color-brand);
    color: var(--color-on-brand);
    border-color: var(--color-brand);
  }

  .step-summary {
    margin-top: var(--space-3);
    padding: var(--space-3) var(--space-4);
    background-color: var(--color-bg-subtle);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    max-width: 100%;
  }

  .step-summary__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--space-3);
  }

  .step-summary__title {
    font-size: var(--text-sm);
    font-weight: 600;
    color: var(--color-text-primary);
  }

  .step-summary__close {
    color: var(--color-text-muted);
    font-size: var(--text-sm);
    padding: 0 var(--space-1);
  }

  .step-summary__value {
    margin-top: var(--space-1);
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .step-summary__note {
    margin-top: var(--space-1);
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  @media (max-width: 767px) {
    .step-bar__list {
      gap: var(--space-1);
    }

    .step-bar__label {
      font-size: var(--text-xs);
    }

    /* A finger needs 2.75rem in both directions; the text and the mark keep their size. */
    .step-bar__button,
    .step-summary__close {
      min-block-size: 2.75rem;
      min-inline-size: 2.75rem;
    }

    .step-summary__close {
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }
  }
</style>
