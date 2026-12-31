import { describe, it, expect } from 'vitest';
import { formatString } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { reportSubject, type SubjectCatalogue } from './reportSubject';

/** The texts of both languages, read from the packs of the contract. */
const TEXTS: Record<'en' | 'de', Record<string, string>> = {
  en: loadMessages('en'),
  de: loadMessages('de'),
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

    expect(reportSubject(report, catalogueOf('de'))).toBe(
      'ist beendet: ohne Änderung (nothing to do)',
    );
  });

  it('writes the end of an epic and the channel of a decision in the language', () => {
    expect(
      reportSubject(
        { kind: 'epic.ended', subject: 'ended: completed', subject_params: { end: 'completed' } },
        catalogueOf('de'),
      ),
    ).toBe('ist beendet: abgeschlossen');
    expect(
      reportSubject(
        {
          kind: 'decision.closed_elsewhere',
          subject: 'D-1 of fix-relay was answered in the web app',
          subject_params: {
            id: 'D-1',
            item: 'fix-relay',
            how: 'answered',
            channel: 'web',
            device: 'Firefox',
          },
        },
        catalogueOf('de'),
      ),
    ).toBe('D-1 von fix-relay wurde über die Web-App (Firefox) beantwortet');
  });

  it('takes the outcomes it can write from the branches of the catalogue text, also one added later', () => {
    const texts: Record<string, string> = {
      'report.subject.plan_ended': 'ended: {outcome}',
      'overview.ended.outcome':
        '{outcome, select, retried_2 {tried {n, plural, one {once} other {again}}} merged {merged} other {ended}}',
    };
    const catalogue: SubjectCatalogue = {
      t: (key, params) => formatString(texts[key] ?? key, params),
      has: (key) => key in texts,
    };
    const subjectOf = (outcome: string) =>
      reportSubject(
        { kind: 'plan.ended', subject: 'served', subject_params: { outcome } },
        catalogue,
      );

    expect(subjectOf('retried 2 (by the operator)')).toBe('ended: tried again (by the operator)');
    expect(subjectOf('merged')).toBe('ended: merged');
    expect(subjectOf('other (by the operator)')).toBe('ended: other (by the operator)');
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

    expect(reportSubject(report, catalogueOf('de'))).toBe(
      'ist beendet: beendet by an integrity hold',
    );
  });
});
