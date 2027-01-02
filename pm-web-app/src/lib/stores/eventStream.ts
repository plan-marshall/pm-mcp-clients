/**
 * The shared subscription to the runtime's event stream for views and panels that react to the
 * events of one subject. One stream connection serves every listener; a listener that goes away
 * takes only itself off, and the stream closes once the last one left.
 */

import { apiClient } from '../api/client';

/** One listener of the runtime's events, as `apiClient.subscribeEvents` hands them over. */
export type RuntimeEventListener = (event: string, data: unknown) => void;

const listeners = new Set<RuntimeEventListener>();
let closeStream: (() => void) | null = null;

/**
 * Adds a listener to the shared subscription of the runtime's event stream.
 *
 * @param listener the callback for every event
 * @returns the function that removes this listener
 */
export function subscribeRuntimeEvents(listener: RuntimeEventListener): () => void {
  listeners.add(listener);
  closeStream ??= apiClient.subscribeEvents((event, data) => {
    for (const current of listeners) {
      try {
        current(event, data);
      } catch (error) {
        console.error('[eventStream] a listener failed', error);
      }
    }
  });
  return () => {
    listeners.delete(listener);
    if (listeners.size === 0 && closeStream !== null) {
      const close = closeStream;
      closeStream = null;
      close();
    }
  };
}
