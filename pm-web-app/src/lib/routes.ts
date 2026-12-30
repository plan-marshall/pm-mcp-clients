/**
 * The routes of the app, and the one address model the store, the router and the views share.
 *
 * Every view has a canonical path: the pairing and entry pages (`/pair`, `/entry`), the
 * onboarding (`/onboarding`), the settings (`/settings`), the projects and one project page
 * (`/projects`, `/projects/{id}`), a
 * project's onboarding (`/projects/onboarding`, and `/projects/onboarding/{id}` for one run), the overview (`/overview`), the start page and the
 * list of what waits (`/`), a plan and an epic by
 * their id (`/plans/{id}`, `/epics/{id}`), a task of a plan (`/plans/{id}/tasks/{task}`), the
 * decisions and one decision (`/decisions`, `/decisions/{id}`), the reports and one report
 * (`/reports`, `/reports/{id}`), the decomposition (`/decomposition`, or
 * `/epics/{id}/decomposition` for an epic already cut), the system and its cleanup (`/system`,
 * `/system/cleanup`), the designer (`/designer`), and the start (`/start`, `/projects/{id}/start`,
 * `/entries/{id}`).
 *
 * The query carries what is not an object: the lens's scope and modes (`project`, `mode`, `group`,
 * `follow`), a tab, an object opened in place (`open`), a node of the plan's phase tree, a file of
 * the plan's changes, the chat and its turn, and the lens of the start point. `parseAddress` reads
 * it, `formatAddress` writes it canonically, and a key or value the scheme does not know is
 * dropped, so one address has exactly one spelling.
 *
 * The pairing code lands on `/pair`; the address bar follows the store on every other route, so
 * a reload, a bookmark, and the browser's back all open the same view.
 *
 * The module also carries the tab title of every route: the catalogue key it reads and the name
 * the route gives it, so a title is never formatted without the name it needs.
 */

import { isLaterRunState } from './machineSteps';

export type AppRoute =
  | 'pair'
  | 'entry'
  | 'onboarding'
  | 'project-onboarding'
  | 'settings'
  | 'projects'
  | 'project'
  | 'overview'
  | 'inbox'
  | 'plan'
  | 'task'
  | 'epic'
  | 'decomposition'
  | 'decisions'
  | 'decision'
  | 'reports'
  | 'report'
  | 'system'
  | 'cleanup'
  | 'designer'
  | 'start'
  | 'revoked'
  | 'listener-off'
  | 'nowhere';

/** The levels the designer route may open a unit at (`compiled` is the wire's `default`). */
export const DESIGNER_LEVELS = ['project', 'machine', 'compiled'] as const;

/** Every level the designer route accepts, derived from the tuple the parser checks against. */
export type DesignerLevel = (typeof DESIGNER_LEVELS)[number];

/**
 * The wire level a route level names: `compiled` is the compiled `default` level of a unit.
 *
 * @param level the route's level
 * @returns the level name the workflow wire uses
 */
export function wireLevelOfDesignerLevel(level: DesignerLevel): string {
  return level === 'compiled' ? 'default' : level;
}

/**
 * The route level that names a wire level.
 *
 * @param level a unit's wire level
 * @returns the route's level: `compiled` for `default`, else the same name
 */
export function designerLevelOfWireLevel(level: string): DesignerLevel {
  if (level === 'default') return 'compiled';
  if (level === 'machine') return 'machine';
  return 'project';
}

/** The identifiers a parameterized path carries. */
export interface RouteParams {
  projectId?: string;
  entryId?: string;
  planId?: string;
  epicId?: string;
  taskId?: string;
  /** One report, by its id. */
  reportId?: string;
  /** The decision the decisions route shows. */
  decisionId?: string;
  /** One project onboarding run, by its onboarding id or checkout path. */
  onboardingId?: string;
  /** The unit the designer route opens, carried in `?unit=`. */
  unit?: string;
  /** The level the designer route opens the unit at, carried in `?level=`. */
  level?: DesignerLevel;
  /**
   * The kind of work a start addressed by its project opens. No address carries it: a push names
   * it, and a push that names none starts a plan.
   */
  startKind?: 'plan' | 'epic';
}

/** The project and the entry a start path names. */
export type StartPath = Pick<RouteParams, 'projectId' | 'entryId'>;

