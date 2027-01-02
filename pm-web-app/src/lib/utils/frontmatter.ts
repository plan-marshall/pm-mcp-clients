/**
 * The frontmatter of a workflow unit, read from and written into the unit's text, in core's
 * grammar: a closed, line-oriented subset of YAML between two lines `---`, the first of which is
 * the first line of the file (pm-mcp-core `pm-workflow/doc/developer/workflow-dsl.adoc`,
 * `#unit-frontmatter`, and `UnitFrontmatterReader`).
 *
 * The designer shows the frontmatter as a panel kept in step with the text both ways. The text
 * stays the one source: the panel reads this parse and writes only the lines it edits, so a
 * comment, an unknown field, or a description the panel does not model survives an edit.
 */

/** One entry or exit of a unit's interface, with its description where it has one. */
export interface InterfaceItem {
  id: string;
  description?: string;
}

/** The frontmatter fields the panel edits; keys it does not edit stay in the text as they stand. */
export interface FrontmatterFields {
  /** `name`: the unit's display name. */
  displayName: string;
  description: string;
  type: string;
  /** The stable icon id the visual language resolves; the schema requires it. */
  icon: string;
  entries: InterfaceItem[];
  exits: InterfaceItem[];
  author: string;
  /** `modification_date`, `YYYY-MM-DD`. */
  modified: string;
  /** `version`, the release the unit was created with or delivered by. */
  release: string;
  signature: string;
}

/** A unit's text split into its frontmatter and its body. */
export interface ParsedUnit {
  /** The workflow header line of the body, or an empty string where the body has none. */
  header: string;
  /** The frontmatter fields; empty ones where the text has no frontmatter. */
  fields: FrontmatterFields;
  hasFrontmatter: boolean;
  /** The original frontmatter block, delimiters included, where the unit has one. */
  rawBlock: string[] | null;
  /** The body's lines after the closing delimiter; all lines where there is no frontmatter. */
  body: string[];
}

/** Where the frontmatter of a unit stands and where each field and row has its line. */
export interface FrontmatterLines {
  /** The 1-based line of the opening delimiter (always 1). */
  from: number;
  /** The 1-based line of the closing delimiter. */
  to: number;
  fields: Record<string, number>;
}

const OPEN = '---';

const SCALAR_FIELDS: Array<[keyof Omit<FrontmatterFields, 'entries' | 'exits'>, string]> = [
  ['displayName', 'name'],
  ['description', 'description'],
  ['type', 'type'],
  ['icon', 'icon'],
  ['author', 'author'],
  ['modified', 'modification_date'],
  ['release', 'version'],
  ['signature', 'signature'],
];

/** The order of core's printer (WorkflowPrinter.printFrontmatter): a field added stands at its place. */
const KEY_ORDER: string[] = [
  'name',
  'description',
  'type',
  'icon',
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
  'modification_date',
  'version',
  'author',
  'signature',
];

/** The YAML indicators a plain value may not start with (UnitFrontmatterReader.INDICATORS). */
const INDICATORS = '-?:,[]{}#&*!|>\'"%@`';

/** @returns the empty frontmatter the panel shows for a unit that has none */
export function emptyFrontmatter(): FrontmatterFields {
  return {
    displayName: '',
    description: '',
    type: 'subworkflow',
    icon: 'workflow.default',
    entries: [],
    exits: [],
    author: '',
    modified: '',
    release: '',
    signature: '',
  };
}

/**
 * @param text a text from a file, a paste, a stored draft or the runtime
 * @returns the text with the line ends the editor counts with, so a place in it is the same place in
 *   the text
 */
export function withEditorLineEnds(text: string): string {
  return text.replaceAll('\r\n', '\n').replaceAll('\r', '\n');
}

/**
 * @param text a unit's text
 * @returns the unit id from its `workflow <id> version <n> format <n>` header, or null
 */
