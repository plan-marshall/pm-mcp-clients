<script lang="ts">
  import { onMount, untrack } from 'svelte';
  import { goto } from '$app/navigation';
  import { get } from 'svelte/store';
  import { t, currentLocale } from '../i18n';
  import { formatBytes, formatTime } from '../display/format';
  import SubjectMark from '../components/SubjectMark.svelte';
  import KindMark, { type Kind } from '../components/KindMark.svelte';
  import ReasonBadge from '../components/ReasonBadge.svelte';
  import RowLink from '../components/RowLink.svelte';
  import Button from '../components/Button.svelte';
  import MascotFigure from '../components/MascotFigure.svelte';
  import ErrorState from '../components/ErrorState.svelte';
  import Skeleton from '../components/Skeleton.svelte';
  import TriagePage, { type Level } from '../templates/TriagePage.svelte';
  import { apiClient, type ProjectSummary } from '../api/client';
  import { projectCountsText } from '../display/projectCounts';
  import { blockWordText } from '../display/decisionBlocks';
  import { parseAddress } from '../routes';
  import { openAddress, runtimeStore } from '../stores/runtime';
  import {
    attentionActLabelOf,
    attentionCommandOf,
    attentionDecisionOf,
    attentionFallbackKeyOf,
    attentionKindMarkOf,
    attentionKitItemOf,
    attentionStore,
    attentionTargetOf,
    attentionTitleOf,
    identityOf,
    loadAttention,
    loadMoreAttention,
    type AttentionItem,
  } from '../stores/attention';

  /**
   * The start page: the list of what waits (UC-PLN-7; needs-and-find.adoc, What Waits).
   *
   * It is the list column of the lens What waits on the column engine, with no object column of its
   * own (`#route`): each item opens at the address of the object it belongs to, and the act is a
   * button that opens the place the act belongs to — the list itself performs no act, so an item
   * resolved elsewhere leaves rather than being answered twice.
   *
   * The rows, the order and the empty state are the design's (`#list-layout`): the `KindMark` of the
   * object, its name, the reason the item waits (`ReasonBadge`, none for a decision), its path, the
   * since, what it blocks, and its act. An empty list names what runs per project.
   *
   * The contract carries no title of an item, so the decisions of one plan share the plan's title:
   * the id of the decision the item's link names leads the second line and tells their rows apart,
   * and the act's accessible name carries the row's name and that id, so two `Decide` buttons are
   * never one name.
   */

  /** One item waiting; the levels of the list are one, so the engine draws one column. */
  const LEVELS_KEY = 'what-waits';

  /** The projects with running work, for the empty state. */
  let projects = $state<ProjectSummary[]>([]);

  /** The one level of the lens: the list itself, which the rail keeps selected. */
  const levels = $derived<Level[]>([
    {
      key: LEVELS_KEY,
      kind: 'machine' as Kind,
      title: $t('overview.needs.title'),
      href: '/?lens=waits',
      state: '',
    },
  ]);

  /** The projects the empty state names: those whose work still runs. */
  const runningProjects = $derived(
    projects.filter((project) => {
      const plans = Number(project.active_plans_count ?? 0);
      const epics = Number(project.active_epics_count ?? 0);
      return plans + epics > 0;
    }),
  );

  /** Counts the reads of the projects: the one asked for last is the one that is shown. */
  let projectsRead = 0;

  /** Reads the projects with running work, which the empty list names by their marks. */
  function readProjects(): void {
    const read = ++projectsRead;
    void apiClient
      .getProjects()
      .then((summary) => {
        if (read === projectsRead) projects = summary.projects ?? [];
      })
      .catch(() => {
        // The empty state's running work is a courtesy: a failed read leaves it out, never stalls
        // the list the page is.
      });
  }

  onMount(() => {
    void loadAttention();
    readProjects();
  });

  // The projects carry their marks, and only the read carries a mark: a changed mark reads them
  // again, as the list of what waits is read again by its store.
  let seenMarkChanges = get(runtimeStore).identityMarkChanges ?? 0;
  $effect(() => {
    const changes = $runtimeStore.identityMarkChanges ?? 0;
    if (changes === seenMarkChanges) return;
    seenMarkChanges = changes;
    untrack(readProjects);
  });

  /**
   * @param project a project with running work
   * @returns the overview's own sentence for its counts, so the two views name them alike
   */
  function runningCountsOf(project: ProjectSummary): string {
    return projectCountsText(project, $t);
  }

  /**
   * @param item one item of the list
   * @returns the name the row shows: the object's title, or the item's own word
   */
  function nameOf(item: AttentionItem): string {
    const kitItem = attentionKitItemOf(item);
    if (kitItem) return kitItem;
    const projects = (item.disk?.projects ?? []).map((project) => project.title || project.id);
    return (
      attentionTitleOf(item) || $t(attentionFallbackKeyOf(item), { projects: projects.join(', ') })
    );
  }

  /**
   * @param item one item of the list
   * @returns the act word the row's right slot names: what the row asks for, per kind
   */
  function actLabelOf(item: AttentionItem): string {
    return $t(attentionActLabelOf(item).key);
  }

  /**
   * @param item one item of the list
   * @returns the accessible name of the row's act: its word first, as it is shown, then the row's
   *   name and the decision's id, so the acts of rows with one word are told apart
   */
  function actNameOf(item: AttentionItem): string {
    const decision = attentionDecisionOf(item);
    const values = { act: actLabelOf(item), name: nameOf(item) };
    return decision === null
      ? $t('overview.needs.act.named', values)
      : $t('overview.needs.act.named_decision', { ...values, id: decision });
  }

  /**
   * @param item one item of the list
   * @returns the trail of the object it belongs to, without the name the row's title carries
   */
  function pathOf(item: AttentionItem): string {
    const trail = [item.project?.title, item.epic?.title, item.plan?.title]
      .map((part) => (part ?? '').trim())
      .filter((part) => part.length > 0);
    const title = attentionTitleOf(item);
    return trail[trail.length - 1] === title ? trail.slice(0, -1).join(' › ') : trail.join(' › ');
  }

  /**
   * @param item one item of the list
   * @returns the free space of a short disk and how many jobs wait for it, or an empty string
   */
  function diskOf(item: AttentionItem): string {
    if (!item.disk) return '';
    const free = $t('overview.needs.disk.free', {
      free: formatBytes(item.disk.free_bytes, $currentLocale),
    });
    const waiting = item.disk.jobs_waiting;
    return waiting > 0
      ? `${free} · ${$t('overview.needs.disk.waiting', { count: waiting })}`
      : free;
  }

  /**
   * @param item one item of the list
   * @returns what it blocks, in the decision's own words
   */
  function blocksOf(item: AttentionItem): string {
    return blockWordText(item.blocks, $t);
  }

  /**
   * @param item one item of the list
   * @returns when it started to wait, or an empty string while the runtime measures none
   */
  function sinceOf(item: AttentionItem): string {
    return formatTime(item.since, 'short', $currentLocale);
  }

  /** Opens the place an item's act belongs to, through the one address writer. */
  function openItem(item: AttentionItem): void {
    const target = attentionTargetOf(item);
    if (target.includes('#')) {
      // A place inside a view: the app's addresses carry no fragment, so the browser's own
      // navigation opens it, as the row's link does.
      void goto(target);
      return;
    }
    const address = parseAddress(target);
    if (address) {
      openAddress(address);
    }
  }

  /**
   * @param item one item of the list
   * @returns the identity its row keeps, shared with the notice of an item that left
   */
  function rowKey(item: AttentionItem): string {
    return identityOf(item);
  }
