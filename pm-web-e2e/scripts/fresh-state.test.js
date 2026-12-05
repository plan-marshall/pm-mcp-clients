import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { mockBuildNeeded, appDependencyMismatches, appDependencyMismatchMessage } from './fresh-state.js';

/**
 * The freshness rules of the e2e setup, exercised on a fake repository root.
 *
 * Every mtime is set with `fs.utimesSync`, so a case states its ordering instead of waiting for
 * one. The file sits outside `tests/`, so Playwright never collects it; `npm run test:setup` and
 * the `npm-setup-test` execution of the Maven build run it.
 */

/** The mtime every fixture file starts with: the time of the last mock build. */
const STAMP_SECONDS = 1_700_000_000;
/** An mtime that is newer than the stamp. */
const NEWER_SECONDS = STAMP_SECONDS + 100;

/**
 * @param root the fixture root
 * @param relativePath the path below the root
 * @param content what the file holds
 * @returns the path of the written file
 */
function write(root, relativePath, content = '') {
  const fullPath = path.join(root, relativePath);
  fs.mkdirSync(path.dirname(fullPath), { recursive: true });
  fs.writeFileSync(fullPath, content);
  return fullPath;
}

/**
 * Sets every file's mtime below a directory, so the fixture has one stated age.
 *
 * @param dir the directory to walk
 * @param seconds the mtime to apply
 */
function ageTree(dir, seconds) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      ageTree(fullPath, seconds);
    } else if (entry.isFile()) {
      fs.utimesSync(fullPath, seconds, seconds);
    }
  }
}

/**
 * Builds a fresh-looking repository root: every mock input exists and is older than the build
 * stamp, which is the state the rule must not rebuild.
 *
 * @param t the test context, which removes the root afterwards
 * @returns the fixture root
 */
function mockFixture(t) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'pm-e2e-fresh-state-'));
  t.after(() => fs.rmSync(root, { recursive: true, force: true }));
  write(root, 'pm-mock-runtime/target/classes/de/planmarshall/mock/MockRuntimeCli.class');
  write(root, 'pm-api/target/classes/de/planmarshall/api/MockRuntime.class');
  write(root, 'pm-mock-runtime/target/classpath.txt', '/repo/pm-api/target/classes');
  const stamp = write(root, 'pm-mock-runtime/target/.build-stamp');
  write(root, 'pm-mock-runtime/src/main/java/de/planmarshall/mock/MockRuntimeCli.java');
  write(root, 'pm-mock-runtime/src/main/resources/scenarios/web-pairing.json', '{}');
  write(root, 'pm-api/src/main/java/de/planmarshall/api/MockRuntime.java');
  write(root, 'pm-api/src/main/resources/messages/common.properties', 'key=value');
  write(root, 'pm-mock-runtime/pom.xml', '<project/>');
  write(root, 'pm-api/pom.xml', '<project/>');
  write(root, 'pom.xml', '<project/>');
  ageTree(root, STAMP_SECONDS);
  // The stamp is newer than every input, so "older" is a real ordering rather than a tie.
  fs.utimesSync(stamp, STAMP_SECONDS + 10, STAMP_SECONDS + 10);
  return root;
}

test('mockBuildNeeded: no rebuild when every input is older than the stamp', (t) => {
  const root = mockFixture(t);

  const reason = mockBuildNeeded(root);

  assert.equal(reason, null);
});

test('mockBuildNeeded: classes missing asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.rmSync(path.join(root, 'pm-mock-runtime/target/classes'), { recursive: true });

  const reason = mockBuildNeeded(root);

  assert.equal(reason, 'classes missing');
});

test('mockBuildNeeded: a missing classpath.txt asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.rmSync(path.join(root, 'pm-mock-runtime/target/classpath.txt'));

  const reason = mockBuildNeeded(root);

  assert.equal(reason, 'classpath missing');
});

test('mockBuildNeeded: a missing build stamp asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.rmSync(path.join(root, 'pm-mock-runtime/target/.build-stamp'));

  const reason = mockBuildNeeded(root);

  assert.equal(reason, 'stamp missing');
});

test('mockBuildNeeded: a scenario newer than the stamp asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.utimesSync(
    path.join(root, 'pm-mock-runtime/src/main/resources/scenarios/web-pairing.json'),
    NEWER_SECONDS,
    NEWER_SECONDS,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(
    reason,
    'pm-mock-runtime/src/main/resources/scenarios/web-pairing.json newer than the last build',
  );
});

test('mockBuildNeeded: a catalogue file newer than the stamp asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.utimesSync(
    path.join(root, 'pm-api/src/main/resources/messages/common.properties'),
    NEWER_SECONDS,
    NEWER_SECONDS,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(
    reason,
    'pm-api/src/main/resources/messages/common.properties newer than the last build',
  );
});

test('mockBuildNeeded: a POM newer than the stamp asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.utimesSync(path.join(root, 'pom.xml'), NEWER_SECONDS, NEWER_SECONDS);

  const reason = mockBuildNeeded(root);

  assert.equal(reason, 'pom.xml newer than the last build');
});

