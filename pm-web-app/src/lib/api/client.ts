import { decisionPathOf, type AddressedDecision } from './decisionAddress';
import { ClientError, StorageUnavailableError, errorCodeOf, runtimeWasMissed } from './errors';
import { browserStorage } from '../utils/storage';

export interface PairingResponse {
  device_secret: string;
  device_id: string;
  label: string;
}

export interface PairedDevice {
  device_id: string;
  label: string;
  paired_from?: string;
  created_at: string;
  last_used_at: string;
}

export interface ConnectionStatus {
  loopback_url?: string;
  loopback_open: boolean;
  lan_enabled: boolean;
  lan_url?: string;
  lan_fingerprint?: string;
  paired_devices_count: number;
  onboarded: boolean;
}

/**
 * Every state of the shared event stream, for the offline notice (UX-P-12).
 *
 * `connecting` is the first attempt, `connected` a live stream, `reconnecting` a dropped stream
 * that retries, and `offline` the state after the retries gave up.
 */
export const EVENT_STREAM_STATES = ['connecting', 'connected', 'reconnecting', 'offline'] as const;
export type EventStreamState = (typeof EVENT_STREAM_STATES)[number];

export interface RevokedEventData {
  reason?: string;
  /** The channel the device was revoked over, `cli` for the terminal. */
  channel?: string;
  /** The label of the device it was revoked from, where the event names one. */
  device?: string;
  revoked_at?: string;
  [key: string]: unknown;
}

export interface StatusResponse {
  status: string;
  version?: string;
  listener?: string;
  onboarded?: boolean;
  /** The lifecycle, as the daemon's own status resource writes it. */
  state?: string;
  /** The lifecycle, as the mock and the tests write it. */
  lifecycle_state?: string;
  draining_by?: string;
  /** `false` while a drain cannot be withdrawn: a signal's or the service manager's. */
  drain_withdrawable?: boolean;
  /** The same under the name the mock writes; the contract reads both. */
  can_withdraw?: boolean;
  drain_remaining_count?: number;
  drain_remaining_items?: string[];
  /** What follows a drain: `exit` or `restart`. */
  then?: string;
  machine?: {
    name?: string;
    onboarded?: boolean;
  };
  projects?: unknown[];
  web?: {
    enabled?: boolean;
    lan?: boolean;
    port?: number;
  };
}

export interface HypermediaLink {
  href: string;
  method?: string;
  next?: string;
}

/**
 * The identity mark of a project or an epic as the wire carries it (`IdentityMark` of `pm-api`; a
 * candidate contract until the daemon owner confirms it).
 *
 * `colour` is one of the ten hue names, or for an epic `tone:1` to `tone:6` of its project's hue;
 * `glyph` is on a project's mark only. A view never draws this record itself: `identityMark.ts`
 * turns it into what the mark components take, and answers no mark for a value it does not know.
 */
export interface IdentityMarkRecord {
  letters: string;
  colour: string;
  glyph?: string | null;
}

/** A proposal of the two letters and the colour of a mark (`GET /api/v1/identity-mark/proposal`). */
export interface IdentityMarkProposal {
  letters: string;
  colour: string;
}

