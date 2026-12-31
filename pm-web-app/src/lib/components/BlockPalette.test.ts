import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import BlockPalette from './BlockPalette.svelte';
import type { WorkflowCatalogue } from '../api/client';
import { loadMessages } from '../../test/catalogue-fixture';

const catalogue: WorkflowCatalogue = {
  scope: 'pm-mcp-clients',
  runtime_version: '0.9.0',
  digest: 'sha256:cat',
  blocks: [
    {
      kind: 'keyword',
      name: 'state',
      summary: 'A state of the unit.',
      template: 'state <name>',
      parameters: [],
      constraints: [],
      outcomes: [],
      used_in: ['any unit body'],
      compiled_only: false,
    },
    {
      kind: 'keyword',
      name: 'call',
      summary: 'A call of another unit.',
      template: 'call <unit>',
      parameters: [],
      constraints: [],
      outcomes: [],
      used_in: ['any unit body'],
      compiled_only: false,
    },
    {
      kind: 'link_relation',
      name: 'calls',
      summary: 'A link relation of the unit.',
      template: 'link calls',
      parameters: [],
      constraints: [],
      outcomes: [],
      used_in: ['the link clause'],
      compiled_only: false,
    },
    {
      kind: 'sub_workflow',
      name: 'git.commit_and_push',
      summary: 'Commits the changes and pushes the branch.',
      template: 'call git.commit_and_push entry commit',
      parameters: ['message_mode enum'],
      constraints: ['a push remote'],
      outcomes: ['done (success)', 'stepped_out'],
      used_in: ['the call clause of a state'],
      compiled_only: false,
    },
  ],
};

const commitBlock = catalogue.blocks.find((block) => block.name === 'git.commit_and_push')!;

