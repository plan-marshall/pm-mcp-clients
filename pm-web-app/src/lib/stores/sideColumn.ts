/**
 * The side columns the templates draw, as the app shell needs to know them.
 *
 * The shell takes its own regions out of the tab and the accessibility order only while a page's
 * side column actually takes the screen on a phone (`navigation.adoc#side-columns`). The address's
 * `?chat=open` is no witness of that: a route can carry the flag without hosting a chat
 * (`/decisions/…?chat=open`, `/entries/…?chat=open`), and then nothing is there to dismiss. So the
 * template that draws the column reports it here, and the shell reads the report rather than the
 * address.
 */

import { writable } from 'svelte/store';

/** One side column a template draws, and whether it takes the template's whole space. */
export interface SideColumnPresence {
  /** Whether the column takes the space, the object hidden — the phone's fixed layer. */
  taken: boolean;
}

/** What the templates report: how many side columns they draw, and how many take the space. */
export interface SideColumnState {
  /** The side columns drawn right now. */
  shown: number;
  /** The side columns that take the screen right now. */
  taken: number;
}

const EMPTY: SideColumnState = Object.freeze({ shown: 0, taken: 0 });

const presence = new Set<SideColumnPresence>();

/** The side columns the templates draw right now. */
export const sideColumnStore = writable<SideColumnState>(EMPTY);

/** Publishes the current report as a new value, so a subscriber sees every change. */
function publish(): void {
  if (presence.size === 0) {
    sideColumnStore.set(EMPTY);
    return;
  }
  let taken = 0;
  for (const entry of presence) {
    if (entry.taken) {
      taken += 1;
    }
  }
  sideColumnStore.set({ shown: presence.size, taken });
}

/**
 * Reports a side column a template draws until the returned cleanup runs.
 *
 * A change of `taken` is a new registration: the caller re-runs its effect, whose cleanup releases
 * the old entry first, so the store never counts one column twice.
 *
 * @param entry the column, with whether it takes the space
 * @returns the cleanup that withdraws the report
 */
export function registerSideColumn(entry: SideColumnPresence): () => void {
  presence.add(entry);
  publish();
  return () => {
    presence.delete(entry);
    publish();
  };
}
