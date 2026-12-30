<script lang="ts">
  import { onMount } from 'svelte';
  import { t, currentLocale, keepLocale, LOCALES, wishedLanguage } from '../i18n';
  import { apiClient } from '../api/client';
  import { settleFirstCall } from '../firstCall';
  import Button from '../components/Button.svelte';
  import BrandMark from '../components/BrandMark.svelte';
  import Icon from '../components/Icon.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import { chooseTheme, currentThemeChoice } from '../shell/preferences';
  import { focusOpenedHeading } from '../navigation/openedHeading';
  import { openAddress, runtimeStore } from '../stores/runtime';
  import type { SettingsTab } from '../routes';

  /**
   * The first call of a browser (`entry.adoc`, The First Call): its theme and its language, asked
   * once on the page it was paired on, before the app opens. A browser that lost one of the two is
   * asked for that one alone.
   *
   * A choice applies at once, so the page itself shows it, and is kept only with an act of this
   * page: a browser that leaves in another way keeps neither value and is asked again.
   */

  /** The language the models of a set-up machine write, once it is read. */
  let modelLanguage = $state<string | null>(null);

  const asked = $derived($runtimeStore.firstCall ?? { theme: false, language: false });
  const asksBoth = $derived(asked.theme && asked.language);
  const isSetUp = $derived($runtimeStore.isOnboarded);
  const places = $derived({
    settings: $t('web.settings.title'),
    tab: $t('web.settings.tab.browser'),
  });
  /** Why the page starts in English, while it does and no wished language has a pack. */
  const noPack = $derived.by(() => {
    const wished = wishedLanguage();
    if (!asked.language || wished === null || $currentLocale !== 'en') return null;
    const names = new Intl.DisplayNames([$currentLocale], { type: 'language' });
    const packs = LOCALES.map((locale) => names.of(locale) ?? locale);
    return $t('web.first.page.no_pack', {
      language: names.of(wished) ?? wished,
      packs: new Intl.ListFormat($currentLocale, { type: 'conjunction' }).format(packs),
    });
  });

  onMount(() => {
    void focusOpenedHeading();
    if (isSetUp) void readModelLanguage();
  });

  /** Reads the language of the models; the line about it is left out where it cannot be read. */
  async function readModelLanguage(): Promise<void> {
    try {
      const settings = await apiClient.getMachineSettings();
      const model = settings.language_model;
      modelLanguage = (model === 'same' ? settings.language_interface : model) ?? null;
    } catch {
      modelLanguage = null;
    }
  }

  /** Keeps what the page asked for; the browser is not asked again. */
  function keepChoices(): void {
    if (asked.theme) chooseTheme(currentThemeChoice());
    if (asked.language) keepLocale();
    settleFirstCall();
    runtimeStore.update((s) => ({ ...s, firstCall: null }));
  }

  /** Keeps the choices and opens the app where it was going. */
  function save(): void {
    keepChoices();
    void focusOpenedHeading();
  }

  /** @param tab the tab of the settings a link opens, once the choices are kept */
  function openSettings(tab: SettingsTab): void {
    keepChoices();
    // One address, tab included: a held-back change writes no tab onto the page that stays.
    openAddress({ route: 'settings', tab });
  }
</script>

<div class="first-call" data-testid="first-call-view">
  <div class="first-call__brand">
    <BrandMark size={28} />
    <span class="first-call__wordmark">{$t('web.frame.brand')}</span>
  </div>

  <div class="first-call__paired">
    <p class="first-call__paired-line" role="status">
      <Icon name="state.check" size={16} />
      {$t('web.pair.done.paired_as', { label: $runtimeStore.deviceLabel })}
    </p>
    {#if isSetUp}
      <Button variant="ghost" size="sm" on:click={() => openSettings('access')}>
        {$t('web.pair.done.rename')}
      </Button>
    {/if}
  </div>

  <h1 class="first-call__title">{$t('web.first.page.title')}</h1>
  <p class="first-call__intro">
    {$t(asksBoth ? 'web.first.page.intro' : 'web.first.page.intro_one', places)}
  </p>

  {#if asked.theme}
    <ThemeChoice idPrefix="first" legend={$t('web.settings.browser.theme')} keep={false} />
  {/if}
  {#if asked.language}
    <div>
      <LocaleSwitch idPrefix="first" legend={$t('web.settings.browser.language')} keep={false} />
      {#if noPack}<p class="first-call__note">{noPack}</p>{/if}
    </div>
  {/if}

  {#if modelLanguage}
    <div class="first-call__models">
      <p class="first-call__note">
        {$t('web.first.page.models', { language: $t(`onboard.value.${modelLanguage}`) })}
      </p>
      <Button variant="ghost" size="sm" on:click={() => openSettings('setup')}>
        {$t('web.first.page.models_link')}
      </Button>
    </div>
  {/if}

  <div class="first-call__acts">
    <Button variant="primary" on:click={save}>{$t('common.action.save')}</Button>
  </div>
</div>

<style>
  .first-call {
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    gap: var(--space-5);
    inline-size: min(100%, 38rem);
    margin: var(--space-10) auto;
    padding: var(--space-6);
  }

  .first-call__brand,
  .first-call__paired,
  .first-call__paired-line,
  .first-call__models {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .first-call__wordmark {
    font-size: var(--text-2xl);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-2xl);
  }

  .first-call__paired-line {
    margin: 0;
    color: var(--color-success);
  }

  .first-call__title {
    margin: 0;
    font-size: var(--text-2xl);
    line-height: var(--line-height-2xl);
  }

  .first-call__intro,
  .first-call__note {
    margin: 0;
    color: var(--color-text-secondary);
  }

  .first-call__acts {
    display: flex;
    justify-content: flex-end;
  }

  /* A phone gives the page its whole width and the act the whole row, under the thumb. */
  @media (max-width: 767px) {
    .first-call {
      margin-block: 0;
      padding: var(--space-4);
    }

    .first-call__acts :global(.btn) {
      inline-size: 100%;
    }
  }
</style>
