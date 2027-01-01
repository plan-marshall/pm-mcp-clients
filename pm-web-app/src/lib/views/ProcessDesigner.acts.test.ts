import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import path from 'node:path';
import { tick } from 'svelte';
import ProcessDesigner from './ProcessDesigner.svelte';
import { apiClient } from '../api/client';
import { ClientError } from '../api/errors';
import type { ProjectExplorer, WorkflowUnit, WorkflowValidationResult } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { blockOf, stylesheetOf } from '../test/stylesheet';
import { coreRefusal } from '../../test/coreFrontmatter';

/**
 * What the designer shows of a unit's structure and results, and what each act says about its
 * target and its effect (PLAN-UI3-12, deliverables 5 and 6).
 */

const finalizeText = [
  '---',
  'name: Finalize',
  'description: A unit of the test.',
  'type: subworkflow',
  'icon: phase.finalize',
  'entry: start',
  'modification_date: 2026-10-14',
  'version: 1.0.0',
  'author: Oliver Wolff',
  '---',
  'workflow phase-6-finalize version 5 format 1',
  'state finalize.review',
  '  done -> finalize.archive-plan',
  '',
].join('\n');

const recipeText = [
  '---',
  'name: My recipe',
  'description: A unit of the test.',
  'type: recipe',
  'icon: recipe.default',
  'modification_date: 2026-10-14',
  'version: 1.0.0',
  'author: Oliver Wolff',
  '---',
  'workflow my-recipe version 1 format 1',
  'state start',
  '  done -> done',
  '',
].join('\n');

const finalize: WorkflowUnit = {
  name: 'phase-6-finalize',
  group: 'project_owned',
  level_in_force: 'machine',
  frontmatter: {
    display_name: 'Finalize',
    description: 'Settles the plan.',
    type: 'subworkflow',
    icon: 'phase.finalize',
    entries: ['start'],
    exits: [],
    author: 'Oliver Wolff',
    release: '0.9.0',
    signed: false,
  },
  levels: [
    { level: 'machine', text: finalizeText, revision: 4, digest: 'sha256:pf6-m4' },
    { level: 'default', text: finalizeText, revision: 1, digest: 'sha256:pf6-d1' },
  ],
};

const recipe: WorkflowUnit = {
  name: 'my-recipe',
  group: 'recipe',
  level_in_force: 'machine',
  levels: [{ level: 'machine', text: recipeText, revision: 1, digest: 'sha256:rec-1' }],
};

const epic: WorkflowUnit = {
  name: 'epic',
  group: 'compiled_only',
  level_in_force: 'default',
  levels: [
    {
      level: 'default',
      text: '---\nname: Epic\ndescription: A unit of the test.\ntype: subworkflow\nicon: epic\nmodification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\nworkflow epic version 1 format 1\n\n\n',
      revision: 1,
      digest: 'sha256:epic',
    },
  ],
};

const units: WorkflowUnit[] = [finalize, recipe, epic];

/** The compiled default of the finalize unit, which differs from the machine's copy by one line. */
const defaultText = finalizeText.replace('name: Finalize', 'name: Finalize (default)');
/** The finalize unit once the machine's copy is removed: the compiled default is in force. */
const finalizeAtDefault: WorkflowUnit = {
  ...finalize,
  level_in_force: 'default',
  levels: [{ level: 'default', text: defaultText, revision: 1, digest: 'sha256:pf6-d1' }],
};

/**
 * @param projectId the project the process was composed for
 * @returns a composed process of one planned phase
 */
function composedFor(projectId: string): NonNullable<WorkflowValidationResult['composed']> {
  return {
    plan_id: 'plan',
    title: 'If a plan started now',
    project: { project_id: projectId },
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
        node_id: `phase-1-init-${projectId}`,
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
  };
}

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
    exits: [],
    states: [
      {
        id: 'finalize.review',
        kind: 'state',
        outcomes: ['done -> finalize.archive-plan'],
        calls: [],
      },
    ],
  },
  composed: composedFor('machine'),
};

const unparsedResult: WorkflowValidationResult = {
  valid: false,
  stages: [
    { name: 'parse', status: 'failed' },
    { name: 'rules', status: 'not_run' },
    { name: 'invariants', status: 'not_run' },
    { name: 'composition', status: 'not_run' },
  ],
  findings: [
    {
      stage: 'parse',
      rule: 'Rule 1',
      line: 1,
      column: 1,
      severity: 'error',
      message: 'no header',
    },
  ],
  structure: null,
};

/**
 * @param ids the enrolled projects' ids
 * @returns the explorer's answer with those projects
 */
function explorerOf(ids: string[]): ProjectExplorer {
  return {
    favourites: [],
    recent: [],
    all_projects: ids.map((id) => ({
      project_id: id,
      display_name: id === 'api-sheriff' ? 'API-Sheriff' : id,
      readiness: 'ready',
      needs_operator_count: 0,
      active_plans_count: 0,
      active_epics_count: 0,
      is_favourite: false,
      is_released: false,
    })),
    being_added: [],
  } as ProjectExplorer;
}

/** Waits until the designer has opened the first installed unit. */
async function opened(): Promise<void> {
  await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));
}

/** Presses Validate and waits for the announced result. */
async function validated(): Promise<void> {
  await fireEvent.click(screen.getByTestId('validate-button'));
  await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());
}

/** Draws the designer at the phone width for one test. */
function atPhoneWidth(): () => void {
  const original = window.matchMedia;
  window.matchMedia = vi.fn().mockImplementation((query: string) => ({
    matches: query === '(max-width: 767px)',
    media: query,
    addEventListener: () => {},
    removeEventListener: () => {},
  })) as unknown as typeof window.matchMedia;
  return () => {
    window.matchMedia = original;
  };
}

const designerSheet = stylesheetOf(path.resolve(__dirname, 'ProcessDesigner.svelte'));
const bandSheet = stylesheetOf(
  path.resolve(__dirname, '../components/WorkflowValidationResults.svelte'),
);
const paletteSheet = stylesheetOf(path.resolve(__dirname, '../components/BlockPalette.svelte'));

beforeEach(() => {
  localStorage.clear();
  window.history.replaceState(null, '', '/');
  vi.restoreAllMocks();
  currentLocale.set('en');
  messagesStore.set(loadMessages('en'));
  vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
  vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue({
    scope: 'machine',
    runtime_version: '0.9.0',
    digest: 'sha256:cat',
    blocks: [],
  });
  vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(
    explorerOf(['pm-mcp-clients', 'api-sheriff']),
  );
  vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(validResult);
  vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
    unit: 'phase-6-finalize',
    target: 'machine',
    status: 'landed',
    steps: ['written'],
    author: 'Oliver Wolff',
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

describe('ProcessDesigner: the structure of an opened unit (WR2-245, WR2-246)', () => {
  it('draws the structure of a unit when it opens, without Validate and without announcing a result', async () => {
    render(ProcessDesigner);
    await opened();

    expect(await screen.findByTestId('rail-node-finalize.review')).toBeInTheDocument();
    expect(screen.queryByTestId('validation-valid')).toBeNull();
    expect(screen.getByTestId('place-button')).toHaveAttribute('aria-disabled', 'true');
  });

  it('says why the structure is empty while the runtime has not read the text', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockReturnValue(new Promise(() => {}));
    render(ProcessDesigner);
    await opened();

    expect(screen.getByTestId('structure-empty')).toHaveTextContent(
      'Nothing to show yet: the runtime has not read this text.',
    );
  });

  it('says that the structure could not be read when the read fails', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockRejectedValue(new Error('offline'));
    render(ProcessDesigner);
    await opened();

    await waitFor(() =>
      expect(screen.getByTestId('structure-empty')).toHaveTextContent(
        'The structure could not be read: validate to try again.',
      ),
    );
  });

  it('claims no last parse where the text never parsed, and keeps the title above the note', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(unparsedResult);
    render(ProcessDesigner);
    await opened();

    const note = await screen.findByTestId('structure-stale');
    expect(note).toHaveTextContent(
      'The text does not parse from line 1: there is nothing to show yet.',
    );
    expect(note.textContent).not.toContain('last parse');
    const title = within(screen.getByTestId('structure-pane')).getByRole('heading', {
      name: 'Structure',
    });
    expect(title.compareDocumentPosition(note) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(screen.queryByTestId('structure-empty')).toBeNull();
  });

  it('keeps the place of the finding mark in every line of the gutter, so the text does not move', async () => {
    render(ProcessDesigner);
    await opened();

    const gutterLines = screen.getByTestId('designer-gutter').querySelectorAll('button');
    expect(gutterLines.length).toBeGreaterThan(0);
    for (const line of gutterLines) {
      expect(line.querySelector('.gutter-mark')).not.toBeNull();
    }
    expect(blockOf(designerSheet, '.gutter-mark')).toMatch(/inline-size:\s*16px/);
  });
});

