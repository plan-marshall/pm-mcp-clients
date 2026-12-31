/**
 * The frontmatter of a workflow unit, read from and written into the unit's text.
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

/** The frontmatter fields the panel edits; unknown fields are kept as they are. */
export interface FrontmatterFields {
  displayName: string;
  description: string;
  type: string;
  /** The stable icon id the visual language resolves; the schema requires it. */
  icon: string;
  entries: InterfaceItem[];
  exits: InterfaceItem[];
  author: string;
  modified: string;
  release: string;
  signature: string;
  /** Fields this client does not edit, kept with their values. */
  extras: Array<[string, string]>;
}

/** A unit's text split into its header, frontmatter, and body. */
export interface ParsedUnit {
  header: string;
  /** Lines after the header, before the opening delimiter. */
  preface: string[];
  fields: FrontmatterFields;
  hasFrontmatter: boolean;
  /** The original frontmatter block, delimiters included, where the unit has one. */
  rawBlock: string[] | null;
  /** The body's lines, starting with the closing delimiter where there is frontmatter. */
  body: string[];
}

const OPEN = '---';
type ScalarField =
  'displayName' | 'description' | 'type' | 'icon' | 'author' | 'modified' | 'release' | 'signature';

const SCALAR_FIELDS: Array<[ScalarField, string]> = [
  ['displayName', 'name'],
  ['description', 'description'],
  ['type', 'type'],
  ['icon', 'icon'],
  ['author', 'author'],
  ['modified', 'modified'],
  ['release', 'release'],
  ['signature', 'signature'],
];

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
    extras: [],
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

/** @param text the unit's text @returns the unit name from its header, or null */
export function unitNameOf(text: string): string | null {
  const header = text.split('\n', 1)[0] ?? '';
  const match = /^workflow\s+(\S+)/.exec(header.trim());
  return match?.[1] ?? null;
}

/** @param unit a parsed unit @returns the key/value line's key */
function scalarKey(line: string): string | null {
  const match = /^([A-Za-z][\w.-]*)\s*:\s?(.*)$/.exec(line);
  return match?.[1] ?? null;
}

/** An entry's or an exit's line; an indented one is text of the line above it. */
const INTERFACE_LINE = /^(entry|exit)\s+(\S+)\s*$/;

/** @param line a line of the block @returns whether it starts an entry or an exit */
function isInterfaceLine(line: string): boolean {
  return INTERFACE_LINE.test(line);
}

/** @param line a line of the block @returns whether it continues the line above it */
function isContinuation(line: string): boolean {
  return /^\s+\S/.test(line);
}

/** @returns the index of the opening delimiter, or -1 where there is none */
function openingDelimiter(lines: string[]): number {
  let index = 1;
  while (index < lines.length && lines[index].trim() === '') index++;
  return lines[index]?.trim() === OPEN ? index : -1;
}

/**
 * Reads the block's lines into the fields.
 *
 * @param lines the frontmatter body, without delimiters
 * @param fields the fields to fill
 */
function readFields(lines: string[], fields: FrontmatterFields): void {
  let currentInterface: InterfaceItem | null = null;
  for (const raw of lines) {
    const line = raw.trimEnd();
    const interfaceMatch = INTERFACE_LINE.exec(line);
    if (interfaceMatch) {
      const item: InterfaceItem = { id: interfaceMatch[2] };
      (interfaceMatch[1] === 'entry' ? fields.entries : fields.exits).push(item);
      currentInterface = item;
      continue;
    }
    const key = scalarKey(line);
    if (key) {
      currentInterface = null;
      readScalar(key, line.slice(line.indexOf(':') + 1).trim(), fields);
      continue;
    }
    if (currentInterface && line.trim().length > 0) {
      currentInterface.description = currentInterface.description
        ? `${currentInterface.description}\n${line.trim()}`
        : line.trim();
    }
  }
}

/**
 * @param key the field's wire key
 * @param value its value
 * @param fields the fields to write into
 */
function readScalar(key: string, value: string, fields: FrontmatterFields): void {
  if (key === 'name') fields.displayName = value;
  else if (key === 'description') fields.description = value;
  else if (key === 'type') fields.type = value;
  else if (key === 'icon') fields.icon = value;
  else if (key === 'author') fields.author = value;
  else if (key === 'modified') fields.modified = value;
  else if (key === 'release') fields.release = value;
  else if (key === 'signature') fields.signature = value;
  else fields.extras.push([key, value]);
}

/**
 * Reads a unit's text into its header, frontmatter fields, and body.
 *
 * The opening delimiter is accepted only as the first non-blank line after the header, so a `---`
 * pair inside the body is never mistaken for a frontmatter.
 *
 * @param text the unit's text
 * @returns the parsed unit
 */
