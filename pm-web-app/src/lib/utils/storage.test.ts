import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { browserStorage } from './storage';

/**
 * A browser that blocks site data answers the `localStorage` getter itself with a `SecurityError`
 * (Safari's "block all cookies", a sandboxed frame), so reading the property can throw before any
 * method is called.
 */
describe('the guarded storage accessor', () => {
  let restore: () => void;

  beforeEach(() => {
    const descriptor = Object.getOwnPropertyDescriptor(globalThis, 'localStorage');
    Object.defineProperty(globalThis, 'localStorage', {
      configurable: true,
      get() {
        throw new DOMException('site data blocked', 'SecurityError');
      },
    });
    restore = () => {
      if (descriptor) {
        Object.defineProperty(globalThis, 'localStorage', descriptor);
      }
    };
  });

  afterEach(() => {
    restore();
    vi.restoreAllMocks();
  });

  it('answers undefined instead of throwing when the browser refuses its storage', () => {
    expect(() => browserStorage()).not.toThrow();
    expect(browserStorage()).toBeUndefined();
  });

  it('answers the browser storage while it can be read', () => {
    restore();

    expect(browserStorage()).toBe(globalThis.localStorage);
  });
});
