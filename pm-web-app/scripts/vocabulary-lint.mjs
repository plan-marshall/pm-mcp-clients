import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { parse, parseCss } from 'svelte/compiler';

/**
 * Vocabulary Lint for Web App (components.adoc § #rules).
 *
 * Scans every .svelte file outside src/lib/components/ for raw HTML elements:
 * <button>, <a>, <input>, <textarea>, <select>, including a `<svelte:element this={…}>` whose
 * literal (or conditional, or expression-free template literal) tag names one of them, and for
 * every form that removes the outline outside src/lib/components/:
 *
 *   - in <style> blocks and .css files: `outline` whose every part is `none` or a zero length,
 *     `outline-style: none`, and `outline-width` with a zero length, with or without !important;
 *   - inline on an element or a component: a `style` attribute whose static text removes the
 *     outline, and a `style:outline`, `style:outline-style` or `style:outline-width` directive
 *     with a static value that does.
 *
 * The printed format:
 *
 *   warning: <file>:<line> <rule> — use <Component>
 *   warning: <file>:<line> unparseable — <the parser's message>
 *
 * An `unparseable` line names the parser's message instead of a component, because there is no
 * component to use: the source must parse first. Every finding is also counted in one per-file
 * table whose columns are the rules of `RULES` — the `unparseable` column is always present, even
 * when no file failed to parse — followed by
 * `Total vocabulary findings: <n> (warning|error)`.
 *
 * Exits 0 by default (warnings).
 * Exits 1 on any finding when run with --error.
 */

export const RULES = {
  button: { type: 'element', component: 'Button' },
  a: { type: 'element', component: 'Link' },
  input: { type: 'element', component: 'TextField' },
  textarea: { type: 'element', component: 'TextArea' },
  select: { type: 'element', component: 'SelectField' },
  'outline: none': { type: 'css', component: 'tokens.css (--focus-ring)' },
  unparseable: { type: 'syntax', component: 'valid syntax' },
};

export const RULE_NAMES = Object.keys(RULES);

const RAW_ELEMENTS = new Set(
  Object.entries(RULES)
    .filter(([_, rule]) => rule.type === 'element')
    .map(([name]) => name),
);

/**
 * Computes 1-based line number from a character offset.
 *
 * @param {string} source
 * @param {number} offset
 * @returns {number}
 */
export function getLineNumber(source, offset) {
  if (offset === null || offset === undefined || offset < 0) return 1;
  return source.slice(0, offset).split('\n').length;
}

/**
 * Normalizes a file path to use forward slashes and be relative to the app root.
 *
 * @param {string} filePath
 * @param {string} appDir
 * @returns {string}
 */
export function normalizePath(filePath, appDir) {
  const rel = appDir ? path.relative(appDir, filePath) : filePath;
  return rel.replace(/\\/g, '/');
}

/**
 * A zero length in any unit: `0`, `0px`, `0rem`, `0.0em`, `.0%`. A non-zero length such as `0.5px`
 * does not match.
 */
const ZERO_LENGTH = /^[+-]?(?:0+(?:\.0*)?|\.0+)(?:[a-z%]*)$/i;

/**
 * Checks whether a declaration removes the outline: `outline` whose every part is `none` or a
 * zero length, `outline-style: none`, or `outline-width` with a zero length. A non-zero width
 * (`outline: 0.5px solid`, `outline: 2px solid transparent`) is not an outline removal.
 *
 * @param {string} property
 * @param {string} value
 * @returns {boolean}
 */
function isOutlineNone(property, value) {
  const name = property?.trim().toLowerCase();
  if (name !== 'outline' && name !== 'outline-style' && name !== 'outline-width') return false;
  if (!value) return false;
  const val = value.replace(/!\s*important/gi, '').trim().toLowerCase();
  if (!val) return false;
  const parts = val.split(/\s+/);
  if (name === 'outline-style') {
    return parts.every((part) => part === 'none');
  }
  if (name === 'outline-width') {
    return parts.every((part) => ZERO_LENGTH.test(part));
  }
  return parts.every((part) => part === 'none' || ZERO_LENGTH.test(part));
}

/**
 * Returns the element names a `<svelte:element this={…}>` tag can statically be: the literal
 * itself, either arm of a conditional, or a template literal without expressions. An expression
 * that resolves at runtime (`this={tag}`, `` this={`h${level}`} ``) names nothing here.
 *
 * @param {object} expression the element's `tag` expression
 * @returns {string[]} the literal names, in source order
 */
