<script lang="ts">
  import { get } from 'svelte/store';
  import { t, currentLocale, setLocale, type Locale } from '../i18n';
  import RadioGroup from '../components/RadioGroup.svelte';

  /**
   * The language of the app in this browser: one native radio group, applied at once.
   *
   * It stands where the browser is asked once (the first call) and in the settings' tab _This
   * browser_, and nowhere else (`README.adoc`, Themes). A language is written in itself in both
   * packs, so a person who cannot read the page still finds theirs. The chosen locale stays
   * `i18n`'s, under `pm_locale`.
   */
  interface Props {
    /** A prefix for the control's name and test ids, so controls stay distinguishable. */
    idPrefix: string;
    /** The visible legend. */
    legend: string;
    /** Whether a choice is kept at once; the first call keeps it with its own Save. */
    keep?: boolean;
  }

  let { idPrefix, legend, keep = true }: Props = $props();

  const languages = $derived([
    { value: 'en', label: $t('onboard.language.name.en') },
    { value: 'de', label: $t('onboard.language.name.de') },
  ]);

  /** The language the control marks; it always follows the language the screen really shows. */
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
    await setLocale(value as Locale, { keep });
    chosen = get(currentLocale);
  }
</script>

<RadioGroup
  {legend}
  name={`${idPrefix}-language`}
  bind:value={chosen}
  options={languages}
  testid={`${idPrefix}-language-choice`}
  optionTestIdPrefix={`${idPrefix}-language`}
  onchange={(value) => void chooseLanguage(value)}
/>
