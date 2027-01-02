import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import userEvent from '@testing-library/user-event';
import path from 'node:path';
import { tick } from 'svelte';
import { get } from 'svelte/store';
import ProcessDesigner from './ProcessDesigner.svelte';
import { apiClient } from '../api/client';
import { ClientError } from '../api/errors';
import type { WorkflowCatalogue, WorkflowUnit, WorkflowValidationResult } from '../api/client';
import { workflowIconUrl } from '../icons/workflowIcons';
import { runtimeStore } from '../stores/runtime';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { rulesOf, styleOf } from '../../test/templateStyle';
import { blockOf, ruleOf, stylesheetOf, withoutBlocks } from '../test/stylesheet';
import { allowDictation, microphoneOf } from '../test/voice';
import { CORE_EXAMPLE, coreRefusal } from '../../test/coreFrontmatter';

const finalizeText = [
  '---',
  'name: Finalize',
  'description: A unit of the test.',
  'type: subworkflow',
  'icon: phase.finalize',
  'entry: start',
  'exit: merged',
  'modification_date: 2026-10-14',
  'version: 1.0.0',
  'author: Oliver Wolff',
  '---',
  'workflow phase-6-finalize version 5 format 1',
  'state finalize.review',
  '  done -> finalize.archive-plan',
  '',
].join('\n');

/** The compiled default of the finalize phase, in core's frontmatter grammar. */
const defaultFinalizeText = finalizeText
  .replace('icon: phase.finalize', 'icon: workflow.default')
  .replace('version: 1.0.0', 'version: 0.9.0')
  .replace('author: Oliver Wolff', 'author: plan-marshall');

const units: WorkflowUnit[] = [
  {
    name: 'phase-6-finalize',
    group: 'project_owned',
    level_in_force: 'project',
    frontmatter: {
      display_name: 'Finalize',
      description: 'Settles the plan.',
      type: 'subworkflow',
      icon: 'phase.finalize',
      entries: ['start'],
      exits: ['merged'],
      author: 'Oliver Wolff',
      release: '0.9.0',
      signed: false,
    },
    levels: [
      { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
      { level: 'machine', text: finalizeText, revision: 3, digest: 'sha256:pf6-m3' },
    ],
  },
  {
    name: 'epic',
    group: 'compiled_only',
    level_in_force: 'default',
    levels: [
      {
        level: 'default',
        text: 'workflow epic version 1 format 1',
        revision: 1,
        digest: 'sha256:epic',
      },
    ],
  },
];

const catalogue: WorkflowCatalogue = {
  scope: 'pm-mcp-clients',
  runtime_version: '0.9.0',
  digest: 'sha256:cat',
  blocks: [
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

const validResult: WorkflowValidationResult = {
  valid: true,
  stages: [
    { name: 'parse', status: 'passed' },
    { name: 'rules', status: 'passed' },
    { name: 'invariants', status: 'passed' },
    { name: 'composition', status: 'passed' },
  ],
  findings: [],
  structure: {
    display_name: 'Finalize',
    entries: ['start'],
    exits: ['merged'],
    states: [
      {
        id: 'finalize.review',
        kind: 'state',
        outcomes: ['done -> finalize.archive-plan'],
        calls: [],
      },
    ],
  },
  composed: {
    plan_id: 'plan',
    title: 'If a plan started now',
    project: { project_id: 'pm-mcp-clients' },
    current_phase: 'execute',
    phase_state: 'planned',
    needs_operator: false,
    instance_version: 1,
    tokens_so_far: {
      total: 0,
      input: 0,
      output: 0,
      floor: false,
      tasks_total: 0,
      tasks_measured: 0,
      none_yet: true,
      not_measured: false,
    },
    nodes: [
      {
        node_id: 'phase-1-init',
        title: 'phase-1-init',
        kind: 'phase',
        state: 'planned',
        run_count: 1,
        current_run: 1,
        duration_seconds: 0,
        sub_nodes: [],
        leaf_tasks: [],
      },
    ],
    current_position_path: [],
    duration_seconds: 0,
  },
};

/** Opens the designer on the outline view: the stored choice the Flow / Outline switch remembers. */
function useOutlineView(): void {
  window.localStorage.setItem('pm_flow_view', 'outline');
}

/**
 * Opens a unit row's menu.
 *
 * @param name the unit's name
 */
async function openUnitMenu(name: string): Promise<void> {
  await fireEvent.click(screen.getByTestId(`unit-menu-${name}`));
}

/**
 * Chooses one act from a unit row's menu.
 *
 * @param name the unit's name
 * @param act the act's id fragment (open, copy, read, remove)
 */
async function chooseUnitAct(name: string, act: string): Promise<void> {
  await openUnitMenu(name);
  await fireEvent.click(await screen.findByTestId(`action-unit-${act}-${name}`));
}

/** Opens the left panel's About tab, where the frontmatter panel lives. */
async function openAboutTab(): Promise<void> {
  await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
}

describe('ProcessDesigner view', () => {
  beforeEach(() => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
      catalogue_digest: 'sha256:pm-mcp-clients-r2',
      author: 'Oliver Wolff',
      release: '0.9.0',
      digest: 'sha256:placed',
    });
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
    });
  });

  it('renders the title and opens the first installed unit in the editor', async () => {
    render(ProcessDesigner);

    expect(screen.getByTestId('designer-title')).toHaveTextContent('Process designer');

    await waitFor(() => {
      expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    });
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      "checked against this machine's projects",
    );
  });

  it('renders plain unit labels reactively when a non-empty cached catalogue is replaced with unit keys', async () => {
    const baseMessages = loadMessages('en');
    const withoutUnitKeys = Object.fromEntries(
      Object.entries(baseMessages).filter(([key]) => !key.startsWith('unit.')),
    );
    messagesStore.set(withoutUnitKeys);
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      units[0],
      { ...units[0], name: 'landing.pull-request' },
    ]);

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByTestId('designer-unit').textContent).not.toContain('Finalize');
    expect(screen.getByTestId('unit-row-landing.pull-request').textContent).not.toContain(
      'Pull request',
    );

    messagesStore.set(baseMessages);

    await waitFor(() => {
      expect(screen.getByTestId('designer-unit')).toHaveTextContent('Finalize');
      expect(screen.getByTestId('unit-row-landing.pull-request')).toHaveTextContent('Pull request');
    });
  });

  it('shows the unit icon in the installed list and the selected header', async () => {
    render(ProcessDesigner);

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const rowIcon = screen.getByTestId('unit-icon-phase-6-finalize');
    expect(rowIcon.querySelector('.workflow-icon')?.getAttribute('style')).toContain(
      workflowIconUrl('phase.finalize'),
    );
    expect(
      screen
        .getByTestId('designer-unit-icon')
        .querySelector('.workflow-icon')
        ?.getAttribute('style'),
    ).toContain(workflowIconUrl('phase.finalize'));
  });

  it('shows the frontmatter icon and writes an edited id into the text', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const iconInput = screen.getByTestId('frontmatter-icon') as HTMLInputElement;
    expect(iconInput.value).toBe('phase.finalize');

    await fireEvent.input(iconInput, { target: { value: 'unit.epic' } });

    await waitFor(() =>
      expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
        'icon: unit.epic',
      ),
    );
    expect(
      screen
        .getByTestId('designer-unit-icon')
        .querySelector('.workflow-icon')
        ?.getAttribute('style'),
    ).toContain(workflowIconUrl('unit.epic'));
  });

  it('keeps an unknown icon id visible but renders the fallback, and an empty id falls back too', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const iconInput = screen.getByTestId('frontmatter-icon') as HTMLInputElement;

    await fireEvent.input(iconInput, { target: { value: 'future.unknown' } });
    await waitFor(() => expect(iconInput.value).toBe('future.unknown'));
    expect(
      screen
        .getByTestId('designer-unit-icon')
        .querySelector('.workflow-icon')
        ?.getAttribute('style'),
    ).toContain(workflowIconUrl('workflow.default'));

    await fireEvent.input(iconInput, { target: { value: '' } });
    await waitFor(() => expect(iconInput.value).toBe(''));
    expect(
      screen
        .getByTestId('designer-unit-icon')
        .querySelector('.workflow-icon')
        ?.getAttribute('style'),
    ).toContain(workflowIconUrl('workflow.default'));
  });

  it('opens with the project the route named', async () => {
    localStorage.removeItem('pm_designer_draft');
    const workflows = vi.spyOn(apiClient, 'getWorkflows');

    render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('pm-mcp-clients'));
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      'checked against pm-mcp-clients',
    );
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe(
        'pm-mcp-clients',
      ),
    );
  });

  it('follows a route project change while the designer stays mounted', async () => {
    localStorage.removeItem('pm_designer_draft');
    const workflows = vi.spyOn(apiClient, 'getWorkflows');

    const { rerender } = render(ProcessDesigner, { props: { projectId: null } });
    await waitFor(() => expect(workflows).toHaveBeenCalledWith(null));

    await rerender({ projectId: 'pm-mcp-clients' });

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('pm-mcp-clients'));
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      'checked against pm-mcp-clients',
    );
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe(
        'pm-mcp-clients',
      ),
    );
  });

  it('marks a compiled-only unit and offers no removal for it', async () => {
    render(ProcessDesigner);

    await waitFor(() => expect(screen.getByTestId('unit-compiled-epic')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('unit-menu-epic'));
    expect(screen.queryByTestId('action-unit-remove-epic')).toBeNull();
    expect(screen.getByTestId('action-unit-read-epic')).toBeInTheDocument();
    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' });
    await openUnitMenu('phase-6-finalize');
    expect(screen.getByTestId('action-unit-remove-phase-6-finalize')).toBeInTheDocument();
  });

  it('returns the focus to the remove act that opened the confirmation', async () => {
    render(ProcessDesigner);

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const opener = screen.getByTestId('unit-menu-phase-6-finalize');
    await fireEvent.click(opener);
    await fireEvent.click(await screen.findByTestId('action-unit-remove-phase-6-finalize'));

    const dialog = await screen.findByRole('dialog', { name: /Remove/ });
    await fireEvent.click(within(dialog).getByRole('button', { name: 'Cancel' }));

    await waitFor(() =>
      expect(screen.queryByRole('dialog', { name: /Remove/ })).not.toBeInTheDocument(),
    );
    expect(document.activeElement).toBe(opener);
  });

  it('validates the text and enables placing for a valid unit', async () => {
    const validateSpy = vi.spyOn(apiClient, 'validateWorkflow');

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.click(screen.getByTestId('validate-button'));

    await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());
    expect(validateSpy).toHaveBeenCalledWith(
      expect.objectContaining({ unit_name: 'phase-6-finalize', unit_kind: 'subworkflow' }),
    );
    expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('inserts a building block at the cursor, not at the end of the text', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    const offset = finalizeText.indexOf('state finalize.review');
    editor.setSelectionRange(offset, offset);
    await fireEvent.click(screen.getByTestId('block-insert-git.commit_and_push'));

    // It is the first change of the text, so it stamps the frontmatter above it as typing does.
    const today = new Date().toISOString().slice(0, 10);
    const added = `${finalizeText.slice(0, offset)}call git.commit_and_push entry commit${finalizeText.slice(offset)}`;
    expect(editor.value).toBe(
      added
        .replace('modification_date: 2026-10-14', `modification_date: ${today}`)
        .replace('version: 1.0.0', 'version: 0.9.0'),
    );
  });

  it('shows a validation finding with its rule, line, and column', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      valid: false,
      stages: [
        { name: 'parse', status: 'passed' },
        { name: 'rules', status: 'failed' },
        { name: 'invariants', status: 'not_run' },
        { name: 'composition', status: 'not_run' },
      ],
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 42,
          column: 3,
          severity: 'error',
          message: 'a mandatory finalize step is missing',
        },
      ],
      structure: null,
    });

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.click(screen.getByTestId('validate-button'));

    await waitFor(() => expect(screen.getByTestId('validation-summary')).toBeInTheDocument());
    expect(screen.getByTestId('validation-summary')).toHaveTextContent('1 finding');
    await fireEvent.click(screen.getByTestId('validation-toggle'));
    expect(screen.getByTestId('validation-findings')).toHaveTextContent(
      'INV-FIN-1 · line 42, column 3: a mandatory finalize step is missing',
    );
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByTestId('place-button')).toHaveAttribute('title', 'Validate first.');
  });
});

