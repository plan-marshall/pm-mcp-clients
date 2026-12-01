import fs from 'node:fs';
import path from 'node:path';

/**
 * The freshness rules the e2e suite runs before it starts.
 *
 * `mockBuildNeeded` is the suite's copy of the staleness rule of `pm-mock-runtime/start.sh:33-77`:
 * the mock is rebuilt when its compiled classes, its cached classpath or its build stamp is
 * missing, when a source, scenario, catalogue or POM of `pm-mock-runtime`/`pm-api` is newer than
 * the stamp, or when a class is newer than the stamp (an IDE compile). The two copies must agree
 * on what "fresh" means: the same inputs, the same stamp files and the same build command. This
 * copy compares millisecond mtimes where `start.sh` compares whole seconds, so it can only be the
 * stricter of the two — never the one that accepts a build `start.sh` would call stale.
 * `start.sh` names this module as the other copy of the rule.
 *
 * `appDependencyMismatches` compares the hidden lockfile `npm ci` writes with the committed
 * `package-lock.json`. `npm ls` checks `package.json` ranges instead, so a tree holding other
 * versions inside those ranges passes; this comparison needs no child process and no `npm`.
 */

/** The directories whose files are mock sources (scenarios and catalogues included). */
const MOCK_SOURCE_DIRS = ['pm-mock-runtime/src/main', 'pm-api/src/main'];
/** The POMs whose change invalidates the compiled classes. */
const MOCK_POMS = ['pm-mock-runtime/pom.xml', 'pm-api/pom.xml', 'pom.xml'];
/** The classpath `start.sh` writes and this setup reads instead of starting Maven again. */
const MOCK_CLASSPATH = 'pm-mock-runtime/target/classpath.txt';
/** The stamp `start.sh` touches after a successful build. */
const MOCK_STAMP = 'pm-mock-runtime/target/.build-stamp';
/** The module class directories that must never be shadowed by installed snapshot jars. */
const MOCK_CLASSES = ['pm-mock-runtime/target/classes', 'pm-api/target/classes'];

/**
 * @param target a file or a directory below the root
 * @returns every file below the target, or the target itself when it is a file
 */
function filesOf(target) {
  if (!fs.existsSync(target)) {
    return [];
  }
  const stat = fs.statSync(target);
  if (!stat.isDirectory()) {
    return stat.isFile() ? [target] : [];
  }
  const files = [];
  for (const entry of fs.readdirSync(target, { withFileTypes: true })) {
    const fullPath = path.join(target, entry.name);
    if (entry.isDirectory()) {
      files.push(...filesOf(fullPath));
    } else if (entry.isFile()) {
      files.push(fullPath);
    }
  }
  return files;
}

/**
 * @param rootDir the repository root
 * @param targets files and directories to scan
 * @returns the newest file among them as `{ fullPath, mtimeMs }`, or `null` when there is none
 */
function newestFile(rootDir, targets) {
  let newest = null;
  for (const target of targets) {
    for (const fullPath of filesOf(path.resolve(rootDir, target))) {
      const { mtimeMs } = fs.statSync(fullPath);
      if (newest === null || mtimeMs > newest.mtimeMs) {
        newest = { fullPath, mtimeMs };
      }
    }
  }
  return newest;
}

/**
 * @param rootDir the repository root
 * @param fullPath a path below the root
 * @returns the path with forward slashes, relative to the root
 */
function relativeToRoot(rootDir, fullPath) {
  return path.relative(rootDir, fullPath).split(path.sep).join('/');
}

/**
 * @param rootDir the repository root
 * @returns the reason a mock rebuild is needed, or `null` when the classes are current
 */
export function mockBuildNeeded(rootDir) {
  if (!fs.existsSync(path.resolve(rootDir, MOCK_CLASSES[0]))) {
    return 'classes missing';
  }
  if (!fs.existsSync(path.resolve(rootDir, MOCK_CLASSPATH))) {
    return 'classpath missing';
  }
  const stampPath = path.resolve(rootDir, MOCK_STAMP);
  if (!fs.existsSync(stampPath)) {
    return 'stamp missing';
  }

  const { mtimeMs: stampMtime } = fs.statSync(stampPath);
  const newestSource = newestFile(rootDir, [...MOCK_SOURCE_DIRS, ...MOCK_POMS]);
  if (newestSource !== null && newestSource.mtimeMs > stampMtime) {
    return `${relativeToRoot(rootDir, newestSource.fullPath)} newer than the last build`;
  }

  // A class written after the build (an IDE compiler) is not the tree the build verified, so the
  // classes are rebuilt rather than trusted — the same discard rule start.sh applies.
  const newestClass = newestFile(rootDir, MOCK_CLASSES);
  if (newestClass !== null && newestClass.mtimeMs > stampMtime) {
    return 'class newer than the last build';
  }

  return null;
}

/**
 * @param appDir the `pm-web-app` directory
 * @returns the entries whose installed version differs from the lock, one line each
 */
export function appDependencyMismatches(appDir) {
  const hiddenLock = path.resolve(appDir, 'node_modules/.package-lock.json');
  if (!fs.existsSync(hiddenLock)) {
    return ['node_modules/.package-lock.json: absent'];
  }
  const locked = JSON.parse(fs.readFileSync(path.resolve(appDir, 'package-lock.json'), 'utf8'));
  const installed = JSON.parse(fs.readFileSync(hiddenLock, 'utf8'));
  const lockedPackages = locked.packages ?? {};
  const installedPackages = installed.packages ?? {};

  const mismatches = [];
  for (const [key, entry] of Object.entries(lockedPackages)) {
    if (key === '') {
      continue;
    }
    const present = installedPackages[key];
    if (present === undefined) {
      // A binary for another platform is installed only on its own platform.
      if (entry.optional === true) {
        continue;
      }
      mismatches.push(`${key}: absent`);
      continue;
    }
    if (present.version !== entry.version) {
      mismatches.push(`${key}: ${present.version} ≠ ${entry.version}`);
    }
  }
  for (const key of Object.keys(installedPackages)) {
    if (key !== '' && lockedPackages[key] === undefined) {
      mismatches.push(`${key}: not in the lock`);
    }
  }
  return mismatches;
}

/** How many differing entries the message names before it summarises the rest. */
const NAMED_MISMATCHES = 5;

/**
 * @param mismatches the entries `appDependencyMismatches` returned
 * @returns the message the setup throws, naming the remedy
 */
export function appDependencyMismatchMessage(mismatches) {
  const named = mismatches.slice(0, NAMED_MISMATCHES);
  const rest = mismatches.length - named.length;
  return [
    `pm-web-app/node_modules does not match pm-web-app/package-lock.json: ${mismatches.length} difference(s).`,
    ...named.map((line) => `  - ${line}`),
    ...(rest > 0 ? [`  … and ${rest} more`] : []),
    '',
    'Run `npm ci` in pm-web-app to install the locked tree. The e2e setup never installs.',
  ].join('\n');
}
