import { decisionScopePath } from '../api/decisionAddress';
import type { ChatTarget, DecisionScopeTarget } from './types';

export interface ResolvedChatRoutes {
  subjectPath: string;
  chatPath: string;
  pagePath: (beforeTurnId: string) => string;
  turnsPath: string;
  stopPath: (turnId: string) => string;
  acceptPath: string;
  rejectPath: string;
  endPath: string;
  streamPath: string;
}

function resolveSubjectAndStream(target: ChatTarget): {
  subjectPath: string;
  streamPath: string;
} {
  switch (target.kind) {
    case 'plan': {
      const base = `/api/v1/plans/${encodeURIComponent(target.id)}`;
      return { subjectPath: base, streamPath: `${base}/events` };
    }
    case 'epic': {
      const base = `/api/v1/epics/${encodeURIComponent(target.id)}`;
      return { subjectPath: base, streamPath: `${base}/events` };
    }
    case 'entry': {
      const base = `/api/v1/entries/${encodeURIComponent(target.id)}`;
      return { subjectPath: base, streamPath: `${base}/events` };
    }
    case 'decision': {
      const scopeBase = decisionScopePath(target.scope);
      return {
        subjectPath: `${scopeBase}/decisions/${encodeURIComponent(target.id)}`,
        streamPath: `${scopeBase}/events`,
      };
    }
  }
}

/**
 * Resolves the B1 `ChatRoutes` endpoints and subject SSE stream path for a target.
 *
 * @param target the subject whose chat is addressed
 * @returns resolved HTTP paths and stream path
 */
export function chatRoutesFor(target: ChatTarget): ResolvedChatRoutes {
  const { subjectPath, streamPath } = resolveSubjectAndStream(target);
  const chatPath = `${subjectPath}/chat`;
  const turnsPath = `${chatPath}/turns`;
  return {
    subjectPath,
    chatPath,
    pagePath: (beforeTurnId: string) => `${chatPath}?before=${encodeURIComponent(beforeTurnId)}`,
    turnsPath,
    stopPath: (turnId: string) => `${turnsPath}/${encodeURIComponent(turnId)}/stop`,
    acceptPath: `${chatPath}/proposal/accept`,
    rejectPath: `${chatPath}/proposal/reject`,
    endPath: `${chatPath}/end`,
    streamPath,
  };
}

function decisionDraftScopeSegment(scope: DecisionScopeTarget): string {
  if (scope.kind === 'workspace') return `workspace:${scope.projectId}`;
  return `${scope.kind}:${scope.id}`;
}

/**
 * @param target the chat target
 * @returns stable key for that subject's chat, one key per subject
 */
export function subjectKeyFor(target: ChatTarget): string {
  if (target.kind === 'decision') {
    return `decision:${decisionDraftScopeSegment(target.scope)}:${target.id}`;
  }
  return `${target.kind}:${target.id}`;
}

/**
 * @param target the chat target
 * @returns stable `localStorage` key for holding unsent drafts for that subject's chat
 */
export function storageKeyForDraft(target: ChatTarget): string {
  if (target.kind === 'decision') {
    const scopePart = decisionDraftScopeSegment(target.scope);
    return `pm_chat_draft:decision:${scopePart}:${target.id}`;
  }
  return `pm_chat_draft:${target.kind}:${target.id}`;
}
