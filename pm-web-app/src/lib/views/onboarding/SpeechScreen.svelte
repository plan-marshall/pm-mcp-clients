<script lang="ts">
  import Button from '../../components/Button.svelte';
  import CheckField from '../../components/CheckField.svelte';
  import TextField from '../../components/TextField.svelte';
  import { t } from '../../i18n';
  import { uniqueId } from '../../utils/uniqueId';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import type { ScreenProps } from './screens';
  import {
    acceptsProviderValue,
    checkLinesOf,
    failedCheckOf,
    PROVIDER_FIELDS,
    SPEECH_METHODS,
    speechMethodsOf,
    type ProviderField,
    type SpeechMethodName,
  } from './speech';
  import StateHeading from './StateHeading.svelte';

  /**
   * The methods of the speech role (`roles.speech`; onboarding-steps-4-7.adoc, The Speech Role):
   * each method with the line of where the audio goes, the model file of a local model, and the id,
   * address, model and credential key of a speech provider, whose token is stored with the
   * credentials and not asked here. Nothing is recorded until the operator sends the choice; each
   * chosen method then asks its consent. A check of the local model that did not pass returns here
   * with its reason.
   */
  let { view }: ScreenProps = $props();

  const legendId = uniqueId('speech-methods');

  /** The methods as the runtime names them: what is allowed, and what the last check found. */
  const methods = $derived(speechMethodsOf(view.state?.methods));

  /** The check that returned to this choice, where one did not pass. */
  const failedCheck = $derived(failedCheckOf(view.state?.check));

  /** What the operator changed on this screen; the state's own values stand where nothing was. */
  let chosen = $state<Partial<Record<SpeechMethodName, boolean>>>({});
  let modelDraft = $state<string | null>(null);
  let providerDraft = $state<Partial<Record<ProviderField, string>>>({});
  /** Whether the choice was sent once, so a missing value is named only after the attempt. */
  let attempted = $state(false);
  let modelInput = $state<HTMLInputElement | null>(null);
  const providerInputs = $state<Record<ProviderField, HTMLInputElement | null>>({
    provider_id: null,
    base_url: null,
    model_id: null,
    credential_key: null,
  });

  /** @param method a method @returns whether it is chosen now */
  function isChosen(method: SpeechMethodName): boolean {
    // A check that did not pass was asked for the local model: its file stands ready for the next try.
    const tried = method === 'local' && failedCheck !== undefined;
    return chosen[method] ?? (tried || methods.some((m) => m.method === method && m.allowed));
  }

  const modelPath = $derived(
    modelDraft ?? (failedCheck?.modelPath || view.field('model_path')) ?? '',
  );

  /** @param field a member of the provider @returns what is typed for it, else what is recorded */
  function providerValue(field: ProviderField): string {
    return providerDraft[field] ?? view.field(field) ?? '';
  }

  /** @param field a member of the provider @returns why its value cannot be sent, or `null` */
  function providerError(field: ProviderField): string | null {
    const value = providerValue(field).trim();
    if (value.length === 0) return $t('web.form.required');
    return acceptsProviderValue(field, value)
      ? null
      : $t('onboard.roles.speech.provider_invalid', { field });
  }

  const chosenMethods = $derived(SPEECH_METHODS.filter((method) => isChosen(method)));

  const modelMissing = $derived(isChosen('local') && modelPath.trim().length === 0);
  /** The first member of a chosen provider that cannot be sent as it stands. */
  const providerWrong = $derived(
    isChosen('provider') ? PROVIDER_FIELDS.find((field) => providerError(field) !== null) : undefined,
  );

  /**
   * The word beside the local model: why the check that returned here did not pass, else what is
   * recorded of the model in use, else that none was looked for.
   */
  const localStatus = $derived.by(() => {
    if (failedCheck) return `✗ ${$t(failedCheck.key)}`;
    const line = checkLinesOf(methods).find((entry) => entry.method === 'local');
    return $t(line?.key ?? 'onboard.roles.speech.not_scanned', line?.params);
  });

  /** @param method a method @returns the line of where its audio goes */
  function whereOf(method: SpeechMethodName): string {
    return $t('common.transcribe.where', { method, provider: 'none' });
  }

  /** Sends the choice; a chosen method that lacks its value keeps the screen and names the field. */
  function allow(event: SubmitEvent): void {
    event.preventDefault();
    attempted = true;
    if (modelMissing) {
      modelInput?.focus();
      return;
    }
    if (providerWrong) {
      providerInputs[providerWrong]?.focus();
      return;
    }
    const target = view.linkBy('allow');
    if (!target) return;
    view.onLink(target.id, {
      methods: chosenMethods,
      model_path: isChosen('local') ? modelPath.trim() : '',
      ...Object.fromEntries(
        PROVIDER_FIELDS.map((field) => [
          field,
          isChosen('provider') ? providerValue(field).trim() : '',
        ]),
      ),
    });
  }

  const backLink = $derived(view.linkBy('back'));