export interface ProjectSummary {
  project_id: string;
  display_name: string;
  active_plans_count: number;
  active_epics_count: number;
  needs_operator_count: number;
  needs_operator_summary?: string | null;
  setup_needs_operator: boolean;
  last_activity_at?: string | null;
  /** The project's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

export interface ProjectOverviewResponse {
  projects: ProjectSummary[];
}

/** Where an item of what waits belongs: a project, an epic or a plan (`WorkLocation`). */
export interface NeedsOperatorLocation {
  id: string;
  title?: string | null;
  /** The identity mark of a project or an epic; a plan carries none. */
  mark?: IdentityMarkRecord | null;
}

/**
 * One item of the one list of everything that waits (UC-PLN-7, `NeedsOperatorItem`).
 *
 * The runtime derives it on read and serves it in its own order; a client keeps that order and
 * sorts nothing.
 */
export interface NeedsOperatorItem {
  /** The closed kind of the wait (`NeedsOperatorKind`); an unknown one reads as `other`. */
  kind: string;
  /** The path of the item itself, an absolute path of the local API, or absent. */
  link?: string | null;
  /** The project it belongs to, or absent for the machine's own items. */
  project?: NeedsOperatorLocation | null;
  /** The epic it belongs to, or absent. */
  epic?: NeedsOperatorLocation | null;
  /** The plan it belongs to, or absent. */
  plan?: NeedsOperatorLocation | null;
  /** When it started to wait, or absent when the runtime measures none. */
  since?: string | null;
  /**
   * What it blocks: one value of `plan`, `epic`, `setup`, `entry`, `task` or `nothing`, the same
   * vocabulary a decision carries (`needs-and-find.adoc`, What It Blocks). The wire may omit it; the
   * view words an absent value as the unknown word.
   */
  blocks?: string | null;
  /**
   * Of a decision its title: plain text that may come from outside the runtime, shown as text and
   * never rendered. Absent for every other kind.
   */
  title?: string | null;
  /** Of a `disk_short` the disk that is short, where the runtime names it. */
  disk?: DiskState | null;
}

/**
 * One disk the runtime works on (`DiskState`), named by what lies on it: the machine store, enrolled
 * projects, or both.
 */
export interface DiskState {
  /** Whether the machine store lies on it. */
  machine_store: boolean;
  /** The enrolled projects on it. */
  projects: NeedsOperatorLocation[];
  /** Its free space in bytes. */
  free_bytes: number;
  /** Whether it is short of space, so that jobs wait for it. */
  short: boolean;
  /** How many jobs wait for space on it. */
  jobs_waiting: number;
}

/**
 * Reads one disk as the runtime sent it.
 *
 * @param raw the disk
 * @returns the disk, or `null` for a value that names no free space
 */
export function normaliseDisk(raw: unknown): DiskState | null {
  if (typeof raw !== 'object' || raw === null) return null;
  const disk = raw as Record<string, unknown>;
  if (typeof disk['free_bytes'] !== 'number') return null;
  const projects = Array.isArray(disk['projects']) ? disk['projects'] : [];
  return {
    machine_store: disk['machine_store'] === true,
    projects: projects.filter(
      (one): one is NeedsOperatorLocation => typeof one?.id === 'string' && one.id !== '',
    ),
    free_bytes: disk['free_bytes'],
    short: disk['short'] === true,
    jobs_waiting: typeof disk['jobs_waiting'] === 'number' ? disk['jobs_waiting'] : 0,
  };
}

/** One page of the list of what waits (`GET /api/v1/machine/needs-operator`). */
export interface NeedsOperatorPage {
  /** The page number, 1-based. */
  page: number;
  /** How many pages the list has. */
  total_pages: number;
  /** Whether a newer page exists. */
  has_newer: boolean;
  /** Whether an older page exists; it is what `Show more` reads. */
  has_older: boolean;
  /** The number of items of every page. */
  total: number;
  /** The items of this page, in the runtime's order. */
  items: NeedsOperatorItem[];
}

export type ProjectReadiness = 'ready' | 'setup_needs' | 'released';

export interface EnrolledProject {
  project_id: string;
  display_name: string;
  remote_url?: string | null;
  readiness: ProjectReadiness;
  setup_needs_summary?: string | null;
  needs_operator_count: number;
  active_plans_count: number;
  active_epics_count: number;
  last_active?: string | null;
  is_favourite: boolean;
  is_released: boolean;
  /** The project's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

export interface BeingAddedProject {
  checkout_path: string;
  current_step: string;
  step_number: number;
  total_steps: number;
  continue_link?: string | null;
  abandon_link?: string | null;
  /** The mark chosen for the project while it is being added, or absent. */
  mark?: IdentityMarkRecord | null;
}

export interface ProjectExplorer {
  favourites: EnrolledProject[];
  recent: EnrolledProject[];
  all_projects: EnrolledProject[];
  being_added: BeingAddedProject[];
}

/** How far one step of a project's onboarding has come. */
export type ProjectOnboardingStepStatus =
  'done' | 'current' | 'waiting' | 'skipped' | 'needs_repair';

/** One step of a project's onboarding, as the runtime reports it. */
export interface ProjectOnboardingStep {
  /** The step's 1-based number, 1 to 10. */
  step: number;
  /** The catalogue suffix of the step's name, e.g. `identity`. */
  key?: string | null;
  /** The state that renders the step, e.g. `project.identity`. */
  state?: string | null;
  status: ProjectOnboardingStepStatus;
  summary?: string | null;
  reason?: string | null;
}

/**
 * The build environment of a project's jobs: the operator's login environment as the terminal
 * client captured it, never the runtime's own.
 */
export interface ProjectBuildEnvironment {
  /** When the terminal client last captured it. */
  captured_at?: string | null;
  /** Who captured it, `terminal` or `web`; absent on the runtime's own copy. */
  source?: string | null;
  /** The command that captures it, for a machine that has none yet. */
  command?: string | null;
  /** The variables, for the line that opens to them. */
  variables?: Record<string, string>;
}

/** One turn of the setup question chat. */
export interface ProjectChatTurn {
  role: string;
  text: string;
  at: string;
  untrusted: boolean;
}

/**
 * The representation of a project's onboarding (UC-PRJ-1).
 *
 * A run before its enrolment is addressed by its onboarding instance; after the enrolment the
 * same run is reached by its project id. The view reads one shape either way.
 */
export interface ProjectOnboardingState {
  project_id?: string | null;
  onboarding_id?: string | null;
  checkout_path?: string | null;
  /** The step the run waits at, 1 to 10. */
  step?: number | null;
  total_steps?: number | null;
  /** The state that renders the step, e.g. `project.identity`. */
  state?: string | null;
  summary?: string | null;
  steps?: ProjectOnboardingStep[];
  build_environment?: ProjectBuildEnvironment | null;
  /** Whether the setup question chat is offered, and why not where it is not. */
  chat_available?: boolean;
  chat_disabled_reason?: string | null;
  chat?: ProjectChatTurn[];
  /** A value changed in another client meanwhile. */
  conflict?: boolean;
  current_value?: string | null;
  wanted_value?: string | null;
  detected_domains?: string[];
  discovered_modules?: string[];
  credentials_needed?: string[];
  links?: Record<string, OnboardingLink | string>;
  /** What the state reports of its own, for a step without a screen here. */
  [key: string]: unknown;
}

/** One value of a project's own settings, with where it came from. */
export interface ProjectSettingsValue {
  aspect: string;
  value?: string | null;
  origin: string;
  choices?: string[];
}

/** A project's own settings, at one revision. */
export interface ProjectSettingsRecord {
  project_id: string;
  revision: number;
  values: ProjectSettingsValue[];
}

/** The outcome of saving one value of a project's settings. */
export interface ProjectSettingsUpdateResult {
  applied: boolean;
  conflict: boolean;
  revision: number;
  aspect?: string | null;
  current_value?: string | null;
}

/** One value the operator wanted to change while another client changed it first. */
export interface ProjectSettingsConflict {
  aspect: string;
  currentValue: string;
  wantedValue: string;
  revision: number;
}

export interface ProjectReleaseResult {
  project_id: string;
  plans_ended_count: number;
  epics_ended_count: number;
  entries_deleted_count: number;
  released_at?: string | null;
}

export interface ActivePlanSummary {
  plan_id: string;
  title: string;
  current_phase: string;
  phase_state: string;
  pausing_point?: string | null;
  phase_entered_at?: string | null;
  running_since?: string | null;
  tasks_done?: number;
  tasks_total?: number;
  epic_id?: string | null;
  epic_title?: string | null;
  pull_request_number?: number | null;
  pull_request_url?: string | null;
  off_track_signal?: string | null;
  needs_operator_kind?: string | null;
  needs_operator_count?: number | null;
  queued_revision?: QueuedRevisionRecord | null;
  /** The identity mark of the epic it belongs to, or absent. */
  epic_mark?: IdentityMarkRecord | null;
}

export interface ActiveEpicSummary {
  epic_id: string;
  title: string;
  running_since?: string | null;
  running_plans_count: number;
  staged_plans_count: number;
  plans_done?: number;
  plans_total?: number;
  needs_operator_kind?: string | null;
  needs_operator_count?: number | null;
  plans: ActivePlanSummary[];
  /** The epic's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

export interface AlongsideLanding {
  unit?: string | null;
  count?: number | null;
  state: string;
  kind: string;
  hold_kind?: string | null;
}

export interface ProjectDetailResponse {
  project_id: string;
  display_name: string;
  plans: ActivePlanSummary[];
  epics: ActiveEpicSummary[];
  alongside_landings: AlongsideLanding[];
  /** The open starts of the project, when the runtime reports them. */
  open_entries?: OpenEntrySummary[];
  /** The project's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

/** An open start, as the project's actions name it. */
export interface OpenEntrySummary {
  entry_id: string;
  kind: StartKind;
  source_count: number;
}

export interface ProcessTokens {
  total: number;
  input: number;
  output: number;
  floor: boolean;
  tasks_total: number;
  tasks_measured: number;
  none_yet: boolean;
  not_measured: boolean;
  /** The same figure by phase, when the runtime reports the breakdown. */
  by_phase?: TokenBreakdownItem[] | null;
  /** The same figure by role, when the runtime reports the breakdown. */
  by_role?: TokenBreakdownItem[] | null;
}

/** How an ended plan ended, when the process resource carries it. */
export interface ProcessEndedInfo {
  outcome?: string | null;
  reason?: string | null;
  ended_at?: string | null;
}

export interface OffTrackInfo {
  signal: string;
  action: string;
  value?: number | null;
  threshold?: number | null;
}

export interface LeafTask {
  task_id: string;
  role: string;
  harness: string;
  model: string;
  attempt: number;
  status: string;
  duration_seconds: number;
  tokens_so_far: number;
  activity_link?: string | null;
  off_track?: OffTrackInfo | null;
}

export interface LeafJob {
  job_id: string;
  kind: string;
  status: string;
  duration_seconds: number;
  tokens_so_far: number;
  log_link?: string | null;
}

export interface ProcessNode {
  node_id: string;
  title: string;
  kind: string;
  state: string;
  run_count: number;
  current_run: number;
  duration_seconds: number;
  prune_reason?: string | null;
  sub_nodes: ProcessNode[];
  leaf_tasks: LeafTask[];
  leaf_job?: LeafJob | null;
  waits_for?: string | null;
  links?: Record<string, string>;
}

/** What an open wait of a plan waits for (`WaitSubject` of `pm-api`). */
export interface WaitSubject {
  kind: string;
  address?: string | null;
  label?: string | null;
}

/** One open wait of a plan (`OpenWait` of `pm-api`, `time.now.waits[]`). */
export interface OpenWait {
  group: string;
  reason: string;
  since: string;
  expected_seconds?: number | null;
  last_change?: string | null;
  subject?: WaitSubject | null;
}

/** Where a running plan stands and what it waits for (`TimeNow` of `pm-api`). */
export interface PlanTimeNow {
  node_id: string;
  entered_at: string;
  unmeasured: boolean;
  waits: OpenWait[];
}

/** The plan's resource (`PlanResource` of `pm-api`): the plan and where its time goes. */
export interface PlanResource {
  plan_id: string;
  title?: string | null;
  current_phase?: string | null;
  phase_state?: string | null;
  time?: {
    started_at?: string;
    as_of?: string;
    now?: PlanTimeNow | null;
  } | null;
}

export interface ProcessTree {
  plan_id: string;
  title: string;
  project: {
    project_id: string;
    display_name?: string;
    link?: string;
    /** The project's identity mark, or absent (`ProcessProjectRef`). */
    mark?: IdentityMarkRecord | null;
  };
  epic?: {
    epic_id: string;
    title?: string;
    link?: string;
    /** The epic's identity mark, or absent (`ProcessEpicRef`). */
    mark?: IdentityMarkRecord | null;
  } | null;
  current_phase: string;
  phase_state: string;
  activity?: string | null;
  needs_operator: boolean;
  instance_version: number;
  tokens_so_far: ProcessTokens;
  nodes: ProcessNode[];
  current_position_path: string[];
  pull_request_number?: number | null;
  pull_request_url?: string | null;
  duration_seconds: number;
  /** How the plan ended, when the process resource carries it. */
  ended?: ProcessEndedInfo | null;
  /** The size of the plan's change at its last capture; a plan with none carries no field. */
  change?: ChangeSizeRecord | null;
  /** The chat revision the plan queued, as the process resource reports it; absent when none waits. */
  queued_revision?: QueuedRevisionRecord | null;
  /** Where the current version came from, where a chat's revision made it: the wire's `origin` (`{kind, chat_id, turn_id}`). */
  origin?: { chat_id: string; turn_id: string } | null;
}

/**
 * A plan's queued chat revision (`state-catalogue.adoc#chat`, Apply Paths): the point it waits for
 * and, where it names one, the task that boundary belongs to.
 */
export interface QueuedRevisionRecord {
  chat_id: string;
  turn_id: string;
  subject: { kind: string; id: string };
  chat_open: boolean;
  applies: { key: string; args?: Record<string, unknown> };
}

/** A tool call of an activity entry. */
export interface ActivityTool {
  name: string;
  /** What the call works on, a file or a command; the journal may carry none. */
  target: string | null;
}

/** The result of a tool call: its size and whether the call failed, never its content. */
export interface ActivityResult {
  bytes: number;
  failed: boolean;
}

/** A link of the task the worker followed. */
export interface ActivityLink {
  /** The relation: `ack`, `submit`, `ask`, `consult`, `yield` or `infeasible`. */
  rel: string;
  /** The id of the link's target; the journal carries no title of it. */
  target: string | null;
}

/** An off-track signal the runtime raised, and what it did. */
export interface ActivitySignal {
  signal: string;
  action: string;
}

/** A connection the runtime refused. */
export interface ActivityEgress {
  destination: string;
}

/**
 * One entry of a task's activity journal, as the runtime serves it on the first read and as the
 * payload of the stream's `activity` event (core's `activity-entry` schema).
 *
 * Every member is untrusted: {@link readActivityEntry} reads an entry and drops what has the
 * wrong type.
 */
export interface ActivityEntry {
  /** The entry's position in the journal, from 1; `0` where the runtime sent none. */
  seq: number;
  attempt: number;
  /** Who recorded the entry: `harness`, `runtime` or `server`. */
  source: string;
  /** The kind; one the client does not know is kept as it came and drawn as unknown. */
  kind: string;
  /** The instant the entry was recorded at. */
  at: string;
  /** What the model wrote, on a `text` entry. */
  text: string | null;
  /** Whether the journal cut the text. */
  truncated: boolean;
  /** The call, on a `tool_call` entry. */
  tool: ActivityTool | null;
  /** The result, on a `tool_result` entry. */
  result: ActivityResult | null;
  /**
   * The harness's own id of the call, on a `tool_call` and a `tool_result` entry; `null` where the
   * harness reports none. It pairs a result with its call and is compared only: never shown, never
   * stored and no key of anything else.
   */
  call_id: string | null;
  /** The changed file, on a `file_changed` entry. */
  path: string | null;
  /** Why the turn ended, on a `turn` entry. */
  stop_reason: string | null;
  /** The link, on a `link` entry. */
  link: ActivityLink | null;
  /** The question, on a `question` and an `answer_ack` entry. */
  question_id: string | null;
  /** The signal, on a `signal` entry. */
  signal: ActivitySignal | null;
  /** The refused connection, on an `egress` entry. */
  egress: ActivityEgress | null;
  /** The worker's launch model, on a `model_differs` entry. */
  launch_model: string | null;
  /** The model that answered, on a `model_differs` entry. */
  served_model: string | null;
  /** How the attempt ended, on an `attempt_end` entry. */
  end: string | null;
  /** The lines of the harness the runtime could not map, on an `attempt_end` entry. */
  unmapped_lines: number | null;
}

/** The event of the activity stream whose payload is one {@link ActivityEntry}. */
export const ACTIVITY_EVENT = 'activity';

/**
 * The event by which a stream says that it lost events: the client reads the scope's resources
 * again.
 */
export const ACTIVITY_RESET_EVENT = 'reset';

/**
 * @param value a value of the wire
 * @returns the value when it is an object that is no list, otherwise `null`
 */
function wireObject(value: unknown): Record<string, unknown> | null {
  return value !== null && typeof value === 'object' && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : null;
}

/**
 * @param value a value of the wire
 * @returns the value when it is a string, otherwise `null`
 */
function wireText(value: unknown): string | null {
  return typeof value === 'string' ? value : null;
}

/**
 * @param value a value of the wire
 * @returns the value when it is a finite number, otherwise `null`
 */
function wireNumber(value: unknown): number | null {
  return typeof value === 'number' && Number.isFinite(value) ? value : null;
}

/** A `call_id` the contract allows: 1 to 128 characters, counted as code points like its schema. */
const CALL_ID = /^.{1,128}$/su;

/**
 * @param value the `call_id` member of an entry
 * @returns the id, or `null` when the member is no string of 1 to 128 characters
 */
function readActivityCallId(value: unknown): string | null {
  const id = wireText(value);
  return id !== null && CALL_ID.test(id) ? id : null;
}

/**
 * @param value the `tool` member of an entry
 * @returns the call, or `null` when the member is no object or names no tool
 */
function readActivityTool(value: unknown): ActivityTool | null {
  const tool = wireObject(value);
  const name = wireText(tool?.name);
  return tool && name !== null ? { name, target: wireText(tool.target) } : null;
}

/**
 * @param value the `result` member of an entry
 * @returns the result, or `null` when the member carries no size or no failure flag
 */
function readActivityResult(value: unknown): ActivityResult | null {
  const result = wireObject(value);
  const bytes = wireNumber(result?.bytes);
  return result && bytes !== null && typeof result.failed === 'boolean'
    ? { bytes, failed: result.failed }
    : null;
}

/**
 * @param value the `link` member of an entry
 * @returns the link, or `null` when the member is no object or names no relation
 */
function readActivityLink(value: unknown): ActivityLink | null {
  const link = wireObject(value);
  const rel = wireText(link?.rel);
  return link && rel !== null ? { rel, target: wireText(link.target) } : null;
}

/**
 * @param value the `signal` member of an entry
 * @returns the signal, or `null` when the member lacks the signal or the action
 */
function readActivitySignal(value: unknown): ActivitySignal | null {
  const raised = wireObject(value);
  const signal = wireText(raised?.signal);
  const action = wireText(raised?.action);
  return signal !== null && action !== null ? { signal, action } : null;
}

/**
 * @param value the `egress` member of an entry
 * @returns the refused connection, or `null` when the member names no destination
 */
function readActivityEgress(value: unknown): ActivityEgress | null {
  const destination = wireText(wireObject(value)?.destination);
  return destination === null ? null : { destination };
}

/**
 * Reads one entry of the activity journal, from the first read or from the stream.
 *
 * It is the one reader of an entry: a member of the wrong type is dropped and the rest is kept,
 * a kind that is no string reads as the empty kind, which no client knows, and nothing here
 * throws. The envelope of a stream event shares its `at` with the entry and its other members
 * (`event`, `scope`) are read past.
 *
 * @param value an element of `entries`, or the data of an `activity` event
 * @returns the entry, or `null` when the value is no object
 */
export function readActivityEntry(value: unknown): ActivityEntry | null {
  const source = wireObject(value);
  if (!source) return null;
  return {
    seq: wireNumber(source.seq) ?? 0,
    attempt: wireNumber(source.attempt) ?? 0,
    source: wireText(source.source) ?? '',
    kind: wireText(source.kind) ?? '',
    at: wireText(source.at) ?? '',
    text: wireText(source.text),
    truncated: source.truncated === true,
    tool: readActivityTool(source.tool),
    result: readActivityResult(source.result),
    call_id: readActivityCallId(source.call_id),
    path: wireText(source.path),
    stop_reason: wireText(source.stop_reason),
    link: readActivityLink(source.link),
    question_id: wireText(source.question_id),
    signal: readActivitySignal(source.signal),
    egress: readActivityEgress(source.egress),
    launch_model: wireText(source.launch_model),
    served_model: wireText(source.served_model),
    end: wireText(source.end),
    unmapped_lines: wireNumber(source.unmapped_lines),
  };
}

/**
 * @param value the `entries` member of a task's activity
 * @returns the entries it carries, in their order; what is no entry is left out
 */
export function readActivityEntries(value: unknown): ActivityEntry[] {
  if (!Array.isArray(value)) return [];
  return value.map(readActivityEntry).filter((entry): entry is ActivityEntry => entry !== null);
}

export interface TaskActivity {
  task_id: string;
  role: string;
  harness: string;
  model: string;
  attempt: number;
  duration_seconds: number;
  tokens_so_far: number;
  entries: ActivityEntry[];
  off_track?: OffTrackInfo | null;
  /** Whether the harness gives no event stream, so only the server's entries are shown. */
  server_only?: boolean;
  /**
   * The position of the last entry of this page: the request for the next page and the stream take
   * it as their `cursor`. Absent where the runtime names none.
   */
  next_cursor?: number | null;
  /** Whether entries follow this page. */
  has_more?: boolean;
}

/** The status of one changed file of a plan's change, as git reports it. */
export type ChangedFileStatus = 'added' | 'modified' | 'deleted' | 'renamed';

/**
 * One changed file of a plan's change, at the plan's last capture (`plan-changes`).
 *
 * The path and the path the file was renamed from come from the project: a view shows them as
 * plain text, never as markup and never as a link it follows.
 */
export interface PlanChangedFile {
  path: string;
  renamed_from?: string | null;
  status: ChangedFileStatus;
  added: number;
  removed: number;
  binary: boolean;
  unplanned: boolean;
}

/** One line of a hunk: context of both sides, removed from the base, or added by the capture. */
export interface PlanChangeLine {
  kind: 'context' | 'removed' | 'added';
  text: string;
}

/** One hunk of a file's change, with its position on both sides. */
export interface PlanChangeHunk {
  old_start: number;
  old_len: number;
  new_start: number;
  new_len: number;
  lines: PlanChangeLine[];
}

/**
 * One file of a plan's change with its hunks, as the file route answers it.
 *
 * The answer carries no `head`: it belongs to the row of the list the caller holds, and a list
 * that moved makes the answer stale (`plan-view.adoc`, `#changes`).
 */
export interface PlanChangeFile {
  path: string;
  hunks: PlanChangeHunk[];
  binary: boolean;
  truncated: boolean;
  lines_omitted?: number;
}

/**
 * What a plan's changes answer: the list of the last capture, or one of the two refusals.
 *
 * The `state` member names which answer this is, so a view branches on it instead of on the
 * presence of a list: before the first capture there is no list, and a capture whose commit is
 * gone answers `unavailable` with its reason.
 */
export type PlanChangesAnswer =
  | {
      plan_id: string;
      state: 'captured';
      head: string;
      base_ref: string;
      files: PlanChangedFile[];
      /** Whether the runtime cut the list; an absent mark reads as a whole list. */
      truncated?: boolean;
      /** The count of files the runtime left out, present only on a cut list. */
      files_omitted?: number;
    }
  | { plan_id: string; state: 'not_captured' }
  | { plan_id: string; state: 'unavailable'; reason: string };

export interface EpicProcessPlan {
  plan_id: string;
  title: string;
  current_phase: string;
  phase_state: string;
  tasks_done: number;
  tasks_total: number;
  running: boolean;
}

export interface EpicProcess {
  epic_id: string;
  project: string;
  title: string;
  state: string;
  running_plans: EpicProcessPlan[];
  staged_plans: EpicProcessPlan[];
  alongside_landings: string[];
  tokens_so_far?: ProcessTokens | null;
  review_ready: boolean;
  /** The epic's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
  /** The identity mark of the project it belongs to, or absent. */
  project_mark?: IdentityMarkRecord | null;
}

export interface EndedWorkItem {
  id?: string;
  item_id?: string;
  kind: string;
  title: string;
  outcome?: string | null;
  terminal_reason?: string | null;
  pull_request_number?: number | null;
  pull_request_url?: string | null;
  reason?: string | null;
  ended_at: string;
  /** An ended epic's identity mark, as it was stored; a plan carries none. */
  mark?: IdentityMarkRecord | null;
}

export interface EndedWorkPage {
  project_id: string;
  page: number;
  total_pages: number;
  has_newer: boolean;
  has_older: boolean;
  items: EndedWorkItem[];
  /** The project's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

/** The closed kind of a match of finding work by name (UC-PLN-8). */
export type FindKind = 'project' | 'epic' | 'plan' | 'decision' | 'report';

/** Where a match belongs: a project, an epic, or a plan, by its id and its title. */
export interface FindLocation {
  id: string;
  title?: string | null;
  /** The identity mark of a project or an epic; a plan carries none. */
  mark?: IdentityMarkRecord | null;
}

/**
 * One match of finding work by name, as the runtime serves it.
 *
 * `ended` marks work that has ended, and `outcome` says how it ended; a running match carries
 * neither. The title is plain text and is shown as a text node.
 */
export interface FindMatch {
  kind: FindKind;
  id: string;
  title: string;
  project?: FindLocation | null;
  epic?: FindLocation | null;
  plan?: FindLocation | null;
  ended: boolean;
  outcome?: string | null;
}

/** One page of the matches of `GET /api/v1/find?q=`, in the runtime's order. */
export interface FindPage {
  page: number;
  total_pages: number;
  has_newer: boolean;
  has_older: boolean;
  query: string;
  matches: FindMatch[];
}

/** One link of a state's operator envelope, in the order the runtime offers them. */
export interface OperatorLink {
  id?: string;
  rel?: string;
  /** Whether the runtime marks the link as the one to take by default. */
  preselected?: boolean;
}

/** The operator envelope of a state: what kind of state it is, and the links it offers. */
export interface OperatorEnvelope {
  state?: { state_id?: string; kind?: string };
  links?: OperatorLink[];
}

export interface StateRepresentation {
  scope?: string;
  state?: string;
  summary?: string;
  operator?: OperatorEnvelope;
  links?: Record<string, HypermediaLink | string>;
  _links?: Record<string, HypermediaLink | string>;
  [key: string]: unknown;
}

export interface ActionAvailability {
  action: string;
  available: boolean;
  reason?: string | null;
}

export interface WorkActions {
  subject_id: string;
  subject_kind: string;
  state: string;
  pausing_point?: string | null;
  hold_kind?: string | null;
  epic_id?: string | null;
  /** Whether an epic starts its plans by itself, where the runtime reports it. */
  auto_enabled?: boolean | null;
  /** How many files a plan may share with a running one, where the runtime reports it. */
  overlap_max_files?: number | null;
  /** The plan the runtime started with Next plan, where it reports one. */
  started_plan?: string | null;
  actions: ActionAvailability[];
}

/** One row of an epic's workstream, as the epic resource carries it. */
export interface EpicWorkRow {
  plan_id: string;
  title: string;
  status: string;
  wait_reason?: string | null;
  wait_plan_id?: string | null;
  /** The instant the row began to wait, so the view can say since when. */
  wait_since?: string | null;
  overlap_files?: string[];
  pull_request_number?: number | null;
  pull_request_url?: string | null;
  change?: string | null;
  objective?: string | null;
  deliverables?: string[];
  surface?: string[];
  dependencies?: string[];
}

/** A workstream of an epic, with its rows. */
export interface EpicWorkstream {
  id: string;
  name: string;
  open: boolean;
  rows: EpicWorkRow[];
}

/** How many findings or watches an epic carries, by their state. */
export interface RegisterSummary {
  new: number;
  open: number;
  kept: number;
}

/** One token figure: a plan's, an epic's own tasks', or the epic's total. */
export interface TokenFigure {
  total: number;
  input: number;
  output: number;
  measured: boolean;
  floor: boolean;
  measured_tasks: number;
  not_measured_tasks: number;
}

/** One plan's share of an epic's tokens. */
export interface PlanTokenFigure {
  plan_id: string;
  figure: TokenFigure;
}

/** The epic's tokens: its plans' sum and its own tasks, with the per-plan detail. */
export interface EpicTokens {
  total: TokenFigure;
  own: TokenFigure;
  plans: PlanTokenFigure[];
  not_measured: boolean;
  not_measured_count: number;
}

/** One event of the epic's history. */
export interface EpicEvent {
  at: string;
  text: string;
}

/** The epic as a resource (UC-PLN-5). */
export interface EpicResource {
  epic_id: string;
  project_id: string;
  display_name: string;
  link?: string | null;
  state: string;
  auto_start: boolean;
  overlap_max_files: number;
  scope: number;
  running?: number | null;
  terminal_reason?: string | null;
  workstreams: EpicWorkstream[];
  sources: string[];
  landings: number;
  findings: RegisterSummary;
  watches: RegisterSummary;
  tokens: EpicTokens;
  events: EpicEvent[];
  /** The epic's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
  /** The identity mark of the project it belongs to, or absent. */
  project_mark?: IdentityMarkRecord | null;
}

/** One line of the archive check. */
export interface ArchiveCheckLine {
  label: string;
  passed: boolean;
  note?: string | null;
  action?: string | null;
}

/** Whether an epic is through, with the lines the runtime checked. */
export interface ArchiveCheck {
  epic_id: string;
  lines: ArchiveCheckLine[];
  carried_findings: number;
  carried_watches: number;
  completion_review_first: boolean;
  passed: boolean;
}

/** One item of a findings or watches review. */
export interface ReviewItem {
  item_id: string;
  register: string;
  statement: string;
  rules: string[];
  origin: string;
  trust: string;
  /** The item's disposition (`open`, `kept`, `watch`, `dropped`, `promoted`); the wire names no `state` of an item. */
  disposition: string;
  /** What the planning role proposes; the kind is the wire's word, a later one included. */
  proposal?: ReviewProposal | null;
  /** The version of the record the item stands on, which an answer to its proposal names. */
  version?: string | null;
}

/** What the planning role proposes for an item, and why. */
export interface ReviewProposal {
  kind: string;
  rationale: string;
}

/** An undecided item with its proposal as the operator saw it. */
export interface SeenProposal {
  item_id: string;
  proposal: ReviewProposal;
  version: string;
}

/** The kinds of proposal this app knows, as `pm-api`'s `ReviewProposal.Kind` names them. */
export const REVIEW_PROPOSAL_KINDS = ['keep', 'drop', 'promote', 'move_to_watches'] as const;

/** The acts on one item of a register under review; each is the last segment of its route. */
export const REVIEW_ITEM_ACTIONS = [
  'keep',
  'drop',
  'promote',
  'edit',
  'instruct',
  'accept',
  'instruct_again',
  'discard',
  'stage',
  'back',
] as const;
export type ReviewItemAction = (typeof REVIEW_ITEM_ACTIONS)[number];

/** What makes a watch be checked again: the epic's next landing, or the default branch moving on. */
export const WATCH_TRIGGERS = ['landing', 'base_advanced'] as const;
export type WatchTrigger = (typeof WATCH_TRIGGERS)[number];

/** A plan the planning role drafts for a promoted item. */
export interface DraftedPlan {
  plan_id: string;
  objective?: string | null;
  deliverables: string[];
  surface: string[];
  dependencies: string[];
}

/** The old against the new of an edit or a redraft. */
export interface ReviewReadBack {
  kind: string;
  before?: string | null;
  after?: string | null;
  plan?: DraftedPlan | null;
}

/** The review of one register of an epic. */
export interface ReviewResource {
  review_id: string;
  epic_id: string;
  register: string;
  items: ReviewItem[];
  decided: number;
  total: number;
  state: string;
  drafted_plan?: DraftedPlan | null;
  read_back?: ReviewReadBack | null;
}

export interface AwaitedRecord {
  kind: string;
  id: string;
  since: string;
  duration?: number | null;
  last_change?: string | null;
}

export interface HoldRecord {
  hold_id: string;
  subject_id: string;
  subject_kind: string;
  kind: string;
  cause: string;
  attempts: number;
  last_tried_at?: string | null;
  file_path?: string | null;
  recorded_size?: number | null;
  recorded_digest?: string | null;
  current_size?: number | null;
  current_digest?: string | null;
  acts: string[];
  pull_request_url?: string | null;
  since?: string | null;
  awaited?: AwaitedRecord | null;
  plan_id?: string | null;
}

export interface HoldResolutionResult {
  hold_id: string;
  released: boolean;
  cause?: string | null;
  subject: string;
}

export interface PlanSettingsValue {
  aspect: string;
  value?: string | null;
  origin: string;
  choices?: string[];
}

export interface PlanSettingsRecord {
  plan_id: string;
  revision: number;
  values: PlanSettingsValue[];
}

export interface PlanSettingsUpdateResult {
  applied: boolean;
  conflict: boolean;
  revision: number;
  current_value?: string | null;
  state?: string | null;
}

export interface ReportFrom {
  project?: string;
  epic?: string;
  plan?: string;
  project_title?: string;
  epic_title?: string;
  plan_title?: string;
  /** The phase the report names, where the wire carries it. */
  phase?: string;
  /** The role the report names, where the wire carries it. */
  role?: string;
  /** The harness the report names, where the wire carries it. */
  harness?: string;
  /** The model the report names, where the wire carries it. */
  model?: string;
  /** The identity mark of the project it belongs to, or absent. */
  project_mark?: IdentityMarkRecord | null;
  /** The identity mark of the epic it belongs to, or absent. */
  epic_mark?: IdentityMarkRecord | null;
}

export interface ReportItem {
  id: string;
  from: ReportFrom;
  kind: string;
  subject: string;
  subject_params?: Record<string, unknown>;
  body?: string;
  created_at: string;
  sent_at?: string;
  read_at?: string;
  read_channel?: string;
  read_device?: string;
  /** The local-API path of the view the report opens, absent or `null` where there is none. */
  detail?: string | null;
  created?: string;
  sent?: string;
  summary?: string;
  /** The kind of the subject the report is about, where the runtime names it. */
  subject_kind?: string;
  /** Whether the cleanup has deleted the report's subject since it was written. */
  subject_deleted?: boolean;
  /** The report's own headline, where the wire carries one beside the subject. */
  title?: string;
  /** The state the report names, where the wire carries one. */
  status?: string;
}

/**
 * Reads an identity mark off a record whose members are not typed yet.
 *
 * @param raw the member as the runtime sent it
 * @returns the mark when it carries letters and a colour as texts, else `undefined`: whether the
 *   values are ones this client draws is the mapping's to say (`display/identityMark.ts`)
 */
export function identityMarkRecordOf(raw: unknown): IdentityMarkRecord | undefined {
  if (typeof raw !== 'object' || raw === null) return undefined;
  const { letters, colour, glyph } = raw as Record<string, unknown>;
  if (typeof letters !== 'string' || typeof colour !== 'string') return undefined;
  return typeof glyph === 'string' ? { letters, colour, glyph } : { letters, colour };
}

/** The refusal of a pair in use: who holds it, the pair asked for and the free pairs offered. */
export interface IdentityMarkRefusal {
  /** The project or epic that uses the pair. */
  holder: string;
  /** The pair that was asked for. */
  pair: string;
  /** The first free pairs of the rule, in its order. */
  free_pairs: string[];
}

/** The wire code of the refusal of a pair in use. */
export const IDENTITY_MARK_IN_USE = 'identity_mark_in_use';

/**
 * Reads the refusal of a pair in use off a failed act.
 *
 * @param failure what the act threw
 * @returns the holder, the pair and the free pairs when the runtime refused the pair as in use,
 *   else `null`
 */
export function identityMarkRefusalOf(failure: unknown): IdentityMarkRefusal | null {
  if (!(failure instanceof Error) || failure.message !== IDENTITY_MARK_IN_USE) return null;
  return identityMarkRefusalIn((failure as Error & { body?: unknown }).body);
}

/**
 * Reads the refusal of a pair in use off the body of an answer. An act whose `409` is an answer
 * and no failure, as a step of the project onboarding is, hands the refusal over this way.
 *
 * @param body the body of the answer
 * @returns the holder, the pair and the free pairs when the body is that refusal, else `null`
 */
export function identityMarkRefusalIn(body: unknown): IdentityMarkRefusal | null {
  if (typeof body !== 'object' || body === null) return null;
  const { error, holder, pair, free_pairs: free } = body as Record<string, unknown>;
  if (error !== IDENTITY_MARK_IN_USE) return null;
  if (typeof holder !== 'string' || typeof pair !== 'string') return null;
  return {
    holder,
    pair,
    free_pairs: Array.isArray(free)
      ? free.filter((entry): entry is string => typeof entry === 'string')
      : [],
  };
}

/**
 * Reads the origin of a report under the names the views read.
 *
 * The runtime writes the identifiers as `project_id`, `epic_id`, and `plan_id`, and only so; the
 * views read the short names `project`, `epic`, and `plan`.
 *
 * @param raw the origin as the runtime sent it
 * @returns the same origin under the short names
 */
function normaliseReportFrom(raw: unknown): ReportFrom {
  const from = (raw ?? {}) as Record<string, unknown>;
  const text = (key: string): string | undefined => {
    const value = from[key];
    return typeof value === 'string' && value.length > 0 ? value : undefined;
  };
  return {
    project: text('project_id'),
    epic: text('epic_id'),
    plan: text('plan_id'),
    project_title: text('project_title'),
    epic_title: text('epic_title'),
    plan_title: text('plan_title'),
    phase: text('phase'),
    role: text('role'),
    harness: text('harness'),
    model: text('model'),
    project_mark: identityMarkRecordOf(from.project_mark),
    epic_mark: identityMarkRecordOf(from.epic_mark),
  };
}

/**
 * Normalises a token breakdown line from the runtime's wire names.
 *
 * The record names the line `label` and its figures `tokens`, `input_tokens`, and
 * `output_tokens`; the completion report renders them as `name`, `total`, `input`, and
 * `output`.
 *
 * @param raw the line as the runtime sent it
 * @returns the line under the names the views read
 */
function normaliseTokenBreakdown(raw: unknown): TokenBreakdownItem {
  const line = (raw ?? {}) as Record<string, unknown>;
  const number = (key: string): number => {
    const value = line[key];
    return typeof value === 'number' ? value : 0;
  };
  const text = (key: string): string | undefined => {
    const value = line[key];
    return typeof value === 'string' ? value : undefined;
  };
  return {
    name: text('label') ?? '',
    total: number('tokens'),
    input: number('input_tokens'),
    output: number('output_tokens'),
    unmeasured: number('unmeasured_tasks'),
    floor: line['is_floor'] === true,
    // The record writes the role's pin (`claude:opus-5.5 · high`) as `details`; the raw token
    // components travel as `components` of their own.
    harness_model: text('details'),
    effort: text('effort'),
    components: line['components'] as TokenComponentRecord | undefined,
  };
}

/**
 * Normalises the completion report's token usage from the runtime's wire names.
 *
 * @param raw the token usage as the runtime sent it
 * @returns the usage under the names the views read
 */
function normaliseTokenUsage(raw: unknown): TokenUsageRecord | undefined {
  if (!raw || typeof raw !== 'object') return undefined;
  const usage = raw as Record<string, unknown>;
  const number = (key: string): number => {
    const value = usage[key];
    return typeof value === 'number' ? value : 0;
  };
  const lines = (key: string): TokenBreakdownItem[] =>
    Array.isArray(usage[key]) ? (usage[key] as unknown[]).map(normaliseTokenBreakdown) : [];
  return {
    total: number('total_tokens'),
    input: number('input_tokens'),
    output: number('output_tokens'),
    duration_seconds: number('duration_seconds'),
    workers_count: number('workers_count'),
    models_count: number('models_count'),
    tasks_measured: number('tasks_measured'),
    tasks_total: number('tasks_total'),
    is_floor: usage['is_floor'] === true,
    unmeasured_reason:
      typeof usage['unmeasured_reason'] === 'string' ? usage['unmeasured_reason'] : undefined,
    by_phase: lines('by_phase'),
    by_role: lines('by_role'),
    by_model: lines('by_model'),
    waste_records: Array.isArray(usage['waste_records'])
      ? (usage['waste_records'] as TokenWasteRecord[])
      : [],
    total_waste_tokens: number('total_waste_tokens'),
    waste_share_percent: number('waste_share_percent'),
  };
}

/**
 * Reads a report as the runtime sends it, with its origin under the names the views read.
 *
 * @param raw the report as the runtime sent it
 * @returns the report with its origin under the short names
 */
export function normaliseReportItem(raw: ReportItem): ReportItem {
  return {
    ...raw,
    from: normaliseReportFrom(raw.from),
    subject_deleted: raw.subject_deleted === true,
  };
}

export interface ReportsPage {
  items: ReportItem[];
  unread_count: number;
  oldest_unread_time?: string;
  has_older: boolean;
  older_count: number;
}

export interface DeliverableSummary {
  name: string;
  state: string;
  title?: string;
}

export interface ReplanningRecord {
  trigger: string;
  time: string;
  change: string;
}

export interface DecisionRecord {
  id: string;
  question?: string;
  text?: string;
  answer?: string;
  by: string;
  channel?: string;
  device?: string;
}

export interface TokenComponentRecord {
  input: number;
  cache_read: number;
  cache_write: number;
  output: number;
  reasoning: number;
}

export interface TokenBreakdownItem {
  name: string;
  total: number;
  input: number;
  output: number;
  unmeasured: number;
  floor: boolean;
  harness_model?: string;
  effort?: string;
  components?: TokenComponentRecord;
}

export interface TokenWasteRecord {
  waste_class: string;
  tokens: number;
  share_percent: number;
  tasks_count: number;
  cause_summary?: string;
}

export interface TokenUsageRecord {
  total: number;
  input: number;
  output: number;
  duration_seconds: number;
  workers_count: number;
  models_count: number;
  tasks_measured: number;
  tasks_total: number;
  is_floor: boolean;
  unmeasured_reason?: string;
  by_phase: TokenBreakdownItem[];
  by_role: TokenBreakdownItem[];
  by_model: TokenBreakdownItem[];
  waste_records: TokenWasteRecord[];
  total_waste_tokens: number;
  waste_share_percent: number;
}

export interface PlanCompletionReport {
  plan_id: string;
  title: string;
  from: ReportFrom;
  outcome: string;
  terminal_reason?: string;
  pull_request_number?: number;
  pull_request_url?: string;
  reason?: string;
  started_at: string;
  ended_at: string;
  duration_seconds: number;
  paused_seconds: number;
  paused_by?: string;
  deliverables: DeliverableSummary[];
  replanning_records: ReplanningRecord[];
  decision_records: DecisionRecord[];
  own_calls?: OwnCallRecord[];
  /** The size of the plan's change at its last capture; a plan with none carries no field. */
  change?: ChangeSizeRecord | null;
  change_map?: ChangeMapRecord;
  token_usage?: TokenUsageRecord;
  ended?: string;
  ran?: string;
}

export interface OwnCallRecord {
  kind: string;
  description: string;
  limit?: string;
  ends_when?: string;
  judgment: string;
  conflict_target?: string;
}

export interface ChangeMapRecord {
  diagram: string;
  state: string;
  cause?: string;
}

/** The size of a plan's change at its last capture (`plan.change.size`). */
export interface ChangeSizeRecord {
  files: number;
  insertions: number;
  deletions: number;
  unplanned?: number;
}

export interface QuorumVote {
  role: string;
  model: string;
  confidence_percent: number;
}

export interface QuorumSupport {
  votes_count: number;
  total_votes: number;
  models_count: number;
  band: string;
  dissent_summary?: string;
  votes?: QuorumVote[];
}

export interface DecisionOption {
  key: string;
  label: string;
  tradeoff_description?: string;
  consequences?: string;
  preview_diff?: string;
  quorum_support?: QuorumSupport;
}

export interface DecisionPart {
  part_id: string;
  question: string;
  answer_type: string;
  options: DecisionOption[];
  recommendation?: string;
  recommendation_rationale?: string;
  recommending_role?: string;
  dependency?: string;
  allow_own_words?: boolean;
  allow_note?: boolean;
}

export interface DecisionEnvelope {
  id: string;
  revision: number;
  title: string;
  header?: string;
  subject: string;
  scope: string;
  /** Its full address, `<scope id>/<question id>`: the id alone is unique within the scope only. */
  address?: string;
  /** The project the decision belongs to, where the runtime names one. */
  project?: string;
  /** The plan the decision belongs to, where the runtime names one. */
  plan?: string;
  asking_phase?: string;
  asking_role?: string;
  /** What it blocks; the wire may omit it, and the view words an absent value as the unknown word. */
  blocks?: string | null;
  reversibility: string;
  description?: string;
  evidence?: Record<string, unknown>;
  parts: DecisionPart[];
  delivered_at?: string;
  /** What changed in a later revision, where the runtime reports it. */
  change?: string;
  is_waiver?: boolean;
  waiver_gate?: string;
  waiver_result?: string;
  waiver_reason?: string;
  /** The identity mark of the project it belongs to, or absent. */
  project_mark?: IdentityMarkRecord | null;
}

/** The decision an act is about: where it stands, and the revision the operator was shown. */
export type ShownDecision = AddressedDecision & Pick<DecisionEnvelope, 'revision'>;

export interface DecisionAnswerPayload {
  part_answers?: Record<string, string[] | string>;
  option?: string;
  words?: string;
  note?: string;
  action?: string;
  reason?: string;
  channel?: string;
  device?: string;
  /**
   * The client's own identifier of this answer. No event echoes it: a client knows its own answer
   * from the response to its request.
   */
  request_id?: string;
}

export interface DecisionInterpretation {
  interpretation_type: string;
  mapped_option_key?: string;
  condition?: string;
  read_back_text?: string;
  clarification_question?: string;
}

export interface RuntimeMetrics {
  version: string;
  build_date?: string;
  git_commit?: string;
  /** When the runtime started: an instant, or the text the runtime wrote for it. */
  started_at?: string;
  uptime_seconds?: number;
  memory_used_bytes?: number;
  memory_max_bytes?: number;
  memory_resident_bytes?: number;
  cpu_percent?: number | null;
  cpu_measured?: boolean;
  machine_store_bytes?: number;
  disk_free_bytes?: number;
  /** The disks the runtime works on, that of the machine store among them; empty where it names none. */
  disks?: DiskState[];
  disk_measured_at?: string;
  socket_listener?: boolean;
  loopback_address?: string | null;
  lan_address?: string | null;
  lan_devices_count?: number;
  relays_behind_count?: number;
  relays_behind_version?: string | null;
  upgrade_available_version?: string | null;
  upgrade_available_date?: string | null;
  upgrade_checked_at?: string | null;
  upgrade_release_notes_url?: string | null;
  upgrade_possible?: boolean;
  upgrade_disabled_reason?: string | null;
  /** The worktrees holding uncommitted changes, where the runtime reports them. */
  dirty_worktrees?: number | null;
  /** A one-line summary of the newer release's notes, where the runtime reports one. */
  upgrade_release_notes_summary?: string | null;
}

export interface WorkMetrics {
  plans_by_state?: Record<string, number>;
  epics_by_state?: Record<string, number>;
  tasks_running?: number;
  tasks_queued?: number;
  active_projects_count?: number;
  recovering_projects?: string[];
}

export interface WorkerMetric {
  role: string;
  harness: string;
  model: string;
  state: string;
  current_plan_title?: string | null;
  /**
   * The usage limit the worker's harness waits on, with the instant it resets; absent while it
   * waits on none. The text is the harness's own and is not shown.
   */
  usage_limit?: { harness: string; resets_at: string; text?: string } | null;
}

export interface ModelMetric {
  id: string;
  role?: string;
  calls_count: number;
  tokens_total: number;
  tokens_in: number;
  tokens_out: number;
  errors_count: number;
  retries_count: number;
  tokens_unmeasured?: boolean;
  unmeasured_calls?: number;
}

export interface CleanupSummary {
  plans_count: number;
  epics_count: number;
  logs_count: number;
  read_reports_count?: number;
  unenrolled_projects_count?: number;
  freed_bytes: number;
  kept_for_good_count: number;
  last_sweep_at?: string;
  next_check_at?: string;
}

/** One lock of the job runtime with what holds it. */
export interface SystemLock {
  /** What holds it: `plan`, `epic` or `workspace`; a later runtime may send more. */
  kind: string;
  /** The holder's name: the plan's or epic's title, or the project of a workspace. */
  title: string;
  /** The project of a plan or an epic. */
  project?: string;
  /** Since when it is held: an instant, or the text the runtime wrote for it. */
  since?: string;
}

/** The windows the system view offers. */
export type SystemWindow = 'hour' | 'today' | '7d';

export interface SystemSnapshot {
  runtime: RuntimeMetrics;
  work: WorkMetrics;
  workers: WorkerMetric[];
  jobs: {
    build?: { slots_used: number; slots_total: number; queued?: number };
    test?: { slots_used: number; slots_total: number; queued?: number };
    locks_held?: number;
    /** The locks with what holds each, where the runtime names the holders. */
    locks?: SystemLock[];
  };
  models: ModelMetric[];
  cleanup: CleanupSummary;
  window: SystemWindow;
  project?: string | null;
}

export interface CleanupItemEntry {
  id: string;
  /** The item kind: `plan`, `epic`, `logs`, `report` or `unenrolled`; a later runtime may send more. */
  kind: string;
  title: string;
  ended_at?: string;
  freed_bytes: number;
  detail?: string;
  /** How a plan or an epic ended, as the runtime names it. */
  outcome?: string;
  /** Until when the plan of a row of logs is kept, or before when read reports were read. */
  kept_until?: string;
  /** The logs that go with the item: a plan's own, or those of a row of logs. */
  logs_count?: number;
  /** The read reports a row of reports stands for. */
  read_reports_count?: number;
}

export interface CleanupProjectItem {
  project_id: string;
  display_name: string;
  items: CleanupItemEntry[];
  /** The project's identity mark, or absent when the runtime keeps none (`IdentityMark`). */
  mark?: IdentityMarkRecord | null;
}

export interface CleanupKeptItem {
  item_id: string;
  kind: string;
  title: string;
  /** Why the item is kept: `ignore` or `exclude`; a later runtime may send more. */
  why: string;
  kept_at: string;
  who: string;
  /** The project the item belongs to; only the mock serves it, and an item of the machine has none. */
  project_id?: string;
}

/** The kept list as the runtime sends it: a bare array or an `items` wrapper. */
type CleanupKeptResponse =
  CleanupKeptItem[] | { items?: CleanupKeptItem[] } | Record<string, unknown>[];

export interface CleanupResidue {
  step: string;
  /** What the step removed when it last ran. */
  count: number;
  /** The space that freed; zero where the step frees none. */
  bytes: number;
  /** When the step last ran; absent for a step that has not run since the start. */
  last_sweep?: string;
}

export interface CleanupDurations {
  plans_days: number;
  epics_days: number;
  logs_days: number;
  reports_days: number;
  unenrolled_days: number;
  remind_days: number;
}

export interface CleanupJob {
  job_id: string;
  /** `open`, `postponed`, `deleting` or `done`; only an open job offers its acts. */
  state?: string;
  due_since?: string;
  summary: CleanupSummary;
  projects: CleanupProjectItem[];
  kept: CleanupKeptItem[];
  residue: CleanupResidue[];
  /** The durations in force, or `null` where the runtime sent none with this answer. */
  durations: CleanupDurations | null;
  /** When the runtime checks next; it stands in the answer that carries no job. */
  next_check_at?: string;
  /** The commands the runtime offers, by name; a closed job offers none. */
  links?: Record<string, string>;
}

/** What one cleanup delete removed and what it left, as the runtime answers it. */
export interface CleanupDeleteResult {
  status?: string;
  decision?: string;
  who?: string;
  freed_bytes?: number;
  failed?: Array<{ id?: string; kind?: string; title?: string; reason?: string }>;
  failed_count?: number;
}

export interface MachineSettingsUpdateResult {
  applied: boolean;
  conflict: boolean;
  revision: number;
  current_value?: string;
}

export interface OnboardingLink {
  href: string;
  method?: string;
  next?: string;
}

export interface OnboardingState {
  scope?: string;
  state?: string;
  summary?: string;
  /**
   * The number of the last step that is done, counted as the design numbers the steps: 1 to 8,
   * the ecosystems being step 2 (`onboarding.adoc`, Step bar).
   */
  completed_steps?: number;
  auto?: boolean;
  links?: Record<string, OnboardingLink>;
  operator?: OperatorEnvelope;
  /**
   * The recorded summary of each done step, keyed by the design's step number (1 to 8); a step
   * nothing was recorded for has no member.
   */
  step_summaries?: Record<string, string>;
  /** The enrolled harnesses, with the name the model screens group by. */
  harnesses?: Array<Record<string, unknown>>;
  [key: string]: unknown;
}

/** A local speech model as the machine's answer names it. */
export interface LocalSpeechModel {
  name?: string;
  model_path?: string;
  english_only?: boolean;
}

/**
 * One method of the speech role (PM-WF-24): whether the operator allowed it, whether it is
 * available now, and the reason where it is not (`consent_missing`, `model_not_found`,
 * `model_check_failed`, `local_transcription_unavailable`, `credential_missing`).
 */
export interface SpeechMethodState {
  method: string;
  allowed: boolean;
  available: boolean;
  reason?: string;
  model?: LocalSpeechModel;
  provider_id?: string;
}

/** The speech role of the machine's answer (`GET /api/v1/machine`, member `speech`). */
export interface SpeechRole {
  methods: SpeechMethodState[];
}

/** One harness of the harnesses aspect's value. */
export interface MachineAspectHarness {
  name: string;
  version?: string;
  default?: boolean;
}

/** One provider of the providers aspect's value. */
export interface MachineAspectProvider {
  provider: string;
  name: string;
  /** The way the provider is reached, such as `gh` for the GitHub CLI. */
  variant?: string;
  available: boolean;
}

/**
 * The figures and names an aspect's value is written from, so that the page writes the words in
 * its own language instead of printing the runtime's English sentence.
 */
export interface MachineAspectValues {
  harnesses?: MachineAspectHarness[];
  model_count?: number;
  harness_count?: number;
  role_count?: number;
  /** The credential store by the name the runtime reports for it. */
  store_name?: string;
  providers?: MachineAspectProvider[];
}

export interface MachineSettingsAspectSummary {
  aspect: string;
  /** The design's number of the aspect's step, 1 to 8 (`onboarding.adoc`, Step bar). */
  step: number;
  summary: string;
  current?: string;
  values?: MachineAspectValues;
  /**
   * The acts beyond _Change_ the runtime offers on this aspect, by the name of their link
   * (`reconfigure:<act>`): `steward` on the roles where a model can be asked about them.
   */
  acts?: string[];
}

export interface ConsentRecord {
  /**
   * The id the runtime names this one record by, which its withdrawal is addressed to. A kind is
   * remembered once per project, so the kind is no address; a record without an id cannot be
   * withdrawn from this client.
   */
  consent_id?: string;
  kind: string;
  status: string;
  remember: boolean;
  granted_at?: string;
  channel?: string;
  project?: string;
  script_count?: number;
}

export interface MachineCredentialStatus {
  key: string;
  provider: string;
  kind: string;
  expires_in_days?: number;
  expired: boolean;
  held_plan?: string;
  /** The kinds the provider accepts for this entry, which _Replace_ chooses from. */
  accepted_kinds?: string[];
}

export interface PlanDefaults {
  landing: string;
  method: string;
  asking: string;
  posture?: string;
}

export interface MachineSettingsRecord {
  revision: number;
  aspects: MachineSettingsAspectSummary[];
  language_interface: string;
  language_model: string;
  documents_mode: string;
  cleanup_durations: Record<string, number>;
  plan_defaults: PlanDefaults;
  consents: ConsentRecord[];
  credentials: MachineCredentialStatus[];
}

export type BlockKind =
  | 'keyword'
  | 'primitive'
  | 'guard'
  | 'link_relation'
  | 'condition'
  | 'sub_workflow'
  | 'role'
  | 'parameter';

export interface BuildingBlock {
  kind: BlockKind;
  name: string;
  summary: string;
  template: string;
  parameters: string[];
  constraints: string[];
  outcomes: string[];
  used_in: string[];
  compiled_only: boolean;
}

export interface WorkflowUnitLevel {
  level: string;
  text: string;
  revision: number;
  digest: string;
}

export interface WorkflowFrontmatter {
  display_name: string;
  description: string;
  type: string;
  icon: string;
  entries: string[];
  exits: string[];
  author: string;
  release: string;
  signed: boolean;
}

export interface WorkflowUnit {
  name: string;
  group: string;
  level_in_force: string;
  frontmatter?: WorkflowFrontmatter | null;
  levels: WorkflowUnitLevel[];
}

export interface WorkflowCatalogue {
  scope: string;
  runtime_version: string;
  digest: string;
  blocks: BuildingBlock[];
}

export interface WorkflowFinding {
  stage: string;
  rule: string;
  line: number;
  column: number;
  severity: string;
  message: string;
  project?: string | null;
}

export interface WorkflowStage {
  name: string;
  status: string;
}

export interface WorkflowStructureState {
  id: string;
  kind: string;
  outcomes: string[];
  calls: string[];
}

export interface WorkflowStructure {
  display_name: string;
  entries: string[];
  exits: string[];
  states: WorkflowStructureState[];
}

export interface WorkflowValidationResult {
  valid: boolean;
  stages: WorkflowStage[];
  findings: WorkflowFinding[];
  structure?: WorkflowStructure | null;
  composed?: ProcessTree | null;
}

export interface UnitPlacingResult {
  unit: string;
  target: string;
  status: string;
  steps: string[];
  catalogue_digest?: string;
  author?: string;
  release?: string;
  digest?: string;
  reason?: string;
}

export interface ValidateWorkflowPayload {
  text: string;
  unit_name?: string | null;
  unit_kind?: string | null;
  project?: string | null;
  digest?: string | null;
}

export interface PlaceWorkflowPayload {
  text: string;
  unit_name?: string | null;
  unit_kind?: string | null;
  author?: string | null;
  release?: string | null;
  digest?: string | null;
}

const STORAGE_KEY_SECRET = 'pm_device_secret';
const STORAGE_KEY_DEVICE_ID = 'pm_device_id';
const STORAGE_KEY_LABEL = 'pm_device_label';

export type StartKind = 'plan' | 'epic';

export type SourceState =
  | 'checking'
  | 'fetching'
  | 'screening'
  | 'stored'
  | 'copied'
  | 'moved'
  | 'flagged'
  | 'unscreened'
  | 'failed';

export type SourceTrust = 'trusted' | 'third_party' | 'untrusted';

export type ScreeningOutcome = 'clean' | 'flagged' | 'unscreened';

export type UnscreenedDisposition = 'try_again' | 'remove' | 'accept_untrusted';

export interface StartSourceFailure {
  cause: string;
  detail?: string | null;
  /** Epoch seconds, present exactly for a rate limit. */
  resets_at?: number | null;
}

export interface ScreeningSpan {
  start: number;
  end: number;
  text: string;
  reason: string;
}

export interface StartSource {
  source_id: string;
  kind: string;
  reference: string;
  title?: string | null;
  state: SourceState;
  trust: SourceTrust;
  verdict?: ScreeningOutcome | null;
  failure?: StartSourceFailure | null;
  spans?: ScreeningSpan[];
  disposition?: UnscreenedDisposition | null;
  disposition_reason?: string | null;
  changed_files?: ChangedFile[];
  digest?: string | null;
}

export interface SourceKindOffer {
  kind: string;
  available: boolean;
  reason_key?: string | null;
  reason_args?: Record<string, string | number>;
}

export interface AdoptableEpic {
  epic_id: string;
  title: string;
}

export type AdoptionFailureReason = 'ledger_unreadable' | 'ledger_invalid' | 'ledger_terminal';

export interface AdoptionFailure {
  epic_id: string;
  reason: AdoptionFailureReason;
  file?: string | null;
  detail?: string | null;
}

export interface StartEntryResource {
  entry_id: string;
  kind: StartKind;
  project_id: string;
  /** One of the `start.*` states, e.g. `start.sources` or `start.ready`. */
  state: string;
  title?: string | null;
  plan_id?: string | null;
  sources: StartSource[];
  kind_offers: SourceKindOffer[];
  can_continue: boolean;
  chat_available: boolean;
  chat_disabled_reason?: string | null;
  recipe?: RecipeRef | null;
  adoptable_epics?: AdoptableEpic[];
  adoption_failure?: AdoptionFailure | null;
}

export interface StartReadyResource {
  title?: string | null;
  plan_id: string;
  id_editable: boolean;
  id_from_title: boolean;
  recipe?: RecipeRef | null;
  parameters: RecipeParameter[];
  landing?: string | null;
  landing_asked: boolean;
  epic_auto_start?: boolean | null;
  epic_auto_start_origin?: string | null;
  parallelization_scope?: number | null;
  overlap_max_files?: number | null;
}

export interface StartRefusal {
  reason: 'machine_not_onboarded' | 'project_not_ready';
  project_id?: string | null;
  need?: string | null;
  action_key: string;
  action_href: string;
}

/** Why a creation was refused: the closed reason, and the cause as a message key with arguments. */
export interface StartCommitRefusal {
  reason: string;
  detail: { key: string; args?: Record<string, string | number> };
}

/** The `start` member of the entry's representation: every screen of the start. */
export interface StartState {
  entry?: StartEntryResource;
  ready?: StartReadyResource;
  refusal?: StartRefusal;
  adoption_failure?: AdoptionFailure;
  recipes?: RecipeRef[];
  /** On `start.ready` after a refused creation. */
  commit_refused?: StartCommitRefusal;
}

export interface StartStateResource {
  scope?: unknown;
  state?: unknown;
  links?: unknown;
  start: StartState;
  /**
   * A project onboarding's entry serves these beside the state instead of a `start`: the run's id
   * and name, the step it waits at, whether the pilot is offered, and the machine's build
   * environment (`GET /api/v1/entries/{id}`).
   */
  id?: string;
  name?: string;
  step?: number;
  total_steps?: number;
  pilot?: boolean;
  build_environment?: ProjectBuildEnvironment | null;
}

export interface EntryOpenRequest {
  kind: StartKind;
  objective?: string;
  title?: string;
  recipe_key?: string;
  from_epic?: string;
}

export interface ConfinedFile {
  name: string;
  path: string;
  directory: boolean;
  size: number;
  readable: boolean;
  refusal?: StartSourceFailure | null;
}

export interface ConfinedFileList {
  project_id: string;
  root: 'checkout' | 'home';
  path: string;
  parent?: string | null;
  entries: ConfinedFile[];
  truncated: boolean;
}

export interface RecipeParameter {
  name: string;
  value?: string;
  options: string[];
  proposed: boolean;
  available: boolean;
  reason?: string;
}

export interface RecipeRef {
  key: string;
  name: string;
  description: string;
  origin: string;
  takes_request: boolean;
  parameters: RecipeParameter[];
}

export interface StagedPlanRecord {
  plan_id: string;
  title: string;
  objective?: string | null;
  expected_surface: string[];
  dependencies: string[];
  status: string;
  /** The chat that changed the staged plan: the wire's `origin` (`{kind, chat_id, turn_id}`). */
  origin?: { chat_id: string; turn_id: string } | null;
}

export interface WorkstreamRecord {
  id: string;
  name: string;
  description?: string | null;
  order: number;
  staged_plans: StagedPlanRecord[];
}

export interface DecompositionCheckFinding {
  severity: 'info' | 'warning' | 'error';
  rule: string;
  affected_plans: string[];
  message: string;
}

export interface EpicDecomposition {
  epic_id: string;
  status: string;
  revision: number;
  workstreams: WorkstreamRecord[];
  findings: DecompositionCheckFinding[];
}

export interface DecompositionInstructRequest {
  plan_id?: string | null;
  instruction: string;
  action: 'edit' | 'add' | 'rewrite';
}

export interface DecompositionCommitResult {
  status: string;
  ledger_revision: number;
  launchable_plan_count: number;
}

export interface UnclaimedLessonSummary {
  lesson_id: string;
  title: string;
  summary: string;
  recorded_at: string;
  citing_plan_id?: string;
  symbols_cited: string[];
}

export interface LessonPremiseEvidence {
  kind: string;
  name: string;
  expected_path?: string;
  last_verified_commit?: string;
}

export interface LessonPremiseCheckResult {
  lesson_id: string;
  status: string;
  evidence: LessonPremiseEvidence[];
  cause?: string;
}

export interface ChangedFile {
  path: string;
  additions: number;
  deletions: number;
  untrusted: boolean;
  operator_authored: boolean;
}

export interface RateLimitStatus {
  limit: number;
  remaining: number;
  reset_at?: string;
  limited: boolean;
}

export interface PullRequestObservation {
  url: string;
  number: number;
  title: string;
  author: string;
  branch: string;
  state: string;
  writable: boolean;
  changed_files: ChangedFile[];
  screening: ScreeningOutcome;
  rate_limit: RateLimitStatus;
}

export interface PrAdoptRequest {
  project_id: string;
  pr_url: string;
  screening_bypass_reason?: string;
}

export interface PrAdoptResult {
  plan_id: string;
  lane: string;
  branch: string;
  status: string;
}

export interface LocalChangesPreview {
  status: string;
  preview_id?: string;
  branch?: string;
  changed_files: ChangedFile[];
  landing?: string;
  landing_commits: boolean;
  eligible: boolean;
  reason?: string;
}

export interface LocalChangesCaptureResult {
  plan_id: string;
  lane: string;
  snapshot_commit: string;
  status: string;
}

/**
 * Normalises the runtime metrics from the runtime's wire names.
 *
 * The snapshot names the release fields `newer_version` and `upgrade_supported`, and the memory
 * fields `heap_*`, and only so; the view reads the upgrade names it offers and the memory names it
 * shows, which no runtime writes.
 *
 * @param raw the runtime metrics as the runtime sent them
 * @returns the metrics under the names the view reads
 */
function normaliseRuntimeMetrics(raw: unknown): RuntimeMetrics {
  const runtime = (raw ?? {}) as Record<string, unknown>;
  const str = (key: string): string | undefined => {
    const value = runtime[key];
    return typeof value === 'string' ? value : undefined;
  };
  const num = (key: string): number | undefined => {
    const value = runtime[key];
    return typeof value === 'number' ? value : undefined;
  };
  const returned = (key: string): string | null => {
    const value = str(key);
    return value && value !== 'off' ? value : null;
  };
  const cpu = num('cpu_percent');
  return {
    version: str('version') ?? '',
    build_date: str('build'),
    git_commit: str('git_commit'),
    started_at: str('started_at'),
    uptime_seconds: num('uptime_seconds'),
    memory_used_bytes: num('heap_used_bytes'),
    memory_max_bytes: num('heap_max_bytes'),
    memory_resident_bytes: num('resident_memory_bytes'),
    cpu_percent: cpu ?? null,
    cpu_measured: runtime['cpu_measured'] === true || cpu !== undefined,
    machine_store_bytes: num('machine_store_bytes'),
    disk_free_bytes: num('disk_free_bytes'),
    disks: (Array.isArray(runtime['disks']) ? runtime['disks'] : [])
      .map(normaliseDisk)
      .filter((disk) => disk !== null),
    disk_measured_at: str('measured_at'),
    socket_listener: runtime['socket_listener'] === true,
    loopback_address: returned('loopback_listener'),
    lan_address: returned('network_listener'),
    lan_devices_count: num('paired_devices_count'),
    relays_behind_count: num('relays_behind_count'),
    relays_behind_version: str('relays_behind_version'),
    upgrade_available_version: str('newer_version'),
    upgrade_available_date: str('newer_version_date'),
    upgrade_checked_at: str('newer_version_checked_at'),
    upgrade_release_notes_url: str('release_notes_link'),
    upgrade_possible: runtime['upgrade_supported'] === true,
    upgrade_disabled_reason: str('upgrade_unsupported_reason'),
    dirty_worktrees: num('dirty_worktrees'),
    upgrade_release_notes_summary: str('upgrade_release_notes_summary'),
  };
}

/**
 * @param model a model metric as the runtime sent it
 * @returns its id, from the short name or the harness-and-model pair
 */
function modelIdOf(model: Record<string, unknown>): string {
  if (typeof model['id'] === 'string') return model['id'];
  return typeof model['harness_and_model'] === 'string' ? model['harness_and_model'] : '';
}

/**
 * Normalises a model's figures from the runtime's wire names.
 *
 * @param raw the model metric as the runtime sent it
 * @returns the metric under the names the table reads
 */
function normaliseModelMetric(raw: unknown): ModelMetric {
  const model = (raw ?? {}) as Record<string, unknown>;
  const num = (key: string): number =>
    typeof model[key] === 'number' ? (model[key] as number) : 0;
  return {
    id: modelIdOf(model),
    role: typeof model['role'] === 'string' ? model['role'] : undefined,
    calls_count: num('calls_count'),
    tokens_total: num('tokens_total'),
    tokens_in: num('tokens_in'),
    tokens_out: num('tokens_out'),
    errors_count: num('errors_count'),
    retries_count: num('retries_count'),
    unmeasured_calls: num('unmeasured_calls'),
    tokens_unmeasured: model['tokens_unmeasured'] === true || model['is_floor'] === true,
  };
}

/**
 * Normalises the cleanup summary from the runtime's wire names.
 *
 * @param raw the summary as the runtime sent it
 * @returns the summary under the names the views read
 */
function normaliseCleanupSummary(raw: unknown): CleanupSummary {
  const cleanup = (raw ?? {}) as Record<string, unknown>;
  const num = (key: string, fallbackKey?: string): number => {
    const value = cleanup[key] ?? (fallbackKey ? cleanup[fallbackKey] : undefined);
    return typeof value === 'number' ? value : 0;
  };
  const str = (key: string, fallbackKey?: string): string | undefined => {
    const value = cleanup[key] ?? (fallbackKey ? cleanup[fallbackKey] : undefined);
    return typeof value === 'string' ? value : undefined;
  };
  return {
    plans_count: num('plans_count'),
    epics_count: num('epics_count'),
    logs_count: num('logs_count'),
    read_reports_count: num('read_reports_count', 'reports_count'),
    unenrolled_projects_count: num('unenrolled_projects_count', 'projects_count'),
    freed_bytes: num('freed_bytes'),
    kept_for_good_count: num('kept_for_good_count'),
    last_sweep_at: str('last_sweep_at'),
    next_check_at: str('next_check_at'),
  };
}

/**
 * Normalises the system snapshot from the runtime's wire names.
 *
 * @param raw the snapshot as the runtime sent it
 * @returns the snapshot under the names the system view reads
 */
function normaliseSystemSnapshot(raw: SystemSnapshot): SystemSnapshot {
  const snapshot = (raw ?? {}) as unknown as Record<string, unknown>;
  return {
    runtime: normaliseRuntimeMetrics(snapshot['runtime']),
    work: (snapshot['work'] ?? {}) as WorkMetrics,
    workers: (Array.isArray(snapshot['workers']) ? snapshot['workers'] : []) as WorkerMetric[],
    jobs: (snapshot['jobs'] ?? {}) as SystemSnapshot['jobs'],
    models: (Array.isArray(snapshot['models']) ? snapshot['models'] : []).map(normaliseModelMetric),
    cleanup: normaliseCleanupSummary(snapshot['cleanup']),
    window: (snapshot['window'] ?? 'hour') as SystemWindow,
    project: typeof snapshot['project'] === 'string' ? snapshot['project'] : null,
  };
}

/**
 * Normalises a cleanup item from the runtime's wire names.
 *
 * @param raw the item as the runtime sent it
 * @returns the item under the names the cleanup view reads
 */
function normaliseCleanupItem(raw: unknown): CleanupItemEntry {
  const item = (raw ?? {}) as Record<string, unknown>;
  const text = (key: string): string | undefined =>
    typeof item[key] === 'string' ? (item[key] as string) : undefined;
  const number = (key: string, fallbackKey?: string): number => {
    const value = item[key] ?? (fallbackKey ? item[fallbackKey] : undefined);
    return typeof value === 'number' ? value : 0;
  };
  return {
    id: text('id') ?? '',
    kind: text('kind') ?? '',
    title: text('title') ?? text('id') ?? '',
    ended_at: text('ended_at'),
    freed_bytes: number('freed_bytes', 'size_bytes'),
    detail: text('detail') ?? text('outcome') ?? text('kept_until') ?? undefined,
    outcome: text('outcome'),
    kept_until: text('kept_until'),
    logs_count: number('logs_count'),
    read_reports_count: number('read_reports_count'),
  };
}

/**
 * @param value a value as the runtime sent it
 * @returns the value where it is text, else an empty string
 */
function textOf(value: unknown): string {
  return typeof value === 'string' ? value : '';
}

/**
 * Normalises a kept cleanup item from the runtime's wire names.
 *
 * @param raw the item as the runtime sent it
 * @returns the item under the names the cleanup view reads
 */
function normaliseKeptItem(raw: unknown): CleanupKeptItem {
  const item = (raw ?? {}) as Record<string, unknown>;
  return {
    item_id: textOf(item['item_id']) || textOf(item['id']),
    kind: textOf(item['kind']),
    title: textOf(item['title']),
    why: typeof item['why'] === 'string' ? item['why'] : textOf(item['how']),
    kept_at: textOf(item['kept_at']),
    who: textOf(item['who']),
    project_id: textOf(item['project_id']) || undefined,
  };
}

/**
 * Normalises a cleanup project from the runtime's wire names.
 *
 * @param raw the project as the runtime sent it
 * @returns the project under the names the cleanup view reads
 */
function normaliseCleanupProject(raw: unknown): CleanupProjectItem {
  const project = (raw ?? {}) as Record<string, unknown>;
  const id = textOf(project['project_id']);
  return {
    project_id: id,
    display_name: textOf(project['display_name']) || id,
    items: (Array.isArray(project['items']) ? project['items'] : []).map(normaliseCleanupItem),
    mark: identityMarkRecordOf(project['mark']),
  };
}

/**
 * @param raw one sweep step as the runtime sent it
 * @returns the step under the names the cleanup view reads
 */
function normaliseCleanupResidue(raw: unknown): CleanupResidue {
  const residue = (raw ?? {}) as Record<string, unknown>;
  const number = (key: string): number =>
    typeof residue[key] === 'number' ? (residue[key] as number) : 0;
  return {
    step: textOf(residue['step']),
    count: number('count'),
    bytes: number('bytes'),
    last_sweep: textOf(residue['last_sweep']) || undefined,
  };
}

/**
 * @param raw the durations as the runtime sent them
 * @returns the durations in force, or `null` where the answer carries none
 */
function normaliseCleanupDurations(raw: unknown): CleanupDurations | null {
  if (raw === null || typeof raw !== 'object') return null;
  const durations = raw as Record<string, unknown>;
  const days = (key: string): number =>
    typeof durations[key] === 'number' ? (durations[key] as number) : 0;
  return {
    plans_days: days('plans_after_days'),
    epics_days: days('epics_after_days'),
    logs_days: days('logs_after_days'),
    reports_days: days('reports_after_days'),
    unenrolled_days: days('unenrolled_after_days'),
    remind_days: days('remind_after_days'),
  };
}

/**
 * Normalises a cleanup job from the runtime's wire names.
 *
 * @param raw the job as the runtime sent it
 * @returns the job under the names the cleanup view reads
 */
function normaliseCleanupJob(raw: CleanupJob): CleanupJob {
  const job = (raw ?? {}) as unknown as Record<string, unknown>;
  const projectItems = (job['projects'] ?? job['project_items'] ?? []) as unknown[];
  const kept = (job['kept'] ?? []) as unknown[];
  const links =
    job['links'] !== null && typeof job['links'] === 'object'
      ? Object.fromEntries(
          Object.entries(job['links'] as Record<string, unknown>).filter(
            (entry): entry is [string, string] => typeof entry[1] === 'string',
          ),
        )
      : undefined;
  return {
    job_id: typeof job['job_id'] === 'string' ? job['job_id'] : '',
    state: typeof job['state'] === 'string' ? job['state'] : 'open',
    due_since: typeof job['due_since'] === 'string' ? job['due_since'] : undefined,
    summary: normaliseCleanupSummary(job['summary']),
    projects: projectItems.map(normaliseCleanupProject),
    kept: kept.map(normaliseKeptItem),
    residue: (Array.isArray(job['residue']) ? job['residue'] : []).map(normaliseCleanupResidue),
    durations: normaliseCleanupDurations(job['durations']),
    next_check_at: typeof job['next_check_at'] === 'string' ? job['next_check_at'] : undefined,
    links,
  };
}

/**
 * @param message the runtime's error code or the HTTP status
 * @param status the response status
 * @returns an error carrying the status, so a caller can tell a refusal from an unavailable route
 */
function httpError(message: string, status: number): Error {
  const error = new Error(message) as Error & { status?: number };
  error.status = status;
  return error;
}

/**
 * @param refusal the body of a refused request
 * @param status the response status
 * @returns the failure of that refusal, with its status, its detail and its body
 */
function refusalError(refusal: { error?: string; message?: unknown }, status: number): Error {
  const failure = httpError(refusal.error || `HTTP ${status}`, status) as Error & {
    detail?: unknown;
    body?: unknown;
  };
  // The runtime's refusal carries its finding key in the body's `message`; the chat keeps it so a
  // refused accept can put the finding under the proposal (`chat.adoc#notices`).
  failure.detail = refusal.message;
  // A refusal can carry members of its own beside the code, as the pair in use does with its
  // holder and the free pairs: the body stays with the failure for the reader that knows them.
  failure.body = refusal;
  return failure;
}

/**
 * Whether the body of a `409` is the record of a change and no refusal: it says whether the change
 * met a conflict, or it is the pair in use of an identity mark, which the step's screen reads off
 * the answer.
 *
 * @param body the body of the answer
 * @returns `true` for a record the caller reads as its answer
 */
function isChangeRecord(body: unknown): boolean {
  if (typeof body !== 'object' || body === null) return false;
  return (
    typeof (body as { conflict?: unknown }).conflict === 'boolean' ||
    identityMarkRefusalIn(body) !== null
  );
}

/**
 * The path of a plan's changes, with the plan id as one encoded segment — the same encoding
 * `PlanChangesRoutes` of `pm-api` applies (`URLEncoder`, and `%20` for a space).
 *
 * @param planId the plan
 * @returns the list's path
 */
function planChangesPath(planId: string): string {
  return `/api/v1/plans/${encodeURIComponent(planId)}/changes`;
}

/**
 * One criterion of a plan's intent record, with the deliverables that satisfy it and, once the
 * self-review has run, its verdict and the reviewer's reason (`IntentCriterion` of `pm-api`).
 */
export interface IntentCriterionRecord {
  id: string;
  text: string;
  satisfies: number[];
  status?: CriterionStatusValue;
  status_reason?: string;
}

/** The closed list of a criterion's self-review verdicts. */
export type CriterionStatusValue = 'met' | 'not_met' | 'not_verified';

/** One non-goal of a plan's intent, with the record's own id (`NG-n`), never a position. */
export interface NonGoalRecord {
  id: string;
  text: string;
}

/** The closed list of who took a decision of a plan's intent. */
export type IntentDeciderValue = 'operator' | 'quorum' | 'role' | 'fact';

/** The architecture decision record a decision follows or contradicts. */
export interface IntentAdrReference {
  adr_id: string;
  relation: 'follows' | 'contradicts';
}

/** One decision of a plan's intent, with who took it and the evidence or the ADR it names. */
export interface IntentDecisionRecord {
  id: string;
  text: string;
  decider: IntentDeciderValue;
  options_weighed: string[];
  question_id?: string;
  evidence?: string;
  adr?: IntentAdrReference;
}

/** One deferred item of a plan's intent, with the reason the plan defers it. */
export interface DeferredItemRecord {
  id: string;
  text: string;
  reason: string;
}

/** The closed list of a builder check's resolutions. */
export type BuilderCheckResolution = 'pending' | 'answered' | 'not_run';

/** The closed list of who can answer a builder question. */
export type BuilderQuestionSort = 'answered' | 'minor' | 'operator';

/** The closed list of a builder question's resolution states. */
export type BuilderQuestionState = 'open' | 'answered' | 'deferred';

/** One question of a plan's builder check. */
export interface BuilderQuestionRecord {
  id: string;
  text: string;
  sort: BuilderQuestionSort;
  recommended: boolean;
  state: BuilderQuestionState;
  answer?: string;
}

/** The builder check of a plan's intent; a `not_run` check carries the plan's reason. */
export interface BuilderCheckRecord {
  resolution: BuilderCheckResolution;
  questions: BuilderQuestionRecord[];
  reason?: string;
}

/** A plan's intent record as the runtime serves it (`PlanIntentResource` of `pm-api`). */
export interface PlanIntentRecord {
  plan_id: string;
  revision: number;
  goal: string;
  criteria: IntentCriterionRecord[];
  non_goals: NonGoalRecord[];
  decisions: IntentDecisionRecord[];
  open_questions: string[];
  deferred: DeferredItemRecord[];
  builder_check?: BuilderCheckRecord;
}

/** What a deliverable does to an affected file. */
export type FileIntentValue =
  'read' | 'write-new' | 'write-replace' | 'write-conditional' | 'delete';

/** One file a deliverable affects, with the intent it affects it with. */
export interface OutlineAffectedFileRecord {
  path: string;
  intent: FileIntentValue;
}

/** One deliverable of a plan's outline. */
export interface OutlineDeliverableRecord {
  number: number;
  title: string;
  intent_gloss: string;
  affected_files: OutlineAffectedFileRecord[];
  depends_on: number[];
  satisfies: string[];
  verification?: string;
}

/** A plan's outline record as the runtime serves it (`OutlineResource` of `pm-api`). */
export interface OutlineRecord {
  plan_id: string;
  revision: number;
  summary: string;
  deliverables: OutlineDeliverableRecord[];
}

/** The closed list of a done-when check's verdicts. */
export type DoneWhenVerdict = 'pending' | 'met' | 'not_met';

/** One done-when check of an epic's intent, with its verdict and the evidence. */
export interface EpicDoneWhenRecord {
  text: string;
  verdict: DoneWhenVerdict;
  evidence: string[];
}

/** One staged plan's own done-when criterion, shown with the epic's intent. */
export interface EpicPlanDoneWhenRecord {
  plan_id: string;
  title: string;
  done_when: string[];
}

/** An epic's intent record as the runtime serves it (`EpicIntentResource` of `pm-api`). */
export interface EpicIntentRecord {
  epic_id: string;
  destination: string;
  done_when: EpicDoneWhenRecord[];
  non_goals: string[];
  not_yet_specified: string[];
  plans: EpicPlanDoneWhenRecord[];
}

/**
 * The failure a record raises when it does not fit the contract it names: the client's own code
 * `invalid_response`, whose texts the catalogue files under `common.error.invalid_response`, with
 * the member the break was found in. A view shows those texts, never a half-read record.
 *
 * @param type the record's type name, as the contract calls it
 * @param field the member the record breaks
 * @returns the failure to throw
 */
function malformedRecord(type: string, field: string): ClientError {
  return new ClientError('invalid_response', `${type}.${field}`);
}

/**
 * @param raw the value the runtime sent
 * @param type the record's type name
 * @returns it as an object
 */
function recordObject(raw: unknown, type: string): Record<string, unknown> {
  if (raw !== null && typeof raw === 'object' && !Array.isArray(raw)) {
    return raw as Record<string, unknown>;
  }
  throw malformedRecord(type, '<record>');
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's text
 */
function recordText(record: Record<string, unknown>, field: string, type: string): string {
  const value = record[field];
  if (typeof value === 'string') {
    return value;
  }
  throw malformedRecord(type, field);
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's text, or `undefined` where the record does not carry it
 */
function optionalRecordText(
  record: Record<string, unknown>,
  field: string,
  type: string,
): string | undefined {
  const value = record[field];
  if (value === undefined || value === null) {
    return undefined;
  }
  if (typeof value === 'string') {
    return value;
  }
  throw malformedRecord(type, field);
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's number
 */
function recordNumber(record: Record<string, unknown>, field: string, type: string): number {
  const value = record[field];
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  throw malformedRecord(type, field);
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's flag
 */
function recordBoolean(record: Record<string, unknown>, field: string, type: string): boolean {
  const value = record[field];
  if (typeof value === 'boolean') {
    return value;
  }
  throw malformedRecord(type, field);
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's array
 */
function recordArray(record: Record<string, unknown>, field: string, type: string): unknown[] {
  const value = record[field];
  if (Array.isArray(value)) {
    return value;
  }
  throw malformedRecord(type, field);
}

/**
 * @param record the object
 * @param field the member the contract requires at least one of
 * @param type the record's type name
 * @returns the member's array
 */
function recordNonEmptyArray(
  record: Record<string, unknown>,
  field: string,
  type: string,
): unknown[] {
  const value = recordArray(record, field, type);
  if (value.length === 0) {
    throw malformedRecord(type, field);
  }
  return value;
}

/**
 * @param elements the elements of an array member
 * @param type the record's type name
 * @returns the elements as objects
 */
function eachObject(elements: unknown[], type: string): Record<string, unknown>[] {
  return elements.map((element) => recordObject(element, type));
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's strings
 */
function recordStrings(record: Record<string, unknown>, field: string, type: string): string[] {
  return recordArray(record, field, type).map((element) => {
    if (typeof element === 'string') {
      return element;
    }
    throw malformedRecord(type, field);
  });
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's integral numbers
 */
function recordNumbers(record: Record<string, unknown>, field: string, type: string): number[] {
  return recordArray(record, field, type).map((element) => {
    if (typeof element === 'number' && Number.isInteger(element)) {
      return element;
    }
    throw malformedRecord(type, field);
  });
}

/**
 * @param record the object
 * @param field the member
 * @param type the record's type name
 * @returns the member's objects
 */
function recordObjects(
  record: Record<string, unknown>,
  field: string,
  type: string,
): Record<string, unknown>[] {
  return eachObject(recordArray(record, field, type), type);
}

/**
 * @param record the object
 * @param field the member the contract requires at least one of
 * @param type the record's type name
 * @returns the member's objects
 */
function recordRequiredObjects(
  record: Record<string, unknown>,
  field: string,
  type: string,
): Record<string, unknown>[] {
  return eachObject(recordNonEmptyArray(record, field, type), type);
}

/**
 * @param record the object
 * @param field the member the contract requires at least one of
 * @param type the record's type name
 * @returns the member's strings
 */
function recordRequiredStrings(
  record: Record<string, unknown>,
  field: string,
  type: string,
): string[] {
  return recordNonEmptyArray(record, field, type).map((element) => {
    if (typeof element === 'string') {
      return element;
    }
    throw malformedRecord(type, field);
  });
}

/**
 * @param record the object
 * @param field the member
 * @param known the closed list of the member's values
 * @param type the record's type name
 * @returns the member's value of the closed list
 */
function recordEnum<T extends string>(
  record: Record<string, unknown>,
  field: string,
  known: readonly T[],
  type: string,
): T {
  const value = recordText(record, field, type);
  if ((known as readonly string[]).includes(value)) {
    return value as T;
  }
  throw malformedRecord(type, field);
}

/**
 * The wire vocabularies of the intent records, in the order their `pm-api` enums declare them.
 *
 * A record's closed values are the contract's, so these lists are the contract's too: the readers
 * accept nothing outside them, and `intentWireCatalogues.test.ts` holds each list to the enum it
 * mirrors, so an added enum constant fails the build rather than being refused at the wire.
 */
export const CRITERION_STATUSES: readonly CriterionStatusValue[] = [
  'met',
  'not_met',
  'not_verified',
];
export const INTENT_DECIDERS: readonly IntentDeciderValue[] = [
  'operator',
  'quorum',
  'role',
  'fact',
];
export const ADR_RELATIONS: readonly ('follows' | 'contradicts')[] = ['follows', 'contradicts'];
export const BUILDER_RESOLUTIONS: readonly BuilderCheckResolution[] = [
  'pending',
  'answered',
  'not_run',
];
export const BUILDER_SORTS: readonly BuilderQuestionSort[] = ['operator', 'minor', 'answered'];
export const BUILDER_STATES: readonly BuilderQuestionState[] = ['open', 'answered', 'deferred'];
export const FILE_INTENTS: readonly FileIntentValue[] = [
  'read',
  'write-new',
  'write-replace',
  'write-conditional',
  'delete',
];
export const DONE_WHEN_VERDICTS: readonly DoneWhenVerdict[] = ['pending', 'met', 'not_met'];

/**
 * @param raw the record the runtime sent
 * @returns the plan's intent, every member of the contract read
 */
function readPlanIntent(raw: unknown): PlanIntentRecord {
  const type = 'PlanIntentResource';
  const record = recordObject(raw, type);
  const builder = record['builder_check'];
  return {
    plan_id: recordText(record, 'plan_id', type),
    revision: recordNumber(record, 'revision', type),
    goal: recordText(record, 'goal', type),
    criteria: recordRequiredObjects(record, 'criteria', 'IntentCriterion').map((criterion) => ({
      id: recordText(criterion, 'id', 'IntentCriterion'),
      text: recordText(criterion, 'text', 'IntentCriterion'),
      satisfies: recordNumbers(criterion, 'satisfies', 'IntentCriterion'),
      status:
        criterion['status'] === undefined || criterion['status'] === null
          ? undefined
          : recordEnum(criterion, 'status', CRITERION_STATUSES, 'IntentCriterion'),
      status_reason: optionalRecordText(criterion, 'status_reason', 'IntentCriterion'),
    })),
    non_goals: recordObjects(record, 'non_goals', 'NonGoal').map((nonGoal) => ({
      id: recordText(nonGoal, 'id', 'NonGoal'),
      text: recordText(nonGoal, 'text', 'NonGoal'),
    })),
    decisions: recordObjects(record, 'decisions', 'Decision').map((decision) => ({
      id: recordText(decision, 'id', 'Decision'),
      text: recordText(decision, 'text', 'Decision'),
      decider: recordEnum(decision, 'decider', INTENT_DECIDERS, 'Decision'),
      options_weighed: recordStrings(decision, 'options_weighed', 'Decision'),
      question_id: optionalRecordText(decision, 'question_id', 'Decision'),
      evidence: optionalRecordText(decision, 'evidence', 'Decision'),
      adr:
        decision['adr'] === undefined || decision['adr'] === null
          ? undefined
          : {
              adr_id: recordText(
                recordObject(decision['adr'], 'AdrReference'),
                'adr_id',
                'AdrReference',
              ),
              relation: recordEnum(
                recordObject(decision['adr'], 'AdrReference'),
                'relation',
                ADR_RELATIONS,
                'AdrReference',
              ),
            },
    })),
    open_questions: recordStrings(record, 'open_questions', type),
    deferred: recordObjects(record, 'deferred', 'DeferredItem').map((item) => ({
      id: recordText(item, 'id', 'DeferredItem'),
      text: recordText(item, 'text', 'DeferredItem'),
      reason: recordText(item, 'reason', 'DeferredItem'),
    })),
    builder_check:
      builder === undefined || builder === null
        ? undefined
        : readBuilderCheck(builder, 'PlanIntentResource'),
  };
}

/**
 * @param raw the check the runtime sent
 * @param parent the record's type name, for the refusal
 * @returns the builder check, every member of the contract read
 */
function readBuilderCheck(raw: unknown, parent: string): BuilderCheckRecord {
  const type = `${parent}.builder_check`;
  const check = recordObject(raw, type);
  const resolution = recordEnum(check, 'resolution', BUILDER_RESOLUTIONS, type);
  const questions = recordObjects(check, 'questions', 'BuilderQuestion').map((question) => ({
    id: recordText(question, 'id', 'BuilderQuestion'),
    text: recordText(question, 'text', 'BuilderQuestion'),
    sort: recordEnum(question, 'sort', BUILDER_SORTS, 'BuilderQuestion'),
    recommended: recordBoolean(question, 'recommended', 'BuilderQuestion'),
    state: recordEnum(question, 'state', BUILDER_STATES, 'BuilderQuestion'),
    answer: optionalRecordText(question, 'answer', 'BuilderQuestion'),
  }));
  const reason = optionalRecordText(check, 'reason', type);
  // The record's own rules, as `BuilderCheckResource` enforces them: a check that did not run says
  // why and asked nothing, and no other resolution carries a reason.
  if (resolution === 'not_run' && (reason === undefined || reason.trim() === '')) {
    throw malformedRecord(type, 'reason');
  }
  if (resolution !== 'not_run' && reason !== undefined) {
    throw malformedRecord(type, 'reason');
  }
  if (resolution === 'not_run' && questions.length > 0) {
    throw malformedRecord(type, 'questions');
  }
  return { resolution, questions, reason };
}

/**
 * @param raw the record the runtime sent
 * @returns the plan's outline, every member of the contract read
 */
function readOutline(raw: unknown): OutlineRecord {
  const type = 'OutlineResource';
  const record = recordObject(raw, type);
  return {
    plan_id: recordText(record, 'plan_id', type),
    revision: recordNumber(record, 'revision', type),
    summary: recordText(record, 'summary', type),
    deliverables: recordRequiredObjects(record, 'deliverables', 'DeliverableRecord').map(
      (deliverable) => ({
        number: recordNumber(deliverable, 'number', 'DeliverableRecord'),
        title: recordText(deliverable, 'title', 'DeliverableRecord'),
        intent_gloss: recordText(deliverable, 'intent_gloss', 'DeliverableRecord'),
        affected_files: recordObjects(deliverable, 'affected_files', 'AffectedFile').map(
          (file) => ({
            path: recordText(file, 'path', 'AffectedFile'),
            intent: recordEnum(file, 'intent', FILE_INTENTS, 'AffectedFile'),
          }),
        ),
        depends_on: recordNumbers(deliverable, 'depends_on', 'DeliverableRecord'),
        satisfies: recordStrings(deliverable, 'satisfies', 'DeliverableRecord'),
        verification: optionalRecordText(deliverable, 'verification', 'DeliverableRecord'),
      }),
    ),
  };
}

/**
 * @param raw the record the runtime sent
 * @returns the epic's intent, every member of the contract read
 */
function readEpicIntent(raw: unknown): EpicIntentRecord {
  const type = 'EpicIntentResource';
  const record = recordObject(raw, type);
  return {
    epic_id: recordText(record, 'epic_id', type),
    destination: recordText(record, 'destination', type),
    done_when: recordRequiredObjects(record, 'done_when', 'DoneWhenCheck').map((check) => ({
      text: recordText(check, 'text', 'DoneWhenCheck'),
      verdict: recordEnum(check, 'verdict', DONE_WHEN_VERDICTS, 'DoneWhenCheck'),
      evidence: recordStrings(check, 'evidence', 'DoneWhenCheck'),
    })),
    non_goals: recordRequiredStrings(record, 'non_goals', type),
    not_yet_specified: recordStrings(record, 'not_yet_specified', type),
    plans: recordObjects(record, 'plans', 'PlanDoneWhen').map((plan) => ({
      plan_id: recordText(plan, 'plan_id', 'PlanDoneWhen'),
      title: recordText(plan, 'title', 'PlanDoneWhen'),
      done_when: recordStrings(plan, 'done_when', 'PlanDoneWhen'),
    })),
  };
}

/**
 * @param failure the failure a read of a record caught
 * @returns `true` when the runtime has no record of that kind yet
 */
function absentRecord(failure: unknown): boolean {
  return (failure as { status?: number }).status === 404;
}

export class ApiClient {
  /**
   * How long one request may wait for the runtime before the client gives up.
   *
   * The one limit of every request (UX-S-06, D2/D5): a call that takes longer ends in the client's
   * own `timeout` code, so no view waits forever on a runtime that stopped answering.
   */
  private static readonly REQUEST_TIMEOUT_MS = 15_000;

  /**
   * How long a transcription may take before the client gives up.
   *
   * The runtime ends a method that takes longer than 60 s itself and says why, so the client waits
   * longer than that: its own limit is for a runtime that stopped answering.
   */
  private static readonly TRANSCRIPTION_TIMEOUT_MS = 75_000;

  /**
   * How long a check may wait for the runtime.
   *
   * A check reads more than a plain request — a decomposition, a premise, an upgrade or an archive
   * check — so it gets twice the plain limit and still ends in `timeout`.
   */
  private static readonly CHECK_TIMEOUT_MS = 30_000;

  private readonly baseUrl: string;
  private onRevokedCallback?: (info?: string | RevokedEventData) => void;
  /** The end of the pairing that was reported while no callback was registered. */
  private unheardRevocation: string | RevokedEventData | null = null;
  private onOfflineCallback?: () => void;
  private onOnlineCallback?: () => void;
  /** Called with the state of the shared event stream, for the offline notice. */
  private onStreamStateCallback?: (state: EventStreamState) => void;
  /** Additional state listeners registered when `subscribePathEvents` reuses `/api/v1/events`. */
  private readonly pathEventStateListeners = new Set<(state: EventStreamState) => void>();
  /** The listeners of the one shared `/api/v1/events` connection. */
  private readonly eventSubscribers = new Set<(event: string, data: unknown) => void>();
  private eventStreamAbort: (() => void) | null = null;
  /** Retries the shared stream now, after it gave up; `null` while no stream is open. */
  private eventStreamRetry: (() => Promise<void>) | null = null;
  /** The last state the shared stream reported, so a late subscriber hears it at once. */
  private streamState: EventStreamState = 'connecting';

  /**
   * The decisions this client answered or withdrew and has not yet seen leave the list of what
   * waits.
   *
   * The list follows the runtime's `needs_operator.changed`, so it learns of the departure the same
   * way it learns of another client's: the mark is what tells the two apart, so this client's own
   * answer is never announced as "resolved in another client" (PLAN-49 L3-1).
   */
  private readonly answeredDecisions = new Set<string>();

  constructor(baseUrl = '') {
    this.baseUrl = baseUrl;
  }

  /**
   * Registers the callback for a pairing the runtime no longer accepts.
   *
   * The texts are read before the runtime store starts, so the refusal can arrive while nobody
   * listens yet: it is told to the callback as soon as one registers, or the browser would open the
   * page of a first visit (`entry.adoc`, A Revoked Device). A browser that holds a secret again was
   * paired meanwhile, in another tab, and the old end says nothing about that pairing.
   *
   * @param callback called with what the runtime reported
   */
  public setOnRevoked(callback: (info?: string | RevokedEventData) => void): void {
    this.onRevokedCallback = callback;
    const missed = this.unheardRevocation;
    this.unheardRevocation = null;
    if (missed !== null && !this.isPaired()) callback(missed);
  }

  /**
   * Ends the pairing a request or a stream was sent with. A late answer to a secret this browser
   * has replaced since says nothing about the pairing it holds now.
   *
   * @param secret the pairing secret that was sent
   * @param info what the runtime reported about the end
   * @returns whether the pairing this browser holds ended; `false` for one it replaced
   */
  private endPairingOf(secret: string, info?: string | RevokedEventData): boolean {
    const held = this.getSecret();
    if (held !== null && held !== secret) return false;
    this.clearAuth();
    this.reportRevoked(info);
    return true;
  }

  /** @param info what the runtime reported about the pairing it ended */
  private reportRevoked(info: string | RevokedEventData = 'unauthorized'): void {
    if (this.onRevokedCallback) {
      this.onRevokedCallback(info);
    } else {
      this.unheardRevocation = info;
    }
  }

  public setOnOffline(callback: () => void): void {
    this.onOfflineCallback = callback;
  }

  /**
   * Registers the callback for a successful request or event-stream reconnect.
   *
   * The runtime store clears its offline state from it, so a transient blip does not leave the
   * offline banner up until a manual reload.
   *
   * @param callback called on every successful request and on every SSE connect
   */
  public setOnOnline(callback: () => void): void {
    this.onOnlineCallback = callback;
  }

  /**
   * Registers the callback for the state of the shared event stream.
   *
   * The runtime store mirrors it, so the offline notice knows when the stream has given up instead
   * of inferring it from a request that happened to fail.
   *
   * @param callback called on every state change of the stream
   */
  public setOnStreamState(callback: (state: EventStreamState) => void): void {
    this.onStreamStateCallback = callback;
    // The stream may already be live when the runtime registers: a subscriber that missed the
    // transition is told the current state instead of waiting for the next one.
    callback(this.streamState);
  }

  /**
   * Retries the shared event stream at once, after it gave up.
   *
   * A stream that gave up keeps reporting `offline` until it is connected, so its notice stands
   * still while the attempt runs; a call while the stream is live does nothing. A stream that ended
   * itself is opened again while a subscriber is left.
   *
   * @returns settles once the attempt is over: the stream is connected, the attempt failed, which
   *   the deadline of a connect bounds, or the stream was ended; at once where nothing is to try
   */
  public retryEventStream(): Promise<void> {
    // A stream that ended itself, with its pairing, is opened again for those who still listen.
    if (this.eventStreamAbort === null && this.eventSubscribers.size > 0) this.openEventStream();
    return this.eventStreamRetry?.() ?? Promise.resolve();
  }

  /**
   * Subscribes to a path-scoped SSE stream using the client's SSE reader, retry policy, and
   * revocation handling. Reuses the shared `/api/v1/events` stream when given that path.
   *
   * @param path the API stream path (for example `/api/v1/plans/{planId}/events`)
   * @param onEvent callback per parsed SSE event
   * @param signal optional abort signal
   * @param onState optional stream state callback
   * @param onRetry optional callback receiving the stream's manual retry trigger
   * @returns unsubscribe callback
   */
  public subscribePathEvents(
    path: string,
    onEvent: (event: string, data: unknown) => void,
    signal?: AbortSignal,
    onState?: (state: EventStreamState) => void,
    onRetry?: (retry: () => Promise<void>) => void,
  ): () => void {
    this.assertRequestPath(path);
    if (path === '/api/v1/events') {
      if (signal?.aborted) {
        return () => {};
      }
      let stateWrapper: ((state: EventStreamState) => void) | null = null;
      if (onState) {
        stateWrapper = (state: EventStreamState) => onState(state);
        this.pathEventStateListeners.add(stateWrapper);
        try {
          stateWrapper(this.streamState);
        } catch (error) {
          // Isolate initial subscriber errors cleanly just like subsequent transitions.
          reportListenerFailure(error);
        }
      }
      onRetry?.(() => this.retryEventStream());
      const unsub = this.subscribeEvents(onEvent);
      let cleaned = false;
      const cleanup = () => {
        if (cleaned) return;
        cleaned = true;
        if (stateWrapper) {
          this.pathEventStateListeners.delete(stateWrapper);
        }
        signal?.removeEventListener('abort', cleanup);
        unsub();
      };
      if (signal) {
        signal.addEventListener('abort', cleanup, { once: true });
        if (signal.aborted) {
          cleanup();
          return () => {};
        }
      }
      return cleanup;
    }
    return this.subscribeStream(path, onEvent, { signal, onState, registerRetry: onRetry });
  }

  /**
   * Records a state of the shared stream and tells the subscriber.
   *
   * @param state the state the stream entered
   */
  private reportStreamState(state: EventStreamState): void {
    if (this.streamState === state) {
      return;
    }
    this.streamState = state;
    this.onStreamStateCallback?.(state);
    this.pathEventStateListeners.forEach((listener) => {
      try {
        listener(state);
      } catch (error) {
        // Isolate subscriber errors so one broken listener does not block others or fail connect.
        reportListenerFailure(error);
      }
    });
  }

  // The app renders in the browser only (`ssr = false` in the root layout), but a browser that
  // blocks site data answers the `localStorage` getter itself with a `SecurityError`, so every read
  // goes through the guarded accessor and a browser without storage is an unpaired one, never a
  // shell that fails to start (UA-048).
  public getSecret(): string | null {
    return browserStorage()?.getItem(STORAGE_KEY_SECRET) ?? null;
  }

  public getLabel(): string | null {
    return browserStorage()?.getItem(STORAGE_KEY_LABEL) ?? null;
  }

  public getDeviceId(): string | null {
    return browserStorage()?.getItem(STORAGE_KEY_DEVICE_ID) ?? null;
  }

  public isPaired(): boolean {
    return Boolean(this.getSecret());
  }

  public clearAuth(): void {
    const storage = browserStorage();
    storage?.removeItem(STORAGE_KEY_SECRET);
    storage?.removeItem(STORAGE_KEY_DEVICE_ID);
    storage?.removeItem(STORAGE_KEY_LABEL);
  }

  public async pair(code: string): Promise<PairingResponse> {
    const storage = browserStorage();
    if (!storage) {
      // A pairing this browser cannot keep is refused before the code is spent, instead of
      // reporting a device the next load does not find.
      throw new StorageUnavailableError(false);
    }
    const cleanCode = code.trim();
    const url = `${this.baseUrl}/api/v1/pair`;
    const deadline = AbortSignal.timeout(ApiClient.REQUEST_TIMEOUT_MS);

    let res: Response;
    try {
      res = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ code: cleanCode }),
        signal: deadline,
      });
    } catch (error) {
      this.failFetch(error, undefined, deadline);
    }

    if (!res.ok) {
      const err = await this.readRefusal(res, undefined, deadline);
      throw new Error(err.error || 'invalid_code');
    }

    const data = await this.readBody<PairingResponse>(res, undefined, deadline);
    // The record is read before anything is kept, so what the storage refuses below is the only
    // failure that names site data.
    for (const field of ['device_secret', 'device_id', 'label'] as const) {
      if (typeof data?.[field] !== 'string') throw malformedRecord('PairingResponse', field);
    }
    try {
      storage.setItem(STORAGE_KEY_SECRET, data.device_secret);
      storage.setItem(STORAGE_KEY_DEVICE_ID, data.device_id);
      storage.setItem(STORAGE_KEY_LABEL, data.label);
    } catch {
      // A storage that takes nothing keeps no pairing: what it did take is given back, and the
      // failure says that the runtime has redeemed the code.
      this.clearAuth();
      throw new StorageUnavailableError(true);
    }

    return data;
  }

  public async getMessages(locale: string, area = 'all'): Promise<Record<string, string>> {
    return this.request<Record<string, string>>(
      'GET',
      `/api/v1/messages/${encodeURIComponent(locale)}/${encodeURIComponent(area)}`,
    );
  }

  public async getStatus(signal?: AbortSignal): Promise<StatusResponse> {
    return this.request<StatusResponse>('GET', '/api/v1/status', undefined, signal);
  }

  public async getDevices(signal?: AbortSignal): Promise<PairedDevice[]> {
    return this.request<PairedDevice[]>('GET', '/api/v1/web/devices', undefined, signal);
  }

  public async getOnboardingState(): Promise<OnboardingState> {
    return this.request<OnboardingState>('GET', '/api/v1/onboarding/state');
  }

  /**
   * @param link the step's link id
   * @param body the choice the step records beside the link, e.g. the chosen languages
   * @returns the state the step moved to
   */
  public async stepOnboarding(
    link: string,
    body: Record<string, unknown> = {},
  ): Promise<OnboardingState> {
    // The link is the act: a member of the body that is named `link` never replaces it.
    return this.request<OnboardingState>('POST', '/api/v1/onboarding/step', { ...body, link });
  }

  public async startOnboardingAuto(): Promise<OnboardingState> {
    return this.request<OnboardingState>('POST', '/api/v1/onboarding/auto', {});
  }

  public async getMachineSettings(): Promise<MachineSettingsRecord> {
    return this.request<MachineSettingsRecord>('GET', '/api/v1/machine/settings');
  }

  /**
   * Reads the speech role of the machine's answer: every method with whether it is allowed and
   * available now. A runtime whose answer names no speech role has none: no method.
   *
   * @returns the speech role
   */
  public async getMachineSpeech(): Promise<SpeechRole> {
    const machine = await this.request<{ speech?: { methods?: unknown } }>(
      'GET',
      '/api/v1/machine',
    );
    const methods = machine?.speech?.methods;
    return { methods: Array.isArray(methods) ? (methods as SpeechMethodState[]) : [] };
  }

  /**
   * Reads the methods of the speech role a project allows, from its effective configuration.
   *
   * @param project the project
   * @returns the methods, or `null` where the configuration names none
   */
  public async getProjectSpeechMethods(project: string): Promise<string[] | null> {
    const entries = await this.request<{ key: string; value: unknown }[]>(
      'GET',
      `/api/v1/config?project=${encodeURIComponent(project)}`,
    );
    const methods = entries.find((entry) => entry.key === 'transcribe.methods')?.value ?? null;
    if (methods !== null && !Array.isArray(methods)) {
      throw malformedRecord('ConfigEntry', 'transcribe.methods');
    }
    return methods;
  }

  /**
   * Has a recording turned into text (PM-WF-24). The recording goes to the runtime only, which
   * hands it to the method; neither side keeps it.
   *
   * @param method the method: the local model or the provider
   * @param recording the recording, a WAV of 16 kHz with one channel
   * @param field the project of the field it was dictated into, and the language where one is chosen
   * @param signal ends the request when the field no longer waits for it
   * @returns the text; empty where nothing was heard
   */
  public async transcribe(
    method: 'local' | 'provider',
    recording: Uint8Array<ArrayBuffer>,
    field: { project?: string; language?: string },
    signal?: AbortSignal,
  ): Promise<string> {
    const query = new URLSearchParams({ method });
    if (field.project) query.set('project', field.project);
    if (field.language) query.set('language', field.language);
    const answer = await this.exchange<{ text?: unknown }>(
      'POST',
      `/api/v1/transcriptions?${query.toString()}`,
      { type: 'audio/wav', body: recording },
      signal,
      ApiClient.TRANSCRIPTION_TIMEOUT_MS,
    );
    if (typeof answer?.text !== 'string') {
      throw malformedRecord('transcription', 'text');
    }
    return answer.text;
  }

  public async updateMachineSetting(
    key: string,
    value: string | null,
    revision: number,
  ): Promise<MachineSettingsUpdateResult> {
    return this.requestWithConflict<MachineSettingsUpdateResult>(
      'PUT',
      '/api/v1/machine/settings',
      {
        key,
        value,
        revision,
      },
    );
  }

  /**
   * Withdraws one remembered consent: the record of that id and no other of its kind. A refusal
   * reaches the caller with its code (`target_not_found` for an id the runtime does not hold, and
   * for an id that addresses no single record, which is refused here before any request).
   *
   * @param consentId the id of the record, as the machine's settings name it
   */
  public async withdrawConsent(consentId: string): Promise<void> {
    // An id that is empty, `.` or `..` is no segment of its own: the address would name the
    // collection or its parent. No request is sent for it.
    if (!addressesOneConsent(consentId)) throw new Error('target_not_found');
    await this.send('DELETE', `/api/v1/machine/consents/${encodeURIComponent(consentId)}`);
  }

  /**
   * Opens an entry under its project, addressed by its id from then on.
   *
   * The setup gate is the opening call, so the view brings its own bound
   * (`AbortSignal.timeout`): the client's own limit applies beside it, and the one that fires
   * decides the failure both report.
   *
   * @param projectId the project the entry starts in
   * @param request the kind of work and what the operator already said
   * @param signal the caller's bound, where the gate brings one
   * @param timeoutMs the client's own bound for this call
   * @returns the entry's representation
   */
  public async openEntry(
    projectId: string,
    request: EntryOpenRequest,
    signal?: AbortSignal,
    timeoutMs: number = ApiClient.REQUEST_TIMEOUT_MS,
  ): Promise<StartStateResource> {
    return this.request<StartStateResource>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(projectId)}/entries`,
      request,
      signal,
      timeoutMs,
    );
  }

  /**
   * @param entryId the entry's id
   * @returns the entry's current representation
   */
  public async getEntry(entryId: string): Promise<StartStateResource> {
    return this.request<StartStateResource>(
      'GET',
      `/api/v1/entries/${encodeURIComponent(entryId)}`,
    );
  }

  /**
   * Applies one of the entry's acts, such as adding a source or continuing to the ready step.
   *
   * The act's id is part of the runtime's contract (`add_description`, `remove:{source}`,
   * `documents_mode:copy`, `choose:{recipe}`, `chat`, `create`). It is one segment of the path: an
   * id of project content in it is encoded, and the colon that parts the act from its id, a path
   * character, stays as the contract writes it.
   *
   * @param entryId the entry's id
   * @param act the act's link id
   * @param body the act's body
   * @returns the entry's new representation
   */
  public async actEntry(
    entryId: string,
    act: string,
    body: Record<string, unknown> = {},
  ): Promise<StartStateResource> {
    const link = encodeURIComponent(act).replaceAll('%3A', ':');
    return this.request<StartStateResource>(
      'POST',
      `/api/v1/entries/${encodeURIComponent(entryId)}/links/${link}`,
      body,
    );
  }

  /**
   * Applies the act a link's own {@code href} names, without rebuilding its path.
   *
   * The runtime publishes each act as an absolute path on its representation; following that href is
   * the contract (the entry's `set` link, `project-onboarding.adoc#entry`), so a runtime that moves
   * the path does not need a client release. Only a path the same origin serves is accepted: a link
   * that names another host is refused instead of being sent there.
   *
   * @param href the act's own href, as the representation published it
   * @param body the act's body
   * @returns the resource the act answers
   */
  public async actByHref<T = StartStateResource>(
    href: string,
    body: Record<string, unknown> = {},
  ): Promise<T> {
    return this.request<T>('POST', href, body);
  }

  /**
   * Lists the files the picker may show, confined to the checkout or the operator's home.
   *
   * @param projectId the project
   * @param root the root to list
   * @param path the directory relative to the root, empty for the root itself
   * @returns the listing
   */
  public async listProjectFiles(
    projectId: string,
    root: 'checkout' | 'home' = 'checkout',
    path = '',
  ): Promise<ConfinedFileList> {
    const query = new URLSearchParams({ root });
    if (path) {
      query.set('path', path);
    }
    return this.request<ConfinedFileList>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/files?${query.toString()}`,
    );
  }

  /**
   * Reads the mark the runtime proposes: the letters by its rule and the least used colour.
   *
   * The proposal is a read the form makes before the act, never part of the act: no client derives
   * a mark, because the rule is relative to the other active projects and epics.
   *
   * @param projectId the project the mark is for, or the project of the epic it is for
   * @param epic for an epic: its title, and its id when it exists already, so its own pair and
   *   tone are not among the taken ones
   * @returns the proposed letters and colour
   */
  public async getIdentityMarkProposal(
    projectId: string,
    epic?: { title: string; epicId?: string | null },
  ): Promise<IdentityMarkProposal> {
    const query = new URLSearchParams({ project_id: projectId });
    if (epic) {
      query.set('title', epic.title);
      if (epic.epicId) query.set('epic_id', epic.epicId);
    }
    return this.request<IdentityMarkProposal>('GET', `/api/v1/identity-mark/proposal?${query}`);
  }

  /**
   * Sets the identity mark of a project. A pair another active project uses is refused with
   * `identity_mark_in_use` ({@link identityMarkRefusalOf}).
   *
   * @param projectId the project
   * @param mark the mark to keep
   * @returns the runtime's answer with the mark it keeps
   */
  public async setProjectMark(
    projectId: string,
    mark: IdentityMarkRecord,
  ): Promise<{ mark?: IdentityMarkRecord | null }> {
    return this.request('PUT', `/api/v1/projects/${encodeURIComponent(projectId)}/mark`, mark);
  }

  /**
   * Sets the identity mark of an epic. A pair another active epic of its project uses is refused
   * with `identity_mark_in_use` ({@link identityMarkRefusalOf}).
   *
   * @param epicId the epic
   * @param mark the mark to keep: letters and a colour, never a glyph
   * @returns the runtime's answer with the mark it keeps
   */
  public async setEpicMark(
    epicId: string,
    mark: IdentityMarkRecord,
  ): Promise<{ mark?: IdentityMarkRecord | null }> {
    return this.request('PUT', `/api/v1/epics/${encodeURIComponent(epicId)}/mark`, mark);
  }

  private decompositionPath(projectId: string, epicId: string): string {
    return `/api/v1/projects/${encodeURIComponent(projectId)}/epics/${encodeURIComponent(epicId)}/decomposition`;
  }

  public async getDecomposition(projectId: string, epicId: string): Promise<EpicDecomposition> {
    return this.request<EpicDecomposition>('GET', this.decompositionPath(projectId, epicId));
  }

  public async checkDecomposition(projectId: string, epicId: string): Promise<EpicDecomposition> {
    return this.request<EpicDecomposition>(
      'POST',
      `${this.decompositionPath(projectId, epicId)}/check`,
      {},
      undefined,
      ApiClient.CHECK_TIMEOUT_MS,
    );
  }

  public async getUnclaimedLessons(projectId: string): Promise<UnclaimedLessonSummary[]> {
    const res = await this.request<{ lessons: UnclaimedLessonSummary[] }>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/sources/lessons`,
    );
    return res.lessons ?? [];
  }

  public async instructDecomposition(
    projectId: string,
    epicId: string,
    request: DecompositionInstructRequest,
  ): Promise<EpicDecomposition> {
    return this.request<EpicDecomposition>(
      'POST',
      `${this.decompositionPath(projectId, epicId)}/instruct`,
      request,
    );
  }

  public async observePullRequest(
    projectId: string,
    reference: string,
  ): Promise<PullRequestObservation> {
    return this.request<PullRequestObservation>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(projectId)}/sources/pr/observe`,
      { pr_url: reference },
    );
  }

  public async adoptPullRequest(request: PrAdoptRequest): Promise<PrAdoptResult> {
    return this.request<PrAdoptResult>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(request.project_id)}/sources/pr/adopt`,
      request,
    );
  }

  public async commitDecomposition(
    projectId: string,
    epicId: string,
  ): Promise<DecompositionCommitResult> {
    return this.request<DecompositionCommitResult>(
      'POST',
      `${this.decompositionPath(projectId, epicId)}/commit`,
      {},
    );
  }

  public async previewLocalChanges(projectId: string): Promise<LocalChangesPreview> {
    return this.request<LocalChangesPreview>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/sources/local-changes/preview`,
    );
  }

  public async captureLocalChanges(
    projectId: string,
    previewId?: string,
  ): Promise<LocalChangesCaptureResult> {
    return this.request<LocalChangesCaptureResult>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(projectId)}/sources/local-changes/capture`,
      { project_id: projectId, preview_id: previewId, confirmed: true },
    );
  }

