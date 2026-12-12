<script lang="ts">
  import { t } from '../i18n';
  import { THEME_CHOICES, type ThemeChoice as ThemeChoiceValue } from '../theme';
  import RadioGroup from '../components/RadioGroup.svelte';
  import { themeChoiceStore, chooseTheme } from './preferences';

  /**
   * The three-way theme choice: one native radio group, applied at once.
   *
   * The entry pages and the settings page offer the same control as the rail; the storage and the
   * document's `data-theme` stay `theme.ts`'s, so a choice here is the one `app.html` applies
   * before the next paint. The group is `RadioGroup` (components), so the raw radios are one
   * implementation and the vocabulary lint has one owner; `idPrefix` keeps two controls on one
   * page from sharing a radio group.
   */
  interface Props {
    /** A prefix for the radio group's name and test ids, so several controls stay distinct. */
    idPrefix?: string;
    /** The visible legend; the rail's compact form keeps the catalogue's own label. */
    legend?: string;
    /** Whether the legend is for the screen reader alone, where the view asks the question. */
    legendHidden?: boolean;
  }

  let { idPrefix = '', legend, legendHidden = false }: Props = $props();

  const prefix = $derived(idPrefix ? `${idPrefix}-` : '');
  const options = $derived(
    THEME_CHOICES.map((choice) => ({ value: choice, label: $t(`web.frame.theme.${choice}`) })),
  );
</script>

<RadioGroup
  legend={legend ?? $t('web.frame.theme.label')}
  name={`${prefix}theme`}
  value={$themeChoiceStore}
  {options}
  testid={`${prefix}theme-choice`}
  optionTestIdPrefix={`${prefix}theme`}
  {legendHidden}
  onchange={(value) => chooseTheme(value as ThemeChoiceValue)}
/>
