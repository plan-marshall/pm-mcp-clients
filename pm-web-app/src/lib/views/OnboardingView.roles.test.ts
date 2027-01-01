import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/svelte';
import OnboardingView from './OnboardingView.svelte';
import { resetRoleEditSession } from './onboarding/RolesReview.svelte';
import { runtimeStore } from '../stores/runtime';
import { makeRuntimeState } from '../test/runtimeState';
import { apiClient, type OnboardingState } from '../api/client';
import { scenario } from '../test/scenarioMockFetch';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * Steps ④ and ⑤ of the machine's setup, the models at work and the roles: each case arranges one
 * state, renders the one route, and asserts what a person sees and what the runtime is asked to do.
 */

/**
 * @param stateId the state id of the scenario
 * @param over members the case replaces
 * @param name the scenario to read
 * @returns the state as the view receives it, flat, with the operator envelope beside it
 */
function scenarioState(
  stateId: string,
  over: Record<string, unknown> = {},
  name: 'onboarding' | 'fully-onboarded' = 'onboarding',
): OnboardingState {
  const state = scenario(name).states[stateId];
  if (!state) throw new Error(`The ${name} scenario has no state ${stateId}`);
  const representation = state.representation as { facts?: Record<string, unknown> };
  const links: Record<string, { href: string; next: string }> = {};
  for (const [id, link] of Object.entries(state.links ?? {})) {
    links[id] = { href: link.href ?? '', next: link.next };
  }
  return {
    scope: 'machine',
    state: stateId,
    summary: '',
    ...(representation.facts ?? {}),
    links,
    operator: state.representation,
    completed_steps: 0,
    ...over,
  } as OnboardingState;
}

/** @param state the state the runtime stands in @param isOnboarded whether the machine is set up */
function arrange(state: OnboardingState, isOnboarded = false): void {
  runtimeStore.set(
    makeRuntimeState({
      isOnboarded,
      currentRoute: 'onboarding',
      currentState: state,
      onboarding: state,
    }),
  );
  vi.spyOn(apiClient, 'getOnboardingState').mockResolvedValue(state);
}

/** @param language the language of the page */
function speak(language: 'en' | 'de'): void {
  currentLocale.set(language);
  messagesStore.set(loadMessages(language));
}

/** @returns the sentence under the heading of the roles */
function counts(): HTMLElement {
  return screen.getByTestId('roles-counts');
}

/** @param role the role of the row @returns its row */
function row(role: string): HTMLElement {
  return screen.getByTestId(`role-row-${role}`);
}

/** The models the catalogue allows, as the roles state serves them. */
const ALLOWED = [
  { harness_id: 'claude', model_id: 'opus-5.5' },
  { harness_id: 'claude', model_id: 'sonnet-5.5' },
  { harness_id: 'opencode', model_id: 'qwen-coder-32b' },
];

/** One role on its default, for a state the case writes itself. */
function defaultRole(role: string): Record<string, unknown> {
  return {
    role,
    class: 'write',
    phase: 'execution',
    harness_id: 'claude',
    model_id: 'sonnet-5.5',
    effort: 'medium',
    origin: 'default',
  };
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem('pm_device_secret', 'secret123');
  resetRoleEditSession();
  speak('en');
});

afterEach(() => {
  vi.restoreAllMocks();
  resetRoleEditSession();
});

