import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { apiClient } from '../api/client';
import { arrange, scenarioState, speak } from '../test/onboardingScenario';
import { blockOf, ruleOf, stylesheetOf, withoutComments } from '../test/stylesheet';

/**
 * The language of the models, the result of the automatic run and the first look of the setup,
 * against the states `pm-mock-runtime` reports: each case arranges one state of the scenario,
 * renders the one route, and asserts what a person sees and what the runtime is asked to do.
 */

/** @param name the radio group's name @returns the value of its checked option, or `null` */
function chosen(name: string): string | null {
  return document.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value ?? null;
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

describe('step 1 asks for the language of the models (WR2-184)', () => {
  it('asks for the models, proposes the same as plan-marshall, and names the terminal in one line', () => {
    arrange(scenarioState('language.choose'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Choose the language of the models',
    );
    expect(screen.getByTestId('language-screen')).toHaveTextContent(
      'A model is told to write it and is given to read it. Models do not work equally well in every language.',
    );
    // The models: the same as plan-marshall, which is the language this browser shows.
    expect(screen.getByLabelText('the same as plan-marshall (English)')).toBeChecked();
    expect(chosen('model-language')).toBe('same');
    expect(screen.getByLabelText('English')).not.toBeChecked();
    expect(screen.getByLabelText('Deutsch')).not.toBeChecked();
    // The terminal is named, not asked: its choice opens only on request.
    expect(screen.getByTestId('language-terminal')).toHaveTextContent(
      'In the terminal plan-marshall speaks English too, as in this browser.',
    );
    expect(document.querySelector('input[name="interface-language"]')).toBeNull();
    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Use English$/);
    // No proposal is said to come from the system: it comes from this browser.
    expect(screen.getByTestId('language-screen')).not.toHaveTextContent(/from your system/);
  });

  it('records the language of this browser for the terminal and the same for the models', async () => {
    arrange(scenarioState('language.choose'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('harness.consent'));

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('language-record'));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('set', {
        language_interface: 'en',
        language_model: 'same',
      }),
    );
  });

  it('opens the choice of the terminal language in place, and the act says where each language holds', async () => {
    arrange(scenarioState('language.choose'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('harness.consent'));

    render(OnboardingView);
    const other = screen.getByRole('button', { name: 'Choose another' });
    expect(other).toHaveAttribute('aria-expanded', 'false');
    await fireEvent.click(other);

    expect(other).toHaveAttribute('aria-expanded', 'true');
    expect(chosen('interface-language')).toBe('en');
    await fireEvent.click(
      document.querySelector('input[name="interface-language"][value="de"]') as HTMLInputElement,
    );
    // Another language than this browser's: the line names it alone.
    expect(screen.getByTestId('language-terminal')).toHaveTextContent(
      'In the terminal plan-marshall speaks Deutsch.',
    );
    expect(screen.getByLabelText('the same as plan-marshall (Deutsch)')).toBeChecked();
    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Use Deutsch$/);

    await fireEvent.click(
      document.querySelector('input[name="model-language"][value="en"]') as HTMLInputElement,
    );
    expect(screen.getByTestId('language-record')).toHaveTextContent(
      'Use Deutsch in the terminal, English for models',
    );

    await fireEvent.click(screen.getByTestId('language-record'));
    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('set', { language_interface: 'de', language_model: 'en' }),
    );
  });

  it('proposes what the machine has recorded in a later run, whatever this browser shows', () => {
    speak('de');
    arrange(scenarioState('language.choose@later'), { isOnboarded: true });

    render(OnboardingView);

    // The machine recorded English; this browser shows German.
    expect(screen.getByTestId('language-terminal')).toHaveTextContent(
      'Im Terminal spricht plan-marshall Englisch.',
    );
    expect(screen.getByLabelText('wie plan-marshall (English)')).toBeChecked();
    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Verwende Englisch$/);
  });

  it('sends a later run the fields its link declares, interface and model', async () => {
    arrange(scenarioState('language.choose@later'), { isOnboarded: true });
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('settings.choose'));

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('language-record'));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('set', { interface: 'en', model: 'same' }),
    );
  });

  it('sends the fields the served link declares where nothing else says it is a later run', async () => {
    // A change opened from the automatic run's result, on a page loaded again: the machine is not
    // set up, and the mark this browser kept in memory is gone.
    arrange(scenarioState('language.choose@later'), { isOnboarded: false });
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('auto.result'));

    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('language-record'));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('set', { interface: 'en', model: 'same' }),
    );
  });

  it('draws a later run from the aspect the state serves, on a machine that is not set up and without the mark of the Change', () => {
    // A step opened from the automatic run's result, on a page that was loaded again.
    speak('de');
    arrange(scenarioState('language.choose@later'), { isOnboarded: false });

    render(OnboardingView);

    // The recorded language is proposed, not the browser's, and the way back is the later run's.
    expect(screen.getByLabelText('wie plan-marshall (English)')).toBeChecked();
    expect(screen.getByTestId('language-record')).toHaveTextContent(/^Verwende Englisch$/);
    expect(screen.getByRole('button', { name: 'Zurück zu den Einstellungen' })).toBeInTheDocument();
  });

  it('says that the recorded language could not be read instead of proposing English', () => {
    arrange(scenarioState('language.choose@later', { interface: undefined }), {
      isOnboarded: true,
    });

    render(OnboardingView);

    expect(screen.getByTestId('later-run-unread')).toHaveTextContent(
      'The recorded values could not be read. Nothing was changed.',
    );
    expect(screen.queryByTestId('language-record')).toBeNull();
    expect(screen.getByRole('button', { name: 'Back to the settings' })).toBeInTheDocument();
  });
});

