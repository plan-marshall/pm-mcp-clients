/**
 * The attention inbox's store (UC-PLN-7; `shared/needs-and-find.adoc`, The List of What Waits).
 *
 * It holds the runtime's list of what waits, as `GET /api/v1/machine/needs-operator` serves it —
 * in the order served, the items that block running work first and then the oldest, sorted by
 * nothing on the client — and keeps it in step with the stream: `needs_operator.changed` re-reads
 * it, and an item that another client resolved leaves the list with the quiet notice its kind
 * names. A report is never an item: the runtime serves reports as reports, and a payload that
 * carries one drops it.
 *
 * The store names the place of every kind (`attentionTargetOf`) and the title of the object it
 * belongs to (`attentionTitleOf`), so the list and its act open the same place and cannot drift
 * apart. It carries no catalogue text: the view translates the keys it hands out.
 */

import { get, writable } from 'svelte/store';
import { decisionPathIn, MACHINE_ID } from '../api/decisionAddress';
import {
  apiClient,
  normaliseDisk,
  type DiskState,
  type NeedsOperatorItem,
  type NeedsOperatorLocation,
  type NeedsOperatorPage,
} from '../api/client';

/**
 * The kinds the runtime serves, in its order (`NeedsOperatorKind`): the decision, the waiver, any
 * other operator wait, the holds, new findings, the setup, then the machine's own items. A kind a
 * client predates reads as `other`, so one new kind never fails the whole list.
 */
export const ATTENTION_KINDS = Object.freeze([
  'decision',
  'waiver',
  'waits_for_you',
  'stalled',
  'overdue',
  'condition',
  'integrity_hold',
  'held',
  'landing_failed',
  'findings',
  'setup',
  'credential',
  'cleanup_due',
  'disk_short',
  'kit_refused',
  'other',
] as const);

/** One kind of what waits. */
export type AttentionKind = (typeof ATTENTION_KINDS)[number];

/** The id of the disks in the system view, which the act of a short disk opens. */
export const SYSTEM_DISKS_ID = 'disks';

/** The wire kind that is never an item of this list. */
const NEVER_AN_ITEM = 'report';

/** One item of the list, as the view reads it. */
export interface AttentionItem {
  /** Why it waits; an unknown wire kind reads as `other`. */
  kind: AttentionKind;
  /** The path of the item itself, or `null` when the runtime names none. */
  link: string | null;
  /** The project it belongs to, or `null` for the machine's own items. */
  project: NeedsOperatorLocation | null;
  /** The epic it belongs to, or `null`. */
  epic: NeedsOperatorLocation | null;
  /** The plan it belongs to, or `null`. */
  plan: NeedsOperatorLocation | null;
  /** When it started to wait, or `null` when the runtime measures none. */
  since: string | null;
  /**
   * What it blocks: one value of `plan`, `epic`, `setup`, `entry`, `task` or `nothing`, the same
   * vocabulary a decision carries (`needs-and-find.adoc`, What It Blocks); the wire may omit it, and
   * the view words that absence as the unknown word.
   */
  blocks?: string | null;
  /** Of a decision its title as the runtime serves it, untrusted plain text; `null` or absent for none. */
  title?: string | null;
  /** Of a `disk_short` the disk that is short; `null` or absent where the runtime names none. */
  disk?: DiskState | null;
}

/** The state of the one list of what waits. */
export interface AttentionState {
  /** The loaded items, in the order served. */
  items: AttentionItem[];
  /** The number of items of every page, as the runtime counts them. */
  total: number;
  /** The page the last read ended at. */
  page: number;
  /** Whether an older page exists: what `Show more` reads. */
  hasOlder: boolean;
  /** Whether the list was served at least once. */
  loaded: boolean;
  /** Whether a read is in flight. */
  isLoading: boolean;
  /** The code of a failed read; the list keeps what it had. */
  loadError: string | null;
  /** The kind of the item that last left because another client resolved it. */
  leftNotice: AttentionKind | null;
  /** How many departures the list announced, so two of one kind are announced twice. */
  leftSeq: number;
}

const initialState: AttentionState = {
  items: [],
  total: 0,
  page: 1,
  hasOlder: false,
  loaded: false,
  isLoading: false,
  loadError: null,
  leftNotice: null,
  leftSeq: 0,
};

