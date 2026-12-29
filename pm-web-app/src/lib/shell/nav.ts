/**
 * The destinations of the app shell and the trail the top bar draws.
 *
 * One model feeds the rail, the phone's bottom bar and the path in the top bar, so a destination
 * is named once and its label, its icon and the group it belongs to cannot drift apart.
 */

import type { Kind } from '../components/KindMark.svelte';
import { isLaterRunState, stepNameKeyOf, stepNameKeyOfAspect } from '../machineSteps';
import { ROUTE_TITLES, type AppRoute, type TitleState } from '../routes';

/** The three groups of the rail, in the order the design draws them. */
export type NavGroupId = 'work' | 'records' | 'machine';

/** The counts a destination can carry. */
export type NavCountId = 'decisions' | 'reports' | 'attention';

/** The catalogue text that names each count for a screen reader. */
export const COUNT_LABEL_KEYS: Readonly<Record<NavCountId, string>> = {
  attention: 'overview.needs.count',
  decisions: 'decisions.list.open',
  reports: 'report.list.unread',
};

/** One destination of the shell. */
export interface ShellNavItem {
  /** The stable id, used for the counted badges and the phone's selection. */
  id: string;
  /** The route it opens. */
  route: AppRoute;
  /** The catalogue key of its visible label. */
  labelKey: string;
  /** The delivered UI icon name. */
  icon: string;
  /** The id an end-to-end test finds it by. */
  testId: string;
  /** The count it carries, when it carries one. */
  count?: NavCountId;
  /** The kind of the objects a lens lists, its mark in the trail; a lens of every kind has none. */
  kind?: Kind;
}

/** One group of destinations, with the heading that names it. */
export interface ShellNavGroup {
  id: NavGroupId;
  labelKey: string;
  items: ShellNavItem[];
}

/**
 * The rail: three groups, each destination once.
 *
 * The attention inbox (`/`) is the first destination: it is the app's start page, and it carries
 * the list's total while anything waits (needs-and-find.adoc, The Route and the Rail). It stays
 * visible when nothing waits, without a count, so no control disappears under the operator.
 */
export const RAIL_GROUPS: readonly ShellNavGroup[] = [
  {
    id: 'work',
    labelKey: 'web.frame.rail.groups.work',
    items: [
      {
        id: 'needs',
        route: 'inbox',
        labelKey: 'web.rail.needs',
        icon: 'nav.inbox',
        testId: 'nav-inbox-btn',
        count: 'attention',
      },
      {
        id: 'running',
        route: 'overview',
        labelKey: 'overview.running.title',
        icon: 'nav.running',
        testId: 'nav-overview-btn',
        kind: 'plan',
      },
      {
        id: 'projects',
        route: 'projects',
        labelKey: 'project.explorer.title',
        icon: 'nav.projects',
        testId: 'nav-projects-btn',
        kind: 'project',
      },
      {
        id: 'decisions',
        route: 'decisions',
        labelKey: 'web.frame.nav.decisions',
        icon: 'nav.decisions',
        testId: 'nav-decisions-btn',
        count: 'decisions',
        kind: 'decision',
      },
    ],
  },
  {
    id: 'records',
    labelKey: 'web.frame.rail.groups.records',
    items: [
      {
        id: 'reports',
        route: 'reports',
        labelKey: 'web.frame.nav.reports',
        icon: 'nav.reports',
        testId: 'nav-reports-btn',
        count: 'reports',
        kind: 'report',
      },
    ],
  },
  {
    id: 'machine',
    labelKey: 'web.frame.rail.groups.machine',
    items: [
      {
        id: 'system',
        route: 'system',
        labelKey: 'system.view.title',
        icon: 'nav.system',
        testId: 'nav-system-btn',
      },
      {
        id: 'designer',
        route: 'designer',
        labelKey: 'web.frame.nav.designer',
        icon: 'nav.designer',
        testId: 'nav-designer-btn',
      },
      {
        id: 'settings',
        route: 'settings',
        labelKey: 'web.frame.settings',
        icon: 'nav.settings',
        testId: 'nav-settings-btn',
      },
    ],
  },
];

/** Every destination, flattened in rail order. */
export const ALL_NAV_ITEMS: readonly ShellNavItem[] = RAIL_GROUPS.flatMap((group) => group.items);

/**
 * The destinations the phone's bottom bar keeps; the rest live in its "More" sheet.
 *
 * The phone shows What waits · Running work · Decisions, and More; the reports move into the
 * sheet, so More carries their unread count (navigation.adoc, The Phone).
 */
const BOTTOM_IDS: ReadonlySet<string> = new Set(['needs', 'running', 'decisions']);

/** The destinations the phone's bar carries, before "More" is counted. */
export const BOTTOM_ITEMS: readonly ShellNavItem[] = ALL_NAV_ITEMS.filter((item) =>
  BOTTOM_IDS.has(item.id),
);

/**
 * The route a destination is selected for.
 *
 * A detail page keeps the destination it belongs to highlighted: a plan or an epic is work, the
 * cleanup is part of the system, and the settings are the settings view.
 *
 * @param route the route the store shows
 * @returns the route of the destination that stays selected
 */
