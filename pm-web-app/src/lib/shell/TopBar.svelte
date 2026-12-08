<script lang="ts">
  import { runtimeStore, openLensList, openAddress } from '../stores/runtime';
  import { openCommandPalette } from '../stores/searchIndex';
  import { apiClient, type ConnectionStatus } from '../api/client';
  import { t } from '../i18n';
  import { formatAddress } from '../routes';
  import { buildChain } from '../navigation/chain';
  import { isLoopbackSession } from '../utils/loopback';
  import Breadcrumb, { type Crumb } from '../components/Breadcrumb.svelte';
  import Button from '../components/Button.svelte';
  import LiveIndicator from './LiveIndicator.svelte';

  /**
   * The top bar of the shell (UX-P-02, UX-P-12): where the person stands, the way into the search,
   * the live indicator, and the machine in a neutral pill.
   *
   * The path is the one trail the whole app draws; the pill stays neutral in both connection modes,
   * because a machine that is simply named never reads as a warning.
   */
  const CONNECTION_HEARTBEAT_MS = 30_000;

  /** How this browser reaches the machine: the loopback listener, or the network one. */
  const isLoopback = isLoopbackSession();
  const connectionMode = isLoopback ? 'loopback' : 'lan';

  /** The connection of this browser to the machine: devices that can act, and the mode. */
  let connectionStatus = $state<ConnectionStatus | null>(null);

  const connectionActive = $derived($runtimeStore.isInitialized && $runtimeStore.isPaired);

  const connectionTitle = $derived.by(() => {
    const detail = $t(
      isLoopback ? 'entry.connection.loopback.detail' : 'entry.connection.lan.detail',
    );
    if (!connectionStatus) {
      return detail;
    }
    const devices = $t('entry.connection.devices', {
      count: connectionStatus.paired_devices_count,
    });
    return `${detail} · ${devices}`;
  });

  const epicTitle = $derived.by(() => {
    const title = $runtimeStore.currentEpicTitle;
    return title && title.epicId === $runtimeStore.selectedEpicId ? title.title : undefined;
  });

  const shownPlan = $derived(
    $runtimeStore.currentProcessTree?.plan_id === $runtimeStore.selectedPlanId
      ? $runtimeStore.currentProcessTree
      : null,
  );
  const shownEpic = $derived(
    $runtimeStore.currentEpicResource?.epic_id === $runtimeStore.selectedEpicId
      ? $runtimeStore.currentEpicResource
      : null,
  );
  const isObjectRoute = $derived(
    $runtimeStore.currentRoute === 'plan' ||
      $runtimeStore.currentRoute === 'epic' ||
      $runtimeStore.currentRoute === 'task',
  );

  const chain = $derived(
    buildChain(
      $runtimeStore.currentRoute,
      {
        plan: shownPlan,
        epic: shownEpic,
        epicTitle,
        planId: $runtimeStore.selectedPlanId,
        epicId: $runtimeStore.selectedEpicId,
        taskId: $runtimeStore.selectedTaskId,
        projectId: isObjectRoute ? null : $runtimeStore.selectedProjectId || $runtimeStore.lensProject,
        titleState: $runtimeStore,
      },
      $t,
    ),
  );

  const crumbs = $derived<Crumb[]>(
    chain.map((seg, idx): Crumb => {
      const isLast = idx === chain.length - 1;
      return {
        label: seg.title,
        id: seg.id,
        kind: seg.kind,
        href: !isLast && seg.address ? (formatAddress(seg.address) ?? undefined) : undefined,
        onclick:
          !isLast && seg.address
            ? () => {
                if (seg.address!.route === 'overview' && !seg.address!.project) {
                  openLensList();
                } else {
                  openAddress(seg.address!);
                }
              }
            : undefined,
      };
    }),
  );

  /**
   * Whether the frame shows the header of the onboarding only.
   *
   * Until the machine is onboarded the onboarding fills the whole app (onboarding.adoc, Frame): the
   * header carries the machine beside the frame's own brand, language and theme, and offers no
   * path, no search and no live indicator. A machine that has not been paired yet shows no header
   * at all; its page carries its own head. A paired browser that was revoked or lost its listener
   * is onboarded, so it keeps the full header like every other page.
   */
  const frameOnly = $derived(!$runtimeStore.isOnboarded);

  // The connection status follows the session: read on mount, on a listener/device event, and on a
  // heartbeat, so a machine that went away or came back is seen without a reload. Only the latest
  // request may write, so an older answer that resolves last cannot replace a newer count.
  $effect(() => {
    if (!connectionActive) {
      return;
    }
    let mounted = true;
    let latestRequest = 0;
    const load = async (): Promise<void> => {
      const request = ++latestRequest;
      try {
        const next = await apiClient.getConnectionStatus();
        if (mounted && request === latestRequest) connectionStatus = next;
      } catch {
        if (mounted && request === latestRequest) connectionStatus = null;
      }
    };
    void load();
    const unsubscribe = apiClient.subscribeEvents((event) => {
      if (event === 'listener.changed' || event === 'device.paired' || event === 'device.revoked') {
        void load();
      }
    });
    const heartbeat = setInterval(() => void load(), CONNECTION_HEARTBEAT_MS);
    return () => {
      mounted = false;
      unsubscribe();
      clearInterval(heartbeat);
    };
  });
</script>

{#if !frameOnly || $runtimeStore.isPaired}
  <header class="app-header" data-testid="top-bar">
    {#if frameOnly}
      <div class="app-header__actions">
        <span
          class="app-header__machine mono"
          title={connectionTitle}
          data-connection-mode={connectionMode}
          data-testid="header-machine"
        >
          {$t('web.frame.machine', { name: $runtimeStore.machineName })}
        </span>
      </div>
    {:else}
      <div class="app-header__path">
        <Breadcrumb {crumbs} label={$t('web.frame.path.label')} />
      </div>

      <div class="app-header__actions">
        <Button
          variant="ghost"
          size="sm"
          icon="act.search"
          title={$t('web.frame.search.title')}
          onclick={openCommandPalette}
          data-testid="search-trigger"
        >
          {$t('web.frame.search')}
        </Button>

        <LiveIndicator />

        {#if $runtimeStore.isPaired}
          <span
            class="app-header__machine mono"
            title={connectionTitle}
            data-connection-mode={connectionMode}
            data-testid="header-machine"
          >
            {$t('web.frame.machine', { name: $runtimeStore.machineName })}
          </span>
        {/if}
      </div>
    {/if}
  </header>
{/if}

<style>
  .app-header {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
    justify-content: space-between;
    align-items: center;
    padding: var(--space-2) var(--space-6);
    background-color: var(--color-bg-surface);
    border-block-end: 1px solid var(--color-border);
  }

  .app-header__path {
    min-inline-size: 0;
    flex: 1 1 auto;
  }

  .app-header__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
  }

  .app-header__machine {
    font-size: var(--text-xs);
    color: var(--color-text-muted);
    padding: 2px 8px;
    background-color: var(--color-bg-subtle);
    border-radius: var(--radius-sm);
    border-inline-start: 3px solid var(--color-border);
  }

  @media (max-width: 767px) {
    .app-header {
      padding-inline: var(--space-3);
    }
  }
</style>