function literalTagNames(expression) {
  if (!expression || typeof expression !== 'object') return [];
  if (expression.type === 'Literal' && typeof expression.value === 'string') {
    return [expression.value];
  }
  if (expression.type === 'TemplateLiteral') {
    if (!expression.expressions || expression.expressions.length === 0) {
      return [expression.quasis.map((quasi) => quasi.value.cooked ?? quasi.value.raw).join('')];
    }
    return [];
  }
  if (expression.type === 'ConditionalExpression') {
    return [...literalTagNames(expression.consequent), ...literalTagNames(expression.alternate)];
  }
  return [];
}

/**
 * Returns the static text an expression evaluates to, or null when it is dynamic. A string or a
 * number literal (`{0}`, `{'0'}`) is static; Svelte serialises either into CSS text. A template
 * literal without expressions is static. Any other expression names nothing here.
 *
 * @param {object} expression
 * @returns {string|null}
 */
function staticTextOfExpression(expression) {
  if (
    expression?.type === 'Literal' &&
    (typeof expression.value === 'string' || typeof expression.value === 'number')
  ) {
    return String(expression.value);
  }
  if (expression?.type === 'TemplateLiteral' && expression.expressions?.length === 0) {
    return expression.quasis.map((quasi) => quasi.value.cooked ?? quasi.value.raw).join('');
  }
  return null;
}

/**
 * Returns the static text of an attribute value, or null when any part of it is dynamic.
 * `style="outline: none"` is `[Text]`; `style={'none'}` is one `ExpressionTag` around a literal,
 * and a quoted value holding one expression (`style:outline="{'0'}"`) is an `ExpressionTag` in the
 * array. `style={expr}` and a value-less `Attribute` (true) are dynamic.
 *
 * @param {true|object|Array<object>} value the attribute or directive value
 * @returns {string|null}
 */
function staticTextOfValue(value) {
  if (Array.isArray(value)) {
    let text = '';
    for (const part of value) {
      if (part.type === 'Text') {
        text += part.data;
        continue;
      }
      const partText =
        part.type === 'ExpressionTag' ? staticTextOfExpression(part.expression) : null;
      if (partText === null) return null;
      text += partText;
    }
    return text;
  }
  if (!value || typeof value !== 'object' || value.type !== 'ExpressionTag') return null;
  return staticTextOfExpression(value.expression);
}

/**
 * Splits the static text of a `style` attribute into declarations the way CSS does: a `;` inside
 * a quoted string or a comment does not separate declarations, and a comment is discarded rather
 * than becoming part of a value.
 *
 * @param {string} text
 * @returns {string[]} the declarations, in source order
 */
function splitCssDeclarations(text) {
  const declarations = [];
  let current = '';
  let quote = null;
  let index = 0;
  while (index < text.length) {
    const char = text[index];
    if (quote) {
      current += char;
      if (char === '\\' && index + 1 < text.length) {
        current += text[index + 1];
        index += 2;
        continue;
      }
      if (char === quote) quote = null;
      index += 1;
      continue;
    }
    if (char === '"' || char === "'") {
      quote = char;
      current += char;
      index += 1;
      continue;
    }
    if (char === '/' && text[index + 1] === '*') {
      const end = text.indexOf('*/', index + 2);
      index = end < 0 ? text.length : end + 2;
      continue;
    }
    if (char === ';') {
      declarations.push(current);
      current = '';
      index += 1;
      continue;
    }
    current += char;
    index += 1;
  }
  declarations.push(current);
  return declarations;
}

/**
 * Checks whether the static text of a `style` attribute holds a declaration that removes the
 * outline. A declaration is `property: value`; a part without a colon is ignored.
 *
 * @param {string} text
 * @returns {boolean}
 */
function styleTextRemovesOutline(text) {
  return splitCssDeclarations(text).some((declaration) => {
    const colon = declaration.indexOf(':');
    if (colon < 0) return false;
    return isOutlineNone(declaration.slice(0, colon), declaration.slice(colon + 1));
  });
}

/**
 * Checks whether an element carries an inline style that removes the outline: a `style` attribute
 * whose static text removes it, or a `style:outline*` directive with a static removal value. A
 * dynamic value (`style={expr}`, `style:outline={x}`) names nothing here.
 *
 * @param {Array<object>} attributes the element's attributes and directives
 * @returns {boolean}
 */
function hasInlineOutlineRemoval(attributes) {
  return attributes.some((attribute) => {
    if (attribute.type === 'Attribute' && attribute.name === 'style') {
      const text = staticTextOfValue(attribute.value);
      return text !== null && styleTextRemovesOutline(text);
    }
    if (attribute.type === 'StyleDirective' && attribute.name.startsWith('outline')) {
      const text = staticTextOfValue(attribute.value);
      return text !== null && isOutlineNone(attribute.name, text);
    }
    return false;
  });
}