describe('ProcessDesigner intake, draft, frontmatter, and placing', () => {
  beforeEach(() => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
      author: 'Oliver Wolff',
      release: '0.9.0',
      digest: 'sha256:placed',
    });
  });

  it('opens a pasted text in the editor', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    const pasted = finalizeText.replace('phase-6-finalize', 'pasted-unit');
    await fireEvent.input(screen.getByTestId('designer-paste'), { target: { value: pasted } });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));

    expect(screen.getByTestId('workflow-text')).toHaveValue(pasted);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('pasted-unit');
  });

  it('starts a draft from a template, in a text core reads', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.click(screen.getByRole('radio', { name: 'Start from a template' }));
    await fireEvent.click(screen.getByTestId('designer-template'));

    const text = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    expect(text).toContain('workflow new-unit version 1 format 1');
    expect(coreRefusal(text)).toBeNull();
  });

  it("opens and reads the example of core's guide without changing a byte", async () => {
    localStorage.clear();
    const coreUnit: WorkflowUnit = {
      name: 'git.commit_and_push',
      group: 'project_owned',
      level_in_force: 'machine',
      levels: [
        {
          level: 'machine',
          text: CORE_EXAMPLE,
          revision: 2,
          digest: 'sha256:core-m2',
        },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([coreUnit]);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(CORE_EXAMPLE));
    expect(coreRefusal(CORE_EXAMPLE)).toBeNull();

    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('validation-valid');
    expect(screen.getByTestId('workflow-text')).toHaveValue(CORE_EXAMPLE);
  });

  it("places the example of core's guide without changing a byte", async () => {
    localStorage.clear();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'git.commit_and_push',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      author: 'Oliver Wolff',
      digest: 'sha256:placed',
    });
    render(ProcessDesigner);
    await screen.findByRole('radio', { name: 'Paste text' });
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: CORE_EXAMPLE },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    expect(screen.getByTestId('workflow-text')).toHaveValue(CORE_EXAMPLE);

    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    await waitFor(() => expect(placeSpy).toHaveBeenCalled());
    expect(placeSpy).toHaveBeenCalledWith(
      null,
      'git.commit_and_push',
      expect.objectContaining({ text: CORE_EXAMPLE }),
    );
  });

  it("uploads and pastes the example of core's guide byte for byte", async () => {
    localStorage.clear();
    const { unmount } = render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
    const input = screen.getByTestId('designer-file-input');
    const file = {
      name: 'commit-and-push.pmwf',
      size: CORE_EXAMPLE.length,
      text: () => Promise.resolve(CORE_EXAMPLE),
    } as unknown as File;
    Object.defineProperty(input, 'files', { value: [file], configurable: true });
    await fireEvent.change(input);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(CORE_EXAMPLE));
    unmount();
    localStorage.clear();

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: CORE_EXAMPLE },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    expect(screen.getByTestId('workflow-text')).toHaveValue(CORE_EXAMPLE);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('git.commit_and_push');
  });

  it('restores the draft this browser kept and says when it is from', async () => {
    localStorage.setItem(
      'pm_designer_draft',
      JSON.stringify({
        text: finalizeText.replace('name: Finalize', 'name: Drafted'),
        unitName: 'phase-6-finalize',
        unitKind: 'subworkflow',
        projectId: null,
        savedAt: '2026-10-20T09:30:00Z',
      }),
    );

    render(ProcessDesigner);

    await waitFor(() =>
      expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
        'name: Drafted',
      ),
    );
    const notice = screen.getByTestId('designer-notice');
    expect(notice).toHaveTextContent('Your draft from');
    expect(notice).toHaveClass('designer__note--neutral');
    expect(notice.closest('[role="status"]')).not.toBeNull();
    expect(notice).not.toHaveClass('designer__notice');
    const sheet = stylesheetOf(path.resolve(__dirname, 'ProcessDesigner.svelte'));
    expect(ruleOf(sheet, '.designer__note--neutral')).toContain('--color-bg-subtle');
    expect(ruleOf(sheet, '.designer__note--neutral')).toContain('--color-text-secondary');
    expect(ruleOf(sheet, '.designer__notice')).toContain('--color-danger');
  });

  it('keeps the frontmatter panel in step with the text and sets date and release on edit', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByTestId('frontmatter-name')).toHaveValue('Finalize');

    await fireEvent.input(screen.getByTestId('frontmatter-name'), {
      target: { value: 'Settled' },
    });

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    expect(editor.value).toContain('name: Settled');
    expect(editor.value).toContain(`modification_date: ${new Date().toISOString().slice(0, 10)}`);
    expect(editor.value).toContain('version: 0.9.0');
  });

  it('drops the signature when the content changes', async () => {
    const signedText = finalizeText.replace(
      'type: subworkflow',
      'type: subworkflow\nsignature: sha256:abc',
    );
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...units[0], levels: [{ ...units[0].levels[0], text: signedText }] },
      units[1],
    ]);

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(signedText));

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, { target: { value: `${signedText}state extra\n` } });

    expect(editor.value).not.toContain('signature:');
    expect(screen.getByText(/The signature was removed/)).toBeInTheDocument();
  });

  it('moves the text to the state selected in the outline', async () => {
    useOutlineView();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('outline-state-finalize.review')).toBeInTheDocument(),
    );

    await fireEvent.click(screen.getByTestId('outline-state-finalize.review'));

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    const line = editor.value.slice(0, editor.selectionStart).split('\n').length;
    expect(editor.value.split('\n')[line - 1]).toContain('state finalize.review');
  });

  it('replaces the structure list with the outline tree of the runtime structure', async () => {
    useOutlineView();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const pane = screen.getByTestId('structure-pane');
    const tree = await within(pane).findByRole('tree', { name: 'Structure' });
    expect(tree).toBeInTheDocument();
    expect(pane.querySelector('.designer__structure-states')).toBeNull();
    expect(screen.queryByTestId('structure-state-finalize.review')).toBeNull();

    expect(screen.getByTestId('outline-unit')).toHaveTextContent('Finalize');
    expect(screen.getByTestId('outline-entry-start')).toHaveTextContent('start');
    const stateRow = screen.getByTestId('outline-state-finalize.review');
    expect(stateRow).toHaveAttribute('role', 'treeitem');
    expect(stateRow).toHaveAttribute('aria-level', '2');
    expect(stateRow).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('outline-outcome-finalize.review-0')).toHaveTextContent(
      'done -> finalize.archive-plan',
    );
    expect(screen.getByTestId('outline-exit-merged')).toHaveTextContent('merged');
  });

  it('opens a called unit from a call in the outline with Enter and writes its unit and level into the address', async () => {
    useOutlineView();
    const user = userEvent.setup();
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: '',
        entries: [],
        exits: [],
        states: [
          {
            id: 'finalize.review',
            kind: 'state',
            outcomes: [],
            calls: ['epic'],
          },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const call = await screen.findByTestId('outline-call-finalize.review-epic');
    call.focus();
    await user.keyboard('{Enter}');

    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue('workflow epic version 1 format 1'),
    );
    const params = new URLSearchParams(window.location.search);
    expect(params.get('unit')).toBe('epic');
    expect(params.get('level')).toBe('compiled');
  });

  it('switches between the flow rail and the outline with the Flow / Outline switch', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const switchControl = await screen.findByTestId('designer-view-switch');
    const flowOption = within(switchControl).getByRole('radio', { name: 'Flow' });
    const outlineOption = within(switchControl).getByRole('radio', { name: 'Outline' });
    expect(flowOption).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
    expect(screen.queryByRole('tree')).toBeNull();

    await fireEvent.click(outlineOption);
    expect(outlineOption).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByRole('tree')).toBeInTheDocument();
    expect(screen.queryByTestId('flow-rail')).toBeNull();
    expect(window.localStorage.getItem('pm_flow_view')).toBe('outline');
  });

  it('toggles the Flow / Outline switch with Alt+O from the rail and from the outline', async () => {
    const user = userEvent.setup();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const railSelect = await screen.findByTestId('rail-select-finalize.review');
    railSelect.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByRole('tree')).toBeInTheDocument();
    expect(screen.queryByTestId('flow-rail')).toBeNull();

    const outlineRow = screen.getByTestId('outline-state-finalize.review');
    outlineRow.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
    expect(screen.queryByRole('tree')).toBeNull();
  });

  it('keeps the focus inside the structure pane across repeated Alt+O presses', async () => {
    const user = userEvent.setup();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const railSelect = await screen.findByTestId('rail-select-finalize.review');
    railSelect.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByRole('tree')).toBeInTheDocument();
    expect(screen.getByTestId('designer-flow')).toContainElement(
      document.activeElement as HTMLElement,
    );

    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
  });

  it('does not mark a state named constructor with a finding it does not have', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: ['start'],
        exits: ['merged'],
        states: [{ id: 'constructor', kind: 'state', outcomes: ['done'], calls: [] }],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const node = await screen.findByTestId('rail-node-constructor');
    expect(node).not.toHaveClass('flow-rail__node--finding');
    expect(node).not.toHaveTextContent('✗');
  });

  it('keeps an explicit choice when the browser refuses storage', async () => {
    const listeners: Array<(event: { matches: boolean }) => void> = [];
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: false,
      media: query,
      addEventListener: (_: string, listener: (event: { matches: boolean }) => void) =>
        listeners.push(listener),
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    const setItem = vi.spyOn(window.localStorage, 'setItem').mockImplementation(() => {
      throw new Error('storage blocked');
    });
    window.localStorage.clear();
    try {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByTestId('validate-button'));
      const switchControl = await screen.findByTestId('designer-view-switch');
      await fireEvent.click(within(switchControl).getByRole('radio', { name: 'Outline' }));
      expect(screen.getByRole('tree')).toBeInTheDocument();

      for (const listener of listeners) listener({ matches: true });
      for (const listener of listeners) listener({ matches: false });
      await tick();

      expect(setItem).toHaveBeenCalled();
      expect(screen.getByRole('tree')).toBeInTheDocument();
      expect(screen.queryByTestId('flow-rail')).toBeNull();
    } finally {
      setItem.mockRestore();
      window.matchMedia = original;
      window.localStorage.clear();
    }
  });

  it('suppresses finding markers while the result is out of date', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 14,
          column: 1,
          severity: 'error',
          message: 'a mandatory finalize step is missing',
        },
      ],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    expect(await screen.findByTestId('rail-node-finalize.review')).toHaveClass(
      'flow-rail__node--finding',
    );

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, {
      target: { value: editor.value.replace('state finalize.review', '\nstate finalize.review') },
    });

    const node = screen.getByTestId('rail-node-finalize.review');
    expect(node).not.toHaveClass('flow-rail__node--finding');
    expect(node).not.toHaveTextContent('✗');
  });

  it('matches the full state id token when a longer id shares its prefix', async () => {
    const text = [
      'workflow test version 1 format 1',
      'state build.test',
      '  done -> done',
      'state build',
      '  done -> done',
      '',
    ].join('\n');
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 3,
          column: 1,
          severity: 'error',
          message: 'a finding on the longer state id',
        },
      ],
      structure: {
        display_name: 'Test',
        entries: ['start'],
        exits: ['merged'],
        states: [
          { id: 'build.test', kind: 'state', outcomes: ['done'], calls: [] },
          { id: 'build', kind: 'state', outcomes: ['done'], calls: [] },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, { target: { value: text } });
    await fireEvent.click(screen.getByTestId('validate-button'));

    expect(await screen.findByTestId('rail-node-build.test')).toHaveClass(
      'flow-rail__node--finding',
    );
    expect(screen.getByTestId('rail-node-build')).not.toHaveClass('flow-rail__node--finding');
  });

  it('renders repeated calls in both Flow and Outline with distinct rows', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: ['start'],
        exits: ['merged'],
        states: [
          {
            id: 'finalize.review',
            kind: 'state',
            outcomes: ['done'],
            calls: ['epic', 'epic'],
          },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const node = await screen.findByTestId('rail-node-finalize.review');
    expect(within(node).getAllByRole('button', { name: 'Open' })).toHaveLength(2);
    await fireEvent.click(
      within(screen.getByTestId('designer-view-switch')).getByRole('radio', { name: 'Outline' }),
    );
    expect(screen.getByTestId('outline-call-finalize.review-epic')).toBeInTheDocument();
    expect(screen.getByTestId('outline-call-finalize.review-epic-1')).toBeInTheDocument();
  });

  it('does nothing on Alt+O while the focus is in the text editor', async () => {
    const user = userEvent.setup();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('flow-rail');

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    editor.focus();
    await user.keyboard('{Alt>}o{/Alt}');

    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
    expect(screen.queryByRole('tree')).toBeNull();
    expect(window.localStorage.getItem('pm_flow_view')).toBeNull();
  });

  it('opens the flow on a desktop width and the outline at the phone width with nothing stored', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByTestId('validate-button'));
      await fireEvent.click(screen.getByRole('tab', { name: 'Flow' }));

      const switchControl = await screen.findByTestId('designer-view-switch');
      expect(within(switchControl).getByRole('radio', { name: 'Outline' })).toHaveAttribute(
        'aria-checked',
        'true',
      );
      expect(screen.getByRole('tree')).toBeInTheDocument();
      expect(screen.queryByTestId('flow-rail')).toBeNull();
    } finally {
      window.matchMedia = original;
    }
  });

  it('opens the flow on a desktop width with nothing stored', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const switchControl = await screen.findByTestId('designer-view-switch');
    expect(within(switchControl).getByRole('radio', { name: 'Flow' })).toHaveAttribute(
      'aria-checked',
      'true',
    );
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
  });

  it('lets a stored choice win over the width default and writes a change', async () => {
    window.localStorage.setItem('pm_flow_view', 'outline');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const switchControl = await screen.findByTestId('designer-view-switch');
    expect(within(switchControl).getByRole('radio', { name: 'Outline' })).toHaveAttribute(
      'aria-checked',
      'true',
    );
    expect(screen.getByRole('tree')).toBeInTheDocument();

    await fireEvent.click(within(switchControl).getByRole('radio', { name: 'Flow' }));
    expect(window.localStorage.getItem('pm_flow_view')).toBe('flow');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
  });

  it('marks the rail node of a state whose finding stands on any of its lines, not only the first', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 14,
          column: 1,
          severity: 'error',
          message: 'a mandatory finalize step is missing',
        },
      ],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const node = await screen.findByTestId('rail-node-finalize.review');
    expect(node).toHaveClass('flow-rail__node--finding');
    expect(node).toHaveTextContent('✗');
    expect(node).toHaveTextContent('INV-FIN-1');
  });

  it('opens a called unit from the rail with Open and keeps the focus in the rail when a node is chosen', async () => {
    const user = userEvent.setup();
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: ['start'],
        exits: ['merged'],
        states: [
          {
            id: 'finalize.review',
            kind: 'state',
            outcomes: ['done -> finalize.archive-plan'],
            calls: ['epic'],
          },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const node = await screen.findByTestId('rail-node-finalize.review');
    expect(node.querySelector('[data-workflow-icon="unit.epic"]')).not.toBeNull();
    expect(within(node).getByRole('button', { name: 'Open' })).toBeInTheDocument();
    const entryPill = screen.getByTestId('rail-entry-start');
    expect(entryPill.querySelector('[data-workflow-icon="flow-entry"]')).not.toBeNull();
    const exitPill = screen.getByTestId('rail-exit-merged');
    expect(exitPill.querySelector('[data-workflow-icon="flow-exit"]')).not.toBeNull();

    const select = screen.getByTestId('rail-select-finalize.review');
    await user.click(select);
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    const line = editor.value.slice(0, editor.selectionStart).split('\n').length;
    expect(editor.value.split('\n')[line - 1]).toContain('state finalize.review');
    expect(select).toHaveFocus();

    await user.click(screen.getByTestId('rail-open-finalize.review-epic'));
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue('workflow epic version 1 format 1'),
    );
    const params = new URLSearchParams(window.location.search);
    expect(params.get('unit')).toBe('epic');
    expect(params.get('level')).toBe('compiled');
  });

  it('draws the composed process with the shared rail, every node planned, the left-out group and the scope in words', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      composed: {
        ...validResult.composed!,
        project: { project_id: 'pm-mcp-clients', display_name: 'PM MCP Clients' },
        nodes: [
          {
            node_id: 'phase-1-init',
            title: 'phase-1-init',
            kind: 'phase',
            state: 'planned',
            run_count: 0,
            current_run: 0,
            duration_seconds: 0,
            sub_nodes: [],
            leaf_tasks: [],
          },
          {
            node_id: 'phase-2-refine',
            title: 'phase-2-refine',
            kind: 'phase',
            state: 'not_in_plan',
            run_count: 0,
            current_run: 0,
            duration_seconds: 0,
            prune_reason: 'other_lane',
            sub_nodes: [],
            leaf_tasks: [],
          },
          {
            node_id: 'phase-3-outline',
            title: 'phase-3-outline',
            kind: 'phase',
            state: 'planned',
            run_count: 0,
            current_run: 0,
            duration_seconds: 0,
            sub_nodes: [],
            leaf_tasks: [],
          },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await fireEvent.click(await screen.findByTestId('validation-toggle'));
    await fireEvent.click(await screen.findByTestId('preview-button'));

    const preview = screen.getByTestId('composed-preview');
    await waitFor(() =>
      expect(preview).toHaveTextContent('If a plan started now in PM MCP Clients'),
    );

    const rail = await within(preview).findByTestId('flow-rail');
    expect(rail).toBeInTheDocument();
    const init = within(preview).getByTestId('preview-node-phase-1-init');
    expect(init).toHaveTextContent('phase-1-init');
    expect(init).toHaveTextContent('not reached');
    expect(init).toHaveClass('list-row');
    expect(within(preview).getByTestId('preview-node-phase-3-outline')).toHaveTextContent(
      'not reached',
    );
    expect(within(preview).queryByTestId('preview-node-phase-2-refine')).toBeNull();

    const leftOut = within(preview).getByTestId('composed-left-out');
    expect(leftOut).toHaveTextContent('phase-2-refine');
    expect(leftOut).toHaveTextContent('the planning lane this plan did not take');
    expect(leftOut).not.toHaveTextContent('other_lane');
  });

  it('names a project of the composed process at machine scope, never the scope id', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      composed: {
        ...validResult.composed!,
        project: { project_id: 'machine', display_name: 'machine' },
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await fireEvent.click(await screen.findByTestId('validation-toggle'));
    await fireEvent.click(await screen.findByTestId('preview-button'));

    // The composition of a machine-scope unit is shown per project (WR2-257): the band reads the
    // first enrolled project's and names it.
    const preview = screen.getByTestId('composed-preview');
    expect(preview).toHaveTextContent('If a plan started now in pm-mcp-clients');
    expect(preview).not.toHaveTextContent('If a plan started now in machine');
    expect(preview).not.toHaveTextContent("this machine's projects");
  });

  it('jumps to a validation finding when it is clicked', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      valid: false,
      stages: [{ name: 'rules', status: 'failed' }],
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 2,
          column: 1,
          severity: 'error',
          message: 'a mandatory finalize step is missing',
        },
      ],
      structure: null,
    });

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await fireEvent.click(await screen.findByTestId('validation-toggle'));

    const findingRow = await screen.findByTestId('finding-0');
    await fireEvent.click(findingRow.querySelector('button') as HTMLButtonElement);

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    expect(editor.value.slice(0, editor.selectionStart).split('\n')).toHaveLength(2);
  });

  it('places nothing when the text was edited after validation behind the open dialogue', async () => {
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state edited behind the dialogue\n` },
    });
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    expect(placeSpy).not.toHaveBeenCalled();
    expect(screen.queryByTestId('place-dialog')).not.toBeInTheDocument();
    expect(screen.getByTestId('designer-notice')).toHaveTextContent(
      'The text changed since: validate again.',
    );
  });

  it('shows the side-by-side difference before placing and lands it', async () => {
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );

    await fireEvent.click(screen.getByTestId('place-button'));
    expect(screen.getByTestId('place-dialog')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('place-compare'));

    expect(screen.getByTestId('designer-diff')).toBeInTheDocument();
    await fireEvent.click(screen.getByTestId('place-confirm'));

    await waitFor(() =>
      expect(placeSpy).toHaveBeenCalledWith(
        null,
        'phase-6-finalize',
        expect.objectContaining({ unit_name: 'phase-6-finalize' }),
      ),
    );
    expect(await screen.findByTestId('designer-place-done')).toHaveTextContent(
      'Placed on this machine:',
    );
  });

  it('compares again when the unit changed while placing', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockRejectedValue(new Error('conflict'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(screen.getByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-place-conflict')).toHaveTextContent(
      'changed since the comparison',
    );
    expect(screen.getByTestId('designer-conflict-diff')).toBeInTheDocument();
  });

  it('says the placement outcome is unknown when its request timed out', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockRejectedValue(new ClientError('timeout'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(screen.getByTestId('place-confirm'));

    // A timeout leaves the outcome unknown: the view must not claim the unit is not in force.
    const failed = await screen.findByTestId('designer-place-failed');
    expect(failed.textContent?.trim()).toBe(
      'The placement did not confirm: Try again; if it keeps taking this long, check that the runtime is running. Check the installed units before you place it again.',
    );
    expect(failed.textContent).not.toContain('is not in force');
    expect(screen.getByTestId('place-retry')).toBeInTheDocument();
  });

  it('shows the failure sentence of a confirmed placement refusal once', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockRejectedValue(new Error('internal_fault'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(screen.getByTestId('place-confirm'));

    // The code's sentence carries its own full stop; the wrapper ends the sentence, so exactly one
    // stands after it and the reason is named once.
    const failed = await screen.findByTestId('designer-place-failed');
    expect(failed.textContent?.trim()).toBe(
      'The landing failed: Try again; if it stays, look at System. The unit is not in force.',
    );
    expect(screen.getByTestId('place-retry')).toBeInTheDocument();
  });

  /** Validates the open text and opens the placement's target choice. */
  async function openPlacement(): Promise<void> {
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
  }

  it('lists the landing in the project and names the placed unit by its frontmatter', async () => {
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
      author: 'Oliver Wolff',
      release: '0.9.0',
      digest: 'sha256:placed',
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();

    await fireEvent.click(screen.getByRole('radio', { name: /In the project pm-mcp-clients/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    const done = await screen.findByTestId('designer-place-done');
    expect(placeSpy).toHaveBeenCalledWith(
      'pm-mcp-clients',
      'phase-6-finalize',
      expect.objectContaining({ unit_name: 'phase-6-finalize' }),
    );
    // The lines of the landing stay readable once it has landed.
    const steps = Array.from(
      screen.getByTestId('designer-landing').querySelectorAll('li'),
      (item) => item.textContent?.trim(),
    );
    expect(steps).toEqual([
      'written to .marshall/config/phase-6-finalize.pmwf',
      'committed',
      'landed: in force from now on',
    ]);
    // The result names the display name and the modification date of what was placed, never the
    // runtime's release.
    const today = new Date().toISOString().slice(0, 10);
    expect(done).toHaveTextContent(
      `Placed in pm-mcp-clients: Finalize by Oliver Wolff, ${today} · sha256:placed`,
    );
  });

  it('names the author the placed text carries when the answer names none', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('frontmatter-author'), {
      target: { value: 'Ada Lovelace' },
    });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    const done = await screen.findByTestId('designer-place-done');
    expect(done).toHaveTextContent('by Ada Lovelace,');
    expect(done).not.toHaveTextContent('you');
  });

  it('opens the conflict card for the refusal conflict only, not for a code that names one', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockRejectedValue(
      new Error('enrolment_root_conflict'),
    );
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-place-failed')).toHaveTextContent(
      'The landing failed:',
    );
    expect(screen.queryByTestId('designer-place-conflict')).not.toBeInTheDocument();
  });

  it('says a text equal to the unit at that level is not placed and offers no Place', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...units[0], levels: units[0].levels.filter((level) => level.level === 'project') },
      units[1],
    ]);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));

    // The machine has no copy, so the comparison is against the project's copy in force.
    expect(await screen.findByText(/against the project's copy/)).toBeInTheDocument();
    expect(
      screen.getByText('The text is the same as the unit at this level: nothing to place.'),
    ).toBeInTheDocument();
    expect(screen.queryByTestId('place-confirm')).not.toBeInTheDocument();
  });

  it('marks each line of the difference with its glyph, not with colour alone', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const edited = finalizeText
      .replace('name: Finalize', 'name: Settled')
      .replace('  done -> finalize.archive-plan\n', '');
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value: edited } });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));

    const diff = await screen.findByTestId('designer-diff');
    const glyphOf = (label: string): string[] =>
      Array.from(diff.querySelectorAll(`[aria-label="${label}"] .diff-kind`), (glyph) =>
        String(glyph.textContent),
      );
    expect(glyphOf('changed line')).toEqual(['~', '~', '~']);
    expect(glyphOf('removed line')).toEqual(['−']);
    expect(glyphOf('unchanged line').every((glyph) => glyph === '')).toBe(true);
  });

  it('places again on Try again after a refused landing', async () => {
    const placeSpy = vi
      .spyOn(apiClient, 'placeWorkflowUnit')
      .mockRejectedValueOnce(new Error('internal_fault'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await fireEvent.click(await screen.findByTestId('place-retry'));

    expect(await screen.findByTestId('designer-place-done')).toHaveTextContent(
      'Placed on this machine:',
    );
    expect(placeSpy).toHaveBeenCalledTimes(2);
  });

  it('resets placeOutcomeUnknown when a new comparison starts after a placement timeout (PLAN-154 D5)', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockRejectedValueOnce(new ClientError('timeout'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });

    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    // Timeout sets placeOutcomeUnknown = true
    const timeoutNotice = await screen.findByTestId('designer-place-failed');
    expect(timeoutNotice).toHaveTextContent(/did not confirm/i);

    // Close the placement dialog, reopen for a project target whose comparison fails
    await fireEvent.click(screen.getByRole('button', { name: 'Close' }));
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValue(new Error('network_offline'));
    await openPlacement();
    await fireEvent.click(screen.getByRole('radio', { name: /pm-mcp-clients/i }));
    await fireEvent.click(screen.getByTestId('place-compare'));

    // Failed comparison must show the comparison's own text, NOT the stale unconfirmed-placement
    // text and never the landing's sentence, which would claim something about the unit.
    const failedNotice = await screen.findByTestId('designer-place-failed');
    expect(failedNotice).not.toHaveTextContent(/did not confirm/i);
    expect(failedNotice).toHaveTextContent(/The comparison failed/i);
    expect(failedNotice).not.toHaveTextContent(/The landing failed/i);
  });

  it('shows the comparison retry as running and drops the stale failure', async () => {
    const getWorkflows = vi.spyOn(apiClient, 'getWorkflows');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });

    await openPlacement();
    await fireEvent.click(screen.getByRole('radio', { name: /pm-mcp-clients/i }));
    getWorkflows.mockRejectedValueOnce(new Error('network_offline'));
    await fireEvent.click(screen.getByTestId('place-compare'));

    const failed = await screen.findByTestId('designer-place-failed');
    expect(failed).toHaveTextContent(/The comparison failed/i);

    // The retry compares again: while it runs, the stale failure is gone and the act says it works.
    let settle: (value: WorkflowUnit[]) => void = () => {};
    getWorkflows.mockReturnValue(
      new Promise<WorkflowUnit[]>((resolve) => {
        settle = resolve;
      }),
    );
    await fireEvent.click(screen.getByTestId('place-retry'));

    await waitFor(() =>
      expect(screen.getByTestId('place-retry')).toHaveAttribute('aria-busy', 'true'),
    );
    expect(screen.queryByTestId('designer-place-failed')).not.toBeInTheDocument();

    settle(units);
  });

  it('keeps the focus the operator chose while the removal is running', async () => {
    let settle: (value: unknown) => void = () => {};
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockReturnValue(
      new Promise((resolve) => {
        settle = resolve;
      }) as never,
    );
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByRole('dialog', { name: /Remove/ });
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    // The reload is slow: the operator moves the focus to the editor while it runs.
    const editor = screen.getByTestId('workflow-text');
    editor.focus();
    expect(document.activeElement).toBe(editor);

    settle({ unit: 'phase-6-finalize', target: 'machine', status: 'landed', steps: [] });
    await waitFor(() => expect(screen.queryByTestId('confirm-dialog')).toBeNull());

    expect(document.activeElement).toBe(editor);
  });

  it('asks the browser to keep the page only while the draft changed', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const leave = (): Event => {
      const event = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(event);
      return event;
    };

    expect(leave().defaultPrevented).toBe(false);
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state extra\n` },
    });
    expect(leave().defaultPrevented).toBe(true);
  });

  it.each([
    ['names the runtime as author', 'plan-marshall', 'Ada Lovelace'],
    ['names its own author', 'Grace Hopper', 'Grace Hopper'],
  ])(
    'writes the remembered author into a unit that %s on its first edit',
    async (_case, author, expected) => {
      localStorage.setItem('pm_designer_author', 'Ada Lovelace');
      const authored = finalizeText.replace(
        'type: subworkflow',
        `type: subworkflow\nauthor: ${author}`,
      );
      vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
        { ...units[0], levels: [{ ...units[0].levels[0], text: authored }] },
      ]);
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(authored));

      await fireEvent.input(screen.getByTestId('workflow-text'), {
        target: { value: `${authored}state extra\n` },
      });

      expect(editorText()).toContain(`author: ${expected}`);
      expect(screen.getByTestId('frontmatter-author')).toHaveValue(expected);
    },
  );

  it('shows the structure as the runtime read it: the unit name, the states and their calls', async () => {
    useOutlineView();
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: '',
        entries: [],
        exits: [],
        states: [
          {
            id: 'finalize.review',
            kind: 'state',
            outcomes: ['done -> finalize.archive-plan'],
            calls: ['git.commit_and_push'],
          },
        ],
      },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    const pane = screen.getByTestId('structure-pane');
    await waitFor(() => expect(pane).toHaveTextContent('git.commit_and_push'));
    expect(pane).toHaveTextContent('phase-6-finalize');
    expect(pane).toHaveTextContent('finalize.review');
    expect(pane).not.toHaveTextContent('↳');
    expect(pane).not.toHaveTextContent('→');
    expect(pane).not.toHaveTextContent('◂');
  });

  it('keeps the line numbers beside the text as it scrolls', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const editor = screen.getByTestId('workflow-text');

    editor.scrollTop = 42;
    await fireEvent.scroll(editor);

    expect(screen.getByTestId('designer-gutter').scrollTop).toBe(42);
  });

  it('titles the composed process after the project it was composed for', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await fireEvent.click(await screen.findByTestId('validation-toggle'));
    await fireEvent.click(await screen.findByTestId('preview-button'));

    expect(screen.getByTestId('composed-preview')).toHaveTextContent(
      'If a plan started now in pm-mcp-clients',
    );
    // One band, one Close: the act that showed the process hides it again (WR2-258).
    expect(screen.queryByTestId('preview-close')).toBeNull();
    await fireEvent.click(screen.getByTestId('preview-button'));
    expect(screen.queryByTestId('composed-preview')).not.toBeInTheDocument();
  });

  it('is read only at phone width while Validate stays offered', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockReturnValue({
      matches: true,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }) as unknown as typeof window.matchMedia;

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByTestId('workflow-text')).toHaveAttribute('readonly');
    expect(screen.getByTestId('validate-button')).toBeInTheDocument();
    expect(screen.queryByTestId('place-button')).not.toBeInTheDocument();
    expect(screen.getByTestId('designer-phone-note')).toBeInTheDocument();

    window.matchMedia = original;
  });

  it('reads the phone mode from the frame edge at 767 px', async () => {
    const original = window.matchMedia;
    const matchMedia = vi.fn().mockReturnValue({
      matches: false,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    });
    window.matchMedia = matchMedia as unknown as typeof window.matchMedia;
    try {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

      expect(matchMedia).toHaveBeenCalledWith('(max-width: 767px)');
    } finally {
      window.matchMedia = original;
    }
  });

  /** @returns the editor's text */
  function editorText(): string {
    return (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
  }

  it('names each removal with its unit, and marks the open unit as the current one', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      units[0],
      { ...units[0], name: 'landing.pull-request' },
    ]);

    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByTestId('unit-menu-phase-6-finalize')).toHaveAccessibleName(
      'Actions for Finalize',
    );
    expect(screen.getByTestId('unit-menu-landing.pull-request')).toHaveAccessibleName(
      'Actions for Pull request',
    );

    expect(screen.getByTestId('unit-row-phase-6-finalize')).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('unit-row-landing.pull-request')).not.toHaveAttribute('aria-current');
  });

  it('keeps the author prompt while the name is typed and writes the remembered name', async () => {
    const planMarshallText = finalizeText.replace('author: Oliver Wolff', 'author: plan-marshall');
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      {
        ...units[0],
        levels: units[0].levels.map((level) => ({ ...level, text: planMarshallText })),
      },
      units[1],
    ]);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(planMarshallText));

    await fireEvent.input(screen.getByTestId('designer-author-input'), {
      target: { value: 'Ada Lovelace ' },
    });
    expect(screen.getByTestId('designer-author-input')).toBeInTheDocument();
    await openAboutTab();
    await fireEvent.click(screen.getByRole('button', { name: 'Remember my name' }));

    expect(localStorage.getItem('pm_designer_author')).toBe('Ada Lovelace');
    expect(editorText()).toContain('author: Ada Lovelace');
    expect(screen.queryByTestId('designer-author-input')).toBeNull();
  });

  it.each([
    [
      'frontmatter-description',
      'Settles the plan and lands it.',
      'description: Settles the plan and lands it.',
    ],
    ['frontmatter-icon', 'phase.execute', 'icon: phase.execute'],
    ['frontmatter-author', 'Grace Hopper', 'author: Grace Hopper'],
    ['frontmatter-modified', '2026-01-02', 'modification_date: 2026-01-02'],
    ['frontmatter-release', '1.0.0', 'version: 1.0.0'],
  ])('writes a first edit of %s into the text as typed', async (field, value, line) => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId(field), { target: { value } });

    expect(editorText().split('\n')).toContain(line);
  });

  /** Opens a pasted unit that no installed unit holds, with its frontmatter added: nothing is replaced. */
  async function openNewUnit(): Promise<void> {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: 'workflow bare-unit version 1 format 1\nstate bare.one\n' },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    await openAboutTab();
    await fireEvent.click(screen.getByRole('button', { name: 'Add the frontmatter' }));
  }

  it('writes the type typed into the panel of a new unit into the text', async () => {
    await openNewUnit();

    await fireEvent.input(screen.getByTestId('frontmatter-type'), {
      target: { value: 'workflow' },
    });

    expect(editorText().split('\n')).toContain('type: workflow');
  });

  it('writes the entries and exits typed into the panel of a new unit as interface lines', async () => {
    await openNewUnit();

    await fireEvent.input(screen.getByTestId('frontmatter-entries'), {
      target: { value: 'start, resume' },
    });
    await fireEvent.input(screen.getByTestId('frontmatter-exits'), {
      target: { value: 'merged abandoned' },
    });

    const lines = editorText().split('\n');
    expect(lines).toEqual(
      expect.arrayContaining(['entry: start', 'entry: resume', 'exit: merged', 'exit: abandoned']),
    );
  });

  it.each(['frontmatter-type', 'frontmatter-entries', 'frontmatter-exits'])(
    'shows %s as text, not as a field, while the open unit replaces an installed one',
    async (field) => {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

      // What cannot be changed does not look like a field (WR2-248).
      expect(screen.getByTestId(field).tagName).toBe('DD');
      expect(screen.getByTestId('frontmatter-kept')).toBeInTheDocument();
    },
  );

  it('adds a frontmatter to a unit that has none, named after the unit', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: 'workflow bare-unit version 1 format 1\nstate bare.one\n' },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));

    await openAboutTab();
    await fireEvent.click(screen.getByRole('button', { name: 'Add the frontmatter' }));

    const lines = editorText().split('\n');
    expect(lines[0]).toBe('---');
    expect(lines).toEqual(
      expect.arrayContaining([
        '---',
        'name: bare-unit',
        'type: subworkflow',
        `modification_date: ${new Date().toISOString().slice(0, 10)}`,
        'version: 0.9.0',
        'workflow bare-unit version 1 format 1',
      ]),
    );
    expect(screen.getByTestId('frontmatter-name')).toHaveValue('bare-unit');
  });

  describe('an uploaded file', () => {
    /**
     * jsdom's `File` has no `text()`; the designer reads only the size and the text.
     *
     * @param content the file's text, or a reason it cannot be read
     * @param size the size the browser reports
     * @returns the file the operator chooses
     */
    function fileOf(content: string | Error, size = 64): File {
      return {
        name: 'unit.pmwf',
        size,
        text: () => (content instanceof Error ? Promise.reject(content) : Promise.resolve(content)),
      } as unknown as File;
    }

    /**
     * @param file the file the operator chooses
     */
    async function upload(file: File): Promise<void> {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
      const input = screen.getByTestId('designer-file-input');
      Object.defineProperty(input, 'files', { value: [file], configurable: true });
      await fireEvent.change(input);
    }

    it('opens a unit read from the file', async () => {
      const content = finalizeText.replace('phase-6-finalize', 'uploaded-unit');

      await upload(fileOf(content));

      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(content));
      expect(screen.getByTestId('designer-unit')).toHaveTextContent('uploaded-unit');
    });

    it.each([
      ['a file over the limit', fileOf(finalizeText, 1_048_577), 'The file is larger than 1 MB.'],
      ['a file that is not text', fileOf('workflow �'), 'The file is not UTF-8 text.'],
      [
        'a text without a header line',
        fileOf('state lonely\n'),
        'The text has no header line (workflow <name> version <n> format <n>).',
      ],
    ])('refuses %s and keeps the open unit', async (_case, file, message) => {
      await upload(file);

      expect(await screen.findByTestId('designer-intake-error')).toHaveTextContent(message);
      expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    });

    it('says when the file could not be read', async () => {
      await upload(fileOf(new Error('gone')));

      expect(await screen.findByTestId('designer-intake-error')).toHaveTextContent(
        'The file could not be read.',
      );
    });

    it('does not write the address when the view closes while the file is read', async () => {
      let settleText: (value: string) => void = () => {};
      const file = {
        name: 'unit.pmwf',
        size: 64,
        text: () =>
          new Promise<string>((resolve) => {
            settleText = resolve;
          }),
      } as unknown as File;
      const { unmount } = render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
      const input = screen.getByTestId('designer-file-input');
      Object.defineProperty(input, 'files', { value: [file], configurable: true });
      await fireEvent.change(input);

      unmount();
      window.history.replaceState(null, '', '/projects');
      settleText(finalizeText.replace('phase-6-finalize', 'uploaded-unit'));
      await tick();
      await tick();

      expect(window.location.pathname + window.location.search).toBe('/projects');
      expect(window.localStorage.getItem('pm_designer_draft')).toBeNull();
    });
  });
});

