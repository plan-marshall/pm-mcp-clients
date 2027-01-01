<script lang="ts">
  import { onDestroy, tick } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import type { SourceKindOffer, StartSource } from '../api/client';
  import {
    acceptedSource,
    failureMessage,
    offerReason,
    settledSource,
  } from '../start/sourceLabels';
  import { formatAddress } from '../routes';
  import { chatDisabledReasonKey } from '../display/chatDisabledReason';
  import { displayUnit } from '../display';
  import Icon from './Icon.svelte';
  import Button from './Button.svelte';
  import CountBadge from './CountBadge.svelte';
  import PathText from './PathText.svelte';
  import TextField from './TextField.svelte';
  import ActMenu, { type ActMenuItem } from './ActMenu.svelte';

  export let sources: StartSource[] = [];
  export let offers: SourceKindOffer[] = [];
  export let chatAvailable = false;
  export let chatDisabledReason = '';
  /** The replies that arrived while the chat was hidden, which the chat's act counts. */
  export let chatCount = 0;
  export let busy = false;
  /**
   * The address of the project's settings, where its landing is changed: the way the add menu
   * offers under a kind the landing refuses (`starting-work.adoc#landing-refused`).
   */
  export let projectSettingsHref = '';
  export let onAdd: (kind: string) => void = () => {};
  export let onRemove: (sourceId: string) => void = () => {};
  export let onRetry: (sourceId: string) => void = () => {};
  /**
   * Accepts a source with the operator's reason. An answer of `false` says that the act failed: the
   * form then stays with what was typed. No answer counts as done.
   */
  export let onAccept: (
    sourceId: string,
    reason: string,
  ) => Promise<boolean | void> | boolean | void = () => {};
  /**
   * Told when the reason of an acceptance goes from empty to typed and back, and that none is left
   * once its form is sent, left or gone: text the page that holds the list guards before it is left.
   */
  export let onUnsentChange: (hasText: boolean) => void = () => {};
  export let onChat: () => void = () => {};
  /** The source whose reason form stands open, bindable so a host keeps it while the list is hidden. */
  export let acceptSourceId = '';
  /** The reason typed for accepting that source, bindable for the same reason. */
  export let acceptReason = '';

  /**
   * The one "Add a source" menu: the kinds the entry offers, each disabled with its reason where
   * it does not combine with the sources already listed (`starting-work.adoc#sources`).
   */
  let addOpen = false;
  let addTrigger: HTMLButtonElement | null = null;

  /** The reason key of a kind the project's landing refuses. */
  const LANDING_REFUSED = 'start.sources.local_changes_landing';

  /**
   * @param offer a kind the entry does not offer
   * @returns its reason with the landing named in plain words, never by its id
   */
  function plainReason(offer: SourceKindOffer): string {
    const landing = offer.reason_args?.landing;
    const named =
      typeof landing === 'string'
        ? { ...offer, reason_args: { ...offer.reason_args, landing: displayUnit(landing, $t) } }
        : offer;
    return offerReason(named, $t);
  }

  $: addItems = offers.map((offer): ActMenuItem => ({
    id: offer.kind,
    label: $t('start.source.add', { kind: $t(`start.source.${offer.kind}`) }),
    disabled: !offer.available,
    disabledReason: offer.available ? undefined : plainReason(offer),
    onclick: () => onAdd(offer.kind),
  }));
  $: landingRefused = offers.some(
    (offer) => !offer.available && offer.reason_key === LANDING_REFUSED,
  );

  /**
   * The sentence of the closed chat: the served reason is a code, never a key of the catalogue, and
   * without one the start's own guard is the reason.
   */
  $: chatReason = sayChatReason($t, chatDisabledReason);

  let accepting = false;
  let unsent = false;

  // The form of a source that left the list closes with it, and its text with the form.
  $: if (acceptSourceId && !sources.some((one) => one.source_id === acceptSourceId)) {
    acceptSourceId = '';
    acceptReason = '';
  }
  $: reportUnsent(acceptReason.trim() !== '');

  onDestroy(() => reportUnsent(false));

  /**
   * @param say the catalogue as it is now: a sentence that arrives with a pack loaded later is
   *   said from then on
   * @param reason the served reason of the closed chat
   */
  function sayChatReason(say: (key: string) => string, reason: string): string {
    return say(reason ? chatDisabledReasonKey(reason) : 'start.chat.waits');
  }

  function reportUnsent(hasText: boolean): void {
    if (hasText === unsent) return;
    unsent = hasText;
    onUnsentChange(hasText);
  }

  /** Where a credential is added: the credentials of the machine's settings. */
  const credentialsHref = formatAddress({ route: 'settings', tab: 'credentials' }) ?? '';

  /**
   * @param source a source
   * @returns the icon of its line: an accepted source is settled, one that waits for the operator
   *   keeps the icon of what it waits for
   */
  function markOf(source: StartSource): string {
    if (source.state === 'failed') return 'state.error';
    if (settledSource(source)) return 'state.check';
    if (source.state === 'flagged') return 'state.alert';
    if (source.state === 'unscreened') return 'state.clock';
    return 'act.start';
  }

  function stateText(source: StartSource): string {
    if (acceptedSource(source)) {
      const reason = source.disposition_reason?.trim() ?? '';
      return $t('start.state.accepted_untrusted', { given: reason ? 'reason' : 'none', reason });
    }
    if ((source.state === 'failed' || source.state === 'unscreened') && source.failure) {
      const message = failureMessage(source.failure, $currentLocale);
      return $t(message.key, message.args);
    }
    return $t(`start.state.${source.state}`);
  }

  /**
   * @param source a source
   * @returns whether its cause is one a credential of the forge lifts: none at all, or a rate limit
   *   met without one (`starting-work.adoc#issue`)
   */
  function needsCredential(source: StartSource): boolean {
    if (acceptedSource(source)) return false;
    const failure = source.failure;
    return (
      failure?.cause === 'no_credential' || (failure?.cause === 'rate_limited' && !failure.detail)
    );
  }

  /**
   * @param source a source
   * @returns whether _Try again_ is offered: for a failure that can be tried again, and for a
   *   source not screened until the operator accepted it
   */
  function canRetry(source: StartSource): boolean {
    if (source.state === 'unscreened') return !acceptedSource(source);
    return source.state === 'failed' && source.failure?.cause !== 'no_local_changes';
  }

  /**
   * @param source a source
   * @returns whether the source still waits for the operator's acceptance
   */
  function canAccept(source: StartSource): boolean {
    return (source.state === 'flagged' || source.state === 'unscreened') && !acceptedSource(source);
  }

  /** The act that opened the form of each source, which takes the focus back when the form is left. */
  let acceptTriggers: Record<string, HTMLButtonElement | null> = {};

  function beginAccept(sourceId: string): void {
    acceptSourceId = sourceId;
    acceptReason = '';
  }

  /** Leaves the form without accepting; the focus returns to the act that opened it. */
  async function cancelAccept(): Promise<void> {
    const trigger = acceptTriggers[acceptSourceId];
    acceptSourceId = '';
    acceptReason = '';
    await tick();
    trigger?.focus();
  }

  /** Sends the acceptance; the form and its reason stay until the act succeeded. */
  async function confirmAccept(): Promise<void> {
    const sourceId = acceptSourceId;
    const reason = acceptReason.trim();
    if (!sourceId || !reason || accepting) return;
    accepting = true;
    let accepted = false;
    try {
      accepted = (await onAccept(sourceId, reason)) !== false;
    } catch {
      // The caller says the failure; the form stays, so the reason can be sent again.
    } finally {
      accepting = false;
    }
    if (accepted && acceptSourceId === sourceId) {
      acceptSourceId = '';
      acceptReason = '';
    }
  }

  /**
   * @param source a source that waits for the operator's acceptance
   * @returns the name of its act, which the form's confirm repeats
   */
  function acceptLabel(source: StartSource): string {
    return source.state === 'flagged'
      ? $t('start.issue.flagged.accept')
      : $t('start.unscreened.accept');
  }

  function changedFiles(source: StartSource): number {
    return (source.changed_files ?? []).filter((file) => file.untrusted).length;
  }

  /**
   * @param source a source
   * @returns whether the line carries the tag: for a text from outside the machine, never for the
   *   changed files of a pull request, whose own line says it
   */
  function isUntrusted(source: StartSource): boolean {
    return source.trust === 'untrusted' || Boolean(source.disposition);
  }