  public async getConnectionStatus(): Promise<ConnectionStatus> {
    return this.request<ConnectionStatus>('GET', '/api/v1/status/connection');
  }

  public async setCredential(credentialKey: string, secret: string): Promise<void> {
    await this.send('PUT', `/api/v1/credentials/${encodeURIComponent(credentialKey)}`, {
      secret,
    });
  }

  public async getProjects(): Promise<ProjectOverviewResponse> {
    return this.request<ProjectOverviewResponse>('GET', '/api/v1/projects');
  }

  /**
   * Reads one page of the one list of everything that waits (UC-PLN-7).
   *
   * The runtime serves the items in its own order — the items that block running work first, then
   * the oldest — and the client keeps it. `has_older` is what `Show more` (`overview.needs.more`)
   * reads; `total` is the count the rail entry and the tab title carry.
   *
   * @param page the page to read, 1-based
   * @returns the page with its items, its total and whether an older page exists
   */
  public async getNeedsOperator(page = 1): Promise<NeedsOperatorPage> {
    return this.request<NeedsOperatorPage>(
      'GET',
      `/api/v1/machine/needs-operator?page=${encodeURIComponent(String(page))}`,
    );
  }

  public async getProjectExplorer(): Promise<ProjectExplorer> {
    return this.request<ProjectExplorer>('GET', '/api/v1/projects?all=true');
  }

