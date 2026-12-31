import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { DECISION_VIEW_EVENTS, handlesDecisionViewEvent } from './decisionEvents';
import { PLAN_VIEW_EVENTS, handlesPlanViewEvent } from './planEvents';
import { REPORTS_VIEW_EVENTS, handlesReportsViewEvent } from './reportsEvents';

const EVENT_NAME_SOURCE = path.resolve(
  __dirname,
  '../../../../pm-api/src/main/java/de/planmarshall/api/event/EventName.java',
);

function catalogueNames(): Set<string> {
  const source = fs.readFileSync(EVENT_NAME_SOURCE, 'utf-8');
  const names = new Set<string>();
  for (const match of source.matchAll(/^\s*[A-Z][A-Z0-9_]*\("([^"]+)"[,)]/gm)) {
    names.add(match[1]);
  }
  return names;
}

describe('view event sets against the closed EventName catalogue', () => {
  it('names only catalogued events in DecisionView, PlanView, and ReportsView', () => {
    const catalogue = catalogueNames();
    expect(catalogue.size).toBeGreaterThan(20);

    for (const [view, events] of [
      ['DecisionView', DECISION_VIEW_EVENTS],
      ['PlanView', PLAN_VIEW_EVENTS],
      ['ReportsView', REPORTS_VIEW_EVENTS],
    ] as const) {
      expect(events.length, `${view} event set must not be empty`).toBeGreaterThan(0);
      for (const event of events) {
        expect(catalogue, `${view} names ${event}, which EventName does not hold`).toContain(event);
      }
    }
  });

  it('pins the expected events and answers each predicate accurately', () => {
    expect([...DECISION_VIEW_EVENTS].sort()).toEqual([
      'decision.answered',
      'decision.changed',
      'decision.closed',
      'decision.opened',
    ]);
    expect(handlesDecisionViewEvent('decision.opened')).toBe(true);
    expect(handlesDecisionViewEvent('report.sent')).toBe(false);

    expect([...PLAN_VIEW_EVENTS].sort()).toEqual([
      'decision.answered',
      'decision.changed',
      'decision.closed',
      'decision.opened',
      'plan.change_captured',
      'plan.revision_queued',
    ]);
    expect(handlesPlanViewEvent('plan.change_captured')).toBe(true);
    expect(handlesPlanViewEvent('report.sent')).toBe(false);

    expect([...REPORTS_VIEW_EVENTS].sort()).toEqual([
      'report.read',
      'report.sent',
      'report.unread',
    ]);
    expect(handlesReportsViewEvent('report.sent')).toBe(true);
    expect(handlesReportsViewEvent('decision.opened')).toBe(false);
  });
});
