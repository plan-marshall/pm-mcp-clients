import { describe, it, expect, vi } from 'vitest';
import path from 'node:path';
import { render, screen, within } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import FlowRail, { type FlowRailNode, type FlowRailPill } from './FlowRail.svelte';
import { blockOf, ruleOf, stylesheetOf } from '../test/stylesheet';

/**
 * The fixture is the designer's structure in the first step: two states in text order, the first
 * with a call, a finding and an outcome that carries a transition text, the second with a bare
 * outcome word.
 *
 * @returns the nodes of the rail
 */
function nodes(): FlowRailNode[] {
  return [
    {
      id: 'finalize.review',
      label: 'finalize.review',
      calls: [{ name: 'git.commit_and_push', iconId: 'unit.task' }],
      outcomes: ['done -> finalize.archive-plan'],
      finding: 'INV-FIN-1',
      testid: 'rail-node-finalize.review',
      selectTestid: 'rail-select-finalize.review',
    },
    {
      id: 'finalize.archive-plan',
      label: 'finalize.archive-plan',
      outcomes: ['done'],
      testid: 'rail-node-finalize.archive-plan',
      selectTestid: 'rail-select-finalize.archive-plan',
    },
  ];
}

/** @returns the entry and exit pills of the fixture */
function pills(): { entries: FlowRailPill[]; exits: FlowRailPill[] } {
  return {
    entries: [
      {
        id: 'entry:start',
        label: 'start',
        iconId: 'flow-entry',
        accessibleName: 'Entry start',
        testid: 'rail-entry-start',
      },
    ],
    exits: [
      {
        id: 'exit:merged',
        label: 'merged',
        iconId: 'flow-exit',
        accessibleName: 'Exit merged',
        testid: 'rail-exit-merged',
      },
    ],
  };
}