/**
 * Traverses a Svelte CSS AST looking for outline: none / 0.
 *
 * @param {object} cssAst
 * @param {string} relPath
 * @param {string} source
 * @param {Array<object>} findings
 */
function walkCssAst(cssAst, relPath, source, findings) {
  function visit(node) {
    if (!node || typeof node !== 'object') return;

    if (node.type === 'Declaration') {
      if (isOutlineNone(node.property, node.value)) {
        findings.push({
          file: relPath,
          line: getLineNumber(source, node.start),
          rule: 'outline: none',
          component: RULES['outline: none'].component,
        });
      }
    }

    for (const key of Object.keys(node)) {
      if (key === 'parent') continue;
      const child = node[key];
      if (Array.isArray(child)) {
        for (const item of child) {
          visit(item);
        }
      } else if (child && typeof child === 'object') {
        visit(child);
      }
    }
  }

  visit(cssAst);
}

/**
 * @typedef {Object} Finding
 * @property {string} file
 * @property {number} line
 * @property {string} rule
 * @property {string} component
 */

/**
 * Lints Svelte source code.
 *
 * @param {string} source
 * @param {string} relPath
 * @returns {Finding[]} findings
 */
export function lintSvelteSource(source, relPath = 'anonymous.svelte') {
  const normalized = relPath.replace(/\\/g, '/');
  if (
    normalized.includes('src/lib/components/') ||
    normalized.startsWith('lib/components/') ||
    normalized.startsWith('src/lib/components/')
  ) {
    return [];
  }

  const findings = [];
  let ast;
  try {
    ast = parse(source, { modern: true });
  } catch (err) {
    const line = err.start?.line ?? (err.position ? getLineNumber(source, err.position) : 1);
    const message = err.message || 'Syntax error';
    return [
      {
        file: normalized,
        line,
        rule: 'unparseable',
        component: message,
        message,
      },
    ];
  }

  function elementLine(node) {
    return node.name_loc ? node.name_loc.start.line : getLineNumber(source, node.start);
  }

  function reportRawElement(name, line) {
    findings.push({
      file: normalized,
      line,
      rule: name,
      component: RULES[name].component,
    });
  }

  function walkTemplate(node) {
    if (!node || typeof node !== 'object') return;

    if (node.type === 'RegularElement') {
      const name = node.name?.toLowerCase();
      if (name && RAW_ELEMENTS.has(name)) {
        reportRawElement(name, elementLine(node));
      }
    }

    if (node.type === 'SvelteElement') {
      const line = elementLine(node);
      for (const tag of literalTagNames(node.tag)) {
        const name = tag.toLowerCase();
        if (RAW_ELEMENTS.has(name)) {
          reportRawElement(name, line);
        }
      }
    }

    if (Array.isArray(node.attributes) && hasInlineOutlineRemoval(node.attributes)) {
      findings.push({
        file: normalized,
        line: elementLine(node),
        rule: 'outline: none',
        component: RULES['outline: none'].component,
      });
    }

    for (const key of Object.keys(node)) {
      if (key === 'parent' || key === 'css') continue;
      const child = node[key];
      if (Array.isArray(child)) {
        for (const item of child) {
          walkTemplate(item);
        }
      } else if (child && typeof child === 'object') {
        walkTemplate(child);
      }
    }
  }

  if (ast.fragment) {
    walkTemplate(ast.fragment);
  }

  if (ast.css) {
    walkCssAst(ast.css, normalized, source, findings);
  }

  return findings;
}

/**
 * Lints CSS source code.
 *
 * @param {string} source
 * @param {string} relPath
 * @returns {Finding[]} findings
 */
export function lintCssSource(source, relPath = 'anonymous.css') {
  const normalized = relPath.replace(/\\/g, '/');
  if (normalized.includes('src/lib/components/')) {
    return [];
  }

  const findings = [];
  try {
    const cssAst = parseCss(source);
    walkCssAst(cssAst, normalized, source, findings);
  } catch (err) {
    const line = err.start?.line ?? (err.position ? getLineNumber(source, err.position) : 1);
    const message = err.message || 'CSS syntax error';
    findings.push({
      file: normalized,
      line,
      rule: 'unparseable',
      component: message,
      message,
    });
  }

  return findings;
}

/**
 * Recursively collects files matching a filter.
 *
 * @param {string} dir
 * @param {(filePath: string) => boolean} filter
 * @returns {string[]}
 */