</script>

<section class="source-list" data-testid="source-list">
  <ul class="source-list__lines">
    {#each sources as source (source.source_id)}
      <li
        class="source-line"
        class:source-line--failed={source.state === 'failed'}
        data-testid={`source-${source.source_id}`}
      >
        <span class="source-line__mark" aria-hidden="true">
          <Icon name={markOf(source)} size={16} />
        </span>
        <div class="source-line__head">
          <span class="source-line__kind">{$t(`start.source.${source.kind}`)}</span>
          <span class="source-line__state" data-testid={`state-${source.source_id}`}>
            {stateText(source)}
          </span>
          {#if needsCredential(source)}
            <a
              class="source-line__credential"
              href={credentialsHref}
              data-testid={`credential-${source.source_id}`}
            >
              {$t('start.credential.add')}
            </a>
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
        </div>
        <span class="source-line__reference">
          {source.title ?? source.reference}
        </span>

        <span class="source-line__actions">
          {#if canRetry(source)}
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
          {#if canAccept(source)}
            <Button
              variant="secondary"
              size="sm"
              data-testid={`accept-${source.source_id}`}
              disabled={busy}
              bind:buttonElement={acceptTriggers[source.source_id]}
              on:click={() => beginAccept(source.source_id)}
            >
              {acceptLabel(source)}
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
            <!--
              Not keyed: a span has no id, two spans of one source may be equal in every member, and
              a repeated key is an error of the list. The spans are drawn once and never reordered.
            -->
            {#each source.spans ?? [] as span}
              <p class="source-line__span">
                <mark title={span.reason}>{span.text}</mark>
                <span class="source-line__span-reason">{span.reason}</span>
              </p>
            {/each}
          </div>
        {/if}

        {#if source.kind === 'pull_request' && changedFiles(source) > 0}
          <div class="source-line__files" data-testid={`pr-files-${source.source_id}`}>
            <span>{$t('start.pr.files_untrusted', { count: changedFiles(source) })}</span>
            <ul>
              {#each source.changed_files ?? [] as file (file.path)}
                <li class:untrusted={file.untrusted}><PathText path={file.path} /></li>
              {/each}
            </ul>
          </div>
        {/if}

        {#if acceptSourceId === source.source_id}
          <form
            class="source-line__accept"
            data-testid={`accept-form-${source.source_id}`}
            on:submit|preventDefault={confirmAccept}
          >
            <TextField
              label={$t('start.source.reason')}
              testid={`accept-reason-${source.source_id}`}
              bind:value={acceptReason}
              autofocus
              autocomplete="off"
            />
            <div class="source-line__accept-acts">
              <Button
                variant="ghost"
                size="sm"
                data-testid={`accept-cancel-${source.source_id}`}
                on:click={cancelAccept}
              >
                {$t('common.action.cancel')}
              </Button>
              <Button
                type="submit"
                variant="secondary"
                size="sm"
                data-testid={`accept-confirm-${source.source_id}`}
                disabled={!acceptReason.trim()}
                disabledReason={acceptReason.trim()
                  ? undefined
                  : $t('common.field.reason_required')}
                loading={accepting}
              >
                {acceptLabel(source)}
              </Button>
            </div>
          </form>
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
      align="start"
      triggerElement={addTrigger}
      onClose={() => (addOpen = false)}
    >
      {#if landingRefused && projectSettingsHref}
        <a
          class="source-list__settings"
          role="menuitem"
          tabindex="-1"
          href={projectSettingsHref}
          data-testid="source-add-settings"
        >
          {$t('start.sources.project_settings')}
        </a>
      {/if}
    </ActMenu>
  </div>

  <div class="source-list__footer">
    <Button
      variant="secondary"
      data-testid="source-chat"
      disabled={!chatAvailable || busy}
      disabledReason={chatAvailable ? undefined : chatReason}
      on:click={onChat}
    >
      {$t('start.sources.chat')}
      {#if chatCount > 0}
        <CountBadge count={chatCount} label={$t('control.chat.replies', { count: chatCount })} />
      {/if}
    </Button>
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

  /*
   * Every source line carries the shared 1px rule in --color-border under it, including the last.
   * Its parts have one place at every width: the kind, the state and the tags on the first line,
   * what the source is on the second, the acts at the right end, and what belongs to the source
   * (flagged spans, changed files, the acceptance) below, under the text.
   */
  .source-line {
    display: grid;
    grid-template-columns: 1.25rem minmax(0, 1fr) fit-content(45%);
    grid-template-areas:
      'mark head acts'
      'mark what acts';
    align-items: start;
    gap: var(--space-1) var(--space-2);
    padding-block: var(--space-2);
    border-block-end: 1px solid var(--color-border);
  }

  .source-line__mark {
    grid-area: mark;
    text-align: center;
    font-weight: 700;
  }

  .source-line__head {
    grid-area: head;
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-1) var(--space-2);
    min-inline-size: 0;
  }

  .source-line__kind {
    font-weight: 600;
  }

  .source-line__reference {
    grid-area: what;
    overflow-wrap: anywhere;
    min-inline-size: 0;
  }

  .source-line__state {
    color: var(--color-text-muted);
    overflow-wrap: anywhere;
  }

  /* A failed source is told from a stored one by its colour too, the mark and the cause alike. */
  .source-line--failed .source-line__mark {
    color: var(--color-danger);
  }

  .source-line--failed .source-line__state {
    color: var(--color-danger);
  }

  .source-line__credential {
    font-size: var(--text-sm);
  }

  .source-line__credential:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .source-line__badge {
    padding: 1px 6px;
    border-radius: var(--radius-sm);
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
    font-size: var(--text-xs);
  }

  .source-line__actions {
    grid-area: acts;
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-1);
  }

  .source-line__flagged,
  .source-line__files,
  .source-line__accept {
    grid-column: 2 / -1;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .source-line__accept-acts {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: var(--space-1);
  }

  .source-line__flagged-title {
    margin: 0;
    font-weight: 600;
  }

  .source-line__span {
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

  /* The row gives a path its whole width, so `PathText` shortens it there and nowhere earlier. */
  .source-line__files,
  .source-line__files li {
    min-inline-size: 0;
    max-inline-size: 100%;
  }

  .source-line__files li.untrusted {
    color: var(--color-text-primary);
  }

  .source-list__add,
  .source-list__footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2, 0.5rem);
  }

  /* The menu's host is the trigger alone, so the menu opens right below it. */
  .source-list__add {
    position: relative;
    align-self: flex-start;
  }

  /* The way to the setting that refuses a kind, the last line of the menu. */
  .source-list__settings {
    padding: var(--space-2) var(--space-3);
    border-radius: var(--radius-sm);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    overflow-wrap: anywhere;
  }

  .source-list__settings:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }
</style>