/**
 * The designer route against a dirty draft: a refused route change must leave the project, the
 * selector, and the address bar on the loaded project, and a local selection must reach the URL.
 */
describe('ProcessDesigner route reconciliation', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
    window.history.replaceState(null, '', '/');
    runtimeStore.update((s) => ({ ...s, designerProjectId: null }));
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'project-a',
          display_name: 'Project A',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
        {
          project_id: 'project-b',
          display_name: 'Project B',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
  });

  /** @param value the text to type into the editor */
  async function makeDirty(value: string): Promise<void> {
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value } });
  }

  it('keeps the project, the selector, and the route when Stay refuses a dirty route change', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows');
    const historyBefore = window.history.length;
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-a'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    await rerender({ projectId: 'project-b' });
    await fireEvent.click(await screen.findByRole('button', { name: 'Stay' }));

    expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a');
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
    expect(window.history).toHaveLength(historyBefore);
    expect(get(runtimeStore).designerProjectId).toBe('project-a');

    // The route returns to A, so a later route to B is a new request, not an already-adopted one.
    await rerender({ projectId: 'project-a' });
    await rerender({ projectId: 'project-b' });
    expect(await screen.findByRole('button', { name: 'Discard the draft' })).toBeInTheDocument();
  });

  it('moves the project, the selector, and the route to B when the dirty change is discarded', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows');
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-a'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    await rerender({ projectId: 'project-b' });
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-b'));
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-b'),
    );
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=phase-6-finalize&level=project',
    );
    expect(get(runtimeStore).designerProjectId).toBe('project-b');
  });

  it('adopts machine scope for a dirty change to a plain /designer route', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows');
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-a'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    await rerender({ projectId: null });
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));

    await waitFor(() => expect(workflows).toHaveBeenCalledWith(null));
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?unit=phase-6-finalize&level=project',
    );
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      "checked against this machine's projects",
    );
    expect(get(runtimeStore).designerProjectId).toBeNull();
  });

  it('adopts a changed project and unit together when a dirty route change is discarded', async () => {
    const projectBText =
      '---\nname: Project B unit\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow project-b-unit version 1 format 1\n\n\n';
    const projectBUnit: WorkflowUnit = {
      name: 'project-b-unit',
      group: 'project_owned',
      level_in_force: 'project',
      levels: [{ level: 'project', text: projectBText, revision: 1, digest: 'sha256:pb' }],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) =>
      project === 'project-b' ? [projectBUnit] : units,
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    runtimeStore.update((s) => ({
      ...s,
      designerProjectId: 'project-b',
      designerUnitId: 'project-b-unit',
      designerLevel: 'project',
    }));
    await rerender({
      projectId: 'project-b',
      unitId: 'project-b-unit',
      level: 'project',
    } as never);
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(projectBText));
    expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-b');
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=project-b-unit&level=project',
    );
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('project-b-unit');
  });

  it('does not re-adopt the old scope while the new project load is still pending', async () => {
    const projectBText =
      '---\nname: Project B unit\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow project-b-unit version 1 format 1\n\n\n';
    const projectBUnit: WorkflowUnit = {
      name: 'project-b-unit',
      group: 'project_owned',
      level_in_force: 'project',
      levels: [{ level: 'project', text: projectBText, revision: 1, digest: 'sha256:pb' }],
    };
    const projectBResolvers: Array<(units: WorkflowUnit[]) => void> = [];
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            projectBResolvers.push(resolve);
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    runtimeStore.update((s) => ({
      ...s,
      designerProjectId: 'project-b',
      designerUnitId: 'project-b-unit',
      designerLevel: 'project',
    }));
    window.history.replaceState(
      null,
      '',
      '/designer?project=project-b&unit=project-b-unit&level=project',
    );
    await rerender({
      projectId: 'project-b',
      unitId: 'project-b-unit',
      level: 'project',
    } as never);
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
    await tick();
    await waitFor(() => expect(projectBResolvers).toHaveLength(1));

    // While the project's units are still being read, the discard must not re-run the route
    // effect and adopt the unit against project A's units, nor start a second read for B.
    expect(projectBResolvers).toHaveLength(1);
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=project-b-unit&level=project',
    );
    projectBResolvers[0]([projectBUnit]);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(projectBText));
    expect(projectBResolvers).toHaveLength(1);
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=project-b-unit&level=project',
    );
  });

  it('cancels a queued route prompt when history returns to the open draft', async () => {
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);
    const drafted = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    expect(await screen.findByRole('button', { name: 'Discard the draft' })).toBeInTheDocument();

    await rerender({
      projectId: 'project-a',
      unitId: 'phase-6-finalize',
      level: 'project',
    } as never);
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Discard the draft' })).not.toBeInTheDocument(),
    );
    expect(screen.getByTestId('workflow-text')).toHaveValue(drafted);
  });

  it('resolves the latest route selection only from the project whose units loaded', async () => {
    const unitOneText =
      '---\nname: B one\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow project-b-one version 1 format 1\n\n\n';
    const unitTwoText =
      '---\nname: B two\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow project-b-two version 1 format 1\n\n\n';
    const unitsForB: WorkflowUnit[] = [
      {
        name: 'project-b-one',
        group: 'project_owned',
        level_in_force: 'project',
        levels: [{ level: 'project', text: unitOneText, revision: 1, digest: 'sha256:b1' }],
      },
      {
        name: 'project-b-two',
        group: 'project_owned',
        level_in_force: 'project',
        levels: [
          { level: 'project', text: unitTwoText, revision: 1, digest: 'sha256:b2' },
          {
            level: 'machine',
            text: 'workflow project-b-two version 0 format 1\n',
            revision: 0,
            digest: 'sha256:b2m',
          },
        ],
      },
    ];
    const resolvers: Array<(units: WorkflowUnit[]) => void> = [];
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) => {
      if (project === 'project-b') {
        return new Promise<WorkflowUnit[]>((resolve) => {
          resolvers.push(resolve);
        });
      }
      return Promise.resolve(units);
    });
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({
      projectId: 'project-b',
      unitId: 'project-b-one',
      level: 'project',
    } as never);
    await waitFor(() => expect(resolvers).toHaveLength(1));
    await rerender({
      projectId: 'project-b',
      unitId: 'project-b-two',
      level: 'machine',
    } as never);
    await waitFor(() => expect(resolvers).toHaveLength(2));

    resolvers[0](unitsForB);
    await tick();
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    resolvers[1](unitsForB);
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue(
        'workflow project-b-two version 0 format 1\n',
      ),
    );
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=project-b-two&level=machine',
    );
  });

  it('retires a pending project load when history returns to the applied project', async () => {
    let resolveProjectB: ((units: WorkflowUnit[]) => void) | null = null;
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            resolveProjectB = resolve;
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    await waitFor(() => expect(resolveProjectB).not.toBeNull());
    await rerender({
      projectId: 'project-a',
      unitId: 'phase-6-finalize',
      level: 'project',
    } as never);
    resolveProjectB!(units);
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a'),
    );

    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
  });

  it('resolves a return to another unit of the displayed project before a pending project load', async () => {
    let resolveProjectB: ((units: WorkflowUnit[]) => void) | null = null;
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            resolveProjectB = resolve;
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    await waitFor(() => expect(resolveProjectB).not.toBeNull());
    await rerender({ projectId: 'project-a', unitId: 'epic', level: 'compiled' } as never);

    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue('workflow epic version 1 format 1'),
    );
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=epic&level=compiled',
    );
    resolveProjectB!([]);
    await tick();
    expect(screen.getByTestId('workflow-text')).toHaveValue('workflow epic version 1 format 1');
    expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a');
  });

  it('restarts the initial project read when history returns before it loads', async () => {
    const resolversA: Array<(units: WorkflowUnit[]) => void> = [];
    const resolversB: Array<(units: WorkflowUnit[]) => void> = [];
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) => {
      if (project === 'project-a') {
        return new Promise<WorkflowUnit[]>((resolve) => {
          resolversA.push(resolve);
        });
      }
      if (project === 'project-b') {
        return new Promise<WorkflowUnit[]>((resolve) => {
          resolversB.push(resolve);
        });
      }
      return Promise.resolve(units);
    });
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(resolversA).toHaveLength(1));

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    await waitFor(() => expect(resolversB).toHaveLength(1));
    resolversA[0]([]);
    await tick();

    await rerender({
      projectId: 'project-a',
      unitId: 'phase-6-finalize',
      level: 'project',
    } as never);
    await waitFor(() => expect(resolversA).toHaveLength(2));
    resolversB[0](units);
    await tick();
    resolversA[1](units);

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
    expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a');
  });

  it('keeps a newer leave prompt when an older project load rolls back', async () => {
    const resolversB: Array<(units: WorkflowUnit[]) => void> = [];
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            resolversB.push(resolve);
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({ projectId: 'project-b' });
    await waitFor(() => expect(resolversB).toHaveLength(1));
    await makeDirty(`${finalizeText}state draft\n`);
    await rerender({ projectId: null });
    expect(await screen.findByRole('button', { name: 'Discard the draft' })).toBeInTheDocument();

    resolversB[0](units);
    await tick();

    expect(screen.getByRole('button', { name: 'Discard the draft' })).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'Discard the draft' }));
    await waitFor(() => expect(workflows).toHaveBeenCalledWith(null));
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe(''),
    );
  });

  it('keeps the draft edited while a new empty scope is loading', async () => {
    let resolveProjectB: ((units: WorkflowUnit[]) => void) | null = null;
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            resolveProjectB = resolve;
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    await waitFor(() => expect(resolveProjectB).not.toBeNull());
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state draft\n` },
    });
    const drafted = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    resolveProjectB!([]);

    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a'),
    );
    expect(screen.getByTestId('workflow-text')).toHaveValue(drafted);
    const saved = JSON.parse(window.localStorage.getItem('pm_designer_draft') ?? '{}');
    expect(saved.text).toBe(drafted);
    expect(saved.projectId).toBe('project-a');
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
  });

  it('retires an initial load when the view closes before it returns', async () => {
    let resolveWorkflows: ((units: WorkflowUnit[]) => void) | null = null;
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation(
      () =>
        new Promise<WorkflowUnit[]>((resolve) => {
          resolveWorkflows = resolve;
        }),
    );
    window.history.replaceState(null, '', '/designer?project=project-a');
    const { unmount } = render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(resolveWorkflows).not.toBeNull());

    unmount();
    window.history.replaceState(null, '', '/overview');
    resolveWorkflows!(units);
    await tick();
    await Promise.resolve();
    await tick();

    expect(window.location.pathname + window.location.search).toBe('/overview');
  });

  it('clears the previous editor when the new scope has no units', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) =>
      project === 'project-b' ? [] : units,
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(''));
    expect(window.location.pathname + window.location.search).toBe('/designer?project=project-b');
    expect(screen.getByTestId('unit-new-recipe')).toBeInTheDocument();
  });

  it('restores the loaded unit and level when Stay cancels navigation', async () => {
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'project-a', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await makeDirty(`${finalizeText}state draft\n`);

    runtimeStore.update((s) => ({
      ...s,
      designerProjectId: 'project-b',
      designerUnitId: 'epic',
      designerLevel: 'compiled',
    }));
    await rerender({ projectId: 'project-b', unitId: 'epic', level: 'compiled' } as never);
    await fireEvent.click(await screen.findByRole('button', { name: 'Stay' }));

    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
    expect(get(runtimeStore).designerProjectId).toBe('project-a');
    expect(get(runtimeStore).designerUnitId).toBe('phase-6-finalize');
    expect(get(runtimeStore).designerLevel).toBe('project');
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
  });

  it('keeps a local selection in the route, so a rerender and a reload open it again', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows');
    const { rerender, unmount } = render(ProcessDesigner, {
      props: { projectId: 'project-a' },
    });
    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-a'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const select = screen.getByTestId('project-select') as HTMLSelectElement;
    await fireEvent.change(select, { target: { value: 'project-b' } });

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-b'));
    await waitFor(() => expect(select.value).toBe('project-b'));
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=phase-6-finalize&level=project',
    );

    // The store follows the selection, so the same prop comes back on a rerender with no reload.
    await rerender({ projectId: 'project-b' });
    expect(screen.queryByRole('button', { name: 'Stay' })).not.toBeInTheDocument();
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-b&unit=phase-6-finalize&level=project',
    );

    // A reload remounts the designer with the project the address bar now names.
    unmount();
    render(ProcessDesigner, { props: { projectId: 'project-b' } });
    await waitFor(() => expect(screen.getByTestId('project-select')).toHaveValue('project-b'));
  });

  it('moves the route to the project a restored draft names', async () => {
    localStorage.setItem(
      'pm_designer_draft',
      JSON.stringify({
        text: `${finalizeText}state draft\n`,
        unitName: 'phase-6-finalize',
        unitKind: 'subworkflow',
        projectId: 'project-a',
        savedAt: '2026-10-22T09:30:00Z',
      }),
    );
    const workflows = vi.spyOn(apiClient, 'getWorkflows');

    render(ProcessDesigner, { props: { projectId: 'project-b' } });

    await waitFor(() => expect(workflows).toHaveBeenCalledWith('project-a'));
    await waitFor(() =>
      expect(window.location.pathname + window.location.search).toBe(
        '/designer?project=project-a&unit=phase-6-finalize&level=project',
      ),
    );
    expect(get(runtimeStore).designerProjectId).toBe('project-a');
    await waitFor(() =>
      expect((screen.getByTestId('project-select') as HTMLSelectElement).value).toBe('project-a'),
    );
  });

  it('keeps the previous project and route when the new scope fails to load', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) => {
      if (project === 'project-b') {
        throw new Error('unreachable');
      }
      return units;
    });
    render(ProcessDesigner, { props: { projectId: 'project-a' } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const select = screen.getByTestId('project-select') as HTMLSelectElement;
    await fireEvent.change(select, { target: { value: 'project-b' } });

    await waitFor(() =>
      expect(screen.getByTestId('designer-notice')).toHaveTextContent('could not be loaded'),
    );
    expect(workflows).toHaveBeenCalledWith('project-b');
    await waitFor(() => expect(select.value).toBe('project-a'));
    expect(window.location.pathname + window.location.search).toBe(
      '/designer?project=project-a&unit=phase-6-finalize&level=project',
    );
    expect(get(runtimeStore).designerProjectId).toBe('project-a');
  });
});

describe('ProcessDesigner: the dialogs, the removal and the intake (PLAN-178 D2)', () => {
  /** @param locale the language the catalogue is loaded in */
  function useCatalogue(locale: 'de' | 'en'): void {
    currentLocale.set(locale);
    messagesStore.set(loadMessages(locale));
  }

  beforeEach(() => {
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
    });
  });

  afterEach(() => {
    useCatalogue('en');
  });

  /** Validates the open text and opens the placement's target choice. */
  async function openPlacement(): Promise<void> {
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
  }

  it('keeps the place dialog closed when it is dismissed with Escape during the comparison', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValueOnce(units);
    let resolveUnits: (value: WorkflowUnit[]) => void = () => {};
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await openPlacement();
    const dialog = screen.getByTestId('place-dialog');
    await fireEvent.click(within(dialog).getAllByRole('radio')[1]);
    // The comparison's own read stays open; the line of what is in force was read before it.
    workflows.mockImplementation(
      () =>
        new Promise<WorkflowUnit[]>((resolve) => {
          resolveUnits = resolve;
        }),
    );
    await fireEvent.click(screen.getByTestId('place-compare'));

    // The comparison is still in flight when the person dismisses the dialog.
    await fireEvent.keyDown(window, { key: 'Escape' });
    await waitFor(() => expect(screen.queryByTestId('place-dialog')).toBeNull());

    resolveUnits(units);
    await waitFor(() => expect(screen.queryByTestId('place-dialog')).toBeNull());
    expect(screen.queryByTestId('designer-diff')).not.toBeInTheDocument();
  });

  it.each(['en', 'de'] as const)(
    'names a failed comparison as a comparison, not as a landing, in %s',
    async (locale) => {
      useCatalogue(locale);
      const workflows = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValueOnce(units);
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

      // The target's units are read for the line of what is in force there, then for the comparison.
      workflows.mockRejectedValue(new ClientError('timeout'));
      await openPlacement();
      const dialog = screen.getByTestId('place-dialog');
      await fireEvent.click(within(dialog).getAllByRole('radio')[1]);
      await fireEvent.click(screen.getByTestId('place-compare'));

      const failed = await screen.findByTestId('designer-place-failed');
      expect(failed).toHaveTextContent(
        locale === 'en' ? 'The comparison failed:' : 'Der Vergleich ist fehlgeschlagen:',
      );
      expect(failed).not.toHaveTextContent(locale === 'en' ? 'The landing failed' : 'Landung');
      expect(failed).toHaveTextContent(
        locale === 'en' ? 'Nothing was placed.' : 'Es wurde nichts platziert.',
      );
    },
  );

  it('asks before it removes a unit and removes it only on confirm', async () => {
    const removeSpy = vi.spyOn(apiClient, 'removeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await chooseUnitAct('phase-6-finalize', 'remove');

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent(/Remove .* of phase-6-finalize\?/);
    // The unit's only copy is the project's: nothing below it holds the unit.
    expect(dialog).toHaveTextContent(
      'This unit is then gone from this machine; a process that calls it does not validate.',
    );
    expect(removeSpy).not.toHaveBeenCalled();

    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(removeSpy).toHaveBeenCalledWith(null, 'phase-6-finalize', 'sha256:pf6-m3'),
    );
    await waitFor(() => expect(screen.queryByTestId('confirm-dialog')).toBeNull());
    // The removed row was the dialog's opener, so the focus goes to the installed-units heading,
    // which outlives the list — never to the page body.
    expect(document.activeElement).toBe(
      screen.getByRole('heading', { level: 2, name: 'Start from an installed unit' }),
    );
  });

  it('keeps the place dialog open on Escape while the landing runs, and shows no empty footer row', async () => {
    let resolvePlace: (value: unknown) => void = () => {};
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(
      () =>
        new Promise((resolve) => {
          resolvePlace = resolve;
        }) as never,
    );
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    const confirm = await screen.findByTestId('place-confirm');
    // A click in the browser focuses the act first; only then does the footer's removal have a
    // focus to take away.
    confirm.focus();
    expect(document.activeElement).toBe(confirm);
    await fireEvent.click(confirm);

    const dialog = screen.getByTestId('place-dialog');
    await waitFor(() => expect(dialog).toHaveTextContent('Placing phase-6-finalize'));
    expect(dialog.querySelector('.dialog__footer')).toBeNull();
    // The act that held the focus went away with the footer: the focus returns to the dialog box.
    expect(document.activeElement).toBe(dialog);

    await fireEvent.keyDown(window, { key: 'Escape' });

    expect(screen.getByTestId('place-dialog')).toBeInTheDocument();
    resolvePlace({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    expect(await screen.findByTestId('designer-place-done')).toBeInTheDocument();
  });

  it('keeps the successor unit’s draft when an earlier placement lands after leaving it', async () => {
    const successorText =
      '---\nname: Landing PR\ndescription: A unit of the test.\ntype: subworkflow\nicon: phase.finalize\nentry: start\nexit: merged\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow landing.pull-request version 1 format 1\nstate landing.review\n  done -> merged\n\n\n';
    const successorUnit: WorkflowUnit = {
      ...units[0],
      name: 'landing.pull-request',
      group: 'axis_variant',
      level_in_force: 'machine',
      levels: [{ level: 'machine', text: successorText, revision: 2, digest: 'sha256:lp2' }],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([units[0], successorUnit]);
    let resolvePlace: (value: unknown) => void = () => {};
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(
      () =>
        new Promise((resolve) => {
          resolvePlace = resolve;
        }) as never,
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'pm-mcp-clients', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    const callerEdited = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await waitFor(() => expect(placeSpy).toHaveBeenCalled());
    expect(placeSpy).toHaveBeenCalledWith(
      'pm-mcp-clients',
      'phase-6-finalize',
      expect.objectContaining({ text: callerEdited }),
    );

    // The operator leaves the dirty caller draft for the successor unit and edits it while the
    // placement of the caller is still in flight.
    runtimeStore.update((s) => ({
      ...s,
      designerProjectId: 'pm-mcp-clients',
      designerUnitId: 'landing.pull-request',
      designerLevel: 'machine',
    }));
    await rerender({
      projectId: 'pm-mcp-clients',
      unitId: 'landing.pull-request',
      level: 'machine',
    } as never);
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(successorText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${successorText}state successor\n` },
    });
    const successorEdited = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;

    resolvePlace({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-busy', 'true'),
    );

    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toBe(
      successorEdited,
    );
    expect(JSON.parse(window.localStorage.getItem('pm_designer_draft') ?? '{}').text).toBe(
      successorEdited,
    );
    expect(screen.queryByTestId('designer-placed')).toBeNull();
    expect(screen.queryByTestId('place-dialog')).toBeNull();
  });

  it('ignores a placement result after the same unit reopens at another level', async () => {
    const machineText =
      '---\nname: Finalize machine\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow phase-6-finalize version 3 format 1\nstate finalize.machine\n\n\n';
    const multiLevel: WorkflowUnit = {
      ...units[0],
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        { level: 'machine', text: machineText, revision: 3, digest: 'sha256:pf6-m3' },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([multiLevel]);
    let resolvePlace: (value: unknown) => void = () => {};
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(
      () =>
        new Promise((resolve) => {
          resolvePlace = resolve;
        }) as never,
    );
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'pm-mcp-clients', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await waitFor(() => expect(placeSpy).toHaveBeenCalled());

    runtimeStore.update((s) => ({
      ...s,
      designerProjectId: 'pm-mcp-clients',
      designerUnitId: 'phase-6-finalize',
      designerLevel: 'machine',
    }));
    await rerender({
      projectId: 'pm-mcp-clients',
      unitId: 'phase-6-finalize',
      level: 'machine',
    } as never);
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(machineText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${machineText}state successor\n` },
    });
    const successorEdited = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;

    resolvePlace({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-busy', 'true'),
    );

    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toBe(
      successorEdited,
    );
    expect(JSON.parse(window.localStorage.getItem('pm_designer_draft') ?? '{}').text).toBe(
      successorEdited,
    );
    expect(screen.queryByTestId('designer-placed')).toBeNull();
    expect(screen.queryByTestId('place-dialog')).toBeNull();
  });

  it('closes the leave dialog on Escape and keeps the draft the person typed', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state drafted\n` },
    });
    // The edit stamps the draft's date and release, so the draft is read back from the editor.
    const drafted = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;

    await chooseUnitAct('epic', 'read');
    const leave = await screen.findByTestId('designer-leave-dialog');
    // A discard is a destructive act: the dialog names what it costs in the danger colour, with
    // its question as a plain title rather than in the danger tone.
    expect(leave).toHaveClass('dialog--danger');
    expect(leave).toHaveClass('dialog--plain-title');
    expect(leave).toHaveTextContent('The draft is thrown away; nothing is saved.');
    const dialogSheet = stylesheetOf(path.resolve(__dirname, '../components/Dialog.svelte'));
    expect(ruleOf(dialogSheet, '.dialog--danger.dialog--plain-title .dialog__title')).toContain(
      '--color-text-primary',
    );
    expect(dialogSheet).toMatch(
      /\.dialog--danger \.dialog__title,\s*\.dialog--danger \.dialog__consequences\s*\{[^}]*--color-danger/,
    );

    await fireEvent.keyDown(window, { key: 'Escape' });

    await waitFor(() => expect(screen.queryByTestId('designer-leave-dialog')).toBeNull());
    expect(screen.getByTestId('workflow-text')).toHaveValue(drafted);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
  });

  it('switches the intake from the keyboard', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const installed = screen.getByRole('radio', { name: 'Start from an installed unit' });
    installed.focus();
    await fireEvent.keyDown(installed, { key: 'ArrowRight' });

    expect(screen.getByRole('radio', { name: 'Upload a file' })).toBeChecked();
    expect(screen.getByTestId('designer-file-input')).toBeInTheDocument();
  });

  it('names the head’s project select apart from the intake’s choice', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByRole('combobox', { name: 'Checked against' })).toBe(
      screen.getByTestId('project-select'),
    );
    expect(
      screen.getByRole('radiogroup', { name: 'Where does the unit come from?' }),
    ).toBeInTheDocument();
  });

  it('links a hint and a label to the raw controls they describe', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));

    // The app's own button stands for the browser's control and carries its hint (WR2-252).
    const choose = screen.getByTestId('designer-file-choose');
    expect(choose.getAttribute('aria-describedby')).toContain('designer-file-hint');
    expect(document.getElementById('designer-file-hint')).toHaveTextContent('a .pmwf file');
    expect(screen.getByTestId('designer-file-input').closest('[hidden]')).not.toBeNull();

    const icon = screen.getByTestId('frontmatter-icon');
    expect(icon).toHaveAttribute('id', 'designer-icon');
    expect(screen.getByLabelText('Icon')).toBe(icon);
  });

  it('binds the comparison to the target it was asked for, so a later choice cannot place elsewhere', async () => {
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'pm-mcp-clients',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    const workflows = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValueOnce(units);
    let resolveUnits: (value: WorkflowUnit[]) => void = () => {};
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await openPlacement();
    const dialog = screen.getByTestId('place-dialog');
    await fireEvent.click(within(dialog).getAllByRole('radio')[1]);
    // The comparison's own read stays open; the line of what is in force was read before it.
    workflows.mockImplementation(
      () =>
        new Promise<WorkflowUnit[]>((resolve) => {
          resolveUnits = resolve;
        }),
    );
    await fireEvent.click(screen.getByTestId('place-compare'));

    // The radios hold while the comparison runs: the choice cannot drift under the answer.
    expect(within(dialog).getAllByRole('radio')[0]).toBeDisabled();
    resolveUnits(units);
    await screen.findByTestId('designer-diff');

    await fireEvent.click(screen.getByTestId('place-confirm'));
    await waitFor(() => expect(placeSpy).toHaveBeenCalled());
    // The placement goes to the target the difference was computed for.
    expect(placeSpy.mock.calls[0][0]).toBe('pm-mcp-clients');
  });

  it('keeps a removal on the scope it was asked for when the designer changes project meanwhile', async () => {
    const removeSpy = vi.spyOn(apiClient, 'removeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent('machine');

    // The project changes behind the open confirmation: the removal stays on the asked-for scope.
    await fireEvent.change(screen.getByTestId('project-select'), {
      target: { value: 'pm-mcp-clients' },
    });
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(removeSpy).toHaveBeenCalledWith(null, 'phase-6-finalize', 'sha256:pf6-m3'),
    );
  });

  it('keeps the removal refresh out of a project switch that is still loading', async () => {
    let settleRemove: (value: unknown) => void = () => {};
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockReturnValue(
      new Promise((resolve) => {
        settleRemove = resolve;
      }) as never,
    );
    const resolversB: Array<(units: WorkflowUnit[]) => void> = [];
    const workflows = vi.mocked(apiClient.getWorkflows);
    workflows.mockReset();
    workflows.mockImplementation((project) =>
      project === 'project-b'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            resolversB.push(resolve);
          })
        : Promise.resolve(units),
    );
    const { rerender } = render(ProcessDesigner, { props: { projectId: null } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    await rerender({ projectId: 'project-b' });
    await waitFor(() => expect(resolversB).toHaveLength(1));
    settleRemove({ unit: 'phase-6-finalize', target: 'machine', status: 'landed', steps: [] });
    await tick();
    await tick();

    // The removal's refresh must not start a second read for B or roll the switch back.
    expect(resolversB).toHaveLength(1);
    resolversB[0](units);
    await waitFor(() =>
      expect(window.location.pathname + window.location.search).toBe(
        '/designer?project=project-b&unit=phase-6-finalize&level=project',
      ),
    );
    expect(screen.getByTestId('designer-checked')).toHaveTextContent('checked against project-b');
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    expect(get(runtimeStore).designerProjectId).toBe('project-b');
  });

  it('closes the removal confirmation on Cancel without removing anything', async () => {
    const removeSpy = vi.spyOn(apiClient, 'removeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await chooseUnitAct('phase-6-finalize', 'remove');
    await fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    await waitFor(() => expect(screen.queryByTestId('confirm-dialog')).toBeNull());
    expect(removeSpy).not.toHaveBeenCalled();
    await openUnitMenu('phase-6-finalize');
    expect(screen.getByTestId('action-unit-remove-phase-6-finalize')).toBeInTheDocument();
  });

  it('retires a comparison still in flight when another unit replaces the text', async () => {
    const workflows = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValueOnce(units);
    let resolveUnits: (value: WorkflowUnit[]) => void = () => {};
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await openPlacement();
    const dialog = screen.getByTestId('place-dialog');
    await fireEvent.click(within(dialog).getAllByRole('radio')[1]);
    // The comparison's own read stays open; the line of what is in force was read before it.
    workflows.mockImplementation(
      () =>
        new Promise<WorkflowUnit[]>((resolve) => {
          resolveUnits = resolve;
        }),
    );
    await fireEvent.click(screen.getByTestId('place-compare'));

    // Another unit opens while the comparison runs: the answer belongs to the closed dialogue.
    await chooseUnitAct('epic', 'read');
    await waitFor(() => expect(screen.getByTestId('designer-unit')).toHaveTextContent('epic'));

    resolveUnits(units);
    await waitFor(() => expect(screen.queryByTestId('place-dialog')).toBeNull());
    expect(screen.queryByTestId('designer-diff')).not.toBeInTheDocument();
  });

  it('names the radio group of the place dialog with its question', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await openPlacement();

    expect(
      screen.getByRole('group', { name: 'Where should phase-6-finalize be in force?' }),
    ).toBeInTheDocument();
  });

  it('opens the place dialog at the wide size the difference needs, and the dialog owns that width', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await openPlacement();

    expect(screen.getByTestId('place-dialog')).toHaveClass('dialog--wide');
    // The rule is the dialog's own: a caller cannot win a cascade against it.
    const wide = rulesOf(
      styleOf(path.resolve(__dirname, '../components/Dialog.svelte')),
      '.dialog--wide',
    );
    expect(wide.join(' ')).toContain('inline-size: min(1000px, 100%)');
  });

  it('says why a removal ended as failed and leaves the list, editor and draft as they were', async () => {
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockResolvedValueOnce({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'failed',
      steps: [],
      reason: 'The unit is in use.',
    } as never);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state kept\n` },
    });
    const draft = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    const savedDraft = localStorage.getItem('pm_designer_draft');
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('remove-error')).toHaveTextContent('The unit is in use.');
    expect(screen.getByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('workflow-text')).toHaveValue(draft);
    expect(localStorage.getItem('pm_designer_draft')).toBe(savedDraft);
    expect(screen.getByTestId('unit-row-phase-6-finalize')).toBeInTheDocument();
  });

  it('says that the outcome of a lost removal is not known and keeps everything as it was', async () => {
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockRejectedValueOnce(new ClientError('timeout'));
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('remove-error')).toHaveTextContent(
      'The removal was sent but not confirmed; check the installed units before you remove it again.',
    );
    expect(screen.getByTestId('confirm-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    expect(screen.getByTestId('unit-row-phase-6-finalize')).toBeInTheDocument();
  });

  it('names the reason and the findings of a refused removal inside the confirmation', async () => {
    const refusal = Object.assign(new Error('unit_invalid'), {
      status: 409,
      body: {
        error: 'unit_invalid',
        message: 'the unit has findings',
        findings: [
          {
            stage: 'rules',
            rule: 'INV-GEN-1',
            line: 6,
            column: 1,
            severity: 'error',
            message: 'the interface of the replaced unit is kept',
          },
        ],
      },
    });
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockRejectedValueOnce(refusal);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('remove-error')).toHaveTextContent(
      'Open the findings, fix them and validate the unit again',
    );
    const findings = screen.getByTestId('remove-findings');
    expect(findings).toHaveTextContent('INV-GEN-1');
    expect(findings).toHaveTextContent('6: the interface of the replaced unit is kept');
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
  });

  it('shows the standing copy of a conflicting removal, leaves the text as it was, and retries with its digest', async () => {
    const changedText = finalizeText.replace('name: Finalize', 'name: Finalize changed');
    const standing = {
      ...units[0],
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        { level: 'machine', text: changedText, revision: 4, digest: 'sha256:pf6-m3-new' },
      ],
    };
    const conflict = Object.assign(new Error('conflict'), {
      status: 409,
      body: { error: 'conflict', message: 'changed', current: standing },
    });
    const removeSpy = vi
      .spyOn(apiClient, 'removeWorkflowUnit')
      .mockRejectedValueOnce(conflict)
      .mockResolvedValueOnce({
        unit: 'phase-6-finalize',
        target: 'machine',
        status: 'landed',
        steps: ['written'],
      });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    await fireEvent.click(within(dialog).getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('remove-error')).toHaveTextContent(
      'The unit changed meanwhile: nothing was removed.',
    );
    expect(screen.getByTestId('remove-conflict-copy')).toHaveTextContent(
      "this machine's copy, revision 4 · sha256:pf6-m3-new stands.",
    );
    expect(screen.getByTestId('remove-conflict-diff')).toHaveTextContent('name: Finalize changed');
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    expect(screen.getByTestId('unit-row-phase-6-finalize')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() =>
      expect(removeSpy).toHaveBeenLastCalledWith(null, 'phase-6-finalize', 'sha256:pf6-m3-new'),
    );
  });

  it('offers no removal where the scope has no copy of its own', async () => {
    const machineOnly: WorkflowUnit = {
      ...units[0],
      levels: [{ level: 'machine', text: finalizeText, revision: 3, digest: 'sha256:pf6-m3' }],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([machineOnly, units[1]]);
    const { unmount } = render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await openUnitMenu('phase-6-finalize');
    expect(screen.queryByTestId('action-unit-remove-phase-6-finalize')).toBeNull();
    unmount();

    const defaultOnly: WorkflowUnit = {
      ...units[0],
      levels: [
        { level: 'default', text: defaultFinalizeText, revision: 1, digest: 'sha256:pf6-d1' },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([defaultOnly]);
    render(ProcessDesigner);
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue(defaultFinalizeText),
    );
    await openUnitMenu('phase-6-finalize');
    expect(screen.queryByTestId('action-unit-remove-phase-6-finalize')).toBeNull();
  });

  it('names the project by its display name in the confirmation of a removal', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'api-sheriff',
          display_name: 'API-Sheriff',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    const projectOnly: WorkflowUnit = {
      ...units[0],
      name: 'phase-6-finalize',
      levels: [{ level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' }],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([projectOnly]);
    render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await chooseUnitAct('phase-6-finalize', 'remove');
    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent("Remove the project's copy of phase-6-finalize?");
    expect(dialog).toHaveTextContent('This unit is then gone from API-Sheriff');
    expect(dialog).not.toHaveTextContent('gone from api-sheriff');
  });

  it('keeps the project choice filled when the first read of the units fails', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValueOnce(new ClientError('timeout'));
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'api-sheriff',
          display_name: 'API-Sheriff',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await screen.findByText('The workflow units could not be loaded.');

    expect(screen.getByRole('option', { name: 'API-Sheriff' })).toBeInTheDocument();
    expect(screen.getByTestId('project-select')).toHaveValue('api-sheriff');
  });

  it('keeps the address where the operator went when a placing answers after a route change', async () => {
    let resolvePlace: (value: unknown) => void = () => {};
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(
      () =>
        new Promise((resolve) => {
          resolvePlace = resolve;
        }) as never,
    );
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state placed\n` },
    });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    const targetDialog = screen.getByTestId('place-dialog');
    await fireEvent.click(within(targetDialog).getByRole('radio', { name: /On this machine/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    expect(placeSpy).toHaveBeenCalled();
    const readsAtConfirm = vi.mocked(apiClient.getWorkflows).mock.calls.length;

    // The route changed while the placing ran: Back moved the designer away from its target.
    const destination = '/designer?project=project-b';
    window.history.replaceState(null, '', destination);
    await rerender({ projectId: 'project-b' });
    resolvePlace({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      author: 'Oliver Wolff',
      digest: 'sha256:placed',
    });
    expect(await screen.findByTestId('designer-place-done')).toHaveTextContent(
      'Placed on this machine:',
    );
    expect(vi.mocked(apiClient.getWorkflows).mock.calls).toHaveLength(readsAtConfirm);
    expect(`${window.location.pathname}${window.location.search}`).toBe(destination);
  });
});