  public async updateFavourites(
    projectIds: string[],
  ): Promise<{ status: string; project_ids: string[] }> {
    return this.request<{ status: string; project_ids: string[] }>(
      'PUT',
      '/api/v1/explorer/favourites',
      {
        project_ids: projectIds,
      },
    );
  }

  public async toggleFavourite(projectId: string, favourite: boolean): Promise<void> {
    await this.send('PUT', `/api/v1/projects/${encodeURIComponent(projectId)}/favourite`, {
      favourite,
    });
  }

  /**
   * Persists the operator's order of the favourite projects.
   *
   * The order is the runtime's, so both clients and every paired browser show the same; the
   * runtime records it with the marks (`PUT /api/v1/explorer/favourites`).
   *
   * @param projectIds the favourites in their new order
   * @returns the order the runtime recorded
   */
  public async reorderFavouriteProjects(
    projectIds: string[],
  ): Promise<{ status: string; project_ids: string[] }> {
    return this.updateFavourites(projectIds);
  }

  /**
   * Reads a project's onboarding, driven by the runtime's setup state.
   *
   * @param projectId the project whose setup runs
   * @returns the run's current representation
   */
  public async getProjectOnboarding(projectId: string): Promise<ProjectOnboardingState> {
    return this.request<ProjectOnboardingState>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/onboarding`,
    );
  }

  /**
   * Applies one step of a project's onboarding.
   *
   * A value changed in another client meanwhile is refused with `conflict`, which this call
   * returns rather than throws: the screen shows the current value beside the operator's choice.
   *
   * @param projectId the project whose setup runs
   * @param step the step's id, e.g. `identity`, or `chat` for a question
   * @param body the step's values
   * @returns the run's new representation
   */
  public async stepProjectOnboarding(
    projectId: string,
    step: string,
    body: Record<string, unknown> = {},
  ): Promise<ProjectOnboardingState> {
    return this.requestWithConflict<ProjectOnboardingState>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(projectId)}/onboarding/step`,
      { step, ...body },
    );
  }

