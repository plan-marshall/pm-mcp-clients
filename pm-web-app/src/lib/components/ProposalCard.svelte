<script lang="ts">
  import { translateChatMessage, translateProposalApplies } from '../chat/messages';
  import { hrefWithoutChat, oneColumnWindow } from '../chat/markdown';
  import type { ChatProposal, ChatSubject } from '../chat/types';
  import { narrowLayout } from '../utils/narrowLayout';
  import { diffLines } from '../utils/lineDiff';
  import { diffWords, type WordSegment } from '../utils/wordDiff';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import ChatStatusCard from './ChatStatusCard.svelte';
  import Link from './Link.svelte';

  export interface ProposalCardProps {
    proposal: ChatProposal;
    subject?: ChatSubject | null;
    subjectLabel?: string;
    /** The plan the revision belongs to; the chat's own subject where it names none. */
    plan?: string;
    /** The plan's version after an applied revision, where the chat read it. */
    appliedVersion?: number | null;
    /** The mount's own words for the proposal's acts, where it names them. */
    acceptLabel?: string | null;
    rejectLabel?: string | null;
    /** The project a follow-up proposal opens its start in, where the mount knows it. */
    followUpProject?: string | null;
    busy?: boolean;
    onaccept?: (turnId: string) => void;
    onreject?: (turnId: string) => void;
  }

  let {
    proposal,
    subject = null,
    subjectLabel = '',
    plan,
    appliedVersion = null,
    acceptLabel: ownAcceptLabel = null,
    rejectLabel: ownRejectLabel = null,
    followUpProject = null,
    busy = false,
    onaccept,
    onreject,
  }: ProposalCardProps = $props();

  const COLLAPSE_AFTER = 12;

  interface DisplayLine {
    sign: '−' | '+';
    kind: 'removed' | 'added';
    segments: WordSegment[];
  }

  let expanded = $state(false);

  let planId = $derived(plan ?? (subjectLabel || subject?.id || ''));
  let kindTitle = $derived($t('control.chat.proposal.kind', { kind: proposal.kind }));
  let appliesText = $derived(
    proposal.applies ? translateProposalApplies($t, proposal.applies, planId) : '',
  );
  let findingText = $derived(proposal.finding ? translateChatMessage($t, proposal.finding) : '');
  let blockedFinding = $derived(
    proposal.finding?.key === 'chat.finding.changed_since' ||
      proposal.finding?.key === 'chat.finding.already_queued',
  );

  let isOpen = $derived(proposal.state === 'open' || proposal.state === 'refused');
  let isRefused = $derived(proposal.state === 'refused');
  let acceptDisabled = $derived(
    blockedFinding || isRefused,
  );
  let acceptReason = $derived(
    blockedFinding
      ? findingText
      : isRefused
        ? findingText || $t('control.chat.check_failed', { reason: '' })
        : undefined,
  );

  let acceptLabel = $derived.by(() => {
    if (ownAcceptLabel) return ownAcceptLabel;
    if (proposal.kind === 'answer') return $t('decision.chat.use_words');
    if (proposal.kind === 'follow_up') return $t('control.chat.follow_up.start');
    return $t('control.chat.accept');
  });
  let rejectLabel = $derived(ownRejectLabel ?? $t('control.chat.reject'));

  let taskIdOf = $derived.by(() => {
    const args = proposal.applies?.args;
    const task = args && typeof args.task_id === 'string' ? args.task_id : '';
    return task || null;
  });

  let lines = $derived.by(() => {
    const diff = diffLines(proposal.before ?? '', proposal.after ?? '');
    const display: DisplayLine[] = [];
    for (const row of diff.rows) {
      if (row.kind === 'same') continue;
      if (row.kind === 'remove') {
        display.push({
          sign: '−',
          kind: 'removed',
          segments: [{ text: row.left ?? '', changed: false }],
        });
      } else if (row.kind === 'add') {
        display.push({
          sign: '+',
          kind: 'added',
          segments: [{ text: row.right ?? '', changed: false }],
        });
      } else {
        const words = diffWords(row.left ?? '', row.right ?? '');
        display.push({ sign: '−', kind: 'removed', segments: words.before });
        display.push({ sign: '+', kind: 'added', segments: words.after });
      }
    }
    return display;
  });

  let hidden = $derived(lines.length > COLLAPSE_AFTER && !expanded);
  let visibleLines = $derived(hidden ? lines.slice(0, COLLAPSE_AFTER) : lines);

  let acceptedRevision = $derived(proposal.state === 'accepted' && proposal.kind !== 'follow_up');
  let acceptedFollowUp = $derived(proposal.state === 'applied' && proposal.kind === 'follow_up');
  /** The entry the applied follow-up opened, where the record names one. */
  let openedEntry = $derived((proposal.entry_id ?? '').trim());
  let followUpOpened = $derived(
    openedEntry
      ? $t('control.chat.follow_up.opened_entry', {
          project: followUpProject ?? planId,
          entry: openedEntry,
        })
      : $t('control.chat.follow_up.opened', { project: followUpProject ?? planId }),
  );
  /** The way beside the line: the opened entry itself where it is named, else the start. */
  let followUpHref = $derived(
    openedEntry ? `/entries/${encodeURIComponent(openedEntry)}` : '/start',
  );

  /**
   * The line a decided proposal folds into, or `null` while its card stays open.
   *
   * @returns the folded notice text, or `null`
   */
  let folded = $derived.by<string | null>(() => {
    switch (proposal.state) {
      case 'lapsed':
        return $t('control.chat.lapsed', { plan: planId });
      case 'replaced':
        return $t('control.chat.replaced');
      case 'rejected':
        return $t('control.chat.rejected');
      case 'accepted':
        return proposal.applies
          ? translateProposalApplies($t, proposal.applies, planId)
          : $t('control.chat.at_boundary');
      case 'applied':
        if (proposal.kind === 'follow_up') return followUpOpened;
        return $t('control.chat.applied', {
          version: appliedVersion ?? 'none',
          subject: subjectLabel || planId,
          plan: planId,
        });
      default:
        return null;
    }
  });

  let queuedLine = $derived.by(() => {
    if (!proposal.applies) return '';
    if (proposal.applies.key === 'chat.applies.on_start') {
      return $t('control.chat.revision_queued', { applies: 'on_start', plan: planId });
    }
    return $t('control.chat.revision_queued', {
      applies: 'after_task',
      task_id: taskIdOf ?? '',
    });
  });
  let queuedHref = $derived.by(() => {
    if (!planId) return '/overview';
    const base = `/plans/${encodeURIComponent(planId)}?chat=open`;
    const own = subject?.kind === 'plan' && subject.id === planId;
    // The chat stays beside the plan of its own subject; another subject, or a one-column window,
    // pushes the plan without the chat (`chat.adoc#status-cards`). The layout store keeps the link
    // right when the window narrows while the card stays mounted.
    return own && !$narrowLayout && !oneColumnWindow() ? base : hrefWithoutChat(base);
  });

  /**
   * Reports the proposal's turn as accepted.
   */
  function accept(): void {
    onaccept?.(proposal.turn_id);
  }

  /**
   * Reports the proposal's turn as rejected.
   */
  function reject(): void {
    onreject?.(proposal.turn_id);
  }