describe('ProcessDesigner: one band for the results (WR2-258, WR2-250, WR2-257)', () => {
  it('shows the composed process inside the band, turns the act into Hide and has one Close', async () => {
    render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });
    await opened();
    await validated();
    await fireEvent.click(screen.getByTestId('validation-toggle'));
    const opener = screen.getByTestId('preview-button');
    expect(opener).toHaveTextContent('Show the composed process');
    expect(opener).toHaveAttribute('aria-expanded', 'false');

    await fireEvent.click(opener);

    const preview = await screen.findByTestId('composed-preview');
    expect(screen.getByTestId('validation-body')).toContainElement(preview);
    expect(screen.getByTestId('preview-button')).toHaveTextContent('Hide the composed process');
    expect(screen.getByTestId('preview-button')).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getAllByRole('button', { name: 'Close' })).toHaveLength(1);

    await fireEvent.click(screen.getByTestId('preview-button'));
    expect(screen.queryByTestId('composed-preview')).toBeNull();
  });

  it('hides the composed process when Details collapses the band, as Close does', async () => {
    render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });
    await opened();
    await validated();
    const details = screen.getByTestId('validation-toggle');
    await fireEvent.click(details);
    await fireEvent.click(screen.getByTestId('preview-button'));
    await screen.findByTestId('composed-preview');

    await fireEvent.click(details);
    expect(details).toHaveAttribute('aria-expanded', 'false');
    await fireEvent.click(details);

    expect(screen.queryByTestId('composed-preview')).toBeNull();
    expect(screen.getByTestId('preview-button')).toHaveTextContent('Show the composed process');
    expect(screen.getByTestId('preview-button')).toHaveAttribute('aria-expanded', 'false');
  });

  it('hides the composed process when the width changes to the phone, which closes the band (review)', async () => {
    let changed: (event: { matches: boolean }) => void = () => {};
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: false,
      media: query,
      addEventListener: (_name: string, listener: typeof changed) => {
        if (query === '(max-width: 767px)') changed = listener;
      },
      removeEventListener: () => {},
    })) as unknown as typeof window.matchMedia;
    try {
      render(ProcessDesigner, { props: { projectId: 'pm-mcp-clients' } });
      await opened();
      await validated();
      await fireEvent.click(screen.getByTestId('validation-toggle'));
      await fireEvent.click(screen.getByTestId('preview-button'));
      await screen.findByTestId('composed-preview');

      changed({ matches: true });
      await waitFor(() =>
        expect(screen.getByTestId('validation-toggle')).toHaveAttribute('aria-expanded', 'false'),
      );
      await fireEvent.click(screen.getByTestId('validation-toggle'));

      expect(screen.queryByTestId('composed-preview')).toBeNull();
    } finally {
      window.matchMedia = original;
    }
  });

  it('limits the band to half of the height and lets it scroll', () => {
    const band = blockOf(bandSheet, '.validation ');
    expect(band).toMatch(/max-block-size:\s*50%/);
    expect(band).toMatch(/overflow-y:\s*auto/);
  });

  it('says why the composition is not run when no project is enrolled', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(explorerOf([]));
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue({
      ...validResult,
      stages: [
        { name: 'parse', status: 'passed' },
        { name: 'rules', status: 'passed' },
        { name: 'invariants', status: 'passed' },
        { name: 'composition', status: 'not_run' },
      ],
      composed: null,
    });
    render(ProcessDesigner);
    await opened();
    await validated();

    expect(screen.getByTestId('validation-stage-composition')).toHaveTextContent(
      'No project is enrolled: the composition is not run.',
    );
  });

  it('keeps the bare "not run" for a stage that follows a failed one', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(explorerOf([]));
    vi.spyOn(apiClient, 'validateWorkflow').mockResolvedValue(unparsedResult);
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('validate-button'));

    const stage = await screen.findByTestId('validation-stage-composition');
    expect(stage).toHaveTextContent('not run');
    expect(stage.textContent).not.toContain('No project is enrolled');
  });

  it('names the project of the composed process and offers the choice among the enrolled ones at machine scope', async () => {
    const validate = vi
      .spyOn(apiClient, 'validateWorkflow')
      .mockImplementation(async (payload) => ({
        ...validResult,
        composed: composedFor(payload.project ?? 'machine'),
      }));
    render(ProcessDesigner);
    await opened();
    await validated();
    await fireEvent.click(screen.getByTestId('validation-toggle'));
    await fireEvent.click(screen.getByTestId('preview-button'));

    const preview = await screen.findByTestId('composed-preview');
    await waitFor(() =>
      expect(within(preview).getByRole('heading', { level: 2 })).toHaveTextContent(
        'If a plan started now in pm-mcp-clients',
      ),
    );
    expect(preview.textContent).not.toContain("this machine's projects");
    expect(
      await screen.findByTestId('preview-node-phase-1-init-pm-mcp-clients'),
    ).toBeInTheDocument();
    expect(validate).toHaveBeenCalledWith(expect.objectContaining({ project: 'pm-mcp-clients' }));

    const choice = within(preview).getByRole('combobox', { name: 'Project' });
    await fireEvent.change(choice, { target: { value: 'api-sheriff' } });

    await waitFor(() =>
      expect(within(preview).getByRole('heading', { level: 2 })).toHaveTextContent(
        'If a plan started now in API-Sheriff',
      ),
    );
    expect(await screen.findByTestId('preview-node-phase-1-init-api-sheriff')).toBeInTheDocument();
  });

  it('says so when the composed process of the chosen project cannot be read', async () => {
    vi.spyOn(apiClient, 'validateWorkflow').mockImplementation(async (payload) => {
      if (payload.project) throw new Error('offline');
      return validResult;
    });
    render(ProcessDesigner);
    await opened();
    await validated();
    await fireEvent.click(screen.getByTestId('validation-toggle'));
    await fireEvent.click(screen.getByTestId('preview-button'));

    expect(await screen.findByTestId('preview-failed')).toHaveTextContent(
      'The composed process of pm-mcp-clients could not be read.',
    );
  });
});

describe('ProcessDesigner: what is read only does not look like a field (WR2-248)', () => {
  it('shows type, entries and exits of a replacing unit as text with the reason, and "none" where nothing is set', async () => {
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));

    for (const id of ['frontmatter-type', 'frontmatter-entries', 'frontmatter-exits']) {
      expect(screen.getByTestId(id).tagName).not.toBe('INPUT');
    }
    expect(screen.getByTestId('frontmatter-type')).toHaveTextContent('subworkflow');
    expect(screen.getByTestId('frontmatter-entries')).toHaveTextContent('start');
    expect(screen.getByTestId('frontmatter-exits')).toHaveTextContent('none');
    expect(screen.getByTestId('panel-about')).toHaveTextContent(
      'kept: it replaces a unit of this type, with these entries and exits',
    );
    // What can be edited stays a field.
    expect(screen.getByTestId('frontmatter-name').tagName).toBe('INPUT');
  });

  it('shows every value of a compiled unit as text', async () => {
    render(ProcessDesigner, { props: { unitId: 'epic', level: 'compiled' } });
    await waitFor(() => expect(screen.getByTestId('designer-unit')).toHaveTextContent('epic'));
    await fireEvent.click(screen.getByRole('tab', { name: 'About' }));

    const panel = screen.getByTestId('panel-about');
    expect(panel.querySelectorAll('input, textarea')).toHaveLength(0);
    expect(screen.getByTestId('frontmatter-name')).toHaveTextContent('Epic');
    expect(screen.getByTestId('frontmatter-modified')).toHaveTextContent('2026-10-14');
  });

  it('draws the icon and the descriptions with the fields of the app, and keeps the tabs above the scrolling fields', () => {
    expect(designerSheet).not.toContain('frontmatter__input');
    expect(designerSheet).not.toContain('frontmatter__description');
    expect(blockOf(designerSheet, '.designer__panel ')).toMatch(/overflow:\s*hidden/);
    expect(blockOf(designerSheet, '.designer__panel-body ')).toMatch(/overflow-y:\s*auto/);
  });
});

describe('ProcessDesigner: the lists of units and blocks (WR2-368, WR2-370)', () => {
  it('puts the code of a unit on a line of its own and never cuts it', () => {
    const name = blockOf(designerSheet, '.designer__unit-name ');
    expect(name).toMatch(/flex-direction:\s*column/);
    expect(name).not.toMatch(/text-overflow|nowrap/);
    const code = blockOf(designerSheet, '.designer__unit-name .designer__unit-id');
    expect(code).toMatch(/overflow-wrap:\s*anywhere/);
    expect(code).not.toMatch(/text-overflow|nowrap/);
  });

  it('gives the act of a block a column of its own, so its word starts at one place in every row', () => {
    const row = blockOf(paletteSheet, '.palette__item ');
    expect(row).toMatch(/display:\s*grid/);
    expect(row).toMatch(/grid-template-columns:\s*minmax\(0,\s*1fr\)\s+max-content/);
    expect(blockOf(paletteSheet, '.palette__name ')).toMatch(/overflow-wrap:\s*anywhere/);
  });
});

/** Closes a finished placing, as soon as its button is free. */
async function closePlaced(): Promise<void> {
  const close = within(screen.getByTestId('place-dialog')).getByRole('button', { name: 'Close' });
  await waitFor(() => expect(close).toBeEnabled());
  await fireEvent.click(close);
}

/** Opens the place dialogue of the validated open unit. */
async function openPlace(): Promise<void> {
  await validated();
  await fireEvent.click(screen.getByTestId('place-button'));
  await screen.findByTestId('place-targets');
}

/**
 * Chooses a target in the place dialogue.
 *
 * @param name the accessible name of the target's radio
 */
async function chooseTarget(name: string | RegExp): Promise<void> {
  await fireEvent.click(within(screen.getByTestId('place-dialog')).getByRole('radio', { name }));
}

/** The draft differs from the installed copy by one changed line. */
async function editOneLine(): Promise<void> {
  const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
  await fireEvent.input(editor, {
    target: { value: editor.value.replace('finalize.archive-plan', 'finalize.done') },
  });
}

