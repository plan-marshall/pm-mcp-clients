<script lang="ts">
  import type { Snippet } from 'svelte';
  import { t } from '../i18n';
  import { uniqueId } from '../utils/uniqueId';
  import Button from './Button.svelte';
  import WizardFooter from '../templates/WizardFooter.svelte';

  /**
   * ① Language: the language of the models, and the language of the terminal in one line
   * (onboarding-step-1.adoc).
   *
   * The step records two values of the machine. The web app asks for the second, the language of
   * the models, and names the first, the language of the terminal client and of the runtime's own
   * texts; _Choose another_ opens that choice in place. This browser keeps the language it was
   * asked for at its first call, so nothing here changes the page's own language.
   */
  interface LanguageChoice {
    /** The language of the terminal client and of the runtime's own texts. */
    interface: string;
    /** The language of the models, or `same` for the one of the terminal. */
    model: string;
  }

  export let languages: string[] = ['en', 'de'];
  export let current: LanguageChoice = { interface: 'en', model: 'same' };
  /**
   * The language this browser shows, where the proposal for the terminal comes from it (the first
   * run); `null` in a later run, which proposes what the machine has recorded.
   */
  export let browser: string | null = null;
  export let busy = false;
  /** Why the act cannot be sent: the state offers no link for it. The act is then disabled with this reason. */
  export let notOffered: string | undefined = undefined;

  /** The way back of a later run, at the start of the act's row. */
  export let wayBack: Snippet | undefined = undefined;
  export let onRecord: (choice: LanguageChoice) => void = () => {};

  /** What the person chose here; until then the choice is the one the state proposes. */
  let chosenInterface: string | null = null;
  let chosenModel: string | null = null;

  $: iface = chosenInterface ?? current.interface;
  $: model = chosenModel ?? current.model;
  /** Whether the choice of the terminal's language is open. */
  let choosingTerminal = false;

  const terminalLineId = uniqueId('language-terminal');
  const terminalChoiceId = uniqueId('language-terminal-choice');

  /** The language the models get: the terminal's, where the choice is "the same". */
  $: modelLanguage = model === 'same' ? iface : model;

  $: primary =
    modelLanguage === iface
      ? $t('onboard.language.choose.action_one', { language: $t(`onboard.value.${iface}`) })
      : $t('onboard.language.choose.action_split', {
          interface: $t(`onboard.value.${iface}`),
          model: $t(`onboard.value.${modelLanguage}`),
        });

  $: terminalLine = $t(
    browser !== null && iface === browser
      ? 'onboard.language.choose.terminal_same'
      : 'onboard.language.choose.terminal_own',
    { language: $t(`onboard.value.${iface}`) },
  );
</script>

<section class="choice-screen" data-testid="language-screen">
  <p class="choice-screen__note">{$t('onboard.language.choose.model_intro')}</p>

  <div
    class="choice-screen__options language-choice__options"
    role="radiogroup"
    aria-label={$t('onboard.language.choose.model_title')}
  >
    <label class="choice-screen__option">
      <input
        type="radio"
        name="model-language"
        value="same"
        checked={model === 'same'}
        onchange={() => (chosenModel = 'same')}
      />
      <span>
        {$t('onboard.language.choose.model_same', {
          language: $t(`onboard.language.name.${iface}`),
        })}
      </span>
    </label>
    {#each languages as language (language)}
      <label class="choice-screen__option">
        <input
          type="radio"
          name="model-language"
          value={language}
          checked={model === language}
          onchange={() => (chosenModel = language)}
        />
        <span>{$t(`onboard.language.name.${language}`)}</span>
      </label>
    {/each}
  </div>

  <div class="choice-screen__group">
    <p class="choice-screen__note" id={terminalLineId} data-testid="language-terminal">
      {terminalLine}
    </p>
    <div>
      <Button
        variant="ghost"
        size="sm"
        aria-expanded={choosingTerminal ? 'true' : 'false'}
        aria-controls={terminalChoiceId}
        on:click={() => (choosingTerminal = !choosingTerminal)}
        data-testid="language-terminal-other"
      >
        {$t('onboard.language.choose.terminal_other')}
      </Button>
    </div>
    <div id={terminalChoiceId}>
      {#if choosingTerminal}
        <div class="choice-screen__options" role="radiogroup" aria-labelledby={terminalLineId}>
          {#each languages as language (language)}
            <label class="choice-screen__option">
              <input
                type="radio"
                name="interface-language"
                value={language}
                checked={iface === language}
                onchange={() => (chosenInterface = language)}
              />
              <span>{$t(`onboard.language.name.${language}`)}</span>
            </label>
          {/each}
        </div>
      {/if}
    </div>
  </div>

  <p class="choice-screen__note">{$t('onboard.language.stay')}</p>

  <WizardFooter class="choice-screen__actions">
    {#snippet back()}{@render wayBack?.()}{/snippet}
    <Button
      variant="primary"
      loading={busy}
      disabled={notOffered !== undefined}
      disabledReason={notOffered}
      on:click={() => onRecord({ interface: iface, model })}
      data-testid="language-record"
    >
      {primary}
    </Button>
  </WizardFooter>
</section>

<style>
  /* One language a line, as a list of choices and not a row of words. */
  .language-choice__options {
    flex-direction: column;
    gap: var(--space-2);
  }
</style>
