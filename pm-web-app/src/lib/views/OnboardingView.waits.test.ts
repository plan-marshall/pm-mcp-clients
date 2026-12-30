import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import type { OnboardingState } from '../api/client';
import { arrange, scenarioState, speak } from '../test/onboardingScenario';
import { scenario } from '../test/scenarioMockFetch';
import { blockOf, ruleOf, withoutComments } from '../test/stylesheet';
import { headingTextsOf, screenNameFor } from './onboarding/screens';
import { JOB_OUTCOMES } from './onboarding/working';

/**
 * The states the runtime works in, the states that report a finished record, and what stands under
 * a heading, against the states `pm-mock-runtime` reports: each case arranges one state of the
 * scenario, renders the one route, and asserts what a person sees.
 */

/** One link of a state, as the operator envelope lists it. */
interface EnvelopeLink {
  id: string;
  rel: string;
  method: string;
  href: string;
  preselected?: boolean;
}

/**
 * @param stateId the state's id
 * @param kind the kind the envelope reports
 * @param ids the ids of the links the state offers
 * @returns a state of that kind with those links, flat and in its envelope
 */
function stateOfKind(stateId: string, kind: string, ids: string[]): OnboardingState {
  const envelope: EnvelopeLink[] = ids.map((id) => ({
    id,
    rel: 'next',
    method: 'POST',
    href: `/api/v1/onboarding/${id}`,
  }));
  const links: Record<string, { href: string; next: string }> = {};
  for (const link of envelope) links[link.id] = { href: link.href, next: 'onboard.summary' };
  return {
    scope: 'machine',
    state: stateId,
    summary: '',
    links,
    operator: {
      scope: 'machine',
      state: { state_id: stateId, kind },
      facts: {},
      links: envelope,
    },
    completed_steps: 0,
  } as unknown as OnboardingState;
}

/** @returns the acts the footer of the state's card draws */
function footerActs(): HTMLElement[] {
  const footer = document.querySelector<HTMLElement>('.state-card__actions');
  return footer ? within(footer).queryAllByRole('button') : [];
}

const screensCss = withoutComments(
  fs.readFileSync(path.resolve(__dirname, 'onboarding/screens.css'), 'utf-8'),
);

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('a working state says what runs (WR2-178)', () => {
  it('draws one line per provider with its own mark, a spinner until it is ready or not', () => {
    arrange(
      scenarioState('providers.verify', {
        providers: [
          { provider: 'github', ready: true },
          { provider: 'sonar' },
          { provider: 'gitlab', ready: false },
        ],
      }),
    );

    render(OnboardingView);

    const items = within(screen.getByTestId('working-items')).getAllByRole('listitem');
    expect(items.map((item) => item.dataset.mark)).toEqual(['ok', 'running', 'failed']);
    expect(items[0]).toHaveTextContent('GitHub');
    expect(items[0]).toHaveTextContent('ready');
    expect(items[0].querySelector('.spinner')).toBeNull();
    expect(items[1]).toHaveTextContent('SonarCloud');
    expect(within(items[1]).getByRole('status')).toHaveTextContent('checking …');
    expect(items[2]).toHaveTextContent('GitLab');
    expect(items[2]).toHaveTextContent('not ready');
    expect(items[2].querySelector('.spinner')).toBeNull();
  });

  it('draws the one provider of a single check as a line of its own', () => {
    arrange(scenarioState('github.check'));

    render(OnboardingView);

    const items = within(screen.getByTestId('working-items')).getAllByRole('listitem');
    expect(items).toHaveLength(1);
    expect(items[0]).toHaveTextContent('GitHub');
    expect(items[0].dataset.mark).toBe('ok');
  });

  it('draws no list where the state names nothing it checks', () => {
    arrange(scenarioState('auto.scan'));

    render(OnboardingView);

    expect(screen.queryByTestId('working-items')).toBeNull();
  });

  it('says in a whole German sentence that the page can be left', () => {
    speak('de');
    arrange(scenarioState('catalogue.advise'));

    render(OnboardingView);

    expect(screen.getByTestId('working-leave-note')).toHaveTextContent(
      'Du kannst diese Seite verlassen; die Arbeit läuft weiter, und der nächste Besuch zeigt ihr Ergebnis.',
    );
  });
});

describe('a state the server works in offers no act (WR2-187)', () => {
  it('draws no act in a working state, whatever link it lists', () => {
    arrange(stateOfKind('harness.scan', 'working', ['continue']));

    render(OnboardingView);

    expect(footerActs()).toHaveLength(0);
  });

  it('draws no act for the outcomes of a job, and keeps an act of the operator', () => {
    arrange(stateOfKind('roles.propose', 'job', ['submitted', 'infeasible', 'lost', 'later']));

    render(OnboardingView);

    // The act that stays is the operator's own, not one of the outcomes.
    expect(footerActs().map((act) => act.textContent?.trim())).toEqual(['Later']);
  });

  it('is served nothing but a job’s outcome by the mock in a state the working screen draws', () => {
    const offering = Object.entries(scenario('onboarding').states)
      .filter(([id]) => screenNameFor(id) === 'working')
      .filter(([, state]) => {
        const envelope = state.representation as { links?: EnvelopeLink[] };
        return (envelope.links ?? []).some((link) => !JOB_OUTCOMES.has(link.id));
      })
      .map(([id]) => id);

    expect(offering).toEqual([]);
  });
});

