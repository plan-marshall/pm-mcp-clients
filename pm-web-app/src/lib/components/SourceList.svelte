<script lang="ts">
  import { onDestroy, onMount } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import type { SourceKindOffer, StartSource } from '../api/client';
  import { failureMessage, offerReason, resetTime, settledSource } from '../start/sourceLabels';
  import Icon from './Icon.svelte';
  import Button from './Button.svelte';
  import CountBadge from './CountBadge.svelte';
  import ActMenu, { type ActMenuItem } from './ActMenu.svelte';

  export let sources: StartSource[] = [];
  export let offers: SourceKindOffer[] = [];
  export let canContinue = false;
  export let chatAvailable = false;
  export let chatDisabledReason = '';
  /** The replies that arrived while the chat was hidden, which the chat's act counts. */
  export let chatCount = 0;
  export let busy = false;
  export let onAdd: (kind: string) => void = () => {};
  export let onRemove: (sourceId: string) => void = () => {};
  export let onRetry: (sourceId: string) => void = () => {};
  export let onAccept: (sourceId: string, reason: string) => void = () => {};
  export let onChat: () => void = () => {};

  /**
   * The one "Add a source" menu: the kinds the entry offers, each disabled with its reason where
   * it does not combine with the sources already listed (`starting-work.adoc#sources`).
   */
  let addOpen = false;
  let addTrigger: HTMLButtonElement | null = null;

  $: addItems = offers.map(
    (offer): ActMenuItem => ({
      id: offer.kind,
      label: $t('start.source.add', { kind: $t(`start.source.${offer.kind}`) }),
      disabled: !offer.available,
      disabledReason: offer.available ? undefined : offerReason(offer, $t),
      onclick: () => onAdd(offer.kind),
    }),
  );

  let now = Date.now();
  let acceptSourceId = '';
  let acceptReason = '';
  let timer: ReturnType<typeof setInterval> | null = null;

  onMount(() => {
    timer = setInterval(() => (now = Date.now()), 30_000);
  });

  onDestroy(() => {
    if (timer) clearInterval(timer);
  });

  /** The sources that still owe a state before Continue may be offered. */
  $: waiting = sources.length === 0 ? 1 : sources.filter((source) => !settledSource(source)).length;

  function stateText(source: StartSource): string {
    if ((source.state === 'failed' || source.state === 'unscreened') && source.failure) {
      const message = failureMessage(source.failure, $currentLocale);
      return $t(message.key, message.args);
    }
    return $t(`start.state.${source.state}`);
  }

  function countdown(resetsAt?: number | null): string {
    if (!resetsAt) return '';
    const seconds = Math.max(0, resetsAt - Math.floor(now / 1000));
    const minutes = Math.floor(seconds / 60);
    return `${minutes}:${String(seconds % 60).padStart(2, '0')}`;
  }

  function beginAccept(sourceId: string): void {
    acceptSourceId = sourceId;
    acceptReason = '';
  }

  function confirmAccept(): void {
    if (!acceptSourceId || !acceptReason.trim()) return;
    onAccept(acceptSourceId, acceptReason.trim());
    acceptSourceId = '';
    acceptReason = '';
  }

  function changedFiles(source: StartSource): number {
    return (source.changed_files ?? []).filter((file) => file.untrusted).length;
  }

  function isUntrusted(source: StartSource): boolean {
    return (
      source.trust === 'untrusted' ||
      Boolean(source.disposition) ||
      (source.kind === 'pull_request' && changedFiles(source) > 0)
    );
  }
</script>