test('mockBuildNeeded: a class newer than the stamp asks for a rebuild', (t) => {
  const root = mockFixture(t);
  fs.utimesSync(
    path.join(root, 'pm-api/target/classes/de/planmarshall/api/MockRuntime.class'),
    NEWER_SECONDS,
    NEWER_SECONDS,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(reason, 'class newer than the last build');
});

test('mockBuildNeeded: a source file with the same mtime as the stamp asks for no rebuild', (t) => {
  const root = mockFixture(t);
  const stamp = path.join(root, 'pm-mock-runtime/target/.build-stamp');
  const stampTime = fs.statSync(stamp).mtime;
  fs.utimesSync(
    path.join(root, 'pm-mock-runtime/src/main/resources/scenarios/web-pairing.json'),
    stampTime,
    stampTime,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(reason, null);
});

test('mockBuildNeeded: a class with the same mtime as the stamp asks for no rebuild', (t) => {
  const root = mockFixture(t);
  const stamp = path.join(root, 'pm-mock-runtime/target/.build-stamp');
  const stampTime = fs.statSync(stamp).mtime;
  fs.utimesSync(
    path.join(root, 'pm-api/target/classes/de/planmarshall/api/MockRuntime.class'),
    stampTime,
    stampTime,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(reason, null);
});

test('mockBuildNeeded: a source file older than the stamp asks for no rebuild', (t) => {
  const root = mockFixture(t);
  const olderSeconds = STAMP_SECONDS - 1_000;
  fs.utimesSync(
    path.join(root, 'pm-mock-runtime/src/main/resources/scenarios/web-pairing.json'),
    olderSeconds,
    olderSeconds,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(reason, null);
});

test('mockBuildNeeded: a class older than the stamp asks for no rebuild', (t) => {
  const root = mockFixture(t);
  const olderSeconds = STAMP_SECONDS - 1_000;
  fs.utimesSync(
    path.join(root, 'pm-api/target/classes/de/planmarshall/api/MockRuntime.class'),
    olderSeconds,
    olderSeconds,
  );

  const reason = mockBuildNeeded(root);

  assert.equal(reason, null);
});

/**
 * Builds a fake app directory: a lock file and the hidden lockfile `npm ci` writes.
 *
 * @param t the test context, which removes the root afterwards
 * @param packages the locked `packages` map, the root entry included
 * @param installed the hidden lockfile's `packages` map; `undefined` leaves it out
 * @returns the fixture app directory
 */
function appFixture(t, packages, installed) {
  const appDir = fs.mkdtempSync(path.join(os.tmpdir(), 'pm-e2e-app-deps-'));
  t.after(() => fs.rmSync(appDir, { recursive: true, force: true }));
  write(
    appDir,
    'package-lock.json',
    JSON.stringify({ name: 'pm-web-app', lockfileVersion: 3, packages }, null, 2),
  );
  if (installed !== undefined) {
    write(
      appDir,
      'node_modules/.package-lock.json',
      JSON.stringify({ name: 'pm-web-app', lockfileVersion: 3, packages: installed }, null, 2),
    );
  }
  return appDir;
}

/** The root entry every lock and hidden lockfile carries. */
const ROOT_ENTRY = { name: 'pm-web-app', version: '0.1.0-SNAPSHOT' };

test('appDependencyMismatches: an installed tree equal to the lock has no mismatch', (t) => {
  const appDir = appFixture(
    t,
    { '': ROOT_ENTRY, 'node_modules/foo': { version: '1.0.0' } },
    { '': ROOT_ENTRY, 'node_modules/foo': { version: '1.0.0' } },
  );

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, []);
});

test('appDependencyMismatches: an entry the hidden lockfile lacks is named', (t) => {
  const appDir = appFixture(
    t,
    { '': ROOT_ENTRY, 'node_modules/marked': { version: '18.3.0' } },
    { '': ROOT_ENTRY },
  );

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, ['node_modules/marked: absent']);
});

test('appDependencyMismatches: a different installed version is named', (t) => {
  const appDir = appFixture(
    t,
    { '': ROOT_ENTRY, 'node_modules/foo': { version: '2.0.0' } },
    { '': ROOT_ENTRY, 'node_modules/foo': { version: '1.0.0' } },
  );

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, ['node_modules/foo: 1.0.0 ≠ 2.0.0']);
});

test('appDependencyMismatches: an installed entry the lock lacks is named', (t) => {
  const appDir = appFixture(
    t,
    { '': ROOT_ENTRY },
    { '': ROOT_ENTRY, 'node_modules/extra': { version: '1.0.0' } },
  );

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, ['node_modules/extra: not in the lock']);
});

test('appDependencyMismatches: a missing hidden lockfile is a mismatch', (t) => {
  const appDir = appFixture(t, { '': ROOT_ENTRY }, undefined);

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, ['node_modules/.package-lock.json: absent']);
});

test('appDependencyMismatches: an absent optional entry is no mismatch', (t) => {
  const appDir = appFixture(
    t,
    { '': ROOT_ENTRY, 'node_modules/binary': { version: '1.0.0', optional: true } },
    { '': ROOT_ENTRY },
  );

  const mismatches = appDependencyMismatches(appDir);

  assert.deepEqual(mismatches, []);
});

test('appDependencyMismatchMessage: names the remedy and the first five entries', () => {
  const mismatches = ['a: absent', 'b: absent', 'c: absent', 'd: absent', 'e: absent', 'f: absent'];

  const message = appDependencyMismatchMessage(mismatches);

  assert.match(message, /npm ci/);
  assert.match(message, /pm-web-app/);
  assert.match(message, /a: absent/);
  assert.match(message, /e: absent/);
  assert.doesNotMatch(message, /f: absent/);
  assert.match(message, /1 more/);
});