describe('ProcessDesigner: placing names its target and its effect (WR2-249, WR2-251, WR2-259)', () => {
  it.each([
    ['the reason the runtime names', 'the branch is protected', 'the branch is protected'],
    ['the sentence of an act without a reason', undefined, 'Action failed'],
  ])('says a landing that failed as failed, with %s', async (_case, reason, said) => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'failed',
      steps: ['written'],
      reason,
    });
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    const draft = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    const failed = await screen.findByTestId('designer-place-failed');
    expect(failed).toHaveTextContent('The landing failed: ' + said);
    expect(failed).toHaveTextContent('The unit is not in force.');
    expect(screen.queryByTestId('designer-place-done')).toBeNull();
    expect(screen.getByTestId('workflow-text')).toHaveValue(draft);
    // The draft survives a reload, and the retry places the same text again.
    expect(localStorage.getItem('pm_designer_draft')).toContain('finalize.done');
    await fireEvent.click(
      within(screen.getByTestId('place-dialog')).getByRole('button', { name: 'Try again' }),
    );
    await waitFor(() => expect(apiClient.placeWorkflowUnit).toHaveBeenCalledTimes(2));
    expect(vi.mocked(apiClient.placeWorkflowUnit).mock.calls[1]).toEqual(
      vi.mocked(apiClient.placeWorkflowUnit).mock.calls[0],
    );
  });

  it('says under a project that it writes the team’s file, and which copy is in force at the chosen target now', async () => {
    const inProject: WorkflowUnit = {
      ...finalize,
      level_in_force: 'project',
      levels: [
        { level: 'project', text: finalizeText, revision: 2, digest: 'sha256:pf6-p2' },
        ...finalize.levels,
      ],
    };
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) =>
      project === 'api-sheriff' ? [inProject] : project === 'pm-mcp-clients' ? [epic] : units,
    );
    render(ProcessDesigner);
    await opened();
    await openPlace();

    const dialog = screen.getByTestId('place-dialog');
    expect(dialog).toHaveTextContent(
      "the team's file .marshall/config/phase-6-finalize.pmwf, written in the project's checkout; whether it is committed follows the project's landing",
    );
    await waitFor(() =>
      expect(screen.getByTestId('place-now')).toHaveTextContent(
        "Now in force on this machine: this machine's copy (revision 4).",
      ),
    );

    await chooseTarget(/API-Sheriff/);
    await waitFor(() =>
      expect(screen.getByTestId('place-now')).toHaveTextContent(
        "Now in force in API-Sheriff: the project's copy (revision 2).",
      ),
    );

    await chooseTarget(/pm-mcp-clients/);
    await waitFor(() =>
      expect(screen.getByTestId('place-now')).toHaveTextContent(
        'Not yet in force in pm-mcp-clients.',
      ),
    );
  });

  it('counts one line in the singular, says once what is replaced and leaves a zero count out', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));

    const replaces = await screen.findByTestId('place-replaces');
    expect(replaces).toHaveTextContent("Replaces this machine's copy at the target.");
    // The first edit stamps the date and the version, which changes two lines beside the edited one.
    expect(replaces).toHaveTextContent(/\+3 lines, −3 lines$/);
    const dialog = screen.getByTestId('place-dialog');
    expect(dialog.textContent).not.toContain("against this machine's copy");
    expect(screen.getByTestId('place-projects')).toHaveTextContent(
      'In force in pm-mcp-clients, API-Sheriff.',
    );
    expect(dialog.textContent).not.toContain('keep their own copy');
  });

  it('names the level it compares with in the right German case where the target has no copy', async () => {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await fireEvent.click(screen.getByTestId('validate-button'));
    await waitFor(() => expect(screen.getByTestId('validation-valid')).toBeInTheDocument());
    await fireEvent.click(screen.getByTestId('place-button'));
    await screen.findByTestId('place-targets');
    await chooseTarget(/API-Sheriff/);
    await fireEvent.click(screen.getByTestId('place-compare'));

    const against = await screen.findByTestId('place-against');
    expect(against).toHaveTextContent('gegenüber der Kopie dieser Maschine');
    expect(against).toHaveTextContent(/\+3 Zeilen, −3 Zeilen$/);
    expect(screen.getByTestId('place-creates')).toBeInTheDocument();
  });

  it.each([
    {
      locale: 'en' as const,
      hint: "the team's file .marshall/config/phase-6-finalize.pmwf, written in the project's checkout; whether it is committed follows the project's landing",
      progress: 'The unit is written to the chosen target; the result names each step.',
      promise: /committed and landed|written, committed/,
    },
    {
      locale: 'de' as const,
      hint: 'die Datei des Teams .marshall/config/phase-6-finalize.pmwf, geschrieben im Checkout des Projekts; ob sie committet wird, bestimmt die Landung des Projekts',
      progress:
        'Die Einheit wird an das gewählte Ziel geschrieben; das Ergebnis nennt jeden Schritt.',
      promise: /committet und gelandet|festgeschrieben/,
    },
  ])(
    'promises no commit before the placing, since the way the project lands is not served ($locale)',
    async ({ locale, hint, progress, promise }) => {
      // The placing stays unanswered, so the dialogue keeps the text it shows while it runs.
      vi.spyOn(apiClient, 'placeWorkflowUnit').mockReturnValue(new Promise(() => {}));
      currentLocale.set(locale);
      messagesStore.set(loadMessages(locale));
      render(ProcessDesigner);
      await opened();
      await editOneLine();
      await openPlace();
      const dialog = screen.getByTestId('place-dialog');
      expect(dialog).toHaveTextContent(hint);
      expect(dialog).not.toHaveTextContent(promise);

      await chooseTarget(/API-Sheriff/);
      await fireEvent.click(screen.getByTestId('place-compare'));
      await fireEvent.click(await screen.findByTestId('place-confirm'));

      await waitFor(() => expect(dialog).toHaveTextContent(progress));
      expect(dialog).not.toHaveTextContent(promise);
    },
  );

  it.each([
    {
      target: 'api-sheriff',
      radio: /API-Sheriff/,
      steps: ['written', 'committed', 'landed'],
      written: 'written to .marshall/recipes/my-recipe.pmwf',
    },
    {
      target: 'machine',
      radio: /On this machine/,
      steps: ['written'],
      written: 'written to recipes/my-recipe.pmwf',
    },
  ])(
    'names the file of a recipe beside the recipes, in the hint and in the result ($target)',
    async ({ target, radio, steps, written }) => {
      vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
        unit: 'my-recipe',
        target,
        status: 'landed',
        steps,
        digest: 'sha256:placed',
      });
      render(ProcessDesigner, { props: { unitId: 'my-recipe' } });
      await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
      await fireEvent.input(screen.getByTestId('workflow-text'), {
        target: { value: recipeText.replace('done -> done', 'done -> finished') },
      });
      await openPlace();
      const dialog = screen.getByTestId('place-dialog');
      // Soft, so a wrong hint does not hide a wrong result.
      expect.soft(dialog).toHaveTextContent("the team's file .marshall/recipes/my-recipe.pmwf");
      expect.soft(dialog).not.toHaveTextContent('.marshall/config/');

      await chooseTarget(radio);
      await fireEvent.click(screen.getByTestId('place-compare'));
      await fireEvent.click(await screen.findByTestId('place-confirm'));

      const landing = await screen.findByTestId('designer-landing');
      expect(landing.querySelector('li')?.textContent?.trim()).toBe(written);
    },
  );

  it('sends the kind the text gives with every request, and keeps the path it placed at (review)', async () => {
    const validate = vi.mocked(apiClient.validateWorkflow);
    const place = vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    render(ProcessDesigner);
    await opened();
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: finalizeText.replace('type: subworkflow', 'type: recipe') },
    });
    validate.mockClear();
    await openPlace();
    await chooseTarget(/On this machine/);
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    const landing = await screen.findByTestId('designer-landing');

    const kinds = validate.mock.calls.map(([request]) => request.unit_kind);
    expect(kinds.length).toBeGreaterThan(1);
    expect(new Set(kinds)).toEqual(new Set(['recipe']));
    expect(place.mock.calls[0][2].unit_kind).toBe('recipe');
    expect(landing).toHaveTextContent('written to recipes/phase-6-finalize.pmwf');

    // The text behind the dialogue is another one by now; the file was written where it was.
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value: finalizeText } });
    expect(landing).toHaveTextContent('written to recipes/phase-6-finalize.pmwf');
  });

  it('titles the finished placing as placed and says the result once: in the dialogue, then on the page', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    const done = await screen.findByTestId('designer-place-done');
    expect(done).toHaveTextContent('Placed on this machine: Finalize by Oliver Wolff');
    const dialog = screen.getByTestId('place-dialog');
    expect(within(dialog).getByRole('heading', { level: 2 })).toHaveTextContent(
      'Placed on this machine',
    );
    expect(screen.queryByTestId('designer-placed')).toBeNull();

    await closePlaced();
    expect(await screen.findByTestId('designer-placed')).toHaveTextContent(
      'Placed on this machine: Finalize by Oliver Wolff',
    );
  });

  it('names the project a unit was placed in, and the head follows to that project’s copy', async () => {
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
      unit: 'phase-6-finalize',
      target: 'api-sheriff',
      status: 'landed',
      steps: ['written', 'committed', 'landed'],
      author: 'Oliver Wolff',
      digest: 'sha256:placed',
    });
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await chooseTarget(/API-Sheriff/);
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-place-done')).toHaveTextContent(
      'Placed in API-Sheriff: Finalize by Oliver Wolff',
    );
    const dialog = screen.getByTestId('place-dialog');
    expect(within(dialog).getByRole('heading', { level: 2 })).toHaveTextContent(
      'Placed in API-Sheriff',
    );
    await waitFor(() =>
      expect(screen.getByTestId('designer-head-level')).toHaveTextContent("the project's copy"),
    );
    expect(screen.getByTestId('designer-checked')).toHaveTextContent('checked against API-Sheriff');
  });
});

