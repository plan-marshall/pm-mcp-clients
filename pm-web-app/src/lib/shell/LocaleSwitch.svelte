<script lang="ts">
  import { get } from 'svelte/store';
  import { t, currentLocale, setLocale, type Locale } from '../i18n';
  import Button from '../components/Button.svelte';
  import RadioGroup from '../components/RadioGroup.svelte';

  /**
   * The interface language of this browser.
   *
   * The compact `toggle` form stands on the entry pages: it names the other language (`DE` while the
   * screen is English) and switches on one click. The `choice` form marks which language the screen
   * shows now, for the settings page, where a switch is a deliberate setting rather than a quick
   * toggle. The chosen locale stays `i18n`'s, under `pm_locale`.
   */
  interface Props {
    /** A prefix for the control's test id, so several controls on one page stay distinguishable. */
    idPrefix?: string;
    /** `toggle` (the entry pages) or `choice` (the settings page). */
    variant?: 'toggle' | 'choice';
    /** The choice form's visible legend. */
    legend?: string;
  }

  let { idPrefix = '', variant = 'toggle', legend }: Props = $props();

  const prefix = $derived(idPrefix ? `${idPrefix}-` : '');
  const languages = $derived([
    { value: 'en', label: $t('onboard.value.en') },
    { value: 'de', label: $t('onboard.value.de') },
  ]);
  const other = $derived($currentLocale === 'en' ? 'de' : 'en');

  /** The language the choice form marks; it always follows the language the screen really shows. */
  let chosen = $state<Locale>(get(currentLocale));

  $effect(() => {
    chosen = $currentLocale;
  });

  /**
   * Switches the language and puts the radio back on the language in effect, so a catalogue that
   * could not be loaded never leaves the control marking a language the page does not show.
   *
   * @param value the language the person chose
   */
  async function chooseLanguage(value: string): Promise<void> {
    await setLocale(value as Locale);
    chosen = get(currentLocale);
  }
</script>

{#if variant === 'choice'}
  <RadioGroup
    legend={legend ?? $t('web.frame.toggle_language')}
    name={`${prefix}language`}
    bind:value={chosen}
    options={languages}
    testid={`${prefix}language-choice`}
    optionTestIdPrefix={`${prefix}language`}
    onchange={(value) => void chooseLanguage(value)}
  />
{:else}
  <Button
    variant="secondary"
    size="sm"
    data-testid={`${prefix}language-toggle`}
    aria-label={`${$t('web.frame.toggle_language')}: ${other === 'de' ? 'DE' : 'EN'}`}
    data-advisory={$t('web.frame.toggle_language.title')}
    on:click={() => void setLocale(other)}
  >
    {other === 'de' ? 'DE' : 'EN'}
  </Button>
{/if}
