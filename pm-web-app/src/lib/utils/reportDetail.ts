/**
 * The view a report's detail opens (reports.adoc § #wire-detail): the detail is the local-API path
 * of the view, and the path alone decides it, not the report's kind or its origin.
 */

/** A view a detail names, with the identifier the path carries. */
export type DetailView =
  | { view: 'completion' | 'plan' | 'epic' | 'project'; id: string }
  | { view: 'start' | 'cleanup' | 'decisions' | 'system' };

const PREFIX = '/api/v1/';

/** The collections whose resource has a view of its own. */
const SUBJECT_VIEWS = new Map<string, 'plan' | 'epic' | 'project'>([
  ['plans', 'plan'],
  ['epics', 'epic'],
  ['projects', 'project'],
]);

/** @returns the decoded segments below the API's prefix, or none where the text is no such path */
function segmentsOf(detail: string): string[] {
  if (!detail.startsWith(PREFIX)) return [];
  try {
    return detail.slice(PREFIX.length).split('/').map(decodeURIComponent);
  } catch {
    return [];
  }
}

/**
 * @param detail a report's detail
 * @returns the view it names, or `null` where it has none this app shows
 */
export function viewOfDetail(detail: string | null | undefined): DetailView | null {
  const [collection, id, part, question, ...rest] = segmentsOf(detail?.trim() ?? '');
  // The system itself: where a report of an upgrade leads (reports.adoc, What Reports There Are).
  if (collection === 'system' && id === undefined) return { view: 'system' };
  if (!collection || !id || rest.length > 0) return null;
  const subject = SUBJECT_VIEWS.get(collection);
  // A decision is shown in the view of its subject, where it has one.
  const isDecision = part === 'decisions' && Boolean(question);
  if (subject) {
    if (part === undefined || isDecision) return { view: subject, id };
    return collection === 'plans' && part === 'completion' && question === undefined
      ? { view: 'completion', id }
      : null;
  }
  if (isDecision || (collection === 'decisions' && part === undefined))
    return { view: 'decisions' };
  if (collection === 'sources' && part === undefined) return { view: 'start' };
  return collection === 'system' && id === 'cleanup' && part === undefined
    ? { view: 'cleanup' }
    : null;
}
