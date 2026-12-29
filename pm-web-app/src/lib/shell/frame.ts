import type { RuntimeState } from '../stores/runtime';

/** What the frame reads of the store to know whether the shown page leads on. */
export type FrameState = Pick<
  RuntimeState,
  | 'isPaired'
  | 'isRevoked'
  | 'isOnboarded'
  | 'isOffline'
  | 'isStopped'
  | 'statusOwed'
  | 'isListenerClosed'
  | 'currentRoute'
  | 'firstCall'
>;

/** @param state the store's fields @returns whether the page of the closed network listener shows */
function showsListenerOff(state: FrameState): boolean {
  return state.isListenerClosed && state.currentRoute === 'listener-off';
}

/**
 * Whether a page of the runtime covers the open view: it is stopped, it is not reachable, or it was
 * never read, so that nothing is known of the machine yet.
 *
 * @param state the store's fields the answer depends on
 * @returns whether the open view waits behind that page
 */
export function runtimeCovers(
  state: Pick<FrameState, 'isStopped' | 'isOffline' | 'statusOwed'>,
): boolean {
  return state.isStopped || state.isOffline || state.statusOwed === true;
}

/**
 * Whether the page the app shows leads on to the destinations of the rail.
 *
 * A page that leads nowhere yet has no rail, no bottom bar, no trail and no search (`entry.adoc`,
 * Pages without the Rail): the pairing page with or without a reason, the first call, the network
 * listener turned off, a runtime that is stopped or not reachable, and the onboarding. The rail,
 * the bars and the shortcuts of the rail ask this one question, so they never disagree.
 *
 * @param state the store's fields the answer depends on
 * @returns whether the frame offers its destinations
 */
export function pageLeadsOn(state: FrameState): boolean {
  return (
    state.isPaired &&
    !state.isRevoked &&
    state.isOnboarded &&
    !state.firstCall &&
    !runtimeCovers(state) &&
    !showsListenerOff(state)
  );
}

/**
 * Whether the page the app shows has a top bar.
 *
 * The pairing page, with or without a reason, and the first call that follows in its place carry
 * the brand above their own heading and have none (`entry.adoc`, Pages without the Rail). Every
 * other page has one; a page without the rail carries the brand in it.
 *
 * @param state the store's fields the answer depends on
 * @returns whether the frame draws its top bar
 */
export function pageHasTopBar(state: FrameState): boolean {
  if (!state.isPaired || state.isRevoked) {
    return false;
  }
  // A runtime that cannot be reached and a closed listener stand in front of the first call.
  return !state.firstCall || runtimeCovers(state) || showsListenerOff(state);
}
