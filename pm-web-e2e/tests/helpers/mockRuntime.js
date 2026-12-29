import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { MOCK_RUNTIME_URL, MOCK_WEB_PORT } from './ports.js';

/**
 * Stops and restarts the mock runtime the suite started.
 *
 * The unreachable-page check stops the whole mock to prove the runtime being gone is a page of its
 * own, which a browser-level simulation cannot show. The global setup writes what a restart needs —
 * the process id, the classpath and the fixed device secret — so the pairing survives the restart
 * and the page recognises the machine again.
 */

const DESCRIPTOR = path.resolve(
  process.env.PLAYWRIGHT_OUTPUT_DIR || fileURLToPath(new URL('../../target', import.meta.url)),
  'mock-runtime.json',
);

/**
 * How long the offline notice may take after the stream is dropped.
 *
 * The client retries ten times with a two-second backoff (`STREAM_RETRY_LIMIT = 10`,
 * `STREAM_RETRY_DELAY_MS = 2000`), so nine backoffs are 18 seconds; the 30-second budget adds a
 * 12-second margin for the connect attempts.
 */
export const STREAM_OFFLINE_NOTICE_TIMEOUT_MS = 30_000;

/**
 * Drops the mock runtime's event streams and refuses new ones while the HTTP API keeps answering.
 */
export async function dropMockStream() {
  const response = await fetch(`${MOCK_RUNTIME_URL}/mock/stream/drop`, { method: 'POST' });
  if (!response.ok) {
    throw new Error(`dropping the event stream failed with ${response.status}`);
  }
}

/**
 * Lets the mock runtime accept event streams again.
 */
export async function restoreMockStream() {
  const response = await fetch(`${MOCK_RUNTIME_URL}/mock/stream/restore`, { method: 'POST' });
  if (!response.ok) {
    throw new Error(`restoring the event stream failed with ${response.status}`);
  }
}

/**
 * Lets the mock runtime ask a decision, as a scope of the runtime does.
 *
 * The event carries the decision's address and its revision only, so the decision itself is the
 * mock's own fact: it joins the open ones, and a client reads it at its address.
 *
 * @param {import('@playwright/test').APIRequestContext} request the request context
 * @param {object} decision the decision as the runtime serves it
 * @returns {Promise<import('@playwright/test').APIResponse>} the mock's answer
 */
export async function openDecisionOnMock(request, decision) {
  return request.post(`${MOCK_RUNTIME_URL}/mock/broadcast`, {
    data: { event: 'decision.opened', data: {}, mock: { decision } },
  });
}

/** @returns the descriptor the global setup wrote, or `null` when it left no process behind */
function readDescriptor() {
  try {
    return JSON.parse(fs.readFileSync(DESCRIPTOR, 'utf8'));
  } catch {
    return null;
  }
}

/** @returns whether the mock answers on its control route */
async function isUp() {
  // A control route that accepts the socket and never answers must not stall the budget below.
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 1000);
  try {
    const response = await fetch(`${MOCK_RUNTIME_URL}/mock/state`, { signal: controller.signal });
    return response.ok;
  } catch {
    return false;
  } finally {
    clearTimeout(timer);
  }
}

/**
 * Waits until the mock answers, or the budget runs out.
 *
 * @param ready whether the mock should be up or down
 * @param timeoutMs the budget
 */
async function waitFor(ready, timeoutMs) {
  const until = Date.now() + timeoutMs;
  while (Date.now() < until) {
    if ((await isUp()) === ready) {
      return;
    }
    await new Promise((resolve) => setTimeout(resolve, 250));
  }
  throw new Error(`the mock runtime did not become ${ready ? 'reachable' : 'unreachable'}`);
}

/**
 * Stops the mock runtime the suite started, and waits until the port answers nothing.
 *
 * A mock the suite did not start is refused: an assigned port that some other process owns is
 * never taken over.
 */
export async function stopMockRuntime() {
  const descriptor = readDescriptor();
  if (!descriptor?.pid) {
    throw new Error('the mock runtime was not started by this suite; it is not stopped here');
  }
  try {
    process.kill(descriptor.pid, 'SIGTERM');
  } catch {
    // The process is already gone: the port check below is the authority.
  }
  await waitFor(false, 15000);
}

/**
 * Starts the mock runtime again from the descriptor the global setup wrote.
 *
 * @param scenario the scenario to open with
 */
export async function startMockRuntime(scenario = 'fully-onboarded') {
  const descriptor = readDescriptor();
  if (!descriptor) {
    throw new Error('the mock runtime descriptor is missing; it cannot be restarted');
  }
  const child = spawn(
    'java',
    [
      '-cp',
      descriptor.classpath,
      'de.planmarshall.mock.cli.MockRuntimeCli',
      '--web-port',
      String(MOCK_WEB_PORT),
      '--scenario',
      scenario,
      '--device-secret',
      descriptor.deviceSecret,
    ],
    { cwd: descriptor.root, stdio: 'ignore', detached: false },
  );
  try {
    await waitFor(true, 30000);
    fs.writeFileSync(
      DESCRIPTOR,
      JSON.stringify({ ...descriptor, pid: child.pid }, null, 2),
      'utf8',
    );
  } catch (error) {
    // A child the descriptor does not name can never be stopped by the suite or its teardown, and
    // it would keep the port of the next run.
    child.kill('SIGTERM');
    throw error;
  }
}

/**
 * Makes sure the mock runtime answers, starting it again when it was left down.
 *
 * A test that fails between the stop and the start of a check must not take the mock — and with
 * it every following test of the serial suite — down with it.
 *
 * @param scenario the scenario to open with when the mock has to be started
 */
export async function ensureMockRuntime(scenario = 'fully-onboarded') {
  try {
    if (await isUp()) {
      return;
    }
    await startMockRuntime(scenario);
  } catch {
    // Best effort: the check's own failure is the one worth reporting.
  }
}
