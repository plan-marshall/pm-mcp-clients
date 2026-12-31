<script lang="ts">
  import { onMount, onDestroy } from 'svelte';
  import { t } from '../i18n';
  import CopyCommand from '../components/CopyCommand.svelte';
  import MascotFigure, { FIGURE_HEIGHT } from '../components/MascotFigure.svelte';
  import { holdFocusOverTheView } from '../navigation/openedHeading';
  import { heldFigure } from '../stores/heldFigure';
  import { createReconnectLoop, retryRuntime } from '../stores/runtime';

  /**
   * The page of a runtime that is not reachable on this machine (entry.adoc, After Pairing).
   *
   * It says what is wrong and the one command that starts the runtime, and connects again by
   * itself on a quiet timer while it is shown. It is not the only owner of that retry: after a
   * failed start the runtime store retries on its own until an initialization succeeds, because
   * the first successful request removes this page and its timer with it. Both retry through the
   * store, so they never run two initializations side by side. The `searching` figure stands
   * beside the text, drawn from the object
   * URL the app held since its start; without it the text stands alone and says everything. Where
   * the page is too narrow to hold both, the figure is hidden, never stacked above the text.
   */

  /** The command that starts the runtime; a command is never translated. */
  const START_COMMAND = 'pm-operator';

  const loop = createReconnectLoop(undefined, () => retryRuntime());

  onMount(() => {
    loop.start();
  });

  onDestroy(() => {
    loop.stop();
  });
</script>

<div class="unreachable" data-testid="unreachable-view">
  <MascotFigure pose="searching" height={FIGURE_HEIGHT} src={$heldFigure} />
  <div class="unreachable__text">
    <h1 class="unreachable__title" use:holdFocusOverTheView>
      {$t('web.entry.unreachable.title')}
    </h1>
    <!-- The heading is read with the focus it takes. The copy act stands outside the alert, so its
         own `Copied` never makes a screen reader read the page again. -->
    <p class="unreachable__fix" role="alert">
      {$t('web.entry.unreachable.fix', { command: START_COMMAND })}
    </p>
    <CopyCommand command={START_COMMAND} />
  </div>
</div>

<style>
  /*
   * The page is the query container: it stretches across the view area, so its width is the page's
   * and never the content's, and the narrow rule below follows the page, not the viewport the rail
   * also takes from.
   */
  .unreachable {
    container: unreachable / inline-size;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-6);
    min-block-size: 60vh;
    padding: var(--space-4);
  }

  /*
   * Where the page cannot hold the figure beside text that keeps its lines readable, the figure is
   * hidden, never stacked above the text.
   */
  @container unreachable (max-width: 36rem) {
    .unreachable :global(.mascot-figure) {
      display: none;
    }
  }

  .unreachable__text {
    max-inline-size: 36rem;
  }

  .unreachable__title {
    margin: 0 0 var(--space-3);
    color: var(--color-text-primary);
    font-size: var(--text-xl);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-xl);
  }

  .unreachable__fix {
    margin: 0 0 var(--space-3);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }
</style>
