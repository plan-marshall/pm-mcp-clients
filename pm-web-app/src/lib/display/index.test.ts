import { describe, it, expect } from 'vitest';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  displayError,
  displayPruneReason,
  displaySettingAspect,
  displaySettingChoice,
  displayState,
  displayUnit,
  hasUnitName,
  stateTone,
} from './index';
import { CLIENT_ERROR_CODES } from '../api/errors';

/**
 * The display layer reads the shared vocabulary of the catalogue (`state.*`, `unit.*`) and the
 * error texts of `PLAN-86` (`error.*`). The expectations below are the contract of those texts,
 * so they stay literal.
 */
function useCatalogue(locale: 'de' | 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

describe('displayState', () => {
  it('names a plan state through the shared vocabulary', () => {
    useCatalogue('en');
    expect(displayState('plan', 'running')).toBe('running');
    expect(displayState('plan', 'waiting_for_you')).toBe('waiting for you');

    useCatalogue('de');
    expect(displayState('plan', 'running')).toBe('läuft');
    expect(displayState('plan', 'waiting_for_you')).toBe('wartet auf dich');
  });

  it('names a worker state, a task state and a cleanup kind', () => {
    useCatalogue('en');
    expect(displayState('worker', 'busy')).toBe('busy');
    expect(displayState('task', 'done')).toBe('done');
    expect(displayState('cleanup', 'read_reports')).toBe('Read reports');

    useCatalogue('de');
    expect(displayState('worker', 'busy')).toBe('beschäftigt');
    expect(displayState('task', 'done')).toBe('fertig');
    expect(displayState('cleanup', 'read_reports')).toBe('Gelesene Berichte');
  });

  it('names a node kind, which the API sends as a wire value', () => {
    useCatalogue('en');
    expect(displayState('node_kind', 'sub_workflow')).toBe('Sub workflow');
    expect(displayState('node_kind', 'phase')).toBe('Phase');

    useCatalogue('de');
    expect(displayState('node_kind', 'sub_workflow')).toBe('Teilablauf');
    expect(displayState('node_kind', 'phase')).toBe('Phase');
  });

  it('names the action the runtime took, which the plan tree prints beside the signal', () => {
    useCatalogue('en');
    expect(displayState('action', 'show')).toBe('shown');
    expect(displayState('action', 'restart')).toBe('restarted');

    useCatalogue('de');
    expect(displayState('action', 'show')).toBe('angezeigt');
    expect(displayState('action', 'yield')).toBe('abgegeben');
  });

  it('names the change map state of a completion report', () => {
    useCatalogue('en');
    expect(displayState('change_map', 'partial')).toBe('partial');

    useCatalogue('de');
    expect(displayState('change_map', 'partial')).toBe('teilweise');
    expect(displayState('change_map', 'indeterminate')).toBe('unbestimmt');
  });

  it('reads a value without regard to its case', () => {
    useCatalogue('en');
    expect(displayState('plan', 'RUNNING')).toBe('running');
  });

  it('answers an unknown value with the unknown word, never the wire value', () => {
    useCatalogue('en');
    expect(displayState('plan', 'hyperdrive')).toBe('unknown');
    expect(displayState('plan', '')).toBe('unknown');
    expect(displayState('plan', null)).toBe('unknown');

    useCatalogue('de');
    expect(displayState('plan', 'hyperdrive')).toBe('unbekannt');
    expect(displayState('plan', undefined)).toBe('unbekannt');
  });
});

describe('displayPruneReason', () => {
  it.each([
    ['other_lane', 'the planning lane this plan did not take', 'die Lane, die dieser Plan nicht nahm'],
    ['land_lane', 'landing finished work', 'das Landen fertiger Arbeit'],
    ['adopt', 'taking over an existing pull request', 'die Übernahme eines vorhandenen Pull Requests'],
    ['plan_default', 'a way of working this plan did not choose', 'eine Arbeitsweise, die dieser Plan nicht wählte'],
    ['posture', 'only in plans with more checks and documents', 'nur in Plänen mit mehr Prüfungen und Dokumenten'],
    ['provider_unconfigured', 'no code analysis is connected', 'keine Code-Analyse ist verbunden'],
    ['local_only', 'this project has no remote repository', 'dieses Projekt hat kein entferntes Repository'],
    ['merge_by_operator', 'you merge this plan yourself', 'du mergst diesen Plan selbst'],
    ['returned', 'the plan was given back', 'der Plan wurde zurückgegeben'],
    ['handed_back', 'the plan was handed back to you', 'der Plan wurde an dich übergeben'],
    ['empty_harvest', 'nothing was found to change', 'es wurde nichts zu ändern gefunden'],
    ['no_code_delta', 'the plan changed no code', 'der Plan änderte keinen Code'],
    ['no_production_delta', 'the plan changed no production code', 'der Plan änderte keinen Produktivcode'],
  ])('names the closed reason %s through plan.prune.*', (reason, english, german) => {
    useCatalogue('en');
    expect(displayPruneReason(reason)).toBe(english);

    useCatalogue('de');
    expect(displayPruneReason(reason)).toBe(german);
  });

  it('reads a reason without regard to its case', () => {
    useCatalogue('en');
    expect(displayPruneReason('OTHER_LANE')).toBe('the planning lane this plan did not take');
  });

  it('answers a reason outside the closed list with the unknown word, never the raw value', () => {
    useCatalogue('en');
    expect(displayPruneReason('the land lane')).toBe('unknown');
    expect(displayPruneReason('hyperdrive')).toBe('unknown');
    // The three reasons the thirteen replaced are no reasons any more.
    expect(displayPruneReason('lane_choice')).toBe('unknown');
    expect(displayPruneReason('unneeded_step')).toBe('unknown');
    expect(displayPruneReason('not_in_plan')).toBe('unknown');

    useCatalogue('de');
    expect(displayPruneReason('hyperdrive')).toBe('unbekannt');
  });

  it('answers an empty reason with the unknown word', () => {
    useCatalogue('en');
    expect(displayPruneReason('')).toBe('unknown');
    expect(displayPruneReason(null)).toBe('unknown');
    expect(displayPruneReason(undefined)).toBe('unknown');
  });
});

describe('displayError', () => {
  it('reads the title, cause and fix of a known code in English', () => {
    useCatalogue('en');
    expect(displayError('scope_not_found')).toEqual({
      title: 'This entry does not exist',
      cause: 'No plan, epic, decision, report or entry carries this id.',
      fix: 'Check the id or pick the entry from the list again.',
    });
  });

  it('reads the title, cause and fix of a known code in German', () => {
    useCatalogue('de');
    expect(displayError('project_not_enrolled')).toEqual({
      title: 'Das Projekt ist nicht eingetragen',
      cause: 'Zu dem angegebenen Namen oder Pfad gehört kein eingetragenes Projekt.',
      fix: 'Trage das Projekt zuerst ein und wiederhole die Aktion.',
    });
  });

  it('reads a wire code the API sends in upper case', () => {
    useCatalogue('en');
    expect(displayError('SCOPE_NOT_FOUND').title).toBe('This entry does not exist');
  });

  it('answers an unknown code with the shared unknown fallback', () => {
    useCatalogue('en');
    expect(displayError('hyperdrive_broken')).toEqual({
      title: 'The runtime refused the request',
      cause: 'The refusal carries a code this client does not know.',
      fix: 'Update the client and try again; if the refusal stays, look at the details.',
    });

    useCatalogue('de');
    expect(displayError('hyperdrive_broken').title).toBe('Die Runtime hat die Anfrage abgelehnt');
  });

  it('fills the values a text names', () => {
    useCatalogue('en');
    expect(
      displayError('enrolment_tampered').fix,
      'a surface that knows no project shows no raw placeholder',
    ).not.toContain('{');
    expect(
      displayError('enrolment_tampered', undefined, { project_id: 'pm-mcp-clients' }).fix,
    ).toBe('Review the change, then accept it: pm-operator accept-edit enrolment pm-mcp-clients.');
  });

  it.each(['internal_error', 'internal_fault', 'server_failed'])(
    'says for a failure of the server (%s) that plan-marshall could not answer, not that it refused',
    (code) => {
      useCatalogue('en');
      expect(displayError(code)).toEqual({
        title: 'plan-marshall could not answer',
        cause: 'The runtime failed while it worked on the request; the request itself is not at fault.',
        fix: 'Try again; if it stays, look at System.',
      });

      useCatalogue('de');
      expect(displayError(code)).toEqual({
        title: 'plan-marshall konnte nicht antworten',
        cause:
          'Die Runtime ist bei der Arbeit an der Anfrage gescheitert; an der Anfrage selbst liegt es nicht.',
        fix: 'Versuche es erneut; bleibt es dabei, sieh unter System nach.',
      });
    },
  );

  it.each([
    ['plan_not_found', 'There is no such plan', 'Diesen Plan gibt es nicht'],
    ['epic_not_found', 'There is no such epic', 'Dieses Epic gibt es nicht'],
    ['project_not_found', 'There is no such project', 'Dieses Projekt gibt es nicht'],
    ['decision_not_found', 'There is no such decision', 'Diese Entscheidung gibt es nicht'],
  ])('names what is missing for %s, in one form for every kind', (code, en, de) => {
    useCatalogue('en');
    expect(displayError(code).title).toBe(en);
    useCatalogue('de');
    expect(displayError(code).title).toBe(de);
  });

  it('carries title, cause and fix for every client code in both languages', () => {
    for (const locale of ['en', 'de'] as const) {
      useCatalogue(locale);
      for (const code of CLIENT_ERROR_CODES) {
        const text = displayError(code);
        const fallback = displayError('not_a_code_at_all');
        expect(text.title, `${locale} common.error.${code}.title`).not.toBe(fallback.title);
        expect(text.cause, `${locale} common.error.${code}.cause`).not.toBe(fallback.cause);
        expect(text.fix, `${locale} common.error.${code}.fix`).not.toBe(fallback.fix);
      }
    }
  });
});

describe('displayUnit', () => {
  it('names a workflow unit in both locales', () => {
    useCatalogue('en');
    expect(displayUnit('landing.pull-request')).toBe('Pull request');
    expect(displayUnit('remediation.ci-failure')).toBe('CI failure');
    expect(hasUnitName('landing.pull-request')).toBe(true);
    expect(hasUnitName('execute.envelope')).toBe(false);

    useCatalogue('de');
    expect(displayUnit('landing.pull-request')).toBe('Pull Request');
    expect(displayUnit('remediation.ci-failure')).toBe('CI-Fehler');
  });

  it('answers an unknown unit with the unknown word, never the id', () => {
    useCatalogue('en');
    expect(displayUnit('execute.envelope')).toBe('unknown');
    expect(displayUnit('')).toBe('unknown');

    useCatalogue('de');
    expect(displayUnit('execute.envelope')).toBe('unbekannt');
    expect(displayUnit(null)).toBe('unbekannt');
  });
});

describe('displaySettingAspect', () => {
  it('names an aspect, a prefixed aspect and an unknown one', () => {
    useCatalogue('en');
    expect(displaySettingAspect('landing')).toBe('Landing');
    expect(displaySettingAspect('base')).toBe('Base branch');
    expect(displaySettingAspect('role.implement')).toBe('Role implement');
    expect(displaySettingAspect('integration.git')).toBe('Integration git');
    expect(displaySettingAspect('no.such')).toBe('unknown');
    expect(displaySettingAspect('')).toBe('unknown');

    useCatalogue('de');
    expect(displaySettingAspect('landing')).toBe('Abschluss');
    expect(displaySettingAspect('role.implement')).toBe('Rolle implement');
    expect(displaySettingAspect('no.such')).toBe('unbekannt');
  });
});

describe('displaySettingChoice', () => {
  it('names a choice through the unit vocabulary and keeps one without a name raw', () => {
    useCatalogue('en');
    expect(displaySettingChoice('landing.pull-request')).toBe('Pull request');
    expect(displaySettingChoice('method.test-first')).toBe('Test first');
    // A value the unit vocabulary does not name reaches the operator unchanged, so a setting the
    // runtime adds is never blank.
    expect(displaySettingChoice('Claude Code - sonnet-5.5')).toBe('Claude Code - sonnet-5.5');
    expect(displaySettingChoice('')).toBe('');
  });
});

describe('stateTone', () => {
  // The table of `components-tags.adoc#status-label`: the expectation, so it stays literal.
  it.each([
    ['running', 'running'],
    ['pausing', 'running'],
    ['landing', 'running'],
    ['waiting', 'attention'],
    ['waiting_for_you', 'attention'],
    ['held', 'attention'],
    ['stalled', 'attention'],
    ['overdue', 'attention'],
    ['failed', 'danger'],
    ['landing_failed', 'danger'],
    ['done', 'success'],
    ['merged', 'success'],
    ['ready', 'success'],
    ['completed', 'success'],
    ['shipped', 'success'],
    ['staged', 'neutral'],
    ['paused', 'neutral'],
    ['ended', 'neutral'],
    ['cancelled', 'neutral'],
    ['abandoned', 'neutral'],
    ['aborted', 'neutral'],
    ['released', 'neutral'],
    ['handed_back', 'neutral'],
  ])('gives %s the tone %s', (state, tone) => {
    expect(stateTone(state)).toBe(tone);
  });

  it('reads a state in any case and gives one it does not name, or none, the neutral tone', () => {
    expect(stateTone('Cancelled')).toBe('neutral');
    expect(stateTone('FAILED')).toBe('danger');
    expect(stateTone('something-new')).toBe('neutral');
    expect(stateTone(null)).toBe('neutral');
    expect(stateTone(undefined)).toBe('neutral');
  });
});
