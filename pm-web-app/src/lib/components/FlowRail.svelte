<script module lang="ts">
  /** The tone of a node's state bar and its word. */
  export type FlowBar = 'success' | 'running' | 'danger' | 'attention' | 'neutral' | 'not_taken';

  /** The state of a plan node: its glyph, its word and the bar at the node's inline start. */
  export interface FlowRailState {
    /** The UI icon name of the state glyph. */
    glyph: string;
    /** The `StatusLabel` tone of the state word. */
    tone: 'neutral' | 'running' | 'attention' | 'danger' | 'success';
    /** The localized state word. */
    label: string;
    /** The bar the node carries at its inline start. */
    bar: FlowBar;
  }

  /** A called unit shown on a node of the designer's rail. */
  export interface FlowRailCall {
    /** The called unit's name. */
    name: string;
    /** The called unit's workflow icon id. */
    iconId: string;
  }

  /**
   * One node of the flow rail: a state of the designer's structure or a phase of a plan.
   *
   * The rail is the drawing of the flow (design: `components.adoc`, `flow-rail`): a column of
   * nodes joined by a quiet order line with no arrow heads, read-only, drawn with SVG and Svelte
   * markup and no library. Every text is rendered through `{expression}`.
   */
  export interface FlowRailNode {
    /** The stable id the rail tracks the selected and focused node by. */
    id: string;
    /** The node's title (the state id, the phase's name). */
    label: string;
    /** The workflow icon before the title. */
    iconId?: string;
    /** The kind's word, naming the icon where it stands alone (the plan view's kind mark). */
    iconLabel?: string;
    /** The called units (the designer's structure): the unit's icon and name with _Open_. */
    calls?: FlowRailCall[];
    /** A side job: its icon and name. */
    job?: { name: string; iconId: string };
    /** The outcome words in a third row (the designer's structure). */
    outcomes?: string[];
    /** The rule of a finding inside the node's lines: danger border, `✗` and the rule. */
    finding?: string;
    /** The plan node's state: glyph, word and bar. */
    status?: FlowRailState;
    /** The plan node's duration text. */
    duration?: string;
    /** How many leaf tasks the plan node holds. */
    tasks?: number;
    /** Whether the plan node opens one step down (a sub-workflow). */
    opens?: boolean;
    /** The node container's test id. */
    testid?: string;
    /** The node's select control's test id. */
    selectTestid?: string;
  }

  /** A pill above or below the rail (an entry or an exit of the designer's unit). */
  export interface FlowRailPill {
    /** The pill's stable id. */
    id: string;
    /** The pill's visible text (the entry's or exit's name). */
    label: string;
    /** The workflow icon id (`flow-entry` or `flow-exit`). */
    iconId: string;
    /** The pill's accessible name, e.g. "Entry start". */
    accessibleName?: string;
    /** The pill's test id. */
    testid?: string;
  }
</script>