describe('ProcessDesigner: removing says what follows and that it happened (WR2-253, WR2-260)', () => {
  it('names the consequence of removing the only copy', async () => {
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent("Remove this machine's copy of my-recipe?");
    expect(dialog).toHaveTextContent(
      'This unit is then gone from this machine; a process that calls it does not validate.',
    );
  });

  it('starts the German question with a capital letter', async () => {
    currentLocale.set('de');
    messagesStore.set(loadMessages('de'));
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(within(dialog).getByRole('heading')).toHaveTextContent(
      /^Die Kopie dieser Maschine von my-recipe entfernen\?$/,
    );
  });

  it('says that the open unit was removed and opens no other unit by itself', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));
    list.mockResolvedValue([finalize, epic]);

    await screen.findByTestId('confirm-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    const line = await screen.findByTestId('designer-notice');
    expect(line).toHaveTextContent("Removed: this machine's copy of my-recipe.");
    expect(line.closest('[role="status"]')).not.toBeNull();
    expect(screen.getByTestId('workflow-text')).toHaveValue('');
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('—');
    expect(screen.queryByTestId('unit-row-my-recipe')).toBeNull();
  });

  it('keeps the open unit when another unit is removed, also where it is not the first of the list', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
    await fireEvent.click(screen.getByTestId('unit-menu-phase-6-finalize'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-phase-6-finalize'));
    list.mockResolvedValue([finalizeAtDefault, recipe, epic]);

    await screen.findByTestId('confirm-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    expect(await screen.findByTestId('designer-notice')).toHaveTextContent(
      "Removed: this machine's copy of phase-6-finalize.",
    );
    // The first unit of the list is not opened in place of the one the operator reads.
    expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('my-recipe');
  });

  it('opens the level that takes over when the copy of the open unit is removed', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    expect(screen.getByTestId('designer-head-level')).toHaveTextContent("this machine's copy");
    await fireEvent.click(screen.getByTestId('unit-menu-phase-6-finalize'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-phase-6-finalize'));
    list.mockResolvedValue([finalizeAtDefault, recipe, epic]);

    const dialog = await screen.findByTestId('confirm-dialog');
    expect(dialog).toHaveTextContent('Then in force: the compiled default.');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await waitFor(() =>
      expect(screen.getByTestId('designer-head-level')).toHaveTextContent('the compiled default'),
    );
    expect(screen.getByTestId('workflow-text')).toHaveValue(defaultText);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
  });

  it('keeps a changed draft across the removal of its copy, and the head names what is in force then', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    const draft = `${finalizeText}\nstate kept\n`;
    await fireEvent.input(screen.getByTestId('workflow-text'), { target: { value: draft } });
    await fireEvent.click(screen.getByTestId('unit-menu-phase-6-finalize'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-phase-6-finalize'));
    list.mockResolvedValue([finalizeAtDefault, recipe, epic]);
    await screen.findByTestId('confirm-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await screen.findByTestId('designer-notice');
    const kept = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    expect(kept).toContain('state kept');
    // The machine's copy is gone: the head does not go on naming it.
    await waitFor(() =>
      expect(screen.getByTestId('designer-head-level')).toHaveTextContent('the compiled default'),
    );
    expect(screen.getByTestId('workflow-text')).not.toHaveAttribute('readonly');
  });

  it('names no level in the head of a changed draft whose only copy was removed', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
    await fireEvent.input(screen.getByTestId('workflow-text'), {
      target: { value: `${recipeText}\nstate kept\n` },
    });
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));
    list.mockResolvedValue([finalize, epic]);
    await screen.findByTestId('confirm-dialog');
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));

    await screen.findByTestId('designer-notice');
    expect((screen.getByTestId('workflow-text') as HTMLTextAreaElement).value).toContain(
      'state kept',
    );
    await waitFor(() => expect(screen.queryByTestId('designer-head-level')).toBeNull());
  });

  it('leaves the editor to the scope chosen while the list was read again after a removal', async () => {
    let answerOld: (value: WorkflowUnit[]) => void = () => {};
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));
    await screen.findByTestId('confirm-dialog');
    // The machine's list is read again after the removal and answers late; the project's answers.
    list.mockImplementation((project) =>
      project
        ? Promise.resolve([finalize, epic])
        : new Promise<WorkflowUnit[]>((resolve) => {
            answerOld = resolve;
          }),
    );
    const callsBefore = list.mock.calls.length;
    await fireEvent.click(screen.getByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(list.mock.calls).toHaveLength(callsBefore + 1));

    await fireEvent.change(screen.getByTestId('project-select'), {
      target: { value: 'pm-mcp-clients' },
    });
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText));

    answerOld([finalize, epic]);
    await screen.findByTestId('designer-notice');
    // The late answer of the scope that was left neither empties nor replaces the editor.
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
  });
});

describe('ProcessDesigner: the units, their opener and the input (WR2-247, WR2-252, WR2-262, WR2-281)', () => {
  it('opens a unit on a press on its row, a compiled one to read', async () => {
    render(ProcessDesigner);
    await opened();

    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveValue(recipeText));
    expect(screen.getByTestId('unit-open-my-recipe').tagName).toBe('BUTTON');

    await fireEvent.click(screen.getByTestId('unit-open-epic'));
    await waitFor(() => expect(screen.getByTestId('designer-unit')).toHaveTextContent('epic'));
    expect(screen.queryByTestId('place-button')).toBeNull();
    // The whole row is the target of the press; the menu lies above it.
    expect(blockOf(designerSheet, ':global(.designer__unit-open)::after')).toMatch(/inset:\s*0/);
  });

  it('asks before a press on a row throws a changed draft away', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();

    await fireEvent.click(screen.getByTestId('unit-open-my-recipe'));

    expect(await screen.findByTestId('designer-leave-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('workflow-text')).not.toHaveValue(recipeText);
  });

  it('says where the units are without naming a side, and draws their opener as a button', async () => {
    render(ProcessDesigner);
    await opened();

    const hint = screen.getByText(/Choose an installed unit/);
    expect(hint).toHaveTextContent(
      'Choose an installed unit under Units, or start from a file, a paste, or a template.',
    );
    expect(hint.textContent).not.toContain('left');
    const opener = screen.getByTestId('panel-open');
    expect(opener).toHaveClass('btn', 'btn--secondary');
    expect(opener.querySelector('[data-icon="act.rail"]')).not.toBeNull();
    expect(opener).toHaveTextContent('Units');
  });

  it('chooses a file with a button of the app and names the chosen file beside it', async () => {
    const pick = vi.spyOn(HTMLInputElement.prototype, 'click').mockImplementation(() => {});
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));

    const input = screen.getByTestId('designer-file-input');
    // The browser's own control is not shown: it stands in a hidden box.
    expect(input.closest('[hidden]')).not.toBeNull();
    expect(screen.getByTestId('designer-file-name')).toHaveTextContent('No file chosen');
    const choose = screen.getByRole('button', { name: 'Choose a file…' });
    expect(choose).toHaveClass('btn');

    await fireEvent.click(choose);
    expect(pick).toHaveBeenCalledTimes(1);

    const file = {
      name: 'recipe.pmwf',
      size: 12,
      text: () => Promise.resolve(recipeText),
    } as unknown as File;
    Object.defineProperty(input, 'files', { value: [file], configurable: true });
    await fireEvent.change(input);

    expect(await screen.findByTestId('designer-file-name')).toHaveTextContent('recipe.pmwf');
  });

  it('names no file whose text was refused: its error stands, never its name', async () => {
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
    const input = screen.getByTestId('designer-file-input');
    const refused = {
      name: 'broken.pmwf',
      size: 12,
      text: () => Promise.resolve('state lonely\n'),
    } as unknown as File;
    Object.defineProperty(input, 'files', { value: [refused], configurable: true });
    await fireEvent.change(input);

    await screen.findByText(/The text has no header line/);
    expect(screen.getByTestId('designer-file-name')).toHaveTextContent('No file chosen');
    expect(screen.getByTestId('workflow-text')).toHaveValue(finalizeText);
  });

  it('closes the drawer after A new recipe and puts the cursor into the new text', async () => {
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByTestId('panel-open'));
    expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'true');

    await fireEvent.click(screen.getByTestId('unit-new-recipe'));

    await waitFor(() =>
      expect(screen.getByTestId('designer-panel')).toHaveAttribute('data-drawer-open', 'false'),
    );
    const recipe = (screen.getByTestId('workflow-text') as HTMLTextAreaElement).value;
    expect(recipe).toContain('workflow new-recipe version 1 format 1');
    expect(coreRefusal(recipe)).toBeNull();
    await waitFor(() => expect(screen.getByTestId('workflow-text')).toHaveFocus());
  });
});

describe('ProcessDesigner: the drawer of units on the phone (WR2-376, WR2-261)', () => {
  let restore: () => void;

  beforeEach(() => {
    restore = atPhoneWidth();
  });

  afterEach(() => {
    restore();
  });

  it('is a list of units without tabs of its own, closed by its own Close', async () => {
    render(ProcessDesigner);
    await opened();

    await fireEvent.click(screen.getByTestId('panel-open'));
    const panel = screen.getByTestId('designer-panel');
    expect(panel).toHaveAttribute('data-drawer-open', 'true');
    expect(within(panel).queryByRole('tablist')).toBeNull();
    expect(within(panel).queryByRole('tab')).toBeNull();
    expect(within(panel).queryByRole('tabpanel')).toBeNull();
    expect(within(panel).getByTestId('units-list')).toBeVisible();
    expect(within(panel).getByTestId('unit-row-my-recipe')).toBeInTheDocument();
    // The four tabs of the phone are the only ones.
    expect(screen.getAllByRole('tab')).toHaveLength(4);

    await fireEvent.click(within(panel).getByRole('button', { name: 'Close' }));
    await tick();
    expect(panel).toHaveAttribute('data-drawer-open', 'false');
    expect(screen.getByTestId('panel-open')).toHaveFocus();
  });

  it('takes the whole width, without a band between its head and its list', () => {
    const phone = blockOf(designerSheet, '@media (max-width: 767px)');
    expect(blockOf(phone, '.designer__panel--drawer-open')).toMatch(/inline-size:\s*100%/);
  });
});

