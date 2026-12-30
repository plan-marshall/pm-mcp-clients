<script lang="ts">
  import { fromStore } from 'svelte/store';
  import { hasMessage, t } from '../../i18n';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import ScreenBack from './ScreenBack.svelte';
  import { headingTextsOf, type ScreenProps } from './screens';

  /**
   * A later run whose proposal is empty: the recorded values did not arrive, so the page says so
   * and offers only the way back (`machine-settings.adoc`, A Later Run of One Aspect). It draws no
   * act on nothing, and it does not promise values that are not there: the heading stands without
   * the sentence of a later run.
   */
  let { view }: ScreenProps = $props();

  /** The active catalogue's translator, so the heading follows a language switch. */
  const translator = fromStore(t);

  const title = $derived(
    headingTextsOf(
      view.state,
      view.field('summary'),
      translator.current,
      hasMessage,
      view.laterRun,
    ).title,
  );
</script>

<div class="state-card" data-testid="later-run-unread">
  <div class="state-card__header">
    <h1 class="state-card__title" tabindex="-1">{title}</h1>
  </div>
  <p class="state-card__next" role="status">{$t('web.onboard.reconfigure.unread')}</p>
  <WizardFooter class="state-card__actions">
    {#snippet back()}<ScreenBack {view} />{/snippet}
  </WizardFooter>
</div>