describe('ProcessDesigner workspace: the panes switch on its own width (PLAN-210 D1)', () => {
  const stylesheet = stylesheetOf(path.resolve(__dirname, 'ProcessDesigner.svelte'));
  const twoPanes = '@container designer (min-width: 45rem)';
  const threePanes = '@container designer (min-width: 64rem)';
  const outsideContainers = (): string => withoutBlocks(stylesheet, twoPanes, threePanes);

  it('makes the designer the named inline-size container of its workspace', () => {
    const designer = ruleOf(outsideContainers(), '.designer');

    expect(designer).toMatch(/container-name:\s*designer\s*;/);
    expect(designer).toMatch(/container-type:\s*inline-size\s*;/);
  });

  it('puts the text and the structure side by side from 45rem', () => {
    const workspace = ruleOf(blockOf(stylesheet, twoPanes), '.designer__workspace');

    expect(workspace).toMatch(/grid-template-columns:\s*minmax\(20rem, 1fr\) 22\.5rem;/);
    expect(workspace).toMatch(/'text structure'/);
  });

  it('stands the panel, the text and the flow side by side only from 64rem', () => {
    const workspace = ruleOf(blockOf(stylesheet, threePanes), '.designer__workspace');

    expect(workspace).toMatch(/grid-template-columns:\s*17rem minmax\(20rem, 1fr\) 26\.25rem;/);
    expect(workspace).toMatch(/'units text structure'/);
  });

  it('keeps every multi-pane column rule inside a container query', () => {
    expect(outsideContainers()).not.toMatch(/grid-template-columns:\s*17rem/);
  });

  it('drops the viewport breakpoints the panes used to read', () => {
    expect(stylesheet).not.toMatch(/@media[^{]*max-width:\s*900px/);
    expect(stylesheet).not.toMatch(/639px/);
    expect(stylesheet).not.toMatch(/calc\(62\.5rem \+ 2px\)/);
  });

  it('fills the frame body instead of the viewport height', () => {
    expect(ruleOf(outsideContainers(), '.designer')).not.toMatch(/height:\s*100vh/);
  });
});

describe('ProcessDesigner: the route, the ways in and call addresses (PLAN-14 D1)', () => {
  const compiledText =
    '---\nname: Finalize\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: plan-marshall\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n';
  const machineText =
    '---\nname: Commit\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow git.commit_and_push version 1 format 1\n\n\n';
  const multiLevelUnit: WorkflowUnit = {
    ...units[0],
    levels: [
      { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
      {
        level: 'machine',
        text: 'workflow phase-6-finalize version 3 format 1\n',
        revision: 2,
        digest: 'sha256:pf6-m2',
      },
      { level: 'default', text: compiledText, revision: 1, digest: 'sha256:pf6-d1' },
    ],
  };
  const machineUnit: WorkflowUnit = {
    name: 'git.commit_and_push',
    group: 'recipe',
    level_in_force: 'machine',
    frontmatter: {
      display_name: 'Commit and Push',
      description: 'Commits and pushes.',
      type: 'recipe',
      icon: 'git.commit',
      entries: ['commit'],
      exits: ['done'],
      author: 'Oliver Wolff',
      release: '0.9.0',
      signed: false,
    },
    levels: [
      {
        level: 'project',
        text: 'workflow git.commit_and_push version 9 format 1\n',
        revision: 9,
        digest: 'sha256:gcp-p9',
      },
      {
        level: 'default',
        text: 'workflow git.commit_and_push version 0 format 1\n',
        revision: 0,
        digest: 'sha256:gcp-d0',
      },
      { level: 'machine', text: machineText, revision: 1, digest: 'sha256:gcp-m1' },
    ],
  };

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([multiLevelUnit, machineUnit]);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: ['start'],
        exits: ['merged'],
        states: [
          {
            id: 'finalize.review',
            kind: 'state',
            outcomes: [],
            calls: ['git.commit_and_push'],
          },
        ],
      },
    });
  });

  it('opens a unit at the compiled level read-only and removes the scope copy from its row', async () => {
    render(ProcessDesigner, {
      props: {
        projectId: 'pm-mcp-clients',
        unitId: 'phase-6-finalize',
        level: 'compiled',
      } as never,
    });

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(compiledText));
    const editor = screen.getByTestId('workflow-text');
    expect(editor).toHaveAttribute('readonly');
    expect(screen.queryByTestId('place-button')).toBeNull();
    expect(screen.getByTestId('designer-head-level')).toHaveTextContent('the compiled default');

    // Viewing the compiled default does not hide the removal of the project's own copy.
    await fireEvent.click(screen.getByTestId('unit-menu-phase-6-finalize'));
    expect(screen.getByTestId('action-unit-remove-phase-6-finalize')).toBeInTheDocument();
    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' });
    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
    expect(screen.queryByTestId('designer-author-input')).toBeNull();
  });

  it('drops a validation result for a level the editor has already left', async () => {
    let resolveValidation: (value: WorkflowValidationResult) => void = () => {};
    const validationPromise = new Promise<WorkflowValidationResult>((resolve) => {
      resolveValidation = resolve;
    });
    const validation = vi
      .spyOn(apiClient, 'validateWorkflow')
      .mockImplementation(() => validationPromise);
    const { rerender } = render(ProcessDesigner, {
      props: { projectId: 'pm-mcp-clients', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(validation).toHaveBeenCalled());

    await rerender({
      projectId: 'pm-mcp-clients',
      unitId: 'phase-6-finalize',
      level: 'machine',
    } as never);
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue(
        'workflow phase-6-finalize version 3 format 1\n',
      ),
    );
    resolveValidation(validResult);
    await validationPromise;
    await tick();

    expect(screen.queryByTestId('validation-valid')).toBeNull();
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');
  });

  it('opens a call target at its level_in_force and writes unit and level through the rail and the outline', async () => {
    const user = userEvent.setup();
    render(ProcessDesigner, {
      props: { projectId: 'pm-mcp-clients', unitId: 'phase-6-finalize', level: 'project' } as never,
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));

    await fireEvent.click(
      await screen.findByTestId('rail-open-finalize.review-git.commit_and_push'),
    );
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(machineText));
    let params = new URLSearchParams(window.location.search);
    expect(params.get('unit')).toBe('git.commit_and_push');
    expect(params.get('level')).toBe('machine');

    // Return to the caller through its menu and open the call again from the outline with Enter.
    await fireEvent.click(screen.getByTestId('unit-menu-phase-6-finalize'));
    await fireEvent.click(await screen.findByTestId('action-unit-open-phase-6-finalize'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await fireEvent.click(
      within(await screen.findByTestId('designer-view-switch')).getByRole('radio', {
        name: 'Outline',
      }),
    );

    const call = await screen.findByTestId('outline-call-finalize.review-git.commit_and_push');
    call.focus();
    await user.keyboard('{Enter}');
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(machineText));
    params = new URLSearchParams(window.location.search);
    expect(params.get('unit')).toBe('git.commit_and_push');
    expect(params.get('level')).toBe('machine');
  });
});