/** A path resolved to its route and the identifiers it names. */
export interface PathMatch extends RouteParams {
  route: AppRoute;
}

/** The tabs of a plan's object column; the first is the default. */
export type PlanTab = 'process' | 'intent' | 'changes';

/** The tabs of an epic's object column; the first is the default. */
export type EpicTab = 'plans' | 'intent' | 'landings' | 'reviews' | 'events';

/** The tabs of a project's object column; the first is the default and is never written. */
export const PROJECT_TABS = ['work', 'setup'] as const;

/** One tab of a project, derived from the list so the two can never drift. */
export type ProjectTab = (typeof PROJECT_TABS)[number];

/**
 * The tabs of the one settings view (`/settings?tab=…`); the first is the default. Unlike a
 * plan's or an epic's tab, every settings tab is written, so the page has one spelling.
 */
export const SETTINGS_TABS = [
  'setup',
  'access',
  'credentials',
  'consents',
  'retention',
  'browser',
] as const;

/** One tab of the settings view, derived from the list so the two can never drift. */
export type SettingsTab = (typeof SETTINGS_TABS)[number];

/** The tab of an object column, whichever object it belongs to. */
export type ObjectTab = PlanTab | EpicTab | SettingsTab | ProjectTab;

/** Every tab of a plan, first the default that an address omits. */
export const PLAN_TABS: ReadonlyArray<PlanTab> = ['process', 'intent', 'changes'];

/** Every tab of an epic, first the default that an address omits. */
export const EPIC_TABS: ReadonlyArray<EpicTab> = ['plans', 'intent', 'landings', 'reviews', 'events'];

/** The mode of a lens's list: running work is the default and is never written. */
export type LensMode = 'ended';

/** The grouping of a lens's list: by plan is the default and is never written. */
export type Grouping = 'epic';

/** The lens of the start point, which an address names so it wins over the remembered place. */
export type LensAddress = 'waits';

/** The kinds of object an address can open in place beside its caller. */
export type OpenKind = 'plan' | 'epic' | 'decision' | 'completion-report';

/** The objects an address can open in place, with the id it names. */
export const OPEN_KINDS: ReadonlyArray<OpenKind> = [
  'plan',
  'epic',
  'decision',
  'completion-report',
];

/** An object opened in place beside its caller: `open={kind}:{id}`. */
export interface InPlaceObject {
  kind: OpenKind;
  id: string;
}

/** One address of the scheme: its route, the ids in its path, and the query it carries. */
export interface Address extends RouteParams {
  /** The route the path names, or `null` for the start point at `/`. */
  route: AppRoute | null;
  /** The selected project of the lens, `?project={id}`. */
  project?: string;
  /** `?mode=ended`; running work is the default and is never written. */
  mode?: LensMode;
  /** `?group=epic`; by plan is the default and is never written. */
  group?: Grouping;
  /** `?follow=on`; the lens follows the running task. */
  follow?: boolean;
  /** `?tab={id}`, a tab of the object column. */
  tab?: ObjectTab;
  /** `?open={kind}:{id}`, an object opened in place. */
  open?: InPlaceObject;
  /** `?node={path}`, the ids from the plan down to a node of its phase tree, joined by `/`. */
  node?: string;
  /** `?file={path}`, a file of the plan's changes, written only with the Changes tab. */
  file?: string;
  /** `?chat=open`, the chat as a side column. */
  chat?: boolean;
  /** `?turn={id}`, the turn of that chat, written only with it open. */
  turn?: string;
  /** `?lens=waits`, the start point's own lens. */
  lens?: LensAddress;
  /** The plan an old `/reports?plan=` address named: read once, never written again. */
  legacyReportPlanId?: string;
}

