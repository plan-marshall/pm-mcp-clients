<script lang="ts">
  import LanguageChoice from '../../components/LanguageChoice.svelte';
  import { currentLocale, t } from '../../i18n';
  import LaterRunUnread from './LaterRunUnread.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type OfferedLink, type ScreenProps } from './screens';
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
    // The names the served link declares are sent: a step opened from the automatic run's result
    // stands in a later run's state on a machine that is not set up, and a page that was loaded
    // again there knows it from nothing else. A link that declares none is read by the run.
    const declared = declaredFieldsOf(target);
    const later = declared.length > 0 ? declared.includes('interface') : laterRun;
    view.onLink(
      target.id,
      later
        ? { interface: choice.interface, model: choice.model }
        : { language_interface: choice.interface, language_model: choice.model },
    );
  }

  /**
   * @param link the link that records the languages
   * @returns the names of the values the state declares for it (`operator.links[].params`), none
   *   where it declares none
   */
  function declaredFieldsOf(link: OfferedLink): string[] {
    const served = (view.state as { operator?: { links?: unknown } } | null)?.operator?.links;
    if (!Array.isArray(served)) return [];
    const entry = (served as Array<{ id?: unknown; params?: unknown }>).find(
      (candidate) => candidate?.id === link.id,
    );
    const params = entry?.params;
    return typeof params === 'object' && params !== null ? Object.keys(params) : [];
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
