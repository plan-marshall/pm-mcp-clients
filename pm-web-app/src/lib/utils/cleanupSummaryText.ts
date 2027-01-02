/** The counts of a cleanup job or of what a delete removes, per kind. */
export interface CleanupWhatCounts {
  plans: number;
  epics: number;
  logs: number;
  reports: number;
  projects: number;
}

/** The translate function of the catalogue, with its ICU parameters. */
type Translate = (key: string, params?: Record<string, string | number>) => string;

/**
 * The counts per kind in the catalogue's words joined by the middle dot, a kind with none left
 * out: no separator stands where a kind is absent (for example where no plan is due).
 *
 * @param counts the counts per kind
 * @param translate the catalogue's translate function
 * @returns the joined sentence
 */
export function cleanupWhat(counts: CleanupWhatCounts, translate: Translate): string {
  const parts: string[] = [];
  if (counts.plans > 0)
    parts.push(translate('system.cleanup.summary.plans', { count: counts.plans }));
  if (counts.epics > 0)
    parts.push(translate('system.cleanup.summary.epics', { count: counts.epics }));
  if (counts.logs > 0) parts.push(translate('system.cleanup.summary.logs', { count: counts.logs }));
  if (counts.reports > 0) {
    parts.push(translate('system.cleanup.summary.read_reports', { count: counts.reports }));
  }
  if (counts.projects > 0) {
    parts.push(translate('system.cleanup.summary.unenrolled', { count: counts.projects }));
  }
  return parts.join(' · ');
}
