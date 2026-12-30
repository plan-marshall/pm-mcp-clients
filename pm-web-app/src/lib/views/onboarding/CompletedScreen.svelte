<script lang="ts">
  import Button from '../../components/Button.svelte';
  import Icon from '../../components/Icon.svelte';
  import Link from '../../components/Link.svelte';
  import MascotFigure from '../../components/MascotFigure.svelte';
  import { fromStore } from 'svelte/store';
  import { t } from '../../i18n';
  import { pathForRoute } from '../../routes';
  import { navigateTo } from '../../stores/runtime';
  import WizardFooter from '../../templates/WizardFooter.svelte';
  import { listRole } from './listRole';
  import type { ScreenProps } from './screens';

  /**
   * The completed card (`onboard.completed`): every done step with its recorded summary, and the
   * mascot beside them, the clipboard held up with every box ticked
   * (onboarding-steps-4-7.adoc, Done). Below the list one sentence leads to the settings, where each
   * answer is changed later, and one says what comes next; the one act of the page adds a project.
   */
  let { view }: ScreenProps = $props();

  /** The figure's height in px (about 240, the design's size for this place). */
  const DONE_FIGURE_HEIGHT = 240;

  /** The active catalogue's translator, so the sentence follows a language switch. */
  const translator = fromStore(t);

  /** Stands where the catalogue's sentence names the settings; no text of a catalogue holds it. */
  const SETTINGS_PLACE = '\u0000';

  /**
   * The sentence about the settings, cut where it names them, so the name is a link inside the
   * sentence in the word order of each language.
   */
  const later = $derived.by(() => {
    const sentence = translator.current('web.onboard.completed.later', {
      settings: SETTINGS_PLACE,
    });
    const at = sentence.indexOf(SETTINGS_PLACE);
    return at < 0
      ? { before: sentence, after: '' }
      : { before: sentence.slice(0, at), after: sentence.slice(at + SETTINGS_PLACE.length) };
  });
</script>

<div class="state-card">
  <div class="state-card__header">
    <span class="badge-success" aria-hidden="true"><Icon name="state.check" size={16} /></span>
    <h1 class="state-card__title">{$t('onboard.completed.title')}</h1>
    <p class="state-card__summary" data-testid="completed-summary">
      {$t('onboard.completed.summary')}
    </p>
  </div>

  <div class="completed-body">
    {#if view.doneSteps.length > 0}
      <ul class="completed-list list-rows" data-testid="completed-steps" {...listRole}>
        {#each view.doneSteps as step (step)}
          <li class="completed-row list-row">
            <span class="completed-row__check" aria-hidden="true"
              ><Icon name="state.check" size={16} /></span
            >
            <span class="completed-row__name">{$t(`onboard.step.${view.stepKey(step)}`)}</span>
            <span class="completed-row__value">
              {view.summaries[String(step)] ?? $t('onboard.completed.no_summary')}
            </span>
          </li>
        {/each}
      </ul>
    {/if}
    <!-- Decorative, and without a box on a phone, where the list takes the width. -->
    <div class="completed-figure">
      <MascotFigure pose="done" height={DONE_FIGURE_HEIGHT} entrance />
    </div>
  </div>

  <p class="state-card__next" data-testid="completed-later">
    {later.before}<Link
      href={pathForRoute('settings') ?? ''}
      label={$t('web.settings.title')}
    />{later.after}
  </p>
  <p class="state-card__next" data-testid="completed-next">{$t('web.onboard.completed.next')}</p>

  <WizardFooter class="state-card__actions">
    <Button variant="primary" on:click={() => navigateTo('projects')}>
      {$t('onboard.completed.to_projects')}
    </Button>
  </WizardFooter>
</div>
