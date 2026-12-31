import { describe, it, expect } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { HOLD_REASONS, stateSentenceOf, TIME_GROUPS, timeGroupSign } from './stateSentence';
import type { RowWait, StateSentence } from './stateSentence';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The sentence of a plan's state (shared/time.adoc, The State in One Sentence). `pm-api` derives the
 * same sentence in Java for the terminal client; this table of cases is the test data of both, so
 * the two derivations cannot drift apart.
 */
const CASES_FILE = path.resolve(
  __dirname,
  '../../../../pm-api/src/test/resources/time/state-sentence-cases.json',
);

interface SentenceCase extends StateSentence {
  name: string;
  phase_state: string | null;
  wait: RowWait | null;
  decision_known: boolean;
  unmeasured?: boolean;
}

const table = JSON.parse(fs.readFileSync(CASES_FILE, 'utf-8')) as {
  groups: string[];
  hold_reasons: string[];
  cases: SentenceCase[];
};
const cases = table.cases;

describe('the sentence of a plan state', () => {
  it('shares the hold reasons and the order of the groups with the table the Java client reads too', () => {
    expect([...HOLD_REASONS].sort()).toEqual([...table.hold_reasons].sort());
    expect([...TIME_GROUPS]).toEqual(table.groups);
  });

  it('has cases to hold both clients to', () => {
    expect(cases.length).toBeGreaterThanOrEqual(30);
  });

  it.each(cases)('$name', (entry) => {
    expect(stateSentenceOf(entry.phase_state, entry.wait, entry.decision_known, entry.unmeasured)).toEqual({
      key: entry.key,
      pausing: entry.pausing,
      also_paused: entry.also_paused,
      time_from: entry.time_from,
    });
  });

  it('has a text in both languages for every key the table names', () => {
    const en = loadMessages('en');
    const de = loadMessages('de');
    for (const key of new Set(cases.map((entry) => entry.key))) {
      expect(en[key], `en ${key}`).toBeTruthy();
      expect(de[key], `de ${key}`).toBeTruthy();
    }
  });
});

describe('the parts of the time', () => {
  it('stand in one order in every place: what the operator can change first', () => {
    expect(TIME_GROUPS).toEqual([
      'operator',
      'build',
      'models',
      'external',
      'other_work',
      'paused',
      'asleep',
      'runtime',
    ]);
  });

  it.each([
    ['operator', '!', '!'],
    ['build', '\u2261', '='],
    ['models', '\u25b6', '|'],
    ['external', '\u2197', '@'],
    ['other_work', '\u00bb', '&'],
    ['paused', '\u2016', '||'],
    ['asleep', 'z', 'z'],
    ['runtime', '\u00b7', '-'],
    ['unmeasured', '?', '?'],
  ])('%s has the sign %s, and %s where UTF-8 is missing', (part, sign, plain) => {
    expect(timeGroupSign(part)).toBe(sign);
    expect(timeGroupSign(part, true)).toBe(plain);
  });

  it('has no sign for a part it does not know', () => {
    expect(timeGroupSign('telepathy')).toBe('');
  });
});
