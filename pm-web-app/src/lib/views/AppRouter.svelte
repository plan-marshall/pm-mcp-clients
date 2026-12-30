<script lang="ts">
  import { runtimeStore } from '../stores/runtime';
  import PairingView from './PairingView.svelte';
  import OnboardingView from './OnboardingView.svelte';
  import SettingsView from './SettingsView.svelte';
  import ProcessDesigner from './ProcessDesigner.svelte';
  import ListenerOffView from './ListenerOffView.svelte';
  import OverviewView from './OverviewView.svelte';
  import InboxView from './InboxView.svelte';
  import ReportsView from './ReportsView.svelte';
  import DecisionView from './DecisionView.svelte';
  import SystemView from './SystemView.svelte';
  import CleanupView from './CleanupView.svelte';
  import ProjectExplorerView from './ProjectExplorerView.svelte';
  import PlanView from './PlanView.svelte';
  import EpicView from './EpicView.svelte';
  import EpicDecompositionView from './EpicDecompositionView.svelte';
  import StartView from './StartView.svelte';
  import NowhereView from './NowhereView.svelte';

  /**
   * The one dispatcher of the app.
   *
   * Every route page renders it, so the store is the only thing that decides what is shown: a
   * reload, a bookmark, or a change of route renders the same view, and the address bar follows
   * the store rather than the other way round.
   */

  /** The start the store asked for last by its project, its kind and its turn, without an entry. */
  let askedStart = '';
  /** Counts the starts that were asked for while an entry stood open. */
  let startTurn = 0;
  /** Whether the start addressed an entry when the key was last derived. */
  let entryAddressed = false;

  /**
   * What makes a start another one: the project and the kind it was asked for, and being asked for
   * while an entry stood open. An entry is opened and followed by the view itself, and the view
   * writes the entry it opened and the project its entry names into the store; neither is a new
   * start, so the key stands still while an entry is addressed. One opened entry is one instance
   * and one read. An address that names no entry any more is a start asked for anew, also for the
   * project and the kind of the entry that was shown: the view never takes its own entry away.
   */
  const startKey = $derived.by(() => {
    const addressed = Boolean($runtimeStore.startEntryId);
    if (!addressed) {
      if (entryAddressed) startTurn += 1;
      askedStart = `${$runtimeStore.startProjectId ?? ''}|${$runtimeStore.startKind ?? 'plan'}|${startTurn}`;
    }
    entryAddressed = addressed;
    return askedStart;
  });
</script>

{#if $runtimeStore.currentRoute === 'revoked'}
  <PairingView />
{:else if $runtimeStore.isListenerClosed && $runtimeStore.currentRoute === 'listener-off'}
  <ListenerOffView />
{:else if $runtimeStore.currentRoute === 'start'}
  {#key startKey}
    <StartView
      projectId={$runtimeStore.startProjectId ?? null}
      entryId={$runtimeStore.startEntryId ?? null}
      kind={$runtimeStore.startKind ?? 'plan'}
    />
  {/key}
{:else if !$runtimeStore.isPaired}
  <PairingView />
{:else if $runtimeStore.currentRoute === 'onboarding' || $runtimeStore.currentRoute === 'project-onboarding' || (!$runtimeStore.isOnboarded && !$runtimeStore.isOffline && !$runtimeStore.statusOwed)}
  <!-- The onboarding routes, and every route of a machine that was read, answers and is not onboarded. -->
  <OnboardingView />
{:else if $runtimeStore.currentRoute === 'inbox'}
  <InboxView />
{:else if $runtimeStore.currentRoute === 'projects' || $runtimeStore.currentRoute === 'project'}
  <ProjectExplorerView />
{:else if $runtimeStore.currentRoute === 'reports' || $runtimeStore.currentRoute === 'report'}
  <ReportsView />
{:else if $runtimeStore.currentRoute === 'decisions' || $runtimeStore.currentRoute === 'decision'}
  <DecisionView />
{:else if $runtimeStore.currentRoute === 'settings'}
  <SettingsView />
{:else if $runtimeStore.currentRoute === 'system'}
  <SystemView />
{:else if $runtimeStore.currentRoute === 'cleanup'}
  <CleanupView />
{:else if $runtimeStore.currentRoute === 'designer'}
  <ProcessDesigner
    projectId={$runtimeStore.designerProjectId ?? null}
    unitId={$runtimeStore.designerUnitId ?? null}
    level={$runtimeStore.designerLevel ?? null}
  />
{:else if $runtimeStore.currentRoute === 'plan' || $runtimeStore.currentRoute === 'task'}
  <PlanView />
{:else if $runtimeStore.currentRoute === 'epic'}
  <EpicView />
{:else if $runtimeStore.currentRoute === 'decomposition'}
  <EpicDecompositionView />
{:else if $runtimeStore.currentRoute === 'nowhere'}
  <NowhereView />
{:else}
  <OverviewView />
{/if}
