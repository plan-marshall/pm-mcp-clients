/**
 * What a state the runtime works in shows, read from the fields the state serves: the items it
 * checks, each with its own mark; the sentence of a record it reports as finished; and the links
 * that are an operator's acts.
 *
 * The words are the catalogue's, so a German page reads German; a sentence of the runtime is never
 * taken for one.
 */

/** The catalogue, as the builders read it. */
export interface WorkingCatalogue {
  /** The catalogue's translator, as the `t` store hands it out. */
  t: (key: string, params?: Record<string, string | number>) => string;
  /** Whether the catalogue carries a key. */
  has: (key: string) => boolean;
}

/** How far one item of a check is. */
export type WorkingMark = 'running' | 'ok' | 'failed';

/** One item a working state checks. */
export interface WorkingItem {
  /** The item's key in the list. */
  id: string;
  /** Its name. */
  name: string;
  /** How far it is. */
  mark: WorkingMark;
  /** How far it is, in words. */
  word: string;
}

/** The outcomes of a job: the engine reports them, no operator chooses one. */
export const JOB_OUTCOMES: ReadonlySet<string> = new Set(['submitted', 'infeasible', 'lost']);

/** The words of each mark of a check. */
const MARK_KEYS: Readonly<Record<WorkingMark, string>> = {
  running: 'onboard.harness.probe.checking',
  ok: 'onboard.providers.verify.ready',
  failed: 'onboard.providers.verify.not_ready',
};

/** The records whose sentence the catalogue keeps under another id than their state's. */
const OWN_DONE_KEYS: Readonly<Record<string, string>> = {
  'roles.validate': 'onboard.roles.write.done',
};

/**
 * @param value a member of a state
 * @returns the member as a record, or `null` where it is none
 */
function recordOf(value: unknown): Record<string, unknown> | null {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : null;
}

/**
 * @param ready whether the item is ready, where the state says so
 * @returns the item's mark: running until the state says one or the other
 */
function markOf(ready: unknown): WorkingMark {
  if (ready === true) return 'ok';
  return ready === false ? 'failed' : 'running';
}

/**
 * @param provider a provider, by its id or by the name the runtime reports
 * @param catalogue the catalogue
 * @returns the provider's name
 */
function providerName(provider: string, catalogue: WorkingCatalogue): string {
  const key = `onboard.provider.${provider}`;
  return catalogue.has(key) ? catalogue.t(key) : provider;
}

/**
 * The items a working state checks: the providers of its list. A state that names none has no
 * list.
 *
 * @param state the state the runtime reports
 * @param catalogue the catalogue
 * @returns one item per provider the state names, in the runtime's order
 */
export function workingItems(
  state: Record<string, unknown> | null,
  catalogue: WorkingCatalogue,
): WorkingItem[] {
  if (!Array.isArray(state?.providers)) return [];
  const items: WorkingItem[] = [];
  for (const entry of state.providers) {
    const provider = recordOf(entry)?.provider;
    if (typeof provider !== 'string' || provider === '') continue;
    const mark = markOf(recordOf(entry)?.ready);
    items.push({
      id: provider,
      name: providerName(provider, catalogue),
      mark,
      word: catalogue.t(MARK_KEYS[mark]),
    });
  }
  return items;
}

/** One check of a harness: its line under the harness. */
export interface HarnessCheckLine {
  /** The check's key in the list. */
  id: string;
  /** How far it is. */
  mark: WorkingMark;
  /** The check, or what it found, in words. */
  text: string;
  /**
   * The result in one word, for a check that has ended and whose text is only its name: the mark
   * beside it is then the one place that says the result, and is named by it.
   */
  result?: string;
}

/** One harness the check runs for, with its checks. */
export interface HarnessCheck extends WorkingItem {
  /** Whether it is the default harness. */
  isDefault: boolean;
  /** Its checks, in the runtime's order. */
  lines: HarnessCheckLine[];
}

/** What a check that has ended found, in words of its own, where the catalogue has them. */
const CHECK_RESULT_KEYS: Readonly<Record<string, Partial<Record<WorkingMark, string>>>> = {
  login: {
    ok: 'onboard.harness.probe.logged_in',
    failed: 'onboard.harness.probe.not_logged_in',
  },
};