describe('ProcessDesigner: what the review of deliverables 5 and 6 found', () => {
  it('hides the opener of the units where the panel stands beside the text, against the button’s own display', () => {
    const wide = designerSheet.slice(
      designerSheet.indexOf('@container designer (min-width: 64rem)'),
    );
    const hiding = /([^{}]*designer__panel-open\)?[^{}]*)\{\s*display:\s*none;/.exec(wide);
    expect(hiding).not.toBeNull();
    // `.btn` of the button is one class and its scope (0,2,0): the hiding rule needs a scoped
    // class of the designer beside the global one (0,3,0), never `!important`.
    const selector = (hiding as RegExpExecArray)[1].trim();
    expect(selector).toMatch(/^\.designer__[a-z-]+ :global\(\.designer__panel-open\)$/);
    expect(wide).not.toMatch(/designer__panel-open[^}]*!important/);
    const buttonSheet = stylesheetOf(path.resolve(__dirname, '../components/Button.svelte'));
    expect(blockOf(buttonSheet, '.btn ')).toMatch(/display:\s*inline-flex/);
    // Where the panel is a drawer nothing hides its opener.
    const drawer = designerSheet.slice(
      designerSheet.indexOf('@container designer (max-width: 63.99rem)'),
      designerSheet.indexOf('@container designer (min-width: 64rem)'),
    );
    expect(drawer).not.toContain('designer__panel-open');
  });

  it('draws the composed process the validation returned where no project can be chosen', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockResolvedValue(explorerOf([]));
    render(ProcessDesigner);
    await opened();
    await validated();
    await fireEvent.click(screen.getByTestId('validation-toggle'));
    await fireEvent.click(screen.getByTestId('preview-button'));

    const preview = await screen.findByTestId('composed-preview');
    expect(within(preview).getByTestId('preview-node-phase-1-init-machine')).toBeInTheDocument();
    expect(preview).toHaveTextContent("If a plan started now in this machine's projects");
    expect(screen.queryByTestId('preview-project')).toBeNull();
    expect(screen.queryByTestId('preview-failed')).toBeNull();
  });

  it('stays in the scope whose units it shows when the units of the placed target cannot be read', async () => {
    let placedNow = false;
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation((project) =>
      placedNow && project ? Promise.reject(new Error('network_offline')) : Promise.resolve(units),
    );
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(async () => {
      placedNow = true;
      return {
        unit: 'phase-6-finalize',
        target: 'api-sheriff',
        status: 'landed',
        steps: ['written', 'committed', 'landed'],
        author: 'Oliver Wolff',
        digest: 'sha256:placed',
      };
    });
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await chooseTarget(/API-Sheriff/);
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-place-done')).toHaveTextContent(
      'Placed in API-Sheriff: Finalize by Oliver Wolff',
    );
    await closePlaced();
    await waitFor(() => expect(screen.queryByTestId('place-dialog')).toBeNull());
    // The list is still the machine's: the head and the scope say so, and Remove… asks for it.
    expect(screen.getByTestId('designer-head-level')).toHaveTextContent("this machine's copy");
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      "checked against this machine's projects",
    );
    expect(screen.getByTestId('project-select')).toHaveValue('');
    await fireEvent.click(screen.getByTestId('unit-menu-my-recipe'));
    await fireEvent.click(await screen.findByTestId('action-unit-remove-my-recipe'));
    expect(
      within(await screen.findByTestId('confirm-dialog')).getByRole('heading'),
    ).toHaveTextContent("Remove this machine's copy of my-recipe?");
  });

  it('moves nothing to the placed target when the text is changed while that target’s units are read', async () => {
    let placedNow = false;
    let answerTarget: (value: WorkflowUnit[]) => void = () => {};
    const list = vi.spyOn(apiClient, 'getWorkflows').mockImplementation((project) =>
      placedNow && project
        ? new Promise<WorkflowUnit[]>((resolve) => {
            answerTarget = resolve;
          })
        : Promise.resolve(units),
    );
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockImplementation(async () => {
      placedNow = true;
      return {
        unit: 'phase-6-finalize',
        target: 'api-sheriff',
        status: 'landed',
        steps: ['written', 'committed', 'landed'],
        author: 'Oliver Wolff',
        digest: 'sha256:placed',
      };
    });
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await chooseTarget(/API-Sheriff/);
    await fireEvent.click(screen.getByTestId('place-compare'));
    const callsBefore = list.mock.calls.length;
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await screen.findByTestId('designer-place-done');
    await waitFor(() => expect(list.mock.calls).toHaveLength(callsBefore + 1));

    // The text stays editable while the target's units are read.
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await fireEvent.input(editor, { target: { value: `${editor.value}\nstate later\n` } });
    answerTarget([finalize]);
    // The answer is taken in the microtasks that follow it.
    for (let turn = 0; turn < 5; turn += 1) await tick();

    // The changed draft is the machine's draft: scope, head and list stay the machine's, all of them.
    expect(screen.getByTestId('project-select')).toHaveValue('');
    expect(screen.getByTestId('designer-head-level')).toHaveTextContent("this machine's copy");
    expect(screen.getByTestId('designer-checked')).toHaveTextContent(
      "checked against this machine's projects",
    );
    expect(screen.getByTestId('unit-row-my-recipe')).toBeInTheDocument();
  });

  it('names no file that the operator declined to open over a changed draft', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
    const input = screen.getByTestId('designer-file-input');
    const file = {
      name: 'other.pmwf',
      size: 12,
      text: () => Promise.resolve(recipeText),
    } as unknown as File;
    Object.defineProperty(input, 'files', { value: [file], configurable: true });
    await fireEvent.change(input);

    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Discard the draft?');
    // The question is open and the file is not taken yet.
    expect(screen.getByTestId('designer-file-name')).toHaveTextContent('No file chosen');
    await fireEvent.click(within(dialog).getByRole('button', { name: 'Stay' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(screen.getByTestId('designer-file-name')).toHaveTextContent('No file chosen');
    expect(screen.getByTestId('designer-unit')).toHaveTextContent('phase-6-finalize');
  });

  it('forgets the name of the chosen file when another input takes its place', async () => {
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
    const input = screen.getByTestId('designer-file-input');
    const file = {
      name: 'recipe.pmwf',
      size: 12,
      text: () => Promise.resolve(recipeText),
    } as unknown as File;
    Object.defineProperty(input, 'files', { value: [file], configurable: true });
    await fireEvent.change(input);
    expect(await screen.findByTestId('designer-file-name')).toHaveTextContent('recipe.pmwf');

    await fireEvent.click(screen.getByTestId('unit-open-epic'));
    // The uploaded text is a draft: opening another unit asks first, and the operator agrees.
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));
    await waitFor(() => expect(screen.getByTestId('designer-unit')).toHaveTextContent('epic'));
    expect(screen.getByTestId('designer-file-name')).toHaveTextContent('No file chosen');
  });
});

/**
 * Types one text into the editor at a place, as a key press does: the value changes, the caret
 * stands behind what was typed, and the input event fires.
 *
 * @param typed what is typed
 * @param before the text of the editor the caret stands before
 */
async function typeBefore(typed: string, before: string): Promise<HTMLTextAreaElement> {
  const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
  editor.focus();
  const at = editor.value.indexOf(before);
  editor.value = `${editor.value.slice(0, at)}${typed}${editor.value.slice(at)}`;
  editor.setSelectionRange(at + typed.length, at + typed.length);
  await fireEvent.input(editor);
  return editor;
}

