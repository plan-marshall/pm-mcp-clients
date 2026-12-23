<script lang="ts">
  import { createEventDispatcher, onMount } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import { apiClient } from '../api/client';
  import { actFailureText } from '../api/errors';
  import { isLoopbackSession } from '../utils/loopback';

  export let credentialKey: string;
  export let label: string;

  /** Emitted when the secret was stored, so the screen that opened the entry can check again. */
  const dispatch = createEventDispatcher<{ saved: { key: string } }>();

  /** The field the entry opens into, so the operator lands where they type. */
  let secretInput: HTMLInputElement | null = null;

  /**
   * Whether the field holds the focus the entry gave it on load. A text field matches
   * `:focus-visible` however it was focused, so the page's own focus would draw the ring before the
   * operator did anything; this focus is quiet until a key is pressed in the field.
   */
  let quietFocus = false;

  onMount(() => {
    if (isLoopback && secretInput) {
      quietFocus = true;
      secretInput.focus();
    }
  });

  /** The first key in the field is the operator's own keyboard: from then on the ring is drawn. */
  function lift(): void {
    quietFocus = false;
  }

  /**
   * A focus that leaves the field ends the quiet one; a window that loses the focus leaves the
   * field the document's active element, and the focus that returns with the window stays quiet.
   */
  function liftWhenLeft(): void {
    if (document.activeElement !== secretInput) quietFocus = false;
  }

  let secret = '';
  let isSaving = false;
  let notice = '';
  let error = '';

  $: isLoopback = isLoopbackSession();
  $: command = `pm-operator credentials set ${credentialKey}`;

  async function save(): Promise<void> {
    if (!secret || isSaving) return;
    isSaving = true;
    notice = '';
    error = '';
    try {
      await apiClient.setCredential(credentialKey, secret);
      secret = '';
      notice = $t('entry.credentials.stored');
      dispatch('saved', { key: credentialKey });
    } catch (err) {
      // Only the loopback refusal has a sentence of its own; every other failure reads its code's.
      const refusal = err instanceof Error ? err.message : '';
      if (refusal === 'loopback_only') {
        error = $t('entry.credentials.loopback_only', { command });
      } else {
        error = actFailureText(err, $t('entry.credentials.save'));
      }
    } finally {
      isSaving = false;
    }
  }
</script>

<section class="credential-entry" data-testid="credential-entry">
  <div class="credential-entry__header">
    <h3 class="credential-entry__title">{label}</h3>
    <span class="credential-entry__key mono">{credentialKey}</span>
  </div>

  {#if !isLoopback}
    <div
      class="credential-entry__loopback-warning"
      role="alert"
      data-testid="loopback-only-warning"
    >
      <strong>{$t('entry.credentials.loopback_only_title')}</strong>
      <p>
        {$t('entry.credentials.loopback_only', { command })}
      </p>
    </div>
  {:else}
    <form
      class="credential-entry__form"
      on:submit|preventDefault={save}
      data-testid="credential-form"
    >
      <label class="credential-entry__label" for={`credential-${credentialKey}`}>
        {$t('entry.credentials.field')}
      </label>
      <input
        id={`credential-${credentialKey}`}
        type="password"
        class="credential-entry__input"
        autocomplete="off"
        bind:this={secretInput}
        bind:value={secret}
        data-focus-quiet={quietFocus ? '' : undefined}
        on:keydown={lift}
        on:blur={liftWhenLeft}
        data-testid="credential-secret-input"
      />
      <Button type="submit" variant="primary" loading={isSaving} disabled={!secret}>
        {$t('entry.credentials.save')}
      </Button>
    </form>
  {/if}

  {#if notice}
    <p class="credential-entry__notice" data-testid="credential-notice">{notice}</p>
  {/if}
  {#if error}
    <p class="credential-entry__error" role="alert" data-testid="credential-error">{error}</p>
  {/if}
</section>

<style>
  .credential-entry {
    padding: var(--space-4);
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
  }

  .credential-entry__header {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-2);
    margin-bottom: var(--space-3);
  }

  .credential-entry__title {
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-text-primary);
    margin: 0;
  }

  .credential-entry__key {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
  }

  .credential-entry__form {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: var(--space-3);
  }

  .credential-entry__label {
    flex-basis: 100%;
    font-size: var(--text-sm);
    font-weight: 600;
    color: var(--color-text-secondary);
  }

  .credential-entry__input {
    flex: 1 1 220px;
    padding: var(--space-2) var(--space-3);
    font-size: var(--text-sm);
    border: 1px solid var(--control-border);
    border-radius: var(--radius-sm);
    background-color: var(--color-bg-app);
    color: var(--color-text-primary);
  }

  .credential-entry__input:focus {
    outline: 2px solid transparent;
  }

  .credential-entry__input:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  /* The focus the entry gives the field on load draws no ring; the first key in the field lifts
     the mark. The transparent outline stays, so forced colours still show where the focus is. */
  .credential-entry__input[data-focus-quiet]:focus-visible {
    box-shadow: none;
  }

  .credential-entry__loopback-warning {
    font-size: var(--text-sm);
    color: var(--color-attention-text);
  }

  .credential-entry__notice {
    font-size: var(--text-sm);
    color: var(--color-brand);
    margin: var(--space-3) 0 0 0;
  }

  .credential-entry__error {
    font-size: var(--text-sm);
    color: var(--color-danger);
    margin: var(--space-3) 0 0 0;
  }
</style>
