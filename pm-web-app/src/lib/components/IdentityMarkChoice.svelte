<script lang="ts" module>
  /** Whether the fields of a mark stand: being read, drawn, or not readable with no mark held. */
  export type IdentityMarkChoiceState = 'reading' | 'ready' | 'failed';
</script>

<script lang="ts">
  import {
    apiClient,
    type IdentityMarkProposal,
    type IdentityMarkRecord,
    type IdentityMarkRefusal,
  } from '../api/client';
  import { untrack } from 'svelte';
  import { otherProjectMarks, sameMark } from '../display/identityMark';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import IdentityMarkField, { markToSend } from './IdentityMarkField.svelte';

  /**
   * The identity mark of a form, with what the runtime knows about it (project-onboarding.adoc and
   * starting-work.adoc, the identity mark): the proposal, read before the act and again when the id
   * or the title it is made from changes, and the marks it stands beside, the other active projects
   * of the machine or the other active epics of the project.
   *
   * The fields open on the mark the subject holds, else on the proposal, and follow a new proposal
   * until the person changes one of them; a held mark that changes elsewhere replaces what they
   * show. The host is told the mark to send at every change: the runtime assigns none by itself, so
   * a form always sends the prefilled one. A form that sends on a press asks `settled()` for the
   * mark, which waits for a proposal still on its way.
   *
   * Where the proposal cannot be read and no mark is held, no field is drawn: the line says so and
   * offers the read again, and the host is told that there is nothing to save (`onstate`).
   */
  interface Props {
    /** Whose mark it is. */
    subject: 'project' | 'epic';
    /** The project, or the project of the epic. Nothing is read while it is empty. */
    projectId: string;
    /** For an epic: its title, which its letters are proposed from. */
    title?: string;
    /** For an epic that exists: its id, so that its own pair and tone are not among the taken. */
    epicId?: string | null;
    /** The mark the subject holds, where it holds one. */
    current?: IdentityMarkRecord | null;
    /**
     * The marks of the other active projects, where the host has read them already; left out, the
     * fields read them. An epic's others always come with its project.
     */
    others?: readonly IdentityMarkRecord[];
    /** The refusal of a pair in use, as the runtime sent it. */
    refusal?: IdentityMarkRefusal | null;
    /** Shows the letters' error before the field was left, after a refused submit. */
    showErrors?: boolean;
    /** Whether the fields are disabled. */
    disabled?: boolean;
    /** Reports the mark to send, or `null` while its letters are no pair. */
    onchange?: (mark: IdentityMarkRecord | null) => void;
    /**
     * Reports whether the fields stand: `reading` until the held mark or the proposal is known,
     * `ready` with the fields drawn, `failed` where the proposal could not be read and none is held.
     */
    onstate?: (state: IdentityMarkChoiceState) => void;
    /** The test id of the fields' root. */
    testid?: string;
  }

  let {
    subject,
    projectId,
    title = '',
    epicId = null,
    current = null,
    others,
    refusal = null,
    showErrors = false,
    disabled = false,
    onchange,
    onstate,
    testid = 'mark-field',
  }: Props = $props();

  let proposal = $state<IdentityMarkProposal | null>(null);
  let proposalFailed = $state(false);
  /** The mark the fields hold; `null` until the held mark or the proposal is known. */
  let draft = $state<IdentityMarkRecord | null>(heldMark());
  /** Whether the person changed a field: from then on a new proposal no longer replaces the mark. */
  let touched = $state(false);
  let projectMark = $state<IdentityMarkRecord | null>(null);
  let readOthers = $state.raw<IdentityMarkRecord[]>([]);
  const shownOthers = $derived(subject === 'project' && others ? others : readOthers);

  /** The reads answered last win: an older answer that arrives late is dropped. */
  let proposalRead = 0;
  let contextRead = 0;
  /** The proposal read on its way, which `settled()` waits for; it never rejects. */
  let proposalPending: Promise<void> | null = null;
  /** Counts the reads the person asked for again after a failed one. */
  let retries = $state(0);
  /** The held mark the fields last followed, by its value. */
  let followed: IdentityMarkRecord | null = heldMark();

  const fieldState = $derived<IdentityMarkChoiceState>(
    draft ? 'ready' : proposalFailed ? 'failed' : 'reading',
  );

  /** @returns the mark the subject holds when the form opens */
  function heldMark(): IdentityMarkRecord | null {
    return current ? { ...current } : null;
  }

  /**
   * @param next the mark the fields hold now
   */
  function report(next: IdentityMarkRecord | null): void {
    onchange?.(markToSend(next, proposal));
  }

  /**
   * @param next the mark a field changed to
   */
  function onFieldChange(next: IdentityMarkRecord): void {
    touched = true;
    draft = next;
    report(next);
  }

  /**
   * The mark to send, once no proposal is on its way any more: a form that sends on a press waits
   * here, so a press before the answer never sends the step without the mark it shows.
   *
   * @returns the mark to send, `null` while its letters are no pair, `undefined` without a field
   */
  export async function settled(): Promise<IdentityMarkRecord | null | undefined> {
    while (proposalPending) {
      await proposalPending;
    }
    return draft ? markToSend(draft, proposal) : undefined;
  }

  /** Reads the proposal again after a read that failed. */
  function readAgain(): void {
    proposalFailed = false;
    retries += 1;
  }

  // The proposal is the runtime's read; it is asked for again when what it is made from changes.
  $effect(() => {
    const id = projectId.trim();
    const epicTitle = title.trim();
    const epic = epicId;
    void retries;
    if (!id || (subject === 'epic' && !epicTitle)) return;
    const read = ++proposalRead;
    const pending = apiClient
      .getIdentityMarkProposal(
        id,
        subject === 'epic' ? { title: epicTitle, epicId: epic } : undefined,
      )
      .then((answer) => {
        if (read !== proposalRead) return;
        proposal = answer;
        proposalFailed = false;
        if (!touched && !current) {
          draft = { letters: answer.letters, colour: answer.colour };
        }
        report(draft);
      })
      .catch(() => {
        if (read !== proposalRead) return;
        proposalFailed = true;
      })
      .finally(() => {
        if (proposalPending === pending) proposalPending = null;
      });
    proposalPending = pending;
  });

  // A held mark that changes elsewhere, by its value, replaces what the fields show: a save from
  // these fields would else write the old mark back. The mark the fields just saved is the same
  // value, and changes nothing.
  $effect(() => {
    const held = current;
    if (sameMark(held, followed)) return;
    followed = held ? { ...held } : null;
    if (!held) return;
    untrack(() => {
      if (sameMark(held, draft)) return;
      draft = { ...held };
      touched = false;
      report(draft);
    });
  });

  $effect(() => {
    onstate?.(fieldState);
  });

  // The marks the preview stands beside, and for an epic the mark of its project.
  $effect(() => {
    const id = projectId.trim();
    const epic = epicId;
    if (!id) return;
    const read = ++contextRead;
    if (subject === 'epic') {
      void apiClient
        .getProjectDetail(id)
        .then((detail) => {
          if (read !== contextRead) return;
          projectMark = detail.mark ?? null;
          readOthers = (detail.epics ?? [])
            .filter((other) => other.epic_id !== epic)
            .flatMap((other) => (other.mark ? [other.mark] : []));
        })
        .catch(() => undefined);
      return;
    }
    if (others) return;
    void apiClient
      .getProjectExplorer()
      .then((explorer) => {
        if (read !== contextRead) return;
        readOthers = otherProjectMarks(explorer.all_projects ?? [], id);
      })
      .catch(() => undefined);
  });
</script>

{#if draft}
  <IdentityMarkField
    {subject}
    value={draft}
    {proposal}
    {projectMark}
    others={shownOthers}
    {refusal}
    {showErrors}
    {disabled}
    onchange={onFieldChange}
    {testid}
  />
{:else if proposalFailed}
  <div class="mark-choice__failed" data-testid={`${testid}-proposal-failed`}>
    <p class="mark-choice__failed-text" role="status">{$t('common.mark.proposal_failed')}</p>
    <Button
      variant="secondary"
      size="sm"
      {disabled}
      on:click={readAgain}
      data-testid={`${testid}-proposal-retry`}
    >
      {$t('common.action.retry')}
    </Button>
  </div>
{/if}

<style>
  .mark-choice__failed {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-3);
  }

  .mark-choice__failed-text {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }
</style>
