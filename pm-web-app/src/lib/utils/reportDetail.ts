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
  // A decision is shown in the view of its subject, where it has one.
  const isDecision = part === 'decisions' && Boolean(question);
  const subject = SUBJECT_VIEWS.get(collection);
  if (subject) return viewOfSubject(subject, collection, id, part, question, isDecision);
  if (isDecision || (collection === 'decisions' && part === undefined))
    return { view: 'decisions' };
  return viewOfPlace(collection, id, part);
}

/**
 * @param subject the view of the collection
 * @param collection the collection the detail names
 * @param id the subject's id
 * @param part what follows the id, if anything
 * @param question what follows the part, if anything
 * @param isDecision whether the detail names a decision of the subject
 * @returns the view of a subject, its completion report or `null`
 */
function viewOfSubject(
  subject: 'plan' | 'epic' | 'project',
  collection: string,
  id: string,
  part: string | undefined,
  question: string | undefined,
  isDecision: boolean,
): DetailView | null {
  if (part === undefined || isDecision) return { view: subject, id };
  return collection === 'plans' && part === 'completion' && question === undefined
    ? { view: 'completion', id }
    : null;
}

/**
 * @param collection the collection the detail names
 * @param id what follows it
 * @param part what follows the id, if anything
 * @returns the view of a place that is no subject, or `null`
 */
function viewOfPlace(collection: string, id: string, part: string | undefined): DetailView | null {
  if (part !== undefined) return null;
  if (collection === 'sources') return { view: 'start' };
  return collection === 'system' && id === 'cleanup' ? { view: 'cleanup' } : null;
}
