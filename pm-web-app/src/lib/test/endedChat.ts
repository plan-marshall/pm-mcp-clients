/**
 * The chat about ended work as the mock runtime serves it, for the tests of the pages that dock
 * it: scope `archive`, the transcript the archive keeps, and its one proposal, the follow-up plan.
 */

/**
 * @param overrides fields the test names
 * @returns the open follow-up proposal an ended work's chat carries
 */
export function followUpProposal(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    turn_id: 'T-0208',
    reply_turn_id: 'T-0207',
    kind: 'follow_up',
    summary: 'A follow-up plan',
    applies: null,
    before: null,
    after: 'Add the Codeberg issue provider on top of relay-v2.',
    state: 'open',
    finding: null,
    ...overrides,
  };
}

/**
 * @param text the turn's text
 * @param fields the members in which the turn differs from an operator's complete message
 * @returns one turn of the transcript
 */
function turn(text: string, fields: Record<string, unknown>): Record<string, unknown> {
  return {
    kind: 'message',
    author: 'operator',
    status: 'complete',
    format: 'plain',
    untrusted: false,
    model: null,
    text,
    steps: [],
    refs: [],
    at: '2026-10-14T10:00:00Z',
    reason: null,
    lines: [],
    ...fields,
  };
}

/**
 * @param subject the ended plan or epic the chat is about
 * @param overrides fields the test names; a `proposal` adds the turn that proposed it
 * @returns the ended work's chat with its kept transcript
 */
export function endedChat(
  subject: { kind: 'plan' | 'epic'; id: string },
  overrides: Record<string, unknown> = {},
): Record<string, unknown> {
  const proposal = (overrides.proposal ?? null) as { turn_id?: string; summary?: string } | null;
  const turns = [
    turn('Why was it cancelled?', { turn_id: 'T-0206' }),
    turn('You cancelled it: replaced by relay-v2.', {
      turn_id: 'T-0207',
      author: 'replan',
      format: 'markdown',
      model: 'sonnet',
    }),
  ];
  if (proposal?.turn_id) {
    turns.push(
      turn(proposal.summary ?? '', {
        turn_id: proposal.turn_id,
        kind: 'proposal',
        author: 'replan',
        model: 'sonnet',
      }),
    );
  }
  return {
    id: 'C-0003',
    subject,
    role: { name: subject.kind === 'epic' ? 'decompose' : 'replan', model: 'sonnet' },
    scope: 'archive',
    state: 'chat.turn',
    context: { knows: [], as_of: '2026-10-14T10:00:00Z' },
    proposal: null,
    turns,
    before: null,
    ...overrides,
  };
}
