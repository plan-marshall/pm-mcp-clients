<script lang="ts">
  import { onMount, onDestroy } from 'svelte';
  import { t, currentLocale } from '../i18n';
  import Button from '../components/Button.svelte';
  import { formatTime } from '../display/format';
  import { runtimeStore, createReconnectLoop, retryRuntime } from '../stores/runtime';
  import MascotFigure, { FIGURE_HEIGHT } from '../components/MascotFigure.svelte';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';
  import { heldFigure } from '../stores/heldFigure';

  /**
   * The page of a device whose network listener was turned off.
   *
   * The device stays paired, so its secret is not deleted: the page says why it cannot reach the
   * machine and connects again by itself once the listener is on (checked on a quiet timer, with
   * the button for an immediate try). The `searching` figure stands beside the text, drawn from the
   * object URL the app held since its start, never fetched from here; without it the text stands
   * alone. Where the page is too narrow to hold both, the figure is hidden, never stacked above the
   * text, and the card takes the width.
   */

  let isReconnecting = false;
  const loop = createReconnectLoop((reconnecting) => {
    isReconnecting = reconnecting;
  }, () => retryRuntime());

  onMount(() => {
    loop.start();
  });

  onDestroy(() => {
    loop.stop();
  });

  $: closedAt = $runtimeStore.listenerClosedAt ?? '';
</script>

<div class="listener-off" data-testid="listener-off-view">
  <MascotFigure pose="searching" height={FIGURE_HEIGHT} src={$heldFigure} />
  <div class="listener-off__card">
    <!-- Below 768 px the rail is hidden, so this page carries the browser's two choices. -->
    <div class="entry-preferences" data-testid="listener-off-preferences">
      <ThemeChoice idPrefix="listener-off" />
      <LocaleSwitch idPrefix="listener-off" />
    </div>

    <!--
      The alert announces the static message only: a theme change or the reconnect act's loading
      state is no event of the page's own, so neither stands in the announced subtree.
    -->
    <div class="listener-off__alert" role="alert">
      <h1 class="listener-off__title">{$t('web.entry.lan_off.title')}</h1>

      {#if closedAt}
        <p class="listener-off__reason">
          {$t('web.entry.lan_off.reason', {
            time: formatTime(closedAt, 'short', $currentLocale),
            command: 'pm-operator web lan',
          })}
        </p>
      {:else}
        <p class="listener-off__reason">{$t('web.entry.lan_off.unknown')}</p>
      {/if}

      <p class="listener-off__wait">{$t('web.entry.lan_off.wait')}</p>
    </div>

    <div class="listener-off__actions">
      <Button variant="primary" loading={isReconnecting} on:click={() => void loop.reconnect()}>
        {$t('web.offline.reconnecting')}
      </Button>
    </div>
  </div>
</div>

<style>
  /*
   * The page is the query container: it stretches across the view area, so its width is the page's
   * and never the content's, and the narrow rule below follows the page, not the viewport the rail
   * also takes from.
   */
  .listener-off {
    container: listener-off / inline-size;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-6);
    min-height: 60vh;
    padding: var(--space-4);
  }

  /*
   * Where the page cannot hold the figure beside a card that keeps its text and its button, the
   * figure is hidden, never stacked above the text.
   */
  @container listener-off (max-width: 36rem) {
    .listener-off :global(.mascot-figure) {
      display: none;
    }
  }

  .listener-off__card {
    max-width: 36rem;
    width: 100%;
    padding: var(--space-6);
    background-color: var(--color-attention-subtle);
    border: 1px solid var(--color-attention);
    border-radius: var(--radius-lg);
  }

  /* The page's own choices show on a phone, where the rail is hidden. */
  .entry-preferences {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-2);
    margin-block-end: var(--space-3);
  }

  @media (min-width: 768px) {
    .entry-preferences {
      display: none;
    }
  }

  .listener-off__title {
    font-size: var(--text-xl);
    font-weight: 700;
    color: var(--color-attention-text);
    margin-bottom: var(--space-3);
  }

  .listener-off__reason,
  .listener-off__wait {
    font-size: var(--text-sm);
    color: var(--color-text-primary);
    margin-bottom: var(--space-3);
    line-height: 1.5;
  }

  .listener-off__wait {
    color: var(--color-text-secondary);
  }

  .listener-off__actions {
    display: flex;
    justify-content: flex-end;
  }
</style>
