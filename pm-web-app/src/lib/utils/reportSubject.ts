/**
 * @file The subject of a report in the words of the client.
 *
 * The runtime serves a report's subject in one language. The client writes it from the report's
 * kind and its values (`subject_params`) with the catalogue text `report.subject.<kind>`, so the
 * list reads in the language the operator chose (reports.adoc, The Subject). The served subject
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

/** How a plan ends on the wire: `PlanOutcome` of the contract, which a test compares with this list. */
export const PLAN_OUTCOMES: readonly string[] = [
  'merged',
  'no_change',
  'handed_back',
  'returned',
  'cancelled',
  'abandoned',
  'released',
  'aborted',
];

/** How an epic ends on the wire: `EpicTerminalReason` of the contract, compared by the same test. */
export const EPIC_ENDS: readonly string[] = ['completed', 'cancelled', 'released'];

/** The spoken phrases of a plan's outcome on the wire and the catalogue branch each selects. */
const OUTCOME_SPOKEN = spokenTokens([
  // The runtime still reports this legacy phrase for an ended plan.
  'completed',
  ...PLAN_OUTCOMES,
]);

/** The spoken phrases of an epic's end on the wire and the catalogue branch each selects. */
const END_SPOKEN: ReadonlyArray<[string, string]> = [
  ...spokenTokens([...EPIC_ENDS]),
  // The wire names an abort by an integrity hold; the catalogue has no branch of its own for it.
  ['aborted', 'other'],
];

/** The value a kind carries as a spoken phrase, with the catalogue text that writes it. */
const BRANCHED: Readonly<
  Record<string, { param: string; key: string; spoken: ReadonlyArray<[string, string]> }>
> = {
  'plan.ended': { param: 'outcome', key: 'overview.ended.outcome', spoken: OUTCOME_SPOKEN },
  'epic.ended': { param: 'end', key: 'overview.ended.epic_end', spoken: END_SPOKEN },
};

/**
 * @param tokens the wire tokens
 * @returns each token with its spoken phrase, the longest phrase first, so `no change` wins over a
 *          shorter phrase that starts another
 */
function spokenTokens(tokens: string[]): ReadonlyArray<[string, string]> {
  return tokens
    .map((token): [string, string] => [token.replaceAll('_', ' '), token])
    .sort(([left], [right]) => right.length - left.length);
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
  for (const [phrase, token] of branched.spoken) {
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
  // Read without values, the text shows what it chooses its wording by.
  if (!choosesByKnownValues(catalogue.t(key), params)) return served;
  localizeBranched(kind, params, catalogue);
  localizeChannel(params, catalogue);
  const written = catalogue.t(key, params);
  // A placeholder left over is a value the report does not carry: the served subject says more.
  return written.includes('{') ? served : written;
}