describe('ProcessDesigner: the left panel and the drawer (PLAN-14 D2)', () => {
  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
  });

  it('lays out one left panel with three tabs, named regions and the frontmatter out of the structure', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const tabs = screen.getAllByRole('tab');
    expect(tabs.map((tab) => tab.textContent?.trim())).toEqual([
      'Units',
      'Building blocks',
      'About',
    ]);
    expect(screen.getByRole('tab', { name: 'Units' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Building blocks' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'About' })).toBeInTheDocument();

    expect(screen.getByTestId('panel-about')).toHaveAttribute('hidden');
    expect(screen.getByTestId('structure-pane')).not.toContainElement(
      screen.getByTestId('frontmatter-name'),
    );
    expect(
      screen.getByRole('complementary', { name: 'Units, building blocks and about' }),
    ).toBeInTheDocument();
    const complementary = screen.getAllByRole('complementary');
    expect(complementary.every((element) => element.getAttribute('aria-label'))).toBe(true);
    const names = complementary.map((element) => element.getAttribute('aria-label'));
    expect(new Set(names).size).toBe(names.length);
  });

  it('fires the Flow / Outline switch on Alt+O from the panel, never from the text editor', async () => {
    const user = userEvent.setup();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('flow-rail');

    const unitsTab = screen.getByRole('tab', { name: 'Units' });
    unitsTab.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByRole('tree')).toBeInTheDocument();

    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    editor.focus();
    await user.keyboard('{Alt>}o{/Alt}');
    expect(screen.getByTestId('flow-rail')).toBeInTheDocument();
    expect(screen.queryByRole('tree')).toBeNull();
  });

  it('opens the drawer from the text head and closes it on Escape and when the focus leaves', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const panel = screen.getByTestId('designer-panel');
    expect(panel).toHaveAttribute('data-drawer-open', 'false');
    await fireEvent.click(screen.getByTestId('panel-open'));
    expect(panel).toHaveAttribute('data-drawer-open', 'true');

    await fireEvent.keyDown(panel, { key: 'Escape' });
    await tick();
    expect(panel).toHaveAttribute('data-drawer-open', 'false');
    expect(document.activeElement).toBe(screen.getByTestId('panel-open'));

    await fireEvent.click(screen.getByTestId('panel-open'));
    expect(panel).toHaveAttribute('data-drawer-open', 'true');
    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
    await fireEvent.keyDown(screen.getByTestId('frontmatter-name'), { key: 'Escape' });
    await tick();
    expect(panel).toHaveAttribute('data-drawer-open', 'false');
    expect(document.activeElement).toBe(screen.getByTestId('panel-open'));

    await fireEvent.click(screen.getByTestId('panel-open'));
    expect(panel).toHaveAttribute('data-drawer-open', 'true');
    const inside = screen.getByRole('tab', { name: 'Units' });
    const outside = screen.getByTestId('validate-button');
    await fireEvent.focusOut(inside, { relatedTarget: outside });
    expect(panel).toHaveAttribute('data-drawer-open', 'false');
  });

  it('does not offer draft creation in phone mode', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockReturnValue({
      matches: true,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }) as unknown as typeof window.matchMedia;
    const copyableUnit: WorkflowUnit = {
      ...units[0],
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        {
          level: 'default',
          text: 'workflow phase-6-finalize version 1 format 1',
          revision: 1,
          digest: 'sha256:pf6-d1',
        },
      ],
    };
    const recipeUnit: WorkflowUnit = {
      name: 'my-recipe',
      group: 'recipe',
      level_in_force: 'project',
      levels: [
        {
          level: 'project',
          text: 'workflow my-recipe version 1 format 1',
          revision: 1,
          digest: 'sha256:recipe',
        },
      ],
    };
    try {
      vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([copyableUnit, recipeUnit]);
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

      expect(screen.queryByTestId('unit-new-recipe')).toBeNull();
      await openUnitMenu('phase-6-finalize');
      expect(screen.queryByTestId('action-unit-copy-phase-6-finalize')).toBeNull();
      expect(screen.getByTestId('action-unit-open-phase-6-finalize')).toBeInTheDocument();
    } finally {
      window.matchMedia = original;
    }
  });
});