  /**
   * Reads the values a project sets of its own, with the revision the change applies to.
   *
   * @param projectId the project
   * @returns its settings at one revision
   */
  public async getProjectSettings(projectId: string): Promise<ProjectSettingsRecord> {
    return this.request<ProjectSettingsRecord>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/settings`,
    );
  }

  /**
   * Saves one value of a project's settings against the revision it was read at.
   *
   * @param projectId the project
   * @param aspect the value's aspect, e.g. `landing`
   * @param value the operator's choice
   * @param expectedRevision the revision the screen showed
   * @returns what happened; a refused change carries `conflict` and the current value
   */
  public async saveProjectSettings(
    projectId: string,
    aspect: string,
    value: string | null,
    expectedRevision: number,
  ): Promise<ProjectSettingsUpdateResult> {
    return this.requestWithConflict<ProjectSettingsUpdateResult>(
      'PUT',
      `/api/v1/projects/${encodeURIComponent(projectId)}/settings`,
      { aspect, value, expected_revision: expectedRevision },
    );
  }

  public async startProjectOnboarding(path: string): Promise<{ ok: boolean }> {
    return this.request<{ ok: boolean }>('POST', '/api/v1/project-onboardings', {
      path,
    });
  }

  public async releaseProject(
    projectId: string,
    reason?: string,
    force = false,
  ): Promise<ProjectReleaseResult> {
    return this.request<ProjectReleaseResult>(
      'POST',
      `/api/v1/projects/${encodeURIComponent(projectId)}/release`,
      {
        project_id: projectId,
        confirm_release: true,
        force,
        reason,
      },
    );
  }

  public async unenrolProject(projectId: string): Promise<void> {
    await this.send('POST', `/api/v1/projects/${encodeURIComponent(projectId)}/unenrol`, {});
  }

  public async abandonOnboarding(abandonPathOrId: string): Promise<void> {
    const target = abandonPathOrId.startsWith('/')
      ? abandonPathOrId
      : `/api/v1/project-onboardings/${encodeURIComponent(abandonPathOrId)}`;
    await this.send('DELETE', target);
  }

  public async getProjectDetail(projectId: string): Promise<ProjectDetailResponse> {
    return this.request<ProjectDetailResponse>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}`,
    );
  }

