/**
 * Core's rules for the frontmatter of a workflow unit, written down for the tests.
 *
 * The client never decides whether a unit is valid, the runtime does. The tests hold what the
 * client writes against these rules, so that a text of the designer is one core reads.
 *
 * Source: `UnitFrontmatterReader` of `pm-mcp-core` and its guide
 * `pm-workflow/doc/developer/workflow-dsl.adoc#unit-frontmatter` (_Format_, _Fields_), ADR
 * `workflow-dsl/005-frontmatter-read-by-its-own-line-parser.adoc`.
 */

/** What core says about a frontmatter: where it refuses it and why. */
export interface FrontmatterRefusal {
  line: number;
  reason: string;
}

/** The example of core's guide, § The Unit Frontmatter, with a body of its own. */
export const CORE_EXAMPLE = [
  '---',
  'name: Commit and Push',
  "description: Commits the changes of the plan's worktree and pushes its branch as the push mode says.",
  'type: subworkflow',
  'icon: git.commit',
  'entry: commit',
  'entry_description: The worktree holds the changes to commit, or is clean.',
  'exit: done',
  'exit_description: Commit and push are settled; the result record says what was committed, pushed, or landed.',
  'reads_config: project.review.currency',
  'reads_fact: push_remote',
  'input: push_mode',
  'input_type: enum[push|no_push]',
  'input_description: Whether the branch is pushed.',
  'input: attempts',
  'input_type: int[1..5]',
  'input_default: 2',
  'modification_date: 2026-10-14',
  'version: 1.0.0',
  'author: plan-marshall',
  '---',
  'workflow git.commit_and_push version 1 format 1',
  'scope subworkflow',
  'entry commit -> git.inspect-worktree',
  '',
].join('\n');

const ONCE = ['name', 'description', 'type', 'icon', 'modification_date', 'version', 'author'];
const KEYS = new Set([
  ...ONCE,
  'signature',
  'entry',
  'entry_description',
  'exit',
  'exit_description',
  'reads_config',
  'reads_fact',
  'input',
  'input_type',
  'input_default',
  'input_fallback',
  'input_description',
  'slot',
  'slot_type',
  'slot_description',
]);
/** The keys that stand directly below one of the named keys. */
const BELOW: Record<string, string[]> = {
  entry_description: ['entry'],
  exit_description: ['exit'],
  input_type: ['input'],
  input_default: ['input_type'],
  input_fallback: ['input_type', 'input_default'],
  input_description: ['input_type', 'input_default', 'input_fallback'],
  slot_type: ['slot'],
  slot_description: ['slot_type'],
};
/** The characters a plain value may not start with. */
const INDICATORS = '-?:,[]{}#&*!|>\'"%@`';
/** The checks of the fields the designer writes; a length counts code points. */
const FIELDS: Record<string, (value: string) => boolean> = {
  name: (value) => lengthIn(value, 3, 100),
  description: (value) => lengthIn(value, 1, 1000),
  type: (value) =>
    ['workflow', 'recipe', 'subworkflow', 'system', 'task', 'instance'].includes(value),
  icon: (value) => /^[a-z][a-z0-9._-]{0,63}$/.test(value) && !value.includes('..'),
  entry: (value) => /^[a-z][a-z0-9_-]{0,31}$/.test(value),
  exit: (value) => /^[a-z][a-z0-9_-]{0,31}$/.test(value) && value !== 'stepped_out',
  entry_description: (value) => lengthIn(value, 1, 500),
  exit_description: (value) => lengthIn(value, 1, 500),
  modification_date: (value) => {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
    const parsed = Date.parse(`${value}T00:00:00Z`);
    return (
      !Number.isNaN(parsed) &&
      new Date(parsed).toISOString().slice(0, 10) === value &&
      value <= new Date().toISOString().slice(0, 10)
    );
  },
  version: (value) => value.length <= 64 && /^\d+\.\d+\.\d+(-[A-Za-z0-9.-]+)?$/.test(value),
  author: (value) => lengthIn(value, 1, 100),
};

function lengthIn(value: string, min: number, max: number): boolean {
  const length = [...value].length;
  return length >= min && length <= max;
}

