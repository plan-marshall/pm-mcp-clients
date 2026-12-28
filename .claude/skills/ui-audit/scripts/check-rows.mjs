// Holds the row lists against the tree they audit: every route, scenario, verb and view of the tree has its row,
// and no row names one the tree does not have. A list that went stale fails here, before a run spends an hour on it.
// usage: node check-rows.mjs [<tree root>]     exit 1 with one line per finding
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const ROUTES = 'pm-web-app/src/routes';
const SCENARIOS = 'pm-mock-runtime/src/main/resources/scenarios';
const COMMANDS = 'pm-operator/src/main/java/de/planmarshall/operator';
const ROOT_COMMAND = 'PmOperator';

/**
 * The verbs of the terminal client as the operator types them, read from the picocli annotations: the name of
 * every command reachable from the root through `subcommands`.
 * @param {string} dir the directory of the command classes
 * @returns {string[]} the verb paths, as `plan add`
 */
function readVerbs(dir) {
  const classes = new Map();
  for (const file of fs.readdirSync(dir).filter((name) => name.endsWith('.java'))) {
    const source = fs.readFileSync(path.join(dir, file), 'utf8');
    const outer = file.replace('.java', '');
    for (const match of source.matchAll(/@Command\(([\s\S]*?)\)\s*(?:@[\w.]+(?:\([^)]*\))?\s*)*[\w\s]*?class (\w+)/g)) {
      const name = /name\s*=\s*"([^"]+)"/.exec(match[1])?.[1];
      const subs = /subcommands\s*=\s*\{([^}]*)\}/.exec(match[1])?.[1] ?? '';
      if (!name) continue;
      const children = [...subs.matchAll(/([\w.]+)\.class/g)].map((sub) => sub[1].split('.').pop());
      const entry = { name, children, outer };
      classes.set(`${outer}.${match[2]}`, entry);
      const topLevel = match.index === 0 || source[match.index - 1] === '\n';
      if (topLevel && !classes.has(match[2])) classes.set(match[2], entry);
    }
  }
  const verbs = [];
  const walk = (entry, prefix, seen) => {
    for (const child of entry.children) {
      const found = classes.get(`${entry.outer}.${child}`) ?? classes.get(child);
      if (child === 'HelpCommand') continue;
      // A registered command this reading cannot find would go without rows and without a word: say it.
      if (!found) throw new Error(`${entry.name}: its subcommand ${child} is not found among the command classes of ${dir}`);
      if (seen.has(found)) continue;
      const verb = [...prefix, found.name].join(' ');
      verbs.push(verb);
      walk(found, [...prefix, found.name], new Set([...seen, found]));
    }
  };
  const root = classes.get(ROOT_COMMAND);
  if (!root) throw new Error(`no root command ${ROOT_COMMAND} in ${dir}`);
  walk(root, [], new Set([root]));
  return verbs.sort();
}

/**
 * Reads what the lists are held against.
 * @param {string} root the root of the tree
 * @returns {{routes: string[], scenarios: string[], states: Record<string, string[]>, verbs: string[], views: string[]}}
 *   the routes of the web app, the scenarios of the mock with their states, the verbs and the full-screen views
 */
