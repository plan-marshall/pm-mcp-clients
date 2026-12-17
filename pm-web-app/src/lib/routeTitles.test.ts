import { describe, expect, it } from 'vitest';
import { ROUTE_TITLES, type AppRoute, type TitleState } from './routes';
import { formatString } from './i18n';
import { loadMessages } from '../test/catalogue-fixture';

/**
 * A tab title is a finished sentence: every route renders one, with and without the name it
 * carries, and no `{placeholder}` ever reaches the tab.
 */

const ROUTES = Object.keys(ROUTE_TITLES) as AppRoute[];

/** A store with no selection: the route knows no name yet. */
const NOTHING_SELECTED: TitleState = {};

/** A store that names a plan, an epic, a project and a project onboarding. */
const SELECTED: TitleState = {
  selectedPlanId: 'drop-legacy-api',
  selectedEpicId: 'relay-hardening',
  startProjectId: 'pm-mcp-clients',
  selectedOnboardingId: 'pm-mcp-clients',
  onboardingProjectName: 'pm-mcp-clients',
};

/** The same store while an epic's start is open. */
const EPIC_START: TitleState = { ...SELECTED, startKind: 'epic' };

/** The same store once the selected plan and epic have loaded their titles. */
const TITLED: TitleState = {
  ...SELECTED,
  currentProcessTree: { plan_id: 'drop-legacy-api', title: 'Drop the legacy API' },
  currentEpicTitle: { epicId: 'relay-hardening', title: 'Relay hardening' },
};

/** A store whose loaded titles belong to a plan and an epic that are no longer selected. */
const TITLED_ELSEWHERE: TitleState = {
  ...SELECTED,
  currentProcessTree: { plan_id: 'another-plan', title: 'Another plan' },
  currentEpicTitle: { epicId: 'another-epic', title: 'Another epic' },
};

for (const locale of ['en', 'de'] as const) {
  const catalogue = loadMessages(locale);

  describe(`the tab titles in ${locale}`, () => {
    it.each(ROUTES)('renders %s before its argument is known', (route) => {
      const { key, args } = ROUTE_TITLES[route](NOTHING_SELECTED);
      const title = formatString(catalogue[key] ?? '', args);

      expect(title, `route ${route} names no catalogue text`).not.toBe('');
      expect(title).not.toContain('{');
    });

    it.each(ROUTES)('renders %s with its argument', (route) => {
      const { key, args } = ROUTE_TITLES[route](SELECTED);
      const title = formatString(catalogue[key] ?? '', args);

      expect(title, `route ${route} names no catalogue text`).not.toBe('');
      expect(title).not.toContain('{');
    });

    it.each(ROUTES)('renders %s with an epic start open', (route) => {
      const { key, args } = ROUTE_TITLES[route](EPIC_START);
      const title = formatString(catalogue[key] ?? '', args);

      expect(title, `route ${route} names no catalogue text`).not.toBe('');
      expect(title).not.toContain('{');
    });
  });
}

describe('the names a route title carries', () => {
  it('names the plan of the plan and task routes, and the epic of the epic and decomposition routes, by their titles', () => {
    expect(ROUTE_TITLES.plan(TITLED)).toEqual({
      key: 'plan.view.title',
      args: { plan: 'Drop the legacy API' },
    });
    expect(ROUTE_TITLES.task(TITLED)).toEqual({
      key: 'plan.view.title',
      args: { plan: 'Drop the legacy API' },
    });
    expect(ROUTE_TITLES.epic(TITLED)).toEqual({
      key: 'epic.view.title',
      args: { epic: 'Relay hardening' },
    });
    expect(ROUTE_TITLES.decomposition(TITLED)).toEqual({
      key: 'epic.view.title',
      args: { epic: 'Relay hardening' },
    });
  });

  it('keeps the loading text while the loaded title belongs to another object', () => {
    expect(ROUTE_TITLES.plan(TITLED_ELSEWHERE)).toEqual({ key: 'plan.view.title.loading' });
    expect(ROUTE_TITLES.task(TITLED_ELSEWHERE)).toEqual({ key: 'plan.view.title.loading' });
    expect(ROUTE_TITLES.epic(TITLED_ELSEWHERE)).toEqual({ key: 'epic.view.title.loading' });
    expect(ROUTE_TITLES.decomposition(TITLED_ELSEWHERE)).toEqual({
      key: 'epic.view.title.loading',
    });
  });

  it('names the project a start begins in and the one being set up', () => {
    expect(ROUTE_TITLES.start(SELECTED)).toEqual({
      key: 'start.plan.title',
      args: { project: 'pm-mcp-clients' },
    });
    expect(ROUTE_TITLES.entry(SELECTED)).toEqual({
      key: 'start.plan.title',
      args: { project: 'pm-mcp-clients' },
    });
    expect(ROUTE_TITLES['project-onboarding'](SELECTED)).toEqual({
      key: 'project.onboarding.title',
      args: { project: 'pm-mcp-clients' },
    });
  });

  it('says whether the start is a plan or an epic', () => {
    expect(ROUTE_TITLES.start(EPIC_START)).toEqual({
      key: 'start.epic.title',
      args: { project: 'pm-mcp-clients' },
    });
    expect(ROUTE_TITLES.entry(EPIC_START)).toEqual({
      key: 'start.epic.title',
      args: { project: 'pm-mcp-clients' },
    });
    expect(ROUTE_TITLES.start({ startKind: 'epic' })).toEqual({
      key: 'start.epic.title.loading',
    });
  });

  it('names the object routes this plan adds', () => {
    // The project page, a task, one decision and one report: the tab names the object, and a
    // route that carries a name falls back to its loading text until the name is known.
    expect(ROUTE_TITLES.project(SELECTED)).toEqual({ key: 'project.explorer.title' });
    expect(ROUTE_TITLES.task(TITLED)).toEqual({
      key: 'plan.view.title',
      args: { plan: 'Drop the legacy API' },
    });
    expect(ROUTE_TITLES.task(NOTHING_SELECTED)).toEqual({ key: 'plan.view.title.loading' });
    expect(ROUTE_TITLES.decision(SELECTED)).toEqual({ key: 'decisions.list.title' });
    expect(ROUTE_TITLES.report(SELECTED)).toEqual({ key: 'report.list.title' });
  });

  it('falls back to the unparameterized key while the name is unknown', () => {
    expect(ROUTE_TITLES.plan(NOTHING_SELECTED)).toEqual({ key: 'plan.view.title.loading' });
    expect(ROUTE_TITLES.epic(NOTHING_SELECTED)).toEqual({ key: 'epic.view.title.loading' });
    expect(ROUTE_TITLES.start(NOTHING_SELECTED)).toEqual({ key: 'start.plan.title.loading' });
    expect(ROUTE_TITLES['project-onboarding'](NOTHING_SELECTED)).toEqual({
      key: 'project.onboarding.title_new',
    });
  });
});
