import { get } from 'svelte/store';
import { t } from '../i18n';
import type { AppRoute, Address, TitleState } from '../routes';
import type { IdentityMarkRecord, ProcessTree, EpicResource } from '../api/client';
import type { Kind } from '../components/KindMark.svelte';
import { pathOf } from '../shell/nav';
import type { RuntimeState } from '../stores/runtime';

/**
 * One segment of the navigation chain: kind, title and address.
 */
export interface ChainSegment {
  key?: string;
  kind?: Kind;
  title: string;
  address?: Address;
  id?: boolean;
  /** The identity mark of the project or the epic the segment names, as the wire carries it. */
  mark?: IdentityMarkRecord | null;
  /** For an epic's segment: the mark of its project, the tile behind the epic's. */
  projectMark?: IdentityMarkRecord | null;
}

/**
 * What the chain function reads to construct the chain from what the app already loads.
 */
export interface ChainFacts {
  plan?: ProcessTree | null;
  epic?: EpicResource | null;
  planId?: string | null;
  epicId?: string | null;
  projectId?: string | null;
  projectDisplayName?: string | null;
  /** The mark of a project as a view read it, with the project it belongs to. */
  projectMark?: { projectId: string; mark?: IdentityMarkRecord | null } | null;
  /** The shown epic's own title, which the epic's process carries (never `display_name`). */
  epicTitle?: string | null;
  taskId?: string | null;
  taskTitle?: string | null;
  /** The title of the open decision, so the trail names the object rather than only its lens. */
  decisionId?: string | null;
  decisionTitle?: string | null;
  /** The title of the open report, so the trail names the object rather than only its lens. */
  reportId?: string | null;
  reportTitle?: string | null;
  /** The project name of an onboarding run, never the run's id. */
  onboardingProjectName?: string | null;
  titleState?: TitleState;
}

type Translator = (key: string, args?: Record<string, string | number>) => string;

/** What the store holds that a chain is built from. */
export type ChainState = Partial<
  Pick<
    RuntimeState,
    | 'currentRoute'
    | 'currentProcessTree'
    | 'currentEpicResource'
    | 'currentEpicTitle'
    | 'selectedPlanId'
    | 'selectedEpicId'
    | 'selectedTaskId'
    | 'selectedProjectId'
    | 'lensProject'
    | 'currentProjectTitle'
    | 'currentProjectMark'
    | 'selectedDecisionId'
    | 'currentDecisionTitle'
    | 'selectedReportId'
    | 'currentReportTitle'
    | 'currentOnboardingProjectName'
  >
> &
  TitleState;

/**
 * The display name of a project, from a loaded record that names that project: the process of a
 * plan or the resource of an epic. Each record is asked only for the project it names.
 *
 * @param state the store's state
 * @param projectId the project
 * @returns its name, or `undefined` when no loaded record of it carries one
 */
function loadedProjectName(state: ChainState, projectId: string | null): string | undefined {
  if (!projectId) return undefined;
  const ofPlan = state.currentProcessTree?.project;
  if (ofPlan?.project_id === projectId && ofPlan.display_name) {
    return ofPlan.display_name;
  }
  const epic = state.currentEpicResource;
  // By contract the resource's `display_name` is its project's.
  return epic?.project_id === projectId && epic.display_name ? epic.display_name : undefined;
}

/**
 * The facts of the chain as the store holds them, each record handed on only for the object that
 * is selected: between the selection of another plan or epic and the arrival of its read, the
 * record of the one left behind names nothing. The breadcrumb and Up are built from these same
 * facts, so they never disagree.
 *
 * @param state the store's state
 * @returns the facts `buildChain` reads
 */