/** The store fields a tab title reads: the names the routes carry. */
export interface TitleState {
  /** The plan the plan and task routes show. */
  selectedPlanId?: string | null;
  /** The epic the epic and decomposition routes show. */
  selectedEpicId?: string | null;
  /** The project a start begins in. */
  startProjectId?: string | null;
  /** Whether the open start is a plan's or an epic's. */
  startKind?: 'plan' | 'epic' | null;
  /** The project whose onboarding the project-onboarding route shows. */
  selectedOnboardingId?: string | null;
  /** The number of items waiting for the operator: the inbox's title count. */
  attentionTotal?: number | null;
  /**
   * The plan on screen once its read has landed: the tab names it by its title, never by its id
   * (`texts-and-languages.adoc`, Titles and Ids).
   */
  currentProcessTree?: { plan_id: string; title?: string | null } | null;
  /** The epic on screen once its read has landed, keyed by the epic's id. */
  currentEpicTitle?: { epicId: string; title?: string | null } | null;
  /** The project name of an onboarding run, so its tab title names the project, never the run's id. */
  onboardingProjectName?: string | null;
  /** Whether the machine is set up: the onboarding's page then shows a later run of one aspect. */
  isOnboarded?: boolean | null;
  /** The state of the machine's setup, whose id says which aspect a later run is of. */
  onboarding?: { state?: string | null } | null;
  /** The aspect a `Change` of the settings asked for and that did not open, or `null`. */
  onboardingUnopened?: string | null;
}

/** The catalogue key of a route's tab title, and the names its text carries. */
export interface RouteTitle {
  key: string;
  args?: Record<string, string>;
}

/** The tab title of a route whose text names nothing. */
function plainTitle(key: string): RouteTitle {
  return { key };
}

/**
 * The tab title of a route that names one thing, and its unparameterized form while that name is
 * not known yet.
 *
 * @param key the catalogue key of the text that carries the name
 * @param loadingKey the catalogue key of the text used before the name is known
 * @param name the parameter the text reads
 * @param value the name the route carries, if it carries one
 * @returns the key and its arguments
 */
function namedTitle(
  key: string,
  loadingKey: string,
  name: string,
  value: string | null | undefined,
): RouteTitle {
  return value ? { key, args: { [name]: value } } : plainTitle(loadingKey);
}

/**
 * The tab title of the start routes, which name the project a start begins in.
 *
 * A start is a plan's or an epic's, and the title says which: the start view itself uses the same
 * two keys, so the tab and the page heading never disagree.
 *
 * @param state the store's names
 * @returns the key and its arguments
 */
function startTitle(state: TitleState): RouteTitle {
  const epic = state.startKind === 'epic';
  return namedTitle(
    epic ? 'start.epic.title' : 'start.plan.title',
    epic ? 'start.epic.title.loading' : 'start.plan.title.loading',
    'project',
    state.startProjectId,
  );
}

/**
 * The tab title of the plan routes, which name the plan on screen.
 *
 * A title that still belongs to the plan the view left never names the plan now on screen: until
 * the selected plan's own read lands, the route keeps its loading text — never the id.
 *
 * @param state the store's names
 * @returns the key and its arguments
 */
function planTitle(state: TitleState): RouteTitle {
  const tree = state.currentProcessTree;
  const title = tree && tree.plan_id === state.selectedPlanId ? tree.title : null;
  return namedTitle('plan.view.title', 'plan.view.title.loading', 'plan', title);
}

/**
 * The tab title of the epic and decomposition routes, which name the epic on screen.
 *
 * The title is keyed by its epic, so a title of the epic the view left is dropped and the route
 * keeps its loading text.
 *
 * @param state the store's names
 * @returns the key and its arguments
 */
function epicTitle(state: TitleState): RouteTitle {
  const held = state.currentEpicTitle;
  const title = held && held.epicId === state.selectedEpicId ? held.title : null;
  return namedTitle('epic.view.title', 'epic.view.title.loading', 'epic', title);
}

/**
 * The tab title of the attention inbox.
 *
 * It carries the total while there is one (`4 items wait`), as the reports' and the system's
 * routes carry their own counts; a list without a count names itself (`What waits`).
 *
 * @param state the store's names
 * @returns the key and its arguments
 */
function inboxTitle(state: TitleState): RouteTitle {
  const count = state.attentionTotal ?? 0;
  return count > 0
    ? { key: 'web.inbox.title', args: { count: String(count) } }
    : plainTitle('overview.needs.title');
}

/**
 * Whether the onboarding's page shows what the machine settings opened: a `Change` that did not
 * open, a later run of one aspect, or — on a machine that is set up — a state of the settings' own
 * frame.
 *
 * @param state the store's names
 * @returns whether the page is headed with the settings' word
 */