describe('the sentence over the roles (WR2-197, WR2-199)', () => {
  it('counts what is applied, proposed and open, never "all" while it is not', () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    expect(counts()).toHaveTextContent('The default assignment is applied to 2 of 5 roles.');
    expect(counts()).toHaveTextContent('The steward proposes 2 departures: accept or reject each.');
    expect(counts()).toHaveTextContent('1 role is open.');
    expect(counts()).not.toHaveTextContent('all 5 roles');
  });

  it('says all where every role runs on its default', () => {
    arrange(scenarioState('roles.review', { roles: [defaultRole('plan'), defaultRole('build')] }));
    render(OnboardingView);

    expect(counts()).toHaveTextContent('The default assignment is applied to all 2 roles.');
    expect(counts()).not.toHaveTextContent('departure');
    expect(counts()).not.toHaveTextContent('open');
  });

  it('counts a departure that was accepted, and a role changed by hand', async () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));
    expect(counts()).toHaveTextContent('1 departure is accepted.');
    expect(counts()).toHaveTextContent('The steward proposes 1 departure: accept or reject it.');

    await fireEvent.click(screen.getByTestId('role-departure-accept-refine'));
    expect(counts()).toHaveTextContent('2 departures are accepted.');
    expect(counts()).not.toHaveTextContent('The steward proposes');

    await fireEvent.click(screen.getByTestId('role-change-implement'));
    await fireEvent.change(screen.getByTestId('role-effort-implement'), {
      target: { value: 'high' },
    });
    expect(counts()).toHaveTextContent('The default assignment is applied to 1 of 5 roles.');
    expect(counts()).toHaveTextContent('1 role is changed.');
  });

  it('counts a rejected departure as the default again, and shows the default on its row', async () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);
    expect(row('qgate')).toHaveTextContent('OpenCode · qwen-coder-32b');

    await fireEvent.click(screen.getByTestId('role-departure-reject-qgate'));

    expect(row('qgate')).toHaveTextContent('Claude Code · sonnet-5.5');
    expect(counts()).toHaveTextContent('The default assignment is applied to 3 of 5 roles.');
  });

  it('counts in German', () => {
    speak('de');
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    expect(counts()).toHaveTextContent('Die Vorgabezuweisung wird auf 2 von 5 Rollen angewendet.');
    expect(counts()).toHaveTextContent('Der Steward schlägt 2 Abweichungen vor');
    expect(counts()).toHaveTextContent('1 Rolle ist offen.');
  });
});

describe('the model of a role (WR2-272)', () => {
  it('offers the models allowed for the harness of the row, not a field for any text', async () => {
    arrange(scenarioState('roles.review', { models: ALLOWED }));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-change-implement'));

    const model = screen.getByTestId('role-model-implement');
    expect(model.tagName).toBe('SELECT');
    const offered = within(model)
      .getAllByRole<HTMLOptionElement>('option')
      .filter((option) => option.value !== '')
      .map((option) => option.textContent?.trim());
    expect(offered).toEqual(['opus-5.5', 'sonnet-5.5']);
    expect(model).toHaveValue('sonnet-5.5');
  });

  it('keeps the row open after another harness was chosen, until one of its models is', async () => {
    arrange(scenarioState('roles.review', { models: ALLOWED }));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);
    // The row the scenario leaves open is assigned first, so the act counts this row alone.
    await fireEvent.click(screen.getByTestId('role-change-screener'));
    await fireEvent.change(screen.getByTestId('role-harness-screener'), {
      target: { value: 'claude' },
    });
    await fireEvent.change(screen.getByTestId('role-model-screener'), {
      target: { value: 'sonnet-5.5' },
    });

    await fireEvent.click(screen.getByTestId('role-change-implement'));
    await fireEvent.change(screen.getByTestId('role-harness-implement'), {
      target: { value: 'opencode' },
    });

    expect(screen.getByTestId('role-model-implement')).toHaveValue('');
    expect(row('implement')).toHaveTextContent('Open');
    expect(row('implement')).not.toHaveTextContent('Changed');
    expect(screen.getByTestId('roles-record')).toHaveTextContent('Assign the 1 open role first');

    await fireEvent.change(screen.getByTestId('role-model-implement'), {
      target: { value: 'qwen-coder-32b' },
    });
    expect(row('implement')).toHaveTextContent('Changed');
    await fireEvent.click(screen.getByTestId('roles-record'));

    await waitFor(() => expect(step).toHaveBeenCalled());
    const body = step.mock.calls[0][1] as { roles: Array<Record<string, string>> };
    expect(body.roles).toContainEqual({
      role: 'implement',
      harness_id: 'opencode',
      model_id: 'qwen-coder-32b',
      effort: 'medium',
    });
  });

  it('reads Open, not Changed, for a row with a harness and no model yet', async () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-change-screener'));
    await fireEvent.change(screen.getByTestId('role-harness-screener'), {
      target: { value: 'claude' },
    });

    expect(row('screener')).toHaveTextContent('Open');
    expect(row('screener')).not.toHaveTextContent('Changed');
  });

  it('keeps the text field where the state serves no models', async () => {
    arrange(scenarioState('roles.review', { models: undefined }));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-change-implement'));

    expect(screen.getByTestId('role-model-implement').tagName).toBe('INPUT');
  });

  it('keeps a recorded model the catalogue no longer lists as the row shows it', async () => {
    arrange(
      scenarioState('roles.review', {
        models: ALLOWED,
        roles: [{ ...defaultRole('plan'), model_id: 'haiku-5.5' }],
      }),
    );
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId('role-change-plan'));

    expect(screen.getByTestId('role-model-plan')).toHaveValue('haiku-5.5');
  });
});