</script>

<form class="state-card" novalidate onsubmit={allow} data-testid="speech-screen">
  <div class="state-card__header">
    <StateHeading {view} />
    <p class="state-card__summary">{$t('onboard.roles.speech.text')}</p>
  </div>

  <fieldset class="speech-methods">
    <legend class="speech-methods__legend" id={legendId}>
      {$t('onboard.roles.speech.choose_title')}
    </legend>
    {#each SPEECH_METHODS as method (method)}
      <div class="speech-method" data-testid={`speech-method-${method}`}>
        <CheckField
          checked={isChosen(method)}
          label={$t('common.transcribe.method', { method })}
          description={whereOf(method)}
          name={`speech-method-${method}`}
          testid={`speech-method-${method}-check`}
          disabled={view.busy}
          onchange={(checked) => (chosen[method] = checked)}
        />
        {#if method === 'local'}
          <p class="speech-method__status" data-testid="speech-local-status">{localStatus}</p>
          {#if isChosen('local')}
            <div class="speech-method__field">
              <TextField
                value={modelPath}
                label={$t('onboard.roles.speech.model_file')}
                name="speech-model-file"
                mono
                spellcheck="false"
                autocapitalize="none"
                autocomplete="off"
                error={attempted && modelMissing ? $t('web.form.required') : null}
                disabled={view.busy}
                testid="speech-model-file"
                bind:element={modelInput}
                oninput={(event) => (modelDraft = event.currentTarget.value)}
              />
            </div>
          {/if}
        {:else if method === 'provider' && isChosen('provider')}
          <div class="speech-method__field">
            {#each PROVIDER_FIELDS as field (field)}
              <TextField
                value={providerValue(field)}
                label={$t(`onboard.roles.speech.${field}`)}
                name={`speech-${field}`}
                mono
                spellcheck="false"
                autocapitalize="none"
                autocomplete="off"
                error={attempted ? providerError(field) : null}
                disabled={view.busy}
                testid={`speech-${field}`}
                bind:element={providerInputs[field]}
                oninput={(event) => (providerDraft[field] = event.currentTarget.value)}
              />
            {/each}
            <p class="speech-method__status">{$t('onboard.roles.speech.credential_hint')}</p>
          </div>
        {/if}
      </div>
    {/each}
  </fieldset>

  <WizardFooter class="state-card__actions">
    {#snippet back()}
      {#if backLink}
        <Button
          variant="secondary"
          loading={view.busy}
          onclick={() => view.onLink(backLink.id)}
          data-testid="speech-back"
        >
          {view.linkLabel(backLink.id)}
        </Button>
      {/if}
    {/snippet}
    <Button variant="primary" type="submit" loading={view.busy} data-testid="speech-allow">
      {$t('onboard.roles.speech.action', { count: chosenMethods.length })}
    </Button>
  </WizardFooter>
</form>

<style>
  .speech-methods {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-width: 0;
    margin: 0;
    padding: 0;
    border: 0;
  }

  .speech-methods__legend {
    margin-bottom: var(--space-2);
    padding: 0;
    font-size: var(--text-base);
    font-weight: 600;
    color: var(--color-text-primary);
  }

  .speech-method {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .speech-method__status {
    margin: 0;
    padding-inline-start: var(--space-2);
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
  }

  .speech-method__field {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding-inline-start: var(--space-2);
    max-width: 36rem;
  }
</style>