  public async getEndedWork(projectId: string, page = 1): Promise<EndedWorkPage> {
    return this.request<EndedWorkPage>(
      'GET',
      `/api/v1/projects/${encodeURIComponent(projectId)}/ended?page=${page}`,
    );
  }

  /**
   * Reads the matches of finding work by name (UC-PLN-8).
   *
   * The runtime answers over running and ended work, in its own order; the client sends the text
   * and shows what comes back. An empty text is refused by the runtime, so the caller never sends
   * one.
   *
   * @param query the text to look for
   * @param signal aborts the read when a newer text supersedes it
   * @returns the page of matches
   */
  public async findWork(query: string, signal?: AbortSignal): Promise<FindPage> {
    return this.request<FindPage>(
      'GET',
      `/api/v1/find?q=${encodeURIComponent(query)}`,
      undefined,
      signal,
    );
  }

  private workflowBase(projectId?: string | null): string {
    return projectId
      ? `/api/v1/projects/${encodeURIComponent(projectId)}/workflows`
      : '/api/v1/workflows';
  }

  public async getWorkflows(projectId?: string | null): Promise<WorkflowUnit[]> {
    return this.request<WorkflowUnit[]>('GET', this.workflowBase(projectId));
  }

  public async getWorkflowCatalogue(projectId?: string | null): Promise<WorkflowCatalogue> {
    return this.request<WorkflowCatalogue>('GET', `${this.workflowBase(projectId)}/catalogue`);
  }

  public async validateWorkflow(
    payload: ValidateWorkflowPayload,
  ): Promise<WorkflowValidationResult> {
    return this.request<WorkflowValidationResult>('POST', '/api/v1/workflows/validate', payload);
  }

  public async placeWorkflowUnit(
    projectId: string | null,
    unitId: string,
    payload: PlaceWorkflowPayload,
  ): Promise<UnitPlacingResult> {
    const path = `${this.workflowBase(projectId)}/${encodeURIComponent(unitId)}`;
    return this.request<UnitPlacingResult>('PUT', path, payload);
  }

  /**
   * Removes the copy of one level. The request carries the digest of the copy it replaces, as a
   * placing does: the runtime refuses a removal that does not name it, or names another copy.
   *
   * @param projectId the project whose copy is removed, or `null` for this machine
   * @param unitId the unit's id
   * @param digest the digest of the copy the operator saw
   */
  public async removeWorkflowUnit(
    projectId: string | null,
    unitId: string,
    digest?: string | null,
  ): Promise<UnitPlacingResult> {
    const path = `${this.workflowBase(projectId)}/${encodeURIComponent(unitId)}`;
    return this.request<UnitPlacingResult>('DELETE', path, digest ? { digest } : undefined);
  }

  public async renameDevice(deviceId: string, label: string): Promise<PairedDevice> {
    return this.request<PairedDevice>(
      'PUT',
      `/api/v1/web/devices/${encodeURIComponent(deviceId)}`,
      { label },
    );
  }

  public async revokeDevice(deviceId: string): Promise<void> {
    await this.send('DELETE', `/api/v1/web/devices/${encodeURIComponent(deviceId)}`);
  }

  public async revokeOtherDevices(): Promise<void> {
    await this.send('DELETE', '/api/v1/web/devices?others');
  }

  /**
   * Closes the network listener; the loopback listener stays. A refusal reaches the caller with
   * its code.
   */
  public async turnOffLanListener(): Promise<void> {
    await this.send('DELETE', '/api/v1/web/listeners/lan');
  }

  public async getReports(older = false, project?: string): Promise<ReportsPage> {
    let path = '/api/v1/reports';
    const params = new URLSearchParams();
    if (older) params.set('older', 'true');
    if (project) params.set('project', project);
    const qs = params.toString();
    if (qs) path += `?${qs}`;
    // The contract has one shape of this answer (`ReportsPage`): a page object with `items`.
    const page = await this.request<Partial<ReportsPage>>('GET', path);
    const items = (Array.isArray(page.items) ? page.items : []).map(normaliseReportItem);
    return {
      items,
      unread_count: page.unread_count ?? items.length,
      oldest_unread_time: page.oldest_unread_time,
      has_older: page.has_older === true,
      older_count: page.older_count ?? 0,
    };
  }

  /**
   * Marks one report read.
   *
   * @param reportId the report
   * @returns how many this act marked read, none where another device had read it before, and, where
   *   the runtime names them, which
   */
  public async markReportRead(
    reportId: string,
  ): Promise<{ marked_count: number; report_ids?: string[] }> {
    return this.request<{ marked_count: number; report_ids?: string[] }>(
      'POST',
      `/api/v1/reports/${encodeURIComponent(reportId)}/read`,
      {},
    );
  }

  public async getReport(reportId: string): Promise<ReportItem> {
    const data = await this.request<ReportItem>(
      'GET',
      `/api/v1/reports/${encodeURIComponent(reportId)}`,
    );
    return normaliseReportItem(data);
  }

  /**
   * Marks exactly the named reports read.
   *
   * @param ids the reports the list shows
   * @returns how many this act marked read and, where the runtime names them, which: a report another
   *   device had read before is not among them
   */
  public async markAllReportsRead(
    ids: string[],
  ): Promise<{ marked_count: number; report_ids?: string[] }> {
    const body = { report_ids: ids };
    return this.request<{ marked_count: number; report_ids?: string[] }>(
      'POST',
      '/api/v1/reports/read',
      body,
    );
  }

  /**
   * Takes the reading of exactly the named reports back, on every device.
   *
   * @param ids the reports to make unread again
   * @returns the ids that are unread now; a report the cleanup deleted meanwhile is left out
   */
  public async markReportsUnread(ids: string[]): Promise<string[]> {
    const answer = await this.request<{
      report_ids?: unknown;
      count?: unknown;
      unread_count?: unknown;
      marked_count?: unknown;
    }>('POST', '/api/v1/reports/unread', { report_ids: ids });
    if (Array.isArray(answer.report_ids)) {
      return answer.report_ids.filter((id): id is string => typeof id === 'string');
    }
    // Without ids the count decides, as with the marks read: all of them when it names every id
    // asked for, else none (which could make another client's reading undone).
    const raw = answer.count ?? answer.unread_count ?? answer.marked_count;
    const count = typeof raw === 'number' ? raw : undefined;
    return count === ids.length ? [...ids] : [];
  }

  public async getPlanCompletion(planId: string): Promise<PlanCompletionReport> {
    const report = await this.request<PlanCompletionReport>(
      'GET',
      `/api/v1/plans/${encodeURIComponent(planId)}/completion`,
    );
    return {
      ...report,
      from: normaliseReportFrom(report.from),
      token_usage: normaliseTokenUsage(report.token_usage),
    };
  }

  public async getDecisions(params?: {
    project?: string;
    plan?: string;
  }): Promise<DecisionEnvelope[]> {
    let path = '/api/v1/decisions';
    const q = new URLSearchParams();
    if (params?.project) q.set('project', params.project);
    if (params?.plan) q.set('plan', params.plan);
    const qs = q.toString();
    if (qs) path += `?${qs}`;
    return this.request<DecisionEnvelope[]>('GET', path);
  }

  /**
   * Reads one decision at its address: an event of a decision names it and carries nothing of it.
   *
   * @param decision the decision as the event names it
   * @returns the decision; one that is no longer open is refused with the status 404
   */
  public async getDecision(decision: AddressedDecision): Promise<DecisionEnvelope> {
    return this.request<DecisionEnvelope>('GET', this.decisionPath(decision));
  }

  /**
   * Answers a decision below the scope that asked it, in the revision that was shown: the runtime refuses
   * an answer to another revision as `conflict`.
   *
   * @param decision the decision as it was shown
   * @param payload the answer
   * @returns the runtime's answer
   */
  public async answerDecision(
    decision: ShownDecision,
    payload: DecisionAnswerPayload,
  ): Promise<Record<string, unknown>> {
    const { revision } = decision;
    const path = this.decisionPath(decision);
    // The mark is taken before the request is sent: the runtime may report the departure while the
    // answer is still in flight, and the list must know that departure is this client's own.
    const wasMarked = this.answeredDecisions.has(path);
    this.rememberLocalAnswer(path);
    try {
      return await this.request<Record<string, unknown>>('POST', `${path}/answer`, {
        ...payload,
        revision,
      });
    } catch (error) {
      this.forgetRefusedAnswer(path, error, wasMarked);
      throw error;
    }
  }

  /**
   * Drops the mark of an answer the runtime refused: it changed nothing, so its mark must not hide
   * another client's resolution. A lost response refuses nothing: the runtime may have taken the
   * answer, and the departure it reports then is no other client's as far as this one knows. The
   * same holds for a repeated answer that comes too late: the first one may be what was taken.
   *
   * @param path the decision's path
   * @param error why the answer failed
   * @param wasMarked whether an earlier answer to it was still unread, as its response was lost
   */
  private forgetRefusedAnswer(path: string, error: unknown, wasMarked: boolean): void {
    if (runtimeWasMissed(error)) return;
    if (wasMarked && errorCodeOf(error) === 'already_answered') return;
    this.answeredDecisions.delete(path);
  }

  /**
   * Consumes the mark of a decision this client answered or withdrew.
   *
   * @param path the decision's path: another scope can ask a question of the same id
   * @returns whether this client made it leave and the mark was still unread
   */
  public takeLocalAnswer(path: string): boolean {
    return this.answeredDecisions.delete(path);
  }

  /**
   * Marks a decision this client answered or withdrew, so the list that follows it knows the
   * departure is its own. The set is capped: an answer for a decision the list never shows would
   * otherwise be kept for the whole session.
   *
   * @param path the decision's path
   */
  private rememberLocalAnswer(path: string): void {
    this.answeredDecisions.add(path);
    while (this.answeredDecisions.size > LOCAL_ANSWER_LIMIT) {
      const oldest = this.answeredDecisions.values().next().value;
      if (oldest === undefined) break;
      this.answeredDecisions.delete(oldest);
    }
  }

  /** The path of a decision; one whose scope is not known has none, and nothing is sent for it. */
  private decisionPath(decision: AddressedDecision): string {
    const path = decisionPathOf(decision);
    if (path === null) throw new ClientError('decision_scope_unknown');
    return path;
  }

  /**
   * @param decision the decision the words answer
   * @param words the operator's own words
   * @returns how a role reads them; nothing is recorded, so no revision is named
   */
  public async interpretDecision(
    decision: AddressedDecision,
    words: string,
  ): Promise<DecisionInterpretation> {
    return this.request<DecisionInterpretation>(
      'POST',
      `${this.decisionPath(decision)}/interpret`,
      {
        words,
      },
    );
  }

  /**
   * @param decision the decision none of whose options fits, as it was shown
   * @returns the runtime's answer
   */
  public async withdrawDecision(decision: ShownDecision): Promise<Record<string, unknown>> {
    const { revision } = decision;
    const path = this.decisionPath(decision);
    // As with an answer, the mark exists before the request: the departure may be reported first.
    const wasMarked = this.answeredDecisions.has(path);
    this.rememberLocalAnswer(path);
    try {
      return await this.request<Record<string, unknown>>('POST', `${path}/withdraw`, { revision });
    } catch (error) {
      this.forgetRefusedAnswer(path, error, wasMarked);
      throw error;
    }
  }