describe('ProcessDesigner: the units tab and the head (PLAN-14 D3)', () => {
  const rowUnits: WorkflowUnit[] = [
    {
      ...units[0],
      name: 'phase-6-finalize',
      group: 'project_owned',
      level_in_force: 'project',
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        { level: 'machine', text: finalizeText, revision: 3, digest: 'sha256:pf6-m3' },
        { level: 'default', text: defaultFinalizeText, revision: 1, digest: 'sha256:pf6-d1' },
      ],
    },
    {
      name: 'landing.pull-request',
      group: 'axis_variant',
      level_in_force: 'machine',
      frontmatter: {
        display_name: 'Landing Pull Request',
        description: 'Lands the plan.',
        type: 'subworkflow',
        icon: 'axis.landing.pr',
        entries: ['start'],
        exits: ['merged'],
        author: 'Oliver Wolff',
        release: '0.9.0',
        signed: false,
      },
      levels: [
        {
          level: 'machine',
          text: 'workflow landing.pull-request version 1 format 1\n',
          revision: 1,
          digest: 'sha256:lp-m1',
        },
      ],
    },
    {
      name: 'git.commit_and_push',
      group: 'recipe',
      level_in_force: 'machine',
      frontmatter: {
        display_name: 'Commit and Push',
        description: 'Commits and pushes.',
        type: 'recipe',
        icon: 'git.commit',
        entries: ['commit'],
        exits: ['done'],
        author: 'Oliver Wolff',
        release: '0.9.0',
        signed: false,
      },
      levels: [
        {
          level: 'machine',
          text: 'workflow git.commit_and_push version 1 format 1\n',
          revision: 1,
          digest: 'sha256:gcp-m1',
        },
      ],
    },
    units[1],
  ];

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(rowUnits);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
  });

  it('groups the units, puts their acts in a RowMenu and names the open unit’s level in the head', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    expect(screen.getByTestId('unit-group-project_owned')).toHaveTextContent(
      'phases and project-owned',
    );
    expect(screen.getByTestId('unit-group-axis_variant')).toHaveTextContent('axis variants');
    expect(screen.getByTestId('unit-group-recipe')).toHaveTextContent('recipes');
    expect(screen.getByTestId('unit-group-compiled_only')).toHaveTextContent('compiled only');

    expect(screen.getByTestId('units-list')).toHaveClass('list-rows');
    const row = screen.getByTestId('unit-row-phase-6-finalize');
    expect(row).toHaveClass('list-row');
    expect(row).toHaveAttribute('aria-current', 'true');
    expect(screen.getByTestId('unit-row-landing.pull-request')).not.toHaveAttribute('aria-current');
    expect(
      screen.getByTestId('unit-icon-epic').querySelector('.workflow-icon')?.getAttribute('style'),
    ).toContain(workflowIconUrl('unit.epic'));
    expect(screen.getByTestId('unit-level-phase-6-finalize')).toHaveTextContent(
      "the project's copy",
    );
    expect(screen.getByTestId('unit-level-landing.pull-request')).toHaveTextContent(
      "this machine's copy",
    );
    expect(screen.getByTestId('unit-level-epic')).toHaveTextContent('read only');

    expect(screen.getByTestId('designer-head-level')).toHaveTextContent("the project's copy");
    expect(
      within(screen.getByTestId('project-select')).getByRole('option', {
        name: "this machine's projects",
      }),
    ).toBeInTheDocument();

    // A press on the row opens the unit (WR2-281); every other act stays in the menu.
    expect(screen.getByTestId('unit-open-phase-6-finalize')).toHaveTextContent('phase-6-finalize');
    expect(screen.queryByTestId('unit-remove-phase-6-finalize')).toBeNull();
    await openUnitMenu('phase-6-finalize');
    expect(screen.getByTestId('action-unit-open-phase-6-finalize')).toBeInTheDocument();
    expect(screen.getByTestId('action-unit-copy-phase-6-finalize')).toBeInTheDocument();
    expect(screen.getByTestId('action-unit-remove-phase-6-finalize')).toBeInTheDocument();
    await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' });

    const recipes = screen.getByTestId('unit-group-recipe');
    const newRecipe = within(recipes).getByTestId('unit-new-recipe');
    const recipeList = recipes.querySelector('ul');
    expect(recipeList).not.toBeNull();
    expect(newRecipe.compareDocumentPosition(recipeList!)).toBe(Node.DOCUMENT_POSITION_FOLLOWING);

    const sheet = stylesheetOf(path.resolve(__dirname, 'ProcessDesigner.svelte'));
    const selected = ruleOf(sheet, '.designer__unit-row--active');
    expect(selected).toContain('--color-brand-subtle');
    expect(selected).toMatch(/border-inline-start:\s*3px solid var\(--color-brand\)/);
  });

  it('starts an editable draft from a compiled default copy', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    await chooseUnitAct('phase-6-finalize', 'copy');
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue(defaultFinalizeText),
    );
    const editor = screen.getByTestId('workflow-text');
    expect(editor).not.toHaveAttribute('readonly');
    expect(coreRefusal((editor as HTMLTextAreaElement).value)).toBeNull();
    expect(screen.getByTestId('place-button')).toBeInTheDocument();
  });

  it('gives the units list one Tab stop and moves its focus with the arrow keys', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    const first = screen.getByTestId('unit-menu-phase-6-finalize');
    const second = screen.getByTestId('unit-menu-landing.pull-request');
    expect(first).toHaveAttribute('tabindex', '0');
    expect(second).toHaveAttribute('tabindex', '-1');

    first.focus();
    await fireEvent.keyDown(first, { key: 'ArrowDown' });
    await waitFor(() => expect(second).toHaveFocus());
    expect(second).toHaveAttribute('tabindex', '0');
    expect(first).toHaveAttribute('tabindex', '-1');
    await fireEvent.keyDown(second, { key: 'ArrowUp' });
    await waitFor(() => expect(first).toHaveFocus());
    expect(first).toHaveAttribute('tabindex', '0');
  });

  it('orders the units list Tab stop by the groups it draws, not by the served order', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      rowUnits[3],
      rowUnits[1],
      rowUnits[0],
      rowUnits[2],
    ]);
    render(ProcessDesigner);
    await waitFor(() =>
      expect(screen.getByTestId('unit-menu-phase-6-finalize')).toBeInTheDocument(),
    );

    const first = screen.getByTestId('unit-menu-phase-6-finalize');
    const second = screen.getByTestId('unit-menu-landing.pull-request');
    expect(first).toHaveAttribute('tabindex', '0');
    expect(screen.getByTestId('unit-menu-epic')).toHaveAttribute('tabindex', '-1');
    first.focus();
    await fireEvent.keyDown(first, { key: 'ArrowDown' });
    await waitFor(() => expect(second).toHaveFocus());
  });

  it('keeps A new recipe in the panel when no unit is installed', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([]);
    render(ProcessDesigner);

    const recipeGroup = await screen.findByTestId('unit-group-recipe');
    expect(within(recipeGroup).getByTestId('unit-new-recipe')).toBeInTheDocument();
    expect(screen.queryByTestId('unit-group-project_owned')).toBeNull();
  });

  it('renders a group the client does not know yet after the known groups', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...rowUnits[1], name: 'new-kind-unit', group: 'future_group', level_in_force: 'machine' },
      rowUnits[0],
    ]);
    render(ProcessDesigner);

    const group = await screen.findByTestId('unit-group-future_group');
    expect(within(group).getByTestId('unit-row-new-kind-unit')).toBeInTheDocument();
    expect(within(group).getByText('future_group')).toBeInTheDocument();
    expect(screen.getByTestId('unit-row-phase-6-finalize')).toBeInTheDocument();
  });

  it('restores a legacy compiled-default draft as an editable copy', async () => {
    const defaultText =
      '---\nname: Finalize\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: plan-marshall\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n';
    const copyUnit: WorkflowUnit = {
      ...rowUnits[0],
      level_in_force: 'default',
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        { level: 'default', text: defaultText, revision: 1, digest: 'sha256:pf6-d1' },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([copyUnit]);
    localStorage.setItem(
      'pm_designer_draft',
      JSON.stringify({
        text: defaultText,
        unitName: 'phase-6-finalize',
        unitKind: 'subworkflow',
        projectId: null,
        savedAt: '2026-01-01T00:00:00.000Z',
      }),
    );

    render(ProcessDesigner);

    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(defaultText));
    expect(screen.getByTestId('workflow-text')).not.toHaveAttribute('readonly');
    expect(screen.getByTestId('place-button')).toBeInTheDocument();
  });

  it('restores a draft started from a compiled default copy as editable', async () => {
    const defaultText =
      '---\nname: Finalize\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: plan-marshall\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n';
    const copyUnit: WorkflowUnit = {
      ...rowUnits[0],
      level_in_force: 'default',
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        { level: 'default', text: defaultText, revision: 1, digest: 'sha256:pf6-d1' },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([copyUnit]);
    const { unmount } = render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(defaultText));
    expect(screen.getByTestId('workflow-text')).toHaveAttribute('readonly');

    await chooseUnitAct('phase-6-finalize', 'copy');
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).not.toHaveAttribute('readonly'),
    );
    await waitFor(() =>
      expect(JSON.parse(window.localStorage.getItem('pm_designer_draft') ?? '{}').copied).toBe(
        true,
      ),
    );

    unmount();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(defaultText));
    expect(screen.getByTestId('workflow-text')).not.toHaveAttribute('readonly');
    expect(screen.getByTestId('place-button')).toBeInTheDocument();
  });
});