<section class="source-list" data-testid="source-list">
  <ul class="source-list__lines">
    {#each sources as source (source.source_id)}
      <li class="source-line" data-testid={`source-${source.source_id}`}>
        <span class="source-line__mark" aria-hidden="true">
          {#if source.state === 'failed'}<Icon
              name="state.error"
              size={16}
            />{:else if source.state === 'flagged'}<Icon
              name="state.alert"
              size={16}
            />{:else if source.state === 'unscreened'}<Icon
              name="state.clock"
              size={16}
            />{:else if settledSource(source)}<Icon name="state.check" size={16} />{:else}<Icon
              name="act.start"
              size={16}
            />{/if}
        </span>
        <span class="source-line__kind">{$t(`start.source.${source.kind}`)}</span>
        <span class="source-line__reference">
          {source.title ?? source.reference}
        </span>
        <span class="source-line__state" data-testid={`state-${source.source_id}`}>
          {stateText(source)}
        </span>
        {#if source.failure?.cause === 'rate_limited'}
          <span
            class="source-line__rate"
            data-testid={`rate-limit-${source.source_id}`}
            data-remaining={countdown(source.failure.resets_at)}
          >
            {resetTime(source.failure.resets_at, $currentLocale)}
          </span>
        {/if}
        {#if source.trust === 'third_party'}
          <span class="source-line__badge" data-testid={`by-others-${source.source_id}`}>
            {$t('start.state.by_others')}
          </span>
        {/if}
        {#if isUntrusted(source)}
          <span class="source-line__badge" data-testid={`untrusted-${source.source_id}`}>
            {$t('start.state.untrusted')}
          </span>
        {/if}

        <span class="source-line__actions">
          {#if source.state === 'failed' && source.failure?.cause !== 'no_local_changes'}
            <Button
              variant="secondary"
              size="sm"
              data-testid={`retry-${source.source_id}`}
              disabled={busy}
              on:click={() => onRetry(source.source_id)}
            >
              {$t('start.source.retry')}
            </Button>
          {/if}
          {#if source.state === 'flagged' || source.state === 'unscreened'}
            <Button
              variant="secondary"
              size="sm"
              data-testid={`accept-${source.source_id}`}
              disabled={busy}
              on:click={() => beginAccept(source.source_id)}
            >
              {source.state === 'flagged'
                ? $t('start.issue.flagged.accept')
                : $t('start.unscreened.accept')}
            </Button>
          {/if}
          <Button
            variant="ghost"
            size="sm"
            data-testid={`remove-${source.source_id}`}
            disabled={busy}
            on:click={() => onRemove(source.source_id)}
          >
            {$t('start.source.remove_it')}
          </Button>
        </span>

        {#if source.state === 'flagged' && (source.spans?.length ?? 0) > 0}
          <div class="source-line__flagged" data-testid={`flagged-${source.source_id}`}>
            <p class="source-line__flagged-title">{$t('start.issue.flagged.title')}</p>
            {#each source.spans ?? [] as span}
              <p class="source-line__span">
                <mark title={span.reason}>{span.text}</mark>
                <span class="source-line__span-reason">{span.reason}</span>
              </p>
            {/each}
          </div>
        {/if}

        {#if source.disposition === 'accept_untrusted' && source.disposition_reason}
          <p class="source-line__reason" data-testid={`disposition-${source.source_id}`}>
            {source.disposition_reason}
          </p>
        {/if}

        {#if source.kind === 'pull_request' && changedFiles(source) > 0}
          <div class="source-line__files" data-testid={`pr-files-${source.source_id}`}>
            <span>{$t('start.pr.files_untrusted', { count: changedFiles(source) })}</span>
            <ul>
              {#each source.changed_files ?? [] as file}
                <li class:untrusted={file.untrusted}>{file.path}</li>
              {/each}
            </ul>
          </div>
        {/if}

        {#if acceptSourceId === source.source_id}
          <div class="source-line__accept" data-testid={`accept-form-${source.source_id}`}>
            <label>
              <span>{$t('start.issue.flagged.title')}</span>
              <input
                type="text"
                data-testid={`accept-reason-${source.source_id}`}
                bind:value={acceptReason}
              />
            </label>
            <Button
              variant="secondary"
              size="sm"
              data-testid={`accept-confirm-${source.source_id}`}
              disabled={!acceptReason.trim()}
              on:click={confirmAccept}
            >
              {$t('start.decomposition.accept')}
            </Button>
          </div>
        {/if}
      </li>
    {/each}
  </ul>

  <div class="source-list__add" data-testid="source-add">
    <Button
      variant="secondary"
      data-testid="source-add-menu"
      aria-haspopup="menu"
      aria-expanded={addOpen ? 'true' : 'false'}
      disabled={busy || addItems.length === 0}
      bind:buttonElement={addTrigger}
      on:click={() => (addOpen = !addOpen)}
    >
      {$t('start.action.add_source')}
    </Button>
    <ActMenu
      items={addItems}
      label={$t('start.action.add_source')}
      open={addOpen}
      {busy}
      triggerElement={addTrigger}
      onClose={() => (addOpen = false)}
    />
  </div>

  <div class="source-list__footer">
    <Button
      variant="secondary"
      data-testid="source-chat"
      disabled={!chatAvailable || busy}
      disabledReason={chatAvailable ? undefined : $t(chatDisabledReason || 'start.chat.waits')}
      on:click={onChat}
    >
      {$t('start.sources.chat')}
      {#if chatCount > 0}
        <CountBadge
          count={chatCount}
          label={$t('control.chat.replies', { count: chatCount })}
        />
      {/if}
    </Button>
    {#if !canContinue}
      <span class="source-list__waits" data-testid="source-waits">
        {$t('start.sources.waits', { count: waiting })}
      </span>
    {/if}
  </div>
</section>

<style>
  .source-list {
    display: flex;
    flex-direction: column;
    gap: var(--space-3, 0.75rem);
  }

  .source-list__lines {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
  }

  /* Every source line carries the shared 1px rule in --color-border under it, including the last. */
  .source-line {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .source-line__mark {
    width: 1.25rem;
    text-align: center;
    font-weight: 700;
  }

  .source-line__kind {
    font-weight: 600;
  }

  .source-line__reference {
    overflow-wrap: anywhere;
    flex: 1 1 12rem;
  }

  .source-line__state {
    color: var(--color-text-muted);
  }

  .source-line__rate {
    font-variant-numeric: tabular-nums;
    color: var(--color-attention-text);
  }

  .source-line__badge {
    padding: 1px 6px;
    border-radius: var(--radius-sm);
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
    font-size: var(--text-xs);
  }

  .source-line__actions {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-1);
  }

  .source-line__flagged,
  .source-line__files,
  .source-line__accept {
    flex-basis: 100%;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .source-line__flagged-title {
    margin: 0;
    font-weight: 600;
  }

  .source-line__span,
  .source-line__reason,
  .source-list__waits {
    margin: 0;
    color: var(--color-text-muted);
    font-size: var(--text-sm);
  }

  .source-line__span mark {
    background-color: var(--color-attention-subtle);
    color: inherit;
  }

  .source-line__span-reason {
    margin-left: var(--space-1);
  }

  .source-line__files ul {
    margin: 0;
    padding-left: var(--space-4);
  }

  .source-line__files li.untrusted {
    color: var(--color-attention-text);
  }

  .source-list__add,
  .source-list__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2, 0.5rem);
  }

  .source-list__add {
    position: relative;
  }

  @media (max-width: 640px) {
    .source-line {
      align-items: flex-start;
    }

    .source-line__reference {
      flex-basis: 100%;
    }
  }
</style>