</script>

<div class="inbox-view" data-testid="inbox-view">
  <TriagePage {levels} label={$t('overview.needs.title')} column={listColumn} />
</div>

{#snippet listColumn()}
  {@render listPane()}
{/snippet}

{#snippet listPane()}
  <div class="inbox">
    <header class="inbox__header">
      <h1 class="inbox__title" tabindex="-1">{$t('overview.needs.title')}</h1>
      {#if $attentionStore.total > 0}
        <span class="inbox__count" data-testid="inbox-count">
          {$t('overview.needs.count', { count: $attentionStore.total })}
        </span>
      {/if}
    </header>

    {#if $attentionStore.loadError !== null}
      <div class="inbox__error" data-testid="inbox-error">
        <ErrorState
          code={$attentionStore.loadError}
          actionLabel={$t('common.action.retry')}
          onAct={() => void loadAttention()}
          titleLevel={2}
        />
      </div>
    {/if}

    {#if $attentionStore.isLoading && !$attentionStore.loaded}
      <Skeleton shape="card" rows={3} label={$t('overview.needs.title')} />
    {:else if $attentionStore.items.length === 0 && $attentionStore.loadError === null}
      <div class="inbox__empty" data-testid="inbox-empty">
        <MascotFigure pose="all-clear" crop="bust" height={140} />
        <p class="inbox__empty-title">{$t('overview.needs.empty')}</p>
        {#if runningProjects.length > 0}
          <h2 class="inbox__empty-running">{$t('overview.needs.empty.running')}</h2>
          <ul class="inbox__projects" data-testid="inbox-running-projects">
            {#each runningProjects as project (project.project_id)}
              <li>
                <RowLink href={`/projects/${project.project_id}`} title={project.display_name}>
                  {#snippet kind()}<SubjectMark
                      kind="project"
                      mark={project.mark}
                      decorative
                    />{/snippet}
                  {#snippet tags()}
                    <span>{runningCountsOf(project)}</span>
                  {/snippet}
                </RowLink>
              </li>
            {/each}
          </ul>
        {/if}
      </div>
    {:else}
      <ul class="inbox__rows" data-testid="inbox-rows">
        {#each $attentionStore.items as item (rowKey(item))}
          <li class="inbox__row" data-testid="inbox-row" data-kind={item.kind}>
            <RowLink href={attentionTargetOf(item)} title={nameOf(item)}>
              {#snippet kind()}
                <!-- Projects mix in this list, so the mark says first whose the row is. A row of the
                     project or the epic itself is named by it: its own mark replaces the kind icon.
                     Every other row keeps the icon of its object behind the project's mark. -->
                {@const subject = attentionKindMarkOf(item)}
                <span class="inbox__marks">
                  {#if subject === 'project'}
                    <SubjectMark kind="project" mark={item.project?.mark} decorative />
                  {:else if subject === 'epic'}
                    <SubjectMark
                      kind="epic"
                      mark={item.epic?.mark}
                      projectMark={item.project?.mark}
                      decorative
                    />
                  {:else}
                    <SubjectMark kind="project" mark={item.project?.mark} alone />
                    <KindMark kind={subject} wordHidden />
                  {/if}
                </span>
              {/snippet}
              {#snippet tags()}
                {#if item.kind !== 'decision'}
                  <ReasonBadge reason={item.kind} />
                {/if}
              {/snippet}
              {#snippet acts()}
                {#if attentionCommandOf(item) === null}
                  <Button
                    variant="ghost"
                    size="sm"
                    aria-label={actNameOf(item)}
                    onclick={() => openItem(item)}
                  >
                    {actLabelOf(item)}
                  </Button>
                {/if}
              {/snippet}
              {#snippet detail()}
                <span class="inbox__detail" data-testid="inbox-detail">
                  {#if attentionDecisionOf(item) !== null}
                    <span class="inbox__decision" data-testid="inbox-decision-id"
                      >{attentionDecisionOf(item)}</span
                    >
                  {/if}
                  {#if pathOf(item)}
                    <span class="inbox__path">{pathOf(item)}</span>
                  {/if}
                  {#if sinceOf(item)}
                    <span>{$t('overview.needs.since', { time: sinceOf(item) })}</span>
                  {/if}
                  {#if diskOf(item)}
                    <span data-testid="inbox-disk">{diskOf(item)}</span>
                  {/if}
                  <span>{blocksOf(item)}</span>
                  {#if attentionCommandOf(item) !== null}
                    <span data-testid="inbox-command"
                      >{$t('overview.needs.command', {
                        command: attentionCommandOf(item) ?? '',
                      })}</span
                    >
                  {/if}
                </span>
              {/snippet}
            </RowLink>
          </li>
        {/each}
      </ul>

      {#if $attentionStore.hasOlder}
        <div class="inbox__more">
          <Button
            variant="secondary"
            size="sm"
            loading={$attentionStore.isLoading}
            onclick={() => void loadMoreAttention()}
            data-testid="inbox-more"
          >
            {$t('overview.needs.more')}
          </Button>
        </div>
      {/if}
    {/if}
  </div>
{/snippet}

<style>
  .inbox-view {
    inline-size: 100%;
    min-inline-size: 0;
    /* A lens: it takes the height the frame's content leaves and no more, and hands it to the
       column engine, whose columns scroll on their own (`navigation.adoc#window`). */
    display: flex;
    flex-direction: column;
    flex: 1 1 0;
    min-block-size: 0;
  }

  .inbox {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding-inline: var(--space-3);
    padding-block-end: var(--space-4);
  }

  .inbox__header {
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: var(--space-2);
    padding-inline: var(--space-2);
  }

  .inbox__title {
    margin: 0;
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
  }

  /* The count is text, not a pill: the design system names a count in its own words. */
  .inbox__count {
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }

  .inbox__rows,
  .inbox__projects {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .inbox__row {
    min-inline-size: 0;
  }

  /* The project's mark and the icon of the row's object stand side by side, the mark first. */
  .inbox__marks {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
  }

  .inbox__detail {
    display: inline-flex;
    flex-wrap: wrap;
    gap: var(--space-1) var(--space-3);
  }

  /* The decision's id is what tells the rows of one plan apart, so it reads as the row's own text. */
  .inbox__decision {
    color: var(--color-text-primary);
    font-weight: var(--weight-medium);
  }

  .inbox__path {
    color: var(--color-text-muted);
  }

  .inbox__empty {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-3);
    padding: var(--space-4) var(--space-2);
  }

  .inbox__empty-title {
    margin: 0;
    font-size: var(--text-base);
    color: var(--color-text-primary);
  }

  .inbox__empty-running {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-text-secondary);
  }

  .inbox__projects {
    align-self: stretch;
  }

  .inbox__error {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
    font-size: var(--text-sm);
  }

  .inbox__more {
    padding-inline: var(--space-2);
  }
</style>