describe('the role rows as controls (WC-182, WC-183, WC-184)', () => {
  it('moves the focus into the opened row of a role whose id is no selector (WC-182)', async () => {
    const odd = 'odd"]role\\';
    arrange(scenarioState('roles.review', { roles: [defaultRole(odd)] }));
    render(OnboardingView);

    await fireEvent.click(screen.getByTestId(`role-change-${odd}`));

    await waitFor(() => expect(screen.getByTestId(`role-harness-${odd}`)).toHaveFocus());
  });

  it('finds the field by the row, never by a selector written from the role (WC-182)', () => {
    const source = fs.readFileSync(
      path.resolve(__dirname, 'onboarding/RolesReview.svelte'),
      'utf-8',
    );

    expect(source).not.toContain('document.querySelector');
  });

  it('says whether Change and Advisory are open, each by aria-expanded (WC-183)', async () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);
    const change = screen.getByTestId('role-change-outline');
    const advisory = screen.getByTestId('role-advisory-outline');

    expect(change).toHaveAttribute('aria-expanded', 'false');
    expect(advisory).toHaveAttribute('aria-expanded', 'false');
    expect(advisory).not.toHaveAttribute('aria-pressed');

    await fireEvent.click(change);
    await fireEvent.click(advisory);

    expect(change).toHaveAttribute('aria-expanded', 'true');
    expect(advisory).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('role-advisory-body-outline')).toBeInTheDocument();
  });

  it('keeps the role of a list for the roles of a phase, which are drawn without markers (review, P12)', () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    const lists = screen.getByTestId('roles-screen').querySelectorAll('ul.roles-group__list');
    expect(lists.length).toBeGreaterThan(0);
    for (const list of lists) expect(list).toHaveAttribute('role', 'list');
  });

  // The repair of WC-184 changes when the page computes, not what it shows: the effect wrote the
  // same decisions and drafts one pass after the render that the derivations now give in it, and
  // no pass between the two reaches a test (the DOM is read after the flush). What the effect did
  // is pinned by the two cases after this one, which passed with it and pass without it; that it
  // is gone can only be read from the source.
  it('reconciles no state inside an effect (WC-184)', () => {
    const source = fs.readFileSync(
      path.resolve(__dirname, 'onboarding/RolesReview.svelte'),
      'utf-8',
    );

    expect(source).not.toMatch(/\$effect\s*\(/);
  });

  it('records no decision of a role the state lists no more (WC-184)', async () => {
    const first = scenarioState('roles.review');
    arrange(first);
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));

    const roles = (first.roles as Array<{ role: string }>).filter(
      (role) => role.role !== 'qgate' && role.role !== 'screener',
    );
    const refreshed = { ...first, roles } as OnboardingState;
    runtimeStore.update((store) => ({
      ...store,
      onboarding: refreshed,
      currentState: refreshed as never,
    }));
    await waitFor(() => expect(screen.queryByTestId('role-row-qgate')).toBeNull());
    await fireEvent.click(screen.getByTestId('roles-record'));

    await waitFor(() => expect(step).toHaveBeenCalledWith('accept', {}));
  });

  it('forgets an edit the state carries, so a later change of the state is not undone (WC-184)', async () => {
    const first = scenarioState('roles.review', { roles: [defaultRole('plan')] });
    arrange(first);
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-change-plan'));
    await fireEvent.change(screen.getByTestId('role-effort-plan'), { target: { value: 'high' } });
    expect(row('plan')).toHaveTextContent('Changed');

    const recorded = {
      ...first,
      roles: [{ ...defaultRole('plan'), effort: 'high', origin: 'changed' }],
    } as OnboardingState;
    runtimeStore.update((store) => ({
      ...store,
      onboarding: recorded,
      currentState: recorded as never,
    }));
    await waitFor(() => expect(screen.getByTestId('role-effort-plan')).toHaveValue('high'));

    const elsewhere = {
      ...first,
      roles: [{ ...defaultRole('plan'), effort: 'low', origin: 'changed' }],
    } as OnboardingState;
    runtimeStore.update((store) => ({
      ...store,
      onboarding: elsewhere,
      currentState: elsewhere as never,
    }));

    await waitFor(() => expect(screen.getByTestId('role-effort-plan')).toHaveValue('low'));
  });
});

