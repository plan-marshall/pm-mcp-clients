import { describe, it, expect } from 'vitest';
import type { MachineSettingsAspectSummary, MachineSettingsRecord } from '../api/client';
import { aspectValue, consentAskedIn, consentTitle, type Catalogue } from './settingsAspects';

/**
 * The value of an aspect when the runtime serves no figures for it, or only some (review R16): the
 * page then shows the sentence the runtime reported, and never an empty value or a word such as
 * "undefined".
 */

/** A catalogue that answers every key with the key and what it was given. */
const catalogue: Catalogue = {
  t: (key, params) => (params ? `${key} ${JSON.stringify(params)}` : key),
  has: () => true,
};

/**
 * @param members the members of the record under test
 * @returns a record of the machine's settings
 */
function recordWith(members: Partial<MachineSettingsRecord> = {}): MachineSettingsRecord {
  return {
    revision: 1,
    language_interface: 'en',
    language_model: 'same',
    documents_mode: 'ask',
    aspects: [],
    consents: [],
    credentials: [],
    ...members,
  } as MachineSettingsRecord;
}

/**
 * @param aspect the aspect's wire name
 * @param values the figures served beside its sentence
 * @param summary the sentence the runtime reported
 * @returns the aspect
 */
function aspectWith(
  aspect: string,
  values: MachineSettingsAspectSummary['values'],
  summary = 'the runtime’s sentence',
): MachineSettingsAspectSummary {
  return { aspect, step: 1, summary, current: '', values };
}

describe('the value of an aspect whose figures are missing or partial (review R16)', () => {
  it.each([
    ['harnesses', { harnesses: [] }],
    ['providers', { providers: [] }],
    ['models', { model_count: 4 }],
    ['models', { harness_count: 1 }],
    ['roles', {}],
    ['credentials', {}],
    ['ecosystems', undefined],
  ])('shows the runtime’s sentence for %s served with %j', (aspect, values) => {
    expect(aspectValue(aspectWith(aspect, values), recordWith(), catalogue)).toBe(
      'the runtime’s sentence',
    );
  });

  it.each([
    ['no interface language', { language_interface: undefined }],
    ['no model language', { language_model: undefined }],
    ['neither language', { language_interface: undefined, language_model: undefined }],
  ])('shows the runtime’s sentence for the languages of a record with %s', (_, members) => {
    const value = aspectValue(
      aspectWith('language', undefined),
      recordWith(members as Partial<MachineSettingsRecord>),
      catalogue,
    );

    expect(value).toBe('the runtime’s sentence');
    expect(value).not.toContain('undefined');
  });

  it('shows the runtime’s sentence for the plans of a record without their defaults', () => {
    const none: Catalogue = { ...catalogue, has: (key) => key !== 'unit.' };

    expect(aspectValue(aspectWith('plans', undefined), recordWith(), none)).toBe(
      'the runtime’s sentence',
    );
  });

  it.each([
    ['harnesses', { harnesses: [{ version: '2.1' }, { name: 'OpenCode' }] }],
    ['harnesses', { harnesses: [{ name: 'Claude Code', version: '2.1' }, {}] }],
    ['providers', { providers: [{ provider: 'github', variant: 'gh', available: true }] }],
    ['providers', { providers: [{ provider: 'sonar', available: false }] }],
  ])(
    'shows the runtime’s sentence for %s with an entry that has no name: %j (second reading T11)',
    (aspect, values) => {
      const value = aspectValue(
        aspectWith(aspect, values as MachineSettingsAspectSummary['values']),
        recordWith(),
        catalogue,
      );

      expect(value).toBe('the runtime’s sentence');
    },
  );

  it('says that nothing is recorded where the runtime reports no sentence either', () => {
    expect(
      aspectValue(aspectWith('harnesses', { harnesses: [] }, ''), recordWith(), catalogue),
    ).toBe('common.none');
  });

  it('writes the value from the figures where they are served in full (as before)', () => {
    const value = aspectValue(
      aspectWith('harnesses', {
        harnesses: [{ name: 'Claude Code', version: '2.1', default: true }],
      }),
      recordWith(),
      catalogue,
    );

    expect(value).toContain('web.settings.aspect.harness_default');
    expect(aspectValue(aspectWith('language', undefined), recordWith(), catalogue)).toContain(
      'web.settings.languages.value',
    );
  });
});

describe('where a withdrawn consent is asked again', () => {
  it('names the one step that asks a kind', () => {
    expect(consentAskedIn({ kind: 'scan_harnesses' }, catalogue)).toBe(
      'web.settings.consents.where.step {"step":"onboard.step.harnesses"}',
    );
  });

  it('names both steps that ask for the steward’s advice: the models and the roles', () => {
    expect(consentAskedIn({ kind: 'model_advice' }, catalogue)).toBe(
      'web.settings.consents.where.steps {"first":"onboard.step.models","second":"onboard.step.roles"}',
    );
  });

  it('names the system view for the consent to upgrade by itself', () => {
    expect(consentAskedIn({ kind: 'install_release' }, catalogue)).toBe(
      'web.settings.consents.where.system',
    );
  });

  it('names no setup of a project for the consent to update a project’s skills', () => {
    expect(consentAskedIn({ kind: 'update_project_skill', project: 'api-sheriff' }, catalogue)).toBe(
      'web.settings.consents.where.state',
    );
  });

  it('names the state that asks for a kind the client does not know', () => {
    expect(consentAskedIn({ kind: 'sync_calendar' }, catalogue)).toBe(
      'web.settings.consents.where.state',
    );
  });
});

describe('the title of a remembered consent', () => {
  it('is the title of its kind, with the project the kind names', () => {
    expect(consentTitle({ kind: 'update_project_skill', project: 'api-sheriff' }, catalogue)).toBe(
      'common.consent.kind.update_project_skill {"project":"api-sheriff"}',
    );
    expect(consentTitle({ kind: 'install_release' }, catalogue)).toBe(
      'common.consent.kind.install_release',
    );
  });

  it('is the technical name of a kind the catalogue does not know', () => {
    const withoutKind: Catalogue = { t: catalogue.t, has: () => false };

    expect(consentTitle({ kind: 'sync_calendar' }, withoutKind)).toBe('sync_calendar');
  });

  it('is the technical name where the title needs a project the consent does not name', () => {
    const texts: Catalogue = {
      t: () => 'update the skills of {project} without asking',
      has: () => true,
    };

    expect(consentTitle({ kind: 'update_project_skill' }, texts)).toBe('update_project_skill');
  });
});