  public async getSystemSnapshot(window?: SystemWindow, project?: string): Promise<SystemSnapshot> {
    const params = new URLSearchParams();
    if (window) params.set('window', window);
    if (project) params.set('project', project);
    const qs = params.toString();
    let path = '/api/v1/system';
    if (qs) path += `?${qs}`;
    const snapshot = await this.request<SystemSnapshot>('GET', path);
    return normaliseSystemSnapshot(snapshot);
  }

  public async stopRuntime(
    when: 'drain' | 'now',
    then: 'exit' | 'restart' = 'exit',
    signal?: AbortSignal,
  ): Promise<{ lifecycle_state: string }> {
    // The contract's body: `when` is `drain` or `now`, `then` is `exit` or `restart`
    // (runtime-lifecycle/01-startup-recovery-drain.adoc#runtime-lifecycle-operations).
    const body = `{"when":${JSON.stringify(when)},"then":${JSON.stringify(then)}}`;
    return this.requestWithBodyText<{ lifecycle_state: string }>(
      '/api/v1/operator/runtime/stop',
      body,
      signal,
    );
  }

  /**
   * Withdraws the stop.
   *
   * The client's own request limit bounds it; a caller that brings a signal adds that bound.
   *
   * @param signal the caller's bound, where it brings one
   */
  public async withdrawStop(signal?: AbortSignal): Promise<void> {
    await this.send('DELETE', '/api/v1/operator/runtime/stop', undefined, signal);
  }

  /**
   * Starts the upgrade the operator confirmed.
   *
   * @param version the version to upgrade to, where the caller names one
   * @param when whether it waits for what runs or stops it now
   * @param remember whether the operator chose _Don't ask again_: the runtime then remembers the
   *                 consent `install_release` and upgrades by itself from then on (system.adoc,
   *                 Confirming the Upgrade)
   */
  public async upgradeRuntime(
    version?: string,
    when: 'drain' | 'now' = 'drain',
    remember = false,
  ): Promise<{ status: string }> {
    const body: Record<string, unknown> = {
      when,
    };
    if (version) body['version'] = version;
    // Only the choice is sent: without it the route remembers nothing.
    if (remember) body['remember'] = true;
    return this.request<{ status: string }>('POST', '/api/v1/operator/runtime/upgrade', body);
  }

  /**
   * Withdraws the upgrade on the runtime's own route; a refusal (`not_withdrawable`, a switched
   * link) reaches the caller with its code.
   */
  public async withdrawUpgrade(): Promise<void> {
    await this.send('DELETE', '/api/v1/operator/runtime/upgrade');
  }

  public async checkUpgrade(): Promise<{
    current_version: string;
    latest_version?: string;
    release_notes_url?: string;
  }> {
    return this.request(
      'POST',
      '/api/v1/operator/runtime/upgrade/check',
      {},
      undefined,
      ApiClient.CHECK_TIMEOUT_MS,
    );
  }

  public async getCleanupJob(): Promise<CleanupJob> {
    const job = await this.request<CleanupJob>('GET', '/api/v1/system/cleanup');
    return normaliseCleanupJob(job);
  }

  public async executeCleanup(jobId: string, excludeIds?: string[]): Promise<CleanupDeleteResult> {
    const body = { unchecked_ids: excludeIds || [] };
    return this.request<CleanupDeleteResult>(
      'POST',
      `/api/v1/system/cleanup/${encodeURIComponent(jobId)}/delete`,
      body,
    );
  }

  /**
   * @param jobId the job to ask about again later
   * @returns when the runtime opens the job again, where its answer says so
   */
  public async remindCleanup(jobId: string): Promise<{ remind_at?: string }> {
    const answer = await this.request<{ remind_at?: unknown } | null>(
      'POST',
      `/api/v1/system/cleanup/${encodeURIComponent(jobId)}/remind`,
      {},
    );
    return typeof answer?.remind_at === 'string' ? { remind_at: answer.remind_at } : {};
  }

  public async ignoreCleanup(jobId: string): Promise<void> {
    await this.send('POST', `/api/v1/system/cleanup/${encodeURIComponent(jobId)}/ignore`, {});
  }

  /**
   * Reads the kept list, all its pages. A page that fails refuses the whole read, so no caller
   * builds a list that misses items it never saw.
   *
   * @returns the kept items of every page
   */
  public async getKeptCleanup(): Promise<{ items: CleanupKeptItem[] }> {
    const items: CleanupKeptItem[] = [];
    let page = 1;
    let hasMore = true;
    let total: number | null = null;
    while (hasMore) {
      const data = await this.request<
        CleanupKeptResponse | { items?: unknown; has_more?: unknown; total?: unknown }
      >('GET', `/api/v1/system/cleanup/kept?page=${page}&page_size=10000`);
      const aRecord = data as { items?: unknown; has_more?: unknown; total?: unknown } | null;
      if (!Array.isArray(data) && typeof aRecord?.total === 'number') {
        // A newer total means another client changed the list while these pages were read; the
        // offsets can no longer be trusted, so refuse before a replacement is sent.
        if (total !== null && aRecord.total !== total) {
          throw new ClientError('server_failed');
        }
        total = aRecord.total;
      }
      const rawItems = Array.isArray(data) ? data : (aRecord?.items ?? []);
      const list = Array.isArray(rawItems) ? rawItems : [];
      items.push(...list.map(normaliseKeptItem));
      hasMore = !Array.isArray(data) && aRecord?.has_more === true;
      page += 1;
    }
    if (total !== null && items.length !== total) throw new ClientError('server_failed');
    return { items };
  }

  /**
   * Sends the kept list as the operator leaves it: the items that remain kept. Everything not in
   * it is let go, so an empty list lets every kept item go.
   *
   * @param stayingIds the ids of the items that stay kept
   */
  public async releaseKeptCleanup(stayingIds: string[]): Promise<{ released_count: number }> {
    return this.request<{ released_count: number }>('PUT', '/api/v1/system/cleanup/kept', {
      item_ids: stayingIds,
    });
  }

  /**
   * @param path the request path
   * @throws Error when the path is not one this client may call
   */
  private assertRequestPath(path: string): void {
    if (
      !path.startsWith('/') ||
      path.startsWith('//') ||
      path.startsWith('/\\') ||
      /[\t\n\r]/.test(path)
    ) {
      throw new Error(`Invalid request path: ${path}`);
    }
  }

  /**
   * @param signal the caller's bound, where it brought one
   * @returns whether that bound is a deadline rather than a cancellation
   */
  private static isCallerDeadline(signal: AbortSignal | undefined): boolean {
    return (signal?.reason as Error | undefined)?.name === 'TimeoutError';
  }

  /**
   * @param secret the pairing secret the request carried, if any
   * @throws ClientError always, with the code the auth loss stands for
   */
  private failUnauthorized(secret: string | null): never {
    // Only an authenticated request can lose a pairing: an unauthenticated 401 means the route
    // needs pairing, not that the device was revoked.
    if (secret) this.endPairingOf(secret, 'unauthorized');
    throw new ClientError('unauthorized');
  }

  /**
   * Ends a failed request in the code the failure stands for.
   *
   * @param error the failure `fetch` reported
   * @param signal the caller's bound, where it brought one
   * @param deadline the client's own bound
   * @throws ClientError, or the caller's own cancellation
   */
  private failFetch(error: unknown, signal: AbortSignal | undefined, deadline: AbortSignal): never {
    // A read a newer one superseded is aborted on purpose: it is not the machine going away. A
    // caller's own deadline is the same unknown outcome as the client's; a cancellation is not.
    if (signal?.aborted) {
      if (ApiClient.isCallerDeadline(signal)) {
        throw new ClientError('timeout');
      }
      throw error;
    }
    if (deadline.aborted) {
      throw new ClientError('timeout');
    }
    this.onOfflineCallback?.();
    throw new ClientError('network_offline');
  }

  /**
   * Reads the body of a refusal. One without a readable body is still that refusal; one whose wait
   * ended while the body arrived is not known to be one.
   *
   * @param res the refusal
   * @param signal the caller's own signal
   * @param deadline the client's deadline
   * @returns the members of the body, none where it holds no JSON
   */
  private async readRefusal(
    res: Response,
    signal: AbortSignal | undefined,
    deadline: AbortSignal,
  ): Promise<{ error?: string; message?: unknown }> {
    try {
      return await res.json();
    } catch (error) {
      if (signal?.aborted || deadline.aborted) this.failFetch(error, signal, deadline);
      return {};
    }
  }

  /**
   * Reads a response body as the answer it promises.
   *
   * A body that never completes is not an answer: the client cannot tell whether the runtime acted,
   * so it reports the one outcome that says so (D5). That covers a body cut short (`SyntaxError`) as
   * much as one lost mid-transfer (`TypeError`). A caller's cancellation is handed on unchanged.
   *
   * An answer that promises no body is the success it is for a call that expects none, and nothing
   * is read of it. For a call that expects a record it is an answer the client cannot read: handed
   * on as `undefined`, it would break the caller at the first member it reads.
   *
   * @param res the response
   * @param signal the caller's bound, where it brought one
   * @param deadline the client's own bound
   * @param expectsBody whether the caller reads the answer's body
   * @returns the parsed body, `undefined` for an answer without one to a call that expects none
   */
  private async readBody<T>(
    res: Response,
    signal: AbortSignal | undefined,
    deadline: AbortSignal,
    expectsBody = true,
  ): Promise<T> {
    if (hasNoBody(res)) {
      if (expectsBody) throw new ClientError('invalid_response', 'body');
      return undefined as T;
    }
    try {
      return (await res.json()) as T;
    } catch (error) {
      // A caller's own deadline is the same unknown outcome as the client's, whichever part of the
      // answer it cuts off; a cancellation is handed on unchanged.
      if (ApiClient.isCallerDeadline(signal)) {
        throw new ClientError('timeout');
      }
      if (signal?.aborted) {
        throw error;
      }
      if (deadline.aborted) {
        throw new ClientError('timeout');
      }
      throw new ClientError('network_offline');
    }
  }

  public async request<T>(
    method: string,
    path: string,
    body?: unknown,
    signal?: AbortSignal,
    timeoutMs: number = ApiClient.REQUEST_TIMEOUT_MS,
  ): Promise<T> {
    const content =
      body === undefined ? undefined : { type: 'application/json', body: JSON.stringify(body) };
    return this.exchange<T>(method, path, content, signal, timeoutMs);
  }

  /**
   * Sends a request whose answer carries nothing the caller reads: an act that is done when the
   * runtime says so, with or without a body.
   *
   * @param method the HTTP method
   * @param path the request path
   * @param body the JSON body, where the request has one
   * @param signal the caller's bound, where it brought one
   */
  private requestWithBodyText<T>(path: string, body: string, signal?: AbortSignal): Promise<T> {
    return this.exchange<T>(
      'POST',
      path,
      { type: 'application/json', body },
      signal,
      ApiClient.REQUEST_TIMEOUT_MS,
    );
  }

  private async send(
    method: string,
    path: string,
    body?: unknown,
    signal?: AbortSignal,
  ): Promise<void> {
    const content =
      body === undefined ? undefined : { type: 'application/json', body: JSON.stringify(body) };
    await this.exchange<unknown>(
      method,
      path,
      content,
      signal,
      ApiClient.REQUEST_TIMEOUT_MS,
      false,
    );
  }

  /**
   * Sends one request and reads its answer.
   *
   * @param method the HTTP method
   * @param path the request path
   * @param content the body with its content type, where the request has one
   * @param signal the caller's bound, where it brought one
   * @param timeoutMs the client's own bound
   * @param expectsBody whether the caller reads the answer's body; `false` for an act
   * @returns the parsed answer
   */
  private async exchange<T>(
    method: string,
    path: string,
    content: { type: string; body: BodyInit } | undefined,
    signal: AbortSignal | undefined,
    timeoutMs: number,
    expectsBody = true,
  ): Promise<T> {
    this.assertRequestPath(path);

    const secret = this.getSecret();
    const headers: Record<string, string> = {};

    if (secret) {
      headers['Authorization'] = `Bearer ${secret}`;
    }

    if (content) {
      headers['Content-Type'] = content.type;
    }

    // Every request carries the client's own deadline. The caller may bring a signal of its own
    // (a superseded read, or a shorter act); both bounds apply, and the one that fired decides the
    // failure below.
    const deadline = AbortSignal.timeout(timeoutMs);
    const bounded = signal ? AbortSignal.any([signal, deadline]) : deadline;

    let res: Response;
    try {
      res = await fetch(`${this.baseUrl}${path}`, {
        method,
        headers,
        body: content?.body,
        signal: bounded,
      });
    } catch (error) {
      this.failFetch(error, signal, deadline);
    }

    if (res.status === 401) {
      this.failUnauthorized(secret);
    }

    if (!res.ok) {
      throw refusalError(await this.readRefusal(res, signal, deadline), res.status);
    }

    this.onOnlineCallback?.();
    return this.readBody<T>(res, signal, deadline, expectsBody);
  }

  public async getPlanProcess(planId: string): Promise<ProcessTree> {
    return this.request<ProcessTree>('GET', `/api/v1/plans/${encodeURIComponent(planId)}/process`);
  }

  /**
   * Reads a plan's resource: its state and, where the runtime serves it, the `time` whose
   * `now.waits[]` names every open wait of the plan (`PlanResource` of `pm-api`).
   *
   * @param planId the plan
   * @returns the plan's resource
   */
  public async getPlanResource(planId: string): Promise<PlanResource> {
    return this.request<PlanResource>('GET', `/api/v1/plans/${encodeURIComponent(planId)}`);
  }

  /**
   * Reads a plan's changes: the list of its last capture, or the answer that says why there is
   * none (design `plan-view.adoc#changes`).
   *
   * @param planId the plan
   * @returns the list or its refusal; the answer's `state` names which
   */
  public async getPlanChanges(planId: string): Promise<PlanChangesAnswer> {
    return this.request<PlanChangesAnswer>('GET', planChangesPath(planId));
  }

  /**
   * Reads one file's hunks of a plan's last capture. The answer carries no head: it belongs to the
   * row of the list the caller holds at that head (design `plan-view.adoc#changes`).
   *
   * @param planId the plan
   * @param path the file's path in the capture
   * @returns the file's hunks, or its binary mark
   */
  public async getPlanChangeFile(planId: string, path: string): Promise<PlanChangeFile> {
    return this.request<PlanChangeFile>(
      'GET',
      `${planChangesPath(planId)}/file?path=${encodeURIComponent(path)}`,
    );
  }

  /**
   * Reads one page of a task's activity.
   *
   * @param planId the plan the task belongs to
   * @param taskId the task's id
   * @param cursor the position the page before ended on (`next_cursor`); the first page names none
   * @returns the page, with the position it ends on and whether entries follow it
   */
  public async getTaskActivity(
    planId: string,
    taskId: string,
    cursor?: number,
  ): Promise<TaskActivity> {
    const path = `/api/v1/plans/${encodeURIComponent(planId)}/tasks/${encodeURIComponent(taskId)}/activity`;
    return this.request<TaskActivity>(
      'GET',
      cursor === undefined ? path : `${path}?cursor=${cursor}`,
    );
  }

  public async getEpicProcess(epicId: string): Promise<EpicProcess> {
    return this.request<EpicProcess>('GET', `/api/v1/epics/${encodeURIComponent(epicId)}/process`);
  }

  /**
   * @param epicId the epic
   * @returns the epic as a resource: its header, workstreams, sources, landings, registers,
   *     tokens, and events
   */
  public async getEpicResource(epicId: string): Promise<EpicResource> {
    return this.request<EpicResource>('GET', `/api/v1/epics/${encodeURIComponent(epicId)}`);
  }

  /**
   * Reads a plan's intent record (design `intent-and-outline.adoc`, The Plan's Intent).
   *
   * @param planId the plan
   * @returns the record, or `null` where refine has not written one yet
   */
  public async getPlanIntent(planId: string): Promise<PlanIntentRecord | null> {
    return this.readRecord(`/api/v1/plans/${encodeURIComponent(planId)}/intent`, readPlanIntent);
  }

  /**
   * Reads a plan's outline record (design `intent-and-outline.adoc`, The Outline Record).
   *
   * @param planId the plan
   * @returns the record, or `null` where outline has not written one yet
   */
  public async getPlanOutline(planId: string): Promise<OutlineRecord | null> {
    return this.readRecord(`/api/v1/plans/${encodeURIComponent(planId)}/outline`, readOutline);
  }

  /**
   * Reads an epic's intent record (design `intent-and-outline.adoc`, The Epic's Intent).
   *
   * @param epicId the epic
   * @returns the record, or `null` where the epic has none
   */
  public async getEpicIntent(epicId: string): Promise<EpicIntentRecord | null> {
    return this.readRecord(`/api/v1/epics/${encodeURIComponent(epicId)}/intent`, readEpicIntent);
  }

  /**
   * Reads one record and holds it to its contract: an absent record answers `null`, and a record
   * that does not fit fails closed instead of reaching a panel half read.
   *
   * @param path the record's route
   * @param reader the reader of the record's every member
   * @returns the record, or `null` when the runtime has none
   */
  private async readRecord<T>(path: string, reader: (raw: unknown) => T): Promise<T | null> {
    let raw: unknown;
    try {
      raw = await this.request<unknown>('GET', path);
    } catch (error_) {
      if (absentRecord(error_)) {
        return null;
      }
      throw error_;
    }
    return reader(raw);
  }

  /**
   * @param epicId the epic
   * @returns the archive check the runtime ran for it
   */
  public async getEpicArchiveCheck(epicId: string): Promise<ArchiveCheck> {
    return this.request<ArchiveCheck>(
      'GET',
      `/api/v1/epics/${encodeURIComponent(epicId)}/archive-check`,
      undefined,
      undefined,
      ApiClient.CHECK_TIMEOUT_MS,
    );
  }

  /**
   * @param epicId the epic
   * @param register `findings` or `watches`
   * @returns that register's review
   */
  public async getEpicReview(
    epicId: string,
    register: 'findings' | 'watches',
  ): Promise<ReviewResource> {
    return this.request<ReviewResource>(
      'GET',
      `/api/v1/epics/${encodeURIComponent(epicId)}/registers/${register}`,
    );
  }

  /**
   * Sends one act on an item of a register under review.
   *
   * @param epicId the epic
   * @param register `findings` or `watches`
   * @param itemId the item
   * @param action the act
   * @param body what the act carries: `as` and `trigger` of a keep, `reason` of a drop, `text` of an
   *     instruction; nothing for every other act
   * @returns the review after the act
   */
  public async actOnReviewItem(
    epicId: string,
    register: 'findings' | 'watches',
    itemId: string,
    action: ReviewItemAction,
    body: Record<string, unknown> = {},
  ): Promise<ReviewResource> {
    return this.request<ReviewResource>(
      'POST',
      `/api/v1/epics/${encodeURIComponent(epicId)}/registers/${register}/items/${encodeURIComponent(itemId)}/actions/${action}`,
      body,
    );
  }

  /**
   * Accepts the planning role's proposals, each as the operator saw it: the runtime refuses the whole
   * act with `conflict` where one changed since.
   *
   * @param epicId the epic
   * @param register `findings` or `watches`
   * @param items the undecided items with their proposals and versions
   * @returns the items that stay open, since their proposal needs a drafted plan or a trigger
   */
  public async acceptRemainingProposals(
    epicId: string,
    register: 'findings' | 'watches',
    items: SeenProposal[],
  ): Promise<{ left_open: string[] }> {
    return this.request<{ left_open: string[] }>(
      'POST',
      `/api/v1/epics/${encodeURIComponent(epicId)}/registers/${register}/actions/accept_remaining`,
      { items },
    );
  }

  /**
   * @param epicId the epic
   * @param register `findings` or `watches`
   * @returns the review after the decisions were written to the epic's ledger
   */
  public async finishReview(
    epicId: string,
    register: 'findings' | 'watches',
  ): Promise<ReviewResource> {
    return this.request<ReviewResource>(
      'POST',
      `/api/v1/epics/${encodeURIComponent(epicId)}/registers/${register}/actions/finish`,
      {},
    );
  }

  public async getPlanActions(planId: string): Promise<WorkActions> {
    return this.request<WorkActions>('GET', `/api/v1/plans/${encodeURIComponent(planId)}/actions`);
  }

  public async applyPlanAction(
    planId: string,
    action: string,
    body?: Record<string, unknown>,
  ): Promise<WorkActions> {
    return this.request<WorkActions>(
      'POST',
      `/api/v1/plans/${encodeURIComponent(planId)}/actions/${encodeURIComponent(action)}`,
      body ?? {},
    );
  }

  public async getEpicActions(epicId: string): Promise<WorkActions> {
    return this.request<WorkActions>('GET', `/api/v1/epics/${encodeURIComponent(epicId)}/actions`);
  }

  public async applyEpicAction(
    epicId: string,
    action: string,
    body?: Record<string, unknown>,
  ): Promise<WorkActions> {
    return this.request<WorkActions>(
      'POST',
      `/api/v1/epics/${encodeURIComponent(epicId)}/actions/${encodeURIComponent(action)}`,
      body ?? {},
    );
  }

  public async getPlanHolds(planId: string): Promise<HoldRecord[]> {
    return this.request<HoldRecord[]>('GET', `/api/v1/plans/${encodeURIComponent(planId)}/holds`);
  }

  public async resolveHold(
    planId: string,
    holdId: string,
    act: string,
    reason?: string,
  ): Promise<HoldResolutionResult> {
    return this.request<HoldResolutionResult>(
      'POST',
      `/api/v1/plans/${encodeURIComponent(planId)}/holds/${encodeURIComponent(holdId)}/resolve`,
      reason ? { act, reason } : { act },
    );
  }

  public async getPlanSettings(planId: string): Promise<PlanSettingsRecord> {
    return this.request<PlanSettingsRecord>(
      'GET',
      `/api/v1/plans/${encodeURIComponent(planId)}/settings`,
    );
  }

  public async updatePlanSettings(
    planId: string,
    aspect: string,
    value: string | null,
    revision: number,
  ): Promise<PlanSettingsUpdateResult> {
    const path = `/api/v1/plans/${encodeURIComponent(planId)}/settings`;
    return this.requestWithConflict<PlanSettingsUpdateResult>('PUT', path, {
      aspect,
      value,
      revision,
    });
  }

