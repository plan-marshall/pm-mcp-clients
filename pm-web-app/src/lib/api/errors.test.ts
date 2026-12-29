import { describe, it, expect } from 'vitest';
import {
  ClientError,
  actFailureReason,
  actFailureText,
  errorCodeOf,
  isClientError,
  isStorageUnavailable,
  StorageUnavailableError,
} from './errors';
import { currentLocale, messagesStore } from '../i18n';
import { loadMessages } from '../../test/catalogue-fixture';

/**
 * The containment boundary of the display layer: only a wire-shaped code may become a code, so no
 * prose a JavaScript error carries can be rendered as one.
 */
describe('errorCodeOf', () => {
  it('reads the code of a failure the client raised itself', () => {
    expect(errorCodeOf(new ClientError('timeout'))).toBe('timeout');
    expect(errorCodeOf(new ClientError('network_offline'))).toBe('network_offline');
    expect(errorCodeOf(new ClientError('unauthorized'))).toBe('unauthorized');
  });

  it('reads a wire code a runtime refusal carries in its message', () => {
    expect(errorCodeOf(new Error('scope_not_found'))).toBe('scope_not_found');
    expect(errorCodeOf(new Error('invalid_code'))).toBe('invalid_code');
    expect(errorCodeOf('not_withdrawable')).toBe('not_withdrawable');
  });

  it('refuses prose, statuses and a DOMException as codes', () => {
    expect(errorCodeOf(new Error('HTTP 500'))).toBe('');
    expect(errorCodeOf(new Error('Failed to fetch'))).toBe('');
    expect(errorCodeOf(new Error('Invalid request path: //evil'))).toBe('');
    expect(errorCodeOf(new DOMException('The operation timed out.', 'TimeoutError'))).toBe('');
    expect(errorCodeOf('')).toBe('');
    expect(errorCodeOf(null)).toBe('');
    expect(errorCodeOf(undefined)).toBe('');
  });
});

describe('errorCodeOf for a failure of the server', () => {
  /** A failure as the client raises it for an answer with this status. */
  function answered(message: string, status: number): Error {
    return Object.assign(new Error(message), { status });
  }

  it.each([
    ['HTTP 500', 500],
    ['HTTP 502', 502],
    ['some_new_server_code', 503],
  ])('reads %s as the failure of the server', (message, status) => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    expect(errorCodeOf(answered(message, status))).toBe('server_failed');
  });

  it('keeps a code the catalogue names, and a refusal that is no failure of the server', () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));
    expect(errorCodeOf(answered('runtime_recovering', 503))).toBe('runtime_recovering');
    expect(errorCodeOf(answered('internal_error', 500))).toBe('internal_error');
    expect(errorCodeOf(answered('HTTP 404', 404))).toBe('');
    expect(errorCodeOf(answered('some_new_refusal', 409))).toBe('some_new_refusal');
  });
});

describe('isClientError', () => {
  it('tells a failure the client raised from any other', () => {
    expect(isClientError(new ClientError('timeout'))).toBe(true);
    expect(isClientError(new Error('timeout'))).toBe(false);
    expect(isClientError(null)).toBe(false);
  });
});

describe('actFailureText', () => {
  it("shows the sentence of the failure's code, never its message", () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

    expect(actFailureText(new ClientError('timeout'), 'Failed to do it')).toBe(
      'Try again; if it keeps taking this long, check that the runtime is running.',
    );
    expect(actFailureText(new Error('scope_not_found'), 'Failed to do it')).toBe(
      'Check the id or pick the entry from the list again.',
    );
  });

  it("falls back to the act's own failure text where no code can be read", () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

    expect(actFailureText(new Error('Failed to fetch'), 'Failed to do it')).toBe('Failed to do it');
    expect(actFailureText(undefined, 'Failed to do it')).toBe('Failed to do it');
  });

  it("uses the act's fallback for a wire-shaped code the catalogue lacks (PLAN-154 D5)", () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

    expect(actFailureText(new Error('unknown_future_wire_code'), 'Failed to mark report read')).toBe(
      'Failed to mark report read',
    );
    // A failure of the server says no more than the act's own text, which names what failed.
    expect(
      actFailureText(
        Object.assign(new Error('HTTP 500'), { status: 500 }),
        'Failed to mark report read',
      ),
    ).toBe('Failed to mark report read');
  });
});

describe('actFailureReason', () => {
  it('drops the sentence final period for a wrapper that ends the sentence', () => {
    currentLocale.set('en');
    messagesStore.set(loadMessages('en'));

    expect(actFailureReason(new ClientError('timeout'), 'Failed to do it')).toBe(
      'Try again; if it keeps taking this long, check that the runtime is running',
    );
    expect(actFailureReason(undefined, 'Failed to do it')).toBe('Failed to do it');
  });
});

describe('a browser that keeps no site data (WC-032)', () => {
  it('is told apart from every other failure of a pairing', () => {
    expect(isStorageUnavailable(new StorageUnavailableError(false))).toBe(true);
    expect(isStorageUnavailable(new Error('invalid_code'))).toBe(false);
    expect(isStorageUnavailable(new ClientError('timeout'))).toBe(false);
    expect(isStorageUnavailable(undefined)).toBe(false);
  });

  it('says whether the code was redeemed before the storage failed', () => {
    expect(new StorageUnavailableError(true).codeSpent).toBe(true);
    expect(new StorageUnavailableError(false).codeSpent).toBe(false);
  });
});