describe('ProcessDesigner: the first change of a text (WC-038, WC-196)', () => {
  const signedText = finalizeText.replace(
    'author: Oliver Wolff\n---',
    'author: Oliver Wolff\nsignature: sha256:abc\n---',
  );

  /** Opens a text through the paste of the intake. */
  async function openPasted(content: string): Promise<void> {
    await fireEvent.click(screen.getByRole('radio', { name: 'Paste text' }));
    await fireEvent.input(screen.getByTestId('designer-paste'), { target: { value: content } });
    await fireEvent.click(screen.getByTestId('designer-paste-open'));
  }

  it('inserts a block where the caret stands in a file with Windows line ends', async () => {
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue({
      scope: 'machine',
      runtime_version: '0.9.0',
      digest: 'sha256:cat',
      blocks: [
        {
          kind: 'keyword',
          name: 'state',
          summary: 'A state.',
          template: 'state new\n',
          parameters: [],
          constraints: [],
          outcomes: [],
          used_in: [],
          compiled_only: false,
        },
      ],
    });
    render(ProcessDesigner);
    await opened();
    await fireEvent.click(screen.getByRole('radio', { name: 'Upload a file' }));
    const uploaded = finalizeText.replace('phase-6-finalize', 'uploaded-unit');
    const input = screen.getByTestId('designer-file-input');
    Object.defineProperty(input, 'files', {
      value: [new File([uploaded.replaceAll('\n', '\r\n')], 'unit.pmwf', { type: 'text/plain' })],
    });
    await fireEvent.change(input);
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await waitFor(() => expect(editor).toHaveValue(uploaded));
    const at = editor.value.indexOf('state finalize.review');
    editor.setSelectionRange(at, at);

    await fireEvent.click(screen.getByTestId('block-insert-state'));

    expect(editor.value).toContain('state new\nstate finalize.review');
  });

  it('writes the remembered author when the first change is made in the panel', async () => {
    localStorage.setItem('pm_designer_author', 'Ada Lovelace');
    const delivered = finalizeText.replace(
      'type: subworkflow',
      'type: subworkflow\nauthor: plan-marshall',
    );
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...units[0], levels: [{ ...units[0].levels[0], text: delivered }] },
    ]);
    render(ProcessDesigner);
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await waitFor(() => expect(editor).toHaveValue(delivered));

    await fireEvent.input(screen.getByTestId('frontmatter-description'), {
      target: { value: 'Ends the plan.' },
    });

    expect(editor.value).toContain('description: Ends the plan.');
    expect(editor.value).toContain('author: Ada Lovelace');
  });

  it('keeps the release of a text while the runtime has not named its own', async () => {
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockRejectedValue(new ClientError('timeout'));
    render(ProcessDesigner);
    await screen.findByText('The workflow units could not be loaded.');
    await openPasted(finalizeText.replace('version: 1.0.0', 'version: 0.7.0'));

    const editor = await typeBefore('X', 'finalize.archive-plan');

    expect(editor.value).toContain('version: 0.7.0');
  });

  /** Leaves the first read open. */
  function holdTheFirstRead(): (value: WorkflowUnit[]) => void {
    let answer: (value: WorkflowUnit[]) => void = () => {};
    vi.spyOn(apiClient, 'getWorkflows').mockReturnValueOnce(
      new Promise<WorkflowUnit[]>((resolve) => {
        answer = resolve;
      }),
    );
    return (value) => answer(value);
  }

  it('opens the unit of the address when the paste of the first read is discarded for it', async () => {
    const answer = holdTheFirstRead();
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    await openPasted(finalizeText.replace('phase-6-finalize', 'pasted-unit'));

    await rerender({ projectId: 'api-sheriff', unitId: epic.name });
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
    answer(units);

    await waitFor(() =>
      expect(screen.getByTestId('workflow-text')).toHaveValue(epic.levels[0].text),
    );
    expect(screen.getByTestId('designer-unit')).toHaveTextContent(epic.name);
  });

  it('asks before a paste replaces the stored draft during the first read', async () => {
    localStorage.setItem(
      'pm_designer_draft',
      JSON.stringify({
        text: finalizeText,
        unitName: 'phase-6-finalize',
        unitKind: 'subworkflow',
        projectId: 'api-sheriff',
        savedAt: '2026-10-16T12:00:00Z',
      }),
    );
    holdTheFirstRead();
    const { rerender } = render(ProcessDesigner);
    await tick();
    const pasted = finalizeText.replace('phase-6-finalize', 'pasted-unit');
    await openPasted(pasted);

    expect(await screen.findByRole('button', { name: 'Discard the draft' })).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'Discard the draft' }));
    expect(screen.getByTestId('workflow-text')).toHaveValue(pasted);

    // The router hands the written address back: the pasted draft is the one the page holds.
    await rerender({ projectId: 'api-sheriff', unitId: 'pasted-unit' });
    await tick();

    expect(screen.queryByRole('button', { name: 'Discard the draft' })).toBeNull();
    expect(screen.getByTestId('workflow-text')).toHaveValue(pasted);
  });

  it('keeps the project of a draft written where the units could not be read', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValue(new ClientError('timeout'));
    render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await screen.findByText('The workflow units could not be loaded.');

    await openPasted(finalizeText);

    const draft = JSON.parse(localStorage.getItem('pm_designer_draft') ?? '{}');
    expect(draft).toMatchObject({ projectId: 'api-sheriff', text: finalizeText });
  });

  it('reads the units again after a removal, where the first read had failed before the placing', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValueOnce(new ClientError('timeout'));
    render(ProcessDesigner);
    await screen.findByText('The workflow units could not be loaded.');
    await openPasted(finalizeText.replace('finalize.archive-plan', 'finalize.done'));
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await screen.findByTestId('designer-place-done');
    await closePlaced();
    await waitFor(() => expect(screen.getByTestId('unit-menu-phase-6-finalize')).toBeVisible());
    const reads = vi.mocked(apiClient.getWorkflows).mock.calls.length;

    await fireEvent.click(await screen.findByTestId('unit-menu-phase-6-finalize'));
    await fireEvent.click(await screen.findByRole('menuitem', { name: /Remove/ }));
    await fireEvent.click(await screen.findByTestId('confirm-dialog-confirm'));

    await waitFor(() => expect(apiClient.removeWorkflowUnit).toHaveBeenCalled());
    await waitFor(() => expect(apiClient.getWorkflows).toHaveBeenCalledTimes(reads + 1));
  });

  /** Makes the next read of the units fail when the returned function is called. */
  function failTheNextReadLater(): () => void {
    let fail: (error: Error) => void = () => {};
    vi.mocked(apiClient.getWorkflows).mockReturnValueOnce(
      new Promise<WorkflowUnit[]>((_resolve, reject) => {
        fail = reject;
      }),
    );
    return () => fail(new ClientError('timeout'));
  }

  /** @returns the member of the address the designer wrote last */
  function addressOf(member: string): string | null {
    return new URLSearchParams(window.location.search).get(member);
  }

  /** @returns the project the stored draft names */
  function draftProject(): unknown {
    return JSON.parse(localStorage.getItem('pm_designer_draft') ?? '{}').projectId;
  }

  const unreadUnits = 'The workflow units could not be loaded.';

  /** A draft as an earlier visit stored it for a project. */
  function storeDraftFor(project: string): void {
    localStorage.setItem(
      'pm_designer_draft',
      JSON.stringify({
        text: finalizeText,
        unitName: 'phase-6-finalize',
        unitKind: 'subworkflow',
        projectId: project,
        savedAt: '2026-10-16T12:00:00Z',
      }),
    );
  }

  it.each([
    ['nothing was opened', 'nothing'],
    ['a text was pasted meanwhile', 'paste'],
    ['a discarded text was typed into meanwhile', 'type'],
  ])(
    'stands on the project asked for last where %s and no project could be read',
    async (_what, act) => {
      const read = vi
        .spyOn(apiClient, 'getWorkflows')
        .mockRejectedValueOnce(new ClientError('timeout'));
      const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
      await screen.findByText(unreadUnits);
      if (act === 'type') await openPasted(finalizeText);
      const fail = failTheNextReadLater();
      const calls = read.mock.calls.length;
      await rerender({ projectId: 'pm-mcp-clients' });
      if (act === 'type') {
        await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
      }
      await waitFor(() => expect(read).toHaveBeenCalledTimes(calls + 1));
      expect(screen.queryByText(unreadUnits)).toBeNull();
      if (act === 'paste') await openPasted(finalizeText);
      if (act === 'type') await typeBefore('X', 'finalize.archive-plan');

      fail();

      await screen.findByText(unreadUnits);
      await waitFor(() => expect(addressOf('project')).toBe('pm-mcp-clients'));
      if (act === 'nothing') await openPasted(finalizeText);
      expect(draftProject()).toBe('pm-mcp-clients');
      await typeBefore('Y', 'finalize.archive-plan');
      expect(draftProject()).toBe('pm-mcp-clients');
    },
  );

  it('keeps a text in the project of the stored draft it was opened beside', async () => {
    storeDraftFor('api-sheriff');
    const read = vi
      .spyOn(apiClient, 'getWorkflows')
      .mockRejectedValueOnce(new ClientError('timeout'));
    const { rerender } = render(ProcessDesigner);
    await screen.findByText(unreadUnits);
    const fail = failTheNextReadLater();
    const calls = read.mock.calls.length;
    await rerender({ projectId: 'pm-mcp-clients' });
    await waitFor(() => expect(read).toHaveBeenCalledTimes(calls + 1));
    await openPasted(finalizeText.replace('phase-6-finalize', 'pasted-unit'));
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));

    fail();

    await screen.findByText(unreadUnits);
    await waitFor(() => expect(addressOf('project')).toBe('api-sheriff'));
    await typeBefore('X', 'finalize.archive-plan');
    expect(draftProject()).toBe('api-sheriff');
  });

  it('shows that the finished placing can be closed only once the units are read again', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    const confirm = await screen.findByTestId('place-confirm');
    const fail = failTheNextReadLater();
    await fireEvent.click(confirm);
    await screen.findByTestId('designer-place-done');
    const close = screen.getByRole('button', { name: 'Close' });
    expect(close).toBeDisabled();
    expect(close).toHaveAttribute('aria-busy', 'true');

    fail();
    await closePlaced();

    expect(screen.queryByTestId('designer-place-done')).toBeNull();
    expect(screen.getByTestId('designer-placed')).toHaveTextContent('Placed on this machine');
    // The units of the first read still stand in the list, so nothing is missing.
    expect(screen.queryByText(unreadUnits)).toBeNull();
  });

  it('claims no unread units where another project was asked for before the refresh failed', async () => {
    holdTheFirstRead();
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    await openPasted(finalizeText.replace('finalize.archive-plan', 'finalize.done'));
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    const confirm = await screen.findByTestId('place-confirm');
    const fail = failTheNextReadLater();
    await fireEvent.click(confirm);
    await screen.findByTestId('designer-place-done');
    const answer = holdTheFirstRead();
    await rerender({ projectId: 'pm-mcp-clients' });

    fail();
    await closePlaced();
    expect(screen.queryByText(unreadUnits)).toBeNull();
    answer(units);

    await screen.findByTestId('unit-group-recipe');
    expect(screen.queryByText(unreadUnits)).toBeNull();
  });

  it('ends the skeleton when the read asked for last fails, while an older one still runs', async () => {
    holdTheFirstRead();
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    const fail = failTheNextReadLater();
    await rerender({ projectId: 'pm-mcp-clients' });
    const list = screen.getByTestId('units-list');
    expect(within(list).getByTestId('skeleton')).toBeInTheDocument();

    fail();

    await screen.findByText(unreadUnits);
    await waitFor(() => expect(within(list).queryByTestId('skeleton')).toBeNull());
    expect(within(list).getByTestId('unit-group-recipe')).toBeInTheDocument();
  });

  it('takes no signature on an indented line for a signature, and drops none', async () => {
    render(ProcessDesigner);
    await opened();
    await openPasted(
      finalizeText.replace(
        'author: Oliver Wolff\n---',
        'author: Oliver Wolff\nsignature:\n  sha256:abc\n---',
      ),
    );

    const editor = await typeBefore('X', 'finalize.archive-plan');

    expect(editor.value).toContain('  sha256:abc');
    expect(screen.queryByText(/signature was removed/i)).toBeNull();
  });

  it('stands on the second project where the first read was left for it and it failed', async () => {
    holdTheFirstRead();
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    const fail = failTheNextReadLater();
    await rerender({ projectId: 'pm-mcp-clients', unitId: epic.name });

    fail();

    await screen.findByText(unreadUnits);
    await waitFor(() => expect(addressOf('project')).toBe('pm-mcp-clients'));
    // A reload shall still open what was asked for: no text stands in its place.
    expect(addressOf('unit')).toBe(epic.name);
  });

  it('names the text on screen in the address where the unit asked for could not be read', async () => {
    const read = vi
      .spyOn(apiClient, 'getWorkflows')
      .mockRejectedValueOnce(new ClientError('timeout'));
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await screen.findByText(unreadUnits);
    await openPasted(finalizeText.replace('phase-6-finalize', 'pasted-unit'));
    const fail = failTheNextReadLater();
    await rerender({ projectId: 'api-sheriff', unitId: epic.name });
    window.history.replaceState({}, '', `/designer?project=api-sheriff&unit=${epic.name}`);
    const calls = read.mock.calls.length;
    await fireEvent.click(await screen.findByRole('button', { name: 'Discard the draft' }));
    await waitFor(() => expect(read).toHaveBeenCalledTimes(calls + 1));

    fail();

    await screen.findByText(unreadUnits);
    await waitFor(() => expect(addressOf('unit')).toBe('pasted-unit'));
    expect(addressOf('project')).toBe('api-sheriff');
  });

  it('leaves the address to the question about the draft when the first read ends under it', async () => {
    const answer = holdTheFirstRead();
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    await openPasted(finalizeText.replace('phase-6-finalize', 'pasted-unit'));
    await rerender({ projectId: 'pm-mcp-clients' });
    const discard = await screen.findByRole('button', { name: 'Discard the draft' });
    window.history.replaceState({}, '', '/designer?project=pm-mcp-clients');

    answer(units);

    await screen.findByTestId('unit-group-recipe');
    await tick();
    expect(discard).toBeInTheDocument();
    expect(addressOf('project')).toBe('pm-mcp-clients');
  });

  it('says that the units are not read where the refresh after a placing replaced the first read and failed', async () => {
    holdTheFirstRead();
    render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await tick();
    await openPasted(finalizeText.replace('finalize.archive-plan', 'finalize.done'));
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    const confirm = await screen.findByTestId('place-confirm');
    const fail = failTheNextReadLater();
    await fireEvent.click(confirm);
    await screen.findByTestId('designer-place-done');
    expect(screen.queryByText(unreadUnits)).toBeNull();

    fail();

    expect(await screen.findByText(unreadUnits)).toBeInTheDocument();
  });

  it('draws the skeleton again while a placing reads the units its first read could not', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValueOnce(new ClientError('timeout'));
    render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await screen.findByText(unreadUnits);
    await openPasted(finalizeText.replace('finalize.archive-plan', 'finalize.done'));
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    const confirm = await screen.findByTestId('place-confirm');
    const list = screen.getByTestId('units-list');
    expect(within(list).queryByTestId('skeleton')).toBeNull();
    const answer = holdTheFirstRead();
    await fireEvent.click(confirm);

    expect(await within(list).findByTestId('skeleton')).toBeInTheDocument();
    answer(units);

    expect(await within(list).findByTestId('unit-group-recipe')).toBeInTheDocument();
    expect(within(list).queryByTestId('skeleton')).toBeNull();
  });

  it('goes back to the scope it followed a placing into, also where the first read had failed', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValueOnce(new ClientError('timeout'));
    const { rerender } = render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
    await screen.findByText('The workflow units could not be loaded.');
    await openPasted(finalizeText.replace('finalize.archive-plan', 'finalize.done'));
    await openPlace();
    await chooseTarget(/machine/i);
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await screen.findByTestId('designer-place-done');
    await waitFor(() => expect(screen.getByTestId('unit-menu-phase-6-finalize')).toBeVisible());
    const select = screen.getByTestId('project-select') as HTMLSelectElement;
    expect(select.value).toBe('');

    holdTheFirstRead();
    await rerender({ projectId: 'pm-mcp-clients' });
    await typeBefore('X', 'finalize.done');
    await openPasted(finalizeText.replace('phase-6-finalize', 'pasted-unit'));
    await fireEvent.click(await screen.findByRole('button', { name: 'Stay' }));

    expect(select.value).toBe('');
    const draft = JSON.parse(localStorage.getItem('pm_designer_draft') ?? '{}');
    expect(draft.projectId).toBeNull();
  });

  it.each([
    ['is pasted', []],
    ['is kept against a second one', ['Stay']],
    ['is discarded for a second one', ['Discard the draft']],
  ])(
    'lists the units and the projects of a first read that ended after a text %s',
    async (_what, answers) => {
      let answer: (value: WorkflowUnit[]) => void = () => {};
      vi.spyOn(apiClient, 'getWorkflows').mockReturnValue(
        new Promise<WorkflowUnit[]>((resolve) => {
          answer = resolve;
        }),
      );
      render(ProcessDesigner, { props: { projectId: 'api-sheriff' } });
      await tick();
      const first = finalizeText.replace('phase-6-finalize', 'pasted-unit');
      const second = finalizeText.replace('phase-6-finalize', 'second-unit');
      await openPasted(first);
      for (const name of answers) {
        await openPasted(second);
        await fireEvent.click(await screen.findByRole('button', { name }));
      }

      answer(units);

      const list = screen.getByTestId('units-list');
      await waitFor(() => expect(list).toHaveTextContent('phase-6-finalize'));
      expect(screen.getByTestId('project-select')).toHaveValue('api-sheriff');
      expect(screen.getAllByRole('option', { name: 'API-Sheriff' }).length).toBeGreaterThan(0);
      const kept = answers.includes('Discard the draft') ? second : first;
      expect(screen.getByTestId('workflow-text')).toHaveValue(kept);
      // A reload finds the draft in the project it was opened in.
      const draft = JSON.parse(localStorage.getItem('pm_designer_draft') ?? '{}');
      expect(draft).toMatchObject({ projectId: 'api-sheriff', text: kept });
    },
  );

  it('keeps the caret behind the first typed character when the stamp changes the lines above it', async () => {
    render(ProcessDesigner);
    await opened();

    const editor = await typeBefore('X', 'finalize.archive-plan');

    await waitFor(() => expect(editor.value).toContain('modification_date: '));
    expect(editor.value.slice(0, editor.selectionStart).endsWith('done -> X')).toBe(true);
    expect(editor.selectionEnd).toBe(editor.selectionStart);
    // The line shown is the caret's: two lines more than before the stamp.
    expect(screen.getByText('13 / 14')).toBeInTheDocument();
  });

  it('stamps the text and drops the signature when a block is the first change', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue([
      { ...finalize, levels: [{ ...finalize.levels[0], text: signedText }] },
    ]);
    vi.spyOn(apiClient, 'getWorkflowCatalogue').mockResolvedValue({
      scope: 'machine',
      runtime_version: '0.9.0',
      digest: 'sha256:cat',
      blocks: [
        {
          kind: 'keyword',
          name: 'state',
          summary: 'A state.',
          template: 'state new\n',
          parameters: [],
          constraints: [],
          outcomes: [],
          used_in: [],
          compiled_only: false,
        },
      ],
    });
    render(ProcessDesigner);
    const editor = screen.getByTestId('workflow-text') as HTMLTextAreaElement;
    await waitFor(() => expect(editor).toHaveValue(signedText));
    const at = signedText.indexOf('state finalize.review');
    editor.setSelectionRange(at, at);

    await fireEvent.click(screen.getByTestId('block-insert-state'));

    expect(editor.value).not.toContain('signature:');
    expect(editor.value).toContain(`modification_date: ${new Date().toISOString().slice(0, 10)}`);
    expect(editor.value).toContain('version: 0.9.0');
    expect(screen.getByText(/The signature was removed/)).toBeInTheDocument();
    expect(editor.value).toContain('state new\nstate finalize.review');
    await waitFor(() =>
      expect(editor.value.slice(0, editor.selectionStart).endsWith('state new\n')).toBe(true),
    );
  });
});