export function isOfTheSettings(state: TitleState): boolean {
  const stateId = state.onboarding?.state;
  if (state.onboardingUnopened) return true;
  if (isLaterRunState(state.isOnboarded, stateId)) return true;
  return state.isOnboarded === true && (stateId ?? '').startsWith('settings.');
}

/**
 * The tab title of every route: its catalogue key, and the names a route carries.
 *
 * A parameterized key is never formatted without its argument, so no `{placeholder}` reaches the
 * tab: until the name is known the route uses the plain `…title.loading` text instead.
 */
export const ROUTE_TITLES: Record<AppRoute, (state: TitleState) => RouteTitle> = {
  pair: () => plainTitle('web.pair.page.title'),
  // `/entry` is the entry a browser without a pairing reaches: the pairing page stands there.
  entry: () => plainTitle('web.pair.page.title'),
  // A later run of one aspect is opened from the settings and heads itself with their word, and so
  // do a `Change` that did not open and a state of the settings' own frame; a state of another
  // frame shown to a machine that is set up keeps the setup's own title.
  onboarding: (state) =>
    plainTitle(isOfTheSettings(state) ? 'web.settings.page.title' : 'onboard.entry.title'),
  'project-onboarding': (state) =>
    namedTitle(
      'project.onboarding.title',
      'project.onboarding.title_new',
      'project',
      state.onboardingProjectName,
    ),
  settings: () => plainTitle('web.settings.page.title'),
  projects: () => plainTitle('project.explorer.title'),
  // The project page is the Projects lens's object column, so it carries the lens's own name.
  project: () => plainTitle('project.explorer.title'),
  overview: () => plainTitle('overview.running.title'),
  inbox: inboxTitle,
  // A plan, a task, an epic and its decomposition name the object on screen by its title; the id
  // names it only in the address (`texts-and-languages.adoc`, Titles and Ids).
  plan: planTitle,
  // A task is a level of its plan, so its tab names the plan it belongs to.
  task: planTitle,
  epic: epicTitle,
  decomposition: epicTitle,
  decisions: () => plainTitle('decisions.list.title'),
  decision: () => plainTitle('decisions.list.title'),
  reports: () => plainTitle('report.list.title'),
  report: () => plainTitle('report.list.title'),
  system: () => plainTitle('system.view.title'),
  cleanup: () => plainTitle('system.view.title'),
  designer: () => plainTitle('designer.view.title'),
  start: startTitle,
  revoked: () => plainTitle('web.revoked.page.title'),
  'listener-off': () => plainTitle('web.entry.lan_off.title'),
  // An address that is none of the app's: the page has a title and no path, so the bar keeps it.
  nowhere: () => plainTitle('web.nowhere.page.title'),
};

/** Path of every route that has a fixed path of its own. */
const FIXED_ROUTE_PATHS: Partial<Record<AppRoute, string>> = {
  pair: '/pair',
  entry: '/entry',
  onboarding: '/onboarding',
  'project-onboarding': '/projects/onboarding',
  settings: '/settings',
  projects: '/projects',
  overview: '/overview',
  // The start page is the list of what waits (needs-and-find.adoc, The Start Page Is What Waits).
  inbox: '/',
  // The decomposition has a path of its own, so an epic called `decompose` is an id.
  decomposition: '/decomposition',
  decisions: '/decisions',
  reports: '/reports',
  system: '/system',
  cleanup: '/system/cleanup',
  designer: '/designer',
};

/**
 * The fixed paths, longest first, so `/system/cleanup` is resolved before `/system`.
 */
const FIXED_PATHS: ReadonlyArray<{ path: string; route: AppRoute }> = (
  Object.entries(FIXED_ROUTE_PATHS) as Array<[AppRoute, string]>
)
  .map(([route, path]) => ({ path, route }))
  .sort((left, right) => right.path.length - left.path.length);

/**
 * The paths that carry identifiers, matched after the fixed paths.
 *
 * Each pattern's capture groups fill `names`, in order. A workflow's path stands beside the ids or
 * below its object's id (`/projects/{id}/start`), never as a name beside them.
 */