describe('the models are listed and the steward advises (WR2-195)', () => {
  it.each(['catalogue.models', 'catalogue.advise'])(
    'shows in %s one line per enrolled harness with what its probe found',
    (stateId) => {
      arrange(scenarioState(stateId));
      render(OnboardingView);

      const lines = within(screen.getByTestId('working-items'))
        .getAllByRole('listitem')
        .map((line) => line.textContent?.replace(/\s+/g, ' ').trim());
      expect(lines).toEqual(['Claude Code 2 models', 'OpenCode cannot list its models']);
    },
  );

  it('says in German what each harness lists', () => {
    speak('de');
    arrange(scenarioState('catalogue.models'));
    render(OnboardingView);

    const list = screen.getByTestId('working-items');
    expect(list).toHaveTextContent('2 Modelle');
    expect(list).toHaveTextContent('kann seine Modelle nicht auflisten');
  });

  it('shows the steward at work with harness, model and tokens under the lines', () => {
    arrange(scenarioState('catalogue.advise'));
    render(OnboardingView);

    expect(screen.getByTestId('waiting-mark')).toHaveTextContent(
      'steward is working on Claude Code · sonnet-5.5',
    );
    expect(screen.getByText('about 50 k tokens')).toBeInTheDocument();
  });

  it('draws no line for a state that names no harness', () => {
    arrange(scenarioState('catalogue.models', { harnesses: undefined, models: undefined }));
    render(OnboardingView);

    expect(screen.queryByTestId('working-items')).toBeNull();
  });
});

describe('the steward proposes (WR2-199)', () => {
  it('shows the steward at work, and no act that says it is done', () => {
    arrange(scenarioState('roles.propose'));
    render(OnboardingView);

    expect(screen.getByTestId('waiting-mark')).toHaveTextContent(
      'steward is working on Claude Code · sonnet-5.5',
    );
    expect(screen.queryByRole('button', { name: 'Submitted' })).toBeNull();
    expect(screen.getByTestId('working-leave-note')).toBeInTheDocument();
  });

  it('says the departures where they are decided: marked in the list, counted over it', () => {
    arrange(scenarioState('roles.review'));
    render(OnboardingView);

    expect(counts()).toHaveTextContent('The steward proposes 2 departures: accept or reject each.');
    expect(row('qgate')).toHaveTextContent('Departure from the steward');
    expect(row('qgate')).toHaveTextContent('reads only; a fast model suffices');
    expect(screen.getByTestId('role-departure-accept-qgate')).toBeInTheDocument();
    expect(screen.getByTestId('role-departure-reject-qgate')).toBeInTheDocument();
    // The second departure the proposal names is marked like the first.
    expect(row('refine')).toHaveTextContent('Departure from the steward');
    expect(row('refine')).toHaveTextContent('refine loops back twice as often on sonnet-5.5.');
    expect(screen.getByTestId('role-departure-accept-refine')).toBeInTheDocument();
  });
});

