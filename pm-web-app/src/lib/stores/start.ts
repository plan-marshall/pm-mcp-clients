import { pushRoute, runtimeStore } from './runtime';

/** The kind of work a start opens. */
export type StartKind = 'plan' | 'epic';

/**
 * Opens the start screen for a project. The start is a lens of its own, so the router pushes an
 * entry: the browser's Back returns to the view the start was opened from.
 *
 * @param projectId the project the new work starts in
 * @param kind whether the start is a plan's or an epic's
 */
export function openStartWork(projectId: string, kind: StartKind = 'plan'): void {
  // The kind is no part of the address: it is set first, so the pushed start opens as its kind.
  runtimeStore.update((state) => ({ ...state, startKind: kind }));
  pushRoute('start', { projectId });
}

/**
 * Opens an entry that is already open, addressed by its id, by a push like a new start.
 *
 * @param entryId the entry
 * @param projectId the project, when the caller knows it
 */
export function openStartEntry(entryId: string, projectId?: string): void {
  pushRoute('start', { entryId, projectId });
}
