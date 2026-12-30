import { describe, it, expect } from 'vitest';
import { formatString } from '../i18n';
import { reportSubject, type SubjectCatalogue } from './reportSubject';

/** The texts of the catalogue the tests read, as the packs of the contract write them. */
const TEXTS: Record<'en' | 'de', Record<string, string>> = {
  en: {
    'report.subject.kit_updated': '{item} updated to {release}',
    'report.subject.system_upgraded':
      '{result, select, failed {The upgrade to {version} failed: {reason}} other {PM-MCP upgraded to {version}}}',
    'report.subject.plan_ended': 'ended: {outcome}',
    'report.subject.epic_ended': 'ended: {end}',
    'report.subject.decision_closed_elsewhere': '{id} of {item} was answered in {channel}',
    'overview.ended.outcome':
      '{outcome, select, merged {merged} no_change {no change} other {ended}}',
    'overview.ended.epic_end': '{end, select, completed {completed} other {ended}}',
    'decision.channel.web': 'the web app',
    'report.subject.project_released':
      '{project} was released: {plans, plural, one {# plan} other {# plans}} ended',
  },
  de: {
    'report.subject.kit_updated': '{item} auf {release} aktualisiert',
    'report.subject.system_upgraded':
      '{result, select, failed {Das Upgrade auf {version} ist fehlgeschlagen: {reason}} other {PM-MCP auf {version} aktualisiert}}',
    'report.subject.plan_ended': 'beendet: {outcome}',
    'report.subject.epic_ended': 'beendet: {end}',
    'report.subject.decision_closed_elsewhere': '{id} von {item} wurde in {channel} beantwortet',
    'overview.ended.outcome':
      '{outcome, select, merged {zusammengeführt} no_change {ohne Änderung} other {beendet}}',
    'overview.ended.epic_end': '{end, select, completed {abgeschlossen} other {beendet}}',
    'decision.channel.web': 'der Web-App',
  },
};

/**
 * @param locale the language
 * @returns a catalogue of that language, formatting as the app does
 */
function catalogueOf(locale: 'en' | 'de'): SubjectCatalogue {
  return {
    t: (key, params) => formatString(TEXTS[locale][key] ?? key, params),
    has: (key) => key in TEXTS[locale],
  };
}

describe('the subject of a report, written by the client', () => {
  it('writes kit.updated from its kind and values in both languages', () => {
    const report = {
      kind: 'kit.updated',
      subject: 'Fancy MCP updated to 1.04',
      subject_params: { item: 'Fancy MCP', release: '1.04' },
    };

    expect(reportSubject(report, catalogueOf('en'))).toBe('Fancy MCP updated to 1.04');
    expect(reportSubject(report, catalogueOf('de'))).toBe('Fancy MCP auf 1.04 aktualisiert');
  });

  it('writes an upgrade and a failed upgrade with its reason in both languages', () => {
    const upgraded = {
      kind: 'system.upgraded',
      subject: 'PM-MCP upgraded to 0.9.1',
      subject_params: { result: 'upgraded', version: '0.9.1' },
    };
    const failed = {
      kind: 'system.upgraded',
      subject: 'The upgrade to 0.10.0 failed: the release is not attested',
      subject_params: {
        result: 'failed',
        version: '0.10.0',
        reason: 'the release is not attested',
      },
    };

    expect(reportSubject(upgraded, catalogueOf('de'))).toBe('PM-MCP auf 0.9.1 aktualisiert');
    expect(reportSubject(failed, catalogueOf('en'))).toBe(
      'The upgrade to 0.10.0 failed: the release is not attested',
    );
    expect(reportSubject(failed, catalogueOf('de'))).toBe(
      'Das Upgrade auf 0.10.0 ist fehlgeschlagen: the release is not attested',
    );
  });

  it('writes the outcome of an ended plan in the language, keeping what follows the phrase', () => {
    const report = {
      kind: 'plan.ended',
      subject: 'ended: no change (nothing to do)',
      subject_params: { outcome: 'no change (nothing to do)' },
    };

    expect(reportSubject(report, catalogueOf('de'))).toBe('beendet: ohne Änderung (nothing to do)');
  });

  it('writes the end of an epic and the channel of a decision in the language', () => {
    expect(
      reportSubject(
        { kind: 'epic.ended', subject: 'ended: completed', subject_params: { end: 'completed' } },
        catalogueOf('de'),
      ),
    ).toBe('beendet: abgeschlossen');
    expect(
      reportSubject(
        {
          kind: 'decision.closed_elsewhere',
          subject: 'D-1 of fix-relay was answered in the web app',
          subject_params: { id: 'D-1', item: 'fix-relay', channel: 'web' },
        },
        catalogueOf('de'),
      ),
    ).toBe('D-1 von fix-relay wurde in der Web-App beantwortet');
  });

  it('keeps the served subject where a value is missing', () => {
    const report = {
      kind: 'kit.updated',
      subject: 'Fancy MCP updated',
      subject_params: { item: 'Fancy MCP' },
    };

    expect(reportSubject(report, catalogueOf('de'))).toBe('Fancy MCP updated');
  });

  it('keeps the served subject of a kind the catalogue does not know, and of a report without values', () => {
    expect(
      reportSubject(
        { kind: 'kit.rotated', subject: 'Rotated', subject_params: { item: 'x' } },
        catalogueOf('de'),
      ),
    ).toBe('Rotated');
    expect(reportSubject({ kind: 'kit.updated', subject: 'Served' }, catalogueOf('de'))).toBe(
      'Served',
    );
  });

  it('keeps the served subject where the value that chooses the wording is missing', () => {
    const upgrade = {
      kind: 'system.upgraded',
      subject: 'The upgrade to 0.10.0 failed',
      subject_params: { version: '0.10.0' },
    };
    const released = {
      kind: 'project.released',
      subject: 'api-sheriff was released',
      subject_params: { project: 'api-sheriff' },
    };

    expect(reportSubject(upgrade, catalogueOf('en'))).toBe('The upgrade to 0.10.0 failed');
    expect(reportSubject(released, catalogueOf('en'))).toBe('api-sheriff was released');
  });

  it('writes an aborted epic as the terminal does: ended, with what follows the phrase', () => {
    const report = {
      kind: 'epic.ended',
      subject: 'ended: aborted by an integrity hold',
      subject_params: { end: 'aborted by an integrity hold' },
    };

    expect(reportSubject(report, catalogueOf('de'))).toBe('beendet: beendet by an integrity hold');
  });
});
