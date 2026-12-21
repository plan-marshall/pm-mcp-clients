import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import OutlineTree, { type OutlineTreeRow } from './OutlineTree.svelte';

/**
 * The fixture mirrors the designer's structure: the unit, its entry, a state with a call and two
 * outcomes (one a bare word, one a `word -> target` text) and its exit.
 *
 * @returns the rows of the tree
 */
function rows(): OutlineTreeRow[] {
  return [
    {
      id: 'unit:phase-6-finalize',
      label: 'Finalize',
      iconId: 'phase.finalize',
      secondary: 'subworkflow',
      testid: 'outline-unit',
      children: [
        { id: 'entry:start', label: 'start', iconId: 'flow-entry', testid: 'outline-entry-start' },
        {
          id: 'state:finalize.review',
          label: 'finalize.review',
          line: 9,
          testid: 'outline-state-finalize.review',
          children: [
            {
              id: 'call:finalize.review:git.commit_and_push',
              label: 'git.commit_and_push',
              iconId: 'unit.task',
              link: true,
              testid: 'outline-call-finalize.review-git.commit_and_push',
            },
            {
              id: 'outcome:finalize.review:0',
              label: 'done',
              testid: 'outline-outcome-finalize.review-0',
            },
            {
              id: 'outcome:finalize.review:1',
              label: 'done -> finalize.archive-plan',
              testid: 'outline-outcome-finalize.review-1',
            },
          ],
        },
        { id: 'exit:merged', label: 'merged', iconId: 'flow-exit', testid: 'outline-exit-merged' },
      ],
    },
  ];
}