describe('ProcessDesigner: what a placing is compared with (WC-040, WC-041)', () => {
  const changedText = finalizeText.replace('name: Finalize', 'name: Changed elsewhere');
  const changed: WorkflowUnit = {
    ...finalize,
    levels: [{ level: 'machine', text: changedText, revision: 5, digest: 'sha256:pf6-m5' }],
  };
  /** The finalize unit as a project with a copy of its own serves it. */
  const ownCopy: WorkflowUnit = {
    ...finalize,
    level_in_force: 'project',
    levels: [
      { level: 'project', text: finalizeText, revision: 1, digest: 'sha256:pf6-p1' },
      ...finalize.levels,
    ],
  };

  it('compares with the unit as it now is after a conflict, and places against its digest', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    const place = vi
      .spyOn(apiClient, 'placeWorkflowUnit')
      .mockRejectedValueOnce(new Error('conflict'));
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await screen.findByTestId('place-confirm');
    list.mockResolvedValue([changed, recipe, epic]);
    await fireEvent.click(screen.getByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-conflict-diff')).toHaveTextContent(
      'name: Changed elsewhere',
    );
    await fireEvent.click(screen.getByTestId('place-compare-again'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    await screen.findByTestId('designer-place-done');
    expect(place.mock.calls.map(([, , request]) => request.digest)).toEqual([
      finalize.levels[0].digest,
      'sha256:pf6-m5',
    ]);
  });

  it('claims no difference where the unit cannot be read again after a conflict, and compares on Try again', async () => {
    const list = vi.spyOn(apiClient, 'getWorkflows').mockResolvedValue(units);
    const place = vi
      .spyOn(apiClient, 'placeWorkflowUnit')
      .mockRejectedValueOnce(new Error('conflict'));
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await screen.findByTestId('place-confirm');
    list.mockRejectedValue(new ClientError('network_offline'));
    await fireEvent.click(screen.getByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-place-failed')).toHaveTextContent(
      /^The comparison failed: .*Nothing was placed\.$/,
    );
    expect(screen.queryByTestId('designer-conflict-diff')).toBeNull();

    list.mockResolvedValue([changed, recipe, epic]);
    await fireEvent.click(screen.getByTestId('place-retry'));
    expect(await screen.findByTestId('designer-diff')).toHaveTextContent('name: Changed elsewhere');
    expect(place).toHaveBeenCalledTimes(1);
  });

  /** Opens the confirmation of a changed text for this machine. */
  async function confirmForMachine(): Promise<void> {
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await screen.findByTestId('designer-diff');
  }

  it.each([
    {
      which: 'one keeps its own',
      own: ['api-sheriff'],
      en: 'In force in pm-mcp-clients; API-Sheriff keeps its own copy.',
      de: 'Gilt in pm-mcp-clients; API-Sheriff behält seine eigene Kopie.',
    },
    {
      which: 'every one keeps its own',
      own: ['pm-mcp-clients', 'api-sheriff'],
      en: 'In force in no project: pm-mcp-clients, API-Sheriff keep their own copy.',
      de: 'Gilt in keinem Projekt: pm-mcp-clients, API-Sheriff behalten ihre eigene Kopie.',
    },
  ])(
    'names the projects this machine’s copy comes into force in, and those that keep theirs ($which)',
    async ({ own, en, de }) => {
      vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) =>
        project && own.includes(project) ? [ownCopy] : units,
      );
      render(ProcessDesigner);
      await confirmForMachine();

      const line = await screen.findByTestId('place-projects');
      expect(line.textContent?.trim()).toBe(en);
      currentLocale.set('de');
      messagesStore.set(loadMessages('de'));
      await waitFor(() => expect(line.textContent?.trim()).toBe(de));
    },
  );

  it('says nothing about copies while the projects’ units are read', async () => {
    let answer: (value: WorkflowUnit[]) => void = () => {};
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation((project) =>
      project === 'api-sheriff'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            answer = resolve;
          })
        : Promise.resolve(units),
    );
    render(ProcessDesigner);
    await confirmForMachine();

    expect(screen.queryByTestId('place-projects')).toBeNull();
    answer([ownCopy]);
    expect(await screen.findByTestId('place-projects')).toHaveTextContent(
      'API-Sheriff keeps its own copy.',
    );
  });

  it('claims nothing about a project whose units cannot be read, and says which one it is', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation(async (project) => {
      if (project === 'api-sheriff') throw new ClientError('timeout');
      return units;
    });
    render(ProcessDesigner);
    await confirmForMachine();

    expect((await screen.findByTestId('place-projects')).textContent?.trim()).toBe(
      'In force in pm-mcp-clients.',
    );
    expect(screen.getByTestId('place-projects-unread')).toHaveTextContent(
      'Not known for API-Sheriff: the units there could not be read.',
    );
  });

  it('drops the projects read for an earlier comparison', async () => {
    const answers: Array<(value: WorkflowUnit[]) => void> = [];
    vi.spyOn(apiClient, 'getWorkflows').mockImplementation((project) =>
      project === 'api-sheriff'
        ? new Promise<WorkflowUnit[]>((resolve) => {
            answers.push(resolve);
          })
        : Promise.resolve(units),
    );
    render(ProcessDesigner);
    await confirmForMachine();
    await fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    await fireEvent.click(screen.getByTestId('place-button'));
    await fireEvent.click(await screen.findByTestId('place-compare'));
    await screen.findByTestId('designer-diff');
    await waitFor(() => expect(answers).toHaveLength(2));

    answers[1](units);
    await screen.findByTestId('place-projects');
    answers[0]([ownCopy]);
    for (let turn = 0; turn < 5; turn += 1) await tick();

    expect(screen.getByTestId('place-projects').textContent?.trim()).toBe(
      'In force in pm-mcp-clients, API-Sheriff.',
    );
  });

  it('says in the confirmation for a project when plans take the unit over, and nothing of it for this machine', async () => {
    const adoption =
      'New plans have it once it has landed; running plans adopt it at their next sync with the base only where their rule allows.';
    render(ProcessDesigner);
    await confirmForMachine();
    expect(screen.getByTestId('place-dialog')).not.toHaveTextContent(adoption);
    await fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    await fireEvent.click(screen.getByTestId('place-button'));
    await screen.findByTestId('place-targets');
    await chooseTarget(/API-Sheriff/);
    await fireEvent.click(screen.getByTestId('place-compare'));
    await screen.findByTestId('designer-diff');
    expect(screen.getByTestId('place-dialog')).toHaveTextContent(adoption);
  });

  it.each([
    { target: 'api-sheriff', radio: /API-Sheriff/, status: 'written', uncommitted: true },
    { target: 'api-sheriff', radio: /API-Sheriff/, status: 'landed', uncommitted: false },
    { target: 'machine', radio: /On this machine/, status: 'written', uncommitted: false },
  ])(
    'says with the result whether the file stays uncommitted in the checkout ($target, $status)',
    async ({ target, radio, status, uncommitted }) => {
      vi.spyOn(apiClient, 'placeWorkflowUnit').mockResolvedValue({
        unit: 'phase-6-finalize',
        target,
        status,
        steps: ['written'],
        digest: 'sha256:placed',
      });
      render(ProcessDesigner);
      await opened();
      await editOneLine();
      await openPlace();
      await chooseTarget(radio);
      await fireEvent.click(screen.getByTestId('place-compare'));
      await fireEvent.click(await screen.findByTestId('place-confirm'));
      await screen.findByTestId('designer-place-done');

      const line = screen.queryByText(
        "The project's landing hands changes back: it stays uncommitted in your checkout until you commit it.",
      );
      expect(line !== null).toBe(uncommitted);
    },
  );
});