const PARAMETERIZED_PATHS: ReadonlyArray<{
  pattern: RegExp;
  route: AppRoute;
  names: ReadonlyArray<keyof RouteParams>;
}> = [
  // A decomposition that is already cut names its epic; `/decomposition` names none and is a
  // fixed path above, so this one never swallows it.
  {
    pattern: /^\/epics\/([^/]+)\/decomposition$/,
    route: 'decomposition',
    names: ['epicId'],
  },
  // A task is a level of its plan and takes the path.
  { pattern: /^\/plans\/([^/]+)\/tasks\/([^/]+)$/, route: 'task', names: ['planId', 'taskId'] },
  { pattern: /^\/epics\/([^/]+)$/, route: 'epic', names: ['epicId'] },
  { pattern: /^\/plans\/([^/]+)$/, route: 'plan', names: ['planId'] },
  { pattern: /^\/projects\/onboarding\/([^/]+)$/, route: 'project-onboarding', names: ['onboardingId'] },
  { pattern: /^\/projects\/([^/]+)\/start$/, route: 'start', names: ['projectId'] },
  { pattern: /^\/projects\/([^/]+)$/, route: 'project', names: ['projectId'] },
  { pattern: /^\/entries\/([^/]+)$/, route: 'start', names: ['entryId'] },
  { pattern: /^\/decisions\/([^/]+)$/, route: 'decision', names: ['decisionId'] },
  { pattern: /^\/reports\/([^/]+)$/, route: 'report', names: ['reportId'] },
];

/**
 * Trims the trailing slashes of a path, keeping the root.
 *
 * @param pathname the browser path
 * @returns the path without trailing slashes
 */
function normalise(pathname: string): string {
  let end = pathname.length;
  while (end > 1 && pathname.codePointAt(end - 1) === 47 /* '/' */) {
    end--;
  }
  return pathname.slice(0, end);
}

/**
 * Decodes one path segment, returning `null` for a malformed escape.
 *
 * @param segment the encoded segment
 * @returns the decoded segment, or `null` when it cannot be decoded
 */
function decodeSegment(segment: string): string | null {
  try {
    return decodeURIComponent(segment);
  } catch {
    return null;
  }
}

/**
 * Resolves a path to its route and the identifiers it names.
 *
 * @param pathname the browser path, e.g. `/settings/machine`
 * @returns the match, or `null` when the path names none of the app's routes
 */
export function matchPath(pathname = '/'): PathMatch | null {
  const trimmed = normalise(pathname || '/');

  for (const entry of FIXED_PATHS) {
    if (entry.path === trimmed) {
      return { route: entry.route };
    }
  }

  if (trimmed === '/start') {
    return { route: 'start' };
  }

  for (const entry of PARAMETERIZED_PATHS) {
    const match = entry.pattern.exec(trimmed);
    if (!match) continue;
    const found: PathMatch = { route: entry.route };
    for (const [index, name] of entry.names.entries()) {
      const raw = match[index + 1];
      if (!raw) return null;
      const value = decodeSegment(raw);
      if (!value) return null;
      Object.assign(found, { [name]: value });
    }
    return found;
  }

  return null;
}

/**
 * Resolves the route a path names.
 *
 * @param pathname the browser path, e.g. `/settings/machine`
 * @returns the route, or `null` when the path names none of the app's routes
 */
export function routeForPath(pathname = '/'): AppRoute | null {
  return matchPath(pathname)?.route ?? null;
}

/**
 * The path of a route, for the address bar.
 *
 * A route that needs an identifier it was not given has no path: the caller keeps the address
 * bar as it is rather than writing `/`.
 *
 * @param route the route
 * @param params the identifiers the route needs, e.g. a plan's id
 * @returns its path, or `null` when the route has no path without a selection
 */
