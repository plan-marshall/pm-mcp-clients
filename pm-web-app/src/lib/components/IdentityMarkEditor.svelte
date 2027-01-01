<script lang="ts">
  import { onDestroy } from 'svelte';
  import {
    apiClient,
    identityMarkRefusalOf,
    type IdentityMarkRecord,
    type IdentityMarkRefusal,
  } from '../api/client';
  import { sameMark } from '../display/identityMark';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import FormStatus from './FormStatus.svelte';
  import IdentityMarkChoice, { type IdentityMarkChoiceState } from './IdentityMarkChoice.svelte';

  /**
   * The identity mark of a project or an epic that exists, with its own _Save the mark_
   * (project-onboarding.adoc and starting-work.adoc, the identity mark): the fields of the form the
   * mark was chosen in, opened on the mark the subject holds, and one act that sets it.
   *
   * The mark is no part of the project's settings record or of the epic's values, so it is saved by
   * its own act and never with theirs. A pair in use stays in the field with its holder and the
   * free pairs; the runtime announces a saved mark with its event, which the places that draw it
   * follow.
   *
   * The editor tells its host whether the person changed the mark and has not saved it
   * (`onchanged`), so the form it stands in asks before that change is lost
   * (components-fields.adoc, Submitting). The proposal the fields read is no change, and an
   * editor that is taken away reports that no change is left.
   *
   * _Save the mark_ stands only with the fields: where the proposal cannot be read and no mark is
   * held, there is nothing to save, and the fields' own line offers the read again.
   */
  interface Props {
    /** Whose mark it is. */
    subject: 'project' | 'epic';
    /** The project, or the project of the epic. */
    projectId: string;
    /** For an epic: its id, which the act addresses. */
    epicId?: string | null;
    /** For an epic: its title, which its letters are proposed from. */
    title?: string;
    /** The mark the subject holds, where it holds one, or the one a refused act asked for. */
    current?: IdentityMarkRecord | null;
    /** The refusal the editor opens on, where the act that led here was refused for its pair. */
    refused?: IdentityMarkRefusal | null;
    /** Whether the act that led here failed for another reason: the editor opens saying so. */
    failed?: boolean;
    /** Whether the fields and the act are disabled. */
    disabled?: boolean;
    /** Reports that a save was started. */
    onsaving?: () => void;
    /** Reports the mark the runtime keeps after a save. */
    onsaved?: (mark: IdentityMarkRecord) => void;
    /**
     * Reports whether the person changed a field of the mark and has not saved it: `true` at the
     * first change, `false` once a save has succeeded or the editor is gone with the change.
     */
    onchanged?: (changed: boolean) => void;
    /** The test id of the editor's root; its parts carry it as a prefix. */
    testid?: string;
  }

  let {
    subject,
    projectId,
    epicId = null,
    title = '',
    current = null,
    refused = null,
    failed = false,
    disabled = false,
    onsaving,
    onsaved,
    onchanged,
    testid = 'mark-editor',
  }: Props = $props();

  /** The mark to send, or `null` while its letters are no pair. */
  let chosen = $state<IdentityMarkRecord | null>(openingMark());
  let refusal = $state<IdentityMarkRefusal | null>(openingRefusal());
  let showErrors = $state(false);
  let saving = $state(false);
  /** Whether the fields stand; the act is drawn only with them. */
  let fieldState = $state<IdentityMarkChoiceState>(openingState());
  let result = $state<'saved' | 'failed' | null>(openingResult());
  let choice = $state<IdentityMarkChoice | undefined>(undefined);

  /**
   * Whether the person changed a field (letters, colour, glyph, a free pair taken by its button)
   * since the last save. The proposal the fields read raises no event and is no change.
   */
  let touched = false;
  /**
   * Whether the editor was taken away. A save can outlive it, and its answer then says nothing of
   * what is changed: the host may hold the change of the editor that stands in its place by now.
   */
  let gone = false;

  /**
   * @param next whether the mark holds a change of the person that is not saved
   */
  function setTouched(next: boolean): void {
    if (touched === next) return;
    touched = next;
    onchanged?.(next);
  }

  // An editor that goes takes its fields along, whatever took it away (its tab, or a subject that
  // offers no mark any more): the host holds no change that nothing can save or show.
  onDestroy(() => {
    gone = true;
    setTouched(false);
  });

  const statusText = $derived.by(() => {
    if (result === 'saved') return $t('common.mark.saved');
    if (result === 'failed') return $t('common.mark.save_failed');
    return '';
  });

  /** @returns the mark the editor opens on */
  function openingMark(): IdentityMarkRecord | null {
    return current ? { ...current } : null;
  }

  /** @returns the state the fields open in: drawn at once on a held mark, else being read */
  function openingState(): IdentityMarkChoiceState {
    return current ? 'ready' : 'reading';
  }

  /** @returns the result the editor opens on */
  function openingResult(): 'failed' | null {
    return failed && !refused ? 'failed' : null;
  }

  /** @returns the refusal the editor opens on */
  function openingRefusal(): IdentityMarkRefusal | null {
    return refused;
  }

  /**
   * @param mark the mark to send now
   */
  function onChosen(mark: IdentityMarkRecord | null): void {
    // The result stands until the mark changes: the proposal arriving reports the same mark again.
    if (!sameMark(mark, chosen)) result = null;
    chosen = mark;
  }

  // A mark the fields show that the project holds again — the person changed it back, or the
  // fields followed a mark another client saved — is no change left to save.
  $effect(() => {
    if (current && chosen && sameMark(current, chosen)) setTouched(false);
  });

  /** Sets the mark; an unfinished pair is named in its field and nothing is sent. */
  async function save(): Promise<void> {
    if (saving) return;
    const mark = chosen;
    if (!mark || (subject === 'epic' && !epicId)) {
      showErrors = true;
      return;
    }
    saving = true;
    result = null;
    // The callbacks of the press: the owner can stand on another subject once the answer arrives.
    const report = onsaved;
    const reportChanged = onchanged;
    onsaving?.();
    try {
      const answer =
        subject === 'epic' && epicId
          ? await apiClient.setEpicMark(epicId, mark)
          : await apiClient.setProjectMark(projectId, mark);
      const keptMark = answer.mark ?? mark;
      refusal = null;
      showErrors = false;
      // The fields follow the mark the runtime keeps: its announcement then replaces no later change.
      choice?.kept(keptMark);
      result = 'saved';
      // The fields are held still while the act runs, so what was saved is all the person changed.
      touched = false;
      if (!gone) reportChanged?.(false);
      report?.(keptMark);
    } catch (failure: unknown) {
      refusal = identityMarkRefusalOf(failure);
      // A pair in use is said in its field, with the free pairs; any other failure by the form.
      result = refusal ? null : 'failed';
    } finally {
      saving = false;
    }
  }
</script>

<!-- A field the person changed raises its event here; the wrapper is no control of its own. -->
<div
  class="mark-editor"
  role="presentation"
  data-testid={testid}
  oninput={() => setTouched(true)}
  onchange={() => setTouched(true)}
>
  <IdentityMarkChoice
    bind:this={choice}
    {subject}
    {projectId}
    {epicId}
    {title}
    {current}
    {refusal}
    {showErrors}
    disabled={disabled || saving}
    onchange={onChosen}
    onstate={(state) => (fieldState = state)}
    testid={`${testid}-field`}
  />
  <FormStatus message={statusText} tone={result === 'failed' ? 'danger' : 'success'} />
  {#if fieldState === 'ready'}
    <div class="mark-editor__actions">
      <Button
        variant="secondary"
        {disabled}
        loading={saving}
        on:click={save}
        data-testid={`${testid}-save`}
      >
        {$t('common.mark.save')}
      </Button>
    </div>
  {/if}
</div>

<style>
  .mark-editor {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .mark-editor__actions {
    display: flex;
    justify-content: flex-start;
  }
</style>