export function unitNameOf(text: string): string | null {
  const lines = text.split('\n').map((line) => (line.endsWith('\r') ? line.slice(0, -1) : line));
  let index = 0;
  // The body starts below the frontmatter where the text opens one (closed or not); the lexer
  // skips blank lines and comments before the header.
  if (lines[0] === OPEN) {
    const close = lines.indexOf(OPEN, 1);
    index = close > 0 ? close + 1 : 1;
  }
  while (index < lines.length) {
    const line = lines[index];
    if (line.trim() === '' || line.trimStart().startsWith('#')) {
      index++;
      continue;
    }
    // An unclosed frontmatter still holds field lines before its header; skip those too.
    if (lines[0] === OPEN && !lines.includes(OPEN, 1) && /^[A-Za-z][\w-]*:/.test(line)) {
      index++;
      continue;
    }
    const match = /^workflow\s+(\S+)/.exec(line);
    return match?.[1] ?? null;
  }
  return null;
}

/** @param value a value a frontmatter line carries @returns whether it can be written plain */
export function isPlain(value: string): boolean {
  return (
    value.length > 0 &&
    !value.startsWith(' ') &&
    !value.endsWith(' ') &&
    !INDICATORS.includes(value.charAt(0)) &&
    !value.includes(': ') &&
    !value.includes(' #')
  );
}

/**
 * @param value a field or description value
 * @returns the value on one line, as core's grammar carries it (no line breaks or tabs inside)
 */
function oneLine(value: string): string {
  const parts = value.split(/\r\n|\r|\n/);
  if (parts.length === 1) return value.replaceAll('\t', ' ');
  return parts
    .map((part) => part.replaceAll('\t', ' ').trim())
    .join(' ')
    .trim();
}

/**
 * Writes a value the way core's printer does: plain when a plain scalar can carry it
 * (UnitFrontmatterReader.isPlain), double-quoted with `\"` and `\\` escaped otherwise.
 *
 * @param value the value
 * @returns the scalar text for the frontmatter line
 */
