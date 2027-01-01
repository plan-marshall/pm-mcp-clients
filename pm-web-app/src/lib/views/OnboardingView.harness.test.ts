import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { tick } from 'svelte';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { apiClient, type OnboardingState } from '../api/client';
import { arrange, scenarioState, speak } from '../test/onboardingScenario';
import { ruleOf, stylesheetOf, withoutComments } from '../test/stylesheet';
import { loadMessages } from '../../test/catalogue-fixture';
import {
  dropAskedHarnessAddField,
  dropHarnessAddDraft,
  takeAskedHarnessAddField,
} from './onboarding/harnessAdd';
import { INPUT_STATES, screenNameFor } from './onboarding/screens';

/**
 * Step ③ of the machine's setup, the harnesses, against the states `pm-mock-runtime` reports: each
 * case arranges one state of the scenario, renders the one route, and asserts what a person sees
 * and what the runtime is asked to do.
 */

/** @returns the spy on the one step call, answering with the state the mock would move to */
function stepSpy() {
  return vi
    .spyOn(apiClient, 'stepOnboarding')
    .mockResolvedValue(scenarioState('harness.probe-consent'));
}

/** @returns the buttons drawn as the filled act */
function filledActs(): HTMLElement[] {
  return screen
    .getAllByRole('button')
    .filter((button) => button.classList.contains('btn--primary'));
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  speak('en');
  dropHarnessAddDraft();
  dropAskedHarnessAddField();
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('the choice of the harnesses (harness.choose)', () => {
  it('opens the way to a harness that is not listed in place, below the list (WR2-014, WC-036)', async () => {
    arrange(scenarioState('harness.choose'));
    const step = stepSpy();

    render(OnboardingView);

    const advanced = screen.getByTestId('harness-advanced');
    expect(advanced.tagName).toBe('DETAILS');
    expect(advanced).not.toHaveAttribute('open');
    expect(within(advanced).getByText('Advanced: add a harness that is not listed').tagName).toBe(
      'SUMMARY',
    );
    await fireEvent.click(
      within(advanced).getByRole('button', { name: 'Add a harness that is not listed' }),
    );

    await waitFor(() => expect(step).toHaveBeenCalledWith('add', {}));
  });

  it('offers Look again beside the act, and says what the default is for (WR2-014)', async () => {
    arrange(scenarioState('harness.choose'));
    const step = stepSpy();

    render(OnboardingView);

    expect(screen.getByTestId('harness-default-purpose')).toHaveTextContent(
      'The default runs the steward of the next steps and is proposed for new roles.',
    );
    const lookAgain = screen.getByRole('button', { name: 'Look again' });
    expect(lookAgain).not.toHaveClass('btn--primary');
    expect(lookAgain.closest('footer')).toBe(screen.getByTestId('harness-check').closest('footer'));
    await fireEvent.click(lookAgain);

    await waitFor(() => expect(step).toHaveBeenCalledWith('recheck', {}));
  });

  it('offers Look again in a later run too, beside the way back (WR2-014)', () => {
    arrange(scenarioState('harness.choose@later'), { isOnboarded: true });

    render(OnboardingView);

    expect(screen.getByRole('button', { name: 'Look again' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Back to the settings' })).toBeInTheDocument();
  });

  it('draws neither act where the state does not offer it', () => {
    arrange(scenarioState('harness.not-logged-in'));

    render(OnboardingView);

    expect(screen.queryByTestId('harness-advanced')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Look again' })).toBeNull();
  });

  it('says in German what the default is for, and looks again in the du form', () => {
    speak('de');
    arrange(scenarioState('harness.choose'));

    render(OnboardingView);

    expect(screen.getByTestId('harness-default-purpose')).toHaveTextContent(
      'Die Vorgabe führt den Steward der nächsten Schritte aus und wird für neue Rollen vorgeschlagen.',
    );
    expect(screen.getByRole('button', { name: 'Suche erneut' })).toBeInTheDocument();
  });

  it('says that a version is not supported and which one is needed (WR2-015)', () => {
    arrange(scenarioState('harness.all-failed'));

    render(OnboardingView);

    const row = screen.getByTestId('harness-toggle-opencode').closest('li') as HTMLElement;
    expect(screen.getByTestId('harness-toggle-opencode')).toBeDisabled();
    expect(row).toHaveTextContent('version 0.9.2 is not supported (1.5 – 1.x)');
    expect(row).not.toHaveTextContent(/(^|[^t] )supported$/);
    expect(within(row).queryByText('supported')).toBeNull();
  });

  it('says that a version is not supported where the state names no range (WR2-015)', () => {
    const state = scenarioState('harness.all-failed');
    const harnesses = (state.harnesses as Array<Record<string, unknown>>).map((row) => {
      const { supported_versions: _range, ...rest } = row;
      return rest;
    });
    arrange({ ...state, harnesses });

    render(OnboardingView);

    const row = screen.getByTestId('harness-toggle-opencode').closest('li') as HTMLElement;
    expect(within(row).getByText('version 0.9.2 is not supported')).toBeInTheDocument();
  });
});

describe('a harness that is not listed (harness.add, harness.unknown)', () => {
  it('names harness.add as an input state with a screen of its own (WR2-016, WC-037)', () => {
    expect(INPUT_STATES['harness.add']).toBe('harness-add');
    expect(screenNameFor('harness.add')).toBe('harness-add');
    expect(screenNameFor('harness.unknown')).toBe('harness-unknown');
  });

  it('draws the form of the design with what the state serves (WR2-016, WC-037)', () => {
    arrange(scenarioState('harness.add'));

    render(OnboardingView);

    expect(screen.getByLabelText('Executable')).toHaveValue('/usr/local/bin/aider');
    expect(screen.getByLabelText('Executable')).toHaveAccessibleDescription(
      "the full path on this machine; the browser's file dialog cannot name it",
    );
    expect(screen.getByLabelText('Name')).toHaveValue('Aider');
    expect(screen.getByLabelText('Id')).toHaveValue('aider');
    const startFrom = screen.getByLabelText('Start from') as HTMLSelectElement;
    expect(startFrom).toHaveValue('opencode');
    expect([...startFrom.options].map((option) => option.textContent?.trim())).toEqual([
      'Claude Code',
      'Codex',
      'OpenCode',
    ]);
    expect(screen.getByLabelText(/^Arguments/)).toHaveValue('--message {prompt} --yes --no-pretty');
    expect(screen.getByLabelText(/^MCP config/)).toHaveValue('--mcp-config {mcp_config_file}');
    expect(screen.getByRole('radio', { name: 'JSON lines' })).toBeChecked();
    expect(screen.getByLabelText(/^Usage/)).toHaveValue('usage');
    expect(screen.getByLabelText(/^Version probe/)).toHaveValue('--version');
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
    expect(filledActs().map((button) => button.textContent?.trim())).toEqual([
      'Verify this harness',
    ]);
  });

  it('sends the fields as the body of the link submit (WR2-016)', async () => {
    arrange(scenarioState('harness.add'));
    const step = stepSpy();
    render(OnboardingView);

    await fireEvent.input(screen.getByLabelText('Executable'), {
      target: { value: ' /opt/bin/goose ' },
    });
    await fireEvent.input(screen.getByLabelText('Name'), { target: { value: 'Goose' } });
    await fireEvent.input(screen.getByLabelText('Id'), { target: { value: 'goose' } });
    await fireEvent.change(screen.getByLabelText('Start from'), { target: { value: 'claude' } });
    await fireEvent.click(screen.getByRole('radio', { name: 'Text' }));
    await fireEvent.click(screen.getByRole('button', { name: 'Verify this harness' }));

    // The call settings the state serves are those of the harness it proposes to start from.
    // Another harness was chosen: they are not sent under its id, and what was typed is.
    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('submit', {
        executable: '/opt/bin/goose',
        name: 'Goose',
        client_id: 'goose',
        start_from: 'claude',
        output: 'text',
      }),
    );
  });

  it('sends the served call settings with the harness they are served for (WR2-016)', async () => {
    arrange(scenarioState('harness.add'));
    const step = stepSpy();
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Verify this harness' }));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('submit', {
        executable: '/usr/local/bin/aider',
        name: 'Aider',
        client_id: 'aider',
        start_from: 'opencode',
        arguments: '--message {prompt} --yes --no-pretty',
        mcp_config: '--mcp-config {mcp_config_file}',
        output: 'json_lines',
        usage: 'usage',
        version_probe: '--version',
      }),
    );
  });

  it('shows the served call settings only for the harness they belong to, and promises no fill for another', async () => {
    arrange(scenarioState('harness.add'));
    render(OnboardingView);
    const startFrom = screen.getByLabelText('Start from');
    expect(startFrom).toHaveAccessibleDescription(
      'the closest known harness; its settings are filled in',
    );
    await fireEvent.input(screen.getByLabelText(/^Usage/), { target: { value: 'tokens' } });

    await fireEvent.change(startFrom, { target: { value: 'claude' } });

    expect(screen.getByLabelText(/^Arguments/)).toHaveValue('');
    expect(screen.getByLabelText(/^MCP config/)).toHaveValue('');
    // What the person typed stays, whichever harness is chosen.
    expect(screen.getByLabelText(/^Usage/)).toHaveValue('tokens');
    expect(startFrom).not.toHaveAccessibleDescription(
      'the closest known harness; its settings are filled in',
    );

    await fireEvent.change(startFrom, { target: { value: 'opencode' } });

    expect(screen.getByLabelText(/^Arguments/)).toHaveValue('--message {prompt} --yes --no-pretty');
  });

  it('names an empty required field before the click and holds the act with its reason (WR2-016)', async () => {
    arrange(scenarioState('harness.add', { executable: '', name: '' }));
    const step = stepSpy();
    render(OnboardingView);

    const verify = screen.getByRole('button', { name: 'Verify this harness' });
    const reason = 'Give the executable and the name.';
    expect(verify).toHaveAttribute('aria-disabled', 'true');
    expect(verify).toHaveAccessibleDescription(reason);
    expect(screen.getByTestId('harness-add-status')).toHaveTextContent(reason);
    expect(screen.getByLabelText('Executable')).toHaveAccessibleDescription(
      expect.stringContaining(reason),
    );
    expect(screen.getByLabelText('Id')).not.toHaveAccessibleDescription(
      expect.stringContaining(reason),
    );
    await fireEvent.click(verify);
    expect(step).not.toHaveBeenCalled();

    await fireEvent.input(screen.getByLabelText('Executable'), { target: { value: '/x' } });
    await fireEvent.input(screen.getByLabelText('Name'), { target: { value: 'X' } });

    expect(verify).not.toHaveAttribute('aria-disabled');
    expect(screen.getByTestId('harness-add-status')).toHaveTextContent('');
  });

  it('sends no harness to start from where the state serves none and none was chosen (review H14)', async () => {
    arrange(scenarioState('harness.add', { start_from: undefined, profiles: [] }));
    const step = stepSpy();
    render(OnboardingView);

    await fireEvent.click(screen.getByRole('button', { name: 'Verify this harness' }));

    await waitFor(() => expect(step).toHaveBeenCalled());
    const body = step.mock.calls[0][1] as Record<string, unknown>;
    expect(body).not.toHaveProperty('start_from');
    expect(body).toHaveProperty('executable', '/usr/local/bin/aider');
    expect(body).toHaveProperty('arguments');
  });

  it('opens the form again with what was typed, until the harness is added or the form is left (review H14)', async () => {
    arrange(scenarioState('harness.add'));
    stepSpy();
    const first = render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Name'), { target: { value: 'Goose' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Verify this harness' }));
    first.unmount();

    // Back from the verification through `edit`: the runtime serves its own proposal again.
    arrange(scenarioState('harness.add'));
    const back = render(OnboardingView);
    expect(screen.getByLabelText('Name')).toHaveValue('Goose');
    back.unmount();

    // The form was left for the choice of the harnesses.
    arrange(scenarioState('harness.choose'));
    render(OnboardingView).unmount();
    arrange(scenarioState('harness.add'));
    render(OnboardingView);
    expect(screen.getByLabelText('Name')).toHaveValue('Aider');
  });

  it('keeps what was typed through the confirmation, whose way back opens the form again', async () => {
    arrange(scenarioState('harness.add'));
    stepSpy();
    const first = render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Name'), { target: { value: 'Goose' } });
    await fireEvent.click(screen.getByRole('button', { name: 'Verify this harness' }));
    first.unmount();

    // Nothing is installed yet: the confirmation still offers the way back to the form.
    arrange(scenarioState('harness.add-confirm'));
    render(OnboardingView).unmount();
    arrange(scenarioState('harness.add'));
    render(OnboardingView);

    expect(screen.getByLabelText('Name')).toHaveValue('Goose');
  });

  it('marks the required fields as required, and no other (review H10)', () => {
    arrange(scenarioState('harness.add'));

    render(OnboardingView);

    for (const label of ['Executable', 'Name', 'Id']) {
      expect(screen.getByLabelText(label)).toHaveAttribute('aria-required', 'true');
    }
    expect(screen.getByLabelText(/^Arguments/)).not.toHaveAttribute('aria-required');
    expect(screen.getByTestId('harness-add-form').tagName).toBe('FORM');
  });

  it('keeps the fields in the tab order while the step runs and returns the focus to the act after a refusal (review H10)', async () => {
    arrange(scenarioState('harness.add'));
    let refuse: (reason: Error) => void = () => {};
    vi.spyOn(apiClient, 'stepOnboarding').mockReturnValue(
      new Promise((_resolve, reject) => {
        refuse = reject;
      }),
    );
    render(OnboardingView);
    const name = screen.getByLabelText('Name') as HTMLInputElement;
    const verify = screen.getByRole('button', { name: 'Verify this harness' });

    verify.focus();
    await fireEvent.click(verify);

    // While the step runs a text field is read-only, never disabled: it keeps the focus it has.
    await waitFor(() => expect(name.readOnly).toBe(true));
    expect(name).not.toBeDisabled();
    // The browser takes the focus from the act it disabled.
    verify.blur();
    expect(document.body).toHaveFocus();

    refuse(new Error('refused'));

    await waitFor(() => expect(name.readOnly).toBe(false));
    await waitFor(() =>
      expect(screen.getByRole('button', { name: 'Verify this harness' })).toHaveFocus(),
    );
  });

  it('says that plan-marshall does not know the harness, leads back, and names it on the act (WR2-193)', async () => {
    arrange(scenarioState('harness.unknown'));
    const step = stepSpy();

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'plan-marshall does not know Aider',
    );
    expect(screen.queryByText(/the binary/)).toBeNull();
    expect(screen.getAllByText('plan-marshall does not know Aider')).toHaveLength(1);
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
    await fireEvent.click(screen.getByRole('button', { name: 'Add Aider' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('add', {}));
  });

  it('says the same in German (WR2-193)', () => {
    speak('de');
    arrange(scenarioState('harness.unknown'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'plan-marshall kennt Aider nicht',
    );
    expect(screen.getByRole('button', { name: 'Füge Aider hinzu' })).toBeInTheDocument();
  });
});

