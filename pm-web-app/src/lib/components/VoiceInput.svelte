<script lang="ts" module>
  /** What a field that can be dictated into says about itself. */
  export interface VoiceField {
    /** The project of the field; a field without one leaves it out. */
    project?: string;
    /**
     * What the field is about, where one field serves several things in turn: a dictation ends when
     * it changes, so a text never lands in the field of another thing.
     */
    subject?: string;
  }
</script>

<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { fromStore, get } from 'svelte/store';
  import type { SpeechMethodState } from '../api/client';
  import { errorCodeOf } from '../api/errors';
  import { displayError } from '../display';
  import { currentLocale, hasMessage, t } from '../i18n';
  import { ensureProjectMethods, projectMethodsStore } from '../stores/projectSpeech';
  import { ensureMachineSpeech, runtimeStore } from '../stores/runtime';
  import { createDictation } from '../voice/dictation';
  import { insertText } from '../voice/insertText';
  import { allowedByProject, chosenMethod, knowsLanguage, usableMethods } from '../voice/methods';
  import { voiceLanguageStore, voiceMethodStore } from '../voice/preferences';
  import Button from './Button.svelte';
  import IconButton from './IconButton.svelte';
  import Spinner from './Spinner.svelte';
  import { registerShortcut } from './shortcuts';
  import { uniqueId } from '../utils/uniqueId';

  /**
   * The app's microphone at one text area (chat.adoc, The App's Microphone; PM-WF-24).
   *
   * It draws the microphone's button and, from the press on, a row of its own with the level, the
   * time and the acts; the frame lays both out, so this component has no box. It is there only
   * where a method is allowed, available and chosen for this browser, and off with its reason where
   * the project of the field leaves that method out. The text goes into the field
   * as if it was typed and is never sent.
   *
   * The level and the time change many times a second and are outside the status region; the region
   * says only what the operator must know.
   */
  interface Props extends VoiceField {
    /** The text area the text goes into. */
    target: HTMLTextAreaElement | undefined;
    /** Whether the field takes no text now. */
    disabled?: boolean;
    /** A text that came while the field takes none; bindable so a host keeps it across a form's close. */
    waiting?: string;
  }

  let { target, disabled = false, project, subject, waiting = $bindable('') }: Props = $props();

  const role = fromStore(runtimeStore);
  const onMachine = $derived(usableMethods(role.current.machineSpeech));
  const allowed = $derived(project ? $projectMethodsStore.get(project) : 'machine');
  const usable = $derived(allowedByProject(onMachine, allowed));
  const method = $derived(chosenMethod(usable, $voiceMethodStore));

  /** Why the project of the field leaves the microphone off, where this browser could dictate. */
  const offReason = $derived.by(() => {
    if (method || allowed === undefined || !chosenMethod(onMachine, $voiceMethodStore)) return '';
    if (allowed === 'unread') return $t('web.voice.project_unread');
    return $t(usable.length === 0 ? 'web.voice.project_none' : 'web.voice.project_method');
  });

  const dictation = createDictation({
    project: () => project,
    language: () => get(voiceLanguageStore),
    appLanguage: () => get(currentLocale),
    insert: (text) => {
      if (disabled) waiting = text;
      else if (target) insertText(target, text);
    },
  });
  const progress = fromStore(dictation.state);
  const now = $derived(progress.current);

  const open = $derived(now.phase === 'opening' || now.phase === 'recording');
  /** The method that failed, while it can still be used. */
  const again = $derived(
    now.phase === 'failed'
      ? usable.find((one) => one.method === now.method && knowsLanguage(one, $voiceLanguageStore))
      : undefined,
  );
  /** The local model, where it may take over from a provider that failed. */
  const local = $derived(
    now.phase === 'failed' && now.method === 'provider'
      ? usable.find((one) => one.method === 'local' && knowsLanguage(one, $voiceLanguageStore))
      : undefined,
  );

  let stopButton: HTMLButtonElement | null = $state(null);
  let row: HTMLElement | undefined = $state();

  const message = $derived.by(() => {
    if (now.phase === 'failed') return $t('web.voice.failed', { reason: reasonOf(now.error) });
    if (now.phase === 'recording' && now.silent) return $t('web.voice.no_audio');
    return now.phase === 'idle' && now.notice ? $t(`web.voice.${now.notice}`) : '';
  });

  /**
   * @param error why a recording did not become text
   * @returns the reason in the operator's language: the one the method gave, else the error's cause
   */
  function reasonOf(error: unknown): string {
    const reason = (error as { body?: { reason?: unknown } } | null)?.body?.reason;
    if (typeof reason === 'string' && hasMessage(reason)) return $t(reason);
    return displayError(errorCodeOf(error), $t).cause;
  }

  /** @param ms a time in milliseconds @returns it in minutes and seconds, `0:07` */
  function clock(ms: number): string {
    const seconds = Math.floor(ms / 1000);
    return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
  }

  /** Begins to record; the focus goes to the act that ends it, as the pressed button leaves. */
  async function start(chosen: SpeechMethodState): Promise<void> {
    const started = dictation.start(chosen);
    await tick();
    if (stopButton) stopButton.focus();
    else keepAtField();
    await started;
  }

  /**
   * Gives the field a focus that a button took with it: the page or the dialog around the field holds
   * it then. An operator who is at another control stays there.
   */
  function keepAtField(): void {
    if (target && document.activeElement?.contains(target)) target.focus();
  }

  /** Runs an act whose button leaves with it and keeps the operator at the field. */
  function leave(act: () => void): void {
    act();
    target?.focus();
  }

  onMount(() => void ensureMachineSpeech());

  $effect(() => {
    if (project) void ensureProjectMethods(project);
  });

  // A dictation belongs to what the field is about and ends with it, also when the field leaves.
  // It is compared by its value: the page passes it anew whenever it draws again.
  const about = $derived(subject);
  let wordsSubject = about;
  $effect(() => {
    if (about !== wordsSubject) {
      wordsSubject = about;
      // A text kept for another thing must not land in the field of this one.
      waiting = '';
    }
  });
  $effect(() => {
    void about;
    return () => {
      dictation.cancel();
      // The words heard while the form closes belong to the host, which keeps them for the next
      // opening of the form and adds them once the field takes text again.
    };
  });

  $effect(() => {
    if (disabled || waiting === '' || !target) return;
    insertText(target, waiting);
    waiting = '';
  });

  // A dictation can end by itself, and its buttons then leave with the focus: it goes to the field,
  // unless the operator is elsewhere.
  $effect.pre(() => {
    void [now.phase, again, local];
    if (row?.contains(document.activeElement)) void tick().then(keepAtField);
  });

  // A method another device withdrew ends the dictation it runs.
  $effect(() => dictation.allow(usable));

  // `Escape` cancels the recording and nothing else: the binding wins over the one of a dialog around
  // the field, and the event does not reach a panel that closes on it. A dialog opened over the
  // recording since, such as the command palette, takes `Escape` first (`modal: false`).
  $effect(() => {
    if (!open) return;
    return registerShortcut({
      id: uniqueId('voice.escape'),
      scope: 'dialog',
      modal: false,
      keys: 'Escape',
      labelKey: 'common.action.cancel',
      handler: (event) => {
        event.stopPropagation();
        leave(dictation.cancel);
      },
    });
  });