export function readTree(root) {
  const routes = fs
    .readdirSync(path.join(root, ROUTES), { recursive: true })
    .filter((file) => path.basename(file) === '+page.svelte')
    .map((file) => `/${path.dirname(file) === '.' ? '' : path.dirname(file).split(path.sep).join('/')}`)
    .sort();
  const states = {};
  const starts = {};
  for (const file of fs.readdirSync(path.join(root, SCENARIOS)).filter((name) => name.endsWith('.json'))) {
    const scenario = JSON.parse(fs.readFileSync(path.join(root, SCENARIOS, file), 'utf8'));
    states[file.replace('.json', '')] = Object.keys(scenario.states ?? {});
    starts[file.replace('.json', '')] = scenario.start;
  }
  const level = fs.readFileSync(path.join(root, COMMANDS, 'tui/TuiLevel.java'), 'utf8');
  const kinds = /enum Kind \{([\s\S]*?)\n {4}\}/.exec(level)?.[1] ?? '';
  const views = [...kinds.replace(/\/\*[\s\S]*?\*\//g, '').matchAll(/\b([A-Z][A-Z_]+)\b/g)].map((match) => match[1]);
  return { routes, scenarios: Object.keys(states).sort(), states, starts, verbs: readVerbs(path.join(root, COMMANDS)), views };
}

/**
 * Whether a path is an address of a route.
 * @param {string} route the route, as `/plans/[id]`
 * @param {string} address the path of a row, with or without a query
 * @returns {boolean} true when the route serves it
 */
function serves(route, address) {
  const pattern = route.replace(/[.*+?^${}()|\\]/g, '\\$&').replace(/\\?\[[^\]]+\\?\]/g, '[^/]+');
  return new RegExp(`^${pattern}/?$`).test(address.split(/[?#]/)[0]);
}

/**
 * Holds the web rows against the routes.
 * @param {object[]} rows the rows of rows/web.json
 * @param {{routes: string[]}} tree the tree
 * @returns {string[]} the findings, empty when the list fits
 */
export function checkWeb(rows, tree) {
  const found = [];
  const ids = new Set();
  for (const row of rows) {
    if (ids.has(row.id)) found.push(`row ${row.id}: its id is taken twice`);
    ids.add(row.id);
    if (row.route === null) continue; // an address no route serves, shown on purpose
    if (!tree.routes.includes(row.route)) found.push(`row ${row.id}: no route ${row.route}`);
    else if (!serves(row.route, row.path) && row.path !== '/') {
      found.push(`row ${row.id}: ${row.path} is no address of ${row.route}`);
    }
  }
  for (const route of tree.routes) {
    const own = rows.filter((row) => row.route === route);
    if (own.length === 0) found.push(`route ${route} has no row`);
    else if (!own.some((row) => row.rest === true)) found.push(`route ${route} has no resting row`);
  }
  return found;
}

/**
 * Holds the terminal rows against the verbs and the views. A verb has its help and a good call; a verb whose good
 * call would change the machine the audit runs on has a row of the part `never` that says why instead.
 * @param {object[]} rows the rows of rows/cli.json
 * @param {{verbs: string[], views: string[]}} tree the tree
 * @returns {string[]} the findings, empty when the list fits
 */
export function checkCli(rows, tree) {
  const found = [];
  const ids = new Set();
  for (const row of rows) {
    if (ids.has(row.id)) found.push(`row ${row.id}: its id is taken twice`);
    ids.add(row.id);
    if (row.verb && !tree.verbs.includes(row.verb)) found.push(`row ${row.id}: no verb "${row.verb}"`);
    if (row.view && !tree.views.includes(row.view)) found.push(`row ${row.id}: no view ${row.view}`);
  }
  for (const verb of tree.verbs) {
    const own = rows.filter((row) => row.verb === verb);
    if (!own.some((row) => row.part === 'help')) found.push(`verb "${verb}" has no help row`);
    const never = own.find((row) => row.part === 'never');
    if (never && !never.why) found.push(`row ${never.id}: a call that is never made says why`);
    for (const row of own) {
      if (row.exit !== undefined && !Number.isInteger(row.exit)) found.push(`row ${row.id}: "exit" is the exit code its call is meant to give`);
      if (row.exit !== undefined && row.open) found.push(`row ${row.id}: "exit" and "open" exclude each other`);
    }
    if (!never && !own.some((row) => row.part === 'good')) found.push(`verb "${verb}" has no good call`);
  }
  for (const view of tree.views) {
    if (!rows.some((row) => row.view === view)) found.push(`view ${view} has no row`);
  }
  return found;
}

/**
 * Holds both lists against the scenarios of the mock: each scenario is shown by a row, and a row names a scenario
 * and a state the mock has.
 * @param {object[]} web the rows of rows/web.json
 * @param {object[]} cli the rows of rows/cli.json
 * @param {{scenarios: string[], states: Record<string, string[]>}} tree the tree
 * @returns {string[]} the findings, empty when the lists fit
 */
export function checkScenarios(web, cli, tree) {
  const found = [];
  const rows = [...web, ...cli];
  for (const row of rows) {
    if (!tree.scenarios.includes(row.scenario)) {
      found.push(`row ${row.id}: no scenario ${row.scenario}`);
      continue;
    }
    for (const state of (row.state ?? '').split(',').filter(Boolean)) {
      if (!tree.states[row.scenario].includes(state)) {
        found.push(`row ${row.id}: scenario ${row.scenario} has no state ${state}`);
      }
    }
  }
  for (const scenario of tree.scenarios) {
    if (!rows.some((row) => row.scenario === scenario)) {
      found.push(`scenario ${scenario} has no row`);
      continue;
    }
    // The other direction: a state the mock has and no row enters is a screen nobody would look at.
    for (const state of tree.states[scenario]) {
      // A row without a state enters the scenario where the mock starts it.
      const entered = rows.some((row) => row.scenario === scenario && (row.state ?? tree.starts?.[scenario] ?? '').split(',').includes(state));
      if (!entered) found.push(`scenario ${scenario}: no row enters its state ${state}`);
    }
  }
  return found;
}

// Run as a command (also through a link or a path with a space), not when imported.
if (process.argv[1] && fs.realpathSync(process.argv[1]) === fs.realpathSync(fileURLToPath(import.meta.url))) {
  const here = import.meta.dirname;
  const root = path.resolve(process.argv[2] ?? path.join(here, '../../../..'));
  const list = (name) => JSON.parse(fs.readFileSync(path.join(here, '../rows', `${name}.json`), 'utf8')).rows;
  const tree = readTree(root);
  const web = list('web');
  const cli = list('cli');
  const found = [...checkWeb(web, tree), ...checkCli(cli, tree), ...checkScenarios(web, cli, tree)];
  for (const line of found) console.log(line);
  console.log(
    `${web.length} web rows against ${tree.routes.length} routes, ${cli.length} terminal rows against ` +
      `${tree.verbs.length} verbs and ${tree.views.length} views, ${tree.scenarios.length} scenarios: ` +
      `${found.length} findings`,
  );
  process.exit(found.length > 0 ? 1 : 0);
}
