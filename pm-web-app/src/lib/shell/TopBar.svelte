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
  import Chip from '../components/Chip.svelte';

  /**
   * The top bar of the shell (UX-P-02): where the person stands, the way into the search, and the
   * machine in a neutral pill.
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

  const chain = $derived(
    buildChain(
      $runtimeStore.currentRoute,
      {
        plan: $runtimeStore.currentProcessTree,
        epic:
          $runtimeStore.currentEpicResource?.epic_id === $runtimeStore.selectedEpicId
            ? $runtimeStore.currentEpicResource
            : null,
        epicTitle,
        planId: $runtimeStore.selectedPlanId,
        epicId: $runtimeStore.selectedEpicId,
        taskId: $runtimeStore.selectedTaskId,
        projectId: $runtimeStore.selectedProjectId || $runtimeStore.lensProject,
        projectDisplayName:
          $runtimeStore.currentRoute === 'project' ? $runtimeStore.currentProjectTitle : undefined,
        projectMark: $runtimeStore.currentProjectMark,
        decisionId: $runtimeStore.selectedDecisionId,
        decisionTitle: $runtimeStore.currentDecisionTitle,
        reportId: $runtimeStore.selectedReportId,
        reportTitle: $runtimeStore.currentReportTitle,
        onboardingProjectName: $runtimeStore.currentOnboardingProjectName,
        titleState: {
          ...$runtimeStore,
          onboardingProjectName: $runtimeStore.currentOnboardingProjectName,
        },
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
        mark: seg.mark,
        projectMark: seg.projectMark,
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
   * path and no search. A machine that has not been paired yet shows no header at all; its page
   * carries its own head. A paired browser that was revoked or lost its listener is onboarded, so
   * it keeps the full header like every other page.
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
        <span class="app-header__machine" data-testid="header-machine">
          <Chip
            value={$runtimeStore.machineName}
            prefix={$t('web.frame.machine.label')}
            describedBy="machine-connection"
          />
        </span>
        <span
          id="machine-connection"
          class="sr-only"
          data-connection-mode={connectionMode}
          data-testid="header-machine-connection"
        >
          {connectionTitle}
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

        {#if $runtimeStore.isPaired}
          <span class="app-header__machine" data-testid="header-machine">
            <Chip
              value={$runtimeStore.machineName}
              prefix={$t('web.frame.machine.label')}
              describedBy="machine-connection"
            />
          </span>
          <span
            id="machine-connection"
            class="sr-only"
            data-connection-mode={connectionMode}
            data-testid="header-machine-connection"
          >
            {connectionTitle}
          </span>
        {/if}
      </div>
    {/if}
  </header>
{/if}

<style>
  .app-header {
    display: flex;
    flex-wrap: nowrap;
    gap: var(--space-3);
    justify-content: space-between;
    align-items: center;
    padding: var(--space-2) var(--space-6);
    background-color: var(--color-bg-surface);
    border-block-end: 1px solid var(--color-border);
  }

  .app-header__path {
    min-inline-size: 0;
    flex: 1 1 0;
  }

  .app-header__actions {
    display: flex;
    flex: 0 1 auto;
    max-inline-size: 60%;
    flex-wrap: wrap;
    min-inline-size: 0;
    align-items: center;
    justify-content: flex-end;
    margin-inline-start: auto;
    gap: var(--space-2);
  }

  .app-header__machine {
    display: inline-flex;
    flex: 0 1 auto;
    align-items: center;
    min-inline-size: 0;
    padding: var(--space-1);
    overflow: visible;
  }

  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  @media (max-width: 767px) {
    .app-header {
      flex-wrap: nowrap;
      padding-inline: var(--space-3);
    }

    .app-header__path {
      min-inline-size: 0;
      overflow: hidden;
    }

    .app-header__path :global(.breadcrumb__list) {
      flex-wrap: nowrap;
      overflow: hidden;
      white-space: nowrap;
    }

    .app-header__path :global(.breadcrumb__item) {
      flex: 0 1 auto;
      min-inline-size: 0;
      overflow: hidden;
      white-space: nowrap;
      overflow-wrap: normal;
      text-overflow: ellipsis;
    }

    .app-header__path :global(.breadcrumb__link) {
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .app-header__path :global(.breadcrumb__current) {
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .app-header__actions {
      flex-wrap: nowrap;
    }
  }
</style>
