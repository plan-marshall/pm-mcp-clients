import { describe, it, expect } from 'vitest';
import { pageHasTopBar, pageLeadsOn, type FrameState } from './frame';

/** A paired browser on a machine that is set up: the page every destination opens from. */
const LEADING: FrameState = {
  isPaired: true,
  isRevoked: false,
  isOnboarded: true,
  isOffline: false,
  isStopped: false,
  isListenerClosed: false,
  currentRoute: 'overview',
  firstCall: null,
};

const FIRST_CALL = { theme: true, language: true };

describe('the frame of a page', () => {
  it('offers its destinations and its top bar on a page of the app', () => {
    expect(pageLeadsOn(LEADING)).toBe(true);
    expect(pageHasTopBar(LEADING)).toBe(true);
  });

  // `entry.adoc`, Pages without the Rail: the third column is whether the brand stands in a top bar.
  it.each<[string, Partial<FrameState>, boolean]>([
    ['the pairing page', { isPaired: false }, false],
    ['the pairing page of an ended pairing', { isRevoked: true }, false],
    ['the first call', { firstCall: FIRST_CALL }, false],
    ['the onboarding', { isOnboarded: false, currentRoute: 'onboarding' }, true],
    ['a runtime that is not reachable', { isOffline: true }, true],
    ['a stopped runtime', { isStopped: true }, true],
    ['a machine that was never read', { statusOwed: true }, true],
    ['the closed network listener', { isListenerClosed: true, currentRoute: 'listener-off' }, true],
  ])('offers no destination on %s', (_page, change, topBar) => {
    const state = { ...LEADING, ...change };

    expect(pageLeadsOn(state)).toBe(false);
    expect(pageHasTopBar(state)).toBe(topBar);
  });

  it('keeps the destinations while a closed listener is only known, not shown', () => {
    expect(pageLeadsOn({ ...LEADING, isListenerClosed: true })).toBe(true);
  });

  it.each<[string, Partial<FrameState>]>([
    ['an unreachable runtime', { isOffline: true }],
    ['a stopped runtime', { isStopped: true }],
    ['the closed network listener', { isListenerClosed: true, currentRoute: 'listener-off' }],
  ])('keeps the top bar where %s stands in front of an open first call', (_page, change) => {
    expect(pageHasTopBar({ ...LEADING, firstCall: FIRST_CALL, ...change })).toBe(true);
  });
});