</script>

{#if folded}
  <div class="proposal-notice" data-testid="proposal-folded">
    {#if acceptedRevision}
      <span>{folded}</span>
      <span class="proposal-queued" data-testid="proposal-queued-card">
        <ChatStatusCard
          kind="queued_revision"
          state={queuedLine}
          href={queuedHref}
        />
      </span>
    {:else}
      {folded}
    {/if}
    {#if acceptedFollowUp}
      <Link look="button" href={followUpHref} label={$t('control.chat.card.open')} />
    {/if}
  </div>
{:else if isOpen}
  <section class="proposal-card" data-testid="proposal-card">
    <header class="proposal-card__head">
      <h3 class="proposal-card__title">{kindTitle}</h3>
    </header>
    <p class="proposal-card__summary">{proposal.summary}</p>
    {#if appliesText}
      <p class="proposal-card__applies">{appliesText}</p>
    {/if}

    {#if lines.length > 0}
      <ol class="proposal-diff" data-testid="proposal-diff">
        {#each visibleLines as line, index (index)}
          <li class="proposal-diff__line proposal-diff__line--{line.kind}">
            <span class="proposal-diff__sign">{line.sign}</span>
            <span class="proposal-diff__text">
              {#each line.segments as segment, segmentIndex (segmentIndex)}
                {#if segment.changed}
                  <mark class="proposal-diff__word">{segment.text}</mark>
                {:else}
                  {segment.text}
                {/if}
              {/each}
            </span>
          </li>
        {/each}
      </ol>
      {#if hidden}
        <Button
          variant="ghost"
          size="sm"
          onclick={() => {
            expanded = true;
          }}
        >
          {$t('control.chat.diff.show_all', { count: lines.length })}
        </Button>
      {/if}
    {/if}

    {#if findingText}
      <p class="proposal-card__finding" data-testid="proposal-finding">{findingText}</p>
    {/if}

    <div class="proposal-card__acts">
      <Button
        variant="secondary"
        size="sm"
        loading={busy}
        onclick={reject}
      >
        {rejectLabel}
      </Button>
      <Button
        variant="primary"
        size="sm"
        icon="state.check"
        loading={busy}
        disabled={acceptDisabled}
        showReason={!findingText}
        disabledReason={acceptReason}
        onclick={accept}
      >
        {acceptLabel}
      </Button>
    </div>
  </section>
{/if}

<style>
  .proposal-card {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .proposal-card__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-2);
  }

  .proposal-card__title {
    margin: 0;
    font-size: var(--text-base);
    font-weight: 600;
  }

  .proposal-card__summary {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-primary);
  }

  .proposal-card__applies {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .proposal-card__finding {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-danger);
  }

  .proposal-diff {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    overflow-x: auto;
  }

  .proposal-diff__line {
    display: flex;
    gap: var(--space-1);
    white-space: pre-wrap;
    overflow-wrap: anywhere;
  }

  .proposal-diff__line--removed {
    background-color: var(--color-diff-removed);
  }

  .proposal-diff__line--added {
    background-color: var(--color-diff-added);
  }

  .proposal-diff__sign {
    flex-shrink: 0;
    width: 1ch;
    text-align: center;
    color: var(--color-text-secondary);
  }

  .proposal-diff__word {
    background-color: transparent;
    color: inherit;
    font-weight: 700;
    text-decoration: underline;
  }

  .proposal-card__acts {
    display: flex;
    justify-content: flex-end;
    gap: var(--space-2);
  }

  .proposal-notice {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: var(--space-2);
    margin: 0;
    text-align: center;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .proposal-queued {
    display: inline-flex;
  }
</style>
