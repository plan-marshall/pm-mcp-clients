<script lang="ts">
  import '../styles/tokens.css';
  import '../styles/base.css';
  import { onMount, onDestroy, tick } from 'svelte';
  import { t, initI18n, messagesStore } from '../lib/i18n';
  import { actFailureReason, isClientError } from '../lib/api/errors';
  import {
    runtimeStore,
    initRuntime,
    adoptRouteFromLocation,
    advanceLifecycleEpoch,
    addressOfState,
    lifecycleEpochOf,
    lifecycleFieldsOf,
    openAddress,
    retryEventStream,
    stopRuntimeRecovery,
  } from '../lib/stores/runtime';
  import { passesBrowserStep, passesLeaveGuards } from '../lib/forms';
  import { apiClient } from '../lib/api/client';
  import { attentionStore } from '../lib/stores/attention';
  import { ROUTE_TITLES, parseAddress, replaceLegacyAddress, type AppRoute } from '../lib/routes';
  import { writeAddress } from '../lib/navigation/history';
  import { focusOpenedHeading } from '../lib/navigation/openedHeading';
  import { applyTheme, watchSystemTheme } from '../lib/theme';
  import { runtimeCovers } from '../lib/shell/frame';
  import { currentThemeChoice } from '../lib/shell/preferences';
  import { installAdvisoryTitles } from '../lib/utils/advisoryTitle';
  import { applyFavicon, faviconSubjectOf } from '../lib/favicon';
  import Spinner from '../lib/components/Spinner.svelte';
  import PairingView from '../lib/views/PairingView.svelte';
  import OnboardingView from '../lib/views/OnboardingView.svelte';
  import ListenerOffView from '../lib/views/ListenerOffView.svelte';
  import FirstCallView from '../lib/views/FirstCallView.svelte';
  import StoppedView from '../lib/views/StoppedView.svelte';
  import UnreachableView from '../lib/views/UnreachableView.svelte';
  import { holdFigure } from '../lib/stores/heldFigure';
  import GitSourceIntakeModal from '../lib/components/GitSourceIntakeModal.svelte';
  import AppShell from '../lib/shell/AppShell.svelte';
  import ActionBar from '../lib/components/ActionBar.svelte';
  import ConfirmDialog from '../lib/components/ConfirmDialog.svelte';
  import Toast from '../lib/components/Toast.svelte';
  import ErrorState from '../lib/components/ErrorState.svelte';
  import Icon from '../lib/components/Icon.svelte';
  import { RUNTIME_ACTS } from '../lib/actions/byState';
  import { gitSourceModalStore, closeGitSource } from '../lib/stores/gitSource';

  /** What the drain still runs, the count and the line read from the same list. */
  let drainItems = $derived($runtimeStore.drainInfo?.items ?? []);
  /** The line names at most three, the rest is counted beside them (<<draining>>). */
  let drainNames = $derived(drainItems.slice(0, 3).join(', '));
  let drainMore = $derived(Math.max(0, drainItems.length - 3));
  /** How many are left, `undefined` until the status that names them is read. */
  let drainCount = $derived(drainItems.length || $runtimeStore.drainInfo?.count);
  /** Who asked for the drain, `undefined` until an event says it. */
  let drainAskedBy = $derived($runtimeStore.drainInfo?.askedBy);
  /**
   * The acts of the draining line. _Keep it running_ withdraws a stop the operator asked for in a
   * client; a drain of a signal or of the service manager cannot be withdrawn, so the act that
   * could only be refused is not offered (`system.adoc#draining`).
   */
  let drainActs = $derived(
    RUNTIME_ACTS.draining
      .filter(
        (act) =>
          act.id !== 'withdraw_stop' ||
          (drainAskedBy !== 'signal' &&
            drainAskedBy !== 'service_manager' &&
            $runtimeStore.drainInfo?.canWithdraw !== false),
      )
      .map((act) => ({
        id: act.id,
        label: $t(act.labelKey),
        advisory: act.advisoryKey ? $t(act.advisoryKey) : undefined,
        role: act.role,
      })),
  );

  /** Whether a drain act runs; both acts refuse a second click while it does. */
  let drainingBusy = $state(false);
  /** Whether the runtime drains: what the two values below belong to. */
  let isDraining = $derived($runtimeStore.isDraining);
  /**
   * The refusal of the last drain act, in the banner. It belonged to that drain alone: a drain that
   * ends or begins starts without one.
   */
  let drainingFailure = $derived.by(() => {
    void isDraining;
    return '';
  });
  /**
   * Whether "Stop now" asks for its own short confirmation. A drain that ends leaves nothing to
   * confirm, so the value starts again with every change of the drain.
   */
  let stopNowConfirm = $derived.by(() => {
    void isDraining;
    return false;
  });

  /** Takes the note of a finished pairing off the screen. */
  function endPairedNote(): void {
    runtimeStore.update((state) => ({ ...state, pairedNote: false }));
  }

  /** Opens the list of the paired devices, where this browser gets its name. */
  function renameThisBrowser(): void {
    // One address, tab included, and nothing before the form that holds unsaved changes answered:
    // on Stay the page, its address and the note are as they were.
    if (!passesLeaveGuards(renameThisBrowser)) return;
    endPairedNote();
    openAddress({ route: 'settings', tab: 'access' });
  }

  /** @param err the refusal a drain act reported @returns the sentence the operator reads */
  function refusalOf(err: unknown): string {
    return actFailureReason(err, $t('system.action.failed'));
  }

  /**
   * @param err the failure a drain act reported
   * @returns whether the act's outcome is unknown: the request neither confirmed nor refused it,
   *   because it gave up on its deadline or never reached the runtime
   */
  function outcomeUnknown(err: unknown): boolean {
    if (isClientError(err)) {
      return err.code === 'timeout' || err.code === 'network_offline';
    }
    const name = (err as Error)?.name;
    const message = (err as Error)?.message;
    return name === 'TimeoutError' || name === 'AbortError' || message === 'network_offline';
  }

  /** How long the read after an unknown outcome may wait for the runtime. */
  const STATE_REFRESH_TIMEOUT_MS = 5_000;

  /**
   * Reads the lifecycle again, so the banner follows what the machine really does.
   *
   * A lifecycle event that arrives while the read is in flight is newer than the answer: the
   * snapshot is dropped then, rather than overwriting what the event said.
   */
  async function refreshLifecycle(): Promise<void> {
    const epoch = lifecycleEpochOf();
    try {
      const status = await apiClient.getStatus(AbortSignal.timeout(STATE_REFRESH_TIMEOUT_MS));
      if (epoch !== lifecycleEpochOf()) return;
      // No event came since, so it is the drain the store knows: only an event says who asked for it.
      runtimeStore.update((s) => {
        const fields = lifecycleFieldsOf(status, s.drainInfo);
        return {
          ...s,
          ...fields,
          drainInfo: fields.drainInfo && { ...fields.drainInfo, askedBy: s.drainInfo?.askedBy },
        };
      });
    } catch {
      // The outcome stays unknown; the banner keeps saying so until the next event.
    }
  }

  /**
   * Runs the act the drain banner reports (UX-P-04: withdraw the stop, or stop now).
   *
   * "Stop now" ends running work, so it asks first (<<draining>>); both acts carry a busy state and
   * report a refusal instead of dropping it.
   *
   * @param id the chosen act
   */
  function chooseDrainingAct(id: string): void {
    if (drainingBusy) {
      return;
    }
    if (id === 'withdraw_stop') {
      void withdrawDrain();
      return;
    }
    if (id === 'stop_now') {
      stopNowConfirm = true;
    }
  }

  /** Withdraws the stop, and says so in the banner when the runtime refuses. */
  async function withdrawDrain(): Promise<void> {
    if (drainingBusy) {
      return;
    }
    drainingBusy = true;
    drainingFailure = '';
    try {
      // The client's own request limit bounds the act: a DELETE the runtime never answers must let
      // go of the bar.
      await apiClient.withdrawStop();
      advanceLifecycleEpoch();
      runtimeStore.update((s) => ({
        ...s,
        isDraining: false,
        drainInfo: null,
        stopWithdrawn: true,
      }));
    } catch (err: unknown) {
      const unknown = outcomeUnknown(err);
      drainingFailure = unknown
        ? $t('system.stopping.withdraw_unknown')
        : $t('system.stopping.withdraw_failed', { reason: refusalOf(err) });
      // A response that never arrived may still be a withdrawal: read what the runtime does.
      if (unknown) void refreshLifecycle();
    } finally {
      drainingBusy = false;
    }
  }

  /** Turns the drain into the stop now the confirmation asked for. */
  async function confirmStopNow(): Promise<void> {
    if (drainingBusy) {
      return;
    }
    drainingBusy = true;
    drainingFailure = '';
    try {
      const epoch = lifecycleEpochOf();
      const then = $runtimeStore.drainInfo?.after ?? 'exit';
      const answer = await apiClient.stopRuntime('now', then);
      stopNowConfirm = false;
      // A lifecycle event that arrived while the request was pending is newer than this answer.
      const superseded = epoch !== lifecycleEpochOf();
      advanceLifecycleEpoch();
      if (!superseded) {
        // The stop ends the drain; the lifecycle event may be missed on a dropped stream. A drain that
        // ends in a restart answers `running`: the runtime is not stopped (as `runtime.stopping`).
        const isStopped = answer.lifecycle_state !== 'running';
        runtimeStore.update((s) => ({
          ...s,
          isDraining: false,
          drainInfo: null,
          stopWithdrawn: false,
          isStopped,
        }));
      }
    } catch (err: unknown) {
      // The refusal belongs in the banner; the short confirmation has done its work.
      stopNowConfirm = false;
      const unknown = outcomeUnknown(err);
      drainingFailure = unknown
        ? $t('system.stopping.stop_now_unknown')
        : $t('system.stopping.stop_now_failed', { reason: refusalOf(err) });
      // A response that never arrived is not a stop: read what the runtime really does.
      if (unknown) void refreshLifecycle();
    } finally {
      drainingBusy = false;
    }
  }

  /** Whether an attempt of the stream's notice runs; the notice stands still meanwhile. */
  let streamRetryBusy = $state(false);
  /** The notice's act while the focus is owed back to it, or to the page once the notice is gone. */
  let streamRetryAct: HTMLElement | null = null;

  /** Tries the stream and the runtime again, and lets the act say so until both answered. */
  async function retryStream(): Promise<void> {
    const act = document.activeElement;
    streamRetryAct = act instanceof HTMLButtonElement ? act : null;
    streamRetryBusy = true;
    try {
      await retryEventStream();
    } finally {
      streamRetryBusy = false;
    }
    // A browser takes the focus from an act that is disabled while it runs.
    await tick();
    if (document.activeElement === document.body) streamRetryAct?.focus();
  }

  /** @param event a press beside the act: the person went on, and no focus is owed any longer */
  function forgetStreamRetry(event: PointerEvent): void {
    if (event.target instanceof Node && !streamRetryAct?.contains(event.target)) {
      streamRetryAct = null;
    }
  }

  interface Props {
    children?: import('svelte').Snippet;
  }

  let { children }: Props = $props();

  // The development page draws components, not a view of the app: it is outside the route model,
  // so the shell neither rewrites its address nor replaces it with the stored route. The branch is
  // compiled out of a production build, where the page's route does not exist either, and its
  // boundary check keeps `/device` or `/developer` out of it.
  const devRoute =
    import.meta.env.DEV &&
    typeof window !== 'undefined' &&
    (window.location.pathname === '/dev' || window.location.pathname.startsWith('/dev/'));

  // A browser opened with a pairing code pairs before the app opens, and says that it does.
  const pairsAtStart =
    typeof window !== 'undefined' &&
    window.location.hash.includes('code=') &&
    !apiClient.isPaired();
  /** A secret the runtime refuses gives way to the code of the address in the same start. */
  const isPairing = $derived(
    pairsAtStart || ($runtimeStore.isRevoked && window.location.hash.includes('code=')),
  );

  /** Whether a page of the frame covers the open view, which stays mounted behind it. */
  const covered = $derived(runtimeCovers($runtimeStore));

  /** Whether the notice of the lost stream stands above the page. */
  const showsStreamNotice = $derived(
    $runtimeStore.isPaired &&
      !$runtimeStore.isRevoked &&
      $runtimeStore.streamState === 'offline' &&
      !covered,
  );

  // The notice leaves with its act once the stream is back: the focus then goes to the page.
  $effect(() => {
    if (showsStreamNotice || streamRetryAct === null) return;
    streamRetryAct = null;
    void focusOpenedHeading({ onlyIfLost: true });
  });

  onMount(() => {
    // Native buttons and the views rendered later get their hover advisory from the observer.
    const stopAdvisoryTitles = installAdvisoryTitles();
    return () => stopAdvisoryTitles();
  });

  onMount(async () => {
    // The theme was set before the first paint; applying it again keeps the document and the
    // stored choice in step after hydration, and the listener below lets `system` follow the
    // machine while the app runs.
    applyTheme(currentThemeChoice());

    // The address bar is the route: a reload, a bookmark, or the browser's back returns here.
    adoptRouteFromLocation();
    // An old address of a moved view is replaced once, when it is opened; pre-1.0 there is no
    // other compatibility.
    const legacy = replaceLegacyAddress(`${window.location.pathname}${window.location.search}`);
    if (legacy) {
      const address = parseAddress(legacy);
      if (address) writeAddress(address, 'replace');
      adoptRouteFromLocation();
    }
    // The app hears of a step of the browser before the router does (`capture`): a step that is
    // held back or taken back never reaches the router, which would otherwise swap the page, and
    // the form with it, before the way back has arrived.
    const onPop = (event: PopStateEvent) => {
      if (!passesBrowserStep(event, adoptRouteFromLocation)) event.stopImmediatePropagation();
    };
    window.addEventListener('popstate', onPop, { capture: true });
    onDestroy(() => window.removeEventListener('popstate', onPop, { capture: true }));
    onDestroy(
      watchSystemTheme(() => {
        if (currentThemeChoice() === 'system') applyTheme('system');
      }),
    );
    // A start that fails leaves the store retrying the initialization until one succeeds; the
    // shell owns that retry for its whole life and ends it with itself, never the page of the
    // lost connection, which the first successful request removes.
    let shellGone = false;
    onDestroy(() => {
      shellGone = true;
      stopRuntimeRecovery();
    });

    // Initialize i18n before the runtime, so a notice the runtime composes at start-up reads
    // from the catalogue. A slow catalogue must not block start-up: the race bounds the wait.
    await Promise.race([initI18n(), new Promise<void>((resolve) => setTimeout(resolve, 2000))]);
    // A shell torn down while the catalogue loaded starts no runtime: nothing would end its retry.
    if (shellGone) return;
    await initRuntime();
  });

  // The address bar follows the route the store selects, so a reload opens the same page.
  // It never rewrites a URL that still carries a pairing code in its fragment: that code is
  // redeemed first, and only then does the app move on.
  $effect(() => {
    if ($runtimeStore.isInitialized && !devRoute) {
      syncPath();
    }
  });

  function syncPath(): void {
    if (typeof window === 'undefined') return;
    // Never rewrite a URL that still carries a pairing code in its fragment: the code is redeemed
    // first, and only then does the app move on.
    if (window.location.hash.includes('code=')) return;
    const address = addressOfState($runtimeStore);
    // The URL the popstate handler just adopted is already in the address bar; the writer leaves
    // it, and a write always replaces the entry the view stands on. While a guarded browser step
    // stands, the writer holds the address and writes it once the page's own entry is shown again.
    writeAddress(address, 'replace');
  }

  // The tab title counts what waits, so an operator in another tab sees it without opening the
  // app; the rail's entry, the tab title and the tab icon read the same total. The route supplies
  // the key and the name it carries, so no title is ever formatted without its argument; the start
  // page's own title is the count's words, every other route prefixes the base title with it.
  $effect(() => {
    if (typeof document === 'undefined') return;
    const count = $attentionStore.total;
    const { key, args } = ROUTE_TITLES[$runtimeStore.currentRoute]({
      ...$runtimeStore,
      attentionTotal: count,
      onboardingProjectName: $runtimeStore.currentOnboardingProjectName,
    });
    // The address bar never shows a raw key: the title waits for the catalogue to arrive.
    if (!$messagesStore[key]) return;
    const base = $t(key, args);
    document.title =
      count > 0 && $runtimeStore.currentRoute !== 'inbox'
        ? $t('decision.notify.tab_title', { count, title: base })
        : base;
  });

  // Once the app has started and reaches its origin, it fetches the figure of the disconnected
  // states once and holds it, so those states can draw it after the origin is lost.
  $effect(() => {
    if ($runtimeStore.isInitialized && !$runtimeStore.isOffline) {
      void holdFigure();
    }
  });

  // The project or the epic the route shows, whose identity mark the tab then carries.
  const tabSubject = $derived(
    faviconSubjectOf({
      route: $runtimeStore.currentRoute,
      epicId: $runtimeStore.selectedEpicId,
      epic: $runtimeStore.currentEpicResource,
      projectId: $runtimeStore.selectedProjectId || $runtimeStore.lensProject,
      projectMark: $runtimeStore.currentProjectMark,
    }),
  );

  // The theme the document shows. `applyTheme` writes it to the root element whoever chose it, so
  // the attribute is the one thing to follow.
  let shownTheme = $state<string | null>(null);

  onMount(() => {
    const root = document.documentElement;
    shownTheme = root.dataset.theme ?? null;
    const observer = new MutationObserver(() => {
      shownTheme = root.dataset.theme ?? null;
    });
    observer.observe(root, { attributes: true, attributeFilter: ['data-theme'] });
    return () => observer.disconnect();
  });

  // The tab icon carries the attention dot while items wait; it reads the same total the rail's
  // entry and the tab title carry, so the three never disagree. The drawing of a mark takes its
  // colours from the theme in force, so it is drawn again when the theme changes.
  $effect(() => {
    void shownTheme;
    applyFavicon($attentionStore.total, tabSubject);
  });