describe('OutlineTree', () => {
  it('renders a tree whose treeitem rows carry their level and expanded state', () => {
    render(OutlineTree, { props: { rows: rows(), label: 'Structure' } });

    const tree = screen.getByRole('tree', { name: 'Structure' });
    expect(tree).toBeInTheDocument();

    const unit = screen.getByTestId('outline-unit');
    expect(unit).toHaveAttribute('role', 'treeitem');
    expect(unit).toHaveAttribute('aria-level', '1');
    expect(unit).toHaveAttribute('aria-expanded', 'true');

    const state = screen.getByTestId('outline-state-finalize.review');
    expect(state).toHaveAttribute('role', 'treeitem');
    expect(state).toHaveAttribute('aria-level', '2');
    expect(state).toHaveAttribute('aria-expanded', 'true');

    const call = screen.getByTestId('outline-call-finalize.review-git.commit_and_push');
    expect(call).toHaveAttribute('role', 'treeitem');
    expect(call).toHaveAttribute('aria-level', '3');
    expect(call).not.toHaveAttribute('aria-expanded');
  });

  it('names a parent row by its own label and never by its subtree text', () => {
    render(OutlineTree, { props: { rows: rows(), label: 'Structure' } });

    const unit = screen.getByTestId('outline-unit');
    expect(unit).toHaveAccessibleName('Finalize');
    expect(unit.getAttribute('aria-labelledby')).toBeTruthy();
    expect(document.getElementById(unit.getAttribute('aria-labelledby') as string)).toBeTruthy();

    const entry = screen.getByTestId('outline-entry-start');
    expect(entry).toHaveAccessibleName('start');

    const call = screen.getByTestId('outline-call-finalize.review-git.commit_and_push');
    expect(call).toHaveAccessibleName('git.commit_and_push');
  });

  it('gives the whole tree one Tab stop and moves the focus with the arrow keys, Home and End', async () => {
    const user = userEvent.setup();
    const { container } = render(OutlineTree, {
      props: { rows: rows(), label: 'Structure', selectedId: 'state:finalize.review' },
    });

    expect(container.querySelectorAll('[tabindex="0"]')).toHaveLength(1);
    expect(screen.getByTestId('outline-state-finalize.review')).toHaveAttribute('tabindex', '0');

    await user.tab();
    expect(screen.getByTestId('outline-state-finalize.review')).toHaveFocus();

    await user.keyboard('{ArrowDown}');
    expect(screen.getByTestId('outline-call-finalize.review-git.commit_and_push')).toHaveFocus();
    expect(container.querySelectorAll('[tabindex="0"]')).toHaveLength(1);

    await user.keyboard('{ArrowUp}');
    expect(screen.getByTestId('outline-state-finalize.review')).toHaveFocus();

    await user.keyboard('{End}');
    expect(screen.getByTestId('outline-exit-merged')).toHaveFocus();

    await user.keyboard('{Home}');
    expect(screen.getByTestId('outline-unit')).toHaveFocus();

    await user.keyboard('{ArrowDown}');
    expect(screen.getByTestId('outline-entry-start')).toHaveFocus();
  });

  it('opens and closes a row with ArrowRight and ArrowLeft and walks between a row and its children', async () => {
    const user = userEvent.setup();
    render(OutlineTree, { props: { rows: rows(), label: 'Structure' } });

    await user.tab();
    const unit = screen.getByTestId('outline-unit');
    expect(unit).toHaveFocus();

    await user.keyboard('{ArrowLeft}');
    expect(unit).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByTestId('outline-entry-start')).toBeNull();

    await user.keyboard('{ArrowRight}');
    expect(unit).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('outline-entry-start')).toBeInTheDocument();

    await user.keyboard('{ArrowRight}');
    expect(screen.getByTestId('outline-entry-start')).toHaveFocus();

    await user.keyboard('{ArrowLeft}');
    expect(unit).toHaveFocus();
  });

  it('ignores modified keys so Alt+ArrowLeft and Alt+O reach the browser or the view switch', async () => {
    const user = userEvent.setup();
    render(OutlineTree, { props: { rows: rows(), label: 'Structure' } });

    await user.tab();
    const unit = screen.getByTestId('outline-unit');
    expect(unit).toHaveFocus();

    await user.keyboard('{Alt>}{ArrowLeft}{/Alt}');
    expect(unit).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('outline-entry-start')).toBeInTheDocument();

    await user.keyboard('{Alt>}o{/Alt}');
    expect(unit).toHaveAttribute('aria-expanded', 'true');
  });

  it('moves the roving focus to the row whose chevron was clicked without choosing it', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(OutlineTree, {
      props: { rows: rows(), label: 'Structure', onSelect },
    });

    const unit = screen.getByTestId('outline-unit');
    const chevron = unit.querySelector(
      ':scope > .outline-tree__row > .outline-tree__chevron',
    ) as HTMLElement;
    await user.click(chevron);

    expect(unit).toHaveAttribute('aria-expanded', 'false');
    expect(unit).toHaveFocus();
    expect(onSelect).not.toHaveBeenCalled();
  });

  it('activates a call link with Enter and writes no address', async () => {
    const user = userEvent.setup();
    const onActivate = vi.fn();
    const onSelect = vi.fn();
    const push = vi.spyOn(window.history, 'pushState');
    const replace = vi.spyOn(window.history, 'replaceState');
    try {
      render(OutlineTree, {
        props: { rows: rows(), label: 'Structure', onActivate, onSelect },
      });

      await user.tab();
      await user.keyboard('{ArrowDown}{ArrowDown}{ArrowDown}');
      const call = screen.getByTestId('outline-call-finalize.review-git.commit_and_push');
      expect(call).toHaveFocus();

      await user.keyboard('{Enter}');
      expect(onActivate).toHaveBeenCalledTimes(1);
      expect(onActivate.mock.calls[0][0].label).toBe('git.commit_and_push');
      expect(onSelect).not.toHaveBeenCalled();
      expect(push).not.toHaveBeenCalled();
      expect(replace).not.toHaveBeenCalled();
    } finally {
      push.mockRestore();
      replace.mockRestore();
    }
  });

  it('shows an entry and an outcome as plain rows with no link, whether the outcome is a word or a transition text', () => {
    render(OutlineTree, { props: { rows: rows(), label: 'Structure' } });

    const entry = screen.getByTestId('outline-entry-start');
    const bareOutcome = screen.getByTestId('outline-outcome-finalize.review-0');
    const textOutcome = screen.getByTestId('outline-outcome-finalize.review-1');

    for (const row of [entry, bareOutcome, textOutcome]) {
      expect(row).toHaveAttribute('role', 'treeitem');
      expect(row.querySelector('a')).toBeNull();
      expect(row.querySelector('[role="link"]')).toBeNull();
      expect(row.querySelector('button')).toBeNull();
      expect(row).toHaveAttribute('tabindex', '-1');
    }
    expect(entry).toHaveTextContent('start');
    expect(bareOutcome).toHaveTextContent('done');
    expect(textOutcome).toHaveTextContent('done -> finalize.archive-plan');
  });

  it('marks the selected row with aria-current and keeps the focus in the tree when a node is chosen', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(OutlineTree, {
      props: {
        rows: rows(),
        label: 'Structure',
        selectedId: 'state:finalize.review',
        onSelect,
      },
    });

    const state = screen.getByTestId('outline-state-finalize.review');
    expect(state).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('outline-unit')).not.toHaveAttribute('aria-current');

    await user.click(state);
    expect(onSelect).toHaveBeenCalledTimes(1);
    expect(onSelect.mock.calls[0][0].id).toBe('state:finalize.review');
    expect(state).toHaveFocus();
  });

  it('shows a status word through the app StatusLabel', () => {
    const { container } = render(OutlineTree, {
      props: {
        rows: [
          {
            id: 'phase-1-init',
            label: 'init',
            status: { tone: 'running', label: 'running' },
            testid: 'outline-phase-init',
          },
        ],
        label: 'Process',
      },
    });

    const row = screen.getByTestId('outline-phase-init');
    expect(row.querySelector('.status-label')).not.toBeNull();
    expect(row).toHaveTextContent('running');
    expect(container.querySelector('.outline-tree')).not.toBeNull();
  });
});
