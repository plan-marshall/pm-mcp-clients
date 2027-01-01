import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';
import { render, screen, within } from '@testing-library/svelte';
import BuilderCheckList from './BuilderCheckList.svelte';
import { stylesheetOf } from '../test/stylesheet';
import { styleRulesOf } from '../../test/templateStyle';
import type { BuilderCheckRecord } from '../api/client';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * `BuilderCheckList` (design `intent-and-outline.adoc#builder`): the questions a builder would still
 * need answered, grouped by who can answer them; the builder's recommendation marked as the
 * builder's and preselecting nothing; each question's resolution; and the check's own state, with a
 * `not_run` shown as evidence with the plan's reason and never as a pass or a hold.
 */

/** @param locale the language the catalogue is loaded in */
function useCatalogue(locale: 'en' | 'de' = 'en'): void {
  currentLocale.set(locale);
  messagesStore.set(loadMessages(locale));
}

/**
 * @param overrides the members this case changes
 * @returns a builder check with one question of each sort and each state
 */
function check(overrides: Partial<BuilderCheckRecord> = {}): BuilderCheckRecord {
  return {
    resolution: 'pending',
    questions: [
      {
        id: 'BQ-001',
        text: 'Which timeout applies when the queue is full during a reconnect?',
        sort: 'operator',
        recommended: true,
        state: 'open',
      },
      {
        id: 'BQ-002',
        text: 'Use the existing retry helper from cui-http.',
        sort: 'minor',
        recommended: false,
        state: 'open',
      },
      {
        id: 'BQ-003',
        text: 'AC-002 answers the event-retention question.',
        sort: 'answered',
        recommended: false,
        state: 'answered',
        answer: 'AC-002',
      },
      {
        id: 'BQ-004',
        text: 'Does the relay need IPv6 support?',
        sort: 'operator',
        recommended: false,
        state: 'deferred',
      },
    ],
    ...overrides,
  };
}

describe('BuilderCheckList', () => {
  beforeEach(() => {
    useCatalogue();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('puts the questions that need the operator first, then the other groups', () => {
    const { container } = render(BuilderCheckList, { props: { check: check() } });

    const groups = within(container)
      .getAllByTestId(/^builder-sort-/)
      .map((group) => group.getAttribute('data-sort'));

    expect(groups).toEqual(['operator', 'answered', 'minor']);
    expect(screen.getByTestId('builder-sort-answered')).toHaveTextContent('answered by the record');
    expect(screen.getByTestId('builder-sort-minor')).toHaveTextContent("the builder's call");
    expect(screen.getByTestId('builder-sort-operator')).toHaveTextContent('needs you');
  });

  it('draws no bare recommended check mark while the contract serves no recommended answer (WR2-089)', () => {
    const { container } = render(BuilderCheckList, { props: { check: check() } });

    const question = screen.getByTestId('builder-question-BQ-001');
    expect(question).not.toHaveTextContent('recommended');
    expect(question.querySelector('.marker')).toBeNull();
    expect(container.querySelector('input')).toBeNull();
    expect(container.querySelector('[aria-checked]')).toBeNull();
    expect(container.querySelector('[aria-selected]')).toBeNull();
  });

  it('shows each resolution state, an answer beside the question it answers', () => {
    render(BuilderCheckList, { props: { check: check() } });

    expect(screen.getByTestId('builder-resolution-BQ-001')).toHaveTextContent('open');
    expect(screen.getByTestId('builder-resolution-BQ-003')).toHaveTextContent('answered: AC-002');
    expect(screen.getByTestId('builder-resolution-BQ-004')).toHaveTextContent(
      'deferred: the plan continues without it',
    );
  });

  it.each([
    ['pending', 'questions wait'],
    ['answered', 'resolved'],
  ] as const)('says the check is %s when its resolution is %s', (resolution, word) => {
    render(BuilderCheckList, { props: { check: check({ resolution }) } });

    expect(screen.getByTestId('builder-state')).toHaveTextContent(word);
  });

  it("shows a not_run check as evidence with the plan's reason, never as a pass or a hold", () => {
    render(BuilderCheckList, {
      props: {
        check: {
          resolution: 'not_run',
          questions: [],
          reason: 'The builder check task was lost before it could start.',
        },
      },
    });

    const state = screen.getByTestId('builder-state');
    expect(state).toHaveTextContent(
      'not run: The builder check task was lost before it could start.',
    );
  });

  it('renders a reason with control sequences and markup as text', () => {
    render(BuilderCheckList, {
      props: {
        check: {
          resolution: 'not_run',
          questions: [],
          reason: 'lost\u001b[31m <b>before</b>\u001b[0m it started',
        },
      },
    });

    const state = screen.getByTestId('builder-state');
    expect(state.textContent).toContain('not run: lost <b>before</b> it started');
    expect(state.querySelector('b')).toBeNull();
  });

  it('says that no question has been asked yet for a pending check without one', () => {
    render(BuilderCheckList, {
      props: { check: { resolution: 'pending', questions: [] } },
    });

    expect(screen.getByTestId('builder-state')).toHaveTextContent('no question yet');
  });

  it('keeps questions wait for a pending check that carries a question', () => {
    render(BuilderCheckList, { props: { check: check({ resolution: 'pending' }) } });

    expect(screen.getByTestId('builder-state')).toHaveTextContent('questions wait');
  });

  it('renders a check without questions without failing', () => {
    render(BuilderCheckList, {
      props: { check: { resolution: 'pending', questions: [] } },
    });

    expect(screen.getByTestId('builder-check')).toBeInTheDocument();
    expect(screen.queryAllByTestId(/^builder-question-/)).toEqual([]);
  });

  it('imports no client it does not read through', () => {
    const source = fs.readFileSync(path.resolve(__dirname, './BuilderCheckList.svelte'), 'utf-8');

    expect(source).not.toMatch(/\bapiClient\b/);
  });

  it('takes the shared list row separation for the builder questions (D7)', () => {
    const { container } = render(BuilderCheckList, { props: { check: check() } });

    const list = container.querySelector('.builder-check__questions');
    expect(list).toHaveClass('list-rows');
    expect(list?.querySelector('li')).toHaveClass('list-row');

    const sheet = stylesheetOf(path.resolve(__dirname, 'BuilderCheckList.svelte'));
    const body = styleRulesOf(sheet)
      .filter((rule) => rule.selector.split(',').map((part) => part.trim()).includes('.builder-check__question'))
      .map((rule) => rule.body)
      .join('\n');
    expect(body).toContain('border-block-end: 1px solid var(--color-border)');
  });
});