describe('ProcessDesigner: reading the units and the projects (WC-281)', () => {
  it('draws a skeleton in place of the units and the structure until the first read settles', async () => {
    let answer: (value: WorkflowUnit[]) => void = () => {};
    vi.spyOn(apiClient, 'getWorkflows').mockReturnValue(
      new Promise<WorkflowUnit[]>((resolve) => {
        answer = resolve;
      }),
    );
    render(ProcessDesigner);
    await tick();

    const list = screen.getByTestId('units-list');
    expect(within(list).getByRole('status', { name: 'Loading workflow units' })).toHaveClass(
      'skeleton',
    );
    expect(screen.queryByTestId('unit-group-recipe')).toBeNull();
    expect(screen.queryByTestId('structure-empty')).toBeNull();

    answer(units);
    await opened();
    expect(screen.queryByTestId('skeleton')).toBeNull();
    expect(screen.getByTestId('unit-group-recipe')).toBeInTheDocument();
  });

  it('ends the skeleton when the first read fails', async () => {
    vi.spyOn(apiClient, 'getWorkflows').mockRejectedValue(new ClientError('timeout'));
    render(ProcessDesigner);
    expect(within(screen.getByTestId('units-list')).getByTestId('skeleton')).toBeInTheDocument();

    expect(await screen.findByText('The workflow units could not be loaded.')).toBeInTheDocument();
    expect(screen.queryByTestId('skeleton')).toBeNull();
  });

  const unread =
    'The enrolled projects could not be read: the choice of the scope may be incomplete.';

  it('says that the projects could not be read', async () => {
    vi.spyOn(apiClient, 'getProjectExplorer').mockRejectedValue(new ClientError('timeout'));
    render(ProcessDesigner);
    await opened();

    expect(screen.getByTestId('designer-projects-unread')).toHaveTextContent(unread);
  });

  it('keeps the projects it knows when a later read of them fails, until one succeeds', async () => {
    const explorer = vi.spyOn(apiClient, 'getProjectExplorer');
    render(ProcessDesigner);
    await opened();
    expect(screen.queryByTestId('designer-projects-unread')).toBeNull();

    explorer.mockRejectedValue(new ClientError('timeout'));
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));

    expect(await screen.findByTestId('designer-projects-unread')).toHaveTextContent(unread);
    const select = screen.getByTestId('project-select');
    expect(within(select).getByRole('option', { name: 'API-Sheriff' })).toBeInTheDocument();

    explorer.mockResolvedValue(explorerOf(['pm-mcp-clients']));
    await closePlaced();
    await fireEvent.change(select, { target: { value: 'pm-mcp-clients' } });
    await waitFor(() => expect(screen.queryByTestId('designer-projects-unread')).toBeNull());
  });
});

describe('ProcessDesigner: what is announced, named and drawn (WC-204, WC-205, WC-209, WC-280)', () => {
  it('announces the placing in a region of the dialogue that stands before it', async () => {
    let answer: (value: Awaited<ReturnType<typeof apiClient.placeWorkflowUnit>>) => void = () => {};
    vi.spyOn(apiClient, 'placeWorkflowUnit').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    await openPlace();
    const region = within(screen.getByTestId('place-dialog')).getByRole('status');
    expect(region.textContent?.trim()).toBe('');

    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    expect(region).toHaveTextContent('The unit is written to the chosen target');

    answer({
      unit: 'phase-6-finalize',
      target: 'machine',
      status: 'landed',
      steps: ['written'],
      digest: 'sha256:placed',
    });
    await waitFor(() => expect(region).toHaveTextContent('Placed on this machine: Finalize'));
    expect(region.isConnected).toBe(true);
  });

  it('announces the notes of the page in one region that stands before them', async () => {
    render(ProcessDesigner);
    const region = screen.getByTestId('designer-status');
    expect(region).toHaveAttribute('role', 'status');
    expect(region.textContent?.trim()).toBe('');
    await opened();
    await editOneLine();
    await openPlace();
    await fireEvent.click(screen.getByTestId('place-compare'));
    await fireEvent.click(await screen.findByTestId('place-confirm'));
    await screen.findByTestId('designer-place-done');
    await closePlaced();

    await waitFor(() => expect(region).toHaveTextContent('Placed on this machine: Finalize'));
  });

  it('puts the scope select back when the operator stays with the draft', async () => {
    render(ProcessDesigner);
    await opened();
    await editOneLine();
    const select = screen.getByTestId('project-select');
    await fireEvent.change(select, { target: { value: 'api-sheriff' } });

    await fireEvent.click(await screen.findByRole('button', { name: 'Stay' }));

    await waitFor(() => expect(select).toHaveValue(''));
  });

  it('gives every group of the structure pane a name', async () => {
    render(ProcessDesigner);
    await opened();
    await screen.findByTestId('rail-node-finalize.review');

    for (const group of within(screen.getByTestId('structure-pane')).getAllByRole('group')) {
      expect(group).toHaveAccessibleName();
    }
  });

  it('takes its weights from the scale and leaves the ring of a unit to the app', () => {
    for (const sheet of [designerSheet, bandSheet, paletteSheet]) {
      expect(sheet).not.toMatch(/font-weight:\s*\d/);
    }
    expect(designerSheet).not.toContain(':global(.designer__unit-open):focus-visible');
  });
});
