<script lang="ts">
  import { currentLocale, t } from '../i18n';
  import type { LeafTask, OpenWait, ProcessNode, ProcessTree } from '../api/client';
  import { formatDuration, formatTime, formatTokens } from '../display/format';
  import { stripControlSequences } from '../utils/outputSafety';
  import {
    getNodeDisplayName,
    getNodeKindIcon,
    getNodeStateIcon,
    getNodeStateText,
  } from '../utils/processNode';
  import { displayPruneReason, displayState, stateTone } from '../display';
  import Icon from './Icon.svelte';
  import Link from './Link.svelte';
  import StatusLabel from './StatusLabel.svelte';
  import WorkflowIcon from './WorkflowIcon.svelte';
  import { formatAddress, pathForRoute } from '../routes';
  import { switchTab } from '../navigation/history';
  import { addressOfState, runtimeStore, selectObjectTab } from '../stores/runtime';

  interface Props {
    node: ProcessNode;
    plan: ProcessTree;
    /** The open waits the plan's time carries for this node (`time.now.waits[]`). */
    waits?: OpenWait[];
    /** The instant the waits' figures are of (`time.as_of`). */
    asOf?: string | null;
    onSelectTask: (taskId: string) => void;
    onSelectNode: (nodeId: string) => void;
  }

  let { node, plan, waits = [], asOf = null, onSelectTask, onSelectNode }: Props = $props();

  /**
   * @param match the address match of a task id
   * @param value the last path segment, when the address has none
   * @returns the task id the address names, or the fallback
   */
  function taskOfAddress(match: RegExpExecArray | null, value: string): string {
    return stripControlSequences(match?.[1] ?? value);
  }

  /**
   * @param wait one open wait
   * @returns what it waits for, named by its subject or by its reason's word
   */
  function waitWhat(wait: OpenWait): string {
    const subject = wait.subject;
    const label = subject?.label ? stripControlSequences(subject.label) : '';
    const address = subject?.address ?? '';
    const segment = address.split('/').filter(Boolean).at(-1) ?? '';
    const number =
      /\/(?:pull|merge_requests)\/(\d+)(?:$|[/?#])/.exec(address)?.[1] ??
      /^(\d+)$/.exec(segment)?.[1] ??
      'none';
    if (wait.reason === 'review_bot_window' || subject?.kind === 'reviewer') {
      return $t('common.time.wait.reviewer', { name: label || 'none' });
    }
    switch (wait.reason) {
      case 'ci':
        return label || $t('common.time.wait.ci', { number });
      case 'analysis':
        return label || $t('common.time.wait.analysis', { number });
      case 'merge_queue':
        return label || $t('common.time.wait.merge_queue', { number });
      case 'provider_rate_limit':
        return $t('common.time.wait.provider');
      case 'build':
        return $t('common.time.wait.build', { step: label || segment });
      case 'prerequisite':
        return $t('common.time.wait.other_plan', { plan: label || segment });
      default:
        if (label) return label;
        return taskOfAddress(/\/tasks\/([^/]+)/.exec(address), segment) || $t('state.unknown');
    }
  }

  /**
   * @param since the instant the wait opened
   * @returns how long it has been open, from the plan time's own `asOf` when present
   */
  function openFor(since: string): string {
    const end = asOf ? Date.parse(asOf) : Number.NaN;
    const start = Date.parse(since);
    if (!Number.isNaN(end) && !Number.isNaN(start)) {
      return formatDuration(Math.max(0, end - start), $currentLocale);
    }
    return formatTime(since, 'relative', $currentLocale);
  }

  /**
   * Every task the node already carries, including the tasks of its sub-nodes.
   *
   * A phase whose work sits in a sub-workflow still narrates that work; the tree keeps the
   * level-by-level structure, and the narrative says what ran inside the selected part. A part
   * the process omitted from the tree is skipped, like the tree and the selection helpers do.
   *
   * @param current the node whose tasks are collected
   * @returns the node's own tasks, then its visible sub-nodes' tasks in tree order
   */
  function collectLeafTasks(current: ProcessNode): LeafTask[] {
    const tasks = [...(current.leaf_tasks ?? [])];
    for (const subNode of current.sub_nodes ?? []) {
      if (subNode.state === 'not_in_plan') continue;
      tasks.push(...collectLeafTasks(subNode));
    }
    return tasks;
  }

  /** The parts of the process whose result the Intent tab shows: refine writes it, outline extends it. */
  const INTENT_NODES: ReadonlySet<string> = new Set(['refine', 'outline']);

  /**
   * The address of the plan's Intent tab: the open address with the tab switched, which drops
   * `node=`; the plan's own address with that tab when the store names no plan address.
   *
   * It derives from the store — the same state the layout writes the address from — so a key the
   * address drops later (a closed in-place object's `open=`) leaves the href as well.
   */
  let intentHref = $derived(
    INTENT_NODES.has(node.node_id)
      ? (formatAddress(
          switchTab(
            $runtimeStore.currentRoute === 'plan'
              ? addressOfState($runtimeStore)
              : { route: 'plan', planId: plan.plan_id },
            'intent',
          ),
        ) ?? '')
      : '',
  );

  let childTasks = $derived(collectLeafTasks(node));
  let subNodes = $derived((node.sub_nodes ?? []).filter((child) => child.state !== 'not_in_plan'));

  /**
   * @param taskId the task a row stands for
   * @returns the task's own address, or `null` when the plan names none
   */
  function taskAddress(taskId: string): string | null {
    return pathForRoute('task', { planId: plan.plan_id, taskId });
  }

  /**
   * Opens a child task from its row, taking over only the plain left click the app itself serves:
   * a modified click keeps the browser's own opening of the address, as `UpLink` does.
   *
   * @param event the click on the row's link
   * @param taskId the task the row opens
   */
  function activateChildTask(event: MouseEvent, taskId: string): void {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
      return;
    }
    event.preventDefault();
    onSelectTask(taskId);
  }
</script>

<div class="node-narrative" data-testid="node-narrative" data-plan-id={plan.plan_id}>
  <header class="node-narrative__head">
    <p class="node-narrative__eyebrow text-muted">{$t('plan.node.narrative')}</p>
    <div class="node-narrative__title-line">
      <h3 class="node-narrative__title font-semibold" data-testid="node-narrative-title">
        {getNodeDisplayName(node, $t)}
      </h3>
      <span class="node-narrative__kind" data-testid="node-narrative-kind"
        ><WorkflowIcon
          id={getNodeKindIcon(node)}
          size={16}
          label={displayState('node_kind', node.kind, $t)}
        /></span
      >
      <span class="node-narrative__state" data-testid="node-narrative-state">
        {getNodeStateText(node, $t)}
      </span>
      {#if node.run_count > 0}
        <span class="node-narrative__runs" data-testid="node-narrative-runs">
          {$t('plan.node.run', { count: node.run_count })}
        </span>
      {/if}
      {#if node.duration_seconds > 0}
        <span class="node-narrative__duration mono" data-testid="node-narrative-duration">
          {formatDuration(node.duration_seconds * 1000, $currentLocale)}
        </span>
      {/if}
    </div>

    {#if intentHref}
      <p class="node-narrative__detail" data-testid="node-narrative-intent">
        <Link
          href={intentHref}
          label={$t('intent.tab.title')}
          testid="node-intent-link"
          onactivate={() => selectObjectTab('intent')}
        />
      </p>
    {/if}
    {#if waits.length > 0}
      <section class="node-narrative__waits" data-testid="node-waits">
        <h4 class="node-narrative__section-title">{$t('plan.node.waits_for')}</h4>
        <ul class="node-narrative__wait-list list-rows">
          {#each waits as wait, index (index)}
            <li class="node-wait list-row" data-testid={`node-wait-${index}`}>
              <span class="node-wait__what">{waitWhat(wait)}</span>
              <span class="node-wait__fact node-wait__open" data-testid={`node-wait-open-${index}`}
                >{$t('plan.node.open_for')}: {openFor(wait.since)}</span
              >
              {#if typeof wait.expected_seconds === 'number'}
                <span
                  class="node-wait__fact node-wait__expected"
                  data-testid={`node-wait-expected-${index}`}
                  >{$t('plan.node.expected')}:
                  {formatDuration(wait.expected_seconds * 1000, $currentLocale)}</span
                >
              {/if}
              {#if wait.last_change}
                <span
                  class="node-wait__fact node-wait__last-change"
                  data-testid={`node-wait-last-change-${index}`}
                  >{$t('plan.node.last_change')}:
                  {formatTime(wait.last_change, 'short', $currentLocale)}</span
                >
              {/if}
            </li>
          {/each}
        </ul>
      </section>
    {:else if node.waits_for}
      <p class="node-narrative__detail" data-testid="node-narrative-waits">
        <span class="node-narrative__label">{$t('plan.node.waits_for')}</span>
        <span>{stripControlSequences(node.waits_for)}</span>
      </p>
    {/if}
    {#if node.prune_reason}
      <p class="node-narrative__detail" data-testid="node-narrative-prune">
        <span class="node-narrative__label">{$t('plan.node.prune_reason')}</span>
        <span>{displayPruneReason(node.prune_reason, $t)}</span>
      </p>
    {/if}
  </header>

  {#if node.state === 'not_in_plan'}
    <!-- A part left out of the plan says only its reason (`plan-view-interaction.adoc`). -->
  {:else if childTasks.length === 0}
    <div class="node-narrative__empty text-muted" data-testid="node-no-activity">
      <p>{$t('plan.node.no_activity')}</p>
    </div>
  {:else}
    <section class="node-narrative__section" data-testid="node-child-tasks">
      <h4 class="node-narrative__section-title">{$t('plan.node.child_tasks')}</h4>
      <div class="node-narrative__tasks list-rows">
        {#each childTasks as task (task.task_id)}
          {@const taskHref = taskAddress(task.task_id)}
          {@const { activity_link: activityRoute } = task}
          <a
            class="child-task"
            href={taskHref ?? undefined}
            onclick={(event) => activateChildTask(event, task.task_id)}
            data-testid="node-child-task-{task.task_id}"
          >
            <span class="child-task__glyph" aria-hidden="true"
              ><Icon name={getNodeStateIcon(task.status)} size={16} /></span
            >
            <span class="child-task__id mono font-semibold"
              >{stripControlSequences(task.task_id)}</span
            >
            <span class="child-task__role">{stripControlSequences(task.role)}</span>
            <span class="child-task__facts">
              <span class="child-task__fact child-task__model">
                {stripControlSequences(task.harness)}
                {stripControlSequences(task.model)}
              </span>
              <span class="child-task__fact child-task__attempt">
                {$t('plan.node.attempt', { attempt: task.attempt })}
              </span>
              <span class="child-task__fact child-task__status">
                <StatusLabel
                  tone={stateTone(task.status)}
                  label={displayState('task', task.status, $t)}
                />
              </span>
              {#if task.duration_seconds > 0}
                <span class="child-task__fact child-task__duration mono">
                  {formatDuration(task.duration_seconds * 1000, $currentLocale)}
                </span>
              {/if}
              {#if task.tokens_so_far > 0}
                <span
                  class="child-task__fact child-task__tokens mono"
                  title={$t('plan.view.tokens')}
                >
                  {formatTokens(task.tokens_so_far, false, $currentLocale)}
                </span>
              {/if}
              <span
                class="child-task__fact child-task__activity"
                data-testid="node-child-task-activity-{task.task_id}"
              >
                {activityRoute ? $t('plan.node.has_activity') : $t('plan.node.no_activity_link')}
              </span>
            </span>
          </a>
        {/each}
      </div>
    </section>
  {/if}

  {#if node.state !== 'not_in_plan' && subNodes.length > 0}
    <section class="node-narrative__section" data-testid="node-sub-nodes">
      <h4 class="node-narrative__section-title">{$t('plan.node.child_nodes')}</h4>
      <ul class="node-narrative__outline list-rows">
        {#each subNodes as subNode (subNode.node_id)}
          <li>
            <button
              type="button"
              class="child-node"
              onclick={() => onSelectNode(subNode.node_id)}
              data-testid="node-child-node-{subNode.node_id}"
            >
              <span class="child-node__glyph" aria-hidden="true"
                ><Icon name={getNodeStateIcon(subNode.state)} size={16} /></span
              >
              <span class="child-node__title">{getNodeDisplayName(subNode, $t)}</span>
              <span class="child-node__kind" data-testid="child-node-kind-{subNode.node_id}"
                ><WorkflowIcon
                  id={getNodeKindIcon(subNode)}
                  size={16}
                  label={displayState('node_kind', subNode.kind, $t)}
                /></span
              >
              <span class="child-node__state">{getNodeStateText(subNode, $t)}</span>
            </button>
          </li>
        {/each}
      </ul>
    </section>
  {/if}
</div>

<style>
  .node-narrative {
    display: flex;
    flex-direction: column;
    gap: var(--space-4);
  }

  .node-narrative__head {
    background-color: var(--color-bg-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md, 6px);
    padding: var(--space-3) var(--space-4);
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .node-narrative__eyebrow {
    margin: 0;
    font-size: var(--text-xs);
  }

  .node-narrative__title-line {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    flex-wrap: wrap;
  }

  .node-narrative__title {
    margin: 0;
    font-size: var(--text-base);
  }

  .node-narrative__kind {
    display: inline-flex;
    align-items: center;
    color: var(--color-text-muted);
  }

  .node-narrative__state,
  .node-narrative__runs,
  .node-narrative__duration {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .node-narrative__duration {
    margin-left: auto;
    color: var(--color-text-muted);
  }

  .node-narrative__waits {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .node-narrative__wait-list {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .node-wait {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-2);
    font-size: var(--text-xs);
  }

  .node-wait__what {
    font-weight: 500;
  }

  .node-wait__fact {
    color: var(--color-text-secondary);
  }

  .node-narrative__detail {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-text-secondary);
    display: flex;
    gap: var(--space-2);
    flex-wrap: wrap;
  }

  .node-narrative__label {
    color: var(--color-text-muted);
    font-size: var(--text-xs);
  }

  .node-narrative__empty {
    padding: var(--space-4);
    border: 1px dashed var(--color-border);
    border-radius: var(--radius-md, 6px);
    font-size: var(--text-sm);
  }

  .node-narrative__empty p {
    margin: 0;
  }

  .node-narrative__section {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .node-narrative__section-title {
    margin: 0;
    font-size: var(--text-sm);
    font-weight: 600;
  }

  .node-narrative__tasks,
  .node-narrative__outline {
    display: flex;
    flex-direction: column;
    gap: 0;
    margin: 0;
    padding: 0;
    list-style: none;
  }

  /* Every child task and outline row closes with the shared 1px rule, including the last. */
  .child-task,
  .child-node {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    width: 100%;
    padding-block: var(--space-2);
    padding-inline: var(--space-2);
    border: 0;
    border-block-end: 1px solid var(--color-border);
    border-radius: 0;
    background-color: transparent;
    color: inherit;
    font-size: var(--text-xs);
    font-family: inherit;
    text-align: left;
    text-decoration: none;
    cursor: pointer;
    transition: background-color var(--duration-fast) var(--ease-standard);
  }

  .child-task:hover,
  .child-node:hover {
    background-color: var(--color-bg-subtle);
  }

  .child-task__glyph,
  .child-node__glyph {
    font-family: var(--font-mono);
    font-weight: bold;
    width: 1.2rem;
    text-align: center;
  }

  .child-task__role,
  .child-node__state {
    color: var(--color-text-secondary);
  }

  /* The task id is one token: it never wraps into a second line of the row. */
  .child-task__id {
    white-space: nowrap;
  }

  /* The facts take the remaining slot and wrap as a group to a second line in a narrow container. */
  .child-task__facts {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    flex: 1 1 14rem;
    min-inline-size: 0;
  }

  /* A fact is one token, so a figure never separates from its unit. */
  .child-task__fact {
    white-space: nowrap;
  }

  .child-task__model,
  .child-task__attempt,
  .child-task__duration,
  .child-task__tokens {
    color: var(--color-text-muted);
  }

  /* The kind is an icon, named by its word and drawn beside the title. */
  .child-node__kind {
    display: inline-flex;
    align-items: center;
    color: var(--color-text-muted);
  }

  .child-task__activity {
    margin-inline-start: auto;
    color: var(--color-text-muted);
  }

  .child-node__title {
    font-weight: 500;
  }

  .child-node__kind {
    font-size: var(--text-xs);
  }
</style>
