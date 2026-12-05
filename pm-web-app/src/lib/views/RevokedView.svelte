<script lang="ts">
  import { t } from '../i18n';
  import Button from '../components/Button.svelte';
  import MascotFigure, { FIGURE_HEIGHT } from '../components/MascotFigure.svelte';
  import ThemeChoice from '../shell/ThemeChoice.svelte';
  import LocaleSwitch from '../shell/LocaleSwitch.svelte';
  import { runtimeStore } from '../stores/runtime';

  /**
   * The page a revoked device lands on. The `access-ended` figure stands beside the text, quieter
   * than the pairing page's hero and never above the text; this is the only surface of that pose.
   * Where the page is too narrow to hold both, the figure is hidden and the card takes the width.
   */

  $: info = $runtimeStore.revokedInfo;
  $: reasonKey = info?.reason ?? $runtimeStore.revokedReason ?? '';
  $: by = info?.revoked_by || '';
  // The runtime ships this value display-ready (`today at 14:10`); it is shown as it arrives,
  // like the other fields the wire already formats.
  $: time = info?.revoked_at ?? '';

  /**
   * The actor labels that name the terminal: the engine's `terminal` and the `the terminal client`
   * that the mock and an older emitter send. A device label is never matched by a substring, so a
   * device called `Terminal Mac` keeps its own sentence.
   */
  const TERMINAL_ACTORS = new Set(['terminal', 'the terminal client']);

  /**
   * Resolves the reason sentence from the facts the wire sends.
   *
   * The revocation reasons the client handles are `device_revoked` and `device_expired`; the other
   * `stream.closed` reasons (the network listener, a stop) have their own pages. The actor is
   * `revoked_by` (the terminal, or the device's label) and the moment is `revoked_at`, which the
   * runtime ships display-ready. A reason the app does not know, and one whose actor is missing,
   * keeps the generic sentence instead of an invented line.
   */
  function resolveReason(
    revokedInfo: typeof info,
    fallbackKey: string,
    revokedBy: string,
    revokedTime: string,
    translate: typeof $t,
  ): string {
    const reason = revokedInfo?.reason ?? (fallbackKey || '');
    const actor = revokedInfo?.revoked_by || revokedBy || '';
    const time = revokedInfo?.revoked_at ?? revokedTime;

    if (reason === 'device_revoked') {
      if (!actor || !time) {
        return translate('web.revoked.reason.unknown');
      }
      if (TERMINAL_ACTORS.has(actor.trim().toLowerCase())) {
        return translate('web.revoked.reason.terminal', { time });
      }
      return translate('devices.revoked.reason', { reason, by: actor, time });
    }
    if (reason === 'device_expired') {
      if (!time) {
        return translate('web.revoked.reason.unknown');
      }
      return translate('devices.revoked.reason', { reason, time });
    }
    return translate('web.revoked.reason.unknown');
  }

  $: reasonText = resolveReason(info, reasonKey, by, time, $t);

  function handlePair() {
    runtimeStore.update((s) => ({
      ...s,
      isRevoked: false,
      revokedInfo: null,
      currentRoute: 'pair',
    }));
  }
</script>

<div class="revoked-view" data-testid="revoked-view">
  <MascotFigure pose="access-ended" height={FIGURE_HEIGHT} />
  <div class="revoked-card">
    <!-- Below 768 px the rail is hidden, so this page carries the browser's two choices. -->
    <div class="entry-preferences" data-testid="revoked-preferences">
      <ThemeChoice idPrefix="revoked" />
      <LocaleSwitch idPrefix="revoked" />
    </div>

    <h1 class="revoked-title">{$t('devices.revoked.title')}</h1>
    <hr class="revoked-divider" />

    <p class="revoked-reason" data-testid="revoked-reason">
      {reasonText}
    </p>

    <p class="revoked-how-back">
      {$t('devices.revoked.how_back')}
    </p>

    <div class="revoked-actions">
      <Button variant="primary" on:click={handlePair} data-testid="pair-browser-button">
        {$t('devices.revoked.pair')}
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
  .revoked-view {
    container: revoked-view / inline-size;
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-6);
    padding: var(--space-4);
    background-color: var(--color-bg-base);
  }

  /*
   * Where the page cannot hold the figure beside a card that keeps its text and its button, the
   * figure is hidden, never stacked above the text.
   */
  @container revoked-view (max-width: 36rem) {
    .revoked-view :global(.mascot-figure) {
      display: none;
    }
  }

  .revoked-card {
    width: 100%;
    max-width: 600px;
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    padding: var(--space-8);
    box-shadow: var(--shadow-md);
  }

  /* The page's own choices show on a phone, where the rail is hidden. */
  .entry-preferences {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: var(--space-2);
    margin-block-end: var(--space-4);
  }

  @media (min-width: 768px) {
    .entry-preferences {
      display: none;
    }
  }

  .revoked-title {
    font-size: var(--text-xl);
    font-weight: 600;
    color: var(--color-text-primary);
    margin: 0 0 var(--space-4) 0;
  }

  .revoked-divider {
    border: none;
    border-top: 1px solid var(--color-border);
    margin: 0 0 var(--space-4) 0;
  }

  .revoked-reason {
    font-size: var(--text-base);
    color: var(--color-text-primary);
    margin: 0 0 var(--space-4) 0;
    line-height: 1.5;
  }

  .revoked-how-back {
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    margin: 0 0 var(--space-6) 0;
    line-height: 1.5;
  }

  .revoked-actions {
    display: flex;
    justify-content: flex-end;
  }
</style>
