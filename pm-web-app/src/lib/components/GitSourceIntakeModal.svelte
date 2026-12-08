<script lang="ts">
  import { t } from '../i18n';
  import Dialog from './Dialog.svelte';
  import Button from './Button.svelte';
  import Tabs from './Tabs.svelte';
  import type { TabItem } from './Tabs.svelte';
  import PrAdoptPanel from './PrAdoptPanel.svelte';
  import LocalChangesDiffPreview from './LocalChangesDiffPreview.svelte';
  import type { PrAdoptResult, LocalChangesCaptureResult } from '../api/client';

  /**
   * Taking work in from a git source (UC-STA-7, UC-STA-9): a pull request that already exists, or the
   * checkout's own changes. It is the design `Dialog`: its title names it, the focus opens on it, Tab
   * stays inside, Escape closes it, and the focus goes back to the control that opened it. The two
   * parts are a `Tabs` list, so each tab controls its panel and the arrow keys move between them.
   */
  export let open = false;
  export let projectId = '';
  export let onClose: () => void = () => {};
  export let onCompleted: (id: string) => void = () => {};

  let tab: 'pr' | 'local' = 'pr';
  let done: { kind: 'pr' | 'local'; id: string; snapshot?: string } | null = null;

  $: tabs = [
    {
      id: 'pr',
      label: $t('git_sources.tab.pr'),
      tabId: 'git-source-tab-pr',
      panelId: 'git-source-panel-pr',
    },
    {
      id: 'local',
      label: $t('git_sources.tab.local'),
      tabId: 'git-source-tab-local',
      panelId: 'git-source-panel-local',
    },
  ] satisfies TabItem[];

  /** The open session: a close starts a new one, so an answer from the last one marks nothing. */
  let session = 0;

  function reset(): void {
    tab = 'pr';
    done = null;
    session += 1;
  }

  function close(): void {
    reset();
    onClose();
  }

  /**
   * Binds a panel's completion to the session the panel was drawn in. An adopt or a capture that
   * answers after the dialog was closed (Escape while it ran) belongs to the old session and marks
   * nothing, so the next open never shows a stale panel.
   *
   * @param drawnIn the session the panel was drawn in
   * @returns the panel's completion handler
   */
  function adoptedIn(drawnIn: number) {
    return (result: PrAdoptResult): void => {
      if (drawnIn === session) {
        done = { kind: 'pr', id: result.plan_id };
      }
      onCompleted(result.plan_id);
    };
  }

  /**
   * @param drawnIn the session the panel was drawn in
   * @returns the panel's completion handler
   */
  function capturedIn(drawnIn: number) {
    return (result: LocalChangesCaptureResult): void => {
      if (drawnIn === session) {
        done = { kind: 'local', id: result.plan_id, snapshot: result.snapshot_commit };
      }
      onCompleted(result.plan_id);
    };
  }
</script>

<Dialog
  {open}
  title={$t('git_sources.title', { project: projectId })}
  onClose={close}
  testid="git-source-modal"
>
  {#if done}
    <p class="git-source-modal__done" data-testid="git-source-done">
      {done.kind === 'pr'
        ? $t('git_sources.pr.adopted', { name: done.id })
        : $t('git_sources.local.captured', { name: done.id })}
    </p>
    {#if done.snapshot}
      <p class="git-source-modal__snapshot" data-testid="git-source-snapshot">
        {$t('git_sources.local.snapshot', { sha: done.snapshot })}
      </p>
    {/if}
  {:else}
    <Tabs
      {tabs}
      active={tab}
      label={$t('git_sources.tabs.label')}
      onSelect={(id) => (tab = id === 'local' ? 'local' : 'pr')}
    />
    <div
      class="git-source-modal__panel"
      role="tabpanel"
      id="git-source-panel-{tab}"
      aria-labelledby="git-source-tab-{tab}"
    >
      {#if tab === 'pr'}
        <PrAdoptPanel {projectId} onAdopted={adoptedIn(session)} />
      {:else}
        <LocalChangesDiffPreview {projectId} onCaptured={capturedIn(session)} />
      {/if}
    </div>
  {/if}

  <svelte:fragment slot="footer">
    {#if done}
      <Button variant="primary" data-testid="git-source-close" on:click={close}>
        {$t('git_sources.actions.confirm')}
      </Button>
    {:else}
      <Button variant="ghost" data-testid="git-source-cancel" on:click={close}>
        {$t('git_sources.actions.cancel')}
      </Button>
    {/if}
  </svelte:fragment>
</Dialog>

<style>
  .git-source-modal__panel {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }
</style>