describe('the result of the automatic run (WR2-182, WR2-183)', () => {
  it('ends with Finish, says each reason in words, and says that no model was asked', () => {
    arrange(scenarioState('auto.result'));

    render(OnboardingView);

    const finish = screen.getByRole('button', { name: 'Finish' });
    expect(finish).toHaveClass('btn--primary');
    expect(screen.queryByRole('button', { name: 'Continue' })).toBeNull();

    const rows = within(screen.getByTestId('auto-result')).getAllByRole('row').slice(1);
    const reasons = rows.map((row) => within(row).getAllByRole('cell')[2].textContent?.trim());
    expect(reasons).toEqual([
      'from your system',
      'every supported one, the first the default',
      'all listed',
      'the default',
      'available here',
      'found on this machine',
      'the default',
    ]);
    expect(screen.getByTestId('auto-result-no-model')).toHaveTextContent(
      'No model was asked; you can ask the steward to refine the roles in the machine settings.',
    );
  });

  it('says the same in German', () => {
    speak('de');
    arrange(scenarioState('auto.result'));

    render(OnboardingView);

    expect(screen.getByRole('button', { name: 'Schließe ab' })).toBeInTheDocument();
    const table = screen.getByTestId('auto-result');
    expect(table).toHaveTextContent('von deinem System');
    expect(table).toHaveTextContent('hier verfügbar');
    expect(table).not.toHaveTextContent('erkannt');
    expect(screen.getByTestId('auto-result-no-model')).toHaveTextContent(
      'Es wurde kein Modell gefragt; du kannst den Steward die Rollen in den Einstellungen der Maschine verfeinern lassen.',
    );
  });

  it('stacks each row of the result on a phone, and breaks no word of a label (WR2-183)', () => {
    const phone = blockOf(screensCss, '@media (max-width: 767px)');
    // Label above value: a short label is never squeezed beside a long value.
    expect(ruleOf(phone, '.result-list__pair')).toMatch(/flex-direction:\s*column\s*;/);
    expect(ruleOf(phone, '.result-list__label')).toMatch(/overflow-wrap:\s*normal\s*;/);
    expect(ruleOf(phone, '.result-list__value')).toMatch(/overflow-wrap:\s*anywhere\s*;/);
    // The table is hidden at that width: no phone rule is left for one of its cells (WC-279).
    const own = stylesheetOf(path.resolve(__dirname, 'onboarding/AutoResultScreen.svelte'));
    expect(own).not.toContain('@media');
  });
});

describe('the first look (WR2-346, WR2-349)', () => {
  it('gives the list of steps the same inner space on all four sides of its box (WR2-346)', () => {
    // `.list-rows` resets the padding with the same weight; the element selector outranks it.
    expect(ruleOf(screensCss, 'ol.steps-overview')).toMatch(/padding:\s*var\(--space-4\)\s*;/);
  });

  it('indents the state of the local model with the text of its row (WR2-349)', () => {
    const css = stylesheetOf(path.resolve(__dirname, 'onboarding/SpeechScreen.svelte'));
    // The row's text starts after the row's own padding, the box and the gap beside it.
    expect(ruleOf(css, '.speech-method')).toMatch(
      /--speech-method-indent:\s*calc\(var\(--space-2\) \* 2 \+ var\(--space-4\)\)\s*;/,
    );
    expect(ruleOf(css, '.speech-method__status')).toMatch(
      /padding-inline-start:\s*var\(--speech-method-indent\)\s*;/,
    );
    expect(ruleOf(css, '.speech-method__field')).toMatch(
      /padding-inline-start:\s*var\(--speech-method-indent\)\s*;/,
    );
  });
});

describe('the choice of the models (WR2-196)', () => {
  it('names the groups as the harness list does, marks the default, and offers Back', async () => {
    arrange(scenarioState('catalogue.select'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('catalogue.consent'));

    render(OnboardingView);

    const claude = screen.getByRole('group', { name: 'Claude Code' });
    expect(screen.getByRole('group', { name: 'OpenCode' })).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Claude' })).toBeNull();
    expect(screen.queryByRole('group', { name: 'Opencode' })).toBeNull();
    expect(claude.querySelector('[data-marker="default"]')).toHaveTextContent('default');
    expect(
      screen.getByRole('group', { name: 'OpenCode' }).querySelector('[data-marker="default"]'),
    ).toBeNull();

    // Back stands at the start of the act's row.
    const footer = screen.getByTestId('wizard-page-footer');
    const back = within(footer).getByRole('button', { name: 'Back' });
    expect(back.closest('.wizard-page__back')).not.toBeNull();
    await fireEvent.click(back);
    await waitFor(() => expect(step).toHaveBeenCalledWith('back', {}));
  });
});
