/**
 * @file The subject of a report in the words of the client.
 *
 * The runtime serves a report's subject in one language. The client writes it from the report's
 * kind and its values (`subject_params`) with the catalogue text `report.subject.<kind>`, so the
 * list reads in the language the operator chose (reports.adoc, What a Report Shows). The served subject
 * stays where the catalogue has no text for the kind or a value is missing, also the value that
 * chooses the wording of a text (`{result, select, …}`, `{plans, plural, …}`): the client never
 * writes a guess the report did not make. `ReportItem.localizedSubject` of the contract does the
 * same for the terminal.
 */

/** The values a text chooses its wording by: `{name, select,` and `{name, plural,`. */
const SELECTOR = /\{\s*(\w+)\s*,\s*(?:select|plural)\s*,/g;

/** What the subject is read from: the catalogue's lookup and whether it carries a key. */
export interface SubjectCatalogue {
  t: (key: string, params?: Record<string, string | number>) => string;
  has: (key: string) => boolean;
}

/**
 * @param template a text of the catalogue, as it stands before its values are filled in
 * @param params the values the report carries
 * @returns whether every value the text chooses its wording by is among them
 */
function choosesByKnownValues(template: string, params: Record<string, string | number>): boolean {
  return [...template.matchAll(SELECTOR)].every(([, name]) => name !== undefined && name in params);
}

/** The members of a report its subject is written from. */
export interface SubjectSource {
  kind?: string;
  subject?: string;
  subject_params?: Record<string, unknown>;
}

/** Where a text chooses between wordings by a value: `{name, select,`. */
const SELECT = /\{\s*(\w+)\s*,\s*select\s*,/g;

/** The branch of a text that stands for every value it does not name. */
const OTHER = 'other';

/**
 * The value a kind carries as a spoken phrase, with the catalogue text that writes it. The values
 * the client can write are the branches of that text, read when the subject is written, so no list
 * of them is kept here. `also` names a phrase of the wire the text has no branch of its own for.
 */
const BRANCHED: Readonly<
  Record<string, { param: string; key: string; also: ReadonlyArray<[string, string]> }>
> = {
  'plan.ended': { param: 'outcome', key: 'overview.ended.outcome', also: [] },
  // The wire names an abort by an integrity hold; the catalogue has no branch of its own for it.
  'epic.ended': { param: 'end', key: 'overview.ended.epic_end', also: [['aborted', OTHER]] },
};

/**
 * @param template a text of the catalogue, as it stands before its values are filled in
 * @param from the place its first branch starts
 * @returns the names of the branches up to the brace that closes the choice
 */
function branchNames(template: string, from: number): string[] {
  const names: string[] = [];
  let at = from;
  while (at < template.length) {
    const open = template.indexOf('{', at);
    const name = template.slice(at, open === -1 ? template.length : open).trim();
    // A closing brace before the next branch ends the choice.
    if (open === -1 || name === '' || name.includes('}')) return names;
    names.push(name);
    at = afterBraces(template, open);
  }
  return names;
}

/**
 * @param template a text of the catalogue
 * @param open the place of an opening brace
 * @returns the place after the brace that closes it, or the end of the text where none does
 */
function afterBraces(template: string, open: number): number {
  let depth = 0;
  for (let at = open; at < template.length; at++) {
    if (template[at] === '{') depth++;
    else if (template[at] === '}' && --depth === 0) return at + 1;
  }
  return template.length;
}

/**
 * @param template a text of the catalogue, as it stands before its values are filled in
 * @param param the value it chooses its wording by
 * @returns the values the text has a wording of its own for; `other` stands for every value it
 *          does not name and is none of them
 */
export function namedBranches(template: string, param: string): string[] {
  const choice = [...template.matchAll(SELECT)].find(([, name]) => name === param);
  if (!choice) return [];
  return branchNames(template, choice.index + choice[0].length).filter((name) => name !== OTHER);
}

/**
 * @param template the catalogue text that writes a value, before its values are filled in
 * @param param the value it chooses its wording by
 * @param also phrases of the wire the text has no branch of its own for, with the branch each takes
 * @returns each spoken phrase with the branch it selects, the longest phrase first, so `no change`
 *          wins over a shorter phrase that starts another
 */
function spokenBranches(
  template: string,
  param: string,
  also: ReadonlyArray<[string, string]>,
): Array<[string, string]> {
  const spoken = namedBranches(template, param).map((token): [string, string] => [
    token.replaceAll('_', ' '),
    token,
  ]);
  const known = new Set(spoken.map(([phrase]) => phrase));
  return [...spoken, ...also.filter(([phrase]) => !known.has(phrase))].sort(
    ([left], [right]) => right.length - left.length,
  );
}

/**
 * @param raw the values the report carries
 * @returns those the catalogue can take: texts and numbers
 */
function plainParams(raw: Record<string, unknown>): Record<string, string | number> {
  const params: Record<string, string | number> = {};
  for (const [name, value] of Object.entries(raw)) {
    if (typeof value === 'string' || typeof value === 'number') params[name] = value;
  }
  return params;
}

/**
 * Writes the spoken phrase of an ended plan or epic in the catalogue's language; what follows the
 * phrase stays as served.
 *
 * @param kind the report's kind
 * @param params the values, changed in place
 * @param catalogue the catalogue
 */
function localizeBranched(
  kind: string,
  params: Record<string, string | number>,
  catalogue: SubjectCatalogue,
): void {
  const branched = BRANCHED[kind];
  const raw = branched ? params[branched.param] : undefined;
  if (!branched || typeof raw !== 'string' || !catalogue.has(branched.key)) return;
  // Read without values, the text shows the branches it has.
  const spoken = spokenBranches(catalogue.t(branched.key), branched.param, branched.also);
  for (const [phrase, token] of spoken) {
    if (raw === phrase || raw.startsWith(`${phrase} `)) {
      const word = catalogue.t(branched.key, { [branched.param]: token });
      params[branched.param] = word + raw.slice(phrase.length);
      return;
    }
  }
}

/**
 * @param params the values, changed in place: the channel by its name in the catalogue
 * @param catalogue the catalogue
 */
function localizeChannel(
  params: Record<string, string | number>,
  catalogue: SubjectCatalogue,
): void {
  const channel = params['channel'];
  if (typeof channel !== 'string' || channel.trim() === '') return;
  const key = `decision.channel.${channel}`;
  if (catalogue.has(key)) params['channel'] = catalogue.t(key);
}

/** The choice of a text for a value the report does not carry: `{device, select, none {} …}`. */
const NONE = 'none';

/**
 * @param kind the report's kind
 * @param params the values, changed in place: a decision closed elsewhere without a device takes
 *               the choice that writes none, so no empty brackets stand in the subject
 */
function defaultDevice(kind: string, params: Record<string, string | number>): void {
  if (kind !== 'decision.closed_elsewhere') return;
  const device = params['device'];
  if (device === undefined || (typeof device === 'string' && device.trim() === '')) {
    params['device'] = NONE;
  }
}

/** The text that counts what a cleanup can delete; the counts it takes are read from it. */
const CLEANUP_WHAT = 'system.cleanup.summary.what';

/** A count a text writes: `{name, plural,`. */
const PLURAL = /\{\s*(\w+)\s*,\s*plural\s*,/g;

/**
 * @param kind the report's kind
 * @param params the values, changed in place: what a cleanup can delete, written from its counts
 * @param catalogue the catalogue
 */
function localizeCleanupCounts(
  kind: string,
  params: Record<string, string | number>,
  catalogue: SubjectCatalogue,
): void {
  if (kind !== 'system.cleanup_due' || 'what' in params || !catalogue.has(CLEANUP_WHAT)) return;
  const counts: Record<string, number> = {};
  // Read without values, the text shows the counts it takes.
  for (const [, name] of catalogue.t(CLEANUP_WHAT).matchAll(PLURAL)) {
    const count = params[name];
    counts[name] = typeof count === 'number' ? count : 0;
  }
  // A count of none is left out; the separator of the one that then leads goes with it.
  const what = catalogue.t(CLEANUP_WHAT, counts).replace(/^[\s\u00b7]+/, '');
  if (what !== '') params['what'] = what;
}

/**
 * @param report a report
 * @param catalogue the catalogue of the chosen language
 * @returns its subject in that language, or the served subject where the client cannot write it
 */
export function reportSubject(report: SubjectSource, catalogue: SubjectCatalogue): string {
  const served = report.subject ?? '';
  const kind = report.kind ?? '';
  const key = `report.subject.${kind.replaceAll('.', '_')}`;
  if (!kind || !report.subject_params || !catalogue.has(key)) return served;
  const params = plainParams(report.subject_params);
  defaultDevice(kind, params);
  localizeCleanupCounts(kind, params, catalogue);
  // Read without values, the text shows what it chooses its wording by.
  if (!choosesByKnownValues(catalogue.t(key), params)) return served;
  localizeBranched(kind, params, catalogue);
  localizeChannel(params, catalogue);
  const written = catalogue.t(key, params);
  // A placeholder left over is a value the report does not carry: the served subject says more.
  return written.includes('{') ? served : written;
}