export function pathForRoute(route: AppRoute, params: RouteParams = {}): string | null {
  switch (route) {
    case 'start':
      return startPathOf(params);
    case 'plan':
      return withId(params.planId, (id) => `/plans/${id}`, null);
    case 'task':
      return params.planId && params.taskId
        ? `/plans/${encodeURIComponent(params.planId)}/tasks/${encodeURIComponent(params.taskId)}`
        : null;
    case 'epic':
      return withId(params.epicId, (id) => `/epics/${id}`, null);
    case 'decomposition':
      return withId(params.epicId, (id) => `/epics/${id}/decomposition`, '/decomposition');
    case 'project':
      return withId(params.projectId, (id) => `/projects/${id}`, null);
    case 'decision':
      return withId(params.decisionId, (id) => `/decisions/${id}`, null);
    case 'report':
      return withId(params.reportId, (id) => `/reports/${id}`, null);
    case 'designer': {
      // The selected project, unit and level travel in the query, so a reload and a bookmark keep
      // them. The order is the one canonical spelling.
      const query: string[] = [];
      if (params.projectId) query.push(`project=${encodeURIComponent(params.projectId)}`);
      if (params.unit) query.push(`unit=${encodeURIComponent(params.unit)}`);
      if (params.level) query.push(`level=${params.level}`);
      return query.length > 0 ? `/designer?${query.join('&')}` : '/designer';
    }
    case 'project-onboarding':
      return withId(params.onboardingId, (id) => `/projects/onboarding/${id}`, fixedPath(route));
    default:
      return fixedPath(route);
  }
}

/**
 * @param params the start's project and entry
 * @returns the start path: an entry's, a project's, or the bare start
 */
function startPathOf(params: RouteParams): string {
  if (params.entryId) {
    return `/entries/${encodeURIComponent(params.entryId)}`;
  }
  if (params.projectId) {
    return `/projects/${encodeURIComponent(params.projectId)}/start`;
  }
  return '/start';
}

/**
 * @param id the identifier the path needs, if the route was given one
 * @param write writes the path from the encoded identifier
 * @param fallback the path without an identifier
 * @returns the written path, or the fallback when there is no identifier
 */
function withId(
  id: string | undefined,
  write: (encoded: string) => string,
  fallback: string | null,
): string | null {
  return id ? write(encodeURIComponent(id)) : fallback;
}

/**
 * @param route the route
 * @returns the route's fixed path, or `null` when it has none
 */
function fixedPath(route: AppRoute): string | null {
  return FIXED_ROUTE_PATHS[route] ?? null;
}

/**
 * Splits an address into its path and its query.
 *
 * @param url a path with an optional query, e.g. `/plans/fix-relay?tab=changes`
 * @returns the path and the query
 */
function splitAddress(url: string): { path: string; query: URLSearchParams } {
  const question = url.indexOf('?');
  const rawPath = question < 0 ? url : url.slice(0, question);
  const rawQuery = question < 0 ? '' : url.slice(question + 1);
  return { path: rawPath || '/', query: new URLSearchParams(rawQuery) };
}

/** A query value that names something, or `undefined` for an absent or empty one. */
function valueOf(query: URLSearchParams, key: string): string | undefined {
  return query.get(key) || undefined;
}

/**
 * The tab an address names, when the route's object has that tab.
 *
 * @param route the route of the address
 * @param raw the `tab` value
 * @returns the tab, or `undefined` when the route has no such tab
 */
function tabOf(route: AppRoute | null, raw: string | undefined): ObjectTab | undefined {
  if (!raw) return undefined;
  if (route === 'plan' && (PLAN_TABS as ReadonlyArray<string>).includes(raw)) {
    return raw as PlanTab;
  }
  if (route === 'epic' && (EPIC_TABS as ReadonlyArray<string>).includes(raw)) {
    return raw as EpicTab;
  }
  if (route === 'project' && (PROJECT_TABS as ReadonlyArray<string>).includes(raw)) {
    return raw as ProjectTab;
  }
  if (route === 'settings' && (SETTINGS_TABS as ReadonlyArray<string>).includes(raw)) {
    return raw as SettingsTab;
  }
  return undefined;
}

/**
 * The object an `open` value names, when it names one of the scheme's kinds.
 *
 * @param raw the `open` value, `{kind}:{id}`
 * @returns the object, or `undefined` for a value the scheme does not know
 */
function openOf(raw: string | undefined): InPlaceObject | undefined {
  if (!raw) return undefined;
  const colon = raw.indexOf(':');
  if (colon <= 0 || colon === raw.length - 1) return undefined;
  const kind = raw.slice(0, colon);
  const id = raw.slice(colon + 1);
  if (!(OPEN_KINDS as ReadonlyArray<string>).includes(kind) || !id) return undefined;
  return { kind: kind as OpenKind, id };
}

