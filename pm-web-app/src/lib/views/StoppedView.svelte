<script lang="ts">
  import { onMount } from 'svelte';
  import { get } from 'svelte/store';
  import { t } from '../i18n';
  import CopyCommand from '../components/CopyCommand.svelte';
  import { holdFocusOverTheView } from '../navigation/openedHeading';
  import { createReconnectLoop, retryRuntime, runtimeStore } from '../stores/runtime';

  /**
   * The page of a runtime that was stopped (shared/system.adoc, Stopped, and Starting Again).
   *
   * The frame shows it in place of whichever view was open, says how the runtime is started on the
   * machine, and connects again by itself on the quiet timer of the unreachable page. A stream
   * that is still open is kept, so no event between two attempts is lost.
   */

  onMount(() => {
    const loop = createReconnectLoop(undefined, () =>
      retryRuntime(get(runtimeStore).streamState === 'connected'),
    );
    loop.start();
    return () => loop.stop();
  });
</script>

<div class="stopped" data-testid="stopped-view">
  <h1 class="stopped__title" use:holdFocusOverTheView>
    {$t('system.stopped.title_plain')}
  </h1>
  <!-- The heading is read with the focus it takes. The copy act stands outside the alert, so its
       own `Copied` never makes a screen reader read the page again. -->
  <p class="stopped__how" role="alert">
    {$t('system.stopped.how', { command: $t('system.stopped.command') })}
  </p>
  <CopyCommand command={$t('system.stopped.command')} />
</div>

<style>
  .stopped {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--space-3);
    min-block-size: 60vh;
    padding: var(--space-4);
    text-align: center;
  }

  .stopped__title {
    margin: 0;
    color: var(--color-text-primary);
    font-size: var(--text-xl);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-xl);
  }

  .stopped__how {
    max-inline-size: 36rem;
    margin: 0;
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
  }
</style>