describe('the form after a verification that failed (harness.add, PLAN-UI3-27)', () => {
  /** The form as the state catalogue returns it after `stage_failed`: the stage, its finding, the field. */
  function failedForm(findings: Array<Record<string, string>>): OnboardingState {
    return scenarioState('harness.add', { verification: { findings } });
  }

  it('shows the finding of the failed stage at the field it concerns', () => {
    arrange(
      failedForm([
        { stage: 'isolation', finding: 'the MCP configuration was not used', field: 'arguments' },
      ]),
    );

    render(OnboardingView);

    const field = screen.getByLabelText(/^Arguments/);
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field).toHaveAccessibleDescription('isolation: the MCP configuration was not used');
    expect(screen.getByLabelText(/^Usage/)).not.toHaveAttribute('aria-invalid');
  });

  it('names the stage in German and keeps the finding the runtime wrote', () => {
    speak('de');
    arrange(failedForm([{ stage: 'usage', finding: 'no cache figures', field: 'usage' }]));

    render(OnboardingView);

    expect(screen.getByLabelText(/^Verbrauch/)).toHaveAccessibleDescription(
      'Verbrauch: no cache figures',
    );
  });

  it('shows a finding that names no field of the form above the fields', () => {
    arrange(
      failedForm([
        { stage: 'launch', finding: 'no answer in 30 s' },
        { stage: 'usage', finding: 'no cache figures', field: 'output' },
      ]),
    );

    render(OnboardingView);

    const findings = within(screen.getByTestId('harness-add-findings')).getAllByRole('listitem');
    expect(findings.map((finding) => finding.textContent?.trim())).toEqual([
      'launch: no answer in 30 s',
      'usage: no cache figures',
    ]);
  });

  it('takes the finding from a field once the field is changed', async () => {
    arrange(failedForm([{ stage: 'launch', finding: 'no answer in 30 s', field: 'arguments' }]));
    render(OnboardingView);
    const field = screen.getByLabelText(/^Arguments/);

    await fireEvent.input(field, { target: { value: '--message {prompt}' } });

    expect(field).not.toHaveAttribute('aria-invalid');
  });

  it('draws no finding where the state serves none', () => {
    arrange(scenarioState('harness.add'));

    render(OnboardingView);

    expect(screen.queryByTestId('harness-add-findings')).toBeNull();
    expect(screen.getByLabelText(/^Arguments/)).not.toHaveAttribute('aria-invalid');
  });
});