export function parseUnit(text: string): ParsedUnit {
  const lines = text.split('\n');
  const header = lines[0] ?? '';
  const fields = emptyFrontmatter();
  const openIndex = openingDelimiter(lines);
  if (openIndex === -1) {
    return {
      header,
      preface: [],
      fields,
      hasFrontmatter: false,
      rawBlock: null,
      body: lines.slice(1),
    };
  }
  const closeIndex = lines.findIndex((line, index) => index > openIndex && line.trim() === OPEN);
  if (closeIndex === -1) {
    return {
      header,
      preface: [],
      fields,
      hasFrontmatter: false,
      rawBlock: null,
      body: lines.slice(1),
    };
  }

  readFields(lines.slice(openIndex + 1, closeIndex), fields);

  return {
    header,
    preface: lines.slice(1, openIndex),
    fields,
    hasFrontmatter: true,
    rawBlock: lines.slice(openIndex, closeIndex + 1),
    body: lines.slice(closeIndex),
  };
}

/**
 * Writes fields as a fresh frontmatter block.
 *
 * @param fields the fields to write
 * @returns the block's lines, including both delimiters
 */
function serialiseFrontmatter(fields: FrontmatterFields): string[] {
  const block: string[] = [OPEN];
  block.push(
    `name: ${fields.displayName}`.trimEnd(),
    `description: ${fields.description}`.trimEnd(),
    `type: ${fields.type}`.trimEnd(),
    `icon: ${fields.icon}`.trimEnd(),
  );
  for (const entry of fields.entries) {
    block.push(
      `entry ${entry.id}`.trimEnd(),
      ...(entry.description ? entry.description.split('\n').map((line) => `  ${line}`) : []),
    );
  }
  for (const exit of fields.exits) {
    block.push(
      `exit ${exit.id}`.trimEnd(),
      ...(exit.description ? exit.description.split('\n').map((line) => `  ${line}`) : []),
    );
  }
  block.push(
    `author: ${fields.author}`.trimEnd(),
    `modified: ${fields.modified}`.trimEnd(),
    `release: ${fields.release}`.trimEnd(),
  );
  if (fields.signature) block.push(`signature: ${fields.signature}`.trimEnd());
  for (const [key, value] of fields.extras) {
    block.push(`${key}: ${value}`.trimEnd());
  }
  block.push(OPEN);
  return block;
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
  if (unit.rawBlock) {
    return [unit.header, ...unit.preface, ...unit.rawBlock, ...unit.body.slice(1)].join('\n');
  }
  return [unit.header, ...unit.preface, ...unit.body].join('\n');
}

/**
 * @param block lines of the frontmatter
 * @param key a field's wire key
 * @returns the index of the field's line, or -1 where the block has none; an indented line belongs to
 *   the line above it and is no field, whatever it begins with
 */
function scalarLine(block: string[], key: string): number {
  return block.findIndex((line) => scalarKey(line) === key);
}

/**
 * @param block lines of the frontmatter
 * @param index the index of a field's line
 * @returns how many lines it takes with the indented ones below it, blank ones between them included
 */
function linesOf(block: string[], index: number): number {
  let last = index;
  for (let next = index + 1; next < block.length; next++) {
    if (isContinuation(block[next])) last = next;
    else if (block[next].trim() !== '') break;
  }
  return last - index + 1;
}

/**
 * @param unit a parsed unit
 * @returns where in the unit's frontmatter block its signature stands and how many lines it takes,
 *   the indented ones below it included, or null where there is none; a value may stand on such a
 *   line alone, and a line without any value is no signature
 */
function signatureLines(unit: ParsedUnit): { index: number; count: number } | null {
  const block = unit.rawBlock ?? [];
  const index = scalarLine(block, 'signature');
  if (index < 0) return null;
  const count = linesOf(block, index);
  return unit.fields.signature || count > 1 ? { index, count } : null;
}

/**
 * @param text a unit's text
 * @returns whether the text carries a signature
 */
export function hasSignature(text: string): boolean {
  return signatureLines(parseUnit(text)) !== null;
}

/**
 * Replaces a scalar field's line. An indented line below it is not part of the value the panel
 * read, so it stays in the text: whether it may stand there is a finding of the validation.
 *
 * @param block the frontmatter body, without delimiters
 * @param key the field's wire key
 * @param value its new value
 */
function writeScalar(block: string[], key: string, value: string): void {
  const index = scalarLine(block, key);
  if (index === -1) {
    if (value.length > 0) block.push(`${key}: ${value}`);
    return;
  }
  block[index] = value.length > 0 ? `${key}: ${value}` : `${key}:`;
}

/**
 * Replaces the interface lines (entries and exits) and their descriptions.
 *
 * @param block the frontmatter body, without delimiters
 * @param fields the fields to write
 */