/**
 * Reads an address of the scheme.
 *
 * The path names the object; the query carries the lens's scope and modes, a tab, an object opened
 * in place, a node, a file and the chat. A key or value the scheme does not know is dropped rather
 * than kept, so a parsed address is already canonical.
 *
 * @param url a path with an optional query, e.g. `/plans/fix-relay?tab=changes`
 * @returns the address, or `null` when the path names none of the app's routes
 */
export function parseAddress(url: string): Address | null {
  const split = splitAddress(url);
  const match = matchPath(split.path);

  if (!match) {
    return null;
  }

  const address: Address = { ...match };
  applyQuery(address, split.query);
  return address;
}

/** Reads the query keys that belong to the tab of the object column. */
function applyTabKeys(address: Address, query: URLSearchParams, tab: ObjectTab | undefined): void {
  // A node is part of the plan, whatever tab the address shows: a load records it without leaving
  // that tab, so the return to Process has it (`plan-view-interaction.adoc#addresses`).
  if (address.route === 'plan') {
    const node = valueOf(query, 'node');
    if (node) address.node = node;
  }
  if (address.route === 'plan' && tab === 'changes') {
    const file = valueOf(query, 'file');
    if (file) address.file = file;
  }
}

/** Reads the chat and its turn, which travels only with the chat open. */
function applyChat(address: Address, query: URLSearchParams): void {
  if (query.get('chat') !== 'open') return;
  address.chat = true;
  const turn = valueOf(query, 'turn');
  if (turn) address.turn = turn;
}

/** Reads the designer's unit and level from the query, leaving them unset on other routes. */
function applyDesignerKeys(address: Address, query: URLSearchParams): void {
  if (address.route !== 'designer') return;
  const unit = valueOf(query, 'unit');
  if (unit) address.unit = unit;
  const level = valueOf(query, 'level');
  if (level && (DESIGNER_LEVELS as ReadonlyArray<string>).includes(level)) {
    address.level = level as DesignerLevel;
  }
}

/** Reads every query key the scheme knows onto the address, dropping the rest. */
function applyQuery(address: Address, query: URLSearchParams): void {
  const project = valueOf(query, 'project');
  if (project) address.project = project;
  applyDesignerKeys(address, query);
  if (query.get('mode') === 'ended') address.mode = 'ended';
  if (query.get('group') === 'epic') address.group = 'epic';
  if (query.get('follow') === 'on') address.follow = true;

  const tab = tabOf(address.route, valueOf(query, 'tab'));
  if (tab) address.tab = tab;

  const open = openOf(valueOf(query, 'open'));
  if (open) address.open = open;

  // A key belongs to the tab it is written with: `node` to Process, `file` to Changes. The default
  // tab is Process, so a node needs no tab of its own.
  applyTabKeys(address, query, tab);
  applyChat(address, query);

  // The start page's own lens: `/?lens=waits` is a full address, so the remembered place never
  // fills it (navigation.adoc#url).
  if (address.route === 'inbox' && query.get('lens') === 'waits') {
    address.lens = 'waits';
  }

  // The old `/reports?plan=` address: its plan is read once so the view can open that report's
  // detail, and it is never written again.
  if (address.route === 'reports') {
    const legacy = valueOf(query, 'plan');
    if (legacy) address.legacyReportPlanId = legacy;
  }
}

/** Encodes one query value, keeping the `/` and `:` the scheme's own examples write. */
function encodeValue(value: string): string {
  return encodeURIComponent(value).replaceAll('%2F', '/').replaceAll('%3A', ':');
}

/** The tab a route writes when it is the default and is therefore never written. */
function omittedTabOf(route: AppRoute | null): ObjectTab | undefined {
  if (route === 'plan') return 'process';
  if (route === 'epic') return 'plans';
  if (route === 'project') return 'work';
  // Every settings tab is written, so the settings view has one spelling per tab.
  return undefined;
}

/**
 * Writes an address canonically.
 *
 * The path names the object and the query follows one fixed order, so one address has exactly one
 * spelling. A key whose tab is not shown is dropped (`node` outside Process, `file` outside
 * Changes), as is a turn without an open chat and an id the route cannot write.
 *
 * @param address the address to write
 * @returns its path, or `null` when the route has no path without the id it needs
 */
