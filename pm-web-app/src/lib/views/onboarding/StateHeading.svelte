<script lang="ts">
  import { fromStore } from 'svelte/store';
  import { hasMessage, t } from '../../i18n';
  import { headingTextsOf, type OnboardingScreenContext } from './screens';

  /**
   * The heading of a screen, the catalogue's title of the current state, and the runtime's summary
   * as the sentence beneath it.
   *
   * The rule lives in `headingTextsOf` (`screens.ts`): the title key with the state's facts, the
   * screen's own key where the title cannot be filled, and the catalogue's untitled line last. The
   * summary stands under the heading and is not printed when it repeats it.
   *
   * The heading carries `tabindex="-1"` so the host can move the focus to it after a step, and so
   * the focus never falls to the page.
   */
  let {
    view,
    fallback = 'onboard.state.details',
  }: { view: OnboardingScreenContext; fallback?: string } = $props();

  /** The active catalogue's translator, so the heading follows a language switch. */
  const translator = fromStore(t);

  const texts = $derived(
    headingTextsOf(view.state, view.field('summary'), fallback, translator.current, hasMessage),
  );
</script>

<h1 class="state-card__title" tabindex="-1">{texts.title}</h1>
{#if texts.summary}
  <p class="state-card__summary">{texts.summary}</p>
{/if}