/** The newest attention read; an answer an older read superseded never writes the store. */
let readGeneration = 0;

/**
 * The page a Show more asked for and has not shown yet.
 *
 * A `needs_operator.changed` that arrives while that read is in flight supersedes it, so without
 * this the re-read would cover only the pages already shown and the person's request would be lost
 * (UA-047).
 */
let askedPage: number | null = null;

/** The one store of the list of what waits. */
export const attentionStore = writable<AttentionState>({ ...initialState });

/** @returns the store's state to its start, so a later list starts clean */
export function resetAttention(): void {
  // A read that is still in flight belongs to the list that is gone: its answer must not refill it,
  // and a Show more it asked for must not outlive the reset.
  readGeneration += 1;
  askedPage = null;
  attentionStore.set({ ...initialState });
}

/**
 * @param wire the kind the runtime serves
 * @returns the kind as the client reads it, or `null` for a kind that is never an item
 */
function kindOf(wire: string | null | undefined): AttentionKind | null {
  const value = (wire ?? '').trim();
  if (!value) return 'other';
  if (value === NEVER_AN_ITEM) return null;
  if (value === 'waiver_request') return 'waiver';
  if (value === 'operator_wait') return 'waits_for_you';
  if (value === 'integrity_pause') return 'integrity_hold';
  return (ATTENTION_KINDS as readonly string[]).includes(value)
    ? (value as AttentionKind)
    : 'other';
}

/**
 * @param item one item as the runtime serves it
 * @returns the item the store keeps, or `null` for a kind that is never an item
 */
function itemOf(item: NeedsOperatorItem): AttentionItem | null {
  const kind = kindOf(item.kind);
  if (kind === null) {
    return null;
  }
  return {
    kind,
    link: item.link ?? null,
    project: item.project ?? null,
    epic: item.epic ?? null,
    plan: item.plan ?? null,
    since: item.since ?? null,
    blocks: item.blocks,
    // A blank title is none: the row then reads as it does for a runtime that serves no title.
    ...(typeof item.title === 'string' && item.title.trim().length > 0
      ? { title: item.title }
      : {}),
    ...(kind === 'disk_short' ? { disk: normaliseDisk(item.disk) } : {}),
  };
}

/**
 * @param items the items of a page
 * @returns the store's items, without the kinds that are never items
 */
function itemsOf(items: NeedsOperatorItem[] | null | undefined): AttentionItem[] {
  const kept: AttentionItem[] = [];
  for (const item of items ?? []) {
    const normalized = itemOf(item);
    if (normalized !== null) {
      kept.push(normalized);
    }
  }
  return kept;
}

/**
 * The id a link names under a path, decoded.
 *
 * @param link the link the runtime serves, e.g. `/api/v1/plans/fix-relay/decisions/Q-009`
 * @param prefix the API path the id follows, e.g. `/decisions/`
 * @returns the id, or `null` when the link names another resource
 */
