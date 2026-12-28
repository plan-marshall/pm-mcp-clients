// The row check against the tree it lies in: the committed lists pass, and a list that lost a route, a scenario, a
// verb or a view fails with its name. Run: node --test .claude/skills/ui-audit/scripts/check-rows.test.mjs
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { test } from 'node:test';
import { checkCli, checkScenarios, checkWeb, readTree } from './check-rows.mjs';

const here = import.meta.dirname;
const root = path.resolve(here, '../../../..');
const tree = readTree(root);
const list = (name) => JSON.parse(fs.readFileSync(path.join(here, '../rows', `${name}.json`), 'utf8')).rows;
const web = list('web');
const cli = list('cli');

test('the tree is read: routes, scenarios, verbs and views', () => {
  assert.ok(tree.routes.includes('/plans/[id]'));
  assert.ok(tree.scenarios.includes('running-work'));
  assert.ok(tree.verbs.includes('plan add'));
  assert.ok(tree.verbs.includes('epic review'));
  assert.ok(tree.views.includes('PLAN_CHANGES'));
});

test('the committed lists pass', () => {
  assert.deepEqual([...checkWeb(web, tree), ...checkCli(cli, tree), ...checkScenarios(web, cli, tree)], []);
});

test('a route taken out of the list fails', () => {
  const found = checkWeb(
    web.filter((row) => row.route !== '/designer'),
    tree,
  );
  assert.deepEqual(found, ['route /designer has no row']);
});

test('a route that lost its resting row fails', () => {
  const found = checkWeb(
    web.map((row) => (row.route === '/designer' ? { ...row, rest: false } : row)),
    tree,
  );
  assert.deepEqual(found, ['route /designer has no resting row']);
});

test('a scenario taken out of the list fails', () => {
  const found = checkScenarios(
    web.filter((row) => row.scenario !== 'typical-run'),
    cli,
    tree,
  );
  assert.deepEqual(found, ['scenario typical-run has no row']);
});

test('a state of the mock that no row enters fails', () => {
  const found = checkScenarios(
    web.filter((row) => row.state !== 'plan.held'),
    cli.filter((row) => row.state !== 'plan.held'),
    tree,
  );
  assert.deepEqual(found, ['scenario typical-run: no row enters its state plan.held']);
});

test('a verb taken out of the list fails', () => {
  const found = checkCli(
    cli.filter((row) => row.verb !== 'plan add'),
    tree,
  );
  assert.deepEqual(found, ['verb "plan add" has no help row', 'verb "plan add" has no good call']);
});

test('a view taken out of the list fails', () => {
  const found = checkCli(
    cli.filter((row) => row.view !== 'SYSTEM'),
    tree,
  );
  assert.deepEqual(found, ['view SYSTEM has no row']);
});

test('a row that names what the tree does not have fails', () => {
  assert.deepEqual(checkWeb([...web, { id: 'x', route: '/nowhere', path: '/nowhere', scenario: 'designer' }], tree), [
    'row x: no route /nowhere',
  ]);
  assert.deepEqual(checkCli([...cli, { id: 'y', verb: 'plan bogus', part: 'help', scenario: 'designer' }], tree), [
    'row y: no verb "plan bogus"',
  ]);
  assert.deepEqual(checkScenarios([...web, { id: 'z', route: '/designer', scenario: 'gone', state: 's' }], cli, tree), [
    'row z: no scenario gone',
  ]);
  assert.deepEqual(
    checkScenarios([...web, { id: 'w', route: '/designer', scenario: 'designer', state: 'designer.gone' }], cli, tree),
    ['row w: scenario designer has no state designer.gone'],
  );
});