describe('BlockPalette component', () => {
  it('groups the blocks by kind and counts each group', () => {
    render(BlockPalette, { props: { catalogue } });

    expect(screen.getByTestId('block-group-keyword')).toHaveTextContent('keywords and clauses');
    expect(screen.getByTestId('block-group-sub_workflow')).toHaveTextContent('sub-workflows');
    expect(screen.getByTestId('block-select-state')).toBeInTheDocument();
    expect(screen.getByTestId('blocks-scope')).toHaveTextContent(
      'Building blocks of pm-mcp-clients',
    );
  });

  it('filters the blocks by the search query and reports no match', async () => {
    render(BlockPalette, { props: { catalogue } });

    await fireEvent.input(screen.getByTestId('blocks-search'), { target: { value: 'commit' } });
    expect(screen.getByTestId('block-select-git.commit_and_push')).toBeInTheDocument();
    expect(screen.queryByTestId('block-select-state')).not.toBeInTheDocument();

    await fireEvent.input(screen.getByTestId('blocks-search'), { target: { value: 'zzz' } });
    expect(screen.getByTestId('blocks-no-match')).toHaveTextContent('Nothing matches "zzz".');
  });

  it('calls onInsert with the block when Insert is clicked', async () => {
    const onInsert = vi.fn();
    render(BlockPalette, { props: { catalogue, onInsert } });

    await fireEvent.click(screen.getByTestId('block-insert-git.commit_and_push'));

    expect(onInsert).toHaveBeenCalledTimes(1);
    expect(onInsert.mock.calls[0][0].name).toBe('git.commit_and_push');
  });

  it('shows the detail of a selected block with its template', async () => {
    const onSelect = vi.fn();
    render(BlockPalette, { props: { catalogue, onSelect } });

    await fireEvent.click(screen.getByTestId('block-select-git.commit_and_push'));

    expect(onSelect).toHaveBeenCalledWith(commitBlock);
    expect(screen.queryByTestId('block-detail')).not.toBeInTheDocument();
  });

  it('names each Insert with its block, so two rows are told apart', () => {
    render(BlockPalette, { props: { catalogue } });

    expect(screen.getByTestId('block-insert-state')).toHaveAccessibleName('Insert state');
    expect(screen.getByTestId('block-insert-git.commit_and_push')).toHaveAccessibleName(
      'Insert git.commit_and_push',
    );
  });

  it('scopes arrow-key focus to the group when two kinds share a block name', async () => {
    const duplicateCatalogue: WorkflowCatalogue = {
      ...catalogue,
      blocks: [
        ...catalogue.blocks,
        { ...commitBlock, kind: 'role', name: 'state', summary: 'A role named state.' },
      ],
    };
    render(BlockPalette, { props: { catalogue: duplicateCatalogue } });
    const roleGroup = screen.getByTestId('block-group-role');
    const roleButton = within(roleGroup).getByTestId('block-select-state');
    const roleList = roleGroup.querySelector('ul') as HTMLElement;

    roleButton.focus();
    await fireEvent.keyDown(roleList, { key: 'Home' });

    await waitFor(() => expect(roleButton).toHaveFocus());
  });

  it("names the selected block's Insert with the block too", () => {
    render(BlockPalette, { props: { catalogue, selected: commitBlock } });

    expect(screen.getByTestId('block-detail-insert')).toHaveAccessibleName(
      'Insert git.commit_and_push',
    );
  });

  it('shows an EmptyState with the none sentence and no search field when no block is installed', () => {
    render(BlockPalette, { props: { catalogue: { ...catalogue, blocks: [] } } });

    const empty = screen.getByTestId('blocks-none');
    expect(empty).toHaveTextContent('No building blocks are installed.');
    expect(screen.queryByTestId('blocks-search')).toBeNull();
    expect(screen.queryByTestId('blocks-no-match')).toBeNull();
  });

  it('pins the German texts of the empty catalogue key', () => {
    const de = loadMessages('de');
    expect(de['designer.blocks.none']).toBe('Es sind keine Bausteine installiert.');
    expect(loadMessages('en')['designer.blocks.none']).toBe('No building blocks are installed.');
  });

  it('marks the selected block as pressed and the others as not', () => {
    render(BlockPalette, { props: { catalogue, selected: commitBlock } });

    expect(screen.getByTestId('block-select-git.commit_and_push')).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    expect(screen.getByTestId('block-select-state')).toHaveAttribute('aria-pressed', 'false');
  });

  it('closes the groups without a match and names the link_relation group by its own word', async () => {
    render(BlockPalette, { props: { catalogue } });

    expect(screen.getByTestId('block-group-link_relation')).toHaveTextContent('links');
    expect(screen.getByTestId('block-group-link_relation')).not.toHaveTextContent('parameters');
    expect(screen.getByTestId('block-group-keyword')).toHaveAttribute('data-expanded', 'true');

    await fireEvent.input(screen.getByTestId('blocks-search'), { target: { value: 'commit' } });

    expect(screen.getByTestId('block-group-keyword')).toHaveAttribute('data-expanded', 'false');
    expect(screen.getByTestId('block-group-link_relation')).toHaveAttribute(
      'data-expanded',
      'false',
    );
    expect(screen.getByTestId('block-group-sub_workflow')).toHaveAttribute('data-expanded', 'true');
    expect(screen.getByTestId('block-select-git.commit_and_push')).toBeInTheDocument();
    expect(screen.queryByTestId('block-select-state')).not.toBeInTheDocument();

    await fireEvent.input(screen.getByTestId('blocks-search'), { target: { value: '' } });
    const toggle = screen.getByTestId('block-group-toggle-keyword');
    expect(toggle).toHaveAttribute('tabindex', '-1');
    await fireEvent.click(toggle);
    expect(screen.getByTestId('block-group-keyword')).toHaveAttribute('data-expanded', 'false');
    const closedToggle = screen.getByTestId('block-group-toggle-keyword');
    expect(closedToggle).toHaveAttribute('tabindex', '0');
    await fireEvent.keyDown(closedToggle, { key: 'ArrowRight' });
    await waitFor(() => expect(screen.getByTestId('block-select-state')).toHaveFocus());
  });

  it('draws the block rows with the flat-list rule markup', () => {
    render(BlockPalette, { props: { catalogue } });

    const item = screen.getByTestId('block-select-state').closest('li');
    expect(item).not.toBeNull();
    expect(item).toHaveClass('list-row');
    expect(item?.parentElement).toHaveClass('list-rows');
    expect(within(item as HTMLElement).getByTestId('block-insert-state')).toBeInTheDocument();
  });

  it('gives each list one Tab stop and moves inside it with the arrow keys', async () => {
    const user = userEvent.setup();
    render(BlockPalette, { props: { catalogue } });

    const state = screen.getByTestId('block-select-state');
    const call = screen.getByTestId('block-select-call');
    const link = screen.getByTestId('block-select-calls');
    const commit = screen.getByTestId('block-select-git.commit_and_push');
    expect(state).toHaveAttribute('tabindex', '0');
    expect(call).toHaveAttribute('tabindex', '-1');
    expect(screen.getByTestId('block-insert-state')).toHaveAttribute('tabindex', '-1');
    expect(commit).toHaveAttribute('tabindex', '0');

    const search = screen.getByTestId('blocks-search');
    search.focus();
    await user.tab();
    expect(state).toHaveFocus();
    await user.tab();
    expect(link).toHaveFocus();
    await user.tab();
    expect(commit).toHaveFocus();

    state.focus();
    await user.keyboard('{ArrowDown}');
    expect(call).toHaveFocus();
    expect(call).toHaveAttribute('tabindex', '0');
    expect(state).toHaveAttribute('tabindex', '-1');
    await user.keyboard('{ArrowUp}');
    expect(state).toHaveFocus();
  });

  it('leaves every group as it was when a list is left with ArrowLeft during a search (WC-194)', async () => {
    render(BlockPalette, { props: { catalogue } });
    const search = screen.getByTestId('blocks-search');
    await fireEvent.input(search, { target: { value: 'commit' } });

    await fireEvent.keyDown(screen.getByTestId('block-select-git.commit_and_push'), {
      key: 'ArrowLeft',
    });
    await waitFor(() =>
      expect(screen.getByTestId('block-group-toggle-sub_workflow')).toHaveFocus(),
    );
    await fireEvent.input(search, { target: { value: '' } });

    expect(screen.getByTestId('block-group-sub_workflow')).toHaveAttribute('data-expanded', 'true');
  });

  it('offers no toggle of a group while the search decides which are open (WC-194)', async () => {
    render(BlockPalette, { props: { catalogue } });
    const search = screen.getByTestId('blocks-search');
    const toggle = screen.getByTestId('block-group-toggle-sub_workflow');
    expect(toggle).not.toHaveAttribute('aria-disabled');

    await fireEvent.input(search, { target: { value: 'commit' } });
    expect(toggle).toHaveAttribute('aria-disabled', 'true');
    await fireEvent.click(toggle);
    await fireEvent.input(search, { target: { value: '' } });

    expect(toggle).not.toHaveAttribute('aria-disabled');
    expect(screen.getByTestId('block-group-sub_workflow')).toHaveAttribute('data-expanded', 'true');
  });

  it('lists a parameter that the catalogue names twice twice', () => {
    const repeated = { ...commitBlock, parameters: ['mode enum', 'mode enum'] };
    render(BlockPalette, { props: { catalogue, selected: repeated } });

    expect(within(screen.getByTestId('block-detail')).getAllByText('mode enum')).toHaveLength(2);
  });
});