</script>

<svelte:document onpointerdown={forgetStreamRetry} />

{#if devRoute}
  <main class="app-body">
    {@render children?.()}
  </main>
{:else if !$runtimeStore.isInitialized}
  <div class="app-loading" role="status">
    <Spinner
      size="3rem"
      label={$t(isPairing ? 'web.pair.page.pairing' : 'web.frame.initializing')}
    />
  </div>
{:else}
  <AppShell>
    {#snippet notices()}
      {#if isDraining}
        <!-- The line alone is the status; the list, the acts and the refusal stand beside it, so a
             button's state or the refusal is never announced as a part of the line. -->
        <div class="draining-banner" data-testid="draining-banner">
          <span class="draining-line" role="status">
            <span class="draining-text" data-testid="draining-text">
              {#if $runtimeStore.drainInfo?.after === 'restart'}
                {$t('system.restart.running')}
                {#if drainCount !== undefined}
                  {' '}{$t('system.stopping.line', {
                    count: drainCount,
                    what: drainNames || $t('system.stopping.running_work'),
                  })}
                {/if}
              {:else}
                {drainCount === undefined
                  ? $t('system.stopping.refused')
                  : $t('system.stopping.line', {
                      count: drainCount,
                      what: drainNames || $t('system.stopping.running_work'),
                    })}
              {/if}
            </span>
            {#if drainMore > 0}
              <span class="draining-more" data-testid="draining-more">
                {$t('system.stopping.more', { count: drainMore })}
              </span>
            {/if}
            {#if drainAskedBy}
              <span class="draining-asked" data-testid="draining-asked">
                {$t(`system.stopping.asked.${drainAskedBy}`)}
              </span>
            {/if}
          </span>
          <div class="draining-actions">
            <ActionBar acts={drainActs} busy={drainingBusy} onAct={chooseDrainingAct} />
          </div>
          {#if drainingFailure}
            <p class="draining-failure" data-testid="draining-failure" role="alert">
              {drainingFailure}
            </p>
          {/if}
        </div>
      {/if}
      {#if !isDraining && $runtimeStore.stopWithdrawn && !$runtimeStore.isStopped}
        <!-- A withdrawn stop is said in words where its line stood, not left to be concluded from
             a line that is gone (system.adoc, While It Stops). -->
        <p class="drain-withdrawn" data-testid="drain-withdrawn" role="status">
          {$t('system.stopping.withdrawn')}
        </p>
      {/if}
      {#if showsStreamNotice}
        <ErrorState
          code="stream_offline"
          actionLabel={$t('web.stream.retry')}
          onAct={() => void retryStream()}
          busy={streamRetryBusy}
          compact
          titleLevel={2}
        />
      {/if}
      {#if $runtimeStore.goneNotice}
        <!-- The words are announced by the frame's polite region, so the line has no role. -->
        <p class="gone-notice" data-testid="gone-notice">{$runtimeStore.goneNotice}</p>
      {/if}
    {/snippet}

    {#snippet content()}
      {#if !$runtimeStore.isPaired || $runtimeStore.isRevoked}
        <PairingView />
      {:else if $runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'}
        <ListenerOffView />
      {:else if $runtimeStore.firstCall && !covered}
        <FirstCallView />
      {:else if !$runtimeStore.isOnboarded && !covered && $runtimeStore.currentRoute !== 'onboarding'}
        <OnboardingView />
      {:else}
        <!-- A runtime that is stopped or not reachable covers the open view without replacing it:
             the view stays mounted but hidden, so its state and unsent input survive the
             reconnection. A runtime known to be stopped says so also once it no longer answers. -->
        {#if $runtimeStore.isStopped}
          <StoppedView />
        {:else if covered}
          <UnreachableView />
        {/if}
        <!-- Nothing opens behind the first call, also while the runtime is not reachable. -->
        {#if !$runtimeStore.firstCall}
          <div class="open-view" hidden={covered} data-testid="open-view">
            {@render children?.()}
          </div>
        {/if}
      {/if}
    {/snippet}
  </AppShell>

  <div class="sr-only" aria-live="polite" data-testid="arrival-notices">
    <!-- An arrival with the words of the one before still changes the text, so it is announced. -->
    {#if $runtimeStore.quietReportNotice}
      {$runtimeStore.quietReportNotice}{($runtimeStore.quietReportSeq ?? 0) % 2 === 0
        ? ''
        : '\u200B'}
    {/if}
    {#if $runtimeStore.quietDecisionNotice}
      {$runtimeStore.quietDecisionNotice}{($runtimeStore.quietDecisionSeq ?? 0) % 2 === 0
        ? ''
        : '\u200B'}
    {/if}
    {#if $attentionStore.leftNotice}
      <!-- A disk has space again by itself: nobody resolved it in another client. -->
      {$attentionStore.leftNotice === 'disk_short'
        ? $t('overview.needs.left.disk_short')
        : $t('overview.needs.left', {
            kind: $t(`overview.needs.${$attentionStore.leftNotice}`),
          })}{$attentionStore.leftSeq % 2 === 0 ? '' : '\u200B'}
    {/if}
  </div>

  <div class="sr-only" aria-live="polite">
    {$runtimeStore.quietNavigationNotice || ''}
  </div>

  <!-- The mark of a failure is a file of its own, first asked for where it is drawn. A machine that
       no longer answers cannot send it then, so the app loads it while the machine still does. -->
  <div class="sr-only" aria-hidden="true"><Icon name="state.error" size={24} /></div>

  <!-- A pairing that asked nothing says under which name the browser is paired; the first call
       carries that line itself. The names are changed in the settings, which a new machine has not. -->
  <Toast
    open={$runtimeStore.pairedNote === true}
    message={$t('web.pair.done.paired_as', { label: $runtimeStore.deviceLabel })}
    actionLabel={$runtimeStore.isOnboarded ? $t('web.pair.done.rename') : undefined}
    onAction={renameThisBrowser}
    onDismiss={endPairedNote}
  />
{/if}

<ConfirmDialog
  open={stopNowConfirm}
  testid="stop-now-confirm"
  title={drainCount === undefined
    ? $t('system.stopping.stop_now.title')
    : $t('system.stopping.confirm_now_left', { count: drainCount })}
  consequences={[$t('system.confirm.now_explain')]}
  actionLabel={$t('system.stopping.stop_now')}
  cancelLabel={$t('common.action.back')}
  busy={drainingBusy}
  onConfirm={confirmStopNow}
  onClose={() => (stopNowConfirm = false)}
/>

<GitSourceIntakeModal
  open={$gitSourceModalStore.open}
  projectId={$gitSourceModalStore.projectId}
  onClose={closeGitSource}
  onCompleted={() => {}}
/>

<style>
  .app-loading {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100vh;
    background-color: var(--color-bg-app);
  }

  .app-body {
    flex: 1;
    display: flex;
    flex-direction: column;
    /* The scrollbar's gutter is always reserved, so a scrollbar appearing never changes the width
       of the measured content under it. */
    scrollbar-gutter: stable;
  }

  /* The wrapper adds no box of its own; while hidden it draws nothing. */
  .open-view {
    display: contents;
  }

  .open-view[hidden] {
    display: none;
  }

  .draining-banner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: var(--space-3);
    padding: var(--space-2) var(--space-4);
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    border-bottom: 1px solid var(--color-border);
  }

  /* The status keeps a box of its own: an element without one can drop out of what is announced. */
  .draining-line {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-3);
  }

  .gone-notice {
    margin: 0;
    padding: var(--space-2) var(--space-4);
    border-block-end: 1px solid var(--color-border);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    overflow-wrap: anywhere;
  }

  .draining-actions {
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }

  .drain-withdrawn {
    margin: 0;
    padding: var(--space-2) var(--space-4);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .draining-more,
  .draining-asked {
    font-weight: var(--weight-regular);
    color: var(--color-text-secondary);
  }

  .draining-failure {
    flex-basis: 100%;
    margin: 0;
    font-weight: var(--weight-regular);
    color: var(--color-danger);
  }
</style>
