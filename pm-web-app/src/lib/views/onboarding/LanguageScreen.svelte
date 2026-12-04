<script lang="ts">
  import Button from '../../components/Button.svelte';
  import LanguageChoice from '../../components/LanguageChoice.svelte';
  import { t } from '../../i18n';
  import type { ScreenProps } from './screens';
  import StateHeading from './StateHeading.svelte';

  /** The language choice (`language.choose`, `language.reconfigure`). */
  let { view }: ScreenProps = $props();

  /** The later run's step out, when the state offers one. */
  const backLink = $derived(view.linkBy('back'));

  /** Records both languages: the model language follows the interface one when it is "same". */
  function record(choice: { interface: string; model: string }): void {
    const target = view.linkBy('set', 'record') ?? view.links[view.links.length - 1];
    if (!target) return;
    view.onLink(target.id, {
      language_interface: choice.interface,
      language_model: choice.model === 'same' ? choice.interface : choice.model,
    });
  }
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
    onRecord={record}
  />
  {#if backLink}
    <div class="state-card__actions">
      <Button variant="secondary" loading={view.busy} on:click={() => view.onLink(backLink.id)}>
        {view.linkLabel(backLink.id)}
      </Button>
    </div>
  {/if}
</div>