describe('ProcessDesigner: the about tab (PLAN-14 D5)', () => {
  const describedText = [
    '---',
    'name: Finalize',
    'description: Settles the plan.',
    'type: subworkflow',
    'icon: phase.finalize',
    'entry: start',
    'entry_description: The plan starts.',
    'exit: merged',
    'exit_description: The change merged.',
    'modification_date: 2026-10-14',
    'version: 0.9.0',
    'author: Oliver Wolff',
    '---',
    'workflow phase-6-finalize version 5 format 1',
    'state finalize.review',
    '  done -> merged',
  ].join('\n');
  const describedUnit: WorkflowUnit = {
    ...units[0],
    levels: [{ level: 'project', text: describedText, revision: 4, digest: 'sha256:pf6-p4' }],
  };

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([describedUnit]);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-NAME-1',
          line: 2,
          column: 1,
          severity: 'error',
          message: 'the name is refused',
        },
      ],
    });
  });

  it.each([
    'designer-paste',
    'workflow-text',
    'frontmatter-entry-description-start',
    'frontmatter-exit-description-merged',
  ])('offers no microphone at %s, which holds no prose of the operator', async (testid) => {
    allowDictation();
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(describedText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('validation-summary');
    if (testid.startsWith('frontmatter')) {
      await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
    }

    expect(microphoneOf(await screen.findByTestId(testid))).toBeNull();
    expect(screen.queryAllByTestId('voice-start')).toEqual([]);
  });

  it('marks the field a finding names, not an indented line that begins like it', async () => {
    const text = describedText.replace(
      '  The plan starts.',
      '  The plan starts.\n  author: is told here',
    );
    const line = text.split('\n').indexOf('author: Oliver Wolff') + 1;
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...units[0], levels: [{ ...units[0].levels[0], text }] },
    ]);
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          severity: 'error',
          rule: 'INV-AUTHOR-1',
          message: 'no author',
          line,
          column: 1,
        },
      ],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(text));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('validation-summary');

    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
    expect(screen.getByTestId('frontmatter-finding-author')).toHaveTextContent('INV-AUTHOR-1');
  });

  it('puts the frontmatter in the About tab, marks a field with a finding and lists entries and exits with their descriptions', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(describedText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('validation-summary');

    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
    expect(screen.getByTestId('panel-about')).not.toHaveAttribute('hidden');
    expect(screen.getByTestId('frontmatter-finding-name')).toHaveTextContent('✗');
    expect(screen.getByTestId('frontmatter-finding-name')).toHaveTextContent('INV-NAME-1');
    expect(screen.queryByTestId('frontmatter-finding-description')).toBeNull();

    const entry = screen.getByTestId('frontmatter-entry-start');
    expect(entry).toHaveTextContent('start');
    // The unit replaces an installed one, so its interface is kept and shown as text (WR2-248).
    const entryDescription = within(entry).getByTestId('frontmatter-entry-description-start');
    expect(entryDescription).toHaveTextContent('The plan starts.');
    expect(entryDescription.tagName).toBe('SPAN');
    const exit = screen.getByTestId('frontmatter-exit-merged');
    expect(exit).toHaveTextContent('merged');
    expect(within(exit).getByTestId('frontmatter-exit-description-merged')).toHaveTextContent(
      'The change merged.',
    );
    expect(screen.getByTestId('frontmatter-written-at')).toHaveTextContent(
      'Changed in the text, lines 1–13.',
    );
  });

  it('renders duplicate interface ids without crashing and keeps the rows distinct', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(describedText));
    // A unit that replaces none chooses its own interface; one that replaces keeps it as text.
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: describedText.replace('phase-6-finalize', 'loose-unit') },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    await openAboutTab();
    await fireEvent.input(screen.getByTestId('frontmatter-entries'), {
      target: { value: 'start, start' },
    });

    await waitFor(() => {
      const rows = screen
        .getByTestId('frontmatter-entries-rows')
        .querySelectorAll('.frontmatter__interface-row');
      expect(rows).toHaveLength(2);
    });
    expect(document.getElementById('frontmatter-entry-id-0')).not.toBeNull();
    expect(document.getElementById('frontmatter-entry-id-1')).not.toBeNull();
    expect(screen.getByTestId('frontmatter-entry-start-0')).toBeInTheDocument();
    expect(screen.getByTestId('frontmatter-entry-start-1')).toBeInTheDocument();
    const first = screen.getByTestId(
      'frontmatter-entry-description-start-0',
    ) as HTMLTextAreaElement;
    const second = screen.getByTestId(
      'frontmatter-entry-description-start-1',
    ) as HTMLTextAreaElement;
    await fireEvent.input(second, { target: { value: 'The second start.' } });
    await waitFor(() =>
      expect(
        (screen.getByTestId('frontmatter-entry-description-start-1') as HTMLTextAreaElement).value,
      ).toBe('The second start.'),
    );
    expect(
      (screen.getByTestId('frontmatter-entry-description-start-0') as HTMLTextAreaElement).value,
    ).toBe(first.value);
  });

  it('writes an entry and an exit description on one line, as core carries a description', async () => {
    const singleLineText = [
      '---',
      'name: Loose',
      'description: A unit of the test.',
      'type: subworkflow',
      'icon: workflow.default',
      'entry: start',
      'entry_description: First line',
      'exit: merged',
      'exit_description: Le premier',
      'modification_date: 2026-10-14',
      'version: 1.0.0',
      'author: Oliver Wolff',
      '---',
      'workflow loose-unit version 1 format 1',
      'state loose.start',
      '  done -> done',
    ].join('\n');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(describedText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), {
      target: { value: singleLineText },
    });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    await openAboutTab();

    const entry = screen.getByTestId('frontmatter-entry-description-start');
    const exit = screen.getByTestId('frontmatter-exit-description-merged');
    expect(entry.tagName).toBe('TEXTAREA');
    expect(exit.tagName).toBe('TEXTAREA');
    expect((entry as HTMLTextAreaElement).value).toBe('First line');
    expect((exit as HTMLTextAreaElement).value).toBe('Le premier');

    await fireEvent.input(entry, {
      target: { value: 'First line\nSecond line\nThird line' },
    });
    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
      'entry_description: First line Second line Third line',
    );
    expect(
      (screen.getByTestId('frontmatter-exit-description-merged') as HTMLTextAreaElement).value,
    ).toBe('Le premier');
  });

  it('hides the Add the frontmatter action on a read-only compiled unit', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      {
        name: 'epic',
        group: 'compiled_only',
        level_in_force: 'default',
        levels: [
          {
            level: 'default',
            text: 'workflow epic version 1 format 1',
            revision: 1,
            digest: 'sha256:epic',
          },
        ],
      },
    ]);
    render(ProcessDesigner, { props: { unitId: 'epic', level: 'compiled' } as never });
    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue('workflow epic version 1 format 1'),
    );

    await openAboutTab();
    expect(screen.queryByTestId('frontmatter-add')).toBeNull();
  });

  it('keeps the description of an entry and an exit while their ids are renamed and back', async () => {
    const text = [
      '---',
      'name: Two entries',
      'description: A unit of the test.',
      'type: subworkflow',
      'icon: workflow.default',
      'entry: start',
      'entry_description: The plan starts.',
      'entry: adopt',
      'entry_description: The plan adopts a source.',
      'exit: merged',
      'exit_description: The change merged.',
      'modification_date: 2026-10-14',
      'version: 1.0.0',
      'author: Oliver Wolff',
      '---',
      'workflow loose-unit version 1 format 1',
      'state start',
      '  done -> done',
    ].join('\n');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(describedText));
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), { target: { value: text } });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
    await openAboutTab();

    const entries = screen.getByTestId('frontmatter-entries');
    /** Types one character at a time from the current value to the target value. */
    const typeTo = async (target: string) => {
      let current = (entries as HTMLInputElement).value;
      while (current !== target) {
        let prefix = 0;
        while (
          prefix < current.length &&
          prefix < target.length &&
          current[prefix] === target[prefix]
        ) {
          prefix++;
        }
        current =
          target.length > current.length
            ? `${current.slice(0, prefix)}${target[prefix]}${current.slice(prefix)}`
            : `${current.slice(0, prefix)}${current.slice(prefix + 1)}`;
        await fireEvent.input(entries, { target: { value: current } });
      }
    };
    // Rename the id letter by letter, then type it back letter by letter.
    await typeTo('startx, adopt');
    await typeTo('startxy, adopt');
    await typeTo('startx, adopt');
    await typeTo('start, adopt');
    expect(
      (screen.getByTestId('frontmatter-entry-description-start') as HTMLTextAreaElement).value,
    ).toBe('The plan starts.');
    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
      'entry: start\nentry_description: The plan starts.',
    );

    // Removing the first row keeps the second row's description with it.
    await fireEvent.input(entries, { target: { value: 'adopt' } });
    expect(
      (screen.getByTestId('frontmatter-entry-description-adopt') as HTMLTextAreaElement).value,
    ).toBe('The plan adopts a source.');
    // Reordering keeps each description with its id.
    await fireEvent.input(entries, { target: { value: 'adopt, start' } });
    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
      'entry: adopt\nentry_description: The plan adopts a source.',
    );

    const exits = screen.getByTestId('frontmatter-exits');
    await fireEvent.input(exits, { target: { value: 'mergedx' } });
    expect(
      (screen.getByTestId('frontmatter-exit-description-mergedx') as HTMLTextAreaElement).value,
    ).toBe('The change merged.');
  });
});

describe('ProcessDesigner texts (PLAN-14 D6)', () => {
  it('pins the new English and German strings literally', () => {
    const en = loadMessages('en');
    const de = loadMessages('de');
    expect(en['designer.panel.label']).toBe('Units, building blocks and about');
    expect(de['designer.panel.label']).toBe('Einheiten, Bausteine und Details');
    expect(en['designer.panel.units']).toBe('Units');
    expect(de['designer.panel.units']).toBe('Einheiten');
    expect(en['designer.panel.about']).toBe('About');
    expect(de['designer.panel.about']).toBe('Details');
    expect(en['designer.panel.open']).toBe('Units');
    expect(de['designer.panel.open']).toBe('Einheiten');
    expect(en['designer.phone.tab.input']).toBe('Input');
    expect(de['designer.phone.tab.input']).toBe('Eingabe');
    expect(en['designer.place.name_differs']).toBe(
      'The text names {named}; it is placed as {named}, not as {opened}.',
    );
    expect(de['designer.place.name_differs']).toBe(
      'Der Text nennt {named}; sie wird als {named} platziert, nicht als {opened}.',
    );
    expect(en['designer.place.replaces']).toBe('Replaces {level} at the target.');
    expect(de['designer.place.replaces']).toBe('Ersetzt {level} am Ziel.');
    expect(en['designer.place.creates']).toBe('Creates a new unit at the target.');
    expect(de['designer.place.creates']).toBe('Erstellt am Ziel eine neue Einheit.');
    expect(en['designer.view.flow']).toBe('Flow');
    expect(de['designer.view.flow']).toBe('Ablauf');
    expect(en['designer.view.outline']).toBe('Outline');
    expect(de['designer.view.outline']).toBe('Gliederung');
    expect(en['designer.view.switch']).toBe('Show as');
    expect(de['designer.view.switch']).toBe('Zeige als');
    expect(en['designer.scope.machine']).toBe("this machine's projects");
    expect(de['designer.scope.machine']).toBe('die Projekte dieser Maschine');
    expect(en['designer.about.written_at']).toBe('Changed in the text, lines {from}–{to}.');
    expect(de['designer.about.written_at']).toBe('Geändert im Text, Zeilen {from}–{to}.');
    expect(en['designer.place.disabled_reason']).toBe('Validate first.');
    expect(de['designer.place.disabled_reason']).toBe('Prüfe zuerst.');
    expect(en['designer.installed.read']).toBe('Read');
    expect(de['designer.installed.read']).toBe('Lies');
    expect(en['designer.level.read_only']).toBe('read only');
    expect(de['designer.level.read_only']).toBe('nur lesbar');
    expect(en['designer.units.actions']).toBe('Actions for {unit}');
    expect(de['designer.units.actions']).toBe('Aktionen für {unit}');
    expect(en['designer.units.group.project_owned']).toBe('phases and project-owned');
    expect(de['designer.units.group.project_owned']).toBe('Phasen und projekteigene Einheiten');
    expect(en['designer.units.group.axis_variant']).toBe('axis variants');
    expect(de['designer.units.group.axis_variant']).toBe('Achsenvarianten');
    expect(en['designer.units.group.recipe']).toBe('recipes');
    expect(de['designer.units.group.recipe']).toBe('Rezepte');
    expect(en['designer.units.group.compiled_only']).toBe('compiled only');
    expect(de['designer.units.group.compiled_only']).toBe('nur eingebaut');
    expect(en['designer.machine.title']).toBe('Workflow units of this machine');
    expect(de['designer.machine.title']).toBe('Workflow-Einheiten dieser Maschine');
    expect(en['designer.machine.open']).toBe('Open in the designer');
    expect(de['designer.machine.open']).toBe('Im Designer öffnen');
    expect(en['designer.machine.design']).toBe('Design a unit');
    expect(de['designer.machine.design']).toBe('Entwirf eine Einheit');
    expect(en['designer.machine.empty']).toBe('No workflow units are installed on this machine.');
    expect(de['designer.machine.empty']).toBe(
      'Auf dieser Maschine sind keine Workflow-Einheiten installiert.',
    );
    expect(en['project.process.title']).toBe('Process');
    expect(de['project.process.title']).toBe('Prozess');
    expect(en['project.process.open']).toBe('Open in the designer');
    expect(de['project.process.open']).toBe('Im Designer öffnen');
    expect(en['project.process.design']).toBe('Design a unit');
    expect(de['project.process.design']).toBe('Entwirf eine Einheit');
    expect(en['project.process.empty']).toBe('No workflow units are installed for this project.');
    expect(de['project.process.empty']).toBe(
      'Für dieses Projekt sind keine Workflow-Einheiten installiert.',
    );
    expect(en['project.process.error']).toBe('The workflow units could not be read.');
    expect(de['project.process.error']).toBe(
      'Die Workflow-Einheiten konnten nicht gelesen werden.',
    );
  });
});

describe('ProcessDesigner: the rail and outline through the designer (PLAN-14 D8)', () => {
  const twoStateText = [
    '---',
    'name: Finalize',
    'description: A unit of the test.',
    'type: subworkflow',
    'icon: phase.finalize',
    'modification_date: 2026-10-14',
    'version: 1.0.0',
    'author: Oliver Wolff',
    '---',
    'workflow phase-6-finalize version 5 format 1',
    'state first.state',
    '  done -> second.state',
    'state second.state',
    '  done -> merged',
  ].join('\n');
  const twoStateUnit: WorkflowUnit = {
    ...units[0],
    levels: [{ level: 'project', text: twoStateText, revision: 4, digest: 'sha256:pf6-p4' }],
  };
  const inOrder = {
    display_name: 'Finalize',
    entries: [],
    exits: [],
    states: [
      { id: 'first.state', kind: 'state', outcomes: ['done'], calls: [] },
      { id: 'second.state', kind: 'state', outcomes: ['done'], calls: [] },
    ],
  };

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([twoStateUnit]);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
  });

  it('marks the cursor’s state on the rail and on the outline when the text cursor moves', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: inOrder,
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(twoStateText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await screen.findByTestId('rail-node-first.state');

    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    const offset = twoStateText.indexOf('state second.state');
    editor.focus();
    editor.setSelectionRange(offset, offset);
    await fireEvent.keyUp(editor);

    await waitFor(() =>
      expect(screen.getByTestId('rail-select-second.state')).toHaveAttribute(
        'aria-current',
        'true',
      ),
    );
    expect(screen.getByTestId('rail-select-first.state')).not.toHaveAttribute('aria-current');

    await fireEvent.click(
      within(screen.getByTestId('designer-view-switch')).getByRole('radio', { name: 'Outline' }),
    );
    expect(screen.getByTestId('outline-state-second.state')).toHaveAttribute(
      'aria-current',
      'true',
    );
    expect(screen.getByTestId('outline-state-first.state')).not.toHaveAttribute('aria-current');
  });

  it('keeps the structure’s node order in the rail and the outline even when it differs from the text order', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      structure: { ...inOrder, states: [...inOrder.states].reverse() },
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(twoStateText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    const rail = await screen.findByTestId('flow-rail');
    expect(
      within(rail)
        .getAllByTestId(/^rail-node-/)
        .map((node) => node.getAttribute('data-node-id')),
    ).toEqual(['second.state', 'first.state']);

    await fireEvent.click(
      within(screen.getByTestId('designer-view-switch')).getByRole('radio', { name: 'Outline' }),
    );
    expect(
      screen.getAllByTestId(/^outline-state-/).map((el) => el.getAttribute('data-testid')),
    ).toEqual(['outline-state-second.state', 'outline-state-first.state']);
  });
});

