import { describe, it, expect } from 'vitest';
import {
  isLaterRunAnsweredFor,
  isLaterRunOf,
  servesLaterRun,
  stepOfRunState,
} from './machineSteps';

describe('the later run of one aspect of the machine’s setup', () => {
  /** The first state of an aspect's family, under each name the aspect goes by. */
  const OWN_STATES = [
    ['language', 'language.choose'],
    ['harnesses', 'harness.consent'],
    ['harness', 'harness.consent'],
    ['models', 'catalogue.select'],
    ['catalogue', 'catalogue.select'],
  ] as const;

  it.each(OWN_STATES)(
    'takes a state of the family of %s on a machine that is set up as its later run (%s)',
    (aspect, stateId) => {
      expect(isLaterRunOf(true, stateId, aspect)).toBe(true);
      expect(isLaterRunAnsweredFor(true, stateId, aspect)).toBe(true);
    },
  );

  it.each(OWN_STATES)(
    'takes the same state of %s on a machine that is not set up as the first run (%s)',
    (aspect, stateId) => {
      expect(isLaterRunOf(false, stateId, aspect)).toBe(false);
      expect(isLaterRunOf(null, stateId, aspect)).toBe(false);
      expect(isLaterRunAnsweredFor(false, stateId, aspect)).toBe(false);
    },
  );

  it.each([
    ['language', 'harness.consent'],
    ['harnesses', 'catalogue.select'],
    ['harness', 'language.choose'],
    ['models', 'language.choose'],
    ['catalogue', 'harness.choose'],
  ] as const)('takes no state of another family as the later run of %s (%s)', (aspect, stateId) => {
    expect(isLaterRunOf(true, stateId, aspect)).toBe(false);
    expect(isLaterRunAnsweredFor(true, stateId, aspect)).toBe(false);
  });

  it('takes no state outside the steps as a later run, also on a machine that is set up', () => {
    for (const stateId of ['settings.choose', 'onboard.completed', 'auto.run', null, undefined]) {
      expect(isLaterRunOf(true, stateId, 'language')).toBe(false);
      expect(isLaterRunAnsweredFor(true, stateId, 'language')).toBe(false);
    }
  });

  it('lets any later run’s state answer for an aspect it does not know', () => {
    // Only the answer names the family of an aspect no list carries.
    expect(isLaterRunAnsweredFor(true, 'ecosystems.choose', 'ecosystems')).toBe(true);
    expect(isLaterRunAnsweredFor(true, 'language.choose', 'brand-new')).toBe(true);
    expect(isLaterRunAnsweredFor(true, 'settings.choose', 'brand-new')).toBe(false);
    expect(isLaterRunAnsweredFor(false, 'language.choose', 'brand-new')).toBe(false);
    // The aspect's own name is its family where no list names it.
    expect(isLaterRunOf(true, 'ecosystems.choose', 'ecosystems')).toBe(true);
    expect(isLaterRunOf(true, 'language.choose', 'ecosystems')).toBe(false);
  });
});

describe('the step the bar marks while the automatic run goes through the steps', () => {
  /** A line the run has decided: it carries its reason. */
  const decided = (aspect: string) => ({ aspect, value: 'a value', reason: 'default' });
  /** The line the run works on: what it found so far, and no reason yet. */
  const running = (aspect: string) => ({ aspect, value: 'GitHub via gh 2.71' });
  /** A line the run has not reached. */
  const open = (aspect: string) => ({ aspect });

  it.each([
    ['language', 1],
    ['ecosystems', 2],
    ['harness', 3],
    ['harnesses', 3],
    ['catalogue', 4],
    ['models', 4],
    ['roles', 5],
    ['store', 6],
    ['providers', 7],
    ['defaults', 8],
    ['plan-defaults', 8],
  ])('marks the step of the line of %s that is neither done nor open (%i)', (aspect, step) => {
    const results = [decided('language'), running(aspect), open('defaults')];

    expect(stepOfRunState({ state: 'auto.run', results })).toBe(step);
  });

  it('marks the first such line where the run serves several', () => {
    const results = [decided('language'), running('harness'), running('providers')];

    expect(stepOfRunState({ state: 'auto.run', results })).toBe(3);
  });

  it.each([
    ['serves no lines', { state: 'auto.scan' }],
    ['serves an empty list', { state: 'auto.run', results: [] }],
    ['serves something that is no list', { state: 'auto.run', results: 'providers' }],
    ['has decided every line', { state: 'auto.result', results: [decided('language')] }],
    ['has only lines it has not reached', { state: 'auto.run', results: [open('language')] }],
    ['works on an aspect that is no step', { state: 'auto.run', results: [running('kit')] }],
    ['serves a line that is no record', { state: 'auto.run', results: [null, 'providers'] }],
  ])('marks no step where the automatic run %s', (_case, state) => {
    expect(stepOfRunState(state)).toBe(0);
  });

  it.each([
    ['providers.verify', 7],
    ['onboard.summary', 9],
    ['onboard.mode', 0],
  ])('reads the step of %s from its id, whatever lines it carries', (state, step) => {
    expect(stepOfRunState({ state, results: [running('language')] })).toBe(step);
  });

  it('marks no step without a state', () => {
    expect(stepOfRunState(null)).toBe(0);
    expect(stepOfRunState(undefined)).toBe(0);
  });
});

describe('a state that says itself that it is a later run', () => {
  it.each([
    ['language.choose', 'language'],
    ['providers.select', 'providers'],
    ['defaults.review', 'defaults'],
  ])('reads it from the aspect %s serves', (state, aspect) => {
    expect(servesLaterRun({ state, aspect })).toBe(true);
  });

  it.each([
    ['a state of the first run, which serves no aspect', { state: 'language.choose' }],
    ['an empty aspect', { state: 'store.choose', aspect: ' ' }],
    ['an aspect that is no word', { state: 'store.choose', aspect: 7 }],
    ['a state of no step', { state: 'auto.result', aspect: 'language' }],
    ['a state of the settings', { state: 'settings.choose', aspect: 'language' }],
    ['no state', null],
  ])('does not read it from %s', (_case, state) => {
    expect(servesLaterRun(state)).toBe(false);
  });
});