<script lang="ts">
  import { t } from '../i18n';
  import WorkflowIcon from './WorkflowIcon.svelte';
  import Icon from './Icon.svelte';
  import CountBadge from './CountBadge.svelte';

  interface Props {
    /** The nodes of the rail, in the flow's order. */
    nodes: FlowRailNode[];
    /** The drawing's accessible name. */
    label: string;
    /** The entry pills before the nodes. */
    entries?: FlowRailPill[];
    /** The exit pills after the nodes. */
    exits?: FlowRailPill[];
    /** The first-step note under the rail. */
    note?: string;
    /** The id of the selected node (`aria-current="true"`). */
    selectedId?: string | null;
    /** The path of the opened level (the plan view's one step down). */
    path?: string[];
    /** The way back one step, when the rail stands one step down. */
    back?: { label: string; onclick: () => void };
    /** Called when a node is chosen. */
    onSelect?: (node: FlowRailNode) => void;
    /** Called when a call's _Open_ is activated. */
    onOpenCall?: (name: string) => void;
    /** Called when a node opens one step down. */
    onOpenNode?: (node: FlowRailNode) => void;
    /**
     * Whether the names of the nodes, their calls, jobs and outcomes are the identifiers of a
     * unit's own text (the designer), not titles the client wrote: they are then marked as such,
     * and an outcome, whose words are the unit's own, as text the client did not write.
     */
    identifiers?: boolean;
  }

  let {
    nodes,
    label,
    entries = [],
    exits = [],
    note = undefined,
    selectedId = null,
    path = [],
    back = undefined,
    onSelect,
    onOpenCall,
    onOpenNode,
    identifiers = false,
  }: Props = $props();

  /** The mark of an identifier of the unit's text, or nothing. */
  let token = $derived(identifiers ? 'true' : undefined);

  /** The node the keyboard focus rests on; the selected node holds the Tab stop without one. */
  let focusedId = $state<string | null>(null);
  /** The rail's root element, for moving the focus between nodes. */
  let railElement = $state<HTMLDivElement | null>(null);

  /** The node that holds the rail's single Tab stop. */
  let activeId = $derived.by<string | null>(() => {
    if (focusedId !== null && nodes.some((node) => node.id === focusedId)) {
      return focusedId;
    }
    if (selectedId !== null && nodes.some((node) => node.id === selectedId)) {
      return selectedId;
    }
    return nodes[0]?.id ?? null;
  });

  /**
   * @param id the node's id
   * @returns the node's select control, when the node is drawn
   */
  function selectElement(id: string): HTMLElement | null {
    if (!railElement) return null;
    return (
      Array.from(railElement.querySelectorAll<HTMLElement>('[data-node-select]')).find(
        (element) => element.dataset.nodeSelect === id,
      ) ?? null
    );
  }

  /**
   * Moves the keyboard focus to a node of the rail.
   *
   * @param id the node's id
   */
  export function focusNode(id: string): void {
    if (!nodes.some((node) => node.id === id)) return;
    focusedId = id;
    selectElement(id)?.focus();
  }

  /**
   * @param node the node chosen
   */
  function choose(node: FlowRailNode): void {
    onSelect?.(node);
    focusNode(node.id);
  }

  /**
   * Moves the focus between the nodes with the arrow keys, opens a node, or the first unit it
   * calls, with `O`, and goes back one step with Escape.
   *
   * @param event the key press inside the rail
   */
  function onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && back) {
      event.preventDefault();
      back.onclick();
      return;
    }
    const items = nodes;
    if (items.length === 0) return;
    const target = (event.target as HTMLElement | null)?.closest<HTMLElement>('[data-node-select]');
    const currentId = target?.dataset.nodeSelect ?? activeId;
    const index = items.findIndex((node) => node.id === currentId);
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      focusNode(items[Math.min(index + 1, items.length - 1)]?.id ?? items[0].id);
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      focusNode(items[Math.max(index - 1, 0)]?.id ?? items[0].id);
      return;
    }
    if (
      (event.key === 'o' || event.key === 'O') &&
      !event.altKey &&
      !event.ctrlKey &&
      !event.metaKey
    ) {
      // `O` acts on the node whose select control holds the focus; a modified key is never it.
      const focused = (event.target as HTMLElement | null)?.closest<HTMLElement>(
        '[data-node-select]',
      );
      const current = items.find((node) => node.id === focused?.dataset.nodeSelect);
      if (current?.opens && onOpenNode) {
        event.preventDefault();
        onOpenNode(current);
      } else if (current?.calls?.length && onOpenCall) {
        event.preventDefault();
        onOpenCall(current.calls[0].name);
      }
    }
  }

  /**
   * Binds the keyboard handler on the rail's element.
   *
   * @param node the rail's element
   * @returns the cleanup
   */
  function attachKeydown(node: HTMLElement): () => void {
    const listener = (event: KeyboardEvent) => onKeydown(event);
    node.addEventListener('keydown', listener);
    return () => node.removeEventListener('keydown', listener);
  }
</script>

