import { afterEach, describe, it, expect, vi } from 'vitest';
import { get } from 'svelte/store';
import { cleanup, render, screen } from '@testing-library/svelte';
import { apiClient } from '../api/client';
import ProposalCard from '../components/ProposalCard.svelte';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';
import { createChatStore } from './store';
import type { ChatProposal, ChatResource } from './types';

/**
 * The chat's notices, one test per notice, in English and in German.
 *
 * The catalogue is the source of every word the chat shows; the contract here is the words
 * themselves, so the expectation is a literal (the expected value of a contract, not input data).
 */
const NOTICES: Array<[key: string, en: string, de: string]> = [
  [
    'control.chat.infeasible',
    '{role} cannot change that: {reason}',
    '{role} kann das nicht ändern: {reason}',
  ],
  ['control.chat.lost', 'The reply was lost: {reason}', 'Die Antwort ging verloren: {reason}'],
  [
    'control.chat.too_long_reply',
    'The reply was too long (over 64 KiB); the text so far is kept.',
    'Die Antwort war zu lang (über 64 KiB); der Text bis hier bleibt.',
  ],
  ['control.chat.stopped', 'Stopped; the reply so far is kept.', 'Angehalten; die Antwort bis hier bleibt.'],
  [
    'control.chat.replaced',
    'The earlier proposal was replaced.',
    'Der vorige Vorschlag wurde ersetzt.',
  ],
  ['control.chat.rejected', 'rejected: nothing changed', 'abgelehnt: nichts geändert'],
  ['control.chat.check_failed', 'not applied: {reason}', 'nicht übernommen: {reason}'],
  [
    'control.chat.at_boundary',
    'applies after the current task',
    'gilt nach der laufenden Aufgabe',
  ],
  ['control.chat.at_start', 'applies when {plan} starts again', 'gilt, wenn {plan} wieder startet'],
  [
    'control.chat.changed_since',
    'not applied: {plan} changed since (version {version})',
    'nicht übernommen: {plan} hat sich seitdem geändert (Version {version})',
  ],
  [
    'control.chat.lapsed',
    '{plan} left the time for a revision; the proposal no longer applies.',
    '{plan} ist aus der Zeit für eine Revision heraus; der Vorschlag gilt nicht mehr.',
  ],
  [
    'control.chat.already_queued',
    'not applied: a revision of {plan} is already queued; reject this one, or accept it if the queued one is not applied',
    'nicht übernommen: eine Revision von {plan} ist schon vorgemerkt; lehne diese ab, oder nimm sie an, falls die vorgemerkte nicht übernommen wird',
  ],
  [
    'control.chat.follow_up.opened',
    'A new plan is being started in {project} with this description; go on with its sources.',
    'Ein neuer Plan wird in {project} mit dieser Beschreibung gestartet; mach mit seinen Quellen weiter.',
  ],
  [
    'control.chat.follow_up.opened_entry',
    'A new plan is being started in {project} with this description, as entry {entry}; go on with its sources.',
    'Ein neuer Plan wird in {project} mit dieser Beschreibung gestartet, als Eintrag {entry}; mach mit seinen Quellen weiter.',
  ],
  [
    'control.chat.ended',
    'The earlier chat is kept with {subject}.',
    'Der frühere Chat bleibt bei {subject} gespeichert.',
  ],
  [
    'control.chat.ended_elsewhere',
    'Ended in {channel} ({device}); the earlier chat is kept with {subject}.',
    'Beendet in {channel} ({device}); der frühere Chat bleibt bei {subject} gespeichert.',
  ],
  [
    'control.chat.carried',
    'The proposal was carried out; the chat has ended and is kept with {subject}.',
    'Der Vorschlag wurde übernommen; der Chat ist beendet und bleibt bei {subject} gespeichert.',
  ],
  [
    'control.chat.subject_ended',
    '{subject} has ended; the chat has ended with it.',
    '{subject} ist beendet; der Chat endet mit ihm.',
  ],
  [
    'control.chat.entry_closed',
    '{outcome, select, started {The request was started; the chat has ended and goes with it.} other {The request was abandoned; the chat has ended with it.}}',
    '{outcome, select, started {Die Anfrage wurde gestartet; der Chat ist beendet und geht mit ihr.} other {Die Anfrage wurde verworfen; der Chat endet mit ihr.}}',
  ],
  [
    'decision.chat.closed_elsewhere',
    '{id} was answered in {channel} ({device}); the chat has ended.',
    '{id} wurde über {channel} ({device}) beantwortet; der Chat ist beendet.',
  ],
  [
    'decision.chat.closed_elsewhere_no_device',
    '{id} was answered in {channel}; the chat has ended.',
    '{id} wurde über {channel} beantwortet; der Chat ist beendet.',
  ],
  [
    'decision.chat.answered',
    '{id} is answered; the chat has ended with it.',
    '{id} ist beantwortet; der Chat endet mit ihr.',
  ],
  [
    'decision.chat.withdrawn',
    '{id} is closed: the revision removed the need for it ({reason}); the chat has ended with it.',
    '{id} ist geschlossen: die Überarbeitung hat sie überflüssig gemacht ({reason}); der Chat endet mit ihr.',
  ],
  [
    'decision.outcome.answered_elsewhere_no_device',
    'answered in {channel}: {answer}',
    'beantwortet über {channel}: {answer}',
  ],
];

