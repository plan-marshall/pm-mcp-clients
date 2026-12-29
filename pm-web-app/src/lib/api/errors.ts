import { displayError, SERVER_FAILURE_CODES } from '../display';
import { hasMessage } from '../i18n';

/**
 * The closed set of error codes the web client raises itself or shows for a state it infers.
 *
 * The daemon's error catalogue (`ApiErrorCode`, `error.*`) names the refusals the runtime makes.
 * The client's own codes — a request that ran out of its time, a machine that could not be
 * reached, a pairing the runtime no longer accepts, and a state a view infers such as a project
 * address the list does not hold — are a separate, closed set: their texts live in the
 * `common.error.*` area of the catalogue, and every view reads them through the same
 * `displayError` seam as the daemon's codes.
 */
export const CLIENT_ERROR_CODES = [
  'timeout',
  'network_offline',
  'unauthorized',
  'no_project_to_start',
  // The state an address names whose project the list does not hold: the view infers it, so no
  // runtime code stands behind it (UX-V-06).
  'project_not_found',
  // The same for a decision id the decisions list does not hold.
  'decision_not_found',
  // The runtime answers `scope_not_found` for every kind; the view knows which kind it asked for
  // and names it.
  'plan_not_found',
  'epic_not_found',
  // An answer of a server that failed, without a code the catalogue names.
  'server_failed',
  // A decision whose scope this version does not know: there is no address to send an answer to.
  'decision_scope_unknown',
  // A successful answer whose record does not fit the contract this client was built for.
  'invalid_response',
] as const;

/** One code of the client's own closed set. */
export type ClientErrorCode = (typeof CLIENT_ERROR_CODES)[number];

/**
 * A failure the client itself raises, carrying one of {@link CLIENT_ERROR_CODES}.
 *
 * The message is the code, so a caller that logs the error and a caller that reads `code` tell the
 * same story; the code is a typed field so no view has to spell the string.
 */
export class ClientError extends Error {
  /** The code of the client's own closed set. */
  readonly code: ClientErrorCode;
  /** The member of the record an unreadable answer broke, as `Type.field`; for a developer only. */
  readonly member?: string;

  /**
   * @param code the code of the client's own closed set
   * @param member the member of the record the failure was found in, where it names one
   */
  constructor(code: ClientErrorCode, member?: string) {
    super(code);
    this.name = 'ClientError';
    this.code = code;
    this.member = member;
  }
}

/**
 * @param value the failure a caller caught
 * @returns whether it is one the client raised itself
 */
export function isClientError(value: unknown): value is ClientError {
  return value instanceof ClientError;
}

/**
 * The failure of a pairing this browser cannot keep, because it hands out no storage or its storage
 * takes nothing. It is no refusal of the runtime and no lost connection: the page says that site
 * data is the cause, never that the code is used up.
 */
export class StorageUnavailableError extends Error {
  /** Whether the runtime had redeemed the code before the storage failed: it is used up then. */
  readonly codeSpent: boolean;

  /**
   * @param codeSpent whether the code was redeemed before the storage failed
   */
  constructor(codeSpent: boolean) {
    super('storage_unavailable');
    this.name = 'StorageUnavailableError';
    this.codeSpent = codeSpent;
  }
}

/**
 * @param value the failure a caller caught
 * @returns whether this browser could not keep the pairing it asked for
 */
export function isStorageUnavailable(value: unknown): value is StorageUnavailableError {
  return value instanceof StorageUnavailableError;
}

/**
 * @param err the failure of a request
 * @returns whether the runtime gave no answer, which says nothing about a code, nor whether an answer
 *   was taken
 */
export function runtimeWasMissed(err: unknown): boolean {
  const message = err instanceof Error ? err.message : '';
  return message === 'network_offline' || message === 'timeout';
}

/**
 * The shape of a wire error code: a lower-case identifier with underscores (`scope_not_found`,
 * `timeout`). Anything else — a JavaScript message, an HTTP status, prose from a DOMException — is
 * not a code and is reported as unknown, so no view renders prose as a code.
 */
const ERROR_CODE_PATTERN = /^[a-z][a-z0-9_]*$/;

/**
 * Reads the code a failure stands for.
 *
 * A failure the client raised carries its own code; a daemon refusal carries the runtime's wire code
 * in its message (`httpError` keeps it there), which is what `displayError` resolves. An unreadable
 * failure answers the empty string, so the display layer's unknown fallback is drawn instead of a
 * JavaScript error's text. An answer with a status of the 500s whose code no text stands for is a
 * failure of the server, never a refusal: it answers `server_failed`.
 *
 * @param value the failure a caller caught
 * @returns the error code, or the empty string when none can be read
 */
export function errorCodeOf(value: unknown): string {
  const code = wireCodeOf(value);
  const status = (value as { status?: unknown } | null | undefined)?.status;
  const serverFailed = typeof status === 'number' && status >= 500;
  const named = namesFix(code) || SERVER_FAILURE_CODES.has(code);
  return serverFailed && !named ? 'server_failed' : code;
}

/**
 * Reads the code of a failed read of one plan or one epic.
 *
 * The runtime answers `scope_not_found` whatever kind was asked for; the page that asked names the
 * kind it did not find.
 *
 * @param value the failure a caller caught
 * @param kind the kind of the object the page asked for
 * @returns the error code, with the missing object named by its kind
 */
export function missingObjectCodeOf(value: unknown, kind: 'plan' | 'epic'): string {
  const code = errorCodeOf(value);
  return code === 'scope_not_found' ? `${kind}_not_found` : code;
}

/**
 * @param code an error code, or the empty string
 * @returns whether the catalogue names a sentence for it
 */
function namesFix(code: string): boolean {
  return (
    code.length > 0 && (hasMessage(`common.error.${code}.fix`) || hasMessage(`error.${code}.fix`))
  );
}

/**
 * @param value the failure a caller caught
 * @returns the code the failure itself carries, or the empty string when it carries none
 */
function wireCodeOf(value: unknown): string {
  if (isClientError(value)) {
    return value.code;
  }
  let message = '';
  if (value instanceof Error) {
    message = value.message;
  } else if (typeof value === 'string') {
    message = value;
  }
  const trimmed = message.trim();
  return ERROR_CODE_PATTERN.test(trimmed) ? trimmed : '';
}

/**
 * The one sentence an act's failure shows.
 *
 * An act that fails carries either one of the client's own codes or a daemon refusal, and both name
 * a sentence in the catalogue; that sentence is what the operator reads, never the failure's own
 * message — which is the bare code for a {@link ClientError} and a technical string otherwise. Where
 * no code can be read, or the catalogue carries no `.fix` entry for the code, the act's own failure
 * text stands in, so an unfamiliar failure still says what failed without printing its message.
 *
 * @param value the failure the act caught
 * @param fallback the act's own failure text, resolved from the view's catalogue key
 * @returns the sentence to show
 */
export function actFailureText(value: unknown, fallback: string): string {
  const code = wireCodeOf(value);
  return namesFix(code) ? displayError(code).fix : fallback;
}

/**
 * The same sentence, for a catalogue text that ends the sentence itself.
 *
 * `system.upgrade.check_failed` and its neighbours append their own full stop to `{reason}`, so a
 * sentence that carries one would double it; this keeps the text readable inside that wrapper.
 *
 * @param value the failure the act caught
 * @param fallback the act's own failure text, resolved from the view's catalogue key
 * @returns the sentence without its final period
 */
export function actFailureReason(value: unknown, fallback: string): string {
  return actFailureText(value, fallback).replace(/\.$/, '');
}