function idIn(link: string | null, prefix: string): string | null {
  if (!link) return null;
  const index = link.indexOf(prefix);
  if (index < 0) return null;
  const raw = link.slice(index + prefix.length).split(/[/?#]/, 1)[0] ?? '';
  if (!raw) return null;
  try {
    return decodeURIComponent(raw);
  } catch {
    return null;
  }
}

/**
 * The decision an item's own link names. It is what tells two decisions of one plan apart where the
 * item carries no title of its own: their rows then share the plan's title and differ in this id.
 *
 * @param item one item of the list
 * @returns the decision its link names, or `null` when the link names none
 */
export function attentionDecisionOf(item: AttentionItem): string | null {
  return idIn(item.link, '/decisions/');
}

/**
 * The place an item's act opens: the address of the object the item belongs to.
 *
 * The runtime's own `link` names the place first, so a decision whose link names its decision
 * opens the decision and one that names its plan opens the plan. The machine's own items open
 * their own places: a due cleanup opens the cleanup job and a credential opens the settings'
 * providers, and a short disk the disks of the system view. A refused kit item opens nothing: the
 * app has no page of the kit yet, so its row says the command. Only an item that names nothing
 * opens the list itself.
 *
 * @param item one item of the list
 * @returns the path of the place the act opens, or an empty string for an item without one
 */
export function attentionTargetOf(item: AttentionItem): string {
  if (item.kind === 'disk_short') return `/system#${SYSTEM_DISKS_ID}`;
  if (item.kind === 'kit_refused') return '';
  const byLink = targetOfLink(item.link);
  if (byLink !== null) {
    return byLink;
  }
  if (item.plan?.id) return `/plans/${encodeURIComponent(item.plan.id)}`;
  if (item.epic?.id) return `/epics/${encodeURIComponent(item.epic.id)}`;
  if (item.project?.id) return `/projects/${encodeURIComponent(item.project.id)}`;
  return '/';
}

/**
 * @param item one item of the list
 * @returns the id of the refused kit item its link names, or an empty string for none
 */
export function attentionKitItemOf(item: AttentionItem): string {
  return item.kind === 'kit_refused' ? (idIn(item.link, '/kit/items/') ?? '') : '';
}

/**
 * The command of the terminal that performs an act the app has no page for.
 *
 * @param item one item of the list
 * @returns the command, or `null` for an item whose act the app opens
 */
export function attentionCommandOf(item: AttentionItem): string | null {
  if (item.kind !== 'kit_refused') return null;
  return item.project?.id ? `kit --project ${item.project.id}` : 'kit';
}

/**
 * @param link the item's own link
 * @returns the app's path for it, or `null` when the link names no place of the app
 */
function targetOfLink(link: string | null): string | null {
  if (!link) return null;
  if (link.includes('/system/cleanup')) return '/system/cleanup';
  if (link.includes('/credentials/')) return '/settings?tab=credentials';
  const plan = idIn(link, '/plans/');
  const epic = idIn(link, '/epics/');
  const decision = idIn(link, '/decisions/');
  if (decision) {
    // Another scope can ask a question of the same id, so the address names the scope as well.
    const scope =
      plan ??
      epic ??
      idIn(link, '/entries/') ??
      idIn(link, '/projects/') ??
      (link.includes('/machine/') ? MACHINE_ID : null);
    const id = scope === null ? decision : `${scope}/${decision}`;
    return `/decisions/${encodeURIComponent(id)}`;
  }
  if (plan) return `/plans/${encodeURIComponent(plan)}`;
  if (epic) return `/epics/${encodeURIComponent(epic)}`;
  const project = idIn(link, '/projects/');
  if (project) return `/projects/${encodeURIComponent(project)}`;
  return null;
}

/**
 * @param item one item of the list
 * @returns the title of the object it belongs to, or an empty string when it names none
 */
export function attentionTitleOf(item: AttentionItem): string {
  return (
    (item.plan?.title ?? '').trim() ||
    (item.epic?.title ?? '').trim() ||
    (item.project?.title ?? '').trim()
  );
}

/**
 * The kind mark of an item: the kind of the object it belongs to, not the reason it waits.
 *
 * @param item one item of the list
 * @returns the `KindMark` kind of its object
 */
export function attentionKindMarkOf(
  item: AttentionItem,
): 'project' | 'epic' | 'plan' | 'decision' | 'machine' {
  if (item.plan) return 'plan';
  if (item.epic) return 'epic';
  if (item.project) return 'project';
  if (attentionDecisionOf(item) !== null || item.kind === 'decision') return 'decision';
  return 'machine';
}

/**
 * The catalogue key an item without a title reads as.
 *
 * @param item one item of the list
 * @returns the key of the place or object the item names
 */
export function attentionFallbackKeyOf(item: AttentionItem): string {
  if (item.kind === 'cleanup_due') return 'overview.needs.subject.cleanup';
  if (item.kind === 'credential') return 'overview.needs.credential';
  if (item.kind === 'disk_short' && item.disk) {
    return item.disk.projects.length > 0
      ? 'overview.needs.subject.disk_projects'
      : 'overview.needs.subject.disk_store';
  }
  return `overview.needs.${item.kind}`;
}

/** A catalogue key with the word an item's act carries. */
export interface AttentionActLabel {
  /** The catalogue key of the act's word. */
  key: string;
}

/**
 * The catalogue key of the act word a kind asks for: one word per kind (`Decide`, `Review`,
 * `Answer`, `Check`, `Unblock`, `Triage`, `Set up`, `Renew`, `Clean up`, `Open`), never the
 * object's own name again.
 *
 * It takes the kinds an item of the store can have and no other: the wire's other spellings
 * (`waiver_request`, `operator_wait`, `integrity_pause`) are one of these by the time an item
 * exists, and a kind the contract does not name is `other`.
 *
 * @param kind one kind of the list
 * @returns the key of its act word
 */
export function attentionActKeyOf(kind: AttentionKind): string {
  switch (kind) {
    case 'decision':
      return 'overview.needs.act.decision';
    case 'waiver':
      return 'overview.needs.act.waiver';
    case 'waits_for_you':
      return 'overview.needs.act.waits_for_you';
    case 'stalled':
    case 'condition':
    case 'landing_failed':
    case 'overdue':
      return 'overview.needs.act.check';
    case 'integrity_hold':
    case 'held':
      return 'overview.needs.act.unblock';
    case 'findings':
      return 'overview.needs.act.findings';
    case 'setup':
      return 'overview.needs.act.setup';
    case 'credential':
      return 'overview.needs.act.credential';
    case 'cleanup_due':
      return 'overview.needs.act.cleanup_due';
    case 'disk_short':
      return 'overview.needs.act.disk_short';
    case 'kit_refused':
      return 'overview.needs.act.kit_refused';
    default:
      return 'overview.needs.act.open';
  }
}

/**
 * The word of an item's act: what the row asks the operator to do, one word per kind, never the
 * place it opens named again.
 *
 * @param item one item of the list
 * @returns the key of its act word
 */
export function attentionActLabelOf(item: AttentionItem): AttentionActLabel {
  return { key: attentionActKeyOf(item.kind) };
}

/**
 * @param value the figure the runtime served
 * @param fallback the figure to use when the runtime served none
 * @returns the served figure, or the fallback for an absent or unreadable one
 */
function countOf(value: number | null | undefined, fallback: number): number {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0 ? value : fallback;
}

/**
 * @param existing the items the list already shows
 * @param page the items a later page serves
 * @returns the page's items without the occurrences the list already holds
 *
 * Only as many occurrences are dropped as the list already holds, so a page that legitimately
 * serves two items of one row identity keeps both when the list holds none.
 */
function itemsNotAlreadyShown(existing: AttentionItem[], page: AttentionItem[]): AttentionItem[] {
  const held = new Map<string, number>();
  for (const item of existing) {
    const identity = identityOf(item);
    held.set(identity, (held.get(identity) ?? 0) + 1);
  }
  const kept: AttentionItem[] = [];
  for (const item of page) {
    const identity = identityOf(item);
    const count = held.get(identity) ?? 0;
    if (count > 0) {
      held.set(identity, count - 1);
      continue;
    }
    kept.push(item);
  }
  return kept;
}

/**
 * @param pages the items of the pages a re-read served, in the order served
 * @returns them with an item an earlier page already served kept once, at its first place
 */
function dedupeByAttentionIdentity(pages: AttentionItem[][]): AttentionItem[] {
  let kept: AttentionItem[] = [];
  for (const page of pages) {
    kept = [...kept, ...itemsNotAlreadyShown(kept, page)];
  }
  return kept;
}

/**
 * Reads one page of the list.
 *
 * Page 1 replaces the list; a later page is read by {@link loadMoreAttention}. A failed read
 * keeps the list it had and names the failure, so the rows never vanish under a lost connection.
 * Only the newest read writes the store: an answer a later read superseded never changes the rows,
 * the total, the loading state or the error.
 *
 * @param page the page to read, 1-based
 */
export async function loadAttention(page = 1): Promise<void> {
  if (!apiClient.isPaired()) {
    askedPage = null;
    return;
  }
  const generation = (readGeneration += 1);
  attentionStore.update((state) => ({ ...state, isLoading: true, loadError: null }));
  try {
    const answer: NeedsOperatorPage = await apiClient.getNeedsOperator(page);
    if (generation !== readGeneration) {
      return;
    }
    const items = itemsOf(answer.items);
    const total = countOf(answer.total, items.length);
    attentionStore.update((state) =>
      page <= 1
        ? {
            ...state,
            items,
            total,
            page: 1,
            hasOlder: answer.has_older === true,
            loaded: true,
            isLoading: false,
            loadError: null,
            ...departureOf(state, items, total, answer.has_older !== true),
          }
        : {
            ...state,
            // A later page is appended once: an exact repeat of an item the list already serves
            // must not show the row twice (PLAN-49 L3-5).
            items: [...state.items, ...itemsNotAlreadyShown(state.items, items)],
            total,
            page,
            hasOlder: answer.has_older === true,
            loaded: true,
            isLoading: false,
            loadError: null,
          },
    );
    if (askedPage !== null && page >= askedPage) {
      // The page a Show more asked for is shown, so the request is answered.
      askedPage = null;
    }
  } catch (error: unknown) {
    if (generation !== readGeneration) {
      return;
    }
    // A read that failed answers no request: the person sees the failure and asks Show more again,
    // and the next change reads the pages the list stands on.
    if (askedPage !== null && page >= askedPage) {
      askedPage = null;
    }
    attentionStore.update((state) => ({
      ...state,
      isLoading: false,
      loadError: (error as Error)?.message || 'network_offline',
    }));
  }
}

/**
 * Reads the next page at the end of the list, where the runtime reports one.
 *
 * The page is never read on scroll alone: the person asks for it with `Show more`
 * (`overview.needs.more`), so the count beside the rail entry and the rows on screen never
 * disagree about being complete.
 */
export async function loadMoreAttention(): Promise<void> {
  const state = get(attentionStore);
  if (!state.hasOlder || state.isLoading) {
    return;
  }
  const page = state.page + 1;
  // The request survives the read that supersedes it: {@link handleNeedsOperatorChanged} reads this
  // page too, and only the read that actually shows it clears the mark.
  askedPage = page;
  await loadAttention(page);
}

/**
 * @param item one item of the list
 * @returns what tells two short disks apart, which share kind and link: what lies on the disk; empty
 *   for an item that names no disk
 */
function diskIdentityOf(item: AttentionItem): string {
  if (!item.disk) return '';
  const projects = item.disk.projects.map((project) => project.id);
  return ['', item.disk.machine_store ? 'store' : '', ...projects].join('\u0000');
}

/**
 * @param item a short disk that was in the list
 * @param served the items the read served
 * @returns whether one of them is the same disk: it holds the machine's store as well, or a project
 *   of it. Which projects lie on a disk changes while it stays short. Where one of the two names no
 *   disk they are taken for the same, so space that did not come back is never announced
 */
function isStillShort(item: AttentionItem, served: AttentionItem[]): boolean {
  if (item.kind !== 'disk_short') return false;
  const { disk } = item;
  const projects = new Set(disk?.projects.map((project) => project.id));
  return served.some(
    ({ kind, disk: other }) =>
      kind === item.kind &&
      (!disk ||
        !other ||
        (disk.machine_store && other.machine_store) ||
        other.projects.some((project) => projects.has(project.id))),
  );
}

/**
 * @param item one item of the list
 * @returns the identity its row keeps — its kind, its link, the objects it belongs to and its since
 *   — so a neighbour never takes the key of the item that left, and two items of one kind without a
 *   link stay apart
 */
export function identityOf(item: AttentionItem): string {
  const where = [item.project?.id ?? '', item.epic?.id ?? '', item.plan?.id ?? ''].join('\u0000');
  return `${item.kind}\u0000${item.link ?? ''}\u0000${where}${diskIdentityOf(item)}\u0000${item.since ?? ''}`;
}

/**
 * @param item one item of the list
 * @returns the identity a departure is judged by: the row's own identity without its `since`
 *
 * The runtime re-serves an item with a later `since` when it is re-raised, and that is still the
 * same item: keying the departure on `since` made every moved timestamp look like a resolution in
 * another client (PLAN-49 L3-1).
 */
function departureIdentityOf(item: AttentionItem): string {
  const where = [item.project?.id ?? '', item.epic?.id ?? '', item.plan?.id ?? ''].join('\u0000');
  return `${item.kind}\u0000${item.link ?? ''}\u0000${where}${diskIdentityOf(item)}`;
}

/**
 * @param state the state before the read
 * @param items the items the read served
 * @returns the kind of the first item that left the list, or `null` when none did
 *
 * A departure this client made itself is not announced: when the decision was answered or
 * withdrawn here, the runtime's `needs_operator.changed` reports the same departure another
 * client's act would, and the mark the client left tells them apart. The comparison counts
 * occurrences, so two items that differ only in what the row keeps apart are still told apart.
 */
function leftOf(state: AttentionState, items: AttentionItem[]): AttentionKind | null {
  if (!state.loaded) {
    return null;
  }
  const remaining = new Map<string, number>();
  for (const item of items) {
    const identity = departureIdentityOf(item);
    remaining.set(identity, (remaining.get(identity) ?? 0) + 1);
  }
  for (const item of state.items) {
    const identity = departureIdentityOf(item);
    const count = remaining.get(identity) ?? 0;
    if (count > 0) {
      remaining.set(identity, count - 1);
      continue;
    }
    if (isStillShort(item, items)) continue;
    const decision = decisionPathIn(item.link);
    if (decision !== null && apiClient.takeLocalAnswer(decision)) {
      continue;
    }
    return item.kind;
  }
  return null;
}

/**
 * The notice a read owes, if any.
 *
 * A departure is credible when the served read is complete — the list holds every item — or, for a
 * partial read, only when the list shrank: a new item that pushes others to a later page is a
 * displacement, not a resolution. Every departure counts, so two of one kind are announced twice —
 * the frame changes the text's last character for the second one.
 *
 * @param state the state before the read
 * @param items the items the read served
 * @param total the total the read reported
 * @param complete whether the read served the whole list
 * @returns the notice fields to write, unchanged when nothing left
 */
function departureOf(
  state: AttentionState,
  items: AttentionItem[],
  total: number,
  complete: boolean,
): Pick<AttentionState, 'leftNotice' | 'leftSeq'> {
  const kept = {
    leftNotice: state.leftNotice,
    leftSeq: state.leftSeq,
  };
  if (!state.loaded || (!complete && total >= state.total)) {
    return kept;
  }
  const kind = leftOf(state, items);
  if (kind === null) {
    return kept;
  }
  return { leftNotice: kind, leftSeq: state.leftSeq + 1 };
}

/**
 * Keeps the list in step with the stream, after `needs_operator.changed`.
 *
 * The event's summary counts the machine's items, not the list's rows, so the list is re-read
 * rather than patched: only the read carries the rows' path, since and blocks, and only the read
 * can tell that an item was resolved elsewhere — which is the one case the quiet notice names.
 * Every page the person already opened is read again, and only the newest read writes the store.
 */
export async function handleNeedsOperatorChanged(): Promise<void> {
  const state = get(attentionStore);
  // Every page the person already opened is read again, and so is a page a Show more asked for
  // while its read was in flight: that request must not vanish with the read it superseded.
  const pages = Math.max(1, state.page, askedPage ?? 0);
  if (!apiClient.isPaired()) {
    return;
  }
  const generation = (readGeneration += 1);
  attentionStore.update((current) => ({ ...current, isLoading: true, loadError: null }));
  try {
    const answers = await Promise.all(
      Array.from({ length: pages }, (_unused, index) => apiClient.getNeedsOperator(index + 1)),
    );
    if (generation !== readGeneration) {
      return;
    }
    const last = answers.at(-1);
    if (last === undefined) {
      return;
    }
    const items = dedupeByAttentionIdentity(answers.map((answer) => itemsOf(answer.items)));
    const total = countOf(last.total, items.length);
    attentionStore.update((current) => ({
      ...current,
      items,
      total,
      page: Math.max(pages, countOf(last.page, 1)),
      hasOlder: last.has_older === true,
      loaded: true,
      isLoading: false,
      loadError: null,
      ...departureOf(state, items, total, last.has_older !== true),
    }));
    if (askedPage !== null && pages >= askedPage) {
      // The re-read served the page a Show more asked for, so the request is answered.
      askedPage = null;
    }
  } catch (error: unknown) {
    if (generation !== readGeneration) {
      return;
    }
    // A re-read that failed answers no request either: the person asks Show more again, and the
    // next change reads the pages the list stands on.
    if (askedPage !== null && pages >= askedPage) {
      askedPage = null;
    }
    attentionStore.update((current) => ({
      ...current,
      isLoading: false,
      loadError: (error as Error)?.message || 'network_offline',
    }));
  }
}