describe('a state that reports a finished record shows it as finished (WR2-191)', () => {
  const RECORDED = [
    {
      state: 'harness.enrol',
      en: '2 harnesses enrolled: Claude Code 2.4.1 (default), OpenCode 1.9.0',
      // The default of the harnesses is `Vorgabe` on every screen of the step, here too.
      de: '2 Harnesses eingetragen: Claude Code 2.4.1 (Vorgabe), OpenCode 1.9.0',
    },
    {
      state: 'harness.install-profile',
      en: 'Profile of Aider installed',
      de: 'Profil von Aider installiert',
    },
    {
      state: 'catalogue.record',
      en: '3 models allowed on 2 harnesses',
      de: '3 Modelle auf 2 Harnesses erlaubt',
    },
    { state: 'roles.validate', en: '31 roles assigned', de: '31 Rollen zugewiesen' },
    {
      state: 'store.record',
      en: 'Tokens are kept in the macOS Keychain',
      de: 'Tokens werden in macOS Keychain aufbewahrt',
    },
    {
      state: 'providers.record',
      en: 'Providers recorded: GitHub (gh)',
      de: 'Provider gespeichert: GitHub (gh)',
    },
    { state: 'defaults.record', en: 'Plan defaults recorded', de: 'Plan-Vorgaben gespeichert' },
  ];

  it.each(RECORDED)('shows $state with a tick and its sentence, and no ring', ({ state, en }) => {
    arrange(scenarioState(state));

    render(OnboardingView);

    const recorded = screen.getByTestId('working-recorded');
    expect(recorded).toHaveTextContent(en);
    expect(recorded.querySelector('[data-icon="state.check"]')).not.toBeNull();
    expect(screen.queryByTestId('waiting-mark')).toBeNull();
    expect(document.querySelector('.spinner')).toBeNull();
    expect(screen.queryByTestId('working-leave-note')).toBeNull();
  });

  it.each(RECORDED)(
    'writes the sentence of $state in German from the same figures',
    ({ state, de }) => {
      speak('de');
      arrange(scenarioState(state));

      render(OnboardingView);

      expect(screen.getByTestId('working-recorded')).toHaveTextContent(de);
    },
  );

  it('fills the heading of a record from the record’s own figures', () => {
    arrange(scenarioState('harness.enrol'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Enrol 2 harnesses');
  });

  it('keeps the wait where the state does not say that it is recorded', () => {
    arrange(scenarioState('store.check'));

    render(OnboardingView);

    expect(screen.queryByTestId('working-recorded')).toBeNull();
    expect(screen.getByTestId('waiting-mark')).toBeInTheDocument();
  });
});

describe('the one main wait of a screen is the waiting mark (WR2-295)', () => {
  it('shows the waiting mark at 20 px beside the line that says what runs, and no ring', () => {
    arrange(scenarioState('catalogue.advise'));

    render(OnboardingView);

    const marks = screen.getAllByTestId('waiting-mark');
    expect(marks).toHaveLength(1);
    expect(marks[0]).toHaveTextContent('steward is working on Claude Code · sonnet-5.5');
    expect(screen.getByTestId('waiting-mark-glyph')).toHaveAttribute('width', '20');
    expect(document.querySelector('.spinner')).toBeNull();
  });

  it('says that the runtime works where the state names no model', () => {
    arrange(scenarioState('harness.probe'));

    render(OnboardingView);

    expect(screen.getByTestId('waiting-mark')).toHaveTextContent('Working …');
  });

  it('keeps the waiting mark the only one beside the spinners of a check list', () => {
    arrange(scenarioState('providers.verify', { providers: [{ provider: 'sonar' }] }));

    render(OnboardingView);

    expect(screen.getAllByTestId('waiting-mark')).toHaveLength(1);
    expect(document.querySelectorAll('.spinner')).toHaveLength(1);
  });
});

describe('no sentence of the runtime stands under a heading of the catalogue (WR2-179)', () => {
  const TITLED = [
    'catalogue.models',
    'catalogue.select',
    'roles.review',
    'store.choose',
    'providers.select',
    'defaults.review',
    'auto.result',
    'onboard.summary',
  ];

  it.each(TITLED)('prints no summary of the runtime in %s on a German page', (state) => {
    speak('de');
    arrange(scenarioState(state, { summary: 'An English sentence of the runtime' }));

    render(OnboardingView);

    // A screen may print a sentence of its own under the heading; none prints the runtime's.
    expect(document.body).not.toHaveTextContent('An English sentence of the runtime');
  });

  it.each([
    ['harness.probe-consent', 'Prüfen, ob die gewählten Harnesses angemeldet sind?'],
    ['harness.probe', 'Prüfe die Harnesses'],
    ['harness.blocked', 'Ein Harness ist nicht bereit'],
    ['harness.add-consent', 'Das Harness ausführen, um diese Einstellungen zu prüfen?'],
    ['harness.verify-profile', 'Prüfe das Harness'],
    ['store.consent', 'Den Speicher für Zugangsdaten mit einem Testeintrag prüfen?'],
  ])(
    'heads %s with the title without its figure on a German page, never with the runtime’s English',
    (state, title) => {
      speak('de');
      const served = scenarioState(state);
      arrange(served);

      render(OnboardingView);

      const heading = document.querySelector('h1, h2') as HTMLElement;
      expect(heading).toHaveTextContent(title);
      expect(String(served.summary)).not.toBe('');
      expect(document.body).not.toHaveTextContent(String(served.summary));
    },
  );

  it('fills the number of the harnesses to enrol from the list the state serves, in German', () => {
    speak('de');
    arrange(scenarioState('harness.confirm'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('2 Harnesses eintragen');
    expect(document.body).not.toHaveTextContent('Enrol 2 harnesses');
  });

  it('fills a title with the figure the state serves under its name', () => {
    speak('de');
    arrange(scenarioState('harness.blocked', { name: 'OpenCode' }));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'OpenCode ist nicht bereit',
    );
  });

  it('keeps the runtime’s summary as the heading only where the catalogue has no title at all', () => {
    const state = scenarioState('harness.probe', { summary: 'Checking 2 harnesses' });
    const words = (key: string): string => (key === 'onboard.state.untitled' ? 'Untitled' : key);

    expect(headingTextsOf(state, 'Checking 2 harnesses', words, () => false).title).toBe(
      'Checking 2 harnesses',
    );
    expect(headingTextsOf(state, '', words, () => false).title).toBe('Untitled');
    // A title that cannot be filled and has no form without its figure falls back the same way.
    expect(
      headingTextsOf(
        state,
        'Checking 2 harnesses',
        () => 'Checking {count} harnesses',
        (key) => key === 'onboard.harness.probe.title',
      ).title,
    ).toBe('Checking 2 harnesses');
  });

  it('writes the sentence of the finished setup from the catalogue', () => {
    speak('de');
    arrange(scenarioState('onboard.completed', { summary: 'Seven steps taken on this machine' }));

    render(OnboardingView);

    expect(screen.getByTestId('completed-summary')).toHaveTextContent(
      'Die Einrichtung der Maschine ist abgeschlossen.',
    );
    expect(screen.queryByText('Seven steps taken on this machine')).toBeNull();
  });
});

describe('a later run says what to do, in the client’s words (WR2-351)', () => {
  const LATER = [
    'language.reconfigure',
    'harness.reconfigure',
    'catalogue.reconfigure',
    'roles.reconfigure',
    'store.reconfigure',
    'providers.reconfigure',
    'defaults.reconfigure',
  ];

  it.each(LATER)('says in %s that the present values are filled in', (state) => {
    const served = scenarioState(state);
    arrange(served);

    render(OnboardingView);

    expect(document.querySelector('.state-card__summary')).toHaveTextContent(
      'Change what you want. Your present values are filled in.',
    );
    expect(screen.queryByText(String(served.summary))).toBeNull();
  });

  it.each([
    ['language.reconfigure', { interface: undefined, model: undefined }],
    ['harness.reconfigure', { default: undefined }],
    ['defaults.reconfigure', { landing: '', method: '', asking: '', posture: '' }],
  ] as const)('does not say so in %s where no present value is served', (state, missing) => {
    arrange(scenarioState(state, missing));

    render(OnboardingView);

    expect(document.body).not.toHaveTextContent('Your present values are filled in');
  });

  it('says the same in German', () => {
    speak('de');
    arrange(scenarioState('store.reconfigure'));

    render(OnboardingView);

    expect(document.querySelector('.state-card__summary')).toHaveTextContent(
      'Ändere, was du willst. Deine jetzigen Werte sind eingetragen.',
    );
  });
});

describe('the finished setup shows the figure of the design', () => {
  it('draws the mascot in the pose done at 240 px, with its entrance', () => {
    arrange(scenarioState('onboard.completed'));

    render(OnboardingView);

    const figure = screen.getByTestId('mascot-figure');
    expect(figure).toHaveAttribute('data-pose', 'done');
    expect(figure).toHaveAttribute('height', '240');
    expect(figure).toHaveClass('mascot-figure--entrance');
  });

  it('hides the figure on a phone', () => {
    const phone = blockOf(screensCss, '@media (max-width: 767px)');

    expect(ruleOf(phone, '.completed-figure')).toMatch(/display:\s*none\s*;/);
  });
});
