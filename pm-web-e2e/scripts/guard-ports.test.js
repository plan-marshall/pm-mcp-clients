import test from 'node:test';
import assert from 'node:assert/strict';
import { strictPortIsBound } from './guard-ports.js';

/**
 * The block-comment rule of the port guard's `strictPortIsBound()`.
 *
 * The guard reads `pm-web-app/vite.config.ts` as text, so a line that only appears inside a block
 * comment must not satisfy it — Vite reads the code, not the comment. The function takes the config
 * text as an optional argument so these cases need no fixture file; the real file stays the default
 * the CLI and the Playwright spec read.
 *
 * A line comment is not claimed either way: the strip removes block comments only, and no case here
 * asserts what a `//` line does.
 */

/** The wiring line the guard looks for, as `pm-web-app/vite.config.ts` writes it. */
const BOUND_LINE = 'strictPort: holdsAssignedPort(),';

test('strictPortIsBound: the real vite config binds the assigned port', () => {
  assert.equal(strictPortIsBound(), true);
});

test('strictPortIsBound: a config without the line is not bound', () => {
  const config = ['export default defineConfig({', '  server: { port: 4321 },', '});', ''].join('\n');

  assert.equal(strictPortIsBound(config), false);
});

test('strictPortIsBound: a line only inside a block comment is not bound', () => {
  const config = [
    'export default defineConfig({',
    '  /*',
    `  ${BOUND_LINE}`,
    '  */',
    '  server: { port: 4321 },',
    '});',
    '',
  ].join('\n');

  assert.equal(strictPortIsBound(config), false);
});

test('strictPortIsBound: a line both commented out and present is bound', () => {
  const config = [
    'export default defineConfig({',
    '  /*',
    `  ${BOUND_LINE}`,
    '  */',
    `  ${BOUND_LINE}`,
    '});',
    '',
  ].join('\n');

  assert.equal(strictPortIsBound(config), true);
});
