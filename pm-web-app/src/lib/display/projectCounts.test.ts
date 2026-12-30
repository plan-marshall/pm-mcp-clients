import fs from 'node:fs';
import path from 'node:path';
import { describe, it, expect } from 'vitest';
import {
  epicPlans,
  planBelongsToEpic,
  projectCountsText,
  runningPlanCount,
  runningWorkText,
} from './projectCounts';
import { loadPropertiesFile } from '../../test/catalogue-fixture';
import type { Translate } from './index';
import type { ActiveEpicSummary, ActivePlanSummary, ProjectSummary } from '../api/client';

/** @returns the key with its parameters, so a test can read which sentence was chosen */
const translate: Translate = (key, params) =>
  params ? `${key} ${JSON.stringify(params)}` : key;

/** @returns a project summary with the given counts, none of them set unless asked */
function project(counts: Partial<ProjectSummary>): ProjectSummary {
  return counts as ProjectSummary;
}

describe('projectCountsText', () => {
  it('names work of both kinds with both figures', () => {
    const text = projectCountsText(
      project({ active_plans_count: 2, active_epics_count: 3 }),
      translate,
    );

    expect(text).toBe('overview.project.counts {"plans":2,"epics":3}');
  });

  it('names plans alone when no epic runs', () => {
    const text = projectCountsText(project({ active_plans_count: 2, active_epics_count: 0 }), translate);

    expect(text).toBe('overview.project.plans_only {"plans":2}');
  });

  it('names epics alone when no plan runs', () => {
    const text = projectCountsText(project({ active_plans_count: 0, active_epics_count: 3 }), translate);

    expect(text).toBe('overview.project.epics_only {"epics":3}');
  });

  it('names the setup of a project that needs the operator and runs nothing', () => {
    const text = projectCountsText(
      project({ setup_needs_operator: true, active_plans_count: 0, active_epics_count: 4 }),
      translate,
    );

    expect(text).toBe('overview.project.setup');
  });

  it('names the plans of a project that needs the operator while its plans run', () => {
    const text = projectCountsText(
      project({ setup_needs_operator: true, active_plans_count: 1, active_epics_count: 0 }),
      translate,
    );

    expect(text).toBe('overview.project.plans_only {"plans":1}');
  });

  it('says nothing for a project that runs nothing and needs nothing', () => {
    expect(projectCountsText(project({}), translate)).toBe('');
  });

  it('reads a missing count as none rather than as a blank figure', () => {
    const text = projectCountsText(
      project({ active_plans_count: undefined, active_epics_count: 2 }),
      translate,
    );

    expect(text).toBe('overview.project.epics_only {"epics":2}');
  });
});