/** The result of a check that has ended, in one word. */
const CHECK_ENDED_KEYS: Readonly<Partial<Record<WorkingMark, string>>> = {
  ok: 'onboard.harness.verify.result.passed',
  failed: 'onboard.harness.verify.result.failed',
};

/**
 * @param checkId the check's id
 * @param mark how far it is
 * @param catalogue the catalogue
 * @returns the check's result in one word, or `undefined` while it runs and where its text says it
 */
function checkResult(
  checkId: string,
  mark: WorkingMark,
  catalogue: WorkingCatalogue,
): string | undefined {
  const key = CHECK_ENDED_KEYS[mark];
  return key === undefined || CHECK_RESULT_KEYS[checkId]?.[mark] !== undefined
    ? undefined
    : catalogue.t(key);
}

/**
 * @param result the result a check reports (`pass`, `fail`), as the event `check.result` names it
 * @returns the check's mark: running until it reports one or the other
 */
function checkMarkOf(result: unknown): WorkingMark {
  if (result === 'pass') return 'ok';
  return result === 'fail' ? 'failed' : 'running';
}

/**
 * @param checkId the check's id
 * @param mark how far it is
 * @param catalogue the catalogue
 * @returns what the check found where the catalogue says it, else the check's name, else its id
 */
function checkText(checkId: string, mark: WorkingMark, catalogue: WorkingCatalogue): string {
  const found = CHECK_RESULT_KEYS[checkId]?.[mark];
  if (found !== undefined) return catalogue.t(found);
  const name = `onboard.harness.check.${checkId}`;
  return catalogue.has(name) ? catalogue.t(name) : checkId;
}

/**
 * The harnesses the check runs for, each with its checks (`onboarding.adoc`, Check): one block per
 * chosen harness, each check a line that turns from running to passed or failed. The state says
 * them in `harnesses[]` (`harness_id`, `name`, `default`, `ready`) with `checks[]` (`check_id`,
 * `result`, as the event `check.result` names them); a state that names no harness has no block.
 *
 * @param state the state the runtime reports
 * @param catalogue the catalogue
 * @returns one item per harness, in the runtime's order
 */
export function harnessCheckItems(
  state: Record<string, unknown> | null,
  catalogue: WorkingCatalogue,
): HarnessCheck[] {
  if (!Array.isArray(state?.harnesses)) return [];
  const items: HarnessCheck[] = [];
  for (const entry of state.harnesses) {
    const harness = recordOf(entry);
    const id = harness?.harness_id;
    if (typeof id !== 'string' || id === '') continue;
    const checks: unknown[] = Array.isArray(harness?.checks) ? harness.checks : [];
    const lines: HarnessCheckLine[] = [];
    for (const check of checks) {
      const checkId = recordOf(check)?.check_id;
      if (typeof checkId !== 'string' || checkId === '') continue;
      const mark = checkMarkOf(recordOf(check)?.result);
      lines.push({
        id: checkId,
        mark,
        text: checkText(checkId, mark, catalogue),
        result: checkResult(checkId, mark, catalogue),
      });
    }
    const mark = markOf(harness?.ready);
    items.push({
      id,
      name: typeof harness?.name === 'string' && harness.name !== '' ? harness.name : id,
      mark,
      word: catalogue.t(HARNESS_MARK_KEYS[mark]),
      isDefault: harness?.default === true,
      lines,
    });
  }
  return items;
}

/** How far the check of one harness is, as a catalogue key. */
const HARNESS_MARK_KEYS: Readonly<Record<WorkingMark, string>> = {
  running: 'onboard.harness.probe.checking',
  ok: 'onboard.harness.probe.ready',
  failed: 'onboard.harness.probe.not_ready',
};

/**
 * What the model probe of each enrolled harness found, one line per harness: how many models it
 * lists, or that it cannot list them (onboarding.adoc, Models and Advice). A state that names no
 * harnesses has no such lines.
 *
 * @param state the state the runtime reports
 * @param catalogue the catalogue
 * @returns one finished item per harness, in the runtime's order
 */
