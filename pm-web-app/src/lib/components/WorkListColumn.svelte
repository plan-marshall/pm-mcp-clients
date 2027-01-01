<script lang="ts">
  import { untrack } from 'svelte';
  import { get } from 'svelte/store';
  import { hasMessage, t } from '../i18n';
  import KindMark from './KindMark.svelte';
  import SubjectMark from './SubjectMark.svelte';
  import RowLink from './RowLink.svelte';
  import StatusLabel from './StatusLabel.svelte';
  import Skeleton from './Skeleton.svelte';
  import ErrorState from './ErrorState.svelte';
  import { displayState, stateTone, type StateTone } from '../display';
  import { epicPlans, planBelongsToEpic, runningPlanCount } from '../display/projectCounts';
  import {
    apiClient,
    type ProjectDetailResponse,
    type ActivePlanSummary,
    type ActiveEpicSummary,
    type EpicResource,
    type EpicWorkRow,
    type IdentityMarkRecord,
  } from '../api/client';
  import { runtimeStore, openPlanView, openEpicView } from '../stores/runtime';
  import UpLink from './UpLink.svelte';
  import WorkControlPanel from './WorkControlPanel.svelte';
  import { upOf, buildChain } from '../navigation/chain';

  /**
   * @param status the wire status of an epic row
   * @returns its key in the closed vocabulary
   */
  function rowStatusKey(status: string): string {
    if (status === 'waiting for you') return 'waiting';
    if (status === 'handed back') return 'handed_back';
    if (status === 'merged' || status === 'completed') return 'shipped';
    return status;
  }

  interface Props {
    projectId: string;
    currentPlanId?: string | null;
    currentEpicId?: string | null;
    /**
     * The epic of the open plan. A plan of an epic lists that epic's plans; an epic, or a plan
     * without an epic, lists the project's epics and the plans that belong to none
     * (`navigation.adoc#levels`).
     */
    parentEpicId?: string | null;
    /** Bumped by the hosting view when a runtime event refreshes its epic data. */
    epicRefreshToken?: number;
  }

  let {
    projectId,
    currentPlanId = null,
    currentEpicId = null,
    parentEpicId = null,
    epicRefreshToken = 0,
  }: Props = $props();

  let detail = $state<ProjectDetailResponse | null>(null);
  let isLoading = $state(false);
  let error = $state<string | null>(null);
  let loadGeneration = 0;
  let loadedProjectId: string | null = null;
  /** The column's own scroll box, so the row a view opens is brought into it. */
  let columnElement = $state<HTMLElement | null>(null);
  /** The parent epic's resource, for the compact epic head and its plans grouped by workstream. */
  let epicResource = $state<EpicResource | null>(null);
  let epicLoadedFor: string | null = null;
  let epicGeneration = 0;

  async function loadDetail(): Promise<void> {
    const currentId = projectId;
    if (!currentId) return;
    if (loadedProjectId !== currentId) {
      detail = null;
      loadedProjectId = currentId;
    }
    const gen = ++loadGeneration;
    isLoading = detail === null;
    error = null;
    try {
      const res = await apiClient.getProjectDetail(currentId);
      if (gen !== loadGeneration) return;
      detail = res;
    } catch (err: unknown) {
      if (gen !== loadGeneration) return;
      error = err instanceof Error ? err.message : 'failed';
    } finally {
      if (gen === loadGeneration) {
        isLoading = false;
      }
    }
  }

  $effect(() => {
    const id = projectId;
    if (id) {
      untrack(() => {
        void loadDetail();
      });
    }
  });

  async function loadEpic(id: string): Promise<void> {
    const generation = ++epicGeneration;
    try {
      const res = await apiClient.getEpicResource(id);
      if (generation !== epicGeneration || parentEpicId !== id) return;
      epicResource = res;
    } catch {
      if (generation !== epicGeneration) return;
      epicResource = null;
    }
  }

  $effect(() => {
    const id = parentEpicId;
    if (!id) {
      epicGeneration += 1;
      epicResource = null;
      epicLoadedFor = null;
      return;
    }
    if (epicLoadedFor === id) return;
    epicLoadedFor = id;
    epicResource = null;
    untrack(() => {
      void loadEpic(id);
    });
  });

  let lastEpicRefreshToken = epicRefreshToken;
  $effect(() => {
    const token = epicRefreshToken;
    if (token === lastEpicRefreshToken) return;
    lastEpicRefreshToken = token;
    const id = parentEpicId;
    if (id && epicLoadedFor === id) {
      untrack(() => {
        void loadEpic(id);
      });
    }
  });

  // The rows of the epics carry their marks, and only the read carries a mark: a changed mark of
  // the project or of one of its epics reads the project again. The store counts those events, so
  // one that is followed by another project event in the same chunk of the stream is not lost.
  let seenMarkChanges = get(runtimeStore).identityMarkChanges ?? 0;
  $effect(() => {
    const changes = $runtimeStore.identityMarkChanges ?? 0;
    if (changes === seenMarkChanges) return;
    seenMarkChanges = changes;
    untrack(() => {
      void loadDetail();
    });
  });

  /**
   * The route this column belongs to: a task stands to the right of the plan, so the column of
   * plans keeps the plan's own chain and Up leads from the plans list to the epic
   * (`navigation.adoc#up`).
   */
  const chainRoute = $derived(
    $runtimeStore.currentRoute === 'task' ? 'plan' : $runtimeStore.currentRoute,
  );

  const activePlanId = $derived(currentPlanId || $runtimeStore.selectedPlanId);
  const activeEpicId = $derived(currentEpicId || $runtimeStore.selectedEpicId);
  const upParent = $derived(
    upOf(
      buildChain(
        chainRoute,
        {
          plan:
            $runtimeStore.currentProcessTree?.plan_id === activePlanId
              ? $runtimeStore.currentProcessTree
              : null,
          epic:
            $runtimeStore.currentEpicResource?.epic_id === activeEpicId
              ? $runtimeStore.currentEpicResource
              : null,
          planId: activePlanId,
          epicId: activeEpicId,
          taskId: $runtimeStore.selectedTaskId,
          projectId: projectId || null,
          titleState: $runtimeStore,
        },
        $t,
      ),
    ),
  );

  export interface WorkRowItem {
    id: string;
    kind: 'plan' | 'epic';
    title: string;
    href: string;
    isCurrent: boolean;
    statusLabel: string;
    statusTone: StateTone;
    /** An epic's identity mark as its record carries it; a plan carries none. */
    mark?: IdentityMarkRecord | null;
    tasksDone?: number;
    tasksTotal?: number;
    /** The reason a pinned row is not a row of the list, when it is one. */
    pinnedReason?: string | null;
  }

  function toPlanItem(p: ActivePlanSummary): WorkRowItem {
    return {
      id: p.plan_id,
      kind: 'plan',
      title: p.title || p.plan_id,
      href: `/plans/${p.plan_id}`,
      isCurrent: currentPlanId === p.plan_id,
      statusLabel: displayState('plan', p.phase_state, $t),
      statusTone: stateTone(p.phase_state),
      tasksDone: p.tasks_done,
      tasksTotal: p.tasks_total,
    };
  }

  /**
   * @param status the wire status of an epic row
   * @returns the row's catalogue word, from the closed status vocabulary
   */
  function rowStatusLabel(status: string): string {
    const key = rowStatusKey(status);
    const messageKey = `epic.views.row.${key}`;
    return hasMessage(messageKey) ? $t(messageKey) : displayState('plan', status, $t);
  }

  /**
   * @param row a row of the parent epic's workstream
   * @returns the row as the column's item
   */
  function toEpicRowItem(row: EpicWorkRow): WorkRowItem {
    const key = rowStatusKey(row.status);
    const detailItem = items.find((item) => item.id === row.plan_id);
    return {
      id: row.plan_id,
      kind: 'plan',
      title: row.title || row.plan_id,
      href: `/plans/${row.plan_id}`,
      isCurrent: currentPlanId === row.plan_id,
      statusLabel: rowStatusLabel(row.status),
      statusTone: stateTone(key),
      tasksDone: detailItem?.tasksDone,
      tasksTotal: detailItem?.tasksTotal,
    };
  }

  function toEpicItem(e: ActiveEpicSummary): WorkRowItem {
    // The epic's state and tone are the rows' own count (`runningPlanCount` over `epicPlans`),
    // never the server's `running_plans_count`: an epic whose rows run is running, whatever the
    // field says.
    const state =
      runningPlanCount(epicPlans(e, detail?.plans, detail?.epics)) > 0 ? 'running' : 'staged';
    return {
      id: e.epic_id,
      kind: 'epic',
      title: e.title || e.epic_id,
      href: `/epics/${e.epic_id}`,
      isCurrent: currentEpicId === e.epic_id,
      statusLabel: displayState('epic', state, $t),
      statusTone: stateTone(state),
      mark: e.mark,
    };
  }

  const items = $derived.by<WorkRowItem[]>(() => {
    if (!detail) return [];
    const plans = detail.plans ?? [];
    const epics = detail.epics ?? [];

    if (parentEpicId) {
      // The runtime's two views of one epic may disagree in its own answer: the nested `plans` may
      // omit a plan whose flat row still names the epic. `epicPlans` unites both, keyed by plan id.
      const parent = epics.find((epic) => epic.epic_id === parentEpicId);
      const siblings = parent
        ? epicPlans(parent, plans, epics)
        : plans.filter((plan) => plan.epic_id === parentEpicId);
      return siblings.map(toPlanItem);
    }

    // The project's epics, and the plans that belong to none — a plan whose epic is not served
    // beside it would otherwise be visible in no column, so it is listed here.
    return [
      ...plans.filter((plan) => !epics.some((epic) => planBelongsToEpic(plan, epic, epics))).map(toPlanItem),
      ...epics.map(toEpicItem),
    ];
  });

  /**
   * The opened plan when its list does not hold it — ended, waiting, paused or staged — as the one
   * pinned row at the top of the column, labelled with its state (`navigation.adoc#missing`).
   */
  const pinnedPlan = $derived.by<WorkRowItem | null>(() => {
    if (!detail || !currentPlanId) return null;
    if (items.some((item) => item.id === currentPlanId)) return null;
    const tree = $runtimeStore.currentProcessTree;
    const fromTree = tree?.plan_id === currentPlanId ? tree : null;
    const ended = $runtimeStore.selectedPlanEnded?.plan_id === currentPlanId;
    const state = ended ? 'ended' : (fromTree?.phase_state ?? 'staged');
    const label = ended ? $t('web.nav.pinned.ended') : displayState('plan', state, $t);
    return {
      id: currentPlanId,
      kind: 'plan',
      title: fromTree?.title || currentPlanId,
      href: `/plans/${currentPlanId}`,
      isCurrent: true,
      statusLabel: label,
      statusTone: stateTone(state),
      pinnedReason: label,
    };
  });

  const displayedItems = $derived<WorkRowItem[]>(
    pinnedPlan ? [pinnedPlan, ...items] : items,
  );

  /** The parent epic's workstreams, once read; the grouped form of the column. */
  const epicWorkstreams = $derived(epicResource?.workstreams ?? []);
  /** The plan the epic would start next, for the compact head's Next plan. */
  const epicNextPlan = $derived(
    epicWorkstreams
      .flatMap((stream) => stream.rows)
      .find(
        (row) =>
          row.status === 'staged' &&
          (!row.wait_reason || row.wait_reason === 'none' || row.wait_reason === 'scope'),
      )?.plan_id ?? '',
  );

  /**
   * @param row a row of the parent epic's workstream
   * @returns what the row waits for, where it waits for anything
   */
  function rowWaitLabel(row: EpicWorkRow): string {
    const other = row.wait_plan_id ?? '';
    switch (row.wait_reason) {
      case 'dependency':
        return $t('epic.views.wait.dependency', { other });
      case 'lock':
        return $t('epic.views.wait.lock');
      case 'scope':
        return $t('epic.views.wait.scope');
      case 'overlap':
        return $t('epic.views.wait.overlap', { other });
      case 'unreadable':
        return $t('epic.views.wait.unreadable');
      case 'held':
        return $t('epic.views.wait.held');
      case 'none':
        return '';
      default:
        return row.wait_reason ? $t('epic.views.wait.other', { reason: row.wait_reason }) : '';
    }
  }

  const ENDED_ROW_STATES = new Set([
    'merged',
    'no_change',
    'handed_back',
    'returned',
    'cancelled',
    'abandoned',
    'released',
    'aborted',
    'shipped',
    'completed',
    'done',
    'ended',
  ]);

  /** Why the compact head's Next plan cannot start when no candidate exists, as `EpicView` gives it. */
  const epicNextBlockedReason = $derived.by(() => {
    if (!epicResource || epicNextPlan) return '';
    const parts = epicWorkstreams
      .flatMap((stream) => stream.rows)
      .filter((row) => !ENDED_ROW_STATES.has(rowStatusKey(row.status)))
      .map((row) => `${row.plan_id} ${rowWaitLabel(row) || rowStatusLabel(row.status)}`);
    return parts.length > 0 ? parts.join('; ') : $t('epic.plans.none');
  });
  /** The opened plan pinned beside an epic whose workstreams do not name it. */
  const pinnedOutsideEpic = $derived.by<WorkRowItem | null>(() => {
    if (!epicResource || epicWorkstreams.length === 0 || !currentPlanId) return null;
    if (epicWorkstreams.some((stream) => stream.rows.some((row) => row.plan_id === currentPlanId))) {
      return null;
    }
    return pinnedPlan ?? items.find((item) => item.id === currentPlanId) ?? null;
  });

  /**
   * Brings the row the view opened into the column's own scroll box.
   *
   * The row is named by the open plan/epic, not by `aria-current`, which another row can carry
   * while a list is re-rendering.
   *
   * @param currentId the row the view opened
   * @returns whether the row was found and placed, so a call that found none is tried again
   */
  function scrollCurrentIntoView(currentId: string): boolean {
    if (!columnElement) return false;
    const row = columnElement.querySelector<HTMLElement>(
      `[data-testid="work-item-${CSS.escape(currentId)}"]`,
    );
    if (row === null) return false;
    const padBottom = Number.parseFloat(getComputedStyle(columnElement).paddingBottom) || 0;
    const rowBottom = row.offsetTop + row.offsetHeight;
    const visibleBottom = columnElement.scrollTop + columnElement.clientHeight - padBottom;
    if (row.offsetTop < columnElement.scrollTop) {
      columnElement.scrollTop = Math.max(0, row.offsetTop - padBottom);
    } else if (rowBottom > visibleBottom) {
      columnElement.scrollTop = rowBottom - columnElement.clientHeight + padBottom;
    }
    return true;
  }

  /**
   * The rows the scroll keys on: the ids of the rows the column draws, grouped or flat, and which
   * one is open. A live refresh that redraws a row's text or status leaves this unchanged, so it
   * never pulls a reader back to a row they scrolled away from; a changed row list, a changed
   * grouping or a changed open row does.
   */
  const rowSignature = $derived.by(() => {
    if (!detail) return '';
    if (epicResource && epicWorkstreams.length > 0) {
      const pinned = pinnedOutsideEpic ? `!${pinnedOutsideEpic.id}` : '';
      const groups = epicWorkstreams
        .map((stream) => `${stream.id}:${stream.rows.map((row) => row.plan_id).join(',')}`)
        .join('|');
      return `${pinned}/${groups}`;
    }
    return items.map((item) => `${item.id}${item.isCurrent ? '*' : ''}`).join(',');
  });

  // The row-list/open-row pair the effect placed last. A re-run of the effect that still sees the
  // same rows and the same open row places nothing again, so the reader's place stands. A parent
  // re-render with equal values does not reach the effect at all: it keys on `rowSignature` and the
  // resolved open row, and neither changed.
  let lastScrollKey: string | null = null;

  // The rows arrive after an async read, and the open row can change while the list stays: this
  // effect — run after the DOM update — brings the row the view opened into the scroll box for
  // exactly those two changes, and for nothing a redraw does inside one row.
  $effect(() => {
    // Reading the signature is what keys the effect on the row list; the id keys it on the open row.
    const signature = rowSignature;
    if (signature === '') {
      // The rows are gone (a project whose read failed): a later rebuild must place again.
      lastScrollKey = null;
      return;
    }
    // The explicit object the column was drawn for wins over a retained store selection: after an
    // epic opens, `selectedPlanId` can still name the plan the view left.
    const currentId = currentEpicId || currentPlanId || activeEpicId || activePlanId;
    // The column engine renders the column only while it is in the window, so a mounted column
    // always has a row geometry to place against; a column that returns is mounted again.
    if (!currentId || !columnElement) {
      lastScrollKey = null;
      return;
    }
    const key = `${signature}|${currentId}`;
    if (key === lastScrollKey) return;
    if (scrollCurrentIntoView(currentId)) {
      lastScrollKey = key;
    }
  });

  function onRowClick(event: MouseEvent, item: WorkRowItem): void {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return;
    }
    const target = event.target as HTMLElement | null;
    if (target?.closest('button') !== null) return;
    const anchor = target?.closest('a');
    if (anchor !== null && !anchor.classList.contains('row-link__title')) return;
    event.preventDefault();
    // While a plan or an epic is the open object, every row of this column stands beside it, also
    // a plan of no epic beside an epic, which the address cannot tell from that epic's child: the
    // column says that it is a sibling, so the address is replaced and the focus stays on the row
    // (`navigation.adoc#url`). While a task is open the column stands above the open object: a row
    // then changes the depth, and the addresses decide, so Back returns to the task.
    const route = $runtimeStore.currentRoute;
    const how = route === 'plan' || route === 'epic' ? 'replace' : undefined;
    if (item.kind === 'plan') {
      openPlanView(item.id, null, how);
    } else {
      openEpicView(item.id, how);
    }
  }
