import { describe, it, expect, beforeEach } from 'vitest';
import { buildChain, chainFactsOf, upOf, type ChainFacts } from './chain';
import type { ProcessTree, EpicResource } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

describe('the navigation chain (PLAN-144 D2)', () => {
  beforeEach(() => {
    useCatalogue('en');
  });

  const mockProcessTree: ProcessTree = {
    plan_id: 'fix-relay',
    title: 'Fix Relay Transport',
    project: {
      project_id: 'pm-mcp-clients',
      display_name: 'Relay Transport',
    },
    epic: {
      epic_id: 'relay-hardening',
      title: 'Relay Hardening',
    },
    current_phase: 'execute',
    phase_state: 'running',
    needs_operator: false,
    instance_version: 1,
    tokens_so_far: {
      total: 100,
      input: 80,
      output: 20,
      floor: false,
      tasks_total: 1,
      tasks_measured: 1,
      none_yet: false,
      not_measured: false,
    },
    nodes: [],
    current_position_path: [],
    duration_seconds: 10,
  };

  const mockEpicResource: EpicResource = {
    epic_id: 'relay-hardening',
    project_id: 'pm-mcp-clients',
    // By contract `display_name` is the project's display name, not the epic's title.
    display_name: 'pm-mcp-clients',
    state: 'running',
    auto_start: false,
    overlap_max_files: 5,
    scope: 3,
    workstreams: [],
    sources: [],
    landings: 1,
    findings: { new: 0, open: 0, kept: 0 },
    watches: { new: 0, open: 0, kept: 0 },
    tokens: {
      total: {
        total: 200,
        input: 150,
        output: 50,
        measured: true,
        floor: false,
        measured_tasks: 2,
        not_measured_tasks: 0,
      },
      own: {
        total: 50,
        input: 40,
        output: 10,
        measured: true,
        floor: false,
        measured_tasks: 1,
        not_measured_tasks: 0,
      },
      plans: [],
      not_measured: false,
      not_measured_count: 0,
    },
    events: [],
  };

  it('builds the chain for a task: lens › project › epic › plan › task', () => {
    const facts: ChainFacts = {
      plan: mockProcessTree,
      taskId: 'TASK-1',
      taskTitle: 'Verify socket connection',
    };

    const chain = buildChain('task', facts);

    expect(chain).toHaveLength(5);

    // Segment 0: Lens
    expect(chain[0]).toEqual({
      kind: 'plan',
      title: 'Running work',
      address: { route: 'overview' },
    });

    // Segment 1: Project in running work
    expect(chain[1]).toEqual({
      kind: 'project',
      title: 'Relay Transport',
      address: { route: 'overview', project: 'pm-mcp-clients' },
    });

    // Segment 2: Epic
    expect(chain[2]).toEqual({
      kind: 'epic',
      title: 'Relay Hardening',
      address: { route: 'epic', epicId: 'relay-hardening' },
    });

    // Segment 3: Plan — a loaded title is copy, so the segment is not shortened as an identifier.
    expect(chain[3]).toEqual({
      kind: 'plan',
      title: 'Fix Relay Transport',
      address: { route: 'plan', planId: 'fix-relay' },
    });

    // Segment 4: Task (current)
    expect(chain[4]).toEqual({
      kind: 'task',
      title: 'Verify socket connection',
    });

    // Up from task leads to plan
    const up = upOf(chain, 'task');
    expect(up).toEqual({
      kind: 'plan',
      title: 'Fix Relay Transport',
      address: { route: 'plan', planId: 'fix-relay' },
    });
  });

  it('builds the chain for a plan with an epic: lens › project › epic › plan', () => {
    const facts: ChainFacts = {
      plan: mockProcessTree,
    };

    const chain = buildChain('plan', facts);

    expect(chain).toHaveLength(4);
    expect(chain[0].title).toBe('Running work');
    expect(chain[0].address).toEqual({ route: 'overview' });
    expect(chain[1].title).toBe('Relay Transport');
    expect(chain[1].address).toEqual({ route: 'overview', project: 'pm-mcp-clients' });
    expect(chain[2].title).toBe('Relay Hardening');
    expect(chain[2].address).toEqual({ route: 'epic', epicId: 'relay-hardening' });
    expect(chain[3].title).toBe('Fix Relay Transport');
    expect(chain[3].address).toBeUndefined(); // Current page has no address

    // Up from plan leads to epic
    const up = upOf(chain, 'plan');
    expect(up).toEqual({
      kind: 'epic',
      title: 'Relay Hardening',
      address: { route: 'epic', epicId: 'relay-hardening' },
    });
  });

  it('builds the chain for a plan without an epic: lens › project › plan', () => {
    const facts: ChainFacts = {
      plan: { ...mockProcessTree, epic: null },
    };

    const chain = buildChain('plan', facts);

    expect(chain).toHaveLength(3);
    expect(chain[0].title).toBe('Running work');
    expect(chain[1].title).toBe('Relay Transport');
    expect(chain[2].title).toBe('Fix Relay Transport');

    // Up from plan without epic leads to project in running work
    const up = upOf(chain, 'plan');
    expect(up).toEqual({
      kind: 'project',
      title: 'Relay Transport',
      address: { route: 'overview', project: 'pm-mcp-clients' },
    });
  });

  it('builds the chain for an epic: lens › project › epic, titled by the epic, not by display_name', () => {
    const facts: ChainFacts = {
      epic: mockEpicResource,
      epicTitle: 'Relay Hardening',
    };

    const chain = buildChain('epic', facts);

    expect(chain).toHaveLength(3);
    expect(chain[0].kind).toBe('plan');
    expect(chain[0].title).toBe('Running work');
    expect(chain[0].address).toEqual({ route: 'overview' });
    expect(chain[1].kind).toBe('project');
    expect(chain[1].title).toBe('pm-mcp-clients');
    expect(chain[1].address).toEqual({ route: 'overview', project: 'pm-mcp-clients' });
    expect(chain[2].kind).toBe('epic');
    expect(chain[2].title).toBe('Relay Hardening');
    expect(chain[2].address).toBeUndefined();
    expect(chain.map((seg) => seg.title)).toEqual([
      'Running work',
      'pm-mcp-clients',
      'Relay Hardening',
    ]);

    // Up from epic leads to project in running work
    const up = upOf(chain, 'epic');
    expect(up).toEqual({
      kind: 'project',
      title: 'pm-mcp-clients',
      address: { route: 'overview', project: 'pm-mcp-clients' },
    });
  });

  it.each([
    { locale: 'en' as const, last: 'Decomposition' },
    { locale: 'de' as const, last: 'Zerlegung' },
  ])(
    'ends the chain of a decomposition with "$last" and makes its epic a link (WR2-098)',
    ({ locale, last }) => {
      useCatalogue(locale);

      const chain = buildChain('decomposition', {
        epic: mockEpicResource,
        epicId: 'relay-hardening',
        epicTitle: 'Relay Hardening',
      });

      expect(chain.map((segment) => segment.title).slice(2)).toEqual(['Relay Hardening', last]);
      expect(chain[2]).toMatchObject({
        kind: 'epic',
        address: { route: 'epic', epicId: 'relay-hardening' },
      });
      expect(chain[3].address).toBeUndefined();
    },
  );

  it('titles the epic with its id when no title is known, never with the project name', () => {
    const chain = buildChain('epic', { epic: mockEpicResource, epicId: 'relay-hardening' });

    expect(chain[2].title).toBe('relay-hardening');
    expect(chain[2].title).not.toBe('pm-mcp-clients');
  });

  it('builds the chain for a project scoped in Running work: lens › project', () => {
    const facts: ChainFacts = {
      projectId: 'pm-mcp-clients',
      projectDisplayName: 'Relay Transport',
    };

    const chain = buildChain('overview', facts);

    expect(chain).toHaveLength(2);
    expect(chain[0].title).toBe('Running work');
    expect(chain[0].address).toEqual({ route: 'overview' });
    expect(chain[1].title).toBe('Relay Transport');
    expect(chain[1].address).toBeUndefined();

    // Up from project in running work leads to unfilled lens list
    const up = upOf(chain, 'overview');
    expect(up).toEqual({
      kind: 'plan',
      title: 'Running work',
      address: { route: 'overview' },
    });
  });

  describe('the identity marks of the chain', () => {
    const CL = { letters: 'CL', colour: 'indigo' };
    const RH = { letters: 'RH', colour: 'tone:1' };

    it('gives the project and the epic of a plan the marks its process carries', () => {
      const chain = buildChain('plan', {
        plan: {
          ...mockProcessTree,
          project: { ...mockProcessTree.project, mark: CL },
          epic: { epic_id: 'relay-hardening', title: 'Relay Hardening', mark: RH },
        },
      });

      expect(chain[1]).toMatchObject({ kind: 'project', mark: CL });
      expect(chain[2]).toMatchObject({ kind: 'epic', mark: RH, projectMark: CL });
      // The lens and the plan are no project and no epic: they keep their kind icon.
      expect(chain[0].mark).toBeUndefined();
      expect(chain[3].mark).toBeUndefined();
    });

    it('gives the epic of the epic route its mark and its project mark from the resource', () => {
      const chain = buildChain('epic', {
        epic: { ...mockEpicResource, mark: RH, project_mark: CL },
        epicTitle: 'Relay Hardening',
      });

      expect(chain[1]).toMatchObject({ kind: 'project', mark: CL });
      expect(chain[2]).toMatchObject({ kind: 'epic', mark: RH, projectMark: CL });
    });

    it('never lends the resource of another epic its mark', () => {
      const chain = buildChain('epic', {
        epic: { ...mockEpicResource, mark: RH, project_mark: CL },
        epicId: 'another-epic',
      });

      expect(chain.at(-1)).toMatchObject({ kind: 'epic', title: 'another-epic' });
      expect(chain.at(-1)?.mark).toBeUndefined();
    });

    it.each(['overview', 'project'] as const)(
      'gives the project of the %s route the mark a view read for it',
      (route) => {
        const chain = buildChain(route, {
          projectId: 'pm-mcp-clients',
          projectDisplayName: 'pm-mcp-clients',
          projectMark: { projectId: 'pm-mcp-clients', mark: CL },
        });

        expect(chain.at(-1)).toMatchObject({ kind: 'project', mark: CL });
        // The lens of the Projects page is the list, not a project: it carries no mark.
        expect(chain[0].mark).toBeUndefined();
      },
    );

    it('never lends a mark read for another project', () => {
      const chain = buildChain('project', {
        projectId: 'pm-mcp-core',
        projectMark: { projectId: 'pm-mcp-clients', mark: CL },
      });

      expect(chain.at(-1)?.mark).toBeUndefined();
    });

    it('carries no mark member for records without a mark', () => {
      const chain = buildChain('plan', { plan: mockProcessTree });

      expect(chain.every((segment) => !('mark' in segment) && !('projectMark' in segment))).toBe(
        true,
      );
    });
  });

  // WR2-292: "Work / What waits" and "Work / Projects" stood beside "Running work" with its mark.
  it.each([
    ['en', 'projects', 'project', 'Projects'],
    ['en', 'decisions', 'decision', 'Decisions'],
    ['en', 'reports', 'report', 'Reports'],
    ['en', 'inbox', undefined, 'What waits'],
    ['de', 'projects', 'project', 'Projekte'],
    ['de', 'decisions', 'decision', 'Entscheidungen'],
    ['de', 'reports', 'report', 'Berichte'],
    ['de', 'inbox', undefined, 'Was wartet'],
  ] as const)('names a lens alone, with its kind (%s, %s)', (locale, route, kind, title) => {
    useCatalogue(locale);

    const chain = buildChain(route, {});

    expect(chain.map((segment) => [segment.kind, segment.title])).toEqual([[kind, title]]);
  });

  it('leads the page that starts work back to Running work', () => {
    const chain = buildChain('start', {});

    expect(chain).toHaveLength(2);
    expect(chain[0]).toMatchObject({
      kind: 'plan',
      title: 'Running work',
      address: { route: 'overview' },
    });
    expect(chain[1].address).toBeUndefined();
  });

  it('leads the cleanup back to the system, in the group of the machine', () => {
    const chain = buildChain('cleanup', {});

    expect(chain.map((segment) => segment.title)).toEqual(['Machine', 'System', 'Cleanup']);
    expect(chain.map((segment) => segment.address)).toEqual([
      undefined,
      { route: 'system' },
      undefined,
    ]);
  });

  it('marks a plan and a task as an identifier only while no title is known', () => {
    const titled = { plan: mockProcessTree, taskId: 'TASK-1', taskTitle: 'Verify the socket' };
    expect(buildChain('plan', titled).at(-1)?.id).toBeUndefined();
    expect(buildChain('task', titled).at(-1)?.id).toBeUndefined();

    expect(buildChain('plan', { planId: 'fix-relay' }).at(-1)?.id).toBe(true);
    expect(buildChain('task', { taskId: 'TASK-1' }).at(-1)?.id).toBe(true);
  });

  describe('the facts every chain of the app is built from', () => {
    it('hands on the epic’s resource only for the epic that is selected (WC-057)', () => {
      // Another epic was selected and its read has not landed: the resource is the one left behind.
      const facts = chainFactsOf({
        currentRoute: 'epic',
        selectedEpicId: 'storage-v2',
        currentEpicResource: { ...mockEpicResource, project_id: 'left-behind' },
        currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay Hardening' },
      });

      const chain = buildChain('epic', facts);

      expect(facts.epic).toBeNull();
      expect(chain.map((segment) => segment.title)).toEqual(['Running work', 'storage-v2']);
      expect(upOf(chain, 'epic')?.address).toEqual({ route: 'overview' });
    });

    it('hands on the resource and the title of the epic that is selected', () => {
      const facts = chainFactsOf({
        currentRoute: 'epic',
        selectedEpicId: 'relay-hardening',
        currentEpicResource: mockEpicResource,
        currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay Hardening' },
      });

      expect(facts.epic).toBe(mockEpicResource);
      expect(upOf(buildChain('epic', facts), 'epic')?.address).toEqual({
        route: 'overview',
        project: 'pm-mcp-clients',
      });
    });

    it('never titles the plan on screen with the process of the plan the view left', () => {
      const facts = chainFactsOf({
        currentRoute: 'plan',
        selectedPlanId: 'storage-v2',
        currentProcessTree: mockProcessTree,
      });

      const plan = buildChain('plan', facts).at(-1);

      expect(plan?.title).toBe('storage-v2');
      expect(plan?.id).toBe(true);
    });

    it('names the project of a scoped lens by the name a loaded record of that project carries (WC-056)', () => {
      const named = chainFactsOf({
        currentRoute: 'overview',
        lensProject: 'pm-mcp-clients',
        currentProcessTree: mockProcessTree,
      });
      const unknown = chainFactsOf({
        currentRoute: 'overview',
        lensProject: 'another-project',
        currentProcessTree: mockProcessTree,
        currentProjectTitle: 'The project of the Projects lens',
      });

      expect(buildChain('overview', named)[1]).toMatchObject({ title: 'Relay Transport' });
      expect(buildChain('overview', named)[1].id).toBeUndefined();
      // No record of that project is loaded: its id stands, marked as one.
      expect(buildChain('overview', unknown)[1]).toMatchObject({
        title: 'another-project',
        id: true,
      });
    });

    it('keeps the name the Projects lens read for its own page', () => {
      const facts = chainFactsOf({
        currentRoute: 'project',
        selectedProjectId: 'pm-mcp-clients',
        currentProjectTitle: 'Relay Transport',
      });

      expect(buildChain('project', facts).at(-1)?.title).toBe('Relay Transport');
    });
  });

  it('returns no Up for the unfilled lens list', () => {
    const chain = buildChain('overview', {});

    expect(chain).toHaveLength(1);
    expect(chain[0].title).toBe('Running work');
    expect(upOf(chain, 'overview')).toBeNull();
  });

  it('returns no Up outside the lenses (e.g. cleanup, settings, reports)', () => {
    const cleanupChain = buildChain('cleanup', {});
    expect(upOf(cleanupChain, 'cleanup')).toBeNull();

    const reportsChain = buildChain('reports', {});
    expect(upOf(reportsChain, 'reports')).toBeNull();

    const settingsChain = buildChain('settings', {});
    expect(upOf(settingsChain, 'settings')).toBeNull();

    const projectsChain = buildChain('projects', {});
    expect(upOf(projectsChain, 'projects')).toBeNull();
  });
});
