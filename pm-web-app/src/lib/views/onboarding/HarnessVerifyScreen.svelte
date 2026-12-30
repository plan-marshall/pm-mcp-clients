<script lang="ts">
  import Button from '../../components/Button.svelte';
  import Spinner from '../../components/Spinner.svelte';
  import { hasMessage, humanizeKey, t } from '../../i18n';
  import { askForHarnessAddField, dropAskedHarnessAddField, isHarnessAddField } from './harnessAdd';
  import { keyedRows } from './keyedRows';
  import { listRole } from './listRole';
  import ScreenActs from './ScreenActs.svelte';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** What the verification found at one stage, as the runtime reports it. */
  interface Finding {
    stage?: string;
    /** The finding, in the runtime's sentence. */
    finding?: string;
    /** The field of the draft the finding concerns. */
    field?: string;
    /** What to change, in the runtime's sentence. */
    fix?: string;
  }

  /** The verification of a profile, as the state serves it. */
  interface Verification {
    stages?: Record<string, unknown>;
    findings?: Finding[];
  }

  /**
   * How a stage stands: passed, failed, running now, and everything else did not run.
   */
  type Result = 'passed' | 'failed' | 'running' | 'not_run';

  /** The mark of each result; the word beside it says the same to a screen reader. */
  const MARKS: Record<Result, string> = { passed: '✓', failed: '✗', running: '…', not_run: '·' };

  /**
   * The verification of an unknown harness (`harness.verify-profile`; onboarding.adoc, Add a
   * Harness That Is Not Listed): one line per stage the runtime serves, with ✓, ✗, *running* or
   * *not run*. A ✗ names each of its findings, in the runtime's sentences, and the act beside a
   * finding leads back to the field of the settings it concerns, under the catalogue's words. The
   * way to the settings is the filled act only once a stage failed; while the verification still
   * runs, which a state without a stage does too, the screen shows the wait and no act is filled.
   */
  let { view }: ScreenProps = $props();

  // The step back to the settings was refused: the field that was asked for is forgotten, so a
  // form that opens later by another way starts at its head.
  $effect(() => {
    if (view.refusal) dropAskedHarnessAddField();
  });

  const verification = $derived.by((): Verification => {
    const served = view.state?.verification;
    return served !== null && typeof served === 'object' ? (served as Verification) : {};
  });

  const findings = $derived(Array.isArray(verification.findings) ? verification.findings : []);

  /** @param served a stage's result as served @returns the result the line shows */
  function resultOf(served: unknown): Result {
    return served === 'passed' || served === 'failed' || served === 'running' ? served : 'not_run';
  }

  const stages = $derived(
    Object.entries(verification.stages ?? {}).map(([id, served]) => ({
      id,
      result: resultOf(served),
      findings: keyedRows(
        findings.filter((finding) => finding.stage === id),
        (finding) => finding.field,
      ),
    })),
  );

  const failed = $derived(stages.some((stage) => stage.result === 'failed'));
  /** Whether the verification still runs: nothing failed, and no stage is served or one is open. */
  const running = $derived(
    !failed && (stages.length === 0 || stages.some((stage) => stage.result !== 'passed')),
  );

  /** The link that returns to the settings of the harness. */
  const edit = $derived(view.linkBy('edit'));

  /** The acts of the footer: the preselected one is filled only once a stage failed. */
  const acts = $derived(
    view.links.map((link) => ({ ...link, isPrimary: link.isPrimary && failed })),
  );

  /** @param id a stage's id @returns its name, from the catalogue */
  function stageName(id: string): string {
    const key = `onboard.harness.verify.stage.${id}`;
    return hasMessage(key) ? $t(key) : humanizeKey(id);
  }

  /**
   * Returns to the settings at the field a finding concerns.
   *
   * @param finding the finding whose fix was taken
   */
  function openField(finding: Finding): void {
    if (!edit) return;
    if (isHarnessAddField(finding.field)) askForHarnessAddField(finding.field);
    view.onLink(edit.id);
  }

  /**
   * @param finding a finding
   * @returns the words of the act that leads to its field: *Change <field>* with the field's own
   *          label where the catalogue has one, else the label of the way to the settings — never
   *          the runtime's sentence, which stays the finding's text
   */
  function fixLabel(finding: Finding): string {
    const field = `onboard.field.${finding.field ?? ''}`;
    if (!edit) return '';
    return hasMessage(field)
      ? $t('web.onboard.harness.verify.change_field', { field: $t(field) })
      : view.linkLabel(edit.id);
  }
</script>

<div class="state-card" data-testid="harness-verify">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <ul class="verify-stages list-rows" {...listRole} data-testid="verify-stages">
    {#each stages as stage (stage.id)}
      <li class="verify-stage list-row" data-stage={stage.id} data-result={stage.result}>
        <span
          class={['verify-stage__mark', `verify-stage__mark--${stage.result}`]}
          aria-hidden="true">{MARKS[stage.result]}</span
        >
        <span class="verify-stage__name">{stageName(stage.id)}</span>
        <span class="verify-stage__detail">
          {#if stage.result === 'not_run' || stage.result === 'running'}
            {$t(`onboard.harness.verify.result.${stage.result}`)}
          {:else}
            <span class="sr-only">{$t(`onboard.harness.verify.result.${stage.result}`)}</span>
          {/if}
          {#each stage.findings as { row: finding, key } (key)}
            {#if finding.finding}
              <span class="verify-stage__finding">{finding.finding}</span>
            {/if}
            {#if finding.fix || (finding.field && edit)}
              <span class="verify-stage__fix">
                <span aria-hidden="true">→</span>
                {#if finding.fix}<span class="verify-stage__fix-text">{finding.fix}</span>{/if}
                {#if edit && (finding.fix || finding.field)}
                  <Button
                    variant="secondary"
                    size="sm"
                    loading={view.busy}
                    onclick={() => openField(finding)}
                  >
                    {fixLabel(finding)}
                  </Button>
                {/if}
              </span>
            {/if}
          {/each}
        </span>
      </li>
    {/each}
  </ul>
  {#if running}
    <p class="verify-running">
      <Spinner size="1rem" label={$t('web.onboard.working')} />
      <span>{$t('common.model.leave_note')}</span>
    </p>
  {/if}
  <ScreenActs {view} links={acts} />
</div>

<style>
  .verify-stage {
    display: grid;
    grid-template-columns: 1.5rem 8rem 1fr;
    gap: var(--space-3);
    align-items: baseline;
    font-size: var(--text-sm);
  }

  .verify-stage__mark--passed {
    color: var(--color-success);
  }

  .verify-stage__mark--failed {
    color: var(--color-danger);
  }

  .verify-stage__mark--not_run,
  .verify-stage__mark--running {
    color: var(--color-text-secondary);
  }

  .verify-stage__name {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .verify-stage__detail {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    min-inline-size: 0;
    color: var(--color-text-secondary);
    overflow-wrap: anywhere;
  }

  .verify-stage__finding {
    color: var(--color-text-primary);
  }

  .verify-stage__fix {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-2);
  }

  .verify-running {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    margin-block-start: var(--space-4);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  @media (max-width: 767px) {
    .verify-stage {
      grid-template-columns: 1.5rem 1fr;
    }

    .verify-stage__detail {
      grid-column: 2;
    }
  }
</style>