</script>

{#snippet workRow(item: WorkRowItem)}
  <li
    class="work-list-column__item"
    class:work-list-column__item--pinned={Boolean(item.pinnedReason)}
    data-testid="work-item-{item.id}"
  >
    <div class="work-list-column__row" role="presentation" onclick={(e) => onRowClick(e, item)}>
      <RowLink href={item.href} title={item.title} current={item.isCurrent}>
        {#snippet kind()}
          {#if item.kind === 'epic'}
            <SubjectMark kind="epic" mark={item.mark} projectMark={detail?.mark} decorative />
          {:else}
            <KindMark kind={item.kind} wordHidden />
          {/if}
        {/snippet}
        {#snippet tags()}
          {#if item.pinnedReason}
            <span class="badge badge--meta work-list-pinned" data-testid="pinned-reason"
              >{item.pinnedReason}</span
            >
          {:else}
            <StatusLabel tone={item.statusTone} label={item.statusLabel} />
          {/if}
          {#if item.kind === 'plan' && item.tasksTotal && item.tasksTotal > 0}
            <span class="badge badge--meta work-list-progress" data-testid="plan-progress">
              {item.tasksDone ?? 0}/{item.tasksTotal}
            </span>
          {/if}
        {/snippet}
      </RowLink>
    </div>
  </li>
{/snippet}

<aside class="work-list-column" aria-label={$t('overview.running.title')}>
  <div class="work-list-column__scroll" data-testid="work-list-column" bind:this={columnElement}>
    <header class="work-list-column__head">
      {#if epicResource && parentEpicId && upParent && upParent.kind && upParent.address}
        <!-- Beside a plan of an epic the column is the epic's compact head: one link up, its state
             word and its main act as a secondary button (`epic-view.adoc#tabs`, `navigation.adoc`). -->
        <div class="work-list-column__epic-head" data-testid="epic-list-head">
          <div class="work-list-column__up" data-testid="work-list-head">
            <UpLink kind={upParent.kind} title={upParent.title} address={upParent.address} />
            <StatusLabel
              tone={stateTone(epicResource.state)}
              label={displayState('epic', epicResource.state, $t)}
            />
          </div>
          <WorkControlPanel
            subjectId={parentEpicId}
            subjectKind="epic"
            projectId={projectId}
            scope={epicResource.scope ?? 0}
            running={epicResource.running ?? null}
            nextPlan={epicNextPlan}
            nextBlockedReason={epicNextBlockedReason}
            compact
            onChanged={() => void loadEpic(parentEpicId)}
          />
        </div>
      {:else if upParent && upParent.kind && upParent.address}
        <!-- The parent object is the column's one compact head: its link is the way up. -->
        <div class="work-list-column__up" data-testid="work-list-head">
          <UpLink kind={upParent.kind} title={upParent.title} address={upParent.address} />
        </div>
      {:else}
        <h2 class="work-list-column__title">{$t('overview.running.title')}</h2>
      {/if}
    </header>
    {#if isLoading}
      <div class="work-list-column__loading" data-testid="work-list-loading">
        <Skeleton shape="card" rows={3} label={$t('overview.running.title')} />
      </div>
    {:else if error && !detail}
      <div class="work-list-column__error" data-testid="work-list-error">
        <ErrorState
          code={error}
          params={{ project_id: projectId || '…' }}
          titleLevel={3}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadDetail()}
        />
      </div>
    {:else if epicResource && epicWorkstreams.length > 0}
      <div class="work-list-column__workstreams" data-testid="epic-workstreams">
        {#if pinnedOutsideEpic}
          <ul class="work-list-column__list">
            {@render workRow(pinnedOutsideEpic)}
          </ul>
        {/if}
        {#each epicWorkstreams as stream (stream.id)}
          <section class="work-list-column__workstream" data-testid="workstream-{stream.id}">
            <h3 class="work-list-column__workstream-name">{stream.name}</h3>
            <ul class="work-list-column__list">
              {#each stream.rows as row (row.plan_id)}
                {@render workRow(toEpicRowItem(row))}
              {/each}
            </ul>
          </section>
        {/each}
      </div>
    {:else}
      <ul class="work-list-column__list" data-testid="work-list-items">
        {#each displayedItems as item (item.id)}
          {@render workRow(item)}
        {/each}
      </ul>
    {/if}
  </div>
</aside>

<style>
  /*
   * The body of a list column of the column engine: the engine gives the column its width (between
   * 220 px and 320 px, `columnWindow.ts`) and its height, and leaves it out of the window where it
   * does not fit, so the column sets no width of its own and reads no viewport. It draws no ground
   * and no rule of its own, as no list column of the window does; its rows scroll in the box
   * inside.
   */
  .work-list-column {
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    inline-size: 100%;
    block-size: 100%;
    min-inline-size: 0;
    min-block-size: 0;
  }

  .work-list-column__scroll {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-block-size: 0;
    overflow-y: auto;
    overflow-x: hidden;
    /* `relative` makes the rows' offsets relative to this scroll box. */
    position: relative;
    /* The window gives the inset at the page's edge: the column keeps only the gutter to its right. */
    padding: 0 var(--space-3) var(--space-4) 0;
  }

  .work-list-column__head {
    margin-block-end: var(--space-3);
    padding-inline: var(--space-2);
  }

  .work-list-column__up {
    margin-block-end: var(--space-2);
  }

  .work-list-column__epic-head {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .work-list-column__workstreams {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }

  .work-list-column__workstream-name {
    margin: 0 0 var(--space-1);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .work-list-column__title {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .work-list-column__list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 0;
    /* The rows keep their height so the column, not the list, is the thing that scrolls. */
    flex: 0 0 auto;
  }

  /* The shared list rule puts one 1px rule under every item, including the last. */
  .work-list-column__item {
    margin: 0;
    padding: 0;
    border-block-end: 1px solid var(--color-border);
  }

  /* The item carries the rule here, so the RowLink inside does not draw a second one. */
  .work-list-column__item :global(.row-link) {
    border-block-end: 0;
    border-radius: 0;
  }

  /* The focused row stays above its sibling so its focus ring is never covered. */
  .work-list-column__item:focus-within {
    position: relative;
    z-index: var(--layer-sticky);
  }

  .work-list-progress {
    font-size: var(--text-xs);
    font-family: var(--font-mono);
  }
</style>