describe('a known harness pointed at by its path (harness.add, PLAN-UI3-27)', () => {
  it('sends the typed path with Use its shipped settings', async () => {
    arrange(scenarioState('harness.add'));
    const step = stepSpy();
    render(OnboardingView);
    await fireEvent.input(screen.getByLabelText('Executable'), {
      target: { value: '/opt/tools/codex' },
    });

    await fireEvent.click(screen.getByRole('button', { name: 'Use its shipped settings' }));

    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('known', { executable: '/opt/tools/codex' }),
    );
  });

  it('sends the path the state serves where none was typed, and none where the field is empty', async () => {
    arrange(scenarioState('harness.add'));
    const step = stepSpy();
    const first = render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: 'Use its shipped settings' }));
    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('known', { executable: '/usr/local/bin/aider' }),
    );
    first.unmount();

    arrange(scenarioState('harness.add', { executable: '' }));
    render(OnboardingView);
    await fireEvent.click(screen.getByRole('button', { name: 'Use its shipped settings' }));
    await waitFor(() => expect(step).toHaveBeenLastCalledWith('known', {}));
  });
});

describe('a harness that holds the step (harness.blocked, PLAN-UI3-27)', () => {
  /** Takes a step of the choice that the runtime answers with the blocked harness. */
  async function stepToBlocked(act: string): Promise<void> {
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(scenarioState('harness.blocked'));
    await fireEvent.click(screen.getByRole('button', { name: act }));
    await waitFor(() => expect(screen.getByTestId('harness-command')).toBeInTheDocument());
  }

  it('names the harness by the name the scan listed, with the state as the mock serves it', async () => {
    arrange(scenarioState('harness.choose'));
    render(OnboardingView);

    await stepToBlocked('Look again');

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(/^OpenCode is not ready$/);
    expect(screen.getByRole('button', { name: 'Check OpenCode again' })).toHaveClass(
      'btn--primary',
    );
  });

  it('names it in German', async () => {
    speak('de');
    arrange(scenarioState('harness.choose'));
    render(OnboardingView);

    await stepToBlocked('Suche erneut');

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      /^OpenCode ist nicht bereit$/,
    );
  });

  it('shows the harness id where no scan named it, after a reload or on another device (PLAN-UI3-31)', () => {
    arrange(scenarioState('harness.blocked'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('opencode is not ready');
    expect(screen.getByRole('button', { name: 'Check opencode again' })).toBeInTheDocument();
  });

  it('keeps the plain title only where the state serves no harness at all', () => {
    arrange(scenarioState('harness.blocked', { harness: undefined }));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('A harness is not ready');
    expect(screen.getByRole('button', { name: 'Check again' })).toBeInTheDocument();
  });
});

describe('one gender and one word for a harness in German (PLAN-UI3-27)', () => {
  it('adds and verifies "das Harness", as the titles beside the acts say it', () => {
    speak('de');
    arrange(scenarioState('harness.choose'));
    const choice = render(OnboardingView);
    const advanced = screen.getByTestId('harness-advanced');
    expect(advanced).toHaveTextContent('Erweitert: ein Harness hinzufügen, das nicht gelistet ist');
    expect(
      within(advanced).getByRole('button', {
        name: 'Ein Harness hinzufügen, das nicht gelistet ist',
      }),
    ).toBeInTheDocument();
    choice.unmount();

    arrange(scenarioState('harness.add'));
    render(OnboardingView);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Ein Harness hinzufügen');
    expect(screen.getByRole('button', { name: 'Dieses Harness prüfen' })).toBeInTheDocument();
  });

  it('asks for one harness with the neuter "eines", as beside it', () => {
    const german = loadMessages('de');

    expect(german['onboard.harness.choose.none']).toBe('Wähle mindestens eines');
    expect(german['onboard.harness.choose.at_least_one']).toBe('Wähle mindestens eines');
  });

  it('enrols a harness with the one verb "eintragen"', () => {
    const german = loadMessages('de');

    expect(german['onboard.harness.confirm.title']).toBe('{count} Harnesses eintragen');
    expect(german['onboard.link.confirm']).toBe('Sie eintragen');
    expect(german['onboard.harness.choose.not_enrolled']).toBe('nicht eingetragen');
    expect(german['onboard.consent.action.verify_harness_profile']).toBe('Prüfe dieses Harness');
  });

  it('says no harness in the masculine anywhere in the German catalogue', () => {
    const german = loadMessages('de');
    // The singular alone: "der Harnesses" and "den Harnesses" are the plural, "der
    // Harness-Eintragung" is another noun.
    const masculine =
      /(^|[^\p{L}])(der|den|einen|diesen|dieser|jeder|jeden|keinen|keiner|unbekannter|welcher|welchen)\s+(\p{L}+\s+)?Harness(?![\p{L}-])/iu;

    const found = Object.entries(german)
      .filter(([, text]) => masculine.test(text))
      .map(([key]) => key);

    expect(found).toEqual([]);
    expect(german['common.consent.kind.verify_harness_profile']).toBe(
      'ein unbekanntes Harness ausführen, um sein Profil zu prüfen',
    );
    expect(german['onboard.auto.consent.detail.verify_harness_profile']).toBe(
      'Führt das unbekannte Harness aus, um sein Profil zu prüfen',
    );
    expect(german['onboard.auto.consent.detail.probe_harness_login']).toBe(
      'Prüft, ob jedes gewählte Harness angemeldet ist',
    );
    expect(german['enrolment.harness.declined']).toBe(
      'Das Harness wurde nicht eingetragen; es wurde nichts gesendet.',
    );
    expect(german['error.harness_version_unsupported.fix']).toBe(
      'Aktualisiere das Harness oder trage eine unterstützte Version ein.',
    );
    expect(german['plan.activity.server_only']).toBe(
      'Dieses Harness meldet keine Schritte; gezeigt wird nur, was der Server gesehen hat.',
    );
  });
});

describe('a later run of the harnesses whose recorded values did not arrive (PLAN-UI3-27)', () => {
  /** The rows of the later run as the scenario serves them. */
  const served = scenarioState('harness.choose@later').harnesses as Array<Record<string, unknown>>;

  it('proposes no removal where no row says what is enrolled: it says so and offers the way back alone', () => {
    const unread = served.map(({ enrolled: _enrolled, ...row }) => row);
    arrange(scenarioState('harness.choose@later', { harnesses: unread }));
    const step = stepSpy();

    render(OnboardingView);

    expect(screen.getByTestId('later-run-unread')).toHaveTextContent(
      'The recorded values could not be read.',
    );
    expect(screen.queryByTestId('harness-check')).toBeNull();
    expect(screen.getByRole('button', { name: 'Back to the settings' })).toBeInTheDocument();
    expect(step).not.toHaveBeenCalled();
  });

  it('keeps the choice where the rows say what is enrolled', () => {
    arrange(scenarioState('harness.choose@later'));

    render(OnboardingView);

    expect(screen.queryByTestId('later-run-unread')).toBeNull();
    expect(screen.getByTestId('harness-check')).toBeInTheDocument();
  });
});

describe('the lines of a harness check that names one check twice (PLAN-UI3-27)', () => {
  it('draws both lines', () => {
    arrange(
      scenarioState('harness.probe', {
        harnesses: [
          {
            harness_id: 'claude',
            name: 'Claude Code',
            checks: [
              { check_id: 'version', result: 'pass' },
              { check_id: 'version', result: 'fail' },
            ],
          },
        ],
      }),
    );

    render(OnboardingView);

    const lines = within(screen.getByTestId('harness-check')).getAllByTestId('harness-check-line');
    expect(lines.map((line) => line.getAttribute('data-mark'))).toEqual(['ok', 'failed']);
    // Both lines read "the version check": the mark says which passed, for a screen reader as well.
    expect(within(lines[0]).getByRole('img', { name: 'passed' })).toBeInTheDocument();
    expect(within(lines[1]).getByRole('img', { name: 'failed' })).toBeInTheDocument();
  });
});

describe('the verification of a profile (harness.verify-profile)', () => {
  it('draws one line per served stage with its result, never the working ring (WR2-017)', () => {
    arrange(scenarioState('harness.verify-profile'));

    render(OnboardingView);

    expect(screenNameFor('harness.verify-profile')).toBe('harness-verify');
    const stages = within(screen.getByTestId('verify-stages')).getAllByRole('listitem');
    expect(stages.map((stage) => stage.dataset.stage)).toEqual([
      'identity',
      'detection',
      'launch',
      'isolation',
      'classes',
      'limits',
      'paths',
      'faults',
      'usage',
    ]);
    expect(stages.map((stage) => stage.dataset.result)).toEqual([
      ...Array.from({ length: 8 }, () => 'passed'),
      'failed',
    ]);
    expect(stages[0]).toHaveTextContent('✓');
    expect(stages[0]).toHaveTextContent('identity');
    expect(stages[8]).toHaveTextContent('✗');
    expect(stages[8]).toHaveTextContent('usage');
    expect(stages[8]).toHaveTextContent('no cache figures were reported');
    expect(screen.queryByRole('status', { name: 'Working …' })).toBeNull();
    expect(screen.queryByText(/You can leave this page/)).toBeNull();
  });

  it('lists a stage that did not run as not run (WR2-017)', () => {
    const state = scenarioState('harness.verify-profile');
    arrange({
      ...state,
      verification: {
        stages: { identity: 'passed', launch: 'failed', detection: 'not_run' },
        findings: [{ stage: 'launch', finding: 'no answer in 30 s', field: 'arguments' }],
      },
    });

    render(OnboardingView);

    const stages = within(screen.getByTestId('verify-stages')).getAllByRole('listitem');
    expect(stages[2].dataset.result).toBe('not_run');
    expect(stages[2]).toHaveTextContent('·');
    expect(stages[2]).toHaveTextContent('not run');
  });

  it('leads from the finding back to its field of the settings (WR2-017)', async () => {
    arrange(scenarioState('harness.verify-profile'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('harness.add'));
    render(OnboardingView);

    const stages = screen.getByTestId('verify-stages');
    // The runtime's sentence is the finding's text; the act carries the catalogue's words.
    expect(stages).toHaveTextContent('name the field that carries the cache figures');
    expect(
      within(stages).queryByRole('button', {
        name: 'name the field that carries the cache figures',
      }),
    ).toBeNull();
    await fireEvent.click(within(stages).getByRole('button', { name: 'Change Usage' }));

    await waitFor(() => expect(step).toHaveBeenCalledWith('edit', {}));
    await waitFor(() => expect(screen.getByLabelText(/^Usage/)).toHaveFocus());
  });

  it('names the act of a finding in German, and by the way to the settings where the field is unknown (review H5)', () => {
    speak('de');
    const state = scenarioState('harness.verify-profile');
    arrange({
      ...state,
      verification: {
        stages: { launch: 'failed', usage: 'failed' },
        findings: [
          { stage: 'usage', finding: 'no cache figures', field: 'usage', fix: 'name the field' },
          { stage: 'launch', finding: 'no answer', field: 'unheard_of' },
        ],
      },
    });

    render(OnboardingView);

    const stages = screen.getByTestId('verify-stages');
    expect(within(stages).getByRole('button', { name: 'Verbrauch ändern' })).toBeInTheDocument();
    expect(
      within(stages).getByRole('button', { name: 'Diese Einstellungen bearbeiten' }),
    ).toBeInTheDocument();
  });

  it('shows every finding of a stage (review H5)', () => {
    const state = scenarioState('harness.verify-profile');
    arrange({
      ...state,
      verification: {
        stages: { launch: 'failed' },
        findings: [
          { stage: 'launch', finding: 'no answer in 30 s', field: 'arguments' },
          { stage: 'launch', finding: 'the output was not JSON', field: 'output' },
          { stage: 'launch', finding: 'the output was cut', field: 'output' },
        ],
      },
    });

    render(OnboardingView);

    const launch = within(screen.getByTestId('verify-stages')).getByRole('listitem');
    expect(launch).toHaveTextContent('no answer in 30 s');
    expect(launch).toHaveTextContent('the output was not JSON');
    expect(launch).toHaveTextContent('the output was cut');
    expect(
      within(launch)
        .getAllByRole('button')
        .map((button) => button.textContent?.trim()),
    ).toEqual(['Change Arguments', 'Change Output', 'Change Output']);
  });

  it('shows a stage that runs as running, not as not run (review H5)', () => {
    const state = scenarioState('harness.verify-profile');
    arrange({
      ...state,
      verification: { stages: { identity: 'passed', launch: 'running', detection: 'pending' } },
    });

    render(OnboardingView);

    const stages = within(screen.getByTestId('verify-stages')).getAllByRole('listitem');
    expect(stages[1].dataset.result).toBe('running');
    expect(stages[1]).toHaveTextContent('running');
    expect(stages[1]).not.toHaveTextContent('not run');
    expect(stages[2]).toHaveTextContent('not run');
  });

  it.each([
    ['no verification', { verification: undefined }],
    ['a verification without stages', { verification: {} }],
    ['a verification that is no object', { verification: 'pending' }],
  ])('shows the wait and fills no act with %s (review H5)', (_name, over) => {
    arrange(scenarioState('harness.verify-profile', over));

    render(OnboardingView);

    expect(within(screen.getByTestId('verify-stages')).queryAllByRole('listitem')).toHaveLength(0);
    expect(screen.getByRole('status', { name: 'Working …' })).toBeInTheDocument();
    expect(screen.getByText(/You can leave this page/)).toBeInTheDocument();
    expect(filledActs()).toEqual([]);
  });

  it('forgets the field a finding asked for when the step back to the settings is refused (review H14)', async () => {
    arrange(scenarioState('harness.verify-profile'));
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('refused'));
    render(OnboardingView);

    await fireEvent.click(
      within(screen.getByTestId('verify-stages')).getByRole('button', { name: 'Change Usage' }),
    );

    // The refusal is shown, and the screen has run again with it; the word is read once, since
    // reading takes it.
    await screen.findByRole('alert');
    await tick();
    expect(takeAskedHarnessAddField()).toBeNull();
  });

  it('fills the way to the settings once a stage failed, and no act while it still runs (WR2-017)', () => {
    const failed = scenarioState('harness.verify-profile');
    arrange(failed);
    const { unmount } = render(OnboardingView);

    expect(filledActs().map((button) => button.textContent?.trim())).toEqual([
      'Edit these settings',
    ]);
    unmount();

    arrange({
      ...failed,
      verification: { stages: { identity: 'passed', launch: 'running', detection: 'pending' } },
    });
    render(OnboardingView);

    expect(filledActs()).toEqual([]);
    expect(screen.getByRole('button', { name: 'Edit these settings' })).toBeInTheDocument();
  });
});

describe('the default among the harnesses (WR2-185, WC-172)', () => {
  it('has one column "default" with one round button per ticked row, and no second word in the row', async () => {
    arrange(scenarioState('harness.choose'));

    render(OnboardingView);

    expect(screen.getByTestId('harness-default-heading')).toHaveTextContent('default');
    const radios = screen.getAllByRole('radio');
    expect(radios.map((radio) => radio.getAttribute('data-testid'))).toEqual([
      'harness-default-claude',
      'harness-default-opencode',
    ]);
    expect(screen.getByRole('radio', { name: 'default Claude Code' })).toBeChecked();
    expect(screen.getByRole('radio', { name: 'default OpenCode' })).not.toBeChecked();
    expect(screen.queryByText('Default')).toBeNull();

    await fireEvent.click(screen.getByTestId('harness-toggle-opencode'));

    expect(screen.queryByTestId('harness-default-opencode')).toBeNull();
  });

  it('makes the first ticked row the default when the default is unticked, and says so', async () => {
    arrange(scenarioState('harness.choose'));

    render(OnboardingView);

    expect(screen.getByTestId('harness-new-default').textContent?.trim()).toBe('');
    await fireEvent.click(screen.getByTestId('harness-toggle-claude'));

    expect(screen.getByTestId('harness-new-default')).toHaveAttribute('role', 'status');
    expect(screen.getByTestId('harness-new-default')).toHaveTextContent(
      'OpenCode is now the default.',
    );
    expect(screen.getByTestId('harness-default-opencode')).toBeChecked();
    expect(screen.getByTestId('harness-check')).toHaveTextContent(
      'Check 1 harness, OpenCode the default',
    );
  });
});

describe('a harness that failed its check', () => {
  it('heads harness.probe-failed with what happened and keeps no stale sentence (WR2-188)', () => {
    arrange(scenarioState('harness.probe-failed'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'No harness passed its check',
    );
    expect(screen.queryByText(/could not be checked/)).toBeNull();
    expect(screen.queryByText(/Checking 2 harnesses/)).toBeNull();
  });

  it('sets only a command in command type on harness.probe-failed (WR2-188)', () => {
    arrange(scenarioState('harness.probe-failed'));

    render(OnboardingView);

    const sentence = screen.getByText('install a version in 1.5 - 1.x, then check again');
    expect(sentence).not.toHaveClass('mono');
    expect(sentence.closest('code')).toBeNull();
    expect(screen.getByText('claude login').tagName).toBe('CODE');
  });

  it('gives the command of harness.probe-failed Copy and says where it runs (WR2-186)', () => {
    arrange(scenarioState('harness.probe-failed'));

    render(OnboardingView);

    const command = screen.getByTestId('probe-command-claude');
    expect(command).toHaveTextContent('Run this in a terminal of this machine:');
    expect(within(command).getByRole('button', { name: 'Copy claude login' })).toBeInTheDocument();
    expect(screen.queryByTestId('probe-command-opencode')).toBeNull();
  });

  it('gives the command of harness.blocked Copy and says where it runs (WR2-186)', () => {
    arrange(scenarioState('harness.blocked'));

    render(OnboardingView);

    const command = screen.getByTestId('harness-command');
    expect(command).toHaveTextContent('Run this in a terminal of this machine:');
    expect(
      within(command).getByRole('button', { name: 'Copy opencode auth login' }),
    ).toBeInTheDocument();
    expect(screen.getAllByText('opencode auth login')).toHaveLength(1);
  });

  it('says in German where the command runs (WR2-186)', () => {
    speak('de');
    arrange(scenarioState('harness.blocked'));

    render(OnboardingView);

    expect(screen.getByTestId('harness-command')).toHaveTextContent(
      'Führe das in einem Terminal dieser Maschine aus:',
    );
  });

  it('fills Check again where no harness was found (WR2-189)', () => {
    arrange(scenarioState('harness.none'));

    render(OnboardingView);

    expect(filledActs().map((button) => button.textContent?.trim())).toEqual(['Check again']);
    expect(
      screen.getByRole('button', { name: 'Add a harness that is not listed' }),
    ).not.toHaveClass('btn--primary');
  });
});

describe('the confirmation of the harnesses (harness.confirm, harness.add-confirm)', () => {
  it('lists the chosen harnesses by name with what is served, never by the wire id (WR2-190, WC-189)', () => {
    arrange(scenarioState('harness.confirm'));

    render(OnboardingView);

    const rows = within(screen.getByTestId('harness-confirm-list')).getAllByTestId(
      /^harness-confirm-row-/,
    );
    expect(rows).toHaveLength(2);
    expect(rows[0]).toHaveTextContent('Claude Code');
    expect(rows[0]).toHaveTextContent('default');
    expect(rows[0]).toHaveTextContent(/Path\s*\/Users\/oliver\/\.local\/bin\/claude/);
    expect(rows[0]).toHaveTextContent(/Version\s*2\.4\.1/);
    expect(rows[0]).toHaveTextContent(/SHA-256\s*9f2c…41ab/);
    expect(rows[0]).toHaveTextContent(/Tokens\s*usage complete/);
    expect(rows[1]).toHaveTextContent('OpenCode');
    expect(rows[1]).not.toHaveTextContent('default');
    expect(screen.queryByText('claude')).toBeNull();
    expect(screen.queryByText(/^Default:/)).toBeNull();
  });

  it('shows a digest in full on request (WR2-190)', async () => {
    arrange(scenarioState('harness.confirm'));
    render(OnboardingView);
    const row = screen.getByTestId('harness-confirm-row-claude');

    const full = '9f2c7d1e0b6a4c58a3e1f09d2b7c6e5a4d3c2b1a0f9e8d7c6b5a4938271641ab';
    // A disclosure that stays and is named with its row, so the focus keeps its place.
    const show = within(row).getByRole('button', {
      name: 'Show the SHA-256 of Claude Code in full',
    });
    expect(show).toHaveTextContent('Show in full');
    expect(show).toHaveAttribute('aria-expanded', 'false');
    show.focus();
    await fireEvent.click(show);

    expect(row).toHaveTextContent(full);
    expect(show).toBeInTheDocument();
    expect(show).toHaveFocus();
    expect(show).toHaveAttribute('aria-expanded', 'true');
    expect(document.getElementById(show.getAttribute('aria-controls') ?? '')).toHaveTextContent(
      full,
    );
    expect(
      screen.getByRole('button', { name: 'Show the SHA-256 of OpenCode in full' }),
    ).toHaveAttribute('aria-expanded', 'false');

    await fireEvent.click(show);

    expect(row).not.toHaveTextContent(full);
    expect(row).toHaveTextContent('9f2c…41ab');
    expect(show).toHaveAttribute('aria-expanded', 'false');
  });

  it('names the number and the default on the act (WR2-190)', async () => {
    arrange(scenarioState('harness.confirm'));
    const step = stepSpy();

    render(OnboardingView);

    expect(filledActs().map((button) => button.textContent?.trim())).toEqual([
      'Enrol 2 harnesses, Claude Code the default',
    ]);
    await fireEvent.click(filledActs()[0]);
    await waitFor(() => expect(step).toHaveBeenCalledWith('confirm', {}));
  });

  it('names the default by its name where the state lists no harness (WC-189)', () => {
    const { harnesses: _harnesses, ...bare } = scenarioState('harness.confirm');
    arrange({
      ...(bare as OnboardingState),
      default: 'claude',
    });

    render(OnboardingView);

    expect(screen.queryByText('claude')).toBeNull();
    expect(screen.getByRole('button', { name: 'Enrol them' })).toBeInTheDocument();
  });

  it('shows what is installed with the profile of a verified harness (WR2-192)', () => {
    arrange(scenarioState('harness.add-confirm'));

    render(OnboardingView);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Install the profile of Aider',
    );
    expect(screen.getByText('The verified profile is installed for this machine:')).toBeVisible();
    const row = screen.getByTestId('harness-confirm-row-aider');
    expect(row).toHaveTextContent(/Id\s*aider/);
    expect(row).toHaveTextContent(/Profile\s*~\/\.plan-marshall-mcp\/profiles\/aider\.json/);
    expect(row).toHaveTextContent(/Workers\s*can run workers/);
    expect(row).toHaveTextContent(/Tokens\s*usage partly reported/);
    expect(filledActs().map((button) => button.textContent?.trim())).toEqual(['Install it']);
  });
});

describe('the look of the harness screens', () => {
  const views = path.resolve(__dirname);
  const choiceCss = withoutComments(
    fs.readFileSync(path.resolve(views, '../../styles/choice-screen.css'), 'utf-8'),
  );
  const harnessChoiceCss = stylesheetOf(path.resolve(views, '../components/HarnessChoice.svelte'));
  const screensCss = withoutComments(
    fs.readFileSync(path.resolve(views, 'onboarding/screens.css'), 'utf-8'),
  );

  it('keeps the reason of a greyed row in the secondary text colour, and greys only the box and the name (WR2-201)', () => {
    arrange(scenarioState('harness.choose'));
    render(OnboardingView);

    const row = screen.getByTestId('harness-toggle-codex').closest('li') as HTMLElement;
    const reason = within(row).getByText('cannot run workers');
    expect(reason).toHaveClass('harness-row__reason');
    expect(row).not.toHaveClass('choice-screen__row--disabled');
    expect(ruleOf(harnessChoiceCss, '.harness-row__reason')).toMatch(
      /color:\s*var\(--color-text-secondary\)/,
    );
    expect(ruleOf(harnessChoiceCss, '.harness-row__reason')).not.toMatch(/opacity/);
    // What is greyed is named: the name and the sign, never the row.
    expect(harnessChoiceCss).toMatch(/\.harness-row--off\s+\.choice-screen__row-title/);
    expect(harnessChoiceCss).not.toMatch(/\.harness-row--off\s*\{[^}]*opacity/);
    expect(choiceCss).toContain('.choice-screen__row--disabled');
  });

  /** Every rule of the setup's stylesheets: the shared ones, each screen's and each component's. */
  const allRules = [
    path.resolve(views, 'onboarding/screens.css'),
    path.resolve(views, '../../styles/choice-screen.css'),
  ]
    .map((file) => withoutComments(fs.readFileSync(file, 'utf-8')))
    .concat(
      [path.resolve(views, 'onboarding'), path.resolve(views, '../components')].flatMap((folder) =>
        fs
          .readdirSync(folder)
          .filter((name) => name.endsWith('.svelte'))
          .map((name) => stylesheetOf(path.resolve(folder, name))),
      ),
    )
    .flatMap((css) => [...css.matchAll(/([^{}]+)\{([^{}]*)\}/g)])
    .map((rule) => ({ selectors: rule[1].split(','), declarations: rule[2] }));

  /**
   * @param element an element
   * @returns the classes of the element whose own rule draws a line at its lower edge
   */
  function linesBelow(element: Element): string[] {
    return [...element.classList].filter((name) =>
      allRules.some(
        (rule) =>
          /(^|;)\s*border(-block-end|-bottom)?\s*:\s*[1-9]/.test(rule.declarations) &&
          rule.selectors.some((selector) => selector.trim().endsWith(`.${name}`)),
      ),
    );
  }

  it.each([
    ['harness.tokens-complete', 'ul.completed-list', ['completed-row']],
    ['harness.tokens-partial', 'ul.completed-list', ['completed-row']],
    ['harness.tokens-not-reported', 'ul.completed-list', ['completed-row']],
    ['harness.blocked', 'dl.detail-list', ['detail-row']],
    ['harness.probe-failed', 'dl.detail-list', ['detail-row']],
    ['harness.none', 'ul.harness-none__install', ['harness-install']],
    ['harness.unknown', 'div.state-card__header', []],
    ['harness.add', 'div.harness-add__status', []],
  ] as const)(
    'draws one line above the acts of %s, the footer’s (WR2-347)',
    (stateId, precedes, ruled) => {
      arrange(scenarioState(stateId));

      render(OnboardingView);

      const footer = screen.getByTestId('wizard-page-footer');
      const before = footer.previousElementSibling as HTMLElement;
      expect(`${before.tagName.toLowerCase()}.${before.classList[0]}`).toBe(precedes);
      // The one line is the footer's own.
      expect(footer).toHaveClass('wizard-page__footer');
      expect(
        ruleOf(
          stylesheetOf(path.resolve(views, '../templates/WizardFooter.svelte')),
          '.wizard-page__footer',
        ),
      ).toMatch(/border-block-start:\s*1px solid var\(--color-border\)/);

      // What ends at the footer's upper edge: the element before it and the last child of each.
      const ending: Element[] = [];
      for (let element: Element | null = before; element; element = element.lastElementChild) {
        ending.push(element);
      }
      const drawn = ending.flatMap((element) =>
        linesBelow(element).map((name) => ({ element, name })),
      );
      expect(drawn.map((line) => line.name)).toEqual(ruled);
      // A line that would stand there belongs to the last row of a list, which leaves it to the
      // footer: the rule that takes it away names exactly that row.
      for (const line of drawn) {
        expect(before).toHaveClass('list-rows');
        expect(line.element).toBe(before.lastElementChild);
        expect(line.element).toHaveClass('list-row');
      }
      if (drawn.length > 0) {
        expect(
          ruleOf(screensCss, '.list-rows:has(+ .wizard-page__footer) > .list-row:last-child'),
        ).toMatch(/^\s*border-block-end:\s*0;\s*$/);
      }
    },
  );
});

describe('the lists of the harness screens (deliverable 10)', () => {
  const screens = path.resolve(__dirname, 'onboarding');
  const sourceOf = (name: string): string => fs.readFileSync(path.resolve(screens, name), 'utf-8');

  it.each(['HarnessNoneScreen.svelte', 'ProbeFailedScreen.svelte', 'TokensScreen.svelte'])(
    'keys every list of %s by the id of its row, never by its index (WC-185)',
    (name) => {
      // An each block is one line; its rows carry the key `keyedRows` gave them.
      const loops = sourceOf(name).match(/\{#each .*\}$/gm) ?? [];

      expect(loops.length).toBeGreaterThan(0);
      for (const loop of loops) {
        expect(loop).toMatch(/ as \{ row: \w+, key \} \(key\)\}$/);
        expect(loop).not.toMatch(/,\s*(idx|index|i)\b/);
      }
    },
  );

  it('keeps the list role of the install hints, which are drawn without bullets (WC-278)', () => {
    arrange(scenarioState('harness.none'));

    render(OnboardingView);

    expect(screen.getByTestId('harness-none-install')).toHaveAttribute('role', 'list');
  });

  it('keeps the list role of the token lines, which are drawn without bullets (WC-278)', () => {
    arrange(scenarioState('harness.tokens-partial'));

    render(OnboardingView);

    expect(screen.getByTestId('token-reporting')).toHaveAttribute('role', 'list');
    expect(within(screen.getByTestId('token-reporting')).getAllByRole('listitem')).toHaveLength(2);
  });

  it('wraps an install hint anywhere and sets the name in the semibold of the scale (WC-279, WC-191)', () => {
    const css = stylesheetOf(path.resolve(screens, 'HarnessNoneScreen.svelte'));

    expect(ruleOf(css, '.harness-install__hint')).toMatch(/overflow-wrap:\s*anywhere/);
    expect(css).not.toMatch(/word-break/);
    expect(ruleOf(css, '.harness-install__name')).toMatch(
      /font-weight:\s*var\(--weight-semibold\)/,
    );
    expect(css).not.toMatch(/font-weight:\s*\d/);
  });
});

describe('the check of the chosen harnesses, a block per harness (harness.probe, PLAN-UI3-27)', () => {
  const probing = {
    harnesses: [
      {
        harness_id: 'claude',
        name: 'Claude Code',
        default: true,
        ready: true,
        checks: [
          { check_id: 'version', result: 'pass' },
          { check_id: 'login', result: 'pass' },
        ],
      },
      {
        harness_id: 'opencode',
        name: 'OpenCode',
        checks: [{ check_id: 'version', result: 'pass' }, { check_id: 'login' }],
      },
    ],
  };

  it('draws one block per harness with its default mark and whether it is ready', () => {
    arrange(scenarioState('harness.probe', probing));

    render(OnboardingView);

    const blocks = screen.getAllByTestId('harness-check');
    expect(blocks).toHaveLength(2);
    expect(blocks[0]).toHaveTextContent('Claude Code');
    expect(within(blocks[0]).getByTestId('harness-check-default')).toHaveTextContent('Default');
    expect(within(blocks[0]).getByTestId('harness-check-state')).toHaveTextContent('ready');
    expect(blocks[1]).toHaveTextContent('OpenCode');
    expect(within(blocks[1]).queryByTestId('harness-check-default')).toBeNull();
    expect(blocks[1]).toHaveAttribute('data-mark', 'running');
  });

  it('draws one line per check, passed in words and the one still running as running', () => {
    arrange(scenarioState('harness.probe', probing));

    render(OnboardingView);

    const [claude, opencode] = screen.getAllByTestId('harness-check');
    const done = within(claude).getAllByTestId('harness-check-line');
    expect(done.map((line) => line.getAttribute('data-mark'))).toEqual(['ok', 'ok']);
    expect(done[0]).toHaveTextContent('the version check');
    expect(done[1]).toHaveTextContent('logged in');
    const open = within(opencode).getAllByTestId('harness-check-line');
    expect(open.map((line) => line.getAttribute('data-mark'))).toEqual(['ok', 'running']);
    expect(open[1]).toHaveTextContent('the login check');
  });

  it('says a failed login in words, and the harness is not ready', () => {
    arrange(
      scenarioState('harness.probe', {
        harnesses: [
          {
            harness_id: 'opencode',
            name: 'OpenCode',
            ready: false,
            checks: [{ check_id: 'login', result: 'fail' }],
          },
        ],
      }),
    );

    render(OnboardingView);

    const block = screen.getByTestId('harness-check');
    expect(within(block).getByTestId('harness-check-state')).toHaveTextContent('not ready');
    expect(within(block).getByTestId('harness-check-line')).toHaveTextContent('not logged in');
    expect(within(block).getByTestId('harness-check-line')).toHaveAttribute('data-mark', 'failed');
    // The line says the result in words already: the mark beside it is not announced a second time.
    expect(within(block).queryByRole('img')).toBeNull();
  });

  it('draws no block where the state names no harness', () => {
    arrange(scenarioState('harness.probe', { harnesses: undefined }));

    render(OnboardingView);

    expect(screen.queryByTestId('harness-check')).toBeNull();
  });
});

describe('the scenario brings the form back with its finding (harness.add, PLAN-UI3-27)', () => {
  it('shows at the field what the failed stage found, as the mock serves it', () => {
    arrange(scenarioState('harness.add@failed'));

    render(OnboardingView);

    const findings = document.querySelectorAll('[aria-invalid="true"]');
    expect(findings).toHaveLength(1);
    expect(document.body).toHaveTextContent(
      'no cache figures were reported · name the field that carries the cache figures',
    );
  });
});
