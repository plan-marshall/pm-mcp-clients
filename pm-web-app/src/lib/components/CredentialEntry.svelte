<script lang="ts">
  import { createEventDispatcher, onMount } from 'svelte';
  import { t } from '../i18n';
  import Button from './Button.svelte';
  import FormStatus from './FormStatus.svelte';
  import { apiClient } from '../api/client';
  import { actFailureText } from '../api/errors';
  import { isLoopbackSession } from '../utils/loopback';

  export let credentialKey: string;
  export let label: string;

  /** Emitted when the secret was stored, so the screen that opened the entry can check again. */
  const dispatch = createEventDispatcher<{ saved: { key: string } }>();

  /**
   * The field the entry opens into, so the operator lands where they type. The focus shows its
   * ring like every other: focus is never hidden (README.adoc, Accessibility).
   */
  let secretInput: HTMLInputElement | null = null;

  onMount(() => {
    if (isLoopback && secretInput) {
      secretInput.focus();
    }
  });

  /**
   * What is typed, held only until it is stored, refused or left: it is no value of a form to keep.
   * The entry leaves without a question, and a secret is never put back into the field.
   */
  let secret = '';
  let isSaving = false;
  let notice = '';
  let error = '';

  $: isLoopback = isLoopbackSession();
  $: command = `pm-operator credentials set ${credentialKey}`;

  // A secret belongs to the key that was on screen when it was typed: another key starts empty,
  // and says nothing of what the one before stored or was refused.
  $: forget(credentialKey);

  /**
   * Forgets what was typed and said for the key before.
   *
   * @param _key the key the entry stores under from now on
   */
  function forget(_key: string): void {
    secret = '';
    notice = '';
    error = '';
  }

  async function save(): Promise<void> {
    if (!secret || isSaving) return;
    // The key and the secret of this act: neither is read again after the wait.
    const key = credentialKey;
    const typed = secret;
    // The field is empty from here on, whatever the answer is.
    secret = '';
    isSaving = true;
    notice = '';
    error = '';
    try {
      await apiClient.setCredential(key, typed);
      if (key === credentialKey) notice = $t('entry.credentials.stored');
      dispatch('saved', { key });
    } catch (err) {
      if (key !== credentialKey) return;
      // Only the loopback refusal has a sentence of its own; every other failure reads its code's.
      const refusal = err instanceof Error ? err.message : '';
      if (refusal === 'loopback_only') {
        error = $t('entry.credentials.loopback_only', { command });
      } else {
        error = actFailureText(err, $t('entry.credentials.not_stored'));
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
        data-testid="credential-secret-input"
      />
      <Button
        type="submit"
        variant="primary"
        loading={isSaving}
        disabled={!secret}
        disabledReason={isSaving ? undefined : $t('entry.credentials.empty')}
      >
        {$t('entry.credentials.save')}
      </Button>
    </form>
  {/if}

  <!-- The result is a status: its region stands in the page before the message, so a screen
       reader hears "stored" as an update, and it takes the success colour, never the brand's. -->
  <div class="credential-entry__notice" data-testid="credential-notice">
    <FormStatus message={notice} tone="success" />
  </div>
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

  .credential-entry__loopback-warning {
    font-size: var(--text-sm);
    color: var(--color-attention-text);
  }

  .credential-entry__notice {
    margin: var(--space-3) 0 0 0;
  }

  .credential-entry__error {
    font-size: var(--text-sm);
    color: var(--color-danger);
    margin: var(--space-3) 0 0 0;
  }
</style>
