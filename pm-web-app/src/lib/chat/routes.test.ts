import { describe, expect, it } from 'vitest';
import { chatRoutesFor, storageKeyForDraft, subjectKeyFor } from './routes';
import type { ChatTarget } from './types';

const register: ChatTarget = { kind: 'register', id: 'epic 1', register: 'findings' };
const item: ChatTarget = { kind: 'item', id: 'F/7', epicId: 'epic 1', register: 'watches' };
const decomposition: ChatTarget = { kind: 'decomposition', id: 'epic 1' };

describe('chatRoutesFor', () => {
  it('addresses the chat about a whole register below the epic', () => {
    const routes = chatRoutesFor(register);

    expect(routes.chatPath).toBe('/api/v1/epics/epic%201/registers/findings/chat');
    expect(routes.turnsPath).toBe('/api/v1/epics/epic%201/registers/findings/chat/turns');
    expect(routes.acceptPath).toBe(
      '/api/v1/epics/epic%201/registers/findings/chat/proposal/accept',
    );
  });

  it('addresses the chat about one item below its register', () => {
    const routes = chatRoutesFor(item);

    expect(routes.chatPath).toBe('/api/v1/epics/epic%201/registers/watches/items/F%2F7/chat');
    expect(routes.endPath).toBe('/api/v1/epics/epic%201/registers/watches/items/F%2F7/chat/end');
  });

  it('addresses the chat about the draft of the decomposition below the epic', () => {
    const routes = chatRoutesFor(decomposition);

    expect(routes.chatPath).toBe('/api/v1/epics/epic%201/decomposition/chat');
    expect(routes.rejectPath).toBe('/api/v1/epics/epic%201/decomposition/chat/proposal/reject');
  });

  it.each([register, item, decomposition])(
    'follows the events of the epic for the chat a state of the epic calls: $kind',
    (target) => {
      expect(chatRoutesFor(target).streamPath).toBe('/api/v1/epics/epic%201/events');
    },
  );

  it('keeps the addresses of a plan, an epic and an entry', () => {
    expect(chatRoutesFor({ kind: 'plan', id: 'p' }).chatPath).toBe('/api/v1/plans/p/chat');
    expect(chatRoutesFor({ kind: 'epic', id: 'e' }).streamPath).toBe('/api/v1/epics/e/events');
    expect(chatRoutesFor({ kind: 'entry', id: 'n' }).chatPath).toBe('/api/v1/entries/n/chat');
  });
});

describe('subjectKeyFor', () => {
  it('gives every chat of an epic a key of its own', () => {
    const keys = [
      subjectKeyFor({ kind: 'epic', id: 'e' }),
      subjectKeyFor({ kind: 'decomposition', id: 'e' }),
      subjectKeyFor({ kind: 'register', id: 'e', register: 'findings' }),
      subjectKeyFor({ kind: 'register', id: 'e', register: 'watches' }),
      subjectKeyFor({ kind: 'item', id: 'F-1', epicId: 'e', register: 'findings' }),
      subjectKeyFor({ kind: 'item', id: 'F-2', epicId: 'e', register: 'findings' }),
      subjectKeyFor({ kind: 'item', id: 'F-1', epicId: 'e', register: 'watches' }),
    ];

    expect(new Set(keys).size).toBe(keys.length);
  });

  it('keeps the unsent text of an item apart from that of its register', () => {
    expect(storageKeyForDraft(item)).toBe('pm_chat_draft:item:epic 1:watches:F/7');
    expect(storageKeyForDraft(register)).toBe('pm_chat_draft:register:epic 1:findings');
    expect(storageKeyForDraft(decomposition)).toBe('pm_chat_draft:decomposition:epic 1');
  });
});