describe('runningPlanCount', () => {
  /** @returns a plan row in the given state */
  function plan(phaseState: string): ActivePlanSummary {
    return {
      plan_id: `pln-${phaseState}`,
      title: `A ${phaseState} plan`,
      current_phase: 'execute',
      phase_state: phaseState,
    };
  }

  /**
   * Reads every plan/epic status the app knows from the two authoritative sources — the message
   * catalogue (`overview.en.properties`) and the shared overview design (`plan-overview.adoc`) —
   * so no state list is duplicated by hand in the test.
   */
  function knownStateVocabulary(): Set<string> {
    const repoRoot = path.resolve(__dirname, '../../../..');
    const overviewProps = loadPropertiesFile(
      path.join(repoRoot, 'pm-api/src/main/resources/messages/overview.en.properties'),
    );
    const states = new Set<string>();

    // 1. All keys `overview.epic.counts.*` in overview.en.properties
    for (const key of Object.keys(overviewProps)) {
      if (key.startsWith('overview.epic.counts.')) {
        states.add(key.slice('overview.epic.counts.'.length));
      }
    }

    // 2. All select cases in `overview.epic.status` (excluding `other`)
    const statusTemplate = overviewProps['overview.epic.status'] ?? '';
    const selectStart = statusTemplate.indexOf('select,');
    if (selectStart >= 0) {
      const selectBody = statusTemplate.slice(selectStart + 'select,'.length);
      for (const match of selectBody.matchAll(/\b([a-z_]+)\s*\{/g)) {
        if (match[1] !== 'other') {
          states.add(match[1]);
        }
      }
    }

    // 3. Closed list of plan states and non-active states in doc/design/shared/plan-overview.adoc
    const designLines = fs
      .readFileSync(path.join(repoRoot, 'doc/design/shared/plan-overview.adoc'), 'utf-8')
      .split('\n');
    const closedListLine =
      designLines.find((line) =>
        line.includes('the current phase and the state in it, from one closed list:'),
      ) ?? '';
    const withoutParentheticals = closedListLine.replaceAll(/\([^)]*\)/g, '');
    for (const match of withoutParentheticals.matchAll(/`([^`]+)`/g)) {
      states.add(match[1].replaceAll(' ', '_'));
    }
    const epicHeadLine = designLines.find((line) => line.startsWith('|its plans:')) ?? '';
    if (epicHeadLine.includes('staged')) {
      states.add('staged');
    }
    const endedLabelLine = designLines.find((line) => line.includes('labelled `ended`')) ?? '';
    if (endedLabelLine.includes('`ended`')) {
      states.add('ended');
    }

    return states;
  }

  it('counts only running across every state in overview.en.properties, plan-overview.adoc, and an unknown state', () => {
    const vocabulary = knownStateVocabulary();
    expect(vocabulary.size).toBeGreaterThanOrEqual(13);
    expect(vocabulary.has('running')).toBe(true);
    expect(vocabulary.has('waiting_for_you')).toBe(true);
    expect(vocabulary.has('handed_back')).toBe(true);
    expect(vocabulary.has('returned')).toBe(true);
    expect(vocabulary.has('staged')).toBe(true);
    expect(vocabulary.has('ended')).toBe(true);

    const unknownState = 'unrecognized_phase_state';
    expect(vocabulary.has(unknownState)).toBe(false);

    for (const state of [...vocabulary, unknownState]) {
      expect(runningPlanCount([plan(state)]), `phase_state=${state}`).toBe(
        state === 'running' ? 1 : 0,
      );
    }

    const allPlans = [...vocabulary, unknownState].map(plan);
    expect(runningPlanCount(allPlans)).toBe(1);
  });

  it('counts the fully-onboarded shape — one running and one paused plan — as one', () => {
    expect(runningPlanCount([plan('running'), plan('paused')])).toBe(1);
  });

  it('reads no plans and no rows as none, never as an error', () => {
    expect(runningPlanCount([])).toBe(0);
    expect(runningPlanCount(null)).toBe(0);
    expect(runningPlanCount(undefined)).toBe(0);
  });
});

describe('epicPlans and planBelongsToEpic', () => {
  function plan(planId: string, phaseState: string, extra: Partial<ActivePlanSummary> = {}): ActivePlanSummary {
    return {
      plan_id: planId,
      title: planId,
      current_phase: 'execute',
      phase_state: phaseState,
      ...extra,
    };
  }

  function epic(epicId: string, title: string, plans: ActivePlanSummary[] = []): ActiveEpicSummary {
    return {
      epic_id: epicId,
      title,
      running_plans_count: 0,
      staged_plans_count: 0,
      plans,
    };
  }

  it('collects top-level rows matched by epic_id or unique title when nested epic.plans is empty', () => {
    const ep = epic('epc-1', 'Client work', []);
    const byId = plan('p1', 'running', { epic_id: 'epc-1' });
    const byTitle = plan('p2', 'pausing', { epic_title: 'Client work' });
    const other = plan('p3', 'running', { epic_id: 'epc-other' });

    const collected = epicPlans(ep, [byId, byTitle, other], [ep]);

    expect(collected.map((p) => p.plan_id)).toEqual(['p1', 'p2']);
    expect(runningPlanCount(collected)).toBe(1);
  });

  it('unites nested epic.plans and top-level plans by plan_id, keeping the top-level row when both exist', () => {
    const nestedOnly = plan('p-nested', 'running');
    const nestedDup = plan('p-shared', 'running', { tasks_done: undefined });
    const topDup = plan('p-shared', 'running', { epic_id: 'epc-1', tasks_done: 3 });
    const ep = epic('epc-1', 'Client work', [nestedOnly, nestedDup]);

    const collected = epicPlans(ep, [topDup], [ep]);

    expect(collected.map((p) => p.plan_id)).toEqual(['p-shared', 'p-nested']);
    expect(collected.find((p) => p.plan_id === 'p-shared')?.tasks_done).toBe(3);
  });

  it('preserves top-level served order when nested rows carry another order', () => {
    const topA = plan('p-a', 'running', { epic_id: 'epc-1' });
    const topB = plan('p-b', 'pausing', { epic_id: 'epc-1' });
    const nestedB = plan('p-b', 'running');
    const nestedC = plan('p-c', 'running');
    const ep = epic('epc-1', 'Client work', [nestedB, nestedC]);

    const collected = epicPlans(ep, [topA, topB], [ep]);

    expect(collected.map((p) => p.plan_id)).toEqual(['p-a', 'p-b', 'p-c']);
    expect(runningPlanCount(collected)).toBe(2);
  });

  it('does not match title-only plans when two epics share the title', () => {
    const first = epic('epc-1', 'Shared');
    const second = epic('epc-2', 'Shared');
    const titleOnly = plan('p1', 'running', { epic_title: 'Shared' });

    expect(planBelongsToEpic(titleOnly, first, [first, second])).toBe(false);
    expect(epicPlans(first, [titleOnly], [first, second])).toEqual([]);
  });
});

describe('runningWorkText (WR2-147)', () => {
  it('counts plans and epics apart when both run', () => {
    expect(runningWorkText(3, 1, translate)).toBe('project.explorer.counts {"plans":3,"epics":1}');
  });

  it('names the plans alone when no epic runs, and the epics alone when no plan runs', () => {
    expect(runningWorkText(2, 0, translate)).toBe('project.explorer.plans_count {"count":2}');
    expect(runningWorkText(0, 1, translate)).toBe('project.explorer.epics_count {"count":1}');
  });

  it.each([
    [0, 0],
    [undefined, null],
  ])('says nothing when none runs (%j plans, %j epics)', (plans, epics) => {
    expect(runningWorkText(plans, epics, translate)).toBe('');
  });
});