describe('FlowRail', () => {
  it('draws one node per state in text order with the call icon and Open and the outcome words', () => {
    render(FlowRail, {
      props: { nodes: nodes(), label: 'The flow of Finalize', onOpenCall: vi.fn() },
    });

    const rail = screen.getByRole('group', { name: 'The flow of Finalize' });
    const drawn = within(rail).getAllByTestId(/^rail-node-/);
    expect(drawn.map((element) => element.getAttribute('data-node-id'))).toEqual([
      'finalize.review',
      'finalize.archive-plan',
    ]);

    const first = screen.getByTestId('rail-node-finalize.review');
    expect(first).toHaveTextContent('finalize.review');
    const call = first.querySelector('.flow-rail__call');
    expect(call).not.toBeNull();
    expect(call?.querySelector('[data-workflow-icon="unit.task"]')).not.toBeNull();
    expect(call).toHaveTextContent('git.commit_and_push');
    expect(within(first).getByRole('button', { name: 'Open' })).toBeInTheDocument();
    expect(first).toHaveTextContent('done -> finalize.archive-plan');

    const second = screen.getByTestId('rail-node-finalize.archive-plan');
    expect(second).toHaveTextContent('done');
    expect(second.querySelector('.flow-rail__call')).toBeNull();
    // The states are joined by a quiet order line with no arrow heads.
    expect(rail.querySelector('svg.flow-rail__line line')).not.toBeNull();
    expect(rail.querySelector('marker')).toBeNull();
  });

  it('shows the entry and exit pills with the two new icons', () => {
    const { entries, exits } = pills();
    render(FlowRail, { props: { nodes: nodes(), label: 'The flow of Finalize', entries, exits } });

    const entry = screen.getByTestId('rail-entry-start');
    expect(entry).toHaveTextContent('start');
    expect(entry.querySelector('[data-workflow-icon="flow-entry"]')).not.toBeNull();
    expect(screen.getByTestId('flow-rail-entries')).toContainElement(entry);

    const exit = screen.getByTestId('rail-exit-merged');
    expect(exit).toHaveTextContent('merged');
    expect(exit.querySelector('[data-workflow-icon="flow-exit"]')).not.toBeNull();
    expect(screen.getByTestId('flow-rail-exits')).toContainElement(exit);
  });

  it('marks the identifiers of a unit as its own words where the rail is told so', () => {
    render(FlowRail, {
      props: { nodes: nodes(), label: 'The flow of Finalize', identifiers: true },
    });

    const node = screen.getByTestId('rail-node-finalize.review');
    expect(node.querySelector('.flow-rail__label')).toHaveAttribute('data-dsl-token', 'true');
    expect(node.querySelector('.flow-rail__call-name')).toHaveAttribute('data-dsl-token', 'true');
    expect(node.querySelector('.flow-rail__outcome')).toHaveAttribute('data-dsl-token', 'true');
    expect(node.querySelector('.flow-rail__outcome')).toHaveAttribute('data-model-text', 'true');
    // The accessible name of a call holds the identifier too.
    expect(node.querySelector('.flow-rail__call')).toHaveAttribute('data-dsl-token', 'true');
  });

  it('marks no title of a plan as an identifier', () => {
    render(FlowRail, { props: { nodes: nodes(), label: 'The flow of Finalize' } });

    const node = screen.getByTestId('rail-node-finalize.review');
    expect(node.querySelector('.flow-rail__label')).not.toHaveAttribute('data-dsl-token');
  });

  it('marks a node with a finding by ✗ and the rule, never colour alone', () => {
    render(FlowRail, { props: { nodes: nodes(), label: 'The flow of Finalize' } });

    const marked = screen.getByTestId('rail-node-finalize.review');
    expect(marked).toHaveClass('flow-rail__node--finding');
    expect(marked).toHaveTextContent('✗');
    expect(marked).toHaveTextContent('INV-FIN-1');

    const clean = screen.getByTestId('rail-node-finalize.archive-plan');
    expect(clean).not.toHaveClass('flow-rail__node--finding');
    expect(clean).not.toHaveTextContent('✗');
  });

  it('puts aria-current on the selected node and keeps the focus in the rail when a node is chosen', async () => {
    const user = userEvent.setup();
    const outside = document.createElement('button');
    document.body.appendChild(outside);
    const onSelect = vi.fn((_node: FlowRailNode) => outside.focus());
    render(FlowRail, {
      props: {
        nodes: nodes(),
        label: 'The flow of Finalize',
        selectedId: 'finalize.review',
        onSelect,
      },
    });

    const select = screen.getByTestId('rail-select-finalize.review');
    expect(select).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('rail-select-finalize.archive-plan')).not.toHaveAttribute(
      'aria-current',
    );

    try {
      await user.click(select);
      expect(onSelect).toHaveBeenCalledTimes(1);
      expect(onSelect.mock.calls[0][0].id).toBe('finalize.review');
      expect(select).toHaveFocus();
      expect(screen.getByTestId('flow-rail').contains(document.activeElement)).toBe(true);
    } finally {
      outside.remove();
    }
  });

  it('opens a called unit from Open without selecting the node and writes no address', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    const onSelect = vi.fn();
    const push = vi.spyOn(window.history, 'pushState');
    const replace = vi.spyOn(window.history, 'replaceState');
    try {
      render(FlowRail, {
        props: { nodes: nodes(), label: 'The flow of Finalize', onOpenCall, onSelect },
      });

      await user.click(screen.getByTestId('rail-open-finalize.review-git.commit_and_push'));
      expect(onOpenCall).toHaveBeenCalledTimes(1);
      expect(onOpenCall.mock.calls[0][0]).toBe('git.commit_and_push');
      expect(onSelect).not.toHaveBeenCalled();
      expect(push).not.toHaveBeenCalled();
      expect(replace).not.toHaveBeenCalled();
    } finally {
      push.mockRestore();
      replace.mockRestore();
    }
  });

  it('moves between the nodes with the arrow keys', async () => {
    const user = userEvent.setup();
    render(FlowRail, {
      props: {
        nodes: nodes(),
        label: 'The flow of Finalize',
        selectedId: 'finalize.review',
        onSelect: vi.fn(),
      },
    });

    await user.tab();
    expect(screen.getByTestId('rail-select-finalize.review')).toHaveFocus();
    await user.keyboard('{ArrowDown}');
    expect(screen.getByTestId('rail-select-finalize.archive-plan')).toHaveFocus();
    await user.keyboard('{ArrowUp}');
    expect(screen.getByTestId('rail-select-finalize.review')).toHaveFocus();
  });

  it('shows a plan node with its state glyph and word, duration, task count and the way one step down', async () => {
    const user = userEvent.setup();
    const onOpenNode = vi.fn();
    const planNodes: FlowRailNode[] = [
      {
        id: 'execute',
        label: 'execute',
        iconId: 'phase.execute',
        status: { glyph: 'act.start', tone: 'running', label: 'running', bar: 'running' },
        duration: '25 min',
        tasks: 2,
        opens: true,
        testid: 'node-execute',
        selectTestid: 'select-node-execute',
      },
    ];
    render(FlowRail, {
      props: {
        nodes: planNodes,
        label: 'The flow of fix-relay',
        path: ['fix-relay', 'execute'],
        back: { label: 'Back to fix-relay', onclick: vi.fn() },
        onOpenNode,
      },
    });

    const node = screen.getByTestId('node-execute');
    expect(node).toHaveClass('list-row');
    expect(node).toHaveClass('flow-rail__node--running');
    expect(node).toHaveTextContent('execute');
    expect(node).toHaveTextContent('running');
    expect(node).toHaveTextContent('25 min');
    expect(screen.getByTestId('node-tasks-execute')).toHaveTextContent('2 tasks');
    const glyph = screen.getByTestId('node-state-icon-execute');
    expect(glyph.querySelector('[data-icon="act.start"]')).not.toBeNull();
    expect(screen.getByTestId('flow-rail-path')).toHaveTextContent('fix-relay › execute');
    expect(screen.getByTestId('flow-rail-back')).toHaveTextContent('Back to fix-relay');

    await user.click(screen.getByTestId('open-node-execute'));
    expect(onOpenNode).toHaveBeenCalledTimes(1);
    expect(onOpenNode.mock.calls[0][0].id).toBe('execute');
  });

  it('gives the call and job label to a role that takes a name, never a bare label on a div', () => {
    const { container } = render(FlowRail, {
      props: {
        nodes: [
          {
            id: 'finalize.review',
            label: 'finalize.review',
            calls: [{ name: 'git.commit_and_push', iconId: 'unit.task' }],
            job: { name: 'project.run-step', iconId: 'unit.task' },
            testid: 'rail-node-finalize.review',
          },
        ],
        label: 'The flow of Finalize',
        onOpenCall: vi.fn(),
      },
    });

    const call = container.querySelector('.flow-rail__call') as HTMLElement;
    const job = container.querySelector('.flow-rail__job') as HTMLElement;
    expect(call).toHaveAttribute('role', 'group');
    expect(call).toHaveAccessibleName('Calls git.commit_and_push');
    expect(job).toHaveAttribute('role', 'group');
    expect(job).toHaveAccessibleName('Runs the job project.run-step');

    for (const element of Array.from(container.querySelectorAll('div[aria-label]'))) {
      expect(['', 'generic']).not.toContain(element.getAttribute('role') ?? '');
    }
  });

  it('keeps the rail node frames closed on the line side (WR2-367)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'FlowRail.svelte'));
    const node = ruleOf(stylesheet, '.flow-rail__node');
    expect(node).toMatch(/border-inline-start-color:\s*var\(--color-border-strong\);/);
    expect(node).not.toMatch(/border-inline-start-color:\s*transparent;/);
  });

  it('draws the open and back acts in the text colour, never brand violet (WR2-304)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'FlowRail.svelte'));
    expect(blockOf(stylesheet, '.flow-rail__open,')).toMatch(
      /color:\s*var\(--color-text-secondary\);/,
    );
    expect(ruleOf(stylesheet, '.flow-rail__back')).toMatch(
      /color:\s*var\(--color-text-secondary\);/,
    );
    expect(stylesheet).not.toMatch(/var\(--color-brand\)/);
  });

  it('wraps a long unbroken dotted id in the label, call name, job name and outcome', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'FlowRail.svelte'));
    for (const selector of [
      '.flow-rail__label',
      '.flow-rail__call-name',
      '.flow-rail__job-name',
      '.flow-rail__outcome',
    ]) {
      expect(ruleOf(stylesheet, selector), selector).toMatch(
        /overflow-wrap:\s*(anywhere|break-word)\s*;/,
      );
    }
  });

  it('renders static nodes without select buttons or Open controls when no callback is given', () => {
    render(FlowRail, { props: { nodes: nodes(), label: 'The flow of Finalize' } });

    const first = screen.getByTestId('rail-node-finalize.review');
    expect(first.querySelector('button')).toBeNull();
    expect(first.querySelector('[data-node-select]')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Open' })).toBeNull();
    expect(screen.queryByTestId('rail-select-finalize.review')).toBeNull();
  });

  it('renders repeated calls with distinct keys and rows', () => {
    const nodesWithCalls: FlowRailNode[] = [
      {
        id: 'finalize.review',
        label: 'finalize.review',
        calls: [
          { name: 'epic', iconId: 'unit.epic' },
          { name: 'epic', iconId: 'unit.epic' },
        ],
        testid: 'rail-node-finalize.review',
      },
    ];
    render(FlowRail, {
      props: {
        nodes: nodesWithCalls,
        label: 'The flow of Finalize',
        onSelect: vi.fn(),
        onOpenCall: vi.fn(),
      },
    });

    const node = screen.getByTestId('rail-node-finalize.review');
    expect(node.querySelectorAll('.flow-rail__call')).toHaveLength(2);
    expect(within(node).getAllByRole('button', { name: 'Open' })).toHaveLength(2);
  });

  it('opens a node one step down with O and leaves a modified O to the switch', async () => {
    const user = userEvent.setup();
    const onOpenNode = vi.fn();
    render(FlowRail, {
      props: {
        nodes: [
          {
            id: 'execute',
            label: 'execute',
            opens: true,
            testid: 'node-execute',
            selectTestid: 'select-node-execute',
          },
        ],
        label: 'The flow of fix-relay',
        onSelect: vi.fn(),
        onOpenNode,
      },
    });

    const select = screen.getByTestId('select-node-execute');
    select.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(onOpenNode).not.toHaveBeenCalled();

    await user.keyboard('o');
    expect(onOpenNode).toHaveBeenCalledTimes(1);
    expect(onOpenNode.mock.calls[0][0].id).toBe('execute');
  });

  it('opens the first unit a node calls with O, and leaves a modified O to the switch (WC-195)', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    render(FlowRail, {
      props: {
        nodes: [
          {
            id: 'finalize.review',
            label: 'finalize.review',
            calls: [
              { name: 'epic', iconId: 'unit.epic' },
              { name: 'git.commit_and_push', iconId: 'unit.git' },
            ],
            selectTestid: 'select-review',
          },
          { id: 'finalize.done', label: 'finalize.done', selectTestid: 'select-done' },
        ],
        label: 'The flow of Finalize',
        onSelect: vi.fn(),
        onOpenCall,
      },
    });

    screen.getByTestId('select-done').focus();
    await user.keyboard('o');
    screen.getByTestId('select-review').focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(onOpenCall).not.toHaveBeenCalled();

    await user.keyboard('o');
    expect(onOpenCall).toHaveBeenCalledExactlyOnceWith('epic');
  });
});
