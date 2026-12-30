<script lang="ts">
  import LanguageChoice from '../../components/LanguageChoice.svelte';
  import { currentLocale, t } from '../../i18n';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The language of the models (`language.choose`, `language.reconfigure`; onboarding-step-1.adoc).
   *
   * The first run proposes for the terminal the language this browser shows; a later run proposes
   * what the machine has recorded, whatever this browser shows.
   */
  let { view }: ScreenProps = $props();

  const laterRun = $derived(view.state?.state === 'language.reconfigure');

  /**
   * Records both languages as they were chosen: "the same as plan-marshall" is sent as `same`, so
   * the model language follows a later change of the terminal's.
   */
  function record(choice: { interface: string; model: string }): void {
    const target = ownActOf(view, 'set', 'record');
    if (!target) return;
    view.onLink(target.id, {
      language_interface: choice.interface,
      language_model: choice.model,
    });
  }

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
  </div>
  <LanguageChoice
    current={{
      interface: laterRun ? (view.field('interface') ?? 'en') : $currentLocale,
      model: view.field('model') ?? 'same',
    }}
    browser={laterRun ? null : $currentLocale}
    busy={view.busy}
    notOffered={notOffered ? $t(notOffered) : undefined}
    onRecord={record}
  >
    {#snippet wayBack()}<ScreenBack {view} />{/snippet}
  </LanguageChoice>
</div>