export function collectFiles(dir, filter) {
  if (!fs.existsSync(dir)) return [];
  const results = [];
  const entries = fs.readdirSync(dir, { withFileTypes: true });
  for (const entry of entries) {
    if (entry.name.startsWith('.') || entry.name === 'node_modules') continue;
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...collectFiles(fullPath, filter));
    } else if (entry.isFile() && filter(fullPath)) {
      results.push(fullPath);
    }
  }
  return results;
}

/**
 * Scans the project directory for vocabulary violations.
 *
 * @param {string} appDir
 * @returns {Finding[]} findings sorted by file and line
 */
export function scanProject(appDir) {
  const srcDir = path.join(appDir, 'src');

  const svelteFilter = (filePath) => {
    if (!filePath.endsWith('.svelte')) return false;
    const rel = normalizePath(filePath, appDir);
    if (rel.includes('src/lib/components/')) return false;
    if (rel.includes('src/test/')) return false;
    return true;
  };

  const cssFilter = (filePath) => {
    if (!filePath.endsWith('.css')) return false;
    const rel = normalizePath(filePath, appDir);
    if (rel.includes('src/lib/components/')) return false;
    if (rel.includes('src/test/')) return false;
    return true;
  };

  const svelteFiles = collectFiles(srcDir, svelteFilter);
  const cssFiles = collectFiles(srcDir, cssFilter);

  const findings = [];

  for (const file of svelteFiles) {
    const source = fs.readFileSync(file, 'utf-8');
    const relPath = normalizePath(file, appDir);
    findings.push(...lintSvelteSource(source, relPath));
  }

  for (const file of cssFiles) {
    const source = fs.readFileSync(file, 'utf-8');
    const relPath = normalizePath(file, appDir);
    findings.push(...lintCssSource(source, relPath));
  }

  findings.sort((a, b) => {
    const fileComp = a.file.localeCompare(b.file);
    if (fileComp !== 0) return fileComp;
    return a.line - b.line;
  });

  return findings;
}

/**
 * Groups findings into a baseline object.
 *
 * @param {Array<object>} findings
 * @returns {Record<string, Record<string, number>>}
 */
export function generateBaseline(findings) {
  const baseline = {};
  for (const f of findings) {
    if (!baseline[f.file]) baseline[f.file] = {};
    baseline[f.file][f.rule] = (baseline[f.file][f.rule] || 0) + 1;
  }
  const sorted = {};
  for (const file of Object.keys(baseline).sort()) {
    sorted[file] = baseline[file];
  }
  return sorted;
}

/**
 * Formats findings as a Markdown table.
 *
 * @param {Array<object>} findings
 * @param {string[]} [ruleNames]
 * @returns {string}
 */
export function formatTable(findings, ruleNames = null) {
  // The rule list is read live, not from a snapshot taken at import: a rule added to `RULES` is a
  // column of the next table, even before any finding names it.
  const distinctRules = new Set(Object.keys(RULES));
  for (const f of findings) {
    if (f.rule) {
      distinctRules.add(f.rule);
    }
  }
  const activeRuleNames = ruleNames ?? Array.from(distinctRules);

  const countsByFile = {};
  for (const f of findings) {
    if (!countsByFile[f.file]) {
      countsByFile[f.file] = { total: 0 };
      for (const r of activeRuleNames) {
        countsByFile[f.file][r] = 0;
      }
    }
    countsByFile[f.file][f.rule] = (countsByFile[f.file][f.rule] || 0) + 1;
    countsByFile[f.file].total += 1;
  }

  // Sort files by total descending (worst files first), then by file name
  const sortedFiles = Object.keys(countsByFile).sort((a, b) => {
    const diff = countsByFile[b].total - countsByFile[a].total;
    if (diff !== 0) return diff;
    return a.localeCompare(b);
  });

  const totals = { total: 0 };
  for (const r of activeRuleNames) {
    totals[r] = 0;
  }

  for (const f of sortedFiles) {
    for (const rule of activeRuleNames) {
      totals[rule] += countsByFile[f][rule] || 0;
    }
    totals.total += countsByFile[f].total;
  }

  const lines = [
    `| File | ${activeRuleNames.join(' | ')} | Total |`,
    `| :--- | ${activeRuleNames.map(() => ':-:').join(' | ')} | :---: |`,
  ];

  for (const file of sortedFiles) {
    const c = countsByFile[file];
    const cells = activeRuleNames.map((r) => c[r] || 0);
    lines.push(`| ${file} | ${cells.join(' | ')} | ${c.total} |`);
  }

  const totalCells = activeRuleNames.map((r) => `**${totals[r]}**`);
  lines.push(`| **Total** | ${totalCells.join(' | ')} | **${totals.total}** |`);

  return lines.join('\n');
}