export function activeNavRoute(route: AppRoute): AppRoute {
  switch (route) {
    case 'plan':
    case 'epic':
    case 'task':
    case 'decomposition':
    case 'start':
      return 'overview';
    case 'project':
      return 'projects';
    case 'decision':
      return 'decisions';
    case 'report':
      return 'reports';
    case 'cleanup':
      return 'system';
    case 'project-onboarding':
      return 'projects';
    default:
      return route;
  }
}

/**
 * The group a route belongs to.
 *
 * @param route the route the store shows
 * @returns its group, or `undefined` for a page outside the navigation (pairing, onboarding)
 */
export function navGroupOf(route: AppRoute): ShellNavGroup | undefined {
  const active = activeNavRoute(route);
  return RAIL_GROUPS.find((group) => group.items.some((item) => item.route === active));
}

/** One segment of the top bar's trail. */
export interface PathCrumb {
  /** The catalogue key of the segment. */
  key: string;
  /** The names the text carries. */
  args?: Record<string, string>;
  /** The kind of the objects the segment stands for. */
  kind?: Kind;
  /** The route the segment leads back to; the page itself has none. */
  route?: AppRoute;
}

/**
 * @param route a route with a title of its own
 * @param state the store's names, for a title that carries one
 * @returns the segment that names it
 */
function titleCrumb(route: AppRoute, state: TitleState): PathCrumb {
  const { key, args } = ROUTE_TITLES[route](state);
  return args ? { key, args } : { key };
}

/**
 * @param state the store's names
 * @returns the catalogue key of the aspect the onboarding's page is about: the one a `Change` asked
 *   for and that did not open, else the one whose later run the state is of; `null` for neither
 */
function laterRunAspectOf(state: TitleState): string | null {
  if (state.onboardingUnopened) return stepNameKeyOfAspect(state.onboardingUnopened);
  const stateId = state.onboarding?.state;
  return isLaterRunState(state.isOnboarded, stateId) ? stepNameKeyOf(stateId) : null;
}

/**
 * The trail of a later run from the machine settings: the settings, which it leads back to, and
 * the aspect that runs again or that did not open (`machine-settings.adoc`, The Aspects).
 *
 * @param state the store's names
 * @returns the segments, or `null` where the page names no aspect: the title of its route stands
 *   alone then
 */
function laterRunPath(state: TitleState): PathCrumb[] | null {
  const aspect = laterRunAspectOf(state);
  if (aspect === null) return null;
  return [{ ...titleCrumb('onboarding', state), route: 'settings' }, { key: aspect }];
}

/**
 * The trail of a route: where it stands, the way back to its parent, and the page itself.
 *
 * The entries of _Work_ and _Records_ are lenses, so a trail there starts with the lens and never
 * with the group (`navigation.adoc`, Lenses and the Rail). A page of the machine starts with its
 * group. A page outside the navigation carries its own title alone, so the top bar always names
 * where the person stands.
 *
 * @param route the route the store shows
 * @param state the store's names, for a title that carries one
 * @returns the segments, the first to the last
 */
export function pathOf(route: AppRoute, state: TitleState): PathCrumb[] {
  // The page says that it does not exist; the trail says what the address is.
  if (route === 'nowhere') {
    return [{ key: 'web.nowhere.page.trail' }];
  }
  const laterRun = route === 'onboarding' ? laterRunPath(state) : null;
  if (laterRun) {
    return laterRun;
  }
  const group = navGroupOf(route);
  if (!group) {
    return [titleCrumb(route, state)];
  }
  if (group.id === 'machine') {
    const page: PathCrumb[] =
      route === 'cleanup'
        ? [{ key: 'system.view.title', route: 'system' }, { key: 'system.cleanup.title' }]
        : [titleCrumb(route, state)];
    return [{ key: group.labelKey }, ...page];
  }
  const lensRoute = activeNavRoute(route);
  const kind = group.items.find((item) => item.route === lensRoute)?.kind;
  const lens = { ...titleCrumb(lensRoute, state), ...(kind ? { kind } : {}) };
  return route === lensRoute ? [lens] : [{ ...lens, route: lensRoute }, titleCrumb(route, state)];
}

/** The storage key of the rail's collapsed state, kept per browser. */
export const RAIL_COLLAPSED_KEY = 'pm_rail_collapsed';

/**
 * @returns whether this browser left the rail collapsed; `false` when nothing was stored or the
 * browser refuses storage access
 */
export function readRailCollapsed(): boolean {
  if (typeof window === 'undefined') {
    return false;
  }
  try {
    return window.localStorage.getItem(RAIL_COLLAPSED_KEY) === 'true';
  } catch {
    // A browser that denies storage still gets a working shell: the rail starts expanded.
    return false;
  }
}

/**
 * Keeps the rail's collapsed state for the next visit.
 *
 * @param collapsed whether the rail is collapsed
 */
export function writeRailCollapsed(collapsed: boolean): void {
  if (typeof window === 'undefined') {
    return;
  }
  try {
    window.localStorage.setItem(RAIL_COLLAPSED_KEY, String(collapsed));
  } catch {
    // Storage refused the write. The rail still follows the toggle for this visit.
  }
}
