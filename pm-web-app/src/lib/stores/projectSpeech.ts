/**
 * What each project lets dictate (PM-WF-24): the methods of its effective configuration, read for the
 * projects whose fields ask. The machine's own answer is the store's `machineSpeech`.
 */

import { get, writable, type Readable } from 'svelte/store';
import { apiClient } from '../api/client';

/**
 * The methods a project allows; `machine` where its configuration names none, so the machine's
 * apply; `unread` where they could not be read.
 */
export type ProjectMethods = readonly string[] | 'machine' | 'unread';

const known = writable<ReadonlyMap<string, ProjectMethods>>(new Map());

/** What is known by project; a project whose first read has no answer yet is absent. */
export const projectMethodsStore: Readable<ReadonlyMap<string, ProjectMethods>> = {
  subscribe: known.subscribe,
};

/** The latest read of each project that asked. Only its answer is taken. */
const reads = new Map<string, { underWay: boolean }>();

/**
 * Reads a project's methods. A read that fails leaves them unread, also where an earlier one was
 * answered: the project may have left a method out since, and the browser's own recognition asks the
 * runtime nothing.
 */
async function load(project: string): Promise<void> {
  const read = { underWay: true };
  reads.set(project, read);
  let answer: ProjectMethods;
  try {
    answer = (await apiClient.getProjectSpeechMethods(project)) ?? 'machine';
  } catch {
    answer = 'unread';
  }
  read.underWay = false;
  if (reads.get(project) === read) known.update((all) => new Map(all).set(project, answer));
}

/**
 * Reads the methods of a field's project, unless they are known or a read is under way.
 *
 * @param project the project of the field
 */
export async function ensureProjectMethods(project: string): Promise<void> {
  const answer = get(known).get(project);
  const isKnown = answer !== undefined && answer !== 'unread';
  if (isKnown || reads.get(project)?.underWay || !apiClient.isPaired()) return;
  await load(project);
}

/** Reads again what a project may have changed, for every project that asked. */
export function readProjectMethodsAgain(): void {
  for (const project of reads.keys()) void load(project);
}

/** Forgets every project with the pairing it was read over, also a read still under way. */
export function forgetProjectMethods(): void {
  reads.clear();
  known.set(new Map());
}