export function scalarText(value: string): string {
  const text = oneLine(value);
  if (isPlain(text)) return text;
  const escaped = text.replace(/["\\]/g, String.raw`\$&`);
  return `"${escaped}"`;
}

/**
 * Reads the scalar after `key: `. A double-quoted value unescapes `\"` and `\\`; a malformed one is
 * returned as it stands, so the validation can name the line.
 *
 * @param raw the value text after `key: `
 * @returns the value
 */
function scalarValue(raw: string): string {
  if (!raw.startsWith('"')) return raw;
  const quoted = /^"((?:[^"\\]|\\["\\])*)"$/.exec(raw);
  return quoted ? quoted[1].replaceAll(/\\(["\\])/g, '$1') : raw;
}

/**
 * @param line a line of the block at column 1
 * @returns the key and the raw value after `key: `, or null where the line is no field line
 */
function fieldLine(line: string): { key: string; raw: string } | null {
  const colon = line.indexOf(':');
  if (colon <= 0) return null;
  const key = line.slice(0, colon);
  if (!/^[A-Za-z][A-Za-z0-9_-]*$/.test(key)) return null;
  const rest = line.slice(colon + 1);
  if (rest.length === 0) return { key, raw: '' };
  if (!rest.startsWith(' ')) return null;
  return { key, raw: rest.slice(1) };
}

/**
 * Reads the block's lines into the fields. The first occurrence of a field wins, as core refuses a
 * repeated single key.
 *
 * @param lines the frontmatter body, without delimiters
 * @param fields the fields to fill
 */
const FIELD_KEYS: Record<string, keyof Omit<FrontmatterFields, 'entries' | 'exits'>> = {
  name: 'displayName',
  description: 'description',
  type: 'type',
  icon: 'icon',
  author: 'author',
  modification_date: 'modified',
  version: 'release',
  signature: 'signature',
};

const LINE_FIELD_TARGETS: Record<string, string> = Object.fromEntries(
  SCALAR_FIELDS.map(([field, key]) => [key, field]),
);

function isInterfaceKey(key: string): key is 'entry' | 'exit' {
  return key === 'entry' || key === 'exit';
}

function isDescriptionKey(key: string): key is 'entry_description' | 'exit_description' {
  return key === 'entry_description' || key === 'exit_description';
}

function addInterfaceRow(
  fields: FrontmatterFields,
  key: 'entry' | 'exit',
  value: string,
): InterfaceItem {
  const item: InterfaceItem = { id: value };
  (key === 'entry' ? fields.entries : fields.exits).push(item);
  return item;
}

function applyDescription(
  current: InterfaceItem | null,
  key: 'entry_description' | 'exit_description',
  value: string,
  previousKey: string,
): void {
  const wanted = key === 'entry_description' ? 'entry' : 'exit';
  if (current && previousKey === wanted && current.description === undefined) {
    current.description = value;
  }
}

function readFields(lines: string[], fields: FrontmatterFields): void {
  const seen = new Set<string>();
  let current: InterfaceItem | null = null;
  let previousKey = '';
  for (const line of lines) {
    const parsed = fieldLine(line);
    if (!parsed) continue;
    const { key, raw } = parsed;
    const value = scalarValue(raw);
    if (isInterfaceKey(key)) {
      current = addInterfaceRow(fields, key, value);
      previousKey = key;
      seen.add(key);
      continue;
    }
    if (isDescriptionKey(key)) {
      applyDescription(current, key, value, previousKey);
      previousKey = key;
      continue;
    }
    const target = FIELD_KEYS[key];
    if (target !== undefined && !seen.has(key)) {
      seen.add(key);
      fields[target] = value;
    }
    current = null;
    previousKey = key;
  }
}

/** @param lines the text's lines @returns the workflow header line, or an empty string */
function workflowHeaderOf(lines: string[]): string {
  return lines.find((line) => /^workflow\s+\S+/.test(line)) ?? '';
}

/**
 * @param text a unit's text
 * @returns whether the text opens a frontmatter (`---` at line 1) that is never closed
 */
export function isUnclosed(text: string): boolean {
  const lines = text.split('\n');
  return lines[0] === OPEN && !lines.includes(OPEN, 1);
}

/**
 * Reads a unit's text into its frontmatter fields and body.
 *
 * The frontmatter opens at line 1 with `---` and closes at the next line `---`; the
 * `workflow <id> version <n> format <n>` header stands in the body below it.
 *
 * @param text the unit's text
 * @returns the parsed unit
 */
export function parseUnit(text: string): ParsedUnit {
  const lines = text.split('\n');
  const fields = emptyFrontmatter();
  const opening = lines[0] === OPEN;
  const closeIndex = opening ? lines.findIndex((line, index) => index > 0 && line === OPEN) : -1;
  if (!opening || closeIndex === -1) {
    return {
      header: workflowHeaderOf(lines),
      fields,
      hasFrontmatter: false,
      rawBlock: null,
      body: lines,
    };
  }
  const rawBlock = lines.slice(0, closeIndex + 1);
  readFields(lines.slice(1, closeIndex), fields);
  const body = lines.slice(closeIndex + 1);
  return {
    header: workflowHeaderOf(body),
    fields,
    hasFrontmatter: true,
    rawBlock,
    body,
  };
}

/**
 * Renders a parsed unit back to text.
 *
 * The frontmatter block is returned exactly as it was read; the panel's edits go through
 * {@link editFrontmatter}, which changes only the lines a field owns.
 *
 * @param unit the parsed unit
 * @returns the unit's text
 */
export function serialiseUnit(unit: ParsedUnit): string {
  if (unit.rawBlock) return [...unit.rawBlock, ...unit.body].join('\n');
  return unit.body.join('\n');
}

/**
 * @param line a frontmatter line
 * @returns the key at column 1 of the line, or null
 */
function keyOf(line: string): string | null {
  const parsed = fieldLine(line);
  return parsed ? parsed.key : null;
}

/**
 * @param block the frontmatter body, without delimiters
 * @param key a field's wire key
 * @returns the index of the field's line, or -1 where the block has none
 */
function scalarLine(block: string[], key: string): number {
  return block.findIndex((line) => keyOf(line) === key);
}

/**
 * @param key a wire key
 * @returns where the key stands in core's canonical order
 */
function rankOf(key: string): number {
  const index = KEY_ORDER.indexOf(key);
  return index < 0 ? KEY_ORDER.length : index;
}

/**
 * Inserts a field line at its canonical place among the block's lines.
 *
 * @param block the frontmatter body, without delimiters
 * @param key the new field's wire key
 * @param line the field's line
 */
function insertField(block: string[], key: string, line: string): void {
  const rank = rankOf(key);
  const index = block.findIndex((existing) => {
    const existingKey = keyOf(existing);
    return existingKey !== null && rankOf(existingKey) > rank;
  });
  if (index === -1) block.push(line);
  else block.splice(index, 0, line);
}

/**
 * @param key a wire key @param value a value @returns the field's line as core writes it
 */
function fieldText(key: string, value: string): string {
  const text = oneLine(value);
  return text.length === 0 ? `${key}:` : `${key}: ${scalarText(text)}`;
}

/**
 * Replaces a scalar field's line, or adds the field at its canonical place.
 *
 * @param block the frontmatter body, without delimiters
 * @param key the field's wire key
 * @param value its new value
 */
function writeScalar(block: string[], key: string, value: string): void {
  const line = fieldText(key, value);
  const index = scalarLine(block, key);
  if (index === -1) {
    if (value.length > 0) insertField(block, key, line);
    return;
  }
  block[index] = line;
}

interface Row {
  kind: 'entry' | 'exit';
  id: string;
  description?: string;
  /** Index of the row's first line in the block. */
  start: number;
  /** Number of lines the row takes (1 or 2). */
  count: number;
}

/**
 * @param line a line of the block @returns whether it opens an entry or exit row
 */
function rowKindOf(line: string): 'entry' | 'exit' | null {
  const parsed = fieldLine(line);
  if (parsed && (parsed.key === 'entry' || parsed.key === 'exit')) {
    return parsed.key;
  }
  return null;
}

/**
 * @param block the frontmatter body, without delimiters
 * @returns the entry and exit rows with their places in the block
 */
function interfaceRows(block: string[]): Row[] {
  const rows: Row[] = [];
  for (let index = 0; index < block.length; index++) {
    const kind = rowKindOf(block[index]);
    if (!kind) continue;
    const parsed = fieldLine(block[index])!;
    const row: Row = { kind, id: scalarValue(parsed.raw), start: index, count: 1 };
    const next = index + 1 < block.length ? fieldLine(block[index + 1]) : null;
    if (next?.key === `${kind}_description`) {
      row.description = scalarValue(next.raw);
      row.count = 2;
    }
    rows.push(row);
    index += row.count - 1;
  }
  return rows;
}

/**
 * Matches the descriptions of the old rows to new ids: by id first, then a renamed row keeps the
 * description of the old row at its position where that row's id disappeared.
 *
 * @param rows the rows as they stood, with their ids and descriptions
 * @param ids the ids as they are now
 * @returns the ids with the description each row keeps
 */
export function withDescriptions(rows: InterfaceItem[], ids: string[]): InterfaceItem[] {
  const used = new Set<number>();
  const result: InterfaceItem[] = ids.map((id) => ({ id }));
  // First by id: an unchanged row keeps its own description wherever it stands now.
  ids.forEach((id, index) => {
    const match = rows.findIndex((row, rowIndex) => !used.has(rowIndex) && row.id === id);
    if (match >= 0) {
      used.add(match);
      if (rows[match].description !== undefined)
        result[index].description = rows[match].description;
    }
  });
  // Then a renamed row keeps the description of the old row at its position where that id is gone.
  ids.forEach((id, index) => {
    if (used.has(index) || result[index].description !== undefined) return;
    const matched = rows.some(
      (row, rowIndex) =>
        used.has(rowIndex) && result.findIndex((item) => item.id === row.id) === index,
    );
    if (matched) return;
    const row = rows[index];
    if (row && !used.has(index) && !ids.includes(row.id)) {
      used.add(index);
      if (row.description !== undefined) result[index].description = row.description;
    }
  });
  return result;
}

/**
 * Writes the edited interface rows into the block, changing only the lines of rows that changed:
 * an edited row stays where it stands, a removed row loses its lines and a new row stands after
 * the last row of its kind, or at its canonical place where its kind has none.
 *
 * @param block the frontmatter body, without delimiters
 * @param kind entries or exits
 * @param items the edited rows of that kind
 */
function matchInterfaceRows(
  rows: Row[],
  items: InterfaceItem[],
  matched: InterfaceItem[],
): { oldOfNew: Array<number | null>; usedRows: Set<number> } {
  const oldOfNew: Array<number | null> = new Array(items.length).fill(null);
  const usedRows = new Set<number>();
  items.forEach((item, itemIndex) => {
    const idMatch = rows.findIndex(
      (row, rowIndex) => !usedRows.has(rowIndex) && row.id === item.id,
    );
    if (idMatch >= 0) {
      oldOfNew[itemIndex] = idMatch;
      usedRows.add(idMatch);
    }
  });
  items.forEach((item, itemIndex) => {
    if (oldOfNew[itemIndex] !== null) return;
    const sameId = rows.some((row) => row.id === item.id);
    if (sameId) {
      assignRowWithSameId(rows, items, matched, itemIndex, oldOfNew, usedRows);
      return;
    }
    const candidate = rows[itemIndex];
    if (
      candidate &&
      !usedRows.has(itemIndex) &&
      !items.some((other) => other.id === candidate.id)
    ) {
      oldOfNew[itemIndex] = itemIndex;
      usedRows.add(itemIndex);
    }
  });
  return { oldOfNew, usedRows };
}

function assignRowWithSameId(
  rows: Row[],
  items: InterfaceItem[],
  matched: InterfaceItem[],
  itemIndex: number,
  oldOfNew: Array<number | null>,
  usedRows: Set<number>,
): void {
  const item = items[itemIndex];
  // A repeated id (typing a letter): take the next unused row at its position or by description.
  const siblingIndex = items.findIndex(
    (other, otherIndex) => otherIndex < itemIndex && other.id === item.id,
  );
  const wantedDescription = matched[itemIndex].description;
  const candidate = rows.findIndex(
    (row, rowIndex) =>
      !usedRows.has(rowIndex) &&
      row.id === rows[siblingIndex]?.id &&
      (wantedDescription === undefined || row.description === wantedDescription),
  );
  if (candidate >= 0) {
    oldOfNew[itemIndex] = candidate;
    usedRows.add(candidate);
  }
}

function replacementsOf(
  rows: Row[],
  items: InterfaceItem[],
  oldOfNew: Array<number | null>,
  usedRows: Set<number>,
  kind: 'entry' | 'exit',
): { removal: Set<number>; replacements: Map<number, string[]> } {
  const removal = new Set<number>();
  const replacements = new Map<number, string[]>();
  rows.forEach((row, rowIndex) => {
    if (!usedRows.has(rowIndex)) {
      removal.add(row.start);
      return;
    }
    const item = items[oldOfNew.indexOf(rowIndex)];
    const description = oneLine(item.description ?? '');
    if (item.id === row.id && description === (row.description ?? '')) return;
    const lines = [fieldText(kind, item.id)];
    if (description.length > 0) lines.push(fieldText(`${kind}_description`, description));
    replacements.set(row.start, lines);
  });
  return { removal, replacements };
}

function insertionPoint(
  block: string[],
  rows: Row[],
  kind: 'entry' | 'exit',
): { lastRowOfKind: number; firstRowOfOther: number } {
  const otherRows = interfaceRows(block).filter(
    (row) => row.kind === (kind === 'entry' ? 'exit' : 'entry'),
  );
  if (rows.length > 0) {
    return { lastRowOfKind: rows.at(-1)?.start ?? -1, firstRowOfOther: -1 };
  }
  if (kind === 'exit' && otherRows.length > 0) {
    return { lastRowOfKind: otherRows.at(-1)?.start ?? -1, firstRowOfOther: -1 };
  }
  return { lastRowOfKind: -1, firstRowOfOther: otherRows[0]?.start ?? -1 };
}

function newRowsFor(
  items: InterfaceItem[],
  oldOfNew: Array<number | null>,
  kind: 'entry' | 'exit',
): string[] {
  const newLines: string[] = [];
  items.forEach((item, itemIndex) => {
    if (oldOfNew[itemIndex] !== null) return;
    const description = oneLine(item.description ?? '');
    newLines.push(fieldText(kind, item.id));
    if (description.length > 0) newLines.push(fieldText(`${kind}_description`, description));
  });
  return newLines;
}

interface RowRebuild {
  rows: Row[];
  removal: Set<number>;
  replacements: Map<number, string[]>;
  newLines: string[];
  lastRowOfKind: number;
  firstRowOfOther: number;
  kind: 'entry' | 'exit';
}

function appendRow(output: string[], block: string[], rebuild: RowRebuild, rowIndex: number): void {
  const row = rebuild.rows[rowIndex];
  if (!rebuild.removal.has(row.start)) {
    const replacement = rebuild.replacements.get(row.start);
    output.push(...(replacement ?? block.slice(row.start, row.start + row.count)));
  }
  if (rebuild.newLines.length > 0 && row.start === rebuild.lastRowOfKind) {
    output.push(...rebuild.newLines.splice(0));
  }
}

function appendMissingRows(output: string[], rebuild: RowRebuild): void {
  if (rebuild.newLines.length === 0) return;
  // No row of the kind yet: insert at its canonical place (after the icon, before reads/inputs
  // and the later fields), the entries before the exits.
  const key = rebuild.kind === 'entry' ? 'entry' : 'exit';
  const rank = rankOf(key);
  let at = output.findIndex((line) => {
    const existing = keyOf(line);
    return existing !== null && rankOf(existing) > rank;
  });
  if (at < 0) at = output.length;
  output.splice(at, 0, ...rebuild.newLines.splice(0));
}

function rebuildBlock(block: string[], rebuild: RowRebuild): string[] {
  const output: string[] = [];
  const rowStartToRow = new Map<number, number>();
  rebuild.rows.forEach((row, rowIndex) => rowStartToRow.set(row.start, rowIndex));
  let index = 0;
  while (index < block.length) {
    const rowIndex = rowStartToRow.get(index);
    if (rowIndex !== undefined) {
      appendRow(output, block, rebuild, rowIndex);
      index += rebuild.rows[rowIndex].count;
      continue;
    }
    if (rebuild.newLines.length > 0 && index === rebuild.firstRowOfOther) {
      output.push(...rebuild.newLines.splice(0));
    }
    output.push(block[index]);
    index += 1;
  }
  appendMissingRows(output, rebuild);
  return output;
}

function writeInterfaceKind(block: string[], kind: 'entry' | 'exit', items: InterfaceItem[]): void {
  const rows = interfaceRows(block).filter((row) => row.kind === kind);
  const oldItems = rows.map((row) =>
    row.description !== undefined ? { id: row.id, description: row.description } : { id: row.id },
  );
  const matched = withDescriptions(
    oldItems,
    items.map((item) => item.id),
  );
  const { oldOfNew, usedRows } = matchInterfaceRows(rows, items, matched);
  const { removal, replacements } = replacementsOf(rows, items, oldOfNew, usedRows, kind);
  const { lastRowOfKind, firstRowOfOther } = insertionPoint(block, rows, kind);
  const newLines = newRowsFor(items, oldOfNew, kind);
  const output = rebuildBlock(block, {
    rows,
    removal,
    replacements,
    newLines,
    lastRowOfKind,
    firstRowOfOther,
    kind,
  });
  block.splice(0, block.length, ...output);
}

/**
 * Writes the edited fields into the block's lines.
 *
 * @param block the frontmatter body, without delimiters
 * @param fields the edited fields
 * @param before the fields as the block had them
 */
function writeFields(block: string[], fields: FrontmatterFields, before: FrontmatterFields): void {
  for (const [field, key] of SCALAR_FIELDS) {
    // An unchanged field keeps its line as it stands; a required one without a line is added.
    if (fields[field] === before[field] && scalarLine(block, key) >= 0) continue;
    writeScalar(block, key, fields[field]);
  }
  for (const kind of ['entry', 'exit'] as const) {
    const list = kind === 'entry' ? fields.entries : fields.exits;
    const oldList = kind === 'entry' ? before.entries : before.exits;
    const changed =
      JSON.stringify(list.map((item) => [item.id, item.description ?? ''])) !==
      JSON.stringify(oldList.map((item) => [item.id, item.description ?? '']));
    if (changed) writeInterfaceKind(block, kind, list);
  }
}

/**
 * Writes fields as a fresh frontmatter block, in core's canonical order.
 *
 * @param fields the fields to write
 * @returns the block's lines, including both delimiters
 */
function serialiseFrontmatter(fields: FrontmatterFields): string[] {
  const block: string[] = [OPEN];
  block.push(
    fieldText('name', fields.displayName),
    fieldText('description', fields.description),
    fieldText('type', fields.type),
    fieldText('icon', fields.icon),
  );
  for (const entry of fields.entries) {
    block.push(fieldText('entry', entry.id));
    if (entry.description) block.push(fieldText('entry_description', entry.description));
  }
  for (const exit of fields.exits) {
    block.push(fieldText('exit', exit.id));
    if (exit.description) block.push(fieldText('exit_description', exit.description));
  }
  block.push(
    fieldText('modification_date', fields.modified),
    fieldText('version', fields.release),
    fieldText('author', fields.author),
  );
  if (fields.signature) block.push(fieldText('signature', fields.signature));
  block.push(OPEN);
  return block;
}

/**
 * Applies an edit to a unit's frontmatter and returns the new text.
 *
 * Only the lines of the fields the edit changed are rewritten, and a required field without a line
 * gets one at its canonical place; an unknown field and a key the panel does not edit stay in
 * place.
 *
 * @param text the unit's text
 * @param edit the change to the fields
 * @param create whether to add a frontmatter to a unit that has none
 * @returns the unit's text with the edit applied
 */
export function editFrontmatter(
  text: string,
  edit: (fields: FrontmatterFields) => void,
  create = false,
): string {
  if (isUnclosed(text)) return text;
  const parsed = parseUnit(text);
  const fields: FrontmatterFields = {
    ...parsed.fields,
    entries: parsed.fields.entries.map((entry) => ({ ...entry })),
    exits: parsed.fields.exits.map((entry) => ({ ...entry })),
  };
  edit(fields);

  if (!parsed.hasFrontmatter || !parsed.rawBlock) {
    if (!create) return text;
    const block = serialiseFrontmatter(fields);
    const lines = text.split('\n');
    return [...block, ...lines].join('\n');
  }

  const block = parsed.rawBlock.slice(1, -1);
  writeFields(block, fields, parsed.fields);

  return [OPEN, ...block, OPEN, ...parsed.body].join('\n');
}

/**
 * @param unit a parsed unit
 * @returns where in the unit's frontmatter block its signature stands, or null where there is
 *   none; a value may stand on such a line alone, and a line without any value is no signature
 */
function signatureLine(unit: ParsedUnit): number | null {
  const block = unit.rawBlock ?? [];
  const index = scalarLine(block, 'signature');
  if (index < 0) return null;
  return unit.fields.signature ? index : null;
}

/**
 * @param text a unit's text
 * @returns whether the text carries a signature
 */
export function hasSignature(text: string): boolean {
  return signatureLine(parseUnit(text)) !== null;
}

/**
 * Marks the fields an edit sets: the day's date and the runtime's version, and drops a signature
 * that no longer covers the text.
 *
 * @param text the unit's text
 * @param modificationDate the modification date, `YYYY-MM-DD`
 * @param release the runtime's release
 * @returns the unit's text with the fields set
 */
export function touchFrontmatter(text: string, modificationDate: string, release: string): string {
  const unit = parseUnit(text);
  const signature = signatureLine(unit);
  const unsigned =
    signature !== null && unit.rawBlock
      ? serialiseUnit({
          ...unit,
          rawBlock: unit.rawBlock.toSpliced(signature, 1),
        })
      : text;
  return editFrontmatter(unsigned, (fields) => {
    fields.modified = modificationDate;
    fields.release = release;
  });
}

/**
 * Finds the caret's place again after the frontmatter was stamped. Below the frontmatter the caret
 * keeps its distance to the end of the text; inside it, its line and its column, further up by the
 * signature's line where that above it was dropped.
 *
 * @param before the text before the stamp
 * @param after the text after the stamp
 * @param offset the caret's offset in the text before the stamp
 * @returns the caret's offset in the text after the stamp
 */
export function caretAfterStamp(before: string, after: string, offset: number): number {
  const unit = parseUnit(before);
  const bodyText = unit.body.join('\n');
  const bodyStart = unit.hasFrontmatter ? before.length - bodyText.length : 0;
  if (offset >= bodyStart) {
    const afterBodyStart = after.length - bodyText.length;
    return Math.max(afterBodyStart, after.length - (before.length - offset));
  }

  const above = before.slice(0, offset).split('\n');
  let line = above.length - 1;
  let column = above[line].length;
  const signature = signatureLine(unit);
  if (signature !== null && !hasSignature(after)) {
    if (line > signature) line -= 1;
    else if (line === signature) {
      line = signature;
      column = 0;
    }
  }
  const lines = after.split('\n');
  const start = lines.slice(0, line).reduce((length, text) => length + text.length + 1, 0);
  return start + Math.min(column, (lines[line] ?? '').length);
}

/**
 * @param text a unit's text
 * @returns where the frontmatter stands and where each field and row has its line, or null where
 *   the text has no frontmatter
 */
interface FrontmatterLineState {
  row: string | null;
  kind: string | null;
}

function recordFrontmatterLine(
  line: string,
  fields: Record<string, number>,
  lineNumber: number,
  state: FrontmatterLineState,
): void {
  const iface = /^(entry|exit):\s*(\S+)/.exec(line);
  if (iface) {
    const key = `${iface[1]}:${iface[2]}`;
    fields[key] ??= lineNumber;
    state.row = key;
    state.kind = iface[1];
    return;
  }
  const description = /^(entry|exit)_description:/.exec(line);
  if (description) {
    if (state.row !== null && description[1] === state.kind) {
      fields[`${state.row}-description`] ??= lineNumber;
    }
    state.row = null;
    state.kind = null;
    return;
  }
  state.row = null;
  state.kind = null;
  const scalar = /^([A-Za-z][A-Za-z0-9_-]*):/.exec(line);
  const target = scalar === null ? undefined : LINE_FIELD_TARGETS[scalar[1]];
  if (target !== undefined) fields[target] ??= lineNumber;
}

export function frontmatterLines(text: string): FrontmatterLines | null {
  const parsed = parseUnit(text);
  if (!parsed.hasFrontmatter || parsed.rawBlock === null) return null;
  const close = parsed.rawBlock.length - 1;
  const fields: Record<string, number> = {};
  const state: FrontmatterLineState = { row: null, kind: null };
  for (let index = 1; index < close; index++) {
    recordFrontmatterLine(parsed.rawBlock[index], fields, index + 1, state);
  }
  return { from: 1, to: close + 1, fields };
}
