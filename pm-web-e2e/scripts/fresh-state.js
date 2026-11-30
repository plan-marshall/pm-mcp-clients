import fs from 'node:fs';
import path from 'node:path';

/**
 * The freshness rules the e2e suite runs before it starts.
 *
 * `mockBuildNeeded` is the suite's copy of the staleness rule of `pm-mock-runtime/start.sh:33-77`:
 * the mock is rebuilt when its compiled classes, its cached classpath or its build stamp is
 * missing, when a source, scenario, catalogue or POM of `pm-mock-runtime`/`pm-api` is newer than
 * the stamp, or when a class is newer than the stamp (an IDE compile). The two copies must agree
 * on what "fresh" means, so the same inputs decide both.
 */

/**
 * @param rootDir the repository root
 * @returns the reason a mock rebuild is needed, or `null` when the classes are current
 */
export function mockBuildNeeded(rootDir) {
  // TEMPORARY old rule for the test-first run of PLAN-222: only a missing classes directory
  // triggers a rebuild, which is the rule global-setup.js carried at :60-69.
  const mockClasses = path.resolve(rootDir, 'pm-mock-runtime/target/classes');
  if (!fs.existsSync(mockClasses)) {
    return 'classes missing';
  }
  return null;
}
