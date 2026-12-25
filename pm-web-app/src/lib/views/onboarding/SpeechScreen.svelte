<script lang="ts">
  import Button from '../../components/Button.svelte';
  import CheckField from '../../components/CheckField.svelte';
  import SelectField from '../../components/SelectField.svelte';
  import TextField from '../../components/TextField.svelte';
  import { t } from '../../i18n';
  import { uniqueId } from '../../utils/uniqueId';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import type { ScreenProps } from './screens';
  import { SPEECH_METHODS, speechMethodsOf, type SpeechMethodName } from './speech';
  import StateHeading from './StateHeading.svelte';

  /**
   * The methods of the speech role (`roles.speech`; onboarding-steps-4-7.adoc, The Speech Role):
   * each method with the line of where the audio goes, the model file of a local model and the
   * provider of a speech provider. Nothing is recorded until the operator sends the choice; each
   * chosen method then asks its consent.
   */
  let { view }: ScreenProps = $props();

  /** A provider the machine knows, with whether its token is stored. */
  interface SpeechProvider {
    id: string;
    name: string;
    token: boolean;
  }

  const legendId = uniqueId('speech-methods');

  /** The methods as the runtime names them: what is allowed, and what the last check found. */
  const methods = $derived(speechMethodsOf(view.state?.methods));

  const providers = $derived(view.arrayField<SpeechProvider>('providers'));

  /** What the operator changed on this screen; the state's own values stand where nothing was. */
  let chosen = $state<Partial<Record<SpeechMethodName, boolean>>>({});
  let modelDraft = $state<string | null>(null);
  let providerDraft = $state<string | null>(null);
  /** Whether the choice was sent once, so a missing value is named only after the attempt. */
  let attempted = $state(false);
  let modelInput = $state<HTMLInputElement | null>(null);

  /** @param method a method @returns whether it is chosen now */
  function isChosen(method: SpeechMethodName): boolean {
    return chosen[method] ?? methods.some((state) => state.method === method && state.allowed);
  }

  const modelPath = $derived(modelDraft ?? view.field('model_path') ?? '');
  const providerId = $derived(providerDraft ?? view.field('provider_id') ?? '');

  const chosenMethods = $derived(SPEECH_METHODS.filter((method) => isChosen(method)));

  const modelMissing = $derived(isChosen('local') && modelPath.trim().length === 0);
  const providerMissing = $derived(isChosen('provider') && providerId.length === 0);

  /** The local model as the last check left it, or `undefined` before any check. */
  const localModel = $derived(methods.find((state) => state.method === 'local' && state.allowed));

  /** The word beside the local model: what the check found, or that none ran. */
  const localStatus = $derived.by(() => {
    if (!localModel) return $t('onboard.roles.speech.not_scanned');
    if (localModel.reason === 'model_not_found') return $t('onboard.roles.speech.model_missing');
    if (localModel.reason === 'model_check_failed') return $t('onboard.roles.speech.sample_failed');
    if (!localModel.available) return $t('onboard.roles.speech.not_scanned');
    return $t('onboard.roles.speech.model_found', {
      model: localModel.model?.name ?? localModel.model?.model_path ?? '',
    });
  });

  const providerOptions = $derived(
    providers.map((provider) => ({
      value: provider.id,
      label: provider.token
        ? provider.name
        : `${provider.name} · ${$t('onboard.roles.speech.token_missing')}`,
    })),
  );

  /** @param method a method @returns the line of where its audio goes */
  function whereOf(method: SpeechMethodName): string {
    const provider = providers.find((entry) => entry.id === providerId)?.name ?? 'none';
    return $t('common.transcribe.where', { method, provider });
  }

  /** Sends the choice; a chosen method that lacks its value keeps the screen and names the field. */
  function allow(event: SubmitEvent): void {
    event.preventDefault();
    attempted = true;
    if (modelMissing) {
      modelInput?.focus();
      return;
    }
    if (providerMissing) return;
    const target = view.linkBy('allow');
    if (!target) return;
    view.onLink(target.id, {
      methods: chosenMethods,
      model_path: isChosen('local') ? modelPath.trim() : '',
      provider_id: isChosen('provider') ? providerId : '',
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
            <SelectField
              value={providerId}
              label={$t('onboard.roles.speech.provider_choose')}
              name="speech-provider"
              options={providerOptions}
              placeholder={$t('onboard.roles.speech.provider_choose')}
              error={attempted && providerMissing ? $t('web.form.required') : null}
              disabled={view.busy}
              testid="speech-provider"
              onchange={(value) => (providerDraft = value)}
            />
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
    padding-inline-start: var(--space-2);
    max-width: 36rem;
  }
</style>
