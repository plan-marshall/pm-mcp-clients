<script lang="ts">
  import LanguageChoice from '../../components/LanguageChoice.svelte';
  import { t } from '../../i18n';
  import ScreenBack from './ScreenBack.svelte';
  import { ownActOf, ownActReasonKey, type ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** The language choice (`language.choose`, `language.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** Records both languages: the model language follows the interface one when it is "same". */
  function record(choice: { interface: string; model: string }): void {
    const target = ownActOf(view, 'set', 'record');
    if (!target) return;
    view.onLink(target.id, {
      language_interface: choice.interface,
      language_model: choice.model === 'same' ? choice.interface : choice.model,
    });
  }

  /** Why the record act cannot be sent, as a catalogue key. */
  const notOffered = $derived(ownActReasonKey(view, 'set', 'record'));
</script>

<div class="state-card">
  <div class="state-card__header">
    <StateHeading {view} />
    <p class="state-card__summary">{$t('onboard.language.choose.intro')}</p>
  </div>
  <LanguageChoice
    current={{
      interface: view.field('interface') ?? 'en',
      model: view.field('model') ?? 'same',
    }}
    busy={view.busy}
    notOffered={notOffered ? $t(notOffered) : undefined}
    onRecord={record}
  >
    {#snippet wayBack()}<ScreenBack {view} />{/snippet}
  </LanguageChoice>
</div>