export function chainFactsOf(state: ChainState): ChainFacts {
  const tree = state.currentProcessTree;
  const resource = state.currentEpicResource;
  const title = state.currentEpicTitle;
  const projectId = state.selectedProjectId || state.lensProject || null;
  return {
    plan: tree && tree.plan_id === state.selectedPlanId ? tree : null,
    epic: resource && resource.epic_id === state.selectedEpicId ? resource : null,
    epicTitle: title && title.epicId === state.selectedEpicId ? title.title : undefined,
    planId: state.selectedPlanId,
    epicId: state.selectedEpicId,
    taskId: state.selectedTaskId,
    projectId,
    // The Projects lens reads the name of its own page; a scoped lens takes the name from a
    // loaded record of that project, since the name the Projects lens read last may be another's.
    projectDisplayName:
      state.currentRoute === 'project'
        ? state.currentProjectTitle
        : loadedProjectName(state, projectId),
    projectMark: state.currentProjectMark,
    decisionId: state.selectedDecisionId,
    decisionTitle: state.currentDecisionTitle,
    reportId: state.selectedReportId,
    reportTitle: state.currentReportTitle,
    onboardingProjectName: state.currentOnboardingProjectName,
    titleState: { ...state, onboardingProjectName: state.currentOnboardingProjectName },
  };
}

/**
 * The mark of a project of the chain. Each record is asked only for the project it names, so a
 * stale selection never lends its mark to another project.
 *
 * @param facts the facts the app loaded
 * @param projectId the project the segment names
 * @returns its mark as the wire carries it, or `null` when no loaded record holds one
 */
function projectMarkIn(facts: ChainFacts, projectId: string): IdentityMarkRecord | null {
  if (!projectId) return null;
  if (facts.plan?.project?.project_id === projectId && facts.plan.project.mark) {
    return facts.plan.project.mark;
  }
  if (facts.epic?.project_id === projectId && facts.epic.project_mark) {
    return facts.epic.project_mark;
  }
  return facts.projectMark?.projectId === projectId ? (facts.projectMark.mark ?? null) : null;
}

/**
 * @param facts the facts the app loaded
 * @param projectId the project the segment names
 * @returns the segment's mark member, or no member when no loaded record holds a mark
 */
function projectMarkOfSegment(facts: ChainFacts, projectId: string): Pick<ChainSegment, 'mark'> {
  const mark = projectMarkIn(facts, projectId);
  return mark ? { mark } : {};
}

/**
 * @param facts the facts the app loaded
 * @param mark the epic's own mark as its record carries it
 * @param projectId the project the epic belongs to
 * @returns the segment's two mark members, or none when the epic's record holds no mark
 */
function epicMarkOfSegment(
  facts: ChainFacts,
  mark: IdentityMarkRecord | null | undefined,
  projectId: string,
): Pick<ChainSegment, 'mark' | 'projectMark'> {
  return mark ? { mark, projectMark: projectMarkIn(facts, projectId) } : {};
}

function buildTaskChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const plan = facts.plan;
  const planId = facts.planId || plan?.plan_id || '';
  const planTitle = plan?.title || planId;
  const projectId = facts.projectId || plan?.project?.project_id || '';
  const projectTitle = facts.projectDisplayName || plan?.project?.display_name || projectId;
  const epic = plan?.epic;

  const segments: ChainSegment[] = [
    {
      kind: 'plan',
      title: translate('overview.running.title'),
      address: { route: 'overview' },
    },
  ];

  if (projectId) {
    segments.push({
      kind: 'project',
      title: projectTitle,
      address: { route: 'overview', project: projectId },
      ...projectMarkOfSegment(facts, projectId),
    });
  }

  if (epic) {
    const epicTitle = epic.title ?? '';
    segments.push({
      kind: 'epic',
      title: epicTitle || epic.epic_id,
      // An epic with no title of its own shows its id, so only that case is shortened on a phone.
      ...(epicTitle === '' ? { id: true } : {}),
      address: { route: 'epic', epicId: epic.epic_id },
      ...epicMarkOfSegment(facts, epic.mark, projectId),
    });
  }

  if (planId) {
    segments.push({
      kind: 'plan',
      title: planTitle,
      // A loaded title is copy; only a plan with no title of its own shows an id.
      ...(plan?.title ? {} : { id: true }),
      address: { route: 'plan', planId },
    });
  }

  segments.push({
    kind: 'task',
    title: facts.taskTitle || facts.taskId || translate('common.kind.task'),
    ...(facts.taskTitle ? {} : { id: true }),
  });

  return segments;
}

function buildPlanChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const plan = facts.plan;
  const planId = facts.planId || plan?.plan_id || '';
  const planTitle = plan?.title || planId;
  const projectId = facts.projectId || plan?.project?.project_id || '';
  const projectTitle = facts.projectDisplayName || plan?.project?.display_name || projectId;
  const epic = plan?.epic;

  const segments: ChainSegment[] = [
    {
      kind: 'plan',
      title: translate('overview.running.title'),
      address: { route: 'overview' },
    },
  ];

  if (projectId) {
    segments.push({
      kind: 'project',
      title: projectTitle,
      address: { route: 'overview', project: projectId },
      ...projectMarkOfSegment(facts, projectId),
    });
  }

  if (epic) {
    segments.push({
      kind: 'epic',
      title: epic.title || epic.epic_id,
      address: { route: 'epic', epicId: epic.epic_id },
      ...epicMarkOfSegment(facts, epic.mark, projectId),
    });
  }

  segments.push({
    kind: 'plan',
    title: planTitle,
    // A loaded title is copy; only a plan with no title of its own shows an id.
    ...(plan?.title ? {} : { id: true }),
  });

  return segments;
}

function buildEpicChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const epic = facts.epic;
  const epicId = facts.epicId || epic?.epic_id || '';
  const epicProjectId = epic?.project_id || '';
  // The project and its link both come from the epic's own resource when it is loaded, so a stale
  // selection can never label one project and link to another.
  const projectId = epicProjectId || facts.projectId || '';
  const projectTitle = facts.projectDisplayName || epic?.display_name || projectId;
  // The epic's own title, never the resource's `display_name`, which is the project's by contract.
  const epicTitle = facts.epicTitle || epicId;

  const segments: ChainSegment[] = [
    {
      kind: 'plan',
      title: translate('overview.running.title'),
      address: { route: 'overview' },
    },
  ];

  if (projectId) {
    segments.push({
      kind: 'project',
      title: projectTitle,
      address: { route: 'overview', project: projectId },
      ...projectMarkOfSegment(facts, projectId),
    });
  }

  segments.push({
    kind: 'epic',
    title: epicTitle,
    // The epic's own title is copy; only a read that answered no title shows its id.
    ...(facts.epicTitle ? {} : { id: true }),
    // The loaded resource is asked only for the epic it is the resource of.
    ...epicMarkOfSegment(facts, epic?.epic_id === epicId ? epic.mark : null, projectId),
  });

  return segments;
}

/**
 * The chain of an epic's decomposition: the epic's chain with the epic as a link, since it is no
 * longer the page, and the decomposition as the page the chain ends with.
 *
 * @param facts the facts loaded by the app
 * @param translate translation function
 * @returns the chain segments, the first to the last
 */
function buildDecompositionChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const segments = buildEpicChain(facts, translate);
  const epicId = facts.epicId || facts.epic?.epic_id || '';
  const epic = segments.at(-1);
  if (epic && epicId) {
    epic.address = { route: 'epic', epicId };
  }
  segments.push({ title: translate('decomposition.name') });
  return segments;
}

function buildOverviewChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const projectId = facts.projectId;
  const projectTitle = facts.projectDisplayName || projectId || '';

  if (projectId) {
    return [
      {
        kind: 'plan',
        title: translate('overview.running.title'),
        address: { route: 'overview' },
      },
      {
        kind: 'project',
        title: projectTitle,
        // A project's display name is copy; only a project with no name shows its id.
        ...(facts.projectDisplayName ? {} : { id: true }),
        ...projectMarkOfSegment(facts, projectId),
      },
    ];
  }

  return [
    {
      kind: 'plan',
      title: translate('overview.running.title'),
    },
  ];
}

function buildProjectChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const projectId = facts.projectId || '';
  const projectTitle = facts.projectDisplayName || projectId || translate('project.explorer.title');
  const segments: ChainSegment[] = [
    {
      kind: 'project',
      title: translate('project.explorer.title'),
      address: { route: 'projects' },
    },
  ];
  if (projectId || facts.projectDisplayName) {
    segments.push({
      kind: 'project',
      title: projectTitle,
      // A project's display name is copy; only a project with no name shows its id.
      ...(facts.projectDisplayName ? {} : { id: true }),
      ...projectMarkOfSegment(facts, projectId),
    });
  }
  return segments;
}

function buildDecisionChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const decisionTitle = facts.decisionTitle || facts.decisionId || '';
  const segments: ChainSegment[] = [
    {
      kind: 'decision',
      title: translate('decisions.list.title'),
      address: { route: 'decisions' },
    },
  ];
  if (decisionTitle) {
    segments.push({
      kind: 'decision',
      title: decisionTitle,
      ...(facts.decisionTitle ? {} : { id: true }),
    });
  }
  return segments;
}

function buildReportChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const reportTitle = facts.reportTitle || facts.reportId || '';
  const segments: ChainSegment[] = [
    {
      kind: 'report',
      title: translate('report.list.title'),
      address: { route: 'reports' },
    },
  ];
  if (reportTitle) {
    segments.push({
      kind: 'report',
      title: reportTitle,
      ...(facts.reportTitle ? {} : { id: true }),
    });
  }
  return segments;
}

function buildOnboardingChain(facts: ChainFacts, translate: Translator): ChainSegment[] {
  const projectTitle =
    facts.onboardingProjectName ||
    facts.projectDisplayName ||
    translate('project.onboarding.title_new');
  return [
    {
      kind: 'project',
      title: translate('project.explorer.title'),
      address: { route: 'projects' },
    },
    {
      kind: 'project',
      title: projectTitle,
      ...(facts.onboardingProjectName || facts.projectDisplayName ? {} : { id: true }),
    },
  ];
}

function buildFallbackChain(
  route: AppRoute,
  facts: ChainFacts,
  translate: Translator,
): ChainSegment[] {
  return pathOf(route, facts.titleState ?? {}).map((crumb) => ({
    title: translate(crumb.key, crumb.args),
    ...(crumb.kind ? { kind: crumb.kind } : {}),
    ...(crumb.route ? { address: { route: crumb.route } } : {}),
  }));
}

/**
 * Gives the levels of a route, from the lens down (project, epic, plan, task), each with kind,
 * title and address (PLAN-144 D2).
 *
 * @param route the current route
 * @param facts the facts loaded by the app (process tree, epic resource, selections)
 * @param translate translation function (defaults to $t)
 * @returns the chain segments, the first to the last
 */
export function buildChain(
  route: AppRoute,
  facts: ChainFacts = {},
  translate: Translator = get(t),
): ChainSegment[] {
  switch (route) {
    case 'task':
      return buildTaskChain(facts, translate);
    case 'plan':
      return buildPlanChain(facts, translate);
    case 'epic':
      return buildEpicChain(facts, translate);
    case 'overview':
      return buildOverviewChain(facts, translate);
    case 'project':
      return buildProjectChain(facts, translate);
    case 'decision':
      return buildDecisionChain(facts, translate);
    case 'report':
      return buildReportChain(facts, translate);
    case 'project-onboarding':
      return buildOnboardingChain(facts, translate);
    case 'decomposition':
      if (facts.epicId || facts.epic || facts.epicTitle) {
        return buildDecompositionChain(facts, translate);
      }
      return buildFallbackChain(route, facts, translate);
    default:
      return buildFallbackChain(route, facts, translate);
  }
}

/**
 * Determines the parent segment from the chain that Up leads to.
 * Outside running work (the project page, cleanup, settings, reports) the slot is empty.
 *
 * @param chain the navigation chain
 * @param route the current route
 * @returns the parent segment with address, or null when absent
 */
export function upOf(chain: ChainSegment[], route?: AppRoute): ChainSegment | null {
  if (route && !isLensRoute(route)) {
    return null;
  }
  if (chain.length < 2) {
    return null;
  }
  const parent = chain.at(-2);
  if (!parent?.address) {
    return null;
  }
  return parent;
}

function isLensRoute(route: AppRoute): boolean {
  return route === 'task' || route === 'plan' || route === 'epic' || route === 'overview';
}