</script>

<svelte:window onkeydowncapture={dictation.dismiss} onpointerdowncapture={dictation.dismiss} />

{#if (method || offReason) && now.phase === 'idle'}
  <IconButton
    icon="act.dictate"
    label={$t('web.voice.start')}
    disabled={disabled || offReason !== ''}
    disabledReason={offReason}
    data-testid="voice-start"
    on:click={() => method && void start(method)}
  />
{/if}

{#if method || now.phase !== 'idle' || message}
  <div
    bind:this={row}
    class="voice"
    class:voice--quiet={now.phase === 'idle' && !message}
    data-testid="voice"
  >
    {#if now.phase === 'recording' && !now.silent && now.level !== null}
      <span class="voice__meter" aria-hidden="true" data-testid="voice-level">
        <span class="voice__level" style:--voice-level={now.level}></span>
      </span>
    {/if}
    {#if now.phase === 'recording'}
      <span class="voice__time" data-testid="voice-time">
        {$t('web.voice.recording', { elapsed: clock(now.elapsedMs) })}
      </span>
    {/if}
    {#if now.phase === 'transcribing'}
      <Spinner size="1rem" label={$t('web.voice.transcribing')} />
    {/if}
    <span class="voice__message" role="status" data-testid="voice-message">{message}</span>
    {#if open}
      <Button
        size="sm"
        bind:buttonElement={stopButton}
        data-testid="voice-stop"
        onclick={() => leave(dictation.stop)}
      >
        {$t('web.voice.stop')}
      </Button>
      <Button
        size="sm"
        variant="ghost"
        data-testid="voice-cancel"
        onclick={() => leave(dictation.cancel)}
      >
        {$t('common.action.cancel')}
      </Button>
    {:else if now.phase === 'failed'}
      {#if again}
        <Button
          size="sm"
          data-testid="voice-retry"
          onclick={() => leave(() => dictation.retry(again))}
        >
          {$t('common.action.retry')}
        </Button>
      {/if}
      {#if local}
        <Button
          size="sm"
          data-testid="voice-retry-local"
          onclick={() => leave(() => dictation.retry(local))}
        >
          {$t('web.voice.retry_local')}
        </Button>
      {/if}
      <Button
        size="sm"
        variant="ghost"
        data-testid="voice-discard"
        onclick={() => leave(dictation.cancel)}
      >
        {$t('web.voice.discard')}
      </Button>
    {/if}
  </div>
{/if}

<style>
  /* The row under the field: the frame wraps, and the row takes a line of its own after its acts. */
  .voice {
    display: flex;
    flex: 1 0 100%;
    flex-wrap: wrap;
    order: 1;
    align-items: center;
    gap: var(--space-2);
    min-inline-size: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }

  /* The status region stays in the page while it is empty, so a first message is announced. */
  .voice--quiet {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
  }

  .voice__meter {
    inline-size: var(--space-8);
    block-size: var(--space-1);
    border-radius: var(--radius-full);
    background-color: var(--color-bg-subtle);
    overflow: hidden;
  }

  .voice__level {
    display: block;
    block-size: 100%;
    background-color: var(--color-text-secondary);
    transform: scaleX(var(--voice-level, 0));
    transform-origin: left;
  }

  .voice__time {
    font-variant-numeric: tabular-nums;
  }
</style>
