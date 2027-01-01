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
  import { tick, untrack } from 'svelte';
  import { otherProjectMarks, sameMark } from '../display/identityMark';
  import { t } from '../i18n';
  import { runtimeStore } from '../stores/runtime';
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
   * offers the read again, and the host is told that there is nothing to save (`onstate`). The line
   * stays while the read runs again, and the fields that follow it take the focus the pressed
   * control held.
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
     * A mark the person changed that a host kept while its step was left, with whether it was
     * changed: the fields open on it instead of the proposal, and follow it as their own.
     */
    restored?: { mark: IdentityMarkRecord; touched: boolean } | null;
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
    restored = null,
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
  let draft = $state<IdentityMarkRecord | null>(restored ? { ...restored.mark } : heldMark());
  /** Whether the person changed a field: from then on a new proposal no longer replaces the mark. */
  let touched = $state(restored?.touched ?? false);
  let projectMark = $state<IdentityMarkRecord | null>(null);
  /** For an epic: whether the record of its project was read, so a missing mark is known. */
  let projectMarkKnown = $state(false);
  let readOthers = $state.raw<IdentityMarkRecord[]>([]);
  const shownOthers = $derived(subject === 'project' && others ? others : readOthers);

  /** The mark events the runtime announced; a derived value, so no other change of the store counts. */
  const markChanges = $derived($runtimeStore.identityMarkChanges ?? 0);

  /** The reads answered last win: an older answer that arrives late is dropped. */
  let proposalRead = 0;
  let contextRead = 0;
  /** The proposal read on its way, which `settled()` waits for; it never rejects. */
  let proposalPending: Promise<void> | null = null;

  /** The presses that wait until no proposal is on its way. */
  let proposalWaiters: Array<() => void> = [];
  /** Counts the reads the person asked for again after a failed one. */
  let retries = $state(0);
  /** Whether a proposal read is on its way, which the control that asks again shows. */
  let reading = $state(false);
  /** Whether the read on its way was asked for by the person: its fields then take the focus. */
  let askedAgain = false;
  let root = $state<HTMLElement | null>(null);
  /** Whether the proposal can be read at all: an epic without a title has none. */
  const readable = $derived(projectId.trim() !== '' && (subject !== 'epic' || title.trim() !== ''));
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
   * @returns whether the fields show the held mark they followed last: a record read without its
   *   mark for a while leaves that mark in the fields, and no proposal replaces or removes it
   */
  function showsHeldMark(): boolean {
    return followed !== null && sameMark(draft, followed);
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
   * Keeps the mark the fields hold, with whether the person changed it, so a host that leaves and
   * returns to its step shows it again.
   *
   * @returns the mark and whether it was changed, or `null` while no field holds one
   */
  export function park(): { mark: IdentityMarkRecord; touched: boolean } | null {
    return draft ? { mark: { ...draft }, touched } : null;
  }

  /**
   * The mark to send, once no proposal is on its way any more: a form that sends on a press waits
   * here, so a press before the answer never sends the step without the mark it shows.
   *
   * @returns the mark to send, `null` while its letters are no pair, `undefined` without a field
   */
  export async function settled(): Promise<IdentityMarkRecord | null | undefined> {
    while (proposalPending) {
      // The wait is for "no proposal on its way", not for one request: a request that a newer
      // one replaced may never answer, and the newer one's answer ends the wait.
      await new Promise<void>((resolve) => proposalWaiters.push(resolve));
    }
    return draft ? markToSend(draft, proposal) : undefined;
  }

  /** Notes that no proposal is on its way any more, and wakes the presses that wait for that. */
  function proposalSettled(): void {
    proposalPending = null;
    const waiting = proposalWaiters;
    proposalWaiters = [];
    for (const wake of waiting) wake();
  }

  /**
   * Reads the proposal again after a read that failed. The line stays until the read answers: a
   * second failure leaves it as it is, and the control that was pressed never vanishes under it.
   */
  function readAgain(): void {
    if (!readable || reading) return;
    askedAgain = true;
    retries += 1;
  }

  /**
   * Tells the fields which mark the runtime keeps after a save from them. It is the mark they
   * follow from then on, so its announcement, read after the person went on typing, replaces
   * nothing.
   *
   * @param mark the mark the runtime answered the save with
   */
  export function kept(mark: IdentityMarkRecord): void {
    followed = { ...mark };
    if (sameMark(mark, draft)) return;
    draft = { ...mark };
    touched = false;
    report(draft);
  }

  /** Moves the focus to the first field, once the fields a read brought are drawn. */
  async function focusFields(): Promise<void> {
    await tick();
    root?.querySelector<HTMLElement>('input')?.focus();
  }

  // The proposal is the runtime's read; it is asked for again when what it is made from changes.
  $effect(() => {
    const id = projectId.trim();
    const epicTitle = title.trim();
    const epic = epicId;
    void retries;
    // A read that started for what the fields no longer show is dropped with its answer.
    const read = ++proposalRead;
    if (!id || (subject === 'epic' && !epicTitle)) {
      reading = false;
      // Nothing is asked for any more: a request made for what the fields showed before is not
      // waited for.
      if (proposalPending) proposalSettled();
      return;
    }
    reading = true;
    const pending = apiClient
      .getIdentityMarkProposal(
        id,
        subject === 'epic' ? { title: epicTitle, epicId: epic } : undefined,
      )
      .then((answer) => {
        if (read !== proposalRead) return;
        proposal = answer;
        proposalFailed = false;
        if (!touched && !current && !showsHeldMark()) {
          draft = { letters: answer.letters, colour: answer.colour };
        }
        report(draft);
        if (askedAgain) void focusFields();
      })
      .catch(() => {
        if (read !== proposalRead) return;
        proposalFailed = true;
        // A proposal the fields still show as it came was made for an id or a title they no longer
        // belong to: it goes, and the line offers the read again. A held mark and a mark the
        // person changed are theirs and stay, and so does a held mark whose record is read
        // without it for a while.
        if (draft && !touched && !current && !showsHeldMark()) {
          draft = null;
          proposal = null;
          onchange?.(null);
        }
      })
      .finally(() => {
        if (read === proposalRead) {
          reading = false;
          askedAgain = false;
        }
        if (proposalPending === pending) proposalSettled();
      });
    proposalPending = pending;
  });

  // A held mark that changes elsewhere, by its value, replaces what the fields show: a save from
  // these fields would else write the old mark back. The mark the fields just saved (`kept`) is
  // the same value and changes nothing, and so does a record that is read without its mark for a
  // while: a mark is never taken away, so the one followed last still stands.
  $effect(() => {
    const held = current;
    if (!held || sameMark(held, followed)) return;
    followed = { ...held };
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
    // The marks around the fields are read again when a mark changed: the tones of an epic are
    // drawn in the colour its project has now, beside the marks its neighbours have now.
    void markChanges;
    if (!id) return;
    const read = ++contextRead;
    if (subject === 'epic') {
      void apiClient
        .getProjectDetail(id)
        .then((detail) => {
          if (read !== contextRead) return;
          projectMark = detail.mark ?? null;
          projectMarkKnown = true;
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

<!-- The wrapper is no box of its own: it only lets the fields a read brought be found for the focus. -->
<div class="mark-choice" bind:this={root}>
  {#if draft}
    <IdentityMarkField
      {subject}
      value={draft}
      {proposal}
      {projectMark}
      {projectMarkKnown}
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
        disabled={disabled || !readable}
        loading={reading}
        on:click={readAgain}
        data-testid={`${testid}-proposal-retry`}
      >
        {$t('common.action.retry')}
      </Button>
    </div>
  {/if}
</div>

<style>
  .mark-choice {
    display: contents;
  }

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