describe('an edit of the roles that the state took in, or that was replaced, is forgotten (PLAN-UI3-27)', () => {
  /** @param state the state a read finds */
  function readFinds(state: OnboardingState): void {
    runtimeStore.update((store) => ({
      ...store,
      onboarding: state,
      currentState: state as never,
    }));
  }

  /** @param effort the effort the one role holds @returns the roles state with it */
  function planAt(effort: string, origin = 'default'): OnboardingState {
    return scenarioState('roles.review', { roles: [{ ...defaultRole('plan'), effort, origin }] });
  }

  /** @param role the role of the row @returns the effort its row shows */
  function effortOf(role: string): string {
    return row(role).querySelector('.roles-row__effort')?.textContent?.trim() ?? '';
  }

  /** Sets the effort of the one role to high, by hand. */
  async function setHigh(): Promise<void> {
    await fireEvent.click(screen.getByTestId('role-change-plan'));
    await fireEvent.change(screen.getByTestId('role-effort-plan'), { target: { value: 'high' } });
    expect(row('plan')).toHaveTextContent('Changed');
  }

  it('shows the state’s value for a role that was saved and then set back elsewhere, and the next save does not name it', async () => {
    arrange(planAt('medium'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);
    await setHigh();
    await fireEvent.click(screen.getByTestId('roles-record'));
    await waitFor(() =>
      expect(step).toHaveBeenCalledWith('accept', {
        roles: [{ role: 'plan', harness_id: 'claude', model_id: 'sonnet-5.5', effort: 'high' }],
      }),
    );
    // The record went through: the runtime validates, and the list is gone from the page.
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());

    // The terminal set the role back: the list returns with the value the edit started from.
    readFinds(planAt('medium'));
    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());

    expect(effortOf('plan')).toBe('medium');
    expect(row('plan')).not.toHaveTextContent('Changed');
    expect(counts()).toHaveTextContent('The default assignment is applied to all 1 roles.');
    await fireEvent.click(screen.getByTestId('roles-record'));
    await waitFor(() => expect(step).toHaveBeenLastCalledWith('accept', {}));
    expect(step).toHaveBeenCalledTimes(2);
  });

  it('does not bring an edit back when the state returns to the value it started from while the list is open', async () => {
    arrange(planAt('medium'));
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);
    await setHigh();

    // Recorded elsewhere as the edit has it, then set back: two reads, no act of this browser.
    readFinds(planAt('high', 'changed'));
    await waitFor(() => expect(row('plan')).not.toHaveTextContent('Default'));
    expect(effortOf('plan')).toBe('high');
    readFinds(planAt('medium'));
    await waitFor(() => expect(row('plan')).toHaveTextContent('Default'));

    expect(effortOf('plan')).toBe('medium');

    expect(screen.getByTestId('role-effort-plan')).toHaveValue('medium');
    expect(row('plan')).not.toHaveTextContent('Changed');
    await fireEvent.click(screen.getByTestId('roles-record'));
    await waitFor(() => expect(step).toHaveBeenCalledWith('accept', {}));
  });

  it('keeps the edits when the record comes back refused, with the row marked', async () => {
    arrange(planAt('medium'));
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);
    await setHigh();
    await fireEvent.click(screen.getByTestId('roles-record'));
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());

    readFinds(
      scenarioState('roles.review', {
        roles: [{ ...defaultRole('plan'), validation: 'sonnet-5.5 takes no effort high' }],
      }),
    );
    await waitFor(() => expect(screen.getByTestId('role-validation-plan')).toBeInTheDocument());

    expect(effortOf('plan')).toBe('high');
    expect(row('plan')).toHaveTextContent('Changed');
  });

  it('keeps the edits of a record the runtime refused when the list is left and opened again', async () => {
    arrange(planAt('medium'));
    vi.spyOn(apiClient, 'stepOnboarding').mockRejectedValue(new Error('validation_failed'));
    render(OnboardingView);
    await setHigh();
    await fireEvent.click(screen.getByTestId('roles-record'));
    await screen.findByTestId('onboarding-refusal');

    // The runtime moves elsewhere and comes back to the list: nothing of the edit was recorded.
    readFinds(scenarioState('roles.validate'));
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());
    readFinds(planAt('medium'));
    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());

    expect(effortOf('plan')).toBe('high');
    expect(row('plan')).toHaveTextContent('Changed');
  });

  it('shows a proposal that was asked for twice as undecided, and records no decision on it', async () => {
    // The scenario's list without its open role, so the record can be sent.
    const assigned = (scenarioState('roles.review').roles as Array<{ role: string }>).filter(
      (role) => role.role !== 'screener',
    );
    const proposed = (): OnboardingState => scenarioState('roles.review', { roles: assigned });
    arrange(proposed());
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.propose'));
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));
    expect(screen.getByTestId('role-departure-accept-qgate')).toHaveAttribute(
      'aria-pressed',
      'true',
    );

    // The steward is asked again, and proposes the same departure.
    await fireEvent.click(screen.getByTestId('roles-ask-steward'));
    await waitFor(() => expect(step).toHaveBeenCalledWith('ask_steward', {}));
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());
    readFinds(proposed());
    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());

    expect(screen.getByTestId('role-departure-accept-qgate')).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    expect(counts()).toHaveTextContent('The steward proposes');
    expect(counts()).not.toHaveTextContent('accepted');
    await fireEvent.click(screen.getByTestId('roles-record'));
    await waitFor(() => expect(step).toHaveBeenLastCalledWith('accept', {}));
  });

  it('keeps the edit made by hand after a decision when the steward is asked again, and no decision', async () => {
    const assigned = (scenarioState('roles.review').roles as Array<{ role: string }>).filter(
      (role) => role.role !== 'screener',
    );
    const proposed = (): OnboardingState => scenarioState('roles.review', { roles: assigned });
    arrange(proposed());
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.propose'));
    render(OnboardingView);
    // The departure of refine is accepted (effort high), and its effort is then set to low by hand;
    // the departure of qgate is accepted and left as it is.
    await fireEvent.click(screen.getByTestId('role-departure-accept-refine'));
    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));
    await fireEvent.click(screen.getByTestId('role-change-refine'));
    await fireEvent.change(screen.getByTestId('role-effort-refine'), { target: { value: 'low' } });
    expect(effortOf('refine')).toBe('low');

    await fireEvent.click(screen.getByTestId('roles-ask-steward'));
    await waitFor(() => expect(step).toHaveBeenCalledWith('ask_steward', {}));
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());
    readFinds(proposed());
    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());

    expect(effortOf('refine')).toBe('low');
    expect(row('refine')).toHaveTextContent('Changed');
    expect(screen.getByTestId('role-departure-accept-refine')).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    // The accepted proposal nobody edited is a proposal again, not an edit by hand.
    expect(row('qgate')).toHaveTextContent('Departure from the steward');
    expect(row('qgate')).not.toHaveTextContent('Changed');
  });

  it('labels the way back from the dictation methods of a later run as a step back, not as the way to the settings', () => {
    arrange(scenarioState('roles.speech'), true);

    render(OnboardingView);

    expect(screen.getByTestId('speech-back')).toHaveTextContent(/^Back$/);
    // The way to the settings is an act of its own beside it.
    expect(screen.getByRole('button', { name: 'Back to the settings' })).toBe(
      screen.getByTestId('speech-step-out'),
    );
  });

  it('keeps a decision across the choice of the dictation methods', async () => {
    arrange(scenarioState('roles.review'));
    vi.spyOn(apiClient, 'stepOnboarding').mockResolvedValue(scenarioState('roles.speech'));
    render(OnboardingView);
    await fireEvent.click(screen.getByTestId('role-departure-accept-qgate'));

    await fireEvent.click(screen.getByTestId('speech-choose'));
    await waitFor(() => expect(screen.queryByTestId('roles-screen')).toBeNull());
    readFinds(scenarioState('roles.review'));
    await waitFor(() => expect(screen.getByTestId('roles-screen')).toBeInTheDocument());

    expect(screen.getByTestId('role-departure-accept-qgate')).toHaveAttribute(
      'aria-pressed',
      'true',
    );
  });
});