export function modelProbeItems(
  state: Record<string, unknown> | null,
  catalogue: WorkingCatalogue,
): WorkingItem[] {
  if (!Array.isArray(state?.harnesses)) return [];
  const models: unknown[] = Array.isArray(state.models) ? state.models : [];
  const items: WorkingItem[] = [];
  for (const entry of state.harnesses) {
    const harness = recordOf(entry);
    const id = harness?.harness_id;
    if (typeof id !== 'string' || id === '') continue;
    const listed = models.filter((model) => {
      const row = recordOf(model);
      return row?.harness_id === id && row.source === 'probe';
    }).length;
    items.push({
      id,
      name: typeof harness?.name === 'string' && harness.name !== '' ? harness.name : id,
      mark: 'ok',
      word:
        listed > 0
          ? catalogue.t('onboard.catalogue.models.listed', { count: listed })
          : catalogue.t('onboard.catalogue.models.cannot_list'),
    });
  }
  return items;
}

/**
 * @param record the figures of a record
 * @param catalogue the catalogue
 * @returns the enrolled harnesses by name and version, the default marked, or `null` for none
 */
function harnessNames(record: Record<string, unknown>, catalogue: WorkingCatalogue): string | null {
  if (!Array.isArray(record.harnesses)) return null;
  return record.harnesses
    .map((entry) => recordOf(entry) ?? {})
    .map((harness) => {
      const named = [harness.name, harness.version]
        .filter((part) => typeof part === 'string' && part !== '')
        .join(' ');
      return harness.default === true
        ? `${named} (${catalogue.t('onboard.harness.choose.default')})`
        : named;
    })
    .join(', ');
}

/**
 * @param record the figures of a record
 * @param catalogue the catalogue
 * @returns the recorded providers by name, each with the way it is reached, or `null` for none
 */
function providerNames(
  record: Record<string, unknown>,
  catalogue: WorkingCatalogue,
): string | null {
  if (!Array.isArray(record.providers)) return null;
  return record.providers
    .map((entry) => recordOf(entry) ?? {})
    .map((provider) => {
      const id = typeof provider.provider === 'string' ? provider.provider : '';
      const name = providerName(id, catalogue);
      return typeof provider.variant === 'string' && provider.variant !== ''
        ? `${name} (${provider.variant})`
        : name;
    })
    .join(', ');
}

/**
 * The figures of the record a state reports as finished, as the parameters of a catalogue text:
 * its scalars, and the names its lists stand for.
 *
 * @param state the state the runtime reports
 * @param catalogue the catalogue
 * @returns the parameters, or `null` where the state reports no finished record
 */
export function recordedFacts(
  state: Record<string, unknown> | null,
  catalogue: WorkingCatalogue,
): Record<string, string | number> | null {
  const record = recordOf(state?.recorded);
  if (!record) return null;
  const facts: Record<string, string | number> = {};
  for (const [name, value] of Object.entries(record)) {
    if (typeof value === 'string' || typeof value === 'number') facts[name] = value;
  }
  const names = harnessNames(record, catalogue);
  if (names !== null) facts.names = names;
  const providers = providerNames(record, catalogue);
  if (providers !== null) facts.providers = providers;
  return facts;
}

/**
 * The sentence of a finished record, written from its figures: the catalogue's `done` text of the
 * state, or the plain word that it is recorded where that text asks for a figure the record does
 * not carry.
 *
 * @param state the state the runtime reports
 * @param catalogue the catalogue
 * @returns the sentence, or `null` where the state reports no finished record
 */
export function recordedSentence(
  state: Record<string, unknown> | null,
  catalogue: WorkingCatalogue,
): string | null {
  const facts = recordedFacts(state, catalogue);
  if (facts === null) return null;
  const stateId = typeof state?.state === 'string' ? state.state : '';
  const key = OWN_DONE_KEYS[stateId] ?? `onboard.${stateId}.done`;
  const sentence = catalogue.has(key) ? catalogue.t(key, facts) : '';
  return sentence.trim().length > 0 && !sentence.includes('{')
    ? sentence
    : catalogue.t('web.onboard.recorded');
}

/**
 * The links of a working state that are an operator's acts: none where the runtime itself works,
 * and none of a job's outcomes, which the engine reports and nobody chooses.
 *
 * @param state the state the runtime reports
 * @param links the links the state offers
 * @returns the links to draw as acts
 */
export function operatorActs<T extends { id: string }>(
  state: Record<string, unknown> | null,
  links: readonly T[],
): T[] {
  const kind = recordOf(recordOf(state?.operator)?.state)?.kind;
  if (kind === 'working') return [];
  return links.filter((link) => !JOB_OUTCOMES.has(link.id));
}
