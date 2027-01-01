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

  it('writes a decision answered elsewhere without brackets where the report names no device', () => {
    const report = {
      kind: 'decision.closed_elsewhere',
      subject: 'Q-7 of fix-relay was answered in the web app',
      subject_params: { id: 'Q-7', item: 'fix-relay', how: 'answered', channel: 'web' },
    };
    const withdrawn = {
      kind: 'decision.closed_elsewhere',
      subject: 'Q-7 of fix-relay was withdrawn',
      subject_params: { id: 'Q-7', item: 'fix-relay', how: 'withdrawn' },
    };

    expect(reportSubject(report, catalogueOf('en'))).toBe(
      'Q-7 of fix-relay was answered in the web app',
    );
    expect(reportSubject(report, catalogueOf('de'))).toBe(
      'Q-7 von fix-relay wurde über die Web-App beantwortet',
    );
    expect(
      reportSubject(
        { ...report, subject_params: { ...report.subject_params, device: ' ' } },
        catalogueOf('en'),
      ),
    ).toBe('Q-7 of fix-relay was answered in the web app');
    expect(reportSubject(withdrawn, catalogueOf('de'))).toBe(
      'Q-7 von fix-relay wurde durch eine Überarbeitung zurückgezogen',
    );
  });

  it('writes what a cleanup can delete from its counts, in both languages', () => {
    const report = {
      kind: 'system.cleanup_due',
      subject: '12 plans · 2 epics · 40 logs can be deleted',
      subject_params: { plans: 12, epics: 2, logs: 40 },
    };
    const logsOnly = { ...report, subject_params: { plans: 0, logs: 1 } };
    const nothing = { ...report, subject: 'Cleanup is due', subject_params: { candidates: 12 } };

    expect(reportSubject(report, catalogueOf('en'))).toBe(
      '12 plans · 2 epics · 40 logs can be deleted',
    );
    expect(reportSubject(report, catalogueOf('de'))).toBe(
      'Löschbar: 12 Pläne · 2 Epics · 40 Protokolle',
    );
    expect(reportSubject(logsOnly, catalogueOf('en'))).toBe('1 log can be deleted');
    expect(reportSubject(nothing, catalogueOf('de'))).toBe('Cleanup is due');
  });

  it('takes the counts of a cleanup from the catalogue text, also one added later', () => {
    const texts: Record<string, string> = {
      'report.subject.system_cleanup_due': '{what} can be deleted',
      'system.cleanup.summary.what':
        '{plans, plural, =0 {} one {# plan} other {# plans}}{caches, plural, =0 {} one { · # cache} other { · # caches}}',
    };
    const catalogue: SubjectCatalogue = {
      t: (key, params) => formatString(texts[key] ?? key, params),
      has: (key) => key in texts,
    };

    expect(
      reportSubject(
        {
          kind: 'system.cleanup_due',
          subject: 'served',
          subject_params: { plans: 2, caches: 3 },
        },
        catalogue,
      ),
    ).toBe('2 plans · 3 caches can be deleted');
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