/** @returns the value a line carries, or null where core refuses how it is written */
function valueOf(raw: string, key: string): string | null {
  if (raw.startsWith('"')) {
    const quoted = /^"((?:[^"\\]|\\["\\])*)"$/.exec(raw);
    return quoted ? quoted[1].replace(/\\(["\\])/g, '$1') : null;
  }
  if (key === 'input_default' && /^\[.*\]$/.test(raw)) return raw;
  const plain =
    raw.trim() === raw &&
    raw !== '' &&
    !INDICATORS.includes(raw[0]) &&
    !raw.includes(': ') &&
    !raw.includes(' #');
  return plain ? raw : null;
}

/** @returns why core refuses one line of the block, or null */
function inputDefaultRefusal(type: string, value: string): string | null {
  if (type.startsWith('enum[') && type.endsWith(']')) {
    return type.slice(5, -1).split('|').includes(value)
      ? null
      : 'the input_default lies outside the input type';
  }
  if (type.startsWith('list<enum[') && type.endsWith(']>')) {
    if (!/^\[.*\]$/.test(value)) return 'the input_default is no list of enum values';
    const allowed = type.slice(10, -2).split('|');
    const items = value
      .slice(1, -1)
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item.length > 0);
    return items.every((item) => allowed.includes(item)) && new Set(items).size === items.length
      ? null
      : 'the input_default lies outside the input type';
  }
  if (type === 'int' || type.startsWith('int[')) {
    if (!/^(?:0|[1-9]\d*)$/.test(value)) return 'the input_default is no integer';
    const bounds = /^int\[(\d+)\.\.(\d+)\]$/.exec(type);
    const number = Number(value);
    return bounds && (number < Number(bounds[1]) || number > Number(bounds[2]))
      ? 'the input_default lies outside the input type'
      : null;
  }
  return 'the input_default lies outside the input type';
}

function lineRefusal(
  line: string,
  previous: string,
  seen: Map<string, string[]>,
  inputType: { value: string },
): string | null {
  if (line === '') return 'a blank line';
  if (line.startsWith(' ')) return 'an indented line';
  if (/[\p{Cc}\p{Cf}\p{Zl}\p{Zp}]/u.test(line)) return 'a refused character';
  const field = /^([^:]*):(?: (.*))?$/.exec(line);
  if (!field) return 'not key: value';
  const [, key, raw] = field;
  if (!KEYS.has(key)) return `the unknown key ${key}`;
  if (BELOW[key] && !BELOW[key].includes(previous)) return `${key} stands out of its order`;
  const value = raw === undefined ? '' : valueOf(raw, key);
  if (value === null) return `the value of ${key} needs quoting`;
  const before = seen.get(key) ?? [];
  if ((ONCE.includes(key) || key === 'signature') && before.length > 0) return `${key} is repeated`;
  if ((key === 'entry' || key === 'exit') && before.includes(value)) return `${key} ${value} twice`;
  if (key === 'input_type') inputType.value = value;
  if (key === 'input_default') {
    const refusal = inputDefaultRefusal(inputType.value, value);
    if (refusal) return refusal;
  }
  seen.set(key, [...before, value]);
  if (FIELDS[key] && !FIELDS[key](value)) return `the field ${key}`;
  return null;
}

/**
 * Holds the frontmatter of a unit against core's rules; the first refusal wins, as in core.
 *
 * @param text the unit's text
 * @returns the refusal, or null for a frontmatter core reads
 */
export function coreRefusal(text: string): FrontmatterRefusal | null {
  const lines = text.split('\n');
  if (lines[0] !== '---') return { line: 1, reason: 'the first line is not ---' };
  const close = lines.indexOf('---', 1);
  if (close < 0) return { line: lines.length, reason: 'the frontmatter is not closed' };
  const seen = new Map<string, string[]>();
  let previous = '';
  const inputType = { value: '' };
  for (let index = 1; index < close; index++) {
    const reason = lineRefusal(lines[index], previous, seen, inputType);
    if (reason) return { line: index + 1, reason };
    previous = lines[index].split(':', 1)[0];
  }
  const missing = ONCE.find((key) => !seen.has(key));
  if (missing) return { line: close + 1, reason: `the key ${missing} is missing` };
  const header = lines.slice(close + 1).find((line) => line.trim() !== '' && !/^\s*#/.test(line));
  return /^\s*workflow\s+\S+\s+version\s+\d+\s+format\s+\d+/.test(header ?? '')
    ? null
    : { line: close + 2, reason: 'the body does not open with its header' };
}