  /**
   * Sends a change whose `409` can be an answer: the record of a change another client made first
   * (or of one that came too late), or the pair in use of an identity mark. Every other refusal,
   * also one answered with `409`, fails as it does in {@link exchange}, with its status and body.
   *
   * @param method the HTTP method
   * @param path the request path
   * @param body the JSON body
   * @returns the answer, or the record the runtime refused the change with
   */
  private async requestWithConflict<T>(method: string, path: string, body: unknown): Promise<T> {
    const secret = this.getSecret();
    const headers: Record<string, string> = { 'Content-Type': 'application/json' };
    if (secret) {
      headers['Authorization'] = `Bearer ${secret}`;
    }
    const deadline = AbortSignal.timeout(ApiClient.REQUEST_TIMEOUT_MS);
    let res: Response;
    try {
      res = await fetch(`${this.baseUrl}${path}`, {
        method,
        headers,
        body: JSON.stringify(body),
        signal: deadline,
      });
    } catch (error) {
      this.failFetch(error, undefined, deadline);
    }
    if (res.status === 401) {
      // As in `request`: only a 401 to a request that carried a secret is auth loss.
      this.failUnauthorized(secret);
    }
    if (res.ok) {
      this.onOnlineCallback?.();
      return this.readBody<T>(res, undefined, deadline);
    }
    const refusal = await this.readRefusal(res, undefined, deadline);
    if (res.status === 409 && isChangeRecord(refusal)) {
      this.onOnlineCallback?.();
      return refusal as T;
    }
    throw refusalError(refusal, res.status);
  }

  /**
   * Subscribes to the activity of one task.
   *
   * It runs on the one SSE reader of the client ({@link subscribeStream}), so it gets the same
   * retry, connect deadline, `401` handling and `Last-Event-ID` as every other stream instead of
   * its own loop that stops without a word.
   *
   * @param planId the plan the task belongs to
   * @param taskId the task's id
   * @param onEvent the callback per event
   * @param signal an optional abort signal
   * @param cursor the position the last page read ended on, so the stream brings what follows it
   * @returns the unsubscribe function
   */
  public subscribeTaskActivity(
    planId: string,
    taskId: string,
    onEvent: (event: string, data: unknown) => void,
    signal?: AbortSignal,
    cursor?: number,
  ): () => void {
    const path = `/api/v1/plans/${encodeURIComponent(planId)}/tasks/${encodeURIComponent(taskId)}/activity/events`;
    return this.subscribeStream(cursor === undefined ? path : `${path}?cursor=${cursor}`, onEvent, {
      signal,
    });
  }

  /**
   * Subscribes to the runtime's events.
   *
   * All subscribers share one `/api/v1/events` connection: the first listener starts it, the last
   * unsubscribe aborts it, and one auth loss is reported once. A second stream could otherwise
   * observe the same `401` and independently invalidate the session. A stream that ended itself,
   * with its pairing or for want of one, is replaced by the next subscription, whoever still listens.
   *
   * @param onEvent the callback per event
   * @param signal an optional abort signal
   * @returns the unsubscribe function
   */
  public subscribeEvents(
    onEvent: (event: string, data: unknown) => void,
    signal?: AbortSignal,
  ): () => void {
    const wrapper = (event: string, data: unknown) => onEvent(event, data);
    this.eventSubscribers.add(wrapper);
    if (signal) {
      if (signal.aborted) {
        this.eventSubscribers.delete(wrapper);
        return () => {};
      }
      signal.addEventListener('abort', () => this.unsubscribeEvent(wrapper), { once: true });
    }
    if (this.eventStreamAbort === null) this.openEventStream();
    return () => this.unsubscribeEvent(wrapper);
  }

  /**
   * Opens the one shared stream. Its handle is kept only while the stream lives: one that ends
   * itself gives it back, so the next subscription or `Try again` opens a stream instead of
   * finding the handle of a dead one.
   */
  private openEventStream(): void {
    let endedItself = false;
    let abort: (() => void) | null = null;
    const opened = this.subscribeStream(
      '/api/v1/events',
      (event, data) => {
        this.eventSubscribers.forEach((listener) => {
          try {
            listener(event, data);
          } catch (error) {
            // One broken listener must not starve the others or look like a stream failure.
            reportListenerFailure(error);
          }
        });
      },
      {
        onState: (state) => this.reportStreamState(state),
        registerRetry: (retry) => {
          this.eventStreamRetry = retry;
        },
        onEnd: () => {
          endedItself = true;
          // Before the handle is kept there is none to give back; a stream opened since has the
          // handle now, and keeps it.
          if (abort === null || this.eventStreamAbort !== abort) return;
          this.eventStreamAbort = null;
          this.eventStreamRetry = null;
        },
      },
    );
    // A browser without a pairing ends the stream before this call returns.
    if (endedItself) {
      this.eventStreamRetry = null;
      return;
    }
    abort = opened;
    this.eventStreamAbort = opened;
  }

  /**
   * Removes one listener; the last one to leave closes the shared stream.
   *
   * @param onEvent the listener to remove
   */
  private unsubscribeEvent(onEvent: (event: string, data: unknown) => void): void {
    const removed = this.eventSubscribers.delete(onEvent);
    if (removed && this.eventSubscribers.size === 0 && this.eventStreamAbort) {
      this.eventStreamAbort();
      this.eventStreamAbort = null;
      this.eventStreamRetry = null;
      // The shared stream is gone: the state must not keep claiming a connection it lost.
      this.reportStreamState('offline');
    }
  }

  /**
   * Subscribes to the events of one open entry: the source progress while it is gathered and
   * screened, and the chat's turns.
   *
   * @param entryId the entry's id
   * @param onEvent the callback per event
   * @param options `signal` ends the stream when it is aborted; `onEnd` is told once when the
   *   runtime refused the stream and it ended itself (the entry is gone, or not for this browser),
   *   never when the subscriber ended it
   * @returns the unsubscribe function
   */
  public subscribeEntryEvents(
    entryId: string,
    onEvent: (event: string, data: unknown) => void,
    options: { signal?: AbortSignal; onEnd?: () => void } = {},
  ): () => void {
    // An entry's stream has no offline notice and no Try again: it keeps retrying, so a long outage
    // does not leave an open entry without its progress and chat events until the view remounts.
    // Only a refusal ends it: an entry the runtime no longer has is not asked for again, and the
    // subscriber is told, so it can read what became of the entry.
    return this.subscribeStream(`/api/v1/entries/${encodeURIComponent(entryId)}/events`, onEvent, {
      signal: options.signal,
      onEnd: options.onEnd,
      retryLimit: Number.POSITIVE_INFINITY,
    });
  }

  /**
   * The one server-sent-events reader of the client.
   *
   * A dropped stream retries at once after a short pause, reports `reconnecting` while it does,
   * and gives up after {@link STREAM_RETRY_LIMIT} attempts with `offline` — the state whose
   * `Try again` calls {@link retryEventStream}. It then goes on trying on a slow timer, and at once
   * when the window takes the focus or the browser is online again; it reports nothing but
   * `offline` until it is connected. The retry is the stream's own, so a subscription that is
   * already open is revived instead of being replaced.
   *
   * A refusal is no drop: an answer that says the stream is not there, or not for this browser,
   * does not heal by asking again two seconds later. A stream with a limit has spent its quick
   * attempts with it, so it reports `offline` and goes on slowly; one without a limit, which
   * nothing else would bound, ends. A stream also ends itself with the pairing it was sent with,
   * and where the browser holds none.
   *
   * @param path the stream's path
   * @param onEvent the callback per event
   * @param options the stream's signal, reporters and limit
   * @returns the unsubscribe function
   */
  private subscribeStream(
    path: string,
    onEvent: (event: string, data: unknown) => void,
    options: StreamOptions = {},
  ): () => void {
    const { signal, onState, registerRetry, onEnd, retryLimit = STREAM_RETRY_LIMIT } = options;
    let active = true;
    let currentReader: ReadableStreamDefaultReader<Uint8Array> | undefined;
    let connecting = false;
    let failures = 0;
    /** Whether the quick attempts are spent; only a connection ends it. */
    let gaveUp = false;
    let retryTimer: ReturnType<typeof setTimeout> | null = null;
    /**
     * The last `id:` this stream saw, held in memory for this stream only and never stored. Every
     * connect after the first sends it as `Last-Event-ID`, so the runtime replays what the stream
     * missed instead of the client starting blind (`03-web-app.adoc`, `06-event-catalogue.adoc`).
     */
    let lastEventId: string | null = null;
    const internalController = new AbortController();

    if (signal) {
      if (signal.aborted) {
        internalController.abort();
      } else {
        signal.addEventListener('abort', () => internalController.abort(), { once: true });
      }
    }

    const clearRetry = () => {
      if (retryTimer !== null) {
        clearTimeout(retryTimer);
        retryTimer = null;
      }
    };

    /** Those who wait for the attempt that runs to be over. */
    let attemptWaiters: Array<() => void> = [];
    /** Tells them: the stream is connected, the attempt failed, or the stream is ended. */
    const settleAttempt = () => {
      const waiters = attemptWaiters;
      attemptWaiters = [];
      waiters.forEach((settle) => settle());
    };

    /** @returns whether the stream was ended, by its caller or by a subscriber */
    const ended = (): boolean => !active || internalController.signal.aborted;

    const abortAll = () => {
      active = false;
      clearRetry();
      // The wait for an attempt ends with the stream, whatever its request makes of the abort.
      settleAttempt();
      internalController.abort();
      if (currentReader) {
        void currentReader.cancel().catch(() => {});
        currentReader = undefined;
      }
    };

    /**
     * Ends the stream by its own decision, and tells the one that opened it: once, and never after
     * the stream was ended already, by its caller or by itself.
     */
    const endItself = () => {
      if (ended()) return;
      abortAll();
      onEnd?.();
    };

    /** Reports an attempt, unless the stream gave up: `offline` then stands until it is connected. */
    const reportAttempt = (state: EventStreamState) => {
      if (!gaveUp) onState?.(state);
    };

    /** Schedules the next attempt; once the limit is spent it reports offline and slows down. */
    const reconnect = () => {
      failures += 1;
      if (failures >= retryLimit && !gaveUp) {
        gaveUp = true;
        onState?.('offline');
      }
      reportAttempt('reconnecting');
      clearRetry();
      // A subscriber may end the stream on hearing its state: nothing is scheduled for it then.
      if (!active || internalController.signal.aborted) return;
      retryTimer = setTimeout(
        () => {
          retryTimer = null;
          void connect();
        },
        gaveUp ? STREAM_SLOW_RETRY_DELAY_MS : STREAM_RETRY_DELAY_MS,
      );
    };

    /** Tries at once where the slow timer runs: the person is back, or the network is. */
    const wake = () => {
      if (!gaveUp || retryTimer === null) return;
      clearRetry();
      void connect();
    };
    window.addEventListener('focus', wake, { signal: internalController.signal });
    window.addEventListener('online', wake, { signal: internalController.signal });

    /** Drops the ended or failed reader and reconnects, unless the stream was stopped. */
    const resumeAfterLoss = () => {
      currentReader = undefined;
      if (active && !internalController.signal.aborted) {
        reconnect();
      }
    };

    /**
     * Leaves a pairing the runtime no longer accepts.
     *
     * @param ended whether this browser held it: the stream then ends with it, and is else
     *   connected again with the pairing that replaced it
     */
    const leavePairing = (ended: boolean) => {
      if (ended) {
        endItself();
        onState?.('offline');
        return;
      }
      void currentReader?.cancel().catch(() => {});
      // The machine answered: this is no failure of the connection.
      failures = 0;
      gaveUp = false;
      resumeAfterLoss();
    };

    /** Takes a refusal: the quick attempts are spent at once, and a stream without a limit ends. */
    const refuse = () => {
      if (Number.isFinite(retryLimit)) {
        failures = Math.max(failures, retryLimit - 1);
        resumeAfterLoss();
      } else {
        endItself();
      }
    };

    /** The secret the stream was connected with last; empty before its first attempt. */
    let streamSecret = '';

    /**
     * Takes the secret this browser holds now for the next attempt.
     *
     * @returns the secret, or `null` where none is held: a stream that had one ends then
     */
    const takeSecret = (): string | null => {
      const secret = this.getSecret();
      if (!secret) {
        if (streamSecret === '') {
          // Nothing was ever asked: the stream ends without a word, and the next one is a new one.
          endItself();
        } else {
          leavePairing(this.endPairingOf(streamSecret, 'unauthorized'));
        }
        return null;
      }
      // The shared stream reads everything again once it is back, so it needs no replay, which could
      // repeat the end of the pairing before. The other streams have nothing but their position.
      if (streamSecret !== '' && secret !== streamSecret && onState) lastEventId = null;
      streamSecret = secret;
      return secret;
    };

    /**
     * Hands every complete message to the callback.
     *
     * @param messages the complete messages of the buffer
     * @returns `true` when a message revoked the pairing of this stream, which is left then
     */
    const dispatchMessages = (messages: string[]): boolean => {
      for (const chunk of messages) {
        const parsed = parseSseChunk(chunk);
        // A message without `data:` carries no event, but its `id:` still moves the stream's
        // position: the SSE rule gives an id line its own effect.
        if (parsed.id !== null) lastEventId = parsed.id;
        if (!parsed.eventData) continue;

        const revoked = handleSseMessage(parsed.eventType, parsed.eventData, onEvent, (reason) => {
          leavePairing(this.endPairingOf(streamSecret, reason));
        });

        if (revoked) return true;
      }
      return false;
    };

    /**
     * Asks the machine for the stream.
     *
     * @param secret the secret the attempt is sent with
     * @param attempt the signal that ends an attempt the machine never answers
     * @returns the body of the stream, or `null` where the pairing was left or the stream was
     *   refused; a failure throws
     */
    const openBody = async (
      secret: string,
      attempt: AbortSignal,
    ): Promise<ReadableStream<Uint8Array> | null> => {
      const headers: Record<string, string> = { Authorization: `Bearer ${secret}` };
      if (lastEventId !== null && lastEventId !== '') {
        headers['Last-Event-ID'] = lastEventId;
      }
      const res = await fetch(`${this.baseUrl}${path}`, {
        headers,
        signal: AbortSignal.any([internalController.signal, attempt]),
      });
      if (res.status === 401) {
        // The stream always carries the secret (connect returns without one), so this is a
        // genuine auth loss.
        leavePairing(this.endPairingOf(secret, 'unauthorized'));
        return null;
      }
      if (isStreamRefusal(res.status)) {
        // A refusal that arrives after the stream was ended is nobody's: nothing is made of it.
        if (!ended()) refuse();
        return null;
      }
      if (!res.ok || !res.body) {
        throw new Error(`SSE failed: ${res.status}`);
      }
      return res.body;
    };

    /**
     * Reads a stream the machine has opened until it ends, is lost or is stopped.
     *
     * @param body the body of the stream
     */
    const readConnected = async (body: ReadableStream<Uint8Array>): Promise<void> => {
      gaveUp = false;
      onState?.('connected');
      // A subscriber may end the stream on hearing that it is connected: its body is given back
      // unread, and no reader is left behind that nothing would cancel.
      if (ended()) {
        void body.cancel().catch(() => {});
        // The machine did answer, whatever became of the stream.
        this.onOnlineCallback?.();
        return;
      }
      const reader = body.getReader();
      currentReader = reader;
      // The attempt is over only now that the stream has its reader: a retry asked for from here
      // on finds a live stream and waits for nothing.
      settleAttempt();
      this.onOnlineCallback?.();
      const decoder = new TextDecoder();
      let buffer = '';

      while (!ended()) {
        const { done, value } = await reader.read();
        if (done) {
          resumeAfterLoss();
          return;
        }

        // Data arrived: the connection is genuinely alive, so the failures before it are past.
        // A stream that is accepted and ends again without data stays on its way to `offline`.
        failures = 0;
        buffer += decoder.decode(value, { stream: true });
        const { frames, rest } = splitSseFrames(buffer);
        buffer = rest;

        if (dispatchMessages(frames)) return;
      }
    };

    const connect = async () => {
      if (ended() || connecting || currentReader) return;
      const secret = takeSecret();
      if (secret === null) {
        // Nothing is asked without a secret, so nothing else would end the wait for this attempt.
        settleAttempt();
        return;
      }
      connecting = true;
      reportAttempt(failures === 0 ? 'connecting' : 'reconnecting');

      // A connect that is accepted and never answers must end like a failed one, or `connecting`
      // would stay true (and the retry limit uncounted) for as long as the machine kept the socket.
      const attempt = new AbortController();
      const deadline = setTimeout(() => attempt.abort(), CONNECT_TIMEOUT_MS);

      try {
        const body = await openBody(secret, attempt.signal);
        clearTimeout(deadline);
        if (body !== null) await readConnected(body);
      } catch {
        resumeAfterLoss();
      } finally {
        clearTimeout(deadline);
        connecting = false;
        settleAttempt();
      }
    };

    registerRetry?.(() => {
      if (ended() || currentReader) return Promise.resolve();
      const over = new Promise<void>((resolve) => {
        attemptWaiters.push(resolve);
      });
      // An attempt that runs already is the one a second press waits for.
      if (!connecting) {
        clearRetry();
        if (!gaveUp) failures = 0;
        void connect();
      }
      return over;
    });

    void connect();

    return () => {
      abortAll();
    };
  }
}

/** What a stream of the client is opened with, beside its path and its listener. */
interface StreamOptions {
  /** Ends the stream when it is aborted. */
  signal?: AbortSignal;
  /** The reporter of the stream's state. */
  onState?: (state: EventStreamState) => void;
  /** Receives the function that retries the stream now and settles once that attempt is over. */
  registerRetry?: (retry: () => Promise<void>) => void;
  /** Told when the stream ended itself, never when its caller ended it. */
  onEnd?: () => void;
  /** The attempts after which the stream reports `offline` and goes on slowly. */
  retryLimit?: number;
}

/**
 * @param status the status of an answer to the request for a stream
 * @returns whether the runtime refused the stream: it is not for this browser (`403`), not there
 *   (`404`) or gone (`410`). An ended pairing (`401`) has its own way, and every other answer is
 *   tried again like a drop.
 */
function isStreamRefusal(status: number): boolean {
  return status === 403 || status === 404 || status === 410;
}

/** The pause between two attempts of a dropped stream. */
const STREAM_RETRY_DELAY_MS = 2000;

/** The deadline for a connect attempt to answer with a response. */
const CONNECT_TIMEOUT_MS = 10_000;

/** The pause between two attempts of a stream that gave up. */
const STREAM_SLOW_RETRY_DELAY_MS = 30_000;

/** The attempts after which the stream reports `offline` and goes on slowly. */
const STREAM_RETRY_LIMIT = 10;

/**
 * @param res a successful answer
 * @returns whether it carries no body by its own word: `204 No Content`, `205 Reset Content`, or a
 *   length of zero. A body that is cut short announces a length, or none, and is still read.
 */
function hasNoBody(res: Response): boolean {
  return res.status === 204 || res.status === 205 || res.headers?.get('Content-Length') === '0';
}

/**
 * Reports a listener that threw. The streams keep one broken listener from starving the others and
 * from looking like a failure of the stream; the failure itself still goes where a developer sees it.
 *
 * @param failure what the listener threw
 */
function reportListenerFailure(failure: unknown): void {
  console.error('[api] a listener of an event stream failed', failure);
}

/**
 * Splits the buffered text of a stream into its complete messages.
 *
 * A line ends with CRLF, LF or CR, and an empty line ends a message. The split is walked by hand
 * because a regex cannot tell a CRLF pair from two endings without backtracking: a `(?:\r\n|\r|\n)`
 * group repeats by matching `\r` and then `\n` separately, which cut every CRLF-framed message
 * between its `event:` and `data:` lines (UA-046).
 *
 * @param buffer the text received so far, not yet split
 * @returns the complete frames and the incomplete rest that stays buffered
 */
function splitSseFrames(buffer: string): { frames: string[]; rest: string } {
  const frames: string[] = [];
  let start = 0;
  let index = 0;

  while (index < buffer.length) {
    const char = buffer[index];
    if (char !== '\n' && char !== '\r') {
      index += 1;
      continue;
    }
    // One line ending: a CRLF pair counts once.
    const afterFirst = char === '\r' && buffer[index + 1] === '\n' ? index + 2 : index + 1;
    const next = buffer[afterFirst];
    if (next === '\n' || next === '\r') {
      // A second ending follows at once: this is the blank line that ends a message.
      const end =
        next === '\r' && buffer[afterFirst + 1] === '\n' ? afterFirst + 2 : afterFirst + 1;
      frames.push(buffer.slice(start, index));
      start = end;
      index = end;
      continue;
    }
    index = afterFirst;
  }

  return { frames, rest: buffer.slice(start) };
}

/**
 * How many decisions this client marks as its own answers.
 *
 * The mark only has to live until the next `needs_operator.changed` reports the departure; a cap
 * keeps a decision the list never shows from holding a place for the whole session.
 */
const LOCAL_ANSWER_LIMIT = 64;

/**
 * Reads one message of a stream by the rule of the event stream: a line is a field and its value,
 * split at the first colon, and one space after the colon is no part of the value. The `data` lines
 * of a message are joined by a line feed. A line without a colon is a field with an empty value,
 * and one that begins with a colon is a comment.
 *
 * @param chunk the lines of one message
 * @returns its event type, its data, and its `id` where it carries one
 */
function parseSseChunk(chunk: string): {
  eventType: string;
  eventData: string;
  id: string | null;
} {
  let eventType = 'message';
  const data: string[] = [];
  let id: string | null = null;

  for (const line of chunk.split(/\r\n|\r|\n/)) {
    const colon = line.indexOf(':');
    // A comment, and the empty line a lone line ending leaves at the edge of a message.
    if (colon === 0 || line === '') continue;
    const field = colon === -1 ? line : line.slice(0, colon);
    const rest = colon === -1 ? '' : line.slice(colon + 1);
    const value = rest.startsWith(' ') ? rest.slice(1) : rest;
    if (field === 'event') {
      eventType = value;
    } else if (field === 'data') {
      data.push(value);
    } else if (field === 'id') {
      // An empty value is the SSE rule's own reset: the stream has no position to send back. It is
      // kept as the empty string, which is different from the field's absence.
      id = value;
    }
  }

  return { eventType, eventData: data.join('\n'), id };
}

function handleSseMessage(
  eventType: string,
  eventData: string,
  onEvent: (event: string, data: unknown) => void,
  onRevoke: (info?: string | RevokedEventData) => void,
): boolean {
  let payload: unknown = eventData;
  let parsedOk = false;
  try {
    payload = JSON.parse(eventData);
    parsedOk = true;
  } catch {
    // Data that is no JSON is handed on as text, and never parsed a second time.
  }
  try {
    // A message that names no type, or an empty one, is a `message` by the rule of the event stream.
    onEvent(eventType === '' ? 'message' : eventType, payload);
  } catch (error) {
    // One broken listener is no stream failure, and is never called again with the raw text.
    reportListenerFailure(error);
  }
  if (parsedOk && eventType === 'stream.closed') {
    const reason =
      payload !== null && typeof payload === 'object'
        ? (payload as { reason?: string }).reason
        : undefined;
    if (reason === 'device_revoked' || reason === 'device_expired') {
      onRevoke(payload as RevokedEventData);
      return true;
    }
  }
  return false;
}

export const apiClient = new ApiClient();

/**
 * Whether an id addresses one remembered consent: a text that fills a path segment of its own. The
 * empty text, `.` and `..` do not: the first names the collection, the others are resolved away by
 * the address, so the request would reach another resource.
 *
 * @param consentId the id a record of the machine's settings names
 * @returns whether a withdrawal can be addressed to it
 */
export function addressesOneConsent(consentId: unknown): consentId is string {
  return (
    typeof consentId === 'string' && consentId !== '' && consentId !== '.' && consentId !== '..'
  );
}
