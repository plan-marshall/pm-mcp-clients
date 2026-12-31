import { describe, it, expect, beforeEach } from 'vitest';
import {
  ALL_NAV_ITEMS,
  BOTTOM_ITEMS,
  RAIL_COLLAPSED_KEY,
  RAIL_GROUPS,
  activeNavRoute,
  navGroupOf,
  pathOf,
  readRailCollapsed,
  writeRailCollapsed,
} from './nav';
import type { TitleState } from '../routes';

/**
 * The shell's navigation model: three groups, the destination a detail page keeps selected, the
 * trail of the top bar, and the collapsed rail this browser remembers.
 */
describe('the shell navigation model', () => {
  const state: TitleState = {
    selectedPlanId: 'fix-relay',
    selectedEpicId: 'relay-hardening',
    currentProcessTree: { plan_id: 'fix-relay', title: 'Fix relay' },
  };

  it('draws three groups, each destination once', () => {
    expect(RAIL_GROUPS.map((group) => group.id)).toEqual(['work', 'records', 'machine']);
    expect(RAIL_GROUPS.map((group) => group.labelKey)).toEqual([
      'web.frame.rail.groups.work',
      'web.frame.rail.groups.records',
      'web.frame.rail.groups.machine',
    ]);

    const ids = ALL_NAV_ITEMS.map((item) => item.id);
    expect(ids).toEqual([
      'needs',
      'running',
      'projects',
      'decisions',
      'reports',
      'system',
      'designer',
      'settings',
    ]);
    expect(new Set(ids).size).toBe(ids.length);
    expect(ALL_NAV_ITEMS.every((item) => item.icon.startsWith('nav.'))).toBe(true);
  });

  it('makes the list of what waits the first destination, with the attention total', () => {
    const first = RAIL_GROUPS[0]?.items[0];
    expect(first?.id).toBe('needs');
    expect(first?.route).toBe('inbox');
    expect(first?.labelKey).toBe('web.rail.needs');
    expect(first?.count).toBe('attention');
    expect(first?.testId).toBe('nav-inbox-btn');
  });

  it('keeps three phone destinations, and the reports in the More sheet', () => {
    expect(BOTTOM_ITEMS.map((item) => item.id)).toEqual(['needs', 'running', 'decisions']);
    expect(BOTTOM_ITEMS.some((item) => item.id === 'reports')).toBe(false);
  });

  it('keeps the destination of a detail page selected', () => {
    expect(activeNavRoute('plan')).toBe('overview');
    expect(activeNavRoute('epic')).toBe('overview');
    expect(activeNavRoute('task')).toBe('overview');
    expect(activeNavRoute('decomposition')).toBe('overview');
    expect(activeNavRoute('start')).toBe('overview');
    expect(activeNavRoute('inbox')).toBe('inbox');
    expect(activeNavRoute('project')).toBe('projects');
    expect(activeNavRoute('decision')).toBe('decisions');
    expect(activeNavRoute('report')).toBe('reports');
    expect(activeNavRoute('reports')).toBe('reports');
    expect(activeNavRoute('cleanup')).toBe('system');
    expect(activeNavRoute('project-onboarding')).toBe('projects');
    expect(activeNavRoute('settings')).toBe('settings');
    expect(activeNavRoute('system')).toBe('system');
    expect(activeNavRoute('designer')).toBe('designer');
  });

  it('places a route in its group, and a page outside the navigation in none', () => {
    expect(navGroupOf('plan')?.id).toBe('work');
    expect(navGroupOf('inbox')?.id).toBe('work');
    expect(navGroupOf('cleanup')?.id).toBe('machine');
    expect(navGroupOf('pair')).toBeUndefined();
    expect(navGroupOf('onboarding')).toBeUndefined();
    expect(navGroupOf('nowhere')).toBeUndefined();
  });

  // WR2-292: the entries of Work and Records are lenses, and a trail inside one starts with it.
  it('starts the trail of a lens with the lens and its kind, never with its group', () => {
    expect(pathOf('overview', state)).toEqual([{ key: 'overview.running.title', kind: 'plan' }]);
    expect(pathOf('projects', state)).toEqual([{ key: 'project.explorer.title', kind: 'project' }]);
    expect(pathOf('decisions', state)).toEqual([{ key: 'decisions.list.title', kind: 'decision' }]);
    expect(pathOf('reports', state)).toEqual([{ key: 'report.list.title', kind: 'report' }]);

    // What waits holds objects of every kind, so it names none.
    expect(pathOf('inbox', { attentionTotal: 4 })).toEqual([
      { key: 'web.inbox.title', args: { count: '4' } },
    ]);
    // The top bar hands the store's own state, which carries no attention total: the trail names
    // the page, and the count is the tab title's and the rail's.
    expect(pathOf('inbox', {})).toEqual([{ key: 'overview.needs.title' }]);
  });

  it('leads a page inside a lens back to the lens', () => {
    const lens = { key: 'overview.running.title', kind: 'plan', route: 'overview' };
    expect(pathOf('plan', state)).toEqual([
      lens,
      { key: 'plan.view.title', args: { plan: 'Fix relay' } },
    ]);
    // Until the plan's own read lands the trail names the page, never the id it was opened by.
    expect(pathOf('plan', { selectedPlanId: 'fix-relay' })).toEqual([
      lens,
      { key: 'plan.view.title.loading' },
    ]);
  });

  it('draws the trail of a page of the machine from its group and its title', () => {
    expect(pathOf('settings', state)[0]).toEqual({ key: 'web.frame.rail.groups.machine' });
    expect(pathOf('cleanup', state)).toEqual([
      { key: 'web.frame.rail.groups.machine' },
      { key: 'system.view.title', route: 'system' },
      { key: 'system.cleanup.title' },
    ]);

    expect(pathOf('pair', state)).toEqual([{ key: 'web.pair.page.title' }]);
    // The page says there is no such page; the trail says what the address is.
    expect(pathOf('nowhere', state)).toEqual([{ key: 'web.nowhere.page.trail' }]);
  });
});

