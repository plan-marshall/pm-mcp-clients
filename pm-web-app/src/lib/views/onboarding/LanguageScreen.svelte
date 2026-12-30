<script lang="ts">
  import LanguageChoice from '../../components/LanguageChoice.svelte';
  import { currentLocale, t } from '../../i18n';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /**
   * The language of the models (`language.choose`, in the first run and in a later one; onboarding-step-1.adoc).
   *
   * The first run proposes for the terminal the language this browser shows; a later run proposes
   * what the machine has recorded, whatever this browser shows.
   */
  let { view }: ScreenProps = $props();

  const laterRun = $derived(view.laterRun);

  /**
   * The interface language the machine has recorded, in a later run. A state that serves none did
   * not deliver it: the screen says so and proposes nothing, never a language of its own.
   */
  const recorded = $derived(view.field('interface')?.trim() ?? '');

  /**
   * Records both languages as they were chosen: "the same as plan-marshall" is sent as `same`, so
   * the model language follows a later change of the terminal's.
   */
  function record(choice: { interface: string; model: string }): void {
    const target = ownActOf(view, 'set', 'record');
    if (!target) return;
    // The link of a later run declares `interface` and `model`, the names its state serves the
    // recorded languages under; the first run's declares `language_interface`, `language_model`.
    view.onLink(
      target.id,
      laterRun
        ? { interface: choice.interface, model: choice.model }
        : { language_interface: choice.interface, language_model: choice.model },
    );
  }

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));
</script>

{#if laterRun && recorded === ''}
  <LaterRunUnread {view} />
{:else}
  <div class="state-card">
    <div class="state-card__header">
      <StateHeading {view} />
    </div>
    <LanguageChoice
      current={{
        interface: laterRun ? recorded : $currentLocale,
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
{/if}