describe('ProcessDesigner: quiet validation, the band, the gutter, placing and the phone (PLAN-15)', () => {
  const stylesheet = stylesheetOf(path.resolve(__dirname, 'ProcessDesigner.svelte'));

  beforeEach(() => {
    localStorage.clear();
    window.history.replaceState(null, '', '/');
    vi.restoreAllMocks();
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue(catalogue);
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue({
      favourites: [],
      recent: [],
      all_projects: [
        {
          project_id: 'pm-mcp-clients',
          display_name: 'pm-mcp-clients',
          readiness: 'ready',
          needs_operator_count: 0,
          active_plans_count: 0,
          active_epics_count: 0,
          is_favourite: false,
          is_released: false,
        },
      ],
      being_added: [],
    });
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
      digest: 'sha256:placed',
    });
    vi.spyOn(apiClient, 'removeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
    });
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('validates quietly one second after the last key and restarts the timer on a second key', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const validateSpy = vi.mocked(apiClient.validateWorkflow);
    validateSpy.mockClear();
    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate first\n` } });
    await vi.advanceTimersByTimeAsync(999);
    expect(validateSpy).not.toHaveBeenCalled();

    await vi.advanceTimersByTimeAsync(1);
    expect(validateSpy).toHaveBeenCalledTimes(1);

    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate second\n` } });
    await vi.advanceTimersByTimeAsync(600);
    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate third\n` } });
    await vi.advanceTimersByTimeAsync(999);
    expect(validateSpy).toHaveBeenCalledTimes(1);

    await vi.advanceTimersByTimeAsync(1);
    expect(validateSpy).toHaveBeenCalledTimes(2);
  });

  it('drops an answer older than the latest request and shows the newer one', async () => {
    const resolvers: Array<(value: WorkflowValidationResult) => void> = [];
    const validateSpy = vi.spyOn(apiClient, 'validateWorkflow').mockImplementation(
      () =>
        new Promise<WorkflowValidationResult>((resolve) => {
          resolvers.push(resolve);
        }),
    );
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    // The read of the structure when the unit opens is not one of the two requests compared here.
    resolvers.length = 0;
    validateSpy.mockClear();
    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate older\n` } });
    await vi.advanceTimersByTimeAsync(1000);
    expect(resolvers).toHaveLength(1);

    await fireEvent.click(screen.getByTestId('validate-button'));
    expect(resolvers).toHaveLength(2);

    const newer = {
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: [],
        exits: [],
        states: [{ id: 'newer.state', kind: 'state', outcomes: [], calls: [] }],
      },
    };
    const older = {
      ...validResult,
      structure: {
        display_name: 'Finalize',
        entries: [],
        exits: [],
        states: [{ id: 'older.state', kind: 'state', outcomes: [], calls: [] }],
      },
    };
    resolvers[1](newer);
    await vi.advanceTimersByTimeAsync(0);
    await tick();
    expect(screen.getByTestId('rail-node-newer.state')).toBeInTheDocument();

    resolvers[0](older);
    await vi.advanceTimersByTimeAsync(0);
    await tick();
    expect(screen.getByTestId('rail-node-newer.state')).toBeInTheDocument();
    expect(screen.queryByTestId('rail-node-older.state')).toBeNull();
    expect(validateSpy).toHaveBeenCalledTimes(2);
  });

  it('sends no quiet request while the text equals the last validated text', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const validateSpy = vi.mocked(apiClient.validateWorkflow);
    validateSpy.mockClear();
    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate first\n` } });
    await vi.advanceTimersByTimeAsync(1000);
    expect(validateSpy).toHaveBeenCalledTimes(1);
    const validatedText = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;

    await fireEvent.input(editor, { target: { value: `${validatedText}\nstate second\n` } });
    await vi.advanceTimersByTimeAsync(600);
    await fireEvent.input(editor, { target: { value: validatedText } });
    await vi.advanceTimersByTimeAsync(1000);

    expect(validateSpy).toHaveBeenCalledTimes(1);
  });

  it('marks the structure stale with the parse line and keeps its last parse', async () => {
    const validateSpy = vi.mocked(apiClient.validateWorkflow);
    validateSpy.mockResolvedValueOnce(validResult);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    expect(await screen.findByTestId('rail-node-finalize.review')).toBeInTheDocument();

    vi.useFakeTimers();
    validateSpy.mockResolvedValueOnce({
      valid: false,
      stages: [
        { name: 'parse', status: 'failed' },
        { name: 'rules', status: 'not_run' },
      ],
      findings: [
        {
          stage: 'parse',
          rule: 'Rule 1',
          line: 7,
          column: 1,
          severity: 'error',
          message: 'the first line must be workflow <name> version <n> format <n>',
        },
      ],
      structure: null,
    });
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, { target: { value: 'this is not a workflow' } });
    await vi.advanceTimersByTimeAsync(1000);
    await tick();

    expect(screen.getByTestId('structure-stale')).toHaveTextContent(
      'The text does not parse from line 7: the structure shows its last parse.',
    );
    expect(screen.getByTestId('rail-node-finalize.review')).toBeInTheDocument();
  });

  it('keeps a quiet answer silent and leaves Place and Compare disabled until the explicit Validate announces and unlocks them', async () => {
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());
    expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true');

    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, { target: { value: `${finalizeText}\nstate quiet\n` } });
    await tick();
    const status = screen.getByTestId('validation-status');
    const afterEdit = status.textContent;
    expect(afterEdit).toContain('The text changed since: validate again.');
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');

    await vi.advanceTimersByTimeAsync(1000);
    await tick();
    expect(status.textContent).toBe(afterEdit);
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');
    expect(screen.queryByTestId('place-compare')).toBeNull();

    await fireEvent.click(screen.getByTestId('validate-button'));
    await vi.advanceTimersByTimeAsync(0);
    await tick();
    expect(status.textContent).toContain('Valid: the runtime would load it.');
    expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true');
  });

  it('does not wrap the editor and serves the gutter, the text and the scroll from one line-height property', () => {
    const designer = ruleOf(stylesheet, '.designer');
    expect(designer).toMatch(/--designer-line-height:\s*20px\s*;/);

    const gutter = ruleOf(stylesheet, '.designer__gutter');
    expect(gutter).toMatch(/line-height:\s*var\(--designer-line-height\)\s*;/);

    const editor = ruleOf(stylesheet, ':global(.designer__editor)');
    expect(editor).toMatch(/line-height:\s*var\(--designer-line-height\)\s*;/);
    expect(editor).toMatch(/white-space:\s*pre\s*;/);
    expect(editor).toMatch(/overflow-x:\s*auto\s*;/);

    const scroll = ruleOf(stylesheet, '.designer__editor-wrap');
    expect(scroll).toMatch(/line-height:\s*var\(--designer-line-height\)\s*;/);
  });

  it('renders each gutter line as a bare button that selects its line and carries the active and finding classes', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 2,
          column: 1,
          severity: 'error',
          message: 'a finding on line two',
        },
      ],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(screen.getByTestId('validation-summary')).toBeInTheDocument());

    const gutter = screen.getByTestId('designer-gutter');
    const lines = Array.from(gutter.querySelectorAll<HTMLButtonElement>('button.gutter-line'));
    expect(lines).toHaveLength(finalizeText.split('\n').length);
    expect(lines[0]).toHaveAttribute('tabindex', '-1');
    expect(lines[1]).toHaveClass('gutter-line--finding');
    expect(lines[1].querySelector('[data-icon="state.error"]')).not.toBeNull();
    expect(lines[0]).toHaveClass('gutter-line--active');

    await fireEvent.click(lines[2]);
    await tick();
    expect(lines[2]).toHaveClass('gutter-line--active');
    expect(lines[0]).not.toHaveClass('gutter-line--active');
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    expect(editor.value.slice(0, editor.selectionStart).split('\n')).toHaveLength(3);
  });

  it('opens the validation band with aria-expanded and returns the focus to its opener on Close', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 9,
          column: 1,
          severity: 'error',
          message: 'a mandatory finalize step is missing',
        },
      ],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(screen.getByTestId('validation-summary')).toBeInTheDocument());

    const opener = screen.getByTestId('validation-toggle');
    expect(opener).toHaveAttribute('aria-expanded', 'false');
    await fireEvent.click(opener);
    expect(opener).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('validation-findings')).toBeInTheDocument();

    await fireEvent.click(screen.getByTestId('validation-close'));
    expect(opener).toHaveAttribute('aria-expanded', 'false');
    expect(document.activeElement).toBe(opener);
  });

  it('validates against the target on Compare and returns to the editor with a finding', async () => {
    const validateSpy = vi
      .spyOn(apiClient, 'validateWorkflow')
      // The read of the structure when the unit opens, then the explicit Validate.
      .mockResolvedValueOnce(validResult)
      .mockResolvedValueOnce(validResult)
      .mockResolvedValueOnce({
        valid: false,
        stages: [
          { name: 'parse', status: 'passed' },
          { name: 'rules', status: 'failed' },
          { name: 'invariants', status: 'not_run' },
          { name: 'composition', status: 'not_run' },
        ],
        findings: [
          {
            stage: 'rules',
            rule: 'INV-FIN-1',
            line: 14,
            column: 1,
            severity: 'error',
            message: 'a mandatory finalize step is missing',
          },
        ],
        structure: validResult.structure,
      });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByRole('radio', { name: /In the project pm-mcp-clients/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));

    await waitFor(() => expect(screen.queryByTestId('place-dialog')).toBeNull());
    expect(validateSpy).toHaveBeenLastCalledWith(
      expect.objectContaining({
        project: 'pm-mcp-clients',
        unit_name: 'phase-6-finalize',
        text: finalizeText,
      }),
    );
    expect(screen.getByTestId('validation-summary')).toHaveTextContent('1 finding');
    expect(screen.getByTestId('rail-node-finalize.review')).toHaveClass('flow-rail__node--finding');
  });

  it('places under the header name with its note, names the replaced level and sends the header-named digest', async () => {
    const headerText = finalizeText
      .replace('workflow phase-6-finalize', 'workflow other.unit')
      .replace('name: Finalize', 'name: Other');
    const targetUnits: WorkflowUnit[] = [
      {
        ...units[0],
        name: 'phase-6-finalize',
        level_in_force: 'project',
        levels: [
          {
            level: 'project',
            text: '---\nname: Opened\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n',
            revision: 1,
            digest: 'sha256:opened-target',
          },
        ],
      },
      {
        ...units[0],
        name: 'other.unit',
        level_in_force: 'project',
        levels: [
          {
            level: 'project',
            text: '---\nname: Old\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow other.unit version 1 format 1\nstate old\n\n\n',
            revision: 1,
            digest: 'sha256:header-target',
          },
        ],
      },
    ];
    const workflows = vi
      .spyOn(apiClient, 'getWorkflows')
      .mockImplementation((project) =>
        Promise.resolve(project === 'pm-mcp-clients' ? targetUnits : units),
      );
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value: headerText } });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    expect(apiClient.validateWorkflow).toHaveBeenCalledWith(
      expect.objectContaining({
        unit_name: 'other.unit',
        text: expect.stringContaining('workflow other.unit'),
      }),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByRole('radio', { name: /In the project pm-mcp-clients/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));

    const dialog = await screen.findByTestId('place-dialog');
    expect(workflows).toHaveBeenCalledWith('pm-mcp-clients');
    expect(dialog).toHaveTextContent('Place other.unit in pm-mcp-clients?');
    expect(within(dialog).getByTestId('place-name-differs')).toHaveTextContent(
      'The text names other.unit; it is placed as other.unit, not as phase-6-finalize.',
    );
    expect(within(dialog).getByTestId('place-replaces')).toHaveTextContent(
      "Replaces the project's copy at the target.",
    );

    await fireEvent.click(screen.getByTestId('place-confirm'));
    await waitFor(() => expect(placeSpy).toHaveBeenCalled());
    expect(placeSpy).toHaveBeenCalledWith(
      'pm-mcp-clients',
      'other.unit',
      expect.objectContaining({
        unit_name: 'other.unit',
        digest: 'sha256:header-target',
      }),
    );
  });

  it('drops a Compare answer when the text changed while its validation ran', async () => {
    let resolveCompare: (value: WorkflowValidationResult) => void = () => {};
    let calls = 0;
    vi.spyOn(apiClient, 'validateWorkflow').mockImplementation(() => {
      calls += 1;
      // The read of the structure when the unit opens, then the explicit Validate.
      if (calls <= 2) return Promise.resolve(validResult);
      return new Promise<WorkflowValidationResult>((resolve) => {
        resolveCompare = resolve;
      });
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByTestId('place-compare'));
    await waitFor(() => expect(calls).toBe(3));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${finalizeText}state changed\n` },
    });
    resolveCompare({
      ...validResult,
      valid: false,
      findings: [
        {
          stage: 'rules',
          rule: 'INV-FIN-1',
          line: 9,
          column: 1,
          severity: 'error',
          message: 'a stale finding',
        },
      ],
    });
    await tick();
    await Promise.resolve();
    await tick();

    expect(screen.queryByTestId('designer-diff')).toBeNull();
    expect(screen.queryByTestId('validation-summary')).toBeNull();
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');
  });

  it('says that placing creates a new unit at the target when the header names none there', async () => {
    const headerText = finalizeText
      .replace('workflow phase-6-finalize', 'workflow brand.new')
      .replace('name: Finalize', 'name: New');
    const targetUnits: WorkflowUnit[] = [
      {
        ...units[0],
        name: 'phase-6-finalize',
        level_in_force: 'project',
        levels: [
          {
            level: 'project',
            text: '---\nname: Opened\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n',
            revision: 1,
            digest: 'sha256:opened-target',
          },
        ],
      },
    ];
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation((project) =>
      Promise.resolve(project === 'pm-mcp-clients' ? targetUnits : units),
    );
    const placeSpy = vi.spyOn(apiClient, 'placeWorkflowUnit');
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value: headerText } });
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByRole('radio', { name: /In the project pm-mcp-clients/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));

    const dialog = await screen.findByTestId('place-dialog');
    expect(within(dialog).getByTestId('place-creates')).toHaveTextContent(
      'Creates a new unit at the target.',
    );
    expect(within(dialog).queryByTestId('place-replaces')).toBeNull();

    await fireEvent.click(screen.getByTestId('place-confirm'));
    await waitFor(() => expect(placeSpy).toHaveBeenCalled());
    expect(placeSpy).toHaveBeenCalledWith(
      'pm-mcp-clients',
      'brand.new',
      expect.objectContaining({ unit_name: 'brand.new', digest: null }),
    );
  });

  it('lays out four read-only tabs on the phone, opens the drawer read-only and switches Flow to the rail one step away', async () => {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

      expect(screen.getAllByRole('tab').map((tab) => tab.textContent?.trim())).toEqual([
        'Input',
        'Text',
        'Flow',
        'About',
      ]);
      expect(screen.queryByTestId('place-button')).toBeNull();
      expect(screen.queryByTestId('block-insert-git.commit_and_push')).toBeNull();

      await openUnitMenu('phase-6-finalize');
      expect(screen.queryByTestId('action-unit-copy-phase-6-finalize')).toBeNull();
      expect(screen.queryByTestId('action-unit-remove-phase-6-finalize')).toBeNull();
      expect(screen.getByTestId('action-unit-open-phase-6-finalize')).toBeInTheDocument();
      await fireEvent.keyDown(screen.getByRole('menu'), { key: 'Escape' });

      await fireEvent.click(screen.getByTestId('panel-open'));
      expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'true');
      expect(screen.getByTestId('units-list')).toBeInTheDocument();
      expect(screen.queryByTestId('unit-new-recipe')).toBeNull();
      await fireEvent.keyDown(screen.getByTestId('designer-panel'), { key: 'Escape' });
      await tick();
      expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'false');

      await fireEvent.click(screen.getByRole('tab', { name: 'Input' }));
      expect(screen.getByTestId('intake-mode-control')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('tab', { name: 'Text' }));
      await fireEvent.click(screen.getByTestId('validate-button'));
      await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());

      await fireEvent.click(screen.getByRole('tab', { name: 'Flow' }));
      const switchControl = await screen.findByTestId('designer-view-switch');
      expect(within(switchControl).getByRole('radio', { name: 'Outline' })).toHaveAttribute(
        'aria-checked',
        'true',
      );
      expect(screen.getByRole('tree')).toBeInTheDocument();
      expect(screen.queryByTestId('flow-rail')).toBeNull();

      await fireEvent.click(within(switchControl).getByRole('radio', { name: 'Flow' }));
      expect(screen.getByTestId('flow-rail')).toBeInTheDocument();

      await fireEvent.click(screen.getByRole('tab', { name: 'About' }));
      // Nothing can be edited on the phone, so nothing there looks like a field (WR2-248).
      expect(screen.getByTestId('frontmatter-name').tagName).toBe('DD');
      expect(screen.getByTestId('frontmatter-name')).toHaveTextContent('Finalize');
      expect(screen.queryByTestId('frontmatter-add')).toBeNull();
    } finally {
      window.matchMedia = original;
    }
  });

  it('closes the drawer after Read, Open and Copy and returns the focus to its opener', async () => {
    const copyable: WorkflowUnit = {
      ...units[0],
      levels: [
        { level: 'project', text: finalizeText, revision: 4, digest: 'sha256:pf6-p4' },
        {
          level: 'default',
          text: '---\nname: Finalize\ndescription: A unit of the test.\ntype: subworkflow\nicon: workflow.default\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow phase-6-finalize version 1 format 1\n\n\n',
          revision: 1,
          digest: 'sha256:pf6-d1',
        },
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([copyable, units[1]]);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    const opener = screen.getByTestId('panel-open');

    const run = async (unit: string, act: string): Promise<void> => {
      await fireEvent.click(screen.getByTestId('panel-open'));
      expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'true');
      await openUnitMenu(unit);
      await fireEvent.click(await screen.findByTestId(`action-unit-${act}-${unit}`));
      await waitFor(() =>
        expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'false'),
      );
      await waitFor(() => expect(document.activeElement).toBe(opener));
    };

    await run('epic', 'read');
    await run('phase-6-finalize', 'open');
    await run('phase-6-finalize', 'copy');
  });

  /** One finding on line 2, as a level's own rule would report it. */
  const lineTwoFinding: WorkflowValidationResult = {
    ...validResult,
    valid: false,
    findings: [
      {
        stage: 'rules',
        rule: 'INV-FIN-1',
        line: 2,
        column: 1,
        severity: 'error',
        message: 'a finding on line two',
      },
    ],
  };

  /** @returns the gutter's line buttons as they are drawn now */
  function gutterLines(): HTMLButtonElement[] {
    return Array.from(
      screen
        .getByTestId('designer-gutter')
        .querySelectorAll<HTMLButtonElement>('button.gutter-line'),
    );
  }

  /**
   * @param editor the text field
   * @returns the 1-based line the text cursor stands on
   */
  function cursorLineOf(editor: HTMLTextAreaElement): number {
    return editor.value.slice(0, editor.selectionStart).split('\n').length;
  }

  /**
   * Runs a test body at the phone width.
   *
   * @param body the test body
   */
  async function atPhoneWidth(body: () => Promise<void>): Promise<void> {
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query === '(max-width: 767px)',
      media: query,
      addEventListener: () => {},
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      await body();
    } finally {
      window.matchMedia = original;
    }
  }

  it('restores the cached answer into the marks when the text returns to it in the scope it was validated in', async () => {
    const validateSpy = vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(lineTwoFinding);
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(gutterLines()[1]).toHaveClass('gutter-line--finding'));
    validateSpy.mockClear();
    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.input(editor, { target: { value: `${finalizeText}state away\n` } });
    await tick();
    expect(gutterLines()[1]).not.toHaveClass('gutter-line--finding');
    await fireEvent.input(editor, { target: { value: finalizeText } });
    await vi.advanceTimersByTimeAsync(1000);
    await tick();

    expect(validateSpy).not.toHaveBeenCalled();
    expect(gutterLines()[1]).toHaveClass('gutter-line--finding');
  });

  it('requests a validation for the same text in another project instead of restoring the answer cached for the first', async () => {
    const validateSpy = vi
      .spyOn(apiClient, 'validateWorkflow')
      .mockImplementation((request) =>
        Promise.resolve(request.project === 'pm-mcp-clients' ? lineTwoFinding : validResult),
      );
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() =>
      expect(screen.getByTestId('place-button')).not.toHaveAttribute('aria-disabled', 'true'),
    );
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(screen.getByRole('radio', { name: /In the project pm-mcp-clients/ }));
    await fireEvent.click(screen.getByTestId('place-compare'));
    // The comparison validated the text in the project and returned its finding to the editor.
    await waitFor(() => expect(gutterLines()[1]).toHaveClass('gutter-line--finding'));
    expect(validateSpy).toHaveBeenLastCalledWith(
      expect.objectContaining({ project: 'pm-mcp-clients', text: finalizeText }),
    );
    validateSpy.mockClear();
    vi.useFakeTimers();
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.input(editor, { target: { value: `${finalizeText}state away\n` } });
    await tick();
    await fireEvent.input(editor, { target: { value: finalizeText } });
    await vi.advanceTimersByTimeAsync(1000);
    await tick();

    // The designer shows this machine's scope, so the project's cached answer is not its answer.
    expect(validateSpy).toHaveBeenCalledTimes(1);
    expect(validateSpy).toHaveBeenLastCalledWith(
      expect.objectContaining({ project: null, text: finalizeText }),
    );
    expect(gutterLines()[1]).not.toHaveClass('gutter-line--finding');
  });

  it('applies the line chosen on another phone tab to the text once the Text tab has mounted it', async () => {
    await atPhoneWidth(async () => {
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByTestId('validate-button'));
      await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());

      await fireEvent.click(screen.getByRole('tab', { name: 'Flow' }));
      expect(screen.queryByTestId('workflow-text')).toBeNull();
      await fireEvent.click(await screen.findByTestId('outline-state-finalize.review'));

      await fireEvent.click(screen.getByRole('tab', { name: 'Text' }));
      const editor = (await screen.findByTestId('workflow-text')) as HTMLTextAreaElement;

      // `state finalize.review` is line 13 of the text; a text field mounted without the pending
      // cursor keeps its selection where the browser put it, not on that line.
      await waitFor(() => expect(cursorLineOf(editor)).toBe(13));
      expect(editor.selectionEnd).toBe(editor.selectionStart);
      expect(gutterLines()[12]).toHaveClass('gutter-line--active');
      expect(document.activeElement).not.toBe(editor);
    });
  });

  it('opens the Text tab on the phone and puts the cursor and the focus on the line of a finding chosen from the band', async () => {
    await atPhoneWidth(async () => {
      vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
        ...lineTwoFinding,
        findings: [{ ...lineTwoFinding.findings[0], line: 9 }],
      });
      render(ProcessDesigner);
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
      await fireEvent.click(screen.getByTestId('validate-button'));
      await waitFor(() => expect(screen.getByTestId('validation-summary')).toBeInTheDocument());

      await fireEvent.click(screen.getByRole('tab', { name: 'Flow' }));
      expect(screen.queryByTestId('workflow-text')).toBeNull();
      await fireEvent.click(screen.getByTestId('validation-toggle'));
      await fireEvent.click(within(screen.getByTestId('finding-0')).getByRole('button'));

      const editor = (await screen.findByTestId('workflow-text')) as HTMLTextAreaElement;
      expect(screen.getByRole('tab', { name: 'Text' })).toHaveAttribute('aria-selected', 'true');
      await waitFor(() => expect(cursorLineOf(editor)).toBe(9));
      expect(document.activeElement).toBe(editor);
    });
  });

  it('puts the cursor and the focus on the line of a finding chosen from the band beside the text', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...lineTwoFinding,
      findings: [{ ...lineTwoFinding.findings[0], line: 9 }],
    });
    render(ProcessDesigner);
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(screen.getByTestId('validation-summary')).toBeInTheDocument());
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;

    await fireEvent.click(screen.getByTestId('validation-toggle'));
    await fireEvent.click(within(screen.getByTestId('finding-0')).getByRole('button'));

    expect(cursorLineOf(editor)).toBe(9);
    expect(gutterLines()[8]).toHaveClass('gutter-line--active');
    expect(document.activeElement).toBe(editor);
  });

  it('reads the drawer rule and the phone rule of the panel from the component style', () => {
    const drawer = blockOf(stylesheet, '@container designer (max-width: 63.99rem)');
    expect(ruleOf(drawer, '.designer__panel')).toMatch(/display:\s*none\s*;/);
    const openDrawer = ruleOf(drawer, '.designer__panel--drawer-open');
    expect(openDrawer).toMatch(/position:\s*absolute\s*;/);
    expect(openDrawer).toMatch(/display:\s*flex\s*;/);
    expect(openDrawer).toMatch(/box-shadow:\s*var\(--shadow-2\)\s*;/);

    const phone = blockOf(stylesheet, '@media (max-width: 767px)');
    const panelOpen = ruleOf(phone, ':global(.designer__panel-open)');
    expect(panelOpen).toMatch(/min-block-size:\s*44px\s*;/);
    expect(panelOpen).toMatch(/min-inline-size:\s*44px\s*;/);
  });
});
