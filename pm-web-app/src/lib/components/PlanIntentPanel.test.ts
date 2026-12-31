import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import path from 'node:path';
import { render, screen, fireEvent, within } from '@testing-library/svelte';
import PlanIntentPanel from './PlanIntentPanel.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import { apiClient, type PlanIntentRecord } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * `PlanIntentPanel` (design `intent-and-outline.adoc#intent`): the plan's intent in the record's own
 * order — the head with the counts by verdict, the criteria with their verdict as a `StatusLabel`,
 * the non-goals by their own `NG-n` ids, the choices grouped by who made them, and the open
 * questions and deferred items. Every record text is shown as text, never as HTML.
 *
 * The panel draws the record the plan view hands it; it reads nothing itself. No case asserts vote
 * support: `readPlanIntent` builds the record from named members, so a vote member cannot reach the
 * panel, and the design states the contract carries none (`intent-and-outline.adoc:252`).
 */

/** @param locale the language the catalogue is loaded in */
function useCatalogue(locale: 'en' | 'de' = 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/**
 * @param overrides the members this case changes
 * @returns a plan intent record with every member of the contract
 */
function intent(overrides: Partial<PlanIntentRecord> = {}): PlanIntentRecord {
  return {
    plan_id: 'fix-relay',
    revision: 3,
    goal: 'Make the relay reconnect without losing queued events.',
    criteria: [
      {
        id: 'AC-001',
        text: 'When a relay connection drops, the relay shall reconnect within five seconds.',
        satisfies: [1],
        status: 'met',
      },
      {
        id: 'AC-002',
        text: 'While the relay reconnects, the queue shall keep every accepted event.',
        satisfies: [2],
        status: 'not_met',
        status_reason: 'The compatibility test still fails for the legacy event shape.',
      },
      {
        id: 'AC-003',
        text: 'The relay shall report the number of reconnects it performed.',
        satisfies: [1],
        status: 'not_verified',
        status_reason: 'The harness cannot observe the reconnect counter.',
      },
      {
        id: 'AC-004',
        text: 'The old relay endpoint shall keep serving existing clients.',
        satisfies: [],
      },
    ],
    non_goals: [
      { id: 'NG-3', text: 'Do not change the queue format.' },
      { id: 'NG-1', text: 'Do not add a second relay per machine.' },
      { id: 'NG-12', text: 'Do not raise the backoff ceiling.' },
    ],
    decisions: [
      {
        id: 'DC-001',
        text: 'Retry with exponential backoff.',
        decider: 'operator',
        options_weighed: ['fixed interval', 'exponential backoff'],
        question_id: 'Q-007',
        adr: { adr_id: 'ADR-0001', relation: 'follows' },
      },
      {
        id: 'DC-002',
        text: 'The quorum set the backoff ceiling at five minutes.',
        decider: 'quorum',
        options_weighed: ['30 seconds', '5 minutes'],
        question_id: 'Q-008',
      },
      {
        id: 'DC-003',
        text: 'The transport stays HTTP/2.',
        decider: 'role',
        options_weighed: ['HTTP/1.1', 'HTTP/2'],
      },
      {
        id: 'DC-004',
        text: 'The existing queue already persists each accepted event.',
        decider: 'fact',
        options_weighed: [],
        evidence: 'pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java',
      },
      {
        id: 'DC-005',
        text: 'The reconnect count leaves the status resource for now.',
        decider: 'operator',
        options_weighed: ['keep the count', 'leave it out'],
        question_id: 'Q-009',
        adr: { adr_id: 'ADR-0002', relation: 'contradicts' },
      },
    ],
    open_questions: ['Does the relay need IPv6 support?'],
    deferred: [
      {
        id: 'DF-001',
        text: 'Add reconnect metrics to the status resource.',
        reason: "No metrics endpoint is in this plan's scope.",
      },
    ],
    ...overrides,
  };
}

/**
 * Renders the panel against a record it is given. The client's reads are watched, never served:
 * the panel draws the record and reads nothing.
 *
 * @param record the record the plan view hands the panel
 * @param props further props of the case
 * @returns the render result
 */
function renderPanel(record: PlanIntentRecord | null, props: Record<string, unknown> = {}) {
  vi.spyOn(apiClient, 'getPlanIntent').mockRejectedValue(new Error('the panel must not read'));
  vi.spyOn(apiClient, 'getPlanOutline').mockRejectedValue(new Error('the panel must not read'));
  vi.spyOn(apiClient, 'subscribeEvents').mockReturnValue(() => {});
  return render(PlanIntentPanel, {
    props: { planId: 'fix-relay', record, deliverables: [], ...props },
  });
}

describe('PlanIntentPanel', () => {
  beforeEach(() => {
    localStorage.clear();
    useCatalogue();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('draws the head with the plan, the revision, the goal and the counts by verdict', () => {
    renderPanel(intent());

    expect(screen.getByTestId('intent-head')).toHaveTextContent('Intent · fix-relay · revision 3');
    expect(screen.getByTestId('intent-goal')).toHaveTextContent(
      'Make the relay reconnect without losing queued events.',
    );
    expect(screen.getByTestId('intent-counts')).toHaveTextContent(
      '4 criteria · 1 met · 1 not met · 1 not verified · 1 not reviewed',
    );
  });

  it('draws the given record without reading it', () => {
    renderPanel(intent());

    expect(screen.getByTestId('intent-head')).toBeInTheDocument();
    expect(apiClient.getPlanIntent).not.toHaveBeenCalled();
    expect(apiClient.getPlanOutline).not.toHaveBeenCalled();
    expect(apiClient.subscribeEvents).not.toHaveBeenCalled();
  });

  it('shows not reviewed yet for a criterion the self-review has not judged', () => {
    renderPanel(
      intent({
        criteria: [
          {
            id: 'AC-001',
            text: 'When a relay connection drops, the relay shall reconnect within five seconds.',
            satisfies: [1],
          },
        ],
      }),
    );

    expect(screen.getByTestId('intent-counts')).toHaveTextContent('not reviewed yet');
    expect(screen.getByTestId('criterion-verdict-AC-001')).toHaveTextContent('not reviewed yet');
    expect(
      screen.getByTestId('criterion-verdict-AC-001').querySelector('.status-label'),
    ).toHaveClass('status-label--neutral');
  });

  it('draws each verdict as its StatusLabel state and tone, not_verified neutral', () => {
    const { container } = renderPanel(intent());

    const met = within(container).getByTestId('criterion-verdict-AC-001');
    expect(met).toHaveTextContent('met');
    expect(met.querySelector('.status-label')).toHaveClass('status-label--success');

    const notMet = within(container).getByTestId('criterion-verdict-AC-002');
    expect(notMet).toHaveTextContent('not met');
    expect(notMet.querySelector('.status-label')).toHaveClass('status-label--danger');

    const notVerified = within(container).getByTestId('criterion-verdict-AC-003');
    expect(notVerified).toHaveTextContent('not verified');
    expect(notVerified.querySelector('.status-label')).toHaveClass('status-label--neutral');
    expect(notVerified.querySelector('.status-label')).not.toHaveClass('status-label--attention');

    const notReviewed = within(container).getByTestId('criterion-verdict-AC-004');
    expect(notReviewed).toHaveTextContent('not reviewed yet');
    expect(notReviewed.querySelector('.status-label')).toHaveClass('status-label--neutral');
  });

  it('keeps a not_met and a not_verified reason one expansion away', async () => {
    renderPanel(intent());

    expect(screen.queryByText(/The compatibility test still fails/)).toBeNull();
    expect(screen.queryByText(/The harness cannot observe/)).toBeNull();

    await fireEvent.click(screen.getByTestId('criterion-reason-AC-002'));
    await fireEvent.click(screen.getByTestId('criterion-reason-AC-003'));

    expect(screen.getByTestId('criterion-reason-text-AC-002')).toHaveTextContent(
      'Reason: The compatibility test still fails for the legacy event shape.',
    );
    expect(screen.getByTestId('criterion-reason-text-AC-003')).toHaveTextContent(
      'Reason: The harness cannot observe the reconnect counter.',
    );
  });

  it('says no deliverable yet for a criterion without one, and names the ones that satisfy it', () => {
    renderPanel(intent());

    expect(screen.getByTestId('criterion-deliverables-AC-001')).toHaveTextContent('satisfied by 1');
    expect(screen.getByTestId('criterion-deliverables-AC-004')).toHaveTextContent(
      'no deliverable yet',
    );
  });

  it('shows the non-goals by the record ids, out of sequence as given', () => {
    renderPanel(intent());

    const ids = screen
      .getAllByTestId(/^non-goal-/)
      .map((item) => item.getAttribute('data-non-goal-id'));

    expect(ids).toEqual(['NG-3', 'NG-1', 'NG-12']);
    expect(screen.getByTestId('non-goal-NG-1')).toHaveTextContent(
      'Do not add a second relay per machine.',
    );
  });

  it('says no non-goal is stated where the record carries none', () => {
    renderPanel(intent({ non_goals: [] }));

    expect(screen.getByTestId('intent-non-goals-none')).toHaveTextContent('none stated');
    expect(screen.queryAllByTestId(/^non-goal-/)).toEqual([]);
  });

  it('says none stated in every other empty section too (WR2-088)', () => {
    renderPanel(intent({ decisions: [], open_questions: [], deferred: [] }));

    expect(screen.getByTestId('intent-choices-none')).toHaveTextContent('none stated');
    expect(screen.getByTestId('intent-open-questions-none')).toHaveTextContent('none stated');
    expect(screen.getByTestId('intent-deferred-none')).toHaveTextContent('none stated');
  });

  it('puts a comma and a space between the deliverables that satisfy a criterion (WR2-307)', () => {
    renderPanel(
      intent({
        criteria: [
          { id: 'AC-001', text: 'A criterion.', satisfies: [1, 2], status: 'met' },
        ],
      }),
      {
        deliverables: [
          {
            number: 1,
            title: 'Reconnect the relay',
            intent_gloss: 'gloss',
            affected_files: [],
            depends_on: [],
            satisfies: ['AC-001'],
          },
          {
            number: 2,
            title: 'Keep the queue durable',
            intent_gloss: 'gloss',
            affected_files: [],
            depends_on: [],
            satisfies: ['AC-001'],
          },
        ],
      },
    );

    expect(screen.getByTestId('criterion-deliverables-AC-001').textContent).toContain(
      '1 · Reconnect the relay, 2 · Keep the queue durable',
    );
  });

  it('aligns every criterion verdict to one right edge (WR2-306)', () => {
    const stylesheet = stylesheetOf(path.resolve(__dirname, 'PlanIntentPanel.svelte'));
    const criterion = styleRulesOf(stylesheet).find(
      (rule) =>
        rule.selector.split(',').map((part) => part.trim()).includes('.intent-criterion') &&
        /grid-template-columns/.test(rule.body),
    );
    const verdict = styleRulesOf(stylesheet).find((rule) =>
      rule.selector.split(',').map((part) => part.trim()).includes('.intent-criterion__verdict'),
    );
    expect(criterion?.body).toMatch(/grid-template-columns:\s*auto minmax\(0, 1fr\)/);
    expect(verdict?.body).toMatch(/grid-column:\s*3;/);
    expect(verdict?.body).toMatch(/justify-self:\s*end;/);
  });

  it('groups the choices the operator and a quorum made first, the role calls apart', () => {
    const { container } = renderPanel(intent());

    const groups = within(container)
      .getAllByTestId(/^choice-group-/)
      .map((group) => group.getAttribute('data-decider'));

    expect(groups).toEqual(['operator', 'quorum', 'role', 'fact']);
    expect(within(container).getByTestId('choice-group-operator')).toHaveTextContent('you decided');
    expect(within(container).getByTestId('choice-group-role')).toHaveTextContent(
      "the model's call",
    );
    expect(within(container).getByTestId('choice-group-role')).toHaveClass(
      'intent-choice-group--own-call',
    );
    expect(within(container).getByTestId('choice-group-operator')).not.toHaveClass(
      'intent-choice-group--own-call',
    );
  });

  it('keeps the weighed options in the record order, the question a step away, and the ADR relation', () => {
    renderPanel(intent());

    expect(screen.getByTestId('choice-options-DC-001')).toHaveTextContent(
      'options weighed: fixed interval, exponential backoff',
    );
    expect(screen.getByTestId('choice-question-DC-001')).toHaveTextContent('answers Q-007');
    expect(screen.getByTestId('choice-question-DC-001').querySelector('a')).toHaveAttribute(
      'href',
      // The decision's own address, across scopes: the plan is the scope the panel knows.
      '/decisions/fix-relay%2FQ-007',
    );
    expect(screen.getByTestId('choice-adr-DC-001')).toHaveTextContent('follows ADR-0001');
    expect(screen.getByTestId('choice-adr-DC-005')).toHaveTextContent('contradicts ADR-0002');
    expect(screen.queryByTestId('choice-question-DC-003')).toBeNull();
  });

  it('shows a fact decision with its evidence as text, never as a link', () => {
    renderPanel(intent());

    const fact = screen.getByTestId('choice-DC-004');
    expect(fact).toHaveTextContent(
      'evidence: pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java',
    );
    expect(fact.querySelector('a')).toBeNull();
  });

  it('shortens an evidence path in its middle, at the slashes (WR2-307)', () => {
    renderPanel(intent());

    const evidence = screen.getByTestId('choice-DC-004').querySelector('.intent-choice__evidence');
    const path = evidence?.querySelector('.path-text');
    expect(path).not.toBeNull();
    expect(path?.querySelector('.path-text__head')).toHaveTextContent(
      'pm-relay/src/main/java/de/planmarshall/relay',
    );
    expect(path?.querySelector('.path-text__name')).toHaveTextContent('/EventQueue.java');
    expect(evidence?.querySelector('a')).toBeNull();
  });

  it('renders control sequences and markup of a record text as text', () => {
    const { container } = renderPanel(
      intent({
        criteria: [
          {
            id: 'AC-001',
            text: 'When a relay drops\u001b[31m the queue <b>shall stay</b>\u001b[0m intact.',
            satisfies: [],
          },
        ],
      }),
    );

    const text = within(container).getByTestId('criterion-text-AC-001');
    expect(text.textContent).toBe('When a relay drops the queue <b>shall stay</b> intact.');
    expect(text.querySelector('b')).toBeNull();
    expect(container.innerHTML).not.toContain('\u001b');
  });

  it('renders the title of a satisfying deliverable as text after the control sequences are gone', () => {
    renderPanel(
      intent({
        criteria: [
          {
            id: 'AC-001',
            text: 'When a relay connection drops, the relay shall reconnect within five seconds.',
            satisfies: [1],
            status: 'met',
          },
        ],
      }),
      {
        deliverables: [
          {
            number: 1,
            title: 'Reconnect\u001b[31m the relay <b>now</b>\u001b[0m',
            intent_gloss: 'gloss',
            affected_files: [],
            depends_on: [],
            satisfies: ['AC-001'],
          },
        ],
      },
    );

    const satisfied = screen.getByTestId('criterion-deliverables-AC-001');
    expect(satisfied.textContent?.replace(/\s+/g, ' ')).toBe(
      'satisfied by 1 · Reconnect the relay <b>now</b>',
    );
    expect(satisfied.querySelector('b')).toBeNull();
  });

  it('renders a record without criteria without failing', () => {
    renderPanel(intent({ criteria: [] }));

    expect(screen.getByTestId('intent-counts')).toHaveTextContent('not reviewed yet');
    expect(screen.queryAllByTestId(/^criterion-AC-/)).toEqual([]);
  });

  it('says refine has not written the record yet when the plan view hands none', () => {
    renderPanel(null);

    expect(screen.getByTestId('plan-intent-panel')).toHaveTextContent(
      'Refine has not written the intent yet.',
    );
  });

  it('keeps an expanded reason open when the record prop changes to a new revision', async () => {
    const { rerender } = renderPanel(intent());
    await fireEvent.click(screen.getByTestId('criterion-reason-AC-002'));
    expect(screen.getByTestId('criterion-reason-text-AC-002')).toBeInTheDocument();

    await rerender({ planId: 'fix-relay', record: intent({ revision: 4 }), deliverables: [] });

    // The operator's expansion is theirs: a new record prop does not remount the panel.
    expect(screen.getByTestId('intent-head')).toHaveTextContent('revision 4');
    expect(screen.getByTestId('criterion-reason-text-AC-002')).toBeInTheDocument();
  });

  it('names the reason toggle with its verdict and its criterion', async () => {
    renderPanel(intent());

    const toggle = screen.getByRole('button', { name: 'not met: the reason for AC-002' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    await fireEvent.click(toggle);

    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    // With no prefix the ids are the plan view's own.
    expect(toggle).toHaveAttribute('aria-controls', 'criterion-reason-AC-002');
    expect(document.getElementById('criterion-reason-AC-002')).toHaveTextContent(
      'The compatibility test still fails',
    );
  });

  it('prefixes the ids it names when a page draws it more than once', async () => {
    renderPanel(intent(), { idPrefix: 'theme-' });

    const toggle = screen.getByTestId('criterion-reason-AC-002');
    await fireEvent.click(toggle);

    expect(toggle).toHaveAttribute('aria-controls', 'theme-criterion-reason-AC-002');
    expect(document.getElementById('theme-criterion-reason-AC-002')).toHaveTextContent(
      'The compatibility test still fails',
    );
    expect(document.getElementById('theme-criterion-AC-002')).not.toBeNull();
  });

  it('takes the shared list row separation for every list (D7)', () => {
    const { container } = renderPanel(intent());

    for (const selector of [
      '.intent-criteria',
      '.intent-non-goals',
      '.intent-choices',
      '.intent-open-questions',
      '.intent-deferred',
    ]) {
      const list = container.querySelector(selector);
      expect(list, selector).toHaveClass('list-rows');
      expect(list?.querySelector('li'), selector).toHaveClass('list-row');
    }

    const sheet = stylesheetOf(path.resolve(__dirname, 'PlanIntentPanel.svelte'));
    for (const selector of [
      '.intent-criterion',
      '.intent-non-goal',
      '.intent-choice',
      '.intent-open-question',
      '.intent-deferred__item',
    ]) {
      const body = styleRulesOf(sheet)
        .filter((rule) => rule.selector.split(',').map((part) => part.trim()).includes(selector))
        .map((rule) => rule.body)
        .join('\n');
      expect(body, selector).toContain('border-block-end: 1px solid var(--color-border)');
    }
  });
});
