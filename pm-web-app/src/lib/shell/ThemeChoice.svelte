<script lang="ts">
  import { t } from '../i18n';
  import { THEME_CHOICES, type ThemeChoice as ThemeChoiceValue } from '../theme';
  import RadioGroup from '../components/RadioGroup.svelte';
  import { themeChoiceStore, chooseTheme } from './preferences';

  /**
   * The three-way theme choice: one native radio group, applied at once.
   *
   * It stands where the browser is asked once (the first call) and in the settings' tab _This
   * browser_, and nowhere else (`README.adoc`, Themes); the storage and the document's
   * `data-theme` stay `theme.ts`'s, so a choice here is the one `app.html` applies before the next
   * paint.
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

  const options = $derived(
    THEME_CHOICES.map((choice) => ({ value: choice, label: $t(`web.frame.theme.${choice}`) })),
  );
</script>

<RadioGroup
  {legend}
  name={`${idPrefix}-theme`}
  value={$themeChoiceStore}
  {options}
  testid={`${idPrefix}-theme-choice`}
  optionTestIdPrefix={`${idPrefix}-theme`}
  onchange={(value) => chooseTheme(value as ThemeChoiceValue, { keep })}
/>