function withoutInterfaceLines(block: string[]): { kept: string[]; first: number } {
  const kept: string[] = [];
  let first = -1;
  for (let index = 0; index < block.length; index++) {
    if (!isInterfaceLine(block[index])) {
      kept.push(block[index]);
      continue;
    }
    if (first < 0) first = kept.length;
    index += linesOf(block, index) - 1;
  }
  return { kept, first };
}

/**
 * @param fields the fields to write
 * @returns the entry and exit lines with their descriptions
 */
function interfaceLinesOf(fields: FrontmatterFields): string[] {
  const lines: string[] = [];
  const push = (kind: 'entry' | 'exit', item: InterfaceItem): void => {
    lines.push(`${kind} ${item.id}`);
    if (item.description) {
      for (const line of item.description.split('\n')) lines.push(`  ${line}`);
    }
  };
  for (const entry of fields.entries) push('entry', entry);
  for (const exit of fields.exits) push('exit', exit);
  return lines;
}

function writeInterface(block: string[], fields: FrontmatterFields): void {
  const { kept, first } = withoutInterfaceLines(block);
  const interfaceLines = interfaceLinesOf(fields);
  const position = first >= 0 ? Math.min(first, kept.length) : kept.length;
  kept.splice(position, 0, ...interfaceLines);
  block.splice(0, block.length, ...kept);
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
  const interfaceChanged =
    JSON.stringify(fields.entries) !== JSON.stringify(before.entries) ||
    JSON.stringify(fields.exits) !== JSON.stringify(before.exits);
  if (interfaceChanged) writeInterface(block, fields);
}

/**
 * Applies an edit to a unit's frontmatter and returns the new text.
 *
 * Only the lines of the fields the edit changed are rewritten, and a required field without a line
 * gets one; a comment, an unknown field, or a
 * description the panel does not model stays in place.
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
  const parsed = parseUnit(text);
  const fields: FrontmatterFields = {
    ...parsed.fields,
    entries: parsed.fields.entries.map((entry) => ({ ...entry })),
    exits: parsed.fields.exits.map((entry) => ({ ...entry })),
    extras: parsed.fields.extras.map(([key, value]) => [key, value]),
  };
  edit(fields);

  if (!parsed.hasFrontmatter || !parsed.rawBlock) {
    if (!create) return text;
    const block = serialiseFrontmatter(fields);
    const lines = text.split('\n');
    return [lines[0], ...block, ...lines.slice(1)].join('\n');
  }

  const block = parsed.rawBlock.slice(1, -1);
  writeFields(block, fields, parsed.fields);

  return [parsed.header, ...parsed.preface, OPEN, ...block, ...parsed.body].join('\n');
}

/**
 * Marks the fields an edit sets: the day's date and the runtime's release, and drops a
 * signature that no longer covers the text.
 *
 * @param text the unit's text
 * @param modified the modification date, `YYYY-MM-DD`
 * @param release the runtime's release
 * @returns the unit's text with the fields set
 */
export function touchFrontmatter(text: string, modified: string, release: string): string {
  const unit = parseUnit(text);
  const signature = signatureLines(unit);
  const unsigned =
    signature && unit.rawBlock
      ? serialiseUnit({
          ...unit,
          rawBlock: unit.rawBlock.toSpliced(signature.index, signature.count),
        })
      : text;
  return editFrontmatter(unsigned, (fields) => {
    fields.modified = modified;
    fields.release = release;
  });
}

/**
 * Finds the caret's place again after the frontmatter was stamped. Below the frontmatter the caret
 * keeps its distance to the end of the text; inside it, its line and its column, further up by the
 * signature's lines where those above it were dropped.
 *
 * @param before the text before the stamp
 * @param after the text after the stamp
 * @param offset the caret's offset in the text before the stamp
 * @returns the caret's offset in the text after the stamp
 */
export function caretAfterStamp(before: string, after: string, offset: number): number {
  const unit = parseUnit(before);
  const toEnd = before.length - offset;
  if (toEnd <= unit.body.join('\n').length) return Math.max(0, after.length - toEnd);

  const above = before.slice(0, offset).split('\n');
  let line = above.length - 1;
  let column = above[line].length;
  const signature = signatureLines(unit);
  if (signature && !hasSignature(after)) {
    const signatureLine = 1 + unit.preface.length + signature.index;
    if (line >= signatureLine + signature.count) line -= signature.count;
    else if (line >= signatureLine) {
      line = signatureLine;
      column = 0;
    }
  }
  const lines = after.split('\n');
  const start = lines.slice(0, line).reduce((length, text) => length + text.length + 1, 0);
  return start + Math.min(column, (lines[line] ?? '').length);
}
