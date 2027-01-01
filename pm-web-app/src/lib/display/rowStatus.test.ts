import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import {
  PLAN_OUTCOME_VALUES,
  isEndedRowStatus,
  rowStatusKey,
} from './rowStatus';

const OUTCOME_SOURCE = path.resolve(
  __dirname,
  '../../../../pm-api/src/main/java/de/planmarshall/api/control/PlanOutcome.java',
);

/** @returns the wire values of the closed PlanOutcome enum */
function outcomeWireValues(): string[] {
  const source = fs.readFileSync(OUTCOME_SOURCE, 'utf-8');
  const values: string[] = [];
  for (const match of source.matchAll(/^\s*[A-Z][A-Z0-9_]*\("([^"]+)"\)/gm)) {
    values.push(match[1]);
  }
  return values;
}

describe('the plan row status helper', () => {
  it('keeps the outcome values equal to PlanOutcome', () => {
    expect([...PLAN_OUTCOME_VALUES]).toEqual(outcomeWireValues());
  });

  it('normalizes the queue wording and treats every outcome and alias as ended', () => {
    expect(rowStatusKey('waiting for you')).toBe('waiting');
    expect(rowStatusKey('handed back')).toBe('handed_back');
    expect(rowStatusKey('merged')).toBe('shipped');
    expect(rowStatusKey('completed')).toBe('shipped');
    for (const status of [...PLAN_OUTCOME_VALUES, 'shipped', 'done', 'ended']) {
      expect(isEndedRowStatus(status), status).toBe(true);
    }
    expect(isEndedRowStatus('running')).toBe(false);
    expect(isEndedRowStatus('staged')).toBe(false);
  });
});
