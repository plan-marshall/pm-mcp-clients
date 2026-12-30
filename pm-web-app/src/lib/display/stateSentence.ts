/**
 * The state of a plan in one sentence, as a row of a list says it (shared/time.adoc, The State in
 * One Sentence): derived from what the row carries, its activity (`phase_state`) and the short form
 * of its first open wait. The wait whose group counts the present second speaks, so the sentence
 * and the parts of the time never disagree.
 *
 * `pm-api` derives the same sentence in Java (`StateSentence`) for the terminal client. One table of
 * cases, `pm-api/src/test/resources/time/state-sentence-cases.json`, holds both to one result.
 */

/** The parts of the time, in the one order of every place: what the operator can change first. */
export const TIME_GROUPS = [
  'operator',
  'build',
  'models',
  'external',
  'other_work',
  'paused',
  'asleep',
  'runtime',
] as const;

/** One part of the time. */
export type TimeGroup = (typeof TIME_GROUPS)[number];

/** The sign of each part, and the one where UTF-8 is missing. What was not measured is no part. */
const SIGNS: Record<TimeGroup | 'unmeasured', readonly [sign: string, plain: string]> = {
  operator: ['!', '!'],
  build: ['\u2261', '='],
  models: ['\u25b6', '|'],
  external: ['\u2197', '@'],
  other_work: ['\u00bb', '&'],
  paused: ['\u2016', '||'],
  asleep: ['z', 'z'],
  runtime: ['\u00b7', '-'],
  unmeasured: ['?', '?'],
};

/** The short form of a plan's first open wait, as a row carries it (`wait`). */
export interface RowWait {
  /** The part the wait counts for; one this client does not know is kept as text. */
  group: string;
  /** Why the plan waits; one this client does not know is kept as text. */
  reason?: string | null;
}

/** The sentence of a row. */
export interface StateSentence {
  /** The catalogue key of the sentence. */
  key: string;
  /** Whether the plan is pausing, so that its point stands before the sentence. */
  pausing: boolean;
  /** Whether the plan is paused beside the wait that speaks. */
  also_paused: boolean;
  /**
   * Which instant the time of the sentence counts from: the start of the row's wait, the instant
   * the plan entered its state, or the hold's own record because the row's wait is another one.
   */
  time_from: 'wait' | 'state' | 'hold';
}

/** The reasons of a wait for the operator that are a hold, not a question. */
export const HOLD_REASONS: ReadonlySet<string> = new Set(['integrity_hold', 'condition_hold', 'stalled']);
const KEY_HELD = 'common.time.state.held';
const KEY_UNRECORDED = 'common.time.state.unrecorded';
const KEY_WORKS = 'common.time.now.runtime';

/**
 * @param value a part as the runtime wrote it
 * @returns whether this client has words and a sign for it
 */
function isTimeGroup(value: string): value is TimeGroup {
  return (TIME_GROUPS as readonly string[]).includes(value);
}

/**
 * @param part a part of the time, or `unmeasured`
 * @param plain whether UTF-8 is missing
 * @returns the sign of the part, or the empty text for a part this client does not know
 */
export function timeGroupSign(part: string, plain = false): string {
  if (part !== 'unmeasured' && !isTimeGroup(part)) return '';
  return SIGNS[part][plain ? 1 : 0];
}

/**
 * @param group the part the present second counts for
 * @param decisionKnown whether what waits for the operator is known to be a decision
 * @returns the key of the sentence of that part
 */
function keyOf(group: TimeGroup, decisionKnown: boolean): string {
  if (group === 'operator' && decisionKnown) return 'common.time.state.decision';
  return group === 'build' ? 'common.time.state.build' : `common.time.now.${group}`;
}

/**
 * @param phaseState the plan's activity, or `null`
 * @param decisionKnown whether what waits for the operator is known to be a decision
 * @returns the key of the sentence of a row that carries no wait
 */
function keyWithoutWait(phaseState: string | null, decisionKnown: boolean): string {
  if (phaseState === 'paused') return keyOf('paused', decisionKnown);
  if (phaseState === 'waiting_for_you') return keyOf('operator', decisionKnown);
  return keyOf('runtime', decisionKnown);
}

/**
 * Derives the sentence of a row.
 *
 * @param phaseState the plan's activity, or `null` where the runtime sends none
 * @param wait the short form of the plan's first open wait, or `null` while nothing waits
 * @param decisionKnown whether the place knows that what waits for the operator is a decision
 * @param unmeasured whether the row says that the state waits for something no writer recorded (`unmeasured: true`);
 *   where nothing else speaks, the plan then waits and does not work
 * @returns the sentence
 */
export function stateSentenceOf(
  phaseState: string | null | undefined,
  wait: RowWait | null | undefined,
  decisionKnown: boolean,
  unmeasured: boolean | null | undefined,
): StateSentence {
  const state = phaseState ?? null;
  const open = wait ?? null;
  const hold = open !== null && open.group === 'operator' && HOLD_REASONS.has(open.reason ?? '');
  if (state === 'held') {
    return { key: KEY_HELD, pausing: false, also_paused: false, time_from: hold ? 'wait' : 'hold' };
  }
  if (hold) {
    return { key: KEY_HELD, pausing: false, also_paused: false, time_from: 'wait' };
  }
  const pausing = state === 'pausing';
  if (open === null) {
    const key = keyWithoutWait(state, decisionKnown);
    return {
      key: unmeasured === true && key === KEY_WORKS ? KEY_UNRECORDED : key,
      pausing,
      also_paused: false,
      time_from: 'state',
    };
  }
  if (!isTimeGroup(open.group)) {
    const key = state === null ? keyOf('runtime', decisionKnown) : `state.plan.${state}`;
    return { key, pausing, also_paused: false, time_from: 'wait' };
  }
  return {
    key: keyOf(open.group, decisionKnown),
    pausing,
    also_paused: state === 'paused' && open.group !== 'paused',
    time_from: 'wait',
  };
}