export function formatAddress(address: Address): string | null {
  const path =
    address.route === null
      ? '/'
      : pathForRoute(address.route, {
          projectId:
            address.route === 'designer'
              ? (address.projectId ?? address.project)
              : address.projectId,
          entryId: address.entryId,
          planId: address.planId,
          epicId: address.epicId,
          taskId: address.taskId,
          reportId: address.reportId,
          onboardingId: address.onboardingId,
          // A list route's decision travels in the path of its own route, never in the old query.
          decisionId: address.route === 'decision' ? address.decisionId : undefined,
          unit: address.route === 'designer' ? address.unit : undefined,
          level: address.route === 'designer' ? address.level : undefined,
        });
  if (!path) return null;
  const parts = queryParts(address);
  const joiner = path.includes('?') ? '&' : '?';
  return parts.length > 0 ? `${path}${joiner}${parts.join('&')}` : path;
}

/** The query of an address, in the scheme's one fixed order. */
function queryParts(address: Address): string[] {
  const parts: string[] = [];
  const add = (key: string, value: string | undefined): void => {
    if (value) parts.push(`${key}=${encodeValue(value)}`);
  };

  // The designer's project, unit and level are written by its own path builder; the overview lens
  // keeps its scope in the query like the other lens routes.
  const lens = address.route === 'overview';
  const lensRoute =
    address.route === 'overview' ||
    address.route === 'plan' ||
    address.route === 'epic' ||
    address.route === 'task';
  add('project', lens ? address.project : undefined);
  // The lens's modes travel with the lens's own addresses, never with a record's.
  add('mode', lensRoute ? address.mode : undefined);
  add('group', lensRoute ? address.group : undefined);
  if (lensRoute && address.follow) add('follow', 'on');

  const tab = tabOf(address.route, address.tab);
  const defaultTab = omittedTabOf(address.route);
  if (tab && tab !== defaultTab) add('tab', tab);

  if (address.open) add('open', `${address.open.kind}:${address.open.id}`);

  // `node` belongs to Process and `file` to Changes; each is written only with its tab.
  if (address.route === 'plan' && tab !== 'intent' && tab !== 'changes') add('node', address.node);
  if (address.route === 'plan' && tab === 'changes') add('file', address.file);

  if (address.chat) {
    add('chat', 'open');
    add('turn', address.turn);
  }

  add('lens', address.lens);
  return parts;
}

/**
 * Reads an address and writes it back canonically.
 *
 * @param url a path with an optional query
 * @returns the canonical address, or `null` when the path names none of the app's routes
 */
export function canonicalAddress(url: string): string | null {
  const address = parseAddress(url);
  return address ? formatAddress(address) : null;
}

/**
 * The address that replaces an old address of a moved view, when this address is one.
 *
 * Pre-1.0 there is no other compatibility: the caller replaces the address bar once, when the
 * address is opened. `/projects/onboard` is not replaced: it is the page of a project whose id is
 * `onboard`, and the onboarding runs live at `/projects/onboarding`.
 *
 * @param url a path with an optional query
 * @returns the replacement address, or `null` when the address is not one of the old ones
 */
export function replaceLegacyAddress(url: string): string | null {
  const split = splitAddress(url);
  const path = normalise(split.path);

  if (path === '/epics/decompose') {
    return '/decomposition';
  }
  // The old settings pages are one view with a tab per part: the machine settings' content is the
  // setup tab, and a browser's own settings became the "This browser" tab.
  if (path === '/settings/machine') {
    return '/settings?tab=setup';
  }
  if (path === '/settings/browser') {
    return '/settings?tab=browser';
  }
  if (path === '/decisions') {
    const decision = valueOf(split.query, 'decision');
    return decision ? `/decisions/${encodeURIComponent(decision)}` : null;
  }
  if (path === '/reports') {
    // The report's id is not in the old address; the list is its replacement and the view opens
    // the detail of the plan the query named.
    return valueOf(split.query, 'plan') ? '/reports' : null;
  }
  if (path === '/projects') {
    const project = valueOf(split.query, 'project');
    return project ? `/projects/${encodeURIComponent(project)}` : null;
  }
  return null;
}
