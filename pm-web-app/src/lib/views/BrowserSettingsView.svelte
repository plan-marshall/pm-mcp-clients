<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '../i18n';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';
  import CheckField from '../components/CheckField.svelte';
  import RadioGroup from '../components/RadioGroup.svelte';
  import SelectField from '../components/SelectField.svelte';
  import { chooseSingleKeyShortcuts, singleKeyShortcutsStore } from '../shell/preferences';
  import { ensureMachineSpeech, runtimeStore } from '../stores/runtime';
  import { ownNameOf, SPOKEN_LANGUAGES } from '../voice/languages';
  import { chosenMethod, knowsLanguage, usableMethods } from '../voice/methods';
  import {
    chooseVoiceLanguage,
    chooseVoiceMethod,
    LANGUAGE_DETECTED,
    VOICE_OFF,
    voiceLanguageStore,
    voiceMethodStore,
    type VoiceChoice,
  } from '../voice/preferences';

  /**
   * The settings that belong to this browser alone (the "This browser" tab of the one settings
   * view): the theme and the interface language. A choice applies at once — there is no form and no
   * Save button — and it is kept in this browser's storage, never sent to the machine. A later
   * setting of the browser finds its home here rather than in another view.
   *
   * The dictation offers what the machine allows and this browser can do. A method that was chosen
   * and is withdrawn shows as off; the choice is kept and never becomes another method.
   */
  $: usable = usableMethods($runtimeStore.machineSpeech);
  $: dictatesBy = chosenMethod(usable, $voiceMethodStore);
  $: methodOptions = [VOICE_OFF, ...usable.map((method) => method.method)].map((method) => ({
    value: method,
    label: $t('common.transcribe.method', { method }),
    description: $t('common.transcribe.where', { method }),
  }));
  $: languageOptions = [
    { value: LANGUAGE_DETECTED, label: $t('web.voice.language_detect') },
    ...SPOKEN_LANGUAGES.map((code) => ({ value: code, label: ownNameOf(code) })),
  ];
  $: languageHint = hintOf(dictatesBy, $voiceLanguageStore, $t);

  /** What the line under the language says about the method in use, where it says anything. */
  function hintOf(
    method: typeof dictatesBy,
    language: string,
    translate: typeof $t,
  ): string | undefined {
    if (method?.method === 'browser') return translate('web.voice.language_browser');
    return method && !knowsLanguage(method, language)
      ? translate('web.voice.english_only')
      : undefined;
  }

  onMount(() => void ensureMachineSpeech());
</script>

<div class="browser-settings" data-testid="browser-settings">
  <p class="browser-settings__hint">{$t('web.settings.browser.kept')}</p>

  <section class="browser-settings__section">
    <ThemeChoice idPrefix="browser" legend={$t('web.settings.browser.theme')} />
  </section>

  <section class="browser-settings__section">
    <LocaleSwitch
      idPrefix="browser"
      variant="choice"
      legend={$t('web.settings.browser.language')}
    />
  </section>

  <section class="browser-settings__section">
    <RadioGroup
      legend={$t('web.voice.browser_choice')}
      name="browser-voice-method"
      value={dictatesBy?.method ?? VOICE_OFF}
      options={methodOptions}
      testid="browser-voice-method"
      optionTestIdPrefix="browser-voice-method"
      onchange={(choice) => chooseVoiceMethod(choice as VoiceChoice)}
    />
    {#if dictatesBy}
      <SelectField
        label={$t('web.voice.language')}
        value={$voiceLanguageStore}
        options={languageOptions}
        hint={languageHint}
        testid="browser-voice-language"
        onchange={chooseVoiceLanguage}
      />
    {/if}
  </section>

  <section class="browser-settings__section">
    <CheckField
      id="browser-single-key-shortcuts"
      label={$t('shortcuts.setting.single_key.label')}
      description={$t('shortcuts.setting.single_key.description')}
      checked={$singleKeyShortcutsStore}
      testid="single-key-shortcuts-toggle"
      onchange={(enabled) => chooseSingleKeyShortcuts(enabled)}
    />
  </section>
</div>

<style>
  .browser-settings {
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
  }

  .browser-settings__hint {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    line-height: 1.5;
  }

  .browser-settings__section {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }
</style>
