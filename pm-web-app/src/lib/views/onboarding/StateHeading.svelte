<script lang="ts">
  import { fromStore } from 'svelte/store';
  import { hasMessage, t } from '../../i18n';
  import { headingTextsOf, type OnboardingScreenContext } from './screens';

  /**
   * The heading of a screen: the catalogue's title of the current state, the runtime's summary
   * where that title is unusable, and the catalogue's untitled line last, with the summary as the
   * sentence beneath whenever it is not the heading.
   *
   * The rule lives in `headingTextsOf` (`screens.ts`) and is the terminal's own order.
   *
   * The heading carries `tabindex="-1"` so the host can move the focus to it after a step, and so
   * the focus never falls to the page.
   */
  let { view }: { view: OnboardingScreenContext } = $props();

  /** The active catalogue's translator, so the heading follows a language switch. */
  const translator = fromStore(t);

  const texts = $derived(
    headingTextsOf(
      view.state,
      view.field('summary'),
      translator.current,
      hasMessage,
      view.laterRun,
    ),
  );
</script>

<h1 class="state-card__title" tabindex="-1">{texts.title}</h1>
{#if texts.summary}
  <p class="state-card__summary">{texts.summary}</p>
{/if}