/**
 * Main CLI runner.
 *
 * @param {string[]} [argv]
 * @param {string} [appDirOverride]
 * @returns {number} exit code
 */
export function runCli(argv = process.argv.slice(2), appDirOverride = null) {
  const isErrorMode = argv.includes('--error');
  const isWriteBaseline = argv.includes('--write-baseline');

  const scriptDir = path.dirname(fileURLToPath(import.meta.url));
  const appDir = appDirOverride ?? path.resolve(scriptDir, '..');

  const findings = scanProject(appDir);

  if (isWriteBaseline) {
    const scriptsDir = path.join(appDir, 'scripts');
    if (!fs.existsSync(scriptsDir)) {
      console.error(`Error: scripts directory does not exist: ${scriptsDir}`);
      return 1;
    }

    const baselinePath = path.join(scriptsDir, 'vocabulary-baseline.json');
    if (!fs.existsSync(baselinePath)) {
      console.error(`Error: baseline file does not exist: ${baselinePath}`);
      return 1;
    }

    let existingBaseline;
    let baselineRaw;
    try {
      baselineRaw = fs.readFileSync(baselinePath, 'utf-8');
      existingBaseline = JSON.parse(baselineRaw);
    } catch (err) {
      console.error(`Error reading baseline at ${baselinePath}: ${err.message}`);
      return 1;
    }

    const newBaseline = generateBaseline(findings);

    // Verify baseline can only shrink: refuse new files or increased counts
    for (const file of Object.keys(newBaseline)) {
      if (!existingBaseline[file]) {
        const fileTotal = Object.values(newBaseline[file]).reduce((a, b) => a + b, 0);
        console.error(
          `Cannot add new file ${file} to baseline (found ${fileTotal} finding(s), baseline had 0)`,
        );
        return 1;
      }
      for (const rule of Object.keys(newBaseline[file])) {
        const newCount = newBaseline[file][rule];
        const oldCount = existingBaseline[file][rule] ?? 0;
        if (newCount > oldCount) {
          console.error(
            `Cannot increase baseline for ${file} rule ${rule}: new count is ${newCount}, baseline is ${oldCount}`,
          );
          return 1;
        }
      }
    }

    // Lower counts and remove files that reached zero. The order of the file's own keys and of the
    // file itself is the order the baseline already has, so an unchanged baseline serialises to the
    // bytes it was read from and is left untouched.
    const updatedBaseline = {};
    for (const file of Object.keys(existingBaseline)) {
      const fileCounts = {};
      let fileTotal = 0;
      for (const rule of Object.keys(existingBaseline[file])) {
        const currentCount = newBaseline[file]?.[rule] ?? 0;
        if (currentCount > 0) {
          fileCounts[rule] = currentCount;
          fileTotal += currentCount;
        }
      }
      if (fileTotal > 0) {
        updatedBaseline[file] = fileCounts;
      }
    }

    const updatedContent = JSON.stringify(updatedBaseline, null, 2) + '\n';
    if (updatedContent === baselineRaw) {
      console.info(`Baseline unchanged: ${findings.length} findings across ${Object.keys(updatedBaseline).length} files.`);
      return 0;
    }

    fs.writeFileSync(baselinePath, updatedContent, 'utf-8');
    console.info(
      `Updated baseline with ${findings.length} findings across ${Object.keys(updatedBaseline).length} files.`,
    );
    return 0;
  }

  for (const f of findings) {
    if (f.rule === 'unparseable') {
      console.warn(`warning: ${f.file}:${f.line} ${f.rule} — ${f.component}`);
    } else {
      console.warn(`warning: ${f.file}:${f.line} ${f.rule} — use ${f.component}`);
    }
  }

  if (findings.length > 0) {
    console.info('\n' + formatTable(findings) + '\n');
    console.info(`Total vocabulary findings: ${findings.length} (${isErrorMode ? 'error' : 'warning'})`);
  } else {
    console.info('No vocabulary findings. All files conform to the vocabulary.');
  }

  if (isErrorMode && findings.length > 0) {
    return 1;
  }
  return 0;
}

if (process.argv[1]) {
  let isMain = false;
  try {
    const realArgv1 = fs.realpathSync(process.argv[1]);
    const realCurrentFile = fs.realpathSync(fileURLToPath(import.meta.url));
    isMain = realArgv1 === realCurrentFile;
  } catch (err) {
    console.error(`Failed to resolve entry script path: ${err.message}`);
    process.exit(1);
  }

  if (isMain) {
    const exitCode = runCli();
    if (exitCode !== 0) {
      process.exit(exitCode);
    }
  }
}
