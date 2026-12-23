/**
 * The runtime events that make a client re-read a resource, one set per stream (specification,
 * Event Catalogue). A view's predicate and its test both read the set from here, so a new event name
 * is one edit; every name must be a member of `pm-api`'s closed `EventName` catalogue, which
 * `refreshEvents.test.ts` reads from the repository and enforces.
 */

/**
 * The two events that announce a set or changed identity mark, of a project and of an epic.
 * <p>
 * A client reads the record again on either and never draws from the event's payload: the runtime's
 * events name the subject and its letters, not the whole mark, and only the read carries the mark
 * as every place draws it. So a mark changed in another browser shows without a reload.
 */
export const IDENTITY_MARK_EVENTS: readonly string[] = [
  'project.mark_changed',
  'epic.mark_changed',
];

/**
 * The events of the project stream that change what the explorer and the runtime store show.
 * <p>
 * The closed `EventName` catalogue holds `project.changed` for this stream and no name for a release
 * or an enrolment, so neither is listed here. A release still reaches the views: the runtime reports
 * the act as `project.changed` beside its own `project.released` payload event
 * (`MockRuntimeEngine`, release), and the enrolment does the same — so the refresh survives on the
 * catalogued name, and no view refreshes differently from before.
 * <p>
 * A changed mark is one of them: the project rows carry the project's mark and the epic rows the
 * epic's.
 */
export const PROJECT_REFRESH_EVENTS: readonly string[] = [
  'project.changed',
  ...IDENTITY_MARK_EVENTS,
];

/**
 * The events of the entry stream that change what the entry resource holds: its sources, their
 * progress and checks, and its state; `reset` asks for a fresh read. The chat's turns and proposals
 * are the chat's own read, and a streamed piece of a turn changes nothing the entry holds.
 */
export const ENTRY_REFRESH_EVENTS: readonly string[] = [
  'reset',
  'source.added',
  'source.removed',
  'source.flagged',
  'progress.changed',
  'check.result',
  'entry.moved',
  'state.entered',
];

/**
 * The runtime-wide events that change a plan's process: a new activity, a phase change, a task that
 * went off track, and work that ended.
 */
export const PLAN_PROCESS_REFRESH_EVENTS: readonly string[] = [
  'activity.changed',
  'phase.changed',
  'task.off_track',
  'project.work_ended',
];

/**
 * @param event the event name the stream delivered
 * @returns `true` when the project views must re-read what they hold
 */
export function refreshesProjectView(event: string): boolean {
  return PROJECT_REFRESH_EVENTS.includes(event);
}

/**
 * @param event the event name the stream delivered
 * @returns `true` when the event announces a changed identity mark, so every place that draws a
 *   mark reads its record again
 */
export function changesIdentityMark(event: string): boolean {
  return IDENTITY_MARK_EVENTS.includes(event);
}

/**
 * @param event the event name the entry's stream delivered
 * @returns `true` when the entry view must re-read the entry
 */
export function refreshesEntry(event: string): boolean {
  return ENTRY_REFRESH_EVENTS.includes(event);
}

/**
 * @param event the event name the runtime stream delivered
 * @returns `true` when the plan view must re-read the plan's process
 */
export function refreshesPlanProcess(event: string): boolean {
  return PLAN_PROCESS_REFRESH_EVENTS.includes(event);
}