{#snippet nodeHead(node: FlowRailNode)}
  <span class="flow-rail__head">
    {#if node.finding}<span class="flow-rail__finding" aria-hidden="true">✗</span>{/if}
    {#if node.iconId}
      <WorkflowIcon id={node.iconId} size={16} label={node.iconLabel} />
    {/if}
    <span class="flow-rail__label node-title" data-dsl-token={token}>{node.label}</span>
    {#if node.finding}<span class="flow-rail__rule">{node.finding}</span>{/if}
  </span>
  {#if node.status}
    <span class="flow-rail__state">
      <span class="flow-rail__glyph" data-testid="node-state-icon-{node.id}"
        ><Icon name={node.status.glyph} size={16} /></span
      >
      <span class="flow-rail__state-word">{node.status.label}</span>
      {#if node.duration}
        <span class="flow-rail__duration">{node.duration}</span>
      {/if}
    </span>
  {/if}
{/snippet}

<div
  class="flow-rail"
  role="group"
  aria-label={label}
  data-testid="flow-rail"
  bind:this={railElement}
  {@attach attachKeydown}
>
  {#if path.length > 0}
    <div class="flow-rail__path" data-testid="flow-rail-path">
      <span class="flow-rail__path-text">{path.join(' › ')}</span>
      {#if back}
        <button
          type="button"
          class="flow-rail__back"
          data-testid="flow-rail-back"
          onclick={back.onclick}
        >
          {back.label}
        </button>
      {/if}
    </div>
  {/if}

  {#if entries.length > 0}
    <ul class="flow-rail__pills" data-testid="flow-rail-entries">
      {#each entries as pill (pill.id)}
        <li class="flow-rail__pill" data-testid={pill.testid} aria-label={pill.accessibleName}>
          <WorkflowIcon id={pill.iconId} size={16} />
          <span class="flow-rail__pill-label">{pill.label}</span>
        </li>
      {/each}
    </ul>
  {/if}

  <div class="flow-rail__track">
    <svg
      class="flow-rail__line"
      aria-hidden="true"
      viewBox="0 0 2 100"
      preserveAspectRatio="none"
      focusable="false"
    >
      <line x1="1" y1="0" x2="1" y2="100"></line>
    </svg>
    <ol class="flow-rail__nodes">
      {#each nodes as node (node.id)}
        <li
          class="flow-rail__node list-row"
          class:flow-rail__node--selected={selectedId === node.id}
          class:flow-rail__node--finding={Boolean(node.finding)}
          class:flow-rail__node--success={node.status?.bar === 'success'}
          class:flow-rail__node--running={node.status?.bar === 'running'}
          class:flow-rail__node--danger={node.status?.bar === 'danger'}
          class:flow-rail__node--attention={node.status?.bar === 'attention'}
          class:flow-rail__node--neutral={node.status?.bar === 'neutral'}
          class:flow-rail__node--not_taken={node.status?.bar === 'not_taken'}
          data-testid={node.testid ?? `rail-node-${node.id}`}
          data-node-id={node.id}
        >
          {#if onSelect}
            <button
              type="button"
              class="flow-rail__select"
              class:flow-rail__select--selected={selectedId === node.id}
              data-testid={node.selectTestid ?? `rail-select-${node.id}`}
              data-node-select={node.id}
              aria-current={selectedId === node.id ? 'true' : undefined}
              tabindex={activeId === node.id ? 0 : -1}
              onclick={() => choose(node)}
            >
              {@render nodeHead(node)}
            </button>
          {:else}
            <div
              class="flow-rail__select flow-rail__select--static"
              class:flow-rail__select--selected={selectedId === node.id}
              aria-current={selectedId === node.id ? 'true' : undefined}
            >
              {@render nodeHead(node)}
            </div>
          {/if}

          {#if node.calls && node.calls.length > 0}
            {#each node.calls as call, index (`${call.name}:${index}`)}
              <div
                class="flow-rail__call"
                data-dsl-token={token}
                role="group"
                aria-label={$t('designer.flow.call', { unit: call.name })}
              >
                <WorkflowIcon id={call.iconId} size={16} />
                <span class="flow-rail__call-name" data-dsl-token={token}>{call.name}</span>
                {#if onOpenCall}
                  <button
                    type="button"
                    class="flow-rail__open"
                    data-testid={index === 0
                      ? `rail-open-${node.id}-${call.name}`
                      : `rail-open-${node.id}-${call.name}-${index}`}
                    onclick={(event) => {
                      event.stopPropagation();
                      onOpenCall(call.name);
                    }}
                  >
                    {$t('designer.flow.open')}
                  </button>
                {/if}
              </div>
            {/each}
          {/if}

          {#if node.job}
            <div
              class="flow-rail__job"
              data-dsl-token={token}
              role="group"
              aria-label={$t('designer.flow.job', { job: node.job.name })}
            >
              <WorkflowIcon id={node.job.iconId} size={16} />
              <span class="flow-rail__job-name" data-dsl-token={token}>{node.job.name}</span>
            </div>
          {/if}

          {#if node.outcomes && node.outcomes.length > 0}
            <div class="flow-rail__outcomes">
              {#each node.outcomes as outcome, index (index)}
                <span class="flow-rail__outcome" data-dsl-token={token} data-model-text={token}
                  >{outcome}</span
                >
              {/each}
            </div>
          {/if}

          {#if node.tasks !== undefined && node.tasks > 0}
            <div class="flow-rail__tasks" data-testid="node-tasks-{node.id}">
              <CountBadge count={node.tasks} label={$t('plan.node.child_tasks')} />
            </div>
          {/if}

          {#if node.opens && onOpenNode}
            <button
              type="button"
              class="flow-rail__node-open"
              data-testid="open-node-{node.id}"
              onclick={(event) => {
                event.stopPropagation();
                onOpenNode(node);
              }}
            >
              {$t('designer.flow.open')} ›
            </button>
          {/if}
        </li>
      {/each}
    </ol>
  </div>

  {#if exits.length > 0}
    <ul class="flow-rail__pills" data-testid="flow-rail-exits">
      {#each exits as pill (pill.id)}
        <li class="flow-rail__pill" data-testid={pill.testid} aria-label={pill.accessibleName}>
          <WorkflowIcon id={pill.iconId} size={16} />
          <span class="flow-rail__pill-label">{pill.label}</span>
        </li>
      {/each}
    </ul>
  {/if}

  {#if note}
    <p class="flow-rail__note" data-testid="flow-rail-note">{note}</p>
  {/if}
</div>

<style>
  .flow-rail {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .flow-rail__path {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__back {
    border: none;
    background: none;
    padding: var(--space-1) var(--space-2);
    min-block-size: 24px;
    color: var(--color-brand);
    font: inherit;
    cursor: pointer;
  }

  .flow-rail__back:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .flow-rail__pills {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    list-style: none;
    margin: 0;
    padding: 0;
  }

  .flow-rail__pill {
    display: inline-flex;
    align-items: center;
    gap: var(--space-1);
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--color-border-strong);
    border-radius: var(--radius-full);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__track {
    position: relative;
  }

  .flow-rail__line {
    position: absolute;
    inset-block: 0;
    inset-inline-start: var(--space-4);
    inline-size: 2px;
    block-size: 100%;
    pointer-events: none;
  }

  .flow-rail__line line {
    stroke: var(--color-border-strong);
    stroke-width: 1.5;
  }

  .flow-rail__nodes {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    list-style: none;
    margin: 0;
    padding: 0;
  }

  .flow-rail__node {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    padding: var(--space-2);
    background-color: var(--color-bg-surface);
    border: 1.5px solid var(--color-border-strong);
    border-block-end: 1px solid var(--color-border);
    border-inline-start-width: 3px;
    border-inline-start-color: transparent;
    border-radius: var(--radius-md);
  }

  .flow-rail__node--success {
    border-inline-start-color: var(--color-success);
  }

  .flow-rail__node--running {
    border-inline-start-color: var(--color-running);
  }

  .flow-rail__node--danger {
    border-inline-start-color: var(--color-danger);
  }

  .flow-rail__node--attention {
    border-inline-start-color: var(--color-attention);
  }

  .flow-rail__node--neutral {
    border-inline-start-color: var(--color-neutral);
  }

  .flow-rail__node--not_taken {
    border-inline-start-style: dashed;
    border-inline-start-color: var(--color-neutral);
    color: var(--color-text-secondary);
  }

  .flow-rail__node--finding {
    border-color: var(--color-danger);
  }

  .flow-rail__node--selected {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .flow-rail__select {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-1);
    inline-size: 100%;
    padding: 0;
    border: none;
    background: none;
    color: inherit;
    font: inherit;
    text-align: start;
    cursor: pointer;
  }

  .flow-rail__select:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
    border-radius: var(--radius-sm);
  }

  .flow-rail__select--static {
    cursor: default;
  }

  .flow-rail__head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1);
  }

  .flow-rail__label {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono, monospace);
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
  }

  .flow-rail__finding,
  .flow-rail__rule {
    color: var(--color-danger);
  }

  .flow-rail__state {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__glyph {
    display: inline-flex;
  }

  .flow-rail__duration {
    color: var(--color-text-secondary);
  }

  .flow-rail__call,
  .flow-rail__job {
    display: flex;
    align-items: center;
    gap: var(--space-2);
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__call-name {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono, monospace);
  }

  .flow-rail__job-name {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono, monospace);
  }

  .flow-rail__open,
  .flow-rail__node-open {
    border: none;
    background: none;
    padding: var(--space-1) var(--space-2);
    min-block-size: 24px;
    color: var(--color-brand);
    font: inherit;
    cursor: pointer;
  }

  .flow-rail__open:focus-visible,
  .flow-rail__node-open:focus-visible {
    outline: 2px solid transparent;
    box-shadow: var(--focus-ring);
  }

  .flow-rail__open:hover,
  .flow-rail__node-open:hover {
    text-decoration: underline;
  }

  .flow-rail__outcomes {
    display: flex;
    flex-direction: column;
    gap: 2px;
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__outcome {
    overflow-wrap: anywhere;
    font-family: var(--font-mono, monospace);
  }

  .flow-rail__tasks {
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  .flow-rail__node-open {
    align-self: flex-start;
  }

  .flow-rail__note {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-text-secondary);
  }

  @media (max-width: 767px) {
    .flow-rail__back,
    .flow-rail__open,
    .flow-rail__node-open {
      min-block-size: 44px;
      min-inline-size: 44px;
    }

    .flow-rail__select {
      min-block-size: 44px;
    }
  }
</style>