describe('the chat notices', () => {
  it.each(NOTICES)('%s carries its words in English and in German', (key, en, de) => {
    const english = loadMessages('en');
    const german = loadMessages('de');

    expect(english[key]).toBe(en);
    expect(german[key]).toBe(de);
  });

  it('reads an ended-by proposal_carried chat differently from one ended by subject_ended', () => {
    const english = loadMessages('en');

    expect(english['control.chat.carried']).not.toBe(english['control.chat.subject_ended']);
    expect(english['control.chat.carried']).toContain('proposal was carried out');
    expect(english['control.chat.subject_ended']).toContain('has ended; the chat has ended with it');
  });

  it('keeps the follow-up line out of the chat-ended causes', () => {
    const english = loadMessages('en');

    for (const cause of ['ended', 'carried', 'subject_ended', 'entry_closed']) {
      expect(english[`control.chat.${cause}`]).not.toBe(
        english['control.chat.follow_up.opened'],
      );
    }
    expect(english['control.chat.follow_up.opened']).toContain('go on with its sources');
  });
});

/**
 * The notice of an accepted follow-up, from the `chat.proposal` payload to the line the card shows:
 * the store carries the payload's `entry_id`, and the notice names the entry by it where the record
 * carries one. The expected lines are literals, the words of the contract.
 */
describe('the notice of an accepted follow-up', () => {
  const FOLLOW_UP: ChatProposal = {
    turn_id: 't-prop',
    reply_turn_id: 't-1',
    kind: 'follow_up',
    summary: 'Codeberg issues, second pass',
    applies: null,
    before: null,
    after: 'Read the Codeberg issues the first pass left open.',
    state: 'open',
    finding: null,
  };
  const CHAT: ChatResource = {
    id: 'chat-1',
    subject: { kind: 'plan', id: 'codeberg-issues' },
    role: { name: 'planner', model: 'sonnet' },
    scope: 'archive',
    state: 'chat.read-back',
    context: { knows: [], as_of: '2026-11-27T10:00:00Z' },
    proposal: FOLLOW_UP,
    turns: [],
    before: null,
  };

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
  });

  /**
   * @param payload the members the `chat.proposal` event adds to the applied follow-up
   * @returns the proposal as the store keeps it after the event
   */
  async function appliedFollowUp(payload: { entry_id?: string }): Promise<ChatProposal> {
    let onEvent: ((event: string, data: unknown) => void) | undefined;
    vi.spyOn(apiClient, 'subscribePathEvents').mockImplementation((_path, callback) => {
      onEvent = callback;
      return () => {};
    });
    vi.spyOn(apiClient, 'request').mockResolvedValue(CHAT);
    const store = createChatStore({ kind: 'plan', id: 'codeberg-issues' });
    await store.connect();

    onEvent?.('chat.proposal', {
      chat_id: 'chat-1',
      turn_id: 't-prop',
      reply_turn_id: 't-1',
      kind: 'follow_up',
      state: 'applied',
      ...payload,
    });

    await vi.waitFor(() => expect(get(store).chat?.proposal?.state).toBe('applied'));
    const proposal = get(store).chat?.proposal;
    store.disconnect();
    if (!proposal) {
      throw new Error('the store kept no proposal');
    }
    return proposal;
  }

  it.each([
    [
      'en',
      'A new plan is being started in pm-mcp-clients with this description, as entry codeberg-issues-2; go on with its sources.',
    ],
    [
      'de',
      'Ein neuer Plan wird in pm-mcp-clients mit dieser Beschreibung gestartet, als Eintrag codeberg-issues-2; mach mit seinen Quellen weiter.',
    ],
  ] as const)('names the opened entry by the payload’s entry_id (%s)', async (locale, line) => {
    currentLocale.set(locale);
    messagesStore.set(loadMessages(locale));
    const proposal = await appliedFollowUp({ entry_id: 'codeberg-issues-2' });

    render(ProposalCard, { props: { proposal, followUpProject: 'pm-mcp-clients' } });

    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(line);
    // The way beside the line leads to that entry, not to the list of starts.
    expect(screen.getByRole('link')).toHaveAttribute('href', '/entries/codeberg-issues-2');
  });

  it.each([
    [
      'en',
      'A new plan is being started in pm-mcp-clients with this description; go on with its sources.',
    ],
    [
      'de',
      'Ein neuer Plan wird in pm-mcp-clients mit dieser Beschreibung gestartet; mach mit seinen Quellen weiter.',
    ],
  ] as const)('reads as before where the payload names no entry (%s)', async (locale, line) => {
    currentLocale.set(locale);
    messagesStore.set(loadMessages(locale));
    const proposal = await appliedFollowUp({});

    render(ProposalCard, { props: { proposal, followUpProject: 'pm-mcp-clients' } });

    expect(screen.getByTestId('proposal-folded')).toHaveTextContent(line);
    expect(screen.getByRole('link')).toHaveAttribute('href', '/start');
  });
});