describe('the record act of the roles says what it does (PLAN-UI3-27)', () => {
  /**
   * @param key the later run's state as the scenario keys it
   * @param over members the case replaces
   * @returns the state under the id the mock serves it by
   */
  function laterRun(key: string, over: Record<string, unknown> = {}): OnboardingState {
    return scenarioState(key, { state: 'roles.review', ...over });
  }

  it('does not say Use the defaults in a later run whose roles are recorded as changed', async () => {
    arrange(
      laterRun('roles.review@later', {
        roles: [
          { ...defaultRole('plan'), effort: 'high', origin: 'changed' },
          defaultRole('build'),
        ],
      }),
      true,
    );
    const step = vi
      .spyOn(apiClient, 'stepOnboarding')
      .mockResolvedValue(scenarioState('roles.validate'));
    render(OnboardingView);

    const act = screen.getByTestId('roles-record');
    expect(act).not.toHaveTextContent('Use the defaults');
    expect(act).toHaveTextContent('Save 2 roles');
    // The sentence over the list counts them, in a later run as in the first.
    expect(counts()).toHaveTextContent('The default assignment is applied to 1 of 2 roles.');
    expect(counts()).toHaveTextContent('1 role is changed.');
    await fireEvent.click(act);
    await waitFor(() => expect(step).toHaveBeenCalledWith('set', {}));
  });

  it('does not say Use the defaults while a departure of the steward stands open', () => {
    arrange(laterRun('roles.review@later-proposed'), true);
    render(OnboardingView);

    expect(counts()).toHaveTextContent('The steward proposes 1 departure: accept or reject it.');
    expect(screen.getByTestId('roles-record')).not.toHaveTextContent('Use the defaults');
  });

  it('says Use the defaults where every role runs on its default and nothing was changed', () => {
    arrange(laterRun('roles.review@later', { roles: [defaultRole('plan')] }), true);
    render(OnboardingView);

    expect(counts()).toHaveTextContent('The default assignment is applied to all 1 roles.');
    expect(screen.getByTestId('roles-record')).toHaveTextContent('Use the defaults');
  });
});
