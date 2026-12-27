import type { DecisionScopeTarget } from '../chat/types';
import type { DecisionEnvelope } from './client';

/** What a decision's address is read from. */
export type AddressedDecision = Pick<DecisionEnvelope, 'id'> &
  Partial<Pick<DecisionEnvelope, 'scope' | 'address' | 'plan' | 'project'>>;

/** The scope id a link names the machine by. */
export const MACHINE_ID = 'machine';

/** The scope that asked a decision; the machine is one, although it has no chat. */
export type DecisionScope = DecisionScopeTarget | { kind: 'machine' };

/**
 * Names the scope that asked a decision.
 *
 * The runtime serves the scope's id in the decision's `address`, `<scope id>/<question id>`; a plan and
 * a project are named by their own member too.
 *
 * @param decision the decision as the runtime served it
 * @returns the scope, or `null` for one this version does not know or whose id the runtime did not serve
 */
export function decisionScopeOf(decision: AddressedDecision): DecisionScope | null {
  const slash = decision.address?.lastIndexOf('/') ?? -1;
  const served = slash > 0 ? decision.address?.slice(0, slash) : undefined;
  switch (decision.scope) {
    case 'plan': {
      const id = served ?? decision.plan;
      return id ? { kind: 'plan', id } : null;
    }
    case 'epic':
    case 'entry':
      return served ? { kind: decision.scope, id: served } : null;
    case 'setup': {
      const projectId = served ?? decision.project;
      return projectId ? { kind: 'workspace', projectId } : null;
    }
    case 'machine':
      return { kind: 'machine' };
    default:
      return null;
  }
}

/**
 * @param scope the scope that asked
 * @returns the API path of the scope, below which its decisions and its events stand
 */
export function decisionScopePath(scope: DecisionScope): string {
  switch (scope.kind) {
    case 'plan':
      return `/api/v1/plans/${encodeURIComponent(scope.id)}`;
    case 'epic':
      return `/api/v1/epics/${encodeURIComponent(scope.id)}`;
    case 'entry':
      return `/api/v1/entries/${encodeURIComponent(scope.id)}`;
    case 'workspace':
      return `/api/v1/projects/${encodeURIComponent(scope.projectId)}/workspace`;
    case 'machine':
      return '/api/v1/machine';
  }
}

/**
 * The address of a decision across scopes, `<scope id>/<question id>`, as the runtime serves it.
 *
 * @param decision the decision as the runtime served it
 * @returns the address, or the id alone where no scope is known
 */
export function scopedDecisionId(decision: AddressedDecision): string {
  if (decision.address?.includes('/')) return decision.address;
  const scope = decisionScopeOf(decision);
  return scope === null ? decision.id : `${idOfScope(scope)}/${decision.id}`;
}

function idOfScope(scope: DecisionScope): string {
  switch (scope.kind) {
    case 'workspace':
      return scope.projectId;
    case 'machine':
      return MACHINE_ID;
    default:
      return scope.id;
  }
}

/**
 * The ids a link can name a decision by. A link that knows only the project of a decision names it by
 * that one, and a link of the machine's by `machine`.
 *
 * @param decision the decision as the runtime served it
 * @returns its id, its address, and the address its project or the machine gives it
 */
export function decisionNamesOf(decision: AddressedDecision): string[] {
  const names = [decision.id, scopedDecisionId(decision)];
  if (decision.scope === 'machine') {
    names.push(`${MACHINE_ID}/${decision.id}`);
  } else if (decision.project && decision.scope !== 'plan' && decision.scope !== 'epic') {
    names.push(`${decision.project}/${decision.id}`);
  }
  return names;
}

/**
 * The decision an event means. Every event of the runtime names the scope it happened in, and one of a
 * decision its address (`06-event-catalogue.adoc`).
 *
 * @param data the event's data
 * @returns the decision with the scope the event names, or `null` when it names no decision
 */
export function decisionOfEvent(data: unknown): AddressedDecision | null {
  const event = (data ?? {}) as {
    id?: string;
    address?: string;
    plan_id?: string;
    scope?: { kind?: string; id?: string | null; project_id?: string | null };
  };
  const address = event.address?.includes('/') ? event.address : undefined;
  const id = event.id ?? address?.slice(address.lastIndexOf('/') + 1);
  if (!id) return null;
  const { kind, id: scopeId, project_id: projectId } = event.scope ?? {};
  switch (kind) {
    case 'plan':
    case 'epic':
    case 'entry':
      return { id, scope: kind, address: scopeId ? `${scopeId}/${id}` : address };
    case 'workspace':
      return { id, scope: 'setup', address, project: projectId ?? undefined };
    case 'machine':
      return { id, scope: 'machine', address };
    default:
      return event.plan_id ? { id, scope: 'plan', plan: event.plan_id } : { id };
  }
}

/**
 * @param link a local-API path
 * @returns the path of the decision it names, as {@link decisionPathOf} writes it, or `null`
 */
export function decisionPathIn(link: string | null): string | null {
  return /^\/api\/v1\/.+?\/decisions\/[^/?#]+/.exec(link ?? '')?.[0] ?? null;
}

/**
 * The key a client keeps the state of a decision under: two scopes can ask a question of the same id.
 *
 * @param decision the decision as the runtime served it
 * @returns its path, or its id where the scope is not known
 */
export function decisionKeyOf(decision: AddressedDecision): string {
  return decisionPathOf(decision) ?? decision.id;
}

/**
 * @param key a key of {@link decisionKeyOf}
 * @param id a question id
 * @returns whether the key is one of a decision of that id
 */
export function isKeyOfDecision(key: string, id: string): boolean {
  return key === id || key.endsWith(`/decisions/${encodeURIComponent(id)}`);
}

/**
 * The path a decision is read and answered at. Its id is unique within its scope only, so there is no
 * path without the scope.
 *
 * @param decision the decision as the runtime served it
 * @returns the path, or `null` where the scope is not known: nothing can be sent then
 */
export function decisionPathOf(decision: AddressedDecision): string | null {
  const scope = decisionScopeOf(decision);
  return scope && `${decisionScopePath(scope)}/decisions/${encodeURIComponent(decision.id)}`;
}