describe('the rail this browser remembers', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('starts expanded and keeps the collapsed state across a reload', () => {
    expect(readRailCollapsed()).toBe(false);

    writeRailCollapsed(true);
    expect(readRailCollapsed()).toBe(true);
    expect(localStorage.getItem(RAIL_COLLAPSED_KEY)).toBe('true');

    writeRailCollapsed(false);
    expect(readRailCollapsed()).toBe(false);
  });
});

describe('the trail of a later run from the settings (WR2-207)', () => {
  it('names the settings, which it leads back to, and the aspect', () => {
    expect(
      pathOf('onboarding', { isOnboarded: true, onboarding: { state: 'store.reconfigure' } }),
    ).toEqual([
      { key: 'web.settings.page.title', route: 'settings' },
      { key: 'onboard.step.credentials' },
    ]);
  });

  it('keeps the setup’s own title where the state belongs to no step: no later run (review F12)', () => {
    expect(
      pathOf('onboarding', { isOnboarded: true, onboarding: { state: 'running_work.active' } }),
    ).toEqual([{ key: 'onboard.entry.title' }]);
  });

  it('names the settings and the aspect a Change did not open (second reading G3)', () => {
    expect(
      pathOf('onboarding', {
        isOnboarded: true,
        onboarding: { state: 'showroom.active' },
        onboardingUnopened: 'store',
      }),
    ).toEqual([
      { key: 'web.settings.page.title', route: 'settings' },
      { key: 'onboard.step.credentials' },
    ]);
  });

  it('names the settings alone where the aspect that did not open is none of the steps (G3)', () => {
    expect(
      pathOf('onboarding', {
        isOnboarded: true,
        onboarding: { state: 'showroom.active' },
        onboardingUnopened: 'weather',
      }),
    ).toEqual([{ key: 'web.settings.page.title' }]);
  });

  it('names the settings alone for a state of their own frame (G3)', () => {
    expect(
      pathOf('onboarding', { isOnboarded: true, onboarding: { state: 'settings.withdraw' } }),
    ).toEqual([{ key: 'web.settings.page.title' }]);
  });

  it('keeps the first run’s own title', () => {
    expect(pathOf('onboarding', { onboarding: { state: 'store.choose' } })).toEqual([
      { key: 'onboard.entry.title' },
    ]);
  });
});
